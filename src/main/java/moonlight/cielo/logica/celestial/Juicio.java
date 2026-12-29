package moonlight.cielo.logica.celestial;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Judgment of Heaven: una estrella se asoma baja en el horizonte y su luz barre el santuario. Protege solo la sombra de los pilares y
 * los obeliscos, que se dibuja en el piso desde el primer tick y no se mueve.
 *
 * Los lugares van contados desde el centro de la arena, y los rumbos como en `Tajo`.
 */
public final class Juicio {
    public static final float DANO = 22;
    /** El último aviso: queda un segundo. */
    public static final int ULTIMO = 90;
    /** Hacia dónde viaja la luz. Nunca viene del norte, donde está la Luna: ahí el medio de la arena quedaría sin sombra. */
    public static final int[] RUMBOS = {90, 120, 240, 270};
    /** Lo que mide la sombra de un pilar de 28 bloques con la estrella a 27 grados, y la de un obelisco de 15. */
    private static final double LARGO = 55, LARGO_OBELISCO = 29;
    /** Media anchura de cada sombra. El pilar mide 5 de lado a lado y su base 7. */
    private static final double MEDIO = 3, MEDIO_OBELISCO = 1.75;
    /** Lo que se puede pedir que camine alguien: hasta aquí cualquier rumbo sirve, y sale al azar. */
    public static final double CERCA = 13;

    private static final Zona[][] SOMBRAS = new Zona[RUMBOS.length][];

    private Juicio() {}

    /** Cuál de los rumbos toca con esa semilla. */
    public static int cual(int semilla) {
        return Math.floorMod(semilla, RUMBOS.length);
    }

    /** Las doce sombras, con el centro en cero. Son zonas para que el dibujo y la regla usen la misma cuenta. */
    public static synchronized List<Zona> sombras(int cual) {
        if (SOMBRAS[cual] == null) {
            var todas = new Zona[PlanoSantuario.PILARES + PlanoSantuario.OBELISCOS];
            for (int n = 0; n < todas.length; n++) {
                boolean pilar = n < PlanoSantuario.PILARES;
                int[] p = pilar ? PlanoSantuario.pilar(n) : PlanoSantuario.obelisco(n - PlanoSantuario.PILARES);
                double a = Math.toRadians(RUMBOS[cual]), ux = -Math.sin(a), uz = Math.cos(a), b = p[0] * ux + p[1] * uz;
                // Fuera de la plataforma no hay a quién proteger.
                double borde = -b + Math.sqrt(Math.max(0, b * b - p[0] * p[0] - p[1] * p[1] + PlanoSantuario.RADIO * PlanoSantuario.RADIO));
                todas[n] = Zona.pasillo(n, Accion.JUICIO, p[0], 0, p[1], RUMBOS[cual], pilar ? MEDIO : MEDIO_OBELISCO, Math.min(borde, pilar ? LARGO : LARGO_OBELISCO), 0, Accion.JUICIO.aviso, Accion.JUICIO.ejecuta);
            }
            SOMBRAS[cual] = todas;
        }
        return List.of(SOMBRAS[cual]);
    }

    /** Si ahí se está a salvo, a cualquier altura. El borde cuenta. */
    public static boolean protege(double dx, double dz, int cual) {
        for (var sombra : sombras(cual)) if (sombra.dentro(dx, dz)) return true;
        return false;
    }

    /** Si en ese tick quema a quien no esté a la sombra. */
    public static boolean quema(int t) {
        return t >= Accion.JUICIO.aviso && t < Accion.JUICIO.aviso + Accion.JUICIO.ejecuta;
    }

    // ------------------------------------------------------------- de dónde viene

    private static final int N = 2 * PlanoSantuario.RADIO + 1;
    private static final double[][] CAMINOS = new double[RUMBOS.length][];

    /** Si se puede estar de pie ahí. Un escalón no estorba. */
    private static boolean libre(int x, int z) {
        if (Math.hypot(x, z) > PlanoSantuario.RADIO - 1) return false;
        for (int y = 1; y <= 2; y++) switch (PlanoSantuario.que(x, y, z)) {
            case AIRE, LUZ, FLOR, FOLLAJE -> {}
            default -> {return false;}
        }
        return true;
    }

    /** Cuántos bloques hay que caminar hasta la sombra más cercana, rodeando lo que estorba. */
    public static synchronized double camino(double dx, double dz, int cual) {
        if (CAMINOS[cual] == null) {
            var d = new double[N * N];
            Arrays.fill(d, Double.MAX_VALUE);
            var cola = new java.util.PriorityQueue<double[]>((a, b) -> Double.compare(a[0], b[0]));
            for (int k = 0; k < N * N; k++) {
                int x = k % N - PlanoSantuario.RADIO, z = k / N - PlanoSantuario.RADIO;
                if (libre(x, z) && protege(x, z, cual)) cola.add(new double[] {d[k] = 0, k});
            }
            while (!cola.isEmpty()) {
                var u = cola.poll();
                int k = (int) u[1], x = k % N, z = k / N;
                if (u[0] > d[k]) continue;
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                    int p = x + a, q = z + b;
                    if (a == 0 && b == 0 || p < 0 || q < 0 || p >= N || q >= N) continue;
                    // En diagonal no se atraviesa una esquina.
                    if (!libre(p - PlanoSantuario.RADIO, q - PlanoSantuario.RADIO) || !libre(p - PlanoSantuario.RADIO, z - PlanoSantuario.RADIO) || !libre(x - PlanoSantuario.RADIO, q - PlanoSantuario.RADIO)) continue;
                    double w = u[0] + Math.hypot(a, b);
                    if (w < d[q * N + p] - 1e-9) cola.add(new double[] {d[q * N + p] = w, q * N + p});
                }
            }
            CAMINOS[cual] = d;
        }
        if (protege(dx, dz, cual)) return 0;
        int x = Math.clamp(Math.round(dx), -PlanoSantuario.RADIO, PlanoSantuario.RADIO) + PlanoSantuario.RADIO, z = Math.clamp(Math.round(dz), -PlanoSantuario.RADIO, PlanoSantuario.RADIO) + PlanoSantuario.RADIO;
        double mejor = CAMINOS[cual][z * N + x];
        // Quien está pegado a un muro o en la orilla: desde el lugar libre más próximo.
        for (int r = 1; mejor == Double.MAX_VALUE && r <= 6; r++) for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) {
            int p = x + a, q = z + b;
            if (p >= 0 && q >= 0 && p < N && q < N && CAMINOS[cual][q * N + p] < Double.MAX_VALUE) mejor = Math.min(mejor, CAMINOS[cual][q * N + p] + Math.hypot(a, b));
        }
        return mejor;
    }

    /**
     * De dónde conviene que venga la luz. Al azar entre los rumbos que dejan a todos cerca de una sombra; si ninguno, el que deja menos
     * lejos a quien está peor. Así nadie queda en el rincón que no alcanza.
     */
    public static int elige(List<double[]> personas, double azar) {
        var sirven = new ArrayList<Integer>();
        int mejor = 0;
        double menos = Double.MAX_VALUE;
        for (int cual = 0; cual < RUMBOS.length; cual++) {
            double peor = 0;
            for (var p : personas) peor = Math.max(peor, camino(p[0], p[1], cual));
            if (peor <= CERCA) sirven.add(cual);
            if (peor < menos) {
                menos = peor;
                mejor = cual;
            }
        }
        return sirven.isEmpty() ? mejor : sirven.get(Math.min(sirven.size() - 1, (int) (azar * sirven.size())));
    }
}
