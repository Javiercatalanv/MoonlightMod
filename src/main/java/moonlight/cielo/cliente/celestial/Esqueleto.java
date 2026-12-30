package moonlight.cielo.cliente.celestial;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import moonlight.cielo.MoonLightCielo;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Un modelo de Blockbench tal como lo escribe `arte/aelyra/fases/exportar.cjs`: huesos en orden de árbol, caras con UV propio y clips
 * de pistas lineales a 20 Hz. No redondea medidas. La pose se calcula una vez por cuadro y sirve para el cuerpo, su brillo y las estelas.
 */
final class Esqueleto {
    /** Una pista: a cuál de los nueve valores del hueso suma (0 lugar, 3 giro, 6 escala). */
    private record Pista(int hueso, int desde, float[] ticks, float[] valores) {}

    record Clip(int ticks, boolean sigue, Pista[] pistas) {}

    private static final int DATOS = 21;

    /** Un modelo leído sirve para todos los que lo dibujan: cada uno pone su pose justo antes. Al recargar los recursos se leen de nuevo. */
    private static final Map<String, Esqueleto> LEIDOS = new HashMap<>();

    static Esqueleto de(String cual) {
        return LEIDOS.computeIfAbsent(cual, n -> new Esqueleto(net.minecraft.client.Minecraft.getInstance().getResourceManager(), n));
    }

    static void olvidar() {
        LEIDOS.clear();
    }

    /** Deja puesta la pose de ese clip en ese tick. */
    Esqueleto pose(String clip, float t) {
        quieto();
        sumar(clip, t);
        posar();
        return this;
    }

    /** La de un clip que viene de otro: `k` va de 0, todo el primero, a 1. */
    Esqueleto pose(String antes, float u, String clip, float t, float k) {
        if (k >= 1) return pose(clip, t);
        quieto();
        sumar(antes, u);
        var desde = suma.clone();
        quieto();
        sumar(clip, t);
        mezclar(desde, k * k * (3 - 2 * k));
        posar();
        return this;
    }

    final int cuantos;
    private final int[] padre;
    private final float[][] base, caras, piel;
    /** Dónde empieza cada cara con luz propia. Son pocas, y su pasada no tiene por qué recorrer las demás. */
    private final int[][] brillan;
    private final boolean[] visible;
    private final Map<String, Integer> nombres = new HashMap<>();
    private final Map<String, Clip> clips = new HashMap<>();
    /** Lo que los clips suman a cada hueso: tres de lugar, tres de giro y tres de escala. */
    final float[] suma;
    private final Matrix4f[] lugar;
    private final Matrix3f[] normal;
    private final boolean[] seVe;

