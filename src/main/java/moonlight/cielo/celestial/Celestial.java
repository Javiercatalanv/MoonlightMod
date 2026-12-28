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
import net.minecraft.world.level.block.state.BlockBehaviour;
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

    /** No se guarda en el mundo: si el servidor se cae, no puede quedar una suelta. Solo la trae un `Encuentro`. */
    public static final DeferredHolder<EntityType<?>, EntityType<Aelyra>> AELYRA = TIPOS.register("aelyra",
        () -> EntityType.Builder.of(Aelyra::new, MobCategory.MONSTER).sized(1.2F, 4.5F).eyeHeight(4F).fireImmune().noSave().noSummon()
            .clientTrackingRange(12).build("aelyra"));

    /** No pasa a la vida siguiente: quien muere en la pelea ya salió de ella. */
    static final Supplier<AttachmentType<Regreso>> REGRESO = Registro.ADJUNTOS.register("regreso_celestial",
        () -> AttachmentType.builder(() -> Regreso.NINGUNO).serialize(Regreso.CODEC).build());

    /** Se fabrica. Solo abre el paso puesto en el Mar de la Luna. */
    public static final DeferredBlock<AltarCelestialBloque> ALTAR = Registro.BLOQUES.registerBlock("altar_celestial", AltarCelestialBloque::new,
        BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).requiresCorrectToolForDrops().strength(5F, 3_600_000F).sound(SoundType.LODESTONE)
            .pushReaction(PushReaction.BLOCK).lightLevel(estado -> estado.getValue(AltarCelestialBloque.ABIERTO) ? 15 : 7));
    public static final DeferredItem<BlockItem> ALTAR_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(ALTAR);
    public static final DeferredItem<Corona> CORONA_DORMIDA = Registro.OBJETOS.registerItem("corona_dormida", p -> new Corona(p, "corona_dormida"),
        new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant());
    public static final DeferredItem<Corona> CORONA = Registro.OBJETOS.registerItem("corona_eclipse_eterno", p -> new Corona(p, "corona_eclipse_eterno"),
        new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant().component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

    private Celestial() {}

    public static void registrar(IEventBus bus) {
        DATOS.register(bus);
        TIPOS.register(bus);
        bus.addListener((EntityAttributeCreationEvent evento) -> evento.put(AELYRA.get(), Aelyra.atributos().build()));
        NeoForge.EVENT_BUS.register(Encuentro.class);
        NeoForge.EVENT_BUS.register(Acceso.class);
        NeoForge.EVENT_BUS.register(Proteccion.class);
    }
}
