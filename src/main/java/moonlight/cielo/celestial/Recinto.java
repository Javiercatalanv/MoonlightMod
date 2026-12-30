package moonlight.cielo.celestial;

import net.minecraft.server.level.ServerPlayer;

/** El lugar donde ocurre un `Encuentro`: quién cuenta, hasta dónde, y qué pasa cuando termina. */
interface Recinto {
    /** En cualquier parte: sin arena, sin límites y sin nada que limpiar. */
    Recinto LIBRE = new Recinto() {};

    /** El santuario, sin las reglas de la pelea de verdad: para probar un ataque con un comando. */
    Recinto SANTUARIO = new Recinto() {
        @Override
        public double alcance() {
            return 90;
        }

        @Override
        public double correa() {
            return 34;
        }

        @Override
        public boolean pilares() {
            return true;
        }
    };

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

    /** Quien abrió el lugar, si alguien lo abrió. */
    default java.util.UUID portador() {
        return null;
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
