package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.UUID;
import moonlight.cielo.celestial.ReflejoLunar;
import moonlight.cielo.logica.celestial.Reflejo;
import moonlight.cielo.logica.celestial.Reflejo.Momento;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * La copia de agua: por dentro la skin de la persona, teñida; por fuera el agua del modelo de ChatGPT, y encima los ojos y la luna del pecho.
 * De la persona solo se usa su skin y si tiene brazos delgados. El charco es un dibujo: no hay agua de verdad.
 */
final class DibujoReflejo extends MobRenderer<ReflejoLunar, DibujoReflejo.Cuerpo> {
    private static final ResourceLocation AGUA = DibujoAelyra.entidad("reflejo_lunar");
    private static final RenderType FUERA = RenderType.entityTranslucentEmissive(AGUA), BRILLO = RenderType.eyes(DibujoAelyra.entidad("reflejo_lunar_brillo"));

    static final class Cuerpo extends EntityModel<ReflejoLunar> {
        private final Esqueleto ancho, delgado;
        Esqueleto huesos;
        private final float[] reposo;

        private static float velocidad(float fuerza) {
            return suave((fuerza - 0.025F) / 0.39F);
        }


        Cuerpo(Esqueleto ancho, Esqueleto delgado) {
            this.ancho = huesos = ancho;
            this.delgado = delgado;
            // Ambas anchuras usan el mismo orden de huesos.
            ancho.quieto();
            ancho.sumar("CORRER", 0);
            reposo = ancho.suma.clone();
        }

        @Override
        public void setupAnim(ReflejoLunar quien, float paso, float fuerza, float edad, float giro, float altura) {
            huesos = piel(quien.dueno()).model() == PlayerSkin.Model.SLIM ? delgado : ancho;
            float t = quien.tiempo(edad - quien.tickCount);
            huesos.quieto();
            // Los clips del estudio, llevados a los tiempos del contrato.
            switch (quien.momento()) {
                case CHARCO -> huesos.sumar("SURGIR", 0);
                case SURGE -> huesos.sumar("SURGIR", t * 24 / Reflejo.SURGE);
                case GOLPEA -> huesos.sumar("GOLPE", t < Reflejo.LEVANTA ? t * 10 / Reflejo.LEVANTA : 10 + t - Reflejo.LEVANTA);
                case DESHACE -> huesos.sumar("DISOLVER", t * 16 / Reflejo.DESHACE);
                case BUSCA -> {
                    huesos.sumar("CORRER", edad);
                    huesos.mezclar(reposo, velocidad(fuerza) * suave(t / 3));
                }
            }
            huesos.posar();
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer pincel, int luz, int golpe, int color) {}
    }

