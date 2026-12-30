package moonlight.cielo.celestial;

import java.util.function.Supplier;
import moonlight.cielo.Sonidos;
import net.minecraft.sounds.SoundEvent;

/**
 * Los sonidos de la pelea, uno por línea. Las variantes de tono se aplican en `Escena`. Los que avisan de un daño, o de que se le puede
 * pegar, nunca bajan de volumen; el resto se aparta mientras ella habla.
 */
public enum Voces {
    LLUVIA_TENSA("aelyra_lluvia_tensa", Sonidos.AELYRA_LLUVIA_TENSA::get, 3, 1, true),
    LLUVIA_SUELTA("aelyra_lluvia", Sonidos.AELYRA_LLUVIA::get, 3, 1, true),
    LLUVIA_GOLPE("aelyra_lluvia_golpe", Sonidos.AELYRA_LLUVIA_GOLPE::get, 1.4F, 1, false),
    GRAVEDAD_AVISA("aelyra_gravedad", Sonidos.AELYRA_GRAVEDAD::get, 4, 1, true),
    GRAVEDAD_TIRA("aelyra_gravedad_tira", Sonidos.AELYRA_GRAVEDAD_TIRA::get, 4, 1, true),
    GRAVEDAD_GOLPE("aelyra_gravedad_golpe", Sonidos.AELYRA_GRAVEDAD_GOLPE::get, 2, 1, false),
    PLUMAS_AVISA("aelyra_plumas", Sonidos.AELYRA_PLUMAS::get, 3, 1, true),
    PLUMAS_SALE("aelyra_plumas_salen", Sonidos.AELYRA_PLUMAS_SALEN::get, 3, 1, true),
    DANZA_AVISA("aelyra_danza", Sonidos.AELYRA_DANZA::get, 3, 1, true),
    DANZA_CORTA("aelyra_danza_corte", Sonidos.AELYRA_DANZA_CORTE::get, 3, 1, false),
    DANZA_GIRA("aelyra_danza_giro", Sonidos.AELYRA_DANZA_GIRO::get, 3, 1, false),
    /** Aquí va la voz: «DESCEND». */
    METEORITOS_AVISA("aelyra_descend", Sonidos.AELYRA_DESCEND::get, 4, 1, true),
    METEORITO_CAE("aelyra_meteorito_golpe", Sonidos.AELYRA_METEORITO_GOLPE::get, 2, 1, false),
    SERAFINES_AVISA("aelyra_serafines", Sonidos.AELYRA_SERAFINES::get, 4, 1, false),
    SERAFINES_LLEGAN("aelyra_serafines_llegan", Sonidos.AELYRA_SERAFINES_LLEGAN::get, 2, 1, false),
    /** El límite de la fase II: se cierra el amparo, y cada golpe que para. */
    AMPARO_EMPIEZA("aelyra_amparo", Sonidos.AELYRA_AMPARO::get, 2, 1, false),
    AMPARO_PARA("aelyra_amparo_golpe", Sonidos.AELYRA_AMPARO_GOLPE::get, 2, 1, false),
    /** Al pasar a la fase III: se deshacen, y su luz termina de llegar. */
    SERAFINES_VUELVEN("serafines_vuelven", Sonidos.SERAFINES_VUELVEN::get, 3, 1, false),
    ENERGIA_LLEGA("aelyra_energia", Sonidos.AELYRA_ENERGIA::get, 4, 1, false),
    SERAFIN_CARGA("serafin_carga", Sonidos.SERAFIN_CARGA::get, 2, 1, true),
    SERAFIN_DISPARA("serafin_rayo", Sonidos.SERAFIN_RAYO::get, 1.5F, 1, true),
    SERAFIN_CAE("serafin_cae", Sonidos.SERAFIN_CAE::get, 2, 1, false),
    ATURDIDA("aelyra_vulnerable", Sonidos.AELYRA_VULNERABLE::get, 4, 1, true),
    REFLEJO_AVISA("aelyra_reflejo", Sonidos.AELYRA_REFLEJO::get, 3, 1, false),
    REFLEJO_SURGE("reflejo_surge", Sonidos.REFLEJO_SURGE::get, 1.5F, 1, false),
    REFLEJO_LEVANTA("reflejo_levanta", Sonidos.REFLEJO_LEVANTA::get, 1, 1, true),
    REFLEJO_PEGA("reflejo_golpe", Sonidos.REFLEJO_GOLPE::get, 1, 1, false),
    REFLEJO_DESHACE("reflejo_deshace", Sonidos.REFLEJO_DESHACE::get, 1.5F, 1, false),
    // Fase III.
    JUICIO_AVISA("aelyra_juicio_aviso", Sonidos.AELYRA_JUICIO_AVISO::get, 4, 1, true),
    JUICIO_ULTIMO("aelyra_juicio_ultimo", Sonidos.AELYRA_JUICIO_ULTIMO::get, 4, 1, true),
    JUICIO_LUZ("aelyra_juicio_luz", Sonidos.AELYRA_JUICIO_LUZ::get, 4, 1, false),
    PRISION_AVISA("aelyra_prision_aviso", Sonidos.AELYRA_PRISION_AVISO::get, 3, 1, true),
    PRISION_CIERRA("aelyra_prision_cierra", Sonidos.AELYRA_PRISION_CIERRA::get, 3, 1, true),
    PRISION_GIRA("aelyra_prision_gira", Sonidos.AELYRA_PRISION_GIRA::get, 2, 1, true),
    PRISION_GOLPE("aelyra_prision_golpe", Sonidos.AELYRA_PRISION_GOLPE::get, 2, 1, false),
    PRISION_ABRE("aelyra_prision_abre", Sonidos.AELYRA_PRISION_ABRE::get, 2.5F, 1, false),
    PRISION_ESTALLA("aelyra_prision_estalla", Sonidos.AELYRA_PRISION_ESTALLA::get, 3, 1, false),
    ORBITAS_AVISA("aelyra_orbitas_aviso", Sonidos.AELYRA_ORBITAS_AVISO::get, 4, 1, true),
    ORBITAS_PARTE("aelyra_orbitas_parte", Sonidos.AELYRA_ORBITAS_PARTE::get, 4, 1, true),
    ORBITAS_GIRA("aelyra_orbitas_gira", Sonidos.AELYRA_ORBITAS_GIRA::get, 3, 1, true),
    ORBITAS_CAMBIA("aelyra_orbitas_cambia", Sonidos.AELYRA_ORBITAS_CAMBIA::get, 4, 1, true),
    ORBITAS_GOLPE("aelyra_orbitas_golpe", Sonidos.AELYRA_ORBITAS_GOLPE::get, 2, 1, false),
    ORBITAS_TERMINA("aelyra_orbitas_termina", Sonidos.AELYRA_ORBITAS_TERMINA::get, 3, 1, false),
    // Fase IV y desenlace.
    BARRERA_RESISTE("aelyra_barrera_resiste", Sonidos.AELYRA_BARRERA_RESISTE::get, 5, 1, false),
    BARRERA_TEJE("aelyra_barrera_teje", Sonidos.AELYRA_BARRERA_TEJE::get, 5, 1, true),
    ECLIPSE_ASPIRA("aelyra_eclipse_aspira", Sonidos.AELYRA_ECLIPSE_ASPIRA::get, 4, 1, false),
    ESCUDO_ANCLA("aelyra_escudo_ancla", Sonidos.AELYRA_ESCUDO_ANCLA::get, 3, 1, false),
    GEMA_APAGA_1("aelyra_gema_apaga_1", Sonidos.AELYRA_GEMA_APAGA_1::get, 4, 1, false),
    GEMA_APAGA_2("aelyra_gema_apaga_2", Sonidos.AELYRA_GEMA_APAGA_2::get, 4, 1, false),
    GEMA_APAGA_3("aelyra_gema_apaga_3", Sonidos.AELYRA_GEMA_APAGA_3::get, 4, 1, false),
    GUARDIA_EMERGE("aelyra_guardia_emerge", Sonidos.AELYRA_GUARDIA_EMERGE::get, 3, 1, false),
    LUZ_CONTRA_ESCUDOS("aelyra_luz_contra_escudos", Sonidos.AELYRA_LUZ_CONTRA_ESCUDOS::get, 5, 1, false),
    ONDA_SOBERANO("aelyra_onda_soberano", Sonidos.AELYRA_ONDA_SOBERANO::get, 5, 1, false),
    REGRESO_DESCIENDE("aelyra_regreso_desciende", Sonidos.AELYRA_REGRESO_DESCIENDE::get, 5, 1, false),
    RODILLAS_MARMOL("aelyra_rodillas_marmol", Sonidos.AELYRA_RODILLAS_MARMOL::get, 3, 1, false),
    SELLO_FRACTURA_1("aelyra_sello_fractura_1", Sonidos.AELYRA_SELLO_FRACTURA_1::get, 5, 1, false),
    SELLO_FRACTURA_2("aelyra_sello_fractura_2", Sonidos.AELYRA_SELLO_FRACTURA_2::get, 5, 1, false),
    SELLO_FRACTURA_3("aelyra_sello_fractura_3", Sonidos.AELYRA_SELLO_FRACTURA_3::get, 5, 1, false),
    SELLO_FRACTURA_4("aelyra_sello_fractura_4", Sonidos.AELYRA_SELLO_FRACTURA_4::get, 5, 1, false),
    SOMBRA_EXTIENDE("aelyra_sombra_extiende", Sonidos.AELYRA_SOMBRA_EXTIENDE::get, 4, 1, false),
    SOMBRA_MARMOL("aelyra_sombra_marmol", Sonidos.AELYRA_SOMBRA_MARMOL::get, 4, 1, false),
    SUPERNOVA_CONCENTRA("aelyra_supernova_concentra", Sonidos.AELYRA_SUPERNOVA_CONCENTRA::get, 6, 1, true),
    SUPERNOVA_PULSO("aelyra_supernova_pulso", Sonidos.AELYRA_SUPERNOVA_PULSO::get, 6, 1, true),
    // El cierre. Son respiraciones y alas, sin palabras.
    REPLIEGUE("aelyra_repliegue", Sonidos.AELYRA_REPLIEGUE::get, 1, 1, false),
    ALIENTO("aelyra_aliento", Sonidos.AELYRA_ALIENTO::get, 1, 1, false),
    SUSPIRO("aelyra_suspiro", Sonidos.AELYRA_SUSPIRO::get, 1, 1, false),
    DESVANECER("aelyra_desvanecer", Sonidos.AELYRA_DESVANECER::get, 1, 1, false);

    final String id;
    final Supplier<SoundEvent> que;
    final float volumen, tono;
    /** Si avisa de algo que hay que esquivar o aprovechar. */
    public final boolean avisa;

    Voces(String id, Supplier<SoundEvent> que, float volumen, float tono, boolean avisa) {
        this.id = id;
        this.que = que;
        this.volumen = volumen;
        this.tono = tono;
        this.avisa = avisa;
    }

    /** Cuál es ese sonido del mod, o nada. */
    public static Voces de(String id) {
        for (var cual : values()) if (cual.id.equals(id)) return cual;
        return null;
    }
}
