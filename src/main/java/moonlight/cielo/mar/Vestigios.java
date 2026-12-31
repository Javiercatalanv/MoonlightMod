package moonlight.cielo.mar;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.Optional;
import java.util.SplittableRandom;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import moonlight.cielo.logica.mar.Reparto;
import moonlight.cielo.logica.mar.SelectorVestigios;
import moonlight.cielo.logica.mar.SelectorVestigios.Eleccion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * Los cinco vestigios grandes del Mar de la Luna. Qué toca lo dice `SelectorVestigios`, una sola vez por candidato. Aquí se busca un lugar donde se
 * apoye entero, y Minecraft guarda la pieza con el mundo y pone en cada trozo solo su parte.
 */
public final class Vestigios extends Structure {
    static final MapCodec<Vestigios> CODEC = simpleCodec(Vestigios::new);
    public static final ResourceKey<Structure> CUAL = ResourceKey.create(Registries.STRUCTURE, MoonLightCielo.id("vestigio"));
    /** La planta entera cabe en cuatro trozos: así, al poner cada parte, los otros tres están a la vista. */
    private static final int VENTANA = 32;
    /** Isla que queda alrededor para llegar a pie, y lo que se separa de la ruina pequeña. */
    private static final int ORILLA = 2, DE_LA_RUINA = 16;

    /** Por qué no salió, o que salió. */
    public enum Destino { SALE, LLEGADA, TERRENO, RUINA }

    /** Lo que se decidió para un candidato. `esquina` es la menor de la caja, con la base incluida. */
    public record Plan(Eleccion eleccion, Destino destino, BlockPos esquina) {
        /** Desde dónde se pone la plantilla, que gira sobre su primera celda. */
        BlockPos origen() {
            int g = eleccion.cuartos(), hasta = eleccion.ancho() - 1;
            return esquina.offset(g == 1 || g == 2 ? hasta : 0, 0, g >= 2 ? hasta : 0);
        }
    }

    private Vestigios(StructureSettings ajustes) {
        super(ajustes);
    }

    /** Sale solo de la semilla y del trozo. No mira el mundo. */
    public static Plan planear(long semilla, RandomState azar, ChunkPos trozo) {
        var que = SelectorVestigios.elegir(semilla, trozo.x, trozo.z);
        int x0 = trozo.getMinBlockX(), z0 = trozo.getMinBlockZ(), lado = que.ancho();
        if (Reparto.cercaDeLlegada(x0 + VENTANA / 2, z0 + VENTANA / 2)) return new Plan(que, Destino.LLEGADA, null);
        var suelo = Terreno.suelo(azar, x0, z0, VENTANA);
        var sirven = new ArrayList<BlockPos>();
        boolean habia = false;
        for (int x = ORILLA; x + lado + ORILLA <= VENTANA; x++) for (int z = ORILLA; z + lado + ORILLA <= VENTANA; z++) {
            int y = suelo.apoya(x, z, lado, lado, que.cimentacion(), ORILLA);
            if (y < 0) continue;
            habia = true;
            int ax = x0 + x, az = z0 + z;
            if (!Reparto.cercaDeRuina(semilla, ax, az, ax + lado - 1, az + lado - 1, DE_LA_RUINA)) sirven.add(new BlockPos(ax, y - que.cimentacion(), az));
        }
        if (sirven.isEmpty()) return new Plan(que, habia ? Destino.RUINA : Destino.TERRENO, null);
        var cual = new SplittableRandom(semilla ^ trozo.toLong() ^ 0x6B1F0C94D3E8527AL).nextInt(sirven.size());
        return new Plan(que, Destino.SALE, sirven.get(cual));
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext contexto) {
        var plan = planear(contexto.seed(), contexto.randomState(), contexto.chunkPos());
        if (plan.destino != Destino.SALE) return Optional.empty();
        int medio = plan.eleccion.ancho() / 2;
        return Optional.of(new GenerationStub(plan.esquina.offset(medio, plan.eleccion.cimentacion(), medio),
            piezas -> piezas.addPiece(new Pieza(contexto.structureTemplateManager(), plan, contexto.chunkPos()))));
    }

    @Override
    public StructureType<?> type() {
        return Mar.VESTIGIO.get();
    }

