package moonlight.cielo.celestial;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Muestra una cosa. Se pone tocándolo con ella en la mano y se saca con la mano vacía. */
public final class PedestalReliquia extends Block implements EntityBlock {
    private static final VoxelShape FORMA = box(1, 0, 1, 15, 15.4, 15);

    public PedestalReliquia(Properties propiedades) {
        super(propiedades);
    }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos donde, CollisionContext contexto) {
        return FORMA;
    }

    @Override
    protected RenderShape getRenderShape(BlockState estado) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos donde, BlockState estado) {
        return new Vitrina(donde, estado);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack objeto, BlockState estado, Level mundo, BlockPos donde, Player quien, InteractionHand mano, BlockHitResult golpe) {
        if (objeto.isEmpty() || !(mundo.getBlockEntity(donde) instanceof Vitrina vitrina) || !vitrina.que.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!mundo.isClientSide) vitrina.poner(quien.hasInfiniteMaterials() ? objeto.copyWithCount(1) : objeto.split(1));
        return ItemInteractionResult.sidedSuccess(mundo.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos donde, Player quien, BlockHitResult golpe) {
        if (!(mundo.getBlockEntity(donde) instanceof Vitrina vitrina) || vitrina.que.isEmpty()) return InteractionResult.PASS;
        if (!mundo.isClientSide) {
            var que = vitrina.que;
            vitrina.poner(ItemStack.EMPTY);
            quien.getInventory().placeItemBackInInventory(que);
        }
        return InteractionResult.sidedSuccess(mundo.isClientSide);
    }

    @Override
    protected void onRemove(BlockState estado, Level mundo, BlockPos donde, BlockState nuevo, boolean mueve) {
        if (!estado.is(nuevo.getBlock()) && mundo.getBlockEntity(donde) instanceof Vitrina vitrina && !vitrina.que.isEmpty()) {
            Containers.dropItemStack(mundo, donde.getX() + 0.5, donde.getY() + 1, donde.getZ() + 0.5, vitrina.que);
            vitrina.que = ItemStack.EMPTY;
        }
        super.onRemove(estado, mundo, donde, nuevo, mueve);
    }

    public static final class Vitrina extends BlockEntity {
        private ItemStack que = ItemStack.EMPTY;

        public Vitrina(BlockPos donde, BlockState estado) {
            super(Reliquias.VITRINA.get(), donde, estado);
        }

        public ItemStack que() {
            return que;
        }

        private void poner(ItemStack nueva) {
            que = nueva;
            setChanged();
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }

        @Override
        protected void saveAdditional(CompoundTag datos, HolderLookup.Provider registros) {
            super.saveAdditional(datos, registros);
            datos.put("que", que.saveOptional(registros));
        }

        @Override
        protected void loadAdditional(CompoundTag datos, HolderLookup.Provider registros) {
            super.loadAdditional(datos, registros);
            que = ItemStack.parseOptional(registros, datos.getCompound("que"));
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider registros) {
            return saveCustomOnly(registros);
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
