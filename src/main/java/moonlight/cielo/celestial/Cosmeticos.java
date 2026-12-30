package moonlight.cielo.celestial;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Supplier;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Las tres ranuras de adorno, aparte de la armadura: las alas y el halo de Aelyra, y la Corona del Equilibrio. Lo guardado es de la persona, el servidor manda y a los
 * demás se les cuenta qué se ve. No dan nada: ni vuelo, ni defensa.
 */
public record Cosmeticos(ItemStack alas, ItemStack halo, ItemStack corona) {
    public static final int ALAS = 0, HALO = 1, CORONA = 2, CUANTAS = 3;
    public static final Cosmeticos NADA = new Cosmeticos(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
    private static final Codec<Cosmeticos> CODEC = RecordCodecBuilder.create(campos -> campos.group(
        ItemStack.OPTIONAL_CODEC.optionalFieldOf("alas", ItemStack.EMPTY).forGetter(Cosmeticos::alas),
        ItemStack.OPTIONAL_CODEC.optionalFieldOf("halo", ItemStack.EMPTY).forGetter(Cosmeticos::halo),
        ItemStack.OPTIONAL_CODEC.optionalFieldOf("corona", ItemStack.EMPTY).forGetter(Cosmeticos::corona)).apply(campos, Cosmeticos::new));

    /** Se copia al reaparecer: si murió sin `keepInventory`, a esa altura ya está vacío. */
    public static final Supplier<AttachmentType<Cosmeticos>> LLEVA = Registro.ADJUNTOS.register("cosmeticos",
        () -> AttachmentType.builder(() -> NADA).serialize(CODEC).copyOnDeath().build());

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MoonLightCielo.ID);
    public static final DeferredHolder<MenuType<?>, MenuType<Ranuras>> MENU = MENUS.register("cosmeticos", () -> new MenuType<>(Ranuras::new, FeatureFlags.VANILLA_SET));

    static void registrar(IEventBus bus) {
        MENUS.register(bus);
    }

    // ------------------------------------------------------------- lo que lleva cada quien

    public static Cosmeticos de(Player quien) {
        return quien.getData(LLEVA);
    }

    public ItemStack en(int cual) {
        return switch (cual) {
            case ALAS -> alas;
            case HALO -> halo;
            default -> corona;
        };
    }

    private Cosmeticos con(int cual, ItemStack que) {
        return new Cosmeticos(cual == ALAS ? que : alas, cual == HALO ? que : halo, cual == CORONA ? que : corona);
    }

    private static void pone(Player quien, int cual, ItemStack que) {
        quien.setData(LLEVA, de(quien).con(cual, que));
    }

    /** La pone en su ranura, si es de alguna. Para comandos y pruebas: lo que hubiera se pierde. */
    public static boolean vestir(Player quien, ItemStack que) {
        int cual = ranura(que);
        if (cual >= 0) pone(quien, cual, que);
        return cual >= 0;
    }

    /** En qué ranura va ese objeto, o -1. */
    public static int ranura(ItemStack que) {
        return que.is(Reliquias.ALAS.get()) ? ALAS : que.is(Reliquias.HALO.get()) ? HALO : que.is(Reliquias.CORONA.get()) ? CORONA : -1;
    }

    /** Usarlo con la mano lo pone en su ranura, y devuelve a la mano lo que hubiera. */
    static InteractionResultHolder<ItemStack> usar(Level mundo, Player quien, InteractionHand mano) {
        var trae = quien.getItemInHand(mano);
        int cual = ranura(trae);
        if (cual < 0) return InteractionResultHolder.pass(trae);
        var habia = de(quien).en(cual);
        if (ItemStack.isSameItemSameComponents(trae, habia)) return InteractionResultHolder.fail(trae);
        if (!mundo.isClientSide) {
            pone(quien, cual, trae.split(1));
            quien.level().playSound(null, quien.blockPosition(), SoundEvents.ARMOR_EQUIP_ELYTRA.value(), quien.getSoundSource(), 1, 1.2F);
        }
        // No se apilan: si trajo uno, la mano quedó libre para lo que había.
        return InteractionResultHolder.sidedSuccess(mundo.isClientSide ? trae : habia, mundo.isClientSide);
    }

    // ------------------------------------------------------------- la interfaz

