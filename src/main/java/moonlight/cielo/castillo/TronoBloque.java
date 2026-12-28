package moonlight.cielo.castillo;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Tocarlo despierta al Moon King. Una vez vencido, hay que llenar los cuatro pedestales de su
 * castillo y derrotar a su guardia para que vuelva.
 */
public final class TronoBloque extends Block {
    public static final BooleanProperty VENCIDO = BooleanProperty.create("vencido");
    private static final VoxelShape FORMA = Shapes.or(box(1, 0, 1, 15, 8, 15), box(1, 8, 12, 15, 16, 15));
    /** Los pedestales están en el crucero, a 23 bloques del trono. */
    private static final int BUSCA = 25;

    public TronoBloque(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(VENCIDO, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> definicion) {
        definicion.add(VENCIDO);
    }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos donde, CollisionContext contexto) {
        return FORMA;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos donde, Player quien, BlockHitResult golpe) {
        if (mundo instanceof ServerLevel servidor) quien.displayClientMessage(tocar(servidor, donde, estado), true);
        return InteractionResult.sidedSuccess(mundo.isClientSide);
    }

    @Override
    public void animateTick(BlockState estado, Level mundo, BlockPos pos, net.minecraft.util.RandomSource azar) {
        boolean paz = estado.getValue(VENCIDO);
        if (paz || azar.nextBoolean()) {
            mundo.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD, pos.getX() + azar.nextDouble() * 6 - 2.5,
                pos.getY() + azar.nextDouble() * 4, pos.getZ() + azar.nextDouble() * 6 - 2.5, 0, paz ? 0.04 : 0.009, 0);
        }
        if (!paz && azar.nextInt(190) == 0)
            mundo.playLocalSound(pos.getX(), pos.getY(), pos.getZ(), moonlight.cielo.Sonidos.CORO.get(),
                net.minecraft.sounds.SoundSource.AMBIENT, 0.55F, 1, false);
    }

    static Component tocar(ServerLevel mundo, BlockPos donde, BlockState estado) {
        String dice;
        if (mundo.getDifficulty() == Difficulty.PEACEFUL) {
            dice = "altar_pacifico";
        } else if (Ritual.hay(donde) || MoonKing.hay(mundo, donde)) {
            dice = "trono_ocupado";
        } else if (!estado.getValue(VENCIDO)) {
            MoonKing.invocar(mundo, donde);
            dice = "trono_despierta";
        } else {
            var pedestales = pedestales(mundo, donde);
            long llenos = pedestales.stream().filter(p -> mundo.getBlockState(p).getValue(PedestalBloque.LLENO)).count();
            if (pedestales.isEmpty() || llenos < pedestales.size()) {
                return Component.translatable("mensaje.moonlight_cielo.trono_ofrendas", llenos, Math.max(4, pedestales.size()));
            }
            Ritual.guardia(mundo, donde, pedestales);
            dice = "trono_guardia";
        }
        return Component.translatable("mensaje.moonlight_cielo." + dice);
    }

    static List<BlockPos> pedestales(ServerLevel mundo, BlockPos trono) {
        var hallados = new ArrayList<BlockPos>();
        for (var donde : BlockPos.betweenClosed(trono.offset(-BUSCA, -5, -BUSCA), trono.offset(BUSCA, 2, BUSCA))) {
            if (mundo.getBlockState(donde).is(Castillos.PEDESTAL.get())) hallados.add(donde.immutable());
        }
        return hallados;
    }
}
