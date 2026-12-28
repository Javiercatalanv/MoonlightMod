package moonlight.cielo.celestial;

import java.util.function.Supplier;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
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

    private Celestial() {}

    public static void registrar(IEventBus bus) {
        DATOS.register(bus);
        TIPOS.register(bus);
        bus.addListener((EntityAttributeCreationEvent evento) -> evento.put(AELYRA.get(), Aelyra.atributos().build()));
        NeoForge.EVENT_BUS.register(Encuentro.class);
    }
}
