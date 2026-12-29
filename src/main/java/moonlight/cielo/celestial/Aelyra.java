package moonlight.cielo.celestial;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import moonlight.cielo.Sonidos;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Eleccion;
import moonlight.cielo.logica.celestial.Gravedad;
import moonlight.cielo.logica.celestial.Lluvia;
import moonlight.cielo.logica.celestial.Tajo;
import moonlight.cielo.logica.celestial.Zona;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * La diosa lunar. Aquí están su cuerpo, sus fases y cuándo ataca; la forma de cada ataque está en `logica.celestial`.
 * Cuándo empieza y termina la pelea lo decide su `Encuentro`: sin uno, desaparece.
 */
public final class Aelyra extends Monster {
    private static final EntityDataAccessor<EstadoCelestial> ESTADO = SynchedEntityData.defineId(Aelyra.class, Celestial.ESTADO.get());
    private static final EntityDataAccessor<ZonasCelestiales> ZONAS = SynchedEntityData.defineId(Aelyra.class, Celestial.ZONAS.get());
    /** Minecraft no deja pasar de 1024. Siempre tiene esta, y lo que recibe se ajusta a la vida que se quiere. */
    static final float VIDA_INTERNA = 1000;
    /** Con qué parte de la vida termina cada fase. */
    private static final float[] PISOS = {0.75F, 0.5F, 0.2F, 0};
    private static final int DESCANSO = 24;
    /** Se acerca hasta aquí. Desde dónde ataca lo dice `Eleccion`. */
    private static final double CERCA = 6;
    private static final float DANO_TAJO = 12;

    Encuentro encuentro;
    private float vida = 2000;
    private int descanso = 50;
    private boolean sinPiso;
    private ServerPlayer presa;
    private Accion anterior;
    private int oleada, zonaNueva;
    private final Set<UUID> golpeados = new HashSet<>();
    /** A quién ya le pegó cada zona: una sola vez por persona. */
    private final Set<Tocada> tocadas = new HashSet<>();

    private record Tocada(int zona, UUID quien) {}

    public Aelyra(EntityType<? extends Aelyra> tipo, Level mundo) {
        super(tipo, mundo);
        xpReward = 0;
    }

