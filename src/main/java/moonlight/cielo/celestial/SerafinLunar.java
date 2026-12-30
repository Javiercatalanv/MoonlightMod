package moonlight.cielo.celestial;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import moonlight.cielo.logica.celestial.Salida;
import moonlight.cielo.logica.celestial.Serafines;
import moonlight.cielo.logica.celestial.Tajo;
import moonlight.cielo.logica.celestial.Zona;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Un serafín: vuela alrededor de Aelyra y marca a alguien con un rayo recto. Solo existe dentro de un `Encuentro`. */
public final class SerafinLunar extends Monster {
    private static final EntityDataAccessor<ZonasCelestiales> RAYO = SynchedEntityData.defineId(SerafinLunar.class, Celestial.ZONAS.get());
    /** Desde qué tick del mundo se está deshaciendo, o cero. */
    private static final EntityDataAccessor<Long> VUELVE = SynchedEntityData.defineId(SerafinLunar.class, EntityDataSerializers.LONG);
    /** Lo que avanza por tick para volver a su vuelta después de disparar. */
    private static final double VUELA = 0.45;

    Compania compania;
    private double angulo;
    private long primero;
    private int numero;
    private final Set<UUID> tocados = new HashSet<>();

    public SerafinLunar(EntityType<? extends SerafinLunar> tipo, Level mundo) {
        super(tipo, mundo);
        xpReward = 0;
        noPhysics = true;
        setNoGravity(true);
    }

    static AttributeSupplier.Builder atributos() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, Serafines.VIDA).add(Attributes.ARMOR, 0)
            .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ATTACK_DAMAGE, Serafines.DANO);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        super.defineSynchedData(datos);
        datos.define(RAYO, ZonasCelestiales.NINGUNA);
        datos.define(VUELVE, 0L);
    }

    /** Todo lo decide `customServerAiStep`. */
    @Override
    protected void registerGoals() {}

    /** El rayo que está cargando o disparando, o nada. Quien llega tarde lo ve donde va. */
    public Zona rayo() {
        var todas = entityData.get(RAYO).todas();
        return todas.isEmpty() ? null : todas.getFirst();
    }

    public boolean vuelve() {
        return entityData.get(VUELVE) != 0;
    }

    /** Ticks desde que empezó a deshacerse. */
    public float volviendo(float parcial) {
        return Math.max(0, level().getGameTime() - entityData.get(VUELVE) + parcial);
    }

    /** Deja de pelear y su luz regresa a ella. No es una victoria: nadie lo venció. */
    void volver() {
        entityData.set(RAYO, ZonasCelestiales.NINGUNA);
        entityData.set(VUELVE, level().getGameTime());
    }

    void preparar(Compania compania, int cual, int cuantos) {
        this.compania = compania;
        angulo = 2 * Math.PI * cual / cuantos;
        primero = level().getGameTime() + 20 + Serafines.desfase(cual, cuantos);
        setPos(puesto());
        mirar((float) Tajo.rumbo(compania.jefa.getX() - getX(), compania.jefa.getZ() - getZ()) + 180);
    }

    private Vec3 puesto() {
        var ella = compania.jefa.position();
        var donde = new Vec3(ella.x + Math.sin(angulo) * Serafines.LEJOS, ella.y + Serafines.ALTO, ella.z + Math.cos(angulo) * Serafines.LEJOS);
        // Ninguno queda fuera de la plataforma, donde no se le podría pegar.
        var centro = compania.encuentro.centro;
        double lejos = Math.hypot(donde.x - centro.x, donde.z - centro.z), borde = compania.encuentro.correa() + Tajo.HASTA - 3;
        return lejos <= borde ? donde : new Vec3(centro.x + (donde.x - centro.x) / lejos * borde, donde.y, centro.z + (donde.z - centro.z) / lejos * borde);
    }

    private void mirar(float rumbo) {
        setYRot(rumbo);
        yBodyRot = yHeadRot = rumbo;
    }

    @Override
    protected void customServerAiStep() {
        if (compania == null || compania.jefa.isRemoved()) {
            discard();
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        if (vuelve()) {
            if (volviendo(0) >= Serafines.VUELVE) discard();
            return;
        }
        angulo += Serafines.GIRO;
        long ahora = level().getGameTime();
        var rayo = rayo();
        if (rayo != null && rayo.termino(ahora)) {
            entityData.set(RAYO, ZonasCelestiales.NINGUNA);
            rayo = null;
        }
        if (rayo != null) {
            disparar(rayo, ahora);
            return;
        }
        var va = puesto().subtract(position());
        setPos(va.length() <= VUELA ? puesto() : position().add(va.normalize().scale(VUELA)));
        var cerca = compania.encuentro.masCerca(position());
        if (cerca != null) mirar(Mth.approachDegrees(getYRot(), (float) Tajo.rumbo(cerca.getX() - getX(), cerca.getZ() - getZ()), 14));
        if (ahora < primero) return;
        var personas = compania.encuentro.presentes();
        if (personas.isEmpty()) return;
        // El pasillo va por el piso, bajo el rayo.
        double piso = compania.jefa.getY();
        var estan = personas.stream().map(p -> new Salida.Persona(p.getX(), piso, p.getZ(), p.getKnownMovement().x, p.getKnownMovement().z)).toList();
        var nuevo = Serafines.apunta(numero, ahora, getX(), piso, getZ(), estan, random.nextInt(estan.size()), compania.peligros());
        // Ahora encerraría a alguien: espera un poco.
        if (nuevo == null && ahora - primero < Serafines.ESPERA) return;
        primero += Serafines.CADA * Math.max(1, (ahora - primero) / Serafines.CADA + 1);
        if (nuevo == null) return;
        numero++;
        mirar(nuevo.rumbo());
        tocados.clear();
        entityData.set(RAYO, new ZonasCelestiales(List.of(nuevo)));
        Escena.serafinCarga(this);
    }

    private void disparar(Zona rayo, long ahora) {
        mirar(rayo.rumbo());
        if (ahora == rayo.nace() + rayo.aviso()) Escena.serafinDispara(this);
        for (var persona : compania.encuentro.presentes()) {
            // Un pilar lo tapa.
            if (rayo.golpea(ahora, persona.getX(), persona.getY(), persona.getZ()) && hasLineOfSight(persona) && tocados.add(persona.getUUID())) {
                Juramento.deArea(() -> persona.hurt(damageSources().mobAttack(this), rayo.dano()));
            }
        }
    }

    @Override
    public boolean hurt(DamageSource origen, float cuanto) {
        if (vuelve() && !origen.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || origen.is(DamageTypes.IN_WALL) || Compania.propio(origen.getEntity())) return false;
        boolean dolio = super.hurt(origen, cuanto);
        if (dolio && compania != null && origen.getEntity() instanceof ServerPlayer jugador) compania.encuentro.participa(jugador);
        return dolio;
    }

    @Override
    public void die(DamageSource origen) {
        super.die(origen);
        if (level().isClientSide || !dead) return;
        entityData.set(RAYO, ZonasCelestiales.NINGUNA);
        Escena.serafinCae(this);
        if (compania != null) compania.cayo(this);
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !vuelve() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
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

    /** Las alas salen de la caja de daño. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return rayo() == null && !vuelve() ? getBoundingBox().inflate(1.2, 0.6, 1.2) : getBoundingBox().inflate(Serafines.LARGO, 3, Serafines.LARGO);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource origen) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }
}
