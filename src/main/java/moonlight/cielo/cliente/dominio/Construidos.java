package moonlight.cielo.cliente.dominio;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import moonlight.cielo.Marcas;
import moonlight.cielo.logica.dominio.Sitio;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * Los acabados que puso la gente fuera del santuario, según los va diciendo el servidor. Se dibujan con las mismas piezas y del mismo modo que los de
 * las estructuras, pero van en otro índice: uno nunca tapa al otro.
 */
public final class Construidos {
    /** Los hilos que arman las mallas preguntan mientras llegan cambios. */
    private static final Map<Long, Marcas.Marca> HAY = new ConcurrentHashMap<>();
    private static ClientLevel mundo;

    private Construidos() {}

    public static void recibir(Marcas.Cambio cambio) {
        var actual = Minecraft.getInstance().level;
        if (actual == null || actual.dimension() != cambio.mundo()) return;
        if (mundo != actual) {
            mundo = actual;
            HAY.clear();
        }
        for (var donde : cambio.saca()) if (HAY.remove(donde.asLong()) != null) Remalla.pedir(SectionPos.asLong(donde));
        for (var marca : cambio.pone()) if (!marca.equals(HAY.put(marca.donde().asLong(), marca))) Remalla.pedir(SectionPos.asLong(marca.donde()));
    }

    static Adorno en(BlockPos donde) {
        if (HAY.isEmpty()) return null;
        var marca = HAY.get(donde.asLong());
        if (marca == null) return null;
        int pieza = Acabados.pieza(marca.acabado().nombre);
        if (pieza < 0) return null;
        var adorno = new Adorno(BuiltInRegistries.BLOCK.get(ResourceLocation.parse(marca.acabado().bloque)), marca.acabado().estado());
        adorno.poner(marca.acabado().entero() ? Sitio.ENTERO : marca.cara(), pieza);
        return adorno;
    }

    @SubscribeEvent
    static void seVa(ChunkEvent.Unload evento) {
        if (evento.getLevel() != mundo || HAY.isEmpty()) return;
        var trozo = evento.getChunk().getPos();
        HAY.keySet().removeIf(donde -> BlockPos.getX(donde) >> 4 == trozo.x && BlockPos.getZ(donde) >> 4 == trozo.z);
    }

    @SubscribeEvent
    static void termina(LevelEvent.Unload evento) {
        if (evento.getLevel() != mundo) return;
        mundo = null;
        HAY.clear();
    }

    /** Para las pruebas: cuántos se conocen ahora. */
    public static int cuantos() {
        return HAY.size();
    }
}
