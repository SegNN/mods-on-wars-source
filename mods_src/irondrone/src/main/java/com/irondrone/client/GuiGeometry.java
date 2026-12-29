package com.irondrone.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

final class GuiGeometry {
    private static final int SEGMENTS = 160;
    static final int EDGE = -1946157056;

    private GuiGeometry() {
    }

    static float begin(GuiGraphics g) {
        float s = (float)Minecraft.getInstance().getWindow().getGuiScale();
        g.flush();
        g.pose().pushPose();
        g.pose().scale(1.0F / s, 1.0F / s, 1.0F);
        return s;
    }

    static VertexConsumer buffer(GuiGraphics g) {
        return g.bufferSource().getBuffer(RenderType.gui());
    }

    static void end(GuiGraphics g) {
        g.flush();
        g.pose().popPose();
    }

    static int rgb(int rgb, int alpha) {
        return Mth.clamp(alpha, 0, 255) << 24 | rgb & 16777215;
    }

    static void quad(
        VertexConsumer vc, Matrix4f m, float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4, int c1, int c2, int c3, int c4
    ) {
        float area = x1 * y2 - x2 * y1 + x2 * y3 - x3 * y2 + x3 * y4 - x4 * y3 + x4 * y1 - x1 * y4;
        if (area > 0.0F) {
            vc.addVertex(m, x4, y4, 0.0F).setColor(c4);
            vc.addVertex(m, x3, y3, 0.0F).setColor(c3);
            vc.addVertex(m, x2, y2, 0.0F).setColor(c2);
            vc.addVertex(m, x1, y1, 0.0F).setColor(c1);
        } else {
            vc.addVertex(m, x1, y1, 0.0F).setColor(c1);
            vc.addVertex(m, x2, y2, 0.0F).setColor(c2);
            vc.addVertex(m, x3, y3, 0.0F).setColor(c3);
            vc.addVertex(m, x4, y4, 0.0F).setColor(c4);
        }
    }

    static void disc(VertexConsumer vc, Matrix4f m, float cx, float cy, float r, int middle, int edge) {
        int n = Math.max(16, (int)(r * 1.5F));

        for (int i = 0; i < n; i++) {
            float a0 = (float) (Math.PI * 2) * i / n;
            float a1 = (float) (Math.PI * 2) * (i + 1) / n;
            quad(vc, m, cx, cy, cx + Mth.cos(a1) * r, cy + Mth.sin(a1) * r, cx + Mth.cos(a0) * r, cy + Mth.sin(a0) * r, cx, cy, middle, edge, edge, middle);
        }
    }

    static void ring(VertexConsumer vc, Matrix4f m, float cx, float cy, float r, float w, int color) {
        int n = Math.max(24, Math.min(160, (int)(r * 2.0F)));

        for (int i = 0; i < n; i++) {
            arc(vc, m, cx, cy, r, w, (float) (Math.PI * 2) * i / n, (float) (Math.PI * 2) * (i + 1) / n, color);
        }
    }

    static void arc(VertexConsumer vc, Matrix4f m, float cx, float cy, float r, float w, float a0, float a1, int color) {
        float ri = r - w / 2.0F;
        float ro = r + w / 2.0F;
        quad(
            vc,
            m,
            cx + Mth.cos(a0) * ri,
            cy + Mth.sin(a0) * ri,
            cx + Mth.cos(a1) * ri,
            cy + Mth.sin(a1) * ri,
            cx + Mth.cos(a1) * ro,
            cy + Mth.sin(a1) * ro,
            cx + Mth.cos(a0) * ro,
            cy + Mth.sin(a0) * ro,
            color,
            color,
            color,
            color
        );
    }

    static void arcs(VertexConsumer vc, Matrix4f m, float cx, float cy, float r, float w, float a0, float a1, int color) {
        int n = Math.max(1, (int)Math.ceil(Math.abs(a1 - a0) / 0.12F));

        for (int i = 0; i < n; i++) {
            arc(vc, m, cx, cy, r, w, a0 + (a1 - a0) * i / n, a0 + (a1 - a0) * (i + 1) / n, color);
        }
    }

    static void line(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, float w, int c0, int c1) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (!(len < 0.001F)) {
            float nx = -dy / len * w / 2.0F;
            float ny = dx / len * w / 2.0F;
            quad(vc, m, x0 + nx, y0 + ny, x0 - nx, y0 - ny, x1 - nx, y1 - ny, x1 + nx, y1 + ny, c0, c0, c1, c1);
        }
    }

    static void corners(VertexConsumer vc, Matrix4f m, float cx, float cy, float h, float arm, float w, int color) {
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                float x = cx + sx * h;
                float y = cy + sy * h;
                line(vc, m, x, y, x - sx * arm, y, w, color, color);
                line(vc, m, x, y, x, y - sy * arm, w, color, color);
            }
        }
    }

    static void stroke(VertexConsumer vc, Matrix4f m, float s, boolean edge, float x0, float y0, float x1, float y1, int colour) {
        stroke(vc, m, s, edge, x0, y0, x1, y1, 0.55F, colour);
    }

    static void stroke(VertexConsumer vc, Matrix4f m, float s, boolean edge, float x0, float y0, float x1, float y1, float w, int colour) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = Mth.sqrt(dx * dx + dy * dy);
        float o = edge ? 0.4F / Math.max(len, 0.001F) : 0.0F;
        int c = edge ? -1946157056 : colour;
        line(vc, m, (x0 - dx * o) * s, (y0 - dy * o) * s, (x1 + dx * o) * s, (y1 + dy * o) * s, (edge ? w + 0.8F : w) * s, c, c);
    }

    static void triangle(VertexConsumer vc, Matrix4f m, float s, boolean edge, float x0, float y0, float x1, float y1, float x2, float y2, int colour) {
        float mx = (x0 + x1 + x2) / 3.0F;
        float my = (y0 + y1 + y2) / 3.0F;
        float k = edge ? 1.35F : 1.0F;
        int c = edge ? -1946157056 : colour;
        quad(
            vc,
            m,
            (mx + (x0 - mx) * k) * s,
            (my + (y0 - my) * k) * s,
            (mx + (x1 - mx) * k) * s,
            (my + (y1 - my) * k) * s,
            (mx + (x2 - mx) * k) * s,
            (my + (y2 - my) * k) * s,
            (mx + (x2 - mx) * k) * s,
            (my + (y2 - my) * k) * s,
            c,
            c,
            c,
            c
        );
    }
}
