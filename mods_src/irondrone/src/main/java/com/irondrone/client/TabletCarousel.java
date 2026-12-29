package com.irondrone.client;

import com.irondrone.entity.MunitionTypes;
import java.util.EnumMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class TabletCarousel {
    private final EnumMap<MunitionTypes, ResourceLocation> sheets = new EnumMap<>(MunitionTypes.class);
    private MunitionTypes previous;
    private MunitionTypes current;
    private int direction = 1;
    private long started;
    private float duration = 540.0F;
    private float fromX;
    private float fromTurn;
    private float fromScale = 1.0F;

    private static float smooth(float x, float a, float b) {
        float f = Mth.clamp((x - a) / (b - a), 0.0F, 1.0F);
        return f * f * (3.0F - 2.0F * f);
    }

    private TabletCarousel.Pose incoming(float t) {
        float u = Mth.clamp((t - 0.09F) / 0.91F, 0.0F, 1.0F);
        float ease = (float)Math.pow(1.0F - u, 3.8);
        float settle = (float)Math.pow(Math.sin(Math.PI * u), 4.0);
        return new TabletCarousel.Pose(
            this.direction * (-0.68F * ease + 0.022F * settle),
            this.direction * (-((float)Math.pow(1.0F - u, 2.65)) + 0.08F * settle),
            1.0F - 0.24F * ease + 0.026F * settle,
            smooth(t, 0.09F, 0.3F)
        );
    }

    private TabletCarousel.Pose outgoing(float t) {
        float f = smooth(t, 0.0F, 0.46F);
        return new TabletCarousel.Pose(
            Mth.lerp(f, this.fromX, this.direction * 0.62F),
            Mth.lerp(f, this.fromTurn, this.direction),
            Mth.lerp(f, this.fromScale, 0.75F),
            1.0F - smooth(t, 0.105F, 0.425F)
        );
    }

    private void frame(GuiGraphics g, MunitionTypes type, TabletCarousel.Pose p, float cx, float cy, float w, float h, float light) {
        if (type != null && !(p.alpha < 0.01F)) {
            int cell = 17 + Math.round(17.0F * Mth.clamp(p.turn, -1.0F, 1.0F));
            float dw = Math.min(w * 0.92F, h * 1.79F) * p.scale;
            float dh = dw * 0.625F;
            ResourceLocation sheet = this.sheets.computeIfAbsent(type, ax -> TabletSkin.texture(ax.id));
            float x = cx + p.x * w - dw * 0.5F;
            float y = cy - dh * 0.5F;

            for (int i = 0; i < (light > 0.0F ? 16 : 1); i++) {
                float slices = light > 0.0F ? 16.0F : 1.0F;
                float a = i / slices;
                float b = (i + 1) / slices;
                float l = light > 0.0F ? Math.max(0.0F, 1.0F - Math.abs((a + b) * 0.5F - light) * 5.0F) : 0.0F;
                int gray = 215 + Math.round(40.0F * l);
                int tint = Math.round(255.0F * p.alpha) << 24 | gray * 65793;
                TabletSkin.quad(g, sheet, x + dw * a, y, dw * (b - a), dh, (cell % 5 + a) / 5.0F, cell / 5 / 7.0F, (b - a) / 5.0F, 0.14285715F, tint);
            }
        }
    }

    float draw(GuiGraphics g, MunitionTypes type, int x, int y, int w, int h, float k, boolean motion, boolean hover) {
        long now = System.nanoTime() / 1000000L;
        float t = this.previous == null ? 1.0F : Mth.clamp((float)(now - this.started) / this.duration, 0.0F, 1.0F);
        if (type != this.current) {
            TabletCarousel.Pose visible = this.incoming(t);
            if (t < 1.0F && visible.alpha < 0.5F) {
                visible = this.outgoing(t);
            } else {
                this.previous = this.current;
            }

            this.fromX = visible.x;
            this.fromTurn = visible.turn;
            this.fromScale = visible.scale;
            int delta = Math.floorMod(TabletSkin.TYPES.indexOf(type) - TabletSkin.TYPES.indexOf(this.current), TabletSkin.TYPES.size());
            this.direction = delta <= TabletSkin.TYPES.size() / 2 ? 1 : -1;
            this.current = type;
            this.duration = t < 1.0F ? 330.0F : 540.0F;
            this.started = now;
            t = this.previous == null ? 1.0F : 0.0F;
        }

        if (!motion || t >= 1.0F) {
            t = 1.0F;
            this.previous = null;
        }

        TabletSkin.card(g, x, y, w, h, 8.0F, -15527149, -14540254);
        int pitch = 15;
        float shift = this.direction * pitch * (1.0F - (float)Math.pow(1.0F - t, 3.0));

        for (float u = x + 1 + Math.floorMod(Math.round(shift * 2.0F), pitch * 2) / 2.0F; u < x + w - 2; u += pitch) {
            Ui.rect(g, u, y + 3, u + 0.48F, y + h - 3, -14803426, 0);
        }

        for (int v = y + h / 2 % pitch + 3; v < y + h - 1; v += pitch) {
            Ui.rect(g, x + 3, v, x + w - 3, v + 0.48F, -14803426, 0);
        }

        g.flush();
        g.enableScissor(Math.round((x + 1) * k), Math.round((y + 1) * k), Math.round((x + w - 1) * k), Math.round((y + h - 1) * k));
        float cx = x + w / 2.0F;
        float cy = y + h / 2.0F + (motion ? (float)Math.sin(now * 0.00125) : 0.0F);
        float magnify = motion ? 1.0F + 0.035F * Anim.toward("tablet.model.focus", hover ? 1.0F : 0.0F, 14.0F) : 1.0F;
        if (t < 0.425F) {
            this.frame(g, this.previous, this.outgoing(t), cx, cy, w, h, 0.0F);
        }

        float light = (t - 0.33F) / 0.61F;
        this.frame(
            g,
            type,
            this.incoming(t),
            cx,
            cy,
            w * magnify,
            h * magnify,
            !(light <= 0.0F) && !(light >= 1.0F) ? (this.direction > 0 ? light : 1.0F - light) : 0.0F
        );
        g.flush();
        g.disableScissor();
        return this.direction * (1.0F - t);
    }

    private record Pose(float x, float turn, float scale, float alpha) {
    }
}
