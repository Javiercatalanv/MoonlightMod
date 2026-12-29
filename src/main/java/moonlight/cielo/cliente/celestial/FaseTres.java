package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Astros;
import moonlight.cielo.logica.celestial.Juicio;
import moonlight.cielo.logica.celestial.PlanoSantuario;
import moonlight.cielo.logica.celestial.Zona;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Avisos de Juicio y Órbitas sobre las coordenadas de la simulación. */
final class FaseTres {
    private static final int NOCHE = 0x0B1030, CELESTE = 0x8FE3FF, SOL = 0xF5B53C, BRASA = 0x5A2E08, CLARO = 0xF2F8FF;
    private static final int[] CUERPOS = {0xF4C65A, 0xE7ECFF, 0xC08BFF, 0xFF9C5C};
    /** El relieve bajo las sombras, una sola vez por ataque. */
    private static int serie = -1, deQuien = -1;
    private static List<Zona> sombras = List.of();
    private static final Map<Integer, float[][]> PISOS = new HashMap<>();
    private static List<double[]> soles = List.of();

    net.minecraft.client.renderer.culling.Frustum vista;
    private final ModeloCeleste[] modelos = new ModeloCeleste[3];

    FaseTres(net.minecraft.server.packs.resources.ResourceManager recursos) {
        String[] nombres = {"fragmento_plenilunio", "astro_crepusculo", "estrella_cautiva"};
        for (int i = 0; i < nombres.length; i++) modelos[i] = new ModeloCeleste(recursos, nombres[i], nombres[i]);
    }

    void dibujar(Aelyra quien, Vec3 aqui, float parcial, PoseStack pose, MultiBufferSource pinceles) {
        var accion = quien.accion();
        if (accion != Accion.JUICIO && accion != Accion.ORBITAS) return;
        var centro = quien.estado().origen();
        float t = quien.tiempo(parcial);
        pose.pushPose();
        pose.translate(centro.x - aqui.x, centro.y - aqui.y, centro.z - aqui.z);
        if (accion == Accion.JUICIO) juicio(quien, t, pose, pinceles);
        else orbitas(centro, Astros.fase(quien.estado().semilla()), t, pose, pinceles);
        pose.popPose();
    }

    // ------------------------------------------------------------- el juicio

    private static void juicio(Aelyra quien, float t, PoseStack pose, MultiBufferSource pinceles) {
        int cual = Juicio.cual(quien.estado().semilla());
        if (serie != quien.estado().serie() || deQuien != quien.getId()) {
            serie = quien.estado().serie();
            deQuien = quien.getId();
            PISOS.clear();
            var centro = quien.estado().origen();
            var nuevas = new ArrayList<Zona>();
            for (var s : Juicio.sombras(cual)) {
                nuevas.add(s);
                PISOS.put(s.numero(), ZonasPiso.medir(quien, new Zona(s.numero(), s.accion(), s.forma(), s.x() + centro.x, centro.y, s.z() + centro.z, s.rumbo(), s.ancho(), s.largo(), 0, 1, 1)));
            }
            sombras = nuevas;
            var marcas = new ArrayList<double[]>();
            for (int x = -48; x <= 48; x += 6) for (int z = -48; z <= 48; z += 6) {
                double mx = x + (z / 6 % 2 == 0 ? 0 : 3);
                boolean fuera = Math.hypot(mx, z) < PlanoSantuario.RADIO - 2;
                for (int g = 0; fuera && g < 8; g++) if (Juicio.protege(mx + Math.sin(g * Math.PI / 4) * 1.3, z + Math.cos(g * Math.PI / 4) * 1.3, cual)) fuera = false;
                if (fuera) marcas.add(new double[] {mx, z});
            }
            soles = marcas;
        }
        float aviso = Accion.JUICIO.aviso, fin = aviso + Accion.JUICIO.ejecuta;
        float crece = Mth.clamp(t / aviso, 0, 1), queda = t < fin ? 1 : 0;
        boolean quema = Juicio.quema((int) t);
        double a = Math.toRadians(Juicio.RUMBOS[cual]), ux = -Math.sin(a), uz = Math.cos(a);
        if (queda > 0) {
            var piso = pinceles.getBuffer(Trazos.AVISO);
            // Mientras quema, el piso sin sombra se enciende: solo con los haces, desde el suelo no se notaba cuándo caía la luz.
            // Con shaders no suma luz, porque cada paquete la aumenta a su manera: MakeUp dejaba todo blanco y Complementary casi no lo mostraba.
            boolean paquete = moonlight.cielo.cliente.Shaders.activos();
            if (quema && paquete) disco(piso, pose, 0, PlanoSantuario.RADIO - 1, 0.05, 48, Trazos.color(0xFFD27A, 0.62F));
            // Afuera, soles que crecen: ahí quema. Adentro, lunas: ahí se está a salvo.
            for (var s : soles) sol(piso, pose, s[0], s[1], 0.35 + 1.05 * crece, quema || t < Juicio.ULTIMO ? 0.75F * queda : (0.75F + 0.2F * Mth.sin(t * 0.9F)) * queda);
            for (var s : sombras) sombra(piso, pose, s, PISOS.get(s.numero()), t, queda);
        }
        if (t < fin) {
            // Suma luz por debajo de las sombras: adentro no se ve.
            if (quema && !moonlight.cielo.cliente.Shaders.activos()) disco(pinceles.getBuffer(Trazos.LUZ), pose, 0, PlanoSantuario.RADIO - 1, 0.05, 48, Trazos.luz(0xFFD27A, 0.50F));
            var luz = PincelIII.aire(pose, pinceles);
            SenalesIII.descarga(luz, t, ux, uz);
            var camara = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            var delta = camara.subtract(quien.estado().origen());
            pose.pushPose();
            pose.translate(delta.x, delta.y, delta.z);
            SenalesIII.estrella(luz, t, ux, uz);
            pose.popPose();
        }
    }

