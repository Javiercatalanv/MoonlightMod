package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import moonlight.cielo.celestial.Cosmeticos;
import moonlight.cielo.celestial.FlechaCelestial;
import moonlight.cielo.celestial.PedestalReliquia;
import moonlight.cielo.celestial.Reliquias;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Cómo se ven las reliquias: en la mano, puestas, volando y sobre un pedestal. Aquí no hay ninguna regla. */
final class DibujoReliquias {
    private DibujoReliquias() {}

    static void registrar(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers evento) -> {
            evento.registerEntityRenderer(Reliquias.FLECHA_LANZADA.get(), Vuela::new);
            evento.registerBlockEntityRenderer(Reliquias.VITRINA.get(), contexto -> new Exhibe());
            evento.registerBlockEntityRenderer(Reliquias.EFIGIE.get(), contexto -> new Adorna());
        });
        bus.addListener((EntityRenderersEvent.AddLayers evento) -> {
            for (var piel : evento.getSkins()) if (evento.getSkin(piel) instanceof PlayerRenderer dibujo) {
                dibujo.addLayer(new Puestas(dibujo));
                unasSolas(dibujo, evento.getEntityModels());
            }
        });
        bus.addListener((RegisterClientReloadListenersEvent evento) -> evento.registerReloadListener((ResourceManagerReloadListener) recursos -> {
            Esqueleto.olvidar();
            DibujoVisita.olvidar();
        }));
        bus.addListener(ArmaduraLuz::registrar);
        PantallaCosmeticos.registrar(bus);
        EclipseVisual.registrar(bus);
        bus.addListener((RegisterClientExtensionsEvent evento) -> evento.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer uno;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (uno == null) uno = new EnMano();
                return uno;
            }
        }, moonlight.cielo.libro.Libro.LIBRO.get(), Reliquias.CORONA.get(), Reliquias.PEDESTAL_LUZ_OBJETO.get(), Reliquias.PEDESTAL_SOMBRAS_OBJETO.get(), Reliquias.ARCO.get()));
        // Un arco que no es el del juego tiene que decir él mismo cuánto está tensado.
        bus.addListener((FMLClientSetupEvent evento) -> evento.enqueueWork(() -> {
            ItemProperties.register(Reliquias.ARCO.get(), ResourceLocation.withDefaultNamespace("pull"), (objeto, mundo, quien, semilla) -> {
                boolean tensa = quien != null && quien.isUsingItem() && quien.getUseItem() == objeto;
                float cuanto = tensa ? (objeto.getUseDuration(quien) - quien.getUseItemRemainingTicks()) / 20F : 0;
                // Minecraft pregunta esto justo antes de dibujar ese mismo objeto: así sabe el dibujo cuánto está tensado.
                if (tensa) {
                    tensado = objeto;
                    tension = cuanto;
                } else if (tensado == objeto) tensado = ItemStack.EMPTY;
                return cuanto;
            });
            ItemProperties.register(Reliquias.ARCO.get(), ResourceLocation.withDefaultNamespace("pulling"), (objeto, mundo, quien, semilla) ->
                quien != null && quien.isUsingItem() && quien.getUseItem() == objeto ? 1 : 0);
        }));
    }

    /** Si se pudo esconder los élitros y la capa debajo de las alas. Si no, con élitros se esconden las alas. */
    private static boolean cede = true;

    /**
     * Con las alas de Aelyra puestas, los élitros y la capa no se dibujan: se cruzarían. Siguen puestos y se vuela igual. Minecraft no deja
     * cambiar esas capas por las buenas; si otro mod las movió de lugar, se las deja tranquilas.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void unasSolas(PlayerRenderer dibujo, net.minecraft.client.model.geom.EntityModelSet modelos) {
        try {
            var campo = net.minecraft.client.renderer.entity.LivingEntityRenderer.class.getDeclaredField("layers");
            campo.setAccessible(true);
            var capas = (java.util.List<RenderLayer>) campo.get(dibujo);
            boolean elitros = false;
            for (int n = 0; n < capas.size(); n++) {
                if (capas.get(n).getClass() == net.minecraft.client.renderer.entity.layers.ElytraLayer.class) {
                    elitros = true;
                    capas.set(n, new net.minecraft.client.renderer.entity.layers.ElytraLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>>(dibujo, modelos) {
                        @Override
                        public boolean shouldRender(ItemStack objeto, AbstractClientPlayer quien) {
                            return Cosmeticos.de(quien).alas().isEmpty() && !EclipseVisual.abiertas(quien) && super.shouldRender(objeto, quien);
                        }
                    });
                } else if (capas.get(n).getClass() == net.minecraft.client.renderer.entity.layers.CapeLayer.class) {
                    capas.set(n, new net.minecraft.client.renderer.entity.layers.CapeLayer(dibujo) {
                        @Override
                        public void render(PoseStack pose, MultiBufferSource pinceles, int luz, AbstractClientPlayer quien, float paso, float cuanto, float parcial, float edad, float giro, float altura) {
                            if (Cosmeticos.de(quien).alas().isEmpty() && !EclipseVisual.abiertas(quien)) super.render(pose, pinceles, luz, quien, paso, cuanto, parcial, edad, giro, altura);
                        }
                    });
                }
            }
            cede &= elitros;
        } catch (ReflectiveOperationException | RuntimeException problema) {
            cede = false;
            com.mojang.logging.LogUtils.getLogger().warn("MoonLight: no se pueden esconder los élitros bajo las alas; con élitros se esconden las alas", problema);
        }
    }

    private static ItemStack tensado = ItemStack.EMPTY;
    private static float tension;

    /** Las dos pasadas de un modelo ya posado, con el origen de `pose` en su base y los ejes del juego. */
    private static void pintar(String cual, Esqueleto modelo, PoseStack pose, MultiBufferSource pinceles, int luz, int golpe) {
        pose.pushPose();
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.5, 0);
        dosPasadas(cual, modelo, pose, pinceles, luz, golpe);
        pose.popPose();
    }

    private static void dosPasadas(String cual, Esqueleto modelo, PoseStack pose, MultiBufferSource pinceles, int luz, int golpe) {
        modelo.dibujar(pose, pinceles.getBuffer(RenderType.entityCutoutNoCull(DibujoAelyra.entidad(cual))), luz, golpe, -1);
        modelo.brillar(pose, pinceles.getBuffer(RenderType.eyes(DibujoAelyra.entidad(cual + "_brillo"))), hueso -> -1);
    }

    private static Esqueleto quieto(String cual) {
        var modelo = Esqueleto.de(cual);
        modelo.quieto();
        modelo.posar();
        return modelo;
    }

    /** Las que no tienen un ícono plano: se dibujan con su modelo también en el inventario. */
    private static final class EnMano extends BlockEntityWithoutLevelRenderer {
        EnMano() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack objeto, ItemDisplayContext donde, PoseStack pose, MultiBufferSource pinceles, int luz, int golpe) {
            if (objeto.is(Reliquias.ARCO.get())) {
                arco(objeto, pose, pinceles, luz, golpe);
                return;
            }
            if (objeto.is(moonlight.cielo.libro.Libro.LIBRO.get())) {
                DibujoLibro.enMano(pose, pinceles, luz, golpe);
                return;
            }
            boolean corona = objeto.is(Reliquias.CORONA.get());
            String cual = corona ? "corona_equilibrio" : objeto.is(Reliquias.PEDESTAL_LUZ_OBJETO.get()) ? "pedestal_luz_eterna" : "pedestal_sombras";
            pose.pushPose();
            pose.translate(0.5, corona ? 0.3 : 0, 0.5);
            pintar(cual, quieto(cual), pose, pinceles, luz, golpe);
            pose.popPose();
        }
    }

    /** Dónde queda la cuerda en cada estado, en dieciseisavos: de `Cuerda.json`, de ChatGPT. */
    private static final float[] CUERDA = {-5.112F, -6.812F, -9.272F, -11.562F};

    private static void arco(ItemStack objeto, PoseStack pose, MultiBufferSource pinceles, int luz, int golpe) {
        boolean tensa = objeto == tensado;
        int va = !tensa ? 0 : tension >= 0.9F ? 3 : tension >= 0.65F ? 2 : 1;
        String cual = va == 0 ? "arco_plenilunio" : "arco_plenilunio_pulling_" + (va - 1);
        pose.pushPose();
        // Igual que el dibujo de un arco común, que apunta en diagonal: así sirve la postura de siempre.
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.ZP.rotationDegrees(135));
        pose.translate(3.0 / 16, 0, 0);
        pintar(cual, quieto(cual), pose, pinceles, luz, golpe);
        if (tensa) {
            pose.translate(CUERDA[va] / 16, 0, 0.864 / 16);
            pintar("flecha_celestial", Esqueleto.de("flecha_celestial").pose("CONCENTRACION", tension * 32), pose, pinceles, luz, golpe);
        }
        pose.popPose();
    }

    private static final class Exhibe implements BlockEntityRenderer<PedestalReliquia.Vitrina> {
        @Override
        public void render(PedestalReliquia.Vitrina vitrina, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz, int golpe) {
            String cual = vitrina.getBlockState().is(Reliquias.PEDESTAL_LUZ.get()) ? "pedestal_luz_eterna" : "pedestal_sombras";
            pose.pushPose();
            pose.translate(0.5, 0, 0.5);
            pintar(cual, quieto(cual), pose, pinceles, luz, golpe);
            if (!vitrina.que().isEmpty() && vitrina.getLevel() != null) {
                double ahora = vitrina.getLevel().getGameTime() % 24000 + parcial;
                // Lo más bajo de la reliquia queda sobre `fx_exhibicion`, a 17,5 unidades.
                pose.translate(0, 17.5 / 16 + 0.42 + 0.0275 * Math.sin(ahora * 0.06), 0);
                pose.mulPose(Axis.YP.rotationDegrees((float) (ahora * 1.5 % 360)));
                pose.scale(0.8F, 0.8F, 0.8F);
                Minecraft.getInstance().getItemRenderer().renderStatic(vitrina.que(), ItemDisplayContext.FIXED, luz, OverlayTexture.NO_OVERLAY, pose, pinceles, vitrina.getLevel(), 0);
            }
            pose.popPose();
        }
    }

    /** El trofeo: mira a quien lo puso, y su zafiro sube y baja. */
    private static final class Adorna implements BlockEntityRenderer<moonlight.cielo.celestial.Trofeo.Efigie> {
        @Override
        public void render(moonlight.cielo.celestial.Trofeo.Efigie cual, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz, int golpe) {
            if (cual.getLevel() == null) return;
            pose.pushPose();
            pose.translate(0.5, 0, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(180 - cual.getBlockState().getValue(moonlight.cielo.celestial.Trofeo.FACING).toYRot()));
            pintar("trofeo_aelyra", Esqueleto.de("trofeo_aelyra").pose("MEMORIA", cual.getLevel().getGameTime() % 100 + parcial), pose, pinceles, luz, golpe);
            pose.popPose();
        }
    }

    private static final class Vuela extends EntityRenderer<FlechaCelestial> {
        Vuela(EntityRendererProvider.Context contexto) {
            super(contexto);
        }

        @Override
        public ResourceLocation getTextureLocation(FlechaCelestial cual) {
            return DibujoAelyra.entidad("flecha_celestial");
        }

        @Override
        public void render(FlechaCelestial cual, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(parcial, cual.yRotO, cual.getYRot()) - 90));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(parcial, cual.xRotO, cual.getXRot())));
            float tiembla = cual.shakeTime - parcial;
            if (tiembla > 0) pose.mulPose(Axis.ZP.rotationDegrees(-Mth.sin(tiembla * 3) * tiembla));
            // El origen del modelo es el culatín; el de la flecha está cerca de la punta.
            pose.translate(-0.7, 0, 0);
            pintar("flecha_celestial", Esqueleto.de("flecha_celestial").pose("CARGADA", cual.tickCount + parcial), pose, pinceles, luz, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            super.render(cual, giro, parcial, pose, pinceles, luz);
        }
    }

    /** Lo que se lleva puesto y no es armadura del juego. */
    private static final class Puestas extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        /** Cuánto brilla cada pieza en el encendido: pares de tick e intensidad, de ChatGPT (`conjunto_luz.json`). */
        private static final float[] LUZ_ALAS = {0, 0, 45, 0, 54, 1, 62, 0.41F, 79, 0.82F, 90, 0}, LUZ_HALO = {0, 0, 57, 0, 66, 1, 74, 0.41F, 79, 0.82F, 90, 0};
        /** De `corona_equilibrio_luz.json`: primero se junta y después respira. */
        private static final float[] CONVERGE = {0, 0, 12, 0.25F, 22, 0.54F, 28, 1, 34, 0.6F, 41, 0.74F, 52, 0.16F}, RESPIRA = {0, 0.16F, 32, 0.52F, 55, 0.23F, 80, 0.16F};
        private static final int ENCIENDE = 90;

        /** Desde cuándo lleva puesta esa pieza cada quien, para mostrar el encendido una vez. */
        private final Map<AbstractClientPlayer, float[]> desde = new WeakHashMap<>();

        Puestas(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> dibujo) {
            super(dibujo);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource pinceles, int luz, AbstractClientPlayer quien, float paso, float cuanto, float parcial, float edad, float giro, float altura) {
            var luce = Cosmeticos.de(quien);
            boolean alas = !luce.alas().isEmpty() && (cede || !quien.getItemBySlot(EquipmentSlot.CHEST).canElytraFly(quien));
            boolean halo = !luce.halo().isEmpty(), corona = !luce.corona().isEmpty();
            float sube = corona ? altura(quien.getItemBySlot(EquipmentSlot.HEAD)) : 0;
            // Desde cuándo lleva cada una, cuándo se dibujó, y cuánto planea.
            var cuando = desde.computeIfAbsent(quien, q -> new float[] {-1, -1, -1, edad, 0});
            float pasaron = Mth.clamp(edad - cuando[3], 0, 5);
            cuando[3] = edad;
            cuando[4] = Mth.approach(cuando[4], quien.isFallFlying() ? 1 : 0, pasaron / 8);
            float planea = cuando[4] * cuando[4] * (3 - 2 * cuando[4]), nada = (1 - planea) * quien.getSwimAmount(parcial);
            // Quien ya las traía puestas al aparecer no vuelve a encenderse.
            float recien = quien.tickCount < 40 ? -1000 : edad;
            cuando[0] = !alas ? -1 : cuando[0] == -1 ? recien : cuando[0];
            cuando[1] = !halo ? -1 : cuando[1] == -1 ? recien : cuando[1];
            cuando[2] = !corona ? -1 : cuando[2] == -1 ? recien : cuando[2];
            if (quien.isInvisible()) return;
            EclipseVisual.cuerpo(quien, getParentModel(), pose, pinceles, luz, parcial, cuanto);
            if (alas && !EclipseVisual.abiertas(quien)) {
                pose.pushPose();
                getParentModel().body.translateAndRotate(pose);
                if (quien.getItemBySlot(EquipmentSlot.HEAD).is(Reliquias.CASCO.get())) {
                    // Con el casco de la Luz Eterna las alas bajan y se corren hacia atrás, para no cruzarlo. Medidas de ChatGPT.
                    float vuela = quien.isFallFlying() ? 1 : quien.getSwimAmount(parcial), agacha = quien.isCrouching() ? 1 - vuela : 0;
                    pose.translate(0, (0.4F + 2.5F * vuela + 1.15F * agacha) / 16, (0.9F + 1.5F * vuela + 0.7F * agacha) / 16);
                }
                pieza("alas_aelyra", edad - cuando[0], edad, LUZ_ALAS, planea, nada, pose, pinceles, luz);
                pose.popPose();
            }
            if (halo) {
                pose.pushPose();
                // Sigue la altura de la cabeza, pero de pie no se inclina con ella. Nadando o planeando sí: si no, quedaría detrás de la nuca.
                var cabeza = getParentModel().head;
                pose.translate(cabeza.x / 16, cabeza.y / 16, cabeza.z / 16);
                float sigue = Math.max(planea, nada);
                if (sigue > 0) pose.mulPose(new org.joml.Quaternionf().slerp(new org.joml.Quaternionf().rotationZYX(cabeza.zRot, cabeza.yRot, cabeza.xRot), sigue));
                // Con la corona puesta sube, para no cruzarla. Medida de ChatGPT.
                if (corona) pose.translate(0, -(1.35F + sube) / 16, 0);
                pieza("halo_luz_eterna", edad - cuando[1], edad, LUZ_HALO, 0, 0, pose, pinceles, luz);
                pose.popPose();
            }
            if (corona) {
                pose.pushPose();
                getParentModel().head.translateAndRotate(pose);
                // A 30,15 de los pies, con la cabeza en 24: ahí no cruza ni la cabeza ni su segunda capa.
                pose.translate(0, -1.5 - (6.15 + sube) / 16, 0);
                corona(edad - cuando[2], pose, pinceles, luz);
                pose.popPose();
            }
            for (var parte : EquipmentSlot.values()) {
                if (parte.isArmor() && parte != EquipmentSlot.LEGS && ArmaduraLuz.es(quien.getItemBySlot(parte)))
                    ArmaduraLuz.brillar(quien, parte, getParentModel(), pose, pinceles.getBuffer(RenderType.eyes(DibujoAelyra.entidad(quien.getItemBySlot(parte).getItemHolder().unwrapKey().orElseThrow().location().getPath() + "_brillo"))));
            }
        }

        /** Cuánto sube la corona, en dieciseisavos, para posarse sobre el casco. Con el de la Luz Eterna, la medida de ChatGPT: 34,05. */
        private static float altura(ItemStack casco) {
            if (casco.is(Reliquias.CASCO.get())) return 3.9F;
            return casco.getItem() instanceof net.minecraft.world.item.ArmorItem ? 1 : 0;
        }

        private static void pieza(String cual, float t, float edad, float[] curva, float planea, float nada, PoseStack pose, MultiBufferSource pinceles, int luz) {
            var modelo = Esqueleto.de(cual);
            boolean enciende = t >= 0 && t < ENCIENDE;
            modelo.quieto();
            // El halo gira siempre, por su cuenta.
            if (cual.startsWith("halo")) modelo.sumar("ORBITA", edad);
            float quieta = 1 - planea - nada;
            if (enciende) modelo.sumar("ENERGIA_CELESTIAL", t, quieta);
            else if (!cual.startsWith("halo")) modelo.sumar("REPOSO", t < 0 ? edad : t - ENCIENDE, quieta);
            modelo.sumar("PLANEO", edad, planea);
            // Al nadar, las alas reman. El halo no: gira igual que siempre.
            if (cual.equals("alas_aelyra")) modelo.sumar("NADO", edad, nada);
            modelo.posar();
            dosPasadas(cual, modelo, pose, pinceles, luz, OverlayTexture.NO_OVERLAY);
            float f = enciende ? curva(curva, t) : 0;
            // La máscara del pulso va sobre la malla entera, con profundidad y sin sumar blanco.
            if (f > 0.01F) modelo.dibujar(pose, pinceles.getBuffer(RenderType.entityTranslucentEmissive(DibujoAelyra.entidad(cual + "_pulso"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, Trazos.color(0xFFFFFF, f));
        }

        /** La Corona del Equilibrio: al ponerla sus dos mitades se juntan, y después respira. */
        static void corona(float t, PoseStack pose, MultiBufferSource pinceles, int luz) {
            boolean junta = t >= 0 && t < 52;
            float va = junta ? t : Mth.positiveModulo(t - 52, 80);
            var modelo = Esqueleto.de("corona_equilibrio").pose(junta ? "CONVERGENCIA" : "RESPLANDOR", va);
            dosPasadas("corona_equilibrio", modelo, pose, pinceles, luz, OverlayTexture.NO_OVERLAY);
            float f = curva(junta ? CONVERGE : RESPIRA, va);
            if (f > 0.01F) modelo.dibujar(pose, pinceles.getBuffer(RenderType.entityTranslucentEmissive(DibujoAelyra.entidad("corona_equilibrio_pulso"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, Trazos.color(0xFFFFFF, f));
        }

        private static float curva(float[] puntos, float t) {
            for (int n = 0; n + 3 < puntos.length; n += 2) if (t <= puntos[n + 2]) return Mth.lerp((t - puntos[n]) / (puntos[n + 2] - puntos[n]), puntos[n + 1], puntos[n + 3]);
            return 0;
        }
    }
}
