package moonlight.cielo.castillo;

import java.util.List;
import moonlight.cielo.Sonidos;
import moonlight.cielo.criatura.Criaturas;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * El dueño del castillo. Pelea cuerpo a cuerpo y cada tanto se detiene a preparar un golpe mayor,
 * que siempre avisa: un tajo de luz, una embestida, un golpe al suelo o un rayo a quien no alcanza.
 * Tiene tres fases, y al cambiar llama a sus soldados.
 */
public final class MoonKing extends Monster {
    /** Lo que está haciendo. El juego de cada quien lo usa para la pose. */
    public static final int NADA = 0;
    public static final int TAJO = 1;
    public static final int EMBESTIDA = 2;
    public static final int GOLPE = 3;
    public static final int RAYO = 4;
    public static final int LLAMADA = 5;
    // El paso por la sombra, en orden. Lo lleva `PasoSombra`.
    public static final int HUNDIRSE = 6;
    public static final int OCULTO = 7;
    public static final int EMERGER = 8;
    public static final int LUNA = 9;
    public static final int DISPARO = 10;
    public static final int EMBOSCADA = 11;
    public static final int RECUPERA = 12;
    /** A qué altura sobre sus pies se dibuja la luna que dispara el rayo. */
    public static final double ALTO_LUNA = 4.6;

    private static final EntityDataAccessor<Boolean> DESPERTANDO = SynchedEntityData.defineId(MoonKing.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ACCION = SynchedEntityData.defineId(MoonKing.class, EntityDataSerializers.INT);
    /** Hasta dónde llega el rayo, contado desde sus pies. */
    private static final EntityDataAccessor<Vector3f> RAYO_HASTA = SynchedEntityData.defineId(MoonKing.class, EntityDataSerializers.VECTOR3);
    /** Cuánto dura cada acción, en ticks. En los golpes, es lo que avisa antes de salir. */
    static final int[] PREPARA = {0, 20, 16, 24, 22, 40, 14, 10, 10, 12, 8, 7, 12};
    private static final int ENTRE_SOMBRAS = 140;
    private static final int[] DESCANSA = {75, 58, 42};
    private static final float[] LIMITES = {0.6F, 0.25F, 0};
    private static final int LEJOS_DEL_TRONO = 36;
    private static final int SOLO = 600;
    private static final int MAXIMO_SOLDADOS = 4;

    private final ServerBossEvent barra =
        new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_20);
    private BlockPos trono;
    private int fase;
    private static final double SEMIANCHO = 2.7, RADIO_RAYO = 2.4;
    private final java.util.Set<java.util.UUID> participantes = new java.util.LinkedHashSet<>();
    private boolean repartido;
    private int reloj;
    private int descanso = 60;
    private int solo;
    private final PasoSombra sombra = new PasoSombra(this);
    private int sinSombra = 80;
    /** Cuándo empezó la acción de ahora, para animarla. */
    private int desde;
    private boolean sinPiso;
    private Vec3 rumbo = Vec3.ZERO;
    private Vec3 marca = Vec3.ZERO;
    /** El tajo que va volando: de dónde salió, hacia dónde y cuánto lleva. */
    private Vec3 tajoDesde;
    private Vec3 tajoRumbo;
    private double tajo = -1;
    private int embiste;
    private Vec3 ondaCentro;
    private double onda = -1;

    public MoonKing(EntityType<? extends MoonKing> tipo, Level mundo) {
        super(tipo, mundo);
        xpReward = 500;
        for (var parte : EquipmentSlot.values()) setDropChance(parte, 0);
    }

