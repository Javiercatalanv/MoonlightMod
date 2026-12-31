package moonlight.prueba;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.function.BooleanSupplier;
import moonlight.cielo.Cometa;
import moonlight.cielo.Crater;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Red;
import moonlight.cielo.Registro;
import moonlight.cielo.TelescopioBloque;
import moonlight.cielo.castillo.CastilloPieza;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.criatura.Criaturas;
import moonlight.cielo.criatura.ZorroLunar;
import moonlight.cielo.libro.Entrada;
import moonlight.cielo.mar.Eclipse;
import moonlight.cielo.mar.Islas;
import moonlight.cielo.mar.Mar;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Abre el juego, recorre el mod y toma capturas, sin nadie al teclado. Solo con `./gradlew runVistas`. */
@Mod(value = "moonlight_prueba", dist = Dist.CLIENT)
public final class Vistas {
    /** Un paso, y cuántos ticks se espera después. */
    private record Paso(BooleanSupplier cuando, Runnable hacer, int espera) {}
    private int intentos;

    private final Queue<Paso> pasos = new ArrayDeque<>();
    private final Minecraft juego = Minecraft.getInstance();
    private boolean empezo;
    private int espera = 40;
    private static BlockPos base;
    private static CastilloPieza castillo;

    public Vistas() {
        if (System.getProperty("moonlight.vistas") == null) return;
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderLevelStageEvent evento) -> medirCielo(evento));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderLevelStageEvent evento) -> medirCuerpo(evento));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post evento) -> detener(evento.getServer()));
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post evento) -> cronometrar());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre evento) -> {
            if (actor != null && juego.player != null && juego.level != null) actor.accept(juego.player);
        });
        if (AUDIO || "video".equals(System.getenv("MOONLIGHT_SOLO")) || "eterna".equals(System.getenv("MOONLIGHT_SOLO")) || "desenlace".equals(System.getenv("MOONLIGHT_SOLO")) || "mejoras".equals(System.getenv("MOONLIGHT_SOLO"))) NeoForge.EVENT_BUS.addListener(this::anota);
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre evento) -> {
            if (!grabando) return;
            if (quieto) return;
            if (paseando) pasear(ahora(evento.getPartialTick()));
            else seguirAlRey(ahora(evento.getPartialTick()));
        });
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post evento) -> {
            if (grabando) grabar(ahora(evento.getPartialTick()));
        });
    }

    // ------------------------------------------------------------- video
    // El juego corre en cámara lenta y se guarda un cuadro por cada 1/30 de segundo del juego, no del reloj.

    private static final double POR_CUADRO = 20 / 30.0;
    private boolean grabando;
    private int ticks;
    private double empezoVideo = -1;
    private double antes;
    private int cuadros;
    private double abierto = 70;

    private double ahora(net.minecraft.client.DeltaTracker reloj) {
        return ticks + reloj.getGameTimeDeltaPartialTick(true);
    }

    private void seguirAlRey(double ahora) {
        var rey = rey();
        var yo = juego.player;
        if (yo == null || rey == null) return;
        double paso = Math.clamp(ahora - antes, 0, 2);
        antes = ahora;
        if (rey.accion() == moonlight.cielo.castillo.MoonKing.OCULTO) return;
        var hacia = rey.position().subtract(yo.position());
        float quiere = (float) Math.toDegrees(Math.atan2(hacia.z, hacia.x)) - 90 + 26;
        float k = (float) (1 - Math.exp(-paso * 0.2));
        float giro = yo.getYRot() + net.minecraft.util.Mth.wrapDegrees(quiere - yo.getYRot()) * k;
        yo.setYRot(giro);
        yo.yRotO = yo.yHeadRot = yo.yHeadRotO = yo.yBodyRot = yo.yBodyRotO = giro;
        yo.setXRot(yo.getXRot() + (4 - yo.getXRot()) * k);
        yo.xRotO = yo.getXRot();
        // Se acerca cuando el rey está lejos.
        abierto += ((hacia.length() > 7 ? 46 : 70) - abierto) * k;
        juego.options.fov().set((int) Math.round(abierto));
    }

    private void grabar(double ahora) {
        if (empezoVideo < 0) empezoVideo = ahora;
        int desde = cuadros;
        while (cuadros * POR_CUADRO <= ahora - empezoVideo) cuadros++;
        if (cuadros == desde) return;
        int hasta = cuadros;
        var imagen = Screenshot.takeScreenshot(juego.getMainRenderTarget());
        net.minecraft.Util.ioPool().execute(() -> {
            var carpeta = juego.gameDirectory.toPath().resolve("video");
            try (imagen) {
                java.nio.file.Files.createDirectories(carpeta);
                for (int n = desde; n < hasta; n++) imagen.writeToFile(carpeta.resolve("%05d.png".formatted(n)));
            } catch (java.io.IOException problema) {
                System.out.println("VIDEO: " + problema);
            }
        });
    }

    private void pasoGrabado(boolean lejos, int despues) {
        servidor((mundo, jugador) -> jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.castillo.MoonKing.class, jugador.getBoundingBox().inflate(60))
            .forEach(rey -> rey.hundirse(jugador, lejos)), 6);
        pasos.add(new Paso(() -> rey() != null && rey().accion() == moonlight.cielo.castillo.MoonKing.NADA, () -> {}, despues));
    }

    private static java.util.function.BooleanSupplier con(java.util.function.Supplier<moonlight.cielo.castillo.MoonKing> cual,
        java.util.function.Predicate<moonlight.cielo.castillo.MoonKing> como) {
        return () -> cual.get() != null && como.test(cual.get());
    }

    private void fotoCuando(BooleanSupplier cuando, String nombre) {
        pasos.add(new Paso(cuando, () -> Screenshot.grab(juego.gameDirectory, PREFIJO + nombre + ".png", juego.getMainRenderTarget(),
            texto -> System.out.println("VISTA " + nombre)), 0));
    }

    /** Lo del palacio: el rey se levanta y la guardia saluda, los avisos de cada golpe, y cómo cae. */
    private void palacio() {
        servidor((mundo, jugador) -> {
            var mar = jugador.serverLevel();
            var zona = jugador.getBoundingBox().inflate(70);
            mar.getEntitiesOfClass(moonlight.cielo.castillo.MoonKnight.class, zona).forEach(moonlight.cielo.castillo.MoonKnight::discard);
            mar.getEntitiesOfClass(moonlight.cielo.castillo.MoonKing.class, zona).forEach(moonlight.cielo.castillo.MoonKing::discard);
            jugador.setGameMode(GameType.CREATIVE);
            for (int lado = -1; lado <= 1; lado += 2) {
                var soldado = Criaturas.CABALLERO.get().create(mar);
                soldado.armar(false);
                var puesto = Vec3.atBottomCenterOf(castillo.lugar(lado * 3, 1, 57));
                soldado.moveTo(puesto.x, puesto.y, puesto.z, castillo.haciaAdentro(), 0);
                mar.addFreshEntity(soldado);
            }
        }, 5);
        cliente(() -> juego.options.hideGui = true, 0);
        enCastillo(1, 1, 54, 0, 3, 60, 30, "64_antes_del_rey");
        servidor((mundo, jugador) -> orden("tick rate 3"), 3);
        servidor((mundo, jugador) -> moonlight.cielo.castillo.MoonKing.invocar(jugador.serverLevel(), castillo.lugar(0, 3, 63)), 0);
        fotoCuando(con(this::rey, rey -> rey.tickCount >= 12), "65_despierta");
        fotoCuando(con(this::rey, rey -> rey.tickCount >= 30), "66_de_pie");
        servidor((mundo, jugador) -> {
            orden("tick rate 20");
            jugador.setGameMode(GameType.SURVIVAL);
            jugador.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024);
            jugador.setHealth(1024);
            var aqui = Vec3.atBottomCenterOf(castillo.lugar(0, 0, 44));
            jugador.teleportTo(jugador.serverLevel(), aqui.x, aqui.y, aqui.z, 0, 0);
        }, 2);
        cliente(() -> juego.options.setCameraType(CameraType.THIRD_PERSON_BACK), 0);
        servidor((mundo, jugador) -> {
            orden("tick rate 5");
            var aqui = Vec3.atBottomCenterOf(castillo.lugar(0, 0, 42));
            jugador.teleportTo(jugador.serverLevel(), aqui.x, aqui.y, aqui.z, 0, 0);
        }, 2);
        hundir(false);
        pasos.add(new Paso(() -> {
            var rey = rey();
            if (rey == null) return false;
            juego.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, rey.position());
            juego.player.setYRot(juego.player.getYRot() + 35);
            juego.player.setXRot(28);
            return rey.accion() == moonlight.cielo.castillo.MoonKing.EMBOSCADA && rey.avance(0) >= 0.4;
        }, () -> Screenshot.grab(juego.gameDirectory, "69_emboscada.png", juego.getMainRenderTarget(), texto -> System.out.println("VISTA 69")), 0));
        servidor((mundo, jugador) -> orden("tick rate 20"), 2);
        cliente(() -> juego.options.setCameraType(CameraType.FIRST_PERSON), 0);
        servidor((mundo, jugador) -> {
            jugador.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(20);
            jugador.setGameMode(GameType.CREATIVE);
            var mar = jugador.serverLevel();
            for (var rey : mar.getEntitiesOfClass(moonlight.cielo.castillo.MoonKing.class, jugador.getBoundingBox().inflate(70))) {
                var pie = Vec3.atBottomCenterOf(castillo.lugar(0, 3, 60));
                rey.moveTo(pie.x, pie.y, pie.z, castillo.haciaAdentro() + 180, 0);
            }
        }, 2);
        enCastillo(0, 1, 52, 0, 3, 61, 12, "70_vivo");
        servidor((mundo, jugador) -> {
            orden("tick rate 3");
            jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.castillo.MoonKing.class, jugador.getBoundingBox().inflate(70))
                .forEach(rey -> rey.hurt(mundo.damageSources().genericKill(), Float.MAX_VALUE));
        }, 0);
        pasos.add(new Paso(con(this::rey, rey -> rey.deathTime >= 1), () -> {}, 0));
        fotoRey(moonlight.cielo.castillo.MoonKing.NADA, 0, 0, "71_cae");
        fotoCuando(con(this::rey, rey -> rey.deathTime >= 13), "72_de_rodillas");
        servidor((mundo, jugador) -> orden("tick rate 20"), 40);
        enCastillo(0, 2, 54, 0, 4, 63, 60, "73_trono_vencido");
        servidor((mundo, jugador) -> {
            var mar = jugador.serverLevel();
            mar.setBlockAndUpdate(castillo.lugar(0, 3, 63), mar.getBlockState(castillo.lugar(0, 3, 63)).setValue(moonlight.cielo.castillo.TronoBloque.VENCIDO, false));
            var fila = new net.minecraft.world.level.block.Block[] {moonlight.cielo.castillo.Castillos.MARMOL_SELENITA.get(), moonlight.cielo.castillo.Castillos.LUNAR_CINCELADO.get(),
                moonlight.cielo.castillo.Castillos.OBSIDIANA_REAL.get(), moonlight.cielo.castillo.Castillos.HIERRO_LUNAR.get(), moonlight.cielo.castillo.Castillos.CRISTAL_CELESTIAL.get(),
                moonlight.cielo.castillo.Castillos.BALDOSA_CEREMONIAL.get(), moonlight.cielo.castillo.Castillos.NOCTURNO_ENVEJECIDO.get()};
            for (int n = 0; n < fila.length; n++) for (int y = 0; y < 2; y++) mar.setBlockAndUpdate(castillo.lugar(n - 3, y, 47), fila[n].defaultBlockState());
        }, 20);
        enCastillo(0, 0, 42, 0, 1, 47, 30, "74_bloques");
        cliente(() -> juego.options.hideGui = false, 0);
        servidor((mundo, jugador) -> {
            for (int n = -3; n <= 3; n++) for (int y = 0; y < 2; y++) jugador.serverLevel().setBlockAndUpdate(castillo.lugar(n, y, 47), Blocks.AIR.defaultBlockState());
        }, 5);
    }

    private void video() {
        servidor((mundo, jugador) -> {
            var mar = jugador.serverLevel();
            var zona = jugador.getBoundingBox().inflate(70);
            mar.getEntitiesOfClass(moonlight.cielo.castillo.MoonKnight.class, zona).forEach(moonlight.cielo.castillo.MoonKnight::discard);
            mar.getEntitiesOfClass(moonlight.cielo.castillo.MoonKing.class, zona).forEach(moonlight.cielo.castillo.MoonKing::discard);
            jugador.setGameMode(GameType.SURVIVAL);
            jugador.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(40);
            jugador.setHealth(40);
            var aqui = Vec3.atBottomCenterOf(castillo.lugar(0, 0, 41));
            jugador.teleportTo(mar, aqui.x, aqui.y, aqui.z, castillo.haciaAdentro() + 26, 4);
            var rey = moonlight.cielo.castillo.MoonKing.invocar(mar, castillo.lugar(0, 3, 63));
            var pie = Vec3.atBottomCenterOf(castillo.lugar(0, 0, 49));
            rey.moveTo(pie.x, pie.y, pie.z, castillo.haciaAdentro() + 180, 0);
            for (int lado = -1; lado <= 1; lado += 2) {
                var soldado = Criaturas.CABALLERO.get().create(mar);
                soldado.armar(false);
                soldado.setNoAi(true);
                var puesto = Vec3.atBottomCenterOf(castillo.lugar(lado * 3, 0, 48));
                soldado.moveTo(puesto.x, puesto.y, puesto.z, castillo.haciaAdentro() + 180, 0);
                soldado.setYBodyRot(castillo.haciaAdentro() + 180);
                soldado.setYHeadRot(castillo.haciaAdentro() + 180);
                mar.addFreshEntity(soldado);
            }
        }, 20);
        cliente(() -> {
            juego.options.gamma().set(1.0);
            juego.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            orden("tick rate 2");
        }, 3);
        cliente(() -> grabando = true, 22);
        pasoGrabado(true, 8);
        pasoGrabado(false, 6);
        servidor((mundo, jugador) -> {
            jugador.setHealth(40);
            var rey = jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.castillo.MoonKing.class, jugador.getBoundingBox().inflate(60)).getFirst();
            var pie = Vec3.atBottomCenterOf(castillo.lugar(0, 0, 49));
            rey.teleportTo(pie.x, pie.y, pie.z);
            rey.hurt(mundo.damageSources().generic(), 100_000);
        }, 125);
        cliente(() -> {
            grabando = false;
            System.out.println("VIDEO " + cuadros + " cuadros");
            juego.options.gamma().set(0.5);
            juego.options.fov().set(70);
            juego.options.setCameraType(CameraType.FIRST_PERSON);
            orden("tick rate 20");
        }, 10);
        servidor((mundo, jugador) -> {
            jugador.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(20);
            jugador.setGameMode(GameType.CREATIVE);
            limpiar(jugador);
        }, 5);
    }

    /** Las tres armaduras en soportes, de frente, de lado y de espalda. */
    private void armaduras() {
        servidor((mundo, jugador) -> {
            limpiar(jugador);
            var juegos = new net.minecraft.world.item.Item[][] {
                {Registro.CASCO_LUNAR.get(), Registro.PECHERA_LUNAR.get(), Registro.PANTALONES_LUNARES.get(), Registro.BOTAS_LUNARES.get()},
                {Registro.CASCO_SELENITA.get(), Registro.PECHERA_SELENITA.get(), Registro.PANTALONES_SELENITA.get(), Registro.BOTAS_SELENITA.get()},
                {Registro.CASCO_REY.get(), Registro.PECHERA_REY.get(), Registro.PANTALONES_REY.get(), Registro.BOTAS_REY.get()}};
            var ranuras = new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int n = 0; n < 3; n++) {
                var soporte = new net.minecraft.world.entity.decoration.ArmorStand(EntityType.ARMOR_STAND, jugador.serverLevel());
                var pie = Vec3.atBottomCenterOf(castillo.lugar(0, 0, 44)).add(Vec3.atLowerCornerOf(castillo.lugar(1, 0, 0).subtract(castillo.lugar(0, 0, 0))).scale((n - 1) * 1.5));
                soporte.moveTo(pie.x, pie.y, pie.z, castillo.haciaAdentro() + 180, 0);
                for (int parte = 0; parte < 4; parte++) soporte.setItemSlot(ranuras[parte], juegos[n][parte].getDefaultInstance());
                jugador.serverLevel().addFreshEntity(soporte);
            }
            jugador.setGameMode(GameType.CREATIVE);
        }, 20);
        cliente(() -> {
            juego.options.hideGui = true;
            juego.options.fov().set(50);
            juego.options.gamma().set(0.8);
        }, 0);
        enCastillo(0, 0, 40, 0, 1, 44, 20, "81_armaduras");
        girarSoportes(145);
        enCastillo(0, 0, 40, 0, 1, 44, 20, "82_armaduras_lado");
        girarSoportes(0);
        enCastillo(0, 0, 40, 0, 1, 44, 20, "83_armaduras_espalda");
        cliente(() -> {
            juego.options.hideGui = false;
            juego.options.fov().set(70);
            juego.options.gamma().set(0.5);
        }, 0);
        servidor((mundo, jugador) -> jugador.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, jugador.getBoundingBox().inflate(20)).forEach(s -> s.discard()), 5);
    }

    private void girarSoportes(float giro) {
        servidor((mundo, jugador) -> jugador.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, jugador.getBoundingBox().inflate(20))
            .forEach(soporte -> {
                soporte.setYRot(castillo.haciaAdentro() + giro);
                soporte.setYBodyRot(castillo.haciaAdentro() + giro);
                soporte.setYHeadRot(castillo.haciaAdentro() + giro);
            }), 10);
    }

    private static void limpiar(ServerPlayer jugador) {
        var zona = jugador.getBoundingBox().inflate(70);
        jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.castillo.MoonKing.class, zona).forEach(moonlight.cielo.castillo.MoonKing::discard);
        jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.castillo.MoonKnight.class, zona).forEach(moonlight.cielo.castillo.MoonKnight::discard);
    }

    private moonlight.cielo.castillo.MoonKnight saliendo() {
        var hay = juego.level.getEntitiesOfClass(moonlight.cielo.castillo.MoonKnight.class, juego.player.getBoundingBox().inflate(40), moonlight.cielo.castillo.MoonKnight::deSombra);
        return hay.isEmpty() ? null : hay.getFirst();
    }

    /** El rey llama a sus sombras, y el trono mira a la entrada aunque el castillo sea de antes. */
    private void sombras() {
        servidor((mundo, jugador) -> {
            limpiar(jugador);
            jugador.setGameMode(GameType.CREATIVE);
            var mar = jugador.serverLevel();
            var trono = castillo.lugar(0, 3, 63);
            System.out.println("TRONO " + mar.getBlockState(trono) + " entrada " + castillo.haciaAdentro());
            mar.setBlockAndUpdate(trono, mar.getBlockState(trono).setValue(moonlight.cielo.castillo.TronoBloque.MIRA,
                mar.getBlockState(trono).getValue(moonlight.cielo.castillo.TronoBloque.MIRA).getClockWise()));
        }, 130);
        servidor((mundo, jugador) -> System.out.println("TRONO CORREGIDO " + jugador.serverLevel().getBlockState(castillo.lugar(0, 3, 63))), 2);
        cliente(() -> juego.options.hideGui = true, 0);
        enCastillo(0, 4, 59, 0, 3, 63, 30, "75_trono");
        servidor((mundo, jugador) -> {
            var rey = moonlight.cielo.castillo.MoonKing.invocar(jugador.serverLevel(), castillo.lugar(0, 3, 63));
            var pie = Vec3.atBottomCenterOf(castillo.lugar(0, 0, 47));
            rey.teleportTo(pie.x, pie.y, pie.z);
        }, 30);
        enCastillo(1, 1, 39, 0, 1, 47, 20, "76_antes_de_llamar");
        servidor((mundo, jugador) -> {
            orden("tick rate 4");
            jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.castillo.MoonKing.class, jugador.getBoundingBox().inflate(60))
                .forEach(rey -> rey.hurt(mundo.damageSources().generic(), 100_000));
        }, 0);
        fotoCuando(() -> saliendo() != null && saliendo().enterrado(0) < 0.62F, "77_salen_1");
        fotoCuando(() -> saliendo() != null && saliendo().enterrado(0) < 0.35F, "78_salen_2");
        fotoCuando(() -> saliendo() != null && !saliendo().saliendo(), "79_afuera");
        servidor((mundo, jugador) -> {
            orden("tick rate 20");
            limpiar(jugador);
            for (int n = -1; n <= 1; n += 2) {
                var soldado = Criaturas.CABALLERO.get().create(jugador.serverLevel());
                soldado.armar(false);
                if (n > 0) soldado.salirDeLaSombra();
                soldado.setNoAi(true);
                var pie = Vec3.atBottomCenterOf(castillo.lugar(n, 0, 43));
                soldado.moveTo(pie.x, pie.y, pie.z, castillo.haciaAdentro() + 180, 0);
                soldado.setYBodyRot(castillo.haciaAdentro() + 180);
                soldado.setYHeadRot(castillo.haciaAdentro() + 180);
                jugador.serverLevel().addFreshEntity(soldado);
            }
            moonlight.cielo.castillo.MoonKing.invocar(jugador.serverLevel(), castillo.lugar(0, 3, 63));
        }, 40);
        enCastillo(0, 0, 39, 0, 1, 43, 20, "80_comparados");
        cliente(() -> juego.options.hideGui = false, 0);
        servidor((mundo, jugador) -> limpiar(jugador), 2);
    }

    private void tick(ClientTickEvent.Post evento) {
        ticks++;
        if (!empezo) {
            if (juego.screen instanceof TitleScreen && juego.getOverlay() == null && espera-- <= 0) {
                empezo = true;
                espera = 200;
                abrirMundo();
                preparar();
            }
            return;
        }
        if (juego.player == null || juego.level == null || juego.getSingleplayerServer() == null || espera-- > 0) return;
        if (!pasos.isEmpty() && !pasos.peek().cuando.getAsBoolean() && intentos++ < 1500) return;
        if (intentos >= 1500) System.out.println("VISTA: nunca se dio la condición");
        intentos = 0;
        var paso = pasos.poll();
        if (paso == null) {
            juego.stop();
            espera = Integer.MAX_VALUE;
            return;
        }
        paso.hacer.run();
        espera = paso.espera;
    }

    private void abrirMundo() {
        var ajustes = new LevelSettings("vistas", GameType.CREATIVE, false, Difficulty.EASY, true, new GameRules(),
            WorldDataConfiguration.DEFAULT);
        juego.createWorldOpenFlows().createFreshLevel("vistas", ajustes, new WorldOptions(20261227L, true, false),
            WorldPresets::createNormalWorldDimensions, juego.screen);
    }

    private void preparar() {
        servidor((mundo, jugador) -> {
            orden("gamerule doDaylightCycle false");
            orden("gamerule doWeatherCycle false");
            orden("weather clear");
            orden("gamerule doMobSpawning false");
            base = jugador.blockPosition();
            // Un lugar parejo: el terreno del mundo no es lo que se mira aquí.
            for (var donde : BlockPos.betweenClosed(base.offset(-24, -8, -24), base.offset(24, 24, 24))) {
                int alto = donde.getY() - base.getY();
                mundo.setBlock(donde, (alto >= 0 ? Blocks.AIR : alto == -1 ? Blocks.GRASS_BLOCK : alto > -4 ? Blocks.DIRT : Blocks.STONE)
                    .defaultBlockState(), 2);
            }
        }, 60);
        if ("shaders".equals(System.getenv("MOONLIGHT_SOLO"))) {
            shaders();
            return;
        }
        if ("santuario".equals(System.getenv("MOONLIGHT_SOLO"))) {
            santuario();
            return;
        }
        if ("escudo".equals(System.getenv("MOONLIGHT_SOLO")) || "avisos".equals(System.getenv("MOONLIGHT_SOLO")) || "eternafotos".equals(System.getenv("MOONLIGHT_SOLO"))) {
            soloEscudo("avisos".equals(System.getenv("MOONLIGHT_SOLO")));
            return;
        }
        switch (String.valueOf(System.getenv("MOONLIGHT_SOLO"))) {
            case "hitofotos" -> {
                hitoFotos();
                return;
            }
            case "desenlace" -> {
                desenlace();
                return;
            }
            case "mejoras", "mejorasfotos" -> {
                mejoras("mejoras".equals(System.getenv("MOONLIGHT_SOLO")));
                return;
            }
            case "corona" -> {
                corona();
                return;
            }
            case "acabados" -> {
                acabadosAlternados();
                return;
            }
            case "dominiosfotos" -> {
                dominiosFotos();
                return;
            }
            case "aelyra25" -> {
                veinticinco();
                return;
            }
            case "aelyra25fotos" -> {
                puestosAfuera();
                mirar(0, 3, -2, 0, 28);
                foto("a25_puestos");
                mirar(6, 1, 0, -20, 14);
                foto("a25_telescopios");
                servidor((mundo, jugador) -> orden("time set 18000"), 20);
                mirar(0, 3, -2, 0, 28);
                foto("a25_puestos_noche");
                vestigios(List.of("jardin", "templo"));
                return;
            }
            case "tronosfotos" -> {
                tronosFotos();
                return;
            }
            case "tronos" -> {
                tronos();
                return;
            }
            case "dominios" -> {
                dominios();
                return;
            }
            case "seisalas" -> {
                seisAlas();
                return;
            }
            case "arte20" -> {
                arteVeinte();
                return;
            }
            case "grimorio" -> {
                grimorio(false);
                grimorio(true);
                return;
            }
            case "visita" -> {
                visita();
                return;
            }
            case "cierre" -> {
                cierre();
                return;
            }
            case "desenlacefotos" -> {
                desenlaceFotos();
                return;
            }
            case "medir" -> {
                medirDominios();
                medirCuadros();
                return;
            }
            case "audio3" -> {
                audioTres();
                return;
            }
            default -> {}
        }
        if (AUDIO) {
            fases(true);
            return;
        }
        if ("fases".equals(System.getenv("MOONLIGHT_SOLO")) || "video".equals(System.getenv("MOONLIGHT_SOLO"))) {
            fases("video".equals(System.getenv("MOONLIGHT_SOLO")));
            return;
        }
        if ("eterna".equals(System.getenv("MOONLIGHT_SOLO"))) {
            eterna();
            return;
        }
        duelo();
        if ("aelyra".equals(System.getenv("MOONLIGHT_SOLO"))) return;
        cielo("0a_triza", 1, 13400 + 34);
        cielo("0b_estalla", 1, 13400 + 52);
        cielo("0c_sale", 1, 13400 + 84);
        cielo("0c_sale_2", 1, 13400 + 190);
        cielo("0d_abierta", 1, 13400 + 600);
        cielo("1_noche_1", 1, 16000);
        cielo("2_noche_4", 4, 16000);
        cielo("3_noche_8", 8, 14300);
        cielo("4_se_parte", 8, 16800);

        // Un fragmento que cae: el vuelo, el golpe y lo que queda. Sin cráter, para no estropear lo que sigue.
        mirar(-10, 4, -20, -32, -22);
        servidor((mundo, jugador) -> Cometa.lanzarA(mundo, base.offset(0, -1, -4), false), 25);
        for (int n = 0; n < 4; n++) foto("4b_meteorito_" + n);
        mirar(-10, 4, -20, -32, 12);
        servidor((mundo, jugador) -> Cometa.lanzarA(mundo, base.offset(0, -1, -4), false), 62);
        for (int n = 0; n < 3; n++) foto("4c_golpe_" + n);
        servidor((mundo, jugador) -> orden("kill @e[type=item]"), 5);

        servidor((mundo, jugador) -> {
            Crater.abrir(mundo, base.offset(0, -1, 10), RandomSource.create(5));
            orden("time set 13500");
        }, 60);
        mirar(0, 5, 0, 0, 28);
        foto("5_crater_noche");
        servidor((mundo, jugador) -> {
            for (var donde : BlockPos.betweenClosed(base.offset(-6, -8, 4), base.offset(6, 2, 16))) {
                var estado = mundo.getBlockState(donde);
                if (estado.is(Registro.CRISTAL_COMETA.get())) {
                    mundo.setBlock(donde, estado.setValue(moonlight.cielo.CristalBloque.EDAD, 1 + Math.floorMod(donde.getX(), 2)), 2);
                }
            }
            orden("time set 6000");
        }, 40);
        mirar(0, 5, 0, 0, 38);
        foto("6_crater_dia");

        servidor((mundo, jugador) -> {
            var fila = new net.minecraft.world.level.block.Block[] {Registro.ROCA_COMETA.get(), Registro.MINERAL_COMETA.get(),
                Registro.BLOQUE_LUNAR.get()};
            for (int n = 0; n < fila.length; n++) {
                mundo.setBlockAndUpdate(base.offset(-12 + n, 0, 0), fila[n].defaultBlockState());
                mundo.setBlockAndUpdate(base.offset(-12 + n, 1, 0), fila[n].defaultBlockState());
            }
            mundo.setBlockAndUpdate(base.offset(-9, 0, 0), Registro.FLOR_LUNAR.get().defaultBlockState());
            for (int e = 0; e < 3; e++) {
                mundo.setBlockAndUpdate(base.offset(-8 + e, -1, 0), Registro.ROCA_COMETA.get().defaultBlockState());
                mundo.setBlockAndUpdate(base.offset(-8 + e, 0, 0),
                    Registro.CRISTAL_COMETA.get().defaultBlockState().setValue(moonlight.cielo.CristalBloque.EDAD, e));
            }
            mundo.setBlockAndUpdate(base.offset(-6, 0, -2), Registro.VIGIA.get().defaultBlockState().setValue(moonlight.cielo.VigiaBloque.CARGA, 8));
            mundo.setBlockAndUpdate(base.offset(-9, 0, -2), Mar.MINERAL_SELENITA.get().defaultBlockState());
            for (int e = 0; e < 3; e++) {
                mundo.setBlockAndUpdate(base.offset(-11 + e, -1, -1), Mar.POLVO.get().defaultBlockState());
                mundo.setBlockAndUpdate(base.offset(-11 + e, 0, -1), Mar.ARBUSTO.get().defaultBlockState().setValue(moonlight.cielo.mar.ArbustoBloque.EDAD, e));
            }
            mundo.setBlockAndUpdate(base.offset(-4, 0, 0),
                Registro.TELESCOPIO.get().defaultBlockState().setValue(TelescopioBloque.HACIA, Direction.WEST));
        }, 20);
        mirar(-8, 1, -5, 0, 20);
        foto("7_bloques");

        servidor((mundo, jugador) -> {
            jugador.setItemSlot(EquipmentSlot.HEAD, Registro.CASCO_LUNAR.get().getDefaultInstance());
            jugador.setItemSlot(EquipmentSlot.CHEST, Registro.PECHERA_LUNAR.get().getDefaultInstance());
            jugador.setItemSlot(EquipmentSlot.LEGS, Registro.PANTALONES_LUNARES.get().getDefaultInstance());
            jugador.setItemSlot(EquipmentSlot.FEET, Registro.BOTAS_LUNARES.get().getDefaultInstance());
            int lugar = 0;
            for (var objeto : BuiltInRegistries.ITEM) {
                var nombre = BuiltInRegistries.ITEM.getKey(objeto);
                if (nombre.getNamespace().equals(MoonLightCielo.ID)) jugador.getInventory().setItem(lugar++, objeto.getDefaultInstance());
            }
            jugador.setItemInHand(InteractionHand.MAIN_HAND, Registro.ESPADA_LUNAR.get().getDefaultInstance());
        }, 20);
        mirar(-8, 0, -8, 180, 5);
        cliente(() -> juego.options.setCameraType(CameraType.THIRD_PERSON_FRONT), 20);
        foto("8_armadura_frente");
        servidor((mundo, jugador) -> {
            jugador.setItemSlot(EquipmentSlot.HEAD, Registro.CASCO_SELENITA.get().getDefaultInstance());
            jugador.setItemSlot(EquipmentSlot.CHEST, Registro.PECHERA_SELENITA.get().getDefaultInstance());
            jugador.setItemSlot(EquipmentSlot.LEGS, Registro.PANTALONES_SELENITA.get().getDefaultInstance());
            jugador.setItemSlot(EquipmentSlot.FEET, Registro.BOTAS_SELENITA.get().getDefaultInstance());
        }, 20);
        foto("8b_selenita");
        cliente(() -> juego.options.setCameraType(CameraType.THIRD_PERSON_BACK), 20);
        foto("9_armadura_espalda");
        cliente(() -> {
            juego.options.setCameraType(CameraType.FIRST_PERSON);
            juego.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(juego.player));
        }, 20);
        foto("10_inventario");
        cliente(() -> juego.setScreen(null), 5);

        // El telescopio de verdad: se usa como lo usaría alguien, y el servidor responde.
        servidor((mundo, jugador) -> orden("time set 16000"), 20);
        mirar(-4, 0, -2, 0, 30);
        cliente(() -> juego.gameMode.useItemOn(juego.player, InteractionHand.MAIN_HAND, new BlockHitResult(
            Vec3.atCenterOf(base.offset(-4, 0, 0)), Direction.NORTH, base.offset(-4, 0, 0), false)), 40);
        foto("11_observatorio");
        cliente(() -> {
            PacketDistributor.sendToServer(new Red.Dibujar(List.of(648, 1300, 1340, 2080, 2600, 3300, 3340, 2700)));
            juego.setScreen(null);
        }, 40);
        mirar(0, 0, 0, -110, -40);
        foto("12_constelacion_propia");
        cliente(moonlight.cielo.cliente.Mirada::empezar, 30);
        foto("12b_de_cerca");
        mirar(0, 0, 0, 0, 5);
        cliente(() -> moonlight.cielo.cliente.HiloCliente.recibir(new Red.Hilo(-1, base.getX() + 3, base.getY(), base.getZ() + 14)), 4);
        foto("12c_hilo");
        servidor((mundo, jugador) -> {
            jugador.getInventory().clearContent();
            orden("time set 14000");
            poner(mundo, Criaturas.MEDUSA.get(), -1.6, 1.2, 4, 160);
            poner(mundo, Criaturas.MEDUSA.get(), -2.8, 2.4, 6, 200);
            poner(mundo, Criaturas.ZORRO.get(), 0.3, 0, 3, 135);
            var sentado = poner(mundo, Criaturas.ZORRO.get(), 1.4, 0, 3.4, 200);
            sentado.tame(jugador);
            sentado.setInSittingPose(true);
            poner(mundo, Criaturas.SOMBRA.get(), 2.9, 0, 4, 170);
            for (int n = -4; n <= 4; n += 2) mundo.setBlockAndUpdate(base.offset(n, -1, 1), Blocks.SEA_LANTERN.defaultBlockState());
        }, 20);
        mirar(0, 0, 0, 0, 8);
        foto("13_criaturas");

        // El portal, usado como lo usaría alguien, y el viaje de verdad.
        servidor((mundo, jugador) -> {
            for (var criatura : mundo.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(base).inflate(40))) criatura.discard();
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                if (Math.abs(x) == 2 ^ Math.abs(z) == 2) mundo.setBlockAndUpdate(base.offset(14 + x, 0, z), Mar.MARCO.get().defaultBlockState());
            }
            jugador.setItemInHand(InteractionHand.MAIN_HAND, moonlight.cielo.Fragmentos.de(1, 4));
            jugador.getInventory().setItem(1, moonlight.cielo.Fragmentos.de(2, 4));
            jugador.getInventory().setItem(2, moonlight.cielo.Fragmentos.de(3, 4));
        }, 20);
        mirar(14, 0, -5, 0, 30);
        cliente(() -> juego.gameMode.useItemOn(juego.player, InteractionHand.MAIN_HAND, new BlockHitResult(
            Vec3.atCenterOf(base.offset(14, 0, -2)), Direction.UP, base.offset(14, 0, -2), false)), 40);
        foto("14_portal");
        servidor((mundo, jugador) -> jugador.teleportTo(mundo, base.getX() + 14.5, base.getY() + 0.2, base.getZ() + 0.5, 0, 0), 500);
        cliente(() -> System.out.println("DIMENSION " + juego.level.dimension().location()), 1);
        foto("15_llegada");
        enMar(0, 100, -40, 0, 22, "16_islas");
        enMar(60, 110, 60, 130, 25, "17_islas_lejos");
        servidor((mundo, jugador) -> orden("execute in moonlight_cielo:mar_lunar run place feature moonlight_cielo:mar_ruina 0 64 -8"), 30);
        enMar(0, 68, 32, 0, 10, "18_arena");
        servidor((mundo, jugador) -> orden("moonlight eclipse"), 130);
        enMar(0, 64.1, 37, 0, -20, "19_eclipse");
        servidor((mundo, jugador) -> Islas.faroles(jugador.serverLevel(), Islas.ALTAR, true), 90);
        foto("20_eclipse_debil");
        servidor((mundo, jugador) -> Eclipse.adelantar(jugador.serverLevel(), Islas.ALTAR, 1), 110);
        enMar(0, 64.1, 34, 0, -14, "20c_eclipse_partido");
        servidor((mundo, jugador) -> Islas.faroles(jugador.serverLevel(), Islas.ALTAR, true), 90);
        foto("20d_partido_debil");
        servidor((mundo, jugador) -> Eclipse.adelantar(jugador.serverLevel(), Islas.ALTAR, 2), 30);
        // Sol y luna, hasta pillar cada ataque propio.
        for (int n = 0; n < 16; n++) {
            servidor((mundo, jugador) -> {
                for (var e : jugador.serverLevel().getEntitiesOfClass(Eclipse.class, new net.minecraft.world.phys.AABB(Islas.ALTAR).inflate(64))) {
                    System.out.println("ASTRO " + e.forma() + " ataque " + e.ataque());
                }
            }, 14);
            foto(String.format("20e_astros_%02d", n));
        }
        servidor((mundo, jugador) -> {
            var mar = jugador.serverLevel();
            for (var e : mar.getEntitiesOfClass(moonlight.cielo.mar.Eclipse.class, new net.minecraft.world.phys.AABB(Islas.ALTAR).inflate(64))) {
                e.hurt(mar.damageSources().genericKill(), 100_000);
            }
        }, 60);
        foto("20b_eclipse_vencido");
        servidor((mundo, jugador) -> {
            var mar = jugador.serverLevel();
            int[] hay = new int[2];
            for (var donde : BlockPos.betweenClosed(-80, 4, -80, 80, 120, 80)) {
                var estado = mar.getBlockState(donde);
                if (estado.is(Mar.ARBUSTO.get())) hay[0]++;
                if (estado.is(Mar.MINERAL_SELENITA.get())) hay[1]++;
            }
            System.out.println("EN 100 TROZOS: " + hay[0] + " arbustos y " + hay[1] + " de selenita");
        }, 60);
        // Buscar una ruina que el mundo haya puesto solo.
        servidor((mundo, jugador) -> {
            var mar = jugador.serverLevel();
            int ruinas = 0;
            BlockPos una = null;
            for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
                for (var donde : mar.getChunk(x, z).getBlockEntities().keySet()) {
                    ruinas++;
                    una = donde;
                }
            }
            System.out.println("RUINAS " + ruinas + " en 441 trozos");
            if (una != null) jugador.teleportTo(mar, una.getX() + 0.5, una.getY() + 5, una.getZ() - 9.5, 0, 28);
        }, 200);
        foto("21_ruina");
        // El ritual del Eclipse, con cristales puestos a mano.
        servidor((mundo, jugador) -> {
            for (var lado : Direction.Plane.HORIZONTAL) {
                mundo.getServer().getLevel(Mar.LLAVE).setBlockAndUpdate(Islas.ALTAR.relative(lado, 4), Mar.CRISTAL_ECLIPSE.get().defaultBlockState());
            }
            jugador.setItemInHand(InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        }, 5);
        enMar(0, 64.1, 40, 0, -8, "22_cristales");
        servidor((mundo, jugador) -> {
            jugador.teleportTo(jugador.serverLevel(), 0.5, 64.1, 47.5, 0, 30);
            System.out.println("ALTAR VENCIDO " + jugador.serverLevel().getBlockState(Islas.ALTAR));
        }, 30);
        cliente(() -> juego.gameMode.useItemOn(juego.player, InteractionHand.MAIN_HAND, new BlockHitResult(
            Vec3.atCenterOf(Islas.ALTAR), Direction.NORTH, Islas.ALTAR, false)), 5);
        servidor((mundo, jugador) -> jugador.teleportTo(jugador.serverLevel(), 0.5, 64.1, 37.5, 0, -14), 78);
        foto("23_ritual");
        servidor((mundo, jugador) -> {}, 140);
        servidor((mundo, jugador) -> {
            for (var e : jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.mar.Eclipse.class, new net.minecraft.world.phys.AABB(Islas.ALTAR).inflate(64))) {
                System.out.println("VOLVIO EL ECLIPSE");
                e.discard();
            }
        }, 10);
        // El castillo, donde el mundo lo haya puesto.
        servidor((mundo, jugador) -> {
            long antes = System.nanoTime();
            castillo = Castillos.cercano(jugador.serverLevel(), Islas.ALTAR);
            System.out.println("CASTILLO " + (castillo == null ? "no hay" : castillo.lugar(0, 0, 0)) + " en " + (System.nanoTime() - antes) / 1_000_000 + " ms");
        }, 20);
        enCastillo(-46, 34, -52, 34, 8, 20, 400, "24_castillo");
        enCastillo(0, 3, -26, 0, 24, 2, 100, "25_fachada");
        enCastillo(66, 34, 74, 0, 20, 30, 200, "26_costado");
        enCastillo(0, 2, 4, 0, 9, 40, 100, "27_nave");
        enCastillo(0, 4, 38, 0, 7, 64, 60, "28_trono");
        enCastillo(11, 1, 9, 9, 4, 30, 60, "29_lateral");
        cliente(() -> juego.options.hideGui = true, 0);
        enCastillo(-3, 2, -14, 1, 4, -5, 60, "60_centinelas");
        enCastillo(-12, 1, 45, -22, 2, 45, 60, "61_biblioteca");
        enCastillo(11, 2, 45, 20, 0, 45, 60, "62_panteon");
        enCastillo(0, 6, 12, 0, 0, 24, 60, "63_piso_y_pendones");
        cliente(() -> juego.options.hideGui = false, 0);
        servidor((mundo, jugador) -> {
            var mar = jugador.serverLevel();
            var zona = new net.minecraft.world.phys.AABB(castillo.lugar(0, 0, 31)).inflate(70);
            System.out.println("SOLDADOS " + mar.getEntitiesOfClass(moonlight.cielo.castillo.MoonKnight.class, zona).size());
            mar.getEntitiesOfClass(moonlight.cielo.castillo.MoonKnight.class, zona).forEach(moonlight.cielo.castillo.MoonKnight::discard);
            for (int n = -1; n <= 1; n++) {
                var soldado = Criaturas.CABALLERO.get().create(mar);
                soldado.armar(n == 1);
                soldado.setNoAi(true);
                var pie = castillo.lugar(n * 2, 0, 20);
                soldado.moveTo(pie.getX() + 0.5, pie.getY(), pie.getZ() + 0.5, castillo.haciaAdentro() + 180, 0);
                soldado.setYBodyRot(castillo.haciaAdentro() + 180);
                soldado.setYHeadRot(castillo.haciaAdentro() + 180);
                mar.addFreshEntity(soldado);
            }
        }, 20);
        enCastillo(0, 0, 16, 0, 1, 20, 40, "30_moon_knights");
        servidor((mundo, jugador) -> {
            var mar = jugador.serverLevel();
            jugador.setGameMode(GameType.CREATIVE);
            moonlight.cielo.castillo.MoonKing.invocar(mar, castillo.lugar(0, 3, 63));
        }, 5);
        enCastillo(0, 1, 53, 0, 3, 60, 12, "31_moon_king");
        servidor((mundo, jugador) -> {
            for (var rey : jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.castillo.MoonKing.class, jugador.getBoundingBox().inflate(60))) {
                rey.setNoAi(true);
                var pie = castillo.lugar(0, 0, 46);
                rey.moveTo(pie.getX() + 0.5, pie.getY(), pie.getZ() + 0.5, castillo.haciaAdentro() + 150, 0);
                rey.setYBodyRot(castillo.haciaAdentro() + 150);
                rey.setYHeadRot(castillo.haciaAdentro() + 165);
            }
        }, 10);
        enCastillo(0, 1, 41, 0, 1, 46, 40, "32_moon_king_cerca");
        // La sombra, en cámara lenta para alcanzar a verla.
        enCastillo(0, 0, 41, 0, 1, 46, 20, "32b_antes");
        servidor((mundo, jugador) -> orden("tick rate 4"), 4);
        hundir(true);
        fotoRey(moonlight.cielo.castillo.MoonKing.HUNDIRSE, 0.55, 0, "39_se_hunde");
        cliente(() -> juego.options.fov().set(36), 0);
        fotoRey(moonlight.cielo.castillo.MoonKing.EMERGER, 0.45, 0, "40_emerge");
        fotoRey(moonlight.cielo.castillo.MoonKing.LUNA, 0.5, 0, "41_luna");
        cliente(() -> {
            juego.options.fov().set(70);
            juego.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }, 0);
        fotoRey(moonlight.cielo.castillo.MoonKing.DISPARO, 0.4, 32, "42_rayo");
        fotoRey(moonlight.cielo.castillo.MoonKing.NADA, 0, 0, "43_despues");
        cliente(() -> juego.options.setCameraType(CameraType.FIRST_PERSON), 0);
        hundir(false);
        fotoRey(moonlight.cielo.castillo.MoonKing.EMBOSCADA, 0.4, 0, "44_emboscada");
        fotoRey(moonlight.cielo.castillo.MoonKing.RECUPERA, 0.2, 0, "45_tajo");
        cliente(() -> juego.options.setCameraType(CameraType.FIRST_PERSON), 0);
        servidor((mundo, jugador) -> orden("tick rate 20"), 10);
        armaduras();
        palacio();
        sombras();
        video();
        servidor((mundo, jugador) -> {
            jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.castillo.MoonKing.class, jugador.getBoundingBox().inflate(60)).forEach(rey -> rey.discard());
            jugador.setItemSlot(EquipmentSlot.HEAD, Registro.CASCO_REY.get().getDefaultInstance());
            jugador.setItemSlot(EquipmentSlot.CHEST, Registro.PECHERA_REY.get().getDefaultInstance());
            jugador.setItemSlot(EquipmentSlot.LEGS, Registro.PANTALONES_REY.get().getDefaultInstance());
            jugador.setItemSlot(EquipmentSlot.FEET, Registro.BOTAS_REY.get().getDefaultInstance());
            jugador.setItemInHand(InteractionHand.MAIN_HAND, Mar.ESPADA_ECLIPSE.get().getDefaultInstance());
        }, 20);
        cliente(() -> juego.options.setCameraType(CameraType.THIRD_PERSON_FRONT), 20);
        enCastillo(0, 0, 30, 0, 1, 10, 30, "33_armadura_rey");
        servidor((mundo, jugador) -> System.out.println("EFECTOS " + jugador.getActiveEffects()), 5);
        cliente(() -> juego.options.setCameraType(CameraType.FIRST_PERSON), 5);
        // Los vidrios: abajo los del mod, arriba los de Minecraft, para compararlos.
        servidor((mundo, jugador) -> {
            var suyos = new net.minecraft.world.level.block.Block[] {Blocks.BLUE_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS,
                Blocks.MAGENTA_STAINED_GLASS, Blocks.WHITE_STAINED_GLASS};
            for (int n = 0; n < 5; n++) for (int y = 0; y < 4; y++) {
                var bloque = y < 2 ? moonlight.cielo.castillo.Castillos.VITRALES.get(n).get() : suyos[n];
                jugador.serverLevel().setBlockAndUpdate(castillo.lugar(n - 2, y, 12), bloque.defaultBlockState());
            }
        }, 20);
        enCastillo(0, 0, 7, 0, 1, 12, 30, "34_vidrios");
        enCastillo(-13, 1, -13, 0, 10, 0, 60, "35_portada");
        enCastillo(26, 8, 20, 14, 7, 27, 60, "36_ventanas");
        enCastillo(-30, 47, 12, 8, 36, 40, 100, "37_techo");
        enCastillo(0, 9, 24, 7, 17, 44, 60, "38_arcos");
        // El libro: el atril del castillo, y cada nivel de sus páginas.
        // Se saca el atril, como en un castillo de una versión anterior: tiene que aparecer solo.
        servidor((mundo, jugador) -> jugador.serverLevel().setBlockAndUpdate(castillo.atril(), Blocks.AIR.defaultBlockState()), 3);
        servidor((mundo, jugador) -> System.out.println("ATRIL SACADO " + jugador.serverLevel().getBlockState(castillo.atril()).isAir()), 120);
        enCastillo(-15, 0, 43, -20, 0, 45, 60, "46_atril");
        servidor((mundo, jugador) -> {
            jugador.getInventory().add(new net.minecraft.world.item.ItemStack(moonlight.cielo.libro.Libro.HOJA.get(), 9));
            jugador.getInventory().add(moonlight.cielo.libro.Libro.LIBRO.get().getDefaultInstance());
            System.out.println("ATRIL " + jugador.serverLevel().getBlockState(castillo.atril()));
            for (int n = 0; n < 9; n++) moonlight.cielo.libro.Libro.agregar(jugador, castillo.atril());
        }, 8);
        foto("47_hoja_nueva");
        cliente(() -> juego.setScreen(new moonlight.cielo.cliente.LibroPantalla(9, false)), 3);
        foto("48_tapa");
        cliente(() -> {}, 20);
        libro(null, null, "49_indice");
        libro(Entrada.Seccion.CRIATURAS, null, "50_criaturas");
        libro(Entrada.Seccion.HISTORIA, Entrada.HISTORIA_4, "51_historia");
        cliente(() -> juego.setScreen(new moonlight.cielo.cliente.LibroPantalla(16, true)), 20);
        libro(Entrada.Seccion.CRIATURAS, Entrada.MOON_KING, "52_moon_king");
        libro(Entrada.Seccion.CRIATURAS, Entrada.MOON_KNIGHT, "53_moon_knight");
        libro(Entrada.Seccion.CRIATURAS, Entrada.ECLIPSE, "54_eclipse");
        libro(Entrada.Seccion.CRIATURAS, Entrada.SOMBRA_REY, "55_sombra_rey");
        libro(Entrada.Seccion.EQUIPO, Entrada.ARMADURA_REY, "56_armadura");
        cliente(() -> juego.setScreen(null), 5);
        // La vuelta: por el portal de la isla, hasta el lugar por donde se entró.
        servidor((mundo, jugador) -> jugador.teleportTo(jugador.serverLevel(), 0.5, 64.3, 0.5, 0, 0), 300);
        servidor((mundo, jugador) -> System.out.println("VUELTA " + jugador.level().dimension().location() + " a "
            + jugador.blockPosition().distManhattan(base.offset(14, 0, 0)) + " bloques del portal"), 10);
    }

    private void libro(Entrada.Seccion seccion, Entrada entrada, String nombre) {
        cliente(() -> {
            if (juego.screen instanceof moonlight.cielo.cliente.LibroPantalla libro) libro.ir(seccion, entrada);
        }, 45);
        foto(nombre);
    }

    /** Una foto justo cuando el rey va en cierta parte de una acción, mirándolo de lado. */
    private void fotoRey(int accion, double va, float corrido, String nombre) {
        pasos.add(new Paso(() -> {
            var rey = rey();
            if (rey == null) return false;
            juego.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, rey.position().add(0, 2.4, 0));
            juego.player.setYRot(juego.player.getYRot() + corrido);
            return rey.accion() == accion && rey.avance(0) >= va;
        }, () -> Screenshot.grab(juego.gameDirectory, PREFIJO + nombre + ".png", juego.getMainRenderTarget(), texto -> System.out.println("VISTA " + nombre)), 0));
    }

    private moonlight.cielo.castillo.MoonKing rey() {
        var hay = juego.level.getEntitiesOfClass(moonlight.cielo.castillo.MoonKing.class, juego.player.getBoundingBox().inflate(60));
        return hay.isEmpty() ? null : hay.getFirst();
    }

    private void hundir(boolean lejos) {
        servidor((mundo, jugador) -> {
            var mar = jugador.serverLevel();
            var zona = jugador.getBoundingBox().inflate(60);
            mar.getEntitiesOfClass(moonlight.cielo.castillo.MoonKnight.class, zona).forEach(moonlight.cielo.castillo.MoonKnight::discard);
            mar.getEntitiesOfClass(moonlight.cielo.castillo.MoonKing.class, zona).forEach(moonlight.cielo.castillo.MoonKing::discard);
            var rey = moonlight.cielo.castillo.MoonKing.invocar(mar, castillo.lugar(0, 3, 63));
            var pie = castillo.lugar(0, 0, 47);
            rey.moveTo(pie.getX() + 0.5, pie.getY(), pie.getZ() + 0.5, castillo.haciaAdentro() + 180, 0);
            rey.hundirse(jugador, lejos);
        }, 0);
    }

    /** De pie en un lugar del plano, mirando a otro. */
    private void enCastillo(double x, double y, double z, double hx, double hy, double hz, int espera, String nombre) {
        servidor((mundo, jugador) -> {
            var aqui = Vec3.atBottomCenterOf(castillo.lugar((int) x, (int) y, (int) z));
            var alla = Vec3.atCenterOf(castillo.lugar((int) hx, (int) hy, (int) hz)).subtract(aqui.add(0, 1.62, 0));
            float giro = (float) Math.toDegrees(Math.atan2(alla.z, alla.x)) - 90;
            float altura = (float) -Math.toDegrees(Math.atan2(alla.y, Math.hypot(alla.x, alla.z)));
            jugador.getAbilities().flying = true;
            jugador.onUpdateAbilities();
            jugador.teleportTo(mundo.getServer().getLevel(Mar.LLAVE), aqui.x, aqui.y, aqui.z, giro, altura);
        }, espera);
        foto(nombre);
    }

    private void enMar(double x, double y, double z, float giro, float altura, String nombre) {
        servidor((mundo, jugador) -> {
            jugador.getAbilities().flying = true;
            jugador.onUpdateAbilities();
            jugador.teleportTo(mundo.getServer().getLevel(Mar.LLAVE), x + 0.5, y, z + 0.5, giro, altura);
        }, 160);
        foto(nombre);
    }

    private static <T extends Mob> T poner(ServerLevel mundo, EntityType<T> tipo, double x, double y, double z, float giro) {
        var criatura = tipo.create(mundo);
        criatura.setNoAi(true);
        criatura.moveTo(base.getX() + 0.5 + x, base.getY() + y, base.getZ() + 0.5 + z, giro, 0);
        criatura.setYBodyRot(giro);
        criatura.setYHeadRot(giro);
        mundo.addFreshEntity(criatura);
        return criatura;
    }

    private moonlight.cielo.celestial.Aelyra aelyra() {
        for (var cual : juego.level.entitiesForRendering()) if (cual instanceof moonlight.cielo.celestial.Aelyra ella) return ella;
        return null;
    }

    /** Se para a esa distancia de Aelyra, por ese lado, y la mira. */
    private void anteAelyra(double grados, double lejos, double alto, int espera) {
        servidor((mundo, jugador) -> {
            var pelea = moonlight.cielo.celestial.Encuentro.actual();
            if (pelea == null) return;
            var ella = pelea.jefa().position();
            double a = Math.toRadians(grados);
            var aqui = ella.add(-Math.sin(a) * lejos, alto, Math.cos(a) * lejos);
            var hacia = ella.add(0, 2.4, 0).subtract(aqui.add(0, 1.62, 0));
            jugador.getAbilities().flying = alto > 0;
            jugador.onUpdateAbilities();
            jugador.teleportTo(jugador.serverLevel(), aqui.x, aqui.y, aqui.z, (float) grados + 180, (float) -Math.toDegrees(Math.atan2(hacia.y, Math.hypot(hacia.x, hacia.z))));
        }, espera);
    }

    private void ataca(moonlight.cielo.logica.celestial.Accion accion) {
        servidor((mundo, jugador) -> {
            var pelea = moonlight.cielo.celestial.Encuentro.actual();
            if (pelea != null) pelea.atacar(accion);
        }, 0);
    }

    private void fotoAtaque(moonlight.cielo.logica.celestial.Accion accion, int desde, String nombre) {
        cliente(() -> System.out.println("ATAQUE " + nombre + " desde " + (aelyra() == null ? "?" : aelyra().tiempo(0))), 0);
        fotoCuando(() -> aelyra() != null && aelyra().accion() == accion && aelyra().tiempo(0) >= desde, nombre);
    }

    /** El cuerpo de cerca, y el tajo desde cuatro rumbos: el arma y el aviso tienen que ir hacia el mismo lado. */
    private void cuerpo(String cual) {
        for (var lado : new String[] {"frente", "lado", "atras"}) {
            anteAelyra(lado.equals("frente") ? 0 : lado.equals("lado") ? 90 : 180, 7.5, 1, 1);
            // Gira para mirar a la persona: quieta, con su propio rumbo.
            servidor((mundo, jugador) -> {
                var pelea = moonlight.cielo.celestial.Encuentro.actual();
                if (pelea == null) return;
                pelea.jefa().setNoAi(true);
                pelea.jefa().setYRot(0);
                pelea.jefa().yBodyRot = pelea.jefa().yHeadRot = 0;
            }, 12);
            foto(cual + "_cuerpo_" + lado);
        }
        servidor((mundo, jugador) -> { if (moonlight.cielo.celestial.Encuentro.actual() != null) moonlight.cielo.celestial.Encuentro.actual().jefa().setNoAi(false); }, 2);
        for (int rumbo = 0; rumbo < 360; rumbo += 90) {
            anteAelyra(rumbo, 9, 2.5, 8);
            ataca(moonlight.cielo.logica.celestial.Accion.TAJO_CRECIENTE);
            fotoTajo(26, cual + "_tajo_rumbo_" + rumbo);
            servidor((mundo, jugador) -> {}, 40);
        }
    }

    private static <T extends net.minecraft.world.entity.Entity> List<T> alrededor(Class<T> cual) {
        var yo = net.minecraft.client.Minecraft.getInstance().player;
        return yo.clientLevel.getEntitiesOfClass(cual, yo.getBoundingBox().inflate(60));
    }

    private void espera(int ticks) {
        servidor((mundo, jugador) -> {}, ticks);
    }

    /** Todo lo que se ve en las fases I, II y III, con sus transformaciones. `video`: en vez de fotos, una sola toma por ataque. */
    private void fases(boolean video) {
        servidor((mundo, jugador) -> {
            orden("moonlight santuario construir");
            jugador.getServer().getCommands().performPrefixedCommand(jugador.createCommandSourceStack().withPermission(2).withSuppressedOutput(), "moonlight santuario ver");
        }, 160);
        mirarSantuario(0, 0, 12, 180, 0);
        servidor((mundo, jugador) -> jugador.getServer().getCommands().performPrefixedCommand(
            jugador.createCommandSourceStack().withPermission(2).withSuppressedOutput(), "moonlight aelyra aqui"), video ? 5 : 40);
        cliente(() -> juego.options.hideGui = true, 2);
        if (video && !AUDIO) servidor((mundo, jugador) -> orden("tick rate 4"), 4);
        if (!video) medirCuerpo = true;
        // La presentación, como cuando la invoca la corona: reconoce el alma y desafía.
        if (video) {
            anteAelyra(0, 11, 1.6, 6);
            servidor((mundo, jugador) -> {
                var ella = moonlight.cielo.celestial.Encuentro.actual().jefa();
                ella.aparecer();
                ella.level().playSound(null, ella.getX(), ella.getY() + 2.5, ella.getZ(), moonlight.cielo.Sonidos.AELYRA_APARICION.get(), net.minecraft.sounds.SoundSource.BLOCKS, 4, 1);
            }, 0);
            toma(false, 106);
        }
        // Fase I: el arco.
        ataque(video, "lluvia", 25, 6, 0.6, new int[] {5, 9, 14, 24}, "200_arco_cerca", 0);
        ataque(video, "lluvia", video ? 24 : 0, video ? 9.5 : 13, video ? 2 : 4, new int[] {24, 27, 45}, "201_lluvia", 94);
        ataque(video, "gravedad", 0, 14, 4, new int[] {20, 55, 71, 75}, "202_gravedad", 90);
        ambiente(video, "I");
        if (!video) medirCielo("con la fase I");
        cambio(video, 2, "203_de_I_a_II");
        ambiente(video, "II");
        if (!video) medirCielo("con la fase II");
        if (!video) {
            medirAhora();
            cuerpo("204_fase_II");
        }
        ataque(video, "tajo", 20, 8, 1.5, new int[] {18, 27, 31}, "205_tajo_II", 56);
        anteAelyra(0, 8, 0, 6);
        camara(new double[] {13, 6, 9, 0, 5});
        ataque(video, "danza", 0, 8, 0, new int[] {10, 23, 24, 27, 50, 53, 77, 100, 107, 111}, "206_danza", 136);
        camara(null);
        ataque(video, "plumas", 0, 12, 3.5, new int[] {12, 21, 26, 34, 45}, "207_plumas", 96);
        ataque(video, "meteoritos", 0, 17, 5, new int[] {12, 24, 32, 40, 46, 49, 52, 58}, "208_meteoritos", 88);
        // En el video se mira de costado, con la persona a la vista: así se ve ir el rayo.
        if (video) {
            anteAelyra(0, 9, 0, 6);
            camara(new double[] {15, 6, 10, 0, 4});
        }
        // Los llama porque llegó al límite de la fase II, a golpes.
        var llama = moonlight.cielo.logica.celestial.Accion.SERAFINES;
        if (video) {
            limite();
            for (int espera : new int[] {14, 9, 9}) {
                toma(false, espera);
                insiste();
            }
            toma(false, 24);
        } else {
            anteAelyra(0, 11, 2.5, 12);
            limite();
            for (int t : new int[] {4, 18}) fotoAtaque(llama, t, "209_amparo_" + t);
            insiste();
            fotoAtaque(llama, 21, "209_amparo_para_un_golpe");
            for (int t : new int[] {38, 44}) fotoAtaque(llama, t, "209_serafines_" + t);
        }
        if (video) toma(false, 110);
        else {
            anteAelyra(0, 15, 3.5, 4);
            fotoCuando(() -> alrededor(moonlight.cielo.celestial.SerafinLunar.class).size() >= 2, "210_serafines_llegaron");
            for (int t : new int[] {8, 20, 28, 31, 33}) fotoCuando(() -> alrededor(moonlight.cielo.celestial.SerafinLunar.class).stream().anyMatch(uno -> uno.rayo() != null && juego.level.getGameTime() - uno.rayo().nace() >= t
                && juego.level.getGameTime() - uno.rayo().nace() < t + 3), "211_rayo_" + t);
            // Uno de cerca, cargando.
            servidor((mundo, jugador) -> {
                var uno = jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.celestial.SerafinLunar.class, jugador.getBoundingBox().inflate(60)).getFirst();
                var ella = moonlight.cielo.celestial.Encuentro.actual().jefa().position();
                var aqui = uno.position().add(uno.position().subtract(ella).multiply(1, 0, 1).normalize().scale(3.4)).add(1.2, -0.6, 0);
                var hacia = uno.position().add(0, 1, 0).subtract(aqui.add(0, 1.62, 0));
                jugador.teleportTo(jugador.serverLevel(), aqui.x, aqui.y, aqui.z, (float) Math.toDegrees(Math.atan2(-hacia.x, hacia.z)), (float) -Math.toDegrees(Math.atan2(hacia.y, Math.hypot(hacia.x, hacia.z))));
            }, 6);
            foto("212_serafin_de_cerca");
            medirAhora();
            // Sus gestos: cargar, disparar, y el quiebre de las alas al caer uno solo.
            for (int t : new int[] {24, 32}) {
                var cual = new int[] {-1};
                // El que acaba de empezar a cargar, y siempre el mismo.
                pasos.add(new Paso(() -> {
                    alrededor(moonlight.cielo.celestial.SerafinLunar.class).stream().filter(uno -> uno.rayo() != null && juego.level.getGameTime() - uno.rayo().nace() < 5).findFirst().ifPresent(uno -> cual[0] = uno.getId());
                    return cual[0] >= 0;
                }, () -> {}, 0));
                servidor((mundo, jugador) -> {
                    if (!(jugador.serverLevel().getEntity(cual[0]) instanceof moonlight.cielo.celestial.SerafinLunar uno) || uno.rayo() == null) return;
                    double a = Math.toRadians(uno.rayo().rumbo() + 40);
                    var aqui = uno.position().add(-Math.sin(a) * 3.4, -0.6, Math.cos(a) * 3.4);
                    jugador.getAbilities().flying = true;
                    jugador.onUpdateAbilities();
                    jugador.teleportTo(jugador.serverLevel(), aqui.x, aqui.y, aqui.z, uno.rayo().rumbo() + 220, 4);
                }, 0);
                fotoCuando(() -> !(juego.level.getEntity(cual[0]) instanceof moonlight.cielo.celestial.SerafinLunar uno) || uno.rayo() == null || juego.level.getGameTime() - uno.rayo().nace() >= t, "212_serafin_gesto_" + t);
                espera(20);
            }
            junto(moonlight.cielo.celestial.SerafinLunar.class, 25, 3.2, -0.4, 4);
            servidor((mundo, jugador) -> jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.celestial.SerafinLunar.class, jugador.getBoundingBox().inflate(4)).stream().limit(1)
                .forEach(uno -> uno.hurt(mundo.damageSources().playerAttack(jugador), 100)), 0);
            for (int t : new int[] {5, 11}) fotoCuando(() -> alrededor(moonlight.cielo.celestial.SerafinLunar.class).stream().anyMatch(uno -> uno.deathTime >= t), "212_serafin_cae_" + t);
            espera(30);
            anteAelyra(0, 13, 2.5, 6);
        }
        servidor((mundo, jugador) -> jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.celestial.SerafinLunar.class, jugador.getBoundingBox().inflate(60))
            .forEach(uno -> uno.hurt(mundo.damageSources().playerAttack(jugador), 100)), 0);
        if (video) toma(false, 55);
        else {
            fotoAtaque(moonlight.cielo.logica.celestial.Accion.ATURDIDA, 3, "213_caen_los_serafines");
            anteAelyra(15, 8, 1.5, 6);
            fotoAtaque(moonlight.cielo.logica.celestial.Accion.ATURDIDA, 25, "213b_vulnerable");
            espera(40);
        }
        if (video) {
            camara(null);
            anteAelyra(0, 10, 0, 6);
            camara(new double[] {7, 3, 13, 0, 7});
        }
        ataque(video, "reflejo", 0, video ? 10 : 13, video ? 0 : 2.5, new int[] {20, 38, 48, 56, 66}, "214_reflejo", video ? 150 : 0);
        if (!video) {
            fotoCuando(() -> alrededor(moonlight.cielo.celestial.ReflejoLunar.class).stream().anyMatch(uno -> uno.momento() == moonlight.cielo.logica.celestial.Reflejo.Momento.BUSCA), "215_reflejo_busca");
            servidor((mundo, jugador) -> {
                var uno = jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.celestial.ReflejoLunar.class, jugador.getBoundingBox().inflate(60)).getFirst();
                var aqui = uno.position().add(uno.getLookAngle().multiply(1, 0, 1).normalize().scale(3));
                jugador.getAbilities().flying = false;
                jugador.onUpdateAbilities();
                jugador.teleportTo(jugador.serverLevel(), aqui.x, uno.getY(), aqui.z, uno.getYRot() + 180, 6);
            }, 4);
            foto("216_reflejo_de_cerca");
            medirAhora();
            // Corriendo, de costado y de espaldas: persigue a la persona, que se aleja.
            for (int lado : new int[] {75, 165}) {
                anteAelyra(lado, 16, 0, 26);
                junto(moonlight.cielo.celestial.ReflejoLunar.class, lado, 3.4, 0.1, 2);
                foto("216_reflejo_lado_" + lado);
            }
            junto(moonlight.cielo.celestial.ReflejoLunar.class, 0, 2, 0, 4);
            for (int t : new int[] {8, 14}) fotoCuando(() -> alrededor(moonlight.cielo.celestial.ReflejoLunar.class).stream().anyMatch(uno -> uno.momento() == moonlight.cielo.logica.celestial.Reflejo.Momento.GOLPEA && uno.tiempo(0) >= t), "217_reflejo_golpea_" + t);
        }
        servidor((mundo, jugador) -> jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.celestial.ReflejoLunar.class, jugador.getBoundingBox().inflate(60))
            .forEach(uno -> uno.hurt(mundo.damageSources().playerAttack(jugador), 100)), 0);
        if (video) toma(false, 16);
        else fotoCuando(() -> alrededor(moonlight.cielo.celestial.ReflejoLunar.class).stream().anyMatch(uno -> uno.tiempo(0) >= 4), "218_reflejo_se_deshace");
        espera(20);
        if (video) camara(null);
        // Con serafines vivos: su luz vuelve a ella mientras se transforma.
        anteAelyra(0, 12, 3, 6);
        ataca(llama);
        pasos.add(new Paso(() -> alrededor(moonlight.cielo.celestial.SerafinLunar.class).size() >= 2, () -> {}, 26));
        anteAelyra(0, 12, 3, video ? 3 : 8);
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 3"), 0);
        if (video) toma(false, 64);
        else {
            for (int t : new int[] {4, 11, 15, 17, 24, 30, 38}) fotoAtaque(moonlight.cielo.logica.celestial.Accion.CAMBIO_FASE, t, "219_de_II_a_III_" + t);
            espera(20);
        }
        if (!video) {
            medirAhora();
            cuerpo("220_fase_III");
        }
        ambiente(video, "III");
        if (!video) medirCielo("con la fase III");
        ataque(video, "lluvia", 15, 11, 3, new int[] {24, 42}, "221_lluvia_III", video ? 60 : 0);
        espera(60);
        cae(video, "III");
        for (int fase = 2; fase >= 1; fase--) {
            int cual = fase;
            servidor((mundo, jugador) -> jugador.getServer().getCommands().performPrefixedCommand(
                jugador.createCommandSourceStack().withPermission(2).withSuppressedOutput(), "moonlight aelyra aqui"), 5);
            if (fase == 2) servidor((mundo, jugador) -> orden("moonlight aelyra fase 2"), 45);
            else espera(10);
            cae(video, fase == 2 ? "II" : "I");
        }
        servidor((mundo, jugador) -> orden("tick rate 20"), 5);
    }

    /** El santuario de lejos, con el cielo y los pilares de esa fase. */
    private void ambiente(boolean video, String fase) {
        anteAelyra(0, 30, 3, video ? 3 : 14);
        if (video) toma(false, 44);
        else foto("300_ambiente_" + fase);
    }

    /** Su derrota en esa fase, de frente y un poco de costado. */
    private void cae(boolean video, String fase) {
        anteAelyra(28, 8, 1.2, 6);
        servidor((mundo, jugador) -> orden("kill @e[type=moonlight_cielo:aelyra]"), 0);
        if (video) toma(false, 54);
        else for (int t : new int[] {10, 24, 38, 47}) fotoAtaque(moonlight.cielo.logica.celestial.Accion.CAIDA, t, "222_caida_" + fase + "_" + t);
        espera(70);
    }

    /** Se para junto a esa criatura, a `lejos` bloques y por ese lado de donde ella mira, y la mira. */
    private <T extends net.minecraft.world.entity.LivingEntity> void junto(Class<T> cual, double grados, double lejos, double alto, int espera) {
        servidor((mundo, jugador) -> {
            var todos = jugador.serverLevel().getEntitiesOfClass(cual, jugador.getBoundingBox().inflate(60), net.minecraft.world.entity.LivingEntity::isAlive);
            if (todos.isEmpty()) return;
            var uno = todos.getFirst();
            double a = Math.toRadians(uno.getYRot() + grados);
            var aqui = uno.position().add(-Math.sin(a) * lejos, alto, Math.cos(a) * lejos);
            var hacia = uno.position().add(0, uno.getBbHeight() * 0.6, 0).subtract(aqui.add(0, 1.62, 0));
            jugador.getAbilities().flying = true;
            jugador.onUpdateAbilities();
            jugador.teleportTo(jugador.serverLevel(), aqui.x, aqui.y, aqui.z, (float) Math.toDegrees(Math.atan2(-hacia.x, hacia.z)), (float) -Math.toDegrees(Math.atan2(hacia.y, Math.hypot(hacia.x, hacia.z))));
        }, espera);
    }

    /** El escudo del límite, de lejos y de cerca, un golpe que para, y el regreso de los serafines. Termina en cámara lenta. */
    private void escudo() {
        var llama = moonlight.cielo.logica.celestial.Accion.SERAFINES;
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 2"), 60);
        anteAelyra(0, 11, 2.5, 6);
        limite();
        servidor((mundo, jugador) -> orden("tick rate 3"), 0);
        fotoAtaque(llama, 16, "amparo");
        insiste();
        // Con shaders un cuadro tarda más que un tick: se congela el juego justo en el destello.
        pasos.add(new Paso(() -> aelyra() != null && juego.level.getGameTime() - aelyra().paro() < 6, () -> {}, 0));
        servidor((mundo, jugador) -> orden("tick freeze"), 30);
        foto("amparo_golpe");
        servidor((mundo, jugador) -> orden("tick unfreeze"), 0);
        anteAelyra(35, 6.5, 0.4, 0);
        fotoAtaque(llama, 34, "amparo_cerca");
        servidor((mundo, jugador) -> orden("tick rate 20"), 0);
        pasos.add(new Paso(() -> alrededor(moonlight.cielo.celestial.SerafinLunar.class).size() >= 2, () -> {}, 24));
        anteAelyra(0, 11, 2.5, 6);
        servidor((mundo, jugador) -> {
            orden("tick rate 3");
            orden("moonlight aelyra fase 3");
        }, 0);
        fotoAtaque(moonlight.cielo.logica.celestial.Accion.CAMBIO_FASE, 22, "regreso");
    }

    /** El reflejo de cerca y el aviso de cada ataque, con el juego quieto: para comparar paquetes de shaders. */
    private void avisos() {
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 2"), 50);
        anteAelyra(0, 8, 0, 6);
        servidor((mundo, jugador) -> orden("moonlight aelyra ataque reflejo"), 0);
        pasos.add(new Paso(() -> alrededor(moonlight.cielo.celestial.ReflejoLunar.class).stream().anyMatch(uno -> uno.momento() == moonlight.cielo.logica.celestial.Reflejo.Momento.BUSCA), () -> {}, 2));
        servidor((mundo, jugador) -> orden("tick rate 5"), 0);
        junto(moonlight.cielo.celestial.ReflejoLunar.class, 12, 2.6, 0.1, 1);
        servidor((mundo, jugador) -> orden("tick freeze"), 14);
        foto("reflejo_de_cerca");
        servidor((mundo, jugador) -> { orden("tick unfreeze"); orden("tick rate 20"); }, 60);
        for (var paso : new Object[][] {{"LLUVIA_LUNAR", 20, 12}, {"METEORITOS", 34, 15}, {"DANZA", 14, 9}, {"DANZA", 92, 11}, {"PLUMAS", 15, 11}, {"TAJO_CRECIENTE", 18, 11}, {"GRAVEDAD", 40, 13}}) {
            var accion = moonlight.cielo.logica.celestial.Accion.valueOf((String) paso[0]);
            anteAelyra(0, (int) paso[2], 4, 8);
            servidor((mundo, jugador) -> orden("tick rate 5"), 0);
            ataca(accion);
            pasos.add(new Paso(() -> aelyra() != null && aelyra().accion() == accion && aelyra().tiempo(0) >= (int) paso[1], () -> {}, 0));
            servidor((mundo, jugador) -> orden("tick freeze"), 20);
            foto("aviso_" + ((String) paso[0]).toLowerCase() + "_" + paso[1]);
            servidor((mundo, jugador) -> orden("tick unfreeze"), 0);
            servidor((mundo, jugador) -> orden("tick rate 20"), 70);
        }
        eternaFotos();
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 2"), 60);
        // El rayo de un serafín.
        anteAelyra(0, 14, 4, 6);
        ataca(moonlight.cielo.logica.celestial.Accion.SERAFINES);
        pasos.add(new Paso(() -> alrededor(moonlight.cielo.celestial.SerafinLunar.class).stream().anyMatch(uno -> uno.rayo() != null && juego.level.getGameTime() - uno.rayo().nace() >= 16 && juego.level.getGameTime() - uno.rayo().nace() < 24), () -> {}, 0));
        servidor((mundo, jugador) -> orden("tick freeze"), 20);
        foto("aviso_rayo");
        servidor((mundo, jugador) -> orden("tick unfreeze"), 5);
    }

    // ------------------------------------------------------------- la fase III

    /** Lo que hace la persona en cada tick, con las teclas de verdad. */
    private java.util.function.Consumer<net.minecraft.client.player.LocalPlayer> actor;

    private static final moonlight.cielo.logica.celestial.Accion LUZ = moonlight.cielo.logica.celestial.Accion.JUICIO, JAULA = moonlight.cielo.logica.celestial.Accion.PRISION,
        ASTROS = moonlight.cielo.logica.celestial.Accion.ORBITAS;

    /** Camina hacia ese lugar, o se detiene si ya llegó. */
    private void anda(net.minecraft.client.player.LocalPlayer yo, double x, double z, double basta) {
        double dx = x - yo.getX(), dz = z - yo.getZ();
        boolean va = Math.hypot(dx, dz) > basta;
        juego.options.keyUp.setDown(va);
        if (!va) return;
        float giro = (float) Math.toDegrees(Math.atan2(-dx, dz));
        yo.setYRot(yo.getYRot() + net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.wrapDegrees(giro - yo.getYRot()), -40, 40));
    }

    private static void gira(net.minecraft.client.player.LocalPlayer yo, double x, double z, float cuanto) {
        float giro = (float) Math.toDegrees(Math.atan2(-(x - yo.getX()), z - yo.getZ()));
        yo.setYRot(yo.getYRot() + net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.wrapDegrees(giro - yo.getYRot()), -cuanto, cuanto));
    }

    private void actua(java.util.function.Consumer<net.minecraft.client.player.LocalPlayer> hacer) {
        cliente(() -> {
            actor = hacer;
            if (hacer == null) for (var tecla : new net.minecraft.client.KeyMapping[] {juego.options.keyUp, juego.options.keyRight, juego.options.keyDown, juego.options.keyLeft}) tecla.setDown(false);
        }, 0);
    }

    /** Lo que esa persona perdió de vida desde la última vez, contado en el servidor. */
    private void sana(String cual) {
        servidor((mundo, jugador) -> {
            if (cual != null) System.out.println("ETERNA " + cual + ": perdió " + (jugador.getMaxHealth() - jugador.getHealth()));
            jugador.setGameMode(GameType.SURVIVAL);
            jugador.getAbilities().flying = false;
            jugador.onUpdateAbilities();
            jugador.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(60);
            jugador.setHealth(60);
            jugador.getFoodData().setFoodLevel(20);
        }, 2);
    }

    /** La lleva a ese lugar de la arena, mirando a Aelyra. */
    private void enArena(double x, double z) {
        servidor((mundo, jugador) -> {
            var a = moonlight.cielo.celestial.Santuario.centro().add(x, 0, z);
            jugador.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, (float) Math.toDegrees(Math.atan2(x, -z)), 8);
        }, 4);
    }

    private void entraEterna() {
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 3"), 50);
    }

    /** Fotos de los tres, desde arriba y de cerca, con el juego quieto. */
    private void eternaFotos() {
        entraEterna();
        double[] alta = {0, 34, 34, 0, 4}, media = {9, 7, 15, 0, 6};
        for (var paso : new Object[][] {{LUZ, 60, alta, "juicio_avisa"}, {LUZ, 122, alta, "juicio_quema"}, {JAULA, 20, null, "prision_avisa"}, {JAULA, 70, null, "prision_cerrada"},
            {ASTROS, 52, alta, "orbitas_avisan"}, {ASTROS, 108, alta, "orbitas_anuncian"}, {ASTROS, 155, media, "orbitas_adentro"}}) {
            var accion = (moonlight.cielo.logica.celestial.Accion) paso[0];
            servidor((mundo, jugador) -> {
                jugador.setGameMode(GameType.CREATIVE);
                orden("tick rate 5");
            }, 0);
            servidor((mundo, jugador) -> {
                var a = moonlight.cielo.celestial.Santuario.centro();
                moonlight.cielo.celestial.Encuentro.actual().jefa().setPos(a.x, a.y, a.z);
            }, 4);
            if (paso[2] == null) enArena(4, 16);
            // La cámara va primero: con algunos shaders el juego va tan lento que el ataque se pasa mientras se acomoda.
            else camara((double[]) paso[2]);
            var antes = new int[1];
            cliente(() -> antes[0] = aelyra().estado().serie(), 0);
            ataca(accion);
            pasos.add(new Paso(() -> aelyra() != null && aelyra().estado().serie() != antes[0] && aelyra().accion() == accion && aelyra().tiempo(0) >= (int) paso[1] - 2, () -> {}, 0));
            if (paso[2] == null) servidor((mundo, jugador) -> {
                // Se aparta para ver la jaula entera, desde donde está el cerrojo.
                var jaulas = jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.celestial.CerrojoLunar.class, jugador.getBoundingBox().inflate(40));
                if (jaulas.isEmpty()) return;
                var medio = jaulas.getFirst().jaula().centro();
                var lado = jaulas.getFirst().position().subtract(medio).normalize();
                var aqui = medio.add(lado.yRot(0.9F).scale(7.5)).add(0, 2.2, 0);
                var hacia = medio.add(0, 1, 0).subtract(aqui.add(0, 1.62, 0));
                jugador.getAbilities().flying = true;
                jugador.onUpdateAbilities();
                jugador.teleportTo(jugador.serverLevel(), aqui.x, aqui.y, aqui.z, (float) Math.toDegrees(Math.atan2(-hacia.x, hacia.z)), (float) -Math.toDegrees(Math.atan2(hacia.y, hacia.horizontalDistance())));
            }, 0);
            servidor((mundo, jugador) -> orden("tick freeze"), 16);
            foto((String) paso[3]);
            servidor((mundo, jugador) -> orden("tick unfreeze"), 0);
            if (paso[2] != null) camara(null);
            servidor((mundo, jugador) -> orden("tick rate 20"), 40);
        }
    }

    /** Alguien más en la arena: no lo mueve nadie, pero está de verdad en el servidor. */
    private static ServerPlayer amiga(net.minecraft.server.MinecraftServer servidor, String nombre) {
        var quien = new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(nombre.getBytes()), nombre);
        var datos = net.minecraft.server.network.CommonListenerCookie.createInitial(quien, false);
        var persona = new ServerPlayer(servidor, servidor.overworld(), quien, datos.clientInformation());
        var conexion = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(conexion);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(conexion);
        servidor.getPlayerList().placeNewPlayer(conexion, persona, datos);
        persona.setGameMode(GameType.SURVIVAL);
        return persona;
    }

    private ServerPlayer luna;

    /** Hacia las barras de enfrente de la abertura, y ahí empuja hasta que le pase por delante. */
    private void escapa(net.minecraft.client.player.LocalPlayer yo, moonlight.cielo.celestial.CerrojoLunar cerrojo, int t, double[] peor, int[] salio) {
        var j = cerrojo.jaula();
        double x = yo.getX() - j.centro().x, z = yo.getZ() - j.centro().z, lejos = Math.hypot(x, z);
        if (t < 38 || salio[0] > 0 && lejos > 6) {
            // Al salir se da vuelta a mirar la jaula.
            juego.options.keyUp.setDown(false);
            if (salio[0] > 0) gira(yo, j.centro().x, j.centro().z, 14);
            return;
        }
        double a = Math.toRadians(j.inicial() + 200);
        anda(yo, j.centro().x - Math.sin(a) * 8, j.centro().z + Math.cos(a) * 8, 1.5);
        boolean abierta = moonlight.cielo.logica.celestial.Prision.pasa(j.inicial(), j.sentido(), t, moonlight.cielo.logica.celestial.Tajo.rumbo(x, z));
        if (salio[0] == 0 && lejos > moonlight.cielo.logica.celestial.Prision.AFUERA) {
            salio[0] = t;
            System.out.printf("ETERNA prisión: detenida a %.3f del centro; salió en el tick %d, por la abertura: %b%n", peor[0], t, abierta);
        } else if (salio[0] == 0 && !abierta) peor[0] = Math.max(peor[0], lejos);
    }

    /** Rodea la jaula hasta quedar frente al cerrojo, y le pega con la mano. */
    private void rescata(net.minecraft.client.player.LocalPlayer yo, moonlight.cielo.celestial.CerrojoLunar cerrojo, int t, int[] pego) {
        var medio = cerrojo.jaula().centro();
        var lado = cerrojo.position().subtract(medio).normalize();
        var meta = cerrojo.position().add(lado.scale(1.4));
        var desde = yo.position().subtract(medio);
        double giro = net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(Math.atan2(lado.x, lado.z) - Math.atan2(desde.x, desde.z)));
        if (Math.abs(giro) > 30) {
            double a = Math.atan2(desde.x, desde.z) + Math.toRadians(Math.signum(giro) * 28);
            meta = medio.add(Math.sin(a) * 5.4, 0, Math.cos(a) * 5.4);
        }
        anda(yo, meta.x, meta.z, 0.35);
        if (!cerrojo.cerrada() || yo.position().distanceTo(cerrojo.position()) > 2.2) return;
        yo.setYRot((float) Math.toDegrees(Math.atan2(-(cerrojo.getX() - yo.getX()), cerrojo.getZ() - yo.getZ())));
        if (t - pego[0] < 14) return;
        pego[0] = t;
        juego.gameMode.attack(yo, cerrojo);
        yo.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        System.out.println("ETERNA rescate: golpe en el tick " + t + ", llevaba " + cerrojo.jaula().golpes());
    }

    private void como(ServerPlayer quien, String texto) {
        quien.getServer().getCommands().performPrefixedCommand(quien.createCommandSourceStack().withPermission(4), texto);
    }

    private boolean santuarioEn(moonlight.cielo.celestial.MemoriaCelestial.Estado cual) {
        return moonlight.cielo.celestial.Acceso.estado(juego.getSingleplayerServer()) == cual;
    }

    // ------------------------------------------------------------- momentos exactos

    private interface Camara {
        /** {ojo, hacia dónde mira}. */
        Vec3[] desde(moonlight.cielo.celestial.Aelyra ella);
    }

    /** Un instante de un ataque: la foto, o nada más que algo que pasa. `siempre`: también con shaders. */
    private record Momento(int tick, String nombre, boolean siempre, Camara camara, Runnable pasa) {}

    private static Momento foto(int tick, String nombre, boolean siempre, Camara camara) {
        return new Momento(tick, nombre, siempre, camara, null);
    }

    private static Momento pasa(int tick, Runnable que) {
        return new Momento(tick, null, true, null, que);
    }

    private volatile int detenerEn = -1;
    private volatile moonlight.cielo.logica.celestial.Accion detenerDe;
    private volatile boolean detenido;

    /** En el servidor, para que sea el tick exacto aunque el dibujo vaya lento. */
    private void detener(net.minecraft.server.MinecraftServer servidor) {
        if (frenar != null) for (var rey : moonlight.cielo.celestial.Santuario.mundo(servidor).getEntitiesOfClass(moonlight.cielo.celestial.ReyEspectral.class, new net.minecraft.world.phys.AABB(moonlight.cielo.celestial.Santuario.CENTRO).inflate(60))) {
            if (!frenar.test(rey)) continue;
            servidor.tickRateManager().setFrozen(true);
            frenar = null;
            detenido = true;
            break;
        }
        var pelea = moonlight.cielo.celestial.Encuentro.actual();
        if (detenerEn < 0 || pelea == null || pelea.jefa().accion() != detenerDe || pelea.jefa().tiempo(0) < detenerEn) return;
        servidor.tickRateManager().setFrozen(true);
        detenerEn = -1;
        detenido = true;
    }

    private static Vec3 arena(double x, double y, double z) {
        return moonlight.cielo.celestial.Santuario.centro().add(x, y, z);
    }

    private static void mira(ServerPlayer quien, Vec3 ojo, Vec3 hacia) {
        var d = hacia.subtract(ojo);
        quien.teleportTo(moonlight.cielo.celestial.Santuario.mundo(quien.getServer()), ojo.x, ojo.y - 1.62, ojo.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
    }

    private static final boolean CON_SHADERS = System.getenv("MOONLIGHT_PREFIJO") != null;

    private static void alCentro() {
        var a = arena(0, 0, 0);
        moonlight.cielo.celestial.Encuentro.actual().jefa().setPos(a.x, a.y, a.z);
    }

    /** Corre un ataque y lo detiene en cada momento. */
    private void momentos(moonlight.cielo.logica.celestial.Accion accion, EnServidor empieza, Momento... todos) {
        servidor((mundo, jugador) -> {
            if (accion != moonlight.cielo.logica.celestial.Accion.APARICION) alCentro();
            empieza.hacer(mundo, jugador);
        }, 0);
        for (var uno : todos) {
            if (CON_SHADERS && !uno.siempre) continue;
            cliente(() -> detenido = false, 0);
            servidor((mundo, jugador) -> {
                detenerDe = accion;
                // En pausa el juego dibuja el final de cada tick, o sea el que viene: para una foto se detiene uno antes.
                detenerEn = uno.nombre == null ? uno.tick : uno.tick - 1;
                jugador.getServer().tickRateManager().setFrozen(false);
            }, 0);
            pasos.add(new Paso(() -> detenido, () -> {}, 0));
            servidor((mundo, jugador) -> {
                if (uno.pasa != null) uno.pasa.run();
                if (uno.camara == null) return;
                var c = uno.camara.desde(moonlight.cielo.celestial.Encuentro.actual().jefa());
                mira(jugador, c[0], c[1]);
            }, uno.nombre == null ? 0 : 26);
            if (uno.nombre == null) continue;
            cliente(() -> System.out.printf("HITO %s: se pidió el %d y se dibuja el %.0f%n", uno.nombre, uno.tick, aelyra() == null ? -1 : aelyra().tiempo(1)), 0);
            foto(uno.nombre);
        }
        servidor((mundo, jugador) -> jugador.getServer().tickRateManager().setFrozen(false), 4);
    }

    private ServerPlayer sol;

    private static moonlight.cielo.celestial.CerrojoLunar cerrojo(ServerPlayer cerca) {
        var hay = cerca.serverLevel().getEntitiesOfClass(moonlight.cielo.celestial.CerrojoLunar.class, new net.minecraft.world.phys.AABB(moonlight.cielo.celestial.Santuario.CENTRO).inflate(60));
        return hay.isEmpty() ? null : hay.getFirst();
    }

    /** Lanza la prisión hasta que le toque a esa persona, y con la abertura girando hacia ese lado (0: cualquiera). */
    private static void encierra(ServerPlayer aQuien, int sentido) {
        for (int n = 0; n < 60; n++) {
            moonlight.cielo.celestial.Encuentro.actual().atacar(JAULA);
            var hay = cerrojo(aQuien);
            if (hay != null && hay.jaula().centro().distanceTo(aQuien.position()) < 3 && (sentido == 0 || hay.jaula().sentido() == sentido)) return;
        }
        System.out.println("HITO: nunca le tocó la jaula");
    }

    /** El punto de la jaula a ese rumbo y distancia de su centro. */
    private static Vec3 junto(moonlight.cielo.celestial.CerrojoLunar cual, double rumbo, double lejos, double alto) {
        double a = Math.toRadians(rumbo);
        return cual.jaula().centro().add(-Math.sin(a) * lejos, alto, Math.cos(a) * lejos);
    }

    private void golpeaElCerrojo() {
        var cual = cerrojo(luna);
        var quien = cual.jaula().centro().distanceTo(luna.position()) < 3 ? sol : luna;
        var afuera = junto(cual, cual.jaula().inicial() + 180 + 38, 5.2, 0);
        quien.teleportTo(quien.serverLevel(), afuera.x, afuera.y, afuera.z, 0, 0);
        quien.attack(cual);
        System.out.println("HITO: golpe al cerrojo, van " + cual.jaula().golpes());
    }

    private void entraConDos(String... masGente) {
        servidor((mundo, jugador) -> {
            orden("moonlight santuario construir");
            como(jugador, "moonlight santuario abrir");
        }, 20);
        pasos.add(new Paso(() -> santuarioEn(moonlight.cielo.celestial.MemoriaCelestial.Estado.ABIERTO), () -> {}, 10));
        servidor((mundo, jugador) -> {
            como(jugador, "moonlight santuario entrar");
            luna = amiga(jugador.getServer(), "Luna");
            sol = amiga(jugador.getServer(), "Sol");
            var todas = new java.util.ArrayList<>(List.of(luna, sol));
            for (var nombre : masGente) todas.add(amiga(jugador.getServer(), nombre));
            for (var quien : todas) {
                quien.setInvulnerable(true);
                como(quien, "moonlight santuario entrar");
                quien.hasChangedDimension();
                int n = todas.indexOf(quien);
                var a = n == 0 ? arena(-9, 0, 20) : n == 1 ? arena(9, 0, 20) : arena(-12 + 12 * (n - 2), 0, n == 3 ? 30 : 8);
                quien.teleportTo(moonlight.cielo.celestial.Santuario.mundo(jugador.getServer()), a.x, a.y, a.z, 180, 0);
            }
        }, 160);
        cliente(() -> juego.options.hideGui = true, 2);
    }

    /** Aparece en el centro, como cuando la invocan. */
    private void aparece(ServerPlayer jugador) {
        jugador.setGameMode(GameType.SPECTATOR);
        como(luna, "moonlight santuario invocar");
    }

    /** Lo que pide revisar la integración del Hito 4, en su tick exacto. */
    private void hitoFotos() {
        entraConDos();
        momentos(moonlight.cielo.logica.celestial.Accion.APARICION, (mundo, jugador) -> aparece(jugador),
            foto(5, "entrada_05", false, ella -> new Vec3[] {arena(7, 6, 24), arena(0, 10, -12)}), foto(13, "entrada_13", true, ella -> new Vec3[] {arena(7, 6, 24), arena(0, 10, -12)}),
            foto(20, "entrada_20", false, ella -> new Vec3[] {arena(5, 2.5, 13), arena(0, 3.4, 0)}), foto(28, "entrada_28", true, ella -> new Vec3[] {arena(5, 2.5, 13), arena(0, 3.4, 0)}),
            foto(45, "entrada_45", false, ella -> new Vec3[] {arena(5, 2.5, 13), arena(0, 3.4, 0)}));
        espera(25);
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 3"), 50);
        Camara alta = ella -> new Vec3[] {arena(0, 36, 36), arena(0, 1.6, 3)}, suelo = ella -> new Vec3[] {arena(7, 1.7, 21), arena(-1, 2, 0)};
        Camara estrella = ella -> {
            double a = Math.toRadians(moonlight.cielo.logica.celestial.Juicio.RUMBOS[moonlight.cielo.logica.celestial.Juicio.cual(ella.estado().semilla())]);
            return new Vec3[] {arena(-Math.sin(a) * 12, 1.7, Math.cos(a) * 12 + 6), arena(Math.sin(a) * 40, 25, -Math.cos(a) * 40 + 6)};
        };
        Camara gradas = ella -> grada(ella, true), gradaObelisco = ella -> grada(ella, false);
        momentos(LUZ, (mundo, jugador) -> moonlight.cielo.celestial.Encuentro.actual().atacar(LUZ),
            foto(60, "juicio_060", true, alta), foto(70, "juicio_gradas_pilar", true, gradas), foto(71, "juicio_gradas_obelisco", false, gradaObelisco), foto(85, "juicio_estrella", true, estrella),
            foto(109, "juicio_109", false, suelo), foto(110, "juicio_110", false, suelo), foto(122, "juicio_quema", true, alta), foto(124, "juicio_quema_suelo", true, suelo),
            foto(139, "juicio_139", false, suelo), foto(140, "juicio_140", false, suelo));
        espera(30);
        Camara costado = ella -> {
            var c = cerrojo(luna);
            return new Vec3[] {junto(c, c.jaula().inicial() + 180 + 52, 7.4, 3.2), c.jaula().centro().add(0, 1, 0)};
        }, frente = ella -> {
            var c = cerrojo(luna);
            return new Vec3[] {junto(c, c.jaula().inicial() + 180, 5.9, 1.5), junto(c, c.jaula().inicial() + 180, 3.35, 0.85)};
        }, adentro = ella -> {
            // Desde adentro, mirando la salida: el cerrojo queda detrás, fuera de la pantalla.
            var c = cerrojo(luna);
            double abre = moonlight.cielo.logica.celestial.Prision.abertura(c.jaula().inicial(), c.jaula().sentido(), ella.tiempo(0));
            return new Vec3[] {junto(c, abre + 180, 1.6, 1.62), junto(c, abre, 3, 0.9)};
        };
        momentos(JAULA, (mundo, jugador) -> encierra(luna, 1), foto(20, "prision_020", true, costado), foto(45, "prision_frente", true, frente), foto(50, "prision_abertura_derecha", true, adentro),
            pasa(64, this::golpeaElCerrojo), foto(68, "prision_golpe_1", true, frente), pasa(84, this::golpeaElCerrojo), foto(88, "prision_golpe_2", true, frente),
            pasa(104, this::golpeaElCerrojo), foto(109, "prision_abierta", true, costado));
        servidor((mundo, jugador) -> {}, 60);
        servidor((mundo, jugador) -> {
            for (var quien : List.of(luna, sol)) {
                var a = arena(quien == luna ? -9 : 9, 0, 20);
                quien.teleportTo(quien.serverLevel(), a.x, a.y, a.z, 180, 0);
            }
        }, 4);
        momentos(JAULA, (mundo, jugador) -> encierra(luna, -1), foto(50, "prision_abertura_izquierda", true, adentro), foto(75, "prision_cerrada", true, costado), foto(125, "prision_apura", true, costado),
            foto(135, "prision_135", false, costado), foto(136, "prision_136", false, costado), foto(139, "prision_estalla", true, costado));
        espera(40);
        momentos(ASTROS, (mundo, jugador) -> moonlight.cielo.celestial.Encuentro.actual().atacar(ASTROS),
            foto(30, "orbitas_030", true, alta), foto(59, "orbitas_059", false, astro(0, 7)), foto(60, "orbitas_060", false, astro(0, 7)),
            foto(100, "astro_plenilunio", true, astro(0, 6.2)), foto(100, "astro_crepusculo", true, astro(1, 6.2)), foto(100, "astro_estrella", true, astro(2, 6.2)), foto(100, "orbitas_100", true, alta),
            foto(130, "orbitas_130", false, alta), foto(155, "orbitas_155", true, ella -> new Vec3[] {arena(9, 7, 16), arena(0, 1.6, 1)}), foto(170, "orbitas_170", false, alta), foto(200, "orbitas_200", false, alta),
            foto(229, "orbitas_229", false, alta), foto(230, "orbitas_230", false, alta));
        if (CON_SHADERS) return;
        // Recargar los recursos, como con F3 y T, y que todo siga.
        espera(60);
        var recarga = new java.util.concurrent.CompletableFuture<?>[1];
        cliente(() -> recarga[0] = juego.reloadResourcePacks(), 0);
        pasos.add(new Paso(() -> recarga[0] != null && recarga[0].isDone() && juego.getOverlay() == null, () -> System.out.println("HITO: recursos recargados, con error: " + recarga[0].isCompletedExceptionally()), 40));
        momentos(ASTROS, (mundo, jugador) -> moonlight.cielo.celestial.Encuentro.actual().atacar(ASTROS), foto(100, "recarga_orbitas", true, alta));
        espera(20);
        momentos(JAULA, (mundo, jugador) -> encierra(luna, 0), foto(45, "recarga_prision", true, frente));
    }

    /** Donde empieza la sombra: las gradas del pilar o del obelisco. */
    private static Vec3[] grada(moonlight.cielo.celestial.Aelyra ella, boolean pilar) {
        var s = moonlight.cielo.logica.celestial.Juicio.sombras(moonlight.cielo.logica.celestial.Juicio.cual(ella.estado().semilla())).stream()
            .filter(una -> una.numero() < moonlight.cielo.logica.celestial.PlanoSantuario.PILARES == pilar).filter(una -> una.largo() > 25).findFirst().orElseThrow();
        double a = Math.toRadians(s.rumbo()), ux = -Math.sin(a), uz = Math.cos(a);
        return new Vec3[] {arena(s.x() + ux * 11 + uz * 5, 5, s.z() + uz * 11 - ux * 5), arena(s.x() + ux * 2.5, 0.4, s.z() + uz * 2.5)};
    }

    /** De frente a uno de los cuerpos del segundo anillo, a la altura de los ojos. Sus tres primeros son uno de cada clase. */
    private static Camara astro(int cual, double lejos) {
        return ella -> {
            var p = moonlight.cielo.logica.celestial.Astros.cuerpo(1, cual, ella.tiempo(0), moonlight.cielo.logica.celestial.Astros.fase(ella.estado().semilla()));
            double r = Math.hypot(p[0], p[1]), k = (r + lejos) / r;
            return new Vec3[] {arena(p[0] * k, 2.6, p[1] * k), arena(p[0], 1.2, p[1])};
        };
    }

    // ------------------------------------------------------------- la fase IV y el desenlace

    private moonlight.cielo.celestial.ReyEspectral vaelkor() {
        var hay = alrededor(moonlight.cielo.celestial.ReyEspectral.class);
        return hay.isEmpty() ? null : hay.getFirst();
    }

    private BooleanSupplier vaPor(moonlight.cielo.celestial.UltimaEscena.Acto acto, int tick) {
        return () -> vaelkor() != null && vaelkor().escena().acto() == acto && vaelkor().tiempo(0) >= tick;
    }

    private volatile int camaraNueva = -1;

    /** Una cámara quieta, en lugares de la arena. */
    private void camaraEn(Vec3 ojo, Vec3 hacia) {
        cliente(() -> camaraNueva = -1, 0);
        servidor((mundo, jugador) -> {
            orden("kill @e[type=armor_stand,tag=camara]");
            var d = hacia.subtract(ojo);
            float giro = (float) Math.toDegrees(Math.atan2(-d.x, d.z)), mira = (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()));
            var parante = new net.minecraft.world.entity.decoration.ArmorStand(jugador.serverLevel(), ojo.x, ojo.y, ojo.z);
            parante.setNoGravity(true);
            parante.setInvisible(true);
            parante.addTag("camara");
            parante.moveTo(ojo.x, ojo.y - parante.getEyeHeight(), ojo.z, giro, mira);
            parante.setYHeadRot(giro);
            parante.setYBodyRot(giro);
            jugador.serverLevel().addFreshEntity(parante);
            camaraNueva = parante.getId();
        }, 0);
        pasos.add(new Paso(() -> juego.level.getEntity(camaraNueva) != null, () -> juego.setCameraEntity(juego.level.getEntity(camaraNueva)), 1));
    }

    private void rompe(ServerPlayer quien, int cual, int cara) {
        var p = moonlight.cielo.logica.celestial.PlanoSantuario.sellos(cual).get(cara);
        var o = moonlight.cielo.logica.celestial.PlanoSantuario.obelisco(cual);
        var a = arena(o[0] + (p[0] - o[0]) * 2.6, 0, o[1] + (p[2] - o[1]) * 2.6);
        quien.teleportTo(quien.serverLevel(), a.x, a.y, a.z, (float) Math.toDegrees(Math.atan2(p[0] - o[0], -(p[2] - o[1]))), 0);
        tocarAltar(quien, moonlight.cielo.celestial.Santuario.CENTRO.offset(p[0], p[1], p[2]));
    }

    /** La fase IV y el desenlace, seguidos, y las reliquias al final. */
    private void desenlace() {
        entraConDos();
        servidor((mundo, jugador) -> {
            jugador.setGameMode(GameType.SURVIVAL);
            jugador.setInvulnerable(true);
            como(jugador, "moonlight santuario invocar");
        }, 160);
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 4"), 20);
        servidor((mundo, jugador) -> {
            jugador.getInventory().clearContent();
            luna.teleportTo(jugador.serverLevel(), arena(-4, 0, 14).x, arena(0, 0, 0).y, arena(0, 0, 14).z, 180, 0);
            sol.teleportTo(jugador.serverLevel(), arena(8, 0, 16).x, arena(0, 0, 0).y, arena(0, 0, 16).z, 180, 0);
        }, 0);
        cliente(() -> juego.options.hideGui = false, 0);
        camaraEn(arena(2, 1.7, 15), arena(0, 13, -20));
        servidor((mundo, jugador) -> orden("tick rate 4"), 0);
        // El cielo se apaga.
        pasos.add(new Paso(vaPor(moonlight.cielo.celestial.UltimaEscena.Acto.ECLIPSE, 60), () -> {}, 0));
        toma(false, 80);
        servidor((mundo, jugador) -> orden("tick rate 20"), 0);
        pasos.add(new Paso(vaPor(moonlight.cielo.celestial.UltimaEscena.Acto.ECLIPSE, 455), () -> {}, 0));
        servidor((mundo, jugador) -> orden("tick rate 4"), 0);
        toma(false, 90);
        // El rey y su guardia.
        camaraEn(arena(-4.2, 2.6, 7.4), arena(0, 2.4, -2.5));
        pasos.add(new Paso(vaPor(moonlight.cielo.celestial.UltimaEscena.Acto.ECLIPSE, 562), () -> {}, 0));
        toma(false, 62);
        camaraEn(arena(6.4, 2.2, -10.2), arena(0, 2.2, -1.5));
        toma(false, 84);
        // Los sellos: uno lo rompe quien juega, caminando.
        cliente(() -> juego.setCameraEntity(juego.player), 0);
        enArena(13, 17);
        actua(yo -> {
            var s = moonlight.cielo.celestial.Santuario.centro();
            anda(yo, s.x + 22.6, s.z + 24.8, 0.4);
            if (!juego.options.keyUp.isDown()) gira(yo, s.x + 25, s.z + 25, 10);
            yo.setXRot(-8);
        });
        toma(false, 70);
        servidor((mundo, jugador) -> rompe(jugador, 1, 1), 0);
        toma(false, 26);
        actua(null);
        servidor((mundo, jugador) -> {
            rompe(luna, 2, 0);
            rompe(sol, 0, 1);
            var a = arena(0.6, 0, 2.6);
            jugador.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 180, 0);
        }, 0);
        // La barrera se teje y la luz llega.
        camaraEn(arena(12, 5.5, 13.5), arena(0, 2.6, -2));
        toma(false, 14);
        servidor((mundo, jugador) -> {
            rompe(luna, 3, 0);
            for (var quien : List.of(luna, sol)) {
                var a = arena(quien == luna ? -2.2 : 2.4, 0, 1.8);
                quien.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 180, 0);
            }
        }, 0);
        toma(false, 80);
        servidor((mundo, jugador) -> orden("tick rate 20"), 0);
        pasos.add(new Paso(vaPor(moonlight.cielo.celestial.UltimaEscena.Acto.VUELVE, 244), () -> {}, 0));
        servidor((mundo, jugador) -> orden("tick rate 4"), 0);
        toma(false, 150);
        camaraEn(arena(5.4, 2.4, -5), arena(0, 2.6, -9.7));
        toma(false, 40);
        // La última luz se apaga.
        servidor((mundo, jugador) -> {
            for (var quien : List.of(luna, sol)) {
                var a = arena(quien == luna ? 9 : 7, 0, quien == luna ? 6 : 9);
                quien.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 180, 0);
            }
            var a = arena(5.5, 0, -8.5);
            jugador.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 90, 0);
        }, 0);
        cliente(() -> juego.options.hideGui = true, 0);
        camaraEn(arena(-6.2, 2.5, -1.8), arena(0, 1.8, -5.2));
        servidor((mundo, jugador) -> moonlight.cielo.celestial.Encuentro.actual().jefa().hurt(mundo.damageSources().genericKill(), Float.MAX_VALUE), 0);
        pasos.add(new Paso(vaPor(moonlight.cielo.celestial.UltimaEscena.Acto.CAIDA, 0), () -> {}, 0));
        toma(false, 200);
        pasos.add(new Paso(vaPor(moonlight.cielo.celestial.UltimaEscena.Acto.DESPEDIDA, 0), () -> {}, 0));
        toma(false, 230);
        // La corona llega a su portador, y la guardia lo saluda.
        camaraEn(arena(2.6, 2.3, -7), arena(5.5, 1.75, -8.5));
        pasos.add(new Paso(vaPor(moonlight.cielo.celestial.UltimaEscena.Acto.EQUILIBRIO, 236), () -> {}, 0));
        toma(false, 80);
        camaraEn(arena(8.6, 2.7, -11.4), arena(1.2, 1.5, -2));
        toma(false, 160);
        reliquias(true);
        servidor((mundo, jugador) -> orden("tick rate 20"), 5);
    }

    /** Una persona de mentira no avisa sola lo que lleva puesto. */
    private static void muestra(ServerPlayer quien, ServerPlayer aQuien) {
        var puesto = new java.util.ArrayList<com.mojang.datafixers.util.Pair<net.minecraft.world.entity.EquipmentSlot, net.minecraft.world.item.ItemStack>>();
        for (var donde : net.minecraft.world.entity.EquipmentSlot.values()) if (donde != net.minecraft.world.entity.EquipmentSlot.BODY) puesto.add(com.mojang.datafixers.util.Pair.of(donde, quien.getItemBySlot(donde).copy()));
        aQuien.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket(quien.getId(), puesto));
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(aQuien, moonlight.cielo.celestial.Cosmeticos.aviso(quien));
    }

    private static void viste(ServerPlayer quien, net.minecraft.world.item.Item... adornos) {
        for (var cual : adornos) {
            if (!moonlight.cielo.celestial.Cosmeticos.vestir(quien, new net.minecraft.world.item.ItemStack(cual))) throw new AssertionError("no es un adorno: " + cual);
        }
    }

    private ServerPlayer estrella;

    /** Todas puestas o sobre su pedestal. Con video, las alas y el halo se encienden en cámara. */
    private void reliquias(boolean video) {
        servidor((mundo, jugador) -> {
            var estrella = amiga(jugador.getServer(), "Estrella");
            // Sin haber peleado, el santuario la devolvería afuera.
            estrella.setGameMode(GameType.CREATIVE);
            var todas = List.of(luna, sol, estrella);
            for (var quien : todas) {
                quien.getInventory().clearContent();
                var a = arena(todas.indexOf(quien) * 2.6 - 2.6, 0, 4);
                quien.setInvulnerable(true);
                quien.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, todas.indexOf(quien) == 0 ? 205 : todas.indexOf(quien) == 2 ? -55 : 0, 0);
                quien.setYHeadRot(quien.getYRot());
                quien.setYBodyRot(quien.getYRot());
                quien.hasChangedDimension();
            }
            sol.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(moonlight.cielo.celestial.Reliquias.CASCO.get()));
            sol.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(moonlight.cielo.celestial.Reliquias.PECHERA.get()));
            sol.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(moonlight.cielo.celestial.Reliquias.PANTALONES.get()));
            sol.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new net.minecraft.world.item.ItemStack(moonlight.cielo.celestial.Reliquias.BOTAS.get()));
            sol.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(moonlight.cielo.celestial.Reliquias.LUNARIS.get()));
            estrella.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(moonlight.cielo.celestial.Reliquias.ARCO.get()));
            viste(estrella, moonlight.cielo.celestial.Reliquias.CORONA.get());
            int n = 0;
            for (var pedestal : List.of(moonlight.cielo.celestial.Reliquias.PEDESTAL_LUZ, moonlight.cielo.celestial.Reliquias.PEDESTAL_SOMBRAS)) {
                var donde = moonlight.cielo.celestial.Santuario.CENTRO.offset(n == 0 ? -5 : 5, 0, 4);
                jugador.serverLevel().setBlockAndUpdate(donde, pedestal.get().defaultBlockState());
                sol.getInventory().setItem(3, new net.minecraft.world.item.ItemStack(n++ == 0 ? moonlight.cielo.celestial.Reliquias.ALMA.get() : moonlight.cielo.celestial.Reliquias.CORONA.get()));
                int tenia = sol.getInventory().selected;
                sol.getInventory().selected = 3;
                tocarAltar(sol, donde);
                sol.getInventory().selected = tenia;
            }
            var lejos = arena(0, 0, 20);
            jugador.teleportTo(jugador.serverLevel(), lejos.x, lejos.y, lejos.z, 180, 0);
            this.estrella = estrella;
        }, 0);
        camaraEn(arena(0.4, 1.9, 8.6), arena(0, 1.15, 4));
        espera(45);
        servidor((mundo, jugador) -> {
            for (var quien : List.of(luna, sol, estrella)) muestra(quien, jugador);
        }, 4);
        if (!video) {
            servidor((mundo, jugador) -> viste(luna, moonlight.cielo.celestial.Reliquias.ALAS.get(), moonlight.cielo.celestial.Reliquias.HALO.get()), 0);
            servidor((mundo, jugador) -> muestra(luna, jugador), 120);
            foto("reliquias");
            return;
        }
        cliente(() -> {}, 0);
        servidor((mundo, jugador) -> viste(luna, moonlight.cielo.celestial.Reliquias.ALAS.get(), moonlight.cielo.celestial.Reliquias.HALO.get()), 0);
        servidor((mundo, jugador) -> {
            muestra(luna, jugador);
            estrella.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
        }, 2);
        toma(false, 110);
    }

    /** Cinco fotos de lo nuevo, para mirarlo con cada paquete de shaders. */
    private void desenlaceFotos() {
        entraConDos();
        servidor((mundo, jugador) -> {
            jugador.setGameMode(GameType.SPECTATOR);
            como(luna, "moonlight santuario invocar");
        }, 160);
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 4"), 20);
        camaraEn(arena(-6.5, 2.7, 10.5), arena(0, 4.5, -6));
        pasos.add(new Paso(vaPor(moonlight.cielo.celestial.UltimaEscena.Acto.ECLIPSE, 0), () -> {}, 0));
        fotoEn(moonlight.cielo.celestial.UltimaEscena.Acto.ECLIPSE, 662, "regreso");
        camaraEn(arena(13, 5, 12), arena(0, 3, -1));
        servidor((mundo, jugador) -> orden("moonlight aelyra ataque supernova"), 0);
        fotoEn(moonlight.cielo.celestial.UltimaEscena.Acto.SUPERNOVA, 84, "supernova");
        // Se recargan los recursos a media pelea: los modelos se leen otra vez y todo tiene que seguir igual.
        cliente(() -> juego.reloadResourcePacks().thenRun(() -> System.out.println("VISTA recursos recargados")), 60);
        pasos.add(new Paso(() -> juego.getOverlay() == null, () -> {}, 40));
        servidor((mundo, jugador) -> orden("moonlight aelyra ataque sellos"), 0);
        camaraEn(arena(14, 2.4, 15), arena(25, 4, 25));
        fotoEn(moonlight.cielo.celestial.UltimaEscena.Acto.SELLOS, 30, "sellos");
        servidor((mundo, jugador) -> orden("moonlight aelyra ataque agotada"), 6);
        servidor((mundo, jugador) -> moonlight.cielo.celestial.Encuentro.actual().jefa().hurt(mundo.damageSources().genericKill(), Float.MAX_VALUE), 0);
        camaraEn(arena(-5.2, 2.5, -2.2), arena(0, 2, -4.8));
        fotoEn(moonlight.cielo.celestial.UltimaEscena.Acto.EQUILIBRIO, 90, "equilibrio");
        reliquias(false);
    }

    /** La interfaz, el cierre, la armadura y la corona: una foto de cada cosa. */
    private void cierre() {
        entraConDos();
        servidor((mundo, jugador) -> {
            jugador.getInventory().clearContent();
            jugador.setGameMode(GameType.SURVIVAL);
            jugador.setInvulnerable(true);
            como(jugador, "moonlight santuario invocar");
        }, 160);
        cliente(() -> juego.options.hideGui = false, 0);
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 2"), 60);
        servidor((mundo, jugador) -> orden("moonlight aelyra ataque serafines"), 90);
        servidor((mundo, jugador) -> alrededorEnServidor().getFirst().kill(), 10);
        camaraEn(arena(-3, 3, 12), arena(0, 4, -2));
        foto("panel_serafines");
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 4"), 0);
        pasos.add(new Paso(vaPor(moonlight.cielo.celestial.UltimaEscena.Acto.ECLIPSE, 30), () -> {}, 0));
        servidor((mundo, jugador) -> orden("moonlight aelyra ataque sellos"), 30);
        foto("panel_sellos");
        servidor((mundo, jugador) -> orden("moonlight aelyra ataque supernova"), 0);
        fotoEn(moonlight.cielo.celestial.UltimaEscena.Acto.SUPERNOVA, 60, "panel_supernova");
        camaraEn(arena(5.4, 2.4, -3), arena(0, 2.6, -9.7));
        servidor((mundo, jugador) -> {
            for (var quien : List.of(luna, sol)) quien.setInvulnerable(true);
            var a = arena(0.5, 0, -4.5);
            jugador.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 180, 0);
            orden("moonlight aelyra ataque cierre");
        }, 0);
        // El primer tajo empieza a los 72.
        fotoEn(moonlight.cielo.celestial.UltimaEscena.Acto.AGOTADA, 73 + 22, "cierre_tajo");
    }

    /** La armadura, la corona y lo que encuentra quien vuelve: con el santuario en calma. */
    private void visita() {
        entraConDos("Estrella");
        servidor((mundo, jugador) -> {
            jugador.getInventory().clearContent();
            estrella = jugador.getServer().getPlayerList().getPlayerByName("Estrella");
            int n = 0;
            for (var quien : List.of(luna, sol, estrella)) {
                quien.setGameMode(GameType.CREATIVE);
                quien.getInventory().clearContent();
                var a = arena(n * 2.2 - 2.2, 0, 4);
                quien.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, n++ == 0 ? 25 : 0, 0);
                quien.setYHeadRot(quien.getYRot());
                quien.hasChangedDimension();
                for (var pieza : List.of(moonlight.cielo.celestial.Reliquias.CASCO, moonlight.cielo.celestial.Reliquias.PECHERA, moonlight.cielo.celestial.Reliquias.PANTALONES, moonlight.cielo.celestial.Reliquias.BOTAS))
                    quien.setItemSlot(pieza.get().getEquipmentSlot(), new net.minecraft.world.item.ItemStack(pieza.get()));
            }
            estrella.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(moonlight.cielo.celestial.Reliquias.CORONA.get()));
            sol.setPose(net.minecraft.world.entity.Pose.CROUCHING);
            sol.setShiftKeyDown(true);
            var lejos = arena(0, 0, -6);
            jugador.teleportTo(jugador.serverLevel(), lejos.x, lejos.y, lejos.z, 180, 0);
        }, 30);
        servidor((mundo, jugador) -> {
            for (var quien : List.of(luna, sol, estrella)) muestra(quien, jugador);
        }, 0);
        camaraEn(arena(0.3, 1.7, 7.6), arena(0, 1.1, 4));
        espera(60);
        foto("armadura");
        camaraEn(arena(0.3, 1.7, 0.4), arena(0, 1.1, 4));
        espera(20);
        foto("armadura_atras");
        servidor((mundo, jugador) -> {
            como(jugador, "moonlight santuario visita");
            for (var lugar : List.of(moonlight.cielo.logica.celestial.Recuerdos.OESTE, moonlight.cielo.logica.celestial.Recuerdos.ESTE, moonlight.cielo.logica.celestial.Recuerdos.NORTE)) tocaRecuerdo(jugador, lugar);
            if (moonlight.cielo.celestial.Visita.hallazgos(jugador) != 7) throw new AssertionError("los tres grabados: " + moonlight.cielo.celestial.Visita.hallazgos(jugador));
        }, 40);
        camaraEn(arena(-12.5, 2, 12), arena(-16, 0.6, 9));
        espera(20);
        foto("visita_farol");
        camaraEn(arena(0, 1.8, -16.9), arena(0, 0.4, -19));
        espera(20);
        foto("visita_cuentas");
        camaraEn(arena(0, 3.4, 11.5), arena(0, 0.8, 21));
        servidor((mundo, jugador) -> tocaRecuerdo(jugador, moonlight.cielo.logica.celestial.Recuerdos.ESTANQUE), 0);
        haceTicks(60);
        foto("visita_orilla");
        haceTicks(150);
        servidor((mundo, jugador) -> tocaRecuerdo(jugador, moonlight.cielo.logica.celestial.Recuerdos.ESTANQUE), 0);
        camaraEn(arena(-4.5, 1.6, 16.5), arena(0.6, 0.2, 20));
        haceTicks(36);
        foto("visita_guijarro");
    }

    /** La aelyra.18: los adornos en cada postura, sus ranuras, y el cierre en video. */
    private void mejoras(boolean video) {
        entraConDos("Estrella", "Nube");
        var gente = new ServerPlayer[4];
        servidor((mundo, jugador) -> {
            var nombres = List.of("Luna", "Sol", "Estrella", "Nube");
            for (int n = 0; n < 4; n++) {
                var quien = gente[n] = jugador.getServer().getPlayerList().getPlayerByName(nombres.get(n));
                quien.setGameMode(GameType.CREATIVE);
                quien.getInventory().clearContent();
                var a = arena(n * 3.4 - 5.1, n == 2 ? 1.3 : 0, 4);
                quien.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, n == 2 ? 60 : n == 3 ? 40 : 0, n == 2 ? 12 : 0);
                quien.setYHeadRot(quien.getYRot());
                quien.hasChangedDimension();
                if (n < 2) for (var pieza : List.of(moonlight.cielo.celestial.Reliquias.CASCO, moonlight.cielo.celestial.Reliquias.PECHERA, moonlight.cielo.celestial.Reliquias.PANTALONES, moonlight.cielo.celestial.Reliquias.BOTAS))
                    quien.setItemSlot(pieza.get().getEquipmentSlot(), new net.minecraft.world.item.ItemStack(pieza.get()));
                viste(quien, moonlight.cielo.celestial.Reliquias.ALAS.get(), moonlight.cielo.celestial.Reliquias.HALO.get());
            }
            viste(gente[3], moonlight.cielo.celestial.Reliquias.CORONA.get());
            gente[1].setPose(net.minecraft.world.entity.Pose.CROUCHING);
            gente[1].setShiftKeyDown(true);
            // Con élitros de verdad: solo se tienen que ver las alas.
            gente[2].setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ELYTRA));
            gente[2].startFallFlying();
            gente[2].setPose(net.minecraft.world.entity.Pose.FALL_FLYING);
            gente[3].setSwimming(true);
            gente[3].setPose(net.minecraft.world.entity.Pose.SWIMMING);
            var lejos = arena(0, 0, -8);
            jugador.teleportTo(jugador.serverLevel(), lejos.x, lejos.y, lejos.z, 180, 0);
        }, 30);
        servidor((mundo, jugador) -> {
            for (var quien : gente) muestra(quien, jugador);
        }, 0);
        camaraEn(arena(0.4, 2.4, 11.5), arena(0, 1.2, 4));
        espera(130);
        foto("adornos_frente");
        camaraEn(arena(0.4, 3, -3), arena(0, 1.2, 4));
        espera(20);
        foto("adornos_atras");
        // Los hombros de cerca y desde arriba.
        camaraEn(arena(-3.4, 3.1, 6.2), arena(-3.4, 1.2, 4));
        espera(20);
        foto("hombros");
        servidor((mundo, jugador) -> {
            for (var que : List.of(moonlight.cielo.celestial.Reliquias.LUNARIS, moonlight.cielo.celestial.Reliquias.ARCO, moonlight.cielo.celestial.Reliquias.ORO)) jugador.getInventory().add(new net.minecraft.world.item.ItemStack(que.get()));
            viste(jugador, moonlight.cielo.celestial.Reliquias.ALAS.get());
            moonlight.cielo.celestial.Cosmeticos.abrir(jugador);
        }, 40);
        foto("ranuras");
        servidor((mundo, jugador) -> {
            jugador.closeContainer();
            jugador.setGameMode(GameType.SURVIVAL);
        }, 10);
        cliente(() -> juego.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(juego.player)), 20);
        foto("inventario");
        cliente(() -> juego.player.closeContainer(), 5);
        servidor((mundo, jugador) -> {
            como(jugador, "moonlight santuario visita");
            for (var lugar : moonlight.cielo.logica.celestial.Recuerdos.values()) tocaRecuerdo(jugador, lugar);
        }, 0);
        camaraEn(arena(-4.5, 2.2, 14.5), arena(0.6, 0.2, 20));
        haceTicks(60);
        foto("estanque");
        servidor((mundo, jugador) -> {
            for (int n = 2; n < 4; n++) jugador.getServer().getPlayerList().remove(gente[n]);
            for (int n = 0; n < 2; n++) {
                gente[n].setPose(net.minecraft.world.entity.Pose.STANDING);
                gente[n].setShiftKeyDown(false);
                gente[n].setGameMode(GameType.SURVIVAL);
                gente[n].setInvulnerable(true);
                var a = arena(n * 6 - 3, 0, 2);
                gente[n].teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 180, 0);
            }
            jugador.setInvulnerable(true);
            var a = arena(0.5, 0, -1);
            jugador.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 180, 0);
            como(jugador, "moonlight santuario invocar");
        }, 160);
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 4"), 0);
        // Recién entonces está Vaelkor, y se puede saltar al final.
        pasos.add(new Paso(vaPor(moonlight.cielo.celestial.UltimaEscena.Acto.ECLIPSE, 30), () -> {}, 0));
        servidor((mundo, jugador) -> orden("moonlight aelyra ataque cierre"), 0);
        camaraEn(arena(4.6, 2.3, -3.4), arena(0, 3, -9.7));
        if (!video) {
            gesto("RESISTENCIA_II", 34);
            servidor((mundo, jugador) -> orden("tick rate 1"), 25);
            foto("cierre");
            servidor((mundo, jugador) -> orden("tick rate 20"), 0);
            return;
        }
        gesto("RESISTENCIA_I", 6);
        servidor((mundo, jugador) -> orden("tick rate 4"), 0);
        toma(false, 54 + 40 + 60 + 90);
        camaraEn(arena(7.4, 2.8, -1.6), arena(-0.4, 2, -5.6));
        servidor((mundo, jugador) -> moonlight.cielo.celestial.Encuentro.actual().jefa().hurt(mundo.damageSources().genericKill(), Float.MAX_VALUE), 0);
        toma(false, 100);
        servidor((mundo, jugador) -> orden("tick rate 20"), 0);
    }

    /** La aelyra.19: la corona con cada casco, las alas y el halo, el trofeo, las gemas del libro y el rey con ella. */
    private void corona() {
        entraConDos("Estrella", "Nube");
        servidor((mundo, jugador) -> {
            var nombres = List.of("Luna", "Sol", "Estrella", "Nube");
            var cascos = List.of(moonlight.cielo.celestial.Reliquias.CASCO.get(), moonlight.cielo.Registro.CASCO_REY.get(), net.minecraft.world.item.Items.AIR, net.minecraft.world.item.Items.DIAMOND_HELMET);
            for (int n = 0; n < 4; n++) {
                var quien = jugador.getServer().getPlayerList().getPlayerByName(nombres.get(n));
                quien.setGameMode(GameType.CREATIVE);
                quien.getInventory().clearContent();
                var a = arena(n * 2.2 - 3.3, 0, 4);
                quien.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 0, 0);
                quien.setYHeadRot(0);
                quien.hasChangedDimension();
                if (n == 0) for (var pieza : List.of(moonlight.cielo.celestial.Reliquias.PECHERA, moonlight.cielo.celestial.Reliquias.PANTALONES, moonlight.cielo.celestial.Reliquias.BOTAS))
                    quien.setItemSlot(pieza.get().getEquipmentSlot(), new net.minecraft.world.item.ItemStack(pieza.get()));
                quien.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(cascos.get(n)));
                viste(quien, moonlight.cielo.celestial.Reliquias.ALAS.get(), moonlight.cielo.celestial.Reliquias.HALO.get(), moonlight.cielo.celestial.Reliquias.CORONA.get());
            }
            var lejos = arena(0, 0, -8);
            jugador.teleportTo(jugador.serverLevel(), lejos.x, lejos.y, lejos.z, 180, 0);
            var base = net.minecraft.core.BlockPos.containing(arena(0, 0, 9));
            jugador.serverLevel().setBlockAndUpdate(base, moonlight.cielo.celestial.Reliquias.TROFEO.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.SOUTH));
        }, 30);
        servidor((mundo, jugador) -> {
            for (var quien : jugador.getServer().getPlayerList().getPlayers()) if (quien != jugador) muestra(quien, jugador);
        }, 0);
        camaraEn(arena(0, 2.2, 9), arena(0, 1.5, 4));
        espera(130);
        foto("corona_frente");
        camaraEn(arena(-6.6, 2.4, 6.2), arena(-1, 1.7, 3.8));
        espera(20);
        foto("corona_lado");
        camaraEn(arena(0.9, 1, 11), arena(0, 0.6, 9));
        espera(20);
        foto("trofeo");
        servidor((mundo, jugador) -> {
            viste(jugador, moonlight.cielo.celestial.Reliquias.ALAS.get(), moonlight.cielo.celestial.Reliquias.HALO.get(), moonlight.cielo.celestial.Reliquias.CORONA.get());
            moonlight.cielo.celestial.Cosmeticos.abrir(jugador);
        }, 40);
        foto("ranuras");
        servidor((mundo, jugador) -> jugador.closeContainer(), 10);
        cliente(() -> juego.setScreen(new moonlight.cielo.cliente.LibroPantalla(16, true, true, 0b0000_0011_0000_0111, 0)), 20);
        libro(Entrada.Seccion.LUGARES, Entrada.OCHO_NOCHES, "libro_tapa_abre");
        cliente(() -> {
            // La tapa se salta con un clic, y después se toca la segunda gema.
            juego.screen.mouseClicked(1, 1, 0);
        }, 5);
        cliente(() -> juego.screen.mouseClicked((juego.screen.width - 296) / 2.0 + 20 + 4 + 27 + 13, (juego.screen.height - 192) / 2.0 + 18 + 16 + 13, 0), 5);
        foto("libro_gemas");
        libro(Entrada.Seccion.HISTORIA, Entrada.NOVENA_NOCHE, "libro_pasa");
        cliente(() -> juego.screen.mouseClicked(1, 1, 0), 5);
        foto("libro_novena");
        cliente(() -> juego.setScreen(null), 5);
        servidor((mundo, jugador) -> {
            for (var quien : jugador.getServer().getPlayerList().getPlayers()) quien.setInvulnerable(true);
            jugador.setGameMode(GameType.SURVIVAL);
            jugador.serverLevel().removeBlock(net.minecraft.core.BlockPos.containing(arena(0, 0, 9)), false);
            como(jugador, "moonlight santuario invocar");
        }, 160);
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 4"), 0);
        pasos.add(new Paso(vaPor(moonlight.cielo.celestial.UltimaEscena.Acto.ECLIPSE, 660), () -> {}, 0));
        // El rey, de frente y a medio salir de la pantalla: lo que se deja de dibujar no se tiene que notar.
        camaraEn(arena(0, 4, 22), arena(0, 4, -4));
        espera(10);
        foto("rey_frente");
        camaraEn(arena(0, 4, 22), arena(16, 4, 4));
        espera(10);
        foto("rey_borde");
    }

    /** Arte 17-20 fuera del libro: los bloques de cada ritual en sus estados, las señales de la pelea, las alas al nadar y los hombros. */
    private void arteVeinte() {
        entraConDos("Estrella", "Nube");
        servidor((mundo, jugador) -> {
            var nivel = jugador.serverLevel();
            var filas = new net.minecraft.world.level.block.state.BlockState[][] {
                {moonlight.cielo.mar.Mar.ALTAR.get().defaultBlockState(), moonlight.cielo.mar.Mar.CRISTAL_ECLIPSE.get().defaultBlockState(),
                    moonlight.cielo.castillo.Castillos.PEDESTAL.get().defaultBlockState(), moonlight.cielo.castillo.Castillos.PEDESTAL.get().defaultBlockState().setValue(moonlight.cielo.castillo.PedestalBloque.LLENO, true),
                    moonlight.cielo.celestial.Celestial.ALTAR.get().defaultBlockState(), moonlight.cielo.celestial.Celestial.ALTAR.get().defaultBlockState().setValue(moonlight.cielo.celestial.AltarCelestialBloque.ABIERTO, true),
                    moonlight.cielo.castillo.Castillos.TRONO.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.SOUTH)},
                {moonlight.cielo.mar.Mar.FAROL.get().defaultBlockState(), moonlight.cielo.mar.Mar.FAROL.get().defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, false),
                    moonlight.cielo.Registro.BLOQUE_LUNAR.get().defaultBlockState(), moonlight.cielo.castillo.Castillos.LADRILLO.get().defaultBlockState(), moonlight.cielo.mar.Mar.LADRILLO.get().defaultBlockState()}};
            for (int f = 0; f < filas.length; f++) for (int n = 0; n < filas[f].length; n++)
                nivel.setBlockAndUpdate(net.minecraft.core.BlockPos.containing(arena(n * 2 - 6, f * 2.01, 6 - f)), filas[f][n]);
            var lejos = arena(0, 0, -8);
            jugador.teleportTo(nivel, lejos.x, lejos.y, lejos.z, 180, 0);
        }, 40);
        camaraEn(arena(0, 3.4, 13.5), arena(0, 1.2, 6));
        espera(40);
        foto("arte_bloques");
        camaraEn(arena(-2, 2.6, 9.6), arena(-3, 0.6, 6));
        espera(20);
        foto("arte_bloques_cerca");
        servidor((mundo, jugador) -> {
            for (var d : net.minecraft.core.BlockPos.betweenClosed(net.minecraft.core.BlockPos.containing(arena(-7, 0, 4)), net.minecraft.core.BlockPos.containing(arena(8, 3, 7)))) jugador.serverLevel().removeBlock(d, false);
            var nombres = List.of("Luna", "Sol", "Estrella", "Nube");
            for (int n = 0; n < 4; n++) {
                var quien = jugador.getServer().getPlayerList().getPlayerByName(nombres.get(n));
                quien.setGameMode(GameType.CREATIVE);
                quien.getInventory().clearContent();
                boolean nada = n >= 2;
                var a = arena(nada ? n * 5 - 13 : n * 2.4 - 1.2, nada ? 1.4 : 0, nada ? 8 : 3);
                quien.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, nada ? 90 : 0, 0);
                quien.setYHeadRot(quien.getYRot());
                quien.hasChangedDimension();
                if (!nada) for (var pieza : List.of(moonlight.cielo.celestial.Reliquias.CASCO, moonlight.cielo.celestial.Reliquias.PECHERA, moonlight.cielo.celestial.Reliquias.PANTALONES, moonlight.cielo.celestial.Reliquias.BOTAS))
                    quien.setItemSlot(pieza.get().getEquipmentSlot(), new net.minecraft.world.item.ItemStack(pieza.get()));
                viste(quien, moonlight.cielo.celestial.Reliquias.ALAS.get(), moonlight.cielo.celestial.Reliquias.HALO.get());
                if (n == 1) {
                    quien.setShiftKeyDown(true);
                    quien.setPose(net.minecraft.world.entity.Pose.CROUCHING);
                }
                if (nada) {
                    quien.setSwimming(true);
                    quien.setPose(net.minecraft.world.entity.Pose.SWIMMING);
                }
                muestra(quien, jugador);
            }
        }, 60);
        camaraEn(arena(-0.6, 3.1, 14.4), arena(-0.6, 1.5, 8));
        for (int n = 0; n < 4; n++) {
            espera(10);
            foto("arte_nado_" + n);
        }
        camaraEn(arena(0, 2.7, 5.6), arena(0, 1.3, 3));
        espera(20);
        foto("arte_hombros");
        camaraEn(arena(0, 2.7, 0.2), arena(0, 1.3, 3));
        espera(20);
        foto("arte_hombros_atras");
        servidor((mundo, jugador) -> {
            for (var quien : jugador.getServer().getPlayerList().getPlayers()) quien.setInvulnerable(true);
            jugador.setGameMode(GameType.SURVIVAL);
            como(jugador, "moonlight santuario invocar");
        }, 160);
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 3"), 30);
        camaraEn(arena(0, 1.7, 26), arena(0, 2.4, 0));
        ataca(LUZ);
        espera(70);
        foto("arte_combate_juicio");
        ataca(ASTROS);
        espera(70);
        foto("arte_combate_orbitas");
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 4"), 0);
        pasos.add(new Paso(vaPor(moonlight.cielo.celestial.UltimaEscena.Acto.ECLIPSE, 30), () -> {}, 0));
        servidor((mundo, jugador) -> orden("moonlight aelyra ataque sellos"), 0);
        pasos.add(new Paso(vaPor(moonlight.cielo.celestial.UltimaEscena.Acto.SELLOS, 40), () -> {}, 0));
        foto("arte_combate_sellos");
        camaraEn(arena(0, 24, 30), arena(0, 0, 0));
        espera(5);
        foto("arte_combate_sellos_alto");
    }

    private net.minecraft.world.entity.monster.Zombie saco;

    /** Aprieta de verdad esa tecla, y un momento después recibe el golpe que le toca. */
    private void defiende(int tecla, boolean vuela, float cuanto) {
        cliente(() -> net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(tecla, 0)), 8);
        servidor((mundo, jugador) -> {
            jugador.invulnerableTime = 0;
            var nivel = jugador.serverLevel();
            var flecha = new net.minecraft.world.entity.projectile.Arrow(nivel, saco, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
            jugador.hurt(vuela ? nivel.damageSources().arrow(flecha, saco) : nivel.damageSources().mobAttack(saco), cuanto);
        }, 0);
    }

    private void abreSeisAlas(net.minecraft.world.item.Item mano) {
        servidor((mundo, jugador) -> {
            jugador.getInventory().selected = 0;
            jugador.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(mano));
            jugador.setHealth(100);
            como(jugador, "moonlight santuario juramento");
        }, 10);
        for (int n = 0; n < 3; n++) {
            defiende(n % 2 == 0 ? 90 : 88, n % 2 == 0, 8);
            espera(68);
        }
        defiende(86, false, 12);
        servidor((mundo, jugador) -> alasDesde = jugador.level().getGameTime(), 0);
    }

    private volatile long alasDesde;

    /** Hasta ese tick desde que se abrieron las alas. */
    private void vaPorAlas(int tick) {
        pasos.add(new Paso(() -> juego.level.getGameTime() - alasDesde >= tick, () -> {}, 0));
    }

    /** Eternal Eclipse de verdad: el reflejo del estanque, las seis alas, la deuda, la flecha y la tregua, con las teclas del juego. */
    /** La cámara delante de quien juega, dondequiera que haya quedado después de los golpes. */
    private void frenteAQuienJuega(double lejos) {
        servidor((mundo, jugador) -> {
            var a = arena(0, 0, 4);
            jugador.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 0, 0);
        }, 3);
        camaraEn(arena(-0.9, 1.75, 4 + lejos), arena(0.1, 1.35, 4));
    }

    /** El último pliego del libro: se llega pasando hojas, no se adelanta a nadie que no lo tenga, y con menos movimiento aparece de una vez. */
    private void ultimoPliego() {
        for (boolean suyo : new boolean[] {false, true}) {
            cliente(() -> {
                juego.setScreen(new moonlight.cielo.cliente.LibroPantalla(16, true, true, 0, suyo ? 4 : 0));
                ((moonlight.cielo.cliente.LibroPantalla) juego.screen).ir(Entrada.Seccion.HISTORIA, Entrada.NOVENA_NOCHE);
            }, 45);
            for (int n = 0; n < 6; n++) cliente(() -> juego.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT, 0, 0), 24);
            cliente(() -> {
                if (((moonlight.cielo.cliente.LibroPantalla) juego.screen).conUltimoPliego() != suyo) throw new AssertionError("el último pliego no corresponde");
            }, 30);
            foto(suyo ? "libro_juramento" : "libro_sin_juramento");
        }
        cliente(() -> juego.setScreen(null), 5);
        cliente(() -> juego.options.screenEffectScale().set(0.0), 2);
        cliente(() -> {
            juego.setScreen(new moonlight.cielo.cliente.LibroPantalla(16, true, true, 0, 4));
            ((moonlight.cielo.cliente.LibroPantalla) juego.screen).ir(Entrada.Seccion.HISTORIA, Entrada.NOVENA_NOCHE);
        }, 45);
        for (int n = 0; n < 6; n++) cliente(() -> juego.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT, 0, 0), 3);
        foto("libro_juramento_quieto");
        // En inglés, en las demás escalas, y con un nombre de dieciséis letras anchas.
        cliente(() -> {
            juego.getLanguageManager().setSelected("en_us");
            juego.reloadResourcePacks();
        }, 10);
        pasos.add(new Paso(() -> juego.getOverlay() == null, () -> {
            try {
                var nombre = com.mojang.authlib.GameProfile.class.getDeclaredField("name");
                nombre.setAccessible(true);
                nombre.set(juego.player.getGameProfile(), "WWWWMMMMWWWWMMMM");
            } catch (ReflectiveOperationException | RuntimeException problema) {
                System.out.println("PLIEGO sin nombre largo: " + problema);
            }
        }, 5));
        for (int escala : new int[] {1, 3}) {
            cliente(() -> {
                juego.options.guiScale().set(escala);
                juego.resizeDisplay();
            }, 10);
            foto("libro_juramento_ingles_" + escala);
        }
        cliente(() -> {
            juego.setScreen(null);
            juego.options.guiScale().set(2);
            juego.resizeDisplay();
            juego.options.screenEffectScale().set(1.0);
            juego.getLanguageManager().setSelected("es_es");
            juego.reloadResourcePacks();
        }, 10);
        pasos.add(new Paso(() -> juego.getOverlay() == null, () -> {}, 10));
    }

    private void mideAlas(String cuales) {
        cliente(() -> juego.options.framerateLimit().set(260), 0);
        servidor((mundo, jugador) -> jugador.getServer().tickRateManager().setFrozen(true), 20);
        cronometro(cuales);
        cliente(() -> juego.options.framerateLimit().set(30), 0);
    }

    // ------------------------------------------------------------- los dominios de los soberanos y las criaturas, en la aelyra.23

    /** De cada bloque adornado que esté cargado: qué caras cambian, y que ninguna se agregue ni se repita. */
    private final int[] alturas = {0, 80};

    private void enAlturas(int desde, int hasta) {
        cliente(() -> {
            alturas[0] = desde;
            alturas[1] = hasta;
        }, 0);
    }

    private int adornadas(String cuando) {
        var azar = net.minecraft.util.RandomSource.create(1);
        int bloques = 0, caras = 0, cargados = 0;
        for (long uno : moonlight.cielo.cliente.dominio.Acabados.donde()) {
            var donde = BlockPos.of(uno);
            // Cerca de una catedral puede haber ruinas: cada una se cuenta por su altura.
            if (!juego.level.hasChunkAt(donde) || donde.getY() < alturas[0] || donde.getY() > alturas[1]) continue;
            cargados++;
            var estado = juego.level.getBlockState(donde);
            var modelo = juego.getBlockRenderer().getBlockModel(estado);
            var datos = modelo.getModelData(juego.level, donde, estado, net.neoforged.neoforge.client.model.data.ModelData.EMPTY);
            int suyas = 0;
            for (var tipo : modelo.getRenderTypes(estado, azar, datos)) for (int n = 0; n <= 6; n++) {
                var lado = n == 6 ? null : Direction.from3DDataValue(n);
                // Algunas piedras eligen su dibujo al azar: con la misma semilla las dos veces.
                azar.setSeed(42);
                var antes = modelo.getQuads(estado, lado, azar, net.neoforged.neoforge.client.model.data.ModelData.EMPTY, tipo);
                azar.setSeed(42);
                var ahora = modelo.getQuads(estado, lado, azar, datos, tipo);
                if (antes.isEmpty() != ahora.isEmpty()) throw new AssertionError("se agregó o se quitó una cara en " + donde + " " + lado);
                if (antes.isEmpty() || antes.getFirst() == ahora.getFirst()) continue;
                suyas++;
                if (!ahora.getFirst().getSprite().contents().name().getPath().startsWith("block/p5/")) throw new AssertionError("otra textura en " + donde);
                if (lado != null && ahora.stream().noneMatch(q -> q.getDirection() == lado)) throw new AssertionError("mira a otro lado en " + donde + " " + lado);
            }
            if (suyas > 0) bloques++;
            caras += suyas;
        }
        System.out.println("DOMINIOS " + cuando + ": conocidos " + moonlight.cielo.cliente.dominio.Acabados.cuantos() + ", cargados " + cargados + ", adornados " + bloques + ", caras " + caras);
        return caras;
    }

    private void cuenta(String cuando, int caras) {
        cliente(() -> {
            int hay = adornadas(cuando);
            if (hay != caras) throw new AssertionError(cuando + ": " + hay + " caras y debían ser " + caras);
        }, 0);
    }

    private void cambiaEnCastillo(int x, int y, int z, net.minecraft.world.level.block.state.BlockState por) {
        servidor((mundo, jugador) -> jugador.serverLevel().setBlockAndUpdate(castillo.lugar(x, y, z), por), 12);
    }

    /** Con y sin acabados en la misma partida, alternando: así la diferencia entre una corrida y otra no cuenta. */
    private void acabadosAlternados() {
        cliente(() -> {
            juego.options.hideGui = true;
            juego.options.framerateLimit().set(260);
        }, 2);
        servidor((mundo, jugador) -> {
            jugador.setGameMode(GameType.SPECTATOR);
            castillo = Castillos.cercano(mundo.getServer().getLevel(Mar.LLAVE), Islas.ALTAR);
            orden("gamerule doMobSpawning false");
        }, 20);
        enCastillo(0, 3, 12, 0, 6, 64, 900, "acabados_nave");
        alterna("catedral");
        servidor((mundo, jugador) -> {
            orden("moonlight santuario construir");
            como(jugador, "moonlight santuario abrir");
        }, 20);
        pasos.add(new Paso(() -> santuarioEn(moonlight.cielo.celestial.MemoriaCelestial.Estado.ABIERTO), () -> {}, 10));
        servidor((mundo, jugador) -> {
            var a = arena(0, 14, 26);
            jugador.teleportTo(moonlight.cielo.celestial.Santuario.mundo(jugador.getServer()), a.x, a.y, a.z, 180, -4);
        }, 500);
        alterna("santuario");
    }

    private void alterna(String nombre) {
        for (int n = 0; n < 12; n++) {
            boolean sin = n % 4 == 1 || n % 4 == 2;
            cliente(() -> moonlight.cielo.cliente.dominio.Acabados.apagar(sin), 20);
            pasos.add(new Paso(() -> juego.levelRenderer.countRenderedSections() > 40 && juego.levelRenderer.hasRenderedAllSections(), () -> {}, 40));
            congelaYmide(nombre + (sin ? "_sin" : "_con"));
        }
    }

    /** Una foto de cada dominio y de las criaturas, para mirarlas con Sodium, Iris y cada paquete de shaders. */
    private void dominiosFotos() {
        cliente(() -> juego.options.hideGui = true, 2);
        servidor((mundo, jugador) -> {
            jugador.setGameMode(GameType.SPECTATOR);
            castillo = Castillos.cercano(mundo.getServer().getLevel(Mar.LLAVE), Islas.ALTAR);
        }, 20);
        enCastillo(-1, 3, 27, 6, 4, 22, 700, "p5_coro");
        cuenta("catedral", 58);
        var altar = new BlockPos[1];
        servidor((mundo, jugador) -> altar[0] = moonlight.cielo.celestial.Ruinas.altarCercano(jugador.getServer().getLevel(Mar.LLAVE), BlockPos.ZERO), 5);
        enRuinas(altar, 2, 2, 4, 160, -12);
        espera(300);
        foto("p5_ruinas");
        servidor((mundo, jugador) -> {
            orden("moonlight santuario construir");
            como(jugador, "moonlight santuario abrir");
        }, 20);
        pasos.add(new Paso(() -> santuarioEn(moonlight.cielo.celestial.MemoriaCelestial.Estado.ABIERTO), () -> {}, 10));
        servidor((mundo, jugador) -> {
            var a = arena(24, 22.5, -20);
            jugador.teleportTo(moonlight.cielo.celestial.Santuario.mundo(jugador.getServer()), a.x, a.y, a.z, 211, 0);
        }, 400);
        foto("p5_santuario");
        servidor((mundo, jugador) -> {
            var a = Vec3.atBottomCenterOf(base);
            jugador.teleportTo(jugador.getServer().overworld(), a.x, a.y, a.z, 0, 0);
        }, 200);
        reparto();
        mirar(0, 0, 0, 0, 8);
        foto("p5_criaturas");
    }

    private static net.minecraft.world.level.block.Block delMod(String cual) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(moonlight.cielo.MoonLightCielo.id(cual));
    }

    private static net.minecraft.world.item.ItemStack con(moonlight.cielo.logica.dominio.Acabado cual) {
        var pila = new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(cual.bloque)), 8);
        pila.set(moonlight.cielo.Marcas.LLEVA.get(), cual);
        return pila;
    }

    private static net.minecraft.world.item.ItemStack glifo(int gema) {
        var pila = new net.minecraft.world.item.ItemStack(delMod("glifo_lunar"));
        pila.set(net.minecraft.core.component.DataComponents.BLOCK_STATE, new net.minecraft.world.item.component.BlockItemStateProperties(java.util.Map.of("gema", String.valueOf(gema))));
        return pila;
    }

    /** Lo pone como cualquiera, mirando hacia ahí. */
    private static void pone(ServerPlayer quien, net.minecraft.world.item.ItemStack pila, BlockPos donde, float giro) {
        quien.setYRot(giro);
        quien.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pila.copy());
        quien.gameMode.useItemOn(quien, quien.level(), quien.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND,
            new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(donde.below()).add(0, 0.5, 0), Direction.UP, donde.below(), false));
    }

    private void construidos(String cuando, int cuantos) {
        cliente(() -> {
            int hay = moonlight.cielo.cliente.dominio.Construidos.cuantos();
            System.out.println("CONSTRUIDOS " + cuando + ": " + hay + ", por rehacer " + moonlight.cielo.cliente.dominio.DibujoTronos.porRehacer());
            if (hay != cuantos) throw new AssertionError(cuando + " debían ser " + cuantos + " y son " + hay);
        }, 0);
    }

    /** Lo de la aelyra.25 en el juego: acabados puestos afuera, glifos, telescopio, vestigios y recolección. */
    private void puestosAfuera() {
        cliente(() -> juego.options.hideGui = true, 2);
        servidor((mundo, jugador) -> {
            jugador.setGameMode(GameType.CREATIVE);
            jugador.getInventory().clearContent();
            orden("gamerule doMobSpawning false");
            orden("gamerule doDaylightCycle false");
            orden("time set 6000");
            for (int x = -9; x <= 9; x++) for (int z = -3; z <= 12; z++) {
                mundo.setBlockAndUpdate(base.offset(x, -1, z), Mar.LADRILLO.get().defaultBlockState());
                for (int y = 0; y < 5; y++) mundo.setBlockAndUpdate(base.offset(x, y, z), Blocks.AIR.defaultBlockState());
            }
        }, 20);
        servidor((mundo, jugador) -> {
            // Una fila marcada y otra igual sin marcar. Detrás, las cuatro orientaciones de una.
            int n = 0;
            for (var cual : moonlight.cielo.logica.dominio.Acabado.values()) {
                pone(jugador, con(cual), base.offset(n - 3, 0, 5), 0);
                var comun = con(cual);
                comun.remove(moonlight.cielo.Marcas.LLEVA.get());
                pone(jugador, comun, base.offset(n - 3, 0, 8), 0);
                n++;
            }
            for (int g = 0; g < 4; g++) {
                pone(jugador, con(moonlight.cielo.logica.dominio.Acabado.NACAR), base.offset(-8, 0, 3 + g * 2), g * 90);
                mundo.setBlockAndUpdate(base.offset(8, 0, 3 + g * 2), Registro.TELESCOPIO.get().defaultBlockState().rotate(net.minecraft.world.level.block.Rotation.values()[g]));
            }
            for (int g = 0; g < 16; g++) pone(jugador, glifo(g), base.offset(g % 8 - 4, 0, 1 + g / 8), 0);
            jugador.getInventory().clearContent();
            for (var cual : moonlight.cielo.logica.dominio.Acabado.values()) jugador.getInventory().setItem(cual.ordinal(), con(cual));
            jugador.getInventory().setItem(8, new net.minecraft.world.item.ItemStack(Registro.TELESCOPIO.get()));
            for (int g = 0; g < 16; g++) jugador.getInventory().setItem(9 + g, glifo(g));
            int c = 0;
            for (var cual : moonlight.cielo.logica.dominio.Acabado.values()) {
                var comun = con(cual);
                comun.remove(moonlight.cielo.Marcas.LLEVA.get());
                jugador.getInventory().setItem(27 + c++, comun);
            }
        }, 40);
        construidos("recién puestos", 11);
    }

    private void veinticinco() {
        puestosAfuera();
        mirar(0, 3, -2, 0, 28);
        foto("a25_puestos");
        mirar(6, 1, 0, -20, 14);
        foto("a25_telescopios");
        servidor((mundo, jugador) -> jugador.setGameMode(GameType.SURVIVAL), 10);
        cliente(() -> {
            juego.options.hideGui = false;
            juego.getToasts().clear();
            juego.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(juego.player));
        }, 20);
        foto("a25_inventario");
        cliente(() -> {
            juego.setScreen(null);
            juego.options.hideGui = true;
        }, 5);
        servidor((mundo, jugador) -> {
            jugador.setGameMode(GameType.CREATIVE);
            orden("time set 16000");
        }, 20);
        // De noche, el telescopio se usa con la mano y abre el cielo.
        mirar(6, 0, 3, -90, 25);
        foto("a25_telescopio_noche");
        cliente(() -> juego.gameMode.useItemOn(juego.player, InteractionHand.MAIN_HAND, new BlockHitResult(
            Vec3.atCenterOf(base.offset(8, 0, 3)), Direction.WEST, base.offset(8, 0, 3), false)), 40);
        cliente(() -> {
            System.out.println("TELESCOPIO abre " + juego.screen);
            if (juego.screen == null) throw new AssertionError("el telescopio no abrió nada");
        }, 0);
        foto("a25_telescopio_abierto");
        cliente(() -> juego.setScreen(null), 5);
        servidor((mundo, jugador) -> orden("time set 6000"), 10);
        // Uno se cambia por otra cosa, y otro lo empuja un pistón.
        servidor((mundo, jugador) -> {
            mundo.setBlockAndUpdate(base.offset(-3, 0, 5), Blocks.STONE.defaultBlockState());
            mundo.setBlockAndUpdate(base.offset(-1, 0, 4), Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.DirectionalBlock.FACING, Direction.SOUTH));
            mundo.setBlockAndUpdate(base.offset(-1, 1, 4), Blocks.REDSTONE_BLOCK.defaultBlockState());
        }, 20);
        construidos("tras cambiar uno y empujar otro", 10);
        cliente(() -> juego.reloadResourcePacks(), 10);
        pasos.add(new Paso(() -> juego.getOverlay() == null, () -> {}, 60));
        construidos("tras recargar los recursos", 10);
        mirar(0, 3, -2, 0, 28);
        foto("a25_cambiados");
        vestigios(List.of("campamento", "jardin", "observatorio", "puesto", "templo"));
        servidor((mundo, jugador) -> {
            var a = Vec3.atBottomCenterOf(base);
            jugador.teleportTo(jugador.getServer().overworld(), a.x, a.y + 3, a.z - 2, 0, 28);
        }, 300);
        construidos("al volver de otra dimensión", 10);
        recoleccion();
    }

    /** Como salen solos. */
    private void vestigios(List<String> familias) {
        servidor((mundo, jugador) -> jugador.setGameMode(GameType.SPECTATOR), 5);
        for (var familia : familias) {
            servidor((mundo, jugador) -> {
                var mar = mundo.getServer().getLevel(Mar.LLAVE);
                var cual = mar.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE_SET).get(moonlight.cielo.MoonLightCielo.id("vestigios"));
                for (int r = 0; r < 260; r++) for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                    if (Math.max(Math.abs(x), Math.abs(z)) != r || !cual.placement().isStructureChunk(mar.getChunkSource().getGeneratorState(), x, z)) continue;
                    var plan = moonlight.cielo.mar.Vestigios.planear(mar.getSeed(), mar.getChunkSource().randomState(), new net.minecraft.world.level.ChunkPos(x, z));
                    if (plan.destino() != moonlight.cielo.mar.Vestigios.Destino.SALE || !plan.eleccion().ruta().contains(familia)) continue;
                    double lado = plan.eleccion().ancho(), medio = lado / 2, lejos = medio + lado * 0.75 + 3;
                    var hacia = Vec3.atLowerCornerOf(plan.esquina()).add(medio, plan.eleccion().altura() * 0.4, medio);
                    var ojo = hacia.add(lejos * 0.8, plan.eleccion().altura() * 0.35 + 2, -lejos);
                    var d = hacia.subtract(ojo);
                    jugador.teleportTo(mar, ojo.x, ojo.y, ojo.z, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
                    System.out.println("VESTIGIO " + plan);
                    return;
                }
                throw new AssertionError("no hay " + familia);
            }, 500);
            foto("a25_" + familia);
        }
    }

    /** La gana sin ayuda, y saca un bloque con su propia mano. */
    private void recoleccion() {
        servidor((mundo, jugador) -> {
            jugador.setGameMode(GameType.SURVIVAL);
            jugador.setInvulnerable(true);
            jugador.getInventory().clearContent();
            orden("moonlight santuario construir");
            como(jugador, "moonlight santuario abrir");
        }, 20);
        pasos.add(new Paso(() -> santuarioEn(moonlight.cielo.celestial.MemoriaCelestial.Estado.ABIERTO), () -> {}, 10));
        servidor((mundo, jugador) -> como(jugador, "moonlight santuario entrar"), 100);
        servidor((mundo, jugador) -> como(jugador, "moonlight santuario invocar"), 160);
        servidor((mundo, jugador) -> moonlight.cielo.celestial.Encuentro.actual().jefa().hurt(jugador.damageSources().genericKill(), Float.MAX_VALUE), 40);
        servidor((mundo, jugador) -> {
            jugador.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_PICKAXE));
            jugador.getInventory().selected = 0;
            var a = arena(20, 0, 5);
            jugador.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 90, 60);
        }, 20);
        cliente(() -> {
            juego.options.hideGui = false;
            juego.player.getInventory().selected = 0;
            juego.options.keyAttack.setDown(true);
        }, 60);
        foto("a25_recoleccion");
        cliente(() -> {
            juego.options.keyAttack.setDown(false);
            int sacados = moonlight.cielo.celestial.Recoleccion.sacados(juego.getSingleplayerServer());
            System.out.println("RECOLECCION con la mano: " + sacados + ", quedan " + moonlight.cielo.celestial.Recoleccion.queda(juego.getSingleplayerServer()));
            if (sacados == 0) throw new AssertionError("el juego no sacó ninguno");
        }, 5);
        cliente(() -> System.out.println("AELYRA25 completo"), 0);
    }

    /** Los dos tronos encendidos, para mirarlos con cada paquete de shaders. */
    private void tronosFotos() {
        cliente(() -> juego.options.hideGui = true, 2);
        servidor((mundo, jugador) -> {
            jugador.setGameMode(GameType.SPECTATOR);
            castillo = Castillos.cercano(mundo.getServer().getLevel(Mar.LLAVE), Islas.ALTAR);
        }, 20);
        enCastillo(2, 5, 52, 0, 7, 63, 700, "tronos_v_reposo");
        aLaVista("en el palacio", 1);
        servidor((mundo, jugador) -> moonlight.cielo.Tronos.poner(jugador.serverLevel(), castillo.lugar(0, 3, 63), moonlight.cielo.Tronos.Estado.DESPIERTA), 60);
        foto("tronos_v_encendido");
        servidor((mundo, jugador) -> {
            var mar = jugador.serverLevel();
            var trono = castillo.lugar(0, 3, 63);
            moonlight.cielo.Tronos.poner(mar, trono, moonlight.cielo.Tronos.Estado.CALMA);
            mar.setBlockAndUpdate(trono, mar.getBlockState(trono).setValue(moonlight.cielo.castillo.TronoBloque.VENCIDO, true));
        }, 100);
        foto("tronos_v_llama");
        servidor((mundo, jugador) -> {
            orden("moonlight santuario construir");
            como(jugador, "moonlight santuario abrir");
        }, 20);
        pasos.add(new Paso(() -> santuarioEn(moonlight.cielo.celestial.MemoriaCelestial.Estado.ABIERTO), () -> {}, 10));
        servidor((mundo, jugador) -> {
            var a = arena(3, 4.4, -30);
            mira(jugador, a, arena(0, 7.5, -45));
        }, 400);
        aLaVista("en el santuario", 1);
        foto("tronos_a_reposo");
    }

    /** Los tronos aprobados: reposo, despertar y llama, con lo que pueda haber construido la gente. */
    private void tronos() {
        var donde = new BlockPos[1];
        cliente(() -> juego.options.hideGui = true, 2);
        servidor((mundo, jugador) -> {
            jugador.setGameMode(GameType.SPECTATOR);
            var mar = mundo.getServer().getLevel(Mar.LLAVE);
            castillo = Castillos.cercano(mar, Islas.ALTAR);
            donde[0] = castillo.lugar(0, 3, 63);
            System.out.println("CASTILLO " + castillo.lugar(0, 0, 0) + " con " + castillo.vueltas() + " vueltas");
        }, 20);
        enCastillo(2, 5, 52, 0, 7, 63, 600, "tronos_v_reposo");
        aLaVista("en el palacio", 1);
        // Uno puesto por alguien no cambia, y si alguien construyó donde va el modelo se ve el de antes.
        servidor((mundo, jugador) -> jugador.serverLevel().setBlockAndUpdate(castillo.lugar(7, 3, 61), Castillos.TRONO.get().defaultBlockState()), 30);
        aLaVista("con otro al lado", 1);
        cambiaEnCastillo(2, 6, 64, Blocks.STONE.defaultBlockState());
        espera(30);
        aLaVista("con algo construido", 0);
        foto("tronos_v_construido");
        cambiaEnCastillo(2, 6, 64, Blocks.AIR.defaultBlockState());
        servidor((mundo, jugador) -> jugador.serverLevel().setBlockAndUpdate(castillo.lugar(7, 3, 61), Blocks.AIR.defaultBlockState()), 30);
        aLaVista("como estaba", 1);
        servidor((mundo, jugador) -> {
            var mar = jugador.serverLevel();
            mar.getEntitiesOfClass(moonlight.cielo.castillo.MoonKnight.class, jugador.getBoundingBox().inflate(80)).forEach(moonlight.cielo.castillo.MoonKnight::discard);
            jugador.setGameMode(GameType.CREATIVE);
            jugador.setInvulnerable(true);
            mar.getBlockState(donde[0]).useWithoutItem(mar, jugador, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(donde[0]), net.minecraft.core.Direction.UP, donde[0], false));
            orden("tick rate 5");
        }, 0);
        pasos.add(new Paso(() -> moonlight.cielo.cliente.dominio.DibujoTronos.despierta(donde[0]) >= 24, () -> {
            if (rey() != null) throw new AssertionError("el rey apareció antes de tiempo");
        }, 0));
        foto("tronos_v_despierta");
        pasos.add(new Paso(() -> moonlight.cielo.cliente.dominio.DibujoTronos.despierta(donde[0]) >= 52, () -> {
            if (rey() != null) throw new AssertionError("el rey apareció antes de tiempo");
        }, 0));
        foto("tronos_v_encendido");
        servidor((mundo, jugador) -> orden("tick rate 20"), 0);
        pasos.add(new Paso(() -> rey() != null, () -> {
            if (moonlight.cielo.cliente.dominio.DibujoTronos.despierta(donde[0]) >= 0) System.out.println("TRONOS el aviso de que terminó llega después del rey");
        }, 60));
        servidor((mundo, jugador) -> jugador.serverLevel().getEntitiesOfClass(moonlight.cielo.castillo.MoonKing.class, jugador.getBoundingBox().inflate(60)).forEach(rey -> rey.hurt(jugador.damageSources().genericKill(), Float.MAX_VALUE)), 160);
        arde("tras vencerlo", donde, true);
        foto("tronos_v_llama");
        // Más allá del costado, por si queda algo flotando o metido en el muro.
        enCastillo(9, 6, 58, 0, 6, 63, 40, "tronos_v_costado");
        // --- el de Aelyra
        servidor((mundo, jugador) -> {
            donde[0] = moonlight.cielo.celestial.Santuario.TRONO;
            jugador.setGameMode(GameType.SURVIVAL);
            orden("moonlight santuario construir");
            como(jugador, "moonlight santuario abrir");
        }, 20);
        pasos.add(new Paso(() -> santuarioEn(moonlight.cielo.celestial.MemoriaCelestial.Estado.ABIERTO), () -> {}, 10));
        servidor((mundo, jugador) -> como(jugador, "moonlight santuario entrar"), 200);
        camaraEn(arena(3, 6, -30), arena(0, 7.5, -45));
        espera(100);
        aLaVista("en el santuario", 1);
        arde("sin haberla vencido", donde, false);
        foto("tronos_a_reposo");
        servidor((mundo, jugador) -> {
            como(jugador, "moonlight santuario invocar");
            orden("tick rate 5");
        }, 0);
        pasos.add(new Paso(() -> moonlight.cielo.cliente.dominio.DibujoTronos.despierta(donde[0]) >= 52, () -> {
            if (aelyra() != null) throw new AssertionError("Aelyra apareció antes de tiempo");
        }, 0));
        foto("tronos_a_encendido");
        servidor((mundo, jugador) -> orden("tick rate 20"), 0);
        pasos.add(new Paso(() -> aelyra() != null, () -> {}, 100));
        camaraEn(arena(0, 12, -12), arena(0, 8, -45));
        espera(20);
        foto("tronos_a_loto");
        servidor((mundo, jugador) -> moonlight.cielo.celestial.Encuentro.actual().jefa().hurt(jugador.damageSources().genericKill(), Float.MAX_VALUE), 200);
        camaraEn(arena(3, 6, -30), arena(0, 7.5, -45));
        espera(60);
        arde("tras vencerla", donde, true);
        foto("tronos_a_llama");
        relatosDelLibro();
        cliente(() -> System.out.println("TRONOS completo"), 0);
    }

    private void aLaVista(String cuando, int cuantos) {
        cliente(() -> {
            int hay = moonlight.cielo.cliente.dominio.DibujoTronos.cuantos();
            System.out.println("TRONOS " + cuando + ": " + hay + ", por rehacer " + moonlight.cielo.cliente.dominio.DibujoTronos.porRehacer());
            if (hay != cuantos) throw new AssertionError(cuando + " debían verse " + cuantos + " tronos y se ven " + hay);
        }, 0);
    }

    private void arde(String cuando, BlockPos[] donde, boolean si) {
        cliente(() -> {
            if (moonlight.cielo.cliente.dominio.DibujoTronos.arde(donde[0]) != si) throw new AssertionError(cuando + " la llama debía estar " + si);
        }, 0);
    }

    /** Las ocho combinaciones de relatos: cada una agrega sus pliegos y ninguno más, y se puede pasar por todos. */
    private void relatosDelLibro() {
        int[] base = new int[1];
        for (int relatos = 0; relatos < 8; relatos++) {
            int cuales = relatos;
            cliente(() -> {
                var libro = new moonlight.cielo.cliente.LibroPantalla(16, true, true, 0, cuales);
                juego.setScreen(libro);
                libro.ir(Entrada.Seccion.HISTORIA, Entrada.NOVENA_NOCHE);
                int hay = libro.pliegos(Entrada.NOVENA_NOCHE);
                if (cuales == 0) base[0] = hay;
                if (hay != base[0] + Integer.bitCount(cuales) || libro.conUltimoPliego() != ((cuales & 4) != 0)) throw new AssertionError("con los relatos " + cuales + " hay " + hay + " pliegos");
            }, 30);
            for (int n = 0; n < 7; n++) {
                cliente(() -> juego.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT, 0, 0), relatos == 3 ? 30 : 12);
                // Los dos relatos, y cómo quedan juntos.
                if (relatos == 3 && n < 3) foto("tronos_libro_" + n);
            }
            for (int n = 0; n < 7; n++) cliente(() -> juego.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT, 0, 0), 6);
        }
        cliente(() -> {
            // Sin haberla vencido no se abre ninguno, diga lo que diga el paquete.
            var libro = new moonlight.cielo.cliente.LibroPantalla(16, true, false, 0, 7);
            if (libro.conUltimoPliego()) throw new AssertionError("se adelantó el final");
            System.out.println("TRONOS libro: ocho combinaciones sobre " + base[0] + " pliegos");
            juego.setScreen(null);
        }, 5);
    }

    /** Los acabados de las estructuras: que estén donde deben, y solo ahí. */
    private void dominios() {
        cliente(() -> juego.options.hideGui = true, 2);
        cuenta("en el mundo de siempre", 0);
        servidor((mundo, jugador) -> {
            jugador.setGameMode(GameType.SPECTATOR);
            castillo = Castillos.cercano(mundo.getServer().getLevel(Mar.LLAVE), Islas.ALTAR);
            System.out.println("CASTILLO " + castillo.lugar(0, 0, 0));
        }, 20);
        enCastillo(-1, 3, 27, 6, 4.0, 22, 500, "p5_coro");
        cuenta("catedral", 58);
        enCastillo(0, 4, 57, 0, 4, 66, 80, "p5_trono");
        enCastillo(0, 3, 12, 0, 6, 64, 80, "p5_nave");
        // Lo que haga la gente: sacar un pendón, cambiarlo por otra lana, poner uno igual al lado y quitar media aguja.
        cambiaEnCastillo(6, 4, 24, Blocks.AIR.defaultBlockState());
        cuenta("sin un pendón", 54);
        cambiaEnCastillo(6, 4, 24, Blocks.RED_WOOL.defaultBlockState());
        cuenta("con lana roja", 54);
        cambiaEnCastillo(5, 4, 24, Blocks.BLUE_WOOL.defaultBlockState());
        cuenta("con lana azul fuera de lugar", 54);
        cambiaEnCastillo(5, 4, 24, Blocks.AIR.defaultBlockState());
        cambiaEnCastillo(2, 4, 65, Blocks.STONE.defaultBlockState());
        // Cuatro del pendón, que sigue cambiado, y las dos mitades de esa aguja.
        cuenta("sin media aguja", 52);
        cambiaEnCastillo(6, 4, 24, Blocks.BLUE_WOOL.defaultBlockState());
        cambiaEnCastillo(2, 4, 65, Castillos.OBSIDIANA_REAL.get().defaultBlockState());
        cuenta("como estaba", 58);
        // Recargar los recursos rehace los modelos y las mallas.
        cliente(() -> juego.reloadResourcePacks(), 10);
        pasos.add(new Paso(() -> juego.getOverlay() == null, () -> {}, 60));
        cuenta("después de recargar", 58);
        // Lejos, para que se descargue todo, y de vuelta.
        servidor((mundo, jugador) -> jugador.teleportTo(jugador.serverLevel(), 9000, 120, 9000, 0, 0), 200);
        cliente(() -> {
            if (adornadas("lejos") != 0) throw new AssertionError("no hay nada que adornar aquí");
        }, 0);
        enCastillo(-1, 3, 27, 6, 4.0, 22, 300, "p5_coro_vuelta");
        cuenta("de vuelta", 58);
        // Las ruinas.
        var altar = new BlockPos[1];
        servidor((mundo, jugador) -> altar[0] = moonlight.cielo.celestial.Ruinas.altarCercano(jugador.getServer().getLevel(Mar.LLAVE), BlockPos.ZERO), 5);
        enRuinas(altar, 2, 2, 4, 160, -12);
        espera(300);
        foto("p5_ruinas");
        enAlturas(84, 110);
        cuenta("ruinas", 96);
        enRuinas(altar, -5, 6, -15, -30, 10);
        foto("p5_ruinas_dorso");
        // El santuario.
        servidor((mundo, jugador) -> {
            orden("moonlight santuario construir");
            como(jugador, "moonlight santuario abrir");
        }, 20);
        pasos.add(new Paso(() -> santuarioEn(moonlight.cielo.celestial.MemoriaCelestial.Estado.ABIERTO), () -> {}, 10));
        servidor((mundo, jugador) -> {
            var a = arena(24, 22.5, -20);
            jugador.teleportTo(moonlight.cielo.celestial.Santuario.mundo(jugador.getServer()), a.x, a.y, a.z, 211, 0);
        }, 300);
        foto("p5_santuario");
        enAlturas(0, 300);
        cuenta("santuario", 392);
        servidor((mundo, jugador) -> {
            var a = arena(0, 14, 26);
            jugador.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 180, -4);
        }, 60);
        foto("p5_santuario_lejos");
        // Y de vuelta en casa no queda nada.
        servidor((mundo, jugador) -> {
            var a = Vec3.atBottomCenterOf(base);
            jugador.teleportTo(jugador.getServer().overworld(), a.x, a.y, a.z, 0, 0);
        }, 200);
        cuenta("de vuelta en el mundo de siempre", 0);
        criaturas();
        cliente(() -> System.out.println("DOMINIOS completo"), 0);
    }

    private ZorroLunar deZorro(ServerLevel mundo, double x, double z, float giro, boolean sentado) {
        var zorro = poner(mundo, Criaturas.ZORRO.get(), x, 0, z, giro);
        zorro.setNoAi(true);
        if (sentado) zorro.setInSittingPose(true);
        return zorro;
    }

    private final ZorroLunar[] sienta = new ZorroLunar[1];

    private void reparto() {
        servidor((mundo, jugador) -> {
            jugador.setGameMode(GameType.CREATIVE);
            jugador.getInventory().clearContent();
            orden("gamerule doMobSpawning false");
            orden("gamerule doDaylightCycle false");
            orden("time set 14000");
            for (int x = -7; x <= 7; x++) for (int z = -2; z <= 9; z++) mundo.setBlockAndUpdate(base.offset(x, -1, z), Mar.LADRILLO.get().defaultBlockState());
            for (int n = -4; n <= 4; n += 2) mundo.setBlockAndUpdate(base.offset(n, -1, 1), Blocks.SEA_LANTERN.defaultBlockState());
            for (var otra : new double[][] {{-2.2, 0.9, 4, 160}, {-4.6, 1.5, 6, 200}}) poner(mundo, Criaturas.MEDUSA.get(), otra[0], otra[1], otra[2], (float) otra[3]).setNoAi(true);
            deZorro(mundo, -0.4, 3.2, 130, false);
            deZorro(mundo, 1.1, 3.4, 205, true);
            deZorro(mundo, 0.3, 2.3, 150, false).setBaby(true);
            sienta[0] = deZorro(mundo, 4.4, 4.2, 230, false);
            poner(mundo, Criaturas.SOMBRA.get(), 2.6, 0, 3.8, 168).setNoAi(true);
        }, 60);
    }

    private void criaturas() {
        reparto();
        mirar(0, 0, 0, 0, 8);
        foto("p5_criaturas");
        // Sentándose, a la mitad, y arrepintiéndose.
        servidor((mundo, jugador) -> sienta[0].setInSittingPose(true), 7);
        foto("p5_zorro_se_sienta");
        servidor((mundo, jugador) -> sienta[0].setInSittingPose(false), 30);
        // Golpe, muerte, e invisible.
        servidor((mundo, jugador) -> {
            for (var quien : mundo.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(base).inflate(12))) quien.hurt(mundo.damageSources().generic(), 1);
        }, 3);
        foto("p5_golpe");
        servidor((mundo, jugador) -> {
            for (var quien : mundo.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(base).inflate(12))) quien.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 100, 0, false, false));
        }, 20);
        foto("p5_invisibles");
        servidor((mundo, jugador) -> {
            for (var quien : mundo.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(base).inflate(12))) {
                quien.removeAllEffects();
                quien.kill();
            }
        }, 8);
        foto("p5_muerte");
        // El grimorio en las manos, de cerca y desde afuera.
        servidor((mundo, jugador) -> {
            jugador.getInventory().selected = 0;
            jugador.getInventory().setItem(0, moonlight.cielo.libro.Libro.LIBRO.get().getDefaultInstance());
            jugador.setItemInHand(InteractionHand.OFF_HAND, moonlight.cielo.libro.Libro.LIBRO.get().getDefaultInstance());
        }, 30);
        cliente(() -> juego.options.hideGui = false, 5);
        foto("p5_libro_manos");
        cliente(() -> juego.options.setCameraType(CameraType.THIRD_PERSON_FRONT), 15);
        foto("p5_libro_tercera");
        servidor((mundo, jugador) -> {
            var otra = amiga(jugador.getServer(), "Lejos");
            otra.setItemInHand(InteractionHand.MAIN_HAND, moonlight.cielo.libro.Libro.LIBRO.get().getDefaultInstance());
            otra.teleportTo(jugador.serverLevel(), base.getX() + 0.5, base.getY(), base.getZ() + 14, 180, 0);
        }, 20);
        cliente(() -> juego.options.setCameraType(CameraType.FIRST_PERSON), 15);
        foto("p5_libro_lejos");
        // El último pliego con su friso.
        cliente(() -> {
            juego.setScreen(new moonlight.cielo.cliente.LibroPantalla(16, true, true, 0, 4));
            ((moonlight.cielo.cliente.LibroPantalla) juego.screen).ir(Entrada.Seccion.HISTORIA, Entrada.NOVENA_NOCHE);
        }, 45);
        for (int n = 0; n < 4; n++) cliente(() -> juego.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT, 0, 0), 24);
        espera(30);
        foto("p5_pliego");
        cliente(() -> juego.setScreen(null), 5);
    }

    private void seisAlas() {
        entraConDos();
        servidor((mundo, jugador) -> {
            jugador.getInventory().clearContent();
            jugador.getInventory().setItem(20, new net.minecraft.world.item.ItemStack(moonlight.cielo.castillo.Castillos.ALMA.get()));
            jugador.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            jugador.setHealth(200);
            jugador.setGameMode(GameType.SURVIVAL);
            viste(jugador, moonlight.cielo.celestial.Reliquias.ALAS.get(), moonlight.cielo.celestial.Reliquias.HALO.get(), moonlight.cielo.celestial.Reliquias.CORONA.get());
            for (var pieza : List.of(moonlight.cielo.celestial.Reliquias.PECHERA, moonlight.cielo.celestial.Reliquias.PANTALONES, moonlight.cielo.celestial.Reliquias.BOTAS))
                jugador.setItemSlot(pieza.get().getEquipmentSlot(), new net.minecraft.world.item.ItemStack(pieza.get()));
            como(jugador, "moonlight santuario visita");
            for (var lugar : moonlight.cielo.logica.celestial.Recuerdos.values()) tocaRecuerdo(jugador, lugar);
        }, 150);
        servidor((mundo, jugador) -> tocaRecuerdo(jugador, moonlight.cielo.logica.celestial.Recuerdos.ESTANQUE), 0);
        camaraEn(arena(-3.2, 2.6, 16.4), arena(1, 0, 20.3));
        haceTicks(116);
        // Quien prueba no ha vencido: el secreto se lo da el comando, justo en el noveno rebote.
        servidor((mundo, jugador) -> como(jugador, "moonlight santuario juramento"), 20);
        foto("ee_reflejo");
        servidor((mundo, jugador) -> {
            var a = arena(0, 0, 4);
            jugador.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 0, 0);
            var luna = jugador.getServer().getPlayerList().getPlayerByName("Luna");
            var lejos = arena(-16, 0, 0);
            luna.teleportTo(jugador.serverLevel(), lejos.x, lejos.y, lejos.z, 0, 0);
            saco = net.minecraft.world.entity.EntityType.ZOMBIE.create(jugador.serverLevel());
            saco.setNoAi(true);
            saco.setPersistenceRequired();
            saco.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
            saco.setHealth(1000);
            saco.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_BUTTON));
            var b = arena(0, 0, 6.2);
            saco.moveTo(b.x, b.y, b.z, 180, 0);
            jugador.serverLevel().addFreshEntity(saco);
        }, 20);
        camaraEn(arena(3.4, 2.4, 1.8), arena(0, 1.3, 4.3));
        espera(20);
        abreSeisAlas(moonlight.cielo.celestial.Reliquias.LUNARIS.get());
        servidor((mundo, jugador) -> orden("tick rate 2"), 0);
        vaPorAlas(14);
        foto("ee_amparo");
        espera(12);
        servidor((mundo, jugador) -> orden("tick rate 20"), 40);
        foto("ee_seis_alas");
        servidor((mundo, jugador) -> saco.moveTo(saco.getX(), saco.getY(), saco.getZ() + 14), 0);
        frenteAQuienJuega(3.1);
        espera(12);
        foto("ee_seis_alas_frente");
        servidor((mundo, jugador) -> saco.moveTo(saco.getX(), saco.getY(), saco.getZ() - 14), 0);
        cliente(() -> {
            juego.setCameraEntity(juego.player);
            juego.options.hideGui = false;
            juego.options.setCameraType(CameraType.FIRST_PERSON);
        }, 10);
        foto("ee_indicador");
        cliente(() -> juego.options.hideGui = true, 0);
        servidor((mundo, jugador) -> {
            var a = arena(0, 0, 4);
            jugador.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 0, 0);
        }, 0);
        camaraEn(arena(1.9, 1.9, 6.4), arena(0, 1.3, 4.3));
        espera(12);
        servidor((mundo, jugador) -> orden("tick rate 2"), 2);
        servidor((mundo, jugador) -> {
            saco.invulnerableTime = 0;
            jugador.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, saco.getEyePosition());
            jugador.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
            jugador.attack(saco);
        }, 4);
        foto("ee_deuda");
        servidor((mundo, jugador) -> orden("tick rate 20"), 60);
        // Lo mismo sin ellas, con las cosméticas de siempre.
        servidor((mundo, jugador) -> saco.moveTo(saco.getX(), saco.getY(), saco.getZ() + 14), 0);
        camaraEn(arena(-1.3, 1.7, 7.4), arena(0.1, 1.45, 4));
        espera(20);
        mideAlas("alas_cosmeticas");
        servidor((mundo, jugador) -> saco.moveTo(saco.getX(), saco.getY(), saco.getZ() - 14), 5);
        abreSeisAlas(moonlight.cielo.celestial.Reliquias.ARCO.get());
        espera(40);
        camaraEn(arena(5.5, 2.4, 5), arena(0, 1.6, 7));
        espera(12);
        servidor((mundo, jugador) -> orden("tick rate 2"), 2);
        servidor((mundo, jugador) -> {
            saco.moveTo(saco.getX(), saco.getY(), saco.getZ() + 14);
            var flecha = new net.minecraft.world.entity.projectile.Arrow(jugador.serverLevel(), jugador, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), jugador.getMainHandItem());
            flecha.shootFromRotation(jugador, 0, 0, 0, 1.4F, 0);
            jugador.serverLevel().addFreshEntity(flecha);
        }, 4);
        foto("ee_flecha");
        servidor((mundo, jugador) -> orden("tick rate 20"), 0);
        camaraEn(arena(-1.3, 1.7, 7.4), arena(0.1, 1.45, 4));
        espera(12);
        mideAlas("seis_alas");
        // Falló: el resto de la ventana, y la luz.
        vaPorAlas(184);
        servidor((mundo, jugador) -> orden("tick rate 1"), 1);
        foto("ee_tregua");
        servidor((mundo, jugador) -> orden("tick rate 20"), 20);
        ultimoPliego();
        mezclaDelJuramento();
    }

    /** El juramento va con quien lo oye, aparta el fondo, cede ante un aviso de ataque y vuelve. */
    private void mezclaDelJuramento() {
        cliente(() -> juego.level.playLocalSound(juego.player.getX(), juego.player.getY(), juego.player.getZ(), moonlight.cielo.Sonidos.EE_JURAMENTO.get(), net.minecraft.sounds.SoundSource.VOICE, 0.9F, 1, false), 8);
        cliente(() -> comprueba("suena, entero, y aparta el fondo", moonlight.cielo.cliente.celestial.Mezcla.cedido() == 0 && moonlight.cielo.cliente.celestial.Mezcla.apartado() == 1), 0);
        cliente(() -> juego.level.playLocalSound(juego.player.getX(), juego.player.getY(), juego.player.getZ(), moonlight.cielo.Sonidos.AELYRA_ORBITAS_AVISO.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1, 1, false), 8);
        cliente(() -> comprueba("cede ante el aviso", moonlight.cielo.cliente.celestial.Mezcla.cedido() == 1), 40);
        cliente(() -> comprueba("vuelve después", moonlight.cielo.cliente.celestial.Mezcla.cedido() == 0), 0);
        cliente(() -> juego.getSoundManager().stop(moonlight.cielo.Sonidos.EE_JURAMENTO.getId(), net.minecraft.sounds.SoundSource.VOICE), 20);
        cliente(() -> comprueba("al callarse, el fondo vuelve", moonlight.cielo.cliente.celestial.Mezcla.cedido() == -1 && moonlight.cielo.cliente.celestial.Mezcla.apartado() == 0), 0);
    }

    private static void comprueba(String que, boolean bien) {
        System.out.println("MEZCLA " + (bien ? "bien: " : "failed at: ") + que + " (" + moonlight.cielo.cliente.celestial.Mezcla.cedido() + ", " + moonlight.cielo.cliente.celestial.Mezcla.apartado() + ")");
    }

    private static moonlight.cielo.cliente.LibroPantalla libroAbierto(int hojas, boolean santuario, boolean vencio, int gemas) {
        return new moonlight.cielo.cliente.LibroPantalla(hojas, santuario, vencio, gemas, 0);
    }

    private void clicEnLibro(double x, double y) {
        juego.screen.mouseClicked((juego.screen.width - 296) / 2.0 + x, (juego.screen.height - 192) / 2.0 + y, 0);
    }

    /** El grimorio de la aelyra.20: en las manos, abriéndose, pasando hojas, cerrándose, y qué pasa cuando se lo apura. */
    private void grimorio(boolean video) {
        entraConDos();
        servidor((mundo, jugador) -> {
            jugador.setGameMode(GameType.SURVIVAL);
            jugador.setInvulnerable(true);
            jugador.getInventory().clearContent();
            jugador.getInventory().selected = 0;
            jugador.getInventory().setItem(0, moonlight.cielo.libro.Libro.LIBRO.get().getDefaultInstance());
            jugador.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, moonlight.cielo.libro.Libro.LIBRO.get().getDefaultInstance());
            var a = arena(0, 0, 14);
            jugador.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 180, 4);
        }, 60);
        cliente(() -> juego.options.hideGui = false, 5);
        foto("grimorio_manos");
        cliente(() -> juego.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT), 20);
        foto("grimorio_tercera");
        cliente(() -> juego.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON), 5);
        cliente(() -> juego.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(juego.player)), 20);
        foto("inventario_iconos");
        cliente(() -> juego.setScreen(null), 5);
        if (video) {
            // Que parta en el índice.
            servidor((mundo, jugador) -> {
                jugador.getInventory().setItem(0, moonlight.cielo.libro.Libro.LIBRO.get().getDefaultInstance());
                jugador.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            }, 5);
            cliente(() -> {
                juego.setScreen(libroAbierto(16, true, true, 0));
                ((moonlight.cielo.cliente.LibroPantalla) juego.screen).ir(null, null);
            }, 45);
            cliente(() -> juego.setScreen(null), 10);
            servidor((mundo, jugador) -> orden("tick rate 4"), 20);
            cliente(() -> {
                // En cámara lenta: el libro va con el tiempo del juego, igual que el video.
                var antes = new double[] {ahora(juego.getTimer())};
                moonlight.cielo.cliente.celestial.DibujoLibro.reloj = () -> {
                    double va = ahora(juego.getTimer()), paso = va - antes[0];
                    antes[0] = va;
                    // Con el libro cerrado nadie pregunta: ese rato no cuenta.
                    return paso > 3 ? 0F : (float) paso;
                };
                quieto = grabando = true;
            }, 14);
            cliente(() -> juego.setScreen(libroAbierto(16, true, true, 0b0000_0011_0000_0111)), 34);
            cliente(() -> clicEnLibro(200, 18 + 23 * 3 + 15 + 10), 34);
            cliente(() -> clicEnLibro(200, 18 + 21 * 5 + 10), 44);
            cliente(() -> juego.screen.keyPressed(262, 0, 0), 44);
            cliente(() -> juego.screen.keyPressed(259, 0, 0), 20);
            cliente(() -> juego.screen.keyPressed(259, 0, 0), 26);
            cliente(() -> clicEnLibro(200, 18 + 23 * 4 + 15 + 10), 28);
            cliente(() -> clicEnLibro(200, 18 + 23 * 3 + 10), 30);
            cliente(() -> clicEnLibro(20 + 4 + 27 + 13, 18 + 16 + 13), 44);
            cliente(() -> juego.screen.onClose(), 26);
            cliente(() -> grabando = quieto = false, 5);
            servidor((mundo, jugador) -> orden("tick rate 20"), 0);
            return;
        }
        // Cada momento de la apertura, con el libro detenido ahí.
        for (float t : new float[] {0, 6, 10, 14}) {
            cliente(() -> {
                detenerLibro(t);
                juego.setScreen(libroAbierto(16, true, true, 0b0000_0011_0000_0111));
            }, 6);
            foto("grimorio_abre_" + (int) t);
        }
        cliente(() -> {
            juego.setScreen(null);
            soltarLibro();
        }, 5);
        cliente(() -> juego.setScreen(libroAbierto(16, true, true, 0b0000_0011_0000_0111)), 45);
        foto("grimorio_indice");
        libro(Entrada.Seccion.EQUIPO, null, "grimorio_equipo");
        libro(Entrada.Seccion.HISTORIA, null, "grimorio_historia_lista");
        libro(Entrada.Seccion.INICIO, Entrada.COMO_LEER, "grimorio_como_leer");
        libro(Entrada.Seccion.CRIATURAS, Entrada.MOON_KING, "grimorio_moon_king");
        libro(Entrada.Seccion.EQUIPO, Entrada.LUZ_ETERNA, "grimorio_luz_eterna");
        for (float t : new float[] {4, 8, 11, 15}) {
            cliente(() -> {
                detenerLibro(t);
                juego.screen.keyPressed(262, 0, 0);
            }, 6);
            foto("grimorio_hoja_" + (int) t);
            cliente(() -> {
                soltarLibro();
                juego.screen.keyPressed(263, 0, 0);
            }, 45);
        }
        libro(Entrada.Seccion.HISTORIA, Entrada.NOVENA_NOCHE, "grimorio_novena");
        libro(Entrada.Seccion.LUGARES, Entrada.OCHO_NOCHES, "grimorio_gemas");
        // Sin haber vencido, los dos capítulos no se nombran ni se pueden abrir.
        cliente(() -> juego.setScreen(libroAbierto(16, true, false, 0)), 45);
        cliente(() -> ((moonlight.cielo.cliente.LibroPantalla) juego.screen).ir(Entrada.Seccion.LUGARES, null), 45);
        cliente(() -> ((moonlight.cielo.cliente.LibroPantalla) juego.screen).ir(Entrada.Seccion.LUGARES, Entrada.OCHO_NOCHES), 45);
        foto("grimorio_sin_vencer");
        // Los apuros: muchas órdenes juntas, cambiar el tamaño con la hoja en el aire, cerrarlo a la mitad y volver a abrirlo.
        cliente(() -> {
            var azar = new java.util.Random(7);
            juego.setScreen(libroAbierto(16, true, true, 0));
            for (int n = 0; n < 300; n++) {
                int tecla = new int[] {262, 263, 259, 262}[azar.nextInt(4)];
                juego.screen.keyPressed(tecla, 0, 0);
                juego.screen.mouseClicked(azar.nextInt(juego.screen.width), azar.nextInt(juego.screen.height), 0);
                juego.screen.mouseScrolled(0, 0, 0, azar.nextBoolean() ? 1 : -1);
            }
        }, 4);
        for (int escala : new int[] {1, 3, 2, 4, 2}) cliente(() -> {
            juego.screen.keyPressed(262, 0, 0);
            juego.options.guiScale().set(escala);
            juego.resizeDisplay();
            for (var seccion : Entrada.Seccion.values()) ((moonlight.cielo.cliente.LibroPantalla) juego.screen).ir(seccion, null);
        }, 7);
        cliente(() -> juego.screen.onClose(), 3);
        cliente(() -> {
            if (juego.screen != null || !juego.mouseHandler.isMouseGrabbed() && juego.isWindowActive()) throw new AssertionError("al cerrar, el juego no volvió enseguida");
            if (!moonlight.cielo.cliente.celestial.DibujoLibro.cerrando()) throw new AssertionError("no se ve cerrándose");
        }, 0);
        foto("grimorio_cierra");
        cliente(() -> juego.setScreen(libroAbierto(3, false, false, 0)), 5);
        cliente(() -> juego.screen.onClose(), 30);
        cliente(() -> {
            if (moonlight.cielo.cliente.celestial.DibujoLibro.cerrando()) throw new AssertionError("quedó cerrándose para siempre");
            System.out.println("GRIMORIO los apuros, bien");
        }, 0);
        // Las tres ranuras con su panel, las alas al nadar y los hombros.
        servidor((mundo, jugador) -> {
            jugador.getInventory().clearContent();
            viste(jugador, moonlight.cielo.celestial.Reliquias.HALO.get());
            moonlight.cielo.celestial.Cosmeticos.abrir(jugador);
        }, 40);
        foto("panel_ranuras");
        servidor((mundo, jugador) -> jugador.closeContainer(), 5);
    }

    private static final java.util.function.Supplier<Float> RELOJ_LIBRO = moonlight.cielo.cliente.celestial.DibujoLibro.reloj;

    /** El libro avanza tantos ticks de una vez y se queda ahí. */
    private static void detenerLibro(float t) {
        var queda = new float[] {t};
        moonlight.cielo.cliente.celestial.DibujoLibro.reloj = () -> {
            float va = queda[0];
            queda[0] = 0;
            return va;
        };
    }

    private static void soltarLibro() {
        moonlight.cielo.cliente.celestial.DibujoLibro.reloj = RELOJ_LIBRO;
    }

    /** Hasta que Aelyra vaya en ese gesto del cierre. */
    private void gesto(String cual, int tick) {
        pasos.add(new Paso(() -> {
            for (var algo : juego.level.entitiesForRendering())
                if (algo instanceof moonlight.cielo.celestial.Aelyra ella && cual.equals(ella.estado().clipCierre()) && ella.tiempo(0) >= tick) return true;
            return false;
        }, () -> {}, 0));
    }

    private long tocado;

    /** Hasta que pasen tantos ticks del juego desde el último toque, vaya como vaya el dibujo. */
    private void haceTicks(int cuantos) {
        pasos.add(new Paso(() -> tocado > 0 && juego.level.getGameTime() - tocado >= cuantos, () -> {}, 0));
    }

    private void tocaRecuerdo(ServerPlayer jugador, moonlight.cielo.logica.celestial.Recuerdos lugar) {
        double hasta = Math.hypot(lugar.x, lugar.z), k = (hasta - 3) / hasta;
        var a = arena(lugar.x * k, 0, lugar.z * k);
        jugador.hasChangedDimension();
        jugador.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 0, 0);
        jugador.hasChangedDimension();
        var piso = moonlight.cielo.celestial.Santuario.CENTRO.offset(lugar.x, -1, lugar.z);
        jugador.gameMode.useItemOn(jugador, jugador.level(), net.minecraft.world.item.ItemStack.EMPTY, net.minecraft.world.InteractionHand.MAIN_HAND,
            new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(piso).add(0, 0.5, 0), net.minecraft.core.Direction.UP, piso, false));
        tocado = jugador.level().getGameTime();
    }

    private List<moonlight.cielo.celestial.SerafinLunar> alrededorEnServidor() {
        return moonlight.cielo.celestial.Santuario.mundo(juego.getSingleplayerServer()).getEntitiesOfClass(moonlight.cielo.celestial.SerafinLunar.class,
            new net.minecraft.world.phys.AABB(moonlight.cielo.celestial.Santuario.CENTRO).inflate(60));
    }

    /** La detiene en ese tick, para que dé igual lo lento que vaya el dibujo. */
    private void fotoEn(moonlight.cielo.celestial.UltimaEscena.Acto acto, int tick, String nombre) {
        cliente(() -> detenido = false, 0);
        servidor((mundo, jugador) -> frenar = ahora -> ahora.escena().acto() == acto && ahora.tiempo(0) >= tick - 1, 0);
        pasos.add(new Paso(() -> detenido, () -> {}, 12));
        foto(nombre);
        servidor((mundo, jugador) -> jugador.getServer().tickRateManager().setFrozen(false), 3);
    }

    private volatile java.util.function.Predicate<moonlight.cielo.celestial.ReyEspectral> frenar;

    // ------------------------------------------------------------- los cuadros

    private static final List<Double> CUADROS = new java.util.ArrayList<>();
    private static boolean cronometra;
    private static long ultimoCuadro;

    private static void cronometrar() {
        if (!cronometra) return;
        org.lwjgl.opengl.GL11.glFinish();
        long ya = System.nanoTime();
        if (ultimoCuadro != 0) CUADROS.add((ya - ultimoCuadro) / 1e6);
        ultimoCuadro = ya;
    }

    /** Lo mismo en las dos versiones: el mismo lugar, el mismo tick y los cuerpos en las mismas posiciones. */
    /** Lo que cambió en la aelyra.23, en los mismos lugares que la anterior: estructuras, mallas, criaturas, el libro y la memoria. */
    private void medirDominios() {
        servidor((mundo, jugador) -> {
            jugador.setGameMode(GameType.SPECTATOR);
            orden("gamerule doMobSpawning false");
            castillo = Castillos.cercano(mundo.getServer().getLevel(Mar.LLAVE), Islas.ALTAR);
        }, 20);
        cliente(() -> juego.options.hideGui = true, 0);
        enCastillo(0, 3, 12, 0, 6, 64, 900, "medir_nave");
        congelaYmide("catedral_nave");
        medirMalla("catedral");
        enCastillo(-1, 3, 27, 6, 4, 22, 60, "medir_coro");
        congelaYmide("catedral_coro");
        cliente(() -> {
            for (int n = 0; n < 4; n++) System.gc();
            var m = Runtime.getRuntime();
            System.out.printf("MEMORIA|catedral|%d%n", (m.totalMemory() - m.freeMemory()) >> 20);
        }, 20);
        var altar = new BlockPos[1];
        servidor((mundo, jugador) -> altar[0] = moonlight.cielo.celestial.Ruinas.altarCercano(jugador.getServer().getLevel(Mar.LLAVE), BlockPos.ZERO), 5);
        enRuinas(altar, 2, 2, 4, 160, -12);
        espera(500);
        congelaYmide("ruinas");
        servidor((mundo, jugador) -> {
            var a = Vec3.atBottomCenterOf(base);
            jugador.teleportTo(jugador.getServer().overworld(), a.x, a.y, a.z, 0, 8);
            orden("time set 14000");
            for (int n = 0; n < 24; n++) {
                EntityType<? extends Mob> cual = n % 3 == 0 ? Criaturas.MEDUSA.get() : n % 3 == 1 ? Criaturas.ZORRO.get() : Criaturas.SOMBRA.get();
                var quien = poner(jugador.getServer().overworld(), cual, n % 6 * 1.7 - 4.2, n % 3 == 0 ? 1 : 0, 5 + n / 6 * 1.8, 170);
                quien.setNoAi(true);
                quien.setPersistenceRequired();
            }
        }, 200);
        congelaYmide("veinticuatro_criaturas");
        servidor((mundo, jugador) -> {
            for (var quien : jugador.getServer().overworld().getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(base).inflate(30))) quien.discard();
            jugador.setGameMode(GameType.CREATIVE);
            jugador.getInventory().selected = 0;
            jugador.getInventory().setItem(0, moonlight.cielo.libro.Libro.LIBRO.get().getDefaultInstance());
            jugador.setItemInHand(InteractionHand.OFF_HAND, moonlight.cielo.libro.Libro.LIBRO.get().getDefaultInstance());
        }, 60);
        cliente(() -> juego.options.hideGui = false, 5);
        congelaYmide("grimorio_en_las_manos");
        servidor((mundo, jugador) -> jugador.getInventory().clearContent(), 20);
    }

    private void congelaYmide(String nombre) {
        servidor((mundo, jugador) -> jugador.getServer().tickRateManager().setFrozen(true), 40);
        cronometro(nombre);
    }

    /** Cuánto tarda en rehacerse todo lo que se ve, tres veces. */
    private void medirMalla(String nombre) {
        var desde = new long[1];
        for (int n = 0; n < 3; n++) {
            cliente(() -> {
                juego.levelRenderer.allChanged();
                desde[0] = System.nanoTime();
            }, 5);
            pasos.add(new Paso(() -> juego.levelRenderer.countRenderedSections() > 60 && juego.levelRenderer.hasRenderedAllSections(),
                () -> System.out.printf("MALLA|%s|%d|%d%n", nombre, (System.nanoTime() - desde[0]) / 1_000_000, juego.levelRenderer.countRenderedSections()), 20));
        }
    }

    private void medirCuadros() {
        entraConDos();
        servidor((mundo, jugador) -> aparece(jugador), 90);
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 3"), 60);
        cliente(() -> {
            juego.options.framerateLimit().set(260);
            juego.options.enableVsync().set(false);
        }, 5);
        Camara alta = ella -> new Vec3[] {arena(0, 36, 36), arena(0, 1.6, 3)}, suelo = ella -> new Vec3[] {arena(6, 1.7, 31), arena(0, 2, 0)};
        medirCuadros("quieta_alta", null, 0, alta);
        medirCuadros("quieta_suelo", null, 0, suelo);
        medirCuadros("orbitas_avisan_alta", ASTROS, 50, alta);
        medirCuadros("orbitas_alta", ASTROS, 100, alta);
        medirCuadros("orbitas_suelo", ASTROS, 100, suelo);
        medirCuadros("juicio_alta", LUZ, 120, alta);
        medirCuadros("prision_suelo", JAULA, 70, suelo);
        // Lo nuevo no existe en la versión anterior: se compara con la arena quieta de esta.
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 4"), 20);
        medirActo("eclipse_suelo", moonlight.cielo.celestial.UltimaEscena.Acto.ECLIPSE, 300, null, suelo);
        medirActo("regreso_suelo", moonlight.cielo.celestial.UltimaEscena.Acto.ECLIPSE, 655, null, suelo);
        medirActo("sellos_alta", moonlight.cielo.celestial.UltimaEscena.Acto.SELLOS, 30, "ataque sellos", alta);
        medirActo("supernova_suelo", moonlight.cielo.celestial.UltimaEscena.Acto.SUPERNOVA, 84, "ataque supernova", suelo);
        medirActo("supernova_alta", moonlight.cielo.celestial.UltimaEscena.Acto.SUPERNOVA, 84, "ataque supernova", alta);
        servidor((mundo, jugador) -> orden("moonlight aelyra ataque agotada"), 6);
        servidor((mundo, jugador) -> moonlight.cielo.celestial.Encuentro.actual().jefa().hurt(mundo.damageSources().genericKill(), Float.MAX_VALUE), 0);
        medirActo("promesa_suelo", moonlight.cielo.celestial.UltimaEscena.Acto.PROMESA, 140, null, ella -> new Vec3[] {arena(-6.2, 2.5, -1.8), arena(0, 1.8, -5.2)});
        medirActo("equilibrio_suelo", moonlight.cielo.celestial.UltimaEscena.Acto.EQUILIBRIO, 95, null, ella -> new Vec3[] {arena(-6.2, 2.5, -1.8), arena(0, 1.8, -5.2)});
    }

    private void medirActo(String nombre, moonlight.cielo.celestial.UltimaEscena.Acto acto, int tick, String orden, Camara camara) {
        cliente(() -> detenido = false, 0);
        servidor((mundo, jugador) -> {
            if (orden != null) orden("moonlight aelyra " + orden);
            frenar = rey -> rey.escena().acto() == acto && rey.tiempo(0) >= tick;
        }, 0);
        pasos.add(new Paso(() -> detenido, () -> {}, 0));
        servidor((mundo, jugador) -> {
            var c = camara.desde(null);
            mira(jugador, c[0], c[1]);
        }, 60);
        cronometro(nombre);
    }

    private void medirCuadros(String nombre, moonlight.cielo.logica.celestial.Accion accion, int tick, Camara camara) {
        if (accion != null) {
            cliente(() -> detenido = false, 0);
            servidor((mundo, jugador) -> {
                alCentro();
                moonlight.cielo.celestial.Encuentro.actual().jefa().getRandom().setSeed(42);
                moonlight.cielo.celestial.Encuentro.actual().atacar(accion);
                detenerDe = accion;
                detenerEn = tick;
            }, 0);
            pasos.add(new Paso(() -> detenido, () -> {}, 0));
        } else {
            // Sin ningún ataque: si justo empezó uno, se espera a que termine.
            pasos.add(new Paso(() -> aelyra() != null && aelyra().accion() == moonlight.cielo.logica.celestial.Accion.REPOSO, () -> {}, 0));
            servidor((mundo, jugador) -> {
                alCentro();
                jugador.getServer().tickRateManager().setFrozen(true);
            }, 0);
        }
        servidor((mundo, jugador) -> {
            var c = camara.desde(moonlight.cielo.celestial.Encuentro.actual().jefa());
            mira(jugador, c[0], c[1]);
        }, 60);
        cronometro(nombre);
    }

    private void cronometro(String nombre) {
        cliente(() -> {
            CUADROS.clear();
            ultimoCuadro = 0;
            cronometra = true;
        }, 0);
        pasos.add(new Paso(() -> CUADROS.size() >= 260 || CUADROS.stream().mapToDouble(d -> d).sum() > 25_000, () -> {
            cronometra = false;
            var orden = CUADROS.stream().mapToDouble(d -> d).sorted().toArray();
            System.out.printf(java.util.Locale.ROOT, "CUADROS|%s|%d|%.2f|%.2f|%.2f|%.2f%n", nombre, orden.length, java.util.Arrays.stream(orden).average().orElse(0), orden[orden.length / 2], orden[orden.length * 95 / 100], orden[orden.length * 99 / 100]);
            medirCuerpo = true;
        }, 8));
        servidor((mundo, jugador) -> jugador.getServer().tickRateManager().setFrozen(false), 40);
    }

    // ------------------------------------------------------------- los quince sonidos, a su velocidad

    private void audioTres() {
        entraConDos("Estrella0", "Estrella1", "Estrella2"); // Para que haya cuatro jaulas a la vez.
        servidor((mundo, jugador) -> aparece(jugador), 90);
        servidor((mundo, jugador) -> {
            orden("moonlight aelyra fase 3");
            mira(jugador, arena(0, 1.7, 14), arena(0, 2, 0));
        }, 60);
        for (var accion : new moonlight.cielo.logica.celestial.Accion[] {LUZ, JAULA, ASTROS}) {
            ataca(accion);
            toma(false, accion.dura() + 10);
            espera(30);
        }
        // Un golpe y una salida.
        servidor((mundo, jugador) -> encierra(luna, 0), 0);
        cliente(() -> {
            tomando = true;
            System.out.printf(java.util.Locale.ROOT, "TOMA|0|160|%d%n", System.currentTimeMillis());
        }, 50);
        for (int n = 0; n < 3; n++) servidor((mundo, jugador) -> golpeaElCerrojo(), 14);
        espera(60);
    }

    /** El video de los tres ataques, jugados en una pelea de verdad: correr a la sombra, salir de la jaula, rescatar a alguien y esquivar. */
    private void eterna() {
        servidor((mundo, jugador) -> {
            orden("moonlight santuario construir");
            como(jugador, "moonlight santuario abrir");
        }, 20);
        pasos.add(new Paso(() -> santuarioEn(moonlight.cielo.celestial.MemoriaCelestial.Estado.ABIERTO), () -> {}, 10));
        servidor((mundo, jugador) -> {
            como(jugador, "moonlight santuario entrar");
            luna = amiga(jugador.getServer(), "Luna");
            luna.setInvulnerable(true);
            como(luna, "moonlight santuario entrar");
            luna.hasChangedDimension();
        }, 160);
        cliente(() -> juego.options.hideGui = true, 2);
        // La entrada, desde donde queda quien la invoca.
        servidor((mundo, jugador) -> {
            var a = arena(-6, 0, 17);
            luna.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 180, 0);
            jugador.setGameMode(GameType.SURVIVAL);
            mira(jugador, arena(4, 1.62, 19), arena(0, 6.5, -4));
            orden("tick rate 4");
        }, 8);
        servidor((mundo, jugador) -> como(jugador, "moonlight santuario invocar"), 60);
        toma(false, 78);
        servidor((mundo, jugador) -> orden("tick rate 20"), 0);
        pasos.add(new Paso(() -> aelyra() != null && aelyra().accion() != moonlight.cielo.logica.celestial.Accion.APARICION, () -> {}, 5));
        entraEterna();
        servidor((mundo, jugador) -> {
            var a = arena(-3, 0, 12);
            luna.teleportTo(jugador.serverLevel(), a.x, a.y, a.z, 180, 0);
            orden("tick rate 4");
        }, 4);
        double[] alta = {0, 36, 36, 0, 3};
        // El juicio desde arriba, y después corriendo a una sombra.
        ataca(LUZ);
        camara(alta);
        toma(false, 160);
        camara(null);
        sana(null);
        enArena(3, 15);
        cliente(() -> juego.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK), 2);
        servidor((mundo, jugador) -> {
            // Que tenga que correr un poco.
            var d = jugador.position().subtract(arena(0, 0, 0));
            for (int n = 0; n < 40; n++) {
                var pelea = moonlight.cielo.celestial.Encuentro.actual();
                pelea.atacar(LUZ);
                double camino = moonlight.cielo.logica.celestial.Juicio.camino(d.x, d.z, moonlight.cielo.logica.celestial.Juicio.cual(pelea.jefa().estado().semilla()));
                if (camino > 5) break;
            }
        }, 0);
        var meta = new double[1][];
        actua(yo -> {
            var ella = aelyra();
            if (ella == null || ella.accion() != LUZ) return;
            int t = (int) ella.tiempo(0), cual = moonlight.cielo.logica.celestial.Juicio.cual(ella.estado().semilla());
            var centro = ella.estado().origen();
            double x = yo.getX() - centro.x, z = yo.getZ() - centro.z;
            if (t < 12) meta[0] = null;
            else if (meta[0] == null) {
                double menos = 1e9;
                for (double r = 0; r < 24; r += 0.5) for (int g = 0; g < 48; g++) {
                    double px = x + Math.sin(g * Math.PI / 24) * r, pz = z + Math.cos(g * Math.PI / 24) * r;
                    boolean bien = moonlight.cielo.logica.celestial.Juicio.protege(px, pz, cual);
                    for (int k = 0; k < 4; k++) bien &= moonlight.cielo.logica.celestial.Juicio.protege(px + (k < 2 ? k * 2 - 1 : 0), pz + (k < 2 ? 0 : k * 2 - 5), cual);
                    if (bien && r < menos) {
                        menos = r;
                        meta[0] = new double[] {centro.x + px, centro.z + pz};
                    }
                }
            }
            if (meta[0] != null) anda(yo, meta[0][0], meta[0][1], 0.3);
            if (t == 109) System.out.println("ETERNA juicio: a la sombra " + moonlight.cielo.logica.celestial.Juicio.protege(x, z, cual));
        });
        toma(false, 160);
        actua(null);
        sana("juicio");
        // Dos prisiones, por turno: de una sale empujando las barras hasta que le pasa la abertura; la otra le toca a Luna y la abre a mano.
        var peor = new double[1];
        var salio = new int[1];
        var pego = new int[1];
        for (int vez = 0; vez < 3; vez++) {
            int va = vez;
            enArena(7, 16);
            // La primera a la persona; las otras a Luna. La última nadie la abre, y estalla.
            servidor((mundo, jugador) -> encierra(va == 0 ? jugador : luna, 0), 0);
            actua(yo -> {
                var jaulas = alrededor(moonlight.cielo.celestial.CerrojoLunar.class);
                if (jaulas.isEmpty()) {
                    juego.options.keyUp.setDown(false);
                    return;
                }
                var cerrojo = jaulas.getFirst();
                int t = (int) cerrojo.tiempo(0);
                var medio = cerrojo.jaula().centro();
                if (t < 3) {
                    peor[0] = pego[0] = 0;
                    salio[0] = yo.position().distanceTo(medio) < 3 ? 0 : -1;
                    juego.options.setCameraType(salio[0] == 0 || va == 2 ? net.minecraft.client.CameraType.FIRST_PERSON : net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                }
                if (salio[0] >= 0) escapa(yo, cerrojo, t, peor, salio);
                else if (va == 1 && t >= 14) rescata(yo, cerrojo, t, pego);
                else {
                    // La que estalla se mira de cerca y desde los ojos: por detrás, la tapaba quien juega.
                    if (yo.position().distanceTo(medio) > 7.5) anda(yo, medio.x, medio.z, 7);
                    else {
                        juego.options.keyUp.setDown(false);
                        gira(yo, medio.x, medio.z, 8);
                    }
                    yo.setXRot(6);
                }
            });
            toma(false, va == 0 ? 104 : va == 1 ? 140 : 156);
            actua(null);
            servidor((mundo, jugador) -> System.out.println("ETERNA prisión: Luna quedó con " + luna.getHealth() + " de " + luna.getMaxHealth()), 1);
            sana("prisión");
        }
        cliente(() -> juego.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON), 2);
        // Las órbitas: esquivando entre los cuerpos sin dejar de mirarla, y desde arriba.
        enArena(5, 17);
        ataca(ASTROS);
        var va = new int[] {-1};
        actua(yo -> {
            var ella = aelyra();
            var teclas = new net.minecraft.client.KeyMapping[] {juego.options.keyUp, juego.options.keyRight, juego.options.keyDown, juego.options.keyLeft};
            if (ella == null || ella.accion() != ASTROS) return;
            int t = (int) ella.tiempo(0);
            var centro = ella.estado().origen();
            gira(yo, centro.x, centro.z, 6);
            double fase = moonlight.cielo.logica.celestial.Astros.fase(ella.estado().semilla()), x = yo.getX() - centro.x, z = yo.getZ() - centro.z;
            if (t < 12 || t >= moonlight.cielo.logica.celestial.Astros.FIN) va[0] = -1;
            else if (t % 2 == 0) {
                // Las ocho direcciones que dan las teclas, o quedarse.
                double menos = 1e9;
                for (int g = -1; g < 8; g++) for (int para : new int[] {60, 12}) {
                    double a = Math.toRadians(yo.getYRot() + g * 45), ux = g < 0 ? 0 : -Math.sin(a), uz = g < 0 ? 0 : Math.cos(a), pena = g < 0 ? 0 : 0.02, px = x, pz = z;
                    for (int k = 1; k <= 50; k++) {
                        if (k <= para) {
                            px += ux * 0.21;
                            pz += uz * 0.21;
                        }
                        if (Math.hypot(px, pz) < 5 || Math.hypot(px, pz) > 36) pena += 0.3;
                        for (int s = 0; s <= 2; s += 2) if (moonlight.cielo.logica.celestial.Astros.pega(t + k + s) && moonlight.cielo.logica.celestial.Astros.toca(px, pz, t + k + s, fase, 0.5) >= 0) pena += 60.0 / k;
                    }
                    if (pena < menos) {
                        menos = pena;
                        va[0] = g;
                    }
                }
            }
            for (int n = 0; n < 4; n++) {
                int d = va[0] < 0 ? 4 : Math.floorMod(va[0] - n * 2, 8);
                teclas[n].setDown(va[0] >= 0 && (d <= 1 || d == 7));
            }
        });
        toma(false, 240);
        actua(null);
        sana("órbitas");
        cliente(() -> juego.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON), 2);
        servidor((mundo, jugador) -> jugador.setGameMode(GameType.CREATIVE), 2);
        ataca(ASTROS);
        camara(alta);
        toma(false, 256);
        camara(null);
        servidor((mundo, jugador) -> {
            orden("tick rate 20");
            jugador.getServer().getPlayerList().remove(luna);
        }, 5);
    }

    /** Solo eso, para probarlo con muchos paquetes de shaders sin esperar todo lo demás. */
    private void soloEscudo(boolean avisos) {
        servidor((mundo, jugador) -> {
            orden("moonlight santuario construir");
            jugador.getServer().getCommands().performPrefixedCommand(jugador.createCommandSourceStack().withPermission(2).withSuppressedOutput(), "moonlight santuario ver");
        }, 160);
        mirarSantuario(0, 0, 12, 180, 0);
        servidor((mundo, jugador) -> jugador.getServer().getCommands().performPrefixedCommand(
            jugador.createCommandSourceStack().withPermission(2).withSuppressedOutput(), "moonlight aelyra aqui"), 40);
        cliente(() -> juego.options.hideGui = true, 2);
        if ("eternafotos".equals(System.getenv("MOONLIGHT_SOLO"))) eternaFotos();
        else if (avisos) avisos();
        else escudo();
        servidor((mundo, jugador) -> orden("tick rate 20"), 5);
    }

    // ------------------------------------------------------------- lo que suena
    // En el video el juego va lento y sin sonido: se anota qué suena, cuándo y desde dónde, y `herramientas/mezcla_video.py` arma la pista.
    // Con "audio" el juego va a su velocidad y lo que sale por OpenAL se guarda en un archivo.

    private static final boolean AUDIO = String.valueOf(System.getenv("MOONLIGHT_SOLO")).startsWith("audio");
    private boolean tomando;

    private void anota(net.neoforged.neoforge.client.event.sound.PlaySoundEvent evento) {
        var sonido = evento.getSound();
        if (sonido == null || juego.level == null || sonido.resolve(juego.getSoundManager()) == null) return;
        var yo = juego.gameRenderer.getMainCamera();
        var hacia = new Vec3(sonido.getX(), sonido.getY(), sonido.getZ()).subtract(yo.getPosition());
        boolean plano = sonido.isRelative() || sonido.getAttenuation() == net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE;
        var izquierda = yo.getLeftVector();
        double lado = plano || hacia.length() < 0.01 ? 0 : -hacia.normalize().dot(new Vec3(izquierda.x, izquierda.y, izquierda.z));
        System.out.printf(java.util.Locale.ROOT, "SONIDO|%.3f|%s|%s|%s|%.3f|%.3f|%.2f|%.3f|%d%n", empezoVideo < 0 ? 0 : (ticks - empezoVideo) / 20, tomando ? "si" : "no",
            sonido.getLocation(), sonido.getSource(), sonido.getVolume(), sonido.getPitch(), plano ? 0 : hacia.length(), lado, System.currentTimeMillis());
    }

    /** La lleva de un golpe al límite de la fase II. */
    private void limite() {
        servidor((mundo, jugador) -> {
            var ella = moonlight.cielo.celestial.Encuentro.actual().jefa();
            ella.invulnerableTime = 0;
            ella.hurt(mundo.damageSources().playerAttack(jugador), 100_000);
        }, 0);
    }

    /** Le pega mientras nada la hiere. */
    private void insiste() {
        servidor((mundo, jugador) -> moonlight.cielo.celestial.Encuentro.actual().jefa().hurt(mundo.damageSources().playerAttack(jugador), 10), 0);
    }

    private void medirAhora() {
        cliente(() -> medirCuerpo = true, 6);
    }

    /** Una cámara quieta en un lugar del mundo, aparte de la persona: para los ataques que van hacia ella. Con `null` vuelve a sus ojos. */
    private void camara(double[] desde) {
        if (desde == null) {
            cliente(() -> juego.setCameraEntity(juego.player), 0);
            servidor((mundo, jugador) -> orden("kill @e[type=armor_stand,tag=camara]"), 2);
            return;
        }
        servidor((mundo, jugador) -> {
            var ella = moonlight.cielo.celestial.Encuentro.actual().jefa().position();
            var aqui = ella.add(desde[0], desde[1], desde[2]);
            var hacia = ella.add(desde[3], 1.6, desde[4]).subtract(aqui);
            float giro = (float) Math.toDegrees(Math.atan2(-hacia.x, hacia.z)), mira = (float) -Math.toDegrees(Math.atan2(hacia.y, Math.hypot(hacia.x, hacia.z)));
            var parante = new net.minecraft.world.entity.decoration.ArmorStand(jugador.serverLevel(), aqui.x, aqui.y, aqui.z);
            parante.setNoGravity(true);
            parante.setInvisible(true);
            parante.addTag("camara");
            parante.moveTo(aqui.x, aqui.y - parante.getEyeHeight(), aqui.z, giro, mira);
            parante.setYHeadRot(giro);
            parante.setYBodyRot(giro);
            jugador.serverLevel().addFreshEntity(parante);
        }, 6);
        cliente(() -> {
            var parantes = alrededor(net.minecraft.world.entity.decoration.ArmorStand.class);
            if (!parantes.isEmpty()) juego.setCameraEntity(parantes.getFirst());
        }, 3);
    }

    private void ataque(boolean video, String cual, double grados, double lejos, double alto, int[] momentos, String nombre, int dura) {
        anteAelyra(grados, lejos, alto, video ? 3 : 12);
        var accion = switch (cual) {
            case "tajo" -> moonlight.cielo.logica.celestial.Accion.TAJO_CRECIENTE;
            case "gravedad" -> moonlight.cielo.logica.celestial.Accion.GRAVEDAD;
            case "plumas" -> moonlight.cielo.logica.celestial.Accion.PLUMAS;
            case "danza" -> moonlight.cielo.logica.celestial.Accion.DANZA;
            case "meteoritos" -> moonlight.cielo.logica.celestial.Accion.METEORITOS;
            case "serafines" -> moonlight.cielo.logica.celestial.Accion.SERAFINES;
            case "reflejo" -> moonlight.cielo.logica.celestial.Accion.REFLEJO_LUNAR;
            default -> moonlight.cielo.logica.celestial.Accion.LLUVIA_LUNAR;
        };
        if (video) {
            if (dura == 0) return;
            ataca(accion);
            toma(false, dura);
            return;
        }
        ataca(accion);
        for (int t : momentos) {
            fotoAtaque(accion, t, nombre + "_" + t);
            if (nombre.equals("201_lluvia") && t == 45 || nombre.equals("207_plumas") && t == 45 || nombre.equals("208_meteoritos") && t == 46) cliente(() -> medirCuerpo = true, 0);
        }
        espera(dura == 0 ? 0 : 30);
    }

    private void cambio(boolean video, int fase, String nombre) {
        anteAelyra(0, 9.5, 2, video ? 3 : 12);
        servidor((mundo, jugador) -> orden("moonlight aelyra fase " + fase), 0);
        if (video) toma(false, 52);
        else {
            for (int t : new int[] {4, 11, 15, 17, 22, 30, 38}) fotoAtaque(moonlight.cielo.logica.celestial.Accion.CAMBIO_FASE, t, nombre + "_" + t);
            espera(16);
        }
    }

    /** Los ataques nuevos de la fase I dentro del santuario, y cuánto arrastra de verdad la gravedad. */
    private void faseUno() {
        var lluvia = moonlight.cielo.logica.celestial.Accion.LLUVIA_LUNAR;
        var gravedad = moonlight.cielo.logica.celestial.Accion.GRAVEDAD;
        medirCuerpo = true;
        anteAelyra(0, 13, 4, 10);
        ataca(lluvia);
        for (int t : new int[] {10, 24, 27, 45}) fotoAtaque(lluvia, t, "118_lluvia_" + t);
        servidor((mundo, jugador) -> {}, 60);
        mirarSantuario(0, 24, 6, 180, 72);
        ataca(lluvia);
        fotoAtaque(lluvia, 22, "118b_lluvia_desde_arriba");
        servidor((mundo, jugador) -> {}, 90);
        // Sobre las gradas del altar: el aviso tiene que seguir el relieve.
        mirarSantuario(0, 5, -26, 180, 40);
        ataca(lluvia);
        fotoAtaque(lluvia, 20, "118c_lluvia_en_las_gradas");
        servidor((mundo, jugador) -> {}, 90);
        anteAelyra(0, 15, 5, 10);
        ataca(gravedad);
        for (int t : new int[] {20, 50, 70}) fotoAtaque(gravedad, t, "119_gravedad_" + t);
        servidor((mundo, jugador) -> {}, 60);
        anteAelyra(0, 1, 27, 10);
        ataca(gravedad);
        fotoAtaque(gravedad, 55, "119b_gravedad_desde_arriba");
        servidor((mundo, jugador) -> {}, 60);
        for (boolean camina : new boolean[] {false, true}) {
            servidor((mundo, jugador) -> jugador.setGameMode(net.minecraft.world.level.GameType.SURVIVAL), 2);
            anteAelyra(40, 5, 0, 15);
            // Desde el tick 9 camina hacia afuera, como en la simulación.
            cliente(() -> juego.player.setYRot(juego.player.getYRot() + 180), 1);
            ataca(gravedad);
            medir(gravedad, 9, camina);
            cliente(() -> { if (camina) juego.options.keyUp.setDown(true); }, 0);
            medir(gravedad, 31, camina);
            medir(gravedad, 69, camina);
            fotoAtaque(gravedad, 73, camina ? "119d_despues_de_caminar" : "119c_despues_de_quedarse");
            cliente(() -> {
                juego.options.keyUp.setDown(false);
                System.out.println("GRAVEDAD " + (camina ? "caminando" : "quieta") + " quedó con vida " + juego.player.getHealth());
            }, 40);
            servidor((mundo, jugador) -> jugador.setHealth(20), 5);
        }
        servidor((mundo, jugador) -> jugador.setGameMode(net.minecraft.world.level.GameType.CREATIVE), 5);
        // El pasillo todavía no lo usa ningún ataque: se pone a mano para ver que se dibuja.
        anteAelyra(0, 13, 7, 10);
        servidor((mundo, jugador) -> {
            var ella = moonlight.cielo.celestial.Encuentro.actual().jefa();
            try {
                var nacen = ella.getClass().getDeclaredMethod("nacen", List.class);
                nacen.setAccessible(true);
                long ahora = ella.level().getGameTime();
                nacen.invoke(ella, List.of(moonlight.cielo.logica.celestial.Zona.pasillo(9001, moonlight.cielo.logica.celestial.Accion.REPOSO, ella.getX(), ella.getY(), ella.getZ(), 35, 1.5, 14, ahora, 30, 4),
                    moonlight.cielo.logica.celestial.Zona.pasillo(9002, moonlight.cielo.logica.celestial.Accion.REPOSO, ella.getX(), ella.getY(), ella.getZ(), -60, 1.5, 9, ahora, 60, 4)));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }, 26);
        foto("119e_pasillos");
        servidor((mundo, jugador) -> {}, 60);
    }

    private void medir(moonlight.cielo.logica.celestial.Accion accion, int desde, boolean camina) {
        pasos.add(new Paso(() -> aelyra() != null && aelyra().accion() == accion && aelyra().tiempo(0) >= desde, () -> {
            var d = juego.player.position().subtract(aelyra().estado().origen());
            System.out.printf("GRAVEDAD %s en el tick %.0f está a %.2f bloques%n", camina ? "caminando" : "quieta", aelyra().tiempo(0), Math.hypot(d.x, d.z));
        }, 0));
    }

    private static boolean medirCuerpo;

    /** Cuánto le cuesta al procesador preparar el dibujo de Aelyra. No dice nada de la tarjeta gráfica. */
    private static void medirCuerpo(net.neoforged.neoforge.client.event.RenderLevelStageEvent evento) {
        if (!medirCuerpo || evento.getStage() != net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var mc = net.minecraft.client.Minecraft.getInstance();
        medirCuerpo = false;
        // De cada clase que haya, una: el costo de las demás es el mismo.
        var vistas = new java.util.HashSet<Class<?>>();
        for (var cual : mc.level.entitiesForRendering()) {
            if (!cual.getClass().getPackageName().matches("moonlight\\.cielo\\.(celestial|criatura)") || !vistas.add(cual.getClass())) continue;
            medirUno(cual);
        }
    }

    private static <T extends net.minecraft.world.entity.Entity> void medirUno(T quien) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        var cuanto = new long[200];
        int capas = 0;
        long bytes = 0;
        for (int n = 0; n < cuanto.length; n++) {
            var hojas = new java.util.HashMap<net.minecraft.client.renderer.RenderType, com.mojang.blaze3d.vertex.BufferBuilder>();
            var memorias = new java.util.ArrayList<com.mojang.blaze3d.vertex.ByteBufferBuilder>();
            net.minecraft.client.renderer.MultiBufferSource pinceles = tipo -> hojas.computeIfAbsent(tipo, t -> {
                var memoria = new com.mojang.blaze3d.vertex.ByteBufferBuilder(1 << 21);
                memorias.add(memoria);
                return new com.mojang.blaze3d.vertex.BufferBuilder(memoria, t.mode(), t.format());
            });
            long antes = System.nanoTime();
            mc.getEntityRenderDispatcher().getRenderer(quien).render(quien, 0, 1, new com.mojang.blaze3d.vertex.PoseStack(), pinceles, 0xF000F0);
            cuanto[n] = System.nanoTime() - antes;
            if (n == 0) {
                capas = hojas.size();
                for (var hoja : hojas.values()) try (var malla = hoja.build()) {
                    if (malla != null) bytes += malla.drawState().vertexCount();
                }
            }
            memorias.forEach(com.mojang.blaze3d.vertex.ByteBufferBuilder::close);
        }
        java.util.Arrays.sort(cuanto);
        System.out.printf("CUERPO de %s%s: %d vértices en %d capas; la mitad de las veces tarda menos de %d us, y 9 de cada 10 menos de %d us%n", quien.getClass().getSimpleName(),
            quien instanceof moonlight.cielo.celestial.Aelyra ella ? " en la fase " + (ella.fase() + 1) + ", " + ella.accion() : "", bytes, capas, cuanto[100] / 1000, cuanto[180] / 1000);
    }

    private void fotoTajo(int desde, String nombre) {
        // Dice en qué tick iba: la foto es del último cuadro dibujado, que puede ser algo anterior.
        cliente(() -> System.out.println("TAJO " + nombre + " desde " + (aelyra() == null ? "?" : aelyra().tiempo(0))), 0);
        fotoCuando(() -> aelyra() != null && aelyra().accion() == moonlight.cielo.logica.celestial.Accion.TAJO_CRECIENTE && aelyra().tiempo(0) >= desde, nombre);
    }

    /** Desde aquí se mira, contado desde el centro de la arena. */
    private void mirarSantuario(double x, double y, double z, float giro, float altura) {
        servidor((mundo, jugador) -> {
            var a = moonlight.cielo.celestial.Santuario.centro().add(x, y, z);
            jugador.teleportTo(moonlight.cielo.celestial.Santuario.mundo(jugador.getServer()), a.x, a.y, a.z, giro, altura);
        }, 70);
    }

    private void enRuinas(BlockPos[] altar, double x, double y, double z, float giro, float mira) {
        servidor((mundo, jugador) -> {
            var a = Vec3.atBottomCenterOf(altar[0]).add(x, y, z);
            jugador.teleportTo(jugador.getServer().getLevel(Mar.LLAVE), a.x, a.y, a.z, giro, mira);
        }, 60);
    }

    // El paseo del video: segundo, lugar desde el centro de la arena, giro y mirada.
    private static final double[][] PASEO = {{0, 0, .2, 46, 180, -13}, {3, 0, .2, 44, 180, -15}, {9, 0, .4, 2, 180, -22}, {15, 0, .4, -2, 180, -27},
        {20, 0, 3.5, -26, 180, -24}, {24, 0, 5.2, -33, 180, -26}};
    private boolean paseando, quieto;
    private double empezoPaseo = -1, paro = -1;

    /** Graba tantos ticks. Lo que pase entre una toma y la siguiente no sale en el video. */
    private void toma(boolean camina, int ticks) {
        cliente(() -> {
            tomando = true;
            if (paro >= 0) empezoVideo += this.ticks - paro;
            else if (empezoVideo < 0 && tomando) empezoVideo = this.ticks;
            quieto = !camina;
            paseando = camina;
            grabando = !AUDIO;
            System.out.printf(java.util.Locale.ROOT, "TOMA|%.3f|%d|%d%n", empezoVideo < 0 ? 0 : (this.ticks - empezoVideo) / 20, ticks, System.currentTimeMillis());
        }, ticks);
        cliente(() -> {
            grabando = tomando = false;
            quieto = paseando = false;
            paro = this.ticks;
            System.out.println("VIDEO cuadros " + cuadros);
        }, 0);
    }

    private void pasear(double ahora) {
        if (empezoPaseo < 0) empezoPaseo = ahora;
        double t = (ahora - empezoPaseo) / 20;
        int n = 0;
        while (n < PASEO.length - 2 && PASEO[n + 1][0] <= t) n++;
        var a = PASEO[n];
        var b = PASEO[n + 1];
        double k = Math.clamp((t - a[0]) / (b[0] - a[0]), 0, 1);
        k = k * k * (3 - 2 * k);
        var yo = juego.player;
        var donde = moonlight.cielo.celestial.Santuario.centro().add(a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k, a[3] + (b[3] - a[3]) * k);
        yo.setPos(donde);
        yo.xo = yo.xOld = donde.x;
        yo.yo = yo.yOld = donde.y;
        yo.zo = yo.zOld = donde.z;
        yo.setDeltaMovement(Vec3.ZERO);
        yo.setYRot(180);
        yo.yRotO = 180;
        yo.setXRot((float) (a[5] + (b[5] - a[5]) * k));
        yo.xRotO = yo.getXRot();
    }

    private static void tocarAltar(ServerPlayer jugador, BlockPos donde) {
        jugador.gameMode.useItemOn(jugador, jugador.level(), jugador.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND,
            new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(donde), net.minecraft.core.Direction.UP, donde, false));
    }

    private static final String PREFIJO = System.getenv("MOONLIGHT_PREFIJO") == null ? "" : System.getenv("MOONLIGHT_PREFIJO");
    /** Cuántas veces se dibuja el cielo para medirlo. */
    private static final int MEDIR = 400;
    private static String midiendo;

    /** Cuánto le cuesta al procesador el cielo de la dimensión en que se está. No dice nada de la tarjeta gráfica. */
    private void medirCielo(String cual) {
        cliente(() -> midiendo = cual, 10);
    }

    private static void medirCielo(net.neoforged.neoforge.client.event.RenderLevelStageEvent evento) {
        if (midiendo == null || evento.getStage() != net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY) return;
        var mundo = net.minecraft.client.Minecraft.getInstance().level;
        var cuanto = new long[MEDIR];
        for (int n = 0; n < MEDIR; n++) {
            long antes = System.nanoTime();
            mundo.effects().renderSky(mundo, evento.getRenderTick(), 0.5F, evento.getModelViewMatrix(), evento.getCamera(), evento.getProjectionMatrix(), false, () -> {});
            cuanto[n] = System.nanoTime() - antes;
        }
        java.util.Arrays.sort(cuanto);
        System.out.println("CIELO " + midiendo + ": la mitad de las veces tarda menos de " + cuanto[MEDIR / 2] / 1000 + " us; 9 de cada 10, menos de " + cuanto[MEDIR * 9 / 10] / 1000 + " us");
        midiendo = null;
    }

    /** Lo que puede fallar con Iris: los tres cielos del mod, el aviso del tajo y las partículas. */
    private void shaders() {
        cliente(() -> juego.options.hideGui = true, 0);
        cielo("cometa", 7, 17000);
        servidor((mundo, jugador) -> {
            jugador.getAbilities().flying = true;
            jugador.onUpdateAbilities();
            jugador.teleportTo(mundo.getServer().getLevel(Mar.LLAVE), 0.5, 92, 0.5, 0, -8);
        }, 200);
        foto("mar");
        servidor((mundo, jugador) -> {
            orden("moonlight santuario construir");
            jugador.getServer().getCommands().performPrefixedCommand(jugador.createCommandSourceStack().withPermission(2).withSuppressedOutput(), "moonlight santuario ver");
        }, 200);
        mirarSantuario(0, 0, 46, 180, -14);
        foto("entrada");
        medirCielo("santuario");
        mirarSantuario(0, 0, 0, 180, -24);
        // Tres momentos: para ver también las gemas que pasan por detrás de la Luna.
        foto("centro");
        servidor((mundo, jugador) -> {}, 160);
        foto("centro_2");
        servidor((mundo, jugador) -> {}, 160);
        foto("centro_3");
        mirarSantuario(-30, 0, 20, 160, -16);
        foto("costado");
        mirarSantuario(0, 5, -33, 180, -26);
        foto("trono");
        mirarSantuario(0, 0, 14, 180, 0);
        servidor((mundo, jugador) -> jugador.getServer().getCommands().performPrefixedCommand(
            jugador.createCommandSourceStack().withPermission(2).withSuppressedOutput(), "moonlight aelyra aqui"), 30);
        servidor((mundo, jugador) -> {
            var pelea = moonlight.cielo.celestial.Encuentro.actual();
            // Con shaders cada cuadro tarda: más lento, para que la foto no sea de antes del ataque.
            orden("tick rate 2");
            if (pelea != null) pelea.atacar(moonlight.cielo.logica.celestial.Accion.TAJO_CRECIENTE);
        }, 0);
        fotoTajo(8, "tajo_8");
        fotoTajo(20, "tajo");
        servidor((mundo, jugador) -> orden("tick rate 20"), 60);
        mirarSantuario(0, 5, 14, 180, 18);
        ambiente(false, "I");
        mirarSantuario(0, 5, 14, 180, 18);
        for (var accion : new moonlight.cielo.logica.celestial.Accion[] {moonlight.cielo.logica.celestial.Accion.LLUVIA_LUNAR, moonlight.cielo.logica.celestial.Accion.GRAVEDAD}) {
            servidor((mundo, jugador) -> {
                orden("tick rate 2");
                var pelea = moonlight.cielo.celestial.Encuentro.actual();
                if (pelea != null) pelea.atacar(accion);
            }, 0);
            fotoAtaque(accion, 20, accion == moonlight.cielo.logica.celestial.Accion.GRAVEDAD ? "gravedad" : "lluvia");
            servidor((mundo, jugador) -> orden("tick rate 20"), 100);
        }
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 2"), 60);
        anteAelyra(0, 8, 1.5, 10);
        foto("fase_dos");
        ambiente(false, "II");
        for (var paso : new Object[][] {{"danza", 50}, {"plumas", 27}, {"meteoritos", 46}, {"serafines", 48}, {"reflejo", 52}}) {
            // Los que van hacia la persona se miran de costado.
            boolean aparte = paso[0].equals("danza") || paso[0].equals("reflejo");
            anteAelyra(0, aparte ? 8 : 12, aparte ? 0 : 4, 6);
            if (aparte) camara(paso[0].equals("danza") ? new double[] {11, 5, 9, 0, 4} : new double[] {5, 2.4, 9, 0, 4.5});
            servidor((mundo, jugador) -> {
                orden("tick rate 3");
                orden("moonlight aelyra ataque " + paso[0]);
            }, 0);
            var accion = switch ((String) paso[0]) {
                case "danza" -> moonlight.cielo.logica.celestial.Accion.DANZA;
                case "plumas" -> moonlight.cielo.logica.celestial.Accion.PLUMAS;
                case "meteoritos" -> moonlight.cielo.logica.celestial.Accion.METEORITOS;
                case "serafines" -> moonlight.cielo.logica.celestial.Accion.SERAFINES;
                default -> moonlight.cielo.logica.celestial.Accion.REFLEJO_LUNAR;
            };
            fotoAtaque(accion, (int) paso[1], (String) paso[0]);
            if (paso[0].equals("serafines")) {
                fotoCuando(() -> alrededor(moonlight.cielo.celestial.SerafinLunar.class).stream().anyMatch(uno -> uno.rayo() != null && juego.level.getGameTime() - uno.rayo().nace() >= 31), "rayo");
                servidor((mundo, jugador) -> orden("kill @e[type=moonlight_cielo:serafin_lunar]"), 2);
            }
            if (paso[0].equals("reflejo")) fotoCuando(() -> alrededor(moonlight.cielo.celestial.ReflejoLunar.class).stream().anyMatch(uno -> uno.momento() == moonlight.cielo.logica.celestial.Reflejo.Momento.BUSCA), "reflejo_entero");
            if (aparte) camara(null);
            servidor((mundo, jugador) -> orden("tick rate 20"), 90);
        }
        escudo();
        servidor((mundo, jugador) -> orden("tick rate 20"), 60);
        anteAelyra(0, 8, 1.5, 10);
        foto("fase_tres");
        ambiente(false, "III");
        servidor((mundo, jugador) -> {
            orden("tick rate 20");
            orden("moonlight aelyra fin");
        }, 5);
    }

    /** El santuario de punta a cabo: el altar de afuera, la llegada, la invocación, el tajo y la salida. */
    private void santuario() {
        var altar = new BlockPos[1];
        servidor((mundo, jugador) -> {
            var mar = mundo.getServer().getLevel(Mar.LLAVE);
            altar[0] = moonlight.cielo.celestial.Ruinas.altarCercano(mar, BlockPos.ZERO);
            System.out.println("SANTUARIO altar en " + altar[0]);
            jugador.setGameMode(GameType.SPECTATOR);
            jugador.getInventory().clearContent();
            jugador.getInventory().selected = 0;
            jugador.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(moonlight.cielo.celestial.Celestial.CORONA_DORMIDA.get()));
            jugador.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(moonlight.cielo.castillo.Castillos.ALMA.get()));
            jugador.teleportTo(mar, altar[0].getX() + 26, altar[0].getY() + 14, altar[0].getZ() + 30, 139, 22);
        }, 400);
        foto("100_ruinas");
        enRuinas(altar, 0, 0, 13, 180, 0);
        foto("100b_ruinas_entrada");
        enRuinas(altar, -13, 9, 12, -133, 30);
        foto("100c_ruinas_costado");
        servidor((mundo, jugador) -> jugador.setGameMode(GameType.CREATIVE), 5);
        enRuinas(altar, 0, -1, 4, 180, 8);
        foto("100_altar_afuera");
        cliente(() -> juego.options.hideGui = true, 0);
        enRuinas(altar, 2.6, 0.2, 5.2, 154, -2);
        servidor((mundo, jugador) -> orden("tick rate 5"), 2);
        toma(false, 12);
        cliente(() -> {
            if (paro >= 0) empezoVideo += ticks - paro;
            quieto = grabando = true;
        }, 0);
        servidor((mundo, jugador) -> tocarAltar(jugador, altar[0]), 5);
        foto("101_corona_despierta");
        servidor((mundo, jugador) -> {}, 32);
        servidor((mundo, jugador) -> tocarAltar(jugador, altar[0]), 5);
        foto("101b_carga");
        pasos.add(new Paso(() -> juego.level.getBlockState(altar[0]).getValue(moonlight.cielo.celestial.AltarCelestialBloque.ABIERTO), () -> {}, 6));
        for (int n = 1; n <= 5; n++) {
            foto("102_se_abre_" + n);
            servidor((mundo, jugador) -> {}, n < 4 ? 0 : 60);
        }
        cliente(() -> {
            grabando = quieto = false;
            paro = ticks;
        }, 0);
        servidor((mundo, jugador) -> orden("tick rate 20"), 10);
        cliente(() -> juego.options.hideGui = false, 0);
        enRuinas(altar, 0, -1, 4, 180, 8);
        servidor((mundo, jugador) -> jugador.getInventory().setItem(2, new net.minecraft.world.item.ItemStack(moonlight.cielo.celestial.Celestial.CORONA_DORMIDA.get())), 20);
        cliente(() -> juego.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(juego.player)), 10);
        foto("102b_inventario");
        cliente(() -> juego.setScreen(null), 5);
        servidor((mundo, jugador) -> tocarAltar(jugador, altar[0]), 45);
        foto("103_llegada");
        servidor((mundo, jugador) -> {}, 90);
        foto("104_llegada_sin_letrero");
        servidor((mundo, jugador) -> jugador.setGameMode(net.minecraft.world.level.GameType.SPECTATOR), 5);
        cliente(() -> juego.options.hideGui = true, 0);
        mirarSantuario(0, 0, 46, 180, -14);
        foto("120_cielo_desde_la_entrada");
        mirarSantuario(0, 0, 0, 180, -24);
        foto("121_cielo_desde_el_centro");
        medirCielo("santuario");
        mirarSantuario(0, 5, -33, 180, -26);
        foto("122_cielo_desde_el_trono");
        mirarSantuario(0, 5, -36, 0, -8);
        foto("123_del_trono_a_la_entrada");
        mirarSantuario(0, 0, 0, 90, -12);
        foto("124_cielo_al_costado");
        servidor((mundo, jugador) -> orden("tick rate 4"), 3);
        toma(true, 484);
        servidor((mundo, jugador) -> orden("tick rate 20"), 40);
        cliente(() -> juego.options.hideGui = false, 0);
        mirarSantuario(0, 1, -20, 180, -8);
        foto("105_altar_y_trono");
        mirarSantuario(0, 0, -27, 180, -20);
        foto("105b_trono_de_cerca");
        mirarSantuario(12, 1, -12, -135, -12);
        foto("105c_obelisco_apagado");
        mirarSantuario(18, 0.2, 2, -90, 40);
        foto("105d_piso");
        mirarSantuario(20, 2, 12, -75, -25);
        foto("105e_pilar_del_este");
        mirarSantuario(-18, 1.5, 14, -135, -6);
        foto("106_obelisco_y_pilares");
        mirarSantuario(0, 2, -36, 0, -4);
        foto("107_desde_el_trono");
        mirarSantuario(0, 62, 62, 180, 48);
        foto("108_desde_arriba");
        mirarSantuario(92, 22, 74, 130, 9);
        foto("109_desde_afuera");
        mirarSantuario(40, 3, 40, -45, 6);
        foto("110_borde_y_nubes");
        servidor((mundo, jugador) -> {
            jugador.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            for (int n = 1; n <= 4; n++) orden("moonlight santuario obelisco " + n + " true");
        }, 5);
        mirarSantuario(12, 1, -12, -135, -12);
        foto("111_obelisco_encendido");
        mirarSantuario(0, 0, 14, 180, 0);
        servidor((mundo, jugador) -> tocarAltar(jugador, moonlight.cielo.celestial.Santuario.altar()), 72);
        foto("112_invocacion");
        servidor((mundo, jugador) -> {}, 14);
        foto("112b_invocacion_26");
        servidor((mundo, jugador) -> {}, 50);
        cuerpo("112");
        faseUno();
        mirarSantuario(0, 0, 14, 180, 0);
        servidor((mundo, jugador) -> {
            var pelea = moonlight.cielo.celestial.Encuentro.actual();
            if (pelea != null) pelea.atacar(moonlight.cielo.logica.celestial.Accion.TAJO_CRECIENTE);
        }, 0);
        fotoTajo(20, "113_tajo_en_el_santuario");
        servidor((mundo, jugador) -> {}, 45);
        mirarSantuario(0, 13, 9, 180, 58);
        servidor((mundo, jugador) -> {
            var pelea = moonlight.cielo.celestial.Encuentro.actual();
            if (pelea != null) pelea.atacar(moonlight.cielo.logica.celestial.Accion.TAJO_CRECIENTE);
        }, 0);
        fotoTajo(8, "113b_tajo_desde_arriba_8");
        fotoTajo(20, "113c_tajo_desde_arriba_20");
        fotoTajo(28, "113d_tajo_desde_arriba_28");
        servidor((mundo, jugador) -> orden("kill @e[type=moonlight_cielo:aelyra]"), 80);
        foto("114_victoria");
        servidor((mundo, jugador) -> tocarAltar(jugador, moonlight.cielo.celestial.Santuario.altar()), 60);
        cliente(() -> System.out.println("SANTUARIO de vuelta en " + juego.level.dimension().location() + " " + juego.player.position()), 0);
        foto("115_de_vuelta");
        cliente(() -> juego.setScreen(new moonlight.cielo.cliente.LibroPantalla(0, false)), 30);
        libro(Entrada.Seccion.LUGARES, null, "116_libro_lugares");
        cliente(() -> juego.setScreen(new moonlight.cielo.cliente.LibroPantalla(0, true)), 30);
        libro(Entrada.Seccion.LUGARES, Entrada.GEMAS_LUNARES, "117_libro_gemas_1");
        for (int n = 2; n <= 4; n++) {
            cliente(() -> juego.screen.keyPressed(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT, 0, 0), 5);
            foto("117_libro_gemas_" + n);
        }
        cliente(() -> juego.setScreen(null), 5);
    }

    /** El duelo con Aelyra, sobre un piso claro: el aviso y el golpe, desde arriba, de frente y con desnivel. */
    private void duelo() {
        servidor((mundo, jugador) -> {
            orden("time set 6000");
            for (var donde : BlockPos.betweenClosed(base.offset(-24, -1, -24), base.offset(24, -1, 24))) mundo.setBlock(donde, Mar.LADRILLO.get().defaultBlockState(), 2);
        }, 20);
        mirar(0, 0, -18, 0, 0);
        servidor((mundo, jugador) -> jugador.getServer().getCommands().performPrefixedCommand(jugador.createCommandSourceStack().withPermission(2), "moonlight aelyra aqui"), 25);
        foto("90_aelyra");
        cuerpo("90");
        for (int vez = 0; vez < 2; vez++) {
            String como = vez == 0 ? "91_frente_" : "92_arriba_";
            if (vez == 1) {
                servidor((mundo, jugador) -> {
                    for (var donde : BlockPos.betweenClosed(base.offset(3, 0, -14), base.offset(9, 0, 6))) mundo.setBlock(donde, Mar.LADRILLO.get().defaultBlockState(), 2);
                }, 5);
                mirar(0, 21, -10, 0, 90);
            }
            for (int t : new int[] {6, 13, 23, 28}) {
                if (t == 6) servidor((mundo, jugador) -> {
                    var pelea = moonlight.cielo.celestial.Encuentro.actual();
                    if (pelea != null) pelea.atacar(moonlight.cielo.logica.celestial.Accion.TAJO_CRECIENTE);
                }, 0);
                fotoTajo(t, como + t);
            }
            servidor((mundo, jugador) -> {}, 40);
        }
        mirar(0, 3, -20, 0, 12);
        servidor((mundo, jugador) -> orden("moonlight aelyra fase 3"), 14);
        foto("93_cambia_de_fase");
        servidor((mundo, jugador) -> orden("moonlight aelyra fin"), 20);
        foto("94_se_fue");
        // La arena temporal, y de vuelta.
        servidor((mundo, jugador) -> jugador.getServer().getCommands().performPrefixedCommand(jugador.createCommandSourceStack().withPermission(2), "moonlight aelyra probar"), 90);
        foto("95_arena_llegada");
        servidor((mundo, jugador) -> {
            var pelea = moonlight.cielo.celestial.Encuentro.actual();
            if (pelea != null) pelea.atacar(moonlight.cielo.logica.celestial.Accion.TAJO_CRECIENTE);
        }, 0);
        fotoTajo(20, "96_arena_tajo");
        servidor((mundo, jugador) -> {
            jugador.getAbilities().flying = true;
            jugador.onUpdateAbilities();
            jugador.teleportTo(jugador.serverLevel(), 2048.5, 198, 2020.5, 0, 38);
        }, 40);
        foto("97_arena_desde_arriba");
        servidor((mundo, jugador) -> orden("moonlight aelyra fin"), 60);
        cliente(() -> System.out.println("ARENA de vuelta en " + juego.level.dimension().location() + " " + juego.player.position().subtract(Vec3.atLowerCornerOf(base))), 0);
        foto("98_de_vuelta");
        servidor((mundo, jugador) -> {
            for (var donde : BlockPos.betweenClosed(base.offset(-24, -1, -24), base.offset(24, 0, 24))) {
                mundo.setBlock(donde, (donde.getY() < base.getY() ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(), 2);
            }
        }, 20);
    }

    private void cielo(String nombre, int noche, int hora) {
        servidor((mundo, jugador) -> {
            orden("time set " + hora);
            orden("moonlight noche " + noche);
        }, 10);
        mirar(0, 0, 0, -38, -42);
        foto(nombre);
    }

    private void mirar(int x, int y, int z, float giro, float altura) {
        servidor((mundo, jugador) -> {
            jugador.getAbilities().flying = y > 0;
            jugador.onUpdateAbilities();
            jugador.teleportTo(mundo, base.getX() + x + 0.5, base.getY() + y, base.getZ() + z + 0.5, giro, altura);
        }, 60);
    }

    private void foto(String nombre) {
        cliente(() -> {
            boolean antes = juego.options.hideGui;
            Screenshot.grab(juego.gameDirectory, PREFIJO + nombre + ".png", juego.getMainRenderTarget(), texto -> System.out.println("VISTA " + nombre));
            juego.options.hideGui = antes;
        }, 10);
    }

    private void cliente(Runnable hacer, int espera) {
        pasos.add(new Paso(() -> true, hacer, espera));
    }

    private interface EnServidor {
        void hacer(ServerLevel mundo, ServerPlayer jugador);
    }

    private void servidor(EnServidor hacer, int espera) {
        pasos.add(new Paso(() -> true, () -> {
            var servidor = juego.getSingleplayerServer();
            servidor.execute(() -> hacer.hacer(servidor.overworld(), servidor.getPlayerList().getPlayers().getFirst()));
        }, espera));
    }

    private void orden(String texto) {
        var servidor = juego.getSingleplayerServer();
        servidor.getCommands().performPrefixedCommand(servidor.createCommandSourceStack().withSuppressedOutput(), texto);
    }
}
