package moonlight.cielo.cliente;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.criatura.Criaturas;
import moonlight.cielo.criatura.MedusaEstelar;
import moonlight.cielo.criatura.Sombra;
import moonlight.cielo.criatura.ZorroLunar;
import moonlight.cielo.mar.AtaqueAstro;
import moonlight.cielo.mar.Eclipse;
import moonlight.cielo.mar.EsquirlaLuz;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HierarchicalModel;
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
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Quaternionf;

/** La forma y el movimiento de las criaturas. Las medidas calzan con las texturas de `textures/entity`. */
final class Modelos {
    private static final ModelLayerLocation MEDUSA = capa("medusa_estelar");
    private static final ModelLayerLocation ZORRO = capa("zorro_lunar");
    private static final ModelLayerLocation SOMBRA = capa("sombra");
    private static final ModelLayerLocation ECLIPSE = capa("eclipse");
    private static final ModelLayerLocation ESQUIRLA = capa("esquirla_luz");
    private static final ResourceLocation TEXTURA_SOL = textura("eclipse_sol");
    /** A qué escala se dibujan el sol y la luna: calza con `Eclipse.porte()`. */
    private static final float PORTE_ASTRO = 3.2F * 0.7F;
    private static final int TENTACULOS = 8;

    private Modelos() {}

