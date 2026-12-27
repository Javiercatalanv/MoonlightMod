package moonlight.cielo.cliente;

import com.mojang.blaze3d.vertex.PoseStack;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.castillo.MoonKing;
import moonlight.cielo.castillo.MoonKnight;
import moonlight.cielo.criatura.Criaturas;
import net.minecraft.client.model.EntityModel;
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
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Los del castillo. Cuerpo de persona, con las piezas de armadura encima. */
final class ModelosCastillo {
    private static final ModelLayerLocation CABALLERO = new ModelLayerLocation(MoonLightCielo.id("moon_knight"), "main");
    private static final ModelLayerLocation REY = new ModelLayerLocation(MoonLightCielo.id("moon_king"), "main");

    private ModelosCastillo() {}

    static void registrar(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterLayerDefinitions evento) -> {
            evento.registerLayerDefinition(CABALLERO, ModelosCastillo::caballero);
            evento.registerLayerDefinition(REY, ModelosCastillo::rey);
        });
        bus.addListener((EntityRenderersEvent.RegisterRenderers evento) -> {
            evento.registerEntityRenderer(Criaturas.CABALLERO.get(), DibujoCaballero::new);
            evento.registerEntityRenderer(Criaturas.REY.get(), DibujoRey::new);
        });
    }

    private static ResourceLocation textura(String nombre) {
        return MoonLightCielo.id("textures/entity/" + nombre + ".png");
    }

    /** Lo que comparten: yelmo, peto, hombreras y faldón. `ancho` es cuánto sobresalen las hombreras. */
    private static MeshDefinition armado(int ancho) {
        var malla = HumanoidModel.createMesh(CubeDeformation.NONE, 0);
        var raiz = malla.getRoot();
        raiz.getChild("head").addOrReplaceChild("yelmo",
            CubeListBuilder.create().texOffs(64, 0).addBox(-4.5F, -8.5F, -4.5F, 9, 9, 9), PartPose.ZERO);
        raiz.getChild("body").addOrReplaceChild("peto",
            CubeListBuilder.create().texOffs(64, 18).addBox(-4.5F, -0.5F, -2.5F, 9, 8, 5), PartPose.ZERO);
        raiz.getChild("body").addOrReplaceChild("faldon",
            CubeListBuilder.create().texOffs(92, 18).addBox(-4, 11, -2.6F, 8, 8, 0.1F), PartPose.ZERO);
        raiz.getChild("body").addOrReplaceChild("faldon_atras",
            CubeListBuilder.create().texOffs(92, 26).addBox(-4, 11, 2.6F, 8, 8, 0.1F), PartPose.ZERO);
        raiz.getChild("right_arm").addOrReplaceChild("hombrera",
            CubeListBuilder.create().texOffs(64, 32).addBox(-3.5F - ancho, -3.6F, -3, 6 + ancho, 5, 6), PartPose.ZERO);
        raiz.getChild("left_arm").addOrReplaceChild("hombrera",
            CubeListBuilder.create().texOffs(64, 32).mirror().addBox(-2.5F, -3.6F, -3, 6 + ancho, 5, 6), PartPose.ZERO);
        return malla;
    }

    private static LayerDefinition caballero() {
        var malla = armado(0);
        // Una luna creciente acostada sobre el yelmo.
        malla.getRoot().getChild("head").addOrReplaceChild("cresta", CubeListBuilder.create()
            .texOffs(100, 0).addBox(-3, -10, -0.5F, 6, 2, 1)
            .texOffs(100, 3).addBox(-5, -12, -0.5F, 2, 3, 1)
            .texOffs(100, 3).addBox(3, -12, -0.5F, 2, 3, 1)
            .texOffs(106, 3).addBox(-6, -14, -0.5F, 1, 3, 1)
            .texOffs(106, 3).addBox(5, -14, -0.5F, 1, 3, 1), PartPose.ZERO);
        return LayerDefinition.create(malla, 128, 128);
    }

    private static LayerDefinition rey() {
        var malla = armado(2);
        var raiz = malla.getRoot();
        // La corona de cinco puntas, y detrás un disco de luna que gira despacio.
        raiz.getChild("head").addOrReplaceChild("corona", CubeListBuilder.create()
            .texOffs(100, 0).addBox(-5, -10.5F, -5, 10, 2, 1).texOffs(100, 0).addBox(-5, -10.5F, 4, 10, 2, 1)
            .texOffs(100, 2).addBox(-5, -13.5F, -5.1F, 1, 5, 1).texOffs(100, 2).addBox(4, -13.5F, -5.1F, 1, 5, 1)
            .texOffs(104, 2).addBox(-0.5F, -15.5F, -5.2F, 1, 7, 1)
            .texOffs(100, 2).addBox(-5, -12.5F, 4.1F, 1, 4, 1).texOffs(100, 2).addBox(4, -12.5F, 4.1F, 1, 4, 1), PartPose.ZERO);
        raiz.getChild("head").addOrReplaceChild("disco",
            CubeListBuilder.create().texOffs(0, 64).addBox(-12, -12, 0, 24, 24, 0.1F), PartPose.offset(0, -7, 6.5F));
        raiz.getChild("body").addOrReplaceChild("capa",
            CubeListBuilder.create().texOffs(48, 64).addBox(-7, 0, 0, 14, 22, 0.1F), PartPose.offset(0, 0, 3.2F));
        return LayerDefinition.create(malla, 128, 128);
    }

    private static final class ModeloCaballero extends HumanoidModel<MoonKnight> {
        ModeloCaballero(ModelPart raiz) {
            super(raiz);
        }

        @Override
        public void prepareMobModel(MoonKnight quien, float paso, float cuanto, float parcial) {
            rightArmPose = quien.conArquero() && quien.isAggressive() ? ArmPose.BOW_AND_ARROW : ArmPose.ITEM;
            super.prepareMobModel(quien, paso, cuanto, parcial);
        }
    }

    private static final class ModeloRey extends HumanoidModel<MoonKing> {
        ModeloRey(ModelPart raiz) {
            super(raiz);
        }

        @Override
        public void setupAnim(MoonKing quien, float paso, float cuanto, float edad, float giro, float altura) {
            rightArmPose = ArmPose.ITEM;
            super.setupAnim(quien, paso, cuanto, edad, giro, altura);
            head.getChild("disco").zRot = edad * 0.01F;
            body.getChild("capa").xRot = 0.10F + Math.min(0.9F, cuanto * 0.8F) + 0.04F * Mth.sin(edad * 0.07F);
            // Cada golpe se anuncia también con el cuerpo.
            switch (quien.accion()) {
                case MoonKing.TAJO -> {
                    rightArm.xRot = -1.7F;
                    rightArm.yRot = 1.0F;
                    body.yRot = 0.35F;
                }
                case MoonKing.EMBESTIDA -> {
                    rightArm.xRot = 0.9F;
                    leftArm.xRot = -0.9F;
                    body.xRot = 0.25F;
                }
                case MoonKing.GOLPE -> {
                    rightArm.xRot = -2.9F;
                    leftArm.xRot = -2.9F;
                }
                case MoonKing.RAYO -> leftArm.xRot = -2.6F;
                case MoonKing.LLAMADA -> {
                    rightArm.zRot = 1.5F;
                    leftArm.zRot = -1.5F;
                    head.xRot = -0.5F;
                }
                default -> {}
            }
        }
    }

    /** Lo que brilla en la oscuridad, encima de la textura normal. */
    private static final class Brillo<T extends LivingEntity, M extends EntityModel<T>> extends EyesLayer<T, M> {
        private final RenderType tipo;

        Brillo(RenderLayerParent<T, M> dibujo, String nombre) {
            super(dibujo);
            tipo = RenderType.eyes(textura(nombre));
        }

        @Override
        public RenderType renderType() {
            return tipo;
        }
    }

    private static final class DibujoCaballero extends HumanoidMobRenderer<MoonKnight, ModeloCaballero> {
        private static final ResourceLocation TEXTURA = textura("moon_knight");

        DibujoCaballero(EntityRendererProvider.Context contexto) {
            super(contexto, new ModeloCaballero(contexto.bakeLayer(CABALLERO)), 0.5F);
            addLayer(new Brillo<>(this, "moon_knight_brillo"));
        }

        @Override
        public ResourceLocation getTextureLocation(MoonKnight quien) {
            return TEXTURA;
        }

        @Override
        protected void scale(MoonKnight quien, PoseStack pose, float parcial) {
            pose.scale(1.08F, 1.08F, 1.08F);
        }
    }

    private static final class DibujoRey extends HumanoidMobRenderer<MoonKing, ModeloRey> {
        private static final ResourceLocation TEXTURA = textura("moon_king");

        DibujoRey(EntityRendererProvider.Context contexto) {
            super(contexto, new ModeloRey(contexto.bakeLayer(REY)), 0.8F);
            addLayer(new Brillo<>(this, "moon_king_brillo"));
        }

        @Override
        public ResourceLocation getTextureLocation(MoonKing quien) {
            return TEXTURA;
        }

        @Override
        protected void scale(MoonKing quien, PoseStack pose, float parcial) {
            pose.scale(1.55F, 1.55F, 1.55F);
        }
    }
}
