package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Gravedad;
import moonlight.cielo.logica.celestial.Zona;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * El aviso de cada `Zona` sobre el piso, y lo que muestra la gravedad mientras atrae. Las medidas y los tiempos salen de
 * `logica.celestial`: aquí no se escribe ninguno. Cada ataque se distingue por su forma y su movimiento, no por el color,
 * porque algunos paquetes de shaders lo cambian. El tajo va aparte, en `AvisosCelestiales`.
 */
final class ZonasPiso {
    private static final RenderType PINCEL = RenderType.entityTranslucentEmissive(ResourceLocation.withDefaultNamespace("textures/misc/white.png"));
    private static final float[] SOMBRA = {0.02F, 0.05F, 0.22F}, LLUVIA = {0.30F, 0.80F, 1}, CLARO = {0.90F, 0.98F, 1}, PESO = {0.36F, 0.42F, 1};
    /** El relieve bajo cada zona. Se mide una sola vez, cuando aparece. */
    private static final Map<Integer, float[][]> PISOS = new HashMap<>();
    private static int deQuien = -1;

    private ZonasPiso() {}

    static void olvidar() {
        PISOS.clear();
        deQuien = -1;
    }

    static void dibujar(Aelyra quien, float parcial, PoseStack pose, MultiBufferSource pinceles) {
        var zonas = quien.zonas();
        if (deQuien != quien.getId()) {
            olvidar();
            deQuien = quien.getId();
        }
        PISOS.keySet().removeIf(numero -> zonas.stream().noneMatch(zona -> zona.numero() == numero));
        if (zonas.isEmpty() || !quien.isAlive()) return;
        var aqui = quien.getPosition(parcial);
        double ahora = quien.level().getGameTime() + parcial;
        var pincel = pinceles.getBuffer(PINCEL);
        for (var zona : zonas) {
            float va = (float) (ahora - zona.nace());
            if (va < 0) continue;
            float llena = Mth.clamp(va / zona.aviso(), 0, 1);
            float apaga = 1 - Mth.clamp((va - zona.aviso() - zona.pega()) / Zona.APAGA, 0, 1);
            if (apaga <= 0) continue;
            boolean pega = va >= zona.aviso();
            pose.pushPose();
            pose.translate(zona.x() - aqui.x, zona.y() - aqui.y, zona.z() - aqui.z);
            var piso = PISOS.computeIfAbsent(zona.numero(), n -> medir(quien, zona));
            if (zona.forma() == Zona.Forma.PASILLO) pasillo(pose, pincel, zona, piso, llena, apaga, pega);
            else circulo(pose, pincel, zona, piso, llena, apaga, pega);
            if (zona.accion() == Accion.GRAVEDAD) atrae(pose, pincel, zona, piso, va, apaga);
            if (zona.accion() == Accion.LLUVIA_LUNAR) cae(pose, pincel, zona, va, apaga);
            pose.popPose();
        }
    }

    // ------------------------------------------------------------- el círculo

    private static final int GAJOS = 40, ANILLOS = 5;

    /** La forma completa está desde el primer tick. Por dentro se llena, de adentro hacia afuera, y al llegar al borde pega. */
    private static void circulo(PoseStack pose, VertexConsumer pincel, Zona zona, float[][] piso, float llena, float apaga, boolean pega) {
        float r = zona.ancho();
        double mide = medido(zona);
        var color = zona.accion() == Accion.GRAVEDAD ? PESO : LLUVIA;
        for (int n = 0; n < ANILLOS; n++) {
            double d0 = r * n / ANILLOS, d1 = r * (n + 1.0) / ANILLOS;
            anillo(pose, pincel, piso, mide, d0, d1, 0.06F, color, 0.28F * apaga, 1);
        }
        if (pega) anillo(pose, pincel, piso, mide, 0, r, 0.065F, CLARO, 0.85F * apaga, 1);
        else for (int n = 0; n < ANILLOS; n++) {
            double d0 = r * n / ANILLOS, d1 = Math.min(r * (n + 1.0) / ANILLOS, r * llena);
            if (d1 > d0) anillo(pose, pincel, piso, mide, d0, d1, 0.065F, color, 0.42F * apaga, 1);
        }
        double grosor = Math.min(0.32, r * 0.13);
        anillo(pose, pincel, piso, mide, r - grosor, r, 0.07F, SOMBRA, 0.95F * apaga, 1);
        anillo(pose, pincel, piso, mide, r - grosor * 0.68, r - grosor * 0.22, 0.08F, CLARO, 0.95F * apaga, 1);
    }

