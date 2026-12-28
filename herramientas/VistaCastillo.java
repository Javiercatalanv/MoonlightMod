import java.awt.image.BufferedImage;
import java.io.File;
import java.util.EnumMap;
import java.util.Map;
import javax.imageio.ImageIO;
import moonlight.cielo.logica.Catedral;
import moonlight.cielo.logica.Catedral.Que;

/** Dibuja el castillo sin abrir Minecraft, y cuenta lo que tiene. Uso: ver LEEME. */
final class VistaCastillo {
    static final int W = 960, H = 640;
    static final int AX = 2 * Catedral.X + 1, AY = Catedral.Y1 - Catedral.Y0 + 1, AZ = Catedral.Z1 - Catedral.Z0 + 1;
    static final Que[] todo = new Que[AX * AY * AZ];
    static final int[] COLOR = {0, 0, 0x2B2F5C, 0x86B4E8, 0x5A7FC4, 0xD6E6F7, 0x20223A, 0xE9EDF5, 0x14162B, 0xC9F0FF, 0x2F4FB8, 0x7FC4F5, 0x7A48C0, 0xE76FB0,
        0xFFFFFF, 0x303040, 0xFFF6D8, 0x9FE8FF, 0x22222C, 0x3B2747, 0x3B2747, 0x2E1D38, 0x9FC2EE, 0xFFF6D8, 0xE76FB0, 0xE76FB0, 0xE76FB0, 0xE76FB0,
        0x8A6A3A, 0xC98A2B, 0xFFD24A, 0xFF3030, 0xFF8030, 0xFFB030,
        0x86B4E8, 0x86B4E8, 0x86B4E8, 0x86B4E8, 0x20223A, 0x2E1D38, 0x22222C, 0xFFE27A, 0x815237, 0x80B0D0, 0x84EAFF, 0xB39263, 0x353548, 0x232C77, 0xF7BF54};
    /** Lo que ocupa cada bloque: ocho cubitos (bit x + 2y + 4z), o un aviso para postes, losas y paneles. */
    static final int[] FORMA = new int[AX * AY * AZ];

    static Que en(int x, int y, int z) {
        x += Catedral.X; y -= Catedral.Y0; z -= Catedral.Z0;
        return x < 0 || y < 0 || z < 0 || x >= AX || y >= AY || z >= AZ ? Que.NADA : todo[(y * AZ + z) * AX + x];
    }

    static boolean lleno(Que q) { return q != Que.NADA && q != Que.AIRE; }

