package moonlight.actualizador;

import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.loading.ImmediateWindowHandler;
import net.neoforged.neoforgespi.ILaunchContext;
import net.neoforged.neoforgespi.locating.IDiscoveryPipeline;
import net.neoforged.neoforgespi.locating.IModFileCandidateLocator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Corre antes de que NeoForge mire la carpeta mods: si hay un MoonLight más nuevo lo deja ahí, y NeoForge carga ese.
 * Pase lo que pase, el juego abre: sin internet se juega con el que haya.
 */
public final class Actualizador implements IModFileCandidateLocator {
    private static final Logger REGISTRO = LoggerFactory.getLogger("MoonLight Actualizador");

    @Override
    public int getPriority() {
        return HIGHEST_SYSTEM_PRIORITY + 1000;
    }

    @Override
    public void findCandidates(ILaunchContext contexto, IDiscoveryPipeline mods) {
        try {
            actualizar(new Carpeta(FMLPaths.MODSDIR.get()));
        } catch (Exception falla) {
            REGISTRO.warn("No se pudo actualizar MoonLight, se sigue con el que hay: {}", falla.toString());
        }
    }

    private static void actualizar(Carpeta carpeta) throws IOException, InterruptedException {
        var copias = carpeta.copias();
        String tengo = copias.isEmpty() ? "" : copias.getFirst().version();
        var nueva = Publicada.buscar();
        if (!tengo.isEmpty() && Version.comparar(nueva.version(), tengo) <= 0) {
            REGISTRO.info("MoonLight está al día: {}", tengo);
            return;
        }
        REGISTRO.info("Hay un MoonLight nuevo: {} (aquí hay {})", nueva.version(), tengo.isEmpty() ? "ninguno" : tengo);
        // En el servidor no hay a quién preguntarle.
        if (FMLLoader.getDist().isClient()) {
            int dijo = preguntar(carpeta, nueva, tengo);
            if (dijo == Ventana.AHORA_NO) {
                REGISTRO.info("Se dejó para después");
                return;
            }
            if (dijo != Ventana.LISTO) REGISTRO.warn("No se pudo mostrar la ventana ({}), se actualiza sin preguntar", dijo);
        }
        if (!nueva.esEste(carpeta.descarga())) nueva.bajar(carpeta.descarga(), avance -> {});
        carpeta.cambiar(copias, nueva.archivo());
        REGISTRO.info("MoonLight quedó en {}", nueva.version());
    }

    /** La ventana va en un proceso aparte: así no choca con la del juego, sobre todo en Mac. */
    private static int preguntar(Carpeta carpeta, Publicada nueva, String tengo) throws InterruptedException {
        Process ventana = null;
        Thread cierre = null;
        try {
            var yo = carpeta.yo();
            if (yo == null) return -1;
            var orden = new ProcessBuilder(java(), "-Xmx128m", "-Dfile.encoding=UTF-8", "-Dmoonlight.actualizador.desde=" + Publicada.DESDE,
                "-cp", yo.toAbsolutePath().toString(), "moonlight.actualizador.Ventana");
            orden.redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD);
            var abierta = ventana = orden.start();
            cierre = new Thread(abierta::destroy);
            Runtime.getRuntime().addShutdownHook(cierre);
            try (var dile = new OutputStreamWriter(ventana.getOutputStream(), StandardCharsets.UTF_8)) {
                var datos = nueva.datos();
                datos.setProperty("tengo", tengo);
                datos.setProperty("destino", carpeta.descarga().toAbsolutePath().toString());
                datos.store(dile, null);
            }
            // Mientras tanto la ventana del juego tiene que seguir viva, o Windows la da por colgada.
            while (!ventana.waitFor(30, TimeUnit.MILLISECONDS)) ImmediateWindowHandler.renderTick();
            return ventana.exitValue();
        } catch (IOException falla) {
            REGISTRO.warn("La ventana no abrió: {}", falla.toString());
            return -1;
        } finally {
            if (ventana != null) ventana.destroy();
            if (cierre != null) Runtime.getRuntime().removeShutdownHook(cierre);
        }
    }

    private static String java() {
        var carpeta = Path.of(System.getProperty("java.home"), "bin");
        for (var nombre : new String[] {"javaw.exe", "java.exe", "java"}) {
            if (Files.isRegularFile(carpeta.resolve(nombre))) return carpeta.resolve(nombre).toString();
        }
        return ProcessHandle.current().info().command().orElse("java");
    }

    @Override
    public String toString() {
        return "{actualizador de MoonLight}";
    }
}
