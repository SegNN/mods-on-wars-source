package com.irondrone.client;

import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

abstract class RadarPanelScreen extends Screen {
    private static final int BASE_W = 776;
    private static final int BASE_H = 446;
    private static final int MIN_W = 638;
    private static final int MIN_H = 350;
    private static final int COMPACT_W = 342;
    private static final int COMPACT_H = 386;
    private static final int MARGIN = 8;
    private static final int HEAD = 52;
    private static final int PAD = 14;
    private static final int GAP = 15;
    private static final int GRIP = 15;
    protected static final int ROW = 49;
    protected static final int INSET = -15658735;
    protected static final int TILE = -15132391;
    protected static final int OUTLINE = -14079703;
    private final RadarPanelScreen.WindowState window;
    private final int listInset;
    private final int footHeight;
    private final Object uid = new Object();
    private final long openMs = Util.getMillis();
    private boolean dragging;
    private boolean resizing;
    private double grabX;
    private double grabY;
    private double pressX;
    private double pressY;
    private long headerClickMs;
    private float k;
    private float cf;
    private float panelAlpha;
    private int screenW;
    private int screenH;
    private int wx;
    private int wy;
    private int ww;
    private int wh;
    protected final TabletControls ui = new TabletControls();
    protected int left;
    protected int top;
    protected int wide;
    protected int tall;
    protected int rightX;
    protected int sideW;
    protected int listTop;
    protected int listBottom;
    protected float scopeX;
    protected float scopeY;
    protected float scopeR;
    protected float zoom = 1.0F;
    protected float zoomTo = 1.0F;
    protected float targetScroll;
    protected float scroll;
    protected boolean farFirst;

    protected RadarPanelScreen(Component title, RadarPanelScreen.WindowState window, int listInset, int footHeight) {
        super(title);
        this.window = window;
        this.listInset = listInset;
        this.footHeight = footHeight;
    }

    protected abstract void prepare(float var1);

    protected abstract void header(GuiGraphics var1);

    protected abstract void scope(GuiGraphics var1, float var2);

    protected abstract void compactInfo(GuiGraphics var1, int var2, int var3, int var4);

    protected abstract void contactList(GuiGraphics var1);

    protected abstract void contactRow(GuiGraphics var1, int var2, int var3, int var4, int var5);

    protected abstract void details(GuiGraphics var1);

    protected abstract void clickScope(double var1, double var3);

    protected Object key(String name) {
        return List.of(this.uid, name);
    }

    protected Object key(String name, int i) {
        return List.of(this.uid, name, i);
    }

    protected static String tr(String key, Object... args) {
        return Component.translatable("screen.irondrone.buk." + key, args).getString();
    }

    protected static String distance(double blocks) {
        if (blocks < 1000.0) {
            return Component.translatable("gui.irondrone.map.range.m", new Object[]{Math.round(blocks)}).getString();
        } else {
            String km = blocks % 1000.0 == 0.0 ? Long.toString(Math.round(blocks / 1000.0)) : String.format(Locale.ROOT, "%.1f", blocks / 1000.0);
            return Component.translatable("gui.irondrone.map.range.km", new Object[]{km}).getString();
        }
    }

    protected void init() {
        float real = (float)this.minecraft.getWindow().getGuiScale();
        this.k = Math.min(2.0F / real, Math.min(this.width / 866.0F, this.height / 496.0F));
        this.screenW = Math.round(this.width / this.k);
        this.screenH = Math.round(this.height / this.k);
        this.dragging = this.resizing = false;
        this.window.savedW = Math.min(this.window.savedW, this.screenW - 16);
        this.window.savedH = Math.min(this.window.savedH, this.screenH - 16);
        if (this.window.centered && !this.window.compact) {
            this.centerWindow();
        }

        this.clampPosition();
    }

    private int targetW() {
        return this.window.compact ? 342 : this.window.savedW;
    }

    private int targetH() {
        return this.window.compact ? 386 : this.window.savedH;
    }

    private void clampPosition() {
        this.window.savedX = Mth.clamp(this.window.savedX, 8, this.screenW - 8 - this.targetW());
        this.window.savedY = Mth.clamp(this.window.savedY, 8, this.screenH - 8 - this.targetH());
    }

