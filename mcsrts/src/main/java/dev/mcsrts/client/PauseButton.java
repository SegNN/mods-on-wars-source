package dev.mcsrts.client;

import dev.mcsrts.McsRts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = McsRts.MOD_ID, value = Dist.CLIENT)
public final class PauseButton {
    private static final int HEIGHT = 16;
    private static final int GAP = 3;
    private static final int EDGE_MARGIN = 2;
    private static Rect2i lastRect;
    private static Screen lastScreen;

    private PauseButton() {
    }

    @SubscribeEvent
    public static void onDraw(ScreenEvent.Render.Post event) {
        Screen screen = event.getScreen();
        if (screen instanceof PauseScreen && screen.children().size() >= 4) {
            UiTheme.ensureLoaded();
            String label = Component.translatable("mcsrts.settings.open").getString();
            Rect2i rect = findSlot(screen, UiTheme.textWidth(label) + 14);
            lastRect = rect;
            lastScreen = screen;

            GuiGraphics gui = event.getGuiGraphics();
            int x = rect.getX();
            int y = rect.getY();
            int w = rect.getWidth();
            UiTheme.drawCard(gui, x, y, w, HEIGHT);
            if (rect.contains(event.getMouseX(), event.getMouseY())) {
                UiTheme.fillRounded(gui, x + 1, y + 1, w - 2, 13, UiTheme.TAB_OFF);
            }
            UiTheme.drawText(gui, label, x + (w - UiTheme.textWidth(label)) / 2, y + 4, UiTheme.INK);
        }
    }

    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() == 0
                && event.getScreen() == lastScreen
                && lastRect != null
                && lastRect.contains((int) event.getMouseX(), (int) event.getMouseY())) {
            event.setCanceled(true);
            Minecraft.getInstance().setScreen(new RtsSettingsScreen(event.getScreen()));
            UiTheme.playSound("card_open", 1.0F);
        }
    }

    private static Rect2i findSlot(Screen screen, int minWidth) {
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget widget && widget.getClass().getName().startsWith("quista.mcs.")) {
                int w = Math.max(widget.getWidth(), minWidth);
                int centeredX = widget.getX() + (widget.getWidth() - w) / 2;
                int rightX = widget.getX() + widget.getWidth() + GAP;
                Rect2i[] candidates = new Rect2i[]{
                        new Rect2i(centeredX, widget.getY() + widget.getHeight() + GAP, w, HEIGHT),
                        new Rect2i(centeredX, widget.getY() - HEIGHT - GAP, w, HEIGHT),
                        new Rect2i(rightX, widget.getY(), w, HEIGHT),
                        new Rect2i(widget.getX() - w - GAP, widget.getY(), w, HEIGHT)
                };
                for (Rect2i candidate : candidates) {
                    if (fits(screen, candidate)) {
                        return candidate;
                    }
                }
            }
        }
        return new Rect2i(screen.width - minWidth - 8, screen.height - HEIGHT - 8, minWidth, HEIGHT);
    }

    private static boolean fits(Screen screen, Rect2i rect) {
        int x1 = rect.getX();
        int y1 = rect.getY();
        int x2 = x1 + rect.getWidth();
        int y2 = y1 + rect.getHeight();
        if (x1 < EDGE_MARGIN || y1 < EDGE_MARGIN || x2 > screen.width - EDGE_MARGIN || y2 > screen.height - EDGE_MARGIN) {
            return false;
        }
        for (GuiEventListener child : screen.children()) {
            if (child instanceof AbstractWidget widget && widget.visible) {
                if (x1 < widget.getX() + widget.getWidth()
                        && widget.getX() < x2
                        && y1 < widget.getY() + widget.getHeight()
                        && widget.getY() < y2) {
                    return false;
                }
            }
        }
        return true;
    }
}
