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

/** Cielo exclusivo del Santuario. Los astros usan tiempo del mundo, sin reloj acumulado. */
public final class CieloSantuario extends DimensionSpecialEffects {
    public static final ResourceLocation CUAL = MoonLightCielo.id("santuario_lunar");
    private static final ResourceLocation LUNA = MoonLightCielo.id("textures/environment/luna_santuario.png");
    private static final ResourceLocation ESTRELLA = MoonLightCielo.id("textures/environment/estrella.png");
    private static final ResourceLocation BLANCO = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    /** Altura en grados y su color. Abajo está claro: son las nubes vistas desde arriba. */
    private static final float[][] CIELO = {
        {-90,.53F,.52F,.79F}, {-28,.66F,.61F,.87F}, {-7,.88F,.65F,.86F},
        {0,.92F,.56F,.75F}, {6,.55F,.34F,.67F}, {14,.19F,.17F,.41F},
        {26,.043F,.078F,.23F}, {48,.018F,.046F,.16F}, {90,.014F,.018F,.083F}};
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
            } while (Math.hypot((rumbo - 180) * Math.cos(Math.toRadians(alto)), alto - 27) < 17);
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
        double tiempo = Orbitas.reloj(mundo.getGameTime(), parcial);
        float fase = (float) (tiempo * Math.PI / 2);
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
                for (var e : ESTRELLAS) Estela.astro(e[0], e[1], e[2], e[3] * (0.8F + 0.2F * Mth.sin(fase + e[5])), (int) e[4], salida);
            });
            // La opacidad del disco oculta los segmentos traseros y las estrellas.
            RenderSystem.defaultBlendFunc();
            anillos(matriz, tiempo, false);
            luna(matriz);
            anillos(matriz, tiempo, true);
        } finally {
            CieloCliente.dejarDeSumar();
        }
        return true;
    }

    private static void anillos(Matrix4f matriz, double tiempo, boolean frente) {
        // Con una textura blanca, aunque el color ya viene en la malla: los paquetes de shaders reemplazan por su propio cielo
        // todo lo que se dibuja sin textura, y los anillos no se veían.
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, BLANCO);
        var malla = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        Orbitas.dibujar(tiempo, frente, (x, y, color) ->
            malla.addVertex(matriz, (float)x, (float)(100 * Orbitas.SEN + y * Orbitas.COS),
                (float)(-100 * Orbitas.COS + y * Orbitas.SEN)).setUv(.5F, .5F)
                .setColor((color >>> 16) & 255, (color >>> 8) & 255, color & 255, color >>> 24));
        BufferUploader.drawWithShader(malla.buildOrThrow());
    }

    private static void luna(Matrix4f matriz) {
        // No el que además lleva color: ese descarta lo que tenga menos de 10 % de opacidad y cortaba el halo con un borde duro.
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, LUNA);
        var disco = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        for (int i = 0; i < 4; ++i) {
            float u = i == 1 || i == 2 ? 1 : 0, v = i < 2 ? 0 : 1;
            float y = (1 - 2*v) * Orbitas.LADO;
            disco.addVertex(matriz, (2*u - 1) * Orbitas.LADO,
                (float)(100 * Orbitas.SEN + y * Orbitas.COS), (float)(-100 * Orbitas.COS + y * Orbitas.SEN))
                .setUv(u,v);
        }
        BufferUploader.drawWithShader(disco.buildOrThrow());
    }
}
