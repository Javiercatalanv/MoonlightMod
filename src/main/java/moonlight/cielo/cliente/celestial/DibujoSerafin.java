package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.List;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.celestial.SerafinLunar;
import moonlight.cielo.logica.celestial.Serafines;
import moonlight.cielo.logica.celestial.Zona;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** El serafín, su núcleo que se carga y el rayo que sale de él. */
final class DibujoSerafin extends MobRenderer<SerafinLunar, DibujoSerafin.Cuerpo> {
    private static final ResourceLocation PIEL = DibujoAelyra.entidad("serafin_lunar");
    private static final RenderType BRILLO = RenderType.eyes(DibujoAelyra.entidad("serafin_lunar_brillo"));
    /** Cuánto tarda en aparecer y en deshacerse. */
    private static final float ENTRA = 12, CAE = 20;

    static final class Cuerpo extends EntityModel<SerafinLunar> {
        final Esqueleto huesos;
        final int nucleo;
        float carga;

        Cuerpo(Esqueleto huesos) {
            this.huesos = huesos;
            nucleo = huesos.hueso("nucleo");
        }

        @Override
        public void setupAnim(SerafinLunar quien, float paso, float fuerza, float edad, float giro, float altura) {
            huesos.quieto();
            // Cada uno aletea a su tiempo; el rayo no depende de esto.
            huesos.sumar("REPOSO", edad + quien.getId() * 23);
            huesos.posar();
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer pincel, int luz, int golpe, int color) {
            huesos.dibujar(pose, pincel, luz, golpe, color);
        }
    }

