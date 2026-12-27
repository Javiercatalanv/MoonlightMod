package moonlight.cielo;

import moonlight.cielo.criatura.MedusaEstelar;
import moonlight.cielo.logica.Ciclo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Crece de noche y solo sobre roca de cometa. Ya crecido, a veces nace de él una medusa. */
public final class CristalBloque extends Block {
    public static final IntegerProperty EDAD = IntegerProperty.create("edad", 0, 2);
    private static final VoxelShape[] FORMAS = {box(4, 0, 4, 12, 6, 12), box(3, 0, 3, 13, 11, 13), box(2, 0, 2, 14, 15, 14)};

    public CristalBloque(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(EDAD, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> definicion) {
        definicion.add(EDAD);
    }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos donde, CollisionContext contexto) {
        return FORMAS[estado.getValue(EDAD)];
    }

    @Override
    protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos donde) {
        return mundo.getBlockState(donde.below()).isFaceSturdy(mundo, donde.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState estado, Direction lado, BlockState vecino, LevelAccessor mundo, BlockPos donde,
        BlockPos dondeVecino) {
        return lado == Direction.DOWN && !canSurvive(estado, mundo, donde) ? Blocks.AIR.defaultBlockState() : estado;
    }

    @Override
    protected void randomTick(BlockState estado, ServerLevel mundo, BlockPos donde, RandomSource azar) {
        if (estado.getValue(EDAD) == 2 && azar.nextInt(20) == 0
            && (mundo.dimension() != Level.OVERWORLD || Ciclo.esNoche(mundo.getDayTime()))) MedusaEstelar.nacer(mundo, donde);
        if (estado.getValue(EDAD) < 2 && azar.nextInt(4) == 0 && Ciclo.esNoche(mundo.getDayTime())
            && mundo.getBlockState(donde.below()).is(Registro.ROCA_COMETA.get())) {
            mundo.setBlock(donde, estado.setValue(EDAD, estado.getValue(EDAD) + 1), Block.UPDATE_ALL);
        }
    }
}
