package moonlight.cielo.celestial;

import moonlight.cielo.MoonLightCielo;
import net.minecraft.server.level.ServerPlayer;

/** Los logros de la historia de Aelyra. No dan nada: el servidor los anota cuando pasan, y Minecraft los recuerda por persona. */
final class Logros {
    /** Estar en el eclipse cuando ya solo queda encendida Regreso. */
    static final String UNA_LUZ = "una_luz";
    /** Una victoria propia. */
    static final String ULTIMA_ORDEN = "ultima_orden";
    /** Volver al santuario después de vencer. */
    static final String NOVENA_NOCHE = "novena_noche";
    /** Los tres grabados. */
    static final String FAROL_APAGADO = "farol_apagado";
    /** Lanzar la piedra en el estanque. */
    static final String CUENTAS_DEL_REY = "cuentas_del_rey";
    /** Leer las dieciséis promesas y respuestas. */
    static final String CIELO_COMPARTIDO = "cielo_compartido";

    static final String SOBERANA = "soberana", SERAFIN = "serafin", EQUILIBRIO = "equilibrio";

    private Logros() {}

    static void dar(ServerPlayer quien, String cual) {
        var logro = quien.server.getAdvancements().get(MoonLightCielo.id(cual));
        if (logro != null) quien.getAdvancements().award(logro, "logra");
    }
}
