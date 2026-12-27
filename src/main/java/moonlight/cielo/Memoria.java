package moonlight.cielo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.IntStream;
import moonlight.cielo.logica.Ciclo;
import moonlight.cielo.logica.Constelacion;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Lo que el mundo recuerda: el ciclo, el cielo de cada persona y los hilos. */
public final class Memoria extends SavedData {
    private static final long SIN_EMPEZAR = Long.MIN_VALUE;

    private long inicio = SIN_EMPEZAR;
    private long cometa = SIN_EMPEZAR;
    private int caidos;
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
        caidos = 0;
        setDirty();
    }

    /** Cuántos fragmentos de este cometa ya cayeron. */
    public int caidos(long cual) {
        if (cometa != cual) {
            cometa = cual;
            caidos = 0;
            setDirty();
        }
        return caidos;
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
        var dibujos = new CompoundTag();
        cielo.forEach((quien, estrellas) ->
            dibujos.putIntArray(quien.toString(), estrellas.stream().mapToInt(Integer::intValue).toArray()));
        datos.put("cielo", dibujos);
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
        var dibujos = datos.getCompound("cielo");
        for (var quien : dibujos.getAllKeys()) {
            var estrellas = IntStream.of(dibujos.getIntArray(quien)).boxed().toList();
            if (Constelacion.valida(estrellas)) memoria.cielo.put(UUID.fromString(quien), estrellas);
        }
        var pares = datos.getCompound("hilos");
        for (var quien : pares.getAllKeys()) memoria.hilos.put(UUID.fromString(quien), pares.getUUID(quien));
        var dias = datos.getCompound("viajes");
        for (var quien : dias.getAllKeys()) memoria.viajes.put(UUID.fromString(quien), dias.getLong(quien));
        return memoria;
    }
}
