package moonlight.cielo;

import java.util.ArrayList;
import java.util.List;
import moonlight.cielo.logica.Ciclo;
import moonlight.cielo.logica.Meteorito;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** El cometa del lado del servidor: lleva la cuenta de las noches y deja caer los fragmentos. */
public final class Cometa {
    private static final int VUELO = Meteorito.VUELO;
    private static final int ATRASO = 600;
    /** El disparo sale y alcanza al fragmento, en ticks antes de tocar el suelo. */
    private static final int DISPARA = 36;
    private static final int ALCANZA = Meteorito.INTERCEPCION;
    private static final double ALCANCE_VISUAL = 256;
    private static int siguienteId;
    /** Hasta cuánto después de la hora todavía vale avisar que se rompió el cielo. */
    private static final int AVISA_GRIETA = 400;

    /** Un fragmento en el aire. Viene en diagonal desde donde está el cometa. */
    private static final class Fragmento {
        final int id = ++siguienteId;
        final BlockPos destino;
        final boolean seguro;
        int quedan = VUELO;
        /** Desde dónde le van a disparar, si alguien lo cuida. */
        BlockPos vigia;

        Fragmento(BlockPos destino, boolean seguro) {
            this.destino = destino;
            this.seguro = seguro;
        }

        Vec3 lugar(double quedan) {
            var p = Meteorito.lugar(quedan);
            return Vec3.atCenterOf(destino).add(p.x(), p.y(), p.z());
        }
    }

    private static final List<Fragmento> EN_EL_AIRE = new ArrayList<>();
    private static Red.Estado dicho;

    private Cometa() {}

    @SubscribeEvent
    static void tick(ServerTickEvent.Post evento) {
        var servidor = evento.getServer();
        var mundo = servidor.overworld();
        long tiempo = mundo.getDayTime();
        var memoria = Memoria.de(servidor);
        var ciclo = memoria.ciclo(tiempo);
        avisar(servidor, new Red.Estado(ciclo.noche(tiempo), ciclo.largo()));
        if (ciclo.cayendo(tiempo)) {
            int total = Opciones.FRAGMENTOS.get(), van = memoria.caidos(ciclo.cometa(tiempo));
            int atraso = Ciclo.hora(tiempo) - Ciclo.momento(van, total);
            if (van < total && atraso >= 0) {
                memoria.cayo();
                // Si el tiempo saltó, los que ya debían haber caído no caen todos juntos.
                if (atraso < ATRASO) lanzar(mundo);
            }
        }
        romperElCielo(servidor, memoria, ciclo, tiempo);
        EN_EL_AIRE.removeIf(fragmento -> avanzar(mundo, fragmento));
    }

