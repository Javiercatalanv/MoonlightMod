package moonlight.prueba;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.celestial.CerrojoLunar;
import moonlight.cielo.cliente.celestial.Encierro;
import moonlight.cielo.logica.celestial.Accion;
import moonlight.cielo.logica.celestial.Astros;
import moonlight.cielo.logica.celestial.Juicio;
import moonlight.cielo.logica.celestial.Prision;
import moonlight.cielo.logica.celestial.Tajo;
import moonlight.cielo.logica.celestial.UltimaOrden;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** La persona de `RedServidor`: camina con las teclas de verdad según lo que ve en su pantalla, y anota lo que vio. */
@Mod(value = "moonlight_prueba", dist = Dist.CLIENT)
public final class RedCliente {
    private final Minecraft juego = Minecraft.getInstance();
    private final Map<Accion, Integer> van = new EnumMap<>(Accion.class);
    private int serie = -1;
    private double[] orilla, adentro;
    private double peor;
    private int cruzo;
    private final List<Integer> toques = new ArrayList<>();

    public RedCliente() {
        if (!"cliente".equals(System.getProperty("moonlight.red"))) return;
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.PlayLevelSoundEvent.AtPosition evento) -> {
            if (evento.getLevel().isClientSide && evento.getSound() != null && evento.getSound().value().getLocation().getPath().equals("ee_juramento"))
                System.out.println("RED cliente " + juego.player.getGameProfile().getName() + ": oye el juramento por " + evento.getSource());
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre evento) -> {
            if (Boolean.getBoolean("moonlight.red.dos")) tickDos();
            else tick();
        });
    }

    private void anda(LocalPlayer yo, double x, double z, double basta) {
        double dx = x - yo.getX(), dz = z - yo.getZ();
        boolean va = Math.hypot(dx, dz) > basta;
        juego.options.keyUp.setDown(va);
        if (va) yo.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
    }

    private void tick() {
        var yo = juego.player;
        if (yo == null || juego.level == null) return;
        if (juego.screen != null && !(juego.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen)) juego.setScreen(null);
        Aelyra ella = null;
        for (var cual : juego.level.entitiesForRendering()) if (cual instanceof Aelyra una) ella = una;
        if (ella == null) return;
        var accion = ella.accion();
        if (ella.estado().serie() != serie) {
            serie = ella.estado().serie();
            if (accion.ataca()) van.merge(accion, 1, Integer::sum);
            orilla = null;
            peor = 0;
            cruzo = -1;
            toques.clear();
        }
        int t = (int) ella.tiempo(0);
        var centro = ella.estado().origen();
        switch (accion) {
            case JUICIO -> juicio(yo, t, Juicio.cual(ella.estado().semilla()), yo.getX() - centro.x, yo.getZ() - centro.z, centro.x, centro.z, van.get(accion) == 1 ? 103 : 112);
            case PRISION -> prision(yo, t, van.get(accion));
            case ORBITAS -> {
                juego.options.keyUp.setDown(false);
                if (Astros.golpea(t, yo.getX() - centro.x, 0, yo.getZ() - centro.z, Astros.fase(ella.estado().semilla())) && (toques.isEmpty() || t >= toques.getLast() + Astros.RESPIRO)) toques.add(t);
                if (t == Astros.FIN + 1) System.out.println("RED cliente: en su pantalla la tocaron en " + toques);
            }
            case SELLOS -> {
                juego.options.keyUp.setDown(false);
                toca(yo, 0);
            }
            case SUPERNOVA -> {
                // La primera vez entra antes de que llegue la luz, y la segunda, recién cuando ya pasó.
                int vez = van.get(accion);
                double x = yo.getX() - 0.5, z = yo.getZ() - 0.5;
                if (vez > 2 || t < (vez == 1 ? 68 : 82)) juego.options.keyUp.setDown(false);
                else anda(yo, 0.5, 2.5, 0.3);
                if (cruzo < 0 && vez < 3 && t > 20 && UltimaOrden.protege(x, 0, z)) {
                    cruzo = t;
                    System.out.println("RED cliente: entró a la barrera en el tick " + t);
                }
                if (toques.isEmpty() && !UltimaOrden.protege(x, 0, z) && UltimaOrden.alcanza(t, x, z)) toques.add(t);
                if (t == 110) System.out.println("RED cliente: en su pantalla la luz la alcanzó en " + toques);
            }
            default -> juego.options.keyUp.setDown(false);
        }
    }

    /** Tres veces la mano sobre el sello: cuenta una. */
    private void toca(LocalPlayer yo, int lado) {
        if (toques.size() >= 3 || yo.tickCount % 3 != 0) return;
        toques.add(0);
        var p = moonlight.cielo.logica.celestial.PlanoSantuario.sellos(1).get(lado == 0 ? 1 : 3);
        var donde = moonlight.cielo.celestial.Santuario.CENTRO.offset(p[0], p[1], p[2]);
        juego.gameMode.useItemOn(yo, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
            net.minecraft.world.phys.Vec3.atCenterOf(donde), lado == 0 ? net.minecraft.core.Direction.WEST : net.minecraft.core.Direction.NORTH, donde, false));
    }

    private static moonlight.cielo.celestial.ReyEspectral rey(Minecraft juego) {
        for (var cual : juego.level.entitiesForRendering()) if (cual instanceof moonlight.cielo.celestial.ReyEspectral uno) return uno;
        return null;
    }

    // ------------------------------------------------------------- con dos personas

    private int seFue = -1, pego, trono = -1;
    private final Map<String, String> lucen = new java.util.HashMap<>();
    private net.minecraft.world.level.Level enCual;

    /** Anota cada vez que ve a alguien con alas o halo, o que deja de verlo así. */
    private void luce(LocalPlayer yo) {
        if (enCual != juego.level) lucen.clear();
        enCual = juego.level;
        // Quien se fue y vuelve se anota de nuevo.
        lucen.keySet().retainAll(juego.level.players().stream().map(quien -> quien.getGameProfile().getName()).toList());
        for (var quien : juego.level.players()) {
            var lleva = moonlight.cielo.celestial.Cosmeticos.de(quien);
            String ve = (lleva.alas().isEmpty() ? "" : "alas") + (lleva.halo().isEmpty() ? "" : "+halo"), nombre = quien.getGameProfile().getName();
            if (!ve.equals(lucen.put(nombre, ve)) && !ve.isEmpty()) System.out.println("RED cliente " + yo.getGameProfile().getName() + ": ve a " + nombre + " con " + ve);
        }
    }

    private final Map<String, Boolean> seisAlas = new java.util.HashMap<>();
    private int tecla, acabados, construidos, puestos;
    private boolean volvio;

    private void tickDos() {
        var yo = juego.player;
        if (yo == null || juego.level == null) {
            // Tres segundos afuera y vuelve a entrar, como cualquiera.
            if (seFue > 0 && --seFue == 0) {
                var servidor = new net.minecraft.client.multiplayer.ServerData("red", "127.0.0.1:25598", net.minecraft.client.multiplayer.ServerData.Type.OTHER);
                net.minecraft.client.gui.screens.ConnectScreen.startConnecting(new net.minecraft.client.gui.screens.TitleScreen(), juego,
                    net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(servidor.ip), servidor, false, null);
                volvio = true;
            }
            return;
        }
        if (juego.screen instanceof moonlight.cielo.cliente.LibroPantalla libro) System.out.println("RED cliente " + yo.getGameProfile().getName() + ": abre el libro, último pliego: " + libro.conUltimoPliego());
        if (juego.screen != null && !(juego.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen)) juego.setScreen(null);
        luce(yo);
        int va = (int) moonlight.cielo.cliente.dominio.DibujoTronos.despierta(moonlight.cielo.celestial.Santuario.TRONO);
        if (va >= 0 != trono >= 0) System.out.println("RED cliente " + yo.getGameProfile().getName() + ": " + (va >= 0 ? "el trono se enciende, en el tick " + va + (volvio ? ", al volver" : "") : "el trono terminó de encenderse"));
        // Llegar tarde a esto no es volver a la pelea, que se anota aparte.
        if (va >= 0) volvio = false;
        trono = va;
        for (var quien : juego.level.players()) {
            int hace = moonlight.cielo.cliente.celestial.EclipseVisual.hace(quien);
            boolean tiene = hace >= 0;
            if (tiene == (seisAlas.getOrDefault(quien.getGameProfile().getName(), false))) continue;
            seisAlas.put(quien.getGameProfile().getName(), tiene);
            System.out.println("RED cliente " + yo.getGameProfile().getName() + ": " + (tiene ? "ve las seis alas de " + quien.getGameProfile().getName() + " en el tick " + hace : "ya no ve las seis alas de " + quien.getGameProfile().getName()));
        }
        int dominio = moonlight.cielo.cliente.dominio.Acabados.cuantos();
        if (dominio != acabados) System.out.println("RED cliente " + yo.getGameProfile().getName() + ": acabados " + dominio + " en " + juego.level.dimension().location().getPath());
        acabados = dominio;
        int afuera = moonlight.cielo.cliente.dominio.Construidos.cuantos();
        if (afuera != construidos) System.out.println("RED cliente " + yo.getGameProfile().getName() + ": construidos " + afuera);
        construidos = afuera;
        // Con el 15 Sol pone tres, y con el 16 Luna rompe el del medio.
        if (yo.experienceLevel == 15 && yo.getGameProfile().getName().equals("Sol") && puestos < 3 && yo.tickCount % 10 == 0) {
            yo.getInventory().selected = 0;
            var suelo = new net.minecraft.core.BlockPos(14 + puestos++, -61, 7);
            juego.gameMode.useItemOn(yo, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(suelo).add(0, 0.5, 0), net.minecraft.core.Direction.UP, suelo, false));
        }
        if (yo.experienceLevel == 16 && !yo.getGameProfile().getName().equals("Sol") && puestos == 0) {
            puestos = 1;
            juego.gameMode.startDestroyBlock(new net.minecraft.core.BlockPos(15, -60, 7), net.minecraft.core.Direction.UP);
        }
        // Del 11 al 13, una tecla de la corona, una sola vez.
        if (yo.experienceLevel != tecla) {
            tecla = yo.experienceLevel;
            if (tecla >= 11 && tecla <= 13 && !yo.getGameProfile().getName().equals("Sol")) net.minecraft.client.KeyMapping.click(com.mojang.blaze3d.platform.InputConstants.getKey(new int[] {90, 88, 86}[tecla - 11], 0));
        }
        if (yo.experienceLevel == 6 && yo.getGameProfile().getName().equals("Sol") && yo.tickCount > 40) {
            irse();
            return;
        }
        boolean sol = yo.getGameProfile().getName().equals("Sol");
        Aelyra ella = null;
        CerrojoLunar cerrojo = null;
        for (var cual : juego.level.entitiesForRendering()) {
            if (cual instanceof Aelyra una) ella = una;
            if (cual instanceof CerrojoLunar una) cerrojo = una;
        }
        var rey = rey(juego);
        if (rey != null) {
            if (volvio && yo.tickCount > 10) {
                volvio = false;
                System.out.println("RED Sol regresó: ve " + rey.escena().acto() + " en el tick " + (int) rey.tiempo(0) + ", quieta: " + (yo.getDeltaMovement().horizontalDistance() < 0.05));
            }
            if (sol && yo.experienceLevel == 5 && yo.tickCount > 20) {
                irse();
                return;
            }
        }
        if (ella == null) return;
        if (va >= 0 && va < 58) System.out.println("RED cliente " + yo.getGameProfile().getName() + ": Aelyra se adelantó, en el tick " + va);
        int t = (int) ella.tiempo(0);
        if (ella.estado().serie() != serie) {
            serie = ella.estado().serie();
            if (ella.estado().clipCierre() != null) System.out.println("RED cliente " + yo.getGameProfile().getName() + ": gesto " + ella.estado().clipCierre() + " en el tick " + t);
            cruzo = -1;
            pego = 0;
            toques.clear();
        }
        if (ella.accion() == Accion.SELLOS) toca(yo, sol ? 0 : 1);
        if (volvio && rey == null && ella.accion() != Accion.ARISE) {
            volvio = false;
            System.out.println("RED Sol volvió: ve " + ella.accion() + " en el tick " + t + ", presa: " + Encierro.preso() + ", a " + (int) yo.position().distanceTo(ella.position()) + " bloques de ella");
        }
        // Lo que toca lo dice el servidor con el nivel.
        int toca = yo.experienceLevel;
        juego.options.keyUp.setDown(false);
        if (ella.accion() == Accion.ORBITAS) {
            var centro = ella.estado().origen();
            if (Astros.golpea(t, yo.getX() - centro.x, 0, yo.getZ() - centro.z, Astros.fase(ella.estado().semilla())) && (toques.isEmpty() || t >= toques.getLast() + Astros.RESPIRO)) toques.add(t);
            if (t == Astros.FIN + 1) System.out.println("RED cliente " + yo.getGameProfile().getName() + ": en su pantalla la tocaron en " + toques);
            if (sol && toca == 4 && t >= 70 && t < 90) irse();
            return;
        }
        if (ella.accion() != Accion.PRISION || cerrojo == null) return;
        var j = cerrojo.jaula();
        double x = yo.getX() - j.centro().x, z = yo.getZ() - j.centro().z, lejos = Math.hypot(x, z);
        if (Encierro.preso()) {
            if (sol && toca == 2 && t >= 38) {
                double a = Math.toRadians(j.inicial() + 200);
                anda(yo, j.centro().x - Math.sin(a) * 7, j.centro().z + Math.cos(a) * 7, 0.6);
            }
            if (sol && toca == 3 && t >= 50 && t < 70) irse();
            return;
        }
        if (cruzo < 0 && lejos > Prision.AFUERA && t > 40 && t < Prision.ESTALLA && toca == 2) {
            cruzo = t;
            System.out.println("RED cliente " + yo.getGameProfile().getName() + ": salió en el tick " + t + ", por la abertura: " + Prision.pasa(j.inicial(), j.sentido(), t, Tajo.rumbo(x, z)));
        }
        // Quien está adentro del círculo se queda quieta para que la encierre.
        if (toca != 1 || t < 14 || t < Prision.CIERRA + 4 && lejos < Prision.AFUERA) return;
        // Rodea la jaula hasta el cerrojo y le pega con la mano.
        var medio = j.centro();
        var lado = cerrojo.position().subtract(medio).normalize();
        var meta = cerrojo.position().add(lado.scale(1.4));
        double giro = Mth.wrapDegrees(Math.toDegrees(Math.atan2(lado.x, lado.z) - Math.atan2(x, z)));
        if (Math.abs(giro) > 30) {
            double a = Math.atan2(x, z) + Math.toRadians(Math.signum(giro) * 28);
            meta = medio.add(Math.sin(a) * 5.4, 0, Math.cos(a) * 5.4);
        }
        anda(yo, meta.x, meta.z, 0.35);
        if (!cerrojo.cerrada() || yo.position().distanceTo(cerrojo.position()) > 2.2 || t - pego < 12) return;
        pego = t;
        juego.gameMode.attack(yo, cerrojo);
        System.out.println("RED cliente " + yo.getGameProfile().getName() + ": golpe en el tick " + t);
    }

    private void irse() {
        System.out.println("RED Sol se desconecta");
        seFue = 60;
        seisAlas.clear();
        acabados = 0;
        construidos = 0;
        serie = -1;
        juego.level.disconnect();
        juego.disconnect(new net.minecraft.client.gui.screens.TitleScreen());
    }

    /** Espera a un paso de la sombra y entra justo entonces. */
    private void juicio(LocalPlayer yo, int t, int cual, double x, double z, double cx, double cz, int entra) {
        if (t < 8) return;
        if (orilla == null) {
            // El lugar sin sombra más cercano que tenga una a medio paso.
            double menos = 1e9;
            for (double px = x - 20; px <= x + 20; px += 0.4) for (double pz = z - 20; pz <= z + 20; pz += 0.4) {
                if (Math.hypot(px, pz) > 34 || Math.hypot(px, pz) < 5 || Math.hypot(px - x, pz - z) >= menos || Juicio.protege(px, pz, cual)) continue;
                for (int g = 0; g < 24; g++) {
                    double ux = Math.sin(g * Math.PI / 12), uz = Math.cos(g * Math.PI / 12);
                    if (Juicio.protege(px + ux * 0.4, pz + uz * 0.4, cual) || !Juicio.protege(px + ux * 0.7, pz + uz * 0.7, cual) || !Juicio.protege(px + ux * 2, pz + uz * 2, cual)) continue;
                    menos = Math.hypot(px - x, pz - z);
                    orilla = new double[] {cx + px, cz + pz};
                    adentro = new double[] {cx + px + ux * 2, cz + pz + uz * 2};
                    break;
                }
            }
        }
        if (orilla == null) return;
        // Ya adentro se queda quieta: si siguiera, podría salir por el otro lado.
        if (cruzo >= 0 && t > cruzo + 3) juego.options.keyUp.setDown(false);
        else if (t < entra) anda(yo, orilla[0], orilla[1], 0.12);
        else anda(yo, adentro[0], adentro[1], 0.2);
        if (cruzo < 0 && t >= entra && Juicio.protege(x, z, cual)) {
            cruzo = t;
            System.out.println("RED cliente: pisó la sombra en el tick " + t + " de su pantalla");
        }
        if (t == 138) System.out.println("RED cliente: al final de la luz seguía a la sombra: " + Juicio.protege(x, z, cual));
    }

    /** La primera vez sale antes de que se cierre; la segunda empuja las barras hasta que le pasa la abertura; la tercera se queda. */
    private void prision(LocalPlayer yo, int t, int vez) {
        CerrojoLunar cerrojo = null;
        for (var cual : juego.level.entitiesForRendering()) if (cual instanceof CerrojoLunar uno) cerrojo = uno;
        if (cerrojo == null) {
            juego.options.keyUp.setDown(false);
            return;
        }
        var j = cerrojo.jaula();
        double x = yo.getX() - j.centro().x, z = yo.getZ() - j.centro().z, lejos = Math.hypot(x, z);
        boolean abierta = Prision.pasa(j.inicial(), j.sentido(), t, Tajo.rumbo(x, z));
        double a = Math.toRadians(j.inicial() + (vez == 1 ? 90 : 200));
        // Caminando tarda unos 16 ticks en cruzar los 3,3 bloques: con esto sale por el 27.
        if (vez == 1 ? t >= 11 : vez == 2 && t >= 36) anda(yo, j.centro().x - Math.sin(a) * 7, j.centro().z + Math.cos(a) * 7, 0.6);
        else juego.options.keyUp.setDown(false);
        if (cruzo < 0 && Encierro.preso() && !abierta) peor = Math.max(peor, lejos);
        if (cruzo < 0 && lejos > Prision.AFUERA) {
            cruzo = t;
            System.out.printf("RED cliente: salió en el tick %d de su pantalla, por la abertura: %b; las barras la detuvieron a %.3f%n", t, abierta, peor);
        }
        if (t == Prision.ESTALLA - 1 && cruzo < 0) System.out.println("RED cliente: seguía adentro cuando estalló");
    }
}
