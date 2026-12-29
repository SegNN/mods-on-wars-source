package com.irondrone.client;

import com.irondrone.entity.AirDefence;
import com.irondrone.entity.CannonAirDefence;
import com.irondrone.entity.GunnerMissiles;
import com.irondrone.entity.Strela10Entity;
import com.mojang.blaze3d.platform.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

final class SightPlate {
    private static final int MARGIN = 8;
    private static final int LINE = 20;
    private static final int PAD = 12;
    private static final int RADIUS = 10;
    private static final int SPLIT = 21;
    static final int GAP = 10;
    static final int TAPE_HALF = 100;
    static final int TAPE_SPAN = 50;
    private static final int TAPE_TALL = 38;
    private static final int TAPE_LOW = 24;
    private static final int TAPE_BASE = 16;
    private static final int TAPE_PAD = 14;
    private static final int ACROSS = 229;
    private static final int ICON = 14;
    private static final int ROCKET = 17;
    private static final int BAR = 32;
    private static final int MOST_PIPS = 12;
    private static final float SIZE = 13.0F;
    private static final int GLASS = -1727263732;
    private static final int RIM = 738197503;
    private static final int UNLIT = 955972346;
    private static final int CHIP = -14408668;
    private static final int WHITE = -328966;
    private static final int MUTED = -5526613;
    private static final int FAINT = -9671572;
    private static final String[] RADAR = new String[]{"search", "track", "off"};
    private static final float[] BODY;
    private static final float[] FIN = new float[]{-2.6F, 2.4F, -8.4F, 6.4F, -11.2F, 6.4F, -9.4F, 2.4F};
    private static final float[] WING = new float[]{3.8F, 2.4F, 1.1F, 4.8F, -0.7F, 4.8F, 0.5F, 2.4F};
    private static final float UNIT = 0.625F;
    private static final float TAIL = 11.2F;
    private static final List<SightPlate.Piece> PIECES;
    private static int sheet;
    @Nullable
    private static AirDefence tapeOf;
    private static boolean tapeOn;
    private static float tapeSweep;
    @Nullable
    private static SightPlate.OnTape onTape;
    private static int reloadFull;
    private static int reloadWas;
    private static int left;
    private static int top;
    private static int right;
    private static int topReal;
    private static int hintsReal;
    private static long drawnAt;
    private static long hintsAt;

    private SightPlate() {
    }

    static boolean up() {
        return Util.getMillis() - drawnAt < 250L;
    }

    static int left() {
        return left;
    }

    static int right() {
        return right;
    }

    static int top() {
        return top;
    }

    static int topReal() {
        return topReal;
    }

    static void claim(int real) {
        hintsReal = real;
        hintsAt = Util.getMillis();
    }

    static int clearReal() {
        return Util.getMillis() - hintsAt < 250L ? Math.min(topReal, hintsReal) : topReal;
    }

    static void start() {
        PIECES.clear();
        sheet = 0;
        tapeOf = null;
        onTape = null;
    }

    private static void add(float wide, @Nullable SightPlate.Paint paint) {
        PIECES.add(new SightPlate.Piece(wide, paint));
    }

    static void piece(float wide, SightPlate.Paint paint) {
        add(wide, paint);
    }

    static void gap(float wide) {
        add(wide, null);
    }

    static void split() {
        if (!PIECES.isEmpty()) {
            add(21.0F, (g, x, cy) -> {
                float w = Math.max(TabletSkin.px, 0.5F);
                float sx = x + 10.0F;
                Geom.quad(g, sx, cy - 4.5F, sx + w, cy - 4.5F, sx + w, cy + 5.5F, sx, cy + 5.5F, 738197503, 738197503, 738197503, 738197503);
            });
        }
    }

    private static String tr(String key) {
        return Component.translatable("hud.irondrone." + key).getString();
    }

    static int wide(String s, boolean bold) {
        Component c = bold ? Component.literal(s).withStyle(ChatFormatting.BOLD) : Component.literal(s);
        return Math.max(0, Minecraft.getInstance().font.width(c) - 1);
    }