    private void centerWindow() {
        this.window.savedX = (this.screenW - this.targetW()) / 2;
        this.window.savedY = (this.screenH - this.targetH()) / 2;
    }

    private void toggleCompact() {
        this.window.compact = !this.window.compact;
        if (!this.window.compact && this.window.centered) {
            this.centerWindow();
        }

        this.clampPosition();
    }

    private void place() {
        this.cf = Anim.toward(this.key("compact"), this.window.compact ? 1.0F : 0.0F, 17.0F);
        this.panelAlpha = Anim.toward(this.key("panel"), !this.window.compact && this.cf < 0.42F ? 1.0F : 0.0F, 21.0F);
        float a = !this.dragging && !this.resizing ? 18.0F : 10000.0F;
        this.wx = Math.round(Anim.toward(this.key("x"), this.window.savedX, a));
        this.wy = Math.round(Anim.toward(this.key("y"), this.window.savedY, a));
        this.ww = Math.round(Anim.toward(this.key("w"), this.targetW(), a));
        this.wh = Math.round(Anim.toward(this.key("h"), this.targetH(), a));
        if (this.dragging || this.resizing) {
            this.wx = this.window.savedX;
            this.wy = this.window.savedY;
            this.ww = this.targetW();
            this.wh = this.targetH();
        }

        this.left = this.wx + 14;
        this.top = this.wy + 52;
        this.sideW = Mth.clamp(Math.round(this.ww * 0.365F), 252, 342);
        this.rightX = this.wx + this.ww - 14 - this.sideW;
        this.wide = this.ww - 28 - Math.round((this.sideW + 15) * (1.0F - this.cf));
        this.tall = this.wh - 52 - 14 - Math.round(33.0F * this.cf);
        this.scopeX = this.left + this.wide / 2.0F;
        this.scopeY = this.top + this.tall / 2.0F;
        this.scopeR = Math.min(this.wide, this.tall) * 0.5F - 25.0F;
        this.listTop = this.top + this.listInset;
        this.listBottom = this.wy + this.wh - 14 - this.footHeight - 10;
        this.zoom = Anim.toward(this.key("zoom"), this.zoomTo, 16.0F);
    }

    public void renderBackground(GuiGraphics g, int mx, int my, float dt) {
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        TabletSkin.px = 1.0F / (this.k * (float)this.minecraft.getWindow().getGuiScale());
        this.ui.begin((int)(mouseX / this.k), (int)(mouseY / this.k));
        this.place();
        this.prepare(partialTick);
        float age = (float)(Util.getMillis() - this.openMs) / 1000.0F;
        float pop = Anim.back(age / 0.29F);
        g.pose().pushPose();
        g.pose().scale(this.k, this.k, 1.0F);
        g.pose().translate(0.0F, (1.0F - pop) * 15.0F, 0.0F);
        float lift = Anim.toward(this.key("lift"), !this.dragging && !this.resizing ? 0.0F : 1.0F, 18.0F);
        TabletSkin.shadow(g, this.wx, this.wy, this.ww, this.wh, 21.0F, 1.0F);
        TabletSkin.card(g, this.wx, this.wy, this.ww, this.wh, 21.0F, -16185079, Anim.mix(-13619152, -9671572, lift));
        this.header(g);
        this.scope(g, age);
        if (this.cf > 0.75F) {
            int y = this.wy + this.wh - 14 - 10;
            this.compactInfo(g, this.left + 5, y, this.wide - 10);
        }

        if (!this.window.compact && this.cf < 0.35F && this.panelAlpha > 0.02F) {
            this.clip(g, this.left + this.wide + 2, this.top, this.wx + this.ww - 14, this.wy + this.wh - 14 + 1);
            g.pose().pushPose();
            g.pose().translate(10.0F * (1.0F - this.panelAlpha), 0.0F, 0.0F);
            this.contactList(g);
            this.details(g);
            g.pose().popPose();
            unclip(g);
        }

        if (!this.window.compact && this.cf < 0.1F) {
            this.grip(g);
        }

        if (!this.ui.hint.isEmpty() && !this.dragging && !this.resizing) {
            float w = Math.min(300.0F, TabletSkin.measure(this.ui.hint, 9.0F, false) + 20.0F);
            float x = Mth.clamp(this.ui.mx - w * 0.5F, 4.0F, this.screenW - w - 4.0F);
            float y = this.ui.my < 36 ? this.ui.my + 15 : this.ui.my - 30;
            TabletSkin.shadow(g, x, y, w, 22.0F, 7.0F, 0.9F);
            TabletSkin.card(g, x, y, w, 22.0F, 7.0F, -14474461, -13619152);
            TabletSkin.label(g, this.ui.hint, x + 10.0F, y + 11.0F, 9.0F, -328966, w - 20.0F);
        }

        g.flush();
        g.pose().popPose();
    }

