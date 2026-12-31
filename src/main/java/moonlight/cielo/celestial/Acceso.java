package moonlight.cielo.celestial;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import moonlight.cielo.celestial.MemoriaCelestial.Estado;
import moonlight.cielo.celestial.MemoriaCelestial.Pendiente;
import moonlight.cielo.Tronos;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.libro.Libro;
import moonlight.cielo.mar.Mar;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Las reglas del santuario: quién lo abre, quién entra, y qué pasa al morir, al irse, al ganar, al perder y al cerrarse el
 * servidor. Hay uno solo, y lo que importa queda en `MemoriaCelestial`. La pelea misma la lleva `Encuentro`.
 *
 * DORMIDO → ABRIENDO (se arma) → ABIERTO (se entra) → PELEA → VICTORIA → DORMIDO. Una derrota va directo a DORMIDO.
 */
public final class Acceso {
    /** Cuánto espera abierto sin nadie adentro, y cuánto como máximo antes de invocar. */
    static final int SIN_NADIE = 20 * 60, MAXIMO_ABIERTO = 20 * 60 * 10;
    static final int CELEBRAN = 20 * 60 * 3;
    /** Sin nadie en pie se pierde en 10 segundos. */
    static final int SOLOS = 200;
    /**
     * Lo que puede estar afuera cada persona en toda una pelea, sumando todas las veces que se desconecte o se vaya. Después
     * abandonó: no vuelve a entrar ni se le cuenta la victoria. La vida de Aelyra no cambia por eso.
     */
    static final int MARGEN = 20 * 60;
    private static final TicketType<ChunkPos> ENTREGA = TicketType.create("moonlight_altar", java.util.Comparator.comparingLong(ChunkPos::toLong), 100);

    private static Santuario.Obra obra;
    /** Cuántas veces se repasó la obra: no se abre hasta que una pasada entera no encuentre nada que arreglar. */
    private static int repasos;
    /** La pelea que empezó por el altar. */
    private static Encuentro pelea;
    private static int tiempo, vacio;
    /** Tras un cierre a medias, se espera a leer lo que quedó en el piso para devolverlo. */
    private static boolean recuperando;
    /** Cuántos ticks lleva afuera cada participante en esta pelea, en total. Solo vuelve a cero en un encuentro nuevo. */
    private static final Map<UUID, Integer> gastado = new HashMap<>();
    /** Quienes están afuera ahora mismo y todavía pueden volver. */
    private static final Set<UUID> ausentes = new HashSet<>();
    /** A quienes se les acabó el margen en esta pelea. */
    private static final Set<UUID> abandonaron = new HashSet<>();

    private Acceso() {}

    public static Estado estado(MinecraftServer servidor) {
        return MemoriaCelestial.de(servidor).estado;
    }

    /** Cuántas veces ha vencido esa persona a Aelyra en el santuario. */
    public static int victorias(MinecraftServer servidor, UUID quien) {
        return MemoriaCelestial.de(servidor).victorias.getOrDefault(quien, 0);
    }

    /** Cuántos ticks le quedan a esa persona para estar afuera en esta pelea. */
    public static int margen(UUID quien) {
        return Math.max(0, MARGEN - gastado.getOrDefault(quien, 0));
    }

    private static Component dice(String clave, Object... datos) {
        return Component.translatable("mensaje.moonlight_cielo." + clave, datos).withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    // ------------------------------------------------------------- tocar un altar

    static Component tocar(ServerPlayer quien, BlockPos donde, ItemStack objeto) {
        // Las máquinas de otros mods tocan bloques con una persona de mentira.
        if (quien.isSpectator() || quien instanceof FakePlayer) return null;
        if (quien.level().dimension() == Santuario.LLAVE) return adentro(quien, objeto);
        // Entrar se puede desde el altar que abrió, esté donde esté.
        var memoria = MemoriaCelestial.de(quien.getServer());
        boolean este = GlobalPos.of(quien.level().dimension(), donde).equals(memoria.altar) && memoria.estado != Estado.DORMIDO;
        if (!este && quien.level().dimension() != Mar.LLAVE) return dice("altar_celestial_aqui_no");
        if (objeto.is(Celestial.CORONA_DORMIDA.get())) return despertar(quien, donde);
        if (este) {
            return switch (memoria.estado) {
                case ABIERTO -> entrar(quien) ? null : dice("santuario_no_entra");
                case ABRIENDO -> dice("santuario_abriendo");
                case VICTORIA -> {
                    if (!Recoleccion.puedeVolver(quien)) yield dice("santuario_vencida");
                    llevar(quien);
                    yield null;
                }
                default -> {
                    // Quien se fue sin querer puede volver mientras le quede margen.
                    if (quien.isAlive() && enPie(memoria, quien.getUUID())) {
                        llevar(quien);
                        yield null;
                    }
                    yield dice(memoria.caidos.contains(quien.getUUID()) ? "santuario_caido" : "santuario_peleando");
                }
            };
        }
        if (!objeto.is(Celestial.CORONA.get())) return dice("altar_celestial_pide");
        var falla = abrir(quien.serverLevel(), donde, quien);
        return dice(falla == null ? "santuario_abriendo" : falla);
    }

    /** El alma se muestra, no se gasta. */
    private static Component despertar(ServerPlayer quien, BlockPos altar) {
        if (!quien.getInventory().contains(objeto -> objeto.is(Castillos.ALMA.get()))) return dice("corona_pide_alma");
        quien.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, Celestial.CORONA.get().getDefaultInstance());
        Escena.despiertaCorona(quien.serverLevel(), altar);
        return dice("corona_despierta");
    }

