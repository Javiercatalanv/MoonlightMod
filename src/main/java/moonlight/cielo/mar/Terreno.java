package moonlight.cielo.mar;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import moonlight.cielo.logica.mar.Suelo;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;

/**
 * El terreno que va a salir en el Mar de la Luna, sin generarlo ni cargar nada. Preguntarle columna por columna al generador cuesta cien veces más.
 * La fórmula es la de `noise_settings/mar_lunar.json`: si una cambia, cambia la otra, y `SantuarioPrueba` compara las dos.
 */
public final class Terreno {
    private static final Map<RandomState, BlendedNoise> RUIDOS = Collections.synchronizedMap(new WeakHashMap<>());

    private Terreno() {}

    public static Suelo suelo(RandomState azar, int x0, int z0, int lado) {
        var ruido = RUIDOS.computeIfAbsent(azar, Terreno::buscar);
        return new Suelo((x, y, z) -> densidad(ruido.compute(new DensityFunction.SinglePointContext(x, y, z)), y), x0, z0, lado);
    }

    private static double densidad(double ruido, int y) {
        double abajo = Math.clamp((y - 4) / 28.0, 0, 1), arriba = Math.clamp((352 - y) / 256.0, 0, 1);
        return -0.234375 + abajo * (0.234375 - 23.4375 + arriba * (23.4375 - 0.16 + ruido));
    }

    /** El ruido de este mundo, ya con su semilla, sacado del generador. */
    private static BlendedNoise buscar(RandomState azar) {
        var hallado = new BlendedNoise[1];
        azar.router().finalDensity().mapAll(funcion -> {
            if (funcion instanceof BlendedNoise uno) hallado[0] = uno;
            return funcion;
        });
        if (hallado[0] == null) throw new IllegalStateException("el Mar de la Luna ya no usa el ruido de las islas");
        return hallado[0];
    }
}
