package moonlight.cielo.cliente;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Oculta los objetos del cielo antes de enviarlos al shader. La profundidad del
 * framebuffer no es una garantía con algunos shader packs: el dibujo puede
 * terminar por delante de los bloques aunque se haga en AFTER_SKY.
 */
final class VisibilidadCielo {
    /** Distancia de la bóveda de Estela, con margen para paredes y montañas cercanas. */
    private static final double ALCANCE = 128;
    /** Reutiliza pruebas entre las hebras y los cuadros de una misma zona del cielo. */
    private static final double SECTOR = Math.toRadians(5);
    private final ClientLevel mundo;
    private final Camera camara;
    private final Vec3 origen;
    private final Map<Integer, Boolean> sectores = new HashMap<>();
    /** La del último tick: mirar el mundo en cada cuadro, con cientos de rayos, se nota en los FPS. */
    private static VisibilidadCielo ultima;
    private long cuando;

    private VisibilidadCielo(ClientLevel mundo, Camera camara) {
        this.mundo = mundo;
        this.camara = camara;
        this.origen = camara.getPosition();
    }

    /**
     * Se usa la cámara real (también en tercera persona/espectador), no los pies
     * del personaje. Si falta el chunk o el cielo está tapado, no dibujamos.
     */
    static VisibilidadCielo crear(ClientLevel mundo, Camera camara) {
        if (mundo == null || camara.getEntity() == null || camara.getFluidInCamera() != FogType.NONE
            || !mundo.isLoaded(camara.getBlockPosition()) || !mundo.canSeeSky(camara.getBlockPosition())) return null;
        long ahora = mundo.getGameTime();
        if (ultima != null && ultima.mundo == mundo && ultima.cuando == ahora
            && ultima.origen.distanceToSqr(camara.getPosition()) < 0.25) return ultima;
        var visible = new VisibilidadCielo(mundo, camara);
        visible.cuando = ahora;
        // Segunda comprobación contra las formas visuales del mundo, incluso si
        // la iluminación del cliente tarda un tick en actualizarse al cerrar un techo.
        double techo = mundo.getMaxBuildHeight() + 1.0;
        if (visible.origen.y < techo && !visible.libre(new Vec3(visible.origen.x, techo, visible.origen.z))) return null;
        return ultima = visible;
    }

    /** Al salir del mundo, para no dejarlo cargado. */
    static void olvidar() {
        ultima = null;
    }

    private boolean libre(Vec3 hasta) {
        return mundo.clip(new ClipContext(origen, hasta, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
            camara.getEntity())).getType() == HitResult.Type.MISS;
    }

    /**
     * Comprueba sectores angulares antes de dibujar un cuadro. Esto impide que,
     * por ejemplo, una cámara en un pozo abierto verticalmente vea el cometa
     * a través de sus paredes. El caché dura un tick.
     */
    private boolean direccion(double x, double y, double z) {
        double horizontal = Math.hypot(x, z);
        if (horizontal < 1e-6 && Math.abs(y) < 1e-6) return false;
        int rumbo = (int) Math.round(Math.atan2(x, z) / SECTOR);
        int altura = (int) Math.round(Math.atan2(y, horizontal) / SECTOR);
        // Clave sin colisiones: rumbo -36..36, altura -18..18.
        int clave = (rumbo + 36) * 37 + altura + 18;
        return sectores.computeIfAbsent(clave, ignorado -> {
            double r = rumbo * SECTOR, h = altura * SECTOR;
            var hasta = origen.add(Math.sin(r) * Math.cos(h) * ALCANCE, Math.sin(h) * ALCANCE,
                Math.cos(r) * Math.cos(h) * ALCANCE);
            return libre(hasta);
        });
    }

    /**
     * Centro y esquinas: una comprobación conservadora; junto a una pared se
     * descarta el cuadro en lugar de arriesgar un trozo de cometa sobre el bloque.
     * Los vértices de Estela ya están en las direcciones del mundo, a escala de cielo.
     */
    boolean cuadro(float[][] vertices) {
        double x = 0, y = 0, z = 0;
        for (var v : vertices) {
            x += v[0]; y += v[1]; z += v[2];
        }
        if (!direccion(x, y, z)) return false;
        for (var v : vertices) if (!direccion(v[0], v[1], v[2])) return false;
        return true;
    }
}
