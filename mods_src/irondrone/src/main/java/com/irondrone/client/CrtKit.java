package com.irondrone.client;

import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public final class CrtKit {
    public static final int PAINT = -11645362;
    public static final int PAINT_HI = -9671572;
    public static final int PAINT_LO = -13684945;
    public static final int ENGRAVE = -1644826;
    public static final int ENGRAVE_DIM = -4934476;
    public static final int ENGRAVE_SHADOW = -15066598;
    public static final int GLASS = -16777216;
    public static final int PHOSPHOR = -1;
    public static final int PHOSPHOR_RGB = 14145495;
    public static final int AMBER = -1;
    public static final int GREEN_LAMP = -1;
    public static final int YELLOW_LAMP = -1;
    public static final int RED_LAMP = -1;
    public static final int WHITE_LAMP = -1315861;
    public static final float HOOD = 15.0F;
    public static final float FIGURES = 23.0F;

    private CrtKit() {
    }

    static float hash(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 16777215) / 1.6777215E7F;
    }

    public static int phos(float share) {
        return Math.round(Mth.clamp(share, 0.0F, 1.0F) * 255.0F) << 24 | 14145495;
    }

    static int shade(int color, float k) {
        int r = Math.min(255, Math.round((color >> 16 & 0xFF) * k));
        int g = Math.min(255, Math.round((color >> 8 & 0xFF) * k));
        int b = Math.min(255, Math.round((color & 0xFF) * k));
        return color & 0xFF000000 | r << 16 | g << 8 | b;
    }

    public static void panel(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, -16777216);
        g.fill(x0, y0, x1, y1, -11645362);

        for (int y = y0 + 2; y < y1 - 2; y += 2) {
            float n = hash(y, x0 * 31 + y1);
            if (n > 0.6F) {
                g.fill(x0 + 1, y, x1 - 1, y + 1, n > 0.85F ? 234881023 : 201326592);
            }
        }

        g.fill(x0, y0, x1, y0 + 1, -9671572);
        g.fill(x0, y0, x0 + 1, y1, -9671572);
        g.fill(x0, y1 - 1, x1, y1, -13684945);
        g.fill(x1 - 1, y0, x1, y1, -13684945);
        screw(g, x0 + 5.5F, y0 + 5.5F);
        screw(g, x1 - 5.5F, y0 + 5.5F);
        screw(g, x0 + 5.5F, y1 - 5.5F);
        screw(g, x1 - 5.5F, y1 - 5.5F);
    }

    public static void screw(GuiGraphics g, float cx, float cy) {
        Geom.disc(g, cx, cy, 2.7F, -14803426);
        Geom.disc(g, cx, cy, 2.1F, -7303024);
        Geom.disc(g, cx - 0.5F, cy - 0.5F, 1.1F, -4276546);
        Geom.line(g, cx - 1.8F, cy + 1.1F, cx + 1.8F, cy - 1.1F, 0.8F, -14013910, -14013910);
    }

    public static void inset(GuiGraphics g, int x0, int y0, int x1, int y1, int fill) {
        g.fill(x0 - 1, y0 - 1, x1 + 1, y1 + 1, -9671572);
        g.fill(x0 - 1, y0 - 1, x1, y1, -15198184);
        g.fill(x0, y0, x1, y1, fill);
    }

    public static void engraved(GuiGraphics g, Font font, Component text, int x, int y, int color) {
        g.drawString(font, text, x + 1, y + 1, -15066598, false);
        g.drawString(font, text, x, y, color, false);
    }

    public static void engraved(GuiGraphics g, Font font, String text, int x, int y, int color) {
        g.drawString(font, text, x + 1, y + 1, -15066598, false);
        g.drawString(font, text, x, y, color, false);
    }

    public static void heading(GuiGraphics g, Font font, Component text, int x, int y, int w) {
        engraved(g, font, text, x, y, -1644826);
        int from = x + font.width(text) + 4;
        if (from < x + w) {
            g.fill(from, y + 4, x + w, y + 5, -13684945);
            g.fill(from, y + 5, x + w, y + 6, -9671572);
        }
    }

    public static void plate(GuiGraphics g, Font font, Component text, int x, int y, int w) {
        g.fill(x - 1, y - 1, x + w + 1, y + 13, -15000805);
        g.fill(x, y, x + w, y + 12, -4605511);
        g.fill(x, y, x + w, y + 1, -1907998);
        g.fill(x, y + 11, x + w, y + 12, -8421505);

        for (int i = x + 2; i < x + w - 2; i += 3) {
            g.fill(i, y + 2, i + 1, y + 10, 201326592);
        }

        Geom.disc(g, x + 4, y + 6, 1.8F, -9408400);
        Geom.disc(g, x + 4, y + 6, 1.1F, -2697514);
        Geom.disc(g, x + w - 4, y + 6, 1.8F, -9408400);
        Geom.disc(g, x + w - 4, y + 6, 1.1F, -2697514);
        int tw = font.width(text);
        g.drawString(font, text, x + (w - tw) / 2, y + 2, -14869219, false);
    }

    public static void vents(GuiGraphics g, int x, int y, int w, int rows) {
        for (int i = 0; i < rows; i++) {
            int yy = y + i * 4;
            g.fill(x, yy, x + w, yy + 2, -15329770);
            g.fill(x, yy + 2, x + w, yy + 3, -9671572);
        }
    }

    public static void lamp(GuiGraphics g, float cx, float cy, float r, int color, boolean on) {
        Geom.disc(g, cx, cy, r + 2.6F, -15329770);
        Geom.disc(g, cx, cy, r + 2.0F, -8355712);

        for (int i = 0; i < 12; i++) {
            float a = i * (float) (Math.PI * 2) / 12.0F;
            Geom.disc(g, cx + Mth.cos(a) * (r + 1.9F), cy + Mth.sin(a) * (r + 1.9F), 0.45F, -3750202);
        }

        Geom.disc(g, cx, cy, r + 1.1F, -5197648);
        Geom.disc(g, cx, cy, r + 0.4F, -14606047);
        if (on) {
            Geom.disc(g, cx, cy, r * 2.6F, 704643072 | color & 16777215);
            Geom.disc(g, cx, cy, r, color);
            Geom.disc(g, cx - r * 0.3F, cy - r * 0.3F, r * 0.38F, -922746881);
        } else {
            Geom.disc(g, cx, cy, r, shade(color, 0.22F));
            Geom.disc(g, cx - r * 0.3F, cy - r * 0.3F, r * 0.3F, 687865855);
        }
    }

    public static void lamp(GuiGraphics g, Font font, int cx, int cy, int color, boolean on, Component name) {
        lamp(g, cx, cy, 3.6F, color, on);
        int w = font.width(name);
        engraved(g, font, name, cx - w / 2, cy + 8, on ? -1644826 : -4934476);
    }

    public static void readout(GuiGraphics g, Font font, String text, int x, int y, int w, int color) {
        inset(g, x, y, x + w, y + 11, -16777216);
        int tx = x + w - 3 - font.width(text);
        g.drawString(font, text, tx, y + 2, 939524096 | color & 16777215, false);
        g.drawString(font, text, tx, y + 2, color, false);
    }

    public static void readout(GuiGraphics g, Font font, Component name, String value, int x, int y, int w, int valueW, int color) {
        engraved(g, font, name, x, y + 2, -4934476);
        readout(g, font, value, x + w - valueW, y, valueW, color);
    }

    public static void tube(GuiGraphics g, Font font, float cx, float cy, float r) {
        int h = Math.round(r + 23.0F + 7.0F);
        int px0 = Math.round(cx) - h;
        int py0 = Math.round(cy) - h;
        int px1 = Math.round(cx) + h;
        int py1 = Math.round(cy) + h;
        g.fill(px0 - 1, py0 - 1, px1 + 1, py1 + 1, -15658735);
        g.fill(px0, py0, px1, py1, -12434878);
        g.fill(px0, py0, px1, py0 + 1, -9671572);
        g.fill(px0, py0, px0 + 1, py1, -9671572);
        g.fill(px0, py1 - 1, px1, py1, -13684945);
        g.fill(px1 - 1, py0, px1, py1, -13684945);
        screw(g, px0 + 6, py0 + 6);
        screw(g, px1 - 6, py0 + 6);
        screw(g, px0 + 6, py1 - 6);
        screw(g, px1 - 6, py1 - 6);
        Geom.disc(g, cx, cy, r + 15.0F + 1.0F, -16777216);
        Geom.disc(g, cx, cy, r + 15.0F, -15000805);
        Geom.disc(g, cx, cy, r + 15.0F - 2.0F, -13684945);
        Geom.disc(g, cx, cy, r + 15.0F - 3.0F, -14277082);

        for (int b = 0; b < 360; b += 5) {
            float a = b * (float) (Math.PI / 180.0);
            float s = Mth.sin(a);
            float c = -Mth.cos(a);
            float len = b % 30 == 0 ? 6.0F : (b % 10 == 0 ? 4.0F : 2.2F);
            Geom.line(
                g,
                cx + s * (r + 2.5F),
                cy + c * (r + 2.5F),
                cx + s * (r + 2.5F + len),
                cy + c * (r + 2.5F + len),
                b % 30 == 0 ? 1.3F : 0.8F,
                -4934476,
                -4934476
            );
        }

        for (int b = 0; b < 360; b += 30) {
            float a = b * (float) (Math.PI / 180.0);
            String t = Integer.toString(b);
            engraved(
                g,
                font,
                t,
                Math.round(cx + Mth.sin(a) * (r + 23.0F) - font.width(t) / 2.0F),
                Math.round(cy - Mth.cos(a) * (r + 23.0F) - 4.0F),
                b == 0 ? -1644826 : -4934476
            );
        }

        Geom.disc(g, cx, cy, r + 1.6F, -16777216);
        Geom.disc(g, cx, cy, r, -16777216);

        for (int i = 5; i >= 1; i--) {
            Geom.disc(g, cx, cy, r * i / 5.0F, phos(0.025F));
        }
    }

    public static void glass(GuiGraphics g, float cx, float cy, float r) {
        Geom.ring(g, cx, cy, r - 3.0F, 6.0F, 160, 1342177280);
        Geom.ring(g, cx, cy, r - 1.0F, 2.0F, 160, 1610612736);
        arc(g, cx, cy, r * 0.8F, -1.45F, -0.25F, r * 0.07F, 251658239);
        arc(g, cx, cy, r * 0.8F, -1.2F, -0.5F, r * 0.035F, 251658239);
    }

    public static void graticule(GuiGraphics g, float cx, float cy, float r, int rings) {
        for (int i = 1; i < rings; i++) {
            Geom.ring(g, cx, cy, r * i / rings, 1.0F, 128, phos(0.2F));
        }

        for (int b = 0; b < 360; b += 30) {
            float a = b * (float) (Math.PI / 180.0);
            int c = phos(b % 90 == 0 ? 0.2F : 0.09F);
            Geom.line(g, cx, cy, cx + Mth.sin(a) * r, cy - Mth.cos(a) * r, 1.0F, c, c);
        }
    }

    public static void sweep(GuiGraphics g, float cx, float cy, float r, float bearing, float trail) {
        float step = 3.0F;
        int n = Math.round(trail / step);

        for (int i = 0; i < n; i++) {
            float b0 = (bearing - i * step) * (float) (Math.PI / 180.0);
            float b1 = (bearing - (i + 1) * step) * (float) (Math.PI / 180.0);
            float k0 = (float)Math.exp(-i * step / (trail * 0.3));
            float k1 = (float)Math.exp(-(i + 1) * step / (trail * 0.3));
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
                phos(0.05F * k0),
                phos(0.3F * k0),
                phos(0.3F * k1),
                phos(0.05F * k1)
            );
        }

        float a = bearing * (float) (Math.PI / 180.0);
        Geom.line(g, cx, cy, cx + Mth.sin(a) * r, cy - Mth.cos(a) * r, 2.4F, phos(0.35F), 1893193687);
        Geom.line(g, cx, cy, cx + Mth.sin(a) * r, cy - Mth.cos(a) * r, 1.1F, -1056964609, -1);
        Geom.disc(g, cx + Mth.sin(a) * r * 0.97F, cy - Mth.cos(a) * r * 0.97F, 3.5F, phos(0.25F));
        Geom.disc(g, cx, cy, 3.0F, phos(0.35F));
    }

    public static void grain(GuiGraphics g, float cx, float cy, float r, int seed) {
        for (int i = 0; i < 90; i++) {
            float a = hash(seed, i) * (float) (Math.PI * 2);
            float d = Mth.sqrt(hash(i, seed + 7)) * r;
            int x = Math.round(cx + Mth.sin(a) * d);
            int y = Math.round(cy - Mth.cos(a) * d);
            g.fill(x, y, x + 1, y + 1, phos(0.06F + 0.14F * hash(i * 3, seed)));
        }

        for (int i = 0; i < 46; i++) {
            float a = hash(seed / 8, i + 500) * (float) (Math.PI * 2);
            float d = (0.02F + 0.08F * hash(i + 500, seed / 8)) * r;
            int x = Math.round(cx + Mth.sin(a) * d);
            int y = Math.round(cy - Mth.cos(a) * d);
            g.fill(x, y, x + 1 + (i % 3 == 0 ? 1 : 0), y + 1, phos(0.18F + 0.3F * hash(i, seed)));
        }
    }

    public static void blip(GuiGraphics g, float cx, float cy, float x, float y, float glow, boolean friend, int tint) {
        float dx = x - cx;
        float dy = y - cy;
        float d = Math.max(4.0F, Mth.sqrt(dx * dx + dy * dy));
        float b = (float)Math.atan2(dx, -dy);
        float half = Math.max(2.2F / d, 0.027925268F);
        int rgb = tint & 16777215;
        arc(g, cx, cy, d, b - half * 1.4F, b + half * 1.4F, 4.5F, Math.round(0.22F * glow * 255.0F) << 24 | rgb);
        arc(g, cx, cy, d, b - half, b + half, 1.8F, Math.round(Mth.clamp(0.15F + 0.85F * glow, 0.0F, 1.0F) * 255.0F) << 24 | rgb);
        if (friend) {
            arc(g, cx, cy, d + 4.0F, b - half * 0.6F, b + half * 0.6F, 1.4F, Math.round(Mth.clamp(0.1F + 0.7F * glow, 0.0F, 1.0F) * 255.0F) << 24 | rgb);
        }
    }

    static void arc(GuiGraphics g, float cx, float cy, float d, float b0, float b1, float w, int color) {
        int n = 4;
        float ri = d - w / 2.0F;
        float ro = d + w / 2.0F;

        for (int i = 0; i < n; i++) {
            float a0 = b0 + (b1 - b0) * i / n;
            float a1 = b0 + (b1 - b0) * (i + 1) / n;
            Geom.quad(
                g,
                cx + Mth.sin(a0) * ri,
                cy - Mth.cos(a0) * ri,
                cx + Mth.sin(a1) * ri,
                cy - Mth.cos(a1) * ri,
                cx + Mth.sin(a1) * ro,
                cy - Mth.cos(a1) * ro,
                cx + Mth.sin(a0) * ro,
                cy - Mth.cos(a0) * ro,
                color,
                color,
                color,
                color
            );
        }
    }

    public static void glassText(GuiGraphics g, Font font, Component text, int x, int y, float strength) {
        g.drawString(font, text, x, y, Math.round(Mth.clamp(strength, 0.0F, 1.0F) * 255.0F) << 24 | 16777215, false);
    }

    public static class Button extends AbstractButton {
        private final Runnable action;
        private boolean red;
        private boolean guard;

        public Button(int x, int y, int w, int h, Component label, Runnable action) {
            super(x, y, w, h, label);
            this.action = action;
        }

        public CrtKit.Button red() {
            this.red = true;
            return this;
        }

        public CrtKit.Button guard() {
            this.red = true;
            this.guard = true;
            return this;
        }

        public void onPress() {
            this.action.run();
        }

        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            int x = this.getX();
            int y = this.getY();
            int w = this.width;
            int h = this.height;
            boolean hot = this.active && this.isHoveredOrFocused();
            int face = !this.active ? -12698050 : (this.red ? (hot ? -6250336 : -8224126) : (hot ? -8224126 : -9934744));
            if (this.guard) {
                g.fill(x - 4, y - 4, x + w + 4, y + h + 4, -15658735);
                g.enableScissor(x - 3, y - 3, x + w + 3, y + h + 3);

                for (int s = -h - 8; s < w + 8; s += 6) {
                    Geom.quad(
                        g,
                        x - 3 + s,
                        y + h + 3,
                        x - 3 + s + 3,
                        y + h + 3,
                        x - 3 + s + 3 + h + 6,
                        y - 3,
                        x - 3 + s + h + 6,
                        y - 3,
                        -1513240,
                        -1513240,
                        -1513240,
                        -1513240
                    );
                }

                g.disableScissor();
                if (!this.active) {
                    g.fill(x - 3, y - 3, x + w + 3, y + h + 3, 1879048192);
                }
            }

            g.fill(x - 1, y - 1, x + w + 1, y + h + 1, -15658735);
            g.fill(x, y, x + w, y + h, face);
            g.fill(x, y, x + w, y + 1, CrtKit.shade(face, 1.35F));
            g.fill(x, y, x + 1, y + h, CrtKit.shade(face, 1.25F));
            g.fill(x, y + h - 1, x + w, y + h, CrtKit.shade(face, 0.6F));
            g.fill(x + w - 1, y, x + w, y + h, CrtKit.shade(face, 0.65F));
            Font font = Minecraft.getInstance().font;
            int tx = x + (w - font.width(this.getMessage())) / 2;
            int ty = y + (h - 8) / 2;
            g.drawString(font, this.getMessage(), tx + 1, ty + 1, -1879048192, false);
            g.drawString(font, this.getMessage(), tx, ty, this.active ? -1644826 : -7500403, false);
        }

        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    public static final class Phosphor {
        private final Map<Integer, double[]> painted = new HashMap<>();
        private float last = Float.NaN;
        private float from;
        private float span;

        public void begin(float bearing) {
            if (Float.isNaN(bearing)) {
                this.span = -1.0F;
            } else {
                float turn = Float.isNaN(this.last) ? 0.0F : Mth.wrapDegrees(bearing - this.last);
                if (Math.abs(turn) > 120.0F) {
                    turn = 0.0F;
                }

                this.from = turn < 0.0F ? bearing : (Float.isNaN(this.last) ? bearing : this.last);
                this.span = Math.abs(turn);
                this.last = bearing;
            }
        }

        public void see(int id, float bearing, double x, double y, double z) {
            boolean crossed = this.span < 0.0F || this.span > 0.0F && Mth.positiveModulo(bearing - this.from, 360.0F) <= this.span;
            if (crossed) {
                this.painted.put(id, new double[]{x, y, z, System.currentTimeMillis()});
            }
        }

        public double[] at(int id) {
            return this.painted.get(id);
        }

        public float glow(int id, float tau) {
            double[] p = this.painted.get(id);
            return p == null ? 0.0F : (float)Math.exp(-(System.currentTimeMillis() - p[3]) / tau);
        }

        public void forget(long millis) {
            long now = System.currentTimeMillis();
            this.painted.values().removeIf(p -> now - p[3] > millis);
        }

        public Iterable<Entry<Integer, double[]>> all() {
            return this.painted.entrySet();
        }
    }
}
