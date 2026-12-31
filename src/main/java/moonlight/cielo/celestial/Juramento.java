package moonlight.cielo.celestial;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Sonidos;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.logica.eclipse.CoronaEquilibrio;
import moonlight.cielo.logica.eclipse.CoronaEquilibrio.Poder;
import moonlight.cielo.logica.eclipse.CoronaEquilibrio.Tipo;
import moonlight.cielo.logica.eclipse.Eclipse;
import moonlight.cielo.logica.eclipse.Eclipse.Arma;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Eternal Eclipse: el secreto del estanque, las defensas de la Corona del Equilibrio y la ventana de seis alas. Decide el servidor. El
 * juego de cada persona solo dice qué tecla apretó, sin blanco ni tiempos. El reloj es el del mundo principal, que no se detiene.
 */
public final class Juramento {
    /** Una tecla: 1 Velo del alba, 2 Guardia del ocaso, 3 Unión. */
    public record Orden(int poder) implements CustomPacketPayload {
        public static final Type<Orden> ID = new Type<>(MoonLightCielo.id("ee_orden"));
        public static final StreamCodec<FriendlyByteBuf, Orden> CODEC = StreamCodec.of((b, o) -> b.writeByte(o.poder), b -> new Orden(b.readUnsignedByte()));

        @Override
        public Type<Orden> type() {
            return ID;
        }
    }

    /** Solo cambió lo que ve su dueño: marcas, defensas y recargas. */
    public static final int CUENTA = 0;
    public static final int ABRE = 1, DEUDA_LUNARIS = 2, TREGUA = 3, CANCELA = 4, DESCUBRE = 5, DEUDA_ARCO = 6;

    /** Lo que se ve. `donde` es el punto en que pegó el golpe que cobró la deuda, o nulo. */
    public record Vista(UUID id, int modo, long inicio, long fin, int cargas, long caduca, long listo, int poder, long cubre, long vuelve, Vec3 donde) implements CustomPacketPayload {
        public static final Type<Vista> ID = new Type<>(MoonLightCielo.id("ee_vista"));
        public static final StreamCodec<FriendlyByteBuf, Vista> CODEC = StreamCodec.of((b, v) -> {
            b.writeUUID(v.id);
            b.writeByte(v.modo);
            b.writeLong(v.inicio);
            b.writeLong(v.fin);
            b.writeByte(v.cargas);
            b.writeLong(v.caduca);
            b.writeLong(v.listo);
            b.writeByte(v.poder);
            b.writeLong(v.cubre);
            b.writeLong(v.vuelve);
            b.writeBoolean(v.donde != null);
            if (v.donde != null) b.writeVec3(v.donde);
        }, b -> new Vista(b.readUUID(), b.readUnsignedByte(), b.readLong(), b.readLong(), b.readUnsignedByte(), b.readLong(), b.readLong(), b.readUnsignedByte(), b.readLong(), b.readLong(),
            b.readBoolean() ? b.readVec3() : null));

        @Override
        public Type<Vista> type() {
            return ID;
        }
    }

    /** Hasta dónde un golpe de una criatura se cuenta como cuerpo a cuerpo, desde su borde. */
    private static final double ALCANCE = 6;

    /** A quién le pegó con la mano y cuándo: los demás a los que roza el barrido no son el blanco. */
    private record Blanco(int cual, long cuando) {}

    /** Quien abrió las seis alas por primera vez, y cuándo. Queda mientras dura esa apertura o el juramento. */
    private static final Map<UUID, Primera> PRIMERA = new HashMap<>();
    /** `voz` es el tick en que empezó a oírse el juramento, o -1 si espera a que Aelyra termine su frase. */
    private record Primera(long abrio, long voz) {}

    /** Cuánto dura el juramento, y cuánto espera como mucho a que haya silencio. */
    private static final int DURA_VOZ = 100, ESPERA_VOZ = 100;

    private static final Map<UUID, Eclipse> VIVOS = new HashMap<>();
    /** Las flechas del Plenilunio disparadas con las alas abiertas, y de cuál apertura son. */
    private static final Map<AbstractArrow, Long> DISPAROS = new WeakHashMap<>();
    private static final Map<UUID, Blanco> BLANCOS = new HashMap<>();
    private static boolean reflejando, area;

    private Juramento() {}

    private static long ahora(ServerPlayer quien) {
        return quien.server.overworld().getGameTime();
    }

