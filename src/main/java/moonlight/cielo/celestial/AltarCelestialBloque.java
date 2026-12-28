package moonlight.cielo.celestial;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Afuera, en el Mar de la Luna, despierta la corona y abre el paso. Adentro, frente al trono, sirve para invocar a Aelyra y
 * para volver. Lo que hace en cada caso lo decide `Acceso`.
 */
public final class AltarCelestialBloque extends Block implements net.minecraft.world.level.block.EntityBlock {
    @Override public VelaAltar newBlockEntity(BlockPos pos, BlockState estado) {
        return new VelaAltar(pos, estado);
    }
    /** Afuera: el paso está abierto y se puede entrar tocándolo. */
    public static final BooleanProperty ABIERTO = BooleanProperty.create("abierto");

    public AltarCelestialBloque(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(ABIERTO, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> definicion) {
        definicion.add(ABIERTO);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack objeto, BlockState estado, Level mundo, BlockPos donde, Player quien,
        InteractionHand mano, BlockHitResult golpe) {
        if (mano != InteractionHand.MAIN_HAND) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (quien instanceof ServerPlayer jugador) {
            var dice = Acceso.tocar(jugador, donde, objeto);
            if (dice != null) jugador.displayClientMessage(dice, true);
        }
        return ItemInteractionResult.sidedSuccess(mundo.isClientSide);
    }
}
