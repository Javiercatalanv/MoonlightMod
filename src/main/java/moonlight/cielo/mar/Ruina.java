package moonlight.cielo.mar;

import com.mojang.serialization.Codec;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/** Un círculo de columnas rotas con un cofre al medio. */
public final class Ruina extends Feature<NoneFeatureConfiguration> {
    private static final ResourceKey<LootTable> BOTIN = ResourceKey.create(Registries.LOOT_TABLE, MoonLightCielo.id("chests/ruina"));
    private static final int RADIO = 5;

    Ruina(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> contexto) {
        var mundo = contexto.level();
        var azar = contexto.random();
        var centro = contexto.origin();
        // Solo donde hay suelo de verdad, y no colgando del borde de una isla.
        for (int lado = -1; lado <= 1; lado += 2) {
            if (mundo.isEmptyBlock(centro.offset(3 * lado, -2, 0)) || mundo.isEmptyBlock(centro.offset(0, -2, 3 * lado))) return false;
        }
        var ladrillo = Mar.LADRILLO.get().defaultBlockState();
        for (int x = -RADIO; x <= RADIO; x++) {
            for (int z = -RADIO; z <= RADIO; z++) {
                if (x * x + z * z > RADIO * RADIO + 2) continue;
                for (int y = 0; y < 6; y++) setBlock(mundo, centro.offset(x, y, z), Blocks.AIR.defaultBlockState());
                if (azar.nextInt(6) > 0) setBlock(mundo, centro.offset(x, -1, z), ladrillo);
                for (int y = 2; y < 5 && mundo.isEmptyBlock(centro.offset(x, -y, z)); y++) {
                    setBlock(mundo, centro.offset(x, -y, z), Mar.PIEDRA.get().defaultBlockState());
                }
            }
        }
        for (int n = 0; n < 8; n++) {
            double giro = n * Math.PI / 4;
            var pie = centro.offset((int) Math.round(Math.cos(giro) * 4), 0, (int) Math.round(Math.sin(giro) * 4));
            int alto = 1 + azar.nextInt(5);
            for (int y = 0; y < alto; y++) setBlock(mundo, pie.above(y), ladrillo);
            if (alto == 5) setBlock(mundo, pie.above(alto), Registro.BLOQUE_LUNAR.get().defaultBlockState());
        }
        BlockPos cofre = centro.immutable();
        setBlock(mundo, cofre.below(), ladrillo);
        setBlock(mundo, cofre, Blocks.CHEST.defaultBlockState());
        RandomizableContainer.setBlockEntityLootTable(mundo, azar, cofre, BOTIN);
        return true;
    }
}