    private static Component adentro(ServerPlayer quien, ItemStack objeto) {
        switch (estado(quien.getServer())) {
            case ABIERTO -> {
                if (objeto.is(Celestial.CORONA.get())) {
                    var falla = invocar(quien.getServer());
                    return falla == null ? null : dice(falla);
                }
            }
            case PELEA -> {
                return dice("santuario_no_hay_salida");
            }
            case VICTORIA -> Recoleccion.sale(quien.getServer(), quien.getUUID());
            default -> {}
        }
        salir(quien);
        return null;
    }

    // ------------------------------------------------------------- abrir, entrar, invocar

    /** Empieza a abrir el paso. Nada si se pudo; si no, por qué. */
    static String abrir(ServerLevel mundo, BlockPos altar, ServerPlayer portador) {
        var servidor = mundo.getServer();
        var memoria = MemoriaCelestial.de(servidor);
        var santuario = Santuario.mundo(servidor);
        if (santuario == null) return "santuario_no_existe";
        if (memoria.estado != Estado.DORMIDO || recuperando || Encuentro.actual() != null) return "santuario_ocupado";
        if (mundo.getDifficulty() == Difficulty.PEACEFUL) return "altar_pacifico";
        memoria.estado = Estado.ABRIENDO;
        memoria.altar = GlobalPos.of(mundo.dimension(), altar.immutable());
        memoria.portador = portador == null ? null : portador.getUUID();
        memoria.participantes.clear();
        memoria.caidos.clear();
        memoria.asegurar(servidor);
        tiempo = vacio = repasos = 0;
        Santuario.cargar(santuario, true);
        obra = new Santuario.Obra(santuario);
        Escena.empiezaAAbrir(mundo, altar);
        return null;
    }

    static boolean entrar(ServerPlayer quien) {
        var servidor = quien.getServer();
        if (estado(servidor) != Estado.ABIERTO || !quien.isAlive() || quien.level().dimension() == Santuario.LLAVE) return false;
        llevar(quien);
        quien.displayClientMessage(dice("santuario_entra"), false);
        Visita.empezar(quien);
        return true;
    }

    private static void llevar(ServerPlayer quien) {
        var mundo = Santuario.mundo(quien.getServer());
        var llega = Santuario.llegada(adentro(mundo).size());
        if (!quien.hasData(Celestial.REGRESO)) quien.setData(Celestial.REGRESO, Regreso.de(quien));
        quien.stopRiding();
        quien.ejectPassengers();
        quien.resetFallDistance();
        quien.teleportTo(mundo, llega.x, llega.y, llega.z, 180, 0);
        Escena.entra(quien);
        Libro.conocerSantuario(quien);
    }

    /** Los que entraron por el altar. Quien vino a mirar en creativo o de espectador no cuenta. */
    private static List<ServerPlayer> adentro(ServerLevel mundo) {
        return mundo.getPlayers(quien -> quien.hasData(Celestial.REGRESO));
    }

    /** Llama a Aelyra: su trono se enciende tres segundos y después aparece. Llamarla otra vez mientras tanto no cambia nada. */
    static String invocar(MinecraftServer servidor) {
        var mundo = Santuario.mundo(servidor);
        if (mundo == null || estado(servidor) != Estado.ABIERTO) return "santuario_no_abierto";
        if (Tronos.despierta(mundo, Santuario.TRONO)) return null;
        if (mundo.getDifficulty() == Difficulty.PEACEFUL) return "altar_pacifico";
        if (adentro(mundo).stream().noneMatch(quien -> quien.isAlive() && !quien.isSpectator())) return "santuario_vacio";
        if (Encuentro.actual() != null) return "aelyra_ya_esta";
        Tronos.poner(mundo, Santuario.TRONO, Tronos.Estado.DESPIERTA);
        return null;
    }

