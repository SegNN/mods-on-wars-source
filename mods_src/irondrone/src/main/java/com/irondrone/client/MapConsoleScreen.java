package com.irondrone.client;

import com.irondrone.client.map.TabletMapView;
import com.irondrone.item.MissionPlan;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.IntConsumer;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

abstract class MapConsoleScreen extends Screen {
    protected static final String K = "screen.irondrone.kp.";
    protected static final int HEAD = 52;
    protected static final float PAD = 13.0F;
    protected static final float FOOT = 30.0F;
    protected static final int SHEET = -301397751;
    protected static final int LINE = -13882324;
    protected static final int ACCENT = -15066598;
    protected static final int MID = -2368549;
    protected static final int TILE = -15461356;
    private static final int MIN_W = 760;
    private static final int MIN_H = 420;
    private static final int PILL = 34;
    private static final int BTN = 28;
    private static final int PITCH = 31;
    private static final int SEP = 9;
    private static final float RIM = 5.0F;
    private static final float TOP = 55.0F;
    private static final float BAR = 36.0F;
    private static final int MOVE = 0;
    private static final int EAST = 1;
    private static final int SOUTH = 2;
    private static final int BOTH = 3;
    private final double[] laptopView;
    protected final TabletMapView map;
    protected final TabletControls ui = new TabletControls();
    private final ConsoleWindows.Win win;
    private final Set<Integer> ownLaunchers = new HashSet<>();
    private final long openedAt = Util.getMillis();
    private boolean closed;
    protected float k = 1.0F;
    protected int w;
    protected int h;
    protected int mouseX;
    protected int mouseY;
    private final List<float[]> chrome = new ArrayList<>();
    private double zoomGoal;
    @Nullable
    private double[] panGoal;
    private long lastFrame = System.nanoTime();
    private boolean held;
    private int holdHow;
    private float heldX;
    private float heldY;
    private float heldW;
    private float heldH;
    private double clickX;
    private double clickY;
    private long lastBarAt;

    protected MapConsoleScreen(Component title, ConsoleWindows.Win win, BlockPos centre) {
        super(title);
        this.win = win;
        win.open = true;
        this.map = new TabletMapView(() -> MissionPlan.EMPTY, p -> {});
        this.laptopView = TabletMapView.saveView();
        this.map.setBare(this::tap);
        this.map.setGridLabels(this::gridLabel);
        this.map.setOverlay(this::overlay);
        this.map.setBallistic(this.ownLaunchers);
        this.map.centerOn(centre);
    }

    protected abstract void tap(BlockPos var1);

    protected void altTap(double x, double y) {
    }

    protected abstract void overlay(GuiGraphics var1, TabletMapView var2);

    protected void overMap(GuiGraphics g, float partialTick) {
    }

    protected abstract String sym();

    protected abstract String aside();

    protected int asideDot() {
        return 0;
    }

    protected abstract double[] home();

    @Nullable
    protected abstract double[] focus();

    protected abstract void fit();

    protected abstract String[] toolTips();

    @Nullable
    protected String cursorNote(BlockPos at) {
        return null;
    }

    protected boolean cursorGood(BlockPos at) {
        return true;
    }

    protected String tip() {
        return "";
    }

    protected abstract String panelTitle();

    protected abstract String state();

    protected abstract boolean good();

    protected abstract void rows(MapConsoleScreen.Body var1);

    protected abstract void foot(GuiGraphics var1, float var2, float var3, float var4);

