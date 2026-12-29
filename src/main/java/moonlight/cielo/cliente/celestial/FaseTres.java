package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Astros;
import moonlight.cielo.logica.celestial.Juicio;
import moonlight.cielo.logica.celestial.PlanoSantuario;
import moonlight.cielo.logica.celestial.Zona;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Juicio Celestial y Órbita de Destrucción. DIBUJO PROVISIONAL, para poder jugarlos: los efectos y los cuerpos definitivos los hace ChatGPT.
 * Lo que tienen que respetar es de dónde salen las medidas: `Juicio.sombras` y `Astros.cuerpo`, las mismas con que pega el servidor.
 */
final class FaseTres {
    private static final int NOCHE = 0x0B1030, CELESTE = 0x8FE3FF, SOL = 0xF5B53C, BRASA = 0x5A2E08, CLARO = 0xF2F8FF;
    private static final int[] CUERPOS = {0xF4C65A, 0xE7ECFF, 0xC08BFF, 0xFF9C5C};
    /** El relieve bajo las sombras, una sola vez por ataque. */
    private static int serie = -1, deQuien = -1;
    private static List<Zona> sombras = List.of();
    private static final Map<Integer, float[][]> PISOS = new HashMap<>();
    private static List<double[]> soles = List.of();

    private FaseTres() {}

    static void dibujar(Aelyra quien, Vec3 aqui, float parcial, PoseStack pose, MultiBufferSource pinceles) {
        var accion = quien.accion();
        if (accion != Accion.JUICIO && accion != Accion.ORBITAS) return;
        var centro = quien.estado().origen();
        float t = quien.tiempo(parcial);
        pose.pushPose();
        pose.translate(centro.x - aqui.x, centro.y - aqui.y, centro.z - aqui.z);
        if (accion == Accion.JUICIO) juicio(quien, t, pose, pinceles);
        else orbitas(Astros.fase(quien.estado().semilla()), t, pose, pinceles);
        pose.popPose();
    }

    // ------------------------------------------------------------- el juicio

