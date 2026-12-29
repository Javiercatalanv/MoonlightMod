package moonlight.cielo.celestial;

import java.util.Optional;
import java.util.UUID;
import moonlight.cielo.logica.celestial.Reflejo;
import moonlight.cielo.logica.celestial.Reflejo.Momento;
import moonlight.cielo.logica.celestial.Tajo;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Una copia de agua de alguien. De esa persona solo sabe quién es: su skin la pone el juego de cada uno, y no toma ni sus cosas,
 * ni su vida, ni sus encantamientos. Está desde que aparece el charco, pero hasta que sale no pega ni se le pega.
 */
public final class ReflejoLunar extends Monster {
    private static final EntityDataAccessor<Integer> MOMENTO = SynchedEntityData.defineId(ReflejoLunar.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> INICIO = SynchedEntityData.defineId(ReflejoLunar.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Optional<UUID>> DUENO = SynchedEntityData.defineId(ReflejoLunar.class, EntityDataSerializers.OPTIONAL_UUID);

    Compania compania;
    private long vence, puedePegar;

    public ReflejoLunar(EntityType<? extends ReflejoLunar> tipo, Level mundo) {
        super(tipo, mundo);
        xpReward = 0;
    }

    static AttributeSupplier.Builder atributos() {
        // Con esta rapidez avanza 0,19 bloques por tick; caminar son 0,216.
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, Reflejo.VIDA).add(Attributes.ARMOR, 0)
            .add(Attributes.MOVEMENT_SPEED, 0.298).add(Attributes.FOLLOW_RANGE, 64).add(Attributes.ATTACK_DAMAGE, Reflejo.DANO).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        super.defineSynchedData(datos);
        datos.define(MOMENTO, 0);
        datos.define(INICIO, 0L);
        datos.define(DUENO, Optional.empty());
    }

    @Override
    protected void registerGoals() {}

    public Momento momento() {
        return Momento.de(entityData.get(MOMENTO));
    }

    /** Ticks desde que empezó lo que hace. */
    public float tiempo(float parcial) {
        return Math.max(0, level().getGameTime() - entityData.get(INICIO) + parcial);
    }

    /** De quién es, o nulo. */
    public UUID dueno() {
        return entityData.get(DUENO).orElse(null);
    }

    private void pasar(Momento cual) {
        entityData.set(MOMENTO, cual.ordinal());
        entityData.set(INICIO, level().getGameTime());
    }

    void preparar(Compania compania, ServerPlayer quien) {
        this.compania = compania;
        entityData.set(DUENO, Optional.of(quien.getUUID()));
        pasar(Momento.CHARCO);
        mirar(quien, 360);
    }

    private boolean solida() {
        return momento() == Momento.BUSCA || momento() == Momento.GOLPEA;
    }

    /** Se vuelve agua, sin que nadie la haya vencido. */
    void deshacer() {
        if (isDeadOrDying() || momento() == Momento.DESHACE) return;
        getNavigation().stop();
        pasar(Momento.DESHACE);
        Escena.reflejoDeshace(this);
    }

    private void mirar(net.minecraft.world.entity.Entity a, float maximo) {
        setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), (float) Tajo.rumbo(a.getX() - getX(), a.getZ() - getZ()), maximo));
        yBodyRot = yHeadRot = getYRot();
    }

    /** A la persona que copia; si ya no está, a la que tenga más cerca. */
    private ServerPlayer presa() {
        for (var persona : compania.encuentro.presentes()) if (persona.getUUID().equals(dueno())) return persona;
        return compania.encuentro.masCerca(position());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (compania == null || compania.jefa.isRemoved()) {
            discard();
            return;
        }
        int t = (int) tiempo(0);
        var presa = presa();
        if (!solida()) getNavigation().stop();
        switch (momento()) {
            case CHARCO -> {
                if (presa != null) mirar(presa, 6);
                if (t < Reflejo.CHARCO) return;
                pasar(Momento.SURGE);
                Escena.reflejoSurge(this);
            }
            case SURGE -> {
                if (t < Reflejo.SURGE) return;
                vence = level().getGameTime() + Reflejo.VIVE;
                pasar(Momento.BUSCA);
            }
            case BUSCA -> {
                if (level().getGameTime() >= vence) deshacer();
                else if (presa == null) getNavigation().stop();
                else {
                    mirar(presa, 20);
                    double lejos = Math.hypot(presa.getX() - getX(), presa.getZ() - getZ());
                    if (lejos > Reflejo.ALCANCE * 0.7) getNavigation().moveTo(presa, 1);
                    else getNavigation().stop();
                    if (level().getGameTime() >= puedePegar && alcanza(presa)) {
                        puedePegar = level().getGameTime() + Reflejo.CICLO;
                        getNavigation().stop();
                        pasar(Momento.GOLPEA);
                        Escena.reflejoLevanta(this);
                    }
                }
            }
            case GOLPEA -> {
                getNavigation().stop();
                // El rumbo del golpe queda fijo cuando el brazo ya está arriba.
                if (presa != null && t < Reflejo.LEVANTA / 2) mirar(presa, 20);
                if (t == Reflejo.LEVANTA && presa != null) {
                    Escena.reflejoPega(this);
                    double lado = Math.abs(Tajo.diferencia(Tajo.rumbo(presa.getX() - getX(), presa.getZ() - getZ()), getYRot()));
                    if (alcanza(presa) && lado < 70) presa.hurt(damageSources().mobAttack(this), Reflejo.DANO);
                }
                if (t >= Reflejo.LEVANTA + Reflejo.BAJA) pasar(Momento.BUSCA);
            }
            case DESHACE -> {
                if (t >= Reflejo.DESHACE) discard();
            }
        }
    }

    private boolean alcanza(ServerPlayer quien) {
        return Math.hypot(quien.getX() - getX(), quien.getZ() - getZ()) <= Reflejo.ALCANCE && Math.abs(quien.getY() - getY()) < 2 && hasLineOfSight(quien);
    }

    @Override
    public boolean hurt(DamageSource origen, float cuanto) {
        if (origen.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(origen, cuanto);
        if (!level().isClientSide && !solida() || origen.is(DamageTypes.IN_WALL) || Compania.propio(origen.getEntity())) return false;
        boolean dolio = super.hurt(origen, cuanto);
        if (dolio && compania != null && origen.getEntity() instanceof ServerPlayer jugador) compania.encuentro.participa(jugador);
        return dolio;
    }

    @Override
    public void die(DamageSource origen) {
        super.die(origen);
        if (level().isClientSide || !dead) return;
        pasar(Momento.DESHACE);
        Escena.reflejoDeshace(this);
    }

    /** Se disuelve en el mismo tiempo, la hayan vencido o no. */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (deathTime >= Reflejo.DESHACE && !level().isClientSide && !isRemoved()) remove(RemovalReason.KILLED);
    }

    @Override
    public boolean isPickable() {
        return solida() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return solida() && super.isPushable();
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float altura, float factor, DamageSource origen) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double lejos) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    protected boolean canRide(net.minecraft.world.entity.Entity vehiculo) {
        return false;
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.6, 0.6, 1.6);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource origen) {
        return SoundEvents.PLAYER_SPLASH_HIGH_SPEED;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }
}
