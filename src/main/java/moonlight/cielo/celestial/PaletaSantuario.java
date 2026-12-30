package moonlight.cielo.celestial;

import moonlight.cielo.logica.celestial.PlanoSantuario.Pieza;
import moonlight.cielo.logica.celestial.PlanoSantuario.Que;
import static moonlight.cielo.celestial.MaterialesSantuario.*;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * Con qué bloque se hace cada material del plano. Para cambiar cómo se ve el santuario basta cambiar esto: al
 * abrirse la próxima vez se rehace solo, también en los mundos que ya lo tenían.
 */
final class PaletaSantuario {
    private PaletaSantuario() {}

    static BlockState de(Pieza pieza) {
        Que que=pieza.que();
        int giro=pieza.giro();
        if (pieza.y()==-1 && (que==Que.LUZ || que==Que.MARMOL_LISO || que==Que.LADRILLO)) {
            int x=pieza.x(),z=pieza.z();
            int gema=UnionesSantuario.gema(x,z);
            if (gema>=0 && que==Que.LUZ) return GLIFO.get().defaultBlockState().setValue(Glifo.GEMA,gema);
            int tramos=UnionesSantuario.tramos(x,z);
            if (tramos>=0) return TRAZO.get().defaultBlockState().setValue(Trazo.MASCARA,tramos);
            if (que==Que.MARMOL_LISO && x*x+z*z<46*46) return FIRME.get().defaultBlockState();
        }
        if (que == Que.COLUMNA) return MaterialesSantuario.COLUMNA.get().unir(
            UnionesSantuario.columna(pieza,1), UnionesSantuario.columna(pieza,-1));
        return de(que,giro);
    }

    // Materiales sin decoración de suelo para las ruinas del Mar de la Luna.
    static BlockState de(Que que, int giro) {
        return switch (que) {
            case AIRE -> Blocks.AIR.defaultBlockState();
            case MARMOL -> MaterialesSantuario.MARMOL.get().defaultBlockState();
            case MARMOL_LISO -> MaterialesSantuario.PULIDO.get().defaultBlockState();
            case LADRILLO -> MaterialesSantuario.LADRILLO.get().defaultBlockState();
            case COLUMNA -> MaterialesSantuario.COLUMNA.get().defaultBlockState();
            case CINCELADO -> MaterialesSantuario.TALLADO.get().defaultBlockState();
            case ORO -> MaterialesSantuario.ORO.get().defaultBlockState();
            case LUZ -> MaterialesSantuario.LUZ.get().defaultBlockState();
            case LOSA -> MaterialesSantuario.LOSA_PULIDA.get().defaultBlockState();
            case ESCALERA -> escalera(giro);
            case ESCALERA_ALTA -> escalera(giro).setValue(StairBlock.HALF, Half.TOP);
            case ROCA -> MaterialesSantuario.ROCA.get().defaultBlockState();
            case SELLO -> sello(false);
            case NOCHE -> MaterialesSantuario.FIRME.get().defaultBlockState();
            case TURQUESA -> Blocks.SEA_LANTERN.defaultBlockState();
            case CRISTAL -> Blocks.CYAN_STAINED_GLASS.defaultBlockState();
            case CADENA -> Blocks.CHAIN.defaultBlockState();
            case FOLLAJE -> Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
            case FLOR -> Blocks.AMETHYST_BLOCK.defaultBlockState();
            case ALTAR -> Celestial.ALTAR.get().defaultBlockState();
            case TRONO -> Blocks.BARRIER.defaultBlockState();
            case CLARIDAD -> Blocks.LIGHT.defaultBlockState();
        };
    }

    private static BlockState escalera(int giro) {
        return MaterialesSantuario.ESCALERA_PULIDA.get().defaultBlockState().setValue(StairBlock.FACING, Direction.from2DDataValue(giro));
    }

    /** Las caras de un obelisco, apagadas o encendidas. */
    static BlockState sello(boolean encendido) {
        return MaterialesSantuario.SELLO.get().defaultBlockState().setValue(BlockStateProperties.LIT, encendido);
    }

    static boolean esSello(BlockState estado) {
        return estado.is(sello(false).getBlock());
    }

    static final int SIN_AVISOS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
}
