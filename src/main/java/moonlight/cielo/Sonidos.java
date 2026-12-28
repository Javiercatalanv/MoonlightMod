package moonlight.cielo;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Los sonidos propios. Se hacen con `arte/sonidos.py`. */
public final class Sonidos {
    static final DeferredRegister<SoundEvent> TODOS = DeferredRegister.create(Registries.SOUND_EVENT, MoonLightCielo.ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> CAIDA = sonido("caida");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRIETA = sonido("grieta");
    public static final DeferredHolder<SoundEvent, SoundEvent> VIGIA = sonido("vigia");
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCUBRIR = sonido("descubrir");
    public static final DeferredHolder<SoundEvent, SoundEvent> HILO = sonido("hilo");
    public static final DeferredHolder<SoundEvent, SoundEvent> FAROL = sonido("farol");
    public static final DeferredHolder<SoundEvent, SoundEvent> MEDUSA = sonido("medusa");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZORRO = sonido("zorro");
    public static final DeferredHolder<SoundEvent, SoundEvent> SOMBRA = sonido("sombra");
    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL = sonido("portal");
    public static final DeferredHolder<SoundEvent, SoundEvent> ECLIPSE = sonido("eclipse");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAYO = sonido("rayo");
    public static final DeferredHolder<SoundEvent, SoundEvent> ECLIPSE_CAE = sonido("eclipse_cae");

    public static final DeferredHolder<SoundEvent, SoundEvent> REY = sonido("rey");
    public static final DeferredHolder<SoundEvent, SoundEvent> TAJO = sonido("tajo");

    public static final DeferredHolder<SoundEvent, SoundEvent> DESENVAINAR = sonido("desenvainar");
    public static final DeferredHolder<SoundEvent, SoundEvent> CARGA = sonido("carga");
    public static final DeferredHolder<SoundEvent, SoundEvent> FRACTURA = sonido("fractura");
    public static final DeferredHolder<SoundEvent, SoundEvent> CORONA = sonido("corona");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOVEDA = sonido("boveda");
    public static final DeferredHolder<SoundEvent, SoundEvent> VIGILIA = sonido("vigilia");
    public static final DeferredHolder<SoundEvent, SoundEvent> PASO = sonido("paso");
    public static final DeferredHolder<SoundEvent, SoundEvent> CORO = sonido("coro");

    private Sonidos() {}

    private static DeferredHolder<SoundEvent, SoundEvent> sonido(String nombre) {
        return TODOS.register(nombre, id -> SoundEvent.createVariableRangeEvent(id));
    }
}