    private static MemoriaCelestial memoria(ServerPlayer quien) {
        return MemoriaCelestial.de(quien.server);
    }

    private static boolean corona(ServerPlayer quien) {
        return Cosmeticos.de(quien).corona().is(Reliquias.CORONA.get());
    }

    private static boolean vale(ServerPlayer quien) {
        return quien.isAlive() && !quien.isSpectator() && corona(quien);
    }

    // ------------------------------------------------------------- el secreto

    /** Lleva la Corona del Equilibrio, puesta o guardada, y un alma del Moon King. Ninguna se gasta. */
    static boolean apto(ServerPlayer quien) {
        return quien.isAlive() && !quien.isSpectator() && (corona(quien) || quien.getInventory().contains(objeto -> objeto.is(Reliquias.CORONA.get())))
            && quien.getInventory().contains(objeto -> objeto.is(Castillos.ALMA.get()));
    }

    private static boolean leido(ServerPlayer p, String id) {
        var logro = p.server.getAdvancements().get(moonlight.cielo.MoonLightCielo.id(id));
        return logro != null && p.getAdvancements().getOrStartProgress(logro).isDone();
    }

    public static int relatos(ServerPlayer p) {
        return (leido(p, Logros.FAROL_APAGADO) ? 1 : 0)
            | (leido(p, Logros.CUENTAS_DEL_REY) ? 2 : 0)
            | (ultimoPliego(p) ? 4 : 0);
    }

    /** Ya abrió las seis alas y oyó el juramento, en este mundo. */
    public static boolean ultimoPliego(ServerPlayer quien) {
        return memoria(quien).vocesEclipse.contains(quien.getUUID());
    }

    public static boolean conoce(ServerPlayer quien) {
        return memoria(quien).juramentos.contains(quien.getUUID());
    }

    /** Una sola vez por persona. */
    static void descubrir(ServerPlayer quien) {
        if (!memoria(quien).juramentos.add(quien.getUUID())) return;
        memoria(quien).asegurar(quien.server);
        quien.displayClientMessage(Component.translatable("ee.moonlight_cielo.secreto", Component.keybind("key.moonlight_cielo.ee_luz"), Component.keybind("key.moonlight_cielo.ee_sombra"),
            Component.keybind("key.moonlight_cielo.ee_union")), false);
        suena(quien, Sonidos.EE_REFLEJO.get());
        mandar(quien, new Vista(quien.getUUID(), DESCUBRE, ahora(quien), -1, 0, 0, 0, 0, 0, 0, null), false);
    }

    /** Para el comando: como si acabara de descubrirlo y de descansar. */
    static void probar(ServerPlayer quien) {
        quitar(quien);
        memoria(quien).juramentos.remove(quien.getUUID());
        memoria(quien).vocesEclipse.remove(quien.getUUID());
        memoria(quien).eclipseHasta.remove(quien.getUUID());
        memoria(quien).defensaHasta.remove(quien.getUUID());
        descubrir(quien);
        mandar(quien, new Vista(quien.getUUID(), CUENTA, -1, -1, 0, 0, 0, 0, 0, 0, null), false);
    }

    // ------------------------------------------------------------- lo que se manda

    /** El volumen de sus sonidos, y el de los dos que coinciden con el juramento. */
    private static final float FUERZA = 0.57F, BAJO = FUERZA / 2;
    public static final float VOZ = 0.9F;

    private static void suena(ServerPlayer quien, SoundEvent que) {
        quien.playNotifySound(que, SoundSource.PLAYERS, FUERZA, 1);
    }

    private static void mandar(ServerPlayer quien, Vista que, boolean aTodos) {
        if (aTodos) PacketDistributor.sendToPlayersTrackingEntity(quien, que);
        if (quien.connection.hasChannel(Vista.ID)) PacketDistributor.sendToPlayer(quien, que);
    }

    private static void enviar(ServerPlayer quien, Eclipse suyo, int modo, long inicio, Vec3 donde) {
        long ahora = ahora(quien);
        var e = suyo.estado(ahora);
        mandar(quien, new Vista(quien.getUUID(), modo, inicio, modo == CUENTA || modo == ABRE ? -1 : ahora, e.cargas(), e.caduca(), suyo.listo(), e.activo().ordinal(), e.fin(), e.disponible(), donde), modo != CUENTA);
    }

    // ------------------------------------------------------------- las defensas

