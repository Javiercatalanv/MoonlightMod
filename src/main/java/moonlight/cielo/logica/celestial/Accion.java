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
    REFLEJO_LUNAR(17, 40, 20, 20),
    ATURDIDA(18, 60, 0, 0);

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
        return this == TAJO_CRECIENTE || numero >= LLUVIA_LUNAR.numero && this != ATURDIDA;
    }

    /** Si aquí no se conoce, reposo: así un cliente nunca se cae por un número. */
    public static Accion de(int numero) {
        for (var accion : values()) if (accion.numero == numero) return accion;
        return REPOSO;
    }
}
