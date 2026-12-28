package moonlight.cielo.mar;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import moonlight.cielo.Sonidos;
import moonlight.cielo.criatura.Criaturas;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que solo hacen el sol y la luna, aparte de los ataques del Eclipse.
 * Sol: forma seis esquirlas de luz, tres por lado, y las tira de a dos, una de cada lado.
 * Luna: apunta un rayo con una línea fina y dispara donde quedó mirando. Los muros lo tapan.
 */
public final class AtaqueAstro {
    public static final int ESQUIRLAS = 6;
    /** Dónde van las esquirlas, contado desde el centro del sol, en bloques. */
    public static final double ENTRE_FILAS = 1.6;
    private static final double[] AL_LADO = {2.9, 3.5, 2.9};
    public static final int CARGA = 1, DISPARA = 2;
    public static final int DURA_CARGA = 28, DURA_RAYO = 10;
    public static final int FORMA_ESQUIRLAS = 28, ENTRE_PARES = 13;
    private static final int DESCANSO = 120;
    /** En los últimos ticks ya no sigue a nadie: ese es el margen para esquivar. */
    public static final int FIJA = 8;
    private static final double ALCANCE = 44, VUELO = 0.95;

    private final Eclipse astro;
    private final Set<ServerPlayer> golpeados = new HashSet<>();
    private int reloj = -1;
    private ServerPlayer presa;
    private Vec3 fin = Vec3.ZERO;

    AtaqueAstro(Eclipse astro) {
        this.astro = astro;
    }

    /** Cuánto se aparta del centro cada fila: forman un arco. */
    public static double alLado(int fila) {
        return AL_LADO[fila];
    }

    /** La luna parte después, para que no ataquen siempre a la vez. */
    private int inicio() {
        return astro.forma() == Eclipse.LUNA ? 125 : 45;
    }

    /** Lo que estuviera preparando se pierde. */
    void cortar() {
        astro.ataque(0);
        reloj = inicio();
    }

    void tick(ServerLevel mundo, List<ServerPlayer> personas) {
        if (presa == null || !personas.contains(presa)) presa = alguien(personas);
        if (astro.ataque() == 0 && presa == null) return;
        reloj--;
        if (astro.forma() == Eclipse.SOL) sol(mundo, personas);
        else if (astro.forma() == Eclipse.LUNA) luna(mundo, personas);
    }

    private ServerPlayer alguien(List<ServerPlayer> personas) {
        return personas.isEmpty() ? null : personas.get(astro.getRandom().nextInt(personas.size()));
    }

    // ------------------------------------------------------------- el sol

    private void sol(ServerLevel mundo, List<ServerPlayer> personas) {
        if (reloj > 0) return;
        int quedan = astro.ataque();
        if (quedan == 0) {
            astro.ataque(ESQUIRLAS);
            reloj = FORMA_ESQUIRLAS;
            astro.playSound(Sonidos.SOL_CARGA.get(), 3, 1F);
            return;
        }
        // Cada par puede ir a una persona distinta.
        presa = alguien(personas);
        if (presa == null) {
            cortar();
            return;
        }
        int fila = (ESQUIRLAS - quedan) / 2;
        for (int lado = -1; lado <= 1; lado += 2) tirar(mundo, lugar(fila, lado));
        astro.playSound(Sonidos.SOL_DISPARO.get(), 3, 1F);
        astro.ataque(quedan - 2);
        reloj = quedan > 2 ? ENTRE_PARES : DESCANSO;
    }

    private Vec3 lugar(int fila, int lado) {
        var derecha = Vec3.directionFromRotation(0, astro.yBodyRot + 90);
        return astro.centro().add(derecha.scale(lado * alLado(fila))).add(0, (1 - fila) * ENTRE_FILAS, 0);
    }

    private void tirar(ServerLevel mundo, Vec3 desde) {
        var esquirla = Criaturas.ESQUIRLA.get().create(mundo);
        if (esquirla == null) return;
        var hacia = presa.getBoundingBox().getCenter().subtract(desde);
        esquirla.setOwner(astro);
        esquirla.moveTo(desde.x, desde.y - esquirla.getBbHeight() / 2, desde.z);
        esquirla.shoot(hacia.x, hacia.y, hacia.z, (float) VUELO, 0);
        mundo.addFreshEntity(esquirla);
        mundo.sendParticles(ParticleTypes.FLAME, desde.x, desde.y, desde.z, 8, 0.16, 0.16, 0.16, 0.10);
        mundo.sendParticles(ParticleTypes.END_ROD, desde.x, desde.y, desde.z, 3, 0.12, 0.12, 0.12, 0.08);
    }

    // ------------------------------------------------------------- la luna

    private void luna(ServerLevel mundo, List<ServerPlayer> personas) {
        var desde = astro.centro();
        switch (astro.ataque()) {
            case CARGA -> {
                if (reloj == FIJA) astro.playSound(Sonidos.LUNA_FIJA.get(), 3, 1F);
                if (reloj > FIJA && presa != null) {
                    var mira = presa.getBoundingBox().getCenter().subtract(desde).normalize();
                    fin = mundo.clip(new ClipContext(desde, desde.add(mira.scale(ALCANCE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, astro)).getLocation();
                }
                astro.apuntar(fin.subtract(astro.position()));
                if (reloj > 0) return;
                golpeados.clear();
                astro.ataque(DISPARA);
                reloj = DURA_RAYO;
                astro.playSound(Sonidos.LUNA_HAZ.get(), 3.5F, 1F);
            }
            case DISPARA -> {
                // Se sigue moviendo mientras dispara: el rayo sale de donde esté y cae siempre en el mismo punto.
                astro.apuntar(fin.subtract(astro.position()));
                mundo.sendParticles(ParticleTypes.END_ROD, fin.x, fin.y, fin.z, 6, 0.15, 0.15, 0.15, 0.12);
                mundo.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, fin.x, fin.y, fin.z, 4, 0.18, 0.18, 0.18, 0.06);
                for (var persona : personas) {
                    var cuerpo = persona.getBoundingBox().inflate(0.35);
                    if (golpeados.contains(persona) || !cuerpo.contains(fin) && cuerpo.clip(desde, fin).isEmpty()) continue;
                    golpeados.add(persona);
                    persona.hurt(astro.damageSources().indirectMagic(astro, astro), 10);
                }
                if (reloj > 0) return;
                astro.ataque(0);
                reloj = DESCANSO;
            }
            default -> {
                if (reloj > 0) return;
                presa = alguien(personas);
                if (presa == null) return;
                fin = presa.position();
                astro.apuntar(fin.subtract(astro.position()));
                astro.ataque(CARGA);
                reloj = DURA_CARGA;
                astro.playSound(Sonidos.LUNA_CARGA.get(), 3, 1F);
            }
        }
    }
}
