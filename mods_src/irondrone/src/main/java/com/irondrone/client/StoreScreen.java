package com.irondrone.client;

import com.irondrone.menu.StoreMenu;
import com.irondrone.registry.ModItems;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class StoreScreen extends AbstractContainerScreen<StoreMenu> {
    private static final int SUPPLY_Y = 86;
    private static final int INVENTORY_HEADER_Y = 135;
    private static final int SHEET = -16053493;
    private static final int LINE = -13882324;
    private static final int WELL_FILL = -15395563;
    private static final int WELL_LINE = -14342875;
    private static final int MID = -2368549;
    private final TabletControls ui = new TabletControls();
    private double shown;
    private boolean held;
    private int asked = -1;
    private long askedAt;

    public StoreScreen(StoreMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 235;
    }

    private static String tr(String key, Object... args) {
        return Component.translatable("screen.irondrone.store." + key, args).getString();
    }

    private double value() {
        if (this.held) {
            return this.shown;
        } else {
            if (this.asked >= 0 && (((StoreMenu)this.menu).range() == this.asked || Util.getMillis() - this.askedAt > 1500L)) {
                this.asked = -1;
            }

            return toValue(this.asked >= 0 ? this.asked : ((StoreMenu)this.menu).range());
        }
    }

    private void send() {
        this.held = false;
        this.asked = rangeOf(this.shown);
        this.askedAt = Util.getMillis();
        this.minecraft.gameMode.handleInventoryButtonClick(((StoreMenu)this.menu).containerId, this.asked / 16);
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        this.renderTooltip(g, mouseX, mouseY);
    }

    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        TabletSkin.px = 1.0F / (float)this.minecraft.getWindow().getGuiScale();
        this.ui.motion = true;
        this.ui.begin(mouseX, mouseY);
        float x = this.leftPos;
        float y = this.topPos;
        float w = this.imageWidth;
        float h = this.imageHeight;
        TabletSkin.shadow(g, x, y, w, h, 11.0F, 0.9F);
        TabletSkin.card(g, x, y, w, h, 11.0F, -16053493, -13882324);
        float cy = y + 14.0F;
        TabletSkin.round(g, x + 8.0F, cy - 8.0F, 16.0F, 16.0F, 5.0F, -15000805);
        TabletSkin.icon(g, "ammo", x + 16.0F, cy, 11.0F, -328966);
        int crates = 0;

        for (int i = 0; i < 27; i++) {
            ItemStack stack = ((Slot)((StoreMenu)this.menu).slots.get(i)).getItem();
            if (stack.is((Item)ModItems.AMMO_CRATE.get())) {
                crates += stack.getCount();
            }
        }

        String count = tr("crates", crates);
        float cw = Math.max(24.0F, TabletSkin.measure(count, 8.0F, true) + 12.0F);
        TabletSkin.round(g, x + w - 8.0F - cw, cy - 7.0F, cw, 14.0F, 7.0F, crates > 0 ? -328966 : -14408668);
        TabletSkin.center(g, count, x + w - 8.0F - cw / 2.0F, cy - 0.3F, 8.0F, crates > 0 ? -16185079 : -2368549, cw - 4.0F);
        TabletSkin.strong(g, this.title.getString(), x + 29.0F, cy - 0.3F, 9.0F, -328966, w - 29.0F - 8.0F - cw - 6.0F);

        for (Slot slot : ((StoreMenu)this.menu).slots) {
            TabletSkin.card(g, x + slot.x - 1.0F, y + slot.y - 1.0F, 18.0F, 18.0F, 4.0F, -15395563, -14342875);
        }

        for (int ix = 0; ix < 27; ix++) {
            Slot slot = (Slot)((StoreMenu)this.menu).slots.get(ix);
            if (!slot.hasItem()) {
                TabletSkin.icon(g, "ammo", x + slot.x + 8.0F, y + slot.y + 8.0F, 10.0F, -13948117);
            }
        }

        float sx = x + 8.0F;
        float sw = w - 16.0F;
        float top = y + 86.0F;
        TabletSkin.spaced(g, tr("supply").toUpperCase(Locale.ROOT), sx, top + 5.0F, 7.8F, -5526613, 0.9F, true);
        double v = this.value();
        TabletSkin.label(g, tr("reach"), sx, top + 17.0F, 8.6F, -2368549, 80.0F);
        TabletSkin.text(
            g,
            Component.translatable("gui.irondrone.map.scale", new Object[]{rangeOf(v)}).getString(),
            x + w - 8.0F,
            top + 17.0F,
            8.6F,
            -328966,
            1.0F,
            70.0F,
            true
        );
        this.ui.slider(g, sx + 4.0F, top + 27.0F, sw - 8.0F, v, at -> {
            this.held = true;
            this.shown = at;
        }, this::send);
        TabletSkin.label(g, tr("hint"), sx, top + 38.0F, 8.0F, -5526613, sw);
        TabletSkin.rule(g, sx, y + 135.0F - 3.0F, x + w - 8.0F, -14408668);
        TabletSkin.spaced(g, this.playerInventoryTitle.getString().toUpperCase(Locale.ROOT), sx, y + 135.0F + 5.0F, 7.8F, -5526613, 0.9F, true);
        g.flush();
    }

    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return this.ui.click(mouseX, mouseY, button) || super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        return this.ui.dragged(mouseX) || super.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return this.ui.release() || super.mouseReleased(mouseX, mouseY, button);
    }

    private static int rangeOf(double v) {
        int steps = 158;
        return 32 + (int)Math.round(v * steps) * 16;
    }

    private static double toValue(int range) {
        return Math.max(0.0, Math.min(1.0, (range - 32) / 2528.0));
    }
}
