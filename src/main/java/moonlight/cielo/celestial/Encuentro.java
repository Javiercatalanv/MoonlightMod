package moonlight.cielo.celestial;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import moonlight.cielo.Opciones;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Tajo;
import moonlight.cielo.mar.Mar;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Una pelea con Aelyra, de principio a fin. Lo mueve el servidor y no la criatura: así se da cuenta de que no queda
 * nadie aunque la dimensión entera haya dejado de avanzar. Hay una sola a la vez, y no sobrevive a un reinicio.
 */
public final class Encuentro {
    private static final double RADIO = 40;
    /** Cuánto espera sin nadie antes de darla por perdida. */
    private static final int SOLOS = 200;
    /** Cuánto se quedan en la arena después de vencerla. */
    private static final int CELEBRAN = 200;
    private static Encuentro actual;

    private final ServerLevel mundo;
    final Vec3 centro;
    private final Aelyra jefa;
    private final ServerBossEvent barra;
    private final Set<UUID> participantes = new LinkedHashSet<>();
    private int solos;
    /** Nula cuando la pelea es en cualquier parte. */
    private ArenaTemporal arena;
    /** De dónde vino la primera persona: ahí aparece lo que quede botado. */
    private Regreso salida;
    private int vencida = -1;

    private Encuentro(ServerLevel mundo, Vec3 centro, Aelyra jefa) {
        this.mundo = mundo;
        this.centro = centro;
        this.jefa = jefa;
        barra = new ServerBossEvent(jefa.getDisplayName(), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.NOTCHED_20);
    }

    /** La pelea de ahora, o nada. */
    public static Encuentro actual() {
        return actual;
    }

    /** Aparece ahí, mirando a quien tenga más cerca. Nada si ya hay una pelea, si no cabe o si el mundo está en pacífico. */
    public static Encuentro empezar(ServerLevel mundo, Vec3 donde) {
        if (actual != null || mundo.getDifficulty() == Difficulty.PEACEFUL) return null;
        var jefa = Celestial.AELYRA.get().create(mundo);
        if (jefa == null) return null;
        jefa.moveTo(donde.x, donde.y, donde.z, 0, 0);
        if (!mundo.noCollision(jefa)) return null;
        var encuentro = new Encuentro(mundo, donde, jefa);
        var cerca = encuentro.masCerca(donde);
        if (cerca != null) jefa.setYRot((float) Tajo.rumbo(cerca.getX() - donde.x, cerca.getZ() - donde.z));
        jefa.yBodyRot = jefa.yHeadRot = jefa.getYRot();
        jefa.vida(Opciones.AELYRA_VIDA.get() + Opciones.AELYRA_POR_PERSONA.get() * Math.max(0, encuentro.presentes().size() - 1));
        jefa.encuentro = encuentro;
        if (!mundo.addFreshEntity(jefa)) return null;
        mundo.sendParticles(ParticleTypes.END_ROD, donde.x, donde.y + 2.2, donde.z, 200, 0.6, 1.4, 0.6, 0.2);
        return actual = encuentro;
    }

    /** Arma la arena, lleva a todos y empieza. Nada si ya hay una pelea o si ese lugar está ocupado. */
    public static Encuentro enArena(ServerLevel mundo, BlockPos centro, Collection<ServerPlayer> personas) {
        if (actual != null || personas.isEmpty() || mundo.getDifficulty() == Difficulty.PEACEFUL) return null;
        var arena = ArenaTemporal.armar(mundo, centro);
        if (arena == null) return null;
        Regreso salida = null;
        int n = 0;
        for (var persona : personas) {
            var regreso = Regreso.de(persona);
            if (salida == null) salida = regreso;
            persona.setData(Celestial.REGRESO, regreso);
            persona.stopRiding();
            var llega = arena.llegada(n++);
            persona.teleportTo(mundo, llega.x, llega.y, llega.z, (float) Tajo.rumbo(arena.medio().x - llega.x, arena.medio().z - llega.z), 0);
            persona.resetFallDistance();
        }
        var encuentro = empezar(mundo, arena.medio());
        if (encuentro == null) {
            personas.forEach(Encuentro::devolver);
            arena.borrar(salida);
            return null;
        }
        encuentro.arena = arena;
        encuentro.salida = salida;
        return encuentro;
    }

    private static void devolver(ServerPlayer quien) {
        if (!quien.hasData(Celestial.REGRESO) || !quien.isAlive()) return;
        quien.getData(Celestial.REGRESO).devolver(quien);
        quien.removeData(Celestial.REGRESO);
    }

