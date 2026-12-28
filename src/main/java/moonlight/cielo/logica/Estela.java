package moonlight.cielo.logica;

/**
 * La forma del cometa sobre la bóveda del cielo, hecha de cuadros con color.
 * No sabe de Minecraft: así se puede mirar con `herramientas/Vista.java`.
 */
public final class Estela {
    /** Recibe vértices de a cuatro. Posición a 100 bloques de quien mira; u y v de la textura. */
    public interface Salida {
        void vertice(float x, float y, float z, float u, float v, float r, float g, float b, float a);
    }

    private static final int TRAMOS = 56;
    private static final float LEJOS = 100F;

    /** Ancho y desvío en proporción al ancho total; color al inicio y al final. */
    private record Hebra(float ancho, float desvio, float largo, float fuerza, float onda, int desde, int hasta) {}

    private static final Hebra[] HEBRAS = {
        new Hebra(1.90F, 0.10F, 1.00F, 0.60F, 0.03F, 0x4F7FD9, 0x2F3E7E),
        new Hebra(1.00F, 0.05F, 1.00F, 0.95F, 0.04F, 0x4F7FD9, 0x8A5BD1),
        new Hebra(0.62F, 0.40F, 0.96F, 1.00F, 0.10F, 0x7FC4F5, 0x8A5BD1),
        new Hebra(0.50F, -0.36F, 0.92F, 1.00F, 0.12F, 0xC9A2F2, 0xE76FB0),
        new Hebra(0.36F, -0.68F, 0.80F, 0.95F, 0.16F, 0xE76FB0, 0x8A5BD1),
        new Hebra(0.30F, 0.74F, 0.74F, 0.80F, 0.14F, 0xC9F0FF, 0x4F7FD9),
        new Hebra(0.24F, 0.02F, 0.88F, 1.00F, 0.03F, 0xFFFFFF, 0x7FC4F5),
    };

    private final double[] frente;
    private final double[] cola;
    private final double[] lado;

    /** Grados: hacia dónde está el núcleo, a qué altura, y cuánto se inclina la cola. */
    private Estela(double rumbo, double altura, double inclinacion) {
        double r = Math.toRadians(rumbo), h = Math.toRadians(altura), i = Math.toRadians(inclinacion);
        frente = new double[] {Math.cos(h) * Math.sin(r), Math.sin(h), Math.cos(h) * Math.cos(r)};
        double[] arriba = {-Math.sin(h) * Math.sin(r), Math.cos(h), -Math.sin(h) * Math.cos(r)};
        double[] costado = {Math.cos(r), 0, -Math.sin(r)};
        cola = mezcla(arriba, Math.cos(i), costado, Math.sin(i));
        lado = mezcla(costado, Math.cos(i), arriba, -Math.sin(i));
    }

    /**
     * @param avance 0 la primera noche, 1 la última
     * @param quiebre 0 entero, 1 terminó de caer
     * @param tiempo segundos, para que ondee
     */
    public static void cola(float avance, float hora, float quiebre, float tiempo, float luz, Salida salida) {
        cola(avance, 0, hora, quiebre, tiempo, luz, salida);
    }

    /** `atras`: grados que le faltan al cometa para llegar a su lugar, mientras sale de la grieta. */
    public static void cola(float avance, float atras, float hora, float quiebre, float tiempo, float luz, Salida salida) {
        var cielo = delCometa(hora);
        float largo = 16 + 74 * avance * avance;
        float ancho = 1.8F + 11F * avance;
        float fuerza = luz * (0.65F + 0.35F * avance) * (1 - 0.75F * quiebre);
        for (var hebra : HEBRAS) cielo.hebra(hebra, atras, 0, Math.max(1, largo - atras), ancho, fuerza, tiempo, salida);
        if (quiebre > 0 && quiebre < 1) {
            for (int n = 0; n < TROZOS.length; n++) {
                float fase = faseTrozo(n, quiebre);
                if (fase <= 0 || fase >= 1) continue;
                float anchoTrozo = 2.0F + 1.4F * fase, largoTrozo = 6 + 15 * fase;
                var hebra = new Hebra(1, 0, 1, 0.95F, 0.06F, n % 2 == 0 ? 0xC9F0FF : 0xC9A2F2, n % 2 == 0 ? 0xE76FB0 : 0x8A5BD1);
                cielo.hebra(hebra, -caido(n, fase), TROZOS[n][0] * fase, largoTrozo, anchoTrozo,
                    luz * apagado(fase), tiempo, salida);
                var centro = new Hebra(.32F, 0, .85F, .9F, .03F, 0xFFFFFF, 0x7FC4F5);
                cielo.hebra(centro, -caido(n, fase), TROZOS[n][0] * fase, largoTrozo, anchoTrozo,
                    luz * apagado(fase), tiempo, salida);
            }
        }
    }

