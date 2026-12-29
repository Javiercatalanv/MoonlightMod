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

/**
 * La Prisión Lunar y su cerrojo. DIBUJO PROVISIONAL: figuras simples hechas aquí, sin texturas, para poder jugarla. El cerrojo definitivo lo
 * hace el segundo ChatGPT y los efectos el principal. Lo que tienen que respetar es de dónde salen los números: `Prision`.
 */
final class DibujoCerrojo extends EntityRenderer<CerrojoLunar> {
    private static final int BARRAS = 36, PLATA = 0xDDEBFF, AZUL = 0x4FA8E8, ORO = 0xF2C45A, NOCHE = 0x1A2050;
    private static final double ALTO = 3.2;

    DibujoCerrojo(EntityRendererProvider.Context contexto) {
        super(contexto);
    }

    @Override
    public ResourceLocation getTextureLocation(CerrojoLunar cual) {
        return ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    }

    @Override
    public void render(CerrojoLunar cual, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz) {
        var jaula = cual.jaula();
        float t = cual.tiempo(parcial);
        double ahora = cual.level().getGameTime() + parcial;
        // De 1 a 0 cuando se abre o estalla.
        float queda = jaula.abierta() != 0 ? 1 - (float) (ahora - jaula.abierta()) / CerrojoLunar.APAGA : t >= Prision.ESTALLA ? 1 - (t - Prision.ESTALLA) / 10 : 1;
        if (queda <= 0) return;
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
        } else if (t >= Prision.ESTALLA) anillo(piso, pose, 0, Prision.RADIO, 0.07, Trazos.color(0xFFFFFF, 0.8F * queda));
        anillo(piso, pose, Prision.RADIO - 0.2, Prision.RADIO, 0.075, Trazos.color(NOCHE, 0.95F * queda));
        anillo(piso, pose, Prision.RADIO - 0.14, Prision.RADIO - 0.05, 0.085, Trazos.color(PLATA, 0.95F * queda));
        if (!abierta && t < Prision.ESTALLA) salida(piso, pose, abre, t);
        // Las barras. Las que faltan son la abertura: exactamente donde se puede pasar.
        var barras = pinceles.getBuffer(avisa ? Trazos.AVISO : Trazos.SOLIDO);
        double alto = ALTO * (avisa ? 0.25 + 0.55 * t / Prision.CIERRA : queda);
        for (int n = 0; n < BARRAS; n++) {
            double g = n * 360.0 / BARRAS;
            if (Prision.pasa(jaula.inicial(), jaula.sentido(), t, g)) continue;
            double[] p = en(g, Prision.RADIO);
            caja(barras, pose, p[0], 0, p[1], 0.07, alto, n % 2 == 0 ? PLATA : 0xA9C6F0, avisa ? 0.45F : 1);
        }
        for (int lado = -1; lado <= 1; lado += 2) {
            double[] p = en(abre + lado * (Prision.ABERTURA + 1), Prision.RADIO);
            caja(barras, pose, p[0], 0, p[1], 0.13, alto * 1.12, ORO, avisa ? 0.6F : 1);
        }
        pose.popPose();
        if (!abierta && t < Prision.ESTALLA) cerrojo(cual, jaula.golpes(), avisa, pose, pinceles, giro);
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

    /** Tres flechas que salen por la abertura. Es lo que más se tiene que ver. */
    private static void salida(VertexConsumer pincel, PoseStack pose, double abre, float t) {
        for (int n = 0; n < 3; n++) {
            double d = 1.3 + (n + t * 0.06 % 1) * 0.95;
            double a = Math.toRadians(abre), ux = -Math.sin(a), uz = Math.cos(a), m = 0.75;
            for (int s = -1; s <= 1; s += 2) {
                double qx = ux * d + uz * s * m, qz = uz * d - ux * s * m, px = ux * (d + 0.6), pz = uz * (d + 0.6);
                int color = Trazos.color(ORO, 0.95F);
                Trazos.punto(pincel, pose, px, 0.1, pz, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, qx, 0.1, qz, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, qx - ux * 0.3, 0.1, qz - uz * 0.3, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, px - ux * 0.3, 0.1, pz - uz * 0.3, 0.5F, 0.5F, color);
            }
        }
    }

