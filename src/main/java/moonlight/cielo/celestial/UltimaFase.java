package moonlight.cielo.celestial;

import com.mojang.logging.LogUtils;
import moonlight.cielo.celestial.UltimaEscena.Acto;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.JuicioDeLuz;
import moonlight.cielo.logica.celestial.UltimaOrden;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * La fase IV: el eclipse, el regreso de Vaelkor, los cuatro sellos, la vuelta a la barrera y la supernova. Lo que decide es del servidor.
 * Solo existe donde hay obeliscos. Si la barrera falla, la luz hiere a todos y se intenta de nuevo con los sellos que falten; si resiste,
 * Aelyra queda agotada y alguien tiene que terminar el duelo. Nada de esto gana la pelea por sí solo.
 */
final class UltimaFase {
    private final Aelyra ella;
    private final Encuentro encuentro;
    private final ServerLevel mundo;
    private ReyEspectral rey;
    private final ServerBossEvent objetivo;
    /** Lo que esta supernova decidió para cada persona. */
    private JuicioDeLuz juicio = new JuicioDeLuz();
    /** Cuántos tajos lleva en el cierre. Negativo si todavía no empieza. */
    private int tajos = -1;
    private Vec3 sale;
    private float miraba;
    private boolean termino;
    private int intentos;

    private UltimaFase(Aelyra ella, ReyEspectral rey) {
        this.ella = ella;
        this.rey = rey;
        encuentro = ella.encuentro;
        mundo = (ServerLevel) ella.level();
        objetivo = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
        rey.fase = this;
    }

    /** Empieza el eclipse. Nulo si no se pudo, y entonces la fase IV sigue como las demás. */
    static UltimaFase empezar(Aelyra ella) {
        var rey = ReyEspectral.traer((ServerLevel) ella.level(), ella.encuentro.centro, Acto.ECLIPSE, ella.encuentro.portador());
        if (rey == null) return null;
        var nueva = new UltimaFase(ella, rey);
        nueva.apagar();
        nueva.sale = ella.position();
        ella.encuentro.dialogo.ultima = true;
        ella.pasa(Accion.ARISE);
        Escena.eclipseEmpieza(ella);
        nueva.encuentro.avisar("aelyra_eclipse");
        return nueva;
    }

    boolean termino() {
        return termino;
    }

    /** Si ya resistieron la supernova: desde aquí se la puede vencer. */
    boolean resistieron() {
        return rey.escena().acto().ordinal() >= Acto.AGOTADA.ordinal();
    }

    int intentos() {
        return intentos;
    }

    private long ahora() {
        return mundo.getGameTime();
    }

    private void pasa(Acto acto, long limite, long teje) {
        rey.escena(rey.escena().pasa(acto, ahora(), limite, teje));
    }

    /** Cada tick mientras ella está en la fase IV. */
    void avanzar() {
        // Si algo lo borró, vuelve tal como estaba: sin él nadie vería la barrera.
        if (rey.isRemoved()) {
            var otro = ReyEspectral.traer(mundo, encuentro.centro, Acto.ECLIPSE, null);
            if (otro == null) return;
            otro.escena(rey.escena());
            otro.fase = this;
            rey = otro;
        }
        var accion = ella.estado().accion();
        int t = (int) (ahora() - ella.estado().inicio());
        Escena.cierre(ella, t);
        switch (accion) {
            case ARISE -> eclipse(t);
            case SELLOS -> sellos();
            case SUPERNOVA -> supernova(t);
            case RECONOCIMIENTO -> {
                if (t >= Accion.RECONOCIMIENTO.dura()) levantarse();
            }
            case AGOTADA -> {}
            default -> {
                if (tajos >= 0) cierre(accion, t);
                // Un ataque pedido con un comando: al terminar se retoma donde iba.
                else if (t > accion.dura()) retomar();
            }
        }
        mostrar();
    }

    private void retomar() {
        ella.setPos(encuentro.centro.x, encuentro.centro.y, encuentro.centro.z + UltimaOrden.ELLA);
        switch (rey.escena().acto()) {
            case ECLIPSE, SELLOS, VUELVE, SUPERNOVA -> abrirSellos();
            default -> ella.pasa(Accion.AGOTADA);
        }
    }

    // ------------------------------------------------------------- el cierre

