package com.irondrone.client;

import com.irondrone.client.map.TabletMapView;
import com.irondrone.mission.ClientKillLog;
import com.irondrone.mission.KillLog;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

final class TabletLog {
    private static final byte ALL = -1;
    private static final long RING_MILLIS = 1600L;
    private static final long PAN_MILLIS = 1500L;
    private static final String[] KILL = new String[]{"#...#", ".#.#.", "..#..", ".#.#.", "#...#"};
    private static final String[] LOSS = new String[]{"#####", "##.##", "#.#.#", "##.##", "#####"};
    private static final String[] HIT = new String[]{"..#..", ".#.#.", "#...#", ".#.#.", "..#.."};
    private static boolean open;
    private static byte filter = -1;
    private static long selected = -1L;
    private static final int MAP_MARKS = 300;
    private float anim;
    private long hovered = -1L;
    private double panX;
    private double panZ;
    private long panUntil;

    static boolean open() {
        return open;
    }

    static void setOpen(boolean on) {
        open = on;
    }

    float anim() {
        return this.anim;
    }

    void animate(float step) {
        this.anim = Mth.clamp(this.anim + (open ? step : -step), 0.0F, 1.0F);
        if (open) {
            ClientKillLog.markSeen();
        }
    }

    private static List<ClientKillLog.Shown> filtered() {
        List<ClientKillLog.Shown> out = new ArrayList<>();

        for (ClientKillLog.Shown s : ClientKillLog.entries()) {
            if (filter == -1 || s.e().kind() == filter) {
                out.add(s);
            }
        }

        return out;
    }

    static List<ClientKillLog.Shown> list() {
        return filtered();
    }

    static byte filter() {
        return filter;
    }

    static void setFilter(byte kind) {
        filter = kind;
    }

    static long selected() {
        return selected;
    }

    void pick(ClientKillLog.Shown s) {
        this.select(s);
    }

    static String info(KillLog.Entry e) {
        return detail(e);
    }

    static String time(long dayTime) {
        return clock(dayTime);
    }

    void drawMarks(GuiGraphics g, TabletMapView map, int mx0, int my0, int mx1, int my1, int mouseX, int mouseY) {
        if (this.anim <= 0.01F) {
            this.hovered = -1L;
        } else {
            if (this.panUntil > 0L) {
                long now = System.currentTimeMillis();
                map.panToward(this.panX, this.panZ, 0.18);
                if (now > this.panUntil) {
                    this.panUntil = 0L;
                }
            }

            List<ClientKillLog.Shown> list = filtered();
            long now = System.currentTimeMillis();
            boolean free = map.isInside(mouseX, mouseY);
            ClientKillLog.Shown near = free ? markAt(map, list, mouseX, mouseY) : null;
            this.hovered = near == null ? -1L : near.e().id();
            ClientKillLog.Shown focus = find(list, selected);
            if (focus == null) {
                focus = find(list, this.hovered);
            }

            if (focus != null && focus.e().kind() == 0 && !Float.isNaN(focus.e().sx())) {
                dashed(
                    g,
                    (float)map.screenX(focus.e().sx()),
                    (float)map.screenY(focus.e().sz()),
                    (float)map.screenX(focus.e().x()),
                    (float)map.screenY(focus.e().z()),
                    Ui.alpha(-1, (focus.e().id() == selected ? 0.8F : 0.5F) * this.anim)
                );
            }

            for (int i = Math.min(list.size(), 300) - 1; i >= 0; i--) {
                ClientKillLog.Shown s = list.get(i);
                int x = (int)Math.round(map.screenX(s.e().x()));
                int y = (int)Math.round(map.screenY(s.e().z()));
                if (x >= mx0 - 30 && x <= mx1 + 30 && y >= my0 - 30 && y <= my1 + 30) {
                    boolean sel = s.e().id() == selected;
                    boolean hov = s.e().id() == this.hovered;
                    float a = !sel && !hov ? (i < 6 ? 0.92F : 0.55F) : 1.0F;
                    long age = s.got() == 0L ? Long.MAX_VALUE : now - s.got();
                    if (age < 1600L) {
                        float p = (float)age / 1600.0F;
                        Geom.ring(g, x + 0.5F, y + 0.5F, 3.0F + p * 12.0F, 1.0F, 32, Ui.alpha(-1, (1.0F - p) * 0.9F * this.anim));
                        a = 1.0F;
                    }

                    if (sel) {
                        Geom.ring(g, x + 0.5F, y + 0.5F, 7.0F + Mth.sin((float)now / 180.0F), 1.0F, 32, Ui.alpha(-1, 0.85F * this.anim));
                    }

                    mark(g, glyph(s.e().kind()), x, y, a * this.anim);
                    if (sel || hov) {
                        this.label(g, Component.translatable(s.e().name()), x + 7, y - 10, sel);
                    }
                }
            }
        }
    }

