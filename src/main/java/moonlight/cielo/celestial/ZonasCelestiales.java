package moonlight.cielo.celestial;

import java.util.List;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Zona;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** Las zonas de peligro que hay en el piso. Viajan todas juntas, solo cuando nace o se borra alguna. */
public record ZonasCelestiales(List<Zona> todas) {
    public static final ZonasCelestiales NINGUNA = new ZonasCelestiales(List.of());

    public ZonasCelestiales {
        todas = List.copyOf(todas.size() > Zona.MAXIMO ? todas.subList(0, Zona.MAXIMO) : todas);
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, ZonasCelestiales> CODEC = StreamCodec.of(
        (salida, zonas) -> salida.writeCollection(zonas.todas, (b, z) -> {
            b.writeVarInt(z.numero());
            b.writeByte(z.accion().numero);
            b.writeByte(z.forma().ordinal());
            b.writeDouble(z.x()).writeDouble(z.y()).writeDouble(z.z());
            b.writeFloat(z.rumbo()).writeFloat(z.ancho()).writeFloat(z.largo());
            b.writeVarLong(z.nace());
            b.writeVarInt(z.aviso());
            b.writeVarInt(z.pega());
        }),
        entrada -> new ZonasCelestiales(entrada.readList(b -> new Zona(b.readVarInt(), Accion.de(b.readUnsignedByte()), Zona.Forma.de(b.readUnsignedByte()),
            b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat(), b.readFloat(), b.readFloat(), b.readVarLong(), b.readVarInt(), b.readVarInt()))));
}
