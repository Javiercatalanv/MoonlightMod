package moonlight.prueba;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayDeque;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.celestial.Acceso;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.celestial.AltarCelestialBloque;
import moonlight.cielo.celestial.Celestial;
import moonlight.cielo.celestial.Encuentro;
import moonlight.cielo.celestial.MemoriaCelestial.Estado;
import moonlight.cielo.celestial.Ruinas;
import moonlight.cielo.celestial.Santuario;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.mar.Mar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

/**
 * El santuario en un servidor de verdad, con personas de mentira que tocan los altares como lo haría cualquiera. La primera
 * vuelta corta el servidor a media pelea, y la segunda mira qué quedó. Lo corre herramientas/probar_santuario.sh.
 */
@EventBusSubscriber(modid = "moonlight_prueba")
public final class SantuarioPrueba {
    private static final boolean VA = System.getProperty("moonlight.santuario") != null;
    private static SantuarioPrueba actual;

    private record Paso(String que, BooleanSupplier cuando, Runnable hacer) {}

    private final MinecraftServer servidor;
    private final ServerLevel mar, santuario;
    private final ArrayDeque<Paso> pasos = new ArrayDeque<>();
    private ServerPlayer ana, beto, caro;
    private long desde = System.nanoTime();
    private int marca;
    /** El de las ruinas más cercanas a la llegada: el mismo en las dos vueltas. */
    private final BlockPos altar;

    @SubscribeEvent
    static void tick(ServerTickEvent.Post evento) {
        if (!VA) return;
        if (actual == null) {
            if (evento.getServer().getTickCount() < 40) return;
            actual = new SantuarioPrueba(evento.getServer());
        }
        actual.avanzar();
    }

    private SantuarioPrueba(MinecraftServer servidor) {
        this.servidor = servidor;
        mar = servidor.getLevel(Mar.LLAVE);
        santuario = servidor.getLevel(Santuario.LLAVE);
        que(santuario != null, "un mundo de antes tiene la dimensión nueva");
        altar = Ruinas.altarCercano(mar, BlockPos.ZERO);
        que(altar != null, "hay ruinas en el Mar de la Luna");
        System.out.println("SANTUARIO altar en " + altar);
        // El tiempo del juego corre tan rápido como pueda el servidor.
        orden("tick sprint 1000000");
        if ("2".equals(System.getenv("MOONLIGHT_VUELTA"))) segunda();
        else primera();
    }

    private void avanzar() {
        var paso = pasos.peek();
        if (paso == null) return;
        try {
            if (!paso.cuando.getAsBoolean()) {
                if (System.nanoTime() - desde > 90_000_000_000L) throw new AssertionError("nunca pasó: " + paso.que + " (" + Acceso.estado(servidor) + ", "
                    + servidor.getPlayerList().getPlayers().stream().map(p -> p.getScoreboardName() + " en " + p.level().dimension().location() + " " + p.position()
                        + (p.isAlive() ? "" : " muerto") + " " + p.getMainHandItem()).toList() + ")");
                return;
            }
            paso.hacer.run();
            System.out.println("SANTUARIO bien: " + paso.que);
            pasos.poll();
            desde = System.nanoTime();
        } catch (Throwable problema) {
            System.out.println("SANTUARIO failed at: " + paso.que + ": " + problema);
            problema.printStackTrace(System.out);
            pasos.clear();
            servidor.halt(false);
        }
    }

    private void paso(String que, BooleanSupplier cuando, Runnable hacer) {
        pasos.add(new Paso(que, cuando, hacer));
    }

    /** Espera tantos ticks y después mira. */
    private void despues(String que, int ticks, Runnable hacer) {
        paso("espera " + ticks, () -> true, () -> marca = servidor.getTickCount());
        paso(que, () -> servidor.getTickCount() - marca >= ticks, hacer);
    }

    private static void que(boolean cierto, String que) {
        if (!cierto) throw new AssertionError("no se cumple: " + que);
    }

    private boolean es(Estado cual) {
        return Acceso.estado(servidor) == cual;
    }

    private int orden(String cual) {
        try {
            return servidor.getCommands().getDispatcher().execute(cual, servidor.createCommandSourceStack());
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException problema) {
            throw new AssertionError(cual, problema);
        }
    }

    // ------------------------------------------------------------- las personas