    /** Aparece. Pelean todos los que estén adentro en este momento, y nadie más. Nada si se pudo; si no, por qué. */
    private static String aparece(ServerLevel mundo, MemoriaCelestial memoria) {
        if (mundo.getDifficulty() == Difficulty.PEACEFUL) return "altar_pacifico";
        memoria.participantes.clear();
        memoria.caidos.clear();
        for (var quien : adentro(mundo)) if (quien.isAlive() && !quien.isSpectator()) memoria.participantes.add(quien.getUUID());
        if (memoria.participantes.isEmpty()) return "santuario_vacio";
        pelea = Encuentro.empezar(mundo, Santuario.centro(), new Lugar(mundo));
        if (pelea == null) {
            memoria.participantes.clear();
            return "aelyra_ya_esta";
        }
        gastado.clear();
        ausentes.clear();
        abandonaron.clear();
        pelea.jefa().aparecer();
        memoria.estado = Estado.PELEA;
        memoria.asegurar(mundo.getServer());
        Escena.invoca(mundo);
        return null;
    }

    /** El santuario visto desde la pelea. */
    static boolean esCombateDelSantuario(Recinto recinto) {
        return recinto instanceof Lugar;
    }

    private record Lugar(ServerLevel mundo) implements Recinto {
        private MemoriaCelestial memoria() {
            return MemoriaCelestial.de(mundo.getServer());
        }

        @Override
        public double alcance() {
            return 90;
        }

        /** El tajo llega a 16: con esto no sale de la plataforma. */
        @Override
        public double correa() {
            return 34;
        }

        @Override
        public boolean pilares() {
            return true;
        }

        @Override
        public boolean cuenta(ServerPlayer quien) {
            return enPie(memoria(), quien.getUUID());
        }

        @Override
        public UUID portador() {
            return memoria().portador;
        }

        @Override
        public int paciencia() {
            return ausentes.isEmpty() ? SOLOS : Integer.MAX_VALUE;
        }

        @Override
        public void cerrar(boolean gano) {
            termino(mundo, gano);
        }
    }

    private static boolean enPie(MemoriaCelestial memoria, UUID quien) {
        return memoria.participantes.contains(quien) && !memoria.caidos.contains(quien);
    }

    // ------------------------------------------------------------- terminar

    private static void termino(ServerLevel mundo, boolean gano) {
        var memoria = MemoriaCelestial.de(mundo.getServer());
        if (memoria.estado != Estado.PELEA) return;
        if (!gano) {
            Escena.derrota(mundo);
            cerrar(mundo.getServer());
            return;
        }
        var ganan = memoria.participantes.stream().filter(quien -> !ausentes.contains(quien)).toList();
        var clave = pelea == null || pelea.ayudada ? null : Recoleccion.conceder(memoria, ganan);
        // También quien cayó peleando. A quien está desconectado se le cuenta si alcanza a volver.
        for (var quien : memoria.participantes) {
            if (!ausentes.contains(quien)) {
                acreditar(memoria, quien);
                var esta = mundo.getServer().getPlayerList().getPlayer(quien);
                if (esta != null) Logros.dar(esta, Logros.ULTIMA_ORDEN);
            }
            else if (mundo.getServer().getPlayerList().getPlayer(quien) == null) memoria.porVolver.put(quien, margen(quien));
        }
        ausentes.clear();
        memoria.estado = Estado.VICTORIA;
        memoria.asegurar(mundo.getServer());
        tiempo = 0;
        // Si hay desenlace, la celebración espera a que termine. Se puede salir igual en cualquier momento.
        var rey = ReyEspectral.desenlace(mundo);
        Runnable alFinal = () -> {
            Escena.vence(mundo);
            if (clave != null) Recoleccion.empezar(mundo.getServer(), clave);
        };
        if (rey == null) alFinal.run();
        else rey.alFinal = alFinal;
        if (clave == null || rey != null) for (var quien : mundo.players()) quien.displayClientMessage(dice(clave == null ? "santuario_vuelve" : "santuario_escena"), false);
    }

    /** Devuelve a todos, manda al altar lo que quedó en el piso y lo deja dormido. Sirve en cualquier estado. */
    static void cerrar(MinecraftServer servidor) {
        var memoria = MemoriaCelestial.de(servidor);
        if (memoria.estado == Estado.DORMIDO) return;
        boolean enCalma = memoria.estado == Estado.ABIERTO || memoria.estado == Estado.VICTORIA;
        Recoleccion.gastar(servidor, memoria);
        // Primero el estado: si la pelea sigue, terminarla vuelve a pasar por aquí y ya no encuentra nada que hacer.
        memoria.estado = Estado.DORMIDO;
        var mundo = Santuario.mundo(servidor);
        Tronos.poner(mundo, Santuario.TRONO, Tronos.Estado.CALMA);
        var actual = Encuentro.actual();
        if (actual != null && actual.en(mundo)) actual.terminar();
        pelea = null;
        ReyEspectral.despedir(mundo);
        barrer(mundo, memoria);
        for (var quien : adentro(mundo)) {
            if (!quien.isAlive()) continue;
            if (enCalma) quien.displayClientMessage(dice("santuario_cerrado"), true);
            salir(quien);
        }
        memoria.participantes.clear();
        memoria.caidos.clear();
        ausentes.clear();
        apagarAltar(servidor, memoria);
        obra = null;
        Santuario.cargar(mundo, false);
        memoria.asegurar(servidor);
        // Ya está guardado que se cerró.
        Bitacora.borrar(servidor);
    }