    DibujoSerafin(EntityRendererProvider.Context contexto) {
        super(contexto, new Cuerpo(new Esqueleto(contexto.getResourceManager(), "serafin")), 0.5F);
        addLayer(new EyesLayer<SerafinLunar, Cuerpo>(this) {
            @Override
            public RenderType renderType() {
                return BRILLO;
            }

            @Override
            public void render(PoseStack pose, MultiBufferSource pinceles, int luz, SerafinLunar quien,
                               float paso, float cuanto, float parcial, float edad, float giro, float altura) {
                var modelo = getParentModel();
                // Solo el núcleo sube con la carga; el resto del brillo se queda parejo.
                modelo.huesos.brillar(pose, pinceles.getBuffer(BRILLO), hueso -> {
                    int gris = Math.round(255 * (hueso == modelo.nucleo ? 0.45F + 0.55F * modelo.carga : 0.62F));
                    return 0xFF000000 | gris * 0x010101;
                });
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(SerafinLunar quien) {
        return PIEL;
    }

    @Override
    protected float getFlipDegrees(SerafinLunar quien) {
        return 0;
    }

    @Override
    protected int getBlockLightLevel(SerafinLunar quien, BlockPos donde) {
        return Math.max(9, super.getBlockLightLevel(quien, donde));
    }

    @Override
    protected void scale(SerafinLunar quien, PoseStack pose, float parcial) {
        float nace = Mth.clamp((quien.tickCount + parcial) / ENTRA, 0.02F, 1), k = nace * nace * (3 - 2 * nace);
        if (quien.deathTime > 0) k *= Math.max(0.02F, 1 - (quien.deathTime + parcial) / CAE);
        pose.scale(k, k, k);
    }

    @Override
    public void render(SerafinLunar quien, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz) {
        var rayo = quien.rayo();
        double ahora = quien.level().getGameTime() + parcial, va = rayo == null ? -1 : ahora - rayo.nace();
        getModel().carga = rayo == null ? 0 : (float) Mth.clamp(va / rayo.aviso(), 0, 1);
        super.render(quien, giro, parcial, pose, pinceles, luz);
        var aqui = quien.getPosition(parcial);
        float edad = quien.tickCount + parcial;
        if (edad < 16) {
            pose.pushPose();
            pose.translate(0, 0.95, 0);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            Trazos.parado(pinceles.getBuffer(Trazos.atlas("ascenso")), pose, 1.7, -1.7, 1.7, (int) edad, -1);
            pose.popPose();
        }
        if (!quien.isAlive()) return;
        ampara(quien, aqui, ahora, parcial, pose, pinceles);
        if (rayo == null) return;
        ZonasPiso.dibujar(quien, List.of(rayo), aqui, ahora, pose, pinceles);
        disparo(quien, rayo, va, aqui, parcial, pose, pinceles);
    }

    /** El núcleo, en el mundo: de ahí sale el rayo. */
    private Vec3 nucleo(SerafinLunar quien, Vec3 aqui, float parcial) {
        var p = getModel().huesos.punto(getModel().nucleo);
        double x = -p.x, y = 1.501 - p.y, z = p.z, a = Math.toRadians(180 - Mth.rotLerp(parcial, quien.yBodyRotO, quien.yBodyRot));
        return new Vec3(aqui.x + x * Math.cos(a) + z * Math.sin(a), aqui.y + y, aqui.z - x * Math.sin(a) + z * Math.cos(a));
    }

    /** Un hilo de luz hasta Aelyra: mientras exista, ella recibe la mitad. */
    private void ampara(SerafinLunar quien, Vec3 aqui, double ahora, float parcial, PoseStack pose, MultiBufferSource pinceles) {
        Aelyra ella = null;
        for (var cual : quien.level().getEntitiesOfClass(Aelyra.class, quien.getBoundingBox().inflate(40))) if (cual.isAlive()) ella = cual;
        if (ella == null) return;
        var de = nucleo(quien, aqui, parcial).subtract(aqui);
        var hasta = ella.getPosition(parcial).add(0, 2.9, 0).subtract(aqui);
        haz(pose, de, hasta, () -> {
            double largo = hasta.distanceTo(de);
            var luz = pinceles.getBuffer(Trazos.LUZ);
            Trazos.tubo(luz, pose, 0.025, 0.045, 0, largo, Trazos.luz(0xC79BFF, 0.55F), Trazos.luz(0xFFE7A8, 0.35F));
            // Pulsos que viajan hacia ella.
            for (int n = 0; n < 3; n++) {
                double d = (ahora * 0.035 + n / 3.0 + quien.getId() * 0.17) % 1 * largo;
                Trazos.tubo(luz, pose, 0, 0.07, d, d + 0.3, Trazos.luz(0xFFF3C8, 0.2F), Trazos.luz(0xFFF3C8, 0.8F));
                Trazos.tubo(luz, pose, 0.07, 0, d + 0.3, d + 0.6, Trazos.luz(0xFFF3C8, 0.8F), Trazos.luz(0xFFF3C8, 0.2F));
            }
        });
    }

    /** Pone +Z apuntando de un lugar al otro. */
    private static void haz(PoseStack pose, Vec3 de, Vec3 hasta, Runnable dibuja) {
        var d = hasta.subtract(de);
        pose.pushPose();
        pose.translate(de.x, de.y, de.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(d.x, d.z)));
        pose.mulPose(Axis.XP.rotation((float) -Math.atan2(d.y, Math.hypot(d.x, d.z))));
        dibuja.run();
        pose.popPose();
    }

    /** Durante el aviso el núcleo crece y una línea fina marca por dónde irá. Al disparar, un cilindro del ancho que pega. */
    private void disparo(SerafinLunar quien, Zona rayo, double va, Vec3 aqui, float parcial, PoseStack pose, MultiBufferSource pinceles) {
        var origen = nucleo(quien, aqui, parcial);
        double a = Math.toRadians(rayo.rumbo());
        // Baja apenas: a la altura del pecho cuando llega lejos.
        var fin = new Vec3(rayo.x() - Math.sin(a) * rayo.largo(), rayo.y() + 1, rayo.z() + Math.cos(a) * rayo.largo());
        var toca = quien.level().clip(new ClipContext(origen, fin, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, quien));
        if (toca.getType() != HitResult.Type.MISS) fin = toca.getLocation();
        double largo = fin.distanceTo(origen), pasa = va - rayo.aviso();
        float carga = (float) Mth.clamp(va / rayo.aviso(), 0, 1);
        var luz = pinceles.getBuffer(Trazos.LUZ);
        haz(pose, origen.subtract(aqui), fin.subtract(aqui), () -> {
            if (pasa < 0) {
                float late = 0.75F + 0.25F * Mth.sin((float) va * (0.4F + carga * 0.9F));
                // La esfera del núcleo: crece con el cuadrado, así el final se nota.
                double r = 0.10 + 0.42 * carga * carga;
                bola(luz, pose, r, 0x9BEFFF, 0.35F + 0.65F * carga * late);
                bola(luz, pose, r * 1.9, 0x3B7BFF, 0.35F * carga * late);
                Trazos.tubo(luz, pose, 0.02 + 0.03 * carga, 0.02 + 0.03 * carga, 0, largo, Trazos.luz(0xBFF6FF, 0.25F + 0.55F * carga), Trazos.luz(0x5BB8FF, 0.10F + 0.35F * carga));
                // Anillos que se cierran sobre el núcleo.
                for (int n = 0; n < 3; n++) {
                    double k = 1 - (va / 14 + n / 3.0) % 1, ancho = 0.25 + 1.0 * k;
                    Trazos.tubo(luz, pose, ancho, ancho * 0.96, 0.05 + 0.5 * k, 0.09 + 0.5 * k, Trazos.luz(0xBFF6FF, carga * (float) (1 - k)), Trazos.luz(0xBFF6FF, carga * (float) (1 - k)));
                }
            } else {
                float queda = 1 - (float) Mth.clamp((pasa - rayo.pega()) / Zona.APAGA, 0, 1);
                double abre = Math.min(1, 0.55 + pasa * 0.45) * (0.25 + 0.75 * queda);
                Trazos.tubo(luz, pose, Serafines.MEDIO * abre, Serafines.MEDIO * abre, 0, largo, Trazos.luz(0x2F7BFF, 0.75F * queda), Trazos.luz(0x2F7BFF, 0.55F * queda));
                Trazos.tubo(luz, pose, Serafines.MEDIO * 0.62 * abre, Serafines.MEDIO * 0.62 * abre, 0, largo, Trazos.luz(0x5BF4FF, 0.9F * queda), Trazos.luz(0x5BF4FF, 0.7F * queda));
                Trazos.tubo(luz, pose, Serafines.MEDIO * 0.3 * abre, Serafines.MEDIO * 0.3 * abre, 0, largo, Trazos.luz(0xFFFFFF, queda), Trazos.luz(0xFFFFFF, 0.9F * queda));
                bola(luz, pose, 0.9 * queda + 0.1, 0x9BEFFF, queda);
            }
        });
    }

    private static void bola(VertexConsumer pincel, PoseStack pose, double r, int rgb, float fuerza) {
        for (int n = 0; n < 6; n++) {
            double a = -Math.PI / 2 + n * Math.PI / 6, b = a + Math.PI / 6;
            Trazos.tubo(pincel, pose, Math.cos(a) * r, Math.cos(b) * r, Math.sin(a) * r, Math.sin(b) * r, Trazos.luz(rgb, fuerza), Trazos.luz(rgb, fuerza));
        }
    }
}