    /** `cada`: 1 lo pinta entero; 2, un gajo sí y otro no. */
    private static void anillo(PoseStack pose, VertexConsumer pincel, float[][] piso, double mide, double desde, double hasta, float sobre, float[] color, float fuerza, int cada) {
        for (int g = 0; g < GAJOS; g += cada) {
            for (int k = 0; k < 4; k++) {
                int gajo = k < 2 ? g : g + 1;
                double d = k == 1 || k == 2 ? hasta : desde, a = gajo * 2 * Math.PI / GAJOS;
                vertice(pose, pincel, Math.sin(a) * d, alto(piso, d / mide * (piso.length - 1), gajo) + sobre, Math.cos(a) * d, color, fuerza);
            }
        }
    }

    // ------------------------------------------------------------- el pasillo

    private static void pasillo(PoseStack pose, VertexConsumer pincel, Zona zona, float[][] piso, float llena, float apaga, boolean pega) {
        float m = zona.ancho(), l = zona.largo();
        franja(pose, pincel, zona, piso, 0, l, -m, m, 0.06F, LLUVIA, 0.28F * apaga);
        franja(pose, pincel, zona, piso, 0, pega ? l : l * llena, -m, m, 0.065F, pega ? CLARO : LLUVIA, (pega ? 0.85F : 0.42F) * apaga);
        double g = Math.min(0.3, m * 0.3);
        for (int lado = -1; lado <= 1; lado += 2) {
            franja(pose, pincel, zona, piso, 0, l, lado * (m - g), lado * m, 0.07F, SOMBRA, 0.95F * apaga);
            franja(pose, pincel, zona, piso, 0, l, lado * (m - g * 0.7), lado * (m - g * 0.2), 0.08F, CLARO, 0.95F * apaga);
        }
        for (double fin : new double[] {0, l - g}) {
            franja(pose, pincel, zona, piso, fin, fin + g, -m, m, 0.07F, SOMBRA, 0.95F * apaga);
            franja(pose, pincel, zona, piso, fin + g * 0.25, fin + g * 0.75, -m, m, 0.08F, CLARO, 0.95F * apaga);
        }
    }

    private static void franja(PoseStack pose, VertexConsumer pincel, Zona zona, float[][] piso, double de, double a, double izq, double der, float sobre, float[] color, float fuerza) {
        double giro = Math.toRadians(zona.rumbo()), ux = -Math.sin(giro), uz = Math.cos(giro);
        int partes = piso.length - 1;
        for (int n = 0; n < partes; n++) {
            double d0 = Math.max(de, zona.largo() * n / partes), d1 = Math.min(a, zona.largo() * (n + 1.0) / partes);
            if (d1 <= d0) continue;
            for (int k = 0; k < 4; k++) {
                double d = k == 1 || k == 2 ? d1 : d0, b = k < 2 ? izq : der;
                vertice(pose, pincel, ux * d + uz * b, alto(piso, d / zona.largo() * partes, b < 0 ? 0 : 1) + sobre, uz * d - ux * b, color, fuerza);
            }
        }
    }

    // ------------------------------------------------------------- lo propio de cada ataque

