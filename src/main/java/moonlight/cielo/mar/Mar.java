package moonlight.cielo.mar;

import moonlight.cielo.Fragmentos;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** El Mar de la Luna: la dimensión, sus bloques y su recompensa. */
public final class Mar {
    public static final ResourceKey<Level> LLAVE = ResourceKey.create(Registries.DIMENSION, MoonLightCielo.id("mar_lunar"));
    private static final int VACIO = -12;

    private static final DeferredRegister<Feature<?>> RASGOS = DeferredRegister.create(Registries.FEATURE, MoonLightCielo.ID);

    public static final DeferredBlock<Block> PIEDRA = Registro.BLOQUES.registerSimpleBlock("piedra_lunar",
        BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_LIGHT_BLUE).requiresCorrectToolForDrops().strength(1.5F, 6F)
            .sound(SoundType.CALCITE));
    public static final DeferredBlock<Block> POLVO = Registro.BLOQUES.registerSimpleBlock("polvo_lunar",
        BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.5F).sound(SoundType.SAND));
    public static final DeferredBlock<Block> LADRILLO = Registro.BLOQUES.registerSimpleBlock("ladrillo_lunar",
        BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_LIGHT_BLUE).requiresCorrectToolForDrops().strength(2F, 6F)
            .sound(SoundType.CALCITE));
    public static final DeferredBlock<MarcoBloque> MARCO = Registro.BLOQUES.registerBlock("marco_lunar", MarcoBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops().strength(5F, 1200F)
            .sound(SoundType.LODESTONE).lightLevel(estado -> 4));
    public static final DeferredBlock<PortalBloque> PORTAL = Registro.BLOQUES.registerBlock("portal_lunar", PortalBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).noCollission().noLootTable().strength(-1F, 3_600_000F)
            .sound(SoundType.GLASS).pushReaction(PushReaction.BLOCK).lightLevel(estado -> 13));
    public static final DeferredBlock<AltarBloque> ALTAR = Registro.BLOQUES.registerBlock("altar_eclipse", AltarBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).noLootTable().strength(-1F, 3_600_000F)
            .sound(SoundType.LODESTONE).pushReaction(PushReaction.BLOCK).lightLevel(estado -> 7));
    public static final DeferredBlock<FarolBloque> FAROL = Registro.BLOQUES.registerBlock("farol_estelar", FarolBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).noLootTable().strength(-1F, 3_600_000F).sound(SoundType.GLASS)
            .pushReaction(PushReaction.BLOCK).lightLevel(estado -> estado.getValue(BlockStateProperties.LIT) ? 15 : 0));

    public static final DeferredBlock<Block> MINERAL_SELENITA = Registro.BLOQUES.registerSimpleBlock("mineral_selenita",
        BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_LIGHT_BLUE).requiresCorrectToolForDrops().strength(4.5F, 6F)
            .sound(SoundType.CALCITE).lightLevel(estado -> 5));
    public static final DeferredBlock<ArbustoBloque> ARBUSTO = Registro.BLOQUES.registerBlock("arbusto_estelar", ArbustoBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).noCollission().noOcclusion().strength(0.2F).randomTicks()
            .sound(SoundType.SWEET_BERRY_BUSH).pushReaction(PushReaction.DESTROY).lightLevel(estado -> 3 * estado.getValue(ArbustoBloque.EDAD)));

    public static final DeferredBlock<CristalEclipseBloque> CRISTAL_ECLIPSE = Registro.BLOQUES.registerBlock("cristal_eclipse", CristalEclipseBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).noOcclusion().strength(1.5F, 6F).sound(SoundType.AMETHYST)
            .lightLevel(estado -> 11));

    public static final DeferredItem<BlockItem> CRISTAL_ECLIPSE_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(CRISTAL_ECLIPSE);
    public static final DeferredItem<BlockItem> MINERAL_SELENITA_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(MINERAL_SELENITA);
    public static final DeferredItem<BlockItem> ARBUSTO_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(ARBUSTO);
    public static final DeferredItem<Item> SELENITA = Registro.OBJETOS.registerSimpleItem("selenita", new Item.Properties().rarity(Rarity.RARE));
    /** Llena harto, y por un rato se salta alto y se cae lento. */
    public static final DeferredItem<Item> FRUTA = Registro.OBJETOS.registerSimpleItem("fruta_estelar",
        new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.9F).alwaysEdible()
            .effect(() -> new MobEffectInstance(MobEffects.JUMP, 400, 1), 1F)
            .effect(() -> new MobEffectInstance(MobEffects.SLOW_FALLING, 400), 1F).build()));

    public static final DeferredItem<BlockItem> PIEDRA_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(PIEDRA);
    public static final DeferredItem<BlockItem> POLVO_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(POLVO);
    public static final DeferredItem<BlockItem> LADRILLO_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(LADRILLO);
    public static final DeferredItem<BlockItem> MARCO_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(MARCO);
    public static final DeferredItem<BlockItem> ALTAR_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(ALTAR);
    public static final DeferredItem<BlockItem> FAROL_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(FAROL);
    public static final DeferredItem<Item> CORAZON = Registro.OBJETOS.registerSimpleItem("corazon_eclipse",
        new Item.Properties().rarity(Rarity.EPIC).fireResistant());

    /** Con la espada, 10 de daño: siempre con luna llena, llega a 12. */
    public static final Tier ECLIPSE = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2400, 9F, 6F, 20,
        () -> Ingredient.of(Registro.LINGOTE_LUNAR.get()));
    public static final DeferredItem<SwordItem> ESPADA_ECLIPSE = Registro.OBJETOS.registerItem("espada_eclipse",
        p -> new SwordItem(ECLIPSE, p.rarity(Rarity.EPIC).fireResistant().attributes(SwordItem.createAttributes(ECLIPSE, 3, -2.4F))));

    private static final DeferredRegister<StructureType<?>> ESTRUCTURAS = DeferredRegister.create(Registries.STRUCTURE_TYPE, MoonLightCielo.ID);
    private static final DeferredRegister<StructurePieceType> PIEZAS = DeferredRegister.create(Registries.STRUCTURE_PIECE, MoonLightCielo.ID);
    private static final DeferredRegister<StructurePlacementType<?>> COLOCACIONES = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, MoonLightCielo.ID);
    private static final DeferredRegister<PlacementModifierType<?>> LUGARES = DeferredRegister.create(Registries.PLACEMENT_MODIFIER_TYPE, MoonLightCielo.ID);
    static final DeferredHolder<StructureType<?>, StructureType<Vestigios>> VESTIGIO = ESTRUCTURAS.register("vestigio", () -> () -> Vestigios.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> PIEZA_VESTIGIO =
        PIEZAS.register("vestigio", () -> (contexto, datos) -> new Vestigios.Pieza(contexto.structureTemplateManager(), datos));
    static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<ColocacionVestigios>> COLOCACION_VESTIGIOS =
        COLOCACIONES.register("vestigios", () -> () -> ColocacionVestigios.CODEC);
    static final DeferredHolder<PlacementModifierType<?>, PlacementModifierType<LugarRuina>> LUGAR_RUINA = LUGARES.register("ruina", () -> () -> LugarRuina.CODEC);

    static {
        RASGOS.register("ruina", () -> new Ruina(NoneFeatureConfiguration.CODEC));
        RASGOS.register("huella", () -> new Huella(NoneFeatureConfiguration.CODEC));
    }

    private Mar() {}

    public static void registrar(IEventBus bus) {
        RASGOS.register(bus);
        ESTRUCTURAS.register(bus);
        PIEZAS.register(bus);
        COLOCACIONES.register(bus);
        LUGARES.register(bus);
        NeoForge.EVENT_BUS.register(Mar.class);
    }

    /** El portal de vuelta no se rompe: sin él nadie más podría salir del mar. */
    @SubscribeEvent
    static void rompe(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent evento) {
        if (evento.getLevel() instanceof ServerLevel mundo && mundo.dimension() == LLAVE && Islas.esVuelta(evento.getPos())) evento.setCanceled(true);
    }

    @SubscribeEvent
    static void explota(net.neoforged.neoforge.event.level.ExplosionEvent.Detonate evento) {
        if (evento.getLevel().dimension() == LLAVE) evento.getAffectedBlocks().removeIf(Islas::esVuelta);
    }

    /** Y si en un mundo de antes ya lo habían roto, se arregla cuando hay alguien en el mar. */
    @SubscribeEvent
    static void cuida(PlayerTickEvent.Post evento) {
        if (evento.getEntity() instanceof ServerPlayer jugador && jugador.tickCount % 100 == 0 && jugador.level().dimension() == LLAVE) Islas.cuidarVuelta(jugador.serverLevel());
    }

    /** Caer al vacío no mata: el mar devuelve a la isla de llegada. */
    @SubscribeEvent
    static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer jugador) || jugador.level().dimension() != LLAVE
            || jugador.getY() > VACIO || jugador.isSpectator()) return;
        var isla = Islas.llegada();
        jugador.resetFallDistance();
        jugador.teleportTo(jugador.serverLevel(), isla.x, isla.y, isla.z, 0, 0);
        jugador.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60));
        jugador.hurt(jugador.damageSources().magic(), 4);
    }

    /** Las doce piezas del marco, alrededor de un hueco de tres por tres. */
    public static boolean esMarco(int x, int z) {
        return Math.abs(x) == 2 ^ Math.abs(z) == 2 && Math.abs(x) <= 2 && Math.abs(z) <= 2;
    }

    /** El centro del portal al que pertenece esa pieza, si está completo y vacío. */
    static BlockPos centro(Level mundo, BlockPos pieza) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                if (esMarco(x, z) && completo(mundo, pieza.offset(x, 0, z))) return pieza.offset(x, 0, z);
            }
        }
        return null;
    }

    private static boolean completo(Level mundo, BlockPos centro) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                var estado = mundo.getBlockState(centro.offset(x, 0, z));
                if (esMarco(x, z) && !estado.is(MARCO.get())) return false;
                if (Math.abs(x) < 2 && Math.abs(z) < 2 && !estado.canBeReplaced()) return false;
            }
        }
        return true;
    }

    /** Nada si se encendió; si no, el mensaje que lo explica. */
    public static String encender(Level mundo, BlockPos pieza, net.minecraft.world.entity.player.Player quien) {
        if (mundo.dimension() != Level.OVERWORLD) return "portal_aqui_no";
        var centro = centro(mundo, pieza);
        if (centro == null) return "portal_incompleto";
        var cometas = Fragmentos.distintos(quien.getInventory());
        if (cometas.size() < 3) return "portal_faltan";
        if (!quien.hasInfiniteMaterials()) cometas.stream().limit(3).forEach(cometa -> Fragmentos.gastar(quien.getInventory(), cometa));
        llenar(mundo, centro);
        return null;
    }

    static void llenar(Level mundo, BlockPos centro) {
        for (var donde : BlockPos.betweenClosed(centro.offset(-1, 0, -1), centro.offset(1, 0, 1))) {
            mundo.setBlock(donde, PORTAL.get().defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }
}
