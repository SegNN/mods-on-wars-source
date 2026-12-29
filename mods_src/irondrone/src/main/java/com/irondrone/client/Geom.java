package com.irondrone.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class Geom {
    private Geom() {
    }

    private static VertexConsumer buffer(GuiGraphics g) {
        return g.bufferSource().getBuffer(RenderType.gui());
    }

    public static void quad(GuiGraphics g, float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4, int c1, int c2, int c3, int c4) {
        VertexConsumer vc = buffer(g);
        Matrix4f m = g.pose().last().pose();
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

    public static void line(GuiGraphics g, float x0, float y0, float x1, float y1, float w, int c0, int c1) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (!(len < 0.001F)) {
            float nx = -dy / len * w / 2.0F;
            float ny = dx / len * w / 2.0F;
            quad(g, x0 + nx, y0 + ny, x0 - nx, y0 - ny, x1 - nx, y1 - ny, x1 + nx, y1 + ny, c0, c0, c1, c1);
        }
    }

    public static void disc(GuiGraphics g, float cx, float cy, float r, int color) {
        int n = Mth.clamp((int)(r * 1.5F), 16, 256);

        for (int i = 0; i < n; i++) {
            float a0 = (float) (Math.PI * 2) * i / n;
            float a1 = (float) (Math.PI * 2) * (i + 1) / n;
            quad(g, cx, cy, cx + Mth.cos(a1) * r, cy + Mth.sin(a1) * r, cx + Mth.cos(a0) * r, cy + Mth.sin(a0) * r, cx, cy, color, color, color, color);
        }
    }

    public static void ring(GuiGraphics g, float cx, float cy, float r, float w, int segments, int color) {
        float ri = r - w / 2.0F;
        float ro = r + w / 2.0F;

        for (int i = 0; i < segments; i++) {
            float a0 = (float) (Math.PI * 2) * i / segments;
            float a1 = (float) (Math.PI * 2) * (i + 1) / segments;
            quad(
                g,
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
    }
}
