package moonlight.cielo.mar;

import com.mojang.serialization.Codec;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.logica.mar.Reparto;
import moonlight.cielo.logica.mar.SelectorHuellas;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** Las seis huellas chicas: sin cofres ni minerales. Cada una cabe entera en su trozo, y cede el lugar a todo lo demás. */
public final class Huella extends Feature<NoneFeatureConfiguration> {
    private static final int DE_LOS_VESTIGIOS = 8, ORILLA = 1;

    Huella(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> contexto) {
        var mundo = contexto.level();
        var trozo = new ChunkPos(contexto.origin());
        var plan = SelectorHuellas.proponer(mundo.getSeed(), trozo.x, trozo.z, false, Reparto.HUELLA).orElse(null);
        if (plan == null) return false;
        int x0 = trozo.getMinBlockX() + plan.x(), z0 = trozo.getMinBlockZ() + plan.z(), x1 = x0 + plan.ancho() - 1, z1 = z0 + plan.fondo() - 1;
        if (Reparto.cercaDeLlegada(x0, z0) || Reparto.cercaDeRuina(mundo.getSeed(), x0, z0, x1, z1, DE_LOS_VESTIGIOS)) return false;
        int piso = Terreno.suelo(mundo.getLevel().getChunkSource().randomState(), trozo.getMinBlockX(), trozo.getMinBlockZ(), 16)
            .apoya(plan.x(), plan.z(), plan.ancho(), plan.fondo(), plan.cimientos(), ORILLA);
        if (piso < 0) return false;
        var caja = new BoundingBox(x0, piso - plan.cimientos(), z0, x1, piso - plan.cimientos() + plan.alto() - 1, z1);
        if (reservado(mundo, trozo, caja) || !natural(mundo, caja, piso)) return false;
        var plantilla = mundo.getLevel().getStructureManager().get(MoonLightCielo.id(plan.ruta())).orElse(null);
        if (plantilla == null) return false;
        Vestigios.despejar(mundo, caja);
        var origen = new BlockPos(trozo.getMinBlockX() + plan.origenX(), caja.minY(), trozo.getMinBlockZ() + plan.origenZ());
        return plantilla.placeInWorld(mundo, origen, origen, Vestigios.ajustes(Rotation.values()[plan.giro()]).setBoundingBox(caja), contexto.random(), Block.UPDATE_CLIENTS);
    }

    /** Si alguna estructura llega cerca. Si no se puede saber, se da por reservado. */
    private static boolean reservado(WorldGenLevel mundo, ChunkPos trozo, BoundingBox caja) {
        var lejos = caja.inflatedBy(DE_LOS_VESTIGIOS);
        for (int x = trozo.x - 1; x <= trozo.x + 1; x++) for (int z = trozo.z - 1; z <= trozo.z + 1; z++) {
            for (var hay : mundo.getChunk(x, z, ChunkStatus.STRUCTURE_REFERENCES).getAllReferences().entrySet()) for (long cual : hay.getValue()) {
                var empieza = new ChunkPos(cual);
                if (empieza.getChessboardDistance(trozo) > 8) return true;
                var inicio = mundo.getChunk(empieza.x, empieza.z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(hay.getKey());
                if (inicio != null && inicio.isValid() && inicio.getBoundingBox().intersects(lejos)) return true;
            }
        }
        return false;
    }

    /**
     * Lo que se va a cambiar es solo polvo, piedra, aire o lo que crece. Los minerales nunca están en las dos capas de arriba: debajo sí puede
     * haber, y no importa. Mirarlo haría que el resultado dependiera de qué trozo se genera primero.
     */
    private static boolean natural(WorldGenLevel mundo, BoundingBox caja, int piso) {
        for (var donde : BlockPos.betweenClosed(caja.minX(), caja.minY(), caja.minZ(), caja.maxX(), caja.maxY(), caja.maxZ())) {
            var estado = mundo.getBlockState(donde);
            if (estado.isAir() || Vestigios.crece(estado)) continue;
            if (donde.getY() >= piso || !estado.is(Mar.POLVO.get()) && !estado.is(Mar.PIEDRA.get())) return false;
        }
        return true;
    }
}
