package moonlight.cielo.celestial;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/** Lo que el mundo recuerda del santuario. Va en su propio archivo, aparte de `Memoria`: los mundos de antes parten sin él. */
public final class MemoriaCelestial extends SavedData {
    private static final String ARCHIVO = "moonlight_cielo_celestial";

    public enum Estado { DORMIDO, ABRIENDO, ABIERTO, PELEA, VICTORIA }

    /** Algo que espera aparecer junto a un altar. `de` es la única persona que puede tomarlo, o nulo si es de cualquiera. */
    record Pendiente(GlobalPos altar, UUID de, ItemStack que, int experiencia) {}

    Estado estado = Estado.DORMIDO;
    /** El altar de afuera por el que se abrió. Se conserva después de cerrar, para saber a dónde mandar a los rezagados. */
    GlobalPos altar;
    UUID portador;
    final Set<UUID> participantes = new LinkedHashSet<>();
    /** Quienes murieron en esta pelea: no vuelven a ella. */
    final Set<UUID> caidos = new LinkedHashSet<>();
    /** Cuántas veces ha vencido cada persona. */
    final Map<UUID, Integer> victorias = new HashMap<>();
    /** Quienes estaban desconectados cuando los demás vencieron, y cuántos ticks les quedan para volver y que cuente. */
    final Map<UUID, Integer> porVolver = new HashMap<>();
    /** Lo que se ganó cada persona y todavía no recibe. Se anota al vencer, una sola vez, y espera lo que haga falta. */
    final Map<UUID, List<ItemStack>> premios = new HashMap<>();
    /** Quienes ya se ganaron la corona: es una por persona. */
    final Set<UUID> coronados = new LinkedHashSet<>();
    /** Quienes ya recibieron el trofeo: también es uno por persona. */
    final Set<UUID> trofeos = new LinkedHashSet<>();
    /** Quienes ya recibieron el mapa del Moon King. */
    final Set<UUID> mapas = new LinkedHashSet<>();
    /** Quienes descubrieron el secreto del estanque. */
    final Set<UUID> juramentos = new LinkedHashSet<>();
    /** Quienes ya oyeron el juramento de los dos, al abrir por primera vez las seis alas. También les abre el último pliego del libro. */
    final Set<UUID> vocesEclipse = new LinkedHashSet<>();
    /** Hasta cuándo esperan las seis alas y las defensas de la corona, en el reloj del mundo principal. */
    final Map<UUID, Long> eclipseHasta = new HashMap<>(), defensaHasta = new HashMap<>();
    /** Lo que encontró cada persona en sus visitas, un bit por lugar de `Recuerdos`. */
    final Map<UUID, Integer> recuerdos = new HashMap<>();
    /** Lo que ganaron quienes acaban de vencer: tres minutos para llevarse materiales. Nulo si no hay nada en curso. */
    Recoleccion.Sesion cosecha;
    /** La última que se cerró: no vuelve a servir aunque aparezca otra vez. */
    UUID gastada;
    final List<Pendiente> pendientes = new ArrayList<>();
    /** Ya aparecieron en su altar, pero ese mundo todavía no se guarda en el disco. */
    final List<Pendiente> entregados = new ArrayList<>();

    static MemoriaCelestial de(MinecraftServer servidor) {
        return servidor.overworld().getDataStorage().computeIfAbsent(new Factory<>(MemoriaCelestial::new, MemoriaCelestial::leer), ARCHIVO);
    }

    /** Escribe ya al disco: aquí hay cosas de la gente, y no se puede esperar al guardado de cada cinco minutos. */
    void asegurar(MinecraftServer servidor) {
        setDirty();
        servidor.overworld().getDataStorage().save();
    }

    static ListTag ids(Iterable<UUID> cuales) {
        var lista = new ListTag();
        cuales.forEach(id -> lista.add(NbtUtils.createUUID(id)));
        return lista;
    }

    private static CompoundTag lugar(GlobalPos donde) {
        var datos = new CompoundTag();
        datos.putString("mundo", donde.dimension().location().toString());
        datos.putLong("lugar", donde.pos().asLong());
        return datos;
    }

    private static GlobalPos lugar(CompoundTag datos) {
        var mundo = ResourceLocation.tryParse(datos.getString("mundo"));
        return mundo == null ? null : GlobalPos.of(ResourceKey.create(Registries.DIMENSION, mundo), BlockPos.of(datos.getLong("lugar")));
    }