    protected void clip(GuiGraphics g, int x, int y, int x1, int y1) {
        g.flush();
        g.enableScissor(Math.round(x * this.k), Math.round(y * this.k), Math.round(x1 * this.k), Math.round(y1 * this.k));
    }

    protected static void unclip(GuiGraphics g) {
        g.flush();
        g.disableScissor();
    }

    protected final void drawHeader(GuiGraphics g, String symbol, String state, boolean busy, boolean raised, String caption, int buttonWidth, Runnable action) {
        int cy = this.wy + 26;
        int end = this.wx + this.ww - 14;
        boolean slim = this.ww < 540;
        int bw = slim ? 29 : buttonWidth;
        int dx = end - 74 - bw;
        int x = this.left + 3;
        TabletSkin.round(g, x, cy - 15, 30.0F, 30.0F, 10.0F, -15132391);
        TabletSkin.icon(g, symbol, x + 15, cy, 18.0F, -328966);
        x += 40;
        String title = this.getTitle().getString();
        float sw = Math.min(126.0F, TabletSkin.measure(state, 9.0F, false) + 25.0F);
        float tw = Math.min(TabletSkin.measure(title, 16.0F, true), dx - x - (slim ? 10.0F : sw + 24.0F));
        TabletSkin.strong(g, title, x, cy - (slim ? 6 : 0), 16.0F, -328966, tw);
        float sx = slim ? x : x + tw + 13.0F;
        float sy = slim ? cy + 8 : cy;
        if (!slim) {
            TabletSkin.round(g, sx, sy - 10.0F, sw, 20.0F, 10.0F, -15132391);
        }

        float dot = sx + (slim ? 3 : 10);
        TabletSkin.disc(g, dot, sy, 2.4F, busy ? TabletSkin.alpha(-328966, Anim.pulse(1.2F, 0.25F)) : (raised ? -328966 : -9671572));
        TabletSkin.label(g, state, dot + 7.0F, sy, 9.0F, -2171170, sw - 23.0F);
        boolean hot = this.ui.hit(dx, cy - 14, bw, 28.0F, slim ? caption : "", action) && action != null;
        float active = Anim.toward(this.key("raised"), !raised && action != null ? 0.0F : 1.0F, 17.0F);
        float hover = Anim.toward(this.key("deployHover"), hot ? 1.0F : 0.0F, 19.0F);
        int ink = action == null ? -5526613 : Anim.mix(-16185079, -328966, active);
        TabletSkin.round(g, dx, cy - 14, bw, 28.0F, 14.0F, Anim.mix(Anim.mix(-328966, -2171170, hover), Anim.mix(-15132391, -13619152, hover), active));
        TabletSkin.icon(g, raised ? "stow" : "radar", dx + (slim ? bw * 0.5F : 16.0F), cy, 15.0F * this.ui.bounce(dx, cy - 14, bw, 28.0F), ink);
        if (!slim) {
            TabletSkin.center(g, caption, dx + bw * 0.5F + 9.5F, cy, 10.0F, ink, bw - 38);
        }

        TabletSkin.line(g, end - 67, cy - 8, end - 67, cy + 8, 0.65F, -13619152);
        this.ui
            .small(g, end - 44, cy, 27.0F, this.window.compact ? "full" : "minus", tr(this.window.compact ? "expand" : "minimize"), false, this::toggleCompact);
        this.ui.small(g, end - 13, cy, 27.0F, "close", tr("close"), false, this::onClose);
    }