    private boolean seRinde() {
        return tajos >= UltimaOrden.TAJOS || ella.getHealth() <= ella.getMaxHealth() * UltimaOrden.SE_RINDE;
    }

    /** Intenta un tajo más, o baja los brazos. No cambia su vida ni impide que alguien la venza en cualquier momento. */
    private void levantarse() {
        tajos = Math.max(0, tajos);
        if (seRinde()) rendirse();
        else if (ella.tajoDebil(tajos + 1)) tajos++;
    }

    private void cierre(Accion accion, int t) {
        if (ella.getHealth() <= ella.getMaxHealth() * UltimaOrden.SE_RINDE) rendirse();
        else if (accion == Accion.TAJO_CRECIENTE) {
            if (t <= accion.dura()) return;
            if (seRinde()) rendirse();
            else ella.pausa();
        } else if (t >= UltimaOrden.PAUSA) levantarse();
    }

    private void rendirse() {
        Escena.interrumpe(ella, ella.estado().accion());
        tajos = -1;
        ella.pasa(Accion.AGOTADA);
        encuentro.avisar("aelyra_agotada");
    }

    // ------------------------------------------------------------- el eclipse

    private void eclipse(int t) {
        // Se aparta hacia el norte sin apuro: ahí queda hasta el final.
        double k = Mth.clamp(t / 60.0, 0, 1);
        k = k * k * (3 - 2 * k);
        var c = encuentro.centro;
        ella.setPos(Mth.lerp(k, sale.x, c.x), Mth.lerp(k, sale.y, c.y), Mth.lerp(k, sale.z, c.z + UltimaOrden.ELLA));
        Escena.eclipse(mundo, ella, rey, t);
        // Ya se apagaron las otras quince.
        if (t == UltimaOrden.apaga(UltimaOrden.APAGADAS - 1) + 10) for (var quien : encuentro.presentes()) Logros.dar(quien, Logros.UNA_LUZ);
        if (t == UltimaOrden.GRITO) for (var quien : encuentro.presentes()) Escena.letrero(quien, "arise", ChatFormatting.LIGHT_PURPLE);
        if (t >= Accion.ARISE.dura()) abrirSellos();
    }

    // ------------------------------------------------------------- los sellos

    private void abrirSellos() {
        int rotos = rey.escena().rotos(), faltan = UltimaOrden.SELLOS - UltimaOrden.rotos(rotos);
        for (int n = 0; n < UltimaOrden.SELLOS; n++) Santuario.encender(mundo, n, !rey.escena().roto(n));
        intentos++;
        pasa(Acto.SELLOS, ahora() + UltimaOrden.plazo(encuentro.presentes().size(), faltan), 0);
        ella.pasa(Accion.SELLOS);
        for (var quien : encuentro.presentes()) Escena.letrero(quien, "sellos", ChatFormatting.AQUA);
        encuentro.avisar(intentos == 1 ? "aelyra_sellos" : "aelyra_sellos_otra");
        if (faltan == 0) volver();
    }

    private void sellos() {
        var escena = rey.escena();
        long queda = escena.limite() - ahora();
        if (escena.acto() == Acto.SELLOS && queda == UltimaOrden.APURA) encuentro.avisar("aelyra_sellos_apura");
        if (escena.acto() == Acto.VUELVE && queda == 60) encuentro.avisar("aelyra_barrera_cierra");
        if (queda > 0) return;
        if (!escena.barrera()) {
            LogUtils.getLogger().info("MoonLight, fase IV: intento {} sin barrera, {} sellos rotos, {} presentes", intentos, UltimaOrden.rotos(escena.rotos()), encuentro.presentes().size());
            for (var quien : encuentro.presentes()) Escena.letrero(quien, "sin_barrera", ChatFormatting.RED);
            encuentro.avisar("aelyra_sin_barrera");
        }
        juicio = new JuicioDeLuz();
        pasa(Acto.SUPERNOVA, 0, escena.teje());
        ella.pasa(Accion.SUPERNOVA);
    }

    private void volver() {
        pasa(Acto.VUELVE, ahora() + UltimaOrden.VUELVE, ahora());
        Escena.barreraTeje(rey);
        for (var quien : encuentro.presentes()) Escena.letrero(quien, "barrera", ChatFormatting.GOLD);
        encuentro.avisar("aelyra_barrera");
    }

