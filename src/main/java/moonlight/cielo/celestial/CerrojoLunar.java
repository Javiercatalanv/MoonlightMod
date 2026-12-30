package moonlight.cielo.celestial;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Prision;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * El cerrojo de una Prisión Lunar, y con él la jaula: dónde está, hacia dónde mira la abertura y quiénes siguen adentro. A quien está
 * adentro lo detiene su propio juego (`Encierro`), porque de su movimiento manda él; aquí se decide quién quedó, quién salió, cuándo se
 * abre y a quién le pega. Solo existe dentro de un `Encuentro`.
 */
public final class CerrojoLunar extends Entity {
    private static final EntityDataAccessor<JaulaCelestial> JAULA = SynchedEntityData.defineId(CerrojoLunar.class, Celestial.JAULA.get());
    /** Lo que se queda después de abrirse o estallar, para que se vea cómo termina. */
    public static final int APAGA = 16;

    private Compania compania;
    /** Con qué id quedó adentro cada quien: si se reconecta tiene otro, y ya no está preso. */
    private final Map<UUID, Integer> presos = new LinkedHashMap<>();
    /** De quiénes ya se decidió si quedaron adentro, y si les tocó el estallido. */
    private final Set<UUID> vistos = new HashSet<>(), juzgados = new HashSet<>();
    private final Map<UUID, Long> pegaron = new HashMap<>();

    public CerrojoLunar(EntityType<? extends CerrojoLunar> tipo, Level mundo) {
        super(tipo, mundo);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        datos.define(JAULA, JaulaCelestial.NUEVA);
    }

    public JaulaCelestial jaula() {
        return entityData.get(JAULA);
    }

    /** Ticks desde que empezó el ataque. */
    public float tiempo(float parcial) {
        return Math.max(0, level().getGameTime() - jaula().inicio() + parcial);
    }

    /** Si las barras detienen a alguien. */
    public boolean cerrada() {
        float t = tiempo(0);
        return jaula().abierta() == 0 && t >= Prision.CIERRA && t < Prision.ESTALLA;
    }

    void preparar(Compania compania, net.minecraft.world.phys.Vec3 centro, float inicial, int sentido) {
        this.compania = compania;
        entityData.set(JAULA, new JaulaCelestial(centro, inicial, sentido, level().getGameTime(), 0, 0, List.of()));
        double a = Math.toRadians(inicial + 180);
        moveTo(centro.x - Math.sin(a) * Prision.CERROJO, centro.y, centro.z + Math.cos(a) * Prision.CERROJO, inicial + 180, 0);
    }

    private double lejos(Entity quien) {
        return quien.position().subtract(jaula().centro()).horizontalDistance();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (compania == null || compania.jefa.isRemoved() || !compania.jefa.isAlive()) {
            discard();
            return;
        }
        int t = (int) tiempo(0);
        var jaula = jaula();
        if (jaula.abierta() != 0) {
            if (level().getGameTime() - jaula.abierta() >= APAGA) discard();
            return;
        }
        if (t < Prision.CIERRA) return;
        var estan = compania.encuentro.presentes();
        boolean cambio = presos.keySet().removeIf(quien -> estan.stream().noneMatch(p -> p.getUUID().equals(quien) && p.getId() == presos.get(quien)));
        boolean falta = false;
        for (var persona : estan) {
            var quien = persona.getUUID();
            // El tick que esa persona estaba viendo cuando se puso ahí.
            int u = t - Aelyra.atraso(persona);
            if (u < Prision.CIERRA) falta = true;
            else if (vistos.add(quien)) {
                // Quien llega o vuelve con la jaula ya cerrada no queda preso.
                if (u > Prision.CIERRA + 2 || lejos(persona) > Prision.RADIO) continue;
                presos.put(quien, persona.getId());
                cambio = true;
            } else if (presos.containsKey(quien) && lejos(persona) > Prision.AFUERA) {
                presos.remove(quien);
                cambio = true;
                Escena.prisionAbre(this);
            }
        }
        if (t >= Prision.ESTALLA) {
            estalla(t, estan);
            if (t >= Accion.PRISION.dura()) discard();
            return;
        }
        if (cambio) entityData.set(JAULA, jaula.con(jaula.golpes(), 0, List.copyOf(presos.values())));
        // Sin nadie adentro ya no sirve de nada.
        if (!falta && presos.isEmpty()) abrir(jaula.golpes());
    }

    private void abrir(int golpes) {
        presos.clear();
        entityData.set(JAULA, jaula().con(golpes, level().getGameTime(), List.of()));
        Escena.prisionDejaDeGirar(this);
    }

    /** A cada quien en el tick en que lo ve, una sola vez. */
    private void estalla(int t, List<ServerPlayer> estan) {
        for (var persona : estan) {
            if (t - Aelyra.atraso(persona) < Prision.ESTALLA || !juzgados.add(persona.getUUID()) || lejos(persona) > Prision.RADIO) continue;
            persona.hurt(compania.jefa.resplandor(), Prision.DANO);
        }
    }

    /** Un golpe con lo que sea, también con la mano. Desde adentro no cuenta. */
    private void golpear(Entity quien) {
        if (!(quien instanceof ServerPlayer persona) || !cerrada() || compania == null || !compania.encuentro.presentes().contains(persona)) return;
        if (presos.containsKey(persona.getUUID()) || lejos(persona) <= Prision.RADIO) return;
        long ahora = level().getGameTime();
        if (ahora - pegaron.getOrDefault(persona.getUUID(), Long.MIN_VALUE / 2) < Prision.ENTRE_GOLPES) return;
        pegaron.put(persona.getUUID(), ahora);
        compania.encuentro.participa(persona);
        var jaula = jaula();
        int van = jaula.golpes() + 1;
        Escena.prisionGolpe(this, van);
        if (van < Prision.GOLPES) entityData.set(JAULA, jaula.con(van, 0, jaula.presos()));
        else {
            abrir(van);
            Escena.prisionAbre(this);
        }
    }

    /** Se pregunta antes de calcular el daño: así cuenta igual quien tiene debilidad o las manos vacías. */
    @Override
    public boolean skipAttackInteraction(Entity quien) {
        if (!level().isClientSide) golpear(quien);
        return true;
    }

    /** Una flecha, un tridente o lo que lance alguien. */
    @Override
    public boolean hurt(DamageSource origen, float cuanto) {
        if (level().isClientSide) return false;
        golpear(origen.getEntity());
        return false;
    }

    /** Minecraft pone estas criaturas entre las neutrales, y así no se podía cortar lo que estaban haciendo sonar. */
    @Override
    public net.minecraft.sounds.SoundSource getSoundSource() {
        return net.minecraft.sounds.SoundSource.HOSTILE;
    }

    @Override
    public boolean isPickable() {
        return cerrada();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag datos) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag datos) {}

    /** Las barras salen de la caja del cerrojo. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(2 * Prision.CERROJO + 1, 3, 2 * Prision.CERROJO + 1);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double lejos) {
        return lejos < 96 * 96;
    }
}