    private void grip(GuiGraphics g) {
        int x = this.wx + this.ww;
        int y = this.wy + this.wh;
        boolean hot = this.resizing || this.ui.over(x - 15, y - 15, 15.0F, 15.0F);
        int color = Anim.mix(-9671572, -328966, Anim.toward(this.key("grip"), hot ? 1.0F : 0.0F, 18.0F));

        for (int i = 0; i < 2; i++) {
            int d = 10 + i * 3;
            TabletSkin.line(g, x - d, y - 5, x - 5, y - d, 0.85F, color);
        }
    }

    private void zoom(double delta) {
        this.zoomTo = Mth.clamp(this.zoomTo * (float)Math.pow(1.35, delta), 1.0F, 32.0F);
    }

    protected final boolean inView(double x, double y) {
        return x >= this.left && x < this.left + this.wide && y >= this.top && y < this.top + this.tall;
    }

    protected final void polar(GuiGraphics g, float sweep, int turn, float run, float enter) {
        float x = this.scopeX;
        float y = this.scopeY;
        float r = this.scopeR;

        for (int i = 1; i <= 3; i++) {
            float t = i / 3.0F;
            circle(g, x, y, r * t, i == 3 ? 0.9F : 0.63F, TabletSkin.alpha(i == 3 ? -1996488705 : 738197503, enter));
        }

        for (int i = 0; i < 24; i++) {
            float a = i * (float) (Math.PI * 2) / 24.0F;
            float dx = Mth.sin(a);
            float dy = -Mth.cos(a);
            float d = r - (i % 6 == 0 ? 9 : (i % 2 == 0 ? 5 : 3));
            TabletSkin.line(g, x + dx * d, y + dy * d, x + dx * r, y + dy * r, 0.8F, i % 6 == 0 ? -2171170 : -9671572);
            if (i % 6 == 0) {
                String dir = Component.translatable("hud.irondrone.radar." + "nesw".charAt(i / 6)).getString();
                TabletSkin.center(g, dir, x + dx * (r + 13.0F), y + dy * (r + 13.0F), 10.0F, i == 0 ? -328966 : -5526613, 15.0F);
            }
        }

        if (run > 0.01F) {
            float a = sweep * (float) (Math.PI / 180.0);
            float dx = Mth.sin(a);
            float dy = -Mth.cos(a);
            TabletSkin.line(g, x + dx * 10.0F, y + dy * 10.0F, x + dx * r, y + dy * r, 0.8F, TabletSkin.alpha(-2046820353, run));

            for (int ix = 0; ix < 32; ix++) {
                float b = a - turn * 0.021F;
                TabletSkin.line(
                    g,
                    x + Mth.sin(a) * r,
                    y - Mth.cos(a) * r,
                    x + Mth.sin(b) * r,
                    y - Mth.cos(b) * r,
                    1.5F,
                    TabletSkin.alpha(-328966, run * (1.0F - ix / 32.0F))
                );
                a = b;
            }
        }
    }

    protected static void arrow(GuiGraphics g, float x, float y, float degrees, float size, int ink, boolean fill) {
        float a = degrees * (float) (Math.PI / 180.0);
        float dx = Mth.sin(a) * size;
        float dy = -Mth.cos(a) * size;
        float bx = x - dx * 0.75F;
        float by = y - dy * 0.75F;
        float x0 = bx - dy * 0.72F;
        float y0 = by + dx * 0.72F;
        float x1 = bx + dy * 0.72F;
        float y1 = by - dx * 0.72F;
        if (fill) {
            TabletSkin.triangle(g, x + dx, y + dy, x0, y0, x1, y1, ink);
        } else {
            TabletSkin.line(g, x + dx, y + dy, x0, y0, 1.3F, ink);
            TabletSkin.line(g, x + dx, y + dy, x1, y1, 1.3F, ink);
            TabletSkin.line(g, x0, y0, x1, y1, 1.3F, ink);
        }
    }