    /** Alguien tocó ese obelisco. Verdadero si lo rompió: cada uno cuenta una sola vez, sean cuantas sean las manos y las caras. */
    boolean tocar(ServerPlayer quien, int cual) {
        var escena = rey.escena();
        if (termino || escena.acto() != Acto.SELLOS || ella.estado().accion() != Accion.SELLOS || escena.roto(cual) || !encuentro.presentes().contains(quien)) return false;
        rey.escena(escena.rompe(cual, ahora()));
        Santuario.encender(mundo, cual, false);
        int van = UltimaOrden.rotos(rey.escena().rotos());
        Escena.selloRoto(mundo, cual, van);
        encuentro.avisar("aelyra_sello_roto", van, UltimaOrden.SELLOS);
        if (van == UltimaOrden.SELLOS) {
            LogUtils.getLogger().info("MoonLight, fase IV: sellos rotos en el intento {}, sobraron {} de {} ticks, {} presentes",
                intentos, escena.limite() - ahora(), escena.limite() - escena.inicio(), encuentro.presentes().size());
            volver();
        }
        return true;
    }

    /** Qué obelisco es ese bloque, o -1. Solo cuentan sus cuatro caras. */
    private static int cual(BlockPos donde) {
        for (int n = 0; n < UltimaOrden.SELLOS; n++) if (Santuario.cara(n, donde)) return n;
        return -1;
    }

    /** Desde el bloque, al usarlo, y desde el golpe de abajo. */
    static boolean toca(Player quien, BlockPos donde) {
        if (!(quien instanceof ServerPlayer jugador) || quien.level().dimension() != Santuario.LLAVE || quien.isSpectator() || quien instanceof FakePlayer) return false;
        int cual = cual(donde);
        if (cual < 0) return false;
        var pelea = Encuentro.actual();
        var fase = pelea == null ? null : pelea.jefa().ultima;
        if (fase == null || !jugador.canInteractWithBlock(donde, 1)) return false;
        return fase.tocar(jugador, cual);
    }

    /** Pegarle también sirve: es lo primero que se le ocurre a quien está apurado. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void pega(PlayerInteractEvent.LeftClickBlock evento) {
        if (!evento.getLevel().isClientSide && evento.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) toca(evento.getEntity(), evento.getPos());
    }

    // ------------------------------------------------------------- la supernova

    private void supernova(int t) {
        boolean barrera = rey.escena().barrera();
        Escena.supernova(ella, rey, t, barrera);
        var c = encuentro.centro;
        for (var persona : encuentro.presentes()) {
            // Se la juzga una vez, con el tick que estaba viendo cuando la alcanzó la luz.
            if (!juicio.mira(persona.getUUID(), t - Aelyra.atraso(persona), persona.getX() - c.x, persona.getY() - c.y, persona.getZ() - c.z, barrera)) continue;
            float antes = persona.getHealth() + persona.getAbsorptionAmount();
            // Si justo venía de otro golpe Minecraft lo ignora: lo recibe apenas pueda, esté donde esté.
            if (persona.hurt(ella.resplandor(), UltimaOrden.DANO)) juicio.hirio(persona.getUUID(), antes - persona.getHealth() - persona.getAbsorptionAmount());
        }
        if (t < Accion.SUPERNOVA.dura()) return;
        LogUtils.getLogger().info("MoonLight, fase IV: supernova del intento {} {} barrera, {}", intentos, barrera ? "con" : "sin", juicio.resumen());
        if (!barrera) {
            abrirSellos();
            return;
        }
        pasa(Acto.AGOTADA, 0, rey.escena().teje());
        tajos = 0;
        ella.pasa(Accion.RECONOCIMIENTO);
        encuentro.avisar("aelyra_resistieron");
        for (var quien : encuentro.presentes()) Escena.letrero(quien, "agotada", ChatFormatting.GOLD);
    }

    // ------------------------------------------------------------- lo que se muestra

    /** Una segunda barra dice qué hay que hacer y cuánto queda: sirve aunque no se vea el cielo ni se oiga nada. */
    private void mostrar() {
        var escena = rey.escena();
        boolean va = escena.acto() == Acto.SELLOS || escena.acto() == Acto.VUELVE;
        if (!va) {
            objetivo.removeAllPlayers();
            return;
        }
        float queda = Math.max(0, escena.limite() - ahora()), total = Math.max(1, escena.limite() - escena.inicio());
        int segundos = Mth.ceil(queda / 20);
        objetivo.setName(escena.acto() == Acto.VUELVE ? Component.translatable("mensaje.moonlight_cielo.objetivo_barrera", segundos)
            : Component.translatable("mensaje.moonlight_cielo.objetivo_sellos", UltimaOrden.rotos(escena.rotos()), UltimaOrden.SELLOS, segundos));
        objetivo.setColor(escena.acto() == Acto.VUELVE ? BossEvent.BossBarColor.YELLOW : queda <= UltimaOrden.APURA ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);
        objetivo.setProgress(Mth.clamp(queda / total, 0, 1));
        var personas = encuentro.presentes();
        for (var persona : java.util.List.copyOf(objetivo.getPlayers())) if (!personas.contains(persona)) objetivo.removePlayer(persona);
        for (var persona : personas) objetivo.addPlayer(persona);
    }

