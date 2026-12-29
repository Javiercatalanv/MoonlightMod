package moonlight.cielo.celestial;

import java.util.ArrayList;
import java.util.List;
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

/** Quienes acompañan a Aelyra en una pelea: los serafines y los reflejos. Nunca están los dos a la vez, y se van con ella. */
final class Compania {
    final Encuentro encuentro;
    final Aelyra jefa;
    private final List<SerafinLunar> serafines = new ArrayList<>();
    private final List<ReflejoLunar> reflejos = new ArrayList<>();
    /** Los que se están deshaciendo: ya no protegen ni disparan. */
    private final List<SerafinLunar> vuelven = new ArrayList<>();
    private boolean llegaron, vencidos;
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
    }

    /** Uno menos. Al caer el último, ella queda sin defensa. */
    void cayo(SerafinLunar cual) {
        if (serafines.remove(cual) && serafines.isEmpty()) vencidos = true;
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

    void avanzar() {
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
        vencidos = false;
    }

    /** Se acabó la pelea: no queda nadie. */
    void limpiar() {
        serafines.forEach(Entity::discard);
        vuelven.forEach(Entity::discard);
        reflejos.forEach(Entity::discard);
        serafines.clear();
        vuelven.clear();
        reflejos.clear();
    }
}
