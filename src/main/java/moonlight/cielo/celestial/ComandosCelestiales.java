package moonlight.cielo.celestial;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.mar.Mar;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** `/moonlight aelyra`: para probar la pelea. Solo administradores. */
public final class ComandosCelestiales {
    private ComandosCelestiales() {}

    public static LiteralArgumentBuilder<CommandSourceStack> rama() {
        return Commands.literal("aelyra").requires(quien -> quien.hasPermission(2))
            .then(Commands.literal("probar").executes(contexto -> probar(contexto, List.of(contexto.getSource().getPlayerOrException())))
                .then(Commands.argument("jugadores", EntityArgument.players()).executes(contexto -> probar(contexto, EntityArgument.getPlayers(contexto, "jugadores")))))
            .then(Commands.literal("aqui").executes(contexto -> {
                var jugador = contexto.getSource().getPlayerOrException();
                if (Encuentro.actual() != null) return falla(contexto, "aelyra_ya_esta");
                var donde = Encuentro.lugar(jugador);
                if (donde == null || Encuentro.empezar(jugador.serverLevel(), donde) == null) return falla(contexto, "aelyra_no_cabe");
                return 1;
            }))
            .then(ataques())
            .then(Commands.literal("fase").then(Commands.argument("cual", IntegerArgumentType.integer(1, 4)).executes(contexto ->
                con(contexto, pelea -> pelea.fase(IntegerArgumentType.getInteger(contexto, "cual") - 1)))))
            .then(Commands.literal("vida").then(Commands.argument("puntos", FloatArgumentType.floatArg(1, 100_000)).executes(contexto ->
                con(contexto, pelea -> pelea.vida(FloatArgumentType.getFloat(contexto, "puntos"))))))
            .then(Commands.literal("reliquias").executes(contexto -> Reliquias.dar(contexto.getSource().getPlayerOrException())))
            .then(Commands.literal("desenlace").executes(contexto -> {
                var jugador = contexto.getSource().getPlayerOrException();
                if (Encuentro.actual() != null) return falla(contexto, "aelyra_ya_esta");
                if (jugador.level().dimension() != Santuario.LLAVE) return falla(contexto, "aelyra_no_santuario");
                return ReyEspectral.traer(jugador.serverLevel(), Santuario.centro(), UltimaEscena.Acto.PROMESA, jugador.getUUID()) == null ? 0 : 1;
            }))
            .then(Commands.literal("fin").executes(contexto -> con(contexto, Encuentro::terminar)));
    }

    /** Uno por ataque. Los de la fase II sirven en cualquiera, pero solo tienen su animación en la suya. */
    private static LiteralArgumentBuilder<CommandSourceStack> ataques() {
        var rama = Commands.literal("ataque");
        var todos = new java.util.TreeMap<>(Map.of("tajo", Accion.TAJO_CRECIENTE, "lluvia", Accion.LLUVIA_LUNAR, "gravedad", Accion.GRAVEDAD, "plumas", Accion.PLUMAS, "danza", Accion.DANZA,
            "meteoritos", Accion.METEORITOS, "serafines", Accion.SERAFINES, "reflejo", Accion.REFLEJO_LUNAR));
        todos.putAll(Map.of("juicio", Accion.JUICIO, "prision", Accion.PRISION, "orbitas", Accion.ORBITAS));
        // Los momentos de la fase IV: solo en el santuario, y con ella ya en esa fase.
        for (var momento : Map.of("sellos", Accion.SELLOS, "supernova", Accion.SUPERNOVA, "cierre", Accion.RECONOCIMIENTO, "agotada", Accion.AGOTADA).entrySet())
            rama.then(Commands.literal(momento.getKey()).executes(contexto -> {
                var pelea = Encuentro.actual();
                if (pelea == null || pelea.jefa().ultima == null) return falla(contexto, "aelyra_no_fase4");
                pelea.ayudada = true;
                pelea.jefa().ultima.saltar(momento.getValue());
                return 1;
            }));
        todos.forEach((nombre, accion) ->
            rama.then(Commands.literal(nombre).executes(contexto -> con(contexto, pelea -> pelea.atacar(accion)))));
        return rama;
    }

    private static int probar(CommandContext<CommandSourceStack> contexto, Collection<ServerPlayer> personas) {
        var mar = contexto.getSource().getServer().getLevel(Mar.LLAVE);
        if (Encuentro.actual() != null) return falla(contexto, "aelyra_ya_esta");
        if (mar == null || Encuentro.enArena(mar, ArenaTemporal.LUGAR, personas) == null) return falla(contexto, "aelyra_arena_ocupada");
        return personas.size();
    }

    private static int con(CommandContext<CommandSourceStack> contexto, Consumer<Encuentro> hacer) {
        var pelea = Encuentro.actual();
        if (pelea == null) return falla(contexto, "aelyra_no_esta");
        pelea.ayudada = true;
        hacer.accept(pelea);
        return 1;
    }

    private static int falla(CommandContext<CommandSourceStack> contexto, String clave) {
        contexto.getSource().sendFailure(Component.translatable("mensaje.moonlight_cielo." + clave));
        return 0;
    }
}
