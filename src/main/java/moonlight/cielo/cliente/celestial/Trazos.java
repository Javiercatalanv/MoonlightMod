package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import moonlight.cielo.MoonLightCielo;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Las piezas con que se arman los efectos: láminas de los atlas de ChatGPT y volúmenes de verdad. Todo lleva textura y luz propia.
 * Minecraft cierra un pincel al pedir otro: por eso cada pieza usa uno solo, y quien las junta dibuja por capas.
 */
final class Trazos {
    private static final ResourceLocation LISO = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    /** Suma luz a lo que hay detrás, y se ve por las dos caras. El color ya va multiplicado por su fuerza. */
    static final RenderType LUZ = Tipos.LUZ;
    static final RenderType SOLIDO = RenderType.entityCutoutNoCull(LISO);
    static final RenderType VELO = RenderType.entityTranslucentEmissive(LISO);
    /**
     * Los avisos del piso. No es emisivo a propósito: MakeUp multiplica lo emisivo hasta dejarlo blanco, y se perdían el color y el dibujo
     * de cada ataque. Con la luz al máximo, sin shaders se ve igual.
     */
    static final RenderType AVISO = RenderType.entityTranslucent(LISO);

    /** Con shaders lo que no es emisivo queda más apagado: el relleno de los avisos lleva más cuerpo para compensarlo. */
    static float cuerpo(float fuerza) {
        return moonlight.cielo.cliente.Shaders.activos() ? Math.min(0.92F, fuerza * 1.6F) : fuerza;
    }
    /** Transparente y con luz propia, pero sin tapar lo que se dibuje después detrás: no escribe profundidad. */
    static final RenderType VIDRIO = Tipos.VIDRIO;
    private static final Map<String, RenderType> ATLAS = new ConcurrentHashMap<>();
    static final int CUADROS = 16;

    private Trazos() {}

    /** Lo mismo que `RenderType.eyes`, que ocultaría la mitad de cada cinta. */
    private static final class Tipos extends RenderStateShard {
        static final RenderType LUZ = RenderType.create("moonlight_luz", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true,
            RenderType.CompositeState.builder().setShaderState(RENDERTYPE_EYES_SHADER).setTextureState(new TextureStateShard(LISO, false, false))
                .setTransparencyState(ADDITIVE_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        static final RenderType VIDRIO = RenderType.create("moonlight_vidrio", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true,
            RenderType.CompositeState.builder().setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER).setTextureState(new TextureStateShard(LISO, false, false))
                .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY)
                .setWriteMaskState(COLOR_WRITE).createCompositeState(false));

        private Tipos() {
            super("moonlight_luz", () -> {}, () -> {});
        }
    }

    /** Un atlas de 16 dibujos en cuatro filas. */
    static RenderType atlas(String cual) {
        return ATLAS.computeIfAbsent(cual, n -> RenderType.entityTranslucentEmissive(MoonLightCielo.id("textures/entity/aelyra_fx_" + n + ".png")));
    }

    static int color(int rgb, float fuerza) {
        return Math.round(255 * Mth.clamp(fuerza, 0, 1)) << 24 | rgb & 0xFFFFFF;
    }

    /** Para `LUZ`: ahí la fuerza no es transparencia, es cuánto brilla. */
    static int luz(int rgb, float fuerza) {
        float f = Mth.clamp(fuerza, 0, 1);
        return 0xFF000000 | Math.round((rgb >> 16 & 255) * f) << 16 | Math.round((rgb >> 8 & 255) * f) << 8 | Math.round((rgb & 255) * f);
    }

    static Filigranas.Luz filigrana(VertexConsumer pincel, PoseStack pose) {
        return (p, rgb, f) -> punto(pincel, pose, p.x(), p.y(), p.z(), .5F, .5F, luz(rgb, (float) f));
    }

