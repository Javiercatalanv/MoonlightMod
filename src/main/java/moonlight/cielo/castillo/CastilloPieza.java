package moonlight.cielo.castillo;

import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import moonlight.cielo.criatura.Criaturas;
import moonlight.cielo.libro.Libro;
import moonlight.cielo.logica.Catedral;
import moonlight.cielo.logica.Catedral.Que;
import moonlight.cielo.mar.Mar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/** Lleva la catedral de `logica/Catedral` al mundo, trozo por trozo. */
public final class CastilloPieza extends StructurePiece {
    private static final ResourceKey<LootTable> BOTIN = botin("castillo");
    private static final ResourceKey<LootTable> BOTIN_REY = botin("castillo_rey");

    private static final Direction[] LADOS = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final StairsShape[] ESQUINAS = {StairsShape.STRAIGHT, StairsShape.INNER_LEFT, StairsShape.INNER_RIGHT, StairsShape.OUTER_LEFT, StairsShape.OUTER_RIGHT};

    private final BlockPos puerta;
    private final Rotation giro;
    private final int variante;
    private final Catedral plano;

    CastilloPieza(BlockPos puerta, Rotation giro, int variante) {
        super(Castillos.PIEZA.get(), 0, BoundingBox.fromCorners(
            puerta.offset(new BlockPos(-Catedral.X, Catedral.Y0, Catedral.Z0).rotate(giro)),
            puerta.offset(new BlockPos(Catedral.X, Catedral.Y1, Catedral.Z1).rotate(giro))));
        this.puerta = puerta;
        this.giro = giro;
        this.variante = variante;
        plano = new Catedral(variante);
    }

    CastilloPieza(CompoundTag datos) {
        super(Castillos.PIEZA.get(), datos);
        puerta = BlockPos.of(datos.getLong("puerta"));
        giro = Rotation.values()[Math.floorMod(datos.getInt("giro"), 4)];
        variante = datos.getInt("variante");
        plano = new Catedral(variante);
    }

    private static ResourceKey<LootTable> botin(String nombre) {
        return ResourceKey.create(Registries.LOOT_TABLE, MoonLightCielo.id("chests/" + nombre));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext contexto, CompoundTag datos) {
        datos.putLong("puerta", puerta.asLong());
        datos.putInt("giro", giro.ordinal());
        datos.putInt("variante", variante);
    }

    /** Un lugar del plano, en el mundo. */
    public BlockPos lugar(int x, int y, int z) {
        return puerta.offset(new BlockPos(x, y, z).rotate(giro));
    }

    /** Cuántos cuartos de vuelta a la derecha tiene. */
    public int vueltas() {
        return giro.ordinal();
    }

    /** Un soldado a la vez, y nunca más de dos cerca. */
    private static void calmar(SpawnerBlockEntity generador, HolderLookup.Provider registros) {
        var datos = new CompoundTag();
        var quien = new CompoundTag();
        quien.putString("id", MoonLightCielo.id("moon_knight").toString());
        var aparece = new CompoundTag();
        aparece.put("entity", quien);
        datos.put("SpawnData", aparece);
        datos.putShort("Delay", (short) 200);
        datos.putShort("MinSpawnDelay", (short) 600);
        datos.putShort("MaxSpawnDelay", (short) 1200);
        datos.putShort("SpawnCount", (short) 1);
        datos.putShort("MaxNearbyEntities", (short) 2);
        datos.putShort("RequiredPlayerRange", (short) 14);
        datos.putShort("SpawnRange", (short) 4);
        generador.loadWithComponents(datos, registros);
    }

    /** Dónde han estado los generadores en todas las versiones del castillo. */
    private static final int[][] GENERADORES = {{21, 49}, {-21, 49}, {11, 57}, {-11, 57}, {-11, 24}};

