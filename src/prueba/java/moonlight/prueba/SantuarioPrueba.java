package moonlight.prueba;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayDeque;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import moonlight.cielo.Cometa;
import moonlight.cielo.Tronos;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.celestial.Cosmeticos;
import moonlight.cielo.celestial.Visita;
import moonlight.cielo.logica.celestial.Recuerdos;
import moonlight.cielo.celestial.Acceso;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.celestial.AltarCelestialBloque;
import moonlight.cielo.celestial.Celestial;
import moonlight.cielo.celestial.Encuentro;
import moonlight.cielo.celestial.Frase;
import moonlight.cielo.celestial.MemoriaCelestial.Estado;
import moonlight.cielo.celestial.Recoleccion;
import moonlight.cielo.celestial.Reliquias;
import moonlight.cielo.celestial.ReyEspectral;
import moonlight.cielo.celestial.Ruinas;
import moonlight.cielo.celestial.Santuario;
import moonlight.cielo.celestial.UltimaEscena.Acto;
import moonlight.cielo.libro.Libro;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.PlanoSantuario;
import moonlight.cielo.logica.celestial.UltimaOrden;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.LivingEntity;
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
    private static final boolean VA = System.getProperty("moonlight.santuario") != null && System.getenv("MOONLIGHT_VESTIGIOS") == null;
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
            case "6" -> sexta();
            case "7" -> septima();
            case "8" -> octava();
            case "9" -> novena();
            case "10" -> decima();
            case "11" -> undecima();
            case "12" -> duodecima();
            case "13" -> decimotercera();
            case "14" -> dominios();
            case "15" -> recoleccion();
            case "16" -> recoleccionCortada();
            case "17" -> recoleccionSigue();
            case "18" -> recoleccionTermina();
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
        medirTramo();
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

    private long encendido;

    private int jefas() {
        return santuario.getEntities(Celestial.AELYRA.get(), ella -> !ella.isRemoved()).size();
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
            que(Tronos.de(santuario, Santuario.TRONO) == Tronos.Estado.CALMA, "sin victorias no hay llama");
            tocar(ana, Santuario.altar());
            encendido = santuario.getGameTime();
            tocar(ana, Santuario.altar());
            que(orden("moonlight santuario invocar") == 1 && jefas() == 0 && es(Estado.ABIERTO), "llamarla otra vez no cambia nada");
        });
        paso("el trono se enciende tres segundos, y aparece una sola", () -> {
            long va = santuario.getGameTime() - encendido;
            if (va < 60) que(jefas() == 0 && Encuentro.actual() == null && es(Estado.ABIERTO) && Tronos.despierta(santuario, Santuario.TRONO), "nadie aparece a los " + va);
            return va > 60;
        }, () -> {
            que(jefas() == 1 && Encuentro.actual().jefa().tickCount <= 2, "una, recién aparecida: " + jefas());
            que(es(Estado.PELEA) && Encuentro.actual() != null, "empezó la pelea");
            que(Tronos.de(santuario, Santuario.TRONO) == Tronos.Estado.OCUPADO, "el trono está ocupado");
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
        });
        paso("pelean los tres", () -> es(Estado.PELEA), () -> {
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
        });
        paso("otra pelea", () -> es(Estado.PELEA), () -> {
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
        });
        paso("pelean", () -> es(Estado.PELEA), () -> {});
        despues("se corta el servidor a media pelea", 80, () -> {
            var suelto = new ItemEntity(santuario, 5.5, Santuario.CENTRO.getY() + 0.5, 5.5, new ItemStack(Items.EMERALD, 5), 0, 0, 0);
            santuario.addFreshEntity(suelto);
            beto.getInventory().setItem(3, new ItemStack(Items.DIAMOND, 9));
            matar(beto);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, false);
            Cosmeticos.vestir(ana, new ItemStack(Reliquias.ALAS.get()));
            Cosmeticos.vestir(ana, new ItemStack(Reliquias.HALO.get()));
            Cosmeticos.vestir(ana, new ItemStack(Reliquias.CORONA.get()));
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
            var lleva = Cosmeticos.de(ana);
            que(lleva.alas().is(Reliquias.ALAS.get()) && lleva.halo().is(Reliquias.HALO.get()) && lleva.corona().is(Reliquias.CORONA.get()), "con sus alas, su halo y su corona puestos");
            ana.setData(Cosmeticos.LLEVA, Cosmeticos.NADA);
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
        });
        paso("aparece antes del corte", () -> es(Estado.PELEA), () -> {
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

    // ------------------------------------------------------------- la fase IV

    private ServerPlayer dina;
    private float vidaBeto, vidaCaro;
    private long inicioSellos;

    private Aelyra jefa() {
        return Encuentro.actual().jefa();
    }

    /** El rey, si está. Nunca puede haber dos. */
    private ReyEspectral rey() {
        var todos = santuario.getEntitiesOfClass(ReyEspectral.class, new AABB(Santuario.CENTRO).inflate(80));
        que(todos.size() < 2, "hay " + todos.size() + " reyes");
        return todos.isEmpty() ? null : todos.getFirst();
    }

    private boolean acto(Acto cual) {
        var rey = rey();
        return rey != null && rey.escena().acto() == cual;
    }

    private int rotos() {
        return UltimaOrden.rotos(rey().escena().rotos());
    }

    private int encendidos() {
        int van = 0;
        for (int n = 0; n < UltimaOrden.SELLOS; n++) if (Santuario.encendido(santuario, n)) van++;
        return van;
    }

    private static BlockPos sello(int cual, int cara) {
        var p = PlanoSantuario.sellos(cual).get(cara);
        return Santuario.CENTRO.offset(p[0], p[1], p[2]);
    }

    /** Se para frente a esa cara y la toca. */
    private void romper(ServerPlayer quien, int cual, int cara) {
        var o = PlanoSantuario.obelisco(cual);
        var p = PlanoSantuario.sellos(cual).get(cara);
        llevar(quien, santuario, Santuario.centro().add(o[0] + (p[0] - o[0]) * 2.6, 0, o[1] + (p[2] - o[1]) * 2.6));
        tocar(quien, sello(cual, cara));
    }

    private void golpear(ServerPlayer quien, BlockPos donde) {
        net.neoforged.neoforge.common.CommonHooks.onLeftClickBlock(quien, donde, Direction.SOUTH, net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK);
    }

    private void al(ServerPlayer quien, double x, double z) {
        llevar(quien, santuario, Santuario.centro().add(x, 0, z));
    }

    /** Con mucha vida, para poder contar cuánto se le quita. */
    private static void fuerte(ServerPlayer quien) {
        quien.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
        quien.setHealth(200);
        quien.setInvulnerable(false);
    }

    /** Cuántas veces se le mostró ese mensaje desde que se conectó. */
    private long vio(ServerPlayer quien, String clave) {
        return canales.get(quien.getUUID()).outboundMessages().stream().filter(enviado ->
            enviado instanceof net.minecraft.network.protocol.game.ClientboundSystemChatPacket chat
                && chat.content().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents texto
                && texto.getKey().equals("mensaje.moonlight_cielo." + clave)).count();
    }

    private long oyoEn(ServerPlayer quien, Frase frase) {
        return sono(quien, "aelyra_voz_" + frase.name().toLowerCase(java.util.Locale.ROOT));
    }

    /** Cuántas veces se le mandó ese sonido puesto en un lugar. */
    private long sono(ServerPlayer quien, String cual) {
        return canales.get(quien.getUUID()).outboundMessages().stream().filter(enviado ->
            enviado instanceof net.minecraft.network.protocol.game.ClientboundSoundPacket suena && suena.getSound().value().getLocation().getPath().equals(cual)).count();
    }

    private ServerPlayer volver(ServerPlayer quien) {
        servidor.getPlayerList().remove(quien);
        var nuevo = persona(quien.getScoreboardName());
        nuevo.hasChangedDimension();
        return nuevo;
    }

    private boolean logro(ServerPlayer quien, String cual) {
        var logro = servidor.getAdvancements().get(moonlight.cielo.MoonLightCielo.id(cual));
        que(logro != null, "existe el logro " + cual);
        return quien.getAdvancements().getOrStartProgress(logro).isDone();
    }

    private static int tiene(ServerPlayer quien, java.util.function.Supplier<? extends Item> que) {
        return quien.getInventory().countItem(que.get());
    }

    private void nadaQueda(String cuando) {
        que(rey() == null, "el rey sigue " + cuando);
        que(encendidos() == 0, "quedaron obeliscos encendidos " + cuando);
        que(santuario.getEntitiesOfClass(Aelyra.class, new AABB(Santuario.CENTRO).inflate(80)).isEmpty(), "ella sigue " + cuando);
        que(santuario.getEntitiesOfClass(moonlight.cielo.celestial.CerrojoLunar.class, new AABB(Santuario.CENTRO).inflate(80)).isEmpty(), "quedó una jaula " + cuando);
    }

    private void abrirCon(ServerPlayer quien) {
        if (quien.level() != mar) alMar(quien);
        // En la última casilla: en la primera puede estar el alma que acaba de ganar.
        quien.getInventory().selected = 8;
        quien.getInventory().setItem(8, new ItemStack(Celestial.CORONA.get()));
        tocar(quien, altar);
        que(es(Estado.ABRIENDO), "se abre");
    }

    /** La fase IV entera, sus fallas y lo que se gana. */
    private void sexta() {
        paso("prepara la fase IV", () -> true, () -> {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, true);
            orden("gamerule naturalRegeneration false");
            // En fácil o en difícil Minecraft cambia lo que quita un golpe.
            servidor.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            ana = persona("Uno");
            beto = persona("Dos");
            caro = persona("Tres");
            dina = persona("Mira");
            for (var quien : List.of(ana, beto, caro, dina)) {
                quien.getInventory().clearContent();
                alMar(quien);
            }
        });
        despues("la abren", 10, () -> abrirCon(ana));
        paso("entran tres", () -> es(Estado.ABIERTO), () -> {
            entran(ana, beto, caro);
            tocar(ana, Santuario.altar());
        });
        paso("pelean", () -> es(Estado.PELEA), () -> {
            for (var quien : List.of(ana, beto, caro)) quien.setInvulnerable(true);
        });
        for (var especial : moonlight.cielo.logica.celestial.Reparto.ESPECIALES) {
            var nombre = especial.name().toLowerCase(java.util.Locale.ROOT);
            paso("fase III, para " + nombre, () -> jefa().accion() != Accion.APARICION, () -> que(orden("moonlight aelyra fase 3") == 1, "a la III"));
            paso("empieza " + nombre, () -> jefa().fase() == 2 && jefa().accion() != Accion.CAMBIO_FASE, () -> que(orden("moonlight aelyra ataque " + nombre) == 1, "ataca"));
            paso("baja del 20 % en medio de " + nombre, () -> jefa().accion() == especial && jefa().tiempo(0) > especial.aviso + 20, () -> {
                if (especial == Accion.PRISION) que(!santuario.getEntitiesOfClass(moonlight.cielo.celestial.CerrojoLunar.class, new AABB(Santuario.CENTRO).inflate(80)).isEmpty(), "había jaulas");
                for (int n = 0; n < 4000 && jefa().getHealth() / jefa().getMaxHealth() > 0.2001F; n++) golpe();
                que(jefa().fase() == 2, "no se salta la transición");
            });
            paso("cambia de fase desde " + nombre, () -> jefa().accion() == Accion.CAMBIO_FASE, () -> {
                que(jefa().fase() == 3, "va a la IV");
                que(jefa().zonas().isEmpty(), "quedaron zonas");
            });
            paso("empieza el eclipse desde " + nombre, () -> jefa().accion() == Accion.ARISE, () -> {
                que(santuario.getEntitiesOfClass(moonlight.cielo.celestial.CerrojoLunar.class, new AABB(Santuario.CENTRO).inflate(80)).isEmpty(), "quedó una jaula");
                que(acto(Acto.ECLIPSE) && encendidos() == 0, "empieza el eclipse, con los obeliscos apagados");
                que(golpe() == 0, "durante el eclipse nada la hiere");
            });
        }
        despues("el eclipse no hiere a nadie y no deja romper sellos", 40, () -> {
            for (var quien : List.of(ana, beto, caro)) fuerte(quien);
            romper(ana, 0, 0);
            que(rotos() == 0, "todavía no se puede");
            beto = volver(beto);
        });
        despues("vuelve a mitad del eclipse", 60, () -> {
            que(adentro(beto) && acto(Acto.ECLIPSE), "sigue en el mismo eclipse");
            que(oyo(beto, Frase.ALMA) == 0, "no oye lo que ya pasó");
        });
        paso("se abren los sellos", () -> acto(Acto.SELLOS), () -> {
            for (var quien : List.of(ana, beto, caro)) que(quien.getHealth() == 200, quien.getScoreboardName() + " perdió vida en el eclipse");
            que(oyo(ana, Frase.VAELKOR) == 1 && oyo(ana, Frase.REGRESO) == 1, "dijo lo suyo una sola vez");
            // Dos eclipses se cortaron recién empezados, y el tercero se vio entero.
            que(sono(caro, "aelyra_eclipse_aspira") == 7, "el eclipse sonó " + sono(caro, "aelyra_eclipse_aspira") + " veces de 7");
            que(sono(caro, "aelyra_gema_apaga_1") + sono(caro, "aelyra_gema_apaga_2") + sono(caro, "aelyra_gema_apaga_3") == 15, "una vez por gema");
            que(encendidos() == 4, "los cuatro obeliscos encendidos");
            que(jefa().position().distanceTo(Santuario.centro().add(0, 0, UltimaOrden.ELLA)) < 0.01, "ella está al norte");
            var e = rey().escena();
            inicioSellos = e.inicio();
            que(e.limite() - e.inicio() == UltimaOrden.plazo(3, 4), "el plazo es para tres personas: " + (e.limite() - e.inicio()));
            que(golpe() == 0, "sigue intocable");
        });
        paso("los toques que no valen", () -> true, () -> {
            al(ana, 0, 0);
            tocar(ana, sello(0, 0));
            golpear(ana, sello(0, 0));
            que(rotos() == 0, "desde lejos no");
            caro.setGameMode(GameType.SPECTATOR);
            romper(caro, 0, 0);
            golpear(caro, sello(0, 0));
            que(rotos() == 0, "un espectador no");
            caro.setGameMode(GameType.SURVIVAL);
            dina.setGameMode(GameType.CREATIVE);
            romper(dina, 0, 0);
            golpear(dina, sello(0, 0));
            que(rotos() == 0, "quien vino a mirar no");
            var p = sello(0, 0);
            mar.setChunkForced(p.getX() >> 4, p.getZ() >> 4, true);
            llevar(ana, mar, Vec3.atCenterOf(p).add(1, 0, 0));
            golpear(ana, p);
            que(rotos() == 0, "desde otra dimensión no");
            mar.setChunkForced(p.getX() >> 4, p.getZ() >> 4, false);
            alMar(ana);
            tocar(ana, altar);
            que(adentro(ana), "volvió por el altar");
            romper(ana, 0, 0);
            ana.getInventory().selected = 0;
            tocar(ana, sello(0, 0).above());
            que(rotos() == 1, "bien parada sí");
        });
        despues("dos personas en el mismo sello", 2, () -> {
            long vio = vio(ana, "aelyra_sello_roto");
            romper(ana, 1, 0);
            romper(beto, 1, 1);
            golpear(caro, sello(1, 2));
            romper(caro, 1, 2);
            golpear(caro, sello(1, 2));
            que(rotos() == 2, "cuenta una vez: van " + rotos());
            que(encendidos() == 2, "se apagó entero");
            que(vio(ana, "aelyra_sello_roto") == vio + 1, "se avisó una vez");
            beto = volver(beto);
        });
        despues("vuelve a mitad de los sellos", 5, () -> {
            que(adentro(beto) && rotos() == 2 && acto(Acto.SELLOS), "todo sigue igual");
            matar(ana);
        });
        despues("quien cayó no toca más", 5, () -> {
            que(es(Estado.PELEA), "siguen dos");
            ana = renacer(ana);
            tocar(ana, altar);
            que(!adentro(ana), "no puede volver");
            al(beto, 1.5, 1.5);
            al(caro, 20, 20);
            // En Minecraft la vida máxima no se guarda si no la da un objeto.
            fuerte(beto);
        });
        paso("se acaba el plazo sin barrera", () -> acto(Acto.SUPERNOVA), () -> {
            que(santuario.getGameTime() - inicioSellos == UltimaOrden.plazo(3, 4), "al tick justo: " + (santuario.getGameTime() - inicioSellos));
            que(!rey().escena().barrera(), "sin barrera");
            que(beto.getHealth() == 200 && caro.getHealth() == 200, "nadie herido todavía");
        });
        paso("la luz hiere a los dos y se intenta otra vez", () -> acto(Acto.SELLOS), () -> {
            que(beto.getHealth() == 200 - UltimaOrden.DANO, "a quien está en el medio, una vez: " + beto.getHealth());
            que(caro.getHealth() == 200 - UltimaOrden.DANO, "a quien está lejos, una vez: " + caro.getHealth());
            que(rotos() == 2 && encendidos() == 2, "los que se rompieron siguen rotos");
            var e = rey().escena();
            que(e.limite() - e.inicio() == UltimaOrden.plazo(2, 2), "el plazo es para dos sellos y dos personas");
            que(es(Estado.PELEA) && golpe() == 0, "sigue intocable");
            romper(beto, 2, 3);
        });
        despues("rompen el último", 5, () -> {
            romper(caro, 3, 0);
            que(rotos() == 4 && encendidos() == 0 && acto(Acto.VUELVE) && rey().escena().barrera(), "se teje la barrera");
            var e = rey().escena();
            que(e.limite() - e.inicio() == UltimaOrden.VUELVE, "tiempo para volver");
            romper(caro, 3, 1);
            que(rotos() == 4 && golpe() == 0, "nada más que romper");
            beto = volver(beto);
            que(adentro(beto) && acto(Acto.VUELVE), "se puede volver mientras se teje");
            al(beto, 3, -3);
            al(caro, UltimaOrden.REFUGIO + 0.3, 0);
            vidaBeto = beto.getHealth();
            vidaCaro = caro.getHealth();
        });
        paso("llega la supernova", () -> acto(Acto.SUPERNOVA), () -> {
            que(golpe() == 0 && rey().escena().barrera(), "con barrera");
            beto = volver(beto);
            que(adentro(beto) && acto(Acto.SUPERNOVA), "y en plena supernova");
            vidaBeto = beto.getHealth();
        });
        paso("la resisten", () -> acto(Acto.AGOTADA), () -> {
            que(beto.getHealth() == vidaBeto, "adentro no hiere");
            que(caro.getHealth() == vidaCaro - UltimaOrden.DANO, "afuera, una sola vez: " + (vidaCaro - caro.getHealth()));
            que(jefa().accion() == Accion.RECONOCIMIENTO && es(Estado.PELEA), "la luz no gana la pelea");
        });
        despues("queda agotada y espera", 300, () -> {
            que(es(Estado.PELEA) && acto(Acto.AGOTADA) && jefa().accion() == Accion.AGOTADA, "nadie gana solo");
            que(Acceso.victorias(servidor, beto.getUUID()) == 0, "sin victoria");
            que(golpe() > 0, "ahora sí se la hiere");
            caro = volver(caro);
        });
        despues("vuelve cuando está agotada", 5, () -> {
            que(adentro(caro) && acto(Acto.AGOTADA), "sigue todo igual");
            for (int n = 0; n < 36; n++) beto.getInventory().setItem(n, new ItemStack(Items.DIRT, 64));
            fuerte(caro);
            servidor.getPlayerList().remove(caro);
            for (int n = 0; n < 4000 && jefa().isAlive(); n++) {
                jefa().invulnerableTime = 0;
                jefa().hurt(santuario.damageSources().playerAttack(beto), 60);
            }
            que(jefa().isDeadOrDying(), "la vencieron");
            que(acto(Acto.CAIDA) && es(Estado.PELEA), "cae, y todavía no es victoria");
        });
        paso("la victoria y el desenlace", () -> es(Estado.VICTORIA), () -> {
            que(acto(Acto.PROMESA) && Encuentro.actual() == null, "empieza la promesa, sin pelea");
            que(santuario.getEntitiesOfClass(Aelyra.class, new AABB(Santuario.CENTRO).inflate(80)).isEmpty(), "ella ya no es una criatura");
            que(Acceso.victorias(servidor, ana.getUUID()) == 1 && Acceso.victorias(servidor, beto.getUUID()) == 1, "cuenta para quien cayó y para quien siguió");
            que(Acceso.victorias(servidor, caro.getUUID()) == 0, "falta que vuelva quien se desconectó");
            caro = persona("Tres");
            caro.hasChangedDimension();
        });
        despues("premios sin repetir", 60, () -> {
            que(adentro(caro) && Acceso.victorias(servidor, caro.getUUID()) == 1, "volvió y también es suya");
            que(rey().escena().portador().equals(beto.getUUID()) || rey().escena().portador().equals(caro.getUUID()), "la corona es para alguien que está");
            que(tiene(ana, Reliquias.ALMA) == 1 && tiene(ana, Reliquias.CORONA) == 1, "quien está afuera ya recibió lo suyo");
            que(tiene(caro, Reliquias.ALMA) == 0 && Acceso.debe(servidor, caro.getUUID()) == 4, "quien mira lo recibe al final");
            caro = volver(caro);
        });
        paso("salir a mitad de la escena", () -> acto(Acto.DESPEDIDA), () -> {
            que(adentro(caro), "volvió a la escena");
            tocar(caro, Santuario.altar());
            que(caro.level() == mar, "se puede salir cuando se quiera");
        });
        despues("recibe lo suyo afuera", 30, () -> que(tiene(caro, Reliquias.ALMA) == 1 && tiene(caro, Reliquias.CORONA) == 1, "una de cada una"));
        paso("termina la escena", () -> rey() == null, () -> {
            que(es(Estado.VICTORIA) && adentro(beto), "la escena no echa a nadie");
            que(oyoEn(beto, Frase.PROMESA) == 1 && oyoEn(beto, Frase.ESPERANZA) == 1, "dijo sus dos últimas frases: " + oyoEn(beto, Frase.PROMESA) + " y " + oyoEn(beto, Frase.ESPERANZA));
            nadaQueda("después del desenlace");
        });
        despues("con el inventario lleno no se pierde nada", 60, () -> {
            que(tiene(beto, Reliquias.ALMA) == 0 && Acceso.debe(servidor, beto.getUUID()) == 4, "se le guarda");
            que(vio(beto, "premio_no_cabe") == 1, "se le dijo una vez");
            beto.getInventory().setItem(20, ItemStack.EMPTY);
        });
        despues("cabe una", 30, () -> {
            que(tiene(beto, Reliquias.ALMA) + tiene(beto, Reliquias.CORONA) == 1 && Acceso.debe(servidor, beto.getUUID()) == 3, "recibió una");
            beto.getInventory().setItem(21, ItemStack.EMPTY);
        });
        despues("cabe la otra", 30, () -> {
            que(Acceso.debe(servidor, beto.getUUID()) == 2, "faltan dos: " + Acceso.debe(servidor, beto.getUUID()));
            beto.getInventory().setItem(22, ItemStack.EMPTY);
            beto.getInventory().setItem(23, ItemStack.EMPTY);
        });
        despues("y nada más", 100, () -> {
            for (var quien : List.of(ana, beto, caro)) que(tiene(quien, Reliquias.ALMA) == 1 && tiene(quien, Reliquias.CORONA) == 1 && tiene(quien, Reliquias.ORO) == 2 && tiene(quien, Reliquias.TROFEO_OBJETO) == 1 && logro(quien, "ultima_orden") && Acceso.debe(servidor, quien.getUUID()) == 0, quien.getScoreboardName() + " tiene lo suyo, y dos de oro divino");
            que(tiene(dina, Reliquias.ALMA) == 0, "quien vino a mirar no gana nada");
            alMar(dina);
            dina.setGameMode(GameType.SURVIVAL);
            tocar(beto, Santuario.altar());
        });
        paso("se cierra y se vuelve a abrir", () -> es(Estado.DORMIDO), () -> {
            nadaQueda("al cerrar");
            abrirCon(ana);
        });
        // La segunda victoria da otra alma y ninguna corona, y cerrar a mitad de la escena no deja nada.
        paso("otra victoria", () -> es(Estado.ABIERTO), () -> {
            entran(ana, beto);
            tocar(ana, Santuario.altar());
        });
        paso("directo a agotada", () -> es(Estado.PELEA) && jefa().accion() != Accion.APARICION, () -> que(orden("moonlight aelyra fase 4") == 1, "a la IV"));
        paso("salta", () -> acto(Acto.ECLIPSE), () -> que(orden("moonlight aelyra ataque agotada") == 1, "agotada"));
        despues("la vencen otra vez", 10, () -> jefa().hurt(santuario.damageSources().genericKill(), Float.MAX_VALUE));
        paso("cerrar a mitad del desenlace", () -> acto(Acto.EQUILIBRIO), () -> {
            que(orden("moonlight santuario cerrar") == 1 && es(Estado.DORMIDO), "se cierra");
            nadaQueda("al cerrar a mitad de la escena");
        });
        despues("otra alma, la misma corona", 40, () -> {
            for (var quien : List.of(ana, beto)) que(tiene(quien, Reliquias.ORO) == 4 && tiene(quien, Reliquias.TROFEO_OBJETO) == 1 && tiene(quien, Reliquias.ALMA) == 2 && tiene(quien, Reliquias.CORONA) == 1, quien.getScoreboardName() + ": " + tiene(quien, Reliquias.ALMA) + " almas");
        });
        // Una orden de administrador la termina en cualquier momento, sin desenlace.
        for (var momento : List.of(Acto.ECLIPSE, Acto.SELLOS, Acto.SUPERNOVA)) {
            hasta(momento, List.of("Uno"));
            paso("una orden la termina en " + momento, () -> true, () -> jefa().hurt(santuario.damageSources().genericKill(), Float.MAX_VALUE));
            paso("sin desenlace desde " + momento, () -> es(Estado.VICTORIA), () -> {
                nadaQueda("tras la orden");
                orden("moonlight santuario cerrar");
            });
        }
        // Todos se van, de una forma distinta en cada momento.
        int modo = 0;
        for (var momento : List.of(Acto.ECLIPSE, Acto.SELLOS, Acto.VUELVE, Acto.SUPERNOVA, Acto.AGOTADA)) abandonar(momento, modo++ % 3);
        for (int cuantos : new int[] {1, 4, 8}) grupo(cuantos);
        hasta(Acto.SELLOS, List.of("Uno", "Dos"));
        despues("se corta el servidor en plena fase IV", 10, () -> {
            romper(persona(0), 0, 0);
            que(rotos() == 1, "con un sello roto");
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, false);
            decirMedidas();
            System.out.println("SANTUARIO vuelta 6 completa");
            servidor.halt(false);
        });
    }

    private final java.util.List<ServerPlayer> grupo = new java.util.ArrayList<>();

    private ServerPlayer persona(int cual) {
        return grupo.get(cual);
    }

    /** Un grupo nuevo entra y llega a ese acto de la fase IV. */
    private void hasta(Acto momento, List<String> nombres) {
        paso("se junta un grupo de " + nombres.size(), () -> es(Estado.DORMIDO), () -> {
            grupo.clear();
            for (var nombre : nombres) {
                var ya = servidor.getPlayerList().getPlayerByName(nombre);
                if (ya == null) ya = persona(nombre);
                if (ya.isDeadOrDying()) ya = renacer(ya);
                ya.hasChangedDimension();
                alMar(ya);
                grupo.add(ya);
            }
        });
        despues("abre para " + momento, 10, () -> abrirCon(persona(0)));
        paso("entran para " + momento, () -> es(Estado.ABIERTO), () -> {
            entran(grupo.toArray(ServerPlayer[]::new));
            for (var quien : grupo) fuerte(quien);
            tocar(persona(0), Santuario.altar());
        });
        paso("fase IV para " + momento, () -> es(Estado.PELEA) && jefa().accion() != Accion.APARICION, () -> que(orden("moonlight aelyra fase 4") == 1, "a la IV"));
        paso("salta a " + momento, () -> acto(Acto.ECLIPSE), () -> {
            if (momento != Acto.ECLIPSE) orden("moonlight aelyra ataque " + switch (momento) {
                case SELLOS, VUELVE -> "sellos";
                case SUPERNOVA -> "supernova";
                default -> "agotada";
            });
            if (momento == Acto.VUELVE) for (int n = 0; n < 4; n++) romper(persona(n % grupo.size()), n, n);
            que(acto(momento), "llegó a " + momento);
        });
    }

    private void abandonar(Acto momento, int modo) {
        hasta(momento, List.of("Uno", "Dos"));
        despues("se van todos en " + momento + " de la forma " + modo, 20, () -> {
            for (var quien : grupo) switch (modo) {
                case 0 -> matar(quien);
                case 1 -> alMar(quien);
                default -> servidor.getPlayerList().remove(quien);
            }
        });
        // Quien se desconecta o se va tiene su minuto para volver.
        paso("se pierde en " + momento, () -> es(Estado.DORMIDO), () -> {
            nadaQueda("tras abandonar en " + momento);
            que(Encuentro.actual() == null, "sin pelea");
        });
    }

    /** Con esa cantidad de personas: el plazo, los sellos repartidos, y la mitad adentro y la mitad afuera. */
    private void grupo(int cuantos) {
        hasta(Acto.SELLOS, java.util.stream.IntStream.range(0, cuantos).mapToObj(n -> n == 0 ? "Uno" : "Grupo" + n).toList());
        despues("plazo para " + cuantos, 5, () -> {
            var e = rey().escena();
            que(e.limite() - e.inicio() == UltimaOrden.plazo(cuantos, 4), "el plazo de " + cuantos);
            // Todos tocan en el mismo tick, varios el mismo.
            for (int n = 0; n < Math.max(4, cuantos); n++) romper(persona(n % cuantos), n % 4, n / 4);
            que(rotos() == 4 && acto(Acto.VUELVE), "los cuatro, con " + cuantos);
            for (int n = 0; n < cuantos; n++) al(persona(n), n % 2 == 0 ? 0.5 * n - 1.5 : 12 + n, 1);
        });
        paso("la resisten " + cuantos, () -> acto(Acto.AGOTADA), () -> {
            for (int n = 0; n < cuantos; n++) que(persona(n).getHealth() == (n % 2 == 0 ? 200 : 200 - UltimaOrden.DANO), "la persona " + n + " quedó con " + persona(n).getHealth());
            for (var quien : grupo) matar(quien);
        });
        paso("se cierra con " + cuantos, () -> es(Estado.DORMIDO), () -> nadaQueda("con " + cuantos));
    }

    private void septima() {
        paso("después del corte en la fase IV", () -> true, () -> {
            que(es(Estado.DORMIDO) && Encuentro.actual() == null, "no quedó nada andando");
            ana = persona("Uno");
        });
        paso("quien estaba volvió", () -> ana.level() == mar, () -> {
            ana.hasChangedDimension();
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, true);
        });
        despues("se abre limpio", 20, () -> abrirCon(ana));
        paso("sin restos de la fase IV", () -> es(Estado.ABIERTO), () -> {
            nadaQueda("tras reiniciar");
            que(orden("moonlight santuario construir") == 0, "completo");
            orden("moonlight santuario cerrar");
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, false);
            System.out.println("SANTUARIO vuelta 7 completa");
            servidor.halt(false);
        });
    }

    // ------------------------------------------------------------- el cierre y el juicio de la supernova

    private long tickMarca;
    private float queda;

    /** Le baja la vida hasta esa parte, sin matarla. */
    private void bajarla(float hasta) {
        for (int n = 0; n < 4000 && jefa().getHealth() / jefa().getMaxHealth() > hasta; n++) golpe();
    }

    private void conCierre(String nombre, List<String> nombres) {
        hasta(Acto.AGOTADA, nombres);
        paso("cierre: " + nombre, () -> true, () -> {
            ana = persona(0);
            for (var quien : grupo) fuerte(quien);
            // Al frente de ella, dentro del arco del medio.
            al(ana, 0, -4.5);
            if (grupo.size() > 1) al(persona(1), 0, 16);
            que(orden("moonlight aelyra ataque cierre") == 1, "empieza el cierre");
            que(jefa().accion() == Accion.RECONOCIMIENTO, "primero se reconoce vencida");
            respiro = new long[4];
            respiro = respira();
            tickMarca = santuario.getGameTime();
        });
    }

    private long[] respiro;

    /** Cuántas veces oyó Ana cada sonido del cierre desde que empezó. */
    private long[] respira() {
        var cuales = List.of("repliegue", "aliento", "suspiro", "desvanecer");
        var salen = new long[4];
        for (int n = 0; n < 4; n++) salen[n] = sono(ana, "aelyra_" + cuales.get(n)) - respiro[n];
        return salen;
    }

    private void primerTajo() {
        paso("levanta las armas", () -> jefa().accion() == Accion.TAJO_CRECIENTE, () -> {
            que("RESISTENCIA_I".equals(jefa().estado().clipCierre()), "el primer gesto: " + jefa().estado().clipCierre());
            que(santuario.getGameTime() - tickMarca >= Accion.RECONOCIMIENTO.dura(), "respeta los 72 ticks: " + (santuario.getGameTime() - tickMarca));
            que(golpe() > 0, "se la puede herir mientras ataca");
            queda = ana.getHealth();
        });
    }

    private void terminar(String nombre) {
        paso("la vencen: " + nombre, () -> true, () -> {
            jefa().hurt(santuario.damageSources().genericKill(), Float.MAX_VALUE);
            que(acto(Acto.CAIDA), "cae, con desenlace");
        });
        paso("desenlace: " + nombre, () -> acto(Acto.PROMESA), () -> {
            que(es(Estado.VICTORIA), "es victoria");
            que(orden("moonlight santuario cerrar") == 1, "se cierra");
            nadaQueda("tras " + nombre);
        });
    }

    private void octava() {
        paso("prepara el cierre", () -> true, () -> {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, true);
            orden("gamerule naturalRegeneration false");
            servidor.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        });

        // Entero: dos tajos, la mitad de fuertes, con su pausa, y después nada más.
        conCierre("entero", List.of("Uno", "Dos"));
        primerTajo();
        paso("la pausa", () -> jefa().accion() == Accion.REPOSO, () -> {
            tickMarca = santuario.getGameTime();
            que(ana.getHealth() == queda - 6, "la mitad de doce, una vez: " + (queda - ana.getHealth()));
            que(persona(1).getHealth() == 200, "a quien está lejos no");
            que("RESPIRO".equals(jefa().estado().clipCierre()), "toma aire");
            que(golpe() > 0, "en la pausa también se la hiere");
        });
        despues("alguien se va y vuelve", 6, () -> grupo.set(1, volver(persona(1))));
        paso("el segundo", () -> jefa().accion() == Accion.TAJO_CRECIENTE, () -> {
            que(santuario.getGameTime() - tickMarca >= UltimaOrden.PAUSA, "descansa " + (santuario.getGameTime() - tickMarca) + " ticks");
            que(adentro(persona(1)), "quien se desconectó volvió a la pausa");
            que("RESISTENCIA_II".equals(jefa().estado().clipCierre()), "el segundo gesto");
            queda = ana.getHealth();
        });
        // Fija la dirección al avisar: a mitad del aviso se cruza al otro lado.
        despues("esquiva el segundo", 12, () -> al(ana, 0, -15));
        paso("baja los brazos", () -> jefa().accion() == Accion.AGOTADA, () -> {
            que(ana.getHealth() == queda, "se podía esquivar");
            que(vio(ana, "aelyra_agotada") == 1, "se avisó una vez: " + vio(ana, "aelyra_agotada"));
            queda = jefa().getHealth();
        });
        despues("no vuelve a atacar", 400, () -> {
            que(jefa().accion() == Accion.AGOTADA && acto(Acto.AGOTADA) && es(Estado.PELEA), "sigue agotada");
            que(jefa().getHealth() == queda, "no se cura");
            que(jefa().zonas().isEmpty(), "sin nada en el piso");
            // Reconocimiento y dos tajos; la pausa; y la última mirada, que se repite sin volver a sonar.
            que(java.util.Arrays.equals(respira(), new long[] {3, 1, 1, 1}), "suena una vez cada cosa: " + java.util.Arrays.toString(respira()));
            que(sono(persona(1), "aelyra_aliento") == 0 && sono(persona(1), "aelyra_repliegue") == 1, "quien volvió en la pausa no oye lo que ya pasó");
        });
        terminar("los dos tajos");

        // Al 5 % suelta lo que estaba haciendo.
        conCierre("al cinco por ciento", List.of("Uno", "Dos"));
        primerTajo();
        despues("le queda el cuatro", 10, () -> {
            bajarla(0.045F);
            que(jefa().isAlive() && jefa().getHealth() > 0, "sigue viva");
            queda = jefa().getHealth();
        });
        despues("se rinde en medio del aviso", 2, () -> {
            que(jefa().accion() == Accion.AGOTADA, "suelta el tajo");
            que(jefa().getHealth() == queda, "sin curarse");
        });
        despues("ese tajo no llega", 80, () -> {
            que(ana.getHealth() == 200, "no hirió a nadie");
            que(jefa().accion() == Accion.AGOTADA, "sin más tajos");
        });
        terminar("rendirse");

        // Cae en la pausa, antes del segundo.
        conCierre("caer antes del segundo", List.of("Uno"));
        primerTajo();
        paso("cae en la pausa", () -> jefa().accion() == Accion.REPOSO, () -> {});
        terminar("caer en la pausa");
        // Y en pleno tajo: termina mirando de frente a Vaelkor.
        conCierre("caer en el tajo", List.of("Uno"));
        paso("lo lanza de lado", () -> jefa().accion() == Accion.RECONOCIMIENTO, () -> al(ana, 9, -9.7));
        paso("cae en el tajo", () -> jefa().accion() == Accion.TAJO_CRECIENTE && jefa().tiempo(0) > 26, () -> {
            que(Math.abs(jefa().getYRot()) > 45, "miraba de lado: " + jefa().getYRot());
            bajarla(0.01F);
            for (int n = 0; n < 400 && jefa().isAlive(); n++) golpe();
            que(jefa().isDeadOrDying() && acto(Acto.CAIDA), "el golpe letal vale aunque esté atacando");
        });
        paso("casi termina de caer", () -> rey().tiempo(0) >= Accion.CAIDA.dura() - 3, () -> que(Math.abs(net.minecraft.util.Mth.wrapDegrees(jefa().getYRot())) < 4, "termina de frente: " + jefa().getYRot()));
        paso("desenlace desde el tajo", () -> acto(Acto.PROMESA), () -> orden("moonlight santuario cerrar"));

        // Quien muere en el cierre pierde solo si no queda nadie.
        conCierre("morir en el cierre", List.of("Uno"));
        primerTajo();
        paso("muere", () -> true, () -> matar(ana));
        paso("se pierde en el cierre", () -> es(Estado.DORMIDO), () -> nadaQueda("tras morir en el cierre"));

        // Grupos: el daño no cambia con la cantidad, y cada persona lo recibe una vez.
        for (int cuantos : new int[] {3, 4, 8}) {
            conCierre("grupo de " + cuantos, java.util.stream.IntStream.range(0, cuantos).mapToObj(n -> n == 0 ? "Uno" : "Grupo" + n).toList());
            paso("todos al frente", () -> true, () -> {
                for (int n = 0; n < cuantos; n++) al(persona(n), n * 0.2 - 0.7, -5.5 + n * 0.3);
            });
            primerTajo();
            paso("a los " + cuantos, () -> jefa().accion() == Accion.REPOSO, () -> {
                for (int n = 0; n < cuantos; n++) que(persona(n).getHealth() == 194, "la persona " + n + " quedó con " + persona(n).getHealth());
            });
            terminar("el cierre con " + cuantos);
        }

        // La supernova: un juicio por persona y por onda.
        hasta(Acto.SUPERNOVA, List.of("Uno", "Dos", "Grupo1", "Grupo2"));
        paso("cuatro casos", () -> jefa().tiempo(0) >= 60, () -> {
            al(persona(0), 2, 2);
            al(persona(1), 0, 9);
            al(persona(2), 0, 9.5);
            al(persona(3), UltimaOrden.REFUGIO - 0.05, 0);
        });
        paso("otro golpe justo antes", () -> jefa().tiempo(0) >= 88, () -> {
            que(persona(1).getHealth() == 200, "todavía no llega");
            persona(1).hurt(santuario.damageSources().generic(), 50);
            que(persona(1).getHealth() == 150, "ese sí entró");
            // Adentro ya la juzgó: salir después no cambia nada.
            al(persona(0), 9, 0);
        });
        paso("corre a la barrera ya alcanzada", () -> jefa().tiempo(0) >= 94, () -> {
            que(persona(2).getHealth() == 170, "la de al lado recibió lo suyo: " + persona(2).getHealth());
            que(persona(1).getHealth() == 150, "la inmunidad del otro golpe todavía dura");
            al(persona(1), 0, 1);
            // Alcanzada, se desconecta y vuelve adentro: no la hiere dos veces.
            grupo.set(2, volver(persona(2)));
            al(persona(2), -9, 0);
        });
        paso("un juicio por onda", () -> acto(Acto.AGOTADA), () -> {
            que(persona(0).getHealth() == 200, "protegida y después afuera: " + persona(0).getHealth());
            que(persona(1).getHealth() == 120, "alcanzada, aunque terminó adentro: " + persona(1).getHealth());
            que(persona(2).getHealth() == 170, "una sola vez: " + persona(2).getHealth());
            que(persona(3).getHealth() == 200, "en el borde, por dentro: " + persona(3).getHealth());
        });
        terminar("la supernova");

        // La cuenta de serafines que muestra la barra.
        hasta(Acto.ECLIPSE, List.of("Uno", "Dos"));
        paso("a la fase II", () -> true, () -> {
            for (var quien : grupo) quien.setInvulnerable(true);
            que(jefa().panel().total() == 0 && jefa().panel().barra().getMostSignificantBits() != 0, "sin serafines, y con su barra");
            orden("moonlight aelyra fase 2");
        });
        paso("los llama", () -> jefa().accion() == Accion.REPOSO && jefa().fase() == 1, () -> orden("moonlight aelyra ataque serafines"));
        paso("llegan", () -> jefa().panel().total() > 0, () -> {
            int hay = santuario.getEntitiesOfClass(moonlight.cielo.celestial.SerafinLunar.class, new AABB(Santuario.CENTRO).inflate(80)).size();
            que(jefa().panel().total() == hay && jefa().panel().vivos() == hay, "la cuenta calza: " + jefa().panel() + " y hay " + hay);
            santuario.getEntitiesOfClass(moonlight.cielo.celestial.SerafinLunar.class, new AABB(Santuario.CENTRO).inflate(80)).getFirst().kill();
            queda = hay;
        });
        despues("cae uno", 5, () -> que(jefa().panel().total() == queda && jefa().panel().vivos() == queda - 1, "queda uno menos: " + jefa().panel()));
        // Los logros secretos de la aelyra.24: entrar a la fase III, y vencer al último serafín en la II. Que se retiren solos no cuenta.
        paso("cambia de fase a golpes", () -> {
            if (jefa().fase() == 1) {
                que(!logro(persona(0), "soberana") && !logro(persona(0), "serafin"), "todavía nada");
                jefa().invulnerableTime = 0;
                jefa().hurt(santuario.damageSources().playerAttack(persona(0)), 500);
            }
            return jefa().fase() == 2;
        }, () -> {});
        despues("la cuenta se borra", 5, () -> {
            que(jefa().panel().total() == 0 && jefa().panel().vivos() == 0, "ya no cuenta: " + jefa().panel());
            for (int n = 0; n < 2; n++) que(logro(persona(n), "soberana") && !logro(persona(n), "serafin"), "conocieron a la soberana, y los serafines se fueron solos");
            orden("moonlight aelyra fase 2");
        });
        paso("los llama otra vez", () -> jefa().accion() == Accion.REPOSO && jefa().fase() == 1, () -> orden("moonlight aelyra ataque serafines"));
        paso("caen todos", () -> jefa().panel().total() > 0, () ->
            santuario.getEntitiesOfClass(moonlight.cielo.celestial.SerafinLunar.class, new AABB(Santuario.CENTRO).inflate(80)).forEach(uno -> uno.kill()));
        despues("la cuenta vuelve a borrarse", 5, () -> {
            for (int n = 0; n < 2; n++) que(logro(persona(n), "serafin"), "vencieron al último serafín");
            orden("moonlight santuario cerrar");
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, false);
            System.out.println("SANTUARIO vuelta 8 completa");
            servidor.halt(false);
        });
    }

    // ------------------------------------------------------------- la visita de quien ya venció

    private int almas;

    /** Toca el piso de ese lugar, parado a tantos bloques hacia el centro. */
    private void toca(ServerPlayer quien, Recuerdos lugar, double lejos) {
        double hasta = Math.hypot(lugar.x, lugar.z), k = (hasta - lejos) / hasta;
        al(quien, lugar.x * k, lugar.z * k);
        tocar(quien, Santuario.CENTRO.offset(lugar.x, -1, lugar.z));
    }

    private int guardados(ServerPlayer quien) {
        try {
            var donde = servidor.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data/moonlight_cielo_celestial.dat");
            return net.minecraft.nbt.NbtIo.readCompressed(donde, net.minecraft.nbt.NbtAccounter.unlimitedHeap()).getCompound("data").getCompound("recuerdos").getInt(quien.getUUID().toString());
        } catch (java.io.IOException problema) {
            throw new AssertionError(problema);
        }
    }

    private void novena() {
        paso("prepara la visita", () -> true, () -> {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, true);
            ana = persona("Ana");
            beto = persona("Recien");
            for (var quien : List.of(ana, beto)) alMar(quien);
            que(Acceso.victorias(servidor, ana.getUUID()) > 0 && Acceso.victorias(servidor, beto.getUUID()) == 0, "una ya venció y el otro no");
        });
        despues("se abre", 20, () -> abrirCon(ana));
        paso("entran", () -> es(Estado.ABIERTO), () -> {
            beto.getInventory().clearContent();
            entran(ana, beto);
            almas = Acceso.debe(servidor, ana.getUUID()) + tiene(ana, moonlight.cielo.celestial.Reliquias.ALMA);
            que(Visita.de(ana) && !Visita.de(beto), "solo visita quien ya venció");
            que(logro(ana, "novena_noche") && !logro(beto, "novena_noche") && !logro(ana, "farol_apagado"), "el logro de volver");
        });
        despues("sin saltarse nada", 5, () -> {
            toca(beto, Recuerdos.OESTE, 2);
            que(Visita.hallazgos(beto) == 0, "quien no ha vencido no encuentra nada");
            toca(ana, Recuerdos.ESTANQUE, 2);
            que(Visita.hallazgos(ana) == 0, "sin los tres grabados no hay estanque");
            toca(ana, Recuerdos.OESTE, 6);
            que(Visita.hallazgos(ana) == 0, "de lejos no");
        });
        despues("los grabados", 5, () -> {
            for (var cual : List.of(Recuerdos.OESTE, Recuerdos.ESTE)) toca(ana, cual, 2);
            toca(ana, Recuerdos.OESTE, 2);
            que(Visita.hallazgos(ana) == 3, "dos: " + Visita.hallazgos(ana));
            toca(ana, Recuerdos.ESTANQUE, 2);
            que(Visita.hallazgos(ana) == 3, "todavía no");
            toca(ana, Recuerdos.NORTE, 2);
            que(vio(ana, "estanque_aparece") == 1, "con el tercero aparece");
            que(logro(ana, "farol_apagado") && !logro(ana, "cuentas_del_rey"), "el logro de los grabados");
        });
        despues("la orilla", 5, () -> {
            toca(ana, Recuerdos.ESTANQUE, 2);
            que(Visita.hallazgos(ana) == Recuerdos.TODOS, "los cuatro");
            toca(ana, Recuerdos.ESTANQUE, 2);
            que(vio(ana, "estanque") == 1, "mientras están, no se repite");
        });
        // NeoForge escribe en otro hilo: queda en el disco un momento después.
        paso("quedan guardados", () -> guardados(ana) == Recuerdos.TODOS, () -> {});
        despues("la piedra", Recuerdos.ORILLA, () -> {
            toca(ana, Recuerdos.ESTANQUE, 2);
            que(vio(ana, "estanque") == 1, "las siluetas, una vez por visita");
            que(logro(ana, "cuentas_del_rey"), "el logro de la piedra");
            // Las gemas: solo quien venció, con el libro encima, y solo las que existen.
            for (var quien : List.of(ana, beto)) {
                for (int n = 0; n < 15; n++) moonlight.cielo.libro.Libro.leyo(quien, n);
                for (int mala : new int[] {-1, 16, 40}) moonlight.cielo.libro.Libro.leyo(quien, mala);
            }
            que(ana.getData(moonlight.cielo.libro.Libro.GEMAS) == 0 && beto.getData(moonlight.cielo.libro.Libro.GEMAS) == 0, "sin el libro no se lee");
            for (var quien : List.of(ana, beto)) {
                quien.getInventory().setItem(30, new ItemStack(moonlight.cielo.libro.Libro.LIBRO.get()));
                for (int n = 0; n < 15; n++) moonlight.cielo.libro.Libro.leyo(quien, n);
            }
            que(!logro(ana, "cielo_compartido"), "falta una");
            moonlight.cielo.libro.Libro.leyo(ana, 15);
            moonlight.cielo.libro.Libro.leyo(beto, 15);
            que(logro(ana, "cielo_compartido") && beto.getData(moonlight.cielo.libro.Libro.GEMAS) == 0, "las dieciséis, y nada para quien no venció");
            ana = volver(ana);
        });
        despues("vuelve a la misma", 5, () -> {
            que(adentro(ana) && Visita.de(ana), "quien se desconecta sigue de visita");
            que(vio(ana, "visita") == 0, "no es una visita nueva");
            que(Visita.hallazgos(beto) == 0 && vio(beto, "visita") == 0, "nadie más se entera");
            que(tiene(ana, moonlight.cielo.celestial.Reliquias.ALMA) + Acceso.debe(servidor, ana.getUUID()) == almas, "no da nada");
            que(orden("moonlight santuario construir") == 0, "no cambia ni un bloque");
            que(orden("moonlight santuario invocar") == 1, "la invocan");
        });
        paso("la visita sigue mientras despierta", () -> es(Estado.PELEA) || !Visita.de(ana), () -> que(es(Estado.PELEA), "aparece"));
        despues("la pelea la termina", 5, () -> {
            que(!Visita.de(ana), "ya no está de visita");
            toca(ana, Recuerdos.OESTE, 2);
            que(vio(ana, "grabado_oeste") == 0, "en la pelea no se tocan");
            orden("moonlight santuario cerrar");
        });
        despues("otra visita", 40, () -> abrirCon(ana));
        paso("recuerda lo encontrado", () -> es(Estado.ABIERTO), () -> {
            entran(ana);
            que(Visita.de(ana) && Visita.hallazgos(ana) == Recuerdos.TODOS, "sigue sabiendo dónde está todo");
            toca(ana, Recuerdos.ESTANQUE, 2);
            que(vio(ana, "estanque") == 1, "en otra visita vuelven a aparecer");
            que(Tronos.de(santuario, Santuario.TRONO) == Tronos.Estado.LLAMA, "arde la llama de quien ya la venció");
            que(orden("moonlight santuario invocar") == 1 && Tronos.despierta(santuario, Santuario.TRONO), "despierta, y la llama se apaga");
            orden("moonlight santuario cerrar");
            que(!Tronos.despierta(santuario, Santuario.TRONO), "cerrar lo cancela");
        });
        despues("lo cancelado no aparece", 70, () -> {
            que(jefas() == 0 && Encuentro.actual() == null && es(Estado.DORMIDO), "no apareció nadie");
            que(Tronos.de(santuario, Santuario.TRONO) == Tronos.Estado.LLAMA, "vuelve la llama");
        });
        despues("al salir se acaba", 5, () -> {
            que(!Visita.de(ana), "terminó");
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, false);
            System.out.println("SANTUARIO vuelta 9 completa");
            servidor.halt(false);
        });
    }

    // ------------------------------------------------------------- carga, red, memoria y muchas peleas seguidas

    private String tramo;
    private int tramoTicks;
    private final List<Long> tramoTiempos = new java.util.ArrayList<>();
    private long tramoTick, tramoLimpieza;
    private static boolean guardo;

    @SubscribeEvent
    static void guarda(net.neoforged.neoforge.event.level.LevelEvent.Save evento) {
        guardo = true;
    }

    /** Se llama en cada tick. Con el tiempo acelerado el servidor no espera entre un tick y el otro: es lo que cuesta de verdad. */
    private void medirTramo() {
        long ahora = System.nanoTime();
        long limpieza = java.lang.management.ManagementFactory.getGarbageCollectorMXBeans().stream().mapToLong(java.lang.management.GarbageCollectorMXBean::getCollectionTime).sum();
        if (tramo != null && tramoTick != 0) {
            tramoTiempos.add(ahora - tramoTick);
            // De un tick muy largo importa saber si es del mod o de Minecraft.
            if (ahora - tramoTick > 20_000_000) System.out.println(String.format(java.util.Locale.ROOT, "CARGA|   lento: %.0f ms en %s, tick %d; guardó el mundo: %s; limpieza de memoria: %d ms", (ahora - tramoTick) / 1e6, tramo,
                servidor.getTickCount() - tramoTicks, guardo ? "sí" : "no", limpieza - tramoLimpieza));
        }
        tramoLimpieza = limpieza;
        guardo = false;
        tramoTick = ahora;
    }

    private void empiezaTramo(String cual) {
        contarRed();
        tramo = cual;
        tramoTick = 0;
        tramoTiempos.clear();
        tramoTicks = servidor.getTickCount();
    }

    /** Lo que se le mandó a esa gente desde la última vez: bytes sin comprimir por tipo de mensaje. */
    private java.util.Map<String, long[]> contarRed() {
        var suma = new java.util.TreeMap<String, long[]>();
        var protocolo = net.minecraft.network.protocol.game.GameProtocols.CLIENTBOUND_TEMPLATE.bind(net.minecraft.network.RegistryFriendlyByteBuf.decorator(servidor.registryAccess(), net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE)).codec();
        for (var quien : grupo) {
            var cola = canales.get(quien.getUUID()).outboundMessages();
            for (Object enviado; (enviado = cola.poll()) != null; ) {
                var sueltos = new java.util.ArrayList<net.minecraft.network.protocol.Packet<? super net.minecraft.network.protocol.game.ClientGamePacketListener>>();
                if (enviado instanceof net.minecraft.network.protocol.game.ClientboundBundlePacket junto) junto.subPackets().forEach(sueltos::add);
                else if (enviado instanceof net.minecraft.network.protocol.Packet<?> uno) sueltos.add((net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener>) uno);
                for (var uno : sueltos) {
                    var papel = io.netty.buffer.Unpooled.buffer();
                    String tipo = uno.type().id().getPath();
                    if (uno instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket propio) tipo = propio.payload().type().id().toString();
                    try {
                        protocolo.encode(papel, uno);
                    } catch (RuntimeException noSePuede) {
                        tipo += " (sin medir)";
                    }
                    var van = suma.computeIfAbsent(tipo, k -> new long[2]);
                    van[0]++;
                    van[1] += papel.readableBytes();
                    papel.release();
                }
            }
        }
        return suma;
    }

    private void terminaTramo() {
        int ticks = Math.max(1, servidor.getTickCount() - tramoTicks);
        var red = contarRed();
        long bytes = red.values().stream().mapToLong(v -> v[1]).sum(), mensajes = red.values().stream().mapToLong(v -> v[0]).sum();
        var orden = tramoTiempos.stream().sorted().toList();
        double suma = orden.stream().mapToLong(Long::longValue).sum() / 1e6;
        int n = Math.max(1, orden.size());
        long cosas = java.util.stream.StreamSupport.stream(santuario.getAllEntities().spliterator(), false).filter(e -> !(e instanceof ServerPlayer)).count();
        System.out.println(String.format(java.util.Locale.ROOT, "CARGA|%s|%d personas|%d ticks|promedio %.2f ms|p99 %.2f ms|peor %.1f ms|%.1f KB por segundo y persona|%.0f mensajes|%d entidades", tramo, grupo.size(), ticks,
            suma / n, orden.isEmpty() ? 0 : orden.get((int) (n * 0.99)) / 1e6, orden.isEmpty() ? 0 : orden.getLast() / 1e6, bytes / 1024.0 / grupo.size() / (ticks / 20.0), mensajes / (double) grupo.size() / (ticks / 20.0), cosas));
        red.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue()[1], a.getValue()[1])).limit(5).forEach(e ->
            System.out.println(String.format(java.util.Locale.ROOT, "CARGA|   %s: %d mensajes, %.1f KB", e.getKey(), e.getValue()[0], e.getValue()[1] / 1024.0)));
        tramo = null;
    }

    private static double memoria() {
        for (int n = 0; n < 3; n++) System.gc();
        var usa = Runtime.getRuntime();
        return (usa.totalMemory() - usa.freeMemory()) / 1048576.0;
    }

    private double memoriaAntes;

    private void tramoDe(String nombre, String orden, int ticks) {
        paso("carga: " + nombre, () -> jefa().accion() == Accion.REPOSO || jefa().fase() == 3, () -> {
            if (orden != null) orden(orden);
        });
        despues("empieza " + nombre, 45, () -> empiezaTramo(nombre));
        despues("mide " + nombre, ticks, this::terminaTramo);
    }

    private void decima() {
        paso("prepara la carga", () -> true, () -> {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, true);
            servidor.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        });
        for (int cuantos : new int[] {1, 8}) {
            var nombres = java.util.stream.IntStream.range(0, cuantos).mapToObj(n -> "Carga" + n).toList();
            paso("se juntan " + cuantos, () -> es(Estado.DORMIDO), () -> {
                grupo.clear();
                for (var nombre : nombres) {
                    var ya = servidor.getPlayerList().getPlayerByName(nombre);
                    grupo.add(ya == null ? persona(nombre) : ya);
                    alMar(grupo.getLast());
                }
            });
            despues("abren", 10, () -> abrirCon(persona(0)));
            paso("entran", () -> es(Estado.ABIERTO), () -> {
                entran(grupo.toArray(ServerPlayer[]::new));
                empiezaTramo("en calma");
            });
            despues("en calma", 200, () -> {
                terminaTramo();
                for (int n = 0; n < grupo.size(); n++) {
                    fuerte(persona(n));
                    persona(n).setInvulnerable(true);
                    double a = n * 2 * Math.PI / grupo.size();
                    al(persona(n), Math.cos(a) * 9, Math.sin(a) * 9);
                }
                tocar(persona(0), Santuario.altar());
            });
            paso("aparece", () -> es(Estado.PELEA) && jefa().accion() != Accion.APARICION, () -> {});
            tramoDe("fase I", null, 1200);
            tramoDe("fase II", "moonlight aelyra fase 2", 1200);
            tramoDe("fase III", "moonlight aelyra fase 3", 1200);
            tramoDe("fase IV, eclipse", "moonlight aelyra fase 4", 600);
            paso("a los sellos", () -> true, () -> orden("moonlight aelyra ataque sellos"));
            tramoDe("fase IV, sellos", null, 300);
            paso("a la supernova", () -> true, () -> {
                orden("moonlight aelyra ataque supernova");
                empiezaTramo("supernova");
            });
            despues("supernova", 118, this::terminaTramo);
            paso("al cierre", () -> true, () -> orden("moonlight aelyra ataque cierre"));
            tramoDe("cierre", null, 300);
            paso("cae", () -> true, () -> {
                jefa().hurt(santuario.damageSources().genericKill(), Float.MAX_VALUE);
                empiezaTramo("desenlace");
            });
            paso("termina el desenlace", () -> es(Estado.VICTORIA) && rey() == null, () -> {
                terminaTramo();
                orden("moonlight santuario cerrar");
                nadaQueda("tras medir");
                que(java.util.stream.StreamSupport.stream(santuario.getAllEntities().spliterator(), false).allMatch(e -> e instanceof ServerPlayer), "quedó algo en el santuario");
            });
        }

        // Muchas peleas seguidas: ni criaturas, ni memoria que crezca.
        for (int van = 1; van <= 16; van++) {
            int esta = van;
            hasta(van % 4 == 0 ? Acto.SELLOS : Acto.AGOTADA, List.of("Carga0", "Carga1", "Carga2", "Carga3"));
            paso("cae la número " + van, () -> true, () -> jefa().hurt(santuario.damageSources().genericKill(), Float.MAX_VALUE));
            paso("se cierra la número " + van, () -> es(Estado.VICTORIA), () -> {
                orden("moonlight santuario cerrar");
                nadaQueda("tras la número " + esta);
                que(java.util.stream.StreamSupport.stream(santuario.getAllEntities().spliterator(), false).allMatch(e -> e instanceof ServerPlayer), "quedó algo en el santuario");
                for (var cola : canales.values()) cola.outboundMessages().clear();
                for (var quien : grupo) quien.getInventory().clearContent();
                if (esta == 4) memoriaAntes = memoria();
                if (esta == 16) {
                    double ahora = memoria();
                    System.out.println(String.format(java.util.Locale.ROOT, "CARGA|memoria|tras 4 peleas %.1f MB, tras 16 %.1f MB", memoriaAntes, ahora));
                    que(ahora - memoriaAntes < 40, "la memoria crece: " + memoriaAntes + " a " + ahora);
                }
            });
        }

        // Todos a la vez.
        hasta(Acto.AGOTADA, List.of("Carga0", "Carga1", "Carga2", "Carga3"));
        paso("mueren los cuatro en el mismo tick", () -> true, () -> {
            tickMarca = grupo.stream().mapToLong(quien -> Acceso.victorias(servidor, quien.getUUID())).sum();
            for (var quien : grupo) matar(quien);
        });
        paso("se pierde", () -> es(Estado.DORMIDO), () -> {
            nadaQueda("tras morir todos");
            que(grupo.stream().mapToLong(quien -> Acceso.victorias(servidor, quien.getUUID())).sum() == tickMarca, "nadie gana al morir todos");
        });
        // El último golpe y la muerte de todos, en el mismo tick y en los dos órdenes.
        for (boolean primeroElla : new boolean[] {true, false}) {
            hasta(Acto.AGOTADA, List.of("Carga0", "Carga1"));
            paso("cae ella " + (primeroElla ? "primero" : "después") + ", y todos con ella", () -> true, () -> {
                tickMarca = Acceso.victorias(servidor, persona(0).getUUID());
                if (primeroElla) jefa().hurt(santuario.damageSources().genericKill(), Float.MAX_VALUE);
                for (var quien : grupo) matar(quien);
                if (!primeroElla && Encuentro.actual() != null) jefa().hurt(santuario.damageSources().genericKill(), Float.MAX_VALUE);
            });
            paso("queda claro qué pasó", () -> es(Estado.DORMIDO) || es(Estado.VICTORIA), () -> {});
            paso("y se cierra", () -> es(Estado.DORMIDO), () -> {
                long gano = Acceso.victorias(servidor, persona(0).getUUID()) - tickMarca;
                System.out.println("SANTUARIO empate, ella " + (primeroElla ? "primero" : "después") + ": victorias " + gano);
                que(gano == 1, "si ella cayó, vale para quienes cayeron con ella: " + gano);
                nadaQueda("tras el empate");
            });
        }
        // Con keepInventory, en el santuario tampoco se duplica nada.
        hasta(Acto.ECLIPSE, List.of("Carga0", "Carga1"));
        paso("muere guardando sus cosas", () -> true, () -> {
            orden("gamerule keepInventory true");
            limpiarAltar();
            persona(1).getInventory().setItem(12, new ItemStack(Items.DIAMOND, 7));
            Cosmeticos.vestir(persona(1), new ItemStack(Reliquias.CORONA.get()));
            matar(persona(1));
            grupo.set(1, renacer(persona(1)));
        });
        despues("las conserva", 60, () -> {
            que(tiene(persona(1), () -> Items.DIAMOND) == 7 && Cosmeticos.de(persona(1)).corona().is(Reliquias.CORONA.get()), "se quedan con la persona");
            que(enAltar(Items.DIAMOND, persona(1)) == 0 && enAltar(Reliquias.CORONA.get(), persona(1)) == 0, "y no también en el altar");
            orden("gamerule keepInventory false");
            orden("moonlight santuario cerrar");
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, false);
            moonlight.cielo.mar.Islas.preparar(mar);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 4; z++) mar.setChunkForced(x, z, true);
        });
        // La única salida del mar: ni a mano ni con explosiones, y si faltaba, vuelve.
        var llegada = moonlight.cielo.mar.Islas.LLEGADA;
        java.util.function.BooleanSupplier entero = () -> {
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                if (Mar.esMarco(x, z) && !mar.getBlockState(llegada.offset(x, 0, z)).is(Mar.MARCO.get())) return false;
                if (Math.abs(x) <= 1 && Math.abs(z) <= 1 && !mar.getBlockState(llegada.offset(x, 0, z)).is(Mar.PORTAL.get())) return false;
            }
            return true;
        };
        despues("el portal de vuelta no se rompe", 40, () -> {
            que(entero.getAsBoolean(), "está completo");
            var quien = persona(0);
            llevar(quien, mar, Vec3.atBottomCenterOf(llegada.offset(4, 0, 0)));
            quien.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) if (Mar.esMarco(x, z)) quien.gameMode.destroyBlock(llegada.offset(x, 0, z));
            que(entero.getAsBoolean(), "a mano no se rompe");
            mar.explode(null, llegada.getX() + 3.5, llegada.getY() + 0.5, llegada.getZ() + 0.5, 6, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
            que(entero.getAsBoolean(), "ni con dinamita");
            mar.setBlockAndUpdate(llegada.offset(2, 0, 0), Blocks.AIR.defaultBlockState());
            que(!entero.getAsBoolean(), "roto en un mundo de antes, estaba apagado");
            quien.setInvulnerable(true);
            for (int n = 0; n < 101 && !entero.getAsBoolean(); n++) {
                quien.tickCount++;
                quien.doTick();
            }
            que(entero.getAsBoolean(), "y se arregla solo");
        });
        // El servidor se cierra cuando ya se rompieron dos de los cuatro cristales.
        var ofrenda = moonlight.cielo.mar.Islas.ALTAR;
        var cristales = List.of(ofrenda.offset(3, 0, 0), ofrenda.offset(-3, 0, 0), ofrenda.offset(0, 0, 3), ofrenda.offset(0, 0, -3));
        paso("empieza la ofrenda del Eclipse", () -> true, () -> {
            for (var cual : cristales) mar.setBlockAndUpdate(cual, Mar.CRISTAL_ECLIPSE.get().defaultBlockState());
            moonlight.cielo.castillo.Ritual.eclipse(mar, ofrenda, cristales);
        });
        despues("se corta a la mitad", 70, () -> {
            que(cristales.stream().filter(cual -> mar.getBlockState(cual).is(Mar.CRISTAL_ECLIPSE.get())).count() == 2, "ya se rompieron dos");
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.server.ServerStoppingEvent(servidor));
            que(cristales.stream().allMatch(cual -> mar.getBlockState(cual).is(Mar.CRISTAL_ECLIPSE.get())), "los cristales vuelven");
            que(!moonlight.cielo.castillo.Ritual.hay(ofrenda), "y no queda nada a medias");
            for (var cual : cristales) mar.setBlockAndUpdate(cual, Blocks.AIR.defaultBlockState());
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 4; z++) mar.setChunkForced(x, z, false);
            System.out.println("SANTUARIO vuelta 10 completa");
            servidor.halt(false);
        });
    }

    // ------------------------------------------------------------- la progresión aprobada en la aelyra.20

    private List<moonlight.cielo.mar.Eclipse> eclipses() {
        return mar.getEntitiesOfClass(moonlight.cielo.mar.Eclipse.class, new AABB(moonlight.cielo.mar.Islas.ALTAR).inflate(80), Entity::isAlive);
    }

    private long cristalesPuestos() {
        return moonlight.cielo.mar.AltarBloque.cristales(mar, moonlight.cielo.mar.Islas.ALTAR).size();
    }

    private boolean ofrenda() {
        return mar.getBlockState(moonlight.cielo.mar.Islas.ALTAR).getValue(moonlight.cielo.mar.AltarBloque.OFRENDA);
    }

    private static int mapas(ServerPlayer quien) {
        return quien.getInventory().countItem(Items.FILLED_MAP);
    }

    /** El mapa del rey, los cristales y el corazón del Eclipse, el mineral con toque de seda y el aviso antes de dormir. */
    private void undecima() {
        var ofrecen = moonlight.cielo.mar.Islas.ALTAR;
        paso("se prepara el Mar", () -> true, () -> {
            servidor.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            moonlight.cielo.mar.Islas.preparar(mar);
            for (int x = -2; x <= 2; x++) for (int z = 0; z <= 6; z++) mar.setChunkForced(x, z, true);
            grupo.clear();
            for (var nombre : List.of("Mapa0", "Mapa1", "Mapa2")) {
                grupo.add(persona(nombre));
                persona(grupo.size() - 1).getInventory().clearContent();
                llevar(persona(grupo.size() - 1), mar, Vec3.atBottomCenterOf(ofrecen.offset(0, 0, -6)));
                persona(grupo.size() - 1).setInvulnerable(true);
            }
        });
        // --- el Moon King
        despues("el rey cae la primera vez", 40, () -> {
            for (int van = 0; van < 2; van++) {
                var rey = moonlight.cielo.criatura.Criaturas.REY.get().create(mar);
                rey.moveTo(0, 90, 40, 0, 0);
                mar.addFreshEntity(rey);
                for (int n = 0; n <= van; n++) {
                    rey.invulnerableTime = 0;
                    rey.hurt(mar.damageSources().playerAttack(persona(n)), 5);
                }
                rey.hurt(mar.damageSources().genericKill(), Float.MAX_VALUE);
                que(rey.isDeadOrDying(), "cayó");
            }
        });
        despues("cada uno su mapa", 60, () -> {
            System.out.println("SANTUARIO mapas: " + grupo.stream().map(SantuarioPrueba::mapas).toList());
            que(mapas(persona(0)) == 1 && mapas(persona(1)) == 1 && mapas(persona(2)) == 0, "uno por persona, solo la primera vez, y solo a quien peleó");
            var mapa = persona(0).getInventory().items.stream().filter(m -> m.is(Items.FILLED_MAP)).findFirst().orElseThrow();
            var marcas = mapa.get(net.minecraft.core.component.DataComponents.MAP_DECORATIONS);
            que(marcas != null && marcas.decorations().size() == 1, "marca un lugar");
            var marca = marcas.decorations().values().iterator().next();
            que(Math.hypot(marca.x() - altar.getX(), marca.z() - altar.getZ()) < 1500, "y es el de unas ruinas: " + marca.x() + ", " + marca.z() + ", con el altar en " + altar);
            for (var quien : grupo) quien.getInventory().clearContent();
        });
        // --- los cristales
        paso("la ofrenda de cuatro cristales", () -> true, () -> {
            mar.setBlockAndUpdate(ofrecen, Mar.ALTAR.get().defaultBlockState().setValue(moonlight.cielo.mar.AltarBloque.VENCIDO, true));
            for (var lado : Direction.Plane.HORIZONTAL) mar.setBlockAndUpdate(ofrecen.relative(lado, 4), Mar.CRISTAL_ECLIPSE.get().defaultBlockState());
            tocar(persona(0), ofrecen);
        });
        paso("el Eclipse viene", () -> !eclipses().isEmpty(), () -> {
            que(cristalesPuestos() == 0 && ofrenda(), "el altar guarda la ofrenda");
            tocar(persona(0), ofrecen);
            que(eclipses().size() == 1, "tocarlo de nuevo no trae otro");
            for (var quien : grupo) alMar(quien);
        });
        paso("se va sin que lo venzan", () -> eclipses().isEmpty(), () -> {
            que(cristalesPuestos() == 4 && !ofrenda(), "los cuatro cristales vuelven: " + cristalesPuestos());
            que(mar.getBlockState(ofrecen).getValue(moonlight.cielo.mar.AltarBloque.VENCIDO), "y el altar sigue pidiendo cristales, no un bloque lunar");
            llevar(persona(0), mar, Vec3.atBottomCenterOf(ofrecen.offset(0, 0, -6)));
            tocar(persona(0), ofrecen);
        });
        paso("vuelve con los mismos", () -> !eclipses().isEmpty(), () -> {
            que(cristalesPuestos() == 0 && ofrenda(), "ofrecidos otra vez");
            // Alguien tapa un lugar: entonces no vuelve ninguno, y es el altar el que lo recuerda.
            mar.setBlockAndUpdate(ofrecen.relative(Direction.EAST, 4), Blocks.STONE.defaultBlockState());
            alMar(persona(0));
        });
        paso("se va con un lugar tapado", () -> eclipses().isEmpty(), () -> {
            que(cristalesPuestos() == 0 && ofrenda(), "no aparece ninguno a medias");
            mar.setBlockAndUpdate(ofrecen.relative(Direction.EAST, 4), Blocks.AIR.defaultBlockState());
            for (int n = 0; n < 2; n++) llevar(persona(n), mar, Vec3.atBottomCenterOf(ofrecen.offset(0, 0, -6)));
            tocar(persona(0), ofrecen);
            que(eclipses().size() == 1, "vuelve sin pagar de nuevo");
        });
        // --- el corazón
        despues("cae el Eclipse", 30, () -> {
            // Mapa2 enciende una estrella y se va; Mapa1 tiene el inventario lleno; Mapa0 solo está ahí.
            var farol = BlockPos.betweenClosedStream(ofrecen.offset(-24, 0, -24), ofrecen.offset(24, 8, 24)).filter(d -> mar.getBlockState(d).is(Mar.FAROL.get())).map(BlockPos::immutable).findFirst().orElseThrow();
            llevar(persona(2), mar, Vec3.atBottomCenterOf(farol.offset(1, 0, 0)));
            tocar(persona(2), farol);
            alMar(persona(2));
            for (int n = 0; n < 36; n++) persona(1).getInventory().setItem(n, new ItemStack(Items.DIRT, 64));
            for (int n = 0; n < 4 && !eclipses().isEmpty(); n++) for (var cada : eclipses()) cada.hurt(mar.damageSources().genericKill(), Float.MAX_VALUE);
            que(eclipses().isEmpty(), "cayó");
            que(!ofrenda() && cristalesPuestos() == 0, "ahora sí se gastaron");
        });
        despues("el corazón es de cada uno", 60, () -> {
            que(tiene(persona(0), Mar.CORAZON) == 1 && tiene(persona(2), Mar.CORAZON) == 1, "uno para quien estaba y uno para quien ayudó y se fue");
            que(tiene(persona(1), Mar.CORAZON) == 0 && Acceso.debe(servidor, persona(1).getUUID(), Mar.CORAZON.get()) == 1, "al que no le cabe, le espera");
            que(mar.getEntitiesOfClass(ItemEntity.class, new AABB(ofrecen).inflate(80), o -> o.getItem().is(Mar.CORAZON.get())).isEmpty(), "no queda ninguno en el suelo");
            persona(1).getInventory().setItem(5, ItemStack.EMPTY);
        });
        despues("y le llega al hacer espacio", 60, () -> {
            que(tiene(persona(1), Mar.CORAZON) == 1 && Acceso.debe(servidor, persona(1).getUUID(), Mar.CORAZON.get()) == 0, "uno, una vez");
            tocar(persona(0), ofrecen);
            que(eclipses().isEmpty() && !moonlight.cielo.castillo.Ritual.hay(ofrecen), "sin cristales no vuelve");
            for (int x = -2; x <= 2; x++) for (int z = 0; z <= 6; z++) mar.setChunkForced(x, z, false);
        });
        // --- el mineral con toque de seda
        var tierra = servidor.overworld();
        var crater = new BlockPos(200, tierra.getMinBuildHeight() + 20, 200);
        paso("un mineral de cometa en su cráter", () -> true, () -> {
            for (int x = 11; x <= 14; x++) for (int z = 11; z <= 14; z++) tierra.setChunkForced(x, z, true);
        });
        despues("con toque de seda recuerda su cometa", 40, () -> {
            var quien = persona(0);
            var memoria = moonlight.cielo.Memoria.de(servidor);
            for (var d : BlockPos.betweenClosed(crater.offset(-3, 0, -3), crater.offset(3, 3, 3))) tierra.setBlockAndUpdate(d, Blocks.AIR.defaultBlockState());
            for (var d : BlockPos.betweenClosed(crater.offset(-3, -1, -3), crater.offset(3, -1, 3))) tierra.setBlockAndUpdate(d, Blocks.STONE.defaultBlockState());
            memoria.abrio(crater);
            int suyo = memoria.cometaDe(crater);
            que(suyo > 0, "el cráter tiene número");
            llevar(quien, tierra, Vec3.atBottomCenterOf(crater.offset(2, 0, 0)));
            quien.getInventory().clearContent();
            var pico = new ItemStack(Items.DIAMOND_PICKAXE);
            pico.enchant(servidor.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
            quien.getInventory().setItem(0, pico);
            quien.getInventory().selected = 0;
            tierra.setBlockAndUpdate(crater, moonlight.cielo.Registro.MINERAL_COMETA.get().defaultBlockState());
            quien.gameMode.destroyBlock(crater);
            var mineral = sueltos(tierra, crater, moonlight.cielo.Registro.MINERAL_COMETA_OBJETO.get());
            que(mineral.size() == 1 && Integer.valueOf(suyo).equals(mineral.getFirst().get(moonlight.cielo.Registro.COMETA.get())), "el bloque sale con su número: " + mineral);
            // Otro cometa cae ahí mismo: el mineral que se pone sigue siendo del suyo.
            memoria.caidos(9_000_000);
            memoria.caidos(9_000_001);
            memoria.abrio(crater);
            int otro = memoria.cometaDe(crater);
            que(otro != suyo, "es otro cometa");
            quien.getInventory().setItem(0, mineral.getFirst().copy());
            tocar(quien, crater.below());
            que(tierra.getBlockState(crater).is(moonlight.cielo.Registro.MINERAL_COMETA.get()), "quedó puesto");
            quien.getInventory().setItem(0, new ItemStack(Items.DIAMOND_PICKAXE));
            quien.gameMode.destroyBlock(crater);
            var trozos = sueltos(tierra, crater, moonlight.cielo.Registro.FRAGMENTO_COMETA.get());
            que(!trozos.isEmpty() && trozos.stream().allMatch(t -> Integer.valueOf(suyo).equals(t.get(moonlight.cielo.Registro.COMETA.get()))), "los fragmentos son del primero, no del cráter nuevo: " + trozos);
            // Uno que no recuerda nada tampoco aprende del cráter.
            quien.getInventory().setItem(0, new ItemStack(moonlight.cielo.Registro.MINERAL_COMETA_OBJETO.get()));
            tocar(quien, crater.below());
            quien.getInventory().setItem(0, new ItemStack(Items.DIAMOND_PICKAXE));
            quien.gameMode.destroyBlock(crater);
            que(sueltos(tierra, crater, moonlight.cielo.Registro.FRAGMENTO_COMETA.get()).stream().allMatch(t -> t.get(moonlight.cielo.Registro.COMETA.get()) == null), "sin número sigue sin número");
        });
        // --- dormir
        paso("se acuesta en la Noche del Cometa", () -> true, () -> {
            var quien = persona(0);
            quien.setInvulnerable(true);
            var cama = crater.offset(0, 0, 1);
            tierra.setBlockAndUpdate(cama, Blocks.RED_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
            llevar(quien, tierra, Vec3.atBottomCenterOf(cama.above()));
            var ciclo = moonlight.cielo.Memoria.de(servidor).ciclo(tierra.getDayTime());
            long dia = moonlight.cielo.logica.Ciclo.dia(tierra.getDayTime());
            while (ciclo.noche(dia * 24000) != ciclo.largo()) dia++;
            tierra.setDayTime(dia * 24000 + 13500);
            tierra.updateSkyBrightness();
            que(Cometa.seLaPierde(servidor), "es la noche del cometa");
            var primera = quien.startSleepInBed(cama);
            que(primera.left().isPresent() && !quien.isSleeping(), "la primera vez se le avisa y no se acuesta: " + primera);
            var segunda = quien.startSleepInBed(cama);
            que(segunda.right().isPresent() && quien.isSleeping(), "si insiste, duerme: " + segunda);
            quien.stopSleepInBed(true, true);
            tierra.setDayTime(dia * 24000 + 19000);
            tierra.updateSkyBrightness();
            que(!Cometa.seLaPierde(servidor) && quien.startSleepInBed(cama).right().isPresent(), "cuando ya cayó, no se avisa nada");
            quien.stopSleepInBed(true, true);
            for (int x = 11; x <= 14; x++) for (int z = 11; z <= 14; z++) tierra.setChunkForced(x, z, false);
            System.out.println("SANTUARIO vuelta 11 completa");
            servidor.halt(false);
        });
    }

    // ------------------------------------------------------------- Eternal Eclipse, en la aelyra.21

    private net.minecraft.world.entity.monster.Zombie saco;

    /** Un tick de esa persona: las de prueba no avanzan solas. */
    private static void vive(ServerPlayer quien) {
        // Se queda en su lugar: con el empujón de cada golpe terminaría lejos del saco, y a más de seis bloques ya no es cuerpo a cuerpo.
        var donde = quien.position();
        quien.tickCount++;
        quien.doTick();
        quien.setPos(donde);
        quien.setDeltaMovement(Vec3.ZERO);
    }

    /** Espera tantos ticks con esas personas avanzando. */
    private void viven(String que, int ticks, java.util.function.Supplier<ServerPlayer[]> quienes, Runnable hacer) {
        paso("empieza: " + que, () -> true, () -> marca = servidor.getTickCount());
        paso(que, () -> {
            for (var quien : quienes.get()) vive(quien);
            return servidor.getTickCount() - marca >= ticks;
        }, hacer);
    }

    /** Quien recién entra o renace no recibe daño por 60 ticks: eso es de Minecraft, y aquí se pasa de una vez. */
    private static void sinGracia(ServerPlayer quien) {
        for (int n = 0; n < 61; n++) quien.tick();
    }

    /** Cuánto le quita de verdad ese golpe. */
    private static float recibe(LivingEntity quien, net.minecraft.world.damagesource.DamageSource como, float cuanto) {
        quien.invulnerableTime = 0;
        float antes = quien.getHealth() + quien.getAbsorptionAmount();
        quien.hurt(como, cuanto);
        return antes - quien.getHealth() - quien.getAbsorptionAmount();
    }

    private static boolean casi(double a, double b) {
        return Math.abs(a - b) < 0.02;
    }

    private void prepararCombate(ServerPlayer quien, Item mano) {
        fuerte(quien);
        quien.getInventory().clearContent();
        enMano(quien, mano);
        Cosmeticos.vestir(quien, new ItemStack(Reliquias.CORONA.get()));
        llevar(quien, mar, Vec3.atBottomCenterOf(altar.south(4)));
    }

    private net.minecraft.world.damagesource.DamageSource delSaco() {
        return mar.damageSources().mobAttack(saco);
    }

    private net.minecraft.world.damagesource.DamageSource flechaDelSaco() {
        var flecha = new net.minecraft.world.entity.projectile.Arrow(mar, saco, new ItemStack(Items.ARROW), null);
        return mar.damageSources().arrow(flecha, saco);
    }

    /** Las tres marcas, alternando, con sus esperas de verdad. */
    private void tresMarcas() {
        for (int n = 0; n < 3; n++) {
            boolean vuela = n % 2 == 0;
            viven("puede la defensa " + n, 71, () -> new ServerPlayer[] {ana}, () -> {
                moonlight.cielo.celestial.Juramento.intentar(ana, vuela ? 1 : 2);
                ana.setHealth(200);
                float quita = recibe(ana, vuela ? flechaDelSaco() : delSaco(), 10);
                que(casi(quita, 6), "evita cuatro: " + quita);
            });
        }
        viven("puede la unión", 71, () -> new ServerPlayer[] {ana}, () -> {});
    }

    private void duodecima() {
        paso("prepara el estanque", () -> true, () -> {
            servidor.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, true);
            ana = persona("Ana");
            beto = persona("SinVencer");
            for (var quien : List.of(ana, beto)) alMar(quien);
            que(!moonlight.cielo.celestial.Juramento.conoce(ana), "todavía no sabe nada");
        });
        despues("se abre para el secreto", 20, () -> abrirCon(ana));
        paso("entran al secreto", () -> es(Estado.ABIERTO), () -> {
            entran(ana, beto);
            for (var quien : List.of(ana, beto)) {
                quien.getInventory().clearContent();
                quien.getInventory().setItem(20, new ItemStack(Reliquias.CORONA.get()));
            }
            toca(ana, Recuerdos.ESTANQUE, 2);
        });
        // Sin alma, quitándosela en el camino, y con todo.
        for (int caso = 0; caso < 3; caso++) {
            int va = caso;
            despues("lanza la piedra, caso " + va, va == 0 ? Recuerdos.ORILLA + 5 : Recuerdos.NOVENA + 5, () -> {
                if (va > 0) ana.getInventory().setItem(21, new ItemStack(Castillos.ALMA.get()));
                toca(ana, Recuerdos.ESTANQUE, 2);
            });
            despues("antes del noveno rebote, caso " + va, 110, () -> {
                que(!moonlight.cielo.celestial.Juramento.conoce(ana), "antes del rebote no");
                if (va == 1) ana.getInventory().setItem(21, ItemStack.EMPTY);
            });
            despues("después del noveno rebote, caso " + va, 12, () -> {
                que(moonlight.cielo.celestial.Juramento.conoce(ana) == (va == 2), "caso " + va + ": " + moonlight.cielo.celestial.Juramento.conoce(ana));
                if (va == 2) que(tiene(ana, Castillos.ALMA) == 1 && tiene(ana, Reliquias.CORONA) == 1, "no se gasta nada");
            });
        }
        despues("afuera", 5, () -> {
            que(!moonlight.cielo.celestial.Juramento.conoce(beto), "el otro no se entera");
            orden("moonlight santuario cerrar");
        });
        // --- las defensas
        despues("el saco", 40, () -> {
            saco = EntityType.ZOMBIE.create(mar);
            saco.setNoAi(true);
            saco.setPersistenceRequired();
            saco.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            saco.setHealth(1000);
            saco.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(Items.STONE_BUTTON));
            saco.moveTo(altar.getX() + 0.5, altar.getY(), altar.getZ() + 6.5, 180, 0);
            mar.addFreshEntity(saco);
            for (var quien : List.of(ana, beto)) prepararCombate(quien, Reliquias.LUNARIS.get());
            moonlight.cielo.celestial.Juramento.intentar(beto, 2);
            que(casi(recibe(beto, delSaco(), 10), 10), "sin el secreto la corona no hace nada");
        });
        viven("la guardia", 20, () -> new ServerPlayer[] {ana}, () -> {
            moonlight.cielo.celestial.Juramento.intentar(ana, 2);
            float antes = saco.getHealth();
            que(casi(recibe(ana, mar.damageSources().indirectMagic(saco, saco), 10), 10) && casi(recibe(ana, mar.damageSources().explosion(null, saco), 10), 10), "ni magia ni explosiones");
            que(saco.getHealth() == antes, "y no gastan la defensa");
            saco.invulnerableTime = 0;
            que(casi(recibe(ana, delSaco(), 10), 6), "cuerpo a cuerpo");
            que(saco.getHealth() < antes, "devuelve un poco");
            moonlight.cielo.celestial.Juramento.intentar(ana, 2);
            moonlight.cielo.celestial.Juramento.intentar(ana, 1);
            que(casi(recibe(ana, delSaco(), 10), 10) && casi(recibe(ana, flechaDelSaco(), 10), 10), "no se puede repetir antes de tiempo");
            // Quitarse la corona y ponérsela, o salir y volver, no borra la espera.
            ana.setData(Cosmeticos.LLEVA, Cosmeticos.NADA);
            vive(ana);
            Cosmeticos.vestir(ana, new ItemStack(Reliquias.CORONA.get()));
            moonlight.cielo.celestial.Juramento.intentar(ana, 2);
            que(casi(recibe(ana, delSaco(), 10), 10), "tampoco cambiándose la corona");
            ana = volver(ana);
            prepararCombate(ana, Reliquias.LUNARIS.get());
            sinGracia(ana);
            moonlight.cielo.celestial.Juramento.intentar(ana, 2);
            que(casi(recibe(ana, delSaco(), 10), 10), "ni reconectándose");
        });
        // --- la unión y la deuda, con la espada
        tresMarcas();
        var golpeNormal = new float[1];
        paso("se abre con la unión", () -> true, () -> {
            saco.setHealth(1000);
            float antes = saco.getHealth();
            ana.attack(saco);
            golpeNormal[0] = antes - saco.getHealth();
            que(golpeNormal[0] > 5, "el golpe de siempre: " + golpeNormal[0]);
            // Una flecha de antes no cobra.
            dardo = flechaDe(ana);
            moonlight.cielo.celestial.Juramento.intentar(ana, 3);
            que(casi(recibe(ana, delSaco(), 12), 4), "la unión evita ocho");
            que(casi(recibe(ana, delSaco(), 10), 8), "con las alas abiertas, un 20 % menos");
            que(sono(ana, "ee_juramento") == 1 && sono(beto, "ee_juramento") == 0, "la primera vez se oye el juramento, y solo quien las abrió");
            que(logro(ana, "equilibrio") && !logro(beto, "equilibrio"), "y el logro es solo suyo");
            que(moonlight.cielo.celestial.Juramento.ultimoPliego(ana) && !moonlight.cielo.celestial.Juramento.ultimoPliego(beto), "y solo a esa persona se le abre el último pliego");
        });
        viven("la deuda", 25, () -> new ServerPlayer[] {ana}, () -> {
            float suelta = recibe(saco, mar.damageSources().arrow(dardo, ana), 10);
            que(casi(suelta, sinDeuda(10)), "la flecha de antes pega como siempre: " + suelta);
            // Una vaca al frente y el saco en el barrido: rozarlo no cobra.
            var vaca = EntityType.COW.create(mar);
            vaca.setNoAi(true);
            vaca.moveTo(saco.getX() + 0.6, saco.getY(), saco.getZ(), 0, 0);
            mar.addFreshEntity(vaca);
            ana.setOnGround(true);
            saco.invulnerableTime = 0;
            ana.attack(vaca);
            vaca.discard();
        });
        viven("cobra una vez", 25, () -> new ServerPlayer[] {ana}, () -> {
            saco.invulnerableTime = 0;
            float antes = saco.getHealth();
            ana.attack(saco);
            float quita = antes - saco.getHealth();
            que(Math.abs(quita - (golpeNormal[0] * 1.15F + 4)) < 0.1, "un 15 % más cuatro: " + golpeNormal[0] + " y " + quita);
        });
        viven("la segunda, normal", 25, () -> new ServerPlayer[] {ana}, () -> {
            saco.invulnerableTime = 0;
            float antes = saco.getHealth();
            ana.attack(saco);
            que(Math.abs(antes - saco.getHealth() - golpeNormal[0]) < 0.1, "ya no queda deuda");
        });
        // --- en recarga la unión defiende pero no abre
        tresMarcas();
        paso("en recarga", () -> true, () -> {
            moonlight.cielo.celestial.Juramento.intentar(ana, 3);
            que(casi(recibe(ana, delSaco(), 12), 4) && casi(recibe(ana, delSaco(), 10), 10), "defiende, pero las alas esperan");
        });
        viven("pasa la recarga", 1850, () -> new ServerPlayer[] {ana}, () -> enMano(ana, Reliquias.ARCO.get()));
        // --- con el arco
        tresMarcas();
        paso("se abre con el arco", () -> true, () -> {
            moonlight.cielo.celestial.Juramento.intentar(ana, 3);
            recibe(ana, delSaco(), 12);
            dardo = flechaDe(ana);
            var otra = flechaDe(ana);
            float quita = recibe(saco, mar.damageSources().arrow(dardo, ana), 10), despues = recibe(saco, mar.damageSources().arrow(otra, ana), 10);
            que(sono(ana, "ee_juramento") == 1, "la segunda vez ya no se oye");
            que(Math.abs(quita - (sinDeuda(10) * 1.15F + 4)) < 0.1 && casi(despues, sinDeuda(10)), "la primera flecha cobra y la segunda no: " + quita + " y " + despues);
        });
        // --- la tregua
        viven("otra recarga", 1850, () -> new ServerPlayer[] {ana}, () -> {});
        tresMarcas();
        paso("se abre para esperar", () -> true, () -> {
            moonlight.cielo.celestial.Juramento.intentar(ana, 3);
            recibe(ana, delSaco(), 12);
            ana.setHealth(100);
            ana.getFoodData().setFoodLevel(10);
        });
        viven("todavía no cura", 170, () -> new ServerPlayer[] {ana}, () -> que(casi(ana.getHealth(), 100), "antes de tiempo no: " + ana.getHealth()));
        viven("la tregua cura una vez", 40, () -> new ServerPlayer[] {ana}, () -> que(casi(ana.getHealth(), 102), "un corazón: " + ana.getHealth()));
        // --- contra Aelyra, cuya vida va en otra escala
        viven("la recarga para ella", 1850, () -> new ServerPlayer[] {ana}, () -> enMano(ana, Reliquias.ARCO.get()));
        tresMarcas();
        paso("la deuda contra Aelyra", () -> true, () -> {
            var ella = moonlight.cielo.celestial.Celestial.AELYRA.get().create(mar);
            ella.moveTo(ana.getX(), ana.getY() + 30, ana.getZ());
            float normal = recibe(ella, mar.damageSources().arrow(flechaDe(ana), ana), 10);
            moonlight.cielo.celestial.Juramento.intentar(ana, 3);
            recibe(ana, delSaco(), 12);
            float cobra = recibe(ella, mar.damageSources().arrow(flechaDe(ana), ana), 10);
            que(normal > 0 && Math.abs(cobra - normal * 1.15F - 2) < 0.05, "con 2000 de vida, cuatro puntos son dos de los suyos: " + normal + " y " + cobra);
            ella.discard();
        });
        // --- cortes a la mitad
        viven("una recarga más", 1850, () -> new ServerPlayer[] {ana}, () -> {});
        tresMarcas();
        paso("muere con las alas abiertas", () -> true, () -> {
            moonlight.cielo.celestial.Juramento.intentar(ana, 3);
            float primero = recibe(ana, delSaco(), 12), segundo = recibe(ana, delSaco(), 10);
            que(casi(primero, 4) && casi(segundo, 8), "estaban abiertas: " + primero + " y " + segundo);
            que(callaron(ana) == 0, "todavía no se corta nada");
            ana.getInventory().clearContent();
            matar(ana);
            ana = renacer(ana);
            prepararCombate(ana, Reliquias.LUNARIS.get());
            sinGracia(ana);
            que(casi(recibe(ana, delSaco(), 10), 10), "murió: ya no la cubren");
            que(moonlight.cielo.celestial.Juramento.conoce(ana) && moonlight.cielo.celestial.Juramento.ultimoPliego(ana), "pero el secreto y el pliego quedan");
            que(callaron(ana) == 0, "no sonaba el juramento: no había nada que callar");
        });
        tresMarcas();
        paso("tampoco se salta la recarga", () -> true, () -> {
            moonlight.cielo.celestial.Juramento.intentar(ana, 3);
            float primero = recibe(ana, delSaco(), 12), segundo = recibe(ana, delSaco(), 10);
            que(casi(primero, 4) && casi(segundo, 10), "morir no la reinicia: " + primero + " y " + segundo + ", con " + ana.getHealth() + " de vida");
            // Órdenes sin sentido, y muchas juntas.
            for (int n = -5; n < 300; n++) moonlight.cielo.celestial.Juramento.intentar(ana, n);
            // El comando de prueba lo deja como el primer día.
            servidor.getCommands().performPrefixedCommand(ana.createCommandSourceStack().withPermission(2).withSuppressedOutput(), "moonlight santuario juramento");
            que(!moonlight.cielo.celestial.Juramento.ultimoPliego(ana), "con el comando se vuelve a estrenar");
            antesOyo = sono(ana, "ee_juramento");
        });
        tresMarcas();
        paso("cambia de mundo con el juramento a la mitad", () -> true, () -> {
            moonlight.cielo.celestial.Juramento.intentar(ana, 3);
            que(casi(recibe(ana, delSaco(), 12), 4) && sono(ana, "ee_juramento") == antesOyo + 1, "se vuelve a oír");
            llevar(ana, servidor.overworld(), Vec3.atBottomCenterOf(servidor.overworld().getSharedSpawnPos().above(80)));
            que(callaron(ana) == 1, "al cambiar de mundo se calla: " + callaron(ana));
            que(moonlight.cielo.celestial.Juramento.ultimoPliego(ana), "pero ya lo oyó");
            llevar(ana, mar, Vec3.atBottomCenterOf(altar.south(4)));
            saco.discard();
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, false);
            System.out.println("SANTUARIO vuelta 12 completa");
            servidor.halt(false);
        });
    }

    private AbstractArrow dardo;
    private long antesOyo;

    /** Cuántas veces se le pidió a su juego que callara el juramento. */
    private long callaron(ServerPlayer quien) {
        return canales.get(quien.getUUID()).outboundMessages().stream().filter(enviado ->
            enviado instanceof net.minecraft.network.protocol.game.ClientboundStopSoundPacket calla && calla.getName() != null && calla.getName().getPath().equals("ee_juramento")).count();
    }

    /** Una flecha del Plenilunio que sale ahora. */
    private AbstractArrow flechaDe(ServerPlayer quien) {
        var flecha = new net.minecraft.world.entity.projectile.Arrow(mar, quien, new ItemStack(Items.ARROW), new ItemStack(Reliquias.ARCO.get()));
        flecha.setNoGravity(true);
        flecha.moveTo(quien.getX(), quien.getY() + 40, quien.getZ());
        mar.addFreshEntity(flecha);
        return flecha;
    }

    /** Lo que quitan diez puntos de una flecha del Plenilunio al saco, sin nada más. */
    private float sinDeuda(float cuanto) {
        float entra = cuanto * 1.15F, armadura = saco.getArmorValue();
        return entra * (1 - Math.min(20, Math.max(armadura / 5, armadura - 4 * entra / 8)) / 25);
    }

    /** Después de cerrar el servidor. */
    private void decimotercera() {
        paso("tras reiniciar", () -> true, () -> {
            ana = persona("Ana");
            servidor.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            que(moonlight.cielo.celestial.Juramento.conoce(ana), "el secreto sigue");
            que(Cosmeticos.de(ana).corona().is(Reliquias.CORONA.get()), "y la corona puesta");
            fuerte(ana);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, true);
            alMar(ana);
            saco = EntityType.ZOMBIE.create(mar);
            saco.setNoAi(true);
            saco.moveTo(altar.getX() + 0.5, altar.getY(), altar.getZ() + 4.5, 180, 0);
            mar.addFreshEntity(saco);
            enMano(ana, Reliquias.LUNARIS.get());
            sinGracia(ana);
        });
        tresMarcas();
        paso("la recarga también", () -> true, () -> {
            moonlight.cielo.celestial.Juramento.intentar(ana, 3);
            recibe(ana, delSaco(), 12);
            que(casi(recibe(ana, delSaco(), 10), 10), "reiniciar no adelanta las alas");
            que(moonlight.cielo.celestial.Juramento.ultimoPliego(ana), "el último pliego sigue suyo");
        });
        viven("pasa lo que faltaba", 1850, () -> new ServerPlayer[] {ana}, () -> {});
        tresMarcas();
        paso("después de reiniciar no se repite", () -> true, () -> {
            moonlight.cielo.celestial.Juramento.intentar(ana, 3);
            que(casi(recibe(ana, delSaco(), 12), 4) && casi(recibe(ana, delSaco(), 10), 8), "se abren");
            que(sono(ana, "ee_juramento") == 0, "el juramento ya lo había oído antes de reiniciar");
            saco.discard();
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, false);
            System.out.println("SANTUARIO vuelta 13 completa");
            servidor.halt(false);
        });
    }

    // ------------------------------------------------------------- lo que se llevan quienes vencen, en la aelyra.25

    /** Con qué romper de un golpe cualquier bloque del santuario, como alguien bien equipado. */
    private void conPico(ServerPlayer quien, boolean seda) {
        var encantos = servidor.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var pico = new ItemStack(Items.NETHERITE_PICKAXE);
        pico.enchant(encantos.getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY), 5);
        if (seda) pico.enchant(encantos.getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
        quien.getInventory().selected = 1;
        quien.getInventory().setItem(1, pico);
        quien.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DIG_SPEED, 1_000_000, 200));
        quien.setNoGravity(true);
    }

    private static net.minecraft.world.level.block.Block material(String cual) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(moonlight.cielo.MoonLightCielo.id(cual));
    }

    private static net.minecraft.world.level.block.state.properties.IntegerProperty gema() {
        return (net.minecraft.world.level.block.state.properties.IntegerProperty) material("glifo_lunar").getStateDefinition().getProperty("gema");
    }

    private static BlockPos local(int x, int y, int z) {
        return Santuario.CENTRO.offset(x, y, z);
    }

    /** Se para ahí y pica ese bloque como lo haría el juego de cualquiera. Verdadero si lo sacó. */
    private boolean pica(ServerPlayer quien, double desdeX, double desdeY, double desdeZ, BlockPos donde) {
        llevar(quien, santuario, Santuario.centro().add(desdeX, desdeY, desdeZ));
        quien.setOnGround(true);
        var antes = santuario.getBlockState(donde);
        quien.gameMode.handleBlockBreakAction(donde, net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.UP, santuario.getMaxBuildHeight(), 0);
        quien.gameMode.handleBlockBreakAction(donde, net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK, Direction.UP, santuario.getMaxBuildHeight(), 0);
        return santuario.getBlockState(donde) != antes && santuario.isEmptyBlock(donde);
    }

    /** Desde encima. */
    private boolean pica(ServerPlayer quien, int x, int y, int z) {
        return pica(quien, x, y + 1, z, local(x, y, z));
    }

    /** Lo que quedó en el piso, y lo saca. */
    private List<ItemStack> suelto() {
        var hay = santuario.getEntitiesOfClass(ItemEntity.class, new AABB(Santuario.CENTRO).inflate(70));
        var cosas = hay.stream().map(uno -> uno.getItem().copy()).toList();
        hay.forEach(Entity::discard);
        return cosas;
    }

    private List<moonlight.cielo.logica.dominio.Sitio> acabadosDelSantuario() {
        try (var texto = new java.io.BufferedReader(new java.io.InputStreamReader(moonlight.cielo.MoonLightCielo.class.getResourceAsStream("/assets/moonlight_cielo/dominios.txt"), java.nio.charset.StandardCharsets.UTF_8))) {
            return moonlight.cielo.logica.dominio.Sitio.leer(texto).stream().filter(s -> s.zona() == moonlight.cielo.logica.dominio.Sitio.Zona.A).toList();
        } catch (java.io.IOException problema) {
            throw new AssertionError(problema);
        }
    }

    private boolean picaAcabado(ServerPlayer quien, moonlight.cielo.logica.dominio.Sitio sitio) {
        // La cadena se ve de los cuatro lados; se la mira desde el medio de la arena.
        var hacia = sitio.cara() < 6 ? Direction.from3DDataValue(sitio.cara()) : Direction.getNearest(-sitio.x(), 0, -sitio.z());
        return pica(quien, sitio.x() + hacia.getStepX() * 2, sitio.y() - 1, sitio.z() + hacia.getStepZ() * 2, local(sitio.x(), sitio.y(), sitio.z()));
    }

    private int abrioEn;

    /** Entran, la llaman y la vencen sin ayuda de comandos. */
    private void vencer(String cual, Runnable despues) {
        paso("entran " + cual, () -> es(Estado.ABIERTO), () -> {
            entran(ana, beto, caro);
            que(!pica(ana, 20, -1, 5), "antes de pelear no se saca nada");
            ana.getInventory().selected = 8;
            tocar(ana, Santuario.altar());
            que(Tronos.despierta(santuario, Santuario.TRONO), "despierta");
            conPico(ana, false);
            que(!pica(ana, 20, -1, 5), "ni mientras despierta");
        });
        paso("la vencen " + cual, () -> es(Estado.PELEA) && jefa().accion() != Accion.APARICION, () -> {
            for (var quien : List.of(ana, beto, caro)) quien.setInvulnerable(true);
            que(!pica(ana, 20, -1, 5) && Recoleccion.queda(servidor) == -1, "ni peleando");
            jefa().hurt(santuario.damageSources().genericKill(), Float.MAX_VALUE);
        });
        paso("se puede recoger " + cual, () -> Recoleccion.queda(servidor) >= 0, () -> {
            abrioEn = servidor.getTickCount();
            que(es(Estado.VICTORIA) && Recoleccion.queda(servidor) >= 3599, "tres minutos: " + Recoleccion.queda(servidor));
            que(vio(ana, "recoleccion_empieza") >= 1, "se le dice");
        });
        despues("recogen " + cual, 2, despues);
    }

    private void reunir() {
        paso("se reúnen", () -> es(Estado.DORMIDO), () -> {
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mar.setChunkForced((altar.getX() >> 4) + x, (altar.getZ() >> 4) + z, true);
            servidor.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            ana = persona("Reca");
            beto = persona("Recb");
            caro = persona("Recc");
            for (var quien : List.of(ana, beto, caro)) {
                if (quien.isDeadOrDying()) continue;
                alMar(quien);
                conPico(quien, quien == beto);
            }
        });
        despues("la abren", 10, () -> abrirCon(ana));
    }

    private static final int[][] CERRADOS = {{0, -1, 0}, {0, 1, -32}, {0, -1, -35}, {5, 0, -40}, {12, 8, -47}, {25, 3, 25}, {24, 0, 24}, {20, -2, 9}, {49, -1, 0}, {0, -1, 40}, {5, 5, 45}, {45, -1, 2}, {48, -1, 2}, {48, -3, 2}};

    private void recoleccion() {
        reunir();
        vencer("la primera vez", () -> {
            suelto();
            var piso = santuario.getBlockState(local(20, -1, 5));
            que(pica(ana, 20, -1, 5), "el piso se saca");
            var cosas = suelto();
            que(cosas.size() == 1 && cosas.getFirst().is(piso.getBlock().asItem()) && cosas.getFirst().getCount() == 1, "cae uno solo, el suyo: " + cosas);
            que(!pica(beto, 20, -1, 5), "ya no está para nadie más");
            for (var c : CERRADOS) que(!pica(ana, c[0], c[1], c[2]), "sigue cerrado " + java.util.Arrays.toString(c));
            // Un taladro, una herramienta que rompe a la redonda, o cualquiera que no haya picado ese bloque.
            al(ana, 21, 5);
            que(!ana.gameMode.destroyBlock(local(21, -1, 6)) && !santuario.isEmptyBlock(local(21, -1, 6)), "sin picarlo no");
            que(!pica(ana, 0, 0, 0, local(22, -1, 6)), "de lejos no");
            beto.setGameMode(GameType.CREATIVE);
            que(!pica(beto, 21, -1, 6), "en creativo tampoco");
            beto.setGameMode(GameType.SURVIVAL);
            // Poner no se puede.
            al(ana, 21, 7);
            ana.getInventory().selected = 2;
            ana.getInventory().setItem(2, new ItemStack(Items.STONE, 5));
            tocar(ana, local(22, -1, 7));
            que(santuario.isEmptyBlock(local(22, 0, 7)) && ana.getMainHandItem().getCount() == 5, "no se pone nada");
            ana.getInventory().selected = 1;
            // Ni con una explosión, en un lugar que con la mano sí se puede.
            var lejos = local(-24, -1, -8);
            var habia = santuario.getBlockState(lejos);
            santuario.explode(null, lejos.getX() + 0.5, lejos.getY() + 1.5, lejos.getZ() + 0.5, 6, Level.ExplosionInteraction.TNT);
            que(!habia.isAir() && santuario.getBlockState(lejos) == habia, "una explosión no saca nada");
            que(suelto().isEmpty(), "nada de eso soltó algo");
        });
        despues("los glifos y los acabados", 3, () -> {
            int glifos = 0;
            for (int x = -22; x <= 22; x++) for (int z = -22; z <= 22; z++) {
                var estado = santuario.getBlockState(local(x, -1, z));
                if (!estado.is(material("glifo_lunar")) || glifos == 3 || !pica(ana, x, -1, z)) continue;
                var cosas = suelto();
                int gema = estado.getValue(gema());
                var lleva = cosas.getFirst().get(net.minecraft.core.component.DataComponents.BLOCK_STATE);
                que(cosas.size() == 1 && lleva != null && lleva.properties().get("gema").equals(String.valueOf(gema)), "el glifo conserva su gema " + gema + ": " + cosas);
                glifos++;
                ana.getInventory().setItem(20 + glifos, cosas.getFirst());
            }
            que(glifos == 3, "tres glifos: " + glifos);
            for (var cual : moonlight.cielo.logica.dominio.Acabado.values()) {
                var sitio = acabadosDelSantuario().stream().filter(s -> s.modelo().equals(cual.nombre)).findFirst().orElseThrow();
                que(picaAcabado(beto, sitio), "se saca " + sitio);
                var cosas = suelto();
                que(cosas.size() == 1 && cosas.getFirst().get(moonlight.cielo.Marcas.LLEVA.get()) == cual, cual + " va anotado: " + cosas);
                beto.getInventory().setItem(20 + cual.ordinal(), cosas.getFirst());
            }
            // Sin Toque de Seda la linterna suelta lo de siempre.
            var linterna = acabadosDelSantuario().stream().filter(s -> s.modelo().equals("cristal")).skip(1).findFirst().orElseThrow();
            que(picaAcabado(ana, linterna), "la linterna se saca igual");
            var cosas = suelto();
            que(!cosas.isEmpty() && cosas.stream().allMatch(c -> c.is(Items.PRISMARINE_CRYSTALS) && !c.has(moonlight.cielo.Marcas.LLEVA.get())), "y suelta cristales: " + cosas);
        });
        despues("la roca, de a un escalón", 2, () -> {
            int z = 2;
            que(!pica(ana, 47, 0, z, local(47, -1, z)) && !pica(ana, 48, 0, z, local(48, -1, z)), "en desorden no");
            que(pica(ana, 45, 0, z, local(46, -1, z)) && pica(ana, 46, -1, z, local(47, -1, z)) && pica(ana, 46, -1, z, local(47, -2, z)), "los dos primeros escalones");
            que(pica(ana, 47, -2, z, local(48, -1, z)) && pica(ana, 47, -2, z, local(48, -2, z)), "el tercero");
            suelto();
            que(pica(ana, 47, -2, z, local(48, -3, z)), "la roca");
            var cosas = suelto();
            que(cosas.size() == 1 && cosas.getFirst().is(material("roca_celestial_antigua").asItem()), "una roca: " + cosas);
            que(!pica(ana, 48, -3, z, local(48, -4, z)) && !pica(ana, 48, -3, z, local(48, -3, z + 1)) && !pica(ana, 48, -3, z, local(48, -2, z - 1)), "ni el fondo ni las paredes");
        });
        despues("salir y volver", 2, () -> {
            tocar(caro, Santuario.altar());
            que(caro.level() == mar, "sale por el altar");
            tocar(caro, altar);
            que(caro.level() == mar, "y no vuelve a entrar");
            beto = volver(beto);
            que(adentro(beto) && pica(beto, 20, -1, 9), "quien se desconecta y vuelve, sigue");
            suelto();
            matar(ana);
            que(pica(beto, 20, -1, 10), "los demás siguen");
        });
        despues("muerta no vuelve", 5, () -> {
            ana = renacer(ana);
            tocar(ana, altar);
            que(!adentro(ana), "quien muere no vuelve");
            int llevan = servidor.getTickCount() - abrioEn;
            que(Math.abs(Recoleccion.queda(servidor) + llevan - 3600) <= 1, "el tiempo es de todos y corre igual: quedan " + Recoleccion.queda(servidor) + " a los " + llevan);
        });
        paso("se acaba", () -> es(Estado.DORMIDO), () -> {
            int duro = servidor.getTickCount() - abrioEn;
            que(Math.abs(duro - 3600) <= 1, "duró " + duro);
            que(beto.level() == mar && vio(beto, "recoleccion_queda") > 100, "salen todos, y vieron el reloj " + vio(beto, "recoleccion_queda"));
            que(Recoleccion.queda(servidor) == -1 && Recoleccion.sacados(servidor) == 0, "no queda permiso");
        });
        paso("lo que quedó en el piso va al altar", () -> mar.getEntitiesOfClass(ItemEntity.class, new AABB(altar).inflate(3)).stream().anyMatch(o -> o.getItem().is(material("piedra_firmamento").asItem())
            || o.getItem().is(material("incrustacion_astral").asItem()) || o.getItem().is(material("marmol_pulido").asItem())), () -> {
            limpiarAltar();
            abrirCon(ana);
        });
        paso("vuelve a estar entero", () -> es(Estado.ABIERTO), () -> {
            que(orden("moonlight santuario construir") == 0, "no faltaba nada");
            entran(ana, beto);
            conPico(ana, false);
            que(!pica(ana, 20, -1, 5) && !santuario.isEmptyBlock(local(48, -3, 2)), "volvió la roca, y no se puede sacar de nuevo");
            ana.getInventory().selected = 8;
            tocar(ana, Santuario.altar());
        });
        paso("con ayuda de comandos", () -> es(Estado.PELEA) && jefa().accion() != Accion.APARICION, () -> {
            for (var quien : List.of(ana, beto)) quien.setInvulnerable(true);
            orden("moonlight aelyra fase 2");
        });
        paso("la vencen con ayuda", () -> jefa().accion() == Accion.REPOSO && jefa().fase() == 1, () -> jefa().hurt(santuario.damageSources().genericKill(), Float.MAX_VALUE));
        paso("termina", () -> es(Estado.VICTORIA), () -> {});
        despues("cuenta la victoria y no deja recoger", 20, () -> {
            conPico(ana, false);
            que(es(Estado.VICTORIA) && Recoleccion.queda(servidor) == -1 && !pica(ana, 20, -1, 5), "sin permiso");
            orden("moonlight santuario cerrar");
        });
        despues("afuera se ponen con su acabado", 5, () -> {
            for (var cual : moonlight.cielo.logica.dominio.Acabado.values()) poner(cual, 20 + cual.ordinal());
            for (int n = 1; n <= 3; n++) {
                var lleva = ana.getInventory().getItem(20 + n);
                if (lleva.isEmpty()) continue;
                int gema = Integer.parseInt(lleva.get(net.minecraft.core.component.DataComponents.BLOCK_STATE).properties().get("gema"));
                var donde = pone(ana, 20 + n, 10 + n);
                que(mar.getBlockState(donde).getValue(gema()) == gema, "el glifo queda con su gema " + gema);
            }
            // Una linterna de Minecraft al lado no se contagia.
            beto.getInventory().setItem(30, new ItemStack(Items.SEA_LANTERN));
            que(moonlight.cielo.Marcas.en(mar, pone(beto, 30, 9)) == null, "una linterna común sigue común");
            System.out.println("SANTUARIO vuelta 15 completa");
            servidor.halt(false);
        });
    }

    /** Un muro de piedra al norte del altar, y encima lo que se quiera poner. */
    private BlockPos lugarDe(int cual) {
        return altar.offset(-8 + cual, 6, 6);
    }

    private BlockPos pone(ServerPlayer quien, int casilla, int cual) {
        var donde = lugarDe(cual);
        mar.setBlockAndUpdate(donde.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        mar.setBlockAndUpdate(donde, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        quien.getInventory().selected = 3;
        quien.getInventory().setItem(3, quien.getInventory().getItem(casilla).copy());
        llevar(quien, mar, Vec3.atBottomCenterOf(donde.south(2)));
        quien.setYRot(180);
        tocar(quien, donde.below());
        return donde;
    }

    private void poner(moonlight.cielo.logica.dominio.Acabado cual, int casilla) {
        var donde = pone(beto, casilla, cual.ordinal());
        var marca = moonlight.cielo.Marcas.en(mar, donde);
        que(marca != null && marca.acabado() == cual && marca.cara() == Direction.SOUTH.get3DDataValue(), cual + " queda anotado mirando a quien lo puso: " + marca + " en " + mar.getBlockState(donde));
    }

    private java.nio.file.Path apunte() {
        return servidor.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("prueba_recoleccion.txt");
    }

    private void apuntar() {
        try {
            java.nio.file.Files.writeString(apunte(), Recoleccion.queda(servidor) + " " + Recoleccion.sacados(servidor));
        } catch (java.io.IOException problema) {
            throw new AssertionError(problema);
        }
    }

    private int[] apuntado() {
        try {
            return java.util.Arrays.stream(java.nio.file.Files.readString(apunte()).split(" ")).mapToInt(Integer::parseInt).toArray();
        } catch (java.io.IOException problema) {
            throw new AssertionError(problema);
        }
    }

    private void recoleccionCortada() {
        paso("los acabados puestos siguen tras reiniciar", () -> true, () -> {
            for (var cual : moonlight.cielo.logica.dominio.Acabado.values()) {
                mar.getChunk(lugarDe(cual.ordinal()));
                var marca = moonlight.cielo.Marcas.en(mar, lugarDe(cual.ordinal()));
                que(marca != null && marca.acabado() == cual, cual + " sigue: " + marca);
                var cosas = net.minecraft.world.level.block.Block.getDrops(mar.getBlockState(marca.donde()), mar, marca.donde(), null, null, seda());
                que(cosas.size() == 1 && cosas.getFirst().get(moonlight.cielo.Marcas.LLEVA.get()) == cual, "y al sacarlo se lo lleva: " + cosas);
            }
            que(moonlight.cielo.Marcas.en(mar, lugarDe(9)) == null, "la común sigue común");
        });
        reunir();
        vencer("antes del corte", () -> {
            for (int z = 5; z < 10; z++) que(pica(ana, 20, -1, z), "saca " + z);
            que(Recoleccion.sacados(servidor) == 5, "cinco");
            servidor.saveEverything(true, true, true);
            for (int z = 10; z < 13; z++) que(pica(beto, 20, -1, z), "saca después de guardar " + z);
        });
        despues("se corta de golpe", 130, () -> {
            apuntar();
            System.out.println("SANTUARIO vuelta 16 completa");
            System.out.flush();
            Runtime.getRuntime().halt(1);
        });
    }

    private ItemStack seda() {
        var pico = new ItemStack(Items.NETHERITE_PICKAXE);
        pico.enchant(servidor.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getHolderOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
        return pico;
    }

    private void recoleccionSigue() {
        paso("sigue donde iba", () -> Recoleccion.queda(servidor) >= 0, () -> {
            var antes = apuntado();
            int queda = Recoleccion.queda(servidor);
            que(es(Estado.VICTORIA) && queda <= antes[0] && queda >= antes[0] - 40, "quedaban " + antes[0] + " y quedan " + queda);
            que(Recoleccion.sacados(servidor) == antes[1], "recuerda los " + antes[1] + " que se entregaron: " + Recoleccion.sacados(servidor));
            que(Encuentro.actual() == null, "sin pelea");
            ana = persona("Reca");
            beto = persona("Recb");
        });
        despues("con lo que faltaba", 5, () -> {
            for (var quien : List.of(ana, beto)) {
                quien.hasChangedDimension();
                if (!adentro(quien)) tocar(quien, altar);
                que(adentro(quien), quien.getScoreboardName() + " puede seguir");
                conPico(quien, false);
            }
            for (int z = 5; z < 13; z++) que(!pica(ana, 20, -1, z), "lo entregado no se entrega otra vez, aunque el mundo haya vuelto atrás: " + z);
            suelto();
            que(pica(ana, 20, -1, 13) && suelto().size() == 1, "lo demás sí");
            tocarOtroAltar();
            apuntar();
            System.out.println("SANTUARIO vuelta 17 completa");
            servidor.halt(false);
        });
    }

    private void tocarOtroAltar() {
        var otra = persona("Otra");
        alMar(otra);
        otra.getInventory().selected = 8;
        otra.getInventory().setItem(8, new ItemStack(Celestial.CORONA.get()));
        tocar(otra, altar);
        que(es(Estado.VICTORIA) && !adentro(otra), "mientras recogen, nadie lo abre ni entra");
        servidor.getPlayerList().remove(otra);
    }

    private void recoleccionTermina() {
        paso("tras un cierre normal queda lo mismo", () -> Recoleccion.queda(servidor) >= 0, () -> {
            var antes = apuntado();
            // Mientras el servidor estuvo apagado no corrió nada. Desde que partió, sí: esta prueba empieza unos ticks después.
            int corrio = antes[0] - Recoleccion.queda(servidor);
            que(corrio >= 0 && corrio <= servidor.getTickCount() && Recoleccion.sacados(servidor) == antes[1], "quedaban " + antes[0] + " y quedan " + Recoleccion.queda(servidor));
        });
        paso("se acaba aunque no haya vuelto nadie", () -> es(Estado.DORMIDO), () -> que(Recoleccion.queda(servidor) == -1, "sin permiso"));
        reunir();
        vencer("otra vez", () -> {
            que(Recoleccion.sacados(servidor) == 0 && pica(ana, 20, -1, 5), "otra victoria, otros tres minutos, y el mismo lugar otra vez");
            orden("moonlight santuario cerrar");
            que(es(Estado.DORMIDO) && Recoleccion.queda(servidor) == -1, "cerrarlo a mano lo gasta");
        });
        despues("lo abren", 10, () -> abrirCon(ana));
        paso("entero otra vez", () -> es(Estado.ABIERTO), () -> {
            que(orden("moonlight santuario construir") == 0, "no faltaba nada");
            orden("moonlight santuario cerrar");
            System.out.println("SANTUARIO vuelta 18 completa");
            servidor.halt(false);
        });
    }

    // ------------------------------------------------------------- los dominios de los soberanos, en la aelyra.23

    /** El mapa de los acabados contra estructuras de verdad: catedrales hacia los cuatro lados, varias ruinas y el santuario. */
    private void dominios() {
        paso("los acabados calzan con el mundo", () -> true, () -> {
            java.util.List<moonlight.cielo.logica.dominio.Sitio> sitios;
            try (var texto = new java.io.BufferedReader(new java.io.InputStreamReader(moonlight.cielo.MoonLightCielo.class.getResourceAsStream("/assets/moonlight_cielo/dominios.txt"), java.nio.charset.StandardCharsets.UTF_8))) {
                sitios = moonlight.cielo.logica.dominio.Sitio.leer(texto);
            } catch (java.io.IOException problema) {
                throw new AssertionError(problema);
            }
            var giros = new java.util.TreeMap<Integer, BlockPos>();
            var vistos = new java.util.HashSet<BlockPos>();
            for (int n = 0; n < 40 && giros.size() < 4; n++) {
                double a = n * 2.4, r = 250 + n * 170;
                var castillo = Castillos.cercano(mar, BlockPos.containing(Math.sin(a) * r, 80, Math.cos(a) * r));
                if (castillo == null || !vistos.add(castillo.lugar(0, 0, 0)) || giros.containsKey(castillo.vueltas())) continue;
                calza(sitios, castillo.lugar(0, 0, moonlight.cielo.logica.Catedral.TRONO_Z), moonlight.cielo.logica.dominio.Sitio.Zona.V, castillo.lugar(0, 0, 0), castillo.vueltas());
                trono(castillo);
                giros.put(castillo.vueltas(), castillo.lugar(0, 0, 0));
            }
            System.out.println("SANTUARIO catedrales por giro: " + giros + ", de " + vistos.size() + " distintas");
            que(giros.size() == 4, "aparecieron los cuatro giros");
            var ruinas = new java.util.HashSet<BlockPos>();
            for (int n = 0; n < 12 && ruinas.size() < 3; n++) {
                var cual = Ruinas.altarCercano(mar, new BlockPos(n * 900 - 3000, 80, n * 700));
                if (cual != null && ruinas.add(cual)) calza(sitios, cual, moonlight.cielo.logica.dominio.Sitio.Zona.R, cual.below(moonlight.cielo.logica.celestial.PlanoRuinas.ALTAR_Y), 0);
            }
            que(ruinas.size() == 3, "tres ruinas distintas");
            calza(sitios, null, moonlight.cielo.logica.dominio.Sitio.Zona.A, moonlight.cielo.celestial.Santuario.CENTRO, 0);
            // Lo que cuesta mirarlo por cada trozo que se manda a alguien.
            var comun = mar.getChunk(altar.getX() / 16 + 9, altar.getZ() / 16 + 9);
            long antes = System.nanoTime();
            for (int n = 0; n < 200_000; n++) if (!moonlight.cielo.Dominios.de(comun).isEmpty()) throw new AssertionError("ese trozo no tenía nada");
            System.out.println("SANTUARIO medida: mirar un trozo sin estructuras, " + (System.nanoTime() - antes) / 200_000 + " ns");
            System.out.println("SANTUARIO vuelta 14 completa");
            servidor.halt(false);
        });
    }

    /** Donde va el trono aprobado está el bloque de siempre, mirando a la puerta, con sus dos cofres y nada más en medio. */
    private void trono(moonlight.cielo.castillo.CastilloPieza castillo) {
        for (int x = -4; x <= 4; x++) for (int y = 3; y < 12; y++) for (int z = 61; z <= 64; z++) {
            var donde = castillo.lugar(x, y, z);
            mar.getChunk(donde);
            var hay = mar.getBlockState(donde);
            boolean medio = y == 3 && z == 63;
            que(medio && x == 0 ? hay.is(Castillos.TRONO.get()) && net.minecraft.util.Mth.degreesDifferenceAbs(hay.getValue(moonlight.cielo.castillo.TronoBloque.MIRA).toYRot(), castillo.haciaAdentro() + 180) < 1
                : medio && Math.abs(x) == 4 ? hay.is(net.minecraft.world.level.block.Blocks.CHEST) : hay.isAir(), "en " + x + " " + y + " " + z + " hay " + hay);
        }
    }

    /** Cada cara del mapa cae en el bloque que dice, y el trozo del centro avisa dónde y hacia dónde. */
    private void calza(java.util.List<moonlight.cielo.logica.dominio.Sitio> sitios, BlockPos cerca, moonlight.cielo.logica.dominio.Sitio.Zona zona, BlockPos origen, int vueltas) {
        var mundo = zona == moonlight.cielo.logica.dominio.Sitio.Zona.A ? santuario : mar;
        int bien = 0, todas = 0;
        String mal = "";
        for (var s : sitios) {
            if (s.zona() != zona) continue;
            var p = moonlight.cielo.logica.dominio.Sitio.girar(s.x(), s.z(), vueltas);
            var donde = origen.offset(p[0], s.y(), p[1]);
            mundo.getChunk(donde);
            var estado = mundo.getBlockState(donde);
            boolean es = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(estado.getBlock()).toString().equals(s.bloque());
            for (var uno : s.estado().entrySet()) es &= estado.getValues().entrySet().stream().anyMatch(q -> q.getKey().getName().equals(uno.getKey()) && q.getValue().toString().equals(uno.getValue()));
            todas++;
            if (es) bien++;
            else if (mal.isEmpty()) mal = s + " es " + estado;
        }
        System.out.println("SANTUARIO dominio " + zona + " en " + origen + " con " + vueltas + " vueltas: " + bien + " de " + todas + " " + mal);
        que(bien == todas, "calzan todas");
        if (cerca == null) return;
        boolean avisa = false;
        for (int x = -8; x <= 8; x++) for (int z = -8; z <= 8; z++) for (var aviso : moonlight.cielo.Dominios.de(mundo.getChunk((cerca.getX() >> 4) + x, (cerca.getZ() >> 4) + z, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS)))
            avisa |= aviso.zona() == zona && aviso.origen().equals(origen) && aviso.vueltas() == vueltas;
        que(avisa, "el trozo del centro lo dice");
    }

    private static List<ItemStack> sueltos(ServerLevel mundo, BlockPos donde, Item que) {
        var hay = mundo.getEntitiesOfClass(ItemEntity.class, new AABB(donde).inflate(4), o -> o.getItem().is(que));
        var cosas = hay.stream().map(o -> o.getItem().copy()).toList();
        hay.forEach(Entity::discard);
        return cosas;
    }

    // ------------------------------------------------------------- al azar

    private static final int CUANTOS = 8, TICKS = 15_000;
    private static final Estado[] ESTADOS = Estado.values();
    private java.util.Random azar;
    private final ServerPlayer[] gente = new ServerPlayer[CUANTOS];
    private final int[] mal = new int[4];
    private final int[] visitas = new int[ESTADOS.length];
    private int llevo, invocadas, vencidas, malRey, escenas;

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
            Cosmeticos.vestir(gente[n], new ItemStack(Reliquias.ALAS.get()));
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
            if (Encuentro.actual() != null && dado >= 60) {
                // En la fase IV, cualquiera toca cualquier cosa o salta a cualquier momento.
                if (dado < 90) romper(quien, azar.nextInt(4), azar.nextInt(4));
                else if (Encuentro.actual().jefa().accion() == Accion.APARICION) return;
                else if (Encuentro.actual().jefa().fase() < 3) orden("moonlight aelyra fase 4");
                else if (dado < 96) orden("moonlight aelyra ataque " + List.of("sellos", "supernova", "cierre", "agotada").get(azar.nextInt(4)));
            }
            else if (dado < 14) matar(quien);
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
        // A veces como corresponde: agotada, y entonces hay desenlace.
        if (pelea != null && pelea.jefa().fase() == 3 && azar.nextInt(60) == 0) orden("moonlight aelyra ataque agotada");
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
        var rey = rey();
        if (rey != null && rey.escena().acto().desenlace()) escenas++;
        // Nunca dos reyes, y ninguno sin su pelea o su victoria.
        malRey = rey != null && estado != Estado.PELEA && estado != Estado.VICTORIA ? malRey + 1 : 0;
        que(malRey < 4, "quedó un rey con el santuario " + estado);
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
        nadaQueda("al final");
        // Por cada victoria, un alma: en alguien, en el suelo o todavía guardada.
        int almas = 0, coronas = 0, ganadas = 0, primeras = 0, oro = 0, alas = 0;
        for (var quien : gente) {
            if (!quien.isDeadOrDying()) {
                almas += tiene(quien, Reliquias.ALMA);
                coronas += tiene(quien, Reliquias.CORONA);
                oro += tiene(quien, Reliquias.ORO);
                alas += tiene(quien, Reliquias.ALAS) + Cosmeticos.de(quien).alas().getCount();
            }
            almas += Acceso.debe(servidor, quien.getUUID(), Reliquias.ALMA.get());
            coronas += Acceso.debe(servidor, quien.getUUID(), Reliquias.CORONA.get());
            oro += Acceso.debe(servidor, quien.getUUID(), Reliquias.ORO.get());
            ganadas += Acceso.victorias(servidor, quien.getUUID());
            if (Acceso.victorias(servidor, quien.getUUID()) > 0) primeras++;
        }
        for (var mundo : servidor.getAllLevels()) for (var algo : mundo.getAllEntities()) if (algo instanceof ItemEntity objeto) {
            if (objeto.getItem().is(Reliquias.ALMA.get())) almas += objeto.getItem().getCount();
            if (objeto.getItem().is(Reliquias.CORONA.get())) coronas += objeto.getItem().getCount();
            if (objeto.getItem().is(Reliquias.ORO.get())) oro += objeto.getItem().getCount();
            if (objeto.getItem().is(Reliquias.ALAS.get())) alas += objeto.getItem().getCount();
        }
        System.out.println("SANTUARIO premios: " + almas + " almas, " + oro + " de oro divino y " + coronas + " coronas, y siguen " + alas + " alas, por " + ganadas + " victorias de " + primeras + " personas; " + escenas + " ticks de desenlace");
        que(almas == ganadas && oro == 2 * ganadas && coronas == primeras, "los premios calzan con las victorias");
        que(alas == CUANTOS, "hay " + alas + " alas de " + CUANTOS);
        que(total == CUANTOS, "hay " + total + " estrellas de " + CUANTOS);
        que(invocadas > 3 && vencidas > 0, "alcanzó a pasar de todo");
        decirMedidas();
        System.out.println("SANTUARIO vuelta 5 completa");
        azar = null;
        servidor.halt(false);
    }
}
