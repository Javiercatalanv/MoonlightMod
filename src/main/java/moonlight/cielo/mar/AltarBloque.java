package moonlight.cielo.mar;

import moonlight.cielo.Registro;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Llama al Eclipse a cambio de un bloque lunar. */
public final class AltarBloque extends Block {
    public AltarBloque(Properties propiedades) {
        super(propiedades);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack objeto, BlockState estado, Level mundo, BlockPos donde, Player quien,
        InteractionHand mano, BlockHitResult golpe) {
        if (mano != InteractionHand.MAIN_HAND) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (mundo instanceof ServerLevel servidor) {
            String dice;
            if (!objeto.is(Registro.BLOQUE_LUNAR_OBJETO.get())) {
                dice = "altar_pide";
            } else if (servidor.dimension() != Mar.LLAVE) {
                dice = "altar_aqui_no";
            } else if (servidor.getDifficulty() == Difficulty.PEACEFUL) {
                dice = "altar_pacifico";
            } else if (Eclipse.invocar(servidor, donde)) {
                objeto.consume(1, quien);
                dice = "altar_enciende";
            } else {
                dice = "altar_ya_esta";
            }
            quien.displayClientMessage(Component.translatable("mensaje.moonlight_cielo." + dice), true);
        }
        return ItemInteractionResult.sidedSuccess(mundo.isClientSide);
    }
}