    public static AttributeSupplier.Builder atributos() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 420).add(Attributes.ARMOR, 12).add(Attributes.ARMOR_TOUGHNESS, 4)
            .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.MOVEMENT_SPEED, 0.31).add(Attributes.FOLLOW_RANGE, 48)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.STEP_HEIGHT, 1.1);
    }

    static boolean hay(ServerLevel mundo, BlockPos trono) {
        return !mundo.getEntitiesOfClass(MoonKing.class, new AABB(trono).inflate(64)).isEmpty();
    }

    /** Aparece delante del trono, del lado de los pedestales. */
    public static MoonKing invocar(ServerLevel mundo, BlockPos trono) {
        var rey = Criaturas.REY.get().create(mundo);
        if (rey == null) return null;
        var hacia = new Vec3(0, 0, -1);
        var pedestales = TronoBloque.pedestales(mundo, trono);
        if (!pedestales.isEmpty()) {
            var suma = Vec3.ZERO;
            for (var pedestal : pedestales) suma = suma.add(Vec3.atCenterOf(pedestal));
            hacia = suma.scale(1.0 / pedestales.size()).subtract(Vec3.atCenterOf(trono)).multiply(1, 0, 1).normalize();
        }
        var donde = Vec3.atBottomCenterOf(trono).add(hacia.scale(3));
        rey.trono = trono.immutable();
        rey.moveTo(donde.x, trono.getY() + 0.2, donde.z, (float) (Mth.atan2(hacia.z, hacia.x) * Mth.RAD_TO_DEG) - 90, 0);
        // Sin esto el cuerpo parte mirando a cualquier lado, y se nota al levantarse.
        rey.girar(hacia);
        rey.finalizeSpawn(mundo, mundo.getCurrentDifficultyAt(trono), MobSpawnType.EVENT, null);
        rey.setItemSlot(EquipmentSlot.MAINHAND, Castillos.MANDOBLE.get().getDefaultInstance());
        rey.setPersistenceRequired();
        // 420 de vida, y 160 más por cada persona después de la primera.
        rey.getAttribute(Attributes.MAX_HEALTH).setBaseValue(420 + 160 * Math.max(0, rey.cerca(48).size() - 1));
        rey.setHealth(rey.getMaxHealth());
        rey.entityData.set(DESPERTANDO, true);
        mundo.addFreshEntity(rey);
        mundo.getEntitiesOfClass(MoonKnight.class, rey.getBoundingBox().inflate(26)).forEach(MoonKnight::saludar);
        mundo.playSound(null, trono, Sonidos.REY.get(), SoundSource.HOSTILE, 5F, 0.8F);
        mundo.sendParticles(ParticleTypes.END_ROD, donde.x, donde.y + 1.5, donde.z, 200, 0.6, 1.2, 0.6, 0.25);
        return rey;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 24));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, MoonKnight.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        super.defineSynchedData(datos);
        datos.define(DESPERTANDO, false);
        datos.define(ACCION, NADA);
        datos.define(RAYO_HASTA, new Vector3f());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> cual) {
        super.onSyncedDataUpdated(cual);
        if (ACCION.equals(cual)) desde = tickCount;
    }

    /** Cuánto lleva de la acción de ahora, de 0 a 1. */
    public float avance(float parcial) {
        return Mth.clamp((tickCount - desde + parcial) / Math.max(1, PREPARA[accion()]), 0, 1);
    }

    public float sentado(float parcial) {
        return entityData.get(DESPERTANDO) && accion() == NADA && deathTime == 0
            ? Mth.clamp(1 - (tickCount + parcial) / 24F, 0, 1) : 0;
    }

    public Vec3 rayoHasta() {
        return new Vec3(entityData.get(RAYO_HASTA));
    }

    void apuntarRayo(Vec3 hasta) {
        entityData.set(RAYO_HASTA, hasta.toVector3f());
    }

    void accion(int que) {
        entityData.set(ACCION, que);
    }

    /** Dentro de la sombra no se le puede tocar, ni él a nadie. */
    public boolean enSombra() {
        return accion() >= HUNDIRSE && accion() <= EMERGER;
    }

    /** Lo hunde en su sombra. `lejos`: true sale con el rayo, false con la emboscada, null lo decide el azar. */
    public void hundirse(ServerPlayer presa, Boolean lejos) {
        sombra.empezar(presa, lejos);
    }

    /** A quién buscar al salir: cualquiera de los que pelean, para que nadie se confíe. */
    ServerPlayer presa() {
        var personas = cerca(48).stream().filter(LivingEntity::canBeSeenAsEnemy).toList();
        return personas.isEmpty() ? null : personas.get(random.nextInt(personas.size()));
    }

    boolean enSuCastillo(Vec3 donde) {
        return trono == null || donde.closerThan(Vec3.atCenterOf(trono), LEJOS_DEL_TRONO - 4);
    }

    void descansar() {
        accion(NADA);
        descanso = DESCANSA[fase];
        sinSombra = ENTRE_SOMBRAS;
    }

    void girar(Vec3 hacia) {
        setYRot((float) (Mth.atan2(hacia.z, hacia.x) * Mth.RAD_TO_DEG) - 90);
        yBodyRot = yHeadRot = getYRot();
    }

    public int accion() {
        return entityData.get(ACCION);
    }

    public int fase() {
        return fase;
    }

    List<ServerPlayer> cerca(double radio) {
        var centro = trono == null ? position() : Vec3.atCenterOf(trono);
        return ((ServerLevel) level()).getPlayers(p -> p.isAlive() && !p.isSpectator() && p.position().closerThan(centro, radio));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        var mundo = (ServerLevel) level();
        if (tickCount >= 24 && entityData.get(DESPERTANDO)) entityData.set(DESPERTANDO, false);
        if (trono == null) trono = blockPosition();
        var personas = cerca(56);
        if (fase > 0 && tickCount % 4 == 0 && !enSombra()) {
            double a = tickCount * 0.12;
            mundo.sendParticles(fase == 1 ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME,
                getX() + Math.cos(a) * 0.72, getY() + 2.85, getZ() + Math.sin(a) * 0.72, 2, 0.04, 0.06, 0.04, 0.01);
        }
        barra.setProgress(getHealth() / getMaxHealth());
        solo = personas.isEmpty() ? solo + 1 : 0;
        if (solo > SOLO) {
            // Se vuelve a sentar: el trono no quedó vencido, así que basta tocarlo otra vez.
            discard();
            return;
        }
        if (!position().closerThan(Vec3.atCenterOf(trono), LEJOS_DEL_TRONO)) volver(mundo);
        if (fase < 2 && getHealth() <= piso() + 0.01F) {
            fase++;
            playSound(Sonidos.FRACTURA.get(), 2.5F, fase == 1 ? 0.9F : 1.15F);
            empezar(LLAMADA);
            barra.setColor(fase == 1 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.WHITE);
        }
        tajoVuela(mundo, personas);
        ondaCrece(mundo, personas);
        embestir(mundo, personas);
        sinSombra--;
        if (accion() >= HUNDIRSE) {
            sombra.tick(mundo);
        } else if (accion() != NADA) {
            preparar(mundo);
        } else if (--descanso <= 0 && getTarget() != null && embiste == 0) {
            elegir(getTarget());
        }
    }

    private void volver(ServerLevel mundo) {
        mundo.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 60, 0.4, 1, 0.4, 0.1);
        teleportTo(trono.getX() + 0.5, trono.getY() + 1, trono.getZ() + 0.5);
    }

    private void elegir(LivingEntity a) {
        double lejos = distanceTo(a);
        boolean arriba = a.getY() > getY() + 3.5;
        if (sinSombra <= 0 && onGround() && random.nextInt(100) < (arriba || lejos > 18 ? 65 : 35 + fase * 8)) {
            var presa = presa();
            if (presa != null) {
                hundirse(presa, null);
                return;
            }
        }
        if (arriba || lejos > 18) empezar(RAYO);
        else if (lejos < 5) empezar(random.nextInt(3) == 0 ? TAJO : GOLPE);
        else empezar(random.nextBoolean() ? EMBESTIDA : TAJO);
    }

    private void empezar(int que) {
        entityData.set(ACCION, que);
        reloj = PREPARA[que];
        getNavigation().stop();
        var a = getTarget();
        if (a != null) {
            rumbo = a.position().subtract(position()).multiply(1, 0, 1).normalize();
            marca = a.position();
        }
        if (que == TAJO || que == EMBESTIDA) {
            playSound(que == TAJO ? Sonidos.DESENVAINAR.get() : Sonidos.CARGA.get(), 2F, 1F);
            return;
        }
        if (que != LLAMADA) playSound(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1.6F, 0.6F);
    }

    /** Quieto y avisando. Al terminar la cuenta, suelta el golpe. */
    private void preparar(ServerLevel mundo) {
        getNavigation().stop();
        setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
        if (rumbo.lengthSqr() > 0) girar(rumbo);
        int que = accion();
        // Una orden por transición. La fractura suena primero y luego la voz al alzar los brazos.
        if (que == LLAMADA && reloj == PREPARA[LLAMADA] - 5) playSound(Sonidos.REY_ARISE.get(), 4F, 1F);
        if (reloj % 3 == 0) {
            switch (que) {
                case TAJO -> {
                    for (double k = 1; k <= 17.5; k += 1.5) {
                        aviso(mundo, k, SEMIANCHO);
                        aviso(mundo, k, -SEMIANCHO);
                    }
                }
                case EMBESTIDA -> {
                    for (double k = 2 + (PREPARA[que] - reloj) % 4; k <= 14; k += 4) {
                        for (int j = -2; j <= 2; j++) aviso(mundo, k - Math.abs(j) * 0.5, j * 0.5);
                    }
                }
                case GOLPE -> anillo(mundo, position(), 3 + (PREPARA[GOLPE] - reloj) * 0.1, ParticleTypes.ENCHANT);
                case RAYO -> anillo(mundo, marca, RADIO_RAYO, ParticleTypes.WITCH);
                default -> mundo.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.6, getZ(), 10, 0.6, 1, 0.6, 0.08);
            }
        }
        if (--reloj > 0) return;
        entityData.set(ACCION, NADA);
        descanso = DESCANSA[fase];
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        switch (que) {
            case TAJO -> {
                tajoDesde = position();
                tajoRumbo = rumbo;
                tajo = 1;
                playSound(Sonidos.TAJO.get(), 2.5F, 1);
            }
            case EMBESTIDA -> {
                embiste = 9;
                playSound(Sonidos.TAJO.get(), 2, 0.7F);
            }
            case GOLPE -> {
                ondaCentro = position();
                onda = 0.5;
                playSound(Sonidos.RAYO.get(), 3, 0.6F);
            }
            case RAYO -> {
                Ritual.linea(mundo, ParticleTypes.END_ROD, marca.add(0, 14, 0), marca, 30);
                mundo.sendParticles(ParticleTypes.EXPLOSION, marca.x, marca.y + 0.5, marca.z, 3, 0.5, 0.3, 0.5, 0);
                playSound(Sonidos.RAYO.get(), 3, 1.1F);
                for (var persona : cerca(56)) {
                    if (persona.position().distanceTo(marca) < RADIO_RAYO) persona.hurt(damageSources().indirectMagic(this, this), 11);
                }
            }
            default -> llamar(mundo);
        }
        // En la última fase encadena: tras un tajo o una embestida casi no hay respiro.
        if (fase == 2 && (que == TAJO || que == EMBESTIDA) && random.nextInt(2) == 0) descanso = 8;
    }

    private void aviso(ServerLevel mundo, double frente, double lado) {
        mundo.sendParticles(accion() == TAJO ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.END_ROD,
            getX() + rumbo.x * frente - rumbo.z * lado, getY() + 0.22,
            getZ() + rumbo.z * frente + rumbo.x * lado, 1, 0, 0, 0, 0);
    }

    private void llamar(ServerLevel mundo) {
        int hay = mundo.getEntitiesOfClass(MoonKnight.class, new AABB(blockPosition()).inflate(40), MoonKnight::deSombra).size();
        int llama = Math.min(MAXIMO_SOLDADOS - hay, 1 + fase);
        double parte = random.nextDouble() * Math.PI * 2;
        for (int n = 0; n < llama; n++) {
            var soldado = Criaturas.CABALLERO.get().create(mundo);
            if (soldado == null) continue;
            // Repartidos a su alrededor, donde haya piso.
            double giro = parte + n * Math.PI * 2 / llama;
            var donde = sombra.suelo(mundo, position().add(Math.cos(giro) * 3.6, 0, Math.sin(giro) * 3.6), 1.5, 4);
            if (donde == null) donde = position();
            soldado.moveTo(donde.x, donde.y, donde.z, (float) (giro * Mth.RAD_TO_DEG) - 90, 0);
            soldado.yBodyRot = soldado.yHeadRot = soldado.getYRot();
            soldado.finalizeSpawn(mundo, mundo.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null);
            soldado.salirDeLaSombra();
            mundo.addFreshEntity(soldado);
            soldado.playSound(Sonidos.SOMBRA.get(), 2, 0.6F);
        }
        for (var persona : cerca(56)) {
            persona.displayClientMessage(Component.translatable("mensaje.moonlight_cielo.rey_fase" + fase).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }

    /** Una media luna que avanza por el suelo. Se esquiva hacia los lados. */
    private void tajoVuela(ServerLevel mundo, List<ServerPlayer> personas) {
        if (tajo < 0) return;
        tajo += 0.85;
        var lado = new Vec3(-tajoRumbo.z, 0, tajoRumbo.x);
        for (double w = -2.6; w <= 2.6; w += 0.35) {
            var donde = tajoDesde.add(tajoRumbo.scale(tajo - w * w * 0.22)).add(lado.scale(w));
            mundo.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, donde.x, donde.y + 0.9, donde.z, 1, 0.02, 0.3, 0.02, 0.002);
            if (w == -2.6 || Math.abs(w) < 0.2) mundo.sendParticles(ParticleTypes.SWEEP_ATTACK, donde.x, donde.y + 1, donde.z, 1, 0, 0, 0, 0);
        }
        for (var persona : personas) {
            var desde = persona.position().subtract(tajoDesde);
            double adelante = desde.dot(tajoRumbo), costado = desde.dot(lado);
            if (Math.abs(costado) < SEMIANCHO && Math.abs(adelante - tajo) < 1.2 && Math.abs(desde.y) < 2.5) {
                persona.hurt(damageSources().mobAttack(this), 12);
            }
        }
        if (tajo > 16) tajo = -1;
    }

    private void embestir(ServerLevel mundo, List<ServerPlayer> personas) {
        if (embiste == 0) return;
        embiste--;
        setDeltaMovement(rumbo.x * 1.35, Math.min(0, getDeltaMovement().y), rumbo.z * 1.35);
        hasImpulse = true;
        mundo.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1.2, getZ(), 14, 0.4, 0.9, 0.4, 0.02);
        for (var persona : personas) {
            if (persona.distanceTo(this) < 2.6 && persona.hurt(damageSources().mobAttack(this), 13)) {
                persona.push(rumbo.x * 1.1, 0.45, rumbo.z * 1.1);
                persona.hurtMarked = true;
            }
        }
        if (embiste == 0 || horizontalCollision) {
            embiste = 0;
            setDeltaMovement(Vec3.ZERO);
        }
    }

    /** Un anillo desde sus pies. Solo golpea a quien está tocando el suelo. */
    private void ondaCrece(ServerLevel mundo, List<ServerPlayer> personas) {
        if (onda < 0) return;
        double antes = onda;
        onda += 0.5;
        anillo(mundo, ondaCentro, onda, ParticleTypes.SOUL_FIRE_FLAME);
        for (var persona : personas) {
            double lejos = Math.hypot(persona.getX() - ondaCentro.x, persona.getZ() - ondaCentro.z);
            if (persona.onGround() && Math.abs(persona.getY() - ondaCentro.y) < 2 && lejos >= antes - 0.3 && lejos < onda + 0.3
                && persona.hurt(damageSources().indirectMagic(this, this), 10)) {
                persona.push(0, 0.6, 0);
                persona.hurtMarked = true;
            }
        }
        if (onda > 12) onda = -1;
    }

    private static void anillo(ServerLevel mundo, Vec3 centro, double radio, net.minecraft.core.particles.ParticleOptions que) {
        int puntos = 14 + (int) (radio * 5);
        for (int n = 0; n < puntos; n++) {
            double giro = n * Math.PI * 2 / puntos;
            mundo.sendParticles(que, centro.x + Math.cos(giro) * radio, centro.y + 0.2, centro.z + Math.sin(giro) * radio, 1, 0, 0.04, 0, 0);
        }
    }

    private float piso() {
        return getMaxHealth() * LIMITES[fase];
    }

    /** Ningún golpe se salta una fase. */
    @Override
    public void setHealth(float vida) {
        super.setHealth(trono == null || sinPiso || level().isClientSide ? vida : Math.max(vida, piso()));
    }

    @Override
    public boolean hurt(DamageSource origen, float cuanto) {
        if (origen.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) sinPiso = true;
        else if (accion() == LLAMADA || enSombra() || origen.getEntity() instanceof MoonKnight) return false;
        float antes = getHealth() + getAbsorptionAmount();
        boolean aceptado = super.hurt(origen, cuanto);
        if (aceptado && getHealth() + getAbsorptionAmount() < antes && origen.getEntity() instanceof ServerPlayer jugador) participantes.add(jugador.getUUID());
        return aceptado;
    }

    @Override
    public boolean isPickable() {
        return !enSombra() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return !enSombra() && super.isPushable();
    }

    @Override
    protected void pushEntities() {
        if (!enSombra()) super.pushEntities();
    }

    /** El golpe simple no se mezcla con los de la sombra. */
    @Override
    public boolean doHurtTarget(Entity a) {
        return accion() < HUNDIRSE && super.doHurtTarget(a);
    }

    @Override
    protected void tickDeath() {
        if (level() instanceof ServerLevel mundo && deathTime % 2 == 0)
            mundo.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.8 - deathTime * 0.13, getZ(), 10, 0.4, 0.2, 0.4, 0.05);
        super.tickDeath();
    }

    @Override
    public void die(DamageSource origen) {
        if (repartido || isRemoved()) return;
        super.die(origen);
        if (!(level() instanceof ServerLevel mundo) || !isDeadOrDying() || !dead) return;
        repartido = true;
        // El golpe mortal puede llamar a die antes de que super.hurt regrese.
        if (origen.getEntity() instanceof ServerPlayer jugador) participantes.add(jugador.getUUID());
        if (trono != null) {
            var estado = mundo.getBlockState(trono);
            if (estado.is(Castillos.TRONO.get())) mundo.setBlock(trono, estado.setValue(TronoBloque.VENCIDO, true), Block.UPDATE_ALL);
        }
        // Un alma por cada persona que peleó.
        // Una muerte ambiental sin participantes conserva el botín normal.
        java.util.Collection<java.util.UUID> destinos = participantes.isEmpty()
            ? java.util.Collections.singletonList(null) : participantes;
        for (var id : destinos) {
            var objeto = Castillos.ALMA.get().getDefaultInstance();
            var jugador = id == null ? null : mundo.getServer().getPlayerList().getPlayer(id);
            if (jugador != null && jugador.isAlive() && jugador.addItem(objeto)) continue;
            var alma = new ItemEntity(mundo, getX(), getY() + 1, getZ(), objeto);
            if (id != null) alma.setTarget(id);
            alma.setGlowingTag(true);
            alma.setUnlimitedLifetime();
            mundo.addFreshEntity(alma);
        }
        if (mundo.dimension() == moonlight.cielo.mar.Mar.LLAVE) moonlight.cielo.celestial.Acceso.mapaDelRey(mundo, participantes, blockPosition());
        mundo.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.5, getZ(), 120, 0.6, 1.2, 0.6, 0.12);
        if (trono != null) {
            for (int i = 0; i < 15; i++)
                mundo.sendParticles(ParticleTypes.END_ROD, trono.getX()+0.5, trono.getY()+i, trono.getZ()+0.5, 6, 0.38, 0.45, 0.38, 0.01);
        }
        mundo.playSound(null, blockPosition(), Sonidos.CORONA.get(), SoundSource.HOSTILE, 3F, 1F);
        mundo.getServer().getPlayerList().broadcastSystemMessage(
            Component.translatable("mensaje.moonlight_cielo.rey_vencido").withStyle(ChatFormatting.LIGHT_PURPLE), false);
    }

    @Override
    public boolean causeFallDamage(float altura, float factor, DamageSource origen) {
        return false;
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
    public void addAdditionalSaveData(CompoundTag datos) {
        super.addAdditionalSaveData(datos);
        if (trono != null) datos.putLong("trono", trono.asLong());
        datos.putInt("fase", fase);
        var lista = new net.minecraft.nbt.ListTag();
        participantes.forEach(id -> lista.add(net.minecraft.nbt.NbtUtils.createUUID(id)));
        datos.put("participantes", lista);
        datos.putBoolean("repartido", repartido);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag datos) {
        super.readAdditionalSaveData(datos);
        participantes.clear();
        for (var id : datos.getList("participantes", net.minecraft.nbt.Tag.TAG_INT_ARRAY))
            participantes.add(net.minecraft.nbt.NbtUtils.loadUUID(id));
        repartido = datos.getBoolean("repartido");
        fase = Mth.clamp(datos.getInt("fase"), 0, 2);
        if (datos.contains("trono")) trono = BlockPos.of(datos.getLong("trono"));
        barra.setName(getDisplayName());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource origen) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null; // La caída de la corona se reproduce en die().
    }
}
