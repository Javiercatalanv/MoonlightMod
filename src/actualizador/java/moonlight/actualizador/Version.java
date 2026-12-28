package moonlight.actualizador;

/** Compara versiones como 1.0.0-beta.9 y 1.0.0-beta.11. Sin apellido (1.0.0) es la definitiva y va después. */
final class Version {
    private Version() {}

    static int comparar(String una, String otra) {
        String[] a = una.split("-", 2), b = otra.split("-", 2);
        int numeros = partes(a[0], b[0]);
        if (numeros != 0) return numeros;
        if (a.length != b.length) return a.length < b.length ? 1 : -1;
        return a.length == 1 ? 0 : partes(a[1], b[1]);
    }

    private static int partes(String una, String otra) {
        String[] a = una.split("[.-]"), b = otra.split("[.-]");
        for (int i = 0; i < Math.min(a.length, b.length); i++) {
            boolean numeroA = a[i].matches("\\d{1,9}"), numeroB = b[i].matches("\\d{1,9}");
            int cual = numeroA && numeroB ? Integer.compare(Integer.parseInt(a[i]), Integer.parseInt(b[i]))
                : numeroA != numeroB ? (numeroA ? -1 : 1) : a[i].compareTo(b[i]);
            if (cual != 0) return cual;
        }
        return Integer.compare(a.length, b.length);
    }

    /** "1.0.0-beta.11" se lee mejor como "beta 11". */
    static String bonita(String version) {
        int corte = version.indexOf('-');
        return corte < 0 ? version : version.substring(corte + 1).replaceFirst("\\.", " ");
    }
}
