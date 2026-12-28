package moonlight.cielo;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Van en la carpeta del mundo: serverconfig/moonlight_cielo-server.toml. */
public final class Opciones {
    public static final ModConfigSpec TODAS;
    public static final ModConfigSpec.IntValue LARGO;
    public static final ModConfigSpec.IntValue FRAGMENTOS;
    public static final ModConfigSpec.BooleanValue ROMPE;
    public static final ModConfigSpec.IntValue AELYRA_VIDA;
    public static final ModConfigSpec.IntValue AELYRA_POR_PERSONA;

    static {
        var b = new ModConfigSpec.Builder();
        LARGO = b.comment("Cada cuantas noches cae un cometa.").defineInRange("largo_del_ciclo", 8, 2, 60);
        FRAGMENTOS = b.comment("Cuantos fragmentos caen en la Noche del Cometa.").defineInRange("fragmentos", 6, 0, 40);
        ROMPE = b.comment("Si abren crateres. Apagado, caen como objetos y no rompen nada.").define("rompe_terreno", true);
        AELYRA_VIDA = b.comment("Vida de Aelyra para una persona.").defineInRange("aelyra_vida", 1200, 100, 100_000);
        AELYRA_POR_PERSONA = b.comment("Cuanta vida mas por cada persona despues de la primera.").defineInRange("aelyra_vida_por_persona", 600, 0, 100_000);
        TODAS = b.build();
    }

    private Opciones() {}
}
