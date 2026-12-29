package moonlight.cielo.logica.celestial;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Cuándo le toca a cada ataque de la fase III: uno o dos básicos entre dos especiales, los tres antes de repetir uno, y el mismo no vuelve
 * hasta 25 segundos después de que terminó. No sabe de distancias ni de lugares: eso lo dice quien pregunta.
 */
public final class Reparto {
    public static final List<Accion> ESPECIALES = List.of(Accion.JUICIO, Accion.PRISION, Accion.ORBITAS);
    public static final int VUELVE = 500;

    private final List<Accion> bolsa = new ArrayList<>(ESPECIALES);
    private final Map<Accion, Long> libre = new EnumMap<>(Accion.class);
    /** Cuántos básicos faltan antes del siguiente especial. El primero de la fase nunca es especial. */
    private int faltan = 1;

    /** El que toca ahora, o nada si toca un básico. No lo da por lanzado. */
    public Accion toca(long ahora, List<Accion> posibles, double azar) {
        if (faltan > 0) return null;
        var salen = listos(ahora, posibles);
        // Lo que queda en la bolsa no se puede lanzar en este lugar: no por eso se deja de usar lo demás.
        if (salen.isEmpty() && bolsa.stream().noneMatch(posibles::contains)) {
            bolsa.clear();
            bolsa.addAll(ESPECIALES);
            salen = listos(ahora, posibles);
        }
        return salen.isEmpty() ? null : salen.get(Math.min(salen.size() - 1, (int) (azar * salen.size())));
    }

    private List<Accion> listos(long ahora, List<Accion> posibles) {
        return bolsa.stream().filter(una -> posibles.contains(una) && ahora >= libre.getOrDefault(una, Long.MIN_VALUE)).toList();
    }

    /** Empezó ese ataque. `azar` de 0 a 1 decide cuántos básicos vienen después de un especial. */
    public void lanza(Accion cual, long ahora, double azar) {
        if (!ESPECIALES.contains(cual)) {
            faltan--;
            return;
        }
        faltan = azar < 0.5 ? 1 : 2;
        libre.put(cual, ahora + cual.dura() + VUELVE);
        bolsa.remove(cual);
        if (bolsa.isEmpty()) bolsa.addAll(ESPECIALES);
    }

    /** Si ya corresponde un especial. */
    public boolean espera() {
        return faltan <= 0;
    }
}
