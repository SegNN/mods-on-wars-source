package com.irondrone.client;

import com.irondrone.entity.AirDefence;
import com.irondrone.entity.CannonAirDefence;
import com.irondrone.entity.GunnerMissiles;
import com.irondrone.entity.Strela10Entity;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

final class MinimalSight {
    static final int CROSS = -336136458;
    static final int PIPPER = -654903562;
    private static final int EDGE = 1845493760;
    private static final int SPENT = -2140772762;
    private static final int TRACK = 1358362358;
    private static final int MOST_PIPS = 12;
    private static int reloadFull = 1;
    private static int reloadWas;
    private static final float FIG = 0.75F;
    private static final int[][] AROUND = new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    private MinimalSight() {
    }

    static void ammo(GuiGraphics g, Font font, int cx, int y, AirDefence d) {
        int ammo = d.ammo();
        int max = Math.max(1, d.maxAmmo());
        int reserve = d.reserve();
        int secs = d instanceof Strela10Entity s ? s.reloadSeconds() : (d instanceof CannonAirDefence c ? c.reloadSeconds() : 0);
        if (secs > 0 && (reloadWas == 0 || secs > reloadFull)) {
            reloadFull = secs;
        }

        reloadWas = secs;
        boolean reloading = secs > 0 && ammo <= 0;
        int colour = ammo <= 0 && !reloading ? -10921639 : -1;
        float share = reloading ? 1.0F - (float)secs / reloadFull : (float)ammo / max;
        load(g, font, cx, y, "guns", ammo, max, share, colour, "+" + reserve, reserve > 0 ? -6381922 : -10921639);
        int next = y + 9;
        if (d instanceof GunnerMissiles launcher) {
            int left = launcher.missiles();
            int most = Math.max(1, launcher.maxMissiles());
            load(g, font, cx, next, "missiles", left, most, (float)left / most, left > 0 ? -1 : -10921639, null, 0);
            next += 9;
        }

        if (secs > 0) {
            Component word = Component.translatable(reloading ? "hud.irondrone.ammo.reloading" : "hud.irondrone.ammo.topping", new Object[]{secs});
            notice(g, font, cx, next + 2, null, word, -6381922, 1.0F - (float)secs / reloadFull);
        }
    }

    private static int figuresIn(double value, int min) {
        return Math.max(min, Long.toString((long)Math.max(0.0, value)).length());
    }

    static float rollWidth(Font font, double value, @Nullable String unit, int min) {
        return Ui.numWidth(font, figuresIn(value, min), 0.75F) + (unit == null ? 0.0F : 1.0F + font.width(unit) * 0.75F);
    }

    static float roll(GuiGraphics g, Font font, double value, @Nullable String unit, float x, float y, int colour, float anchor, int min) {
        float w = rollWidth(font, value, unit, min);
        float x0 = x - w * anchor;
        float dw = Ui.num(g, font, value, x0, y, 0.75F, colour, 0.0F, min);
        if (unit != null) {
            float a = (colour >>> 24) / 255.0F;
            small(g, font, Component.literal(unit), x0 + dw + 1.0F, y + 0.5F, Ui.alpha(-6381922, a), a);
        }

        return w;
    }

    static float stat(GuiGraphics g, Font font, String name, double value, @Nullable String unit, float x, float y, float anchor, float alpha, int min) {
        if (alpha < 0.04F) {
            return 0.0F;
        } else {
            float lw = font.width(name) * 0.75F + 3.0F;
            float w = lw + rollWidth(font, value, unit, min);
            float x0 = x - w * anchor;
            small(g, font, Component.literal(name), x0, y + 0.5F, Ui.alpha(-6381922, alpha), alpha);
            roll(g, font, value, unit, x0 + lw, y, Ui.alpha(-1, alpha), 0.0F, min);
            return w;
        }
    }

