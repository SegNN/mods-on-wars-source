package com.irondrone.client;

import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.SamVehicle;
import com.irondrone.network.BukOrderPayload;
import com.irondrone.network.StrelaCommandPayload;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public class BukConsoleScreen extends RadarPanelScreen {
    private static final RadarPanelScreen.WindowState WINDOW = new RadarPanelScreen.WindowState();
    private static final int FOOT = 127;
    private static final float SWEEP_DEG_PER_SEC = 90.0F;
    private static final float AFTERGLOW = 2600.0F;
    private static final float LOCK = 0.24F;
    private static final String[] VALUES = new String[]{"range", "altitude", "speed", "bearing"};
    private final SamVehicle buk;
    private final List<BukClient.Contact> contacts = new ArrayList<>();
    private final CrtKit.Phosphor phosphor = new CrtKit.Phosphor();
    private int selected;
    private int ordered;
    private long pickedAt;
    private long bearingMs;
    private long sweepMs;
    private float shownBearing = Float.NaN;
    private float sweep;
    private BukClient.Contact hovered;

    public BukConsoleScreen(SamVehicle buk) {
        super(buk.getType().getDescription(), WINDOW, 33, 127);
        this.buk = buk;
        this.selected = this.ordered = buk.designated();
        if (this.selected >= 0) {
            Anim.mark(this.key("lock"));
        }
    }

    private static String nameOf(BukClient.Contact e) {
        return e.type().equals(MunitionTypes.ATACMS.id) ? "ATACMS" : e.entity().getDescription().getString();
    }

    private boolean inZone(BukClient.Contact e) {
        return this.horizontal(e) <= this.buk.engageRange();
    }

    private boolean goingUp() {
        SamVehicle.Stage s = this.buk.stage();
        return !this.buk.stowing() && (this.buk.called() || s == SamVehicle.Stage.UP || s == SamVehicle.Stage.RAISING);
    }

    private void toggleDeploy() {
        PacketDistributor.sendToServer(new StrelaCommandPayload(this.buk.getId(), (byte)4, (byte)(this.goingUp() ? 0 : 1)), new CustomPacketPayload[0]);
    }

    private boolean operating() {
        return this.buk.operator() == Minecraft.getInstance().player;
    }

    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && !this.buk.isRemoved() && !this.buk.isWreck() && this.buk.atConsole(mc.player)) {
            int now = this.buk.designated();
            if (now != this.ordered) {
                this.ordered = now;
                if (now != this.selected && System.currentTimeMillis() - this.pickedAt > 1000L) {
                    this.selected = now;
                    if (now >= 0) {
                        Anim.mark(this.key("lock"));
                    }
                }
            }

            List<BukClient.Contact> told = BukClient.contacts(this.buk.getId());
            this.contacts.clear();
            if (told != null) {
                this.contacts.addAll(told);
                this.sortContacts();
                if (this.selected >= 0 && this.contacts.stream().noneMatch(m -> m.id() == this.selected)) {
                    this.select(-1);
                }
            }
        } else {
            this.onClose();
        }
    }

    private double horizontal(BukClient.Contact e) {
        double dx = e.x() - this.buk.getX();
        double dz = e.z() - this.buk.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private float azimuth(BukClient.Contact e) {
        return (float)Mth.positiveModulo(Math.toDegrees(Math.atan2(e.x() - this.buk.getX(), -(e.z() - this.buk.getZ()))), 360.0);
    }

    private BukClient.Contact selectedContact() {
        for (BukClient.Contact m : this.contacts) {
            if (m.id() == this.selected) {
                return m;
            }
        }

        return null;
    }

    private void sortContacts() {
        Comparator<BukClient.Contact> order = Comparator.comparingDouble(this::horizontal);
        this.contacts.sort(this.farFirst ? order.reversed() : order);
    }

    private void flipOrder() {
        this.farFirst = !this.farFirst;
        this.sortContacts();
        this.targetScroll = 0.0F;
        if (this.selected >= 0) {
            this.reveal(this.selected);
        }
    }

    private boolean armed() {
        return this.operating() && this.selected >= 0 && this.buk.ammo() > 0 && !this.buk.reloading() && this.buk.stage() == SamVehicle.Stage.UP;
    }

    private boolean canLaunch() {
        return this.armed() && this.buk.locked() && this.buk.targetId() == this.selected;
    }

    private void select(int id) {
        this.pickedAt = System.currentTimeMillis();
        if (id >= 0 && id != this.selected) {
            Anim.mark(this.key("lock"));
            this.reveal(id);

            for (BukClient.Contact e : this.contacts) {
                if (e.id() == id) {
                    float fit = (float)(this.buk.searchRange() / Math.max(1.0, this.horizontal(e)));
                    this.zoomTo = Math.max(1.0F, Math.min(this.zoomTo, fit * 0.92F));
                    break;
                }
            }
        }

        this.selected = id;
        if (this.operating()) {
            PacketDistributor.sendToServer(new BukOrderPayload(this.buk.getId(), id, false), new CustomPacketPayload[0]);
        }
    }

    private void launch() {
        if (this.canLaunch()) {
            PacketDistributor.sendToServer(new BukOrderPayload(this.buk.getId(), this.selected, true), new CustomPacketPayload[0]);
            Anim.mark(this.key("launch"));
        }
    }

    private void reveal(int id) {
        for (int i = 0; i < this.contacts.size(); i++) {
            if (this.contacts.get(i).id() == id) {
                this.revealRow(i);
                return;
            }
        }
    }

    @Override
    protected void prepare(float partialTick) {
        this.hovered = this.hoverTarget();
    }

    @Override
    protected void compactInfo(GuiGraphics g, int x, int y, int w) {
        this.ammo(g, x, y, w, true);
    }

    private String state() {
        if (this.buk.stowing()) {
            return tr("folding", new Object[0]);
        } else {
            return tr(switch (this.buk.stage()) {
                case UP -> "ready";
                case DOWN -> this.buk.called() ? "deploying" : "stowed";
                case RAISING -> "deploying";
                default -> "folding";
            }, new Object[0]);
        }
    }

    @Override
    protected void header(GuiGraphics g) {
        boolean busy = this.buk.stowing() || this.buk.stage() != SamVehicle.Stage.UP && this.goingUp();
        this.drawHeader(g, "sam", this.state(), busy, this.goingUp(), tr(this.goingUp() ? "fold" : "deploy", new Object[0]), 113, this::toggleDeploy);
    }

    private float range() {
        return (float)this.buk.searchRange() / this.zoom;
    }

    private float xOf(BukClient.Contact e) {
        return this.scopeX + (float)(e.x() - this.buk.getX()) * this.scopeR / this.range();
    }

    private float yOf(BukClient.Contact e) {
        return this.scopeY + (float)(e.z() - this.buk.getZ()) * this.scopeR / this.range();
    }

    private BukClient.Contact hoverTarget() {
        if (this.inView(this.ui.mx, this.ui.my)) {
            return this.contactAt(this.ui.mx, this.ui.my);
        } else if (!this.onList(this.ui.mx, this.ui.my)) {
            return null;
        } else {
            float row = this.ui.my - this.listTop + this.scroll;
            int i = (int)(row / 49.0F);
            return i < this.contacts.size() && row % 49.0F < 45.0F ? this.contacts.get(i) : null;
        }
    }

    private BukClient.Contact contactAt(double x, double y) {
        double best = 81.0;
        BukClient.Contact target = null;

        for (BukClient.Contact e : this.contacts) {
            if (!(this.horizontal(e) > this.range())) {
                double dx = this.xOf(e) - x;
                double dy = this.yOf(e) - y;
                double d = dx * dx + dy * dy;
                if (d <= best) {
                    best = d;
                    target = e;
                }
            }
        }

        return target;
    }

    private float bearing() {
        long now = Util.getMillis();
        float target = this.buk.bearing() + 180.0F;
        if (Float.isNaN(this.shownBearing)) {
            this.shownBearing = 0.0F;
            this.bearingMs = now;
        }

        float dt = Math.min(0.1F, (float)(now - this.bearingMs) / 1000.0F);
        this.bearingMs = now;
        this.shownBearing = this.shownBearing + Mth.wrapDegrees(target - this.shownBearing) * (1.0F - (float)Math.exp(-dt * 9.0F));
        return this.shownBearing;
    }

    private float sweepRun(boolean up) {
        long now = Util.getMillis();
        float rate = Anim.toward(this.key("sweepRate"), up ? 90.0F : 0.0F, 3.5F);
        float dt = this.sweepMs == 0L ? 0.0F : Math.min(0.1F, (float)(now - this.sweepMs) / 1000.0F);
        this.sweepMs = now;
        this.sweep = (this.sweep + rate * dt) % 360.0F;
        return rate / 90.0F;
    }

    @Override
    protected void scope(GuiGraphics g, float age) {
        float span = this.range();
        float scale = this.scopeR / span;
        float axis = this.bearing();
        float run = this.sweepRun(this.buk.stage() == SamVehicle.Stage.UP && !this.buk.stowing());
        float enter = Anim.out(age / 0.3F);
        TabletSkin.card(g, this.left, this.top, this.wide, this.tall, 15.0F, -15987700, -14079703);
        this.clip(g, this.left + 2, this.top + 2, this.left + this.wide - 2, this.top + this.tall - 2);
        this.polar(g, this.sweep, 1, run, enter);
        if (this.buk.engageRange() < span - 1.0F) {
            circle(g, this.scopeX, this.scopeY, (float)(this.buk.engageRange() * scale), 0.85F, -1895825409);
        }

        TabletSkin.disc(g, this.scopeX, this.scopeY, 9.5F, -16185079);
        TabletSkin.ring(g, this.scopeX, this.scopeY, 9.5F, 0.8F, -1996488705);
        arrow(g, this.scopeX, this.scopeY, axis, 5.0F, -328966, true);
        this.phosphor.begin(this.sweep);
        BukClient.Contact chosen = this.selectedContact();

        for (BukClient.Contact e : this.contacts) {
            this.phosphor.see(e.id(), this.azimuth(e), e.x(), e.y(), e.z());
            if (e != chosen && e != this.hovered && this.horizontal(e) <= span) {
                this.blip(g, e, false, enter);
            }
        }

        this.phosphor.forget(8000L);
        if (this.hovered != null && this.hovered != chosen && this.horizontal(this.hovered) <= span) {
            this.blip(g, this.hovered, false, enter);
        }

        if (chosen != null) {
            if (this.horizontal(chosen) <= span) {
                this.blip(g, chosen, true, enter);
            } else {
                float a = this.azimuth(chosen) * (float) (Math.PI / 180.0);
                float x = this.scopeX + Mth.sin(a) * (this.scopeR - 6.0F);
                float y = this.scopeY - Mth.cos(a) * (this.scopeR - 6.0F);
                arrow(g, x, y, this.azimuth(chosen), 6.0F, -328966, true);
                this.ui.hit(x - 9.0F, y - 9.0F, 18.0F, 18.0F, tr("reset", new Object[0]), () -> this.zoomTo = 1.0F);
            }
        }

        unclip(g);
        this.scopeTools(g, span);
    }

    private void blip(GuiGraphics g, BukClient.Contact e, boolean picked, float enter) {
        float x = this.xOf(e);
        float y = this.yOf(e);
        boolean focus = picked || this.hovered == e;
        float f = Anim.toward(this.key("focus", e.id()), focus ? 1.0F : 0.0F, 19.0F);
        int ink = focus ? -328966 : TabletSkin.alpha(-328966, 0.78F + this.phosphor.glow(e.id(), 2600.0F) * 0.22F);
        Vec3 v = e.motion();
        float angle = v.horizontalDistanceSqr() < 1.0E-4 ? e.yaw() + 180.0F : (float)Math.toDegrees(Math.atan2(v.x, -v.z));
        float size = (0.78F + 0.22F * enter) * (1.0F + 0.11F * f);
        arrow(g, x, y, angle, 6.5F * size, ink, picked);
        if (f > 0.02F) {
            float r = 11.0F + (1.0F - f) * 4.0F;
            if (picked) {
                r += 6.0F * (1.0F - Anim.out(Anim.since(this.key("lock")) / 0.24F));
            }

            TabletSkin.ring(g, x, y, r, 1.0F, TabletSkin.alpha(-328966, f));
        }
    }

    @Override
    protected void contactList(GuiGraphics g) {
        this.listHeader(g, tr("targets", new Object[0]), this.contacts.size(), this::flipOrder);
        this.rows(g, this.contacts.size(), tr("none", new Object[0]));
    }

    @Override
    protected void contactRow(GuiGraphics g, int i, int x, int ry, int rowW) {
        BukClient.Contact e = this.contacts.get(i);
        boolean picked = e.id() == this.selected;
        boolean hot = this.ui.hit(x, ry, rowW, 45.0F, "", () -> this.select(e.id() == this.selected ? -1 : e.id()));
        float hv = Anim.toward(this.key("rowHot", e.id()), !hot && this.hovered != e ? 0.0F : 1.0F, 18.0F);
        float lit = Anim.toward(this.key("row", e.id()), picked ? 1.0F : 0.0F, 20.0F);
        int ink = Anim.mix(-328966, -16185079, lit);
        int secondary = Anim.mix(-5526613, -11842741, lit);
        TabletSkin.round(g, x, ry, rowW, 45.0F, 11.0F, Anim.mix(Anim.mix(-15132391, -13619152, hv), -328966, lit));
        TabletSkin.round(g, x + 6, ry + 5, 45.0F, 35.0F, 8.0F, Anim.mix(-15658735, -13224394, lit));
        MunitionTypes type = MunitionTypes.byId(e.type());
        if (type.id.equals(e.type()) && TabletSkin.TYPES.contains(type)) {
            TabletSkin.thumbnail(g, type, x + 28.5F, ry + 22, 42.0F + hv * 4.0F, -328966);
        } else {
            TabletSkin.icon(g, "drone", x + 28.5F, ry + 22, 20.0F, -328966);
        }

        int tx = x + 60;
        int edge = x + rowW - 12;
        String range = distance(this.horizontal(e));
        float rangeW = Math.min(64.0F, TabletSkin.measure(range, 10.0F, false));
        float room = edge - tx - rangeW - 18.0F;
        TabletSkin.strong(g, nameOf(e), tx, ry + 14, 11.0F, ink, room);
        if (this.inZone(e)) {
            TabletSkin.disc(g, edge - rangeW - 8.0F, ry + 14, 2.0F, ink);
        } else {
            TabletSkin.ring(g, edge - rangeW - 8.0F, ry + 14, 2.0F, 0.8F, secondary);
        }

        TabletSkin.right(g, range, edge, ry + 14, 10.0F, ink, 64.0F);
        float step = (edge - tx) / 3.0F;

        for (int j = 1; j <= 3; j++) {
            float start = tx + (j - 1) * step;
            TabletSkin.icon(g, j == 1 ? "alt" : (j == 2 ? "play" : "waypoint"), start + 5.0F, ry + 31, 10.0F, secondary);
            TabletSkin.label(g, this.metric(e, j), start + 14.0F, ry + 31, 8.5F, secondary, step - 15.0F);
        }
    }

    private String metric(BukClient.Contact e, int i) {
        return switch (i) {
            case 0 -> tr("metres", new Object[]{Math.round(Math.sqrt(this.buk.distanceToSqr(e.x(), e.y(), e.z())))});
            case 1 -> tr("metres", new Object[]{Math.round(Math.max(0.0, e.y() - this.buk.getY()))});
            case 2 -> tr("mps", new Object[]{Math.round(e.motion().length() * 20.0)});
            default -> String.format(Locale.ROOT, "%03d°", Math.round(this.azimuth(e)) % 360);
        };
    }

    @Override
    protected void details(GuiGraphics g) {
        int x = this.rightX;
        int y = this.listBottom + 10;
        int end = x + this.sideW;
        BukClient.Contact e = this.selectedContact();
        TabletSkin.card(g, x, y, this.sideW, 127.0F, 14.0F, -15658735, -14079703);
        if (e == null) {
            TabletSkin.icon(g, "cross", x + 22, y + 23, 18.0F, -5526613);
            TabletSkin.strong(g, tr("no_target", new Object[0]), x + 38, y + 23, 11.0F, -2171170, this.sideW - 50);
            TabletSkin.label(g, tr(this.contacts.isEmpty() ? "idle" : "pick", new Object[0]), x + 14, y + 51, 9.0F, -5526613, this.sideW - 28);
        } else {
            float t = Anim.out(Anim.since(this.key("lock")) / 0.24F);
            boolean in = this.inZone(e);
            String zone = tr(in ? "in_zone" : "out_zone", new Object[0]);
            float w = Math.min(91.0F, TabletSkin.measure(zone, 8.5F, false) + 15.0F);
            TabletSkin.round(g, end - 13 - w, y + 10, w, 17.0F, 9.0F, in ? -2171170 : -14474461);
            TabletSkin.text(g, zone, end - 13 - w / 2.0F, y + 18.5F, 8.5F, in ? -16185079 : -5526613, 0.5F, w - 7.0F, false);
            String id = "#" + e.id();
            float idW = Math.min(62.0F, TabletSkin.measure(id, 9.0F, false));
            float tw = Math.min(TabletSkin.measure(nameOf(e), 12.0F, true), this.sideW - 42 - w - idW);
            TabletSkin.strong(g, nameOf(e), x + 14, y + 19, 12.0F, -328966, tw);
            TabletSkin.label(g, id, x + 21 + tw, y + 19, 9.0F, -5526613, idW);
            float cell = (this.sideW - 20) / 4.0F;

            for (int i = 0; i < 4; i++) {
                float lx = x + 13 + cell * i;
                TabletSkin.label(g, tr(VALUES[i], new Object[0]), lx, y + 42, 8.5F, -5526613, cell - 4.0F);
                TabletSkin.strong(g, this.metric(e, i), lx, y + 59 + 4.0F * (1.0F - t), 10.0F, TabletSkin.alpha(-328966, t), cell - 5.0F);
            }
        }

        TabletSkin.rule(g, x + 12, y + 75, end - 12, -13619152);
        int buttonW = Math.min(123, this.sideW * 43 / 100);
        this.ammo(g, x + 13, y + 100, this.sideW - buttonW - 37, false);
        this.launchButton(g, end - buttonW - 10, y + 84, buttonW);
    }

    private void ammo(GuiGraphics g, int x, int y, int w, boolean strip) {
        int n = Math.max(1, this.buk.maxAmmo());
        String total = this.buk.ammo() + " / " + n;
        String stock = tr("reserve", new Object[0]) + " " + this.buk.reserve();
        if (strip) {
            TabletSkin.icon(g, "ammo", x + 7, y, 14.0F, -2171170);
            TabletSkin.strong(g, total, x + 20, y, 10.0F, -328966, 58.0F);
            TabletSkin.right(g, stock, x + w, y, 10.0F, -5526613, 90.0F);
            x += 77;
            w -= 172;
        } else {
            TabletSkin.icon(g, "ammo", x + 6, y - 7, 12.0F, -2171170);
            TabletSkin.strong(g, total, x + 16, y - 7, 9.0F, -328966, w * 0.5F - 16.0F);
            TabletSkin.right(g, stock, x + w, y - 7, 9.0F, -5526613, w * 0.5F);
            y += 8;
        }

        float step = (w + 2.0F) / n;

        for (int i = 0; i < n; i++) {
            float t = Anim.toward(this.key("ammo", i), i < this.buk.ammo() ? 1.0F : 0.0F, 10.0F);
            if (this.buk.reloading() && i == this.buk.ammo()) {
                t = Anim.pulse(1.1F, 0.18F);
            }

            TabletSkin.round(g, x + i * step, y - 2.5F, Math.max(1.1F, step - 2.0F), 5.0F, 2.0F, Anim.mix(-13290187, -328966, t));
        }
    }

    private void launchButton(GuiGraphics g, int x, int y, int w) {
        boolean active = this.canLaunch();
        String hint = this.operating() ? "" : tr("operator_key", new Object[]{SeatKeys.row(Boarding.KEY, Component.empty()).key()});
        boolean over = this.ui.hit(x, y, w, 33.0F, hint, active ? this::launch : null);
        float armed = Anim.toward(this.key("armed"), active ? 1.0F : 0.0F, 16.0F);
        float hv = Anim.toward(this.key("launchHover"), over && active ? 1.0F : 0.0F, 19.0F);
        float pulse = Anim.out(Anim.since(this.key("launch")) / 0.28F);
        int ink = Anim.mix(-9671572, -16185079, armed * pulse);
        TabletSkin.round(g, x, y, w, 33.0F, 11.0F, Anim.mix(-14474461, Anim.mix(-328966, -2171170, hv), armed * pulse));
        BukClient.Contact picked = this.armed() && !active ? this.selectedContact() : null;
        String action = this.buk.reloading()
            ? tr("reloading", new Object[0])
            : (
                picked == null
                    ? tr("launch", new Object[0])
                    : (
                        !this.inZone(picked)
                            ? tr("out_zone", new Object[0])
                            : tr("locking", new Object[]{Math.round((this.buk.targetId() == this.selected ? this.buk.lockProgress() : 0.0F) * 100.0F)})
                    )
            );
        String shortcut = this.operating() ? tr("space", new Object[0]) : hint;
        if (this.operating() && !this.buk.reloading() && picked == null) {
            float cap = Math.min(w * 0.49F, TabletSkin.measure(shortcut, 8.5F, false) + 10.0F);
            float room = w - cap - 13.0F;
            boolean glyph = TabletSkin.measure(action, 11.0F, true) + 20.0F < room;
            if (glyph) {
                TabletSkin.icon(g, "launch", x + 14, y + 16.5F, 14.0F * this.ui.bounce(x, y, w, 33.0F), ink);
            }

            TabletSkin.center(g, action, x + 4 + room / 2.0F + (glyph ? 10 : 0), y + 16.5F, 11.0F, ink, room - (glyph ? 19 : 0));
            TabletSkin.round(g, x + w - cap - 7.0F, y + 8, cap, 17.0F, 5.0F, Anim.mix(-13619152, -2236963, armed * pulse));
            TabletSkin.text(g, shortcut, x + w - 7 - cap / 2.0F, y + 16.5F, 8.5F, ink, 0.5F, cap - 5.0F, false);
        } else {
            TabletSkin.center(g, this.operating() ? action : shortcut, x + w * 0.5F, y + 16.5F, 9.0F, ink, w - 10);
        }
    }

    @Override
    protected void clickScope(double x, double y) {
        BukClient.Contact hit = this.contactAt(x, y);
        if (hit != null) {
            this.select(hit.id() == this.selected ? -1 : hit.id());
        }
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode != 32) {
            if (!this.operating() && Boarding.KEY.matches(keyCode, scanCode)) {
                PacketDistributor.sendToServer(new StrelaCommandPayload(this.buk.getId(), (byte)8, (byte)0), new CustomPacketPayload[0]);
                return true;
            } else {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        } else {
            if (!this.canLaunch() && !this.goingUp()) {
                this.toggleDeploy();
            } else {
                this.launch();
            }

            return true;
        }
    }

    public void pick(int index) {
        if (index >= 0 && index < this.contacts.size()) {
            this.select(this.contacts.get(index).id());
        }
    }
}