    protected static String word(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    public boolean isPauseScreen() {
        return false;
    }

    protected void init() {
        double guiScale = this.minecraft.getWindow().getGuiScale();
        this.k = guiScale > 2.0 ? (float)(2.0 / guiScale) : 1.0F;
        this.k = Math.min(this.k, Math.min(this.width / 760.0F, this.height / 420.0F));
        this.w = Mth.ceil(this.width / this.k);
        this.h = Mth.ceil(this.height / this.k);
        this.map.setScissorScale(this.k);
        this.held = false;
    }

    public void removed() {
        if (!this.closed) {
            this.closed = true;
            TabletMapView.restoreView(new double[]{this.laptopView[0], this.laptopView[1], TabletMapView.scale()});
        }

        super.removed();
    }

    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    protected float viewX() {
        return (this.w - this.win.defW - 13.0F) / 2.0F;
    }

    protected float viewY() {
        return 52.0F + (this.h - 52) / 2.0F;
    }

    protected boolean mapFree(double x, double y) {
        return this.map.isInside(x, y) && !this.win.has(x, y) && !this.ui.shielded(x, y);
    }

    private void step() {
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (float)(now - this.lastFrame) / 1.0E9F);
        this.lastFrame = now;
        if (this.zoomGoal > 0.0) {
            double s = TabletMapView.scale();
            double next = s + (this.zoomGoal - s) * Math.min(1.0F, dt * 12.0F);
            if (Math.abs(this.zoomGoal - next) < this.zoomGoal * 0.004) {
                next = this.zoomGoal;
                this.zoomGoal = 0.0;
            }

            TabletMapView.setScale(next);
        }

        if (this.panGoal != null) {
            this.map.panToward(this.panGoal[0], this.panGoal[1], Math.min(1.0F, dt * 9.0F));
            double[] view = TabletMapView.saveView();
            if (Math.hypot(this.panGoal[0] - view[0], this.panGoal[1] - view[1]) * view[2] < 0.6) {
                this.panGoal = null;
            }
        }
    }

    private void zoom(double steps) {
        this.zoomGoal = Mth.clamp((this.zoomGoal > 0.0 ? this.zoomGoal : TabletMapView.scale()) * Math.pow(1.5, steps), 0.01, 8.0);
    }

    protected void lookAt(double x, double z) {
        this.panGoal = new double[]{x, z};
    }

    protected void frame(double x, double z, double span) {
        this.lookAt(x, z);
        this.zoomGoal = Mth.clamp((Math.min(this.viewX(), (this.h - 52) / 2.0F) - 34.0F) / Math.max(1.0, span), 0.01, 8.0);
    }

    private void gridLabel(GuiGraphics g, String text, int x, int y) {
        TabletSkin.round(g, x, y, TabletSkin.measure(text, 6.5F, false) + 5.0F, 9.0F, 2.5F, -1778384896);
        TabletSkin.label(g, text, x + 2.5F, y + 4.5F, 6.5F, -5526613, 60.0F);
    }

    protected void arc(GuiGraphics g, float cx, float cy, float r, float dash, float gap, float width, int color) {
        if (!(r < 3.0F) && !(cx + r < 0.0F) && !(cx - r > this.w) && !(cy + r < 0.0F) && !(cy - r > this.h)) {
            int n = gap <= 0.0F ? Mth.clamp(Math.round(r * 0.9F), 24, 720) : Mth.clamp(Math.round((float) (Math.PI * 2) * r / (dash + gap)), 12, 1800);
            float step = (float) (Math.PI * 2) / n;
            float span = gap <= 0.0F ? step : step * dash / (dash + gap);

            for (int i = 0; i < n; i++) {
                float a = i * step;
                float x0 = cx + Mth.cos(a) * r;
                float y0 = cy + Mth.sin(a) * r;
                if (!(x0 < -8.0F) && !(x0 > this.w + 8) && !(y0 < -8.0F) && !(y0 > this.h + 8)) {
                    TabletSkin.line(g, x0, y0, cx + Mth.cos(a + span) * r, cy + Mth.sin(a + span) * r, width, color);
                }
            }
        }
    }

    protected static void dashed(GuiGraphics g, float x0, float y0, float x1, float y1, float dash, float gap, float width, int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (!(len < 0.5F)) {
            float period = Math.max(dash + gap, len / 600.0F);
            float on = period * dash / (dash + gap);
            float ux = dx / len;
            float uy = dy / len;

            for (float d = 0.0F; d < len; d += period) {
                float e = Math.min(len, d + on);
                TabletSkin.line(g, x0 + ux * d, y0 + uy * d, x0 + ux * e, y0 + uy * e, width, color);
            }
        }
    }

    protected static void tag(GuiGraphics g, float x, float cy, String s, int ink) {
        float tw = TabletSkin.measure(s, 7.8F, true);
        float bw = tw + 13.0F;
        TabletSkin.card(g, x, cy - 7.75F, bw, 15.5F, 7.75F, -335017976, -13882324);
        TabletSkin.strong(g, s, x + 6.5F, cy - 0.3F, 7.8F, ink, tw + 1.0F);
    }

