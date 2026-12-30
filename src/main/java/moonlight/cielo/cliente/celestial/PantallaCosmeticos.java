package moonlight.cielo.cliente.celestial;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import moonlight.cielo.celestial.Cosmeticos;
import moonlight.cielo.celestial.Reliquias;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Dónde se ponen y se sacan las alas y el halo: la persona a un lado, y sus dos ranuras al otro. Se dibuja sin imágenes. */
public final class PantallaCosmeticos extends AbstractContainerScreen<Cosmeticos.Ranuras> {
    private static final int FONDO = 0xFF1B2145, HUECO = 0xFF0D1128, BORDE = 0xFFD9A94F, SOMBRA = 0xFF6E4E22, CASILLA = 0xFF2B3364, TINTA = 0xFFF4E7C3, SUAVE = 0xFF9FA8D6;
    private static final KeyMapping TECLA = new KeyMapping("key.moonlight_cielo.cosmeticos", InputConstants.Type.KEYSYM, InputConstants.KEY_K, "key.categories.inventory");

    public PantallaCosmeticos(Cosmeticos.Ranuras menu, Inventory suyo, Component titulo) {
        super(menu, suyo, titulo);
        titleLabelY = 5;
    }

    static void registrar(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent evento) -> evento.register(Cosmeticos.MENU.get(), PantallaCosmeticos::new));
        bus.addListener((RegisterKeyMappingsEvent evento) -> evento.register(TECLA));
    }

    private static void pedir() {
        PacketDistributor.sendToServer(new Cosmeticos.Abrir());
    }

    // ------------------------------------------------------------- dibujo

    @Override
    protected void renderBg(GuiGraphics pintor, float parcial, int ratonX, int ratonY) {
        int x = leftPos, y = topPos;
        pintor.fill(x, y, x + imageWidth, y + imageHeight, SOMBRA);
        pintor.fill(x + 1, y + 1, x + imageWidth - 1, y + imageHeight - 1, BORDE);
        pintor.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, FONDO);
        // La ventana con la persona.
        pintor.fill(x + 25, y + 16, x + 77, y + 76, BORDE);
        pintor.fill(x + 26, y + 17, x + 76, y + 75, HUECO);
        for (var ranura : menu.slots) {
            boolean suya = ranura.index < Cosmeticos.CUANTAS;
            pintor.fill(x + ranura.x - 1, y + ranura.y - 1, x + ranura.x + 17, y + ranura.y + 17, suya ? BORDE : SOMBRA);
            pintor.fill(x + ranura.x, y + ranura.y, x + ranura.x + 16, y + ranura.y + 16, suya ? HUECO : CASILLA);
            if (suya && !ranura.hasItem()) {
                // Vacía, se adivina qué va ahí.
                pintor.renderFakeItem(muestra(ranura.index), x + ranura.x, y + ranura.y);
                pintor.pose().pushPose();
                pintor.pose().translate(0, 0, 200);
                pintor.fill(x + ranura.x, y + ranura.y, x + ranura.x + 16, y + ranura.y + 16, 0xB80D1128);
                pintor.pose().popPose();
            }
        }
        InventoryScreen.renderEntityInInventoryFollowsMouse(pintor, x + 26, y + 17, x + 76, y + 75, 21, 0.0625F, ratonX, ratonY, minecraft.player);
    }

    private static ItemStack muestra(int cual) {
        return new ItemStack(cual == Cosmeticos.ALAS ? Reliquias.ALAS.get() : Reliquias.HALO.get());
    }

    @Override
    protected void renderLabels(GuiGraphics pintor, int ratonX, int ratonY) {
        pintor.drawString(font, title, titleLabelX, titleLabelY, TINTA, false);
        for (int n = 0; n < Cosmeticos.CUANTAS; n++)
            pintor.drawString(font, Component.translatable("menu.moonlight_cielo.ranura_" + (n == Cosmeticos.ALAS ? "alas" : "halo")), Cosmeticos.Ranuras.LUGAR[n][0] + 22, Cosmeticos.Ranuras.LUGAR[n][1] + 4, TINTA, false);
        var dice = font.split(Component.translatable("menu.moonlight_cielo.solo_lucen"), 78);
        for (int n = 0; n < Math.min(2, dice.size()); n++) pintor.drawString(font, dice.get(n), 90, 61 + n * 9, SUAVE, false);
    }

    @Override
    public void render(GuiGraphics pintor, int ratonX, int ratonY, float parcial) {
        super.render(pintor, ratonX, ratonY, parcial);
        renderTooltip(pintor, ratonX, ratonY);
        if (hoveredSlot != null && hoveredSlot.index < Cosmeticos.CUANTAS && !hoveredSlot.hasItem() && menu.getCarried().isEmpty())
            pintor.renderComponentTooltip(font, List.of(muestra(hoveredSlot.index).getHoverName(), Component.translatable("menu.moonlight_cielo.vacia").withStyle(net.minecraft.ChatFormatting.GRAY)), ratonX, ratonY);
    }

    @Override
    public boolean keyPressed(int tecla, int codigo, int extras) {
        if (TECLA.matches(tecla, codigo)) {
            onClose();
            return true;
        }
        return super.keyPressed(tecla, codigo, extras);
    }

    // ------------------------------------------------------------- cómo se llega

    /** Un botón chico en la esquina de la ventana del inventario. Sigue a la pantalla cuando el libro de recetas la corre. */
    private static final class Boton extends AbstractButton {
        private final AbstractContainerScreen<?> donde;

        Boton(AbstractContainerScreen<?> donde) {
            super(0, 0, 12, 12, Component.translatable("menu.moonlight_cielo.cosmeticos"));
            this.donde = donde;
            setTooltip(Tooltip.create(Component.translatable("menu.moonlight_cielo.cosmeticos").append(" [").append(TECLA.getTranslatedKeyMessage()).append("]")));
            acomodar();
        }

        private void acomodar() {
            boolean creativo = donde instanceof CreativeModeInventoryScreen;
            setPosition(donde.getGuiLeft() + (creativo ? 94 : 63), donde.getGuiTop() + (creativo ? 37 : 65));
            visible = !(donde instanceof CreativeModeInventoryScreen suyo) || suyo.isInventoryOpen();
        }

        @Override
        public void onPress() {
            pedir();
        }

        @Override
        protected void renderWidget(GuiGraphics pintor, int ratonX, int ratonY, float parcial) {
            pintor.fill(getX(), getY(), getX() + 12, getY() + 12, isHoveredOrFocused() ? TINTA : BORDE);
            pintor.fill(getX() + 1, getY() + 1, getX() + 11, getY() + 11, FONDO);
            var pose = pintor.pose();
            pose.pushPose();
            pose.translate(getX() + 1, getY() + 1, 0);
            pose.scale(0.625F, 0.625F, 1);
            pintor.renderFakeItem(muestra(Cosmeticos.ALAS), 0, 0);
            pose.popPose();
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput dice) {
            defaultButtonNarrationText(dice);
        }
    }

    public static final class Eventos {
        private Eventos() {}

        @SubscribeEvent
        static void abre(ScreenEvent.Init.Post evento) {
            if (evento.getScreen() instanceof InventoryScreen || evento.getScreen() instanceof CreativeModeInventoryScreen) evento.addListener(new Boton((AbstractContainerScreen<?>) evento.getScreen()));
        }

        @SubscribeEvent
        static void antes(ScreenEvent.Render.Pre evento) {
            for (var algo : evento.getScreen().children()) if (algo instanceof Boton boton) boton.acomodar();
        }

        @SubscribeEvent
        static void tecla(ClientTickEvent.Post evento) {
            while (TECLA.consumeClick()) if (Minecraft.getInstance().player != null && Minecraft.getInstance().screen == null) pedir();
        }
    }
}
