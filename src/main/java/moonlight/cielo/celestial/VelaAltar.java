package moonlight.cielo.celestial;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Soporte de dibujo sin inventario, ticker, datos persistentes ni paquetes adicionales. */
public final class VelaAltar extends BlockEntity {
    public VelaAltar(BlockPos pos, BlockState estado) {
        super(Celestial.VELA.get(), pos, estado);
    }
}
