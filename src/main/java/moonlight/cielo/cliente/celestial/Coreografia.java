package moonlight.cielo.cliente.celestial;

import java.util.Map;
import moonlight.cielo.logica.celestial.Accion;

/**
 * Los tres clips de la fase III llegaron en el Arte 07 con tiempos provisionales. Mientras no lleguen con los definitivos se estiran por
 * tramos, para que la preparación, la ejecución y la recuperación caigan donde dice `Accion`. Un clip que ya dura lo que corresponde se usa
 * tal cual, sin tocar nada aquí.
 */
final class Coreografia {
    /** Dónde empieza cada tramo del clip que llegó, y dónde termina. */
    private static final Map<Accion, float[]> TRAMOS = Map.of(Accion.JUICIO, new float[] {0, 60, 100, 130}, Accion.PRISION, new float[] {0, 36, 68, 92}, Accion.ORBITAS, new float[] {0, 48, 128, 160});

    private Coreografia() {}

    /** Si ese clip sirve para esa acción. */
    static boolean sirve(Accion accion, int ticks) {
        return ticks == accion.dura() || TRAMOS.containsKey(accion) && ticks == TRAMOS.get(accion)[3];
    }

    /** Qué tick del clip corresponde a ese tick de la acción. */
    static float tick(Accion accion, int ticks, float t) {
        if (ticks == accion.dura() || !TRAMOS.containsKey(accion)) return t;
        float[] de = TRAMOS.get(accion), a = {0, accion.aviso, accion.aviso + accion.ejecuta, accion.dura()};
        for (int n = 0; n < 3; n++) if (t < a[n + 1]) return de[n] + (de[n + 1] - de[n]) * (t - a[n]) / (a[n + 1] - a[n]);
        return ticks;
    }
}
