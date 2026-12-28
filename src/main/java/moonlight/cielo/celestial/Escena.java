package moonlight.cielo.celestial;

import moonlight.cielo.Sonidos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * PROVISORIO: lo que se ve y se oye en cada momento del santuario. Aquí no se decide nada: `Acceso` avisa que algo pasó y
 * esto lo muestra. Quien haga el arte cambia el contenido de estos métodos sin tocar las reglas.
 */
final class Escena {
    private Escena() {}

    private static void chispas(ServerLevel mundo, ParticleOptions que, Vec3 donde, int cuantas, double ancho, double alto, double fuerza) {
        mundo.sendParticles(que, donde.x, donde.y, donde.z, cuantas, ancho, alto, ancho, fuerza);
    }

    private static void suena(ServerLevel mundo, Vec3 donde, SoundEvent que, float volumen, float tono) {
        mundo.playSound(null, donde.x, donde.y, donde.z, que, SoundSource.BLOCKS, volumen, tono);
    }

    private static void letrero(ServerPlayer quien, String clave, ChatFormatting color) {
        quien.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(10, 50, 20));
        quien.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
            Component.translatable("titulo.moonlight_cielo." + clave).withStyle(color)));
    }

    /** El alma despierta la corona, en el altar de afuera. */
    static void despiertaCorona(ServerLevel mundo, BlockPos altar) {
        var arriba = Vec3.atCenterOf(altar).add(0, 0.9, 0);
        chispas(mundo, ParticleTypes.SOUL, arriba, 30, 0.3, 0.4, 0.05);
        chispas(mundo, ParticleTypes.END_ROD, arriba, 60, 0.2, 0.4, 0.12);
        suena(mundo, arriba, Sonidos.DESCUBRIR.get(), 2, 0.8F);
    }

    static void empiezaAAbrir(ServerLevel mundo, BlockPos altar) {
        suena(mundo, Vec3.atCenterOf(altar), SoundEvents.BEACON_ACTIVATE, 2, 0.6F);
    }

    /** Cada tick mientras el altar de afuera está preparando el paso o ya lo tiene abierto. */
    static void altarAbierto(ServerLevel mundo, BlockPos altar, boolean listo, int tiempo) {
        if (tiempo % 4 != 0) return;
        var arriba = Vec3.atCenterOf(altar).add(0, 0.6, 0);
        chispas(mundo, listo ? ParticleTypes.END_ROD : ParticleTypes.ENCHANT, arriba, listo ? 3 : 8, 0.25, listo ? 0.9 : 0.4, 0.02);
    }

    static void seAbre(ServerLevel mundo, BlockPos altar) {
        var arriba = Vec3.atCenterOf(altar).add(0, 1, 0);
        chispas(mundo, ParticleTypes.END_ROD, arriba, 120, 0.2, 1.6, 0.1);
        suena(mundo, arriba, SoundEvents.END_PORTAL_SPAWN, 0.7F, 1.4F);
    }

    static void entra(ServerPlayer quien) {
        letrero(quien, "santuario", ChatFormatting.GOLD);
        quien.playNotifySound(SoundEvents.PORTAL_TRAVEL, SoundSource.AMBIENT, 0.25F, 1.5F);
    }

    static void invoca(ServerLevel mundo) {
        suena(mundo, Vec3.atCenterOf(Santuario.altar()), SoundEvents.BEACON_POWER_SELECT, 4, 0.6F);
        chispas(mundo, ParticleTypes.END_ROD, Santuario.centro().add(0, 2.5, 0), 260, 1.2, 2.4, 0.2);
        for (var quien : mundo.players()) letrero(quien, "aelyra", ChatFormatting.LIGHT_PURPLE);
    }

    static void cae(ServerPlayer quien) {
        chispas(quien.serverLevel(), ParticleTypes.SOUL, quien.position().add(0, 1, 0), 40, 0.3, 0.6, 0.05);
    }

    static void vence(ServerLevel mundo) {
        for (var quien : mundo.players()) {
            letrero(quien, "victoria", ChatFormatting.GOLD);
            quien.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 1, 0.8F);
        }
        chispas(mundo, ParticleTypes.END_ROD, Santuario.centro().add(0, 1, 0), 400, 12, 3, 0.05);
    }

    static void derrota(ServerLevel mundo) {
        suena(mundo, Santuario.centro(), Sonidos.FRACTURA.get(), 4, 0.6F);
    }

    static void seCierra(ServerLevel mundo, BlockPos altar) {
        suena(mundo, Vec3.atCenterOf(altar), SoundEvents.BEACON_DEACTIVATE, 2, 0.8F);
    }

    /** Las cosas de alguien aparecieron sobre el altar. */
    static void devuelve(ServerLevel mundo, BlockPos altar) {
        chispas(mundo, ParticleTypes.SOUL_FIRE_FLAME, Vec3.atCenterOf(altar).add(0, 0.9, 0), 24, 0.3, 0.3, 0.03);
        suena(mundo, Vec3.atCenterOf(altar), SoundEvents.ALLAY_ITEM_GIVEN, 1.5F, 0.8F);
    }
}
