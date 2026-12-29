import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;
import moonlight.cielo.logica.celestial.*;

/**
 * Mide los tres ataques de la fase III en la arena de verdad. Personas que solo CAMINAN, sin correr, saltar ni usar escudo.
 *
 *     javac -d /tmp/fase3 -sourcepath src/main/java herramientas/SimulaFaseTres.java && java -cp /tmp/fase3 SimulaFaseTres
 *
 * No tiene reglas propias: usa las clases con que el servidor pega y el cliente dibuja.
 */
public final class SimulaFaseTres {
    static final double CAMINA = 4.317 / 20, CORRE = 5.612 / 20;
    static final int[] REACCIONES = {9, 14, 18};
    static final String[] DICE = {"0,45 s", "0,70 s", "0,90 s"};

    // ------------------------------------------------------------- la arena
    static final int N = 201;
    static final double PASO = 0.5, BORDE = 48.5;
    static final boolean[] LIBRE = new boolean[N * N];

    static double en(int i) {
        return (i - N / 2) * PASO;
    }

    static boolean cabe(double x, double z) {
        if (Math.hypot(x, z) > BORDE) return false;
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) for (int y = 1; y <= 2; y++) {
            switch (PlanoSantuario.que((int) Math.floor(x + 0.5 + a * 0.3), y, (int) Math.floor(z + 0.5 + b * 0.3))) {
                case AIRE, LUZ, FLOR, FOLLAJE -> {}
                default -> {return false;}
            }
        }
        return true;
    }

    /** Cuánto hay que caminar desde cada lugar hasta el más cercano que cumpla, rodeando lo que estorba. */
    static double[] camino(java.util.function.IntPredicate llega) {
        var d = new double[N * N];
        Arrays.fill(d, 1e9);
        var cola = new PriorityQueue<double[]>((a, b) -> Double.compare(a[0], b[0]));
        for (int k = 0; k < N * N; k++) if (LIBRE[k] && llega.test(k)) cola.add(new double[] {d[k] = 0, k});
        while (!cola.isEmpty()) {
            var u = cola.poll();
            int k = (int) u[1], i = k / N, j = k % N;
            if (u[0] > d[k]) continue;
            for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
                boolean salto = Math.abs(a) == 2 && Math.abs(b) == 1 || Math.abs(b) == 2 && Math.abs(a) == 1, junto = Math.abs(a) <= 1 && Math.abs(b) <= 1;
                if (!salto && !junto || a == 0 && b == 0) continue;
                int x = i + a, y = j + b;
                if (x < 0 || y < 0 || x >= N || y >= N || !LIBRE[x * N + y] || !LIBRE[(i + a / 2) * N + j + b / 2]) continue;
                double w = u[0] + PASO * Math.hypot(a, b);
                if (w < d[x * N + y] - 1e-9) cola.add(new double[] {d[x * N + y] = w, x * N + y});
            }
        }
        return d;
    }

    // ------------------------------------------------------------- JUICIO

    /** Un poco hacia adentro del borde: nadie calcula al milímetro. */
    static boolean adentro(double x, double z, int cual) {
        for (var s : Juicio.sombras(cual)) {
            double a = Math.toRadians(s.rumbo()), dx = x - s.x(), dz = z - s.z(), va = -dx * Math.sin(a) + dz * Math.cos(a), lado = dx * Math.cos(a) + dz * Math.sin(a);
            if (va >= 0 && va <= s.largo() - 0.4 && Math.abs(lado) <= s.ancho() - 0.4) return true;
        }
        return false;
    }

    static double[][] CAMINOS;

    static void caminos() {
        if (CAMINOS != null) return;
        CAMINOS = new double[Juicio.RUMBOS.length][];
        for (int c = 0; c < CAMINOS.length; c++) {
            int cual = c;
            CAMINOS[c] = camino(k -> adentro(en(k / N), en(k % N), cual));
        }
    }

    static void juicio() {
        System.out.println("== JUICIO  " + Accion.JUICIO.dura() + " ticks");
        caminos();
        int aviso = Accion.JUICIO.aviso;
        for (int c = 0; c < CAMINOS.length; c++) {
            var todos = new ArrayList<Double>();
            int sombra = 0;
            for (int k = 0; k < N * N; k++) if (LIBRE[k]) {
                que(CAMINOS[c][k] < 1e8, "desde " + en(k / N) + ", " + en(k % N) + " no se llega a ninguna sombra");
                todos.add(CAMINOS[c][k]);
                if (Juicio.protege(en(k / N), en(k % N), c)) sombra++;
            }
            todos.sort(null);
            System.out.printf("luz hacia %d: sombra %.0f %% del piso; caminando a la sombra: mitad a %.1f bloques, 9 de 10 a %.1f, el peor a %.1f%n", Juicio.RUMBOS[c], 100.0 * sombra / todos.size(),
                todos.get(todos.size() / 2), todos.get(todos.size() * 9 / 10), todos.getLast());
        }
        // Cada grupo en un lugar al azar. La luz viene de donde diga `Juicio.elige`, como en el juego.
        var azar = new Random(11);
        for (int gente : new int[] {1, 2, 4, 8}) {
            double peorAntes = 0, peor = 0;
            int veces = 40_000;
            var usa = new int[Juicio.RUMBOS.length];
            for (int v = 0; v < veces; v++) {
                var personas = new ArrayList<double[]>();
                var celdas = new ArrayList<Integer>();
                while (personas.size() < gente) {
                    int k = azar.nextInt(N * N);
                    if (!LIBRE[k]) continue;
                    celdas.add(k);
                    personas.add(new double[] {en(k / N), en(k % N)});
                }
                int cual = Juicio.elige(personas, azar.nextDouble()), otro = azar.nextInt(Juicio.RUMBOS.length);
                usa[cual]++;
                for (int k : celdas) {
                    peor = Math.max(peor, CAMINOS[cual][k]);
                    peorAntes = Math.max(peorAntes, CAMINOS[otro][k]);
                }
            }
            LEJOS[Integer.numberOfTrailingZeros(gente)] = peor;
            System.out.printf("%d persona%s: la que más camina, %.1f bloques, %d ticks. Con la luz al azar serían %.1f y %d. Direcciones: %s%n", gente, gente == 1 ? "" : "s", peor, (int) Math.ceil(peor / CAMINA), peorAntes, (int) Math.ceil(peorAntes / CAMINA), Arrays.toString(usa));
        }
        // Cota: aunque hubiera alguien en el peor rincón de cada dirección a la vez.
        double peorDeTodos = Arrays.stream(CAMINOS).mapToDouble(d -> java.util.stream.IntStream.range(0, N * N).filter(k -> LIBRE[k]).mapToDouble(k -> d[k]).max().orElse(0)).max().orElse(0);
        int margen = aviso - (REACCIONES[2] - 3) - (int) Math.ceil(peorDeTodos / CAMINA);
        System.out.printf("lo peor que puede pasar, con gente en todos los rincones a la vez y 0,75 s de reacción: sobran %d ticks%n", margen);
        que(margen >= 0, "hay un lugar desde donde no se llega");
        System.out.println("ticks que sobran, desde el peor lugar y solo caminando:");
        for (int ping : new int[] {0, 150, 300, 500, 800}) for (int n = 0; n < 3; n++) {
            // Ve el aviso medio viaje tarde, camina, y su posición llega medio viaje después. El servidor le perdona hasta `Atraso.MAXIMO`.
            int viaje = Math.round(ping / 50F), perdona = Atraso.ticks(ping), reaccion = REACCIONES[n] - 3;
            var fila = new StringBuilder();
            for (int g = 0; g < 4; g++) {
                int sobra = aviso + perdona - viaje - reaccion - (int) Math.ceil(LEJOS[g] / CAMINA);
                fila.append(String.format("  %d: %d", 1 << g, sobra));
                if (ping <= 500) que(sobra >= 0, "con " + ping + " ms y " + SOLO[n] + " de reacción, " + (1 << g) + " personas: faltan " + -sobra + " ticks");
            }
            System.out.printf("  conexión de %d ms, reacción de %s.  Personas:%s%n", ping, SOLO[n], fila);
        }
    }

    static final double[] LEJOS = new double[4];
    /** Lo que tarda en reaccionar, sin contar la conexión. */
    static final String[] SOLO = {"0,30 s", "0,55 s", "0,75 s"};

    static void que(boolean cumple, String cual) {
        if (!cumple) throw new AssertionError(cual);
    }

    // ------------------------------------------------------------- PRISION

    static final double GIRA = Prision.abertura(0, 1, Prision.CIERRA + 1);

    static double dif(double a, double b) {
        return Math.abs(Tajo.diferencia(a, b));
    }

    static void prision() {
        System.out.println("== PRISION  " + Accion.PRISION.dura() + " ticks");
        // Antes de que se cierre: está marcada en sus pies y tiene que salir del círculo.
        for (int n = 0; n < 3; n++) {
            double avanza = Math.max(0, Prision.CIERRA - REACCIONES[n]) * CAMINA;
            System.out.printf("con %s de reacción: %s antes de que se cierre (avanza %.1f de %.1f bloques)%n", DICE[n], avanza >= Prision.AFUERA ? "sale caminando" : "queda adentro", avanza, Prision.AFUERA);
        }
        var azar = new Random(7);
        int veces = RAPIDO ? 6_000 : 60_000, fin = Prision.ESTALLA;
        for (String como : new String[] {"elige por dónde salir", "persigue la abertura", "espera en el borde", "camina al azar", "se queda quieta"}) for (int n = 0; n < 3; n++) {
            int salio = 0;
            var tardo = new ArrayList<Integer>();
            for (int v = 0; v < veces; v++) {
                double r = Prision.ADENTRO * Math.sqrt(azar.nextDouble()), a = azar.nextDouble() * 2 * Math.PI, inicial = azar.nextDouble() * 360, x = Math.sin(a) * r, z = Math.cos(a) * r, rumbo = azar.nextDouble() * 2 * Math.PI;
                int sentido = azar.nextBoolean() ? 1 : -1;
                double[] punto = null;
                // Lo que ve va atrasado por la conexión, y lo que hace llega tarde: tres ticks en cada sentido.
                for (int t = Prision.CIERRA + REACCIONES[n]; t < fin; t++) {
                    double g = Tajo.rumbo(x, z), ve = Prision.abertura(inicial, sentido, t - 3), mx = 0, mz = 0;
                    boolean enfrente = dif(ve + sentido * GIRA * 3, g) < Prision.ABERTURA * 0.6;
                    switch (como) {
                        case "elige por dónde salir" -> {
                            // Va a donde la abertura va a estar cuando llegue; si la tiene enfrente, sale.
                            // Elige el lugar del borde por donde puede salir antes, y no cambia de idea.
                            if (punto == null) {
                                int menos = 999;
                                for (int c = 0; c < 72; c++) {
                                    double h = c * 5, sx = -Math.sin(Math.toRadians(h)) * Prision.ADENTRO, sz = Math.cos(Math.toRadians(h)) * Prision.ADENTRO;
                                    int k = (int) Math.ceil(Math.hypot(sx - x, sz - z) / CAMINA);
                                    while (k < 100 && dif(ve + sentido * GIRA * (3 + k), h) > Prision.ABERTURA * 0.6) k++;
                                    if (k < menos) {menos = k; punto = new double[] {sx, sz};}
                                }
                            }
                            double dx = punto[0] - x, dz = punto[1] - z, l = Math.hypot(dx, dz);
                            if (l < CAMINA * 0.6 || Math.hypot(x, z) > Prision.ADENTRO - 0.1) {
                                boolean abierta = dif(ve + sentido * GIRA * 3, g) < Prision.ABERTURA * 0.8;
                                dx = x; dz = z; l = Math.max(0.01, Math.hypot(x, z));
                                if (abierta) {mx = dx / l; mz = dz / l;}
                            } else {mx = dx / l; mz = dz / l;}
                        }
                        case "persigue la abertura" -> {
                            // El error más natural: caminar derecho hacia donde está ahora.
                            double h = Math.toRadians(ve), dx = -Math.sin(h) * 3.6 - x, dz = Math.cos(h) * 3.6 - z, l = Math.hypot(dx, dz);
                            mx = dx / l;
                            mz = dz / l;
                        }
                        case "espera en el borde" -> {
                            double l = Math.max(0.01, Math.hypot(x, z));
                            if (Math.hypot(x, z) < Prision.ADENTRO - 0.05 || enfrente) {mx = x / l; mz = z / l;}
                        }
                        case "camina al azar" -> {
                            if (azar.nextInt(20) == 0) rumbo = azar.nextDouble() * 2 * Math.PI;
                            mx = Math.sin(rumbo);
                            mz = Math.cos(rumbo);
                        }
                        default -> {}
                    }
                    // La misma cuenta que detiene a cada persona en su juego.
                    var queda = Prision.detiene(x, z, x + mx * CAMINA, z + mz * CAMINA, inicial, sentido, t);
                    x = queda[0];
                    z = queda[1];
                    if (Math.hypot(x, z) > Prision.AFUERA) {
                        salio++;
                        tardo.add(t - Prision.CIERRA);
                        break;
                    }
                }
            }
            tardo.sort(null);
            System.out.printf("adentro, %s, %s: sale el %.1f %%%s%n", como, DICE[n], 100.0 * salio / veces, tardo.isEmpty() ? "" : String.format("; la mitad en %d ticks, 9 de 10 en %d", tardo.get(tardo.size() / 2), tardo.get(tardo.size() * 9 / 10)));
        }
        // El rescate: caminar hasta el cerrojo y tres golpes de espada, que son 12,5 ticks cada uno.
        int pega = (int) Math.ceil((Prision.GOLPES - 1) * 12.5);
        System.out.printf("rescate: desde %.0f bloques caminando y desde %.0f corriendo alcanza a abrirla%n", (Prision.ESTALLA - 9 - pega) * CAMINA + 3 + 3, (Prision.ESTALLA - 9 - pega) * CORRE + 3 + 3);
        for (int p = 1; p <= 8; p++) System.out.print((p == 1 ? "jaulas con 1 a 8 personas: " : ", ") + Prision.cuantas(p));
        System.out.println();
    }

    // ------------------------------------------------------------- ORBITAS

    static final double[][] RUMBOS = new double[17][2];
    static {
        for (int k = 0; k < 16; k++) RUMBOS[k + 1] = new double[] {Math.sin(k * Math.PI / 8), Math.cos(k * Math.PI / 8)};
    }

    /** Lo que esa persona cree que va a pasar: el cambio de órbita solo lo sabe cuando ya se anunció y tuvo tiempo de verlo. */
    static double cree(double futuro, int ahora, int reaccion) {
        int cambio = Astros.BAJAN, vuelta = Astros.VUELVEN;
        if (futuro >= cambio && ahora < cambio - Astros.ANUNCIA + reaccion) return -1;
        if (futuro >= vuelta && ahora < vuelta - Astros.ANUNCIA + reaccion) return -2;
        return futuro;
    }

    static boolean peligro(double x, double z, int futuro, int ahora, int reaccion, double semilla, double margen) {
        if (!Astros.pega(futuro)) return false;
        double t = cree(futuro, ahora, reaccion);
        if (t >= 0) return Astros.toca(x, z, t, semilla, margen) >= 0;
        // Cree que siguen en la órbita en que van.
        for (int a = 0; a < Astros.anillos(); a++) {
            double r = Astros.radio(a, t == -2 ? Astros.VUELVEN - 1 : 0);
            for (int c = 0; c < Astros.cuerpos(a); c++) {
                var q = Astros.en(a, c, futuro, semilla, r);
                if (Math.hypot(x - q[0], z - q[1]) <= Astros.RADIO + margen) return true;
            }
        }
        return false;
    }

    /** `como`: 0 esquiva, 1 esquiva y además pelea pegado a ella, 2 camina sin mirar, 3 quieta. Devuelve los golpes; en `cerca[0]` suma los ticks a menos de 4,5 de ella. */
    static int orbita(double x, double z, int como, int reaccion, double semilla, Random azar, int[] cerca) {
        int golpes = 0, inmune = 0;
        double[] va = {0, 0};
        double rumbo = azar.nextDouble() * 2 * Math.PI;
        for (int t = 0; t < Astros.FIN; t++) {
            if (como <= 1 && t >= reaccion && t % 2 == 0) {
                double menos = 1e9;
                double[] gana = va;
                for (var r : RUMBOS) {
                    for (int para : new int[] {60, 12}) {
                        double pena = r[0] == 0 && r[1] == 0 ? 0 : 0.02, a = x, b = z;
                        for (int k = 1; k <= 48 && pena < menos; k++) {
                            if (k <= para) {
                                double na = a + r[0] * CAMINA, nb = b + r[1] * CAMINA;
                                if (cabe(na, nb)) {a = na; b = nb;} else pena += 0.05;
                            }
                            // La conexión: lo ve tres ticks tarde.
                            if (peligro(a, b, t + k - 3, t, reaccion, semilla, 0.35)) pena += 60.0 / k;
                            if (peligro(a, b, t + k, t, reaccion, semilla, 0.15)) pena += 60.0 / k;
                        }
                        if (como == 1) pena += 0.15 * Math.max(0, Math.hypot(a, b) - 3);
                        if (pena < menos) {menos = pena; gana = r;}
                    }
                }
                va = gana;
            } else if (como == 2) {
                if (azar.nextInt(30) == 0) rumbo = azar.nextDouble() * 2 * Math.PI;
                va = new double[] {Math.sin(rumbo), Math.cos(rumbo)};
            }
            double nx = x + va[0] * CAMINA, nz = z + va[1] * CAMINA;
            if (cabe(nx, nz) && Math.hypot(nx, nz) > 0.9) {x = nx; z = nz;}
            if (Math.hypot(x, z) < 4.5 && Astros.pega(t)) cerca[0]++;
            if (DIBUJA >= 0) System.out.printf(java.util.Locale.ROOT, "orbita %d %d %.2f %.2f %b%n", DIBUJA, t, x, z, Astros.golpea(t, x, 0, z, semilla));
            if (inmune > 0) inmune--;
            else if (Astros.golpea(t, x, 0, z, semilla)) {golpes++; inmune = Astros.RESPIRO;}
        }
        return golpes;
    }

    static void orbitas() {
        System.out.println("== ORBITAS  " + Accion.ORBITAS.dura() + " ticks, " + java.util.stream.IntStream.range(0, Astros.anillos()).map(Astros::cuerpos).sum() + " cuerpos");
        String[] nombres = {"esquiva", "esquiva pegada a ella", "camina sin mirar", "quieta"};
        for (int como = 0; como < 4; como++) for (int n = 0; n < (como < 2 ? 3 : 1); n++) {
            var azar = new Random(3 + como);
            int veces = RAPIDO ? 150 : como < 2 ? 2000 : 20_000, golpeadas = 0, golpes = 0, peor = 0;
            var cerca = new int[1];
            for (int v = 0; v < veces; v++) {
                double x, z;
                do {
                    double r = como == 1 ? 2 + azar.nextDouble() * 3 : 38.9 * Math.sqrt(azar.nextDouble()), a = azar.nextDouble() * 2 * Math.PI;
                    x = Math.sin(a) * r;
                    z = Math.cos(a) * r;
                } while (!cabe(x, z));
                int g = orbita(x, z, como, REACCIONES[n], azar.nextDouble(), azar, cerca);
                golpes += g;
                peor = Math.max(peor, g);
                if (g > 0) golpeadas++;
            }
            System.out.printf("%s%s: recibe algún golpe el %.1f %%, %.2f en promedio, %d como mucho%s%n", nombres[como], como < 2 ? ", " + DICE[n] : "", 100.0 * golpeadas / veces, (double) golpes / veces, peor,
                como == 1 ? String.format("; le puede pegar el %.0f %% del tiempo", 100.0 * cerca[0] / veces / Accion.ORBITAS.ejecuta) : "");
        }
    }

    // ------------------------------------------------------------- cómo se reparten

    /** Con el mismo `Reparto` que usa Aelyra. En la arena de pruebas solo cabe la prisión. */
    static void ritmo() {
        System.out.println("== RITMO  uno o dos básicos entre dos especiales; los tres antes de repetir uno; y el mismo, " + Reparto.VUELVE / 20 + " s después de que terminó");
        for (int segundos : new int[] {45, 72, 120, 180}) {
            var azar = new Random(1);
            var veces = new java.util.EnumMap<Accion, Integer>(Accion.class);
            double especial = 0, vieronTodos = 0;
            int peleas = 20_000;
            long menor = Long.MAX_VALUE;
            for (int p = 0; p < peleas; p++) {
                long t = 40;
                var reparto = new Reparto();
                var termino = new java.util.EnumMap<Accion, Long>(Accion.class);
                var ronda = new ArrayList<Accion>();
                int seguidos = 0;
                while (t < segundos * 20) {
                    t += 24;
                    var cual = reparto.toca(t, Reparto.ESPECIALES, azar.nextDouble());
                    if (cual == null) {
                        cual = azar.nextBoolean() ? Accion.TAJO_CRECIENTE : Accion.LLUVIA_LUNAR;
                        seguidos++;
                    } else {
                        que(seguidos > 0, "dos especiales seguidos");
                        seguidos = 0;
                        veces.merge(cual, 1, Integer::sum);
                        if (termino.containsKey(cual)) menor = Math.min(menor, t - termino.get(cual));
                        que(!ronda.contains(cual), "repitió " + cual + " antes de los tres");
                        ronda.add(cual);
                        if (ronda.size() == 3) ronda.clear();
                        especial += Math.min(cual.dura(), segundos * 20 - t);
                    }
                    reparto.lanza(cual, t, azar.nextDouble());
                    t += cual.dura();
                    if (Reparto.ESPECIALES.contains(cual)) termino.put(cual, t);
                }
                if (termino.size() == 3) vieronTodos++;
            }
            que(menor >= Reparto.VUELVE, "uno volvió a los " + menor + " ticks");
            System.out.printf("fase de %d s: juicio %.1f, prisión %.1f, órbitas %.1f veces; %.0f %% del tiempo en especiales; en el %.0f %% de las peleas salen los tres; el mismo nunca vuelve antes de %s%n", segundos,
                (double) veces.get(Accion.JUICIO) / peleas, (double) veces.get(Accion.PRISION) / peleas, (double) veces.get(Accion.ORBITAS) / peleas, 100 * especial / peleas / segundos / 20, 100 * vieronTodos / peleas, menor == Long.MAX_VALUE ? "—" : menor / 20 + " s");
        }
        // Donde solo se puede uno, no se queda esperando a los otros.
        var solo = new Reparto();
        int salen = 0;
        for (long t = 0; t < 12_000; t += 100) {
            var cual = solo.toca(t, List.of(Accion.PRISION), 0.5);
            if (cual != null) salen++;
            solo.lanza(cual == null ? Accion.TAJO_CRECIENTE : cual, t, 0.2);
        }
        que(salen > 10, "con uno solo posible salió " + salen + " veces");
    }

    // ------------------------------------------------------------- para dibujarlo

    /** Lo que hacen unas cuantas personas en cada ataque, tick por tick: lo usa `dibuja.py`. */
    static void traza() {
        for (int k = 0; k < PlanoSantuario.PILARES + PlanoSantuario.OBELISCOS; k++) {
            int[] p = k < PlanoSantuario.PILARES ? PlanoSantuario.pilar(k) : PlanoSantuario.obelisco(k - PlanoSantuario.PILARES);
            System.out.println((k < PlanoSantuario.PILARES ? "pilar " : "obelisco ") + p[0] + " " + p[1]);
        }
        int rumbo = 1;
        caminos();
        var d = CAMINOS[rumbo];
        double[][] gente = {{2, 6}, {-14, 20}, {30, 10}, {-34, -8}, {8, -22}, {20, 38}};
        for (int n = 0; n < gente.length; n++) {
            double x = gente[n][0], z = gente[n][1];
            for (int t = 0; t < Accion.JUICIO.dura(); t++) {
                int i = (int) Math.round(x / PASO) + N / 2, j = (int) Math.round(z / PASO) + N / 2;
                if (t >= 9 + n * 2 && !adentro(x, z, rumbo)) {
                    double menos = 1e9, tx = x, tz = z;
                    for (int a = -4; a <= 4; a++) for (int b = -4; b <= 4; b++) {
                        int u = i + a, v = j + b;
                        if (u < 0 || v < 0 || u >= N || v >= N || !LIBRE[u * N + v]) continue;
                        double pena = d[u * N + v] + Math.hypot(en(u) - x, en(v) - z);
                        if (pena < menos - 1e-6 && Math.hypot(en(u) - x, en(v) - z) > 0.1) {menos = pena; tx = en(u); tz = en(v);}
                    }
                    double l = Math.max(1e-6, Math.hypot(tx - x, tz - z)), k = Math.min(1, CAMINA / l);
                    x += (tx - x) * k;
                    z += (tz - z) * k;
                }
                System.out.printf(java.util.Locale.ROOT, "juicio %d %d %.2f %.2f %b%n", n, t, x, z, Juicio.protege(x, z, rumbo));
            }
        }
        var azar = new Random(5);
        double[][] ronda = {{3, 2}, {12, -6}, {-20, 10}, {6, 30}};
        for (int n = 0; n < ronda.length; n++) {
            DIBUJA = n;
            orbita(ronda[n][0], ronda[n][1], n == 0 ? 1 : 0, 9, 0.13, azar, new int[1]);
        }
        DIBUJA = -1;
    }

    static int DIBUJA = -1;

    /** Con "rapido" mide menos veces y alcanza para saber que nada se rompió: así corre en cada compilación. */
    static boolean RAPIDO;

    public static void main(String[] cual) {
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) LIBRE[i * N + j] = cabe(en(i), en(j));
        if (cual.length > 0 && cual[0].equals("traza")) {
            traza();
            return;
        }
        RAPIDO = cual.length > 0;
        juicio();
        prision();
        orbitas();
        ritmo();
    }
}
