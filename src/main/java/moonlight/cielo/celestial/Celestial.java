package moonlight.cielo.celestial;

import java.util.function.Supplier;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** La guerra de la luz y la sombra: todo lo de Aelyra. El diseño está en docs/aelyra/contrato.md. */
public final class Celestial {
    private static final DeferredRegister<EntityType<?>> TIPOS = DeferredRegister.create(Registries.ENTITY_TYPE, MoonLightCielo.ID);
    private static final DeferredRegister<EntityDataSerializer<?>> DATOS =
        DeferredRegister.create(NeoForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS, MoonLightCielo.ID);

    static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<EstadoCelestial>> ESTADO =
        DATOS.register("estado_celestial", () -> EntityDataSerializer.forValueType(EstadoCelestial.CODEC));
    static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<ZonasCelestiales>> ZONAS =
        DATOS.register("zonas_celestiales", () -> EntityDataSerializer.forValueType(ZonasCelestiales.CODEC));
    static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<JaulaCelestial>> JAULA =
        DATOS.register("jaula_celestial", () -> EntityDataSerializer.forValueType(JaulaCelestial.CODEC));
    static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<UltimaEscena>> ESCENA =
        DATOS.register("ultima_escena", () -> EntityDataSerializer.forValueType(UltimaEscena.CODEC));
    static final DeferredHolder<EntityDataSerializer<?>, EntityDataSerializer<PanelCelestial>> PANEL =
        DATOS.register("panel_celestial", () -> EntityDataSerializer.forValueType(PanelCelestial.CODEC));

    /** No se guarda en el mundo: si el servidor se cae, no puede quedar una suelta. Solo la trae un `Encuentro`. */
    public static final DeferredHolder<EntityType<?>, EntityType<Aelyra>> AELYRA = TIPOS.register("aelyra",
        () -> EntityType.Builder.of(Aelyra::new, MobCategory.MONSTER).sized(1.2F, 4.5F).eyeHeight(4F).fireImmune().noSave().noSummon()
            .clientTrackingRange(12).build("aelyra"));

    /** Como ella, no se guardan ni se pueden poner a mano: solo existen dentro de una pelea. */
    public static final DeferredHolder<EntityType<?>, EntityType<SerafinLunar>> SERAFIN = TIPOS.register("serafin_lunar",
        () -> EntityType.Builder.of(SerafinLunar::new, MobCategory.MONSTER).sized(1.4F, 1.9F).eyeHeight(1.1F).fireImmune().noSave().noSummon()
            .clientTrackingRange(10).updateInterval(1).build("serafin_lunar"));
    public static final DeferredHolder<EntityType<?>, EntityType<ReflejoLunar>> REFLEJO = TIPOS.register("reflejo_lunar",
        () -> EntityType.Builder.of(ReflejoLunar::new, MobCategory.MONSTER).sized(0.6F, 1.8F).eyeHeight(1.62F).fireImmune().noSave().noSummon()
            .clientTrackingRange(10).updateInterval(2).build("reflejo_lunar"));

    /** El cerrojo de una Prisión Lunar, que lleva también los datos de su jaula. No se mueve: basta mandarlo una vez y cuando cambia. */
    public static final DeferredHolder<EntityType<?>, EntityType<CerrojoLunar>> CERROJO = TIPOS.register("cerrojo_lunar",
        () -> EntityType.Builder.<CerrojoLunar>of(CerrojoLunar::new, MobCategory.MISC).sized(0.8F, 1.6F).fireImmune().noSave().noSummon()
            .clientTrackingRange(10).updateInterval(20).build("cerrojo_lunar"));

    /** Vaelkor y todo lo que se dibuja con él en la fase IV y el desenlace. Una sola por pelea. */
    public static final DeferredHolder<EntityType<?>, EntityType<ReyEspectral>> REY = TIPOS.register("rey_espectral",
        () -> EntityType.Builder.<ReyEspectral>of(ReyEspectral::new, MobCategory.MISC).sized(1F, 3.4F).fireImmune().noSave().noSummon()
            .clientTrackingRange(12).updateInterval(20).build("rey_espectral"));

