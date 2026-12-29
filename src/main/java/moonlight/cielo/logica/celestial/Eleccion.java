package moonlight.cielo.logica.celestial;

import java.util.ArrayList;
import java.util.List;

/** Qué ataque sigue. Solo mira la fase, las distancias y cuál fue el anterior. */
public final class Eleccion {
    /** Hasta dónde le sirve cada uno, en bloques. */
    public static final double TAJO = 13, GRAVEDAD = 6, LLUVIA = 40, PLUMAS = 26;
    /** Cuánto espera de más, acercándose, antes de repetir el mismo porque no puede otro. */
    public static final int REPETIR = 40;

    private Eleccion() {}

    /**
     * Los que puede lanzar ahora.
     *
     * @param presa    a cuánto está su blanco
     * @param piso     si el blanco está a su misma altura
     * @param cercana  a cuánto está la persona más próxima
     * @param ayudada  si quedan serafines o reflejos: entonces solo usa lo que se puede leer junto a ellos
     * @param reflejos si ya puede volver a llamar a los reflejos
     */
    public static List<Accion> posibles(int fase, double presa, boolean piso, double cercana, boolean ayudada, boolean reflejos) {
        var salen = new ArrayList<Accion>();
        if (presa <= TAJO && piso) salen.add(Accion.TAJO_CRECIENTE);
        if (presa <= LLUVIA) salen.add(Accion.LLUVIA_LUNAR);
        if (fase == 0 && cercana <= GRAVEDAD) salen.add(Accion.GRAVEDAD);
        // Los de la fase III van en el hito 4: hasta entonces, después de la II quedan el tajo y la lluvia.
        if (fase != 1 || ayudada) return salen;
        if (presa <= TAJO && piso) salen.add(Accion.DANZA);
        if (presa <= PLUMAS) salen.add(Accion.PLUMAS);
        if (presa <= LLUVIA) salen.add(Accion.METEORITOS);
        if (presa <= LLUVIA && reflejos) salen.add(Accion.REFLEJO_LUNAR);
        return salen;
    }

    /** Uno de ellos, o nada si todavía conviene esperar. `azar` va de 0 a 1 y `espera` son los ticks que lleva pudiendo atacar. */
    public static Accion elegir(List<Accion> posibles, Accion anterior, double azar, int espera) {
        if (posibles.isEmpty()) return null;
        var otros = new ArrayList<>(posibles);
        otros.remove(anterior);
        if (otros.isEmpty()) return espera >= REPETIR ? anterior : null;
        return otros.get(Math.min(otros.size() - 1, (int) (azar * otros.size())));
    }
}
