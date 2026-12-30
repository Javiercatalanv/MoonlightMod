package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.celestial.Cosmeticos;
import moonlight.cielo.celestial.Juramento;
import moonlight.cielo.celestial.Juramento.Vista;
import moonlight.cielo.celestial.Reliquias;
import moonlight.cielo.logica.eclipse.Amparo;
import moonlight.cielo.logica.eclipse.CoronaEquilibrio;
import moonlight.cielo.logica.eclipse.Eclipse;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Lo que se ve de Eternal Eclipse: las seis alas, el amparo de los dos, los golpes, el indicador y el reflejo del estanque. Todo sale
 * del momento que confirmó el servidor; aquí no se decide nada. Arte y tiempos de Eternal Eclipse v4.1.
 */
public final class EclipseVisual {
    private static final int DEUDA = 12, TREGUA = 20, CANCELA = 3, ABRE = 11, DESPLIEGA = 19;
    /** Donde nacen las alas, desde la raíz del cuerpo: ahí crecen, y desde la izquierda parte la sombra. */
    private static final float RAIZ_Y = 3 / 16F, RAIZ_Z = 0.5F, RAIZ_X = 3 / 16F;
    private static final String[] IZQUIERDAS = {"ala_alta_izq", "ala_media_izq", "ala_baja_izq"};

    /** El momento de cada persona a la vista. Aparte de `mia`: usar otra defensa no puede cortar el final de las alas. */
    private static final Map<UUID, Vista> ALAS = new HashMap<>();
    private static Vista mia;
    private static final List<Vista> GOLPES = new ArrayList<>();
    private static long reflejo = -1;
    /** El camino de cada flecha de la deuda, y cuánto lleva sin moverse. */
    private static final Map<Integer, Camino> FLECHAS = new HashMap<>();
    /** Por dónde pasó la hoja en los últimos cinco ticks: cuándo, el medio y la punta, en los ejes de quien la lleva. */
    private static final Map<UUID, ArrayDeque<float[]>> HOJAS = new HashMap<>();

    private static final class Camino {
        final List<Vec3> puntos = new ArrayList<>();
        int apaga;
    }

    private static final KeyMapping[] TECLAS = {tecla("luz", InputConstants.KEY_Z), tecla("sombra", InputConstants.KEY_X), tecla("union", InputConstants.KEY_V)};

    private EclipseVisual() {}

    private static KeyMapping tecla(String cual, int parte) {
        return new KeyMapping("key.moonlight_cielo.ee_" + cual, InputConstants.Type.KEYSYM, parte, "key.categories.gameplay");
    }

