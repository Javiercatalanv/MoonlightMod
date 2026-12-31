package moonlight.cielo.cliente.dominio;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import moonlight.cielo.Dominios;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Registro;
import moonlight.cielo.Tronos;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.castillo.TronoBloque;
import moonlight.cielo.celestial.Santuario;
import moonlight.cielo.cliente.Shaders;
import moonlight.cielo.logica.Catedral;
import moonlight.cielo.logica.dominio.Despertar;
import moonlight.cielo.logica.dominio.Sitio;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.AddSectionGeometryEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Los tronos de Vaelkor y de Aelyra, con los modelos aprobados. La piedra va dentro de la malla del terreno: se arma una vez, se ilumina y se
 * descarta como cualquier bloque, y no cuesta nada por cuadro. Solo las gemas y la llama se dibujan aparte, y solo si están a la vista.
 *
 * Nada de esto toca el mundo. Si en el palacio alguien construyó donde va el modelo, o el santuario todavía no se rehace, se ve el trono de antes.
 */
public final class DibujoTronos {
    private enum Cual { VAELKOR, AELYRA }

    /** Una cara de un cubo: sus cuatro esquinas en dieciseisavos, dónde está en la textura y cuándo se enciende, o -1. */
    private record Cara(float[] puntos, float[] uv, Direction hacia, int inicio) {}

    private record Modelo(List<Cara> todas, List<Cara> gemas, TextureAtlasSprite piel, RenderType brillo, RenderType suave, float[] llama, int color) {}

    /** Un trono en este mundo. */
    private static final class Puesto {
        final Cual cual;
        final BlockPos base;
        final int vueltas;
        final AABB caja;
        volatile boolean va;
        boolean llama, visto;
        double llamaDesde = -1000;

        Puesto(Cual cual, BlockPos base, int vueltas) {
            this.cual = cual;
            this.base = base.immutable();
            this.vueltas = vueltas;
            caja = new AABB(base).inflate(3, 0, 3).expandTowards(0, 9, 0);
        }

        BlockPos lugar(int x, int y, int z) {
            var p = Sitio.girar(x, z, vueltas);
            return base.offset(p[0], y, p[1]);
        }
    }

    private static final double LEJOS = 128;
    private static final int CADA = 10;
    /** De frente, de costado y desde arriba, como los pinta el visor de ChatGPT. */
    private static final float[] TONO = {0.7F, 1, 0.92F, 0.92F, 0.74F, 0.74F};

    private static volatile Map<Cual, Modelo> modelos = Map.of();
    private static volatile List<Puesto> puestos = List.of();
    /** Los bloques que cubre un trono a la vista: el de antes, que no se dibuja, y la luna vieja del muro, que queda como el resto del arco. */
    private static volatile LongSet cubiertos = LongSets.EMPTY_SET;
    private static final Map<BlockPos, Tronos.Aviso> ESTADOS = new HashMap<>();
    /** Los que acaban de terminar de despertar, y cuándo. */
    private static final Map<BlockPos, Long> APAGAN = new HashMap<>();
    private static ClientLevel mundo;
    private static int cuenta;

    private DibujoTronos() {}

    static void registrar(IEventBus bus) {
        bus.addListener(DibujoTronos::cocer);
        NeoForge.EVENT_BUS.register(DibujoTronos.class);
    }

    // ------------------------------------------------------------- los recursos