    private static void apagarAltar(MinecraftServer servidor, MemoriaCelestial memoria) {
        marcarAltar(servidor, memoria, false);
        var donde = memoria.altar == null ? null : servidor.getLevel(memoria.altar.dimension());
        if (donde != null) Escena.seCierra(donde, memoria.altar.pos());
    }

    private static void marcarAltar(MinecraftServer servidor, MemoriaCelestial memoria, boolean abierto) {
        var mundo = memoria.altar == null ? null : servidor.getLevel(memoria.altar.dimension());
        if (mundo == null) return;
        var estado = mundo.getBlockState(memoria.altar.pos());
        if (estado.is(Celestial.ALTAR.get())) mundo.setBlock(memoria.altar.pos(), estado.setValue(AltarCelestialBloque.ABIERTO, abierto), Block.UPDATE_ALL);
    }

    /** Vuelve a donde estaba antes de entrar. */
    static void salir(ServerPlayer quien) {
        if (!quien.hasData(Celestial.REGRESO)) {
            alAltar(quien);
            return;
        }
        quien.getData(Celestial.REGRESO).devolver(quien);
        quien.removeData(Celestial.REGRESO);
    }

    /** Para quien apareció adentro sin haber entrado: junto al último altar, o donde nace todo el mundo. */
    private static void alAltar(ServerPlayer quien) {
        var servidor = quien.getServer();
        var altar = MemoriaCelestial.de(servidor).altar;
        var mundo = altar == null ? null : servidor.getLevel(altar.dimension());
        quien.resetFallDistance();
        if (mundo != null) {
            var a = Vec3.atBottomCenterOf(altar.pos().above());
            quien.teleportTo(mundo, a.x, a.y, a.z, quien.getYRot(), 0);
            return;
        }
        var nace = Vec3.atBottomCenterOf(servidor.overworld().getSharedSpawnPos());
        quien.teleportTo(servidor.overworld(), nace.x, nace.y, nace.z, quien.getYRot(), 0);
    }

    // ------------------------------------------------------------- los premios

    /** Cuánto oro divino recibe cada persona por victoria. */
    static final int ORO = 2;

    /** Una victoria más, con lo que se gana. Pasa una sola vez por pelea y persona, y no depende de que se vea el desenlace. */
    private static void acreditar(MemoriaCelestial memoria, UUID quien) {
        memoria.victorias.merge(quien, 1, Integer::sum);
        var suyo = memoria.premios.computeIfAbsent(quien, id -> new java.util.ArrayList<>());
        suyo.add(Reliquias.ALMA.get().getDefaultInstance());
        suyo.add(new ItemStack(Reliquias.ORO.get(), ORO));
        if (memoria.coronados.add(quien)) suyo.add(Reliquias.CORONA.get().getDefaultInstance());
        if (memoria.trofeos.add(quien)) suyo.add(Reliquias.TROFEO_OBJETO.get().getDefaultInstance());
    }

    /** Algo que se ganó esa persona, en cualquier parte del mod: se escribe ya, y espera a que esté y le quepa. */
    public static void premio(MinecraftServer servidor, UUID quien, ItemStack que) {
        var memoria = MemoriaCelestial.de(servidor);
        memoria.premios.computeIfAbsent(quien, id -> new java.util.ArrayList<>()).add(que);
        memoria.asegurar(servidor);
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.levelgen.structure.Structure> RUINAS =
        net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE, moonlight.cielo.MoonLightCielo.id("ruinas_en_mapa"));

    /** La primera vez que alguien vence al Moon King, su mapa a las ruinas de mármol más cercanas. Uno por persona, para siempre. */
    public static void mapaDelRey(ServerLevel mundo, java.util.Collection<UUID> quienes, BlockPos desde) {
        var memoria = MemoriaCelestial.de(mundo.getServer());
        var faltan = quienes.stream().filter(id -> id != null && !memoria.mapas.contains(id)).toList();
        if (faltan.isEmpty()) return;
        var ruinas = mundo.findNearestMapStructure(RUINAS, desde, 60, false);
        // Si no hay ninguna cerca no se le anota: lo recibirá la próxima vez.
        if (ruinas == null) return;
        var mapa = net.minecraft.world.item.MapItem.create(mundo, ruinas.getX(), ruinas.getZ(), (byte) 2, true, true);
        net.minecraft.world.item.MapItem.renderBiomePreviewMap(mundo, mapa);
        net.minecraft.world.level.saveddata.maps.MapItemSavedData.addTargetDecoration(mapa, ruinas, "+", net.minecraft.world.level.saveddata.maps.MapDecorationTypes.RED_X);
        mapa.set(net.minecraft.core.component.DataComponents.ITEM_NAME, Component.translatable("item.moonlight_cielo.mapa_ruinas"));
        for (var id : faltan) {
            memoria.mapas.add(id);
            premio(mundo.getServer(), id, mapa.copy());
        }
    }

