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
        float carga, tiempo;
        String accion;

        Cuerpo(Esqueleto huesos) {
            this.huesos = huesos;
            nucleo = huesos.hueso("nucleo");
        }

        @Override
        public void setupAnim(SerafinLunar quien, float paso, float fuerza, float edad, float giro, float altura) {
            huesos.quieto();
            // Cada uno aletea a su tiempo; el rayo no depende de esto.
            huesos.sumar("REPOSO", edad + quien.getId() * 23);
            if (accion != null) huesos.sumar(accion, tiempo);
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
        if (quien.deathTime > 0) {
            // Deja leer el quiebre de las alas antes de encoger el cuerpo.
            float t = Mth.clamp((quien.deathTime + parcial - 7) / (CAE - 7), 0, 1);
            k *= Math.max(0.02F, 1 - t * t * (3 - 2 * t));
        }
        pose.scale(k, k, k);
    }

    @Override
    public void render(SerafinLunar quien, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luz) {
        var rayo = quien.rayo();
        double ahora = quien.level().getGameTime() + parcial, va = rayo == null ? -1 : ahora - rayo.nace();
        getModel().carga = rayo == null ? 0 : (float) Mth.clamp(va / rayo.aviso(), 0, 1);
        float vuelve = quien.vuelve() ? quien.volviendo(parcial) : -1;
        // El modelo se comparte. Calcular de nuevo la pose para cada entidad, incluso en reposo.
        var cuerpo = getModel();
        cuerpo.accion = null;
        cuerpo.tiempo = 0;
        if (!quien.isAlive()) {
            cuerpo.accion = "CAIDA";
            cuerpo.tiempo = quien.deathTime + parcial;
        } else if (vuelve >= 0) {
            cuerpo.accion = "REGRESO";
            cuerpo.tiempo = vuelve;
        } else if (rayo != null && va >= 0) {
            boolean carga = va < rayo.aviso();
            cuerpo.accion = carga ? "CARGA" : "DISPARO";
            cuerpo.tiempo = (float) (carga ? va : va - rayo.aviso());
        }
        getModel().huesos.deshecho = vuelve < 0 ? 0 : Mth.clamp(vuelve / Serafines.DESHACE, 0, 1);
        super.render(quien, giro, parcial, pose, pinceles, luz);
        getModel().huesos.deshecho = 0;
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
        if (vuelve >= 0) {
            regresa(quien, vuelve, aqui, parcial, pose, pinceles);
            return;
        }
        ampara(quien, aqui, ahora, parcial, pose, pinceles);
        if (rayo == null) return;
        ZonasPiso.dibujar(quien, List.of(rayo), aqui, ahora, pose, pinceles);
        disparo(quien, rayo, va, aqui, parcial, pose, pinceles);
    }

    /** El núcleo, en el mundo: de ahí sale el rayo. */
    private Vec3 nucleo(SerafinLunar quien, Vec3 aqui, float parcial) {
        return enMundo(quien, getModel().huesos.punto(getModel().nucleo), aqui, parcial);
    }

    private static Vec3 enMundo(SerafinLunar quien, org.joml.Vector3f p, Vec3 aqui, float parcial) {
        double x = -p.x, y = 1.501 - p.y, z = p.z, a = Math.toRadians(180 - Mth.rotLerp(parcial, quien.yBodyRotO, quien.yBodyRot));
        return new Vec3(aqui.x + x * Math.cos(a) + z * Math.sin(a), aqui.y + y, aqui.z - x * Math.sin(a) + z * Math.cos(a));
    }

    /**
     * Se desintegra y su luz vuelve a ella. Cada cubo que se va de su cuerpo es un pedazo que viaja: sale de donde estaba, sube en curva
     * y entra en el pecho de Aelyra mientras se transforma.
     */
    private void regresa(SerafinLunar quien, float va, Vec3 aqui, float parcial, PoseStack pose, MultiBufferSource pinceles) {
        Aelyra ella = null;
        for (var cual : quien.level().getEntitiesOfClass(Aelyra.class, quien.getBoundingBox().inflate(40))) if (cual.isAlive()) ella = cual;
        if (ella == null) return;
        var pecho = ella.getPosition(parcial).add(0, 3.1, 0).subtract(aqui);
        // Primero las estelas de todos y después los cristales: un pincel a la vez.
        for (int capa = 0; capa < 2; capa++) {
            boolean estela = capa == 0;
            var pincel = pinceles.getBuffer(estela ? Trazos.LUZ : Trazos.SOLIDO);
            getModel().huesos.cubos((hueso, cubo, centro) -> {
                double t = (va - Esqueleto.turno(hueso, cubo) * Serafines.DESHACE) / Serafines.VIAJA;
                if (t <= 0 || t >= 1) return;
                var de = enMundo(quien, centro, aqui, parcial).subtract(aqui);
                double lado = (hueso * 13 + cubo * 7) % 11 / 5.0 - 1;
                var p = curva(de, pecho, lado, t);
                boolean dorado = (hueso + cubo) % 3 == 0;
                if (estela) {
                    var antes = curva(de, pecho, lado, Math.max(0, t - 0.10));
                    if (p.distanceTo(antes) < 0.02) return;
                    haz(pose, antes, p, () -> Trazos.tubo(pincel, pose, 0, 0.055, 0, p.distanceTo(antes), Trazos.luz(0, 0), Trazos.luz(dorado ? 0xFFD36B : 0xC79BFF, 0.8F)));
                    return;
                }
                double r = 0.085 * Math.min(1, t * 8) * (1 - 0.6 * t);
                pose.pushPose();
                pose.translate(p.x, p.y, p.z);
                pose.mulPose(Axis.YP.rotation(va * 0.4F + hueso));
                Trazos.cristal(pincel, pose, r, r * 1.7, dorado ? 0xFFFFF3BF : 0xFFF9DDFF, dorado ? 0xFFE69F42 : 0xFFA894FD);
                pose.popPose();
            });
        }
        // Lo que ella recibe: una luz en el pecho que crece, y al final una onda.
        var luz = pinceles.getBuffer(Trazos.LUZ);
        float recibe = Mth.clamp((va - Serafines.VIAJA) / Serafines.DESHACE, 0, 1), queda = 1 - Mth.clamp((va - 38) / 6, 0, 1);
        pose.pushPose();
        pose.translate(pecho.x, pecho.y, pecho.z);
        bola(luz, pose, 0.25 + 0.75 * recibe, 0xFFE7A8, 0.22F * recibe * queda);
        bola(luz, pose, 0.5 + 1.5 * recibe, 0xC79BFF, 0.12F * recibe * queda);
        pose.popPose();
        if (va > 34) {
            pose.pushPose();
            pose.translate(pecho.x, pecho.y - 3, pecho.z);
            Trazos.cupula(luz, pose, 1 + (va - 34) * 0.75, 0xFFE7A8, 0.30F * (1 - (va - 34) / 10));
            pose.popPose();
        }
    }

    private static Vec3 curva(Vec3 de, Vec3 hasta, double lado, double t) {
        double k = t * t * (3 - 2 * t);
        var d = hasta.subtract(de);
        var costado = new Vec3(d.z, 0, -d.x).normalize().scale(lado * 1.6);
        return de.add(d.scale(k)).add(costado.scale(Math.sin(Math.PI * t))).add(0, Math.sin(Math.PI * t) * 1.5, 0);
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
                // Sale fino del núcleo y se abre en el primer bloque y medio: así no tapa al serafín ni el gesto con que dispara.
                double boca = Math.min(1.5, largo);
                for (int capa = 0; capa < 3; capa++) {
                    double r = Serafines.MEDIO * (capa == 0 ? 1 : capa == 1 ? 0.62 : 0.3) * abre;
                    int rgb = capa == 0 ? 0x2F7BFF : capa == 1 ? 0x5BF4FF : 0xFFFFFF;
                    float cerca = capa == 0 ? 0.75F : capa == 1 ? 0.9F : 1, lejos = capa == 0 ? 0.55F : capa == 1 ? 0.7F : 0.9F;
                    Trazos.tubo(luz, pose, r * 0.3, r, 0, boca, Trazos.luz(rgb, cerca * queda), Trazos.luz(rgb, cerca * queda));
                    Trazos.tubo(luz, pose, r, r, boca, largo, Trazos.luz(rgb, cerca * queda), Trazos.luz(rgb, lejos * queda));
                }
                bola(luz, pose, 0.38 * queda + 0.06, 0x9BEFFF, 0.85F * queda);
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
