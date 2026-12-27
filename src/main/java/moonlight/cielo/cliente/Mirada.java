package moonlight.cielo.cliente;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;

/** Mirar el cielo de cerca por el telescopio. Termina al agacharse o alejarse. */
public final class Mirada {
    private static final float ACERCA = 0.18F;
    private static BlockPos desde;

    private Mirada() {}

    public static void empezar() {
        var juego = Minecraft.getInstance();
        if (juego.player == null) return;
        desde = juego.player.blockPosition();
        juego.player.displayClientMessage(Component.translatable("mensaje.moonlight_cielo.dejar_de_mirar"), true);
    }

    static void terminar() {
        desde = null;
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post evento) {
        var persona = Minecraft.getInstance().player;
        if (desde == null) return;
        if (persona == null || persona.isShiftKeyDown() || !persona.blockPosition().closerThan(desde, 2.5)) terminar();
    }

    @SubscribeEvent
    static void campo(ComputeFovModifierEvent evento) {
        if (desde != null) evento.setNewFovModifier(ACERCA);
    }
}