    private void drawMap(GuiGraphics g, float partialTick) {
        Ui.rect(g, 0.0F, 0.0F, this.w, this.h, -16185079, 0);
        this.map.setBounds(0, 52, this.w, this.h - 52);
        this.map.setViewCenter(Math.round(this.viewX()), Math.round(this.viewY()));

        for (float[] c : this.chrome) {
            this.map.cover((int)c[0], (int)c[1], (int)c[2] + 1, (int)c[3] + 1);
        }

        this.map.cover((int)this.win.ax, (int)this.win.ay, (int)(this.win.ax + this.win.aw) + 1, (int)(this.win.ay + this.win.ah) + 1);
        this.map.render(g, this.mouseX, this.mouseY, partialTick);
        g.flush();
        g.enableScissor(0, Math.round(52.0F * this.k), Math.round(this.w * this.k), Math.round(this.h * this.k));
        this.overMap(g, partialTick);
        g.flush();
        g.disableScissor();
    }

    private static int pillH(int buttons, int rules) {
        return buttons * 31 + rules * 9 + 3;
    }

    private void pill(GuiGraphics g, float x, float y, float pw, float ph) {
        float r = Math.min(pw, ph) / 2.0F;
        TabletSkin.shadow(g, x, y, pw, ph, r, 0.7F);
        TabletSkin.card(g, x, y, pw, ph, r, -200471283, -14013910);
        this.ui.hit(x, y, pw, ph, "", null);
        this.chrome.add(new float[]{x, y, x + pw, y + ph});
    }

    private void drawChrome(GuiGraphics g) {
        this.chrome.clear();
        int mh = this.h - 52;
        double[] focus = this.focus();
        String[] tips = this.toolTips();
        float x = 20.0F;
        float ph = pillH(5, 2);
        float y = Math.round(52.0F + mh * 0.47F - ph / 2.0F);
        float cx = x + 17.0F;
        float cy = y + 3.0F + 14.0F;
        this.pill(g, x, y, 34.0F, ph);
        this.ui.small(g, cx, cy, 28.0F, "pin", tips[0], false, () -> {
            double[] atx = this.home();
            this.lookAt(atx[0], atx[1]);
        });
        this.ui.small(g, cx, cy + 31.0F, 28.0F, "focus", tips[1], false, focus == null ? null : () -> this.lookAt(focus[0], focus[1]));
        float ry = cy + 31.0F + 15.5F + 4.5F;
        Ui.rect(g, x + 9.0F, ry, x + 34.0F - 9.0F, ry + 0.6F, -14013910, 0);
        cy += 9.0F;
        this.ui.small(g, cx, cy + 62.0F, 28.0F, "plus", word("screen.irondrone.tablet.ui.tool.zoom_in"), false, () -> this.zoom(1.0));
        this.ui.small(g, cx, cy + 93.0F, 28.0F, "minus", word("screen.irondrone.tablet.ui.tool.zoom_out"), false, () -> this.zoom(-1.0));
        ry = cy + 93.0F + 15.5F + 4.5F;
        Ui.rect(g, x + 9.0F, ry, x + 34.0F - 9.0F, ry + 0.6F, -14013910, 0);
        cy += 9.0F;
        this.ui.small(g, cx, cy + 124.0F, 28.0F, "full", tips[2], false, this::fit);
        int[] options = new int[]{10, 25, 50, 100, 250, 500, 1000, 2500, 5000, 10000, 25000};
        double sc = TabletMapView.scale();
        int blocks = options[options.length - 1];

        for (int o : options) {
            if (o * sc >= 60.0) {
                blocks = o;
                break;
            }
        }

        float len = (float)(blocks * sc);
        float bx = 22.0F;
        float by = this.h - 42;
        Ui.rect(g, bx, by, bx + len, by + 0.7F, -328966, 0);
        Ui.rect(g, bx, by - 4.0F, bx + 0.7F, by, -328966, 0);
        Ui.rect(g, bx + len - 0.7F, by - 4.0F, bx + len, by, -328966, 0);
        TabletSkin.strong(g, word("gui.irondrone.map.scale", blocks), bx + len + 7.0F, by - 2.5F, 7.8F, -328966, 90.0F);
        boolean inside = this.mapFree(this.mouseX, this.mouseY);
        BlockPos at = inside ? this.map.blockAt(this.mouseX, this.mouseY) : this.map.blockAt(this.viewX(), this.viewY());
        TabletSkin.label(g, "X", bx, this.h - 21, 7.4F, -9671572, 10.0F);
        TabletSkin.strong(g, Integer.toString(at.getX()), bx + 9.0F, this.h - 21, 7.6F, inside ? -2171170 : -5526613, 44.0F);
        TabletSkin.label(g, "Z", bx + 58.0F, this.h - 21, 7.4F, -9671572, 10.0F);
        TabletSkin.strong(g, Integer.toString(at.getZ()), bx + 67.0F, this.h - 21, 7.6F, inside ? -2171170 : -5526613, 44.0F);
        String note = inside ? this.cursorNote(at) : null;
        if (note != null) {
            int ink = this.cursorGood(at) ? -2171170 : -9671572;
            TabletSkin.icon(g, "end", bx + 121.0F, this.h - 21, 9.0F, ink);
            TabletSkin.strong(g, note, bx + 129.0F, this.h - 21, 7.6F, ink, 90.0F);
        }

        String tip = this.tip();
        if (!tip.isEmpty()) {
            float tipW = TabletSkin.measure(tip, 9.0F, false);
            float bw = tipW + 22.0F;
            float tipX = Mth.clamp(this.viewX() - bw / 2.0F, 8.0F, Math.max(8.0F, this.w - bw - 8.0F));
            float tipY = 66.0F;
            TabletSkin.shadow(g, tipX, tipY, bw, 24.0F, 10.0F, 0.7F);
            TabletSkin.card(g, tipX, tipY, bw, 24.0F, 10.0F, -200471283, -14013910);
            TabletSkin.label(g, tip, tipX + 11.0F, tipY + 11.7F, 9.0F, -328966, tipW + 1.0F);
            this.chrome.add(new float[]{tipX, tipY, tipX + bw, tipY + 24.0F});
        }
    }

