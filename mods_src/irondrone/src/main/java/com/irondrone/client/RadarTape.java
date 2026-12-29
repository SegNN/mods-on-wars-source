package com.irondrone.client;

import com.irondrone.entity.AirDefence;
import com.irondrone.entity.CannonAirDefence;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

final class RadarTape {
    static final int TOP = 5;
    static final int LINE_AT = 15;
    static final int HALF = 110;
    static final int SPAN = 70;
    private static final int HOSTILE = -1;
    private static final int FALLING = -10921639;
    private static final int ENGAGED = -1;
    private static final String SHOWN = "radar.tape.shown";
    private static final Map<Integer, Float> BEHIND = new HashMap<>();
    private static final Set<Integer> PAINTED = new HashSet<>();
    private static float sweepWas = Float.NaN;
    private static int turn = 1;

    private RadarTape() {
    }

    static void draw(GuiGraphics g, Minecraft mc, CannonAirDefence ad, float pt) {
        draw(g, mc, ad, ad.radarOn(), ad.radarSweep(pt), pt, 5, g.guiWidth() / 2);
    }

    static void draw(GuiGraphics g, Minecraft mc, CannonAirDefence ad, float pt, int top, int cx) {
        draw(g, mc, ad, ad.radarOn(), ad.radarSweep(pt), pt, top, cx);
    }

    static void draw(GuiGraphics g, Minecraft mc, AirDefence ad, boolean on, float sweep, float pt) {
        draw(g, mc, ad, on, sweep, pt, 5, g.guiWidth() / 2);
    }

    static void draw(GuiGraphics g, Minecraft mc, AirDefence ad, boolean on, float sweep, float pt, int top, int cx) {
        draw(g, mc, ad, on, sweep, pt, top, cx, 110, 70);
    }

    static void draw(GuiGraphics g, Minecraft mc, @Nullable AirDefence ad, boolean on, float sweep, float pt, int top, int cx, int half, int span) {
        draw(g, mc, ad, on, sweep, pt, top, cx, half, span, mc.player.getViewYRot(pt));
    }

