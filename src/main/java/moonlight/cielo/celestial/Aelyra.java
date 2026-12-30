package moonlight.cielo.celestial;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import moonlight.cielo.Sonidos;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Astros;
import moonlight.cielo.logica.celestial.Atraso;
import moonlight.cielo.logica.celestial.Danza;
import moonlight.cielo.logica.celestial.Eleccion;
import moonlight.cielo.logica.celestial.Gravedad;
import moonlight.cielo.logica.celestial.Juicio;
import moonlight.cielo.logica.celestial.Lluvia;
import moonlight.cielo.logica.celestial.Meteoritos;
import moonlight.cielo.logica.celestial.Plumas;
import moonlight.cielo.logica.celestial.Prision;
import moonlight.cielo.logica.celestial.Reparto;
import moonlight.cielo.logica.celestial.Serafines;
import moonlight.cielo.logica.celestial.Tajo;
import moonlight.cielo.logica.celestial.UltimaOrden;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * La diosa lunar. Aquí están su cuerpo, sus fases y cuándo ataca; la forma de cada ataque está en `logica.celestial`.
 * Cuándo empieza y termina la pelea lo decide su `Encuentro`: sin uno, desaparece.
 */
public final class Aelyra extends Monster {
    private static final EntityDataAccessor<EstadoCelestial> ESTADO = SynchedEntityData.defineId(Aelyra.class, Celestial.ESTADO.get());
    private static final EntityDataAccessor<ZonasCelestiales> ZONAS = SynchedEntityData.defineId(Aelyra.class, Celestial.ZONAS.get());
    private static final EntityDataAccessor<PanelCelestial> PANEL = SynchedEntityData.defineId(Aelyra.class, Celestial.PANEL.get());
    /** Minecraft no deja pasar de 1024. Siempre tiene esta, y lo que recibe se ajusta a la vida que se quiere. */
    static final float VIDA_INTERNA = 1000;
    /** Con qué parte de la vida termina cada fase. */
    private static final float[] PISOS = {0.75F, 0.5F, 0.2F, 0};
    /** Lo que espera entre un ataque y otro, y antes del primero. */
    private static final int DESCANSO = 24, ENTRA = 50;
    /** Se acerca hasta aquí. Desde dónde ataca lo dice `Eleccion`. */
    private static final double CERCA = 6;
    private static final float DANO_TAJO = 12;

    Encuentro encuentro;
    Compania compania;
    /** La fase IV en el santuario. Nula antes de empezar, y siempre donde no hay obeliscos. */
    UltimaFase ultima;
    private float vida = 2000;
    private int descanso = ENTRA;
    private boolean sinPiso;
    private ServerPlayer presa;
    private Accion anterior;
    /** Por cuál oleada, abanico o corte va, según el ataque. */
    private int paso;
    private int zonaNueva;
    private final Set<UUID> golpeados = new HashSet<>();
    /** A quién ya le pegó cada zona: una sola vez por persona. */
    private final Set<Tocada> tocadas = new HashSet<>();

    /** Los ataques de la fase III, desde que entra en ella. */
    private Reparto reparto = new Reparto();
    /** Desde qué tick de las órbitas otro cuerpo le puede pegar a esa persona. */
    private final Map<UUID, Integer> respiro = new HashMap<>();
    /** De dónde sale para ir al centro. */
    private Vec3 sale = Vec3.ZERO;

    /** Si el tajo de ahora es de los del cierre. */
    private boolean debil;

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
        datos.define(PANEL, PanelCelestial.NADA);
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

    public PanelCelestial panel() {
        return entityData.get(PANEL);
    }

    void panel(PanelCelestial cual) {
        entityData.set(PANEL, cual);
    }

    /** Lo que hace ahora. Si ya pasó su tiempo es reposo, aunque no haya llegado otra acción. */
    public Accion accion() {
        var estado = estado();
        return estado.accion().sigue() || level().getGameTime() - estado.inicio() <= estado.accion().dura() ? estado.accion() : Accion.REPOSO;
    }

    /** Ticks desde que empezó la acción. Nunca parte de cero para quien llega tarde. */
    public float tiempo(float parcial) {
        return Math.max(0, level().getGameTime() - estado().inicio() + parcial);
    }

    public int fase() {
        return estado().fase();
    }

    // ------------------------------------------------------------- la pelea

