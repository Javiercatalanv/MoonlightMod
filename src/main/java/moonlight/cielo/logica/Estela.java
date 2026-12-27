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
        var cielo = delCometa(hora);
        float largo = 16 + 74 * avance * avance;
        float ancho = 1.8F + 11F * avance;
        float fuerza = luz * (0.65F + 0.35F * avance) * (1 - 0.75F * quiebre);
        for (var hebra : HEBRAS) cielo.hebra(hebra, 0, 0, largo, ancho, fuerza, tiempo, salida);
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
        var cielo = delCometa(hora);
        float pulso = 1 + 0.05F * (float) Math.sin(tiempo * 1.7);
        float tamano = (2.2F + 7F * avance) * pulso;
        cielo.punto(0, 0, tamano, luz * (1 - quiebre), 0xFFFFFF, salida);
        if (quiebre > 0 && quiebre < 1) {
            for (int n = 0; n < TROZOS.length; n++) {
                cielo.punto(-caido(n, quiebre), TROZOS[n][0] * quiebre, 3.2F * pulso, luz * apagado(quiebre),
                    n % 2 == 0 ? 0xFFF6D8 : 0xC9F0FF, salida);
            }
        }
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
