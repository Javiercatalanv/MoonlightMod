package moonlight.cielo.celestial;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Sonidos;
import moonlight.cielo.celestial.MemoriaCelestial.Estado;
import moonlight.cielo.logica.celestial.Recuerdos;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * La visita de quien ya venció a Aelyra y vuelve a abrir el santuario. Va de a una persona: el servidor decide qué encontró y se lo cuenta
 * solo a ella. Termina al salir y apenas alguien invoca a Aelyra. No da objetos ni toca el mundo.
 */
public final class Visita {
    private static final Map<UUID, Visita> VAN = new HashMap<>();

    private long inicio, aparicion = -1, lanza = -1;

    /** Lo que ve esa persona. Sin visita, `inicio` es negativo. */
    public record Aviso(long inicio, int hallazgos, long aparicion, long lanza) implements CustomPacketPayload {
        public static final Aviso NADA = new Aviso(-1, 0, -1, -1);
        public static final Type<Aviso> TIPO = new Type<>(MoonLightCielo.id("visita"));
        public static final StreamCodec<FriendlyByteBuf, Aviso> CODEC = StreamCodec.of((salida, a) -> {
            salida.writeLong(a.inicio);
            salida.writeByte(a.hallazgos);
            salida.writeLong(a.aparicion);
            salida.writeLong(a.lanza);
        }, entrada -> new Aviso(entrada.readLong(), entrada.readByte(), entrada.readLong(), entrada.readLong()));

        @Override
        public Type<Aviso> type() {
            return TIPO;
        }
    }

    /** Lanzó la piedra llevando la corona y el alma. */
    private boolean candidato;
    /** En qué tick del lanzamiento cae el noveno rebote. */
    static final int NOVENO = 116;

    private Visita() {}

    /** Entró por el altar con el santuario en calma. Solo cuenta para quien ya venció. */
    static void empezar(ServerPlayer quien) {
        if (Acceso.victorias(quien.getServer(), quien.getUUID()) == 0) return;
        abrir(quien);
        Logros.dar(quien, Logros.NOVENA_NOCHE);
    }

    /** Para probarla sin haber vencido, desde cero. Falso si no está adentro y en calma. */
    static boolean probar(ServerPlayer quien) {
        if (!sirve(quien)) return false;
        var memoria = MemoriaCelestial.de(quien.getServer());
        memoria.recuerdos.remove(quien.getUUID());
        memoria.setDirty();
        abrir(quien);
        return true;
    }

    private static void abrir(ServerPlayer quien) {
        var nueva = new Visita();
        nueva.inicio = quien.level().getGameTime();
        VAN.put(quien.getUUID(), nueva);
        nueva.avisar(quien);
        quien.displayClientMessage(dice("visita"), false);
    }

    /** Lo que ha encontrado esa persona, entre todas sus visitas. */
    public static int hallazgos(ServerPlayer quien) {
        return MemoriaCelestial.de(quien.getServer()).recuerdos.getOrDefault(quien.getUUID(), 0);
    }

    /** Si está de visita ahora. */
    public static boolean de(ServerPlayer quien) {
        return VAN.containsKey(quien.getUUID());
    }

    private void avisar(ServerPlayer quien) {
        manda(quien, new Aviso(inicio, hallazgos(quien), aparicion, lanza));
    }

    private static void manda(ServerPlayer quien, Aviso que) {
        if (quien.connection.hasChannel(Aviso.TIPO)) PacketDistributor.sendToPlayer(quien, que);
    }

    private static boolean sirve(ServerPlayer quien) {
        return quien.level().dimension() == Santuario.LLAVE && quien.hasData(Celestial.REGRESO) && Acceso.estado(quien.getServer()) == Estado.ABIERTO && Encuentro.actual() == null;
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post evento) {
        if (VAN.isEmpty()) return;
        var servidor = evento.getServer();
        VAN.keySet().removeIf(id -> {
            var quien = servidor.getPlayerList().getPlayer(id);
            // Quien se desconectó sigue en la misma visita si vuelve antes de que se acabe.
            if (quien == null) return Acceso.estado(servidor) != Estado.ABIERTO;
            if (sirve(quien)) {
                VAN.get(id).noveno(quien);
                return false;
            }
            manda(quien, Aviso.NADA);
            return true;
        });
    }

