package moonlight.cielo;

import moonlight.cielo.logica.Luna;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** La luna mejora las herramientas y protege a quien lleva la armadura completa. */
public final class EquipoLunar {
    public static final TagKey<Item> HERRAMIENTAS = TagKey.create(Registries.ITEM, MoonLightCielo.id("herramientas_lunares"));
    public static final TagKey<Item> ARMADURA = TagKey.create(Registries.ITEM, MoonLightCielo.id("armadura_lunar"));
    private static final EquipmentSlot[] PARTES = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Las que siempre rinden como en luna llena. */
    private static final TagKey<Item> SIEMPRE_LLENA = TagKey.create(Registries.ITEM, MoonLightCielo.id("siempre_luna_llena"));

    private EquipoLunar() {}

    public static float brillo(ItemStack objeto, Level mundo) {
        return objeto.is(SIEMPRE_LLENA) ? 1 : mundo.getMoonBrightness();
    }

    /** Corre en ambos lados, para que el avance al romper se vea parejo. */
    @SubscribeEvent
    static void romper(PlayerEvent.BreakSpeed evento) {
        var persona = evento.getEntity();
        if (persona.getMainHandItem().is(HERRAMIENTAS)) {
            evento.setNewSpeed(evento.getNewSpeed() * (1 + Luna.mejora(brillo(persona.getMainHandItem(), persona.level()))));
        }
    }

    @SubscribeEvent
    static void golpear(LivingIncomingDamageEvent evento) {
        var brillo = evento.getEntity().level().getMoonBrightness();
        if (evento.getSource().getDirectEntity() instanceof Player persona && persona.getMainHandItem().is(HERRAMIENTAS)) {
            evento.setAmount(evento.getAmount() * (1 + Luna.mejora(brillo(persona.getMainHandItem(), persona.level()))));
        }
        if (completa(evento.getEntity())) evento.setAmount(evento.getAmount() * (1 - Luna.proteccion(brillo)));
    }

    private static boolean completa(LivingEntity quien) {
        for (var parte : PARTES) if (!quien.getItemBySlot(parte).is(ARMADURA)) return false;
        return true;
    }
}
