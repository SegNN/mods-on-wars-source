package com.irondrone.client;

import com.irondrone.entity.AirDefence;
import com.irondrone.entity.CannonAirDefence;
import com.irondrone.entity.GunnerMissiles;
import com.irondrone.entity.Strela10Entity;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

final class CornerSight {
    static final int RETICLE = -218103809;
    static final int OTHER = 1946157055;
    private static final int SPENT = -1940301479;
    private static final int TRACK = 1358362358;
    private static final int MARGIN = 14;
    private static final int MOST_PIPS = 12;
    private static final float[][] AROUND = new float[][]{{-0.5F, 0.0F}, {0.5F, 0.0F}, {0.0F, -0.5F}, {0.0F, 0.5F}};
    private static final int[] CIRCLE;
    private static int reloadFull;
    private static int reloadWas;
    private static int blockTop;
    private static long drawnAt;

    private CornerSight() {
    }

    static int blockTop() {
        return Util.getMillis() - drawnAt < 250L ? blockTop : -1;
    }

    static void claim(int top) {
        blockTop = top;
        drawnAt = Util.getMillis();
    }

    static int text(GuiGraphics g, Font font, Component t, float x, float y, int colour, float anchor) {
        int w = font.width(t);
        float a = (colour >>> 24) / 255.0F;
        if (a < 0.04F) {
            return w;
        } else {
            float x0 = Math.round(x - w * anchor);
            float y0 = Math.round(y);
            int edge = Ui.alpha(0, 0.65F * a);

            for (float[] o : AROUND) {
                g.pose().pushPose();
                g.pose().translate(x0 + o[0], y0 + o[1], 0.0F);
                g.drawString(font, t, 0, 0, edge, false);
                g.pose().popPose();
            }

            g.drawString(font, t, (int)x0, (int)y0, colour, false);
            return w;
        }
    }

    static int inverted(GuiGraphics g, Font font, Component t, int x, int y) {
        int w = font.width(t) + 4;
        g.fill(x, y - 1, x + w, y + 9, -1);
        g.drawString(font, t, x + 2, y, -16777216, false);
        return w;
    }

    static void pixels(GuiGraphics g, int colour, int... r) {
        float s = GuiGeometry.begin(g);
        VertexConsumer vc = GuiGeometry.buffer(g);
        Matrix4f m = g.pose().last().pose();
        int edge = Ui.alpha(0, 0.5F * ((colour >>> 24) / 255.0F));

        for (int pass = 0; pass < 2; pass++) {
            float o = pass == 0 ? 0.5F : 0.0F;
            int c = pass == 0 ? edge : colour;

            for (int i = 0; i + 3 < r.length; i += 4) {
                float x0 = (r[i] - o) * s;
                float y0 = (r[i + 1] - o) * s;
                float x1 = (r[i] + r[i + 2] + o) * s;
                float y1 = (r[i + 1] + r[i + 3] + o) * s;
                GuiGeometry.quad(vc, m, x0, y0, x1, y0, x1, y1, x0, y1, c, c, c, c);
            }
        }

        GuiGeometry.end(g);
    }

    private static int[] cornerRects(int x0, int y0, int x1, int y1, int arm) {
        return new int[]{
            x0,
            y0,
            arm,
            1,
            x0,
            y0 + 1,
            1,
            arm - 1,
            x1 - arm + 1,
            y0,
            arm,
            1,
            x1,
            y0 + 1,
            1,
            arm - 1,
            x0,
            y1,
            arm,
            1,
            x0,
            y1 - arm + 1,
            1,
            arm - 1,
            x1 - arm + 1,
            y1,
            arm,
            1,
            x1,
            y1 - arm + 1,
            1,
            arm - 1
        };
    }

    static void corners(GuiGraphics g, int x, int y, int half, int arm, int colour) {
        pixels(g, colour, cornerRects(x - half, y - half, x + half, y + half, arm));
    }

    static void reticle(GuiGraphics g, int cx, int cy, @Nullable int[] pipper) {
        pixels(g, -218103809, cornerRects(cx - 8, cy - 8, cx + 8, cy + 8, 3));
        if (pipper != null) {
            int x = pipper[0];
            int y = pipper[1];
            pixels(g, -4342339, x - 1, y - 1, 3, 1, x - 1, y + 1, 3, 1, x - 1, y, 1, 1, x + 1, y, 1, 1);
        }
    }

