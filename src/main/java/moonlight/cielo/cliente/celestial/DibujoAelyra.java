package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.celestial.Celestial;
import moonlight.cielo.logica.celestial.Accion;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * PROVISORIO: un cuerpo liso para probar la pelea mientras llega el modelo. Lo que queda es `render`, que dibuja el
 * aviso, y que la pose salga solo de la acción y su tiempo.
 */
public final class DibujoAelyra extends MobRenderer<Aelyra, DibujoAelyra.Cuerpo> {
    private static final ModelLayerLocation CAPA = new ModelLayerLocation(MoonLightCielo.id("aelyra_provisoria"), "main");
    private static final ResourceLocation TEXTURA = ResourceLocation.withDefaultNamespace("textures/block/amethyst_block.png");
    /** El cuerpo humano de Minecraft mide dos bloques. */
    private static final float PORTE = 4.5F / 2;

    private DibujoAelyra(EntityRendererProvider.Context contexto) {
        super(contexto, new Cuerpo(contexto.bakeLayer(CAPA)), 0.9F);
    }

    public static void registrar(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers evento) -> evento.registerBlockEntityRenderer(Celestial.VELA.get(), contexto -> new DibujoRitual()));
        bus.addListener((EntityRenderersEvent.RegisterLayerDefinitions evento) ->
            evento.registerLayerDefinition(CAPA, () -> LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0), 64, 64)));
        bus.addListener((EntityRenderersEvent.RegisterRenderers evento) -> evento.registerEntityRenderer(Celestial.AELYRA.get(), DibujoAelyra::new));
    }

    @Override
    public ResourceLocation getTextureLocation(Aelyra quien) {
        return TEXTURA;
    }

    @Override
    protected void scale(Aelyra quien, PoseStack pose, float parcial) {
        pose.scale(PORTE, PORTE, PORTE);
    }

    /** Su caída la hace la pose, no el tumbo de siempre. */
    @Override
    protected float getFlipDegrees(Aelyra quien) {
        return 0;
    }

    /** El aviso se tiene que ver aunque ella quede fuera de la pantalla. */
    @Override
    public boolean shouldRender(Aelyra quien, Frustum vista, double x, double y, double z) {
        return quien.accion() == Accion.TAJO_CRECIENTE || super.shouldRender(quien, vista, x, y, z);
    }

    @Override
    public void render(Aelyra quien, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz) {
        super.render(quien, giro, parcial, pose, pinceles, luz);
        AvisosCelestiales.dibujar(quien, parcial, pose, pinceles);
    }

    static final class Cuerpo extends HumanoidModel<Aelyra> {
        Cuerpo(ModelPart raiz) {
            super(raiz);
        }

        @Override
        public void setupAnim(Aelyra quien, float paso, float fuerza, float edad, float giro, float altura) {
            super.setupAnim(quien, paso, fuerza, edad, giro, altura);
            float t = quien.tiempo(edad - quien.tickCount);
            switch (quien.accion()) {
                case TAJO_CRECIENTE -> {
                    var a = Accion.TAJO_CRECIENTE;
                    // Sube el brazo en el aviso, lo baja en el golpe y vuelve a su lugar.
                    float sube = Mth.clamp(t / a.aviso, 0, 1), baja = Mth.clamp((t - a.aviso) / a.ejecuta, 0, 1);
                    float vuelve = Mth.clamp((t - a.aviso - a.ejecuta) / a.recupera, 0, 1);
                    float angulo = Mth.lerp(baja, -2.9F * sube * (2 - sube), 0.7F) * (1 - vuelve);
                    rightArm.xRot = angulo;
                    leftArm.xRot = -0.3F * sube * (1 - vuelve);
                    body.xRot = 0.25F * baja * (1 - vuelve);
                }
                case CAMBIO_FASE -> {
                    float abre = Mth.sin(Mth.clamp(t / Accion.CAMBIO_FASE.aviso, 0, 1) * Mth.PI);
                    rightArm.zRot = 1.9F * abre;
                    leftArm.zRot = -1.9F * abre;
                    head.xRot = -0.5F * abre;
                }
                case CAIDA -> {
                    float cae = Mth.clamp(t / Accion.CAIDA.aviso, 0, 1);
                    head.xRot = 0.9F * cae;
                    rightArm.xRot = leftArm.xRot = 0.5F * cae;
                }
                default -> {}
            }
        }
    }
}
