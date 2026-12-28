import moonlight.cielo.cliente.celestial.Orbitas;
import moonlight.cielo.logica.celestial.PlanoSantuario;
import moonlight.cielo.logica.celestial.PlanoSantuario.Que;

/**
 * Estudio para el hito 5: desde cuántos lugares de la arena se ve la gema del Regreso (la 15) según en qué punto de su
 * anillo esté. Traza una línea desde los ojos de cada persona hasta la gema y mira si la corta el santuario.
 *
 * Usa la geometría de `Orbitas` y el plano de `PlanoSantuario`: si alguno cambia, se vuelve a correr.
 *
 *   javac -d /tmp/regreso src/main/java/moonlight/cielo/logica/celestial/PlanoSantuario.java \
 *     src/main/java/moonlight/cielo/cliente/celestial/Orbitas.java docs/aelyra/VisibilidadRegreso.java
 *   java -cp /tmp/regreso VisibilidadRegreso
 */
public final class VisibilidadRegreso {
    /** Igual que en `Orbitas` para el anillo interior. */
    private static final double RADIO = 45, INCLINACION = .44, DESFASE = .47, LUNA = 27.8;
    private static final int GEMA = 7;

    /** Dónde está en el plano del cielo, con el anillo inclinado `giro`. */
    private static double[] lugar(double a, double giro) {
        double x = RADIO * Math.cos(a), y = RADIO * INCLINACION * Math.sin(a), c = Math.cos(giro), s = Math.sin(giro);
        return new double[] {x * c - y * s, x * s + y * c};
    }

    private static boolean tapaLaLuna(double a, double[] p) {
        return Math.sin(a) >= .085 && Math.hypot(p[0], p[1]) < LUNA;
    }

    private static boolean libre(double x, double y, double z, double[] p) {
        double dx = p[0], dy = 100 * Orbitas.SEN + p[1] * Orbitas.COS, dz = -100 * Orbitas.COS + p[1] * Orbitas.SEN;
        double largo = Math.sqrt(dx * dx + dy * dy + dz * dz);
        for (double d = .5; d < 110; d += .25) {
            int bx = (int) Math.round(x + dx / largo * d), by = (int) Math.floor(y + dy / largo * d), bz = (int) Math.round(z + dz / largo * d);
            if (by > PlanoSantuario.ARRIBA || Math.abs(bz) > 52 || Math.abs(bx) > 52) return true;
            if (PlanoSantuario.que(bx, by, bz) != Que.AIRE) return false;
        }
        return true;
    }

    /** Lo mismo, para algo que está en el mundo y no en el cielo. */
    private static double desdeElMundo(double x, double y, double z, double radio) {
        int ven = 0, hay = 0;
        for (int px = -50; px <= 50; px += 2) for (int pz = -50; pz <= 50; pz += 2) {
            if (Math.hypot(px, pz) > radio || PlanoSantuario.que(px, 0, pz) != Que.AIRE || PlanoSantuario.que(px, 1, pz) != Que.AIRE) continue;
            hay++;
            double dx = x - px, dy = y - 1.62, dz = z - pz, largo = Math.sqrt(dx * dx + dy * dy + dz * dz);
            boolean libre = true;
            for (double d = .5; d < largo - 1 && libre; d += .25) {
                libre = PlanoSantuario.que((int) Math.round(px + dx / largo * d), (int) Math.floor(1.62 + dy / largo * d), (int) Math.round(pz + dz / largo * d)) == Que.AIRE;
            }
            if (libre) ven++;
        }
        return (double) ven / hay;
    }

    /** Qué parte de los lugares donde se puede pelear la ve. */
    private static double desde(double[] p, double radio) {
        int ven = 0, hay = 0;
        for (int x = -50; x <= 50; x += 2) for (int z = -50; z <= 50; z += 2) {
            if (Math.hypot(x, z) > radio || PlanoSantuario.que(x, 0, z) != Que.AIRE || PlanoSantuario.que(x, 1, z) != Que.AIRE) continue;
            hay++;
            if (libre(x, 1.62, z, p)) ven++;
        }
        return (double) ven / hay;
    }

    public static void main(String[] args) {
        double giro = Math.toRadians(-32);
        System.out.println("lugar en el anillo | altura en el cielo | a los lados | la ven desde (toda la arena / a 34 del centro)");
        double mejor = 0, cual = 0;
        for (int g = 0; g < 360; g += 15) {
            double a = Math.toRadians(g);
            var p = lugar(a, giro);
            double alto = Math.toDegrees(Math.asin((100 * Orbitas.SEN + p[1] * Orbitas.COS) / Math.sqrt(1e4 + p[0] * p[0] + p[1] * p[1])));
            double lado = Math.toDegrees(Math.atan2(p[0], 100 * Orbitas.COS - p[1] * Orbitas.SEN));
            double todos = tapaLaLuna(a, p) ? 0 : desde(p, 49), cerca = tapaLaLuna(a, p) ? 0 : desde(p, 34);
            if (cerca > mejor) {
                mejor = cerca;
                cual = g;
            }
            System.out.printf("%4d° | %3.0f° | %4.0f° | %s%n", g, alto, lado, tapaLaLuna(a, p) ? "detrás de la Luna" : "%3.0f %% / %3.0f %%".formatted(todos * 100, cerca * 100));
        }
        System.out.printf("el mejor es %.0f°, con %.0f %%%n", cual, mejor * 100);

        // Si no se hace nada: lo que pasa en un momento cualquiera del periodo de ocho minutos.
        double suma = 0;
        int veces = 0, casiNadie = 0;
        for (int t = 0; t < 480; t += 2) {
            double a = GEMA * Math.PI / 4 - 1.5 * t * Math.PI / 40 + DESFASE, g = Math.toRadians(-32 + 6 * Math.sin(t * Math.PI / 60 + 1));
            var p = lugar(a, g);
            double ven = tapaLaLuna(a, p) ? 0 : desde(p, 34);
            suma += ven;
            veces++;
            if (ven < .5) casiNadie++;
        }
        System.out.printf("en un momento cualquiera la ve el %.0f %% de los lugares; el %.0f %% del tiempo la ve menos de la mitad%n", suma / veces * 100, 100.0 * casiNadie / veces);
        for (int alto = 0; alto <= 80; alto += 10) {
            double h = Math.toRadians(alto) - Orbitas.ALTURA;
            var p = new double[] {0, 100 * Math.tan(h)};
            System.out.printf("al norte, a %d° de altura: %.0f %% / %.0f %%%n", alto, desde(p, 49) * 100, desde(p, 34) * 100);
        }
        // Bajando desde el cielo hacia el trono, o hasta el medio de la arena.
        for (int alto = 6; alto <= 30; alto += 6) System.out.printf("en el mundo, a %d bloques de alto: sobre el trono %.0f %% / %.0f %%; delante del trono %.0f %% / %.0f %%; sobre el centro %.0f %% / %.0f %%%n", alto,
            desdeElMundo(0, alto, -44, 49) * 100, desdeElMundo(0, alto, -44, 34) * 100, desdeElMundo(0, alto, -36, 49) * 100, desdeElMundo(0, alto, -36, 34) * 100,
            desdeElMundo(0, alto, 0, 49) * 100, desdeElMundo(0, alto, 0, 34) * 100);
    }
}
