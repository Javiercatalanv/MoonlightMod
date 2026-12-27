package moonlight.cielo.criatura;

import moonlight.cielo.Sonidos;
import moonlight.cielo.logica.Ciclo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Flota de noche sobre los cristales crecidos. No le hace daño a nadie, y al amanecer se apaga. */
public final class MedusaEstelar extends PathfinderMob {
    private static final int MAXIMO_CERCA = 3;

    public MedusaEstelar(EntityType<? extends MedusaEstelar> tipo, Level mundo) {
        super(tipo, mundo);
        moveControl = new FlyingMoveControl(this, 10, true);
        setNoGravity(true);
    }

    static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.12).add(Attributes.FLYING_SPEED, 0.22);
    }

    /** En el aire y cerca de una isla, no perdida en el vacío. */
    static boolean puedeAparecer(EntityType<MedusaEstelar> tipo, ServerLevelAccessor mundo, MobSpawnType motivo, BlockPos donde, RandomSource azar) {
        if (MobSpawnType.isSpawner(motivo) || motivo == MobSpawnType.SPAWN_EGG) return true;
        int suelo = mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, donde.getX(), donde.getZ());
        return suelo > mundo.getMinBuildHeight() && mundo.isEmptyBlock(donde) && Math.abs(donde.getY() - suelo) < 16;
    }

    /** Nace de un cristal, si no hay ya varias. */
    public static void nacer(ServerLevel mundo, BlockPos donde) {
        var cerca = new net.minecraft.world.phys.AABB(donde).inflate(24);
        if (mundo.getEntitiesOfClass(MedusaEstelar.class, cerca).size() >= MAXIMO_CERCA) return;
        var medusa = Criaturas.MEDUSA.get().create(mundo);
        if (medusa == null) return;
        medusa.moveTo(donde.getX() + 0.5, donde.getY() + 1.5, donde.getZ() + 0.5, mundo.random.nextFloat() * 360, 0);
        mundo.addFreshEntity(medusa);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new PanicGoal(this, 1.6));
        goalSelector.addGoal(1, new WaterAvoidingRandomFlyingGoal(this, 1));
    }

    @Override
    protected PathNavigation createNavigation(Level mundo) {
        return new FlyingPathNavigation(this, mundo);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            if (random.nextInt(12) == 0) {
                level().addParticle(ParticleTypes.END_ROD, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, -0.02, 0);
            }
        } else if (tickCount % 40 == 0 && !hasCustomName() && level().dimension() == Level.OVERWORLD && !Ciclo.esNoche(level().getDayTime())
            && random.nextInt(4) == 0) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.5, getZ(), 20, 0.3, 0.4, 0.3, 0.03);
            discard();
        }
    }

    @Override
    public boolean causeFallDamage(float altura, float factor, DamageSource origen) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean suelo, BlockState estado, BlockPos donde) {}

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Sonidos.MEDUSA.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource origen) {
        return SoundEvents.AMETHYST_CLUSTER_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_CLUSTER_BREAK;
    }
}