    public static void main(String[] args) throws Exception {
        var c = new Catedral(args.length > 0 ? Integer.parseInt(args[0]) : 0);
        Map<Que, Integer> cuenta = new EnumMap<>(Que.class);
        for (int y = Catedral.Y0; y <= Catedral.Y1; y++) for (int z = Catedral.Z0; z <= Catedral.Z1; z++) for (int x = -Catedral.X; x <= Catedral.X; x++) {
            var q = c.en(x, y, z);
            todo[((y - Catedral.Y0) * AZ + z - Catedral.Z0) * AX + x + Catedral.X] = q;
            cuenta.merge(q, 1, Integer::sum);
        }
        System.out.println(cuenta);
        var formas = new java.util.TreeMap<String, Integer>();
        long antes = System.nanoTime();
        for (int y = Catedral.Y0; y <= Catedral.Y1; y++) for (int z = Catedral.Z0; z <= Catedral.Z1; z++) for (int x = -Catedral.X; x <= Catedral.X; x++) {
            var q = en(x, y, z);
            int k = ((y - Catedral.Y0) * AZ + z - Catedral.Z0) * AX + x + Catedral.X, corte = c.corte(x, y, z, q);
            FORMA[k] = 255;
            if (corte > 0) {
                int esquina = c.esquina(x, y, z, corte);
                FORMA[k] = cubitos(corte, esquina);
                formas.merge(q + (corte > 4 ? " de cabeza" : " escalera") + (esquina > 0 ? " en esquina" : ""), 1, Integer::sum);
            } else if (Catedral.vidriado(q)) {
                int p = c.panel(x, y, z);
                FORMA[k] = p == 0 ? 255 : 256 + p;
                formas.merge(p == 0 ? "vidrio entero" : "vidrio en panel", 1, Integer::sum);
            } else if (q == Que.POSTE) FORMA[k] = 260;
            else if (q == Que.VELA || q == Que.CADENA) FORMA[k] = 261;
            else if (q == Que.LOSA_HIERRO) FORMA[k] = 0b11001100;
            else if (q.name().startsWith("LOSA")) FORMA[k] = 0b00110011;
            if ((q == Que.ZOCALO || q == Que.CORNISA) && corte == 0) System.out.println("moldura suelta " + x + " " + y + " " + z);
        }
        System.out.println(formas + " en " + (System.nanoTime() - antes) / 1_000_000 + " ms");
        caminar();
        foto("castillo_afuera", -62, 34, -58, 32, 22, 34, 0.75);
        foto("castillo_costado", 82, 40, 62, 0, 24, 28, 0.8);
        foto("castillo_frente", 0.5, 4, -44, 0.5, 26, 0, 0.9);
        foto("castillo_nave", 0.5, 2.6, 4.5, 0.5, 11, 40, 1.05);
        foto("castillo_trono", 0.5, 5, 40, 0.5, 9, 64, 1.0);
        foto("castillo_techo", -34, 48, 6, 6, 34, 40, 0.8);
        foto("castillo_puerta", -14, 5, -20, 2, 9, 0, 0.9);
        foto("castillo_ventana", 27, 9, 22, 13, 8, 26, 0.9);
        foto("castillo_lateral", 11.5, 2.6, 9.5, 8, 6, 40, 1.05);
    }

    static int cubitos(int corte, int esquina) {
        int lado = (corte - 1) % 4, llenos = 0;
        boolean cabeza = corte > 4;
        for (int n = 0; n < 8; n++) {
            boolean este = (n & 1) != 0, arriba = (n & 2) != 0, sur = (n & 4) != 0;
            if (arriba == cabeza) { llenos |= 1 << n; continue; }
            // Hacia el respaldo, y a la izquierda de quien lo mira.
            boolean atras = lado == 0 ? !sur : lado == 1 ? este : lado == 2 ? sur : !este;
            boolean izquierda = lado == 0 ? !este : lado == 1 ? !sur : lado == 2 ? este : sur;
            boolean va = switch (esquina) {
                case Catedral.AFUERA_IZQUIERDA -> atras && izquierda;
                case Catedral.AFUERA_DERECHA -> atras && !izquierda;
                case Catedral.ADENTRO_IZQUIERDA -> atras || izquierda;
                case Catedral.ADENTRO_DERECHA -> atras || !izquierda;
                default -> atras;
            };
            if (va) llenos |= 1 << n;
        }
        return llenos;
    }

    /** Dónde entra el rayo en un bloque cortado: distancia y cara, o nada si pasa de largo. */
    static double[] golpe(int forma, double ox, double oy, double oz, double dx, double dy, double dz) {
        double[] mejor = null;
        if (forma > 255) return caja(forma == 257 ? new double[] {0, 0, .44, 1, 1, .56} : forma == 258 ? new double[] {.44, 0, 0, .56, 1, 1}
            : forma == 260 ? new double[] {.25, 0, .25, .75, 1, .75} : new double[] {.42, 0, .42, .58, 1, .58}, ox, oy, oz, dx, dy, dz);
        for (int n = 0; n < 8; n++) if ((forma >> n & 1) != 0) {
            double a = (n & 1) * .5, b = (n >> 1 & 1) * .5, c = (n >> 2) * .5;
            var g = caja(new double[] {a, b, c, a + .5, b + .5, c + .5}, ox, oy, oz, dx, dy, dz);
            if (g != null && (mejor == null || g[0] < mejor[0])) mejor = g;
        }
        return mejor;
    }

