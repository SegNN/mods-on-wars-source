package com.irondrone.client;

import com.irondrone.IronDrone;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class Ui {
    public static final int BLACK = -16777216;
    public static final int PANE = -301989888;
    public static final int RAISE = -15658735;
    public static final int RAISE2 = -14935012;
    public static final int FRAME_BG = -16777216;
    public static final int LINE = -13750738;
    public static final int LINE2 = -11579569;
    public static final int LINE3 = -7566196;
    public static final int INK = -1;
    public static final int SOFT = -6381922;
    public static final int FAINT = -10921639;
    public static final int ALERT = -1;
    public static final int NOTE = -2500135;
    public static final int GOOD = -1;
    public static final int OWN = -4342339;
    public static final String[] DOWN = new String[]{"#...#", ".#.#.", "..#.."};
    public static final String[] UP = new String[]{"..#..", ".#.#.", "#...#"};
    public static final String[] RIGHT = new String[]{"#..", ".#.", "..#", ".#.", "#.."};
    public static final String[] LEFT = new String[]{"..#", ".#.", "#..", ".#.", "..#"};
    public static final String[] SQUARE = new String[]{"####", "#..#", "#..#", "####"};
    public static final String[] CROSS = new String[]{"#...#", ".#.#.", "..#..", ".#.#.", "#...#"};
    public static final String[] PLUS = new String[]{"..#..", "..#..", "#####", "..#..", "..#.."};
    public static final String[] MINUS = new String[]{"#####"};
    public static final String[] NEXT = new String[]{"#..", ".#.", "#.."};
    public static final String[] CHECK = new String[]{"....#", "...#.", "#.#..", ".#..."};
    public static final String[] FLAG = new String[]{"#####.", "######", "#####.", "#.....", "#.....", "#.....", "#....."};
    public static final String[] MARK_OTHER = new String[]{"#####", "#####", "##.##", "#####", "#####"};
    public static final String[] MARK_OWN = new String[]{"#####", "#...#", "#...#", "#...#", "#####"};

    private Ui() {
    }

    public static int alpha(int color, float a) {
        return Math.round(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | color & 16777215;
    }

    public static int tone(int color) {
        int r = color >> 16 & 0xFF;
        int gr = color >> 8 & 0xFF;
        int b = color & 0xFF;
        if (Math.max(r, Math.max(gr, b)) - Math.min(r, Math.min(gr, b)) < 40) {
            return color | 0xFF000000;
        } else {
            return r > gr + 40 && r > b + 40 ? -1 : -4342339;
        }
    }

    public static boolean blink() {
        return Util.getMillis() / 250L % 2L == 0L;
    }

    public static void frame(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        g.fill(x0, y0, x1, y0 + 1, color);
        g.fill(x0, y1 - 1, x1, y1, color);
        g.fill(x0, y0 + 1, x0 + 1, y1 - 1, color);
        g.fill(x1 - 1, y0 + 1, x1, y1 - 1, color);
    }

    public static void box(GuiGraphics g, int x0, int y0, int x1, int y1, int fill, int border) {
        g.fill(x0, y0, x1, y1, fill);
        frame(g, x0, y0, x1, y1, border);
    }

    public static void rect(GuiGraphics g, float x0, float y0, float x1, float y1, int fill, int border) {
        if (!(x1 <= x0) && !(y1 <= y0) && (fill >>> 24 != 0 || border >>> 24 != 0)) {
            float s = GuiGeometry.begin(g);
            VertexConsumer vc = GuiGeometry.buffer(g);
            Matrix4f m = g.pose().last().pose();
            float ax = Math.round(x0 * s);
            float ay = Math.round(y0 * s);
            float bx = Math.round(x1 * s);
            float by = Math.round(y1 * s);
            if (fill >>> 24 != 0) {
                GuiGeometry.quad(vc, m, ax, ay, bx, ay, bx, by, ax, by, fill, fill, fill, fill);
            }

            if (border >>> 24 != 0) {
                float w = Math.max(1, Math.round(s * 0.5F));
                GuiGeometry.quad(vc, m, ax, ay, bx, ay, bx, ay + w, ax, ay + w, border, border, border, border);
                GuiGeometry.quad(vc, m, ax, by - w, bx, by - w, bx, by, ax, by, border, border, border, border);
                GuiGeometry.quad(vc, m, ax, ay + w, ax + w, ay + w, ax + w, by - w, ax, by - w, border, border, border, border);
                GuiGeometry.quad(vc, m, bx - w, ay + w, bx, ay + w, bx, by - w, bx - w, by - w, border, border, border, border);
            }

            GuiGeometry.end(g);
        }
    }

    public static void pane(GuiGraphics g, float x0, float y0, float x1, float y1) {
        rect(g, x0, y0, x1, y1, -301989888, -13750738);
    }

    public static void paneHead(GuiGraphics g, int x0, int y0, int x1, int h) {
        g.fill(x0 + 1, y0 + h, x1 - 1, y0 + h + 1, -13750738);
    }

    public static void well(GuiGraphics g, int x0, int y0, int x1, int y1, int border) {
        rect(g, x0, y0, x1, y1, -16777216, border);
    }

    public static void bezel(GuiGraphics g, int x, int y, int w, int h) {
        rect(g, x, y, x + w, y + h, -16777216, -11579569);
    }

    public static void small(GuiGraphics g, Font font, Component text, float x, float y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(0.75F, 0.75F, 1.0F);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    public static float smallWidth(Font font, Component text) {
        return font.width(text) * 0.75F;
    }

    private static Component caps(Component c) {
        return Component.literal(c.getString().toUpperCase(Locale.ROOT));
    }

    public static int title(GuiGraphics g, Font font, int x, int y0, int y1) {
        int ty = y0 + (y1 - y0 - 7) / 2;
        g.fill(x + 3, ty + 1, x + 8, ty + 6, -1);
        g.drawString(font, "IRON DRONE", x + 11, ty, -1, false);
        return titleWidth(font);
    }

    public static int titleWidth(Font font) {
        return font.width("IRON DRONE") + 14;
    }

    public static void heading(GuiGraphics g, Font font, float x, float y, float w, Component name, @Nullable Component aside) {
        Component up = caps(name);
        small(g, font, up, x, y, -6381922);
        float end = x + w;
        if (aside != null) {
            float aw = smallWidth(font, aside);
            small(g, font, aside, x + w - aw, y, -1);
            end -= aw + 4.0F;
        }

        dotted(g, Math.round(x + smallWidth(font, up) + 4.0F), Math.round(end), Math.round(y + 3.0F), -11579569);
    }

    public static void section(GuiGraphics g, Font font, int x, int y, int w, int index, Component name, @Nullable Component aux) {
        if (index <= 0) {
            heading(g, font, x, y + 2, w, name, aux);
        } else {
            Component n = Component.literal(String.format(Locale.ROOT, "%02d", index));
            small(g, font, n, x, y + 2, -1);
            float nw = smallWidth(font, n) + 4.0F;
            heading(g, font, x + nw, y + 2, w - nw, name, aux);
        }
    }

    private static void dotted(GuiGraphics g, int x0, int x1, int y, int color) {
        for (int x = x0; x < x1; x += 2) {
            g.fill(x, y, x + 1, y + 1, color);
        }
    }

    public static void glyph(GuiGraphics g, int x, int y, String[] rows, int color) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            int run = -1;

            for (int c = 0; c <= row.length(); c++) {
                boolean on = c < row.length() && row.charAt(c) == '#';
                if (on && run < 0) {
                    run = c;
                } else if (!on && run >= 0) {
                    g.fill(x + run, y + r, x + c, y + r + 1, color);
                    run = -1;
                }
            }
        }
    }

    public static void glyphAt(GuiGraphics g, int cx, int cy, String[] rows, int color) {
        glyph(g, cx - rows[0].length() / 2, cy - rows.length / 2, rows, color);
    }

    public static void digits(GuiGraphics g, String text, int x, int y, int color) {
        PixelFont.draw(g, text, x, y, color);
    }

    public static int digitsWidth(String text) {
        return PixelFont.width(text);
    }

    public static void pip(GuiGraphics g, float x, float y, float r, int color) {
        rect(g, x - r, y - r, x + r, y + r, color, 0);
    }

    public static void caret(GuiGraphics g, float x, float y, float w, boolean up, int color) {
        float h = w / 2.0F;
        float d = up ? -1.0F : 1.0F;
        Geom.line(g, x - w / 2.0F, y - d * h / 2.0F, x, y + d * h / 2.0F, 1.0F, color, color);
        Geom.line(g, x, y + d * h / 2.0F, x + w / 2.0F, y - d * h / 2.0F, 1.0F, color, color);
    }

    public static void scaleBar(GuiGraphics g, int x, int y, int len, int color) {
        g.fill(x, y, x + len + 1, y + 1, color);
        g.fill(x, y - 3, x + 1, y, color);
        g.fill(x + len, y - 3, x + len + 1, y, color);
    }

    public static int tickWidth(Font font, Component text) {
        return font.width(text) + 8;
    }

    public static int tick(GuiGraphics g, Font font, Component text, int x, int y, int color) {
        int w = tickWidth(font, text);
        g.fill(x + 1, y + 4, x + 4, y + 7, color);
        g.drawString(font, text, x + 7, y + 2, color, false);
        return w;
    }

    public static int alertTick(GuiGraphics g, Font font, Component text, int x, int y) {
        int w = tickWidth(font, text);
        if (blink()) {
            g.fill(x, y, x + w, y + 11, -1);
            g.drawString(font, text, x + 4, y + 2, -16777216, false);
        } else {
            frame(g, x, y, x + w, y + 11, -1);
            g.drawString(font, text, x + 4, y + 2, -1, false);
        }

        return w;
    }

    public static int tickRight(GuiGraphics g, Font font, Component text, int right, int y, int color) {
        int w = tickWidth(font, text);
        tick(g, font, text, right - w, y, color);
        return w;
    }

    public static void tagDot(GuiGraphics g, float x, float y, int color) {
        rect(g, x - 2.0F, y - 2.0F, x + 2.0F, y + 2.0F, color | 0xFF000000, 0);
    }

    public static void tag(GuiGraphics g, Font font, int x, int y, int w, Component name, Component info, int color) {
        g.fill(x, y, x + w + 4, y + 21, -301989888);
        g.fill(x, y, x + 1, y + 21, color | 0xFF000000);
        g.drawString(font, name, x + 5, y + 2, -1, false);
        g.drawString(font, info, x + 5, y + 11, -6381922, false);
    }

    public static void lamp(GuiGraphics g, Font font, int x, int y, boolean on, int color, Component name) {
        if (on) {
            g.fill(x + 1, y + 1, x + 6, y + 6, color);
        } else {
            frame(g, x + 1, y + 1, x + 6, y + 6, -10921639);
        }

        g.drawString(font, name, x + 9, y, on ? -1 : -10921639, false);
    }

    public static void row(GuiGraphics g, Font font, Component name, String value, int x, int y, int w, int color) {
        g.drawString(font, name, x, y + 2, -6381922, false);
        int vw = font.width(value);
        g.drawString(font, value, x + w - vw, y + 2, color, false);
        dotted(g, x + font.width(name) + 3, x + w - vw - 3, y + 9, -13750738);
    }

    public static void rowNum(GuiGraphics g, Font font, Component name, double value, @Nullable String unit, int x, int y, int w, int min) {
        g.drawString(font, name, x, y + 2, -6381922, false);
        float uw = unit == null ? 0.0F : font.width(unit) * 0.75F + 1.0F;
        float nw = num(g, font, value, x + w - uw, y + 2, 1.0F, -1, 1.0F, min);
        if (unit != null) {
            small(g, font, Component.literal(unit), x + w - uw + 1.0F, y + 3.5F, -6381922);
        }

        dotted(g, x + font.width(name) + 3, Math.round(x + w - uw - nw - 3.0F), y + 9, -13750738);
    }

    public static float numWidth(Font font, int digits, float scale) {
        return digits * font.width("0") * scale;
    }

    public static float num(GuiGraphics g, Font font, double value, float x, float y, float scale, int colour, float anchor, int min) {
        long whole = (long)Math.floor(Math.max(0.0, value));
        String s = Long.toString(whole);
        int n = Math.max(min, s.length());
        float cw = font.width("0") * scale;
        float x0 = x - n * cw * anchor;
        int shadow = alpha(0, 0.6F * ((colour >>> 24) / 255.0F));
        g.pose().pushPose();
        g.pose().translate(x0 + (n - s.length()) * cw, y, 0.0F);
        g.pose().scale(scale, scale, 1.0F);

        for (int i = 0; i < s.length(); i++) {
            String d = s.substring(i, i + 1);
            int off = Math.round(i * font.width("0") + (font.width("0") - font.width(d)) / 2.0F);
            g.drawString(font, d, off + 1, 1, shadow, false);
            g.drawString(font, d, off, 0, colour, false);
        }

        g.pose().popPose();
        return n * cw;
    }

    public static void dial(GuiGraphics g, Font font, float cx, float cy, float r, int rings) {
        Geom.disc(g, cx, cy, r + 1.0F, -11579569);
        Geom.disc(g, cx, cy, r, -16777216);

        for (int i = 1; i < rings; i++) {
            Geom.ring(g, cx, cy, r * i / rings, 1.0F, 160, 654311423);
        }

        Geom.line(g, cx - r, cy, cx + r, cy, 1.0F, 419430399, 419430399);
        Geom.line(g, cx, cy - r, cx, cy + r, 1.0F, 419430399, 419430399);

        for (int deg = 0; deg < 360; deg += 30) {
            float a = deg * (float) (Math.PI / 180.0);
            float sn = Mth.sin(a);
            float cs = -Mth.cos(a);
            float len = deg % 90 == 0 ? 4.0F : 2.0F;
            Geom.line(g, cx + sn * (r + 1.0F), cy + cs * (r + 1.0F), cx + sn * (r + 1.0F + len), cy + cs * (r + 1.0F + len), 1.0F, -7566196, -7566196);
            if (deg % 90 == 0) {
                String n = Integer.toString(deg);
                g.drawString(font, n, Math.round(cx + sn * (r + 11.0F) - font.width(n) / 2.0F), Math.round(cy + cs * (r + 11.0F) - 4.0F), -6381922, false);
            }
        }
    }

    public static void sweep(GuiGraphics g, float cx, float cy, float r, float bearing) {
        sweep(g, cx, cy, r, bearing, 1);
    }

    public static void sweep(GuiGraphics g, float cx, float cy, float r, float bearing, int turn) {
        int n = 12;

        for (int i = 0; i < n; i++) {
            float b0 = (bearing - turn * i * 3.0F) * (float) (Math.PI / 180.0);
            float b1 = (bearing - turn * (i + 1) * 3.0F) * (float) (Math.PI / 180.0);
            float k0 = 1.0F - (float)i / n;
            float k1 = 1.0F - (float)(i + 1) / n;
            Geom.quad(
                g,
                cx,
                cy,
                cx + Mth.sin(b0) * r,
                cy - Mth.cos(b0) * r,
                cx + Mth.sin(b1) * r,
                cy - Mth.cos(b1) * r,
                cx,
                cy,
                alpha(-1, 0.02F * k0),
                alpha(-1, 0.12F * k0),
                alpha(-1, 0.12F * k1),
                alpha(-1, 0.02F * k1)
            );
        }

        float a = bearing * (float) (Math.PI / 180.0);
        Geom.line(g, cx, cy, cx + Mth.sin(a) * r, cy - Mth.cos(a) * r, 1.0F, alpha(-1, 0.35F), -1);
    }

    public static void primary(GuiGraphics g, Font font, int x, int y, int w, int h, Component label, boolean hovered, boolean active) {
        float lit = Anim.toward(new Ui.Hover(x, y, w, h), active && hovered ? 1.0F : 0.0F, 18.0F);
        Component up = caps(label);
        if (!active) {
            rect(g, x, y, x + w, y + h, 0, -11579569);
            g.drawString(font, up, x + (w - font.width(up)) / 2, y + (h - 8) / 2 + 1, -10921639, false);
        } else {
            rect(g, x, y, x + w, y + h, Anim.mix(-1644826, -1, lit), 0);
            if (lit > 0.02F) {
                rect(g, x + 2, y + 2, x + w - 2, y + h - 2, 0, alpha(-16777216, lit));
            }

            g.drawString(font, up, x + (w - font.width(up)) / 2, y + (h - 8) / 2 + 1, -16777216, false);
        }
    }

    public static void button(
        GuiGraphics g, Font font, int x, int y, int w, int h, Component label, boolean hovered, boolean selected, boolean active, Object key
    ) {
        if (!active) {
            button(g, font, x, y, w, h, label, false, false, false);
        } else {
            float hover = Anim.toward(List.of(key, "hover"), hovered && !selected ? 1.0F : 0.0F, 18.0F);
            float sel = Anim.toward(List.of(key, "sel"), selected ? 1.0F : 0.0F, 18.0F);
            ghost(g, font, x, y, w, h, label, hover, sel);
        }
    }

    public static void button(GuiGraphics g, Font font, int x, int y, int w, int h, Component label, boolean hovered, boolean selected, boolean active) {
        if (!active) {
            rect(g, x, y, x + w, y + h, 0, -13750738);
            g.drawString(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2 + 1, -10921639, false);
        } else {
            float hover = Anim.toward(new Ui.Hover(x, y, w, h), hovered && !selected ? 1.0F : 0.0F, 18.0F);
            ghost(g, font, x, y, w, h, label, hover, selected ? 1.0F : 0.0F);
        }
    }

    private static void ghost(GuiGraphics g, Font font, int x, int y, int w, int h, Component label, float hover, float sel) {
        int fill = Anim.mix(alpha(-1, 0.06F * hover), -1, sel);
        int border = Anim.mix(Anim.mix(-11579569, -1, hover), -1, sel);
        int text = Anim.mix(Anim.mix(-2236963, -1, hover), -16777216, sel);
        rect(g, x, y, x + w, y + h, fill, border);
        g.drawString(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2 + 1, text, false);
    }

    public static void alertButton(GuiGraphics g, Font font, int x, int y, int w, int h, Component label, boolean hovered, boolean active) {
        if (!active) {
            button(g, font, x, y, w, h, label, false, false, false);
        } else {
            float lit = Anim.toward(new Ui.Hover(x, y, w, h), hovered ? 1.0F : 0.0F, 18.0F);
            rect(g, x, y, x + w, y + h, alpha(-1, lit), -1);
            rect(g, x + 2, y + 2, x + w - 2, y + h - 2, 0, alpha(-1, 1.0F - lit));
            g.drawString(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2 + 1, Anim.mix(-1, -16777216, lit), false);
        }
    }

    public static ResourceLocation icon(String name) {
        return IronDrone.id("ui/" + name);
    }

    public static void drawIcon(GuiGraphics g, ResourceLocation icon, int x, int y, int color) {
        g.setColor((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, (color >>> 24) / 255.0F);
        g.blitSprite(icon, x, y, 16, 16);
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static void toolButton(GuiGraphics g, ResourceLocation icon, int x, int y, int w, int h, boolean hovered, boolean selected, boolean active) {
        float hover = Anim.toward(new Ui.Hover(x, y, w, h), active && hovered && !selected ? 1.0F : 0.0F, 18.0F);
        int tint;
        if (!active) {
            tint = -10921639;
        } else if (selected) {
            rect(g, x, y, x + w, y + h, -1, 0);
            tint = -16777216;
        } else {
            if (hover > 0.02F) {
                rect(g, x, y, x + w, y + h, 0, alpha(-1, hover));
            }

            tint = Anim.mix(-6381922, -1, hover);
        }

        drawIcon(g, icon, x + (w - 16) / 2, y + (h - 16) / 2, tint);
    }

    private record Hover(int x, int y, int w, int h) {
    }
}