    private static void load(
        GuiGraphics g, Font font, int cx, int y, String key, int have, int most, float share, int colour, @Nullable String tail, int tailColour
    ) {
        float shown = Anim.toward("minimal.load." + key, have, 10.0F);
        int n = figuresIn(most, 1);
        String of = "/" + most;
        boolean pips = most <= 12;
        int mid = pips ? most * 5 - 2 : 24;
        float figW = Ui.numWidth(font, n, 0.75F) + font.width(of) * 0.75F;
        float tailW = tail == null ? 0.0F : 5.0F + font.width(tail) * 0.75F;
        float x = cx - (figW + 5.0F + mid + tailW) / 2.0F;
        Ui.num(g, font, shown, x, y, 0.75F, colour, 0.0F, n);
        small(g, font, Component.literal(of), x + Ui.numWidth(font, n, 0.75F), y + 0.5F, -10921639, 1.0F);
        x += figW + 5.0F;
        int ix = Math.round(x);
        if (pips) {
            for (int i = 0; i < most; i++) {
                g.fill(ix + i * 5, y + 2, ix + i * 5 + 3, y + 5, i < have ? -1 : -2140772762);
            }
        } else {
            g.fill(ix, y + 3, ix + 24, y + 4, 1358362358);
            g.fill(ix, y + 3, ix + Math.round(24.0F * Math.max(0.0F, Math.min(1.0F, share))), y + 4, colour);
        }

        if (tail != null) {
            small(g, font, Component.literal(tail), x + mid + 5.0F, y + 0.5F, tailColour, 1.0F);
        }
    }

    static void cross(GuiGraphics g, int cx, int cy, @Nullable int[] pipper) {
        float s = GuiGeometry.begin(g);
        VertexConsumer vc = GuiGeometry.buffer(g);
        Matrix4f m = g.pose().last().pose();
        cross(vc, m, s, cx, cy);
        if (pipper != null) {
            ring(vc, m, s, pipper[0] + 0.5F, pipper[1] + 0.5F, 2.4F, -654903562);
        }

        GuiGeometry.end(g);
    }

    static void cross(VertexConsumer vc, Matrix4f m, float s, int cx, int cy) {
        float x = cx + 0.5F;
        float y = cy + 0.5F;

        for (int pass = 0; pass < 2; pass++) {
            int c = pass == 0 ? 1845493760 : -336136458;
            float w = (pass == 0 ? 1.4F : 0.5F) * s;
            float over = pass == 0 ? 0.45F : 0.0F;

            for (int k = 0; k < 4; k++) {
                float dx = k == 0 ? 1.0F : (k == 1 ? -1.0F : 0.0F);
                float dy = k == 2 ? 1.0F : (k == 3 ? -1.0F : 0.0F);
                GuiGeometry.line(
                    vc, m, (x + dx * (3.0F - over)) * s, (y + dy * (3.0F - over)) * s, (x + dx * (10.0F + over)) * s, (y + dy * (10.0F + over)) * s, w, c, c
                );
            }

            GuiGeometry.disc(vc, m, x * s, y * s, (pass == 0 ? 0.9F : 0.5F) * s, c, c);
        }
    }