    /** Quien venció estando desconectado, o antes de que existiera el logro, lo recibe al entrar. */
    @SubscribeEvent
    static void reconoce(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent evento) {
        if (evento.getEntity() instanceof ServerPlayer quien && victorias(quien.getServer(), quien.getUUID()) > 0) Logros.dar(quien, Logros.ULTIMA_ORDEN);
    }

    /** Leyó en el libro las dieciséis promesas y respuestas. */
    public static void cieloCompartido(ServerPlayer quien) {
        Logros.dar(quien, Logros.CIELO_COMPARTIDO);
    }

    /** Cuántas cosas ganó esa persona y todavía no recibe. */
    public static int debe(MinecraftServer servidor, UUID quien) {
        return MemoriaCelestial.de(servidor).premios.getOrDefault(quien, List.of()).size();
    }

    /** Lo mismo, contando solo ese objeto. */
    public static int debe(MinecraftServer servidor, UUID quien, net.minecraft.world.item.Item que) {
        return MemoriaCelestial.de(servidor).premios.getOrDefault(quien, List.of()).stream().filter(cosa -> cosa.is(que)).mapToInt(ItemStack::getCount).sum();
    }

    /** Si entra entero: en un lugar libre, o encima de otros iguales. */
    private static boolean cabe(net.minecraft.world.entity.player.Inventory donde, ItemStack que) {
        int junto = donde.getSlotWithRemainingSpace(que);
        return donde.getFreeSlot() >= 0 || junto >= 0 && donde.getItem(junto).getCount() + que.getCount() <= que.getMaxStackSize();
    }

    /** Quienes ya saben que no les cabe. */
    private static final Set<UUID> llenos = new HashSet<>();

    /** Lo que se le debe a cada quien, cuando esté y le quepa. Quien mira el desenlace lo recibe al final. */
    private static void premiar(MinecraftServer servidor, ServerLevel mundo, MemoriaCelestial memoria) {
        boolean mirando = ReyEspectral.desenlace(mundo) != null, dio = false;
        for (var id : List.copyOf(memoria.premios.keySet())) {
            var quien = servidor.getPlayerList().getPlayer(id);
            if (quien == null || !quien.isAlive() || quien.isSpectator() || mirando && quien.level() == mundo) continue;
            var suyo = memoria.premios.get(id);
            while (!suyo.isEmpty() && cabe(quien.getInventory(), suyo.getFirst())) {
                var cosa = suyo.removeFirst();
                quien.displayClientMessage(dice("premio", cosa.getCount() == 1 ? cosa.getHoverName() : Component.literal(cosa.getCount() + " × ").append(cosa.getHoverName())), false);
                quien.getInventory().add(cosa);
                dio = true;
            }
            if (suyo.isEmpty()) {
                memoria.premios.remove(id);
                llenos.remove(id);
            } else if (llenos.add(id)) quien.displayClientMessage(dice("premio_no_cabe"), false);
        }
        if (!dio) return;
        // Las dos cosas a la vez: si no, un corte de golpe lo entregaría dos veces o ninguna.
        memoria.asegurar(servidor);
        servidor.getPlayerList().saveAll();
    }

    // ------------------------------------------------------------- las cosas de la gente

    private static void barrer(ServerLevel mundo, MemoriaCelestial memoria) {
        if (memoria.altar == null) return;
        for (var objeto : mundo.getEntitiesOfClass(ItemEntity.class, Santuario.zona())) {
            memoria.pendientes.add(new Pendiente(memoria.altar, null, objeto.getItem().copy(), 0));
            objeto.discard();
        }
        // Un tridente clavado también es de alguien. Las flechas, no.
        for (var clavado : mundo.getEntitiesOfClass(AbstractArrow.class, Santuario.zona())) {
            var que = clavado.getPickupItemStackOrigin();
            if (clavado.pickup != AbstractArrow.Pickup.ALLOWED || que.isEmpty() || que.getItem() instanceof ArrowItem) continue;
            memoria.pendientes.add(new Pendiente(memoria.altar, clavado.getOwner() instanceof Player quien ? quien.getUUID() : null, que.copy(), 0));
            clavado.discard();
        }
    }

