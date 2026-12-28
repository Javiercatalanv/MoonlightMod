import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;
import moonlight.cielo.logica.Constelacion;
import moonlight.cielo.logica.Estela;

/** Dibuja el cometa sin abrir Minecraft, con las mismas cuentas del mod. Uso: ver LEEME. */
final class Vista {
    static final int W = 960, H = 540;
    static float[] luz = new float[W * H * 3];

    public static void main(String[] args) throws Exception {
        String t = "src/main/resources/assets/moonlight_cielo/textures/environment/";
        var estela = ImageIO.read(new File(t + "cometa_estela.png"));
        var nucleo = ImageIO.read(new File(t + "cometa_nucleo.png"));
        var estrella = ImageIO.read(new File(t + "estrella.png"));
        var plasma = ImageIO.read(new File(t + "cometa_entrada.png"));
        float[][] escenas = {{0, 15000, 0}, {0.45F, 15000, 0}, {1, 14000, 0}, {1, 16700, 0.55F}};
        for (int e = 0; e < escenas.length; e++) {
            fondo();
            float[] c = escenas[e];
            Estela.cola(c[0], c[1], c[2], 3, 1, new Trazo(estela));
            Estela.nucleo(c[0], c[1], c[2], 3, 1, new Trazo(nucleo));
            Estela.fragmentos(c[1], c[2], 3, 1, new Trazo(plasma));
            guardar("arte/muestras/cometa_" + (e + 1) + ".png");
        }
        var vacio = ImageIO.read(new File(t + "grieta_vacio.png"));
        var canto = ImageIO.read(new File(t + "grieta_canto.png"));
        var onda = ImageIO.read(new File(t + "grieta_onda.png"));
        float[] momentos = {1.6F, 3.3F, 5.6F, 9.5F, 15, 25};
        for (int e = 0; e < momentos.length; e++) {
            entrada(momentos[e], estela, nucleo, estrella, vacio, canto, onda, plasma);
            guardar("arte/muestras/grieta_" + (e + 1) + ".png");
        }
        // Muestras animadas opcionales a 5 imágenes por segundo.
        if (args.length > 0) {
            for (int n = 0; n <= 120; n++) {
                float s = n * .2F;
                entrada(s, estela, nucleo, estrella, vacio, canto, onda, plasma);
                guardar(String.format("%s/%03d.png", args[0], n));
            }
        }
    }

    static void entrada(float s, BufferedImage estela, BufferedImage nucleo, BufferedImage estrella,
                        BufferedImage vacio, BufferedImage canto, BufferedImage onda, BufferedImage plasma) {
        fondo();
        float hora = 13400 + s * 20;
        Estela.vacio(s, hora, 1, new Trazo(vacio));
        Estela.grieta(s, hora, 1, new Trazo(estrella));
        Estela.canto(s, hora, 1, new Trazo(canto));
        Estela.ondas(s, hora, 1, new Trazo(onda));
        Estela.fogonazo(s, hora, 1, new Trazo(nucleo));
        if (s < Estela.FIN_ENTRADA) {
            Estela.colaEntrada(s, Estela.empuje(s), hora, s, 1, new Trazo(estela));
            Estela.nucleoEntrada(s, Estela.empuje(s), hora, s, 1, true, new Trazo(plasma));
            Estela.nucleoEntrada(s, Estela.empuje(s), hora, s, 1, false, new Trazo(nucleo));
        } else {
            Estela.cola(0, hora, 0, s, 1, new Trazo(estela));
            Estela.nucleo(0, hora, 0, s, 1, new Trazo(nucleo));
        }
    }

