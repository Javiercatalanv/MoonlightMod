import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Eleccion;
import moonlight.cielo.logica.celestial.Gravedad;
import moonlight.cielo.logica.celestial.Lluvia;
import moonlight.cielo.logica.celestial.Tajo;
import moonlight.cielo.logica.celestial.Zona;

/**
 * Los ataques de Aelyra sin Minecraft. No tiene números propios: usa las mismas clases que el servidor para pegar y el
 * cliente para dibujar, así que lo que aquí se esquiva es lo que se esquiva en el juego.
 *
 * Cada persona reacciona 9 ticks después de que aparece el aviso (0,3 s de reacción y 150 ms de conexión) y CAMINA, sin
 * correr, saltar ni usar escudo.
 */
final class PruebaAtaques {
    private static final double CAMINA = 4.317 / 20, BORDE = 47, HOLGURA = 0.4;
    private static int hechas;

    private static void que(boolean cumple, String cual) {
        if (!cumple) throw new AssertionError(cual);
        hechas++;
    }

    /** Lo que nace en ese tick de la acción, como en `Aelyra`. */
    private interface Ataque {
        List<Zona> nacen(int t, List<double[]> personas, Random azar);
    }

    private static final Ataque LLUVIA = (t, personas, azar) -> {
        for (int n = 0; n < Lluvia.OLEADAS; n++) if (Lluvia.sale(n) == t) return Lluvia.oleada(n * 100, t, personas, 0, 0, BORDE, azar);
        return List.of();
    };
    private static final Ataque GRAVEDAD = (t, personas, azar) -> t == 0 ? List.of(Gravedad.estallido(0, 0, 0, 0, 0)) : List.of();

    private static final double[][] RUMBOS = new double[25][2];
    static {
        for (int k = 0; k < 24; k++) RUMBOS[k + 1] = new double[] {Math.sin(k * Math.PI / 12), Math.cos(k * Math.PI / 12)};
    }

    private static double[] mueve(double x, double z, double[] va, boolean tira, int t) {
        x += va[0] * CAMINA;
        z += va[1] * CAMINA;
        if (tira) {
            var lleva = Gravedad.tiron(t, x, z);
            x += lleva[0];
            z += lleva[1];
        }
        return new double[] {x, 0, z};
    }

    /** Cuántas personas reciben algún golpe. `reaccion` negativa: se quedan quietas. */
    private static int golpeadas(Ataque ataque, List<double[]> personas, boolean tira, int reaccion, int dura, Random azar) {
        var zonas = new ArrayList<Zona>();
        var tocadas = new HashSet<Integer>();
        var va = new double[personas.size()][2];
        for (int t = 0; t < dura; t++) {
            int ahora = t;
            zonas.removeIf(z -> z.termino(ahora));
            zonas.addAll(ataque.nacen(t, personas, azar));
            que(zonas.size() <= Zona.MAXIMO, "hay " + zonas.size() + " zonas a la vez con " + personas.size() + " personas");
            for (int n = 0; n < personas.size(); n++) {
                var p = personas.get(n);
                var sabe = zonas.stream().filter(z -> reaccion >= 0 && z.nace() + reaccion <= ahora).toList();
                if (!sabe.isEmpty()) va[n] = mejor(p, va[n], sabe, tira, t);
                p = mueve(p[0], p[2], va[n], tira, t);
                personas.set(n, p);
                for (var z : zonas) if (z.golpea(t, p[0], 0, p[2])) tocadas.add(n);
            }
        }
        return tocadas.size();
    }

    /** Hacia dónde caminar: prueba 24 rumbos, seguir igual y quedarse quieta, y ve qué le pegaría. */
    private static double[] mejor(double[] p, double[] iba, List<Zona> sabe, boolean tira, int t) {
        double menos = Double.MAX_VALUE;
        double[] gana = iba;
        for (int d = -1; d < RUMBOS.length; d++) {
            var va = d < 0 ? iba : RUMBOS[d];
            double pena = va[0] == 0 && va[1] == 0 ? 0 : 0.01, x = p[0], z = p[2];
            int mira = tira ? 75 : 45;
            for (int k = 1; k <= mira && pena < menos; k++) {
                var q = mueve(x, z, tira || k <= 26 ? va : RUMBOS[0], tira, t + k);
                x = q[0];
                z = q[2];
                if (Math.hypot(x, z) > BORDE + 2) pena += 3;
                for (var zona : sabe) {
                    if (!zona.pegando(t + k) && !zona.pegando(t + k + 1)) continue;
                    if (zona.dentro(x, z)) pena += 100.0 / k;
                    // Nadie calcula al milímetro: busca salir con un poco de espacio.
                    else for (int b = 0; b < 4; b++) if (zona.dentro(x + (b < 2 ? HOLGURA * (2 * b - 1) : 0), z + (b < 2 ? 0 : HOLGURA * (2 * b - 5)))) pena += 20.0 / k;
                }
            }
            if (pena < menos) {
                menos = pena;
                gana = va;
            }
        }
        return gana;
    }

