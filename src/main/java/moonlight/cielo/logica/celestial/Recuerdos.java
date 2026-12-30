package moonlight.cielo.logica.celestial;

/**
 * Lo que alguien que ya venció puede encontrar al volver al santuario: tres grabados y, con los tres, el estanque. Es solo suyo: no cambia
 * ningún bloque ni lo ve nadie más. El diseño y las medidas son de ChatGPT, de su epílogo.
 */
public enum Recuerdos {
    OESTE(-16, 9), ESTE(16, 9), NORTE(0, -19), ESTANQUE(0, 20);

    public final int x, z;

    Recuerdos(int x, int z) {
        this.x = x;
        this.z = z;
    }

    /** Desde cuánto se puede tocar, y lo que abarca el estanque. */
    public static final double LEJOS = 3.5, ALTO = 2, LARGO = 4.5, ANCHO = 2.75;
    /** Lo que duran las dos siluetas en la orilla, y la novena noche entera. */
    public static final int ORILLA = 140, NOVENA = 360;
    public static final int TODOS = 15;
    private static final int GRABADOS = 7;

    public int bit() {
        return 1 << ordinal();
    }

    /** Si esa persona alcanza ese lugar. Las distancias van desde el centro del santuario; al estanque se llega por la orilla. */
    public boolean alcanza(double dx, double dy, double dz) {
        double lejos = Math.hypot(dx - x, dz - z);
        if (this == ESTANQUE) {
            double k = Math.hypot((dx - x) / LARGO, (dz - z) / ANCHO);
            lejos = k <= 1 ? 0 : lejos * (1 - 1 / k);
        }
        return Math.abs(dy) <= ALTO && lejos <= LEJOS;
    }

    /** Si ese punto tocado es de este lugar. */
    public boolean es(double dx, double dz) {
        return this == ESTANQUE ? Math.hypot((dx - x) / LARGO, (dz - z) / ANCHO) <= 1 : Math.hypot(dx - x, dz - z) <= 1.5;
    }

    /** El estanque aparece recién con los tres grabados. */
    public boolean seVe(int hallazgos) {
        return this != ESTANQUE || (hallazgos & GRABADOS) == GRABADOS;
    }
}
