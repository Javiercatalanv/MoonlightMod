package moonlight.cielo.libro;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Donde se agregan las hojas al libro. Mira hacia quien lo lee. */
public final class AtrilBloque extends HorizontalDirectionalBlock {
    private static final MapCodec<AtrilBloque> CODEC = simpleCodec(AtrilBloque::new);
    private static final VoxelShape FORMA = Shapes.or(box(2, 0, 2, 14, 2, 14), box(5, 2, 5, 11, 11, 11), box(0, 10, 0, 16, 15, 16));

    public AtrilBloque(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<AtrilBloque> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> definicion) {
        definicion.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext contexto) {
        return defaultBlockState().setValue(FACING, contexto.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos donde, CollisionContext contexto) {
        return FORMA;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos donde, Player quien, BlockHitResult golpe) {
        if (quien instanceof ServerPlayer jugador) Libro.agregar(jugador, donde);
        return InteractionResult.sidedSuccess(mundo.isClientSide);
    }

    /** Las letras flotan hacia las páginas. */
    @Override
    public void animateTick(BlockState estado, Level mundo, BlockPos donde, RandomSource azar) {
        for (int n = 0; n < 2; n++) {
            mundo.addParticle(ParticleTypes.ENCHANT, donde.getX() + 0.5, donde.getY() + 1.9, donde.getZ() + 0.5,
                azar.nextDouble() * 3 - 1.5, azar.nextDouble() - 0.6, azar.nextDouble() * 3 - 1.5);
        }
    }
}
