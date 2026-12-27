package moonlight.cielo.castillo;

import java.util.List;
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
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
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

    /** Vidrios que brillan solos: de noche se ven encendidos por dentro y por fuera. */
    public static final DeferredBlock<TransparentBlock> VITRAL_AZUL = vitral("azul", MapColor.COLOR_BLUE);
    public static final DeferredBlock<TransparentBlock> VITRAL_CELESTE = vitral("celeste", MapColor.COLOR_LIGHT_BLUE);
    public static final DeferredBlock<TransparentBlock> VITRAL_MORADO = vitral("morado", MapColor.COLOR_PURPLE);
    public static final DeferredBlock<TransparentBlock> VITRAL_ROSADO = vitral("rosado", MapColor.COLOR_MAGENTA);
    public static final DeferredBlock<TransparentBlock> VITRAL_CLARO = vitral("claro", MapColor.SNOW);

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
        for (var vitral : List.of(VITRAL_AZUL, VITRAL_CELESTE, VITRAL_MORADO, VITRAL_ROSADO, VITRAL_CLARO)) Registro.OBJETOS.registerSimpleBlockItem(vitral);
    }

    private Castillos() {}

    private static DeferredBlock<TransparentBlock> vitral(String color, MapColor mapa) {
        return Registro.BLOQUES.registerBlock("vitral_" + color, TransparentBlock::new, BlockBehaviour.Properties.of().mapColor(mapa)
            .strength(0.6F).sound(SoundType.GLASS).noOcclusion().lightLevel(estado -> 10).emissiveRendering((estado, mundo, donde) -> true)
            .isValidSpawn((estado, mundo, donde, tipo) -> false).isRedstoneConductor((estado, mundo, donde) -> false)
            .isSuffocating((estado, mundo, donde) -> false).isViewBlocking((estado, mundo, donde) -> false));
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
