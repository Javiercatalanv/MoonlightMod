package moonlight.prueba;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import moonlight.cielo.celestial.Acceso;
import moonlight.cielo.celestial.CerrojoLunar;
import moonlight.cielo.celestial.Encuentro;
import moonlight.cielo.celestial.MemoriaCelestial;
import moonlight.cielo.celestial.Santuario;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Atraso;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * La fase III con un servidor y un juego de verdad, separados por una conexión lenta. Aquí va el servidor: lanza los ataques y anota a quién
 * le pegó y cuándo. Lo que hace y ve la persona está en `RedCliente`. Lo corre herramientas/probar_red.sh.
 */
@EventBusSubscriber(modid = "moonlight_prueba")
public final class RedServidor {
    private static final boolean VA = "servidor".equals(System.getProperty("moonlight.red"));

    private record Paso(BooleanSupplier cuando, Runnable hacer) {}

    private static ArrayDeque<Paso> pasos;
    private static MinecraftServer servidor;
    private static float vida;
    private static int desde;
    private static final List<Integer> golpes = new ArrayList<>();
    private static boolean presa;

    @SubscribeEvent
    static void tick(ServerTickEvent.Post evento) {
        if (!VA) return;
        servidor = evento.getServer();
        if (pasos == null) {
            pasos = new ArrayDeque<>();
            armar();
        }
        mira();
        var paso = pasos.peek();
        if (paso != null && paso.cuando.getAsBoolean()) {
            pasos.poll();
            paso.hacer.run();
        }
    }

    private static ServerPlayer ella() {
        var todos = servidor.getPlayerList().getPlayers();
        return todos.isEmpty() ? null : todos.getFirst();
    }

    /** Anota cada golpe con el tick de aquí y el que la persona tenía que estar viendo. */
    private static void mira() {
        var quien = ella();
        var pelea = Encuentro.actual();
        if (quien == null || pelea == null) return;
        int t = (int) pelea.jefa().tiempo(0);
        if (quien.getHealth() < vida) {
            golpes.add(t - Atraso.ticks(quien.connection.latency()));
            System.out.printf("RED servidor: %s pegó %.1f en el tick %d; en su pantalla era el %d%n", pelea.jefa().accion(), vida - quien.getHealth(), t, golpes.getLast());
        }
        vida = quien.getHealth();
        presa |= quien.serverLevel().getEntitiesOfClass(CerrojoLunar.class, new AABB(Santuario.CENTRO).inflate(60)).stream().anyMatch(c -> c.jaula().presos().contains(quien.getId()));
    }

    private static void paso(BooleanSupplier cuando, Runnable hacer) {
        pasos.add(new Paso(cuando, hacer));
    }

    private static void espera(int ticks) {
        paso(() -> true, () -> desde = servidor.getTickCount());
        paso(() -> servidor.getTickCount() - desde >= ticks, () -> {});
    }

    private static void orden(String cual) {
        servidor.getCommands().performPrefixedCommand(servidor.createCommandSourceStack(), cual);
    }

    private static void como(String cual) {
        servidor.getCommands().performPrefixedCommand(ella().createCommandSourceStack().withPermission(4), cual);
    }

    private static void ataque(Accion cual, String nombre, double x, double z) {
        paso(() -> true, () -> {
            var quien = ella();
            var a = Santuario.centro().add(x, 0, z);
            quien.teleportTo(Santuario.mundo(servidor), a.x, a.y, a.z, 180, 0);
            quien.setHealth(quien.getMaxHealth());
            vida = quien.getHealth();
        });
        espera(20);
        paso(() -> true, () -> {
            golpes.clear();
            presa = false;
            System.out.println("RED empieza " + nombre + " con " + ella().connection.latency() + " ms");
            Encuentro.actual().atacar(cual);
        });
        paso(() -> Encuentro.actual().jefa().tiempo(0) >= cual.dura() - 2, () -> System.out.println("RED resultado " + nombre + "|" + golpes + "|" + presa));
    }

    private static void armar() {
        int pide = Integer.getInteger("moonlight.red.ms", 0);
        paso(() -> ella() != null && ella().tickCount > 40, () -> {
            orden("gamerule doMobSpawning false");
            orden("difficulty normal");
            orden("moonlight santuario construir");
            ella().setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            ella().getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
            como("moonlight santuario abrir");
        });
        paso(() -> Acceso.estado(servidor) == MemoriaCelestial.Estado.ABIERTO, () -> como("moonlight santuario entrar"));
        espera(200);
        // Minecraft mide la conexión cada quince segundos y la promedia: tarda un par de minutos en saberla.
        paso(() -> ella().connection.latency() >= pide * 0.85, () -> {
            System.out.println("RED conexión medida: " + ella().connection.latency() + " ms");
            como("moonlight santuario invocar");
        });
        paso(() -> Encuentro.actual() != null && Encuentro.actual().jefa().accion() != Accion.APARICION, () -> {});
        paso(() -> true, () -> orden("moonlight aelyra fase 3"));
        espera(50);
        ataque(Accion.JUICIO, "juicio_a_tiempo", 4, 16);
        ataque(Accion.JUICIO, "juicio_tarde", 4, 16);
        ataque(Accion.PRISION, "prision_sale_antes", 3, 14);
        ataque(Accion.PRISION, "prision_por_la_abertura", 3, 14);
        ataque(Accion.PRISION, "prision_se_queda", 3, 14);
        ataque(Accion.ORBITAS, "orbitas_quieta", 0, 17.5);
        ataque(Accion.ORBITAS, "orbitas_quieta_2", 9, 24);
        espera(20);
        paso(() -> true, () -> {
            System.out.println("RED completo");
            servidor.halt(false);
        });
    }
}
