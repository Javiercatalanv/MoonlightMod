package moonlight.prueba;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.logica.mar.Reparto;
import moonlight.cielo.logica.mar.SelectorHuellas;
import moonlight.cielo.mar.Mar;
import moonlight.cielo.mar.Terreno;
import moonlight.cielo.mar.Vestigios;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Los vestigios y las huellas en un mundo de verdad, con la semilla fija. Lo corre herramientas/probar_vestigios.sh. */
@EventBusSubscriber(modid = "moonlight_prueba")
public final class VestigiosPrueba {
    private static final String VA = System.getenv("MOONLIGHT_VESTIGIOS");
    private static VestigiosPrueba actual;

    private record Paso(String que, BooleanSupplier cuando, Runnable hacer) {}

    private record Celda(BlockPos donde, BlockState estado, CompoundTag datos) {}

    private final MinecraftServer servidor;
    private final ServerLevel mar;
    private final ArrayDeque<Paso> pasos = new ArrayDeque<>();

    @SubscribeEvent
    static void tick(ServerTickEvent.Post evento) {
        if (VA == null || evento.getServer().getTickCount() < 40) return;
        if (actual == null) actual = new VestigiosPrueba(evento.getServer());
        actual.avanzar();
    }

    private void avanzar() {
        var paso = pasos.peek();
        if (paso == null) return;
        try {
            if (!paso.cuando.getAsBoolean()) return;
            paso.hacer.run();
            System.out.println("VESTIGIOS bien: " + paso.que);
            pasos.poll();
        } catch (Throwable problema) {
            System.out.println("VESTIGIOS failed at: " + paso.que + ": " + problema);
            problema.printStackTrace(System.out);
            pasos.clear();
            servidor.halt(false);
        }
    }

    private void paso(String que, Runnable hacer) {
        pasos.add(new Paso(que, () -> true, hacer));
    }

    static void que(boolean cierto, String que) {
        if (!cierto) throw new AssertionError("no se cumple: " + que);
    }

    private VestigiosPrueba(MinecraftServer servidor) {
        this.servidor = servidor;
        mar = servidor.getLevel(Mar.LLAVE);
        servidor.getCommands().performPrefixedCommand(servidor.createCommandSourceStack().withSuppressedOutput(), "gamerule doMobSpawning false");
        switch (VA) {
            case "ida" -> generar(false);
            case "vuelta" -> generar(true);
            case "viejo" -> frontera();
            default -> throw new AssertionError(VA);
        }
        paso("todo", () -> {
            System.out.println("VESTIGIOS " + VA + " completa");
            servidor.halt(false);
        });
    }

    private Vestigios.Plan plan(int cx, int cz) {
        return Vestigios.planear(mar.getSeed(), mar.getChunkSource().randomState(), new ChunkPos(cx, cz));
    }

    private boolean candidato(int cx, int cz) {
        var cual = mar.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(MoonLightCielo.id("vestigios"));
        return cual.placement().isStructureChunk(mar.getChunkSource().getGeneratorState(), cx, cz);
    }

    private static String familia(Vestigios.Plan plan) {
        return plan.eleccion().ruta().replaceAll("vestigios/([a-z]+).*", "$1");
    }

    /** Las celdas de una plantilla ya giradas y en su lugar. */
    private List<Celda> celdas(String ruta, int giro, BlockPos origen) {
        var datos = mar.getStructureManager().get(MoonLightCielo.id(ruta)).orElseThrow().save(new CompoundTag());
        var paleta = new ArrayList<BlockState>();
        for (var uno : datos.getList("palette", Tag.TAG_COMPOUND)) paleta.add(NbtUtils.readBlockState(mar.holderLookup(Registries.BLOCK), (CompoundTag) uno).rotate(Rotation.values()[giro]));
        var salen = new ArrayList<Celda>();
        for (var uno : datos.getList("blocks", Tag.TAG_COMPOUND)) {
            var bloque = (CompoundTag) uno;
            var p = bloque.getList("pos", Tag.TAG_INT);
            salen.add(new Celda(origen.offset(new BlockPos(p.getInt(0), p.getInt(1), p.getInt(2)).rotate(Rotation.values()[giro])), paleta.get(bloque.getInt("state")),
                bloque.contains("nbt") ? bloque.getCompound("nbt") : null));
        }
        return salen;
    }

