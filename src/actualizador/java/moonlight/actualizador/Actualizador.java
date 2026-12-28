package moonlight.actualizador;

import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicInteger;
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
        bajar(nueva, carpeta);
        carpeta.cambiar(copias, nueva.archivo());
        REGISTRO.info("MoonLight quedó en {}", nueva.version());
    }

    /** Baja aparte, para que la pantalla de carga siga viva: si no, Windows la da por colgada. */
    private static void bajar(Publicada nueva, Carpeta carpeta) throws IOException, InterruptedException {
        var avance = new AtomicInteger();
        var baja = new FutureTask<Void>(() -> {
            nueva.bajar(carpeta.descarga(), avance::set);
            return null;
        });
        var hilo = new Thread(baja, "MoonLight Actualizador");
        hilo.setDaemon(true);
        hilo.start();
        for (int dicho = -1; !baja.isDone(); Thread.sleep(20)) {
            int van = avance.get();
            if (van != dicho) ImmediateWindowHandler.updateProgress("Actualizando MoonLight: " + (dicho = van) + "%");
            ImmediateWindowHandler.renderTick();
        }
        try {
            baja.get();
        } catch (ExecutionException falla) {
            throw new IOException(falla.getCause());
        }
    }

    @Override
    public String toString() {
        return "{actualizador de MoonLight}";
    }
}
