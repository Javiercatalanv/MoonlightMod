package moonlight.cielo.cliente;

import java.util.ArrayList;
import java.util.List;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.Red;
import moonlight.cielo.logica.Constelacion;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/** Elegir una constelación descubierta y dibujar la propia. */
final class ObservatorioPantalla extends Screen {
    private static final ResourceLocation FONDO = MoonLightCielo.id("textures/gui/observatorio.png");
    private static final int ANCHO = 248;
    private static final int ALTO = 184;
    /** El cuadro del cielo dentro del fondo: 132 de lado, con 2 de borde. */
    private static final int CIELO_X = 12;
    private static final int CIELO_Y = 26;
    private static final int ESCALA = 2;
    private static final int LADO = Constelacion.LADO * ESCALA;

    private final int vistas;
    private final int nueva;
    private int activa;
    private final List<Integer> dibujo;
    /** Lo que se mira: una constelación, o -1 para el dibujo propio. */
    private int mostrada;
    private int x0;
    private int y0;

    ObservatorioPantalla(Red.Mirar dato) {
        super(Component.translatable("pantalla.moonlight_cielo.titulo"));
        vistas = dato.vistas();
        activa = dato.activa();
        nueva = dato.nueva();
        dibujo = new ArrayList<>(dato.dibujo());
        mostrada = nueva >= 0 ? nueva : activa;
    }

    @Override
    protected void init() {
        x0 = (width - ANCHO) / 2;
        y0 = (height - ALTO) / 2;
        var todas = Constelacion.values();
        for (int n = 0; n < todas.length; n++) {
            int cual = n;
            boolean conocida = (vistas & 1 << n) != 0;
            var nombre = conocida ? Component.translatable("constelacion.moonlight_cielo." + todas[n].nombre) : Component.literal("???");
            var boton = Button.builder(activa == n ? Component.literal("★ ").append(nombre) : nombre, b -> {
                // Un toque la muestra, y otro la activa o la suelta.
                if (mostrada == cual) {
                    activa = activa == cual ? -1 : cual;
                    PacketDistributor.sendToServer(new Red.Elegir(activa));
                }
                mostrada = cual;
                rebuildWidgets();
            }).bounds(x0 + 148, y0 + 24 + n * 22, 90, 20).build();
            boton.active = conocida;
            boton.setTooltip(Tooltip.create(Component.translatable(
                conocida ? "constelacion.moonlight_cielo." + todas[n].nombre + ".poder" : "pantalla.moonlight_cielo.por_descubrir")));
            addRenderableWidget(boton);
        }
        addRenderableWidget(Button.builder(Component.translatable("pantalla.moonlight_cielo.mia"), b -> {
            mostrada = -1;
            rebuildWidgets();
        }).bounds(x0 + 148, y0 + 96, 90, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("pantalla.moonlight_cielo.acercar"), b -> {
            onClose();
            Mirada.empezar();
        }).bounds(x0 + 148, y0 + 144, 90, 20).build());
        if (mostrada != -1) return;
        addRenderableWidget(Button.builder(Component.translatable("pantalla.moonlight_cielo.borrar"), b -> dibujo.clear())
            .bounds(x0 + 148, y0 + 120, 44, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("pantalla.moonlight_cielo.guardar"), b -> {
            PacketDistributor.sendToServer(new Red.Dibujar(List.copyOf(dibujo)));
            onClose();
        }).bounds(x0 + 194, y0 + 120, 44, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics pintor, int ratonX, int ratonY, float parcial) {
        super.renderBackground(pintor, ratonX, ratonY, parcial);
        pintor.blit(FONDO, x0, y0, 0, 0, ANCHO, ALTO);
    }

    @Override
    public void render(GuiGraphics pintor, int ratonX, int ratonY, float parcial) {
        super.render(pintor, ratonX, ratonY, parcial);
        pintor.drawString(font, title, x0 + 12, y0 + 10, 0xFFF6D8);
        var estrellas = mostrada == -1 ? dibujo : Constelacion.values()[mostrada].estrellas;
        for (int n = 1; n < estrellas.size(); n++) linea(pintor, estrellas.get(n - 1), estrellas.get(n));
        for (int estrella : estrellas) {
            int x = x0 + CIELO_X + Constelacion.x(estrella) * ESCALA, y = y0 + CIELO_Y + Constelacion.y(estrella) * ESCALA;
            pintor.fill(x - 1, y - 3, x + 1, y + 3, 0xFFC9F0FF);
            pintor.fill(x - 3, y - 1, x + 3, y + 1, 0xFFC9F0FF);
            pintor.fill(x - 1, y - 1, x + 1, y + 1, 0xFFFFFFFF);
        }
        var ayuda = nueva >= 0 && mostrada == nueva ? Component.translatable("pantalla.moonlight_cielo.descubriste")
            : mostrada >= 0 ? Component.translatable("pantalla.moonlight_cielo.activar")
            : Component.translatable("pantalla.moonlight_cielo.dibuja", dibujo.size(), Constelacion.MAXIMO);
        pintor.drawString(font, ayuda, x0 + 12, y0 + 166, 0xC9F0FF);
    }

    private void linea(GuiGraphics pintor, int desde, int hasta) {
        int dx = (Constelacion.x(hasta) - Constelacion.x(desde)) * ESCALA, dy = (Constelacion.y(hasta) - Constelacion.y(desde)) * ESCALA;
        int pasos = Math.max(1, Math.max(Math.abs(dx), Math.abs(dy)));
        for (int paso = 0; paso <= pasos; paso++) {
            int x = x0 + CIELO_X + Constelacion.x(desde) * ESCALA + dx * paso / pasos;
            int y = y0 + CIELO_Y + Constelacion.y(desde) * ESCALA + dy * paso / pasos;
            pintor.fill(x, y, x + 1, y + 1, 0xFF4F7FD9);
        }
    }

    @Override
    public boolean mouseClicked(double ratonX, double ratonY, int boton) {
        double x = ratonX - x0 - CIELO_X, y = ratonY - y0 - CIELO_Y;
        if (mostrada != -1 || x < 0 || y < 0 || x >= LADO || y >= LADO) return super.mouseClicked(ratonX, ratonY, boton);
        // Botón derecho: quita la última.
        if (boton == 1) {
            if (!dibujo.isEmpty()) dibujo.removeLast();
        } else if (dibujo.size() < Constelacion.MAXIMO) {
            dibujo.add(Constelacion.empacar((int) (x / ESCALA), (int) (y / ESCALA)));
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
