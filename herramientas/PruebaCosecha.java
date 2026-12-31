import java.util.*;
import moonlight.cielo.logica.celestial.*;
import moonlight.cielo.logica.celestial.PlanoSantuario.Que;

/** Sacar todo lo que se puede del santuario, y mirar que nadie quede encerrado, que nadie caiga y que se alcance lo prometido. */
public class PruebaCosecha {
    static void que(boolean cierto, String que) {
        if (!cierto) throw new AssertionError(que);
    }

    record P(int x, int y, int z) {}

    static final Set<P> FUERA = new HashSet<>();

    static boolean sigue(int x, int y, int z) {
        return PlanoSantuario.que(x, y, z) != Que.AIRE && !FUERA.contains(new P(x, y, z));
    }

    static boolean macizo(int x, int y, int z) {
        return sigue(x, y, z) && PlanoSantuario.que(x, y, z) != Que.CLARIDAD;
    }

    static boolean cabe(int x, int y, int z) {
        return !macizo(x, y, z) && !macizo(x, y + 1, z);
    }

    static boolean parado(int x, int y, int z) {
        return cabe(x, y, z) && macizo(x, y - 1, z);
    }

    public static void main(String[] a) {
        int r = PlanoSantuario.RADIO;
        // De afuera hacia adentro y de arriba hacia abajo, hasta que no quede nada que sacar.
        var cuenta = new TreeMap<String, Integer>();
        boolean sigue = true;
        while (sigue) {
            sigue = false;
            for (int y = PlanoSantuario.ARRIBA; y >= -4; y--) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                if (FUERA.contains(new P(x, y, z)) || !Cosecha.permite(x, y, z, PruebaCosecha::sigue)) continue;
                FUERA.add(new P(x, y, z));
                cuenta.merge(PlanoSantuario.que(x, y, z) + (y < 0 ? " piso" : ""), 1, Integer::sum);
                sigue = true;
            }
        }
        // El piso de abajo está entero salvo en las ventanas, y ahí hay fondo.
        int huecos = 0;
        for (var p : FUERA) if (p.y < -1) {
            huecos++;
            que(Arrays.stream(Cosecha.VENTANAS).anyMatch(v -> v[1] == p.z && Math.abs(v[0] - p.x) <= 1), "se abrió " + p);
        }
        que(huecos == Cosecha.VENTANAS.length * 3, "celdas bajo el piso: " + huecos);
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (PlanoSantuario.que(x, -1, z) != Que.AIRE) {
            int fondo = -1;
            while (fondo >= -5 && !macizo(x, fondo, z)) fondo--;
            que(fondo >= -4, "se cae por " + x + " " + z);
            if (Cosecha.vetado(x, z)) for (int y = -4; y <= PlanoSantuario.ARRIBA; y++) que(!FUERA.contains(new P(x, y, z)), "tocó lo protegido en " + x + " " + y + " " + z);
        }
        // Desde cualquier lugar donde se pueda estar parado cerca del piso se llega caminando a tocar el altar, subiendo de a un bloque.
        var llegan = new HashSet<P>();
        var cola = new ArrayDeque<P>();
        var salida = new P(0, 0, -29);
        que(parado(0, 0, 38) && parado(salida.x, salida.y, salida.z), "la llegada y el altar");
        llegan.add(salida);
        cola.add(salida);
        while (!cola.isEmpty()) {
            var p = cola.poll();
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int dy = -1; dy <= 3; dy++) {
                // Al revés: de dónde se puede venir. Se baja hasta tres y se sube uno.
                var q = new P(p.x + d[0], p.y + dy, p.z + d[1]);
                if (llegan.contains(q) || !parado(q.x, q.y, q.z)) continue;
                boolean pasa = dy < 0 ? cabe(q.x, q.y + 1, q.z) : java.util.stream.IntStream.rangeClosed(0, dy).allMatch(k -> cabe(p.x, p.y + k, p.z));
                if (pasa && llegan.add(q)) cola.add(q);
            }
        }
        int paradas = 0;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) for (int y = -3; y <= 1; y++) if (Math.hypot(x, z) <= r && parado(x, y, z)) {
            // Encima del altar o del trono no se queda nadie encerrado: se baja.
            paradas++;
            que(llegan.contains(new P(x, y, z)), "encerrado en " + x + " " + y + " " + z);
        }
        FUERA.clear();
        // Las ventanas, en cualquier otro orden: nunca antes de tiempo.
        for (var v : Cosecha.VENTANAS) {
            int d = -Integer.signum(v[0]);
            que(!Cosecha.permite(v[0], -3, v[1], PruebaCosecha::sigue) && !Cosecha.permite(v[0], -1, v[1], PruebaCosecha::sigue) && !Cosecha.permite(v[0] + d, -1, v[1], PruebaCosecha::sigue), "ventana cerrada");
            que(!Cosecha.permite(v[0] + 3 * d, -1, v[1], PruebaCosecha::sigue) && !Cosecha.permite(v[0], -4, v[1], PruebaCosecha::sigue), "escalón y fondo");
            int sacados = 0;
            for (boolean algo = true; algo;) {
                algo = false;
                for (int y = -1; y >= -4; y--) for (int k = 0; k <= 2; k++) if (sigue(v[0] + k * d, y, v[1]) && Cosecha.permite(v[0] + k * d, y, v[1], PruebaCosecha::sigue)) {
                    FUERA.add(new P(v[0] + k * d, y, v[1]));
                    sacados++;
                    algo = true;
                }
            }
            que(sacados == 6 && !sigue(v[0], -3, v[1]) && sigue(v[0], -4, v[1]) && PlanoSantuario.que(v[0], -3, v[1]) == Que.ROCA, "ventana: " + sacados);
            for (int k = 3; k >= 0; k--) que(parado(v[0] + k * d, k - 3, v[1]), "se baja de a uno en " + k);
        }
        FUERA.clear();
        alcanzar();
        System.out.println("Cosecha: " + cuenta.values().stream().mapToInt(i -> i).sum() + " bloques " + cuenta + "; " + paradas + " lugares de pie, todos con salida. Bien.");
    }

    /** Hasta dónde se sube con un pico, sin poner nada: tallando escalones en lo permitido, sin comerse los que se usan. */
    static void alcanzar() {
        var previo = new HashMap<P, P>();
        var cola = new PriorityQueue<Object[]>(Comparator.comparingInt(o -> (int) o[0]));
        var costo = new HashMap<P, Integer>();
        var inicio = new P(0, 0, 30);
        costo.put(inicio, 0);
        cola.add(new Object[] {0, inicio});
        while (!cola.isEmpty()) {
            var uno = cola.poll();
            var p = (P) uno[1];
            if ((int) uno[0] > costo.get(p)) continue;
            // Lo que ya usa este camino: ni se saca un apoyo ni se apoya en algo sacado.
            var apoyos = new HashSet<P>();
            var saca = new HashSet<P>();
            for (P q = p, antes = previo.get(p); ; q = antes, antes = previo.get(q)) {
                apoyos.add(new P(q.x, q.y - 1, q.z));
                saca.add(q);
                saca.add(new P(q.x, q.y + 1, q.z));
                if (antes == null) break;
                if (q.y > antes.y) saca.add(new P(antes.x, antes.y + 2, antes.z));
            }
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int dy = 1; dy >= -1; dy--) {
                var q = new P(p.x + d[0], p.y + dy, p.z + d[1]);
                var apoyo = new P(q.x, q.y - 1, q.z);
                if (!macizo(apoyo.x, apoyo.y, apoyo.z) || saca.contains(apoyo)) continue;
                var limpiar = new ArrayList<>(List.of(q, new P(q.x, q.y + 1, q.z)));
                if (dy > 0) limpiar.add(new P(p.x, p.y + 2, p.z));
                if (dy < 0) limpiar.add(new P(q.x, q.y + 2, q.z));
                int cuesta = 1;
                boolean puede = true;
                for (var c : limpiar) if (macizo(c.x, c.y, c.z)) {
                    puede &= Cosecha.permite(c.x, c.y, c.z, PruebaCosecha::sigue) && !apoyos.contains(c) && !c.equals(apoyo);
                    cuesta += 3;
                }
                int nuevo = (int) uno[0] + cuesta;
                if (!puede || nuevo >= costo.getOrDefault(q, Integer.MAX_VALUE)) continue;
                costo.put(q, nuevo);
                previo.put(q, p);
                cola.add(new Object[] {nuevo, q});
            }
        }
        var bien = new TreeMap<Integer, int[]>();
        try (var texto = java.nio.file.Files.newBufferedReader(java.nio.file.Path.of("src/main/resources/assets/moonlight_cielo/dominios.txt"))) {
            for (var s : moonlight.cielo.logica.dominio.Sitio.leer(texto)) if (s.zona() == moonlight.cielo.logica.dominio.Sitio.Zona.A) {
                boolean alcanza = costo.keySet().stream().anyMatch(p -> {
                    double dx = Math.max(0, Math.abs(p.x - s.x()) - 0.5), dz = Math.max(0, Math.abs(p.z - s.z()) - 0.5), dy = Math.max(Math.max(s.y() - (p.y + 1.62), p.y + 1.62 - s.y() - 1), 0);
                    return dx * dx + dy * dy + dz * dz < 4.5 * 4.5;
                });
                var c = bien.computeIfAbsent(s.y(), k -> new int[2]);
                c[alcanza ? 0 : 1]++;
            }
        } catch (java.io.IOException problema) {
            throw new AssertionError(problema);
        }
        int si = 0, no = 0;
        var filas = new StringBuilder();
        for (var e : bien.entrySet()) {
            si += e.getValue()[0];
            no += e.getValue()[1];
            filas.append(" y").append(e.getKey()).append("=").append(e.getValue()[0]).append("/").append(e.getValue()[0] + e.getValue()[1]);
        }
        System.out.println("Cosecha: con un pico y a pie se alcanzan " + si + " de " + (si + no) + " acabados:" + filas);
        que(no == 0, "quedan acabados fuera de alcance: " + no);
    }
}
