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
                var hebra = new Hebra(1, 0, 1, 0.9F, 0.02F, n % 2 == 0 ? 0xFFF6D8 : 0xC9F0FF, n % 2 == 0 ? 0xE76FB0 : 0x8A5BD1);
                cielo.hebra(hebra, -caido(n, quiebre), TROZOS[n][0] * quiebre, 12 + 8 * quiebre, 2.2F,
                    luz * apagado(quiebre), tiempo, salida);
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
        if (quiebre > 0 && quiebre < 1) {
            for (int n = 0; n < TROZOS.length; n++) {
                cielo.punto(-caido(n, quiebre), TROZOS[n][0] * quiebre, 3.2F * pulso, luz * apagado(quiebre),
                    n % 2 == 0 ? 0xFFF6D8 : 0xC9F0FF, salida);
            }
        }
    }

    /** Dónde se abre: en el camino por el que viene el cometa, a estos grados de donde se queda. */
    public static final float GRIETA = 27;
    /** Cuándo se rompe del todo, en segundos desde la primera trizadura. */
    public static final float SE_ROMPE = 2.4F;
    private static final int PUNTAS = 19;
    private static final float[] RADIOS = new float[PUNTAS], GIROS = new float[PUNTAS];
    private static final float[][] TRIZADURAS = new float[15][];
    private static final float[][] VIDRIOS = new float[46][];
    private static final float[][] ADENTRO = new float[70][];

    static {
        var azar = new java.util.Random(77);
        for (int n = 0; n < PUNTAS; n++) {
            GIROS[n] = (float) ((n + 0.85 * (azar.nextDouble() - 0.5)) * Math.PI * 2 / PUNTAS);
            // Sin orden, y más ancha en una diagonal: rota, no redonda ni en estrella.
            float largo = 0.74F + 0.42F * azar.nextFloat() * azar.nextFloat() + 0.16F * azar.nextFloat();
            RADIOS[n] = largo * (0.94F + 0.30F * (float) Math.cos(2 * (GIROS[n] - 0.6)));
        }
        for (int n = 0; n < TRIZADURAS.length; n++) {
            var quiebres = new float[7];
            quiebres[0] = (float) (n * Math.PI * 2 / TRIZADURAS.length + 0.25 * azar.nextDouble());
            for (int k = 1; k < 7; k++) quiebres[k] = (azar.nextFloat() - 0.5F) * 0.5F;
            TRIZADURAS[n] = quiebres;
        }
        for (int n = 0; n < VIDRIOS.length; n++) {
            VIDRIOS[n] = new float[] {azar.nextFloat() * 6.283F, 0.5F + 1.5F * azar.nextFloat(), 0.25F + 1.1F * azar.nextFloat() * azar.nextFloat(),
                azar.nextFloat() * 6.283F, (azar.nextFloat() - 0.5F) * 1.6F, azar.nextInt(4), 0.5F + 0.5F * azar.nextFloat()};
        }
        for (int n = 0; n < ADENTRO.length; n++) {
            ADENTRO[n] = new float[] {azar.nextFloat() * 6.283F, (float) Math.sqrt(azar.nextDouble()) * 0.62F, 0.15F + 0.35F * azar.nextFloat(), azar.nextFloat()};
        }
    }

    /** Cuánto está abierta: se triza, estalla, queda abierta un minuto y se cierra de a poco. */
    public static float apertura(float s) {
        float abre = Math.clamp((s - SE_ROMPE) / 0.55F, 0F, 1F);
        float cierra = Math.clamp((s - 65) / 35, 0F, 1F);
        return (1 - (1 - abre) * (1 - abre) * (1 - abre)) * (1 - cierra * cierra);
    }

    /** Lo que le falta al cometa para llegar a su lugar, y cuánto se agranda al salir. */
    public static float atras(float s) {
        float t = Math.clamp((s - SE_ROMPE - 0.5F) / 4.5F, 0F, 1F);
        return GRIETA * (1 - t) * (1 - t);
    }

    public static float empuje(float s) {
        float t = Math.clamp((s - 8) / 14, 0F, 1F);
        return 0.62F * (1 - t * t * (3 - 2 * t));
    }

    /**
     * El cielo roto como un vidrio, con otro cielo adentro. Todo es de un color parejo, así que se
     * pinta con el centro de cualquier textura de luz.
     */
    public static void grieta(float s, float luz, Salida salida) {
        if (s < 0 || s > 100) return;
        var cielo = delCometa(Ciclo.GRIETA);
        float abierta = apertura(s), porte = 18 * abierta, late = 1 + 0.07F * (float) Math.sin(s * 2.1);
        float destello = s < SE_ROMPE ? 0 : (float) Math.exp(-(s - SE_ROMPE) * 2.6);
        float queda = 1 - Math.clamp((s - 65) / 35, 0F, 1F);

        // Las trizaduras: primero solas, a tirones; después salen de las puntas.
        float avance = Math.clamp(s / SE_ROMPE, 0F, 1F);
        avance = (float) (Math.floor(avance * 5) + Math.min(1, (avance * 5 % 1) * 3)) / 5;
        for (int n = 0; n < TRIZADURAS.length; n++) {
            var q = TRIZADURAS[n];
            float largo = (n % 3 == 0 ? 30 : n % 3 == 1 ? 16 : 9) * avance, giro = q[0];
            float a = porte * 0.9F * (float) Math.cos(giro), b = porte * 0.9F * (float) Math.sin(giro);
            for (int k = 1; k < 7; k++) {
                giro += q[k];
                float paso = largo / 6, a1 = a + paso * (float) Math.cos(giro), b1 = b + paso * (float) Math.sin(giro);
                float fina = 1 - k / 7F, brillo = luz * queda * (0.35F + 0.65F * fina) * (0.55F + 0.45F * abierta + destello);
                cielo.trazo(a, b, a1, b1, (0.10F + 0.34F * fina), (0.10F + 0.34F * (1 - (k + 1) / 7F)), brillo * 0.45F, 0x8A5BD1, salida);
                cielo.trazo(a, b, a1, b1, 0.10F * fina + 0.03F, 0.08F * fina + 0.02F, brillo, 0xC9F0FF, salida);
                if (k == 3) {
                    float rama = giro + (n % 2 == 0 ? 0.8F : -0.8F);
                    cielo.trazo(a1, b1, a1 + paso * 1.3F * (float) Math.cos(rama), b1 + paso * 1.3F * (float) Math.sin(rama), 0.09F, 0.01F,
                        brillo * 0.8F, 0xC9A2F2, salida);
                }
                a = a1;
                b = b1;
            }
        }
        if (abierta <= 0) return;

        // Adentro: hondo al centro y encendido hacia la orilla, en tres capas.
        int[] capas = {0x0E1440, 0x2A2272, 0x4A35A0, 0x7E5BD6};
        float[] hasta = {0, 0.45F, 0.78F, 1};
        for (int n = 0; n < PUNTAS; n++) {
            int m = (n + 1) % PUNTAS;
            for (int k = 0; k < 3; k++) {
                cielo.esquina(n, porte * hasta[k], capas[k], luz * (0.65F + destello), salida);
                cielo.esquina(m, porte * hasta[k], capas[k], luz * (0.65F + destello), salida);
                cielo.esquina(m, porte * hasta[k + 1], capas[k + 1], luz * (0.65F + destello), salida);
                cielo.esquina(n, porte * hasta[k + 1], capas[k + 1], luz * (0.65F + destello), salida);
            }
            // El canto del vidrio: facetas de distinto tono, y un filo claro.
            int[] tonos = {0x8A5BD1, 0x4B2A7B, 0xE76FB0, 0x4F7FD9, 0xC9A2F2};
            cielo.esquina(n, porte, tonos[n % 5], luz * 0.9F, salida);
            cielo.esquina(m, porte, tonos[(n + 2) % 5], luz * 0.7F, salida);
            // Cada faceta termina en una punta corrida, larga o corta, como un pedazo que no se soltó.
            float punta = porte * (0.5F * (RADIOS[n] + RADIOS[m]) + new float[] {0.10F, 0.34F, 0.17F, 0.52F, 0.08F, 0.26F}[(n * 5) % 6]);
            float tira = GIROS[n] + (m == 0 ? GIROS[m] + 6.2832F - GIROS[n] : GIROS[m] - GIROS[n]) * (0.2F + 0.6F * ((n * 3) % 7) / 6F);
            cielo.llano(punta * (float) Math.cos(tira), punta * (float) Math.sin(tira), tonos[(n + 1) % 5], luz * 0.35F, salida);
            cielo.llano(punta * (float) Math.cos(tira), punta * (float) Math.sin(tira), tonos[n % 5], luz * 0.35F, salida);
            float a = porte * RADIOS[n] * (float) Math.cos(GIROS[n]), b = porte * RADIOS[n] * (float) Math.sin(GIROS[n]);
            float a1 = porte * RADIOS[m] * (float) Math.cos(GIROS[m]), b1 = porte * RADIOS[m] * (float) Math.sin(GIROS[m]);
            cielo.trazo(a, b, a1, b1, 0.09F, 0.09F, luz * late * queda * (n % 3 == 0 ? 0.9F : 0.5F), 0xC9D8FF, salida);
            float px = punta * (float) Math.cos(tira), py = punta * (float) Math.sin(tira);
            cielo.trazo(a, b, px, py, 0.05F, 0.02F, luz * queda * 0.6F, 0xC9A2F2, salida);
        }
        for (var e : ADENTRO) {
            float a = porte * e[1] * (float) Math.cos(e[0] + s * 0.01F), b = porte * e[1] * (float) Math.sin(e[0] + s * 0.01F);
            float r = e[2] * 0.35F * abierta;
            cielo.trazo(a - r, b, a + r, b, r, r, luz * (0.4F + 0.6F * e[3]), 0xFFFFFF, salida);
        }
        // Los pedazos: salen disparados y quedan flotando, girando despacio.
        float vuela = 1 - (float) Math.exp(-(s - SE_ROMPE) * 1.5);
        for (var v : VIDRIOS) {
            float lejos = 15 * (0.55F + v[1] * vuela) + 0.05F * (s - SE_ROMPE), giro = v[0], gira = v[3] + v[4] * (s - SE_ROMPE) * (0.25F + destello * 2);
            float a = lejos * (float) Math.cos(giro), b = lejos * (float) Math.sin(giro), r = v[2] * 2.3F;
            int color = new int[] {0x8A5BD1, 0xC9A2F2, 0x7FC4F5, 0xE76FB0}[(int) v[5]];
            // De canto casi no se ve, de frente destella.
            float cara = 0.25F + 0.75F * Math.abs((float) Math.sin(gira * 1.7F));
            float ca = (float) Math.cos(gira), sa = (float) Math.sin(gira), fuerza = luz * queda * v[6];
            cielo.llano(a + r * ca, b + r * sa, color, fuerza * cara, salida);
            cielo.llano(a - r * 0.45F * sa * cara, b + r * 0.45F * ca * cara, color, fuerza * 0.5F * cara, salida);
            cielo.llano(a - r * 0.8F * ca, b - r * 0.8F * sa, 0xFFFFFF, fuerza * 0.7F * cara, salida);
            cielo.llano(a + r * 0.3F * sa * cara, b - r * 0.3F * ca * cara, color, fuerza * 0.8F * cara, salida);
        }
    }

    /** El fogonazo cuando se rompe. Con la textura del núcleo. */
    public static void fogonazo(float s, float luz, Salida salida) {
        if (s < SE_ROMPE || s > SE_ROMPE + 3) return;
        float t = s - SE_ROMPE;
        delCometa(Ciclo.GRIETA).punto(GRIETA, 0, 20 + 34 * t, luz * (float) Math.exp(-t * 2.4), 0xC9D8FF, salida);
    }

    private void esquina(int n, float radio, int color, float a, Salida salida) {
        llano(radio * RADIOS[n] * (float) Math.cos(GIROS[n]), radio * RADIOS[n] * (float) Math.sin(GIROS[n]), color, a, salida);
    }

    /** Un punto de color parejo, medido desde el centro de la grieta. */
    private void llano(float a, float b, int color, float alfa, Salida salida) {
        punto3(GRIETA + a, b, 0.5F, 0.5F, tono(color, color, 0, 16), tono(color, color, 0, 8), tono(color, color, 0, 0), alfa, salida);
    }

    private void trazo(float a, float b, float a1, float b1, float desde, float hasta, float alfa, int color, Salida salida) {
        float x = a1 - a, y = b1 - b, l = Math.max(0.001F, (float) Math.hypot(x, y)), nx = -y / l, ny = x / l;
        llano(a + nx * desde, b + ny * desde, color, alfa, salida);
        llano(a1 + nx * hasta, b1 + ny * hasta, color, alfa, salida);
        llano(a1 - nx * hasta, b1 - ny * hasta, color, alfa, salida);
        llano(a - nx * desde, b - ny * desde, color, alfa, salida);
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
