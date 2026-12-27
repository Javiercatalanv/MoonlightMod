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
        // La primera noche no hay cometa hasta que el cielo se rompe y él sale por la grieta.
        float grieta = Ciclo.grieta(estado.noche(), hora);
        if (estado.noche() == 1 && grieta < 0) {
            sumarLuz();
            dibujos(evento.getModelViewMatrix(), luz);
            dejarDeSumar();
            return;
        }
        boolean saliendo = grieta >= 0 && grieta < 22;
        float atras = saliendo ? Estela.atras(grieta) : 0;
        float avance = saliendo ? Estela.empuje(grieta) : estado.largo() <= 1 ? 1 : (estado.noche() - 1F) / (estado.largo() - 1F);
        boolean ultima = estado.noche() == estado.largo();
        float quiebre = !ultima ? 0
            : Math.clamp((hora - Ciclo.CAIDA_DESDE) / (Ciclo.CAIDA_HASTA - Ciclo.CAIDA_DESDE), 0F, 1F);
        // El tiempo se corta cada tanto para no perder precisión en mundos viejos.
        float segundos = (mundo.getGameTime() % 240_000 + parcial) / 20F;
        var matriz = evento.getModelViewMatrix();

        sumarLuz();
        if (grieta >= 0 && grieta < 100) {
            float fuerza = Math.max(luz, 0.85F * (1 - mundo.getRainLevel(parcial)));
            pintar(ESTRELLA, matriz, salida -> Estela.grieta(grieta, fuerza, salida));
            pintar(NUCLEO, matriz, salida -> Estela.fogonazo(grieta, fuerza, salida));
        }
        if (grieta < 0 || grieta > Estela.SE_ROMPE) {
            pintar(ESTELA, matriz, salida -> Estela.cola(avance, atras, hora, quiebre, segundos, luz, salida));
            pintar(NUCLEO, matriz, salida -> Estela.nucleo(avance, atras, hora, quiebre, segundos, luz, salida));
        }
        dibujos(matriz, luz);
        dejarDeSumar();
    }

    private static void dibujos(Matrix4f matriz, float luz) {
        pintar(ESTRELLA, matriz, salida -> {
            for (int n = 0; n < dibujos.size(); n++) {
                Estela.estrellas(dibujos.get(n), n, luz * 0.8F, true, salida);
                Estela.estrellas(dibujos.get(n), n, luz, false, salida);
            }
        });
    }

    /** Cuánto tiembla la vista cuando el cielo se rompe, de 0 a 1. */
    static float temblor(float parcial) {
        var mundo = Minecraft.getInstance().level;
        if (mundo == null || estado == null || mundo.dimension() != Level.OVERWORLD) return 0;
        float s = Ciclo.grieta(estado.noche(), Ciclo.hora(mundo.getDayTime()) + parcial);
        if (s < 0 || s > 8) return 0;
        return s < Estela.SE_ROMPE ? 0.18F * s / Estela.SE_ROMPE : (float) Math.exp(-(s - Estela.SE_ROMPE) * 1.1);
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