    /** Al noveno rebote se mira otra vez lo que lleva. Si le falta algo, o no estaba en ese momento, puede lanzar otra. */
    private void noveno(ServerPlayer quien) {
        long va = quien.level().getGameTime() - lanza;
        if (!candidato || va < NOVENO) return;
        candidato = false;
        if (va == NOVENO && Juramento.apto(quien)) Juramento.descubrir(quien);
    }

    @SubscribeEvent
    static void vuelve(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent evento) {
        var visita = VAN.get(evento.getEntity().getUUID());
        if (visita != null && evento.getEntity() instanceof ServerPlayer quien && sirve(quien)) visita.avisar(quien);
    }

    @SubscribeEvent
    static void cerro(ServerStoppedEvent evento) {
        VAN.clear();
    }

    @SubscribeEvent
    static void toca(PlayerInteractEvent.RightClickBlock evento) {
        if (evento.getHand() != InteractionHand.MAIN_HAND || !(evento.getEntity() instanceof ServerPlayer quien)) return;
        var visita = VAN.get(quien.getUUID());
        if (visita == null || !sirve(quien) || quien.isSpectator()) return;
        var c = Santuario.centro();
        var toca = evento.getHitVec().getLocation().subtract(c);
        var esta = quien.position().subtract(c);
        for (var lugar : Recuerdos.values()) {
            if (!lugar.seVe(hallazgos(quien)) || !lugar.es(toca.x, toca.z) || !lugar.alcanza(esta.x, esta.y, esta.z) || !libre(quien, evento.getHitVec().getLocation())) continue;
            visita.encuentra(quien, lugar);
            evento.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
            evento.setCanceled(true);
            return;
        }
    }

    private static boolean libre(ServerPlayer quien, Vec3 donde) {
        var ojo = quien.getEyePosition();
        var choca = quien.level().clip(new ClipContext(ojo, donde.add(0, 0.1, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, quien));
        return choca.getType() == HitResult.Type.MISS || choca.getLocation().distanceTo(donde) < 0.6;
    }

    private void encuentra(ServerPlayer quien, Recuerdos lugar) {
        long ahora = quien.level().getGameTime();
        // Una cosa a la vez: ni dos pares de siluetas, ni dos piedras.
        if (aparicion >= 0 && ahora - aparicion < Recuerdos.ORILLA || lanza >= 0 && ahora - lanza < Recuerdos.NOVENA) return;
        var memoria = MemoriaCelestial.de(quien.getServer());
        int habia = hallazgos(quien), hay = habia | lugar.bit();
        boolean nuevo = hay != habia, vencio = Acceso.victorias(quien.getServer(), quien.getUUID()) > 0;
        if (vencio && Recuerdos.ESTANQUE.seVe(hay)) Logros.dar(quien, Logros.FAROL_APAGADO);
        if (nuevo) {
            memoria.recuerdos.put(quien.getUUID(), hay);
            memoria.asegurar(quien.getServer());
        }
        if (lugar != Recuerdos.ESTANQUE) {
            quien.displayClientMessage(dice("grabado_" + lugar.name().toLowerCase(java.util.Locale.ROOT)), false);
            suena(quien, Sonidos.AELYRA_INSCRIPCION.get(), 0.6F);
            if (nuevo && Recuerdos.ESTANQUE.seVe(hay)) quien.displayClientMessage(dice("estanque_aparece"), false);
        } else if (nuevo || aparicion < 0) {
            // La primera vez de cada visita, los dos aparecen en la orilla.
            aparicion = ahora;
            suena(quien, Sonidos.AELYRA_ESPEJO.get(), 0.6F);
            quien.displayClientMessage(dice("estanque"), false);
        } else {
            lanza = ahora;
            candidato = vencio && Juramento.apto(quien);
            if (vencio) Logros.dar(quien, Logros.CUENTAS_DEL_REY);
            suena(quien, Sonidos.AELYRA_NUEVE_REBOTES.get(), 0.39F);
        }
        avisar(quien);
    }

    /** Solo para esa persona. */
    private static void suena(ServerPlayer quien, SoundEvent que, float volumen) {
        quien.playNotifySound(que, SoundSource.AMBIENT, volumen, 1);
    }

    private static Component dice(String clave) {
        return Component.translatable("mensaje.moonlight_cielo." + clave).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC);
    }
}