    /** Una caja del ancho de lo que recibe el golpe. Cada golpe le apaga una de sus tres luces y la parte más. */
    private static void cerrojo(CerrojoLunar cual, int golpes, boolean avisa, PoseStack pose, MultiBufferSource pinceles, float giro) {
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-giro));
        var pincel = pinceles.getBuffer(avisa ? Trazos.AVISO : Trazos.SOLIDO);
        float fuerza = avisa ? 0.5F : 1;
        double parte = golpes * 0.07;
        for (int s = -1; s <= 1; s += 2) {
            pose.pushPose();
            pose.translate(s * (0.2 + parte), 0, 0);
            pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-s * golpes * 5));
            caja(pincel, pose, 0, 0.1, 0, 0.19, 1.1, s > 0 ? ORO : 0xD9A53E, fuerza);
            pose.popPose();
        }
        for (int s = -1; s <= 1; s += 2) caja(pincel, pose, s * 0.26, 1.1, 0, 0.07, 1.5, PLATA, fuerza);
        caja(pincel, pose, 0, 1.45, 0, 0.32, 1.6, PLATA, fuerza);
        for (int n = 0; n < Prision.GOLPES; n++) {
            boolean viva = n >= golpes;
            for (int s = -1; s <= 1; s += 2) {
                pose.pushPose();
                pose.translate((n - 1) * 0.24, 0.66, s * 0.22);
                Trazos.cristal(pincel, pose, 0.1, 0.16, Trazos.color(viva ? 0x7FF0FF : 0x30343F, fuerza), Trazos.color(viva ? 0x2FA8E0 : 0x20232C, fuerza));
                pose.popPose();
            }
        }
        pose.popPose();
    }

    /** De `abajo` a `arriba`, con las caras de distinto tono para que se lea el volumen. */
    static void caja(VertexConsumer pincel, PoseStack pose, double x, double abajo, double z, double r, double arriba, int rgb, float fuerza) {
        for (int g = 0; g < 4; g++) {
            double a = g * Math.PI / 2 + Math.PI / 4, b = a + Math.PI / 2, d = r * Math.sqrt(2);
            int color = Trazos.color(tono(rgb, g % 2 == 0 ? 1 : 0.78F), fuerza);
            Trazos.punto(pincel, pose, x + Math.sin(a) * d, abajo, z + Math.cos(a) * d, 0.5F, 0.5F, color);
            Trazos.punto(pincel, pose, x + Math.sin(b) * d, abajo, z + Math.cos(b) * d, 0.5F, 0.5F, color);
            Trazos.punto(pincel, pose, x + Math.sin(b) * d, arriba, z + Math.cos(b) * d, 0.5F, 0.5F, color);
            Trazos.punto(pincel, pose, x + Math.sin(a) * d, arriba, z + Math.cos(a) * d, 0.5F, 0.5F, color);
        }
        int color = Trazos.color(rgb, fuerza);
        Trazos.punto(pincel, pose, x - r, arriba, z - r, 0.5F, 0.5F, color);
        Trazos.punto(pincel, pose, x - r, arriba, z + r, 0.5F, 0.5F, color);
        Trazos.punto(pincel, pose, x + r, arriba, z + r, 0.5F, 0.5F, color);
        Trazos.punto(pincel, pose, x + r, arriba, z - r, 0.5F, 0.5F, color);
    }

    static int tono(int rgb, float k) {
        return Math.round((rgb >> 16 & 255) * k) << 16 | Math.round((rgb >> 8 & 255) * k) << 8 | Math.round((rgb & 255) * k);
    }
}