    /** Delante de esa persona, donde haya piso y quepa. Nulo si no hay dónde. */
    static Vec3 lugar(ServerPlayer quien) {
        var frente = Vec3.directionFromRotation(0, quien.getYRot());
        for (double lejos = 9; lejos >= 5; lejos -= 1) {
            var hacia = quien.position().add(frente.scale(lejos));
            for (int n = 0; n <= 12; n++) {
                // 0, 1, -1, 2, -2…: el piso más parecido al suyo.
                int alto = n % 2 == 0 ? -n / 2 : (n + 1) / 2;
                var piso = BlockPos.containing(hacia).above(alto);
                var forma = quien.level().getBlockState(piso.below()).getCollisionShape(quien.level(), piso.below());
                if (forma.isEmpty()) continue;
                var donde = new Vec3(hacia.x, piso.getY() - 1 + forma.max(net.minecraft.core.Direction.Axis.Y), hacia.z);
                if (quien.level().noCollision(Celestial.AELYRA.get().getDimensions().makeBoundingBox(donde).deflate(0.01))) return donde;
            }
        }
        return null;
    }

    public Aelyra jefa() {
        return jefa;
    }

    /** Quienes están peleando: vivos, cerca y sin ser espectadores. */
    public List<ServerPlayer> presentes() {
        return mundo.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.position().closerThan(centro, RADIO));
    }

    ServerPlayer masCerca(Vec3 de) {
        ServerPlayer mejor = null;
        for (var persona : presentes()) {
            if (mejor == null || persona.distanceToSqr(de) < mejor.distanceToSqr(de)) mejor = persona;
        }
        return mejor;
    }

    void participa(ServerPlayer quien) {
        participantes.add(quien.getUUID());
    }

    public Set<UUID> participantes() {
        return Set.copyOf(participantes);
    }

    void avisar(String clave) {
        for (var persona : presentes()) {
            persona.displayClientMessage(Component.translatable("mensaje.moonlight_cielo." + clave).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        }
    }

    public void atacar(Accion accion) {
        if (jefa.isAlive()) jefa.atacar(accion);
    }

    public void fase(int cual) {
        if (jefa.isAlive()) jefa.fase(cual);
    }

    public void vida(float cuanta) {
        jefa.vida(cuanta);
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post evento) {
        if (actual != null) actual.avanzar();
        if (evento.getServer().getTickCount() % 10 != 0) return;
        // Quien se desconectó y volvió cuando la pelea ya no estaba, o el servidor se cerró con gente adentro.
        for (var persona : List.copyOf(evento.getServer().getPlayerList().getPlayers())) {
            if (!persona.hasData(Celestial.REGRESO) || !persona.isAlive()) continue;
            boolean sigue = actual != null && actual.arena != null && actual.arena.cerca(persona);
            if (sigue) continue;
            // Si ya se fue por su cuenta a otro lado, se deja donde está.
            if (persona.level().dimension() == Mar.LLAVE && persona.position().closerThan(Vec3.atCenterOf(ArenaTemporal.LUGAR), 250)) devolver(persona);
            else persona.removeData(Celestial.REGRESO);
        }
    }

    /** En la arena no aparece nada más. */
    @SubscribeEvent
    static void aparece(MobSpawnEvent.PositionCheck evento) {
        if (actual == null || actual.arena == null || !actual.arena.es(evento.getLevel().getLevel())) return;
        if (actual.arena.contiene(new Vec3(evento.getX(), evento.getY(), evento.getZ()))) evento.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
    }

    @SubscribeEvent
    static void cerro(ServerStoppedEvent evento) {
        actual = null;
    }

    private void avanzar() {
        if (arena != null) {
            presentes().forEach(arena::contener);
            if (mundo.getServer().getTickCount() % 100 == 0) arena.cuidarObjetos();
        }
        if (vencida >= 0) {
            if (--vencida < 0) limpiar();
            return;
        }
        if (jefa.isRemoved()) {
            boolean gano = jefa.isDeadOrDying();
            avisar(gano ? "aelyra_vencida" : "aelyra_se_va");
            barra.removeAllPlayers();
            if (gano && arena != null) vencida = CELEBRAN;
            else limpiar();
            return;
        }
        var personas = presentes();
        solos = personas.isEmpty() ? solos + 1 : 0;
        if (mundo.getDifficulty() == Difficulty.PEACEFUL || solos > SOLOS) {
            terminar();
            return;
        }
        barra.setProgress(Mth.clamp(jefa.getHealth() / jefa.getMaxHealth(), 0, 1));
        // Por diferencia: así no queda la barra a quien se fue, murió o se desconectó.
        for (var persona : List.copyOf(barra.getPlayers())) if (!personas.contains(persona)) barra.removePlayer(persona);
        var con = new HashSet<>(barra.getPlayers());
        for (var persona : personas) if (!con.contains(persona)) barra.addPlayer(persona);
    }

    /** La corta sin que nadie gane. Se puede llamar más de una vez. */
    public void terminar() {
        if (actual != this) return;
        avisar("aelyra_se_va");
        limpiar();
    }

    private void limpiar() {
        barra.removeAllPlayers();
        if (!jefa.isRemoved()) jefa.discard();
        actual = null;
        if (arena == null) return;
        for (var persona : List.copyOf(mundo.players())) if (arena.cerca(persona)) devolver(persona);
        // Quien haya llegado de otra forma no puede quedarse sin piso.
        boolean alguien = mundo.players().stream().anyMatch(p -> p.isAlive() && arena.cerca(p) && arena.contiene(p.position()));
        if (!alguien) arena.borrar(salida);
    }
}
