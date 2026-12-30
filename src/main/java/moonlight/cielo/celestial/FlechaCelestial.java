package moonlight.cielo.celestial;

import net.minecraft.core.Position;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** La flecha del arco del plenilunio. Solo cambia cómo se ve. */
public final class FlechaCelestial extends AbstractArrow {
    public FlechaCelestial(EntityType<? extends FlechaCelestial> tipo, Level mundo) {
        super(tipo, mundo);
    }

    FlechaCelestial(Level mundo, LivingEntity quien, ItemStack municion, ItemStack arma) {
        super(Reliquias.FLECHA_LANZADA.get(), quien, mundo, municion, arma);
    }

    FlechaCelestial(Level mundo, Position donde, ItemStack municion) {
        super(Reliquias.FLECHA_LANZADA.get(), donde.x(), donde.y(), donde.z(), mundo, municion, null);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Reliquias.FLECHA.get());
    }
}
