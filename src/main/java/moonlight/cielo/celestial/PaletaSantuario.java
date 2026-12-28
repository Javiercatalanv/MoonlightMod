package moonlight.cielo.celestial;

import moonlight.cielo.logica.celestial.PlanoSantuario.Que;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * PROVISORIO: con qué bloque se hace cada material del plano. Para cambiar cómo se ve el santuario basta cambiar esto: al
 * abrirse la próxima vez se rehace solo, también en los mundos que ya lo tenían.
 */
final class PaletaSantuario {
    private PaletaSantuario() {}

    static BlockState de(Que que, int giro) {
        return switch (que) {
            case AIRE -> Blocks.AIR.defaultBlockState();
            case MARMOL -> Blocks.QUARTZ_BLOCK.defaultBlockState();
            case MARMOL_LISO -> Blocks.SMOOTH_QUARTZ.defaultBlockState();
            case LADRILLO -> Blocks.QUARTZ_BRICKS.defaultBlockState();
            case COLUMNA -> Blocks.QUARTZ_PILLAR.defaultBlockState();
            case CINCELADO -> Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState();
            case ORO -> Blocks.GOLD_BLOCK.defaultBlockState();
            case LUZ -> Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            case LOSA -> Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
            case ESCALERA -> escalera(giro);
            case ESCALERA_ALTA -> escalera(giro).setValue(StairBlock.HALF, Half.TOP);
            case ROCA -> Blocks.CALCITE.defaultBlockState();
            case SELLO -> sello(false);
            case ALTAR -> Celestial.ALTAR.get().defaultBlockState();
        };
    }

    private static BlockState escalera(int giro) {
        return Blocks.QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.from2DDataValue(giro));
    }

    /** Las caras de un obelisco, apagadas o encendidas. */
    static BlockState sello(boolean encendido) {
        return Blocks.WAXED_COPPER_BULB.defaultBlockState().setValue(BlockStateProperties.LIT, encendido);
    }

    static boolean esSello(BlockState estado) {
        return estado.is(sello(false).getBlock());
    }

    static final int SIN_AVISOS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
}