    private void drawHeader(GuiGraphics g) {
        Ui.rect(g, 0.0F, 0.0F, this.w, 52.0F, -16185079, 0);
        TabletSkin.rule(g, 0.0F, 51.5F, this.w, -14803426);
        float cy = 26.0F;
        boolean wide = this.w >= 900;
        if (wide) {
            TabletSkin.slanted(g, "IRON DRONE", 22.0F, cy - 0.5F, 13.0F, -328966);
        }

        float fx = this.w - 30;
        TabletSkin.ring(g, fx, cy, 14.4F, 0.7F, -13619152);
        this.ui.small(g, fx, cy, 27.0F, "close", word("screen.irondrone.kp.close"), false, this::onClose);
        TabletSkin.ring(g, fx - 36.0F, cy, 14.4F, 0.7F, -13619152);
        this.ui.small(g, fx - 36.0F, cy, 27.0F, "reset", word("screen.irondrone.kp.layout"), false, this.win::forget);
        String clock = this.minecraft.level == null ? "" : TabletLog.time(this.minecraft.level.getDayTime());
        float clockW = TabletSkin.measure(clock, 9.4F, true);
        TabletSkin.text(g, clock, fx - 62.0F, cy - 0.3F, 9.4F, -328966, 1.0F, 80.0F, true);
        float rightEdge = fx - 62.0F - clockW - 16.0F;
        String name = this.getTitle().getString();
        String aside = this.aside();
        int dot = this.asideDot();
        float left = wide ? 118.0F : 12.0F;
        float room = rightEdge - left - 16.0F;
        float nameW = TabletSkin.measure(name, 9.2F, true);
        float asideW = TabletSkin.measure(aside, 8.4F, false);
        float lead = 32.0F;
        float mid = 23 + (dot != 0 ? 11 : 0);
        float tail = 13.0F;
        boolean both = !aside.isEmpty() && lead + nameW + mid + Math.min(asideW, 70.0F) + tail <= room;
        if (both) {
            asideW = Math.min(asideW, room - lead - nameW - mid - tail);
        } else {
            nameW = Math.max(10.0F, Math.min(nameW, room - lead - tail));
        }

        float total = lead + nameW + (both ? mid + asideW : 0.0F) + tail;
        float x0 = Mth.clamp((this.w - total) / 2.0F, left + 8.0F, Math.max(left + 8.0F, rightEdge - 8.0F - total));
        TabletSkin.card(g, x0, cy - 16.0F, total, 32.0F, 16.0F, -15921907, -14277082);
        TabletSkin.icon(g, this.sym(), x0 + 12.0F + 7.0F, cy, 14.0F, -328966);
        TabletSkin.strong(g, name, x0 + lead, cy - 0.3F, 9.2F, -328966, nameW + 1.0F);
        if (both) {
            float rx = x0 + lead + nameW + 11.0F;
            Ui.rect(g, rx, cy - 5.0F, rx + Math.max(TabletSkin.px, 0.5F), cy + 5.0F, -13421773, 0);
            float ax = rx + 1.0F + 11.0F;
            if (dot != 0) {
                TabletSkin.disc(g, ax + 2.5F, cy, 2.5F, dot);
                ax += 11.0F;
            }

            TabletSkin.label(g, aside, ax, cy - 0.2F, 8.4F, -2171170, asideW + 1.0F);
        }
    }

