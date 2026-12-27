package moonlight.cielo.cliente;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import java.util.function.Consumer;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Red;
import moonlight.cielo.logica.Ciclo;
import moonlight.cielo.logica.Estela;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Pinta el cometa y las constelaciones justo después del cielo, detrás de nubes y terreno. */
public final class CieloCliente {
    private static final ResourceLocation ESTELA = textura("cometa_estela");
    private static final ResourceLocation NUCLEO = textura("cometa_nucleo");
    private static final ResourceLocation ESTRELLA = textura("estrella");

    private static Red.Estado estado;
    private static List<List<Integer>> dibujos = List.of();

    private CieloCliente() {}

    public static void estado(Red.Estado nuevo) {
        estado = nuevo;
    }

    public static void cielo(Red.Cielo nuevo) {
        dibujos = nuevo.dibujos();
    }

    static void olvidar() {
        estado = null;
        dibujos = List.of();
    }

    /** Se suma el color tal cual, sin transparencia: el juego recorta la muy tenue y deja un borde. */
    static void sumarLuz() {
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE,
            GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    static void dejarDeSumar() {
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    static void dibujar(RenderLevelStageEvent evento) {
        var mundo = Minecraft.getInstance().level;
        if (mundo == null || estado == null || mundo.dimension() != Level.OVERWORLD
            || evento.getCamera().getFluidInCamera() != FogType.NONE) return;
        float parcial = evento.getPartialTick().getGameTimeDeltaPartialTick(false);
        // Aparece junto con las estrellas y se esconde con la lluvia.
        float luz = Math.min(1, mundo.getStarBrightness(parcial) * 2) * (1 - mundo.getRainLevel(parcial));
        if (luz <= 0.01F) return;

        float hora = Ciclo.hora(mundo.getDayTime()) + parcial;
        float avance = estado.largo() <= 1 ? 1 : (estado.noche() - 1F) / (estado.largo() - 1F);
        boolean ultima = estado.noche() == estado.largo();
        float quiebre = !ultima ? 0
            : Math.clamp((hora - Ciclo.CAIDA_DESDE) / (Ciclo.CAIDA_HASTA - Ciclo.CAIDA_DESDE), 0F, 1F);
        // El tiempo se corta cada tanto para no perder precisión en mundos viejos.
        float segundos = (mundo.getGameTime() % 240_000 + parcial) / 20F;
        var matriz = evento.getModelViewMatrix();

        sumarLuz();
        pintar(ESTELA, matriz, salida -> Estela.cola(avance, hora, quiebre, segundos, luz, salida));
        pintar(NUCLEO, matriz, salida -> Estela.nucleo(avance, hora, quiebre, segundos, luz, salida));
        pintar(ESTRELLA, matriz, salida -> {
            for (int n = 0; n < dibujos.size(); n++) {
                Estela.estrellas(dibujos.get(n), n, luz * 0.8F, true, salida);
                Estela.estrellas(dibujos.get(n), n, luz, false, salida);
            }
        });
        dejarDeSumar();
    }

    static void pintar(ResourceLocation textura, Matrix4f matriz, Consumer<Estela.Salida> forma) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, textura);
        BufferBuilder trazo = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        forma.accept((x, y, z, u, v, r, g, b, a) -> trazo.addVertex(matriz, x, y, z).setUv(u, v).setColor(r * a, g * a, b * a, 1F));
        // Vacío devuelve nada: pasa cuando nadie ha dibujado.
        var hecho = trazo.build();
        if (hecho != null) BufferUploader.drawWithShader(hecho);
    }

    private static ResourceLocation textura(String nombre) {
        return MoonLightCielo.id("textures/environment/" + nombre + ".png");
    }
}