    private void apagar() {
        for (int n = 0; n < UltimaOrden.SELLOS; n++) if (Santuario.encendido(mundo, n)) Santuario.encender(mundo, n, false);
    }

    /** Para probar: salta a ese momento. */
    void saltar(Accion a) {
        ella.setPos(encuentro.centro.x, encuentro.centro.y, encuentro.centro.z + UltimaOrden.ELLA);
        var escena = rey.escena();
        // Como si el eclipse ya hubiera pasado.
        long eclipse = Math.min(escena.eclipse(), ahora() - Accion.ARISE.dura());
        boolean nada = a == Accion.SELLOS;
        rey.escena(new UltimaEscena(Acto.SELLOS, ahora(), eclipse, nada ? 0 : UltimaOrden.TODOS, UltimaEscena.NUEVA.cuando(), 0, nada ? 0 : ahora() - UltimaOrden.TEJE, escena.portador()));
        apagar();
        juicio = new JuicioDeLuz();
        tajos = -1;
        switch (a) {
            case SELLOS -> {
                intentos = 0;
                abrirSellos();
            }
            case SUPERNOVA -> {
                pasa(Acto.SUPERNOVA, 0, rey.escena().teje());
                ella.pasa(Accion.SUPERNOVA);
            }
            case RECONOCIMIENTO -> {
                pasa(Acto.AGOTADA, 0, rey.escena().teje());
                tajos = 0;
                ella.pasa(Accion.RECONOCIMIENTO);
            }
            default -> {
                pasa(Acto.AGOTADA, 0, rey.escena().teje());
                ella.pasa(Accion.AGOTADA);
            }
        }
    }

    // ------------------------------------------------------------- el final

    /** Ella cae. Solo hay desenlace si fue después de la supernova: una orden de administrador la termina sin más. */
    void cae() {
        objetivo.removeAllPlayers();
        sale = ella.position();
        miraba = Mth.wrapDegrees(ella.getYRot());
        if (resistieron()) pasa(Acto.CAIDA, 0, rey.escena().teje());
    }

    /** Mientras cae se acerca a él, para que las manos se encuentren donde dice la animación. */
    void cayendo(int t) {
        if (!resistieron()) return;
        double k = Mth.clamp((t - 4) / (Accion.CAIDA.dura() - 8.0), 0, 1);
        ella.setPos(sale.lerp(ReyEspectral.junto(encuentro.centro), k * k * (3 - 2 * k)));
        // El último tajo pudo dejarla mirando a otro lado: termina de frente a él.
        ella.gira(Mth.rotLerp((float) (k * k * (3 - 2 * k)), miraba, 0));
        Escena.cierre(ella, t);
        if (t == UltimaOrden.RODILLAS) Escena.rodillas(ella);
    }

    /**
     * Se acabó la pelea. Con victoria el rey se queda a mostrar el desenlace, y ya no depende de ella. Devuelve si lo hay.
     */
    boolean cerrar(boolean gano) {
        boolean sigue = gano && resistieron() && !termino && !rey.isRemoved();
        termino = true;
        objetivo.removeAllPlayers();
        apagar();
        rey.fase = null;
        if (sigue) {
            rey.elegirPortador();
            pasa(Acto.PROMESA, 0, rey.escena().teje());
        }
        else rey.discard();
        return sigue;
    }
}