    /** Pone al día un castillo generado por una versión anterior: el atril, el trono hacia la entrada y menos guardias. */
    public void ponerAlDia(ServerLevel mundo) {
        var atril = atril();
        if (mundo.isLoaded(atril) && mundo.getBlockState(atril).isAir()) mundo.setBlock(atril, estadoAtril(), Block.UPDATE_ALL);
        var trono = lugar(0, Catedral.TRONO_Y, Catedral.TRONO_Z);
        if (mundo.isLoaded(trono)) {
            var estado = mundo.getBlockState(trono);
            var hacia = giro.rotate(Direction.NORTH);
            if (estado.is(Castillos.TRONO.get()) && estado.getValue(TronoBloque.MIRA) != hacia) mundo.setBlock(trono, estado.setValue(TronoBloque.MIRA, hacia), Block.UPDATE_ALL);
        }
        for (var cual : GENERADORES) {
            var donde = lugar(cual[0], 0, cual[1]);
            if (!mundo.isLoaded(donde) || !(mundo.getBlockEntity(donde) instanceof SpawnerBlockEntity generador)) continue;
            if (generador.saveWithoutMetadata(mundo.registryAccess()).getShort("MaxNearbyEntities") == 2) continue;
            calmar(generador, mundo.registryAccess());
            generador.setChanged();
        }
    }

    public BlockPos atril() {
        return lugar(Catedral.ATRIL_X, 0, Catedral.ATRIL_Z);
    }

    public BlockState estadoAtril() {
        return atrilDelPlano().rotate(giro);
    }

