package com.irondrone.client;

import com.irondrone.client.map.TabletMapView;
import com.irondrone.entity.Artillery;
import com.irondrone.network.FireMissionPayload;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public class FirePanelScreen extends MapConsoleScreen {
    private static final String T = "screen.irondrone.fire_panel.";
    private static final int PIPS = 12;
    private static final ArrayDeque<double[]> FALLS = new ArrayDeque<>();
    private static final long FALLS_SHOWN = 120000L;
    private static final Map<Integer, BlockPos> TARGET = new HashMap<>();
    private static final Map<Integer, Integer> SALVO = new HashMap<>();
    private static final Map<Integer, Boolean> ZONE = new HashMap<>();
    private static final Map<Integer, Integer> AREA = new HashMap<>();
    private static final ConsoleWindows.Win WIN = new ConsoleWindows.Win("fire", 262.0F, 226.0F, 190.0F);
    private final Entity vehicle;
    private final Artillery gun;
    private final Object ping = new Object();

    private FirePanelScreen(Entity vehicle) {
        super(Component.translatable("screen.irondrone.fire_panel." + ((Artillery)vehicle).panelName() + ".title"), WIN, vehicle.blockPosition());
        this.vehicle = vehicle;
        this.gun = (Artillery)vehicle;
        this.map.hideOwn();
    }

    @Nullable
    private BlockPos target() {
        return TARGET.get(this.vehicle.getId());
    }

    @Override
    protected void tap(BlockPos pos) {
        TARGET.put(this.vehicle.getId(), pos);
        Anim.mark(this.ping);
    }

    @Override
    protected void altTap(double x, double y) {
        BlockPos t = this.target();
        if (t != null && Math.hypot(this.map.screenX(t.getX() + 0.5) - x, this.map.screenY(t.getZ() + 0.5) - y) < 14.0) {
            TARGET.remove(this.vehicle.getId());
        }
    }

    private boolean zone() {
        return ZONE.getOrDefault(this.vehicle.getId(), false);
    }

    private int zoneStep() {
        return Mth.clamp(AREA.getOrDefault(this.vehicle.getId(), 3), 0, Artillery.AREAS.length - 1);
    }

    private int area() {
        return this.zone() ? Artillery.AREAS[this.zoneStep()] : 0;
    }

    public static Component areaName(int step) {
        return Component.translatable("screen.irondrone.fire_panel.metres", new Object[]{Artillery.AREAS[Mth.clamp(step, 0, Artillery.AREAS.length - 1)]});
    }

    private static String tr(String key, Object... args) {
        return word("screen.irondrone.fire_panel." + key, args);
    }

    private String own(String key, Object... args) {
        return tr(this.gun.panelName() + "." + key, args);
    }

    private int salvoMost() {
        return Math.max(1, Math.min(this.gun.maxSalvo(), this.gun.rounds()));
    }

    private int salvo() {
        return Mth.clamp(SALVO.getOrDefault(this.vehicle.getId(), this.gun.maxSalvo()), 1, this.salvoMost());
    }

    private double far(BlockPos t) {
        return Math.hypot(t.getX() + 0.5 - this.vehicle.getX(), t.getZ() + 0.5 - this.vehicle.getZ());
    }

    private boolean inReach(BlockPos t) {
        double d = this.far(t);
        return d >= this.gun.minRange() && d <= this.gun.maxRange();
    }

    private boolean ready() {
        BlockPos t = this.target();
        return t != null && this.inReach(t) && this.gun.rounds() > 0 && !this.gun.loading();
    }

    private void fire() {
        if (this.ready()) {
            PacketDistributor.sendToServer(
                new FireMissionPayload(this.vehicle.getId(), Optional.of(this.target()), this.salvo(), this.area()), new CustomPacketPayload[0]
            );
            this.onClose();
        }
    }

    private void standDown() {
        PacketDistributor.sendToServer(new FireMissionPayload(this.vehicle.getId(), Optional.empty(), 0, 0), new CustomPacketPayload[0]);
    }

    public void tick() {
        if (this.minecraft.player == null || this.minecraft.player.getVehicle() != this.vehicle || this.gun.isWreck()) {
            this.onClose();
        }
    }

    static void forget() {
        TARGET.clear();
        SALVO.clear();
        ZONE.clear();
        AREA.clear();
        FALLS.clear();
    }

    static void fallMark(double x, double z) {
        FALLS.addLast(new double[]{x, z, System.currentTimeMillis()});

        while (FALLS.size() > 400) {
            FALLS.removeFirst();
        }
    }

    private static void patch(GuiGraphics g, float cx, float cy, float ux, float uy, float along, float across, int fill, int rim) {
        int n = Mth.clamp(Math.round(Math.max(along, across) * 0.8F) + 16, 24, 96);
        float lastX = 0.0F;
        float lastY = 0.0F;

        for (int i = 0; i <= n; i++) {
            float a = i * (float) (Math.PI * 2) / n;
            float f = Mth.cos(a) * along;
            float s = Mth.sin(a) * across;
            float x = cx + ux * f - uy * s;
            float y = cy + uy * f + ux * s;
            if (i > 0) {
                Geom.quad(g, cx, cy, lastX, lastY, x, y, x, y, fill, fill, fill, fill);
                TabletSkin.line(g, lastX, lastY, x, y, 0.9F, rim);
            }

            lastX = x;
            lastY = y;
        }
    }

    @Override
    protected void overlay(GuiGraphics g, TabletMapView view) {
        float s = (float)TabletMapView.scale();
        float cx = (float)view.screenX(this.vehicle.getX());
        float cy = (float)view.screenY(this.vehicle.getZ());
        this.arc(g, cx, cy, (float)this.gun.maxRange() * s, 3.2F, 3.9F, 0.9F, -1711276033);
        if (this.gun.minRange() > 0.0) {
            this.arc(g, cx, cy, (float)this.gun.minRange() * s, 1.0F, 4.0F, 0.9F, 1895825407);
        }

        long now = System.currentTimeMillis();

        for (double[] f : FALLS) {
            float age = (float)(now - (long)f[2]) / 120000.0F;
            float x = (float)view.screenX(f[0]);
            float y = (float)view.screenY(f[1]);
            if (!(age >= 1.0F) && !(x < -6.0F) && !(x > this.w + 6) && !(y < -6.0F) && !(y > this.h + 6)) {
                int ink = TabletSkin.alpha(-328966, 1.0F - age * age);
                TabletSkin.line(g, x - 2.5F, y - 2.5F, x + 2.5F, y + 2.5F, 1.0F, ink);
                TabletSkin.line(g, x - 2.5F, y + 2.5F, x + 2.5F, y - 2.5F, 1.0F, ink);
            }
        }

        BlockPos t = this.target();
        if (t != null) {
            float tx = (float)view.screenX(t.getX() + 0.5);
            float ty = (float)view.screenY(t.getZ() + 0.5);
            float len = Mth.sqrt(Mth.square(tx - cx) + Mth.square(ty - cy));
            float ux = len < 0.001F ? 0.0F : (tx - cx) / len;
            float uy = len < 0.001F ? 1.0F : (ty - cy) / len;
            boolean reach = this.inReach(t);
            double range = this.far(t);
            double[] spread = this.gun.spread(range);
            float along = Math.max(9.0F, (float)spread[0] * s);
            float across = Math.max(5.0F, (float)spread[1] * s);
            if (len > 16.0F + along) {
                dashed(g, cx + ux * 16.0F, cy + uy * 16.0F, tx - ux * along, ty - uy * along, 2.0F, 3.2F, 0.8F, reach ? -855638017 : 1895825407);
            }

            if (this.zone()) {
                float r = this.area() * s;
                patch(g, tx, ty, 1.0F, 0.0F, r, r, 452984831, 0);
                this.arc(g, tx, ty, r, 2.0F, 2.6F, 0.9F, -855638017);
            }

            patch(g, tx, ty, ux, uy, along, across, 754974719, reach ? -419430401 : -2130706433);
            float set = Anim.since(this.ping) / 0.55F;
            if (set < 1.0F) {
                TabletSkin.ring(g, tx, ty, 9.0F + Anim.out(set) * 22.0F, 1.1F, TabletSkin.alpha(-328966, 1.0F - set));
            }

            TabletSkin.disc(g, tx, ty, 8.0F, -804582645);
            TabletSkin.icon(g, "cross", tx, ty, 12.0F, reach ? -328966 : -5526613);
            tag(g, tx + 13.0F, ty, reach ? tr("metres", Math.round(range)) : tr("out_of_reach", Math.round(range)), reach ? -328966 : -2368549);
        }
    }

    @Override
    protected void overMap(GuiGraphics g, float partialTick) {
        Vec3 pos = this.vehicle.getPosition(partialTick);
        float cx = (float)this.map.screenX(pos.x);
        float cy = (float)this.map.screenY(pos.z);
        TabletSkin.disc(g, cx, cy, 17.5F, 872415231);
        TabletSkin.disc(g, cx, cy, 13.0F, -328966);
        TabletSkin.icon(g, this.sym(), cx, cy, 13.7F, -16185079);
    }

    @Override
    protected String sym() {
        return this.gun.stanceKey().startsWith("gun") ? "gun" : "launch";
    }

    @Override
    protected String aside() {
        return tr("stance." + this.gun.stanceKey());
    }

    @Override
    protected int asideDot() {
        String stance = this.gun.stanceKey();
        return stance.endsWith("ing") ? TabletSkin.alpha(-328966, Anim.pulse(1.2F, 0.25F)) : (stance.endsWith("deployed") ? -328966 : -9671572);
    }

    @Override
    protected double[] home() {
        return new double[]{this.vehicle.getX(), this.vehicle.getZ()};
    }

    @Nullable
    @Override
    protected double[] focus() {
        BlockPos t = this.target();
        return t == null ? null : new double[]{t.getX() + 0.5, t.getZ() + 0.5};
    }

    @Override
    protected void fit() {
        this.frame(this.vehicle.getX(), this.vehicle.getZ(), this.gun.maxRange());
    }

    @Override
    protected String[] toolTips() {
        return new String[]{tr("tool.gun"), tr("tool.target"), tr("tool.fit")};
    }

    @Override
    protected String cursorNote(BlockPos at) {
        return tr("metres", Math.round(this.far(at)));
    }

    @Override
    protected boolean cursorGood(BlockPos at) {
        return this.inReach(at);
    }

    @Override
    protected String tip() {
        return this.target() == null ? tr("no_target_hint") : "";
    }

    @Override
    protected String panelTitle() {
        return tr("panel");
    }

    @Override
    protected String state() {
        BlockPos t = this.target();
        return this.gun.loading()
            ? tr("loading")
            : (this.gun.rounds() <= 0 ? this.own("empty") : (t == null ? tr("no_target") : (!this.inReach(t) ? tr("tag.out") : tr("tag.ready"))));
    }

    @Override
    protected boolean good() {
        return this.ready();
    }

    @Override
    protected void foot(GuiGraphics g, float x, float y, float wide) {
        float bw = Math.round((wide - 5.0F) * 0.62F);
        this.ui.button(g, x, y, bw, 30.0F, "launch", tr("fire"), true, this.ready() ? this::fire : null);
        this.ghost(g, x + bw + 5.0F, y, wide - bw - 5.0F, 30.0F, tr("stand_down"), this::standDown);
    }

    private void slots(MapConsoleScreen.Body b) {
        GuiGraphics g = b.g;
        int cap = this.gun.capacity();
        int cols = Math.max(1, this.gun.slotColumns());
        int lines = Math.max(1, (cap + cols - 1) / cols);
        float tall = 52.0F;
        TabletSkin.round(g, b.x, b.y, b.wide, tall, 7.0F, -15461356);
        boolean few = cap <= 12;
        float ch = (tall - 14.0F) / lines;
        float cw = Math.min((b.wide - 20.0F) / cols, few ? Math.max(ch, 22.0F) : 12.0F);
        float left = b.x + (b.wide - cw * cols) / 2.0F;
        float top = b.y + 7.0F;

        for (int slot = 0; slot < cap; slot++) {
            float cx = left + cw * (slot % cols + 0.5F);
            float cy = top + ch * (slot / cols + 0.5F);
            boolean full = this.gun.loaded(slot);
            if (few) {
                float r = Math.min(cw, ch) * 0.36F;
                TabletSkin.ring(g, cx, cy, r, 1.1F, full ? -328966 : -12961222);
                if (full) {
                    TabletSkin.disc(g, cx, cy, r * 0.5F, -328966);
                }
            } else {
                float sw = Math.max(2.0F, cw * 0.5F);
                float sh = Math.max(3.0F, ch * 0.72F);
                TabletSkin.round(g, cx - sw / 2.0F, cy - sh / 2.0F, sw, sh, Math.min(sw, sh) / 2.0F, full ? -328966 : -13750738);
            }
        }

        b.y += tall;
    }

    private void pips(MapConsoleScreen.Body b, int salvo) {
        int n = Math.max(1, Math.min(12, this.gun.maxSalvo()));
        int rounds = this.gun.rounds();
        float gap = 3.0F;
        float pw = (b.wide - (n - 1) * gap) / n;

        for (int i = 0; i < n; i++) {
            TabletSkin.round(b.g, b.x + i * (pw + gap), b.y, pw, 4.0F, 2.0F, i < salvo && i < rounds ? -328966 : (i < rounds ? -11908534 : -14803426));
        }

        b.y += 4.0F;
    }

    private void aimed(MapConsoleScreen.Body b, @Nullable BlockPos t) {
        float th = 33.0F;
        TabletSkin.round(b.g, b.x, b.y, b.wide, th, 7.0F, -15461356);
        TabletSkin.label(b.g, tr("coords_label"), b.x + 8.0F, b.y + 10.5F, 7.8F, -5526613, b.wide - 40.0F);
        if (t == null) {
            TabletSkin.label(b.g, tr("no_target"), b.x + 8.0F, b.y + 22.5F, 9.8F, -5526613, b.wide - 16.0F);
        } else {
            TabletSkin.strong(b.g, tr("coords", t.getX(), t.getZ()), b.x + 8.0F, b.y + 22.5F, 9.8F, -328966, b.wide - 40.0F);
            this.ui.small(b.g, b.x + b.wide - 17.0F, b.y + th / 2.0F, 22.0F, "trash", tr("clear"), false, () -> TARGET.remove(this.vehicle.getId()));
        }

        b.y += th;
    }

    @Override
    protected void rows(MapConsoleScreen.Body b) {
        int id = this.vehicle.getId();
        String ammo = this.gun.ammoKey();
        boolean loading = this.gun.loading();
        b.y += 2.0F;
        b.head(this.own("block_load"), tr("count", this.gun.rounds(), this.gun.capacity()), false);
        b.y += 7.0F;
        b.name(loading ? tr("loading") : (ammo == null ? this.own("empty") : this.own("ammo_long." + ammo)), !loading && ammo != null ? -328966 : -5526613);
        b.y += 7.0F;
        this.slots(b);
        b.y += 10.0F;
        int salvo = this.salvo();
        int most = this.salvoMost();
        b.step(
            this.own("salvo"), Integer.toString(salvo), salvo > 1 ? () -> SALVO.put(id, salvo - 1) : null, salvo < most ? () -> SALVO.put(id, salvo + 1) : null
        );
        b.y += 6.0F;
        this.pips(b, salvo);
        b.y += 9.0F;
        b.choice("mode", new String[]{tr("mode.ranging"), tr("mode.zone")}, this.zone() ? 1 : 0, i -> ZONE.put(id, i == 1));
        b.y += 7.0F;
        if (this.zone()) {
            int step = this.zoneStep();
            b.step(
                tr("zone"),
                areaName(step).getString(),
                step > 0 ? () -> AREA.put(id, step - 1) : null,
                step < Artillery.AREAS.length - 1 ? () -> AREA.put(id, step + 1) : null
            );
        } else {
            b.y += 3.0F;
            b.note(tr("ranging_hint", 40), 17.0F);
        }

        b.y += 9.0F;
        b.sep();
        b.y += 10.0F;
        BlockPos t = this.target();
        boolean reach = t != null && this.inReach(t);
        b.head(tr("block.target"), tr(t == null ? "tag.none" : (reach ? "tag.in" : "tag.out")), reach);
        b.y += 7.0F;
        this.aimed(b, t);
        b.y += 5.0F;
        String none = "—";
        if (t == null) {
            b.tiles(new String[]{tr("range"), none}, new String[]{tr("flight_label"), none}, new String[]{tr("spread_label"), none});
        } else {
            double range = this.far(t);
            double[] spread = this.gun.spread(range);
            String size = spread[0] == spread[1]
                ? tr("metres", Math.round(spread[0]))
                : tr("spread_size", Math.round(2.0 * spread[0]), Math.round(2.0 * spread[1]));
            b.tiles(
                new String[]{tr("range"), tr("metres", Math.round(range))},
                new String[]{tr("flight_label"), tr("seconds", Math.round(this.gun.flightSeconds(range)))},
                new String[]{tr("spread_label"), size}
            );
        }

        b.y += 9.0F;
        b.note(tr("hint"), 0.0F);
    }

    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key >= 48 && key <= 57) {
            int n = key == 48 ? 10 : key - 48;
            SALVO.put(this.vehicle.getId(), Math.min(n, this.gun.maxSalvo()));
            return true;
        } else if (key != 45 && key != 333 && key != 61 && key != 334) {
            if ((key == 257 || key == 335) && this.ready()) {
                this.fire();
                return true;
            } else {
                return super.keyPressed(key, scan, modifiers);
            }
        } else {
            int step = this.zoneStep() + (key != 45 && key != 333 ? 1 : -1);
            ZONE.put(this.vehicle.getId(), true);
            AREA.put(this.vehicle.getId(), Mth.clamp(step, 0, Artillery.AREAS.length - 1));
            return true;
        }
    }

    public static void open(Entity vehicle) {
        Minecraft.getInstance().setScreen(new FirePanelScreen(vehicle));
    }
}
