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
import moonlight.cielo.Tronos;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.castillo.MoonKing;
import moonlight.cielo.castillo.MoonKnight;
import moonlight.cielo.castillo.PedestalBloque;
import moonlight.cielo.castillo.Ritual;
import moonlight.cielo.castillo.TronoBloque;
import moonlight.cielo.criatura.Criaturas;
import moonlight.cielo.criatura.MedusaEstelar;
import moonlight.cielo.libro.Entrada;
import moonlight.cielo.libro.Libro;
import moonlight.cielo.mar.AltarBloque;
import moonlight.cielo.mar.Eclipse;
import moonlight.cielo.mar.Islas;
import moonlight.cielo.mar.Mar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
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
        // Un golpe enorme por ronda a cada mitad: ninguno salta de fase, y solo al caer las dos termina.
        for (int ronda = 0; ronda < 3; ronda++) {
            int cual = ronda;
            ayuda.runAfterDelay(20 + ronda * 40, () -> {
                var todos = mundo.getEntitiesOfClass(Eclipse.class, new AABB(altar).inflate(40), Eclipse::isAlive);
                ayuda.assertTrue(todos.size() == (cual == 0 ? 1 : 2), "en la ronda " + cual + " hay " + todos.size());
                for (var cada : todos) {
                    ayuda.assertTrue(cada.debil(), "no se debilitó en la ronda " + cual);
                    ayuda.assertTrue(cual == 0 ? cada.forma() == Eclipse.ENTERO : cual == 1 ? cada.forma() == Eclipse.MITAD
                        : cada.forma() == (cada == eclipse ? Eclipse.SOL : Eclipse.LUNA), "en la ronda " + cual + " tiene la forma " + cada.forma());
                    cada.invulnerableTime = 0;
                    ayuda.assertTrue(cada.hurt(mundo.damageSources().generic(), 100_000), "débil, debe recibir daño");
                    float queda = cada.getHealth() / cada.getMaxHealth();
                    ayuda.assertTrue(Math.abs(queda - (cual == 0 ? 2 / 3F : cual == 1 ? 0.5F : 0)) < 0.01F, "en la ronda " + cual + " quedó con " + queda);
                }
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
            ayuda.assertTrue(mundo.getBlockState(altar).getValue(AltarBloque.VENCIDO), "el altar no recuerda que lo vencieron");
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
        // Sobre el mismo trozo de la prueba: el de al lado puede estar cargado y no avanzar.
        sombra.moveTo(centro.getX() + 0.5, centro.getY(), centro.getZ() + 0.5, 0, 0);
        // Quieta, para que no se vaya de ahí.
        sombra.setNoAi(true);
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

    /** De punta a punta: el rey cae en tres rondas, y para que vuelva hay que llenar los pedestales y vencer a la guardia. */
    // El plazo es largo porque aquí los ticks corren mucho más rápido que la carga de los trozos.
    // Y va en su propia tanda: la prueba del Eclipse, al terminar, suelta los trozos que comparten.
    @GameTest(template = "vacio", batch = "rey", timeoutTicks = 30_000)
    public static void elMoonKingVuelveConOfrendas(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var trono = ayuda.absolutePos(BlockPos.ZERO).above(200);
        int trozoX = trono.getX() >> 4, trozoZ = trono.getZ() >> 4;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) mundo.setChunkForced(trozoX + x, trozoZ + z, true);
        for (var donde : BlockPos.betweenClosed(trono.offset(-12, -1, -24), trono.offset(12, -1, 8))) {
            mundo.setBlockAndUpdate(donde, Blocks.STONE.defaultBlockState());
        }
        mundo.setBlockAndUpdate(trono, Castillos.TRONO.get().defaultBlockState());
        for (int n = 0; n < 4; n++) {
            mundo.setBlockAndUpdate(trono.offset(n % 2 == 0 ? -5 : 5, 0, n < 2 ? -13 : -20),
                Castillos.PEDESTAL.get().defaultBlockState().setValue(PedestalBloque.PIDE, n));
        }
        var rey = MoonKing.invocar(mundo, trono);
        float[] quedan = {0.6F, 0.25F, 0};
        var pasos = ayuda.startSequence();
        for (int ronda = 0; ronda < 3; ronda++) {
            int cual = ronda;
            // Mientras llama a sus soldados no recibe daño: se espera a que termine, no una hora fija.
            pasos.thenWaitUntil(() -> ayuda.assertTrue(rey.tickCount > 0 && rey.fase() == cual && rey.accion() != MoonKing.LLAMADA,
                "el rey no salió de la fase " + rey.fase() + ", con " + rey.tickCount + " ticks de vida")).thenExecute(() -> {
                // En cada cambio de fase salen del suelo soldados de sombra, y mientras salen no se les puede pegar.
                var sombras = mundo.getEntitiesOfClass(MoonKnight.class, new AABB(trono).inflate(40));
                ayuda.assertTrue(sombras.stream().allMatch(MoonKnight::deSombra) && (cual == 0 ? sombras.isEmpty() : !sombras.isEmpty() && sombras.size() <= 4),
                    "en la fase " + cual + " había " + sombras.size() + " sombras");
                for (var soldado : sombras) if (soldado.saliendo()) ayuda.assertTrue(!soldado.hurt(mundo.damageSources().generic(), 5), "le pegaron saliendo del suelo");
                rey.invulnerableTime = 0;
                rey.hurt(mundo.damageSources().generic(), 100_000);
                float queda = rey.getHealth() / rey.getMaxHealth();
                ayuda.assertTrue(Math.abs(queda - quedan[cual]) < 0.01F, "en la ronda " + cual + " quedó con " + queda);
            });
        }
        pasos.thenIdle(45).thenExecute(() -> {
            var zona = new AABB(trono).inflate(40);
            var almas = mundo.getEntitiesOfClass(ItemEntity.class, zona, o -> o.getItem().is(Castillos.ALMA.get()));
            ayuda.assertTrue(almas.size() == 1, "dejó " + almas.size() + " almas");
            ayuda.assertTrue(mundo.getBlockState(trono).getValue(TronoBloque.VENCIDO), "el trono no recuerda que lo vencieron");
            ayuda.assertTrue(mundo.getEntitiesOfClass(MoonKnight.class, zona).isEmpty(), "las sombras no se deshicieron con él");
            almas.forEach(ItemEntity::discard);
            // Las ofrendas, una por una, con la mano.
            var persona = ayuda.makeMockPlayer(GameType.SURVIVAL);
            for (int n = 0; n < 4; n++) {
                var donde = trono.offset(n % 2 == 0 ? -5 : 5, 0, n < 2 ? -13 : -20);
                persona.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PedestalBloque.ofrenda(n)));
                mundo.getBlockState(donde).useItemOn(persona.getMainHandItem(), mundo, persona, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(donde), Direction.UP, donde, false));
                ayuda.assertTrue(mundo.getBlockState(donde).getValue(PedestalBloque.LLENO) && persona.getMainHandItem().isEmpty(), "no aceptó la ofrenda " + n);
            }
            Ritual.guardia(mundo, trono, java.util.stream.IntStream.range(0, 4).mapToObj(n -> trono.offset(n % 2 == 0 ? -5 : 5, 0, n < 2 ? -13 : -20)).toList());
        });
        // Sin nadie cerca la guardia se retira, y las ofrendas quedan.
        pasos.thenIdle(300).thenExecute(() -> {
            ayuda.assertTrue(!Ritual.hay(trono), "la guardia sigue esperando a nadie");
            ayuda.assertTrue(mundo.getBlockState(trono.offset(5, 0, -13)).getValue(PedestalBloque.LLENO), "se perdieron las ofrendas");
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) mundo.setChunkForced(trozoX + x, trozoZ + z, false);
        }).thenSucceed();
    }

    /** El trono se enciende sesenta ticks antes de que aparezca el rey: uno solo, sin cobrar nada antes, y sin nada a medias si se cancela. */
    @SuppressWarnings("removal")
    @GameTest(template = "vacio", batch = "trono", timeoutTicks = 30_000)
    public static void elTronoDespiertaAntesQueElRey(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var trono = ayuda.absolutePos(BlockPos.ZERO).above(200);
        int trozoX = trono.getX() >> 4, trozoZ = trono.getZ() >> 4;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) mundo.setChunkForced(trozoX + x, trozoZ + z, true);
        for (var donde : BlockPos.betweenClosed(trono.offset(-12, -1, -24), trono.offset(12, -1, 8))) mundo.setBlockAndUpdate(donde, Blocks.STONE.defaultBlockState());
        var pedestales = java.util.stream.IntStream.range(0, 4).mapToObj(n -> trono.offset(n % 2 == 0 ? -5 : 5, 0, n < 2 ? -13 : -20)).toList();
        for (int n = 0; n < 4; n++) mundo.setBlockAndUpdate(pedestales.get(n), Castillos.PEDESTAL.get().defaultBlockState().setValue(PedestalBloque.PIDE, n).setValue(PedestalBloque.LLENO, true));
        mundo.setBlockAndUpdate(trono, Castillos.TRONO.get().defaultBlockState());
        var persona = ayuda.makeMockServerPlayerInLevel();
        persona.setGameMode(GameType.CREATIVE);
        persona.teleportTo(mundo, trono.getX() + 0.5, trono.getY(), trono.getZ() - 9.5, 0, 0);
        java.util.function.IntSupplier reyes = () -> mundo.getEntitiesOfClass(MoonKing.class, new AABB(trono).inflate(60), MoonKing::isAlive).size();
        java.util.function.BooleanSupplier llenos = () -> pedestales.stream().allMatch(p -> mundo.getBlockState(p).getValue(PedestalBloque.LLENO));
        Runnable tocar = () -> mundo.getBlockState(trono).useWithoutItem(mundo, persona, new BlockHitResult(Vec3.atCenterOf(trono), Direction.UP, trono, false));
        long[] desde = new long[1];
        var pasos = ayuda.startSequence().thenIdle(5).thenExecute(() -> {
            tocar.run();
            ayuda.assertTrue(Tronos.despierta(mundo, trono) && Ritual.hay(trono) && reyes.getAsInt() == 0, "no empezó a encenderse");
            // Si el trono desaparece no aparece nadie, y se puede volver a empezar.
            mundo.setBlockAndUpdate(trono, Blocks.AIR.defaultBlockState());
        }).thenIdle(3).thenExecute(() -> {
            ayuda.assertTrue(!Tronos.despierta(mundo, trono) && !Ritual.hay(trono), "quedó una reserva suelta");
            mundo.setBlockAndUpdate(trono, Castillos.TRONO.get().defaultBlockState());
        });
        for (boolean ofrenda : new boolean[] {false, true}) {
            if (!ofrenda) pasos.thenExecute(() -> {
                desde[0] = mundo.getGameTime();
                // Dos a la vez.
                tocar.run();
                tocar.run();
            });
            else pasos.thenExecute(() -> {
                mundo.setBlockAndUpdate(trono, Castillos.TRONO.get().defaultBlockState().setValue(TronoBloque.VENCIDO, true));
                tocar.run();
                tocar.run();
                ayuda.assertTrue(Tronos.de(mundo, trono) == Tronos.Estado.OCUPADO, "con la guardia la llama se apaga");
            }).thenWaitUntil(() -> {
                for (var soldado : mundo.getEntitiesOfClass(MoonKnight.class, new AABB(trono).inflate(40))) soldado.discard();
                ayuda.assertTrue(Tronos.despierta(mundo, trono), "la guardia sigue");
                desde[0] = mundo.getGameTime();
            });
            pasos.thenWaitUntil(() -> {
                long va = mundo.getGameTime() - desde[0];
                if (va < 58 && (reyes.getAsInt() != 0 || !llenos.getAsBoolean())) throw new IllegalStateException("a los " + va + " ticks había " + reyes.getAsInt() + " reyes, o ya se había cobrado");
                ayuda.assertTrue(reyes.getAsInt() > 0, "todavía no aparece");
                if (va < 59 || va > 62) throw new IllegalStateException("apareció a los " + va);
            }).thenIdle(3).thenExecute(() -> {
                ayuda.assertTrue(reyes.getAsInt() == 1 && Tronos.de(mundo, trono) == Tronos.Estado.CALMA && !Ritual.hay(trono), "reyes: " + reyes.getAsInt());
                ayuda.assertTrue(llenos.getAsBoolean() != ofrenda, "las ofrendas se cobran una vez, y solo cuando aparece");
                ayuda.assertTrue(!mundo.getBlockState(trono).getValue(TronoBloque.VENCIDO), "vuelve a estar vivo");
                mundo.getEntitiesOfClass(MoonKing.class, new AABB(trono).inflate(60)).forEach(MoonKing::discard);
            });
        }
        pasos.thenExecute(() -> {
            mundo.getServer().getPlayerList().remove(persona);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) mundo.setChunkForced(trozoX + x, trozoZ + z, false);
        }).thenSucceed();
    }

    /** Las 33 plantillas en los cuatro giros: que existan sus bloques y propiedades, que nada quede distinto y que nada se caiga al tocarlo. */
    @GameTest(template = "vacio", batch = "plantillas", timeoutTicks = 6000)
    public static void lasPlantillasSeColocanEnLosCuatroGiros(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var base = ayuda.absolutePos(BlockPos.ZERO).above(150);
        var recursos = mundo.getServer().getResourceManager().listResources("structure/vestigios", r -> r.getNamespace().equals("moonlight_cielo") && r.getPath().endsWith(".nbt"));
        ayuda.assertTrue(recursos.size() == 33, "hay " + recursos.size() + " plantillas");
        var trozo = new net.minecraft.world.level.ChunkPos(base);
        for (int x = -1; x <= 2; x++) for (int z = -1; z <= 2; z++) mundo.setChunkForced(trozo.x + x, trozo.z + z, true);
        var cambian = new java.util.TreeMap<String, Integer>();
        var cuenta = new int[3];
        var sigue = ayuda.startSequence();
        for (var uno : recursos.entrySet()) {
            String ruta = uno.getKey().getPath().substring("structure/".length()).replace(".nbt", "");
            net.minecraft.nbt.CompoundTag datos;
            try (var entra = uno.getValue().open()) {
                datos = net.minecraft.nbt.NbtIo.readCompressed(entra, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
            } catch (java.io.IOException problema) {
                throw new java.io.UncheckedIOException(problema);
            }
            var paleta = datos.getList("palette", 10);
            // Lo que no existe se leería como aire, sin avisar: se compara lo escrito con lo leído.
            var estados = new java.util.ArrayList<net.minecraft.world.level.block.state.BlockState>();
            for (int n = 0; n < paleta.size(); n++) {
                var pide = paleta.getCompound(n);
                var estado = net.minecraft.nbt.NbtUtils.readBlockState(mundo.holderLookup(net.minecraft.core.registries.Registries.BLOCK), pide);
                var vuelta = net.minecraft.nbt.NbtUtils.writeBlockState(estado);
                ayuda.assertTrue(vuelta.getString("Name").equals(pide.getString("Name")), ruta + " pide " + pide);
                for (var cual : pide.getCompound("Properties").getAllKeys())
                    ayuda.assertTrue(vuelta.getCompound("Properties").getString(cual).equals(pide.getCompound("Properties").getString(cual)), ruta + " pide " + pide + " y queda " + vuelta);
                estados.add(estado);
            }
            var plantilla = mundo.getStructureManager().getOrCreate(moonlight.cielo.MoonLightCielo.id(ruta));
            for (var giro : net.minecraft.world.level.block.Rotation.values()) {
                var ajustes = new net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings().setRotation(giro).setKnownShape(true).setIgnoreEntities(true);
                var medida = plantilla.getSize(giro);
                var esquina = plantilla.getZeroPositionWithTransform(base, net.minecraft.world.level.block.Mirror.NONE, giro);
                var espera = new java.util.HashMap<BlockPos, net.minecraft.world.level.block.state.BlockState>();
                var limite = net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(base, base.offset(medida.getX() - 1, medida.getY() - 1, medida.getZ() - 1));
                sigue = sigue.thenExecute(() -> {
                    for (var donde : BlockPos.betweenClosed(base.offset(-1, -1, -1), base.offset(medida.getX(), -1, medida.getZ()))) mundo.setBlock(donde, Mar.LADRILLO.get().defaultBlockState(), 2);
                    // Lo que haya quedado de otra prueba no cuenta.
                    mundo.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, net.minecraft.world.phys.AABB.of(limite).inflate(200)).forEach(net.minecraft.world.entity.Entity::discard);
                    plantilla.placeInWorld(mundo, esquina, esquina, ajustes, mundo.random, 2 | 16);
                    var bloques = datos.getList("blocks", 10);
                    for (int n = 0; n < bloques.size(); n++) {
                        var pos = bloques.getCompound(n).getList("pos", 3);
                        var estado = estados.get(bloques.getCompound(n).getInt("state"));
                        if (estado.is(Blocks.STRUCTURE_VOID)) continue;
                        var donde = net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.calculateRelativePosition(ajustes, new BlockPos(pos.getInt(0), pos.getInt(1), pos.getInt(2))).offset(esquina);
                        ayuda.assertTrue(limite.isInside(donde), ruta + " " + giro + " se sale en " + donde.subtract(base));
                        estado = estado.rotate(mundo, donde, giro);
                        espera.put(donde.immutable(), estado);
                        ayuda.assertTrue(mundo.getBlockState(donde) == estado, ruta + " " + giro + " en " + donde.subtract(base) + ": " + mundo.getBlockState(donde) + " y era " + estado);
                    }
                    for (var va : espera.entrySet()) {
                        ayuda.assertTrue(va.getValue().canSurvive(mundo, va.getKey()), ruta + " " + giro + ": no se sostiene " + va.getValue() + " en " + va.getKey().subtract(base));
                        var tocado = net.minecraft.world.level.block.Block.updateFromNeighbourShapes(va.getValue(), mundo, va.getKey());
                        if (tocado != va.getValue()) cambian.merge("al tocarlo " + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(va.getValue().getBlock()), 1, Integer::sum);
                        cuenta[1]++;
                    }
                    cuenta[0]++;
                }).thenIdle(12).thenExecute(() -> {
                    for (var va : espera.entrySet()) if (mundo.getBlockState(va.getKey()) != va.getValue()) cambian.merge("solo " + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(va.getValue().getBlock()), 1, Integer::sum);
                    var suelto = mundo.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, net.minecraft.world.phys.AABB.of(limite).inflate(6));
                    ayuda.assertTrue(suelto.isEmpty(), ruta + " " + giro + " soltó " + suelto);
                    for (var donde : BlockPos.betweenClosed(base.offset(-3, -1, -3), base.offset(medida.getX() + 3, medida.getY() + 1, medida.getZ() + 3))) {
                        if (mundo.getBlockEntity(donde) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity cofre) {
                            cuenta[2]++;
                            cofre.setLootTable(null);
                        }
                        mundo.setBlock(donde, Blocks.AIR.defaultBlockState(), 2 | 16);
                    }
                }).thenIdle(1);
            }
        }
        sigue.thenExecute(() -> System.out.println("PLANTILLAS " + cuenta[0] + " colocadas, " + cuenta[1] + " bloques iguales, " + cuenta[2] + " cofres; cambian después: " + cambian)).thenSucceed();
    }

    /** Los acabados del santuario puestos afuera: al ponerlos, sacarlos, empujarlos, cambiarlos y volarlos. Y los dieciséis glifos. */
    @SuppressWarnings("removal")
    @GameTest(template = "vacio", batch = "acabados", timeoutTicks = 400)
    public static void losAcabadosViajanConSuBloque(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var base = ayuda.absolutePos(BlockPos.ZERO).above(90);
        for (var donde : BlockPos.betweenClosed(base.offset(-1, -1, -3), base.offset(12, -1, 3))) mundo.setBlockAndUpdate(donde, Blocks.STONE.defaultBlockState());
        var persona = ayuda.makeMockServerPlayerInLevel();
        persona.setGameMode(GameType.SURVIVAL);
        persona.teleportTo(mundo, base.getX() + 0.5, base.getY(), base.getZ() + 2.5, 180, 0);
        java.util.function.BiFunction<ItemStack, BlockPos, moonlight.cielo.Marcas.Marca> pone = (pila, donde) -> {
            persona.setItemInHand(InteractionHand.MAIN_HAND, pila);
            persona.teleportTo(mundo, donde.getX() + 0.5, base.getY(), donde.getZ() + 2.5, 180, 0);
            persona.gameMode.useItemOn(persona, mundo, pila, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(donde.below()).add(0, 0.5, 0), Direction.UP, donde.below(), false));
            return moonlight.cielo.Marcas.en(mundo, donde);
        };
        java.util.function.Function<moonlight.cielo.logica.dominio.Acabado, ItemStack> con = cual -> {
            var pila = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(cual.bloque)));
            pila.set(moonlight.cielo.Marcas.LLEVA.get(), cual);
            return pila;
        };
        int n = 0;
        for (var cual : moonlight.cielo.logica.dominio.Acabado.values()) {
            var marca = pone.apply(con.apply(cual), base.offset(n++, 0, 0));
            ayuda.assertTrue(marca != null && marca.acabado() == cual && marca.cara() == Direction.SOUTH.get3DDataValue(), cual + " quedó " + marca);
        }
        ayuda.assertTrue(!ItemStack.isSameItemSameComponents(con.apply(moonlight.cielo.logica.dominio.Acabado.PERLA), con.apply(moonlight.cielo.logica.dominio.Acabado.PERLA_LISA)), "dos acabados no se apilan juntos");
        ayuda.assertTrue(moonlight.cielo.Marcas.cuantas(mundo, base) > 0 && pone.apply(new ItemStack(Blocks.SEA_LANTERN), base.offset(8, 0, 0)) == null, "una linterna común no se contagia");
        // Sacarlo con la mano, y poner el mismo bloque sin acabado en el mismo lugar.
        var primero = base;
        persona.teleportTo(mundo, primero.getX() + 0.5, base.getY(), primero.getZ() + 2.5, 180, 0);
        persona.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE));
        ayuda.assertTrue(persona.gameMode.destroyBlock(primero), "se rompe");
        var cayo = mundo.getEntitiesOfClass(ItemEntity.class, new AABB(primero).inflate(2));
        ayuda.assertTrue(cayo.size() == 1 && cayo.getFirst().getItem().get(moonlight.cielo.Marcas.LLEVA.get()) == moonlight.cielo.logica.dominio.Acabado.PERLA_LISA, "al caer lo conserva");
        cayo.forEach(ItemEntity::discard);
        var comun = con.apply(moonlight.cielo.logica.dominio.Acabado.PERLA_LISA);
        comun.remove(moonlight.cielo.Marcas.LLEVA.get());
        ayuda.assertTrue(pone.apply(comun, primero) == null, "y no queda pegado al lugar");
        // Cambiarlo con un comando, y volarlo.
        mundo.setBlockAndUpdate(base.offset(1, 0, 0), Blocks.STONE.defaultBlockState());
        mundo.setBlockAndUpdate(base.offset(1, 0, 0), mundo.getBlockState(primero));
        ayuda.assertTrue(moonlight.cielo.Marcas.en(mundo, base.offset(1, 0, 0)) == null, "cambiarlo lo borra, aunque vuelva el mismo bloque");
        // Un pistón empuja dos juntos.
        var piston = base.offset(9, 0, -2);
        pone.apply(con.apply(moonlight.cielo.logica.dominio.Acabado.NACAR), piston.east());
        pone.apply(con.apply(moonlight.cielo.logica.dominio.Acabado.PERLA), piston.east(2));
        mundo.setBlockAndUpdate(piston.east(3).below(), Blocks.STONE.defaultBlockState());
        mundo.setBlockAndUpdate(piston, Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.DirectionalBlock.FACING, Direction.EAST));
        mundo.setBlockAndUpdate(piston.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        for (int g = 0; g < 16; g++) {
            var glifo = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(MoonLightCielo.id("glifo_lunar")).defaultBlockState();
            var gema = (net.minecraft.world.level.block.state.properties.IntegerProperty) glifo.getBlock().getStateDefinition().getProperty("gema");
            var donde = base.offset(0, 0, -2);
            mundo.setBlockAndUpdate(donde, glifo.setValue(gema, g));
            var cosas = net.minecraft.world.level.block.Block.getDrops(mundo.getBlockState(donde), mundo, donde, null);
            mundo.setBlockAndUpdate(donde, Blocks.AIR.defaultBlockState());
            pone.apply(cosas.getFirst().copy(), donde);
            ayuda.assertTrue(mundo.getBlockState(donde).is(glifo.getBlock()) && mundo.getBlockState(donde).getValue(gema) == g, "el glifo " + g + " quedó " + mundo.getBlockState(donde));
            mundo.setBlockAndUpdate(donde, Blocks.AIR.defaultBlockState());
        }
        ayuda.startSequence().thenIdle(10).thenExecute(() -> {
            var a = moonlight.cielo.Marcas.en(mundo, piston.east(2));
            var b = moonlight.cielo.Marcas.en(mundo, piston.east(3));
            ayuda.assertTrue(a != null && a.acabado() == moonlight.cielo.logica.dominio.Acabado.NACAR && b != null && b.acabado() == moonlight.cielo.logica.dominio.Acabado.PERLA, "empujados: " + a + " y " + b + ", " + mundo.getBlockState(piston.east(2)));
            var volado = base.offset(4, 0, 0);
            ayuda.assertTrue(moonlight.cielo.Marcas.en(mundo, volado) != null, "sigue ahí");
            mundo.explode(null, volado.getX() + 0.5, volado.getY() + 1, volado.getZ() + 0.5, 4F, net.minecraft.world.level.Level.ExplosionInteraction.TNT);
            ayuda.assertTrue(moonlight.cielo.Marcas.en(mundo, volado) == null && mundo.isEmptyBlock(volado), "volado, no queda anotado");
            for (var suelto : mundo.getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(20))) suelto.discard();
            mundo.getServer().getPlayerList().remove(persona);
            for (var donde : BlockPos.betweenClosed(base.offset(-2, -4, -4), base.offset(14, 3, 4))) mundo.setBlockAndUpdate(donde, Blocks.AIR.defaultBlockState());
        }).thenSucceed();
    }

    /** La tolva carga el vigía hasta llenarlo, y no le mete otra cosa. */
    @GameTest(template = "vacio", timeoutTicks = 400)
    public static void laTolvaCargaElVigia(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var vigia = ayuda.absolutePos(BlockPos.ZERO).above(30);
        mundo.setBlockAndUpdate(vigia, Registro.VIGIA.get().defaultBlockState());
        mundo.setBlockAndUpdate(vigia.above(), Blocks.HOPPER.defaultBlockState());
        var tolva = (net.minecraft.world.level.block.entity.HopperBlockEntity) mundo.getBlockEntity(vigia.above());
        tolva.setItem(0, new ItemStack(Blocks.STONE, 3));
        tolva.setItem(1, new ItemStack(Registro.ESQUIRLA_CRISTAL.get(), 10));
        ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(mundo.getBlockState(vigia).getValue(VigiaBloque.CARGA) == VigiaBloque.MAXIMO,
            "va en " + mundo.getBlockState(vigia).getValue(VigiaBloque.CARGA))).thenIdle(20).thenExecute(() -> {
            ayuda.assertTrue(tolva.getItem(1).getCount() == 2 && tolva.getItem(0).getCount() == 3, "quedaron " + tolva.getItem(1) + " y " + tolva.getItem(0));
            mundo.setBlockAndUpdate(vigia.above(), Blocks.AIR.defaultBlockState());
            mundo.setBlockAndUpdate(vigia, Blocks.AIR.defaultBlockState());
        }).thenSucceed();
    }

    /** Un alma por cada persona que le pegó: al inventario, o reservada en el suelo si no le cabe. Quien solo miró no recibe. */
    @SuppressWarnings("removal")
    @GameTest(template = "vacio", batch = "almas", timeoutTicks = 30_000)
    public static void cadaAtacanteRecibeSuAlma(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var trono = ayuda.absolutePos(BlockPos.ZERO).above(200);
        int trozoX = trono.getX() >> 4, trozoZ = trono.getZ() >> 4;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mundo.setChunkForced(trozoX + x, trozoZ + z, true);
        for (var donde : BlockPos.betweenClosed(trono.offset(-12, -1, -12), trono.offset(12, -1, 12))) mundo.setBlockAndUpdate(donde, Blocks.STONE.defaultBlockState());
        mundo.setBlockAndUpdate(trono, Castillos.TRONO.get().defaultBlockState());
        var pega = ayuda.makeMockServerPlayerInLevel();
        var llena = ayuda.makeMockServerPlayerInLevel();
        var mira = ayuda.makeMockServerPlayerInLevel();
        for (var persona : List.of(pega, llena, mira)) {
            // En creativo un inventario lleno se traga lo que recibe.
            persona.setGameMode(GameType.SURVIVAL);
            persona.teleportTo(mundo, trono.getX() + 0.5, trono.getY(), trono.getZ() - 8.5, 0, 0);
        }
        for (int n = 0; n < llena.getInventory().items.size(); n++) llena.getInventory().items.set(n, new ItemStack(Blocks.STONE, 64));
        var rey = MoonKing.invocar(mundo, trono);
        ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(rey.tickCount > 5, "no despierta")).thenExecute(() -> {
            for (var persona : List.of(pega, llena)) {
                rey.invulnerableTime = 0;
                ayuda.assertTrue(rey.hurt(mundo.damageSources().playerAttack(persona), 10), "no recibió el golpe");
            }
            rey.invulnerableTime = 0;
            rey.hurt(mundo.damageSources().genericKill(), Float.MAX_VALUE);
            ayuda.assertTrue(rey.isDeadOrDying(), "no murió");
            int suya = pega.getInventory().countItem(Castillos.ALMA.get()), ajena = mira.getInventory().countItem(Castillos.ALMA.get());
            var suelo = mundo.getEntitiesOfClass(ItemEntity.class, new AABB(trono).inflate(12), o -> o.getItem().is(Castillos.ALMA.get()));
            ayuda.assertTrue(suya == 1 && ajena == 0 && suelo.size() == 1, "almas: quien pegó " + suya + ", quien miró " + ajena + ", en el suelo " + suelo.size());
            ayuda.assertTrue(mundo.getBlockState(trono).getValue(TronoBloque.VENCIDO), "el trono no quedó vencido");
            suelo.forEach(ItemEntity::discard);
            for (var persona : List.of(pega, llena, mira)) mundo.getServer().getPlayerList().remove(persona);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) mundo.setChunkForced(trozoX + x, trozoZ + z, false);
        }).thenSucceed();
    }

    /** El libro llega solo, cada hoja abre un capítulo a todos los que están junto al atril, y al final se completa. */
    @SuppressWarnings("removal")
    @GameTest(template = "vacio", batch = "libro", timeoutTicks = 2000)
    public static void elLibroSeCompletaConHojas(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var atril = ayuda.absolutePos(BlockPos.ZERO).above(60);
        mundo.setBlockAndUpdate(atril, Libro.ATRIL.get().defaultBlockState());
        var una = ayuda.makeMockServerPlayerInLevel();
        var otra = ayuda.makeMockServerPlayerInLevel();
        for (var persona : List.of(una, otra)) {
            ayuda.assertTrue(persona.getInventory().countItem(Libro.LIBRO.get()) == 1, "no recibió el libro al entrar");
            persona.teleportTo(mundo, atril.getX() + 1.5, atril.getY(), atril.getZ() + 0.5, 0, 0);
        }
        Libro.agregar(una, atril);
        ayuda.assertTrue(una.getData(Libro.HOJAS) == 0, "aprendió sin hojas");
        una.getInventory().add(new ItemStack(Libro.HOJA.get(), Entrada.HOJAS + 3));
        for (int n = 1; n <= Entrada.HOJAS; n++) {
            ayuda.assertTrue(!Entrada.deHoja(n - 1).abierta(una.getData(Libro.HOJAS), true, true), "estaba abierto antes de tiempo");
            Libro.agregar(una, atril);
            ayuda.assertTrue(una.getData(Libro.HOJAS) == n && otra.getData(Libro.HOJAS) == n, "la hoja " + n + " no sirvió a las dos");
            ayuda.assertTrue(Entrada.deHoja(n - 1).abierta(n, false, false), "no abrió su capítulo");
        }
        ayuda.assertTrue(!Entrada.GEMAS_LUNARES.abierta(Entrada.HOJAS, false, false) && Entrada.GEMAS_LUNARES.abierta(0, true, false), "el capítulo de las gemas se abre entrando al santuario");
        for (var suyo : List.of(Entrada.NOVENA_NOCHE, Entrada.OCHO_NOCHES)) ayuda.assertTrue(!suyo.abierta(Entrada.HOJAS, true, false) && !suyo.seNombra(false) && suyo.abierta(0, false, true), suyo + " se abre solo al vencer a Aelyra");
        Libro.agregar(una, atril);
        ayuda.assertTrue(una.getInventory().countItem(Libro.HOJA.get()) == 3, "gastó hojas con el libro completo");
        var logro = mundo.getServer().getAdvancements().get(moonlight.cielo.MoonLightCielo.id("libro"));
        ayuda.assertTrue(una.getAdvancements().getOrStartProgress(logro).isDone(), "no dio el logro");
        una.getInventory().clearContent();
        Libro.agregar(una, atril);
        ayuda.assertTrue(una.getInventory().countItem(Libro.LIBRO.get()) == 1, "no devolvió el libro perdido");
        for (var persona : List.of(una, otra)) mundo.getServer().getPlayerList().remove(persona);
        ayuda.succeed();
    }

    /** El paso por la sombra, con las dos salidas y una persona de verdad. Va en su propia tanda: a la otra prueba del rey le estorba que haya gente. */
    @SuppressWarnings("removal")
    @GameTest(template = "vacio", batch = "sombra", timeoutTicks = 30_000)
    public static void elMoonKingSaleDeSuSombra(GameTestHelper ayuda) {
        var mundo = ayuda.getLevel();
        var trono = ayuda.absolutePos(BlockPos.ZERO).above(200);
        int trozoX = trono.getX() >> 4, trozoZ = trono.getZ() >> 4;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) mundo.setChunkForced(trozoX + x, trozoZ + z, true);
        for (var donde : BlockPos.betweenClosed(trono.offset(-22, -1, -22), trono.offset(22, -1, 22))) mundo.setBlockAndUpdate(donde, Blocks.STONE.defaultBlockState());
        var persona = ayuda.makeMockServerPlayerInLevel();
        persona.setGameMode(GameType.SURVIVAL);
        persona.teleportTo(mundo, trono.getX() + 0.5, trono.getY(), trono.getZ() - 9.5, 0, 0);
        var rey = MoonKing.invocar(mundo, trono);
        // Quien recién llega no recibe daño por 60 ticks.
        var pasos = ayuda.startSequence().thenWaitUntil(() -> ayuda.assertTrue(rey.tickCount > 5 && persona.tickCount > 70, "todavía no despiertan"));
        for (boolean lejos : new boolean[] {true, false, true, false}) {
            String cual = lejos ? "rayo: " : "emboscada: ";
            pasos.thenWaitUntil(() -> ayuda.assertTrue(rey.accion() == MoonKing.NADA, "sigue en " + rey.accion())).thenExecute(() -> {
                rey.hundirse(persona, lejos);
            }).thenWaitUntil(() -> ayuda.assertTrue(rey.accion() == MoonKing.OCULTO, "no se ocultó")).thenExecute(() -> {
                ayuda.assertTrue(!rey.isPickable() && !rey.isPushable(), cual + "oculto se puede tocar");
                ayuda.assertTrue(!rey.hurt(mundo.damageSources().generic(), 10), cual + "oculto recibió daño");
                persona.setHealth(20);
            }).thenWaitUntil(() -> ayuda.assertTrue(rey.accion() == MoonKing.EMERGER, "no emergió")).thenExecute(() -> {
                double hay = rey.distanceTo(persona);
                ayuda.assertTrue(lejos ? hay > 8.5 && hay < 18.5 : hay < 2.8, cual + "salió a " + hay);
                ayuda.assertTrue(mundo.noCollision(rey), cual + "salió atascado");
                persona.setHealth(20);
                persona.invulnerableTime = 0;
            }).thenWaitUntil(() -> ayuda.assertTrue(rey.accion() == (lejos ? MoonKing.LUNA : MoonKing.EMBOSCADA), "no avisó")).thenExecute(() -> {
                ayuda.assertTrue(persona.getHealth() == 20, cual + "pegó sin avisar");
                ayuda.assertTrue(rey.isPickable(), cual + "ya afuera, sigue intocable");
            }).thenWaitUntil(() -> ayuda.assertTrue(rey.accion() == MoonKing.NADA, "no se recuperó")).thenExecute(() ->
                ayuda.assertTrue(persona.getHealth() < 20 && persona.isAlive(), cual + "no golpeó: quedó con " + persona.getHealth()));
        }
        pasos.thenExecute(() -> {
            rey.discard();
            mundo.getServer().getPlayerList().remove(persona);
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) mundo.setChunkForced(trozoX + x, trozoZ + z, false);
        }).thenSucceed();
    }

    @GameTest(template = "vacio")
    public static void elEquipoPegaLoPrometido(GameTestHelper ayuda) {
        var espada = Mar.ESPADA_ECLIPSE.get().getDefaultInstance();
        double[] suma = {1};
        espada.forEachModifier(net.minecraft.world.entity.EquipmentSlot.MAINHAND, (atributo, cambio) -> {
            if (atributo.is(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)) suma[0] += cambio.amount();
        });
        double total = suma[0] * (1 + moonlight.cielo.logica.Luna.mejora(moonlight.cielo.EquipoLunar.brillo(espada, ayuda.getLevel())));
        ayuda.assertTrue(Math.abs(total - 12) < 0.01, "la espada del Eclipse hace " + total);
        ayuda.assertTrue(Registro.PECHERA_REY.get().getDefaultInstance().is(moonlight.cielo.EquipoLunar.REY), "la pechera no cuenta como del rey");
        ayuda.succeed();
    }

    /** Un error en un JSON no detiene el juego: solo desaparece la receta. Por eso se cuentan. */
    @GameTest(template = "vacio")
    public static void lasRecetasYElBotinCargan(GameTestHelper ayuda) {
        var servidor = ayuda.getLevel().getServer();
        long recetas = servidor.getRecipeManager().getRecipes().stream()
            .filter(receta -> receta.id().getNamespace().equals(MoonLightCielo.ID)).count();
        ayuda.assertTrue(recetas == 72, "cargaron " + recetas + " recetas de 72");
        long logros = servidor.getAdvancements().getAllAdvancements().stream()
            .filter(logro -> logro.id().getNamespace().equals(MoonLightCielo.ID) && !logro.id().getPath().startsWith("recipes/")).count();
        ayuda.assertTrue(logros == 22, "cargaron " + logros + " logros de 22");
        var crecido = Registro.CRISTAL_COMETA.get().defaultBlockState().setValue(CristalBloque.EDAD, 2);
        var suelta = net.minecraft.world.level.block.Block.getDrops(crecido, ayuda.getLevel(), ayuda.absolutePos(BlockPos.ZERO), null);
        ayuda.assertTrue(suelta.stream().anyMatch(o -> o.is(Registro.ESQUIRLA_CRISTAL.get())), "el cristal crecido no suelta esquirlas");
        ayuda.succeed();
    }
}
