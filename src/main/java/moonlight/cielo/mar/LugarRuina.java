package moonlight.cielo.mar;

import com.mojang.serialization.MapCodec;
import java.util.stream.Stream;
import moonlight.cielo.logica.mar.Reparto;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/** Dónde le toca a la ruina pequeña, según `Reparto`. Reemplaza el azar de Minecraft, que no se puede consultar desde otro trozo. */
public final class LugarRuina extends PlacementModifier {
    static final LugarRuina UNICO = new LugarRuina();
    static final MapCodec<LugarRuina> CODEC = MapCodec.unit(UNICO);

    private LugarRuina() {}

    @Override
    public Stream<BlockPos> getPositions(PlacementContext contexto, RandomSource azar, BlockPos trozo) {
        var donde = Reparto.ruina(contexto.getLevel().getSeed(), trozo.getX() >> 4, trozo.getZ() >> 4);
        return donde == null ? Stream.empty() : Stream.of(new BlockPos(donde[0], trozo.getY(), donde[1]));
    }

    @Override
    public PlacementModifierType<?> type() {
        return Mar.LUGAR_RUINA.get();
    }
}