    private static List<double[]> gente(int cuanta, boolean juntas, double hasta, Random azar) {
        var salen = new ArrayList<double[]>();
        double a0 = azar.nextDouble() * 2 * Math.PI;
        for (int n = 0; n < cuanta; n++) {
            double a = juntas ? a0 + azar.nextDouble() * 0.7 - 0.35 : azar.nextDouble() * 2 * Math.PI, r = 1.5 + azar.nextDouble() * (hasta - 1.5);
            salen.add(new double[] {r * Math.sin(a), 0, r * Math.cos(a)});
        }
        return salen;
    }

    private static void medir(String nombre, Ataque ataque, boolean tira, int dura, int veces) {
        for (int reaccion : new int[] {9, 14, 18, -1}) {
            var fila = new StringBuilder();
            for (int cuanta : new int[] {1, 4, 8}) {
                int golpes = 0, todas = 0;
                for (int n = 0; n < veces / cuanta + 1; n++) {
                    var azar = new Random(n * 31L + cuanta);
                    golpes += golpeadas(ataque, gente(cuanta, cuanta == 4, 20, azar), tira, reaccion, dura, azar);
                    todas += cuanta;
                }
                fila.append(String.format("   %d: %5.1f %%", cuanta, 100.0 * golpes / todas));
                if (reaccion == 9) que(golpes == 0, nombre + " le pega a " + golpes + " de " + todas + " que caminan, de a " + cuanta);
            }
            System.out.println(nombre + (reaccion < 0 ? " quietas      " : " reacción " + reaccion + (reaccion < 10 ? "   " : "  ")) + fila);
        }
    }

