package moonlight.cielo.criatura;

import moonlight.cielo.Registro;
import moonlight.cielo.Sonidos;
import moonlight.cielo.mar.Mar;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;

/** Se domestica con flores lunares, y a la primera con una fruta estelar. Sigue, defiende y se sienta cuando se le pide. */
public final class ZorroLunar extends TamableAnimal {
    public ZorroLunar(EntityType<? extends ZorroLunar> tipo, Level mundo) {
        super(tipo, mundo);
    }

    /** Solo para dibujarlo: de 0, de pie, a 1, sentado, en doce ticks. */
    private float sienta, sentaba;

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        sentaba = sienta;
        float va = isInSittingPose() ? 1 : 0;
        // Al aparecer ya está como está.
        sienta = tickCount < 3 ? va : net.minecraft.util.Mth.approach(sienta, va, 1 / 12F);
        if (tickCount < 3) sentaba = sienta;
    }

    public float sentado(float parcial) {
        float t = net.minecraft.util.Mth.lerp(net.minecraft.util.Mth.clamp(parcial, 0, 1), sentaba, sienta);
        return 0.5F - 0.5F * net.minecraft.util.Mth.cos(t * net.minecraft.util.Mth.PI);
    }

    static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.ATTACK_DAMAGE, 4);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.1, 10, 2));
        goalSelector.addGoal(5, new TemptGoal(this, 1, Ingredient.of(Registro.FLOR_LUNAR.get(), Mar.FRUTA.get()), false));
        goalSelector.addGoal(6, new BreedGoal(this, 1));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
    }

    @Override
    public boolean isFood(ItemStack objeto) {
        return objeto.is(Registro.FLOR_LUNAR_OBJETO.get()) || objeto.is(Mar.FRUTA.get());
    }

    @Override
    public InteractionResult mobInteract(Player persona, InteractionHand mano) {
        var objeto = persona.getItemInHand(mano);
        if (!isTame() && isFood(objeto)) {
            if (!level().isClientSide) {
                boolean seguro = objeto.is(Mar.FRUTA.get());
                objeto.consume(1, persona);
                if (seguro || random.nextInt(3) == 0) {
                    tame(persona);
                    setOrderedToSit(true);
                    level().broadcastEntityEvent(this, (byte) 7);
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isTame() && isFood(objeto) && getHealth() < getMaxHealth()) {
            if (!level().isClientSide) {
                objeto.consume(1, persona);
                heal(6);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        var resultado = super.mobInteract(persona, mano);
        if (resultado.consumesAction() || !isOwnedBy(persona)) return resultado;
        if (!level().isClientSide) {
            setOrderedToSit(!isOrderedToSit());
            jumping = false;
            navigation.stop();
            setTarget(null);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel mundo, AgeableMob otro) {
        var cria = Criaturas.ZORRO.get().create(mundo);
        if (cria != null && isTame()) {
            cria.setOwnerUUID(getOwnerUUID());
            cria.setTame(true, true);
        }
        return cria;
    }

    @Override
    protected void playStepSound(BlockPos donde, BlockState estado) {
        playSound(SoundEvents.WOLF_STEP, 0.1F, 1.3F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isTame() ? SoundEvents.FOX_SLEEP : Sonidos.ZORRO.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource origen) {
        return SoundEvents.FOX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FOX_DEATH;
    }
}
