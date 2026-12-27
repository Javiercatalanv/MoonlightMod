package moonlight.cielo;

import java.util.ArrayList;
import java.util.List;
import moonlight.cielo.logica.Ciclo;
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
    private static final int VUELO = 70;
    private static final int ATRASO = 600;
    /** El disparo sale y alcanza al fragmento, en ticks antes de tocar el suelo. */
    private static final int DISPARA = 36;
    private static final int ALCANZA = 18;
    /** Hasta cuánto después de la hora todavía vale avisar que se rompió el cielo. */
    private static final int AVISA_GRIETA = 400;

    /** Un fragmento en el aire. Viene en diagonal desde donde está el cometa. */
    private static final class Fragmento {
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
            return Vec3.atCenterOf(destino).add(quedan * 0.7, quedan * 1.9, quedan * 1.1);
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

    private static void avisar(MinecraftServer servidor, Red.Estado ahora) {
        if (ahora.equals(dicho)) return;
        // Al partir no se anuncia nada: solo cuando de verdad cambió la noche.
        boolean cambio = dicho != null;
        dicho = ahora;
        PacketDistributor.sendToAllPlayers(ahora);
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
            for (var persona : mundo.players()) {
                mundo.sendParticles(persona, ParticleTypes.FIREWORK, true, lugar.x, lugar.y, lugar.z, 4, 0.1, 0.1, 0.1, 0.03);
                mundo.sendParticles(persona, ParticleTypes.SOUL_FIRE_FLAME, true, lugar.x, lugar.y, lugar.z, 2, 0.05, 0.05, 0.05, 0.01);
            }
        }
        if (fragmento.quedan > ALCANZA) return false;
        for (var persona : mundo.players()) {
            mundo.sendParticles(persona, ParticleTypes.FLASH, true, hasta.x, hasta.y, hasta.z, 3, 0.5, 0.5, 0.5, 0);
            mundo.sendParticles(persona, ParticleTypes.EXPLOSION, true, hasta.x, hasta.y, hasta.z, 6, 1.5, 1.5, 1.5, 0);
            mundo.sendParticles(persona, ParticleTypes.END_ROD, true, hasta.x, hasta.y, hasta.z, 160, 0.5, 0.5, 0.5, 0.45);
        }
        mundo.playSound(null, hasta.x, hasta.y, hasta.z, Sonidos.CAIDA.get(), SoundSource.AMBIENT, 6F, 1.4F);
        // Los restos caen junto al vigía: defender la casa no deja sin premio.
        Crater.soltar(mundo, fragmento.vigia, 2);
        return true;
    }

    /** Verdadero cuando ya llegó. */
    private static boolean avanzar(ServerLevel mundo, Fragmento fragmento) {
        fragmento.quedan--;
        for (int paso = 0; paso < 4; paso++) {
            var lugar = fragmento.lugar(fragmento.quedan + paso / 4.0);
            for (var persona : mundo.players()) {
                mundo.sendParticles(persona, ParticleTypes.END_ROD, true, lugar.x, lugar.y, lugar.z, 3, 0.25, 0.25, 0.25, 0.02);
                if (paso == 0) {
                    mundo.sendParticles(persona, ParticleTypes.FLASH, true, lugar.x, lugar.y, lugar.z, 1, 0, 0, 0, 0);
                }
            }
        }
        if (fragmento.quedan <= DISPARA && defender(mundo, fragmento)) return true;
        if (fragmento.quedan > 0) return false;
        // En el vuelo alguien pudo construir ahí: se mira de nuevo.
        if (fragmento.seguro && Crater.seguro(mundo, fragmento.destino)) Crater.abrir(mundo, fragmento.destino, mundo.random);
        else Crater.soltar(mundo, fragmento.destino);
        mundo.playSound(null, fragmento.destino, Sonidos.CAIDA.get(), SoundSource.AMBIENT, 6F, 0.9F + mundo.random.nextFloat() * 0.2F);
        return true;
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
        EN_EL_AIRE.clear();
        dicho = null;
    }
}
