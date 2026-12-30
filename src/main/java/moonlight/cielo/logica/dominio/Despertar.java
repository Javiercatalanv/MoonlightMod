package moonlight.cielo.logica.dominio;

/** Cómo se encienden los tronos antes de que aparezca su soberano. Las medidas son de ChatGPT, de `Despertar.json`. */
public final class Despertar {
    /** Ticks de servidor entre que se acepta la invocación y aparece el jefe. */
    public static final int DURA = 60;
    /** Lo que brillan las gemas sin nadie, y mientras arde la llama. */
    public static final double REPOSO = 0.15, EPILOGO = 0.08;
    /** Lo que tarda en volver a la calma cuando el jefe ya está de pie, y la llama en crecer. */
    public static final int BAJA = 30, CRECE = 40;

    private Despertar() {}

    /** Cuánto brilla un cubo que empieza a encenderse en `inicio`. Nunca menos que en reposo. */
    public static double fuerza(double tick, int inicio) {
        double q = Math.clamp((tick - inicio) / 8, 0, 1), d = tick - inicio - 8;
        return Math.max(REPOSO, q * q * (3 - 2 * q) * (0.66 + 0.34 * Math.exp(-d * d / 25)));
    }

    /** Al terminar, desde la fuerza final hasta la que le toque. */
    public static double apaga(double hace, int inicio, double hasta) {
        double k = Math.clamp(hace / BAJA, 0, 1);
        return fuerza(DURA, inicio) * (1 - k) + hasta * k;
    }
}
