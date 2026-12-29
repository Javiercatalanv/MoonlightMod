package moonlight.cielo.logica.celestial;

/**
 * Un lugar del piso que avisa y después pega. La crea el servidor, viaja al cliente, y los dos preguntan lo mismo a esta
 * clase: el servidor si golpea y el cliente qué dibujar. La simulación de `PruebaAtaques` también usa esta, no una copia.
 *
 * Los rumbos van como en `Tajo`. Los tiempos son ticks del mundo.
 *
 * @param numero uno distinto por zona en cada pelea: con él se sabe a quién ya le pegó
 * @param ancho  el radio en un círculo; media anchura en un pasillo y en cada línea de un abanico
 * @param largo  hasta dónde llega un pasillo o un abanico desde su punto; en un círculo no se usa
 * @param nace   desde cuándo se ve
 * @param aviso  cuántos ticks avisa: el primero que pega es `nace + aviso`
 * @param pega   durante cuántos ticks pega
 */
public record Zona(int numero, Accion accion, Forma forma, double x, double y, double z, float rumbo, float ancho, float largo, long nace, int aviso, int pega) {
    public enum Forma {
        CIRCULO, PASILLO,
        /** Las líneas de un `Plumas`, todas en una sola zona. Pega un frente que las recorre hacia afuera. */
        ABANICO;

        public static Forma de(int cual) {
            return cual >= 0 && cual < values().length ? values()[cual] : CIRCULO;
        }
    }

    /** Las que puede haber a la vez. Ningún ataque pide más, y `PruebaAtaques` lo comprueba. */
    public static final int MAXIMO = 24;
    /** Cuánto más arriba o más abajo de ella todavía golpea. */
    public static final double ALTO = Tajo.ALTO;
    /** Lo que tarda en borrarse después de pegar. */
    public static final int APAGA = 4;

    public static Zona circulo(int numero, Accion accion, double x, double y, double z, double radio, long nace, int aviso, int pega) {
        return new Zona(numero, accion, Forma.CIRCULO, x, y, z, 0, (float) radio, 0, nace, aviso, pega);
    }

    public static Zona pasillo(int numero, Accion accion, double x, double y, double z, double rumbo, double medio, double largo, long nace, int aviso, int pega) {
        return new Zona(numero, accion, Forma.PASILLO, x, y, z, (float) rumbo, (float) medio, (float) largo, nace, aviso, pega);
    }

    /** La misma, un poco más ancha. */
    Zona conMargen(double cuanto) {
        return new Zona(numero, accion, forma, x, y, z, rumbo, (float) (ancho + cuanto), largo, nace, aviso, pega);
    }

    /** Si ese punto del mundo está sobre ella. El borde cuenta. */
    public boolean dentro(double px, double pz) {
        double dx = px - x, dz = pz - z;
        if (forma == Forma.CIRCULO) return dx * dx + dz * dz <= (double) ancho * ancho;
        if (forma == Forma.ABANICO) return Plumas.enLinea(dx, dz, rumbo, ancho, largo);
        double a = Math.toRadians(rumbo), ux = -Math.sin(a), uz = Math.cos(a);
        double avanza = dx * ux + dz * uz;
        return avanza >= 0 && avanza <= largo && Math.abs(dx * uz - dz * ux) <= ancho;
    }

    /** Si pega en ese tick, mire quien mire. */
    public boolean pegando(long ahora) {
        return ahora >= nace + aviso && ahora < nace + aviso + pega;
    }

    public boolean golpea(long ahora, double px, double py, double pz) {
        return pegando(ahora) && Math.abs(py - y) <= ALTO && dentro(px, pz) && (forma != Forma.ABANICO || Plumas.pasa(ahora - nace - aviso, Math.hypot(px - x, pz - z)));
    }

    /** Cuánto daña, antes de la armadura. */
    public float dano() {
        return switch (accion) {
            case GRAVEDAD -> Gravedad.DANO;
            case PLUMAS -> Plumas.DANO;
            case DANZA -> Danza.DANO;
            case METEORITOS -> Meteoritos.DANO;
            case SERAFINES -> Serafines.DANO;
            default -> Lluvia.DANO;
        };
    }

    /** Si ya se puede borrar. */
    public boolean termino(long ahora) {
        return ahora >= nace + aviso + pega + APAGA;
    }
}
