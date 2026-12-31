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
    /** Con dos personas de verdad: Sol y Luna, cada una en su juego. */
    private static final boolean DOS = Boolean.getBoolean("moonlight.red.dos");
    private static final java.util.Map<String, List<Integer>> SUYOS = new java.util.HashMap<>();
    private static final java.util.Map<String, Float> VIDAS = new java.util.HashMap<>();

    @SubscribeEvent
    static void tick(ServerTickEvent.Post evento) {
        if (!VA) return;
        servidor = evento.getServer();
        if (pasos == null) {
            pasos = new ArrayDeque<>();
            armar();
        }
        if (DOS) miraDos();
        else mira();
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

    private static moonlight.cielo.celestial.ReyEspectral rey() {
        var hay = Santuario.mundo(servidor).getEntitiesOfClass(moonlight.cielo.celestial.ReyEspectral.class, new AABB(Santuario.CENTRO).inflate(60));
        return hay.isEmpty() ? null : hay.getFirst();
    }

    /** En el obelisco 1, el del sureste, frente a su cara oeste (0) o norte (1). */
    private static void frenteAlSello(ServerPlayer quien, int lado) {
        var a = Santuario.centro().add(lado == 0 ? 22.4 : 25, 0, lado == 0 ? 25 : 22.4);
        quien.teleportTo(Santuario.mundo(servidor), a.x, a.y, a.z, 180, 0);
    }

    private static ServerPlayer de(String nombre) {
        return servidor.getPlayerList().getPlayerByName(nombre);
    }

    private static CerrojoLunar jaula() {
        var hay = Santuario.mundo(servidor).getEntitiesOfClass(CerrojoLunar.class, new AABB(Santuario.CENTRO).inflate(60));
        return hay.isEmpty() ? null : hay.getFirst();
    }

    private static void lleva(String quien, double x, double z) {
        var a = Santuario.centro().add(x, 0, z);
        de(quien).teleportTo(Santuario.mundo(servidor), a.x, a.y, a.z, 180, 0);
        de(quien).setHealth(de(quien).getMaxHealth());
        VIDAS.put(quien, de(quien).getHealth());
    }

    /** Le dice a los dos juegos qué toca ahora, con el nivel de experiencia: es lo único que ven sin agregar nada a la red. */
    private static void toca(int que) {
        for (var quien : List.of("Sol", "Luna")) if (de(quien) != null) de(quien).setExperienceLevels(que);
    }

    /** La prisión, hasta que el círculo salga donde está esa persona. */
    private static void encierra(String quien) {
        for (int n = 0; n < 12; n++) {
            Encuentro.actual().atacar(Accion.PRISION);
            if (jaula() != null && jaula().jaula().centro().distanceTo(de(quien).position()) < 2) return;
        }
        System.out.println("RED: nunca le tocó a " + quien);
    }

    /** Cada golpe, a quién y en qué tick de su pantalla. */
    private static void miraDos() {
        if (Encuentro.actual() == null) return;
        int t = (int) Encuentro.actual().jefa().tiempo(0);
        for (var quien : List.of("Sol", "Luna")) {
            var persona = de(quien);
            if (persona == null) continue;
            if (persona.getHealth() < VIDAS.getOrDefault(quien, 0F)) {
                SUYOS.computeIfAbsent(quien, n -> new ArrayList<>()).add(t - Atraso.ticks(persona.connection.latency()));
                System.out.printf("RED servidor: %s pegó %.1f a %s en el tick %d%n", Encuentro.actual().jefa().accion(), VIDAS.get(quien) - persona.getHealth(), quien, t);
            }
            VIDAS.put(quien, persona.getHealth());
        }
    }

    private static void resultado(String nombre, Object que) {
        System.out.println("RED dos " + nombre + "|" + que + "|Sol " + SUYOS.getOrDefault("Sol", List.of()) + "|Luna " + SUYOS.getOrDefault("Luna", List.of()));
    }

    /** Luna acaba de levantar una defensa y todavía dura. */
    private static boolean levantada() {
        long hasta;
        try {
            var plazos = MemoriaCelestial.class.getDeclaredField("defensaHasta");
            plazos.setAccessible(true);
            hasta = (Long) ((java.util.Map<?, ?>) plazos.get(MemoriaCelestial.de(servidor))).entrySet().stream().filter(uno -> uno.getKey().equals(de("Luna").getUUID())).map(java.util.Map.Entry::getValue).findFirst().orElse(0L);
        } catch (ReflectiveOperationException problema) {
            throw new AssertionError(problema);
        }
        return hasta - servidor.overworld().getGameTime() > moonlight.cielo.logica.eclipse.CoronaEquilibrio.RECARGA - 18;
    }

    private static void armarDos() {
        paso(() -> de("Sol") != null && de("Luna") != null && de("Sol").tickCount > 40 && de("Luna").tickCount > 40, () -> {
            orden("gamerule doMobSpawning false");
            orden("difficulty normal");
            orden("moonlight santuario construir");
            for (var quien : List.of("Sol", "Luna")) {
                de(quien).setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                de(quien).getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
            }
            como("moonlight santuario abrir");
        });
        paso(() -> Acceso.estado(servidor) == MemoriaCelestial.Estado.ABIERTO, () -> {
            for (var quien : List.of("Sol", "Luna")) servidor.getCommands().performPrefixedCommand(de(quien).createCommandSourceStack().withPermission(4), "moonlight santuario entrar");
        });
        espera(260);
        paso(() -> List.of("Sol", "Luna").stream().allMatch(n -> de(n).connection.latency() >= Integer.getInteger("moonlight.red.ms", 0) * 0.7), () -> {
            // En cámara lenta, para que Sol alcance a irse y volver mientras el trono se enciende.
            orden("tick rate 2");
            como("moonlight santuario invocar");
            toca(6);
        });
        paso(() -> de("Sol") == null, () -> {});
        paso(() -> de("Sol") != null && de("Sol").tickCount > 4, () -> {
            toca(0);
            System.out.println("RED trono|" + moonlight.cielo.Tronos.despierta(de("Sol").serverLevel(), moonlight.cielo.celestial.Santuario.TRONO) + "|" + (Encuentro.actual() == null));
        });
        espera(3);
        paso(() -> true, () -> orden("tick rate 20"));
        paso(() -> Encuentro.actual() != null && Encuentro.actual().jefa().accion() != Accion.APARICION, () -> {});
        paso(() -> true, () -> orden("moonlight aelyra fase 3"));
        espera(50);
        // Dos rescates: una queda encerrada y la otra la abre con la mano. Después les toca al revés.
        for (int vez = 1; vez <= 2; vez++) {
            int van = vez;
            var presa = new String[1];
            paso(() -> true, () -> {
                lleva("Sol", -6, 15);
                lleva("Luna", 6, 15);
            });
            espera(30);
            paso(() -> true, () -> {
                SUYOS.clear();
                toca(1);
                encierra(van == 1 ? "Sol" : "Luna");
            });
            paso(() -> jaula() != null && !jaula().jaula().presos().isEmpty(), () -> {
                presa[0] = jaula().jaula().presos().contains(de("Sol").getId()) ? "Sol" : "Luna";
                System.out.println("RED encerrada: " + presa[0]);
            });
            var abrio = new int[1];
            paso(() -> jaula() == null || jaula().jaula().abierta() != 0, () -> abrio[0] = jaula() == null ? -1 : (int) (jaula().jaula().abierta() - jaula().jaula().inicio()));
            paso(() -> Encuentro.actual().jefa().tiempo(0) >= 158, () -> resultado("rescate_" + van, presa[0] + " " + abrio[0]));
        }
        // Las dos en la misma jaula: Sol sale por la abertura y Luna se queda.
        paso(() -> true, () -> {
            lleva("Sol", 0, 15);
            lleva("Luna", 0.8, 15.4);
        });
        espera(30);
        paso(() -> true, () -> {
            SUYOS.clear();
            System.out.println("RED juntas");
            toca(2);
            Encuentro.actual().atacar(Accion.PRISION);
        });
        var juntas = new int[1];
        paso(() -> jaula() != null && Encuentro.actual().jefa().tiempo(0) >= 48, () -> juntas[0] = jaula().jaula().presos().size());
        paso(() -> Encuentro.actual().jefa().tiempo(0) >= 158, () -> resultado("juntas", juntas[0]));
        // Sol se desconecta encerrada y vuelve.
        paso(() -> true, () -> {
            lleva("Sol", -6, 15);
            lleva("Luna", 14, 24);
        });
        espera(30);
        paso(() -> true, () -> {
            toca(3);
            encierra("Sol");
            SUYOS.clear();
            System.out.println("RED se va en la prisión");
        });
        paso(() -> de("Sol") == null, () -> System.out.println("RED servidor: Sol se fue en el tick " + (int) Encuentro.actual().jefa().tiempo(0)));
        espera(6);
        paso(() -> true, () -> System.out.println("RED servidor: sin ella la jaula " + (jaula() == null || jaula().jaula().abierta() != 0 ? "se abrió" : "sigue cerrada")));
        paso(() -> de("Sol") != null, () -> {
            VIDAS.put("Sol", de("Sol").getHealth());
            toca(0);
        });
        espera(100);
        paso(() -> true, () -> resultado("vuelve_prision", Encuentro.actual() != null && Encuentro.actual().presentes().contains(de("Sol"))));
        // Y a mitad de las órbitas.
        paso(() -> true, () -> {
            lleva("Sol", 0, 17.5);
            lleva("Luna", -8, 28);
        });
        espera(60);
        paso(() -> true, () -> {
            SUYOS.clear();
            System.out.println("RED se va en las órbitas");
            toca(4);
            Encuentro.actual().atacar(Accion.ORBITAS);
        });
        paso(() -> de("Sol") == null, () -> System.out.println("RED servidor: Sol se fue en el tick " + (int) Encuentro.actual().jefa().tiempo(0)));
        paso(() -> de("Sol") != null, () -> {
            VIDAS.put("Sol", de("Sol").getHealth());
            toca(0);
        });
        paso(() -> Encuentro.actual().jefa().tiempo(0) >= 262, () -> resultado("vuelve_orbitas", ""));
        espera(40);
        // La fase IV: Sol se va en pleno eclipse y vuelve; después las dos tocan el mismo sello, y Sol se va otra vez en el desenlace.
        paso(() -> true, () -> {
            for (var cual : List.of(moonlight.cielo.celestial.Reliquias.ALAS, moonlight.cielo.celestial.Reliquias.HALO)) moonlight.cielo.celestial.Cosmeticos.vestir(de("Sol"), new net.minecraft.world.item.ItemStack(cual.get()));
            orden("moonlight aelyra fase 4");
        });
        paso(() -> rey() != null && rey().eclipse(0) >= 100, () -> toca(5));
        paso(() -> de("Sol") == null, () -> {});
        paso(() -> de("Sol") != null, () -> toca(0));
        espera(80);
        paso(() -> true, () -> {
            frenteAlSello(de("Sol"), 0);
            frenteAlSello(de("Luna"), 1);
        });
        espera(40);
        paso(() -> true, () -> orden("moonlight aelyra ataque sellos"));
        espera(100);
        paso(() -> true, () -> {
            System.out.println("RED dos_sello|" + rey().escena().rotos());
            orden("moonlight aelyra ataque cierre");
        });
        // Sol se va en pleno segundo tajo y vuelve: tiene que ver el gesto en que va, no otro.
        paso(() -> "RESISTENCIA_II".equals(Encuentro.actual().jefa().estado().clipCierre()), () -> toca(5));
        paso(() -> de("Sol") == null, () -> {});
        paso(() -> de("Sol") != null, () -> toca(0));
        espera(60);
        paso(() -> true, () -> System.out.println("RED servidor: gesto " + Encuentro.actual().jefa().estado().clipCierre()));
        paso(() -> true, () -> Encuentro.actual().jefa().hurt(Santuario.mundo(servidor).damageSources().genericKill(), Float.MAX_VALUE));
        paso(() -> rey() != null && rey().escena().acto() == moonlight.cielo.celestial.UltimaEscena.Acto.PROMESA && rey().tiempo(0) > 20, () -> toca(5));
        paso(() -> de("Sol") == null, () -> {});
        paso(() -> de("Sol") != null, () -> toca(0));
        paso(() -> rey() == null, () -> {});
        espera(60);
        paso(() -> true, () -> {
            for (var quien : List.of("Sol", "Luna")) System.out.println("RED premio " + quien + "|" + de(quien).getInventory().countItem(moonlight.cielo.celestial.Reliquias.ALMA.get())
                + "|" + de(quien).getInventory().countItem(moonlight.cielo.celestial.Reliquias.CORONA.get()) + "|" + de(quien).getInventory().countItem(moonlight.cielo.celestial.Reliquias.ORO.get()) + "|" + Acceso.victorias(servidor, de(quien).getUUID()));
        });
        // Las seis alas de Luna, apretando sus teclas de verdad. Sol las ve, se va a la mitad y vuelve; después Luna cobra.
        var saco = new net.minecraft.world.entity.monster.Zombie[1];
        paso(() -> true, () -> {
            var luna = de("Luna");
            lleva("Luna", 0, 10);
            lleva("Sol", 4, 15);
            luna.getInventory().selected = 0;
            luna.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(moonlight.cielo.celestial.Reliquias.LUNARIS.get()));
            moonlight.cielo.celestial.Cosmeticos.vestir(luna, new net.minecraft.world.item.ItemStack(moonlight.cielo.celestial.Reliquias.CORONA.get()));
            servidor.getCommands().performPrefixedCommand(luna.createCommandSourceStack().withPermission(2).withSuppressedOutput(), "moonlight santuario juramento");
            saco[0] = net.minecraft.world.entity.EntityType.ZOMBIE.create(luna.serverLevel());
            saco[0].setNoAi(true);
            saco[0].getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);
            saco[0].setHealth(500);
            saco[0].moveTo(luna.getX(), luna.getY(), luna.getZ() + 2);
            luna.serverLevel().addFreshEntity(saco[0]);
        });
        for (int n = 0; n < 4; n++) {
            int va = n;
            espera(72);
            paso(() -> true, () -> toca(va == 3 ? 13 : va % 2 == 0 ? 11 : 12));
            // La tecla llega cuando llega: en un computador lento puede tardar más. El golpe va con la defensa recién levantada, como lo haría una persona.
            espera(10);
            paso(() -> levantada() || servidor.getTickCount() - desde > 90, () -> {
                System.out.println("RED defensa " + va + " levantada: " + levantada() + ", a los " + (servidor.getTickCount() - desde) + " ticks");
                toca(0);
                var luna = de("Luna");
                luna.invulnerableTime = 0;
                float antes = luna.getHealth();
                var nivel = luna.serverLevel();
                boolean vuela = va == 0 || va == 2;
                luna.hurt(vuela ? nivel.damageSources().arrow(new net.minecraft.world.entity.projectile.Arrow(nivel, saco[0], new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null), saco[0])
                    : nivel.damageSources().mobAttack(saco[0]), 10);
                System.out.println("RED defensa " + va + "|" + (antes - luna.getHealth()));
            });
        }
        espera(30);
        paso(() -> true, () -> toca(6));
        paso(() -> de("Sol") == null, () -> {});
        paso(() -> de("Sol") != null, () -> toca(0));
        espera(30);
        paso(() -> true, () -> {
            float antes = saco[0].getHealth();
            de("Luna").attack(saco[0]);
            System.out.println("RED deuda|" + (antes - saco[0].getHealth()));
        });
        espera(40);
        // Las dos abren el libro, con el libro de verdad: a Luna se le abrió el último pliego y a Sol no.
        paso(() -> true, () -> {
            for (var quien : List.of("Sol", "Luna")) {
                System.out.println("RED pliego " + quien + "|" + moonlight.cielo.celestial.Juramento.ultimoPliego(de(quien)));
                moonlight.cielo.libro.Libro.LIBRO.get().use(de(quien).serverLevel(), de(quien), net.minecraft.world.InteractionHand.MAIN_HAND);
            }
        });
        espera(60);
        // Las dos van a una catedral; Sol se va y vuelve a entrar ahí mismo.
        paso(() -> true, () -> {
            var mar = servidor.getLevel(moonlight.cielo.mar.Mar.LLAVE);
            var castillo = moonlight.cielo.castillo.Castillos.cercano(mar, net.minecraft.core.BlockPos.ZERO);
            var aqui = net.minecraft.world.phys.Vec3.atBottomCenterOf(castillo.lugar(0, 0, 24));
            System.out.println("RED catedral " + castillo.lugar(0, 0, 0));
            for (var quien : List.of("Sol", "Luna")) {
                de(quien).setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                de(quien).teleportTo(mar, aqui.x, aqui.y, aqui.z, 0, 0);
            }
        });
        espera(400);
        paso(() -> true, () -> toca(6));
        paso(() -> de("Sol") == null, () -> {});
        paso(() -> de("Sol") != null, () -> toca(0));
        espera(300);
        // Afuera, Sol pone tres acabados con la mano, uno en cada lado de un borde de chunk; se va, vuelve, y Luna rompe uno.
        paso(() -> true, () -> {
            for (var quien : List.of("Sol", "Luna")) {
                de(quien).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                de(quien).getInventory().clearContent();
                de(quien).teleportTo(servidor.overworld(), 15.5, -60, quien.equals("Sol") ? 5.5 : 9.5, quien.equals("Sol") ? 0 : 180, 40);
            }
            var pila = new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(moonlight.cielo.logica.dominio.Acabado.NACAR.bloque)), 8);
            pila.set(moonlight.cielo.Marcas.LLEVA.get(), moonlight.cielo.logica.dominio.Acabado.NACAR);
            de("Sol").getInventory().selected = 0;
            de("Sol").getInventory().setItem(0, pila);
        });
        espera(200);
        paso(() -> true, () -> toca(15));
        espera(80);
        paso(() -> true, () -> toca(6));
        paso(() -> de("Sol") == null, () -> {});
        paso(() -> de("Sol") != null, () -> toca(0));
        espera(120);
        paso(() -> true, () -> toca(16));
        espera(60);
        paso(() -> true, () -> {
            System.out.println("RED completo");
            servidor.halt(false);
        });
    }

    private static void armar() {
        if (DOS) {
            armarDos();
            return;
        }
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
        // La fase IV: tocar un sello con la mano, y entrar a la barrera justo a tiempo, justo tarde y nunca.
        paso(() -> true, () -> orden("moonlight aelyra fase 4"));
        paso(() -> rey() != null, () -> {
            frenteAlSello(ella(), 0);
            orden("moonlight aelyra ataque sellos");
        });
        espera(80);
        paso(() -> true, () -> System.out.println("RED sello|" + rey().escena().rotos()));
        ataque(Accion.SUPERNOVA, "supernova_a_tiempo", 0, 8);
        ataque(Accion.SUPERNOVA, "supernova_tarde", 0, 8);
        ataque(Accion.SUPERNOVA, "supernova_adentro", 0, 3);
        ataque(Accion.SUPERNOVA, "supernova_lejos", 14, 26);
        espera(20);
        paso(() -> true, () -> {
            System.out.println("RED completo");
            servidor.halt(false);
        });
    }
}
