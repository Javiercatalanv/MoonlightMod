package moonlight.cielo.logica.mar;

import java.util.SplittableRandom;

/**
 * Cuántas ruinas hay en el Mar de la Luna. Antes de la aelyra.25 cada trozo tenía una oportunidad en 26 de llevar la ruina pequeña. Ahora esa misma
 * oportunidad se reparte entre ella y los vestigios: no hay más ruinas que antes, hay más distintas.
 *
 * Todo sale solo de la semilla y del trozo, así que cualquiera puede preguntar por un trozo vecino sin cargarlo.
 */
public final class Reparto {
    /** Los vestigios van en una cuadrícula de 7 por 7 trozos: uno de 49. La ruina pequeña se queda con el resto: 1/49 + 1/56 = 1/26,1. */
    public static final int CUADRO = 7, SEPARADOS = 3, RUINA = 56;
    /** Antes de mirar el terreno. Es otro presupuesto: son detalles sin cofre. */
    public static final int HUELLA = 12;
    /** Lo que ocupa la ruina pequeña hacia cada lado. */
    public static final int RADIO_RUINA = 5;
    /** Lo que queda libre alrededor de la llegada y de la arena del Eclipse. */
    public static final int LEJOS_DE_LLEGADA = 110;

    private Reparto() {}

    static long mezcla(long semilla, int cx, int cz, long sal) {
        return semilla ^ ((long) cx << 32 | Integer.toUnsignedLong(cz)) ^ sal;
    }

    /** Dónde le toca a la ruina pequeña en ese trozo, en coordenadas del mundo, o nulo. Después todavía tiene que gustarle el terreno. */
    public static int[] ruina(long semilla, int cx, int cz) {
        var azar = new SplittableRandom(mezcla(semilla, cx, cz, 0x2D51A7C3E90B4F16L));
        return azar.nextInt(RUINA) != 0 ? null : new int[] {(cx << 4) + azar.nextInt(16), (cz << 4) + azar.nextInt(16)};
    }

    /** Si alguna ruina pequeña podría quedar a menos de `margen` bloques de esa caja. */
    public static boolean cercaDeRuina(long semilla, int x0, int z0, int x1, int z1, int margen) {
        int m = margen + RADIO_RUINA;
        for (int cx = x0 - m >> 4; cx <= x1 + m >> 4; cx++) for (int cz = z0 - m >> 4; cz <= z1 + m >> 4; cz++) {
            var r = ruina(semilla, cx, cz);
            if (r != null && r[0] >= x0 - m && r[0] <= x1 + m && r[1] >= z0 - m && r[1] <= z1 + m) return true;
        }
        return false;
    }

    public static boolean cercaDeLlegada(double x, double z) {
        return Math.hypot(x, z - 30) < LEJOS_DE_LLEGADA;
    }
}
