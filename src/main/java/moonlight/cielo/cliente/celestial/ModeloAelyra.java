package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.logica.celestial.Accion;
import net.minecraft.client.model.EntityModel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;

/** Los tres cuerpos de Aelyra y cuál toca. La pose sale solo de su estado y del tiempo, salvo la mezcla corta al empezar cada acción. */
final class ModeloAelyra extends EntityModel<Aelyra> {
    /** En qué tick del cambio de fase se cambia un cuerpo por el otro: ahí coinciden manos, cabeza y alas. */
    static final int RELEVO = 16;
    /** Cuánto tarda en pasar de la pose que tenía a la del clip que empieza. */
    private static final int MEZCLA = 5;
    private static final String[] FASES = {"I", "II", "III"};

    private final Esqueleto[] cuerpos = new Esqueleto[FASES.length];
    private final int[] halos = new int[FASES.length];
    private int cuerpo;
    private float luna, brillo;
    /** Con cuánto brillo quedó en la acción anterior: hacia la siguiente cambia de a poco, nunca de golpe. */
    private float lunaDesde = -1, brilloDesde;
    private static final int APAGA = 10;
    private boolean cae;
    private float visible = 1;
    /** Lo último que se dibujó, para partir de ahí. */
    private int deQuien = -1, serie = -1, desdeCuerpo = -1;
    private float[] desde;

    ModeloAelyra(ResourceManager recursos) {
        for (int n = 0; n < cuerpos.length; n++) {
            // El último cuerpo lo usa también el desenlace.
            cuerpos[n] = n == 2 ? Esqueleto.de("aelyra_iii") : new Esqueleto(recursos, "aelyra_" + FASES[n].toLowerCase(java.util.Locale.ROOT));
            halos[n] = cuerpos[n].hueso("halo");
            for (var accion : Accion.values()) {
                var clip = cuerpos[n].clip(accion.name());
                if (clip != null && accion != Accion.REPOSO && clip.ticks() != accion.dura()) throw new IllegalStateException("Regenerar el clip de " + accion);
            }
        }
    }

    private static float curva(float t, float mitad, float fin, float a, float b, float c) {
        return t < mitad ? Mth.lerp(t / mitad, a, b) : Mth.lerp(Math.min(1F, (t - mitad) / (fin - mitad)), b, c);
    }

    /** De 0 a 2. */
    int cuerpo() {
        return cuerpo;
    }

    Esqueleto esqueleto() {
        return cuerpos[cuerpo];
    }

    void preparar(Aelyra quien, float parcial) {
        var estado = quien.estado();
        float t = quien.tiempo(parcial);
        if (deQuien != quien.getId()) {
            deQuien = quien.getId();
            serie = estado.serie();
            desde = null;
            lunaDesde = -1;
        } else if (serie != estado.serie()) {
            serie = estado.serie();
            // Si se la dejó de ver, o cambió de cuerpo, no hay desde dónde mezclar.
            desde = t < MEZCLA ? cuerpos[cuerpo].suma.clone() : null;
            desdeCuerpo = cuerpo;
            lunaDesde = estado.fase() == 3 && t < APAGA ? luna : -1;
            brilloDesde = brillo;
        }
        posar(quien, t);
        // Agotada cae desde donde estaba, sin enderezarse de golpe.
        float mezcla = estado.accion() == Accion.CAIDA && estado.fase() == 3 ? 14 : MEZCLA;
        if (desde != null && desdeCuerpo == cuerpo && t < mezcla) {
            float k = t / mezcla;
            cuerpos[cuerpo].mezclar(desde, k * k * (3 - 2 * k));
        } else if (t >= mezcla) desde = null;
        cuerpos[cuerpo].posar();
        var accion = estado.accion();
        cae = accion == Accion.CAIDA;
        float u = t / Math.max(1, accion.dura());
        float pulso = accion == Accion.CAMBIO_FASE ? Math.max(0, 1 - Math.abs(t - RELEVO) / 7F) : 0;
        if (accion == Accion.APARICION) pulso = Math.max(0, 1 - Math.abs(t - 26F) / 12F);
        visible = accion == Accion.APARICION ? (float) EntradaLunar.revela(t) : 1;
        brillo = 0.56F + 0.44F * pulso;
        luces(estado, accion, t, u, pulso);
        if (lunaDesde >= 0 && t < APAGA) {
            float k = t / APAGA;
            k = k * k * (3 - 2 * k);
            luna = Mth.lerp(k, lunaDesde, luna);
            brillo = Mth.lerp(k, brilloDesde, brillo);
        } else lunaDesde = -1;
    }

