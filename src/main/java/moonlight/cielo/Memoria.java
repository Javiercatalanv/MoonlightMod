package moonlight.cielo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.IntStream;
import moonlight.cielo.logica.Ciclo;
import moonlight.cielo.logica.Constelacion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Lo que el mundo recuerda: el ciclo, el cielo de cada persona y los hilos. */
public final class Memoria extends SavedData {
    private record Marca(BlockPos donde, int cometa) {}

    private static final int CRATERES = 2000;
    private static final long SIN_EMPEZAR = Long.MIN_VALUE;

    private long inicio = SIN_EMPEZAR;
    private long cometa = SIN_EMPEZAR;
    private int caidos;
    /** Cuántos cometas han caído en este mundo. */
    private int numero;
    /** El último cometa que rompió el cielo. */
    private long grieta = SIN_EMPEZAR;
    private final Set<BlockPos> vigias = new HashSet<>();
    /** Si ya se armó la isla de llegada del Mar de la Luna. */
    private boolean isla;
    /** Dónde abrió cada cráter y de qué cometa fue, del más viejo al más nuevo. */
    private final List<Marca> crateres = new ArrayList<>();
    /** Ordenado, para que cada dibujo quede siempre en el mismo lugar del cielo. */
    private final Map<UUID, List<Integer>> cielo = new TreeMap<>();
    private final Map<UUID, UUID> hilos = new HashMap<>();
    private final Map<UUID, Long> viajes = new HashMap<>();

    public static Memoria de(MinecraftServer servidor) {
        return servidor.overworld().getDataStorage().computeIfAbsent(new Factory<>(Memoria::new, Memoria::leer), MoonLightCielo.ID);
    }

    public Ciclo ciclo(long tiempo) {
        if (inicio == SIN_EMPEZAR) empezar(Ciclo.dia(tiempo));
        return new Ciclo(inicio, Opciones.LARGO.get());
    }

    public void empezar(long dia) {
        inicio = dia;
        cometa = SIN_EMPEZAR;
        grieta = SIN_EMPEZAR;
        caidos = 0;
        setDirty();
    }

    /** Cuántos fragmentos de este cometa ya cayeron. */
    public int caidos(long cual) {
        if (cometa != cual) {
            cometa = cual;
            caidos = 0;
            numero++;
            setDirty();
        }
        return caidos;
    }

    public boolean seRompio(long cual) {
        return grieta == cual;
    }

    public void rompio(long cual) {
        grieta = cual;
        setDirty();
    }

    public Set<BlockPos> vigias() {
        return vigias;
    }

    public void vigila(BlockPos donde, boolean esta) {
        if (esta ? vigias.add(donde.immutable()) : vigias.remove(donde)) setDirty();
    }

    public boolean hayIsla() {
        return isla;
    }

    public void armoIsla() {
        isla = true;
        setDirty();
    }

    public int numero() {
        return Math.max(1, numero);
    }

    /** El mineral de cometa que puso alguien, y de qué cometa es. 0 si no lo recuerda. */
    private final Map<net.minecraft.core.GlobalPos, Integer> puestos = new HashMap<>();

    public void puso(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> mundo, BlockPos donde, int cual) {
        puestos.put(net.minecraft.core.GlobalPos.of(mundo, donde.immutable()), cual);
        setDirty();
    }

    /** De qué cometa era el que alguien puso ahí, y lo olvida. Nulo si ahí no puso nadie. */
    public Integer quitar(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> mundo, BlockPos donde) {
        var cual = puestos.remove(net.minecraft.core.GlobalPos.of(mundo, donde));
        if (cual != null) setDirty();
        return cual;
    }

    public void abrio(BlockPos donde) {
        // El cráter nuevo trae su propio mineral.
        puestos.keySet().removeIf(p -> p.dimension() == net.minecraft.world.level.Level.OVERWORLD && Fragmentos.cerca(donde, p.pos()));
        crateres.add(new Marca(donde.immutable(), numero()));
        if (crateres.size() > CRATERES) crateres.removeFirst();
        setDirty();
    }

    /** 0 si ahí no hay un cráter conocido. Si se pisan dos, manda el último. */
    public int cometaDe(BlockPos donde) {
        for (int n = crateres.size() - 1; n >= 0; n--) if (Fragmentos.cerca(crateres.get(n).donde, donde)) return crateres.get(n).cometa;
        return 0;
    }

    public void cayo() {
        caidos++;
        setDirty();
    }

    public Map<UUID, List<Integer>> cielo() {
        return cielo;
    }

