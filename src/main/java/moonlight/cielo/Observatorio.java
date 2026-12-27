package moonlight.cielo;

import java.util.ArrayList;
import java.util.List;
import moonlight.cielo.logica.Ciclo;
import moonlight.cielo.logica.Constelacion;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Las constelaciones: se descubre una por noche, y una a la vez da su poder. */
public final class Observatorio {
    private static final int CADA = 100;

    private Observatorio() {}

    static void mirar(ServerPlayer jugador, BlockPos telescopio) {
        var mundo = jugador.serverLevel();
        String falta = mundo.dimension() != Level.OVERWORLD || !mundo.canSeeSky(telescopio.above()) ? "sin_cielo"
            : !Ciclo.esNoche(mundo.getDayTime()) ? "de_dia"
            : mundo.isRaining() ? "nublado" : null;
        if (falta != null) {
            jugador.displayClientMessage(Component.translatable("mensaje.moonlight_cielo." + falta), true);
            return;
        }
        var observador = jugador.getData(Registro.OBSERVADOR);
        long noche = Ciclo.dia(mundo.getDayTime());
        int nueva = -1;
        if (observador.ultimaNoche() != noche) {
            var faltan = new ArrayList<Integer>();
            for (int n = 0; n < Constelacion.values().length; n++) if (!observador.conoce(n)) faltan.add(n);
            if (!faltan.isEmpty()) {
                nueva = faltan.get(mundo.random.nextInt(faltan.size()));
                observador = new Observador(observador.vistas() | 1 << nueva, observador.activa(), noche);
                jugador.setData(Registro.OBSERVADOR, observador);
                mundo.playSound(null, telescopio, Sonidos.DESCUBRIR.get(), SoundSource.BLOCKS, 1F, 1F);
            }
        }
        var dibujo = Memoria.de(jugador.server).cielo().getOrDefault(jugador.getUUID(), List.of());
        PacketDistributor.sendToPlayer(jugador, new Red.Mirar(observador.vistas(), observador.activa(), nueva, dibujo));
    }

    static void elegir(ServerPlayer jugador, int cual) {
        var observador = jugador.getData(Registro.OBSERVADOR);
        if (!junto(jugador) || cual != -1 && !observador.conoce(cual)) return;
        jugador.setData(Registro.OBSERVADOR, new Observador(observador.vistas(), cual, observador.ultimaNoche()));
    }

    static void dibujar(ServerPlayer jugador, List<Integer> dibujo) {
        if (!junto(jugador) || !Constelacion.valida(dibujo)) return;
        var memoria = Memoria.de(jugador.server);
        memoria.dibujar(jugador.getUUID(), dibujo);
        PacketDistributor.sendToAllPlayers(todos(memoria));
    }

    static Red.Cielo todos(Memoria memoria) {
        return new Red.Cielo(memoria.cielo().values().stream().limit(64).toList());
    }

    private static boolean junto(ServerPlayer jugador) {
        var aqui = jugador.blockPosition();
        for (var donde : BlockPos.betweenClosed(aqui.offset(-6, -4, -6), aqui.offset(6, 6, 6))) {
            if (jugador.level().getBlockState(donde).is(Registro.TELESCOPIO.get())) return true;
        }
        return false;
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer jugador) || jugador.tickCount % CADA != 0) return;
        var mundo = jugador.serverLevel();
        if (mundo.dimension() != Level.OVERWORLD || !Ciclo.esNoche(mundo.getDayTime())) return;
        var activa = Constelacion.de(jugador.getData(Registro.OBSERVADOR).activa());
        if (activa == null) return;
        var efecto = switch (activa) {
            case LIEBRE -> MobEffects.JUMP;
            case BUHO -> MobEffects.NIGHT_VISION;
            case CIERVO -> MobEffects.MOVEMENT_SPEED;
        };
        // La visión nocturna parpadea bajo los 10 segundos: se renueva mucho antes.
        jugador.addEffect(new MobEffectInstance(efecto, 320, 0, true, false, true));
    }
}
