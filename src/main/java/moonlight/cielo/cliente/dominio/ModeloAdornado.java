package moonlight.cielo.cliente.dominio;

import java.util.List;
import moonlight.cielo.logica.dominio.Sitio;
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
 * El modelo de siempre, salvo en los lugares del índice. Se pregunta una sola vez por bloque, cuando se arma la malla de su sección: después
 * es parte de ella y no cuesta nada por cuadro. En la mano, en el inventario o en cualquier otro lugar no hay datos y sale el original.
 */
final class ModeloAdornado extends BakedModelWrapper<BakedModel> {
    private static final ModelProperty<Adorno> ADORNO = new ModelProperty<>();

    ModeloAdornado(BakedModel original) {
        super(original);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter mundo, BlockPos donde, BlockState estado, ModelData datos) {
        var suyos = super.getModelData(mundo, donde, estado, datos);
        var adorno = Acabados.en(donde);
        if (adorno == null) adorno = Construidos.en(donde);
        return adorno == null || !adorno.vale(mundo, estado) ? suyos : suyos.derive().with(ADORNO, adorno).build();
    }

    @Override
    public List<BakedQuad> getQuads(BlockState estado, Direction lado, RandomSource azar, ModelData datos, RenderType tipo) {
        var original = super.getQuads(estado, lado, azar, datos, tipo);
        var adorno = datos.get(ADORNO);
        // Si aquí no iba nada, tampoco va el acabado: nunca se agrega una cara, solo se cambia la que estaba.
        if (adorno == null || original.isEmpty()) return original;
        int cara = lado == null ? Sitio.ENTERO : lado.get3DDataValue(), pieza = adorno.pieza(cara);
        var suyas = pieza < 0 ? List.<BakedQuad>of() : Acabados.pieza(pieza, Sitio.vueltas(cara));
        return suyas.isEmpty() ? original : suyas;
    }
}
