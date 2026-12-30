package moonlight.cielo.celestial;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import moonlight.cielo.mar.Mar;
import net.neoforged.neoforge.common.SimpleTier;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.Tier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.tags.BlockTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Position;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Las reliquias de la fase IV. Solo el alma y la corona se consiguen: las entrega `Acceso` al vencer. Las demás se sacan con un comando
 * hasta que Javier decida cómo se obtienen. Las armas y la armadura copian los números de las que ya existían, para no cambiar el
 * balance; la corona, las alas y el halo no dan nada: solo se ven.
 */
public final class Reliquias {
    private static final DeferredRegister<ArmorMaterial> MATERIALES = DeferredRegister.create(Registries.ARMOR_MATERIAL, MoonLightCielo.ID);
    private static final DeferredRegister<EntityType<?>> TIPOS = DeferredRegister.create(Registries.ENTITY_TYPE, MoonLightCielo.ID);
    private static final DeferredRegister<BlockEntityType<?>> VELAS = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MoonLightCielo.ID);

    public static final DeferredItem<Item> ALMA = Registro.OBJETOS.registerItem("alma_aelyra", p -> new Recuerdo(p, "alma_aelyra"), epico());
    public static final DeferredItem<Adorno> CORONA = Registro.OBJETOS.registerItem("corona_equilibrio", p -> new Adorno(p, EquipmentSlot.HEAD, "corona_equilibrio"), epico().stacksTo(1));

    /** 11,5 de daño contra 10 de la espada del Eclipse, a la misma velocidad. Las dos rinden siempre como en luna llena. `balance.md`. */
    private static final Tier CELESTE = new SimpleTier(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 2700, 9F, 7.5F, 22, () -> Ingredient.of(Mar.SELENITA.get()));
    public static final DeferredItem<SwordItem> LUNARIS = Registro.OBJETOS.registerItem("lunaris",
        p -> new SwordItem(CELESTE, p.attributes(SwordItem.createAttributes(CELESTE, 3, -2.4F))), epico());
    /** Provisional: igual a un arco común, con más aguante. */
    public static final DeferredItem<BowItem> ARCO = Registro.OBJETOS.registerItem("arco_plenilunio", BowItem::new, epico().durability(768));
    public static final DeferredItem<Flecha> FLECHA = Registro.OBJETOS.registerItem("flecha_celestial", Flecha::new, new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredHolder<EntityType<?>, EntityType<FlechaCelestial>> FLECHA_LANZADA = TIPOS.register("flecha_celestial",
        () -> EntityType.Builder.<FlechaCelestial>of(FlechaCelestial::new, MobCategory.MISC).sized(0.5F, 0.5F).eyeHeight(0.13F).clientTrackingRange(4).updateInterval(20).build("flecha_celestial"));

    /**
     * La defensa es la del rey: Minecraft no deja parar más del 80 % y ya se llega. Lo que sube es la dureza, que cuenta en los golpes grandes, y
     * lo que cada pieza suma en `Armadura`. Se hace sobre la selenita y, como la del rey, conserva lo que esa da completa. `balance.md`.
     */
    private static final Holder<ArmorMaterial> LUZ = MATERIALES.register("luz_eterna", () -> new ArmorMaterial(
        new EnumMap<>(Map.of(ArmorItem.Type.BOOTS, 4, ArmorItem.Type.LEGGINGS, 7, ArmorItem.Type.CHESTPLATE, 9, ArmorItem.Type.HELMET, 4, ArmorItem.Type.BODY, 14)),
        22, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(Mar.SELENITA.get()), List.of(new ArmorMaterial.Layer(MoonLightCielo.id("luz_eterna"))), 4.5F, 0.1F));
    public static final DeferredItem<ArmorItem> CASCO = armadura("casco_luz_eterna", ArmorItem.Type.HELMET);
    public static final DeferredItem<ArmorItem> PECHERA = armadura("pechera_luz_eterna", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<ArmorItem> PANTALONES = armadura("pantalones_luz_eterna", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<ArmorItem> BOTAS = armadura("botas_luz_eterna", ArmorItem.Type.BOOTS);
    /** Van en sus propias ranuras, junto con la armadura: `Cosmeticos`. No dejan volar. */
    public static final DeferredItem<Cosmetico> ALAS = Registro.OBJETOS.registerItem("alas_aelyra", p -> new Cosmetico(p, "alas_aelyra"), epico().stacksTo(1));
    public static final DeferredItem<Cosmetico> HALO = Registro.OBJETOS.registerItem("halo_luz_eterna", p -> new Cosmetico(p, "halo_luz_eterna"), epico().stacksTo(1));

    /** Solo lo entrega Aelyra al ser vencida. No tiene receta ni aparece en ningún lugar del mundo. */
    public static final DeferredItem<Item> ORO = Registro.OBJETOS.registerItem("lingote_divino", p -> new Recuerdo(p, "lingote_divino"), epico());

    public static final DeferredBlock<PedestalReliquia> PEDESTAL_LUZ = pedestal("pedestal_luz_eterna", MapColor.QUARTZ);
    public static final DeferredBlock<PedestalReliquia> PEDESTAL_SOMBRAS = pedestal("pedestal_sombras", MapColor.COLOR_PURPLE);
    public static final DeferredItem<BlockItem> PEDESTAL_LUZ_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(PEDESTAL_LUZ);
    public static final DeferredItem<BlockItem> PEDESTAL_SOMBRAS_OBJETO = Registro.OBJETOS.registerSimpleBlockItem(PEDESTAL_SOMBRAS);
    public static final Supplier<BlockEntityType<PedestalReliquia.Vitrina>> VITRINA = VELAS.register("vitrina_reliquia",
        () -> BlockEntityType.Builder.of(PedestalReliquia.Vitrina::new, PEDESTAL_LUZ.get(), PEDESTAL_SOMBRAS.get()).build(null));

    private Reliquias() {}

    private static Item.Properties epico() {
        return new Item.Properties().rarity(Rarity.EPIC).fireResistant();
    }

    private static DeferredItem<ArmorItem> armadura(String nombre, ArmorItem.Type parte) {
        return Registro.OBJETOS.registerItem(nombre, p -> new Armadura(parte, p.durability(parte.getDurability(54))), epico());
    }

    private static DeferredBlock<PedestalReliquia> pedestal(String nombre, MapColor color) {
        return Registro.BLOQUES.registerBlock(nombre, PedestalReliquia::new,
            BlockBehaviour.Properties.of().mapColor(color).noOcclusion().requiresCorrectToolForDrops().strength(3F, 9F).sound(SoundType.LODESTONE).lightLevel(estado -> 6));
    }

    static void registrar(IEventBus bus) {
        MATERIALES.register(bus);
        TIPOS.register(bus);
        VELAS.register(bus);
    }

    /** Una de cada una, para probarlas. */
    static int dar(ServerPlayer quien) {
        var todas = List.of(ALMA, CORONA, LUNARIS, ARCO, CASCO, PECHERA, PANTALONES, BOTAS, ALAS, HALO, PEDESTAL_LUZ_OBJETO, PEDESTAL_SOMBRAS_OBJETO, ORO);
        for (var cual : todas) quien.getInventory().placeItemBackInInventory(new ItemStack(cual.get()));
        quien.getInventory().placeItemBackInInventory(new ItemStack(FLECHA.get(), 64));
        return todas.size() + 1;
    }

    /** Sus piezas tienen volumen y cada una trae su propia textura: la plana de siempre no les sirve. */
    private static final class Armadura extends ArmorItem {
        /** Por pieza: medio corazón y medio punto de daño. */
        private static final double VIDA = 1, DANO = 0.5;
        private ItemAttributeModifiers suma;

        Armadura(Type parte, Properties p) {
            super(LUZ, parte, p);
        }

        @Override
        public ItemAttributeModifiers getDefaultAttributeModifiers() {
            if (suma == null) {
                var id = MoonLightCielo.id("luz_eterna." + getType().getName());
                var lugar = EquipmentSlotGroup.bySlot(getType().getSlot());
                suma = super.getDefaultAttributeModifiers()
                    .withModifierAdded(Attributes.MAX_HEALTH, new AttributeModifier(id, VIDA, AttributeModifier.Operation.ADD_VALUE), lugar)
                    .withModifierAdded(Attributes.ATTACK_DAMAGE, new AttributeModifier(id, DANO, AttributeModifier.Operation.ADD_VALUE), lugar);
            }
            return suma;
        }

        @Override
        public net.minecraft.resources.ResourceLocation getArmorTexture(ItemStack objeto, net.minecraft.world.entity.Entity quien, EquipmentSlot parte, ArmorMaterial.Layer capa, boolean adentro) {
            return MoonLightCielo.id("textures/entity/" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(this).getPath() + ".png");
        }
    }

    /** Un objeto con una línea que lo explica. */
    static final class Recuerdo extends Item {
        private final String detalle;

        Recuerdo(Properties p, String detalle) {
            super(p);
            this.detalle = detalle;
        }

        @Override
        public void appendHoverText(ItemStack objeto, TooltipContext contexto, List<Component> dice, TooltipFlag como) {
            dice.add(Component.translatable("detalle.moonlight_cielo." + detalle).withStyle(ChatFormatting.GRAY));
        }
    }

    /** Se lleva puesto y no hace nada más. */
    public static final class Adorno extends Item implements Equipable {
        private final EquipmentSlot donde;
        private final String detalle;

        Adorno(Properties p, EquipmentSlot donde, String detalle) {
            super(p);
            this.donde = donde;
            this.detalle = detalle;
        }

        @Override
        public EquipmentSlot getEquipmentSlot() {
            return donde;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level mundo, Player quien, InteractionHand mano) {
            return swapWithEquipmentSlot(this, mundo, quien, mano);
        }

        @Override
        public void appendHoverText(ItemStack objeto, TooltipContext contexto, List<Component> dice, TooltipFlag como) {
            dice.add(Component.translatable("detalle.moonlight_cielo." + detalle).withStyle(ChatFormatting.GRAY));
        }
    }

    /** Las alas y el halo. Se usa y se pone en su ranura. */
    public static final class Cosmetico extends Item {
        private final String detalle;

        Cosmetico(Properties p, String detalle) {
            super(p);
            this.detalle = detalle;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level mundo, Player quien, InteractionHand mano) {
            return Cosmeticos.usar(mundo, quien, mano);
        }

        @Override
        public void appendHoverText(ItemStack objeto, TooltipContext contexto, List<Component> dice, TooltipFlag como) {
            dice.add(Component.translatable("detalle.moonlight_cielo." + detalle).withStyle(ChatFormatting.GRAY));
            dice.add(Component.translatable("detalle.moonlight_cielo.cosmetico").withStyle(ChatFormatting.DARK_AQUA));
        }
    }

    /** Vuela y hiere como una flecha común. */
    public static final class Flecha extends ArrowItem {
        Flecha(Properties p) {
            super(p);
        }

        @Override
        public AbstractArrow createArrow(Level mundo, ItemStack municion, LivingEntity quien, ItemStack arma) {
            return new FlechaCelestial(mundo, quien, municion.copyWithCount(1), arma);
        }

        @Override
        public Projectile asProjectile(Level mundo, Position donde, ItemStack municion, Direction hacia) {
            var flecha = new FlechaCelestial(mundo, donde, municion.copyWithCount(1));
            flecha.pickup = AbstractArrow.Pickup.ALLOWED;
            return flecha;
        }
    }
}
