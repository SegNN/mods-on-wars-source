package com.irondrone.client.map;

import com.irondrone.client.Geom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class MapDraw {
    public static final int LAUNCH = -1842205;
    public static final int TARGET = -1;
    private static final float DASH = 2.0F;
    private static final float GAP = 4.0F;
    private static int clipX0 = -1073741824;
    private static int clipY0 = -1073741824;
    private static int clipX1 = 1073741823;
    private static int clipY1 = 1073741823;
    private static final List<int[]> TAGS = new ArrayList<>();

    private MapDraw() {
    }

    public static void clip(int x, int y, int w, int h) {
        TAGS.clear();
        clipX0 = x - 4;
        clipY0 = y - 4;
        clipX1 = x + w + 4;
        clipY1 = y + h + 4;
    }

    private static boolean visible(float x, float y) {
        return x >= clipX0 && x <= clipX1 && y >= clipY0 && y <= clipY1;
    }

    public static void line(GuiGraphics g, int x0, int y0, int x1, int y1, int r, int color) {
        Geom.line(g, x0 + 0.5F, y0 + 0.5F, x1 + 0.5F, y1 + 0.5F, 2 * r + 1, color, color);
    }

    public static void chevron(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double len = Math.sqrt(dx * dx + dy * dy);
        if (!(len < 30.0)) {
            dx /= len;
            dy /= len;
            int mx = (x0 + x1) / 2;
            int my = (y0 + y1) / 2;

            for (int side = -1; side <= 1; side += 2) {
                int ex = (int)Math.round(mx - dx * 5.0 + side * -dy * 4.0);
                int ey = (int)Math.round(my - dy * 5.0 + side * dx * 4.0);
                line(g, mx, my, ex, ey, 1, -1342177280);
            }

            for (int side = -1; side <= 1; side += 2) {
                int ex = (int)Math.round(mx - dx * 5.0 + side * -dy * 4.0);
                int ey = (int)Math.round(my - dy * 5.0 + side * dx * 4.0);
                line(g, mx, my, ex, ey, 0, color);
            }
        }
    }

    public static void dotted(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (!(len < 1.0F)) {
            float ux = dx / len;
            float uy = dy / len;

            for (float s = 0.0F; s < len; s += 6.0F) {
                float ax = x0 + ux * s;
                float ay = y0 + uy * s;
                float e = Math.min(len, s + 2.0F);
                if (visible(ax, ay)) {
                    Geom.line(g, ax + 0.5F, ay + 0.5F, x0 + ux * e + 0.5F, y0 + uy * e + 0.5F, 1.0F, color, color);
                }
            }
        }
    }

    public static void circle(GuiGraphics g, int cx, int cy, int r, int color) {
        if (cx + r >= clipX0 && cx - r <= clipX1 && cy + r >= clipY0 && cy - r <= clipY1) {
            int n = Math.min(2000, Math.max(16, (int)((float) (Math.PI * 2) * r / 6.0F)));
            float step = (float) (Math.PI * 2) / n;
            float dash = step * 2.0F / 6.0F;

            for (int i = 0; i < n; i++) {
                float a = i * step;
                float x = cx + Mth.cos(a) * r;
                float y = cy + Mth.sin(a) * r;
                if (visible(x, y)) {
                    Geom.line(g, x + 0.5F, y + 0.5F, cx + Mth.cos(a + dash) * r + 0.5F, cy + Mth.sin(a + dash) * r + 0.5F, 1.0F, color, color);
                }
            }
        }
    }

    public static void zone(GuiGraphics g, float cx, float cy, float r, int color) {
        edge(g, cx, cy, r, color, null);
    }

    public static void zone(GuiGraphics g, float cx, float cy, float r, int color, double blocks) {
        edge(g, cx, cy, r, color, null);
        if (blocks > 0.0 && r > 28.0F) {
            rangeTag(g, cx, cy - r, color, blocks);
        }
    }

    private static void union(GuiGraphics g, List<float[]> zones, int color) {
        List<float[]> kept = new ArrayList<>();

        label56:
        for (float[] a : zones) {
            for (float[] b : kept) {
                if (Math.abs(a[0] - b[0]) < 0.5F && Math.abs(a[1] - b[1]) < 0.5F && Math.abs(a[2] - b[2]) < 0.5F) {
                    continue label56;
                }
            }

            kept.add(a);
        }

        for (float[] a : kept) {
            List<float[]> others = new ArrayList<>();
            boolean inside = false;

            for (float[] bx : kept) {
                if (bx != a) {
                    float d = Mth.sqrt((a[0] - bx[0]) * (a[0] - bx[0]) + (a[1] - bx[1]) * (a[1] - bx[1]));
                    if (d + a[2] <= bx[2] + 0.5F) {
                        inside = true;
                        break;
                    }

                    if (d < a[2] + bx[2]) {
                        others.add(bx);
                    }
                }
            }

            if (!inside) {
                edge(g, a[0], a[1], a[2], color, others);
            }
        }
    }

    private static void edge(GuiGraphics g, float cx, float cy, float r, int color, @Nullable List<float[]> others) {
        if (!(cx + r < clipX0) && !(cx - r > clipX1) && !(cy + r < clipY0) && !(cy - r > clipY1)) {
            float band = Math.min(9.0F, r * 0.25F);
            int rgb = color & 16777215;
            int edge = -671088640 | rgb;
            int shade = 805306368 | rgb;
            int clear = rgb;
            int dark = 1879048192;
            int n = Math.min(2400, Math.max(32, (int)((float) (Math.PI * 2) * r / 3.0F)));
            float step = (float) (Math.PI * 2) / n;
            float ri = r - band;

            for (int i = 0; i < n; i++) {
                float a0 = i * step;
                float a1 = a0 + step;
                float c0 = Mth.cos(a0);
                float s0 = Mth.sin(a0);
                float c1 = Mth.cos(a1);
                float s1 = Mth.sin(a1);
                if ((
                        visible(cx + c0 * r, cy + s0 * r)
                            || visible(cx + c1 * r, cy + s1 * r)
                            || visible(cx + c0 * ri, cy + s0 * ri)
                            || visible(cx + c1 * ri, cy + s1 * ri)
                    )
                    && (others == null || !covered(cx + Mth.cos(a0 + step / 2.0F) * r, cy + Mth.sin(a0 + step / 2.0F) * r, others))) {
                    Geom.quad(
                        g,
                        cx + c0 * r,
                        cy + s0 * r,
                        cx + c1 * r,
                        cy + s1 * r,
                        cx + c1 * ri,
                        cy + s1 * ri,
                        cx + c0 * ri,
                        cy + s0 * ri,
                        shade,
                        shade,
                        clear,
                        clear
                    );
                    float ro = r + 0.5F;
                    float re = r - 1.0F;
                    Geom.quad(
                        g,
                        cx + c0 * (ro + 0.5F),
                        cy + s0 * (ro + 0.5F),
                        cx + c1 * (ro + 0.5F),
                        cy + s1 * (ro + 0.5F),
                        cx + c1 * ro,
                        cy + s1 * ro,
                        cx + c0 * ro,
                        cy + s0 * ro,
                        dark,
                        dark,
                        dark,
                        dark
                    );
                    Geom.quad(
                        g,
                        cx + c0 * ro,
                        cy + s0 * ro,
                        cx + c1 * ro,
                        cy + s1 * ro,
                        cx + c1 * re,
                        cy + s1 * re,
                        cx + c0 * re,
                        cy + s0 * re,
                        edge,
                        edge,
                        edge,
                        edge
                    );
                }
            }
        }
    }

    private static boolean covered(float x, float y, List<float[]> circles) {
        for (float[] c : circles) {
            float dx = x - c[0];
            float dy = y - c[1];
            if (dx * dx + dy * dy < (c[2] - 0.25F) * (c[2] - 0.25F)) {
                return true;
            }
        }

        return false;
    }

    private static void rangeTag(GuiGraphics g, float x, float y, int color, double blocks) {
        Font font = Minecraft.getInstance().font;
        String figure = blocks < 1000.0
            ? Long.toString(Math.round(blocks / 10.0) * 10L)
            : (
                !(blocks % 1000.0 < 50.0) && !(blocks % 1000.0 >= 950.0)
                    ? String.format(Locale.ROOT, "%.1f", blocks / 1000.0)
                    : Long.toString(Math.round(blocks / 1000.0))
            );
        Component text = Component.translatable(blocks < 1000.0 ? "gui.irondrone.map.range.m" : "gui.irondrone.map.range.km", new Object[]{figure});
        int w = font.width(text) + 8;
        int x0 = Math.round(x) - w / 2;
        int y0 = Math.round(y) - 6;
        int x1 = x0 + w;
        int y1 = y0 + 12;
        if (x0 >= clipX0 + 4 && x1 <= clipX1 - 4 && y0 >= clipY0 + 4 && y1 <= clipY1 - 4) {
            for (int[] t : TAGS) {
                if (x0 < t[2] && x1 > t[0] && y0 < t[3] && y1 > t[1]) {
                    return;
                }
            }

            TAGS.add(new int[]{x0, y0, x1, y1});
            g.fill(x0, y0, x1, y1, -536870912);
            outline(g, x0, y0, x1, y1, -1073741824 | color & 16777215);
            g.drawString(font, text, x0 + 4, y0 + 2, 0xFF000000 | color & 16777215, false);
        }
    }

    public static void outline(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        g.fill(x0, y0, x1, y0 + 1, color);
        g.fill(x0, y1 - 1, x1, y1, color);
        g.fill(x0, y0, x0 + 1, y1, color);
        g.fill(x1 - 1, y0, x1, y1, color);
    }

    public static final class Zones {
        private final Map<Integer, List<float[]>> byColour = new LinkedHashMap<>();

        public void add(float cx, float cy, float r, int color) {
            this.byColour.computeIfAbsent(color, c -> new ArrayList<>()).add(new float[]{cx, cy, r});
        }

        public void draw(GuiGraphics g) {
            this.byColour.forEach((color, zones) -> MapDraw.union(g, (List<float[]>)zones, color));
        }
    }
}
