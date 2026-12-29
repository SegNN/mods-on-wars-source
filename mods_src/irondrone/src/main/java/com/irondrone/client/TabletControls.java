package com.irondrone.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

final class TabletControls {
    private final List<TabletControls.Hit> hits = new ArrayList<>();
    private final List<float[]> shields = new ArrayList<>();
    private final List<float[]> shieldsBefore = new ArrayList<>();
    private float[] clip;
    private boolean raised;
    int mx;
    int my;
    String hint = "";
    boolean motion = true;
    private DoubleConsumer drag;
    private Runnable commit;
    private float pressX = -1000000.0F;
    private float pressY;
    private long pressAt;

    void begin(int x, int y) {
        this.mx = x;
        this.my = y;
        this.hint = "";
        this.hits.clear();
        this.shieldsBefore.clear();
        this.shieldsBefore.addAll(this.shields);
        this.shields.clear();
        this.clip = null;
        this.raised = false;
    }

    void clip(float x, float y, float w, float h) {
        this.clip = new float[]{x, y, x + w, y + h};
    }

    void unclip() {
        this.clip = null;
    }

    void shield(float x, float y, float w, float h) {
        this.shields.add(new float[]{x, y, x + w, y + h});
        this.hits.add(new TabletControls.Hit(x, y, w, h, null, null));
        this.raised = true;
        if (this.mx >= x && this.mx < x + w && this.my >= y && this.my < y + h) {
            this.hint = "";
        }
    }

    boolean shielded(double x, double y) {
        for (float[] s : this.shieldsBefore) {
            if (x >= s[0] && x < s[2] && y >= s[1] && y < s[3]) {
                return true;
            }
        }

        return false;
    }

    boolean over(float x, float y, float w, float h) {
        return !(this.mx < x)
                && !(this.mx >= x + w)
                && !(this.my < y)
                && !(this.my >= y + h)
                && (this.clip == null || !(this.mx < this.clip[0]) && !(this.mx >= this.clip[2]) && !(this.my < this.clip[1]) && !(this.my >= this.clip[3]))
            ? this.raised || !this.shielded(this.mx, this.my)
            : false;
    }

    boolean hit(float x, float y, float w, float h, String tip, Runnable action) {
        return this.hit(x, y, w, h, tip, action, null);
    }

    boolean hit(float x, float y, float w, float h, String tip, Runnable action, Runnable alternate) {
        float x0 = x;
        float y0 = y;
        float x1 = x + w;
        float y1 = y + h;
        if (this.clip != null) {
            x0 = Math.max(x, this.clip[0]);
            y0 = Math.max(y, this.clip[1]);
            x1 = Math.min(x1, this.clip[2]);
            y1 = Math.min(y1, this.clip[3]);
        }

        if (!(x1 <= x0) && !(y1 <= y0)) {
            this.hits.add(new TabletControls.Hit(x0, y0, x1 - x0, y1 - y0, action, alternate));
            boolean over = this.over(x, y, w, h);
            if (over) {
                this.hint = tip;
            }

            return over;
        } else {
            return false;
        }
    }

    boolean grip(float x, float y, float w, float h, Runnable action) {
        this.hits.add(new TabletControls.Hit(x, y, w, h, action, null, true));
        return this.over(x, y, w, h);
    }

    boolean click(double x, double y, int key) {
        for (int i = this.hits.size() - 1; i >= 0; i--) {
            TabletControls.Hit hit = this.hits.get(i);
            if (hit.has(x, y)) {
                Runnable fn = key == 0 ? hit.press : (key == 1 ? hit.alternate : null);
                if (fn != null) {
                    this.mx = (int)x;
                    this.my = (int)y;
                    this.pressX = (float)x;
                    this.pressY = (float)y;
                    if (!hit.silent) {
                        this.pressAt = System.currentTimeMillis();
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    }

                    fn.run();
                }

                return true;
            }
        }

        return false;
    }

    float bounce(float x, float y, float w, float h) {
        long t = System.currentTimeMillis() - this.pressAt;
        if (this.motion && t < 300L && !(this.pressX < x) && !(this.pressX >= x + w) && !(this.pressY < y) && !(this.pressY >= y + h)) {
            float u = (float)t / 300.0F;
            return u < 0.35F
                ? Mth.lerp(u / 0.35F, 1.0F, 0.77F)
                : (u < 0.7F ? Mth.lerp((u - 0.35F) / 0.35F, 0.77F, 1.12F) : Mth.lerp((u - 0.7F) / 0.3F, 1.12F, 1.0F));
        } else {
            return 1.0F;
        }
    }

    void button(GuiGraphics g, float x, float y, float w, float h, String sym, String title, boolean primary, Runnable fn) {
        boolean hover = this.hit(x, y, w, h, "", fn) && fn != null;
        float lit = Anim.toward("tablet.b" + Math.round(x) + "." + Math.round(y) + title, hover ? 1.0F : 0.0F, 16.0F);
        int ink = fn == null ? -9671572 : (primary ? -16185079 : -328966);
        if (primary) {
            TabletSkin.round(g, x, y, w, h, h / 2.0F, fn == null ? -15000805 : Anim.mix(-328966, -2697514, lit));
        } else {
            TabletSkin.card(
                g, x, y, w, h, Math.min(7.0F, h / 2.0F), Anim.mix(-16185079, -14474461, lit), fn == null ? -14803426 : Anim.mix(-13619152, -10855846, lit)
            );
        }

        float size = h >= 24.0F ? 10.4F : (h >= 17.0F ? 8.6F : 7.8F);
        float iw = sym.isEmpty() ? 0.0F : size + 5.0F;
        float tw = Math.min(w - iw - 8.0F, TabletSkin.measure(title, size, true));
        if (iw > 0.0F) {
            TabletSkin.icon(g, sym, x + (w - tw - iw) / 2.0F + size / 2.0F, y + h * 0.5F, (size + 2.5F) * this.bounce(x, y, w, h), ink);
        }

        TabletSkin.center(g, title, x + (w + iw) * 0.5F, y + h * 0.5F - 0.3F, size, ink, tw);
    }