    private static void cocer(ModelEvent.ModifyBakingResult evento) {
        var nuevos = new EnumMap<Cual, Modelo>(Cual.class);
        try {
            var recursos = Minecraft.getInstance().getResourceManager();
            for (var cual : Cual.values()) {
                var nombre = "trono_" + cual.name().toLowerCase(java.util.Locale.ROOT);
                nuevos.put(cual, leer(recursos, cual, evento.getTextureGetter().apply(new Material(InventoryMenu.BLOCK_ATLAS, MoonLightCielo.id("block/" + nombre))),
                    MoonLightCielo.id("textures/entity/" + nombre + "_brillo.png")));
            }
            for (var bloque : List.of(Castillos.TRONO.get(), Registro.BLOQUE_LUNAR.get())) for (var estado : bloque.getStateDefinition().getPossibleStates()) {
                evento.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(estado), (donde, modelo) -> new ModeloCedido(modelo));
            }
            modelos = nuevos;
        } catch (IOException | RuntimeException problema) {
            modelos = Map.of();
            LogUtils.getLogger().warn("MoonLight: los tronos de los soberanos no se pudieron preparar, y se ven como antes", problema);
        }
    }

    private static Modelo leer(ResourceManager recursos, Cual cual, TextureAtlasSprite piel, ResourceLocation brillo) throws IOException {
        var todas = new ArrayList<Cara>();
        float[] llama = null;
        int color = 0;
        try (var texto = recursos.openAsReader(MoonLightCielo.id("tronos/" + cual.name().toLowerCase(java.util.Locale.ROOT) + ".txt"))) {
            for (String linea; (linea = texto.readLine()) != null;) {
                if (linea.isBlank() || linea.startsWith("#")) continue;
                var p = linea.split(" ");
                if (p[0].equals("llama")) {
                    llama = new float[] {Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3])};
                    color = Integer.parseInt(p[4], 16);
                    continue;
                }
                var n = new float[12];
                for (int i = 0; i < 12; i++) if (i != 6) n[i] = Float.parseFloat(p[i]);
                var hacia = Direction.from3DDataValue(Integer.parseInt(p[6]));
                float u0 = n[7], v0 = n[8], u1 = n[9], v1 = n[10];
                todas.add(new Cara(esquinas(hacia, n[0], n[1], n[2], n[3], n[4], n[5]), new float[] {u0, v0, u0, v1, u1, v1, u1, v0}, hacia, (int) n[11]));
            }
        }
        if (llama == null || todas.isEmpty()) throw new IOException("trono incompleto: " + cual);
        return new Modelo(List.copyOf(todas), todas.stream().filter(cara -> cara.inicio >= 0).toList(), piel, Brillo.de(brillo), Brillo.suave(brillo), llama, color);
    }

    /** En el mismo orden que las caras de los modelos de Minecraft. */
    private static float[] esquinas(Direction hacia, float x0, float y0, float z0, float x1, float y1, float z1) {
        return switch (hacia) {
            case DOWN -> new float[] {x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1};
            case UP -> new float[] {x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0};
            case NORTH -> new float[] {x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0};
            case SOUTH -> new float[] {x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1};
            case WEST -> new float[] {x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1};
            case EAST -> new float[] {x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0};
        };
    }

    // ------------------------------------------------------------- dónde están

    /** Una catedral conocida, con el mismo aviso que sus acabados. */
    static void conocer(Dominios.Aviso aviso) {
        entrar(Minecraft.getInstance().level);
        if (aviso.zona() != Sitio.Zona.V) return;
        var p = Sitio.girar(0, Catedral.TRONO_Z, aviso.vueltas());
        sumar(new Puesto(Cual.VAELKOR, aviso.origen().offset(p[0], Catedral.TRONO_Y, p[1]), aviso.vueltas()));
    }

    private static void sumar(Puesto nuevo) {
        if (puestos.stream().anyMatch(puesto -> puesto.base.equals(nuevo.base))) return;
        var todos = new ArrayList<>(puestos);
        todos.add(nuevo);
        puestos = List.copyOf(todos);
    }

    public static void recibir(Tronos.Aviso aviso) {
        entrar(Minecraft.getInstance().level);
        var antes = aviso.estado() == Tronos.Estado.CALMA ? ESTADOS.remove(aviso.trono()) : ESTADOS.put(aviso.trono(), aviso);
        if (antes != null && antes.estado() == Tronos.Estado.DESPIERTA && aviso.estado() != Tronos.Estado.DESPIERTA) APAGAN.put(aviso.trono(), aviso.desde());
        else APAGAN.remove(aviso.trono());
    }

    private static void entrar(ClientLevel actual) {
        if (mundo == actual) return;
        mundo = actual;
        ESTADOS.clear();
        APAGAN.clear();
        cubiertos = LongSets.EMPTY_SET;
        // El santuario está siempre en el mismo lugar de su dimensión, y su trono mira al medio.
        puestos = actual != null && actual.dimension() == Santuario.LLAVE ? List.of(new Puesto(Cual.AELYRA, Santuario.TRONO, 2)) : List.of();
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post evento) {
        var juego = Minecraft.getInstance();
        entrar(juego.level);
        if (mundo == null || juego.player == null || puestos.isEmpty() || ++cuenta % CADA != 0) return;
        boolean cambio = false;
        for (var puesto : puestos) {
            if (puesto.caja.distanceToSqr(juego.player.position()) > LEJOS * LEJOS) continue;
            boolean va = cabe(puesto);
            if (va != puesto.va) {
                puesto.va = va;
                cambio = true;
                cubrir();
                remallar(puesto);
            }
            boolean llama = va && arde(puesto);
            if (llama != puesto.llama) {
                puesto.llama = llama;
                // Si ya estaba encendida al llegar, está entera. Si se enciende con uno mirando, crece.
                puesto.llamaDesde = puesto.visto ? mundo.getGameTime() : -1000;
            }
            puesto.visto |= va;
        }
        if (cambio) LogUtils.getLogger().debug("MoonLight: tronos a la vista: {}", cuantos());
    }

    /** Si el modelo aprobado puede ir en ese lugar sin meterse en algo que alguien construyó. */
    private static boolean cabe(Puesto puesto) {
        if (!modelos.containsKey(puesto.cual) || mundo.getChunkSource().getChunkNow(puesto.base.getX() >> 4, puesto.base.getZ() >> 4) == null) return false;
        var base = mundo.getBlockState(puesto.base);
        if (puesto.cual == Cual.AELYRA) return base.is(Blocks.BARRIER);
        if (!base.is(Castillos.TRONO.get())) return false;
        for (int x = -3; x <= 3; x++) for (int y = 0; y < 9; y++) for (int z = -2; z <= 1; z++) {
            if ((x != 0 || y != 0 || z != 0) && !mundo.getBlockState(puesto.lugar(x, y, z)).isAir()) return false;
        }
        return true;
    }

    private static boolean arde(Puesto puesto) {
        var hay = ESTADOS.get(puesto.base);
        if (puesto.cual == Cual.AELYRA) return hay != null && hay.estado() == Tronos.Estado.LLAMA;
        var bloque = mundo.getBlockState(puesto.base);
        return hay == null && bloque.is(Castillos.TRONO.get()) && bloque.getValue(TronoBloque.VENCIDO);
    }

    private static void cubrir() {
        var nuevos = new LongOpenHashSet();
        for (var puesto : puestos) if (puesto.va && puesto.cual == Cual.VAELKOR) {
            nuevos.add(puesto.base.asLong());
            for (int x = -3; x <= 3; x++) for (int y = 0; y < 10; y++) nuevos.add(puesto.lugar(x, y, 2).asLong());
        }
        cubiertos = nuevos.isEmpty() ? LongSets.EMPTY_SET : nuevos;
    }

    /** Cómo se dibuja ese bloque si lo cubre un trono, o nulo si va como siempre. Lo preguntan los hilos que arman las mallas. */
    static BlockState como(BlockPos donde, BlockState estado) {
        var hay = cubiertos;
        if (hay.isEmpty() || !hay.contains(donde.asLong())) return null;
        return estado.is(Castillos.TRONO.get()) ? Blocks.AIR.defaultBlockState() : Castillos.OBSIDIANA_REAL.get().defaultBlockState();
    }

    private static void remallar(Puesto puesto) {
        var c = puesto.caja.inflate(1);
        for (int x = SectionPos.blockToSectionCoord(c.minX); x <= SectionPos.blockToSectionCoord(c.maxX); x++)
            for (int y = SectionPos.blockToSectionCoord(c.minY); y <= SectionPos.blockToSectionCoord(c.maxY); y++)
                for (int z = SectionPos.blockToSectionCoord(c.minZ); z <= SectionPos.blockToSectionCoord(c.maxZ); z++) Remalla.pedir(SectionPos.asLong(x, y, z));
    }

    // ------------------------------------------------------------- la piedra, en la malla del terreno

    @SubscribeEvent
    static void seccion(AddSectionGeometryEvent evento) {
        if (puestos.isEmpty() || !(evento.getLevel() instanceof ClientLevel actual)) return;
        var origen = evento.getSectionOrigin().immutable();
        for (var puesto : puestos) {
            var modelo = modelos.get(puesto.cual);
            if (puesto.va && modelo != null && puesto.caja.intersects(new AABB(origen).expandTowards(15, 15, 15)))
                evento.addRenderer(cuadro -> malla(puesto, modelo, actual, origen, cuadro.getOrCreateChunkBuffer(RenderType.solid()), cuadro.getPoseStack().last()));
        }
    }

    private static void malla(Puesto puesto, Modelo modelo, ClientLevel actual, BlockPos origen, VertexConsumer pincel, PoseStack.Pose pose) {
        var luces = new Long2IntOpenHashMap();
        luces.defaultReturnValue(-1);
        var p = new float[12];
        for (var cara : modelo.todas) {
            girar(cara.puntos, puesto.vueltas, p);
            float mx = 0, my = 0, mz = 0;
            for (int n = 0; n < 12; n += 3) {
                p[n] += puesto.base.getX() - origen.getX() + 0.5F;
                p[n + 1] += puesto.base.getY() - origen.getY();
                p[n + 2] += puesto.base.getZ() - origen.getZ() + 0.5F;
                mx += p[n] / 4;
                my += p[n + 1] / 4;
                mz += p[n + 2] / 4;
            }
            // Cada cara es de la sección donde está su medio.
            if (mx < 0 || mx >= 16 || my < 0 || my >= 16 || mz < 0 || mz >= 16) continue;
            var hacia = girar(cara.hacia, puesto.vueltas);
            float tono = actual.getShade(hacia, true);
            for (int n = 0; n < 4; n++) {
                float x = p[n * 3], y = p[n * 3 + 1], z = p[n * 3 + 2];
                int luz = luz(actual, luces, origen, x + hacia.getStepX() * 0.25F, y + hacia.getStepY() * 0.25F, z + hacia.getStepZ() * 0.25F);
                pincel.addVertex(pose, x, y, z).setColor(tono, tono, tono, 1F).setUv(modelo.piel.getU(cara.uv[n * 2]), modelo.piel.getV(cara.uv[n * 2 + 1]))
                    .setLight(luz).setNormal(pose, hacia.getStepX(), hacia.getStepY(), hacia.getStepZ());
            }
        }
    }

    /** La luz de ese punto, mezclando los ocho bloques que lo rodean. Los macizos, donde no hay ninguna, no cuentan. */
    private static int luz(ClientLevel actual, Long2IntOpenHashMap luces, BlockPos origen, float x, float y, float z) {
        int bx = Mth.floor(x - 0.5F), by = Mth.floor(y - 0.5F), bz = Mth.floor(z - 0.5F);
        float fx = x - 0.5F - bx, fy = y - 0.5F - by, fz = z - 0.5F - bz, bloque = 0, cielo = 0, peso = 0;
        for (int n = 0; n < 8; n++) {
            float k = ((n & 1) == 0 ? 1 - fx : fx) * ((n & 2) == 0 ? 1 - fy : fy) * ((n & 4) == 0 ? 1 - fz : fz);
            if (k <= 0) continue;
            var donde = origen.offset(bx + (n & 1), by + (n >> 1 & 1), bz + (n >> 2));
            int hay = luces.get(donde.asLong());
            if (hay < 0) {
                hay = actual.getBrightness(LightLayer.BLOCK, donde) << 4 | actual.getBrightness(LightLayer.SKY, donde);
                luces.put(donde.asLong(), hay);
            }
            if (hay == 0) continue;
            bloque += k * (hay >> 4);
            cielo += k * (hay & 15);
            peso += k;
        }
        return peso <= 0 ? 0 : Math.round(bloque / peso * 16) | Math.round(cielo / peso * 16) << 16;
    }

    private static void girar(float[] desde, int vueltas, float[] hasta) {
        for (int n = 0; n < 12; n += 3) {
            float x = desde[n] / 16, z = desde[n + 2] / 16;
            hasta[n + 1] = desde[n + 1] / 16;
            hasta[n] = switch (vueltas) { case 1 -> -z; case 2 -> -x; case 3 -> z; default -> x; };
            hasta[n + 2] = switch (vueltas) { case 1 -> x; case 2 -> -z; case 3 -> -x; default -> z; };
        }
    }

    private static Direction girar(Direction hacia, int vueltas) {
        for (int n = 0; n < vueltas && hacia.getAxis().isHorizontal(); n++) hacia = hacia.getClockWise();
        return hacia;
    }

    // ------------------------------------------------------------- las gemas y la llama

    /** Suma su luz sin tapar nada. Se acerca un pelo a la cámara: va justo encima de la piedra, que está en otra malla. */
    private static final class Brillo extends RenderStateShard {
        private Brillo() {
            super("moonlight_trono", () -> {}, () -> {});
        }

        static RenderType de(ResourceLocation cual) {
            return RenderType.create("moonlight_trono", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1 << 17, false, false,
                RenderType.CompositeState.builder().setShaderState(RENDERTYPE_EYES_SHADER).setTextureState(new TextureStateShard(cual, false, false))
                    .setTransparencyState(ADDITIVE_TRANSPARENCY).setWriteMaskState(COLOR_WRITE).setLayeringState(VIEW_OFFSET_Z_LAYERING).createCompositeState(false));
        }

        /**
         * Solo para MakeUp, que deja blanco todo lo que suma luz sin mirar cuánto se pidió, incluso en reposo. Los demás quedan como estaban.
         * Esto es el color de la gema a plena luz, más o menos transparente: nunca puede quedar más claro que su dibujo.
         */
        static RenderType suave(ResourceLocation cual) {
            return RenderType.create("moonlight_trono_suave", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1 << 17, false, true,
                RenderType.CompositeState.builder().setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER).setTextureState(new TextureStateShard(cual, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).setWriteMaskState(COLOR_WRITE)
                    .setLayeringState(VIEW_OFFSET_Z_LAYERING).createCompositeState(false));
        }
    }

    private static final RenderType FUEGO = RenderType.entityCutoutNoCull(ResourceLocation.withDefaultNamespace("textures/misc/white.png"));

    @SubscribeEvent
    static void dibujar(RenderLevelStageEvent evento) {
        if (evento.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || puestos.isEmpty() || mundo == null) return;
        var camara = evento.getCamera().getPosition();
        double ahora = mundo.getGameTime() + evento.getPartialTick().getGameTimeDeltaPartialTick(false);
        var pose = evento.getPoseStack();
        var pinceles = Minecraft.getInstance().renderBuffers().bufferSource();
        for (var puesto : puestos) {
            var modelo = modelos.get(puesto.cual);
            if (!puesto.va || modelo == null || puesto.caja.distanceToSqr(camara) > LEJOS * LEJOS || !evento.getFrustum().isVisible(puesto.caja)) continue;
            pose.pushPose();
            pose.translate(puesto.base.getX() + 0.5 - camara.x, puesto.base.getY() - camara.y, puesto.base.getZ() + 0.5 - camara.z);
            pose.mulPose(Axis.YP.rotationDegrees(-90 * puesto.vueltas));
            pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
            var tipo = Shaders.quema() ? modelo.suave : modelo.brillo;
            gemas(puesto, modelo, ahora, pose.last(), pinceles.getBuffer(tipo), tipo == modelo.suave);
            pinceles.endBatch(tipo);
            if (puesto.llama) {
                llama(modelo, ahora, (float) Mth.clamp((ahora - puesto.llamaDesde) / Despertar.CRECE, 0, 1), pose.last(), pinceles.getBuffer(FUEGO));
                pinceles.endBatch(FUEGO);
            }
            pose.popPose();
        }
    }

    private static void gemas(Puesto puesto, Modelo modelo, double ahora, PoseStack.Pose pose, VertexConsumer pincel, boolean suave) {
        var hay = ESTADOS.get(puesto.base);
        boolean despierta = hay != null && hay.estado() == Tronos.Estado.DESPIERTA;
        Long termino = APAGAN.get(puesto.base);
        double calma = puesto.llama ? Despertar.EPILOGO : Despertar.REPOSO;
        // Con shaders lo que suma luz se quema a blanco.
        double tope = !suave && Shaders.activos() ? 0.55 : 1;
        for (var cara : modelo.gemas) {
            // Lo que ya se encendió no se apaga hasta que aparezca, aunque el aviso tarde en llegar.
            double fuerza = despierta ? Despertar.fuerza(Math.min(Despertar.DURA, ahora - hay.desde()), cara.inicio)
                : termino != null ? Despertar.apaga(ahora - termino, cara.inicio, calma) : calma;
            int cuanto = Mth.clamp((int) Math.round(255 * fuerza * tope), 0, 255), color = suave ? cuanto << 24 | 0xFFFFFF : 0xFF000000 | cuanto * 0x010101;
            for (int n = 0; n < 4; n++) {
                pincel.addVertex(pose, cara.puntos[n * 3], cara.puntos[n * 3 + 1], cara.puntos[n * 3 + 2]).setColor(color).setUv(cara.uv[n * 2], cara.uv[n * 2 + 1])
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
            }
        }
        if (termino != null && ahora - termino > Despertar.BAJA) APAGAN.remove(puesto.base);
    }

    /** Siete tramos apilados, un corazón blanco y ocho chispas que suben girando. No quema, no choca y no ilumina bloques. */
    private static void llama(Modelo modelo, double ahora, float crece, PoseStack.Pose pose, VertexConsumer pincel) {
        // Se cuenta en una vuelta larga para que el seno no pierda precisión en mundos viejos.
        double t = ahora % 240000;
        float[] donde = modelo.llama;
        double abajo = donde[1] + 1 + Math.sin(t * 0.13) * 0.65, z = donde[2];
        double[] radios = {2.5, 4, 4.5, 3.5, 2.5, 1.6, 0.8};
        for (int j = 0; j < 7; j++) {
            double r = radios[j] * crece, x = donde[0] + j * j * 0.05 * Math.sin(t * 0.24 + j * 0.25);
            caja(pincel, pose, x - r, abajo + j * 2 * crece, z - r, x + r, abajo + (j * 2 + 2) * crece, z + r, modelo.color);
        }
        for (int j = 0; j < 3; j++) {
            double r = (2.5 - j * 0.65) * crece;
            caja(pincel, pose, donde[0] - r, abajo + j * 2 * crece, z - 5 * crece, donde[0] + r, abajo + (j * 2 + 2) * crece, z - 3 * crece, 0xFFFFFF);
        }
        if (crece < 1) return;
        for (int j = 0; j < 8; j++) {
            double va = (t + j * 9) % 52, a = va * 0.06 + j * 2, x = donde[0] + Math.sin(a) * 6, zz = z + Math.cos(a) * 6, y = abajo + 3 + va * 0.46;
            caja(pincel, pose, x, y, zz, x + 0.7, y + 0.7, zz + 0.7, modelo.color);
        }
    }

    private static void caja(VertexConsumer pincel, PoseStack.Pose pose, double x0, double y0, double z0, double x1, double y1, double z1, int color) {
        for (var hacia : Direction.values()) {
            float k = TONO[hacia.get3DDataValue()];
            int tono = 0xFF000000 | Math.round((color >> 16 & 255) * k) << 16 | Math.round((color >> 8 & 255) * k) << 8 | Math.round((color & 255) * k);
            var p = esquinas(hacia, (float) x0, (float) y0, (float) z0, (float) x1, (float) y1, (float) z1);
            for (int n = 0; n < 12; n += 3) pincel.addVertex(pose, p[n], p[n + 1], p[n + 2]).setColor(tono).setUv(0.5F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        }
    }

    // ------------------------------------------------------------- para las pruebas

    /** Cuántos tronos aprobados se ven ahora en este mundo. */
    public static int cuantos() {
        return (int) puestos.stream().filter(puesto -> puesto.va).count();
    }

    /** Cuántas secciones faltan por rehacerse con lo que cambió. */
    public static int porRehacer() {
        return Remalla.faltan();
    }

    /** Si arde la llama del trono que está ahí. */
    public static boolean arde(BlockPos donde) {
        return puestos.stream().anyMatch(puesto -> puesto.base.equals(donde) && puesto.llama);
    }

    /** Hace cuántos ticks se está despertando, o -1. */
    public static long despierta(BlockPos donde) {
        var hay = ESTADOS.get(donde);
        return hay == null || hay.estado() != Tronos.Estado.DESPIERTA || mundo == null ? -1 : mundo.getGameTime() - hay.desde();
    }
}
