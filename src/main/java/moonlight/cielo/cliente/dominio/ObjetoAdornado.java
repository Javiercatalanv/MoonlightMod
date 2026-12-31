package moonlight.cielo.cliente.dominio;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import moonlight.cielo.Marcas;
import moonlight.cielo.logica.dominio.Acabado;
import moonlight.cielo.logica.dominio.Sitio;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;

/** El bloque en la mano y en el inventario. Una pila sin acabado usa el modelo de siempre; una con acabado, el mismo cubo con su dibujo en los costados. */
final class ObjetoAdornado extends BakedModelWrapper<BakedModel> {
    private final Map<Acabado, BakedModel> vestidos = new ConcurrentHashMap<>();
    private final ItemOverrides elige = new ItemOverrides() {
        @Override
        public BakedModel resolve(BakedModel modelo, ItemStack pila, ClientLevel mundo, LivingEntity quien, int semilla) {
            var lleva = pila.get(Marcas.LLEVA.get());
            // La cadena se muestra como un dibujo plano: ahí solo lo dice el texto.
            if (lleva != null && !lleva.entero() && Acabados.pieza(lleva.nombre) >= 0) return vestidos.computeIfAbsent(lleva, cual -> new Vestido(originalModel, cual));
            return originalModel.getOverrides().resolve(originalModel, pila, mundo, quien, semilla);
        }
    };

    ObjetoAdornado(BakedModel original) {
        super(original);
    }

    @Override
    public ItemOverrides getOverrides() {
        return elige;
    }

    private static final class Vestido extends BakedModelWrapper<BakedModel> {
        private final Acabado acabado;

        Vestido(BakedModel original, Acabado acabado) {
            super(original);
            this.acabado = acabado;
        }

        @Override
        public List<BakedQuad> getQuads(BlockState estado, Direction lado, RandomSource azar) {
            return caras(lado, super.getQuads(estado, lado, azar));
        }

        @Override
        public List<BakedQuad> getQuads(BlockState estado, Direction lado, RandomSource azar, ModelData datos, RenderType tipo) {
            return caras(lado, super.getQuads(estado, lado, azar, datos, tipo));
        }

        private List<BakedQuad> caras(Direction lado, List<BakedQuad> original) {
            if (lado == null || lado.getAxis().isVertical() || original.isEmpty()) return original;
            var suyas = Acabados.pieza(Acabados.pieza(acabado.nombre), Sitio.vueltas(lado.get3DDataValue()));
            return suyas.isEmpty() ? original : suyas;
        }

        // Sin esto Minecraft volvería a pedirle las caras al original.
        @Override
        public BakedModel applyTransform(ItemDisplayContext como, PoseStack pose, boolean izquierda) {
            super.applyTransform(como, pose, izquierda);
            return this;
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack pila, boolean fabulosa) {
            return List.of(this);
        }
    }
}
