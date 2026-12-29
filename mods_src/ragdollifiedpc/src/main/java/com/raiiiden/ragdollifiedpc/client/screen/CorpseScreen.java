package com.raiiiden.ragdollifiedpc.client.screen;

import com.raiiiden.ragdollifiedpc.compat.RummageCompat;
import com.raiiiden.ragdollifiedpc.menu.CorpseMenu;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class CorpseScreen extends AbstractContainerScreen<CorpseMenu> {
    private static final int PANEL_BG = -3750202;
    private static final int PANEL_LIGHT = -1;
    private static final int PANEL_DARK = -11184811;
    private static final int SLOT_BG = -7631989;
    private static final int BEVEL_DARK = -13158601;
    private static final int BEVEL_LIGHT = -1;
    private static final int LOCK_SCRIM = -1441129958;
    private static final int LOCK_BORDER = -12632257;
    private static final int LOCK_ICON = -2039584;
    private Button takeAllButton;
    private Button swapButton;

    public CorpseScreen(CorpseMenu menu, Inventory playerInv, Component title) {
        super(menu, playerInv, title);
        this.imageWidth = menu.getImageWidth();
        this.imageHeight = menu.getImageHeight();
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = menu.getCorpseInventoryLabelY();
    }

    protected void init() {
        super.init();
        int h = ((CorpseMenu)this.menu).getButtonHeight();
        int y = this.topPos + ((CorpseMenu)this.menu).getButtonRowY();
        Button swap = Button.builder(Component.literal("Swap"), b -> this.press(1)).bounds(0, y, this.font.width("Swap") + 10, h).build();
        Button takeAll = Button.builder(Component.literal("Take All"), b -> this.press(0))
            .bounds(0, y, this.font.width("Take All") + 10, h)
            .build();
        swap.setX(this.leftPos + this.imageWidth - 6 - swap.getWidth());
        takeAll.setX(swap.getX() - 3 - takeAll.getWidth());
        this.addRenderableWidget(takeAll);
        this.addRenderableWidget(swap);
        this.takeAllButton = takeAll;
        this.swapButton = swap;
    }

    private void press(int buttonId) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(((CorpseMenu)this.menu).containerId, buttonId);
        }
    }

    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        drawPanel(g, x, y, this.imageWidth, this.imageHeight);
        if (((CorpseMenu)this.menu).getCurioDividerY() >= 0) {
            drawDivider(g, x, y + ((CorpseMenu)this.menu).getCurioDividerY(), this.imageWidth);
        }

        drawDivider(g, x, y + ((CorpseMenu)this.menu).getEquipDividerY(), this.imageWidth);
        drawDivider(g, x, y + ((CorpseMenu)this.menu).getPlayerDividerY(), this.imageWidth);

        for (Slot slot : ((CorpseMenu)this.menu).slots) {
            drawSlot(g, x + slot.x, y + slot.y);
        }
    }

    private static void drawPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, -3750202);
        g.fill(x, y, x + w, y + 1, -1);
        g.fill(x, y, x + 1, y + h, -1);
        g.fill(x + w - 1, y, x + w, y + h, -11184811);
        g.fill(x, y + h - 1, x + w, y + h, -11184811);
    }

    private static void drawDivider(GuiGraphics g, int x, int dy, int w) {
        g.fill(x + 7, dy, x + w - 7, dy + 1, -13158601);
        g.fill(x + 7, dy + 1, x + w - 7, dy + 2, -1);
    }

    private static void drawSlot(GuiGraphics g, int sx, int sy) {
        g.fill(sx - 1, sy - 1, sx + 17, sy, -13158601);
        g.fill(sx - 1, sy - 1, sx, sy + 17, -13158601);
        g.fill(sx - 1, sy + 16, sx + 17, sy + 17, -1);
        g.fill(sx + 16, sy - 1, sx + 17, sy + 17, -1);
        g.fill(sx, sy, sx + 16, sy + 16, -7631989);
    }

    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        int max = this.imageWidth - this.titleLabelX * 2;
        Component name = this.title;
        if (this.font.width(name) > max) {
            name = Component.literal(this.font.plainSubstrByWidth(name.getString(), max - this.font.width("...")) + "...");
        }

        g.drawString(this.font, name, this.titleLabelX, this.titleLabelY, 4210752, false);
        g.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, 4210752, false);
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean locked = RummageCompat.isBulkLootLockedClient(((CorpseMenu)this.menu).getCorpseSlotCount());
        if (this.takeAllButton != null) {
            this.takeAllButton.active = !locked;
        }

        if (this.swapButton != null) {
            this.swapButton.active = !locked;
        }

        this.renderBackground(g);
        super.render(g, mouseX, mouseY, partialTick);
        if (locked) {
            drawLockOverlay(g, this.takeAllButton);
            drawLockOverlay(g, this.swapButton);
        }

        this.renderTooltip(g, mouseX, mouseY);
        if (locked && (isOver(this.takeAllButton, mouseX, mouseY) || isOver(this.swapButton, mouseX, mouseY))) {
            g.renderTooltip(
                this.font,
                List.of(
                    Component.translatable("gui.ragdollifiedpc.corpse.locked").getVisualOrderText(), Component.translatable("gui.ragdollifiedpc.corpse.locked.desc").getVisualOrderText()
                ),
                mouseX,
                mouseY
            );
        }
    }

    private static boolean isOver(Button button, int mouseX, int mouseY) {
        return button != null
            && mouseX >= button.getX()
            && mouseX < button.getX() + button.getWidth()
            && mouseY >= button.getY()
            && mouseY < button.getY() + button.getHeight();
    }

    private static void drawLockOverlay(GuiGraphics g, Button button) {
        if (button != null) {
            int x = button.getX();
            int y = button.getY();
            int w = button.getWidth();
            int h = button.getHeight();
            g.fill(x, y, x + w, y + h, -1441129958);
            g.fill(x, y, x + w, y + 1, -12632257);
            g.fill(x, y + h - 1, x + w, y + h, -12632257);
            g.fill(x, y, x + 1, y + h, -12632257);
            g.fill(x + w - 1, y, x + w, y + h, -12632257);
            drawPadlock(g, x + (w - 5) / 2, y + (h - 7) / 2);
        }
    }

    private static void drawPadlock(GuiGraphics g, int x, int y) {
        g.fill(x + 1, y, x + 4, y + 1, -2039584);
        g.fill(x + 1, y + 1, x + 2, y + 3, -2039584);
        g.fill(x + 3, y + 1, x + 4, y + 3, -2039584);
        g.fill(x, y + 3, x + 5, y + 7, -2039584);
    }
}
