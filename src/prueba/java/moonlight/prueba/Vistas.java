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
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre evento) -> {
            if (grabando) seguirAlRey(ahora(evento.getPartialTick()));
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
        pasos.add(new Paso(cuando, () -> Screenshot.grab(juego.gameDirectory, nombre + ".png", juego.getMainRenderTarget(),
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

    private static moonlight.cielo.mar.Eclipse jefe;
    private static moonlight.cielo.castillo.MoonKing rey;
    private static void di(String que) { System.out.println("SONDA " + que); }
    private static void estado(String cuando, ServerPlayer j) {
        var mar = j.getServer().getLevel(Mar.LLAVE);
        di(cuando + ": reloj " + mar.getGameTime() + ", eclipse tick " + jefe.tickCount + " quitado " + jefe.getRemovalReason() + " vida " + jefe.getHealth() + "/" + jefe.getMaxHealth()
            + " | rey tick " + rey.tickCount + " quitado " + rey.getRemovalReason() + " vida " + rey.getHealth() + "/" + rey.getMaxHealth());
    }

    private void preparar() {
        servidor((mundo, j) -> {
            j.setGameMode(GameType.CREATIVE);
            var prueba = moonlight.cielo.criatura.Criaturas.REY.get().create(mundo);
            for (double v : new double[] {1000, 1024, 1200, 1800, 3600}) {
                prueba.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(v);
                di("vida pedida " + v + " queda " + prueba.getMaxHealth());
            }
            var mar = j.getServer().getLevel(Mar.LLAVE);
            Islas.preparar(mar);
            j.teleportTo(mar, 0.5, 64.1, 34.5, 0, 0);
        }, 100);
        servidor((mundo, j) -> {
            var mar = j.getServer().getLevel(Mar.LLAVE);
            Eclipse.invocar(mar, Islas.ALTAR);
            jefe = mar.getEntitiesOfClass(Eclipse.class, new net.minecraft.world.phys.AABB(Islas.ALTAR).inflate(64)).getFirst();
            var trono = new BlockPos(0, 64, 26);
            mar.setBlockAndUpdate(trono, moonlight.cielo.castillo.Castillos.TRONO.get().defaultBlockState());
            rey = moonlight.cielo.castillo.MoonKing.invocar(mar, trono);
        }, 60);
        servidor((mundo, j) -> {
            jefe.setHealth(jefe.getMaxHealth() * 0.8F);
            rey.setHealth(rey.getMaxHealth() * 0.8F);
            estado("antes de salir", j);
            var s = j.getServer().overworld();
            j.teleportTo(s, s.getSharedSpawnPos().getX() + .5, 150, s.getSharedSpawnPos().getZ() + .5, 0, 0);
            j.getAbilities().flying = true;
            j.onUpdateAbilities();
        }, 200);
        servidor((mundo, j) -> estado("200 ticks afuera", j), 300);
        servidor((mundo, j) -> estado("500 ticks afuera", j), 500);
        servidor((mundo, j) -> estado("1000 ticks afuera", j), 700);
        servidor((mundo, j) -> {
            estado("1700 ticks afuera", j);
            j.teleportTo(j.getServer().getLevel(Mar.LLAVE), 0.5, 64.1, 34.5, 0, 0);
        }, 100);
        servidor((mundo, j) -> {
            var mar = j.getServer().getLevel(Mar.LLAVE);
            estado("de vuelta", j);
            for (var e : mar.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, new net.minecraft.world.phys.AABB(Islas.ALTAR).inflate(80)))
                di("de vuelta hay " + e.getType() + " vida " + e.getHealth() + "/" + e.getMaxHealth() + " es la misma " + (e == jefe || e == rey));
            // Qué tan alto llega el terreno.
            for (int[] c : new int[][] {{0, 0}, {2048, 2048}, {4096, 0}, {0, 4096}, {-3000, 3000}, {8192, 8192}}) {
                int alto = 0, castillos = 0;
                long t = System.nanoTime();
                for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
                    var trozo = mar.getChunk((c[0] >> 4) + x, (c[1] >> 4) + z);
                    if (!trozo.getAllStarts().isEmpty()) castillos++;
                    for (int a = 0; a < 16; a++) for (int b = 0; b < 16; b++)
                        alto = Math.max(alto, trozo.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, a, b));
                }
                di("terreno en " + c[0] + "," + c[1] + ": llega a y=" + alto + ", castillos " + castillos + ", " + (System.nanoTime() - t) / 1_000_000 + " ms");
            }
            long t = System.nanoTime();
            int n = 0;
            for (var d : BlockPos.betweenClosed(new BlockPos(2048 - 30, 179, 2048 - 30), new BlockPos(2048 + 30, 180, 2048 + 30))) {
                if (Math.hypot(d.getX() - 2048, d.getZ() - 2048) > 30) continue;
                mar.setBlock(d, Mar.LADRILLO.get().defaultBlockState(), 18);
                n++;
            }
            di("arena de prueba: " + n + " bloques en " + (System.nanoTime() - t) / 1_000_000 + " ms");
        }, 60);
        foto("sonda");
    }


    private void libro(Entrada.Seccion seccion, Entrada entrada, String nombre) {
        cliente(() -> {
            if (juego.screen instanceof moonlight.cielo.cliente.LibroPantalla libro) libro.ir(seccion, entrada);
        }, 5);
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
        }, () -> Screenshot.grab(juego.gameDirectory, nombre + ".png", juego.getMainRenderTarget(), texto -> System.out.println("VISTA " + nombre)), 0));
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
            Screenshot.grab(juego.gameDirectory, nombre + ".png", juego.getMainRenderTarget(), texto -> System.out.println("VISTA " + nombre));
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