    private void grab(int how) {
        long now = Util.getMillis();
        if (how == 0) {
            if (now - this.lastBarAt < 350L) {
                this.lastBarAt = 0L;
                this.win.rolled = !this.win.rolled;
                return;
            }

            this.lastBarAt = now;
        }

        this.win.x = this.win.ax;
        this.win.y = this.win.ay;
        this.win.w = this.win.aw;
        if (how == 2 || how == 3) {
            this.win.h = this.win.ah;
        }

        this.held = true;
        this.holdHow = how;
        this.heldX = this.win.ax;
        this.heldY = this.win.ay;
        this.heldW = this.win.aw;
        this.heldH = this.win.ah;
    }

    private void measureRows(GuiGraphics g) {
        g.flush();
        g.enableScissor(0, 0, 0, 0);
        this.ui.clip(0.0F, 0.0F, 0.0F, 0.0F);
        MapConsoleScreen.Body b = new MapConsoleScreen.Body(g, 0.0F, 0.0F, this.win.aw - 26.0F);
        this.rows(b);
        g.flush();
        g.disableScissor();
        this.ui.unclip();
        this.win.content = b.y;
    }

    private void place(GuiGraphics g) {
        float maxW = this.w - 10.0F;
        float maxH = this.h - 55.0F - 5.0F;
        this.win.aw = Mth.clamp(Float.isNaN(this.win.w) ? this.win.defW : this.win.w, Math.min(this.win.minW, maxW), maxW);
        if (!this.win.rolled && this.win.content < 0.0F) {
            this.measureRows(g);
        }

        float tall = this.win.rolled
            ? 36.0F
            : (
                !Float.isNaN(this.win.h)
                    ? Mth.clamp(this.win.h, Math.min(this.win.minH, maxH), maxH)
                    : Math.min(Math.min(maxH, (float)(this.h - 52 - 27)), 36.0F + this.win.content + 9.0F + 30.0F + 13.0F)
            );
        float x = Float.isNaN(this.win.x) ? this.w - 13 - this.win.aw : this.win.x;
        float y = Float.isNaN(this.win.y) ? 62.0F : this.win.y;
        this.win.ax = Mth.clamp(x, 5.0F, Math.max(5.0F, this.w - this.win.aw - 5.0F));
        this.win.ay = Mth.clamp(y, 55.0F, Math.max(55.0F, this.h - tall - 5.0F));
        this.win.ah = Math.min(tall, this.h - this.win.ay - 5.0F);
    }

