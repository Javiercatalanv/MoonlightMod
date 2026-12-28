package moonlight.cielo.cliente;

import com.mojang.blaze3d.vertex.PoseStack;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.mar.AtaqueAstro;
import moonlight.cielo.mar.Eclipse;
import moonlight.cielo.mar.EsquirlaLuz;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Efectos puramente visuales. El servidor decide todos los avisos, impactos y alcances. */
final class EfectosEclipse {
    private static final ResourceLocation[] MARCAS = recursos("marca");
    private static final ResourceLocation[] RAYOS = recursos("rayo");
    private static final ResourceLocation[] DESTELLOS = recursos("destello");
    private static final ResourceLocation ONDA = recurso("onda");
    private static final ResourceLocation ESTELA = recurso("sol_estela");
    private static final Vec3 X = new Vec3(1, 0, 0), Y = new Vec3(0, 1, 0), Z = new Vec3(0, 0, 1);

    private EfectosEclipse() {}

    private static ResourceLocation recurso(String nombre) {
        return MoonLightCielo.id("textures/entity/eclipse_fx_" + nombre + ".png");
    }

    private static ResourceLocation[] recursos(String clase) {
        return new ResourceLocation[] {recurso("eclipse_" + clase), recurso("sol_" + clase), recurso("luna_" + clase)};
    }

    private static int tipo(Eclipse quien) {
        return quien.forma() == Eclipse.SOL ? 1 : quien.forma() == Eclipse.LUNA ? 2 : 0;
    }

