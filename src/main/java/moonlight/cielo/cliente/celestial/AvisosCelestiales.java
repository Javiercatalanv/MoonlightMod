package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Tajo;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Las zonas de peligro sobre el piso. La forma sale de `logica.celestial`, la misma cuenta con que el servidor pega:
 * aquí no se escribe ninguna medida. Sigue el relieve, y no depende de partículas ni de shaders.
 */
final class AvisosCelestiales {
    private static final ResourceLocation LISO = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    private static final ResourceLocation CRECIENTE = MoonLightCielo.id("textures/entity/aelyra_fx_filo.png");
    private static final int POR_ARCO = 8, A_LO_LARGO = 14;
    /** El piso del santuario es azul noche, con caminos de mármol claro: el borde lleva una línea clara y otra oscura para leerse en ambos. */
    private static final float[] ZONA = {0.70F, 0.27F, 1}, SOMBRA = {0.10F, 0.03F, 0.28F}, BORDE = {1, 0.88F, 1}, FILO = {0.93F, 0.97F, 1};

    /** La altura del piso en cada punto, para el ataque que se está dibujando. */
    private static float[][][] piso;
    private static int deQuien = -1, deSerie = -1;

    private AvisosCelestiales() {}

    static void dibujar(Aelyra quien, float parcial, PoseStack pose, MultiBufferSource pinceles) {
        if (quien.accion() != Accion.TAJO_CRECIENTE || !quien.isAlive()) return;
        var a = Accion.TAJO_CRECIENTE;
        float t = quien.tiempo(parcial);
        float apaga = 1 - Mth.clamp((t - a.aviso - a.ejecuta) / 6, 0, 1);
        if (apaga <= 0) return;
        var estado = quien.estado();
        if (deQuien != quien.getId() || deSerie != estado.serie()) medir(quien);

        var mueve = estado.origen().subtract(quien.getPosition(parcial));
        pose.pushPose();
        pose.translate(mueve.x, mueve.y, mueve.z);
        var pincel = pinceles.getBuffer(RenderType.entityTranslucentEmissive(LISO));
        float va = Mth.clamp(t / a.aviso, 0, 1);
        // La forma completa está desde el primer tick; por dentro se va llenando hasta que sale el golpe.
        double lleno = Tajo.DESDE + (Tajo.HASTA - Tajo.DESDE) * va, filo = Tajo.filo(t);
        for (int arco = 0; arco < Tajo.ARCOS.length; arco++) {
            for (int n = 0; n < A_LO_LARGO; n++) {
                boolean llego = radio(n + 0.5) <= lleno;
                boolean pasa = t > a.aviso && Math.abs(radio(n + 0.5) - filo) < 1.4;
                for (int g = 0; g < POR_ARCO; g++) {
                    float fuerza = pasa ? 0.95F : t > a.aviso + a.ejecuta || t > a.aviso && radio(n) < filo ? 0.2F : llego ? 0.58F : 0.26F;
                    celda(pose, pincel, arco, n, n + 1, g, g + 1, 0.06F, pasa ? FILO : ZONA, fuerza * apaga, estado.rumbo());
                }
                // Los dos costados, que son lo que hay que mirar para salir.
                for (int lado = -1; lado <= 1; lado += 2) {
                    int g = lado > 0 ? 0 : POR_ARCO;
                    borde(pose, pincel, arco, n, n + 1, g, 0, 0.32F * lado, 0.07F, SOMBRA, apaga, estado.rumbo());
                    borde(pose, pincel, arco, n, n + 1, g, 0.07F * lado, 0.21F * lado, 0.08F, BORDE, apaga, estado.rumbo());
                }
            }
            for (int g = 0; g < POR_ARCO; g++) {
                celda(pose, pincel, arco, A_LO_LARGO - 0.31, A_LO_LARGO, g, g + 1, 0.07F, SOMBRA, 0.9F * apaga, estado.rumbo());
                celda(pose, pincel, arco, A_LO_LARGO - 0.20, A_LO_LARGO - 0.07, g, g + 1, 0.08F, BORDE, 0.9F * apaga, estado.rumbo());
            }
        }
        // El frente visible se mueve entre las posiciones exactas del tick anterior y del actual.
        if (t > a.aviso && t <= a.aviso + a.ejecuta) {
            var hoja = pinceles.getBuffer(RenderType.entityTranslucentEmissive(CRECIENTE));
            double atras = Tajo.filo(t - 1);
            for (int i = 0; i < Tajo.ARCOS.length; i++) {
                for (int g = 0; g < POR_ARCO; g++) {
                    for (int k = 0; k < 4; k++) {
                        int lado = k < 2 ? g : g + 1;
                        boolean frente = k == 1 || k == 2;
                        double r = frente ? filo : atras;
                        var p = punto(r, estado.rumbo() + grados(i, lado));
                        double n = (r - Tajo.DESDE) * A_LO_LARGO / (Tajo.HASTA - Tajo.DESDE);
                        int j = Math.min(A_LO_LARGO - 1, (int) n);
                        float y = Mth.lerp((float) (n - j), alto(i, j, lado), alto(i, j + 1, lado));
                        hoja.addVertex(pose.last(), (float) p.x, y + 0.09F, (float) p.z)
                            .setColor(1F, 1F, 1F, 1F).setUv((float) lado / POR_ARCO, frente ? 1F : 0F)
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
                    }
                }
            }
        }
        pose.popPose();
    }