    private static void sol(VertexConsumer pincel, PoseStack pose, double x, double z, double r, float fuerza) {
        for (int g = 0; g < 4; g++) {
            double a = g * Math.PI / 4;
            for (int capa = 0; capa < 2; capa++) {
                double l = r * (capa == 0 ? 1.25 : 1), w = r * (capa == 0 ? 0.30 : 0.16), y = 0.055 + capa * 0.012;
                int color = Trazos.color(capa == 0 ? BRASA : SOL, fuerza);
                Trazos.punto(pincel, pose, x + Math.sin(a) * l, y, z + Math.cos(a) * l, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, x + Math.cos(a) * w, y, z - Math.sin(a) * w, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, x - Math.sin(a) * l, y, z - Math.cos(a) * l, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, x - Math.cos(a) * w, y, z + Math.sin(a) * w, 0.5F, 0.5F, color);
            }
        }
    }

    /** La faja entera, con el borde donde de verdad termina. */
    private static void sombra(VertexConsumer pincel, PoseStack pose, Zona s, float[][] piso, float t, float queda) {
        pose.pushPose();
        pose.translate(s.x(), 0, s.z());
        double m = s.ancho(), l = s.largo();
        float entra = queda;
        ZonasPiso.franja(pose, pincel, s, piso, 0, l, -m, m, 0.09F, rgb(NOCHE), 0.80F * entra);
        for (int lado = -1; lado <= 1; lado += 2) {
            ZonasPiso.franja(pose, pincel, s, piso, 0, l, lado * (m - 0.34), lado * m, 0.10F, rgb(NOCHE), entra);
            ZonasPiso.franja(pose, pincel, s, piso, 0, l, lado * (m - 0.27), lado * (m - 0.07), 0.11F, rgb(CELESTE), entra);
        }
        ZonasPiso.franja(pose, pincel, s, piso, l - 0.27, l - 0.07, -m, m, 0.11F, rgb(CELESTE), entra);
        double a = Math.toRadians(s.rumbo()), ux = -Math.sin(a), uz = Math.cos(a), r = m * 0.42;
        for (double d = 7; d < l - 2; d += 7) {
            float y = ZonasPiso.alto(piso, d / l * (piso.length - 1), 0) + 0.12F;
            luna(pincel, pose, ux * d, y, uz * d, r, entra);
        }
        pose.popPose();
    }

    private static void luna(VertexConsumer pincel, PoseStack pose, double x, double y, double z, double r, float fuerza) {
        int color = Trazos.color(CLARO, fuerza), partes = 8;
        for (int n = 0; n < partes; n++) {
            double a0 = Math.PI * (0.12 + 1.76 * n / partes), a1 = Math.PI * (0.12 + 1.76 * (n + 1) / partes);
            double g0 = 0.62 * Math.sin(Math.PI * n / partes), g1 = 0.62 * Math.sin(Math.PI * (n + 1) / partes);
            Trazos.punto(pincel, pose, x + Math.sin(a0) * r, y, z + Math.cos(a0) * r, 0.5F, 0.5F, color);
            Trazos.punto(pincel, pose, x + Math.sin(a1) * r, y, z + Math.cos(a1) * r, 0.5F, 0.5F, color);
            Trazos.punto(pincel, pose, x + Math.sin(a1) * r * (1 - g1), y, z + Math.cos(a1) * r * (1 - g1), 0.5F, 0.5F, color);
            Trazos.punto(pincel, pose, x + Math.sin(a0) * r * (1 - g0), y, z + Math.cos(a0) * r * (1 - g0), 0.5F, 0.5F, color);
        }
    }