    static float suave(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    static float cargaComun(Eclipse quien, float parcial) {
        float carga = 0;
        for (var aviso : quien.avisosVisuales()) {
            if (aviso.falta() > 0) carga = Math.max(carga, 1 - quien.faltaVisual(aviso, parcial) / Eclipse.AVISO);
        }
        return suave(carga);
    }

    static float impactoComun(Eclipse quien, float parcial) {
        float impacto = 0;
        for (var aviso : quien.avisosVisuales()) {
            if (aviso.falta() <= 0) impacto = Math.max(impacto, 1 + quien.faltaVisual(aviso, parcial) / Eclipse.DURA_IMPACTO);
        }
        return Mth.clamp(impacto, 0, 1);
    }

    static float cargaSolar(Eclipse quien, float parcial) {
        if (quien.forma() != Eclipse.SOL || quien.ataque() <= 0) return 0;
        int dura = quien.ataque() == AtaqueAstro.ESQUIRLAS ? AtaqueAstro.FORMA_ESQUIRLAS : AtaqueAstro.ENTRE_PARES;
        return suave(quien.desdeAtaque(parcial) / dura);
    }

    static float cargaLunar(Eclipse quien, float parcial) {
        if (quien.forma() != Eclipse.LUNA || quien.ataque() == 0) return 0;
        return quien.ataque() == AtaqueAstro.CARGA ? suave(quien.desdeAtaque(parcial) / AtaqueAstro.DURA_CARGA)
            : 1 - suave(quien.desdeAtaque(parcial) / AtaqueAstro.DURA_RAYO);
    }

    static boolean activo(Eclipse quien) {
        return !quien.avisosVisuales().isEmpty() || quien.radioOndaVisual(0) >= 0
            || quien.forma() == Eclipse.LUNA && quien.ataque() > 0;
    }

    static void dibujar(Eclipse quien, float parcial, PoseStack pose, MultiBufferSource pinceles) {
        if (!quien.isAlive()) return;
        float edad = quien.tickCount + parcial;
        int tipo = tipo(quien);
        // El renderer ya está trasladado a la posición interpolada de la criatura.
        Vec3 origen = quien.getPosition(parcial);
        Vec3 centro = new Vec3(0, quien.getBbHeight() / 2, 0);

        for (var aviso : quien.avisosVisuales()) {
            float falta = quien.faltaVisual(aviso, parcial);
            Vec3 suelo = aviso.donde().subtract(origen).add(0, .12, 0);
            if (aviso.falta() > 0) {
                float va = suave(1 - falta / Eclipse.AVISO);
                // Límite fijo: el diámetro anunciado coincide con el del daño real.
                float brillo = .58F + .36F * va + .06F * Mth.sin(edad * .33F);
                disco(pose, pinceles, MARCAS[tipo], suelo, Eclipse.GOLPE * 32 / 30.7, edad * .045, brillo);
                // El interior se llena de energía; no cambia el radio de peligro.
                disco(pose, pinceles, DESTELLOS[tipo], suelo.add(0, .025, 0), .28 + .88 * va, -edad * .08, .25F + .55F * va);
            } else {
                float resta = Mth.clamp(1 + falta / Eclipse.DURA_IMPACTO, 0, 1);
                if (resta <= 0) continue;
                haz(pose, pinceles, RAYOS[tipo], centro, suelo, .12 + .38 * resta, resta, edad * .14, true);
                disco(pose, pinceles, MARCAS[tipo], suelo, Eclipse.GOLPE * 32 / 30.7,
                    edad * .045, resta * .8F);
                destellar(pose, pinceles, DESTELLOS[tipo], suelo.add(0, .18, 0),
                    .5 + 1.25 * (1 - resta), resta);
            }
        }

        float radio = quien.radioOndaVisual(parcial);
        if (radio >= 0) anillo(pose, pinceles, quien.centroOndaVisual().subtract(origen).add(0, .15, 0), radio);

        float carga = cargaComun(quien, parcial), impacto = impactoComun(quien, parcial);
        if (carga > .03F || impacto > 0) {
            destellar(pose, pinceles, DESTELLOS[tipo], centro, .32 + .55 * carga + .38 * impacto,
                .15F + .45F * Math.max(carga, impacto));
        }

        if (quien.forma() == Eclipse.SOL && quien.ataque() > 0) {
            float va = cargaSolar(quien, parcial);
            Vec3 lado = Vec3.directionFromRotation(0, quien.yBodyRot + 90);
            int primeraFila = (AtaqueAstro.ESQUIRLAS - quien.ataque()) / 2;
            for (int fila = primeraFila; fila < AtaqueAstro.ESQUIRLAS / 2; fila++) {
                float formacion = quien.ataque() == AtaqueAstro.ESQUIRLAS
                    ? suave((quien.desdeAtaque(parcial) - fila * 4) / 14) : 1;
                if (formacion < .05F) continue;
                for (int sentido = -1; sentido <= 1; sentido += 2) {
                    Vec3 punto = centro.add(lado.scale(sentido * AtaqueAstro.alLado(fila)))
                        .add(0, (1 - fila) * AtaqueAstro.ENTRE_FILAS, 0);
                    float pulso = fila == primeraFila ? va : .25F;
                    destellar(pose, pinceles, DESTELLOS[1], punto, (.27 + .40 * pulso) * formacion,
                        (.28F + .38F * pulso) * formacion);
                }
            }
        }

        if (quien.forma() == Eclipse.LUNA && quien.ataque() > 0) {
            boolean preparando = quien.ataque() == AtaqueAstro.CARGA;
            float t = Mth.clamp(quien.desdeAtaque(parcial) / (preparando ? AtaqueAstro.DURA_CARGA : AtaqueAstro.DURA_RAYO), 0, 1);
            Vec3 hasta = quien.rayoHasta();
            if (hasta.subtract(centro).lengthSqr() < .01) return;
            if (preparando) {
                boolean fijo = quien.desdeAtaque(parcial) >= AtaqueAstro.DURA_CARGA - AtaqueAstro.FIJA;
                float pulso = fijo ? .82F + .18F * Mth.sin(edad * .7F) : .45F + .32F * t;
                // Telegrafía fina y continua; los ocho ticks finales conservan su bloqueo original.
                haz(pose, pinceles, RAYOS[2], centro, hasta, .045 + .075 * t, pulso, edad * .08, false);
                destellar(pose, pinceles, DESTELLOS[2], centro, .4 + 1.03 * suave(t), .35F + .40F * t);
                if (fijo) destellar(pose, pinceles, DESTELLOS[2], hasta, .35 + .15 * t, .85F);
            } else {
                float resta = 1 - t;
                haz(pose, pinceles, RAYOS[2], centro, hasta, .12 + .58 * (1 - t * t),
                    .35F + .65F * resta, edad * .18, true);
                destellar(pose, pinceles, DESTELLOS[2], centro, .55 + 1.1 * resta, .9F * resta);
                destellar(pose, pinceles, DESTELLOS[2], hasta, .45 + .9 * (1 - resta), .85F * resta);
            }
        }
    }

    private static void disco(PoseStack pose, MultiBufferSource pinceles, ResourceLocation textura,
            Vec3 centro, double radio, double giro, float fuerza) {
        Vec3 u = new Vec3(Math.cos(giro), 0, Math.sin(giro)).scale(radio);
        Vec3 v = new Vec3(-Math.sin(giro), 0, Math.cos(giro)).scale(radio);
        ModelosCastillo.cuadro(pose, pinceles, textura, u, v, centro, fuerza);
    }

    /** Tres planos cruzados para que el foco sea visible desde cualquier ángulo, sin depender de cámara. */
    private static void destellar(PoseStack pose, MultiBufferSource pinceles, ResourceLocation textura,
            Vec3 punto, double porte, float fuerza) {
        ModelosCastillo.cuadro(pose, pinceles, textura, X.scale(porte), Y.scale(porte), punto, fuerza);
        ModelosCastillo.cuadro(pose, pinceles, textura, Z.scale(porte), Y.scale(porte), punto, fuerza);
        ModelosCastillo.cuadro(pose, pinceles, textura, X.scale(porte), Z.scale(porte), punto, fuerza * .7F);
    }

    /** Haz con UV repetidas cada pocos bloques. Los planos giran alrededor del eje sin variar su trayectoria. */
    private static void haz(PoseStack pose, MultiBufferSource pinceles, ResourceLocation textura,
            Vec3 desde, Vec3 hasta, double ancho, float fuerza, double giro, boolean anchoReal) {
        Vec3 delta = hasta.subtract(desde);
        double longitud = delta.length();
        if (longitud < .03 || fuerza <= .01) return;
        Vec3 eje = delta.normalize();
        Vec3 a = eje.cross(Math.abs(eje.y) > .95 ? X : Y).normalize();
        Vec3 b = eje.cross(a).normalize();
        Vec3 u = a.scale(Math.cos(giro)).add(b.scale(Math.sin(giro)));
        Vec3 v = b.scale(Math.cos(giro)).subtract(a.scale(Math.sin(giro)));
        int cortes = Math.max(1, Math.min(16, (int) Math.ceil(longitud / 3.5)));
        Vec3 medio = delta.scale(.5 / cortes);
        for (int i = 0; i < cortes; i++) {
            Vec3 punto = desde.add(delta.scale((i + .5) / cortes));
            ModelosCastillo.cuadro(pose, pinceles, textura, medio, u.scale(ancho), punto, fuerza);
            ModelosCastillo.cuadro(pose, pinceles, textura, medio, v.scale(ancho), punto, fuerza);
            if (anchoReal) {
                // Un tercer plano diagonal le da espesor al núcleo del disparo.
                ModelosCastillo.cuadro(pose, pinceles, textura, medio, u.add(v).normalize().scale(ancho * .64), punto, fuerza * .70F);
            }
        }
    }

    /** Banda anular de ancho constante: coincide con el frente barrido del ataque. */
    private static void anillo(PoseStack pose, MultiBufferSource pinceles, Vec3 centro, float radio) {
        int segmentos = Math.max(24, Math.min(96, 12 + (int) (radio * 5)));
        double interior = Math.max(0, radio - .72);
        double exterior = radio + .30;
        var pincel = pinceles.getBuffer(RenderType.entityTranslucentEmissive(ONDA));
        float alfa = .85F + .15F * Mth.sin(radio * .5F);
        for (int i = 0; i < segmentos; i++) {
            double a = i * Math.PI * 2 / segmentos, b = (i + 1) * Math.PI * 2 / segmentos;
            for (int n = 0; n < 4; n++) {
                double ang = n == 0 || n == 3 ? a : b;
                double r = n < 2 ? interior : exterior;
                Vec3 p = centro.add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                pincel.addVertex(pose.last(), (float) p.x, (float) p.y, (float) p.z).setColor(1, 1, 1, alfa)
                    .setUv(n == 0 || n == 3 ? 0F : 1F, n < 2 ? 0F : 1F)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
            }
        }
    }

    static void estela(EsquirlaLuz quien, float parcial, PoseStack pose, MultiBufferSource pinceles) {
        Vec3 rumbo = quien.getDeltaMovement();
        if (rumbo.lengthSqr() < .001) return;
        Vec3 eje = rumbo.normalize();
        Vec3 a = eje.cross(Math.abs(eje.y) > .95 ? X : Y).normalize();
        Vec3 b = eje.cross(a).normalize();
        double largo = Math.min(3.4, 2.4 * rumbo.length()) * suave((quien.tickCount + parcial) / 3F);
        if (largo < .03) return;
        Vec3 medio = eje.scale(largo * .5);
        Vec3 cabeza = new Vec3(0, quien.getBbHeight() / 2, 0);
        Vec3 centro = cabeza.subtract(medio);
        ModelosCastillo.cuadro(pose, pinceles, ESTELA, medio, a.scale(.27), centro, .9F);
        ModelosCastillo.cuadro(pose, pinceles, ESTELA, medio, b.scale(.27), centro, .9F);
    }
}
