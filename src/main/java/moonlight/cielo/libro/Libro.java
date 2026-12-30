package moonlight.cielo.libro;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.function.Supplier;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Red;
import moonlight.cielo.Registro;
import moonlight.cielo.castillo.CastilloPieza;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.celestial.Acceso;
import moonlight.cielo.mar.Mar;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/** El libro MoonLight, sus hojas y el atril de los castillos. */
public final class Libro {
    /** A cuántos bloques del atril se aprende lo que otro agrega. */
    private static final double JUNTO = 12;

    public static final DeferredItem<Item> LIBRO = Registro.OBJETOS.registerItem("libro_moonlight", DelLibro::new,
        new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> HOJA = Registro.OBJETOS.registerItem("hoja_lunar", DeLaHoja::new,
        new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredBlock<AtrilBloque> ATRIL = Registro.BLOQUES.registerBlock("atril_lunar", AtrilBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).noLootTable().noOcclusion().strength(-1F, 3_600_000F)
            .sound(SoundType.LODESTONE).pushReaction(PushReaction.BLOCK).lightLevel(estado -> 10));
    public static final DeferredItem<BlockItem> ATRIL_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(ATRIL);

    /** Cuántas hojas ha agregado cada persona. */
    public static final Supplier<AttachmentType<Integer>> HOJAS = Registro.ADJUNTOS.register("hojas_libro",
        () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());
    /** Si ya recibió su primer libro. */
    public static final Supplier<AttachmentType<Boolean>> RECIBIDO = Registro.ADJUNTOS.register("libro_recibido",
        () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    /** Si ya entró alguna vez al Santuario Celestial: abre el capítulo de las gemas. */
    public static final Supplier<AttachmentType<Boolean>> SANTUARIO = Registro.ADJUNTOS.register("santuario_visto",
        () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    /** Cuáles de las dieciséis promesas y respuestas ha leído, un bit por gema. */
    public static final Supplier<AttachmentType<Integer>> GEMAS = Registro.ADJUNTOS.register("gemas_leidas",
        () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());
    public static final int CUANTAS_GEMAS = 16;

    private Libro() {}

    /** Leyó una gema. Lo dice su juego, y aquí se mira si puede: tiene que haber vencido y llevar el libro. */
    public static void leyo(ServerPlayer jugador, int cual) {
        if (cual < 0 || cual >= CUANTAS_GEMAS || Acceso.victorias(jugador.server, jugador.getUUID()) == 0 || !lleva(jugador, LIBRO.get())) return;
        int van = jugador.getData(GEMAS) | 1 << cual;
        jugador.setData(GEMAS, van);
        if (van == (1 << CUANTAS_GEMAS) - 1) Acceso.cieloCompartido(jugador);
    }

    /** Al entrar al santuario. Solo avisa la primera vez. */
    public static void conocerSantuario(ServerPlayer jugador) {
        if (jugador.getData(SANTUARIO)) return;
        jugador.setData(SANTUARIO, true);
        jugador.displayClientMessage(texto("libro_capitulo", Component.translatable(Entrada.GEMAS_LUNARES.clave())), false);
    }

    /** Obliga a cargar esta clase antes de que se cierren los registros. */
    public static void registrar() {}

    static final class DelLibro extends Item {
        DelLibro(Properties propiedades) {
            super(propiedades);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level mundo, Player quien, InteractionHand mano) {
            if (quien instanceof ServerPlayer jugador) {
                boolean vencio = Acceso.victorias(jugador.server, jugador.getUUID()) > 0;
                PacketDistributor.sendToPlayer(jugador, new Red.Leer(jugador.getData(HOJAS), jugador.getData(SANTUARIO), vencio, jugador.getData(GEMAS), vencio && moonlight.cielo.celestial.Juramento.ultimoPliego(jugador)));
            }
            return InteractionResultHolder.sidedSuccess(quien.getItemInHand(mano), mundo.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack objeto, TooltipContext contexto, List<Component> dice, TooltipFlag como) {
            dice.add(Component.translatable("detalle.moonlight_cielo.libro").withStyle(ChatFormatting.GRAY));
        }
    }

    static final class DeLaHoja extends Item {
        DeLaHoja(Properties propiedades) {
            super(propiedades);
        }

        @Override
        public void appendHoverText(ItemStack objeto, TooltipContext contexto, List<Component> dice, TooltipFlag como) {
            dice.add(Component.translatable("detalle.moonlight_cielo.hoja").withStyle(ChatFormatting.GRAY));
        }
    }

    private static Component texto(String cual, Object... datos) {
        return Component.translatable("mensaje.moonlight_cielo." + cual, datos).withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    private static boolean lleva(Player quien, Item que) {
        return quien.getInventory().contains(objeto -> objeto.is(que));
    }

    /** Agrega una hoja al libro. Aprenden también los que estén cerca, cada uno su capítulo siguiente. */
    public static void agregar(ServerPlayer jugador, BlockPos atril) {
        var mundo = jugador.serverLevel();
        if (!lleva(jugador, LIBRO.get())) {
            dar(jugador);
            jugador.displayClientMessage(texto("atril_devuelve"), true);
            mundo.playSound(null, atril, SoundEvents.BOOK_PUT, SoundSource.BLOCKS, 1.5F, 0.8F);
            return;
        }
        int lleva = jugador.getData(HOJAS);
        var cerca = mundo.getPlayers(p -> !p.isSpectator() && p.position().closerThan(Vec3.atCenterOf(atril), JUNTO) && p.getData(HOJAS) < Entrada.HOJAS);
        if (cerca.isEmpty()) {
            jugador.displayClientMessage(texto("atril_completo"), true);
            return;
        }
        if (!lleva(jugador, HOJA.get())) {
            jugador.displayClientMessage(texto("atril_faltan", lleva, Entrada.HOJAS), true);
            return;
        }
        jugador.getInventory().clearOrCountMatchingItems(objeto -> objeto.is(HOJA.get()), 1, jugador.inventoryMenu.getCraftSlots());
        for (var persona : cerca) {
            int nueva = persona.getData(HOJAS);
            persona.setData(HOJAS, nueva + 1);
            persona.displayClientMessage(texto("atril_nueva", Component.translatable(Entrada.deHoja(nueva).clave()), nueva + 1, Entrada.HOJAS), true);
            if (nueva + 1 == Entrada.HOJAS) completar(persona);
        }
        mundo.playSound(null, atril, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 2F, 0.8F);
        mundo.playSound(null, atril, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1F, 1.3F);
        mundo.sendParticles(ParticleTypes.ENCHANT, atril.getX() + 0.5, atril.getY() + 2, atril.getZ() + 0.5, 60, 0.6, 0.6, 0.6, 0.8);
        mundo.sendParticles(ParticleTypes.END_ROD, atril.getX() + 0.5, atril.getY() + 1.1, atril.getZ() + 0.5, 14, 0.2, 0.1, 0.2, 0.04);
    }

    private static void completar(ServerPlayer persona) {
        var logro = persona.server.getAdvancements().get(MoonLightCielo.id("libro"));
        if (logro != null) persona.getAdvancements().award(logro, "completo");
    }

    private static void dar(ServerPlayer jugador) {
        var libro = LIBRO.get().getDefaultInstance();
        if (!jugador.getInventory().add(libro)) jugador.drop(libro, false);
    }

    /** Uno por persona, la primera vez que entra con el mod. */
    @SubscribeEvent
    static void entrar(PlayerEvent.PlayerLoggedInEvent evento) {
        if (!(evento.getEntity() instanceof ServerPlayer jugador) || jugador.getData(RECIBIDO)) return;
        jugador.setData(RECIBIDO, true);
        dar(jugador);
    }

    /** A los castillos de versiones anteriores se les pone lo que les falta cuando alguien entra. */
    @SubscribeEvent
    static void visitar(PlayerTickEvent.Post evento) {
        if (evento.getEntity().tickCount % 100 != 0 || !(evento.getEntity().level() instanceof ServerLevel mundo) || mundo.dimension() != Mar.LLAVE) return;
        var inicio = mundo.structureManager().getStructureWithPieceAt(evento.getEntity().blockPosition(), Castillos.EN_MAPAS);
        if (inicio.isValid() && inicio.getPieces().getFirst() instanceof CastilloPieza pieza) pieza.ponerAlDia(mundo);
    }
}
