package com.irondrone.client;

import com.irondrone.client.map.TabletMapView;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.OrionEntity;
import com.irondrone.item.MissionPlan;
import com.irondrone.mission.ClientTracks;
import com.irondrone.network.CarryReleasePayload;
import com.irondrone.network.DroneCoursePayload;
import com.irondrone.network.TrackPayload;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public class OrionStrikeScreen extends MapConsoleScreen {
    private static final String T = "screen.irondrone.strike.";
    private static final String F = "screen.irondrone.fire_panel.";
    private static final ConsoleWindows.Win WIN = new ConsoleWindows.Win("orion", 262.0F, 226.0F, 150.0F);
    private static final int ALTITUDE_FLOOR = 120;
    private static final int ALTITUDE_STEP = 5;
    private static Optional<BlockPos> marked = Optional.empty();
    private static int altitude = 120;
    private final OrionEntity orion;
    private final Object ping = new Object();
    private boolean striking;
    private boolean waypoints;
    private boolean sent;
    private List<BlockPos> sentRoute = List.of();
    private MissionPlan strike;
    private MissionPlan course;

    public OrionStrikeScreen(OrionEntity orion) {
        super(
            Component.translatable("screen.irondrone.strike.title", new Object[]{orion.getType().getDescription().getString().toUpperCase(Locale.ROOT)}),
            WIN,
            orion.blockPosition()
        );
        this.orion = orion;
        Vec3 aim = OrionCameraView.aim();
        this.strike = MissionPlan.EMPTY.withTarget(aim.lengthSqr() > 0.0 ? Optional.of(BlockPos.containing(aim.x, 0.0, aim.z)) : marked);
        this.course = MissionPlan.EMPTY.withTarget(this.currentTarget());
        this.sent = this.course.target().isPresent();
        this.striking = orion.carried() != null;
    }

    private static String tr(String key, Object... args) {
        return word("screen.irondrone.strike." + key, args);
    }

    private Optional<BlockPos> currentTarget() {
        for (TrackPayload.Track t : ClientTracks.tracks()) {
            if (t.id() == FarDrones.serverId(this.orion)) {
                return Optional.of(BlockPos.containing(t.targetX(), 0.0, t.targetZ()));
            }
        }

        return Optional.empty();
    }

    public void select(boolean strikePage) {
        this.striking = strikePage && this.orion.carriesBanderols();
    }

    public void useTool(boolean points) {
        this.waypoints = points;
    }

    public void mark(BlockPos pos) {
        this.put(pos, this.waypoints);
    }

    public static int altitude() {
        return altitude;
    }

    static void open(OrionEntity orion) {
        Minecraft.getInstance().setScreen(new OrionStrikeScreen(orion));
    }

    private double far(BlockPos t) {
        return Math.hypot(t.getX() + 0.5 - this.orion.getX(), t.getZ() + 0.5 - this.orion.getZ());
    }

    private int seconds(double far) {
        GuidedMunition next = this.orion.carried();
        double speed = next != null ? MunitionTypes.of(next).speed : MunitionTypes.BANDEROL.speed;
        return (int)Math.round(far / speed + 1.5);
    }

    private double courseLength() {
        double x = this.orion.getX();
        double z = this.orion.getZ();
        double length = 0.0;
        List<BlockPos> legs = new ArrayList<>(this.course.route());
        this.course.target().ifPresent(legs::add);

        for (BlockPos p : legs) {
            length += Math.hypot(p.getX() + 0.5 - x, p.getZ() + 0.5 - z);
            x = p.getX() + 0.5;
            z = p.getZ() + 0.5;
        }

        return length;
    }

    private boolean ready() {
        return this.orion.carried() != null && this.strike.target().isPresent();
    }

    private void fire() {
        if (this.ready()) {
            BlockPos t = this.strike.target().get();
            PacketDistributor.sendToServer(
                new CarryReleasePayload(FarDrones.serverId(this.orion), t.getX() + 0.5, Double.NaN, t.getZ() + 0.5, altitude), new CustomPacketPayload[0]
            );
            this.onClose();
        }
    }

    private void sendCourse() {
        if (!this.course.target().isEmpty()) {
            PacketDistributor.sendToServer(
                new DroneCoursePayload(FarDrones.serverId(this.orion), this.course.route(), this.course.target().get()), new CustomPacketPayload[0]
            );
            this.sent = true;
            this.sentRoute = this.course.route();
        }
    }

    private void route(MissionPlan next) {
        boolean moved = next.target().isPresent() && !next.target().equals(this.course.target());
        this.course = next;
        this.sent = this.sent && !moved && next.route().equals(this.sentRoute);
        if (moved) {
            this.sendCourse();
        }
    }

    private void aimAt(Optional<BlockPos> target) {
        this.strike = this.strike.withTarget(target);
        marked = target;
    }

    private void put(BlockPos pos, boolean point) {
        if (this.striking) {
            this.aimAt(Optional.of(pos));
        } else if (point) {
            this.route(this.course.withWaypoint(pos));
        } else {
            this.route(this.course.withTarget(Optional.of(pos)));
        }

        Anim.mark(this.ping);
    }

    public void tick() {
        if (!OrionCameraView.active() || this.minecraft.getCameraEntity() != this.orion || !this.orion.isFlying()) {
            this.onClose();
        }
    }

    @Override
    protected void tap(BlockPos pos) {
        this.put(pos, this.waypoints || hasShiftDown());
    }

    private boolean near(BlockPos p, double x, double y) {
        return Math.hypot(this.map.screenX(p.getX() + 0.5) - x, this.map.screenY(p.getZ() + 0.5) - y) < 14.0;
    }

    @Override
    protected void altTap(double x, double y) {
        if (this.striking) {
            if (this.strike.target().isPresent() && this.near(this.strike.target().get(), x, y)) {
                this.aimAt(Optional.empty());
            }
        } else {
            for (int i = this.course.route().size() - 1; i >= 0; i--) {
                if (this.near(this.course.route().get(i), x, y)) {
                    this.route(this.course.withoutWaypoint(i));
                    return;
                }
            }

            if (this.course.target().isPresent() && this.near(this.course.target().get(), x, y)) {
                this.route(this.course.withTarget(Optional.empty()));
            }
        }
    }

    private static void leg(GuiGraphics g, float x0, float y0, float x1, float y1, float from, float to, boolean whole, int color) {
        float len = Mth.sqrt(Mth.square(x1 - x0) + Mth.square(y1 - y0));
        if (!(len < from + to + 4.0F)) {
            float ux = (x1 - x0) / len;
            float uy = (y1 - y0) / len;
            if (whole) {
                TabletSkin.line(g, x0 + ux * from, y0 + uy * from, x1 - ux * to, y1 - uy * to, 0.8F, color);
            } else {
                dashed(g, x0 + ux * from, y0 + uy * from, x1 - ux * to, y1 - uy * to, 2.0F, 3.2F, 0.8F, color);
            }
        }
    }

    private void endMark(GuiGraphics g, float x, float y, String sym, String note) {
        float put = Anim.since(this.ping) / 0.55F;
        if (put < 1.0F) {
            TabletSkin.ring(g, x, y, 10.0F + Anim.out(put) * 22.0F, 1.1F, TabletSkin.alpha(-328966, 1.0F - put));
        }

        TabletSkin.disc(g, x, y, 14.0F, 872415231);
        TabletSkin.disc(g, x, y, 10.0F, -328966);
        TabletSkin.icon(g, sym, x, y, 12.0F, -16185079);
        tag(g, x + 17.0F, y, note, -328966);
    }

    @Override
    protected void overlay(GuiGraphics g, TabletMapView view) {
        float cx = (float)view.screenX(this.orion.getX());
        float cy = (float)view.screenY(this.orion.getZ());
        if (this.striking) {
            if (this.strike.target().isPresent()) {
                BlockPos t = this.strike.target().get();
                float tx = (float)view.screenX(t.getX() + 0.5);
                float ty = (float)view.screenY(t.getZ() + 0.5);
                leg(g, cx, cy, tx, ty, 16.0F, 12.0F, false, -855638017);
                this.endMark(g, tx, ty, "cross", word("screen.irondrone.fire_panel.metres", new Object[]{Math.round(this.far(t))}));
            }
        } else {
            List<BlockPos> route = this.course.route();
            int ink = this.sent ? -855638017 : -2130706433;
            float lx = cx;
            float ly = cy;
            float clear = 16.0F;

            for (BlockPos p : route) {
                float x = (float)view.screenX(p.getX() + 0.5);
                float y = (float)view.screenY(p.getZ() + 0.5);
                leg(g, lx, ly, x, y, clear, 11.0F, this.sent, ink);
                lx = x;
                ly = y;
                clear = 11.0F;
            }

            if (this.course.target().isPresent()) {
                BlockPos t = this.course.target().get();
                float tx = (float)view.screenX(t.getX() + 0.5);
                float ty = (float)view.screenY(t.getZ() + 0.5);
                leg(g, lx, ly, tx, ty, clear, 12.0F, this.sent, ink);
                this.endMark(g, tx, ty, "end", word("screen.irondrone.fire_panel.metres", new Object[]{Math.round(this.courseLength())}));
            }

            for (int i = 0; i < route.size(); i++) {
                BlockPos p = route.get(i);
                float x = (float)view.screenX(p.getX() + 0.5);
                float y = (float)view.screenY(p.getZ() + 0.5);
                TabletSkin.disc(g, x, y, 9.6F, -7697782);
                TabletSkin.disc(g, x, y, 8.8F, -267711733);
                TabletSkin.center(g, Integer.toString(i + 1), x, y - 0.3F, 9.4F, -328966, 16.0F);
            }
        }
    }

    @Override
    protected String sym() {
        return "drone";
    }

    @Override
    protected String aside() {
        if (!this.orion.carriesBanderols()) {
            return "";
        } else {
            GuidedMunition next = this.orion.carried();
            return next == null
                ? tr("empty")
                : tr("carry", word("screen.irondrone.tablet.short." + MunitionTypes.of(next).id, new Object[0]), this.orion.carriedCount());
        }
    }

    @Override
    protected int asideDot() {
        return this.orion.carried() != null ? -328966 : -9671572;
    }

    @Override
    protected double[] home() {
        return new double[]{this.orion.getX(), this.orion.getZ()};
    }

    @Nullable
    @Override
    protected double[] focus() {
        BlockPos t = (this.striking ? this.strike : this.course).target().orElse(null);
        return t == null ? null : new double[]{t.getX() + 0.5, t.getZ() + 0.5};
    }

    @Override
    protected void fit() {
        double x0 = this.orion.getX();
        double x1 = x0;
        double z0 = this.orion.getZ();
        double z1 = z0;
        List<BlockPos> points = new ArrayList<>();
        if (this.striking) {
            this.strike.target().ifPresent(points::add);
        } else {
            points.addAll(this.course.route());
            this.course.target().ifPresent(points::add);
        }

        for (BlockPos p : points) {
            x0 = Math.min(x0, (double)p.getX());
            x1 = Math.max(x1, (double)p.getX());
            z0 = Math.min(z0, (double)p.getZ());
            z1 = Math.max(z1, (double)p.getZ());
        }

        this.frame((x0 + x1) / 2.0, (z0 + z1) / 2.0, Math.max(200.0, Math.max(x1 - x0, z1 - z0) / 2.0 * 1.15));
    }

    @Override
    protected String[] toolTips() {
        return new String[]{tr("tool.drone"), word("screen.irondrone.fire_panel.tool.target", new Object[0]), tr("tool.fit")};
    }

    @Override
    protected String cursorNote(BlockPos at) {
        return word("screen.irondrone.fire_panel.metres", new Object[]{Math.round(this.far(at))});
    }

    @Override
    protected String tip() {
        return (this.striking ? this.strike : this.course).target().isPresent() ? "" : tr(this.striking ? "no_target" : "no_course");
    }

    @Override
    protected String panelTitle() {
        return tr("panel");
    }

    @Override
    protected String state() {
        return this.striking ? (this.ready() ? tr("tag.ready") : "") : (this.sent && this.course.target().isPresent() ? tr("tag.sent") : "");
    }

    @Override
    protected boolean good() {
        return true;
    }

    @Override
    protected void foot(GuiGraphics g, float x, float y, float wide) {
        float bw = Math.round((wide - 5.0F) * 0.62F);
        if (this.striking) {
            this.ui.button(g, x, y, bw, 30.0F, "launch", tr("launch"), true, this.ready() ? this::fire : null);
            this.ghost(
                g,
                x + bw + 5.0F,
                y,
                wide - bw - 5.0F,
                30.0F,
                word("screen.irondrone.fire_panel.clear", new Object[0]),
                this.strike.target().isPresent() ? () -> this.aimAt(Optional.empty()) : null
            );
        } else {
            boolean any = this.course.target().isPresent() || !this.course.route().isEmpty();
            this.ui.button(g, x, y, bw, 30.0F, "check", tr("send"), true, this.course.target().isPresent() && !this.sent ? this::sendCourse : null);
            this.ghost(
                g,
                x + bw + 5.0F,
                y,
                wide - bw - 5.0F,
                30.0F,
                word("screen.irondrone.jet_strike.clear", new Object[0]),
                any ? () -> this.route(this.course.withoutRoute().withTarget(Optional.empty())) : null
            );
        }
    }

    private void pointRow(MapConsoleScreen.Body b, int i, BlockPos p, boolean last) {
        GuiGraphics g = b.g;
        float th = 28.0F;
        float cy = b.y + th / 2.0F;
        boolean hover = this.ui.hit(b.x, b.y, b.wide, th, "", () -> this.lookAt(p.getX() + 0.5, p.getZ() + 0.5));
        float lit = Anim.toward("orion.row" + (last ? "end" : i), hover ? 1.0F : 0.0F, 16.0F);
        TabletSkin.card(g, b.x, b.y, b.wide, th, 8.0F, Anim.mix(-15461356, -14935012, lit), -14408668);
        if (last) {
            TabletSkin.disc(g, b.x + 15.0F, cy, 8.5F, -328966);
            TabletSkin.icon(g, "end", b.x + 15.0F, cy, 10.0F, -16185079);
        } else {
            TabletSkin.disc(g, b.x + 15.0F, cy, 8.5F, -14013910);
            TabletSkin.center(g, Integer.toString(i + 1), b.x + 15.0F, cy - 0.3F, 8.6F, -2368549, 14.0F);
        }

        TabletSkin.strong(
            g, word("screen.irondrone.fire_panel.coords", new Object[]{p.getX(), p.getZ()}), b.x + 31.0F, cy - 0.3F, 9.2F, -328966, b.wide - 31.0F - 28.0F
        );
        this.ui
            .small(
                g,
                b.x + b.wide - 15.0F,
                cy,
                20.0F,
                "trash",
                last ? word("screen.irondrone.fire_panel.clear", new Object[0]) : tr("drop_point"),
                false,
                () -> this.route(last ? this.course.withTarget(Optional.empty()) : this.course.withoutWaypoint(i))
            );
    }

    private void courseRows(MapConsoleScreen.Body b) {
        List<BlockPos> route = this.course.route();
        BlockPos t = this.course.target().orElse(null);
        b.choice("orion.tool", new String[]{tr("tool.fly"), tr("tool.point")}, this.waypoints ? 1 : 0, ix -> this.waypoints = ix == 1);
        b.y += 10.0F;
        b.head(tr("block.course"), t == null ? tr("tag.no_course") : (this.sent ? tr("tag.sent") : tr("tag.unsent")), t != null && this.sent);
        b.y += 6.0F;
        if (t == null && route.isEmpty()) {
            b.note(tr("no_course"), 33.0F);
        } else {
            b.tiles(
                new String[]{tr("points"), Integer.toString(route.size())},
                new String[]{tr("length"), t == null ? "—" : word("screen.irondrone.fire_panel.metres", new Object[]{Math.round(this.courseLength())})}
            );
            b.y += 6.0F;

            for (int i = 0; i < route.size(); i++) {
                this.pointRow(b, i, route.get(i), false);
                b.y += 32.0F;
            }

            if (t != null) {
                this.pointRow(b, route.size(), t, true);
                b.y += 32.0F;
            }
        }
    }

    private void strikeRows(MapConsoleScreen.Body b) {
        GuidedMunition next = this.orion.carried();
        BlockPos t = this.strike.target().orElse(null);
        b.head(tr("block.store"), "×" + this.orion.carriedCount(), next != null);
        b.y += 3.0F;
        b.name(
            next == null ? tr("empty") : word("screen.irondrone.tablet.short." + MunitionTypes.of(next).id, new Object[0]), next == null ? -5526613 : -328966
        );
        b.y += 7.0F;
        b.sep();
        b.y += 9.0F;
        b.head(
            word("screen.irondrone.fire_panel.block.target", new Object[0]),
            t == null ? word("screen.irondrone.fire_panel.tag.none", new Object[0]) : tr("tag.set"),
            t != null
        );
        b.y += 6.0F;
        if (t == null) {
            b.note(tr("no_target"), 71.0F);
        } else {
            double far = this.far(t);
            b.tiles(
                new String[]{
                    word("screen.irondrone.fire_panel.range", new Object[0]), word("screen.irondrone.fire_panel.metres", new Object[]{Math.round(far)})
                },
                new String[]{
                    word("screen.irondrone.fire_panel.flight_label", new Object[0]),
                    word("screen.irondrone.fire_panel.seconds", new Object[]{this.seconds(far)})
                }
            );
            b.y += 5.0F;
            b.tiles(
                new String[]{
                    word("screen.irondrone.fire_panel.coords_label", new Object[0]),
                    word("screen.irondrone.fire_panel.coords", new Object[]{t.getX(), t.getZ()})
                }
            );
        }

        b.y += 9.0F;
        b.sep();
        b.y += 7.0F;
        b.step(
            tr("altitude"),
            word("gui.irondrone.map.scale", new Object[]{altitude}),
            altitude > 120 ? () -> altitude = Math.max(120, altitude - 5) : null,
            altitude < 250 ? () -> altitude = Math.min(250, altitude + 5) : null
        );
    }

    @Override
    protected void rows(MapConsoleScreen.Body b) {
        b.y += 2.0F;
        if (this.orion.carriesBanderols()) {
            b.choice("orion.page", new String[]{tr("mode.course"), tr("mode.strike")}, this.striking ? 1 : 0, i -> this.select(i == 1));
            b.y += 10.0F;
        }

        if (this.striking) {
            this.strikeRows(b);
        } else {
            this.courseRows(b);
        }

        b.y += 9.0F;
        b.note(tr(this.striking ? "hint" : "course_hint"), 0.0F);
    }

    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 258 && this.orion.carriesBanderols()) {
            this.select(!this.striking);
            return true;
        } else {
            if (key == 257 || key == 335) {
                if (this.striking && this.ready()) {
                    this.fire();
                    return true;
                }

                if (!this.striking && this.course.target().isPresent()) {
                    this.sendCourse();
                    return true;
                }
            }

            return super.keyPressed(key, scan, modifiers);
        }
    }
}
