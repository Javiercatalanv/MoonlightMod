package moonlight.cielo.celestial;

import java.util.List;
import moonlight.cielo.Registro;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.mar.Mar;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Un disco de mármol en el aire para probar la pelea. Se arma al empezar y se borra al terminar: el santuario de verdad
 * llega en el hito 2. Solo se arma donde no hay nada, así que borrarlo nunca se lleva algo ajeno.
 */
final class ArenaTemporal implements Recinto {
    /** Muy por encima de las islas, que llegan cerca de y = 106, y lejos de la llegada. */
    static final BlockPos LUGAR = new BlockPos(2048, 180, 2048);
    static final int RADIO = 30;
    private static final int ABAJO = 4, ARRIBA = 20;
    /** Cuánto se puede caer antes de volver arriba. */
    private static final int CAIDA = 8;
    /** Mantiene cargado el lugar aunque mueran todos. No se guarda: tras un cierre no queda nada andando. */
    private static final TicketType<ChunkPos> CARGADO = TicketType.create("moonlight_aelyra", java.util.Comparator.comparingLong(ChunkPos::toLong));
    private static final int SIN_AVISOS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private final ServerLevel mundo;
    final BlockPos centro;
    /** De dónde vino la primera persona: ahí aparece lo que quede botado. */
    private Regreso salida;
    private int tiempo;

    private ArenaTemporal(ServerLevel mundo, BlockPos centro) {
        this.mundo = mundo;
        this.centro = centro;
    }

    /** Nada si ahí ya hay algo que no es una arena anterior. */
    static ArenaTemporal armar(ServerLevel mundo, BlockPos centro) {
        var arena = new ArenaTemporal(mundo, centro.immutable());
        // Si el servidor se cayó a media pelea quedó la anterior: se reconoce por su medio y se rehace.
        if (!mundo.getBlockState(centro.below()).is(Castillos.BALDOSA_CEREMONIAL.get()) && !arena.vacio()) return null;
        arena.cargar(true);
        arena.cada((donde, que) -> arena.pon(donde, que));
        return arena;
    }

    private interface Pieza {
        void poner(BlockPos donde, BlockState que);
    }

    private boolean vacio() {
        for (var donde : volumen()) if (!mundo.isEmptyBlock(donde)) return false;
        return true;
    }

    private Iterable<BlockPos> volumen() {
        return BlockPos.betweenClosed(centro.offset(-RADIO - 1, -ABAJO, -RADIO - 1), centro.offset(RADIO + 1, ARRIBA, RADIO + 1));
    }

    private void cada(Pieza pieza) {
        for (var donde : volumen()) {
            int x = donde.getX() - centro.getX(), y = donde.getY() - centro.getY(), z = donde.getZ() - centro.getZ();
            pieza.poner(donde, bloque(x, y, z));
        }
    }

    /** Lo que va en cada lugar, contado desde el centro. El piso está en y = -1. */
    private static BlockState bloque(int x, int y, int z) {
        double lejos = Math.hypot(x, z);
        var aire = Blocks.AIR.defaultBlockState();
        if (y == -1) {
            if (lejos > RADIO) return aire;
            if (lejos < 3.4) return Castillos.BALDOSA_CEREMONIAL.get().defaultBlockState();
            // Luces a ras del piso, para no estorbar.
            if (enRueda(x, z, 10, 8) || enRueda(x, z, 20, 12)) return Registro.BLOQUE_LUNAR.get().defaultBlockState();
            return (lejos > RADIO - 2 || Math.abs(lejos - 3.9) < 0.5 ? Castillos.LUNAR_CINCELADO : Castillos.MARMOL_SELENITA).get().defaultBlockState();
        }
        // Por debajo se angosta, como las islas.
        if (y < -1) return lejos <= RADIO + 5 * y + (Math.abs(x * 7 + z * 13) % 3) ? Mar.LADRILLO.get().defaultBlockState() : aire;
        if (enRueda(x, z, RADIO - 1, 12)) {
            if (y < 4) return Castillos.OBSIDIANA_REAL.get().defaultBlockState();
            return y == 4 ? ((Block) Castillos.CANDELABRO_LUNAR.get()).defaultBlockState() : aire;
        }
        // Un borde bajo entre los pilares.
        return y == 0 && lejos > RADIO - 1 && lejos <= RADIO ? Castillos.LUNAR_LOSA.get().defaultBlockState() : aire;
    }

