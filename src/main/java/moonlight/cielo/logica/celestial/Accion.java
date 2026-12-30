package moonlight.cielo.logica.celestial;

/**
 * Lo que puede estar haciendo Aelyra y cuánto dura, en ticks. Servidor y cliente leen los tiempos de aquí.
 * El número viaja por la red: no cambia nunca, y los reservados están en docs/aelyra/contrato.md.
 */
public enum Accion {
    REPOSO(0, 0, 0, 0),
    APARICION(1, 60, 0, 0),
    TAJO_CRECIENTE(2, 24, 8, 28),
    CAMBIO_FASE(3, 40, 0, 0),
    CAIDA(4, 50, 0, 0),
    LLUVIA_LUNAR(5, 26, 48, 20),
    GRAVEDAD(6, 30, 40, 24),
    PLUMAS(7, 22, 59, 19),
    DANZA(8, 22, 87, 30),
    METEORITOS(9, 50, 10, 30),
    SERAFINES(10, 40, 0, 20),
    JUICIO(11, 110, 30, 50),
    PRISION(12, 30, 106, 24),
    ORBITAS(13, 60, 170, 40),
    /** El eclipse y el regreso de Vaelkor. */
    ARISE(14, 600, 52, 68),
    /** Se rompen los cuatro y se vuelve a la barrera. Esto es lo más que puede durar: cuándo termina lo dice el servidor. */
    SELLOS(15, 1120, 260, 0),
    SUPERNOVA(16, 78, 32, 10),
    REFLEJO_LUNAR(17, 40, 20, 20),
    ATURDIDA(18, 60, 0, 0),
    RECONOCIMIENTO(19, 72, 0, 0),
    /** Ya no pelea, hasta que alguien termine el duelo. No tiene duración. */
    AGOTADA(20, 0, 0, 0);

    public final int numero, aviso, ejecuta, recupera;

    Accion(int numero, int aviso, int ejecuta, int recupera) {
        this.numero = numero;
        this.aviso = aviso;
        this.ejecuta = ejecuta;
        this.recupera = recupera;
    }

    public int dura() {
        return aviso + ejecuta + recupera;
    }

    /** Si es algo que lanza contra quienes pelean. */
    public boolean ataca() {
        return switch (this) {
            case REPOSO, APARICION, CAMBIO_FASE, CAIDA, ATURDIDA, ARISE, SELLOS, RECONOCIMIENTO, AGOTADA -> false;
            default -> true;
        };
    }

    /** Las que no terminan solas. */
    public boolean sigue() {
        return this == CAIDA || this == AGOTADA;
    }

    /** Si aquí no se conoce, reposo: así un cliente nunca se cae por un número. */
    public static Accion de(int numero) {
        for (var accion : values()) if (accion.numero == numero) return accion;
        return REPOSO;
    }
}
