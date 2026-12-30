package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.logica.Meteorito;
import moonlight.cielo.logica.celestial.Serafines;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Danza;
import moonlight.cielo.logica.celestial.Gravedad;
import moonlight.cielo.logica.celestial.Lluvia;
import moonlight.cielo.logica.celestial.Meteoritos;
import moonlight.cielo.logica.celestial.Plumas;
import moonlight.cielo.logica.celestial.Zona;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Lo que vuela, cae y corta en los ataques de Aelyra. Es solo dibujo: los avisos del piso están en `ZonasPiso` y se ven igual sin
 * esto. Todo sale de las zonas y del tiempo, así que quien se reconecta lo ve donde va; las estelas, de las articulaciones reales.
 */
final class EfectosAelyra {
    private static final RenderType ROCA = RenderType.entityCutoutNoCull(MoonLightCielo.id("textures/entity/aelyra_meteorito_roca.png")),
        PLASMA = capa("plasma"), HALO = capa("halo"), DESTELLO = capa("impacto"), ONDA = capa("onda");
    private static final RenderType FLECHA = RenderType.entityCutoutNoCull(MoonLightCielo.id("textures/entity/flecha_lunar_v43.png")),
        FLECHA_BRILLO = RenderType.eyes(MoonLightCielo.id("textures/entity/flecha_lunar_v43_brillo.png"));
    /** Cuánto dura lo que queda después de cada golpe. */
    private static final int QUEDA = 14;
    /** Cuánto dura la estela de una daga y cada cuánto se toma un punto, en ticks. */
    private static final float ESTELA = 5, CADA = 0.34F;
    private static final double METEORITO = 1.5;
    /** Los cometas del mod caen de más lejos: aquí se usa solo el final de su caída, para que se los vea venir. */
    private static final double TRAMO = 0.5;

    private record Golpe(Zona zona, long cuando) {}
    private record Filo(double t, Vec3 pie, Vec3 punta) {}
    private record Disparo(Vec3 donde, Vec3 hacia) {}

    private final Esqueleto flecha;
    private final Map<Integer, Golpe> golpes = new HashMap<>();
    private final ArrayDeque<Filo> derecha = new ArrayDeque<>(), izquierda = new ArrayDeque<>();
    private final Disparo[] disparos = new Disparo[Lluvia.OLEADAS];
    private int serie = -1, deQuien = -1;
    private double ultimo;

    EfectosAelyra(ResourceManager recursos) {
        flecha = new Esqueleto(recursos, "flecha");
        flecha.quieto();
        flecha.posar();
    }

    private static RenderType capa(String cual) {
        return RenderType.entityTranslucentEmissive(MoonLightCielo.id("textures/entity/aelyra_meteorito_" + cual + ".png"));
    }

    // ------------------------------------------------------------- dónde está

    /** Dónde se la dibuja. En la danza, el lugar exacto que dice el corte y no el que alcanzó a llegar por la red. */
    static Vec3 lugar(Aelyra quien, double ahora, float parcial) {
        Zona corte = null;
        if (quien.accion() == Accion.DANZA) for (var zona : quien.zonas()) {
            if (zona.accion() == Accion.DANZA && zona.nace() <= ahora) corte = zona;
        }
        if (corte == null) return quien.getPosition(parcial);
        if (corte.forma() == Zona.Forma.CIRCULO) return new Vec3(corte.x(), corte.y(), corte.z());
        double a = Math.toRadians(corte.rumbo()), va = Danza.avance(corte, ahora) * corte.largo();
        // La altura es la del servidor: el piso puede cambiar por el camino.
        return new Vec3(corte.x() - Math.sin(a) * va, va == 0 ? corte.y() : quien.getPosition(parcial).y, corte.z() + Math.cos(a) * va);
    }

    /** Un punto de su cuerpo, en el mundo. Es lo mismo que hace Minecraft al dibujar una criatura. */
    private static Vec3 enMundo(Vector3f p, Vec3 aqui, float rumbo) {
        double x = -p.x, y = 1.501 - p.y, z = p.z, a = Math.toRadians(180 - rumbo);
        return new Vec3(aqui.x + x * Math.cos(a) + z * Math.sin(a), aqui.y + y, aqui.z - x * Math.sin(a) + z * Math.cos(a));
    }

