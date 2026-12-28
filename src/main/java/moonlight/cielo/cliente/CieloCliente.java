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
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Pinta el cometa y las constelaciones justo después del cielo, detrás de nubes y terreno. */
public final class CieloCliente {
    private static final ResourceLocation ESTELA = textura("cometa_estela");
    private static final ResourceLocation NUCLEO = textura("cometa_nucleo");
    private static final ResourceLocation ESTRELLA = textura("estrella");
    private static final ResourceLocation NUCLEO_ENTRADA = textura("cometa_entrada");
    private static final ResourceLocation VACIO = textura("grieta_vacio");
    private static final ResourceLocation CANTO = textura("grieta_canto");
    private static final ResourceLocation ONDA = textura("grieta_onda");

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
    public static void sumarLuz() {
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE,
            GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    public static void dejarDeSumar() {
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    static void dibujar(RenderLevelStageEvent evento) {
        var mundo = Minecraft.getInstance().level;
        if (mundo == null || estado == null || mundo.dimension() != Level.OVERWORLD) return;
        float parcial = evento.getPartialTick().getGameTimeDeltaPartialTick(false);
        // Aparece junto con las estrellas y se esconde con la lluvia.
        float luz = Math.min(1, mundo.getStarBrightness(parcial) * 2) * (1 - mundo.getRainLevel(parcial));
        if (luz <= 0.01F) return;
        // No enviar geometría del cielo a la GPU cuando la cámara está bajo techo.
        // Esto también funciona si un shader pack cambia el framebuffer o ignora su profundidad.
        var visible = VisibilidadCielo.crear(mundo, evento.getCamera());
        if (visible == null) return;

        float hora = Ciclo.hora(mundo.getDayTime()) + parcial;
        // La primera noche no hay cometa hasta que el cielo se rompe y él sale por la grieta.
        float grieta = Ciclo.grieta(estado.noche(), hora);
        if (estado.noche() == 1 && grieta < 0) {
            sumarLuz();
            try {
                dibujos(evento.getModelViewMatrix(), luz);
            } finally {
                dejarDeSumar();
            }
            return;
        }
        boolean saliendo = grieta >= 0 && grieta < Estela.FIN_ENTRADA;
        float natural = estado.largo() <= 1 ? 1 : (estado.noche() - 1F) / (estado.largo() - 1F);
        float avance = saliendo ? Math.max(natural, Estela.empuje(grieta)) : natural;
        boolean ultima = estado.noche() == estado.largo();
        float quiebre = !ultima ? 0
            : Math.clamp((hora - Ciclo.CAIDA_DESDE) / (Ciclo.CAIDA_HASTA - Ciclo.CAIDA_DESDE), 0F, 1F);
        // El tiempo se corta cada tanto para no perder precisión en mundos viejos.
        float segundos = (mundo.getGameTime() % 240_000 + parcial) / 20F;
        var matriz = evento.getModelViewMatrix();

        sumarLuz();
        try {
            if (grieta >= 0 && grieta < Estela.FIN_GRIETA) {
                float fuerza = Math.max(luz, 0.85F * (1 - mundo.getRainLevel(parcial)));
                pintar(VACIO, matriz, visible, salida -> Estela.vacio(grieta, hora, fuerza, salida));
                pintar(ESTRELLA, matriz, visible, salida -> Estela.grieta(grieta, hora, fuerza, salida));
                pintar(CANTO, matriz, visible, salida -> Estela.canto(grieta, hora, fuerza, salida));
                pintar(ONDA, matriz, visible, salida -> Estela.ondas(grieta, hora, fuerza, salida));
                pintar(NUCLEO, matriz, visible, salida -> Estela.fogonazo(grieta, hora, fuerza, salida));
            }
            if (saliendo) {
                pintar(ESTELA, matriz, visible, salida -> Estela.colaEntrada(grieta, avance, hora, segundos, luz, salida));
                pintar(NUCLEO_ENTRADA, matriz, visible, salida -> Estela.nucleoEntrada(grieta, avance, hora, segundos, luz, true, salida));
                pintar(NUCLEO, matriz, visible, salida -> Estela.nucleoEntrada(grieta, avance, hora, segundos, luz, false, salida));
            } else {
                pintar(ESTELA, matriz, visible, salida -> Estela.cola(avance, hora, quiebre, segundos, luz, salida));
                pintar(NUCLEO, matriz, visible, salida -> Estela.nucleo(avance, hora, quiebre, segundos, luz, salida));
                if (quiebre > 0 && quiebre < 1)
                    pintar(NUCLEO_ENTRADA, matriz, visible, salida -> Estela.fragmentos(hora, quiebre, segundos, luz, salida));
            }
            dibujos(matriz, luz);
        } finally {
            dejarDeSumar();
        }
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

    public static void pintar(ResourceLocation textura, Matrix4f matriz, Consumer<Estela.Salida> forma) {
        pintar(textura, matriz, null, forma);
    }

    /** Envía cuadros completos; los tapados no llegan al buffer ni al shader. */
    static void pintar(ResourceLocation textura, Matrix4f matriz, VisibilidadCielo visible, Consumer<Estela.Salida> forma) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, textura);
        BufferBuilder trazo = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        if (visible == null) {
            forma.accept((x, y, z, u, v, r, g, b, a) ->
                trazo.addVertex(matriz, x, y, z).setUv(u, v).setColor(r * a, g * a, b * a, 1F));
        } else {
            // Estela.Salida emite grupos de cuatro. Guardamos solo un cuadro
            // y lo aceptamos entero cuando sus direcciones no están tapadas.
            var cuadro = new float[4][8];
            int[] n = {0};
            forma.accept((x, y, z, u, v, r, g, b, a) -> {
                float[] p = cuadro[n[0]++];
                p[0] = x; p[1] = y; p[2] = z; p[3] = u; p[4] = v;
                p[5] = r * a; p[6] = g * a; p[7] = b * a;
                if (n[0] == 4) {
                    if (visible.cuadro(cuadro)) for (float[] q : cuadro) {
                        trazo.addVertex(matriz, q[0], q[1], q[2]).setUv(q[3], q[4]).setColor(q[5], q[6], q[7], 1F);
                    }
                    n[0] = 0;
                }
            });
        }
        // Vacío devuelve nada: también cuando todos los cuadros están tapados.
        var hecho = trazo.build();
        if (hecho != null) BufferUploader.drawWithShader(hecho);
    }

    private static ResourceLocation textura(String nombre) {
        return MoonLightCielo.id("textures/environment/" + nombre + ".png");
    }
}
