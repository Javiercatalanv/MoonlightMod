package moonlight.cielo.celestial;

import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

/**
 * Todo lo que el juego de cada persona necesita de una Prisión Lunar. Viaja entero al nacer y cada vez que alguien sale o le pega al cerrojo.
 *
 * @param centro  el medio de la jaula, a la altura del piso
 * @param inicial hacia dónde está la abertura al empezar
 * @param sentido hacia dónde gira: 1 o -1
 * @param inicio  tick del mundo en que empezó el ataque
 * @param golpes  los que lleva el cerrojo
 * @param abierta tick del mundo en que se abrió, o cero
 * @param presos  los id de quienes quedaron adentro y todavía no salen
 */
public record JaulaCelestial(Vec3 centro, float inicial, int sentido, long inicio, int golpes, long abierta, List<Integer> presos) {
    private static final int MAXIMO = 16;
    static final JaulaCelestial NUEVA = new JaulaCelestial(Vec3.ZERO, 0, 1, 0, 0, 0, List.of());

    public static final StreamCodec<RegistryFriendlyByteBuf, JaulaCelestial> CODEC = StreamCodec.of((salida, j) -> {
        salida.writeVec3(j.centro);
        salida.writeFloat(j.inicial);
        salida.writeBoolean(j.sentido > 0);
        salida.writeVarLong(j.inicio);
        salida.writeByte(j.golpes);
        salida.writeVarLong(j.abierta);
        salida.writeCollection(j.presos.size() > MAXIMO ? j.presos.subList(0, MAXIMO) : j.presos, (b, id) -> b.writeVarInt(id));
    }, entrada -> new JaulaCelestial(entrada.readVec3(), entrada.readFloat(), entrada.readBoolean() ? 1 : -1, entrada.readVarLong(), entrada.readByte(),
        entrada.readVarLong(), List.copyOf(entrada.readList(b -> b.readVarInt()))));

    JaulaCelestial con(int golpes, long abierta, List<Integer> presos) {
        return new JaulaCelestial(centro, inicial, sentido, inicio, golpes, abierta, presos);
    }
}
