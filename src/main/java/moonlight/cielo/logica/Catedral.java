package moonlight.cielo.logica;

/**
 * El castillo de la luna, bloque por bloque: una catedral gótica sobre su propia isla.
 * La puerta mira hacia -z y el trono está al fondo. No sabe de Minecraft: así se puede mirar con
 * `herramientas/VistaCastillo.java`, y el juego la construye trozo por trozo sin guardarla.
 */
public final class Catedral {
    /** Qué va en cada lugar. NADA no toca lo que haya. */
    public enum Que {
        NADA, AIRE, MURO, CLARO, PIEDRA, POLVO, TEJA, BLANCO, NEGRO, LUZ, AZUL, CELESTE, MORADO, ROSADO, NIEVE,
        CADENA, VELA, FAROL, HIERRO, BANCO_ESTE, BANCO_OESTE, RESPALDO, ESCALON, TRONO, OFRENDA_0, OFRENDA_1, OFRENDA_2, OFRENDA_3,
        ESCALERA, COFRE, COFRE_REY, GENERADOR, CABALLERO, ARQUERO,
        ZOCALO, CORNISA, POSTE, LOSA_CLARA, LOSA_TEJA, LOSA_ROBLE, LOSA_HIERRO, ATRIL, LIBROS, RELIEVE, CRISTAL, BALDOSA, TUMBA, PENDON, CAPITAN
    }

    public static final int X = 34;
    public static final int Z0 = -24;
    public static final int Z1 = 86;
    public static final int Y0 = -26;
    public static final int Y1 = 80;
    /** Dónde está el trono. */
    public static final int TRONO_Y = 3;
    public static final int TRONO_Z = 63;

    /** El atril del libro, en un brazo del crucero. Mira hacia el centro. */
    public static final int ATRIL_X = -20;
    public static final int ATRIL_Z = 45;

    private static final int VANO = 8;
    private static final int ALTO = 20;
    private static final int CRUCE = 45;
    private static final int ABSIDE = 60;
    private static final int TORRE_X = 15;
    private static final int TORRE_Z = 2;

    /** `torre`: alto de las torres del frente. Cambia de un castillo a otro. */
    private final int torre;

    public Catedral(int variante) {
        torre = new int[] {44, 38, 50}[Math.floorMod(variante, 3)];
    }

