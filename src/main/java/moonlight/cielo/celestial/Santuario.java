package moonlight.cielo.celestial;

import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.logica.celestial.PlanoSantuario;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** El lugar: su dimensión, dónde está cada cosa y cómo se arma. Quién entra y cuándo lo decide `Acceso`. */
public final class Santuario {
    public static final ResourceKey<Level> LLAVE = ResourceKey.create(Registries.DIMENSION, MoonLightCielo.id("santuario_lunar"));
    /** El medio de la arena, donde se camina. */
    public static final BlockPos CENTRO = new BlockPos(0, 128, 0);
    /** Donde se apoya el trono de Aelyra, que mira al medio. */
    public static final BlockPos TRONO = CENTRO.offset(0, PlanoSantuario.TRONO_Y, PlanoSantuario.TRONO_Z);
    /** Cuánto se puede caer antes de volver arriba. */
    private static final int CAIDA = 8;
    private static final TicketType<ChunkPos> CARGADO = TicketType.create("moonlight_santuario", java.util.Comparator.comparingLong(ChunkPos::toLong));
    private static final ChunkPos MEDIO = new ChunkPos(CENTRO);
    /** Alcanza para que avance toda la plataforma y estén cargadas las ruinas. */
    private static final int ALCANCE = 6;

    private Santuario() {}

    public static ServerLevel mundo(MinecraftServer servidor) {
        return servidor.getLevel(LLAVE);
    }

    public static Vec3 centro() {
        return Vec3.atBottomCenterOf(CENTRO);
    }

    private static BlockPos lugar(int[] donde) {
        return CENTRO.offset(donde[0], donde[1], donde[2]);
    }

    public static BlockPos altar() {
        return lugar(PlanoSantuario.ALTAR);
    }

    /** Dónde aparece quien entra: en filas de siete, mirando al trono. */
    static Vec3 llegada(int cual) {
        int lado = cual % 7;
        return Vec3.atBottomCenterOf(lugar(PlanoSantuario.LLEGADA)).add((lado % 2 == 0 ? 1 : -1) * ((lado + 1) / 2) * 1.5, 0, -(cual / 7) * 2);
    }

    static AABB zona() {
        return new AABB(CENTRO).inflate(PlanoSantuario.RADIO + 10, 60, PlanoSantuario.RADIO + 10);
    }

    /** Lo mantiene cargado aunque no haya nadie. No se guarda: tras un cierre no queda nada andando. */
    static void cargar(ServerLevel mundo, boolean si) {
        if (si) mundo.getChunkSource().addRegionTicket(CARGADO, MEDIO, ALCANCE, MEDIO);
        else mundo.getChunkSource().removeRegionTicket(CARGADO, MEDIO, ALCANCE, MEDIO);
    }

    /** Si ya se leyeron del disco las criaturas y objetos que hubiera en la plataforma. */
    static boolean leido(ServerLevel mundo) {
        for (int x = -4; x <= 3; x++) for (int z = -4; z <= 3; z++) if (!mundo.areEntitiesLoaded(ChunkPos.asLong(x, z))) return false;
        return true;
    }

    /** Quien se sale o se cae vuelve al borde, sin daño. */
    static void contener(ServerPlayer quien) {
        var d = quien.position().subtract(centro());
        double lejos = Math.hypot(d.x, d.z);
        if (lejos <= PlanoSantuario.RADIO + 0.6 && d.y > -CAIDA) return;
        // Hacia el medio desde donde salió, pero sin caer sobre un pilar ni sobre el trono.
        double k = lejos < 1 ? 0 : Math.min(1, 34 / lejos);
        var vuelve = libre(quien.serverLevel(), centro().add(d.x * k, 0, d.z * k));
        quien.stopRiding();
        quien.resetFallDistance();
        quien.teleportTo(quien.serverLevel(), vuelve.x, vuelve.y, vuelve.z, quien.getYRot(), quien.getXRot());
    }

    private static Vec3 libre(ServerLevel mundo, Vec3 donde) {
        for (int n = 0; n < 12; n++) {
            var a = centro().add(donde.subtract(centro()).scale(1 - n * 0.08));
            if (mundo.isEmptyBlock(BlockPos.containing(a)) && mundo.isEmptyBlock(BlockPos.containing(a).above())) return a;
        }
        return centro();
    }

