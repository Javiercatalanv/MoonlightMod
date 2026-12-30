package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.celestial.Aelyra;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;

/**
 * Las plumas de luz que pierde Aelyra mientras se agota. Salen de donde está cada pluma de su cuerpo y siguen cayendo aunque ella ya no
 * esté. Todo sale del estado sincronizado: quien se reconecta ve solo las que faltan.
 */
public final class PlumasDelCierre {
    private static final RenderType PLUMA = capa("pluma_residual"), CHISPA = capa("chispa_residual");
    private static final CaidaDePlumas CAIDA = new CaidaDePlumas();
    private static int deQuien = -1;
    private static Level donde;
    private static double suelo;

    private PlumasDelCierre() {}

    private static RenderType capa(String cual) {
        return RenderType.entityTranslucentEmissive(MoonLightCielo.id("textures/particle/" + cual + ".png"));
    }

    private static CaidaDePlumas.Fase fase(Aelyra quien) {
        var estado = quien.estado();
        if (estado.fase() != 3) return null;
        return switch (estado.accion()) {
            case RECONOCIMIENTO -> CaidaDePlumas.Fase.RECONOCIMIENTO;
            case CAIDA -> CaidaDePlumas.Fase.CAIDA;
            default -> switch (estado.clipCierre()) {
                case "RESISTENCIA_I" -> CaidaDePlumas.Fase.PRIMERO;
                case "RESPIRO" -> CaidaDePlumas.Fase.PAUSA;
                case "RESISTENCIA_II" -> CaidaDePlumas.Fase.SEGUNDO;
                case "ULTIMA_MIRADA" -> CaidaDePlumas.Fase.ESPERA;
                case null, default -> null;
            };
        };
    }

    /** Con el cuerpo ya en su pose de este cuadro. */
    static void seguir(Aelyra quien, Esqueleto cuerpo, float rumbo, float parcial) {
        var fase = fase(quien);
        var cuantas = Minecraft.getInstance().options.particles().get();
        if (fase == null || cuantas == ParticleStatus.MINIMAL || quien.isInvisible()) return;
        if (deQuien != quien.getId() || donde != quien.level()) {
            limpiar();
            deQuien = quien.getId();
            donde = quien.level();
        }
        var aqui = quien.getPosition(parcial);
        suelo = aqui.y;
        CAIDA.paso(quien.estado().serie(), fase, (int) quien.tiempo(0), quien.level().getGameTime(), cuantas != ParticleStatus.ALL, (hueso, lejos) -> {
            if (!cuerpo.tieneHueso(hueso)) return null;
            var p = EfectosAelyra.enMundo(cuerpo.matriz(cuerpo.hueso(hueso)).transformPosition(new Vector3f(0, (float) lejos, 0)), aqui, rumbo);
            return new CaidaDePlumas.Origen(p.x, p.y, p.z);
        });
    }

    private static void limpiar() {
        CAIDA.limpiar();
        deQuien = -1;
        donde = null;
    }

    @SubscribeEvent
    static void sale(ClientPlayerNetworkEvent.LoggingOut evento) {
        limpiar();
    }

    @SubscribeEvent
    static void dibujar(RenderLevelStageEvent evento) {
        if (evento.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || donde == null) return;
        var juego = Minecraft.getInstance();
        if (juego.level != donde) {
            limpiar();
            return;
        }
        double ahora = juego.level.getGameTime() + evento.getPartialTick().getGameTimeDeltaPartialTick(false);
        var camara = evento.getCamera();
        var ojo = camara.getPosition();
        var pinceles = juego.renderBuffers().bufferSource();
        var pose = evento.getPoseStack();
        // Primero todas las plumas y después todas las chispas: cada una tiene su pincel.
        for (int tipo = 0; tipo < 2; tipo++) {
            int cual = tipo;
            var pincel = new VertexConsumer[1];
            CAIDA.dibujar(ahora, suelo, mota -> {
                if (mota.tipo() != cual) return;
                if (pincel[0] == null) pincel[0] = pinceles.getBuffer(cual == 0 ? PLUMA : CHISPA);
                pose.pushPose();
                pose.translate(mota.x() - ojo.x, mota.y() - ojo.y, mota.z() - ojo.z);
                pose.mulPose(camara.rotation());
                pose.mulPose(Axis.ZP.rotation((float) mota.angulo()));
                float alto = (float) mota.tam() / 2, ancho = cual == 1 ? alto : alto * (0.45F + 0.54F * Math.abs(Mth.cos((float) (0.12 * (ahora % 1000) + mota.angulo()))));
                int color = Trazos.color(0xFFFFFF, (float) mota.alfa());
                Trazos.punto(pincel[0], pose, -ancho, alto, 0, 0, 0, color);
                Trazos.punto(pincel[0], pose, -ancho, -alto, 0, 0, 1, color);
                Trazos.punto(pincel[0], pose, ancho, -alto, 0, 1, 1, color);
                Trazos.punto(pincel[0], pose, ancho, alto, 0, 1, 0, color);
                pose.popPose();
            });
            if (pincel[0] != null) pinceles.endBatch(cual == 0 ? PLUMA : CHISPA);
        }
    }
}
