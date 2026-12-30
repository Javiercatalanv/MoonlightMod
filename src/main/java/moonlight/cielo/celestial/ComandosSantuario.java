package moonlight.cielo.celestial;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/** `/moonlight santuario`: para administrar y probar. Solo operadores. */
public final class ComandosSantuario {
    private ComandosSantuario() {}

    public static LiteralArgumentBuilder<CommandSourceStack> rama() {
        return Commands.literal("santuario").requires(quien -> quien.hasPermission(2))
            .then(Commands.literal("estado").executes(contexto -> {
                var servidor = contexto.getSource().getServer();
                var memoria = MemoriaCelestial.de(servidor);
                contexto.getSource().sendSuccess(() -> Component.translatable("mensaje.moonlight_cielo.santuario_estado", memoria.estado.name(),
                    memoria.participantes.size(), memoria.caidos.size(), memoria.pendientes.size()), false);
                return memoria.estado.ordinal();
            }))
            // Como si se usara la corona en un altar puesto donde uno está.
            .then(Commands.literal("abrir").executes(contexto -> {
                var quien = contexto.getSource().getPlayerOrException();
                return responde(contexto, Acceso.abrir(quien.serverLevel(), quien.blockPosition(), quien), "santuario_abriendo");
            }))
            .then(Commands.literal("entrar").executes(contexto ->
                responde(contexto, Acceso.entrar(contexto.getSource().getPlayerOrException()) ? null : "santuario_no_abierto", null)))
            .then(Commands.literal("visita").executes(contexto -> responde(contexto, Visita.probar(contexto.getSource().getPlayerOrException()) ? null : "visita_no", "visita_si")))
            // El secreto del estanque sin tener que ir, y las recargas en cero. Solo para probar.
            .then(Commands.literal("juramento").executes(contexto -> {
                Juramento.probar(contexto.getSource().getPlayerOrException());
                return responde(contexto, null, "juramento_si");
            }))
            .then(Commands.literal("invocar").executes(contexto -> responde(contexto, Acceso.invocar(contexto.getSource().getServer()), null)))
            .then(Commands.literal("cerrar").executes(contexto -> {
                Acceso.cerrar(contexto.getSource().getServer());
                return responde(contexto, null, "santuario_cerrado");
            }))
            // A las ruinas más cercanas, para probar.
            .then(Commands.literal("altar").executes(contexto -> {
                var quien = contexto.getSource().getPlayerOrException();
                var mar = quien.getServer().getLevel(moonlight.cielo.mar.Mar.LLAVE);
                var altar = mar == null ? null : Ruinas.altarCercano(mar, quien.level() == mar ? quien.blockPosition() : net.minecraft.core.BlockPos.ZERO);
                if (altar == null) return responde(contexto, "santuario_sin_ruinas", null);
                quien.teleportTo(mar, altar.getX() + 0.5, altar.getY() - 1, altar.getZ() + 5.5, 180, 0);
                return 1;
            }))
            // Lo arma o repara de una vez, sin abrirlo.
            .then(Commands.literal("construir").executes(contexto -> {
                var mundo = Santuario.mundo(contexto.getSource().getServer());
                if (mundo == null) return responde(contexto, "santuario_no_existe", null);
                var obra = new Santuario.Obra(mundo);
                obra.terminar();
                contexto.getSource().sendSuccess(() -> Component.translatable("mensaje.moonlight_cielo.santuario_construido", obra.puestos()), true);
                return obra.puestos();
            }))
            // Para mirarlo sin abrirlo, en creativo o de espectador.
            .then(Commands.literal("ver").executes(contexto -> {
                var quien = contexto.getSource().getPlayerOrException();
                var mundo = Santuario.mundo(contexto.getSource().getServer());
                if (mundo == null) return responde(contexto, "santuario_no_existe", null);
                if (!quien.isCreative() && !quien.isSpectator()) return responde(contexto, "santuario_ver_creativo", null);
                var a = Santuario.llegada(0);
                quien.teleportTo(mundo, a.x, a.y, a.z, 180, 0);
                return 1;
            }))
            .then(Commands.literal("obelisco").then(Commands.argument("cual", IntegerArgumentType.integer(1, 4))
                .then(Commands.argument("encendido", BoolArgumentType.bool()).executes(contexto -> {
                    var mundo = Santuario.mundo(contexto.getSource().getServer());
                    if (mundo == null) return responde(contexto, "santuario_no_existe", null);
                    Santuario.encender(mundo, IntegerArgumentType.getInteger(contexto, "cual") - 1, BoolArgumentType.getBool(contexto, "encendido"));
                    return 1;
                }))))
            .then(Commands.literal("proteccion").then(Commands.argument("puesta", BoolArgumentType.bool()).executes(contexto -> {
                Proteccion.poner(BoolArgumentType.getBool(contexto, "puesta"));
                return responde(contexto, null, BoolArgumentType.getBool(contexto, "puesta") ? "santuario_protegido" : "santuario_desprotegido");
            })));
    }

    private static int responde(CommandContext<CommandSourceStack> contexto, String falla, String bien) {
        if (falla != null) {
            contexto.getSource().sendFailure(Component.translatable("mensaje.moonlight_cielo." + falla));
            return 0;
        }
        if (bien != null) contexto.getSource().sendSuccess(() -> Component.translatable("mensaje.moonlight_cielo." + bien), true);
        return 1;
    }
}
