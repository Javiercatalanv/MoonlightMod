package moonlight.cielo.logica.celestial;

/** La gravedad: atrae a quien esté cerca y después estalla. `docs/aelyra/hito3.py` lee estos números. */
public final class Gravedad {
    /** Los bloques por tick que arrastra. Caminar son 0,216: siempre se le gana. */
    public static final double FUERZA = 0.10;
    /** Hasta dónde atrae, y hasta dónde estalla. */
    public static final double DESDE = 18, RADIO = 6;
    public static final int EMPIEZA = Accion.GRAVEDAD.aviso, ESTALLA = Accion.GRAVEDAD.aviso + Accion.GRAVEDAD.ejecuta, PEGA = 2;
    public static final float DANO = 14;

    private Gravedad() {}

    /** El estallido, a sus pies. Se ve desde el primer tick. */
    public static Zona estallido(int numero, long inicio, double x, double y, double z) {
        return Zona.circulo(numero, Accion.GRAVEDAD, x, y, z, RADIO, inicio, ESTALLA, PEGA);
    }

    /** Si está atrayendo a los `t` ticks de empezar. */
    public static boolean tira(double t) {
        return t > EMPIEZA && t <= ESTALLA;
    }

    /** Cuánto mueve en ese tick a quien está ahí, contado desde ella: {x, z}. */
    public static double[] tiron(double t, double dx, double dz) {
        double lejos = Math.hypot(dx, dz);
        if (!tira(t) || lejos > DESDE || lejos < 0.5) return new double[] {0, 0};
        return new double[] {-dx / lejos * FUERZA, -dz / lejos * FUERZA};
    }
}