    /** La luz del Juicio y el estallido de la jaula. Está en la etiqueta que ignora los escudos. */
    static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> RESPLANDOR =
        net.minecraft.resources.ResourceKey.create(Registries.DAMAGE_TYPE, MoonLightCielo.id("resplandor"));

    /** No pasa a la vida siguiente: quien muere en la pelea ya salió de ella. */
    static final Supplier<AttachmentType<Regreso>> REGRESO = Registro.ADJUNTOS.register("regreso_celestial",
        () -> AttachmentType.builder(() -> Regreso.NINGUNO).serialize(Regreso.CODEC).build());

    /** Está en las ruinas del Mar de la Luna. No se fabrica ni se rompe: así nadie deja a los demás sin él. */
    public static final DeferredBlock<AltarCelestialBloque> ALTAR = Registro.BLOQUES.registerBlock("altar_celestial", AltarCelestialBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).noOcclusion().strength(-1F, 3_600_000F).noLootTable().sound(SoundType.LODESTONE)
            .pushReaction(PushReaction.BLOCK).lightLevel(estado -> estado.getValue(AltarCelestialBloque.ABIERTO) ? 15 : 7));
    private static final DeferredRegister<BlockEntityType<?>> VELAS = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MoonLightCielo.ID);
    public static final Supplier<BlockEntityType<VelaAltar>> VELA = VELAS.register("vela_altar",
        () -> BlockEntityType.Builder.of(VelaAltar::new, ALTAR.get()).build(null));
    public static final DeferredItem<BlockItem> ALTAR_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(ALTAR);
    public static final DeferredItem<Corona> CORONA_DORMIDA = Registro.OBJETOS.registerItem("corona_dormida", p -> new Corona(p, "corona_dormida"),
        new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<Corona> CORONA = Registro.OBJETOS.registerItem("corona_eclipse_eterno", p -> new Corona(p, "corona_eclipse_eterno"),
        new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant().component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

    private static final DeferredRegister<StructureType<?>> ESTRUCTURAS = DeferredRegister.create(Registries.STRUCTURE_TYPE, MoonLightCielo.ID);
    private static final DeferredRegister<StructurePieceType> PIEZAS = DeferredRegister.create(Registries.STRUCTURE_PIECE, MoonLightCielo.ID);
    static final DeferredHolder<StructureType<?>, StructureType<Ruinas>> RUINAS = ESTRUCTURAS.register("ruinas_celestiales", () -> () -> Ruinas.CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> PIEZA_RUINAS =
        PIEZAS.register("ruinas_celestiales", () -> (contexto, datos) -> new Ruinas.Pieza(datos));

    private Celestial() {}

    public static void registrar(IEventBus bus) {
        MaterialesSantuario.registrar();
        Reliquias.registrar(bus);
        Cosmeticos.registrar(bus);
        DATOS.register(bus);
        VELAS.register(bus);
        TIPOS.register(bus);
        ESTRUCTURAS.register(bus);
        PIEZAS.register(bus);
        bus.addListener((EntityAttributeCreationEvent evento) -> {
            evento.put(AELYRA.get(), Aelyra.atributos().build());
            evento.put(SERAFIN.get(), SerafinLunar.atributos().build());
            evento.put(REFLEJO.get(), ReflejoLunar.atributos().build());
        });
        NeoForge.EVENT_BUS.register(Encuentro.class);
        NeoForge.EVENT_BUS.register(UltimaFase.class);
        // Antes que `Acceso`: lo que cae de estas ranuras también va al altar.
        NeoForge.EVENT_BUS.register(Cosmeticos.class);
        NeoForge.EVENT_BUS.register(Acceso.class);
        NeoForge.EVENT_BUS.register(Visita.class);
        NeoForge.EVENT_BUS.register(Juramento.class);
        NeoForge.EVENT_BUS.register(Proteccion.class);
        NeoForge.EVENT_BUS.register(Recoleccion.class);
    }
}
