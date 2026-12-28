package moonlight.actualizador;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

/** La carpeta mods: qué MoonLight hay y cómo se cambia por otro. */
record Carpeta(Path mods) {
    private static final Pattern VERSION = Pattern.compile("(?m)^\\s*version\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern ID = Pattern.compile("(?m)^\\s*modId\\s*=\\s*\"moonlight_cielo\"");

    record Copia(Path archivo, String version) {}

    /** Los MoonLight que hay, del más nuevo al más viejo. */
    List<Copia> copias() throws IOException {
        var hay = new ArrayList<Copia>();
        for (var jar : jars()) {
            String version = version(jar);
            if (version != null) hay.add(new Copia(jar, version));
        }
        hay.sort(Comparator.comparing(Copia::version, Version::comparar).reversed());
        return hay;
    }

    /** El archivo de este mismo actualizador. */
    Path yo() throws IOException {
        for (var jar : jars()) {
            try (var zip = new ZipFile(jar.toFile())) {
                if (zip.getEntry("moonlight/actualizador/Ventana.class") != null) return jar;
            } catch (IOException roto) {
                // No es el nuestro.
            }
        }
        return null;
    }

    Path descarga() {
        // Sin .jar al final, para que nadie lo tome por un mod si queda a medias.
        return mods.resolve("moonlight.descarga");
    }

    /** Pone la descarga en su lugar. Los viejos no se borran: el último queda guardado en moonlight-anterior. */
    void cambiar(List<Copia> viejas, String nombre) throws IOException {
        var guardados = mods.toAbsolutePath().getParent().resolve("moonlight-anterior");
        var movidos = new ArrayList<Path[]>();
        try {
            for (var vieja : viejas) {
                Files.createDirectories(guardados);
                var guardado = guardados.resolve(vieja.archivo().getFileName());
                Files.move(vieja.archivo(), guardado, StandardCopyOption.REPLACE_EXISTING);
                movidos.add(new Path[] {vieja.archivo(), guardado});
            }
            Files.move(descarga(), mods.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException falla) {
            // Todo como estaba: mejor jugar con la vieja que quedarse sin mod.
            for (var par : movidos) Files.move(par[1], par[0], StandardCopyOption.REPLACE_EXISTING);
            Files.deleteIfExists(descarga());
            throw falla;
        }
        if (viejas.isEmpty()) return;
        var ultimo = guardados.resolve(viejas.getFirst().archivo().getFileName());
        for (var otro : new Carpeta(guardados).copias()) if (!otro.archivo().equals(ultimo)) Files.deleteIfExists(otro.archivo());
    }

    private List<Path> jars() throws IOException {
        try (var hay = Files.list(mods)) {
            return hay.filter(a -> a.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".jar") && Files.isRegularFile(a)).toList();
        }
    }

    /** Nulo si no es MoonLight. */
    private static String version(Path jar) {
        try (var zip = new ZipFile(jar.toFile())) {
            var ficha = zip.getEntry("META-INF/neoforge.mods.toml");
            if (ficha == null) return null;
            var texto = new String(zip.getInputStream(ficha).readAllBytes(), StandardCharsets.UTF_8);
            // Las dependencias también tienen modId: solo cuenta lo de arriba.
            int corte = texto.indexOf("[[dependencies");
            if (corte >= 0) texto = texto.substring(0, corte);
            var version = VERSION.matcher(texto);
            return ID.matcher(texto).find() && version.find() ? version.group(1) : null;
        } catch (IOException roto) {
            return null;
        }
    }
}