    static void punto(VertexConsumer pincel, PoseStack pose, double x, double y, double z, float u, float v, int color) {
        pincel.addVertex(pose.last(), (float) x, (float) y, (float) z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    /** Un punto de la celda `cuadro`, de 0 a 1 en cada sentido, sin tocar a la vecina. */
    static void celda(VertexConsumer pincel, PoseStack pose, double x, double y, double z, int cuadro, float u, float v, int color) {
        int c = Mth.clamp(cuadro, 0, CUADROS - 1);
        punto(pincel, pose, x, y, z, (c % 4 * 128 + 0.5F + 127 * u) / 512, (c / 4 * 128 + 0.5F + 127 * v) / 512, color);
    }

    /** Acostado sobre el piso, del centro al borde `r`. */
    static void acostado(VertexConsumer pincel, PoseStack pose, double r, double y, int cuadro, int color) {
        celda(pincel, pose, -r, y, -r, cuadro, 0, 0, color);
        celda(pincel, pose, -r, y, r, cuadro, 0, 1, color);
        celda(pincel, pose, r, y, r, cuadro, 1, 1, color);
        celda(pincel, pose, r, y, -r, cuadro, 1, 0, color);
    }

    /** De pie en el plano XY. */
    static void parado(VertexConsumer pincel, PoseStack pose, double ancho, double abajo, double arriba, int cuadro, int color) {
        celda(pincel, pose, -ancho, arriba, 0, cuadro, 0, 0, color);
        celda(pincel, pose, -ancho, abajo, 0, cuadro, 0, 1, color);
        celda(pincel, pose, ancho, abajo, 0, cuadro, 1, 1, color);
        celda(pincel, pose, ancho, arriba, 0, cuadro, 1, 0, color);
    }

    /** Un cristal de ocho caras, con unas más claras que otras para que se lea su volumen. */
    static void cristal(VertexConsumer pincel, PoseStack pose, double ancho, double alto, int claro, int oscuro) {
        for (int g = 0; g < 4; g++) {
            double a = g * Math.PI / 2, b = a + Math.PI / 2;
            for (int s = -1; s <= 1; s += 2) {
                int tono = (g + (s > 0 ? 0 : 1)) % 2 == 0 ? claro : oscuro;
                punto(pincel, pose, Math.sin(a) * ancho, 0, Math.cos(a) * ancho, 0.5F, 0.5F, tono);
                punto(pincel, pose, Math.sin(b) * ancho, 0, Math.cos(b) * ancho, 0.5F, 0.5F, tono);
                punto(pincel, pose, 0, alto * s, 0, 0.5F, 0.5F, tono);
                punto(pincel, pose, 0, alto * s, 0, 0.5F, 0.5F, tono);
            }
        }
    }

    /** Un tubo de ocho lados a lo largo de +Z. */
    static void tubo(VertexConsumer pincel, PoseStack pose, double r0, double r1, double z0, double z1, int c0, int c1) {
        for (int g = 0; g < 8; g++) {
            double a = g * Math.PI / 4, b = a + Math.PI / 4;
            punto(pincel, pose, Math.cos(a) * r0, Math.sin(a) * r0, z0, 0.5F, 0.5F, c0);
            punto(pincel, pose, Math.cos(b) * r0, Math.sin(b) * r0, z0, 0.5F, 0.5F, c0);
            punto(pincel, pose, Math.cos(b) * r1, Math.sin(b) * r1, z1, 0.5F, 0.5F, c1);
            punto(pincel, pose, Math.cos(a) * r1, Math.sin(a) * r1, z1, 0.5F, 0.5F, c1);
        }
    }

    /** Media esfera apoyada en el piso: arriba se pierde y abajo se marca. */
    static void cupula(VertexConsumer pincel, PoseStack pose, double r, int rgb, float fuerza) {
        int gajos = 20, pisos = 6;
        for (int p = 0; p < pisos; p++) for (int g = 0; g < gajos; g++) for (int k = 0; k < 4; k++) {
            double e = (p + (k == 1 || k == 2 ? 1 : 0)) * Math.PI / 2 / pisos, a = (g + (k < 2 ? 0 : 1)) * 2 * Math.PI / gajos;
            punto(pincel, pose, Math.cos(e) * Math.sin(a) * r, Math.sin(e) * r, Math.cos(e) * Math.cos(a) * r, 0.5F, 0.5F, luz(rgb, fuerza * (float) (1 - 0.8 * Math.sin(e))));
        }
    }

    private static double comba(double largo, double s) {
        return -0.44 * largo * (s - 0.5) * (s - 0.5);
    }

    private static final int PARTES = 5;

    /** Las barbas de una pluma que apunta a +Z: dobladas hacia arriba a cada lado y curvadas a lo largo. */
    static void barbas(VertexConsumer pincel, PoseStack pose, double largo, int cuadro, float fuerza) {
        // En el atlas la pluma va en diagonal, de la base a la punta.
        float bu = 0.27F, bv = 0.86F, pu = 0.76F, pv = 0.11F, lu = 0.20F, lv = 0.13F;
        int blanco = color(0xFFFFFF, fuerza);
        for (int lado = -1; lado <= 1; lado += 2) for (int n = 0; n < PARTES; n++) for (int k = 0; k < 4; k++) {
            float s = (n + (k == 1 || k == 2 ? 1 : 0)) / (float) PARTES, afuera = k < 2 ? 0 : 1;
            celda(pincel, pose, lado * afuera * largo * 0.27, comba(largo, s) + afuera * largo * 0.11, (s - 0.5) * largo, cuadro,
                bu + (pu - bu) * s + lado * afuera * lu, bv + (pv - bv) * s + lado * afuera * lv, blanco);
        }
    }

    /** Y su raquis, con grosor, más fino hacia la punta. */
    static void raquis(VertexConsumer pincel, PoseStack pose, double largo, float fuerza) {
        for (int n = 0; n < PARTES; n++) {
            double s0 = n / (double) PARTES, s1 = (n + 1.0) / PARTES, y0 = comba(largo, s0), y1 = comba(largo, s1);
            double r0 = 0.035 * largo * (1 - 0.7 * s0), r1 = 0.035 * largo * (1 - 0.7 * s1);
            for (int g = 0; g < 4; g++) {
                double a = g * Math.PI / 2, b = a + Math.PI / 2;
                int tono = luz(g % 2 == 0 ? 0xFFF3C8 : 0xC79BFF, fuerza);
                punto(pincel, pose, Math.cos(a) * r0, y0 + Math.sin(a) * r0, (s0 - 0.5) * largo, 0.5F, 0.5F, tono);
                punto(pincel, pose, Math.cos(b) * r0, y0 + Math.sin(b) * r0, (s0 - 0.5) * largo, 0.5F, 0.5F, tono);
                punto(pincel, pose, Math.cos(b) * r1, y1 + Math.sin(b) * r1, (s1 - 0.5) * largo, 0.5F, 0.5F, tono);
                punto(pincel, pose, Math.cos(a) * r1, y1 + Math.sin(a) * r1, (s1 - 0.5) * largo, 0.5F, 0.5F, tono);
            }
        }
    }
}
