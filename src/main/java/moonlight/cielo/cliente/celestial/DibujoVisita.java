package moonlight.cielo.cliente.celestial;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Sonidos;
import moonlight.cielo.celestial.Santuario;
import moonlight.cielo.celestial.Visita;
import moonlight.cielo.logica.celestial.Recuerdos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Los recuerdos de quien vuelve al santuario después de vencer. Solo existen en su pantalla: ni bloques ni criaturas. */
public final class DibujoVisita {
    /** Sin luz propia: su máscara viene vacía. */
    private static final Set<String> APAGADOS = Set.of("cuentas_trono", "guijarro_dos_vetas", "gota");
    private static final float OPACO = 0.93F;
    private static final Map<String, List<Actor>> ESCENAS = new HashMap<>();

    private static Visita.Aviso visita = Visita.Aviso.NADA;
    private static Brisa brisa;
    private static net.minecraft.client.renderer.culling.Frustum vista;

    /** Uno de los que aparecen en una escena de ChatGPT, con sus claves: tick, corrimiento, tamaño y opacidad. */
    private record Actor(String cual, String clip, float sale, float dura, float[] lugar, float escala, float giro, float[][] claves) {}

    private DibujoVisita() {}

    public static void recibir(Visita.Aviso nueva) {
        visita = nueva;
    }

    static void olvidar() {
        ESCENAS.clear();
    }

    private static boolean dentro() {
        var mundo = Minecraft.getInstance().level;
        return visita.inicio() >= 0 && mundo != null && mundo.dimension().equals(Santuario.LLAVE);
    }

    @SubscribeEvent
    static void sale(ClientPlayerNetworkEvent.LoggingOut evento) {
        visita = Visita.Aviso.NADA;
        brisa = null;
    }

    // ------------------------------------------------------------- lo que se ve

    @SubscribeEvent
    static void dibujar(RenderLevelStageEvent evento) {
        if (evento.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || !dentro()) return;
        var juego = Minecraft.getInstance();
        vista = evento.getFrustum();
        double ahora = juego.level.getGameTime() + evento.getPartialTick().getGameTimeDeltaPartialTick(false);
        var c = Santuario.centro().subtract(evento.getCamera().getPosition());
        var pinceles = juego.renderBuffers().bufferSource();
        var pose = evento.getPoseStack();
        pose.pushPose();
        pose.translate(c.x, c.y, c.z);
        float va = (float) (ahora - visita.inicio());
        // Miran hacia el sur, por donde se llega.
        escena("farol_aelyra", va % 100, Recuerdos.OESTE, 180, pose, pinceles);
        escena("farol_vaelkor", va % 100, Recuerdos.ESTE, 180, pose, pinceles);
        escena("cuentas", va % 100, Recuerdos.NORTE, 0, pose, pinceles);
        if (Recuerdos.ESTANQUE.seVe(visita.hallazgos())) {
            boolean detalle = juego.options.particles().get() == ParticleStatus.ALL;
            actor(new Actor(detalle ? "estanque_equilibrio" : "estanque_plano", "BASE", 0, 1, new float[3], 1, 0, new float[0][]), 0, Recuerdos.ESTANQUE, 0, pose, pinceles);
            if (visita.aparicion() >= 0) escena("orilla", (float) (ahora - visita.aparicion()), Recuerdos.ESTANQUE, 0, pose, pinceles);
            if (visita.lanza() >= 0) escena("novena_noche", (float) (ahora - visita.lanza()), Recuerdos.ESTANQUE, 0, pose, pinceles);
            EclipseVisual.agua(pose, pinceles, visita.lanza(), juego.level.getGameTime());
        }
        pose.popPose();
        pinceles.endBatch();
    }

    private static void escena(String cual, float t, Recuerdos lugar, float giro, PoseStack pose, MultiBufferSource pinceles) {
        for (var actor : ESCENAS.computeIfAbsent(cual, DibujoVisita::leer)) if (t >= actor.sale && t <= actor.sale + actor.dura) actor(actor, t - actor.sale, lugar, giro, pose, pinceles);
    }

