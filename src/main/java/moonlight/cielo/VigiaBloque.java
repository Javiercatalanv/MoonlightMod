package moonlight.cielo;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;

/** Lanza estrellas contra los fragmentos que van a caer cerca. Se carga con esquirlas de cristal. */
public final class VigiaBloque extends Block {
    public static final int MAXIMO = 8;
    public static final int ALCANCE = 64;
    public static final IntegerProperty CARGA = IntegerProperty.create("carga", 0, MAXIMO);
    private static final VoxelShape FORMA = Shapes.or(box(1, 0, 1, 15, 5, 15), box(4, 5, 4, 12, 16, 12));

    public VigiaBloque(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(CARGA, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> definicion) {
        definicion.add(CARGA);
    }

    @Override
    protected VoxelShape getShape(BlockState estado, BlockGetter mundo, BlockPos donde, CollisionContext contexto) {
        return FORMA;
    }

    @Override
    protected void onPlace(BlockState estado, Level mundo, BlockPos donde, BlockState antes, boolean movido) {
        if (mundo instanceof ServerLevel servidor && servidor.dimension() == Level.OVERWORLD && !antes.is(this)) {
            Memoria.de(servidor.getServer()).vigila(donde, true);
        }
        // Para que tolvas y tubos se enteren de que aquí ahora se puede echar algo.
        if (!antes.is(this)) mundo.invalidateCapabilities(donde);
    }

    @Override
    protected void onRemove(BlockState estado, Level mundo, BlockPos donde, BlockState ahora, boolean movido) {
        if (mundo instanceof ServerLevel servidor && servidor.dimension() == Level.OVERWORLD && !ahora.is(this)) {
            Memoria.de(servidor.getServer()).vigila(donde, false);
        }
        if (!ahora.is(this)) mundo.invalidateCapabilities(donde);
        super.onRemove(estado, mundo, donde, ahora, movido);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack objeto, BlockState estado, Level mundo, BlockPos donde, Player quien,
        InteractionHand mano, BlockHitResult golpe) {
        if (!objeto.is(Registro.ESQUIRLA_CRISTAL.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        int carga = estado.getValue(CARGA);
        if (!mundo.isClientSide && carga < MAXIMO) {
            // Agachado, pone de una vez las que falten.
            int pone = quien.isShiftKeyDown() ? Math.min(MAXIMO - carga, objeto.getCount()) : 1;
            objeto.consume(pone, quien);
            carga += pone;
            cargar(mundo, donde, estado, carga);
        }
        if (!mundo.isClientSide) decir(quien, carga);
        return ItemInteractionResult.sidedSuccess(mundo.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState estado, Level mundo, BlockPos donde, Player quien, BlockHitResult golpe) {
        if (!mundo.isClientSide) decir(quien, estado.getValue(CARGA));
        return InteractionResult.sidedSuccess(mundo.isClientSide);
    }

    private static void cargar(Level mundo, BlockPos donde, BlockState estado, int carga) {
        mundo.setBlock(donde, estado.setValue(CARGA, carga), Block.UPDATE_ALL);
        mundo.playSound(null, donde, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1F, 0.7F + carga * 0.1F);
    }

    static void registrar(RegisterCapabilitiesEvent evento) {
        evento.registerBlock(Capabilities.ItemHandler.BLOCK, (mundo, donde, estado, bloque, lado) -> new Boca(mundo, donde), Registro.VIGIA.get());
    }

    /** Por donde le echan esquirlas las tolvas, desde cualquier lado. Solo entra: la carga no se puede sacar. */
    private record Boca(Level mundo, BlockPos donde) implements IItemHandler {
        private int carga() {
            var estado = mundo.getBlockState(donde);
            return estado.is(Registro.VIGIA.get()) ? estado.getValue(CARGA) : MAXIMO;
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int cual) {
            return new ItemStack(Registro.ESQUIRLA_CRISTAL.get(), carga());
        }

        @Override
        public ItemStack insertItem(int cual, ItemStack objeto, boolean simula) {
            int carga = carga(), entran = isItemValid(cual, objeto) ? Math.min(MAXIMO - carga, objeto.getCount()) : 0;
            if (entran <= 0) return objeto;
            if (!simula) cargar(mundo, donde, mundo.getBlockState(donde), carga + entran);
            return objeto.copyWithCount(objeto.getCount() - entran);
        }

        @Override
        public ItemStack extractItem(int cual, int cuantos, boolean simula) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int cual) {
            return MAXIMO;
        }

        @Override
        public boolean isItemValid(int cual, ItemStack objeto) {
            return objeto.is(Registro.ESQUIRLA_CRISTAL.get());
        }
    }

    private static void decir(Player quien, int carga) {
        quien.displayClientMessage(Component.translatable("mensaje.moonlight_cielo.vigia", carga, MAXIMO, ALCANCE), true);
    }

    /** El más cercano con carga que alcance ese lugar, o nada. Solo cuenta los que están en zonas cargadas. */
    static BlockPos paraProteger(ServerLevel mundo, BlockPos destino) {
        BlockPos mejor = null;
        for (var vigia : Memoria.de(mundo.getServer()).vigias()) {
            double lejos = Math.hypot(vigia.getX() - destino.getX(), vigia.getZ() - destino.getZ());
            if (lejos > ALCANCE || mejor != null && vigia.distSqr(destino) > mejor.distSqr(destino)) continue;
            if (mundo.getChunkSource().getChunkNow(vigia.getX() >> 4, vigia.getZ() >> 4) == null) continue;
            var estado = mundo.getBlockState(vigia);
            if (estado.is(Registro.VIGIA.get()) && estado.getValue(CARGA) > 0) mejor = vigia;
        }
        return mejor;
    }
}