    /** Una lanza de luz que baja en los últimos ticks del aviso y llega justo cuando pega. */
    private static void cae(PoseStack pose, VertexConsumer pincel, Zona zona, float va, float apaga) {
        float falta = zona.aviso() - va;
        if (falta > 8) return;
        float pie = Math.max(0, falta) * 1.6F, ancho = 0.16F;
        for (int k = 0; k < 2; k++) {
            float x = k == 0 ? ancho : 0, z = k == 0 ? 0 : ancho;
            vertice(pose, pincel, -x, pie, -z, CLARO, 0.9F * apaga);
            vertice(pose, pincel, x, pie, z, CLARO, 0.9F * apaga);
            vertice(pose, pincel, x, pie + 7, z, LLUVIA, 0);
            vertice(pose, pincel, -x, pie + 7, -z, LLUVIA, 0);
        }
    }

    /** Hasta dónde atrae, con un borde cortado, y anillos que se cierran hacia ella: se mueven igual que el tirón. */
    private static void atrae(PoseStack pose, VertexConsumer pincel, Zona zona, float[][] piso, float va, float apaga) {
        double r = Gravedad.DESDE;
        anillo(pose, pincel, piso, r, r - 0.14, r, 0.07F, CLARO, 0.6F * apaga * Math.min(1, va / 6), 2);
        if (va > Gravedad.ESTALLA) return;
        boolean tira = Gravedad.tira(va);
        double paso = 3, corre = va * (tira ? 0.35 : 0.10) % paso;
        for (double d = r - corre; d > zona.ancho() + 0.4; d -= paso) {
            float cerca = (float) Mth.clamp((r - d) / 2, 0, 1);
            anillo(pose, pincel, piso, r, d - (tira ? 0.4 : 0.2), d, 0.06F, PESO, (tira ? 0.75F : 0.35F) * cerca * apaga, 1);
        }
    }

    // ------------------------------------------------------------- el piso

    /** Hasta dónde se mide un círculo: la gravedad también dibuja por fuera de su borde. */
    private static double medido(Zona zona) {
        return zona.accion() == Accion.GRAVEDAD ? Gravedad.DESDE : zona.ancho();
    }

    /** La altura del piso en cada punto de la zona, contada desde ella. */
    private static float[][] medir(Aelyra quien, Zona zona) {
        boolean pasillo = zona.forma() == Zona.Forma.PASILLO;
        double hasta = pasillo ? zona.largo() : medido(zona), giro = Math.toRadians(zona.rumbo());
        int partes = Math.max(ANILLOS, Mth.ceil(hasta)), lados = pasillo ? 1 : GAJOS;
        var piso = new float[partes + 1][lados + 1];
        for (int n = 0; n <= partes; n++) for (int g = 0; g <= lados; g++) {
            double d = hasta * n / partes, a = g * 2 * Math.PI / GAJOS, b = g == 0 ? -zona.ancho() : zona.ancho();
            double x = pasillo ? -Math.sin(giro) * d + Math.cos(giro) * b : Math.sin(a) * d;
            double z = pasillo ? Math.cos(giro) * d + Math.sin(giro) * b : Math.cos(a) * d;
            var p = new Vec3(zona.x() + x, zona.y(), zona.z() + z);
            var toca = quien.level().clip(new ClipContext(p.add(0, Zona.ALTO, 0), p.subtract(0, Zona.ALTO, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, quien));
            // Donde no hay piso se deja a la altura del ataque.
            piso[n][g] = toca.getType() == HitResult.Type.MISS || toca.isInside() ? 0 : (float) (toca.getLocation().y - zona.y());
        }
        return piso;
    }

    private static float alto(float[][] piso, double n, int g) {
        double lugar = Mth.clamp(n, 0, piso.length - 1);
        int abajo = Math.min(piso.length - 2, (int) lugar);
        return Mth.lerp((float) (lugar - abajo), piso[abajo][g], piso[abajo + 1][g]);
    }

    private static void vertice(PoseStack pose, VertexConsumer pincel, double x, double y, double z, float[] color, float fuerza) {
        pincel.addVertex(pose.last(), (float) x, (float) y, (float) z).setColor(color[0], color[1], color[2], fuerza).setUv(0.5F, 0.5F)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }
}
