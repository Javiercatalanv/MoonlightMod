package moonlight.prueba;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.TreeSet;
import moonlight.cielo.celestial.Celestial;
import moonlight.cielo.celestial.Encuentro;
import moonlight.cielo.celestial.EstadoCelestial;
import moonlight.cielo.celestial.ReflejoLunar;
import moonlight.cielo.celestial.SerafinLunar;
import moonlight.cielo.celestial.ZonasCelestiales;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Danza;
import moonlight.cielo.logica.celestial.Gravedad;
import moonlight.cielo.logica.celestial.Lluvia;
import moonlight.cielo.logica.celestial.Meteoritos;
import moonlight.cielo.logica.celestial.Plumas;
import moonlight.cielo.logica.celestial.Reflejo;
import moonlight.cielo.logica.celestial.Serafines;
import moonlight.cielo.logica.celestial.Zona;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** La pelea con Aelyra. Cada prueba va en su propia tanda, porque hay una sola pelea a la vez. */
@GameTestHolder("moonlight_prueba")
@PrefixGameTestTemplate(false)
public final class AelyraPrueba {
    static BlockPos piso(GameTestHelper ayuda, boolean cargado) {
        var mundo = ayuda.getLevel();
        // Si la prueba anterior falló a medias, su pelea no se lleva a las que siguen.
        if (cargado && Encuentro.actual() != null) Encuentro.actual().terminar();
        var centro = ayuda.absolutePos(BlockPos.ZERO).above(150);
        // Hasta 48 bloques para cada lado. Con dos trozos eran 32 si el centro caía en un borde: a quien quedaba más lejos no le pasaba el tiempo,
        // y la prueba de las Órbitas, que pone gente a 36, fallaba una de cada dieciséis veces.
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) mundo.setChunkForced((centro.getX() >> 4) + x, (centro.getZ() >> 4) + z, cargado);
        if (cargado) for (var donde : BlockPos.betweenClosed(centro.offset(-20, -1, -20), centro.offset(20, -1, 20))) {
            mundo.setBlockAndUpdate(donde, Blocks.STONE.defaultBlockState());
        }
        return centro;
    }

    @SuppressWarnings("removal")
    static ServerPlayer persona(GameTestHelper ayuda, Vec3 donde) {
        var persona = ayuda.makeMockServerPlayerInLevel();
        persona.setGameMode(GameType.SURVIVAL);
        persona.teleportTo(ayuda.getLevel(), donde.x, donde.y, donde.z, 0, 0);
        return persona;
    }

    static void sacar(GameTestHelper ayuda, ServerPlayer... personas) {
        for (var persona : personas) ayuda.getLevel().getServer().getPlayerList().remove(persona);
    }

    private static Vec3 a(EstadoCelestial estado, double grados, double lejos) {
        double r = Math.toRadians(estado.rumbo() + grados);
        return estado.origen().add(-Math.sin(r) * lejos, 0, Math.cos(r) * lejos);
    }

    /** El juramento de los dos no se monta sobre lo que dice Aelyra: espera a que termine, y las alas se abren igual. */
    @GameTest(template = "vacio", batch = "aelyra_juramento", timeoutTicks = 30_000)
    public static void elJuramentoEsperaSuTurno(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var centro = Vec3.atBottomCenterOf(piso(ayuda, true));
        var quien = persona(ayuda, centro.add(0, 0, 12));
        var pelea = new Encuentro[1];
        var saco = net.minecraft.world.entity.EntityType.ZOMBIE.create(mundo);
        saco.setNoAi(true);
        saco.setInvulnerable(true);
        saco.moveTo(centro.x, centro.y, centro.z + 14);
        java.util.function.IntConsumer defiende = poder -> {
            quien.setHealth(20);
            quien.invulnerableTime = 0;
            moonlight.cielo.celestial.Juramento.intentar(quien, poder);
            quien.hurt(poder == 1 ? mundo.damageSources().arrow(new net.minecraft.world.entity.projectile.Arrow(mundo, saco, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null), saco)
                : mundo.damageSources().mobAttack(saco), 8);
        };
        var pasos = ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(quien.tickCount > 70, "todavía no llega")).thenExecute(() -> {
            mundo.addFreshEntity(saco);
            quien.getInventory().selected = 0;
            quien.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(moonlight.cielo.celestial.Reliquias.LUNARIS.get()));
            moonlight.cielo.celestial.Cosmeticos.vestir(quien, new net.minecraft.world.item.ItemStack(moonlight.cielo.celestial.Reliquias.CORONA.get()));
            mundo.getServer().getCommands().performPrefixedCommand(quien.createCommandSourceStack().withPermission(2).withSuppressedOutput(), "moonlight santuario juramento");
        });
        for (int n = 0; n < 3; n++) {
            int poder = n % 2 == 0 ? 1 : 2;
            pasos.thenExecute(() -> {
                quien.teleportTo(centro.x, centro.y, centro.z + 12);
                defiende.accept(poder);
            }).thenIdle(72);
        }
        pasos.thenExecute(() -> {
            quien.teleportTo(centro.x, centro.y, centro.z + 12);
            pelea[0] = Encuentro.empezar(mundo, centro);
            ayuda.assertTrue(pelea[0] != null, "no apareció");
        }).thenIdle(20).thenExecute(() -> {
            defiende.accept(3);
            ayuda.assertTrue(Math.abs(quien.getHealth() - 20) < 0.01, "la unión evita los ocho: quedó con " + quien.getHealth());
            ayuda.assertTrue(!moonlight.cielo.celestial.Juramento.ultimoPliego(quien), "se montó sobre el desafío de Aelyra");
        }).thenExecuteFor(40, () -> {
            // A quien es de prueba el tiempo no le pasa solo.
            quien.setHealth(20);
            quien.doTick();
        }).thenExecute(() -> {
            ayuda.assertTrue(moonlight.cielo.celestial.Juramento.ultimoPliego(quien), "nunca llegó su turno");
            pelea[0].terminar();
            saco.discard();
            sacar(ayuda, quien);
            piso(ayuda, false);
        }).thenSucceed();
    }

    @GameTest(template = "vacio", batch = "aelyra_tajo", timeoutTicks = 30_000)
    public static void elTajoDeAelyraDejaHuecos(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var centro = Vec3.atBottomCenterOf(piso(ayuda, true));
        var medio = persona(ayuda, centro.add(0, 0, 5));
        var lado = persona(ayuda, centro.add(0, 0, 9));
        var hueco = persona(ayuda, centro.add(0, 0, 10));
        var atras = persona(ayuda, centro.add(0, 0, 11));
        var todos = List.of(medio, lado, hueco, atras);
        var pelea = new Encuentro[1];
        // Quien recién llega no recibe daño por 60 ticks.
        ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(todos.stream().allMatch(p -> p.tickCount > 70), "todavía no llegan")).thenExecute(() -> {
            pelea[0] = Encuentro.empezar(mundo, centro);
            ayuda.assertTrue(pelea[0] != null, "no apareció");
            ayuda.assertTrue(Encuentro.empezar(mundo, centro) == null, "empezaron dos peleas a la vez");
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tickCount > 3, "no avanza")).thenExecute(() -> {
            pelea[0].atacar(Accion.TAJO_CRECIENTE);
            var estado = pelea[0].jefa().estado();
            var lugares = new Vec3[] {a(estado, 0, 8), a(estado, -40, 12), a(estado, 24, 8), a(estado, 180, 5)};
            for (int n = 0; n < 4; n++) {
                todos.get(n).teleportTo(mundo, lugares[n].x, lugares[n].y, lugares[n].z, 0, 0);
                todos.get(n).setHealth(20);
                todos.get(n).invulnerableTime = 0;
            }
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tiempo(0) >= Accion.TAJO_CRECIENTE.aviso, "sigue avisando")).thenExecute(() -> {
            ayuda.assertTrue(pelea[0].jefa().tiempo(0) > Accion.TAJO_CRECIENTE.aviso || todos.stream().allMatch(p -> p.getHealth() == 20), "pegó durante el aviso");
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tiempo(0) > 40, "sigue pegando")).thenExecute(() -> {
            float golpe = 20 - medio.getHealth();
            ayuda.assertTrue(golpe > 0 && medio.isAlive(), "en el arco del medio quedó con " + medio.getHealth());
            ayuda.assertTrue(20 - lado.getHealth() == golpe, "en el arco del lado quedó con " + lado.getHealth());
            ayuda.assertTrue(hueco.getHealth() == 20, "en el hueco quedó con " + hueco.getHealth());
            ayuda.assertTrue(atras.getHealth() == 20, "detrás quedó con " + atras.getHealth());
            pelea[0].terminar();
            ayuda.assertTrue(Encuentro.actual() == null && pelea[0].jefa().isRemoved(), "no terminó");
            sacar(ayuda, medio, lado, hueco, atras);
            piso(ayuda, false);
        }).thenSucceed();
    }

    @GameTest(template = "vacio", batch = "aelyra_fases", timeoutTicks = 30_000)
    public static void aelyraNoSeSaltaFases(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var centro = Vec3.atBottomCenterOf(piso(ayuda, true));
        var mira = persona(ayuda, centro.add(0, 0, 30));
        var pelea = new Encuentro[1];
        var pasos = ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(mira.tickCount > 5, "todavía no llega")).thenExecute(() -> {
            pelea[0] = Encuentro.empezar(mundo, centro);
            ayuda.assertTrue(pelea[0] != null, "no apareció");
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tickCount > 3, "no avanza")).thenExecute(() -> {
            var jefa = pelea[0].jefa();
            // 2000 de vida: 200 de daño son la décima parte.
            ayuda.assertTrue(jefa.hurt(mundo.damageSources().playerAttack(mira), 200) && Math.abs(jefa.getHealth() - 900) < 0.5, "con 200 quedó en " + jefa.getHealth());
            ayuda.assertTrue(pelea[0].participantes().contains(mira.getUUID()), "no anotó a quien le pegó");
        });
        float[] pisos = {750, 500, 200, 0};
        for (int n = 0; n < 4; n++) {
            int cual = n;
            if (n == 1) pasos.thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().fase() == 1 && pelea[0].jefa().accion() != Accion.CAMBIO_FASE, "no llegó a la fase II")).thenExecute(() -> {
                // A mitad de la segunda se detiene, por fuerte que sea el golpe, hasta llamar a los serafines.
                pelea[0].jefa().invulnerableTime = 0;
                pelea[0].jefa().hurt(mundo.damageSources().playerAttack(mira), 100_000);
                ayuda.assertTrue(Math.abs(pelea[0].jefa().getHealth() - 625) < 0.5, "antes de los serafines quedó en " + pelea[0].jefa().getHealth());
            }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().accion() == Accion.SERAFINES, "no los llamó")).thenExecuteFor(20, () -> {
                // Mientras los llama nada la hiere.
                var jefa = pelea[0].jefa();
                jefa.invulnerableTime = 0;
                ayuda.assertTrue(jefa.amparada() && !jefa.hurt(mundo.damageSources().playerAttack(mira), 100_000) && Math.abs(jefa.getHealth() - 625) < 0.5, "el límite no la amparó: quedó en " + jefa.getHealth());
            }).thenWaitUntil(() -> ayuda.assertTrue(!cerca(pelea[0], SerafinLunar.class).isEmpty(), "no llegaron")).thenExecute(() -> {
                ayuda.assertTrue(!pelea[0].jefa().amparada(), "siguió amparada con los serafines presentes");
            });
            pasos.thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().fase() == cual && pelea[0].jefa().accion() != Accion.CAMBIO_FASE, "no llegó a la fase " + cual)).thenExecute(() -> {
                var jefa = pelea[0].jefa();
                jefa.invulnerableTime = 0;
                jefa.hurt(mundo.damageSources().playerAttack(mira), 100_000);
                ayuda.assertTrue(Math.abs(jefa.getHealth() - pisos[cual]) < 0.5, "en la fase " + cual + " quedó en " + jefa.getHealth());
            });
            if (n < 3) pasos.thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().accion() == Accion.CAMBIO_FASE, "no cambió de fase")).thenExecute(() -> {
                pelea[0].jefa().invulnerableTime = 0;
                ayuda.assertTrue(!pelea[0].jefa().hurt(mundo.damageSources().playerAttack(mira), 50), "le pegaron mientras cambiaba de fase");
            });
            // De la II a la III con serafines vivos: se deshacen, nadie los hiere, y ella se transforma sin quedar vulnerable.
            if (n == 1) pasos.thenExecuteFor(Serafines.VUELVE - 8, () -> {
                var quedan = cerca(pelea[0], SerafinLunar.class);
                ayuda.assertTrue(!quedan.isEmpty() && quedan.stream().allMatch(uno -> uno.vuelve() && uno.rayo() == null && !uno.hurt(mundo.damageSources().playerAttack(mira), 100)), "los serafines no están volviendo: " + quedan.size());
                ayuda.assertTrue(pelea[0].jefa().fase() == 2 && pelea[0].jefa().estado().accion() == Accion.CAMBIO_FASE, "se cortó la transformación: " + pelea[0].jefa().estado().accion());
            }).thenIdle(12).thenExecute(() -> ayuda.assertTrue(cerca(pelea[0], SerafinLunar.class).isEmpty(), "quedaron serafines"));
        }
        pasos.thenWaitUntil(() -> ayuda.assertTrue(Encuentro.actual() == null, "la pelea no terminó con su muerte")).thenExecute(() -> {
            ayuda.assertTrue(pelea[0].jefa().isRemoved(), "su cuerpo sigue ahí");
            sacar(ayuda, mira);
            piso(ayuda, false);
        }).thenSucceed();
    }

    @GameTest(template = "vacio", batch = "aelyra_solos", timeoutTicks = 30_000)
    public static void sinNadieAelyraSeVa(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var centro = Vec3.atBottomCenterOf(piso(ayuda, true));
        var persona = persona(ayuda, centro.add(0, 0, 12));
        var peleas = new Encuentro[2];
        ayuda.assertTrue(!Celestial.AELYRA.get().canSerialize(), "se guardaría en el mundo");
        ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(persona.tickCount > 5, "todavía no llega")).thenExecute(() -> {
            peleas[0] = Encuentro.empezar(mundo, centro);
            ayuda.assertTrue(peleas[0] != null, "no apareció");
        }).thenWaitUntil(() -> ayuda.assertTrue(peleas[0].jefa().tickCount > 3, "no avanza")).thenExecute(() -> {
            peleas[0].jefa().hurt(mundo.damageSources().playerAttack(persona), 120);
            persona.teleportTo(mundo, centro.x + 500, centro.y, centro.z, 0, 0);
        }).thenWaitUntil(() -> ayuda.assertTrue(Encuentro.actual() == null, "sigue esperando a nadie")).thenExecute(() -> {
            ayuda.assertTrue(peleas[0].jefa().isRemoved(), "quedó suelta");
            persona.teleportTo(mundo, centro.x, centro.y, centro.z + 12, 0, 0);
            peleas[1] = Encuentro.empezar(mundo, centro);
            ayuda.assertTrue(peleas[1] != null && peleas[1].jefa().getHealth() == 1000, "no volvió con la vida completa");
        }).thenWaitUntil(() -> ayuda.assertTrue(peleas[1].jefa().tickCount > 3, "la segunda no avanza")).thenExecute(() -> {
            // La orden de un administrador no respeta fases.
            peleas[1].jefa().kill();
        }).thenWaitUntil(() -> ayuda.assertTrue(Encuentro.actual() == null, "/kill no la terminó")).thenExecute(() -> {
            sacar(ayuda, persona);
            piso(ayuda, false);
        }).thenSucceed();
    }

    /** La arena se arma sola, no deja salir, devuelve a cada uno a su lugar con sus cosas y no deja rastro. */
    @GameTest(template = "vacio", batch = "aelyra_arena", timeoutTicks = 30_000)
    public static void laArenaDeAelyraNoDejaRastro(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var casa = piso(ayuda, true);
        // Por encima de los pisos que otras pruebas dejan puestos: no importa en qué orden corran.
        var centro = casa.above(110);
        var una = persona(ayuda, Vec3.atBottomCenterOf(casa));
        var otra = persona(ayuda, Vec3.atBottomCenterOf(casa).add(3, 0, 0));
        var pelea = new Encuentro[1];
        ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(una.tickCount > 70 && otra.tickCount > 70, "todavía no llegan")).thenExecute(() -> {
            // Con algo ajeno en el lugar no toca nada.
            var ajeno = centro.offset(12, 3, -7);
            mundo.setBlockAndUpdate(ajeno, Blocks.OAK_PLANKS.defaultBlockState());
            ayuda.assertTrue(Encuentro.enArena(mundo, centro, List.of(una, otra)) == null && mundo.isEmptyBlock(centro.below()), "se armó encima de algo");
            ayuda.assertTrue(mundo.getBlockState(ajeno).is(Blocks.OAK_PLANKS), "rompió lo que había");
            mundo.setBlockAndUpdate(ajeno, Blocks.AIR.defaultBlockState());
            pelea[0] = Encuentro.enArena(mundo, centro, List.of(una, otra));
            ayuda.assertTrue(pelea[0] != null && pelea[0].presentes().size() == 2, "no empezó con las dos");
            for (int x = -20; x <= 20; x++) for (int z = -20; z <= 20; z++) {
                var donde = centro.offset(x, 0, z);
                ayuda.assertTrue(mundo.isEmptyBlock(donde) && mundo.getBlockState(donde.below()).isFaceSturdy(mundo, donde.below(), net.minecraft.core.Direction.UP), "el piso no está parejo en " + x + ", " + z);
            }
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0] != null && pelea[0].jefa().tickCount > 3, "no avanza")).thenExecute(() -> {
            una.teleportTo(mundo, centro.getX() + 36, centro.getY(), centro.getZ(), 0, 0);
            otra.teleportTo(mundo, centro.getX() + 5, centro.getY() - 12, centro.getZ() + 5, 0, 0);
        }).thenIdle(3).thenExecute(() -> {
            ayuda.assertTrue(Math.abs(una.getX() - centro.getX()) < 30 && una.getY() == centro.getY(), "se salió, y quedó en " + una.position().subtract(Vec3.atLowerCornerOf(centro)));
            ayuda.assertTrue(otra.getY() == centro.getY(), "se cayó, y quedó en " + otra.position().subtract(Vec3.atLowerCornerOf(centro)));
            mundo.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(mundo, centro.getX() + 2, centro.getY() + 0.5, centro.getZ(), new net.minecraft.world.item.ItemStack(Blocks.DIAMOND_BLOCK, 7)));
            pelea[0].jefa().kill();
        }).thenWaitUntil(() -> ayuda.assertTrue(Encuentro.actual() == null, "la arena sigue abierta")).thenExecute(() -> {
            ayuda.assertTrue(una.position().distanceTo(Vec3.atBottomCenterOf(casa)) < 0.1 && otra.position().distanceTo(Vec3.atBottomCenterOf(casa).add(3, 0, 0)) < 0.1, "no volvieron a su lugar");
            for (var donde : BlockPos.betweenClosed(centro.offset(-32, -6, -32), centro.offset(32, 21, 32))) ayuda.assertTrue(mundo.isEmptyBlock(donde), "quedó " + mundo.getBlockState(donde));
            var cosas = mundo.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(casa).inflate(6), o -> o.getItem().is(Blocks.DIAMOND_BLOCK.asItem()));
            int cuantos = cosas.stream().mapToInt(o -> o.getItem().getCount()).sum() + una.getInventory().countItem(Blocks.DIAMOND_BLOCK.asItem()) + otra.getInventory().countItem(Blocks.DIAMOND_BLOCK.asItem());
            ayuda.assertTrue(cuantos == 7, "de 7 objetos botados llegaron " + cuantos);
            cosas.forEach(net.minecraft.world.entity.Entity::discard);
            sacar(ayuda, una, otra);
            piso(ayuda, false);
        }).thenSucceed();
    }

    /** La cura y anota en qué tick del ataque le pegaron. */
    private static void anotar(ServerPlayer quien, Encuentro pelea, TreeSet<Integer> golpes) {
        if (quien.getHealth() < 20) golpes.add((int) pelea.jefa().tiempo(0));
        quien.setHealth(20);
    }

    /** Ocho personas: a quien se queda quieta le pega cada oleada, en su tick exacto; a quien sale del aviso, ninguna. */
    @GameTest(template = "vacio", batch = "aelyra_lluvia", timeoutTicks = 30_000)
    public static void laLluviaPegaDondeAvisa(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var centro = Vec3.atBottomCenterOf(piso(ayuda, true));
        var todos = new ArrayList<ServerPlayer>();
        for (int n = 0; n < 8; n++) todos.add(persona(ayuda, centro.add(-12 + 8 * (n % 4), 0, n < 4 ? -9 : 9)));
        var quieta = todos.get(1);
        var esquiva = todos.get(6);
        var pelea = new Encuentro[1];
        var deQuieta = new TreeSet<Integer>();
        var deEsquiva = new TreeSet<Integer>();
        int[] mas = {0};
        ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(todos.stream().allMatch(p -> p.tickCount > 70), "todavía no llegan")).thenExecute(() -> {
            pelea[0] = Encuentro.empezar(mundo, centro);
            ayuda.assertTrue(pelea[0] != null, "no apareció");
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tickCount > 3, "no avanza")).thenExecute(() -> {
            // 2000 y 1000 más por cada una de las otras siete.
            ayuda.assertTrue(pelea[0].jefa().hurt(mundo.damageSources().playerAttack(quieta), 900) && Math.abs(pelea[0].jefa().getHealth() - 900) < 0.5, "con ocho personas quedó en " + pelea[0].jefa().getHealth());
            todos.forEach(p -> p.setHealth(20));
            pelea[0].atacar(Accion.LLUVIA_LUNAR);
            ayuda.assertTrue(pelea[0].jefa().zonas().size() == Lluvia.POR_OLEADA, "la primera oleada trae " + pelea[0].jefa().zonas().size());
        }).thenExecuteFor(Accion.LLUVIA_LUNAR.dura() - 2, () -> {
            var zonas = pelea[0].jefa().zonas();
            mas[0] = Math.max(mas[0], zonas.size());
            anotar(quieta, pelea[0], deQuieta);
            anotar(esquiva, pelea[0], deEsquiva);
            todos.forEach(p -> p.setHealth(20));
            // Salta al primer lugar libre, aunque sea por poco. Lejos de la quieta: si están juntas comparten el círculo.
            for (int n = 0; n < 400; n++) {
                double x = centro.x - 10 + n % 20 + 0.31, z = centro.z - 10 + n / 20 + 0.17;
                if (Math.hypot(x - quieta.getX(), z - quieta.getZ()) < Lluvia.SEPARA + 1 || zonas.stream().anyMatch(zona -> zona.dentro(x, z))) continue;
                esquiva.teleportTo(mundo, x, centro.y, z, 0, 0);
                break;
            }
        }).thenExecute(() -> {
            var debe = new TreeSet<Integer>();
            for (int n = 0; n < Lluvia.OLEADAS; n++) debe.add(Lluvia.sale(n) + Lluvia.AVISO);
            ayuda.assertTrue(deQuieta.equals(debe), "a la quieta le pegó en " + deQuieta + " y debía ser en " + debe);
            ayuda.assertTrue(deEsquiva.isEmpty(), "a la que salió del aviso le pegó en " + deEsquiva);
            ayuda.assertTrue(mas[0] == Zona.MAXIMO, "llegó a " + mas[0] + " zonas a la vez");
            // Al cambiar de fase, lo que estaba por caer ya no cae.
            pelea[0].atacar(Accion.LLUVIA_LUNAR);
            pelea[0].jefa().invulnerableTime = 0;
            pelea[0].jefa().hurt(mundo.damageSources().playerAttack(quieta), 100_000);
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().accion() == Accion.CAMBIO_FASE, "no cambió de fase")).thenExecute(() -> {
            ayuda.assertTrue(pelea[0].jefa().zonas().isEmpty(), "quedaron zonas al cambiar de fase");
            pelea[0].terminar();
            sacar(ayuda, todos.toArray(ServerPlayer[]::new));
            piso(ayuda, false);
        }).thenSucceed();
    }

    @GameTest(template = "vacio", batch = "aelyra_gravedad", timeoutTicks = 30_000)
    public static void laGravedadEstallaUnaVez(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var centro = Vec3.atBottomCenterOf(piso(ayuda, true));
        var todos = List.of(persona(ayuda, centro.add(0, 0, 3)), persona(ayuda, centro.add(5.9, 0, 0)), persona(ayuda, centro.add(-6.1, 0, 0)), persona(ayuda, centro.add(0, 0, -17)));
        var golpes = List.of(new TreeSet<Integer>(), new TreeSet<Integer>(), new TreeSet<Integer>(), new TreeSet<Integer>());
        var pelea = new Encuentro[1];
        ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(todos.stream().allMatch(p -> p.tickCount > 70), "todavía no llegan")).thenExecute(() -> {
            pelea[0] = Encuentro.empezar(mundo, centro);
            ayuda.assertTrue(pelea[0] != null, "no apareció");
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tickCount > 3, "no avanza")).thenExecute(() -> {
            pelea[0].atacar(Accion.GRAVEDAD);
            var de = pelea[0].jefa().estado().origen();
            double[][] lugares = {{0, 3}, {5.9, 0}, {-6.1, 0}, {0, -17}};
            for (int n = 0; n < 4; n++) todos.get(n).teleportTo(mundo, de.x + lugares[n][0], de.y, de.z + lugares[n][1], 0, 0);
        }).thenExecuteFor(Accion.GRAVEDAD.dura() - 2, () -> {
            for (int n = 0; n < 4; n++) anotar(todos.get(n), pelea[0], golpes.get(n));
        }).thenExecute(() -> {
            for (int n = 0; n < 4; n++) {
                boolean bien = n < 2 ? golpes.get(n).equals(new TreeSet<>(List.of(Gravedad.ESTALLA))) : golpes.get(n).isEmpty();
                ayuda.assertTrue(bien, "a la persona " + n + " le pegó en " + golpes.get(n));
            }
            pelea[0].terminar();
            sacar(ayuda, todos.toArray(ServerPlayer[]::new));
            piso(ayuda, false);
        }).thenSucceed();
    }

    /** Diez ataques seguidos en la fase I: usa los tres, no repite y ninguna de las tres personas se queda sin ser el blanco. */
    @GameTest(template = "vacio", batch = "aelyra_turnos", timeoutTicks = 30_000)
    public static void aelyraReparteSusAtaques(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var centro = Vec3.atBottomCenterOf(piso(ayuda, true));
        var todos = List.of(persona(ayuda, centro.add(0, 0, 4)), persona(ayuda, centro.add(4, 0, 0)), persona(ayuda, centro.add(-4, 0, -3)));
        var pelea = new Encuentro[1];
        var ataques = new ArrayList<EstadoCelestial>();
        ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(todos.stream().allMatch(p -> p.tickCount > 5), "todavía no llegan")).thenExecute(() -> {
            pelea[0] = Encuentro.empezar(mundo, centro);
            ayuda.assertTrue(pelea[0] != null, "no apareció");
        }).thenWaitUntil(() -> {
            todos.forEach(p -> p.setHealth(20));
            var estado = pelea[0].jefa().estado();
            if (estado.accion().ejecuta > 0 && (ataques.isEmpty() || ataques.getLast().serie() != estado.serie())) ataques.add(estado);
            ayuda.assertTrue(ataques.size() >= 10, "va en " + ataques.size() + " ataques");
        }).thenExecute(() -> {
            var usa = new HashSet<Accion>();
            for (int n = 0; n < ataques.size(); n++) {
                usa.add(ataques.get(n).accion());
                ayuda.assertTrue(n == 0 || ataques.get(n).accion() != ataques.get(n - 1).accion(), "repitió " + ataques.get(n).accion());
                if (n < 2) continue;
                var tres = new HashSet<Integer>();
                for (int k = n - 2; k <= n; k++) tres.addAll(ataques.get(k).objetivos());
                ayuda.assertTrue(tres.size() == 3, "en tres ataques seguidos solo buscó a " + tres.size());
            }
            ayuda.assertTrue(usa.size() == 3, "solo usó " + usa);
            pelea[0].terminar();
            sacar(ayuda, todos.toArray(ServerPlayer[]::new));
            piso(ayuda, false);
        }).thenSucceed();
    }

    /** Cuánto tarda en promedio un tick entero del servidor, en los últimos cien. */
    private static void medida(GameTestHelper ayuda, String cuando) {
        System.out.printf("SERVIDOR %s: %.2f ms por tick, de 50%n", cuando, ayuda.getLevel().getServer().getAverageTickTimeNanos() / 1e6);
    }

    static <T extends net.minecraft.world.entity.Entity> List<T> cerca(Encuentro pelea, Class<T> cual) {
        return pelea.jefa().level().getEntitiesOfClass(cual, pelea.jefa().getBoundingBox().inflate(60), net.minecraft.world.entity.Entity::isAlive);
    }

    /** Ni bloques cambiados, ni objetos, ni experiencia. */
    private static void sinRastro(GameTestHelper ayuda, Encuentro pelea, BlockPos centro) {
        var mundo = ayuda.getLevel();
        // Solo sobre este piso, y sin contar el libro que el mod le da a cada persona de prueba al entrar.
        var zona = new net.minecraft.world.phys.AABB(centro).inflate(26, 8, 26);
        var objetos = mundo.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, zona, o -> !net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(o.getItem().getItem()).getPath().equals("libro_moonlight"));
        ayuda.assertTrue(objetos.isEmpty(), "quedaron objetos: " + objetos.stream().map(o -> o.getItem() + " " + o.position().subtract(Vec3.atCenterOf(centro)) + " edad " + o.tickCount).toList());
        ayuda.assertTrue(mundo.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, zona).isEmpty(), "quedó experiencia");
        for (var donde : BlockPos.betweenClosed(centro.offset(-20, -1, -20), centro.offset(20, 4, 20))) {
            boolean piso = donde.getY() < centro.getY();
            ayuda.assertTrue(piso ? mundo.getBlockState(donde).is(Blocks.STONE) : mundo.isEmptyBlock(donde), "cambió " + donde.subtract(centro) + " a " + mundo.getBlockState(donde));
        }
    }

    /** Plumas, danza y meteoritos: pegan en su tick, dejan sus lugares seguros y no tocan ni un bloque. */
    @GameTest(template = "vacio", batch = "aelyra_fase_dos", timeoutTicks = 30_000)
    public static void losAtaquesDeLaFaseDosPeganDondeAvisan(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var piso = piso(ayuda, true);
        var centro = Vec3.atBottomCenterOf(piso);
        var todos = List.of(persona(ayuda, centro.add(0, 0, 9)), persona(ayuda, centro.add(0, 0, 2)), persona(ayuda, centro.add(6, 0, 6)));
        var golpes = List.of(new TreeSet<Integer>(), new TreeSet<Integer>(), new TreeSet<Integer>());
        var pelea = new Encuentro[1];
        Vec3[] fin = {null};
        double[][] lugares = new double[3][];
        Runnable cuenta = () -> {
            for (int n = 0; n < 3; n++) {
                anotar(todos.get(n), pelea[0], golpes.get(n));
                // Cada golpe empuja: vuelven a su lugar.
                if (lugares[n] != null) todos.get(n).teleportTo(mundo, lugares[n][0], centro.y, lugares[n][1], 0, 0);
            }
        };
        ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(todos.stream().allMatch(p -> p.tickCount > 70), "todavía no llegan")).thenExecute(() -> {
            pelea[0] = Encuentro.empezar(mundo, centro);
            ayuda.assertTrue(pelea[0] != null, "no apareció");
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tickCount > 3, "no avanza")).thenExecute(() -> {
            pelea[0].atacar(Accion.PLUMAS);
            var de = pelea[0].jefa().estado().origen();
            double[] grados = {0, 0, 15}, lejos = {8.9, 2, 8.9};
            for (int n = 0; n < 3; n++) {
                var a = a(pelea[0].jefa().estado(), grados[n], lejos[n]);
                lugares[n] = new double[] {a.x, a.z};
                todos.get(n).teleportTo(mundo, a.x, de.y, a.z, 0, 0);
            }
        }).thenExecuteFor(Accion.PLUMAS.dura() - 2, cuenta).thenExecute(() -> {
            // La punta sale en el tick 22 y a nueve bloques llega cinco ticks después.
            int llega = Plumas.AVISO + (int) Math.ceil((9 - Plumas.DESDE) / Plumas.RAPIDEZ);
            ayuda.assertTrue(golpes.get(0).equals(new TreeSet<>(List.of(llega, Plumas.sale(2) + llega))), "en la línea le pegaron en " + golpes.get(0));
            ayuda.assertTrue(golpes.get(1).isEmpty(), "al lado de ella le pegaron en " + golpes.get(1));
            ayuda.assertTrue(golpes.get(2).equals(new TreeSet<>(List.of(Plumas.sale(1) + llega))), "en el hueco le pegaron en " + golpes.get(2));
            golpes.forEach(TreeSet::clear);
            pelea[0].atacar(Accion.METEORITOS);
            ayuda.assertTrue(pelea[0].jefa().zonas().size() == Meteoritos.CUANTOS, "son " + pelea[0].jefa().zonas().size() + " meteoritos");
            for (int n = 0; n < 3; n++) {
                // La primera se queda en el centro de uno; las otras, fuera de todos.
                var zona = pelea[0].jefa().zonas().getFirst();
                var zonas = pelea[0].jefa().zonas();
                lugares[n] = null;
                if (n == 0) lugares[n] = new double[] {zona.x(), zona.z()};
                else for (int k = 0; k < 1200 && lugares[n] == null; k++) {
                    double x = centro.x - 18 + k % 36, z = centro.z - 18 + k / 36;
                    if (zonas.stream().noneMatch(una -> Math.hypot(una.x() - x, una.z() - z) < Meteoritos.RADIO + 0.2)) lugares[n] = new double[] {x, z};
                }
                todos.get(n).teleportTo(mundo, lugares[n][0], centro.y, lugares[n][1], 0, 0);
            }
        }).thenExecuteFor(Accion.METEORITOS.dura() - 2, cuenta).thenExecute(() -> {
            ayuda.assertTrue(golpes.get(0).equals(new TreeSet<>(List.of(Meteoritos.AVISO))), "bajo el meteorito le pegaron en " + golpes.get(0));
            ayuda.assertTrue(golpes.get(1).isEmpty() && golpes.get(2).isEmpty(), "fuera de los meteoritos le pegaron en " + golpes.get(1) + golpes.get(2));
            sinRastro(ayuda, pelea[0], piso);
            golpes.forEach(TreeSet::clear);
            var ella = pelea[0].jefa().position();
            double[][] van = {{0, 6}, {-6, 0}, {3, -5}};
            for (int n = 0; n < 3; n++) {
                lugares[n] = new double[] {ella.x + van[n][0], ella.z + van[n][1]};
                todos.get(n).teleportTo(mundo, lugares[n][0], centro.y, lugares[n][1], 0, 0);
            }
            pelea[0].atacar(Accion.DANZA);
        }).thenExecuteFor(Danza.sale(Danza.CORTES) + 2, () -> {
            cuenta.run();
            for (var zona : pelea[0].jefa().zonas()) if (zona.forma() == Zona.Forma.CIRCULO) fin[0] = new Vec3(zona.x(), zona.y(), zona.z());
        }).thenExecute(() -> {
            int cortadas = 0;
            for (var golpe : golpes) {
                for (int t : golpe) ayuda.assertTrue(t % Danza.CADA >= Danza.AVISO || t % Danza.CADA == 0, "un corte pegó en " + t);
                if (!golpe.isEmpty()) cortadas++;
            }
            ayuda.assertTrue(cortadas == 3, "los tres cortes alcanzaron a " + cortadas + " personas: " + golpes);
            ayuda.assertTrue(fin[0] != null && pelea[0].jefa().position().distanceTo(fin[0]) < 0.1, "no terminó donde avisa el giro");
            golpes.forEach(TreeSet::clear);
            lugares[0] = new double[] {fin[0].x + Danza.GIRO - 0.2, fin[0].z};
            lugares[1] = new double[] {fin[0].x - Danza.GIRO - 0.3, fin[0].z};
            lugares[2] = new double[] {fin[0].x, fin[0].z + 9};
        }).thenExecuteFor(Accion.DANZA.dura() - Danza.sale(Danza.CORTES) - 6, cuenta).thenExecute(() -> {
            ayuda.assertTrue(golpes.get(0).equals(new TreeSet<>(List.of(Danza.sale(Danza.CORTES) + Danza.GIRO_AVISO))), "el giro le pegó en " + golpes.get(0));
            ayuda.assertTrue(golpes.get(1).isEmpty() && golpes.get(2).isEmpty(), "fuera del giro le pegaron en " + golpes.get(1) + golpes.get(2));
            pelea[0].terminar();
            sacar(ayuda, todos.toArray(ServerPlayer[]::new));
            piso(ayuda, false);
        }).thenSucceed();
    }

    /** Vienen una vez, la protegen a la mitad, disparan desde su núcleo y al caer todos ella queda vulnerable tres segundos. */
    @GameTest(template = "vacio", batch = "aelyra_serafines", timeoutTicks = 30_000)
    public static void losSerafinesProtegenAAelyra(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var piso = piso(ayuda, true);
        var centro = Vec3.atBottomCenterOf(piso);
        var todos = List.of(persona(ayuda, centro.add(0, 0, 7)), persona(ayuda, centro.add(7, 0, 0)));
        var pelea = new Encuentro[1];
        int[] rayos = {0};
        float[] antes = {0};
        long[] desde = {0};
        var golpe = mundo.damageSources().playerAttack(todos.getFirst());
        ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(todos.stream().allMatch(p -> p.tickCount > 70), "todavía no llegan")).thenExecute(() -> {
            pelea[0] = Encuentro.empezar(mundo, centro);
            ayuda.assertTrue(pelea[0] != null, "no apareció");
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tickCount > 3, "no avanza")).thenExecute(() -> pelea[0].fase(1))
            .thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().accion() != Accion.CAMBIO_FASE, "sigue cambiando")).thenExecute(() -> {
            pelea[0].jefa().invulnerableTime = 0;
            pelea[0].jefa().hurt(golpe, 100_000);
        }).thenWaitUntil(() -> {
            todos.forEach(p -> p.setHealth(20));
            ayuda.assertTrue(cerca(pelea[0], SerafinLunar.class).size() == 3, "vinieron " + cerca(pelea[0], SerafinLunar.class).size());
        }).thenExecute(() -> {
            // 3000 de vida entre dos: 300 son la décima parte, y con ellos vivos, la mitad de eso.
            antes[0] = pelea[0].jefa().getHealth();
            pelea[0].jefa().invulnerableTime = 0;
            pelea[0].jefa().hurt(golpe, 300);
            ayuda.assertTrue(Math.abs(antes[0] - pelea[0].jefa().getHealth() - 50) < 0.5, "con serafines el golpe quitó " + (antes[0] - pelea[0].jefa().getHealth()));
        }).thenWaitUntil(() -> {
            for (var persona : todos) {
                // Lejos de los ataques de ella: lo que pegue es un rayo.
                if (persona.getHealth() < 20 && persona.getLastDamageSource() != null && persona.getLastDamageSource().getEntity() instanceof SerafinLunar) rayos[0]++;
                persona.setHealth(20);
                persona.invulnerableTime = 0;
            }
            for (var uno : cerca(pelea[0], SerafinLunar.class)) {
                double alto = uno.getY() - pelea[0].jefa().getY();
                ayuda.assertTrue(Math.abs(alto - Serafines.ALTO) < 1.2, "un serafín vuela a " + alto);
            }
            ayuda.assertTrue(pelea[0].jefa().accion() == Accion.REPOSO || List.of(Accion.SERAFINES, Accion.TAJO_CRECIENTE, Accion.LLUVIA_LUNAR).contains(pelea[0].jefa().accion()), "acompañada usó " + pelea[0].jefa().accion());
            ayuda.assertTrue(rayos[0] >= 4, "van " + rayos[0] + " rayos");
        }).thenExecute(() -> {
            for (var uno : cerca(pelea[0], SerafinLunar.class)) {
                uno.invulnerableTime = 0;
                uno.hurt(golpe, 39);
                ayuda.assertTrue(uno.isAlive(), "no tenía 40 de vida");
                uno.invulnerableTime = 0;
                uno.hurt(golpe, 2);
                ayuda.assertTrue(!uno.isAlive(), "no cayó con 41 de daño");
            }
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().accion() == Accion.ATURDIDA, "no quedó vulnerable")).thenExecute(() -> {
            desde[0] = pelea[0].jefa().estado().inicio();
            antes[0] = pelea[0].jefa().getHealth();
            pelea[0].jefa().invulnerableTime = 0;
            pelea[0].jefa().hurt(golpe, 30);
            ayuda.assertTrue(Math.abs(antes[0] - pelea[0].jefa().getHealth() - 10) < 0.5, "vulnerable, el golpe quitó " + (antes[0] - pelea[0].jefa().getHealth()));
        }).thenWaitUntil(() -> {
            todos.forEach(p -> p.setHealth(20));
            ayuda.assertTrue(pelea[0].jefa().estado().accion().ataca(), "todavía no ataca");
        }).thenExecute(() -> {
            ayuda.assertTrue(pelea[0].jefa().estado().inicio() - desde[0] >= 60, "volvió a atacar a los " + (pelea[0].jefa().estado().inicio() - desde[0]) + " ticks");
        }).thenIdle(60).thenExecute(() -> {
            ayuda.assertTrue(cerca(pelea[0], SerafinLunar.class).isEmpty() && pelea[0].jefa().estado().accion() != Accion.SERAFINES, "los llamó otra vez");
            sinRastro(ayuda, pelea[0], piso);
            pelea[0].terminar();
            sacar(ayuda, todos.toArray(ServerPlayer[]::new));
            piso(ayuda, false);
        }).thenSucceed();
    }

    /** Cinco personas: cuatro copias, que no pegan hasta salir, no dejan nada, se van a los 25 segundos y no se juntan con los serafines. */
    @GameTest(template = "vacio", batch = "aelyra_reflejos", timeoutTicks = 30_000)
    public static void losReflejosSonSoloAgua(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var piso = piso(ayuda, true);
        var centro = Vec3.atBottomCenterOf(piso);
        var todos = new ArrayList<ServerPlayer>();
        for (int n = 0; n < 5; n++) {
            var persona = persona(ayuda, centro.add(9 * Math.sin(n * 1.2566), 0, 9 * Math.cos(n * 1.2566)));
            persona.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_SWORD));
            todos.add(persona);
        }
        var pelea = new Encuentro[1];
        long[] sale = {0};
        int[] golpes = {0};
        Vec3[] va = {null};
        double[] corre = {0};
        var golpe = mundo.damageSources().playerAttack(todos.getFirst());
        ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(todos.stream().allMatch(p -> p.tickCount > 70), "todavía no llegan")).thenExecute(() -> {
            medida(ayuda, "con cinco personas y sin pelea");
            pelea[0] = Encuentro.empezar(mundo, centro);
            ayuda.assertTrue(pelea[0] != null, "no apareció");
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tickCount > 3, "no avanza")).thenExecute(() -> pelea[0].fase(1))
            .thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().accion() != Accion.CAMBIO_FASE, "sigue cambiando")).thenExecute(() -> {
            pelea[0].atacar(Accion.REFLEJO_LUNAR);
            sale[0] = pelea[0].jefa().estado().inicio();
            var copias = cerca(pelea[0], ReflejoLunar.class);
            ayuda.assertTrue(copias.size() == Reflejo.MAXIMO, "son " + copias.size() + " charcos");
            ayuda.assertTrue(copias.stream().map(ReflejoLunar::dueno).distinct().count() == Reflejo.MAXIMO, "hay dos copias de la misma persona");
            for (var copia : copias) {
                var dueno = mundo.getPlayerByUUID(copia.dueno());
                ayuda.assertTrue(Math.abs(copia.position().distanceTo(dueno.position()) - Reflejo.LEJOS) < 0.3, "el charco salió a " + copia.position().distanceTo(dueno.position()));
                ayuda.assertTrue(copia.getMaxHealth() == 20 && copia.getMainHandItem().isEmpty() && copia.getArmorValue() == 0, "copió algo más que el aspecto");
                ayuda.assertTrue(!copia.getType().canSerialize(), "se guardaría en el mundo");
            }
        }).thenExecuteFor(Reflejo.CHARCO + Reflejo.SURGE - 2, () -> {
            for (var copia : cerca(pelea[0], ReflejoLunar.class)) {
                ayuda.assertTrue(!copia.hurt(golpe, 5) && copia.getHealth() == 20, "le pegaron antes de salir");
                ayuda.assertTrue(copia.momento() == Reflejo.Momento.CHARCO || copia.momento() == Reflejo.Momento.SURGE, "salió antes de tiempo");
            }
            for (var persona : todos) {
                ayuda.assertTrue(persona.getHealth() == 20, "alguien recibió un golpe mientras salían");
            }
        }).thenWaitUntil(() -> ayuda.assertTrue(cerca(pelea[0], ReflejoLunar.class).stream().allMatch(c -> c.momento() != Reflejo.Momento.SURGE), "siguen saliendo")).thenExecute(() -> {
            // Una persona se va lejos: su copia la persigue, más lento que caminando.
            var copia = cerca(pelea[0], ReflejoLunar.class).getFirst();
            var dueno = (ServerPlayer) mundo.getPlayerByUUID(copia.dueno());
            var lejos = copia.position().x > centro.x ? centro.add(-18, 0, 0) : centro.add(18, 0, 0);
            dueno.teleportTo(mundo, lejos.x, lejos.y, lejos.z, 0, 0);
        }).thenIdle(8).thenExecute(() -> va[0] = cerca(pelea[0], ReflejoLunar.class).stream().max(java.util.Comparator.comparingDouble(c -> c.distanceTo(mundo.getPlayerByUUID(c.dueno())))).orElseThrow().position()).thenIdle(20).thenExecute(() -> {
            corre[0] = cerca(pelea[0], ReflejoLunar.class).stream().mapToDouble(c -> c.position().distanceTo(va[0]) / 20).filter(v -> v > 0.1 && v < 0.4).min().orElse(0);
            ayuda.assertTrue(corre[0] > 0.12 && corre[0] < 0.216, "corre a " + corre[0] + " bloques por tick");
        }).thenWaitUntil(() -> {
            for (var persona : todos) {
                if (persona.getHealth() < 20 && persona.getLastDamageSource() != null && persona.getLastDamageSource().getEntity() instanceof ReflejoLunar) golpes[0]++;
                persona.setHealth(20);
                persona.invulnerableTime = 0;
            }
            ayuda.assertTrue(golpes[0] >= 3, "van " + golpes[0] + " golpes");
        }).thenExecute(() -> {
            medida(ayuda, "con cinco personas, Aelyra y sus cuatro reflejos");
            var copia = cerca(pelea[0], ReflejoLunar.class).getFirst();
            copia.invulnerableTime = 0;
            ayuda.assertTrue(copia.hurt(golpe, 19) && copia.isAlive(), "no tenía 20 de vida");
            copia.invulnerableTime = 0;
            copia.hurt(golpe, 2);
            ayuda.assertTrue(!copia.isAlive(), "no cayó con 21 de daño");
        }).thenWaitUntil(() -> {
            todos.forEach(p -> p.setHealth(20));
            ayuda.assertTrue(cerca(pelea[0], ReflejoLunar.class).isEmpty(), "siguen ahí");
        }).thenExecute(() -> {
            long vivieron = mundo.getGameTime() - sale[0];
            int debe = Reflejo.CHARCO + Reflejo.SURGE + Reflejo.VIVE + Reflejo.DESHACE;
            // El que está a medio golpe lo termina antes de deshacerse.
            ayuda.assertTrue(vivieron >= debe - 2 && vivieron <= debe + Reflejo.LEVANTA + Reflejo.BAJA + 6, "se fueron a los " + vivieron + " ticks y debían ser " + debe);
            sinRastro(ayuda, pelea[0], piso);
            // Al llamar a los serafines, las copias que queden se deshacen antes de que lleguen.
            pelea[0].atacar(Accion.REFLEJO_LUNAR);
        }).thenIdle(70).thenExecute(() -> {
            ayuda.assertTrue(!cerca(pelea[0], ReflejoLunar.class).isEmpty(), "no salieron de nuevo");
            pelea[0].atacar(Accion.SERAFINES);
        }).thenWaitUntil(() -> {
            todos.forEach(p -> p.setHealth(20));
            boolean juntos = !cerca(pelea[0], SerafinLunar.class).isEmpty() && !cerca(pelea[0], ReflejoLunar.class).isEmpty();
            ayuda.assertTrue(!juntos, "coinciden serafines y reflejos");
            ayuda.assertTrue(cerca(pelea[0], SerafinLunar.class).size() == Serafines.MAXIMO, "todavía no llegan los cinco");
        }).thenExecuteFor(100, () -> todos.forEach(p -> p.setHealth(20))).thenExecute(() -> {
            medida(ayuda, "con cinco personas, Aelyra y sus cinco serafines");
            // Se acaba la pelea y no queda nadie.
            pelea[0].terminar();
            ayuda.assertTrue(cerca(pelea[0], SerafinLunar.class).isEmpty() && cerca(pelea[0], ReflejoLunar.class).isEmpty(), "quedaron sueltos");
            sacar(ayuda, todos.toArray(ServerPlayer[]::new));
            piso(ayuda, false);
        }).thenSucceed();
    }

    /** Lo que dijo cada vez, con el tick en que sonó. Lo oye el servidor, antes de mandarlo a cada persona. */
    private record Dicho(moonlight.cielo.celestial.Frase frase, long cuando) {}

    private static final class Oido {
        final List<Dicho> dichos = new ArrayList<>();

        @net.neoforged.bus.api.SubscribeEvent
        public void suena(net.neoforged.neoforge.event.PlayLevelSoundEvent.AtEntity evento) {
            if (evento.getLevel().isClientSide || evento.getSound() == null) return;
            var frase = moonlight.cielo.celestial.Frase.de(evento.getSound().value().getLocation());
            if (frase == null) return;
            dichos.add(new Dicho(frase, evento.getLevel().getGameTime()));
            if (evento.getSource() != net.minecraft.sounds.SoundSource.VOICE) throw new IllegalStateException("no va por el volumen de las voces");
        }

        long veces(moonlight.cielo.celestial.Frase cual) {
            return dichos.stream().filter(d -> d.frase == cual).count();
        }

        /** Que ninguna haya empezado antes de que se entendiera la anterior, y que las reservadas no suenen. */
        String mal(boolean seCortan) {
            for (int n = 0; n < dichos.size(); n++) {
                if (dichos.get(n).frase.reservada) return "dijo una reservada: " + dichos.get(n);
                if (!seCortan && n > 0 && dichos.get(n).cuando < dichos.get(n - 1).cuando + dichos.get(n - 1).frase.habla) return "se encimaron " + dichos.get(n - 1) + " y " + dichos.get(n);
            }
            return null;
        }
    }

    @GameTest(template = "vacio", batch = "aelyra_voces", timeoutTicks = 30_000)
    public static void aelyraDiceCadaFraseUnaVez(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var centro = Vec3.atBottomCenterOf(piso(ayuda, true));
        var todos = new ArrayList<>(List.of(persona(ayuda, centro.add(0, 0, 12)), persona(ayuda, centro.add(10, 0, 0)), persona(ayuda, centro.add(-10, 0, 0))));
        var pelea = new Encuentro[1];
        var oido = new Oido();
        long[] antes = new long[1];
        Runnable aguantan = () -> todos.forEach(p -> p.setHealth(20));
        ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(todos.stream().allMatch(p -> p.tickCount > 70), "todavía no llegan")).thenExecute(() -> {
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(oido);
            pelea[0] = Encuentro.empezar(mundo, centro);
            ayuda.assertTrue(pelea[0] != null, "no apareció");
        }).thenExecuteFor(45, aguantan).thenExecute(() -> {
            ayuda.assertTrue(oido.veces(moonlight.cielo.celestial.Frase.DESAFIO) == 1 && oido.dichos.size() == 1, "al empezar dijo " + oido.dichos);
            // Alguien se va y vuelve: no la oye de nuevo.
            var vuelve = todos.removeLast();
            sacar(ayuda, vuelve);
            todos.add(persona(ayuda, centro.add(-10, 0, 0)));
            pelea[0].fase(1);
        }).thenExecuteFor(50, aguantan).thenExecute(() -> {
            ayuda.assertTrue(oido.dichos.size() == 1, "después de una reconexión y un cambio de fase dijo " + oido.dichos);
            pelea[0].atacar(Accion.REFLEJO_LUNAR);
        }).thenExecuteFor(70, aguantan).thenExecute(() -> {
            // Tres personas, tres copias, una sola frase.
            ayuda.assertTrue(cerca(pelea[0], ReflejoLunar.class).size() == 3, "salieron " + cerca(pelea[0], ReflejoLunar.class).size() + " copias");
            ayuda.assertTrue(oido.veces(moonlight.cielo.celestial.Frase.REFLEJO) == 1, "con el reflejo dijo " + oido.dichos);
            pelea[0].atacar(Accion.SERAFINES);
        }).thenExecuteFor(60, aguantan).thenExecute(() -> {
            ayuda.assertTrue(oido.veces(moonlight.cielo.celestial.Frase.SERAFINES) == 1, "con los serafines dijo " + oido.dichos);
            pelea[0].fase(2);
            antes[0] = mundo.getGameTime();
        }).thenExecuteFor(75, aguantan).thenExecute(() -> {
            ayuda.assertTrue(oido.veces(moonlight.cielo.celestial.Frase.JUICIO) == 1, "al pasar a la III dijo " + oido.dichos);
            long dijo = oido.dichos.getLast().cuando - antes[0];
            ayuda.assertTrue(dijo >= 2 && dijo <= 6, "la dijo a los " + dijo + " ticks");
            pelea[0].fase(3);
        }).thenExecuteFor(75, aguantan).thenExecute(() -> {
            ayuda.assertTrue(oido.mal(true) == null && oido.dichos.size() == 4, oido.mal(true) + " " + oido.dichos);
            // La corta a mitad de una frase: no queda nada pendiente para después.
            pelea[0].fase(2);
        }).thenIdle(1).thenExecute(() -> {
            pelea[0].terminar();
            antes[0] = oido.dichos.size();
        }).thenIdle(30).thenExecute(() -> {
            ayuda.assertTrue(oido.dichos.size() == antes[0], "siguió hablando después de terminar: " + oido.dichos);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(oido);
            sacar(ayuda, todos.toArray(ServerPlayer[]::new));
            piso(ayuda, false);
        }).thenSucceed();
    }

    @GameTest(template = "vacio")
    public static void lasZonasDeAelyraViajanEnteras(GameTestHelper ayuda) {
        var zonas = new ArrayList<Zona>();
        for (int n = 0; n < Zona.MAXIMO; n++) zonas.add(n % 2 == 0 ? Zona.circulo(300 + n, Accion.LLUVIA_LUNAR, -2048.25 + n, 180, 7.5, Lluvia.RADIO, 123_456_789_012L, 26, 2)
            : Zona.pasillo(300 + n, Accion.GRAVEDAD, n, -3, 0.1, -91.5, 1.5, 14, 123_456_789_012L, 22, 4));
        var paquete = new RegistryFriendlyByteBuf(Unpooled.buffer(), ayuda.getLevel().registryAccess(), net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        ZonasCelestiales.CODEC.encode(paquete, new ZonasCelestiales(zonas));
        int pesa = paquete.readableBytes();
        ayuda.assertTrue(ZonasCelestiales.CODEC.decode(paquete).todas().equals(zonas) && paquete.readableBytes() == 0, "no llegaron iguales");
        ayuda.assertTrue(pesa < 1400, "pesan " + pesa + " bytes");
        ayuda.succeed();
    }

    @GameTest(template = "vacio")
    public static void elEstadoDeAelyraViajaEntero(GameTestHelper ayuda) {
        var estado = new EstadoCelestial(300, 3, Accion.TAJO_CRECIENTE, 123_456_789_012L, new Vec3(-2048.25, 180, 7.5), -91.5F, -77, List.of(4, 900));
        var paquete = new RegistryFriendlyByteBuf(Unpooled.buffer(), ayuda.getLevel().registryAccess(), net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        EstadoCelestial.CODEC.encode(paquete, estado);
        int pesa = paquete.readableBytes();
        ayuda.assertTrue(EstadoCelestial.CODEC.decode(paquete).equals(estado) && paquete.readableBytes() == 0, "no llegó igual");
        ayuda.assertTrue(pesa < 60, "pesa " + pesa + " bytes");
        ayuda.succeed();
    }
}
