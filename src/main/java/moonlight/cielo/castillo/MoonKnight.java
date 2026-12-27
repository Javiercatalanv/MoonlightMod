package moonlight.cielo.castillo;

import moonlight.cielo.Registro;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;

/** Los soldados del castillo. Con espada o con arco, y casi nunca solos. */
public final class MoonKnight extends Monster implements RangedAttackMob {
    private Goal conEspada;
    private Goal conArco;

    public MoonKnight(EntityType<? extends MoonKnight> tipo, Level mundo) {
        super(tipo, mundo);
        xpReward = 12;
        for (var parte : EquipmentSlot.values()) setDropChance(parte, 0);
        elegir();
    }

    public static AttributeSupplier.Builder atributos() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 44).add(Attributes.ARMOR, 10).add(Attributes.ATTACK_DAMAGE, 2)
            .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 26).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    public static boolean puedeAparecer(EntityType<MoonKnight> tipo, ServerLevelAccessor mundo, MobSpawnType motivo, BlockPos donde, RandomSource azar) {
        return mundo.getDifficulty() != Difficulty.PEACEFUL && checkMobSpawnRules(tipo, mundo, motivo, donde, azar);
    }

    /** Los castillos están iluminados: a ellos la luz no les molesta. */
    @Override
    public float getWalkTargetValue(BlockPos donde, LevelReader mundo) {
        return 0;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7, 0.0005F));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, MoonKnight.class, MoonKing.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public void armar(boolean arco) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(arco ? Items.BOW : Registro.ESPADA_LUNAR.get()));
        elegir();
    }

    private void elegir() {
        if (level() == null || level().isClientSide) return;
        if (conEspada == null) {
            conEspada = new MeleeAttackGoal(this, 1.15, false);
            conArco = new RangedBowAttackGoal<>(this, 1, 28, 18);
        }
        goalSelector.removeGoal(conEspada);
        goalSelector.removeGoal(conArco);
        goalSelector.addGoal(2, conArquero() ? conArco : conEspada);
    }

    public boolean conArquero() {
        return getMainHandItem().is(Items.BOW);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor mundo, DifficultyInstance dificultad, MobSpawnType motivo, SpawnGroupData grupo) {
        var resultado = super.finalizeSpawn(mundo, dificultad, motivo, grupo);
        armar(random.nextInt(4) == 0);
        return resultado;
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag datos) {
        super.readAdditionalSaveData(datos);
        elegir();
    }

    @Override
    public void performRangedAttack(LivingEntity a, float fuerza) {
        var arco = getItemInHand(ProjectileUtil.getWeaponHoldingHand(this, objeto -> objeto instanceof BowItem));
        var flecha = ProjectileUtil.getMobArrow(this, new ItemStack(Items.ARROW), fuerza, arco);
        double x = a.getX() - getX(), y = a.getY(0.3333) - flecha.getY(), z = a.getZ() - getZ();
        flecha.setBaseDamage(flecha.getBaseDamage() + 1.5);
        flecha.shoot(x, y + Math.sqrt(x * x + z * z) * 0.2, z, 1.7F, 5);
        playSound(SoundEvents.SKELETON_SHOOT, 1, 0.8F + random.nextFloat() * 0.2F);
        level().addFreshEntity(flecha);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ARMOR_EQUIP_CHAIN.value();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource origen) {
        return SoundEvents.ARMOR_EQUIP_NETHERITE.value();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DAMAGE;
    }
}
