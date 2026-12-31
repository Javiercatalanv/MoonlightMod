package moonlight.cielo.cliente;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import moonlight.cielo.MoonLightCielo;
import moonlight.cielo.castillo.Castillos;
import moonlight.cielo.castillo.MoonKing;
import moonlight.cielo.castillo.MoonKnight;
import moonlight.cielo.cliente.celestial.DibujoLibro;
import moonlight.cielo.libro.Entrada;
import moonlight.cielo.libro.Entrada.Seccion;
import moonlight.cielo.logica.GiroLibro;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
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
import org.joml.Matrix4f;

/**
 * El grimorio abierto: índice de secciones, capítulos de una sección y el capítulo. Se abre y se cierra en volumen, y entre un lugar y
 * otro pasa una hoja de verdad: lo escrito se dibuja una vez aparte y se dobla con ella. Qué está abierto lo dice el servidor.
 */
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
    private static final float ABRIR = DibujoLibro.ABRE;
    /** Las páginas aparecen sobre el modelo ya abierto, sin salto. */
    private static final float ASIENTA = 3;
    /** Hasta dónde llega el papel, desde el lomo, y cuánto marco queda arriba y abajo. */
    private static final int PAPEL = 140, MARCO = 8;

    /** Dónde está abierto. La gema es la que se está leyendo en «Ocho noches», o -1. */
    private record Lugar(Seccion seccion, Entrada entrada, int pliego, int gema) {
        static final Lugar INDICE = new Lugar(null, null, 0, -1);

        /** El orden del libro: el índice, y después cada sección con sus capítulos. */
        int orden() {
            return seccion == null ? -1 : seccion.ordinal() * 100_000 + (entrada == null ? 0 : (entrada.ordinal() + 1) * 1000) + pliego;
        }
    }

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
    private final boolean vencio, ultimoPliego;
    private final int relatos;
    /** Cuánto lleva escribiéndose la firma del último pliego. Una sola vez por cada vez que se abre el libro. */
    private float tintaFinal;
    /** Las gemas leídas, un bit por cada una. */
    private int gemas;
    private SimpleSoundInstance suena;
    private final List<Zona> zonas = new ArrayList<>();
    private final Map<Entrada, LivingEntity> criaturas = new HashMap<>();
    /** El texto ya repartido: la primera página es más corta, por el dibujo. */
    private final Map<Entrada, List<List<FormattedCharSequence>>> repartidos = new HashMap<>();
    private final GiroLibro<Lugar> giro;
    /** Los dos pliegos de la hoja que se dobla, dibujados aparte. */
    private final TextureTarget[] hojasAparte = new TextureTarget[2];
    private boolean dibujadas;
    private float abriendo;
    private int x0;
    private int y0;

    public LibroPantalla(int hojas, boolean santuario) {
        this(hojas, santuario, false, 0, 0);
    }

    public LibroPantalla(int hojas, boolean santuario, boolean vencio, int gemas, int relatos) {
        super(Component.translatable("item.moonlight_cielo.libro_moonlight"));
        this.hojas = hojas;
        this.santuario = santuario;
        this.vencio = vencio;
        this.relatos = vencio ? relatos & 7 : 0;
        this.ultimoPliego = (this.relatos & 4) != 0;
        this.gemas = gemas;
        var entrada = ultimaEntrada != null && ultimaEntrada.abierta(hojas, santuario, vencio) ? ultimaEntrada : null;
        giro = new GiroLibro<>(new Lugar(ultimaSeccion, entrada, 0, -1), (de, a) -> Integer.compare(a.orden(), de.orden()));
    }

    /** También cuando cambia el tamaño o la escala: lo dibujado aparte ya no sirve, y se queda en lo último confirmado. */
    @Override
    protected void init() {
        x0 = (width - ANCHO) / 2;
        y0 = (height - ALTO) / 2;
        repartidos.clear();
        giro.corta();
        soltar();
    }

    /** Quien pidió menos efectos en la pantalla no ve ni el modelo ni las hojas doblándose. */
    private boolean conMovimiento() {
        return minecraft.options.screenEffectScale().get() > 0;
    }

    /** Abre un lugar del libro. Sin sección va al índice; sin capítulo, a la lista de la sección. */
    public void ir(Seccion aSeccion, Entrada aEntrada) {
        // La pantalla nunca muestra algo que el servidor no dijo que estaba abierto.
        if (aEntrada != null && !aEntrada.abierta(hojas, santuario, vencio)) return;
        mover(aca -> new Lugar(aSeccion, aEntrada, 0, -1));
    }

    private void mover(UnaryOperator<Lugar> orden) {
        boolean abierto = abriendo >= ABRIR, andaba = giro.anda();
        if (!abierto) abriendo = ABRIR;
        if (!giro.pedir(orden)) return;
        if (!abierto || !conMovimiento()) {
            var va = giro.va();
            if (va != null) giro.pon(va);
        } else if (!andaba) dibujadas = false;
        sonar();
        recordar();
    }

    private void recordar() {
        ultimaSeccion = giro.aqui().seccion();
        ultimaEntrada = giro.aqui().entrada();
    }

    private void sonar() {
        if (minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
    }

    private List<List<FormattedCharSequence>> paginas(Entrada entrada) {
        return repartidos.computeIfAbsent(entrada, cual -> {
            var paginas = new ArrayList<List<FormattedCharSequence>>();
            for (var renglon : font.split(Component.translatable(cual.clave() + ".texto"), HOJA)) {
                boolean llena = paginas.isEmpty() || paginas.getLast().size() >= (paginas.size() == 1 ? RENGLONES_PRIMERA : RENGLONES);
                // Una página no empieza con un renglón vacío.
                if (llena && font.width(renglon) == 0) continue;
                if (llena) paginas.add(new ArrayList<>());
                paginas.getLast().add(renglon);
            }
            return paginas;
        });
    }

    public int pliegos(Entrada entrada) {
        if (entrada == null || entrada == Entrada.OCHO_NOCHES) return 1;
        return Math.max(1, (paginas(entrada).size() + 1) / 2)
            + (entrada == Entrada.NOVENA_NOCHE ? Integer.bitCount(relatos) : 0);
    }

    private void pasar(int cuantos) {
        mover(aca -> new Lugar(aca.seccion(), aca.entrada(), Mth.clamp(aca.pliego() + cuantos, 0, pliegos(aca.entrada()) - 1), aca.gema()));
    }

    private void volver() {
        mover(aca -> aca.entrada() != null ? new Lugar(aca.seccion(), null, 0, -1) : Lugar.INDICE);
    }

    // ------------------------------------------------------------- dibujo

    @Override
    public void render(GuiGraphics pintor, int ratonX, int ratonY, float parcial) {
        super.render(pintor, ratonX, ratonY, parcial);
        zonas.clear();
        if (abriendo < ABRIR + ASIENTA) {
            abriendo += DibujoLibro.reloj.get();
            if (!conMovimiento()) {
                if (abriendo < ABRIR) tapa(pintor);
                else abriendo = ABRIR + ASIENTA;
            } else if (abriendo < ABRIR + ASIENTA) DibujoLibro.abriendo(pintor, width / 2F, height / 2F, Math.min(abriendo, ABRIR));
            if (abriendo < ABRIR) return;
            float falta = Mth.clamp((abriendo - ABRIR) / ASIENTA, 0, 1);
            pintor.flush();
            pintor.pose().pushPose();
            pintor.pose().translate(0, 0, falta < 1 ? 320 : 0);
            RenderSystem.enableBlend();
            pintor.setColor(1, 1, 1, falta);
            contenido(pintor, giro.aqui(), true, ratonX, ratonY);
            pintor.flush();
            pintor.setColor(1, 1, 1, 1);
            pintor.pose().popPose();
            return;
        }
        if (giro.anda() && dibujadas) {
            boolean seguia = giro.espera();
            if (giro.avanza(DibujoLibro.reloj.get())) recordar();
            // Si había otra orden, esa hoja es otra y hay que dibujarla.
            if (seguia && !giro.espera()) dibujadas = false;
        }
        if (giro.anda()) girando(pintor);
        else contenido(pintor, giro.aqui(), true, ratonX, ratonY);
    }

    @Override
    public void onClose() {
        float hasta = Math.min(abriendo, ABRIR);
        boolean encima = minecraft.level != null && conMovimiento();
        super.onClose();
        if (encima) DibujoLibro.cerrar(hasta);
    }

    @Override
    public void removed() {
        recordar();
        giro.corta();
        soltar();
        super.removed();
    }

    private void soltar() {
        for (int n = 0; n < hojasAparte.length; n++) {
            if (hojasAparte[n] != null) hojasAparte[n].destroyBuffers();
            hojasAparte[n] = null;
        }
        dibujadas = false;
    }

    // ------------------------------------------------------------- la hoja que se dobla

    /** Dibuja ese pliego aparte, igual que se vería en la pantalla: cada punto queda en el mismo lugar y no hay que convertir nada. */
    private void aparte(GuiGraphics pintor, Lugar cual, int n) {
        var ventana = minecraft.getWindow();
        var hoja = hojasAparte[n];
        if (hoja == null) hoja = hojasAparte[n] = new TextureTarget(ventana.getWidth(), ventana.getHeight(), true, Minecraft.ON_OSX);
        hoja.setClearColor(0, 0, 0, 0);
        hoja.clear(Minecraft.ON_OSX);
        hoja.bindWrite(true);
        contenido(pintor, cual, false, -1, -1);
        pintor.flush();
    }

    private void girando(GuiGraphics pintor) {
        Lugar de = giro.aqui(), a = giro.va();
        // Lo que queda a la izquierda es lo de antes en el libro, y a la derecha lo que sigue. La hoja lleva la derecha de uno por
        // delante y la izquierda del otro por detrás, vaya hacia donde vaya.
        Lugar izquierda = giro.lado() > 0 ? de : a, derecha = giro.lado() > 0 ? a : de;
        pintor.flush();
        if (!dibujadas) {
            try {
                aparte(pintor, izquierda, 0);
                aparte(pintor, derecha, 1);
            } finally {
                minecraft.getMainRenderTarget().bindWrite(true);
            }
            dibujadas = true;
        }
        int lomo = x0 + ANCHO / 2;
        pintor.enableScissor(x0, y0, lomo, y0 + ALTO);
        contenido(pintor, izquierda, a == izquierda, -1, -1);
        pintor.disableScissor();
        pintor.enableScissor(lomo, y0, x0 + ANCHO, y0 + ALTO);
        contenido(pintor, derecha, a == derecha, -1, -1);
        pintor.disableScissor();
        var puntos = DibujoLibro.doblez(giro.lado(), giro.t());
        // La sombra de la hoja sobre lo que tapa.
        float canto = puntos[DibujoLibro.PARTES][0], alto = 0;
        for (var p : puntos) alto = Math.max(alto, p[1]);
        pintor.pose().pushPose();
        pintor.pose().translate(0, 0, 200);
        for (int n = 0; n < 4; n++) {
            int hasta = lomo + Math.round((canto + Math.signum(canto) * n * 0.03F) * PAPEL);
            hasta = Mth.clamp(hasta, lomo - PAPEL, lomo + PAPEL);
            pintor.fill(Math.min(lomo, hasta), y0 + MARCO, Math.max(lomo, hasta), y0 + ALTO - MARCO, (int) (22 * Math.min(1, alto * 1.5F)) << 24 | 0x1B1030);
        }
        pintor.flush();
        doblada(pintor.pose().last().pose(), puntos, lomo);
        pintor.pose().popPose();
    }

    private void doblada(Matrix4f lugar, float[][] puntos, int lomo) {
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.disableBlend();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        float medio = y0 + ALTO / 2F, mitad = ALTO / 2F - MARCO;
        for (int n = 0; n < DibujoLibro.PARTES; n++) {
            float[] p = puntos[n], q = puntos[n + 1];
            boolean frente = q[0] >= p[0];
            // De canto se ve más oscura.
            float largo = (float) Math.hypot(q[0] - p[0], q[1] - p[1]), luz = 0.72F + 0.28F * Math.abs(q[0] - p[0]) / Math.max(1e-4F, largo);
            int gris = Mth.clamp((int) (255 * luz), 0, 255), color = 0xFF000000 | gris << 16 | gris << 8 | gris;
            RenderSystem.setShaderTexture(0, hojasAparte[frente ? 0 : 1].getColorTextureId());
            var pincel = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int k = 0; k < 4; k++) {
                boolean lejos = k == 1 || k == 2;
                var r = lejos ? q : p;
                float cual = (n + (lejos ? 1 : 0)) / (float) DibujoLibro.PARTES, arriba = k < 2 ? -1 : 1;
                // Lo que se levanta se acerca a quien mira.
                float cerca = 1 + r[1] * 0.16F;
                float deX = lomo + (frente ? 1 : -1) * cual * PAPEL, deY = medio + arriba * mitad;
                pincel.addVertex(lugar, lomo + r[0] * PAPEL * cerca, medio + arriba * mitad * cerca, 1 + r[1] * 60).setUv(deX / width, 1 - deY / height).setColor(color);
            }
            BufferUploader.drawWithShader(pincel.buildOrThrow());
        }
        RenderSystem.enableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    // ------------------------------------------------------------- lo escrito

    /** Un pliego entero. `toca` dice si lo que hay en él se puede tocar ahora. */
    private void contenido(GuiGraphics pintor, Lugar cual, boolean toca, int ratonX, int ratonY) {
        anota = toca;
        RenderSystem.enableBlend();
        pintor.blit(PAGINAS, x0, y0, ANCHO, ALTO, 0, 0, ANCHO, ALTO, ANCHO, ALTO);
        if (cual.entrada() != null) capitulo(pintor, cual, ratonX, ratonY);
        else if (cual.seccion() != null) lista(pintor, cual.seccion(), ratonX, ratonY);
        else indice(pintor, ratonX, ratonY);
        if (cual.seccion() != null) {
            boton(pintor, ratonX, ratonY, x0 + IZQUIERDA - 4, y0 + ALTO - 24, 46, Component.literal("« ").append(Component.translatable("libro.moonlight_cielo.volver")), this::volver);
        }
    }

    /** Si lo que se está dibujando se puede tocar. */
    private boolean anota;

    private void zona(Zona cual) {
        if (anota) zonas.add(cual);
    }

    private static ResourceLocation lamina(String cual) {
        return MoonLightCielo.id("textures/gui/grimorio/" + cual + ".png");
    }

    /** Falso si no hay una lámina con ese nombre. */
    private boolean lamina(GuiGraphics pintor, String cual, int x, int y, int ancho, int alto) {
        if (!hayLamina.computeIfAbsent(cual, n -> minecraft.getResourceManager().getResource(lamina(n)).isPresent())) return false;
        RenderSystem.enableBlend();
        pintor.blit(lamina(cual), x, y, ancho, alto, 0, 0, ancho, alto, ancho, alto);
        return true;
    }

    private final Map<String, Boolean> hayLamina = new HashMap<>();

    /** La tapa plana, para quien pidió menos movimiento: se corre hacia el lomo antes de abrirse. */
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
        lamina(pintor, "indice", x0 + 24, y0 + 20, 108, 72);
        centrado(pintor, Component.literal("MoonLight"), x + HOJA / 2, y0 + 102, TITULO);
        centrado(pintor, Component.translatable("libro.moonlight_cielo.hojas", hojas, Entrada.HOJAS), x + HOJA / 2, y0 + 118, SUAVE);
        pintor.fill(x + 13, y0 + 133, x + 103, y0 + 137, 0xFFCFC9E4);
        pintor.fill(x + 13, y0 + 133, x + 13 + 90 * hojas / Entrada.HOJAS, y0 + 137, 0xFF4F7FD9);
        int y = y0 + ARRIBA;
        pintor.drawString(font, Component.translatable("libro.moonlight_cielo.indice"), x0 + DERECHA, y, TITULO, false);
        y += 15;
        for (var cual : Seccion.values()) {
            renglon(pintor, ratonX, ratonY, y, cual.icono(), Component.translatable(cual.clave()), TINTA, () -> ir(cual, null));
            y += 23;
        }
    }

    private void lista(GuiGraphics pintor, Seccion seccion, int ratonX, int ratonY) {
        int x = x0 + IZQUIERDA;
        if (!lamina(pintor, "seccion_" + seccion.name().toLowerCase(java.util.Locale.ROOT), x0 + 34, y0 + 19, 87, 58)) dibujo(pintor, seccion.icono(), x + HOJA / 2, y0 + 48, 3);
        int y = parrafo(pintor, Component.translatable(seccion.clave()), x, y0 + 82, TITULO);
        parrafo(pintor, Component.translatable(seccion.clave() + ".sobre"), x, y + 5, TINTA);
        y = y0 + ARRIBA;
        var suyas = seccion.entradas().stream().filter(cual -> cual.seNombra(vencio)).toList();
        // Con siete van un poco más juntas: si no, la última pisaría el borde.
        int paso = suyas.size() > 6 ? 21 : 23;
        for (var cual : suyas) {
            boolean abierta = cual.abierta(hojas, santuario, vencio);
            if (abierta) renglon(pintor, ratonX, ratonY, y, cual.icono(), Component.translatable(cual.clave()), TINTA, () -> ir(seccion, cual));
            else renglon(pintor, ratonX, ratonY, y, null, Component.translatable("libro.moonlight_cielo." + (cual.pideHoja ? "perdida" : "por_descubrir")), SUAVE, null);
            y += paso;
        }
    }

    /** Para las pruebas: si este libro trae el último pliego. */
    public boolean conUltimoPliego() {
        return ultimoPliego && pliegos(Entrada.NOVENA_NOCHE) > 1;
    }

    /** El último pliego de «La novena noche»: solo para quien venció y ya abrió las seis alas. La firma es de quien lee. */
    private void juramentoFinal(GuiGraphics g) {
        String k = "libro.moonlight_cielo.juramento.";
        int a = x0 + IZQUIERDA, b = x0 + DERECHA, y = y0 + ARRIBA;
        titulo(g, Component.translatable(k+"titulo"), a + 58, y);
        if (!lamina(g, "juramento_friso", a + 18, y + 11, 81, 36)) dibujo(g, moonlight.cielo.celestial.Reliquias.CORONA.get(), a+58, y+29, 1.8F);
        parrafo(g, Component.translatable(k+"izq"), a, y+52, TINTA);
        for (int i=0; i<9; i++) {
            int px=a+10+i*12, py=y+138-(int)(4*Math.sin(i*.79));
            g.fill(px-3,py,px+4,py+1,i==8?0xffaf6c27:0xff7a6486);
            g.fill(px-1,py-2,px+2,py,i==8?0xffca7838:0xff675282);
        }
        centrado(g,Component.translatable(k+"sombra"),b+58,y+2,0xff51316e);
        centrado(g,Component.translatable(k+"luz"),b+58,y+15,0xff975015);
        titulo(g,Component.translatable(k+"ambos"),b+58,y+30);
        parrafo(g,Component.translatable(k+"der"),b,y+48,TINTA);
        // La tinta corre cuando la hoja ya se asentó: durante el giro la taparía.
        if (anota && !giro.anda()) tintaFinal = conMovimiento() ? Math.min(24, tintaFinal + DibujoLibro.reloj.get()) : 24;
        float u = anota ? tintaFinal / 24F : 0F;
        int l = (int)(52*u*u*(3-2*u));
        g.fill(b+6,y+135,b+6+l,y+136,0xff64417e);
        g.fill(b+110-l,y+135,b+110,y+136,0xffba7735);
        if (u>=1 && minecraft.player != null) {
            String nombre = minecraft.player.getGameProfile().getName();
            int mitad = (nombre.length()+1)/2;
            var firma = Component.literal(nombre.substring(0,mitad)).withStyle(e -> e.withColor(0x51316e))
                .append(Component.literal(nombre.substring(mitad)).withStyle(e -> e.withColor(0x975015)));
            titulo(g,firma,b+58,y+123);
            titulo(g,Component.translatable(k+"fin"),b+58,y+140,HOJA-12);
        }
    }

    private void capitulo(GuiGraphics pintor, Lugar cual, int ratonX, int ratonY) {
        int x = x0 + IZQUIERDA, pliego = cual.pliego();
        var entrada = cual.entrada();
        if (entrada == Entrada.OCHO_NOCHES) {
            nochesYGemas(pintor, entrada, cual.gema(), ratonX, ratonY, x);
            return;
        }
        if (ultimoPliego && entrada == Entrada.NOVENA_NOCHE && pliego == pliegos(entrada) - 1) {
            juramentoFinal(pintor);
            boton(pintor, ratonX, ratonY, x0 + IZQUIERDA + HOJA - 16, y0 + ALTO - 24, 16, Component.literal("<"), () -> pasar(-1));
            return;
        }
        int extra = entrada == Entrada.NOVENA_NOCHE ? pliego - Math.max(1, (paginas(entrada).size()+1)/2) : -1;
        if (extra >= 0) {
            String id = extra == 0 && (relatos & 1) != 0 ? "farol_apagado" : "cuentas_del_rey";
            String k = "libro.moonlight_cielo." + id;
            if (!lamina(pintor, "entrada_" + id, x0+45, y0+18, 66, 44)) {
                var icono = MoonLightCielo.id("textures/item/logros/" + id + ".png");
                pintor.blit(icono, x+42, y0+23, 32, 32, 0, 0, 32, 32, 32, 32);
            }
            titulo(pintor, Component.translatable(k), x+58, y0+66);
            parrafo(pintor, Component.translatable(k+".izq"), x, y0+81, TINTA);
            parrafo(pintor, Component.translatable(k+".der"), x0+DERECHA, y0+ARRIBA, TINTA);
        } else if (pliego == 0) {
            if (entrada.criatura != null) criatura(pintor, entrada, x, ratonX, ratonY);
            else if (entrada == Entrada.COMO_LEER) lamina(pintor, "receta", x0 + 20, y0 + 18, 116, 42);
            else if (!lamina(pintor, "entrada_" + entrada.name().toLowerCase(java.util.Locale.ROOT), x0 + 45, y0 + 18, 66, 44)) dibujo(pintor, entrada.icono(), x + HOJA / 2, y0 + ARRIBA + 22, 2.5F);
            titulo(pintor, Component.translatable(entrada.clave()), x + HOJA / 2, y0 + ARRIBA + 52);
            columna(pintor, entrada, x, y0 + ARRIBA + 65, 0);
        } else {
            columna(pintor, entrada, x, y0 + ARRIBA, pliego * 2);
        }
        if (extra < 0) columna(pintor, entrada, x0 + DERECHA, y0 + ARRIBA, pliego * 2 + 1);
        int abajo = y0 + ALTO - 24, pliegos = pliegos(entrada);
        if (pliegos > 1) centrado(pintor, Component.literal(pliego + 1 + " / " + pliegos), x0 + DERECHA + HOJA / 2, abajo + 2, SUAVE);
        if (pliego > 0) boton(pintor, ratonX, ratonY, x0 + DERECHA, abajo, 16, Component.literal("<"), () -> pasar(-1));
        if (pliego < pliegos - 1) boton(pintor, ratonX, ratonY, x0 + DERECHA + HOJA - 16, abajo, 16, Component.literal(">"), () -> pasar(1));
    }

    private static final int GEMAS = 16, POR_FILA = 4, CELDA = 27, ICONO = 22;
    /** El nombre de una gema, de 0 a 15. */
    static Component gema(int cual) {
        return Component.translatable("gema.moonlight_cielo." + NOMBRES[cual]);
    }

    private static final String[] NOMBRES = {"verdad", "justicia", "guia", "valor", "vida", "amor", "memoria", "esperanza",
        "secreto", "perdon", "libertad", "refugio", "descanso", "duelo", "olvido", "regreso"};

    private static ResourceLocation iconoGema(int cual) {
        return MoonLightCielo.id(String.format(java.util.Locale.ROOT, "textures/item/logros/gema_%02d_%s.png", cual, NOMBRES[cual]));
    }

    /** Las dieciséis a la izquierda, y a la derecha lo que se dijo esa noche: la promesa y su respuesta. */
    private void nochesYGemas(GuiGraphics pintor, Entrada entrada, int gema, int ratonX, int ratonY, int x) {
        titulo(pintor, Component.translatable(entrada.clave()), x + HOJA / 2, y0 + ARRIBA);
        for (int n = 0; n < GEMAS; n++) {
            int cual = n, a = x + 4 + n % POR_FILA * CELDA, b = y0 + ARRIBA + 16 + n / POR_FILA * CELDA;
            var zona = new Zona(a, b, CELDA, CELDA, () -> leerGema(cual));
            zona(zona);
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
        // Con la hoja en el aire todavía no se lee nada.
        if (giro.anda()) return;
        var aca = giro.aqui();
        giro.pon(new Lugar(aca.seccion(), aca.entrada(), aca.pliego(), cual));
        gemas |= 1 << cual;
        var sonidos = minecraft.getSoundManager();
        // Una a la vez: la última corta la anterior.
        if (suena != null) sonidos.stop(suena);
        suena = SimpleSoundInstance.forUI(moonlight.cielo.Sonidos.GEMAS.get(cual).get(), 1, 0.6F);
        sonidos.play(suena);
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new moonlight.cielo.Red.Gema(cual));
    }

    private void columna(GuiGraphics pintor, Entrada entrada, int x, int y, int cual) {
        var paginas = paginas(entrada);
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
        titulo(pintor, texto, x, y, HOJA);
    }

    private void titulo(GuiGraphics pintor, Component texto, int x, int y, int cabe) {
        float escala = Math.min(1, cabe / (float) font.width(texto));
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
        var zona = new Zona(x0 + DERECHA - 3, y, HOJA + 6, 20, hacer);
        if (hacer != null) {
            zona(zona);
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
        zona(zona);
        if (zona.tiene(ratonX, ratonY)) pintor.fill(x, y, x + ancho, y + 13, MARCA);
        pintor.drawString(font, texto, x + (ancho - font.width(texto)) / 2, y + 3, TITULO, false);
    }

    private void criatura(GuiGraphics pintor, Entrada entrada, int x, int ratonX, int ratonY) {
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
        if (abriendo >= ABRIR) pasar(cuanto > 0 ? -1 : 1);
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