    static void corners(GuiGraphics g, float x, float y, float h, float arm, int colour) {
        float s = GuiGeometry.begin(g);
        VertexConsumer vc = GuiGeometry.buffer(g);
        Matrix4f m = g.pose().last().pose();

        for (int pass = 0; pass < 2; pass++) {
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sy = -1; sy <= 1; sy += 2) {
                    float cx = x + sx * h;
                    float cy = y + sy * h;
                    GuiGeometry.stroke(vc, m, s, pass == 0, cx + sx * 0.25F, cy, cx - sx * arm, cy, colour);
                    GuiGeometry.stroke(vc, m, s, pass == 0, cx, cy + sy * 0.25F, cx, cy - sy * arm, colour);
                }
            }
        }

        GuiGeometry.end(g);
    }

    static void diamond(GuiGraphics g, float x, float y, float r, int colour) {
        float s = GuiGeometry.begin(g);
        VertexConsumer vc = GuiGeometry.buffer(g);
        Matrix4f m = g.pose().last().pose();
        float[] p = new float[]{x, y - r, x + r, y, x, y + r, x - r, y, x, y - r};

        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i + 3 < p.length; i += 2) {
                GuiGeometry.stroke(vc, m, s, pass == 0, p[i], p[i + 1], p[i + 2], p[i + 3], colour);
            }
        }

        GuiGeometry.end(g);
    }

    static void ring(VertexConsumer vc, Matrix4f m, float s, float x, float y, float r, int colour) {
        GuiGeometry.ring(vc, m, x * s, y * s, r * s, 1.3F * s, 1845493760);
        GuiGeometry.ring(vc, m, x * s, y * s, r * s, 0.55F * s, colour);
    }

    static void notice(GuiGraphics g, Font font, int cx, int y, @Nullable String key, Component words, int colour, float share) {
        notice(g, font, cx, y, key, words, colour, share, 1.0F);
    }

    static void notice(GuiGraphics g, Font font, int cx, int y, @Nullable String key, Component words, int colour, float share, float alpha) {
        if (!(alpha < 0.04F)) {
            int kw = key == null ? 0 : Math.round(font.width(key) * 0.75F) + 5;
            int w = (key == null ? 0 : kw + 4) + Math.round(font.width(words) * 0.75F);
            int x0 = cx - w / 2;
            if (key != null) {
                g.fill(x0, y - 1, x0 + kw, y + 8, Ui.alpha(0, 0.59F * alpha));
                Ui.frame(g, x0, y - 1, x0 + kw, y + 8, Ui.alpha(16185078, 0.86F * alpha));
                small(g, font, Component.literal(key), x0 + 2.5F, y + 1, Ui.alpha(-1, alpha), alpha);
            }

            small(g, font, words, x0 + (key == null ? 0 : kw + 4), y + 1, Ui.alpha(key == null ? colour : -1, alpha), alpha);
            if (share >= 0.0F) {
                g.fill(cx - 16, y + 9, cx + 17, y + 10, 1358362358);
                g.fill(cx - 16, y + 9, cx - 16 + Math.round(33.0F * Math.max(0.0F, Math.min(1.0F, share))), y + 10, colour);
            }
        }
    }

    static void small(GuiGraphics g, Font font, Component text, float x, float y, int colour, float alpha) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        Component edge = Component.literal(text.getString());

        for (int[] o : AROUND) {
            g.drawString(font, edge, o[0], o[1], Ui.alpha(0, alpha), false);
        }

        g.drawString(font, text, 0, 0, colour, false);
        g.pose().popPose();
    }

    static void lockLine(GuiGraphics g, int cx, int y, float share, int colour) {
        g.fill(cx - 16, y, cx + 17, y + 1, 1358362358);
        if (share > 0.0F) {
            g.fill(cx - 16, y, cx - 16 + Math.round(33.0F * Math.min(1.0F, share)), y + 1, colour);
        }
    }

    static void figures(GuiGraphics g, Font font, int cx, int y, double bearing, double elevation) {
        boolean below = elevation < -0.5;
        double up = Math.abs(elevation);
        float deg = font.width("°") * 0.75F;
        float sign = below ? font.width("-") * 0.75F + 1.0F : 0.0F;
        float w1 = Ui.numWidth(font, 3, 0.75F) + deg;
        float w2 = sign + rollWidth(font, up, null, 1) + deg;
        float x = cx - (w1 + 5.0F + w2) / 2.0F;
        Ui.num(g, font, bearing, x, y, 0.75F, -1, 0.0F, 3);
        small(g, font, Component.literal("°"), x + Ui.numWidth(font, 3, 0.75F), y + 0.5F, -1, 1.0F);
        x += w1 + 5.0F;
        if (below) {
            small(g, font, Component.literal("-"), x, y + 0.5F, -6381922, 1.0F);
        }

        float dw = Ui.num(g, font, up, x + sign, y, 0.75F, -6381922, 0.0F, 1);
        small(g, font, Component.literal("°"), x + sign + dw, y + 0.5F, -6381922, 1.0F);
    }

    static void pips(GuiGraphics g, Font font, int cx, int y, int have, int most) {
        if (most > 12) {
            float shown = Anim.toward("minimal.pips", have, 10.0F);
            int n = figuresIn(most, 1);
            String of = "/" + most;
            float w = Ui.numWidth(font, n, 0.75F) + font.width(of) * 0.75F;
            float x = cx - w / 2.0F;
            Ui.num(g, font, shown, x, y - 1, 0.75F, have > 0 ? -1 : -6381922, 0.0F, n);
            small(g, font, Component.literal(of), x + Ui.numWidth(font, n, 0.75F), y - 0.5F, -10921639, 1.0F);
        } else {
            int x0 = cx - (most * 5 - 2) / 2;

            for (int i = 0; i < most; i++) {
                g.fill(x0 + i * 5, y, x0 + i * 5 + 3, y + 3, i < have ? -1 : -2140772762);
            }
        }
    }

    static double bearing(float yaw) {
        return Mth.positiveModulo(yaw + 180.0, 360.0);
    }
}
