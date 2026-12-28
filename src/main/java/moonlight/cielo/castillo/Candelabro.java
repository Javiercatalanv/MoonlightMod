package moonlight.cielo.castillo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class Candelabro extends Block {
    private static final VoxelShape FORMA = box(2, 0, 5, 14, 16, 11);
    Candelabro(Properties p) { super(p); }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos pos, CollisionContext ctx) {
        return FORMA;
    }

    @Override
    public void animateTick(BlockState estado, Level mundo, BlockPos pos, RandomSource azar) {
        if (azar.nextInt(4) != 0) return;
        int lado = azar.nextInt(3) - 1;
        mundo.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5 + lado * 0.3125,
            pos.getY() + (lado == 0 ? 1 : 0.81), pos.getZ() + 0.5, 0, 0.007, 0);
    }
}
