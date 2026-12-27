package moonlight.cielo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Dónde puede caer un fragmento y qué deja. Lo que construyó alguien no se toca. */
public final class Crater {
    /** Lo único que un cráter puede romper: terreno y plantas silvestres. Se cambia con un datapack. */
    private static final TagKey<Block> TERRENO = TagKey.create(Registries.BLOCK, MoonLightCielo.id("crater_reemplazable"));
    private static final int INTENTOS = 20;
    private static final int CERCA = 40;
    private static final int LEJOS = 80;
    private static final int DE_LAS_CAMAS = 96;
    private static final int DE_LOS_COFRES = 48;

    private Crater() {}

    /** El suelo de un lugar seguro, o nada si no encontró. */
    static BlockPos buscar(ServerLevel mundo, BlockPos centro, RandomSource azar) {
        for (int intento = 0; intento < INTENTOS; intento++) {
            var donde = alAzar(mundo, centro, azar);
            if (seguro(mundo, donde)) return donde;
        }
        return null;
    }

    static BlockPos alAzar(ServerLevel mundo, BlockPos centro, RandomSource azar) {
        double giro = azar.nextDouble() * Math.PI * 2;
        double lejos = CERCA + azar.nextDouble() * (LEJOS - CERCA);
        int x = centro.getX() + Mth.floor(Math.cos(giro) * lejos), z = centro.getZ() + Mth.floor(Math.sin(giro) * lejos);
        // Sin cargar ni crear terreno: si no está a mano, cae donde está la persona.
        if (mundo.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z)) == null) {
            x = centro.getX();
            z = centro.getZ();
        }
        return new BlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
    }

    static boolean seguro(ServerLevel mundo, BlockPos suelo) {
        if (!mundo.getBlockState(suelo).is(TERRENO) || !mundo.getFluidState(suelo.above()).isEmpty()) return false;
        if (suelo.closerThan(mundo.getSharedSpawnPos(), DE_LAS_CAMAS)) return false;
        for (var persona : mundo.getServer().getPlayerList().getPlayers()) {
            var cama = persona.getRespawnPosition();
            if (cama != null && persona.getRespawnDimension() == Level.OVERWORLD && suelo.closerThan(cama, DE_LAS_CAMAS)) return false;
            // A nadie le cae encima.
            if (persona.level() == mundo && persona.blockPosition().closerThan(suelo, 16)) return false;
        }
        int desdeX = SectionPos.blockToSectionCoord(suelo.getX() - DE_LOS_COFRES), hastaX = SectionPos.blockToSectionCoord(suelo.getX() + DE_LOS_COFRES);
        int desdeZ = SectionPos.blockToSectionCoord(suelo.getZ() - DE_LOS_COFRES), hastaZ = SectionPos.blockToSectionCoord(suelo.getZ() + DE_LOS_COFRES);
        for (int x = desdeX; x <= hastaX; x++) {
            for (int z = desdeZ; z <= hastaZ; z++) {
                var trozo = mundo.getChunkSource().getChunkNow(x, z);
                if (trozo == null) return false;
                for (var donde : trozo.getBlockEntities().keySet()) {
                    // Cofres, hornos, camas, carteles: todo lo que indica que ahí vive alguien.
                    // Los de cuevas y minas, muy abajo, no cuentan.
                    if (donde.getY() > suelo.getY() - 16 && donde.closerThan(suelo, DE_LOS_COFRES)) return false;
                }
            }
        }
        return true;
    }

    public static void abrir(ServerLevel mundo, BlockPos suelo, RandomSource azar) {
        Memoria.de(mundo.getServer()).abrio(suelo);
        int radio = 3 + azar.nextInt(2);
        var centro = suelo.above();
        var aire = Blocks.AIR.defaultBlockState();
        // De arriba abajo: así las plantas no quedan flotando ni sueltan objetos.
        for (int y = radio + 3; y >= -radio - 1; y--) {
            for (int x = -radio - 1; x <= radio + 1; x++) {
                for (int z = -radio - 1; z <= radio + 1; z++) {
                    var donde = centro.offset(x, y, z);
                    var estado = mundo.getBlockState(donde);
                    if (estado.isAir() || !estado.is(TERRENO)) continue;
                    // Más ancho que hondo; por arriba, una columna despejada.
                    double lejos = Math.sqrt(x * x + z * z + (y < 0 ? y * y * 2.2 : 0));
                    if (lejos <= radio) {
                        mundo.setBlock(donde, aire, Block.UPDATE_ALL);
                    } else if (y < 0 && (lejos <= radio + 1.3 || lejos <= radio + 2 && azar.nextInt(3) > 0)) {
                        var nuevo = azar.nextInt(7) == 0 ? Registro.MINERAL_COMETA : Registro.ROCA_COMETA;
                        mundo.setBlock(donde, nuevo.get().defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
        }
        for (int x = -radio; x <= radio; x++) {
            for (int z = -radio; z <= radio; z++) {
                boolean medio = x == 0 && z == 0;
                if (!medio && azar.nextInt(6) > 0) continue;
                for (int y = 0; y >= -radio - 1; y--) {
                    var donde = centro.offset(x, y, z);
                    var debajo = mundo.getBlockState(donde.below());
                    if (!mundo.getBlockState(donde).isAir() || debajo.isAir()) continue;
                    if (medio && debajo.is(TERRENO)) {
                        mundo.setBlock(donde.below(), Registro.MINERAL_COMETA.get().defaultBlockState(), Block.UPDATE_ALL);
                        debajo = mundo.getBlockState(donde.below());
                    }
                    if (debajo.is(Registro.ROCA_COMETA.get()) || debajo.is(Registro.MINERAL_COMETA.get())) {
                        mundo.setBlock(donde, Registro.CRISTAL_COMETA.get().defaultBlockState(), Block.UPDATE_ALL);
                    }
                    break;
                }
            }
        }
        var flor = Registro.FLOR_LUNAR.get().defaultBlockState();
        for (int n = 0; n < 14; n++) {
            double giro = azar.nextDouble() * Math.PI * 2, lejos = radio + 2 + azar.nextInt(4);
            int x = centro.getX() + Mth.floor(Math.cos(giro) * lejos), z = centro.getZ() + Mth.floor(Math.sin(giro) * lejos);
            var donde = new BlockPos(x, mundo.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (mundo.isEmptyBlock(donde) && flor.canSurvive(mundo, donde)) mundo.setBlock(donde, flor, Block.UPDATE_ALL);
        }
        mundo.sendParticles(ParticleTypes.EXPLOSION_EMITTER, centro.getX() + 0.5, centro.getY(), centro.getZ() + 0.5, 1, 0, 0, 0, 0);
        mundo.sendParticles(ParticleTypes.END_ROD, centro.getX() + 0.5, centro.getY() + 1, centro.getZ() + 0.5, 120, 2, 1, 2, 0.25);
    }

    /** Cuando no hay dónde abrir uno: el fragmento queda en el suelo y no rompe nada. */
    static void soltar(ServerLevel mundo, BlockPos suelo) {
        soltar(mundo, suelo, 3);
    }

    static void soltar(ServerLevel mundo, BlockPos suelo, int cuantos) {
        var objeto = new ItemEntity(mundo, suelo.getX() + 0.5, suelo.getY() + 1.2, suelo.getZ() + 0.5,
            Fragmentos.de(Memoria.de(mundo.getServer()).numero(), cuantos));
        objeto.setGlowingTag(true);
        mundo.addFreshEntity(objeto);
    }
}
