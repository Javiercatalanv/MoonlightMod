package moonlight.cielo.logica.celestial;

/** Las plumas: abanicos de líneas rectas que salen de ella. Cada uno cae en los huecos del anterior. */
public final class Plumas {
    public static final int ABANICOS = 3, CADA = 18, AVISO = Accion.PLUMAS.aviso, LINEAS = 12;
    /** Las líneas empiezan a tres bloques: más cerca es un lugar seguro, siempre. */
    public static final double DESDE = 3, HASTA = 30, MEDIO = 0.5;
    /** Bloques por tick de la punta. */
    public static final double RAPIDEZ = 1.2;
    /** El frente salta más de un bloque por tick: sin esto, quien camina hacia ella lo atravesaría. */
    private static final double HOLGURA = 0.4;
    public static final int PEGA = (int) Math.ceil((HASTA - DESDE) / RAPIDEZ) + 1;
    public static final float DANO = 7;

    private Plumas() {}

    public static int sale(int cual) {
        return cual * CADA;
    }

    /** El abanico número `cual`, de 0 a `ABANICOS` - 1. */
    public static Zona abanico(int numero, long nace, int cual, double x, double y, double z, double rumbo) {
        double giro = rumbo + (cual % 2 == 0 ? 0 : 180.0 / LINEAS);
        return new Zona(numero, Accion.PLUMAS, Zona.Forma.ABANICO, x, y, z, (float) giro, (float) MEDIO, (float) HASTA, nace, AVISO, PEGA);
    }

    /** Hasta dónde llegó la punta, `t` ticks después de salir. */
    public static double punta(double t) {
        return Math.clamp(DESDE + t * RAPIDEZ, DESDE, HASTA);
    }

    static boolean pasa(long t, double lejos) {
        return lejos <= punta(t) && lejos >= punta(t - 1) - HOLGURA;
    }

    static boolean enLinea(double dx, double dz, double rumbo, double medio, double largo) {
        double lejos = Math.hypot(dx, dz), paso = 360.0 / LINEAS;
        if (lejos < DESDE || lejos > largo) return false;
        double grados = Tajo.diferencia(Tajo.rumbo(dx, dz), rumbo);
        double falta = grados - paso * Math.round(grados / paso);
        return Math.abs(Math.sin(Math.toRadians(falta)) * lejos) <= medio;
    }
}