    /** Uno de los dos últimos: con lo que le queda de fuerza, hacia quien tenga más cerca. Falso si no hay nadie. */
    boolean tajoDebil(int ordinal) {
        presa = encuentro.masCerca(position());
        if (presa == null) return false;
        atacar(Accion.TAJO_CRECIENTE, ordinal);
        debil = true;
        return true;
    }

    /** Se queda como está, tomando aire. */
    void pausa() {
        empezar(Accion.REPOSO, fase(), position(), random.nextInt(), 3);
    }

    void gira(float hacia) {
        setYRot(hacia);
        yBodyRot = yHeadRot = hacia;
    }

    private void empezar(Accion accion, int fase) {
        empezar(accion, fase, position(), random.nextInt());
    }

    private void empezar(Accion accion, int fase, Vec3 origen, int semilla) {
        empezar(accion, fase, origen, semilla, 0);
    }

    private void empezar(Accion accion, int fase, Vec3 origen, int semilla, int ordinal) {
        var antes = estado();
        entityData.set(ESTADO, new EstadoCelestial(antes.serie() + 1, fase, accion, level().getGameTime(), origen, getYRot(), semilla,
            presa == null ? List.of() : List.of(presa.getId()), ordinal));
    }

    /** Pasa a ese momento de la fase IV, mirando al sur, hacia el medio de la arena. */
    void pasa(Accion accion) {
        getNavigation().stop();
        borrarZonas();
        setYRot(0);
        yBodyRot = yHeadRot = 0;
        empezar(accion, fase());
    }

    /** Lanza ese ataque ya, hacia quien le toque. */
    void atacar(Accion accion) {
        atacar(accion, 0);
    }

