package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.MunitionTypes;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TextureStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class TabletSkin {
    public static final int BG = -16185079;
    public static final int WELL = -15527149;
    public static final int HOVER = -14474461;
    public static final int EDGE = -13619152;
    public static final int RULE = -14803426;
    public static final int FAINT = -9671572;
    public static final int MUTED = -5526613;
    public static final int LIGHT = -2171170;
    public static final int WHITE = -328966;
    private static final List<String> ICONS = List.of(
        "squad attack tower ramps me camera radar cross cube flag link map drone log bookmark gear bars full fold pin focus close up down left right alt stack plus minus tune mouse help pan start waypoint end undo redo trash check launch reset clock pause play stop save enter exit swap bot ammo net foe all off stow shield bell chart sam gun brand"
            .split(" ")
    );
    static final List<MunitionTypes> TYPES = Arrays.stream(
            "orion geran2 mq9 geran4 geran5 fp1 fp2 hornet lancet p1_sun banderol storm_shadow taurus kh101 fp5 neptune su24m tu95ms atacms iskander"
                .split(" ")
        )
        .map(MunitionTypes::byId)
        .toList();
    private static final List<String> MUNITIONS = List.of(
        "b8m1 fab250 kh25ml aim9 aim120 mk82 r73 r27 himars_pod_he himars_pod_cluster tornado_rockets_he tornado_rockets_cluster ammo_crate ammo_crates strela_missile avenger_missile roland_missile osa_missile tor_missile buk_missile buk_m3_missile iris_t_missile s300_missile patriot_missile"
            .split(" ")
    );
    private static final ResourceLocation ICON_SHEET = texture("icons");
    private static final ResourceLocation THUMBS = texture("thumbs");
    private static final ResourceLocation LOADS = texture("munitions");
    static float px = 0.5F;
    static ShaderInstance shader;
    private static final ShaderStateShard SHADER = new ShaderStateShard(() -> shader != null ? shader : GameRenderer.getPositionTexColorShader());
    private static final Map<ResourceLocation, RenderType> SMOOTH = new HashMap<>();
    private static final int PLAIN = 0;
    private static final int BOLD = 1;
    private static final int LEANING = 3;
    private static final Style STRONG = Style.EMPTY.withBold(true);
    private static final Style LEAN = Style.EMPTY.withBold(true).withItalic(true);
    static int dots;
    private static final float COMMON = 13.0F;

    private TabletSkin() {
    }

    static ResourceLocation texture(String name) {
        return IronDrone.id("textures/gui/tablet/" + name + ".png");
    }

    public static int alpha(int color, float a) {
        return Math.round((color >>> 24) * Mth.clamp(a, 0.0F, 1.0F)) << 24 | color & 16777215;
    }

    private static void sheet(GuiGraphics g, float x, float y, float w, float h, float r, float soft, int c) {
        if (!(w <= 0.0F) && !(h <= 0.0F) && c >>> 24 != 0) {
            float f = Math.min(soft, Math.min(w, h));
            r = Mth.clamp(r, f / 2.0F, Math.max(f / 2.0F, Math.min(w, h) / 2.0F));
            float in = r - f / 2.0F;
            float out = r + f / 2.0F;
            int n = r < 1.0F ? 1 : Mth.clamp(Math.round(r * 0.8F) + 2, 3, 10);
            int total = 4 * (n + 1);
            int clear = c & 16777215;
            float[] ix = new float[total];
            float[] iy = new float[total];
            float[] ox = new float[total];
            float[] oy = new float[total];
            int i = 0;

            for (int p = 0; i < 4; i++) {
                float cx = i != 0 && i != 3 ? x + r : x + w - r;
                float cy = i < 2 ? y + h - r : y + r;

                for (int j = 0; j <= n; p++) {
                    float a = (i + (float)j / n) * (float) (Math.PI / 2);
                    float ca = Mth.cos(a);
                    float sa = Mth.sin(a);
                    ix[p] = cx + ca * in;
                    iy[p] = cy + sa * in;
                    ox[p] = cx + ca * out;
                    oy[p] = cy + sa * out;
                    j++;
                }
            }

            float mx = x + w / 2.0F;
            float my = y + h / 2.0F;

            for (int p = 0; p < total; p += 2) {
                int q = (p + 1) % total;
                int s = (p + 2) % total;
                Geom.quad(g, mx, my, ix[p], iy[p], ix[q], iy[q], ix[s], iy[s], c, c, c, c);
            }

            for (int p = 0; p < total; p++) {
                int q = (p + 1) % total;
                Geom.quad(g, ix[p], iy[p], ix[q], iy[q], ox[q], oy[q], ox[p], oy[p], c, c, clear, clear);
            }
        }
    }

    public static void round(GuiGraphics g, float x, float y, float w, float h, float r, int c) {
        sheet(g, x, y, w, h, r, px, c);
    }

    public static void glow(GuiGraphics g, float x, float y, float w, float h, float r, float soft, int c) {
        sheet(g, x, y, w, h, r, soft, c);
    }

    public static void card(GuiGraphics g, float x, float y, float w, float h, float radius, int fill, int line) {
        round(g, x, y, w, h, radius, line);
        round(g, x + 0.6F, y + 0.6F, w - 1.2F, h - 1.2F, radius - 0.6F, fill);
    }

    public static void shadow(GuiGraphics g, float x, float y, float w, float h, float r, float a) {
        sheet(g, x - 1.0F, y + 2.0F, w + 2.0F, h + 2.0F, r + 2.0F, 12.0F, alpha(-16777216, 0.55F * a));
    }

    public static void disc(GuiGraphics g, float cx, float cy, float r, int c) {
        sheet(g, cx - r, cy - r, r * 2.0F, r * 2.0F, r, px, c);
    }

    public static void ring(GuiGraphics g, float cx, float cy, float r, float w, int c) {
        if (!(r <= 0.0F) && c >>> 24 != 0) {
            float f = px;
            if (w < f) {
                c = alpha(c, w / f);
                w = f;
            }

            float a = Math.max(0.0F, r - w / 2.0F - f / 2.0F);
            float b = Math.max(0.0F, r - w / 2.0F + f / 2.0F);
            float d = r + w / 2.0F - f / 2.0F;
            float e = r + w / 2.0F + f / 2.0F;
            int n = Mth.clamp(Math.round(r * 1.4F) + 10, 14, 56);
            int clear = c & 16777215;

            for (int i = 0; i < n; i++) {
                float a0 = (float) (Math.PI * 2) * i / n;
                float a1 = (float) (Math.PI * 2) * (i + 1) / n;
                float c0 = Mth.cos(a0);
                float s0 = Mth.sin(a0);
                float c1 = Mth.cos(a1);
                float s1 = Mth.sin(a1);
                Geom.quad(g, cx + c0 * a, cy + s0 * a, cx + c1 * a, cy + s1 * a, cx + c1 * b, cy + s1 * b, cx + c0 * b, cy + s0 * b, clear, clear, c, c);
                Geom.quad(g, cx + c0 * b, cy + s0 * b, cx + c1 * b, cy + s1 * b, cx + c1 * d, cy + s1 * d, cx + c0 * d, cy + s0 * d, c, c, c, c);
                Geom.quad(g, cx + c0 * d, cy + s0 * d, cx + c1 * d, cy + s1 * d, cx + c1 * e, cy + s1 * e, cx + c0 * e, cy + s0 * e, c, c, clear, clear);
            }
        }
    }

    public static void line(GuiGraphics g, float x0, float y0, float x1, float y1, float w, int c) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (!(len < 0.001F) && c >>> 24 != 0) {
            float f = px;
            if (w < f) {
                c = alpha(c, w / f);
                w = f;
            }

            float nx = -dy / len;
            float ny = dx / len;
            float a = (w - f) / 2.0F;
            float b = (w + f) / 2.0F;
            int clear = c & 16777215;
            Geom.quad(g, x0 + nx * a, y0 + ny * a, x0 - nx * a, y0 - ny * a, x1 - nx * a, y1 - ny * a, x1 + nx * a, y1 + ny * a, c, c, c, c);
            Geom.quad(g, x0 + nx * b, y0 + ny * b, x0 + nx * a, y0 + ny * a, x1 + nx * a, y1 + ny * a, x1 + nx * b, y1 + ny * b, clear, c, c, clear);
            Geom.quad(g, x0 - nx * a, y0 - ny * a, x0 - nx * b, y0 - ny * b, x1 - nx * b, y1 - ny * b, x1 - nx * a, y1 - ny * a, c, clear, clear, c);
        }
    }

    public static void triangle(GuiGraphics g, float x0, float y0, float x1, float y1, float x2, float y2, int c) {
        Geom.quad(g, x0, y0, x1, y1, x2, y2, x2, y2, c, c, c, c);
        line(g, x0, y0, x1, y1, px, c);
        line(g, x1, y1, x2, y2, px, c);
        line(g, x2, y2, x0, y0, px, c);
    }

    public static void rule(GuiGraphics g, float x0, float y, float x1, int c) {
        Ui.rect(g, x0, y, x1, y + Math.max(px, 0.5F), c, 0);
    }

    private static RenderType smooth(ResourceLocation tex) {
        return SMOOTH.computeIfAbsent(
            tex,
            t -> RenderType.create(
                "irondrone_tablet",
                DefaultVertexFormat.POSITION_TEX_COLOR,
                Mode.QUADS,
                1536,
                false,
                false,
                CompositeState.builder()
                    .setShaderState(SHADER)
                    .setTextureState(new TextureStateShard(t, true, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .createCompositeState(false)
            )
        );
    }

    static void quad(GuiGraphics g, ResourceLocation tex, float x, float y, float w, float h, float u, float v, float du, float dv, int color) {
        Matrix4f m = g.pose().last().pose();
        VertexConsumer vc = g.bufferSource().getBuffer(smooth(tex));
        vc.addVertex(m, x, y, 0.0F).setUv(u, v).setColor(color);
        vc.addVertex(m, x, y + h, 0.0F).setUv(u, v + dv).setColor(color);
        vc.addVertex(m, x + w, y + h, 0.0F).setUv(u + du, v + dv).setColor(color);
        vc.addVertex(m, x + w, y, 0.0F).setUv(u + du, v).setColor(color);
    }

    public static void icon(GuiGraphics g, String key, float cx, float cy, float size, int color) {
        int i = ICONS.indexOf(key);
        if (i >= 0 && size > 0.0F) {
            quad(g, ICON_SHEET, cx - size / 2.0F, cy - size / 2.0F, size, size, i % 8 / 8.0F, i / 8 / 8.0F, 0.125F, 0.125F, color);
        }
    }

    static void thumbnail(GuiGraphics g, MunitionTypes type, float cx, float cy, float width, int color) {
        int i = TYPES.indexOf(type);
        if (i >= 0) {
            quad(g, THUMBS, cx - width / 2.0F, cy - width * 0.28125F, width, width * 0.5625F, i % 5 * 0.2F, i / 5 * 0.25F, 0.2F, 0.25F, color);
        }
    }

    static void munition(GuiGraphics g, String name, float cx, float cy, float width, int color) {
        int i = MUNITIONS.indexOf(name);
        if (i >= 0) {
            quad(g, LOADS, cx - width / 2.0F, cy - width * 0.28125F, width, width * 0.5625F, i % 6 / 6.0F, i / 6 * 0.25F, 0.16666667F, 0.25F, color);
        }
    }

    private static int dot(float size) {
        if (dots > 0) {
            return size < 18.85F ? dots : Math.max(dots, Math.round(dots * size / 16.9F));
        } else {
            float real = size / px;
            return real < 11.0F ? 1 : Math.max(2, (int)(real / 12.0F + 0.4F));
        }
    }

    private static int width(Font font, String s, boolean bold) {
        return Math.max(0, (bold ? font.width(FormattedCharSequence.forward(s, STRONG)) : font.width(s)) - 1);
    }

    public static float measure(String s, float size, boolean strong) {
        return width(Minecraft.getInstance().font, s, strong) * dot(size) * px;
    }

    public static void text(GuiGraphics g, String s, float x, float cy, float size, int color, float align, float max, boolean bold) {
        write(g, s, x, cy, size, color, align, max, bold ? 1 : 0, 0.0F);
    }

    private static float write(GuiGraphics g, String s, float x, float cy, float size, int color, float align, float max, int style, float gap) {
        if (!s.isEmpty() && !(max <= 0.0F) && color >>> 24 >= 4) {
            Font font = Minecraft.getInstance().font;
            boolean bold = (style & 1) != 0;
            boolean lean = style == 3;
            int n = dot(size);
            int space = Math.round(gap / px);
            int spread = space * s.length();
            float room = max / px + 0.5F;
            int len = width(font, s, bold);
            if (bold && !lean && len * n + spread > room) {
                bold = false;
                len = width(font, s, false);
            }

            while (n > 1 && len * n + spread > room) {
                n--;
            }

            if (space == 0 && len * n > room) {
                s = font.plainSubstrByWidth(s, Math.max(0, (int)room - font.width("..."))) + "...";
                len = width(font, s, bold);
            }

            float d = n * px;
            float total = len * d + spread * px;
            float left = x - align * total;
            float top = cy - 3.5F * d;
            Matrix4f m = g.pose().last().pose();
            float scale = (float)Minecraft.getInstance().getWindow().getGuiScale();
            if (Math.abs(m.m10()) < 1.0E-4F
                && Math.abs(m.m01()) < 1.0E-4F
                && Math.abs(m.m00() * scale * px - 1.0F) < 0.004F
                && Math.abs(m.m11() * scale * px - 1.0F) < 0.004F) {
                left = (Math.round((m.m00() * left + m.m30()) * scale) / scale - m.m30()) / m.m00();
                top = (Math.round((m.m11() * top + m.m31()) * scale) / scale - m.m31()) / m.m11();
            }

            Style look = lean ? LEAN : (bold ? STRONG : Style.EMPTY);
            if (space == 0) {
                put(g, font, s, look, left, top, d, color);
            } else {
                float pen = left;

                for (int i = 0; i < s.length(); i++) {
                    String one = s.substring(i, i + 1);
                    put(g, font, one, look, pen, top, d, color);
                    pen += (width(font, one, bold) + 1) * d + space * px;
                }
            }

            return left + total;
        } else {
            return x;
        }
    }

    private static void put(GuiGraphics g, Font font, String s, Style look, float x, float y, float d, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(d, d, 1.0F);
        if (look == Style.EMPTY) {
            g.drawString(font, s, 0, 0, color, false);
        } else {
            g.drawString(font, FormattedCharSequence.forward(s, look), 0, 0, color, false);
        }

        g.pose().popPose();
    }

    public static void label(GuiGraphics g, String s, float x, float cy, float size, int color, float max) {
        text(g, s, x, cy, size, color, 0.0F, max, false);
    }

    public static void strong(GuiGraphics g, String s, float x, float cy, float size, int color, float max) {
        text(g, s, x, cy, size, color, 0.0F, max, true);
    }

    public static void right(GuiGraphics g, String s, float x, float cy, float size, int color, float max) {
        text(g, s, x, cy, size, color, 1.0F, max, false);
    }

    public static void center(GuiGraphics g, String s, float x, float cy, float size, int color, float max) {
        text(g, s, x, cy, size, color, 0.5F, max, true);
    }

    public static float spaced(GuiGraphics g, String s, float x, float cy, float size, int color, float gap, boolean bold) {
        return write(g, s, x, cy, size, color, 0.0F, 100000.0F, bold ? 1 : 0, gap);
    }

    public static void slanted(GuiGraphics g, String s, float x, float cy, float size, int color) {
        write(g, s, x, cy, size, color, 0.0F, 100000.0F, 3, 0.0F);
    }
}
