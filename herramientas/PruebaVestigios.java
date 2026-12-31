import java.util.*;
import moonlight.cielo.logica.mar.*;

/** Los dos selectores aprobados, el reparto de la densidad y la búsqueda de suelo. */
public class PruebaVestigios {
    static void que(boolean cierto, String que) {
        if (!cierto) throw new AssertionError(que);
    }

    public static void main(String[] a) {
        // Las muestras que mandó ChatGPT, con las mismas semillas.
        var familias = new TreeMap<String, Integer>();
        var combinaciones = new TreeSet<String>();
        for (int x = -160; x < 160; x++) for (int z = -160; z < 160; z++) {
            var e = SelectorVestigios.elegir(23519L, x, z);
            que(e.equals(SelectorVestigios.elegir(23519L, x, z)), "siempre lo mismo");
            familias.merge(e.ruta().replaceAll("vestigios/([a-z]+).*", "$1"), 1, Integer::sum);
            combinaciones.add(e.ruta() + e.cuartos());
        }
        que(familias.equals(Map.of("campamento", 32714, "jardin", 30746, "observatorio", 19447, "puesto", 14412, "templo", 5081)), "familias " + familias);
        que(combinaciones.size() == 60, "combinaciones " + combinaciones.size());
        int huellas = 0;
        var chicas = new TreeSet<String>();
        for (int x = -160; x < 160; x++) for (int z = -160; z < 160; z++) {
            que(SelectorHuellas.proponer(319L, x, z, true, 1).isEmpty(), "reservado no propone");
            var p = SelectorHuellas.proponer(319L, x, z, false, 9);
            if (p.isEmpty()) continue;
            huellas++;
            var h = p.get();
            chicas.add(h.ruta() + h.giro());
            que(h.x() >= 2 && h.z() >= 2 && h.x() + h.ancho() <= 14 && h.z() + h.fondo() <= 14, "cabe en su trozo: " + h);
        }
        que(huellas == 11338 && chicas.size() == 72, "huellas " + huellas + " y " + chicas.size());
        // La ruina pequeña y los vestigios juntos no pasan de lo que había.
        int ruinas = 0, n = 400;
        for (int x = -n; x < n; x++) for (int z = -n; z < n; z++) {
            var r = Reparto.ruina(77L, x, z);
            if (r == null) continue;
            ruinas++;
            que(r[0] >> 4 == x && r[1] >> 4 == z, "la ruina queda en su trozo");
            que(Reparto.cercaDeRuina(77L, r[0] - 3, r[1] - 3, r[0] + 3, r[1] + 3, 0) && Reparto.cercaDeRuina(77L, r[0] + 20, r[1], r[0] + 30, r[1] + 4, 16), "se ve desde el lado");
        }
        double total = ruinas / (4.0 * n * n) + 1.0 / (Reparto.CUADRO * Reparto.CUADRO);
        que(total < 1 / 25.5 && total > 1 / 27.0, "una de cada " + 1 / total);
        // El suelo: una losa plana, una con escalón, un hueco debajo y el borde de la isla.
        var plano = new Suelo((x, y, z) -> 60 - y, 0, 0, 32);
        que(plano.alto(5, 7) == 60 && plano.apoya(4, 4, 21, 21, 1, 2) == 60 && plano.apoya(1, 4, 9, 9, 1, 2) < 0, "plano: " + plano.alto(5, 7));
        var escalon = new Suelo((x, y, z) -> (x < 16 ? 60 : 64) - y, 0, 0, 32);
        que(escalon.apoya(2, 2, 5, 5, 1, 0) == 60 && escalon.apoya(12, 2, 9, 9, 1, 0) < 0, "escalón");
        var borde = new Suelo((x, y, z) -> x < 24 ? 60 - y : -400, 0, 0, 32);
        que(borde.alto(31, 3) == -1 && borde.apoya(12, 2, 9, 9, 1, 2) < 0, "borde");
        var hueca = new Suelo((x, y, z) -> y == 60 ? 1 : -4, 0, 0, 32);
        que(hueca.apoya(4, 4, 5, 5, 2, 0) < 0, "sin macizo abajo");
        System.out.println("Vestigios: " + familias + ", 60 combinaciones; " + huellas + " huellas, 72 combinaciones; una ruina o vestigio cada " + String.format("%.1f", 1 / total) + " trozos. Bien.");
    }
}
