package moonlight.cielo.cliente;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Random;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.logica.Estela;
import moonlight.cielo.mar.Eclipse;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** El cielo del Mar de la Luna: una noche violeta con la luna enorme. Se apaga cuando está el Eclipse. */
final class CieloMar extends DimensionSpecialEffects {
    static final ResourceLocation CUAL = MoonLightCielo.id("mar_lunar");
    private static final ResourceLocation LUNA = MoonLightCielo.id("textures/environment/luna_grande.png");
    private static final ResourceLocation ESTRELLA = MoonLightCielo.id("textures/environment/estrella.png");
    private static final ResourceLocation ESTELA = MoonLightCielo.id("textures/environment/cometa_estela.png");
    /** Altura en grados y su color. Bajo el horizonte vuelve a oscurecer, como un mar. */
    private static final float[][] CIELO = {{-90, .02F, .03F, .09F}, {-25, .04F, .05F, .16F}, {-4, .20F, .15F, .40F}, {3, .30F, .20F, .50F},
        {18, .14F, .11F, .34F}, {45, .05F, .05F, .18F}, {90, .02F, .03F, .10F}};
    private static final int VUELTA = 24;
    private static final float[][] ESTRELLAS = new float[620][];

    private float luz = 1;

    static {
        var azar = new Random(1108);
        int[] colores = {0xFFFFFF, 0xFFFFFF, 0xC9F0FF, 0xC9A2F2, 0xFFF6D8};
        for (int n = 0; n < ESTRELLAS.length; n++) {
            // Repartidas parejo por la esfera, y muy pocas grandes.
            double altura = Math.toDegrees(Math.asin(azar.nextDouble() * 1.5 - 0.5));
            float porte = 0.18F + 0.9F * (float) Math.pow(azar.nextDouble(), 7);
            ESTRELLAS[n] = new float[] {azar.nextFloat() * 360, (float) altura, porte, 0.35F + 0.65F * azar.nextFloat(),
                colores[azar.nextInt(colores.length)], azar.nextFloat() * 6};
        }
    }

    CieloMar() {
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brillo) {
        return color;
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public boolean renderSky(ClientLevel mundo, int ticks, float parcial, Matrix4f matriz, Camera camara, Matrix4f proyeccion, boolean niebla,
        Runnable ponerNiebla) {
        var eclipses = mundo.getEntitiesOfClass(Eclipse.class, new net.minecraft.world.phys.AABB(camara.getBlockPosition()).inflate(96));
        boolean oscuro = eclipses.stream().anyMatch(cada -> cada.isAlive() && !cada.debil());
        luz = Mth.lerp(0.03F, luz, oscuro ? 0.08F : 1);
        float segundos = (ticks % 240_000 + parcial) / 20F;

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        var domo = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float fondo = 0.35F + 0.65F * luz;
        for (int franja = 0; franja < CIELO.length - 1; franja++) {
            for (int n = 0; n < VUELTA; n++) {
                for (int punta = 0; punta < 4; punta++) {
                    var c = CIELO[franja + (punta < 2 ? 0 : 1)];
                    double giro = (n + (punta == 1 || punta == 2 ? 1 : 0)) * Math.PI * 2 / VUELTA, alto = Math.toRadians(c[0]);
                    domo.addVertex(matriz, (float) (Math.cos(alto) * Math.sin(giro)) * 100, (float) Math.sin(alto) * 100,
                        (float) (Math.cos(alto) * Math.cos(giro)) * 100).setColor(c[1] * fondo, c[2] * fondo, c[3] * fondo, 1F);
                }
            }
        }
        BufferUploader.drawWithShader(domo.buildOrThrow());

        var visible = VisibilidadCielo.crear(mundo, camara);
        if (visible == null) {
            // El domo ya se dibujó: mantiene el fondo de la dimensión.
            CieloCliente.dejarDeSumar();
            return true;
        }
        CieloCliente.sumarLuz();
        try {
            CieloCliente.pintar(ESTRELLA, matriz, salida -> {
                for (var e : ESTRELLAS) {
                    float titila = 0.8F + 0.2F * Mth.sin(segundos * 1.4F + e[5]);
                    Estela.astro(e[0], e[1], e[2], e[3] * titila * luz, (int) e[4], salida);
                }
            });
            CieloCliente.pintar(ESTELA, matriz, visible, salida -> Estela.cola(1, 14000, 0, segundos * 0.5F, 0.42F * luz, salida));
            CieloCliente.pintar(LUNA, matriz, salida -> Estela.astro(-28, 30, 17, 0.12F + 0.88F * luz, 0xFFFFFF, salida));
        } finally {
            CieloCliente.dejarDeSumar();
        }
        return true;
    }
}