    /** Vulnerable se nota también en que se apaga. En el cierre pierde la luz de a poco, y cae con la que le quedaba. */
    private void luces(moonlight.cielo.celestial.EstadoCelestial estado, Accion accion, float t, float u, float pulso) {
        String tramo = estado.clipCierre();
        if (tramo != null && cuerpos[cuerpo].tiene(tramo)) {
            brillo = switch (tramo) {
                case "RESISTENCIA_I" -> curva(t, 24, 60, .48F, .55F, .33F);
                case "RESPIRO" -> curva(t, 20, 40, .33F, .31F, .29F);
                case "RESISTENCIA_II" -> curva(t, 24, 60, .29F, .39F, .12F);
                default -> curva(t % 100, 50, 100, .12F, .19F, .12F);
            };
            luna = brillo;
            return;
        }
        if (estado.fase() == 3 && accion == Accion.RECONOCIMIENTO) {
            brillo = Mth.lerp(Math.min(1, u), 0.56F, 0.48F);
            luna = Mth.lerp(Math.min(1, u), 0.74F, 0.48F);
            return;
        }
        if (cae && estado.fase() == 3) {
            float fin = Mth.clamp((u - 0.36F) / 0.64F, 0, 1);
            brillo = luna = 0.19F * (1 - fin * fin * (3 - 2 * fin));
            return;
        }
        if (cae) {
            float fin = Mth.clamp((u - 0.36F) / 0.64F, 0, 1);
            brillo *= 1 - fin * fin * (3 - 2 * fin);
        }
        if (accion == Accion.AGOTADA) brillo *= 0.45F + 0.2F * Mth.sin(t * 0.12F);
        if (accion == Accion.ATURDIDA && u < 1) brillo *= 0.35F + 0.25F * Mth.sin(t * 0.5F);
        luna = accion == Accion.CAIDA ? 0.74F * (1 - Math.min(1, u * u * (3 - 2 * u))) : 0.74F + 0.26F * pulso;
    }

    /** Elige cuerpo y clip y suma su pose, sin mezclar. Sirve también para saber dónde estaban las dagas hace medio tick. */
    void posar(Aelyra quien, float t) {
        var estado = quien.estado();
        var accion = estado.accion();
        int fase = Math.min(estado.fase(), FASES.length - 1);
        cuerpo = fase;
        String clip = accion.name();
        String cierre = estado.clipCierre();
        if (cierre != null && cuerpos[cuerpo].tiene(cierre)) {
            cuerpos[cuerpo].quieto();
            cuerpos[cuerpo].sumar(cierre, t);
            return;
        }
        if (accion == Accion.CAMBIO_FASE && estado.fase() > 0 && estado.fase() < FASES.length && t <= accion.dura()) {
            boolean sale = t < RELEVO;
            cuerpo = sale ? fase - 1 : fase;
            clip = sale ? "SALIDA_" + FASES[cuerpo] : "ENTRADA_" + FASES[cuerpo];
            if (!sale) t -= RELEVO;
        } else if (accion == Accion.CAIDA) t = Math.min(t, accion.dura());
        else if (accion == Accion.AGOTADA) {
            // Sostiene el final del reconocimiento hasta que alguien termine el duelo.
            clip = Accion.RECONOCIMIENTO.name();
            t = Accion.RECONOCIMIENTO.dura();
        }
        else if (t > accion.dura()) {
            t -= accion.dura();
            clip = Accion.REPOSO.name();
        }
        var huesos = cuerpos[cuerpo];
        if (!huesos.tiene(clip)) clip = Accion.REPOSO.name();
        huesos.quieto();
        huesos.sumar(clip, t);
    }

    @Override
    public void setupAnim(Aelyra quien, float paso, float fuerza, float edad, float giro, float altura) {}

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer pincel, int luz, int golpe, int color) {
        // Minecraft tiñe de rojo a quien muere: su caída tiene su propia animación y se ve con sus colores.
        if (visible <= 0) return;
        if (visible < 1) {
            int gris = Math.round(visible * 255);
            color = (color & 0xff000000) | gris * 0x010101;
        }
        cuerpos[cuerpo].dibujar(pose, pincel, luz, cae ? net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY : golpe, color);
    }

    void emitir(PoseStack pose, VertexConsumer pincel) {
        if (visible <= 0) return;
        int halo = halos[cuerpo];
        cuerpos[cuerpo].brillar(pose, pincel, hueso -> {
            int gris = Math.round(255 * visible * Mth.clamp(hueso == halo ? luna : brillo, 0, 1));
            return gris == 0 ? 0 : 0xFF000000 | gris * 0x010101;
        });
    }
}
