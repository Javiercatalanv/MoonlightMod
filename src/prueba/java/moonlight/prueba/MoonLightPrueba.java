package moonlight.prueba;

import java.util.List;
import java.util.TreeSet;
import java.util.UUID;
import moonlight.cielo.Cometa;
import moonlight.cielo.Crater;
import moonlight.cielo.CristalBloque;
import moonlight.cielo.Fragmentos;
import moonlight.cielo.Memoria;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import moonlight.cielo.VigiaBloque;
import moonlight.cielo.criatura.Criaturas;
import moonlight.cielo.criatura.MedusaEstelar;
import moonlight.cielo.mar.Eclipse;
import moonlight.cielo.mar.Islas;
import moonlight.cielo.mar.Mar;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Lo que solo se puede comprobar dentro de Minecraft. */
@Mod("moonlight_prueba")
@GameTestHolder("moonlight_prueba")
@PrefixGameTestTemplate(false)
public final class MoonLightPrueba {
    @GameTest(template = "vacio")
    public static void elCraterRespetaLoConstruido(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var suelo = ayuda.absolutePos(new BlockPos(0, 1, 0)).above(20);
        for (var donde : BlockPos.betweenClosed(suelo.offset(-8, -8, -8), suelo.offset(8, 0, 8))) {
            mundo.setBlockAndUpdate(donde, Blocks.DIRT.defaultBlockState());
        }
        var construido = suelo.offset(1, 0, 1);
        mundo.setBlockAndUpdate(construido, Blocks.OAK_PLANKS.defaultBlockState());
        Crater.abrir(mundo, suelo, RandomSource.create(7));
        ayuda.assertTrue(Memoria.de(mundo.getServer()).cometaDe(suelo.below(2)) >= 1, "el cráter no recuerda su cometa");
        ayuda.assertTrue(Memoria.de(mundo.getServer()).cometaDe(suelo.offset(40, 0, 0)) == 0, "un lugar cualquiera no es de un cometa");
        ayuda.assertTrue(mundo.getBlockState(construido).is(Blocks.OAK_PLANKS), "rompió algo construido");
        ayuda.assertTrue(mundo.getBlockState(suelo).isAir(), "no abrió el cráter");
        int rocas = 0, minerales = 0, cristales = 0;
        for (var donde : BlockPos.betweenClosed(suelo.offset(-8, -8, -8), suelo.offset(8, 1, 8))) {
            var estado = mundo.getBlockState(donde);
            if (estado.is(Registro.ROCA_COMETA.get())) rocas++;
            if (estado.is(Registro.MINERAL_COMETA.get())) minerales++;
            if (estado.is(Registro.CRISTAL_COMETA.get())) cristales++;
        }
        ayuda.assertTrue(rocas > 10 && minerales > 0 && cristales > 0,
            "faltan cosas: " + rocas + " rocas, " + minerales + " minerales, " + cristales + " cristales");
        for (var donde : BlockPos.betweenClosed(suelo.offset(-8, -8, -8), suelo.offset(8, 8, 8))) {
            mundo.setBlockAndUpdate(donde, Blocks.AIR.defaultBlockState());
        }
        ayuda.succeed();
    }

    @GameTest(template = "vacio")
    public static void laMemoriaSobreviveAlReinicio(GameTestHelper ayuda) {
        var servidor = ayuda.getLevel().getServer();
        var memoria = Memoria.de(servidor);
        UUID uno = UUID.randomUUID(), otro = UUID.randomUUID();
        memoria.empezar(3);
        memoria.dibujar(uno, List.of(1, 2, 3));
        memoria.unir(uno, otro);
        var guardado = memoria.save(new CompoundTag(), servidor.registryAccess());
        ayuda.assertTrue(guardado.getLong("inicio") == 3, "no guardó el ciclo");
        ayuda.assertTrue(guardado.getCompound("cielo").getIntArray(uno.toString()).length == 3, "no guardó el dibujo");
        ayuda.assertTrue(guardado.getCompound("hilos").getUUID(otro.toString()).equals(uno), "no guardó el hilo");
        memoria.cortar(otro);
        ayuda.assertTrue(memoria.pareja(uno) == null, "cortar de un lado debe cortar de los dos");
        memoria.dibujar(uno, List.of());
        ayuda.succeed();
    }

