package moonlight.cielo.celestial;

import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Lo que la interfaz no puede saber sola: cuál de las barras de arriba es la de Aelyra, y cuántos serafines quedan de los que llegaron.
 * Cambia solo cuando cae uno. Quien se conecta a mitad de la pelea lo recibe con ella.
 */
public record PanelCelestial(UUID barra, int vivos, int total) {
    static final PanelCelestial NADA = new PanelCelestial(new UUID(0, 0), 0, 0);

    static final StreamCodec<FriendlyByteBuf, PanelCelestial> CODEC = StreamCodec.of((salida, p) -> {
        salida.writeUUID(p.barra);
        salida.writeByte(p.vivos);
        salida.writeByte(p.total);
    }, entrada -> new PanelCelestial(entrada.readUUID(), entrada.readUnsignedByte(), entrada.readUnsignedByte()));
}
