package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import moonlight.cielo.celestial.ReyEspectral;
import moonlight.cielo.celestial.UltimaEscena;
import moonlight.cielo.celestial.UltimaEscena.Acto;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.PlanoSantuario;
import moonlight.cielo.logica.celestial.UltimaOrden;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * La fase IV y el desenlace enteros: Vaelkor, su guardia, los sellos, la barrera, la supernova, Aelyra después de caer y la corona. Todo sale de
 * `UltimaEscena` y del reloj del mundo: quien llega tarde ve lo mismo que los demás. El origen es el medio de la arena y el norte es -Z.
 */
final class DibujoRey extends EntityRenderer<ReyEspectral> {
    private static final float REY = 1.55F, CABALLERO = 1.08F;
    /** Dónde esperan los caballeros en el desenlace: detrás del rey, para que nadie quede entre él y Aelyra. */
    private static final double[][] ATRAS = {{-4.6, 0.8}, {-2.6, 3.3}, {0, 4.4}, {2.6, 3.3}, {4.6, 0.8}};
    private static final int HIELO = 0x8CFAFF, LUZ = 0xFFE699, SOMBRA = 0xB084FF, FUCSIA = 0xEC15BA;
    /** Donde se juntan la luz y la sombra. */
    private static final Equilibrio.Punto BROCHE = new Equilibrio.Punto(0, 3.15, -4.7);

    private final Atlas rey = new Atlas("vaelkor"), caballero = new Atlas("caballero_10"), aelyra = new Atlas("aelyra_iii"), corona = new Atlas("corona_equilibrio");

    /** Un modelo con su piel y su brillo. */
    private record Atlas(Esqueleto modelo, RenderType base, RenderType brillo) {
        Atlas(String cual) {
            this(Esqueleto.de(cual), RenderType.entityCutoutNoCull(DibujoAelyra.entidad(cual)), RenderType.eyes(DibujoAelyra.entidad(cual + "_brillo")));
        }
    }

    DibujoRey(EntityRendererProvider.Context contexto) {
        super(limpio(contexto));
        shadowRadius = 0;
    }

    /** Al recargar los recursos se construye de nuevo, y los modelos se leen de nuevo. */
    private static EntityRendererProvider.Context limpio(EntityRendererProvider.Context contexto) {
        Esqueleto.olvidar();
        return contexto;
    }

    @Override
    public ResourceLocation getTextureLocation(ReyEspectral quien) {
        return DibujoAelyra.entidad("vaelkor");
    }

    @Override
    public boolean shouldRender(ReyEspectral quien, Frustum vista, double x, double y, double z) {
        DibujoRey.vista = vista;
        return true;
    }

    /** La cámara de esta pasada, y dónde está el rey: él siempre se dibuja, porque trae el cielo y el piso, pero los cuerpos que no se ven, no. */
    private static Frustum vista;
    private static Vec3 lugar = Vec3.ZERO;

    private static boolean seVe(Atlas cual, double x, double y, double z) {
        if (vista == null) return true;
        // Con holgura: alas, capa y mandoble abiertos.
        double ancho = 7;
        return vista.isVisible(new net.minecraft.world.phys.AABB(lugar.x + x - ancho, lugar.y + y - 2, lugar.z + z - ancho, lugar.x + x + ancho, lugar.y + y + 10, lugar.z + z + ancho));
    }

    private static double suave(double u) {
        return EclipseRegreso.suave(u);
    }

    /** `giro` en grados: 0 mira al norte y 180 al sur. */
    private static void pintar(Atlas cual, PoseStack pose, MultiBufferSource pinceles, int luz, double x, double y, double z, double giro, double escala, double deshecho) {
        pintar(cual, pose, pinceles, luz, x, y, z, giro, escala, deshecho, 1);
    }

