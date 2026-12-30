package moonlight.cielo.cliente.dominio;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/**
 * El modelo de siempre, salvo en los pocos lugares que cubre un trono de los soberanos: ahí se dibuja como otro bloque, o no se dibuja. El bloque
 * sigue estando, con su forma, su luz y lo que hace al tocarlo.
 */
final class ModeloCedido extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<BlockState> COMO = new ModelProperty<>();

    ModeloCedido(BakedModel original) {
        super(original);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter mundo, BlockPos donde, BlockState estado, ModelData datos) {
        var suyos = super.getModelData(mundo, donde, estado, datos);
        var como = DibujoTronos.como(donde, estado);
        return como == null ? suyos : suyos.derive().with(COMO, como).build();
    }

    @Override
    public List<BakedQuad> getQuads(BlockState estado, Direction lado, RandomSource azar, ModelData datos, RenderType tipo) {
        var como = datos.get(COMO);
        if (como == null) return super.getQuads(estado, lado, azar, datos, tipo);
        if (como.isAir()) return List.of();
        return Minecraft.getInstance().getModelManager().getBlockModelShaper().getBlockModel(como).getQuads(como, lado, azar, ModelData.EMPTY, tipo);
    }
}
