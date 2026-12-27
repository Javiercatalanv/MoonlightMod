package moonlight.cielo.cliente;

import moonlight.cielo.EquipoLunar;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.logica.Luna;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Lo que solo existe en el juego de cada persona. Un servidor dedicado nunca carga esta clase. */
@Mod(value = MoonLightCielo.ID, dist = Dist.CLIENT)
public final class ClienteMoonLight {
    public ClienteMoonLight(IEventBus bus, ModContainer mod) {
        Modelos.registrar(bus);
        NeoForge.EVENT_BUS.register(ClienteMoonLight.class);
    }

    @SubscribeEvent
    static void dibujar(RenderLevelStageEvent evento) {
        if (evento.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) CieloCliente.dibujar(evento);
    }

    @SubscribeEvent
    static void salir(ClientPlayerNetworkEvent.LoggingOut evento) {
        CieloCliente.olvidar();
    }

    @SubscribeEvent
    static void detalle(ItemTooltipEvent evento) {
        if (evento.getEntity() == null) return;
        float brillo = evento.getEntity().level().getMoonBrightness();
        if (evento.getItemStack().is(EquipoLunar.HERRAMIENTAS)) {
            evento.getToolTip().add(Component.translatable("detalle.moonlight_cielo.luna", Math.round(Luna.mejora(brillo) * 100))
                .withStyle(ChatFormatting.AQUA));
        } else if (evento.getItemStack().is(EquipoLunar.ARMADURA)) {
            evento.getToolTip().add(Component.translatable("detalle.moonlight_cielo.armadura", Math.round(Luna.proteccion(brillo) * 100))
                .withStyle(ChatFormatting.AQUA));
        }
    }
}
