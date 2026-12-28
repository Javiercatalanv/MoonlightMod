package moonlight.cielo.logica.celestial;

import java.util.Random;

/**
 * Las ruinas antiguas donde está el Altar Celestial: una isla pequeña con lo que queda de un templo como el del santuario.
 * Todo se cuenta desde el pie del altar; el piso está en y = -1. Con la misma semilla sale siempre igual.
 */
public final class PlanoRuinas {
    /** Los materiales del templo son los del santuario; la isla es del Mar de la Luna. `NADA` deja lo que haya. */
    public enum Que {
        NADA, AIRE, MARMOL, MARMOL_LISO, LADRILLO, COLUMNA, CINCELADO, ORO, LUZ, LOSA, ESCALERA, ESCALERA_ALTA, PIEDRA, POLVO, FLOR, COFRE, ALTAR
    }

    public static final int RADIO = 14, ABAJO = -18, ARRIBA = 13;
    /** El altar queda sobre una grada. */
    public static final int ALTAR_Y = 1;
    private static final int ANCHO = RADIO * 2 + 1;
    private final byte[] caja = new byte[ANCHO * ANCHO * (ARRIBA - ABAJO + 1)];

    public PlanoRuinas(int semilla) {
        var azar = new Random(semilla * 31L + 7);
        isla(azar);
        columnas(azar);
        arco();
        grada();
        restos(azar);
    }

    private static int indice(int x, int y, int z) {
        return ((y - ABAJO) * ANCHO + z + RADIO) * ANCHO + x + RADIO;
    }

    private static boolean fuera(int x, int y, int z) {
        return Math.abs(x) > RADIO || Math.abs(z) > RADIO || y < ABAJO || y > ARRIBA;
    }

    public Que que(int x, int y, int z) {
        return fuera(x, y, z) ? Que.NADA : Que.values()[(caja[indice(x, y, z)] & 0xFF) >> 2];
    }

    /** Hacia dónde sube una escalera: 0 sur, 1 oeste, 2 norte, 3 este. */
    public int giro(int x, int y, int z) {
        return fuera(x, y, z) ? 0 : caja[indice(x, y, z)] & 3;
    }

    private void pon(int x, int y, int z, Que que) {
        pon(x, y, z, que, 0);
    }

    private void pon(int x, int y, int z, Que que, int giro) {
        if (!fuera(x, y, z)) caja[indice(x, y, z)] = (byte) (que.ordinal() << 2 | giro);
    }

    private void isla(Random azar) {
        double a = azar.nextDouble() * 6.3, b = azar.nextDouble() * 6.3;
        for (int x = -RADIO; x <= RADIO; x++) for (int z = -RADIO; z <= RADIO; z++) {
            double r = Math.hypot(x, z), g = Math.atan2(z, x);
            if (r <= RADIO) for (int y = 0; y <= ARRIBA; y++) pon(x, y, z, Que.AIRE);
            double borde = 12.2 + 0.8 * Math.sin(3 * g + a) + 0.7 * Math.sin(5 * g + b);
            if (r > borde) continue;
            int hondo = 2 + (int) ((borde - r) * 0.95 + azar.nextDouble() * 2.2);
            for (int y = 1; y <= hondo; y++) pon(x, -y, z, y == 1 ? Que.POLVO : Que.PIEDRA);
            // El piso del templo, cada vez más roto hacia afuera.
            if (r < 10 && azar.nextDouble() > Math.max(0.03, (r - 5) * 0.14)) {
                boolean anillo = Math.abs(r - 5) < 0.55;
                pon(x, -1, z, anillo ? azar.nextInt(4) > 0 ? Que.ORO : Que.MARMOL_LISO : r < 4 || azar.nextInt(4) == 0 ? Que.LADRILLO : Que.MARMOL_LISO);
            } else if (r > 5.5 && azar.nextInt(9) == 0) pon(x, 0, z, Que.FLOR);
        }
        for (int x = -4; x <= 4; x += 8) for (int z = -4; z <= 4; z += 8) pon(x, -1, z, Que.LUZ);
    }

