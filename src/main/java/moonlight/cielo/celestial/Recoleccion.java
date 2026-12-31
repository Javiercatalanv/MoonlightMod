package moonlight.cielo.celestial;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import moonlight.cielo.Marcas;
import moonlight.cielo.celestial.MemoriaCelestial.Estado;
import moonlight.cielo.logica.celestial.Cosecha;
import moonlight.cielo.logica.celestial.PlanoSantuario;
import moonlight.cielo.logica.celestial.UltimaOrden;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Los tres minutos en que quienes vencieron pueden llevarse parte del santuario. Cada victoria da una sola vez, con su clave. El reloj es el del
 * servidor y es de todos: no se alarga por morir, salir ni desconectarse. Las reglas están en docs/aelyra/contrato.md, sección 29.
 */
public final class Recoleccion {
    enum Fase { DESENLACE, RECOLECCION }

    private static final int VERSION = 1;
    /** Si la escena se pierde sin avisar que terminó, se da por terminada cuando ya no puede faltarle nada. */
    private static final int ESCENA = UltimaOrden.PROMESA + UltimaOrden.DESPEDIDA + UltimaOrden.EQUILIBRIO + 100;

    /** La parte que se guarda. */
    static final class Sesion {
        final UUID clave;
        Fase fase = Fase.DESENLACE;
        int queda = Cosecha.DURA;
        /** Quienes ganaron esta vez, y quienes de ellos ya se fueron por su cuenta o murieron. */
        final Set<UUID> elegibles = new LinkedHashSet<>(), fuera = new LinkedHashSet<>();
        /** Lo que ya se entregó, contado como `BlockPos`. */
        final LongSet sacados = new LongOpenHashSet();

        Sesion(UUID clave) {
            this.clave = clave;
        }

        CompoundTag guardar() {
            var datos = new CompoundTag();
            datos.putInt("version", VERSION);
            datos.putUUID("clave", clave);
            datos.putString("fase", fase.name());
            datos.putInt("queda", queda);
            datos.put("elegibles", MemoriaCelestial.ids(elegibles));
            datos.put("fuera", MemoriaCelestial.ids(fuera));
            datos.put("sacados", new LongArrayTag(sacados.toLongArray()));
            return datos;
        }

        /** Nulo si no se entiende: entonces no hay permiso. */
        static Sesion leer(CompoundTag datos) {
            if (datos.getInt("version") != VERSION || !datos.hasUUID("clave")) return null;
            var sesion = new Sesion(datos.getUUID("clave"));
            try {
                sesion.fase = Fase.valueOf(datos.getString("fase"));
            } catch (IllegalArgumentException desconocida) {
                return null;
            }
            sesion.queda = Math.clamp(datos.getInt("queda"), 0, Cosecha.DURA);
            for (var id : datos.getList("elegibles", Tag.TAG_INT_ARRAY)) sesion.elegibles.add(net.minecraft.nbt.NbtUtils.loadUUID(id));
            for (var id : datos.getList("fuera", Tag.TAG_INT_ARRAY)) sesion.fuera.add(net.minecraft.nbt.NbtUtils.loadUUID(id));
            for (long uno : datos.getLongArray("sacados")) sesion.sacados.add(uno);
            return sesion;
        }
    }

    /** En qué tick del servidor se abrió: en ese mismo tick todavía no se puede sacar nada. */
    private static int abrio;
    private static boolean recien;
    /** Se reanudó tras un reinicio y falta que se lea el santuario del disco. */
    private static boolean esperando;
    private static int escena;
    /** Quienes han estado adentro desde que partió el servidor. A los demás que aparezcan afuera se los deja volver una vez. */
    private static final Set<UUID> VISTOS = new HashSet<>();
    /** Lo que cada persona empezó a picar, con la mano y a la vista. */
    private static final Map<UUID, LinkedHashMap<BlockPos, Integer>> PICAN = new HashMap<>();
    /** Lo entregado en este tick, por si al final el bloque sigue ahí. */
    private static final Map<BlockPos, BlockState> DUDOSOS = new HashMap<>();

