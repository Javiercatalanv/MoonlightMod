package moonlight.cielo.logica.dominio;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Una cara de una estructura que lleva un acabado propio, contada en los bloques de su plano. Viene de `assets/moonlight_cielo/dominios.txt`.
 * No sabe nada de Minecraft: aquí está el mapa y cómo se gira.
 */
public record Sitio(Zona zona, int x, int y, int z, int cara, String etiqueta, String bloque, Map<String, String> estado, String modelo) {
    /** Catedral de Vaelkor, ruinas del altar y santuario de Aelyra. */
    public enum Zona { V, R, A }

    /** Las caras, en el orden de Minecraft. `ENTERO` reemplaza el modelo y no una cara. */
    public static final List<String> CARAS = List.of("down", "up", "north", "south", "west", "east", "modelo");
    public static final int ENTERO = 6;
    /** De una cara de costado a la siguiente, girando a la derecha vista desde arriba. */
    private static final int[] DERECHA = {0, 1, 5, 4, 2, 3, 6};

    public static List<Sitio> leer(BufferedReader texto) throws IOException {
        var sitios = new ArrayList<Sitio>();
        for (String linea; (linea = texto.readLine()) != null;) {
            if (linea.isBlank() || linea.startsWith("#")) continue;
            var p = linea.trim().split(" ");
            int cara = p.length == 9 ? CARAS.indexOf(p[4].toLowerCase(Locale.ROOT)) : -1;
            if (cara < 0) throw new IOException("línea mal escrita: " + linea);
            var estado = new TreeMap<String, String>();
            if (!p[7].equals("-")) for (var uno : p[7].split(",")) estado.put(uno.substring(0, uno.indexOf('=')), uno.substring(uno.indexOf('=') + 1));
            sitios.add(new Sitio(Zona.valueOf(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]), cara, p[5], p[6], Map.copyOf(estado), p[8]));
        }
        return List.copyOf(sitios);
    }

    /** `x` y `z` después de tantos cuartos de vuelta a la derecha, igual que `BlockPos.rotate`. */
    public static int[] girar(int x, int z, int vueltas) {
        return switch (Math.floorMod(vueltas, 4)) {
            case 1 -> new int[] {-z, x};
            case 2 -> new int[] {-x, -z};
            case 3 -> new int[] {z, -x};
            default -> new int[] {x, z};
        };
    }

    public static int girarCara(int cara, int vueltas) {
        for (int n = Math.floorMod(vueltas, 4); n > 0; n--) cara = DERECHA[cara];
        return cara;
    }

    /** Cuántos cuartos de vuelta lleva el dibujo, que mira al norte, para quedar en esa cara. */
    public static int vueltas(int cara) {
        return switch (cara) {
            case 5 -> 1;
            case 3 -> 2;
            case 4 -> 3;
            default -> 0;
        };
    }
}