    /** Antes de dibujar el cuerpo: junta por dónde pasaron las dagas y dónde se soltó cada flecha. Deja la pose como estaba. */
    void seguir(Aelyra quien, ModeloAelyra modelo, float rumbo, float parcial) {
        var estado = quien.estado();
        double ahora = quien.level().getGameTime() + parcial;
        if (deQuien != quien.getId() || serie != estado.serie()) {
            // Nada de una acción, una fase o un teletransporte anterior une su estela con la nueva.
            if (deQuien != quien.getId()) golpes.clear();
            deQuien = quien.getId();
            serie = estado.serie();
            derecha.clear();
            izquierda.clear();
            java.util.Arrays.fill(disparos, null);
            ultimo = ahora;
        }
        derecha.removeIf(filo -> ahora - filo.t > ESTELA);
        izquierda.removeIf(filo -> ahora - filo.t > ESTELA);
        float t = quien.tiempo(parcial);
        var accion = quien.accion();
        if (ahora > ultimo && corta(accion, t) && Math.min(estado.fase(), 2) == 1) {
            double desde = Math.max(ultimo, ahora - 2);
            int pasos = Math.max(1, Mth.ceil((ahora - desde) / CADA));
            for (int n = 1; n <= pasos; n++) {
                double cuando = desde + (ahora - desde) * n / pasos;
                modelo.posar(quien, (float) (cuando - estado.inicio()));
                var cuerpo = modelo.esqueleto();
                cuerpo.posar();
                var aqui = lugar(quien, cuando, parcial);
                derecha.add(filo(cuerpo, "der", cuando, aqui, rumbo));
                izquierda.add(filo(cuerpo, "izq", cuando, aqui, rumbo));
            }
        }
        ultimo = ahora;
        if (accion == Accion.LLUVIA_LUNAR && estado.fase() == 0) for (int n = 0; n < disparos.length; n++) {
            int suelta = Lluvia.sale(n) + Lluvia.SUELTA;
            if (disparos[n] != null || t < suelta) continue;
            modelo.posar(quien, suelta);
            var cuerpo = modelo.esqueleto();
            cuerpo.posar();
            var m = cuerpo.matriz(cuerpo.hueso("arma"));
            var aqui = quien.getPosition(parcial);
            var de = enMundo(m.transformPosition(new Vector3f()), aqui, rumbo);
            // La flecha apunta a +X en Blockbench, que aquí es -X.
            disparos[n] = new Disparo(de, enMundo(m.transformPosition(new Vector3f(-1, 0, 0)), aqui, rumbo).subtract(de).normalize());
        }
    }

    private static Filo filo(Esqueleto cuerpo, String lado, double cuando, Vec3 aqui, float rumbo) {
        return new Filo(cuando, enMundo(cuerpo.punto(cuerpo.hueso("eje_filo_" + lado)), aqui, rumbo), enMundo(cuerpo.punto(cuerpo.hueso("punta_" + lado)), aqui, rumbo));
    }

    /** Los momentos en que las hojas cortan de verdad. */
    private static boolean corta(Accion accion, float t) {
        if (accion == Accion.TAJO_CRECIENTE) return t > accion.aviso - 2 && t < accion.aviso + accion.ejecuta + 1;
        if (accion != Accion.DANZA) return false;
        for (int n = 0; n < Danza.CORTES; n++) if (t > Danza.sale(n) + Danza.AVISO - 3 && t < Danza.sale(n) + Danza.AVISO + Danza.PASA + 2) return true;
        int gira = Danza.sale(Danza.CORTES) + Danza.GIRO_AVISO;
        return t > gira - 3 && t < gira + Danza.GIRO_PEGA + 4;
    }

    // ------------------------------------------------------------- el dibujo

    void dibujar(Aelyra quien, Vec3 aqui, float parcial, PoseStack pose, MultiBufferSource pinceles) {
        long tick = quien.level().getGameTime();
        double ahora = tick + parcial;
        var accion = quien.accion();
        float t = quien.tiempo(parcial);
        estela(derecha, 0x5BF4FF, 0x1A8CE0, aqui, ahora, pose, pinceles);
        estela(izquierda, 0xE6D2FF, 0x8A5CF0, aqui, ahora, pose, pinceles);
        if (accion == Accion.LLUVIA_LUNAR) for (int n = 0; n < disparos.length; n++) {
            float va = t - Lluvia.sale(n) - Lluvia.SUELTA;
            if (disparos[n] != null && va >= 0 && va < 9) disparada(disparos[n], va, aqui, pose, pinceles);
        }
        for (var zona : quien.zonas()) {
            double va = ahora - zona.nace(), falta = zona.aviso() - va;
            if (va < 0) continue;
            if (falta <= 0 && falta > -3 && !golpes.containsKey(zona.numero()) && zona.forma() == Zona.Forma.CIRCULO) golpes.put(zona.numero(), new Golpe(zona, zona.nace() + zona.aviso()));
            pose.pushPose();
            pose.translate(zona.x() - aqui.x, zona.y() - aqui.y, zona.z() - aqui.z);
            switch (zona.accion()) {
                case GRAVEDAD -> pesa(va, falta, pose, pinceles);
                case PLUMAS -> vuelan(zona, va, pose, pinceles);
                case METEORITOS -> desciende(zona, falta, pose, pinceles);
                case DANZA -> gira(zona, -falta, pose, pinceles);
                default -> {}
            }
            pose.popPose();
        }
        caen(quien.zonas(), ahora, aqui, pose, pinceles);
        golpes.values().removeIf(golpe -> ahora - golpe.cuando > (golpe.zona.accion() == Accion.METEORITOS ? Meteorito.EFECTO : QUEDA) || golpe.cuando > ahora + 1);
        for (var golpe : golpes.values()) {
            pose.pushPose();
            pose.translate(golpe.zona.x() - aqui.x, golpe.zona.y() - aqui.y, golpe.zona.z() - aqui.z);
            queda(golpe.zona, Math.max(0, ahora - golpe.cuando), pose, pinceles);
            pose.popPose();
        }
        boolean limite = quien.fase() == 1 && quien.getHealth() <= quien.getMaxHealth() * Serafines.LLAMA + 0.5F;
        if (accion == Accion.SERAFINES && limite && t < Accion.SERAFINES.aviso + 10) amparo(quien, t, ahora, pose, pinceles);
        // En la fase IV un golpe que no hiere se nota igual que en el amparo.
        double paro = ahora - quien.paro();
        if (quien.intocable() && paro >= 0 && paro < 9) onda(pinceles.getBuffer(Trazos.LUZ), pose, 2.2 + paro * 0.4, 2.7, 0xFFC867, 0.5F * (float) (1 - paro / 9));
        if (accion == Accion.SERAFINES) sellos(quien.estado().rumbo(), t, pose, pinceles);
        if (accion == Accion.ATURDIDA) mareo(t, pose, pinceles);
    }

