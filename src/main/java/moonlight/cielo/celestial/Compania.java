package moonlight.cielo.celestial;

import java.util.ArrayList;
import java.util.List;
import moonlight.cielo.logica.celestial.Prision;
import moonlight.cielo.logica.celestial.Reflejo;
import moonlight.cielo.logica.celestial.Serafines;
import moonlight.cielo.logica.celestial.Tajo;
import moonlight.cielo.logica.celestial.Zona;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Lo que Aelyra trae a una pelea: serafines, reflejos y las jaulas de la fase III. Nunca hay dos clases a la vez, y se van con ella. */
final class Compania {
    final Encuentro encuentro;
    final Aelyra jefa;
    private final List<SerafinLunar> serafines = new ArrayList<>();
    private final List<ReflejoLunar> reflejos = new ArrayList<>();
    /** Los que se están deshaciendo: ya no protegen ni disparan. */
    private final List<SerafinLunar> vuelven = new ArrayList<>();
    private final List<CerrojoLunar> jaulas = new ArrayList<>();
    private boolean llegaron, vencidos;
    /** Cuántos serafines aparecieron de verdad en esta fase. */
    private int trajo;
    /** Desde qué tick puede volver a llamar a los reflejos. */
    private long libre;

    Compania(Encuentro encuentro, Aelyra jefa) {
        this.encuentro = encuentro;
        this.jefa = jefa;
    }

    /** Ellos no se hieren entre sí. */
    static boolean propio(Entity quien) {
        return quien instanceof Aelyra || quien instanceof SerafinLunar || quien instanceof ReflejoLunar;
    }

    boolean serafinesLlegaron() {
        return llegaron;
    }

    int vivos() {
        return serafines.size();
    }

    int trajo() {
        return trajo;
    }

    boolean haySerafines() {
        return !serafines.isEmpty();
    }

    /** Todo lo que está anunciado en el piso: lo de ella y los rayos. */
    List<Zona> peligros() {
        var todos = new ArrayList<>(jefa.zonas());
        for (var uno : serafines) if (uno.rayo() != null) todos.add(uno.rayo());
        return todos;
    }

    boolean hayReflejos() {
        return !reflejos.isEmpty();
    }

    boolean puedeReflejar() {
        return serafines.isEmpty() && reflejos.isEmpty() && jefa.level().getGameTime() >= libre;
    }

    /** Se anuncia: los reflejos que queden se van antes de que lleguen. */
    void anunciarSerafines() {
        // Con el comando de prueba se los puede llamar más de una vez.
        llegaron = false;
        trajo = 0;
        List.copyOf(reflejos).forEach(ReflejoLunar::deshacer);
    }

    void serafines() {
        llegaron = true;
        reflejos.forEach(Entity::discard);
        reflejos.clear();
        serafines.forEach(Entity::discard);
        serafines.clear();
        int cuantos = Serafines.cuantos(encuentro.presentes().size());
        for (int n = 0; n < cuantos; n++) {
            var nuevo = Celestial.SERAFIN.get().create(jefa.level());
            if (nuevo == null) continue;
            nuevo.preparar(this, n, cuantos);
            if (jefa.level().addFreshEntity(nuevo)) serafines.add(nuevo);
        }
        trajo = serafines.size();
    }

    /** Uno menos. Al caer el último, ella queda sin defensa. */
    void cayo(SerafinLunar cual) {
        if (serafines.remove(cual) && serafines.isEmpty()) {
            vencidos = true;
            if (!cual.vuelve() && jefa.fase() == 1) encuentro.reconocer(Logros.SERAFIN);
        }
    }

    /** Una sola vez: si acaba de caer el último. */
    boolean acabanDeVencerlos() {
        boolean si = vencidos;
        vencidos = false;
        return si;
    }

