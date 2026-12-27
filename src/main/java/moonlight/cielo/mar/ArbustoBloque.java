package moonlight.cielo.mar;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Da frutas estelares. Vive en polvo lunar y solo madura en el Mar de la Luna. */
public final class ArbustoBloque extends Block {
    public static final IntegerProperty EDAD = IntegerProperty.create("edad", 0, 2);
    private static final VoxelShape FORMA = box(2, 0, 2, 14, 13, 14);

    public ArbustoBloque(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(EDAD, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> definicion) {
        definicion.add(EDAD);
    }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos donde, CollisionContext contexto) {
        return FORMA;
    }

    @Override
    protected boolean canSurvive(BlockState estado, LevelReader mundo, BlockPos donde) {
        return mundo.getBlockState(donde.below()).is(Mar.POLVO.get());
    }

    @Override
    protected BlockState updateShape(BlockState estado, Direction lado, BlockState vecino, LevelAccessor mundo, BlockPos donde,
        BlockPos dondeVecino) {
        return lado == Direction.DOWN && !canSurvive(estado, mundo, donde) ? Blocks.AIR.defaultBlockState() : estado;
    }

    @Override
    protected void randomTick(BlockState estado, ServerLevel mundo, BlockPos donde, RandomSource azar) {
        if (estado.getValue(EDAD) < 2 && mundo.dimension() == Mar.LLAVE && azar.nextInt(5) == 0) {
            mundo.setBlock(donde, estado.setValue(EDAD, estado.getValue(EDAD) + 1), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos donde, Player quien, BlockHitResult golpe) {
        if (estado.getValue(EDAD) < 2) return InteractionResult.PASS;
        if (!mundo.isClientSide) {
            popResource(mundo, donde, new ItemStack(Mar.FRUTA.get(), 1 + mundo.random.nextInt(2)));
            mundo.setBlock(donde, estado.setValue(EDAD, 0), Block.UPDATE_ALL);
            mundo.playSound(null, donde, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1F, 1.3F);
        }
        return InteractionResult.sidedSuccess(mundo.isClientSide);
    }
}
