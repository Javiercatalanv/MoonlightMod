import java.util.*;
import moonlight.cielo.logica.celestial.PlanoSantuario;
import moonlight.cielo.logica.celestial.PlanoSantuario.Que;
import moonlight.cielo.logica.celestial.UltimaOrden;

/** La peor ruta a pie para romper los cuatro sellos y volver a la barrera, sobre el plano de verdad, y si los plazos alcanzan. */
public class SimulaUltimaOrden {
    static final int R = 50, N = 2 * R + 1;
    /** Bloques por tick caminando, sin correr ni saltar. */
    static final double PASO = 4.317 / 20;
    static final int[] ALTO = new int[N * N];

    static boolean libre(int x, int y, int z) {
        return PlanoSantuario.que(x, y, z) == Que.AIRE;
    }

    static int id(int x, int z) {
        return (z + R) * N + x + R;
    }

    static double[] desde(Collection<Integer> origen) {
        var d = new double[N * N];
        Arrays.fill(d, 1e9);
        var cola = new PriorityQueue<double[]>(Comparator.comparingDouble(a -> a[0]));
        for (int o : origen) { d[o] = 0; cola.add(new double[] {0, o}); }
        while (!cola.isEmpty()) {
            var a = cola.poll();
            int n = (int) a[1], x = n % N - R, z = n / N - R;
            if (a[0] > d[n]) continue;
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
                if (i == 0 && j == 0 || Math.abs(x + i) > R || Math.abs(z + j) > R) continue;
                int m = id(x + i, z + j);
                if (!pasa(n, m) || i != 0 && j != 0 && (!pasa(n, id(x + i, z)) || !pasa(n, id(x, z + j)))) continue;
                double c = a[0] + Math.hypot(i, j);
                if (c < d[m]) { d[m] = c; cola.add(new double[] {c, m}); }
            }
        }
        return d;
    }

    static boolean pasa(int a, int b) {
        return ALTO[b] >= 0 && Math.abs(ALTO[a] - ALTO[b]) <= 1;
    }

    /** Lo más corto partiendo de `d0` por todos los de `cuales`, terminando donde sea. */
    static double ruta(double llega, int ultimo, int cuales, double[][] entre) {
        if (cuales == 0) return llega;
        double mejor = 1e9;
        for (int s = 0; s < 4; s++) if ((cuales >> s & 1) != 0) mejor = Math.min(mejor, ruta(llega + entre[ultimo][s], s, cuales & ~(1 << s), entre));
        return mejor;
    }

    public static void main(String[] args) {
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
            int h = -1;
            if (Math.hypot(x, z) <= R - 1) for (int y = 0; y <= 3 && h < 0; y++) if (libre(x, y, z) && libre(x, y + 1, z) && !libre(x, y - 1, z)) h = y;
            ALTO[id(x, z)] = h;
        }
        // Desde dónde se alcanza una cara: por su lado, y a menos de lo que llega el brazo.
        var cerca = new ArrayList<List<Integer>>();
        for (int s = 0; s < 4; s++) {
            var hay = new ArrayList<Integer>();
            var o = PlanoSantuario.obelisco(s);
            for (var cara : PlanoSantuario.sellos(s)) for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) {
                int h = ALTO[id(x, z)];
                if (h < 0 || (x - cara[0]) * (cara[0] - o[0]) + (z - cara[2]) * (cara[2] - o[1]) <= 0) continue;
                double d = Math.sqrt(Math.pow(x - cara[0], 2) + Math.pow(z - cara[2], 2) + Math.pow(h + 1.62 - cara[1] - 0.5, 2));
                if (d <= 3.5) hay.add(id(x, z));
            }
            if (hay.isEmpty()) throw new AssertionError("nadie alcanza el sello " + s);
            cerca.add(hay);
        }
        var aSello = new double[4][];
        for (int s = 0; s < 4; s++) aSello[s] = desde(cerca.get(s));
        var entre = new double[4][4];
        for (int a = 0; a < 4; a++) for (int b = 0; b < 4; b++) for (int c : cerca.get(a)) entre[a][b] = Math.max(entre[a][b], aSello[b][c]);
        var casa = new ArrayList<Integer>();
        for (int x = -R; x <= R; x++) for (int z = -R; z <= R; z++) if (UltimaOrden.protege(Math.abs(x) + 0.5, 0, Math.abs(z) + 0.5) && ALTO[id(x, z)] >= 0) casa.add(id(x, z));
        var aCasa = desde(casa);
        double vuelve = 0;
        for (int s = 0; s < 4; s++) for (int c : cerca.get(s)) vuelve = Math.max(vuelve, aCasa[c]);

        boolean bien = true;
        double volver = vuelve / PASO;
        System.out.printf("Volver a la barrera desde el obelisco más lejano: %.1f bloques, %.0f ticks a pie; hay %d%n", vuelve, volver, UltimaOrden.VUELVE);
        bien &= volver + 40 <= UltimaOrden.VUELVE;
        for (int personas : new int[] {1, 2, 3, 4, 8}) for (int faltan = 4; faltan >= 1; faltan--) {
            double peor = 0;
            int donde = 0;
            for (int n = 0; n < N * N; n++) {
                if (ALTO[n] < 0 || aSello[0][n] > 1e8) continue;
                // Todas juntas en el peor lugar. Con sellos ya rotos, los que quedan son los peores.
                for (int hay = 1; hay < 16; hay++) if (Integer.bitCount(hay) == faltan) {
                    double tarda = reparte(n, hay, Math.min(personas, 4), aSello, entre);
                    if (tarda > peor) { peor = tarda; donde = n; }
                }
            }
            double ticks = peor / PASO;
            int plazo = UltimaOrden.plazo(personas, faltan);
            System.out.printf("%d personas, %d sellos: peor ruta %.0f bloques desde (%d, %d), %.0f ticks a pie; plazo %d, sobra %.0f%%%n",
                personas, faltan, peor, donde % N - R, donde / N - R, ticks, plazo, 100 * (plazo - ticks) / ticks);
            bien &= ticks * 1.2 + 40 <= plazo;
        }
        if (!bien) throw new AssertionError("algún plazo no alcanza caminando");
        // La luz: toca la barrera cuando corresponde, y no deja a nadie sin alcanzar.
        double toca = -UltimaOrden.ELLA - UltimaOrden.REFUGIO;
        if (UltimaOrden.frente(UltimaOrden.CONTACTO - 1) > toca || UltimaOrden.frente(UltimaOrden.CONTACTO + 1) < toca) throw new AssertionError("el frente no calza con el contacto: " + toca);
        if (UltimaOrden.frente(118) < R + 1 - UltimaOrden.ELLA) throw new AssertionError("la luz no llega al borde");
        System.out.println("Plazos, vuelta y frente de luz, bien");
    }

    /** Cuánto tarda la que más camina, con el mejor reparto entre `personas`. */
    static double reparte(int n, int cuales, int personas, double[][] aSello, double[][] entre) {
        if (cuales == 0) return 0;
        double mejor = 1e9;
        for (int toma = cuales; toma > 0; toma = toma - 1 & cuales) {
            if (personas == 1 && toma != cuales) continue;
            double va = 1e9;
            for (int s = 0; s < 4; s++) if ((toma >> s & 1) != 0) va = Math.min(va, ruta(aSello[s][n], s, toma & ~(1 << s), entre));
            if (va >= mejor) continue;
            mejor = Math.min(mejor, Math.max(va, personas == 1 ? 0 : reparte(n, cuales & ~toma, personas - 1, aSello, entre)));
        }
        return mejor;
    }
}
