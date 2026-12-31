package moonlight.cielo.mar;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/** Como la cuadrícula de Minecraft, pero lejos de varias estructuras a la vez: la suya solo deja nombrar una. */
@SuppressWarnings("deprecation")
public final class ColocacionVestigios extends RandomSpreadStructurePlacement {
    static final MapCodec<ColocacionVestigios> CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
        Codec.intRange(0, Integer.MAX_VALUE).fieldOf("salt").forGetter(c -> c.sal),
        Codec.intRange(1, 4096).fieldOf("spacing").forGetter(c -> c.spacing()),
        Codec.intRange(0, 4096).fieldOf("separation").forGetter(c -> c.separation()),
        ExclusionZone.CODEC.listOf().fieldOf("lejos_de").forGetter(c -> c.lejosDe)).apply(b, ColocacionVestigios::new));

    private final int sal;
    private final List<ExclusionZone> lejosDe;

    private ColocacionVestigios(int sal, int cuadro, int separados, List<ExclusionZone> lejosDe) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1F, sal, Optional.empty(), cuadro, separados, RandomSpreadType.LINEAR);
        this.sal = sal;
        this.lejosDe = lejosDe;
    }

    @Override
    public boolean applyInteractionsWithOtherStructures(ChunkGeneratorStructureState estado, int x, int z) {
        for (var otra : lejosDe) if (estado.hasStructureChunkInRange(otra.otherSet(), x, z, otra.chunkCount())) return false;
        return super.applyInteractionsWithOtherStructures(estado, x, z);
    }

    @Override
    public StructurePlacementType<?> type() {
        return Mar.COLOCACION_VESTIGIOS.get();
    }
}
