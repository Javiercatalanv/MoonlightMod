package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Gravedad;
import moonlight.cielo.logica.celestial.Plumas;
import moonlight.cielo.logica.celestial.Zona;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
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
    private static final Map<Integer, Map<Integer, float[][]>> PISOS = new HashMap<>();

    private ZonasPiso() {}

    private static final float[] FUEGO = {1, 0.52F, 0.20F}, DAGA = {1, 0.40F, 0.72F}, PLUMA = {0.86F, 0.72F, 1}, RAYO = {1, 0.86F, 0.45F};

    private static float[] color(Zona zona) {
        return switch (zona.accion()) {
            case GRAVEDAD -> PESO;
            case METEORITOS -> FUEGO;
            case DANZA -> DAGA;
            case PLUMAS -> PLUMA;
            case SERAFINES -> RAYO;
            default -> LLUVIA;
        };
    }

    /** Dibuja las zonas de alguien. `aqui` es dónde se la está dibujando, que es el origen de la pose. */
    static void dibujar(Entity quien, List<Zona> zonas, Vec3 aqui, double ahora, PoseStack pose, MultiBufferSource pinceles) {
        var pisos = PISOS.computeIfAbsent(quien.getId(), n -> new HashMap<>());
        pisos.keySet().removeIf(numero -> zonas.stream().noneMatch(zona -> zona.numero() == numero));
        if (zonas.isEmpty()) {
            PISOS.remove(quien.getId());
            return;
        }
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
            var piso = pisos.computeIfAbsent(zona.numero(), n -> medir(quien, zona));
            switch (zona.forma()) {
                case PASILLO -> pasillo(pose, pincel, zona, piso, llena, apaga, pega);
                case ABANICO -> abanico(pose, pincel, zona, piso, va, llena);
                default -> circulo(pose, pincel, zona, piso, llena, apaga, pega);
            }
            if (zona.accion() == Accion.GRAVEDAD) atrae(pose, pincel, zona, piso, va, apaga);
            if (zona.accion() == Accion.METEORITOS && !pega) mira(pose, pincel, zona, piso, llena);
            pose.popPose();
        }
    }

    // ------------------------------------------------------------- el círculo

    private static final int GAJOS = 40, ANILLOS = 5;

    /** La forma completa está desde el primer tick. Por dentro se llena, de adentro hacia afuera, y al llegar al borde pega. */
    private static void circulo(PoseStack pose, VertexConsumer pincel, Zona zona, float[][] piso, float llena, float apaga, boolean pega) {
        float r = zona.ancho();
        double mide = medido(zona);
        var color = color(zona);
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
        franja(pose, pincel, zona, piso, 0, l, -m, m, 0.06F, color(zona), 0.28F * apaga);
        franja(pose, pincel, zona, piso, 0, pega ? l : l * llena, -m, m, 0.065F, pega ? CLARO : color(zona), (pega ? 0.85F : 0.42F) * apaga);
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

    /** Cuatro marcas que se cierran sobre el centro: donde se juntan cae el meteorito. */
    private static void mira(PoseStack pose, VertexConsumer pincel, Zona zona, float[][] piso, float llena) {
        double r = zona.ancho(), d = r * (1.02 - 0.86 * llena);
        for (int g = 0; g < 4; g++) {
            double a = g * Math.PI / 2 + Math.PI / 4;
            double ux = Math.sin(a), uz = Math.cos(a);
            float y = alto(piso, d / r * (piso.length - 1), g * GAJOS / 4 + GAJOS / 8) + 0.09F;
            double fin = d + 0.95, ancho = 0.42;
            vertice(pose, pincel, ux * d, y, uz * d, CLARO, 0.95F);
            vertice(pose, pincel, ux * fin + uz * ancho, y, uz * fin - ux * ancho, CLARO, 0.95F);
            vertice(pose, pincel, ux * fin - uz * ancho, y, uz * fin + ux * ancho, CLARO, 0.95F);
            vertice(pose, pincel, ux * d, y, uz * d, CLARO, 0.95F);
        }
    }

    // ------------------------------------------------------------- el abanico

    /** Las líneas se ven enteras desde el primer tick. Cuando salen las plumas, cada tramo se apaga apenas pasó la suya. */
    private static void abanico(PoseStack pose, VertexConsumer pincel, Zona zona, float[][] piso, float va, float llena) {
        double sale = va - zona.aviso(), punta = Plumas.punta(sale), m = zona.ancho();
        boolean vuela = sale >= 0;
        var color = color(zona);
        int partes = piso.length - 1;
        double paso = (Plumas.HASTA - Plumas.DESDE) / partes;
        for (int l = 0; l < Plumas.LINEAS; l++) {
            double a = Math.toRadians(zona.rumbo() + l * 360.0 / Plumas.LINEAS), ux = -Math.sin(a), uz = Math.cos(a);
            for (int n = 0; n < partes; n++) {
                double d0 = Plumas.DESDE + n * paso, d1 = d0 + paso;
                if (vuela) d0 = Math.max(d0, punta - 1.6);
                if (d1 <= d0) continue;
                // Lejos se ven más tenues, para que de cerca se lea por dónde pasar.
                float fuerza = 1 - 0.45F * n / partes;
                float y0 = piso[n][l], y1 = piso[n + 1][l];
                lado(pose, pincel, ux, uz, d0, d1, -m, m, y0 + 0.06F, y1 + 0.06F, color, (vuela ? 0.62F : 0.20F + 0.40F * llena) * fuerza);
                for (int s = -1; s <= 1; s += 2) {
                    lado(pose, pincel, ux, uz, d0, d1, s * (m - 0.17), s * m, y0 + 0.07F, y1 + 0.07F, SOMBRA, 0.9F * fuerza);
                    lado(pose, pincel, ux, uz, d0, d1, s * (m - 0.13), s * (m - 0.04), y0 + 0.08F, y1 + 0.08F, CLARO, 0.95F * fuerza);
                }
            }
        }
        // El centro seguro.
        if (!vuela) for (int g = 0; g < GAJOS; g += 2) for (int k = 0; k < 4; k++) {
            double a = (k < 2 ? g : g + 1) * 2 * Math.PI / GAJOS, d = k == 1 || k == 2 ? Plumas.DESDE : Plumas.DESDE - 0.14;
            vertice(pose, pincel, Math.sin(a) * d, piso[0][0] + 0.07F, Math.cos(a) * d, CLARO, 0.7F);
        }
    }

    private static void lado(PoseStack pose, VertexConsumer pincel, double ux, double uz, double d0, double d1, double izq, double der, float y0, float y1, float[] color, float fuerza) {
        vertice(pose, pincel, ux * d0 + uz * izq, y0, uz * d0 - ux * izq, color, fuerza);
        vertice(pose, pincel, ux * d1 + uz * izq, y1, uz * d1 - ux * izq, color, fuerza);
        vertice(pose, pincel, ux * d1 + uz * der, y1, uz * d1 - ux * der, color, fuerza);
        vertice(pose, pincel, ux * d0 + uz * der, y0, uz * d0 - ux * der, color, fuerza);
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
    private static float[][] medir(Entity quien, Zona zona) {
        if (zona.forma() == Zona.Forma.ABANICO) return medirLineas(quien, zona);
        boolean pasillo = zona.forma() == Zona.Forma.PASILLO;
        double hasta = pasillo ? zona.largo() : medido(zona), giro = Math.toRadians(zona.rumbo());
        int partes = Math.max(ANILLOS, Mth.ceil(hasta)), lados = pasillo ? 1 : GAJOS;
        var piso = new float[partes + 1][lados + 1];
        for (int n = 0; n <= partes; n++) for (int g = 0; g <= lados; g++) {
            double d = hasta * n / partes, a = g * 2 * Math.PI / GAJOS, b = g == 0 ? -zona.ancho() : zona.ancho();
            double x = pasillo ? -Math.sin(giro) * d + Math.cos(giro) * b : Math.sin(a) * d;
            double z = pasillo ? Math.cos(giro) * d + Math.sin(giro) * b : Math.cos(a) * d;
            piso[n][g] = suelo(quien, zona, x, z);
        }
        return piso;
    }

    private static float[][] medirLineas(Entity quien, Zona zona) {
        int partes = 9;
        var piso = new float[partes + 1][Plumas.LINEAS];
        for (int n = 0; n <= partes; n++) for (int l = 0; l < Plumas.LINEAS; l++) {
            double d = Plumas.DESDE + (Plumas.HASTA - Plumas.DESDE) * n / partes, a = Math.toRadians(zona.rumbo() + l * 360.0 / Plumas.LINEAS);
            piso[n][l] = suelo(quien, zona, -Math.sin(a) * d, Math.cos(a) * d);
        }
        return piso;
    }

    private static float suelo(Entity quien, Zona zona, double x, double z) {
        var p = new Vec3(zona.x() + x, zona.y(), zona.z() + z);
        var toca = quien.level().clip(new ClipContext(p.add(0, Zona.ALTO, 0), p.subtract(0, Zona.ALTO, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, quien));
        // Donde no hay piso se deja a la altura del ataque.
        return toca.getType() == HitResult.Type.MISS || toca.isInside() ? 0 : (float) (toca.getLocation().y - zona.y());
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