    /** Las ranuras como un cofre más: así el servidor cuenta cada objeto igual que en cualquier otro. */
    private record Cofre(Player quien) implements Container {
        @Override
        public int getContainerSize() {
            return CUANTAS;
        }

        @Override
        public boolean isEmpty() {
            return de(quien).alas.isEmpty() && de(quien).halo.isEmpty() && de(quien).corona.isEmpty();
        }

        @Override
        public ItemStack getItem(int cual) {
            return de(quien).en(cual);
        }

        @Override
        public ItemStack removeItem(int cual, int cuantos) {
            var habia = getItem(cual);
            if (habia.isEmpty() || cuantos <= 0) return ItemStack.EMPTY;
            var sale = habia.split(cuantos);
            pone(quien, cual, habia.isEmpty() ? ItemStack.EMPTY : habia);
            return sale;
        }

        @Override
        public ItemStack removeItemNoUpdate(int cual) {
            var habia = getItem(cual);
            pone(quien, cual, ItemStack.EMPTY);
            return habia;
        }

        @Override
        public void setItem(int cual, ItemStack que) {
            pone(quien, cual, que);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {}

        @Override
        public boolean stillValid(Player otro) {
            return otro == quien && quien.isAlive() && !quien.isSpectator();
        }

        @Override
        public boolean canPlaceItem(int cual, ItemStack que) {
            return ranura(que) == cual;
        }

        @Override
        public void clearContent() {
            quien.setData(LLEVA, NADA);
        }
    }

    public static final class Ranuras extends AbstractContainerMenu {
        /** Dónde va cada ranura en la pantalla. */
        public static final int[][] LUGAR = {{98, 40}, {98, 18}, {98, 62}};
        private final Container cofre;

        public Ranuras(int id, Inventory suyo) {
            super(MENU.get(), id);
            cofre = new Cofre(suyo.player);
            for (int n = 0; n < CUANTAS; n++) {
                int cual = n;
                addSlot(new Slot(cofre, n, LUGAR[n][0], LUGAR[n][1]) {
                    @Override
                    public boolean mayPlace(ItemStack que) {
                        return cofre.canPlaceItem(cual, que);
                    }

                    @Override
                    public int getMaxStackSize() {
                        return 1;
                    }
                });
            }
            for (int fila = 0; fila < 3; fila++) for (int n = 0; n < 9; n++) addSlot(new Slot(suyo, n + fila * 9 + 9, 8 + n * 18, 84 + fila * 18));
            for (int n = 0; n < 9; n++) addSlot(new Slot(suyo, n, 8 + n * 18, 142));
        }

        @Override
        public ItemStack quickMoveStack(Player quien, int cual) {
            var ranura = slots.get(cual);
            if (!ranura.hasItem()) return ItemStack.EMPTY;
            var que = ranura.getItem();
            var antes = que.copy();
            int suya = ranura(que);
            boolean paso = cual < CUANTAS ? moveItemStackTo(que, CUANTAS, slots.size(), true) : suya >= 0 && moveItemStackTo(que, suya, suya + 1, false);
            if (!paso) return ItemStack.EMPTY;
            if (que.isEmpty()) ranura.setByPlayer(ItemStack.EMPTY);
            else ranura.setChanged();
            if (que.getCount() == antes.getCount()) return ItemStack.EMPTY;
            ranura.onTake(quien, que);
            return antes;
        }

        @Override
        public boolean stillValid(Player quien) {
            return cofre.stillValid(quien);
        }
    }

