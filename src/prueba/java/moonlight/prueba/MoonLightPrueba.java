package moonlight.prueba;

import java.util.List;
import java.util.UUID;
import moonlight.cielo.Crater;
import moonlight.cielo.CristalBloque;
import moonlight.cielo.Memoria;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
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

    /** Un error en un JSON no detiene el juego: solo desaparece la receta. Por eso se cuentan. */
    @GameTest(template = "vacio")
    public static void lasRecetasYElBotinCargan(GameTestHelper ayuda) {
        var servidor = ayuda.getLevel().getServer();
        long recetas = servidor.getRecipeManager().getRecipes().stream()
            .filter(receta -> receta.id().getNamespace().equals(MoonLightCielo.ID)).count();
        ayuda.assertTrue(recetas == 14, "cargaron " + recetas + " recetas de 14");
        long logros = servidor.getAdvancements().getAllAdvancements().stream()
            .filter(logro -> logro.id().getNamespace().equals(MoonLightCielo.ID)).count();
        ayuda.assertTrue(logros == 5, "cargaron " + logros + " logros de 5");
        var crecido = Registro.CRISTAL_COMETA.get().defaultBlockState().setValue(CristalBloque.EDAD, 2);
        var suelta = net.minecraft.world.level.block.Block.getDrops(crecido, ayuda.getLevel(), ayuda.absolutePos(BlockPos.ZERO), null);
        ayuda.assertTrue(suelta.stream().anyMatch(o -> o.is(Registro.ESQUIRLA_CRISTAL.get())), "el cristal crecido no suelta esquirlas");
        ayuda.succeed();
    }
}