    /** Lo guardado aparece sobre su altar cuando esa zona está cargada y avanzando. Hasta entonces sigue en la memoria. */
    private static void entregar(MinecraftServer servidor, MemoriaCelestial memoria) {
        var primero = memoria.pendientes.getFirst().altar();
        var mundo = servidor.getLevel(primero.dimension());
        var donde = mundo == null ? servidor.overworld().getSharedSpawnPos() : primero.pos();
        if (mundo == null) mundo = servidor.overworld();
        var trozo = new ChunkPos(donde);
        mundo.getChunkSource().addRegionTicket(ENTREGA, trozo, 2, trozo);
        if (!mundo.isPositionEntityTicking(donde) || !mundo.areEntitiesLoaded(trozo.toLong())) return;
        var van = memoria.pendientes.stream().filter(p -> p.altar().equals(primero)).toList();
        memoria.pendientes.removeAll(van);
        // Hasta que ese mundo se guarde, si el servidor se corta de golpe se vuelven a entregar.
        memoria.entregados.addAll(van);
        for (var p : van) {
            if (p.experiencia() > 0) ExperienceOrb.award(mundo, Vec3.atCenterOf(donde).add(0, 1, 0), p.experiencia());
            if (p.que().isEmpty()) continue;
            var objeto = new ItemEntity(mundo, donde.getX() + 0.5, donde.getY() + 1.15, donde.getZ() + 0.5, p.que(), 0, 0, 0);
            // Flota sobre el altar y no desaparece: esperará lo que haga falta.
            objeto.setNoGravity(true);
            objeto.setUnlimitedLifetime();
            objeto.setGlowingTag(true);
            if (p.de() != null) objeto.setTarget(p.de());
            mundo.addFreshEntity(objeto);
        }
        Escena.devuelve(mundo, donde);
        memoria.asegurar(servidor);
    }

    @SubscribeEvent
    static void guardo(LevelEvent.Save evento) {
        if (!(evento.getLevel() instanceof ServerLevel mundo)) return;
        var memoria = MemoriaCelestial.de(mundo.getServer());
        if (memoria.entregados.removeIf(p -> p.altar().dimension() == mundo.dimension())) memoria.asegurar(mundo.getServer());
    }

    /** En un cierre normal se guarda todo junto. */
    @SubscribeEvent
    static void cierra(ServerStoppingEvent evento) {
        var memoria = MemoriaCelestial.de(evento.getServer());
        memoria.entregados.clear();
        memoria.setDirty();
        Recoleccion.alCerrar(evento.getServer(), memoria);
        dejarCargar(evento.getServer());
    }

    /**
     * Minecraft 1.21.1 puede quedarse para siempre cerrando, sin guardar, si en ese momento había terreno a medio cargar: por
     * ejemplo la zona del altar, cuando alguien acaba de morir. Aquí se le da tiempo a terminar: medio segundo sin novedades,
     * y nunca más de diez.
     */
    private static void dejarCargar(MinecraftServer servidor) {
        long empezo = System.nanoTime(), novedad = empezo;
        while (System.nanoTime() - novedad < 500_000_000L && System.nanoTime() - empezo < 10_000_000_000L) {
            boolean hizo = false;
            for (var mundo : servidor.getAllLevels()) hizo |= mundo.getChunkSource().pollTask();
            if (hizo) novedad = System.nanoTime();
            else java.util.concurrent.locks.LockSupport.parkNanos(1_000_000);
        }
    }