    private static float[] rgb(int color) {
        return new float[] {(color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F};
    }

    // ------------------------------------------------------------- las órbitas

    private void orbitas(Vec3 centro, double fase, float t, PoseStack pose, MultiBufferSource pinceles) {
        if (t >= Astros.FIN) return;

        var senal = PincelIII.aviso(pose, pinceles);
        SenalesIII.llegada(senal, t);
        boolean gira = Astros.pega(t);
        var piso = pinceles.getBuffer(Trazos.AVISO);
        for (int n = 0; n < Astros.anillos(); n++) {
            double r = Astros.radio(n, t), sigue = Astros.sigue(n, t);
            int gajos = 24 + 16 * n;
            // Por donde pasan ahora: la faja mide lo que mide un cuerpo.
            disco(piso, pose, Math.max(0, r - Astros.RADIO), r + Astros.RADIO, 0.055, gajos, Trazos.color(CUERPOS[n], Trazos.cuerpo(0.13F)));
            for (int s = -1; s <= 1; s += 2) disco(piso, pose, Math.max(0, r + s * Astros.RADIO - 0.08), Math.max(0, r + s * Astros.RADIO + 0.08), 0.065, gajos, Trazos.color(CUERPOS[n], 0.7F));
            SenalesIII.pista(senal, t, r, false);
            if (sigue >= 0) SenalesIII.pista(senal, t, sigue, true);
            sentido(piso, pose, n, r, t, gira, 1);
        }
        for (int n = 0; n < Astros.anillos(); n++) for (int c = 0; c < Astros.cuerpos(n); c++) {
            var p = Astros.cuerpo(n, c, t, fase);
            pose.pushPose();
            pose.translate(p[0], 0, p[1]);
            // El círculo del piso es, exacto, donde pega.
            disco(piso, pose, 0, Astros.RADIO, 0.085, 20, Trazos.color(CUERPOS[n], (gira ? 0.75F : 0.45F)));
            disco(piso, pose, Astros.RADIO - 0.3, Astros.RADIO, 0.095, 20, Trazos.color(NOCHE, 0.95F));
            disco(piso, pose, Astros.RADIO - 0.22, Astros.RADIO - 0.08, 0.105, 20, Trazos.color(CLARO, 0.95F));
            pose.popPose();
        }
        var aire = PincelIII.aire(pose, pinceles);
        List<List<double[]>> grupos = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        int indice = 0;
        for (int n = 0; n < Astros.anillos(); n++) for (int c = 0; c < Astros.cuerpos(n); c++) {
            int tipo = indice++ % modelos.length;
            var p = Astros.cuerpo(n, c, t, fase);
            if (gira) {
                var q = Astros.cuerpo(n, c, Math.max(Accion.ORBITAS.aviso, t - 8), fase);
                SenalesIII.estela(aire, t, p[0], p[1], q[0], q[1]);
            }
            double x = centro.x + p[0], z = centro.z + p[1], r = Astros.RADIO;
            if (vista == null || vista.isVisible(new net.minecraft.world.phys.AABB(x-r, centro.y+1.5-r, z-r,
                    x+r, centro.y+1.5+r, z+r))) grupos.get(tipo).add(p);
        }
        for (int i = 0; i < modelos.length; i++) {
            if (grupos.get(i).isEmpty()) continue;
            var modelo = modelos[i];
            modelo.preparar(Math.max(0, t - Accion.ORBITAS.aviso));
            for (int capa = 0; capa < (gira ? 2 : 1); capa++) {
                var pincel = modelo.capa(pinceles, capa == 1, !gira);
                for (var p : grupos.get(i)) {
                    pose.pushPose();
                    pose.translate(p[0], 0, p[1]);
                    modelo.pintar(pose, pincel, capa == 1, !gira);
                    pose.popPose();
                }
            }
        }
    }

    /** Puntas que dicen hacia dónde gira cada anillo, antes de que empiece. */
    private static void sentido(VertexConsumer pincel, PoseStack pose, int anillo, double r, float t, boolean gira, float fuerza) {
        int cuantas = 4 + 4 * anillo, s = Astros.sentido(anillo);
        for (int n = 0; n < cuantas; n++) {
            double a = 2 * Math.PI * n / cuantas + s * t * 0.012, largo = s * 0.9 / Math.max(3, r), ancho = 0.55;
            int color = Trazos.color(gira ? NOCHE : CLARO, (gira ? 0.5F : 0.85F) * fuerza);
            for (int lado = -1; lado <= 1; lado += 2) {
                double r1 = r + lado * ancho;
                Trazos.punto(pincel, pose, Math.sin(a + largo) * r, 0.08, Math.cos(a + largo) * r, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, Math.sin(a) * r1, 0.08, Math.cos(a) * r1, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, Math.sin(a - largo * 0.45) * r1, 0.08, Math.cos(a - largo * 0.45) * r1, 0.5F, 0.5F, color);
                Trazos.punto(pincel, pose, Math.sin(a + largo * 0.55) * r, 0.08, Math.cos(a + largo * 0.55) * r, 0.5F, 0.5F, color);
            }
        }
    }

    private static void disco(VertexConsumer pincel, PoseStack pose, double desde, double hasta, double y, int gajos, int color) {
        for (int g = 0; g < gajos; g++) gajo(pincel, pose, desde, hasta, y, g, gajos, color);
    }

    private static void gajo(VertexConsumer pincel, PoseStack pose, double desde, double hasta, double y, int g, int gajos, int color) {
        for (int k = 0; k < 4; k++) {
            double a = (g + (k < 2 ? 0 : 1)) * 2 * Math.PI / gajos, d = k == 1 || k == 2 ? hasta : desde;
            Trazos.punto(pincel, pose, Math.sin(a) * d, y, Math.cos(a) * d, 0.5F, 0.5F, color);
        }
    }
}
