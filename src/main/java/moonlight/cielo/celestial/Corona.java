package moonlight.cielo.celestial;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** La llave del santuario, dormida o despierta. No se gasta nunca. */
final class Corona extends Item {
    private final String detalle;

    Corona(Properties propiedades, String detalle) {
        super(propiedades);
        this.detalle = detalle;
    }

    @Override
    public void appendHoverText(ItemStack objeto, TooltipContext contexto, List<Component> dice, TooltipFlag como) {
        dice.add(Component.translatable("detalle.moonlight_cielo." + detalle).withStyle(ChatFormatting.GRAY));
    }
}
