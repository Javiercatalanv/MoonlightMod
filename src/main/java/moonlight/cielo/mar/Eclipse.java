package moonlight.cielo.mar;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Apaga las cuatro estrellas de la arena, y mientras falte alguna nada le hace daño. Con todas
 * encendidas baja al suelo, débil, por un rato. Ataca con rayos que avisan dónde van a caer y con una
 * onda por el suelo que se esquiva saltando. Pelea en tres fases, y ningún golpe salta de una a otra.
 */
public final class Eclipse extends Monster {
    private static final EntityDataAccessor<Boolean> DEBIL = SynchedEntityData.defineId(Eclipse.class, EntityDataSerializers.BOOLEAN);
    /** Por fase, en ticks: cuánto queda débil, cada cuánto ataca y cada cuánto se apaga un farol. */
    private static final int[] TIEMPO_DEBIL = {260, 230, 200};
    private static final int[] ENTRE_RAYOS = {42, 36, 30};
    private static final int[] APAGA_UNO = {0, 300, 220};
    private static final int[] SOMBRAS = {3, 4, 6};
    private static final int ENTRE_ONDAS = 170;
    private static final double ALCANCE_ONDA = 17;
    private static final int AVISO = 26;
    private static final double GOLPE = 2.3;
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
    private BlockPos altar;
    private int debil;
    private int fase;
    /** Radio de la onda que va por el suelo, o negativo si no hay. */
    private double onda = -1;
    private int desdeOnda;
    private int apagando;
    private boolean sinPiso;
    private int solo;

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
        return !mundo.getEntitiesOfClass(Eclipse.class, new AABB(altar).inflate(64)).isEmpty();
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

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        super.defineSynchedData(datos);
        datos.define(DEBIL, false);
    }

    public boolean debil() {
        return entityData.get(DEBIL);
    }

    private List<ServerPlayer> cerca(double radio) {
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
        barra.setProgress(getHealth() / getMaxHealth());
        // Si todos se van o mueren, no se queda esperando para siempre.
        solo = personas.isEmpty() ? solo + 1 : 0;
        if (solo > SOLO) {
            Islas.faroles(mundo, altar, true);
            discard();
            return;
        }

        int luces = Islas.encendidos(mundo, altar);
        if (debil == 0 && luces == 4) debilitar(mundo);
        else if (debil > 0 && fase < 2 && getHealth() <= piso() + 0.01F) cambiarDeFase(mundo);
        else if (debil > 0 && --debil == 0) recuperar(mundo);
        if (debil == 0) apagarUno(mundo, luces);
        onda(mundo, personas);

        double giro = tickCount * (debil > 0 ? 0.008 : 0.022);
        var destino = Vec3.atBottomCenterOf(altar).add(Math.cos(giro) * (debil > 0 ? 3 : 6), debil > 0 ? 0.6 + 0.3 * Math.sin(tickCount * 0.1) : 7.5,
            Math.sin(giro) * (debil > 0 ? 3 : 6));
        setDeltaMovement(getDeltaMovement().scale(0.8).add(destino.subtract(position()).scale(0.03)));

        var mira = level().getNearestPlayer(this, 48);
        if (mira != null) {
            float hacia = (float) (Mth.atan2(mira.getZ() - getZ(), mira.getX() - getX()) * Mth.RAD_TO_DEG) - 90;
            setYRot(Mth.rotLerp(0.15F, getYRot(), hacia));
            yBodyRot = yHeadRot = getYRot();
        }
        rayos(mundo, personas);
    }

    /** La vida con que termina esta fase. Hasta ahí llega el daño, por fuerte que sea el golpe. */
    private float piso() {
        return getMaxHealth() * (2 - fase) / 3;
    }

    @Override
    public void setHealth(float vida) {
        super.setHealth(altar == null || sinPiso || level().isClientSide ? vida : Math.max(vida, piso()));
    }

    private void cambiarDeFase(ServerLevel mundo) {
        fase++;
        debil = 0;
        recuperar(mundo);
        for (var persona : cerca(48)) {
            persona.displayClientMessage(Component.translatable("mensaje.moonlight_cielo.eclipse_fase" + fase)
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }

    /** Desde la segunda fase, demorarse cuesta: se apaga uno de los ya encendidos. */
    private void apagarUno(ServerLevel mundo, int luces) {
        if (APAGA_UNO[fase] == 0 || luces == 0 || luces == 4) {
            apagando = 0;
        } else if (++apagando >= APAGA_UNO[fase]) {
            apagando = 0;
            var farol = Islas.apagarUno(mundo, altar, random);
            if (farol != null) {
                linea(mundo, position().add(0, 2.2, 0), Vec3.atCenterOf(farol));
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
        int puntos = 16 + (int) (onda * 5);
        for (int n = 0; n < puntos; n++) {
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
        if (onda > ALCANCE_ONDA) onda = -1;
    }

    private void lanzarOnda(ServerLevel mundo) {
        onda = 0;
        desdeOnda = 0;
        mundo.playSound(null, altar, Sonidos.ECLIPSE.get(), SoundSource.HOSTILE, 4F, 1.5F);
    }

    private void debilitar(ServerLevel mundo) {
        debil = TIEMPO_DEBIL[fase];
        entityData.set(DEBIL, true);
        barra.setColor(BossEvent.BossBarColor.WHITE);
        mundo.playSound(null, blockPosition(), Sonidos.DESCUBRIR.get(), SoundSource.HOSTILE, 4F, 0.8F);
        for (var farol : Islas.faroles(altar)) linea(mundo, Vec3.atCenterOf(farol), position().add(0, 2.2, 0));
    }

    private void recuperar(ServerLevel mundo) {
        entityData.set(DEBIL, false);
        barra.setColor(BossEvent.BossBarColor.PURPLE);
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

    private void rayos(ServerLevel mundo, List<ServerPlayer> personas) {
        if (tickCount % (debil > 0 ? 70 : ENTRE_RAYOS[fase]) == 0) {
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
        for (Iterator<Marca> cada = marcas.iterator(); cada.hasNext();) {
            var marca = cada.next();
            if (--marca.falta > 0) {
                if (marca.falta % 4 == 0) {
                    for (int n = 0; n < 20; n++) {
                        double giro = n * Math.PI / 10;
                        mundo.sendParticles(ParticleTypes.WITCH, marca.donde.x + Math.cos(giro) * GOLPE, marca.donde.y + 0.15,
                            marca.donde.z + Math.sin(giro) * GOLPE, 1, 0, 0, 0, 0);
                    }
                }
                continue;
            }
            cada.remove();
            linea(mundo, position().add(0, 2.2, 0), marca.donde);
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
        // La orden de matar de un administrador no respeta fases.
        if (origen.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) sinPiso = true;
        return super.hurt(origen, cuanto);
    }

    @Override
    public void die(DamageSource origen) {
        super.die(origen);
        if (!(level() instanceof ServerLevel mundo)) return;
        var personas = cerca(64);
        if (altar != null) {
            Islas.faroles(mundo, altar, true);
            var estado = mundo.getBlockState(altar);
            if (estado.is(Mar.ALTAR.get())) mundo.setBlock(altar, estado.setValue(AltarBloque.VENCIDO, true), Block.UPDATE_ALL);
        }
        mundo.playSound(null, blockPosition(), Sonidos.ECLIPSE_CAE.get(), SoundSource.HOSTILE, 6F, 1F);
        mundo.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.2, getZ(), 300, 1, 1, 1, 0.4);
        // Un corazón por cada persona que peleó, aunque haya ganado un solo golpe.
        for (int n = 0; n < Math.max(1, personas.size()); n++) {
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
    }

    @Override
    public void readAdditionalSaveData(CompoundTag datos) {
        super.readAdditionalSaveData(datos);
        fase = Mth.clamp(datos.getInt("fase"), 0, 2);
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