    private ServerPlayer persona(String nombre) {
        var quien = new GameProfile(UUID.nameUUIDFromBytes(nombre.getBytes()), nombre);
        var datos = CommonListenerCookie.createInitial(quien, false);
        var persona = new ServerPlayer(servidor, servidor.overworld(), quien, datos.clientInformation());
        var conexion = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(conexion);
        NetworkRegistry.configureMockConnection(conexion);
        servidor.getPlayerList().placeNewPlayer(conexion, persona, datos);
        persona.setGameMode(GameType.SURVIVAL);
        return persona;
    }

    private void llevar(ServerPlayer quien, ServerLevel mundo, Vec3 donde) {
        quien.teleportTo(mundo, donde.x, donde.y, donde.z, 0, 0);
        quien.hasChangedDimension();
    }

    private void alMar(ServerPlayer quien) {
        llevar(quien, mar, Vec3.atBottomCenterOf(altar.south(2)));
    }

    private static void enMano(ServerPlayer quien, Item que) {
        quien.getInventory().selected = 0;
        quien.getInventory().setItem(0, new ItemStack(que));
    }

    private static void tocar(ServerPlayer quien, BlockPos donde) {
        quien.gameMode.useItemOn(quien, quien.level(), quien.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(donde).add(0, 0.5, 0), Direction.UP, donde, false));
        quien.hasChangedDimension();
    }

    private boolean adentro(ServerPlayer quien) {
        return quien.level() == santuario;
    }

    private void matar(ServerPlayer quien) {
        quien.hasChangedDimension();
        quien.hurt(quien.damageSources().genericKill(), Float.MAX_VALUE);
        que(quien.isDeadOrDying(), quien.getScoreboardName() + " murió");
    }

    private ServerPlayer renacer(ServerPlayer quien) {
        var nuevo = servidor.getPlayerList().respawn(quien, false, Entity.RemovalReason.KILLED);
        // Lo hace la conexión cuando es la persona quien aprieta «Reaparecer».
        nuevo.connection.player = nuevo;
        alMar(nuevo);
        return nuevo;
    }

    private int enAltar(Item que, ServerPlayer de) {
        int suma = 0;
        for (var objeto : mar.getEntitiesOfClass(ItemEntity.class, new AABB(altar).inflate(3))) {
            var datos = objeto.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            boolean suyo = de == null ? !datos.hasUUID("Owner") : datos.hasUUID("Owner") && datos.getUUID("Owner").equals(de.getUUID());
            if (objeto.getItem().is(que) && suyo) suma += objeto.getItem().getCount();
        }
        return suma;
    }

    private void limpiarAltar() {
        mar.getEntitiesOfClass(ItemEntity.class, new AABB(altar).inflate(3)).forEach(Entity::discard);
    }

    private void entran(ServerPlayer... quienes) {
        for (var quien : quienes) {
            tocar(quien, altar);
            que(adentro(quien), quien.getScoreboardName() + " entró");
        }
    }

    // ------------------------------------------------------------- las vueltas

    private void primera() {
        paso("prepara el altar", () -> true, () -> {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, true);
        });
        paso("las ruinas traen el altar", () -> mar.isLoaded(altar) && mar.isPositionEntityTicking(altar), () -> {
            que(mar.getBlockState(altar).is(Celestial.ALTAR.get()), "el altar está en su lugar");
            que(mar.getBlockState(altar).getDestroySpeed(mar, altar) < 0, "no se puede romper");
            int cofres = 0;
            for (var donde : BlockPos.betweenClosed(altar.offset(-8, -2, -8), altar.offset(8, 2, 8))) if (mar.getBlockState(donde).is(Blocks.CHEST)) cofres++;
            que(cofres == 1, "hay un cofre, y hay " + cofres);
            ana = persona("Ana");
            beto = persona("Beto");
            caro = persona("Caro");
            for (var quien : List.of(ana, beto, caro)) alMar(quien);
        });
        paso("el alma despierta la corona y no se gasta", () -> ana.tickCount > 5, () -> {
            enMano(ana, Celestial.CORONA_DORMIDA.get());
            tocar(ana, altar);
            que(ana.getMainHandItem().is(Celestial.CORONA_DORMIDA.get()), "sin alma sigue dormida");
            ana.getInventory().setItem(5, new ItemStack(Castillos.ALMA.get()));
            tocar(ana, altar);
            que(ana.getMainHandItem().is(Celestial.CORONA.get()), "con el alma despertó");
            que(ana.getInventory().getItem(5).is(Castillos.ALMA.get()), "el alma sigue ahí");
        });
        paso("fuera del Mar de la Luna no abre", () -> true, () -> {
            var otro = servidor.overworld().getSharedSpawnPos().above(20);
            servidor.overworld().setBlockAndUpdate(otro, Celestial.ALTAR.get().defaultBlockState());
            llevar(ana, servidor.overworld(), Vec3.atBottomCenterOf(otro.south(2)));
            tocar(ana, otro);
            que(es(Estado.DORMIDO), "no abrió");
            servidor.overworld().removeBlock(otro, false);
            alMar(ana);
        });
        paso("se abre con la corona", () -> true, () -> {
            tocar(ana, altar);
            que(es(Estado.ABRIENDO), "se está abriendo");
            que(ana.getMainHandItem().is(Celestial.CORONA.get()), "la corona no se gasta");
            tocar(beto, altar);
            que(!adentro(beto), "nadie entra mientras se arma");
        });
        paso("queda abierto y completo", () -> es(Estado.ABIERTO), () -> {
            que(mar.getBlockState(altar).getValue(AltarCelestialBloque.ABIERTO), "el altar se ve abierto");
            que(orden("moonlight santuario construir") == 0, "no le falta ni un bloque");
            ana.setGameMode(GameType.CREATIVE);
            ana.gameMode.destroyBlock(altar);
            ana.setGameMode(GameType.SURVIVAL);
            que(mar.getBlockState(altar).is(Celestial.ALTAR.get()), "el altar abierto no se rompe");
            entran(ana, beto, caro);
        });
        despues("nadie puede modificarlo", 5, () -> {
            var piso = Santuario.CENTRO.below().east(8);
            ana.setGameMode(GameType.CREATIVE);
            llevar(ana, santuario, Vec3.atBottomCenterOf(piso.above(1).east()));
            ana.gameMode.destroyBlock(piso);
            var tenia = ana.getMainHandItem();
            for (var que : List.of(Items.STONE, Items.WATER_BUCKET, Items.FLINT_AND_STEEL, Items.END_CRYSTAL)) {
                enMano(ana, que);
                tocar(ana, piso);
                ana.gameMode.useItem(ana, santuario, ana.getMainHandItem(), InteractionHand.MAIN_HAND);
            }
            ana.getInventory().setItem(0, tenia);
            ana.setGameMode(GameType.SURVIVAL);
            santuario.explode(null, piso.getX(), piso.getY() + 1.5, piso.getZ(), 6, Level.ExplosionInteraction.TNT);
            que(orden("moonlight santuario construir") == 0, "sigue intacto");
        });
        paso("quien se cae vuelve arriba", () -> true, () -> {
            for (var quien : List.of(ana, beto, caro)) quien.setHealth(20);
            llevar(beto, santuario, Santuario.centro().add(70, -30, 10));
        });
        paso("volvió sin daño", () -> beto.getY() >= Santuario.CENTRO.getY() - 0.1, () -> {
            que(adentro(beto) && Math.hypot(beto.getX() - 0.5, beto.getZ() - 0.5) < 50, "quedó en la plataforma, en " + beto.position());
            que(beto.getHealth() == 20, "sin daño");
        });
        paso("la corona invoca a Aelyra", () -> true, () -> {
            tocar(ana, Santuario.altar());
            que(es(Estado.PELEA) && Encuentro.actual() != null, "empezó la pelea");
            que(ana.getMainHandItem().is(Celestial.CORONA.get()), "la corona sigue");
            var jefa = Encuentro.actual().jefa();
            que(jefa.accion() == Accion.APARICION, "está apareciendo");
            que(!jefa.hurt(santuario.damageSources().playerAttack(ana), 50), "mientras aparece no se la hiere");
            tocar(ana, Santuario.altar());
            que(adentro(ana), "no hay salida durante la pelea");
            // Que el tajo no meta ruido en lo que sigue.
            for (var quien : List.of(ana, caro)) quien.setInvulnerable(true);
        });
        paso("aparece y sigue la pelea", () -> Encuentro.actual() != null && Encuentro.actual().jefa().accion() != Accion.APARICION, () -> {
            beto.getInventory().setItem(3, new ItemStack(Items.DIAMOND, 7));
            matar(beto);
            que(santuario.getEntitiesOfClass(ItemEntity.class, new AABB(beto.blockPosition()).inflate(8)).isEmpty(), "sus cosas no quedan adentro");
            que(es(Estado.PELEA), "la pelea sigue sin él");
        });
        paso("sus cosas llegan al altar", () -> enAltar(Items.DIAMOND, beto) == 7, () -> {
            beto = renacer(beto);
            tocar(beto, altar);
            que(!adentro(beto), "quien cayó no vuelve a esta pelea");
            limpiarAltar();
        });
        paso("alguien se desconecta y vuelve", () -> true, () -> {
            servidor.getPlayerList().remove(caro);
            caro = persona("Caro");
            caro.hasChangedDimension();
        });
        despues("sigue adentro", 30, () -> {
            que(adentro(caro) && es(Estado.PELEA), "volvió a la pelea");
            servidor.getPlayerList().remove(caro);
            matar(ana);
            ana = renacer(ana);
        });
        despues("se espera a quien se desconectó", 600, () -> {
            que(es(Estado.PELEA), "todavía no se pierde");
            caro = persona("Caro");
            caro.hasChangedDimension();
            limpiarAltar();
        });
        despues("la victoria cuenta para todos", 20, () ->
            Encuentro.actual().jefa().hurt(santuario.damageSources().genericKill(), Float.MAX_VALUE));
        paso("vence", () -> es(Estado.VICTORIA), () -> {
            for (var quien : List.of(ana, beto, caro)) que(Acceso.victorias(servidor, quien.getUUID()) == 1, "se le anotó a " + quien.getScoreboardName());
            que(Encuentro.actual() == null, "terminó la pelea");
            tocar(caro, Santuario.altar());
            que(caro.level() == mar && caro.position().closerThan(Vec3.atCenterOf(altar), 5), "volvió junto al altar");
        });
        paso("al salir todos, se cierra", () -> es(Estado.DORMIDO), () -> {
            que(!mar.getBlockState(altar).getValue(AltarCelestialBloque.ABIERTO), "el altar se apagó");
            enMano(ana, Celestial.CORONA.get());
            tocar(ana, altar);
            que(es(Estado.ABRIENDO), "la misma corona lo vuelve a abrir");
        });
        paso("si nadie entra", () -> es(Estado.ABIERTO), () -> {});
        paso("se cierra solo", () -> es(Estado.DORMIDO), () -> tocar(ana, altar));
        paso("abierto para probar el margen", () -> es(Estado.ABIERTO), () -> {
            entran(ana, beto, caro);
            tocar(ana, Santuario.altar());
            que(es(Estado.PELEA), "pelean los tres");
            ana.setInvulnerable(true);
            beto.setInvulnerable(true);
            alMar(beto);
            servidor.getPlayerList().remove(caro);
        });
        despues("quien se fue puede volver en el margen", 400, () -> {
            tocar(beto, altar);
            que(adentro(beto), "volvió a entrar");
        });
        despues("quien no vuelve en un minuto abandonó", 900, () -> {
            que(es(Estado.PELEA), "los demás siguen peleando");
            caro = persona("Caro");
        });
        paso("vuelve afuera", () -> caro.level() == mar, () -> {
            caro.hasChangedDimension();
            tocar(caro, altar);
            que(!adentro(caro), "no puede volver a entrar");
            servidor.getPlayerList().remove(beto);
        });
        despues("vencen mientras alguien está desconectado", 100, () ->
            Encuentro.actual().jefa().hurt(santuario.damageSources().genericKill(), Float.MAX_VALUE));
        paso("solo cuenta para quien se quedó", () -> es(Estado.VICTORIA), () -> {
            que(Acceso.victorias(servidor, ana.getUUID()) == 2, "a quien se quedó");
            que(Acceso.victorias(servidor, caro.getUUID()) == 1, "no a quien abandonó");
            que(Acceso.victorias(servidor, beto.getUUID()) == 1, "todavía no a quien está desconectado");
            tocar(ana, Santuario.altar());
        });
        paso("se cierra", () -> es(Estado.DORMIDO), () -> beto = persona("Beto"));
        paso("alcanzó a volver", () -> beto.level() == mar, () -> {
            que(Acceso.victorias(servidor, beto.getUUID()) == 2, "la victoria también es suya");
            beto.hasChangedDimension();
            for (var quien : List.of(ana, beto)) quien.setInvulnerable(false);
            tocar(ana, altar);
        });
        paso("otra vez abierto", () -> es(Estado.ABIERTO), () -> {
            entran(ana, beto);
            tocar(ana, Santuario.altar());
            que(es(Estado.PELEA), "otra pelea");
        });
        despues("mueren todos", 80, () -> {
            for (var quien : List.of(ana, beto)) matar(quien);
        });
        paso("se pierde y se cierra", () -> es(Estado.DORMIDO), () -> {
            que(santuario.getEntitiesOfClass(Aelyra.class, new AABB(Santuario.CENTRO).inflate(80)).isEmpty(), "ella se fue");
            que(Acceso.victorias(servidor, ana.getUUID()) == 2, "no cuenta como victoria");
            ana = renacer(ana);
            beto = renacer(beto);
        });
        paso("la corona de quien perdió está en el altar", () -> enAltar(Celestial.CORONA.get(), ana) == 1, () -> {
            limpiarAltar();
            enMano(ana, Celestial.CORONA.get());
            tocar(ana, altar);
        });
        paso("abre para el corte", () -> es(Estado.ABIERTO), () -> {
            entran(ana, beto);
            tocar(ana, Santuario.altar());
            que(es(Estado.PELEA), "pelean");
        });
        despues("se corta el servidor a media pelea", 80, () -> {
            var suelto = new ItemEntity(santuario, 5.5, Santuario.CENTRO.getY() + 0.5, 5.5, new ItemStack(Items.EMERALD, 5), 0, 0, 0);
            santuario.addFreshEntity(suelto);
            beto.getInventory().setItem(3, new ItemStack(Items.DIAMOND, 9));
            matar(beto);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, false);
            System.out.println("SANTUARIO vuelta 1 completa");
            servidor.halt(false);
        });
    }

    private void segunda() {
        paso("parte dormido", () -> true, () -> {
            que(es(Estado.DORMIDO) && Encuentro.actual() == null, "no quedó nada andando");
            que(!mar.getBlockState(altar).getValue(AltarCelestialBloque.ABIERTO), "el altar está apagado");
            ana = persona("Ana");
            beto = persona("Beto");
        });
        paso("quien estaba adentro volvió", () -> ana.level() == mar && ana.position().closerThan(Vec3.atCenterOf(altar), 5), () -> {
            que(ana.getInventory().getItem(0).is(Celestial.CORONA.get()), "con su corona");
            que(Acceso.victorias(servidor, ana.getUUID()) == 2, "la victoria anterior quedó guardada");
        });
        paso("lo que quedó adentro está en el altar", () -> enAltar(Items.DIAMOND, beto) == 9 && enAltar(Items.EMERALD, null) == 5, () -> {
            que(santuario.getEntitiesOfClass(Aelyra.class, new AABB(Santuario.CENTRO).inflate(80)).isEmpty(), "ella no quedó guardada");
            limpiarAltar();
            // Un santuario dañado se repara al abrirlo.
            santuario.setBlockAndUpdate(Santuario.CENTRO.below(), Blocks.AIR.defaultBlockState());
            santuario.setBlockAndUpdate(Santuario.CENTRO.above(4), Blocks.DIRT.defaultBlockState());
            tocar(ana, altar);
            que(es(Estado.ABRIENDO), "se abre de nuevo");
        });
        paso("quedó reparado", () -> es(Estado.ABIERTO), () -> {
            que(orden("moonlight santuario construir") == 0, "completo otra vez");
            que(orden("moonlight santuario obelisco 3 true") == 1 && Santuario.encendido(santuario, 2) && !Santuario.encendido(santuario, 0), "se enciende un obelisco");
            entran(ana);
            que(orden("moonlight santuario cerrar") == 1 && es(Estado.DORMIDO) && ana.level() == mar, "un administrador lo cierra y devuelve a la gente");
            System.out.println("SANTUARIO vuelta 2 completa");
            servidor.halt(false);
        });
    }
}
