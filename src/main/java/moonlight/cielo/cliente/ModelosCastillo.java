package moonlight.cielo.cliente;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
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
        public void setupAnim(MoonKnight quien, float paso, float cuanto, float edad, float giro, float altura) {
            super.setupAnim(quien, paso, cuanto, edad, giro, altura);
            float saludo = quien.reverencia(edad - quien.tickCount);
            float falta = quien.enterrado(edad - quien.tickCount);
            if (falta > 0) {
                // Sale encogido y se va irguiendo.
                head.xRot = 0.8F * falta;
                rightArm.xRot = -0.5F * falta;
                leftArm.xRot = -0.5F * falta;
                return;
            }
            if (saludo > 0) {
                head.xRot = 0.7F * saludo;
                body.xRot = 0.4F * saludo;
                leftLeg.xRot = -1.3F * saludo;
                rightLeg.xRot = 1.25F * saludo;
                rightArm.xRot = -1.25F * saludo;
            } else if (quien.isAggressive() && !quien.conArquero() && quien.getAttackAnim(0) == 0) {
                rightArm.xRot = -1.35F + 0.08F * Mth.sin(edad * 0.18F);
                rightArm.yRot = -0.24F;
            }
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
            float vida = quien.getHealth() / quien.getMaxHealth();
            head.getChild("disco").zRot = edad * (vida <= 0.25F ? 0.045F : vida <= 0.6F ? 0.024F : 0.01F);
            float t = quien.avance(edad - quien.tickCount);
            float carga = t * t * (3 - 2 * t);
            float aliento = Mth.sin(edad * 0.105F);
            body.xRot += 0.019F * aliento;
            leftArm.zRot -= 0.025F * aliento;
            float despertar = quien.sentado(edad - quien.tickCount);
            if (despertar > 0) {
                rightLeg.xRot = leftLeg.xRot = -1.38F * despertar;
                head.xRot += 0.53F * despertar;
                rightArm.xRot -= 1.24F * despertar;
            }
            if (quien.deathTime > 0) {
                float cae = Math.min(1F, quien.deathTime / 14F);
                body.xRot = 0.65F * cae;
                head.xRot = 0.85F * cae;
                rightLeg.xRot = -1.4F * cae;
                leftLeg.xRot = 1.1F * cae;
                return;
            }
            body.getChild("capa").xRot = 0.10F + Math.min(0.9F, cuanto * 0.8F) + 0.04F * Mth.sin(edad * 0.07F);
            // Cada golpe se anuncia también con el cuerpo.
            switch (quien.accion()) {
                case MoonKing.TAJO -> {
                    rightArm.xRot = -0.45F - 1.25F * carga;
                    rightArm.yRot = carga;
                    body.yRot = 0.5F * carga;
                }
                case MoonKing.EMBESTIDA -> {
                    rightArm.xRot = 0.9F * carga;
                    leftArm.xRot = -0.9F * carga;
                    body.xRot = 0.38F * carga;
                }
                case MoonKing.GOLPE -> {
                    rightArm.xRot = -2.9F * carga;
                    leftArm.xRot = -2.9F * carga;
                }
                case MoonKing.RAYO -> leftArm.xRot = -2.6F * carga;
                case MoonKing.LUNA -> {
                    leftArm.xRot = -3.0F;
                    leftArm.zRot = -0.25F;
                    head.xRot = -0.35F;
                }
                case MoonKing.DISPARO -> leftArm.xRot = -1.6F;
                case MoonKing.EMBOSCADA -> {
                    rightArm.xRot = -1.1F - 1.6F * carga;
                    rightArm.yRot = 0.5F;
                    body.yRot = 0.4F;
                }
                case MoonKing.LLAMADA -> {
                    float invoca = Mth.sin(t * Mth.PI);
                    rightArm.zRot = 1.5F * invoca;
                    leftArm.zRot = -1.5F * invoca;
                    head.xRot = -0.5F;
                }
                default -> {}
            }
        }
    }

    /** Lo que brilla en la oscuridad, encima de la textura normal. */
    private static class Brillo<T extends LivingEntity, M extends EntityModel<T>> extends EyesLayer<T, M> {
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
        private static final ResourceLocation DE_SOMBRA = textura("moon_knight_sombra");
        private static final double HONDO = 2.9;

        DibujoCaballero(EntityRendererProvider.Context contexto) {
            super(contexto, new ModeloCaballero(contexto.bakeLayer(CABALLERO)), 0.5F);
            addLayer(new Brillo<>(this, "moon_knight_brillo") {
                private final RenderType deSombra = RenderType.eyes(textura("moon_knight_sombra_brillo"));

                @Override
                public void render(PoseStack pose, MultiBufferSource pinceles, int luz, MoonKnight quien, float paso, float cuanto, float parcial,
                    float edad, float giro, float altura) {
                    if (!quien.deSombra()) super.render(pose, pinceles, luz, quien, paso, cuanto, parcial, edad, giro, altura);
                    else getParentModel().renderToBuffer(pose, pinceles.getBuffer(deSombra), LightTexture.FULL_SKY, OverlayTexture.NO_OVERLAY);
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(MoonKnight quien) {
            return quien.deSombra() ? DE_SOMBRA : TEXTURA;
        }

        @Override
        public Vec3 getRenderOffset(MoonKnight quien, float parcial) {
            float falta = quien.enterrado(parcial);
            return new Vec3(0, -0.38 * quien.reverencia(parcial) - HONDO * falta * falta, 0);
        }

        @Override
        protected float getShadowRadius(MoonKnight quien) {
            return quien.saliendo() ? 0 : super.getShadowRadius(quien);
        }

        /** Mientras sale, un charco de sombra a sus pies. */
        @Override
        public void render(MoonKnight quien, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz) {
            super.render(quien, giro, parcial, pose, pinceles, luz);
            float falta = quien.enterrado(parcial);
            if (falta <= 0) return;
            float radio = 1.2F * Math.min(1, Math.min(falta * 5, (1 - falta) * 5));
            pose.pushPose();
            pose.translate(0, HONDO * falta * falta + 0.03, 0);
            DibujoRey.cuadro(pose, pinceles, DibujoRey.CHARCO, new Vec3(radio, 0, 0), new Vec3(0, 0, radio), Vec3.ZERO, 1);
            pose.popPose();
        }

        @Override
        protected void scale(MoonKnight quien, PoseStack pose, float parcial) {
            pose.scale(1.08F, 1.08F, 1.08F);
        }
    }

    private static final class DibujoRey extends HumanoidMobRenderer<MoonKing, ModeloRey> {
        private static final ResourceLocation TEXTURA = textura("moon_king");
        private static final ResourceLocation CHARCO = textura("moon_king_charco");
        private static final ResourceLocation LUNA = textura("moon_king_luna");
        private static final ResourceLocation RAYO = textura("moon_king_rayo");
        /** Más que su alto con corona y disco, para que no asome nada. */
        private static final double HONDO = 4.2;

        DibujoRey(EntityRendererProvider.Context contexto) {
            super(contexto, new ModeloRey(contexto.bakeLayer(REY)), 0.8F);
            addLayer(new Brillo<>(this, "moon_king_brillo"));
        }

        @Override
        protected float getFlipDegrees(MoonKing quien) { return 0; }

        /** Cuánto lo tapa el suelo: se dibuja más abajo, y el piso hace de máscara. */
        private static double hundido(MoonKing quien, float parcial) {
            float va = quien.avance(parcial);
            return switch (quien.accion()) {
                case MoonKing.HUNDIRSE -> HONDO * va * va;
                case MoonKing.EMERGER -> HONDO * (1 - va) * (1 - va);
                default -> 0;
            };
        }

        @Override
        public Vec3 getRenderOffset(MoonKing quien, float parcial) {
            double bajar = quien.deathTime > 0 ? Math.min(1, (quien.deathTime + parcial) / 14.0)
                : quien.sentado(parcial);
            return new Vec3(0, -hundido(quien, parcial) - 0.55 * bajar, 0);
        }

        @Override
        protected float getShadowRadius(MoonKing quien) {
            return quien.enSombra() ? 0 : super.getShadowRadius(quien);
        }

        /** El rayo se ve aunque el rey quede fuera de la pantalla. */
        @Override
        public boolean shouldRender(MoonKing quien, Frustum vista, double x, double y, double z) {
            return quien.accion() == MoonKing.LUNA || quien.accion() == MoonKing.DISPARO || super.shouldRender(quien, vista, x, y, z);
        }

        @Override
        public void render(MoonKing quien, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz) {
            if (quien.accion() == MoonKing.OCULTO) return;
            super.render(quien, giro, parcial, pose, pinceles, luz);
            float va = quien.avance(parcial);
            switch (quien.accion()) {
                case MoonKing.HUNDIRSE, MoonKing.EMERGER -> {
                    float radio = 1.9F * Math.min(1, Math.min(va * 4, (1 - va) * 4));
                    pose.pushPose();
                    pose.translate(0, hundido(quien, parcial) + 0.03, 0);
                    pose.mulPose(Axis.YP.rotationDegrees((quien.tickCount + parcial) * 4));
                    cuadro(pose, pinceles, CHARCO, new Vec3(radio, 0, 0), new Vec3(0, 0, radio), Vec3.ZERO, 1);
                    pose.popPose();
                }
                case MoonKing.LUNA -> luna(pose, pinceles, 1.4F * (1 - (1 - va) * (1 - va)), Math.min(1, va * 3));
                case MoonKing.DISPARO -> {
                    luna(pose, pinceles, 1.4F + 0.3F * (1 - va), 1 - va * va);
                    var desde = new Vec3(0, MoonKing.ALTO_LUNA, 0);
                    var medio = quien.rayoHasta().subtract(desde).scale(0.5);
                    if (medio.lengthSqr() < 0.01) return;
                    // Dos láminas cruzadas, a lo largo del rayo.
                    var lado = medio.cross(Math.abs(medio.normalize().y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
                    double ancho = 0.55 * (1 - va * va);
                    cuadro(pose, pinceles, RAYO, medio, lado.scale(ancho), desde.add(medio), 1);
                    cuadro(pose, pinceles, RAYO, medio, medio.normalize().cross(lado).scale(ancho), desde.add(medio), 1);
                }
                default -> {}
            }
        }

        private void luna(PoseStack pose, MultiBufferSource pinceles, float radio, float fuerza) {
            pose.pushPose();
            pose.translate(0, MoonKing.ALTO_LUNA, 0);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            cuadro(pose, pinceles, LUNA, new Vec3(radio, 0, 0), new Vec3(0, -radio, 0), Vec3.ZERO, fuerza);
            pose.popPose();
        }

        /** Un cuadro que brilla solo: `u` y `v` van del centro a sus bordes. */
        private static void cuadro(PoseStack pose, MultiBufferSource pinceles, ResourceLocation textura, Vec3 u, Vec3 v, Vec3 centro, float fuerza) {
            var pincel = pinceles.getBuffer(RenderType.entityTranslucentEmissive(textura));
            for (int n = 0; n < 4; n++) {
                int a = n == 0 || n == 3 ? -1 : 1, b = n < 2 ? -1 : 1;
                var punto = centro.add(u.scale(a)).add(v.scale(b));
                pincel.addVertex(pose.last(), (float) punto.x, (float) punto.y, (float) punto.z).setColor(1, 1, 1, Mth.clamp(fuerza, 0, 1))
                    .setUv((a + 1) / 2F, (b + 1) / 2F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
            }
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
