package moonlight.cielo.logica.dominio;

import java.util.Map;

/**
 * Los siete acabados del santuario que se pueden llevar puestos en su bloque. El nombre es el de su dibujo, y es lo que se guarda: no cambiarlos.
 */
public enum Acabado {
    PERLA_LISA("moonlight_cielo:marmol_pulido"), PERLA("moonlight_cielo:marmol_pulido"), ORO_LISO("moonlight_cielo:oro_divino"), NACAR("moonlight_cielo:oro_divino"),
    LUMINARIA("moonlight_cielo:luminaria_celestial"), CRISTAL("minecraft:sea_lantern"), CADENA("minecraft:chain");

    /** El único bloque que puede llevarlo. */
    public final String bloque;
    public final String nombre = name().toLowerCase(java.util.Locale.ROOT);

    Acabado(String bloque) {
        this.bloque = bloque;
    }

    /** Lo que se le pide al bloque para que se vea. Una cadena acostada o mojada se ve como siempre. */
    public Map<String, String> estado() {
        return this == CADENA ? Map.of("axis", "y", "waterlogged", "false") : Map.of();
    }

    /** La cadena cambia entera. Los demás, solo la cara de adelante. */
    public boolean entero() {
        return this == CADENA;
    }

    /** El de ese nombre, o nulo. */
    public static Acabado de(String nombre) {
        for (var uno : values()) if (uno.nombre.equals(nombre)) return uno;
        return null;
    }
}
