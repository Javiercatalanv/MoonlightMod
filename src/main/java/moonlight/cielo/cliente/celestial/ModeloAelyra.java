package moonlight.cielo.cliente.celestial;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.*;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.logica.celestial.Accion;
import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Un esqueleto nativo con caras UV independientes. No redondear las medidas de las plumas. */
final class ModeloAelyra extends HierarchicalModel<Aelyra> {
    private record Grupo(ModelPart parte, int padre, float[][] caras, boolean halo) {}
    private final List<Grupo> grupos = new ArrayList<>();
    private final Map<String, ModelPart> huesos = new HashMap<>();
    private final EnumMap<Accion, AnimationDefinition> clips = new EnumMap<>(Accion.class);
    private final Vector3f auxiliar = new Vector3f();
    private float parcial;
    private float luna, brillo;

    ModeloAelyra(ResourceManager recursos) {
        try (var lector = recursos.openAsReader(MoonLightCielo.id("celestial/aelyra.json"))) {
            var datos = JsonParser.parseReader(lector).getAsJsonObject();
            var hijos = new ArrayList<Map<String, ModelPart>>();
            for (var entrada : datos.getAsJsonArray("bones")) {
                var g = entrada.getAsJsonObject();
                var nombre = g.get("name").getAsString();
                int padre = g.get("parent").getAsInt();
                var p = valores(g.getAsJsonArray("pivot"));
                var r = valores(g.getAsJsonArray("rot"));
                var ramas = new LinkedHashMap<String, ModelPart>();
                var parte = new ModelPart(List.of(), ramas);
                hijos.add(ramas);
                if (padre >= 0) hijos.get(padre).put(nombre, parte);
                parte.setInitialPose(PartPose.offsetAndRotation(p[0], p[1], p[2],
                    r[0] * Mth.DEG_TO_RAD, r[1] * Mth.DEG_TO_RAD, r[2] * Mth.DEG_TO_RAD));
                parte.resetPose();
                parte.visible = g.get("visible").getAsBoolean();
                huesos.put(nombre, parte);
                var caras = g.getAsJsonArray("faces");
                var malla = new float[caras.size()][];
                for (int i = 0; i < malla.length; i++) malla[i] = valores(caras.get(i).getAsJsonArray());
                grupos.add(new Grupo(parte, padre, malla, nombre.equals("halo")));
            }
            for (var entrada : datos.getAsJsonObject("animations").entrySet()) {
                var accion = Accion.valueOf(entrada.getKey());
                var clip = entrada.getValue().getAsJsonObject();
                int ticks = clip.get("ticks").getAsInt();
                if (accion != Accion.REPOSO && ticks != accion.dura())
                    throw new IllegalStateException("Regenerar el clip de " + accion);
                var def = AnimationDefinition.Builder.withLength(ticks / 20F);
                if (accion == Accion.REPOSO) def.looping();
                for (var canal : clip.getAsJsonArray("channels")) {
                    var c = canal.getAsJsonObject();
                    var nombre = c.get("bone").getAsString();
                    if (!huesos.containsKey(nombre)) throw new IllegalStateException(nombre);
                    boolean pos = c.get("pos").getAsBoolean();
                    var lista = c.getAsJsonArray("keys");
                    var claves = new Keyframe[lista.size()];
                    for (int i = 0; i < claves.length; i++) {
                        var f = valores(lista.get(i).getAsJsonArray());
                        var v = pos ? KeyframeAnimations.posVec(f[1], f[2], f[3])
                                    : KeyframeAnimations.degreeVec(f[1], f[2], f[3]);
                        claves[i] = new Keyframe(f[0] / 20F, v, AnimationChannel.Interpolations.LINEAR);
                    }
                    def.addAnimation(nombre, new AnimationChannel(pos ? AnimationChannel.Targets.POSITION
                        : AnimationChannel.Targets.ROTATION, claves));
                }
                clips.put(accion, def.build());
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static float[] valores(JsonArray datos) {
        float[] v = new float[datos.size()];
        for (int i = 0; i < v.length; i++) v[i] = datos.get(i).getAsFloat();
        return v;
    }

    @Override public ModelPart root() { return grupos.getFirst().parte(); }
    @Override public Optional<ModelPart> getAnyDescendantWithName(String nombre) {
        return Optional.ofNullable(huesos.get(nombre));
    }

    void parcial(float valor) { parcial = valor; }

    @Override
    public void setupAnim(Aelyra quien, float paso, float fuerza, float edad, float giro, float altura) {
        for (var grupo : grupos) grupo.parte().resetPose();
        var accion = quien.estado().accion();
        float t = quien.tiempo(parcial);
        if (accion == Accion.CAIDA) t = Math.min(t, accion.dura());
        if (accion != Accion.REPOSO && t > accion.dura()) {
            t -= accion.dura();
            accion = Accion.REPOSO;
        }
        var clip = clips.getOrDefault(accion, clips.get(Accion.REPOSO));
        KeyframeAnimations.animate(this, clip, Math.round(t * 50.0), 1F, auxiliar);
        float u = t / Math.max(1, accion.dura());
        float pulso = accion == Accion.CAMBIO_FASE ? Math.max(0, 1 - Math.abs(u - 0.59F) * 5) : 0;
        if (accion == Accion.APARICION) pulso = Math.max(0, 1 - Math.abs(t - 26F) / 12F);
        brillo = 0.56F + 0.44F * pulso;
        luna = accion == Accion.CAIDA ? 0.74F * (1 - u * u * (3 - 2 * u)) : 0.74F + 0.26F * pulso;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer pincel, int luz, int golpe, int color) {
        dibujar(pose, pincel, luz, golpe, color, false);
    }

    void emitir(PoseStack pose, VertexConsumer pincel) {
        dibujar(pose, pincel, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1, true);
    }

    // El exportador entrega el árbol en preorden. El índice del padre evita búsquedas por cara.
    private void dibujar(PoseStack pose, VertexConsumer pincel, int luz, int golpe, int color, boolean emite) {
        int actual = -1;
        for (int i = 0; i < grupos.size(); i++) {
            var g = grupos.get(i);
            while (actual != g.padre()) {
                pose.popPose();
                actual = grupos.get(actual).padre();
            }
            pose.pushPose();
            actual = i;
            g.parte().translateAndRotate(pose);
            if (!g.parte().visible) continue;
            int tono = color;
            if (emite) {
                int gris = Math.round(255 * (g.halo() ? luna : brillo));
                if (gris == 0) continue;
                tono = 0xFF000000 | gris * 0x010101;
            }
            var matriz = pose.last();
            for (var f : g.caras()) {
                if (emite && f[20] == 0) continue;
                for (int j = 0; j < 4; j++) {
                    int k = f[19] == 0 ? j : 3 - j;
                    float u = k == 0 || k == 3 ? f[15] : f[17], v = k < 2 ? f[16] : f[18];
                    int n = k * 3;
                    pincel.addVertex(matriz, f[n], f[n+1], f[n+2]).setColor(tono).setUv(u, v)
                        .setOverlay(golpe).setLight(luz).setNormal(matriz, f[12], f[13], f[14]);
                }
            }
        }
        while (actual >= 0) {
            pose.popPose();
            actual = grupos.get(actual).padre();
        }
    }
}