    /** Los charcos salen al empezar el aviso, uno cerca de cada persona a la que le toca. */
    void reflejos(List<ServerPlayer> personas) {
        var mundo = (ServerLevel) jefa.level();
        for (var persona : personas) {
            if (reflejos.size() >= Reflejo.MAXIMO) break;
            var donde = lugar(mundo, persona);
            // Sin un lugar libre, esa persona se queda sin copia.
            if (donde == null) continue;
            var nuevo = Celestial.REFLEJO.get().create(mundo);
            if (nuevo == null) continue;
            nuevo.moveTo(donde.x, donde.y, donde.z, 0, 0);
            nuevo.preparar(this, persona);
            if (mundo.addFreshEntity(nuevo)) reflejos.add(nuevo);
        }
        if (reflejos.isEmpty()) libre = mundo.getGameTime() + Reflejo.DESCANSO;
        else Escena.reflejoAvisa(jefa);
    }

    /** A cuatro bloques de la persona, con piso parejo y espacio, y sin encimarse con otro charco. Prefiere del lado de Aelyra. */
    private Vec3 lugar(ServerLevel mundo, ServerPlayer quien) {
        double hacia = Tajo.rumbo(jefa.getX() - quien.getX(), jefa.getZ() - quien.getZ());
        double borde = encuentro.correa() + Tajo.HASTA - 2;
        for (int n = 0; n < 12; n++) {
            double a = Math.toRadians(hacia + (n % 2 == 0 ? 1 : -1) * 30 * ((n + 1) / 2));
            var donde = quien.position().add(-Math.sin(a) * Reflejo.LEJOS, 0, Math.cos(a) * Reflejo.LEJOS);
            if (Math.hypot(donde.x - encuentro.centro.x, donde.z - encuentro.centro.z) > borde) continue;
            if (reflejos.stream().anyMatch(otro -> otro.position().distanceTo(donde) < 2.5)) continue;
            for (int baja = 0; baja <= 3; baja++) {
                var piso = BlockPos.containing(donde).below(baja);
                var forma = mundo.getBlockState(piso.below()).getCollisionShape(mundo, piso.below());
                if (forma.isEmpty()) continue;
                var aqui = new Vec3(donde.x, piso.getY() - 1 + forma.max(Direction.Axis.Y), donde.z);
                if (mundo.noCollision(Celestial.REFLEJO.get().getDimensions().makeBoundingBox(aqui).deflate(0.01))) return aqui;
                break;
            }
        }
        return null;
    }

    // ------------------------------------------------------------- las jaulas

    private record Lugar(ServerPlayer quien, Vec3 centro) {}

    /** Dónde irían ahora, por turno y sin que falte quien ayude. Dos personas muy juntas comparten una. */
    private List<Lugar> lugares() {
        var salen = new ArrayList<Lugar>();
        var personas = encuentro.porTurno(jefa.position());
        for (var persona : personas) {
            if (salen.size() >= Prision.cuantas(personas.size())) break;
            if (Math.hypot(persona.getX() - jefa.getX(), persona.getZ() - jefa.getZ()) > Prision.ALCANZA) continue;
            if (salen.stream().anyMatch(otra -> otra.centro.subtract(persona.position()).horizontalDistance() < Prision.COMPARTEN)) continue;
            var centro = centro(persona, salen);
            if (centro != null) salen.add(new Lugar(persona, centro));
        }
        return salen;
    }

    /** En sus pies, o corrida lo justo para que no toque un pilar ni otra jaula. Quien está ahí siempre queda dentro del círculo. */
    private Vec3 centro(ServerPlayer quien, List<Lugar> otras) {
        double borde = encuentro.correa() + Tajo.HASTA - 1 - Prision.CERROJO;
        for (double corre : new double[] {0, 0.8, 1.6, 2.4}) for (int g = 0; g < (corre == 0 ? 1 : 12); g++) {
            double a = g * Math.PI / 6;
            var piso = piso(quien.position().add(Math.sin(a) * corre, 0, Math.cos(a) * corre));
            if (piso == null || Math.hypot(piso.x - encuentro.centro.x, piso.z - encuentro.centro.z) > borde) continue;
            if (otras.stream().anyMatch(otra -> otra.centro.subtract(piso).horizontalDistance() < Prision.SEPARA)) continue;
            if (cabe(piso)) return piso;
        }
        return null;
    }

