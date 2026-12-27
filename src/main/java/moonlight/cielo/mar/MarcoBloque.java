package moonlight.cielo.mar;

import moonlight.cielo.Fragmentos;
import moonlight.cielo.Registro;
import moonlight.cielo.Sonidos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Con doce en cuadro y fragmentos de tres cometas distintos se abre el paso al Mar de la Luna. */
public final class MarcoBloque extends Block {
    public MarcoBloque(Properties propiedades) {
        super(propiedades);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack objeto, BlockState estado, Level mundo, BlockPos donde, Player quien,
        InteractionHand mano, BlockHitResult golpe) {
        if (!objeto.is(Registro.FRAGMENTO_COMETA.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (mundo instanceof ServerLevel servidor) {
            int tiene = Fragmentos.distintos(quien.getInventory()).size();
            var falta = Mar.encender(mundo, donde, quien);
            if (falta != null) {
                quien.displayClientMessage(Component.translatable("mensaje.moonlight_cielo." + falta, tiene), true);
            } else {
                mundo.playSound(null, donde, Sonidos.PORTAL.get(), SoundSource.BLOCKS, 1.5F, 1F);
                servidor.sendParticles(ParticleTypes.END_ROD, donde.getX() + 0.5, donde.getY() + 1.2, donde.getZ() + 0.5, 120, 1.6, 0.6, 1.6, 0.08);
            }
        }
        return ItemInteractionResult.sidedSuccess(mundo.isClientSide);
    }
}