    static double[] caja(double[] q, double ox, double oy, double oz, double dx, double dy, double dz) {
        double[] o = {ox, oy, oz}, d = {dx, dy, dz};
        double entra = -1e9, sale = 1e9;
        int cara = 0;
        for (int e = 0; e < 3; e++) {
            double a = (q[e] - o[e]) / d[e], b = (q[e + 3] - o[e]) / d[e];
            if (a > b) { double t = a; a = b; b = t; }
            if (a > entra) { entra = a; cara = e; }
            sale = Math.min(sale, b);
        }
        return entra <= sale && sale > 0 ? new double[] {Math.max(0, entra), cara} : null;
    }

    static boolean pasa(int x, int y, int z) {
        var q = en(x, y, z);
        return q == Que.AIRE || q == Que.NADA || q == Que.CAPITAN || q == Que.CABALLERO || q == Que.ARQUERO || q == Que.ESCALERA || q == Que.VELA;
    }

    /** Recorre a pie desde la entrada, subiendo de a un bloque y por las escaleras de mano. */
    static void caminar() {
        var visto = new java.util.HashSet<Long>();
        var cola = new java.util.ArrayDeque<int[]>();
        cola.add(new int[] {0, 0, -12});
        while (!cola.isEmpty()) {
            int[] p = cola.poll();
            int x = p[0], y = p[1], z = p[2];
            if (Math.abs(x) > 34 || y < -1 || y > 78 || !pasa(x, y, z) || !pasa(x, y + 1, z)) continue;
            boolean sube = en(x, y, z) == Que.ESCALERA;
            if (!sube && pasa(x, y - 1, z) && en(x, y - 1, z) != Que.ESCALERA) {
                if (y > 0) cola.add(new int[] {x, y - 1, z});
                continue;
            }
            if (!visto.add((long) (x + 64) << 40 | (long) (y + 64) << 20 | z + 64)) continue;
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int s = 0; s <= 1; s++) cola.add(new int[] {x + d[0], y + s, z + d[1]});
            if (sube) { cola.add(new int[] {x, y + 1, z}); cola.add(new int[] {x, y - 1, z}); }
        }
        for (int y = 0; y < 60; y++) for (int z = Catedral.Z0; z <= Catedral.Z1; z++) for (int x = -34; x <= 34; x++) {
            var q = en(x, y, z);
            if (q == Que.CAPITAN || q == Que.CABALLERO || q == Que.ARQUERO) {
                if (!visto.contains((long) (x + 64) << 40 | (long) (y + 64) << 20 | z + 64)) System.out.println("no se llega a " + q + " " + x + " " + y + " " + z);
            } else if (q == Que.COFRE || q == Que.COFRE_REY || q == Que.TRONO || q == Que.ATRIL || q.name().startsWith("OFRENDA") || q == Que.GENERADOR) {
                boolean cerca = false;
                for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) cerca |= visto.contains((long) (x + d[0] + 64) << 40 | (long) (y + 64) << 20 | z + d[1] + 64);
                if (!cerca) System.out.println("no se alcanza " + q + " " + x + " " + y + " " + z);
            } else if (q == Que.ESCALERA && FORMA[((y - Catedral.Y0) * AZ + z - Catedral.Z0) * AX + (x > 0 ? x + 1 : x - 1) + Catedral.X] != 255) System.out.println("escalera sin apoyo " + x + " " + y + " " + z);
        }
        System.out.println("recorrido: " + visto.size() + " lugares");
    }

    static void foto(String n, double ox, double oy, double oz, double hx, double hy, double hz, double ancho) throws Exception {
        double fx = hx - ox, fy = hy - oy, fz = hz - oz, l = Math.sqrt(fx * fx + fy * fy + fz * fz);
        fx /= l; fy /= l; fz /= l;
        double rx = -fz, rz = fx, rl = Math.hypot(rx, rz); rx /= rl; rz /= rl;
        double ux = -fy * rz * -1 * -1, uy, uz;
        ux = -rz * fy; uy = rz * fx - rx * fz; uz = rx * fy;
        var im = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        for (int j = 0; j < H; j++) for (int i = 0; i < W; i++) {
            double a = (i - W / 2.0) / (W / 2.0) * ancho, b = -(j - H / 2.0) / (W / 2.0) * ancho;
            im.setRGB(i, j, rayo(ox, oy, oz, fx + rx * a + ux * b, fy + uy * b, fz + rz * a + uz * b));
        }
        new File("arte/muestras").mkdirs();
        ImageIO.write(im, "png", new File("arte/muestras/" + n + ".png"));
    }

    static int rayo(double ox, double oy, double oz, double dx, double dy, double dz) {
        int x = (int) Math.floor(ox), y = (int) Math.floor(oy), z = (int) Math.floor(oz);
        int sx = dx > 0 ? 1 : -1, sy = dy > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
        double tx = ((dx > 0 ? x + 1 : x) - ox) / dx, ty = ((dy > 0 ? y + 1 : y) - oy) / dy, tz = ((dz > 0 ? z + 1 : z) - oz) / dz;
        double qx = Math.abs(1 / dx), qy = Math.abs(1 / dy), qz = Math.abs(1 / dz), t = 0;
        int cara = 0;
        for (int n = 0; n < 420; n++) {
            var q = en(x, y, z);
            double[] choca = null;
            if (lleno(q)) {
                int forma = FORMA[((y - Catedral.Y0) * AZ + z - Catedral.Z0) * AX + x + Catedral.X];
                choca = forma == 255 ? new double[] {t, cara} : golpe(forma, ox - x, oy - y, oz - z, dx, dy, dz);
            }
            if (choca != null) {
                cara = (int) choca[1];
                int c = COLOR[q.ordinal()];
                boolean brilla = q == Que.LUZ || q == Que.VELA || q == Que.FAROL || q.ordinal() >= Que.AZUL.ordinal() && q.ordinal() <= Que.NIEVE.ordinal();
                double s = brilla ? 1 : cara == 1 ? dy < 0 ? 0.95 : 0.45 : cara == 0 ? 0.78 : 0.62;
                if (!brilla) {
                    // Sombra de contacto: cuántos vecinos tapan la esquina.
                    int px = cara == 0 ? -sx : 0, py = cara == 1 ? -sy : 0, pz = cara == 2 ? -sz : 0, tapa = 0;
                    for (int e = 0; e < 9; e++) {
                        int u = e % 3 - 1, v = e / 3 - 1;
                        if (lleno(en(x + px + (cara == 0 ? 0 : u), y + py + (cara == 1 ? 0 : v), z + pz + (cara == 2 ? 0 : cara == 0 ? u : v)))) tapa++;
                    }
                    s *= 1 - 0.06 * tapa;
                    s *= 0.94 + 0.06 * Math.floorMod(x * 7 + y * 13 + z * 5, 3);
                }
                double f = Math.exp(-t / 260);
                int r = (int) ((c >> 16 & 255) * s * f + 40 * (1 - f)), g = (int) ((c >> 8 & 255) * s * f + 32 * (1 - f)), b = (int) ((c & 255) * s * f + 90 * (1 - f));
                return r << 16 | g << 8 | b;
            }
            if (tx < ty && tx < tz) { t = tx; tx += qx; x += sx; cara = 0; } else if (ty < tz) { t = ty; ty += qy; y += sy; cara = 1; } else { t = tz; tz += qz; z += sz; cara = 2; }
        }
        double k = Math.clamp(dy / Math.sqrt(dx * dx + dy * dy + dz * dz) * 1.3 + 0.2, 0, 1);
        return (int) (74 - 60 * k) << 16 | (int) (48 - 36 * k) << 8 | (int) (118 - 80 * k);
    }
}
