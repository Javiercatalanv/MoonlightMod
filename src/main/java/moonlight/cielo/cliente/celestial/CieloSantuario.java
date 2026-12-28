package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Random;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.cliente.CieloCliente;
import moonlight.cielo.logica.Estela;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * PROVISORIO: el cielo del santuario, con texturas que ya tenía el mod. Una luna gigantesca detrás del trono, estrellas y,
 * bajo la plataforma, un mar de bruma con las nubes del juego. El definitivo reemplaza esta clase entera.
 */
public final class CieloSantuario extends DimensionSpecialEffects {
    public static final ResourceLocation CUAL = MoonLightCielo.id("santuario_lunar");
    private static final ResourceLocation LUNA = MoonLightCielo.id("textures/environment/luna_grande.png");
    private static final ResourceLocation ESTRELLA = MoonLightCielo.id("textures/environment/estrella.png");
    /** Altura en grados y su color. Abajo está claro: son las nubes vistas desde arriba. */
    private static final float[][] CIELO = {{-90, .46F, .48F, .66F}, {-30, .40F, .42F, .62F}, {-8, .34F, .34F, .56F}, {2, .24F, .22F, .46F},
        {16, .11F, .11F, .30F}, {45, .04F, .05F, .17F}, {90, .02F, .03F, .10F}};
    private static final int VUELTA = 24;
    private static final float[][] ESTRELLAS = new float[700][];

    static {
        var azar = new Random(2027);
        int[] colores = {0xFFFFFF, 0xFFFFFF, 0xC9F0FF, 0xFFF6D8};
        for (int n = 0; n < ESTRELLAS.length; n++) {
            float rumbo, alto;
            // Ninguna delante de la luna.
            do {
                rumbo = azar.nextFloat() * 360;
                alto = (float) Math.toDegrees(Math.asin(azar.nextDouble()));
            } while (Math.hypot((rumbo - 180) * Math.cos(Math.toRadians(alto)), alto - 27) < 21);
            ESTRELLAS[n] = new float[] {rumbo, alto, 0.18F + 0.9F * (float) Math.pow(azar.nextDouble(), 7),
                0.35F + 0.65F * azar.nextFloat(), colores[azar.nextInt(colores.length)], azar.nextFloat() * 6};
        }
    }

    public CieloSantuario() {
        // Las nubes del juego, unos 35 bloques bajo el piso.
        super(92, true, SkyType.NONE, false, false);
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
        float segundos = (ticks % 240_000 + parcial) / 20F;
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        var domo = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int franja = 0; franja < CIELO.length - 1; franja++) for (int n = 0; n < VUELTA; n++) for (int punta = 0; punta < 4; punta++) {
            var c = CIELO[franja + (punta < 2 ? 0 : 1)];
            double giro = (n + (punta == 1 || punta == 2 ? 1 : 0)) * Math.PI * 2 / VUELTA, alto = Math.toRadians(c[0]);
            domo.addVertex(matriz, (float) (Math.cos(alto) * Math.sin(giro)) * 100, (float) Math.sin(alto) * 100, (float) (Math.cos(alto) * Math.cos(giro)) * 100)
                .setColor(c[1], c[2], c[3], 1F);
        }
        BufferUploader.drawWithShader(domo.buildOrThrow());
        CieloCliente.sumarLuz();
        try {
            CieloCliente.pintar(ESTRELLA, matriz, salida -> {
                for (var e : ESTRELLAS) Estela.astro(e[0], e[1], e[2], e[3] * (0.8F + 0.2F * Mth.sin(segundos * 1.4F + e[5])), (int) e[4], salida);
            });
            // Al norte, detrás del trono.
            CieloCliente.pintar(LUNA, matriz, salida -> Estela.astro(180, 27, 33, 1, 0xFFF6E4, salida));
        } finally {
            CieloCliente.dejarDeSumar();
        }
        return true;
    }
}
