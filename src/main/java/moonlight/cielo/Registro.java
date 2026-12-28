package moonlight.cielo;

import com.mojang.serialization.Codec;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.celestial.Celestial;
import moonlight.cielo.criatura.Criaturas;
import moonlight.cielo.libro.Libro;
import moonlight.cielo.mar.Mar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Todo lo que el mod agrega al juego. Un nombre publicado no se cambia nunca. */
public final class Registro {
    public static final DeferredRegister.Blocks BLOQUES = DeferredRegister.createBlocks(MoonLightCielo.ID);
    public static final DeferredRegister.Items OBJETOS = DeferredRegister.createItems(MoonLightCielo.ID);
    private static final DeferredRegister<ArmorMaterial> MATERIALES =
        DeferredRegister.create(Registries.ARMOR_MATERIAL, MoonLightCielo.ID);
    private static final DeferredRegister<CreativeModeTab> PESTANAS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MoonLightCielo.ID);
    public static final DeferredRegister<AttachmentType<?>> ADJUNTOS =
        DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MoonLightCielo.ID);

    private static final DeferredRegister.DataComponents DATOS =
        DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MoonLightCielo.ID);

    /** De qué cometa vino un fragmento: 1 el primero que cayó en el mundo. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> COMETA =
        DATOS.registerComponentType("cometa", b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredBlock<Block> ROCA_COMETA = BLOQUES.registerSimpleBlock("roca_cometa",
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).requiresCorrectToolForDrops().strength(2.5F, 6F)
            .sound(SoundType.DEEPSLATE));
    public static final DeferredBlock<Block> MINERAL_COMETA = BLOQUES.registerSimpleBlock("mineral_cometa",
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).requiresCorrectToolForDrops().strength(4F, 6F)
            .sound(SoundType.DEEPSLATE).lightLevel(estado -> 7));
    public static final DeferredBlock<Block> BLOQUE_LUNAR = BLOQUES.registerSimpleBlock("bloque_lunar",
        BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).requiresCorrectToolForDrops().strength(5F, 6F)
            .sound(SoundType.METAL).lightLevel(estado -> 10));
    public static final DeferredBlock<CristalBloque> CRISTAL_COMETA = BLOQUES.registerBlock("cristal_cometa", CristalBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).noCollission().noOcclusion().strength(1F)
            .sound(SoundType.AMETHYST_CLUSTER).randomTicks().pushReaction(PushReaction.DESTROY)
            .lightLevel(estado -> 5 + 3 * estado.getValue(CristalBloque.EDAD)));
    public static final DeferredBlock<FlowerBlock> FLOR_LUNAR = BLOQUES.registerBlock("flor_lunar",
        p -> new FlowerBlock(MobEffects.NIGHT_VISION, 8F, p),
        BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
            .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY).lightLevel(estado -> 9));
    public static final DeferredBlock<TelescopioBloque> TELESCOPIO = BLOQUES.registerBlock("telescopio", TelescopioBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noOcclusion().strength(2.5F).sound(SoundType.COPPER));

    public static final DeferredBlock<VigiaBloque> VIGIA = BLOQUES.registerBlock("vigia_estelar", VigiaBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops().noOcclusion().strength(4F, 1200F)
            .sound(SoundType.COPPER).lightLevel(estado -> estado.getValue(VigiaBloque.CARGA) == 0 ? 0 : 6 + estado.getValue(VigiaBloque.CARGA)));

    public static final DeferredItem<BlockItem> ROCA_COMETA_OBJETO = OBJETOS.registerSimpleBlockItem(ROCA_COMETA);
    public static final DeferredItem<BlockItem> MINERAL_COMETA_OBJETO = OBJETOS.registerSimpleBlockItem(MINERAL_COMETA);
    public static final DeferredItem<BlockItem> BLOQUE_LUNAR_OBJETO = OBJETOS.registerSimpleBlockItem(BLOQUE_LUNAR);
    public static final DeferredItem<BlockItem> CRISTAL_COMETA_OBJETO = OBJETOS.registerSimpleBlockItem(CRISTAL_COMETA);
    public static final DeferredItem<BlockItem> FLOR_LUNAR_OBJETO = OBJETOS.registerSimpleBlockItem(FLOR_LUNAR);
    public static final DeferredItem<BlockItem> TELESCOPIO_OBJETO = OBJETOS.registerSimpleBlockItem(TELESCOPIO);

    public static final DeferredItem<BlockItem> VIGIA_OBJETO = OBJETOS.registerSimpleBlockItem(VIGIA);

    public static final DeferredItem<Item> FRAGMENTO_COMETA =
        OBJETOS.registerSimpleItem("fragmento_cometa", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> ESQUIRLA_CRISTAL = OBJETOS.registerSimpleItem("esquirla_cristal");
    public static final DeferredItem<Item> LINGOTE_LUNAR = OBJETOS.registerSimpleItem("lingote_lunar");
    public static final DeferredItem<HiloRojo> HILO_ROJO =
        OBJETOS.registerItem("hilo_rojo", HiloRojo::new, new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

    /** Entre el diamante y la netherita: con luna llena se acerca a esta última. */
    private static final Tier LUNAR = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1700, 8.2F, 3.2F, 18,
        () -> Ingredient.of(LINGOTE_LUNAR.get()));

    public static final DeferredItem<SwordItem> ESPADA_LUNAR = OBJETOS.registerItem("espada_lunar",
        p -> new SwordItem(LUNAR, p.attributes(SwordItem.createAttributes(LUNAR, 3, -2.4F))));
    public static final DeferredItem<PickaxeItem> PICO_LUNAR = OBJETOS.registerItem("pico_lunar",
        p -> new PickaxeItem(LUNAR, p.attributes(PickaxeItem.createAttributes(LUNAR, 1F, -2.8F))));
    public static final DeferredItem<AxeItem> HACHA_LUNAR = OBJETOS.registerItem("hacha_lunar",
        p -> new AxeItem(LUNAR, p.attributes(AxeItem.createAttributes(LUNAR, 5F, -3F))));
    public static final DeferredItem<ShovelItem> PALA_LUNAR = OBJETOS.registerItem("pala_lunar",
        p -> new ShovelItem(LUNAR, p.attributes(ShovelItem.createAttributes(LUNAR, 1.5F, -3F))));
    public static final DeferredItem<HoeItem> AZADA_LUNAR = OBJETOS.registerItem("azada_lunar",
        p -> new HoeItem(LUNAR, p.attributes(HoeItem.createAttributes(LUNAR, -3F, 0F))));

    public static final Holder<ArmorMaterial> ARMADURA = MATERIALES.register("lunar", () -> new ArmorMaterial(
        new EnumMap<>(Map.of(ArmorItem.Type.BOOTS, 3, ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.CHESTPLATE, 8,
            ArmorItem.Type.HELMET, 3, ArmorItem.Type.BODY, 11)),
        18, SoundEvents.ARMOR_EQUIP_DIAMOND, () -> Ingredient.of(LINGOTE_LUNAR.get()),
        List.of(new ArmorMaterial.Layer(MoonLightCielo.id("lunar"))), 2.5F, 0F));

    public static final DeferredItem<ArmorItem> CASCO_LUNAR = armadura("casco_lunar", ArmorItem.Type.HELMET);
    public static final DeferredItem<ArmorItem> PECHERA_LUNAR = armadura("pechera_lunar", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ArmorItem> PANTALONES_LUNARES = armadura("pantalones_lunares", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> BOTAS_LUNARES = armadura("botas_lunares", ArmorItem.Type.BOOTS);

    public static final Holder<ArmorMaterial> ARMADURA_SELENITA = MATERIALES.register("selenita", () -> new ArmorMaterial(
        new EnumMap<>(Map.of(ArmorItem.Type.BOOTS, 3, ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.CHESTPLATE, 8,
            ArmorItem.Type.HELMET, 3, ArmorItem.Type.BODY, 11)),
        20, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(Mar.SELENITA.get()),
        List.of(new ArmorMaterial.Layer(MoonLightCielo.id("selenita"))), 3.5F, 0.08F));

    public static final DeferredItem<ArmorItem> CASCO_SELENITA = armadura("casco_selenita", ARMADURA_SELENITA, ArmorItem.Type.HELMET, 40);
    public static final DeferredItem<ArmorItem> PECHERA_SELENITA =
        armadura("pechera_selenita", ARMADURA_SELENITA, ArmorItem.Type.CHESTPLATE, 40);
    public static final DeferredItem<ArmorItem> PANTALONES_SELENITA =
        armadura("pantalones_selenita", ARMADURA_SELENITA, ArmorItem.Type.LEGGINGS, 40);
    public static final DeferredItem<ArmorItem> BOTAS_SELENITA = armadura("botas_selenita", ARMADURA_SELENITA, ArmorItem.Type.BOOTS, 40);

    public static final Holder<ArmorMaterial> ARMADURA_REY = MATERIALES.register("rey", () -> new ArmorMaterial(
        new EnumMap<>(Map.of(ArmorItem.Type.BOOTS, 4, ArmorItem.Type.LEGGINGS, 7, ArmorItem.Type.CHESTPLATE, 9,
            ArmorItem.Type.HELMET, 4, ArmorItem.Type.BODY, 14)),
        22, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(Mar.SELENITA.get()),
        List.of(new ArmorMaterial.Layer(MoonLightCielo.id("rey"))), 4F, 0.1F));

    public static final DeferredItem<ArmorItem> CASCO_REY = armadura("casco_rey", ARMADURA_REY, ArmorItem.Type.HELMET, 48);
    public static final DeferredItem<ArmorItem> PECHERA_REY = armadura("pechera_rey", ARMADURA_REY, ArmorItem.Type.CHESTPLATE, 48);
    public static final DeferredItem<ArmorItem> PANTALONES_REY = armadura("pantalones_rey", ARMADURA_REY, ArmorItem.Type.LEGGINGS, 48);
    public static final DeferredItem<ArmorItem> BOTAS_REY = armadura("botas_rey", ARMADURA_REY, ArmorItem.Type.BOOTS, 48);

    public static final Supplier<AttachmentType<Observador>> OBSERVADOR = ADJUNTOS.register("observador",
        () -> AttachmentType.builder(() -> Observador.NUEVO).serialize(Observador.CODEC).copyOnDeath().build());

    /** El portal por el que cada persona entró al Mar de la Luna. */
    public static final Supplier<AttachmentType<BlockPos>> REGRESO = ADJUNTOS.register("regreso",
        () -> AttachmentType.builder(() -> BlockPos.ZERO).serialize(BlockPos.CODEC).copyOnDeath().build());

    static {
        PESTANAS.register("todo", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.moonlight_cielo"))
            .icon(() -> FRAGMENTO_COMETA.get().getDefaultInstance())
            .displayItems((datos, salida) -> OBJETOS.getEntries().stream().filter(objeto -> objeto != Castillos.MANDOBLE)
                .forEach(objeto -> salida.accept(objeto.get())))
            .build());
    }

    private Registro() {}

    private static DeferredItem<ArmorItem> armadura(String nombre, ArmorItem.Type parte) {
        return armadura(nombre, ARMADURA, parte, 35);
    }

    private static DeferredItem<ArmorItem> armadura(String nombre, Holder<ArmorMaterial> material, ArmorItem.Type parte, int aguante) {
        return OBJETOS.registerItem(nombre, p -> new ArmorItem(material, parte, p.durability(parte.getDurability(aguante))));
    }

    static void registrar(IEventBus bus) {
        Mar.registrar(bus);
        Castillos.registrar(bus);
        Celestial.registrar(bus);
        Libro.registrar();
        Criaturas.registrar(bus, OBJETOS);
        DATOS.register(bus);
        Sonidos.TODOS.register(bus);
        BLOQUES.register(bus);
        MATERIALES.register(bus);
        OBJETOS.register(bus);
        PESTANAS.register(bus);
        ADJUNTOS.register(bus);
    }
}
