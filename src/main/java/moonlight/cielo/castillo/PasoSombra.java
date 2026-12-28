package moonlight.cielo.castillo;

import java.util.HashSet;
import java.util.Set;
import moonlight.cielo.Sonidos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * El Moon King se hunde en su sombra y sale en otro lado, con uno de dos ataques al azar:
 * hundirse → oculto (elige y busca dónde) → emerger → rayo lunar o emboscada → recuperarse.
 * El estado vive en `MoonKing.accion()`, que también ve el juego de cada persona; aquí solo corre el servidor.
 */
final class PasoSombra {
    /** Con cuánta anticipación se mueve estando oculto, para que nadie lo vea deslizarse. */
    private static final int COLOCARSE = 6;
    /** En los últimos ticks del aviso ya no sigue a nadie: ese es el margen para esquivar. */
    private static final int FIJA_RAYO = 5;
    private static final int FIJA_TAJO = 3;
    private static final int FILO = 3;
    private static final double ALCANCE_RAYO = 40;

    private final MoonKing rey;
    private final Set<ServerPlayer> golpeados = new HashSet<>();
    private ServerPlayer presa;
    private Boolean pedido;
    private boolean lejos;
    private int reloj;
    private int filo;
    private Vec3 rumbo = Vec3.ZERO;
    private Vec3 mira = Vec3.ZERO;
    private Vec3 fin = Vec3.ZERO;

    PasoSombra(MoonKing rey) {
        this.rey = rey;
    }

    /** `cual`: true para el rayo, false para la emboscada, null para que lo decida el azar. */
    void empezar(ServerPlayer aQuien, Boolean cual) {
        presa = aQuien;
        pedido = cual;
        filo = 0;
        rey.clearFire();
        pasar(MoonKing.HUNDIRSE);
        rey.playSound(Sonidos.SOMBRA.get(), 3, 0.5F);
    }

    private void pasar(int que) {
        rey.accion(que);
        reloj = MoonKing.PREPARA[que];
        golpeados.clear();
    }

    void tick(ServerLevel mundo) {
        rey.getNavigation().stop();
        rey.setDeltaMovement(0, Math.min(0, rey.getDeltaMovement().y), 0);
        if (presa == null || !presa.isAlive() || presa.isSpectator() || presa.level() != mundo || presa.distanceTo(rey) > 64) presa = rey.presa();
        reloj--;
        switch (rey.accion()) {
            case MoonKing.HUNDIRSE -> {
                humo(mundo);
                if (reloj <= 0) {
                    lejos = pedido != null ? pedido : rey.getRandom().nextBoolean();
                    pasar(MoonKing.OCULTO);
                }
            }
            case MoonKing.OCULTO -> {
                if (reloj == COLOCARSE) colocar(mundo);
                if (reloj <= 0) {
                    pasar(MoonKing.EMERGER);
                    if (!lejos) rey.playSound(Sonidos.DESENVAINAR.get(), 2F, 1.35F);
                    rey.playSound(SoundEvents.ENDERMAN_TELEPORT, 2, 0.5F);
                }
            }
            case MoonKing.EMERGER -> {
                humo(mundo);
                encarar();
                if (!lejos && reloj % 2 == 0) mostrarFilo(mundo);
                if (reloj <= 0) {
                    pasar(lejos ? MoonKing.LUNA : MoonKing.EMBOSCADA);
                    rey.playSound(lejos ? SoundEvents.BEACON_ACTIVATE : SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 2.5F, lejos ? 1.8F : 0.6F);
                }
            }
            case MoonKing.LUNA -> cargar(mundo);
            case MoonKing.DISPARO -> {
                quemar(mundo);
                if (reloj <= 0) pasar(MoonKing.RECUPERA);
            }
            case MoonKing.EMBOSCADA -> {
                if (reloj > FIJA_TAJO) encarar();
                mostrarFilo(mundo);
                if (reloj <= 0) {
                    pasar(MoonKing.RECUPERA);
                    filo = FILO;
                    rey.swing(InteractionHand.MAIN_HAND);
                    rey.playSound(Sonidos.TAJO.get(), 2.5F, 1.2F);
                }
            }
            default -> {
                if (filo > 0) cortar(mundo);
                if (reloj <= 0) rey.descansar();
            }
        }
        if (rumbo.lengthSqr() > 0) rey.girar(rumbo);
    }

