package moonlight.cielo;

import java.util.HashMap;
import java.util.Map;
import moonlight.cielo.logica.dominio.Despertar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * En qué está cada trono, con el reloj del servidor: de aquí sale cuándo aparece el jefe y qué se ve en cada juego. No se guarda. Un cierre a
 * mitad del despertar lo cancela, y como todavía no se cobró nada, no hay nada que devolver.
 */
public final class Tronos {
    /** `LLAMA` es la de Aelyra. La de Vaelkor sale de su bloque, que ya recuerda si lo vencieron. */
    public enum Estado { CALMA, OCUPADO, DESPIERTA, LLAMA }

    /** `desde` es la hora del mundo en que empezó a estar así. */
    public record Aviso(BlockPos trono, Estado estado, long desde) implements CustomPacketPayload {
        public static final Type<Aviso> TIPO = new Type<>(MoonLightCielo.id("trono"));
        static final StreamCodec<FriendlyByteBuf, Aviso> CODEC = StreamCodec.of((b, a) -> {
            b.writeBlockPos(a.trono);
            b.writeEnum(a.estado);
            b.writeLong(a.desde);
        }, b -> new Aviso(b.readBlockPos(), b.readEnum(Estado.class), b.readLong()));

        @Override
        public Type<Aviso> type() {
            return TIPO;
        }
    }

    private static final Map<GlobalPos, Aviso> VAN = new HashMap<>();

    private Tronos() {}

    /** Avisa solo si cambia. */
    public static void poner(ServerLevel mundo, BlockPos trono, Estado estado) {
        if (de(mundo, trono) == estado) return;
        var clave = GlobalPos.of(mundo.dimension(), trono.immutable());
        var aviso = new Aviso(clave.pos(), estado, mundo.getGameTime());
        if (estado == Estado.CALMA) VAN.remove(clave);
        else VAN.put(clave, aviso);
        for (var quien : mundo.players()) manda(quien, aviso);
    }

    public static Estado de(ServerLevel mundo, BlockPos trono) {
        var hay = VAN.get(GlobalPos.of(mundo.dimension(), trono));
        return hay == null ? Estado.CALMA : hay.estado;
    }

    public static boolean despierta(ServerLevel mundo, BlockPos trono) {
        return de(mundo, trono) == Estado.DESPIERTA;
    }

    /** Si ya pasaron los tres segundos y le toca aparecer. */
    public static boolean listo(ServerLevel mundo, BlockPos trono) {
        return despierta(mundo, trono) && mundo.getGameTime() - VAN.get(GlobalPos.of(mundo.dimension(), trono)).desde >= Despertar.DURA;
    }

    private static void manda(ServerPlayer quien, Aviso que) {
        if (quien.connection != null && quien.connection.hasChannel(Aviso.TIPO)) PacketDistributor.sendToPlayer(quien, que);
    }

    /** Quien llega tarde lo recibe junto con el trozo del trono, y lo ve en el mismo punto que los demás. */
    @SubscribeEvent
    static void llega(ChunkWatchEvent.Sent evento) {
        if (VAN.isEmpty()) return;
        var donde = evento.getLevel().dimension();
        VAN.forEach((cual, aviso) -> {
            if (cual.dimension().equals(donde) && new ChunkPos(cual.pos()).equals(evento.getPos())) manda(evento.getPlayer(), aviso);
        });
    }

    @SubscribeEvent
    static void cerro(ServerStoppedEvent evento) {
        VAN.clear();
    }
}
