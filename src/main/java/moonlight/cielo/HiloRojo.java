package moonlight.cielo;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import moonlight.cielo.logica.Ciclo;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Une a dos personas que aceptan. Al usarlo dice dónde está la otra; agachado, lleva hasta
 * ella una vez por noche.
 */
public final class HiloRojo extends Item {
    /** A quién le llegó, y de quién. Se olvidan al cerrar el juego. */
    private static final Map<UUID, UUID> PROPUESTAS = new HashMap<>();
    private static final String[] RUMBOS = {"sur", "suroeste", "oeste", "noroeste", "norte", "noreste", "este", "sureste"};

    public HiloRojo(Properties propiedades) {
        super(propiedades);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack objeto, Player quien, LivingEntity otro, InteractionHand mano) {
        if (!(otro instanceof Player)) return InteractionResult.PASS;
        if (quien instanceof ServerPlayer jugador && otro instanceof ServerPlayer invitado) {
            PROPUESTAS.put(invitado.getUUID(), jugador.getUUID());
            decir(jugador, "hilo_propuesto", invitado.getDisplayName());
            invitado.sendSystemMessage(texto("hilo_te_proponen", jugador.getDisplayName()).append(" ").append(
                Component.translatable("mensaje.moonlight_cielo.hilo_aceptar").withStyle(estilo -> estilo
                    .withColor(ChatFormatting.LIGHT_PURPLE).withUnderlined(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/moonlight hilo aceptar")))));
        }
        return InteractionResult.sidedSuccess(quien.level().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level mundo, Player quien, InteractionHand mano) {
        if (quien instanceof ServerPlayer jugador) usar(jugador);
        return InteractionResultHolder.sidedSuccess(quien.getItemInHand(mano), mundo.isClientSide);
    }

    private static void usar(ServerPlayer jugador) {
        var memoria = Memoria.de(jugador.server);
        var pareja = memoria.pareja(jugador.getUUID());
        if (pareja == null) {
            decir(jugador, "hilo_suelto");
            return;
        }
        var otro = jugador.server.getPlayerList().getPlayer(pareja);
        if (otro == null) {
            decir(jugador, "hilo_ausente");
        } else if (jugador.isShiftKeyDown()) {
            viajar(jugador, otro, memoria);
        } else if (otro.level() != jugador.level()) {
            decir(jugador, "hilo_otro_mundo", otro.getDisplayName());
        } else {
            double x = otro.getX() - jugador.getX(), z = otro.getZ() - jugador.getZ();
            int rumbo = Math.floorMod(Math.round((float) (Mth.atan2(-x, z) * 4 / Math.PI)), 8);
            decir(jugador, "hilo_rumbo", otro.getDisplayName(), (int) Math.hypot(x, z),
                Component.translatable("rumbo.moonlight_cielo." + RUMBOS[rumbo]));
        }
    }

    /** A quien lleva el hilo en la mano se le muestra hacia dónde va. */
    @SubscribeEvent
    static void tick(PlayerTickEvent.Post evento) {
        if (!(evento.getEntity() instanceof ServerPlayer jugador) || jugador.tickCount % 10 != 0
            || !jugador.isHolding(Registro.HILO_ROJO.get())) return;
        var pareja = Memoria.de(jugador.server).pareja(jugador.getUUID());
        var otro = pareja == null ? null : jugador.server.getPlayerList().getPlayer(pareja);
        if (otro != null && otro.level() == jugador.level()) {
            PacketDistributor.sendToPlayer(jugador, new Red.Hilo(otro.getId(), otro.getX(), otro.getY(), otro.getZ()));
        }
    }

    private static void viajar(ServerPlayer jugador, ServerPlayer otro, Memoria memoria) {
        long tiempo = jugador.server.overworld().getDayTime(), noche = Ciclo.dia(tiempo);
        if (!Ciclo.esNoche(tiempo)) {
            decir(jugador, "hilo_de_dia");
        } else if (memoria.yaViajo(jugador.getUUID(), noche)) {
            decir(jugador, "hilo_ya_viajo");
        } else if (otro.isSpectator() || jugador.isPassenger()) {
            decir(jugador, "hilo_ahora_no");
        } else {
            memoria.viajo(jugador.getUUID(), noche);
            jugador.teleportTo(otro.serverLevel(), otro.getX(), otro.getY(), otro.getZ(), jugador.getYRot(), jugador.getXRot());
            jugador.resetFallDistance();
            otro.serverLevel().playSound(null, otro.blockPosition(), Sonidos.HILO.get(), SoundSource.PLAYERS, 1.5F, 1F);
            otro.serverLevel().sendParticles(ParticleTypes.END_ROD, otro.getX(), otro.getY() + 1, otro.getZ(), 40, 0.5, 0.8, 0.5, 0.05);
        }
    }

    static boolean aceptar(ServerPlayer jugador) {
        var deQuien = PROPUESTAS.remove(jugador.getUUID());
        var otro = deQuien == null ? null : jugador.server.getPlayerList().getPlayer(deQuien);
        if (otro == null) {
            decir(jugador, "hilo_sin_propuesta");
            return false;
        }
        Memoria.de(jugador.server).unir(jugador.getUUID(), otro.getUUID());
        jugador.level().playSound(null, jugador.blockPosition(), Sonidos.HILO.get(), SoundSource.PLAYERS, 1F, 1F);
        decir(jugador, "hilo_unido", otro.getDisplayName());
        decir(otro, "hilo_unido", jugador.getDisplayName());
        return true;
    }

    static boolean cortar(ServerPlayer jugador) {
        var otro = Memoria.de(jugador.server).cortar(jugador.getUUID());
        decir(jugador, otro == null ? "hilo_suelto" : "hilo_cortado");
        var persona = otro == null ? null : jugador.server.getPlayerList().getPlayer(otro);
        if (persona != null) decir(persona, "hilo_cortado");
        return otro != null;
    }

    private static net.minecraft.network.chat.MutableComponent texto(String cual, Object... datos) {
        return Component.translatable("mensaje.moonlight_cielo." + cual, datos);
    }

    private static void decir(ServerPlayer jugador, String cual, Object... datos) {
        jugador.displayClientMessage(texto(cual, datos), true);
    }
}
