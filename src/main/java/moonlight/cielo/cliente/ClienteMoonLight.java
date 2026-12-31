package moonlight.cielo.cliente;

import moonlight.cielo.EquipoLunar;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import moonlight.cielo.logica.Luna;
import net.minecraft.ChatFormatting;
import moonlight.cielo.cliente.celestial.CieloSantuario;
import moonlight.cielo.cliente.celestial.DibujoAelyra;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Lo que solo existe en el juego de cada persona. Un servidor dedicado nunca carga esta clase. */
@Mod(value = MoonLightCielo.ID, dist = Dist.CLIENT)
public final class ClienteMoonLight {
    public ClienteMoonLight(IEventBus bus, ModContainer mod) {
        Modelos.registrar(bus);
        ModelosCastillo.registrar(bus);
        DibujoAelyra.registrar(bus);
        ModeloArmadura.registrar(bus);
        moonlight.cielo.cliente.dominio.Acabados.registrar(bus);
        bus.addListener((RegisterDimensionSpecialEffectsEvent evento) -> {
            evento.register(CieloMar.CUAL, new CieloMar());
            evento.register(CieloSantuario.CUAL, new CieloSantuario());
        });
        // Los dieciséis dibujos del glifo son un solo objeto: aquí dice cuál va.
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLClientSetupEvent evento) -> evento.enqueueWork(() ->
            net.minecraft.client.renderer.item.ItemProperties.register(glifo(), MoonLightCielo.id("gema"), (pila, mundo, quien, semilla) -> Math.max(0, gema(pila)) / 16F)));
        NeoForge.EVENT_BUS.register(ClienteMoonLight.class);
        NeoForge.EVENT_BUS.register(Mirada.class);
        NeoForge.EVENT_BUS.register(moonlight.cielo.cliente.celestial.Tiron.class);
        NeoForge.EVENT_BUS.register(moonlight.cielo.cliente.celestial.Encierro.class);
        NeoForge.EVENT_BUS.register(moonlight.cielo.cliente.celestial.Mezcla.class);
        NeoForge.EVENT_BUS.register(moonlight.cielo.cliente.celestial.PanelAelyra.class);
        NeoForge.EVENT_BUS.register(moonlight.cielo.cliente.celestial.DibujoVisita.class);
        NeoForge.EVENT_BUS.register(moonlight.cielo.cliente.celestial.PlumasDelCierre.class);
        NeoForge.EVENT_BUS.register(moonlight.cielo.cliente.celestial.PantallaCosmeticos.Eventos.class);
        NeoForge.EVENT_BUS.register(moonlight.cielo.cliente.celestial.DibujoLibro.class);
    }

    @SubscribeEvent
    static void dibujar(RenderLevelStageEvent evento) {
        if (evento.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) CieloCliente.dibujar(evento);
        if (evento.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            CieloSantuario.colorear(evento);
            HiloCliente.dibujar(evento);
            MeteoritosCliente.dibujar(evento);
        }
    }

    /** Un remezón corto. Respeta la opción de efectos de distorsión del juego. */
    @SubscribeEvent
    static void temblar(ViewportEvent.ComputeCameraAngles evento) {
        float parcial = (float) evento.getPartialTick();
        float fuerza = Math.max(CieloCliente.temblor(parcial), MeteoritosCliente.temblor(evento.getCamera(), parcial))
            * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        if (fuerza < 0.01F) return;
        double t = (evento.getCamera().getEntity().tickCount + parcial) * 1.9;
        evento.setPitch(evento.getPitch() + fuerza * 1.1F * (float) Math.sin(t * 1.3));
        evento.setYaw(evento.getYaw() + fuerza * 0.8F * (float) Math.sin(t * 1.7 + 1));
        evento.setRoll(evento.getRoll() + fuerza * 0.9F * (float) Math.sin(t + 2));
    }

    @SubscribeEvent
    static void salir(ClientPlayerNetworkEvent.LoggingOut evento) {
        CieloCliente.olvidar();
        HiloCliente.olvidar();
        MeteoritosCliente.olvidar();
        VisibilidadCielo.olvidar();
        Mirada.terminar();
    }

    /** Qué gema lleva ese glifo, o -1 si no es uno o no está anotada. */
    private static int gema(net.minecraft.world.item.ItemStack pila) {
        var estado = pila.get(net.minecraft.core.component.DataComponents.BLOCK_STATE);
        var texto = estado == null || !pila.is(glifo()) ? null : estado.properties().get("gema");
        return texto != null && texto.matches("\\d|1[0-5]") ? Integer.parseInt(texto) : -1;
    }

    private static net.minecraft.world.item.Item glifo() {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(MoonLightCielo.id("glifo_lunar"));
    }

    @SubscribeEvent
    static void detalle(ItemTooltipEvent evento) {
        var cometa = evento.getItemStack().get(Registro.COMETA.get());
        if (cometa != null) {
            evento.getToolTip().add(Component.translatable("detalle.moonlight_cielo.cometa", cometa).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        var acabado = evento.getItemStack().get(moonlight.cielo.Marcas.LLEVA.get());
        if (acabado != null) evento.getToolTip().add(Component.translatable("acabado.moonlight_cielo." + acabado.nombre).withStyle(ChatFormatting.LIGHT_PURPLE));
        int gema = gema(evento.getItemStack());
        if (gema >= 0) evento.getToolTip().add(LibroPantalla.gema(gema).copy().withStyle(ChatFormatting.LIGHT_PURPLE));
        if (evento.getEntity() == null) return;
        float brillo = evento.getEntity().level().getMoonBrightness();
        if (evento.getItemStack().is(moonlight.cielo.celestial.Reliquias.ARCO.get()))
            evento.getToolTip().add(Component.translatable("detalle.moonlight_cielo.plenilunio", Math.round((EquipoLunar.PLENILUNIO - 1) * 100)).withStyle(ChatFormatting.AQUA));
        if (evento.getItemStack().is(EquipoLunar.HERRAMIENTAS)) {
            evento.getToolTip().add(Component.translatable("detalle.moonlight_cielo.luna", Math.round(Luna.mejora(EquipoLunar.brillo(evento.getItemStack(), evento.getEntity().level())) * 100))
                .withStyle(ChatFormatting.AQUA));
        } else if (evento.getItemStack().is(EquipoLunar.SELENITA)) {
            evento.getToolTip().add(Component.translatable("detalle.moonlight_cielo.selenita", Math.round(Luna.MAXIMO_ARMADURA * 100)).withStyle(ChatFormatting.AQUA));
            if (evento.getItemStack().is(EquipoLunar.REY)) {
                evento.getToolTip().add(Component.translatable("detalle.moonlight_cielo.reinar").withStyle(ChatFormatting.GOLD));
            }
            evento.getToolTip().add(Component.translatable("detalle.moonlight_cielo.planear").withStyle(ChatFormatting.LIGHT_PURPLE));
        } else if (evento.getItemStack().is(EquipoLunar.ARMADURA)) {
            evento.getToolTip().add(Component.translatable("detalle.moonlight_cielo.armadura", Math.round(Luna.proteccion(brillo) * 100))
                .withStyle(ChatFormatting.AQUA));
        }
    }
}
