package moonlight.cielo.cliente;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import moonlight.cielo.Red;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** El hilo en el mundo: sale de la mano hacia la otra persona, y se desvanece si está lejos. */
public final class HiloCliente {
    private static final int TRAMOS = 48;
    private static final double VISTO = 40;
    /** El servidor avisa dos veces por segundo. Sin noticias, el hilo se suelta. */
    private static final int PACIENCIA = 30;

    private static Red.Hilo hilo;
    private static long cuando;

    private HiloCliente() {}

    public static void recibir(Red.Hilo nuevo) {
        var mundo = Minecraft.getInstance().level;
        hilo = nuevo;
        cuando = mundo == null ? 0 : mundo.getGameTime();
    }

    static void olvidar() {
        hilo = null;
    }

    static void dibujar(RenderLevelStageEvent evento) {
        var juego = Minecraft.getInstance();
        if (hilo == null || juego.level == null || juego.player == null || juego.level.getGameTime() - cuando > PACIENCIA) return;
        float parcial = evento.getPartialTick().getGameTimeDeltaPartialTick(false);
        var otro = juego.level.getEntity(hilo.quien());
        var destino = (otro != null ? otro.getPosition(parcial) : new Vec3(hilo.x(), hilo.y(), hilo.z())).add(0, 0.9, 0);
        var camara = evento.getCamera().getPosition();
        double giro = Math.toRadians(juego.player.getViewYRot(parcial));
        // De la mano derecha, un poco adelante.
        var mano = juego.player.getPosition(parcial).add(-Math.cos(giro) * 0.35 - Math.sin(giro) * 0.4, 0.95, -Math.sin(giro) * 0.35 + Math.cos(giro) * 0.4);
        var camino = destino.subtract(mano);
        double largo = camino.length();
        if (largo < 0.5) return;
        if (largo > VISTO) camino = camino.scale(VISTO / largo);
        double tiempo = (juego.level.getGameTime() % 24000 + parcial) / 20.0;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        var trazo = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        var antes = punto(mano, camino, 0, tiempo, largo).subtract(camara);
        for (int n = 1; n <= TRAMOS; n++) {
            float k = (float) n / TRAMOS;
            var ahora = punto(mano, camino, k, tiempo, largo).subtract(camara);
            var ancho = ahora.subtract(antes).cross(antes).normalize().scale(0.012 + 0.0012 * antes.length());
            float a = largo > VISTO ? 1 - k : 1;
            float brillo = 0.75F + 0.25F * (float) Math.sin(k * 18 - tiempo * 5);
            trazo.addVertex((float) (antes.x + ancho.x), (float) (antes.y + ancho.y), (float) (antes.z + ancho.z))
                .setColor(0.93F * brillo, 0.20F * brillo, 0.28F * brillo, a);
            trazo.addVertex((float) (antes.x - ancho.x), (float) (antes.y - ancho.y), (float) (antes.z - ancho.z))
                .setColor(0.93F * brillo, 0.20F * brillo, 0.28F * brillo, a);
            antes = ahora;
        }
        var hecho = trazo.build();
        if (hecho != null) BufferUploader.drawWithShader(hecho);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    /** Cuelga un poco y ondea, sin moverse en las puntas. */
    private static Vec3 punto(Vec3 mano, Vec3 camino, double k, double tiempo, double largo) {
        double suelto = Math.sin(Math.PI * k), amplio = Math.min(1.2, largo * 0.06);
        return mano.add(camino.scale(k)).add(suelto * amplio * 0.35 * Math.sin(k * 9 + tiempo * 1.7),
            -suelto * amplio + suelto * 0.08 * Math.sin(k * 14 - tiempo * 2.3), suelto * amplio * 0.35 * Math.cos(k * 8 + tiempo * 1.3));
    }
}
