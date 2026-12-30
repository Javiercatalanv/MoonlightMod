import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Danza;
import moonlight.cielo.logica.celestial.Eleccion;
import moonlight.cielo.logica.celestial.Gravedad;
import moonlight.cielo.logica.celestial.Lluvia;
import moonlight.cielo.logica.celestial.Meteoritos;
import moonlight.cielo.logica.celestial.Plumas;
import moonlight.cielo.logica.celestial.Reflejo;
import moonlight.cielo.logica.celestial.Salida;
import moonlight.cielo.logica.celestial.Serafines;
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

        /** Con lo que ya está en el piso y hacia dónde va cada persona, por si lo mira antes de lanzar. */
        default List<Zona> nacen(int t, List<double[]> personas, double[][] van, List<Zona> hay, Random azar) {
            return nacen(t, personas, azar);
        }
    }

    private static final Ataque LLUVIA = (t, personas, azar) -> {
        for (int n = 0; n < Lluvia.OLEADAS; n++) if (Lluvia.sale(n) == t) return Lluvia.oleada(n * 100, t, personas, 0, 0, BORDE, azar);
        return List.of();
    };
    private static final Ataque GRAVEDAD = (t, personas, azar) -> t == 0 ? List.of(Gravedad.estallido(0, 0, 0, 0, 0)) : List.of();

    private static final Ataque PLUMAS = (t, personas, azar) -> {
        for (int n = 0; n < Plumas.ABANICOS; n++) if (Plumas.sale(n) == t) return List.of(Plumas.abanico(n, t, n, 0, 0, 0, Tajo.rumbo(personas.getFirst()[0], personas.getFirst()[2])));
        return List.of();
    };
    private static final Ataque METEORITOS = (t, personas, azar) -> t == 0 ? Meteoritos.caen(500, 0, personas, 0, 0, BORDE, azar) : List.of();

    /** Cada corte sale de donde terminó el anterior, hacia la persona que sigue. */
    private static Ataque danza() {
        double[] lugar = {0, 0};
        return (t, personas, azar) -> {
            for (int n = 0; n <= Danza.CORTES; n++) {
                if (Danza.sale(n) != t) continue;
                if (n == Danza.CORTES) return List.of(Danza.giro(n, t, lugar[0], 0, lugar[1]));
                var q = personas.get(n % personas.size());
                double rumbo = Tajo.rumbo(q[0] - lugar[0], q[2] - lugar[1]), largo = Danza.largo(Math.hypot(q[0] - lugar[0], q[2] - lugar[1])), a = Math.toRadians(rumbo);
                var corte = Danza.corte(n, t, lugar[0], 0, lugar[1], rumbo, largo);
                lugar[0] -= Math.sin(a) * largo;
                lugar[1] += Math.cos(a) * largo;
                return List.of(corte);
            }
            return List.of();
        };
    }

    /** Los que ven lo que hay en el piso. */
    private interface Atento extends Ataque {
        @Override
        default List<Zona> nacen(int t, List<double[]> personas, Random azar) {
            throw new IllegalStateException();
        }

        @Override
        List<Zona> nacen(int t, List<double[]> personas, double[][] van, List<Zona> hay, Random azar);
    }

    private static int rayos, perdidos;

    private static Ataque serafines(int personasQueSon) {
        int cuantos = Serafines.cuantos(personasQueSon);
        var primero = new int[cuantos];
        for (int n = 0; n < cuantos; n++) primero[n] = Serafines.desfase(n, cuantos);
        return (Atento) (t, personas, van, hay, azar) -> {
            var salen = new ArrayList<Zona>();
            for (int n = 0; n < cuantos; n++) {
                if (t < primero[n]) continue;
                double a = 2 * Math.PI * n / cuantos + t * Serafines.GIRO, x = Math.sin(a) * Serafines.LEJOS, z = Math.cos(a) * Serafines.LEJOS;
                var estan = new ArrayList<Salida.Persona>();
                for (int k = 0; k < personas.size(); k++) estan.add(new Salida.Persona(personas.get(k)[0], 0, personas.get(k)[2], van[k][0] * CAMINA, van[k][1] * CAMINA));
                var todos = new ArrayList<>(hay);
                todos.addAll(salen);
                var rayo = Serafines.apunta(1000 + t * 10 + n, t, x, 0, z, estan, azar.nextInt(estan.size()), todos);
                if (rayo == null && t - primero[n] < Serafines.ESPERA) continue;
                primero[n] += Serafines.CADA;
                if (rayo == null) perdidos++;
                else {
                    rayos++;
                    salen.add(rayo);
                }
            }
            return salen;
        };
    }

    private static Ataque juntos(Ataque uno, Ataque otro) {
        return (Atento) (t, personas, van, hay, azar) -> {
            var salen = new ArrayList<>(otro.nacen(t, personas, van, hay, azar));
            var con = new ArrayList<>(hay);
            con.addAll(salen);
            salen.addAll(uno.nacen(t, personas, van, con, azar));
            return salen;
        };
    }

    /** Muchas personas contra los serafines: con poca gente, un golpe suelto parece un problema o no aparece ninguno. */
    private static void muchas(String nombre, boolean lluvia, int gente) {
        int golpes = 0, todas = 0;
        for (int cuanta : new int[] {1, 2, 4, 8}) for (boolean juntas : new boolean[] {true, false}) for (int n = 0; n < gente / cuanta; n++) {
            var azar = new Random(n * 31L + cuanta);
            golpes += golpeadas(lluvia ? juntos(serafines(cuanta), LLUVIA) : serafines(cuanta), gente(cuanta, juntas, 20, azar), false, 9, lluvia ? 130 : 200, azar);
            todas += cuanta;
        }
        System.out.printf("%s caminando: %d golpes en %d personas; %d rayos, %d perdidos por no encerrar a nadie%n", nombre, golpes, todas, rayos, perdidos);
        que(golpes <= todas / 10_000 + 1, nombre + ": " + golpes + " golpes en " + todas);
        que(perdidos * 1000L <= rayos, "se pierden " + perdidos + " rayos de " + rayos);
        rayos = perdidos = 0;
    }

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
            zonas.addAll(ataque.nacen(t, personas, va, List.copyOf(zonas), azar));
            que(zonas.stream().filter(z -> z.accion() != Accion.SERAFINES).count() <= Zona.MAXIMO, "hay " + zonas.size() + " zonas a la vez con " + personas.size() + " personas");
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
                    // En un abanico pega solo el frente: se mira cuándo pasa por ahí.
                    if (zona.forma() == Zona.Forma.ABANICO && !zona.golpea(t + k, x, 0, z) && !zona.golpea(t + k + 1, x, 0, z)) continue;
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

    private static void medir(String nombre, java.util.function.IntFunction<Ataque> hacer, boolean tira, int dura, int veces) {
        for (int reaccion : new int[] {9, 14, 18, -1}) {
            var fila = new StringBuilder();
            for (int cuanta : new int[] {1, 4, 8}) {
                int golpes = 0, todas = 0;
                for (int n = 0; n < veces / cuanta + 1; n++) {
                    var azar = new Random(n * 31L + cuanta);
                    golpes += golpeadas(hacer.apply(cuanta), gente(cuanta, cuanta == 4, desdeLejos(nombre), azar), tira, reaccion, dura, azar);
                    todas += cuanta;
                }
                fila.append(String.format("   %d: %5.1f %%", cuanta, 100.0 * golpes / todas));
                if (reaccion == 9) que(golpes <= (nombre.startsWith("SERAFINES") ? 1 : 0), nombre + " le pega a " + golpes + " de " + todas + " que caminan, de a " + cuanta);
            }
            System.out.println(nombre + (reaccion < 0 ? " quietas      " : " reacción " + reaccion + (reaccion < 10 ? "   " : "  ")) + fila);
        }
    }

    /** La danza y las plumas se lanzan desde más cerca o más lejos que lo demás. */
    private static double desdeLejos(String nombre) {
        return nombre.startsWith("DANZA") ? Eleccion.TAJO : nombre.startsWith("PLUMAS") ? Eleccion.PLUMAS : 20;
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

        // Las plumas: el centro es seguro, y pega solo el frente, una vez por lugar.
        for (int n = 0; n < Plumas.ABANICOS; n++) {
            var abanico = Plumas.abanico(n, 0, n, 0, 0, 0, 20);
            for (double g = 0; g < 360; g += 1.5) for (double r = 0.25; r < 31; r += 0.25) {
                double a = Math.toRadians(g), x = -Math.sin(a) * r, z = Math.cos(a) * r;
                int primero = -1, golpes = 0;
                for (int t = 0; t < 60; t++) if (abanico.golpea(t, x, 0, z)) {
                    if (primero < 0) primero = t;
                    golpes++;
                }
                que(r >= Plumas.DESDE || golpes == 0, "las plumas pegan a " + r + " bloques");
                que(golpes > 0 == abanico.dentro(x, z), "el frente no pasa por toda la línea, a " + r);
                if (golpes > 0) que(golpes <= 2 && Math.abs(primero - Plumas.AVISO - (r - Plumas.DESDE) / Plumas.RAPIDEZ) < 1.01, "la pluma llega a destiempo a " + r);
            }
        }
        que(!Plumas.abanico(0, 0, 0, 0, 0, 0, 0).dentro(0, 10 * 0) && Plumas.abanico(0, 0, 0, 0, 0, 0, 0).dentro(0, 10) && !Plumas.abanico(0, 0, 1, 0, 0, 0, 0).dentro(0, 10), "un abanico no cae en los huecos del otro");
        que(Plumas.sale(Plumas.ABANICOS - 1) + Plumas.AVISO + Plumas.PEGA - 1 == Accion.PLUMAS.aviso + Accion.PLUMAS.ejecuta, "las plumas no terminan con su acción");

        // La danza: el giro calza con la acción y el pasillo cubre su recorrido.
        que(Danza.sale(Danza.CORTES) + Danza.GIRO_AVISO + Danza.GIRO_PEGA - 1 == Accion.DANZA.aviso + Accion.DANZA.ejecuta, "la danza no termina con su acción");
        var corte = Danza.corte(1, 0, 0, 0, 0, 0, 10);
        que(Danza.avance(corte, 21) == 0 && Danza.avance(corte, 24) == 0.5 && Danza.avance(corte, 26) == 1 && corte.pegando(22) && corte.pegando(26) && !corte.pegando(27), "cuándo cruza la danza");

        // Los meteoritos: siempre cinco, sin encimarse y dentro de la plataforma.
        for (int semilla = 0; semilla < 400; semilla++) for (int cuanta = 1; cuanta <= 12; cuanta++) {
            var azar = new Random(semilla * 100L + cuanta);
            var personas = gente(cuanta, semilla % 2 == 0, semilla % 5 == 0 ? 46 : 25, azar);
            var caen = Meteoritos.caen(0, 0, personas, 0, 0, 45, azar);
            que(caen.size() == Meteoritos.CUANTOS, "cayeron " + caen.size() + " meteoritos con " + cuanta + " personas");
            que(Math.hypot(caen.getFirst().x() - personas.getFirst()[0], caen.getFirst().z() - personas.getFirst()[2]) < 1e-9, "el primero no va sobre quien le toca");
            for (int a = 0; a < 5; a++) for (int b = 0; b < a; b++) que(Math.hypot(caen.get(a).x() - caen.get(b).x(), caen.get(a).z() - caen.get(b).z()) >= Meteoritos.SEPARA, "dos meteoritos encimados");
        }

        // Los serafines y los reflejos.
        que(Serafines.cuantos(1) == 2 && Serafines.cuantos(2) == 3 && Serafines.cuantos(4) == 5 && Serafines.cuantos(8) == 5, "cuántos serafines vienen");
        que(Reflejo.LEVANTA * CAMINA > 2.5 && Reflejo.LEVANTA + Reflejo.BAJA < Reflejo.CICLO, "del golpe de un reflejo se sale caminando");

        // La elección.
        que(Eleccion.posibles(0, 5, true, 5, false, true).equals(List.of(Accion.TAJO_CRECIENTE, Accion.LLUVIA_LUNAR, Accion.GRAVEDAD)), "de cerca puede los tres");
        que(Eleccion.posibles(0, 20, true, 20, false, true).equals(List.of(Accion.LLUVIA_LUNAR)), "de lejos solo la lluvia");
        que(!Eleccion.posibles(1, 5, true, 5, false, true).contains(Accion.GRAVEDAD), "la gravedad es de la fase I");
        que(!Eleccion.posibles(0, 5, false, 9, false, true).contains(Accion.TAJO_CRECIENTE), "el tajo no llega a otro piso");
        que(Eleccion.elegir(List.of(Accion.LLUVIA_LUNAR), Accion.LLUVIA_LUNAR, 0, 0) == null, "repite sin esperar");
        que(Eleccion.elegir(List.of(Accion.LLUVIA_LUNAR), Accion.LLUVIA_LUNAR, 0, Eleccion.REPETIR) == Accion.LLUVIA_LUNAR, "no se queda sin atacar");
        var azar = new Random(1);
        Accion antes = null;
        Set<Accion> vistas = new HashSet<>();
        for (int n = 0; n < 200; n++) {
            var sigue = Eleccion.elegir(Eleccion.posibles(0, 4, true, 4, false, true), antes, azar.nextDouble(), 0);
            que(sigue != null && sigue != antes, "repitió " + sigue);
            vistas.add(antes = sigue);
        }
        que(vistas.size() == 3, "no usa los tres");
        que(Eleccion.posibles(1, 5, true, 5, false, true).size() == 6 && Eleccion.posibles(1, 5, true, 5, false, false).size() == 5, "los de la fase II");
        que(Eleccion.posibles(1, 5, true, 5, true, true).equals(List.of(Accion.TAJO_CRECIENTE, Accion.LLUVIA_LUNAR)), "acompañada solo usa el tajo y la lluvia");
        que(Eleccion.posibles(2, 5, true, 5, false, true).equals(List.of(Accion.TAJO_CRECIENTE, Accion.LLUVIA_LUNAR)), "entre los suyos, la fase III usa el tajo y la lluvia");
        for (var accion : Accion.values()) que(accion.ataca() == List.of("TAJO_CRECIENTE", "LLUVIA_LUNAR", "GRAVEDAD", "PLUMAS", "DANZA", "METEORITOS", "SERAFINES", "REFLEJO_LUNAR", "JUICIO", "PRISION", "ORBITAS", "SUPERNOVA").contains(accion.name()), "si ataca " + accion);

        int veces = nada.length > 0 ? Integer.parseInt(nada[0]) : 1500;
        medir("LLUVIA              ", n -> LLUVIA, false, Accion.LLUVIA_LUNAR.dura(), veces);
        medir("GRAVEDAD            ", n -> GRAVEDAD, true, Accion.GRAVEDAD.dura(), veces);
        medir("PLUMAS              ", n -> PLUMAS, false, Accion.PLUMAS.dura(), veces);
        medir("DANZA               ", n -> danza(), false, Accion.DANZA.dura(), veces);
        medir("METEORITOS          ", n -> METEORITOS, false, Accion.METEORITOS.dura(), veces);
        medir("SERAFINES           ", PruebaAtaques::serafines, false, 200, veces / 3);
        medir("SERAFINES y LLUVIA  ", n -> juntos(serafines(n), LLUVIA), false, 130, veces / 3);
        rayos = perdidos = 0;
        muchas("SERAFINES", false, veces * 4);
        muchas("SERAFINES y LLUVIA", true, veces * 4);
        // Entre dos rayos que pegan a la vez y a los dos lados no se lanza un tercero al medio.
        var cerco = List.of(Zona.circulo(1, Accion.METEORITOS, 5.5, 0, 0, 5, 0, 30, 4), Zona.circulo(2, Accion.METEORITOS, -5.5, 0, 0, 5, 0, 30, 4));
        var quieta = List.of(new Salida.Persona(0, 0, 0, 0, 0));
        que(Salida.hay(0, 0, 0, 0, 0, cerco, 0), "entre dos círculos se puede quedar quieta");
        que(!Salida.justo(Zona.pasillo(3, Accion.SERAFINES, 0, 0, -20, 0, 4, 40, 0, 30, 4), cerco, quieta, 0), "la encerró");
        que(Salida.justo(Serafines.rayo(3, 0, 0, 0, -20, 0), List.of(), quieta, 0), "un rayo solo siempre se puede lanzar");
        System.out.println(hechas + " comprobaciones de los ataques pasaron");
    }
}