    static void registrar(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterLayerDefinitions evento) -> {
            evento.registerLayerDefinition(MEDUSA, Modelos::medusa);
            evento.registerLayerDefinition(ZORRO, Modelos::zorro);
            evento.registerLayerDefinition(ECLIPSE, Modelos::eclipse);
            evento.registerLayerDefinition(ESQUIRLA, Modelos::esquirlaSola);
            evento.registerLayerDefinition(SOMBRA, () -> LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0), 64, 64));
        });
        bus.addListener((EntityRenderersEvent.RegisterRenderers evento) -> {
            evento.registerEntityRenderer(Criaturas.MEDUSA.get(), DibujoMedusa::new);
            evento.registerEntityRenderer(Criaturas.ZORRO.get(), DibujoZorro::new);
            evento.registerEntityRenderer(Criaturas.ECLIPSE.get(), DibujoEclipse::new);
            evento.registerEntityRenderer(Criaturas.ESQUIRLA.get(), DibujoEsquirla::new);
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
            // En dos tramos: la punta se dobla un poco después.
            campana.addOrReplaceChild("tentaculo" + n, CubeListBuilder.create().texOffs(n * 8, 32).addBox(-1, 0, 0, 2, 6, 0),
                PartPose.offsetAndRotation((float) Math.sin(giro) * 4.5F, 0, (float) Math.cos(giro) * 4.5F, 0, (float) giro, 0))
                .addOrReplaceChild("punta", CubeListBuilder.create().texOffs(n * 8, 38).addBox(-1, 0, 0, 2, 4, 0), PartPose.offset(0, 6, 0));
        }
        return LayerDefinition.create(malla, 64, 64);
    }

    private static LayerDefinition eclipse() {
        var malla = new MeshDefinition();
        // Tres modelos independientes; el renderer conserva las esquirlas y el rayo.
        var centro = malla.getRoot().addOrReplaceChild("centro", CubeListBuilder.create(), PartPose.offset(0, 13, 0));
        GeometriaEclipse.eclipse(centro);
        GeometriaEclipse.sol(centro);
        GeometriaEclipse.luna(centro);
        // Las esquirlas del sol, tres por lado y de arriba abajo. Van donde las pone AtaqueAstro.
        for (int n = 0; n < AtaqueAstro.ESQUIRLAS; n++) {
            float porte = 16 / PORTE_ASTRO;
            centro.addOrReplaceChild("esquirla" + n, esquirla(), PartPose.offset((float) AtaqueAstro.alLado(n / 2) * porte * (n % 2 == 0 ? -1 : 1),
                (float) AtaqueAstro.ENTRE_FILAS * porte * (n / 2 - 1), 0));
        }
        return LayerDefinition.create(malla, 256, 128);
    }

    private static CubeListBuilder esquirla() {
        return CubeListBuilder.create()
            .texOffs(100, 40).addBox(-1.5F, -2.5F, -1.5F, 3, 5, 3)
            .texOffs(116, 40).addBox(-0.5F, -4.5F, -0.5F, 1, 9, 1)
            .texOffs(124, 40).addBox(-2.5F, -1, -0.5F, 5, 2, 1)
            .texOffs(138, 40).addBox(-0.5F, -1, -2.5F, 1, 2, 5)
            .texOffs(152, 40).addBox(-1, -3.5F, -1, 2, 2, 2)
            .texOffs(152, 40).addBox(-1, 1.5F, -1, 2, 2, 2);
    }

    private static LayerDefinition esquirlaSola() {
        var malla = new MeshDefinition();
        malla.getRoot().addOrReplaceChild("esquirla", esquirla(), PartPose.ZERO);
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
        // La cola va en dos tramos que se reparten el dibujo del original: por eso cada cara toma el suyo.
        tramo(raiz, "cola", 5, 35, EnumSet.of(Direction.NORTH, Direction.WEST, Direction.EAST), 10, 35, EnumSet.of(Direction.SOUTH), 5, 30, EnumSet.of(Direction.DOWN, Direction.UP), PartPose.offset(0, 15, 6));
        tramo(raiz.getChild("cola"), "punta", 5, 35, EnumSet.of(Direction.NORTH, Direction.DOWN, Direction.UP), 0, 35, EnumSet.of(Direction.WEST), 10, 35, EnumSet.of(Direction.SOUTH, Direction.EAST), PartPose.offset(0, 0, 5));
        var pata = CubeListBuilder.create().texOffs(36, 12).addBox(-1, 0, -1, 2, 6, 2);
        raiz.addOrReplaceChild("pata0", pata, PartPose.offset(-1.9F, 18, -3.5F));
        raiz.addOrReplaceChild("pata1", pata, PartPose.offset(1.9F, 18, -3.5F));
        raiz.addOrReplaceChild("pata2", pata, PartPose.offset(-1.9F, 18, 5.5F));
        raiz.addOrReplaceChild("pata3", pata, PartPose.offset(1.9F, 18, 5.5F));
        return LayerDefinition.create(malla, 64, 64);
    }

    private static void tramo(net.minecraft.client.model.geom.builders.PartDefinition de, String cual, int u0, int v0, Set<Direction> c0, int u1, int v1, Set<Direction> c1,
        int u2, int v2, Set<Direction> c2, PartPose donde) {
        de.addOrReplaceChild(cual, CubeListBuilder.create().texOffs(u0, v0).addBox(-2.5F, -2.5F, 0, 5, 5, 5, c0).texOffs(u1, v1).addBox(-2.5F, -2.5F, 0, 5, 5, 5, c1)
            .texOffs(u2, v2).addBox(-2.5F, -2.5F, 0, 5, 5, 5, c2), donde);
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
                var tentaculo = campana.getChild("tentaculo" + n);
                tentaculo.xRot = 0.18F + 0.22F * Mth.sin(edad * 0.12F - 0.9F + n * 0.4F);
                tentaculo.getChild("punta").xRot = 7 * Mth.DEG_TO_RAD * Mth.sin(edad * 0.12F - 1.55F + n * 0.4F);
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
            float a = quien.sentado(edad - quien.tickCount), respira = edad * 0.09F;
            // De pie a sentado y de vuelta, con la misma cuenta: a la mitad de camino se puede arrepentir sin saltos.
            var cabeza = raiz.getChild("cabeza");
            cabeza.yRot = giro * Mth.DEG_TO_RAD;
            cabeza.xRot = altura * Mth.DEG_TO_RAD - 2 * Mth.DEG_TO_RAD * Mth.sin(respira);
            cabeza.y -= 3 * a;
            cabeza.z += 2 * a;
            var cuerpo = raiz.getChild("cuerpo");
            cuerpo.xRot = -0.65F * a;
            cuerpo.y += 1.5F * a;
            var cola = raiz.getChild("cola");
            cola.yRot = 0.15F * Mth.sin(respira);
            cola.xRot = -0.25F * (1 - a);
            cola.y += 6 * a;
            cola.z -= a;
            var punta = cola.getChild("punta");
            punta.xRot = -(1 - a) * (5 + 3 * Mth.sin(respira - 0.5F)) * Mth.DEG_TO_RAD;
            punta.yRot = 4 * Mth.DEG_TO_RAD * Mth.sin(respira - 0.6F);
            for (int n = 0; n < 4; n++) {
                float fase = n == 0 || n == 3 ? 0 : Mth.PI;
                var pata = raiz.getChild("pata" + n);
                pata.xRot = Mth.cos(paso * 0.6662F + fase) * 1.2F * cuanto * (1 - a);
                if (n < 2 || a == 0) continue;
                // Las de atrás se doblan hacia adelante sin hundirse en el piso.
                pata.xRot -= Mth.HALF_PI * a;
                pata.y += Math.min(5 * a, 6 - 6 * Mth.cos(a * Mth.HALF_PI) - Mth.sin(a * Mth.HALF_PI)) + 0.14F * Mth.sin(a * Mth.PI);
                pata.z -= 0.5F * a;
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
            float porte = (quien.agotado() ? 0.5F : quien.debil() ? 0.8F : 1) * (1 + 0.05F * Mth.sin(edad * 0.11F));
            var eclipse = centro.getChild("eclipse");
            var sol = centro.getChild("sol");
            var luna = centro.getChild("luna");
            int forma = quien.forma();
            eclipse.visible = forma == Eclipse.ENTERO || forma == Eclipse.MITAD;
            sol.visible = forma == Eclipse.SOL;
            luna.visible = forma == Eclipse.LUNA;

            float parcial = edad - quien.tickCount;
            float cargaComun = EfectosEclipse.cargaComun(quien, parcial);
            float impacto = EfectosEclipse.impactoComun(quien, parcial);
            float cargaSolar = EfectosEclipse.cargaSolar(quien, parcial);
            float cargaLunar = EfectosEclipse.cargaLunar(quien, parcial);
            // Las órbitas se abren al preparar el rayo y se contraen al impactar.
            var orbita1 = eclipse.getChild("orbita1");
            var orbita2 = eclipse.getChild("orbita2");
            orbita1.zRot = edad * 0.018F + .38F * cargaComun;
            orbita2.zRot = 0.2618F - edad * 0.012F - .4F * cargaComun;
            orbita1.xRot = .31416F + .28F * cargaComun;
            orbita2.xRot = -.61087F - .20F * cargaComun;
            escalaParte(orbita1, porte * (1 + .18F * cargaComun - .12F * impacto));
            escalaParte(orbita2, porte * (1 + .22F * cargaComun - .10F * impacto));
            orbita2.visible = forma != Eclipse.MITAD;
            var fragmentos = eclipse.getChild("fragmentos");
            fragmentos.zRot = edad * 0.01F + .15F * cargaComun;
            escalaParte(fragmentos, porte * (1 + .17F * cargaComun));
            var nucleo = eclipse.getChild("nucleo");
            escalaParte(nucleo, 1 + .035F * Mth.sin(edad * .13F) + .10F * cargaComun - .06F * impacto);
            nucleo.getChild("placa_izq").zRot = -.24435F - .22F * cargaComun;
            nucleo.getChild("placa_der").zRot = .24435F + .22F * cargaComun;
            // El Sol abre la estrella cuando genera proyectiles; los pares se forman de arriba abajo.
            var rayos = sol.getChild("rayos");
            rayos.zRot = edad * .016F + .23F * cargaSolar;
            escalaParte(rayos, (quien.debil() ? .76F : 1F) * (1 + .03F * Mth.sin(edad * .15F) + .17F * cargaSolar));
            var coronaSolar = sol.getChild("orbita1");
            coronaSolar.zRot = .3927F - edad * .016F - .30F * cargaSolar;
            escalaParte(coronaSolar, porte * (1 + .20F * cargaSolar));
            escalaParte(sol.getChild("nucleo"), 1 + .035F * Mth.sin(edad * .18F) + .09F * Math.max(cargaComun, cargaSolar));

            // La Luna concentra sus piezas hacia el foco al cargar y se abre durante el disparo.
            var creciente = luna.getChild("creciente");
            creciente.zRot = .07F * Mth.sin(edad * .06F) + .12F * cargaLunar;
            creciente.yRot = -.18F * cargaLunar;
            var satelites = luna.getChild("fragmentos");
            satelites.zRot = -edad * .011F + .28F * cargaLunar;
            escalaParte(satelites, porte * (1 - .14F * cargaLunar));
            var arcoLunar = luna.getChild("orbita1");
            arcoLunar.zRot = .1745F + .12F * Mth.sin(edad * .05F) + .22F * cargaLunar;
            escalaParte(arcoLunar, porte * (1 + .14F * Math.max(cargaComun, cargaLunar)));
            var foco = luna.getChild("foco");
            escalaParte(foco, (quien.debil() ? .75F : 1F) + .42F * cargaLunar + .05F * Mth.sin(edad * .15F));
            foco.getChild("cristal_central").yRot = .6109F + edad * .025F + .7F * cargaLunar;

            int quedan = forma == Eclipse.SOL ? quien.ataque() : 0;
            int pareja = (AtaqueAstro.ESQUIRLAS - quedan) / 2;
            for (int n = 0; n < AtaqueAstro.ESQUIRLAS; n++) {
                var esquirla = centro.getChild("esquirla" + n);
                esquirla.visible = quedan > 0 && n >= AtaqueAstro.ESQUIRLAS - quedan;
                float crece = quedan == AtaqueAstro.ESQUIRLAS
                    ? EfectosEclipse.suave((quien.desdeAtaque(parcial) - (n / 2) * 4) / 14) : 1;
                float tension = n / 2 == pareja ? cargaSolar : .15F;
                escalaParte(esquirla, Math.max(.01F, crece) * (1 + .14F * tension));
                // Mantiene la posición exacta de lanzamiento; solo cambian tamaño y orientación.
                esquirla.yRot = edad * .13F + n + .45F * tension;
                esquirla.zRot = (n % 2 == 0 ? -1 : 1) * .22F * (1 - tension);
            }
        }

        private static void escalaParte(ModelPart parte, float escala) {
            parte.xScale = parte.yScale = parte.zScale = escala;
        }
    }

    private static final class DibujoEclipse extends MobRenderer<Eclipse, ModeloEclipse> {
        private static final ResourceLocation TEXTURA = textura("eclipse");
        private static final ResourceLocation LUNA = textura("eclipse_luna");

        DibujoEclipse(EntityRendererProvider.Context contexto) {
            super(contexto, new ModeloEclipse(contexto.bakeLayer(ECLIPSE)), 0);
        }

        @Override
        public ResourceLocation getTextureLocation(Eclipse quien) {
            return switch (quien.forma()) {
                case Eclipse.SOL -> TEXTURA_SOL;
                case Eclipse.LUNA -> LUNA;
                default -> TEXTURA;
            };
        }

        /** Las advertencias siguen visibles aunque el cuerpo quede fuera de cámara. */
        @Override
        public boolean shouldRender(Eclipse quien, Frustum vista, double x, double y, double z) {
            return EfectosEclipse.activo(quien) || super.shouldRender(quien, vista, x, y, z);
        }

        @Override
        public void render(Eclipse quien, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz) {
            super.render(quien, giro, parcial, pose, pinceles, luz);
            EfectosEclipse.dibujar(quien, parcial, pose, pinceles);
        }

        @Override
        protected void scale(Eclipse quien, com.mojang.blaze3d.vertex.PoseStack pose, float parcial) {
            float porte = 3.2F * quien.porte();
            pose.scale(porte, porte, porte);
        }

        @Override
        protected int getBlockLightLevel(Eclipse quien, BlockPos donde) {
            return 15;
        }
    }

    private static final class DibujoEsquirla extends EntityRenderer<EsquirlaLuz> {
        private final ModelPart esquirla;

        DibujoEsquirla(EntityRendererProvider.Context contexto) {
            super(contexto);
            esquirla = contexto.bakeLayer(ESQUIRLA).getChild("esquirla");
        }

        @Override
        public ResourceLocation getTextureLocation(EsquirlaLuz quien) {
            return TEXTURA_SOL;
        }

        @Override
        public void render(EsquirlaLuz quien, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz) {
            var rumbo = quien.getDeltaMovement();
            EfectosEclipse.estela(quien, parcial, pose, pinceles);
            pose.pushPose();
            pose.translate(0, quien.getBbHeight() / 2, 0);
            // A lo largo de su camino, girando sobre sí misma.
            if (rumbo.lengthSqr() > 0.0001) pose.mulPose(new Quaternionf().rotationTo(0, 1, 0, (float) rumbo.x, (float) rumbo.y, (float) rumbo.z));
            pose.mulPose(Axis.YP.rotation((quien.tickCount + parcial) * 0.5F));
            pose.scale(PORTE_ASTRO, PORTE_ASTRO, PORTE_ASTRO);
            // Es pura luz: sin sombras en sus caras.
            esquirla.render(pose, pinceles.getBuffer(RenderType.eyes(TEXTURA_SOL)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            super.render(quien, giro, parcial, pose, pinceles, luz);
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
            // Con shaders lo emisivo se quema hasta quedar blanco, y se perdía el dibujo: ahí alcanza con su luz propia.
            if (visible) return Shaders.activos() ? RenderType.entityTranslucent(TEXTURA) : RenderType.entityTranslucentEmissive(TEXTURA);
            return super.getRenderType(quien, visible, casi, contorno);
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

    /** El movimiento de siempre, y la cabeza que apenas se mece cuando está quieta. */
    private static final class ModeloSombra extends HumanoidModel<Sombra> {
        ModeloSombra(ModelPart raiz) {
            super(raiz);
        }

        @Override
        public void setupAnim(Sombra quien, float paso, float cuanto, float edad, float giro, float altura) {
            super.setupAnim(quien, paso, cuanto, edad, giro, altura);
            head.xRot -= 2 * Mth.DEG_TO_RAD * Mth.sin(edad * Mth.TWO_PI / 80) * Math.max(0, 1 - cuanto);
            hat.copyFrom(head);
        }
    }

    private static final class DibujoSombra extends HumanoidMobRenderer<Sombra, HumanoidModel<Sombra>> {
        private static final ResourceLocation TEXTURA = textura("sombra");

        DibujoSombra(EntityRendererProvider.Context contexto) {
            super(contexto, new ModeloSombra(contexto.bakeLayer(SOMBRA)), 0.5F);
            addLayer(new BrilloSombra(this));
        }

        @Override
        public ResourceLocation getTextureLocation(Sombra quien) {
            return TEXTURA;
        }
    }

    /** Los ojos y la grieta del pecho. Solo se ven brillar: no alumbran nada. Con gráficos rápidos o si es invisible, no van. */
    private static final class BrilloSombra extends EyesLayer<Sombra, HumanoidModel<Sombra>> {
        private static final RenderType TIPO = RenderType.eyes(textura("sombra_brillo"));

        BrilloSombra(RenderLayerParent<Sombra, HumanoidModel<Sombra>> dibujo) {
            super(dibujo);
        }

        @Override
        public RenderType renderType() {
            return TIPO;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource pinceles, int luz, Sombra quien, float paso, float cuanto, float parcial, float edad, float giro, float altura) {
            if (quien.isInvisible() || Minecraft.getInstance().options.graphicsMode().get() == GraphicsStatus.FAST) return;
            // Se suma a la textura, que ya trae esos colores: entera, los ojos y la grieta quedaban blancos.
            getParentModel().renderToBuffer(pose, pinceles.getBuffer(TIPO), LightTexture.FULL_SKY, OverlayTexture.NO_OVERLAY, 0xFF8C8C8C);
        }
    }
}
