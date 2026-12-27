package moonlight.cielo.mar;

import moonlight.cielo.Registro;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** De ida lleva a la isla de llegada; de vuelta, al portal por el que cada persona entró. */
public final class PortalBloque extends Block implements Portal {
    private static final VoxelShape FORMA = box(0, 6, 0, 16, 12, 16);

    public PortalBloque(Properties propiedades) {
        super(propiedades);
    }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos donde, CollisionContext contexto) {
        return FORMA;
    }

    @Override
    protected BlockState updateShape(BlockState estado, Direction lado, BlockState vecino, LevelAccessor mundo, BlockPos donde,
        BlockPos dondeVecino) {
        return lado.getAxis().isVertical() || vecino.is(this) || vecino.is(Mar.MARCO.get()) ? estado : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected void entityInside(BlockState estado, Level mundo, BlockPos donde, Entity quien) {
        if (quien.canUsePortal(false)) quien.setAsInsidePortal(this, donde);
    }

    @Override
    public int getPortalTransitionTime(ServerLevel mundo, Entity quien) {
        return quien instanceof Player persona && !persona.getAbilities().invulnerable ? 50 : 1;
    }

    @Override
    public DimensionTransition getPortalDestination(ServerLevel mundo, Entity quien, BlockPos donde) {
        boolean vuelve = mundo.dimension() == Mar.LLAVE;
        var destino = mundo.getServer().getLevel(vuelve ? Level.OVERWORLD : Mar.LLAVE);
        if (destino == null) return null;
        Vec3 lugar;
        if (vuelve) {
            var casa = quien.hasData(Registro.REGRESO) ? quien.getData(Registro.REGRESO) : destino.getSharedSpawnPos().above();
            lugar = Vec3.atBottomCenterOf(casa);
        } else {
            if (quien instanceof ServerPlayer jugador) jugador.setData(Registro.REGRESO, donde.immutable());
            Islas.preparar(destino);
            lugar = Islas.llegada();
        }
        return new DimensionTransition(destino, lugar, Vec3.ZERO, vuelve ? quien.getYRot() : 0, 0,
            DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }

    @Override
    public Transition getLocalTransition() {
        return Transition.CONFUSION;
    }

    @Override
    public void animateTick(BlockState estado, Level mundo, BlockPos donde, RandomSource azar) {
        if (azar.nextInt(3) == 0) {
            mundo.addParticle(ParticleTypes.END_ROD, donde.getX() + azar.nextDouble(), donde.getY() + 0.8, donde.getZ() + azar.nextDouble(),
                0, 0.03 + azar.nextDouble() * 0.04, 0);
        }
    }
}