    static void words(String s, int colour, boolean bold) {
        add(wide(s, bold), (g, x, cy) -> TabletSkin.text(g, s, x, cy, 13.0F, colour, 0.0F, 900.0F, bold));
    }

    static void slot(String s, String longest, int colour, boolean bold, float align) {
        int w = Math.max(wide(longest, bold), wide(s, bold));
        add(w, (g, x, cy) -> TabletSkin.text(g, s, x + w * align, cy, 13.0F, colour, align, 900.0F, bold));
    }

    static void reach(double metres) {
        words(tr("sight.range"), -5526613, false);
        gap(4.0F);
        slot(
            Component.translatable("hud.irondrone.sight.m", new Object[]{Math.round(metres)}).getString(),
            Component.translatable("hud.irondrone.sight.m", new Object[]{88888}).getString(),
            -328966,
            true,
            0.0F
        );
    }

    static void angles(double bearing, double elevation) {
        int b = Math.floorMod(Math.round((float)bearing), 360);
        int e = Math.round((float)elevation);
        if (!PIECES.isEmpty()) {
            gap(10.0F);
        }

        words(tr("sight.az"), -5526613, false);
        gap(4.0F);
        slot(String.format(Locale.ROOT, "%03d°", b), "000°", -328966, true, 0.0F);
        gap(10.0F);
        words(tr("sight.el"), -5526613, false);
        gap(4.0F);
        slot(e + "°", "-00°", -328966, true, 0.0F);
    }

    static void radar(boolean on, boolean tracking) {
        int room = 0;

        for (String state : RADAR) {
            room = Math.max(room, wide(tr("radar." + state), true) + 10);
        }

        String word = tr("radar." + (!on ? "off" : (tracking ? "track" : "search")));
        int own = wide(word, true) + 10;
        int fill = on && tracking ? -328966 : -14408668;
        int ink = !on ? TabletSkin.alpha(-328966, Anim.pulse(0.7F, 0.55F)) : (tracking ? -16185079 : -2171170);
        gap(10.0F);
        words(tr("radar"), -5526613, false);
        gap(6.0F);
        add(room, (g, x, cy) -> {
            TabletSkin.round(g, x, cy - 5.5F, own, 11.0F, 4.0F, fill);
            TabletSkin.text(g, word, x + 5.0F, cy, 13.0F, ink, 0.0F, 900.0F, true);
        });
    }

    static void load(AirDefence d) {
        if (d instanceof GunnerMissiles launcher) {
            int have = launcher.missiles();
            int most = Math.max(1, launcher.maxMissiles());
            split();
            rocket(have > 0);
            count(have, most);
            if (most <= 12) {
                gap(8.0F);
                pips(most, have, -1.0F);
            }
        }

        int ammo = d.ammo();
        int max = Math.max(1, d.maxAmmo());
        int reserve = d.reserve();
        int secs = d instanceof Strela10Entity s ? s.reloadSeconds() : (d instanceof CannonAirDefence c ? c.reloadSeconds() : 0);
        if (secs > 0 && (reloadWas == 0 || secs > reloadFull)) {
            reloadFull = secs;
        }

        reloadWas = secs;
        float reload = secs > 0 && ammo <= 0 ? 1.0F - (float)secs / reloadFull : -1.0F;
        boolean any = ammo > 0 || reserve > 0 || secs > 0;
        split();
        if (secs > 0) {
            picture("reset", any);
            slot(Integer.toString(secs), "00", -5526613, false, 1.0F);
            gap(5.0F);
        } else if (d instanceof CannonAirDefence) {
            picture("ammo", any);
        } else {
            rocket(any);
        }

        count(ammo, max);
        gap(8.0F);
        if (max <= 12) {
            pips(max, ammo, reload);
        } else {
            bar(reload >= 0.0F ? reload : (float)ammo / max, reload >= 0.0F);
        }

        gap(6.0F);
        words("+" + reserve, reserve > 0 ? -5526613 : -9671572, false);
    }

