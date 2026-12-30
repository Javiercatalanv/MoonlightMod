package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Random;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.celestial.Santuario;
import net.minecraft.world.phys.AABB;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.cliente.CieloCliente;
import moonlight.cielo.cliente.Shaders;
import moonlight.cielo.logica.Estela;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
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

    /** El entorno de ahora. Durante la fase IV y el desenlace manda el eclipse; `queda` va de 1 a 0 mientras el cielo vuelve a ser el de siempre. */
    private record Vista(AmbienteSantuario luz, EclipseRegreso eclipse, double queda) {
        double sombra() {
            return eclipse == null ? 0 : eclipse.oscuridad() * queda;
        }

        void orbitas(double tiempo, boolean frente, Orbitas.Punto p) {
            if (eclipse != null) Orbitas.eclipse(eclipse, frente, p);
            else Orbitas.dibujar(tiempo, frente, luz::brillo, luz.ocaso() * (.68 + .32*luz.pulso()), luz.llamada(), p);
        }
    }

    private static Vista vista(ClientLevel mundo, float parcial, double tiempo) {
        for (var rey : mundo.getEntitiesOfClass(moonlight.cielo.celestial.ReyEspectral.class, new AABB(Santuario.CENTRO).inflate(60))) {
            if (rey.isRemoved()) continue;
            boolean vuelve = rey.escena().acto() == moonlight.cielo.celestial.UltimaEscena.Acto.EQUILIBRIO;
            double u = vuelve ? Math.clamp((rey.tiempo(parcial) - 116) / 350, 0, 1) : 0, f = 1 - EclipseRegreso.suave(u);
            return new Vista(new AmbienteSantuario(f, f, f, .5 + .5 * Math.sin(tiempo * Math.PI), 0), new EclipseRegreso(rey.escena().eclipse(), rey.eclipse(parcial), u), f);
        }
        return new Vista(ambiente(mundo, parcial, tiempo), null, 0);
    }

    private static AmbienteSantuario ambiente(ClientLevel mundo, float parcial, double tiempo) {
        for (var a : mundo.getEntitiesOfClass(Aelyra.class, new AABB(Santuario.CENTRO).inflate(60))) {
            if (!a.isRemoved()) return AmbienteSantuario.muestra(a.fase(), a.accion(), a.tiempo(parcial), tiempo);
        }
        return AmbienteSantuario.NORMAL;
    }

    @Override
    public boolean renderSky(ClientLevel mundo, int ticks, float parcial, Matrix4f matriz, Camera camara, Matrix4f proyeccion, boolean niebla,
        Runnable ponerNiebla) {
        double tiempo = Orbitas.reloj(mundo.getGameTime(), parcial);
        var vista = vista(mundo, parcial, tiempo);
        var luz = vista.luz();
        float oscuro = (float) (1 - .62 * vista.sombra());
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
                .setColor(luz.cielo(c[1],1)*oscuro, luz.cielo(c[2],2)*oscuro, luz.cielo(c[3],3)*oscuro, 1F);
        }
        BufferUploader.drawWithShader(domo.buildOrThrow());
        CieloCliente.sumarLuz();
        try {
            CieloCliente.pintar(ESTRELLA, matriz, salida -> {
                for (var e : ESTRELLAS) Estela.astro(e[0], e[1], e[2], e[3] * luz.estrellas() * (0.8F + 0.2F * Mth.sin(fase + e[5])), (int) e[4], salida);
            });
            // La opacidad del disco oculta los segmentos traseros y las estrellas.
            RenderSystem.defaultBlendFunc();
            anillos(matriz, tiempo, vista, false);
            luna(matriz);
            if (vista.sombra() > 0) sombra(matriz, vista.sombra());
            anillos(matriz, tiempo, vista, true);
        } finally {
            CieloCliente.dejarDeSumar();
        }
        return true;
    }

    private static final double DISCO = 29.6;

    /** La sombra del eclipse, solo donde tapa la Luna: entra por un lado y al final queda apenas un filo encendido. */
    private static void sombra(Matrix4f matriz, double cuanto) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, BLANCO);
        var malla = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        sombra(malla, matriz, cuanto);
        BufferUploader.drawWithShader(malla.buildOrThrow());
    }

    private static void sombra(com.mojang.blaze3d.vertex.VertexConsumer malla, Matrix4f matriz, double cuanto) {
        double corre = DISCO * (.05 + 2 * (1 - cuanto));
        int filas = 48;
        for (int n = 0; n < filas; n++) for (int k = 0; k < 4; k++) {
            double y = DISCO * (-1 + 2.0 * (n + (k < 2 ? 0 : 1)) / filas), medio = Math.sqrt(Math.max(0, DISCO * DISCO - y * y));
            double a = Math.min(medio, corre - medio), x = k == 0 || k == 3 ? a : medio;
            malla.addVertex(matriz, (float) x, (float) (100 * Orbitas.SEN + y * Orbitas.COS), (float) (-100 * Orbitas.COS + y * Orbitas.SEN))
                .setUv(.5F, .5F).setColor(10, 7, 26, 250);
        }
    }

    private static void anillos(Matrix4f matriz, double tiempo, Vista vista, boolean frente) {
        // Con una textura blanca, aunque el color ya viene en la malla: los paquetes de shaders reemplazan por su propio cielo
        // todo lo que se dibuja sin textura, y los anillos no se veían.
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, BLANCO);
        var malla = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        vista.orbitas(tiempo, frente, (x, y, color) ->
            malla.addVertex(matriz, (float)x, (float)(100 * Orbitas.SEN + y * Orbitas.COS),
                (float)(-100 * Orbitas.COS + y * Orbitas.SEN)).setUv(.5F, .5F)
                .setColor((color >>> 16) & 255, (color >>> 8) & 255, color & 255, color >>> 24));
        BufferUploader.drawWithShader(malla.buildOrThrow());
    }

    /** Desde dónde una gema que pasa por detrás ya no toca el disco de la Luna, y dónde se ve entera. */
    private static final double ASOMA = 30.5, LIBRE = 33;

    /**
     * Pilares en todos los clientes. Solo con shaders: los anillos otra vez, encima de los del cielo y como parte del mundo. BSL, entre otros, pasa de noche
     * todo el cielo a un solo tono, y las dieciséis gemas quedaban iguales. Aquí conservan su color, y los pilares las tapan.
     */
    public static void colorear(RenderLevelStageEvent evento) {
        var mundo = Minecraft.getInstance().level;
        if (mundo == null || !(mundo.effects() instanceof CieloSantuario)) return;
        float parcial = evento.getPartialTick().getGameTimeDeltaPartialTick(false);
        double tiempo = Orbitas.reloj(mundo.getGameTime(), parcial);
        var vista = vista(mundo, parcial, tiempo);
        var luz = vista.luz();
        if (luz.presencia() > 0) pilares(luz, tiempo, evento.getCamera().getPosition());
        if (!Shaders.activos()) return;
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, BLANCO);
        var malla = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        // Iris puede sustituir el domo. Una banda baja deja despejada la Luna.
        if (luz.presencia()>0) {
            int oro=0xFFB45B, malva=0x8D48E8, noche=0x23153F;
            int color=mezclar(mezclar(oro,malva,luz.violeta()),noche,luz.ocaso());
            double k=luz.presencia()*(.23+.25*luz.ocaso());
            for(int i=0;i<64;i++) for(int franja=0;franja<2;franja++) for(int j=0;j<4;j++) {
                int nivel=franja+(j>=2?1:0);
                double a=(i+(j==1||j==2?1:0))*Math.PI/32;
                double altura=nivel==0?-14:nivel==1?1:14+2*Math.sin(5*a+tiempo*Math.PI/4);
                malla.addVertex((float)(144*Math.cos(a)),(float)altura,(float)(144*Math.sin(a)))
                    .setUv(.5F,.5F).setColor(color>>16&255,color>>8&255,color&255,nivel==1?(int)(255*k):0);
            }
        }
        // Lo mismo con la sombra del eclipse: en el cielo de BSL la Luna se suma a lo que haya, y no se tapaba.
        if (vista.sombra() > 0) sombra(malla, new Matrix4f(), vista.sombra());
        var cuadro = new double[8];
        for (boolean frente : new boolean[] {false, true}) {
            var va = new int[1];
            vista.orbitas(tiempo, frente, (x, y, color) -> {
                cuadro[va[0] * 2] = x;
                cuadro[va[0] * 2 + 1] = y;
                if (++va[0] < 4) return;
                va[0] = 0;
                // De los que pasan por detrás, nada de lo que tapa la Luna: ahí se ven los del cielo.
                double lejos = Math.hypot((cuadro[0] + cuadro[4]) / 2, (cuadro[1] + cuadro[5]) / 2);
                int alfa = (int) ((color >>> 24) * (frente ? 1 : Mth.clamp((lejos - ASOMA) / (LIBRE - ASOMA), 0, 1)));
                if (alfa == 0) return;
                for (int n = 0; n < 4; n++) {
                    double px = cuadro[n * 2], py = cuadro[n * 2 + 1];
                    malla.addVertex((float) px, (float) (100 * Orbitas.SEN + py * Orbitas.COS), (float) (-100 * Orbitas.COS + py * Orbitas.SEN))
                        .setUv(.5F, .5F).setColor((color >>> 16) & 255, (color >>> 8) & 255, color & 255, alfa);
                }
            });
        }
        BufferUploader.drawWithShader(malla.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static int mezclar(int a,int b,double t) {
        int rgb=0;
        for(int shift=0;shift<=16;shift+=8)
            rgb|=(int)Math.round((a>>shift&255)*(1-t)+(b>>shift&255)*t)<<shift;
        return rgb;
    }

    private static void pilares(AmbienteSantuario luz, double tiempo, Vec3 camara) {
        var centro = Santuario.centro().subtract(camara);
        RenderSystem.enableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        try {
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0, BLANCO);
            var malla = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            luz.pilares(tiempo, (x,y,z,rgb,f) -> malla.addVertex((float)(centro.x+x), (float)(centro.y+y), (float)(centro.z+z))
                .setUv(.5F,.5F).setColor(rgb>>16&255,rgb>>8&255,rgb&255,(int)Math.round(255*f)));
            BufferUploader.drawWithShader(malla.buildOrThrow());
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
        }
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
