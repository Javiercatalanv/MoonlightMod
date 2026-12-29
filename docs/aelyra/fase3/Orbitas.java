/**
 * PROPUESTA, no va en el mod. Orbit of Destruction: Aelyra se planta en el centro y cuerpos celestes giran en cuatro anillos. A mitad del
 * ataque todos cambian de órbita hacia adentro, y después vuelven: el pasillo que era seguro deja de serlo.
 */
final class Orbitas {
    static final int AVISO = 60, GIRA_AFUERA = 60, CAMBIA = 20, GIRA_ADENTRO = 50, FINAL = 20, RECUPERA = 40;
    static final int EJECUTA = GIRA_AFUERA + CAMBIA + GIRA_ADENTRO + CAMBIA + FINAL;
    /** Con cuánta anticipación se dibuja la órbita que sigue. */
    static final int ANUNCIA = 30;
    static final float DANO = 10;
    /** Después de un golpe, cuánto pasa hasta que otro cuerpo le pueda pegar a la misma persona. */
    static final int RESPIRO = 20;
    static final double[] ANILLOS = {8, 17.5, 27, 36.5};
    static final int[] CUERPOS = {3, 4, 7, 9};
    /** Los tres de adentro, cuando bajan, no dejan lugar junto a ella: hay que soltarla y volver. */
    static final double BAJA = 4.75, CUERPO = 2.4;
    /** Bloques por tick en la órbita de afuera. Caminar son 0,216: no se les gana corriendo delante. */
    static final double RAPIDEZ = 0.40;
    static final int ARRANCA = 10;

    /** Cuánto se acercaron al centro todos los anillos, de 0 a 1. */
    static double baja(double t) {
        double e = t - AVISO, uno = GIRA_AFUERA, dos = uno + CAMBIA + GIRA_ADENTRO;
        if (e < uno || e >= dos + CAMBIA) return 0;
        double k = e < dos ? Math.min(1, (e - uno) / CAMBIA) : 1 - (e - dos) / CAMBIA;
        return k * k * (3 - 2 * k);
    }

    static double radio(int anillo, double t) {
        return ANILLOS[anillo] - BAJA * baja(t);
    }

    /** Cuánto lleva girado ese anillo, en radianes. Uno va hacia un lado y el siguiente hacia el otro. */
    static double giro(int anillo, double t) {
        double e = Math.max(0, Math.min(t, AVISO + EJECUTA) - AVISO), anda = e < ARRANCA ? e * e / (2.0 * ARRANCA) : e - ARRANCA / 2.0;
        return (anillo % 2 == 0 ? 1 : -1) * anda * RAPIDEZ / ANILLOS[anillo];
    }

    /** Dónde está ese cuerpo, contado desde el centro. `semilla` de 0 a 1 gira todo el conjunto. */
    static double[] cuerpo(int anillo, int cual, double t, double semilla) {
        double a = 2 * Math.PI * (semilla * (anillo + 1) + (double) cual / CUERPOS[anillo]) + giro(anillo, t), r = radio(anillo, t);
        return new double[] {Math.sin(a) * r, Math.cos(a) * r};
    }

    static boolean pega(int t) {
        return t >= AVISO && t < AVISO + EJECUTA;
    }

    /** Cuál le pega a quien está ahí, o -1. */
    static int golpea(double x, double z, double t, double semilla, double margen) {
        double lejos = Math.hypot(x, z), alcanza = CUERPO + margen;
        for (int a = 0, id = 0; a < ANILLOS.length; id += CUERPOS[a++]) {
            if (Math.abs(lejos - radio(a, t)) > alcanza) continue;
            for (int c = 0; c < CUERPOS[a]; c++) {
                var p = cuerpo(a, c, t, semilla);
                if (Math.hypot(x - p[0], z - p[1]) <= alcanza) return id + c;
            }
        }
        return -1;
    }
}
