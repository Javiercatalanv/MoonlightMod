package moonlight.cielo.celestial;

import java.util.List;
import java.util.UUID;
import moonlight.cielo.logica.celestial.UltimaOrden;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Todo lo que hace falta para dibujar la fase IV y el desenlace. Cambia pocas veces: cuando empieza un acto o se rompe un sello.
 *
 * @param acto     en qué parte va
 * @param inicio   tick del mundo en que empezó ese acto
 * @param eclipse  tick del mundo en que empezó el eclipse
 * @param rotos    qué sellos ya se rompieron, un bit por obelisco
 * @param cuando   en qué tick del mundo se rompió cada uno
 * @param limite   tick del mundo en que cae la supernova, o cero
 * @param teje     tick del mundo en que empezó a tejerse la barrera, o cero
 * @param portador quien lleva la corona, o nulo
 */
public record UltimaEscena(Acto acto, long inicio, long eclipse, int rotos, List<Long> cuando, long limite, long teje, UUID portador) {
    public enum Acto {
        ECLIPSE, SELLOS, VUELVE, SUPERNOVA, AGOTADA, CAIDA, PROMESA, DESPEDIDA, EQUILIBRIO;

        /** Si la pelea ya se ganó y esto es solo para mirar. */
        public boolean desenlace() {
            return ordinal() >= PROMESA.ordinal();
        }
    }

    static final UltimaEscena NUEVA = new UltimaEscena(Acto.ECLIPSE, 0, 0, 0, List.of(0L, 0L, 0L, 0L), 0, 0, null);

    public static final StreamCodec<RegistryFriendlyByteBuf, UltimaEscena> CODEC = StreamCodec.of((salida, e) -> {
        salida.writeByte(e.acto.ordinal());
        salida.writeVarLong(e.inicio);
        salida.writeVarLong(e.eclipse);
        salida.writeByte(e.rotos);
        for (int n = 0; n < UltimaOrden.SELLOS; n++) salida.writeVarLong(e.cuando.get(n));
        salida.writeVarLong(e.limite);
        salida.writeVarLong(e.teje);
        salida.writeNullable(e.portador, (b, id) -> b.writeUUID(id));
    }, entrada -> {
        var actos = Acto.values();
        var acto = actos[Math.min(entrada.readUnsignedByte(), actos.length - 1)];
        long inicio = entrada.readVarLong(), eclipse = entrada.readVarLong();
        int rotos = entrada.readByte();
        var cuando = new Long[UltimaOrden.SELLOS];
        for (int n = 0; n < cuando.length; n++) cuando[n] = entrada.readVarLong();
        return new UltimaEscena(acto, inicio, eclipse, rotos, List.of(cuando), entrada.readVarLong(), entrada.readVarLong(), entrada.readNullable(b -> b.readUUID()));
    });

    UltimaEscena pasa(Acto a, long ahora, long limite, long teje) {
        return new UltimaEscena(a, ahora, eclipse, rotos, cuando, limite, teje, portador);
    }

    UltimaEscena rompe(int cual, long ahora) {
        var nuevos = new java.util.ArrayList<>(cuando);
        nuevos.set(cual, ahora);
        return new UltimaEscena(acto, inicio, eclipse, rotos | 1 << cual, List.copyOf(nuevos), limite, teje, portador);
    }

    public boolean roto(int cual) {
        return (rotos >> cual & 1) != 0;
    }

    public boolean barrera() {
        return teje != 0;
    }
}