    static void ring(GuiGraphics g, int x, int y, int colour, boolean on) {
        int[] r = new int[CIRCLE.length * 2];

        for (int i = 0; i < CIRCLE.length; i += 2) {
            r[i * 2] = x + CIRCLE[i];
            r[i * 2 + 1] = y + CIRCLE[i + 1];
            r[i * 2 + 2] = 1;
            r[i * 2 + 3] = 1;
        }

        pixels(g, colour, r);
        if (on) {
            pixels(g, -1, x - 1, y - 1, 3, 3);
        }
    }

    static void dotted(GuiGraphics g, int[] from, int[] to, int colour, int skipFrom, int skipTo) {
        float dx = to[0] - from[0];
        float dy = to[1] - from[1];
        float len = (float)Math.sqrt(dx * dx + dy * dy);
        if (!(len <= skipFrom + skipTo + 3)) {
            int n = (int)((len - skipFrom - skipTo) / 3.0F);
            int[] r = new int[(n + 1) * 4];

            for (int i = 0; i <= n; i++) {
                float d = skipFrom + i * 3;
                r[i * 4] = Math.round(from[0] + dx / len * d);
                r[i * 4 + 1] = Math.round(from[1] + dy / len * d);
                r[i * 4 + 2] = 1;
                r[i * 4 + 3] = 1;
            }

            pixels(g, Ui.alpha(colour, 0.6F * ((colour >>> 24) / 255.0F)), r);
        }
    }

    static Component km(double metres) {
        return Component.translatable("hud.irondrone.sight.km", new Object[]{String.format(Locale.ROOT, "%.1f", metres / 1000.0)});
    }

    static void angles(GuiGraphics g, Font font, double bearing, double elevation) {
        angles(g, font, bearing, elevation, -1.0);
    }

    static void angles(GuiGraphics g, Font font, double bearing, double elevation, double reach) {
        int y = g.guiHeight() - 32;
        Component az = Component.translatable("hud.irondrone.sight.az");
        Component el = Component.translatable("hud.irondrone.sight.el");
        Component rg = Component.translatable("hud.irondrone.sight.range");
        int x = 14 + Math.max(font.width(az), Math.max(font.width(el), reach >= 0.0 ? font.width(rg) : 0)) + 5;
        int b = Math.floorMod(Math.round((float)bearing), 360);
        int e = Math.round((float)elevation);
        if (reach >= 0.0) {
            text(g, font, rg, 14.0F, y - 11, -6381922, 0.0F);
            text(g, font, Component.translatable("hud.irondrone.sight.m", new Object[]{Math.round(reach)}), x, y - 11, -1, 0.0F);
        }

        text(g, font, az, 14.0F, y, -6381922, 0.0F);
        text(g, font, Component.literal(String.format(Locale.ROOT, "%03d°", b)), x, y, -1, 0.0F);
        text(g, font, el, 14.0F, y + 11, -6381922, 0.0F);
        text(g, font, Component.literal(e + "°"), x, y + 11, -1, 0.0F);
    }

    static void status(GuiGraphics g, Font font, @Nullable Component key, Component words, int colour, float share) {
        int x = 14;
        int y = 10;
        if (key != null) {
            x += inverted(g, font, key, x, y) + 4;
        }

        int w = text(g, font, words, x, y, colour, 0.0F);
        if (share >= 0.0F) {
            int x1 = x + w;
            int fill = Math.round((x1 - 14) * Math.max(0.0F, Math.min(1.0F, share)));
            g.fill(14, y + 11, x1, y + 12, 1358362358);
            if (fill > 0) {
                pixels(g, colour, 14, y + 11, fill, 1);
            }
        }
    }

    static void shells(GuiGraphics g, Font font, int have, int most) {
        int right = g.guiWidth() - 14;
        int y = g.guiHeight() - 32;
        row(g, font, right, y, Picto.SHELL, null, have <= 0 ? -10921639 : -6381922, have, Math.max(1, most), -1.0F, null, 0);
        blockTop = y - 1;
        drawnAt = Util.getMillis();
    }

    static void radar(GuiGraphics g, Font font, boolean on, boolean tracking) {
        int x = 14;
        int y = 10;
        x += text(g, font, Component.translatable("hud.irondrone.radar"), x, y, -6381922, 0.0F) + 5;
        if (!on) {
            text(g, font, Component.translatable("hud.irondrone.radar.off"), x, y, Ui.alpha(-1, Anim.pulse(0.7F, 0.55F)), 0.0F);
        } else if (tracking) {
            inverted(g, font, Component.translatable("hud.irondrone.radar.track"), x, y);
        } else {
            text(g, font, Component.translatable("hud.irondrone.radar.search"), x, y, -1, 0.0F);
        }
    }

