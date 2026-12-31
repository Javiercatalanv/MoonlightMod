package moonlight.cielo.cliente.dominio;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import moonlight.cielo.Dominios;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.celestial.Santuario;
import moonlight.cielo.logica.dominio.Acabado;
import moonlight.cielo.logica.dominio.Sitio;
import moonlight.cielo.logica.dominio.Sitio.Zona;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * Los acabados de los dominios de los soberanos: la catedral, las ruinas y el santuario. El servidor dice dónde está cada estructura; aquí se
 * arma un índice por posición que consulta `ModeloAdornado` al preparar la malla. Nada de esto toca el mundo ni se guarda.
 */
public final class Acabados {
    private static final int VUELTAS = 4;
    private static final Long2ObjectMap<Adorno> VACIO = new Long2ObjectOpenHashMap<>();

    /** Lo que se lee al cargar los recursos. */
    private static volatile List<Sitio> sitios = List.of();
    private static volatile List<String> nombres = List.of();
    /** Cada pieza en sus cuatro orientaciones: `pieza * 4 + vueltas`. */
    private static volatile List<List<BakedQuad>> piezas = List.of();

    /** El índice entero se reemplaza: los hilos que arman mallas ven uno u otro, nunca uno a medias. */
    private static volatile Long2ObjectMap<Adorno> indice = VACIO;
    private static final Set<Dominios.Aviso> conocidos = new LinkedHashSet<>();
    private static ClientLevel mundo;

    private Acabados() {}

    public static void registrar(IEventBus bus) {
        bus.addListener(Acabados::cocer);
        DibujoTronos.registrar(bus);
        NeoForge.EVENT_BUS.register(Remalla.class);
        NeoForge.EVENT_BUS.register(Construidos.class);
        NeoForge.EVENT_BUS.register(Acabados.class);
    }

    static Adorno en(BlockPos donde) {
        var hay = indice;
        return hay.isEmpty() ? null : hay.get(donde.asLong());
    }

    /** El número de esa pieza, o -1 si no se pudo preparar. */
    static int pieza(String nombre) {
        return nombres.indexOf(nombre);
    }

    static List<BakedQuad> pieza(int cual, int vueltas) {
        var todas = piezas;
        int n = cual * VUELTAS + vueltas;
        return n < todas.size() ? todas.get(n) : List.of();
    }

    // ------------------------------------------------------------- los recursos

    /** Prepara las piezas y envuelve solo los modelos de los bloques que pueden llevar una. Si algo falta, todo queda como siempre. */
    private static void cocer(ModelEvent.ModifyBakingResult evento) {
        sitios = List.of();
        piezas = List.of();
        try {
            var recursos = Minecraft.getInstance().getResourceManager();
            List<Sitio> leidos;
            try (var texto = recursos.openAsReader(MoonLightCielo.id("dominios.txt"))) {
                leidos = Sitio.leer(texto);
            }
            var cuales = leidos.stream().map(Sitio::modelo).distinct().sorted().toList();
            var listas = new ArrayList<List<BakedQuad>>();
            for (var nombre : cuales) {
                BlockModel modelo;
                try (var texto = recursos.openAsReader(MoonLightCielo.id("models/block/p5/" + nombre + ".json"))) {
                    modelo = BlockModel.fromStream(texto);
                }
                for (int vuelta = 0; vuelta < VUELTAS; vuelta++) {
                    var giro = BlockModelRotation.by(0, vuelta * 90);
                    var caras = new ArrayList<BakedQuad>();
                    for (var parte : modelo.getElements()) parte.faces.forEach((hacia, cara) ->
                        caras.add(BlockModel.bakeFace(parte, cara, evento.getTextureGetter().apply(modelo.getMaterial(cara.texture())), hacia, giro)));
                    listas.add(List.copyOf(caras));
                }
            }
            var modelos = evento.getModels();
            var vistos = new LinkedHashSet<Object>();
            for (var sitio : leidos) {
                if (!vistos.add(List.of(sitio.bloque(), sitio.estado()))) continue;
                var bloque = bloque(sitio);
                for (var estado : bloque.getStateDefinition().getPossibleStates()) {
                    if (Adorno.calza(estado, bloque, sitio.estado())) modelos.computeIfPresent(BlockModelShaper.stateToModelLocation(estado),
                        (cual, modelo) -> modelo instanceof ModeloAdornado ? modelo : new ModeloAdornado(modelo));
                }
            }
            for (var acabado : Acabado.values()) modelos.computeIfPresent(ModelResourceLocation.inventory(ResourceLocation.parse(acabado.bloque)),
                (cual, modelo) -> modelo instanceof ObjetoAdornado ? modelo : new ObjetoAdornado(modelo));
            nombres = cuales;
            piezas = List.copyOf(listas);
            sitios = leidos;
        } catch (IOException | RuntimeException problema) {
            LogUtils.getLogger().warn("MoonLight: los acabados de las estructuras no se pudieron preparar, y se ven como siempre", problema);
        }
        // Las secciones se rehacen solas al recargar los recursos.
        rehacer();
    }

