package moonlight.cielo.cliente.celestial;

import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.UltimaOrden;

/** Qué dice la barra de Aelyra. Solo cuentas: el diseño y las medidas son de ChatGPT, y el dibujo está en `PanelAelyra`. */
public final class PanelLunar {
    /** Lo que mide el relleno de la vida y el de la supernova, en píxeles. */
    public static final int VIDA = 200, NOVA = 156;

    public enum Aviso {
        NORMAL, INVOCACION, AMPARO, SERAFINES, CAMBIO, JUICIO, PRISION, ORBITAS, ECLIPSE, SELLOS, CARGANDO, DESCARGA, INDEFENSA, AGOTADA;

        /** Si en ese momento nada la hiere. Va en palabras, además del color. */
        public boolean invulnerable() {
            return this == AMPARO || this == ECLIPSE || this == SELLOS;
        }
    }

    /**
     * @param fase     de 0 a 3
     * @param vida     de 0 a 1
     * @param intocable lo confirma el servidor: nada la hiere ahora
     * @param t        ticks desde que empezó la acción
     */
    public record Datos(int fase, double vida, boolean intocable, int vivos, int total, Accion accion, double t) {}

    /**
     * @param marco   qué marco y qué relleno usa: el dorado, o el de su fase
     * @param vida    píxeles del relleno. Con vida nunca es cero
     * @param decimas la vida en décimas de por ciento
     * @param nova    píxeles de la carga de la supernova, o -1 si no va
     * @param faltan  ticks para que la suelte
     */
    public record Vista(int fase, String marco, int vida, int decimas, Aviso aviso, int vivos, int total, int nova, int faltan) {}

    private PanelLunar() {}

    /** Nulo si los datos no tienen sentido: entonces se deja la barra de siempre. */
    public static Vista ver(Datos d) {
        if (d == null || d.fase < 0 || d.fase > 3 || !Double.isFinite(d.vida)) return null;
        double vida = Math.clamp(d.vida, 0, 1);
        boolean cuenta = d.fase == 1 && d.total > 0 && d.total <= 5 && d.vivos > 0 && d.vivos <= d.total;
        int nova = -1, faltan = 0;
        var aviso = switch (d.accion) {
            case CAMBIO_FASE -> Aviso.CAMBIO;
            case SERAFINES -> d.intocable ? Aviso.AMPARO : cuenta ? Aviso.SERAFINES : Aviso.INVOCACION;
            case JUICIO -> Aviso.JUICIO;
            case PRISION -> Aviso.PRISION;
            case ORBITAS -> Aviso.ORBITAS;
            case ARISE -> Aviso.ECLIPSE;
            case SELLOS -> Aviso.SELLOS;
            case SUPERNOVA -> {
                faltan = (int) Math.ceil(Math.max(0, UltimaOrden.DESCARGA - d.t));
                nova = (int) Math.round(NOVA * Math.clamp(d.t / UltimaOrden.DESCARGA, 0, 1));
                yield faltan > 0 ? Aviso.CARGANDO : Aviso.DESCARGA;
            }
            case RECONOCIMIENTO -> Aviso.INDEFENSA;
            case AGOTADA, CAIDA -> Aviso.AGOTADA;
            // En la última fase solo ataca así al final, cuando ya nada la protege.
            default -> d.fase == 3 && !d.intocable ? Aviso.INDEFENSA : cuenta ? Aviso.SERAFINES : Aviso.NORMAL;
        };
        return new Vista(d.fase, d.intocable ? "amparo" : "fase_" + (d.fase + 1), llena(vida, VIDA), llena(vida, 1000), aviso, cuenta ? d.vivos : 0, cuenta ? d.total : 0, nova, faltan);
    }

    private static int llena(double cuanto, int total) {
        return cuanto <= 0 ? 0 : Math.max(1, (int) Math.round(cuanto * total));
    }
}
