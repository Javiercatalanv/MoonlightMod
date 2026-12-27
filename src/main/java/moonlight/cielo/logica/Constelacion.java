package moonlight.cielo.logica;

import java.util.ArrayList;
import java.util.List;

/** Las tres que se descubren. Las estrellas van en un cuadro de 64 por 64, unidas en orden. */
public enum Constelacion {
    LIEBRE("liebre", 8, 44, 18, 34, 34, 32, 44, 22, 40, 8, 48, 20, 56, 24, 46, 34, 50, 50),
    BUHO("buho", 14, 10, 22, 18, 32, 22, 42, 18, 50, 10, 48, 36, 32, 54, 16, 36, 22, 18),
    CIERVO("ciervo", 10, 8, 18, 18, 26, 10, 26, 24, 40, 30, 54, 28, 54, 54, 42, 40, 28, 54);

    /** Lo que puede dibujar cada jugador. */
    public static final int LADO = 64;
    public static final int MAXIMO = 12;

    public final String nombre;
    public final List<Integer> estrellas;

    Constelacion(String nombre, int... puntos) {
        this.nombre = nombre;
        var lista = new ArrayList<Integer>();
        for (int i = 0; i < puntos.length; i += 2) lista.add(empacar(puntos[i], puntos[i + 1]));
        this.estrellas = List.copyOf(lista);
    }

    public static int empacar(int x, int y) {
        return y * LADO + x;
    }

    public static int x(int estrella) {
        return estrella % LADO;
    }

    public static int y(int estrella) {
        return estrella / LADO;
    }

    /** Lo que llega desde el juego de otra persona no se cree sin revisar. */
    public static boolean valida(List<Integer> estrellas) {
        return estrellas.size() <= MAXIMO
            && estrellas.stream().allMatch(e -> e != null && e >= 0 && e < LADO * LADO);
    }

    /** -1 si no hay o no existe. */
    public static Constelacion de(int numero) {
        return numero >= 0 && numero < values().length ? values()[numero] : null;
    }
}
