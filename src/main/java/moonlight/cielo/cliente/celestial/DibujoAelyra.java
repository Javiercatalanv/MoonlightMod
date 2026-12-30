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
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class DibujoAelyra extends MobRenderer<Aelyra, ModeloAelyra> {
    /** Un atlas por cuerpo. El del arco trae además la flecha montada. */
    private static final ResourceLocation[] PIEL = {entidad("aelyra_arco_v43"), entidad("aelyra_dagas_v43"), entidad("aelyra_iii")};
    private static final RenderType[] BRILLO = {RenderType.eyes(entidad("aelyra_arco_v43_brillo")), RenderType.eyes(entidad("aelyra_dagas_v43_brillo")), RenderType.eyes(entidad("aelyra_iii_brillo"))};
    /** Con menos luz que esta, de noche algunos shaders la dejan casi negra. */
    private static final int LUZ_MINIMA = 9;

    private final FaseTres faseTres;
    private final EfectosAelyra efectos;

    private DibujoAelyra(EntityRendererProvider.Context contexto) {
        super(contexto, new ModeloAelyra(contexto.getResourceManager()), 0.9F);
        faseTres = new FaseTres(contexto.getResourceManager());
        efectos = new EfectosAelyra(contexto.getResourceManager());
        addLayer(new EyesLayer<Aelyra, ModeloAelyra>(this) {
            @Override
            public RenderType renderType() {
                return BRILLO[getParentModel().cuerpo()];
            }

            @Override
            public void render(PoseStack pose, MultiBufferSource pinceles, int luz, Aelyra quien,
                               float paso, float cuanto, float parcial, float edad, float giro, float altura) {
                if (!quien.isInvisible()) getParentModel().emitir(pose, pinceles.getBuffer(renderType()));
            }
        });
    }

    static ResourceLocation entidad(String cual) {
        return MoonLightCielo.id("textures/entity/" + cual + ".png");
    }

    public static void registrar(IEventBus bus) {
        DibujoReliquias.registrar(bus);
        bus.addListener((EntityRenderersEvent.RegisterRenderers evento) -> {
            evento.registerBlockEntityRenderer(Celestial.VELA.get(), contexto -> new DibujoRitual());
            evento.registerEntityRenderer(Celestial.AELYRA.get(), DibujoAelyra::new);
            evento.registerEntityRenderer(Celestial.SERAFIN.get(), DibujoSerafin::new);
            evento.registerEntityRenderer(Celestial.REFLEJO.get(), DibujoReflejo::new);
            evento.registerEntityRenderer(Celestial.CERROJO.get(), DibujoCerrojo::new);
            evento.registerEntityRenderer(Celestial.REY.get(), DibujoRey::new);
        });
    }

    @Override
    public ResourceLocation getTextureLocation(Aelyra quien) {
        return PIEL[getModel().cuerpo()];
    }

    @Override
    protected float getFlipDegrees(Aelyra quien) {
        return 0;
    }

    @Override
    protected int getBlockLightLevel(Aelyra quien, BlockPos donde) {
        return Math.max(LUZ_MINIMA, super.getBlockLightLevel(quien, donde));
    }

    /** Durante un ataque mira hacia donde lo anunció. En la danza cambia de rumbo en cada corte. */
    private static float rumbo(Aelyra quien, float giro) {
        return quien.accion().ataca() && quien.accion() != Accion.DANZA ? quien.estado().rumbo() : giro;
    }

    @Override
    protected void setupRotations(Aelyra quien, PoseStack pose, float edad, float giro, float parcial, float escala) {
        super.setupRotations(quien, pose, edad, rumbo(quien, giro), parcial, escala);
    }

    @Override
    public boolean shouldRender(Aelyra quien, Frustum vista, double x, double y, double z) {
        // El aviso se tiene que ver aunque ella quede fuera de la pantalla.
        if (quien.accion() == Accion.ORBITAS) faseTres.vista = vista;
        return quien.accion() == Accion.APARICION || quien.accion() == Accion.TAJO_CRECIENTE || quien.accion() == Accion.JUICIO || quien.accion() == Accion.ORBITAS || !quien.zonas().isEmpty() || super.shouldRender(quien, vista, x, y, z);
    }

    @Override
    public Vec3 getRenderOffset(Aelyra quien, float parcial) {
        return EfectosAelyra.lugar(quien, quien.level().getGameTime() + parcial, parcial).subtract(quien.getPosition(parcial));
    }

    @Override
    public void render(Aelyra quien, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz) {
        double ahora = quien.level().getGameTime() + parcial;
        var aqui = EfectosAelyra.lugar(quien, ahora, parcial);
        efectos.seguir(quien, getModel(), rumbo(quien, net.minecraft.util.Mth.rotLerp(parcial, quien.yBodyRotO, quien.yBodyRot)), parcial);
        getModel().preparar(quien, parcial);
        PlumasDelCierre.seguir(quien, getModel().esqueleto(), rumbo(quien, net.minecraft.util.Mth.rotLerp(parcial, quien.yBodyRotO, quien.yBodyRot)), parcial);
        super.render(quien, giro, parcial, pose, pinceles, luz);
        if (quien.accion() == Accion.APARICION && !quien.isInvisible() &&
                quien.level().dimension().equals(moonlight.cielo.celestial.Santuario.LLAVE)) {
            var altar = Vec3.atCenterOf(moonlight.cielo.celestial.Santuario.altar()).add(0,.5,0).subtract(aqui);
            int detalle = switch (net.minecraft.client.Minecraft.getInstance().options.particles().get()) {
                case ALL -> 16;
                case DECREASED -> 8;
                default -> 0;
            };
            EntradaLunar.dibujar(PincelIII.entrada(pose, pinceles), quien.tiempo(parcial),
                new moonlight.cielo.logica.Meteorito.Punto(altar.x,altar.y,altar.z), detalle);
        }
        DestellosAelyra.dibujar(quien, parcial, pose, pinceles);
        if (!quien.isAlive()) return;
        AvisosCelestiales.dibujar(quien, parcial, pose, pinceles);
        ZonasPiso.dibujar(quien, quien.zonas(), aqui, ahora, pose, pinceles);
        efectos.dibujar(quien, aqui, parcial, pose, pinceles);
        faseTres.dibujar(quien, aqui, parcial, pose, pinceles);
    }
}