    static void shells(int have, int most) {
        int max = Math.max(1, most);
        split();
        picture("ammo", have > 0);
        count(have, max);
        gap(8.0F);
        if (max <= 12) {
            pips(max, have, -1.0F);
        } else {
            bar((float)have / max, false);
        }
    }

    static void count(int have, int max) {
        slot(Integer.toString(have), Integer.toString(max), have > 0 ? -328966 : -9671572, true, 1.0F);
        gap(1.0F);
        words("/" + max, -9671572, false);
    }

    static void picture(String key, boolean lit) {
        int colour = TabletSkin.alpha(lit ? -328966 : -9671572, 0.9F);
        add(14.0F, (g, x, cy) -> TabletSkin.icon(g, key, x + 5.0F, cy, 10.0F, colour));
    }

    static void rocket(boolean lit) {
        int colour = lit ? -328966 : -9671572;
        add(17.0F, (g, x, cy) -> rocket(g, x, cy, colour));
    }

    static void pips(int most, int have, float reload) {
        int lit = reload >= 0.0F ? (int)Math.floor(reload * most + 1.0E-4F) : Math.min(have, most);
        add(most * 4 - 2, (g, x, cy) -> {
            for (int i = 0; i < most; i++) {
                TabletSkin.round(g, x + i * 4, cy - 3.5F, 2.0F, 7.0F, 1.0F, i >= lit ? 955972346 : (reload >= 0.0F ? -5526613 : -328966));
            }
        });
    }

    private static void bar(float share, boolean soft) {
        float part = Mth.clamp(share, 0.0F, 1.0F);
        add(32.0F, (g, x, cy) -> {
            TabletSkin.round(g, x, cy - 1.0F, 32.0F, 2.0F, 1.0F, 955972346);
            if (part > 0.0F) {
                TabletSkin.round(g, x, cy - 1.0F, Math.max(2.0F, 32.0F * part), 2.0F, 1.0F, soft ? -5526613 : -328966);
            }
        });
    }

    static void tape(AirDefence ad, boolean on, float sweep) {
        tapeOf = ad;
        tapeOn = on;
        tapeSweep = sweep;
        sheet = 38;
    }

    static void scale() {
        tapeOf = null;
        tapeOn = false;
        tapeSweep = 0.0F;
        sheet = 24;
    }

    static void above(boolean under, @Nullable SightPlate.OnTape more) {
        scale();
        sheet = under ? 38 : 24;
        onTape = more;
    }

    private static void rocket(GuiGraphics g, float x, float cy, int colour) {
        float ox = x + 7.0F;
        shape(g, ox, cy, BODY, 1.0F, colour);

        for (int side = -1; side <= 1; side += 2) {
            shape(g, ox, cy, FIN, side, colour);
            shape(g, ox, cy, WING, side, colour);
        }
    }

