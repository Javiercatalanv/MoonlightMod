package moonlight.cielo.castillo;

import moonlight.cielo.Registro;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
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
    /** Los que llama el rey: oscuros, salen de su sombra y se deshacen con él. */
    private static final EntityDataAccessor<Boolean> SOMBRA = SynchedEntityData.defineId(MoonKnight.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SALIENDO = SynchedEntityData.defineId(MoonKnight.class, EntityDataSerializers.BOOLEAN);
    public static final int SALIR = 30;

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        super.defineSynchedData(datos);
        datos.define(SOMBRA, false);
        datos.define(SALIENDO, false);
    }

    public boolean deSombra() {
        return entityData.get(SOMBRA);
    }

    public boolean saliendo() {
        return entityData.get(SALIENDO);
    }

    /** Lo que le falta para salir del suelo, de 1 a 0. */
    public float enterrado(float parcial) {
        return saliendo() ? net.minecraft.util.Mth.clamp(1 - (tickCount + parcial) / SALIR, 0, 1) : 0;
    }

    /** Lo vuelve un soldado de sombra, que parte bajo el suelo. */
    public void salirDeLaSombra() {
        entityData.set(SOMBRA, true);
        entityData.set(SALIENDO, true);
        xpReward = 4;
    }

    private void deshacer(ServerLevel mundo) {
        mundo.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1, getZ(), 24, 0.3, 0.7, 0.3, 0.03);
        mundo.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 1, getZ(), 14, 0.3, 0.7, 0.3, 0.03);
        discard();
    }

    @Override
    protected boolean isImmobile() {
        return saliendo() || super.isImmobile();
    }

    @Override
    public boolean isPickable() {
        return !saliendo() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return !saliendo() && super.isPushable();
    }

    @Override
    public boolean hurt(DamageSource origen, float cuanto) {
        return (!saliendo() || origen.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) && super.hurt(origen, cuanto);
    }

    /** Los de sombra no dejan nada: si no, bastaría con dejar vivo al rey para juntar insignias. */
    @Override
    protected boolean shouldDropLoot() {
        return !deSombra() && super.shouldDropLoot();
    }

    @Override
    protected Component getTypeName() {
        return deSombra() ? Component.translatable("entity.moonlight_cielo.moon_knight.sombra") : super.getTypeName();
    }

    private int saludo;
    private BlockPos puesto, destino;

    void saludar() {
        saludo = 18;
        level().broadcastEntityEvent(this, (byte) 91);
    }

    @Override
    public void handleEntityEvent(byte evento) {
        if (evento == 91) saludo = 18;
        else super.handleEntityEvent(evento);
    }

    public float reverencia(float parcial) {
        return saludo <= 0 ? 0 : net.minecraft.util.Mth.sin((saludo - parcial) * net.minecraft.util.Mth.PI / 18F);
    }

    @Override
    public void tick() {
        super.tick();
        if (saludo > 0) saludo--;
        if (!deSombra() || !(level() instanceof ServerLevel mundo)) return;
        if (tickCount % 10 == 0 && mundo.getEntitiesOfClass(MoonKing.class, getBoundingBox().inflate(72), LivingEntity::isAlive).isEmpty()) {
            deshacer(mundo);
        } else if (saliendo()) {
            mundo.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 0.1, getZ(), 3, 0.35, 0.05, 0.35, 0.01);
            if (tickCount % 3 == 0) mundo.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX(), getY() + 0.1, getZ(), 2, 0.45, 0.05, 0.45, 0.01);
            if (tickCount >= SALIR) entityData.set(SALIENDO, false);
        }
    }

    private boolean capitan;
    private Goal paseo;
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
        paseo = new WaterAvoidingRandomStrollGoal(this, 0.7, 0.0005F);
        goalSelector.addGoal(6, paseo);
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, MoonKnight.class, MoonKing.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    void guardar(BlockPos inicio, BlockPos fin, boolean jefe) {
        puesto = inicio.immutable();
        destino = fin.immutable();
        capitan = jefe;
        goalSelector.removeGoal(paseo);
        if (jefe) {
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(64);
            getAttribute(Attributes.ARMOR).setBaseValue(14);
            setHealth(getMaxHealth());
            setCustomName(net.minecraft.network.chat.Component.translatable("guardia.moonlight_cielo.capitan"));
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (puesto == null || getTarget() != null || tickCount % 20 != 0) return;
        // Parejas en carriles paralelos, sincronizadas por la hora del mundo.
        var punto = (level().getGameTime() / 120L) % 2 == 0 ? puesto : destino;
        if (!blockPosition().closerThan(punto, 1.5))
            getNavigation().moveTo(punto.getX() + 0.5, punto.getY(), punto.getZ() + 0.5, 0.7);
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState estado) {
        playSound(moonlight.cielo.Sonidos.PASO.get(), 0.38F, capitan ? 0.78F : 1F);
    }

    @Override
    public void die(DamageSource origen) {
        super.die(origen);
        if (level() instanceof net.minecraft.server.level.ServerLevel mundo)
            mundo.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, getX(), getY()+1, getZ(), 22, .28, .55, .28, .04);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag datos) {
        super.addAdditionalSaveData(datos);
        datos.putBoolean("sombra", deSombra());
        if (puesto == null) return;
        datos.putLong("puesto", puesto.asLong());
        datos.putLong("destino", destino.asLong());
        datos.putBoolean("capitan", capitan);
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
        entityData.set(SOMBRA, datos.getBoolean("sombra"));
        if (datos.contains("puesto") && datos.contains("destino")) {
            puesto = BlockPos.of(datos.getLong("puesto"));
            destino = BlockPos.of(datos.getLong("destino"));
            capitan = datos.getBoolean("capitan");
            goalSelector.removeGoal(paseo);
        }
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
