package moonlight.cielo;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import moonlight.cielo.logica.Ciclo;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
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
            .then(Commands.literal("hilo")
                .then(Commands.literal("aceptar").executes(c -> HiloRojo.aceptar(c.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("cortar").executes(c -> HiloRojo.cortar(c.getSource().getPlayerOrException()) ? 1 : 0))));
    }
}