    private static BlockPos origen(Vestigios.Plan plan) {
        int g = plan.eleccion().cuartos(), hasta = plan.eleccion().ancho() - 1;
        return plan.esquina().offset(g == 1 || g == 2 ? hasta : 0, 0, g >= 2 ? hasta : 0);
    }

    /** Cuántas celdas están como en la plantilla. */
    private int calzan(List<Celda> celdas, StringBuilder mal) {
        int bien = 0;
        for (var celda : celdas) {
            var hay = mar.getBlockState(celda.donde);
            if (hay == celda.estado) bien++;
            else if (mal.length() < 600) mal.append("\n   ").append(celda.donde.toShortString()).append(" pide ").append(celda.estado).append(" y hay ").append(hay);
        }
        return bien;
    }

    private void revisar(int cx, int cz, Vestigios.Plan plan) {
        var celdas = celdas(plan.eleccion().ruta(), plan.eleccion().cuartos(), origen(plan));
        var mal = new StringBuilder();
        int bien = calzan(celdas, mal), cofres = 0;
        for (var celda : celdas) {
            if (celda.datos == null || !celda.datos.contains("LootTable")) continue;
            que(mar.getBlockEntity(celda.donde) instanceof RandomizableContainerBlockEntity cofre && cofre.getLootTable() != null
                && cofre.getLootTable().location().equals(MoonLightCielo.id("chests/ruina")) && cofre.getLootTableSeed() != 0, "el cofre de " + celda.donde + " tiene su botín sin abrir");
            que(mar.getBlockState(celda.donde.above()).isAir() || !mar.getBlockState(celda.donde.above()).isRedstoneConductor(mar, celda.donde.above()), "la tapa del cofre está libre");
            cofres++;
        }
        // Apoyada: bajo cada bloque de la base hay algo macizo.
        int piso = plan.esquina().getY(), aire = 0;
        for (var celda : celdas) if (celda.donde.getY() == piso && mar.getBlockState(celda.donde.below()).isAir()) aire++;
        System.out.println("VESTIGIOS " + plan.eleccion().ruta() + " giro " + plan.eleccion().cuartos() + " en " + plan.esquina().toShortString() + " desde el trozo " + cx + " " + cz + ": " + bien + " de "
            + celdas.size() + " celdas, " + cofres + " cofres, al aire " + aire + mal);
        que(bien == celdas.size() && aire == 0, "está entera y apoyada");
    }

    private final Map<String, List<int[]>> salen = new TreeMap<>();

