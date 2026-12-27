package moonlight.cielo.castillo;

import moonlight.cielo.Registro;
import moonlight.cielo.Sonidos;
import moonlight.cielo.mar.Mar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Cada uno de los cuatro pide una ofrenda distinta. */
public final class PedestalBloque extends Block {
    public static final IntegerProperty PIDE = IntegerProperty.create("pide", 0, 3);
    public static final BooleanProperty LLENO = BooleanProperty.create("lleno");
    private static final VoxelShape FORMA = box(2, 0, 2, 14, 14, 14);

    public PedestalBloque(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(PIDE, 0).setValue(LLENO, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> definicion) {
        definicion.add(PIDE, LLENO);
    }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos donde, CollisionContext contexto) {
        return FORMA;
    }

    public static Item ofrenda(int cual) {
        return switch (cual) {
            case 0 -> Mar.CORAZON.get();
            case 1 -> Mar.CRISTAL_ECLIPSE_OBJETO.get();
            case 2 -> Castillos.INSIGNIA.get();
            default -> Mar.SELENITA.get();
        };
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack objeto, BlockState estado, Level mundo, BlockPos donde, Player quien,
        InteractionHand mano, BlockHitResult golpe) {
        if (mano != InteractionHand.MAIN_HAND) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (mundo instanceof ServerLevel servidor) {
            var pide = ofrenda(estado.getValue(PIDE));
            if (estado.getValue(LLENO)) {
                quien.displayClientMessage(Component.translatable("mensaje.moonlight_cielo.pedestal_lleno"), true);
            } else if (objeto.is(pide)) {
                objeto.consume(1, quien);
                servidor.setBlock(donde, estado.setValue(LLENO, true), Block.UPDATE_ALL);
                servidor.playSound(null, donde, Sonidos.FAROL.get(), SoundSource.BLOCKS, 1.5F, 0.7F);
                servidor.sendParticles(ParticleTypes.END_ROD, donde.getX() + 0.5, donde.getY() + 1.1, donde.getZ() + 0.5, 30, 0.2, 0.3, 0.2, 0.05);
                quien.displayClientMessage(Component.translatable("mensaje.moonlight_cielo.pedestal_acepta"), true);
            } else {
                quien.displayClientMessage(Component.translatable("mensaje.moonlight_cielo.pedestal_pide", pide.getDescription()), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(mundo.isClientSide);
    }
}
