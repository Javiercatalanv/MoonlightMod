package moonlight.cielo.cliente.dominio;

import java.util.Arrays;
import java.util.Map;
import moonlight.cielo.logica.dominio.Sitio;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Lo que lleva encima un bloque de una estructura. No cambia después de armado: lo leen los hilos que preparan el dibujo del mundo. */
final class Adorno {
    private final Block bloque;
    private final Map<String, String> pide;
    /** Qué pieza va en cada cara, y en la última, la que reemplaza el modelo entero. -1 es ninguna. */
    private final byte[] piezas = new byte[Sitio.CARAS.size()];
    /** El otro bloque sin el cual éste no se adorna, o nulo. */
    private BlockPos pareja;
    private Block parejaEs;

    Adorno(Block bloque, Map<String, String> pide) {
        this.bloque = bloque;
        this.pide = pide;
        Arrays.fill(piezas, (byte) -1);
    }

    void poner(int cara, int pieza) {
        piezas[cara] = (byte) pieza;
    }

    void unir(BlockPos con, Block es) {
        pareja = con;
        parejaEs = es;
    }

    int pieza(int cara) {
        return piezas[cara];
    }

    /** El bloque sigue siendo el de la estructura: si alguien lo cambió, se ve lo que puso. */
    boolean vale(BlockAndTintGetter mundo, BlockState estado) {
        return calza(estado, bloque, pide) && (pareja == null || mundo.getBlockState(pareja).is(parejaEs));
    }

    static boolean calza(BlockState estado, Block bloque, Map<String, String> pide) {
        if (!estado.is(bloque)) return false;
        for (var uno : pide.entrySet()) {
            var cual = bloque.getStateDefinition().getProperty(uno.getKey());
            if (cual == null || !nombre(estado, cual).equals(uno.getValue())) return false;
        }
        return true;
    }

    private static <T extends Comparable<T>> String nombre(BlockState estado, Property<T> cual) {
        return cual.getName(estado.getValue(cual));
    }
}