    /** Dos cintas por daga: el cuerpo de la estela y un borde vivo pegado a la punta. */
    private static void estela(ArrayDeque<Filo> filos, int claro, int oscuro, Vec3 aqui, double ahora, PoseStack pose, MultiBufferSource pinceles) {
        if (filos.size() < 2) return;
        var pincel = pinceles.getBuffer(Trazos.LUZ);
        var luz = Trazos.filigrana(pincel, pose);
        Filo antes = null;
        for (var filo : filos) {
            if (antes != null && filo.t - antes.t <= CADA * 1.5 && antes.punta.distanceTo(filo.punta) < 4) {
                // Una chispa por intervalo, sin depender de los FPS.
                if (Math.floor(antes.t * 1.5) != Math.floor(filo.t * 1.5)) {
                    var p = filo.pie.subtract(aqui);
                    var q = filo.punta.subtract(aqui);
                    Filigranas.daga(luz, new Meteorito.Punto(p.x,p.y,p.z), new Meteorito.Punto(q.x,q.y,q.z), filo.t, ahora - filo.t, claro);
                }
                cinta(pincel, pose, aqui, antes, filo, .66, .70, Trazos.luz(claro, .42F * fuerza(ahora-antes.t)), Trazos.luz(claro, .42F * fuerza(ahora-filo.t)), 0xFF000000, 0xFF000000);
                float a = fuerza(ahora - antes.t), b = fuerza(ahora - filo.t);
                cinta(pincel, pose, aqui, antes, filo, 0.30, 1, Trazos.luz(oscuro, 0), Trazos.luz(oscuro, 0), Trazos.luz(oscuro, a * 0.75F), Trazos.luz(oscuro, b * 0.75F));
                cinta(pincel, pose, aqui, antes, filo, 0.86, 1.02, Trazos.luz(claro, a * 0.25F), Trazos.luz(claro, b * 0.25F), Trazos.luz(claro, a), Trazos.luz(claro, b));
            }
            antes = filo;
        }
    }

    private static float fuerza(double edad) {
        float k = (float) Mth.clamp(1 - edad / ESTELA, 0, 1);
        return k * k;
    }

    private static void cinta(VertexConsumer pincel, PoseStack pose, Vec3 aqui, Filo uno, Filo dos, double de, double a, int c0, int c1, int c2, int c3) {
        var p = new Vec3[] {uno.pie.lerp(uno.punta, de), dos.pie.lerp(dos.punta, de), dos.pie.lerp(dos.punta, a), uno.pie.lerp(uno.punta, a)};
        int[] c = {c0, c1, c3, c2};
        for (int k = 0; k < 4; k++) Trazos.punto(pincel, pose, p[k].x - aqui.x, p[k].y - aqui.y, p[k].z - aqui.z, 0.5F, 0.5F, c[k]);
    }

    private void lanza(PoseStack pose, MultiBufferSource pinceles, boolean cuerpo) {
        // El modelo cuelga de su raíz, a bloque y medio.
        pose.pushPose();
        pose.translate(0, -1.5, 0);
        if (cuerpo) flecha.dibujar(pose, pinceles.getBuffer(FLECHA), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        else flecha.brillar(pose, pinceles.getBuffer(FLECHA_BRILLO), hueso -> -1);
        pose.popPose();
    }

    /** La flecha que acaba de soltar el arco se pierde hacia arriba. */
    private void disparada(Disparo disparo, float va, Vec3 aqui, PoseStack pose, MultiBufferSource pinceles) {
        var p = disparo.donde.add(disparo.hacia.scale(0.4 + va * 2.6)).subtract(aqui);
        pose.pushPose();
        pose.translate(p.x, p.y, p.z);
        // De -X hacia donde va.
        pose.mulPose(new org.joml.Quaternionf().rotationTo(-1, 0, 0, (float) disparo.hacia.x, (float) disparo.hacia.y, (float) disparo.hacia.z));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(90));
        Trazos.tubo(pinceles.getBuffer(Trazos.LUZ), pose, 0.09, 0, -0.6, -1.2 - Math.min(4.5, va * 2), Trazos.luz(0x5BF4FF, 0.8F * (1 - va / 9)), Trazos.luz(0, 0));
        pose.popPose();
        lanza(pose, pinceles, true);
        lanza(pose, pinceles, false);
        pose.popPose();
    }

