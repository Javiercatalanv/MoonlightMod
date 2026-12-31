package moonlight.cielo.logica.celestial;

import java.util.ArrayList;
import java.util.List;

/**
 * El plano del Santuario Celestial: qué va en cada lugar, contado desde el medio de la arena. El piso está en y = -1 y se
 * camina en y = 0. Al sur (+Z) se llega, y al norte (-Z) están el altar y el trono.
 *
 * No usa azar ni sabe de bloques de Minecraft: siempre sale igual. Con qué material se hace cada cosa se decide en
 * `celestial.PaletaSantuario`.
 */
public final class PlanoSantuario {
    /** 101 bloques de lado a lado, contando el del medio. */
    public static final int RADIO = 50;
    public static final int FIN_FUSTE = 17;
    public static final int PILARES = 8, ALTO_PILAR = 28, OBELISCOS = 4;
    /** El bloque del altar, donde se invoca. */
    public static final int[] ALTAR = {0, 1, -32};
    /** Dónde aparece quien entra. */
    public static final int[] LLEGADA = {0, 0, 38};

    /** Los materiales. Se guardan por su orden: los nuevos van al final. */
    public enum Que {
        AIRE, MARMOL, MARMOL_LISO, LADRILLO, COLUMNA, CINCELADO, ORO, LUZ, LOSA, ESCALERA, ESCALERA_ALTA, ROCA, SELLO, ALTAR, NOCHE, TURQUESA, CRISTAL, CADENA, FOLLAJE, FLOR,
        /** Lo que ocupa el trono, que dibuja `DibujoTronos`: se choca y no se ve. Y la luz que daban sus faroles. */
        TRONO, CLARIDAD
    }

    /** El lugar del trono: el medio de su cara de abajo. */
    public static final int TRONO_Y = 3, TRONO_Z = -45;

    /** `giro` es hacia dónde sube una escalera: 0 sur, 1 oeste, 2 norte, 3 este. */
    public record Pieza(int x, int y, int z, Que que, int giro) {}

    // La caja que ocupa la plataforma con todo lo que tiene encima.
    public static final int LADO = RADIO + 2, ABAJO = -32, ARRIBA = 32;
    private static final int ANCHO = LADO * 2 + 1, ALTO = ARRIBA - ABAJO + 1;
    public static final int CELDAS = ANCHO * ANCHO * ALTO;
    private static byte[] caja;
    private static List<Pieza> ruinas;

    private PlanoSantuario() {}

    private static int indice(int x, int y, int z) {
        return ((y - ABAJO) * ANCHO + z + LADO) * ANCHO + x + LADO;
    }

    /** La celda número `n` de la caja, de abajo hacia arriba. Las vacías también se dicen, para poder limpiarlas. */
    public static Pieza celda(int n) {
        armar();
        int dato = caja[n] & 0xFF;
        return new Pieza(n % ANCHO - LADO, n / (ANCHO * ANCHO) + ABAJO, n / ANCHO % ANCHO - LADO, Que.values()[dato >> 2], dato & 3);
    }

    /** Lo que va en ese lugar, con su giro. Fuera de la caja, aire. */
    public static Pieza pieza(int x, int y, int z) {
        armar();
        return Math.abs(x) > LADO || Math.abs(z) > LADO || y < ABAJO || y > ARRIBA ? new Pieza(x, y, z, Que.AIRE, 0) : celda(indice(x, y, z));
    }

    public static Que que(int x, int y, int z) {
        armar();
        return Math.abs(x) > LADO || Math.abs(z) > LADO || y < ABAJO || y > ARRIBA ? Que.AIRE : Que.values()[(caja[indice(x, y, z)] & 0xFF) >> 2];
    }

    /** Las ruinas que flotan alrededor. No se puede llegar a ellas. */
    public static List<Pieza> ruinas() {
        armar();
        return ruinas;
    }

    public static int[] pilar(int cual) {
        // Abrir la vista norte hacia los anillos sin mover la llegada ni los obeliscos.
        if (cual == 0 || cual == 7) return new int[] {cual == 0 ? 31 : -31, -32};
        double a = Math.toRadians(22.5 + 45 * cual);
        return new int[] {(int) Math.round(Math.sin(a) * 43), (int) Math.round(-Math.cos(a) * 43)};
    }