    private static void shape(GuiGraphics g, float ox, float oy, float[] pts, float flip, int colour) {
        int n = pts.length / 2;
        float mx = 0.0F;
        float my = 0.0F;

        for (int i = 0; i < n; i++) {
            mx += pts[2 * i] / n;
            my += pts[2 * i + 1] / n;
        }

        mx = ox + mx * 0.625F;
        my = oy + my * flip * 0.625F;

        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            float x0 = ox + pts[2 * i] * 0.625F;
            float y0 = oy + pts[2 * i + 1] * flip * 0.625F;
            float x1 = ox + pts[2 * j] * 0.625F;
            float y1 = oy + pts[2 * j + 1] * flip * 0.625F;
            Geom.quad(g, mx, my, x0, y0, x1, y1, x1, y1, colour, colour, colour, colour);
            if (Math.abs(x1 - x0) > 0.001F && Math.abs(y1 - y0) > 0.001F) {
                TabletSkin.line(g, x0, y0, x1, y1, TabletSkin.px, colour);
            }
        }
    }

    static void draw(GuiGraphics g, Minecraft mc, float pt) {
        Window window = mc.getWindow();
        float gui = (float)window.getGuiScale();
        float row = 0.0F;

        for (SightPlate.Piece p : PIECES) {
            row += p.wide();
        }

        int wide = Mth.ceil(row) + 24;
        int n = RadialMenu.dots(window);

        while (n > 1 && (sheet > 0 ? Math.max(wide, 229) : wide) * n > window.getWidth() - 2 * n) {
            n--;
        }

        int x0 = Math.floorDiv(window.getWidth() - wide * n, 2);
        int y0 = window.getHeight() - 28 * n;
        left = Mth.floor(x0 / gui);
        right = Mth.ceil((x0 + wide * n) / gui);
        top = Mth.floor(y0 / gui);
        topReal = y0;
        drawnAt = Util.getMillis();
        float keep = TabletSkin.px;
        int keepDots = TabletSkin.dots;
        TabletSkin.px = 1.0F / n;
        TabletSkin.dots = n;
        g.pose().pushPose();
        g.pose().scale(n / gui, n / gui, 1.0F);
        g.pose().translate((float)x0 / n, (float)y0 / n, 0.0F);
        TabletSkin.round(g, 0.0F, 0.0F, wide, 20.0F, 10.0F, -1727263732);
        RadialMenu.frame(g, 0.0F, 0.0F, wide, 20.0F, 10.0F, Math.max(TabletSkin.px, 0.5F), 738197503);
        g.flush();
        float x = 12.0F;
        float cy = 9.5F;

        for (SightPlate.Piece p : PIECES) {
            if (p.paint() != null) {
                p.paint().at(g, x, cy);
            }

            x += p.wide();
        }

        g.flush();
        g.pose().popPose();
        if (sheet > 0) {
            int mid = 114;
            g.pose().pushPose();
            g.pose().scale(n / gui, n / gui, 1.0F);
            g.pose().translate((float)Math.floorDiv(window.getWidth() - 229 * n, 2) / n, 8.0F, 0.0F);
            TabletSkin.round(g, 0.0F, 0.0F, 229.0F, sheet, 10.0F, -1727263732);
            RadialMenu.frame(g, 0.0F, 0.0F, 229.0F, sheet, 10.0F, Math.max(TabletSkin.px, 0.5F), 738197503);
            g.flush();
            RadarTape.draw(g, mc, tapeOf, tapeOn, tapeSweep, pt, 1, mid, 100, 50);
            if (onTape != null) {
                onTape.draw(g, mid + 0.5F, 16);
            }

            g.flush();
            g.pose().popPose();
        }

        TabletSkin.px = keep;
        TabletSkin.dots = keepDots;
    }

    static {
        int n = 6;
        int p = 0;
        float[] nose = new float[2 * (n + 1)];

        for (int i = 0; i <= n; i++) {
            float t = (float)i / n;
            float u = 1.0F - t;
            nose[2 * i] = u * u * u * 4.6F + 3.0F * u * u * t * 7.4F + 3.0F * u * t * t * 9.6F + t * t * t * 11.5F;
            nose[2 * i + 1] = -(u * u * u * 2.4F + 3.0F * u * u * t * 2.4F + 3.0F * u * t * t * 1.5F);
        }

        BODY = new float[2 * (2 * n + 3)];
        BODY[p++] = -8.6F;
        BODY[p++] = -2.4F;

        for (int i = 0; i <= n; i++) {
            BODY[p++] = nose[2 * i];
            BODY[p++] = nose[2 * i + 1];
        }

        for (int i = n - 1; i >= 0; i--) {
            BODY[p++] = nose[2 * i];
            BODY[p++] = -nose[2 * i + 1];
        }

        BODY[p++] = -8.6F;
        BODY[p] = 2.4F;
        PIECES = new ArrayList<>();
        reloadFull = 1;
    }

    interface OnTape {
        void draw(GuiGraphics var1, float var2, int var3);
    }

    interface Paint {
        void at(GuiGraphics var1, float var2, float var3);
    }

    private record Piece(float wide, @Nullable SightPlate.Paint paint) {
    }
}
