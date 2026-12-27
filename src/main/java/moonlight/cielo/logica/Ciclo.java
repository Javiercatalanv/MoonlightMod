package moonlight.cielo.logica;

/** En qué noche va el cometa. No depende de Minecraft, para poder probarlo solo. */
public record Ciclo(long inicio, int largo) {
    public static final int DIA = 24000;
    public static final int ANOCHECE = 13000;
    public static final int AMANECE = 23000;
    /** La Noche del Cometa: entre estas horas se parte y cae. */
    public static final int CAIDA_DESDE = 14500;
    public static final int CAIDA_HASTA = 18500;
    /** La primera noche, a esta hora se rompe el cielo y entra el cometa. */
    public static final int GRIETA = 13400;

    public static long dia(long tiempo) {
        return Math.floorDiv(tiempo, (long) DIA);
    }

    public static int hora(long tiempo) {
        return (int) Math.floorMod(tiempo, (long) DIA);
    }

    public static boolean esNoche(long tiempo) {
        int hora = hora(tiempo);
        return hora >= ANOCHECE && hora < AMANECE;
    }

    /** De 1 a `largo`. La última es la Noche del Cometa. */
    public int noche(long tiempo) {
        return (int) Math.floorMod(dia(tiempo) - inicio, (long) largo) + 1;
    }

    /** Cuál cometa es: 0 el primero, 1 el siguiente. */
    public long cometa(long tiempo) {
        return Math.floorDiv(dia(tiempo) - inicio, (long) largo);
    }

    public boolean cayendo(long tiempo) {
        int hora = hora(tiempo);
        return noche(tiempo) == largo && hora >= CAIDA_DESDE && hora < CAIDA_HASTA;
    }

    /** Segundos desde que se rompió el cielo; negativo si falta, o si no es la primera noche. */
    public static float grieta(int noche, float hora) {
        return noche == 1 ? (hora - GRIETA) / 20F : -1;
    }

    /** A qué hora cae cada fragmento, repartidos en la ventana. */
    public static int momento(int cual, int total) {
        return CAIDA_DESDE + (CAIDA_HASTA - CAIDA_DESDE) * cual / Math.max(1, total);
    }

    /** El inicio que hace que hoy sea esa noche. */
    public static long inicioPara(long tiempo, int noche) {
        return dia(tiempo) - (noche - 1);
    }
}
