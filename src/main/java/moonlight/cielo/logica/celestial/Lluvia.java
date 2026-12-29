package moonlight.cielo.logica.celestial;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** La lluvia lunar: oleadas de círculos, uno sobre cada persona y otros sueltos alrededor. `docs/aelyra/hito3.py` lee estos números. */
public final class Lluvia {
    public static final int OLEADAS = 4, CADA = 16, AVISO = Accion.LLUVIA_LUNAR.aviso, PEGA = 2;
    /** Cuándo suelta la primera flecha en la fase I. Solo es dibujo: cada una llega con su oleada. */
    public static final int SUELTA = 10;
    public static final double RADIO = 2.5;
    /**
     * Los sueltos de cada oleada, y cuántos círculos puede tener en total. Nunca hay más de dos oleadas en el piso, así que
     * con doce por oleada no se pasa de `Zona.MAXIMO`. Con más de tres personas separadas, los que faltan salen de los sueltos.
     */
    public static final int SUELTOS = 9, POR_OLEADA = 12, SOBRE_PERSONAS = 8;
    /** Los sueltos caen hasta aquí de alguien, y entre dos círculos siempre se puede pasar. */
    public static final double LEJOS = 14, SEPARA = 6.5;
    public static final float DANO = 8;

    private Lluvia() {}

    /** El tick de la acción en que sale esa oleada, de 0 a `OLEADAS` - 1. */
    public static int sale(int cual) {
        return cual * CADA;
    }

    /**
     * Los círculos de una oleada. Los primeros son los que van sobre personas.
     *
     * @param numero   el de la primera zona; las demás siguen
     * @param nace     tick del mundo en que se ve
     * @param personas {x, y, z} de los pies de cada una, primero las que llevan más tiempo sin ser el blanco
     * @param borde    a cuánto del centro puede quedar un círculo suelto
     */
    public static List<Zona> oleada(int numero, long nace, List<double[]> personas, double centroX, double centroZ, double borde, Random azar) {
        var salen = new ArrayList<Zona>();
        for (var p : personas) {
            // Quien está junto a alguien que ya tiene el suyo comparte ese.
            if (salen.size() < SOBRE_PERSONAS && libre(salen, p[0], p[2])) salen.add(zona(numero + salen.size(), nace, p[0], p[1], p[2]));
        }
        if (personas.isEmpty()) return salen;
        int quiere = Math.min(POR_OLEADA, salen.size() + SUELTOS);
        for (int intento = 0; intento < 200 && salen.size() < quiere; intento++) {
            var cerca = personas.get(intento % personas.size());
            double a = azar.nextDouble() * 2 * Math.PI, r = LEJOS * Math.sqrt(azar.nextDouble());
            double x = cerca[0] - Math.sin(a) * r, z = cerca[2] + Math.cos(a) * r;
            if (Math.hypot(x - centroX, z - centroZ) <= borde && libre(salen, x, z)) salen.add(zona(numero + salen.size(), nace, x, cerca[1], z));
        }
        return salen;
    }

    private static Zona zona(int numero, long nace, double x, double y, double z) {
        return Zona.circulo(numero, Accion.LLUVIA_LUNAR, x, y, z, RADIO, nace, AVISO, PEGA);
    }

    private static boolean libre(List<Zona> zonas, double x, double z) {
        for (var zona : zonas) if (Math.hypot(zona.x() - x, zona.z() - z) < SEPARA) return false;
        return true;
    }
}
