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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

    /** Un fragmento en el aire. Viene en diagonal desde donde está el cometa. */
    private static final class Fragmento {
        final BlockPos destino;
        final boolean seguro;
        int quedan = VUELO;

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
        EN_EL_AIRE.removeIf(fragmento -> avanzar(mundo, fragmento));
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
        EN_EL_AIRE.add(new Fragmento(donde, seguro));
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
        if (fragmento.quedan > 0) return false;
        // En el vuelo alguien pudo construir ahí: se mira de nuevo.
        if (fragmento.seguro && Crater.seguro(mundo, fragmento.destino)) Crater.abrir(mundo, fragmento.destino, mundo.random);
        else Crater.soltar(mundo, fragmento.destino);
        mundo.playSound(null, fragmento.destino, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.AMBIENT, 5F, 0.6F);
        mundo.playSound(null, fragmento.destino, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 6F, 0.7F);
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