    /** Si ahí cae uno de los `cuantos` puntos repartidos en ese radio. */
    private static boolean enRueda(int x, int z, double radio, int cuantos) {
        for (int n = 0; n < cuantos; n++) {
            double giro = (n + 0.5) * Math.PI * 2 / cuantos;
            if (Math.round(Math.cos(giro) * radio) == x && Math.round(Math.sin(giro) * radio) == z) return true;
        }
        return false;
    }

    private void pon(BlockPos donde, BlockState que) {
        if (mundo.getBlockState(donde) != que) mundo.setBlock(donde, que, SIN_AVISOS);
    }

    private void cargar(boolean si) {
        var trozo = new ChunkPos(centro);
        if (si) mundo.getChunkSource().addRegionTicket(CARGADO, trozo, 6, trozo);
        else mundo.getChunkSource().removeRegionTicket(CARGADO, trozo, 6, trozo);
    }

    void salida(Regreso donde) {
        salida = donde;
    }

    @Override
    public int celebran() {
        return 200;
    }

    @Override
    public void cuidar() {
        for (var quien : List.copyOf(mundo.players())) if (quien.isAlive() && !quien.isSpectator() && quien.hasData(Celestial.REGRESO) && cerca(quien)) contener(quien);
        // Que las cosas de quien murió no desaparezcan mientras los demás siguen peleando.
        if (++tiempo % 100 == 0) botados().forEach(ItemEntity::setUnlimitedLifetime);
    }

    @Override
    public void cerrar(boolean gano) {
        for (var quien : List.copyOf(mundo.players())) if (cerca(quien)) devolver(quien);
        // Quien haya llegado de otra forma no puede quedarse sin piso.
        if (mundo.players().stream().noneMatch(p -> p.isAlive() && cerca(p) && contiene(p.position()))) borrar();
    }

    static void devolver(ServerPlayer quien) {
        if (!quien.hasData(Celestial.REGRESO) || !quien.isAlive()) return;
        quien.getData(Celestial.REGRESO).devolver(quien);
        quien.removeData(Celestial.REGRESO);
    }

    /** La borra entera. Lo que haya quedado botado, como las cosas de quien murió, aparece en `salida`. */
    void borrar() {
        var destino = salida == null ? null : mundo.getServer().getLevel(salida.mundo());
        for (var objeto : botados()) {
            if (destino != null) {
                var otro = new ItemEntity(destino, salida.donde().x, salida.donde().y + 0.3, salida.donde().z, objeto.getItem().copy());
                otro.setUnlimitedLifetime();
                destino.addFreshEntity(otro);
            }
            objeto.discard();
        }
        cada((donde, que) -> pon(donde, Blocks.AIR.defaultBlockState()));
        cargar(false);
    }

    private List<ItemEntity> botados() {
        return mundo.getEntitiesOfClass(ItemEntity.class, new AABB(centro).inflate(RADIO + 4, ARRIBA + 10, RADIO + 4));
    }

    Vec3 medio() {
        return Vec3.atBottomCenterOf(centro);
    }

    /** Dónde llega cada persona: a 13 bloques, una al lado de la otra y mirando al medio. */
    Vec3 llegada(int cual) {
        double giro = Math.toRadians((cual % 2 == 0 ? 1 : -1) * ((cual + 1) / 2) * 12);
        return medio().add(Math.sin(giro) * 13, 0, -Math.cos(giro) * 13);
    }

    boolean cerca(ServerPlayer quien) {
        return quien.level() == mundo && Math.hypot(quien.getX() - centro.getX(), quien.getZ() - centro.getZ()) < RADIO + 40;
    }

    /** Quien se sale o se cae vuelve al borde, sin daño. */
    void contener(ServerPlayer quien) {
        var d = quien.position().subtract(medio());
        double lejos = Math.hypot(d.x, d.z);
        if (lejos <= RADIO + 0.5 && d.y > -CAIDA) return;
        double k = lejos < 1 ? 0 : Math.min(1, (RADIO - 4) / lejos);
        quien.resetFallDistance();
        quien.stopRiding();
        quien.teleportTo(mundo, medio().x + d.x * k, centro.getY(), medio().z + d.z * k, quien.getYRot(), quien.getXRot());
    }

    boolean contiene(Vec3 donde) {
        return new AABB(centro).inflate(RADIO + 8, ARRIBA + 10, RADIO + 8).contains(donde);
    }

    boolean es(net.minecraft.world.level.Level cual) {
        return cual == mundo;
    }
}