    private void generar(boolean alReves) {
        paso("el relieve calculado es el del generador", () -> {
            var generador = mar.getChunkSource().getGenerator();
            var azar = mar.getChunkSource().randomState();
            int miradas = 0;
            for (int n = 0; n < 8; n++) {
                int x0 = n * 416 - 1600, z0 = 800 - n * 304;
                var suelo = Terreno.suelo(azar, x0, z0, 32);
                for (int x = 0; x < 32; x += 3) for (int z = 0; z < 32; z += 5) {
                    int hay = generador.getBaseHeight(x0 + x, z0 + z, Heightmap.Types.WORLD_SURFACE_WG, mar, azar), dice = suelo.alto(x, z);
                    que(hay == Math.max(dice, 0), "en " + (x0 + x) + " " + (z0 + z) + " el generador dice " + hay + " y aquí " + dice);
                    miradas++;
                }
            }
            System.out.println("VESTIGIOS relieve: " + miradas + " columnas iguales");
        });
        paso("sorteos y aceptaciones", () -> {
            int n = Integer.getInteger("moonlight.vestigios.radio", 350), candidatos = 0;
            var cuentas = new TreeMap<String, Map<Vestigios.Destino, Integer>>();
            long antes = System.nanoTime();
            for (int cx = -n; cx < n; cx++) for (int cz = -n; cz < n; cz++) {
                if (!candidato(cx, cz)) continue;
                candidatos++;
                var plan = plan(cx, cz);
                cuentas.computeIfAbsent(familia(plan), f -> new EnumMap<>(Vestigios.Destino.class)).merge(plan.destino(), 1, Integer::sum);
                if (plan.destino() == Vestigios.Destino.SALE) salen.computeIfAbsent(familia(plan), f -> new ArrayList<>()).add(new int[] {cx, cz});
            }
            double tardo = (System.nanoTime() - antes) / 1e6;
            int todos = salen.values().stream().mapToInt(List::size).sum();
            cuentas.forEach((familia, suyas) -> System.out.println("VESTIGIOS sorteo " + familia + ": " + suyas));
            System.out.printf(java.util.Locale.ROOT, "VESTIGIOS densidad: %d candidatos y %d puestos en %d trozos, uno cada %.0f; %.2f ms por candidato%n", candidatos, todos, 4 * n * n, 4.0 * n * n / Math.max(1, todos), tardo / candidatos);
            que(todos > 0, "sale alguno");
        });
        paso("se generan enteros", () -> {
            int[] frontera = null;
            for (var familia : salen.entrySet()) {
                var lista = new ArrayList<int[]>();
                // Los más cercanos, uno por cada giro si los hay.
                var giros = new java.util.HashSet<Integer>();
                var orden = new ArrayList<>(familia.getValue());
                orden.sort(java.util.Comparator.comparingInt(p -> Math.abs(p[0]) + Math.abs(p[1])));
                for (var p : orden) if (lista.size() < 4 && giros.add(plan(p[0], p[1]).eleccion().cuartos())) lista.add(p);
                if (alReves) Collections.reverse(lista);
                for (var p : lista) {
                    var trozos = new ArrayList<ChunkPos>();
                    for (int x = -1; x <= 2; x++) for (int z = -1; z <= 2; z++) trozos.add(new ChunkPos(p[0] + x, p[1] + z));
                    if (alReves) Collections.reverse(trozos);
                    for (var t : trozos) mar.getChunk(t.x, t.z);
                    var plan = plan(p[0], p[1]);
                    revisar(p[0], p[1], plan);
                    // Uno que pise dos trozos, para la prueba del mundo viejo.
                    int lado = plan.eleccion().ancho() - 1, x0 = plan.esquina().getX() >> 4, x1 = plan.esquina().getX() + lado >> 4;
                    if (frontera == null && x0 != x1) frontera = new int[] {x1, plan.esquina().getZ() >> 4, p[0], p[1]};
                }
            }
            if (frontera != null) System.out.println("VESTIGIOS frontera " + frontera[0] + " " + frontera[1] + " " + frontera[2] + " " + frontera[3]);
        });
        paso("las huellas y las ruinas", () -> {
            int cx0 = 40, cz0 = -20, n = 40, propuestas = 0, puestas = 0, ruinas = 0, islas = 0;
            var trozos = new ArrayList<ChunkPos>();
            for (int x = 0; x < n; x++) for (int z = 0; z < n; z++) trozos.add(new ChunkPos(cx0 + x, cz0 + z));
            if (alReves) Collections.reverse(trozos);
            long antes = System.nanoTime();
            for (var t : trozos) mar.getChunk(t.x, t.z);
            double tardo = (System.nanoTime() - antes) / 1e6 / trozos.size();
            Collections.sort(trozos, java.util.Comparator.comparingLong(ChunkPos::toLong));
            var lista = new StringBuilder();
            for (var t : trozos) {
                if (mar.getHeight(Heightmap.Types.WORLD_SURFACE, t.getMiddleBlockX(), t.getMiddleBlockZ()) > 0) islas++;
                if (Reparto.ruina(mar.getSeed(), t.x, t.z) != null) ruinas++;
                var plan = SelectorHuellas.proponer(mar.getSeed(), t.x, t.z, false, Reparto.HUELLA).orElse(null);
                if (plan == null) continue;
                propuestas++;
                int piso = Terreno.suelo(mar.getChunkSource().randomState(), t.getMinBlockX(), t.getMinBlockZ(), 16).apoya(plan.x(), plan.z(), plan.ancho(), plan.fondo(), plan.cimientos(), 1);
                if (piso < 0) continue;
                var mal = new StringBuilder();
                var celdas = celdas(plan.ruta(), plan.giro(), new BlockPos(t.getMinBlockX() + plan.origenX(), piso - plan.cimientos(), t.getMinBlockZ() + plan.origenZ()));
                int bien = calzan(celdas, mal);
                if (bien == celdas.size()) {
                    puestas++;
                    lista.append(plan.ruta()).append(plan.giro()).append(t);
                } else que(bien * 2 < celdas.size(), plan.ruta() + " quedó a medias en " + t + ": " + bien + " de " + celdas.size() + mal);
            }
            System.out.printf(java.util.Locale.ROOT, "VESTIGIOS huellas: %d propuestas y %d puestas en %d trozos (%d con isla al medio), una cada %.0f; %d lugares de ruina; %.1f ms por trozo%n",
                propuestas, puestas, trozos.size(), islas, trozos.size() / (double) Math.max(1, puestas), ruinas, tardo);
            System.out.println("VESTIGIOS firma " + Integer.toHexString(lista.toString().hashCode()));
        });
    }

