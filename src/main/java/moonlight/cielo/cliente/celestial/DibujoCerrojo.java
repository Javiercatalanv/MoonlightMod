package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import moonlight.cielo.celestial.CerrojoLunar;
import moonlight.cielo.logica.celestial.Prision;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class DibujoCerrojo extends EntityRenderer<CerrojoLunar> {
    private static final int AZUL = 0x4FA8E8;
    private final ModeloCeleste[] estados = new ModeloCeleste[Prision.GOLPES];

    @Override
    public boolean shouldRender(CerrojoLunar cual, net.minecraft.client.renderer.culling.Frustum vista, double x, double y, double z) {
        return vista.isVisible(cual.getBoundingBox().inflate(Prision.CERROJO + Prision.RADIO + 1));
    }

    DibujoCerrojo(EntityRendererProvider.Context contexto) {
        super(contexto);
        for (int i = 0; i < estados.length; i++)
            estados[i] = new ModeloCeleste(contexto.getResourceManager(), "cerrojo_lunar_" + i, "cerrojo_lunar");
    }

    @Override
    public ResourceLocation getTextureLocation(CerrojoLunar cual) {
        return DibujoAelyra.entidad("cerrojo_lunar");
    }

    @Override
    public void render(CerrojoLunar cual, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz) {
        var jaula = cual.jaula();
        float t = cual.tiempo(parcial);
        double ahora = cual.level().getGameTime() + parcial;
        boolean avisa = t < Prision.CIERRA, abierta = jaula.abierta() != 0;
        double abre = Prision.abertura(jaula.inicial(), jaula.sentido(), t);
        pose.pushPose();
        pose.translate(jaula.centro().x - cual.getX(), jaula.centro().y - cual.getY(), jaula.centro().z - cual.getZ());
        var piso = pinceles.getBuffer(Trazos.AVISO);
        if (avisa) {
            // Se llena de adentro hacia afuera: al llegar al borde, se cierra.
            anillo(piso, pose, 0, Prision.RADIO, 0.06, Trazos.color(AZUL, Trazos.cuerpo(0.22F)));
            anillo(piso, pose, 0, Prision.RADIO * t / Prision.CIERRA, 0.065, Trazos.color(AZUL, Trazos.cuerpo(0.40F)));
        } else if (!abierta && t < Prision.ESTALLA) {
            // El último segundo late, para que se note sin sonido.
            float late = t < Prision.APURA ? 0.16F : 0.30F + 0.25F * Mth.sin(t * 1.2F);
            anillo(piso, pose, 0, Prision.RADIO, 0.06, Trazos.color(t < Prision.APURA ? AZUL : 0xF26A6A, Trazos.cuerpo(late)));
        }
        boolean activo = !abierta && t < Prision.ESTALLA && jaula.golpes() < estados.length;
        if (activo) {
            SenalesIII.jaula(PincelIII.aviso(pose, pinceles), t, -Math.toRadians(abre), Prision.RADIO,
                    jaula.golpes(), -Math.toRadians(jaula.inicial() + 180));
        } else {
            SenalesIII.salida(PincelIII.aire(pose, pinceles), abierta ? ahora - jaula.abierta() : t - Prision.ESTALLA,
                    !abierta, Prision.RADIO, abierta ? CerrojoLunar.APAGA : 12);
        }
        pose.popPose();
        if (activo) {
            pose.pushPose();
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-jaula.inicial()));
            var modelo = estados[jaula.golpes()];
            modelo.pintar(pose, modelo.capa(pinceles, false, avisa), false, avisa);
            if (!avisa) modelo.pintar(pose, modelo.capa(pinceles, true, false), true, false);
            pose.popPose();
        }
        super.render(cual, giro, parcial, pose, pinceles, luz);
    }

    private static double[] en(double rumbo, double lejos) {
        double a = Math.toRadians(rumbo);
        return new double[] {-Math.sin(a) * lejos, Math.cos(a) * lejos};
    }

    private static void anillo(VertexConsumer pincel, PoseStack pose, double desde, double hasta, double y, int color) {
        for (int g = 0; g < 36; g++) for (int k = 0; k < 4; k++) {
            double[] p = en((g + (k < 2 ? 0 : 1)) * 10, k == 1 || k == 2 ? hasta : desde);
            Trazos.punto(pincel, pose, p[0], y, p[1], 0.5F, 0.5F, color);
        }
    }
}