    static void registrar(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent evento) -> {
            for (var tecla : TECLAS) evento.register(tecla);
        });
        NeoForge.EVENT_BUS.register(EclipseVisual.class);
    }

    public static void recibir(Vista que) {
        if (que.modo() == Juramento.DESCUBRE) {
            reflejo = que.inicio();
            return;
        }
        var yo = Minecraft.getInstance().player;
        if (yo != null && yo.getUUID().equals(que.id())) mia = que;
        if (que.modo() == Juramento.CUENTA) return;
        if (que.modo() == Juramento.CANCELA && que.inicio() < 0) ALAS.remove(que.id());
        else ALAS.put(que.id(), que);
        if (que.donde() != null) GOLPES.add(que);
    }

    private static void olvidar() {
        ALAS.clear();
        GOLPES.clear();
        FLECHAS.clear();
        HOJAS.clear();
    }

    @SubscribeEvent
    static void salir(ClientPlayerNetworkEvent.LoggingOut evento) {
        olvidar();
        mia = null;
        reflejo = -1;
    }

    @SubscribeEvent
    static void renace(ClientPlayerNetworkEvent.Clone evento) {
        // Otro mundo, o el mismo después de morir: nada de lo que se veía sigue ahí.
        olvidar();
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post evento) {
        var juego = Minecraft.getInstance();
        if (juego.level == null || juego.player == null) return;
        long ahora = juego.level.getGameTime();
        // De quien se perdió de vista no se guarda nada: si vuelve a la mitad, el servidor lo dice de nuevo.
        ALAS.values().removeIf(v -> ahora > v.inicio() + Eclipse.DURACION + TREGUA || juego.level.getPlayerByUUID(v.id()) == null);
        GOLPES.removeIf(v -> ahora >= v.fin() + DEUDA);
        HOJAS.keySet().removeIf(id -> !ALAS.containsKey(id));
        seguirFlechas(juego, ahora);
        for (int n = 0; n < TECLAS.length; n++) while (TECLAS[n].consumeClick())
            if (juego.screen == null && !Cosmeticos.de(juego.player).corona().isEmpty()) PacketDistributor.sendToServer(new Juramento.Orden(n + 1));
    }

    private static float suave(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static boolean reducido() {
        return Minecraft.getInstance().options.particles().get() != ParticleStatus.ALL;
    }

    // ------------------------------------------------------------- el indicador

    private static ResourceLocation gui(String cual) {
        return MoonLightCielo.id("textures/gui/eternal_eclipse_" + cual + ".png");
    }

    @SubscribeEvent
    static void indicador(RenderGuiEvent.Post evento) {
        var juego = Minecraft.getInstance();
        var v = mia;
        if (v == null || juego.player == null || juego.level == null || juego.options.hideGui || juego.screen != null || juego.player.isSpectator() || Cosmeticos.de(juego.player).corona().isEmpty()) return;
        long ahora = juego.level.getGameTime(), t = ahora - v.inicio(), u = ahora - v.fin();
        var pintor = evento.getGuiGraphics();
        int x = 8, y = pintor.guiHeight() / 2 - 16;
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        if (v.modo() == Juramento.ABRE && t >= 0 && t < Eclipse.DURACION) {
            // Nueve marcas, una menos por segundo. El comienzo corre dentro de la primera.
            if (t < 8) pintor.blit(gui("inicio"), x, y, 32 * (int) t, 0, 32, 32, 256, 32);
            else pintor.blit(gui("oro"), x, y, 32 * (int) (t / 20), 0, 32, 32, 320, 32);
            // En primera persona no se ven las manos juntarse: lo dice este borde.
            if (t >= ABRE && t < 21) pintor.fill(x + 3, y + 33, x + 29, y + 34, 0xFFFFEDBC);
            return;
        }
        boolean sombra = v.modo() == Juramento.DEUDA_LUNARIS || v.modo() == Juramento.DEUDA_ARCO;
        if ((sombra || v.modo() == Juramento.TREGUA) && u >= 0 && u < 8) {
            pintor.setColor(1, 1, 1, 1 - u / 8F);
            pintor.blit(gui(sombra ? "sombra" : "luz"), x, y, 288, 0, 32, 32, 320, 32);
            pintor.setColor(1, 1, 1, 1);
            pintor.blit(gui("salida"), x, y, 32 * (int) u, 0, 32, 32, 256, 32);
        } else if (ahora < v.listo()) {
            long falta = v.listo() - ahora;
            pintor.blit(gui("recarga"), x, y, 32 * (int) Mth.clamp((Eclipse.RECARGA - falta) * 16 / Eclipse.RECARGA, 0, 16), 0, 32, 32, 544, 32);
            pintor.drawCenteredString(juego.font, (falta + 19) / 20 + " s", x + 16, y + 34, 0xF1FFCE);
        }
        if (ahora < v.caduca()) for (int n = 0; n < CoronaEquilibrio.MAX; n++) pintor.fill(x + 3 + n * 10, y - 6, x + 9 + n * 10, y - 2, n < v.cargas() ? 0xFFFFCF70 : 0xFF594D72);
        // La defensa puesta, con su color, y después lo que falta para poder usar otra.
        if (v.poder() > 0 && ahora < v.cubre()) barra(pintor, x, y - 11, (v.cubre() - ahora) / (float) CoronaEquilibrio.VENTANA, new int[] {0xFFFFF1C4, 0xFF9A6BFF, 0xFFFFCF70}[v.poder() - 1]);
        else if (ahora < v.vuelve()) barra(pintor, x, y - 11, 1 - (v.vuelve() - ahora) / (float) CoronaEquilibrio.RECARGA, 0xFF7A7396);
    }

    private static void barra(net.minecraft.client.gui.GuiGraphics pintor, int x, int y, float cuanto, int color) {
        pintor.fill(x + 3, y, x + 29, y + 2, 0xAA1A1430);
        pintor.fill(x + 3, y, x + 3 + Math.round(26 * Mth.clamp(cuanto, 0, 1)), y + 2, color);
    }

    // ------------------------------------------------------------- las seis alas y el amparo

    private static RenderType brillo(String cual) {
        return RenderType.eyes(DibujoAelyra.entidad(cual + "_brillo"));
    }

    private static void pintar(String cual, Esqueleto modelo, PoseStack pose, MultiBufferSource pinceles, int luz, float alfa) {
        if (alfa <= 0.005F) return;
        modelo.dibujar(pose, pinceles.getBuffer(RenderType.entityTranslucent(DibujoAelyra.entidad(cual))), luz, OverlayTexture.NO_OVERLAY, Trazos.color(0xFFFFFF, alfa));
        int gris = Math.round(90 * alfa);
        modelo.brillar(pose, pinceles.getBuffer(brillo(cual)), hueso -> 0xFF000000 | gris * 0x010101);
    }

    private static void pieza(String cual, String clip, float t, PoseStack pose, MultiBufferSource pinceles, int luz, float alfa) {
        String id = "eternal_eclipse_" + cual;
        pintar(id, Esqueleto.de(id).pose(clip, t), pose, pinceles, luz, alfa);
    }

    /** Hace cuántos ticks se abrieron las de esa persona, o -1 si no las tiene. */
    public static int hace(AbstractClientPlayer quien) {
        var v = ALAS.get(quien.getUUID());
        return v == null || !abiertas(quien) ? -1 : (int) (quien.level().getGameTime() - v.inicio());
    }

    /** Si esa persona tiene las seis alas a la vista en este momento. Mientras tanto no se dibujan ni las otras alas, ni élitros, ni capa. */
    static boolean abiertas(AbstractClientPlayer quien) {
        var v = ALAS.get(quien.getUUID());
        if (v == null || quien.isInvisible()) return false;
        long t = quien.level().getGameTime() - v.inicio(), fin = v.fin() < 0 ? Eclipse.DURACION : v.fin() - v.inicio();
        return fin > ABRE && t > ABRE && t < fin + dura(v);
    }

    private static int dura(Vista v) {
        return switch (v.modo()) {
            case Juramento.TREGUA -> TREGUA;
            case Juramento.CANCELA -> CANCELA;
            case Juramento.ABRE -> 0;
            default -> DEUDA;
        };
    }

    /** `pose` ya sigue al torso. */
    static void cuerpo(AbstractClientPlayer quien, PlayerModel<?> modelo, PoseStack pose, MultiBufferSource pinceles, int luz, float parcial, float movimiento) {
        var v = ALAS.get(quien.getUUID());
        if (v == null || v.inicio() < 0 || quien.isInvisible()) return;
        var juego = Minecraft.getInstance();
        // En primera persona no se dibuja el propio cuerpo; su retrato del inventario, sí.
        if (quien == juego.getCameraEntity() && juego.options.getCameraType().isFirstPerson() && juego.screen == null) return;
        float t = quien.level().getGameTime() - v.inicio() + parcial, fin = v.fin() < 0 ? Float.POSITIVE_INFINITY : v.fin() - v.inicio(), u = t - fin;
        int dura = dura(v);
        if (t < 0 || (v.modo() == Juramento.ABRE ? t >= Eclipse.DURACION : u >= dura)) return;
        boolean baja = reducido(), tregua = v.modo() == Juramento.TREGUA;
        pose.pushPose();
        modelo.body.translateAndRotate(pose);
        var a = Amparo.ver(t, fin, false, baja || quien.isSwimming() || quien.isFallFlying(), v.modo() != Juramento.CANCELA);
        if (a.cuerpos()) for (var cual : new String[] {"espiritu_vaelkor", "espiritu_aelyra"}) pintar(cual, Esqueleto.de("ee_" + cual).pose("AMPARO", (float) a.pose()), pose, pinceles, luz, (float) a.opacidad());
        if (tregua && u >= 0) {
            pose.pushPose();
            pose.translate(0, -19 / 16F, -4 / 16F);
            if (u < 13) pieza("tregua", "TREGUA", u, pose, pinceles, luz, 1 - suave((u - 11) / 2));
            if (u >= 8) pieza("gota", "ASCENSO", u, pose, pinceles, luz, 1 - suave((u - 16) / 4));
            pose.popPose();
            // Prismas claros y oscuros que se recogen hacia el pecho.
            int cuantos = baja ? 3 : 9;
            float radio = 12 / 16F * (1 - suave(u / 11));
            for (int n = 0; n < cuantos && u < 11; n++) {
                double giro = n * Mth.TWO_PI / cuantos + u * 0.12;
                mota(n % 2 == 0 ? "aurora" : "umbra", pose, pinceles, luz, (float) Math.cos(giro) * radio, 5 / 16F + (float) Math.sin(giro) * radio, -4 / 16F, 1.4F, 0.9F * (1 - suave((u - 7) / 4)));
            }
        }
        float edad = Math.min(t, fin) - ABRE;
        if (edad > 0) alas(v, pose, pinceles, luz, edad, u, dura, tregua, baja, movimiento);
        aura(quien, pose, pinceles, t, dura > 0 ? Math.max(0, u / dura) : 0, tregua, v.modo() == Juramento.CANCELA, baja);
        pose.popPose();
        if (v.modo() == Juramento.ABRE) hoja(quien, modelo, pose, pinceles, luz, t);
    }

    /** Las dos espirales del equilibrio, y el sello que se cierra al cobrar la deuda. Van después de las alas y sin tapar lo que queda detrás. */
    private static void aura(AbstractClientPlayer quien, PoseStack pose, MultiBufferSource pinceles, float t, float salida, boolean tregua, boolean corta, boolean baja) {
        var juego = Minecraft.getInstance();
        double lejos = juego.gameRenderer.getMainCamera().getPosition().distanceToSqr(quien.position());
        if (corta || t <= ABRE || lejos > 40 * 40) return;
        var pincel = pinceles.getBuffer(Trazos.VIDRIO);
        // En un cuerpo, arriba es -Y: con la cara hacia ese lado recibe toda la luz y conserva sus colores.
        Velo.dibuja((x, y, z, rgb, f) -> pincel.addVertex(pose.last(), (float) x / 16, (float) y / 16, (float) z / 16).setColor(Trazos.color(rgb, f)).setUv(0.5F, 0.5F)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, -1, 0),
            t, salida, !tregua, baja || lejos > 24 * 24, juego.options.particles().get() == ParticleStatus.MINIMAL);
    }

    private static void alas(Vista v, PoseStack pose, MultiBufferSource pinceles, int luz, float edad, float u, int dura, boolean tregua, boolean baja, float movimiento) {
        String id = "eternal_eclipse_alas" + (baja ? "_ligeras" : "");
        float apertura = suave(edad / DESPLIEGA), h = Math.min(6, dura), queda = dura == 0 ? 1 : 1 - suave((u - dura + h) / h);
        float alfa = suave(edad / 6) * queda;
        if (alfa <= 0.005F) return;
        var modelo = Esqueleto.de(id);
        modelo.quieto();
        float mezcla = suave((edad - DESPLIEGA) / 6), anda = suave(Math.abs(movimiento) * 2);
        modelo.sumar("DESPLIEGUE", edad, 1 - mezcla);
        modelo.sumar("REPOSO", Math.max(0, edad - DESPLIEGA), mezcla * (1 - anda));
        modelo.sumar("MOVIMIENTO", Math.max(0, edad - DESPLIEGA), mezcla * anda);
        if (dura > 0 && u >= 0) {
            float[] antes = modelo.suma.clone();
            modelo.quieto();
            modelo.sumar(tregua ? "TREGUA" : v.modo() == Juramento.CANCELA ? "CANCELACION" : "DEUDA", u);
            modelo.mezclar(antes, apertura * suave(u / 3));
        }
        modelo.posar();
        float escala = (0.16F + 0.84F * apertura) * (0.74F + 0.26F * queda) * (dura > 0 && edad < DESPLIEGA ? 1 - 0.42F * suave(u / dura) : 1);
        // Las tres de Vaelkor nacen claras y se oscurecen pluma por pluma, desde el hombro. En la tregua vuelven a aclararse.
        float fase = dura > 0 && v.modo() != Juramento.CANCELA ? Math.max(0,u/dura) : 0;
        float radio = 49 / 16F * (tregua && u >= 0 ? 1 - suave(u / 16) : suave(edad / 18));
        var oscura = new float[modelo.cuantos];
        boolean clarea = false;
        for (var raiz : IZQUIERDAS) {
            int desde = modelo.hueso(raiz);
            for (int n = 0; n < modelo.cuantos; n++) {
                if (!modelo.cuelga(n, desde)) continue;
                var p = modelo.punto(n);
                oscura[n] = suave((radio + 3 / 16F - Vector3f.distance(p.x, p.y, p.z, RAIZ_X, RAIZ_Y, RAIZ_Z)) / (6 / 16F));
                clarea |= oscura[n] < 0.995F;
                // De -2, clara, a -1, oscura. En las de Aelyra queda 0: esas no cambian.
                oscura[n] -= 2;
            }
        }
        pose.pushPose();
        pose.translate(0, RAIZ_Y, RAIZ_Z);
        pose.scale(escala, escala, escala);
        pose.translate(0, -RAIZ_Y, -RAIZ_Z);
        modelo.dibujar(pose, pinceles.getBuffer(RenderType.entityTranslucent(DibujoAelyra.entidad(id))), luz, OverlayTexture.NO_OVERLAY, hueso -> Trazos.color(0xFFFFFF, alfa * Velo.resto(hueso, fase)));
        int gris = Math.round(90 * alfa);
        modelo.brillar(pose, pinceles.getBuffer(brillo(id)), hueso -> 0xFF000000 | Math.round(gris * Velo.resto(hueso, fase) * (oscura[hueso] < 0 ? oscura[hueso] + 2 : 1)) * 0x010101);
        if (clarea) modelo.dibujar(pose, pinceles.getBuffer(RenderType.entityTranslucent(DibujoAelyra.entidad(id + "_perla"))), luz, OverlayTexture.NO_OVERLAY,
            hueso -> oscura[hueso] < 0 && oscura[hueso] < -1.005F ? Trazos.color(0xFFFFFF, alfa * Velo.resto(hueso, fase) * (-1 - oscura[hueso])) : 0);
        pose.popPose();
    }

    // ------------------------------------------------------------- estelas y motas

    /** Un cubito de los modelos de mota o de tramo, centrado ahí. `porte` en dieciseisavos. */
    private static void mota(String cual, PoseStack pose, MultiBufferSource pinceles, int luz, float x, float y, float z, float porte, float alfa) {
        if (alfa <= 0.01F) return;
        String id = "eternal_eclipse_" + cual;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(porte, porte, porte);
        pose.translate(0, -1.5F, 0);
        pintar(id, quieto(id), pose, pinceles, luz, alfa);
        pose.popPose();
    }

    private static Esqueleto quieto(String id) {
        var modelo = Esqueleto.de(id);
        modelo.quieto();
        modelo.posar();
        return modelo;
    }

    /** Un prisma de un punto a otro, en los ejes de `pose`. Los modelos miden una unidad de largo. */
    private static void tramo(String cual, PoseStack pose, MultiBufferSource pinceles, float ax, float ay, float az, float bx, float by, float bz, float grosor, float alfa) {
        var va = new Vector3f(bx - ax, by - ay, bz - az);
        float largo = va.length();
        if (largo < 1e-3F || largo > 4 || alfa <= 0.01F) return;
        String id = "eternal_eclipse_" + cual;
        pose.pushPose();
        pose.translate((ax + bx) / 2, (ay + by) / 2, (az + bz) / 2);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(1, 0, 0), va.div(largo)));
        pose.scale(largo * 16, grosor, grosor);
        pose.translate(0, -1.5F, 0);
        pintar(id, quieto(id), pose, pinceles, LightTexture.FULL_BRIGHT, alfa);
        pose.popPose();
    }

    /** La hoja de Lunaris deja sombra por donde pasa, mientras espera cobrar. Sigue el brazo de verdad. */
    private static void hoja(AbstractClientPlayer quien, PlayerModel<?> modelo, PoseStack pose, MultiBufferSource pinceles, int luz, float t) {
        var paso = HOJAS.computeIfAbsent(quien.getUUID(), id -> new ArrayDeque<>());
        while (!paso.isEmpty() && (t - paso.peekFirst()[0] > 5 || t < paso.peekFirst()[0])) paso.removeFirst();
        float parcial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        if (quien.getAttackAnim(parcial) > 0 && quien.getMainHandItem().is(Reliquias.LUNARIS.get()) && (paso.isEmpty() || t - paso.peekLast()[0] > 0.2F)) {
            boolean izquierda = quien.getMainArm() == HumanoidArm.LEFT;
            var mano = new PoseStack();
            (izquierda ? modelo.leftArm : modelo.rightArm).translateAndRotate(mano);
            mano.mulPose(Axis.XP.rotationDegrees(-90));
            mano.mulPose(Axis.YP.rotationDegrees(180));
            mano.translate((izquierda ? -1 : 1) / 16F, 0.125F, -0.625F);
            var m = mano.last().pose();
            var medio = m.transformPosition(new Vector3f(0, 0.55F, 0.05F));
            var punta = m.transformPosition(new Vector3f(0, 1.05F, 0.1F));
            paso.addLast(new float[] {t, medio.x, medio.y, medio.z, punta.x, punta.y, punta.z});
        }
        float[] antes = null;
        for (var p : paso) {
            if (antes != null) {
                float vive = 1 - (t - p[0]) / 5;
                tramo("umbra", pose, pinceles, antes[1], antes[2], antes[3], p[1], p[2], p[3], 0.8F * vive, 0.55F * vive);
                tramo("umbra", pose, pinceles, antes[4], antes[5], antes[6], p[4], p[5], p[6], 1.35F * vive, 0.8F * vive);
            }
            antes = p;
        }
    }

    /** Las flechas que salieron del Plenilunio con las alas abiertas. Las de antes no llevan nada, porque no cobran. */
    private static void seguirFlechas(Minecraft juego, long ahora) {
        FLECHAS.values().removeIf(c -> ++c.apaga > 5);
        if (ALAS.isEmpty()) return;
        for (var cosa : juego.level.entitiesForRendering()) {
            if (!(cosa instanceof AbstractArrow flecha) || !(flecha.getOwner() instanceof AbstractClientPlayer quien)) continue;
            var v = ALAS.get(quien.getUUID());
            if (v == null || v.modo() != Juramento.ABRE) continue;
            var camino = FLECHAS.get(flecha.getId());
            if (camino == null) {
                if (flecha.tickCount > 2 || ahora - v.inicio() < flecha.tickCount || !quien.getMainHandItem().is(Reliquias.ARCO.get())) continue;
                FLECHAS.put(flecha.getId(), camino = new Camino());
                camino.puntos.add(new Vec3(flecha.xOld, flecha.yOld, flecha.zOld));
            }
            // Clavada, o llevada a otra parte de golpe: ya no sigue.
            var ultimo = camino.puntos.getLast();
            if (ultimo.distanceToSqr(flecha.position()) < 0.01 || ultimo.distanceTo(flecha.position()) > 8) continue;
            camino.puntos.add(flecha.position());
            if (camino.puntos.size() > 8) camino.puntos.removeFirst();
            camino.apaga = 0;
        }
    }

    /** Dos hilos, uno claro y uno oscuro, que se trenzan detrás de la flecha: hasta 32 tramos cada uno. */
    private static void trenza(Camino camino, float parcial, PoseStack pose, MultiBufferSource pinceles) {
        float vive = 1 - Math.max(0, camino.apaga - 1 + parcial) / 5;
        int maximo = reducido() ? 10 : 32, van = 0;
        double d = 0;
        for (int n = camino.puntos.size() - 1; n > 0 && van < maximo; n--) {
            Vec3 a = camino.puntos.get(n), b = camino.puntos.get(n - 1), va = b.subtract(a);
            double largo = va.length();
            if (largo < 0.01) continue;
            var tangente = va.scale(1 / largo);
            var u = tangente.cross(Math.abs(tangente.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
            var w = tangente.cross(u);
            int partes = Math.max(1, (int) Math.ceil(largo / 0.25));
            for (int k = 0; k < partes && van < maximo; k++, van++) {
                double s0 = largo * k / partes, s1 = largo * (k + 1) / partes;
                for (int hilo = 0; hilo < 2; hilo++) {
                    var p = hebra(a, tangente, u, w, s0, d + s0, hilo);
                    var q = hebra(a, tangente, u, w, s1, d + s1, hilo);
                    float cola = 1 - van / (float) maximo;
                    tramo(hilo == 0 ? "aurora" : "umbra", pose, pinceles, (float) p.x, (float) p.y, (float) p.z, (float) q.x, (float) q.y, (float) q.z, 0.7F * cola + 0.2F, vive * cola);
                }
            }
            d += largo;
        }
    }

    private static Vec3 hebra(Vec3 a, Vec3 tangente, Vec3 u, Vec3 w, double s, double d, int hilo) {
        double giro = Math.PI * 2 * d * 16 / 18 + hilo * Math.PI, r = 1.25 / 16;
        return a.add(tangente.scale(s)).add(u.scale(Math.cos(giro) * r)).add(w.scale(Math.sin(giro) * r));
    }

    @SubscribeEvent
    static void enElMundo(RenderLevelStageEvent evento) {
        if (evento.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || GOLPES.isEmpty() && FLECHAS.isEmpty()) return;
        var juego = Minecraft.getInstance();
        if (juego.level == null) return;
        var ojo = evento.getCamera().getPosition();
        var pose = evento.getPoseStack();
        var pinceles = juego.renderBuffers().bufferSource();
        float parcial = evento.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (!FLECHAS.isEmpty()) {
            pose.pushPose();
            pose.translate(-ojo.x, -ojo.y, -ojo.z);
            for (var camino : FLECHAS.values()) trenza(camino, parcial, pose, pinceles);
            pose.popPose();
        }
        for (var v : GOLPES) {
            float u = juego.level.getGameTime() - v.fin() + parcial;
            if (u < 0 || u >= DEUDA || v.donde().distanceToSqr(ojo) > 96 * 96) continue;
            var d = v.donde().subtract(ojo);
            // Un poco hacia quien mira, para que no se hunda en el blanco. El golpe es uno solo y se queda donde entró.
            var cerca = d.scale(1 - Math.min(0.25, 0.12 / Math.max(0.5, d.length())));
            boolean arco = v.modo() == Juramento.DEUDA_ARCO;
            pose.pushPose();
            pose.translate(cerca.x, cerca.y, cerca.z);
            pose.mulPose(evento.getCamera().rotation());
            pose.scale(-0.62F * 1.6F, -0.62F * 1.6F, 0.62F * 1.6F);
            pose.pushPose();
            pose.translate(0, -1.5F, 0);
            pieza(arco ? "deuda_arco" : "deuda_lunaris", "DEUDA", u, pose, pinceles, LightTexture.FULL_BRIGHT, 1 - suave((u - 8) / 4));
            pose.popPose();
            int cuantas = reducido() ? 3 : 8;
            float sale = suave((u - 5) / 7);
            for (int n = 0; n < cuantas && u >= 5; n++) {
                double giro = n * 2.4 + sale * 0.7;
                float lejos = (1 + 4 * sale * (0.6F + 0.4F * (n % 3) / 2)) / 16 * 2;
                mota(arco && n % 2 == 0 ? "mota_aurora" : "mota_umbra", pose, pinceles, LightTexture.FULL_BRIGHT, (float) Math.cos(giro) * lejos, (float) Math.sin(giro) * lejos, 0, 0.7F * (1 - 0.5F * sale), 1 - sale);
            }
            pose.popPose();
        }
        pinceles.endBatch();
    }

    // ------------------------------------------------------------- el estanque

    /** El noveno reflejo, sobre el agua: se cierra, se sostiene y se va en 40 ticks. Solo lo ve quien lo descubrió. */
    static void agua(PoseStack pose, MultiBufferSource pinceles, long lanza, long ahora) {
        int n = (int) (ahora - reflejo);
        if (lanza < 0 || reflejo < lanza || n < 0 || n >= 40) return;
        float u = n % 8 / 8F, v = n / 8 / 5F;
        pose.pushPose();
        pose.translate(43 / 16F, 0.34F / 16, 20 + 6.45F / 16);
        double r = 11 / 16.0;
        for (int pasada = 0; pasada < 2; pasada++) {
            var pincel = pinceles.getBuffer(pasada == 0 ? RenderType.entityTranslucent(DibujoAelyra.entidad("eternal_eclipse_reflejo")) : brillo("eternal_eclipse_reflejo"));
            int color = pasada == 0 ? -1 : 0xFF404040;
            double alto = pasada * 0.002;
            Trazos.punto(pincel, pose, -r, alto, -r, u, v, color);
            Trazos.punto(pincel, pose, -r, alto, r, u, v + 0.2F, color);
            Trazos.punto(pincel, pose, r, alto, r, u + 0.125F, v + 0.2F, color);
            Trazos.punto(pincel, pose, r, alto, -r, u + 0.125F, v, color);
        }
        pose.popPose();
    }
}
