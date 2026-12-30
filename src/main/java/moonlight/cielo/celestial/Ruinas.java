package moonlight.cielo.celestial;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import moonlight.cielo.logica.celestial.PlanoRuinas;
import moonlight.cielo.logica.celestial.PlanoSantuario;
import moonlight.cielo.mar.Mar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;

/** Las ruinas del Mar de la Luna donde está el altar que abre el santuario. El plano está en `PlanoRuinas`. */
public final class Ruinas extends Structure {
    static final MapCodec<Ruinas> CODEC = simpleCodec(Ruinas::new);
    private static final ResourceKey<Structure> CUAL = ResourceKey.create(Registries.STRUCTURE, MoonLightCielo.id("ruinas_celestiales"));
    private static final ResourceKey<LootTable> BOTIN = ResourceKey.create(Registries.LOOT_TABLE, MoonLightCielo.id("chests/ruina"));
    /** Más arriba que los castillos y que casi todas las islas: se ven de lejos. */
    static final int ALTURA = 84;
    private static final int LEJOS_DE_LLEGADA = 140;

    private Ruinas(StructureSettings ajustes) {
        super(ajustes);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext contexto) {
        var medio = contexto.chunkPos().getMiddleBlockPosition(ALTURA);
        if (Math.hypot(medio.getX(), medio.getZ() - 30) < LEJOS_DE_LLEGADA) return Optional.empty();
        int semilla = contexto.random().nextInt();
        return Optional.of(new GenerationStub(medio, piezas -> piezas.addPiece(new Pieza(medio, semilla))));
    }

    @Override
    public StructureType<?> type() {
        return Celestial.RUINAS.get();
    }

    /** El altar de las ruinas más cercanas, o nada. Puede tardar un momento si están lejos. */
    public static BlockPos altarCercano(ServerLevel mar, BlockPos desde) {
        var cual = mar.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(CUAL);
        if (cual.isEmpty()) return null;
        var hay = mar.getChunkSource().getGenerator().findNearestMapStructure(mar, HolderSet.direct(cual.get()), desde, 20, false);
        return hay == null ? null : new ChunkPos(hay.getFirst()).getMiddleBlockPosition(ALTURA + PlanoRuinas.ALTAR_Y);
    }

    /** El origen de su plano, o nulo si esa pieza es de otra estructura. */
    public static BlockPos medio(StructurePiece pieza) {
        return pieza instanceof Pieza suya ? suya.medio : null;
    }

    static final class Pieza extends StructurePiece {
        private final BlockPos medio;
        private final int semilla;
        private final PlanoRuinas plano;

        Pieza(BlockPos medio, int semilla) {
            super(Celestial.PIEZA_RUINAS.get(), 0, BoundingBox.fromCorners(medio.offset(-PlanoRuinas.RADIO, PlanoRuinas.ABAJO, -PlanoRuinas.RADIO),
                medio.offset(PlanoRuinas.RADIO, PlanoRuinas.ARRIBA, PlanoRuinas.RADIO)));
            this.medio = medio;
            this.semilla = semilla;
            plano = new PlanoRuinas(semilla);
        }

        Pieza(CompoundTag datos) {
            super(Celestial.PIEZA_RUINAS.get(), datos);
            medio = BlockPos.of(datos.getLong("medio"));
            semilla = datos.getInt("semilla");
            plano = new PlanoRuinas(semilla);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext contexto, CompoundTag datos) {
            datos.putLong("medio", medio.asLong());
            datos.putInt("semilla", semilla);
        }

        @Override
        public void postProcess(WorldGenLevel mundo, StructureManager estructuras, ChunkGenerator generador, RandomSource azar, BoundingBox trozo,
            ChunkPos cual, BlockPos pivote) {
            var caja = getBoundingBox();
            for (int x = Math.max(caja.minX(), trozo.minX()); x <= Math.min(caja.maxX(), trozo.maxX()); x++) {
                for (int z = Math.max(caja.minZ(), trozo.minZ()); z <= Math.min(caja.maxZ(), trozo.maxZ()); z++) {
                    for (int y = caja.minY(); y <= caja.maxY(); y++) {
                        int lx = x - medio.getX(), ly = y - medio.getY(), lz = z - medio.getZ();
                        var que = plano.que(lx, ly, lz);
                        if (que == PlanoRuinas.Que.NADA) continue;
                        var donde = new BlockPos(x, y, z);
                        if (que == PlanoRuinas.Que.COFRE) {
                            createChest(mundo, trozo, azar, donde, BOTIN, Blocks.CHEST.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST));
                        } else if (que == PlanoRuinas.Que.COLUMNA) {
                            var columna = MaterialesSantuario.COLUMNA.get().unir(
                                plano.que(lx, ly + 1, lz) == PlanoRuinas.Que.COLUMNA,
                                plano.que(lx, ly - 1, lz) == PlanoRuinas.Que.COLUMNA);
                            mundo.setBlock(donde, columna, Block.UPDATE_CLIENTS);
                        } else mundo.setBlock(donde, estado(que, plano.giro(lx, ly, lz)), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        private static BlockState estado(PlanoRuinas.Que que, int giro) {
            return switch (que) {
                case PIEDRA -> Mar.PIEDRA.get().defaultBlockState();
                case POLVO -> Mar.POLVO.get().defaultBlockState();
                case FLOR -> Registro.FLOR_LUNAR.get().defaultBlockState();
                case NADA, COFRE -> Blocks.AIR.defaultBlockState();
                // Lo demás son los materiales del santuario, con su mismo nombre.
                default -> PaletaSantuario.de(PlanoSantuario.Que.valueOf(que.name()), giro);
            };
        }
    }
}
