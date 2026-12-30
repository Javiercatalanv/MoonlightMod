package moonlight.prueba;

import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.UUID;
import moonlight.cielo.celestial.Celestial;
import moonlight.cielo.celestial.FlechaCelestial;
import moonlight.cielo.celestial.PedestalReliquia;
import moonlight.cielo.celestial.Reliquias;
import moonlight.cielo.celestial.UltimaEscena;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Lo de la fase IV que no necesita el santuario: lo que viaja por la red y las reliquias. El resto está en `SantuarioPrueba`. */
@GameTestHolder("moonlight_prueba")
@PrefixGameTestTemplate(false)
public final class DesenlacePrueba {
    @GameTest(template = "vacio")
    public static void laEscenaFinalViajaEntera(GameTestHelper ayuda) {
        for (var acto : UltimaEscena.Acto.values()) for (var quien : new UUID[] {null, new UUID(77, -9)}) {
            long t = 123_456_789_012L;
            var escena = new UltimaEscena(acto, t, t - 900, 0b1010, List.of(0L, t - 40, 0L, t - 2), t + 800, t - 60, quien);
            var paquete = new RegistryFriendlyByteBuf(Unpooled.buffer(), ayuda.getLevel().registryAccess(), net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
            UltimaEscena.CODEC.encode(paquete, escena);
            int pesa = paquete.readableBytes();
            ayuda.assertTrue(UltimaEscena.CODEC.decode(paquete).equals(escena) && paquete.readableBytes() == 0, "no llegó igual en " + acto);
            ayuda.assertTrue(pesa < 80, "pesa " + pesa + " bytes");
        }
        ayuda.succeed();
    }

    /** Los sonidos se cortan por su canal: todo lo que suena en la pelea va en el mismo. */
    @GameTest(template = "vacio")
    public static void loQueSuenaSePuedeCortar(GameTestHelper ayuda) {
        for (var tipo : List.of(Celestial.AELYRA, Celestial.REY, Celestial.CERROJO, Celestial.SERAFIN, Celestial.REFLEJO)) {
            var quien = tipo.get().create(ayuda.getLevel());
            ayuda.assertTrue(quien != null && quien.getSoundSource() == net.minecraft.sounds.SoundSource.HOSTILE, tipo.getId() + " suena en otro canal");
        }
        ayuda.succeed();
    }

    @GameTest(template = "vacio", batch = "reliquias")
    public static void elPedestalGuardaYDevuelve(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var donde = ayuda.absolutePos(BlockPos.ZERO).above(150);
        mundo.setBlockAndUpdate(donde, Reliquias.PEDESTAL_LUZ.get().defaultBlockState());
        var quien = AelyraPrueba.persona(ayuda, Vec3.atCenterOf(donde).add(0, 0, 2));
        quien.getInventory().clearContent();
        var golpe = new BlockHitResult(Vec3.atCenterOf(donde), Direction.UP, donde, false);
        var espada = new ItemStack(Reliquias.LUNARIS.get());
        espada.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("La mía"));
        quien.setItemInHand(InteractionHand.MAIN_HAND, espada.copy());
        quien.gameMode.useItemOn(quien, mundo, quien.getMainHandItem(), InteractionHand.MAIN_HAND, golpe);
        var vitrina = (PedestalReliquia.Vitrina) mundo.getBlockEntity(donde);
        ayuda.assertTrue(quien.getMainHandItem().isEmpty() && ItemStack.matches(vitrina.que(), espada), "no la dejó");
        // Con otra cosa en la mano no se cambia ni se pierde.
        quien.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reliquias.ALMA.get(), 3));
        quien.gameMode.useItemOn(quien, mundo, quien.getMainHandItem(), InteractionHand.MAIN_HAND, golpe);
        ayuda.assertTrue(quien.getInventory().countItem(Reliquias.ALMA.get()) == 3 && quien.getInventory().countItem(Reliquias.LUNARIS.get()) + vitrina.que().getCount() == 1, "se perdió o se repitió");
        // Lo guardado vuelve a leerse igual.
        if (!vitrina.que().isEmpty()) {
            var datos = vitrina.saveWithoutMetadata(mundo.registryAccess());
            var otra = new PedestalReliquia.Vitrina(donde, vitrina.getBlockState());
            otra.loadWithComponents(datos, mundo.registryAccess());
            ayuda.assertTrue(ItemStack.matches(otra.que(), espada), "no se guardó igual");
        }
        mundo.destroyBlock(donde, true);
        int sueltas = mundo.getEntitiesOfClass(ItemEntity.class, new AABB(donde).inflate(4), e -> e.getItem().is(Reliquias.LUNARIS.get())).size();
        ayuda.assertTrue(sueltas + quien.getInventory().countItem(Reliquias.LUNARIS.get()) == 1, "al romperlo hay " + sueltas);
        mundo.getEntitiesOfClass(ItemEntity.class, new AABB(donde).inflate(4)).forEach(ItemEntity::discard);
        AelyraPrueba.sacar(ayuda, quien);
        ayuda.succeed();
    }

    @GameTest(template = "vacio", batch = "reliquias")
    public static void lasReliquiasSePonenYNoDanPoderes(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var piso = ayuda.absolutePos(BlockPos.ZERO).above(170);
        mundo.setBlockAndUpdate(piso.below(), Blocks.STONE.defaultBlockState());
        var quien = AelyraPrueba.persona(ayuda, Vec3.atBottomCenterOf(piso));
        quien.getInventory().clearContent();
        for (var cual : List.of(Reliquias.CORONA, Reliquias.HALO, Reliquias.ALAS)) {
            quien.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(cual.get()));
            cual.get().use(mundo, quien, InteractionHand.MAIN_HAND);
            var puesto = quien.getItemBySlot(cual.get().getEquipmentSlot());
            ayuda.assertTrue(puesto.is(cual.get()), "no se puso " + cual.getId());
            ayuda.assertTrue(puesto.getAttributeModifiers().modifiers().isEmpty(), cual.getId() + " da algo");
            ayuda.assertTrue(!quien.mayFly() && !puesto.canElytraFly(quien), cual.getId() + " deja volar");
            quien.setItemSlot(cual.get().getEquipmentSlot(), ItemStack.EMPTY);
            quien.getInventory().clearContent();
        }
        for (var pieza : List.of(Reliquias.CASCO, Reliquias.PECHERA, Reliquias.PANTALONES, Reliquias.BOTAS)) quien.setItemSlot(pieza.get().getEquipmentSlot(), new ItemStack(pieza.get()));
        // Un tiro con el arco sale con su flecha y gasta una.
        quien.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reliquias.ARCO.get()));
        quien.getInventory().setItem(9, new ItemStack(Reliquias.FLECHA.get(), 5));
        Reliquias.ARCO.get().releaseUsing(quien.getMainHandItem(), mundo, quien, 72000 - 25);
        var flechas = mundo.getEntitiesOfClass(FlechaCelestial.class, new AABB(piso).inflate(12));
        ayuda.assertTrue(flechas.size() == 1 && quien.getInventory().countItem(Reliquias.FLECHA.get()) == 4, "salieron " + flechas.size());
        ayuda.assertTrue(flechas.getFirst().getPickupItemStackOrigin().is(Reliquias.FLECHA.get()), "se recoge otra cosa");
        flechas.forEach(FlechaCelestial::discard);
        ayuda.assertTrue(quien.getItemBySlot(EquipmentSlot.CHEST).is(Reliquias.PECHERA.get()), "la armadura");
        AelyraPrueba.sacar(ayuda, quien);
        mundo.removeBlock(piso.below(), false);
        ayuda.succeed();
    }
}
