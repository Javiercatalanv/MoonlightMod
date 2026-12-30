package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.UUID;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.celestial.Aelyra;
import moonlight.cielo.logica.celestial.Serafines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

/** Cambia el dibujo de una sola barra, la de Aelyra. Las demás, también la de los sellos, siguen como siempre y en su lugar. */
public final class PanelAelyra {
    private static final int ANCHO = 256, ALTO = 32, X = 28, Y = 12, CREMA = 0xFFF4E4B8, CLARO = 0xFFE7DCC4, SOMBRA = 0xFF453D5C;

    private static final String[] ROMANOS = {"I", "II", "III", "IV"};

    private PanelAelyra() {}

    /** Quien tiene esa barra, si se la está viendo. */
    private static Aelyra de(UUID barra) {
        var mundo = Minecraft.getInstance().level;
        if (mundo != null) for (var cual : mundo.entitiesForRendering()) if (cual instanceof Aelyra ella && !ella.isRemoved() && ella.panel().barra().equals(barra)) return ella;
        return null;
    }

    @SubscribeEvent
    static void barra(CustomizeGuiOverlayEvent.BossEventProgress evento) {
        var ella = de(evento.getBossEvent().getId());
        if (ella == null) return;
        var panel = ella.panel();
        var vista = PanelLunar.ver(new PanelLunar.Datos(ella.fase(), evento.getBossEvent().getProgress(), ella.amparada() || ella.intocable(), panel.vivos(), panel.total(),
            ella.accion(), ella.tiempo(evento.getPartialTick().getGameTimeDeltaPartialTick(false))));
        if (vista == null) return;
        evento.setCanceled(true);
        // La barra siguiente deja diez píxeles arriba para su nombre.
        evento.setIncrement(dibujar(evento.getGuiGraphics(), vista, evento.getWindow().getGuiScaledWidth() / 2, evento.getY() - 10) + 2);
    }

    private static ResourceLocation gui(String cual) {
        return MoonLightCielo.id("textures/gui/aelyra/" + cual + ".png");
    }

    /** Devuelve lo que ocupa hacia abajo. */
    private static int dibujar(GuiGraphics g, PanelLunar.Vista v, int medio, int arriba) {
        var letra = Minecraft.getInstance().font;
        int x = medio - ANCHO / 2;
        RenderSystem.enableBlend();
        g.blit(gui(v.marco()), x, arriba, 0, 0, ANCHO, ALTO, ANCHO, ALTO);
        if (v.vida() > 0) g.blit(gui("vida_" + v.marco()), x + X, arriba + Y, 0, 0, v.vida(), 8, PanelLunar.VIDA, 8);
        RenderSystem.disableBlend();
        g.drawCenteredString(letra, texto("titulo", ROMANOS[v.fase()], v.decimas() / 10, v.decimas() % 10), medio, arriba, CREMA);
        int y = arriba + ALTO - 7;
        var aviso = aviso(v);
        int alas = v.total() * 15, ancho = letra.width(aviso) + (alas > 0 ? alas + 4 : 0), va = medio - ancho / 2;
        for (int n = 0; n < v.total(); n++) g.blit(gui(n < v.vivos() ? "ala_1" : "ala_0"), va + n * 15, y - 2, 0, 0, 13, 11, 13, 11);
        g.drawString(letra, aviso, va + ancho - letra.width(aviso), y, CLARO);
        y += 10;
        if (v.nova() < 0) return y - arriba;
        int de = medio - PanelLunar.NOVA / 2;
        g.fill(de - 1, y - 1, de + PanelLunar.NOVA + 1, y + 6, 0xFF1A1428);
        g.fill(de, y, de + PanelLunar.NOVA, y + 5, SOMBRA);
        if (v.nova() > 0) g.blit(gui("nova"), de, y, 0, 0, v.nova(), 5, PanelLunar.NOVA, 5);
        return y + 7 - arriba;
    }

    private static Component aviso(PanelLunar.Vista v) {
        String clave = v.aviso().name().toLowerCase(java.util.Locale.ROOT);
        return switch (v.aviso()) {
            case SERAFINES -> texto(clave, v.vivos(), v.total(), Math.round(100 * (1 - Serafines.ESCUDO)));
            case CARGANDO -> texto(clave, v.faltan() / 20, v.faltan() % 20 / 2);
            default -> v.aviso().invulnerable() ? texto("invulnerable", texto(clave)) : texto(clave);
        };
    }

    private static Component texto(String clave, Object... datos) {
        return Component.translatable("panel.moonlight_cielo." + clave, datos);
    }
}
