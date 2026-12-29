package moonlight.cielo.cliente.celestial;

import java.util.HashSet;
import java.util.Set;
import moonlight.cielo.celestial.CerrojoLunar;
import moonlight.cielo.logica.celestial.Atraso;
import moonlight.cielo.logica.celestial.Prision;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Las barras de la Prisión Lunar. Cada juego detiene solo a su propia persona, con la misma cuenta que dibuja la abertura: así lo que se ve
 * abierto está abierto, con cualquier conexión. Quién quedó adentro lo confirma el servidor, y si no lo confirma, se la suelta.
 */
public final class Encierro {
    /** Jaulas que esta persona vio antes de que se cerraran, las que la tienen, y las que ya no la pueden tener. */
    private static final Set<Integer> VISTAS = new HashSet<>(), PRESO = new HashSet<>(), LIBRE = new HashSet<>();

    private Encierro() {}

    /** Si alguna la tiene ahora. */
    public static boolean preso() {
        return !PRESO.isEmpty();
    }

    @SubscribeEvent
    static void detiene(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof LocalPlayer yo) || yo != Minecraft.getInstance().player) return;
        var hay = new HashSet<Integer>();
        boolean puede = yo.isAlive() && !yo.isSpectator() && !yo.isCreative() && !yo.isPassenger();
        for (var cual : yo.clientLevel.entitiesForRendering()) {
            if (!(cual instanceof CerrojoLunar cerrojo)) continue;
            int id = cerrojo.getId();
            hay.add(id);
            if (puede) una(yo, cerrojo, id);
        }
        if (!puede) PRESO.clear();
        for (var cuales : java.util.List.of(VISTAS, PRESO, LIBRE)) cuales.retainAll(hay);
    }

    private static void una(LocalPlayer yo, CerrojoLunar cerrojo, int id) {
        int t = (int) cerrojo.tiempo(0);
        if (t < Prision.CIERRA) {
            VISTAS.add(id);
            return;
        }
        if (!cerrojo.cerrada()) {
            PRESO.remove(id);
            return;
        }
        if (LIBRE.contains(id)) return;
        var jaula = cerrojo.jaula();
        double x = yo.getX() - jaula.centro().x, z = yo.getZ() - jaula.centro().z;
        boolean confirma = jaula.presos().contains(yo.getId());
        if (!PRESO.contains(id)) {
            // Al cerrarse se sabe aquí mismo, sin esperar al servidor: si no, con mala conexión se podría salir por entre las barras.
            if (Math.hypot(x, z) > Prision.RADIO || !confirma && (t > Prision.CIERRA + 1 || !VISTAS.contains(id))) return;
            PRESO.add(id);
        }
        if (!confirma && t > Prision.CIERRA + 3 * Atraso.MAXIMO) {
            PRESO.remove(id);
            LIBRE.add(id);
            return;
        }
        var queda = Prision.detiene(yo.xo - jaula.centro().x, yo.zo - jaula.centro().z, x, z, jaula.inicial(), jaula.sentido(), t);
        if (queda[0] != x || queda[1] != z) yo.setPos(jaula.centro().x + queda[0], yo.getY(), jaula.centro().z + queda[1]);
        if (Math.hypot(queda[0], queda[1]) > Prision.AFUERA) {
            PRESO.remove(id);
            LIBRE.add(id);
        }
    }
}
