package moonlight.cielo.logica.celestial;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** DESCEND: siempre cinco meteoritos, sobre las personas a las que les toca y el resto repartidos. No tocan ningún bloque. */
public final class Meteoritos {
    public static final int CUANTOS = 5, AVISO = Accion.METEORITOS.aviso, PEGA = 2;
    public static final double RADIO = 5, LEJOS = 20;
    /** Entre dos siempre se puede pasar. */
    public static final double SEPARA = 12;
    public static final float DANO = 18;

    private Meteoritos() {}

    /** `personas` como en `Lluvia.oleada`: primero las que llevan más tiempo sin ser el blanco. */
    public static List<Zona> caen(int numero, long nace, List<double[]> personas, double centroX, double centroZ, double borde, Random azar) {
        var salen = new ArrayList<Zona>();
        for (var p : personas) {
            if (salen.size() < CUANTOS && libre(salen, p[0], p[2])) salen.add(zona(numero + salen.size(), nace, p[0], p[1], p[2]));
        }
        if (personas.isEmpty()) return salen;
        for (int intento = 0; intento < 300 && salen.size() < CUANTOS; intento++) {
            var cerca = personas.get(intento % personas.size());
            // Si alrededor de la gente no cabe, busca un poco más lejos.
            double a = azar.nextDouble() * 2 * Math.PI, r = (LEJOS + intento / 15.0) * Math.sqrt(azar.nextDouble());
            double x = cerca[0] - Math.sin(a) * r, z = cerca[2] + Math.cos(a) * r;
            if (Math.hypot(x - centroX, z - centroZ) <= borde && libre(salen, x, z)) salen.add(zona(numero + salen.size(), nace, x, cerca[1], z));
        }
        return salen;
    }

    private static Zona zona(int numero, long nace, double x, double y, double z) {
        return Zona.circulo(numero, Accion.METEORITOS, x, y, z, RADIO, nace, AVISO, PEGA);
    }

    private static boolean libre(List<Zona> zonas, double x, double z) {
        for (var zona : zonas) if (Math.hypot(zona.x() - x, zona.z() - z) < SEPARA) return false;
        return true;
    }
}
