package moonlight.prueba;

import static moonlight.prueba.AelyraPrueba.cerca;
import static moonlight.prueba.AelyraPrueba.persona;
import static moonlight.prueba.AelyraPrueba.piso;
import static moonlight.prueba.AelyraPrueba.sacar;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Random;
import java.util.function.BiConsumer;
import moonlight.cielo.celestial.CerrojoLunar;
import moonlight.cielo.celestial.Encuentro;
import moonlight.cielo.celestial.JaulaCelestial;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Astros;
import moonlight.cielo.logica.celestial.Juicio;
import moonlight.cielo.logica.celestial.Prision;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Los tres ataques de la fase III. Como los demás de Aelyra, cada prueba va en su propia tanda. */
@GameTestHolder("moonlight_prueba")
@PrefixGameTestTemplate(false)
public final class FaseTresPrueba {
    /** Lo que llega sin armadura, según la dificultad del mundo de prueba. */
    private static float llega(ServerPlayer quien, float cuanto) {
        return switch (quien.level().getDifficulty()) {
            case EASY -> Math.min(cuanto / 2 + 1, cuanto);
            case HARD -> cuanto * 1.5F;
            default -> cuanto;
        };
    }

    /** Con mucha vida, para contar los golpes sin que nadie muera. */
    private static void entero(ServerPlayer quien) {
        quien.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        quien.setHealth(400);
        quien.invulnerableTime = 0;
    }

    private static float perdio(ServerPlayer quien) {
        return 400 - quien.getHealth();
    }

    /** Como si tuviera esa conexión, en milisegundos de ida y vuelta. */
    private static void conexion(ServerPlayer quien, int ms) {
        try {
            var campo = ServerCommonPacketListenerImpl.class.getDeclaredField("latency");
            campo.setAccessible(true);
            campo.setInt(quien.connection, ms);
        } catch (ReflectiveOperationException problema) {
            throw new AssertionError(problema);
        }
    }

    private static void a(ServerPlayer quien, Vec3 donde) {
        quien.teleportTo(quien.serverLevel(), donde.x, donde.y, donde.z, 0, 0);
    }

    /** En cada tick del ataque, desde el 0 hasta que termina. */
    private static GameTestSequence corre(GameTestSequence pasos, GameTestHelper ayuda, Encuentro[] pelea, Accion cual, Runnable antes, BiConsumer<Integer, Integer> cada) {
        int[] ultimo = {-1, 0};
        return pasos.thenExecute(() -> {
            antes.run();
            pelea[0].atacar(cual);
            ultimo[0] = -1;
        }).thenWaitUntil(() -> {
            var jefa = pelea[0].jefa();
            int t = (int) jefa.tiempo(0);
            if (jefa.estado().accion() == cual && t != ultimo[0]) cada.accept(ultimo[0] = t, ultimo[1]++);
            ayuda.assertTrue(jefa.estado().accion() != cual || t >= cual.dura(), cual + " va en " + t);
        });
    }

