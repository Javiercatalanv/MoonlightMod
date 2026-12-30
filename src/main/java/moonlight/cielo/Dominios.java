package moonlight.cielo;

import java.util.ArrayList;
import java.util.List;
import moonlight.cielo.castillo.CastilloPieza;
import moonlight.cielo.celestial.Ruinas;
import moonlight.cielo.logica.dominio.Sitio.Zona;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Le dice al juego de cada persona dónde hay una catedral o unas ruinas de verdad, y hacia dónde miran. Es lo único que falta para dibujar sus
 * acabados: el mundo no cambia. Sale del registro de estructuras que Minecraft guarda con cada trozo, así que sirve en mundos ya hechos, y no
 * se confunde con lo que alguien construya igual.
 */
public final class Dominios {
    /** `vueltas` son cuartos de giro a la derecha. */
    public record Aviso(Zona zona, BlockPos origen, int vueltas) implements CustomPacketPayload {
        public static final Type<Aviso> TIPO = new Type<>(MoonLightCielo.id("dominio"));
        static final StreamCodec<FriendlyByteBuf, Aviso> CODEC = StreamCodec.of((b, a) -> {
            b.writeEnum(a.zona);
            b.writeBlockPos(a.origen);
            b.writeByte(a.vueltas);
        }, b -> new Aviso(b.readEnum(Zona.class), b.readBlockPos(), b.readUnsignedByte() & 3));

        @Override
        public Type<Aviso> type() {
            return TIPO;
        }
    }

    private Dominios() {}

    /** Junto con el trozo donde empieza la estructura, que es el de su centro. Casi todos los trozos no tienen ninguna y aquí terminan. */
    @SubscribeEvent
    static void manda(ChunkWatchEvent.Sent evento) {
        if (evento.getChunk().getAllStarts().isEmpty() || !evento.getPlayer().connection.hasChannel(Aviso.TIPO)) return;
        for (var aviso : de(evento.getChunk())) PacketDistributor.sendToPlayer(evento.getPlayer(), aviso);
    }

    /** Las catedrales y ruinas que empiezan en ese trozo. */
    public static List<Aviso> de(ChunkAccess trozo) {
        var salen = new ArrayList<Aviso>();
        for (var inicio : trozo.getAllStarts().values()) {
            if (inicio.isValid()) for (var pieza : inicio.getPieces()) {
                if (pieza instanceof CastilloPieza castillo) salen.add(new Aviso(Zona.V, castillo.lugar(0, 0, 0), castillo.vueltas()));
                else if (Ruinas.medio(pieza) instanceof BlockPos medio) salen.add(new Aviso(Zona.R, medio, 0));
            }
        }
        return salen;
    }
}