    /** Pide abrirla: con el botón del inventario o con la tecla. */
    public record Abrir() implements CustomPacketPayload {
        public static final Type<Abrir> TIPO = new Type<>(MoonLightCielo.id("abrir_cosmeticos"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Abrir> CODEC = StreamCodec.unit(new Abrir());

        @Override
        public Type<Abrir> type() {
            return TIPO;
        }
    }

    public static void abrir(Player quien) {
        if (!quien.isAlive() || quien.isSpectator()) return;
        quien.openMenu(new SimpleMenuProvider((id, suyo, el) -> new Ranuras(id, suyo), Component.translatable("menu.moonlight_cielo.cosmeticos")));
    }

    // ------------------------------------------------------------- contarlo a los demás

    /** Lo que lleva puesto esa persona, para quien la tiene a la vista y para ella misma. */
    public record Aviso(int quien, ItemStack alas, ItemStack halo, ItemStack corona) implements CustomPacketPayload {
        public static final Type<Aviso> TIPO = new Type<>(MoonLightCielo.id("cosmeticos"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Aviso> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Aviso::quien,
            ItemStack.OPTIONAL_STREAM_CODEC, Aviso::alas, ItemStack.OPTIONAL_STREAM_CODEC, Aviso::halo,
            ItemStack.OPTIONAL_STREAM_CODEC, Aviso::corona, Aviso::new);

        @Override
        public Type<Aviso> type() {
            return TIPO;
        }
    }

    /** En el juego de quien lo recibe. */
    public static void recibir(Aviso dato, Player yo) {
        if (yo.level().getEntity(dato.quien) instanceof Player quien) quien.setData(LLEVA, new Cosmeticos(dato.alas, dato.halo, dato.corona));
    }

    public static Aviso aviso(Player quien) {
        return new Aviso(quien.getId(), de(quien).alas.copy(), de(quien).halo.copy(), de(quien).corona.copy());
    }

    private static void manda(ServerPlayer aQuien, Player deQuien) {
        if (aQuien.connection != null && aQuien.connection.hasChannel(Aviso.TIPO)) PacketDistributor.sendToPlayer(aQuien, aviso(deQuien));
    }

    /** Lo último que se contó de cada quien. No se guarda. */
    private static final java.util.Map<ServerPlayer, Cosmeticos> CONTADO = new java.util.WeakHashMap<>();

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer quien)) return;
        mudar(quien, EquipmentSlot.CHEST);
        mudar(quien, EquipmentSlot.HEAD);
        var lleva = de(quien);
        var antes = CONTADO.getOrDefault(quien, NADA);
        if (ItemStack.matches(antes.alas, lleva.alas) && ItemStack.matches(antes.halo, lleva.halo) && ItemStack.matches(antes.corona, lleva.corona)) return;
        CONTADO.put(quien, new Cosmeticos(lleva.alas.copy(), lleva.halo.copy(), lleva.corona.copy()));
        manda(quien, quien);
        for (var otro : quien.serverLevel().players()) if (otro != quien && quien.serverLevel().getChunkSource().chunkMap.getPlayers(quien.chunkPosition(), false).contains(otro)) manda(otro, quien);
    }

    /** Antes las alas iban en la pechera, y el halo y la corona en el casco: quien los traiga ahí los encuentra en su ranura, o en el inventario si está ocupada. */
    private static void mudar(ServerPlayer quien, EquipmentSlot de) {
        var que = quien.getItemBySlot(de);
        int cual = ranura(que);
        if (cual < 0) return;
        quien.setItemSlot(de, ItemStack.EMPTY);
        if (de(quien).en(cual).isEmpty()) pone(quien, cual, que);
        else quien.getInventory().placeItemBackInInventory(que);
    }

    @SubscribeEvent
    static void ve(PlayerEvent.StartTracking evento) {
        if (evento.getEntity() instanceof ServerPlayer quien && evento.getTarget() instanceof Player otro) manda(quien, otro);
    }

    @SubscribeEvent
    static void entra(PlayerEvent.PlayerLoggedInEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer quien) manda(quien, quien);
    }

    @SubscribeEvent
    static void renace(PlayerEvent.PlayerRespawnEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer quien) manda(quien, quien);
    }

    @SubscribeEvent
    static void viaja(PlayerEvent.PlayerChangedDimensionEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer quien) manda(quien, quien);
    }

    // ------------------------------------------------------------- al morir

    /** Caen con todo lo demás, y con las mismas reglas. Va primero: después el santuario, o una tumba de otro mod, junta lo que haya caído. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void solto(LivingDropsEvent evento) {
        if (!(evento.getEntity() instanceof ServerPlayer quien) || quien.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        var lleva = de(quien);
        quien.setData(LLEVA, NADA);
        for (int n = 0; n < CUANTAS; n++) {
            var que = lleva.en(n);
            // Con la maldición de desaparición se pierden, como cualquier pieza.
            if (que.isEmpty() || EnchantmentHelper.has(que, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) continue;
            var cae = new ItemEntity(quien.level(), quien.getX(), quien.getEyeY() - 0.3, quien.getZ(), que);
            cae.setPickUpDelay(40);
            evento.getDrops().add(cae);
        }
    }
}
