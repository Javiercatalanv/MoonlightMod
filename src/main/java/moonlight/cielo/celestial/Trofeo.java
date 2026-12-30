package moonlight.cielo.celestial;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** La efigie de seis alas. Adorna y nada más: queda mirando a quien la pone. */
public final class Trofeo extends HorizontalDirectionalBlock implements EntityBlock {
    private static final MapCodec<Trofeo> CODEC = simpleCodec(Trofeo::new);
    private static final VoxelShape FORMA = box(3, 0, 3, 13, 15.5, 13);

    public Trofeo(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected MapCodec<Trofeo> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> estados) {
        estados.add(FACING);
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
    protected RenderShape getRenderShape(BlockState estado) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos donde, BlockState estado) {
        return new Efigie(donde, estado);
    }

    /** No guarda nada: solo está para que se la dibuje. */
    public static final class Efigie extends BlockEntity {
        public Efigie(BlockPos donde, BlockState estado) {
            super(Reliquias.EFIGIE.get(), donde, estado);
        }
    }
}
