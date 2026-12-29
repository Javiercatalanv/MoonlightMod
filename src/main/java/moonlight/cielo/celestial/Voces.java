package moonlight.cielo.celestial;

import java.util.function.Supplier;
import moonlight.cielo.Sonidos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Los puntos donde suena algo en la fase I y II, uno por línea. PROVISORIOS: son sonidos del juego, elegidos para que cada ataque se
 * distinga. Cuando llegue el definitivo se registra en `Sonidos` y se cambia solo su línea aquí. `id` es el nombre reservado en el contrato.
 */
enum Voces {
    LLUVIA_TENSA("aelyra_lluvia_tensa", () -> SoundEvents.CROSSBOW_LOADING_END.value(), 3, 0.5F),
    LLUVIA_SUELTA("aelyra_lluvia", () -> SoundEvents.CROSSBOW_SHOOT, 3, 0.6F),
    LLUVIA_GOLPE("aelyra_lluvia_golpe", () -> SoundEvents.AMETHYST_BLOCK_BREAK, 1.4F, 0.7F),
    GRAVEDAD_AVISA("aelyra_gravedad", () -> SoundEvents.RESPAWN_ANCHOR_CHARGE, 4, 0.5F),
    GRAVEDAD_TIRA("aelyra_gravedad_tira", () -> SoundEvents.BEACON_DEACTIVATE, 4, 0.5F),
    GRAVEDAD_GOLPE("aelyra_gravedad_golpe", () -> SoundEvents.TRIDENT_THUNDER.value(), 2, 0.7F),
    PLUMAS_AVISA("aelyra_plumas", () -> SoundEvents.ENDER_DRAGON_FLAP, 3, 0.8F),
    PLUMAS_SALE("aelyra_plumas_salen", () -> SoundEvents.TRIDENT_THROW.value(), 3, 1.3F),
    DANZA_AVISA("aelyra_danza", () -> SoundEvents.TRIDENT_RETURN, 3, 0.7F),
    DANZA_CORTA("aelyra_danza_corte", () -> SoundEvents.PLAYER_ATTACK_SWEEP, 3, 0.7F),
    DANZA_GIRA("aelyra_danza_giro", () -> SoundEvents.TRIDENT_RIPTIDE_2.value(), 3, 0.8F),
    /** Aquí va la voz: «DESCEND». */
    METEORITOS_AVISA("aelyra_descend", () -> SoundEvents.WARDEN_ROAR, 4, 1.4F),
    METEORITO_CAE("aelyra_meteorito_golpe", () -> Sonidos.METEORITO_CERCA.get(), 2, 1),
    SERAFINES_AVISA("aelyra_serafines", () -> SoundEvents.BEACON_ACTIVATE, 4, 1.2F),
    SERAFINES_LLEGAN("aelyra_serafines_llegan", () -> SoundEvents.TOTEM_USE, 2, 1.3F),
    /** El límite de la fase II: se cierra el amparo, y cada golpe que para. */
    AMPARO_EMPIEZA("aelyra_amparo", () -> SoundEvents.TOTEM_USE, 2, 0.6F),
    AMPARO_PARA("aelyra_amparo_golpe", () -> SoundEvents.SHIELD_BLOCK, 2, 1.5F),
    /** Al pasar a la fase III: se deshacen, y su luz termina de llegar. */
    SERAFINES_VUELVEN("serafines_vuelven", () -> SoundEvents.BEACON_DEACTIVATE, 3, 1.5F),
    ENERGIA_LLEGA("aelyra_energia", () -> SoundEvents.BEACON_POWER_SELECT, 4, 1.3F),
    SERAFIN_CARGA("serafin_carga", () -> SoundEvents.GUARDIAN_ATTACK, 2, 1.4F),
    SERAFIN_DISPARA("serafin_rayo", () -> SoundEvents.WARDEN_SONIC_BOOM, 1.5F, 1.7F),
    SERAFIN_CAE("serafin_cae", () -> SoundEvents.AMETHYST_CLUSTER_BREAK, 2, 0.6F),
    ATURDIDA("aelyra_vulnerable", () -> SoundEvents.WARDEN_HEARTBEAT, 4, 0.7F),
    REFLEJO_AVISA("aelyra_reflejo", () -> SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 3, 0.6F),
    REFLEJO_SURGE("reflejo_surge", () -> SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.5F, 0.8F),
    REFLEJO_LEVANTA("reflejo_levanta", () -> SoundEvents.TRIDENT_RETURN, 1, 1.5F),
    REFLEJO_PEGA("reflejo_golpe", () -> SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.4F),
    REFLEJO_DESHACE("reflejo_deshace", () -> SoundEvents.PLAYER_SPLASH, 1.5F, 0.6F);

    final String id;
    final Supplier<SoundEvent> que;
    final float volumen, tono;

    Voces(String id, Supplier<SoundEvent> que, float volumen, float tono) {
        this.id = id;
        this.que = que;
        this.volumen = volumen;
        this.tono = tono;
    }
}