    /** Al final, por si otro mod evita la muerte. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void murio(LivingDeathEvent evento) {
        if (!(evento.getEntity() instanceof ServerPlayer quien) || quien.level().dimension() != Santuario.LLAVE) return;
        var memoria = MemoriaCelestial.de(quien.getServer());
        Escena.cae(quien);
        if (memoria.estado == Estado.VICTORIA) Recoleccion.sale(quien.getServer(), quien.getUUID());
        if (memoria.estado != Estado.PELEA || !memoria.participantes.contains(quien.getUUID())) return;
        memoria.caidos.add(quien.getUUID());
        memoria.setDirty();
        for (var otro : quien.serverLevel().players()) if (otro != quien) otro.displayClientMessage(dice("santuario_cayo", quien.getDisplayName()), true);
    }

    /** Antes que nadie: una tumba de otro mod quedaría adentro, y se borra al rearmar el santuario. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void solto(LivingDropsEvent evento) {
        if (!(evento.getEntity() instanceof ServerPlayer quien) || quien.level().dimension() != Santuario.LLAVE) return;
        var memoria = MemoriaCelestial.de(quien.getServer());
        if (memoria.altar == null) return;
        for (var objeto : evento.getDrops()) memoria.pendientes.add(new Pendiente(memoria.altar, quien.getUUID(), objeto.getItem().copy(), 0));
        evento.getDrops().clear();
        memoria.asegurar(quien.getServer());
        // Y a la persona, ya sin sus cosas: si no, un corte de golpe se las dejaría dos veces.
        quien.getServer().getPlayerList().saveAll();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void soltoExperiencia(LivingExperienceDropEvent evento) {
        if (!(evento.getEntity() instanceof ServerPlayer quien) || quien.level().dimension() != Santuario.LLAVE || evento.getDroppedExperience() <= 0) return;
        var memoria = MemoriaCelestial.de(quien.getServer());
        if (memoria.altar == null) return;
        memoria.pendientes.add(new Pendiente(memoria.altar, quien.getUUID(), ItemStack.EMPTY, evento.getDroppedExperience()));
        evento.setDroppedExperience(0);
        memoria.asegurar(quien.getServer());
    }

    // ------------------------------------------------------------- el tiempo

    @SubscribeEvent
    static void tick(ServerTickEvent.Post evento) {
        var servidor = evento.getServer();
        var mundo = Santuario.mundo(servidor);
        if (mundo == null) return;
        var memoria = MemoriaCelestial.de(servidor);
        if (recuperando) recuperar(mundo, memoria);
        else avanzar(servidor, mundo, memoria);
        trono(mundo, memoria);
        if (!memoria.porVolver.isEmpty()) esperar(servidor, memoria);
        if (!mundo.players().isEmpty()) vigilar(servidor, mundo, memoria);
        if (!memoria.premios.isEmpty() && servidor.getTickCount() % 20 == 0) premiar(servidor, mundo, memoria);
        if (!memoria.pendientes.isEmpty() && servidor.getTickCount() % 10 == 0) entregar(servidor, memoria);
    }

    /** Fuera del despertar: ocupado mientras pelea, y con la llama cuando alguien ya la venció de verdad y no queda nadie en él. */
    private static void trono(ServerLevel mundo, MemoriaCelestial memoria) {
        if (Tronos.despierta(mundo, Santuario.TRONO)) return;
        boolean pelea = Encuentro.actual() != null && Encuentro.actual().en(mundo);
        boolean llama = !memoria.victorias.isEmpty() && (memoria.estado != Estado.VICTORIA || ReyEspectral.desenlace(mundo) == null);
        Tronos.poner(mundo, Santuario.TRONO, pelea ? Tronos.Estado.OCUPADO : llama ? Tronos.Estado.LLAMA : Tronos.Estado.CALMA);
    }

    private static void avanzar(MinecraftServer servidor, ServerLevel mundo, MemoriaCelestial memoria) {
        if (memoria.estado == Estado.DORMIDO) return;
        tiempo++;
        if (memoria.estado == Estado.ABRIENDO || memoria.estado == Estado.ABIERTO) {
            var afuera = servidor.getLevel(memoria.altar.dimension());
            if (afuera != null && afuera.isLoaded(memoria.altar.pos())) Escena.altarAbierto(afuera, memoria.altar.pos(), memoria.estado == Estado.ABIERTO, tiempo);
        }
        switch (memoria.estado) {
            case ABRIENDO -> {
                if (obra == null) obra = new Santuario.Obra(mundo);
                // Lo que haya quedado de antes se saca cuando ya se leyó del disco.
                if (!obra.avanzar() || !Santuario.leido(mundo) || adentro(mundo).stream().anyMatch(ServerPlayer::isAlive)) return;
                // Otra pasada, y otra, hasta que no haya nada que arreglar: así se sabe que volvió todo lo que se llevaron.
                boolean igual = obra.puestos() == 0;
                obra = null;
                if (!igual && ++repasos < 5) return;
                barrer(mundo, memoria);
                mundo.getEntitiesOfClass(Entity.class, Santuario.zona(), algo -> !(algo instanceof Player)).forEach(Entity::discard);
                tiempo = 0;
                memoria.estado = Estado.ABIERTO;
                memoria.setDirty();
                marcarAltar(servidor, memoria, true);
                var afuera = servidor.getLevel(memoria.altar.dimension());
                if (afuera == null) return;
                Escena.seAbre(afuera, memoria.altar.pos());
                for (var quien : afuera.players()) {
                    if (quien.position().closerThan(Vec3.atCenterOf(memoria.altar.pos()), 24)) quien.displayClientMessage(dice("santuario_abierto"), true);
                }
            }
            case ABIERTO -> {
                if (Tronos.despierta(mundo, Santuario.TRONO)) {
                    if (!Tronos.listo(mundo, Santuario.TRONO)) return;
                    var falla = aparece(mundo, memoria);
                    Tronos.poner(mundo, Santuario.TRONO, falla == null ? Tronos.Estado.OCUPADO : Tronos.Estado.CALMA);
                    if (falla != null) for (var quien : adentro(mundo)) quien.displayClientMessage(dice(falla), true);
                    return;
                }
                vacio = adentro(mundo).isEmpty() ? vacio + 1 : 0;
                if (vacio > SIN_NADIE || tiempo > MAXIMO_ABIERTO) cerrar(servidor);
            }
            case VICTORIA -> {
                boolean solo = adentro(mundo).isEmpty();
                if (memoria.cosecha == null ? tiempo > CELEBRAN || solo : Recoleccion.avanzar(servidor, mundo, memoria, solo)) cerrar(servidor);
            }
            // La pelea lleva su propia cuenta. Si ya no existe sin haber avisado, no se queda esperando.
            case PELEA -> {
                if (Encuentro.actual() == null || !Encuentro.actual().en(mundo)) termino(mundo, false);
                else contarAusentes(servidor, mundo, memoria);
            }
            default -> {}
        }
    }

