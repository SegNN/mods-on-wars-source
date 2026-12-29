package com.irondrone.client;

import com.irondrone.entity.GroundVehicle;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

final class DriverPanel {
    private static final int ACROSS = 74;
    private static final int MARGIN = 8;
    private static final float DISC = 36.75F;
    private static final float ARC = 29.0F;
    private static final float ARC_W = 2.5F;
    private static final float START = (float) (Math.PI * 5.0 / 6.0);
    private static final float SWEEP = (float) (Math.PI * 4.0 / 3.0);
    private static final int GLASS = -1945367540;
    private static final int RIM = -12961222;
    private static final int TRACK = 620428026;
    private static final int WHITE = -328966;
    private static final int UNLIT = 955972346;
    private static final String[] LAMP = new String[]{
        ".....####..", "####.#...#.", ".....#....#", ".....#....#", "####.#....#", ".....#....#", ".....#....#", "####.#...#.", ".....####.."
    };
    private static final String[] BRAKE = new String[]{
        "...#####...",
        "..#.....#..",
        ".#...#...#.",
        "#....#....#",
        "#....#....#",
        "#....#....#",
        "#.........#",
        "#....#....#",
        ".#.......#.",
        "..#.....#..",
        "...#####..."
    };
    private static float shownKmh;

    private DriverPanel() {
    }

    private static int units(int dots) {
        Window window = Minecraft.getInstance().getWindow();
        return Mth.ceil(dots * RadialMenu.dots(window) / (float)window.getGuiScale());
    }

    static int left(GuiGraphics g) {
        return right(g) - units(74);
    }

    static int right(GuiGraphics g) {
        return g.guiWidth() - units(8);
    }

    static int top(GuiGraphics g) {
        int tall = units(74);
        int margin = units(8);
        int corner = g.guiHeight() - margin - tall;
        if (SightPlate.up()) {
            float gui = (float)Minecraft.getInstance().getWindow().getGuiScale();
            return left(g) < SightPlate.right() + margin ? Math.min(corner, Mth.floor(SightPlate.clearReal() / gui) - margin - tall) : corner;
        } else {
            int top = left(g) < g.guiWidth() / 2 + 91 + margin ? g.guiHeight() - 50 - tall : corner;
            int sight = CornerSight.blockTop();
            return sight >= 0 ? Math.min(top, sight - 6 - tall) : top;
        }
    }

    static void draw(GuiGraphics g, Minecraft mc, GroundVehicle vehicle, float pt) {
        double kmh = vehicle.groundSpeed() * 20.0 * 3.6;
        int maxKmh = Math.max(10, (int)Math.ceil(vehicle.body.maxForward() * 20.0 * 3.6 / 10.0) * 10);
        shownKmh = shownKmh + (float)(kmh - shownKmh) * 0.25F;
        float share = Math.min(1.0F, Math.abs(shownKmh) / maxKmh);
        Window window = mc.getWindow();
        float gui = (float)window.getGuiScale();
        float u = RadialMenu.scale(window);
        float keep = TabletSkin.px;
        int keepDots = TabletSkin.dots;
        int across = units(74);
        TabletSkin.px = 1.0F / u;
        TabletSkin.dots = RadialMenu.dots(window);
        float d = TabletSkin.dots / u;
        float cx = Math.round((left(g) + across / 2.0F) * gui) / u;
        float cy = Math.round((top(g) + across / 2.0F) * gui) / u;
        g.pose().pushPose();
        g.pose().scale(u / gui, u / gui, 1.0F);
        g.pose().translate(cx, cy, 0.0F);
        TabletSkin.disc(g, 0.0F, 0.0F, 36.75F * d, -1945367540);
        TabletSkin.ring(g, 0.0F, 0.0F, 36.75F * d, Math.max(TabletSkin.px, d / 2.0F), -12961222);
        RadialMenu.arc(g, 29.0F * d, (float) (Math.PI * 5.0 / 6.0), 6.806784F, 2.5F * d, 620428026);
        if (share > 0.004F) {
            RadialMenu.arc(
                g, 29.0F * d, (float) (Math.PI * 5.0 / 6.0), (float) (Math.PI * 5.0 / 6.0) + (float) (Math.PI * 4.0 / 3.0) * share, 2.5F * d, -328966
            );
        }

        TabletSkin.center(g, Integer.toString(Math.round(Math.abs(shownKmh))), 0.0F, -15.0F * d, 34.0F, -328966, 60.0F * d);
        TabletSkin.text(g, Component.translatable("gui.irondrone.driver.kmh").getString(), 0.0F, 0.5F * d, 13.0F, -990184710, 0.5F, 60.0F * d, false);
        String gear = kmh > 0.5 ? "D" : (kmh < -0.5 ? "R" : "N");
        boolean idle = gear.equals("N");
        TabletSkin.round(g, -8.0F * d, 13.0F * d, 16.0F * d, 12.0F * d, 4.0F * d, idle ? -14408668 : -328966);
        TabletSkin.center(g, gear, 0.0F, 19.0F * d, 13.0F, idle ? -5526613 : -16185079, 14.0F * d);
        figure(g, LAMP, -22.0F * d, 15.0F * d, d, vehicle.lightsOn() ? -328966 : 955972346);
        figure(g, BRAKE, 11.0F * d, 14.0F * d, d, vehicle.braking() ? -328966 : 955972346);
        g.pose().popPose();
        TabletSkin.px = keep;
        TabletSkin.dots = keepDots;
    }

    private static void figure(GuiGraphics g, String[] rows, float x, float y, float d, int color) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            int run = -1;

            for (int c = 0; c <= row.length(); c++) {
                boolean on = c < row.length() && row.charAt(c) == '#';
                if (on && run < 0) {
                    run = c;
                } else if (!on && run >= 0) {
                    float x0 = x + run * d;
                    float x1 = x + c * d;
                    float y0 = y + r * d;
                    float y1 = y0 + d;
                    Geom.quad(g, x0, y0, x1, y0, x1, y1, x0, y1, color, color, color, color);
                    run = -1;
                }
            }
        }
    }
}
