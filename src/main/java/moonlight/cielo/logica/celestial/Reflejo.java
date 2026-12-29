package moonlight.cielo.logica.celestial;

/** El reflejo lunar: copias de agua de quienes pelean. Aquí sus números y sus tiempos. */
public final class Reflejo {
    public static final int MAXIMO = 4;
    public static final float VIDA = 20, DANO = 6;
    /** A cuánto de la persona se forma el charco. */
    public static final double LEJOS = 4;
    /** Hasta dónde pega. */
    public static final double ALCANCE = 2.5;
    /** El charco avisa, la copia sale, pelea y se deshace. */
    public static final int CHARCO = Accion.REFLEJO_LUNAR.aviso, SURGE = Accion.REFLEJO_LUNAR.ejecuta, VIVE = 500, DESHACE = 10;
    /** Levanta el brazo, pega, y espera hasta completar el ciclo. */
    public static final int LEVANTA = 14, BAJA = 10, CICLO = 40;
    /** Lo que espera Aelyra desde que se fue la última copia. */
    public static final int DESCANSO = 900;

    public enum Momento { CHARCO, SURGE, BUSCA, GOLPEA, DESHACE;
        public static Momento de(int cual) {
            return cual >= 0 && cual < values().length ? values()[cual] : BUSCA;
        }
    }

    private Reflejo() {}
}
