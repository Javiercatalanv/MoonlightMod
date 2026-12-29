package moonlight.cielo.logica.celestial;

import java.util.ArrayList;
import java.util.List;

/**
 * Si alguien alcanza a salir, caminando, de todo lo que ya se anunció. Lo usa el servidor antes de lanzar algo que puede cruzarse
 * con otra cosa, y `PruebaAtaques` para medirlo.
 *
 * La persona tarda `REACCION` en darse cuenta: hasta ahí sigue haciendo lo que hacía. Después camina derecho hacia algún lado, y puede
 * parar cuando quiera. No corre, no salta y no usa escudo.
 */
public final class Salida {
    public static final double CAMINA = 4.317 / 20;
    /** 0,3 s de reacción y 150 ms de conexión. */
    public static final int REACCION = 9;
    /** Hacia cuántos lados se prueba, y cuántos tienen que servir: con uno solo no basta, puede haber un pilar u otra persona. */
    public static final int RUMBOS = 24, BASTAN = 3;
    /** Nadie calcula al milímetro. */
    private static final double HOLGURA = 0.3;
    private static final int[] PARA = {5, 10, 16, 23, 60};
    private static final double[] SENO = new double[RUMBOS], COSENO = new double[RUMBOS];

    static {
        for (int n = 0; n < RUMBOS; n++) {
            SENO[n] = Math.sin(n * 2 * Math.PI / RUMBOS);
            COSENO[n] = Math.cos(n * 2 * Math.PI / RUMBOS);
        }
    }

    private Salida() {}

    /** Si le queda por dónde salir. `vx` y `vz` es lo que avanza por tick. */
    public static boolean hay(double x, double y, double z, double vx, double vz, List<Zona> zonas, long ahora) {
        var pegan = new ArrayList<Zona>();
        long fin = ahora;
        for (var zona : zonas) {
            long acaba = zona.nace() + zona.aviso() + zona.pega();
            if (acaba <= ahora || Math.abs(y - zona.y()) > Zona.ALTO) continue;
            pegan.add(zona.conMargen(HOLGURA));
            fin = Math.max(fin, acaba);
        }
        if (pegan.isEmpty()) return true;
        double lleva = Math.hypot(vx, vz), tope = lleva > CAMINA ? CAMINA / lleva : 1;
        for (int k = 1; k <= REACCION; k++) {
            x += vx * tope;
            z += vz * tope;
            if (golpean(pegan, ahora + k, x, y, z)) return false;
        }
        if (libre(pegan, ahora + REACCION, fin, x, y, z, 0, 0, 0)) return true;
        int sirven = 0;
        for (int n = 0; n < RUMBOS; n++) {
            for (int para : PARA) {
                if (!libre(pegan, ahora + REACCION, fin, x, y, z, SENO[n] * CAMINA, COSENO[n] * CAMINA, para)) continue;
                if (++sirven >= BASTAN) return true;
                break;
            }
        }
        return false;
    }

    /** Alguien que pelea: dónde está, sobre qué piso, y cuánto avanza por tick. */
    public record Persona(double x, double y, double z, double vx, double vz) {}

    /**
     * Si ese pasillo se puede lanzar sin encerrar a nadie: con él, cada persona tiene que conservar una salida, siga como iba o se
     * quede quieta. A quien ya no la tenía por otra cosa no se le mira: esa ya la vio venir y no se movió.
     */
    public static boolean justo(Zona nueva, List<Zona> hay, List<Persona> personas, long ahora) {
        var con = new ArrayList<>(hay);
        con.add(nueva);
        // Más lejos que esto no llega caminando antes de que termine.
        double alcance = nueva.ancho() + 2 * HOLGURA + (nueva.aviso() + nueva.pega()) * CAMINA;
        for (var p : personas) {
            if (!nueva.conMargen(alcance - nueva.ancho()).dentro(p.x, p.z)) continue;
            if (encierra(p.x, p.y, p.z, p.vx, p.vz, hay, con, ahora)) return false;
            if ((p.vx != 0 || p.vz != 0) && encierra(p.x, p.y, p.z, 0, 0, hay, con, ahora)) return false;
        }
        return true;
    }

    private static boolean encierra(double x, double y, double z, double vx, double vz, List<Zona> sin, List<Zona> con, long ahora) {
        return !hay(x, y, z, vx, vz, con, ahora) && hay(x, y, z, vx, vz, sin, ahora);
    }

    private static boolean libre(List<Zona> zonas, long desde, long fin, double x, double y, double z, double vx, double vz, int para) {
        for (long t = desde + 1; t <= fin; t++) {
            if (t - desde <= para) {
                x += vx;
                z += vz;
            }
            if (golpean(zonas, t, x, y, z)) return false;
        }
        return true;
    }

    private static boolean golpean(List<Zona> zonas, long t, double x, double y, double z) {
        for (var zona : zonas) if (zona.golpea(t, x, y, z)) return true;
        return false;
    }
}
