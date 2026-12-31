package moonlight.cielo;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import moonlight.cielo.celestial.Santuario;
import moonlight.cielo.logica.dominio.Acabado;
import moonlight.cielo.logica.dominio.Sitio;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Los acabados del santuario fuera de él. El bloque es el de siempre: el acabado va anotado en la pila mientras se lleva, y en su trozo cuando está
 * puesto. Manda el servidor. Un bloque sin anotar se ve como siempre, también una linterna o una cadena de Minecraft.
 */
public final class Marcas {
    private static final int VERSION = 1;
    private static final Codec<Acabado> ACABADO = Codec.STRING.comapFlatMap(nombre -> {
        var cual = Acabado.de(nombre);
        return cual == null ? DataResult.error(() -> "no existe el acabado " + nombre) : DataResult.success(cual);
    }, cual -> cual.nombre);
    private static final StreamCodec<ByteBuf, Acabado> ACABADO_RED = ByteBufCodecs.idMapper(n -> Acabado.values()[Math.floorMod(n, Acabado.values().length)], Acabado::ordinal);

    private static final DeferredRegister.DataComponents COMPONENTES = DeferredRegister.createDataComponents(net.minecraft.core.registries.Registries.DATA_COMPONENT_TYPE, MoonLightCielo.ID);
    /** En la pila: qué acabado conserva. */
    public static final Supplier<DataComponentType<Acabado>> LLEVA = COMPONENTES.registerComponentType("acabado", b -> b.persistent(ACABADO).networkSynchronized(ACABADO_RED));

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> BOTINES = DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MoonLightCielo.ID);

    static {
        BOTINES.register("acabado", () -> Botin.CODEC);
    }

    /** Un bloque puesto con su acabado. `cara` es hacia dónde mira, en el orden de Minecraft. */
    public record Marca(BlockPos donde, Acabado acabado, int cara) {
        static final Codec<Marca> CODEC = RecordCodecBuilder.create(b -> b.group(
            BlockPos.CODEC.fieldOf("donde").forGetter(Marca::donde),
            ACABADO.fieldOf("acabado").forGetter(Marca::acabado),
            Codec.intRange(2, 5).fieldOf("cara").forGetter(Marca::cara)).apply(b, Marca::new));
        static final StreamCodec<FriendlyByteBuf, Marca> RED = StreamCodec.of((b, m) -> {
            b.writeBlockPos(m.donde);
            b.writeByte(m.acabado.ordinal());
            b.writeByte(m.cara);
        }, b -> new Marca(b.readBlockPos(), Acabado.values()[Math.floorMod(b.readByte(), Acabado.values().length)], Math.clamp(b.readByte(), 2, 5)));

        /** El bloque de ahí todavía es el suyo, o va en camino empujado por un pistón. */
        boolean vale(Level mundo) {
            var hay = mundo.getBlockState(donde);
            if (hay.is(Blocks.MOVING_PISTON) && mundo.getBlockEntity(donde) instanceof PistonMovingBlockEntity va) hay = va.getMovedState();
            return es(hay, acabado);
        }
    }

    /** Lo que se guarda con cada trozo. */
    private record Guardado(int version, List<Marca> marcas) {
        static final Codec<Guardado> CODEC = RecordCodecBuilder.create(b -> b.group(
            Codec.INT.fieldOf("version").forGetter(Guardado::version),
            Marca.CODEC.listOf().fieldOf("marcas").forGetter(Guardado::marcas)).apply(b, Guardado::new));
    }

    static final class Trozo {
        final Map<BlockPos, Marca> marcas = new HashMap<>();
    }

    private static final Supplier<AttachmentType<Trozo>> TROZO = Registro.ADJUNTOS.register("acabados", () -> AttachmentType.builder(() -> new Trozo())
        .serialize(Guardado.CODEC.xmap(datos -> {
            var trozo = new Trozo();
            if (datos.version == VERSION) for (var marca : datos.marcas) trozo.marcas.put(marca.donde, marca);
            return trozo;
        }, trozo -> new Guardado(VERSION, List.copyOf(trozo.marcas.values()))), trozo -> !trozo.marcas.isEmpty()).build());

    private Marcas() {}

    public static void registrar(IEventBus bus) {
        COMPONENTES.register(bus);
        BOTINES.register(bus);
        NeoForge.EVENT_BUS.register(Marcas.class);
    }

    private static boolean es(BlockState estado, Acabado acabado) {
        return BuiltInRegistries.BLOCK.getKey(estado.getBlock()).toString().equals(acabado.bloque);
    }

    // ------------------------------------------------------------- los del santuario

    private static Map<BlockPos, Sitio> originales;

    /** Los 392 lugares del santuario que tienen acabado. Es la misma tabla que usa el dibujo. */
    private static synchronized Map<BlockPos, Sitio> originales() {
        if (originales != null) return originales;
        var hay = new HashMap<BlockPos, Sitio>();
        try (var texto = new BufferedReader(new InputStreamReader(Marcas.class.getResourceAsStream("/assets/moonlight_cielo/dominios.txt"), StandardCharsets.UTF_8))) {
            for (var sitio : Sitio.leer(texto)) if (sitio.zona() == Sitio.Zona.A) hay.put(Santuario.CENTRO.offset(sitio.x(), sitio.y(), sitio.z()), sitio);
        } catch (IOException | NullPointerException problema) {
            com.mojang.logging.LogUtils.getLogger().warn("MoonLight: no se pudo leer la tabla de acabados", problema);
        }
        return originales = Map.copyOf(hay);
    }

    /** El acabado original de ese lugar del santuario, si el bloque sigue siendo el suyo. O nulo. */
    public static Acabado original(BlockPos donde, BlockState estado) {
        var sitio = originales().get(donde);
        if (sitio == null) return null;
        var acabado = Acabado.de(sitio.modelo());
        if (acabado == null || !es(estado, acabado)) return null;
        for (var pide : sitio.estado().entrySet()) {
            var cual = estado.getBlock().getStateDefinition().getProperty(pide.getKey());
            if (cual == null || !estado.getValue(cual).toString().equals(pide.getValue())) return null;
        }
        return acabado;
    }

    // ------------------------------------------------------------- los puestos por la gente

    private static LevelChunk trozo(ServerLevel mundo, BlockPos donde) {
        return mundo.getChunkSource().getChunkNow(donde.getX() >> 4, donde.getZ() >> 4);
    }

    /** Lo que hay anotado ahí, si todavía vale. */
    public static Marca en(ServerLevel mundo, BlockPos donde) {
        var trozo = trozo(mundo, donde);
        if (trozo == null || !trozo.hasData(TROZO)) return null;
        var marca = trozo.getData(TROZO).marcas.get(donde);
        return marca != null && marca.vale(mundo) ? marca : null;
    }

    private static void anotar(ServerLevel mundo, Marca marca) {
        var trozo = trozo(mundo, marca.donde);
        if (trozo == null) return;
        trozo.getData(TROZO).marcas.put(marca.donde, marca);
        trozo.setUnsaved(true);
        mandar(mundo, trozo.getPos(), new Cambio(mundo.dimension(), List.of(marca), List.of()));
    }

    private static Marca borrar(ServerLevel mundo, BlockPos donde) {
        var trozo = trozo(mundo, donde);
        if (trozo == null || !trozo.hasData(TROZO)) return null;
        var marcas = trozo.getData(TROZO).marcas;
        var marca = marcas.remove(donde);
        if (marca == null) return null;
        if (marcas.isEmpty()) trozo.removeData(TROZO);
        trozo.setUnsaved(true);
        mandar(mundo, trozo.getPos(), new Cambio(mundo.dimension(), List.of(), List.of(donde.immutable())));
        return marca;
    }

    /** Lo último que se sacó, por si todavía tiene que caer. Dura un tick: Minecraft saca el bloque antes de preguntar qué suelta. */
    private record Sacada(ResourceKey<Level> mundo, Marca marca) {}

    private static final Map<BlockPos, Sacada> SACADAS = new HashMap<>();
    /** Con qué acabado iba lo que cada persona está por poner, en este mismo tick. */
    private static final Map<UUID, Acabado> EN_MANO = new HashMap<>();

    @SubscribeEvent
    static void tick(ServerTickEvent.Post evento) {
        SACADAS.clear();
        EN_MANO.clear();
    }

    @SubscribeEvent
    static void cerro(ServerStoppedEvent evento) {
        SACADAS.clear();
        EN_MANO.clear();
        MUEVEN.clear();
    }

    /** Aquí todavía se ve la pila: al avisar que se puso el bloque, ya se gastó. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void usa(PlayerInteractEvent.RightClickBlock evento) {
        if (!(evento.getEntity() instanceof ServerPlayer quien)) return;
        var lleva = quien.getItemInHand(evento.getHand()).get(LLEVA.get());
        if (lleva == null) EN_MANO.remove(quien.getUUID());
        else EN_MANO.put(quien.getUUID(), lleva);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void pone(BlockEvent.EntityPlaceEvent evento) {
        if (!(evento.getLevel() instanceof ServerLevel mundo) || mundo.dimension() == Santuario.LLAVE) return;
        var donde = evento.getPos().immutable();
        // Lo que hubiera antes ahí ya no está, aunque sea el mismo bloque.
        borrar(mundo, donde);
        if (!(evento.getEntity() instanceof ServerPlayer quien)) return;
        var lleva = EN_MANO.get(quien.getUUID());
        if (lleva == null || evento instanceof BlockEvent.EntityMultiPlaceEvent || !es(evento.getPlacedBlock(), lleva)) return;
        anotar(mundo, new Marca(donde, lleva, quien.getDirection().getOpposite().get3DDataValue()));
    }

    /** Se avisa cada vez que cambia un bloque: si ya no es el suyo, el acabado se va con él. */
    @SubscribeEvent
    static void cambia(BlockEvent.NeighborNotifyEvent evento) {
        if (!(evento.getLevel() instanceof ServerLevel mundo)) return;
        var trozo = trozo(mundo, evento.getPos());
        if (trozo == null || !trozo.hasData(TROZO)) return;
        var marca = trozo.getData(TROZO).marcas.get(evento.getPos());
        if (marca == null || marca.vale(mundo)) return;
        borrar(mundo, marca.donde);
        SACADAS.put(marca.donde, new Sacada(mundo.dimension(), marca));
    }

    // ------------------------------------------------------------- los pistones

    private record Movida(ResourceKey<Level> mundo, List<Marca> marcas, Direction hacia) {}

    private static final Map<BlockPos, Movida> MUEVEN = new HashMap<>();

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void empuja(PistonEvent.Pre evento) {
        if (!(evento.getLevel() instanceof ServerLevel mundo)) return;
        var arma = evento.getStructureHelper();
        MUEVEN.remove(evento.getPos());
        if (arma == null || !arma.resolve()) return;
        var van = new ArrayList<Marca>();
        for (var donde : arma.getToPush()) if (en(mundo, donde) instanceof Marca marca) van.add(marca);
        if (!van.isEmpty()) MUEVEN.put(evento.getPos().immutable(), new Movida(mundo.dimension(), van, arma.getPushDirection()));
    }

    @SubscribeEvent
    static void empujo(PistonEvent.Post evento) {
        var movida = MUEVEN.remove(evento.getPos());
        if (movida == null || !(evento.getLevel() instanceof ServerLevel mundo) || mundo.dimension() != movida.mundo) return;
        // Primero se sacan todas: una puede ir al lugar que deja otra.
        for (var marca : movida.marcas) borrar(mundo, marca.donde);
        for (var marca : movida.marcas) {
            var nueva = new Marca(marca.donde.relative(movida.hacia), marca.acabado, marca.cara);
            if (nueva.vale(mundo)) anotar(mundo, nueva);
        }
    }

    // ------------------------------------------------------------- lo que cae

    /** Anota el acabado en lo que suelta el bloque. No agrega ni quita nada: si no cae el bloque mismo, no hay qué anotar. */
    private static final class Botin extends LootModifier {
        static final MapCodec<Botin> CODEC = RecordCodecBuilder.mapCodec(b -> codecStart(b).apply(b, Botin::new));

        Botin(LootItemCondition[] condiciones) {
            super(condiciones);
        }

        @Override
        protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> cosas, LootContext contexto) {
            var estado = contexto.getParamOrNull(LootContextParams.BLOCK_STATE);
            var punto = contexto.getParamOrNull(LootContextParams.ORIGIN);
            if (estado == null || punto == null || cosas.isEmpty()) return cosas;
            var donde = BlockPos.containing(punto);
            var mundo = contexto.getLevel();
            Acabado acabado = null;
            if (mundo.dimension() == Santuario.LLAVE) acabado = original(donde, estado);
            else if (SACADAS.get(donde) instanceof Sacada sacada && sacada.mundo == mundo.dimension()) acabado = sacada.marca.acabado;
            else if (en(mundo, donde) instanceof Marca marca) acabado = marca.acabado;
            if (acabado != null && es(estado, acabado)) for (var cosa : cosas) if (cosa.is(estado.getBlock().asItem())) cosa.set(LLEVA.get(), acabado);
            return cosas;
        }

        @Override
        public MapCodec<? extends IGlobalLootModifier> codec() {
            return CODEC;
        }
    }

    // ------------------------------------------------------------- la red

    /** Lo que cambió en un trozo. Al empezar a verlo llega entero. */
    public record Cambio(ResourceKey<Level> mundo, List<Marca> pone, List<BlockPos> saca) implements CustomPacketPayload {
        public static final Type<Cambio> TIPO = new Type<>(MoonLightCielo.id("acabados"));
        static final StreamCodec<FriendlyByteBuf, Cambio> CODEC = StreamCodec.of((b, c) -> {
            b.writeResourceKey(c.mundo);
            b.writeCollection(c.pone, Marca.RED);
            b.writeCollection(c.saca, (bb, p) -> bb.writeBlockPos(p));
        }, b -> new Cambio(b.readResourceKey(net.minecraft.core.registries.Registries.DIMENSION), b.readList(Marca.RED), b.readList(bb -> bb.readBlockPos())));

        @Override
        public Type<Cambio> type() {
            return TIPO;
        }
    }

    private static void mandar(ServerLevel mundo, ChunkPos trozo, Cambio que) {
        for (var quien : mundo.getChunkSource().chunkMap.getPlayers(trozo, false)) if (quien.connection.hasChannel(Cambio.TIPO)) PacketDistributor.sendToPlayer(quien, que);
    }

    @SubscribeEvent
    static void ve(ChunkWatchEvent.Sent evento) {
        var trozo = evento.getChunk();
        if (!trozo.hasData(TROZO) || !evento.getPlayer().connection.hasChannel(Cambio.TIPO)) return;
        // Lo que ya no calza no se manda: pudo cambiarlo algo que no avisó.
        var valen = trozo.getData(TROZO).marcas.values().stream().filter(marca -> marca.vale(evento.getLevel())).toList();
        if (!valen.isEmpty()) PacketDistributor.sendToPlayer(evento.getPlayer(), new Cambio(evento.getLevel().dimension(), valen, List.of()));
    }

    /** Para las pruebas: cuántas hay anotadas en ese trozo. */
    public static int cuantas(ServerLevel mundo, BlockPos donde) {
        var trozo = trozo(mundo, donde);
        return trozo == null || !trozo.hasData(TROZO) ? 0 : trozo.getData(TROZO).marcas.size();
    }
}