    static AttributeSupplier.Builder atributos() {
        // Sin armadura: así el ajuste de la vida es exacto.
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, VIDA_INTERNA).add(Attributes.ARMOR, 0)
            .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, 1)
            .add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.ATTACK_DAMAGE, DANO_TAJO);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        super.defineSynchedData(datos);
        datos.define(ESTADO, EstadoCelestial.NUEVO);
        datos.define(ZONAS, ZonasCelestiales.NINGUNA);
    }

    /** Todo lo decide `customServerAiStep`. */
    @Override
    protected void registerGoals() {}

    // ------------------------------------------------------------- lo que ven todos

    public EstadoCelestial estado() {
        return entityData.get(ESTADO);
    }

    /** Las zonas de peligro que hay en el piso. El tajo no usa: su forma sale entera del estado. */
    public List<Zona> zonas() {
        return entityData.get(ZONAS).todas();
    }

    /** Lo que hace ahora. Si ya pasó su tiempo es reposo, aunque no haya llegado otra acción. */
    public Accion accion() {
        var estado = estado();
        return estado.accion() == Accion.CAIDA || level().getGameTime() - estado.inicio() <= estado.accion().dura() ? estado.accion() : Accion.REPOSO;
    }

    /** Ticks desde que empezó la acción. Nunca parte de cero para quien llega tarde. */
    public float tiempo(float parcial) {
        return Math.max(0, level().getGameTime() - estado().inicio() + parcial);
    }

    public int fase() {
        return estado().fase();
    }

    // ------------------------------------------------------------- la pelea

    private void empezar(Accion accion, int fase) {
        var antes = estado();
        entityData.set(ESTADO, new EstadoCelestial(antes.serie() + 1, fase, accion, level().getGameTime(), position(), getYRot(), random.nextInt(),
            presa == null ? List.of() : List.of(presa.getId())));
    }

    /** Lanza ese ataque ya, hacia quien le toque. */
    void atacar(Accion accion) {
        if (!sirve(presa)) presa = encuentro.turno(position());
        if (presa != null) {
            mirar(presa.position(), 360);
            encuentro.tocado(presa);
        }
        getNavigation().stop();
        golpeados.clear();
        borrarZonas();
        descanso = DESCANSO;
        anterior = accion;
        empezar(accion, fase());
        switch (accion) {
            case TAJO_CRECIENTE -> playSound(Sonidos.AELYRA_AVISO.get(), 3, 1F);
            case LLUVIA_LUNAR -> {
                oleada = 0;
                lluvia(0);
            }
            case GRAVEDAD -> {
                nacen(List.of(Gravedad.estallido(zonaNueva, estado().inicio(), getX(), getY(), getZ())));
                Escena.gravedadAvisa(this);
            }
            default -> {}
        }
        // El siguiente ataque es para otra persona.
        presa = null;
    }

    private boolean sirve(ServerPlayer quien) {
        return quien != null && encuentro.presentes().contains(quien);
    }

    /** Entra en escena: por un momento no hace nada ni se la puede herir. */
    void aparecer() {
        empezar(Accion.APARICION, 0);
    }

    void vida(float cuanta) {
        vida = cuanta;
    }

    float vida() {
        return vida;
    }

    /** Para probar: pasa a esa fase, de 0 a 3, con la vida con que empieza. */
    void fase(int cual) {
        borrarZonas();
        empezar(Accion.CAMBIO_FASE, cual);
        super.setHealth(cual == 0 ? VIDA_INTERNA : VIDA_INTERNA * PISOS[cual - 1]);
    }

    private void mirar(Vec3 a, float maximo) {
        float quiere = (float) Tajo.rumbo(a.x - getX(), a.z - getZ());
        setYRot(Mth.approachDegrees(getYRot(), quiere, maximo));
        yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (encuentro == null) {
            discard();
            return;
        }
        if (fase() < 3 && getHealth() <= piso() + 0.01F) {
            getNavigation().stop();
            // Lo que estaba por caer ya no cae.
            borrarZonas();
            empezar(Accion.CAMBIO_FASE, fase() + 1);
            descanso = DESCANSO;
            playSound(Sonidos.AELYRA_FASE.get(), 4, 1F);
            encuentro.avisar("aelyra_fase" + fase());
        }
        int t = (int) (level().getGameTime() - estado().inicio());
        switch (accion()) {
            case TAJO_CRECIENTE -> tajo(t);
            case LLUVIA_LUNAR -> lluvia(t);
            case GRAVEDAD -> gravedad(t);
            case REPOSO -> rondar();
            default -> quieta();
        }
        zonasDelPiso();
    }

    private void quieta() {
        getNavigation().stop();
        setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
        // El cuerpo no gira durante un ataque: su rumbo es el que se anunció.
        setYRot(estado().rumbo());
        yBodyRot = yHeadRot = getYRot();
    }

    private void rondar() {
        // Sigue a la misma persona hasta atacarla; después le toca a otra.
        if (!sirve(presa)) presa = encuentro.turno(position());
        if (presa == null) {
            getNavigation().stop();
            return;
        }
        mirar(presa.position(), 12);
        double lejos = Math.hypot(presa.getX() - getX(), presa.getZ() - getZ());
        var centro = encuentro.centro;
        var destino = presa.position();
        // Persigue sin alejarse del centro.
        var afuera = destino.subtract(centro).multiply(1, 0, 1);
        // Así ningún ataque cae fuera de la zona de pelea.
        double correa = encuentro.correa();
        if (afuera.length() > correa) destino = centro.add(afuera.normalize().scale(correa));
        if (lejos > CERCA && position().distanceToSqr(destino) > 1) getNavigation().moveTo(destino.x, destino.y, destino.z, 1);
        else getNavigation().stop();
        if (--descanso > 0) return;
        var cercana = encuentro.masCerca(position());
        var puede = Eleccion.posibles(fase(), lejos, Math.abs(presa.getY() - getY()) <= Tajo.ALTO, Math.hypot(cercana.getX() - getX(), cercana.getZ() - getZ()));
        var sigue = Eleccion.elegir(puede, anterior, random.nextDouble(), -descanso);
        if (sigue != null) atacar(sigue);
    }

    // ------------------------------------------------------------- las zonas

    private void nacen(List<Zona> nuevas) {
        var todas = new ArrayList<>(zonas());
        todas.addAll(nuevas);
        zonaNueva += nuevas.size();
        entityData.set(ZONAS, new ZonasCelestiales(todas));
    }

    private void borrarZonas() {
        tocadas.clear();
        if (!zonas().isEmpty()) entityData.set(ZONAS, ZonasCelestiales.NINGUNA);
    }

    /** Pega con las que toque y borra las que terminaron. Las zonas siguen aunque la acción que las hizo haya acabado. */
    private void zonasDelPiso() {
        var zonas = zonas();
        if (zonas.isEmpty()) return;
        long ahora = level().getGameTime();
        for (var zona : zonas) {
            if (!zona.pegando(ahora)) continue;
            if (ahora == zona.nace() + zona.aviso()) Escena.golpeZona(this, zona);
            float dano = zona.accion() == Accion.GRAVEDAD ? Gravedad.DANO : Lluvia.DANO;
            for (var persona : encuentro.presentes()) {
                if (zona.golpea(ahora, persona.getX(), persona.getY(), persona.getZ()) && tocadas.add(new Tocada(zona.numero(), persona.getUUID()))) {
                    persona.hurt(damageSources().mobAttack(this), dano);
                }
            }
        }
        var quedan = zonas.stream().filter(zona -> !zona.termino(ahora)).toList();
        if (quedan.size() < zonas.size()) entityData.set(ZONAS, new ZonasCelestiales(quedan));
    }

    private void lluvia(int t) {
        quieta();
        while (oleada < Lluvia.OLEADAS && t >= Lluvia.sale(oleada)) {
            // Las de la oleada anterior que ya terminaron se van antes de que nazcan otras.
            long ahora = level().getGameTime();
            if (zonas().stream().anyMatch(zona -> zona.termino(ahora))) entityData.set(ZONAS, new ZonasCelestiales(zonas().stream().filter(zona -> !zona.termino(ahora)).toList()));
            var personas = encuentro.porTurno(position()).stream().map(p -> new double[] {p.getX(), suelo(p), p.getZ()}).toList();
            nacen(Lluvia.oleada(zonaNueva, estado().inicio() + Lluvia.sale(oleada), personas, encuentro.centro.x, encuentro.centro.z,
                encuentro.correa() + Tajo.HASTA - Lluvia.RADIO, new Random(estado().semilla() + 31L * oleada)));
            Escena.lluviaSuelta(this, oleada++);
        }
    }

    private void gravedad(int t) {
        quieta();
        // Lo que arrastra lo hace el juego de cada persona: aquí solo se oye.
        if (t == Gravedad.EMPIEZA) Escena.gravedadTira(this);
    }

    /** El piso bajo esa persona: si va saltando, la zona no queda en el aire. */
    private double suelo(ServerPlayer quien) {
        if (quien.onGround()) return quien.getY();
        var toca = level().clip(new net.minecraft.world.level.ClipContext(quien.position().add(0, 0.1, 0), quien.position().subtract(0, Zona.ALTO, 0),
            net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, quien));
        return toca.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? quien.getY() : toca.getLocation().y;
    }

    private void tajo(int t) {
        quieta();
        if (t == Accion.TAJO_CRECIENTE.aviso) playSound(Sonidos.AELYRA_TAJO.get(), 4, 1F);
        var estado = estado();
        for (var persona : encuentro.presentes()) {
            var d = persona.position().subtract(estado.origen());
            if (golpeados.contains(persona.getUUID()) || !Tajo.golpea(t, d.x, d.y, d.z, estado.rumbo())) continue;
            golpeados.add(persona.getUUID());
            persona.hurt(damageSources().mobAttack(this), DANO_TAJO);
        }
    }

    // ------------------------------------------------------------- lo que recibe

    private float piso() {
        return VIDA_INTERNA * PISOS[fase()];
    }

    /** Ningún golpe se salta una fase. */
    @Override
    public void setHealth(float cuanta) {
        super.setHealth(encuentro == null || sinPiso ? cuanta : Math.max(cuanta, piso()));
    }

    @Override
    public boolean hurt(DamageSource origen, float cuanto) {
        if (level().isClientSide) return false;
        if (origen.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            sinPiso = true;
            return super.hurt(origen, cuanto);
        }
        if (accion() == Accion.CAMBIO_FASE || accion() == Accion.APARICION || origen.is(DamageTypes.IN_WALL) || origen.getEntity() == this) return false;
        boolean dolio = super.hurt(origen, cuanto * VIDA_INTERNA / vida);
        if (dolio && encuentro != null && origen.getEntity() instanceof ServerPlayer jugador) encuentro.participa(jugador);
        return dolio;
    }

    @Override
    public void die(DamageSource origen) {
        super.die(origen);
        if (!(level() instanceof ServerLevel mundo) || !dead) return;
        borrarZonas();
        empezar(Accion.CAIDA, fase());
        mundo.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.2, getZ(), 42, 0.6, 1.4, 0.6, 0.08);
        playSound(Sonidos.AELYRA_CAIDA.get(), 4, 1F);
    }

    /** Cae más lento que una criatura cualquiera. */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (deathTime >= Accion.CAIDA.dura() && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public boolean causeFallDamage(float altura, float factor, DamageSource origen) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double lejos) {
        return false;
    }

    /** Nadie la sube a un bote ni a un carro. */
    @Override
    protected boolean canRide(net.minecraft.world.entity.Entity vehiculo) {
        return false;
    }

    /** La dificultad la mira el encuentro, que además limpia lo demás. */
    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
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