    Esqueleto(ResourceManager recursos, String cual) {
        JsonObject datos;
        try (var lector = recursos.openAsReader(MoonLightCielo.id("celestial/" + cual + ".json"))) {
            datos = JsonParser.parseReader(lector).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        var huesos = datos.getAsJsonArray("bones");
        cuantos = huesos.size();
        padre = new int[cuantos];
        base = new float[cuantos][];
        caras = new float[cuantos][];
        brillan = new int[cuantos][];
        piel = new float[cuantos][];
        visible = new boolean[cuantos];
        suma = new float[cuantos * 9];
        lugar = new Matrix4f[cuantos];
        normal = new Matrix3f[cuantos];
        seVe = new boolean[cuantos];
        for (int n = 0; n < cuantos; n++) {
            var h = huesos.get(n).getAsJsonObject();
            nombres.put(h.get("name").getAsString(), n);
            padre[n] = h.get("parent").getAsInt();
            float[] p = valores(h.getAsJsonArray("pivot")), r = valores(h.getAsJsonArray("rot"));
            base[n] = new float[] {p[0], p[1], p[2], r[0], r[1], r[2]};
            // Un hueso escondido esconde también lo que cuelga de él.
            visible[n] = h.get("visible").getAsBoolean() && (padre[n] < 0 || visible[padre[n]]);
            caras[n] = juntas(h.getAsJsonArray("faces"));
            brillan[n] = queBrillan(caras[n]);
            piel[n] = h.has("skin") ? juntas(h.getAsJsonArray("skin")) : new float[0];
            lugar[n] = new Matrix4f();
            normal[n] = new Matrix3f();
        }
        for (var entrada : datos.getAsJsonObject("animations").entrySet()) {
            var clip = entrada.getValue().getAsJsonObject();
            var canales = clip.getAsJsonArray("channels");
            var pistas = new Pista[canales.size()];
            for (int n = 0; n < pistas.length; n++) {
                var c = canales.get(n).getAsJsonObject();
                var claves = c.getAsJsonArray("keys");
                char que = c.get("ch").getAsString().charAt(0);
                var ticks = new float[claves.size()];
                var v = new float[claves.size() * 3];
                for (int k = 0; k < ticks.length; k++) {
                    var f = valores(claves.get(k).getAsJsonArray());
                    ticks[k] = f[0];
                    v[k * 3] = que == 's' ? f[1] - 1 : f[1];
                    // Blockbench mide la altura hacia arriba y Minecraft hacia abajo.
                    v[k * 3 + 1] = que == 'p' ? -f[2] : que == 's' ? f[2] - 1 : f[2];
                    v[k * 3 + 2] = que == 's' ? f[3] - 1 : f[3];
                }
                pistas[n] = new Pista(hueso(c.get("bone").getAsString()), que == 'p' ? 0 : que == 'r' ? 3 : 6, ticks, v);
            }
            clips.put(entrada.getKey(), new Clip(clip.get("ticks").getAsInt(), clip.get("loop").getAsBoolean(), pistas));
        }
    }

    private static int[] queBrillan(float[] caras) {
        return java.util.stream.IntStream.range(0, caras.length / DATOS).map(c -> c * DATOS).filter(i -> caras[i + 20] != 0).toArray();
    }

    private static float[] valores(JsonArray datos) {
        var v = new float[datos.size()];
        for (int i = 0; i < v.length; i++) v[i] = datos.get(i).getAsFloat();
        return v;
    }

    private static float[] juntas(JsonArray filas) {
        var v = new float[filas.size() * DATOS];
        for (int n = 0; n < filas.size(); n++) System.arraycopy(valores(filas.get(n).getAsJsonArray()), 0, v, n * DATOS, DATOS);
        return v;
    }

    int hueso(String nombre) {
        var n = nombres.get(nombre);
        if (n == null) throw new IllegalArgumentException("No existe el hueso " + nombre);
        return n;
    }

    boolean tiene(String clip) {
        return clips.containsKey(clip);
    }

    Clip clip(String nombre) {
        return clips.get(nombre);
    }

    void quieto() {
        java.util.Arrays.fill(suma, 0);
    }

    /** Suma ese clip a la pose, en ese tick. Los que siguen dan la vuelta; los demás se quedan en su último cuadro. */
    void sumar(String nombre, float t) {
        sumar(nombre, t, 1);
    }

    /** Lo mismo, pero solo una parte de lo que ese clip mueve. */
    void sumar(String nombre, float t, float peso) {
        if (peso <= 0) return;
        var clip = clips.get(nombre);
        if (clip == null) return;
        t = clip.sigue ? Mth.positiveModulo(t, clip.ticks) : Mth.clamp(t, 0, clip.ticks);
        for (var pista : clip.pistas) {
            int a = 0, b = pista.ticks.length - 1;
            while (a < b) {
                int medio = (a + b + 1) >>> 1;
                if (pista.ticks[medio] <= t) a = medio;
                else b = medio - 1;
            }
            int sigue = Math.min(a + 1, pista.ticks.length - 1), i = pista.hueso * 9 + pista.desde;
            float k = sigue == a ? 0 : Mth.clamp((t - pista.ticks[a]) / (pista.ticks[sigue] - pista.ticks[a]), 0, 1);
            for (int e = 0; e < 3; e++) suma[i + e] += peso * Mth.lerp(k, pista.valores[a * 3 + e], pista.valores[sigue * 3 + e]);
        }
    }

    /** Estira ese hueso hacia arriba, desde su punto de giro. */
    void estira(String cual, float cuanto) {
        var hueso = nombres.get(cual);
        if (hueso != null) suma[hueso * 9 + 7] += cuanto;
    }

    /** Corre ese hueso, en dieciseisavos y con la altura hacia abajo. */
    void corre(String cual, float y, float z) {
        var hueso = nombres.get(cual);
        if (hueso == null) return;
        suma[hueso * 9 + 1] += y;
        suma[hueso * 9 + 2] += z;
    }

    /** Esos huesos vuelven a su lugar, aunque un clip los haya movido. */
    void suelta(java.util.function.Predicate<String> cuales) {
        nombres.forEach((nombre, hueso) -> {
            if (cuales.test(nombre)) java.util.Arrays.fill(suma, hueso * 9, hueso * 9 + 9, 0);
        });
    }

    /** Parte desde otra pose y llega a la de ahora. Los giros van por el lado corto: una vuelta entera no se deshace. */
    void mezclar(float[] otra, float cuanto) {
        for (int i = 0; i < suma.length; i++) {
            float falta = suma[i] - otra[i];
            if (i % 9 / 3 == 1) falta = Mth.wrapDegrees(falta);
            suma[i] -= falta * (1 - cuanto);
        }
    }

    /** Deja listo dónde queda cada hueso, en bloques y en los ejes del modelo. */
    void posar() {
        var giro = new Quaternionf();
        for (int n = 0; n < cuantos; n++) {
            var b = base[n];
            int i = n * 9;
            var m = lugar[n];
            if (padre[n] < 0) m.identity();
            else m.set(lugar[padre[n]]);
            giro.rotationZYX((b[5] + suma[i + 5]) * Mth.DEG_TO_RAD, (b[4] + suma[i + 4]) * Mth.DEG_TO_RAD, (b[3] + suma[i + 3]) * Mth.DEG_TO_RAD);
            float ex = 1 + suma[i + 6], ey = 1 + suma[i + 7], ez = 1 + suma[i + 8];
            m.translate((b[0] + suma[i]) / 16, (b[1] + suma[i + 1]) / 16, (b[2] + suma[i + 2]) / 16).rotate(giro).scale(ex, ey, ez);
            // Con escala casi nula no hay nada que dibujar, y su normal no existe.
            seVe[n] = visible[n] && Math.abs(ex * ey * ez) > 1e-6 && (padre[n] < 0 || seVe[padre[n]] || !visible[padre[n]]);
            if (seVe[n]) m.normal(normal[n]);
        }
    }

    /** Si ese hueso es `raiz` o cuelga de él. */
    boolean cuelga(int hueso, int raiz) {
        while (hueso >= 0 && hueso != raiz) hueso = padre[hueso];
        return hueso == raiz;
    }

    /** El origen de ese hueso, en los ejes del modelo. */
    Vector3f punto(int hueso) {
        return lugar[hueso].getTranslation(new Vector3f());
    }

    boolean tieneHueso(String cual) {
        return nombres.containsKey(cual);
    }

    Matrix4f matriz(int hueso) {
        return lugar[hueso];
    }

    /** De 0 a 1, cuánto se deshizo: los cubos desaparecen de a uno, siempre en el mismo orden. */
    float deshecho;

    /** Cuándo le toca irse a ese cubo, de 0 a 1. */
    static float turno(int hueso, int cubo) {
        return (hueso * 0.7548777F + cubo * 0.5698403F) % 1;
    }

    interface PorCubo {
        void ver(int hueso, int cubo, Vector3f centro);
    }

    /** Recorre los cubos que se ven, con su centro en los ejes del modelo. */
    void cubos(PorCubo hacer) {
        var centro = new Vector3f();
        for (int n = 0; n < cuantos; n++) {
            if (!seVe[n]) continue;
            for (int c = 0; c * DATOS * 6 < caras[n].length; c++) {
                centro.zero();
                // Dos caras opuestas alcanzan para dar con el medio.
                for (int k = 0; k < 8; k++) {
                    int p = c * DATOS * 6 + k / 4 * DATOS + k % 4 * 3;
                    centro.add(caras[n][p] / 8, caras[n][p + 1] / 8, caras[n][p + 2] / 8);
                }
                hacer.ver(n, c, lugar[n].transformPosition(centro));
            }
        }
    }

    interface Tono {
        int de(int hueso);
    }

    void dibujar(PoseStack pose, VertexConsumer pincel, int luz, int golpe, int color) {
        pintar(caras, pose, pincel, luz, golpe, hueso -> color, false);
    }

    void dibujar(PoseStack pose, VertexConsumer pincel, int luz, int golpe, Tono tono) {
        pintar(caras, pose, pincel, luz, golpe, tono, false);
    }

    /** El cuerpo que recibe la skin de alguien, en los modelos que lo traen. */
    void dibujarPiel(PoseStack pose, VertexConsumer pincel, int luz, int golpe, int color) {
        pintar(piel, pose, pincel, luz, golpe, hueso -> color, false);
    }

    /** Solo las caras que brillan, con luz propia. */
    void brillar(PoseStack pose, VertexConsumer pincel, Tono tono) {
        pintar(caras, pose, pincel, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, tono, true);
    }

    private void pintar(float[][] mallas, PoseStack pose, VertexConsumer pincel, int luz, int golpe, Tono tono, boolean brillo) {
        var m = new Matrix4f();
        var o = new Matrix3f();
        var v = new Vector3f();
        var u = new Vector3f();
        var fin = pose.last();
        for (int n = 0; n < cuantos; n++) {
            var f = mallas[n];
            if (!seVe[n] || f.length == 0 || brillo && brillan[n].length == 0) continue;
            int color = tono.de(n);
            if (color >>> 24 == 0) continue;
            fin.pose().mul(lugar[n], m);
            fin.normal().mul(normal[n], o);
            int[] suyas = brillo ? brillan[n] : null;
            for (int c = 0, total = brillo ? suyas.length : f.length / DATOS; c < total; c++) {
                int i = brillo ? suyas[c] : c * DATOS;
                if (deshecho > 0 && turno(n, i / (DATOS * 6)) < deshecho) continue;
                o.transform(u.set(f[i + 12], f[i + 13], f[i + 14])).normalize();
                for (int j = 0; j < 4; j++) {
                    int k = f[i + 19] == 0 ? j : 3 - j, p = i + k * 3;
                    m.transformPosition(v.set(f[p], f[p + 1], f[p + 2]));
                    pincel.addVertex(v.x, v.y, v.z, color, k == 0 || k == 3 ? f[i + 15] : f[i + 17], k < 2 ? f[i + 16] : f[i + 18], golpe, luz, u.x, u.y, u.z);
                }
            }
        }
    }
}