    /** El resplandor del núcleo, y el de cada trozo cuando se parte. Usa otra textura. */
    public static void nucleo(float avance, float hora, float quiebre, float tiempo, float luz, Salida salida) {
        nucleo(avance, 0, hora, quiebre, tiempo, luz, salida);
    }

    public static void nucleo(float avance, float atras, float hora, float quiebre, float tiempo, float luz, Salida salida) {
        var cielo = delCometa(hora);
        float pulso = 1 + 0.05F * (float) Math.sin(tiempo * 1.7);
        float tamano = (2.2F + 7F * avance) * pulso;
        cielo.punto(atras, 0, tamano, luz * (1 - quiebre), 0xFFFFFF, salida);
    }

    /** Fragmentos distantes: núcleo de plasma, separados escalonadamente de la masa principal. */
    public static void fragmentos(float hora, float quiebre, float tiempo, float luz, Salida salida) {
        if (quiebre <= 0 || quiebre >= 1) return;
        var cielo=delCometa(hora);
        for (int n=0;n<TROZOS.length;n++) {
            float fase=faseTrozo(n,quiebre);
            if (fase<=0 || fase>=1) continue;
            float pulso=1+.11F*(float)Math.sin(tiempo*2.3+n*1.7);
            cielo.punto(-caido(n,fase),TROZOS[n][0]*fase,(2.6F+.9F*fase)*pulso,
                luz*apagado(fase),n%2==0?0xC9F0FF:0xC9A2F2,salida);
        }
    }

    /** Dónde se abre: en el camino por el que viene el cometa, a estos grados de donde se queda. */
    public static final float GRIETA = 27;
    /** Cuándo se rompe del todo, en segundos desde la primera trizadura. */
    public static final float SE_ROMPE = 2.4F;
    /** La apertura y el cometa comparten una sola línea temporal, en segundos. */
    public static final float ENTRA = 3.25F;
    public static final float LLEGA = 8.5F;
    public static final float FIN_ENTRADA = 22F;
    public static final float FIN_GRIETA = 34F;
    // Semiejes del mapa completo (el contorno útil está a ~73% de este tamaño).
    public static final float SEMIANCHO = 12.5F, SEMIALTO = 15F;
    private static final float[][] TRIZADURAS = new float[11][];
    private static final float[][] VIDRIOS = new float[32][];

    static {
        var azar = new java.util.Random(77);
        for (int n = 0; n < TRIZADURAS.length; n++) {
            var quiebres = new float[7];
            quiebres[0] = (float) (n * Math.PI * 2 / TRIZADURAS.length + 0.25 * azar.nextDouble());
            for (int k = 1; k < 7; k++) quiebres[k] = (azar.nextFloat() - 0.5F) * 0.64F;
            TRIZADURAS[n] = quiebres;
        }
        for (int n = 0; n < VIDRIOS.length; n++) {
            VIDRIOS[n] = new float[] {azar.nextFloat() * 6.283F, 0.5F + 1.5F * azar.nextFloat(),
                0.18F + 0.75F * azar.nextFloat() * azar.nextFloat(), azar.nextFloat() * 6.283F,
                (azar.nextFloat() - 0.5F) * 1.6F, azar.nextInt(4), 0.5F + 0.5F * azar.nextFloat()};
        }
    }

    private static float suave(float t) {
        t = Math.clamp(t, 0F, 1F);
        return t * t * (3 - 2 * t);
    }

    /** Abre completamente antes de que asome el núcleo; se cierra una vez que salió la cola. */
    public static float apertura(float s) {
        return suave((s - SE_ROMPE) / (ENTRA - SE_ROMPE)) * (1 - suave((s - 11F) / 11F));
    }

