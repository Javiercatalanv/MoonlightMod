package moonlight.cielo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Se usa de noche y a cielo abierto. */
public final class TelescopioBloque extends Block {
    public static final DirectionProperty HACIA = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape FORMA = box(2, 0, 2, 14, 16, 14);

    public TelescopioBloque(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(HACIA, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> definicion) {
        definicion.add(HACIA);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext contexto) {
        return defaultBlockState().setValue(HACIA, contexto.getHorizontalDirection());
    }

    @Override
    protected BlockState rotate(BlockState estado, Rotation giro) {
        return estado.setValue(HACIA, giro.rotate(estado.getValue(HACIA)));
    }

    @Override
    protected BlockState mirror(BlockState estado, Mirror espejo) {
        return estado.rotate(espejo.getRotation(estado.getValue(HACIA)));
    }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos donde, CollisionContext contexto) {
        return FORMA;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos donde, Player persona, BlockHitResult golpe) {
        if (persona instanceof ServerPlayer jugador) Observatorio.mirar(jugador, donde);
        return InteractionResult.sidedSuccess(mundo.isClientSide);
    }
}
