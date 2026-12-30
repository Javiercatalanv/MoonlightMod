package moonlight.cielo.logica.celestial;

/**
 * La fase IV y el desenlace: cuándo pasa cada cosa y dónde, contado desde el medio de la arena. El norte, donde queda Aelyra, es -Z.
 * Servidor, dibujo y simulador leen los números de aquí. Los marcados como provisionales esperan la decisión de Javier.
 */
public final class UltimaOrden {
    // ------------------------------------------------------------- ARISE, en ticks desde que empieza el eclipse

    /** Las gemas que se apagan, cuándo suena la primera y cada cuánto sigue otra. Regreso queda encendida. */
    public static final int APAGADAS = 15, PRIMERA = 26, CADA = 33;
    /** «One star still burns», el rey empieza a salir, el grito, la gema llega frente al trono y «Vaelkor?». */
    public static final int VOZ_REGRESO = 506, REY = 530, SOMBRA = 555, GRITO = 600, LLEGA = 652, VOZ_VAELKOR = 655;
    /** Los tres grupos de caballeros, desde el del medio: cuándo se abre su portal y cuándo clavan el escudo. */
    public static final int EMERGE = 607, ANCLA = 639, GRUPO = 5;

    public static int apaga(int paso) {
        return PRIMERA + CADA * paso;
    }

    // ------------------------------------------------------------- los lugares

    /** Dónde se queda Aelyra durante la fase IV, y a dónde llega al caer: ahí calzan las manos de los dos. */
    public static final double ELLA = -9.6875, JUNTOS_X = -0.045625, JUNTOS = -5.916163666;
    /** El radio de la barrera, con el rey al medio. */
    public static final double REFUGIO = 5.5;

    public static boolean protege(double x, double y, double z) {
        return Math.hypot(x, z) <= REFUGIO && y > -2 && y < REFUGIO;
    }

    // ------------------------------------------------------------- los sellos

    public static final int SELLOS = 4, TODOS = (1 << SELLOS) - 1;
    /** Lo que se teje la barrera, y desde cuándo se avisa que queda poco. */
    public static final int TEJE = 65, APURA = 200;
    /** Provisional. Lo que hay para volver desde el obelisco más lejano una vez rotos los cuatro. */
    public static final int VUELVE = 260;

    /**
     * Provisional. Ticks para romper los que faltan. Sale de la peor ruta a pie de `SimulaUltimaOrden`, más dos segundos para entender
     * qué hay que hacer y un cuarto de margen.
     */
    public static int plazo(int personas, int faltan) {
        int cada = (Math.max(1, faltan) + Math.max(1, personas) - 1) / Math.max(1, personas);
        return switch (Math.min(cada, SELLOS)) {
            case 1 -> 540;
            case 2 -> 800;
            case 3 -> 980;
            default -> 1120;
        };
    }

    public static int rotos(int cuales) {
        return Integer.bitCount(cuales & TODOS);
    }

    // ------------------------------------------------------------- la supernova

    /** Junta la luz, la suelta, y el frente llega a la barrera. */
    public static final int CONCENTRA = 26, DESCARGA = 78, CONTACTO = 82;
    /** Provisional. Una sola vez por persona, y solo a quien está fuera de la barrera. Ningún escudo la para. */
    public static final float DANO = 30;

    /** Hasta dónde va la luz, contado desde Aelyra. Llega a la barrera en `CONTACTO` y cubre toda la arena antes de que termine. */
    public static double frente(double t) {
        double u = t - DESCARGA;
        return u <= 0 ? 0 : u * 1.0 + u * u * 0.045;
    }

    /** Si a quien está en ese punto ya lo alcanzó. */
    public static boolean alcanza(double t, double x, double z) {
        return t >= DESCARGA && Math.hypot(x, z - ELLA) <= frente(t);
    }

    // ------------------------------------------------------------- el cierre

    /** Después de resistir la supernova levanta las armas dos veces más, con la mitad de la fuerza y una pausa al medio. */
    public static final int TAJOS = 2, PAUSA = 40;
    public static final float DEBIL = 0.5F;
    /** Con esta parte de su vida o menos baja los brazos, aunque estuviera atacando. */
    public static final float SE_RINDE = 0.05F;

    // ------------------------------------------------------------- el desenlace

    /** Lo que dura cada parte. La promesa sostiene su último cuadro un tick, para que las dos frases no se pisen. */
    public static final int PROMESA = 151, DESPEDIDA = 104, EQUILIBRIO = 480;
    /** Dentro de la promesa: la segunda frase, y cuándo se tocan las manos. */
    public static final int VOZ_ESPERANZA = 76, CONTACTO_MANOS = 136;
    /** Dentro de la caída: cuándo tocan el mármol las rodillas. */
    public static final int RODILLAS = 33;
    /** Dentro del equilibrio: se forma la corona, llega a su portador, y él da la última orden. */
    public static final int CORONA = 170, EQUIPA = 305, ORDEN = 394;

    private UltimaOrden() {}
}
