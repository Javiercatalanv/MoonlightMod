package moonlight.cielo.logica.celestial;

/**
 * Lunar Prison: una jaula de luz se cierra alrededor de alguien. Tiene una abertura que da vueltas: se sale caminando por ella. Quien está
 * afuera la abre con tres golpes al cerrojo.
 *
 * Los lugares van contados desde el centro de la jaula, y los rumbos como en `Tajo`.
 */
public final class Prision {
    public static final float DANO = 12;
    /** El último aviso, cuándo se cierra, cuándo queda un segundo y cuándo estalla. */
    public static final int ULTIMO = 22, CIERRA = Accion.PRISION.aviso, ESTALLA = CIERRA + Accion.PRISION.ejecuta, APURA = ESTALLA - 20;
    /** Hasta dónde encierra, y hasta dónde se puede mover quien quedó adentro. */
    public static final double RADIO = 3, ADENTRO = 2.6;
    /** Desde aquí ya salió. */
    public static final double AFUERA = RADIO + 0.3;
    /** Media abertura y cuánto gira por tick, en grados. Una vuelta son 86 ticks: pasa entera por delante de cada lugar, y sobra un segundo. */
    public static final double ABERTURA = 30;
    private static final double GIRA = 4.2;
    /** A cuánto del centro está el cerrojo. No gira: queda enfrente de donde empezó la abertura. */
    public static final double CERROJO = 3.35;
    /** Golpes al cerrojo, de quien sea y con lo que sea, y lo mínimo entre dos de la misma persona. */
    public static final int GOLPES = 3, ENTRE_GOLPES = 8;
    private static final int MAXIMO = 4;
    /** Más cerca que esto, dos personas comparten jaula. Y lo que se separan dos jaulas. */
    public static final double COMPARTEN = 6, SEPARA = 7.5;
    /** Hasta dónde alcanza a alguien. */
    public static final double ALCANZA = 40;
    /** Nadie avanza esto en un tick: fue una perla, un fruto de coro o un portal. */
    private static final double SALTO = 4;

    private Prision() {}

    /** Una menos que las personas, para que quede quien ayude. A quien pelea solo le toca igual. */
    public static int cuantas(int personas) {
        return Math.min(MAXIMO, Math.max(1, personas - 1));
    }

    /** Hacia dónde está la abertura. Se ve desde el primer tick y gira desde que se cierra. */
    public static double abertura(double inicial, int sentido, double t) {
        return inicial + sentido * GIRA * Math.clamp(t - CIERRA, 0, ESTALLA - CIERRA);
    }

    /** Si por ese rumbo se puede pasar en ese tick. */
    public static boolean pasa(double inicial, int sentido, double t, double rumbo) {
        return Math.abs(Tajo.diferencia(rumbo, abertura(inicial, sentido, t))) <= ABERTURA;
    }

    /** Dónde queda quien está adentro y quiso llegar ahí: las barras lo detienen y resbala por ellas. */
    public static double[] detiene(double antesX, double antesZ, double x, double z, double inicial, int sentido, double t) {
        double lejos = Math.hypot(x, z);
        // Quien ya iba pasando entre las barras termina de pasar: no se la tira de vuelta hacia adentro.
        if (lejos <= ADENTRO || Math.hypot(antesX, antesZ) >= (ADENTRO + RADIO) / 2 || Math.hypot(x - antesX, z - antesZ) > SALTO || pasa(inicial, sentido, t, Tajo.rumbo(x, z))) return new double[] {x, z};
        return new double[] {x * ADENTRO / lejos, z * ADENTRO / lejos};
    }
}