    public static void main(String[] nada) {
        // La zona: bordes y ventana exacta.
        var c = Zona.circulo(1, Accion.LLUVIA_LUNAR, 10, 128, -4, 2.5, 1000, 26, 2);
        que(c.dentro(12.5, -4) && !c.dentro(12.51, -4) && c.dentro(10, -4), "el borde del círculo");
        que(!c.golpea(1025, 10, 128, -4) && c.golpea(1026, 10, 128, -4) && c.golpea(1027, 10, 128, -4) && !c.golpea(1028, 10, 128, -4), "la ventana del círculo");
        que(c.golpea(1026, 10, 131, -4) && !c.golpea(1026, 10, 131.1, -4) && !c.termino(1031) && c.termino(1032), "la altura del círculo y cuándo se borra");
        for (double rumbo : new double[] {0, 37, 90, -135, 180}) {
            var p = Zona.pasillo(2, Accion.TAJO_CRECIENTE, 3, 0, 7, rumbo, 1.5, 14, 0, 20, 4);
            double a = Math.toRadians(rumbo);
            for (double l = -2; l <= 16; l += 0.37) for (double b = -3; b <= 3; b += 0.29) {
                double x = 3 - Math.sin(a) * l + Math.cos(a) * b, z = 7 + Math.cos(a) * l + Math.sin(a) * b;
                que(p.dentro(x, z) == (l >= 0 && l <= 14 && Math.abs(b) <= 1.5), "el pasillo a " + rumbo + " en " + l + ", " + b);
            }
            que(Math.abs(Tajo.rumbo(-Math.sin(a), Math.cos(a)) - Tajo.diferencia(rumbo, 0)) < 1e-6 || Math.abs(rumbo) == 180, "el rumbo del pasillo es el del tajo");
        }

        // La lluvia: nunca pasa del máximo, nadie se queda sin su círculo y siempre se puede pasar entre dos.
        for (int semilla = 0; semilla < 400; semilla++) for (int cuanta = 1; cuanta <= 12; cuanta++) {
            var azar = new Random(semilla * 100L + cuanta);
            var personas = gente(cuanta, semilla % 3 == 0, 45, azar);
            var zonas = Lluvia.oleada(50, 0, personas, 0, 0, BORDE, new Random(semilla));
            que(zonas.equals(Lluvia.oleada(50, 0, personas, 0, 0, BORDE, new Random(semilla))), "la misma semilla no da lo mismo");
            que(zonas.size() <= Lluvia.POR_OLEADA, "una oleada de " + zonas.size());
            for (int a = 0; a < zonas.size(); a++) {
                que(zonas.get(a).numero() == 50 + a, "los números no siguen");
                for (int b = 0; b < a; b++) que(Math.hypot(zonas.get(a).x() - zonas.get(b).x(), zonas.get(a).z() - zonas.get(b).z()) >= Lluvia.SEPARA, "dos círculos pegados");
            }
            if (cuanta <= Lluvia.SOBRE_PERSONAS) for (var p : personas) {
                que(zonas.stream().anyMatch(z -> Math.hypot(z.x() - p[0], z.z() - p[2]) < Lluvia.SEPARA), "alguien quedó sin su círculo");
            }
        }
        que(Lluvia.sale(Lluvia.OLEADAS - 1) == Accion.LLUVIA_LUNAR.ejecuta, "la última oleada cae cuando termina de ejecutarse");

        // La gravedad: siempre se le gana caminando, y no tira fuera de su tiempo ni de su alcance.
        que(Gravedad.FUERZA < CAMINA * 0.6, "la gravedad se lleva a quien camina");
        for (int t = 0; t <= Accion.GRAVEDAD.dura(); t++) {
            var lleva = Gravedad.tiron(t, 3, -4);
            que((lleva[0] != 0) == (t > 30 && t <= 70) && lleva[0] <= 0 && lleva[1] >= 0, "cuándo tira la gravedad");
            que(Math.hypot(lleva[0], lleva[1]) < 0.1001 && Gravedad.tiron(t, 18.1, 0)[0] == 0 && Gravedad.tiron(t, 0.1, 0)[0] == 0, "cuánto tira la gravedad");
        }
        var estalla = Gravedad.estallido(9, 500, 0, 0, 0);
        que(!estalla.pegando(569) && estalla.pegando(570) && estalla.pegando(571) && !estalla.pegando(572), "cuándo estalla la gravedad");

        // La elección.
        que(Eleccion.posibles(0, 5, true, 5).equals(List.of(Accion.TAJO_CRECIENTE, Accion.LLUVIA_LUNAR, Accion.GRAVEDAD)), "de cerca puede los tres");
        que(Eleccion.posibles(0, 20, true, 20).equals(List.of(Accion.LLUVIA_LUNAR)), "de lejos solo la lluvia");
        que(!Eleccion.posibles(1, 5, true, 5).contains(Accion.GRAVEDAD), "la gravedad es de la fase I");
        que(!Eleccion.posibles(0, 5, false, 9).contains(Accion.TAJO_CRECIENTE), "el tajo no llega a otro piso");
        que(Eleccion.elegir(List.of(Accion.LLUVIA_LUNAR), Accion.LLUVIA_LUNAR, 0, 0) == null, "repite sin esperar");
        que(Eleccion.elegir(List.of(Accion.LLUVIA_LUNAR), Accion.LLUVIA_LUNAR, 0, Eleccion.REPETIR) == Accion.LLUVIA_LUNAR, "no se queda sin atacar");
        var azar = new Random(1);
        Accion antes = null;
        Set<Accion> vistas = new HashSet<>();
        for (int n = 0; n < 200; n++) {
            var sigue = Eleccion.elegir(Eleccion.posibles(0, 4, true, 4), antes, azar.nextDouble(), 0);
            que(sigue != null && sigue != antes, "repitió " + sigue);
            vistas.add(antes = sigue);
        }
        que(vistas.size() == 3, "no usa los tres");

        int veces = nada.length > 0 ? Integer.parseInt(nada[0]) : 1500;
        medir("LLUVIA  ", LLUVIA, false, Accion.LLUVIA_LUNAR.dura(), veces);
        medir("GRAVEDAD", GRAVEDAD, true, Accion.GRAVEDAD.dura(), veces);
        System.out.println(hechas + " comprobaciones de los ataques pasaron");
    }
}