    /** En las diagonales: 0 noreste, 1 sureste, 2 suroeste, 3 noroeste. */
    public static int[] obelisco(int cual) {
        return new int[] {cual < 2 ? 25 : -25, cual == 0 || cual == 3 ? -25 : 25};
    }

    /** Las cuatro caras de un obelisco que se encienden. */
    public static List<int[]> sellos(int cual) {
        var o = obelisco(cual);
        return List.of(new int[] {o[0] + 1, 2, o[1]}, new int[] {o[0] - 1, 2, o[1]}, new int[] {o[0], 2, o[1] + 1}, new int[] {o[0], 2, o[1] - 1});
    }

    // ------------------------------------------------------------- la obra

    private static synchronized void armar() {
        if (caja != null) return;
        var nueva = new byte[CELDAS];
        plataforma(nueva);
        for (int n = 0; n < PILARES; n++) pilar(nueva, pilar(n)[0], pilar(n)[1]);
        for (int n = 0; n < OBELISCOS; n++) obelisco(nueva, n);
        trono(nueva);
        altar(nueva);
        puerta(nueva);
        ruinas = lejos();
        caja = nueva;
    }

    private static void pon(byte[] caja, int x, int y, int z, Que que, int giro) {
        caja[indice(x, y, z)] = (byte) (que.ordinal() << 2 | giro);
    }

    private static void pon(byte[] caja, int x, int y, int z, Que que) {
        pon(caja, x, y, z, que, 0);
    }