    /** El piso bajo ese punto, hasta dieciséis bloques más abajo. */
    private Vec3 piso(Vec3 desde) {
        var toca = jefa.level().clip(new net.minecraft.world.level.ClipContext(desde.add(0, 0.6, 0), desde.subtract(0, 16, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, jefa));
        return toca.getType() == net.minecraft.world.phys.HitResult.Type.MISS || toca.isInside() ? null : toca.getLocation();
    }

    /** Si la vuelta entera tiene piso parejo y nada en el camino. */
    private boolean cabe(Vec3 centro) {
        var mundo = jefa.level();
        for (int g = 0; g < 16; g++) {
            double a = g * Math.PI / 8, x = centro.x + Math.sin(a) * Prision.CERROJO, z = centro.z + Math.cos(a) * Prision.CERROJO;
            if (!mundo.noCollision(new net.minecraft.world.phys.AABB(x - 0.45, centro.y + 0.05, z - 0.45, x + 0.45, centro.y + 2, z + 0.45))) return false;
            if (mundo.noCollision(new net.minecraft.world.phys.AABB(x - 0.2, centro.y - 0.6, z - 0.2, x + 0.2, centro.y - 0.05, z + 0.2))) return false;
        }
        double r = Prision.ADENTRO * 0.7;
        return mundo.noCollision(new net.minecraft.world.phys.AABB(centro.x - r, centro.y + 0.05, centro.z - r, centro.x + r, centro.y + 2, centro.z + r));
    }

    boolean puedeEncerrar() {
        return !lugares().isEmpty();
    }

    void encerrar(net.minecraft.util.RandomSource azar) {
        soltar();
        for (var lugar : lugares()) {
            var nueva = Celestial.CERROJO.get().create(jefa.level());
            if (nueva == null) continue;
            nueva.preparar(this, lugar.centro, azar.nextFloat() * 360, azar.nextBoolean() ? 1 : -1);
            if (!jefa.level().addFreshEntity(nueva)) continue;
            jaulas.add(nueva);
            encuentro.tocado(lugar.quien);
        }
    }

    List<CerrojoLunar> jaulas() {
        return List.copyOf(jaulas);
    }

    /** Se interrumpió: las jaulas desaparecen sin hacer daño. */
    void soltar() {
        jaulas.forEach(Entity::discard);
        jaulas.clear();
    }

    void avanzar() {
        jaulas.removeIf(Entity::isRemoved);
        boolean habia = !reflejos.isEmpty();
        reflejos.removeIf(Entity::isRemoved);
        // Uno que se perdió sin que nadie lo venciera no cuenta como victoria.
        serafines.removeIf(Entity::isRemoved);
        if (!vuelven.isEmpty()) {
            vuelven.removeIf(Entity::isRemoved);
            if (vuelven.isEmpty()) Escena.energiaLlega(jefa);
        }
        if (habia && reflejos.isEmpty()) libre = jefa.level().getGameTime() + Reflejo.DESCANSO;
    }

    /** Para probar: como si la fase recién empezara. */
    void reiniciar() {
        llegaron = vencidos = false;
        trajo = 0;
        libre = 0;
    }

    /** Al cambiar de fase: los reflejos se deshacen, y los serafines se desintegran y le devuelven su luz. Ella no queda vulnerable. */
    void despedir() {
        List.copyOf(reflejos).forEach(ReflejoLunar::deshacer);
        if (!serafines.isEmpty()) Escena.serafinesVuelven(jefa);
        // Un rayo que ya no va a salir no tiene por qué seguir cargándose.
        if (!serafines.isEmpty() && jefa.level() instanceof ServerLevel mundo) Escena.calla(mundo, moonlight.cielo.Sonidos.SERAFIN_CARGA.getId(), net.minecraft.sounds.SoundSource.HOSTILE);
        serafines.forEach(SerafinLunar::volver);
        vuelven.addAll(serafines);
        serafines.clear();
        trajo = 0;
        vencidos = false;
    }

    /** Se acabó la pelea: no queda nadie. */
    void limpiar() {
        soltar();
        serafines.forEach(Entity::discard);
        vuelven.forEach(Entity::discard);
        reflejos.forEach(Entity::discard);
        serafines.clear();
        vuelven.clear();
        reflejos.clear();
    }
}
