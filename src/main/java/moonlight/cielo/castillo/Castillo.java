package moonlight.cielo.castillo;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Dónde aparece un castillo: lejos de la isla de llegada, siempre a la misma altura y mirando a cualquier lado. */
public final class Castillo extends Structure {
    public static final MapCodec<Castillo> CODEC = simpleCodec(Castillo::new);
    static final int ALTURA = 72;
    private static final int LEJOS_DE_LLEGADA = 190;
    /** El centro de la isla, contado desde la puerta. */
    static final int CENTRO = 31;

    Castillo(StructureSettings ajustes) {
        super(ajustes);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext contexto) {
        var medio = contexto.chunkPos().getMiddleBlockPosition(ALTURA);
        if (Math.hypot(medio.getX(), medio.getZ() - 30) < LEJOS_DE_LLEGADA) return Optional.empty();
        var giro = Rotation.getRandom(contexto.random());
        int variante = contexto.random().nextInt(3);
        var puerta = medio.subtract(new BlockPos(0, 0, CENTRO).rotate(giro));
        return Optional.of(new GenerationStub(medio, piezas -> piezas.addPiece(new CastilloPieza(puerta, giro, variante))));
    }

    @Override
    public StructureType<?> type() {
        return Castillos.CASTILLO.get();
    }
}
