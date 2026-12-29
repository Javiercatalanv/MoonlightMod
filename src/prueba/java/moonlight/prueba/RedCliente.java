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
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre evento) -> tick());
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
            default -> juego.options.keyUp.setDown(false);
        }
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
