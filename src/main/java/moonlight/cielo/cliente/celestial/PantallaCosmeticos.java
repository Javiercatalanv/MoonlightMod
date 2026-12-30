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

/** Dónde se ponen y se sacan las alas, el halo y la corona: la persona a un lado, y sus ranuras al otro. El fondo es de Arte 17-20, con sus tres ranuras. */
public final class PantallaCosmeticos extends AbstractContainerScreen<Cosmeticos.Ranuras> {
    private static final int VELO = 0xB81A1430, TINTA = 0xFFF4E7C3;
    private static final net.minecraft.resources.ResourceLocation FONDO = imagen("fondo"), BOTON = imagen("boton"), BOTON_ACTIVO = imagen("boton_activo");
    /** La tercera ranura ocupa el lugar donde esto iba escrito: ahora se lee al pasar por encima. */
    private static final Component SOLO_LUCEN = Component.translatable("menu.moonlight_cielo.solo_lucen").withStyle(net.minecraft.ChatFormatting.BLUE);
    private static final KeyMapping TECLA = new KeyMapping("key.moonlight_cielo.cosmeticos", InputConstants.Type.KEYSYM, InputConstants.KEY_K, "key.categories.inventory");

    public PantallaCosmeticos(Cosmeticos.Ranuras menu, Inventory suyo, Component titulo) {
        super(menu, suyo, titulo);
        // La esquina del marco lleva una estrella.
        titleLabelX = 12;
        titleLabelY = 6;
    }

    private static net.minecraft.resources.ResourceLocation imagen(String cual) {
        return moonlight.cielo.MoonLightCielo.id("textures/gui/cosmeticos/" + cual + ".png");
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
        pintor.blit(FONDO, x, y, 0, 0, imageWidth, imageHeight, 176, 166);
        for (var ranura : menu.slots) {
            if (ranura.index >= Cosmeticos.CUANTAS || ranura.hasItem()) continue;
            // Vacía, se adivina qué va ahí.
            pintor.renderFakeItem(muestra(ranura.index), x + ranura.x, y + ranura.y);
            pintor.pose().pushPose();
            pintor.pose().translate(0, 0, 200);
            pintor.fill(x + ranura.x, y + ranura.y, x + ranura.x + 16, y + ranura.y + 16, VELO);
            pintor.pose().popPose();
        }
        InventoryScreen.renderEntityInInventoryFollowsMouse(pintor, x + 26, y + 17, x + 76, y + 75, 21, 0.0625F, ratonX, ratonY, minecraft.player);
    }

    private static ItemStack muestra(int cual) {
        return new ItemStack(cual == Cosmeticos.ALAS ? Reliquias.ALAS.get() : cual == Cosmeticos.HALO ? Reliquias.HALO.get() : Reliquias.CORONA.get());
    }

    @Override
    protected void renderLabels(GuiGraphics pintor, int ratonX, int ratonY) {
        pintor.drawString(font, title, titleLabelX, titleLabelY, TINTA, false);
        for (int n = 0; n < Cosmeticos.CUANTAS; n++)
            pintor.drawString(font, Component.translatable("menu.moonlight_cielo.ranura_" + List.of("alas", "halo", "corona").get(n)), Cosmeticos.Ranuras.LUGAR[n][0] + 22, Cosmeticos.Ranuras.LUGAR[n][1] + 4, TINTA, false);
    }

    @Override
    public void render(GuiGraphics pintor, int ratonX, int ratonY, float parcial) {
        super.render(pintor, ratonX, ratonY, parcial);
        renderTooltip(pintor, ratonX, ratonY);
        if (hoveredSlot != null && hoveredSlot.index < Cosmeticos.CUANTAS && !hoveredSlot.hasItem() && menu.getCarried().isEmpty())
            pintor.renderComponentTooltip(font, List.of(muestra(hoveredSlot.index).getHoverName(), Component.translatable("menu.moonlight_cielo.vacia").withStyle(net.minecraft.ChatFormatting.GRAY), SOLO_LUCEN), ratonX, ratonY);
        else if (isHovering(26, 17, 50, 58, ratonX, ratonY) && menu.getCarried().isEmpty()) pintor.renderTooltip(font, SOLO_LUCEN, ratonX, ratonY);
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
            pintor.blit(isHoveredOrFocused() ? BOTON_ACTIVO : BOTON, getX(), getY(), 0, 0, 12, 12, 12, 12);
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
