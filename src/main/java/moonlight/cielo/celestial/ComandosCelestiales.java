package moonlight.cielo.celestial;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.function.Consumer;
import moonlight.cielo.logica.celestial.Accion;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** `/moonlight aelyra`: para probar la pelea. Solo administradores. */
public final class ComandosCelestiales {
    private ComandosCelestiales() {}

    public static LiteralArgumentBuilder<CommandSourceStack> rama() {
        return Commands.literal("aelyra").requires(quien -> quien.hasPermission(2))
            .then(Commands.literal("probar").executes(contexto -> {
                var jugador = contexto.getSource().getPlayerOrException();
                if (Encuentro.actual() != null) return falla(contexto, "aelyra_ya_esta");
                var donde = Encuentro.lugar(jugador);
                if (donde == null || Encuentro.empezar(jugador.serverLevel(), donde) == null) return falla(contexto, "aelyra_no_cabe");
                return 1;
            }))
            .then(Commands.literal("ataque")
                .then(Commands.literal("tajo").executes(contexto -> con(contexto, pelea -> pelea.atacar(Accion.TAJO_CRECIENTE)))))
            .then(Commands.literal("fase").then(Commands.argument("cual", IntegerArgumentType.integer(1, 4)).executes(contexto ->
                con(contexto, pelea -> pelea.fase(IntegerArgumentType.getInteger(contexto, "cual") - 1)))))
            .then(Commands.literal("vida").then(Commands.argument("puntos", FloatArgumentType.floatArg(1, 100_000)).executes(contexto ->
                con(contexto, pelea -> pelea.vida(FloatArgumentType.getFloat(contexto, "puntos"))))))
            .then(Commands.literal("fin").executes(contexto -> con(contexto, Encuentro::terminar)));
    }

    private static int con(CommandContext<CommandSourceStack> contexto, Consumer<Encuentro> hacer) {
        var pelea = Encuentro.actual();
        if (pelea == null) return falla(contexto, "aelyra_no_esta");
        hacer.accept(pelea);
        return 1;
    }

    private static int falla(CommandContext<CommandSourceStack> contexto, String clave) {
        contexto.getSource().sendFailure(Component.translatable("mensaje.moonlight_cielo." + clave));
        return 0;
    }
}
