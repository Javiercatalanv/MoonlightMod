package moonlight.cielo.logica.celestial;

/**
 * Orbit of Destruction: Aelyra va al centro y veintitrés cuerpos celestes giran en cuatro anillos. A mitad del ataque todos cambian de
 * órbita hacia adentro y después vuelven: el pasillo que era seguro deja de serlo. (`Orbitas` ya es la clase del cielo.)
 *
 * Todo sale del tick y de la semilla. El servidor, el dibujo y la simulación preguntan aquí dónde está cada cuerpo.
 */
public final class Astros {
    public static final float DANO = 10;
    /** Después de un golpe, cuánto pasa hasta que otro cuerpo le pueda pegar a la misma persona. */
    public static final int RESPIRO = 20;
    /** El último aviso. */
    public static final int ULTIMO = 40;
    private static final int AFUERA = 60, CAMBIA = 20, ADENTRO = 50;
    /** Cuándo empiezan a bajar, cuándo a volver, y con cuánta anticipación se dibuja la órbita que sigue. */
    public static final int BAJAN = Accion.ORBITAS.aviso + AFUERA, VUELVEN = BAJAN + CAMBIA + ADENTRO, ANUNCIA = 30;
    /** Se detienen y se apagan: ya no pegan. */
    public static final int FIN = Accion.ORBITAS.aviso + Accion.ORBITAS.ejecuta;
    private static final double[] ANILLOS = {8, 17.5, 27, 36.5};
    private static final int[] CUERPOS = {3, 4, 7, 9};
    /** Los tres de adentro, cuando bajan, no dejan lugar junto a ella: hay que soltarla y volver. */
    private static final double BAJA = 4.75;
    /** Lo que mide cada cuerpo, del centro al borde. */
    public static final double RADIO = 2.4;
    /** Bloques por tick en la órbita de afuera. Caminar son 0,216: se pasa entre dos, no se les gana corriendo delante. */
    private static final double RAPIDEZ = 0.40;
    private static final int ARRANCA = 10;
    /** Lo que tiene que medir la arena. Más allá del último anillo queda un borde tranquilo. */
    public static final double ARENA = 40;

    private Astros() {}

    public static int anillos() {
        return ANILLOS.length;
    }

    public static int cuerpos(int anillo) {
        return CUERPOS[anillo];
    }

    /** De 0 a 1: gira todo el conjunto. */
    public static double fase(int semilla) {
        return (semilla & 0xFFFF) / 65536.0;
    }

    /** Cuánto se acercaron al centro todos los anillos, de 0 a 1. */
    public static double baja(double t) {
        if (t < BAJAN || t >= VUELVEN + CAMBIA) return 0;
        double k = t < VUELVEN ? Math.min(1, (t - BAJAN) / CAMBIA) : 1 - (t - VUELVEN) / CAMBIA;
        return k * k * (3 - 2 * k);
    }

    public static double radio(int anillo, double t) {
        return ANILLOS[anillo] - BAJA * baja(t);
    }

    /** La órbita que ya se anunció, o -1. */
    public static double sigue(int anillo, double t) {
        if (t >= BAJAN - ANUNCIA && t < BAJAN + CAMBIA) return ANILLOS[anillo] - BAJA;
        if (t >= VUELVEN - ANUNCIA && t < VUELVEN + CAMBIA) return ANILLOS[anillo];
        return -1;
    }

    /** Cuánto lleva girado ese anillo, en radianes. Uno va hacia un lado y el siguiente hacia el otro. */
    private static double giro(int anillo, double t) {
        double e = Math.clamp(t, Accion.ORBITAS.aviso, FIN) - Accion.ORBITAS.aviso, anda = e < ARRANCA ? e * e / (2.0 * ARRANCA) : e - ARRANCA / 2.0;
        return sentido(anillo) * anda * RAPIDEZ / ANILLOS[anillo];
    }

    public static int sentido(int anillo) {
        return anillo % 2 == 0 ? 1 : -1;
    }

    /** Dónde está ese cuerpo, {x, z} desde el centro. */
    public static double[] cuerpo(int anillo, int cual, double t, double fase) {
        return en(anillo, cual, t, fase, radio(anillo, t));
    }

    /** Dónde estaría a esa distancia del centro. */
    public static double[] en(int anillo, int cual, double t, double fase, double r) {
        double a = 2 * Math.PI * (fase * (anillo + 1) + (double) cual / CUERPOS[anillo]) + giro(anillo, t);
        return new double[] {Math.sin(a) * r, Math.cos(a) * r};
    }

    public static boolean pega(double t) {
        return t >= Accion.ORBITAS.aviso && t < FIN;
    }

    /** Cuál toca ese lugar, o -1. No mira si ya pega. `margen` agranda los cuerpos. */
    public static int toca(double dx, double dz, double t, double fase, double margen) {
        double lejos = Math.hypot(dx, dz), alcanza = RADIO + margen;
        for (int a = 0, id = 0; a < ANILLOS.length; id += CUERPOS[a++]) {
            if (Math.abs(lejos - radio(a, t)) > alcanza) continue;
            for (int c = 0; c < CUERPOS[a]; c++) {
                var p = cuerpo(a, c, t, fase);
                if (Math.hypot(dx - p[0], dz - p[1]) <= alcanza) return id + c;
            }
        }
        return -1;
    }

    public static boolean golpea(int t, double dx, double dy, double dz, double fase) {
        return pega(t) && Math.abs(dy) <= Zona.ALTO && toca(dx, dz, t, fase, 0) >= 0;
    }
}
