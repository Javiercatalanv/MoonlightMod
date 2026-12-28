package moonlight.actualizador;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Cambia mods de mentira en una carpeta de mentira, con una publicación de mentira. No necesita Minecraft. */
public final class PruebaActualizador {
    public static void main(String[] nada) throws Exception {
        String[] orden = {"0.9.0", "1.0.0-beta.2", "1.0.0-beta.8", "1.0.0-beta.8-palacio.1", "1.0.0-beta.9", "1.0.0-beta.11", "1.0.0", "1.0.1-beta.1", "1.0.1", "1.10.0"};
        for (int i = 0; i < orden.length; i++) for (int j = 0; j < orden.length; j++)
            igual(Integer.signum(Version.comparar(orden[i], orden[j])), Integer.compare(i, j), orden[i] + " y " + orden[j]);

        var base = Files.createTempDirectory("actualizador");
        var publicado = base.resolve("publicado");
        Files.createDirectories(publicado.resolve("latest/download"));
        Files.createDirectories(publicado.resolve("download/v1.0.0-beta.12"));
        System.setProperty("moonlight.actualizador.desde", publicado.toUri().toString().replaceAll("/$", ""));
        var bueno = publicado.resolve("download/v1.0.0-beta.12/moonlight-12.jar");
        mod(bueno, "moonlight_cielo", "1.0.0-beta.12");
        ficha(publicado, "moonlight-12.jar", sha(bueno), Files.size(bueno));

        var mods = base.resolve("mods");
        Files.createDirectories(mods);
        mod(mods.resolve("viejo.jar"), "moonlight_cielo", "1.0.0-beta.9");
        mod(mods.resolve("copia (1).jar"), "moonlight_cielo", "1.0.0-beta.11");
        mod(mods.resolve("ajeno.jar"), "otro_mod", "9.0");
        Files.writeString(mods.resolve("roto.jar"), "no soy un zip");
        var carpeta = new Carpeta(mods);
        igual(carpeta.copias().size(), 2, "copias de MoonLight");
        igual(carpeta.copias().getFirst().version(), "1.0.0-beta.11", "la más nueva");

        var nueva = Publicada.buscar();
        igual(nueva.novedades(), "Luna más grande\nCastillo nuevo", "novedades con tildes");
        nueva.bajar(carpeta.descarga(), avance -> {});
        carpeta.cambiar(carpeta.copias(), nueva.archivo());
        igual(carpeta.copias().size(), 1, "queda uno solo");
        igual(carpeta.copias().getFirst().version(), "1.0.0-beta.12", "queda el nuevo");
        igual(Files.exists(mods.resolve("ajeno.jar")) && Files.exists(mods.resolve("roto.jar")), true, "lo ajeno no se toca");
        igual(Files.exists(base.resolve("moonlight-anterior/copia (1).jar")), true, "el anterior queda guardado");
        igual(Files.exists(base.resolve("moonlight-anterior/viejo.jar")), false, "los de más atrás no se acumulan");
        igual(Files.exists(carpeta.descarga()), false, "no quedan restos");

        // Alguien cambió el archivo, o llegó cortado.
        ficha(publicado, "moonlight-12.jar", "0".repeat(64), 10);
        falla(() -> Publicada.buscar().bajar(carpeta.descarga(), avance -> {}), "archivo cambiado");
        igual(Files.exists(carpeta.descarga()), false, "lo malo no se guarda");
        ficha(publicado, "../../fuera.jar", "0".repeat(64), 10);
        falla(Publicada::buscar, "nombre que se sale de la carpeta");

        // Si no puede poner el nuevo, el viejo vuelve a su lugar.
        falla(() -> carpeta.cambiar(carpeta.copias(), "otro.jar"), "sin descarga");
        igual(carpeta.copias().size(), 1, "el viejo sigue ahí");
        System.out.println("El actualizador está bien");
    }

    private interface Accion { void hacer() throws IOException; }

    private static void falla(Accion accion, String que) {
        try {
            accion.hacer();
        } catch (IOException bien) {
            return;
        }
        throw new AssertionError("Tenía que fallar: " + que);
    }

    private static void igual(Object hay, Object espera, String que) {
        if (!hay.equals(espera)) throw new AssertionError(que + ": hay " + hay + ", se esperaba " + espera);
    }

    private static String sha(Path archivo) throws Exception {
        return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(archivo)));
    }

    private static void ficha(Path publicado, String archivo, String sha, long pesa) throws IOException {
        var datos = new Properties();
        datos.setProperty("version", "1.0.0-beta.12");
        datos.setProperty("archivo", archivo);
        datos.setProperty("sha256", sha);
        datos.setProperty("pesa", "" + pesa);
        datos.setProperty("novedades", "Luna más grande\nCastillo nuevo");
        try (var sale = Files.newBufferedWriter(publicado.resolve("latest/download/moonlight.properties"))) {
            datos.store(sale, null);
        }
    }

    private static void mod(Path donde, String id, String version) throws IOException {
        try (var zip = new ZipOutputStream(Files.newOutputStream(donde))) {
            zip.putNextEntry(new ZipEntry("META-INF/neoforge.mods.toml"));
            zip.write(("loaderVersion = \"[1,)\"\n[[mods]]\nmodId = \"" + id + "\"\nversion = \"" + version
                + "\"\n[[dependencies." + id + "]]\nmodId = \"neoforge\"\n").getBytes());
        }
    }
}