    private static GameTestSequence empieza(GameTestHelper ayuda, Vec3 centro, Encuentro[] pelea, List<ServerPlayer> todos) {
        return ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(todos.stream().allMatch(p -> p.tickCount > 70), "todavía no llegan: "
            + todos.stream().filter(p -> p.tickCount <= 70).map(p -> p.tickCount + " ticks en " + p.position().subtract(centro) + ", vida " + p.getHealth() + ", " + p.getRemovalReason()).toList())).thenExecute(() -> {
            pelea[0] = Encuentro.empezar(ayuda.getLevel(), centro);
            ayuda.assertTrue(pelea[0] != null, "no apareció");
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tickCount > 3, "no avanza"));
    }

    private static void termina(GameTestHelper ayuda, Encuentro[] pelea, List<ServerPlayer> todos) {
        pelea[0].terminar();
        ayuda.assertTrue(cerca(pelea[0], CerrojoLunar.class).isEmpty(), "quedaron jaulas");
        sacar(ayuda, todos.toArray(ServerPlayer[]::new));
        piso(ayuda, false);
    }

    /** Un lugar a esa distancia del borde de una sombra: hacia adentro si es positiva. */
    private static Vec3 borde(int cual, double adentro) {
        for (var s : Juicio.sombras(cual)) {
            double a = Math.toRadians(s.rumbo()), lado = s.ancho() - adentro;
            // El medio de la faja, y que no caiga en otra sombra.
            for (double va = 10; va < s.largo() - 2; va += 0.5) {
                double x = s.x() - Math.sin(a) * va + Math.cos(a) * lado, z = s.z() + Math.cos(a) * va + Math.sin(a) * lado;
                if (Math.hypot(x, z) < 34 && Juicio.protege(x, z, cual) == adentro > 0) return new Vec3(x, 0, z);
            }
        }
        throw new AssertionError("no hay un borde a " + adentro);
    }

    @GameTest(template = "vacio", batch = "aelyra_juicio", timeoutTicks = 30_000)
    public static void elJuicioPerdonaSoloALaSombra(GameTestHelper ayuda) {
        var centro = Vec3.atBottomCenterOf(piso(ayuda, true));
        var todos = new ArrayList<ServerPlayer>();
        for (int n = 0; n < 9; n++) todos.add(persona(ayuda, centro.add(n * 2 - 8, 0, 12)));
        ServerPlayer sombra = todos.get(0), afuera = todos.get(1), vuela = todos.get(2), escudo = todos.get(3), sale = todos.get(4), tarde = todos.get(5), lejos = todos.get(6), lenta = todos.get(7), alto = todos.get(8);
        var pelea = new Encuentro[1];
        var cuando = new HashMap<ServerPlayer, Integer>();
        var pasos = empieza(ayuda, centro, pelea, todos);
        for (int vuelta = 0; vuelta < 4; vuelta++) {
            corre(pasos, ayuda, pelea, Accion.JUICIO, () -> {
                todos.forEach(FaseTresPrueba::entero);
                cuando.clear();
                conexion(lejos, 500);
                conexion(lenta, 500);
                escudo.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            }, (t, n) -> {
                int cual = Juicio.cual(pelea[0].jefa().estado().semilla());
                Vec3 si = centro.add(borde(cual, 0.1)), no = centro.add(borde(cual, -0.1));
                if (t <= 1) {
                    ayuda.assertTrue(pelea[0].jefa().estado().origen().distanceTo(centro) < 0.01, "el juicio no parte del centro");
                    for (var quien : List.of(sombra, sale, alto)) a(quien, quien == alto ? si.add(0, 9, 0) : si);
                    for (var quien : List.of(afuera, escudo, tarde, lejos, lenta)) a(quien, no);
                    a(vuela, no.add(0, 14, 0));
                }
                if (t == 100) escudo.startUsingItem(InteractionHand.OFF_HAND);
                if (t > 100) escudo.setYRot((float) Math.toDegrees(Math.atan2(escudo.getX() - pelea[0].jefa().getX(), pelea[0].jefa().getZ() - escudo.getZ())));
                // Una sale de la sombra con la luz encima; otra entra cuando ya cayó.
                if (t == 125) a(sale, no);
                if (t == 112) a(tarde, si);
                // Con medio segundo de conexión, el tick 116 de aquí es el 106 de su pantalla: llegó a tiempo. El 121 ya no.
                if (t == 116) a(lejos, si);
                if (t == 123) a(lenta, si);
                for (var quien : todos) if (perdio(quien) > 0) cuando.putIfAbsent(quien, t);
            });
            pasos.thenExecute(() -> {
                for (var quien : List.of(sombra, lejos, alto)) ayuda.assertTrue(perdio(quien) == 0, "a la " + todos.indexOf(quien) + " la protegía la sombra y perdió " + perdio(quien) + " en el tick " + cuando.get(quien));
                for (var quien : List.of(afuera, vuela, escudo, sale, tarde, lenta))
                    ayuda.assertTrue(Math.abs(perdio(quien) - llega(quien, Juicio.DANO)) < 0.01, "la " + todos.indexOf(quien) + " perdió " + perdio(quien) + " y tenía que perder " + llega(quien, Juicio.DANO));
                for (var quien : List.of(afuera, vuela, escudo, tarde)) ayuda.assertTrue(cuando.get(quien) == 110, "la luz cayó en el tick " + cuando.get(quien));
                ayuda.assertTrue(cuando.get(sale) == 125 || cuando.get(sale) == 126, "a quien salió le pegó en el tick " + cuando.get(sale));
                ayuda.assertTrue(cuando.get(lenta) == 120, "a la de mala conexión le pegó en el tick " + cuando.get(lenta));
            });
        }
        // Si se interrumpe, no cae ninguna luz.
        pasos.thenExecute(() -> {
            todos.forEach(FaseTresPrueba::entero);
            pelea[0].atacar(Accion.JUICIO);
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tiempo(0) >= 105, "avisa")).thenExecute(() -> pelea[0].fase(3)).thenExecuteFor(35, () -> {
            for (var quien : todos) ayuda.assertTrue(perdio(quien) == 0, "pegó después de cambiar de fase");
        }).thenExecute(() -> termina(ayuda, pelea, todos)).thenSucceed();
    }

    @GameTest(template = "vacio", batch = "aelyra_orbitas", timeoutTicks = 30_000)
    public static void losAstrosPeganDondeEstan(GameTestHelper ayuda) {
        var centro = Vec3.atBottomCenterOf(piso(ayuda, true));
        var azar = new Random(5);
        var todos = new ArrayList<ServerPlayer>();
        for (int n = 0; n < 12; n++) {
            double r = 2 + 34 * Math.sqrt(azar.nextDouble()), g = azar.nextDouble() * 2 * Math.PI;
            todos.add(persona(ayuda, centro.add(Math.sin(g) * r, 0, Math.cos(g) * r)));
        }
        // Una arriba de los cuerpos, una en el borde tranquilo y una con mala conexión.
        var arriba = todos.get(0);
        var tranquila = todos.get(1);
        var lejos = todos.get(2);
        var pelea = new Encuentro[1];
        var toca = new HashMap<ServerPlayer, List<Integer>>();
        var pega = new HashMap<ServerPlayer, List<Integer>>();
        var antes = new HashMap<ServerPlayer, Float>();
        var pasos = empieza(ayuda, centro, pelea, todos);
        for (int vuelta = 0; vuelta < 4; vuelta++) {
            corre(pasos, ayuda, pelea, Accion.ORBITAS, () -> {
                a(arriba, centro.add(8, 3.2, 0));
                a(tranquila, centro.add(0, 0, 39.2));
                conexion(lejos, 300);
                pelea[0].jefa().setPos(centro.add(11, 0, -4));
                for (var quien : todos) {
                    entero(quien);
                    antes.put(quien, 400F);
                    toca.put(quien, new ArrayList<>());
                    pega.put(quien, new ArrayList<>());
                }
            }, (t, n) -> {
                double fase = Astros.fase(pelea[0].jefa().estado().semilla());
                for (var quien : todos) {
                    var d = quien.position().subtract(centro);
                    // Lo mismo que se dibuja en su pantalla, contado aparte.
                    int u = t - (quien == lejos ? 6 : 0);
                    var suyos = toca.get(quien);
                    if (Astros.golpea(u, d.x, d.y, d.z, fase) && (suyos.isEmpty() || t >= suyos.getLast() + Astros.RESPIRO)) suyos.add(t);
                    if (quien.getHealth() < antes.get(quien)) pega.get(quien).add(t);
                    antes.put(quien, quien.getHealth());
                }
                if (t == 60 || t == 200) ayuda.assertTrue(pelea[0].jefa().position().distanceTo(centro) < 0.1, "en el tick " + t + " está en " + pelea[0].jefa().position().subtract(centro));
            });
            pasos.thenExecute(() -> {
                int golpes = 0;
                for (var quien : todos) {
                    ayuda.assertTrue(toca.get(quien).equals(pega.get(quien)), "a la " + todos.indexOf(quien) + " la tocaban en " + toca.get(quien) + " y le pegaron en " + pega.get(quien));
                    ayuda.assertTrue(Math.abs(perdio(quien) - pega.get(quien).size() * llega(quien, Astros.DANO)) < 0.01, "perdió " + perdio(quien) + " en " + pega.get(quien).size() + " golpes");
                    golpes += pega.get(quien).size();
                }
                ayuda.assertTrue(golpes > 3, "solo pegaron " + golpes);
                ayuda.assertTrue(pega.get(arriba).isEmpty() && pega.get(tranquila).isEmpty(), "pegaron por encima o en el borde tranquilo");
            });
        }
        // A mitad de las órbitas cambia de fase: ya no hay cuerpos.
        pasos.thenExecute(() -> pelea[0].atacar(Accion.ORBITAS)).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tiempo(0) >= 90, "giran")).thenExecute(() -> {
            pelea[0].fase(3);
            todos.forEach(FaseTresPrueba::entero);
        }).thenExecuteFor(35, () -> {
            for (var quien : todos) ayuda.assertTrue(perdio(quien) == 0, "pegaron después de cambiar de fase");
        }).thenExecute(() -> termina(ayuda, pelea, todos)).thenSucceed();
    }

    private static CerrojoLunar jaula(Encuentro pelea, ServerPlayer de) {
        return cerca(pelea, CerrojoLunar.class).stream().filter(c -> c.jaula().centro().distanceTo(de.position()) < Prision.RADIO).findFirst().orElse(null);
    }

    private static boolean presa(Encuentro pelea, ServerPlayer quien) {
        return cerca(pelea, CerrojoLunar.class).stream().anyMatch(c -> c.jaula().presos().contains(quien.getId()));
    }

    @GameTest(template = "vacio", batch = "aelyra_prision", timeoutTicks = 30_000)
    public static void laPrisionTieneSalida(GameTestHelper ayuda) {
        var centro = Vec3.atBottomCenterOf(piso(ayuda, true));
        ServerPlayer una = persona(ayuda, centro.add(12, 0, 0)), dos = persona(ayuda, centro.add(-12, 0, 0));
        var todos = List.of(una, dos);
        var pelea = new Encuentro[1];
        var de = new CerrojoLunar[1];
        var tocaron = new ArrayList<ServerPlayer>();
        ServerPlayer[] quien = new ServerPlayer[2];
        int[] pega = {0};
        Runnable listos = () -> {
            a(una, centro.add(12, 0, 0));
            a(dos, centro.add(-12, 0, 0));
            todos.forEach(FaseTresPrueba::entero);
            todos.forEach(p -> conexion(p, 0));
            todos.forEach(p -> p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
            pega[0] = 0;
        };
        // A quién le tocó, y quién queda libre.
        BiConsumer<Integer, Integer> mira = (t, n) -> {
            if (n != 0 && t > 1) return;
            var hay = cerca(pelea[0], CerrojoLunar.class);
            ayuda.assertTrue(hay.size() == 1, "con dos personas hay " + hay.size() + " jaulas");
            de[0] = hay.getFirst();
            quien[0] = jaula(pelea[0], una) != null ? una : dos;
            quien[1] = quien[0] == una ? dos : una;
            if (n == 0) {
                // Por turno: nunca dos veces seguidas a la misma.
                ayuda.assertTrue(tocaron.isEmpty() || tocaron.getLast() != quien[0], "encerró dos veces seguidas a la misma persona");
                tocaron.add(quien[0]);
            }
        };
        var pasos = empieza(ayuda, centro, pelea, todos);
        // Se queda adentro: un golpe, en el tick 136, y con el escudo arriba.
        int[] v = {0};
        corre(pasos, ayuda, pelea, Accion.PRISION, () -> {listos.run(); v[0] = 0;}, (t, n) -> {
            mira.accept(t, v[0]++);
            if (t == 29) ayuda.assertTrue(!presa(pelea[0], quien[0]) && !de[0].isPickable(), "se cerró antes");
            if (t >= 32 && t < 136) ayuda.assertTrue(presa(pelea[0], quien[0]) && !presa(pelea[0], quien[1]), "en el tick " + t + " no está presa");
            if (perdio(quien[0]) > 0 && pega[0] == 0) pega[0] = t;
        });
        pasos.thenExecute(() -> {
            ayuda.assertTrue(pega[0] >= 136 && pega[0] <= 137 && Math.abs(perdio(quien[0]) - llega(quien[0], Prision.DANO)) < 0.01, "en el tick " + pega[0] + " perdió " + perdio(quien[0]));
            ayuda.assertTrue(perdio(quien[1]) == 0, "le pegó a quien estaba libre");
            ayuda.assertTrue(cerca(pelea[0], CerrojoLunar.class).isEmpty(), "la jaula sigue ahí al terminar");
        });
        // Tres golpes con la mano la abren. Los de adentro no cuentan, ni dos muy seguidos.
        corre(pasos, ayuda, pelea, Accion.PRISION, () -> {listos.run(); v[0] = 0;}, (t, n) -> {
            mira.accept(t, v[0]++);
            if (t == 20) quien[1].attack(de[0]);
            if (t == 25) ayuda.assertTrue(de[0].jaula().golpes() == 0, "contó un golpe antes de cerrarse");
            if (t == 40) for (int k = 0; k < 6; k++) quien[0].attack(de[0]);
            if (t == 44) ayuda.assertTrue(de[0].jaula().golpes() == 0, "contó los golpes de adentro");
            if (t == 50) {
                a(quien[1], de[0].position().add(de[0].position().subtract(de[0].jaula().centro()).normalize().scale(1.5)));
                for (int k = 0; k < 4; k++) quien[1].attack(de[0]);
            }
            if (t == 53) quien[1].attack(de[0]);
            if (t == 55) ayuda.assertTrue(de[0].jaula().golpes() == 1, "van " + de[0].jaula().golpes() + " golpes y es uno");
            if (t == 60) quien[1].attack(de[0]);
            if (t == 65) ayuda.assertTrue(de[0].jaula().golpes() == 2 && presa(pelea[0], quien[0]), "van " + de[0].jaula().golpes() + " golpes y son dos");
            if (t == 70) quien[1].attack(de[0]);
            if (t == 72) ayuda.assertTrue(de[0].jaula().golpes() == 3 && !presa(pelea[0], quien[0]) && !de[0].cerrada(), "con tres golpes no se abrió");
            if (t == 100) ayuda.assertTrue(cerca(pelea[0], CerrojoLunar.class).isEmpty() && pelea[0].jefa().accion() == Accion.PRISION, "abierta, la jaula sigue ahí, o ella ya se recuperó");
        });
        pasos.thenExecute(() -> ayuda.assertTrue(perdio(quien[0]) == 0 && perdio(quien[1]) == 0, "abierta también pegó"));
        // Sale sola.
        corre(pasos, ayuda, pelea, Accion.PRISION, () -> {listos.run(); v[0] = 0;}, (t, n) -> {
            mira.accept(t, v[0]++);
            if (t == 60) a(quien[0], de[0].jaula().centro().add(0, 0, 4));
            if (t == 64) ayuda.assertTrue(!presa(pelea[0], quien[0]) && de[0].jaula().abierta() != 0, "salió y sigue presa");
        });
        pasos.thenExecute(() -> ayuda.assertTrue(perdio(quien[0]) == 0, "le pegó después de salir"));
        // Con mala conexión: cuando el círculo se cierra en su pantalla ella ya salió, aunque aquí todavía se la vea adentro.
        corre(pasos, ayuda, pelea, Accion.PRISION, () -> {listos.run(); v[0] = 0;}, (t, n) -> {
            mira.accept(t, v[0]++);
            if (t == 5) conexion(quien[0], 400);
            if (t == 35) a(quien[0], de[0].jaula().centro().add(4, 0, 0));
            ayuda.assertTrue(!presa(pelea[0], quien[0]), "la encerró cuando en su pantalla ya había salido");
        });
        // Y si se quedó, el estallido le llega cuando lo ve.
        corre(pasos, ayuda, pelea, Accion.PRISION, () -> {listos.run(); v[0] = 0;}, (t, n) -> {
            mira.accept(t, v[0]++);
            if (t == 5) conexion(quien[0], 400);
            if (t == 41) ayuda.assertTrue(presa(pelea[0], quien[0]), "no quedó presa");
            if (t == 140) {
                ayuda.assertTrue(perdio(quien[0]) == 0, "le pegó antes de que lo viera");
                a(quien[0], de[0].jaula().centro().add(4, 0, 0));
            }
        });
        pasos.thenExecute(() -> ayuda.assertTrue(perdio(quien[0]) == 0, "en su pantalla había salido antes del estallido"));
        // Se interrumpe a la mitad.
        pasos.thenExecute(() -> {
            listos.run();
            pelea[0].atacar(Accion.PRISION);
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tiempo(0) >= 60, "encierra")).thenExecute(() -> {
            ayuda.assertTrue(cerca(pelea[0], CerrojoLunar.class).size() == 1, "no hay jaula");
            pelea[0].fase(2);
            ayuda.assertTrue(cerca(pelea[0], CerrojoLunar.class).isEmpty(), "cambió de fase y la jaula sigue");
        }).thenExecuteFor(30, () -> todos.forEach(p -> ayuda.assertTrue(perdio(p) == 0, "pegó una jaula que ya no estaba")))
            .thenExecute(() -> termina(ayuda, pelea, todos)).thenSucceed();
    }

    @GameTest(template = "vacio", batch = "aelyra_prision_grupo", timeoutTicks = 30_000)
    public static void variasPersonasEnLaPrision(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var casa = piso(ayuda, true);
        var centro = Vec3.atBottomCenterOf(casa);
        var todos = new ArrayList<ServerPlayer>();
        for (int n = 0; n < 5; n++) todos.add(persona(ayuda, centro.add(-12 + 6 * n, 0, 14)));
        var pelea = new Encuentro[1];
        var fuera = new ServerPlayer[1];
        var pasos = empieza(ayuda, centro, pelea, todos);
        // Cinco repartidas: cuatro jaulas y siempre alguien libre.
        Vec3[] lugares = {centro.add(-14, 0, -12), centro.add(14, 0, -12), centro.add(-14, 0, 12), centro.add(14, 0, 12), centro.add(0, 0, 10)};
        corre(pasos, ayuda, pelea, Accion.PRISION, () -> {
            for (int n = 0; n < 5; n++) {
                entero(todos.get(n));
                a(todos.get(n), lugares[n]);
            }
        }, (t, n) -> {
            var hay = cerca(pelea[0], CerrojoLunar.class);
            if (t == 20) ayuda.assertTrue(hay.size() == 4, "con cinco personas hay " + hay.size() + " jaulas");
            if (t == 40) ayuda.assertTrue(todos.stream().filter(p -> presa(pelea[0], p)).count() == 4, "no quedó nadie libre");
        });
        // Dos juntas comparten una: sale una y la otra sigue adentro.
        corre(pasos, ayuda, pelea, Accion.PRISION, () -> {
            todos.forEach(FaseTresPrueba::entero);
            a(todos.get(0), centro.add(10, 0, 0));
            a(todos.get(1), centro.add(11, 0, 0.5));
            for (int n = 2; n < 5; n++) a(todos.get(n), centro.add(-25 + 0.4 * n, 0, 25));
            // Las tres de lejos están fuera del piso: ahí no cabe ninguna jaula.
        }, (t, n) -> {
            var hay = cerca(pelea[0], CerrojoLunar.class);
            if (t == 20) ayuda.assertTrue(hay.size() == 1, "dos juntas tienen " + hay.size() + " jaulas");
            if (t == 40) {
                ayuda.assertTrue(presa(pelea[0], todos.get(0)) && presa(pelea[0], todos.get(1)), "no quedaron las dos");
                a(todos.get(1), centro.add(17, 0, 0));
            }
            if (t == 45) ayuda.assertTrue(presa(pelea[0], todos.get(0)) && !presa(pelea[0], todos.get(1)) && hay.getFirst().cerrada(), "al salir una se soltó la otra");
        });
        pasos.thenExecute(() -> {
            ayuda.assertTrue(Math.abs(perdio(todos.get(0)) - llega(todos.get(0), Prision.DANO)) < 0.01 && perdio(todos.get(1)) == 0, "perdieron " + perdio(todos.get(0)) + " y " + perdio(todos.get(1)));
        });
        // Alguien se desconecta adentro: la jaula se abre sola. Quien llega después no queda presa.
        corre(pasos, ayuda, pelea, Accion.PRISION, () -> {
            todos.forEach(FaseTresPrueba::entero);
            fuera[0] = todos.get(0);
            a(fuera[0], centro.add(10, 0, 0));
            a(todos.get(1), centro.add(11, 0, 0.5));
        }, (t, n) -> {
            if (t == 40) sacar(ayuda, fuera[0]);
            if (t == 44) ayuda.assertTrue(cerca(pelea[0], CerrojoLunar.class).getFirst().jaula().presos().equals(List.of(todos.get(1).getId())), "quien se desconectó sigue presa");
            if (t == 50) a(todos.get(2), centro.add(9.5, 0, 0.5));
            if (t > 50 && t < 130) ayuda.assertTrue(!presa(pelea[0], todos.get(2)), "encerró a quien llegó después");
            if (t == 60) sacar(ayuda, todos.get(1));
            if (t == 64) ayuda.assertTrue(cerca(pelea[0], CerrojoLunar.class).getFirst().jaula().abierta() != 0, "sin nadie adentro no se abrió");
        });
        pasos.thenExecute(() -> ayuda.assertTrue(perdio(todos.get(2)) == 0, "le pegó una jaula abierta"));
        // Junto a un muro se corre lo justo; rodeada, no se usa.
        corre(pasos, ayuda, pelea, Accion.PRISION, () -> {
            for (var donde : BlockPos.betweenClosed(casa.offset(12, 0, -3), casa.offset(12, 3, 3))) mundo.setBlockAndUpdate(donde, Blocks.STONE.defaultBlockState());
            a(todos.get(2), centro.add(10, 0, 0));
        }, (t, n) -> {
            if (t != 10) return;
            var hay = cerca(pelea[0], CerrojoLunar.class);
            ayuda.assertTrue(hay.size() == 1 && hay.getFirst().jaula().centro().x < centro.x + 8.5 && hay.getFirst().jaula().centro().distanceTo(todos.get(2).position()) < Prision.RADIO, "junto al muro quedó en " + hay.stream().map(c -> c.jaula().centro().subtract(centro)).toList());
        });
        corre(pasos, ayuda, pelea, Accion.PRISION, () -> {
            for (var donde : BlockPos.betweenClosed(casa.offset(8, 0, -3), casa.offset(8, 3, 3))) mundo.setBlockAndUpdate(donde, Blocks.STONE.defaultBlockState());
        }, (t, n) -> ayuda.assertTrue(cerca(pelea[0], CerrojoLunar.class).isEmpty(), "puso una jaula sobre los muros"));
        pasos.thenExecute(() -> {
            for (var donde : BlockPos.betweenClosed(casa.offset(8, 0, -3), casa.offset(12, 3, 3))) mundo.setBlockAndUpdate(donde, Blocks.AIR.defaultBlockState());
            termina(ayuda, pelea, todos.subList(2, 5));
        }).thenSucceed();
    }

    @GameTest(template = "vacio")
    public static void laJaulaViajaEntera(GameTestHelper ayuda) {
        var jaula = new JaulaCelestial(new Vec3(-2048.25, 180, 7.5), 271.5F, -1, 123_456_789_012L, 2, 123_456_789_099L, List.of(4, 900, 70_000));
        var paquete = new RegistryFriendlyByteBuf(Unpooled.buffer(), ayuda.getLevel().registryAccess(), net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        JaulaCelestial.CODEC.encode(paquete, jaula);
        int pesa = paquete.readableBytes();
        ayuda.assertTrue(JaulaCelestial.CODEC.decode(paquete).equals(jaula) && paquete.readableBytes() == 0, "no llegó igual");
        ayuda.assertTrue(pesa < 80, "pesa " + pesa + " bytes");
        ayuda.succeed();
    }
}