    private static double radio(double n) {
        return Tajo.DESDE + (Tajo.HASTA - Tajo.DESDE) * n / A_LO_LARGO;
    }

    private static double grados(int arco, double g) {
        return Tajo.ARCOS[arco] + Tajo.MEDIO * (2 * g / POR_ARCO - 1);
    }

    private static Vec3 punto(double radio, double grados) {
        double a = Math.toRadians(grados);
        return new Vec3(-Math.sin(a) * radio, 0, Math.cos(a) * radio);
    }

    /** Busca el piso una sola vez por ataque. */
    private static void medir(Aelyra quien) {
        var estado = quien.estado();
        piso = new float[Tajo.ARCOS.length][A_LO_LARGO + 1][POR_ARCO + 1];
        for (int arco = 0; arco < piso.length; arco++) for (int n = 0; n <= A_LO_LARGO; n++) for (int g = 0; g <= POR_ARCO; g++) {
            var p = estado.origen().add(punto(radio(n), estado.rumbo() + grados(arco, g)));
            var toca = quien.level().clip(new ClipContext(p.add(0, Tajo.ALTO, 0), p.subtract(0, Tajo.ALTO, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, quien));
            // Donde no hay piso se deja a la altura del ataque.
            piso[arco][n][g] = toca.getType() == HitResult.Type.MISS || toca.isInside() ? 0 : (float) (toca.getLocation().y - estado.origen().y);
        }
        deQuien = quien.getId();
        deSerie = estado.serie();
    }

    private static float alto(int arco, double n, double g) {
        int a = Mth.clamp((int) Math.round(n), 0, A_LO_LARGO), b = Mth.clamp((int) Math.round(g), 0, POR_ARCO);
        return piso[arco][a][b];
    }

    private static void celda(PoseStack pose, VertexConsumer pincel, int arco, double n0, double n1, int g0, int g1, float sobre, float[] color, float fuerza, float rumbo) {
        double[][] esquinas = {{n0, g0}, {n1, g0}, {n1, g1}, {n0, g1}};
        for (var e : esquinas) vertice(pose, pincel, punto(radio(e[0]), rumbo + grados(arco, e[1])), alto(arco, e[0], e[1]) + sobre, color, fuerza);
    }

    /** Una franja de ancho parejo pegada al costado del arco, por dentro. */
    private static void borde(PoseStack pose, VertexConsumer pincel, int arco, int n0, int n1, int g, float desde, float hasta, float sobre, float[] color, float apaga, float rumbo) {
        double a = Math.toRadians(rumbo + grados(arco, g));
        var lado = new Vec3(-Math.cos(a), 0, -Math.sin(a));
        for (int k = 0; k < 4; k++) {
            int n = k == 0 || k == 3 ? n0 : n1;
            var p = punto(radio(n), rumbo + grados(arco, g));
            vertice(pose, pincel, p.add(lado.scale(k < 2 ? desde : hasta)), alto(arco, n, g) + sobre, color, 0.95F * apaga);
        }
    }

    private static void vertice(PoseStack pose, VertexConsumer pincel, Vec3 p, float y, float[] color, float fuerza) {
        pincel.addVertex(pose.last(), (float) p.x, y, (float) p.z).setColor(color[0], color[1], color[2], fuerza).setUv(0.5F, 0.5F)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }
}
