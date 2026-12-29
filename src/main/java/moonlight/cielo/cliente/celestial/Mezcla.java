package moonlight.cielo.cliente.celestial;

import com.mojang.logging.LogUtils;
import java.util.Map;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Sonidos;
import moonlight.cielo.celestial.Frase;
import moonlight.cielo.celestial.Voces;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;

/**
 * Mientras Aelyra habla, lo demás se aparta para que se le entienda: la música, el ambiente y los golpes que ya ocurrieron. Los avisos de
 * daño no se tocan nunca. No cambia ninguna opción de volumen: solo la fuerza de cada sonido que está sonando, y al terminar la devuelve.
 */
public final class Mezcla {
    /** Cuánto queda de cada cosa mientras habla. */
    static final float FONDO = 0.35F, MUNDO = 0.55F, PELEA = 0.5F;
    /** Cuánto cambia por tick: baja en dos y vuelve en doce. */
    private static final float BAJA = 0.5F, VUELVE = 1 / 12F;
    /** «DESCEND!» viene dentro del aviso de los meteoritos: desde y hasta qué tick se oye. */
    private static final int DESCEND_DESDE = 4, DESCEND_HASTA = 26;

    private static final java.lang.reflect.Field CANALES = canales();

    private static SoundEngine motor;
    private static SoundInstance voz;
    private static int desde, hasta, ticks;
    /** De 0, todo normal, a 1, apartado del todo. Lo lee también el hilo del sonido. */
    private static volatile float cuanto;

    private Mezcla() {}

    /** Si otra versión o un mod lo cambia de lugar, no se aparta nada y todo lo demás sigue igual. */
    private static java.lang.reflect.Field canales() {
        try {
            var campo = SoundEngine.class.getDeclaredField("instanceToChannel");
            campo.setAccessible(true);
            return campo;
        } catch (ReflectiveOperationException | RuntimeException problema) {
            LogUtils.getLogger().warn("MoonLight: no se puede apartar el sonido mientras habla Aelyra", problema);
            return null;
        }
    }

    @SubscribeEvent
    static void suena(PlaySoundEvent evento) {
        var sonido = evento.getSound();
        if (sonido == null || !sonido.getLocation().getNamespace().equals(MoonLightCielo.ID)) return;
        var frase = Frase.de(sonido.getLocation());
        boolean descend = sonido.getLocation().equals(Sonidos.AELYRA_DESCEND.getId());
        if (frase == null && !descend) return;
        motor = evento.getEngine();
        voz = sonido;
        desde = ticks + (descend ? DESCEND_DESDE : 0);
        hasta = ticks + (descend ? DESCEND_HASTA : frase.habla);
    }

    /** Lo que empieza a sonar mientras habla ya empieza apartado. */
    @SubscribeEvent
    static void empieza(PlaySoundSourceEvent evento) {
        float k = cuanto;
        if (k > 0) evento.getChannel().setVolume(fuerza(evento.getSound(), k));
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post evento) {
        var juego = Minecraft.getInstance();
        ticks++;
        if (voz == null && cuanto == 0) return;
        // Si se cortó, o si alguien tiene las voces en silencio, no hay por qué apartar nada.
        if (voz != null && (ticks > hasta || ticks > desde + 1 && !juego.getSoundManager().isActive(voz))) voz = null;
        boolean habla = voz != null && ticks >= desde;
        float antes = cuanto;
        cuanto = habla ? Math.min(1, antes + BAJA) : Math.max(0, antes - VUELVE);
        if (cuanto == 0 && antes == 0 || CANALES == null || motor == null) return;
        try {
            @SuppressWarnings("unchecked")
            var suenan = (Map<SoundInstance, ChannelAccess.ChannelHandle>) CANALES.get(motor);
            float k = cuanto;
            suenan.forEach((sonido, canal) -> {
                if (queda(sonido) == 1) return;
                float fuerza = fuerza(sonido, k);
                canal.execute(salida -> salida.setVolume(fuerza));
            });
        } catch (IllegalAccessException nunca) {
            cuanto = 0;
        }
    }

    /** Lo mismo que calcula el juego, con lo que elija cada persona en sus opciones, y encima esto. */
    private static float fuerza(SoundInstance sonido, float k) {
        float opcion = Minecraft.getInstance().options.getSoundSourceVolume(sonido.getSource());
        if (sonido.getSource() == net.minecraft.sounds.SoundSource.MASTER) opcion = 1;
        return Mth.clamp(sonido.getVolume() * opcion, 0, 1) * (1 - (1 - queda(sonido)) * k);
    }

    /** Qué parte de ese sonido queda mientras ella habla. */
    static float queda(SoundInstance sonido) {
        var id = sonido.getLocation();
        if (id.getNamespace().equals(MoonLightCielo.ID)) {
            if (Frase.de(id) != null) return 1;
            var cual = Voces.de(id.getPath());
            if (cual != null) return cual.avisa ? 1 : PELEA;
            switch (id.getPath()) {
                case "aelyra_aviso", "aelyra_caida", "rey_arise" -> {
                    return 1;
                }
                case "aelyra_aparicion", "aelyra_fase", "aelyra_tajo" -> {
                    return PELEA;
                }
                default -> {}
            }
        }
        return switch (sonido.getSource()) {
            case MUSIC, AMBIENT, WEATHER -> FONDO;
            case RECORDS, BLOCKS, NEUTRAL -> MUNDO;
            default -> 1;
        };
    }

    /** Para las pruebas. */
    public static float apartado() {
        return cuanto;
    }
}
