package moonlight.prueba;

import java.util.List;
import java.util.Locale;
import moonlight.cielo.Registro;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.celestial.Cosmeticos;
import moonlight.cielo.celestial.Reliquias;
import moonlight.cielo.mar.Mar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Lo que se gana con Aelyra: las ranuras de adorno, las recetas y los números del equipo. */
@GameTestHolder("moonlight_prueba")
@PrefixGameTestTemplate(false)
public final class RecompensasPrueba {
    private static ServerPlayer persona(GameTestHelper ayuda, int alto) {
        var piso = ayuda.absolutePos(BlockPos.ZERO).above(alto);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) ayuda.getLevel().setBlockAndUpdate(piso.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        var quien = AelyraPrueba.persona(ayuda, Vec3.atBottomCenterOf(piso));
        quien.getInventory().clearContent();
        return quien;
    }

    private static int cuenta(ServerPlayer quien, Item que) {
        int puestas = 0;
        for (int n = 0; n < Cosmeticos.CUANTAS; n++) if (Cosmeticos.de(quien).en(n).is(que)) puestas += Cosmeticos.de(quien).en(n).getCount();
        return puestas + quien.getInventory().countItem(que) + (quien.containerMenu.getCarried().is(que) ? quien.containerMenu.getCarried().getCount() : 0);
    }

    private static List<ItemEntity> sueltas(ServerPlayer cerca, Item que) {
        return cerca.serverLevel().getEntitiesOfClass(ItemEntity.class, new AABB(cerca.blockPosition()).inflate(8), e -> e.getItem().is(que));
    }

