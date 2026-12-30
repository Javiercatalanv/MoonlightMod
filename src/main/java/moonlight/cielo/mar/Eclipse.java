package moonlight.cielo.mar;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import moonlight.cielo.Sonidos;
import moonlight.cielo.criatura.Criaturas;
import moonlight.cielo.criatura.Sombra;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Apaga las cuatro estrellas de la arena, y mientras falte alguna nada le hace daño. Con todas
 * encendidas baja al suelo, débil, por un rato. Ataca con rayos que avisan dónde van a caer y con una
 * onda por el suelo que se esquiva saltando. Pelea en tres fases, y ningún golpe salta de una a otra:
 * entero; partido en dos; y convertido en un sol y una luna, cada uno con su ataque propio.
 *
 * Las dos mitades son dos de estas criaturas. Una es la guía: lleva la cuenta de los faroles, la onda y la
 * fase para ambas. Si cae, la otra toma su lugar.
 */
public final class Eclipse extends Monster {
    private static final EntityDataAccessor<Boolean> DEBIL = SynchedEntityData.defineId(Eclipse.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> FORMA = SynchedEntityData.defineId(Eclipse.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> AGOTADO = SynchedEntityData.defineId(Eclipse.class, EntityDataSerializers.BOOLEAN);
    /** En qué va su ataque propio: al sol, cuántas esquirlas le quedan; a la luna, si carga o dispara. */
    private static final EntityDataAccessor<Integer> ATAQUE = SynchedEntityData.defineId(Eclipse.class, EntityDataSerializers.INT);
    /** Hasta dónde llega el rayo de la luna, contado desde sus pies. */
    private static final EntityDataAccessor<Vector3f> RAYO_HASTA = SynchedEntityData.defineId(Eclipse.class, EntityDataSerializers.VECTOR3);
    /** Instantánea exclusivamente visual de avisos, impactos y onda. No interviene en los golpes. */
    private static final EntityDataAccessor<String> EFECTOS = SynchedEntityData.defineId(Eclipse.class, EntityDataSerializers.STRING);
    public static final int ENTERO = 0, MITAD = 1, SOL = 2, LUNA = 3;
    /** El porte de cada forma, contra el entero. */
    private static final float[] PORTE = {1, 0.65F, 0.7F, 0.7F};
    /** Por fase, en ticks: cuánto queda débil, cada cuánto ataca y cada cuánto se apaga un farol. */
    private static final int[] TIEMPO_DEBIL = {260, 230, 200};
    private static final int[] ENTRE_RAYOS = {42, 36, 30};
    private static final int[] APAGA_UNO = {0, 300, 220};
    private static final int[] SOMBRAS = {3, 4, 6};
    private static final int ENTRE_ONDAS = 170;
    private static final double ALCANCE_ONDA = 17;
    public static final int AVISO = 26;
    public static final int DURA_IMPACTO = 9;
    public static final double GOLPE = 2.3;
    private static final int SOLO = 600;

    /** Dónde caerá un rayo y cuánto falta. */
    private static final class Marca {
        final Vec3 donde;
        int falta = AVISO;

        Marca(Vec3 donde) {
            this.donde = donde;
        }
    }

    private final ServerBossEvent barra =
        new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
    private final List<Marca> marcas = new ArrayList<>();
    private final List<Marca> impactosVisuales = new ArrayList<>();
    /** Las marcas positivas aún son avisos; las de cero o negativas ya impactaron. */
    public record AvisoVisual(Vec3 donde, int falta) {}
    private List<AvisoVisual> avisosCliente = List.of();
    private Vec3 centroOndaCliente = Vec3.ZERO;
    private float radioOndaCliente = -1;
    private int efectosDesde;
    private boolean pendienteVisual;
    private BlockPos altar;
    private int debil;
    private int fase;
    /** Radio de la onda que va por el suelo, o negativo si no hay. */
    private double onda = -1;
    private int desdeOnda;
    private int apagando;
    private boolean sinPiso;
    private int solo;
    private boolean guia = true;
    /** La que nació al partirse: va al otro lado del altar, y termina de luna. */
    private boolean segunda;
    /** La otra mitad, o nulo si está entero. */
    private UUID otra;
    private int sinGuia;
    private final AtaqueAstro astro = new AtaqueAstro(this);
    private int ataqueDesde;

    public Eclipse(EntityType<? extends Eclipse> tipo, Level mundo) {
        super(tipo, mundo);
        setNoGravity(true);
        noPhysics = true;
        xpReward = 300;
    }

    public static AttributeSupplier.Builder atributos() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 260).add(Attributes.ARMOR, 4)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 48);
    }

    static boolean hay(ServerLevel mundo, BlockPos altar) {
        // Al volver a cargar la zona, los bloques llegan antes que las criaturas: hasta saberlo, se cuenta como que sí.
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            int cx = (altar.getX() >> 4) + x, cz = (altar.getZ() >> 4) + z;
            if (mundo.hasChunk(cx, cz) && !mundo.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(cx, cz))) return true;
        }
        return !mundo.getEntitiesOfClass(Eclipse.class, new AABB(altar).inflate(64)).isEmpty();
    }

    /** Vino por los cuatro cristales: el altar lo recuerda hasta que lo venzan. */
    public static void pagado(ServerLevel mundo, BlockPos altar) {
        AltarBloque.anota(mundo, altar, true, false);
    }

    /** Quienes hicieron algo por vencerlo: lo hirieron o encendieron una estrella. Las dos mitades recuerdan a los mismos. */
    private final java.util.Set<UUID> participantes = new java.util.LinkedHashSet<>();

    static void ayudo(ServerLevel mundo, BlockPos farol, UUID quien) {
        for (var cada : mundo.getEntitiesOfClass(Eclipse.class, new AABB(farol).inflate(64))) cada.participantes.add(quien);
    }

    /** Falso si ya hay uno peleando ahí. */
    public static boolean invocar(ServerLevel mundo, BlockPos altar) {
        if (hay(mundo, altar)) return false;
        var eclipse = Criaturas.ECLIPSE.get().create(mundo);
        if (eclipse == null) return false;
        Islas.arena(mundo, altar);
        Islas.faroles(mundo, altar, false);
        eclipse.altar = altar.immutable();
        eclipse.moveTo(altar.getX() + 0.5, altar.getY() + 9, altar.getZ() + 0.5, 180, 0);
        // Más vida mientras más personas: 240 más 120 por cada una.
        int personas = Math.max(1, eclipse.cerca(48).size());
        eclipse.getAttribute(Attributes.MAX_HEALTH).setBaseValue(240 + 120 * personas);
        eclipse.setHealth(eclipse.getMaxHealth());
        mundo.addFreshEntity(eclipse);
        mundo.playSound(null, altar, Sonidos.ECLIPSE.get(), SoundSource.HOSTILE, 5F, 0.8F);
        return true;
    }

    /** Para probar: la pelea que hay en ese altar pasa a esa fase, de 0 a 2. */
    public static void adelantar(ServerLevel mundo, BlockPos altar, int hasta) {
        for (var eclipse : mundo.getEntitiesOfClass(Eclipse.class, new AABB(altar).inflate(64))) {
            if (!eclipse.guia || !eclipse.isAlive()) continue;
            while (eclipse.fase < hasta) {
                var otra = eclipse.otra();
                eclipse.setHealth(0);
                if (otra != null) otra.setHealth(0);
                eclipse.cambiarDeFase(mundo, otra);
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        super.defineSynchedData(datos);
        datos.define(DEBIL, false);
        datos.define(FORMA, ENTERO);
        datos.define(AGOTADO, false);
        datos.define(ATAQUE, 0);
        datos.define(RAYO_HASTA, new Vector3f());
        datos.define(EFECTOS, "");
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> cual) {
        super.onSyncedDataUpdated(cual);
        if (FORMA.equals(cual)) refreshDimensions();
        if (ATAQUE.equals(cual)) ataqueDesde = tickCount;
        if (EFECTOS.equals(cual) && level().isClientSide) leerEfectos();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose postura) {
        return super.getDefaultDimensions(postura).scale(porte());
    }

    @Override
    protected Component getTypeName() {
        return switch (forma()) {
            case SOL -> Component.translatable("entity.moonlight_cielo.eclipse_sol");
            case LUNA -> Component.translatable("entity.moonlight_cielo.eclipse_luna");
            default -> super.getTypeName();
        };
    }

    public int forma() {
        return entityData.get(FORMA);
    }

    public float porte() {
        return PORTE[forma()];
    }

    /** Ya perdió todo lo que podía en esta fase, y espera a su otra mitad. */
    public boolean agotado() {
        return entityData.get(AGOTADO);
    }

    public int ataque() {
        return entityData.get(ATAQUE);
    }

    void ataque(int cual) {
        entityData.set(ATAQUE, cual);
    }

    /** Ticks desde que cambió `ataque()`. */
    public float desdeAtaque(float parcial) {
        return tickCount - ataqueDesde + parcial;
    }

    public Vec3 rayoHasta() {
        return new Vec3(entityData.get(RAYO_HASTA));
    }

    void apuntar(Vec3 hasta) {
        entityData.set(RAYO_HASTA, hasta.toVector3f());
    }

    public List<AvisoVisual> avisosVisuales() { return avisosCliente; }

    /** No se adelanta el impacto en el cliente: solo termina el aviso cuando lo confirma el servidor. */
    public float faltaVisual(AvisoVisual aviso, float parcial) {
        float falta = aviso.falta() - Math.max(0, tickCount - efectosDesde + parcial);
        return aviso.falta() > 0 ? Math.max(0.01F, falta) : Math.min(0F, falta);
    }

    public Vec3 centroOndaVisual() { return centroOndaCliente; }

    public float radioOndaVisual(float parcial) {
        if (radioOndaCliente < 0) return -1;
        return (float) Math.min(ALCANCE_ONDA, radioOndaCliente + 0.42 * Mth.clamp(tickCount - efectosDesde + parcial, 0, 2));
    }

    // Coordenadas mundiales a centésimas de bloque, en base 36 para enviar lotes compactos.
    private static void escribirPunto(StringBuilder datos, Vec3 punto) {
        datos.append(Long.toString(Math.round(punto.x * 100), 36)).append(',')
            .append(Long.toString(Math.round(punto.y * 100), 36)).append(',')
            .append(Long.toString(Math.round(punto.z * 100), 36));
    }

    private static Vec3 leerPunto(String[] campos) {
        return new Vec3(Long.parseLong(campos[1], 36) / 100.0, Long.parseLong(campos[2], 36) / 100.0,
            Long.parseLong(campos[3], 36) / 100.0);
    }

    private void sincronizarEfectos() {
        if (!pendienteVisual && tickCount % 2 != 0) return;
        pendienteVisual = false;
        var datos = new StringBuilder();
        if (guia && onda >= 0 && altar != null) {
            datos.append("o,");
            escribirPunto(datos, Vec3.atBottomCenterOf(altar));
            datos.append(',').append(Math.round(onda * 100)).append(';');
        }
        // Prioridad al aviso de daño próximo. Se conserva el respaldo de partículas aun con muchos jugadores.
        for (var lista : List.of(marcas, impactosVisuales)) {
            for (var marca : lista) {
                if (datos.length() > 28000) break;
                datos.append("m,");
                escribirPunto(datos, marca.donde);
                datos.append(',').append(marca.falta).append(';');
            }
        }
        entityData.set(EFECTOS, datos.toString());
    }

    private void leerEfectos() {
        efectosDesde = tickCount;
        var avisos = new ArrayList<AvisoVisual>();
        radioOndaCliente = -1;
        centroOndaCliente = Vec3.ZERO;
        try {
            for (var parte : entityData.get(EFECTOS).split(";")) {
                if (parte.isEmpty()) continue;
                var campos = parte.split(",");
                if (campos.length != 5) continue;
                var punto = leerPunto(campos);
                int valor = Integer.parseInt(campos[4]);
                if ("o".equals(campos[0])) {
                    centroOndaCliente = punto;
                    radioOndaCliente = valor / 100F;
                } else if ("m".equals(campos[0])) avisos.add(new AvisoVisual(punto, valor));
            }
        } catch (NumberFormatException ignorado) {
            // Un recurso solo visual defectuoso no debe interrumpir el combate.
        }
        avisosCliente = List.copyOf(avisos);
    }

    Vec3 centro() {
        return position().add(0, getBbHeight() / 2, 0);
    }

    /** La otra mitad, si sigue peleando. */
    private Eclipse otra() {
        return otra != null && ((ServerLevel) level()).getEntity(otra) instanceof Eclipse eclipse && eclipse.isAlive() ? eclipse : null;
    }

    public boolean debil() {
        return entityData.get(DEBIL);
    }

    List<ServerPlayer> cerca(double radio) {
        var centro = altar == null ? position() : Vec3.atCenterOf(altar);
        return ((ServerLevel) level()).getPlayers(persona -> persona.isAlive() && !persona.isSpectator()
            && persona.position().closerThan(centro, radio));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        var mundo = (ServerLevel) level();
        if (altar == null) altar = blockPosition().below(8);
        var personas = cerca(40);
        var otra = otra();
        // Las mitades parten con la barra donde la dejó el entero.
        barra.setProgress(Mth.clamp(getHealth() / getMaxHealth() * (fase == 0 ? 1 : 2 / 3F), 0, 1));
        if (!guia) {
            sinGuia = otra == null ? sinGuia + 1 : 0;
            if (sinGuia > 40) guia = true;
        }
        if (guia && !guiar(mundo, personas, otra)) return;

        boolean baja = debil > 0;
        double lejos = fase == 0 ? baja ? 3 : 6 : baja ? 4.2 : 6.5;
        double giro = mundo.getGameTime() * (baja ? 0.008 : 0.022) + (segunda ? Math.PI : 0);
        var destino = Vec3.atBottomCenterOf(altar).add(Math.cos(giro) * lejos, baja ? 0.6 + 0.3 * Math.sin(tickCount * 0.1) : 7.5, Math.sin(giro) * lejos);
        setDeltaMovement(getDeltaMovement().scale(0.8).add(destino.subtract(position()).scale(0.03)));

        var mira = level().getNearestPlayer(this, 48);
        if (mira != null) {
            float hacia = (float) (Mth.atan2(mira.getZ() - getZ(), mira.getX() - getX()) * Mth.RAD_TO_DEG) - 90;
            setYRot(Mth.rotLerp(0.15F, getYRot(), hacia));
            yBodyRot = yHeadRot = getYRot();
        }
        rayos(mundo, personas, otra);
        if (fase == 2 && !baja) astro.tick(mundo, personas);
        else astro.cortar();
        sincronizarEfectos();
    }

    /** Lo que se lleva una sola vez por pelea. Falso si la pelea terminó. */
    private boolean guiar(ServerLevel mundo, List<ServerPlayer> personas, Eclipse otra) {
        // Si todos se van o mueren, no se queda esperando para siempre.
        solo = personas.isEmpty() ? solo + 1 : 0;
        if (solo > SOLO) {
            Islas.faroles(mundo, altar, true);
            if (otra != null) otra.discard();
            discard();
            if (altar != null) AltarBloque.devolver(mundo, altar);
            return false;
        }
        int luces = Islas.encendidos(mundo, altar);
        if (debil == 0 && luces == 4) debilitar(mundo);
        else if (debil > 0 && fase < 2 && terminado() && (otra == null || otra.terminado())) cambiarDeFase(mundo, otra);
        else if (debil > 0 && --debil == 0) recuperar(mundo);
        if (debil == 0) apagarUno(mundo, luces);
        onda(mundo, personas);
        // La mitad nueva aún no existe para `otra` en el tick en que nace.
        otra = otra();
        ponerse(debil);
        if (otra != null) otra.ponerse(debil);
        return true;
    }

    private void ponerse(int cuanto) {
        debil = cuanto;
        entityData.set(DEBIL, cuanto > 0);
        entityData.set(AGOTADO, fase == 1 && terminado());
        barra.setColor(cuanto > 0 ? BossEvent.BossBarColor.WHITE : switch (forma()) {
            case SOL -> BossEvent.BossBarColor.YELLOW;
            case LUNA -> BossEvent.BossBarColor.BLUE;
            default -> BossEvent.BossBarColor.PURPLE;
        });
    }

    private boolean terminado() {
        return getHealth() <= piso() + 0.01F;
    }

    /** La vida con que termina esta fase. Hasta ahí llega el daño, por fuerte que sea el golpe. */
    private float piso() {
        return fase == 0 ? getMaxHealth() * 2 / 3 : fase == 1 ? getMaxHealth() / 2 : 0;
    }

    @Override
    public void setHealth(float vida) {
        super.setHealth(altar == null || sinPiso || level().isClientSide ? vida : Math.max(vida, piso()));
    }

    private void cambiarDeFase(ServerLevel mundo, Eclipse otra) {
        fase++;
        if (fase == 1) {
            partir(mundo);
        } else {
            tomar(SOL);
            estallar(mundo);
            if (otra != null) {
                otra.fase = fase;
                otra.tomar(LUNA);
                otra.estallar(mundo);
            }
        }
        debil = 0;
        recuperar(mundo);
        avisar("mensaje.moonlight_cielo.eclipse_fase" + fase);
    }

    /** Lo que le queda de vida se reparte entre las dos mitades. */
    private void partir(ServerLevel mundo) {
        float mitad = getMaxHealth() / 3;
        var nueva = Criaturas.ECLIPSE.get().create(mundo);
        if (nueva == null) return;
        nueva.fase = fase;
        nueva.altar = altar;
        nueva.participantes.addAll(participantes);
        nueva.guia = false;
        nueva.segunda = true;
        nueva.otra = getUUID();
        otra = nueva.getUUID();
        nueva.moveTo(getX(), getY(), getZ(), getYRot(), 0);
        for (var cada : new Eclipse[] {this, nueva}) {
            cada.tomar(MITAD);
            cada.xpReward = 150;
            cada.getAttribute(Attributes.MAX_HEALTH).setBaseValue(mitad);
            cada.setHealth(mitad);
        }
        mundo.addFreshEntity(nueva);
        estallar(mundo);
    }

    private void tomar(int forma) {
        entityData.set(FORMA, forma);
        barra.setName(getDisplayName());
    }

    private void estallar(ServerLevel mundo) {
        var centro = centro();
        mundo.sendParticles(ParticleTypes.EXPLOSION, centro.x, centro.y, centro.z, 8, 1.4, 1.4, 1.4, 0);
        mundo.sendParticles(forma() == SOL ? ParticleTypes.FLAME : forma() == LUNA ? ParticleTypes.END_ROD : ParticleTypes.WITCH,
            centro.x, centro.y, centro.z, 160, 1, 1, 1, 0.3);
        mundo.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4F, 0.6F);
    }

    private void avisar(String clave) {
        for (var persona : cerca(48)) persona.displayClientMessage(Component.translatable(clave).withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    /** Desde la segunda fase, demorarse cuesta: se apaga uno de los ya encendidos. */
    private void apagarUno(ServerLevel mundo, int luces) {
        if (APAGA_UNO[fase] == 0 || luces == 0 || luces == 4) {
            apagando = 0;
        } else if (++apagando >= APAGA_UNO[fase]) {
            apagando = 0;
            var farol = Islas.apagarUno(mundo, altar, random);
            if (farol != null) {
                linea(mundo, centro(), Vec3.atCenterOf(farol));
                mundo.playSound(null, farol, Sonidos.RAYO.get(), SoundSource.HOSTILE, 1.5F, 0.6F);
            }
        }
    }

    /** Un anillo que sale del altar. Solo golpea a quien tiene los pies en el suelo cuando pasa. */
    private void onda(ServerLevel mundo, List<ServerPlayer> personas) {
        if (onda < 0) {
            if (fase > 0 && debil == 0 && ++desdeOnda >= ENTRE_ONDAS) lanzarOnda(mundo);
            return;
        }
        double antes = onda;
        onda += 0.42;
        var centro = Vec3.atBottomCenterOf(altar);
        // La onda texturada vive en el cliente; conservamos partículas de respaldo.
        int puntos = Math.min(36, 16 + (int) (onda * 5));
        for (int n = 0; tickCount % 2 == 0 && n < puntos; n++) {
            double giro = n * Math.PI * 2 / puntos;
            mundo.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, centro.x + Math.cos(giro) * onda, centro.y + 0.15, centro.z + Math.sin(giro) * onda,
                1, 0, 0.05, 0, 0);
        }
        for (var persona : personas) {
            double lejos = Math.hypot(persona.getX() - centro.x, persona.getZ() - centro.z);
            if (persona.onGround() && Math.abs(persona.getY() - centro.y) < 1.5 && lejos >= antes - 0.3 && lejos < onda + 0.3
                && persona.hurt(damageSources().indirectMagic(this, this), 8)) {
                persona.push(0, 0.55, 0);
                persona.hurtMarked = true;
            }
        }
        if (onda > ALCANCE_ONDA) {
            onda = -1;
            pendienteVisual = true;
        }
    }

    private void lanzarOnda(ServerLevel mundo) {
        onda = 0;
        pendienteVisual = true;
        desdeOnda = 0;
        mundo.playSound(null, altar, Sonidos.ECLIPSE_ONDA.get(), SoundSource.HOSTILE, 4F, 1F);
    }

    private void debilitar(ServerLevel mundo) {
        debil = TIEMPO_DEBIL[fase];
        mundo.playSound(null, blockPosition(), Sonidos.ECLIPSE_DEBIL.get(), SoundSource.HOSTILE, 4F, 1F);
        for (var farol : Islas.faroles(altar)) linea(mundo, Vec3.atCenterOf(farol), centro());
    }

    private void recuperar(ServerLevel mundo) {
        Islas.faroles(mundo, altar, false);
        mundo.playSound(null, blockPosition(), Sonidos.ECLIPSE.get(), SoundSource.HOSTILE, 5F, 1F);
        lanzarOnda(mundo);
        int hay = mundo.getEntitiesOfClass(Sombra.class, new AABB(altar).inflate(32)).size();
        for (int n = hay; n < Math.min(SOMBRAS[fase], hay + 2 + fase); n++) {
            var sombra = Criaturas.SOMBRA.get().create(mundo);
            if (sombra == null) continue;
            double giro = random.nextDouble() * Math.PI * 2;
            sombra.moveTo(altar.getX() + 0.5 + Math.cos(giro) * 6, altar.getY(), altar.getZ() + 0.5 + Math.sin(giro) * 6, 0, 0);
            mundo.addFreshEntity(sombra);
        }
    }

    private void rayos(ServerLevel mundo, List<ServerPlayer> personas, Eclipse otra) {
        if (impactosVisuales.removeIf(marca -> --marca.falta <= -DURA_IMPACTO)) pendienteVisual = true;
        // Entre las dos mitades tiran tanto como el entero: se turnan. Si una ya no puede, la otra tira por ambas.
        int cada = debil > 0 ? 70 : ENTRE_RAYOS[fase];
        boolean turnos = otra != null && !otra.agotado();
        if (!agotado() && mundo.getGameTime() % (turnos ? cada * 2 : cada) == (turnos && segunda ? cada : 0)) {
            for (var persona : personas) {
                marcar(mundo, persona, 0, 0);
                // Después apunta también hacia donde va cada quien, y al final cierra el paso a los lados.
                var paso = persona.getKnownMovement().multiply(1, 0, 1);
                if (fase > 0 && debil == 0 && paso.lengthSqr() > 0.002) marcar(mundo, persona, paso.x * AVISO, paso.z * AVISO);
                if (fase > 1 && debil == 0) {
                    double giro = random.nextDouble() * Math.PI;
                    marcar(mundo, persona, Math.cos(giro) * 5, Math.sin(giro) * 5);
                    marcar(mundo, persona, -Math.cos(giro) * 5, -Math.sin(giro) * 5);
                }
            }
        }
        for (Iterator<Marca> todas = marcas.iterator(); todas.hasNext();) {
            var marca = todas.next();
            if (--marca.falta > 0) {
                if (marca.falta % 4 == 0) {
                    var particula = forma() == SOL ? ParticleTypes.FLAME : forma() == LUNA ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.WITCH;
                    for (int n = 0; n < 12; n++) {
                        double giro = n * Math.PI / 6;
                        mundo.sendParticles(particula, marca.donde.x + Math.cos(giro) * GOLPE, marca.donde.y + 0.15,
                            marca.donde.z + Math.sin(giro) * GOLPE, 1, 0, 0, 0, 0);
                    }
                }
                continue;
            }
            todas.remove();
            impactosVisuales.add(marca);
            pendienteVisual = true;
            // Respaldo breve; el haz visible tiene una textura propia en cada forma.
            for (int n = 0; n <= 12; n++) {
                var punto = centro().lerp(marca.donde, n / 12.0);
                mundo.sendParticles(forma() == SOL ? ParticleTypes.FLAME : forma() == LUNA ? ParticleTypes.END_ROD : ParticleTypes.WITCH,
                    punto.x, punto.y, punto.z, 1, 0, 0, 0, 0);
            }
            mundo.sendParticles(ParticleTypes.EXPLOSION, marca.donde.x, marca.donde.y + 0.5, marca.donde.z, 2, 0.4, 0.2, 0.4, 0);
            mundo.playSound(null, BlockPos.containing(marca.donde), Sonidos.RAYO.get(), SoundSource.HOSTILE, 1.6F, 0.9F + random.nextFloat() * 0.2F);
            for (var persona : personas) {
                double lejos = Math.hypot(persona.getX() - marca.donde.x, persona.getZ() - marca.donde.z);
                if (lejos < GOLPE && Math.abs(persona.getY() - marca.donde.y) < 4) persona.hurt(damageSources().indirectMagic(this, this), 9);
            }
        }
    }

    private void marcar(ServerLevel mundo, ServerPlayer persona, double x, double z) {
        double donde = persona.getX() + x, fondo = persona.getZ() + z;
        int suelo = mundo.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(donde), Mth.floor(fondo));
        marcas.add(new Marca(new Vec3(donde, Math.min(suelo, persona.getY() + 1), fondo)));
        pendienteVisual = true;
    }

    private static void linea(ServerLevel mundo, Vec3 desde, Vec3 hasta) {
        for (int n = 0; n <= 24; n++) {
            var donde = desde.lerp(hasta, n / 24.0);
            mundo.sendParticles(ParticleTypes.END_ROD, donde.x, donde.y, donde.z, 2, 0.06, 0.06, 0.06, 0.005);
        }
    }

    @Override
    public boolean hurt(DamageSource origen, float cuanto) {
        if (!level().isClientSide && !debil() && !origen.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (origen.getEntity() instanceof ServerPlayer jugador) {
                jugador.displayClientMessage(Component.translatable("mensaje.moonlight_cielo.eclipse_escudo",
                    altar == null ? 0 : Islas.encendidos((ServerLevel) level(), altar)), true);
                playSound(SoundEvents.AMETHYST_CLUSTER_HIT, 1.5F, 0.5F);
            }
            return false;
        }
        if (!level().isClientSide && agotado() && !origen.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (origen.getEntity() instanceof ServerPlayer jugador) {
                jugador.displayClientMessage(Component.translatable("mensaje.moonlight_cielo.eclipse_agotado"), true);
                playSound(SoundEvents.AMETHYST_CLUSTER_HIT, 1.5F, 0.5F);
            }
            return false;
        }
        // La orden de matar de un administrador no respeta fases.
        if (origen.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) sinPiso = true;
        // Antes del golpe: si es el último, el reparto ocurre adentro.
        if (!level().isClientSide && isAlive() && origen.getEntity() instanceof ServerPlayer jugador) {
            participantes.add(jugador.getUUID());
            var queda = otra();
            if (queda != null) queda.participantes.add(jugador.getUUID());
        }
        return super.hurt(origen, cuanto);
    }

    @Override
    public void die(DamageSource origen) {
        super.die(origen);
        if (!(level() instanceof ServerLevel mundo)) return;
        astro.cortar();
        var queda = otra();
        if (queda != null) {
            queda.participantes.addAll(participantes);
            if (guia) {
                queda.guia = true;
                queda.debil = debil;
                queda.onda = onda;
                queda.desdeOnda = desdeOnda;
                queda.apagando = apagando;
            }
            estallar(mundo);
            avisar("mensaje.moonlight_cielo.eclipse_queda" + queda.forma());
            return;
        }
        var personas = cerca(64);
        if (altar != null) {
            Islas.faroles(mundo, altar, true);
            AltarBloque.anota(mundo, altar, false, true);
        }
        mundo.playSound(null, blockPosition(), Sonidos.ECLIPSE_CAE.get(), SoundSource.HOSTILE, 6F, 1F);
        mundo.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.2, getZ(), 300, 1, 1, 1, 0.4);
        // Un corazón para cada quien: los que ayudaron, también si cayeron o se fueron, y los que estaban ahí. Se anota y espera
        // a que le quepa, igual que los premios de Aelyra. Si nadie peleó, queda uno en el suelo.
        for (var persona : personas) participantes.add(persona.getUUID());
        for (var id : participantes) moonlight.cielo.celestial.Acceso.premio(mundo.getServer(), id, Mar.CORAZON.get().getDefaultInstance());
        if (participantes.isEmpty()) {
            var premio = new ItemEntity(mundo, getX(), getY() + 1, getZ(), Mar.CORAZON.get().getDefaultInstance());
            premio.setGlowingTag(true);
            premio.setUnlimitedLifetime();
            mundo.addFreshEntity(premio);
        }
        mundo.getServer().getPlayerList().broadcastSystemMessage(
            Component.translatable("mensaje.moonlight_cielo.eclipse_vencido").withStyle(ChatFormatting.LIGHT_PURPLE), false);
    }

    /** Flota: ni gravedad ni roce con el suelo. */
    @Override
    public void travel(Vec3 hacia) {
        if (isEffectiveAi()) move(MoverType.SELF, getDeltaMovement());
    }

    @Override
    public void startSeenByPlayer(ServerPlayer jugador) {
        super.startSeenByPlayer(jugador);
        barra.addPlayer(jugador);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer jugador) {
        super.stopSeenByPlayer(jugador);
        barra.removePlayer(jugador);
    }

    @Override
    public boolean removeWhenFarAway(double lejos) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag datos) {
        super.addAdditionalSaveData(datos);
        if (altar != null) datos.putLong("altar", altar.asLong());
        datos.putInt("debil", debil);
        datos.putInt("fase", fase);
        datos.putInt("forma", forma());
        datos.putBoolean("guia", guia);
        datos.putBoolean("segunda", segunda);
        if (otra != null) datos.putUUID("otra", otra);
        var lista = new net.minecraft.nbt.ListTag();
        participantes.forEach(id -> lista.add(net.minecraft.nbt.NbtUtils.createUUID(id)));
        datos.put("participantes", lista);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag datos) {
        super.readAdditionalSaveData(datos);
        participantes.clear();
        for (var id : datos.getList("participantes", net.minecraft.nbt.Tag.TAG_INT_ARRAY)) participantes.add(net.minecraft.nbt.NbtUtils.loadUUID(id));
        if (datos.hasUUID("otra")) {
            otra = datos.getUUID("otra");
            fase = Mth.clamp(datos.getInt("fase"), 0, 2);
            guia = datos.getBoolean("guia");
            segunda = datos.getBoolean("segunda");
            entityData.set(FORMA, Mth.clamp(datos.getInt("forma"), ENTERO, LUNA));
            xpReward = 150;
        }
        // Sin otra mitad está entero, o es de cuando no se partía: ese vuelve a la primera fase con la vida que tenga.
        if (datos.contains("altar")) altar = BlockPos.of(datos.getLong("altar"));
        debil = datos.getInt("debil");
        entityData.set(DEBIL, debil > 0);
        barra.setName(getDisplayName());
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Sonidos.ECLIPSE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource origen) {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }
}
