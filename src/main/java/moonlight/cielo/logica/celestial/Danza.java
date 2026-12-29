package moonlight.cielo.logica.celestial;

/** La danza de dagas: tres cortes que la cruzan al otro lado de alguien, y un giro donde termina. */
public final class Danza {
    public static final int CORTES = 3, AVISO = Accion.DANZA.aviso;
    /** Los ticks que tarda en cruzar. El pasillo entero pega mientras ella pasa. */
    public static final int PASA = 4;
    public static final int CADA = AVISO + PASA;
    public static final double MEDIO = 1.5, LARGO = 14;
    /** Cuánto sigue de largo después de su presa. */
    public static final double SIGUE = 3;
    public static final int GIRO_AVISO = 28, GIRO_PEGA = 4;
    public static final double GIRO = 4;
    public static final float DANO = 10;

    private Danza() {}

    /** El tick de la acción en que se anuncia el corte `cual`; el número `CORTES` es el giro. */
    public static int sale(int cual) {
        return cual * CADA;
    }

    /** Cuánto mide el corte hacia alguien que está a esa distancia. */
    public static double largo(double lejos) {
        return Math.min(LARGO, lejos + SIGUE);
    }

    public static Zona corte(int numero, long nace, double x, double y, double z, double rumbo, double largo) {
        return Zona.pasillo(numero, Accion.DANZA, x, y, z, rumbo, MEDIO, largo, nace, AVISO, PASA + 1);
    }

    public static Zona giro(int numero, long nace, double x, double y, double z) {
        return Zona.circulo(numero, Accion.DANZA, x, y, z, GIRO, nace, GIRO_AVISO, GIRO_PEGA);
    }

    /** Qué parte del corte lleva recorrida, de 0 a 1. Servidor y cliente la mueven con esto. */
    public static double avance(Zona corte, double ahora) {
        return Math.clamp((ahora - corte.nace() - corte.aviso()) / PASA, 0, 1);
    }
}