    static void fondo() {
        var azar = new Random(4);
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            float k = (float) y / H;
            luz[(y * W + x) * 3] = 0.015F + 0.03F * k;
            luz[(y * W + x) * 3 + 1] = 0.02F + 0.045F * k;
            luz[(y * W + x) * 3 + 2] = 0.05F + 0.10F * k;
        }
        for (int n = 0; n < 500; n++) {
            int p = (azar.nextInt(H) * W + azar.nextInt(W)) * 3;
            float b = 0.2F + 0.6F * azar.nextFloat();
            for (int k = 0; k < 3; k++) luz[p + k] += b;
        }
    }

    static void guardar(String donde) throws Exception {
        var im = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        for (int p = 0; p < W * H; p++) {
            int c = 0;
            for (int k = 0; k < 3; k++) c = c << 8 | Math.min(255, (int) (255 * luz[p * 3 + k]));
            im.setRGB(p % W, p / W, c);
        }
        // Una silueta de terreno, para tener escala.
        for (int x = 0; x < W; x++) {
            int alto = 26 + 9 * (int) (2 * Math.sin(x / 9 * 9 / 80.0) + 1.5 * Math.sin(x / 9 * 9 / 31.0));
            for (int y = H - alto; y < H; y++) im.setRGB(x, y, 0x05070F);
        }
        new File(donde).getParentFile().mkdirs();
        ImageIO.write(im, "png", new File(donde));
    }

    /** Suma luz, como el modo de mezcla que usa el juego. Cámara a 70 grados de campo vertical. */
    static final class Trazo implements Estela.Salida {
        final BufferedImage im;
        final float[][] q = new float[4][];
        int n;

        Trazo(BufferedImage im) {
            this.im = im;
        }

        public void vertice(float x, float y, float z, float u, float v, float r, float g, float b, float a) {
            double yaw = Math.toRadians(45), pitch = Math.toRadians(38);
            double x1 = x * Math.cos(yaw) - z * Math.sin(yaw), z1 = x * Math.sin(yaw) + z * Math.cos(yaw);
            double y1 = y * Math.cos(pitch) - z1 * Math.sin(pitch), z2 = y * Math.sin(pitch) + z1 * Math.cos(pitch);
            double f = H / 2.0 / Math.tan(Math.toRadians(35));
            // En Minecraft, mirando al sur (+z), el este (+x) queda a la izquierda.
            q[n++] = new float[] {(float) (W / 2.0 - x1 / z2 * f), (float) (H / 2.0 - y1 / z2 * f), u, v, r, g, b, a, (float) z2};
            if (n == 4) {
                n = 0;
                tri(q[0], q[1], q[2]);
                tri(q[0], q[2], q[3]);
            }
        }

        void tri(float[] a, float[] b, float[] c) {
            if (a[8] < 1 || b[8] < 1 || c[8] < 1) return;
            float area = (b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1]);
            if (Math.abs(area) < 1e-6) return;
            int x0 = (int) Math.max(0, Math.min(a[0], Math.min(b[0], c[0]))), x1 = (int) Math.min(W - 1, Math.max(a[0], Math.max(b[0], c[0])) + 1);
            int y0 = (int) Math.max(0, Math.min(a[1], Math.min(b[1], c[1]))), y1 = (int) Math.min(H - 1, Math.max(a[1], Math.max(b[1], c[1])) + 1);
            for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
                float px = x + 0.5F, py = y + 0.5F;
                float wb = ((px - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (py - a[1])) / area;
                float wc = ((b[0] - a[0]) * (py - a[1]) - (px - a[0]) * (b[1] - a[1])) / area;
                float wa = 1 - wb - wc;
                if (wa < 0 || wb <= 0 || wc < 0) continue;
                float[] m = new float[8];
                for (int k = 2; k < 8; k++) m[k] = wa * a[k] + wb * b[k] + wc * c[k];
                int t = im.getRGB(Math.clamp((int) (m[2] * im.getWidth()), 0, im.getWidth() - 1), Math.clamp((int) (m[3] * im.getHeight()), 0, im.getHeight() - 1));
                float al = (t >>> 24) / 255F * m[7];
                int p = (y * W + x) * 3;
                luz[p] += (t >> 16 & 255) / 255F * m[4] * al;
                luz[p + 1] += (t >> 8 & 255) / 255F * m[5] * al;
                luz[p + 2] += (t & 255) / 255F * m[6] * al;
            }
        }
    }
}
