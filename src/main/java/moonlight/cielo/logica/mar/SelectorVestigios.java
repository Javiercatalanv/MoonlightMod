package moonlight.cielo.logica.mar;

import java.util.SplittableRandom;

/** Selección de una plantilla por candidato. No decide la densidad ni escribe en el mundo. */
public final class SelectorVestigios {
    private SelectorVestigios() {}
    public record Eleccion(String ruta, int cuartos, int ancho, int fondo, int altura, int cimentacion) {}
    private record Familia(int peso, String nombre, int lado, int base, String[] sufijos, int[] alto) {}
    private static final Familia[] TIPOS = {
        // DATOS
        new Familia(32, "campamento", 9, 1, new String[]{"", "_caravana", "_saqueado"}, new int[]{7, 9, 7}),
        new Familia(30, "jardin", 11, 2, new String[]{"", "_invierno", "_marchito"}, new int[]{12, 13, 11}),
        new Familia(19, "observatorio", 13, 1, new String[]{"", "_cenit", "_impacto"}, new int[]{16, 17, 10}),
        new Familia(14, "puesto", 15, 1, new String[]{"", "_bastion", "_asedio"}, new int[]{14, 14, 14}),
        new Familia(5, "templo", 21, 1, new String[]{"", "_alba", "_umbra"}, new int[]{19, 22, 20}),
    };
    /** Recibe coordenadas de chunk del candidato, nunca coordenadas del jugador. */
    public static Eleccion elegir(long semilla, int chunkX, int chunkZ) {
        long clave = ((long)chunkX << 32) | Integer.toUnsignedLong(chunkZ);
        var azar = new SplittableRandom(semilla ^ clave ^ 0x51A3E0F289B496CDL);
        int n = azar.nextInt(100);
        for (var f : TIPOS) {
            n -= f.peso;
            if (n >= 0) continue;
            int variante = azar.nextInt(3);
            return new Eleccion("vestigios/" + f.nombre + f.sufijos[variante], azar.nextInt(4),
                f.lado, f.lado, f.alto[variante], f.base);
        }
        throw new IllegalStateException("Pesos incompletos");
    }
}
