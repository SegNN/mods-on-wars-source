package com.irondrone.client;

import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.RadarTruckEntity;
import com.irondrone.network.RadarScopePayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class RadarScreen extends RadarPanelScreen {
    private static final RadarPanelScreen.WindowState WINDOW = new RadarPanelScreen.WindowState();
    private static final int FOOT = 104;
    private static final String[] METRICS = new String[]{"range", "altitude", "bearing"};
    private final RadarTruckEntity radar;
    private final List<RadarScopePayload.Blip> contacts = new ArrayList<>();
    private CrtKit.Phosphor phosphor = new CrtKit.Phosphor();
    private RadarScreen.Filter filter = RadarScreen.Filter.ALL;
    private List<RadarScopePayload.Blip> snapshot = List.of();
    private int foreign;
    private int pinned = -1;
    private RadarScopePayload.Blip selected;
    private RadarScopePayload.Blip hovered;
    private float sweep;
    private float axis;
    private int turn;
    private boolean scanning;

    public RadarScreen(RadarTruckEntity radar) {
        super(
            Component.translatable("screen.irondrone.radar.header", new Object[]{Component.translatable(RadarTruckEntity.nameKey(radar.type()))}),
            WINDOW,
            70,
            104
        );
        this.radar = radar;
    }

    private static String radarText(String key) {
        return Component.translatable("screen.irondrone.radar." + key).getString();
    }

    private static String name(RadarScopePayload.Blip b) {
        return Component.translatable("screen.irondrone.tablet.short." + b.type()).getString();
    }

    private double distanceTo(RadarScopePayload.Blip b) {
        return Math.hypot(b.x() - this.radar.getX(), b.z() - this.radar.getZ());
    }

    private float bearing(RadarScopePayload.Blip b) {
        return (float)Mth.positiveModulo(Math.toDegrees(Math.atan2(b.x() - this.radar.getX(), this.radar.getZ() - b.z())), 360.0);
    }

    private String metric(RadarScopePayload.Blip b, int i) {
        return switch (i) {
            case 0 -> tr("metres", new Object[]{Math.round(this.distanceTo(b))});
            case 1 -> tr("metres", new Object[]{Math.round(Math.max(0.0F, b.y()))});
            default -> String.format(Locale.ROOT, "%03d°", Math.round(this.bearing(b)) % 360);
        };
    }

    public void tick() {
        if (this.minecraft.player == null || this.minecraft.player.getVehicle() != this.radar || this.radar.isRemoved() || this.radar.isWreck()) {
            this.onClose();
        }
    }

    private void refresh() {
        this.contacts.clear();
        this.foreign = 0;
        RadarScopePayload.Blip nearest = null;
        RadarScopePayload.Blip chosen = null;
        double best = Double.MAX_VALUE;

        for (RadarScopePayload.Blip b : this.snapshot) {
            if (!b.own()) {
                this.foreign++;
            }

            if (this.filter == RadarScreen.Filter.ALL || b.own() == (this.filter == RadarScreen.Filter.OWN)) {
                this.contacts.add(b);
                if (b.id() == this.pinned) {
                    chosen = b;
                }

                if (!b.own() || this.filter == RadarScreen.Filter.OWN) {
                    double d = this.distanceTo(b);
                    if (d < best) {
                        best = d;
                        nearest = b;
                    }
                }
            }
        }

        if (chosen == null && !this.snapshot.isEmpty()) {
            this.pinned = -1;
        }

        RadarScopePayload.Blip next = chosen != null ? chosen : nearest;
        if (next != null && (this.selected == null || this.selected.id() != next.id())) {
            Anim.mark(this.key("focus"));
        }

        this.selected = next;
        Comparator<RadarScopePayload.Blip> order = Comparator.comparingDouble(this::distanceTo);
        this.contacts.sort(this.farFirst ? order.reversed() : order);
    }

    private void select(RadarScopePayload.Blip b) {
        this.focus(b.id() == this.pinned ? -1 : b.id());
    }

    private void focus(int id) {
        this.pinned = id;
        this.refresh();
        if (this.selected != null) {
            this.revealRow(this.contacts.indexOf(this.selected));
            float fit = (float)(this.radar.range() / Math.max(1.0, this.distanceTo(this.selected)));
            this.zoomTo = Mth.clamp(this.zoomTo, 1.0F, Math.max(1.0F, fit * 0.92F));
        }
    }

    private void filter(RadarScreen.Filter mode) {
        this.filter = mode;
        this.targetScroll = 0.0F;
        this.refresh();
    }

    @Override
    protected void prepare(float partialTick) {
        boolean up = this.radar.radarUp();
        List<RadarScopePayload.Blip> live = up ? RadarClient.scopeOf(this.radar.getId()) : List.of();
        if (live != this.snapshot || up != this.scanning) {
            if (!up) {
                this.phosphor = new CrtKit.Phosphor();
            }

            this.scanning = up;
            this.snapshot = live;
            this.refresh();
        }

        this.sweep = Mth.wrapDegrees(this.radar.getYRot() + this.radar.beamYaw(partialTick) + 180.0F);
        this.turn = this.radar.beamTurn(partialTick);
        this.axis = this.radar.getYRot() + this.radar.antennaYaw(partialTick) + 180.0F;
        if (this.scanning) {
            this.phosphor.begin(this.sweep);

            for (RadarScopePayload.Blip b : this.snapshot) {
                this.phosphor.see(b.id(), this.bearing(b), b.x(), b.y(), b.z());
            }

            this.phosphor.forget(30000L);
        }

        this.hovered = null;
        if (this.inView(this.ui.mx, this.ui.my)) {
            this.hovered = this.contactAt(this.ui.mx, this.ui.my);
            if (this.hovered != null) {
                this.ui.hint = name(this.hovered) + "  ·  " + this.metric(this.hovered, 0);
            }
        } else if (this.onList(this.ui.mx, this.ui.my)) {
            float offset = this.ui.my - this.listTop + this.scroll;
            int row = (int)(offset / 49.0F);
            if (row < this.contacts.size() && offset % 49.0F < 45.0F) {
                this.hovered = this.contacts.get(row);
            }
        }
    }

    @Override
    protected void header(GuiGraphics g) {
        RadarTruckEntity.Stance s = this.radar.stance();
        boolean busy = s != RadarTruckEntity.Stance.UP && s != RadarTruckEntity.Stance.STOWED;
        String state = radarText("state." + s.name().toLowerCase(Locale.ROOT));
        state = Character.toUpperCase(state.charAt(0)) + state.substring(1);
        boolean folding = s == RadarTruckEntity.Stance.UP || s == RadarTruckEntity.Stance.RETURNING || s == RadarTruckEntity.Stance.LOWERING;
        this.drawHeader(g, "tower", state, busy, folding, radarText(folding ? "fold" : "raise"), 145, busy ? null : () -> RadarClient.toggle(this.radar));
    }

    private float range() {
        return (float)this.radar.range() / this.zoom;
    }

    private double[] visible(RadarScopePayload.Blip b) {
        double[] p = this.phosphor.at(b.id());
        return p != null && !(Mth.square(p[0] - this.radar.getX()) + Mth.square(p[2] - this.radar.getZ()) > Mth.square(this.range())) ? p : null;
    }

    private float xOf(double[] p) {
        return this.scopeX + (float)(p[0] - this.radar.getX()) * (this.scopeR / this.range());
    }

    private float yOf(double[] p) {
        return this.scopeY + (float)(p[2] - this.radar.getZ()) * (this.scopeR / this.range());
    }

    private RadarScopePayload.Blip contactAt(double x, double y) {
        RadarScopePayload.Blip hit = null;
        double best = 100.0;

        for (RadarScopePayload.Blip b : this.contacts) {
            double[] p = this.visible(b);
            if (p != null) {
                double d = Mth.square(this.xOf(p) - x) + Mth.square(this.yOf(p) - y);
                if (d < best) {
                    best = d;
                    hit = b;
                }
            }
        }

        return hit;
    }

    @Override
    protected void clickScope(double x, double y) {
        RadarScopePayload.Blip b = this.contactAt(x, y);
        if (b != null) {
            this.select(b);
        }
    }

    @Override
    protected void scope(GuiGraphics g, float age) {
        float enter = Anim.out(age / 0.32F);
        float run = Anim.toward(this.key("sweep"), this.scanning ? 1.0F : 0.0F, 9.0F);
        TabletSkin.card(g, this.left, this.top, this.wide, this.tall, 15.0F, -15987700, -14079703);
        this.clip(g, this.left + 2, this.top + 2, this.left + this.wide - 2, this.top + this.tall - 2);
        this.polar(g, this.sweep, this.turn, run, enter * (0.55F + 0.45F * run));
        if (this.scanning && this.radar.fixedArray() && this.radar.beamSector() < 180.0F) {
            for (int side = -1; side <= 1; side += 2) {
                float a = (this.axis + side * this.radar.beamSector()) * (float) (Math.PI / 180.0);
                TabletSkin.line(g, this.scopeX, this.scopeY, this.scopeX + Mth.sin(a) * this.scopeR, this.scopeY - Mth.cos(a) * this.scopeR, 0.9F, -9671572);
            }
        }

        if (!this.scanning && this.radar.stance() != RadarTruckEntity.Stance.STOWED) {
            float t = (float)(Util.getMillis() % 1750L) / 1750.0F;
            circle(g, this.scopeX, this.scopeY, 12.0F + t * (this.scopeR - 12.0F), 1.0F, TabletSkin.alpha(-328966, (1.0F - t) * 0.48F));
        }

        TabletSkin.disc(g, this.scopeX, this.scopeY, 9.5F, -16185079);
        TabletSkin.ring(g, this.scopeX, this.scopeY, 9.5F, 0.8F, -1996488705);
        arrow(g, this.scopeX, this.scopeY, this.radar.getYRot() + 180.0F, 5.0F, -328966, true);

        for (RadarScopePayload.Blip b : this.contacts) {
            if (b != this.selected && b != this.hovered) {
                this.mark(g, b);
            }
        }

        if (this.hovered != null && this.hovered != this.selected) {
            this.mark(g, this.hovered);
        }

        if (this.selected != null) {
            this.mark(g, this.selected);
        }

        unclip(g);
        this.scopeTools(g, this.range());
        if (this.minecraft.level != null) {
            long day = (this.minecraft.level.getDayTime() + 6000L) % 24000L;
            String clock = String.format(Locale.ROOT, "%02d:%02d", day / 1000L, day % 1000L * 60L / 1000L);
            int end = this.left + this.wide - 12;
            TabletSkin.icon(g, "clock", end - 39, this.top + 17, 12.0F, -5526613);
            TabletSkin.right(g, clock, end, this.top + 17, 10.0F, -2171170, 32.0F);
        }
    }

    private static void symbol(GuiGraphics g, float x, float y, float size, boolean own, int ink, boolean fill) {
        if (!own) {
            arrow(g, x, y, 180.0F, size, ink, fill);
        } else if (fill) {
            TabletSkin.disc(g, x, y, size * 0.78F, ink);
        } else {
            TabletSkin.ring(g, x, y, size * 0.75F, 1.35F, ink);
        }
    }

    private void mark(GuiGraphics g, RadarScopePayload.Blip b) {
        double[] p = this.visible(b);
        if (p == null) {
            if (b == this.selected) {
                if (this.phosphor.at(b.id()) == null && this.distanceTo(b) <= this.range()) {
                    double[] live = new double[]{b.x(), b.y(), b.z()};
                    int faint = TabletSkin.alpha(-328966, 0.3F + 0.3F * Anim.pulse(1.2F, 0.25F));
                    symbol(g, this.xOf(live), this.yOf(live), 6.3F, b.own(), faint, false);
                    TabletSkin.ring(g, this.xOf(live), this.yOf(live), 11.0F, 0.95F, faint);
                } else {
                    float a = this.bearing(b) * (float) (Math.PI / 180.0);
                    float x = this.scopeX + Mth.sin(a) * (this.scopeR - 6.0F);
                    float y = this.scopeY - Mth.cos(a) * (this.scopeR - 6.0F);
                    arrow(g, x, y, this.bearing(b), 6.0F, -328966, true);
                    this.ui.hit(x - 9.0F, y - 9.0F, 18.0F, 18.0F, tr("reset", new Object[0]), () -> this.zoomTo = 1.0F);
                }
            }
        } else {
            float x = this.xOf(p);
            float y = this.yOf(p);
            float bright = this.phosphor.glow(b.id(), 2600.0F);
            float pulse = this.phosphor.glow(b.id(), 270.0F);
            boolean active = b == this.selected || b == this.hovered;
            float focus = Anim.toward(this.key("dot", b.id()), active ? 1.0F : 0.0F, 20.0F);
            if (pulse > 0.02F) {
                TabletSkin.ring(g, x, y, 8.0F + (1.0F - pulse) * 12.0F, 1.0F, TabletSkin.alpha(-328966, 0.65F * pulse));
            }

            int ink = active ? -328966 : TabletSkin.alpha(-328966, 0.64F + 0.36F * bright);
            symbol(g, x, y, 6.3F + focus, b.own(), ink, b == this.selected);
            if (focus > 0.01F) {
                float arrival = b == this.selected ? Anim.out(Anim.since(this.key("focus")) / 0.25F) : focus;
                TabletSkin.ring(g, x, y, 11.0F + (1.0F - arrival) * 5.0F, 0.95F, TabletSkin.alpha(-328966, focus));
            }
        }
    }

    @Override
    protected void contactList(GuiGraphics g) {
        this.listHeader(g, radarText("contacts"), this.snapshot.size(), () -> {
            this.farFirst = !this.farFirst;
            this.targetScroll = 0.0F;
            this.refresh();
        });
        int x = this.rightX;
        int y = this.top + 31;
        float w = (this.sideW - 6) / 3.0F;
        TabletSkin.round(g, x, y, this.sideW, 27.0F, 11.0F, -15132391);
        float tab = Anim.toward(this.key("filter"), this.filter.ordinal(), 21.0F);
        TabletSkin.round(g, x + 3 + tab * w, y + 3, w, 21.0F, 8.0F, -328966);

        for (RadarScreen.Filter mode : RadarScreen.Filter.values()) {
            float start = x + 3 + w * mode.ordinal();
            boolean hot = this.ui.hit(start, y, w, 27.0F, "", () -> this.filter(mode));
            float lit = Math.max(0.0F, 1.0F - Math.abs(tab - mode.ordinal()));
            int ink = Anim.mix(hot ? -328966 : -5526613, -16185079, lit);
            boolean own = mode == RadarScreen.Filter.OWN;

            String caption = switch (mode) {
                case ALL -> radarText("all");
                case FOREIGN -> radarText("foreign") + " " + this.foreign;
                case OWN -> radarText("own") + " " + (this.snapshot.size() - this.foreign);
            };
            float size = Math.min(w - 23.0F, TabletSkin.measure(caption, 9.0F, true));
            float cx = start + w / 2.0F;
            if (mode != RadarScreen.Filter.ALL) {
                symbol(g, cx - size / 2.0F - 6.0F, y + 13.5F, 4.6F, own, ink, false);
                cx += 6.0F;
            }

            TabletSkin.center(g, caption, cx, y + 13.5F, 9.0F, ink, w - 21.0F);
        }

        this.rows(g, this.contacts.size(), this.emptyMessage());
    }

    private String emptyMessage() {
        return this.scanning ? tr("none", new Object[0]) : radarText(this.radar.stance() == RadarTruckEntity.Stance.STOWED ? "offline" : "moving");
    }

    @Override
    protected void contactRow(GuiGraphics g, int i, int x, int ry, int rowW) {
        RadarScopePayload.Blip b = this.contacts.get(i);
        boolean hot = this.ui.hit(x, ry, rowW, 45.0F, "", () -> this.select(b));
        float hv = Anim.toward(this.key("rowHot", b.id()), !hot && this.hovered != b ? 0.0F : 1.0F, 18.0F);
        float lit = Anim.toward(this.key("row", b.id()), this.selected == b ? 1.0F : 0.0F, 20.0F);
        int ink = Anim.mix(-328966, -16185079, lit);
        int sub = Anim.mix(-5526613, -11842741, lit);
        TabletSkin.round(g, x, ry, rowW, 45.0F, 11.0F, Anim.mix(Anim.mix(-15132391, -13619152, hv), -328966, lit));
        TabletSkin.round(g, x + 6, ry + 5, 45.0F, 35.0F, 8.0F, Anim.mix(-15658735, -13224394, lit));
        MunitionTypes type = MunitionTypes.byId(b.type());
        if (type.id.equals(b.type()) && TabletSkin.TYPES.contains(type)) {
            TabletSkin.thumbnail(g, type, x + 28.5F, ry + 22, 43.0F + hv * 4.0F, -328966);
        } else {
            TabletSkin.icon(g, "drone", x + 28.5F, ry + 22, 23.0F + hv * 2.0F, -2171170);
        }

        int tx = x + 61;
        int edge = x + rowW - 12;
        String d = distance(this.distanceTo(b));
        float room = edge - tx - Math.min(65.0F, TabletSkin.measure(d, 10.0F, false)) - 10.0F;
        TabletSkin.strong(g, name(b), tx, ry + 14, 11.0F, ink, room);
        TabletSkin.right(g, d, edge, ry + 14, 10.0F, ink, 65.0F);
        float step = (edge - tx) / 3.0F;
        symbol(g, tx + 5, ry + 31, 4.5F, b.own(), sub, false);
        TabletSkin.label(g, radarText(b.own() ? "friendly" : "other"), tx + 15, ry + 31, 9.0F, sub, step - 16.0F);

        for (int j = 1; j <= 2; j++) {
            float pos = tx + step * j;
            TabletSkin.icon(g, j == 1 ? "alt" : "waypoint", pos + 5.0F, ry + 31, 11.0F, sub);
            TabletSkin.label(g, this.metric(b, j), pos + 14.0F, ry + 31, 9.0F, sub, step - 14.0F);
        }
    }

    @Override
    protected void details(GuiGraphics g) {
        int x = this.rightX;
        int y = this.listBottom + 10;
        int end = x + this.sideW;
        TabletSkin.card(g, x, y, this.sideW, 104.0F, 14.0F, -15658735, -14079703);
        if (this.selected == null) {
            TabletSkin.icon(g, "focus", x + 22, y + 21, 15.0F, -5526613);
            TabletSkin.strong(g, tr("no_target", new Object[0]), x + 37, y + 21, 11.0F, -2171170, this.sideW - 52);
        } else {
            boolean manual = this.pinned >= 0;
            String badge = radarText(manual ? "pinned" : "nearest");
            float w = Math.min(100.0F, TabletSkin.measure(badge, 9.0F, false) + (manual ? 31 : 17));
            float bx = end - 13 - w;
            boolean hot = manual && this.ui.hit(bx, y + 10, w, 22.0F, radarText("unpin"), () -> this.focus(-1));
            TabletSkin.round(g, bx, y + 11, w, 20.0F, 10.0F, hot ? -13619152 : -14474461);
            TabletSkin.label(g, badge, bx + 9.0F, y + 21, 9.0F, -2171170, w - (manual ? 27 : 16));
            if (manual) {
                TabletSkin.icon(g, "close", bx + w - 11.0F, y + 21, 10.0F, -2171170);
            }

            String id = "#" + this.selected.id();
            float idW = Math.min(57.0F, TabletSkin.measure(id, 9.0F, false));
            float nameW = Math.min(TabletSkin.measure(name(this.selected), 12.0F, true), bx - x - 31.0F - idW);
            TabletSkin.strong(g, name(this.selected), x + 14, y + 21, 12.0F, -328966, nameW);
            TabletSkin.label(g, id, x + 21 + nameW, y + 21, 9.0F, -5526613, idW);
        }

        TabletSkin.rule(g, x + 14, y + 41, end - 14, -13619152);
        float t = Anim.out(Anim.since(this.key("focus")) / 0.23F);
        float cell = (this.sideW - 18) / 3.0F;

        for (int i = 0; i < 3; i++) {
            float lx = x + 14 + cell * i;
            TabletSkin.label(g, tr(METRICS[i], new Object[0]), lx, y + 59, 9.0F, -5526613, cell - 8.0F);
            if (this.selected == null) {
                TabletSkin.label(g, "—", lx, y + 81, 12.0F, -9671572, cell - 8.0F);
            } else {
                TabletSkin.strong(g, this.metric(this.selected, i), lx, y + 81 + 6.0F * (1.0F - t), 12.0F, TabletSkin.alpha(-328966, t), cell - 8.0F);
            }
        }
    }

    @Override
    protected void compactInfo(GuiGraphics g, int x, int y, int w) {
        if (this.selected != null) {
            symbol(g, x + 6, y, 5.5F, this.selected.own(), -328966, false);
            TabletSkin.strong(g, name(this.selected), x + 19, y, 10.0F, -328966, w - 163);
            TabletSkin.right(g, this.metric(this.selected, 0), x + w - 79, y, 10.0F, -2171170, 63.0F);
        } else {
            TabletSkin.label(g, this.contacts.isEmpty() ? this.emptyMessage() : tr("no_target", new Object[0]), x, y, 10.0F, -5526613, w - 90);
        }

        symbol(g, x + w - 60, y, 4.5F, false, -2171170, false);
        TabletSkin.label(g, Integer.toString(this.foreign), x + w - 51, y, 9.0F, -2171170, 20.0F);
        symbol(g, x + w - 24, y, 4.5F, true, -2171170, false);
        TabletSkin.label(g, Integer.toString(this.snapshot.size() - this.foreign), x + w - 15, y, 9.0F, -2171170, 19.0F);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode != 32 && keyCode != 257) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        } else {
            RadarClient.toggle(this.radar);
            return true;
        }
    }

    private static enum Filter {
        ALL,
        FOREIGN,
        OWN;
    }
}