    private static void contarAusentes(MinecraftServer servidor, ServerLevel mundo, MemoriaCelestial memoria) {
        for (var id : List.copyOf(memoria.participantes)) {
            var quien = servidor.getPlayerList().getPlayer(id);
            if (memoria.caidos.contains(id) || quien != null && quien.level() == mundo) {
                boolean volvio = ausentes.remove(id) && !memoria.caidos.contains(id);
                if (volvio) quien.displayClientMessage(dice("santuario_margen", (margen(id) + 19) / 20), false);
                continue;
            }
            ausentes.add(id);
            if (gastado.merge(id, 1, Integer::sum) <= MARGEN) continue;
            ausentes.remove(id);
            memoria.participantes.remove(id);
            abandonaron.add(id);
            memoria.setDirty();
            if (quien != null) quien.displayClientMessage(dice("santuario_abandono"), false);
        }
    }

    /** A quien vuelve a tiempo se le cuenta la victoria, aunque el santuario ya se haya cerrado. */
    private static void esperar(MinecraftServer servidor, MemoriaCelestial memoria) {
        for (var id : List.copyOf(memoria.porVolver.keySet())) {
            var quien = servidor.getPlayerList().getPlayer(id);
            if (quien != null) {
                memoria.porVolver.remove(id);
                acreditar(memoria, id);
                Recoleccion.llega(servidor, id);
                Logros.dar(quien, Logros.ULTIMA_ORDEN);
                quien.displayClientMessage(dice("santuario_a_tiempo"), false);
                memoria.asegurar(servidor);
            } else if (memoria.porVolver.merge(id, -1, Integer::sum) <= 0) {
                memoria.porVolver.remove(id);
                memoria.asegurar(servidor);
            }
        }
    }

    /** Nadie se cae, y nadie está adentro si no le corresponde. */
    private static void vigilar(MinecraftServer servidor, ServerLevel mundo, MemoriaCelestial memoria) {
        for (var quien : List.copyOf(mundo.players())) {
            if (!quien.isAlive() || quien.isSpectator()) continue;
            boolean entro = quien.hasData(Celestial.REGRESO);
            boolean puede = quien.isCreative() && !entro || entro && switch (memoria.estado) {
                case ABIERTO, VICTORIA -> true;
                case PELEA -> enPie(memoria, quien.getUUID());
                default -> false;
            };
            if (puede) Santuario.contener(quien);
            else {
                if (entro && memoria.estado == Estado.PELEA && !memoria.caidos.contains(quien.getUUID())) {
                    quien.displayClientMessage(dice(abandonaron.contains(quien.getUUID()) ? "santuario_abandono" : "santuario_empezaron"), false);
                }
                salir(quien);
            }
        }
    }

    // ------------------------------------------------------------- el servidor

    /** Una pelea no sobrevive a un cierre: se parte dormido, y lo que quedó en el piso se devuelve. */
    @SubscribeEvent
    static void partio(ServerStartedEvent evento) {
        // El plano se calcula una sola vez: que no sea cuando alguien abre el paso.
        net.minecraft.Util.backgroundExecutor().execute(moonlight.cielo.logica.celestial.PlanoSantuario::ruinas);
        var servidor = evento.getServer();
        var mundo = Santuario.mundo(servidor);
        var memoria = MemoriaCelestial.de(servidor);
        if (mundo == null || memoria.estado == Estado.DORMIDO) return;
        if (Recoleccion.reanudar(servidor, memoria)) {
            tiempo = 0;
            Santuario.cargar(mundo, true);
            return;
        }
        Recoleccion.gastar(servidor, memoria);
        memoria.estado = Estado.DORMIDO;
        memoria.participantes.clear();
        memoria.caidos.clear();
        marcarAltar(servidor, memoria, false);
        memoria.asegurar(servidor);
        Bitacora.borrar(servidor);
        recuperando = true;
        Santuario.cargar(mundo, true);
    }

    private static void recuperar(ServerLevel mundo, MemoriaCelestial memoria) {
        if (!Santuario.leido(mundo)) return;
        barrer(mundo, memoria);
        memoria.asegurar(mundo.getServer());
        Santuario.cargar(mundo, false);
        recuperando = false;
    }

    @SubscribeEvent
    static void cerro(ServerStoppedEvent evento) {
        obra = null;
        pelea = null;
        recuperando = false;
        tiempo = vacio = 0;
        gastado.clear();
        ausentes.clear();
        abandonaron.clear();
        llenos.clear();
    }
}
