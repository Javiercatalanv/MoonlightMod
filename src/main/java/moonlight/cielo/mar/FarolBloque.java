package moonlight.cielo.mar;

import moonlight.cielo.Sonidos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** Una estrella que el Eclipse apaga y que se vuelve a encender con la mano. */
public final class FarolBloque extends Block {
    public FarolBloque(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> definicion) {
        definicion.add(BlockStateProperties.LIT);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos donde, Player quien, BlockHitResult golpe) {
        if (estado.getValue(BlockStateProperties.LIT)) return InteractionResult.PASS;
        if (mundo instanceof ServerLevel servidor) {
            servidor.setBlock(donde, estado.setValue(BlockStateProperties.LIT, true), Block.UPDATE_ALL);
            Eclipse.ayudo(servidor, donde, quien.getUUID());
            servidor.playSound(null, donde, Sonidos.FAROL.get(), SoundSource.BLOCKS, 2F, 1F);
            servidor.sendParticles(ParticleTypes.END_ROD, donde.getX() + 0.5, donde.getY() + 0.5, donde.getZ() + 0.5, 40, 0.4, 0.4, 0.4, 0.1);
        }
        return InteractionResult.sidedSuccess(mundo.isClientSide);
    }
}