    private static void llenar(byte[] caja, int x0, int x1, int y0, int y1, int z0, int z1, Que que) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) pon(caja, x, y, z, que);
    }

    /** Una vuelta de escaleras que suben hacia adentro. Las esquinas quedan macizas. */
    private static void gradas(byte[] caja, int x0, int x1, int y, int z0, int z1, Que que, Que esquina) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean lx = x == x0 || x == x1, lz = z == z0 || z == z1;
            if (lx && lz) pon(caja, x, y, z, esquina);
            else if (lx) pon(caja, x, y, z, que, x == x0 ? 3 : 1);
            else if (lz) pon(caja, x, y, z, que, z == z0 ? 0 : 2);
        }
    }

    private static Que piso(int x, int z) {
        double r = Math.hypot(x, z);
        // La medialuna del medio.
        if (r <= 7.4) return r <= 6 && Math.hypot(x - 2.2, z + 1.2) > 4.9 ? Que.ORO : r > 6.4 ? Que.CINCELADO : Que.MARMOL;
        for (int anillo : new int[] {12, 31, 47}) if (Math.abs(r - anillo) < 0.5) return Que.ORO;
        for (int n = 0; n < 16; n++) {
            double a = Math.PI * 2 * (n + 0.5) / 16;
            for (int lejos : new int[] {21, 40}) if (Math.round(Math.sin(a) * lejos) == x && Math.round(Math.cos(a) * lejos) == z) return Que.LUZ;
        }
        if (r > 47) return Que.LADRILLO;
        // Ocho rayos que salen del medio y se van angostando.
        if (r > 12 && r < 31) for (int n = 0; n < 4; n++) {
            double a = Math.PI * n / 4, aparte = Math.abs(x * Math.cos(a) - z * Math.sin(a));
            if (aparte < 2.4 - (r - 12) * 0.09) return Que.LADRILLO;
        }
        return Que.MARMOL_LISO;
    }

    /** Cuánto baja la roca en ese lugar. Se deshace en puntas, como algo que se arrancó de la tierra. */
    private static int hondo(int x, int z) {
        double r = Math.hypot(x, z);
        if (r > RADIO + 0.5) return 0;
        double a = Math.atan2(x, z), k = 1 - r * r / ((RADIO + 1.0) * (RADIO + 1));
        double puntas = 2.6 * Math.sin(5 * a + r * 0.21) + 2.1 * Math.sin(x * 0.37) * Math.cos(z * 0.31) + 1.2 * Math.sin(9 * a - r * 0.4);
        return Math.clamp((int) Math.round(3 + 22 * Math.pow(k, 0.85) + puntas * Math.min(1, k * 3)), 3, -ABAJO);
    }

    private static void plataforma(byte[] caja) {
        for (int x = -RADIO; x <= RADIO; x++) for (int z = -RADIO; z <= RADIO; z++) {
            int hondo = hondo(x, z);
            if (hondo == 0) continue;
            pon(caja, x, -1, z, piso(x, z));
            pon(caja, x, -2, z, Que.MARMOL);
            // Por dentro es hueca: solo se hace la cáscara.
            int vecino = Math.min(Math.min(hondo(x + 1, z), hondo(x - 1, z)), Math.min(hondo(x, z + 1), hondo(x, z - 1)));
            for (int y = -3; y >= -hondo; y--) if (y == -3 || y <= -hondo + 1 || -y > vecino) pon(caja, x, y, z, Que.ROCA);
            if (Math.hypot(x, z) > RADIO - 0.7) pon(caja, x, 0, z, Que.LOSA);
        }
    }

    private static void pilar(byte[] caja, int px, int pz) {
        llenar(caja, px - 2, px + 2, 0, 0, pz - 2, pz + 2, Que.MARMOL);
        gradas(caja, px - 3, px + 3, 0, pz - 3, pz + 3, Que.ESCALERA, Que.LADRILLO);
        llenar(caja, px - 2, px + 2, 1, 1, pz - 2, pz + 2, Que.CINCELADO);
        for (int y = 2; y <= FIN_FUSTE; y++) for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            if (x*x + z*z <= 5) pon(caja, px + x, y, pz + z, Que.COLUMNA);
        }
        gradas(caja, px - 3, px + 3, FIN_FUSTE, pz - 3, pz + 3, Que.ESCALERA_ALTA, Que.AIRE);
        llenar(caja, px-3, px+3, 18, 18, pz-3, pz+3, Que.MARMOL_LISO);
        for (int i : new int[]{-3,3}) for (int j : new int[]{-3,3}) pon(caja,px+i,18,pz+j,Que.LUZ);

        // Los dos pares del este y oeste miran al centro. Las guirnaldas caen por detrás.
        boolean lateral = Math.abs(px)>Math.abs(pz);
        int dx = lateral ? 0 : 1, dz = lateral ? 1 : 0;
        int fx = lateral ? Integer.signum(px) : 0, fz = lateral ? 0 : Integer.signum(pz);
        motivo(caja,px-5*dx,19,pz-5*dz,dx,dz,
            "..o..o..o..",
            ".om..c..mo.",
            "om...t...mo",
            "om..tlt..mo",
            "om...t...mo",
            ".om..c..mo.",
            ".omm.c.mmo.",
            "..ommmmmo..",
            "...ooooo...");
        for (int lado : new int[]{-1,1}) for (int n=0;n<3;n++) {
            int x=px+dx*lado*(3-n)+fx*3, z=pz+dz*lado*(3-n)+fz*3;
            for (int j=0;j<5-n;j++) pon(caja,x,17-j,z,j<2 ? Que.FOLLAJE : Que.FLOR);
            pon(caja,x,19,z,Que.FOLLAJE);
        }
    }

    /** Plantillas en alzado. Primera fila arriba. Los espacios no sustituyen lo que queda detrás. */
    private static void motivo(byte[] caja,int x,int base,int z,int dx,int dz,String... filas) {
        for(int f=0;f<filas.length;f++) {
            String fila=filas[f];
            for(int i=0;i<fila.length();i++) {
                Que material=switch(fila.charAt(i)) {
                    case 'm' -> Que.MARMOL_LISO;
                    case 'o' -> Que.ORO;
                    case 't' -> Que.TURQUESA;
                    case 'l' -> Que.LUZ;
                    case 'c' -> Que.CADENA;
                    case 'n' -> Que.NOCHE;
                    default -> null;
                };
                if (material!=null) pon(caja,x+i*dx,base+filas.length-1-f,z+i*dz,material);
            }
        }
    }

    private static void obelisco(byte[] caja, int cual) {
        int ox = obelisco(cual)[0], oz = obelisco(cual)[1];
        gradas(caja, ox - 2, ox + 2, 0, oz - 2, oz + 2, Que.ESCALERA, Que.LADRILLO);
        llenar(caja, ox - 1, ox + 1, 0, 0, oz - 1, oz + 1, Que.MARMOL);
        llenar(caja, ox - 1, ox + 1, 1, 6, oz - 1, oz + 1, Que.LADRILLO);
        for (int x = -1; x <= 1; x += 2) for (int z = -1; z <= 1; z += 2) for (int y = 1; y <= 6; y++) pon(caja, ox + x, y, oz + z, y == 6 ? Que.ORO : Que.COLUMNA);
        // Diamante octaédrico de vidrio con aristas de oro. Los sellos de y=2 no cambian.
        for(int y=7;y<=13;y++) {
            int r=3-Math.abs(y-10);
            for(int x=-r;x<=r;x++) for(int z=-r;z<=r;z++) {
                int d=Math.abs(x)+Math.abs(z);
                if(d>r)continue;
                Que material = d==r && (x==0 || z==0) ? Que.ORO
                    : d==r ? Que.CRISTAL : d==0 ? Que.LUZ : Que.TURQUESA;
                pon(caja,ox+x,y,oz+z,material);
            }
        }
        pon(caja,ox,14,oz,Que.ORO);
        pon(caja,ox,15,oz,Que.LUZ);
        for (var sello : sellos(cual)) pon(caja, sello[0], sello[1], sello[2], Que.SELLO);
    }

    private static void trono(byte[] caja) {
        // Tres gradas anchas, con escalera por el frente y los costados.
        int[][] pisos = {{8, -49, -39}, {6, -49, -41}, {4, -48, -43}};
        for (int y = 0; y < pisos.length; y++) {
            int ancho = pisos[y][0], fondo = pisos[y][1], frente = pisos[y][2];
            llenar(caja, -ancho, ancho, y, y, fondo, frente, y == 2 ? Que.MARMOL_LISO : Que.MARMOL);
            for (int x = -ancho; x <= ancho; x++) pon(caja, x, y, frente + 1, Que.ESCALERA, 2);
            for (int z = fondo; z <= frente + 1; z++) {
                boolean esquina = z == frente + 1;
                pon(caja, -ancho - 1, y, z, esquina ? Que.LADRILLO : Que.ESCALERA, esquina ? 0 : 3);
                pon(caja, ancho + 1, y, z, esquina ? Que.LADRILLO : Que.ESCALERA, esquina ? 0 : 1);
            }
        }
        for (int z = -48; z <= -39; z++) if (z != -47) for (int y = 0; y < 3; y++) if (z <= pisos[y][2]) pon(caja, 0, y, z, y == 2 || z > pisos[y + 1][2] + 1 ? Que.ORO : Que.MARMOL);
        // Siete pétalos escalonados en cuatro planos, de atrás hacia delante.
        motivo(caja,-4,3,-49,1,0,
            "....o....","...olo...","..omomo..",".ommmmmo.",".ommmmmo.",
            "ommmmmmmo","ommmmmmmo","ommmmmmmo","ommmmmmmo",".ommmmmo.",
            ".ommmmmo.","..ommmo..","..ommmo..","...omo...","...omo...","....o....");
        for(int lado : new int[]{-1,1}) {
            motivo(caja,0,3,-48,lado,0,
                ".......o.","......oo.",".....omo.","....ommo.","...ommmmo","..ommmmmo",
                "..ommmmo.",".ommmmmo.",".ommmmo..","ommmmo...","ommmo....","ommo.....","ooo......");
            motivo(caja,lado*2,3,-47,lado,0,
                ".........o","......oooo","....oommmo","...ommmmo.","..ommmmo..",
                ".ommmmo...",".ommmo....","ommoo.....","ooo.......");
            motivo(caja,lado*3,3,-46,lado,0,
                "........ooo",".....ooommo","...oommmmo.","..ommmmoo..","ooooooo....");
        }
        // El plano de adelante se despeja donde va el trono. Lo que ocupa: la tarima con su asiento, los brazos y el respaldo.
        for (int lado : new int[] {-1, 1}) pon(caja, 3 * lado, 3, -46, Que.AIRE);
        llenar(caja, -2, 2, 3, 3, -46, -43, Que.TRONO);
        for (int lado : new int[] {-1, 1}) llenar(caja, Math.min(lado, 2 * lado), Math.max(lado, 2 * lado), 4, 4, -45, -44, Que.TRONO);
        llenar(caja, -1, 1, 4, 10, -46, -46, Que.TRONO);
        for (int lado : new int[] {-1, 1}) pon(caja, 2 * lado, 5, -45, Que.CLARIDAD);
        pon(caja, 0, 11, -46, Que.CLARIDAD);
    }

    private static void altar(byte[] caja) {
        int x = ALTAR[0], y = ALTAR[1], z = ALTAR[2];
        gradas(caja, x - 2, x + 2, 0, z - 2, z + 2, Que.ESCALERA, Que.LADRILLO);
        llenar(caja, x - 1, x + 1, 0, 0, z - 1, z + 1, Que.CINCELADO);
        pon(caja, x, y, z, Que.ALTAR);
    }

    /** El arco por el que se llega. */
    private static void puerta(byte[] caja) {
        for (int lado = -1; lado <= 1; lado += 2) {
            llenar(caja, lado * 5 - 1, lado * 5 + 1, 0, 0, 44, 46, Que.LADRILLO);
            llenar(caja, lado * 5, lado * 5, 1, 8, 45, 45, Que.COLUMNA);
            pon(caja, lado * 5, 9, 45, Que.ORO);
            pon(caja, lado * 5, 10, 45, Que.LUZ);
        }
        for (int x = -4; x <= 4; x++) {
            int y = 8 + (Math.abs(x) <= 1 ? 2 : Math.abs(x) <= 3 ? 1 : 0);
            pon(caja, x, y, 45, Math.abs(x) <= 1 ? Que.ORO : Que.LADRILLO);
        }
    }

    // ------------------------------------------------------------- las ruinas

    /** Rumbo en grados, distancia, altura, porte y cuántas columnas le quedan en pie. */
    private static final int[][] RUINAS = {{14, 78, 6, 7, 3}, {47, 70, -13, 5, 1}, {71, 84, 12, 6, 2}, {103, 73, -5, 8, 3}, {128, 88, 3, 5, 1}, {152, 69, -17, 4, 0},
        {197, 76, 9, 6, 2}, {221, 86, -9, 7, 3}, {249, 68, 15, 4, 1}, {273, 80, -2, 8, 4}, {301, 72, -15, 5, 1}, {334, 85, 13, 6, 2}};

    private static List<Pieza> lejos() {
        var piezas = new ArrayList<Pieza>();
        for (var r : RUINAS) {
            double a = Math.toRadians(r[0]);
            int cx = (int) Math.round(Math.sin(a) * r[1]), cz = (int) Math.round(-Math.cos(a) * r[1]), cy = r[2], porte = r[3];
            for (int x = -porte; x <= porte; x++) for (int z = -porte; z <= porte; z++) {
                double lejos = Math.hypot(x, z * 1.15) + 0.9 * Math.sin(x * 1.3 + r[0]) * Math.cos(z * 1.1);
                if (lejos > porte) continue;
                int hondo = 1 + (int) ((porte - lejos) * 1.1 + 1.2 * Math.abs(Math.sin(x * 0.9 + z * 1.7 + r[0])));
                for (int y = 0; y < hondo; y++) piezas.add(new Pieza(cx + x, cy - 1 - y, cz + z, y > 0 ? Que.ROCA : lejos < porte - 1.5 ? Que.LADRILLO : Que.MARMOL, 0));
            }
            for (int n = 0; n < r[4]; n++) {
                double b = a + n * 2.1 + 0.6;
                int x = cx + (int) Math.round(Math.sin(b) * porte * 0.5), z = cz + (int) Math.round(Math.cos(b) * porte * 0.5), alto = 3 + (r[0] * (n + 3) + n * 5) % 7;
                for (int y = 0; y < alto; y++) piezas.add(new Pieza(x, cy + y, z, Que.COLUMNA, 0));
                // La más alta conserva su capitel.
                if (alto > 7) piezas.add(new Pieza(x, cy + alto, z, Que.ORO, 0));
            }
        }
        return List.copyOf(piezas);
    }
}
