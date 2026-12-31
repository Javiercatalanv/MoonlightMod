package moonlight.cielo.logica.celestial;

import moonlight.cielo.logica.celestial.PlanoSantuario.Que;

/**
 * Qué lugares del santuario se pueden llevar quienes acaban de vencer. Está cerrado por defecto: solo se abre lo que no deja a nadie caer, quedar
 * encerrado ni sin salida. Las coordenadas son las del plano. Aquí se mira el lugar; el material lo mira `celestial.Recoleccion`.
 */
public final class Cosecha {
    /** Tres minutos de reloj de servidor, desde que termina la escena. */
    public static final int DURA = 3600;
    /** Cada cuánto se anota lo que queda, antes de darlo. Es lo más que se puede perder en un corte de golpe. */
    public static final int TRAMO = 20;
    /** Hasta dónde se levanta el piso: más afuera es el borde de la isla. */
    private static final double PISO = 46.5;
    /** Dónde se puede llegar a la roca de abajo, bajando de a un escalón. En cada una se baja hacia afuera. */
    public static final int[][] VENTANAS = {{-48, 8}, {48, 2}, {48, 5}, {48, 8}};
    /** El orden en que se abre una ventana: cuántos pasos hacia el centro, y a qué altura. */
    private static final int[][] ORDEN = {{2, -1}, {1, -1}, {1, -2}, {0, -1}, {0, -2}, {0, -3}};
    private static final int ESCALON = 3;

    @FunctionalInterface
    public interface Sigue {
        /** Si ese bloque sigue como lo pide el plano. */
        boolean en(int x, int y, int z);
    }

    private Cosecha() {}

    /** Lo que no se toca a ninguna altura: el trono con sus pétalos y gradas, el altar, los obeliscos, la llegada y el camino entre ellos. */
    public static boolean vetado(int x, int z) {
        int ax = Math.abs(x);
        if (z <= -28 && ax <= 10 || z <= -42 && ax <= 16) return true;
        for (int n = 0; n < PlanoSantuario.OBELISCOS; n++) {
            var o = PlanoSantuario.obelisco(n);
            if (Math.abs(x - o[0]) <= 4 && Math.abs(z - o[1]) <= 4) return true;
        }
        return ax <= 3 && z >= -29 || ax <= 8 && z >= 34;
    }

    /** Si ese lugar se puede sacar ahora. */
    public static boolean permite(int x, int y, int z, Sigue sigue) {
        var que = PlanoSantuario.que(x, y, z);
        if (que == Que.AIRE || Math.hypot(x, z) > PlanoSantuario.RADIO + 0.5 || vetado(x, z)) return false;
        for (var v : VENTANAS) {
            int d = -Integer.signum(v[0]);
            // El escalón por donde se sale.
            if (z == v[1] && x == v[0] + ESCALON * d && y == -1) return false;
            for (int n = 0; n < ORDEN.length; n++) if (z == v[1] && x == v[0] + ORDEN[n][0] * d && y == ORDEN[n][1]) return abierta(v, d, n, sigue);
        }
        if (y >= 0) return que != Que.LOSA;
        // El piso sí, y lo que lo sostiene nunca: se queda parado un escalón más abajo.
        return y == -1 && Math.hypot(x, z) <= PISO && sigue.en(x, -2, z);
    }

    private static boolean abierta(int[] v, int d, int hasta, Sigue sigue) {
        for (int n = 0; n < hasta; n++) if (sigue.en(v[0] + ORDEN[n][0] * d, ORDEN[n][1], v[1])) return false;
        // Fondo, paredes y salida.
        if (!sigue.en(v[0] + ESCALON * d, -1, v[1]) || !sigue.en(v[0], -4, v[1])) return false;
        for (int lado = -1; lado <= 1; lado += 2) for (int y = -3; y <= -2; y++) if (!sigue.en(v[0], y, v[1] + lado)) return false;
        return true;
    }
}
