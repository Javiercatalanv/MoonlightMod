package moonlight.cielo.celestial;

import net.minecraft.server.level.ServerPlayer;

/** El lugar donde ocurre un `Encuentro`: quién cuenta, hasta dónde, y qué pasa cuando termina. */
interface Recinto {
    /** En cualquier parte: sin arena, sin límites y sin nada que limpiar. */
    Recinto LIBRE = new Recinto() {};

    /** A cuántos bloques del centro todavía se está peleando. */
    default double alcance() {
        return 40;
    }

    /** Cuánto se puede alejar ella del centro. */
    default double correa() {
        return 14;
    }

    /** Si tiene los pilares y obeliscos del santuario, que dan sombra. */
    default boolean pilares() {
        return false;
    }

    default boolean cuenta(ServerPlayer quien) {
        return true;
    }

    /** Cuántos ticks sin nadie antes de darla por perdida. */
    default int paciencia() {
        return 200;
    }

    /** Cuántos ticks se quedan después de vencerla. */
    default int celebran() {
        return 0;
    }

    /** Cada tick, mientras dura. */
    default void cuidar() {}

    /** Una sola vez, al final. */
    default void cerrar(boolean gano) {}
}