    /** Los plazos se guardan por persona. Si el mundo volvió a una copia anterior, nunca se espera más que una recarga entera. */
    private static Eclipse suyo(ServerPlayer quien) {
        return VIVOS.computeIfAbsent(quien.getUUID(), id -> {
            var m = memoria(quien);
            long ahora = ahora(quien);
            return new Eclipse(Math.min(m.defensaHasta.getOrDefault(id, 0L), ahora + CoronaEquilibrio.RECARGA), Math.min(m.eclipseHasta.getOrDefault(id, 0L), ahora + Eclipse.RECARGA));
        });
    }

    /** Cuándo puede volver a levantar una defensa. */
    public static long defensaHasta(ServerPlayer quien) {
        return memoria(quien).defensaHasta.getOrDefault(quien.getUUID(), 0L);
    }

    public static void intentar(ServerPlayer quien, int poder) {
        if (poder < 1 || poder > 3 || !vale(quien) || !conoce(quien)) return;
        var e = suyo(quien);
        if (!e.activar(ahora(quien), Poder.values()[poder], true)) return;
        memoria(quien).defensaHasta.put(quien.getUUID(), e.estado(ahora(quien)).disponible());
        memoria(quien).setDirty();
        enviar(quien, e, CUENTA, -1, null);
    }

    /** Lo que pega en todo un lugar, venga de quien venga, no es un golpe que se pueda detener con la mano. */
    static void deArea(Runnable golpe) {
        boolean antes = area;
        area = true;
        try {
            golpe.run();
        } finally {
            area = antes;
        }
    }

    /** Por delante, un golpe de cerca; o algo que vino volando. Lo demás no se detiene: ni zonas, ni magia, ni explosiones, ni espinas. */
    private static Tipo tipo(ServerPlayer quien, LivingEntity enemigo, DamageSource origen) {
        if (area || origen.is(DamageTypeTags.IS_EXPLOSION)) return Tipo.EXCLUIDO;
        if (origen.is(DamageTypeTags.IS_PROJECTILE)) return Tipo.PROYECTIL;
        boolean cerca = quien.distanceTo(enemigo) - enemigo.getBbWidth() / 2 <= ALCANCE;
        return origen.getDirectEntity() == enemigo && cerca && (origen.is(DamageTypes.MOB_ATTACK) || origen.is(DamageTypes.MOB_ATTACK_NO_AGGRO)) ? Tipo.CUERPO : Tipo.EXCLUIDO;
    }

