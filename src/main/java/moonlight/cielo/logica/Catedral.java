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
        ESCALERA, COFRE, COFRE_REY, GENERADOR, CABALLERO, ARQUERO
    }

    public static final int X = 34;
    public static final int Z0 = -24;
    public static final int Z1 = 86;
    public static final int Y0 = -26;
    public static final int Y1 = 80;
    /** Dónde está el trono. */
    public static final int TRONO_Y = 3;
    public static final int TRONO_Z = 63;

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
        if (y < 0) return isla(x, y, z);
        var adentro = interior(x, y, z);
        if (adentro != Que.NADA) return adentro;
        var solido = cuerpo(x, y, z);
        if (solido != Que.NADA) return solido;
        // Alrededor se despeja el terreno, para que ninguna isla atraviese los muros.
        return enIsla(x, z) < 1.02 || y > 20 && enIsla(x, z) < 1.2 ? Que.AIRE : Que.NADA;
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
        if (alto > 0 && y < alto) return y == alto - 1 && (z == 57 || z == 59 || z == 61) && ax < 5 ? Que.ESCALON : y == alto - 1 ? Que.CLARO : Que.MURO;
        if (x == 0 && z == TRONO_Z && y == TRONO_Y) return Que.TRONO;
        var luna = respaldo(x, y, z);
        if (luna != Que.NADA) return luna;
        if (ax == 4 && z == 63 && y == 3) return Que.COFRE_REY;
        if (ax == 5 && z >= 61 && z <= 63 && y == 3) return Que.VELA;
        // Los cuatro pedestales, en las esquinas del crucero.
        if (y == 0 && ax == 5 && (z == 41 || z == 50)) return ofrenda((x > 0 ? 1 : 0) + (z == 50 ? 2 : 0));
        if (y == 0 && ax == 21 && z == 49) return Que.GENERADOR;
        if (y == 0 && ax == 21 && z == 41) return Que.COFRE;
        // El coro: dos filas de asientos mirando al centro.
        if (z >= 13 && z <= 35 && vano(z) != 0) {
            if (ax == 6 && y <= 2) return y == 2 ? (z % 2 == 0 ? Que.RESPALDO : Que.AIRE) : Que.RESPALDO;
            if (ax == 5 && y == 0) return x > 0 ? Que.BANCO_ESTE : Que.BANCO_OESTE;
        }
        var lampara = lampara(x, y, z);
        if (lampara != Que.NADA) return lampara;
        // Los nervios de la bóveda.
        if (ax < 7 && z >= 8 && z < 38 && vano(z) == 4 && !arco(ax + 1, y + 1, 7, ALTO) && y > ALTO) return Que.CLARO;
        if (y == 0 && (ax == 3 && z >= 10 && z <= 34 && z % 8 == 2 || ax == 17 && (z == 43 || z == 47))) return Que.CABALLERO;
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
        if (y == cuerda && (suma == 0 || ax == 0 && dz <= 3 || dz == 0 && ax <= 3 || vuelta == 2)) return Que.HIERRO;
        if (y == cuerda + 1 && (vuelta == 2 && suma >= 3 || vuelta == 3 && suma == 3 && (ax == 0 || dz == 0))) return Que.VELA;
        if (y == cuerda - 1 && suma == 0) return Que.FAROL;
        return Que.NADA;
    }

    private static Que lateral(int x, int ax, int y, int z) {
        if (ax == 11 && vano(z) == 0) {
            if (y > 7) return Que.CADENA;
            if (y == 7) return Que.FAROL;
        }
        if (y == 0 && ax == 11 && z == 57) return Que.GENERADOR;
        if (y == 0 && ax == 11 && (z == 18 || z == 34)) return Que.CABALLERO;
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
            if (ax == 14 && z == 4) return Que.ARQUERO;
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
        if (u < 1 && y > alto && y <= alto + 2) return adorno ? Que.CLARO : y <= alto + 1 ? Que.TEJA : Que.NADA;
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

    /** Vidrios en zigzag de azules, con chispas claras y rosadas. */
    private static Que vidrio(int u, int y) {
        int onda = Math.floorMod(y + Math.abs(u) * 2, 7), chispa = Math.floorMod(u * 5 + y * 3, 11);
        if (chispa == 0) return Que.NIEVE;
        if (chispa == 4) return Que.ROSADO;
        return onda < 2 ? Que.CELESTE : onda < 5 ? Que.AZUL : Que.MORADO;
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
        if (ax == 16 && v == 4 && y >= 20 && y < 25) return y == 24 ? Que.LUZ : Que.CLARO;
        double brazo = 18 + (16 - ax) * 1.2;
        if (ax >= 9 && ax < 16 && y <= brazo + 0.6 && y > brazo - 1.6) return y > brazo - 0.5 ? Que.CLARO : Que.MURO;
        return Que.NADA;
    }

    private Que torres(int ax, int y, int z) {
        int u = Math.abs(ax - TORRE_X), w = Math.abs(z - TORRE_Z), d = Math.max(u, w), menor = Math.min(u, w);
        if (d > 6) return Que.NADA;
        double ocho = Math.max(d, (u + w) * 0.7071);
        if (y >= torre) {
            // El chapitel, y un pináculo en cada esquina.
            double ancho = 5.6 * (1 - (y - torre) / 24.0);
            if (ancho > 0 && ocho <= ancho) return y - torre > 20 ? Que.LUZ : ocho > ancho - 1.3 || y == torre ? Que.TEJA : Que.AIRE;
            if (u >= 5 && w >= 5 && y < torre + 9) return u == 5 && w == 5 || y < torre + 3 ? y == torre + 8 ? Que.LUZ : Que.CLARO : Que.NADA;
            return d == 5 && y == torre && (u + w) % 2 == 0 ? Que.CLARO : Que.NADA;
        }
        if (d == 6) return menor >= 5 && y < torre - 4 ? Que.MURO : y == torre - 1 || y == torre - 15 ? Que.CLARO : Que.NADA;
        if (d < 5) return Que.NADA;
        int tramo = Math.floorMod(y - 13, 14);
        boolean ventana = y > 4 && y < torre - 2 && tramo >= 4 && arco(menor, tramo, 1.9, 9) && !(w == 5 && z > TORRE_Z && y < 13);
        if (ventana && !(ax == 10 && y < 34)) return y > torre - 15 ? Que.AIRE : vidrio(menor, y);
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

    /** Faroles a los lados del camino de entrada. */
    private static Que camino(int ax, int y, int z) {
        if (ax != 4 || z > -5 || z < -19 || Math.floorMod(z, 4) != 0) return Que.NADA;
        return y < 2 ? Que.CLARO : y == 2 ? Que.LUZ : Que.NADA;
    }
}
