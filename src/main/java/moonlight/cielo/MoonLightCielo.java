package moonlight.cielo;

import moonlight.cielo.libro.Libro;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

/** MoonLight: la noche en que cayó el cielo. */
@Mod(MoonLightCielo.ID)
public final class MoonLightCielo {
    public static final String ID = "moonlight_cielo";

    public MoonLightCielo(IEventBus bus, ModContainer mod) {
        Registro.registrar(bus);
        bus.addListener(Red::registrar);
        bus.addListener(VigiaBloque::registrar);
        mod.registerConfig(ModConfig.Type.SERVER, Opciones.TODAS);
        NeoForge.EVENT_BUS.register(Cometa.class);
        NeoForge.EVENT_BUS.register(Dominios.class);
        NeoForge.EVENT_BUS.register(Tronos.class);
        Marcas.registrar(bus);
        NeoForge.EVENT_BUS.register(EquipoLunar.class);
        NeoForge.EVENT_BUS.register(Observatorio.class);
        NeoForge.EVENT_BUS.register(Comandos.class);
        NeoForge.EVENT_BUS.register(Fragmentos.class);
        NeoForge.EVENT_BUS.register(HiloRojo.class);
        NeoForge.EVENT_BUS.register(Libro.class);
    }

    public static ResourceLocation id(String nombre) {
        return ResourceLocation.fromNamespaceAndPath(ID, nombre);
    }
}