    @Override
    public CompoundTag save(CompoundTag datos, HolderLookup.Provider registros) {
        datos.putString("estado", estado.name());
        if (altar != null) datos.put("altar", lugar(altar));
        if (portador != null) datos.putUUID("portador", portador);
        if (cosecha != null) datos.put("recoleccion", cosecha.guardar());
        if (gastada != null) datos.putUUID("gastada", gastada);
        datos.put("participantes", ids(participantes));
        datos.put("caidos", ids(caidos));
        var ganadas = new CompoundTag();
        victorias.forEach((quien, cuantas) -> ganadas.putInt(quien.toString(), cuantas));
        datos.put("victorias", ganadas);
        var vuelven = new CompoundTag();
        porVolver.forEach((quien, queda) -> vuelven.putInt(quien.toString(), queda));
        datos.put("porVolver", vuelven);
        var deben = new CompoundTag();
        premios.forEach((quien, cosas) -> {
            var lista = new ListTag();
            for (var cosa : cosas) lista.add(cosa.save(registros));
            deben.put(quien.toString(), lista);
        });
        datos.put("premios", deben);
        datos.put("coronados", ids(coronados));
        datos.put("trofeos", ids(trofeos));
        datos.put("mapas", ids(mapas));
        var vistos = new CompoundTag();
        recuerdos.forEach((quien, cuales) -> vistos.putInt(quien.toString(), cuales));
        datos.put("recuerdos", vistos);
        var ee = new CompoundTag();
        eclipseHasta.forEach((quien, hasta) -> ee.putLong("e" + quien, hasta));
        defensaHasta.forEach((quien, hasta) -> ee.putLong("d" + quien, hasta));
        juramentos.forEach(quien -> ee.putBoolean("j" + quien, true));
        vocesEclipse.forEach(quien -> ee.putBoolean("v" + quien, true));
        datos.put("eternal_eclipse", ee);
        var esperan = new ListTag();
        for (var lista : List.of(pendientes, entregados)) for (var p : lista) {
            var uno = lugar(p.altar);
            if (p.de != null) uno.putUUID("de", p.de);
            uno.put("que", p.que.saveOptional(registros));
            uno.putInt("experiencia", p.experiencia);
            esperan.add(uno);
        }
        datos.put("pendientes", esperan);
        return datos;
    }

    static MemoriaCelestial leer(CompoundTag datos, HolderLookup.Provider registros) {
        var memoria = new MemoriaCelestial();
        try {
            memoria.estado = Estado.valueOf(datos.getString("estado"));
        } catch (IllegalArgumentException desconocido) {
            memoria.estado = Estado.DORMIDO;
        }
        if (datos.contains("altar")) memoria.altar = lugar(datos.getCompound("altar"));
        if (datos.hasUUID("portador")) memoria.portador = datos.getUUID("portador");
        if (datos.contains("recoleccion", Tag.TAG_COMPOUND)) memoria.cosecha = Recoleccion.Sesion.leer(datos.getCompound("recoleccion"));
        if (datos.hasUUID("gastada")) memoria.gastada = datos.getUUID("gastada");
        for (var id : datos.getList("participantes", Tag.TAG_INT_ARRAY)) memoria.participantes.add(NbtUtils.loadUUID(id));
        for (var id : datos.getList("caidos", Tag.TAG_INT_ARRAY)) memoria.caidos.add(NbtUtils.loadUUID(id));
        var ganadas = datos.getCompound("victorias");
        for (var quien : ganadas.getAllKeys()) memoria.victorias.put(UUID.fromString(quien), ganadas.getInt(quien));
        var vuelven = datos.getCompound("porVolver");
        for (var quien : vuelven.getAllKeys()) memoria.porVolver.put(UUID.fromString(quien), vuelven.getInt(quien));
        var deben = datos.getCompound("premios");
        for (var quien : deben.getAllKeys()) {
            var cosas = new ArrayList<ItemStack>();
            for (var cosa : deben.getList(quien, Tag.TAG_COMPOUND)) ItemStack.parse(registros, cosa).ifPresent(cosas::add);
            if (!cosas.isEmpty()) memoria.premios.put(UUID.fromString(quien), cosas);
        }
        for (var id : datos.getList("coronados", Tag.TAG_INT_ARRAY)) memoria.coronados.add(NbtUtils.loadUUID(id));
        for (var id : datos.getList("trofeos", Tag.TAG_INT_ARRAY)) memoria.trofeos.add(NbtUtils.loadUUID(id));
        for (var id : datos.getList("mapas", Tag.TAG_INT_ARRAY)) memoria.mapas.add(NbtUtils.loadUUID(id));
        var ee = datos.getCompound("eternal_eclipse");
        for (var clave : ee.getAllKeys()) {
            if (clave.length() != 37) continue;
            var quien = UUID.fromString(clave.substring(1));
            switch (clave.charAt(0)) {
                case 'j' -> { if (ee.getBoolean(clave)) memoria.juramentos.add(quien); }
                case 'v' -> { if (ee.getBoolean(clave)) memoria.vocesEclipse.add(quien); }
                case 'e' -> memoria.eclipseHasta.put(quien, Math.max(0, ee.getLong(clave)));
                case 'd' -> memoria.defensaHasta.put(quien, Math.max(0, ee.getLong(clave)));
                default -> { }
            }
        }
        var vistos = datos.getCompound("recuerdos");
        for (var quien : vistos.getAllKeys()) memoria.recuerdos.put(UUID.fromString(quien), vistos.getInt(quien));
        for (var cada : datos.getList("pendientes", Tag.TAG_COMPOUND)) {
            var uno = (CompoundTag) cada;
            var altar = lugar(uno);
            if (altar != null) memoria.pendientes.add(new Pendiente(altar, uno.hasUUID("de") ? uno.getUUID("de") : null,
                ItemStack.parseOptional(registros, uno.getCompound("que")), uno.getInt("experiencia")));
        }
        return memoria;
    }
}
