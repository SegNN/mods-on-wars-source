package com.raiiiden.ragdollifiedpc.client.screen;

import com.raiiiden.ragdollifiedpc.item.CorpseCompassItem;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class CorpseCompassScreen extends Screen {
    private static final int PANEL_BG = -3750202;
    private static final int PANEL_LIGHT = -1;
    private static final int PANEL_DARK = -11184811;
    private static final int BEVEL_DARK = -13158601;
    private static final int BEVEL_LIGHT = -1;
    private final ItemStack stack;
    private final int imageWidth = 248;
    private final int imageHeight = 166;
    private int leftPos;
    private int topPos;
    @Nullable
    private final UUID corpseId;
    private final Vec3 targetPos;
    @Nullable
    private final ResourceKey<Level> targetDim;
    private final String ownerName;
    private final ItemStack helmet;
    private final ItemStack chest;
    private final ItemStack legs;
    private final ItemStack boots;
    private int idX;
    private int idY;
    private int idW;
    private int idH;
    private long copiedUntil = 0L;

    public static void open(ItemStack stack) {
        Minecraft.getInstance().setScreen(new CorpseCompassScreen(stack.copy()));
    }

    private CorpseCompassScreen(ItemStack stack) {
        super(Component.translatable("item.ragdollifiedpc.corpse_compass"));
        this.stack = stack;
        this.corpseId = CorpseCompassItem.getCorpseId(stack);
        this.targetPos = CorpseCompassItem.getTargetPos(stack);
        this.targetDim = CorpseCompassItem.getTargetDimension(stack);
        String owner = CorpseCompassItem.getOwnerName(stack);
        this.ownerName = owner.isEmpty() ? "Unknown" : owner;
        this.helmet = CorpseCompassItem.getArmor(stack, "Helmet");
        this.chest = CorpseCompassItem.getArmor(stack, "Chest");
        this.legs = CorpseCompassItem.getArmor(stack, "Legs");
        this.boots = CorpseCompassItem.getArmor(stack, "Boots");
    }

    protected void init() {
        this.leftPos = (this.width - 248) / 2;
        this.topPos = (this.height - 166) / 2;
        int w = 54;
        this.addRenderableWidget(
            Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).bounds(this.leftPos + 248 - 8 - w, this.topPos + 166 - 26, w, 20).build()
        );
    }

    private void copyCommand() {
        if (this.corpseId != null && this.minecraft != null) {
            this.minecraft.keyboardHandler.setClipboard("/ragdollifiedpc retrievecorpse " + this.corpseId);
            this.copiedUntil = System.currentTimeMillis() + 1600L;
        }
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        drawPanel(g, this.leftPos, this.topPos, 248, 166);
        drawVDivider(g, this.leftPos + 100, this.topPos + 18, 122);
        g.drawString(
            this.font,
            Component.translatable("gui.ragdollifiedpc.corpse_compass.title", new Object[]{this.ownerName}),
            this.leftPos + 8,
            this.topPos + 6,
            4210752,
            false
        );
        int boxX0 = this.leftPos + 8;
        int boxY0 = this.topPos + 20;
        int boxX1 = this.leftPos + 96;
        int boxY1 = this.topPos + 150;
        g.fill(boxX0, boxY0, boxX1, boxY1, -7631989);
        drawInsetBorder(g, boxX0, boxY0, boxX1, boxY1);
        this.renderBody(g, mouseX, mouseY);
        int rx = this.leftPos + 108;
        int ry = this.topPos + 22;
        int line = 9 + 3;
        g.drawString(
            this.font, Component.translatable("gui.ragdollifiedpc.corpse_compass.location").withStyle(ChatFormatting.DARK_GRAY), rx, ry, 4210752, false
        );
        ry += line + 1;
        g.drawString(this.font, "X: " + (int)Math.floor(this.targetPos.x), rx, ry, 3355443, false);
        ry += line;
        g.drawString(this.font, "Y: " + (int)Math.floor(this.targetPos.y), rx, ry, 3355443, false);
        ry += line;
        g.drawString(this.font, "Z: " + (int)Math.floor(this.targetPos.z), rx, ry, 3355443, false);
        ry += line + 2;
        String dim = this.targetDim != null ? this.targetDim.location().toString() : "?";
        g.drawString(this.font, "Dim: " + dim, rx, ry, 5592405, false);
        ry += line + 6;
        Component idLabel = Component.translatable(
            "gui.ragdollifiedpc.corpse_compass.id", new Object[]{this.corpseId != null ? shortId(this.corpseId) : "unknown"}
        );
        this.idX = rx;
        this.idY = ry;
        this.idW = this.font.width(idLabel);
        this.idH = 9;
        boolean hoverId = this.corpseId != null && inRect(mouseX, mouseY, this.idX, this.idY, this.idW, this.idH);
        int idColor = this.corpseId == null ? 8947848 : (hoverId ? 1798067 : 3829413);
        g.drawString(this.font, idLabel, this.idX, this.idY, idColor, false);
        if (hoverId) {
            g.fill(this.idX, this.idY + this.idH, this.idX + this.idW, this.idY + this.idH + 1, -14979149);
        }

        if (System.currentTimeMillis() < this.copiedUntil) {
            g.drawString(this.font, Component.translatable("gui.ragdollifiedpc.corpse_compass.copied"), rx, ry + line + 2, 3046706, false);
        }

        super.render(g, mouseX, mouseY, partialTick);
        if (hoverId) {
            g.renderTooltip(this.font, Component.translatable("gui.ragdollifiedpc.corpse_compass.copy.tooltip"), mouseX, mouseY);
        }
    }

    private void renderBody(GuiGraphics g, int mouseX, int mouseY) {
        if (this.minecraft != null && this.minecraft.player != null) {
            LocalPlayer player = this.minecraft.player;
            ItemStack sHead = player.getItemBySlot(EquipmentSlot.HEAD);
            ItemStack sChest = player.getItemBySlot(EquipmentSlot.CHEST);
            ItemStack sLegs = player.getItemBySlot(EquipmentSlot.LEGS);
            ItemStack sFeet = player.getItemBySlot(EquipmentSlot.FEET);
            ItemStack sMain = player.getItemBySlot(EquipmentSlot.MAINHAND);
            ItemStack sOff = player.getItemBySlot(EquipmentSlot.OFFHAND);

            try {
                player.setItemSlot(EquipmentSlot.HEAD, this.helmet);
                player.setItemSlot(EquipmentSlot.CHEST, this.chest);
                player.setItemSlot(EquipmentSlot.LEGS, this.legs);
                player.setItemSlot(EquipmentSlot.FEET, this.boots);
                player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                player.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
                int cx = this.leftPos + 52;
                int feetY = this.topPos + 142;
                int scale = 55;
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, cx, feetY, scale, (float)cx - mouseX, (float)(feetY - 90) - mouseY, player);
            } finally {
                player.setItemSlot(EquipmentSlot.HEAD, sHead);
                player.setItemSlot(EquipmentSlot.CHEST, sChest);
                player.setItemSlot(EquipmentSlot.LEGS, sLegs);
                player.setItemSlot(EquipmentSlot.FEET, sFeet);
                player.setItemSlot(EquipmentSlot.MAINHAND, sMain);
                player.setItemSlot(EquipmentSlot.OFFHAND, sOff);
            }
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.corpseId != null && inRect((int)mouseX, (int)mouseY, this.idX, this.idY, this.idW, this.idH)) {
            this.copyCommand();
            return true;
        } else {
            return super.mouseClicked(mouseX, mouseY, button);
        }
    }

    private static boolean inRect(int px, int py, int x, int y, int w, int h) {
        return px >= x && px <= x + w && py >= y && py <= y + h;
    }

    private static String shortId(UUID id) {
        return id.toString().substring(0, 8) + "…";
    }

    public boolean isPauseScreen() {
        return false;
    }

    private static void drawPanel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, -3750202);
        g.fill(x, y, x + w, y + 1, -1);
        g.fill(x, y, x + 1, y + h, -1);
        g.fill(x + w - 1, y, x + w, y + h, -11184811);
        g.fill(x, y + h - 1, x + w, y + h, -11184811);
    }

    private static void drawVDivider(GuiGraphics g, int x, int y, int h) {
        g.fill(x, y, x + 1, y + h, -13158601);
        g.fill(x + 1, y, x + 2, y + h, -1);
    }

    private static void drawInsetBorder(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.fill(x0 - 1, y0 - 1, x1 + 1, y0, -13158601);
        g.fill(x0 - 1, y0 - 1, x0, y1 + 1, -13158601);
        g.fill(x0 - 1, y1, x1 + 1, y1 + 1, -1);
        g.fill(x1, y0 - 1, x1 + 1, y1 + 1, -1);
    }
}