    static void draw(GuiGraphics g, Minecraft mc, @Nullable AirDefence ad, boolean on, float sweep, float pt, int top, int cx, int half, int span, float view) {
        Font font = mc.font;
        float base = top + 15;
        float mid = cx + 0.5F;
        float k = (float)half / span;
        float heading = Mth.positiveModulo(view + 180.0F, 360.0F);
        Entity engaged = ad == null ? null : ad.engagedTarget();
        List<RadarScope.Track> tracks = painted(on && ad != null ? RadarScope.tracks(mc, ad, pt, RadarScope.search(ad)) : List.of(), sweep, engaged);
        float shown = Anim.toward("radar.tape.shown", on ? 1.0F : 0.0F, 10.0F);
        if (!Float.isNaN(sweepWas)) {
            float d = Mth.wrapDegrees(sweep - sweepWas);
            if (Math.abs(d) > 0.01F) {
                turn = d > 0.0F ? 1 : -1;
            }
        }

        sweepWas = sweep;
        int[] off = new int[2];
        boolean[] offEngaged = new boolean[2];

        for (RadarScope.Track t : tracks) {
            float rel = Mth.wrapDegrees(t.bearing() - view);
            if (Math.abs(rel) > span) {
                int side = rel > 0.0F ? 1 : 0;
                off[side]++;
                offEngaged[side] |= t.target() == engaged;
            }
        }

        float s = GuiGeometry.begin(g);
        VertexConsumer vc = GuiGeometry.buffer(g);
        Matrix4f m = g.pose().last().pose();

        for (int pass = 0; pass < 2; pass++) {
            boolean edge = pass == 0;
            int n = 8;

            for (int i = 0; i < 2 * n; i++) {
                float x0 = -half + (float)half * i / n;
                float x1 = -half + half * (i + 1.0F) / n;
                seg(vc, m, s, edge, mid + x0, base, mid + x1, base, 0.5F, Ui.alpha(-1, 0.55F), fall(x0, half), fall(x1, half), false);
            }

            for (int deg = Mth.ceil((heading - span) / 5.0F) * 5; deg <= heading + span; deg += 5) {
                float x = (deg - heading) * k;
                float f = fall(x, half);
                float len = Math.floorMod(deg, 30) == 0 ? 5.0F : (Math.floorMod(deg, 10) == 0 ? 3.5F : 2.0F);
                seg(vc, m, s, edge, mid + x, base - len, mid + x, base, 0.5F, Ui.alpha(-1, 0.85F), f, f, true);
            }

            GuiGeometry.stroke(vc, m, s, edge, mid, base - 6.0F, mid, base + 1.5F, 0.8F, -1);
            float beam = Mth.wrapDegrees(sweep - view) * k;
            if (Math.abs(beam) <= half) {
                for (int i = 0; i < 6; i++) {
                    float x = beam - turn * i * 1.6F;
                    float f = shown * (0.5F - i * 0.08F) * fall(x, half);
                    if (Math.abs(x) <= half && f > 0.01F) {
                        seg(vc, m, s, edge, mid + x, base + 2.0F, mid + x, base + 11.0F, 0.4F, -1, f, f, false);
                    }
                }
            }

            for (RadarScope.Track tx : tracks) {
                float rel = Mth.wrapDegrees(tx.bearing() - view);
                if (Math.abs(rel) <= span) {
                    float x = mid + rel * k;
                    float r = tx.target() == engaged ? 3.0F : 2.4F;
                    float y = base + 3.5F;
                    tri(vc, m, s, edge, x - r, y, x + r, y, x, y + r * 1.6F, colour(tx, engaged), shown);
                }
            }

            for (int side = 0; side < 2; side++) {
                if (off[side] > 0) {
                    int dir = side == 1 ? 1 : -1;
                    float x = mid + dir * (half + 6);
                    tri(vc, m, s, edge, x + dir * 4, base, x - dir, base - 3.0F, x - dir, base + 3.0F, offEngaged[side] ? -1 : -1, shown);
                }
            }
        }

        GuiGeometry.end(g);

        for (int deg = Mth.ceil((heading - span) / 30.0F) * 30; deg <= heading + span; deg += 30) {
            float x = (deg - heading) * k;
            float a = 0.9F * fall(x, half);
            if (!(Math.abs(x) <= 16.0F) && !(a < 0.04F)) {
                int b = Math.floorMod(deg, 360);
                boolean cardinal = b % 90 == 0;
                Component label = cardinal ? Component.translatable("hud.irondrone.radar." + "nesw".charAt(b / 90)) : Component.literal(Integer.toString(b));
                CornerSight.text(g, font, label, mid + x, base - 14.0F, Ui.alpha(cardinal ? -1 : -6381922, a), 0.5F);
            }
        }

        if (shown >= 0.04F) {
            List<float[]> taken = new ArrayList<>();
            List<RadarScope.Track> order = new ArrayList<>(tracks);
            order.sort((a, b) -> a.target() == engaged ? -1 : (b.target() == engaged ? 1 : Double.compare(a.dist(), b.dist())));

            for (RadarScope.Track txx : order) {
                float rel = Mth.wrapDegrees(txx.bearing() - view);
                if (!(Math.abs(rel) > span)) {
                    boolean main = txx.target() == engaged;
                    Component km = Component.literal(String.format(Locale.ROOT, "%.1f", txx.dist() / 1000.0));
                    float w = font.width(km);
                    float x = mid + rel * k;
                    float x0 = x - w / 2.0F - 2.0F;
                    float x1 = x + w / 2.0F + 2.0F;
                    boolean free = true;

                    for (float[] r : taken) {
                        free &= x1 <= r[0] || x0 >= r[1];
                    }

                    if (free) {
                        taken.add(new float[]{x0, x1});
                        int y = Math.round(base) + 10;
                        int colour = main ? -1 : (txx.falling() ? -10921639 : -6381922);
                        CornerSight.text(g, font, km, x, y, Ui.alpha(colour, shown), 0.5F);
                        if (main) {
                            g.fill(Math.round(x - w / 2.0F), y + 9, Math.round(x - w / 2.0F) + Math.round(w), y + 10, Ui.alpha(-1, 0.85F * shown));
                        }
                    }
                }
            }

            for (int sidex = 0; sidex < 2; sidex++) {
                if (off[sidex] > 0) {
                    Component c = Component.literal(String.valueOf(off[sidex]));
                    float x = mid + (sidex == 1 ? 1 : -1) * (half + 7);
                    CornerSight.text(g, font, c, x, base + 5.0F, Ui.alpha(offEngaged[sidex] ? -1 : -6381922, shown), 0.5F);
                }
            }
        }
    }