    public void dibujar(UUID quien, List<Integer> estrellas) {
        if (estrellas.isEmpty()) cielo.remove(quien);
        else cielo.put(quien, List.copyOf(estrellas));
        setDirty();
    }

    public UUID pareja(UUID quien) {
        return hilos.get(quien);
    }

    public void unir(UUID uno, UUID otro) {
        cortar(uno);
        cortar(otro);
        hilos.put(uno, otro);
        hilos.put(otro, uno);
        setDirty();
    }

    /** Con quién estaba, o nada. */
    public UUID cortar(UUID quien) {
        var otro = hilos.remove(quien);
        if (otro != null) {
            hilos.remove(otro);
            setDirty();
        }
        return otro;
    }

    public boolean yaViajo(UUID quien, long dia) {
        return viajes.getOrDefault(quien, -1L) == dia;
    }

    public void viajo(UUID quien, long dia) {
        viajes.put(quien, dia);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag datos, HolderLookup.Provider registros) {
        datos.putLong("inicio", inicio);
        datos.putLong("cometa", cometa);
        datos.putInt("caidos", caidos);
        datos.putInt("numero", numero);
        datos.putBoolean("isla", isla);
        datos.putLong("grieta", grieta);
        datos.putLongArray("vigias", vigias.stream().mapToLong(BlockPos::asLong).toArray());
        datos.putLongArray("crateres", crateres.stream().mapToLong(marca -> marca.donde.asLong()).toArray());
        datos.putIntArray("crateres_cometa", crateres.stream().mapToInt(Marca::cometa).toArray());
        var dibujos = new CompoundTag();
        cielo.forEach((quien, estrellas) ->
            dibujos.putIntArray(quien.toString(), estrellas.stream().mapToInt(Integer::intValue).toArray()));
        datos.put("cielo", dibujos);
        var minerales = new net.minecraft.nbt.ListTag();
        puestos.forEach((donde, cual) -> {
            var uno = new CompoundTag();
            uno.putString("mundo", donde.dimension().location().toString());
            uno.putLong("lugar", donde.pos().asLong());
            uno.putInt("cometa", cual);
            minerales.add(uno);
        });
        datos.put("minerales", minerales);
        var pares = new CompoundTag();
        hilos.forEach((uno, otro) -> pares.putUUID(uno.toString(), otro));
        datos.put("hilos", pares);
        var dias = new CompoundTag();
        viajes.forEach((quien, dia) -> dias.putLong(quien.toString(), dia));
        datos.put("viajes", dias);
        return datos;
    }

    private static Memoria leer(CompoundTag datos, HolderLookup.Provider registros) {
        var memoria = new Memoria();
        memoria.inicio = datos.getLong("inicio");
        memoria.cometa = datos.getLong("cometa");
        memoria.caidos = datos.getInt("caidos");
        memoria.numero = datos.getInt("numero");
        memoria.isla = datos.getBoolean("isla");
        if (datos.contains("grieta")) memoria.grieta = datos.getLong("grieta");
        for (long vigia : datos.getLongArray("vigias")) memoria.vigias.add(BlockPos.of(vigia));
        long[] lugares = datos.getLongArray("crateres");
        int[] cometas = datos.getIntArray("crateres_cometa");
        for (int n = 0; n < Math.min(lugares.length, cometas.length); n++) {
            memoria.crateres.add(new Marca(BlockPos.of(lugares[n]), cometas[n]));
        }
        var dibujos = datos.getCompound("cielo");
        for (var quien : dibujos.getAllKeys()) {
            var estrellas = IntStream.of(dibujos.getIntArray(quien)).boxed().toList();
            if (Constelacion.valida(estrellas)) memoria.cielo.put(UUID.fromString(quien), estrellas);
        }
        for (var cada : datos.getList("minerales", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            var uno = (CompoundTag) cada;
            var mundo = net.minecraft.resources.ResourceLocation.tryParse(uno.getString("mundo"));
            if (mundo != null) memoria.puestos.put(net.minecraft.core.GlobalPos.of(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, mundo),
                BlockPos.of(uno.getLong("lugar"))), uno.getInt("cometa"));
        }
        var pares = datos.getCompound("hilos");
        for (var quien : pares.getAllKeys()) memoria.hilos.put(UUID.fromString(quien), pares.getUUID(quien));
        var dias = datos.getCompound("viajes");
        for (var quien : dias.getAllKeys()) memoria.viajes.put(UUID.fromString(quien), dias.getLong(quien));
        return memoria;
    }
}
