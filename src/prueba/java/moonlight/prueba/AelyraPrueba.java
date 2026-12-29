package moonlight.prueba;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.TreeSet;
import moonlight.cielo.celestial.Celestial;
import moonlight.cielo.celestial.Encuentro;
import moonlight.cielo.celestial.EstadoCelestial;
import moonlight.cielo.celestial.ZonasCelestiales;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Gravedad;
import moonlight.cielo.logica.celestial.Lluvia;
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
    private static BlockPos piso(GameTestHelper ayuda, boolean cargado) {
        var mundo = ayuda.getLevel();
        var centro = ayuda.absolutePos(BlockPos.ZERO).above(150);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) mundo.setChunkForced((centro.getX() >> 4) + x, (centro.getZ() >> 4) + z, cargado);
        if (cargado) for (var donde : BlockPos.betweenClosed(centro.offset(-20, -1, -20), centro.offset(20, -1, 20))) {
            mundo.setBlockAndUpdate(donde, Blocks.STONE.defaultBlockState());
        }
        return centro;
    }

    @SuppressWarnings("removal")
    private static ServerPlayer persona(GameTestHelper ayuda, Vec3 donde) {
        var persona = ayuda.makeMockServerPlayerInLevel();
        persona.setGameMode(GameType.SURVIVAL);
        persona.teleportTo(ayuda.getLevel(), donde.x, donde.y, donde.z, 0, 0);
        return persona;
    }

    private static void sacar(GameTestHelper ayuda, ServerPlayer... personas) {
        for (var persona : personas) ayuda.getLevel().getServer().getPlayerList().remove(persona);
    }

    private static Vec3 a(EstadoCelestial estado, double grados, double lejos) {
        double r = Math.toRadians(estado.rumbo() + grados);
        return estado.origen().add(-Math.sin(r) * lejos, 0, Math.cos(r) * lejos);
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
        var centro = casa.above(60);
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
        }).thenWaitUntil(() -> ayuda.assertTrue(pelea[0].jefa().tickCount > 3, "no avanza")).thenExecute(() -> {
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