    @SubscribeEvent
    static void apunta(AttackEntityEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer quien) BLANCOS.put(quien.getUUID(), new Blanco(evento.getTarget().getId(), ahora(quien)));
    }

    @SubscribeEvent
    static void dispara(EntityJoinLevelEvent evento) {
        if (evento.getLevel().isClientSide || evento.loadedFromDisk() || !(evento.getEntity() instanceof AbstractArrow flecha) || !(flecha.getOwner() instanceof ServerPlayer quien)) return;
        var con = flecha.getWeaponItem();
        if (con == null || !con.is(Reliquias.ARCO.get())) return;
        var e = VIVOS.get(quien.getUUID());
        if (e != null && e.activo(ahora(quien))) DISPAROS.putIfAbsent(flecha, e.inicio());
    }

    /** Después de armaduras, encantamientos y escudos: solo cuenta lo que de verdad iba a doler. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void golpe(LivingDamageEvent.Pre evento) {
        var origen = evento.getSource();
        if (reflejando || evento.getNewDamage() <= 0 || origen.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || origen.is(DamageTypeTags.BYPASSES_ARMOR)) return;
        if (evento.getEntity() instanceof ServerPlayer quien) {
            if (origen.getEntity() instanceof LivingEntity enemigo && enemigo instanceof Enemy && !quien.isAlliedTo(enemigo)) recibe(evento, quien, enemigo);
        } else if (origen.getEntity() instanceof ServerPlayer quien && evento.getEntity() instanceof Enemy && !quien.isAlliedTo(evento.getEntity())) pega(evento, quien);
    }

    private static void recibe(LivingDamageEvent.Pre evento, ServerPlayer quien, LivingEntity enemigo) {
        var e = VIVOS.get(quien.getUUID());
        if (e == null || !vale(quien)) return;
        var tipo = tipo(quien, enemigo, evento.getSource());
        if (tipo == Tipo.EXCLUIDO) return;
        long ahora = ahora(quien);
        var mano = quien.getMainHandItem();
        var arma = mano.is(Reliquias.LUNARIS.get()) ? Arma.LUNARIS : mano.is(Reliquias.ARCO.get()) ? Arma.ARCO : Arma.OTRA;
        boolean cubierto = e.estado(ahora).activo() != Poder.NINGUNO;
        var g = e.recibir(ahora, tipo, e.resistir(ahora, evento.getNewDamage()), true, conoce(quien), arma);
        evento.setNewDamage((float) g.recibido());
        if (g.evitado() <= 0) {
            // Gastó la defensa contra lo que no era: también tiene que verse.
            if (cubierto) enviar(quien, e, CUENTA, -1, null);
            return;
        }
        if (e.abierto()) {
            memoria(quien).eclipseHasta.put(quien.getUUID(), e.listo());
            memoria(quien).setDirty();
            enviar(quien, e, ABRE, ahora, null);
            Logros.dar(quien, Logros.EQUILIBRIO);
            if (!memoria(quien).vocesEclipse.contains(quien.getUUID())) {
                PRIMERA.put(quien.getUUID(), new Primera(ahora, -1));
                quien.playNotifySound(Sonidos.EE_UNION.get(), SoundSource.PLAYERS, BAJO, 1);
                jurar(quien, ahora);
            } else suena(quien, Sonidos.EE_UNION.get());
            quien.displayClientMessage(Component.translatable("ee.moonlight_cielo.elige"), true);
        } else {
            enviar(quien, e, CUENTA, -1, null);
            suena(quien, g.defensa() == Poder.SOMBRA ? Sonidos.EE_GUARDIA.get() : Sonidos.EE_VELO.get());
        }
        if (g.respuesta() > 0) {
            reflejando = true;
            try {
                enemigo.hurt(quien.damageSources().thorns(quien), (float) g.respuesta());
            } finally {
                reflejando = false;
            }
        }
    }

    /** «My shadow… And my light… Are yours.» Una sola vez por persona y por mundo. No detiene nada: si Aelyra está hablando, espera a que termine. */
    private static void jurar(ServerPlayer quien, long ahora) {
        var p = PRIMERA.get(quien.getUUID());
        if (p == null) return;
        if (p.voz >= 0) {
            if (ahora > p.voz + DURA_VOZ && ahora > p.abrio + 11) PRIMERA.remove(quien.getUUID());
            return;
        }
        var pelea = Encuentro.actual();
        if (ahora < p.abrio + ESPERA_VOZ && pelea != null && pelea.dialogo.habla() && pelea.presentes().contains(quien)) return;
        PRIMERA.put(quien.getUUID(), new Primera(p.abrio, ahora));
        memoria(quien).vocesEclipse.add(quien.getUUID());
        // Se guarda enseguida: ni un corte de luz hace que se repita.
        memoria(quien).asegurar(quien.server);
        quien.playNotifySound(Sonidos.EE_JURAMENTO.get(), SoundSource.VOICE, VOZ, 1);
    }

    /** Se calla si se corta a la mitad. Lo oído, oído está. */
    private static void callar(ServerPlayer quien) {
        var p = PRIMERA.remove(quien.getUUID());
        if (p != null && p.voz >= 0 && ahora(quien) <= p.voz + DURA_VOZ)
            quien.connection.send(new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(Sonidos.EE_JURAMENTO.getId(), SoundSource.VOICE));
    }

    private static void pega(LivingDamageEvent.Pre evento, ServerPlayer quien) {
        var e = VIVOS.get(quien.getUUID());
        long ahora = ahora(quien);
        if (e == null || !e.activo(ahora) || !vale(quien)) return;
        var origen = evento.getSource();
        var blanco = evento.getEntity();
        long inicio = e.inicio();
        boolean arco = origen.getDirectEntity() instanceof AbstractArrow flecha && DISPAROS.getOrDefault(flecha, -1L) == inicio;
        boolean hoja = origen.getDirectEntity() == quien && origen.is(DamageTypes.PLAYER_ATTACK) && quien.getMainHandItem().is(Reliquias.LUNARIS.get())
            && new Blanco(blanco.getId(), ahora).equals(BLANCOS.get(quien.getUUID()));
        if (!hoja && !arco) return;
        float golpe = e.atacar(ahora, evento.getNewDamage());
        var r = e.impacto(ahora, arco ? Arma.ARCO : Arma.LUNARIS, inicio, true);
        if (r.extraSolicitado() <= 0) return;
        // La vida de Aelyra va en otra escala: sin esto, los cuatro puntos valdrían más cuantas más personas peleen.
        evento.setNewDamage(golpe + (float) r.extraSolicitado() * (blanco instanceof Aelyra ella ? ella.escala() : 1));
        enviar(quien, e, arco ? DEUDA_ARCO : DEUDA_LUNARIS, inicio, punto(blanco, quien, origen.getDirectEntity()));
        suena(quien, Sonidos.EE_DEUDA.get());
    }

    /** Dónde entró el golpe, en el borde del blanco. Queda fijo ahí, aunque el blanco se mueva o desaparezca. */
    private static Vec3 punto(LivingEntity blanco, ServerPlayer quien, Entity conQue) {
        var caja = blanco.getBoundingBox();
        Vec3 desde = conQue == quien ? quien.getEyePosition() : conQue.position(), hacia = conQue == quien ? quien.getLookAngle().scale(8) : conQue.getDeltaMovement().scale(2);
        return caja.clip(desde, desde.add(hacia)).or(() -> caja.clip(desde, caja.getCenter())).orElse(caja.getCenter());
    }

    // ------------------------------------------------------------- el tiempo y los cortes

    @SubscribeEvent
    static void tick(PlayerTickEvent.Pre evento) {
        if (!(evento.getEntity() instanceof ServerPlayer quien)) return;
        var e = VIVOS.get(quien.getUUID());
        if (e == null) return;
        if (!vale(quien)) {
            quitar(quien);
            return;
        }
        long ahora = ahora(quien), inicio = e.inicio();
        if (e.abierto() && ahora == inicio + 11) {
            var p = PRIMERA.get(quien.getUUID());
            quien.playNotifySound(Sonidos.EE_AMPARO.get(), SoundSource.PLAYERS, p != null && p.abrio == inicio ? BAJO : FUERZA, 1);
        }
        jurar(quien, ahora);
        var r = e.paso(ahora, true);
        if (r.curacionSolicitada() <= 0) return;
        quien.heal((float) r.curacionSolicitada());
        enviar(quien, e, TREGUA, inicio, null);
        suena(quien, Sonidos.EE_TREGUA.get());
    }

    /** Se pierden marcas y alas. El secreto y las recargas quedan. */
    private static void quitar(ServerPlayer quien) {
        callar(quien);
        BLANCOS.remove(quien.getUUID());
        var e = VIVOS.remove(quien.getUUID());
        if (e == null) return;
        long inicio = e.inicio();
        e.cancelar(ahora(quien));
        enviar(quien, e, CANCELA, inicio, null);
    }

    private static void recargas(ServerPlayer quien) {
        long listo = memoria(quien).eclipseHasta.getOrDefault(quien.getUUID(), 0L), vuelve = memoria(quien).defensaHasta.getOrDefault(quien.getUUID(), 0L);
        if (Math.max(listo, vuelve) > ahora(quien)) mandar(quien, new Vista(quien.getUUID(), CUENTA, -1, -1, 0, 0, listo, 0, 0, vuelve, null), false);
    }

    @SubscribeEvent
    static void entra(PlayerEvent.PlayerLoggedInEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer quien) recargas(quien);
    }

    /** Quien llega a la mitad ve las alas en el momento en que van. */
    @SubscribeEvent
    static void ve(PlayerEvent.StartTracking evento) {
        if (!(evento.getEntity() instanceof ServerPlayer mira) || !(evento.getTarget() instanceof ServerPlayer quien)) return;
        var e = VIVOS.get(quien.getUUID());
        if (e == null || !e.activo(ahora(quien)) || !vale(quien) || !mira.connection.hasChannel(Vista.ID)) return;
        PacketDistributor.sendToPlayer(mira, new Vista(quien.getUUID(), ABRE, e.inicio(), -1, 0, 0, 0, 0, 0, 0, null));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void muere(LivingDeathEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer quien) quitar(quien);
    }

    @SubscribeEvent
    static void sale(PlayerEvent.PlayerLoggedOutEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer quien) quitar(quien);
    }

    @SubscribeEvent
    static void cambia(PlayerEvent.PlayerChangedDimensionEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer quien) quitar(quien);
    }

    @SubscribeEvent
    static void cerro(ServerStoppedEvent evento) {
        PRIMERA.clear();
        VIVOS.clear();
        DISPAROS.clear();
        BLANCOS.clear();
        reflejando = area = false;
    }
}
