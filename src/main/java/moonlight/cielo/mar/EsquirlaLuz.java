package moonlight.cielo.mar;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Lo que tira el sol: va derecho a donde estaba su presa. Un escudo la para, y solo hiere a personas. */
public final class EsquirlaLuz extends Projectile {
    private static final int VIDA = 70;

    public EsquirlaLuz(EntityType<? extends EsquirlaLuz> tipo, Level mundo) {
        super(tipo, mundo);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {}

    @Override
    public void tick() {
        super.tick();
        var choque = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (choque.getType() != HitResult.Type.MISS) hitTargetOrDeflectSelf(choque);
        if (isRemoved()) return;
        var paso = getDeltaMovement();
        setPos(position().add(paso));
        ProjectileUtil.rotateTowardsMovement(this, 1);
        if (level().isClientSide) {
            // Brasa ligera que acompaña la estela texturada del renderer.
            level().addParticle(ParticleTypes.FLAME, getX() - paso.x * 0.5, getY() + getBbHeight() / 2 - paso.y * 0.5,
                getZ() - paso.z * 0.5, 0, 0, 0);
            if (tickCount % 2 == 0) level().addParticle(ParticleTypes.END_ROD, getX() - paso.x, getY() + getBbHeight() / 2 - paso.y,
                getZ() - paso.z, 0, 0, 0);
        } else if (tickCount > VIDA) {
            discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity quien) {
        return quien instanceof Player && super.canHitEntity(quien);
    }

    @Override
    protected void onHitEntity(EntityHitResult choque) {
        super.onHitEntity(choque);
        choque.getEntity().hurt(damageSources().mobProjectile(this, getOwner() instanceof LivingEntity dueno ? dueno : null), 7);
    }

    @Override
    protected void onHit(HitResult choque) {
        super.onHit(choque);
        if (!(level() instanceof ServerLevel mundo)) return;
        var punto = choque.getLocation();
        mundo.sendParticles(ParticleTypes.FLAME, punto.x, punto.y, punto.z, 18, 0.18, 0.18, 0.18, 0.12);
        mundo.sendParticles(ParticleTypes.END_ROD, punto.x, punto.y, punto.z, 8, 0.12, 0.12, 0.12, 0.10);
        playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.5F, 1.4F);
        discard();
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource origen, float cuanto) {
        return false;
    }
}
