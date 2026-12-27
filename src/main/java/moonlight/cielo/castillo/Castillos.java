package moonlight.cielo.castillo;

import java.util.List;
import java.util.stream.IntStream;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import moonlight.cielo.mar.Mar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Los castillos del Mar de la Luna y todo lo que hay en ellos. */
public final class Castillos {
    private static final DeferredRegister<StructureType<?>> ESTRUCTURAS = DeferredRegister.create(Registries.STRUCTURE_TYPE, MoonLightCielo.ID);
    private static final DeferredRegister<StructurePieceType> PIEZAS = DeferredRegister.create(Registries.STRUCTURE_PIECE, MoonLightCielo.ID);
    public static final TagKey<Structure> EN_MAPAS = TagKey.create(Registries.STRUCTURE, MoonLightCielo.id("en_mapas"));

    static final DeferredHolder<StructureType<?>, StructureType<Castillo>> CASTILLO = ESTRUCTURAS.register("castillo", () -> () -> Castillo.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> PIEZA =
        PIEZAS.register("castillo", () -> (contexto, datos) -> new CastilloPieza(datos));

    public static final DeferredBlock<Block> LADRILLO = Registro.BLOQUES.registerSimpleBlock("ladrillo_nocturno",
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).requiresCorrectToolForDrops().strength(3F, 9F)
            .sound(SoundType.DEEPSLATE_BRICKS));
    public static final DeferredBlock<TronoBloque> TRONO = Registro.BLOQUES.registerBlock("trono_lunar", TronoBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).noLootTable().noOcclusion().strength(-1F, 3_600_000F)
            .sound(SoundType.LODESTONE).pushReaction(PushReaction.BLOCK).lightLevel(estado -> 8));
    public static final DeferredBlock<PedestalBloque> PEDESTAL = Registro.BLOQUES.registerBlock("pedestal_lunar", PedestalBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).noLootTable().noOcclusion().strength(-1F, 3_600_000F)
            .sound(SoundType.LODESTONE).pushReaction(PushReaction.BLOCK).lightLevel(estado -> estado.getValue(PedestalBloque.LLENO) ? 14 : 3));

    public static final DeferredBlock<StairBlock> LADRILLO_ESCALERA = escalera("ladrillo_nocturno_escalera", LADRILLO);
    public static final DeferredBlock<SlabBlock> LADRILLO_LOSA =
        Registro.BLOQUES.register("ladrillo_nocturno_losa", () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(LADRILLO.get())));
    public static final DeferredBlock<WallBlock> LADRILLO_MURO =
        Registro.BLOQUES.register("ladrillo_nocturno_muro", () -> new WallBlock(BlockBehaviour.Properties.ofFullCopy(LADRILLO.get()).forceSolidOn()));
    public static final DeferredBlock<StairBlock> LUNAR_ESCALERA = escalera("ladrillo_lunar_escalera", Mar.LADRILLO);
    public static final DeferredBlock<SlabBlock> LUNAR_LOSA =
        Registro.BLOQUES.register("ladrillo_lunar_losa", () -> new SlabBlock(BlockBehaviour.Properties.ofFullCopy(Mar.LADRILLO.get())));
    public static final DeferredBlock<WallBlock> LUNAR_MURO =
        Registro.BLOQUES.register("ladrillo_lunar_muro", () -> new WallBlock(BlockBehaviour.Properties.ofFullCopy(Mar.LADRILLO.get()).forceSolidOn()));

    /** Vidrios tintados que dan luz: de noche los ventanales se ven encendidos. En el orden de `Catedral.Que`. */
    private static final List<String> TINTES = List.of("azul", "celeste", "morado", "rosado", "claro");
    private static final List<MapColor> COLORES =
        List.of(MapColor.COLOR_BLUE, MapColor.COLOR_LIGHT_BLUE, MapColor.COLOR_PURPLE, MapColor.COLOR_MAGENTA, MapColor.SNOW);
    public static final List<DeferredBlock<TransparentBlock>> VITRALES = IntStream.range(0, 5)
        .mapToObj(n -> Registro.BLOQUES.registerBlock("vitral_" + TINTES.get(n), TransparentBlock::new, vidrio(COLORES.get(n)))).toList();
    public static final List<DeferredBlock<IronBarsBlock>> PANELES = IntStream.range(0, 5)
        .mapToObj(n -> Registro.BLOQUES.registerBlock("panel_vitral_" + TINTES.get(n), IronBarsBlock::new, vidrio(COLORES.get(n)))).toList();

    public static final DeferredItem<BlockItem> LADRILLO_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(LADRILLO);
    public static final DeferredItem<BlockItem> TRONO_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(TRONO);
    public static final DeferredItem<BlockItem> PEDESTAL_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(PEDESTAL);
    public static final DeferredItem<Item> INSIGNIA =
        Registro.OBJETOS.registerSimpleItem("insignia_lunar", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> ALMA =
        Registro.OBJETOS.registerSimpleItem("alma_rey", new Item.Properties().rarity(Rarity.EPIC).fireResistant());
    /** El arma del rey. No la suelta: solo la lleva él. */
    public static final DeferredItem<SwordItem> MANDOBLE = Registro.OBJETOS.registerItem("mandoble_rey",
        p -> new SwordItem(Mar.ECLIPSE, p.rarity(Rarity.EPIC).attributes(SwordItem.createAttributes(Mar.ECLIPSE, 5, -2.9F))));

    static {
        for (var bloque : List.of(LADRILLO_ESCALERA, LADRILLO_LOSA, LADRILLO_MURO, LUNAR_ESCALERA, LUNAR_LOSA, LUNAR_MURO)) {
            Registro.OBJETOS.registerSimpleBlockItem(bloque);
        }
        VITRALES.forEach(Registro.OBJETOS::registerSimpleBlockItem);
        PANELES.forEach(Registro.OBJETOS::registerSimpleBlockItem);
    }

    private Castillos() {}

    private static DeferredBlock<StairBlock> escalera(String nombre, DeferredBlock<Block> de) {
        return Registro.BLOQUES.register(nombre, () -> new StairBlock(de.get().defaultBlockState(), BlockBehaviour.Properties.ofFullCopy(de.get())));
    }

    private static BlockBehaviour.Properties vidrio(MapColor mapa) {
        return BlockBehaviour.Properties.of().mapColor(mapa).strength(0.6F).sound(SoundType.GLASS).noOcclusion().lightLevel(estado -> 12)
            .isValidSpawn((estado, mundo, donde, tipo) -> false).isRedstoneConductor((estado, mundo, donde) -> false)
            .isSuffocating((estado, mundo, donde) -> false).isViewBlocking((estado, mundo, donde) -> false);
    }

    public static void registrar(IEventBus bus) {
        ESTRUCTURAS.register(bus);
        PIEZAS.register(bus);
        NeoForge.EVENT_BUS.register(Ritual.class);
    }

    /** El castillo más cercano, o nada si no hay en muchos trozos a la redonda. Puede demorar un momento. */
    public static CastilloPieza cercano(ServerLevel mundo, BlockPos desde) {
        var donde = mundo.findNearestMapStructure(EN_MAPAS, desde, 60, false);
        if (donde == null) return null;
        mundo.getChunk(donde);
        var inicio = mundo.structureManager().getStructureWithPieceAt(donde.atY(Castillo.ALTURA + 2), EN_MAPAS);
        return inicio.isValid() && inicio.getPieces().getFirst() instanceof CastilloPieza pieza ? pieza : null;
    }
}