    private void drawWindow(GuiGraphics g) {
        this.place(g);
        float x = this.win.ax;
        float y = this.win.ay;
        float ww = this.win.aw;
        float hh = this.win.ah;
        TabletSkin.shadow(g, x, y, ww, hh, 15.0F, 0.9F);
        TabletSkin.card(g, x, y, ww, hh, Math.min(15.5F, hh / 2.0F), -301397751, -13882324);
        this.ui.shield(x, y, ww, hh);
        this.ui.grip(x, y, ww, 36.0F, () -> this.grab(0));
        float cy = y + 18.0F + 1.0F;
        float edge = x + ww - 13.0F + 4.0F;
        this.ui
            .small(
                g,
                edge - 9.75F,
                cy,
                19.5F,
                this.win.rolled ? "down" : "up",
                word("screen.irondrone.kp." + (this.win.rolled ? "unroll" : "roll")),
                false,
                () -> this.win.rolled = !this.win.rolled
            );
        edge -= 24.0F;
        String title = this.panelTitle();
        float tw = Math.min(TabletSkin.measure(title, 13.0F, true), edge - x - 13.0F);
        TabletSkin.strong(g, title, x + 13.0F, cy - 0.3F, 13.0F, -328966, edge - x - 13.0F);
        String state = this.state();
        float sw = TabletSkin.measure(state, 8.4F, false);
        if (!state.isEmpty() && x + 13.0F + tw + 18.0F + sw < edge) {
            boolean good = this.good();
            TabletSkin.right(g, state, edge, cy - 0.2F, 8.4F, good ? -2368549 : -5526613, sw + 2.0F);
            if (good) {
                TabletSkin.disc(g, edge - sw - 8.0F, cy, 4.4F, 872415231);
            }

            TabletSkin.disc(g, edge - sw - 8.0F, cy, 2.2F, good ? -328966 : -9671572);
        }

        if (!this.win.rolled) {
            float top = y + 36.0F;
            float bottom = y + hh - 13.0F - 30.0F - 9.0F;
            if (bottom > top + 4.0F) {
                this.scrolled(g, x + 13.0F, top, ww - 26.0F, bottom);
            }

            this.foot(g, x + 13.0F, y + hh - 13.0F - 30.0F, ww - 26.0F);
            this.ui.grip(x + ww - 4.0F, y + 18.0F, 7.0F, hh - 36.0F, () -> this.grab(1));
            this.ui.grip(x + 18.0F, y + hh - 4.0F, ww - 36.0F, 7.0F, () -> this.grab(2));
            boolean corner = this.ui.grip(x + ww - 15.0F, y + hh - 15.0F, 18.0F, 18.0F, () -> this.grab(3));
            int c = !corner && (!this.held || this.holdHow != 3) ? 1728053247 : -328966;
            TabletSkin.line(g, x + ww - 5.5F, y + hh - 11.5F, x + ww - 5.5F, y + hh - 5.5F, 1.0F, c);
            TabletSkin.line(g, x + ww - 11.5F, y + hh - 5.5F, x + ww - 5.5F, y + hh - 5.5F, 1.0F, c);
        }
    }

    private void scrolled(GuiGraphics g, float x, float top, float wide, float bottom) {
        g.flush();
        g.enableScissor(Math.round((x - 7.0F) * this.k), Math.round(top * this.k), Math.round((x + wide + 7.0F) * this.k), Math.round(bottom * this.k));
        this.ui.clip(x - 7.0F, top, wide + 14.0F, bottom - top);
        MapConsoleScreen.Body b = new MapConsoleScreen.Body(g, x, top - this.win.scroll, wide);
        this.rows(b);
        g.flush();
        g.disableScissor();
        this.ui.unclip();
        this.win.content = b.y + this.win.scroll - top;
        this.win.room = Math.max(0.0F, this.win.content - (bottom - top));
        this.win.scroll = Mth.clamp(this.win.scroll, 0.0F, this.win.room);
        if (this.win.room > 0.5F) {
            float span = bottom - top;
            float th = Math.max(14.0F, span * span / (span + this.win.room));
            float ty = top + (span - th) * this.win.scroll / this.win.room;
            TabletSkin.round(g, x + wide + 6.5F, ty, 1.6F, th, 0.8F, -12829636);
        }
    }

    protected static List<String> wrap(String s, float size, float width) {
        List<String> out = new ArrayList<>();

        for (String para : s.split("\n")) {
            String line = "";

            for (String word : para.split(" ")) {
                String next = line.isEmpty() ? word : line + " " + word;
                if (!line.isEmpty() && TabletSkin.measure(next, size, false) > width) {
                    out.add(line);
                    line = word;
                } else {
                    line = next;
                }
            }

            if (!line.isEmpty()) {
                out.add(line);
            }
        }

        return out;
    }

    protected void ghost(GuiGraphics g, float x, float y, float bw, float bh, String title, @Nullable Runnable fn) {
        boolean hover = this.ui.hit(x, y, bw, bh, "", fn) && fn != null;
        float lit = Anim.toward("mapc.g" + title, hover ? 1.0F : 0.0F, 16.0F);
        TabletSkin.round(g, x, y, bw, bh, 7.0F, Anim.mix(-15066598, -14013910, lit));
        TabletSkin.text(g, title, x + bw / 2.0F, y + bh / 2.0F - 0.3F, 9.2F, fn == null ? -11184811 : Anim.mix(-2368549, -328966, lit), 0.5F, bw - 10.0F, false);
    }

