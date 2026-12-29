package com.irondrone.client;

import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.jetbrains.annotations.Nullable;

final class BandSight {
    static final int HEIGHT = 46;
    static final int LEFT = 14;
    private static final int CARD = 40;
    private static final int INSET = 5;
    private static final int PAD = 9;
    private static final int GAP = 4;
    private static final int RADIUS = 9;
    private static final int TAPE_HALF = 100;
    private static final int TAPE_LEAST = 40;
    private static final int TAPE_PAD = 14;
    private static final int GLASS = -1727263732;
    private static final int RIM = 738197503;
    private static final Set<ResourceLocation> UNDER = Set.of(
        VanillaGuiLayers.HOTBAR,
        VanillaGuiLayers.JUMP_METER,
        VanillaGuiLayers.EXPERIENCE_BAR,
        VanillaGuiLayers.EXPERIENCE_LEVEL,
        VanillaGuiLayers.PLAYER_HEALTH,
        VanillaGuiLayers.ARMOR_LEVEL,
        VanillaGuiLayers.FOOD_LEVEL,
        VanillaGuiLayers.VEHICLE_HEALTH,
        VanillaGuiLayers.AIR_LEVEL,
        VanillaGuiLayers.SELECTED_ITEM_NAME
    );
    private static int leftEnd;
    private static int rightStart;
    private static int leftWide;
    private static int rightWide;
    private static int half = 100;
    private static long drawnAt;

    private BandSight() {
    }

    static boolean hides(ResourceLocation layer) {
        return UNDER.contains(layer);
    }

    static int top(GuiGraphics g) {
        return g.guiHeight() - 46;
    }

    static int rows(GuiGraphics g) {
        return top(g) + 5;
    }

    static void band(GuiGraphics g) {
        long now = Util.getMillis();
        if (now - drawnAt > 250L) {
            rightWide = 0;
            leftWide = 0;
        }

        drawnAt = now;
        leftEnd = 0;
        rightStart = g.guiWidth();
        CornerSight.claim(top(g) - 1);
    }

    static void leftCard(GuiGraphics g, int wide) {
        if (wide > 0) {
            leftWide = Math.max(leftWide, wide);
            leftEnd = 14 + leftWide + 9;
            glass(g, 5.0F, leftEnd - 5);
        }
    }

    static void rightCard(GuiGraphics g, int wide) {
        if (wide > 0) {
            rightWide = Math.max(rightWide, wide);
            rightStart = g.guiWidth() - 14 - rightWide - 9;
            glass(g, rightStart, g.guiWidth() - 5 - rightStart);
        }
    }

    private static void glass(GuiGraphics g, float x, float w) {
        float px = TabletSkin.px;
        TabletSkin.px = 1.0F / (float)Minecraft.getInstance().getWindow().getGuiScale();
        TabletSkin.round(g, x, top(g), w, 40.0F, 9.0F, -1727263732);
        RadialMenu.frame(g, x, top(g), w, 40.0F, 9.0F, TabletSkin.px, 738197503);
        TabletSkin.px = px;
        g.flush();
    }

    static void cross(GuiGraphics g, int cx, int cy, @Nullable int[] pipper) {
        if (pipper != null) {
            CornerSight.pixels(g, -4342339, pipper[0], pipper[1], 1, 1);
        }
    }

    static int tapeBase(GuiGraphics g) {
        return top(g) + 20;
    }

    static int tapeHalf() {
        return half;
    }

    static int tapeSpan() {
        return half / 2;
    }

    private static int middle(GuiGraphics g) {
        int cx = g.guiWidth() / 2;
        half = Mth.clamp(Math.min(cx - leftEnd, rightStart - cx) - 4 - 14, 40, 100) / 2 * 2;
        glass(g, cx + 0.5F - half - 14.0F, 2 * (half + 14));
        return cx;
    }

    static void compass(GuiGraphics g, Minecraft mc, float pt, float view) {
        int cx = middle(g);
        RadarTape.draw(g, mc, null, false, 0.0F, pt, tapeBase(g) - 15, cx, half, half / 2, view);
    }

    static Component bold(String s) {
        return Component.literal(s).withStyle(ChatFormatting.BOLD);
    }

    static Component bold(Component words) {
        return words.copy().withStyle(ChatFormatting.BOLD);
    }
}
