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
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Solo sale en luna nueva y bajo el cielo, salvo en el Mar de la Luna. Es rápida pero frágil, y se deshace al amanecer. */
public final class Sombra extends Monster {
    private static final int LUNA_NUEVA = 4;

    public Sombra(EntityType<? extends Sombra> tipo, Level mundo) {
        super(tipo, mundo);
        xpReward = 8;
    }

    static AttributeSupplier.Builder atributos() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.MOVEMENT_SPEED, 0.30)
            .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 24);
    }

    static boolean puedeAparecer(EntityType<Sombra> tipo, ServerLevelAccessor mundo, MobSpawnType motivo, BlockPos donde, RandomSource azar) {
        return (mundo.getLevel().dimension() != Level.OVERWORLD || mundo.getMoonPhase() == LUNA_NUEVA) && mundo.canSeeSky(donde) && checkMonsterSpawnRules(tipo, mundo, motivo, donde, azar);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.SMOKE, getRandomX(0.5), getRandomY(), getRandomZ(0.5), 0, 0.02, 0);
        } else if (tickCount % 20 == 0 && level().dimension() == Level.OVERWORLD && !Ciclo.esNoche(level().getDayTime())) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 25, 0.3, 0.8, 0.3, 0.02);
            discard();
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Sonidos.SOMBRA.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource origen) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }
}