    private static float fall(float x, int half) {
        float t = Math.min(1.0F, Math.abs(x) / half);
        return 1.0F - t * t;
    }

    private static int fade(int argb, float f) {
        return Math.round((argb >>> 24) * Math.max(0.0F, Math.min(1.0F, f))) << 24 | argb & 16777215;
    }

    private static void seg(
        VertexConsumer vc, Matrix4f m, float s, boolean edge, float x0, float y0, float x1, float y1, float w, int colour, float f0, float f1, boolean ends
    ) {
        if (!(f0 < 0.004F) || !(f1 < 0.004F)) {
            float dx = x1 - x0;
            float dy = y1 - y0;
            float len = Mth.sqrt(dx * dx + dy * dy);
            float o = edge && ends ? 0.4F / Math.max(len, 0.001F) : 0.0F;
            int c = edge ? -1946157056 : colour;
            GuiGeometry.line(
                vc, m, (x0 - dx * o) * s, (y0 - dy * o) * s, (x1 + dx * o) * s, (y1 + dy * o) * s, (edge ? w + 0.8F : w) * s, fade(c, f0), fade(c, f1)
            );
        }
    }

    private static void tri(
        VertexConsumer vc, Matrix4f m, float s, boolean edge, float x0, float y0, float x1, float y1, float x2, float y2, int colour, float f
    ) {
        if (!(f < 0.004F)) {
            float mx = (x0 + x1 + x2) / 3.0F;
            float my = (y0 + y1 + y2) / 3.0F;
            float g = edge ? 1.35F : 1.0F;
            int c = fade(edge ? -1946157056 : colour, f);
            GuiGeometry.quad(
                vc,
                m,
                (mx + (x0 - mx) * g) * s,
                (my + (y0 - my) * g) * s,
                (mx + (x1 - mx) * g) * s,
                (my + (y1 - my) * g) * s,
                (mx + (x2 - mx) * g) * s,
                (my + (y2 - my) * g) * s,
                (mx + (x2 - mx) * g) * s,
                (my + (y2 - my) * g) * s,
                c,
                c,
                c,
                c
            );
        }
    }

    private static List<RadarScope.Track> painted(List<RadarScope.Track> tracks, float sweep, Entity engaged) {
        List<RadarScope.Track> out = new ArrayList<>();
        Set<Integer> now = new HashSet<>();

        for (RadarScope.Track t : tracks) {
            int id = t.target().getId();
            now.add(id);
            float behind = Mth.positiveModulo(sweep - t.bearing(), 360.0F);
            Float before = BEHIND.put(id, behind);
            if (before != null && Math.abs(behind - before) > 180.0F) {
                PAINTED.add(id);
            }

            if (PAINTED.contains(id) || t.target() == engaged) {
                out.add(t);
            }
        }

        BEHIND.keySet().retainAll(now);
        PAINTED.retainAll(now);
        return out;
    }

    private static int colour(RadarScope.Track t, Entity engaged) {
        return t.target() == engaged ? -1 : (t.falling() ? -10921639 : -1);
    }
}
