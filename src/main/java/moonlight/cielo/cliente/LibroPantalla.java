package moonlight.cielo.cliente;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.castillo.MoonKing;
import moonlight.cielo.castillo.MoonKnight;
import moonlight.cielo.libro.Entrada;
import moonlight.cielo.libro.Entrada.Seccion;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** El libro abierto: tapa, índice de secciones, capítulos de una sección y el capítulo. */
public final class LibroPantalla extends Screen {
    private static final ResourceLocation TAPA = MoonLightCielo.id("textures/gui/libro_tapa.png");
    private static final ResourceLocation PAGINAS = MoonLightCielo.id("textures/gui/libro_paginas.png");
    private static final int ANCHO = 296;
    private static final int ALTO = 192;
    private static final int TAPA_ANCHO = 148;
    /** El espacio para escribir en cada página. */
    private static final int HOJA = 116;
    private static final int IZQUIERDA = 20;
    private static final int DERECHA = 160;
    private static final int ARRIBA = 18;
    private static final int RENGLONES = 16;
    /** En la primera página el dibujo y el título ocupan parte. */
    private static final int RENGLONES_PRIMERA = 9;
    private static final int TINTA = 0xFF232A55;
    private static final int TITULO = 0xFF3D2A78;
    private static final int SUAVE = 0xFF8C88AE;
    private static final int MARCA = 0x304F7FD9;
    private static final float ABRIR = 14;

    /** Algo que se puede tocar. */
    private record Zona(int x, int y, int ancho, int alto, Runnable hacer) {
        boolean tiene(double a, double b) {
            return a >= x && b >= y && a < x + ancho && b < y + alto;
        }
    }

    /** Dónde quedó la última vez, mientras no se cierre el juego. */
    private static Seccion ultimaSeccion;
    private static Entrada ultimaEntrada;

    private final int hojas;
    private final boolean santuario;
    private final boolean vencio;
    /** Las gemas leídas, un bit por cada una, y la que está abierta. */
    private int gemas;
    private int gema = -1;
    private SimpleSoundInstance suena;
    private final List<Zona> zonas = new ArrayList<>();
    private final Map<Entrada, LivingEntity> criaturas = new HashMap<>();
    /** El texto ya repartido: la primera página es más corta, por el dibujo. */
    private final List<List<FormattedCharSequence>> paginas = new ArrayList<>();
    private Seccion seccion;
    private Entrada entrada;
    private int pliego;
    private float abriendo;
    private int x0;
    private int y0;

    public LibroPantalla(int hojas, boolean santuario) {
        this(hojas, santuario, false, 0);
    }

    public LibroPantalla(int hojas, boolean santuario, boolean vencio, int gemas) {
        super(Component.translatable("item.moonlight_cielo.libro_moonlight"));
        this.hojas = hojas;
        this.santuario = santuario;
        this.vencio = vencio;
        this.gemas = gemas;
        seccion = ultimaSeccion;
        entrada = ultimaEntrada != null && ultimaEntrada.abierta(hojas, santuario, vencio) ? ultimaEntrada : null;
    }

    @Override
    protected void init() {
        x0 = (width - ANCHO) / 2;
        y0 = (height - ALTO) / 2;
        escribir();
    }

    /** Abre un lugar del libro. Sin sección va al índice; sin capítulo, a la lista de la sección. */
    public void ir(Seccion aSeccion, Entrada aEntrada) {
        seccion = ultimaSeccion = aSeccion;
        entrada = ultimaEntrada = aEntrada;
        pliego = 0;
        gema = -1;
        abriendo = ABRIR;
        escribir();
        sonar();
    }

    private void sonar() {
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
    }

    private void escribir() {
        paginas.clear();
        if (entrada == null || font == null) return;
        for (var renglon : font.split(Component.translatable(entrada.clave() + ".texto"), HOJA)) {
            boolean llena = paginas.isEmpty() || paginas.getLast().size() >= (paginas.size() == 1 ? RENGLONES_PRIMERA : RENGLONES);
            // Una página no empieza con un renglón vacío.
            if (llena && font.width(renglon) == 0) continue;
            if (llena) paginas.add(new ArrayList<>());
            paginas.getLast().add(renglon);
        }
    }

    private int pliegos() {
        return Math.max(1, (paginas.size() + 1) / 2);
    }

    private void pasar(int cuantos) {
        int nuevo = Mth.clamp(pliego + cuantos, 0, pliegos() - 1);
        if (nuevo == pliego) return;
        pliego = nuevo;
        sonar();
    }

    private void volver() {
        if (entrada != null) ir(seccion, null);
        else if (seccion != null) ir(null, null);
    }

    // ------------------------------------------------------------- dibujo

