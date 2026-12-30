package moonlight.cielo.logica.celestial;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Una supernova y lo que decidió para cada persona. A cada una se la juzga una sola vez, en el tick en que la alcanza la luz y donde está en
 * ese momento. Lo que haga después no cambia nada: ni entrar corriendo a la barrera, ni salir de ella, ni desconectarse y volver.
 */
public final class JuicioDeLuz {
    public enum Veredicto { PROTEGIDA, ALCANZADA, HERIDA }

    private final Map<UUID, Veredicto> decididas = new LinkedHashMap<>();
    private final Map<UUID, Integer> intentos = new HashMap<>();
    private float dano;

    /**
     * Mira a esa persona en este tick.
     *
     * @param t       tick de la supernova que ella está viendo
     * @param barrera si está puesta
     * @return si hay que hacerle daño ahora: sigue siendo verdadero cada tick hasta que se avise con `hirio`
     */
    public boolean mira(UUID quien, int t, double x, double y, double z, boolean barrera) {
        var ya = decididas.get(quien);
        if (ya == null) {
            if (!UltimaOrden.alcanza(t, x, z)) return false;
            decididas.put(quien, ya = barrera && UltimaOrden.protege(x, y, z) ? Veredicto.PROTEGIDA : Veredicto.ALCANZADA);
        }
        if (ya != Veredicto.ALCANZADA) return false;
        intentos.merge(quien, 1, Integer::sum);
        return true;
    }

    /** El golpe entró, y le quitó eso de verdad. Con esa persona no hay nada más que hacer. */
    public void hirio(UUID quien, float cuanto) {
        if (decididas.replace(quien, Veredicto.ALCANZADA, Veredicto.HERIDA)) dano += Math.max(0, cuanto);
    }

    public Veredicto de(UUID quien) {
        return decididas.get(quien);
    }

    public int cuantas(Veredicto cual) {
        return (int) decididas.values().stream().filter(v -> v == cual).count();
    }

    /** Cuántas veces se intentó herir a alguien. Más que heridas quiere decir que Minecraft rechazó alguno por la inmunidad de un golpe anterior. */
    public int intentos() {
        return intentos.values().stream().mapToInt(n -> n).sum();
    }

    public float dano() {
        return dano;
    }

    public String resumen() {
        return String.format(java.util.Locale.ROOT, "%d juzgadas: %d protegidas, %d heridas, %d sin efecto; %d intentos, %.1f de daño",
            decididas.size(), cuantas(Veredicto.PROTEGIDA), cuantas(Veredicto.HERIDA), cuantas(Veredicto.ALCANZADA), intentos(), dano);
    }
}
