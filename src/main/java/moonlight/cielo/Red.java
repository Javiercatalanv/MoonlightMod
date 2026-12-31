package moonlight.cielo;

import java.util.List;
import moonlight.cielo.celestial.Juramento;
import moonlight.cielo.cliente.CieloCliente;
import moonlight.cielo.cliente.HiloCliente;
import moonlight.cielo.cliente.MeteoritosCliente;
import moonlight.cielo.cliente.Pantallas;
import moonlight.cielo.logica.Constelacion;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Lo que se dicen el servidor y los juegos. */
public final class Red {
    private static final StreamCodec<io.netty.buffer.ByteBuf, List<Integer>> ESTRELLAS =
        ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(Constelacion.MAXIMO));

    /** En qué noche va el cometa. */
    public record Estado(int noche, int largo) implements CustomPacketPayload {
        public static final Type<Estado> TIPO = new Type<>(MoonLightCielo.id("estado"));
        static final StreamCodec<RegistryFriendlyByteBuf, Estado> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Estado::noche, ByteBufCodecs.VAR_INT, Estado::largo, Estado::new);

        @Override
        public Type<Estado> type() {
            return TIPO;
        }
    }

    /** Los dibujos de todos. */
    public record Cielo(List<List<Integer>> dibujos) implements CustomPacketPayload {
        public static final Type<Cielo> TIPO = new Type<>(MoonLightCielo.id("cielo"));
        static final StreamCodec<RegistryFriendlyByteBuf, Cielo> CODEC = StreamCodec.composite(
            ESTRELLAS.apply(ByteBufCodecs.list(64)), Cielo::dibujos, Cielo::new);

        @Override
        public Type<Cielo> type() {
            return TIPO;
        }
    }

    /** Abre el observatorio. `nueva` es la recién descubierta, o -1. */
    public record Mirar(int vistas, int activa, int nueva, List<Integer> dibujo) implements CustomPacketPayload {
        public static final Type<Mirar> TIPO = new Type<>(MoonLightCielo.id("mirar"));
        static final StreamCodec<RegistryFriendlyByteBuf, Mirar> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Mirar::vistas, ByteBufCodecs.VAR_INT, Mirar::activa, ByteBufCodecs.VAR_INT, Mirar::nueva,
            ESTRELLAS, Mirar::dibujo, Mirar::new);

        @Override
        public Type<Mirar> type() {
            return TIPO;
        }
    }

    /** Elige una constelación, o -1 para ninguna. */
    public record Elegir(int cual) implements CustomPacketPayload {
        public static final Type<Elegir> TIPO = new Type<>(MoonLightCielo.id("elegir"));
        static final StreamCodec<RegistryFriendlyByteBuf, Elegir> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, Elegir::cual, Elegir::new);

        @Override
        public Type<Elegir> type() {
            return TIPO;
        }
    }

    /** Guarda el dibujo propio. Vacío, lo borra. */
    public record Dibujar(List<Integer> dibujo) implements CustomPacketPayload {
        public static final Type<Dibujar> TIPO = new Type<>(MoonLightCielo.id("dibujar"));
        static final StreamCodec<RegistryFriendlyByteBuf, Dibujar> CODEC =
            StreamCodec.composite(ESTRELLAS, Dibujar::dibujo, Dibujar::new);

        @Override
        public Type<Dibujar> type() {
            return TIPO;
        }
    }

    /** Dónde está la otra punta del hilo. */
    public record Hilo(int quien, double x, double y, double z) implements CustomPacketPayload {
        public static final Type<Hilo> TIPO = new Type<>(MoonLightCielo.id("hilo"));
        static final StreamCodec<RegistryFriendlyByteBuf, Hilo> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Hilo::quien, ByteBufCodecs.DOUBLE, Hilo::x, ByteBufCodecs.DOUBLE, Hilo::y, ByteBufCodecs.DOUBLE, Hilo::z,
            Hilo::new);

        @Override
        public Type<Hilo> type() {
            return TIPO;
        }
    }

    /** Abre el libro MoonLight, con tantas hojas agregadas y según si ya conoce el santuario. */
    public record Leer(int hojas, boolean santuario, boolean vencio, int gemas, int relatos) implements CustomPacketPayload {
        public static final Type<Leer> TIPO = new Type<>(MoonLightCielo.id("leer"));
        static final StreamCodec<RegistryFriendlyByteBuf, Leer> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Leer::hojas, ByteBufCodecs.BOOL, Leer::santuario, ByteBufCodecs.BOOL, Leer::vencio, ByteBufCodecs.VAR_INT, Leer::gemas, ByteBufCodecs.VAR_INT, Leer::relatos, Leer::new);

        @Override
        public Type<Leer> type() {
            return TIPO;
        }
    }

    /** Leyó una de las dieciséis gemas en el libro. */
    public record Gema(int cual) implements CustomPacketPayload {
        public static final Type<Gema> TIPO = new Type<>(MoonLightCielo.id("gema"));
        static final StreamCodec<RegistryFriendlyByteBuf, Gema> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Gema::cual, Gema::new);

        @Override
        public Type<Gema> type() {
            return TIPO;
        }
    }

    /** Estado visual temporal de un fragmento. El servidor conserva toda la lógica real. */
    public record Caer(int id, int x, int y, int z, int quedan, int fase) implements CustomPacketPayload {
        public static final Type<Caer> TIPO = new Type<>(MoonLightCielo.id("caer"));
        static final StreamCodec<RegistryFriendlyByteBuf, Caer> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Caer::id, ByteBufCodecs.VAR_INT, Caer::x,
            ByteBufCodecs.VAR_INT, Caer::y, ByteBufCodecs.VAR_INT, Caer::z,
            ByteBufCodecs.VAR_INT, Caer::quedan, ByteBufCodecs.VAR_INT, Caer::fase, Caer::new);
        @Override
        public Type<Caer> type() { return TIPO; }
    }

    private Red() {}

    static void registrar(RegisterPayloadHandlersEvent evento) {
        // Subir este número cuando cambie algún mensaje: así avisa que hay que actualizar el mod.
        var red = evento.registrar("13");
        red.playToServer(Juramento.Orden.ID, Juramento.Orden.CODEC, (dato, contexto) -> {
            if (contexto.player() instanceof ServerPlayer quien) Juramento.intentar(quien, dato.poder());
        });
        red.playToClient(Juramento.Vista.ID, Juramento.Vista.CODEC, (dato, contexto) -> moonlight.cielo.cliente.celestial.EclipseVisual.recibir(dato));
        red.playToClient(Dominios.Aviso.TIPO, Dominios.Aviso.CODEC, (dato, contexto) -> moonlight.cielo.cliente.dominio.Acabados.recibir(dato));
        red.playToClient(Marcas.Cambio.TIPO, Marcas.Cambio.CODEC, (dato, contexto) -> moonlight.cielo.cliente.dominio.Construidos.recibir(dato));
        red.playToClient(Tronos.Aviso.TIPO, Tronos.Aviso.CODEC, (dato, contexto) -> moonlight.cielo.cliente.dominio.DibujoTronos.recibir(dato));
        red.playToClient(Estado.TIPO, Estado.CODEC, (dato, contexto) -> CieloCliente.estado(dato));
        red.playToClient(Cielo.TIPO, Cielo.CODEC, (dato, contexto) -> CieloCliente.cielo(dato));
        red.playToClient(Mirar.TIPO, Mirar.CODEC, (dato, contexto) -> Pantallas.abrir(dato));
        red.playToClient(Leer.TIPO, Leer.CODEC, (dato, contexto) -> Pantallas.leer(dato));
        red.playToClient(Caer.TIPO, Caer.CODEC, (dato, contexto) -> MeteoritosCliente.recibir(dato));
        red.playToClient(Hilo.TIPO, Hilo.CODEC, (dato, contexto) -> HiloCliente.recibir(dato));
        red.playToClient(moonlight.cielo.celestial.Visita.Aviso.TIPO, moonlight.cielo.celestial.Visita.Aviso.CODEC, (dato, contexto) -> moonlight.cielo.cliente.celestial.DibujoVisita.recibir(dato));
        red.playToClient(moonlight.cielo.celestial.Cosmeticos.Aviso.TIPO, moonlight.cielo.celestial.Cosmeticos.Aviso.CODEC, (dato, contexto) -> moonlight.cielo.celestial.Cosmeticos.recibir(dato, contexto.player()));
        red.playToServer(moonlight.cielo.celestial.Cosmeticos.Abrir.TIPO, moonlight.cielo.celestial.Cosmeticos.Abrir.CODEC, (dato, contexto) -> moonlight.cielo.celestial.Cosmeticos.abrir(contexto.player()));
        red.playToServer(Gema.TIPO, Gema.CODEC, (dato, contexto) -> {
            if (contexto.player() instanceof net.minecraft.server.level.ServerPlayer quien) moonlight.cielo.libro.Libro.leyo(quien, dato.cual);
        });
        red.playToServer(Elegir.TIPO, Elegir.CODEC, (dato, contexto) -> {
            if (contexto.player() instanceof ServerPlayer jugador) Observatorio.elegir(jugador, dato.cual());
        });
        red.playToServer(Dibujar.TIPO, Dibujar.CODEC, (dato, contexto) -> {
            if (contexto.player() instanceof ServerPlayer jugador) Observatorio.dibujar(jugador, dato.dibujo());
        });
    }
}
