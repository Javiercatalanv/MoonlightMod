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
import moonlight.cielo.celestial.Frase;
import moonlight.cielo.celestial.MemoriaCelestial.Estado;
import moonlight.cielo.celestial.Ruinas;
import moonlight.cielo.celestial.Santuario;
import moonlight.cielo.libro.Libro;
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
    private final java.util.Map<UUID, EmbeddedChannel> canales = new java.util.HashMap<>();
    private float antes;
    private ServerPlayer ana, beto, caro;

    /** El número que se le mostró en el último mensaje de esa clase, o -1. */
    private int leido(ServerPlayer quien, String clave) {
        int numero = -1;
        for (var enviado : canales.get(quien.getUUID()).outboundMessages()) {
            if (enviado instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket chat
                && chat.content().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents texto
                && texto.getKey().equals("mensaje.moonlight_cielo." + clave)) numero = texto.getArgs().length == 0 ? 0 : ((Number) texto.getArgs()[0]).intValue();
        }
        return numero;
    }

    private record Dicha(Frase frase, long cuando) {}

    private static final java.util.List<Dicha> dichas = new java.util.ArrayList<>();

    @SubscribeEvent
    static void dice(net.neoforged.neoforge.event.PlayLevelSoundEvent.AtEntity evento) {
        if (!VA || evento.getLevel().isClientSide || evento.getSound() == null) return;
        var frase = Frase.de(evento.getSound().value().getLocation());
        if (frase != null) dichas.add(new Dicha(frase, evento.getLevel().getGameTime()));
    }

    /** Cuántas veces se le mandó esa frase desde que se conectó. */
    private long oyo(ServerPlayer quien, Frase frase) {
        return canales.get(quien.getUUID()).outboundMessages().stream().filter(enviado ->
            enviado instanceof net.minecraft.network.protocol.game.ClientboundSoundEntityPacket suena && Frase.de(suena.getSound().value().getLocation()) == frase).count();
    }

    /** Cuánto le quita a Aelyra un golpe de 60. */
    private float golpe() {
        var jefa = Encuentro.actual().jefa();
        jefa.invulnerableTime = 0;
        float vida = jefa.getHealth();
        jefa.hurt(santuario.damageSources().playerAttack(ana), 60);
        return vida - jefa.getHealth();
    }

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
        // Las sombras del Mar atacan a quien espera junto al altar.
        orden("gamerule doMobSpawning false");
        switch (String.valueOf(System.getenv("MOONLIGHT_VUELTA"))) {
            case "2" -> segunda();
            case "3" -> tercera();
            case "4" -> cuarta();
            case "5" -> alAzar();
            default -> primera();
        }
    }

    /** Lo que tardó cada tick, según lo que pasaba. Con el tiempo acelerado, de un tick al otro no hay espera. */
    private final java.util.Map<Estado, long[]> medidas = new java.util.EnumMap<>(Estado.class);
    private long tickDesde;

    private void medir() {
        long ahora = System.nanoTime(), tardo = (ahora - tickDesde) / 1000;
        if (tickDesde != 0) {
            var m = medidas.computeIfAbsent(Acceso.estado(servidor), k -> new long[3]);
            m[0]++;
            m[1] += tardo;
            m[2] = Math.max(m[2], tardo);
        }
        tickDesde = ahora;
    }

    private void decirMedidas() {
        medidas.forEach((estado, m) -> System.out.println("SANTUARIO medida: " + estado + ", " + m[0] + " ticks, promedio "
            + m[1] / m[0] + " us, el peor " + m[2] / 1000 + " ms"));
    }

    private void avanzar() {
        medir();
        if (azar != null) {
            unTickAlAzar();
            return;
        }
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
        canales.put(quien.getId(), new EmbeddedChannel(conexion));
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
            // Los altares de las versiones anteriores no tenían nada que dibujar.
            mar.removeBlockEntity(altar);
            tocar(ana, altar);
            que(es(Estado.ABRIENDO), "se está abriendo");
            que(ana.getMainHandItem().is(Celestial.CORONA.get()), "la corona no se gasta");
            tocar(beto, altar);
            que(!adentro(beto), "nadie entra mientras se arma");
            que(!beto.getData(Libro.SANTUARIO), "todavía no conoce el santuario");
        });
        paso("queda abierto y completo", () -> es(Estado.ABIERTO), () -> {
            que(mar.getBlockState(altar).getValue(AltarCelestialBloque.ABIERTO), "el altar se ve abierto");
            que(mar.getBlockEntity(altar) instanceof moonlight.cielo.celestial.VelaAltar, "un altar de antes también muestra el ritual");
            que(orden("moonlight santuario construir") == 0, "no le falta ni un bloque");
            ana.setGameMode(GameType.CREATIVE);
            ana.gameMode.destroyBlock(altar);
            ana.setGameMode(GameType.SURVIVAL);
            que(mar.getBlockState(altar).is(Celestial.ALTAR.get()), "el altar abierto no se rompe");
            entran(ana, beto, caro);
            que(beto.getData(Libro.SANTUARIO), "al entrar se abre el capítulo de las gemas");
        });
        despues("nadie puede modificarlo", 5, () -> {
            var piso = Santuario.CENTRO.below().east(8);
            ana.setGameMode(GameType.CREATIVE);
            llevar(ana, santuario, Vec3.atBottomCenterOf(piso.above(1).east()));
            ana.gameMode.destroyBlock(piso);
            var tenia = ana.getMainHandItem();
            for (var que : List.of(Items.STONE, Items.WATER_BUCKET, Items.FLINT_AND_STEEL, Items.END_CRYSTAL, Items.OAK_BOAT)) {
                enMano(ana, que);
                tocar(ana, piso);
                ana.gameMode.useItem(ana, santuario, ana.getMainHandItem(), InteractionHand.MAIN_HAND);
            }
            ana.getInventory().setItem(0, tenia);
            santuario.explode(null, piso.getX(), piso.getY() + 1.5, piso.getZ(), 6, Level.ExplosionInteraction.TNT);
            ana.setGameMode(GameType.SURVIVAL);
            que(orden("moonlight santuario construir") == 0, "sigue intacto");
            que(santuario.getEntitiesOfClass(net.minecraft.world.entity.vehicle.Boat.class, new AABB(Santuario.CENTRO).inflate(60)).isEmpty(), "no se ponen botes");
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
            que(beto.getData(Libro.SANTUARIO), "morir no cierra el capítulo");
            tocar(beto, altar);
            que(!adentro(beto), "quien cayó no vuelve a esta pelea");
            limpiarAltar();
        });
        paso("habla antes de su primer ataque", () -> Encuentro.actual().jefa().accion().ataca(), () -> {
            var ataca = Encuentro.actual().jefa().estado().inicio();
            que(dichas.size() == 2 && dichas.get(0).frase() == Frase.ALMA && dichas.get(1).frase() == Frase.DESAFIO, "se presenta: " + dichas);
            que(dichas.get(1).cuando() >= dichas.get(0).cuando() + Frase.ALMA.habla, "una frase después de la otra");
            que(dichas.get(1).cuando() + Frase.DESAFIO.habla <= ataca, "termina de hablar " + (ataca - dichas.get(1).cuando() - Frase.DESAFIO.habla) + " ticks antes de atacar");
            for (var quien : List.of(ana, caro)) que(oyo(quien, Frase.ALMA) == 1 && oyo(quien, Frase.DESAFIO) == 1, quien.getScoreboardName() + " la oyó una sola vez");
        });
        paso("alguien se desconecta y vuelve", () -> true, () -> {
            servidor.getPlayerList().remove(caro);
            caro = persona("Caro");
            caro.hasChangedDimension();
        });
        despues("sigue adentro", 30, () -> {
            for (var frase : Frase.values()) que(oyo(caro, frase) == 0, "al volver no oye otra vez " + frase);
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
            antes = golpe();
        });
        despues("sabe cuánto le queda", 5, () -> {
            que(Math.abs(Acceso.margen(beto.getUUID()) - 800) < 20, "le quedan " + Acceso.margen(beto.getUUID()) + " ticks");
            que(Math.abs(leido(beto, "santuario_margen") - 40) <= 1, "se le dijo " + leido(beto, "santuario_margen"));
        });
        despues("vuelve a los 35 segundos", 295, () -> {
            caro = persona("Caro");
            caro.hasChangedDimension();
        });
        despues("el margen no se renueva", 100, () -> {
            que(adentro(caro) && es(Estado.PELEA), "sigue en la pelea");
            que(Math.abs(Acceso.margen(caro.getUUID()) - 500) < 20, "adentro no corre: le quedan " + Acceso.margen(caro.getUUID()) + " ticks");
            que(Math.abs(leido(caro, "santuario_margen") - 25) <= 1, "se le dijo " + leido(caro, "santuario_margen"));
            servidor.getPlayerList().remove(caro);
        });
        despues("vuelve otra vez", 300, () -> {
            caro = persona("Caro");
            caro.hasChangedDimension();
        });
        despues("quedan los que sobraron", 20, () -> {
            que(adentro(caro) && Math.abs(Acceso.margen(caro.getUUID()) - 200) < 20, "le quedan " + Acceso.margen(caro.getUUID()) + " ticks");
            servidor.getPlayerList().remove(caro);
        });
        despues("la tercera vez se le acaba", 260, () -> {
            que(es(Estado.PELEA), "los demás siguen peleando");
            que(Acceso.margen(caro.getUUID()) == 0, "no le queda nada");
            que(Math.abs(golpe() - antes) < 0.01, "la vida de Aelyra no cambia porque alguien abandone");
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
            que(Acceso.margen(beto.getUUID()) == 1200 && Acceso.margen(caro.getUUID()) == 1200, "en un encuentro nuevo el margen vuelve a estar completo");
        });
        faseTres();
        despues("mueren todos", 80, () -> {
            var tridente = new net.minecraft.world.entity.projectile.ThrownTrident(santuario, ana, new ItemStack(Items.TRIDENT));
            tridente.setPos(8.5, Santuario.CENTRO.getY() + 0.5, 8.5);
            santuario.addFreshEntity(tridente);
            var jefa = Encuentro.actual().jefa();
            var bote = new net.minecraft.world.entity.vehicle.Boat(santuario, jefa.getX(), jefa.getY(), jefa.getZ());
            que(!jefa.startRiding(bote) && !jefa.isPassenger(), "no se la puede subir a un bote");
            for (var quien : List.of(ana, beto)) matar(quien);
        });
        paso("se pierde y se cierra", () -> es(Estado.DORMIDO), () -> {
            que(santuario.getEntitiesOfClass(Aelyra.class, new AABB(Santuario.CENTRO).inflate(80)).isEmpty(), "ella se fue");
            que(Acceso.victorias(servidor, ana.getUUID()) == 2, "no cuenta como victoria");
            que(santuario.getEntitiesOfClass(net.minecraft.world.entity.projectile.ThrownTrident.class, new AABB(Santuario.CENTRO).inflate(60)).isEmpty(), "el tridente no queda adentro");
            ana = renacer(ana);
            beto = renacer(beto);
        });
        paso("la corona y el tridente de quien perdió están en el altar", () -> enAltar(Celestial.CORONA.get(), ana) == 1
            && enAltar(Items.TRIDENT, ana) + enAltar(Items.TRIDENT, null) == 1, () -> {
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

    /** Dieciséis ataques seguidos de la fase III en la arena de verdad: cómo los reparte y qué queda después de cada uno. */
    private void faseTres() {
        var ataques = new java.util.ArrayList<moonlight.cielo.celestial.EstadoCelestial>();
        var azarFase = new java.util.Random(9);
        paso("pasa a la fase III", () -> Encuentro.actual().jefa().accion() != Accion.APARICION, () -> {
            for (var quien : List.of(ana, beto)) quien.setInvulnerable(true);
            que(orden("moonlight aelyra fase 3") == 1, "a la fase III");
        });
        paso("reparte los ataques de la fase III", () -> {
            var jefa = Encuentro.actual().jefa();
            var estado = jefa.estado();
            int t = (int) jefa.tiempo(0);
            var jaulas = santuario.getEntitiesOfClass(moonlight.cielo.celestial.CerrojoLunar.class, new AABB(Santuario.CENTRO).inflate(80));
            que(jaulas.isEmpty() || jefa.accion() == Accion.PRISION, "quedó una jaula en " + jefa.accion());
            if (estado.accion() == Accion.ORBITAS && t == Accion.ORBITAS.aviso + 1) que(jefa.position().subtract(Santuario.centro()).horizontalDistance() < 0.1, "no llegó al centro: " + jefa.position());
            if (estado.accion().ejecuta > 0 && (ataques.isEmpty() || ataques.getLast().serie() != estado.serie())) {
                if (moonlight.cielo.logica.celestial.Reparto.ESPECIALES.contains(estado.accion())) que(jefa.zonas().isEmpty(), "empezó " + estado.accion() + " con zonas en el piso");
                if (estado.accion() == Accion.PRISION) que(jaulas.size() == 1, "con dos personas puso " + jaulas.size() + " jaulas");
                ataques.add(estado);
                // Las personas se mueven por toda la arena, también junto a los pilares.
                for (var quien : List.of(ana, beto)) {
                    double r = 46 * Math.sqrt(azarFase.nextDouble()), a = azarFase.nextDouble() * 2 * Math.PI;
                    llevar(quien, santuario, Santuario.centro().add(Math.sin(a) * r, 0, Math.cos(a) * r));
                }
            }
            return ataques.size() >= 16;
        }, () -> {
            var reparto = moonlight.cielo.logica.celestial.Reparto.ESPECIALES;
            System.out.println("SANTUARIO fase III: " + ataques.stream().map(e -> e.accion() + "@" + (e.inicio() - ataques.getFirst().inicio())).toList());
            que(!reparto.contains(ataques.getFirst().accion()), "empezó por un especial");
            var ronda = new java.util.ArrayList<Accion>();
            var termino = new java.util.HashMap<Accion, Long>();
            int seguidos = 0;
            for (var uno : ataques) {
                if (!reparto.contains(uno.accion())) {
                    seguidos++;
                    continue;
                }
                que(seguidos > 0, "dos especiales seguidos");
                seguidos = 0;
                que(!ronda.contains(uno.accion()), "repitió " + uno.accion() + " antes de los tres");
                ronda.add(uno.accion());
                if (ronda.size() == 3) ronda.clear();
                que(!termino.containsKey(uno.accion()) || uno.inicio() - termino.get(uno.accion()) >= moonlight.cielo.logica.celestial.Reparto.VUELVE, uno.accion() + " volvió muy pronto");
                termino.put(uno.accion(), uno.inicio() + uno.accion().dura());
            }
            que(termino.size() == 3, "no usó los tres: " + termino.keySet());
            for (var quien : List.of(ana, beto)) quien.setInvulnerable(false);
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
            decirMedidas();
            System.out.println("SANTUARIO vuelta 2 completa");
            servidor.halt(false);
        });
    }

    /** El servidor se corta de golpe, sin guardar, justo cuando las cosas de alguien llegan al altar. */
    private void tercera() {
        paso("entran dos", () -> true, () -> {
            ana = persona("Ana");
            beto = persona("Beto");
            for (var quien : List.of(ana, beto)) {
                if (quien.isDeadOrDying()) quien = quien == ana ? (ana = renacer(ana)) : (beto = renacer(beto));
                alMar(quien);
            }
            enMano(ana, Celestial.CORONA.get());
            tocar(ana, altar);
        });
        paso("pelean", () -> es(Estado.ABIERTO), () -> {
            entran(ana, beto);
            tocar(ana, Santuario.altar());
            ana.setInvulnerable(true);
            beto.getInventory().clearContent();
            beto.getInventory().setItem(3, new ItemStack(Items.DIAMOND, 11));
            limpiarAltar();
            servidor.saveEverything(true, true, true);
            matar(beto);
        });
        paso("se corta de golpe", () -> enAltar(Items.DIAMOND, beto) == 11, () -> {
            System.out.println("SANTUARIO vuelta 3 completa");
            System.out.flush();
            Runtime.getRuntime().halt(1);
        });
    }

    private void cuarta() {
        paso("después del corte", () -> es(Estado.DORMIDO), () -> {
            mar.setChunkForced(altar.getX() >> 4, altar.getZ() >> 4, true);
            beto = persona("Beto");
        });
        paso("sus cosas vuelven a aparecer", () -> enAltar(Items.DIAMOND, beto) > 0, () -> {});
        despues("una sola vez", 100, () -> {
            que(enAltar(Items.DIAMOND, beto) == 11, "hay " + enAltar(Items.DIAMOND, beto) + " diamantes de 11");
            que(beto.getInventory().countItem(Items.DIAMOND) == 0, "y no los lleva también encima");
            que(santuario.getEntitiesOfClass(Aelyra.class, new AABB(Santuario.CENTRO).inflate(80)).isEmpty(), "ella no quedó guardada");
            limpiarAltar();
            mar.setChunkForced(altar.getX() >> 4, altar.getZ() >> 4, false);
            System.out.println("SANTUARIO vuelta 4 completa");
            servidor.halt(false);
        });
    }

    // ------------------------------------------------------------- al azar

    private static final int CUANTOS = 8, TICKS = 15_000;
    private static final Estado[] ESTADOS = Estado.values();
    private java.util.Random azar;
    private final ServerPlayer[] gente = new ServerPlayer[CUANTOS];
    private final int[] mal = new int[4];
    private final int[] visitas = new int[ESTADOS.length];
    private int llevo, invocadas, vencidas;

    /** Ocho personas haciendo cualquier cosa, en cualquier orden. Cada una lleva una estrella del Nether, que no se puede perder ni repetir. */
    private void alAzar() {
        long semilla = System.nanoTime();
        System.out.println("SANTUARIO semilla " + semilla);
        azar = new java.util.Random(semilla);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, true);
        for (int n = 0; n < CUANTOS; n++) {
            gente[n] = persona("Azar" + n);
            alMar(gente[n]);
            gente[n].getInventory().clearContent();
            enMano(gente[n], Celestial.CORONA.get());
            gente[n].getInventory().setItem(9, new ItemStack(Items.NETHER_STAR));
        }
    }

    private void unTickAlAzar() {
        try {
            if (llevo < TICKS) hacerAlgo();
            else if (llevo == TICKS) terminar();
            else if (llevo > TICKS + 200) contar();
            if (llevo++ < TICKS) revisar();
        } catch (Throwable problema) {
            System.out.println("SANTUARIO failed at: al azar, tick " + llevo + ": " + problema);
            problema.printStackTrace(System.out);
            azar = null;
            pasos.clear();
            servidor.halt(false);
        }
    }

    private void hacerAlgo() {
        if (llevo % 4 != 0) return;
        int n = azar.nextInt(CUANTOS);
        var quien = gente[n];
        int dado = azar.nextInt(100);
        if (quien == null) {
            if (dado < 25) gente[n] = persona("Azar" + n);
            return;
        }
        quien.hasChangedDimension();
        if (dado < 6) {
            servidor.getPlayerList().remove(quien);
            gente[n] = null;
        } else if (quien.isDeadOrDying()) {
            if (dado < 40) {
                gente[n] = renacer(quien);
                recoger(gente[n]);
            }
        } else if (adentro(quien)) {
            if (dado < 14) matar(quien);
            else if (dado < 18) alMar(quien);
            else if (dado < 24) llevar(quien, santuario, Santuario.centro().add(80, -20, 5));
            else if (dado < 60) tocar(quien, Santuario.altar());
        } else {
            if (dado < 10) matar(quien);
            else {
                if (quien.level() != mar || !quien.position().closerThan(Vec3.atCenterOf(altar), 8)) alMar(quien);
                recoger(quien);
                tocar(quien, altar);
            }
        }
        var pelea = Encuentro.actual();
        if (pelea != null && azar.nextInt(120) == 0) pelea.jefa().hurt(santuario.damageSources().genericKill(), Float.MAX_VALUE);
        if (azar.nextInt(700) == 0) orden("moonlight santuario cerrar");
    }

    /** Como si pasara por encima de lo suyo. Si murió afuera, sus cosas quedaron donde cayó. */
    private void recoger(ServerPlayer quien) {
        for (var mundo : List.of(mar, servidor.overworld())) for (var objeto : mundo.getEntitiesOfClass(ItemEntity.class, new AABB(altar).inflate(30))) {
            objeto.setNoPickUpDelay();
            objeto.playerTouch(quien);
        }
    }

    private void revisar() {
        var estado = Acceso.estado(servidor);
        visitas[estado.ordinal()]++;
        boolean pelea = Encuentro.actual() != null;
        if (pelea && mal[3] == 0) invocadas++;
        mal[3] = pelea ? 1 : 0;
        // Se da un par de ticks: esta revisión puede correr antes que las reglas.
        boolean sobra = false;
        for (var quien : santuario.players()) if (quien.isAlive() && estado == Estado.DORMIDO) sobra = true;
        mal[0] = sobra ? mal[0] + 1 : 0;
        mal[1] = (estado == Estado.PELEA) != pelea ? mal[1] + 1 : 0;
        boolean cae = false;
        for (var quien : santuario.players()) if (quien.isAlive() && quien.getY() < Santuario.CENTRO.getY() - 9) cae = true;
        mal[2] = cae ? mal[2] + 1 : 0;
        que(mal[0] < 4, "nadie queda adentro con el santuario dormido");
        que(mal[1] < 4, "la pelea y el estado dicen lo mismo, y dicen " + estado + " y " + pelea);
        que(mal[2] < 4, "nadie queda cayendo");
    }

    private void terminar() {
        orden("moonlight santuario cerrar");
        for (int n = 0; n < CUANTOS; n++) if (gente[n] == null) gente[n] = persona("Azar" + n);
    }

    private void contar() {
        int total = 0;
        for (var quien : gente) total += quien.isDeadOrDying() ? 0 : quien.getInventory().countItem(Items.NETHER_STAR);
        var donde = new StringBuilder();
        for (var mundo : servidor.getAllLevels()) for (var algo : mundo.getAllEntities()) {
            if (algo instanceof ItemEntity objeto && objeto.getItem().is(Items.NETHER_STAR)) {
                total += objeto.getItem().getCount();
                donde.append(' ').append(mundo.dimension().location()).append(objeto.blockPosition());
            }
        }
        for (var quien : gente) {
            vencidas = Math.max(vencidas, Acceso.victorias(servidor, quien.getUUID()));
            que(quien.level() != santuario || quien.isDeadOrDying(), quien.getScoreboardName() + " no quedó adentro");
        }
        System.out.println("SANTUARIO al azar: " + invocadas + " peleas, hasta " + vencidas + " victorias por persona, ticks por estado "
            + java.util.Arrays.toString(visitas) + ", en el suelo" + donde);
        que(total == CUANTOS, "hay " + total + " estrellas de " + CUANTOS);
        que(invocadas > 3 && vencidas > 0, "alcanzó a pasar de todo");
        decirMedidas();
        System.out.println("SANTUARIO vuelta 5 completa");
        azar = null;
        servidor.halt(false);
    }
}
