package moonlight.cielo;

import moonlight.cielo.celestial.Reliquias;
import moonlight.cielo.logica.Luna;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** La luna mejora las herramientas y protege a quien lleva la armadura completa. */
public final class EquipoLunar {
    public static final TagKey<Item> HERRAMIENTAS = TagKey.create(Registries.ITEM, MoonLightCielo.id("herramientas_lunares"));
    public static final TagKey<Item> ARMADURA = TagKey.create(Registries.ITEM, MoonLightCielo.id("armadura_lunar"));
    public static final TagKey<Item> SELENITA = TagKey.create(Registries.ITEM, MoonLightCielo.id("armadura_selenita"));
    public static final TagKey<Item> REY = TagKey.create(Registries.ITEM, MoonLightCielo.id("armadura_rey"));
    private static final EquipmentSlot[] PARTES = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Las que siempre rinden como en luna llena. */
    private static final TagKey<Item> SIEMPRE_LLENA = TagKey.create(Registries.ITEM, MoonLightCielo.id("siempre_luna_llena"));

    public static final float PLENILUNIO = 1.15F;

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
        // El Plenilunio hiere un 15 % más que un arco común, con los encantamientos que lleven los dos.
        if (evento.getSource().getDirectEntity() instanceof AbstractArrow flecha && flecha.getWeaponItem() != null && flecha.getWeaponItem().is(Reliquias.ARCO.get()))
            evento.setAmount(evento.getAmount() * PLENILUNIO);
        if (completa(evento.getEntity(), SELENITA)) evento.setAmount(evento.getAmount() * (1 - Luna.MAXIMO_ARMADURA));
        else if (completa(evento.getEntity(), ARMADURA)) evento.setAmount(evento.getAmount() * (1 - Luna.proteccion(brillo)));
    }

    /** La armadura del rey completa da velocidad y fuerza mientras se lleva puesta. */
    @SubscribeEvent
    static void reinar(PlayerTickEvent.Post evento) {
        var persona = evento.getEntity();
        if (persona.level().isClientSide || persona.tickCount % 20 != 0 || !completa(persona, REY)) return;
        persona.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50, 0, true, false, true));
        persona.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 50, 0, true, false, true));
    }

    /** Con la selenita completa, agacharse en el aire es planear. */
    @SubscribeEvent
    static void planear(PlayerTickEvent.Post evento) {
        var persona = evento.getEntity();
        if (persona.level().isClientSide || persona.onGround() || !persona.isShiftKeyDown() || persona.getAbilities().flying
            || persona.isInWater() || !completa(persona, SELENITA)) return;
        persona.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 8, 0, true, false, false));
        persona.resetFallDistance();
    }

    private static boolean completa(LivingEntity quien, TagKey<Item> cual) {
        for (var parte : PARTES) if (!quien.getItemBySlot(parte).is(cual)) return false;
        return true;
    }
}
