package moonlight.cielo;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Los sonidos propios. Se hacen con `arte/sonidos.py`. */
public final class Sonidos {
    static final DeferredRegister<SoundEvent> TODOS = DeferredRegister.create(Registries.SOUND_EVENT, MoonLightCielo.ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> EE_REFLEJO = sonido("ee_reflejo");
    public static final DeferredHolder<SoundEvent, SoundEvent> EE_VELO = sonido("ee_velo");
    public static final DeferredHolder<SoundEvent, SoundEvent> EE_GUARDIA = sonido("ee_guardia");
    public static final DeferredHolder<SoundEvent, SoundEvent> EE_UNION = sonido("ee_union");
    public static final DeferredHolder<SoundEvent, SoundEvent> EE_JURAMENTO = sonido("ee_juramento");
    public static final DeferredHolder<SoundEvent, SoundEvent> EE_AMPARO = sonido("ee_amparo");
    public static final DeferredHolder<SoundEvent, SoundEvent> EE_DEUDA = sonido("ee_deuda");
    public static final DeferredHolder<SoundEvent, SoundEvent> EE_TREGUA = sonido("ee_tregua");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALTAR_DESPERTAR = sonido("altar_despertar");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALTAR_CARGA = sonido("altar_carga");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALTAR_APERTURA = sonido("altar_apertura");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALTAR_ENTRADA = sonido("altar_entrada");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALTAR_CIERRE = sonido("altar_cierre");

    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_APARICION = sonido("aelyra_aparicion");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_AVISO = sonido("aelyra_aviso");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_TAJO = sonido("aelyra_tajo");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_FASE = sonido("aelyra_fase");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_CAIDA = sonido("aelyra_caida");

    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_LLUVIA_TENSA = sonido("aelyra_lluvia_tensa");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_LLUVIA = sonido("aelyra_lluvia");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_LLUVIA_GOLPE = sonido("aelyra_lluvia_golpe");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_GRAVEDAD = sonido("aelyra_gravedad");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_GRAVEDAD_TIRA = sonido("aelyra_gravedad_tira");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_GRAVEDAD_GOLPE = sonido("aelyra_gravedad_golpe");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_PLUMAS = sonido("aelyra_plumas");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_PLUMAS_SALEN = sonido("aelyra_plumas_salen");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_DANZA = sonido("aelyra_danza");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_DANZA_CORTE = sonido("aelyra_danza_corte");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_DANZA_GIRO = sonido("aelyra_danza_giro");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_DESCEND = sonido("aelyra_descend");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_METEORITO_GOLPE = sonido("aelyra_meteorito_golpe");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_SERAFINES = sonido("aelyra_serafines");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_SERAFINES_LLEGAN = sonido("aelyra_serafines_llegan");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_AMPARO = sonido("aelyra_amparo");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_AMPARO_GOLPE = sonido("aelyra_amparo_golpe");
    public static final DeferredHolder<SoundEvent, SoundEvent> SERAFINES_VUELVEN = sonido("serafines_vuelven");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_ENERGIA = sonido("aelyra_energia");
    public static final DeferredHolder<SoundEvent, SoundEvent> SERAFIN_CARGA = sonido("serafin_carga");
    public static final DeferredHolder<SoundEvent, SoundEvent> SERAFIN_RAYO = sonido("serafin_rayo");
    public static final DeferredHolder<SoundEvent, SoundEvent> SERAFIN_CAE = sonido("serafin_cae");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_VULNERABLE = sonido("aelyra_vulnerable");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_REFLEJO = sonido("aelyra_reflejo");
    public static final DeferredHolder<SoundEvent, SoundEvent> REFLEJO_SURGE = sonido("reflejo_surge");
    public static final DeferredHolder<SoundEvent, SoundEvent> REFLEJO_LEVANTA = sonido("reflejo_levanta");
    public static final DeferredHolder<SoundEvent, SoundEvent> REFLEJO_GOLPE = sonido("reflejo_golpe");
    public static final DeferredHolder<SoundEvent, SoundEvent> REFLEJO_DESHACE = sonido("reflejo_deshace");

    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_JUICIO_AVISO = sonido("aelyra_juicio_aviso");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_JUICIO_ULTIMO = sonido("aelyra_juicio_ultimo");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_JUICIO_LUZ = sonido("aelyra_juicio_luz");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_PRISION_AVISO = sonido("aelyra_prision_aviso");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_PRISION_CIERRA = sonido("aelyra_prision_cierra");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_PRISION_GIRA = sonido("aelyra_prision_gira");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_PRISION_GOLPE = sonido("aelyra_prision_golpe");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_PRISION_ABRE = sonido("aelyra_prision_abre");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_PRISION_ESTALLA = sonido("aelyra_prision_estalla");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_ORBITAS_AVISO = sonido("aelyra_orbitas_aviso");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_ORBITAS_PARTE = sonido("aelyra_orbitas_parte");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_ORBITAS_GIRA = sonido("aelyra_orbitas_gira");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_ORBITAS_CAMBIA = sonido("aelyra_orbitas_cambia");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_ORBITAS_GOLPE = sonido("aelyra_orbitas_golpe");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_ORBITAS_TERMINA = sonido("aelyra_orbitas_termina");

    /** Lo que dice Aelyra. Las cuatro últimas esperan el regreso de Vaelkor. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_VOZ_ALMA = sonido("aelyra_voz_alma");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_VOZ_DESAFIO = sonido("aelyra_voz_desafio");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_VOZ_SERAFINES = sonido("aelyra_voz_serafines");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_VOZ_REFLEJO = sonido("aelyra_voz_reflejo");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_VOZ_JUICIO = sonido("aelyra_voz_juicio");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_VOZ_REGRESO = sonido("aelyra_voz_regreso");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_VOZ_VAELKOR = sonido("aelyra_voz_vaelkor");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_VOZ_PROMESA = sonido("aelyra_voz_promesa");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_VOZ_ESPERANZA = sonido("aelyra_voz_esperanza");

    public static final DeferredHolder<SoundEvent, SoundEvent> CAIDA = sonido("caida");
    public static final DeferredHolder<SoundEvent, SoundEvent> METEORITO_LEJOS = sonido("meteorito_lejos");
    public static final DeferredHolder<SoundEvent, SoundEvent> METEORITO_CERCA = sonido("meteorito_cerca");
    public static final DeferredHolder<SoundEvent, SoundEvent> METEORITO_INTERCEPTO = sonido("meteorito_intercepto");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRIETA = sonido("grieta");
    public static final DeferredHolder<SoundEvent, SoundEvent> VIGIA = sonido("vigia");
    public static final DeferredHolder<SoundEvent, SoundEvent> DESCUBRIR = sonido("descubrir");
    public static final DeferredHolder<SoundEvent, SoundEvent> HILO = sonido("hilo");
    public static final DeferredHolder<SoundEvent, SoundEvent> FAROL = sonido("farol");
    public static final DeferredHolder<SoundEvent, SoundEvent> MEDUSA = sonido("medusa");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZORRO = sonido("zorro");
    public static final DeferredHolder<SoundEvent, SoundEvent> SOMBRA = sonido("sombra");
    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL = sonido("portal");
    public static final DeferredHolder<SoundEvent, SoundEvent> ECLIPSE = sonido("eclipse");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAYO = sonido("rayo");
    public static final DeferredHolder<SoundEvent, SoundEvent> ECLIPSE_CAE = sonido("eclipse_cae");

    public static final DeferredHolder<SoundEvent, SoundEvent> REY = sonido("rey");
    public static final DeferredHolder<SoundEvent, SoundEvent> TAJO = sonido("tajo");

    public static final DeferredHolder<SoundEvent, SoundEvent> DESENVAINAR = sonido("desenvainar");
    public static final DeferredHolder<SoundEvent, SoundEvent> CARGA = sonido("carga");
    public static final DeferredHolder<SoundEvent, SoundEvent> FRACTURA = sonido("fractura");
    public static final DeferredHolder<SoundEvent, SoundEvent> CORONA = sonido("corona");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOVEDA = sonido("boveda");
    public static final DeferredHolder<SoundEvent, SoundEvent> VIGILIA = sonido("vigilia");
    public static final DeferredHolder<SoundEvent, SoundEvent> PASO = sonido("paso");
    public static final DeferredHolder<SoundEvent, SoundEvent> CORO = sonido("coro");

    public static final DeferredHolder<SoundEvent, SoundEvent> ECLIPSE_DEBIL = sonido("eclipse_debil");
    public static final DeferredHolder<SoundEvent, SoundEvent> ECLIPSE_ONDA = sonido("eclipse_onda");
    public static final DeferredHolder<SoundEvent, SoundEvent> SOL_CARGA = sonido("sol_carga");
    public static final DeferredHolder<SoundEvent, SoundEvent> SOL_DISPARO = sonido("sol_disparo");
    public static final DeferredHolder<SoundEvent, SoundEvent> LUNA_CARGA = sonido("luna_carga");
    public static final DeferredHolder<SoundEvent, SoundEvent> LUNA_FIJA = sonido("luna_fija");
    public static final DeferredHolder<SoundEvent, SoundEvent> LUNA_HAZ = sonido("luna_haz");

    public static final DeferredHolder<SoundEvent, SoundEvent> REY_ARISE = sonido("rey_arise");

    // Fase IV y desenlace.
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_BARRERA_RESISTE = sonido("aelyra_barrera_resiste");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_BARRERA_TEJE = sonido("aelyra_barrera_teje");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_ECLIPSE_ASPIRA = sonido("aelyra_eclipse_aspira");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_ESCUDO_ANCLA = sonido("aelyra_escudo_ancla");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_GEMA_APAGA_1 = sonido("aelyra_gema_apaga_1");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_GEMA_APAGA_2 = sonido("aelyra_gema_apaga_2");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_GEMA_APAGA_3 = sonido("aelyra_gema_apaga_3");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_GUARDIA_EMERGE = sonido("aelyra_guardia_emerge");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_LUZ_CONTRA_ESCUDOS = sonido("aelyra_luz_contra_escudos");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_ONDA_SOBERANO = sonido("aelyra_onda_soberano");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_REGRESO_DESCIENDE = sonido("aelyra_regreso_desciende");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_PATIO_SERENO = sonido("aelyra_patio_sereno");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_INSCRIPCION = sonido("aelyra_inscripcion");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_ESPEJO = sonido("aelyra_espejo");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_NUEVE_REBOTES = sonido("aelyra_nueve_rebotes");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_UNION_GEMAS = sonido("aelyra_union_gemas");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_CORONA_ENCAJA = sonido("aelyra_corona_encaja");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_CORONA_PORTADOR = sonido("aelyra_corona_portador");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_GUARDIA_DISUELVE = sonido("aelyra_guardia_disuelve");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_ALIENTO = sonido("aelyra_aliento");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_SUSPIRO = sonido("aelyra_suspiro");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_REPLIEGUE = sonido("aelyra_repliegue");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_DESVANECER = sonido("aelyra_desvanecer");
    /** Una por gema, en el orden del cielo. Suenan al leerlas en el libro. */
    public static final java.util.List<DeferredHolder<SoundEvent, SoundEvent>> GEMAS = java.util.stream.Stream.of("verdad", "justicia", "guia", "valor", "vida", "amor", "memoria", "esperanza",
        "secreto", "perdon", "libertad", "refugio", "descanso", "duelo", "olvido", "regreso").map(cual -> sonido("aelyra_gema_" + cual)).toList();
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_RODILLAS_MARMOL = sonido("aelyra_rodillas_marmol");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_SELLO_FRACTURA_1 = sonido("aelyra_sello_fractura_1");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_SELLO_FRACTURA_2 = sonido("aelyra_sello_fractura_2");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_SELLO_FRACTURA_3 = sonido("aelyra_sello_fractura_3");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_SELLO_FRACTURA_4 = sonido("aelyra_sello_fractura_4");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_SOMBRA_EXTIENDE = sonido("aelyra_sombra_extiende");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_SOMBRA_MARMOL = sonido("aelyra_sombra_marmol");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_SUPERNOVA_CONCENTRA = sonido("aelyra_supernova_concentra");
    public static final DeferredHolder<SoundEvent, SoundEvent> AELYRA_SUPERNOVA_PULSO = sonido("aelyra_supernova_pulso");

    private Sonidos() {}

    private static DeferredHolder<SoundEvent, SoundEvent> sonido(String nombre) {
        return TODOS.register(nombre, id -> SoundEvent.createVariableRangeEvent(id));
    }
}