    @Override
    public void render(GuiGraphics pintor, int ratonX, int ratonY, float parcial) {
        super.render(pintor, ratonX, ratonY, parcial);
        zonas.clear();
        if (abriendo < ABRIR) {
            abriendo += minecraft.getTimer().getRealtimeDeltaTicks();
            tapa(pintor);
            return;
        }
        pintor.blit(PAGINAS, x0, y0, ANCHO, ALTO, 0, 0, ANCHO, ALTO, ANCHO, ALTO);
        if (entrada != null) capitulo(pintor, ratonX, ratonY);
        else if (seccion != null) lista(pintor, ratonX, ratonY);
        else indice(pintor, ratonX, ratonY);
        if (seccion != null) {
            boton(pintor, ratonX, ratonY, x0 + IZQUIERDA - 4, y0 + ALTO - 24, 46, Component.literal("« ").append(Component.translatable("libro.moonlight_cielo.volver")), this::volver);
        }
    }

    /** La tapa con la luna, que se corre hacia el lomo antes de abrirse. */
    private void tapa(GuiGraphics pintor) {
        float va = Mth.clamp((abriendo - 8) / (ABRIR - 8), 0, 1);
        int x = (width - TAPA_ANCHO) / 2 + (int) (va * va * TAPA_ANCHO / 2);
        pintor.blit(TAPA, x, y0, TAPA_ANCHO, ALTO, 0, 0, TAPA_ANCHO, ALTO, TAPA_ANCHO, ALTO);
        var pose = pintor.pose();
        pose.pushPose();
        pose.translate(x + TAPA_ANCHO / 2F + 3, y0 + 146, 0);
        pose.scale(1.7F, 1.7F, 1);
        pintor.drawString(font, "MoonLight", -font.width("MoonLight") / 2, 0, 0xFFFFE27A, true);
        pose.popPose();
    }

    private void indice(GuiGraphics pintor, int ratonX, int ratonY) {
        int x = x0 + IZQUIERDA;
        // En la página izquierda, la luna de la tapa: se va llenando con las hojas.
        pintor.blit(TAPA, x + 13, y0 + 26, 90, 90, 32, 30, 90, 90, TAPA_ANCHO, ALTO);
        centrado(pintor, Component.literal("MoonLight"), x + HOJA / 2, y0 + 124, TITULO);
        centrado(pintor, Component.translatable("libro.moonlight_cielo.hojas", hojas, Entrada.HOJAS), x + HOJA / 2, y0 + 138, SUAVE);
        pintor.fill(x + 13, y0 + 151, x + 103, y0 + 155, 0xFFCFC9E4);
        pintor.fill(x + 13, y0 + 151, x + 13 + 90 * hojas / Entrada.HOJAS, y0 + 155, 0xFF4F7FD9);
        int y = y0 + ARRIBA;
        pintor.drawString(font, Component.translatable("libro.moonlight_cielo.indice"), x0 + DERECHA, y, TITULO, false);
        y += 15;
        for (var cual : Seccion.values()) {
            renglon(pintor, ratonX, ratonY, y, cual.icono(), Component.translatable(cual.clave()), TINTA, () -> ir(cual, null));
            y += 23;
        }
    }

    private void lista(GuiGraphics pintor, int ratonX, int ratonY) {
        int x = x0 + IZQUIERDA;
        dibujo(pintor, seccion.icono(), x + HOJA / 2, y0 + 48, 3);
        int y = parrafo(pintor, Component.translatable(seccion.clave()), x, y0 + 82, TITULO);
        parrafo(pintor, Component.translatable(seccion.clave() + ".sobre"), x, y + 5, TINTA);
        y = y0 + ARRIBA;
        for (var cual : seccion.entradas()) {
            if (!cual.seNombra(vencio)) continue;
            boolean abierta = cual.abierta(hojas, santuario, vencio);
            if (abierta) renglon(pintor, ratonX, ratonY, y, cual.icono(), Component.translatable(cual.clave()), TINTA, () -> ir(seccion, cual));
            else renglon(pintor, ratonX, ratonY, y, null, Component.translatable("libro.moonlight_cielo." + (cual.pideHoja ? "perdida" : "por_descubrir")), SUAVE, null);
            y += 23;
        }
    }

