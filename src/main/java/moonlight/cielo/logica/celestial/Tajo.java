package moonlight.cielo.logica.celestial;

/**
 * El tajo creciente: tres arcos con dos huecos, y un filo que los recorre de adentro hacia afuera.
 * Con esto el servidor decide a quién le pega y el cliente dibuja el aviso. Los números se aprobaron con
 * docs/aelyra/tajo_creciente.svg.
 *
 * Los rumbos van como en Minecraft: 0 es el sur (+Z) y crecen hacia el oeste (-X).
 */
public final class Tajo {
    /** El medio de cada arco, en grados desde el rumbo. */
    public static final double[] ARCOS = {-48, 0, 48};
    /** Cuánto abarca cada arco hacia cada lado. */
    public static final double MEDIO = 16;
    public static final double DESDE = 1.5, HASTA = 16;
    /** Cuánto más arriba o más abajo del origen todavía golpea. */
    public static final double ALTO = 3;
    /** El filo salta casi dos bloques por tick: sin esto, quien corre hacia ella lo atravesaría. */
    private static final double HOLGURA = 0.4;

    private Tajo() {}

    public static double rumbo(double dx, double dz) {
        return Math.toDegrees(Math.atan2(-dx, dz));
    }

    /** La diferencia más corta entre dos rumbos, de -180 a 180. */
    public static double diferencia(double uno, double otro) {
        double d = (uno - otro) % 360;
        return d > 180 ? d - 360 : d < -180 ? d + 360 : d;
    }

    /** Si ese lugar, contado desde el origen, está en un arco. */
    public static boolean dentro(double dx, double dz, double rumbo) {
        double lejos = Math.hypot(dx, dz);
        if (lejos < DESDE || lejos > HASTA) return false;
        double grados = diferencia(rumbo(dx, dz), rumbo);
        for (double arco : ARCOS) if (Math.abs(grados - arco) <= MEDIO) return true;
        return false;
    }

    /** Hasta dónde llegó el filo a los `t` ticks de empezar la acción. */
    public static double filo(double t) {
        double va = (t - Accion.TAJO_CRECIENTE.aviso) / Accion.TAJO_CRECIENTE.ejecuta;
        return DESDE + (HASTA - DESDE) * Math.clamp(va, 0, 1);
    }

    /** Si el filo pasa por ahí en ese tick. */
    public static boolean golpea(int t, double dx, double dy, double dz, double rumbo) {
        if (t <= Accion.TAJO_CRECIENTE.aviso || t > Accion.TAJO_CRECIENTE.aviso + Accion.TAJO_CRECIENTE.ejecuta) return false;
        double lejos = Math.hypot(dx, dz);
        return Math.abs(dy) <= ALTO && dentro(dx, dz, rumbo) && lejos >= filo(t - 1) - HOLGURA && lejos <= filo(t);
    }
}
