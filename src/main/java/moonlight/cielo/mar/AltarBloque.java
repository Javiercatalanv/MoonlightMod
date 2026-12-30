package moonlight.cielo.mar;

import java.util.ArrayList;
import java.util.List;
import moonlight.cielo.Registro;
import moonlight.cielo.castillo.Ritual;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * La primera vez llama al Eclipse a cambio de un bloque lunar. Una vez vencido, solo vuelve con
 * cuatro cristales del Eclipse puestos alrededor, a cuatro bloques por cada lado.
 */
public final class AltarBloque extends Block {
    public static final BooleanProperty VENCIDO = BooleanProperty.create("vencido");
    /** Los cuatro cristales ya se entregaron, y todavía nadie ha vencido con ellos. */
    public static final BooleanProperty OFRENDA = BooleanProperty.create("ofrenda");
    public static final int LEJOS = 4;

    public AltarBloque(Properties propiedades) {
        super(propiedades);
        registerDefaultState(stateDefinition.any().setValue(VENCIDO, false).setValue(OFRENDA, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> definicion) {
        definicion.add(VENCIDO, OFRENDA);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack objeto, BlockState estado, Level mundo, BlockPos donde, Player quien,
        InteractionHand mano, BlockHitResult golpe) {
        if (mano != InteractionHand.MAIN_HAND) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (mundo instanceof ServerLevel servidor) quien.displayClientMessage(tocar(servidor, donde, estado, objeto, quien), true);
        return ItemInteractionResult.sidedSuccess(mundo.isClientSide);
    }

    private static Component tocar(ServerLevel mundo, BlockPos donde, BlockState estado, ItemStack objeto, Player quien) {
        String dice;
        if (mundo.dimension() != Mar.LLAVE) {
            dice = "altar_aqui_no";
        } else if (mundo.getDifficulty() == Difficulty.PEACEFUL) {
            dice = "altar_pacifico";
        } else if (Ritual.hay(donde)) {
            dice = "altar_ya_esta";
        } else if (estado.getValue(VENCIDO)) {
            return llamar(mundo, donde);
        } else if (!objeto.is(Registro.BLOQUE_LUNAR_OBJETO.get())) {
            dice = "altar_pide";
        } else if (Eclipse.invocar(mundo, donde)) {
            objeto.consume(1, quien);
            dice = "altar_enciende";
        } else {
            dice = "altar_ya_esta";
        }
        return Component.translatable("mensaje.moonlight_cielo." + dice);
    }

    /** Empieza el ritual si están los cuatro; si no, dice cuántos van. */
    static Component llamar(ServerLevel mundo, BlockPos donde) {
        if (mundo.getBlockState(donde).getValue(OFRENDA) && !Eclipse.hay(mundo, donde)) {
            return Component.translatable("mensaje.moonlight_cielo." + (Eclipse.invocar(mundo, donde) ? "altar_ofrenda" : "altar_ya_esta"));
        }
        var hay = cristales(mundo, donde);
        if (hay.size() < 4) return Component.translatable("mensaje.moonlight_cielo.altar_cristales", hay.size(), LEJOS);
        if (Eclipse.hay(mundo, donde)) return Component.translatable("mensaje.moonlight_cielo.altar_ya_esta");
        Ritual.eclipse(mundo, donde, hay);
        return Component.translatable("mensaje.moonlight_cielo.altar_enciende");
    }

    static void anota(ServerLevel mundo, BlockPos altar, boolean ofrenda, boolean vencido) {
        var estado = mundo.getBlockState(altar);
        if (estado.is(Mar.ALTAR.get())) mundo.setBlock(altar, estado.setValue(OFRENDA, ofrenda).setValue(VENCIDO, vencido || estado.getValue(VENCIDO)), Block.UPDATE_ALL);
    }

    /**
     * El Eclipse se fue sin que lo vencieran: los cuatro cristales vuelven a su lugar. Si alguno no cabe no vuelve ninguno, y es
     * el altar el que recuerda que ya se pagaron. Nunca las dos cosas: así no se repiten.
     */
    static void devolver(ServerLevel mundo, BlockPos altar) {
        var estado = mundo.getBlockState(altar);
        if (!estado.is(Mar.ALTAR.get()) || !estado.getValue(OFRENDA)) return;
        for (var lado : Direction.Plane.HORIZONTAL) if (!mundo.getBlockState(altar.relative(lado, LEJOS)).canBeReplaced()) return;
        mundo.setBlock(altar, estado.setValue(OFRENDA, false), Block.UPDATE_ALL);
        for (var lado : Direction.Plane.HORIZONTAL) mundo.setBlock(altar.relative(lado, LEJOS), Mar.CRISTAL_ECLIPSE.get().defaultBlockState(), Block.UPDATE_ALL);
    }

    public static List<BlockPos> cristales(ServerLevel mundo, BlockPos altar) {
        var hallados = new ArrayList<BlockPos>();
        for (var lado : Direction.Plane.HORIZONTAL) {
            var lugar = altar.relative(lado, LEJOS);
            if (mundo.getBlockState(lugar).is(Mar.CRISTAL_ECLIPSE.get())) hallados.add(lugar);
        }
        return hallados;
    }
}