    /** Ocho en ronda. Las dos del norte siguen enteras y sostienen el arco. */
    private void columnas(Random azar) {
        for (int n = 0; n < 8; n++) {
            double g = Math.toRadians(22.5 + 45 * n);
            int x = (int) Math.round(Math.sin(g) * 9), z = (int) Math.round(-Math.cos(g) * 9);
            boolean entera = n == 0 || n == 7;
            int alto = entera ? 7 : 1 + azar.nextInt(6);
            pon(x, -1, z, Que.MARMOL);
            pon(x, 0, z, Que.CINCELADO);
            for (int lado = 0; lado < 4; lado++) {
                int px = x + (lado == 1 ? 1 : lado == 3 ? -1 : 0), pz = z + (lado == 0 ? -1 : lado == 2 ? 1 : 0);
                if (que(px, -1, pz) != Que.NADA && (entera || azar.nextInt(3) > 0)) pon(px, 0, pz, Que.LOSA);
            }
            for (int y = 1; y < alto; y++) pon(x, y, z, Que.COLUMNA);
            if (!entera && alto > 1 && azar.nextBoolean()) pon(x, alto, z, Que.LOSA);
        }
    }

    /** Une las dos columnas del norte, con la misma luna de oro que corona el trono. Le falta una punta. */
    private void arco() {
        for (int x = -4; x <= 4; x++) pon(x, 7, -8, Math.abs(x) == 3 ? Que.ORO : Que.LADRILLO);
        pon(2, 6, -8, Que.ESCALERA_ALTA, 3);
        pon(-2, 6, -8, Que.ESCALERA_ALTA, 1);
        pon(-4, 8, -8, Que.LOSA);
        pon(4, 8, -8, Que.LOSA);
        int[][] luna = {{0, 8}, {-1, 8}, {1, 8}, {-2, 9}, {2, 9}, {-1, 9}, {1, 9}, {-3, 10}, {3, 10}, {-3, 11}, {-2, 12}};
        for (var p : luna) pon(p[0], p[1], -8, Que.ORO);
    }

    private void grada() {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            for (int y = 1; y <= 4; y++) pon(x, y, z, Que.AIRE);
            pon(x, -1, z, Que.LADRILLO);
            if (Math.abs(x) == 2 && Math.abs(z) == 2) pon(x, 0, z, Que.LOSA);
            else if (Math.abs(z) == 2) pon(x, 0, z, Que.ESCALERA, z > 0 ? 2 : 0);
            else if (Math.abs(x) == 2) pon(x, 0, z, Que.ESCALERA, x > 0 ? 1 : 3);
            else pon(x, 0, z, x == 0 && z == 0 ? Que.CINCELADO : Que.MARMOL_LISO);
        }
        pon(0, ALTAR_Y, 0, Que.ALTAR);
    }

    /** Pedazos por el suelo y un cofre. La entrada, al sur, queda despejada. */
    private void restos(Random azar) {
        for (int n = 0; n < 26; n++) {
            int x = azar.nextInt(21) - 10, z = azar.nextInt(21) - 10;
            double r = Math.hypot(x, z);
            if (r < 4 || r > 10.5 || Math.abs(x) < 2 && z > 0 || que(x, 0, z) != Que.AIRE || que(x, -1, z) == Que.NADA) continue;
            pon(x, 0, z, n % 5 == 0 ? Que.MARMOL : n % 5 == 1 ? Que.COLUMNA : Que.LOSA);
        }
        pon(-6, -1, 1, Que.LADRILLO);
        pon(-6, 0, 1, Que.COFRE);
        pon(-5, 0, 1, Que.AIRE);
        pon(-6, 1, 1, Que.AIRE);
    }
}
