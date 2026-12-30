import java.io.*;
import java.nio.file.*;
import java.util.*;
import moonlight.cielo.logica.Catedral;
import moonlight.cielo.logica.celestial.*;
import moonlight.cielo.logica.dominio.Sitio;
import moonlight.cielo.logica.dominio.Sitio.Zona;

/** El mapa de los acabados contra los planos que construyen cada estructura, en todas sus variantes. */
public class PruebaDominios {
    static void que(boolean cierto, String que) {
        if (!cierto) throw new AssertionError(que);
    }

    public static void main(String[] a) throws Exception {
        var base = Path.of("src/main/resources/assets/moonlight_cielo");
        List<Sitio> sitios;
        try (var texto = Files.newBufferedReader(base.resolve("dominios.txt"))) {
            sitios = Sitio.leer(texto);
        }
        que(sitios.size() == 546, "caras: " + sitios.size());
        var bloques = new HashSet<String>();
        var caras = new HashSet<String>();
        for (var s : sitios) {
            bloques.add(s.zona() + " " + s.x() + " " + s.y() + " " + s.z());
            que(caras.add(s.zona() + " " + s.x() + " " + s.y() + " " + s.z() + " " + s.cara()), "repetida: " + s);
            que(Files.exists(base.resolve("models/block/p5/" + s.modelo() + ".json")) && Files.exists(base.resolve("textures/block/p5/" + s.modelo() + ".png")), "falta " + s.modelo());
            que(s.cara() >= 2, "nada va en tapas: " + s);
        }
        que(bloques.size() == 448, "bloques: " + bloques.size());
        int miradas = 0;
        for (int variante = 0; variante < 64; variante++) {
            var plano = new Catedral(variante);
            for (var s : sitios) if (s.zona() == Zona.V) {
                var hay = plano.en(s.x(), s.y(), s.z());
                que(hay.name().equals(s.etiqueta()) && plano.corte(s.x(), s.y(), s.z(), hay) == 0, "catedral " + variante + ": " + s + " es " + hay);
                miradas++;
            }
        }
        for (int semilla = -500; semilla < 500; semilla++) {
            var plano = new PlanoRuinas(semilla);
            for (var s : sitios) if (s.zona() == Zona.R) {
                que(plano.que(s.x(), s.y(), s.z()).name().equals(s.etiqueta()), "ruinas " + semilla + ": " + s);
                miradas++;
            }
        }
        for (var s : sitios) if (s.zona() == Zona.A) que(PlanoSantuario.que(s.x(), s.y(), s.z()).name().equals(s.etiqueta()), "santuario: " + s);
        // Girar cuatro veces deja todo igual, y cada cara gira junto con su bloque.
        int[][] hacia = {{0, 0}, {0, 0}, {0, -1}, {0, 1}, {-1, 0}, {1, 0}};
        for (int cara = 2; cara < 6; cara++) for (int v = 0; v < 8; v++) {
            var p = Sitio.girar(hacia[cara][0], hacia[cara][1], v);
            que(Arrays.equals(p, hacia[Sitio.girarCara(cara, v)]), "cara " + cara + " con " + v);
            que(Sitio.girarCara(2, Sitio.vueltas(cara)) == cara, "el dibujo hacia " + cara);
        }
        que(Arrays.equals(Sitio.girar(3, 7, 1), new int[] {-7, 3}), "a la derecha, como Minecraft");
        for (var mala : List.of("V 1 2 3 north X y -", "V 1 2 3 abajo X y - m")) try {
            Sitio.leer(new BufferedReader(new StringReader(mala)));
            throw new AssertionError("aceptó: " + mala);
        } catch (IOException bien) {}
        System.out.println("Dominios: 546 caras en 448 bloques, " + miradas + " lugares comparados con sus planos. Bien.");
    }
}