    private static ClientKillLog.Shown find(List<ClientKillLog.Shown> list, long id) {
        if (id < 0L) {
            return null;
        } else {
            for (ClientKillLog.Shown s : list) {
                if (s.e().id() == id) {
                    return s;
                }
            }

            return null;
        }
    }

    private static ClientKillLog.Shown markAt(TabletMapView map, List<ClientKillLog.Shown> list, double mouseX, double mouseY) {
        ClientKillLog.Shown best = null;
        double bd = 40.0;

        for (ClientKillLog.Shown s : list.subList(0, Math.min(list.size(), 300))) {
            double dx = map.screenX(s.e().x()) - mouseX;
            double dy = map.screenY(s.e().z()) - mouseY;
            double d = dx * dx + dy * dy;
            if (d < bd) {
                bd = d;
                best = s;
            }
        }

        return best;
    }

    private static String[] glyph(byte kind) {
        return kind == 0 ? KILL : (kind == 1 ? LOSS : HIT);
    }

    private static void mark(GuiGraphics g, String[] rows, int x, int y, float a) {
        int shade = Ui.alpha(-16777216, 0.75F * a);
        Ui.glyphAt(g, x - 1, y, rows, shade);
        Ui.glyphAt(g, x + 1, y, rows, shade);
        Ui.glyphAt(g, x, y - 1, rows, shade);
        Ui.glyphAt(g, x, y + 1, rows, shade);
        Ui.glyphAt(g, x, y, rows, Ui.alpha(-1, a));
    }

    private void label(GuiGraphics g, Component text, int x, int y, boolean inverted) {
        Font font = Minecraft.getInstance().font;
        float w = Ui.smallWidth(font, text);
        g.fill(x - 2, y - 1, Math.round(x + w + 2.0F), y + 7, inverted ? Ui.alpha(-1, this.anim) : Ui.alpha(-16777216, 0.85F * this.anim));
        Ui.small(g, font, text, x, y, inverted ? -16777216 : Ui.alpha(-1, this.anim));
    }

    private static void dashed(GuiGraphics g, float x0, float y0, float x1, float y1, int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (!(len < 1.0F)) {
            float ux = dx / len;
            float uy = dy / len;

            for (float t = 0.0F; t < len; t += 4.0F) {
                float e = Math.min(len, t + 2.0F);
                Geom.line(g, x0 + ux * t, y0 + uy * t, x0 + ux * e, y0 + uy * e, 1.0F, color, color);
            }
        }
    }

    private static String detail(KillLog.Entry e) {
        String who = e.who().isEmpty() ? "" : Component.translatable(e.who()).getString();
        if (e.kind() == 0) {
            StringBuilder b = new StringBuilder(who);
            if (!e.weapon().isEmpty()) {
                b.append(" · ").append(Component.translatable(e.weapon()).getString());
            }

            if (!Float.isNaN(e.sx())) {
                double d = Math.hypot(e.x() - e.sx(), e.z() - e.sz()) / 1000.0;
                b.append(" · ")
                    .append(Component.translatable("screen.irondrone.tablet.log.km", new Object[]{String.format(Locale.ROOT, "%.1f", d)}).getString());
            }

            return b.toString();
        } else if (e.kind() == 1) {
            return who.isEmpty()
                ? Component.translatable("screen.irondrone.tablet.log.downed").getString()
                : Component.translatable("screen.irondrone.tablet.log.downed_by", new Object[]{who}).getString();
        } else {
            return Component.translatable("screen.irondrone.tablet.log.hit_at", new Object[]{Mth.floor(e.x()), Mth.floor(e.z())}).getString();
        }
    }

    private static String clock(long dayTime) {
        long day = Math.floorMod(dayTime + 6000L, 24000L);
        return String.format(Locale.ROOT, "%02d:%02d", day / 1000L, day % 1000L * 60L / 1000L);
    }

    private void select(ClientKillLog.Shown s) {
        if (selected == s.e().id()) {
            selected = -1L;
        } else {
            selected = s.e().id();
            this.panX = s.e().x();
            this.panZ = s.e().z();
            this.panUntil = System.currentTimeMillis() + 1500L;
        }
    }

    boolean clickMark(TabletMapView map, double mouseX, double mouseY) {
        if (open && !(this.anim < 0.5F) && map.isInside(mouseX, mouseY)) {
            ClientKillLog.Shown s = markAt(map, filtered(), mouseX, mouseY);
            if (s == null) {
                return false;
            } else {
                this.select(s);
                return true;
            }
        } else {
            return false;
        }
    }

    void stopPan() {
        this.panUntil = 0L;
    }
}
