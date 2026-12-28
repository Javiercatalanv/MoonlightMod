package moonlight.prueba;

import io.netty.buffer.Unpooled;
import java.util.List;
import moonlight.cielo.celestial.Celestial;
import moonlight.cielo.celestial.Encuentro;
import moonlight.cielo.celestial.EstadoCelestial;
import moonlight.cielo.logica.celestial.Accion;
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
            // 1200 de vida: 120 de daño son la décima parte.
            ayuda.assertTrue(jefa.hurt(mundo.damageSources().playerAttack(mira), 120) && Math.abs(jefa.getHealth() - 900) < 0.5, "con 120 quedó en " + jefa.getHealth());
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