    static StructurePlaceSettings ajustes(Rotation giro) {
        // Las uniones ya vienen escritas: nada mira al trozo de al lado.
        return new StructurePlaceSettings().setRotation(giro).setMirror(Mirror.NONE).setRotationPivot(BlockPos.ZERO).setKnownShape(true).setIgnoreEntities(true);
    }

    /** Lo que crece solo. Es lo único que se saca para poner una ruina. */
    static boolean crece(BlockState estado) {
        return estado.is(Registro.FLOR_LUNAR.get()) || estado.is(Registro.CRISTAL_COMETA.get()) || estado.is(Mar.ARBUSTO.get());
    }

    static void despejar(WorldGenLevel mundo, BoundingBox caja) {
        var donde = new BlockPos.MutableBlockPos();
        for (int x = caja.minX(); x <= caja.maxX(); x++) for (int z = caja.minZ(); z <= caja.maxZ(); z++) for (int y = caja.maxY(); y >= caja.minY(); y--) {
            if (crece(mundo.getBlockState(donde.set(x, y, z)))) mundo.setBlock(donde, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    public static final class Pieza extends TemplateStructurePiece {
        /** El trozo donde empieza la estructura. */
        private final long ancla;

        Pieza(StructureTemplateManager plantillas, Plan plan, ChunkPos ancla) {
            super(Mar.PIEZA_VESTIGIO.get(), 0, plantillas, MoonLightCielo.id(plan.eleccion.ruta()), MoonLightCielo.id(plan.eleccion.ruta()).toString(), ajustes(Rotation.values()[plan.eleccion.cuartos()]), plan.origen());
            this.ancla = ancla.toLong();
        }

        Pieza(StructureTemplateManager plantillas, CompoundTag datos) {
            super(Mar.PIEZA_VESTIGIO.get(), datos, plantillas, cual -> ajustes(Rotation.values()[Math.floorMod(datos.getInt("giro"), 4)]));
            ancla = datos.getLong("ancla");
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext contexto, CompoundTag datos) {
            super.addAdditionalSaveData(contexto, datos);
            datos.putInt("giro", placeSettings.getRotation().ordinal());
            datos.putLong("ancla", ancla);
        }

        /** Cuál de las quince es, con el nombre del mod: así la busca Minecraft al leer un trozo que quedó a medio hacer. */
        public String cual() {
            return templateName;
        }

        /**
         * Todos los trozos que toca son nuevos. Los generados por una versión anterior no saben de esta estructura, y con uno solo de ellos no
         * se pone nada: nunca queda media ruina. Los cuatro se conocen al decorar cualquiera, así que todos llegan a lo mismo.
         */
        private boolean nuevos(WorldGenLevel mundo) {
            // Con el comando de Minecraft se pone donde se pida.
            if (!(mundo instanceof WorldGenRegion)) return true;
            var esta = mundo.registryAccess().registryOrThrow(Registries.STRUCTURE).get(CUAL);
            var caja = getBoundingBox();
            for (int x = caja.minX() >> 4; x <= caja.maxX() >> 4; x++) for (int z = caja.minZ() >> 4; z <= caja.maxZ() >> 4; z++) {
                if (esta == null || !mundo.getChunk(x, z, ChunkStatus.STRUCTURE_REFERENCES).getReferencesForStructure(esta).contains(ancla)) return false;
            }
            return true;
        }

        @Override
        public void postProcess(WorldGenLevel mundo, StructureManager estructuras, ChunkGenerator generador, RandomSource azar, BoundingBox trozo, ChunkPos cual, BlockPos pivote) {
            if (!nuevos(mundo)) return;
            var caja = getBoundingBox();
            if (!caja.intersects(trozo)) return;
            despejar(mundo, new BoundingBox(Math.max(caja.minX(), trozo.minX()), caja.minY(), Math.max(caja.minZ(), trozo.minZ()),
                Math.min(caja.maxX(), trozo.maxX()), caja.maxY(), Math.min(caja.maxZ(), trozo.maxZ())));
            super.postProcess(mundo, estructuras, generador, azar, trozo, cual, pivote);
        }

        @Override
        protected void handleDataMarker(String nombre, BlockPos donde, ServerLevelAccessor mundo, RandomSource azar, BoundingBox caja) {}
    }
}