    public static float atras(float s) {
        return GRIETA * (1 - suave((s - ENTRA) / (LLEGA - ENTRA)));
    }

    /** Se hincha al entrar, después vuelve al tamaño normal de esa noche. */
    public static float empuje(float s) {
        return 0.62F * (1 - suave((s - LLEGA) / (FIN_ENTRADA - LLEGA)));
    }

    public static float radioEntrada(float s, float avance, float tiempo) {
        float crece = 0.38F + 0.62F * suave((s - ENTRA) / 1.8F);
        return (2.2F + 7F * avance) * crece * (1 + 0.05F * (float) Math.sin(tiempo * 1.7));
    }

    /** No se proyecta cola al otro lado de la boca mientras todavía está atravesándola. */
    public static float largoEntrada(float s, float avance) {
        float normal = 16 + 74 * avance * avance;
        float visible = Math.min(normal, Math.max(0, GRIETA - atras(s)));
        return visible + (normal - visible) * suave((s - LLEGA) / 2.3F);
    }

    public static void colaEntrada(float s, float avance, float hora, float tiempo, float luz, Salida salida) {
        if (s <= ENTRA) return;
        float largo = largoEntrada(s, avance);
        if (largo < 0.01F) return;
        float normal = 1.8F + 11F * avance;
        float limite = Math.min(normal, 9F);
        float ancho = (limite + (normal - limite) * suave((s - LLEGA) / 2.3F))
            * (0.35F + 0.65F * suave((s - ENTRA) / 2.4F));
        float fuerza = luz * (0.65F + 0.35F * avance) * suave((s - ENTRA) / 1.3F);
        var cielo = delCometa(hora);
        for (var hebra : HEBRAS) cielo.hebra(hebra, atras(s), 0, largo, ancho, fuerza, tiempo, salida);
    }

    /** Núcleo facetado al atravesar la boca, que se disuelve en la luz del cometa habitual. */
    public static void nucleoEntrada(float s, float avance, float hora, float tiempo, float luz, boolean plasma, Salida salida) {
        if (s <= ENTRA) return;
        float mezcla = suave((s - 11F) / (FIN_ENTRADA - 11F));
        float alfa = luz * suave((s - ENTRA) / 0.8F) * (plasma ? 1 - mezcla : mezcla);
        if (alfa <= 0) return;
        float radio = radioEntrada(s, avance, tiempo) * (plasma ? 1.14F : 1);
        delCometa(hora).punto(atras(s), 0, radio, alfa, 0xFFFFFF, salida);
    }

    /** Otro cielo dentro: textura aditiva, distinta del canto luminoso. */
    public static void vacio(float s, float hora, float luz, Salida salida) {
        float a = apertura(s);
        if (a <= 0) return;
        delCometa(hora).mapa(SEMIANCHO * a, SEMIALTO * a, luz * Math.min(1, a * 2),
            0xFFFFFF, salida);
    }

    /** Corona quebrada, con pulsación suave al atravesarla el núcleo. */
    public static void canto(float s, float hora, float luz, Salida salida) {
        float a = apertura(s);
        if (a <= 0) return;
        float pulso = 0.79F + 0.10F * (float) Math.sin(s * 3.1) + 0.11F * (1 - suave((s - ENTRA) / 4F));
        delCometa(hora).mapa(SEMIANCHO * a, SEMIALTO * a, luz * pulso * Math.min(1, a * 3),
            0xFFFFFF, salida);
    }

    /** Dos ondas expansivas: rotura y expulsión del cometa. Sin destellos persistentes. */
    public static void ondas(float s, float hora, float luz, Salida salida) {
        var cielo = delCometa(hora);
        for (float inicio : new float[] {SE_ROMPE, ENTRA + 1.45F}) {
            float t = (s - inicio) / 2.4F;
            if (t <= 0 || t >= 1) continue;
            float radio = 4 + 28 * suave(t);
            float alfa = luz * (inicio == SE_ROMPE ? 0.75F : 0.48F) * (1 - t) * (1 - t) * suave(t * 8);
            cielo.mapa(radio, radio, alfa, 0xC9D8FF, salida);
        }
    }