    private static void juicio(Aelyra quien, float t, PoseStack pose, MultiBufferSource pinceles) {
        int cual = Juicio.cual(quien.estado().semilla());
        if (serie != quien.estado().serie() || deQuien != quien.getId()) {
            serie = quien.estado().serie();
            deQuien = quien.getId();
            PISOS.clear();
            var centro = quien.estado().origen();
            var nuevas = new ArrayList<Zona>();
            for (var s : Juicio.sombras(cual)) {
                nuevas.add(s);
                PISOS.put(s.numero(), ZonasPiso.medir(quien, new Zona(s.numero(), s.accion(), s.forma(), s.x() + centro.x, centro.y, s.z() + centro.z, s.rumbo(), s.ancho(), s.largo(), 0, 1, 1)));
            }
            sombras = nuevas;
            var marcas = new ArrayList<double[]>();
            for (int x = -48; x <= 48; x += 6) for (int z = -48; z <= 48; z += 6) {
                double mx = x + (z / 6 % 2 == 0 ? 0 : 3);
                boolean fuera = Math.hypot(mx, z) < PlanoSantuario.RADIO - 2;
                for (int g = 0; fuera && g < 8; g++) if (Juicio.protege(mx + Math.sin(g * Math.PI / 4) * 1.3, z + Math.cos(g * Math.PI / 4) * 1.3, cual)) fuera = false;
                if (fuera) marcas.add(new double[] {mx, z});
            }
            soles = marcas;
        }
        float aviso = Accion.JUICIO.aviso, fin = aviso + Accion.JUICIO.ejecuta;
        float crece = Mth.clamp(t / aviso, 0, 1), queda = 1 - Mth.clamp((t - fin) / 12, 0, 1);
        boolean quema = Juicio.quema((int) t);
        double a = Math.toRadians(Juicio.RUMBOS[cual]), ux = -Math.sin(a), uz = Math.cos(a);
        if (queda > 0) {
            var piso = pinceles.getBuffer(Trazos.AVISO);
            // Afuera, soles que crecen: ahí quema. Adentro, lunas: ahí se está a salvo.
            for (var s : soles) sol(piso, pose, s[0], s[1], 0.35 + 1.05 * crece, t < Juicio.ULTIMO ? 0.75F * queda : (0.75F + 0.2F * Mth.sin(t * 0.9F)) * queda);
            for (var s : sombras) sombra(piso, pose, s, PISOS.get(s.numero()), t, queda);
        }
        // La estrella, baja en el horizonte de donde viene la luz.
        double lejos = 88, alto = lejos * Math.tan(Math.toRadians(27)) * (0.45 + 0.55 * Math.min(1, t / 40));
        float brilla = quema ? 1 : crece * 0.85F * queda;
        if (brilla > 0) {
            pose.pushPose();
            pose.translate(-ux * lejos, alto, -uz * lejos);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(t * 1.5F));
            var luz = pinceles.getBuffer(Trazos.LUZ);
            double r = 2.5 + 5.5 * crece + (quema ? 3 : 0);
            Trazos.cristal(luz, pose, r, r, Trazos.luz(0xFFF1C4, brilla), Trazos.luz(0xFFD98A, brilla));
            Trazos.cristal(luz, pose, r * 0.35, r * 2.6, Trazos.luz(0xFFE3A0, 0.6F * brilla), Trazos.luz(0xFFC766, 0.6F * brilla));
            pose.popPose();
        }
        if (quema || t >= fin && queda > 0) {
            // Suma luz por debajo de las sombras: adentro no se ve.
            var luz = pinceles.getBuffer(Trazos.LUZ);
            int color = Trazos.luz(0xFFD27A, 0.55F * queda);
            disco(luz, pose, 0, PlanoSantuario.RADIO - 1, 0.05, 48, color);
        }
    }

    private static void sol(VertexConsumer pincel, PoseStack pose, double x, double z, double r, float fuerza) {
        for (int g = 0; g < 4; g++) {
            double a = g * Math.PI / 4;
            for (int capa = 0; capa < 2; capa++) {
                double l = r * (capa == 0 ? 1.25 : 1), w = r * (capa == 0 ? 0.30 : 0.16), y = 0.055 + capa * 0.012;
                int color = Trazos.color(capa == 0 ? BRASA : SOL, fuerza);
                Trazos.punto(pincel, pose, x + Math.sin(a) * l, y, z + Math.cos(a) * l, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, x + Math.cos(a) * w, y, z - Math.sin(a) * w, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, x - Math.sin(a) * l, y, z - Math.cos(a) * l, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, x - Math.cos(a) * w, y, z + Math.sin(a) * w, 0.5F, 0.5F, color);
            }
        }
    }

    /** La faja entera, con el borde donde de verdad termina. */
    private static void sombra(VertexConsumer pincel, PoseStack pose, Zona s, float[][] piso, float t, float queda) {
        pose.pushPose();
        pose.translate(s.x(), 0, s.z());
        double m = s.ancho(), l = s.largo();
        float entra = Math.min(1, t / 8) * queda;
        ZonasPiso.franja(pose, pincel, s, piso, 0, l, -m, m, 0.09F, rgb(NOCHE), 0.80F * entra);
        for (int lado = -1; lado <= 1; lado += 2) {
            ZonasPiso.franja(pose, pincel, s, piso, 0, l, lado * (m - 0.34), lado * m, 0.10F, rgb(NOCHE), entra);
            ZonasPiso.franja(pose, pincel, s, piso, 0, l, lado * (m - 0.27), lado * (m - 0.07), 0.11F, rgb(CELESTE), entra);
        }
        ZonasPiso.franja(pose, pincel, s, piso, l - 0.27, l - 0.07, -m, m, 0.11F, rgb(CELESTE), entra);
        double a = Math.toRadians(s.rumbo()), ux = -Math.sin(a), uz = Math.cos(a), r = m * 0.42;
        for (double d = 7; d < l - 2; d += 7) {
            float y = ZonasPiso.alto(piso, d / l * (piso.length - 1), 0) + 0.12F;
            luna(pincel, pose, ux * d, y, uz * d, r, entra);
        }
        pose.popPose();
    }

    private static void luna(VertexConsumer pincel, PoseStack pose, double x, double y, double z, double r, float fuerza) {
        int color = Trazos.color(CLARO, fuerza), partes = 8;
        for (int n = 0; n < partes; n++) {
            double a0 = Math.PI * (0.12 + 1.76 * n / partes), a1 = Math.PI * (0.12 + 1.76 * (n + 1) / partes);
            double g0 = 0.62 * Math.sin(Math.PI * n / partes), g1 = 0.62 * Math.sin(Math.PI * (n + 1) / partes);
            Trazos.punto(pincel, pose, x + Math.sin(a0) * r, y, z + Math.cos(a0) * r, 0.5F, 0.5F, color);
            Trazos.punto(pincel, pose, x + Math.sin(a1) * r, y, z + Math.cos(a1) * r, 0.5F, 0.5F, color);
            Trazos.punto(pincel, pose, x + Math.sin(a1) * r * (1 - g1), y, z + Math.cos(a1) * r * (1 - g1), 0.5F, 0.5F, color);
            Trazos.punto(pincel, pose, x + Math.sin(a0) * r * (1 - g0), y, z + Math.cos(a0) * r * (1 - g0), 0.5F, 0.5F, color);
        }
    }

    private static float[] rgb(int color) {
        return new float[] {(color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F};
    }

    // ------------------------------------------------------------- las órbitas

    private static void orbitas(double fase, float t, PoseStack pose, MultiBufferSource pinceles) {
        float entra = Mth.clamp(t / 8, 0, 1), queda = 1 - Mth.clamp((t - Astros.FIN) / 12, 0, 1);
        if (queda <= 0) return;
        boolean gira = Astros.pega(t);
        var piso = pinceles.getBuffer(Trazos.AVISO);
        for (int n = 0; n < Astros.anillos(); n++) {
            double r = Astros.radio(n, t), sigue = Astros.sigue(n, t);
            int gajos = 24 + 16 * n;
            // Por donde pasan ahora: la faja mide lo que mide un cuerpo.
            disco(piso, pose, Math.max(0, r - Astros.RADIO), r + Astros.RADIO, 0.055, gajos, Trazos.color(CUERPOS[n], Trazos.cuerpo(0.13F) * entra * queda));
            for (int s = -1; s <= 1; s += 2) disco(piso, pose, Math.max(0, r + s * Astros.RADIO - 0.08), Math.max(0, r + s * Astros.RADIO + 0.08), 0.065, gajos, Trazos.color(CUERPOS[n], 0.7F * entra * queda));
            // Por donde van a pasar: cortada, y late.
            if (sigue >= 0) for (int g = 0; g < gajos; g += 2) for (int s = -1; s <= 1; s += 2) {
                double borde = Math.max(0.1, sigue + s * Astros.RADIO);
                gajo(piso, pose, borde - 0.16, borde + 0.16, 0.075, g, gajos, Trazos.color(CLARO, 0.65F + 0.3F * Mth.sin(t * 0.7F)));
            }
            sentido(piso, pose, n, r, t, gira, entra * queda);
        }
        for (int n = 0; n < Astros.anillos(); n++) for (int c = 0; c < Astros.cuerpos(n); c++) {
            var p = Astros.cuerpo(n, c, t, fase);
            pose.pushPose();
            pose.translate(p[0], 0, p[1]);
            // El círculo del piso es, exacto, donde pega.
            disco(piso, pose, 0, Astros.RADIO, 0.085, 20, Trazos.color(CUERPOS[n], (gira ? 0.75F : 0.45F) * entra * queda));
            disco(piso, pose, Astros.RADIO - 0.3, Astros.RADIO, 0.095, 20, Trazos.color(NOCHE, 0.95F * entra * queda));
            disco(piso, pose, Astros.RADIO - 0.22, Astros.RADIO - 0.08, 0.105, 20, Trazos.color(CLARO, 0.95F * entra * queda));
            pose.popPose();
        }
        // Mientras avisan son transparentes; al empezar a girar se vuelven sólidos.
        var bola = pinceles.getBuffer(gira || t >= Astros.FIN ? Trazos.SOLIDO : Trazos.VIDRIO);
        for (int n = 0; n < Astros.anillos(); n++) for (int c = 0; c < Astros.cuerpos(n); c++) {
            var p = Astros.cuerpo(n, c, t, fase);
            pose.pushPose();
            pose.translate(p[0], 1.5, p[1]);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(Astros.sentido(n) * t * 4));
            esfera(bola, pose, Astros.RADIO * (gira ? 1 : entra * queda), CUERPOS[n], gira || t >= Astros.FIN ? 1 : 0.55F);
            pose.popPose();
        }
    }

    /** Puntas que dicen hacia dónde gira cada anillo, antes de que empiece. */
    private static void sentido(VertexConsumer pincel, PoseStack pose, int anillo, double r, float t, boolean gira, float fuerza) {
        int cuantas = 4 + 4 * anillo, s = Astros.sentido(anillo);
        for (int n = 0; n < cuantas; n++) {
            double a = 2 * Math.PI * n / cuantas + s * t * 0.012, largo = s * 0.9 / Math.max(3, r), ancho = 0.55;
            int color = Trazos.color(gira ? NOCHE : CLARO, (gira ? 0.5F : 0.85F) * fuerza);
            for (int lado = -1; lado <= 1; lado += 2) {
                double r1 = r + lado * ancho;
                Trazos.punto(pincel, pose, Math.sin(a + largo) * r, 0.08, Math.cos(a + largo) * r, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, Math.sin(a) * r1, 0.08, Math.cos(a) * r1, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, Math.sin(a - largo * 0.45) * r1, 0.08, Math.cos(a - largo * 0.45) * r1, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, Math.sin(a + largo * 0.55) * r, 0.08, Math.cos(a + largo * 0.55) * r, 0.5F, 0.5F, color);
            }
        }
    }

    private static void esfera(VertexConsumer pincel, PoseStack pose, double r, int rgb, float fuerza) {
        int pisos = 7, gajos = 14;
        for (int p = 0; p < pisos; p++) for (int g = 0; g < gajos; g++) {
            float claro = 0.62F + 0.38F * (p + 0.5F) / pisos + ((p * 5 + g * 3) % 7 == 0 ? -0.16F : 0);
            int color = Trazos.color(DibujoCerrojo.tono(rgb, Math.clamp(claro, 0, 1)), fuerza);
            for (int k = 0; k < 4; k++) {
                double e = -Math.PI / 2 + (p + (k == 1 || k == 2 ? 1 : 0)) * Math.PI / pisos, a = (g + (k < 2 ? 0 : 1)) * 2 * Math.PI / gajos;
                Trazos.punto(pincel, pose, Math.cos(e) * Math.sin(a) * r, Math.sin(e) * r, Math.cos(e) * Math.cos(a) * r, 0.5F, 0.5F, color);
            }
        }
    }

    private static void disco(VertexConsumer pincel, PoseStack pose, double desde, double hasta, double y, int gajos, int color) {
        for (int g = 0; g < gajos; g++) gajo(pincel, pose, desde, hasta, y, g, gajos, color);
    }

    private static void gajo(VertexConsumer pincel, PoseStack pose, double desde, double hasta, double y, int g, int gajos, int color) {
        for (int k = 0; k < 4; k++) {
            double a = (g + (k < 2 ? 0 : 1)) * 2 * Math.PI / gajos, d = k == 1 || k == 2 ? hasta : desde;
            Trazos.punto(pincel, pose, Math.sin(a) * d, y, Math.cos(a) * d, 0.5F, 0.5F, color);
        }
    }
}
