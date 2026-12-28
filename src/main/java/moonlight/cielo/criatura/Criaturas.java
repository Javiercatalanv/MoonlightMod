package moonlight.cielo.criatura;

import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.castillo.MoonKing;
import moonlight.cielo.castillo.MoonKnight;
import moonlight.cielo.mar.Eclipse;
import moonlight.cielo.mar.EsquirlaLuz;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Las criaturas del cometa y dónde aparecen. */
public final class Criaturas {
    private static final DeferredRegister<EntityType<?>> TIPOS =
        DeferredRegister.create(Registries.ENTITY_TYPE, MoonLightCielo.ID);

    public static final DeferredHolder<EntityType<?>, EntityType<MedusaEstelar>> MEDUSA = TIPOS.register("medusa_estelar",
        () -> EntityType.Builder.of(MedusaEstelar::new, MobCategory.AMBIENT).sized(0.8F, 1.1F).clientTrackingRange(8)
            .build("medusa_estelar"));
    public static final DeferredHolder<EntityType<?>, EntityType<ZorroLunar>> ZORRO = TIPOS.register("zorro_lunar",
        () -> EntityType.Builder.of(ZorroLunar::new, MobCategory.CREATURE).sized(0.7F, 0.8F).clientTrackingRange(10)
            .build("zorro_lunar"));
    public static final DeferredHolder<EntityType<?>, EntityType<Sombra>> SOMBRA = TIPOS.register("sombra",
        () -> EntityType.Builder.of(Sombra::new, MobCategory.MONSTER).sized(0.6F, 1.95F).clientTrackingRange(8).build("sombra"));

    public static final DeferredHolder<EntityType<?>, EntityType<Eclipse>> ECLIPSE = TIPOS.register("eclipse",
        () -> EntityType.Builder.of(Eclipse::new, MobCategory.MONSTER).sized(4.4F, 4.4F).fireImmune().clientTrackingRange(12).build("eclipse"));
    /** Lo que tira el sol. No se guarda: dura un par de segundos. */
    public static final DeferredHolder<EntityType<?>, EntityType<EsquirlaLuz>> ESQUIRLA = TIPOS.register("esquirla_luz",
        () -> EntityType.Builder.<EsquirlaLuz>of(EsquirlaLuz::new, MobCategory.MISC).sized(0.5F, 0.5F).fireImmune().noSave().noSummon()
            .clientTrackingRange(8).updateInterval(2).build("esquirla_luz"));

    public static final DeferredHolder<EntityType<?>, EntityType<MoonKnight>> CABALLERO = TIPOS.register("moon_knight",
        () -> EntityType.Builder.of(MoonKnight::new, MobCategory.MONSTER).sized(0.65F, 2.05F).eyeHeight(1.8F).clientTrackingRange(8).build("moon_knight"));
    public static final DeferredHolder<EntityType<?>, EntityType<MoonKing>> REY = TIPOS.register("moon_king",
        () -> EntityType.Builder.of(MoonKing::new, MobCategory.MONSTER).sized(1F, 2.9F).eyeHeight(2.6F).fireImmune().clientTrackingRange(12).build("moon_king"));

    private Criaturas() {}

    public static void registrar(IEventBus bus, DeferredRegister.Items objetos) {
        TIPOS.register(bus);
        objetos.register("huevo_medusa_estelar", () -> new DeferredSpawnEggItem(MEDUSA, 0x7FC4F5, 0xC9A2F2, new Item.Properties()));
        objetos.register("huevo_zorro_lunar", () -> new DeferredSpawnEggItem(ZORRO, 0xC9F0FF, 0x4F7FD9, new Item.Properties()));
        objetos.register("huevo_sombra", () -> new DeferredSpawnEggItem(SOMBRA, 0x0B1026, 0xE76FB0, new Item.Properties()));
        objetos.register("huevo_moon_knight", () -> new DeferredSpawnEggItem(CABALLERO, 0x4F7FD9, 0xFFF6D8, new Item.Properties()));
        bus.addListener(Criaturas::atributos);
        bus.addListener(Criaturas::lugares);
    }

    private static void atributos(EntityAttributeCreationEvent evento) {
        evento.put(MEDUSA.get(), MedusaEstelar.atributos().build());
        evento.put(ZORRO.get(), ZorroLunar.atributos().build());
        evento.put(SOMBRA.get(), Sombra.atributos().build());
        evento.put(CABALLERO.get(), MoonKnight.atributos().build());
        evento.put(REY.get(), MoonKing.atributos().build());
        evento.put(ECLIPSE.get(), Eclipse.atributos().build());
    }

    private static void lugares(RegisterSpawnPlacementsEvent evento) {
        evento.register(MEDUSA.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            MedusaEstelar::puedeAparecer, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        evento.register(ZORRO.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        evento.register(CABALLERO.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            MoonKnight::puedeAparecer, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        evento.register(SOMBRA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            Sombra::puedeAparecer, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