    private void atacar(Accion accion, int ordinal) {
        // Los momentos de la fase IV necesitan también a Vaelkor y a los obeliscos: los prepara ella.
        if (accion == Accion.SELLOS || accion == Accion.SUPERNOVA || accion == Accion.RECONOCIMIENTO || accion == Accion.AGOTADA) {
            if (ultima != null) ultima.saltar(accion);
            return;
        }
        if (accion() != Accion.REPOSO) Escena.interrumpe(this, accion());
        if (!sirve(presa)) presa = encuentro.turno(position());
        if (presa != null) {
            mirar(presa.position(), 360);
            // El juicio y las órbitas no van contra nadie, y la prisión marca ella misma a quienes encierra.
            if (accion != Accion.JUICIO && accion != Accion.ORBITAS && accion != Accion.PRISION) encuentro.tocado(presa);
        }
        getNavigation().stop();
        golpeados.clear();
        borrarZonas();
        descanso = DESCANSO;
        anterior = accion;
        debil = false;
        switch (accion) {
            // Los dos cubren toda la arena: su punto es el centro, no ella.
            case JUICIO -> empezar(accion, fase(), encuentro.centro, luz());
            case ORBITAS -> empezar(accion, fase(), encuentro.centro, random.nextInt());
            default -> empezar(accion, fase(), position(), random.nextInt(), ordinal);
        }
        if (fase() == 2) reparto.lanza(accion, level().getGameTime(), random.nextDouble());
        paso = 0;
        switch (accion) {
            case TAJO_CRECIENTE -> playSound(Sonidos.AELYRA_AVISO.get(), 3, 1F);
            case LLUVIA_LUNAR -> lluvia(0);
            case GRAVEDAD -> {
                nacen(List.of(Gravedad.estallido(zonaNueva, estado().inicio(), getX(), getY(), getZ())));
                Escena.gravedadAvisa(this);
            }
            case PLUMAS -> plumas(0);
            case DANZA -> danza(0);
            case METEORITOS -> {
                nacen(Meteoritos.caen(zonaNueva, estado().inicio(), lugares(), encuentro.centro.x, encuentro.centro.z, encuentro.correa() + Tajo.HASTA - Meteoritos.RADIO, new Random(estado().semilla())));
                Escena.meteoritosAvisa(this);
            }
            case REFLEJO_LUNAR -> compania.reflejos(encuentro.porTurno(position()));
            case SERAFINES -> {
                compania.anunciarSerafines();
                Escena.serafinesAvisa(this);
            }
            case JUICIO -> Escena.juicioAvisa(this);
            case ORBITAS -> {
                respiro.clear();
                sale = position();
                Escena.orbitasAvisa(this);
            }
            case PRISION -> {
                compania.encerrar(random);
                Escena.prisionAvisa(this);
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
    public void aparecer() {
        empezar(Accion.APARICION, 0);
        descanso = ENTRA;
        Escena.presenta(this);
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
        Escena.interrumpe(this, accion());
        Escena.cambia(this, cual);
        if (cual > fase()) compania.despedir();
        else compania.limpiar();
        // Al volver a la segunda, los serafines pueden venir de nuevo.
        compania.reiniciar();
        reparto = new Reparto();
        if (ultima != null) ultima.cerrar(false);
        ultima = null;
        empezar(Accion.CAMBIO_FASE, cual);
        descanso = DESCANSO;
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
        compania.avanzar();
        if (fase() < 3 && getHealth() <= VIDA_INTERNA * PISOS[fase()] + 0.01F) {
            getNavigation().stop();
            // Lo que estaba por caer ya no cae.
            borrarZonas();
            Escena.interrumpe(this, accion());
            boolean vuelven = compania.haySerafines();
            compania.despedir();
            boolean tercera = fase() == 1;
            empezar(Accion.CAMBIO_FASE, fase() + 1);
            if (tercera) encuentro.reconocer(Logros.SOBERANA);
            descanso = DESCANSO;
            Escena.cambia(this, fase());
            encuentro.avisar(vuelven ? "aelyra_serafines_vuelven" : "aelyra_fase" + fase());
        } else if (faltanSerafines() && estado().accion() != Accion.SERAFINES && getHealth() <= VIDA_INTERNA * Serafines.LLAMA + 0.01F) {
            atacar(Accion.SERAFINES);
            Escena.amparoEmpieza(this);
            encuentro.avisar("aelyra_amparo");
        } else if (compania.acabanDeVencerlos()) {
            getNavigation().stop();
            borrarZonas();
            Escena.interrumpe(this, accion());
            empezar(Accion.ATURDIDA, fase());
            descanso = DESCANSO;
            Escena.aturdida(this);
        }
        // Con obeliscos, la última fase es la orden de Vaelkor y no más ataques al azar.
        if (fase() == 3 && encuentro.pilares() && accion() != Accion.CAMBIO_FASE && (ultima != null || (ultima = UltimaFase.empezar(this)) != null)) {
            ultima.avanzar();
            if (accion() == Accion.REPOSO || !accion().ataca() || accion() == Accion.SUPERNOVA) {
                quieta();
                return;
            }
        }
        int t = (int) (level().getGameTime() - estado().inicio());
        switch (accion()) {
            case TAJO_CRECIENTE -> tajo(t);
            case LLUVIA_LUNAR -> lluvia(t);
            case GRAVEDAD -> gravedad(t);
            case PLUMAS -> plumas(t);
            case DANZA -> danza(t);
            case JUICIO -> juicio(t);
            case ORBITAS -> orbitas(t);
            case PRISION -> prision(t);
            case SERAFINES -> {
                quieta();
                if (t >= Accion.SERAFINES.aviso && !compania.serafinesLlegaron()) {
                    compania.serafines();
                    Escena.serafinesLlegan(this);
                }
            }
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
        if (fase() == 2 && reparto.espera()) {
            var especial = reparto.toca(level().getGameTime(), especiales(), random.nextDouble());
            if (especial != null) {
                // Nadie recibe uno de estos con algo todavía cayendo.
                if (zonas().isEmpty()) atacar(especial);
                return;
            }
        }
        var cercana = encuentro.masCerca(position());
        var puede = Eleccion.posibles(fase(), lejos, Math.abs(presa.getY() - getY()) <= Tajo.ALTO, Math.hypot(cercana.getX() - getX(), cercana.getZ() - getZ()),
            compania.haySerafines() || compania.hayReflejos(), compania.puedeReflejar());
        var sigue = Eleccion.elegir(puede, anterior, random.nextDouble(), -descanso);
        if (sigue != null) atacar(sigue);
    }

    // ------------------------------------------------------------- la fase III

    /** Cuáles se pueden lanzar aquí y ahora. */
    private List<Accion> especiales() {
        var salen = new ArrayList<Accion>();
        if (encuentro.pilares()) salen.add(Accion.JUICIO);
        if (encuentro.correa() + Tajo.HASTA >= Astros.ARENA) salen.add(Accion.ORBITAS);
        if (compania.puedeEncerrar()) salen.add(Accion.PRISION);
        return salen;
    }

    /** Una semilla con la luz viniendo de donde a nadie le quede lejos una sombra. */
    private int luz() {
        var estan = encuentro.presentes().stream().map(p -> new double[] {p.getX() - encuentro.centro.x, p.getZ() - encuentro.centro.z}).toList();
        int cual = Juicio.elige(estan, random.nextDouble());
        return random.nextInt(1 << 24) * Juicio.RUMBOS.length + cual;
    }

    /** Lo que tardan en llegar aquí las cosas de esa persona, ida y vuelta: se la juzga con lo que estaba viendo. */
    static int atraso(ServerPlayer quien) {
        return Atraso.ticks(quien.connection.latency());
    }

    /** Un daño que ningún escudo para. */
    DamageSource resplandor() {
        return damageSources().source(Celestial.RESPLANDOR, this);
    }

    private void juicio(int t) {
        quieta();
        Escena.juicio(this, t);
        var centro = estado().origen();
        int cual = Juicio.cual(estado().semilla());
        for (var persona : encuentro.presentes()) {
            if (!Juicio.quema(t - atraso(persona)) || golpeados.contains(persona.getUUID()) || Juicio.protege(persona.getX() - centro.x, persona.getZ() - centro.z, cual)) continue;
            // Si justo venía de otro golpe, Minecraft lo ignora: lo recibe apenas pueda.
            if (persona.hurt(resplandor(), Juicio.DANO)) golpeados.add(persona.getUUID());
        }
    }

    private void orbitas(int t) {
        quieta();
        var centro = estado().origen();
        if (t <= Accion.ORBITAS.aviso) {
            double k = Mth.clamp(t / (double) Accion.ORBITAS.aviso, 0, 1);
            k = k * k * (3 - 2 * k);
            double x = Mth.lerp(k, sale.x, centro.x), z = Mth.lerp(k, sale.z, centro.z);
            setPos(x, t == Accion.ORBITAS.aviso ? centro.y : pisoEn(x, z), z);
        }
        Escena.orbitas(this, t);
        double fase = Astros.fase(estado().semilla());
        for (var persona : encuentro.presentes()) {
            int u = t - atraso(persona);
            var d = persona.position().subtract(centro);
            if (t < respiro.getOrDefault(persona.getUUID(), 0) || !Astros.golpea(u, d.x, d.y, d.z, fase)) continue;
            respiro.put(persona.getUUID(), t + Astros.RESPIRO);
            Juramento.deArea(() -> persona.hurt(damageSources().mobAttack(this), Astros.DANO));
            Escena.orbitasGolpea(persona);
        }
    }

    /** Queda concentrada hasta el final, aunque todos salgan antes. Lo que pasa en cada jaula lo lleva su `CerrojoLunar`. */
    private void prision(int t) {
        quieta();
        Escena.prision(this, t);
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
        if (compania != null) compania.soltar();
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
            for (var persona : encuentro.presentes()) {
                if (zona.golpea(ahora, persona.getX(), persona.getY(), persona.getZ()) && tocadas.add(new Tocada(zona.numero(), persona.getUUID()))) {
                    Juramento.deArea(() -> persona.hurt(damageSources().mobAttack(this), zona.dano()));
                }
            }
        }
        var quedan = zonas.stream().filter(zona -> !zona.termino(ahora)).toList();
        if (quedan.size() < zonas.size()) entityData.set(ZONAS, new ZonasCelestiales(quedan));
    }

    private void lluvia(int t) {
        quieta();
        while (paso < Lluvia.OLEADAS && t >= Lluvia.sale(paso)) {
            // Las de la oleada anterior que ya terminaron se van antes de que nazcan otras.
            long ahora = level().getGameTime();
            if (zonas().stream().anyMatch(zona -> zona.termino(ahora))) entityData.set(ZONAS, new ZonasCelestiales(zonas().stream().filter(zona -> !zona.termino(ahora)).toList()));
            nacen(Lluvia.oleada(zonaNueva, estado().inicio() + Lluvia.sale(paso), lugares(), encuentro.centro.x, encuentro.centro.z,
                encuentro.correa() + Tajo.HASTA - Lluvia.RADIO, new Random(estado().semilla() + 31L * paso)));
            Escena.lluviaSuelta(this, paso++);
        }
    }

    /** Dónde está cada persona, {x, y del piso, z}, primero las que llevan más tiempo sin ser el blanco. */
    private List<double[]> lugares() {
        return encuentro.porTurno(position()).stream().map(p -> new double[] {p.getX(), suelo(p), p.getZ()}).toList();
    }

    private void plumas(int t) {
        quieta();
        while (paso < Plumas.ABANICOS && t >= Plumas.sale(paso)) {
            nacen(List.of(Plumas.abanico(zonaNueva, estado().inicio() + Plumas.sale(paso), paso, getX(), getY(), getZ(), estado().rumbo())));
            Escena.plumasAvisa(this, paso++);
        }
    }

    /** Cada corte sale de donde terminó el anterior, hacia otra persona. */
    private void danza(int t) {
        getNavigation().stop();
        setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
        long ahora = level().getGameTime();
        Zona corte = null;
        for (var zona : zonas()) if (zona.accion() == Accion.DANZA && zona.forma() == Zona.Forma.PASILLO) corte = zona;
        if (corte != null) {
            double a = Math.toRadians(corte.rumbo()), va = Danza.avance(corte, ahora) * corte.largo();
            if (va > 0) {
                double x = corte.x() - Math.sin(a) * va, z = corte.z() + Math.cos(a) * va;
                if (Math.hypot(x - getX(), z - getZ()) > 0.001) setPos(x, pisoEn(x, z), z);
            }
        }
        while (paso <= Danza.CORTES && t >= Danza.sale(paso)) {
            long nace = estado().inicio() + Danza.sale(paso);
            if (paso == Danza.CORTES) nacen(List.of(Danza.giro(zonaNueva, nace, getX(), getY(), getZ())));
            else {
                var hacia = paso == 0 && sirve(presa) ? presa : encuentro.turno(position());
                if (hacia == null) hacia = presa;
                double rumbo = hacia == null ? getYRot() : Tajo.rumbo(hacia.getX() - getX(), hacia.getZ() - getZ());
                double largo = cabe(rumbo, Danza.largo(hacia == null ? 6 : Math.hypot(hacia.getX() - getX(), hacia.getZ() - getZ())));
                if (hacia != null) encuentro.tocado(hacia);
                setYRot((float) rumbo);
                nacen(List.of(Danza.corte(zonaNueva, nace, getX(), getY(), getZ(), rumbo, largo)));
            }
            Escena.danzaAvisa(this, paso++);
        }
        yBodyRot = yHeadRot = getYRot();
    }

    /** Hasta dónde puede cruzar sin chocar con un pilar ni salirse de la zona de pelea. */
    private double cabe(double rumbo, double quiere) {
        double a = Math.toRadians(rumbo), borde = encuentro.correa() + Tajo.HASTA / 2;
        var hacia = new Vec3(-Math.sin(a), 0, Math.cos(a));
        var lado = new Vec3(hacia.z, 0, -hacia.x).scale(0.6);
        for (int k = -1; k <= 1; k++) {
            var de = position().add(0, 1.3, 0).add(lado.scale(k));
            var toca = level().clip(new ClipContext(de, de.add(hacia.scale(quiere + 1)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (toca.getType() != HitResult.Type.MISS) quiere = Math.min(quiere, toca.getLocation().distanceTo(de) - 1);
        }
        while (quiere > 1 && position().add(hacia.scale(quiere)).subtract(encuentro.centro).multiply(1, 0, 1).length() > borde) quiere -= 0.5;
        return Math.max(1, quiere);
    }

    private double pisoEn(double x, double z) {
        var toca = level().clip(new ClipContext(new Vec3(x, getY() + 1.2, z), new Vec3(x, getY() - 3, z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return toca.getType() == HitResult.Type.MISS || toca.isInside() ? getY() : toca.getLocation().y;
    }

    private boolean faltanSerafines() {
        return fase() == 1 && compania != null && !compania.serafinesLlegaron();
    }

    /** Si la detuvo el límite de la fase II: nada la hiere hasta que lleguen los serafines. Servidor y cliente lo saben igual. */
    public boolean amparada() {
        return fase() == 1 && accion() == Accion.SERAFINES && tiempo(0) < Accion.SERAFINES.aviso && getHealth() <= VIDA_INTERNA * Serafines.LLAMA + 0.5F;
    }

    /** En la fase IV, hasta que resistan la supernova. */
    public boolean intocable() {
        return fase() == 3 && (accion() == Accion.ARISE || accion() == Accion.SELLOS || accion() == Accion.SUPERNOVA);
    }

    private static final byte AMPARO = 70;
    private int ultimoAmparo;
    /** En qué tick del mundo paró el último golpe. Solo lo usa el dibujo. */
    private long paro = Long.MIN_VALUE / 2;

    public long paro() {
        return paro;
    }

    @Override
    public void handleEntityEvent(byte cual) {
        if (cual == AMPARO) paro = level().getGameTime();
        else super.handleEntityEvent(cual);
    }

    /** Un golpe que no hizo daño tiene que verse y oírse distinto: si no, parece un error. */
    private void ampara(DamageSource origen) {
        if (origen.getEntity() instanceof ServerPlayer jugador) encuentro.participa(jugador);
        if (tickCount - ultimoAmparo < 5) return;
        ultimoAmparo = tickCount;
        level().broadcastEntityEvent(this, AMPARO);
        Escena.amparoPara(this);
    }

    private void gravedad(int t) {
        quieta();
        // Lo que arrastra lo hace el juego de cada persona: aquí solo se oye.
        if (t == Gravedad.EMPIEZA) Escena.gravedadTira(this);
    }

    /** El piso bajo esa persona: si va saltando o volando, la zona no queda en el aire. */
    private double suelo(ServerPlayer quien) {
        if (quien.onGround()) return quien.getY();
        var toca = level().clip(new ClipContext(quien.position().add(0, 0.1, 0), quien.position().subtract(0, 16, 0),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, quien));
        return toca.getType() == HitResult.Type.MISS ? getY() : toca.getLocation().y;
    }

    private void tajo(int t) {
        quieta();
        if (t == Accion.TAJO_CRECIENTE.aviso) playSound(Sonidos.AELYRA_TAJO.get(), 4, 1F);
        var estado = estado();
        for (var persona : encuentro.presentes()) {
            var d = persona.position().subtract(estado.origen());
            if (golpeados.contains(persona.getUUID()) || !Tajo.golpea(t, d.x, d.y, d.z, estado.rumbo())) continue;
            golpeados.add(persona.getUUID());
            persona.hurt(damageSources().mobAttack(this), debil ? DANO_TAJO * UltimaOrden.DEBIL : DANO_TAJO);
        }
    }

    // ------------------------------------------------------------- lo que recibe

    private float piso() {
        // Mientras no llamó a los serafines no baja de la mitad de la fase II: un grupo fuerte no se los puede saltar.
        return VIDA_INTERNA * (faltanSerafines() ? Serafines.LLAMA : PISOS[fase()]);
    }

    /** Ningún golpe se salta una fase. */
    @Override
    public void setHealth(float cuanta) {
        super.setHealth(encuentro == null || sinPiso ? cuanta : Math.max(cuanta, piso()));
    }

    /** Cuánto de su vida interna es un punto de daño: su vida cambia con la cantidad de personas. */
    float escala() {
        return VIDA_INTERNA / vida * (compania != null && compania.haySerafines() ? Serafines.ESCUDO : 1);
    }

    @Override
    public boolean hurt(DamageSource origen, float cuanto) {
        if (level().isClientSide) return false;
        if (origen.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            sinPiso = true;
            return super.hurt(origen, cuanto);
        }
        if (accion() == Accion.CAMBIO_FASE || accion() == Accion.APARICION || origen.is(DamageTypes.IN_WALL) || Compania.propio(origen.getEntity())) return false;
        if (encuentro != null && (amparada() || intocable())) {
            ampara(origen);
            return false;
        }
        boolean dolio = super.hurt(origen, cuanto * escala());
        if (dolio && encuentro != null && origen.getEntity() instanceof ServerPlayer jugador) encuentro.participa(jugador);
        return dolio;
    }

    @Override
    public void die(DamageSource origen) {
        super.die(origen);
        if (!(level() instanceof ServerLevel mundo) || !dead) return;
        borrarZonas();
        if (encuentro != null) Escena.interrumpe(this, accion());
        if (compania != null) compania.despedir();
        empezar(Accion.CAIDA, fase());
        if (ultima != null) ultima.cae();
        mundo.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 2.2, getZ(), 42, 0.6, 1.4, 0.6, 0.08);
        playSound(Sonidos.AELYRA_CAIDA.get(), 4, 1F);
    }

    /** Con seis alas abiertas mide once bloques: si solo contara su caja, desaparecería con las alas todavía en pantalla. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(getX() - 6.25, getY() - 0.5, getZ() - 6.25, getX() + 6.25, getY() + 8.25, getZ() + 6.25);
    }

    /** Cae más lento que una criatura cualquiera. */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (ultima != null) ultima.cayendo(deathTime);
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