    private Recoleccion() {}

    private static Component dice(String clave, Object... datos) {
        return Component.translatable("mensaje.moonlight_cielo." + clave, datos).withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    // ------------------------------------------------------------- una sesión

    /** Al vencer de verdad. Se guarda junto con los premios, y todavía no da permiso para nada. */
    static UUID conceder(MemoriaCelestial memoria, Iterable<UUID> quienes) {
        var sesion = new Sesion(UUID.randomUUID());
        quienes.forEach(sesion.elegibles::add);
        // Quien cayó peleando también ganó, pero ya no está adentro.
        sesion.fuera.addAll(memoria.caidos);
        memoria.cosecha = sesion;
        olvidar();
        VISTOS.addAll(sesion.elegibles);
        return sesion.clave;
    }

    /** Cuando termina la escena. Solo sirve una vez, y solo para la victoria que la trajo. */
    static void empezar(MinecraftServer servidor, UUID clave) {
        var memoria = MemoriaCelestial.de(servidor);
        var sesion = memoria.cosecha;
        if (memoria.estado != Estado.VICTORIA || sesion == null || !sesion.clave.equals(clave) || sesion.fase != Fase.DESENLACE) return;
        sesion.fase = Fase.RECOLECCION;
        sesion.queda = Cosecha.DURA;
        abrio = servidor.getTickCount();
        recien = true;
        if (!Bitacora.anotar(servidor, clave, "t " + (Cosecha.DURA - Cosecha.TRAMO), true)) sesion.queda = 0;
        memoria.asegurar(servidor);
        var mundo = Santuario.mundo(servidor);
        for (var quien : mundo.players()) if (sesion.elegibles.contains(quien.getUUID())) quien.displayClientMessage(dice("recoleccion_empieza"), false);
    }

    /** Un tick de la victoria. Verdadero cuando hay que cerrar el santuario. */
    static boolean avanzar(MinecraftServer servidor, ServerLevel mundo, MemoriaCelestial memoria, boolean vacio) {
        var sesion = memoria.cosecha;
        reconciliar(servidor, mundo, sesion);
        if (esperando) {
            if (!Santuario.leido(mundo)) return false;
            esperando = false;
            // Si no está lo que tiene que estar, no se da permiso sobre algo que no es la arena.
            if (!entera(mundo)) return true;
            abrio = servidor.getTickCount();
            recien = true;
        }
        for (var quien : mundo.players()) if (sesion.elegibles.contains(quien.getUUID())) VISTOS.add(quien.getUUID());
        if (vacio && seFueron(servidor, mundo, sesion)) return true;
        if (sesion.fase == Fase.DESENLACE) {
            if (ReyEspectral.desenlace(mundo) == null && ++escena > ESCENA) {
                Escena.vence(mundo);
                empezar(servidor, sesion.clave);
                recien = false;
            }
            return false;
        }
        if (recien) recien = false;
        else sesion.queda--;
        if (sesion.queda <= 0) return true;
        if (sesion.queda % Cosecha.TRAMO == 0) {
            memoria.setDirty();
            // Se anota lo que va a quedar al final de este tramo, antes de darlo.
            if (!Bitacora.anotar(servidor, sesion.clave, "t " + Math.max(0, sesion.queda - Cosecha.TRAMO), true)) return true;
            int faltan = sesion.queda / 20;
            for (var quien : mundo.players()) if (puede(sesion, quien)) quien.displayClientMessage(dice("recoleccion_queda", "%d:%02d".formatted(faltan / 60, faltan % 60)), true);
        }
        return false;
    }

    /** Nadie que pueda volver: todos salieron por su cuenta o murieron. Quien se desconectó todavía puede. */
    private static boolean seFueron(MinecraftServer servidor, ServerLevel mundo, Sesion sesion) {
        for (var id : sesion.elegibles) {
            var quien = servidor.getPlayerList().getPlayer(id);
            if (quien != null && quien.level() != mundo && VISTOS.contains(id)) sesion.fuera.add(id);
            if (!sesion.fuera.contains(id)) return false;
        }
        return true;
    }

    /** Tocó el altar para salir, o murió adentro. No vuelve. */
    static void sale(MinecraftServer servidor, UUID quien) {
        var memoria = MemoriaCelestial.de(servidor);
        if (memoria.cosecha == null || !memoria.cosecha.elegibles.contains(quien)) return;
        memoria.cosecha.fuera.add(quien);
        memoria.setDirty();
    }

    /** Volvió a tiempo y se le contó la victoria: también le toca lo que quede. */
    static void llega(MinecraftServer servidor, UUID quien) {
        var memoria = MemoriaCelestial.de(servidor);
        if (memoria.estado == Estado.VICTORIA && memoria.cosecha != null && memoria.cosecha.elegibles.add(quien)) memoria.setDirty();
    }

    /** Estaba adentro cuando se cortó el servidor y apareció afuera: el altar lo deja volver. */
    static boolean puedeVolver(ServerPlayer quien) {
        var sesion = MemoriaCelestial.de(quien.getServer()).cosecha;
        return sesion != null && quien.isAlive() && sesion.elegibles.contains(quien.getUUID()) && !sesion.fuera.contains(quien.getUUID()) && VISTOS.add(quien.getUUID());
    }

    /** Se acaba el permiso, antes que nada más. La clave queda anotada como gastada y no vuelve a servir. */
    static void gastar(MinecraftServer servidor, MemoriaCelestial memoria) {
        var sesion = memoria.cosecha;
        memoria.cosecha = null;
        if (sesion == null) return;
        memoria.gastada = sesion.clave;
        Bitacora.anotar(servidor, sesion.clave, "c", true);
        olvidar();
    }

    private static void olvidar() {
        esperando = recien = false;
        escena = 0;
        VISTOS.clear();
        PICAN.clear();
        DUDOSOS.clear();
    }

    // ------------------------------------------------------------- tras un reinicio

    /** Al partir. Falso si no hay nada que reanudar, y entonces se sigue como siempre: dormido y recogiendo lo que quedó. */
    static boolean reanudar(MinecraftServer servidor, MemoriaCelestial memoria) {
        var sesion = memoria.cosecha;
        if (memoria.estado != Estado.VICTORIA || sesion == null || sesion.clave.equals(memoria.gastada)) return false;
        boolean[] cerrada = new boolean[1];
        boolean bien = Bitacora.leer(servidor, sesion.clave, (que, dato) -> {
            switch (que) {
                case 't' -> {
                    sesion.fase = Fase.RECOLECCION;
                    sesion.queda = Math.min(sesion.queda, Math.toIntExact(Math.clamp(dato, 0, Cosecha.DURA)));
                }
                case 'p' -> sesion.sacados.add(dato.longValue());
                case 'l' -> sesion.sacados.remove(dato.longValue());
                default -> cerrada[0] = true;
            }
        });
        if (!bien || cerrada[0] || sesion.queda <= 0) return false;
        olvidar();
        esperando = true;
        // La escena que se cortó no se repite: se da por terminada.
        escena = ESCENA;
        memoria.setDirty();
        return true;
    }

    /** En un cierre normal se guarda lo exacto, y la bitácora sobra. */
    static void alCerrar(MinecraftServer servidor, MemoriaCelestial memoria) {
        if (memoria.cosecha == null) return;
        memoria.asegurar(servidor);
        Bitacora.borrar(servidor);
    }

    @SubscribeEvent
    static void cerro(ServerStoppedEvent evento) {
        olvidar();
        Bitacora.soltar();
    }

    private static boolean entera(ServerLevel mundo) {
        for (var donde : new BlockPos[] {Santuario.altar(), Santuario.TRONO, Santuario.CENTRO.offset(0, -1, 38), Santuario.CENTRO.offset(0, -2, 0)}) {
            if (!sigue(mundo, donde.getX() - Santuario.CENTRO.getX(), donde.getY() - Santuario.CENTRO.getY(), donde.getZ() - Santuario.CENTRO.getZ())) return false;
        }
        return true;
    }

    // ------------------------------------------------------------- un bloque

    private static boolean puede(Sesion sesion, ServerPlayer quien) {
        return sesion.elegibles.contains(quien.getUUID()) && !sesion.fuera.contains(quien.getUUID()) && quien.isAlive() && !(quien instanceof FakePlayer)
            && quien.level().dimension() == Santuario.LLAVE && quien.hasData(Celestial.REGRESO) && quien.gameMode.getGameModeForPlayer() == GameType.SURVIVAL;
    }

    private static boolean sigue(ServerLevel mundo, int x, int y, int z) {
        var pieza = PlanoSantuario.pieza(x, y, z);
        return mundo.getBlockState(Santuario.CENTRO.offset(x, y, z)).is(PaletaSantuario.de(pieza).getBlock());
    }

    /** Si ese bloque, tal como está, es uno de los que se pueden llevar. */
    static boolean permite(ServerLevel mundo, BlockPos donde, BlockState hay, LongSet sacados) {
        if (sacados.contains(donde.asLong())) return false;
        int x = donde.getX() - Santuario.CENTRO.getX(), y = donde.getY() - Santuario.CENTRO.getY(), z = donde.getZ() - Santuario.CENTRO.getZ();
        if (!Cosecha.permite(x, y, z, (a, b, c) -> sigue(mundo, a, b, c))) return false;
        var pide = PaletaSantuario.de(PlanoSantuario.pieza(x, y, z));
        if (!hay.is(pide.getBlock()) || mundo.getBlockEntity(donde) != null) return false;
        if (!MaterialesSantuario.seLleva(hay.getBlock()) && Marcas.original(donde, hay) == null) return false;
        if (hay == pide) return true;
        // Las uniones cambian solas al sacar un vecino. Lo demás tiene que estar igual.
        for (var propiedad : pide.getProperties()) if (!igual(hay, pide, propiedad) && !(union(propiedad) && faltaVecino(mundo, donde, sacados))) return false;
        return true;
    }

    private static <T extends Comparable<T>> boolean igual(BlockState uno, BlockState otro, Property<T> cual) {
        return uno.getValue(cual).equals(otro.getValue(cual));
    }

    private static boolean union(Property<?> cual) {
        return cual == MaterialesSantuario.Columna.ARRIBA || cual == MaterialesSantuario.Columna.ABAJO || cual == MaterialesSantuario.Trazo.MASCARA || cual == StairBlock.SHAPE;
    }

    private static boolean faltaVecino(ServerLevel mundo, BlockPos donde, LongSet sacados) {
        for (var hacia : Direction.values()) if (sacados.contains(donde.relative(hacia).asLong()) && mundo.isEmptyBlock(donde.relative(hacia))) return true;
        return false;
    }

    /** Empieza a picar. Aquí se mira que lo vea: una herramienta que rompe a la redonda no pasa por aquí. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void pica(PlayerInteractEvent.LeftClickBlock evento) {
        if (evento.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START || !(evento.getEntity() instanceof ServerPlayer quien) || quien.level().dimension() != Santuario.LLAVE) return;
        var memoria = MemoriaCelestial.de(quien.getServer());
        if (memoria.cosecha == null || !puede(memoria.cosecha, quien) || !ve(quien, evento.getPos())) return;
        var pican = PICAN.computeIfAbsent(quien.getUUID(), id -> new LinkedHashMap<>());
        pican.remove(evento.getPos());
        pican.put(evento.getPos().immutable(), quien.getServer().getTickCount());
        // Con la conexión lenta Minecraft termina el anterior un poco después de empezar el siguiente.
        while (pican.size() > 3) pican.remove(pican.keySet().iterator().next());
    }

    private static boolean ve(ServerPlayer quien, BlockPos donde) {
        var ojo = quien.getEyePosition();
        for (var hacia : Direction.values()) {
            var punto = Vec3.atCenterOf(donde).add(Vec3.atLowerCornerOf(hacia.getNormal()).scale(0.45));
            var da = quien.level().clip(new ClipContext(ojo, punto, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, quien));
            if (da.getType() == HitResult.Type.MISS || da.getBlockPos().equals(donde)) return true;
        }
        return false;
    }

    /** La única excepción a la protección. Solo dice que por aquí no se cancela: cualquier otro mod puede hacerlo después. */
    static boolean autoriza(BlockEvent.BreakEvent evento) {
        if (!(evento.getPlayer() instanceof ServerPlayer quien) || !(evento.getLevel() instanceof ServerLevel mundo) || mundo.dimension() != Santuario.LLAVE) return false;
        var servidor = mundo.getServer();
        var memoria = MemoriaCelestial.de(servidor);
        var sesion = memoria.cosecha;
        if (memoria.estado != Estado.VICTORIA || sesion == null || sesion.fase != Fase.RECOLECCION || esperando || sesion.queda <= 0 || servidor.getTickCount() <= abrio || !puede(sesion, quien)) return false;
        var donde = evento.getPos();
        var pican = PICAN.get(quien.getUUID());
        if (pican == null || pican.remove(donde) == null || !quien.canInteractWithBlock(donde, 1)) return false;
        return permite(mundo, donde, mundo.getBlockState(donde), sesion.sacados);
    }

    /** Nadie lo canceló: se anota antes de que caiga nada. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void rompe(BlockEvent.BreakEvent evento) {
        if (!(evento.getLevel() instanceof ServerLevel mundo) || mundo.dimension() != Santuario.LLAVE || !(evento.getPlayer() instanceof ServerPlayer quien)
            || quien.gameMode.getGameModeForPlayer() != GameType.SURVIVAL) return;
        var memoria = MemoriaCelestial.de(mundo.getServer());
        var sesion = memoria.cosecha;
        if (sesion == null || sesion.fase != Fase.RECOLECCION) return;
        var donde = evento.getPos().immutable();
        if (!sesion.sacados.add(donde.asLong())) {
            evento.setCanceled(true);
            return;
        }
        if (!Bitacora.anotar(mundo.getServer(), sesion.clave, "p " + donde.asLong(), false)) {
            sesion.sacados.remove(donde.asLong());
            sesion.queda = 0;
            evento.setCanceled(true);
            return;
        }
        memoria.setDirty();
        DUDOSOS.put(donde, mundo.getBlockState(donde));
    }

    /** Si al final el bloque sigue ahí, no se entregó: se libera. */
    private static void reconciliar(MinecraftServer servidor, ServerLevel mundo, Sesion sesion) {
        if (DUDOSOS.isEmpty()) return;
        DUDOSOS.forEach((donde, era) -> {
            if (mundo.getBlockState(donde) == era && Bitacora.anotar(servidor, sesion.clave, "l " + donde.asLong(), false)) sesion.sacados.remove(donde.asLong());
        });
        DUDOSOS.clear();
    }

    /** Para las pruebas: cuántos ticks quedan, o -1 si no se está recogiendo. */
    public static int queda(MinecraftServer servidor) {
        var sesion = MemoriaCelestial.de(servidor).cosecha;
        return sesion == null || sesion.fase != Fase.RECOLECCION || esperando ? -1 : sesion.queda;
    }

    public static int sacados(MinecraftServer servidor) {
        var sesion = MemoriaCelestial.de(servidor).cosecha;
        return sesion == null ? 0 : sesion.sacados.size();
    }
}