    private void humo(ServerLevel mundo) {
        mundo.sendParticles(ParticleTypes.SQUID_INK, rey.getX(), rey.getY() + 0.1, rey.getZ(), 5, 0.6, 0.05, 0.6, 0.02);
        mundo.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, rey.getX(), rey.getY() + 0.1, rey.getZ(), 3, 0.8, 0.05, 0.8, 0.02);
    }

    private void encarar() {
        if (presa == null) return;
        var hacia = presa.position().subtract(rey.position()).multiply(1, 0, 1);
        if (hacia.lengthSqr() > 0.01) rumbo = hacia.normalize();
    }

    // ------------------------------------------------------------- dónde sale

    private void colocar(ServerLevel mundo) {
        if (presa == null) return;
        var donde = lejos ? aDistancia(mundo) : alLado(mundo);
        if (donde == null) {
            // Si ese no cabe, prueba el otro; si ninguno cabe, sale donde mismo.
            donde = lejos ? alLado(mundo) : aDistancia(mundo);
            lejos = donde == null ? presa.distanceTo(rey) > 5 : !lejos;
        }
        if (donde != null) rey.teleportTo(donde.x, donde.y, donde.z);
        encarar();
    }

    /** Detrás de su presa, o al costado si atrás hay un muro. */
    private Vec3 alLado(ServerLevel mundo) {
        int mano = rey.getRandom().nextBoolean() ? 1 : -1;
        for (int giro : new int[] {0, 35 * mano, -35 * mano, 70 * mano, -70 * mano, 100 * mano, -100 * mano}) {
            var atras = Vec3.directionFromRotation(0, presa.getYRot() + 180 + giro);
            for (double cuanto : new double[] {2.4, 1.8}) {
                var donde = suelo(mundo, presa.position().add(atras.scale(cuanto)), 1.5, 3);
                if (donde != null && despejado(mundo, donde.add(0, 1.6, 0), presa.getEyePosition())) return donde;
            }
        }
        return null;
    }

    private Vec3 aDistancia(ServerLevel mundo) {
        for (int intento = 0; intento < 40; intento++) {
            var hacia = Vec3.directionFromRotation(0, rey.getRandom().nextFloat() * 360);
            var donde = suelo(mundo, presa.position().add(hacia.scale(9 + rey.getRandom().nextDouble() * 9)), 4, 14);
            if (donde == null) continue;
            var luna = donde.add(0, MoonKing.ALTO_LUNA, 0);
            if (despejado(mundo, donde.add(0, 1, 0), luna.add(0, 0.8, 0)) && despejado(mundo, luna, presa.getBoundingBox().getCenter())) return donde;
        }
        return null;
    }

    /** El primer piso, bajando desde un poco más arriba, donde el rey cabe parado. */
    Vec3 suelo(ServerLevel mundo, Vec3 cerca, double sube, double baja) {
        if (!mundo.isLoaded(BlockPos.containing(cerca)) || !rey.enSuCastillo(cerca)) return null;
        double arriba = Math.floor((cerca.y + sube) * 2) / 2;
        for (double y = arriba; y >= cerca.y - baja; y -= 0.5) {
            var cuerpo = rey.getDimensions(Pose.STANDING).makeBoundingBox(cerca.x, y, cerca.z);
            // Un poco de aire a los lados, para que no salga pegado a una pared.
            var libre = new AABB(cuerpo.minX - 0.05, y + 0.01, cuerpo.minZ - 0.05, cuerpo.maxX + 0.05, cuerpo.maxY, cuerpo.maxZ + 0.05);
            var pies = new AABB(cerca.x - 0.3, y - 0.5, cerca.z - 0.3, cerca.x + 0.3, y - 0.01, cerca.z + 0.3);
            if (mundo.noCollision(rey, libre) && !mundo.noCollision(rey, pies)) return new Vec3(cerca.x, y, cerca.z);
        }
        return null;
    }

    private boolean despejado(ServerLevel mundo, Vec3 desde, Vec3 hasta) {
        return mundo.clip(new ClipContext(desde, hasta, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, rey)).getType() == HitResult.Type.MISS;
    }

    // ------------------------------------------------------------- el rayo lunar

    private Vec3 luna() {
        return rey.position().add(0, MoonKing.ALTO_LUNA, 0);
    }

    private void cargar(ServerLevel mundo) {
        var luna = luna();
        if (reloj > FIJA_RAYO && presa != null) {
            encarar();
            mira = presa.getBoundingBox().getCenter().subtract(luna).normalize();
        }
        mundo.sendParticles(ParticleTypes.ENCHANT, luna.x, luna.y + 0.5, luna.z, 12, 0.6, 0.6, 0.6, 0.6);
        if (reloj > 0) return;
        if (mira.lengthSqr() == 0) mira = rumbo;
        var choque = mundo.clip(new ClipContext(luna, luna.add(mira.scale(ALCANCE_RAYO)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, rey));
        fin = choque.getLocation();
        rey.apuntarRayo(fin.subtract(rey.position()));
        pasar(MoonKing.DISPARO);
        rey.playSound(Sonidos.RAYO.get(), 3.5F, 1.3F);
    }

    /** Mientras dura el rayo, toca una vez a quien esté en el camino. Los pilares lo tapan. */
    private void quemar(ServerLevel mundo) {
        var luna = luna();
        mundo.sendParticles(ParticleTypes.END_ROD, fin.x, fin.y, fin.z, 6, 0.15, 0.15, 0.15, 0.12);
        for (var persona : rey.cerca(64)) {
            var cuerpo = persona.getBoundingBox().inflate(0.35);
            if (golpeados.contains(persona) || !cuerpo.contains(fin) && cuerpo.clip(luna, fin).isEmpty()) continue;
            golpeados.add(persona);
            persona.hurt(rey.damageSources().indirectMagic(rey, rey), 12);
        }
    }

    // ------------------------------------------------------------- la emboscada

    private void mostrarFilo(ServerLevel mundo) {
        for (int i = -4; i <= 4; i++) {
            var punto = rey.position().add(rumbo.yRot(i * 0.2898F).scale(3.8));
            mundo.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, punto.x, punto.y + 0.18, punto.z, 1, 0, 0, 0, 0);
        }
    }

    /** El filo solo existe estos ticks, y solo hacia adelante. */
    private void cortar(ServerLevel mundo) {
        filo--;
        rey.setDeltaMovement(rumbo.x * 0.75, Math.min(0, rey.getDeltaMovement().y), rumbo.z * 0.75);
        rey.hasImpulse = true;
        for (int giro = -60; giro <= 60; giro += 30) {
            var hacia = rumbo.yRot((float) Math.toRadians(giro)).scale(2.6);
            mundo.sendParticles(giro % 60 == 0 ? ParticleTypes.SWEEP_ATTACK : ParticleTypes.SOUL_FIRE_FLAME,
                rey.getX() + hacia.x, rey.getY() + 1.3, rey.getZ() + hacia.z, 1, 0.05, 0.1, 0.05, 0.01);
        }
        for (var persona : rey.cerca(64)) {
            var hacia = persona.position().subtract(rey.position());
            double largo = hacia.horizontalDistance();
            if (golpeados.contains(persona) || !rey.hasLineOfSight(persona) || largo > 3.8 || Math.abs(hacia.y) > 2.5) continue;
            if (largo > 0.8 && hacia.multiply(1, 0, 1).normalize().dot(rumbo) < 0.4) continue;
            golpeados.add(persona);
            if (persona.hurt(rey.damageSources().mobAttack(rey), 13)) {
                persona.push(rumbo.x * 0.8, 0.3, rumbo.z * 0.8);
                persona.hurtMarked = true;
            }
        }
    }
}
