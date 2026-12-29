package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.celestial.Celestial;
import moonlight.cielo.logica.celestial.Accion;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class DibujoAelyra extends MobRenderer<Aelyra, ModeloAelyra> {
    private static final ResourceLocation TEXTURA = MoonLightCielo.id("textures/entity/aelyra.png");
    private static final RenderType BRILLO = RenderType.eyes(MoonLightCielo.id("textures/entity/aelyra_brillo.png"));

    private DibujoAelyra(EntityRendererProvider.Context contexto) {
        super(contexto, new ModeloAelyra(contexto.getResourceManager()), 0.9F);
        addLayer(new EyesLayer<Aelyra, ModeloAelyra>(this) {
            @Override public RenderType renderType() { return BRILLO; }

            @Override
            public void render(PoseStack pose, MultiBufferSource pinceles, int luz, Aelyra quien,
                               float paso, float cuanto, float parcial, float edad, float giro, float altura) {
                if (!quien.isInvisible()) getParentModel().emitir(pose, pinceles.getBuffer(renderType()));
            }
        });
    }

    public static void registrar(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers evento) -> evento.registerBlockEntityRenderer(Celestial.VELA.get(), contexto -> new DibujoRitual()));
        bus.addListener((EntityRenderersEvent.RegisterRenderers evento) ->
            evento.registerEntityRenderer(Celestial.AELYRA.get(), DibujoAelyra::new));
    }

    @Override public ResourceLocation getTextureLocation(Aelyra quien) { return TEXTURA; }
    @Override protected float getFlipDegrees(Aelyra quien) { return 0; }

    @Override
    protected void setupRotations(Aelyra quien, PoseStack pose, float edad, float giro, float parcial, float escala) {
        float rumbo = quien.accion().ejecuta > 0 ? quien.estado().rumbo() : giro;
        super.setupRotations(quien, pose, edad, rumbo, parcial, escala);
    }

    @Override
    public boolean shouldRender(Aelyra quien, Frustum vista, double x, double y, double z) {
        return quien.accion() == Accion.TAJO_CRECIENTE || !quien.zonas().isEmpty() || super.shouldRender(quien, vista, x, y, z)
            || (quien.shouldRender(x, y, z) && vista.isVisible(quien.getBoundingBox().inflate(4, 1.5, 4)));
    }

    @Override
    public void render(Aelyra quien, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz) {
        getModel().parcial(parcial);
        super.render(quien, giro, parcial, pose, pinceles, luz);
        DestellosAelyra.dibujar(quien, parcial, pose, pinceles);
        AvisosCelestiales.dibujar(quien, parcial, pose, pinceles);
        ZonasPiso.dibujar(quien, parcial, pose, pinceles);
    }
}
