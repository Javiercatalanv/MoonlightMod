package moonlight.cielo.celestial;

import moonlight.cielo.celestial.MemoriaCelestial.Estado;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** En el santuario nadie rompe ni pone nada, tampoco en creativo, salvo lo que deja sacar `Recoleccion`. Y el altar de afuera no se rompe mientras el paso está abierto. */
final class Proteccion {
    private static boolean puesta = true;

    private Proteccion() {}

    /** Para quien arma: `/moonlight santuario proteccion false`. Vuelve sola al reiniciar. */
    static void poner(boolean si) {
        puesta = si;
    }

    private static boolean cuida(LevelAccessor mundo) {
        return puesta && mundo instanceof Level nivel && nivel.dimension() == Santuario.LLAVE;
    }

    private static void cancelar(LevelAccessor mundo, ICancellableEvent evento) {
        if (cuida(mundo)) evento.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void rompe(BlockEvent.BreakEvent evento) {
        // Lo único que se deja pasar: lo que se lleva quien acaba de vencer.
        if (!Recoleccion.autoriza(evento)) cancelar(evento.getLevel(), evento);
        if (evento.getLevel() instanceof ServerLevel mundo && enUso(mundo, evento.getPos())) evento.setCanceled(true);
    }

    private static boolean enUso(ServerLevel mundo, BlockPos donde) {
        if (!mundo.getBlockState(donde).is(Celestial.ALTAR.get())) return false;
        var memoria = MemoriaCelestial.de(mundo.getServer());
        return memoria.estado != Estado.DORMIDO && GlobalPos.of(mundo.dimension(), donde).equals(memoria.altar);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void pone(BlockEvent.EntityPlaceEvent evento) {
        cancelar(evento.getLevel(), evento);
    }

    @SubscribeEvent
    static void moja(BlockEvent.FluidPlaceBlockEvent evento) {
        cancelar(evento.getLevel(), evento);
    }

    @SubscribeEvent
    static void trabaja(BlockEvent.BlockToolModificationEvent evento) {
        cancelar(evento.getLevel(), evento);
    }

    @SubscribeEvent
    static void abona(BonemealEvent evento) {
        cancelar(evento.getLevel(), evento);
    }

    @SubscribeEvent
    static void destruye(LivingDestroyBlockEvent evento) {
        cancelar(evento.getEntity().level(), evento);
    }

    /** Tocar bloques sí, para el altar; usar sobre ellos lo que se lleva en la mano, no. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void usa(PlayerInteractEvent.RightClickBlock evento) {
        if (cuida(evento.getLevel())) evento.setUseItem(TriState.FALSE);
    }

    /** Los baldes y los botes no pasan por el evento de arriba. Un bote, además, puede atrapar a quien lo toque. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void vacia(PlayerInteractEvent.RightClickItem evento) {
        if (evento.getItemStack().getItem() instanceof BucketItem || evento.getItemStack().getItem() instanceof BoatItem) cancelar(evento.getLevel(), evento);
    }

    /** Las explosiones hieren igual, pero no rompen. */
    @SubscribeEvent
    static void explota(ExplosionEvent.Detonate evento) {
        if (cuida(evento.getLevel())) evento.getAffectedBlocks().clear();
    }

    @SubscribeEvent
    static void estropea(EntityMobGriefingEvent evento) {
        if (cuida(evento.getEntity().level())) evento.setCanGrief(false);
    }

    @SubscribeEvent
    static void aparece(MobSpawnEvent.PositionCheck evento) {
        if (evento.getLevel().getLevel().dimension() == Santuario.LLAVE) evento.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }

    @SubscribeEvent
    static void cerro(ServerStoppedEvent evento) {
        puesta = true;
    }
}
