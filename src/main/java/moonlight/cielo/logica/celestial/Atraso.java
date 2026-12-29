package moonlight.cielo.logica.celestial;

/**
 * Los ataques de la fase III se juzgan con lo que veía cada persona. Ella ve el ataque un poco tarde, y lo que hace llega otro poco tarde:
 * cuando su posición llega al servidor, corresponde al tick que estaba viendo hace una ida y vuelta. Sin esto, con mala conexión la luz
 * quemaría a quien en su pantalla ya estaba a la sombra.
 */
public final class Atraso {
    /** Medio segundo. Más que eso no se perdona: si no, convendría tener mala conexión. */
    public static final int MAXIMO = 10;

    private Atraso() {}

    /** En ticks, según los milisegundos de ida y vuelta. */
    public static int ticks(int latencia) {
        return Math.clamp(Math.round(latencia / 50.0), 0, MAXIMO);
    }
}
