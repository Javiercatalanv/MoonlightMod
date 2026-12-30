package moonlight.cielo.celestial;

import java.util.List;
import moonlight.cielo.logica.celestial.Accion;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

/**
 * Todo lo que el juego de cada persona necesita para dibujar lo que hace Aelyra. Viaja una vez por acción, entero.
 *
 * @param serie     sube en cada acción, para distinguir dos iguales seguidas
 * @param inicio    tick del mundo en que empezó: quien llega tarde ve el avance real
 * @param origen    punto fijo del ataque, a la altura del piso
 * @param rumbo     hacia dónde va, como `yRot`
 * @param semilla   de aquí salen las posiciones al azar, iguales en ambos lados
 * @param objetivos los id de quienes son el blanco, si el ataque los tiene
 */
public record EstadoCelestial(int serie, int fase, Accion accion, long inicio, Vec3 origen, float rumbo, int semilla, List<Integer> objetivos, int cierre) {
    // No alterar el número de una acción para representar una variante de animación.
    public EstadoCelestial(int serie, int fase, Accion accion, long inicio, Vec3 origen, float rumbo, int semilla, List<Integer> objetivos) {
        this(serie, fase, accion, inicio, origen, rumbo, semilla, objetivos, 0);
    }
    public String clipCierre() {
        if (fase != 3) return null;
        return switch (accion) {
            case TAJO_CRECIENTE -> cierre == 1 ? "RESISTENCIA_I" : cierre == 2 ? "RESISTENCIA_II" : null;
            case REPOSO -> cierre == 3 ? "RESPIRO" : null;
            case AGOTADA -> "ULTIMA_MIRADA";
            default -> null;
        };
    }
    private static final int MAXIMO = 8;
    public static final EstadoCelestial NUEVO = new EstadoCelestial(0, 0, Accion.REPOSO, 0, Vec3.ZERO, 0, 0, List.of());

    public static final StreamCodec<RegistryFriendlyByteBuf, EstadoCelestial> CODEC = StreamCodec.of((salida, e) -> {
        salida.writeVarInt(e.serie);
        salida.writeByte(e.fase);
        salida.writeByte(e.accion.numero);
        salida.writeVarLong(e.inicio);
        salida.writeVec3(e.origen);
        salida.writeFloat(e.rumbo);
        salida.writeInt(e.semilla);
        salida.writeCollection(e.objetivos.size() > MAXIMO ? e.objetivos.subList(0, MAXIMO) : e.objetivos, (b, id) -> b.writeVarInt(id));
        salida.writeByte(e.cierre);
    }, entrada -> new EstadoCelestial(entrada.readVarInt(), entrada.readByte(), Accion.de(entrada.readUnsignedByte()), entrada.readVarLong(),
        entrada.readVec3(), entrada.readFloat(), entrada.readInt(), List.copyOf(entrada.readList(b -> b.readVarInt())), entrada.readUnsignedByte()));
}