    protected static void circle(GuiGraphics g, float cx, float cy, float r, float w, int c) {
        int n = Math.max(48, Math.round(r));
        float x = cx + r;
        float y = cy;

        for (int i = 1; i <= n; i++) {
            float a = (float) (Math.PI * 2) * i / n;
            float x1 = cx + r * Mth.cos(a);
            float y1 = cy + r * Mth.sin(a);
            TabletSkin.line(g, x, y, x1, y1, w, c);
            x = x1;
            y = y1;
        }
    }

    protected final void scopeTools(GuiGraphics g, float span) {
        int x = this.left + 10;
        int y = this.top + this.tall - 34;
        TabletSkin.icon(g, "radar", x + 6, this.top + 17, 14.0F, -2171170);
        TabletSkin.strong(g, distance(span), x + 18, this.top + 17, 10.0F, -2171170, 66.0F);
        TabletSkin.card(g, x, y, 78.0F, 25.0F, 10.0F, -15132391, -13619152);
        this.ui.small(g, x + 13, y + 12.5F, 23.0F, "minus", tr("out"), false, this.zoomTo > 1.0F ? () -> this.zoom(-1.0) : null);
        this.ui.small(g, x + 39, y + 12.5F, 23.0F, "focus", tr("reset"), false, () -> this.zoomTo = 1.0F);
        this.ui.small(g, x + 65, y + 12.5F, 23.0F, "plus", tr("in"), false, this.zoomTo < 32.0F ? () -> this.zoom(1.0) : null);
    }

    protected final boolean onList(double x, double y) {
        return !this.window.compact && this.panelAlpha > 0.5F && x >= this.rightX && x < this.rightX + this.sideW && y >= this.listTop && y < this.listBottom;
    }

    protected final void listHeader(GuiGraphics g, String header, int size, Runnable flipOrder) {
        int x = this.rightX;
        int end = x + this.sideW;
        int y = this.top + 12;
        String count = String.valueOf(size);
        TabletSkin.strong(g, header, x + 2, y, 14.0F, -328966, 129.0F);
        float badge = x + Math.min(129.0F, TabletSkin.measure(header, 14.0F, true)) + 12.0F;
        float bw = Math.max(21.0F, TabletSkin.measure(count, 9.0F, true) + 11.0F);
        TabletSkin.round(g, badge, y - 9, bw, 18.0F, 9.0F, -14474461);
        TabletSkin.center(g, count, badge + bw / 2.0F, y, 9.0F, -2171170, bw - 4.0F);
        boolean sort = this.ui.hit(end - 130, y - 12, 130.0F, 24.0F, tr("sort"), flipOrder);
        int sortInk = sort ? -328966 : -5526613;
        TabletSkin.right(g, tr(this.farFirst ? "far" : "near"), end - 18, y, 9.0F, sortInk, 111.0F);
        TabletSkin.icon(g, this.farFirst ? "down" : "up", end - 7, y, 12.0F, sortInk);
    }

    protected final void rows(GuiGraphics g, int size, String emptyMessage) {
        int x = this.rightX;
        int end = x + this.sideW;
        int h = this.listBottom - this.listTop;
        float max = Math.max(0, size * 49 - 4 - h);
        this.targetScroll = Mth.clamp(this.targetScroll, 0.0F, max);
        this.scroll = Mth.clamp(Anim.toward(this.key("scroll"), this.targetScroll, 20.0F), 0.0F, max);
        if (size == 0) {
            TabletSkin.round(g, x, this.listTop, this.sideW, h, 14.0F, -15658735);
            float cx = x + this.sideW * 0.5F;
            float cy = this.listTop + h * 0.5F;
            TabletSkin.ring(g, cx, cy - 14.0F, 20.0F, 0.65F, -13619152);
            float pulse = (float)(Util.getMillis() % 2400L) / 2400.0F;
            TabletSkin.ring(g, cx, cy - 14.0F, 20.0F + pulse * 16.0F, 0.85F, TabletSkin.alpha(-9671572, 0.5F * (1.0F - pulse)));
            TabletSkin.icon(g, "radar", cx, cy - 14.0F, 21.0F, -5526613);
            TabletSkin.center(g, emptyMessage, cx, cy + 22.0F, 11.0F, -5526613, this.sideW - 22);
        } else {
            int rowW = max > 0.0F ? this.sideW - 7 : this.sideW;
            this.clip(g, x, this.listTop, end, this.listBottom);
            this.ui.clip(x, this.listTop, rowW, h);

            for (int i = 0; i < size; i++) {
                int ry = this.listTop + i * 49 - Math.round(this.scroll);
                if (ry + 49 > this.listTop && ry < this.listBottom) {
                    this.contactRow(g, i, x, ry, rowW);
                }
            }

            this.ui.unclip();
            unclip(g);
            if (max > 0.0F) {
                float thumb = Math.max(12.0F, (float)h * h / (h + max));
                TabletSkin.round(g, end - 3, this.listTop, 2.5F, h, 1.0F, -15132391);
                TabletSkin.round(g, end - 3, this.listTop + this.scroll * (h - thumb) / max, 2.5F, thumb, 1.0F, -9671572);
            }
        }
    }

