package moonlight.actualizador;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Properties;
import java.util.function.IntConsumer;

/** La última versión publicada en GitHub, y cómo bajarla. */
record Publicada(String version, String archivo, String sha256, long pesa, String novedades) {
    /** Solo se baja de aquí. La propiedad es para las pruebas. */
    static final String DESDE = System.getProperty("moonlight.actualizador.desde", "https://github.com/Javiercatalanv/MoonlightMod/releases");
    static final String FICHA = "moonlight.properties";

    static Publicada buscar() throws IOException {
        try (var entra = abrir(DESDE + "/latest/download/" + FICHA, 5000)) {
            var datos = new Properties();
            datos.load(new InputStreamReader(entra, StandardCharsets.UTF_8));
            return de(datos);
        }
    }

    static Publicada de(Properties datos) throws IOException {
        String version = datos.getProperty("version", ""), archivo = datos.getProperty("archivo", ""), sha256 = datos.getProperty("sha256", "");
        // El nombre termina siendo un archivo en el computador de alguien: nada de carpetas ni cosas raras.
        if (!version.matches("[0-9A-Za-z.-]{1,60}") || !archivo.matches("[0-9A-Za-z._-]{1,120}\\.jar") || !sha256.matches("[0-9a-f]{64}"))
            throw new IOException("La ficha de la versión no se entiende");
        long pesa = datos.getProperty("pesa", "").matches("\\d{1,12}") ? Long.parseLong(datos.getProperty("pesa")) : -1;
        return new Publicada(version, archivo, sha256, pesa, datos.getProperty("novedades", "").strip());
    }

    Properties datos() {
        var datos = new Properties();
        datos.setProperty("version", version);
        datos.setProperty("archivo", archivo);
        datos.setProperty("sha256", sha256);
        datos.setProperty("pesa", Long.toString(pesa));
        datos.setProperty("novedades", novedades);
        return datos;
    }

    /** Baja el mod a ese archivo. Avisa de 0 a 100. Si no llegó entero o no es el que se publicó, falla y no deja nada. */
    void bajar(Path destino, IntConsumer avance) throws IOException {
        boolean bien = false;
        try (var entra = abrir(DESDE + "/download/v" + version + "/" + archivo, 15000); var sale = Files.newOutputStream(destino)) {
            var balde = new byte[32 * 1024];
            long van = 0;
            for (int n; (n = entra.read(balde)) > 0; ) {
                sale.write(balde, 0, n);
                van += n;
                if (pesa > 0) avance.accept((int) Math.min(100, van * 100 / pesa));
            }
            sale.close();
            if (!esEste(destino)) throw new IOException("Lo que bajó no es la versión publicada");
            bien = true;
        } finally {
            if (!bien) Files.deleteIfExists(destino);
        }
    }

    boolean esEste(Path archivo) throws IOException {
        if (!Files.isRegularFile(archivo)) return false;
        try (var lee = new DigestInputStream(Files.newInputStream(archivo), MessageDigest.getInstance("SHA-256"))) {
            var balde = new byte[32 * 1024];
            while (lee.read(balde) > 0) {}
            return HexFormat.of().formatHex(lee.getMessageDigest().digest()).equals(sha256);
        } catch (NoSuchAlgorithmException imposible) {
            throw new IOException(imposible);
        }
    }

    private static InputStream abrir(String direccion, int espera) throws IOException {
        var conexion = URI.create(direccion).toURL().openConnection();
        conexion.setConnectTimeout(5000);
        conexion.setReadTimeout(espera);
        conexion.setUseCaches(false);
        conexion.setRequestProperty("User-Agent", "MoonLight-Actualizador");
        if (conexion instanceof HttpURLConnection web && web.getResponseCode() != 200) throw new IOException("GitHub respondió " + web.getResponseCode());
        return conexion.getInputStream();
    }
}
