package moonlight.cielo.castillo;

import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import moonlight.cielo.criatura.Criaturas;
import moonlight.cielo.logica.Catedral;
import moonlight.cielo.logica.Catedral.Que;
import moonlight.cielo.mar.Mar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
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
                    poner(mundo, donde, plano.en(local.getX(), local.getY(), local.getZ()), local.getX() > 0, azar, trozo);
                }
            }
        }
    }

    private void poner(WorldGenLevel mundo, BlockPos donde, Que que, boolean derecha, RandomSource azar, BoundingBox trozo) {
        switch (que) {
            case NADA -> {}
            case COFRE, COFRE_REY -> createChest(mundo, trozo, azar, donde, que == Que.COFRE ? BOTIN : BOTIN_REY,
                Blocks.CHEST.defaultBlockState().rotate(giro));
            case GENERADOR -> {
                mundo.setBlock(donde, Blocks.SPAWNER.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (mundo.getBlockEntity(donde) instanceof SpawnerBlockEntity generador) generador.setEntityId(Criaturas.CABALLERO.get(), azar);
            }
            case CABALLERO, ARQUERO -> {
                mundo.setBlock(donde, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                var soldado = Criaturas.CABALLERO.get().create(mundo.getLevel());
                if (soldado == null) return;
                soldado.moveTo(Vec3.atBottomCenterOf(donde), haciaAdentro() + 180, 0);
                soldado.finalizeSpawn(mundo, mundo.getCurrentDifficultyAt(donde), MobSpawnType.STRUCTURE, null);
                soldado.armar(que == Que.ARQUERO);
                soldado.setPersistenceRequired();
                mundo.addFreshEntityWithPassengers(soldado);
            }
            default -> {
                var estado = estado(que, derecha).rotate(giro);
                if (mundo.getBlockState(donde) != estado) mundo.setBlock(donde, estado, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static BlockState estado(Que que, boolean derecha) {
        return switch (que) {
            case MURO -> Castillos.LADRILLO.get().defaultBlockState();
            case CLARO -> Mar.LADRILLO.get().defaultBlockState();
            case PIEDRA -> Mar.PIEDRA.get().defaultBlockState();
            case POLVO -> Mar.POLVO.get().defaultBlockState();
            case TEJA -> Blocks.DEEPSLATE_TILES.defaultBlockState();
            case BLANCO -> Blocks.CALCITE.defaultBlockState();
            case NEGRO, HIERRO -> Blocks.POLISHED_BLACKSTONE.defaultBlockState();
            case LUZ -> Registro.BLOQUE_LUNAR.get().defaultBlockState();
            case AZUL -> Castillos.VITRAL_AZUL.get().defaultBlockState();
            case CELESTE -> Castillos.VITRAL_CELESTE.get().defaultBlockState();
            case MORADO -> Castillos.VITRAL_MORADO.get().defaultBlockState();
            case ROSADO -> Castillos.VITRAL_ROSADO.get().defaultBlockState();
            case NIEVE -> Castillos.VITRAL_CLARO.get().defaultBlockState();
            case CADENA -> Blocks.CHAIN.defaultBlockState();
            case VELA -> Blocks.END_ROD.defaultBlockState();
            case FAROL -> Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
            case RESPALDO -> Blocks.DARK_OAK_PLANKS.defaultBlockState();
            case BANCO_ESTE -> Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
            case BANCO_OESTE -> Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST);
            case ESCALON -> Blocks.POLISHED_BLACKSTONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
            case ESCALERA -> Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, derecha ? Direction.WEST : Direction.EAST);
            case TRONO -> Castillos.TRONO.get().defaultBlockState();
            case OFRENDA_0, OFRENDA_1, OFRENDA_2, OFRENDA_3 -> Castillos.PEDESTAL.get().defaultBlockState()
                .setValue(PedestalBloque.PIDE, que.ordinal() - Que.OFRENDA_0.ordinal());
            default -> Blocks.AIR.defaultBlockState();
        };
    }
}
