/**
 * PROPUESTA, no va en el mod. Lunar Prison: una jaula de luz se cierra alrededor de alguien. Tiene una abertura que da vueltas: se sale
 * caminando por ella. Quien está afuera la abre rompiendo el cerrojo.
 */
final class Prision {
    static final int AVISO = 30, ENCIERRA = 106, RECUPERA = 24;
    static final float DANO = 12;
    /** Hasta dónde encierra, y hasta dónde se puede mover quien quedó adentro. */
    static final double RADIO = 3, ADENTRO = 2.6;
    /** Media abertura y cuánto gira por tick, en grados. Una vuelta son 86 ticks: pasa entera por delante de cada lugar, y todavía sobra un segundo. */
    static final double MEDIA_ABERTURA = 30, GIRA = 4.2;
    /** Golpes al cerrojo, de quien sea y con lo que sea, y lo mínimo entre dos de la misma persona. */
    static final int GOLPES = 3, ENTRE_GOLPES = 8;
    static final int MAXIMO = 4;

    /** Siempre queda alguien afuera que pueda ayudar, salvo que se pelee solo. */
    static int cuantas(int personas) {
        return Math.min(MAXIMO, Math.max(1, personas - 1));
    }

    static double abertura(double inicial, int sentido, int t) {
        return inicial + sentido * GIRA * Math.max(0, t - AVISO);
    }

    static double diferencia(double a, double b) {
        double d = ((a - b) % 360 + 540) % 360 - 180;
        return Math.abs(d);
    }

    /** Si por ese lado se puede pasar en ese tick. */
    static boolean pasa(double inicial, int sentido, int t, double grados) {
        return diferencia(abertura(inicial, sentido, t), grados) <= MEDIA_ABERTURA;
    }
}