    protected final void revealRow(int index) {
        int view = this.listBottom - this.listTop;
        float y = index * 49;
        if (y < this.targetScroll) {
            this.targetScroll = y;
        } else if (y + 49.0F - 1.0F > this.targetScroll + view) {
            this.targetScroll = y + 49.0F - 1.0F - view;
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX / this.k;
        double y = mouseY / this.k;
        if (this.ui.click(x, y, button)) {
            return true;
        } else if (x < this.wx || x >= this.wx + this.ww || y < this.wy || y >= this.wy + this.wh) {
            return super.mouseClicked(mouseX, mouseY, button);
        } else if (button != 0) {
            return true;
        } else {
            if (!this.window.compact && x >= this.wx + this.ww - 15 && y >= this.wy + this.wh - 15) {
                this.resizing = true;
                this.grabX = this.window.savedX + this.window.savedW - x;
                this.grabY = this.window.savedY + this.window.savedH - y;
            } else if (y < this.wy + 52) {
                long now = Util.getMillis();
                if (now - this.headerClickMs < 300L && Math.hypot(x - this.pressX, y - this.pressY) < 6.0) {
                    this.headerClickMs = 0L;
                    this.window.savedW = 776;
                    this.window.savedH = 446;
                    this.window.centered = true;
                    this.centerWindow();
                } else {
                    this.headerClickMs = now;
                    this.pressX = x;
                    this.pressY = y;
                    this.dragging = true;
                    this.grabX = x - this.window.savedX;
                    this.grabY = y - this.window.savedY;
                }
            } else if (this.inView(x, y)) {
                this.clickScope(x, y);
            }

            return true;
        }
    }

    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (this.dragging) {
            this.window.centered = false;
            this.window.savedX = (int)Math.round(mx / this.k - this.grabX);
            this.window.savedY = (int)Math.round(my / this.k - this.grabY);
            this.clampPosition();
            return true;
        } else if (this.resizing) {
            this.window.centered = false;
            this.window.savedW = Mth.clamp((int)Math.round(mx / this.k + this.grabX - this.window.savedX), 638, this.screenW - 8 - this.window.savedX);
            this.window.savedH = Mth.clamp((int)Math.round(my / this.k + this.grabY - this.window.savedY), 350, this.screenH - 8 - this.window.savedY);
            return true;
        } else {
            return super.mouseDragged(mx, my, button, dx, dy);
        }
    }

    public boolean mouseReleased(double x, double y, int button) {
        if (button != 0 || !this.dragging && !this.resizing) {
            return super.mouseReleased(x, y, button);
        } else {
            this.dragging = this.resizing = false;
            return true;
        }
    }

    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (this.onList(mx / this.k, my / this.k)) {
            this.targetScroll -= (float)scrollY * 49.0F;
            return true;
        } else if (this.inView(mx / this.k, my / this.k)) {
            this.zoom(scrollY);
            return true;
        } else {
            return super.mouseScrolled(mx, my, scrollX, scrollY);
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    protected static final class WindowState {
        private int savedX;
        private int savedY;
        private int savedW = 776;
        private int savedH = 446;
        private boolean compact;
        private boolean centered = true;
    }
}