    public Que en(int x, int y, int z) {
        // Dos centinelas de piedra a ambos lados de la calzada.
        int dx = Math.abs(x) - 5, dz = z + 6;
        if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && y >= -1 && y <= 7) {
            if (y <= 0) return Que.NEGRO;
            if (dz == 0 && (dx == 0 || y >= 3 && y <= 5 || y <= 2 && dx != 0))
                return y == 6 ? Que.HIERRO : y == 4 && dx == 0 ? Que.RELIEVE : Que.BLANCO;
            if (dz == -1 && dx == 0 && y <= 4) return y == 4 ? Que.HIERRO : Que.CRISTAL;
            if (dz == -1 && y == 4) return Que.HIERRO;
        }
        if (y < 0) return isla(x, y, z);
        var solido = base(x, y, z);
        if (solido == Que.NADA) solido = molduras(x, y, z);
        if (solido != Que.NADA) return solido;
        // Alrededor se despeja el terreno, para que ninguna isla atraviese los muros.
        return enIsla(x, z) < 1.02 || y > 20 && enIsla(x, z) < 1.2 ? Que.AIRE : Que.NADA;
    }

    private Que base(int x, int y, int z) {
        var adentro = interior(x, y, z);
        return adentro != Que.NADA ? adentro : cuerpo(x, y, z);
    }

    // ------------------------------------------------- escaleras en vez de bloques enteros

    /** Los lados, en el orden norte, este, sur y oeste. */
    private static final int[] DX = {0, 1, 0, -1};
    private static final int[] DZ = {-1, 0, 1, 0};
    /** Esquinas de una escalera, en el orden de Minecraft. */
    public static final int RECTA = 0, ADENTRO_IZQUIERDA = 1, ADENTRO_DERECHA = 2, AFUERA_IZQUIERDA = 3, AFUERA_DERECHA = 4;

    private static boolean hueco(Que q) {
        return q == Que.NADA || q == Que.AIRE || q == Que.CABALLERO || q == Que.CAPITAN;
    }

    private static boolean macizo(Que q) {
        return switch (q) {
            case MURO, CLARO, PIEDRA, TEJA, NEGRO, BLANCO, LUZ, ZOCALO, CORNISA -> true;
            default -> false;
        };
    }

    public static boolean vidriado(Que q) {
        return q.ordinal() >= Que.AZUL.ordinal() && q.ordinal() <= Que.NIEVE.ordinal();
    }

    /**
     * Cómo se corta un bloque para que no quede un escalón tosco: 0 va entero; si no, una escalera con el respaldo
     * hacia el lado `(corte - 1) % 4`, y puesta de cabeza si pasa de 4. Así se suavizan techos, arcos y bóvedas.
     */
    public int corte(int x, int y, int z, Que que) {
        if (y < 0) return 0;
        return switch (que) {
            case ESCALON -> 3;
            case ZOCALO -> hacia(x, y, z, 0, false);
            case CORNISA -> 4 + hacia(x, y, z, 0, false);
            case MURO, CLARO, TEJA, NEGRO -> {
                int lado = hueco(en(x, y + 1, z)) ? hacia(x, y, z, 1, true) : 0;
                if (lado > 0 || que == Que.TEJA) yield lado;
                lado = hueco(en(x, y - 1, z)) ? hacia(x, y, z, -1, false) : 0;
                yield lado > 0 ? 4 + lado : 0;
            }
            default -> 0;
        };
    }

    /** El lado macizo que tiene un hueco enfrente, y que sigue macizo `paso` bloques más arriba o abajo. */
    private int hacia(int x, int y, int z, int paso, boolean repisa) {
        for (int vuelta = 0; vuelta < (repisa ? 2 : 1); vuelta++) for (int d = 0; d < 4; d++) {
            if (!hueco(en(x - DX[d], y, z - DZ[d])) || !macizo(en(x + DX[d], y, z + DZ[d]))) continue;
            // Una moldura se apoya en un muro, no en otra moldura.
            if (paso == 0 && moldura(en(x + DX[d], y, z + DZ[d]))) continue;
            var sigue = en(x + DX[d], y + paso, z + DZ[d]);
            if (vuelta == 0 ? macizo(sigue) : vidriado(sigue)) return d + 1;
        }
        for (int d = 1; d < 4; d += 2) for (int e = 0; e < 4; e += 2) {
            if (hueco(en(x - DX[d], y, z)) && hueco(en(x, y, z - DZ[e])) && macizo(en(x + DX[d], y, z)) && macizo(en(x, y, z + DZ[e]))
                && macizo(en(x + DX[d], y + paso, z + DZ[e]))) return d + 1;
        }
        return paso == 0 ? 1 : 0;
    }

    private static boolean moldura(Que q) {
        return q == Que.ZOCALO || q == Que.CORNISA;
    }

    /** La esquina que Minecraft le daría a esa escalera según sus vecinas. */
    public int esquina(int x, int y, int z, int corte) {
        int lado = (corte - 1) % 4;
        int otro = vecino(x, y, z, lado);
        if (cruza(otro, corte) && vecino(x, y, z, ((otro - 1) % 4 + 2) % 4) != corte) {
            return (otro - 1) % 4 == (lado + 3) % 4 ? AFUERA_IZQUIERDA : AFUERA_DERECHA;
        }
        otro = vecino(x, y, z, (lado + 2) % 4);
        if (cruza(otro, corte) && vecino(x, y, z, (otro - 1) % 4) != corte) {
            return (otro - 1) % 4 == (lado + 3) % 4 ? ADENTRO_IZQUIERDA : ADENTRO_DERECHA;
        }
        return RECTA;
    }

    private int vecino(int x, int y, int z, int lado) {
        return corte(x + DX[lado], y, z + DZ[lado], en(x + DX[lado], y, z + DZ[lado]));
    }

    private static boolean cruza(int otro, int corte) {
        return otro > 0 && otro > 4 == corte > 4 && (otro - corte) % 2 != 0;
    }

    /** Un vidrio en un muro derecho va como panel: 1 a lo largo de x, 2 a lo largo de z, 0 si va entero. */
    public int panel(int x, int y, int z) {
        boolean este = hueco(en(x + 1, y, z)), oeste = hueco(en(x - 1, y, z)), norte = hueco(en(x, y, z - 1)), sur = hueco(en(x, y, z + 1));
        return norte && sur && !este && !oeste ? 1 : este && oeste && !norte && !sur ? 2 : 0;
    }

    // ---------------------------------------------------------------- la isla

    private static double enIsla(int x, int z) {
        double a = x / 33.0, b = (z - 31) / 53.0;
        return Math.sqrt(a * a + b * b) + 0.03 * Math.sin(x * 0.9 + z * 0.4) + 0.03 * Math.sin(z * 0.7 - x * 0.5);
    }

    private Que isla(int x, int y, int z) {
        double lejos = enIsla(x, z);
        if (lejos >= 1) return Que.NADA;
        double hondo = 3 + 20 * Math.pow(1 - lejos * lejos, 0.7) + 2 * Math.sin(x * 0.6) * Math.cos(z * 0.5);
        if (-y > hondo) return Que.NADA;
        if (y == -1) return piso(x, z);
        return bajoTecho(x, z) || y < -3 ? Que.PIEDRA : Que.POLVO;
    }

    private Que piso(int x, int z) {
        int ax = Math.abs(x);
        if (bajoTecho(x, z)) {
            boolean camino = x == 0 && z >= 5 && z < 57 && z % 4 == 2;
            if (camino || z == ATRIL_Z && x < -6 && x > ATRIL_X && x % 3 == 0) return Que.BALDOSA;
            // Rombos claros con una luz al medio, sobre fondo oscuro.
            int rombo = Math.abs(Math.floorMod(x + 4, 8) - 4) + Math.abs(Math.floorMod(z, 8) - 4);
            return rombo == 0 ? Que.LUZ : rombo <= 2 ? Que.BLANCO : rombo == 4 ? Que.CLARO : Que.NEGRO;
        }
        if (ax <= 3 && z < 0 && z > -20) return ax == 3 ? Que.CLARO : (x + z) % 2 == 0 ? Que.BLANCO : Que.NEGRO;
        return Que.POLVO;
    }

    private static boolean bajoTecho(int x, int z) {
        int ax = Math.abs(x);
        return ax <= 15 && z >= 0 && z <= ABSIDE || ax <= 24 && Math.abs(z - CRUCE) <= 7
            || z > ABSIDE && Math.hypot(x, z - ABSIDE) < 9 || enTorre(ax, z) <= 5;
    }

    // ------------------------------------------------------------- lo de adentro

    /** Un arco apuntado: `u` a un lado del centro, `w` medio ancho, `base` donde empieza a curvarse. */
    private static boolean arco(double u, int y, double w, int base) {
        return u < w && (y <= base || (u + w) * (u + w) + (y - base) * (y - base) <= 4 * w * w);
    }

    /** Distancia al centro del vano: 0 en medio de la ventana y 4 en el pilar. */
    private static int vano(int z) {
        return Math.abs(Math.floorMod(z, VANO) - 4);
    }

    private static int enTorre(int ax, int z) {
        return Math.max(Math.abs(ax - TORRE_X), Math.abs(z - TORRE_Z));
    }

    private Que interior(int x, int y, int z) {
        int ax = Math.abs(x), tz = Math.abs(z - CRUCE);
        double radio = Math.hypot(x, z - ABSIDE);

        if (enTorre(ax, z) <= 5) {
            if (enTorre(ax, z) <= 4 && y < torre) return dentroDeTorre(x, ax, y, z);
            if (ax == 10 && z >= 3 && z <= 5 && y < 4) return Que.AIRE;
            return Que.NADA;
        }
        // La nave, el crucero y el ábside: un solo espacio con bóveda apuntada.
        boolean nave = z >= 2 && z <= ABSIDE && arco(ax, y, 7, ALTO);
        boolean crucero = ax <= 22 && arco(tz, y, 6, ALTO);
        boolean abside = z > ABSIDE && arco(radio, y, 7, ALTO);
        if (nave || crucero || abside) return adornos(x, ax, y, z, tz);
        // Las naves laterales, y los arcos que las unen con la principal.
        if (z >= 8 && z < ABSIDE && ax >= 9 && ax <= 13 && arco(Math.abs(ax - 11), y, 2.9, 8)) return lateral(x, ax, y, z);
        if (z >= 2 && z < ABSIDE && (ax == 7 || ax == 8) && arco(vano(z), y, 2.9, 7)) return Que.AIRE;
        // Los nichos del triforio, sobre los arcos.
        if (z >= 8 && z < ABSIDE && ax == 7 && y >= 14 && y <= 16 && vano(z) % 2 == 0 && vano(z) < 4) return y == 14 ? Que.VELA : Que.AIRE;
        // La puerta.
        if (z >= -3 && z < 2 && arco(ax, y, 3.4 + Math.max(0, 1 - z) * 0.7, 6)) return Que.AIRE;
        return Que.NADA;
    }

    private Que adornos(int x, int ax, int y, int z, int tz) {
        // La tarima del trono, en tres niveles.
        int alto = z >= 61 ? 3 : z >= 59 ? 2 : z >= 57 ? 1 : 0;
        if (alto > 0 && y < alto) return y == alto - 1 && (z == 57 || z == 59 || z == 61) ? Que.ESCALON : y == alto - 1 ? Que.CLARO : Que.MURO;
        if (x == 0 && z == TRONO_Z && y == TRONO_Y) return Que.TRONO;
        var luna = respaldo(x, y, z);
        if (luna != Que.NADA) return luna;
        if (ax == 4 && z == 63 && y == 3) return Que.COFRE_REY;
        if (ax == 5 && z >= 62 && z <= 64 && y == 3) return Que.VELA;
        // Los cuatro pedestales, en las esquinas del crucero.
        if (y == 0 && ax == 5 && (z == 41 || z == 50)) return ofrenda((x > 0 ? 1 : 0) + (z == 50 ? 2 : 0));
        if (y == 0 && x == ATRIL_X && z == ATRIL_Z) return Que.ATRIL;
        if (y == 0 && x == ATRIL_X && Math.abs(z - ATRIL_Z) == 2) return Que.VELA;
        // Biblioteca occidental y panteón oriental. El acceso central queda libre.
        if (x == -22 && tz <= 4 && y <= 3) return y == 3 ? Que.RELIEVE : Que.LIBROS;
        if (x >= -21 && x <= -18 && tz == 5 && y <= 2) return Que.LIBROS;
        if (x == -20 && tz == 0 && y == 4) return Que.CRISTAL;
        if (x == 21 && z == 49 && y == 0) return Que.GENERADOR;
        if (x >= 14 && x <= 16 && tz == 4 && y == 0) return Que.TUMBA;
        if (x == 16 && tz == 4 && y == 1) return Que.RELIEVE;
        if (x == 20 && z == 45 && y == 0) return Que.CAPITAN;
        if (ax == 6 && z >= 16 && z <= 32 && z % 8 == 0 && y >= 4 && y <= 6)
            return y == 6 ? Que.HIERRO : y == 5 ? Que.RELIEVE : Que.PENDON;
        if (y == 0 && ax == 21 && z == 41) return Que.COFRE;
        // El coro: dos filas de asientos mirando al centro.
        if (z >= 13 && z <= 35 && vano(z) != 0) {
            if (ax == 6 && y <= 2) return y == 2 ? Que.LOSA_ROBLE : Que.RESPALDO;
            if (ax == 5 && y == 0) return x > 0 ? Que.BANCO_ESTE : Que.BANCO_OESTE;
        }
        var lampara = lampara(x, y, z);
        if (lampara != Que.NADA) return lampara;
        // Una cornisa bajo los ventanales, y basa y capitel en cada pilar.
        if (ax == 6 && z >= 8 && z <= 56 && tz > 7) {
            if (y == 17 || y == 7 && vano(z) >= 3) return Que.CORNISA;
            if (y == 0 && vano(z) >= 3) return Que.ZOCALO;
        }
        // Los nervios de la bóveda.
        if (ax < 7 && z >= 8 && z < 38 && vano(z) == 4 && !arco(ax + 1, y + 1, 7, ALTO) && y > ALTO) return Que.CLARO;
        if (y == 0 && ax == 3 && (z == 18 || z == 34)) return Que.CABALLERO;
        return Que.AIRE;
    }

    /** Detrás del trono, una luna creciente sobre un muro oscuro. */
    private static Que respaldo(int x, int y, int z) {
        if (z != 65 || Math.abs(x) > 3 || y < 3 || y > 12) return Que.NADA;
        double grande = Math.hypot(x, y - 8), chica = Math.hypot(x - 1.3, y - 8.9);
        if (grande < 3.5 && chica > 2.6) return Que.LUZ;
        return arco(Math.abs(x), y, 3.9, 9) ? Que.NEGRO : Que.NADA;
    }

    private static Que lampara(int x, int y, int z) {
        int ax = Math.abs(x), dz = z == CRUCE ? 0 : Math.abs(Math.floorMod(z, VANO) - 4);
        boolean central = Math.abs(z - CRUCE) <= 3;
        if (!central && (z < 8 || z > 36 || dz > 3) || ax > 3) return Que.NADA;
        if (central) dz = Math.abs(z - CRUCE);
        int cuerda = 17, vuelta = Math.max(ax, dz), suma = ax + dz;
        if (suma == 0 && y > cuerda) return Que.CADENA;
        if (y == cuerda && (suma == 0 || ax == 0 && dz <= 3 || dz == 0 && ax <= 3 || vuelta == 2)) return suma == 0 ? Que.HIERRO : Que.LOSA_HIERRO;
        if (y == cuerda + 1 && (vuelta == 2 && suma >= 3 || vuelta == 3 && suma == 3 && (ax == 0 || dz == 0))) return Que.VELA;
        if (y == cuerda - 1 && suma == 0) return Que.FAROL;
        return Que.NADA;
    }

    private static Que lateral(int x, int ax, int y, int z) {
        if (ax == 11 && vano(z) == 0) {
            if (y > 7) return Que.CADENA;
            if (y == 7) return Que.FAROL;
        }
        if (ax == 9 && vano(z) >= 3 && Math.abs(z - CRUCE) > 7 && z < 57) {
            if (y == 0) return Que.ZOCALO;
            if (y == 7) return Que.CORNISA;
        }
        if (y == 0 && x == 11 && z == 57) return Que.GENERADOR;
        if (y == 0 && (x == 11 && z == 26 || x == -11 && z == 34)) return Que.CABALLERO;
        return Que.AIRE;
    }

    private Que dentroDeTorre(int x, int ax, int y, int z) {
        int nivel = Math.floorMod(y - 13, 14);
        // Pegada al muro de afuera, donde no hay ventana que la deje sin apoyo.
        boolean hueco = ax == 19 && z == TORRE_Z - 3;
        if (y == torre - 1 || nivel == 0 && y >= 13) return hueco && y < torre - 1 ? Que.ESCALERA : Que.MURO;
        if (hueco) return y < torre - 6 ? Que.ESCALERA : Que.AIRE;
        if (nivel == 1 && y > 13 && y < torre - 5) {
            if (ax == 12 && z == TORRE_Z) return Que.COFRE;
            // Uno por torre, en el último piso con ventanas.
            if (ax == 14 && z == 4 && y + 14 >= torre - 5) return Que.ARQUERO;
        }
        if (ax == 15 && z == TORRE_Z && nivel == 13) return Que.CADENA;
        if (ax == 15 && z == TORRE_Z && nivel == 12) return Que.FAROL;
        return Que.AIRE;
    }

    private static Que ofrenda(int cual) {
        return Que.values()[Que.OFRENDA_0.ordinal() + cual];
    }

    // ------------------------------------------------------------- muros y techos

    private Que cuerpo(int x, int y, int z) {
        int ax = Math.abs(x), tz = Math.abs(z - CRUCE);
        double radio = Math.hypot(x, z - ABSIDE);
        var que = torres(ax, y, z);
        if (que == Que.NADA) que = aguja(ax, y, tz);
        if (que == Que.NADA && z >= 0 && z <= ABSIDE) que = techo(ax, y, 33, z % 3 == 0);
        if (que == Que.NADA && ax <= 24) que = techo(tz, y, 33, ax % 3 == 0);
        if (que == Que.NADA && z > ABSIDE && radio < 10) que = techo(radio, y, 33, false);
        if (que != Que.NADA) return que;

        if (z >= -3 && z <= 1 && ax <= 9) que = fachada(x, ax, y, z);
        else if (ax >= 7 && ax <= 8 && z > 1 && z <= ABSIDE && y < 34) que = altos(x, ax, y, z);
        else if (ax < 7 && z > 1 && z <= ABSIDE && y > ALTO && y < 34) que = arco(ax, y, 8.2, ALTO) ? Que.CLARO : Que.AIRE;
        if (que != Que.NADA) return que;
        if (tz <= 7 && ax <= 24 && y < 34) return brazo(x, ax, y, z, tz);
        if (z > ABSIDE && radio < 13.5) return fondo(x, y, z, radio);
        if (z >= 8 && z <= ABSIDE + 1) return costado(x, ax, y, z);
        return camino(ax, y, z);
    }

    /** Dos aguas muy paradas, con almenas abajo y crestería en la punta. */
    private static Que techo(double u, int y, int base, boolean adorno) {
        double alto = base + (9.5 - u) * 1.5;
        if (u > 9.5) return Que.NADA;
        if (y <= alto && y > alto - 2.4) return Que.TEJA;
        if (u < 1 && y > alto && y <= alto + 2) return y > alto + 1 ? adorno ? Que.POSTE : Que.NADA : adorno ? Que.TEJA : Que.LOSA_TEJA;
        return y >= base && y <= alto ? Que.AIRE : Que.NADA;
    }

    private static Que fachada(int x, int ax, int y, int z) {
        if (z < 0) {
            // El pórtico, terminado en punta.
            if (ax > 8 || y > 9 + (8 - ax) * 1.3) return Que.NADA;
            return y > 7.6 + (8 - ax) * 1.3 || ax == 8 ? Que.CLARO : z == -3 && ax >= 6 && y % 4 == 2 ? Que.LUZ : Que.MURO;
        }
        if (y > 33 + (9.5 - ax) * 1.5) return Que.NADA;
        // El rosetón.
        double r = Math.hypot(x, y - 25);
        if (r < 5.6) {
            if (z == 1) return Que.AIRE;
            return r > 4.7 ? Que.CLARO : roseton(x, y - 25, r);
        }
        if (r < 6.7 || y == 18 || y == 33) return Que.CLARO;
        return Que.MURO;
    }

    private static Que roseton(int u, int v, double r) {
        if (r < 1) return Que.LUZ;
        int gajo = (int) Math.floor((Math.atan2(v, u) + Math.PI) / (Math.PI / 6) + 0.5) % 12;
        if (r < 2.2) return Que.NIEVE;
        return r < 3.4 ? gajo % 2 == 0 ? Que.CELESTE : Que.MORADO : gajo % 2 == 0 ? Que.AZUL : Que.ROSADO;
    }

    /** Medallones en rombo, uno sobre otro: claro al centro, rosado, celeste, y azul y morado alrededor. */
    private static Que vidrio(int u, int y) {
        int lejos = Math.abs(u) + Math.abs(Math.floorMod(y, 8) - 4);
        return lejos == 0 ? Que.NIEVE : lejos == 1 ? Que.ROSADO : lejos == 2 ? Que.CELESTE : lejos < 5 ? Que.AZUL : Que.MORADO;
    }

    /** El muro alto de la nave: ventanales arriba y pilares claros hacia adentro. */
    private static Que altos(int x, int ax, int y, int z) {
        int v = vano(z);
        if (y >= 18 && arco(v, y, 2.4, 25)) return ax == 8 ? vidrio(Math.floorMod(z, VANO) - 4, y) : Que.AIRE;
        if (v == 4 && ax == 7) return y == 12 ? Que.LUZ : Que.CLARO;
        if (y == 12 || y == 17 || y == 32) return Que.CLARO;
        return Que.MURO;
    }

    private static Que brazo(int x, int ax, int y, int z, int tz) {
        if (tz < 6 && ax <= 22) return arco(tz, y, 7.2, ALTO) ? Que.CLARO : Que.AIRE;
        if (ax >= 23) {
            // En cada punta, una ventana enorme.
            boolean ventana = y >= 6 && arco(tz, y, 4.5, 21);
            if (ventana) return ax == 23 ? tz == 2 && y < 22 ? Que.CLARO : vidrio(z - CRUCE, y) : Que.AIRE;
            return y == 5 || y == 32 || tz == 7 ? Que.CLARO : Que.MURO;
        }
        if (ax <= 8) return Que.CLARO;
        int v = Math.abs(ax - 18);
        if (y >= 10 && arco(v, y, 1.9, 22)) return tz == 7 ? vidrio(ax - 18, y) : Que.AIRE;
        return y == 32 || y == 9 ? Que.CLARO : Que.MURO;
    }

    private static Que fondo(int x, int y, int z, double radio) {
        double giro = Math.toDegrees(Math.atan2(x, z - ABSIDE));
        double gajo = Math.abs(((giro + 105) % 30) - 15);
        if (radio < 9) {
            if (y >= 34) return Que.NADA;
            if (radio < 7 && y > ALTO) return arco(radio, y, 8.2, ALTO) ? Que.CLARO : Que.AIRE;
            if (y >= 8 && y <= 28 - gajo * 0.35 && gajo < 9) return radio >= 7.9 ? vidrio((int) gajo / 4, y) : Que.AIRE;
            return gajo > 12 && radio < 8 || y == 7 || y == 32 ? Que.CLARO : Que.MURO;
        }
        // Los contrafuertes, entre ventana y ventana.
        if (gajo > 11 && y < 24 - (radio - 9) * 2.4) return y % 8 == 7 ? Que.CLARO : Que.MURO;
        return Que.NADA;
    }

    /** La nave lateral, su techo inclinado, los contrafuertes y los arbotantes. */
    private static Que costado(int x, int ax, int y, int z) {
        int v = vano(z);
        double techo = 13 + (15 - ax) * 0.65;
        if (ax >= 9 && ax <= 15 && y <= techo) {
            if (y > techo - 1) return Que.TEJA;
            if (z >= ABSIDE) return Que.MURO;
            if (ax >= 14 && y >= 3 && arco(v, y, 1.9, 7)) return ax == 14 ? vidrio(Math.floorMod(z, VANO) - 4, y) : Que.AIRE;
            return ax == 13 && v == 4 || y == 12 ? Que.CLARO : Que.MURO;
        }
        if (v != 4 && Math.floorMod(z, VANO) != 7) return Que.NADA;
        if (Math.abs(z - CRUCE) < 9 || z > ABSIDE - 2) return Que.NADA;
        if (ax >= 16 && ax <= 18 && y < 20 - (ax - 16) * 3) return y % 8 == 7 ? Que.CLARO : Que.MURO;
        if (ax == 16 && v == 4 && y >= 20 && y < 25) return y == 24 ? Que.LUZ : y == 20 ? Que.CLARO : Que.POSTE;
        double brazo = 18 + (16 - ax) * 1.2;
        if (ax >= 9 && ax < 16 && y <= brazo + 0.6 && y > brazo - 1.6) return y > brazo - 0.5 ? Que.CLARO : Que.MURO;
        return Que.NADA;
    }

    /** Desde qué altura de su piso se curva la ventana de una torre. Arriba se achica para caber bajo la cornisa. */
    private int arranque(int y) {
        return Math.min(9, torre - 7 - (y - Math.floorMod(y - 13, 14)));
    }

    private Que torres(int ax, int y, int z) {
        int u = Math.abs(ax - TORRE_X), w = Math.abs(z - TORRE_Z), d = Math.max(u, w), menor = Math.min(u, w);
        if (d > 6) return Que.NADA;
        double ocho = Math.max(d, (u + w) * 0.7071);
        if (y >= torre) {
            // El chapitel, y un pináculo en cada esquina.
            double ancho = 5.6 * (1 - (y - torre) / 24.0);
            if (ancho > 0 && ocho <= ancho) return y - torre > 20 ? Que.LUZ : ocho > ancho - 1.3 || y == torre ? Que.TEJA : Que.AIRE;
            if (u >= 5 && w >= 5 && y < torre + 9) return u == 5 && w == 5 || y < torre + 3 ? y == torre + 8 ? Que.LUZ : y < torre + 4 ? Que.CLARO : Que.POSTE : Que.NADA;
            return d == 5 && y == torre ? (u + w) % 2 == 0 ? Que.CLARO : Que.LOSA_CLARA : Que.NADA;
        }
        if (d == 6 && menor < 5 && (z == TORRE_Z - 6 || ax == TORRE_X + 6 || y > 36)) {
            // El marco de cada ventana, que sobresale del muro.
            int alto = Math.floorMod(y - 13, 14), alfeizar = y < 13 ? 5 : 3, arranque = arranque(y);
            if (arranque >= 4 && menor <= 2 && alto == alfeizar) return Que.CORNISA;
            if (arranque >= 4 && alto > alfeizar && arco(menor, alto, 2.9, arranque) && !arco(menor, alto, 1.9, arranque)) return Que.CLARO;
        }
        if (d == 6) return menor >= 5 && y < torre - 4 ? Que.MURO : y == torre - 1 || y == torre - 15 ? Que.CLARO : Que.NADA;
        if (d < 5) return Que.NADA;
        int tramo = Math.floorMod(y - 13, 14);
        boolean ventana = y > 4 && arranque(y) >= 4 && tramo >= 4 && arco(menor, tramo, 1.9, arranque(y)) && !(w == 5 && z > TORRE_Z && y < 13);
        if (ventana && !(ax == 10 && y < 34)) return arranque(y + 14) < 4 ? Que.AIRE : vidrio(menor, y);
        return tramo == 0 || menor == 5 && y % 5 == 0 ? Que.CLARO : Que.MURO;
    }

    /** La aguja sobre el crucero. */
    private static Que aguja(int ax, int y, int tz) {
        double ocho = Math.max(Math.max(ax, tz), (ax + tz) * 0.7071);
        if (y < 42 || ocho > 5.5) return Que.NADA;
        if (y < 54) {
            if (ocho < 4.2) return Que.AIRE;
            if (y > 48 && y < 53 && (ax <= 1 || tz <= 1)) return vidrio(ax + tz, y);
            return y == 53 || y == 48 ? Que.CLARO : Que.MURO;
        }
        double ancho = 5.2 * (1 - (y - 54) / 24.0);
        return ancho > 0 && ocho <= ancho + 0.2 ? y > 73 ? Que.LUZ : Que.TEJA : Que.NADA;
    }

    /** Lo que sobresale de los muros por fuera: zócalo, cornisas, marcos de ventana y el borde de los frontones. */
    private Que molduras(int x, int y, int z) {
        int ax = Math.abs(x), tz = Math.abs(z - CRUCE), v = vano(z);
        if (y == 0) return (ax > 5 || z > 0) && junto(x, 0, z, 1) ? Que.ZOCALO : Que.NADA;
        if (y == 32 && z > 1 && enTorre(ax, z) > 7 && junto(x, 32, z, -1)) return Que.CORNISA;
        if (z == -1 && ax <= 9) {
            double r = Math.hypot(x, y - 25), punta = 33 + (9.5 - ax) * 1.5;
            if (r >= 5.6 && r < 6.7 || y > 33 && y <= punta && y > punta - 3.2) return Que.CLARO;
            return y == 33 || y == 18 ? Que.CORNISA : Que.NADA;
        }
        if (ax == 25 && tz <= 8) {
            double punta = 33 + (9.5 - tz) * 1.5;
            if (y >= 6 && arco(tz, y, 5.5, 21) && !arco(tz, y, 4.5, 21)) return Que.CLARO;
            if (y > 33 && tz <= 7 && y <= punta && y > punta - 3.2) return Que.CLARO;
            return y == 5 && tz <= 5 ? Que.CORNISA : Que.NADA;
        }
        if (tz == 8 && ax >= 16 && ax <= 21) {
            int u = Math.abs(ax - 18);
            if (y >= 10 && arco(u, y, 2.9, 22) && !arco(u, y, 1.9, 22)) return Que.CLARO;
            return y == 9 && u <= 2 ? Que.CORNISA : Que.NADA;
        }
        if (z < 8 || z > ABSIDE - 2 || tz <= 8) return Que.NADA;
        if (ax == 9 && y >= 18 && arco(v, y, 3.4, 25) && !arco(v, y, 2.4, 25)) return Que.CLARO;
        if (ax == 16) {
            if (y >= 3 && arco(v, y, 2.9, 7) && !arco(v, y, 1.9, 7)) return Que.CLARO;
            if (y == 12 || y == 2 && v <= 2) return Que.CORNISA;
        }
        return Que.NADA;
    }

    /** Si algún bloque de alrededor es muro, y sigue siéndolo un paso más allá. */
    private boolean junto(int x, int y, int z, int paso) {
        for (int n = 0; n < 9; n++) {
            var a = base(x + n % 3 - 1, y, z + n / 3 - 1);
            var b = base(x + n % 3 - 1, y + paso, z + n / 3 - 1);
            if ((a == Que.MURO || a == Que.CLARO) && (b == Que.MURO || b == Que.CLARO)) return true;
        }
        return false;
    }

    /** Faroles a los lados del camino de entrada. */
    private static Que camino(int ax, int y, int z) {
        if (ax != 4 || z > -5 || z < -19 || Math.floorMod(z, 4) != 0) return Que.NADA;
        return y == 0 ? Que.CLARO : y == 1 ? Que.POSTE : y == 2 ? Que.LUZ : Que.NADA;
    }
}