    // ------------------------------------------------------------- los obeliscos

    /** Para los sellos del hito 5: enciende o apaga uno, de 0 a 3. Al abrirse el santuario parten todos apagados. */
    public static void encender(ServerLevel mundo, int cual, boolean si) {
        for (var cara : PlanoSantuario.sellos(cual)) mundo.setBlock(lugar(cara), PaletaSantuario.sello(si), 3);
    }

    /** Si ese bloque es una de las cuatro caras de ese obelisco. */
    static boolean cara(int cual, BlockPos donde) {
        for (var cara : PlanoSantuario.sellos(cual)) if (lugar(cara).equals(donde)) return true;
        return false;
    }

    public static boolean encendido(ServerLevel mundo, int cual) {
        var estado = mundo.getBlockState(lugar(PlanoSantuario.sellos(cual).getFirst()));
        return PaletaSantuario.esSello(estado) && estado.getValue(BlockStateProperties.LIT);
    }

    /** A sus pies, en el piso: el punto al que hay que llegar para tocarlo. */
    public static Vec3 obelisco(int cual) {
        var o = PlanoSantuario.obelisco(cual);
        return centro().add(o[0], 0, o[1]);
    }

    // ------------------------------------------------------------- la obra

    /**
     * Arma o repara el santuario de a poco, para no detener el servidor. Revisa todo cada vez: sirve igual para la primera,
     * para reparar y para poner al día un santuario hecho con una versión anterior del plano o de la paleta.
     */
    static final class Obra {
        /** Lo que puede ocupar de cada tick, que dura 50 ms. La primera vez hay que poner unos 50.000 bloques. */
        private static final long POR_TICK = 12_000_000;
        private final ServerLevel mundo;
        private int va, puestos, ticks;
        private boolean cargado, sinApuro = true;
        private long peor;

        Obra(ServerLevel mundo) {
            this.mundo = mundo;
        }

        /** Verdadero cuando terminó. Empieza cuando el lugar ya está cargado: pedirlo de una vez detiene el servidor. */
        boolean avanzar() {
            if (!cargado) {
                for (int x = -ALCANCE; x <= ALCANCE; x++) for (int z = -ALCANCE; z <= ALCANCE; z++) if (!mundo.hasChunk(x, z)) return false;
                cargado = true;
            }
            var ruinas = PlanoSantuario.ruinas();
            int hasta = PlanoSantuario.CELDAS + ruinas.size();
            if (va == hasta) return true;
            long empezo = System.nanoTime();
            ticks++;
            while (va < hasta && (!sinApuro || va % 256 != 0 || System.nanoTime() - empezo < POR_TICK)) {
                if (va >= PlanoSantuario.CELDAS) poner(ruinas.get(va - PlanoSantuario.CELDAS));
                else {
                    var pieza = PlanoSantuario.celda(va);
                    // Las esquinas son de las ruinas: vaciarlas aquí obligaría a ponerlas de nuevo cada vez.
                    if (Math.hypot(pieza.x(), pieza.z()) <= PlanoSantuario.RADIO + 4) poner(pieza);
                }
                va++;
            }
            peor = Math.max(peor, System.nanoTime() - empezo);
            if (va < hasta) return false;
            com.mojang.logging.LogUtils.getLogger().info("Santuario Celestial: {} bloques puestos o reparados en {} ticks; el mas largo tardo {} ms",
                puestos, ticks, peor / 1_000_000);
            return true;
        }

        /** De una vez, aunque se detenga un momento. */
        void terminar() {
            cargado = true;
            sinApuro = false;
            avanzar();
        }

        int puestos() {
            return puestos;
        }

        private void poner(PlanoSantuario.Pieza pieza) {
            var donde = CENTRO.offset(pieza.x(), pieza.y(), pieza.z());
            BlockState va = PaletaSantuario.de(pieza);
            if (mundo.getBlockState(donde) == va) return;
            mundo.setBlock(donde, va, PaletaSantuario.SIN_AVISOS);
            puestos++;
        }
    }
}
