package moonlight.cielo.celestial;

import moonlight.cielo.Sonidos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Lo que dice Aelyra. Suenan por el control de volumen de las voces, desde donde está ella, y una sola vez por cada momento: el turno
 * lo lleva `Dialogo`. «DESCEND!» no está aquí porque ya viene dentro del aviso de los meteoritos.
 */
public enum Frase {
    /** You carry Vaelkor's soul. */
    ALMA(Sonidos.AELYRA_VOZ_ALMA, 60, false),
    /** Then face me. */
    DESAFIO(Sonidos.AELYRA_VOZ_DESAFIO, 30, false),
    /** Seraphim, to my side! */
    SERAFINES(Sonidos.AELYRA_VOZ_SERAFINES, 38, false),
    /** Let the waters remember. */
    REFLEJO(Sonidos.AELYRA_VOZ_REFLEJO, 56, false),
    /** I am the last light you will see. */
    JUICIO(Sonidos.AELYRA_VOZ_JUICIO, 55, false),

    // Del regreso de Vaelkor. Las dos primeras, en la fase IV; las otras, cuando se toman de las manos.
    /** One star still burns. */
    REGRESO(Sonidos.AELYRA_VOZ_REGRESO, 51, true),
    /** Vaelkor? */
    VAELKOR(Sonidos.AELYRA_VOZ_VAELKOR, 30, true),
    /** You kept your promise. */
    PROMESA(Sonidos.AELYRA_VOZ_PROMESA, 53, true),
    /** I never lost hope. */
    ESPERANZA(Sonidos.AELYRA_VOZ_ESPERANZA, 49, true);

    /** Se oye en todo el santuario: a veinte bloques pierde un quinto. */
    static final float VOLUMEN = 6;
    static final SoundSource CANAL = SoundSource.VOICE;

    final DeferredHolder<SoundEvent, SoundEvent> que;
    /** Hasta qué tick se le entiende. Lo que sigue es solo eco. */
    public final int habla;
    /** Si solo puede sonar desde la fase IV. */
    public final boolean reservada;

    Frase(DeferredHolder<SoundEvent, SoundEvent> que, int habla, boolean reservada) {
        this.que = que;
        this.habla = habla;
        this.reservada = reservada;
    }

    public ResourceLocation id() {
        return que.getId();
    }

    /** Cuál es ese sonido, o nada. */
    public static Frase de(ResourceLocation sonido) {
        for (var frase : values()) if (frase.id().equals(sonido)) return frase;
        return null;
    }
}
