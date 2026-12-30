import java.io.*;
import java.nio.file.*;
import java.util.*;
import moonlight.cielo.logica.Catedral;
import moonlight.cielo.logica.celestial.*;
import moonlight.cielo.logica.dominio.Despertar;
import moonlight.cielo.logica.dominio.Sitio;
import moonlight.cielo.logica.dominio.Sitio.Zona;

/** El mapa de los acabados contra los planos que construyen cada estructura, en todas sus variantes. */
public class PruebaDominios {
    static void que(boolean cierto, String que) {
        if (!cierto) throw new AssertionError(que);
    }

    /** Los dos tronos aprobados: que quepan donde van, y que el despertar termine a tiempo. */
    static void tronos(Path base) throws Exception {
        for (var cual : List.of("vaelkor", "aelyra")) {
            int caras = 0, gemas = 0, primera = 99, ultima = 0;
            for (var linea : Files.readAllLines(base.resolve("tronos/" + cual + ".txt"))) {
                if (linea.startsWith("#") || linea.startsWith("llama")) continue;
                var p = linea.split(" ");
                que(p.length == 12, cual + ": " + linea);
                float[] c = new float[6];
                for (int n = 0; n < 6; n++) c[n] = Float.parseFloat(p[n]);
                que(c[0] >= -56 && c[3] <= 56 && c[1] >= 0 && c[4] <= 144 && c[2] >= -38 && c[5] <= 24, cual + " se sale: " + linea);
                for (int n = 7; n < 11; n++) que(Float.parseFloat(p[n]) >= 0 && Float.parseFloat(p[n]) <= 1, cual + " textura: " + linea);
                int inicio = Integer.parseInt(p[11]);
                caras++;
                if (inicio < 0) continue;
                gemas++;
                primera = Math.min(primera, inicio);
                ultima = Math.max(ultima, inicio);
            }
            que(caras > 2000 && gemas > 300 && primera <= 8 && ultima + 8 <= Despertar.DURA, cual + ": " + caras + " caras, " + gemas + " gemas, de " + primera + " a " + ultima);
            for (double t = 0; t <= Despertar.DURA; t += 0.25) for (int i = primera; i <= ultima; i++) {
                double f = Despertar.fuerza(t, i);
                que(f >= Despertar.REPOSO && f <= 1, "fuerza " + f);
            }
            que(Despertar.fuerza(Despertar.DURA, ultima) >= 0.66 && Math.abs(Despertar.apaga(Despertar.BAJA, ultima, 0.08) - 0.08) < 1e-9, "llega encendido y vuelve a la calma");
        }
        for (int variante = 0; variante < 64; variante++) {
            var plano = new Catedral(variante);
            for (int x = -3; x <= 3; x++) for (int y = 0; y < 9; y++) for (int z = -2; z <= 1; z++) {
                var hay = plano.en(x, Catedral.TRONO_Y + y, Catedral.TRONO_Z + z);
                que(hay == (x == 0 && y == 0 && z == 0 ? Catedral.Que.TRONO : Catedral.Que.AIRE), "en el lugar del trono hay " + hay);
            }
        }
        que(PlanoSantuario.que(0, PlanoSantuario.TRONO_Y, PlanoSantuario.TRONO_Z) == PlanoSantuario.Que.TRONO, "el lugar del trono de Aelyra");
        for (int x = -3; x <= 3; x++) for (int y = 3; y < 12; y++) for (int z = -46; z <= -43; z++) {
            var hay = PlanoSantuario.que(x, y, z);
            que(hay == PlanoSantuario.Que.TRONO || hay == PlanoSantuario.Que.CLARIDAD || hay == PlanoSantuario.Que.AIRE, "silla doble en " + x + " " + y + " " + z + ": " + hay);
        }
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
        tronos(base);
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