    /** Malla angular: UV exactamente alineadas entre el vacío y el canto. Los cuadros
     * pequeños también permiten que VisibilidadCielo descarte solo las partes tapadas. */
    private void mapa(float ancho, float alto, float alfa, int color, Salida salida) {
        final int pasos = 8;
        float r = tono(color, color, 0, 16), g = tono(color, color, 0, 8), b = tono(color, color, 0, 0);
        for (int y = 0; y < pasos; y++) for (int x = 0; x < pasos; x++) {
            float u = x / (float) pasos, v = y / (float) pasos;
            float u1 = (x + 1F) / pasos, v1 = (y + 1F) / pasos;
            punto3(GRIETA + (2*v-1)*alto, (2*u-1)*ancho, u, v, r,g,b,alfa,salida);
            punto3(GRIETA + (2*v-1)*alto, (2*u1-1)*ancho, u1, v, r,g,b,alfa,salida);
            punto3(GRIETA + (2*v1-1)*alto, (2*u1-1)*ancho, u1, v1, r,g,b,alfa,salida);
            punto3(GRIETA + (2*v1-1)*alto, (2*u-1)*ancho, u, v1, r,g,b,alfa,salida);
        }
    }

    /** Trizaduras progresivas y las esquirlas que escapan de la abertura. */
    public static void grieta(float s, float hora, float luz, Salida salida) {
        if (s <= 0 || s >= FIN_GRIETA) return;
        var cielo = delCometa(hora);
        float abierta = apertura(s);
        float queda = 1 - suave((s - 17) / (FIN_GRIETA - 17));
        float destello = s < SE_ROMPE ? 0 : (float) Math.exp(-(s - SE_ROMPE) * 2.2);
        float avance = Math.clamp(s / SE_ROMPE, 0F, 1F);
        for (int n = 0; n < TRIZADURAS.length; n++) {
            var q = TRIZADURAS[n];
            float progreso = suave((avance - (n % 4) * 0.13F) / 0.61F);
            float largo = (n % 3 == 0 ? 13 : n % 3 == 1 ? 8 : 5) * progreso;
            if (largo < .01F) continue;
            float giro = q[0];
            // Antes de abrir salen del centro; después nacen cerca del contorno.
            float a = SEMIALTO * .70F * abierta * (float) Math.cos(giro);
            float b = SEMIANCHO * .70F * abierta * (float) Math.sin(giro);
            float previa = 1 - .75F * abierta;
            for (int k = 1; k < 7; k++) {
                giro += q[k];
                float paso = largo / 6, a1 = a + paso * (float) Math.cos(giro), b1 = b + paso * (float) Math.sin(giro);
                float fina = 1 - k / 7F;
                float brillo = luz * queda * (0.32F + 0.68F * fina) * (previa + destello);
                cielo.trazo(a,b,a1,b1,.08F+.22F*fina,.08F+.18F*fina,brillo*.40F,0x8A5BD1,salida);
                cielo.trazo(a,b,a1,b1,.025F+.07F*fina,.02F+.05F*fina,brillo,0xC9F0FF,salida);
                if (k == 3) {
                    float rama = giro + (n % 2 == 0 ? 0.8F : -0.8F);
                    cielo.trazo(a1,b1,a1+paso*1.3F*(float)Math.cos(rama),b1+paso*1.3F*(float)Math.sin(rama),
                        .06F,.01F,brillo*.7F,0xC9A2F2,salida);
                }
                a=a1; b=b1;
            }
        }
        if (s <= SE_ROMPE) return;
        float t = s - SE_ROMPE;
        float vuela = 1 - (float) Math.exp(-t * .85);
        for (var v : VIDRIOS) {
            float lejos = 7 + 9 * v[1] * vuela + 0.11F * t;
            float giro = v[0], gira = v[3] + v[4]*t*(.25F + destello*2);
            float a = lejos * (float)Math.cos(giro), b = lejos * (float)Math.sin(giro), r = v[2] * 1.55F;
            int color = new int[] {0x8A5BD1,0xC9A2F2,0x7FC4F5,0xE76FB0}[(int)v[5]];
            float cara=.2F+.8F*Math.abs((float)Math.sin(gira*1.7F));
            float ca=(float)Math.cos(gira), sa=(float)Math.sin(gira);
            float fuerza=luz*queda*v[6]*suave(t/.65F)*(.5F+.5F*destello);
            cielo.llano(a+r*ca,b+r*sa,color,fuerza*cara,salida);
            cielo.llano(a-r*.45F*sa*cara,b+r*.45F*ca*cara,color,fuerza*.45F*cara,salida);
            cielo.llano(a-r*.8F*ca,b-r*.8F*sa,0xC9F0FF,fuerza*.75F*cara,salida);
            cielo.llano(a+r*.3F*sa*cara,b-r*.3F*ca*cara,color,fuerza*.7F*cara,salida);
        }
    }