    /** La primera noche de cada cometa. Suena igual para todos, estén donde estén, para que miren arriba. */
    private static void romperElCielo(MinecraftServer servidor, Memoria memoria, Ciclo ciclo, long tiempo) {
        int pasaron = Ciclo.hora(tiempo) - Ciclo.GRIETA;
        if (ciclo.noche(tiempo) != 1 || pasaron < 0 || pasaron > AVISA_GRIETA || memoria.seRompio(ciclo.cometa(tiempo))) return;
        memoria.rompio(ciclo.cometa(tiempo));
        for (var persona : servidor.overworld().players()) {
            persona.playNotifySound(Sonidos.GRIETA.get(), SoundSource.AMBIENT, 1F, 1F);
            persona.displayClientMessage(Component.translatable("mensaje.moonlight_cielo.grieta").withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
    }

    /** Quienes ya saben que se la van a perder, y hasta cuándo vale haberlo sabido. */
    private static final java.util.Map<java.util.UUID, Long> AVISADOS = new java.util.HashMap<>();
    /** Medio minuto para acostarse otra vez. */
    private static final int VALE_AVISO = 600;

    /** Si hoy es la Noche del Cometa y todavía no termina de caer. Vale también de día, con tormenta. */
    public static boolean seLaPierde(MinecraftServer servidor) {
        long tiempo = servidor.overworld().getDayTime();
        var ciclo = Memoria.de(servidor).ciclo(tiempo);
        return ciclo.noche(tiempo) == ciclo.largo() && Ciclo.hora(tiempo) < Ciclo.CAIDA_HASTA;
    }

    /** Dormir se salta la caída. La primera vez no se acuesta y se le explica; si insiste, duerme. */
    @SubscribeEvent
    static void dormir(net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent evento) {
        if (evento.getProblem() != null || !(evento.getEntity() instanceof ServerPlayer quien) || quien.level().dimension() != net.minecraft.world.level.Level.OVERWORLD || !seLaPierde(quien.server)) return;
        long ahora = quien.level().getGameTime();
        var antes = AVISADOS.put(quien.getUUID(), ahora);
        if (antes != null && ahora - antes >= 0 && ahora - antes <= VALE_AVISO) {
            AVISADOS.remove(quien.getUUID());
            return;
        }
        evento.setProblem(net.minecraft.world.entity.player.Player.BedSleepingProblem.OTHER_PROBLEM);
        quien.displayClientMessage(Component.translatable("mensaje.moonlight_cielo.dormir_cometa").withStyle(ChatFormatting.LIGHT_PURPLE), false);
    }

    private static void avisar(MinecraftServer servidor, Red.Estado ahora) {
        if (ahora.equals(dicho)) return;
        // Al partir no se anuncia nada: solo cuando de verdad cambió la noche.
        boolean cambio = dicho != null;
        dicho = ahora;
        // Los jugadores que ponen otros mods o las pruebas no tienen el mod del otro lado: mandarles esto cerraba el servidor.
        for (var persona : servidor.getPlayerList().getPlayers()) if (persona.connection.hasChannel(Red.Estado.TIPO)) PacketDistributor.sendToPlayer(persona, ahora);
        if (cambio && ahora.noche() == ahora.largo()) {
            servidor.getPlayerList().broadcastSystemMessage(
                Component.translatable("mensaje.moonlight_cielo.esta_noche").withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
    }

    /** Cerca de alguien al azar que esté en el mundo normal. */
    private static void lanzar(ServerLevel mundo) {
        var presentes = mundo.players().stream().filter(persona -> !persona.isSpectator()).toList();
        if (!presentes.isEmpty()) lanzar(mundo, presentes.get(mundo.random.nextInt(presentes.size())));
    }

    public static void lanzar(ServerLevel mundo, ServerPlayer cerca) {
        BlockPos donde = null;
        if (Opciones.ROMPE.get()) donde = Crater.buscar(mundo, cerca.blockPosition(), mundo.random);
        boolean seguro = donde != null;
        if (!seguro) donde = Crater.alAzar(mundo, cerca.blockPosition(), mundo.random);
        lanzarA(mundo, donde, seguro);
    }

    public static void lanzarA(ServerLevel mundo, BlockPos donde, boolean seguro) {
        EN_EL_AIRE.add(new Fragmento(donde, seguro));
    }

    /** Verdadero si el vigía lo reventó en el aire. */
    private static boolean defender(ServerLevel mundo, Fragmento fragmento) {
        if (fragmento.quedan == DISPARA) {
            fragmento.vigia = VigiaBloque.paraProteger(mundo, fragmento.destino);
            if (fragmento.vigia != null) {
                var estado = mundo.getBlockState(fragmento.vigia);
                mundo.setBlock(fragmento.vigia, estado.setValue(VigiaBloque.CARGA, estado.getValue(VigiaBloque.CARGA) - 1), Block.UPDATE_ALL);
                mundo.playSound(null, fragmento.vigia, Sonidos.VIGIA.get(), SoundSource.BLOCKS, 4F, 1F);
            }
        }
        if (fragmento.vigia == null) return false;
        var desde = Vec3.atCenterOf(fragmento.vigia).add(0, 0.7, 0);
        var hasta = fragmento.lugar(ALCANZA);
        double van = DISPARA - fragmento.quedan, total = DISPARA - ALCANZA;
        for (int paso = 0; paso < 4; paso++) {
            var lugar = desde.lerp(hasta, Math.min(1, (van + paso / 4.0) / total));
            for (var persona : cercanos(mundo, fragmento.destino)) {
                mundo.sendParticles(persona, ParticleTypes.FIREWORK, true, lugar.x, lugar.y, lugar.z, 4, 0.1, 0.1, 0.1, 0.03);
                mundo.sendParticles(persona, ParticleTypes.SOUL_FIRE_FLAME, true, lugar.x, lugar.y, lugar.z, 2, 0.05, 0.05, 0.05, 0.01);
            }
        }
        if (fragmento.quedan > ALCANZA) return false;
        avisarFragmento(mundo, fragmento, Meteorito.INTERCEPTADO);
        estallar(mundo, fragmento, hasta, true);
        mundo.playSound(null, hasta.x, hasta.y, hasta.z, Sonidos.METEORITO_INTERCEPTO.get(),
            SoundSource.AMBIENT, 5F, tono(fragmento.id,.95F,.10F));
        // Los restos caen junto al vigía: defender la casa no deja sin premio.
        Crater.soltar(mundo, fragmento.vigia, 2);
        return true;
    }

    /** Verdadero cuando ya llegó. */
    private static boolean avanzar(ServerLevel mundo, Fragmento fragmento) {
        fragmento.quedan--;
        // Un único mensaje por cada 10 ticks; el cliente interpola la roca completa.
        if (fragmento.quedan == VUELO-1 || fragmento.quedan > 0 && fragmento.quedan % 10 == 0)
            avisarFragmento(mundo, fragmento, Meteorito.VOLANDO);
        var lugar = fragmento.lugar(fragmento.quedan);
        if (fragmento.quedan == 65)
            mundo.playSound(null, lugar.x, lugar.y, lugar.z, Sonidos.METEORITO_LEJOS.get(),
                SoundSource.AMBIENT, 10F, tono(fragmento.id,.96F,.08F));
        if (fragmento.quedan == 30)
            mundo.playSound(null, lugar.x, lugar.y, lugar.z, Sonidos.METEORITO_CERCA.get(),
                SoundSource.AMBIENT, 7F, tono(fragmento.id,.95F,.10F));
        // Pocas partículas de ablación: el cuerpo y la estela ya no son partículas ni flashes.
        if (fragmento.quedan > 0 && fragmento.quedan % 2 == 0) {
            var cola = fragmento.lugar(fragmento.quedan + 1);
            for (var persona : cercanos(mundo, fragmento.destino)) {
                mundo.sendParticles(persona, ParticleTypes.END_ROD, true, cola.x, cola.y, cola.z, 3, .55,.55,.55,.05);
                mundo.sendParticles(persona, ParticleTypes.SOUL_FIRE_FLAME, true, lugar.x,lugar.y,lugar.z,2,.65,.65,.65,.025);
            }
        }
        if (fragmento.quedan <= DISPARA && defender(mundo, fragmento)) return true;
        if (fragmento.quedan > 0) return false;
        // En el vuelo alguien pudo construir ahí: se mira de nuevo.
        if (fragmento.seguro && Crater.seguro(mundo, fragmento.destino)) Crater.abrir(mundo, fragmento.destino, mundo.random);
        else Crater.soltar(mundo, fragmento.destino);
        avisarFragmento(mundo, fragmento, Meteorito.IMPACTO);
        var centro = Vec3.atCenterOf(fragmento.destino).add(0,1.05,0);
        estallar(mundo, fragmento, centro, false);
        mundo.playSound(null, fragmento.destino, Sonidos.CAIDA.get(), SoundSource.AMBIENT, 6F, 0.95F + mundo.random.nextFloat() * 0.10F);
        return true;
    }

    /** Variación sonora reproducible, sin consumir el azar utilizado por cráteres y objetos. */
    private static float tono(int id,float minimo,float amplitud) {
        return minimo + amplitud * ((id*1103515245 >>> 16)&255)/255F;
    }

    private static List<ServerPlayer> cercanos(ServerLevel mundo, BlockPos destino) {
        Vec3 centro = Vec3.atCenterOf(destino);
        return mundo.players().stream().filter(p->p.position().distanceToSqr(centro)<ALCANCE_VISUAL*ALCANCE_VISUAL).toList();
    }

    private static void avisarFragmento(ServerLevel mundo, Fragmento f, int fase) {
        var dato=new Red.Caer(f.id,f.destino.getX(),f.destino.getY(),f.destino.getZ(),f.quedan,fase);
        for (var persona:cercanos(mundo,f.destino)) PacketDistributor.sendToPlayer(persona,dato);
    }

    /** Un solo destello en el choque; polvo, vapor y residuos no destructivos. */
    private static void estallar(ServerLevel mundo, Fragmento f, Vec3 c, boolean aire) {
        for (var persona:cercanos(mundo,f.destino)) {
            mundo.sendParticles(persona,ParticleTypes.FLASH,true,c.x,c.y,c.z,1,0,0,0,0);
            mundo.sendParticles(persona,ParticleTypes.EXPLOSION,true,c.x,c.y,c.z,aire?4:8,1.4,.8,1.4,.03);
            mundo.sendParticles(persona,ParticleTypes.END_ROD,true,c.x,c.y,c.z,aire?48:64,.9,.6,.9,.43);
            mundo.sendParticles(persona,ParticleTypes.SOUL_FIRE_FLAME,true,c.x,c.y,c.z,28,1.1,.75,1.1,.18);
            mundo.sendParticles(persona,ParticleTypes.CLOUD,true,c.x,c.y,c.z,aire?16:46,aire?1:2.4,.45,aire?1:2.4,.17);
            if(!aire) mundo.sendParticles(persona,ParticleTypes.LARGE_SMOKE,true,c.x,c.y,c.z,22,1.4,.6,1.4,.055);
        }
    }

    @SubscribeEvent
    static void entro(PlayerEvent.PlayerLoggedInEvent evento) {
        if (!(evento.getEntity() instanceof ServerPlayer jugador)) return;
        long tiempo = jugador.server.overworld().getDayTime();
        var memoria = Memoria.de(jugador.server);
        var ciclo = memoria.ciclo(tiempo);
        PacketDistributor.sendToPlayer(jugador, new Red.Estado(ciclo.noche(tiempo), ciclo.largo()), Observatorio.todos(memoria));
    }

    @SubscribeEvent
    static void cerro(ServerStoppedEvent evento) {
        AVISADOS.clear();
        EN_EL_AIRE.clear();
        dicho = null;
        siguienteId = 0;
    }
}