    private static void actor(Actor a, float t, Recuerdos lugar, float giro, PoseStack pose, MultiBufferSource pinceles) {
        var clave = clave(a.claves, t);
        float opaco = clave[4], escala = a.escala * clave[3];
        if (opaco <= 0.01F || escala <= 0) return;
        var medio = Santuario.centro().add(lugar.x, 0, lugar.z);
        if (vista != null && !vista.isVisible(new net.minecraft.world.phys.AABB(medio.add(-9, -2, -9), medio.add(9, 10, 9)))) return;
        // La placa del trono se lee desde el centro, y sus gotas quedan del mismo lado.
        if (a.cual.equals("cuentas_trono")) giro += 180;
        var juego = Minecraft.getInstance();
        int suya = LevelRenderer.getLightColor(juego.level, BlockPos.containing(Santuario.centro().add(lugar.x, 1, lugar.z)));
        int luz = LightTexture.pack(Math.max(9, LightTexture.block(suya)), LightTexture.sky(suya));
        var modelo = Esqueleto.de(a.cual);
        modelo.quieto();
        if (modelo.tiene(a.clip)) modelo.sumar(a.clip, t);
        modelo.posar();
        boolean espiritu = a.cual.startsWith("espiritu");
        // Las siluetas aparecen cubo a cubo, como todo lo que se deshace en esta historia: así no se transparentan unas plumas con otras.
        modelo.deshecho = espiritu ? 1 - Math.min(1, opaco / OPACO) : 0;
        int color = espiritu ? -1 : Math.round(Math.min(1, opaco) * 255) << 24 | 0xFFFFFF;
        pose.pushPose();
        pose.translate(lugar.x, 0, lugar.z);
        pose.mulPose(Axis.YP.rotationDegrees(giro));
        // Desde aquí, los ejes del estudio: dieciseisavos, con la altura hacia abajo.
        pose.scale(-1, -1, 1);
        pose.translate((a.lugar[0] + clave[0]) / 16, (a.lugar[1] + clave[1]) / 16, (a.lugar[2] + clave[2]) / 16);
        pose.mulPose(Axis.YP.rotationDegrees(a.giro));
        pose.scale(escala, escala, escala);
        pose.translate(0, -1.5, 0);
        var piel = DibujoAelyra.entidad(a.cual);
        modelo.dibujar(pose, pinceles.getBuffer(color == -1 ? RenderType.entityCutoutNoCull(piel) : RenderType.entityTranslucent(piel)), luz, OverlayTexture.NO_OVERLAY, color);
        if (!APAGADOS.contains(a.cual)) {
            int gris = Math.round((espiritu ? 0.8F : opaco * 0.8F) * 255);
            modelo.brillar(pose, pinceles.getBuffer(RenderType.eyes(DibujoAelyra.entidad(a.cual + "_brillo"))), hueso -> 0xFF000000 | gris * 0x010101);
        }
        modelo.deshecho = 0;
        pose.popPose();
    }

    private static float[] clave(float[][] claves, float t) {
        if (claves.length == 0) return new float[] {0, 0, 0, 1, 1};
        int b = 0;
        while (b < claves.length - 1 && claves[b][0] < t) b++;
        var fin = claves[b];
        var de = claves[Math.max(0, b - 1)];
        float k = fin[0] == de[0] ? 1 : Mth.clamp((t - de[0]) / (fin[0] - de[0]), 0, 1);
        var sale = new float[5];
        for (int n = 0; n < 5; n++) sale[n] = Mth.lerp(k, de[n + 1], fin[n + 1]);
        return sale;
    }

    private static List<Actor> leer(String cual) {
        try (var texto = Minecraft.getInstance().getResourceManager().openAsReader(MoonLightCielo.id("celestial/escenas/" + cual + ".json"))) {
            var salen = new ArrayList<Actor>();
            for (var cada : JsonParser.parseReader(texto).getAsJsonObject().getAsJsonArray("actors")) {
                var a = cada.getAsJsonObject();
                var claves = a.getAsJsonArray("keys");
                var filas = new float[claves.size()][];
                for (int n = 0; n < filas.length; n++) filas[n] = numeros(claves.get(n).getAsJsonArray());
                salen.add(new Actor(a.get("id").getAsString(), a.get("n").getAsString(), a.get("start").getAsFloat(), a.get("L").getAsFloat(), numeros(a.getAsJsonArray("org")),
                    a.get("s").getAsFloat(), a.get("yaw").getAsFloat(), filas));
            }
            return salen;
        } catch (IOException | RuntimeException problema) {
            // Sin la escena queda el santuario de siempre.
            com.mojang.logging.LogUtils.getLogger().error("No se pudo leer la escena {}", cual, problema);
            return List.of();
        }
    }

    private static float[] numeros(com.google.gson.JsonArray lista) {
        var salen = new float[lista.size()];
        for (int n = 0; n < salen.length; n++) salen[n] = lista.get(n).getAsFloat();
        return salen;
    }

    // ------------------------------------------------------------- lo que se oye

    @SubscribeEvent
    static void tick(ClientTickEvent.Post evento) {
        if (!dentro() || brisa != null && !brisa.isStopped()) return;
        brisa = new Brisa();
        Minecraft.getInstance().getSoundManager().play(brisa);
    }

    /** El patio en calma: una sola, y se va apagando al salir o cuando alguien invoca. */
    private static final class Brisa extends AbstractTickableSoundInstance {
        Brisa() {
            super(Sonidos.AELYRA_PATIO_SERENO.get(), SoundSource.AMBIENT, RandomSource.create());
            looping = true;
            delay = 0;
            volume = 0.01F;
            relative = true;
            attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override
        public void tick() {
            volume = Mth.approach(volume, dentro() ? 0.25F : 0, 0.0125F);
            if (volume <= 0) stop();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