    /** Fogonazo breve, limitado a la zona de la abertura (no lava todo el cielo). */
    public static void fogonazo(float s, float hora, float luz, Salida salida) {
        if (s < SE_ROMPE || s > SE_ROMPE + 2) return;
        float t=s-SE_ROMPE;
        delCometa(hora).punto(GRIETA,0,10+10*suave(t),luz*.8F*(float)Math.exp(-t*3.6),0xC9D8FF,salida);
    }

    private void llano(float a, float b, int color, float alfa, Salida salida) {
        punto3(GRIETA+a,b,0.5F,0.5F,tono(color,color,0,16),tono(color,color,0,8),tono(color,color,0,0),alfa,salida);
    }

    private void trazo(float a, float b, float a1, float b1, float desde, float hasta, float alfa, int color, Salida salida) {
        float x=a1-a, y=b1-b, l=Math.max(.001F,(float)Math.hypot(x,y)), nx=-y/l,ny=x/l;
        llano(a+nx*desde,b+ny*desde,color,alfa,salida);
        llano(a1+nx*hasta,b1+ny*hasta,color,alfa,salida);
        llano(a1-nx*hasta,b1-ny*hasta,color,alfa,salida);
        llano(a-nx*desde,b-ny*desde,color,alfa,salida);
    }

    /** Una constelación dibujada por un jugador: puntos y, aparte, las líneas que los unen. */
    public static void estrellas(java.util.List<Integer> dibujo, int cual, float luz, boolean lineas, Salida salida) {
        // Repartidas alrededor, sin caer encima del cometa ni del camino de la luna.
        var cielo = new Estela(110 + (cual * 47) % 250, 40 + (cual % 3) * 11, 0);
        float escala = 24F / Constelacion.LADO;
        for (int n = 0; n < dibujo.size(); n++) {
            float x = (Constelacion.x(dibujo.get(n)) - 32) * escala, y = (32 - Constelacion.y(dibujo.get(n))) * escala;
            if (!lineas) {
                cielo.punto(y, x, 0.9F, luz, 0xFFF6D8, salida);
            } else if (n > 0) {
                float x0 = (Constelacion.x(dibujo.get(n - 1)) - 32) * escala;
                float y0 = (32 - Constelacion.y(dibujo.get(n - 1))) * escala;
                cielo.linea(y0, x0, y, x, 0.09F, luz * 0.35F, 0x7FC4F5, salida);
            }
        }
    }

    /** Un punto de luz en cualquier parte del cielo. Rumbo 0 es el sur y 90 el este. */
    public static void astro(float rumbo, float altura, float radio, float a, int color, Salida salida) {
        new Estela(rumbo, altura, 0).punto(0, 0, radio, a, color, salida);
    }

    /** Desvío a los lados y cuánto se adelanta cada trozo, en grados. */
    private static final float[][] TROZOS = {{-26, 15}, {-11, 24}, {3, 19}, {15, 27}, {29, 13}};

    public static float faseTrozo(int n, float quiebre) {
        return Math.clamp((quiebre - n*.105F) / .58F, 0F, 1F);
    }

    private static float caido(int n, float quiebre) {
        return TROZOS[n][1] * quiebre * quiebre;
    }

    private static float apagado(float quiebre) {
        return Math.min(1, 4 * quiebre) * Math.min(1, 3 * (1 - quiebre));
    }

    private static Estela delCometa(float hora) {
        float noche = Math.clamp((hora - Ciclo.ANOCHECE) / (Ciclo.AMANECE - Ciclo.ANOCHECE), 0F, 1F);
        return new Estela(20 + 24 * noche, 34 - 8 * noche, 34);
    }

