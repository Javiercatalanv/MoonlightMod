package moonlight.cielo.mar;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Cuatro alrededor del altar traen de vuelta al Eclipse. */
public final class CristalEclipseBloque extends Block {
    private static final VoxelShape FORMA = box(3, 0, 3, 13, 16, 13);

    public CristalEclipseBloque(Properties propiedades) {
        super(propiedades);
    }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos donde, CollisionContext contexto) {
        return FORMA;
    }

    @Override
    public void animateTick(BlockState estado, Level mundo, BlockPos donde, RandomSource azar) {
        if (azar.nextInt(4) == 0) {
            mundo.addParticle(ParticleTypes.WITCH, donde.getX() + azar.nextDouble(), donde.getY() + 0.6 + azar.nextDouble() * 0.6,
                donde.getZ() + azar.nextDouble(), 0, 0.02, 0);
        }
    }
}
