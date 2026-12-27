package moonlight.cielo.cliente;

import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.criatura.Criaturas;
import moonlight.cielo.criatura.MedusaEstelar;
import moonlight.cielo.criatura.Sombra;
import moonlight.cielo.criatura.ZorroLunar;
import moonlight.cielo.mar.Eclipse;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** La forma y el movimiento de las criaturas. Las medidas calzan con las texturas de `textures/entity`. */
final class Modelos {
    private static final ModelLayerLocation MEDUSA = capa("medusa_estelar");
    private static final ModelLayerLocation ZORRO = capa("zorro_lunar");
    private static final ModelLayerLocation SOMBRA = capa("sombra");
    private static final ModelLayerLocation ECLIPSE = capa("eclipse");
    private static final int TENTACULOS = 8;

    private Modelos() {}

    static void registrar(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterLayerDefinitions evento) -> {
            evento.registerLayerDefinition(MEDUSA, Modelos::medusa);
            evento.registerLayerDefinition(ZORRO, Modelos::zorro);
            evento.registerLayerDefinition(ECLIPSE, Modelos::eclipse);
            evento.registerLayerDefinition(SOMBRA, () -> LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0), 64, 64));
        });
        bus.addListener((EntityRenderersEvent.RegisterRenderers evento) -> {
            evento.registerEntityRenderer(Criaturas.MEDUSA.get(), DibujoMedusa::new);
            evento.registerEntityRenderer(Criaturas.ZORRO.get(), DibujoZorro::new);
            evento.registerEntityRenderer(Criaturas.ECLIPSE.get(), DibujoEclipse::new);
            evento.registerEntityRenderer(Criaturas.SOMBRA.get(), DibujoSombra::new);
        });
    }

    private static ModelLayerLocation capa(String nombre) {
        return new ModelLayerLocation(MoonLightCielo.id(nombre), "main");
    }

    private static ResourceLocation textura(String nombre) {
        return MoonLightCielo.id("textures/entity/" + nombre + ".png");
    }

    private static LayerDefinition medusa() {
        var malla = new MeshDefinition();
        var raiz = malla.getRoot();
        var campana = raiz.addOrReplaceChild("campana", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-6, -6, -6, 12, 6, 12)
            .texOffs(0, 18).addBox(-4, -8, -4, 8, 2, 8)
            .texOffs(32, 18).addBox(-3, -5, -3, 6, 6, 6), PartPose.offset(0, 14, 0));
        for (int n = 0; n < TENTACULOS; n++) {
            double giro = n * Math.PI * 2 / TENTACULOS;
            campana.addOrReplaceChild("tentaculo" + n, CubeListBuilder.create().texOffs(n * 8, 32).addBox(-1, 0, 0, 2, 10, 0),
                PartPose.offsetAndRotation((float) Math.sin(giro) * 4.5F, 0, (float) Math.cos(giro) * 4.5F, 0, (float) giro, 0));
        }
        return LayerDefinition.create(malla, 64, 64);
    }

    private static LayerDefinition eclipse() {
        var malla = new MeshDefinition();
        // Tres cajas cruzadas hacen una bola; la corona va detrás, siempre de cara a quien mira.
        var centro = malla.getRoot().addOrReplaceChild("centro", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-10, -8, -8, 20, 16, 16)
            .texOffs(72, 0).addBox(-8, -10, -8, 16, 20, 16)
            .texOffs(136, 0).addBox(-8, -8, -10, 16, 16, 20), PartPose.offset(0, 13, 0));
        centro.addOrReplaceChild("corona", CubeListBuilder.create().texOffs(0, 40).addBox(-24, -24, 0, 48, 48, 0), PartPose.offset(0, 0, 4));
        centro.addOrReplaceChild("corona2", CubeListBuilder.create().texOffs(0, 40).addBox(-24, -24, 0, 48, 48, 0),
            PartPose.offsetAndRotation(0, 0, 5, 0, 0, Mth.PI / 4));
        return LayerDefinition.create(malla, 256, 128);
    }

    private static LayerDefinition zorro() {
        var malla = new MeshDefinition();
        var raiz = malla.getRoot();
        raiz.addOrReplaceChild("cabeza", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-4, -3, -6, 8, 6, 6)
            .texOffs(28, 0).addBox(-2, 0, -9, 4, 3, 3)
            .texOffs(42, 0).addBox(-4, -7, -3, 3, 4, 1)
            .texOffs(50, 0).addBox(1, -7, -3, 3, 4, 1), PartPose.offset(0, 14.5F, -5));
        raiz.addOrReplaceChild("cuerpo", CubeListBuilder.create().texOffs(0, 12).addBox(-3, -3, -6, 6, 6, 12), PartPose.offset(0, 16, 1));
        raiz.addOrReplaceChild("cola", CubeListBuilder.create().texOffs(0, 30).addBox(-2.5F, -2.5F, 0, 5, 5, 10), PartPose.offset(0, 15, 6));
        var pata = CubeListBuilder.create().texOffs(36, 12).addBox(-1, 0, -1, 2, 6, 2);
        raiz.addOrReplaceChild("pata0", pata, PartPose.offset(-1.9F, 18, -3.5F));
        raiz.addOrReplaceChild("pata1", pata, PartPose.offset(1.9F, 18, -3.5F));
        raiz.addOrReplaceChild("pata2", pata, PartPose.offset(-1.9F, 18, 5.5F));
        raiz.addOrReplaceChild("pata3", pata, PartPose.offset(1.9F, 18, 5.5F));
        return LayerDefinition.create(malla, 64, 64);
    }

    private static final class ModeloMedusa extends HierarchicalModel<MedusaEstelar> {
        private final ModelPart raiz;
        private final ModelPart campana;

        ModeloMedusa(ModelPart raiz) {
            this.raiz = raiz;
            campana = raiz.getChild("campana");
        }

        @Override
        public ModelPart root() {
            return raiz;
        }

        @Override
        public void setupAnim(MedusaEstelar quien, float paso, float cuanto, float edad, float giro, float altura) {
            // La campana late, y los tentáculos la siguen con un poco de atraso.
            float latido = Mth.sin(edad * 0.12F);
            campana.y = 14 + latido * 1.2F;
            campana.xScale = campana.zScale = 1 + latido * 0.06F;
            campana.yScale = 1 - latido * 0.08F;
            for (int n = 0; n < TENTACULOS; n++) {
                campana.getChild("tentaculo" + n).xRot = 0.18F + 0.22F * Mth.sin(edad * 0.12F - 0.9F + n * 0.4F);
            }
        }
    }

    private static final class ModeloZorro extends HierarchicalModel<ZorroLunar> {
        private final ModelPart raiz;

        ModeloZorro(ModelPart raiz) {
            this.raiz = raiz;
        }

        @Override
        public ModelPart root() {
            return raiz;
        }

        @Override
        public void setupAnim(ZorroLunar quien, float paso, float cuanto, float edad, float giro, float altura) {
            raiz.getAllParts().forEach(ModelPart::resetPose);
            var cabeza = raiz.getChild("cabeza");
            cabeza.yRot = giro * Mth.DEG_TO_RAD;
            cabeza.xRot = altura * Mth.DEG_TO_RAD;
            var cola = raiz.getChild("cola");
            cola.yRot = 0.15F * Mth.sin(edad * 0.09F);
            cola.xRot = -0.25F;
            if (quien.isInSittingPose()) {
                var cuerpo = raiz.getChild("cuerpo");
                cuerpo.xRot = -0.65F;
                cuerpo.y = 17.5F;
                cabeza.y = 11.5F;
                cabeza.z = -3;
                cola.y = 21;
                cola.z = 5;
                cola.xRot = 0;
                for (int n = 2; n < 4; n++) {
                    var pata = raiz.getChild("pata" + n);
                    pata.xRot = -Mth.HALF_PI;
                    pata.y = 23;
                    pata.z = 5;
                }
                return;
            }
            for (int n = 0; n < 4; n++) {
                float fase = n == 0 || n == 3 ? 0 : Mth.PI;
                raiz.getChild("pata" + n).xRot = Mth.cos(paso * 0.6662F + fase) * 1.2F * cuanto;
            }
        }
    }

    private static final class ModeloEclipse extends HierarchicalModel<Eclipse> {
        private final ModelPart raiz;

        ModeloEclipse(ModelPart raiz) {
            super(RenderType::entityTranslucentEmissive);
            this.raiz = raiz;
        }

        @Override
        public ModelPart root() {
            return raiz;
        }

        @Override
        public void setupAnim(Eclipse quien, float paso, float cuanto, float edad, float giro, float altura) {
            var centro = raiz.getChild("centro");
            float porte = (quien.debil() ? 0.8F : 1) * (1 + 0.05F * Mth.sin(edad * 0.11F));
            for (var nombre : new String[] {"corona", "corona2"}) {
                var corona = centro.getChild(nombre);
                corona.zRot = edad * (nombre.equals("corona") ? 0.012F : -0.009F);
                corona.xScale = corona.yScale = porte;
            }
        }
    }

    private static final class DibujoEclipse extends MobRenderer<Eclipse, ModeloEclipse> {
        private static final ResourceLocation TEXTURA = textura("eclipse");

        DibujoEclipse(EntityRendererProvider.Context contexto) {
            super(contexto, new ModeloEclipse(contexto.bakeLayer(ECLIPSE)), 0);
        }

        @Override
        public ResourceLocation getTextureLocation(Eclipse quien) {
            return TEXTURA;
        }

        @Override
        protected void scale(Eclipse quien, com.mojang.blaze3d.vertex.PoseStack pose, float parcial) {
            pose.scale(3.2F, 3.2F, 3.2F);
        }

        @Override
        protected int getBlockLightLevel(Eclipse quien, BlockPos donde) {
            return 15;
        }
    }

    private static final class DibujoMedusa extends MobRenderer<MedusaEstelar, ModeloMedusa> {
        private static final ResourceLocation TEXTURA = textura("medusa_estelar");

        DibujoMedusa(EntityRendererProvider.Context contexto) {
            super(contexto, new ModeloMedusa(contexto.bakeLayer(MEDUSA)), 0.2F);
        }

        @Override
        public ResourceLocation getTextureLocation(MedusaEstelar quien) {
            return TEXTURA;
        }

        @Override
        protected RenderType getRenderType(MedusaEstelar quien, boolean visible, boolean casi, boolean contorno) {
            return RenderType.entityTranslucentEmissive(TEXTURA);
        }

        @Override
        protected int getBlockLightLevel(MedusaEstelar quien, BlockPos donde) {
            return 15;
        }
    }

    private static final class DibujoZorro extends MobRenderer<ZorroLunar, ModeloZorro> {
        private static final ResourceLocation TEXTURA = textura("zorro_lunar");

        DibujoZorro(EntityRendererProvider.Context contexto) {
            super(contexto, new ModeloZorro(contexto.bakeLayer(ZORRO)), 0.4F);
        }

        @Override
        public ResourceLocation getTextureLocation(ZorroLunar quien) {
            return TEXTURA;
        }

        /** Brilla un poco: se le ve de lejos en la noche. */
        @Override
        protected int getBlockLightLevel(ZorroLunar quien, BlockPos donde) {
            return Math.max(9, super.getBlockLightLevel(quien, donde));
        }

        @Override
        protected void scale(ZorroLunar quien, com.mojang.blaze3d.vertex.PoseStack pose, float parcial) {
            float tamano = quien.isBaby() ? 0.55F : 1;
            pose.scale(tamano, tamano, tamano);
        }
    }

    private static final class DibujoSombra extends HumanoidMobRenderer<Sombra, HumanoidModel<Sombra>> {
        private static final ResourceLocation TEXTURA = textura("sombra");

        DibujoSombra(EntityRendererProvider.Context contexto) {
            super(contexto, new HumanoidModel<>(contexto.bakeLayer(SOMBRA)), 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(Sombra quien) {
            return TEXTURA;
        }
    }
}