    DibujoReflejo(EntityRendererProvider.Context contexto) {
        super(contexto, new Cuerpo(new Esqueleto(contexto.getResourceManager(), "reflejo"), new Esqueleto(contexto.getResourceManager(), "reflejo_delgado")), 0);
        addLayer(new net.minecraft.client.renderer.entity.layers.RenderLayer<ReflejoLunar, Cuerpo>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource pinceles, int luz, ReflejoLunar quien, float paso, float cuanto, float parcial, float edad, float giro, float altura) {
                var huesos = getParentModel().huesos;
                var momento = quien.momento();
                if (momento == Momento.CHARCO) return;
                float t = quien.tiempo(parcial), hay = momento == Momento.DESHACE ? Mth.clamp(1 - t / Reflejo.DESHACE, 0, 1) : 1;
                int espada = huesos.hueso("espada");
                // Con shaders el agua no es emisiva y sus luces bajan: BSL y MakeUp la hacían brillar tanto que no se reconocía la skin.
                boolean paquete = moonlight.cielo.cliente.Shaders.activos();
                var agua = paquete ? RenderType.entityTranslucent(AGUA) : FUERA;
                float luces = paquete ? 0.55F : 1;
                int golpe = OverlayTexture.pack(OverlayTexture.u(0), OverlayTexture.v(quien.hurtTime > 0));
                huesos.dibujarPiel(pose, pinceles.getBuffer(RenderType.entityTranslucent(piel(quien.dueno()).texture())), LightTexture.FULL_BRIGHT, golpe, Trazos.color(0x92CFF7, 0.95F * hay));
                huesos.dibujar(pose, pinceles.getBuffer(agua), LightTexture.FULL_BRIGHT, golpe, hueso -> Trazos.color(0xFFFFFF, (hueso == espada ? 0.96F : 0.48F) * hay));
                float filo = momento == Momento.GOLPEA
                    ? 0.5F + 0.5F * suave(t / Reflejo.LEVANTA) * (1 - suave((t - Reflejo.LEVANTA) / 4))
                    : 0.5F;
                huesos.brillar(pose, pinceles.getBuffer(BRILLO), hueso -> Trazos.luz(0xFFFFFF, luces * hay * (hueso == espada ? filo : 1)));
                if (momento == Momento.BUSCA && cuanto > 0.025F) {
                    salpicar(pose, pinceles, edad, Cuerpo.velocidad(cuanto) * suave(t / 3));
                }
            }
        });
    }

    /** Coordenadas locales de MobRenderer. Dos apoyos por ciclo de doce ticks. */
    private static void salpicar(PoseStack pose, MultiBufferSource pinceles, float edad, float velocidad) {
        if (velocidad < 0.05F) return;
        float paso = edad / 6;
        int apoyo = Mth.floor(paso);
        double lado = (apoyo & 1) == 0 ? 1 : -1;
        var pincel = pinceles.getBuffer(Trazos.SOLIDO);
        for (int i = 0; i < 4; i++) {
            double t = (paso - apoyo - i * 0.048) / 0.84;
            if (t <= 0 || t >= 1) continue;
            double arco = 4 * t * (1 - t);
            double r = velocidad * (0.014 + 0.011 * (i % 2)) * arco;
            pose.pushPose();
            pose.translate(lado * (0.12 + t * (0.16 + 0.08 * i)), 1.45 - arco * (0.12 + 0.045 * i),
                0.04 + t * velocidad * (0.88 - 0.14 * i));
            Trazos.cristal(pincel, pose, r, 1.7 * r, 0xFFDDFFFF, 0xFF269DDD);
            pose.popPose();
        }
    }

    /** La skin que este juego tenga de esa persona; si ya no está conectada, una de las de siempre. */
    private static PlayerSkin piel(UUID quien) {
        if (quien == null) return DefaultPlayerSkin.get(new UUID(0, 0));
        var red = Minecraft.getInstance().getConnection();
        var datos = red == null ? null : red.getPlayerInfo(quien);
        return datos == null ? DefaultPlayerSkin.get(quien) : datos.getSkin();
    }

    @Override
    public ResourceLocation getTextureLocation(ReflejoLunar quien) {
        return AGUA;
    }

    @Override
    protected float getFlipDegrees(ReflejoLunar quien) {
        return 0;
    }

    @Override
    public void render(ReflejoLunar quien, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz) {
        super.render(quien, giro, parcial, pose, pinceles, luz);
        var momento = quien.momento();
        float t = quien.tiempo(parcial), edad = quien.tickCount + parcial;
        // El charco crece en el aviso, la acompaña más chico mientras corre y se la traga al final.
        float r = switch (momento) {
            case CHARCO -> 1.35F * suave(t / 14);
            case SURGE -> 1.35F - 0.35F * suave(t / Reflejo.SURGE);
            case DESHACE -> 1.0F + 0.35F * suave(t / 4) - 0.9F * suave((t - 5) / (Reflejo.DESHACE - 5F));
            default -> 0.72F + 0.28F * Math.max(0, 1 - t / 10);
        };
        float fuerza = momento == Momento.BUSCA || momento == Momento.GOLPEA ? 0.62F : 1;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(quien.getId() * 40));
        Trazos.acostado(pinceles.getBuffer(Trazos.atlas("espejo")), pose, r, 0.05, Math.floorMod((int) (edad * 0.6F), Trazos.CUADROS), Trazos.color(0xFFFFFF, fuerza));
        if (momento == Momento.CHARCO) {
            // Gotas que suben: avisa desde lejos, aunque el charco se vea de canto.
            for (int n = 0; n < 9; n++) {
                double k = (edad * 0.045 + n * 0.61803) % 1, a = n * 2.4 + k, lejos = r * (0.25 + 0.6 * (n % 3) / 2);
                pose.pushPose();
                pose.translate(Math.sin(a) * lejos, k * 1.7, Math.cos(a) * lejos);
                double g = 0.055 * Math.sin(Math.PI * k) * suave(t / 14);
                Trazos.cristal(pinceles.getBuffer(Trazos.SOLIDO), pose, g, g * 1.7, 0xFFC6FFFF, 0xFF20B6DC);
                pose.popPose();
            }
        }
        boolean sale = momento == Momento.SURGE, cae = momento == Momento.DESHACE;
        if (sale || cae) {
            Filigranas.agua(Trazos.filigrana(pinceles.getBuffer(Trazos.LUZ), pose), t / (sale ? Reflejo.SURGE : Reflejo.DESHACE), sale, r);
            int cuadro = (int) (t * 16 / (sale ? Reflejo.SURGE : Reflejo.DESHACE));
            for (int k = 0; k < 3 && cuadro < Trazos.CUADROS; k++) {
                Trazos.parado(pinceles.getBuffer(Trazos.atlas("salpicadura")), pose, 1.15, -0.28, 2.02, cuadro, -1);
                pose.mulPose(Axis.YP.rotationDegrees(60));
            }
        }
        pose.popPose();
    }

    private static float suave(float k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }
}