    private void capitulo(GuiGraphics pintor, int ratonX, int ratonY) {
        int x = x0 + IZQUIERDA;
        if (entrada == Entrada.OCHO_NOCHES) {
            nochesYGemas(pintor, ratonX, ratonY, x);
            return;
        }
        if (pliego == 0) {
            if (entrada.criatura != null) criatura(pintor, x, ratonX, ratonY);
            else dibujo(pintor, entrada.icono(), x + HOJA / 2, y0 + ARRIBA + 22, 2.5F);
            titulo(pintor, Component.translatable(entrada.clave()), x + HOJA / 2, y0 + ARRIBA + 52);
            columna(pintor, x, y0 + ARRIBA + 65, 0);
        } else {
            columna(pintor, x, y0 + ARRIBA, pliego * 2);
        }
        columna(pintor, x0 + DERECHA, y0 + ARRIBA, pliego * 2 + 1);
        int abajo = y0 + ALTO - 24;
        if (pliegos() > 1) centrado(pintor, Component.literal(pliego + 1 + " / " + pliegos()), x0 + DERECHA + HOJA / 2, abajo + 2, SUAVE);
        if (pliego > 0) boton(pintor, ratonX, ratonY, x0 + DERECHA, abajo, 16, Component.literal("<"), () -> pasar(-1));
        if (pliego < pliegos() - 1) boton(pintor, ratonX, ratonY, x0 + DERECHA + HOJA - 16, abajo, 16, Component.literal(">"), () -> pasar(1));
    }

    private static final int GEMAS = 16, POR_FILA = 4, CELDA = 27, ICONO = 22;
    private static final String[] NOMBRES = {"verdad", "justicia", "guia", "valor", "vida", "amor", "memoria", "esperanza",
        "secreto", "perdon", "libertad", "refugio", "descanso", "duelo", "olvido", "regreso"};

    private static ResourceLocation iconoGema(int cual) {
        return MoonLightCielo.id(String.format(java.util.Locale.ROOT, "textures/item/logros/gema_%02d_%s.png", cual, NOMBRES[cual]));
    }

    /** Las dieciséis a la izquierda, y a la derecha lo que se dijo esa noche: la promesa y su respuesta. */
    private void nochesYGemas(GuiGraphics pintor, int ratonX, int ratonY, int x) {
        titulo(pintor, Component.translatable(entrada.clave()), x + HOJA / 2, y0 + ARRIBA);
        for (int n = 0; n < GEMAS; n++) {
            int cual = n, a = x + 4 + n % POR_FILA * CELDA, b = y0 + ARRIBA + 16 + n / POR_FILA * CELDA;
            var zona = new Zona(a, b, CELDA, CELDA, () -> leerGema(cual));
            zonas.add(zona);
            if (n == gema || zona.tiene(ratonX, ratonY)) pintor.fill(a, b, a + CELDA, b + CELDA, MARCA);
            pintor.blit(iconoGema(n), a + (CELDA - ICONO) / 2, b + (CELDA - ICONO) / 2, ICONO, ICONO, 0, 0, 64, 64, 64, 64);
            // Las leídas llevan un punto.
            if ((gemas >> n & 1) != 0) pintor.fill(a + CELDA - 5, b + CELDA - 5, a + CELDA - 2, b + CELDA - 2, TITULO);
        }
        centrado(pintor, Component.literal(Integer.bitCount(gemas) + " / " + GEMAS), x + HOJA / 2, y0 + ARRIBA + 128, SUAVE);
        int y = y0 + ARRIBA;
        if (gema < 0) {
            parrafo(pintor, Component.translatable(entrada.clave() + ".texto"), x0 + DERECHA, y, TINTA);
            return;
        }
        int noche = gema % 8;
        centrado(pintor, Component.translatable("libro.moonlight_cielo.noche", noche + 1), x0 + DERECHA + HOJA / 2, y, SUAVE);
        y += 16;
        for (int cual : new int[] {noche, noche + 8}) {
            // La otra se nombra, pero se lee al tocarla.
            boolean esta = cual == gema || (gemas >> cual & 1) != 0;
            pintor.blit(iconoGema(cual), x0 + DERECHA, y, 14, 14, 0, 0, 64, 64, 64, 64);
            pintor.drawString(font, Component.translatable("gema.moonlight_cielo." + NOMBRES[cual]), x0 + DERECHA + 18, y + 3, TITULO, false);
            y = parrafo(pintor, Component.translatable(esta ? "gema.moonlight_cielo." + NOMBRES[cual] + ".texto" : "libro.moonlight_cielo.gema_callada"), x0 + DERECHA, y + 18, esta ? TINTA : SUAVE) + 10;
        }
    }

