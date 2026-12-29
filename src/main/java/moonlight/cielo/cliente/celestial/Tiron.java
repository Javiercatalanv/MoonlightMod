package moonlight.cielo.cliente.celestial;

import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Gravedad;
import moonlight.cielo.logica.celestial.Zona;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Lo que arrastra la gravedad de Aelyra. Cada juego mueve solo a su propia persona, porque de su movimiento manda el
 * cliente: empujarla desde el servidor se siente a tirones. A quién le pega el estallido lo decide el servidor.
 */
public final class Tiron {
    private Tiron() {}

    @SubscribeEvent
    static void arrastra(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof LocalPlayer yo) || yo != Minecraft.getInstance().player) return;
        if (!yo.isAlive() || yo.isSpectator() || yo.isCreative() || yo.isPassenger()) return;
        for (var cual : yo.clientLevel.entitiesForRendering()) {
            if (!(cual instanceof Aelyra ella) || ella.accion() != Accion.GRAVEDAD || !ella.isAlive()) continue;
            var d = yo.position().subtract(ella.estado().origen());
            var lleva = Gravedad.tiron(ella.tiempo(0), d.x, d.z);
            if (Math.abs(d.y) > Zona.ALTO || lleva[0] == 0 && lleva[1] == 0) return;
            // Se mueve lo justo, sin tocar su velocidad: así no se acumula ni deja un impulso al terminar.
            boolean piso = yo.onGround();
            yo.move(MoverType.SHULKER, new Vec3(lleva[0], 0, lleva[1]));
            yo.setOnGround(piso);
            return;
        }
    }
}
