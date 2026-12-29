package moonlight.cielo.logica.celestial;

import java.util.List;

/** Los serafines: cuántos vienen, dónde vuelan y su rayo. */
public final class Serafines {
    public static final int MAXIMO = 5;
    public static final float VIDA = 40, DANO = 6;
    /** Lo que recibe Aelyra mientras quede alguno. */
    public static final float ESCUDO = 0.5F;
    /** A qué altura del piso flotan y a cuánto de ella. */
    public static final double ALTO = 1.5, LEJOS = 10;
    /** Cuánto avanza cada uno en su vuelta, en radianes por tick. */
    public static final double GIRO = 0.02;
    /** Cada cuánto dispara, cuánto avisa y cuántos ticks pega. */
    public static final int CADA = 60, AVISO = 30, PEGA = 4;
    public static final double MEDIO = 0.7, LARGO = 40;
    /** Con qué parte de su vida los llama: la mitad de la fase II. */
    public static final float LLAMA = 0.625F;

    /** Al pasar a la fase III se deshacen de a poco en esto, y su luz vuelve a ella mientras se transforma. */
    public static final int VUELVE = 44, DESHACE = 24;
    /** Lo que tarda cada pedazo en llegar hasta ella. */
    public static final int VIAJA = 16;

    private Serafines() {}

    public static int cuantos(int personas) {
        return Math.min(MAXIMO, 1 + Math.max(1, personas));
    }

    /** Los ticks que espera antes de su primer rayo: así no disparan todos juntos. */
    public static int desfase(int cual, int cuantos) {
        return CADA * cual / cuantos;
    }

    /** Cuánto puede esperar un rayo si en ese momento encerraría a alguien. Después se pierde, y dispara a la vuelta siguiente. */
    public static final int ESPERA = 12;

    /**
     * El rayo hacia una de esas personas, empezando por `primera`, que no le quite a nadie su salida con lo que ya está en el piso.
     * Nulo si ahora ninguno sirve.
     */
    public static Zona apunta(int numero, long ahora, double x, double y, double z, List<Salida.Persona> personas, int primera, List<Zona> hay) {
        for (int n = 0; n < personas.size(); n++) {
            var quien = personas.get((primera + n) % personas.size());
            var rayo = rayo(numero, ahora, x, y, z, Tajo.rumbo(quien.x() - x, quien.z() - z));
            if (Salida.justo(rayo, hay, personas, ahora)) return rayo;
        }
        return null;
    }

    public static Zona rayo(int numero, long nace, double x, double y, double z, double rumbo) {
        return Zona.pasillo(numero, Accion.SERAFINES, x, y, z, rumbo, MEDIO, LARGO, nace, AVISO, PEGA);
    }
}