    /** Una flecha de verdad por círculo. Llega al piso en el tick en que pega. Por capas: primero todas las estelas, después las flechas. */
    private void caen(List<Zona> zonas, double ahora, Vec3 aqui, PoseStack pose, MultiBufferSource pinceles) {
        for (int capa = 0; capa < 3; capa++) for (var zona : zonas) {
            double falta = zona.nace() + zona.aviso() - ahora;
            if (zona.accion() != Accion.LLUVIA_LUNAR || falta > 13 || falta < -5 || capa == 0 && falta <= 0) continue;
            pose.pushPose();
            pose.translate(zona.x() - aqui.x, zona.y() - aqui.y + Math.max(0, falta) * 1.9 + 1.25, zona.z() - aqui.z);
            pose.mulPose(Axis.YP.rotationDegrees(zona.numero() * 57 + (float) falta * 14));
            if (capa == 0) {
                var pincel = pinceles.getBuffer(Trazos.atlas("lluvia"));
                int cuadro = Math.floorMod((int) Math.floor(-falta * 1.4), Trazos.CUADROS), color = Trazos.color(0xFFFFFF, (float) Math.min(1, (13 - falta) / 3));
                // La estela del atlas, en cruz, con su punta sobre la punta de la flecha.
                for (int k = 0; k < 2; k++) {
                    Trazos.parado(pincel, pose, 1.5, -1.5, 6.5, cuadro, color);
                    pose.mulPose(Axis.YP.rotationDegrees(90));
                }
            } else {
                if (falta < -2) pose.scale(1, (float) Math.max(0.05, 1 + (falta + 2) / 3), 1);
                pose.mulPose(Axis.ZP.rotationDegrees(90));
                pose.scale(1.15F, 1.15F, 1.15F);
                lanza(pose, pinceles, capa == 1);
            }
            pose.popPose();
        }
    }