    @GameTest(template = "vacio", batch = "ranuras")
    public static void lasRanurasNoRepitenNiPierden(GameTestHelper ayuda) {
        var quien = persona(ayuda, 180);
        Item alas = Reliquias.ALAS.get(), halo = Reliquias.HALO.get(), corona = Reliquias.CORONA.get();
        quien.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Reliquias.PECHERA.get()));
        quien.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Reliquias.CASCO.get()));
        // Con la mano, junto con la armadura.
        for (var cual : List.of(alas, halo, corona)) {
            quien.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(cual));
            quien.gameMode.useItem(quien, quien.level(), quien.getMainHandItem(), InteractionHand.MAIN_HAND);
            ayuda.assertTrue(Cosmeticos.de(quien).en(Cosmeticos.ranura(new ItemStack(cual))).is(cual) && quien.getMainHandItem().isEmpty(), "no se puso " + cual);
        }
        ayuda.assertTrue(quien.getItemBySlot(EquipmentSlot.CHEST).is(Reliquias.PECHERA.get()) && quien.getItemBySlot(EquipmentSlot.HEAD).is(Reliquias.CASCO.get()), "movió la armadura");
        for (var cual : List.of(alas, halo, corona)) ayuda.assertTrue(new ItemStack(cual).getAttributeModifiers().modifiers().isEmpty(), cual + " da algo");
        ayuda.assertTrue(!quien.mayFly() && !new ItemStack(alas).canElytraFly(quien) && !quien.tryToStartFallFlying(), "deja volar");
        // Unas con otro nombre se cambian por las puestas; unas iguales, no.
        var otras = new ItemStack(alas);
        quien.setItemInHand(InteractionHand.MAIN_HAND, otras);
        quien.gameMode.useItem(quien, quien.level(), otras, InteractionHand.MAIN_HAND);
        ayuda.assertTrue(cuenta(quien, alas) == 2, "iguales: hay " + cuenta(quien, alas));
        quien.getMainHandItem().set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Otras"));
        quien.gameMode.useItem(quien, quien.level(), quien.getMainHandItem(), InteractionHand.MAIN_HAND);
        ayuda.assertTrue(Cosmeticos.de(quien).alas().getHoverName().getString().equals("Otras") && cuenta(quien, alas) == 2, "no se cambiaron");
        // La interfaz: toda clase de clics, y siempre hay las mismas.
        Cosmeticos.abrir(quien);
        ayuda.assertTrue(quien.containerMenu instanceof Cosmeticos.Ranuras, "no se abrió");
        var azar = new java.util.Random(17);
        quien.getInventory().setItem(20, new ItemStack(Items.DIRT, 64));
        for (int n = 0; n < 4000; n++) {
            var clic = List.of(ClickType.PICKUP, ClickType.QUICK_MOVE, ClickType.SWAP, ClickType.PICKUP_ALL, ClickType.QUICK_CRAFT).get(azar.nextInt(5));
            int donde = azar.nextInt(3) == 0 ? azar.nextInt(Cosmeticos.CUANTAS) : azar.nextInt(quien.containerMenu.slots.size());
            int boton = clic == ClickType.SWAP ? azar.nextInt(10) == 0 ? 40 : azar.nextInt(9) : azar.nextInt(2);
            quien.containerMenu.clicked(donde, boton, clic, quien);
            ayuda.assertTrue(cuenta(quien, alas) == 2 && cuenta(quien, halo) == 1 && cuenta(quien, corona) == 1 && cuenta(quien, Items.DIRT) == 64, "tras " + n + " clics (" + clic + "): " + cuenta(quien, alas) + ", " + cuenta(quien, halo));
            for (int cual = 0; cual < Cosmeticos.CUANTAS; cual++) {
                var hay = Cosmeticos.de(quien).en(cual);
                ayuda.assertTrue(hay.isEmpty() || Cosmeticos.ranura(hay) == cual && hay.getCount() == 1, "quedó " + hay + " en la ranura " + cual);
            }
        }
        quien.closeContainer();
        ayuda.assertTrue(cuenta(quien, alas) + sueltas(quien, alas).stream().mapToInt(e -> e.getItem().getCount()).sum() == 2, "al cerrar");
        // Lo guardado se lee igual.
        quien.getInventory().clearContent();
        Cosmeticos.vestir(quien, new ItemStack(alas));
        Cosmeticos.vestir(quien, new ItemStack(halo));
        var datos = quien.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        quien.setData(cosmeticos(), Cosmeticos.NADA);
        quien.load(datos);
        ayuda.assertTrue(Cosmeticos.de(quien).alas().is(alas) && Cosmeticos.de(quien).halo().is(halo), "no se guardaron");
        // Las de antes, que iban en la armadura, pasan solas a su lugar.
        quien.setData(cosmeticos(), Cosmeticos.NADA);
        quien.setItemSlot(EquipmentSlot.CHEST, new ItemStack(alas));
        quien.setItemSlot(EquipmentSlot.HEAD, new ItemStack(halo));
        quien.doTick();
        ayuda.assertTrue(quien.getItemBySlot(EquipmentSlot.CHEST).isEmpty() && Cosmeticos.de(quien).alas().is(alas) && Cosmeticos.de(quien).halo().is(halo), "no se mudaron");
        sueltas(quien, alas).forEach(Entity::discard);
        // La corona de antes iba en el casco.
        quien.setItemSlot(EquipmentSlot.HEAD, new ItemStack(corona));
        quien.doTick();
        ayuda.assertTrue(quien.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && Cosmeticos.de(quien).corona().is(corona), "la corona no se mudó");
        AelyraPrueba.sacar(ayuda, quien);
        ayuda.succeed();
    }

    @SuppressWarnings("unchecked")
    private static net.neoforged.neoforge.attachment.AttachmentType<Cosmeticos> cosmeticos() {
        return (net.neoforged.neoforge.attachment.AttachmentType<Cosmeticos>) net.neoforged.neoforge.registries.NeoForgeRegistries.ATTACHMENT_TYPES.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("moonlight_cielo", "cosmeticos"));
    }

    @GameTest(template = "vacio", batch = "ranuras_muerte")
    public static void alMorirSiguenLasReglas(GameTestHelper ayuda) {
        var regla = ayuda.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        Item alas = Reliquias.ALAS.get(), halo = Reliquias.HALO.get();
        for (boolean guarda : new boolean[] {false, true}) {
            regla.set(guarda, ayuda.getLevel().getServer());
            var quien = persona(ayuda, guarda ? 200 : 190);
            Cosmeticos.vestir(quien, new ItemStack(alas));
            Cosmeticos.vestir(quien, new ItemStack(halo));
            Cosmeticos.vestir(quien, new ItemStack(Reliquias.CORONA.get()));
            quien.hurt(quien.damageSources().genericKill(), Float.MAX_VALUE);
            ayuda.assertTrue(quien.isDeadOrDying(), "no murió");
            int cayeron = sueltas(quien, alas).size() + sueltas(quien, halo).size();
            sueltas(quien, alas).forEach(Entity::discard);
            sueltas(quien, halo).forEach(Entity::discard);
            int coronas = sueltas(quien, Reliquias.CORONA.get()).size();
            sueltas(quien, Reliquias.CORONA.get()).forEach(Entity::discard);
            var nueva = quien.getServer().getPlayerList().respawn(quien, false, Entity.RemovalReason.KILLED);
            int quedan = cuenta(nueva, alas) + cuenta(nueva, halo);
            ayuda.assertTrue(cayeron == (guarda ? 0 : 2) && quedan == (guarda ? 2 : 0), "con keepInventory " + guarda + " cayeron " + cayeron + " y quedaron " + quedan);
            ayuda.assertTrue(coronas == (guarda ? 0 : 1) && cuenta(nueva, Reliquias.CORONA.get()) == (guarda ? 1 : 0), "la corona, con keepInventory " + guarda);
            // Volver del End no es morir.
            if (guarda) {
                var vuelve = nueva.getServer().getPlayerList().respawn(nueva, true, Entity.RemovalReason.CHANGED_DIMENSION);
                ayuda.assertTrue(cuenta(vuelve, alas) + cuenta(vuelve, halo) == 2, "se perdieron al volver del End");
                nueva = vuelve;
            }
            AelyraPrueba.sacar(ayuda, nueva);
        }
        regla.set(false, ayuda.getLevel().getServer());
        ayuda.succeed();
    }

    // ------------------------------------------------------------- las recetas

    private static ItemStack herreria(GameTestHelper ayuda, ItemStack plantilla, ItemStack base, ItemStack suma) {
        var entra = new SmithingRecipeInput(plantilla, base, suma);
        return ayuda.getLevel().getRecipeManager().getRecipeFor(RecipeType.SMITHING, entra, ayuda.getLevel()).map(r -> r.value().assemble(entra, ayuda.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static ItemStack mesa(GameTestHelper ayuda, ItemLike... nueve) {
        var entra = CraftingInput.of(3, 3, java.util.Arrays.stream(nueve).map(que -> que == null ? ItemStack.EMPTY : new ItemStack(que)).toList());
        return ayuda.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, entra, ayuda.getLevel()).map(r -> r.value().assemble(entra, ayuda.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static Item del(String cual) {
        var que = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("moonlight_cielo", cual));
        if (que == Items.AIR) throw new AssertionError("no existe " + cual);
        return que;
    }

    @GameTest(template = "vacio")
    public static void lasRecetasDanLoQueDicen(GameTestHelper ayuda) {
        var alma = new ItemStack(Reliquias.ALMA.get());
        var bloque = new ItemStack(Registro.LINGOTE_LUNAR.get() == null ? Items.AIR : del("bloque_lunar"));
        var filo = ayuda.getLevel().registryAccess().holderOrThrow(Enchantments.SHARPNESS);
        var espada = new ItemStack(Registro.ESPADA_LUNAR.get());
        espada.enchant(filo, 5);
        var lunaris = herreria(ayuda, bloque, espada, alma);
        ayuda.assertTrue(lunaris.is(Reliquias.LUNARIS.get()) && lunaris.getEnchantmentLevel(filo) == 5, "Lunaris: " + lunaris);
        ayuda.assertTrue(herreria(ayuda, bloque, new ItemStack(Items.BOW), alma).is(Reliquias.ARCO.get()), "el arco");
        var oro = new ItemStack(Reliquias.ORO.get());
        var cristal = new ItemStack(del("cristal_celestial"));
        for (var parte : List.of("casco", "pechera", "pantalones", "botas")) {
            ayuda.assertTrue(herreria(ayuda, oro, new ItemStack(del(parte + "_selenita")), cristal).is(del(parte + "_luz_eterna")), parte);
            ayuda.assertTrue(herreria(ayuda, new ItemStack(del("oro_divino")), new ItemStack(del(parte + "_selenita")), cristal).isEmpty(), "con la greca de las ruinas no");
            ayuda.assertTrue(herreria(ayuda, bloque, new ItemStack(del(parte + "_selenita")), new ItemStack(Castillos.ALMA.get())).is(del(parte + "_rey")), "la del rey sigue igual");
        }
        ItemLike p = Items.FEATHER, c = del("cristal_celestial"), o = Reliquias.ORO.get(), e = del("esquirla_cristal"), l = del("lingote_lunar"), m = del("marmol_pulido"), n = del("ladrillo_nocturno");
        ayuda.assertTrue(mesa(ayuda, p, c, p, o, p, o, p, null, p).is(Reliquias.ALAS.get()), "las alas");
        ayuda.assertTrue(mesa(ayuda, e, l, e, l, null, l, e, o, e).is(Reliquias.HALO.get()), "el halo");
        ayuda.assertTrue(mesa(ayuda, null, o, null, null, del("marmol_cincelado"), null, m, m, m).is(Reliquias.PEDESTAL_LUZ_OBJETO.get()), "un pedestal");
        ayuda.assertTrue(mesa(ayuda, null, del("cristal_eclipse"), null, null, del("obsidiana_real"), null, n, n, n).is(Reliquias.PEDESTAL_SOMBRAS_OBJETO.get()), "el otro pedestal");
        ItemLike a = Items.ARROW, r = del("piedra_lunar");
        ayuda.assertTrue(mesa(ayuda, a, a, a, a, Mar.SELENITA.get(), a, a, a, a).getCount() == 8, "las flechas");
        ayuda.assertTrue(mesa(ayuda, r, r, r, r, Mar.SELENITA.get(), r, r, r, r).is(del("marmol_celestial")), "el mármol");
        // El oro divino y las almas solo los da la victoria: ninguna receta los entrega.
        for (var receta : ayuda.getLevel().getRecipeManager().getRecipes()) {
            var sale = receta.value().getResultItem(ayuda.getLevel().registryAccess());
            ayuda.assertTrue(!sale.is(Reliquias.ORO.get()) && !sale.is(Reliquias.ALMA.get()) && !sale.is(Reliquias.CORONA.get()), receta.id() + " lo entrega");
        }
        ayuda.succeed();
    }

    // ------------------------------------------------------------- los números

    private static final EquipmentSlot[] PARTES = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static void viste(ServerPlayer quien, String cual) {
        var nombres = cual.equals("lunares") ? List.of("casco_lunar", "pechera_lunar", "pantalones_lunares", "botas_lunares") : List.of("casco_" + cual, "pechera_" + cual, "pantalones_" + cual, "botas_" + cual);
        for (int n = 0; n < 4; n++) quien.setItemSlot(PARTES[n], new ItemStack(del(nombres.get(n))));
    }

    /** Lo que vive de verdad un tiempo: así se aplican los atributos y los efectos de llevar el conjunto. */
    private static void pasa(ServerPlayer quien, int ticks) {
        for (int n = 0; n < ticks; n++) {
            quien.tickCount++;
            quien.doTick();
        }
        quien.getFoodData().setFoodLevel(20);
    }

    private static double golpe(ServerPlayer quien, ItemStack arma) {
        var mundo = quien.serverLevel();
        quien.setItemInHand(InteractionHand.MAIN_HAND, arma);
        pasa(quien, 45);
        var blanco = EntityType.IRON_GOLEM.create(mundo);
        blanco.setNoAi(true);
        blanco.moveTo(quien.getX(), quien.getY(), quien.getZ() + 1);
        blanco.setHealth(blanco.getMaxHealth());
        mundo.addFreshEntity(blanco);
        quien.attack(blanco);
        double quita = blanco.getMaxHealth() - blanco.getHealth();
        blanco.discard();
        return quita;
    }

    /** De una criatura y en dificultad normal, que no cambia el golpe. Entre personas, en estas pruebas no se puede. */
    private static double recibe(ServerPlayer quien, net.minecraft.world.entity.LivingEntity otro, float cuanto) {
        quien.setHealth(quien.getMaxHealth());
        quien.invulnerableTime = 0;
        quien.hurt(otro.damageSources().mobAttack(otro), cuanto);
        double quita = quien.getMaxHealth() - quien.getHealth();
        if (quien.isDeadOrDying()) throw new AssertionError("un golpe de " + cuanto + " la mató: no sirve para medir");
        quien.setHealth(quien.getMaxHealth());
        return quita;
    }

    /** Un 15 % sobre lo que haría la misma flecha con un arco común, lleve el encantamiento que lleve. */
    @GameTest(template = "vacio", batch = "arco")
    public static void elPlenilunioHiereMas(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var quien = persona(ayuda, 230);
        var poder = mundo.registryAccess().holderOrThrow(Enchantments.POWER);
        for (int nivel : new int[] {0, 5}) {
            var quita = new float[2];
            for (int n = 0; n < 2; n++) {
                var arma = new ItemStack(n == 0 ? Items.BOW : Reliquias.ARCO.get());
                if (nivel > 0) arma.enchant(poder, nivel);
                var flecha = new net.minecraft.world.entity.projectile.Arrow(mundo, quien, new ItemStack(Items.ARROW), arma);
                var blanco = EntityType.IRON_GOLEM.create(mundo);
                blanco.setNoAi(true);
                blanco.moveTo(quien.getX(), quien.getY(), quien.getZ() + 1.5);
                mundo.addFreshEntity(blanco);
                flecha.setPos(blanco.getX(), blanco.getY() + 1, blanco.getZ() - 0.9);
                flecha.shoot(0, 0, 1, 3, 0);
                mundo.addFreshEntity(flecha);
                flecha.tick();
                quita[n] = blanco.getMaxHealth() - blanco.getHealth();
                blanco.discard();
                flecha.discard();
            }
            System.out.println(String.format(Locale.ROOT, "BALANCE arco|Poder %d|común %.2f|Plenilunio %.2f", nivel, quita[0], quita[1]));
            ayuda.assertTrue(quita[0] > 0 && Math.abs(quita[1] / quita[0] - 1.15F) < 0.01F, "con Poder " + nivel + ": " + quita[0] + " y " + quita[1]);
        }
        AelyraPrueba.sacar(ayuda, quien);
        ayuda.succeed();
    }

    @GameTest(template = "vacio", batch = "balance", timeoutTicks = 400)
    public static void elEquipoNuevoSuperaAlAnterior(GameTestHelper ayuda) {
        var quien = persona(ayuda, 210);
        var otro = EntityType.IRON_GOLEM.create(ayuda.getLevel());
        ayuda.getLevel().getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
        // Quien recién llega no recibe daño por 60 ticks.
        ayuda.runAfterDelay(90, () -> {
            var filo = ayuda.getLevel().registryAccess().holderOrThrow(Enchantments.SHARPNESS);
            double[][] pega = new double[3][4];
            String[] armas = {"espada_lunar", "espada_eclipse", "lunaris"}, trajes = {"selenita", "rey", "luz_eterna"};
            for (int n = 0; n < 3; n++) for (int k = 0; k < 2; k++) {
                for (var parte : PARTES) quien.setItemSlot(parte, ItemStack.EMPTY);
                quien.removeAllEffects();
                var arma = new ItemStack(del(armas[n]));
                if (k == 1) arma.enchant(filo, 5);
                pega[n][k] = golpe(quien, arma);
            }
            for (int n = 0; n < 3; n++) System.out.println(String.format(Locale.ROOT, "BALANCE arma|%s|%.2f|%.2f", armas[n], pega[n][0], pega[n][1]));
            double limpia = pega[2][0] / pega[1][0], filosa = pega[2][1] / pega[1][1];
            float[] golpes = {4, 6, 10, 15, 20, 30, 40};
            double[] vida = new double[3], dano = new double[3];
            double[][] quita = new double[3][golpes.length];
            for (int n = 0; n < 3; n++) {
                for (var parte : PARTES) quien.setItemSlot(parte, ItemStack.EMPTY);
                quien.removeAllEffects();
                viste(quien, trajes[n]);
                dano[n] = golpe(quien, new ItemStack(del("espada_eclipse")));
                vida[n] = quien.getMaxHealth();
                var renglon = new StringBuilder(String.format(Locale.ROOT, "BALANCE traje|%s|vida %.0f|armadura %.0f|dureza %.1f|pega %.2f", trajes[n], vida[n], quien.getAttributeValue(Attributes.ARMOR), quien.getAttributeValue(Attributes.ARMOR_TOUGHNESS), dano[n]));
                for (int g = 0; g < golpes.length; g++) {
                    quita[n][g] = recibe(quien, otro, golpes[g]);
                    renglon.append(String.format(Locale.ROOT, "|%.0f: %.2f", golpes[g], quita[n][g]));
                }
                System.out.println(renglon);
            }
            var aguanta = new StringBuilder("BALANCE luz contra rey|pega " + String.format(Locale.ROOT, "%.3f", dano[2] / dano[1]));
            double suma = 0;
            for (int g = 0; g < golpes.length; g++) {
                double k = vida[2] / quita[2][g] / (vida[1] / quita[1][g]);
                suma += k * dano[2] / dano[1] / golpes.length;
                aguanta.append(String.format(Locale.ROOT, "|%.0f: %.3f", golpes[g], k));
                ayuda.assertTrue(k > 1.15 && k < 1.35, "aguanta " + k + " veces lo del rey con golpes de " + golpes[g]);
                ayuda.assertTrue(quita[2][g] > golpes[g] * 0.17, "casi no recibe daño");
            }
            System.out.println(aguanta + String.format(Locale.ROOT, "|las dos cosas %.3f|Lunaris contra Eclipse %.3f y con Filo V %.3f", suma, limpia, filosa));
            ayuda.assertTrue(limpia > 1.1 && limpia < 1.16 && filosa > 1.08 && filosa < 1.16, "Lunaris: " + limpia + " y " + filosa);
            ayuda.assertTrue(suma > 1.08 && suma < 1.17, "el conjunto: " + suma);
            AelyraPrueba.sacar(ayuda, quien);
            ayuda.succeed();
        });
    }
}
