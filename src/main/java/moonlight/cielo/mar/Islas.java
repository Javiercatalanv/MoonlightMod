package moonlight.cielo.mar;

import moonlight.cielo.Memoria;
import moonlight.cielo.Registro;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Lo que siempre está en el mismo lugar: la isla de llegada, el puente y la arena del Eclipse. */
public final class Islas {
    public static final BlockPos LLEGADA = new BlockPos(0, 64, 0);
    public static final BlockPos ALTAR = new BlockPos(0, 64, 50);
    private static final int RADIO_LLEGADA = 11;
    private static final int RADIO_ARENA = 16;
    /** En diagonal, para no cortar el puente. */
    private static final int[][] FAROLES = {{9, 9}, {9, -9}, {-9, 9}, {-9, -9}};
    private static final int ALTO_FAROL = 1;

    private Islas() {}

    static Vec3 llegada() {
        return new Vec3(0.5, 64.1, 5.5);
    }

    /** Se arma una sola vez, cuando entra la primera persona. */
    public static void preparar(ServerLevel mar) {
        var memoria = Memoria.de(mar.getServer());
        if (memoria.hayIsla()) return;
        memoria.armoIsla();
        var azar = RandomSource.create(mar.getSeed());
        isla(mar, LLEGADA, RADIO_LLEGADA, false, azar);
        isla(mar, ALTAR, RADIO_ARENA, true, azar);
        for (int z = LLEGADA.getZ() + RADIO_LLEGADA - 2; z <= ALTAR.getZ() - RADIO_ARENA + 2; z++) {
            for (int x = -2; x <= 2; x++) {
                for (int y = 0; y < 5; y++) pon(mar, new BlockPos(x, 64 + y, z), Blocks.AIR.defaultBlockState());
                pon(mar, new BlockPos(x, 63, z), Mar.LADRILLO.get().defaultBlockState());
                if (Math.abs(x) == 2) pon(mar, new BlockPos(x, 62, z), Mar.LADRILLO.get().defaultBlockState());
            }
            if (z % 6 == 0) for (int x = -2; x <= 2; x += 4) pon(mar, new BlockPos(x, 64, z), Registro.BLOQUE_LUNAR.get().defaultBlockState());
        }
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            if (Mar.esMarco(x, z)) pon(mar, LLEGADA.offset(x, 0, z), Mar.MARCO.get().defaultBlockState());
        }
        Mar.llenar(mar, LLEGADA);
        for (int lado = -1; lado <= 1; lado += 2) for (int fondo = -1; fondo <= 1; fondo += 2) {
            int alto = 2 + azar.nextInt(4);
            for (int y = 0; y < alto; y++) pon(mar, LLEGADA.offset(6 * lado, y, 6 * fondo), Mar.LADRILLO.get().defaultBlockState());
        }
        for (int n = 0; n < 26; n++) {
            var donde = LLEGADA.offset(azar.nextInt(17) - 8, 0, azar.nextInt(17) - 8);
            var que = n % 3 == 0 ? Registro.CRISTAL_COMETA.get().defaultBlockState() : Registro.FLOR_LUNAR.get().defaultBlockState();
            // Que no quede nada en el lugar donde se aparece.
            if (donde.distManhattan(BlockPos.containing(llegada())) > 2 && mar.isEmptyBlock(donde) && que.canSurvive(mar, donde)) pon(mar, donde, que);
        }
        arena(mar, ALTAR);
    }

    /** Si ese lugar es del portal de vuelta: el marco o su centro. */
    static boolean esVuelta(BlockPos donde) {
        int x = donde.getX() - LLEGADA.getX(), z = donde.getZ() - LLEGADA.getZ();
        return donde.getY() == LLEGADA.getY() && (Mar.esMarco(x, z) || Math.abs(x) <= 1 && Math.abs(z) <= 1);
    }

    /** Es la única salida del mar, y allá no se puede encender otra: si algo la rompió, vuelve a estar. */
    static void cuidarVuelta(ServerLevel mar) {
        if (!Memoria.de(mar.getServer()).hayIsla() || !mar.isLoaded(LLEGADA)) return;
        boolean falta = false;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            var donde = LLEGADA.offset(x, 0, z);
            if (Mar.esMarco(x, z)) {
                if (!mar.getBlockState(donde).is(Mar.MARCO.get())) {
                    pon(mar, donde, Mar.MARCO.get().defaultBlockState());
                    falta = true;
                }
            } else if (Math.abs(x) <= 1 && Math.abs(z) <= 1) falta |= !mar.getBlockState(donde).is(Mar.PORTAL.get());
        }
        if (falta) Mar.llenar(mar, LLEGADA);
    }

    private static void isla(ServerLevel mar, BlockPos centro, int radio, boolean arena, RandomSource azar) {
        for (int x = -radio - 3; x <= radio + 3; x++) {
            for (int z = -radio - 3; z <= radio + 3; z++) {
                double lejos = Math.sqrt(x * x + z * z);
                if (lejos > radio + 3) continue;
                for (int y = 0; y < (arena ? 26 : 18); y++) pon(mar, centro.offset(x, y, z), Blocks.AIR.defaultBlockState());
                if (lejos > radio + (arena ? 0.4 : azar.nextDouble())) continue;
                int hondo = 2 + (int) ((radio - lejos) * 0.8 + azar.nextDouble() * 2);
                for (int y = 1; y <= hondo; y++) {
                    BlockState que = y > 2 ? Mar.PIEDRA.get().defaultBlockState()
                        : !arena ? Mar.POLVO.get().defaultBlockState()
                        : (int) lejos % 5 == 4 ? Registro.ROCA_COMETA.get().defaultBlockState() : Mar.LADRILLO.get().defaultBlockState();
                    pon(mar, centro.offset(x, -y, z), que);
                }
            }
        }
    }

    /** Deja el altar y sus faroles como nuevos, aunque alguien haya cavado alrededor. */
    public static void arena(ServerLevel mundo, BlockPos altar) {
        // Lo que el altar recuerda no se borra: antes perder contra él lo dejaba como si nunca lo hubieran vencido.
        if (!mundo.getBlockState(altar).is(Mar.ALTAR.get())) pon(mundo, altar, Mar.ALTAR.get().defaultBlockState());
        for (var farol : faroles(altar)) {
            for (int y = 1; y <= ALTO_FAROL; y++) pon(mundo, farol.below(y), Mar.LADRILLO.get().defaultBlockState());
            pon(mundo, farol, Mar.FAROL.get().defaultBlockState());
        }
    }

    static BlockPos[] faroles(BlockPos altar) {
        var lista = new BlockPos[FAROLES.length];
        for (int n = 0; n < lista.length; n++) lista[n] = altar.offset(FAROLES[n][0], ALTO_FAROL, FAROLES[n][1]);
        return lista;
    }

    public static int encendidos(ServerLevel mundo, BlockPos altar) {
        int cuantos = 0;
        for (var farol : faroles(altar)) {
            var estado = mundo.getBlockState(farol);
            if (estado.is(Mar.FAROL.get()) && estado.getValue(BlockStateProperties.LIT)) cuantos++;
        }
        return cuantos;
    }

    /** Apaga uno al azar de los encendidos y dice cuál. */
    static BlockPos apagarUno(ServerLevel mundo, BlockPos altar, RandomSource azar) {
        var todos = faroles(altar);
        int desde = azar.nextInt(todos.length);
        for (int n = 0; n < todos.length; n++) {
            var farol = todos[(desde + n) % todos.length];
            var estado = mundo.getBlockState(farol);
            if (estado.is(Mar.FAROL.get()) && estado.getValue(BlockStateProperties.LIT)) {
                mundo.setBlock(farol, estado.setValue(BlockStateProperties.LIT, false), Block.UPDATE_ALL);
                return farol;
            }
        }
        return null;
    }

    public static void faroles(ServerLevel mundo, BlockPos altar, boolean luz) {
        for (var farol : faroles(altar)) {
            var estado = mundo.getBlockState(farol);
            if (estado.is(Mar.FAROL.get())) mundo.setBlock(farol, estado.setValue(BlockStateProperties.LIT, luz), Block.UPDATE_ALL);
        }
    }

    private static void pon(ServerLevel mundo, BlockPos donde, BlockState que) {
        if (mundo.getBlockState(donde) != que) mundo.setBlock(donde, que, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