    @GameTest(template = "vacio")
    public static void elPortalPideTresCometas(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var centro = ayuda.absolutePos(BlockPos.ZERO).above(40);
        BlockPos pieza = centro.offset(2, 0, 0);
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            if (Math.abs(x) == 2 ^ Math.abs(z) == 2) mundo.setBlockAndUpdate(centro.offset(x, 0, z), Mar.MARCO.get().defaultBlockState());
        }
        var persona = ayuda.makeMockPlayer(GameType.SURVIVAL);
        persona.getInventory().add(Fragmentos.de(1, 5));
        persona.getInventory().add(Fragmentos.de(2, 1));
        persona.getInventory().add(Fragmentos.de(0, 9));
        ayuda.assertTrue("portal_faltan".equals(Mar.encender(mundo, pieza, persona)), "se abrió con dos cometas");
        persona.getInventory().add(Fragmentos.de(7, 1));
        ayuda.assertTrue(Mar.encender(mundo, pieza, persona) == null, "no se abrió con tres cometas");
        ayuda.assertTrue(mundo.getBlockState(centro).is(Mar.PORTAL.get()), "no hay portal");
        ayuda.assertTrue(Fragmentos.distintos(persona.getInventory()).equals(new TreeSet<>(List.of(1))), "no gastó uno de cada cometa");
        mundo.setBlockAndUpdate(pieza, Blocks.AIR.defaultBlockState());
        ayuda.assertTrue(!mundo.getBlockState(centro.offset(1, 0, 0)).is(Mar.PORTAL.get()), "sin marco, el portal debe apagarse");
        ayuda.succeed();
    }

    @GameTest(template = "vacio", timeoutTicks = 200)
    public static void alEclipseSoloLoHierenLasEstrellas(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var altar = ayuda.absolutePos(BlockPos.ZERO).above(80);
        // El Eclipse da vueltas y sale del trozo de la prueba: sin esto se quedaría congelado.
        int trozoX = altar.getX() >> 4, trozoZ = altar.getZ() >> 4;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mundo.setChunkForced(trozoX + x, trozoZ + z, true);
        ayuda.assertTrue(Eclipse.invocar(mundo, altar), "no apareció");
        ayuda.assertTrue(!Eclipse.invocar(mundo, altar), "aparecieron dos");
        ayuda.assertTrue(Islas.encendidos(mundo, altar) == 0, "no apagó las estrellas");
        var eclipse = mundo.getEntitiesOfClass(Eclipse.class, new AABB(altar).inflate(40)).getFirst();
        ayuda.assertTrue(!eclipse.hurt(mundo.damageSources().generic(), 10), "lo hirieron con las estrellas apagadas");
        Islas.faroles(mundo, altar, true);
        // Un golpe enorme por ronda: cada uno debe cerrar una fase, y solo el tercero lo vence.
        for (int ronda = 0; ronda < 3; ronda++) {
            int cual = ronda;
            ayuda.runAfterDelay(20 + ronda * 40, () -> {
                ayuda.assertTrue(eclipse.debil(), "no se debilitó en la ronda " + cual);
                eclipse.invulnerableTime = 0;
                ayuda.assertTrue(eclipse.hurt(mundo.damageSources().generic(), 100_000), "débil, debe recibir daño");
                float queda = eclipse.getHealth() / eclipse.getMaxHealth();
                ayuda.assertTrue(Math.abs(queda - (2 - cual) / 3F) < 0.01F, "en la ronda " + cual + " quedó con " + queda);
            });
            if (ronda < 2) {
                ayuda.runAfterDelay(40 + ronda * 40, () -> {
                    ayuda.assertTrue(!eclipse.debil() && Islas.encendidos(mundo, altar) == 0, "al cambiar de fase debe apagar todo");
                    Islas.faroles(mundo, altar, true);
                });
            }
        }
        ayuda.runAfterDelay(110, () -> {
            var premios = mundo.getEntitiesOfClass(ItemEntity.class, new AABB(altar).inflate(40), o -> o.getItem().is(Mar.CORAZON.get()));
            ayuda.assertTrue(premios.size() == 1, "dejó " + premios.size() + " corazones");
            premios.forEach(ItemEntity::discard);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mundo.setChunkForced(trozoX + x, trozoZ + z, false);
            ayuda.succeed();
        });
    }

    @GameTest(template = "vacio", timeoutTicks = 200)
    public static void lasCriaturasSePortanBien(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var centro = ayuda.absolutePos(BlockPos.ZERO).above(120);
        for (var donde : BlockPos.betweenClosed(centro.offset(-6, -1, -6), centro.offset(6, -1, 6))) {
            mundo.setBlockAndUpdate(donde, Blocks.STONE.defaultBlockState());
        }
        mundo.setDayTime(18_000);
        var persona = ayuda.makeMockPlayer(GameType.SURVIVAL);
        var zorro = Criaturas.ZORRO.get().create(mundo);
        zorro.moveTo(centro.getX(), centro.getY(), centro.getZ(), 0, 0);
        mundo.addFreshEntity(zorro);
        persona.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Registro.FLOR_LUNAR_OBJETO.get(), 64));
        for (int n = 0; n < 60 && !zorro.isTame(); n++) zorro.mobInteract(persona, InteractionHand.MAIN_HAND);
        ayuda.assertTrue(zorro.isTame() && persona.getUUID().equals(zorro.getOwnerUUID()), "con 60 flores no se domesticó");
        // Sentarse no se prueba aquí: el juego solo obedece a un dueño que esté de verdad en el mundo.
        MedusaEstelar.nacer(mundo, centro.above(3));
        for (int n = 0; n < 9; n++) MedusaEstelar.nacer(mundo, centro.above(3));
        var medusas = mundo.getEntitiesOfClass(MedusaEstelar.class, new AABB(centro).inflate(24));
        ayuda.assertTrue(medusas.size() == 3, "nacieron " + medusas.size() + " medusas, y el máximo es 3");
        var sombra = Criaturas.SOMBRA.get().create(mundo);
        sombra.moveTo(centro.getX() + 3, centro.getY(), centro.getZ() + 3, 0, 0);
        mundo.addFreshEntity(sombra);
        ayuda.runAfterDelay(60, () -> {
            ayuda.assertTrue(medusas.stream().allMatch(m -> m.isAlive() && m.getY() > centro.getY() - 1), "una medusa se cayó");
            ayuda.assertTrue(sombra.isAlive(), "la sombra no aguantó la noche");
            mundo.setDayTime(6_000);
        });
        ayuda.runAfterDelay(110, () -> {
            ayuda.assertTrue(!sombra.isAlive(), "la sombra no se deshizo al amanecer");
            zorro.discard();
            medusas.forEach(MedusaEstelar::discard);
            ayuda.succeed();
        });
    }

    @GameTest(template = "vacio", timeoutTicks = 200)
    public static void elVigiaRevientaElFragmento(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var vigia = ayuda.absolutePos(BlockPos.ZERO).above(160);
        for (var donde : BlockPos.betweenClosed(vigia.offset(-3, -1, -3), vigia.offset(3, -1, 3))) {
            mundo.setBlockAndUpdate(donde, Blocks.DIRT.defaultBlockState());
        }
        mundo.setBlockAndUpdate(vigia, Registro.VIGIA.get().defaultBlockState().setValue(VigiaBloque.CARGA, 1));
        ayuda.assertTrue(Memoria.de(mundo.getServer()).vigias().contains(vigia), "el mundo no lo recuerda");
        Cometa.lanzarA(mundo, vigia.offset(2, -1, 2), true);
        ayuda.runAfterDelay(100, () -> {
            ayuda.assertTrue(mundo.getBlockState(vigia.offset(2, -1, 2)).is(Blocks.DIRT), "el fragmento llegó al suelo");
            ayuda.assertTrue(mundo.getBlockState(vigia).getValue(VigiaBloque.CARGA) == 0, "no gastó la carga");
            var restos = mundo.getEntitiesOfClass(ItemEntity.class, new AABB(vigia).inflate(8), o -> o.getItem().is(Registro.FRAGMENTO_COMETA.get()));
            ayuda.assertTrue(restos.size() == 1 && restos.getFirst().getItem().getCount() == 2, "no dejó los restos");
            restos.forEach(ItemEntity::discard);
            mundo.setBlockAndUpdate(vigia, Blocks.AIR.defaultBlockState());
            ayuda.assertTrue(!Memoria.de(mundo.getServer()).vigias().contains(vigia), "al sacarlo, el mundo lo sigue recordando");
            ayuda.succeed();
        });
    }

    /** Un error en un JSON no detiene el juego: solo desaparece la receta. Por eso se cuentan. */
    @GameTest(template = "vacio")
    public static void lasRecetasYElBotinCargan(GameTestHelper ayuda) {
        var servidor = ayuda.getLevel().getServer();
        long recetas = servidor.getRecipeManager().getRecipes().stream()
            .filter(receta -> receta.id().getNamespace().equals(MoonLightCielo.ID)).count();
        ayuda.assertTrue(recetas == 22, "cargaron " + recetas + " recetas de 22");
        long logros = servidor.getAdvancements().getAllAdvancements().stream()
            .filter(logro -> logro.id().getNamespace().equals(MoonLightCielo.ID)).count();
        ayuda.assertTrue(logros == 9, "cargaron " + logros + " logros de 9");
        var crecido = Registro.CRISTAL_COMETA.get().defaultBlockState().setValue(CristalBloque.EDAD, 2);
        var suelta = net.minecraft.world.level.block.Block.getDrops(crecido, ayuda.getLevel(), ayuda.absolutePos(BlockPos.ZERO), null);
        ayuda.assertTrue(suelta.stream().anyMatch(o -> o.is(Registro.ESQUIRLA_CRISTAL.get())), "el cristal crecido no suelta esquirlas");
        ayuda.succeed();
    }
}
