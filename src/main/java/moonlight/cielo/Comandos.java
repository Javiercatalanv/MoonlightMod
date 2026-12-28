package moonlight.cielo;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.celestial.ComandosCelestiales;
import moonlight.cielo.celestial.ComandosSantuario;
import moonlight.cielo.logica.Ciclo;
import moonlight.cielo.mar.Eclipse;
import moonlight.cielo.mar.Islas;
import moonlight.cielo.mar.Mar;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** `/moonlight`: en qué noche va, y para administradores, cambiarla o dejar caer un fragmento. */
public final class Comandos {
    private Comandos() {}

    @SubscribeEvent
    static void registrar(RegisterCommandsEvent evento) {
        evento.getDispatcher().register(Commands.literal("moonlight")
            .executes(contexto -> {
                var servidor = contexto.getSource().getServer();
                long tiempo = servidor.overworld().getDayTime();
                var ciclo = Memoria.de(servidor).ciclo(tiempo);
                contexto.getSource().sendSuccess(() ->
                    Component.translatable("mensaje.moonlight_cielo.noche", ciclo.noche(tiempo), ciclo.largo()), false);
                return ciclo.noche(tiempo);
            })
            .then(Commands.literal("noche").requires(quien -> quien.hasPermission(2))
                .then(Commands.argument("numero", IntegerArgumentType.integer(1, 60)).executes(contexto -> {
                    var servidor = contexto.getSource().getServer();
                    long tiempo = servidor.overworld().getDayTime();
                    int noche = Math.min(IntegerArgumentType.getInteger(contexto, "numero"), Opciones.LARGO.get());
                    Memoria.de(servidor).empezar(Ciclo.inicioPara(tiempo, noche));
                    contexto.getSource().sendSuccess(() ->
                        Component.translatable("mensaje.moonlight_cielo.noche", noche, Opciones.LARGO.get()), true);
                    return noche;
                })))
            .then(Commands.literal("caida").requires(quien -> quien.hasPermission(2)).executes(contexto -> {
                var jugador = contexto.getSource().getPlayerOrException();
                Cometa.lanzar(contexto.getSource().getServer().overworld(), jugador);
                return 1;
            }))
            .then(Commands.literal("mar").requires(quien -> quien.hasPermission(2)).executes(contexto -> {
                var jugador = contexto.getSource().getPlayerOrException();
                var mar = contexto.getSource().getServer().getLevel(Mar.LLAVE);
                if (mar == null) return 0;
                if (jugador.level().dimension() == Level.OVERWORLD) jugador.setData(Registro.REGRESO, jugador.blockPosition());
                Islas.preparar(mar);
                jugador.teleportTo(mar, 0.5, 64.1, 5.5, 0, 0);
                return 1;
            }))
            .then(Commands.literal("eclipse").requires(quien -> quien.hasPermission(2)).executes(contexto -> {
                var mar = contexto.getSource().getServer().getLevel(Mar.LLAVE);
                if (mar == null) return 0;
                Islas.preparar(mar);
                return Eclipse.invocar(mar, Islas.ALTAR) ? 1 : 0;
            }).then(Commands.argument("fase", IntegerArgumentType.integer(1, 3)).executes(contexto -> {
                var mar = contexto.getSource().getServer().getLevel(Mar.LLAVE);
                if (mar == null) return 0;
                Islas.preparar(mar);
                boolean nuevo = Eclipse.invocar(mar, Islas.ALTAR);
                Eclipse.adelantar(mar, Islas.ALTAR, IntegerArgumentType.getInteger(contexto, "fase") - 1);
                return nuevo ? 1 : 0;
            })))
            .then(Commands.literal("castillo").requires(quien -> quien.hasPermission(2)).executes(contexto -> {
                var jugador = contexto.getSource().getPlayerOrException();
                var mar = contexto.getSource().getServer().getLevel(Mar.LLAVE);
                if (mar == null) return 0;
                if (jugador.level().dimension() == Level.OVERWORLD) jugador.setData(Registro.REGRESO, jugador.blockPosition());
                var desde = jugador.level() == mar ? jugador.blockPosition() : Islas.ALTAR;
                var castillo = Castillos.cercano(mar, desde);
                if (castillo == null) return 0;
                var entrada = castillo.lugar(0, 0, -14);
                jugador.teleportTo(mar, entrada.getX() + 0.5, entrada.getY(), entrada.getZ() + 0.5, castillo.haciaAdentro(), 0);
                return 1;
            }))
            .then(ComandosCelestiales.rama())
            .then(ComandosSantuario.rama())
            .then(Commands.literal("hilo")
                .then(Commands.literal("aceptar").executes(c -> HiloRojo.aceptar(c.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("cortar").executes(c -> HiloRojo.cortar(c.getSource().getPlayerOrException()) ? 1 : 0))));
    }
}
