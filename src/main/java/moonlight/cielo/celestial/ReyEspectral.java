package moonlight.cielo.celestial;

import java.util.UUID;
import moonlight.cielo.celestial.UltimaEscena.Acto;
import moonlight.cielo.logica.celestial.UltimaOrden;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Vaelkor, que vuelve por la última orden. Es una aparición: no pelea, no estorba y nadie lo toca. Hay una sola en cada pelea, y con ella
 * se dibujan también su guardia, los sellos, la barrera y el desenlace. Durante la pelea lo mueve `UltimaFase`; después de la victoria
 * avanza solo, y no decide nada: si se borra, no cambia más que lo que se ve.
 */
public final class ReyEspectral extends Entity {
    private static final EntityDataAccessor<UltimaEscena> ESCENA = SynchedEntityData.defineId(ReyEspectral.class, Celestial.ESCENA.get());

    /** Si la pelea que lo trajo todavía lo lleva. */
    UltimaFase fase;
    /** Hasta qué tick del acto ya sonó y se mostró. */
    private long desde = Long.MIN_VALUE;
    private int hecho = -1;
    /** Lo que pasa cuando la escena termina entera. */
    Runnable alFinal;

    public ReyEspectral(EntityType<? extends ReyEspectral> tipo, Level mundo) {
        super(tipo, mundo);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder datos) {
        datos.define(ESCENA, UltimaEscena.NUEVA);
    }

    public UltimaEscena escena() {
        return entityData.get(ESCENA);
    }

    void escena(UltimaEscena nueva) {
        entityData.set(ESCENA, nueva);
    }

    /** Ticks desde que empezó el acto. */
    public float tiempo(float parcial) {
        return Math.max(0, level().getGameTime() - escena().inicio() + parcial);
    }

    /** Ticks desde que empezó el eclipse. */
    public float eclipse(float parcial) {
        return Math.max(0, level().getGameTime() - escena().eclipse() + parcial);
    }

    /** Aparece en el medio de la arena, si no hay otro. */
    static ReyEspectral traer(ServerLevel mundo, Vec3 centro, Acto acto, UUID portador) {
        despedir(mundo);
        var rey = Celestial.REY.get().create(mundo);
        if (rey == null) return null;
        rey.moveTo(centro.x, centro.y, centro.z, 180, 0);
        long ahora = mundo.getGameTime();
        // En el desenlace el cielo ya está oscuro: se parte como si el eclipse hubiera terminado hace rato.
        long eclipse = acto == Acto.ECLIPSE ? ahora : ahora - moonlight.cielo.logica.celestial.Accion.ARISE.dura();
        rey.escena(new UltimaEscena(acto, ahora, eclipse, acto == Acto.ECLIPSE ? 0 : UltimaOrden.TODOS, UltimaEscena.NUEVA.cuando(), 0, acto == Acto.ECLIPSE ? 0 : ahora - 200, portador));
        return mundo.addFreshEntity(rey) ? rey : null;
    }

    /** Se va sin más. Se puede llamar aunque no esté. */
    static void despedir(ServerLevel mundo) {
        for (var rey : mundo.getEntities(Celestial.REY.get(), rey -> true)) rey.discard();
    }

    /** El que está mostrando el desenlace, o nada. */
    static ReyEspectral desenlace(ServerLevel mundo) {
        for (var rey : mundo.getEntities(Celestial.REY.get(), rey -> !rey.isRemoved() && rey.escena().acto().desenlace())) return rey;
        return null;
    }

    /** Dónde está Aelyra cuando se toman de las manos. */
    static Vec3 junto(Vec3 centro) {
        return centro.add(UltimaOrden.JUNTOS_X, 0, UltimaOrden.JUNTOS);
    }

    /** Si quien llevaba la corona ya no está, la recibe otra persona de las que siguen ahí. */
    void elegirPortador() {
        var e = escena();
        var estan = ((ServerLevel) level()).getPlayers(quien -> quien.isAlive() && !quien.isSpectator());
        if (estan.isEmpty() || estan.stream().anyMatch(quien -> quien.getUUID().equals(e.portador()))) return;
        // Antes que nadie, quienes entraron por el altar: quien vino a mirar no pasa por delante.
        var quien = estan.stream().filter(uno -> uno.hasData(Celestial.REGRESO)).findFirst().orElse(estan.getFirst());
        escena(new UltimaEscena(e.acto(), e.inicio(), e.eclipse(), e.rotos(), e.cuando(), e.limite(), e.teje(), quien.getUUID()));
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel mundo)) return;
        var acto = escena().acto();
        if (!acto.desenlace()) {
            // Sin su pelea no le queda nada que hacer.
            if (fase == null || fase.termino()) discard();
            return;
        }
        int t = (int) tiempo(0), dura = switch (acto) {
            case PROMESA -> UltimaOrden.PROMESA;
            case DESPEDIDA -> UltimaOrden.DESPEDIDA;
            default -> UltimaOrden.EQUILIBRIO;
        };
        // El acto empieza después del turno de esta criatura: sin esto se perdía lo que pasa en su primer tick.
        if (escena().inicio() != desde) {
            desde = escena().inicio();
            hecho = -1;
        }
        for (int u = Math.max(hecho + 1, t - 4); u <= t; u++) Escena.desenlace(mundo, this, acto, u);
        hecho = t;
        if (t < dura) return;
        if (acto != Acto.EQUILIBRIO) {
            elegirPortador();
            escena(escena().pasa(acto == Acto.PROMESA ? Acto.DESPEDIDA : Acto.EQUILIBRIO, mundo.getGameTime(), 0, escena().teje()));
            return;
        }
        discard();
        if (alFinal != null) alFinal.run();
    }

    @Override
    public boolean hurt(DamageSource origen, float cuanto) {
        return false;
    }

    /** Minecraft pone estas criaturas entre las neutrales, y así no se podía cortar lo que estaban haciendo sonar. */
    @Override
    public net.minecraft.sounds.SoundSource getSoundSource() {
        return net.minecraft.sounds.SoundSource.HOSTILE;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean ignoreExplosion(net.minecraft.world.level.Explosion explosion) {
        return true;
    }

    @Override
    public net.minecraft.world.level.material.PushReaction getPistonPushReaction() {
        return net.minecraft.world.level.material.PushReaction.IGNORE;
    }

    /** Dibuja cosas en toda la arena. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(80);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double lejos) {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag datos) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag datos) {}
}