    private static Block bloque(Sitio sitio) throws IOException {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(sitio.bloque())).orElseThrow(() -> new IOException("no existe " + sitio.bloque()));
    }

    // ------------------------------------------------------------- dónde están

    /** Llega con el trozo del centro de la estructura, y otra vez si ese trozo se vuelve a cargar. */
    public static void recibir(Dominios.Aviso aviso) {
        var actual = Minecraft.getInstance().level;
        if (actual == null) return;
        DibujoTronos.conocer(aviso);
        synchronized (conocidos) {
            entrar(actual);
            if (!conocidos.add(aviso)) return;
        }
        rehacer();
        remallar(aviso);
    }

    private static void entrar(ClientLevel actual) {
        if (mundo == actual) return;
        mundo = actual;
        conocidos.clear();
        Remalla.olvidar();
        // El santuario está siempre en el mismo lugar de su dimensión.
        if (actual.dimension() == Santuario.LLAVE) conocidos.add(new Dominios.Aviso(Zona.A, Santuario.CENTRO, 0));
    }

    @SubscribeEvent
    static void llega(LevelEvent.Load evento) {
        if (!(evento.getLevel() instanceof ClientLevel actual)) return;
        synchronized (conocidos) {
            entrar(actual);
        }
        rehacer();
    }

    @SubscribeEvent
    static void seVa(LevelEvent.Unload evento) {
        synchronized (conocidos) {
            // Al cambiar de dimensión el mundo nuevo llega antes de que se vaya el anterior.
            if (evento.getLevel() != mundo) return;
            mundo = null;
            conocidos.clear();
        }
        rehacer();
    }

    private static void rehacer() {
        synchronized (conocidos) {
            var nuevo = new Long2ObjectOpenHashMap<Adorno>();
            try {
                if (!apagados) for (var aviso : conocidos) for (var sitio : sitios) if (sitio.zona() == aviso.zona()) poner(nuevo, aviso, sitio);
            } catch (IOException nunca) {
                nuevo.clear();
            }
            indice = nuevo.isEmpty() ? VACIO : nuevo;
        }
    }

    private static BlockPos lugar(Dominios.Aviso aviso, int x, int y, int z) {
        var p = Sitio.girar(x, z, aviso.vueltas());
        return aviso.origen().offset(p[0], y, p[1]);
    }

    private static void poner(Long2ObjectMap<Adorno> nuevo, Dominios.Aviso aviso, Sitio sitio) throws IOException {
        var bloque = bloque(sitio);
        var adorno = nuevo.computeIfAbsent(lugar(aviso, sitio.x(), sitio.y(), sitio.z()).asLong(), donde -> new Adorno(bloque, sitio.estado()));
        adorno.poner(Sitio.girarCara(sitio.cara(), aviso.vueltas()), nombres.indexOf(sitio.modelo()));
        // Las agujas del trono son un solo dibujo en dos bloques: si falta uno, no va ninguno.
        if (sitio.modelo().startsWith("trono_")) adorno.unir(lugar(aviso, sitio.x(), sitio.y() + (sitio.modelo().equals("trono_pie") ? 1 : -1), sitio.z()), bloque);
    }

    /** Vuelve a armar solo las secciones donde hay algo que cambiar: son menos de diez. */
    private static void remallar(Dominios.Aviso aviso) {
        var secciones = new LongOpenHashSet();
        for (var sitio : sitios) if (sitio.zona() == aviso.zona()) secciones.add(SectionPos.asLong(lugar(aviso, sitio.x(), sitio.y(), sitio.z())));
        for (long una : secciones) Remalla.pedir(una);
    }

    // ------------------------------------------------------------- para las pruebas

    private static volatile boolean apagados;

    /** Los quita o los devuelve en esta partida, para medir cuánto cuestan. */
    public static void apagar(boolean si) {
        apagados = si;
        rehacer();
        Minecraft.getInstance().levelRenderer.allChanged();
    }

    /** Cuántos bloques adornados se conocen en este mundo. */
    public static int cuantos() {
        return indice.size();
    }

    /** Dónde, para mirarlos uno por uno. */
    public static long[] donde() {
        return indice.keySet().toLongArray();
    }
}