    private static void pintar(Atlas cual, PoseStack pose, MultiBufferSource pinceles, int luz, double x, double y, double z, double giro, double escala, double deshecho, float brillo) {
        if (deshecho >= 1 || escala <= 0 || !seVe(cual, x, y, z)) return;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees((float) giro));
        pose.scale((float) -escala, (float) -escala, (float) escala);
        pose.translate(0, -1.5, 0);
        cual.modelo.deshecho = (float) Math.max(0, deshecho);
        cual.modelo.dibujar(pose, pinceles.getBuffer(cual.base), luz, OverlayTexture.NO_OVERLAY, -1);
        cual.modelo.brillar(pose, pinceles.getBuffer(cual.brillo), hueso -> Trazos.luz(0xFFFFFF, brillo));
        cual.modelo.deshecho = 0;
        pose.popPose();
    }

    @Override
    public void render(ReyEspectral quien, float giro, float parcial, PoseStack pose, MultiBufferSource pinceles, int luzAqui) {
        var escena = quien.escena();
        var acto = escena.acto();
        float t = quien.tiempo(parcial), ec = quien.eclipse(parcial);
        var aqui = lugar = quien.getPosition(parcial);
        // De noche algunos shaders los dejan casi negros.
        int luz = LightTexture.pack(Math.max(9, LightTexture.block(luzAqui)), LightTexture.sky(luzAqui));
        boolean detalle = Minecraft.getInstance().options.particles().get() == net.minecraft.client.ParticleStatus.ALL;
        double ahora = quien.level().getGameTime() + parcial;

        cuerpo(acto, t, ec, pose, pinceles, luz);
        guardia(quien, escena, t, ec, parcial, aqui, pose, pinceles, luz);
        if (acto == Acto.CAIDA && t >= Accion.CAIDA.dura() || acto.desenlace()) ella(acto, t, pose, pinceles, luz);
        suelo(quien, escena, t, ec, parcial, aqui, pose, pinceles);
        gema(escena, ec, acto == Acto.EQUILIBRIO ? t : 0, aqui, pose, pinceles);
        if (!acto.desenlace()) {
            sellos(escena, ahora, pose, pinceles);
            barrera(escena, t, ahora, pose, pinceles, detalle);
            if (acto == Acto.SUPERNOVA) supernova(t, pose, pinceles, detalle);
        }
        if (acto == Acto.EQUILIBRIO) equilibrio(quien, t, parcial, aqui, pose, pinceles, luz);
        // Nada de nombre encima: ya hay letreros.
    }

    // ------------------------------------------------------------- los cuerpos

    private void cuerpo(Acto acto, float t, float ec, PoseStack pose, MultiBufferSource pinceles, int luz) {
        float u = ec - UltimaOrden.REY;
        if (u < 0) return;
        var modelo = rey.modelo;
        double deshecho = 0;
        switch (acto) {
            case ECLIPSE, SELLOS, VUELVE -> {
                if (u < 110) modelo.pose("ARISE", u);
                // Tras una supernova que no resistieron vuelve a su guardia de a poco.
                else if (acto == Acto.SELLOS && t < 10 && ec > Accion.ARISE.dura() + 40) modelo.pose("PROTECCION", 120, "VIGILIA", u - 110, t / 10);
                else modelo.pose("VIGILIA", u - 110);
            }
            case SUPERNOVA -> modelo.pose("VIGILIA", u - t - 110, "PROTECCION", t, t / 8);
            case AGOTADA, CAIDA -> modelo.pose("PROTECCION", 120);
            case PROMESA -> modelo.pose("RECONCILIACION", t);
            case DESPEDIDA -> modelo.pose("DESCANSO", t);
            case EQUILIBRIO -> {
                modelo.pose("DESCANSO", 104);
                deshecho = Equilibrio.estado(t).disolver();
            }
        }
        pintar(rey, pose, pinceles, luz, 0, 0, 0, 0, REY, deshecho);
    }

    /** Después de caer, Aelyra es solo un recuerdo que se dibuja aquí. */
    private void ella(Acto acto, float t, PoseStack pose, MultiBufferSource pinceles, int luz) {
        double deshecho = 0;
        switch (acto) {
            case CAIDA -> aelyra.modelo.pose("RECONCILIACION", 0);
            case PROMESA -> aelyra.modelo.pose("RECONCILIACION", t);
            case DESPEDIDA -> aelyra.modelo.pose("DESPEDIDA", t);
            default -> {
                aelyra.modelo.pose("DESPEDIDA", 96);
                deshecho = Equilibrio.estado(t).disolver();
            }
        }
        pintar(aelyra, pose, pinceles, luz, UltimaOrden.JUNTOS_X, 0, UltimaOrden.JUNTOS, 180, 1, deshecho,
            // Cayó sin luz: la recupera de a poco al levantar la mirada hacia él.
            acto == Acto.CAIDA ? 0 : acto == Acto.PROMESA ? (float) suave(t / 40) : 1);
    }

    private void guardia(ReyEspectral quien, UltimaEscena escena, float t, float ec, float parcial, Vec3 aqui, PoseStack pose, MultiBufferSource pinceles, int luz) {
        double g = ec - UltimaOrden.GRITO;
        if (g < 0) return;
        var acto = escena.acto();
        var modelo = caballero.modelo;
        var lleva = portador(quien, escena);
        for (int i = 0; i < GuardiaRegreso.TOTAL; i++) {
            // Pasado el 60 esa muestra trae un impacto de estudio: el de verdad lo dice la supernova.
            var donde = GuardiaRegreso.muestra(i, Math.min(g, 60));
            int aparte = Math.abs(i - 2);
            double x = donde.x(), z = donde.z(), giro = -Math.toDegrees(donde.rumbo()), y = -(1 - donde.altura()) * 2.7, deshecho = 0;
            float forma = (float) (g - GuardiaRegreso.inicio(i) - 3);
            switch (acto) {
                case ECLIPSE, SELLOS, VUELVE -> {
                    if (acto == Acto.SELLOS && t < 10 && g > 160) modelo.pose("IMPACTO", 42, "FORMACION", 46, t / 10);
                    else modelo.pose("FORMACION", forma);
                }
                case SUPERNOVA -> {
                    if (t < 46) modelo.pose("FORMACION", 46);
                    else if (t < 76) modelo.pose("BLOQUEO", t - 46);
                    else modelo.pose("IMPACTO", t - 76);
                }
                case AGOTADA -> modelo.pose("IMPACTO", 42);
                default -> {
                    // Mientras ella cae se hunden en la sombra y salen detrás del rey, para abrirles paso.
                    double cambia = acto == Acto.CAIDA ? t - aparte * 2 : 100;
                    y = -2.7 * (cambia < 22 ? suave(cambia / 18) : 1 - suave((cambia - 24) / 18));
                    if (cambia >= 22) {
                        x = ATRAS[i][0];
                        z = ATRAS[i][1];
                        giro = 0;
                    }
                    if (acto != Acto.EQUILIBRIO) modelo.pose("IMPACTO", 42);
                    else {
                        // Se vuelven hacia quien recibe la corona, le hacen una reverencia y se van con su orden.
                        if (lleva != null) {
                            var va = lleva.getPosition(parcial).subtract(aqui);
                            double mira = Math.toDegrees(Math.atan2(-(va.x - x), -(va.z - z)));
                            giro = Mth.wrapDegrees(mira) * suave((t - 190) / 60);
                        }
                        if (t < UltimaOrden.EQUIPA) modelo.pose("IMPACTO", 42);
                        else if (t < UltimaOrden.ORDEN) modelo.pose("REVERENCIA", t - UltimaOrden.EQUIPA);
                        else modelo.pose("DESPEDIDA", t - UltimaOrden.ORDEN);
                        deshecho = suave((t - UltimaOrden.ORDEN - 14 - aparte * 4) / 52);
                    }
                }
            }
            if (y <= -2.69) continue;
            pintar(caballero, pose, pinceles, luz, x, y, z, giro, CABALLERO, deshecho);
        }
    }

    private static net.minecraft.world.entity.player.Player portador(ReyEspectral quien, UltimaEscena escena) {
        return escena.portador() == null ? null : quien.level().getPlayerByUUID(escena.portador());
    }

    // ------------------------------------------------------------- el piso y la gema

    private static Orbitas.Punto piso(PoseStack pose, MultiBufferSource pinceles, double alto, double fuerza) {
        var pincel = pinceles.getBuffer(Trazos.AVISO);
        return (x, z, color) -> Trazos.punto(pincel, pose, x, alto, z, .5F, .5F, (int) ((color >>> 24) * fuerza) << 24 | color & 0xFFFFFF);
    }

    private static void suelo(ReyEspectral quien, UltimaEscena escena, float t, float ec, float parcial, Vec3 aqui, PoseStack pose, MultiBufferSource pinceles) {
        var acto = escena.acto();
        double g = ec - UltimaOrden.GRITO, queda = acto.desenlace() ? 0 : acto == Acto.CAIDA ? 1 - suave(t / 30) : 1;
        if (queda <= 0 || g < -45) return;
        GuardiaRegreso.suelo(Math.min(g, 60), piso(pose, pinceles, 0.035, queda));
        // El trazo que va de la gema a quien lleva la corona se apaga antes de que empiecen los sellos.
        double trazo = 1 - suave((ec - 740) / 40);
        var lleva = portador(quien, escena);
        if (ec < UltimaOrden.LLEGA || trazo <= 0 || lleva == null) return;
        var va = lleva.getPosition(parcial).subtract(aqui);
        new EclipseRegreso(escena.eclipse(), ec).sombra(va.x, va.z, piso(pose, pinceles, 0.045, trazo));
    }

    /** Regreso deja el cielo cuando Eclipse toca el piso y baja hasta quedar frente al trono. En el desenlace se funde en la corona. */
    private static void gema(UltimaEscena escena, float ec, float fin, Vec3 aqui, PoseStack pose, MultiBufferSource pinceles) {
        double queda = 1 - suave((fin - 24) / 80);
        if (ec < UltimaOrden.GRITO || queda <= 0) return;
        var ojo = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(aqui);
        var e = new EclipseRegreso(escena.eclipse(), ec);
        var p = e.posicion(new EclipseRegreso.Punto(ojo.x, ojo.y, ojo.z));
        // En el cielo está a cien bloques: al bajar conserva el tamaño con que se la veía.
        double grande = Mth.lerp(e.descenso(), 2.36, 0.62) * queda;
        pose.pushPose();
        pose.translate(p.x(), p.y(), p.z());
        pose.mulPose(Axis.YP.rotationDegrees(ec * 2));
        Trazos.cristal(pinceles.getBuffer(Trazos.SOLIDO), pose, grande * 0.8, grande, 0xFFFF6AD8, 0xFFB30E8C);
        Trazos.cristal(pinceles.getBuffer(Trazos.VIDRIO), pose, grande * 1.5, grande * 1.8, Trazos.color(FUCSIA, 0.30F), Trazos.color(FUCSIA, 0.18F));
        pose.popPose();
    }

    // ------------------------------------------------------------- los sellos y la barrera

    private static void sellos(UltimaEscena escena, double ahora, PoseStack pose, MultiBufferSource pinceles) {
        boolean abiertos = escena.acto() == Acto.SELLOS;
        for (int n = 0; n < UltimaOrden.SELLOS; n++) {
            boolean roto = escena.roto(n);
            double va = roto ? (ahora - escena.cuando().get(n)) / 12 : 0;
            if (roto ? va >= 1 : !abiertos) continue;
            var o = PlanoSantuario.obelisco(n);
            var aire = PincelIII.aire(pose, pinceles);
            // Una columna de luz sobre los que faltan: se ven desde cualquier lugar de la arena.
            double fuerza = (0.34 + 0.08 * Math.sin(ahora * 0.15 + n)) * (1 - va);
            for (int k = 0; k < 2; k++) for (int j = 0; j < 4; j++) {
                double lado = j == 0 || j == 3 ? -0.42 : 0.42;
                aire.punto(o[0] + (k == 0 ? lado : 0), j < 2 ? 15 : 46, o[1] + (k == 1 ? lado : 0), LuzFinal.color(n), j < 2 ? fuerza : 0);
            }
            for (int lado = 0; lado < 4; lado++) {
                pose.pushPose();
                pose.translate(o[0], 2.5, o[1]);
                pose.mulPose(Axis.YP.rotationDegrees(90 * lado));
                pose.translate(0, 0, 1.53);
                LuzFinal.sello(PincelIII.aire(pose, pinceles)::punto, n, ahora, va);
                pose.popPose();
            }
        }
    }

    private static void barrera(UltimaEscena escena, float t, double ahora, PoseStack pose, MultiBufferSource pinceles, boolean detalle) {
        var acto = escena.acto();
        if (acto == Acto.SELLOS || acto == Acto.SUPERNOVA && !escena.barrera()) {
            // Dónde va a estar: un círculo cortado, que en una supernova sin barrera se ve rojo.
            var piso = pinceles.getBuffer(Trazos.AVISO);
            int color = Trazos.color(acto == Acto.SELLOS ? HIELO : 0xF26A6A, Trazos.cuerpo(0.5F));
            for (int n = 0; n < 48; n++) {
                if (n % 4 == 3) continue;
                double a = (n + ahora * 0.02) * Math.PI / 24, b = a + Math.PI / 24;
                for (int k = 0; k < 4; k++) {
                    double r = UltimaOrden.REFUGIO - (k == 1 || k == 2 ? 0.16 : 0), w = k < 2 ? a : b;
                    Trazos.punto(piso, pose, r * Math.cos(w), 0.055, r * Math.sin(w), .5F, .5F, color);
                }
            }
            return;
        }
        if (!escena.barrera()) return;
        double carga = switch (acto) {
            case VUELVE, SUPERNOVA -> (ahora - escena.teje()) / UltimaOrden.TEJE;
            case AGOTADA -> 1 - t / 34;
            default -> 0;
        };
        if (carga <= 0) return;
        double golpe = acto != Acto.SUPERNOVA ? 0 : t < UltimaOrden.CONTACTO ? (t - UltimaOrden.DESCARGA) / (UltimaOrden.CONTACTO - UltimaOrden.DESCARGA) : 1 - (t - UltimaOrden.CONTACTO) / 26;
        LuzFinal.barrera(PincelIII.aire(pose, pinceles)::punto, UltimaOrden.REFUGIO, carga, golpe, ahora, detalle);
    }

    private static void supernova(float t, PoseStack pose, MultiBufferSource pinceles, boolean detalle) {
        pose.pushPose();
        pose.translate(0, 0, UltimaOrden.ELLA);
        if (t < UltimaOrden.DESCARGA + 8) {
            double k = suave((t - UltimaOrden.CONCENTRA) / (UltimaOrden.DESCARGA - UltimaOrden.CONCENTRA)), sale = Math.max(0, t - UltimaOrden.DESCARGA) / 8;
            if (k > 0) {
                pose.pushPose();
                // Entre sus manos, un poco delante.
                pose.translate(0, 5.1, 0.9);
                pose.mulPose(Axis.YP.rotationDegrees(t * 9));
                double r = 0.15 + 0.75 * k + 1.6 * sale;
                float f = (float) (1 - sale);
                Trazos.cristal(pinceles.getBuffer(Trazos.VIDRIO), pose, r, r, Trazos.color(0xFFFADE, f), Trazos.color(0xFFE2A0, f));
                pose.mulPose(Axis.YP.rotationDegrees(45));
                Trazos.cristal(pinceles.getBuffer(Trazos.VIDRIO), pose, r * 1.5, r * 1.3, Trazos.color(0xFFD688, 0.4F * f), Trazos.color(0xFFD688, 0.25F * f));
                pose.popPose();
            }
        }
        double r = UltimaOrden.frente(t);
        if (r > 0 && r < 50) {
            // La pared nace fuerte en el piso y se deshace hacia arriba: pareja, contra el cielo negro se veía café.
            var aire = PincelIII.aire(pose, pinceles);
            LuzFinal.onda((x, y, z, color, f) -> aire.punto(x, y, z, color, y > 1 ? 0 : Math.min(1, f * 2.6)), r, 6, 1 - suave((r - 26) / 24), detalle);
        }
        pose.popPose();
    }

    // ------------------------------------------------------------- la corona

    private void equilibrio(ReyEspectral quien, float t, float parcial, Vec3 aqui, PoseStack pose, MultiBufferSource pinceles, int luz) {
        var estado = Equilibrio.estado(t);
        if (t < UltimaOrden.CORONA) {
            var pincel = pinceles.getBuffer(Trazos.VIDRIO);
            for (int lado = -1; lado <= 1; lado += 2) {
                var de = lado < 0 ? new Equilibrio.Punto(UltimaOrden.JUNTOS_X, 2.3, UltimaOrden.JUNTOS) : new Equilibrio.Punto(0, 2.4, -3.49);
                for (int j = 0; j < 40; j++) {
                    double edad = t - j * 0.7;
                    if (edad < 6 || edad >= 129) continue;
                    var p = Equilibrio.hilo(de, BROCHE, edad, lado);
                    double w = 0.12 * (1 - j / 41.0) * (1 - suave((t - 116) / 17));
                    if (w <= 0.005) continue;
                    pose.pushPose();
                    pose.translate(p.x(), p.y(), p.z());
                    int color = lado < 0 ? LUZ : SOMBRA;
                    Trazos.cristal(pincel, pose, w, w, Trazos.color(color, 1), Trazos.color(color, 0.7F));
                    pose.popPose();
                }
            }
        }
        if (estado.formar() <= 0) return;
        double gira = 360 * suave((t - 141) / 92), x = BROCHE.x(), y = BROCHE.y() - 0.25 + 0.07 * Math.sin(t * 0.064), z = BROCHE.z(), escala = 1.89;
        var lleva = portador(quien, quien.escena());
        double e = lleva == null ? 0 : estado.equipar();
        if (e > 0) {
            var va = lleva.getPosition(parcial).subtract(aqui);
            // En primera persona, la corona propia taparía la vista: se deja de ver al llegar.
            var camara = Minecraft.getInstance().gameRenderer.getMainCamera();
            if (lleva == camara.getEntity() && !camara.isDetached() && e > 0.8) return;
            x = Mth.lerp(e, x, va.x);
            y = Mth.lerp(e, y, va.y + lleva.getEyeHeight() + 0.147);
            z = Mth.lerp(e, z, va.z);
            escala = Mth.lerp(e, escala, 0.9375);
            gira += e * (180 - Mth.rotLerp(parcial, lleva.yHeadRotO, lleva.yHeadRot));
        }
        // Llega a su cabeza justo cuando las dos mitades se juntan.
        float junta = t - (UltimaOrden.EQUIPA - 28);
        if (junta >= 0 && junta < 52) corona.modelo.pose("RESPLANDOR", 0, "CONVERGENCIA", junta, junta / 6);
        else corona.modelo.pose("RESPLANDOR", junta < 0 ? 0 : junta - 52);
        pintar(corona, pose, pinceles, LightTexture.FULL_BRIGHT, x, y, z, gira, escala, 1 - estado.formar());
    }
}