    private void leerGema(int cual) {
        gema = cual;
        gemas |= 1 << cual;
        var sonidos = minecraft.getSoundManager();
        // Una a la vez: la última corta la anterior.
        if (suena != null) sonidos.stop(suena);
        suena = SimpleSoundInstance.forUI(moonlight.cielo.Sonidos.GEMAS.get(cual).get(), 1, 0.6F);
        sonidos.play(suena);
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new moonlight.cielo.Red.Gema(cual));
    }

    private void columna(GuiGraphics pintor, int x, int y, int cual) {
        if (cual >= paginas.size()) return;
        for (int n = 0; n < paginas.get(cual).size(); n++) pintor.drawString(font, paginas.get(cual).get(n), x, y + n * 9, TINTA, false);
    }

    private int parrafo(GuiGraphics pintor, Component texto, int x, int y, int color) {
        for (var renglon : font.split(texto, HOJA)) {
            pintor.drawString(font, renglon, x, y, color, false);
            y += 10;
        }
        return y;
    }

    private void centrado(GuiGraphics pintor, Component texto, int x, int y, int color) {
        pintor.drawString(font, texto, x - font.width(texto) / 2, y, color, false);
    }

    /** Si no cabe en la página, se achica. */
    private void titulo(GuiGraphics pintor, Component texto, int x, int y) {
        float escala = Math.min(1, HOJA / (float) font.width(texto));
        var pose = pintor.pose();
        pose.pushPose();
        pose.translate(x, y + 4, 0);
        pose.scale(escala, escala, 1);
        pose.translate(-font.width(texto) / 2F, -4, 0);
        pintor.drawString(font, texto, 0, 0, TITULO, false);
        pose.popPose();
    }

    private static void dibujo(GuiGraphics pintor, ItemLike que, int x, int y, float escala) {
        var pose = pintor.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale(escala, escala, 1);
        pintor.renderItem(new ItemStack(que), -8, -8);
        pose.popPose();
    }

    private void renglon(GuiGraphics pintor, int ratonX, int ratonY, int y, ItemLike icono, Component texto, int color, Runnable hacer) {
        var zona = new Zona(x0 + DERECHA - 3, y, HOJA + 6, 21, hacer);
        if (hacer != null) {
            zonas.add(zona);
            if (zona.tiene(ratonX, ratonY)) pintor.fill(zona.x, zona.y, zona.x + zona.ancho, zona.y + zona.alto, MARCA);
        }
        if (icono != null) pintor.renderItem(new ItemStack(icono), x0 + DERECHA, y + 2);
        else pintor.drawString(font, "?", x0 + DERECHA + 6, y + 7, color, false);
        var lineas = font.split(texto, HOJA - 20);
        int alto = Math.min(2, lineas.size()) * 9;
        for (int n = 0; n < Math.min(2, lineas.size()); n++) pintor.drawString(font, lineas.get(n), x0 + DERECHA + 21, y + 11 - alto / 2 + n * 9, color, false);
    }

    private void boton(GuiGraphics pintor, int ratonX, int ratonY, int x, int y, int ancho, Component texto, Runnable hacer) {
        var zona = new Zona(x, y, ancho, 13, hacer);
        zonas.add(zona);
        if (zona.tiene(ratonX, ratonY)) pintor.fill(x, y, x + ancho, y + 13, MARCA);
        pintor.drawString(font, texto, x + (ancho - font.width(texto)) / 2, y + 3, TITULO, false);
    }

    private void criatura(GuiGraphics pintor, int x, int ratonX, int ratonY) {
        var quien = criaturas.computeIfAbsent(entrada, cual -> {
            var nueva = cual.criatura.get().create(minecraft.level);
            if (nueva instanceof MoonKing) nueva.setItemSlot(EquipmentSlot.MAINHAND, Castillos.MANDOBLE.get().getDefaultInstance());
            if (nueva instanceof MoonKnight) nueva.setItemSlot(EquipmentSlot.MAINHAND, moonlight.cielo.Registro.ESPADA_LUNAR.get().getDefaultInstance());
            return nueva;
        });
        quien.tickCount = minecraft.player.tickCount;
        int y = y0 + ARRIBA - 8;
        InventoryScreen.renderEntityInInventoryFollowsMouse(pintor, x, y, x + HOJA, y + 58, entrada.escala, 0.0625F, ratonX, ratonY, quien);
    }

    // ------------------------------------------------------------- manejo

    @Override
    public boolean mouseClicked(double ratonX, double ratonY, int boton) {
        if (abriendo < ABRIR) {
            abriendo = ABRIR;
            sonar();
            return true;
        }
        if (boton == 1) {
            volver();
            return true;
        }
        for (var zona : List.copyOf(zonas)) {
            if (zona.tiene(ratonX, ratonY)) {
                zona.hacer.run();
                return true;
            }
        }
        return super.mouseClicked(ratonX, ratonY, boton);
    }

    @Override
    public boolean mouseScrolled(double ratonX, double ratonY, double costado, double cuanto) {
        if (entrada != null) pasar(cuanto > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean keyPressed(int tecla, int codigo, int extras) {
        switch (tecla) {
            case com.mojang.blaze3d.platform.InputConstants.KEY_LEFT -> pasar(-1);
            case com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT -> pasar(1);
            case com.mojang.blaze3d.platform.InputConstants.KEY_BACKSPACE -> volver();
            default -> {
                if (!minecraft.options.keyInventory.matches(tecla, codigo)) return super.keyPressed(tecla, codigo, extras);
                onClose();
            }
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
