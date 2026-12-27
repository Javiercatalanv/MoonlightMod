package moonlight.cielo.logica;

/** Cuánto ayuda la luna: nada en luna nueva, todo en luna llena. */
public final class Luna {
    public static final float MAXIMO = 0.20F;
    public static final float MAXIMO_ARMADURA = 0.10F;

    private Luna() {}

    /** `brillo` es el de Minecraft: 0 en luna nueva y 1 en luna llena. */
    public static float mejora(float brillo) {
        return MAXIMO * limitar(brillo);
    }

    public static float proteccion(float brillo) {
        return MAXIMO_ARMADURA * limitar(brillo);
    }

    private static float limitar(float brillo) {
        return Math.clamp(brillo, 0F, 1F);
    }
}