    /** Un mundo donde la versión anterior ya había generado uno de los trozos que toca un vestigio: no se pone nada, ni ahí ni al lado. */
    private void frontera() {
        paso("junto a terreno viejo no queda media ruina", () -> {
            var p = System.getenv("MOONLIGHT_FRONTERA").split(" ");
            int vx = Integer.parseInt(p[0]), vz = Integer.parseInt(p[1]), cx = Integer.parseInt(p[2]), cz = Integer.parseInt(p[3]);
            var esta = mar.registryAccess().registryOrThrow(Registries.STRUCTURE).get(Vestigios.CUAL);
            var plan = plan(cx, cz);
            que(plan.destino() == Vestigios.Destino.SALE, "el sorteo es el mismo que en un mundo nuevo");
            que(mar.getChunk(vx, vz).getReferencesForStructure(esta).isEmpty(), "el trozo viejo no sabe de los vestigios");
            for (int x = -1; x <= 2; x++) for (int z = -1; z <= 2; z++) mar.getChunk(cx + x, cz + z);
            // Minecraft ya había repartido las estructuras de los trozos de alrededor, aunque no estuvieran generados: ahí tampoco empieza ninguna.
            var inicio = mar.getChunk(cx, cz).getStartForStructure(esta);
            System.out.println("VESTIGIOS frontera: empieza " + (inicio != null && inicio.isValid()));
            var celdas = celdas(plan.eleccion().ruta(), plan.eleccion().cuartos(), origen(plan));
            // Lo natural también es piedra y polvo: se cuentan las que no salen solas.
            long propias = celdas.stream().filter(c -> !c.estado.isAir() && !c.estado.is(Mar.PIEDRA.get())).count();
            long hay = celdas.stream().filter(c -> !c.estado.isAir() && !c.estado.is(Mar.PIEDRA.get()) && mar.getBlockState(c.donde).is(c.estado.getBlock())).count();
            System.out.println("VESTIGIOS frontera: " + plan.eleccion().ruta() + ", " + hay + " de " + propias + " bloques propios puestos");
            que(hay == 0, "no se puso nada");
        });
        paso("y lejos de lo viejo sí salen", () -> {
            int puestos = 0;
            for (int x = -60; x < 60 && puestos < 2; x++) for (int z = -60; z < 0 && puestos < 2; z++) {
                if (!candidato(x, z) || plan(x, z).destino() != Vestigios.Destino.SALE) continue;
                for (int i = 0; i <= 1; i++) for (int j = 0; j <= 1; j++) mar.getChunk(x + i, z + j);
                revisar(x, z, plan(x, z));
                puestos++;
            }
            que(puestos == 2, "dos enteros en el mismo mundo");
        });
    }
}
