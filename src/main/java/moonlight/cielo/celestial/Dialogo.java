package moonlight.cielo.celestial;

import java.util.ArrayDeque;
import net.minecraft.server.level.ServerLevel;

/**
 * El turno de lo que dice Aelyra en una pelea: nunca dos frases a la vez, y ninguna que llegue tarde. Vive en el servidor y con la pelea.
 * Cada frase sale una vez para todos los que están: quien se desconecta y vuelve no la oye de nuevo.
 */
final class Dialogo {
    /** Si a `vence` todavía no pudo sonar, se pierde: una frase fuera de su momento confunde más que el silencio. */
    private record Turno(Frase frase, long desde, long vence) {}

    private final ArrayDeque<Turno> esperan = new ArrayDeque<>();
    private final ServerLevel mundo;
    /** Si ya empezó la fase IV: solo entonces puede decir las que hablan de Vaelkor. */
    boolean ultima;
    private Frase suena;
    private long hasta;

    Dialogo(ServerLevel mundo) {
        this.mundo = mundo;
    }

    /** La dice dentro de `en` ticks, o hasta `paciencia` ticks después si en ese momento está hablando. */
    void decir(Frase frase, int en, int paciencia) {
        if (frase.reservada && !ultima) return;
        long ahora = mundo.getGameTime();
        esperan.add(new Turno(frase, ahora + en, ahora + en + paciencia));
    }

    /** Si está hablando ahora. */
    boolean habla() {
        return mundo.getGameTime() < hasta;
    }

    /** Un sonido que ya trae voz adentro: mientras dure no dice otra cosa. */
    void ocupar(int ticks) {
        suena = null;
        hasta = mundo.getGameTime() + ticks;
    }

    void avanzar(Aelyra ella) {
        if (esperan.isEmpty()) return;
        long ahora = mundo.getGameTime();
        esperan.removeIf(turno -> ahora > turno.vence);
        var sigue = esperan.peek();
        if (sigue == null || ahora < sigue.desde || ahora < hasta) return;
        esperan.poll();
        suena = sigue.frase;
        hasta = ahora + suena.habla;
        mundo.playSound(null, ella, suena.que.get(), Frase.CANAL, Frase.VOLUMEN, 1);
    }

    /** Se calla y olvida lo que iba a decir: lo que contaba ya no está pasando. */
    void cortar() {
        esperan.clear();
        if (suena != null && mundo.getGameTime() < hasta) Escena.calla(mundo, suena.id(), Frase.CANAL);
        suena = null;
        hasta = 0;
    }
}
