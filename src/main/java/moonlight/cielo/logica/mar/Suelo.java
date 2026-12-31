package moonlight.cielo.logica.mar;

/**
 * El relieve natural de un cuadrado del Mar de la Luna, antes de que se construya nada encima. Se calcula igual que el generador: la densidad
 * se toma cada 8 bloques de lado y cada 4 de alto, y lo del medio se interpola.
 */
public final class Suelo {
    /** Cada cuánto toma el ruido el generador de esta dimensión. */
    private static final int ANCHO_CELDA = 8, ALTO_CELDA = 4, HASTA = 160;
    /** Lo que tiene que haber de macizo bajo la base. */
    private static final int MACIZO = 3;

    @FunctionalInterface
    public interface Densidad {
        double en(int x, int y, int z);
    }

    public final int lado;
    /** El primer aire sobre el terreno, o -1 si no hay isla. Y hasta dónde sigue macizo hacia abajo sin huecos. */
    private final int[] alto, fondo;

    public Suelo(Densidad densidad, int x0, int z0, int lado) {
        if (Math.floorMod(x0, ANCHO_CELDA) != 0 || Math.floorMod(z0, ANCHO_CELDA) != 0 || lado % ANCHO_CELDA != 0) throw new IllegalArgumentException("no calza con las celdas");
        this.lado = lado;
        alto = new int[lado * lado];
        fondo = new int[lado * lado];
        int n = lado / ANCHO_CELDA, capas = HASTA / ALTO_CELDA;
        var puntas = new double[(n + 1) * (n + 1) * (capas + 1)];
        for (int i = 0, x = 0; x <= n; x++) for (int z = 0; z <= n; z++) for (int y = 0; y <= capas; y++) puntas[i++] = densidad.en(x0 + x * ANCHO_CELDA, y * ALTO_CELDA, z0 + z * ANCHO_CELDA);
        for (int x = 0; x < lado; x++) for (int z = 0; z < lado; z++) {
            int cx = x / ANCHO_CELDA, cz = z / ANCHO_CELDA, base = (cx * (n + 1) + cz) * (capas + 1), alSur = capas + 1, alEste = (n + 1) * (capas + 1);
            double fx = (x % ANCHO_CELDA) / (double) ANCHO_CELDA, fz = (z % ANCHO_CELDA) / (double) ANCHO_CELDA;
            int techo = -1, piso = 0;
            for (int y = HASTA - 1; y >= 0; y--) {
                int cy = y / ALTO_CELDA;
                double fy = (y % ALTO_CELDA) / (double) ALTO_CELDA;
                double a = columna(puntas, base + cy, alSur, alEste, fx, fz), b = columna(puntas, base + cy + 1, alSur, alEste, fx, fz);
                boolean macizo = a + (b - a) * fy > 0;
                if (macizo && techo < 0) techo = y + 1;
                if (!macizo && techo >= 0) {
                    piso = y + 1;
                    break;
                }
            }
            alto[x * lado + z] = techo;
            fondo[x * lado + z] = piso;
        }
    }

    private static double columna(double[] p, int i, int alSur, int alEste, double fx, double fz) {
        double oeste = p[i] + (p[i + alSur] - p[i]) * fz, este = p[i + alEste] + (p[i + alEste + alSur] - p[i + alEste]) * fz;
        return oeste + (este - oeste) * fx;
    }

    /** El primer aire sobre el terreno en esa columna, o -1. */
    public int alto(int x, int z) {
        return alto[x * lado + z];
    }

    /**
     * A qué altura se apoya una planta en ese lugar, o -1 si no sirve. Ningún punto del terreno queda por encima del piso, y ninguno tan abajo que
     * la base no lo alcance: no hay que cavar ni rellenar. Alrededor, `margen` bloques de isla por donde llegar.
     */
    public int apoya(int x, int z, int ancho, int fondoPlanta, int base, int margen) {
        if (x < margen || z < margen || x + ancho + margen > lado || z + fondoPlanta + margen > lado) return -1;
        int arriba = -1;
        for (int i = 0; i < ancho; i++) for (int j = 0; j < fondoPlanta; j++) {
            int h = alto(x + i, z + j);
            if (h < 0) return -1;
            arriba = Math.max(arriba, h);
        }
        for (int i = -margen; i < ancho + margen; i++) for (int j = -margen; j < fondoPlanta + margen; j++) {
            int h = alto(x + i, z + j);
            boolean adentro = i >= 0 && j >= 0 && i < ancho && j < fondoPlanta;
            if (adentro ? h < arriba - base || fondo[(x + i) * lado + z + j] > arriba - base - MACIZO : h < arriba - 3 || h > arriba + 1) return -1;
        }
        return arriba;
    }
}
