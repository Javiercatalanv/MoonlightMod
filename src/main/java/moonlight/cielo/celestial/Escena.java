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

    private static final ParticleOptions REGRESO = polvo(0xec15ba, .86F);
    private static final ParticleOptions LUNA = polvo(0x6ffaff, .72F);
    private static final ParticleOptions ORO = polvo(0xffcf59, .76F);

    private static ParticleOptions polvo(int rgb, float tamano) {
        return new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(
            (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), tamano);
    }

    private static void anillo(ServerLevel mundo, Vec3 centro, int n, double radio, ParticleOptions a, ParticleOptions b) {
        for (int i=0; i<n; i++) {
            double angulo = i * 2 * Math.PI / n;
            chispas(mundo, i%2==0 ? a : b, centro.add(radio*Math.cos(angulo),0,radio*Math.sin(angulo)),1,0,0,0);
        }
    }

    /** El alma responde una vez al transformar la corona. */
    static void despiertaCorona(ServerLevel mundo, BlockPos altar) {
        var foco = Vec3.atCenterOf(altar).add(0,.39,0);
        anillo(mundo,foco,12,.55,REGRESO,ORO);
        chispas(mundo,ParticleTypes.SOUL,foco,6,.16,.12,.025);
        chispas(mundo,REGRESO,foco,9,.09,.14,.01);
        suena(mundo,foco,Sonidos.DESCUBRIR.get(),.78F,.84F);
        suena(mundo,foco,SoundEvents.AMETHYST_BLOCK_CHIME,.84F,1.24F);
    }

    static void empiezaAAbrir(ServerLevel mundo, BlockPos altar) {
        var foco=Vec3.atCenterOf(altar);
        suena(mundo,foco,SoundEvents.BEACON_ACTIVATE,.78F,.64F);
        anillo(mundo,foco.add(0,.08,0),16,1.1,LUNA,ORO);
    }

    static void altarAbierto(ServerLevel mundo, BlockPos altar, boolean listo, int tiempo) {
        var foco=Vec3.atCenterOf(altar);
        if (listo) {
            if (tiempo%16==0) chispas(mundo,ParticleTypes.END_ROD,foco.add(0,.7,0),1,.2,.14,.008);
            return;
        }
        // La obra puede tardar más. El haz queda reservado al cambio de estado real.
        if (tiempo%2!=0) return;
        double t=Math.min(1,tiempo/12.0), r=1.1-.96*t;
        double x=r*Math.cos(tiempo*.42), z=r*Math.sin(tiempo*.42);
        chispas(mundo,LUNA,foco.add(x,.1+.52*t,z),2,.025,.02,0);
        chispas(mundo,REGRESO,foco.add(-x,.1+.52*t,-z),2,.025,.02,0);
    }

    static void seAbre(ServerLevel mundo, BlockPos altar) {
        var foco=Vec3.atCenterOf(altar).add(0,.5,0);
        anillo(mundo,foco,16,.78,LUNA,REGRESO);
        chispas(mundo,ParticleTypes.END_ROD,foco,14,.12,.24,.039);
        suena(mundo,foco,SoundEvents.BEACON_POWER_SELECT,.74F,.74F);
        suena(mundo,foco,SoundEvents.AMETHYST_BLOCK_CHIME,1.1F,1.57F);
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
        suena(mundo, Vec3.atCenterOf(altar), SoundEvents.BEACON_DEACTIVATE, .72F, 0.8F);
    }

    /** Las cosas de alguien aparecieron sobre el altar. */
    static void devuelve(ServerLevel mundo, BlockPos altar) {
        chispas(mundo, ParticleTypes.SOUL_FIRE_FLAME, Vec3.atCenterOf(altar).add(0, 0.9, 0), 24, 0.3, 0.3, 0.03);
        suena(mundo, Vec3.atCenterOf(altar), SoundEvents.ALLAY_ITEM_GIVEN, 1.5F, 0.8F);
    }
}