    private void hebra(Hebra h, float s0, float w0, float largo, float ancho, float fuerza, float tiempo, Salida salida) {
        largo *= h.largo;
        for (int n = 0; n < TRAMOS; n++) {
            borde(h, s0, w0, largo, ancho, fuerza, tiempo, (float) n / TRAMOS, false, salida);
            borde(h, s0, w0, largo, ancho, fuerza, tiempo, (float) (n + 1) / TRAMOS, true, salida);
        }
    }

    private void borde(Hebra h, float s0, float w0, float largo, float ancho, float fuerza, float tiempo, float t,
        boolean vuelta, Salida salida) {
        // Nace en punta, se abre como abanico, se curva y ondea más mientras más lejos.
        float abre = (float) Math.pow(t, 0.62);
        float centro = w0 + ancho * h.desvio * abre + largo * 0.10F * t * t
            + ancho * h.onda * t * (float) Math.sin(t * 7 - tiempo * 0.55 + h.desvio * 9);
        float medio = ancho * h.ancho * (0.10F + 0.90F * abre) / 2;
        float brillo = 0.86F + 0.14F * (float) Math.sin(t * 19 - tiempo * 1.3 + h.desvio * 5);
        float a = fuerza * h.fuerza * (float) Math.pow(1 - t, 0.95) * brillo;
        for (int k = 0; k < 2; k++) {
            boolean arriba = (k == 0) != vuelta;
            punto3(s0 + largo * t, centro + (arriba ? medio : -medio), t, arriba ? 0 : 1,
                tono(h.desde, h.hasta, t, 16), tono(h.desde, h.hasta, t, 8), tono(h.desde, h.hasta, t, 0), a, salida);
        }
    }

    private void punto(float s, float w, float radio, float a, int color, Salida salida) {
        float r = tono(color, color, 0, 16), g = tono(color, color, 0, 8), b = tono(color, color, 0, 0);
        punto3(s - radio, w - radio, 0, 0, r, g, b, a, salida);
        punto3(s - radio, w + radio, 1, 0, r, g, b, a, salida);
        punto3(s + radio, w + radio, 1, 1, r, g, b, a, salida);
        punto3(s + radio, w - radio, 0, 1, r, g, b, a, salida);
    }

    private void linea(float s0, float w0, float s1, float w1, float grosor, float a, int color, Salida salida) {
        float ds = s1 - s0, dw = w1 - w0, l = Math.max(0.001F, (float) Math.hypot(ds, dw));
        float ns = -dw / l * grosor, nw = ds / l * grosor;
        float r = tono(color, color, 0, 16), g = tono(color, color, 0, 8), b = tono(color, color, 0, 0);
        // El centro de la textura es opaco: la línea queda de un solo tono.
        punto3(s0 + ns, w0 + nw, 0.5F, 0.5F, r, g, b, a, salida);
        punto3(s1 + ns, w1 + nw, 0.5F, 0.5F, r, g, b, a, salida);
        punto3(s1 - ns, w1 - nw, 0.5F, 0.5F, r, g, b, a, salida);
        punto3(s0 - ns, w0 - nw, 0.5F, 0.5F, r, g, b, a, salida);
    }

    /** `s` grados a lo largo de la cola y `w` a un costado. */
    private void punto3(float s, float w, float u, float v, float r, float g, float b, float a, Salida salida) {
        double cs = Math.cos(Math.toRadians(s)), ss = Math.sin(Math.toRadians(s));
        double cw = Math.cos(Math.toRadians(w)), sw = Math.sin(Math.toRadians(w));
        double[] p = mezcla(mezcla(frente, cs, cola, ss), cw, lado, sw);
        salida.vertice((float) p[0] * LEJOS, (float) p[1] * LEJOS, (float) p[2] * LEJOS, u, v, r, g, b, Math.clamp(a, 0F, 1F));
    }

    private static float tono(int desde, int hasta, float t, int corrido) {
        float a = (desde >> corrido & 255) / 255F, b = (hasta >> corrido & 255) / 255F;
        return a + (b - a) * t;
    }

    private static double[] mezcla(double[] a, double x, double[] b, double y) {
        return new double[] {a[0] * x + b[0] * y, a[1] * x + b[1] * y, a[2] * x + b[2] * y};
    }
}