    boolean small(GuiGraphics g, float cx, float cy, float size, String sym, String tip, boolean on, Runnable fn) {
        return this.small(g, cx, cy, size, sym, tip, on, fn, null);
    }

    boolean small(GuiGraphics g, float cx, float cy, float size, String sym, String tip, boolean on, Runnable fn, Runnable alternate) {
        float x = cx - size / 2.0F;
        float y = cy - size / 2.0F;
        boolean hover = this.hit(x, y, size, size, tip, fn, alternate) && fn != null;
        float lit = Anim.toward("tablet.s" + Math.round(cx) + "." + Math.round(cy) + sym, hover ? 1.0F : 0.0F, 16.0F);
        if (on) {
            TabletSkin.disc(g, cx, cy, size / 2.0F, -328966);
        } else if (lit > 0.01F) {
            TabletSkin.disc(g, cx, cy, size / 2.0F, TabletSkin.alpha(-14013910, lit));
        }

        TabletSkin.icon(
            g, sym, cx, cy, size * 0.56F * this.bounce(x, y, size, size), fn == null ? -11776948 : (on ? -16185079 : Anim.mix(-2171170, -328966, lit))
        );
        return hover;
    }

    void slider(GuiGraphics g, float x, float cy, float w, double value, DoubleConsumer change, Runnable save) {
        boolean over = this.hit(x - 4.0F, cy - 7.0F, w + 8.0F, 14.0F, "", () -> {
            this.drag = at -> change.accept(Mth.clamp((at - x) / w, 0.0, 1.0));
            this.commit = save;
            this.drag.accept(this.mx);
        });
        float a = x + (float)Mth.clamp(value, 0.0, 1.0) * w;
        float lit = Anim.toward("tablet.sl" + Math.round(x) + "." + Math.round(cy), !over && this.drag == null ? 0.0F : 1.0F, 16.0F);
        TabletSkin.round(g, x, cy - 0.9F, w, 1.8F, 0.9F, -13619152);
        TabletSkin.round(g, x, cy - 0.9F, a - x, 1.8F, 0.9F, -328966);
        if (lit > 0.01F) {
            TabletSkin.disc(g, a, cy, 4.2F + 3.0F * lit, TabletSkin.alpha(822083583, lit));
        }

        TabletSkin.disc(g, a, cy, 5.0F, -16185079);
        TabletSkin.disc(g, a, cy, 3.9F, -328966);
    }

    boolean dragging() {
        return this.drag != null;
    }

    boolean dragged(double x) {
        if (this.drag == null) {
            return false;
        } else {
            this.drag.accept(x);
            return true;
        }
    }

    boolean release() {
        if (this.drag == null) {
            return false;
        } else {
            this.drag = null;
            this.commit.run();
            this.commit = null;
            return true;
        }
    }

    void step(GuiGraphics g, float x, float cy, float w, String value, Runnable minus, Runnable plus) {
        float r = x + w;
        TabletSkin.card(g, r - 68.0F, cy - 10.0F, 68.0F, 20.0F, 6.0F, -16185079, -13619152);
        this.small(g, r - 58.0F, cy, 17.0F, "minus", "", false, minus);
        this.small(g, r - 10.0F, cy, 17.0F, "plus", "", false, plus);
        TabletSkin.center(g, value, r - 34.0F, cy - 0.3F, 9.4F, -328966, 30.0F);
    }

    void toggle(GuiGraphics g, float right, float cy, String key, boolean on, Runnable fn) {
        float w = 24.0F;
        float h = 13.0F;
        float x = right - w;
        this.hit(x - 2.0F, cy - h / 2.0F - 2.0F, w + 4.0F, h + 4.0F, "", fn);
        float t = Anim.toward("tablet.t" + key, on ? 1.0F : 0.0F, 16.0F);
        TabletSkin.round(g, x, cy - h / 2.0F, w, h, h / 2.0F, Anim.mix(-14013910, -328966, t));
        TabletSkin.disc(g, x + h / 2.0F + t * (w - h), cy, h / 2.0F - 2.0F, Anim.mix(-5526613, -16185079, t));
    }

    float chip(GuiGraphics g, float x, float y, float h, String title, boolean on, Runnable fn) {
        float w = TabletSkin.measure(title, 8.0F, true) + 14.0F;
        boolean hover = this.hit(x, y, w, h, "", fn);
        float t = Anim.toward("tablet.c" + title + Math.round(y), on ? 1.0F : 0.0F, 16.0F);
        TabletSkin.round(g, x, y, w, h, h / 2.0F, Anim.mix(hover ? -14474461 : -15527149, -328966, t));
        TabletSkin.center(g, title, x + w / 2.0F, y + h / 2.0F - 0.3F, 8.0F, Anim.mix(hover ? -328966 : -2171170, -16185079, t), w - 8.0F);
        return w;
    }

    private record Hit(float x, float y, float w, float h, Runnable press, Runnable alternate, boolean silent) {
        Hit(float x, float y, float w, float h, Runnable press, Runnable alternate) {
            this(x, y, w, h, press, alternate, false);
        }

        boolean has(double a, double b) {
            return a >= this.x && a < this.x + this.w && b >= this.y && b < this.y + this.h;
        }
    }
}
