package moonlight.cielo.celestial;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Lo que pasa durante la recolección, anotado antes de que pase. Guardar el mundo entero por cada bloque sería carísimo: aquí cada cosa es un
 * renglón corto al final de un archivo. Si el servidor se corta, al volver se sabe qué se entregó y cuánto tiempo quedaba.
 *
 * Renglones: `clave t ticks`, `clave p lugar`, `clave l lugar` (al final no se sacó) y `clave c` (se cerró).
 */
final class Bitacora {
    private static FileChannel abierta;

    private Bitacora() {}

    private static Path donde(MinecraftServer servidor) {
        return servidor.getWorldPath(LevelResource.ROOT).resolve("data").resolve("moonlight_cielo_recoleccion.txt");
    }

    /** Falso si no se pudo escribir: entonces no se entrega nada más. */
    static boolean anotar(MinecraftServer servidor, UUID clave, String que, boolean alDisco) {
        try {
            if (abierta == null) {
                Files.createDirectories(donde(servidor).getParent());
                abierta = FileChannel.open(donde(servidor), StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.APPEND);
            }
            var texto = ByteBuffer.wrap((clave + " " + que + "\n").getBytes(StandardCharsets.UTF_8));
            while (texto.hasRemaining()) abierta.write(texto);
            if (alDisco) abierta.force(false);
            return true;
        } catch (IOException problema) {
            LogUtils.getLogger().error("MoonLight: no se pudo anotar la recolección, y se cierra", problema);
            return false;
        }
    }

    /** Lo anotado para esa clave, en orden. Un renglón cortado a la mitad se ignora. */
    static boolean leer(MinecraftServer servidor, UUID clave, BiConsumer<Character, Long> cada) {
        var archivo = donde(servidor);
        if (!Files.exists(archivo)) return true;
        try {
            var texto = Files.readString(archivo);
            for (int desde = 0, hasta; (hasta = texto.indexOf('\n', desde)) >= 0; desde = hasta + 1) {
                var p = texto.substring(desde, hasta).split(" ");
                if (p.length < 2 || !p[0].equals(clave.toString())) continue;
                cada.accept(p[1].charAt(0), p.length > 2 ? Long.parseLong(p[2]) : 0L);
            }
            return true;
        } catch (IOException | RuntimeException problema) {
            LogUtils.getLogger().error("MoonLight: no se pudo leer la recolección interrumpida, y no se reanuda", problema);
            return false;
        }
    }

    static void soltar() {
        try {
            if (abierta != null) abierta.close();
        } catch (IOException problema) {
            LogUtils.getLogger().warn("MoonLight: la recolección no se cerró bien", problema);
        }
        abierta = null;
    }

    /** Ya no hace falta: lo que importa quedó guardado con el mundo. */
    static void borrar(MinecraftServer servidor) {
        soltar();
        try {
            Files.deleteIfExists(donde(servidor));
        } catch (IOException problema) {
            LogUtils.getLogger().warn("MoonLight: no se pudo borrar la recolección terminada", problema);
        }
    }
}