    static void ammo(GuiGraphics g, Font font, AirDefence d) {
        int ammo = d.ammo();
        int max = Math.max(1, d.maxAmmo());
        int reserve = d.reserve();
        int secs = d instanceof Strela10Entity s ? s.reloadSeconds() : (d instanceof CannonAirDefence c ? c.reloadSeconds() : 0);
        if (secs > 0 && (reloadWas == 0 || secs > reloadFull)) {
            reloadFull = secs;
        }

        reloadWas = secs;
        boolean reloading = secs > 0 && ammo <= 0;
        String[] icon = secs > 0 ? Picto.RELOAD : (d instanceof CannonAirDefence ? Picto.SHELL : Picto.MISSILE);
        int right = g.guiWidth() - 14;
        int y = g.guiHeight() - 32;
        row(
            g,
            font,
            right,
            y,
            icon,
            secs > 0 ? Integer.toString(secs) : null,
            ammo <= 0 && reserve <= 0 && secs <= 0 ? -10921639 : -6381922,
            ammo,
            max,
            reloading ? 1.0F - (float)secs / reloadFull : -1.0F,
            "+" + reserve,
            reserve > 0 ? -6381922 : -10921639
        );
        int top = y - 1;
        if (d instanceof GunnerMissiles launcher) {
            int left = launcher.missiles();
            int most = Math.max(1, launcher.maxMissiles());
            row(g, font, right, y - 25, Picto.MISSILE, null, left > 0 ? -6381922 : -10921639, left, most, -1.0F, null, 0);
            top = y - 26;
        }

        blockTop = top;
        drawnAt = Util.getMillis();
    }

    private static void row(
        GuiGraphics g,
        Font font,
        int right,
        int y,
        String[] icon,
        @Nullable String figure,
        int labelColour,
        int have,
        int most,
        float reload,
        @Nullable String tail,
        int tailColour
    ) {
        int x = right - text(g, font, Component.literal("/" + most), right, y, -10921639, 1.0F);
        x -= text(g, font, Component.literal(Integer.toString(have)).withStyle(ChatFormatting.BOLD), x, y, have > 0 ? -1 : -10921639, 1.0F);
        int label = x - 6;
        if (figure != null) {
            label -= text(g, font, Component.literal(figure), label, y, labelColour, 1.0F) + 3;
        }

        Picto.onLine(g, icon, label - Picto.width(icon), y, labelColour);
        int by = y + 12;
        int bw;
        if (most <= 12) {
            bw = most * 4 - 2;
            int bx = right - bw;
            int lit = reload >= 0.0F ? (int)Math.floor(reload * most + 1.0E-4F) : have;
            int[] on = new int[lit * 4];

            for (int i = 0; i < most; i++) {
                int px = bx + i * 4;
                if (i < lit) {
                    on[i * 4] = px;
                    on[i * 4 + 1] = by;
                    on[i * 4 + 2] = 2;
                    on[i * 4 + 3] = 7;
                } else {
                    g.fill(px, by, px + 2, by + 7, -1940301479);
                }
            }

            if (lit > 0) {
                pixels(g, reload >= 0.0F ? Ui.alpha(-6381922, 0.9F) : -1, on);
            }
        } else {
            bw = 30;
            float share = reload >= 0.0F ? reload : (float)have / most;
            int bx = right - bw;
            int w = Math.round(bw * Math.max(0.0F, Math.min(1.0F, share)));
            g.fill(bx, by + 3, right, by + 4, 1358362358);
            if (w > 0) {
                pixels(g, reload >= 0.0F ? Ui.alpha(-6381922, 0.9F) : -1, bx, by + 3, w, 1);
            }
        }

        if (tail != null) {
            text(g, font, Component.literal(tail), right - bw - 6, y + 11, tailColour, 1.0F);
        }
    }

    static {
        List<Integer> out = new ArrayList<>();

        for (int y = -4; y <= 4; y++) {
            for (int x = -4; x <= 4; x++) {
                if (Math.abs(Math.sqrt(x * x + y * y) - 3.2) < 0.55) {
                    out.add(x);
                    out.add(y);
                }
            }
        }

        CIRCLE = out.stream().mapToInt(Integer::intValue).toArray();
        reloadFull = 1;
    }
}
