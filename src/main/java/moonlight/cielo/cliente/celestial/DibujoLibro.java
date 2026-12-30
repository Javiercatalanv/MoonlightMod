package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import moonlight.cielo.logica.GiroLibro;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** El grimorio de los soberanos en volumen: abriéndose, cerrándose, en la mano, y el doblez de sus hojas. Modelo y clips de Arte 17-20. */
public final class DibujoLibro {
    /** El de la pantalla lleva todo el relieve. El de la mano es el mismo con menos cubos. */
    private static final String GRANDE = "grimorio", CHICO = "grimorio_ligero";
    /** Lo que duran `ABRIR` y `CERRAR`. */
    public static final float ABRE = 14;
    /** El modelo mide 28 × 19 abierto, y el pliego de la pantalla 296 × 192. */
    private static final float ANCHO = 296 / 28F, ALTO = 192 / 19F, HONDO = 10;
    /** Las ocho partes de una hoja, del lomo al canto. */
    public static final int PARTES = 8;
    private static final float[] LARGOS = {2.0575F, 1.6475F, 1.6475F, 1.6475F, 1.6475F, 1.6475F, 1.6475F, 1.6475F};

    /** Cuántos ticks pasaron desde el cuadro anterior. Va aparte del juego, que puede estar en pausa; las pruebas lo cambian para detenerlo. */
    public static java.util.function.Supplier<Float> reloj = () -> {
        var juego = Minecraft.getInstance();
        float paso = juego.getTimer().getRealtimeDeltaTicks();
        // Con cuadros de más de siete ticks Minecraft responde medio: a menos de tres por segundo, el libro no terminaba nunca de abrirse.
        return paso == 0.5F && juego.getFps() < 4 ? 7 : paso;
    };

    private DibujoLibro() {}

    /** `t` va de 0, cerrado, a 14, abierto. El centro de lo que se ve queda siempre en `x`, `y`. */
    public static void abriendo(GuiGraphics pintor, float x, float y, float t) {
        libro(pintor, x, y, "ABRIR", t, Mth.clamp((t - 3) / (ABRE - 3), 0, 1), 1);
    }

    /** `va` de 0, cerrado, a 1, abierto. */
    private static void libro(GuiGraphics pintor, float x, float y, String clip, float t, float va, float escala) {
        float k = va * va * (3 - 2 * va);
        var modelo = Esqueleto.de(GRANDE).pose(clip, t);
        pintor.flush();
        var pose = pintor.pose();
        pose.pushPose();
        pose.translate(x, y, 150);
        pose.scale(ANCHO * 16 * escala, ALTO * 16 * escala, -HONDO * 16 * escala);
        // Cerrado se mira un poco de lado, para que se vea el lomo. Abierto queda de frente, donde van las páginas.
        pose.mulPose(Axis.YP.rotationDegrees(-16 * (1 - k)));
        pose.mulPose(Axis.XP.rotationDegrees(7 * (1 - k)));
        // El origen del modelo está en el lomo, con la altura de una criatura.
        pose.translate(-7 / 16F * (1 - k), -24 / 16F, -2.2F / 16 * (1 - k));
        Lighting.setupForEntityInInventory();
        pasadas(GRANDE, modelo, pose, pintor.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.6F);
        pintor.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
    }

    private static void pasadas(String cual, Esqueleto modelo, PoseStack pose, MultiBufferSource pinceles, int luz, int golpe, float brillo) {
        modelo.dibujar(pose, pinceles.getBuffer(RenderType.entityCutoutNoCull(DibujoAelyra.entidad(cual))), luz, golpe, -1);
        int gris = Mth.clamp((int) (255 * brillo), 0, 255), color = 0xFF000000 | gris << 16 | gris << 8 | gris;
        modelo.brillar(pose, pinceles.getBuffer(RenderType.eyes(DibujoAelyra.entidad(cual + "_brillo"))), hueso -> color);
    }

    /** En cualquiera de las dos manos, cerrado y con el latido de su luz. Las transformaciones de cada mano van en el modelo del objeto. */
    static void enMano(PoseStack pose, MultiBufferSource pinceles, int luz, int golpe) {
        float ahora = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime() % 24000 + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        var modelo = Esqueleto.de(CHICO).pose("CERRADO", ahora);
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.48);
        pose.scale(-0.75F, -0.75F, 0.75F);
        pose.translate(-7 / 16F, -24 / 16F, -2.2F / 16);
        pasadas(CHICO, modelo, pose, pinceles, luz, golpe, 0.45F + 0.2F * Mth.sin(ahora * Mth.TWO_PI / 80));
        pose.popPose();
    }

    /**
     * Por dónde va la hoja que se está pasando: `PARTES` + 1 puntos desde el lomo, cada uno con su distancia al lomo y su altura sobre
     * el libro, en largos de página. Salen de los mismos huesos que doblan la hoja del modelo.
     */
    public static float[][] doblez(int lado, float t) {
        var modelo = Esqueleto.de(GRANDE);
        modelo.quieto();
        modelo.sumar(lado > 0 ? "PASAR" : "VOLVER", Mth.clamp(t, 0, GiroLibro.DURA));
        float total = 0, giro = 0;
        for (float l : LARGOS) total += l;
        var puntos = new float[PARTES + 1][2];
        for (int n = 0; n < PARTES; n++) {
            giro += modelo.suma[modelo.hueso("hoja_" + n) * 9 + 4];
            puntos[n + 1][0] = puntos[n][0] + LARGOS[n] / total * Mth.cos(giro * Mth.DEG_TO_RAD);
            puntos[n + 1][1] = puntos[n][1] + LARGOS[n] / total * Math.max(0, Mth.sin(giro * Mth.DEG_TO_RAD));
        }
        return puntos;
    }

    // ------------------------------------------------------------- al cerrarlo

    private static float cierra = -1;

    /** Se cierra encima del juego, no antes de volver a él: quien lo cierra ya se puede mover. `t` es cuánto alcanzó a abrirse. */
    public static void cerrar(float t) {
        cierra = Mth.clamp(ABRE - t, 0, ABRE);
    }

    public static boolean cerrando() {
        return cierra >= 0;
    }

    @SubscribeEvent
    static void dibuja(RenderGuiEvent.Post evento) {
        if (cierra < 0) return;
        var juego = Minecraft.getInstance();
        cierra += reloj.get();
        if (cierra >= ABRE || juego.screen != null || juego.level == null || juego.options.hideGui) {
            cierra = -1;
            return;
        }
        var pintor = evento.getGuiGraphics();
        float va = cierra / ABRE;
        // Baja hacia la mano mientras se cierra.
        libro(pintor, pintor.guiWidth() / 2F, pintor.guiHeight() / 2F + va * va * pintor.guiHeight() * 0.75F, "CERRAR", cierra, Mth.clamp(1 - cierra / (ABRE - 3), 0, 1), 1 - 0.45F * va);
    }
}