    private void drawHint(GuiGraphics g) {
        String s = this.ui.hint;
        if (!s.isEmpty() && !this.held) {
            List<String> parts = wrap(s, 8.0F, 190.0F);
            float tw = 0.0F;

            for (String part : parts) {
                tw = Math.max(tw, TabletSkin.measure(part, 8.0F, false));
            }

            float bw = tw + 14.0F;
            float bh = parts.size() * 11 + 7;
            float x = Mth.clamp(this.mouseX + 12, 4.0F, this.w - bw - 4.0F);
            float y = this.mouseY + 14 + bh > this.h - 4 ? this.mouseY - bh - 6.0F : this.mouseY + 14;
            TabletSkin.shadow(g, x, y, bw, bh, 6.0F, 0.6F);
            TabletSkin.card(g, x, y, bw, bh, 6.0F, -15263977, -13421773);

            for (int i = 0; i < parts.size(); i++) {
                TabletSkin.label(g, parts.get(i), x + 7.0F, y + 9.0F + i * 11, 8.0F, -328966, tw + 1.0F);
            }
        }
    }

    public void render(GuiGraphics g, int realMouseX, int realMouseY, float partialTick) {
        this.mouseX = (int)(realMouseX / this.k);
        this.mouseY = (int)(realMouseY / this.k);
        this.step();
        TabletSkin.px = 1.0F / (this.k * (float)this.minecraft.getWindow().getGuiScale());
        this.ui.motion = true;
        this.ui.begin(this.mouseX, this.mouseY);
        g.pose().pushPose();
        g.pose().scale(this.k, this.k, 1.0F);
        this.drawMap(g, partialTick);
        g.flush();
        g.pose().translate(0.0F, 0.0F, 300.0F);
        float in = Anim.out((float)(Util.getMillis() - this.openedAt) / 320.0F);
        g.setColor(1.0F, 1.0F, 1.0F, in);
        this.drawChrome(g);
        g.pose().pushPose();
        g.pose().translate(0.0F, (1.0F - in) * -8.0F, 0.0F);
        this.drawHeader(g);
        g.flush();
        g.pose().popPose();
        g.pose().translate(0.0F, 0.0F, 200.0F);
        g.pose().pushPose();
        g.pose().translate((1.0F - in) * 10.0F, 0.0F, 0.0F);
        this.drawWindow(g);
        g.flush();
        g.pose().popPose();
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        g.pose().translate(0.0F, 0.0F, 200.0F);
        this.drawHint(g);
        g.flush();
        g.pose().popPose();
    }

    public boolean mouseClicked(double realX, double realY, int button) {
        double x = realX / this.k;
        double y = realY / this.k;
        this.clickX = x;
        this.clickY = y;
        if (this.ui.click(x, y, button) || this.win.has(x, y)) {
            return true;
        } else if (button == 1) {
            if (this.map.isInside(x, y)) {
                this.altTap(x, y);
            }

            return true;
        } else if (button != 0) {
            return false;
        } else {
            this.panGoal = null;
            return this.map.mouseClicked(x, y, button);
        }
    }

    public boolean mouseDragged(double realX, double realY, int button, double realDx, double realDy) {
        double x = realX / this.k;
        double y = realY / this.k;
        if (this.held) {
            float dx = (float)(x - this.clickX);
            float dy = (float)(y - this.clickY);
            if (this.holdHow == 0) {
                this.win.x = this.heldX + dx;
                this.win.y = this.heldY + dy;
            } else {
                if (this.holdHow != 2) {
                    this.win.w = Mth.clamp(this.heldW + dx, this.win.minW, Math.max(this.win.minW, this.w - 5.0F - this.win.x));
                }

                if (this.holdHow != 1) {
                    this.win.h = Mth.clamp(this.heldH + dy, this.win.minH, Math.max(this.win.minH, this.h - 5.0F - this.win.y));
                }
            }

            return true;
        } else {
            return this.map.mouseDragged(x, y, button, realDx / this.k, realDy / this.k);
        }
    }

    public boolean mouseReleased(double realX, double realY, int button) {
        double x = realX / this.k;
        double y = realY / this.k;
        if (this.held) {
            this.win.x = this.win.ax;
            this.win.y = this.win.ay;
            this.win.w = this.win.aw;
            if (!Float.isNaN(this.win.h)) {
                this.win.h = this.win.ah;
            }

            this.held = false;
            return true;
        } else {
            boolean taken = this.map.mouseReleased(x, y, button);
            if (!this.ownLaunchers.isEmpty()) {
                this.ownLaunchers.clear();
                this.tap(this.map.blockAt(x, y));
            }

            return taken;
        }
    }