    /** El sello en el piso, cristales que giran y se vienen hacia ella mientras atrae, y arriba una carga que crece. */
    private static void pesa(double va, double falta, PoseStack pose, MultiBufferSource pinceles) {
        if (falta <= 0) return;
        boolean tira = Gravedad.tira(va);
        float entra = (float) Math.min(1, va / 10);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees((float) (-va * (tira ? 3.2 : 1.1))));
        Trazos.acostado(pinceles.getBuffer(Trazos.atlas("gravedad")), pose, Gravedad.RADIO * (1.32 - 0.12 * va / Gravedad.ESTALLA), 0.10, Math.floorMod((int) (va * 0.7), Trazos.CUADROS), Trazos.color(0xFFFFFF, 0.85F * entra));
        pose.popPose();
        var solido = pinceles.getBuffer(Trazos.SOLIDO);
        for (int n = 0; n < 22; n++) {
            double semilla = n * 0.61803398875 % 1, vuelta = (semilla + Math.max(0, va - Gravedad.EMPIEZA) * (0.018 + 0.010 * (n % 3))) % 1;
            double r = Gravedad.DESDE - (Gravedad.DESDE - 3) * vuelta, a = n * 2.39996 + vuelta * 2.6;
            double alto = 0.35 + 1.5 * semilla + (tira ? 1.6 * vuelta : 0) + 0.18 * Math.sin(va * 0.22 + n);
            // Aparecen desde el piso y se achican en los dos extremos: ninguno salta.
            double crece = entra * Math.min(1, Math.min(vuelta, 1 - vuelta) * 9 + (tira ? 0 : 0.6)) * (0.13 + 0.10 * (n % 4) / 3);
            pose.pushPose();
            pose.translate(Math.sin(a) * r, alto * entra, Math.cos(a) * r);
            pose.mulPose(Axis.YP.rotation((float) (va * 0.12 + n)));
            pose.mulPose(Axis.XP.rotation((float) (0.5 * Math.sin(va * 0.1 + n * 2))));
            Trazos.cristal(solido, pose, crece, crece * 2.1, n % 3 == 0 ? 0xFFF9DDFF : 0xFFA894FD, n % 3 == 0 ? 0xFFA894FD : 0xFF514EBE);
            pose.popPose();
        }
        double carga = Math.max(0, va - Gravedad.EMPIEZA) / (Gravedad.ESTALLA - Gravedad.EMPIEZA);
        if (carga > 0) Filigranas.gravedad(Trazos.filigrana(pinceles.getBuffer(Trazos.LUZ), pose), carga, Gravedad.RADIO);
        // Con shaders no va: MakeUp la vuelve una bola blanca que tapa a Aelyra, por tenue que sea, y en los otros casi no se nota.
        if (carga > 0 && !moonlight.cielo.cliente.Shaders.activos()) Trazos.cupula(pinceles.getBuffer(Trazos.LUZ), pose, Gravedad.RADIO * (1 - 0.72 * carga), 0x7C5CFF, (float) (0.10 + 0.34 * carga));
    }

    /** Doce plumas con cuerpo por abanico. La punta de cada una es la punta que pega. */
    private static void vuelan(Zona zona, double va, PoseStack pose, MultiBufferSource pinceles) {
        double sale = va - zona.aviso();
        double largo = 1.7, crece = Mth.clamp((va - zona.aviso() + 13) / 10, 0, 1);
        if (crece <= 0 || sale > (Plumas.HASTA - Plumas.DESDE) / Plumas.RAPIDEZ + 1) return;
        double punta = Plumas.punta(Math.max(0, sale));
        float apaga = (float) Mth.clamp((Plumas.HASTA - punta) / 3 + 0.15, 0, 1);
        for (int capa = 0; capa < 3; capa++) for (int l = 0; l < Plumas.LINEAS; l++) {
            pose.pushPose();
            // +Z girado al rumbo de esa línea.
            pose.mulPose(Axis.YP.rotationDegrees(-(zona.rumbo() + l * 360F / Plumas.LINEAS)));
            pose.translate(0, 1.15 + (sale < 0 ? 0.12 * Math.sin(va * 0.4 + l) : 0), punta - largo / 2 * crece);
            if (capa == 0 && sale > 0) {
                double cola = Math.min(4.2, punta - Plumas.DESDE);
                Filigranas.pluma(Trazos.filigrana(pinceles.getBuffer(Trazos.LUZ), pose), sale, l, cola, apaga);
                Trazos.tubo(pinceles.getBuffer(Trazos.LUZ), pose, 0.13, 0.01, -largo * 0.3, -largo * 0.3 - cola, Trazos.luz(0xC79BFF, 0.55F * apaga), Trazos.luz(0, 0));
            }
            if (sale > 0) pose.mulPose(Axis.ZP.rotationDegrees((float) (sale * 38 + l * 30)));
            if (capa == 1) Trazos.barbas(pinceles.getBuffer(Trazos.atlas("pluma")), pose, largo * crece, Math.floorMod((int) (va * 0.9) + l, Trazos.CUADROS), apaga);
            if (capa == 2) Trazos.raquis(pinceles.getBuffer(Trazos.LUZ), pose, largo * crece, apaga);
            pose.popPose();
        }
    }

    /** La misma roca de los cometas del mod, más grande y encendida: malla que gira, cola de cintas y halo. No toca ningún bloque. */
    private static void desciende(Zona zona, double falta, PoseStack pose, MultiBufferSource pinceles) {
        if (falta <= 0) return;
        int id = zona.numero();
        double quedan = falta * TRAMO, lejos = Meteoritos.AVISO - falta;
        // Entra desde lo alto creciendo, para que no aparezca de golpe.
        float entra = (float) Mth.clamp(lejos / 8, 0, 1);
        // A quien lo tiene encima el fuego no le puede tapar por dónde salir.
        var ojo = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        var centro = Meteorito.lugar(quedan);
        double giro = Math.toRadians(id * 73);
        double cerca = ojo.distanceTo(new Vec3(
            zona.x() + (centro.x()*Math.cos(giro) + centro.z()*Math.sin(giro))*METEORITO,
            zona.y() + centro.y()*METEORITO,
            zona.z() + (centro.z()*Math.cos(giro) - centro.x()*Math.sin(giro))*METEORITO));
        float claro = (float) Mth.clamp((cerca - 3) / 11, 0.12, 1);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(id * 73));
        pose.scale((float) METEORITO, (float) METEORITO, (float) METEORITO);
        Filigranas.fuego(Trazos.filigrana(pinceles.getBuffer(Trazos.LUZ), pose), quedan, id, entra * claro);
        if (entra > 0.3F) malla(pinceles.getBuffer(ROCA), pose, 0xFFFFFF, 1, salida -> Meteorito.roca(quedan, id, salida));
        malla(pinceles.getBuffer(PLASMA), pose, 0xFFFFFF, entra * claro * 0.85F, salida -> Meteorito.cola(quedan, id, salida));
        malla(pinceles.getBuffer(HALO), pose, 0xFFFFFF, entra * claro * 0.4F, salida -> Meteorito.halo(quedan, id, salida));
        pose.popPose();
    }

    /** Pasa una malla de `Meteorito` a la pose. De sus colores toma solo la luz y la sombra: el color lo pone la textura. */
    private static void malla(VertexConsumer pincel, PoseStack pose, int tinte, float fuerza, java.util.function.Consumer<moonlight.cielo.logica.Estela.Salida> forma) {
        float tr = (tinte >> 16 & 255) / 255F, tg = (tinte >> 8 & 255) / 255F, tb = (tinte & 255) / 255F;
        forma.accept((x, y, z, u, v, r, g, b, a) -> {
            float gris = Math.min(1, 0.15F + 0.95F * Math.max(r, Math.max(g, b)) * (0.4F + 0.6F * (r + g + b) / 3));
            pincel.addVertex(pose.last(), x, y, z).setColor(Math.min(1, gris * tr * 1.15F), Math.min(1, gris * tg * 1.15F), Math.min(1, gris * tb * 1.15F), a * fuerza).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        });
    }

    /** La vuelta entera del final: dos medias lunas del atlas, que barren hasta el borde que pega. */
    private static void gira(Zona zona, double va, PoseStack pose, MultiBufferSource pinceles) {
        if (zona.forma() != Zona.Forma.CIRCULO || va < 0 || va > Danza.GIRO_PEGA + Zona.APAGA) return;
        float apaga = (float) Mth.clamp((Danza.GIRO_PEGA + Zona.APAGA - va) / 5, 0, 1);
        var pincel = pinceles.getBuffer(Trazos.atlas("danza"));
        for (int k = 0; k < 2; k++) {
            pose.pushPose();
            pose.translate(0, 1.5 + 0.35 * k, 0);
            pose.mulPose(Axis.YP.rotationDegrees((float) (-va * 78 + k * 180)));
            pose.mulPose(Axis.ZP.rotationDegrees(k == 0 ? 7 : -7));
            Trazos.acostado(pincel, pose, Danza.GIRO * (0.86 + 0.14 * Math.min(1, va / 2)) * 1.08, 0, Math.min(15, (int) (va * 2)), Trazos.color(0xFFFFFF, apaga));
            pose.popPose();
        }
    }

    /** Lo que queda después de cada golpe. */
    private static void queda(Zona zona, double va, PoseStack pose, MultiBufferSource pinceles) {
        float u = (float) (va / QUEDA), apaga = Math.max(0, 1 - u);
        switch (zona.accion()) {
            case LLUVIA_LUNAR -> {
                Trazos.acostado(pinceles.getBuffer(Trazos.atlas("impacto")), pose, Lluvia.RADIO * 1.05, 0.11, (int) (u * 16), Trazos.color(0xBFEFFF, 1));
                for (int n = 0; n < 7 && va < 10; n++) {
                    double a = n * 0.8976 + zona.numero(), f = va / 20, r = 0.35 + 3.4 * f, alto = 5.4 * f - 11 * f * f;
                    if (alto < 0) continue;
                    astilla(pose, pinceles, Math.sin(a) * r, alto + 0.1, Math.cos(a) * r, 0.09 * apaga, va + n, 0xFFFFFFFF, 0xFF5BF4FF);
                }
            }
            case GRAVEDAD -> {
                float k = (float) (1 - Math.pow(1 - Math.min(1, va / 7), 3));
                Trazos.cupula(pinceles.getBuffer(Trazos.LUZ), pose, 0.4 + (Gravedad.RADIO - 0.4) * k, 0x9A86FF, 0.8F * apaga);
                Trazos.cupula(pinceles.getBuffer(Trazos.LUZ), pose, (0.4 + (Gravedad.RADIO - 0.4) * k) * 0.72, 0x3F5BFF, 0.6F * apaga);
                Trazos.acostado(pinceles.getBuffer(Trazos.atlas("impacto")), pose, Gravedad.RADIO, 0.12, (int) (u * 16), Trazos.color(0xD9C8FF, 1));
                for (int n = 0; n < 16; n++) {
                    double a = n * 2.39996, f = va / 20, r = 1 + (5 + n % 4) * 1.6 * f, alto = (5 + n % 5) * f - 12 * f * f;
                    if (alto > 0) astilla(pose, pinceles, Math.sin(a) * r, alto, Math.cos(a) * r, 0.2 * apaga, va + n, 0xFFF9DDFF, 0xFF514EBE);
                }
            }
            case METEORITOS -> {
                pose.pushPose();
                if (va < 22) Filigranas.incendio(Trazos.filigrana(pinceles.getBuffer(Trazos.LUZ), pose), va, zona.numero());
                pose.scale(0.62F, 0.62F, 0.62F);
                malla(pinceles.getBuffer(ONDA), pose, 0xFFFFFF, 1, salida -> Meteorito.onda(Meteorito.IMPACTO, va, salida));
                malla(pinceles.getBuffer(DESTELLO), pose, 0xFFFFFF, 1, salida -> Meteorito.destello(Meteorito.IMPACTO, va, salida));
                pose.scale(1.9F, 1.9F, 1.9F);
                malla(pinceles.getBuffer(ROCA), pose, 0xFFFFFF, 1, salida -> Meteorito.esquirlas(Meteorito.IMPACTO, va, zona.numero(), salida));
                pose.popPose();
            }
            default -> {}
        }
    }

    private static void astilla(PoseStack pose, MultiBufferSource pinceles, double x, double y, double z, double tamano, double giro, int claro, int oscuro) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.XP.rotation((float) giro * 0.5F));
        pose.mulPose(Axis.ZP.rotation((float) giro * 0.37F));
        Trazos.cristal(pinceles.getBuffer(Trazos.SOLIDO), pose, tamano, tamano * 1.9, claro, oscuro);
        pose.popPose();
    }

    /**
     * El límite de la fase II. Se cierra a su alrededor una jaula de marcos dorados con vidrio casi transparente, y cada golpe que para la
     * enciende y suelta una onda. Se abre cuando llegan los serafines.
     *
     * Los marcos son macizos y no luz sumada: cada paquete de shaders multiplica esa luz a su manera, y donde uno la borraba otro
     * tapaba a Aelyra con ella. La luz sumada queda solo como un filo.
     */
    private static void amparo(Aelyra quien, float t, double ahora, PoseStack pose, MultiBufferSource pinceles) {
        float cierra = Mth.clamp(t / 9, 0, 1), abre = Mth.clamp((t - Accion.SERAFINES.aviso) / 10, 0, 1);
        float golpe = (float) Mth.clamp(1 - (ahora - quien.paro()) / 8, 0, 1), k = cierra * cierra * (3 - 2 * cierra);
        // Los marcos llegan desde afuera y se van hacia afuera, y aparecen y desaparecen afinándose.
        double ancho = 3.3 + 2.2 * (1 - k) + 4 * abre, alto = 3.3 + 1.6 * (1 - k) + 3 * abre;
        float queda = k * (1 - abre);
        if (queda <= 0) return;
        var camara = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(quien.position());
        var mira = new Vec3(camara.x, camara.y - 2.7, camara.z).normalize();
        int filas = 6, gajos = 10;
        double[][] fuera = new double[4][], dentro = new double[4][], hondo = new double[4][];
        for (int capa = 0; capa < 3; capa++) {
            var pincel = pinceles.getBuffer(capa == 0 ? Trazos.SOLIDO : capa == 1 ? Trazos.VIDRIO : Trazos.LUZ);
            // La fila de más abajo quedaría enterrada.
            for (int f = 1; f < filas; f++) for (int g = 0; g < gajos; g++) {
                double giro = t * (f % 2 == 0 ? 0.022 : -0.022) + f * 0.31;
                // Lo que queda entre la cámara y ella es más fino y casi no tiene vidrio: siempre se la ve.
                var medio = placa(f + 0.5, g + 0.5, filas, gajos, giro, ancho, alto);
                double delante = Mth.clamp((new Vec3(medio[0], medio[1] - 2.7, medio[2]).normalize().dot(mira) - 0.25) / 0.5, 0, 1);
                double grueso = (0.017 + 0.022 * golpe) * queda * (1 - 0.4 * delante);
                for (int n = 0; n < 4; n++) {
                    int sube = n == 1 || n == 2 ? 1 : 0, gira = n >= 2 ? 1 : 0;
                    double df = sube == 0 ? grueso : -grueso, dg = (gira == 0 ? grueso : -grueso) * 0.75;
                    double f0 = f + 0.05 + 0.90 * sube, g0 = g + 0.035 + 0.93 * gira;
                    fuera[n] = placa(f0 - df, g0 - dg, filas, gajos, giro, ancho, alto);
                    dentro[n] = placa(f0 + df, g0 + dg, filas, gajos, giro, ancho, alto);
                    hondo[n] = placa(f0 + df, g0 + dg, filas, gajos, giro, ancho - 0.07, alto - 0.07);
                }
                float late = 0.6F + 0.4F * Mth.sin((float) (t * 0.35 + f * 1.3 + g * 2.1));
                if (capa == 1) {
                    int vidrio = Trazos.color(0xFFD98A, queda * (0.10F + 0.05F * late + 0.30F * golpe) * (float) (1 - 0.75 * delante));
                    for (var p : dentro) Trazos.punto(pincel, pose, p[0], p[1], p[2], 0.5F, 0.5F, vidrio);
                    continue;
                }
                for (int n = 0; n < 4; n++) {
                    int m = (n + 1) % 4;
                    if (capa == 0) {
                        // La cara de afuera y el canto: con las dos el marco tiene cuerpo.
                        int oro = mezcla(n % 2 == 0 ? 0xE8A63A : 0xF6C45A, 0xFFF3C8, golpe), canto = mezcla(0x9C6420, 0xE9B75A, golpe * 0.8F);
                        cuatro(pincel, pose, fuera[n], fuera[m], dentro[m], dentro[n], oro, oro);
                        cuatro(pincel, pose, dentro[n], dentro[m], hondo[m], hondo[n], canto, canto);
                    } else {
                        cuatro(pincel, pose, fuera[n], fuera[m], dentro[m], dentro[n], Trazos.luz(0xFFB43C, queda * (0.05F + 0.04F * late + 0.14F * golpe)), Trazos.luz(0xFFB43C, 0));
                    }
                }
            }
        }
        var luz = pinceles.getBuffer(Trazos.LUZ);
        double va = ahora - quien.paro();
        if (va >= 0 && va < 9) onda(luz, pose, 3.3 + va * 0.42, 2.7, 0xFFC867, 0.5F * (float) (1 - va / 9));
        // Al cerrarse, una onda por el piso: se ve de lejos y de espaldas.
        if (t < 14) onda(luz, pose, 1 + t * 0.75, 0.12, 0xFFD36B, 1 - t / 14);
    }

    private static void cuatro(VertexConsumer pincel, PoseStack pose, double[] a, double[] b, double[] c, double[] d, int ab, int cd) {
        Trazos.punto(pincel, pose, a[0], a[1], a[2], 0.5F, 0.5F, ab);
        Trazos.punto(pincel, pose, b[0], b[1], b[2], 0.5F, 0.5F, ab);
        Trazos.punto(pincel, pose, c[0], c[1], c[2], 0.5F, 0.5F, cd);
        Trazos.punto(pincel, pose, d[0], d[1], d[2], 0.5F, 0.5F, cd);
    }

    /** Un color macizo entre dos. */
    private static int mezcla(int de, int a, float k) {
        int sale = 0xFF000000;
        for (int corre = 16; corre >= 0; corre -= 8) sale |= Math.round(Mth.lerp(k, de >> corre & 255, a >> corre & 255)) << corre;
        return sale;
    }

    private static double[] placa(double fila, double gajo, int filas, int gajos, double giro, double ancho, double alto) {
        double e = -Math.PI / 2 + fila * Math.PI / filas, a = gajo * 2 * Math.PI / gajos + giro;
        return new double[] {Math.cos(e) * Math.sin(a) * ancho, Math.max(0.06, 2.7 + Math.sin(e) * alto), Math.cos(e) * Math.cos(a) * ancho};
    }

    private static void onda(VertexConsumer luz, PoseStack pose, double r, double y, int rgb, float fuerza) {
        for (int g = 0; g < 36; g++) for (int n = 0; n < 4; n++) {
            double a = (g + (n < 2 ? 0 : 1)) * Math.PI / 18, d = n == 1 || n == 2 ? r : r - 0.7;
            Trazos.punto(luz, pose, Math.sin(a) * d, y, Math.cos(a) * d, 0.5F, 0.5F, n == 1 || n == 2 ? Trazos.luz(rgb, fuerza) : Trazos.luz(rgb, 0));
        }
    }

    /** Dos sellos a sus costados mientras llama a los serafines. */
    private static void sellos(float rumbo, float t, PoseStack pose, MultiBufferSource pinceles) {
        float dura = Accion.SERAFINES.dura(), entra = Mth.clamp(t / 12, 0, 1), sale = Mth.clamp((dura - t) / 14, 0, 1), k = entra * entra * (3 - 2 * entra);
        var pincel = pinceles.getBuffer(Trazos.atlas("serafines"));
        for (int lado = -1; lado <= 1; lado += 2) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180 - rumbo));
            pose.translate(lado * 4.6, 4.4, -0.8);
            // Cuatro láminas a distinta distancia: se ve el grosor al rodearlo.
            for (int n = 0; n < 4; n++) {
                pose.pushPose();
                pose.translate(0, 0, n * 0.09);
                pose.mulPose(Axis.ZP.rotationDegrees(lado * t * (n % 2 == 0 ? 2.4F : -1.6F)));
                double r = 1.75 * k * (1 - 0.13 * n) * (1 + 0.35 * (1 - sale));
                Trazos.parado(pincel, pose, r, -r, r, (int) (t * 0.6F) % Trazos.CUADROS, Trazos.color(0xFFFFFF, sale * (n == 0 ? 1 : 0.42F)));
                pose.popPose();
            }
            pose.popPose();
        }
    }

    /** Vulnerable: unos cristales apagados le dan vueltas a la cabeza. */
    private static void mareo(float t, PoseStack pose, MultiBufferSource pinceles) {
        float k = Math.min(1, Math.min(t / 6, (Accion.ATURDIDA.dura() - t) / 6));
        if (k <= 0) return;
        for (int n = 0; n < 6; n++) {
            double a = n * Math.PI / 3 + t * 0.16;
            astilla(pose, pinceles, Math.sin(a) * 1.25, 4.75 + 0.18 * Math.sin(t * 0.3 + n * 2), Math.cos(a) * 1.25, 0.12 * k, t * 0.4 + n, 0xFFFFF3BF, 0xFFE69F42);
        }
    }
}