    private static BlockState atrilDelPlano() {
        return Libro.ATRIL.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.EAST);
    }

    /** Hacia dónde mira quien entra por la puerta, en grados. */
    public float haciaAdentro() {
        return giro.rotate(Direction.SOUTH).toYRot();
    }

    @Override
    public void postProcess(WorldGenLevel mundo, StructureManager estructuras, ChunkGenerator generador, RandomSource azar, BoundingBox trozo,
        ChunkPos cual, BlockPos pivote) {
        var vuelta = giro == Rotation.CLOCKWISE_90 ? Rotation.COUNTERCLOCKWISE_90
            : giro == Rotation.COUNTERCLOCKWISE_90 ? Rotation.CLOCKWISE_90 : giro;
        var caja = getBoundingBox();
        for (int x = Math.max(caja.minX(), trozo.minX()); x <= Math.min(caja.maxX(), trozo.maxX()); x++) {
            for (int z = Math.max(caja.minZ(), trozo.minZ()); z <= Math.min(caja.maxZ(), trozo.maxZ()); z++) {
                for (int y = caja.minY(); y <= caja.maxY(); y++) {
                    var donde = new BlockPos(x, y, z);
                    var local = donde.subtract(puerta).rotate(vuelta);
                    poner(mundo, donde, plano.en(local.getX(), local.getY(), local.getZ()), local, azar, trozo);
                }
            }
        }
    }

    private void poner(WorldGenLevel mundo, BlockPos donde, Que que, BlockPos local, RandomSource azar, BoundingBox trozo) {
        switch (que) {
            case NADA -> {}
            case COFRE, COFRE_REY -> createChest(mundo, trozo, azar, donde, que == Que.COFRE ? BOTIN : BOTIN_REY,
                Blocks.CHEST.defaultBlockState().rotate(giro));
            case GENERADOR -> {
                mundo.setBlock(donde, Blocks.SPAWNER.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (mundo.getBlockEntity(donde) instanceof SpawnerBlockEntity generador) calmar(generador, mundo.registryAccess());
            }
            case CABALLERO, ARQUERO, CAPITAN -> {
                mundo.setBlock(donde, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                var soldado = Criaturas.CABALLERO.get().create(mundo.getLevel());
                if (soldado == null) return;
                soldado.moveTo(Vec3.atBottomCenterOf(donde), haciaAdentro() + 180, 0);
                soldado.finalizeSpawn(mundo, mundo.getCurrentDifficultyAt(donde), MobSpawnType.STRUCTURE, null);
                soldado.armar(que == Que.ARQUERO);
                boolean patrulla = que == Que.CABALLERO && Math.abs(local.getX()) == 3 && local.getZ() < 36;
                soldado.guardar(donde, patrulla ? donde.relative(giro.rotate(Direction.SOUTH), 5) : donde, que == Que.CAPITAN);
                soldado.setPersistenceRequired();
                mundo.addFreshEntityWithPassengers(soldado);
            }
            default -> {
                var estado = estado(que, local.getX(), local.getY(), local.getZ()).rotate(giro);
                if (mundo.getBlockState(donde) != estado) mundo.setBlock(donde, estado, Block.UPDATE_CLIENTS);
            }
        }
    }

    private BlockState estado(Que que, int x, int y, int z) {
        int corte = plano.corte(x, y, z, que);
        if (corte > 0) {
            var escalera = switch (que) {
                case MURO -> Castillos.LADRILLO_ESCALERA.get();
                case TEJA -> Blocks.DEEPSLATE_TILE_STAIRS;
                case ZOCALO -> Castillos.BASA_ESCALERA.get();
                case CORNISA -> Castillos.MARMOL_ESCALERA.get();
                case NEGRO, ESCALON -> Blocks.POLISHED_BLACKSTONE_STAIRS;
                default -> Castillos.LUNAR_ESCALERA.get();
            };
            return escalera.defaultBlockState().setValue(StairBlock.FACING, LADOS[(corte - 1) % 4])
                .setValue(StairBlock.HALF, corte > 4 ? Half.TOP : Half.BOTTOM).setValue(StairBlock.SHAPE, ESQUINAS[plano.esquina(x, y, z, corte)]);
        }
        if (Catedral.vidriado(que)) {
            int color = que.ordinal() - Que.AZUL.ordinal(), panel = plano.panel(x, y, z);
            if (panel == 0) return Castillos.VITRALES.get(color).get().defaultBlockState();
            // Las uniones se escriben aquí: Minecraft no las revisa al construir un trozo.
            return Castillos.PANELES.get(color).get().defaultBlockState()
                .setValue(IronBarsBlock.EAST, panel == 1).setValue(IronBarsBlock.WEST, panel == 1)
                .setValue(IronBarsBlock.NORTH, panel == 2).setValue(IronBarsBlock.SOUTH, panel == 2);
        }
        return switch (que) {
            case MURO -> Castillos.LADRILLO.get().defaultBlockState();
            case CLARO -> Mar.LADRILLO.get().defaultBlockState();
            case ZOCALO -> Castillos.NOCTURNO_ENVEJECIDO.get().defaultBlockState();
            case LIBROS -> Blocks.BOOKSHELF.defaultBlockState();
            case PENDON -> Blocks.BLUE_WOOL.defaultBlockState();
            case TUMBA -> Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE);
            case BALDOSA -> Castillos.BALDOSA_CEREMONIAL.get().defaultBlockState();
            case RELIEVE -> Castillos.LUNAR_CINCELADO.get().defaultBlockState();
            case CRISTAL -> Castillos.CRISTAL_CELESTIAL.get().defaultBlockState();
            case PIEDRA -> Mar.PIEDRA.get().defaultBlockState();
            case POLVO -> Mar.POLVO.get().defaultBlockState();
            case TEJA -> Blocks.DEEPSLATE_TILES.defaultBlockState();
            case BLANCO, CORNISA -> Castillos.MARMOL_SELENITA.get().defaultBlockState();
            case NEGRO -> Castillos.OBSIDIANA_REAL.get().defaultBlockState();
            case HIERRO -> Castillos.HIERRO_LUNAR.get().defaultBlockState();
            case LUZ -> Registro.BLOQUE_LUNAR.get().defaultBlockState();
            case CADENA -> Blocks.CHAIN.defaultBlockState();
            case VELA -> Castillos.CANDELABRO_LUNAR.get().defaultBlockState();
            case FAROL -> Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
            case RESPALDO -> Blocks.DARK_OAK_PLANKS.defaultBlockState();
            case BANCO_ESTE -> Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
            case BANCO_OESTE -> Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST);
            case ATRIL -> atrilDelPlano();
            case POSTE -> Castillos.LUNAR_MURO.get().defaultBlockState();
            case LOSA_CLARA -> Castillos.LUNAR_LOSA.get().defaultBlockState();
            case LOSA_TEJA -> Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState();
            case LOSA_ROBLE -> Blocks.DARK_OAK_SLAB.defaultBlockState();
            case LOSA_HIERRO -> Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
            case ESCALERA -> Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, x > 0 ? Direction.WEST : Direction.EAST);
            case TRONO -> Castillos.TRONO.get().defaultBlockState();
            case OFRENDA_0, OFRENDA_1, OFRENDA_2, OFRENDA_3 -> Castillos.PEDESTAL.get().defaultBlockState()
                .setValue(PedestalBloque.PIDE, que.ordinal() - Que.OFRENDA_0.ordinal());
            default -> Blocks.AIR.defaultBlockState();
        };
    }
}