    public boolean mouseScrolled(double realX, double realY, double scrollX, double scrollY) {
        double x = realX / this.k;
        double y = realY / this.k;
        if (this.win.has(x, y)) {
            this.win.scroll = Mth.clamp(this.win.scroll - (float)scrollY * 22.0F, 0.0F, this.win.room);
            return true;
        } else if (this.ui.shielded(x, y)) {
            return true;
        } else {
            this.zoomGoal = 0.0;
            return this.map.mouseScrolled(x, y, scrollY);
        }
    }

    protected final class Body {
        final GuiGraphics g;
        final float x;
        final float wide;
        float y;

        Body(GuiGraphics g, float x, float y, float wide) {
            this.g = g;
            this.x = x;
            this.y = y;
            this.wide = wide;
        }

        void head(String kind, String tag, boolean hot) {
            float tw = TabletSkin.measure(tag, 7.8F, true) + 13.0F;
            TabletSkin.spaced(this.g, kind.toUpperCase(Locale.ROOT), this.x, this.y + 7.0F, 7.8F, -5526613, 0.9F, true);
            TabletSkin.round(this.g, this.x + this.wide - tw, this.y, tw, 14.0F, 7.0F, hot ? -328966 : -14408668);
            TabletSkin.center(this.g, tag, this.x + this.wide - tw / 2.0F, this.y + 6.7F, 7.8F, hot ? -16185079 : -2368549, tw);
            this.y += 14.0F;
        }

        void name(String s, int ink) {
            TabletSkin.strong(this.g, s, this.x, this.y + 8.0F, 13.0F, ink, this.wide);
            this.y += 16.0F;
        }

        void step(String s, String value, @Nullable Runnable minus, @Nullable Runnable plus) {
            TabletSkin.label(this.g, s, this.x, this.y + 9.7F, 9.2F, -2368549, this.wide - 74.0F);
            MapConsoleScreen.this.ui.step(this.g, this.x, this.y + 10.0F, this.wide, value, minus, plus);
            this.y += 20.0F;
        }

        void choice(String key, String[] names, int on, IntConsumer pick) {
            float tall = 26.0F;
            float each = (this.wide - 4.0F) / names.length;
            TabletSkin.round(this.g, this.x, this.y, this.wide, tall, 13.0F, -15066598);

            for (int i = 0; i < names.length; i++) {
                int n = i;
                float bx = this.x + 2.0F + i * each;
                boolean hover = MapConsoleScreen.this.ui.hit(bx, this.y + 2.0F, each, tall - 4.0F, "", () -> pick.accept(n));
                float t = Anim.toward("mapc.sw." + key + i, i == on ? 1.0F : 0.0F, 18.0F);
                if (t > 0.01F) {
                    TabletSkin.round(this.g, bx, this.y + 2.0F, each, tall - 4.0F, (tall - 4.0F) / 2.0F, TabletSkin.alpha(-328966, t));
                }

                TabletSkin.text(
                    this.g,
                    names[i],
                    bx + each / 2.0F,
                    this.y + tall / 2.0F - 0.3F,
                    9.2F,
                    Anim.mix(hover ? -328966 : -2368549, -16185079, t),
                    0.5F,
                    each - 6.0F,
                    t > 0.5F
                );
            }

            this.y += tall;
        }

        void note(String s, float least) {
            float from = this.y;

            for (String part : MapConsoleScreen.wrap(s, 8.2F, this.wide)) {
                TabletSkin.label(this.g, part, this.x, this.y + 5.5F, 8.2F, -5526613, this.wide + 2.0F);
                this.y += 11.5F;
            }

            this.y = Math.max(this.y, from + least);
        }

        void sep() {
            TabletSkin.rule(this.g, this.x, this.y, this.x + this.wide, -14013910);
            this.y++;
        }

        void tiles(String[]... cells) {
            float gap = 5.0F;
            float tw = (this.wide - gap * (cells.length - 1)) / cells.length;
            float th = 33.0F;

            for (int i = 0; i < cells.length; i++) {
                float tx = this.x + i * (tw + gap);
                TabletSkin.round(this.g, tx, this.y, tw, th, 7.0F, -15461356);
                TabletSkin.label(this.g, cells[i][0], tx + 7.0F, this.y + 10.5F, 7.8F, -5526613, tw - 12.0F);
                TabletSkin.strong(this.g, cells[i][1], tx + 7.0F, this.y + 22.5F, 9.4F, -328966, tw - 12.0F);
            }

            this.y += th;
        }
    }
}
