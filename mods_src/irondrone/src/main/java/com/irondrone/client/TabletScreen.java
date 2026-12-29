package com.irondrone.client;

import com.irondrone.client.map.TabletMapView;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.JetAutopilot;
import com.irondrone.entity.LaunchRail;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.Stores;
import com.irondrone.item.MissionPlan;
import com.irondrone.item.StrikePlan;
import com.irondrone.item.TabletLink;
import com.irondrone.mission.ClientKillLog;
import com.irondrone.mission.ClientTracks;
import com.irondrone.mission.KillLog;
import com.irondrone.network.BallisticOrderPayload;
import com.irondrone.network.CameraPayload;
import com.irondrone.network.KillLogRequestPayload;
import com.irondrone.network.LaunchPayload;
import com.irondrone.network.LoadRailsPayload;
import com.irondrone.network.MassLaunchPayload;
import com.irondrone.network.PostListPayload;
import com.irondrone.network.SavePlanPayload;
import com.irondrone.network.SetCarryPayload;
import com.irondrone.network.SitesPayload;
import com.irondrone.network.SquadActionPayload;
import com.irondrone.network.TrackPayload;
import com.mojang.math.Axis;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public class TabletScreen extends Screen {
    private static final int JET_ALT_MIN = 250;
    private static final int JET_ALT_MAX = 1000;
    private static final int JET_SPEED_MIN = 150;
    private static final int JET_SPEED_MAX = 280;
    private static final int TOAST_TICKS = 60;
    static final double MAX_UI_SCALE = 2.0;
    private static final int MIN_W = 760;
    private static final int MIN_H = 420;
    private static final int HEAD = 52;
    private static final int PILL = 34;
    private static final int BTN = 28;
    private static final int PITCH = 31;
    private static final int SEP = 9;
    private static final String T = "screen.irondrone.tablet.";
    private final InteractionHand hand;
    @Nullable
    private final TabletLink link;
    private static final Set<UUID> rampsChosen = new HashSet<>();
    private static final Set<Integer> ballisticChosen = new HashSet<>();
    private MissionPlan plan;
    private final TabletMapView map;
    private static boolean rangeFree;
    private Component toast;
    private long toastUntil;
    private boolean toastError = true;
    private long lastFrame = System.nanoTime();
    private float k = 1.0F;
    private static final Map<MunitionTypes, MunitionTypes[]> inventoryPylons = new EnumMap<>(MunitionTypes.class);
    private static final Map<MunitionTypes, BlockPos[]> inventoryAims = new EnumMap<>(MunitionTypes.class);
    private int aimingPylon = -1;
    private boolean aimPlaced;
    private TabletScreen.Tool toolBeforeAim = TabletScreen.Tool.PAN;
    private final List<StrikePlan.Group> groups = new ArrayList<>();
    private int active;
    private final TabletLog log = new TabletLog();
    private List<GuidedMunition> rampsNow = List.of();
    private static int inventoryJetSpeed = 220;
    private static int inventoryJetAltitude = 300;
    private static JetAutopilot.Mission inventoryJetMission = JetAutopilot.Mission.STRIKE;
    private final TabletControls ui = new TabletControls();
    private final TabletCarousel carousel = new TabletCarousel();
    private final TabletLibrary library = new TabletLibrary();
    private final ArrayDeque<MissionPlan> undo = new ArrayDeque<>();
    private final ArrayDeque<MissionPlan> redo = new ArrayDeque<>();
    private TabletScreen.Tool tool = TabletScreen.Tool.PAN;
    private TabletScreen.Page side = TabletScreen.Page.PLAN;
    private TabletScreen.Page modelsBack = TabletScreen.Page.PLAN;
    private long groupsClearUntil;
    private boolean modelsAdd;
    @Nullable
    private static TabletScreen.Page pop;
    private final long openedAt = Util.getMillis();
    private long sideAt = Util.getMillis();
    private long popAt = Util.getMillis();
    private long routeAt = Util.getMillis();
    private long freshAt;
    private int w;
    private int h;
    private int panelX;
    private int mouseX;
    private int mouseY;
    private final float[] scroll = new float[TabletScreen.Page.values().length];
    private final float[] room = new float[TabletScreen.Page.values().length];
    private final float[] want = new float[TabletScreen.Page.values().length];
    private final float[] tabX = new float[TabletScreen.Page.values().length];
    private final float[] popBox = new float[4];
    private float stationY;
    private float layersY;
    private int grab = -1;
    private int point = -1;
    private int move = -1;
    private int fresh = -1;
    private boolean grabMoved;
    private double grabX;
    private double grabY;
    private final float[] legSpot = new float[2];
    private String mapHint = "";
    private int field;
    private final StringBuilder[] typed = new StringBuilder[]{
        new StringBuilder(), new StringBuilder(), new StringBuilder(), new StringBuilder(), new StringBuilder()
    };
    @Nullable
    private MunitionTypes.Group category;
    private String deleting = "";
    private long deletingUntil;
    private long clearUntil;
    private double zoomGoal;
    @Nullable
    private Vec3 panGoal;
    @Nullable
    private Vec3 hintSpot;
    private int altitudeFloorWas = -1;

    public TabletScreen(InteractionHand hand, @Nullable TabletLink link, MissionPlan plan) {
        this(hand, link, plan, StrikePlan.EMPTY);
    }

    public TabletScreen(InteractionHand hand, @Nullable TabletLink link, MissionPlan plan, StrikePlan strike) {
        super(Component.translatable("screen.irondrone.tablet"));
        this.hand = hand;
        this.link = link;
        this.plan = plan;
        this.groups.addAll(strike.groups());
        if (this.groups.isEmpty()) {
            inventoryAims.clear();
            this.groups.add(StrikePlan.Group.of(plan));
        } else {
            this.active = Mth.clamp(strike.active(), 0, this.groups.size() - 1);
            this.groups.set(this.active, this.groups.get(this.active).withPlan(plan));
            this.adopt(this.groups.get(this.active));
        }

        this.map = new TabletMapView(this::mapPlan, this::mapUpdate);
        this.map.setBare(this::tap);
        this.map.setGridLabels(this::gridLabel);
        this.map.setOverlay(this::drawRoute);
        this.map.setGroups(this::ghosts, this::rampGroupOf);
        this.map.setRamps(TabletScreen::loadedRamps, rampsChosen);
        this.map.setBallistic(ballisticChosen);
        this.map.setEmptyRails(TabletScreen::emptyRails, rail -> this.loadRails(List.of(rail)), this::loadWhat);
        this.map.setMarking(() -> this.aimingPylon >= 0 || this.move >= 0 || this.tool != TabletScreen.Tool.PAN);
        this.map.setStart(() -> Optional.ofNullable(this.pairedMunition()).map(m -> m.position()));
    }

    public MissionPlan plan() {
        return this.plan;
    }

    public void debugClickField() {
        this.models(TabletScreen.Page.PLAN);
    }

    public boolean debugClickTile(MunitionTypes type) {
        this.choose(type);
        return true;
    }

    public void updatePlan(MissionPlan next) {
        this.plan = next;
        this.save();
    }

    public static void setPanels(boolean mission, boolean flight) {
        pop = flight ? TabletScreen.Page.AIR : null;
    }

    protected void init() {
        double guiScale = this.minecraft.getWindow().getGuiScale();
        this.k = guiScale > 2.0 ? (float)(2.0 / guiScale) : 1.0F;
        this.k = Math.min(this.k, Math.min(this.width / 760.0F, this.height / 420.0F));
        this.w = Mth.ceil(this.width / this.k);
        this.h = Mth.ceil(this.height / this.k);
        this.map.setScissorScale(this.k);
        PacketDistributor.sendToServer(new KillLogRequestPayload(false), new CustomPacketPayload[0]);
        if (pop == TabletScreen.Page.POSTS) {
            RemoteConsole.refresh();
        }

        if (this.link != null && (pop == TabletScreen.Page.PLANS || this.side == TabletScreen.Page.ATTACK)) {
            pop = null;
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    private static String tr(String key, Object... args) {
        return Component.translatable("screen.irondrone.tablet." + key, args).getString();
    }

    private static String shortName(MunitionTypes type) {
        return tr("short." + type.id);
    }

    private static String two(int n) {
        return n < 10 ? "0" + n : Integer.toString(n);
    }

    private static String grouped(long n) {
        return String.format(Locale.ROOT, "%,d", n).replace(',', ' ');
    }

    private void open(TabletScreen.Page page) {
        if (this.side != page) {
            this.side = page;
            this.sideAt = Util.getMillis();
            this.scroll[page.ordinal()] = 0.0F;
            this.field = 0;
        }
    }

    private void toggle(TabletScreen.Page page) {
        pop = pop == page ? null : page;
        this.popAt = Util.getMillis();
        this.field = 0;
        if (pop == TabletScreen.Page.POSTS) {
            RemoteConsole.ask();
        }
    }

    private void closePop() {
        pop = null;
        this.field = 0;
    }

    private void pick(TabletScreen.Tool next) {
        this.stopAiming();
        this.move = -1;
        this.tool = next;
        if (next != TabletScreen.Tool.PAN) {
            this.showInfo(
                Component.translatable(
                    "screen.irondrone.tablet.hint."
                        + (next == TabletScreen.Tool.START ? "launch" : (next == TabletScreen.Tool.WAYPOINT ? "waypoint" : "target"))
                )
            );
        }
    }

    private int marks() {
        return this.plan.route().size() + 2;
    }

    private Optional<BlockPos> markPos(int index) {
        int n = this.plan.route().size();
        return index == 0
            ? this.plan.launch()
            : (index == n + 1 ? this.plan.target() : (index > 0 && index <= n ? Optional.of(this.plan.route().get(index - 1)) : Optional.empty()));
    }

    private String markName(int index) {
        return index == 0 ? tr("ui.start") : (index == this.plan.route().size() + 1 ? tr("ui.target") : tr("ui.point", two(index)));
    }

    private MissionPlan withRoute(List<BlockPos> route) {
        return new MissionPlan(this.plan.munition(), this.plan.launch(), route, this.plan.target(), this.plan.altitude(), this.plan.salvo());
    }

    private MissionPlan withMark(int index, BlockPos pos) {
        int n = this.plan.route().size();
        if (index == 0) {
            return this.plan.withLaunch(Optional.of(pos));
        } else if (index == n + 1) {
            return this.plan.withTarget(Optional.of(pos));
        } else {
            List<BlockPos> route = new ArrayList<>(this.plan.route());
            route.set(index - 1, pos);
            return this.withRoute(route);
        }
    }

    private void removeMark(int index) {
        int n = this.plan.route().size();
        this.remember();
        this.updatePlan(
            index == 0
                ? this.plan.withLaunch(Optional.empty())
                : (index == n + 1 ? this.plan.withTarget(Optional.empty()) : this.plan.withoutWaypoint(index - 1))
        );
    }

    private void openPoint(int index) {
        if (this.markPos(index).isEmpty()) {
            this.pick(index == 0 ? TabletScreen.Tool.START : TabletScreen.Tool.TARGET);
        } else {
            this.point = index;
            this.open(TabletScreen.Page.POINT);
            this.sideAt = Util.getMillis();
        }
    }

    private void remember() {
        this.undo.push(this.plan);

        while (this.undo.size() > 60) {
            this.undo.removeLast();
        }

        this.redo.clear();
    }

    private void restore(ArrayDeque<MissionPlan> from, ArrayDeque<MissionPlan> to) {
        if (!from.isEmpty()) {
            to.push(this.plan);
            MissionPlan old = from.pop();
            this.updatePlan(new MissionPlan(this.plan.munition(), old.launch(), old.route(), old.target(), this.plan.altitude(), this.plan.salvo()));
        }
    }

    private void clearRoute() {
        this.remember();
        this.updatePlan(new MissionPlan(this.plan.munition(), Optional.empty(), List.of(), Optional.empty(), this.plan.altitude(), this.plan.salvo()));
    }

    private MissionPlan mapPlan() {
        return this.aimingPylon >= 0 ? this.plan.withTarget(Optional.ofNullable(this.aimOf(this.aimingPylon))) : this.plan;
    }

    private void mapUpdate(MissionPlan next) {
        if (this.aimingPylon >= 0) {
            if (!next.target().equals(Optional.ofNullable(this.aimOf(this.aimingPylon)))) {
                this.setAim(this.aimingPylon, next.target().orElse(null));
            }
        } else if (!next.equals(this.plan)) {
            this.remember();
            this.updatePlan(next);
        }
    }

    private void tap(BlockPos pos) {
        if (this.aimingPylon >= 0) {
            this.setAim(this.aimingPylon, pos);
            this.aimPlaced = true;
            this.stopAiming();
        } else {
            int n = this.plan.route().size();
            if (this.move >= 0) {
                if (this.move < this.marks()) {
                    this.remember();
                    this.updatePlan(this.withMark(this.move, pos));
                    this.spring(this.move);
                }

                this.move = -1;
            } else {
                switch (this.tool) {
                    case PAN:
                        if (pop != null && pop != TabletScreen.Page.LOG) {
                            this.closePop();
                        } else if (this.attacking()) {
                            this.attackTarget(pos);
                        }

                        return;
                    case START:
                        this.remember();
                        this.updatePlan(this.plan.withLaunch(Optional.of(pos)));
                        this.spring(0);
                        break;
                    case WAYPOINT:
                        if (n >= 16) {
                            this.showToast(Component.translatable("screen.irondrone.tablet.ui.route_full", new Object[]{16}));
                        } else {
                            this.remember();
                            this.updatePlan(this.plan.withWaypoint(pos));
                            this.spring(n + 1);
                        }
                        break;
                    case TARGET:
                        this.remember();
                        this.updatePlan(this.plan.withTarget(Optional.of(pos)));
                        this.spring(this.plan.route().size() + 1);
                }

                if (!hasShiftDown()) {
                    this.tool = TabletScreen.Tool.PAN;
                }
            }
        }
    }

    private boolean attacking() {
        return this.side == TabletScreen.Page.ATTACK && this.link == null && pop == null;
    }

    private void attackTarget(BlockPos pos) {
        if (this.plan.target().isEmpty()) {
            this.remember();
            this.updatePlan(this.plan.withTarget(Optional.of(pos)));
        } else {
            if (this.groups.size() >= 12) {
                this.showToast(Component.translatable("screen.irondrone.tablet.attack.full", new Object[]{12}));
                return;
            }

            this.stash();
            StrikePlan.Group from = this.groups.get(this.active);
            MissionPlan p = from.plan();
            this.groups
                .add(
                    new StrikePlan.Group(
                        new MissionPlan(p.munition(), p.launch(), List.of(), Optional.of(pos), p.altitude(), p.salvo()),
                        List.of(),
                        from.pylons(),
                        from.speed(),
                        from.jetAltitude(),
                        from.jetMission()
                    )
                );
            this.take(this.groups.size() - 1);
            this.scroll[TabletScreen.Page.ATTACK.ordinal()] = 1000000.0F;
        }

        this.spring(this.plan.route().size() + 1);
    }

    private void addGroupOf(MunitionTypes type) {
        if (this.plan.target().isEmpty() && this.plan.route().isEmpty() && rampsChosen.isEmpty()) {
            this.updatePlan(this.plan.withMunition(type.id));
        } else {
            if (this.groups.size() >= 12) {
                this.showToast(Component.translatable("screen.irondrone.tablet.attack.full", new Object[]{12}));
                return;
            }

            this.stash();
            StrikePlan.Group from = this.groups.get(this.active);
            MissionPlan p = from.plan();
            this.groups
                .add(
                    new StrikePlan.Group(
                        new MissionPlan(type.id, p.launch(), List.of(), Optional.empty(), p.altitude(), MissionPlan.Salvo.SINGLE),
                        List.of(),
                        List.of(),
                        from.speed(),
                        from.jetAltitude(),
                        from.jetMission()
                    )
                );
            this.take(this.groups.size() - 1);
            this.scroll[TabletScreen.Page.ATTACK.ordinal()] = 1000000.0F;
        }

        this.showInfo(Component.translatable("screen.irondrone.tablet.ui.attack.pick", new Object[]{this.active + 1}));
    }

    private void groupSalvo(int index, int count) {
        if (index == this.active) {
            this.salvo(count, this.plan.salvo().delay(), this.plan.salvo().interval());
        } else {
            StrikePlan.Group g = this.groups.get(index);
            MissionPlan.Salvo s = g.plan().salvo();
            this.groups
                .set(
                    index,
                    new StrikePlan.Group(
                        g.plan().withSalvo(new MissionPlan.Salvo(count, s.delay(), s.interval())),
                        g.ramps(),
                        g.pylons(),
                        g.speed(),
                        g.jetAltitude(),
                        g.jetMission(),
                        g.aims()
                    )
                );
            this.save();
        }
    }

    private void dropGroup(int index) {
        if (this.groups.size() > 1) {
            this.removeGroup(index);
        } else if (this.plan.target().isPresent()) {
            this.remember();
            this.updatePlan(this.plan.withTarget(Optional.empty()));
        }
    }

    private void clearGroups() {
        this.stash();
        StrikePlan.Group from = this.groups.get(this.active);
        MissionPlan p = from.plan();
        this.groups.clear();
        this.groups
            .add(
                new StrikePlan.Group(
                    new MissionPlan(p.munition(), p.launch(), List.of(), Optional.empty(), p.altitude(), p.salvo()),
                    List.of(),
                    from.pylons(),
                    from.speed(),
                    from.jetAltitude(),
                    from.jetMission()
                )
            );
        this.take(0);
    }

    private void models(TabletScreen.Page back) {
        this.modelsBack = back;
        this.modelsAdd = false;
        this.open(TabletScreen.Page.MODELS);
    }

    private void addModel() {
        this.modelsBack = TabletScreen.Page.ATTACK;
        this.modelsAdd = true;
        this.open(TabletScreen.Page.MODELS);
    }

    private void spring(int index) {
        this.fresh = index;
        this.freshAt = Util.getMillis();
    }

    @Nullable
    private float[][] spots() {
        List<Vec3> path = this.path();
        if (path.size() != this.plan.route().size() + 1 + (this.plan.target().isPresent() ? 1 : 0)) {
            return null;
        } else {
            float[][] out = new float[path.size()][];

            for (int i = 0; i < out.length; i++) {
                out[i] = new float[]{(float)this.map.screenX(path.get(i).x), (float)this.map.screenY(path.get(i).z)};
            }

            return out;
        }
    }

    private static boolean near(float[] p, double x, double y, float r) {
        return (p[0] - x) * (p[0] - x) + (p[1] - y) * (p[1] - y) <= r * r;
    }

    private int markAt(double x, double y) {
        float[][] p = this.spots();
        if (p == null) {
            return -1;
        } else {
            int n = this.plan.route().size();
            if (this.plan.target().isPresent() && near(p[p.length - 1], x, y, 13.0F)) {
                return n + 1;
            } else {
                for (int i = n; i >= 1; i--) {
                    if (near(p[i], x, y, 10.0F)) {
                        return i;
                    }
                }

                return (p.length > 1 || this.plan.launch().isPresent()) && this.pairedMunition() == null && near(p[0], x, y, 12.0F) ? 0 : -1;
            }
        }
    }

    private int legAt(double x, double y) {
        float[][] p = this.spots();

        for (int i = 1; p != null && i < p.length; i++) {
            float ax = p[i - 1][0];
            float ay = p[i - 1][1];
            float dx = p[i][0] - ax;
            float dy = p[i][1] - ay;
            float len2 = dx * dx + dy * dy;
            if (!(len2 < 900.0F)) {
                float t = (float)(((x - ax) * dx + (y - ay) * dy) / len2);
                float len = Mth.sqrt(len2);
                if (!(t * len < 15.0F) && !((1.0F - t) * len < 15.0F)) {
                    float qx = ax + dx * t;
                    float qy = ay + dy * t;
                    if ((qx - x) * (qx - x) + (qy - y) * (qy - y) <= 25.0) {
                        this.legSpot[0] = qx;
                        this.legSpot[1] = qy;
                        return i - 1;
                    }
                }
            }
        }

        return -1;
    }

    private int ghostAt(double x, double y) {
        for (int i = 0; this.link == null && this.groups.size() > 1 && i < this.groups.size(); i++) {
            Optional<BlockPos> t = this.groups.get(i).plan().target();
            if (i != this.active
                && t.isPresent()
                && near(new float[]{(float)this.map.screenX(t.get().getX() + 0.5), (float)this.map.screenY(t.get().getZ() + 0.5)}, x, y, 9.0F)) {
                return i;
            }
        }

        return -1;
    }

    private boolean mapFree(double x, double y) {
        return this.map.isInside(x, y) && !this.ui.shielded(x, y);
    }

    private void step() {
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (float)(now - this.lastFrame) / 1.0E9F);
        this.lastFrame = now;
        TabletLog.setOpen(pop == TabletScreen.Page.LOG);
        this.log.animate(dt * 8.0F);
        if (this.aimingPylon >= 0 && (!this.aimsShown() || this.pylonKind(this.aimingPylon) == null)) {
            this.stopAiming();
        }

        int floor = this.altitudeFloor();
        if (floor != this.altitudeFloorWas) {
            this.altitudeFloorWas = floor;
            if (this.plan.altitude() < floor) {
                this.updatePlan(this.plan.withAltitude(floor));
            }
        }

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
            this.map.panToward(this.panGoal.x, this.panGoal.z, Math.min(1.0F, dt * 9.0F));
            double[] view = TabletMapView.saveView();
            if (Math.hypot(this.panGoal.x - view[0], this.panGoal.z - view[1]) * view[2] < 0.6) {
                this.panGoal = null;
            }
        }

        if (this.point >= this.marks() && this.side == TabletScreen.Page.POINT) {
            this.open(TabletScreen.Page.PLAN);
        }
    }

    private void zoom(double steps) {
        this.zoomGoal = Mth.clamp((this.zoomGoal > 0.0 ? this.zoomGoal : TabletMapView.scale()) * Math.pow(1.5, steps), 0.01, 8.0);
    }

    private void lookAt(double x, double z) {
        this.panGoal = new Vec3(x, 0.0, z);
    }

    private void lookAtMe() {
        if (this.minecraft.player != null) {
            this.lookAt(this.minecraft.player.getX(), this.minecraft.player.getZ());
        }
    }

    private void fit() {
        List<Vec3> path = this.path();
        if (!path.isEmpty()) {
            double x0 = 1.0E9;
            double x1 = -1.0E9;
            double z0 = 1.0E9;
            double z1 = -1.0E9;

            for (Vec3 p : path) {
                x0 = Math.min(x0, p.x);
                x1 = Math.max(x1, p.x);
                z0 = Math.min(z0, p.z);
                z1 = Math.max(z1, p.z);
            }

            this.lookAt((x0 + x1) / 2.0, (z0 + z1) / 2.0);
            if (path.size() > 1) {
                this.zoomGoal = Mth.clamp(Math.min((this.panelX - 170) / Math.max(1.0, x1 - x0), (this.h - 52 - 130) / Math.max(1.0, z1 - z0)), 0.01, 4.0);
            }
        }
    }

    public void render(GuiGraphics g, int realMouseX, int realMouseY, float partialTick) {
        this.mouseX = (int)(realMouseX / this.k);
        this.mouseY = (int)(realMouseY / this.k);
        this.rampsNow = loadedRamps();
        this.stash();
        this.step();
        TabletSkin.px = 1.0F / (this.k * (float)this.minecraft.getWindow().getGuiScale());
        this.ui.motion = this.library.motion;
        this.ui.begin(this.mouseX, this.mouseY);
        this.panelX = this.w - Mth.clamp(Math.round(this.w * 0.26F), 222, 262);
        g.pose().pushPose();
        g.pose().scale(this.k, this.k, 1.0F);
        this.drawMap(g, partialTick);
        g.pose().translate(0.0F, 0.0F, 300.0F);
        float in = this.library.motion ? Anim.out((float)(Util.getMillis() - this.openedAt) / 320.0F) : 1.0F;
        g.flush();
        g.setColor(1.0F, 1.0F, 1.0F, in);
        this.drawMapChrome(g);
        g.pose().pushPose();
        g.pose().translate(0.0F, (1.0F - in) * -8.0F, 0.0F);
        this.drawHeader(g);
        g.flush();
        g.pose().popPose();
        g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        this.drawSide(g);
        this.drawPop(g);
        this.drawToast(g);
        this.drawHint(g);
        g.flush();
        g.pose().popPose();
    }

    private static int pillH(int buttons, int rules) {
        return buttons * 31 + rules * 9 + 3;
    }

    private void drawMap(GuiGraphics g, float partialTick) {
        int mh = this.h - 52;
        Ui.rect(g, 0.0F, 0.0F, this.w, this.h, -16185079, 0);
        this.map.setBounds(0, 52, this.panelX, mh);
        this.map.setViewCenter(this.panelX / 2, 52 + mh / 2);
        int toolsY = Math.round(52.0F + mh * 0.47F - pillH(8, 2) / 2.0F);
        int right = this.panelX - 20 - 34;
        this.stationY = Math.round(52.0F + mh * 0.46F - pillH(4, 1) / 2.0F);
        this.map.cover(20, toolsY, 54, toolsY + pillH(8, 2));
        this.map.cover(right, (int)this.stationY, right + 34, (int)this.stationY + pillH(4, 1));
        this.map.cover(right, this.h - 20 - pillH(3, 1), right + 34, this.h - 20);
        this.map.cover(right, 70, right + 34, 104);
        if (pop != null) {
            this.map.cover((int)this.popBox[0], (int)this.popBox[1], (int)this.popBox[2] + 1, (int)this.popBox[3] + 1);
        }

        this.mapHint = "";
        this.map.render(g, this.mouseX, this.mouseY, partialTick);
        g.flush();
        g.enableScissor(0, Math.round(52.0F * this.k), Math.round(this.panelX * this.k), Math.round(this.h * this.k));
        this.drawMe(g, partialTick);
        this.log.drawMarks(g, this.map, 0, 52, this.panelX, this.h, this.mouseX, this.mouseY);
        int b = this.library.brightness;
        if (b < 100) {
            g.fill(0, 52, this.panelX, this.h, TabletSkin.alpha(-16777216, (100 - b) / 100.0F * 0.85F));
        } else if (b > 100) {
            g.fill(0, 52, this.panelX, this.h, TabletSkin.alpha(-1, (b - 100) / 100.0F * 0.28F));
        }

        g.flush();
        g.disableScissor();
    }

    private static float[] spot(TabletMapView m, double x, double z) {
        return new float[]{(float)m.screenX(x), (float)m.screenY(z)};
    }

    private static void dashes(GuiGraphics g, float[] a, float[] b, float shift, int color) {
        float dx = b[0] - a[0];
        float dy = b[1] - a[1];
        float len = Mth.sqrt(dx * dx + dy * dy);
        if (!(len < 1.0F)) {
            if (len > 3000.0F) {
                TabletSkin.line(g, a[0], a[1], b[0], b[1], 0.8F, color);
            } else {
                for (float s = shift % 6.5F - 6.5F; s < len; s += 6.5F) {
                    float s0 = Math.max(0.0F, s);
                    float s1 = Math.min(len, s + 3.0F);
                    if (s1 > s0) {
                        TabletSkin.line(g, a[0] + dx * s0 / len, a[1] + dy * s0 / len, a[0] + dx * s1 / len, a[1] + dy * s1 / len, 1.0F, color);
                    }
                }
            }
        }
    }

    private void tag(GuiGraphics g, String s, float x, float y) {
        float tw = TabletSkin.measure(s, 7.0F, true) + 13.0F;
        TabletSkin.glow(g, x - tw / 2.0F, y - 5.5F, tw, 13.0F, 6.5F, 3.0F, 1711276032);
        TabletSkin.card(g, x - tw / 2.0F, y - 6.5F, tw, 13.0F, 6.5F, -335017976, 1023410175);
        TabletSkin.center(g, s, x, y - 0.3F, 7.0F, -328966, tw - 8.0F);
    }

    private void drawMark(GuiGraphics g, int index, float x, float y, boolean hover, long now) {
        int n = this.plan.route().size();
        float s = this.library.motion && index == this.fresh ? Math.max(0.2F, Anim.back((float)(now - this.freshAt) / 290.0F)) : 1.0F;
        float lit = Anim.toward("tablet.mark" + index, !hover && this.grab != index ? 0.0F : 1.0F, 18.0F);
        s *= 1.0F + 0.09F * lit;
        if (index != 0 && index != n + 1) {
            float r = 8.0F * s;
            TabletSkin.glow(g, x - r - 0.5F, y - r + 1.0F, r * 2.0F + 1.0F, r * 2.0F + 1.0F, r + 0.5F, 3.5F, -1728053248);
            TabletSkin.disc(g, x, y, r + (2.5F + 1.5F * lit) * s, TabletSkin.alpha(-328966, 0.067F + 0.133F * lit));
            TabletSkin.disc(g, x, y, r, -16053493);
            TabletSkin.ring(g, x, y, r - 0.5F, 1.0F, -328966);
            g.pose().pushPose();
            g.pose().translate(x, y, 0.0F);
            g.pose().scale(s, s, 1.0F);
            TabletSkin.center(g, two(index), 0.0F, -0.3F, 6.6F, -328966, 14.0F);
            g.pose().popPose();
        } else {
            float r = 10.5F * s;
            if (index != 0) {
                if (this.library.motion) {
                    float u = Math.min(1.0F, (float)(now % 3000L) / 2100.0F);
                    TabletSkin.ring(g, x, y, 15.0F * (1.0F + 0.85F * u), 0.6F, TabletSkin.alpha(-328966, (1.0F - u) * 0.7F));
                }

                TabletSkin.ring(g, x, y, 15.0F * s, 0.6F, -1375731713);
            }

            TabletSkin.glow(g, x - r - 0.5F, y - r + 1.0F, r * 2.0F + 1.0F, r * 2.0F + 1.0F, r + 0.5F, 3.5F, -1728053248);
            TabletSkin.disc(g, x, y, r + 3.0F * s, 620756991);
            TabletSkin.disc(g, x, y, r, -328966);
            TabletSkin.icon(g, index == 0 ? "start" : "end", x, y, (index == 0 ? 11.5F : 12.5F) * s, -16185079);
            this.tag(g, tr(index == 0 ? "ui.start" : "ui.target"), x, index == 0 ? y + 24.5F : y - 24.5F);
        }
    }

    private void drawMe(GuiGraphics g, float partialTick) {
        Player p = this.minecraft.player;
        if (p != null) {
            Vec3 pos = p.getPosition(partialTick);
            float cx = (float)this.map.screenX(pos.x);
            float cy = (float)this.map.screenY(pos.z);
            double turn = Math.toRadians(p.getViewYRot(partialTick) + 180.0F);
            float cos = (float)Math.cos(turn);
            float sin = (float)Math.sin(turn);
            float[][] dart = new float[][]{{0.0F, -3.54F}, {3.19F, 3.19F}, {0.0F, 1.42F}, {-3.19F, 3.19F}};
            float[] x = new float[4];
            float[] y = new float[4];

            for (int i = 0; i < 4; i++) {
                x[i] = cx + dart[i][0] * cos - dart[i][1] * sin;
                y[i] = cy + dart[i][0] * sin + dart[i][1] * cos;
            }

            for (int i = 0; i < 4; i++) {
                TabletSkin.line(g, x[i], y[i] + 0.6F, x[(i + 1) % 4], y[(i + 1) % 4] + 0.6F, 3.0F, 855638016);
            }

            for (int i = 0; i < 4; i++) {
                TabletSkin.line(g, x[i], y[i], x[(i + 1) % 4], y[(i + 1) % 4], 1.9F, -16053493);
                TabletSkin.disc(g, x[i], y[i], 0.95F, -16053493);
            }

            int dark = -1676339947;
            int fill = 1006632959;
            Geom.quad(g, x[0], y[0], x[1], y[1], x[2], y[2], x[3], y[3], dark, dark, dark, dark);
            Geom.quad(g, x[0], y[0], x[1], y[1], x[2], y[2], x[3], y[3], fill, fill, fill, fill);

            for (int i = 0; i < 4; i++) {
                TabletSkin.line(g, x[i], y[i], x[(i + 1) % 4], y[(i + 1) % 4], 0.58F, -328966);
                TabletSkin.disc(g, x[i], y[i], 0.29F, -328966);
            }
        }
    }

    private static void arrow(GuiGraphics g, float x, float y, float ux, float uy, float s, int color) {
        float tx = x + ux * 3.5F * s;
        float ty = y + uy * 3.5F * s;
        float nx = x - ux * 2.5F * s;
        float ny = y - uy * 2.5F * s;
        float bx = x - ux * 4.0F * s;
        float by = y - uy * 4.0F * s;
        float wx = -uy * 2.75F * s;
        float wy = ux * 2.75F * s;
        TabletSkin.triangle(g, tx, ty, bx + wx, by + wy, nx, ny, color);
        TabletSkin.triangle(g, tx, ty, nx, ny, bx - wx, by - wy, color);
    }

    private void gridLabel(GuiGraphics g, String text, int x, int y) {
        TabletSkin.round(g, x, y, TabletSkin.measure(text, 6.5F, false) + 5.0F, 9.0F, 2.5F, -1778384896);
        TabletSkin.label(g, text, x + 2.5F, y + 4.5F, 6.5F, -5526613, 60.0F);
    }

    private void drawRoute(GuiGraphics g, TabletMapView m) {
        long now = Util.getMillis();
        boolean motion = this.library.motion;
        boolean free = this.mapFree(this.mouseX, this.mouseY);
        if (this.link == null && this.groups.size() > 1) {
            Player player = this.minecraft.player;

            for (int i = 0; i < this.groups.size(); i++) {
                StrikePlan.Group other = this.groups.get(i);
                if (i != this.active && !other.plan().target().isEmpty()) {
                    Vec3 from = this.groupStart(other).orElse(player == null ? Vec3.ZERO : player.position());
                    List<float[]> pts = new ArrayList<>();
                    pts.add(spot(m, from.x, from.z));

                    for (BlockPos p : other.plan().route()) {
                        pts.add(spot(m, p.getX() + 0.5, p.getZ() + 0.5));
                    }

                    BlockPos t = other.plan().target().get();
                    pts.add(spot(m, t.getX() + 0.5, t.getZ() + 0.5));

                    for (int j = 1; j < pts.size(); j++) {
                        dashes(g, pts.get(j - 1), pts.get(j), motion ? (float)(now % 3000L) / 3000.0F * 26.0F : 0.0F, -1275068417);
                    }

                    float[] end = pts.get(pts.size() - 1);
                    boolean over = free && near(end, this.mouseX, this.mouseY, 9.0F);
                    TabletSkin.disc(g, end[0], end[1], over ? 8.5F : 7.5F, -435154928);
                    TabletSkin.ring(g, end[0], end[1], over ? 8.2F : 7.2F, 1.0F, over ? -328966 : -1326386960);
                    TabletSkin.center(g, Integer.toString(i + 1), end[0], end[1] - 0.2F, 7.0F, over ? -328966 : -788529153, 12.0F);
                }
            }
        }

        if (this.hintSpot != null) {
            float[] s = spot(m, this.hintSpot.x, this.hintSpot.z);
            float u = motion ? (float)(now % 1200L) / 1200.0F : 0.5F;
            TabletSkin.ring(g, s[0], s[1], 11.0F + 9.0F * u, 1.3F, TabletSkin.alpha(-328966, 1.0F - u));
            TabletSkin.ring(g, s[0], s[1], 11.0F, 1.3F, -328966);
            this.hintSpot = null;
        }

        float[][] p = this.spots();
        if (p != null) {
            int count = p.length;
            int n = this.plan.route().size();
            float[] legs = new float[count];
            float total = 0.0F;

            for (int ix = 1; ix < count; ix++) {
                legs[ix] = (float)Math.hypot(p[ix][0] - p[ix - 1][0], p[ix][1] - p[ix - 1][1]);
                total += legs[ix];
            }

            float reveal = motion ? Anim.out((float)(now - this.routeAt) / 550.0F) : 1.0F;
            float shown = total * reveal;
            float run = 0.0F;

            for (int ix = 1; ix < count && run < shown; ix++) {
                float len = legs[ix];
                if (len >= 0.5F) {
                    float t = Math.min(1.0F, (shown - run) / len);
                    float ex = p[ix - 1][0] + (p[ix][0] - p[ix - 1][0]) * t;
                    float ey = p[ix - 1][1] + (p[ix][1] - p[ix - 1][1]) * t;
                    TabletSkin.line(g, p[ix - 1][0], p[ix - 1][1] + 0.5F, ex, ey + 0.5F, 3.6F, 771751936);
                    TabletSkin.line(g, p[ix - 1][0], p[ix - 1][1] + 0.5F, ex, ey + 0.5F, 2.6F, 1140850688);
                    TabletSkin.line(g, p[ix - 1][0], p[ix - 1][1], ex, ey, 2.5F, -2146957304);
                    TabletSkin.line(g, p[ix - 1][0], p[ix - 1][1], ex, ey, 1.0F, -328966);
                    if (t >= 1.0F && len >= 47.0F) {
                        float ux = (p[ix][0] - p[ix - 1][0]) / len;
                        float uy = (p[ix][1] - p[ix - 1][1]) / len;
                        float ax = p[ix - 1][0] + ux * len * 0.52F;
                        float ay = p[ix - 1][1] + uy * len * 0.52F;
                        arrow(g, ax, ay + 0.6F, ux, uy, 1.22F, 1711276032);
                        arrow(g, ax, ay, ux, uy, 1.0F, -328966);
                    }
                }

                run += len;
            }

            if (motion && reveal >= 1.0F && total > 6.0F) {
                float u = (float)(now % 5500L) / 5500.0F;
                float s0 = u * total;
                float s1 = Math.min(total, s0 + total * 0.007F);
                float a = u < 0.09F ? u / 0.09F : (u > 0.91F ? (1.0F - u) / 0.09F : 1.0F);
                run = 0.0F;

                for (int ix = 1; ix < count; ix++) {
                    float len = legs[ix];
                    float a0 = Math.max(s0, run);
                    float a1 = Math.min(s1, run + len);
                    if (len > 0.5F && a1 > a0) {
                        float ux = (p[ix][0] - p[ix - 1][0]) / len;
                        float uy = (p[ix][1] - p[ix - 1][1]) / len;
                        float half = (a1 - a0) / 2.0F;
                        g.pose().pushPose();
                        g.pose().translate(p[ix - 1][0] + ux * ((a0 + a1) / 2.0F - run), p[ix - 1][1] + uy * ((a0 + a1) / 2.0F - run), 0.0F);
                        g.pose().mulPose(Axis.ZP.rotation((float)Math.atan2(uy, ux)));
                        TabletSkin.glow(g, -half - 2.3F, -2.3F, half * 2.0F + 4.6F, 4.6F, 2.3F, 2.4F, TabletSkin.alpha(-328966, 0.5F * a));
                        TabletSkin.round(g, -half - 1.125F, -1.125F, half * 2.0F + 2.25F, 2.25F, 1.125F, TabletSkin.alpha(-328966, a));
                        g.pose().popPose();
                    }

                    run += len;
                }
            }

            int over = free && this.grab < 0 ? this.markAt(this.mouseX, this.mouseY) : -1;
            boolean plain = this.tool == TabletScreen.Tool.PAN && this.aimingPylon < 0 && this.move < 0;
            boolean onLeg = false;
            if (plain && free && over < 0 && this.grab < 0 && n < 16 && !this.map.panning()) {
                int leg = this.legAt(this.mouseX, this.mouseY);
                onLeg = leg >= 0;
                if (leg >= 0) {
                    TabletSkin.disc(g, this.legSpot[0], this.legSpot[1], 6.5F, -16053493);
                    TabletSkin.ring(g, this.legSpot[0], this.legSpot[1], 6.2F, 1.0F, -328966);
                    TabletSkin.icon(g, "plus", this.legSpot[0], this.legSpot[1], 8.0F, -328966);
                    List<Vec3> path = this.path();
                    this.mapHint = tr(
                        "ui.hint.insert", grouped(Math.round(Math.hypot(path.get(leg + 1).x - path.get(leg).x, path.get(leg + 1).z - path.get(leg).z)))
                    );
                }
            }

            if (count > 1 || this.plan.launch().isPresent()) {
                this.drawMark(g, 0, p[0][0], p[0][1], over == 0, now);
            }

            for (int ix = 1; ix <= n; ix++) {
                this.drawMark(g, ix, p[ix][0], p[ix][1], over == ix, now);
            }

            if (this.plan.target().isPresent()) {
                this.drawMark(g, n + 1, p[count - 1][0], p[count - 1][1], over == n + 1, now);
            }

            Stores.Spec spec = this.aimsShown() ? this.carrySpec() : null;

            for (int ix = 0; spec != null && ix < spec.pylons(); ix++) {
                BlockPos t = this.aimOf(ix);
                if (t != null) {
                    float[] s = spot(m, t.getX() + 0.5, t.getZ() + 0.5);
                    TabletSkin.disc(g, s[0], s[1], 8.5F, -435154928);
                    TabletSkin.ring(g, s[0], s[1], 8.2F, 1.0F, ix == this.aimingPylon ? -328966 : -5526613);
                    TabletSkin.icon(g, "flag", s[0], s[1], 9.0F, -328966);
                    this.tag(g, Integer.toString(ix + 1), s[0] + 13.0F, s[1] - 12.0F);
                }
            }

            boolean adding = plain
                && this.attacking()
                && over < 0
                && !onLeg
                && !this.map.panning()
                && this.ghostAt(this.mouseX, this.mouseY) < 0
                && (this.plan.target().isEmpty() || this.groups.size() < 12);
            if (adding) {
                this.mapHint = tr("ui.attack.hint", this.plan.target().isEmpty() ? this.active + 1 : this.groups.size() + 1);
            }

            if (free && this.grab < 0 && (!plain || adding)) {
                String sym = this.aimingPylon >= 0
                    ? "flag"
                    : (
                        this.move >= 0
                            ? "pin"
                            : (this.tool == TabletScreen.Tool.START ? "start" : (this.tool == TabletScreen.Tool.WAYPOINT ? "waypoint" : "end"))
                    );
                float bob = motion ? Anim.pulse(0.9F, 0.0F) : 0.5F;
                TabletSkin.ring(g, this.mouseX, this.mouseY, 10.0F + bob * 2.0F, 1.0F, TabletSkin.alpha(-328966, 0.75F - bob * 0.35F));
                TabletSkin.icon(g, sym, this.mouseX + 13, this.mouseY - 13, 11.0F, -328966);
            }
        }
    }

    private void pill(GuiGraphics g, float x, float y, float pw, float ph) {
        TabletSkin.shadow(g, x, y, pw, ph, pw / 2.0F, 0.7F);
        TabletSkin.card(g, x, y, pw, ph, pw / 2.0F, -200471283, -14013910);
        this.ui.hit(x, y, pw, ph, "", null);
    }

    private void drawMapChrome(GuiGraphics g) {
        int mh = this.h - 52;
        float x = 20.0F;
        float y = Math.round(52.0F + mh * 0.47F - pillH(8, 2) / 2.0F);
        float cx = x + 17.0F;
        float cy = y + 3.0F + 14.0F;
        this.pill(g, x, y, 34.0F, pillH(8, 2));
        boolean plain = this.aimingPylon < 0 && this.move < 0;
        this.ui.small(g, cx, cy, 28.0F, "pan", tr("ui.tool.pan"), plain && this.tool == TabletScreen.Tool.PAN, () -> this.pick(TabletScreen.Tool.PAN));
        this.ui
            .small(
                g,
                cx,
                cy + 31.0F,
                28.0F,
                "start",
                tr("ui.tool.start"),
                plain && this.tool == TabletScreen.Tool.START,
                this.pairedMunition() != null ? null : () -> this.pick(TabletScreen.Tool.START)
            );
        this.ui
            .small(
                g,
                cx,
                cy + 62.0F,
                28.0F,
                "waypoint",
                tr("ui.tool.waypoint"),
                plain && this.tool == TabletScreen.Tool.WAYPOINT,
                () -> this.pick(TabletScreen.Tool.WAYPOINT)
            );
        this.ui
            .small(
                g,
                cx,
                cy + 93.0F,
                28.0F,
                "end",
                tr("ui.tool.target"),
                plain && this.tool == TabletScreen.Tool.TARGET,
                () -> this.pick(TabletScreen.Tool.TARGET)
            );
        float ry = cy + 93.0F + 15.5F + 4.5F;
        Ui.rect(g, x + 9.0F, ry, x + 34.0F - 9.0F, ry + 0.6F, -14013910, 0);
        cy += 9.0F;
        this.ui.small(g, cx, cy + 124.0F, 28.0F, "undo", tr("ui.tool.undo"), false, this.undo.isEmpty() ? null : () -> this.restore(this.undo, this.redo));
        this.ui.small(g, cx, cy + 155.0F, 28.0F, "redo", tr("ui.tool.redo"), false, this.redo.isEmpty() ? null : () -> this.restore(this.redo, this.undo));
        boolean any = this.plan.launch().isPresent() || !this.plan.route().isEmpty() || this.plan.target().isPresent();
        this.ui.small(g, cx, cy + 186.0F, 28.0F, "trash", tr("route_clear"), false, any ? this::clearRoute : null);
        ry = cy + 186.0F + 15.5F + 4.5F;
        Ui.rect(g, x + 9.0F, ry, x + 34.0F - 9.0F, ry + 0.6F, -14013910, 0);
        cy += 9.0F;
        this.layersY = cy + 217.0F;
        this.ui.small(g, cx, this.layersY, 28.0F, "stack", tr("ui.layers"), pop == TabletScreen.Page.LAYERS, () -> this.toggle(TabletScreen.Page.LAYERS));
        x = this.panelX - 20 - 34;
        cx = x + 17.0F;
        cy = this.stationY + 3.0F + 14.0F;
        this.pill(g, x, this.stationY, 34.0F, pillH(4, 1));
        this.ui.small(g, cx, cy, 28.0F, "tower", tr("posts"), pop == TabletScreen.Page.POSTS, () -> this.toggle(TabletScreen.Page.POSTS));
        this.ui
            .small(
                g,
                cx,
                cy + 31.0F,
                28.0F,
                "ramps",
                tr("ui.ramps.title"),
                this.side == TabletScreen.Page.RAMPS,
                () -> this.open(this.side == TabletScreen.Page.RAMPS ? TabletScreen.Page.PLAN : TabletScreen.Page.RAMPS)
            );
        ry = cy + 31.0F + 15.5F + 4.5F;
        Ui.rect(g, x + 9.0F, ry, x + 34.0F - 9.0F, ry + 0.6F, -14013910, 0);
        cy += 9.0F;
        this.ui.small(g, cx, cy + 62.0F, 28.0F, "me", tr("center_me"), false, this::lookAtMe);
        this.ui
            .small(
                g,
                cx,
                cy + 93.0F,
                28.0F,
                "focus",
                tr("center_target"),
                false,
                this.plan.target().isEmpty() ? null : () -> this.lookAt(this.plan.target().get().getX() + 0.5, this.plan.target().get().getZ() + 0.5)
            );
        y = this.h - 20 - pillH(3, 1);
        cy = y + 3.0F + 14.0F;
        this.pill(g, x, y, 34.0F, pillH(3, 1));
        this.ui.small(g, cx, cy, 28.0F, "plus", tr("ui.tool.zoom_in"), false, () -> this.zoom(1.0));
        this.ui.small(g, cx, cy + 31.0F, 28.0F, "minus", tr("ui.tool.zoom_out"), false, () -> this.zoom(-1.0));
        ry = cy + 31.0F + 15.5F + 4.5F;
        Ui.rect(g, x + 9.0F, ry, x + 34.0F - 9.0F, ry + 0.6F, -14013910, 0);
        this.ui.small(g, cx, cy + 62.0F + 9.0F, 28.0F, "full", tr("ui.tool.fit"), false, this::fit);
        float ny = 87.0F;
        TabletSkin.shadow(g, x, ny - 17.0F, 34.0F, 34.0F, 17.0F, 0.7F);
        TabletSkin.card(g, x, ny - 17.0F, 34.0F, 34.0F, 17.0F, -200471283, -14013910);
        this.ui.hit(x, ny - 17.0F, 34.0F, 34.0F, tr("center_me"), this::lookAtMe);
        TabletSkin.center(g, "N", cx, ny - 7.5F, 6.6F, -328966, 10.0F);
        TabletSkin.triangle(g, cx, ny - 2.5F, cx - 4.0F, ny + 8.0F, cx, ny + 5.4F, -328966);
        TabletSkin.triangle(g, cx, ny - 2.5F, cx + 4.0F, ny + 8.0F, cx, ny + 5.4F, -5526613);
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
        TabletSkin.strong(g, tr("ui.scale", grouped(blocks)), bx + len + 7.0F, by - 2.5F, 7.8F, -328966, 90.0F);
        boolean inside = this.mapFree(this.mouseX, this.mouseY);
        BlockPos at = inside ? this.map.blockAt(this.mouseX, this.mouseY) : this.map.blockAt(this.panelX / 2.0, 52.0 + mh / 2.0);
        TabletSkin.label(g, "X", bx, this.h - 21, 7.4F, -9671572, 10.0F);
        TabletSkin.strong(g, Integer.toString(at.getX()), bx + 9.0F, this.h - 21, 7.6F, inside ? -2171170 : -5526613, 44.0F);
        TabletSkin.label(g, "Z", bx + 58.0F, this.h - 21, 7.4F, -9671572, 10.0F);
        TabletSkin.strong(g, Integer.toString(at.getZ()), bx + 67.0F, this.h - 21, 7.6F, inside ? -2171170 : -5526613, 44.0F);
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
        this.ui
            .small(
                g,
                fx,
                cy,
                27.0F,
                "full",
                tr("ui.fullscreen"),
                false,
                () -> this.minecraft.options.fullscreen().set(!(Boolean)this.minecraft.options.fullscreen().get())
            );
        TabletSkin.ring(g, fx - 36.0F, cy, 14.4F, 0.7F, -13619152);
        this.ui
            .small(
                g,
                fx - 36.0F,
                cy,
                27.0F,
                "gear",
                tr("ui.prefs"),
                pop == TabletScreen.Page.PREFS || pop == TabletScreen.Page.HELP,
                () -> this.toggle(TabletScreen.Page.PREFS)
            );
        String clock = this.minecraft.level == null ? "" : TabletLog.time(this.minecraft.level.getDayTime());
        float clockW = TabletSkin.measure(clock, 9.4F, true);
        float rightEdge = fx - 62.0F - clockW - 26.0F;
        List<TabletScreen.Tab> tabs = new ArrayList<>();
        int live = (int)ClientTracks.tracks().stream().filter(txx -> txx.state() != GuidedMunition.State.DETONATED.ordinal()).count();
        tabs.add(new TabletScreen.Tab(null, "map", tr("ui.nav.map"), 0, () -> {
            this.closePop();
            this.open(TabletScreen.Page.PLAN);
        }));
        tabs.add(
            new TabletScreen.Tab(TabletScreen.Page.SQUAD, "squad", tr("ui.nav.squad"), SquadClient.members().size(), () -> this.toggle(TabletScreen.Page.SQUAD))
        );
        if (this.link == null) {
            tabs.add(new TabletScreen.Tab(TabletScreen.Page.ATTACK, "attack", tr("attack"), this.groups.size() > 1 ? this.groups.size() : 0, () -> {
                this.closePop();
                this.pick(TabletScreen.Tool.PAN);
                this.open(this.side == TabletScreen.Page.ATTACK ? TabletScreen.Page.PLAN : TabletScreen.Page.ATTACK);
            }));
        }

        tabs.add(new TabletScreen.Tab(TabletScreen.Page.AIR, "drone", tr("ui.nav.air"), live, () -> this.toggle(TabletScreen.Page.AIR)));
        tabs.add(new TabletScreen.Tab(TabletScreen.Page.PLANS, "bookmark", tr("ui.nav.plans"), 0, () -> this.toggle(TabletScreen.Page.PLANS)));
        tabs.add(
            new TabletScreen.Tab(
                TabletScreen.Page.LOG,
                "log",
                tr("log"),
                pop != TabletScreen.Page.LOG && ClientKillLog.unseen() ? -1 : 0,
                () -> this.toggle(TabletScreen.Page.LOG)
            )
        );
        float left = wide ? 118.0F : 12.0F;
        float set = 1.0F;
        float[] widths = new float[tabs.size()];
        boolean clockShown = true;
        boolean tried = false;

        float size;
        float pad;
        float total;
        while (true) {
            size = 9.2F * set;
            pad = 10.0F * set;
            total = 0.0F;

            for (int i = 0; i < widths.length; i++) {
                TabletScreen.Tab t = tabs.get(i);
                widths[i] = pad * 2.0F
                    + size * 1.35F
                    + 4.0F
                    + TabletSkin.measure(t.title, size, true)
                    + (t.badge > 0 ? size * 1.5F + 3.0F : (t.badge < 0 ? 7.0F : 0.0F));
                total += widths[i];
            }

            float fit = (rightEdge - left - 16.0F) / total;
            if (fit >= 1.0F) {
                break;
            }

            if (set > 0.74F) {
                set = tried ? 0.74F : Math.max(0.74F, fit);
                tried = true;
            } else {
                if (!clockShown) {
                    break;
                }

                clockShown = false;
                rightEdge = fx - 56.0F;
                set = 1.0F;
                tried = false;
            }
        }

        if (clockShown) {
            TabletSkin.text(g, clock, fx - 62.0F, cy - 0.3F, 9.4F, -328966, 1.0F, 80.0F, true);
            TabletSkin.icon(g, "bars", fx - 62.0F - clockW - 10.0F, cy, 10.0F, -2171170);
        }

        float x0 = Mth.clamp((this.w - total) / 2.0F, left + 8.0F, Math.max(left + 8.0F, rightEdge - 8.0F - total));
        TabletSkin.card(g, x0 - 4.0F, cy - 16.0F, total + 8.0F, 32.0F, 16.0F, -15921907, -14277082);
        int on = 0;

        for (int i = 0; i < tabs.size(); i++) {
            TabletScreen.Page page = tabs.get(i).page;
            if (page != null && (pop == page || pop == null && page == TabletScreen.Page.ATTACK && this.side == TabletScreen.Page.ATTACK)) {
                on = i;
            }
        }

        float onX = x0;

        for (int ix = 0; ix < on; ix++) {
            onX += widths[ix];
        }

        float ax = this.library.motion ? Anim.toward("tablet.nav.x", onX, 20.0F) : onX;
        float aw = this.library.motion ? Anim.toward("tablet.nav.w", widths[on], 20.0F) : widths[on];
        float tx = x0;
        boolean[] hover = new boolean[tabs.size()];

        for (int ix = 0; ix < tabs.size(); ix++) {
            TabletScreen.Tab t = tabs.get(ix);
            hover[ix] = this.ui.hit(tx, cy - 14.0F, widths[ix], 28.0F, "", t.press);
            float lit = Anim.toward("tablet.nav" + ix, hover[ix] && ix != on ? 1.0F : 0.0F, 16.0F);
            if (lit > 0.01F) {
                TabletSkin.round(g, tx, cy - 13.0F, widths[ix], 26.0F, 13.0F, TabletSkin.alpha(-14737633, lit));
            }

            if (t.page != null) {
                this.tabX[t.page.ordinal()] = tx + widths[ix] / 2.0F;
            }

            tx += widths[ix];
        }

        TabletSkin.round(g, ax, cy - 13.0F, aw, 26.0F, 13.0F, -328966);
        tx = x0;

        for (int ix = 0; ix < tabs.size(); ix++) {
            TabletScreen.Tab txx = tabs.get(ix);
            float under = Mth.clamp((Math.min(ax + aw, tx + widths[ix]) - Math.max(ax, tx)) / widths[ix], 0.0F, 1.0F);
            int ink = Anim.mix(hover[ix] ? -328966 : -2171170, -16185079, under);
            float ixx = tx + pad + size * 0.67F;
            float bounce = this.ui.bounce(tx, cy - 14.0F, widths[ix], 28.0F);
            TabletSkin.icon(g, txx.sym, ixx, cy, size * 1.35F * bounce, ink);
            float lx = tx + pad + size * 1.35F + 4.0F;
            float tw = TabletSkin.measure(txx.title, size, true);
            TabletSkin.strong(g, txx.title, lx, cy - 0.3F, size, ink, tw + 1.0F);
            if (txx.badge > 0) {
                float bx = lx + tw + 3.0F + size * 0.75F;
                TabletSkin.disc(g, bx, cy, size * 0.72F, Anim.mix(-14013910, -14935012, under));
                TabletSkin.center(g, Integer.toString(txx.badge), bx, cy - 0.2F, size * 0.74F, Anim.mix(-2171170, -328966, under), size * 1.3F);
            } else if (txx.badge < 0) {
                TabletSkin.disc(g, lx + tw + 5.0F, cy - 4.0F, 1.8F, TabletSkin.alpha(-328966, this.library.motion ? Anim.pulse(1.4F, 0.3F) : 1.0F));
            }

            tx += widths[ix];
        }
    }

    private static List<String> wrap(String s, float size, float width) {
        List<String> out = new ArrayList<>();
        String line = "";

        for (String word : s.split(" ")) {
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

        return out;
    }

    private void head(TabletScreen.Flow f, String title, @Nullable Runnable back, @Nullable Runnable close) {
        float top = f.row(28.0F);
        float tx = f.x;
        if (back != null) {
            this.ui.small(f.g, f.x + 8.0F, top + 12.0F, 20.0F, "left", "", false, back);
            tx += 23.0F;
        }

        TabletSkin.strong(f.g, title, tx, top + 12.0F, 13.5F, -328966, f.w - (tx - f.x) - 30.0F);
        if (close != null) {
            this.ui.small(f.g, f.x + f.w - 8.0F, top + 12.0F, 19.0F, "close", "", false, close);
        }
    }

    private void entry(GuiGraphics g, int id, float x, float y, float bw, float bh, String hint) {
        boolean on = this.field == id;
        this.ui.hit(x, y, bw, bh, "", () -> this.field = id);
        TabletSkin.card(g, x, y, bw, bh, 6.0F, on ? -15395563 : -16185079, on ? -5526613 : -13619152);
        String s = this.typed[id].toString();
        TabletSkin.label(g, s.isEmpty() && !on ? hint : s, x + 8.0F, y + bh / 2.0F - 0.3F, 8.8F, s.isEmpty() ? -9671572 : -328966, bw - 16.0F);
        if (on && Util.getMillis() % 1000L < 520L) {
            float cx = x + 8.0F + Math.min(bw - 16.0F, TabletSkin.measure(s, 8.8F, false)) + 1.0F;
            Ui.rect(g, cx, y + 5.0F, cx + 0.7F, y + bh - 5.0F, -328966, 0);
        }
    }

    private void checkbox(GuiGraphics g, float cx, float cy, boolean on) {
        TabletSkin.card(g, cx - 6.5F, cy - 6.5F, 13.0F, 13.0F, 4.0F, on ? -328966 : -16185079, on ? -328966 : -11908534);
        if (on) {
            TabletSkin.icon(g, "check", cx, cy, 10.0F, -16185079);
        }
    }

    private boolean pressRow(TabletScreen.Flow f, float top, float tall, String key, Runnable press) {
        boolean hover = this.ui.hit(f.x - 6.0F, top, f.w + 12.0F, tall, "", press);
        float lit = Anim.toward("tablet.row." + key, hover ? 1.0F : 0.0F, 16.0F);
        if (lit > 0.01F) {
            TabletSkin.round(f.g, f.x - 6.0F, top + 0.5F, f.w + 12.0F, tall - 1.0F, 6.0F, TabletSkin.alpha(-15198184, lit));
        }

        return hover;
    }

    private void drawSide(GuiGraphics g) {
        Ui.rect(g, this.panelX, 52.0F, this.w, this.h, -16185079, 0);
        Ui.rect(g, this.panelX, 52.0F, this.panelX + 0.5F, this.h, -14803426, 0);
        this.ui.hit(this.panelX, 52.0F, this.w - this.panelX, this.h - 52, "", null);
        TabletScreen.Flow f = new TabletScreen.Flow(g, this.panelX + 16, 66.0F, this.w - this.panelX - 32, this.side, this.sideAt, 1.0F);
        switch (this.side) {
            case MODELS:
                this.pageModels(f);
                break;
            case OPTIONS:
                this.pageOptions(f);
                break;
            case ATTACK:
                this.pageAttack(f);
                break;
            case RAMPS:
                this.pageRamps(f);
                break;
            case POINT:
                this.pagePoint(f);
                break;
            default:
                this.pagePlan(f);
        }

        f.finish();
    }

    private MunitionTypes shownType() {
        GuidedMunition paired = this.pairedMunition();
        if (paired != null) {
            return MunitionTypes.shown(paired);
        } else {
            List<GuidedMunition> ramps = this.chosenRamps();
            return ramps.isEmpty() ? MunitionTypes.byId(this.plan.munition()) : MunitionTypes.shown(ramps.get(0));
        }
    }

    private void choose(MunitionTypes type) {
        if (this.modelsAdd) {
            this.modelsAdd = false;
            this.open(this.modelsBack);
            this.addGroupOf(type);
        } else {
            rampsChosen.clear();
            this.updatePlan(this.plan.withMunition(type.id));
            this.open(this.modelsBack);
        }
    }

    private void cycle(int by) {
        int i = TabletSkin.TYPES.indexOf(MunitionTypes.byId(this.plan.munition()));
        rampsChosen.clear();
        this.updatePlan(this.plan.withMunition(TabletSkin.TYPES.get(Math.floorMod((i < 0 ? 0 : i) + by, TabletSkin.TYPES.size())).id));
    }

    private void altitudeRow(TabletScreen.Flow f) {
        GuiGraphics g = f.g;
        float top = f.row(36.0F);
        boolean jet = this.inventoryJet();
        int alt = jet ? inventoryJetAltitude : Math.max(this.plan.altitude(), this.altitudeFloor());
        TabletSkin.icon(g, "alt", f.x + 5.0F, top + 9.0F, 10.5F, -5526613);
        TabletSkin.label(g, tr("ui.altitude"), f.x + 16.0F, top + 9.0F, 9.2F, -2171170, f.w - 76.0F);
        TabletSkin.text(g, tr("altitude_value", alt), f.x + f.w, top + 9.0F, 9.6F, -328966, 1.0F, 58.0F, true);
        this.ui.slider(g, f.x + 3.0F, top + 25.0F, f.w - 6.0F, jet ? (alt - 250) / 750.0 : this.altitude01(), v -> {
            if (jet) {
                inventoryJetAltitude = jetAltitudeOf(v);
            } else {
                this.plan = this.plan.withAltitude(this.altitudeOf(v));
            }
        }, this::save);
    }

    private void countRow(TabletScreen.Flow f) {
        GuiGraphics g = f.g;
        float top = f.row(30.0F);
        MissionPlan.Salvo s = this.plan.salvo();
        boolean fixed = this.link != null || !this.chosenRamps().isEmpty() || !chosenBallistic().isEmpty();
        int count = fixed ? this.launchCount() : s.count();
        int max = this.maxCount();
        TabletSkin.icon(g, "stack", f.x + 5.0F, top + 15.0F, 10.5F, -5526613);
        TabletSkin.label(g, tr("ui.count"), f.x + 16.0F, top + 15.0F, 9.2F, -2171170, f.w - 92.0F);
        this.ui
            .step(
                g,
                f.x,
                top + 15.0F,
                f.w,
                Integer.toString(count),
                !fixed && count > 1 ? () -> this.salvo(count - 1, s.delay(), s.interval()) : null,
                !fixed && count < max ? () -> this.salvo(count + 1, s.delay(), s.interval()) : null
            );
    }

    private void pagePlan(TabletScreen.Flow f) {
        GuiGraphics g = f.g;
        boolean many = this.link == null && this.groups.size() > 1;
        float top = f.row(28.0F);
        String title = many ? tr("ui.group", this.active + 1, this.groups.size()) : tr("ui.plan");
        TabletSkin.strong(g, title, f.x, top + 12.0F, 13.5F, -328966, f.w - 104.0F);
        if (many) {
            float ax = f.x + Math.min(f.w - 104.0F, TabletSkin.measure(title, 13.5F, true)) + 13.0F;
            this.ui.small(g, ax, top + 12.5F, 17.0F, "left", "", false, () -> this.select(Math.floorMod(this.active - 1, this.groups.size())));
            this.ui.small(g, ax + 18.0F, top + 12.5F, 17.0F, "right", "", false, () -> this.select(Math.floorMod(this.active + 1, this.groups.size())));
        }

        boolean noTarget = this.plan.target().isEmpty();
        boolean stocked = this.launchCount() > 0;
        int near = !noTarget && stocked ? this.tooNear() : 0;
        boolean ready = !noTarget && stocked && near == 0;
        String state = noTarget ? tr("ui.no_target") : (!stocked ? tr("ui.no_ammo") : (near > 0 ? tr("ui.too_close", near) : tr("ui.ready")));
        float sw = Math.min(64.0F, TabletSkin.measure(state, 8.0F, false));
        TabletSkin.right(g, state, f.x + f.w, top + 12.5F, 8.0F, ready ? -328966 : -5526613, 64.0F);
        TabletSkin.disc(
            g, f.x + f.w - sw - 6.0F, top + 12.5F, 2.0F, ready ? TabletSkin.alpha(-328966, this.library.motion ? Anim.pulse(0.6F, 0.45F) : 1.0F) : -9671572
        );
        MunitionTypes limited = this.limitedType();
        int foot = limited != null ? 122 : 100;
        f.scroll(this.h - foot);
        MunitionTypes shown = this.shownType();
        List<GuidedMunition> ramps = this.chosenRamps();
        boolean pick = this.link == null && ramps.isEmpty();
        float ch = Mth.clamp(f.w * 0.42F, 80.0F, 100.0F);
        top = f.row(ch + 9.0F);
        float slide = 0.0F;
        if (f.seen(top, ch)) {
            boolean hover = this.ui.hit(f.x, top, f.w, ch, "", pick ? () -> this.models(TabletScreen.Page.PLAN) : null);
            if (TabletSkin.TYPES.contains(shown)) {
                slide = this.carousel.draw(g, shown, Math.round(f.x), Math.round(top), Math.round(f.w), Math.round(ch), this.k, this.library.motion, hover);
            } else {
                TabletSkin.card(g, f.x, top, f.w, ch, 8.0F, -15527149, -14540254);
                g.pose().pushPose();
                g.pose().translate(f.x + f.w / 2.0F - 24.0F, top + ch / 2.0F - 24.0F, 0.0F);
                g.pose().scale(3.0F, 3.0F, 1.0F);
                g.renderItem(MunitionPicker.icon(shown), 0, 0);
                g.pose().popPose();
            }

            if (pick) {
                TabletSkin.disc(g, f.x + 15.0F, top + ch / 2.0F, 9.5F, -804451059);
                this.ui.small(g, f.x + 15.0F, top + ch / 2.0F, 19.0F, "left", "", false, () -> this.cycle(-1));
                TabletSkin.disc(g, f.x + f.w - 15.0F, top + ch / 2.0F, 9.5F, -804451059);
                this.ui.small(g, f.x + f.w - 15.0F, top + ch / 2.0F, 19.0F, "right", "", false, () -> this.cycle(1));
            }
        }

        top = f.row(34.0F);
        String name = this.link != null && this.pairedMunition() == null ? Component.translatable(this.link.nameKey()).getString() : shortName(shown);
        float seenName = 1.0F - Math.min(1.0F, Math.abs(slide) * 1.6F);
        float nw = Math.min(f.w - 62.0F, TabletSkin.measure(name, 16.0F, true));
        TabletSkin.strong(g, name, f.x - slide * 16.0F, top + 11.0F, 16.0F, TabletSkin.alpha(-328966, seenName), f.w - 62.0F);
        if (pick) {
            TabletSkin.icon(g, "down", f.x + nw + 9.0F, top + 12.0F, 9.0F, TabletSkin.alpha(-5526613, seenName));
            this.ui.hit(f.x, top, nw + 18.0F, 22.0F, "", () -> this.models(TabletScreen.Page.PLAN));
            int index = TabletSkin.TYPES.indexOf(shown);
            if (index >= 0) {
                TabletSkin.right(g, two(index + 1) + " / " + two(TabletSkin.TYPES.size()), f.x + f.w, top + 12.0F, 7.8F, -5526613, 50.0F);
            }
        }

        String under = !ramps.isEmpty()
            ? tr("ui.from_ramps", ramps.size())
            : (this.link != null ? tr("paired_site") : (this.creative() ? tr("ui.cat." + shown.group().id) : tr("in_stock", this.available(shown))));
        TabletSkin.label(g, under, f.x, top + 26.0F, 7.8F, -9671572, f.w);
        f.divider();
        this.altitudeRow(f);
        this.countRow(f);
        f.divider();
        top = f.row(24.0F);
        this.pressRow(f, top, 24.0F, "options", () -> this.open(TabletScreen.Page.OPTIONS));
        TabletSkin.icon(g, "tune", f.x + 5.0F, top + 12.0F, 10.5F, -5526613);
        TabletSkin.label(g, tr("ui.options"), f.x + 16.0F, top + 12.0F, 9.2F, -2171170, f.w - 34.0F);
        TabletSkin.icon(g, "right", f.x + f.w - 5.0F, top + 12.0F, 9.0F, -5526613);
        f.divider();
        top = f.row(27.0F);
        TabletSkin.strong(g, tr("ui.route"), f.x, top + 13.0F, 11.0F, -328966, f.w - 100.0F);
        String add = tr("ui.add_point");
        float bw = Math.min(f.w - 66.0F, TabletSkin.measure(add, 7.8F, true) + 30.0F);
        this.ui.button(g, f.x + f.w - bw, top + 4.0F, bw, 18.0F, "plus", add, false, () -> this.pick(TabletScreen.Tool.WAYPOINT));
        int n = this.plan.route().size();

        for (int i = 0; i <= n + 1; i++) {
            int index = i;
            top = f.row(25.0F);
            if (f.seen(top, 25.0F)) {
                Optional<BlockPos> at = this.markPos(i);
                float mx = f.x + 9.0F;
                float cy = top + 12.5F;
                this.pressRow(f, top, 25.0F, "route" + i, () -> {
                    if (this.markPos(index).isPresent()) {
                        this.lookAt(this.markPos(index).get().getX() + 0.5, this.markPos(index).get().getZ() + 0.5);
                    } else if (index == 0) {
                        this.lookAtMe();
                    } else {
                        this.pick(TabletScreen.Tool.TARGET);
                    }
                });
                if (i <= n) {
                    Ui.rect(g, mx - 0.3F, cy + 9.0F, mx + 0.3F, cy + 16.0F, -13619152, 0);
                }

                if (i == 0) {
                    TabletSkin.disc(g, mx, cy, 7.5F, -328966);
                    TabletSkin.icon(g, "start", mx, cy, 9.5F, -16185079);
                } else if (i == n + 1) {
                    TabletSkin.disc(g, mx, cy, 7.5F, at.isPresent() ? -328966 : -13619152);
                    TabletSkin.icon(g, "end", mx, cy, 10.0F, at.isPresent() ? -16185079 : -5526613);
                } else {
                    TabletSkin.ring(g, mx, cy, 7.0F, 1.0F, -2171170);
                    TabletSkin.center(g, two(i), mx, cy - 0.2F, 6.4F, -328966, 11.0F);
                }

                TabletSkin.label(g, this.markName(i), f.x + 23.0F, cy - 0.3F, 9.2F, !at.isPresent() && i != 0 ? -5526613 : -328966, f.w - 23.0F - 112.0F);
                float r = f.x + f.w;
                if (at.isPresent()) {
                    TabletSkin.label(g, "X", r - 108.0F, cy, 7.2F, -9671572, 8.0F);
                    TabletSkin.right(g, Integer.toString(at.get().getX()), r - 66.0F, cy, 8.0F, -2171170, 34.0F);
                    TabletSkin.label(g, "Z", r - 60.0F, cy, 7.2F, -9671572, 8.0F);
                    TabletSkin.right(g, Integer.toString(at.get().getZ()), r - 18.0F, cy, 8.0F, -2171170, 34.0F);
                    this.ui.small(g, r - 6.0F, cy, 16.0F, "pin", "", false, () -> this.openPoint(index));
                } else {
                    TabletSkin.right(g, tr(i == 0 ? "ui.from_me" : "ui.not_set"), r - 2.0F, cy, 8.0F, -9671572, 90.0F);
                }
            }
        }

        f.endScroll();
        float fy = this.h - foot + 2;
        TabletSkin.rule(g, f.x, fy, f.x + f.w, -14803426);
        List<Vec3> pts = this.path();
        double length = 0.0;

        for (int ix = 1; ix < pts.size(); ix++) {
            length += Math.hypot(pts.get(ix).x - pts.get(ix - 1).x, pts.get(ix).z - pts.get(ix - 1).z);
        }

        double speed = !ramps.isEmpty()
            ? MunitionTypes.shown(ramps.get(0)).speed
            : (this.link == null ? (this.inventoryJet() ? inventoryJetSpeed / 3.6 : MunitionTypes.byId(this.plan.munition()).speed) : this.linkedType().speed);
        int secs = (int)Math.ceil(length / Math.max(0.1, speed));
        TabletSkin.label(g, tr("sum.distance"), f.x, fy + 13.0F, 7.8F, -5526613, f.w / 2.0F);
        TabletSkin.right(g, tr("ui.time"), f.x + f.w, fy + 13.0F, 7.8F, -5526613, f.w / 2.0F);
        TabletSkin.strong(g, noTarget ? "—" : tr("altitude_value", grouped(Math.round(length))), f.x, fy + 28.0F, 12.0F, -328966, f.w / 2.0F);
        TabletSkin.text(
            g, noTarget ? "—" : String.format(Locale.ROOT, "%02d:%02d", secs / 60, secs % 60), f.x + f.w, fy + 28.0F, 12.0F, -328966, 1.0F, f.w / 2.0F, true
        );
        if (limited != null) {
            this.limitRow(g, f.x, this.h - 65, f.w, LaunchPayload.minRange(limited, rangeFree), LaunchPayload.limited(limited));
        }

        int count = this.launchCount();
        this.ui.button(g, f.x, this.h - 52, f.w, 36.0F, "launch", count > 1 ? tr("launch_n", count) : tr("launch"), true, this::launch);
    }

    @Nullable
    private MunitionTypes limitedType() {
        if (!chosenBallistic().isEmpty()) {
            return null;
        } else {
            MunitionTypes sent = this.sentType();
            return !LaunchPayload.limited(sent) && sent.group() != MunitionTypes.Group.BALLISTIC ? null : sent;
        }
    }

    private int tooNear() {
        if (!this.plan.target().isEmpty() && chosenBallistic().isEmpty()) {
            Vec3 target = Vec3.atBottomCenterOf((Vec3i)this.plan.target().get());
            List<GuidedMunition> ramps = this.chosenRamps();
            if (!ramps.isEmpty()) {
                return ramps.stream().anyMatch(m -> !LaunchPayload.tooClose(MunitionTypes.of(m), m.position(), target, rangeFree))
                    ? 0
                    : ramps.stream().mapToInt(m -> LaunchPayload.minRange(MunitionTypes.of(m), rangeFree)).max().orElse(200);
            } else {
                MunitionTypes sent = this.sentType();
                List<Vec3> path = this.path();
                return !path.isEmpty() && LaunchPayload.tooClose(sent, path.get(0), target, rangeFree) ? LaunchPayload.minRange(sent, rangeFree) : 0;
            }
        } else {
            return 0;
        }
    }

    private void limitRow(GuiGraphics g, float x, float cy, float rw, int least, boolean can) {
        Runnable flip = can ? () -> rangeFree = !rangeFree : null;
        this.ui.hit(x - 6.0F, cy - 10.0F, rw + 12.0F, 20.0F, tr(can ? "limit.hint" : "ui.limit.fixed"), flip);
        TabletSkin.icon(g, "focus", x + 5.0F, cy, 10.5F, can ? -5526613 : -9671572);
        TabletSkin.label(g, tr("ui.limit"), x + 16.0F, cy, 9.2F, can ? -2171170 : -9671572, rw - 16.0F - 92.0F);
        TabletSkin.right(g, tr("ui.limit.from", least), x + rw - 32.0F, cy, 8.0F, can && rangeFree ? -328966 : -5526613, 58.0F);
        if (can) {
            this.ui.toggle(g, x + rw, cy, "limit", rangeFree, flip);
        } else {
            TabletSkin.round(g, x + rw - 24.0F, cy - 6.5F, 24.0F, 13.0F, 6.5F, -15132391);
            TabletSkin.disc(g, x + rw - 17.5F, cy, 4.5F, -13092808);
        }
    }

    private static List<MunitionTypes> offered() {
        List<MunitionTypes> out = new ArrayList<>(MunitionTypes.ALL);

        for (MunitionTypes t : MunitionTypes.EXTRA) {
            out.add(t == MunitionTypes.FP1 ? out.indexOf(MunitionTypes.FP2) : out.size(), t);
        }

        return out;
    }

    private void pageModels(TabletScreen.Flow f) {
        GuiGraphics g = f.g;
        this.head(f, tr(this.modelsAdd ? "ui.attack.add" : "ui.models"), () -> this.open(this.modelsBack), null);
        float top = f.row(28.0F);
        this.entry(g, 1, f.x, top + 1.0F, f.w, 22.0F, tr("ui.search"));
        top = f.row(22.0F);
        float cx = f.x;
        List<MunitionTypes.Group> cats = new ArrayList<>();
        cats.add(null);
        cats.addAll(List.of(MunitionTypes.Group.values()));

        for (MunitionTypes.Group cat : cats) {
            String title = cat == null ? tr("ui.all") : tr("ui.cat." + cat.id);
            float cw = TabletSkin.measure(title, 8.0F, true) + 14.0F;
            if (cx + cw > f.x + f.w + 1.0F) {
                top = f.row(20.0F);
                cx = f.x;
            }

            cx += this.ui.chip(g, cx, top + 1.0F, 17.0F, title, this.category == cat, () -> {
                this.category = cat;
                this.scroll[TabletScreen.Page.MODELS.ordinal()] = 0.0F;
            }) + 4.0F;
        }

        f.row(4.0F);
        f.scroll(this.h - 12);
        String q = this.typed[1].toString().trim().toLowerCase(Locale.ROOT);
        MunitionTypes current = MunitionTypes.byId(this.plan.munition());
        int listed = 0;

        for (MunitionTypes t : offered()) {
            if ((this.category == null || t.group() == this.category)
                && (
                    q.isEmpty()
                        || t.id.contains(q)
                        || shortName(t).toLowerCase(Locale.ROOT).contains(q)
                        || t.item().getDescription().getString().toLowerCase(Locale.ROOT).contains(q)
                )) {
                listed++;
                top = f.row(42.0F);
                if (f.seen(top, 42.0F)) {
                    boolean on = !this.modelsAdd && t == current;
                    boolean hover = this.ui.hit(f.x, top + 2.0F, f.w, 38.0F, "", () -> this.choose(t));
                    float lit = Anim.toward("tablet.model." + t.id, hover ? 1.0F : 0.0F, 16.0F);
                    TabletSkin.card(
                        g,
                        f.x,
                        top + 2.0F,
                        f.w,
                        38.0F,
                        8.0F,
                        Anim.mix(on ? -15263977 : -16185079, -15000805, lit),
                        on ? -2171170 : Anim.mix(-14803426, -11908534, lit)
                    );
                    int have = this.available(t);
                    TabletSkin.thumbnail(g, t, f.x + 32.0F, top + 21.0F, 54.0F, have > 0 ? -1 : -8618884);
                    TabletSkin.strong(g, shortName(t), f.x + 64.0F, top + 15.0F, 9.6F, have > 0 ? -328966 : -5526613, f.w - 64.0F - 36.0F);
                    TabletSkin.label(g, tr("ui.cat." + t.group().id), f.x + 64.0F, top + 28.0F, 7.4F, -9671572, f.w - 64.0F - 36.0F);
                    if (on) {
                        TabletSkin.icon(g, "check", f.x + f.w - 14.0F, top + 21.0F, 11.0F, -328966);
                    } else {
                        TabletSkin.right(
                            g,
                            this.creative() ? "∞" : (have > 0 ? "×" + have : "—"),
                            f.x + f.w - 10.0F,
                            top + 21.0F,
                            8.6F,
                            have > 0 ? -2171170 : -9671572,
                            30.0F
                        );
                    }
                }
            }
        }

        if (listed == 0) {
            f.note(tr("ui.nothing"));
        }

        f.endScroll();
    }

    private void nextPylon(int pylon) {
        Stores.Spec spec = this.carrySpec();
        if (spec != null) {
            MunitionTypes on = this.pylonKind(pylon);
            int i = on == null ? -1 : spec.kinds().indexOf(on);
            this.setPylon(pylon, i + 1 < spec.kinds().size() ? spec.kinds().get(i + 1) : null);
            this.save();
        }
    }

    private void pageOptions(TabletScreen.Flow f) {
        GuiGraphics g = f.g;
        this.head(f, tr("ui.options"), () -> this.open(TabletScreen.Page.PLAN), null);
        f.scroll(this.h - 12);
        MissionPlan.Salvo s = this.plan.salvo();
        this.countRow(f);
        float top = f.row(30.0F);
        TabletSkin.icon(g, "clock", f.x + 5.0F, top + 15.0F, 10.5F, -5526613);
        TabletSkin.label(g, tr("ui.delay"), f.x + 16.0F, top + 15.0F, 9.2F, -2171170, f.w - 92.0F);
        this.ui
            .step(
                g,
                f.x,
                top + 15.0F,
                f.w,
                tr("seconds", s.delay()),
                s.delay() <= 0 ? null : () -> this.salvo(s.count(), s.delay() - 5, s.interval()),
                s.delay() >= 600 ? null : () -> this.salvo(s.count(), s.delay() + 5, s.interval())
            );
        top = f.row(30.0F);
        TabletSkin.icon(g, "pause", f.x + 5.0F, top + 15.0F, 10.5F, -5526613);
        TabletSkin.label(g, tr("interval_label"), f.x + 16.0F, top + 15.0F, 9.2F, -2171170, f.w - 92.0F);
        this.ui
            .step(
                g,
                f.x,
                top + 15.0F,
                f.w,
                tr("seconds", s.interval()),
                s.interval() <= 0 ? null : () -> this.salvo(s.count(), s.delay(), s.interval() - 1),
                s.interval() >= 60 ? null : () -> this.salvo(s.count(), s.delay(), s.interval() + 1)
            );
        f.divider();
        this.altitudeRow(f);
        if (this.inventoryJet()) {
            top = f.row(36.0F);
            TabletSkin.icon(g, "launch", f.x + 5.0F, top + 9.0F, 10.5F, -5526613);
            TabletSkin.label(g, tr("speed_label"), f.x + 16.0F, top + 9.0F, 9.2F, -2171170, f.w - 86.0F);
            TabletSkin.text(g, tr("speed_value", inventoryJetSpeed), f.x + f.w, top + 9.0F, 9.6F, -328966, 1.0F, 68.0F, true);
            this.ui.slider(g, f.x + 3.0F, top + 25.0F, f.w - 6.0F, (inventoryJetSpeed - 150) / 130.0, v -> inventoryJetSpeed = jetSpeedOf(v), this::save);
            top = f.row(26.0F);
            TabletSkin.label(g, tr("ui.task"), f.x, top + 13.0F, 9.2F, -2171170, f.w - 120.0F);
            float cx = f.x + f.w;

            for (JetAutopilot.Mission m : new JetAutopilot.Mission[]{JetAutopilot.Mission.STRIKE, JetAutopilot.Mission.FLY}) {
                String title = tr("jet_task." + m.name().toLowerCase(Locale.ROOT));
                float cw = TabletSkin.measure(title, 8.0F, true) + 14.0F;
                cx -= cw;
                this.ui.chip(g, cx, top + 4.0F, 18.0F, title, inventoryJetMission == m, () -> {
                    inventoryJetMission = m;
                    this.save();
                });
                cx -= 4.0F;
            }
        }

        Stores.Spec spec = this.carrySpec();
        if (spec != null) {
            f.divider();
            int used = 0;

            for (int i = 0; i < spec.pylons(); i++) {
                used += this.pylonKind(i) == null ? 0 : 1;
            }

            top = f.row(22.0F);
            TabletSkin.strong(g, tr("ui.pylons"), f.x, top + 10.0F, 10.4F, -328966, f.w - 50.0F);
            TabletSkin.right(g, used + " / " + spec.pylons(), f.x + f.w, top + 10.0F, 8.0F, -5526613, 44.0F);
            boolean aims = this.aimsShown();

            for (int i = 0; i < spec.pylons(); i++) {
                int pylon = i;
                top = f.row(27.0F);
                if (f.seen(top, 27.0F)) {
                    MunitionTypes kind = this.pylonKind(i);
                    float bw = f.w - (aims ? 23 : 0);
                    boolean hover = this.ui.hit(f.x, top + 2.0F, bw, 23.0F, "", () -> this.nextPylon(pylon));
                    TabletSkin.card(g, f.x, top + 2.0F, bw, 23.0F, 6.0F, hover ? -15527149 : -16185079, hover ? -11908534 : -13619152);
                    TabletSkin.center(g, Integer.toString(i + 1), f.x + 11.0F, top + 13.2F, 8.0F, -5526613, 12.0F);
                    boolean lack = kind != null
                        && !this.creative()
                        && this.pairedMunition() == null
                        && this.available(kind) < this.pickedOf(kind) * Math.max(1, this.plan.salvo().count());
                    TabletSkin.label(
                        g,
                        kind == null ? tr("pylon.empty") : shortName(kind),
                        f.x + 22.0F,
                        top + 13.2F,
                        9.0F,
                        kind != null && !lack ? -328966 : -9671572,
                        bw - 22.0F - 62.0F
                    );
                    TabletSkin.right(g, this.pylonSide(i).getString(), f.x + bw - 8.0F, top + 13.2F, 7.4F, -9671572, 56.0F);
                    if (aims) {
                        this.ui
                            .small(
                                g,
                                f.x + f.w - 9.0F,
                                top + 13.5F,
                                19.0F,
                                "flag",
                                tr("ui.aim"),
                                this.aimingPylon == i || this.aimOf(i) != null,
                                kind == null ? null : () -> this.pressAim(pylon),
                                () -> this.clearAim(pylon)
                            );
                    }
                }
            }
        }

        f.divider();
        top = f.row(28.0F);
        float half = this.link == null ? (f.w - 6.0F) / 2.0F : f.w;
        this.ui.button(g, f.x, top + 3.0F, half, 22.0F, "ramps", tr("ui.ramps"), false, () -> this.open(TabletScreen.Page.RAMPS));
        if (this.link == null) {
            this.ui.button(g, f.x + half + 6.0F, top + 3.0F, half, 22.0F, "attack", tr("ui.groups"), false, () -> this.open(TabletScreen.Page.ATTACK));
        }

        f.endScroll();
    }

    private void pageAttack(TabletScreen.Flow f) {
        GuiGraphics g = f.g;
        int n = this.groups.size();
        this.head(f, tr("attack"), () -> this.open(TabletScreen.Page.PLAN), null);
        TabletSkin.right(g, n + " / 12", f.x + f.w, f.y - 16.0F, 8.0F, -5526613, 40.0F);
        int least = 0;
        int rigid = 0;

        for (StrikePlan.Group group : this.groups) {
            MunitionTypes kind = this.groupKind(group);
            if (LaunchPayload.limited(kind)) {
                least = Math.max(least, LaunchPayload.minRange(kind, rangeFree));
            } else if (kind.group() == MunitionTypes.Group.BALLISTIC && group.ramps().isEmpty()) {
                rigid = Math.max(rigid, LaunchPayload.minRange(kind, rangeFree));
            }
        }

        boolean lift = least > 0;
        int floor = lift ? least : rigid;
        float top = f.row(30.0F);
        this.ui.button(g, f.x, top + 1.0F, f.w, 24.0F, "plus", tr("ui.attack.add"), false, this::addModel);
        f.row(2.0F);
        f.note(tr("ui.attack.how"));
        f.row(5.0F);
        f.scroll(this.h - (floor > 0 ? 84 : 62));
        Player player = this.minecraft.player;
        Map<MunitionTypes, Integer> stock = new EnumMap<>(MunitionTypes.class);
        int total = 0;

        for (int i = 0; i < n; i++) {
            StrikePlan.Group groupx = this.groups.get(i);
            int index = i;
            MunitionTypes kind = this.groupKind(groupx);
            boolean on = i == this.active;
            boolean aimed = groupx.plan().target().isPresent();
            boolean fixed = !groupx.ramps().isEmpty();
            int asked = groupx.plan().salvo().count();
            int count = this.groupCount(groupx, stock, aimed);
            total += aimed ? count : 0;
            top = f.row(46.0F);
            if (f.seen(top, 46.0F)) {
                boolean hover = this.ui.hit(f.x, top + 2.0F, f.w, 42.0F, "", () -> this.select(index));
                float lit = Anim.toward("tablet.group" + i, hover ? 1.0F : 0.0F, 16.0F);
                TabletSkin.card(
                    g,
                    f.x,
                    top + 2.0F,
                    f.w,
                    42.0F,
                    8.0F,
                    Anim.mix(on ? -15263977 : -16185079, -15000805, lit),
                    on ? -2171170 : Anim.mix(-14803426, -11908534, lit)
                );
                TabletSkin.disc(g, f.x + 16.0F, top + 15.0F, 8.5F, on ? -328966 : -14408668);
                TabletSkin.center(g, Integer.toString(i + 1), f.x + 16.0F, top + 14.8F, 8.2F, on ? -16185079 : -2171170, 13.0F);
                String name = shortName(kind);
                float nx = f.x + 31.0F;
                float room = f.w - 31.0F - 66.0F - 12.0F;
                float nw = Math.min(room, TabletSkin.measure(name, 9.4F, true));
                TabletSkin.strong(g, name, nx, top + 14.5F, 9.4F, aimed && count > 0 ? -328966 : -5526613, room);
                if (!fixed) {
                    TabletSkin.icon(g, "down", nx + nw + 6.0F, top + 15.0F, 7.5F, -5526613);
                    this.ui.hit(nx - 2.0F, top + 5.0F, nw + 14.0F, 19.0F, tr("ui.models"), () -> {
                        this.select(index);
                        this.models(TabletScreen.Page.ATTACK);
                    });
                }

                if (fixed) {
                    TabletSkin.right(g, tr("ui.from_ramps", count), f.x + f.w - 8.0F, top + 15.0F, 8.0F, -5526613, 60.0F);
                } else {
                    float sx = f.x + f.w - 62.0F;
                    boolean short_ = aimed && count < asked;
                    TabletSkin.card(g, sx, top + 6.0F, 56.0F, 18.0F, 6.0F, -16185079, -13619152);
                    int most = Math.max(1, this.available(kind));
                    this.ui
                        .small(
                            g,
                            sx + 9.0F,
                            top + 15.0F,
                            15.0F,
                            "minus",
                            tr("ui.step5"),
                            false,
                            asked <= 1 ? null : () -> this.groupSalvo(index, asked - 1),
                            asked <= 1 ? null : () -> this.groupSalvo(index, Math.max(1, asked - 5))
                        );
                    this.ui
                        .small(
                            g,
                            sx + 47.0F,
                            top + 15.0F,
                            15.0F,
                            "plus",
                            tr("ui.step5"),
                            false,
                            asked >= most ? null : () -> this.groupSalvo(index, asked + 1),
                            asked >= most ? null : () -> this.groupSalvo(index, Math.min(most, asked + 5))
                        );
                    TabletSkin.center(
                        g, short_ ? count + "/" + asked : Integer.toString(asked), sx + 28.0F, top + 14.7F, 8.8F, short_ ? -5526613 : -328966, 22.0F
                    );
                }

                BlockPos t = groupx.plan().target().orElse(null);
                String where = tr("ui.attack.no_target");
                boolean close = false;
                if (t != null) {
                    Vec3 from = this.groupStart(groupx).orElse(player == null ? Vec3.atBottomCenterOf(t) : player.position());
                    double far = 0.0;
                    double ax = from.x;
                    double az = from.z;
                    List<BlockPos> stops = new ArrayList<>(groupx.plan().route());
                    stops.add(t);

                    for (BlockPos stop : stops) {
                        far += Math.hypot(stop.getX() + 0.5 - ax, stop.getZ() + 0.5 - az);
                        ax = stop.getX() + 0.5;
                        az = stop.getZ() + 0.5;
                    }

                    close = !fixed && LaunchPayload.tooClose(kind, from, Vec3.atBottomCenterOf(t), rangeFree);
                    where = close
                        ? tr("ui.attack.close", LaunchPayload.minRange(kind, rangeFree))
                        : "X " + t.getX() + "  Z " + t.getZ() + "  ·  " + tr("altitude_value", grouped(Math.round(far)));
                }

                TabletSkin.label(g, where, f.x + 31.0F, top + 32.5F, 7.4F, close ? -2171170 : -9671572, f.w - 31.0F - 42.0F);
                this.ui.small(g, f.x + f.w - 29.0F, top + 33.0F, 15.0F, "tune", tr("ui.attack.tune"), false, () -> {
                    this.select(index);
                    this.open(TabletScreen.Page.PLAN);
                });
                this.ui.small(g, f.x + f.w - 13.0F, top + 33.0F, 15.0F, "close", tr("ui.attack.remove"), false, () -> this.dropGroup(index));
            }
        }

        top = f.row(28.0F);
        boolean armed = Util.getMillis() < this.groupsClearUntil;
        this.ui
            .button(
                g,
                f.x,
                top + 5.0F,
                f.w,
                20.0F,
                armed ? "check" : "trash",
                tr(armed ? "ui.attack.clear_sure" : "ui.attack.clear"),
                false,
                n < 2 && this.plan.target().isEmpty() ? null : () -> {
                    if (Util.getMillis() < this.groupsClearUntil) {
                        this.groupsClearUntil = 0L;
                        this.clearGroups();
                    } else {
                        this.groupsClearUntil = Util.getMillis() + 3000L;
                    }
                }
            );
        f.endScroll();
        if (floor > 0) {
            this.limitRow(g, f.x, this.h - 65, f.w, floor, lift);
        }

        if (this.plan.target().isPresent()) {
            total += chosenBallistic().size();
        }

        this.ui.button(g, f.x, this.h - 52, f.w, 36.0F, "launch", tr("attack.launch", total), true, total > 0 ? this::launchAll : null);
    }

    private void pageRamps(TabletScreen.Flow f) {
        GuiGraphics g = f.g;
        this.head(f, tr("ui.ramps.title"), () -> this.open(TabletScreen.Page.PLAN), null);
        f.scroll(this.h - 12);
        List<GuidedMunition> loaded = this.rampsNow;
        List<Entity> empty = emptyRails();
        boolean all = !loaded.isEmpty() && this.chosenRamps().size() == loaded.size();
        float top = f.row(28.0F);
        float half = (f.w - 6.0F) / 2.0F;
        this.ui.button(g, f.x, top + 2.0F, half, 22.0F, "check", tr(all ? "ui.ramps.none" : "ui.ramps.all"), false, loaded.isEmpty() ? null : this::allRamps);
        this.ui
            .button(
                g,
                f.x + half + 6.0F,
                top + 2.0F,
                half,
                22.0F,
                "plus",
                tr("ui.ramps.load", empty.size()),
                false,
                empty.isEmpty() ? null : () -> this.loadRails(emptyRails())
            );
        if (!empty.isEmpty()) {
            f.note(this.loadWhat().getString());
        }

        f.row(4.0F);
        if (loaded.isEmpty()) {
            f.note(tr("ramps_none"));
        }

        Player player = this.minecraft.player;

        for (int i = 0; i < loaded.size(); i++) {
            GuidedMunition m = loaded.get(i);
            UUID id = m.getUUID();
            top = f.row(26.0F);
            if (f.seen(top, 26.0F)) {
                boolean on = rampsChosen.contains(id);
                this.pressRow(f, top, 26.0F, "ramp" + i, () -> {
                    if (!rampsChosen.remove(id)) {
                        rampsChosen.add(id);
                    }
                });
                this.checkbox(g, f.x + 7.0F, top + 13.0F, on);
                TabletSkin.strong(g, shortName(MunitionTypes.shown(m)), f.x + 21.0F, top + 12.7F, 9.2F, -328966, f.w - 21.0F - 76.0F);
                int other = this.rampGroupOf(id);
                String far = player == null ? "" : tr("flight_dist", Math.round(Math.sqrt(m.distanceToSqr(player))));
                TabletSkin.right(g, other > 0 ? tr("ui.ramps.group", other) + "  ·  " + far : far, f.x + f.w, top + 13.0F, 7.8F, -5526613, 74.0F);
                if (this.pressedOver(f, top, 26.0F)) {
                    this.lookHint(m.getX(), m.getZ());
                }
            }
        }

        List<SitesPayload.Site> launchers = new ArrayList<>();

        for (SitesPayload.Site s : ClientTracks.sites()) {
            if (s.mine() && BallisticOrderPayload.ballistic(s.kind())) {
                launchers.add(s);
            }
        }

        if (!launchers.isEmpty()) {
            f.divider();
            top = f.row(20.0F);
            TabletSkin.strong(g, tr("ui.ramps.launchers"), f.x, top + 10.0F, 10.4F, -328966, f.w);

            for (SitesPayload.Site sx : launchers) {
                top = f.row(26.0F);
                int id = sx.id();
                boolean on = ballisticChosen.contains(id) && sx.ammo() > 0;
                this.pressRow(f, top, 26.0F, "site" + id, () -> {
                    if (!ballisticChosen.remove(id)) {
                        ballisticChosen.add(id);
                    }
                });
                this.checkbox(g, f.x + 7.0F, top + 13.0F, on);
                MunitionTypes kind = sx.kind() == 23 ? MunitionTypes.ISKANDER : (sx.kind() == 25 ? MunitionTypes.NEPTUNE : MunitionTypes.ATACMS);
                TabletSkin.strong(g, shortName(kind), f.x + 21.0F, top + 12.7F, 9.2F, sx.ammo() > 0 ? -328966 : -5526613, f.w - 21.0F - 76.0F);
                TabletSkin.right(g, "×" + sx.ammo(), f.x + f.w, top + 13.0F, 8.0F, sx.ammo() > 0 ? -2171170 : -9671572, 40.0F);
                if (this.pressedOver(f, top, 26.0F)) {
                    this.lookHint(sx.x(), sx.z());
                }
            }
        }

        f.endScroll();
    }

    private boolean pressedOver(TabletScreen.Flow f, float top, float tall) {
        return this.ui.over(f.x - 6.0F, top, f.w + 12.0F, tall);
    }

    private void lookHint(double x, double z) {
        this.hintSpot = new Vec3(x, 0.0, z);
    }

    private void pagePoint(TabletScreen.Flow f) {
        GuiGraphics g = f.g;
        Optional<BlockPos> at = this.markPos(this.point);
        if (at.isEmpty()) {
            this.open(TabletScreen.Page.PLAN);
        } else {
            int index = this.point;
            this.head(f, this.markName(index), () -> this.open(TabletScreen.Page.PLAN), null);
            if (this.field != 3) {
                this.typed[3].setLength(0);
                this.typed[3].append(at.get().getX());
            }

            if (this.field != 4) {
                this.typed[4].setLength(0);
                this.typed[4].append(at.get().getZ());
            }

            float top = f.row(32.0F);
            float half = (f.w - 8.0F) / 2.0F;
            TabletSkin.label(g, "X", f.x, top + 13.0F, 8.6F, -5526613, 10.0F);
            this.entry(g, 3, f.x + 12.0F, top + 2.0F, half - 12.0F, 22.0F, "0");
            TabletSkin.label(g, "Z", f.x + half + 8.0F, top + 13.0F, 8.6F, -5526613, 10.0F);
            this.entry(g, 4, f.x + half + 20.0F, top + 2.0F, half - 12.0F, 22.0F, "0");
            top = f.row(27.0F);
            this.ui
                .button(
                    g,
                    f.x,
                    top + 2.0F,
                    f.w,
                    22.0F,
                    "focus",
                    tr("ui.point.center"),
                    false,
                    () -> this.markPos(index).ifPresent(p -> this.lookAt(p.getX() + 0.5, p.getZ() + 0.5))
                );
            top = f.row(27.0F);
            this.ui.button(g, f.x, top + 2.0F, f.w, 22.0F, "pan", tr("ui.point.move"), false, () -> {
                this.stopAiming();
                this.tool = TabletScreen.Tool.PAN;
                this.move = index;
                this.showInfo(Component.translatable("screen.irondrone.tablet.ui.point.move_hint"));
            });
            top = f.row(27.0F);
            this.ui.button(g, f.x, top + 2.0F, f.w, 22.0F, "trash", tr("ui.point.remove"), false, () -> {
                this.removeMark(index);
                this.open(TabletScreen.Page.PLAN);
            });
            f.row(6.0F);
            f.note(tr("ui.point.note"));
        }
    }

    private void commitField(int was) {
        if ((was == 3 || was == 4) && this.side == TabletScreen.Page.POINT && this.markPos(this.point).isPresent()) {
            try {
                BlockPos next = new BlockPos(Integer.parseInt(this.typed[3].toString().trim()), 0, Integer.parseInt(this.typed[4].toString().trim()));
                BlockPos old = this.markPos(this.point).get();
                if (next.getX() != old.getX() || next.getZ() != old.getZ()) {
                    this.remember();
                    this.updatePlan(this.withMark(this.point, next));
                }
            } catch (NumberFormatException var4) {
            }
        }
    }

    private void drawPop(GuiGraphics g) {
        if (pop != null) {
            TabletScreen.Page page = pop;
            int i = page.ordinal();

            float pw = Math.min(this.panelX - 100, switch (page) {
                case SQUAD, PLANS, HELP -> 256;
                case POSTS -> 226;
                case AIR -> 304;
                case LOG -> 286;
                default -> 212;
            });
            float maxH = this.h - 52 - 22;
            float ph = Mth.clamp(this.want[i] <= 0.0F ? 150.0F : this.want[i], 56.0F, maxH);
            float y = 62.0F;
            float x;
            switch (page) {
                case POSTS:
                    x = this.panelX - 20 - 34 - 8 - pw;
                    y = Mth.clamp(this.stationY, 62.0F, Math.max(62.0F, this.h - 12 - ph));
                    break;
                case AIR:
                case PLANS:
                case LOG:
                default:
                    x = Mth.clamp(this.tabX[i] - pw / 2.0F, 10.0F, Math.max(10.0F, this.panelX - pw - 10.0F));
                    break;
                case LAYERS:
                    x = 62.0F;
                    y = Mth.clamp(this.layersY - 22.0F, 62.0F, Math.max(62.0F, this.h - 12 - ph));
                    break;
                case PREFS:
                case HELP:
                    x = this.w - pw - 10.0F;
            }

            float t = this.library.motion ? Anim.out((float)(Util.getMillis() - this.popAt) / 190.0F) : 1.0F;
            g.flush();
            g.setColor(1.0F, 1.0F, 1.0F, t);
            g.pose().pushPose();
            g.pose().translate(0.0F, (1.0F - t) * -7.0F, 0.0F);
            TabletSkin.shadow(g, x, y, pw, ph, 12.0F, 1.0F);
            TabletSkin.card(g, x, y, pw, ph, 12.0F, -15987700, -13948117);
            this.ui.shield(x, y, pw, ph);
            this.popBox[0] = x;
            this.popBox[1] = y;
            this.popBox[2] = x + pw;
            this.popBox[3] = y + ph;
            TabletScreen.Flow f = new TabletScreen.Flow(g, x + 14.0F, y + 10.0F, pw - 28.0F, page, this.popAt, t);
            float bottom = y + ph - 10.0F;
            float foot = 0.0F;
            switch (page) {
                case SQUAD:
                    this.popSquad(f, bottom);
                    break;
                case POSTS:
                    this.popPosts(f, bottom);
                    break;
                case AIR:
                    this.popAir(f, bottom);
                    break;
                case PLANS:
                    this.popPlans(f, bottom);
                    break;
                case LOG:
                    foot = this.popLog(f, bottom);
                    break;
                case LAYERS:
                    this.popLayers(f, bottom);
                    break;
                case PREFS:
                    this.popPrefs(f, bottom);
                    break;
                default:
                    this.popHelp(f, bottom);
            }

            f.finish();
            this.want[i] = (Float.isNaN(f.end) ? f.y : f.end) - y + 10.0F + foot;
            g.flush();
            g.pose().popPose();
            g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    private void face(GuiGraphics g, UUID id, float x, float y) {
        PlayerInfo info = this.minecraft.getConnection() == null ? null : this.minecraft.getConnection().getPlayerInfo(id);
        PlayerSkin skin = info != null ? info.getSkin() : DefaultPlayerSkin.get(id);
        g.flush();
        PlayerFaceRenderer.draw(g, skin, Math.round(x), Math.round(y), 16);
    }

    private void popSquad(TabletScreen.Flow f, float bottom) {
        GuiGraphics g = f.g;
        Minecraft mc = this.minecraft;
        this.head(f, tr("squad"), null, this::closePop);
        f.scroll(bottom);
        UUID me = mc.player == null ? null : mc.player.getUUID();
        List<UUID> members = SquadClient.members();
        Set<UUID> online = new HashSet<>();
        List<PlayerInfo> others = new ArrayList<>();
        if (mc.getConnection() != null) {
            for (PlayerInfo p : mc.getConnection().getOnlinePlayers()) {
                online.add(p.getProfile().getId());
                if (!p.getProfile().getId().equals(me) && !members.contains(p.getProfile().getId())) {
                    others.add(p);
                }
            }
        }

        others.sort(Comparator.comparing(px -> px.getProfile().getName().toLowerCase(Locale.ROOT)));
        List<UUID> invites = SquadClient.invites();
        if (!invites.isEmpty()) {
            TabletSkin.strong(g, tr("ui.squad.invites"), f.x, f.row(20.0F) + 10.0F, 10.4F, -328966, f.w);

            for (UUID by : invites) {
                float at = f.row(26.0F);
                this.face(g, by, f.x, at + 5.0F);
                TabletSkin.strong(g, SquadClient.name(by), f.x + 25.0F, at + 13.0F, 9.2F, -328966, f.w - 25.0F - 48.0F);
                this.ui.small(g, f.x + f.w - 32.0F, at + 13.0F, 18.0F, "check", tr("ui.squad.accept"), true, () -> squad((byte)3, by));
                this.ui.small(g, f.x + f.w - 9.0F, at + 13.0F, 18.0F, "close", tr("ui.squad.decline"), false, () -> squad((byte)4, by));
            }

            f.divider();
        }

        UUID leader = SquadClient.leader();
        boolean leads = members.isEmpty() || leader.equals(me);

        for (UUID m : members.isEmpty() && me != null ? List.of(me) : members) {
            boolean self = m.equals(me);
            boolean on = self || online.contains(m);
            float top = f.row(26.0F);
            this.face(g, m, f.x, top + 5.0F);
            TabletSkin.disc(g, f.x + 16.0F, top + 21.0F, 3.4F, -15987700);
            TabletSkin.disc(g, f.x + 16.0F, top + 21.0F, 2.2F, on ? -328966 : -9671572);
            TabletSkin.strong(
                g,
                members.isEmpty() ? (mc.player == null ? "" : mc.player.getGameProfile().getName()) : SquadClient.name(m),
                f.x + 25.0F,
                top + 13.0F,
                9.2F,
                on ? -328966 : -5526613,
                f.w - 25.0F - 34.0F
            );
            if (self) {
                TabletSkin.right(g, tr("squad.you_tag"), f.x + f.w, top + 13.0F, 8.0F, -9671572, 30.0F);
            } else if (leads) {
                this.ui.small(g, f.x + f.w - 9.0F, top + 13.0F, 18.0F, "close", "", false, () -> squad((byte)1, m));
            } else if (m.equals(leader)) {
                TabletSkin.right(g, tr("ui.squad.leader"), f.x + f.w, top + 13.0F, 8.0F, -9671572, 34.0F);
            }
        }

        if (members.isEmpty()) {
            f.note(tr("squad.alone"));
        } else {
            float top = f.row(28.0F);
            this.ui.button(g, f.x, top + 4.0F, f.w, 20.0F, "", tr("squad.leave"), false, () -> squad((byte)2, new UUID(0L, 0L)));
        }

        if (leads) {
            f.divider();
            float top = f.row(20.0F);
            TabletSkin.strong(g, tr("ui.squad.add"), f.x, top + 10.0F, 10.4F, -328966, f.w - 30.0F);
            TabletSkin.right(g, Integer.toString(others.size()), f.x + f.w, top + 10.0F, 8.0F, -5526613, 24.0F);
            if (others.isEmpty()) {
                f.note(tr("squad.nobody"));
            }

            for (PlayerInfo px : others) {
                UUID id = px.getProfile().getId();
                top = f.row(26.0F);
                if (f.seen(top, 26.0F)) {
                    boolean asked = SquadClient.asked().contains(id);
                    if (!asked) {
                        this.pressRow(f, top, 26.0F, "add" + id, () -> squad((byte)0, id));
                    }

                    this.face(g, id, f.x, top + 5.0F);
                    TabletSkin.strong(g, px.getProfile().getName(), f.x + 25.0F, top + 13.0F, 9.2F, asked ? -5526613 : -328966, f.w - 25.0F - (asked ? 62 : 24));
                    if (asked) {
                        TabletSkin.right(g, tr("ui.squad.asked"), f.x + f.w, top + 13.0F, 8.0F, -9671572, 58.0F);
                    } else {
                        TabletSkin.icon(g, "plus", f.x + f.w - 8.0F, top + 13.0F, 10.0F, -2171170);
                    }
                }
            }
        }

        f.row(4.0F);
        f.note(tr("squad.foot"));
        f.endScroll();
    }

    private static void squad(byte action, UUID who) {
        PacketDistributor.sendToServer(new SquadActionPayload(action, who), new CustomPacketPayload[0]);
    }

    private void popPosts(TabletScreen.Flow f, float bottom) {
        GuiGraphics g = f.g;
        this.head(f, tr("posts"), null, this::closePop);
        f.scroll(bottom);
        List<PostListPayload.Entry> list = RemoteConsole.posts();
        if (list.isEmpty()) {
            f.note(tr(RemoteConsole.answered() ? "posts.none" : "posts.wait"));
        }

        for (PostListPayload.Entry e : list) {
            float top = f.row(26.0F);
            this.pressRow(f, top, 26.0F, "post" + e.uuid(), () -> RemoteConsole.open(e.uuid()));
            TabletSkin.icon(g, "tower", f.x + 6.0F, top + 13.0F, 11.0F, -2171170);
            TabletSkin.label(g, RemoteConsole.label(e).getString(), f.x + 18.0F, top + 12.7F, 9.0F, -328966, f.w - 18.0F - 14.0F);
            TabletSkin.icon(g, "right", f.x + f.w - 5.0F, top + 13.0F, 9.0F, -5526613);
        }

        f.endScroll();
    }

    private void watch(int id) {
        PacketDistributor.sendToServer(new CameraPayload(id), new CustomPacketPayload[0]);
        OrionCameraView.request(id);
        this.onClose();
    }

    private void popAir(TabletScreen.Flow f, float bottom) {
        GuiGraphics g = f.g;
        List<TrackPayload.Track> live = ClientTracks.tracks().stream().filter(tx -> tx.state() != GuidedMunition.State.DETONATED.ordinal()).toList();
        this.head(f, tr("ui.nav.air"), null, this::closePop);
        TabletSkin.right(g, Integer.toString(live.size()), f.x + f.w - 24.0F, f.y - 16.0F, 9.0F, -5526613, 30.0F);
        f.scroll(bottom);
        if (live.isEmpty()) {
            f.note(tr("flight_empty"));
        }

        for (int i = 0; i < live.size(); i++) {
            TrackPayload.Track t = live.get(i);
            float top = f.row(32.0F);
            if (f.seen(top, 32.0F)) {
                GuidedMunition.State state = GuidedMunition.State.values()[Mth.clamp(t.state(), 0, GuidedMunition.State.values().length - 1)];
                MunitionTypes kind = MunitionTypes.byId(t.type());
                double dist = Math.hypot(t.targetX() - t.x(), t.targetZ() - t.z());
                if (this.pressRow(f, top, 32.0F, "air" + t.id(), () -> this.lookAt(t.x(), t.z()))) {
                    this.lookHint(t.x(), t.z());
                }

                boolean hot = state == GuidedMunition.State.DIVE || state == GuidedMunition.State.LAUNCH;
                TabletSkin.disc(
                    g,
                    f.x + 5.0F,
                    top + 12.0F,
                    2.4F,
                    state == GuidedMunition.State.FALLING
                        ? -9671572
                        : (hot ? TabletSkin.alpha(-328966, this.library.motion ? Anim.pulse(1.5F, 0.35F) : 1.0F) : -2171170)
                );
                TabletSkin.strong(g, two(i + 1) + "  " + shortName(kind), f.x + 14.0F, top + 11.5F, 9.4F, -328966, f.w - 14.0F - 84.0F);
                TabletSkin.label(
                    g,
                    Component.translatable("gui.irondrone.state." + state.name().toLowerCase(Locale.ROOT)).getString()
                        + "  ·  "
                        + tr("flight_alt", (int)t.y())
                        + "  ·  "
                        + tr("flight_dist", grouped((long)dist)),
                    f.x + 14.0F,
                    top + 23.5F,
                    7.6F,
                    -5526613,
                    f.w - 14.0F - 84.0F
                );
                float r = f.x + f.w;
                if (kind.watchable()) {
                    TabletSkin.card(g, r - 22.0F, top + 6.0F, 22.0F, 20.0F, 6.0F, -16185079, -13619152);
                    this.ui
                        .small(g, r - 11.0F, top + 16.0F, 19.0F, "camera", tr(kind.cameraFirst() ? "camera" : "ui.air.fpv"), false, () -> this.watch(t.id()));
                    r -= 28.0F;
                }

                int secs = (int)Math.ceil(dist / Math.max(0.1, kind.speed));
                TabletSkin.text(g, String.format(Locale.ROOT, "%02d:%02d", secs / 60, secs % 60), r, top + 16.0F, 9.4F, -2171170, 1.0F, 50.0F, true);
            }
        }

        f.endScroll();
    }

    private void storePlan() {
        String name = this.typed[2].toString().trim();
        if (name.isEmpty()) {
            for (int n = this.library.plans.size() + 1; name.isEmpty() || this.library.plans.containsKey(name); n++) {
                name = tr("ui.plans.default", n);
            }
        }

        this.stash();
        this.library.plans.put(name, new StrikePlan(List.copyOf(this.groups), this.active));
        if (this.library.store()) {
            this.showInfo(Component.translatable("screen.irondrone.tablet.ui.plans.saved", new Object[]{name}));
        } else {
            this.showToast(Component.translatable("screen.irondrone.tablet.ui.plans.fail"));
        }

        this.typed[2].setLength(0);
        this.field = 0;
    }

    private void loadPlan(String name) {
        StrikePlan saved = this.library.plans.get(name);
        if (saved != null && !saved.groups().isEmpty()) {
            int from = Mth.clamp(saved.active(), 0, saved.groups().size() - 1);
            if (this.link != null) {
                MissionPlan p = saved.groups().get(from).plan();
                this.remember();
                this.updatePlan(new MissionPlan(this.plan.munition(), p.launch(), p.route(), p.target(), p.altitude(), this.plan.salvo()));
            } else {
                this.groups.clear();
                this.groups.addAll(saved.groups());
                this.take(from);
            }

            this.routeAt = Util.getMillis();
            this.showInfo(Component.translatable("screen.irondrone.tablet.ui.plans.loaded", new Object[]{name}));
            this.fit();
        }
    }

    private void popPlans(TabletScreen.Flow f, float bottom) {
        GuiGraphics g = f.g;
        this.head(f, tr("ui.nav.plans"), null, this::closePop);
        float top = f.row(28.0F);
        this.entry(g, 2, f.x, top + 1.0F, f.w - 82.0F, 22.0F, tr("ui.plans.name"));
        this.ui.button(g, f.x + f.w - 76.0F, top + 1.0F, 76.0F, 22.0F, "save", tr("ui.plans.save"), false, this::storePlan);
        f.row(4.0F);
        f.scroll(bottom);
        if (this.library.plans.isEmpty()) {
            f.note(tr("ui.plans.empty"));
        }

        long now = Util.getMillis();

        for (Entry<String, StrikePlan> e : new ArrayList<>(this.library.plans.entrySet())) {
            String name = e.getKey();
            StrikePlan sp = e.getValue();
            top = f.row(30.0F);
            if (f.seen(top, 30.0F)) {
                this.pressRow(f, top, 30.0F, "plan" + name, () -> this.loadPlan(name));
                TabletSkin.icon(g, "bookmark", f.x + 6.0F, top + 15.0F, 11.0F, -2171170);
                MissionPlan first = sp.groups().get(Mth.clamp(sp.active(), 0, sp.groups().size() - 1)).plan();
                TabletSkin.strong(g, name, f.x + 18.0F, top + 10.5F, 9.4F, -328966, f.w - 18.0F - 28.0F);
                TabletSkin.label(
                    g,
                    shortName(MunitionTypes.byId(first.munition()))
                        + "  ·  "
                        + tr("route_count", first.route().size())
                        + (sp.groups().size() > 1 ? "  ·  " + tr("ui.plans.groups", sp.groups().size()) : ""),
                    f.x + 18.0F,
                    top + 22.0F,
                    7.6F,
                    -5526613,
                    f.w - 18.0F - 28.0F
                );
                boolean armed = this.deleting.equals(name) && now < this.deletingUntil;
                this.ui
                    .small(g, f.x + f.w - 9.0F, top + 15.0F, 19.0F, armed ? "check" : "trash", tr(armed ? "ui.plans.sure" : "ui.point.remove"), armed, () -> {
                        if (this.deleting.equals(name) && Util.getMillis() < this.deletingUntil) {
                            this.library.plans.remove(name);
                            this.library.store();
                            this.deleting = "";
                        } else {
                            this.deleting = name;
                            this.deletingUntil = Util.getMillis() + 3000L;
                        }
                    });
            }
        }

        f.endScroll();
    }

    private float popLog(TabletScreen.Flow f, float bottom) {
        GuiGraphics g = f.g;
        this.head(f, tr("log"), null, this::closePop);
        float top = f.row(24.0F);
        float cx = f.x;
        byte[] kinds = new byte[]{-1, 0, 1, 2};
        String[] names = new String[]{"log.all", "log.kills", "log.losses", "log.hits"};

        for (int i = 0; i < kinds.length; i++) {
            byte kind = kinds[i];
            String title = tr(names[i]);
            title = title.charAt(0) + title.substring(1).toLowerCase(Locale.ROOT);
            cx += this.ui.chip(g, cx, top + 1.0F, 17.0F, title, TabletLog.filter() == kind, () -> {
                TabletLog.setFilter(kind);
                this.scroll[TabletScreen.Page.LOG.ordinal()] = 0.0F;
            }) + 4.0F;
        }

        f.row(4.0F);
        List<ClientKillLog.Shown> list = TabletLog.list();
        boolean any = !ClientKillLog.entries().isEmpty();
        float foot = any ? 28.0F : 0.0F;
        f.scroll(bottom - foot);
        if (list.isEmpty()) {
            f.note(tr("log.empty"));
        }

        for (ClientKillLog.Shown s : list) {
            KillLog.Entry e = s.e();
            top = f.row(30.0F);
            if (f.seen(top, 30.0F)) {
                boolean on = TabletLog.selected() == e.id();
                if (on) {
                    TabletSkin.round(g, f.x - 6.0F, top + 0.5F, f.w + 12.0F, 29.0F, 6.0F, -14869219);
                }

                this.pressRow(f, top, 30.0F, "log" + e.id(), () -> this.log.pick(s));
                long age = s.got() == 0L ? Long.MAX_VALUE : System.currentTimeMillis() - s.got();
                if (age < 2500L) {
                    TabletSkin.round(g, f.x - 6.0F, top + 0.5F, f.w + 12.0F, 29.0F, 6.0F, TabletSkin.alpha(822083583, 1.0F - (float)age / 2500.0F));
                }

                TabletSkin.disc(g, f.x + 8.0F, top + 15.0F, 8.0F, e.kind() == 0 ? -328966 : -14408668);
                TabletSkin.icon(
                    g, e.kind() == 0 ? "check" : (e.kind() == 1 ? "close" : "end"), f.x + 8.0F, top + 15.0F, 9.5F, e.kind() == 0 ? -16185079 : -2171170
                );
                TabletSkin.strong(g, Component.translatable(e.name()).getString(), f.x + 22.0F, top + 10.5F, 9.2F, -328966, f.w - 22.0F - 38.0F);
                TabletSkin.label(g, TabletLog.info(e), f.x + 22.0F, top + 22.0F, 7.6F, -5526613, f.w - 22.0F);
                TabletSkin.right(g, TabletLog.time(e.time()), f.x + f.w, top + 10.5F, 7.8F, -9671572, 34.0F);
            }
        }

        f.endScroll();
        if (any) {
            boolean armed = Util.getMillis() < this.clearUntil;
            TabletSkin.label(g, tr("log.foot"), f.x, bottom - 10.0F, 7.4F, -9671572, f.w - 82.0F);
            this.ui
                .button(
                    g, f.x + f.w - 74.0F, bottom - 20.0F, 74.0F, 20.0F, armed ? "check" : "trash", tr(armed ? "log.clear_sure" : "log.clear"), false, () -> {
                        if (Util.getMillis() < this.clearUntil) {
                            this.clearUntil = 0L;
                            this.scroll[TabletScreen.Page.LOG.ordinal()] = 0.0F;
                            PacketDistributor.sendToServer(new KillLogRequestPayload(true), new CustomPacketPayload[0]);
                        } else {
                            this.clearUntil = Util.getMillis() + 3000L;
                        }
                    }
                );
        }

        return foot;
    }

    private void popLayers(TabletScreen.Flow f, float bottom) {
        GuiGraphics g = f.g;
        this.head(f, tr("ui.layers"), null, this::closePop);
        f.scroll(bottom);

        for (TabletMapView.Layer layer : TabletMapView.Layer.values()) {
            float top = f.row(23.0F);
            this.pressRow(f, top, 23.0F, "layer" + layer.name(), layer::toggle);
            this.checkbox(g, f.x + 7.0F, top + 11.5F, layer.shown());
            TabletSkin.label(
                g, Component.translatable(layer.key()).getString(), f.x + 21.0F, top + 11.2F, 9.0F, layer.shown() ? -328966 : -5526613, f.w - 22.0F
            );
        }

        f.endScroll();
    }

    private void popPrefs(TabletScreen.Flow f, float bottom) {
        GuiGraphics g = f.g;
        this.head(f, tr("ui.prefs"), null, this::closePop);
        float top = f.row(36.0F);
        TabletSkin.label(g, tr("ui.brightness"), f.x, top + 9.0F, 9.2F, -2171170, f.w - 50.0F);
        TabletSkin.text(g, this.library.brightness + "%", f.x + f.w, top + 9.0F, 9.4F, -328966, 1.0F, 44.0F, true);
        this.ui
            .slider(
                g,
                f.x + 3.0F,
                top + 25.0F,
                f.w - 6.0F,
                (this.library.brightness - 55) / 85.0,
                v -> this.library.brightness = 55 + (int)Math.round(v * 85.0),
                this.library::store
            );
        top = f.row(26.0F);
        TabletSkin.label(g, tr("ui.motion"), f.x, top + 13.0F, 9.2F, -2171170, f.w - 36.0F);
        this.ui.toggle(g, f.x + f.w, top + 13.0F, "motion", this.library.motion, () -> {
            this.library.motion = !this.library.motion;
            this.library.store();
        });
        f.divider();
        top = f.row(24.0F);
        this.pressRow(f, top, 24.0F, "tolayers", () -> this.toggle(TabletScreen.Page.LAYERS));
        TabletSkin.icon(g, "stack", f.x + 5.0F, top + 12.0F, 10.5F, -5526613);
        TabletSkin.label(g, tr("ui.layers"), f.x + 16.0F, top + 12.0F, 9.2F, -2171170, f.w - 34.0F);
        TabletSkin.icon(g, "right", f.x + f.w - 5.0F, top + 12.0F, 9.0F, -5526613);
        top = f.row(24.0F);
        this.pressRow(f, top, 24.0F, "tohelp", () -> this.toggle(TabletScreen.Page.HELP));
        TabletSkin.icon(g, "help", f.x + 5.0F, top + 12.0F, 10.5F, -5526613);
        TabletSkin.label(g, tr("ui.help"), f.x + 16.0F, top + 12.0F, 9.2F, -2171170, f.w - 34.0F);
        TabletSkin.icon(g, "right", f.x + f.w - 5.0F, top + 12.0F, 9.0F, -5526613);
    }

    private void popHelp(TabletScreen.Flow f, float bottom) {
        GuiGraphics g = f.g;
        this.head(f, tr("ui.help"), () -> this.toggle(TabletScreen.Page.PREFS), this::closePop);
        f.scroll(bottom);
        String[] syms = new String[]{"end", "waypoint", "mouse", "tune", "attack", "ramps", "undo"};

        for (int i = 0; i < syms.length; i++) {
            List<String> lines = wrap(tr("ui.help." + (i + 1)), 8.2F, f.w - 20.0F);

            for (int j = 0; j < lines.size(); j++) {
                float top = f.row(j == lines.size() - 1 ? 16.0F : 11.0F);
                if (j == 0) {
                    TabletSkin.icon(g, syms[i], f.x + 5.0F, top + 6.0F, 10.5F, -2171170);
                }

                TabletSkin.label(g, lines.get(j), f.x + 18.0F, top + 5.8F, 8.2F, -5526613, f.w - 18.0F);
            }
        }

        f.endScroll();
    }

    private void drawToast(GuiGraphics g) {
        if (this.toast != null && this.minecraft.level != null) {
            long left = this.toastUntil - this.minecraft.level.getGameTime();
            if (left <= 0L) {
                this.toast = null;
            } else {
                float in = this.library.motion ? Anim.back(Anim.since("tablet.toast") / 0.3F) : 1.0F;
                float a = Math.min(1.0F, (float)left / 5.0F) * Math.min(1.0F, in + 0.2F);
                String s = this.toast.getString();
                float tw = Math.min((float)(this.panelX - 120), TabletSkin.measure(s, 9.0F, true));
                float bw = tw + 38.0F;
                float x = this.panelX / 2.0F - bw / 2.0F;
                float y = 66.0F - (1.0F - in) * 14.0F;
                g.flush();
                g.setColor(1.0F, 1.0F, 1.0F, a);
                TabletSkin.shadow(g, x, y, bw, 24.0F, 12.0F, 0.8F);
                TabletSkin.round(g, x, y, bw, 24.0F, 12.0F, -328966);
                TabletSkin.icon(g, this.toastError ? "close" : "check", x + 14.0F, y + 12.0F, 10.0F, -16185079);
                TabletSkin.strong(g, s, x + 25.0F, y + 11.7F, 9.0F, -16185079, tw);
                g.flush();
                g.setColor(1.0F, 1.0F, 1.0F, 1.0F);
            }
        }
    }

    private void drawHint(GuiGraphics g) {
        String s = this.ui.hint.isEmpty() && this.mapFree(this.mouseX, this.mouseY) ? this.mapHint : this.ui.hint;
        if (!s.isEmpty() && !this.ui.dragging()) {
            List<String> lines = wrap(s, 8.0F, 190.0F);
            float tw = 0.0F;

            for (String part : lines) {
                tw = Math.max(tw, TabletSkin.measure(part, 8.0F, false));
            }

            float bw = tw + 14.0F;
            float bh = lines.size() * 11 + 7;
            float x = Mth.clamp(this.mouseX + 12, 4.0F, this.w - bw - 4.0F);
            float y = this.mouseY + 14 + bh > this.h - 4 ? this.mouseY - bh - 6.0F : this.mouseY + 14;
            TabletSkin.shadow(g, x, y, bw, bh, 6.0F, 0.6F);
            TabletSkin.card(g, x, y, bw, bh, 6.0F, -15263977, -13421773);

            for (int i = 0; i < lines.size(); i++) {
                TabletSkin.label(g, lines.get(i), x + 7.0F, y + 9.0F + i * 11, 8.0F, -328966, tw + 1.0F);
            }
        }
    }

    public boolean mouseClicked(double realX, double realY, int button) {
        double mx = realX / this.k;
        double my = realY / this.k;
        int was = this.field;
        this.field = 0;
        this.commitField(was);
        if (this.ui.click(mx, my, button)) {
            return true;
        } else if (!this.map.isInside(mx, my)) {
            return false;
        } else if (button == 1) {
            if (this.aimingPylon >= 0) {
                this.stopAiming();
                return true;
            } else if (this.move < 0 && this.tool == TabletScreen.Tool.PAN) {
                int other = this.ghostAt(mx, my);
                if (other >= 0) {
                    this.removeGroup(other);
                    return true;
                } else if (this.attacking() && this.groups.size() > 1 && this.plan.target().isPresent() && this.markAt(mx, my) == this.plan.route().size() + 1) {
                    this.removeGroup(this.active);
                    return true;
                } else {
                    int mark = this.markAt(mx, my);
                    if (mark >= 0 && this.markPos(mark).isPresent()) {
                        this.removeMark(mark);
                    }

                    return true;
                }
            } else {
                this.move = -1;
                this.tool = TabletScreen.Tool.PAN;
                return true;
            }
        } else {
            if (button == 0 && this.aimingPylon < 0 && this.move < 0 && this.tool == TabletScreen.Tool.PAN) {
                if (this.log.clickMark(this.map, mx, my)) {
                    return true;
                }

                int mark = this.markAt(mx, my);
                if (mark >= 0) {
                    this.grab = mark;
                    this.grabMoved = false;
                    this.grabX = mx;
                    this.grabY = my;
                    return true;
                }

                int other = this.ghostAt(mx, my);
                if (other >= 0) {
                    if (this.attacking() && this.plan.target().isEmpty()) {
                        this.attackTarget(this.groups.get(other).plan().target().get());
                    } else {
                        this.select(other);
                    }

                    return true;
                }

                int leg = this.legAt(mx, my);
                if (leg >= 0 && this.plan.route().size() < 16) {
                    List<BlockPos> route = new ArrayList<>(this.plan.route());
                    route.add(leg, this.map.blockAt(this.legSpot[0], this.legSpot[1]));
                    this.remember();
                    this.plan = this.withRoute(route);
                    this.grab = leg + 1;
                    this.grabMoved = true;
                    this.spring(this.grab);
                    return true;
                }
            }

            return this.map.mouseClicked(mx, my, button);
        }
    }

    public boolean mouseDragged(double realX, double realY, int button, double realDx, double realDy) {
        double mx = realX / this.k;
        double my = realY / this.k;
        if (this.ui.dragged(mx)) {
            return true;
        } else if (this.grab >= 0) {
            if (!this.grabMoved && Math.abs(mx - this.grabX) + Math.abs(my - this.grabY) > 3.0) {
                this.remember();
                this.grabMoved = true;
            }

            if (this.grabMoved && this.grab < this.marks()) {
                this.plan = this.withMark(this.grab, this.map.blockAt(mx, my));
            }

            return true;
        } else if (this.map.mouseDragged(mx, my, button, realDx / this.k, realDy / this.k)) {
            this.log.stopPan();
            this.panGoal = null;
            return true;
        } else {
            return false;
        }
    }

    public boolean mouseReleased(double realX, double realY, int button) {
        double mx = realX / this.k;
        double my = realY / this.k;
        if (this.ui.release()) {
            return true;
        } else if (this.grab >= 0) {
            int mark = this.grab;
            this.grab = -1;
            if (this.grabMoved) {
                this.save();
            } else {
                this.openPoint(mark);
            }

            return true;
        } else {
            return this.map.mouseReleased(mx, my, button);
        }
    }

    public boolean mouseScrolled(double realX, double realY, double scrollX, double scrollY) {
        double mx = realX / this.k;
        double my = realY / this.k;
        if (pop != null && mx >= this.popBox[0] && mx < this.popBox[2] && my >= this.popBox[1] && my < this.popBox[3]) {
            this.scrollBy(pop, scrollY);
            return true;
        } else if (mx >= this.panelX && my >= 52.0) {
            this.scrollBy(this.side, scrollY);
            return true;
        } else {
            this.zoomGoal = 0.0;
            return this.map.mouseScrolled(mx, my, scrollY);
        }
    }

    private void scrollBy(TabletScreen.Page page, double delta) {
        int i = page.ordinal();
        this.scroll[i] = Mth.clamp(this.scroll[i] - (float)delta * 26.0F, 0.0F, this.room[i]);
    }

    public boolean keyPressed(int key, int scan, int modifiers) {
        if (this.field != 0) {
            StringBuilder s = this.typed[this.field];
            if (key == 259 && s.length() > 0) {
                s.setLength(s.length() - 1);
            } else if (key == 257 || key == 335) {
                int was = this.field;
                this.field = 0;
                if (was == 2) {
                    this.storePlan();
                } else {
                    this.commitField(was);
                }
            } else if (key == 256) {
                this.field = 0;
            }

            this.scroll[TabletScreen.Page.MODELS.ordinal()] = 0.0F;
            return true;
        } else {
            if (key == 256) {
                if (this.aimingPylon >= 0) {
                    this.stopAiming();
                    return true;
                }

                if (this.move >= 0 || this.tool != TabletScreen.Tool.PAN) {
                    this.move = -1;
                    this.tool = TabletScreen.Tool.PAN;
                    return true;
                }

                if (pop != null) {
                    this.closePop();
                    return true;
                }

                if (this.side != TabletScreen.Page.PLAN) {
                    this.open(TabletScreen.Page.PLAN);
                    return true;
                }
            }

            if (hasControlDown() && key == 90) {
                if (hasShiftDown()) {
                    this.restore(this.redo, this.undo);
                } else {
                    this.restore(this.undo, this.redo);
                }

                return true;
            } else if (hasControlDown() && key == 89) {
                this.restore(this.redo, this.undo);
                return true;
            } else if (key == 61 || key == 334) {
                this.zoom(1.0);
                return true;
            } else if (key == 45 || key == 333) {
                this.zoom(-1.0);
                return true;
            } else if (key == 261 && this.side == TabletScreen.Page.POINT && this.markPos(this.point).isPresent()) {
                this.removeMark(this.point);
                this.open(TabletScreen.Page.PLAN);
                return true;
            } else {
                return super.keyPressed(key, scan, modifiers);
            }
        }
    }

    public boolean charTyped(char c, int modifiers) {
        if (this.field == 0) {
            return super.charTyped(c, modifiers);
        } else {
            StringBuilder s = this.typed[this.field];
            if (this.field >= 3 ? (Character.isDigit(c) || c == '-' && s.length() == 0) && s.length() < 9 : c >= ' ' && c != 127 && s.length() < 28) {
                s.append(c);
            }

            this.scroll[TabletScreen.Page.MODELS.ordinal()] = 0.0F;
            return true;
        }
    }

    private boolean creative() {
        Player p = Minecraft.getInstance().player;
        return p != null && p.getAbilities().instabuild;
    }

    private int available(MunitionTypes type) {
        Player p = Minecraft.getInstance().player;
        if (this.creative()) {
            return 64;
        } else {
            return p == null ? 0 : p.getInventory().countItem(type.item());
        }
    }

    private int maxCount() {
        if (!this.chosenRamps().isEmpty()) {
            return this.chosenRamps().size();
        } else {
            return this.link != null ? 1 : Math.max(1, this.available(MunitionTypes.byId(this.plan.munition())));
        }
    }

    static List<GuidedMunition> loadedRamps() {
        Minecraft mc = Minecraft.getInstance();
        List<GuidedMunition> out = new ArrayList<>();
        if (mc.level != null && mc.player != null) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof GuidedMunition m && m.isIdle() && m.getVehicle() instanceof LaunchRail) {
                    out.add(m);
                }
            }

            out.sort(Comparator.comparingDouble(mx -> mx.distanceToSqr(mc.player)));
            return out;
        } else {
            return out;
        }
    }

    private List<GuidedMunition> chosenRamps() {
        List<GuidedMunition> loaded = loadedRamps();
        List<GuidedMunition> chosen = new ArrayList<>();
        Set<UUID> there = new HashSet<>();

        for (GuidedMunition m : loaded) {
            there.add(m.getUUID());
            if (rampsChosen.contains(m.getUUID())) {
                chosen.add(m);
            }
        }

        rampsChosen.retainAll(there);
        return chosen;
    }

    private void allRamps() {
        List<GuidedMunition> loaded = loadedRamps();
        if (loaded.isEmpty()) {
            this.showToast(Component.translatable("screen.irondrone.tablet.ramps_none"));
        } else {
            if (this.chosenRamps().size() == loaded.size()) {
                rampsChosen.clear();
            } else {
                loaded.forEach(m -> rampsChosen.add(m.getUUID()));
            }
        }
    }

    private void salvo(int count, int delay, int interval) {
        this.updatePlan(this.plan.withSalvo(new MissionPlan.Salvo(count, delay, interval)));
    }

    private int altitudeOf(double v) {
        return (int)Math.round(Mth.lerp(v, this.altitudeFloor(), 250.0));
    }

    private double altitude01() {
        int floor = this.altitudeFloor();
        return (double)(Math.max(this.plan.altitude(), floor) - floor) / (250 - floor);
    }

    private int altitudeFloor() {
        List<GuidedMunition> ramps = this.chosenRamps();
        GuidedMunition paired = this.pairedMunition();
        boolean cruise = !ramps.isEmpty()
            ? ramps.stream().anyMatch(m -> MunitionTypes.shown(m).group() == MunitionTypes.Group.MISSILE)
            : (
                paired != null
                    ? MunitionTypes.shown(paired).group() == MunitionTypes.Group.MISSILE
                    : this.link == null && MunitionTypes.byId(this.plan.munition()).group() == MunitionTypes.Group.MISSILE
            );
        return cruise ? 120 : 50;
    }

    private static Component seconds(int s) {
        return Component.translatable("screen.irondrone.tablet.seconds", new Object[]{s});
    }

    private static List<SitesPayload.Site> chosenBallistic() {
        List<SitesPayload.Site> out = new ArrayList<>();
        Set<Integer> there = new HashSet<>();

        for (SitesPayload.Site s : ClientTracks.sites()) {
            if (s.mine() && BallisticOrderPayload.ballistic(s.kind())) {
                there.add(s.id());
                if (ballisticChosen.contains(s.id()) && s.ammo() > 0) {
                    out.add(s);
                }
            }
        }

        ballisticChosen.retainAll(there);
        return out;
    }

    private int launchCount() {
        if (!chosenBallistic().isEmpty()) {
            return chosenBallistic().size();
        } else if (!this.chosenRamps().isEmpty()) {
            return this.chosenRamps().size();
        } else {
            return this.link != null ? 1 : Math.min(this.plan.salvo().count(), this.available(MunitionTypes.byId(this.plan.munition())));
        }
    }

    private void showToast(Component message) {
        if (this.toast == null || !this.toast.getString().equals(message.getString())) {
            Anim.mark("tablet.toast");
        }

        this.toast = message;
        this.toastError = true;
        Minecraft mc = Minecraft.getInstance();
        this.toastUntil = (mc.level == null ? 0L : mc.level.getGameTime()) + 60L;
    }

    private void showInfo(Component message) {
        this.showToast(message);
        this.toastError = false;
    }

    private MunitionTypes linkedType() {
        GuidedMunition paired = this.pairedMunition();
        if (paired != null) {
            return MunitionTypes.shown(paired);
        } else {
            for (MunitionTypes type : MunitionTypes.values()) {
                if (this.link != null && type.entity() != null && type.entity().getDescriptionId().equals(this.link.nameKey())) {
                    return type;
                }
            }

            return MunitionTypes.GERAN2;
        }
    }

    @Nullable
    private GuidedMunition pairedMunition() {
        Minecraft mc = Minecraft.getInstance();
        if (this.link != null && mc.level != null) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof GuidedMunition m && m.getUUID().equals(this.link.munition())) {
                    return m.isIdle() ? m : null;
                }
            }

            return null;
        } else {
            return null;
        }
    }

    @Nullable
    private Stores.Spec carrySpec() {
        if (this.pairedMunition() instanceof Stores.Carrier c) {
            return c.stores();
        } else {
            MunitionTypes kind = this.inventoryCarrier();
            return kind == null ? null : Stores.of(kind);
        }
    }

    @Nullable
    private MunitionTypes inventoryCarrier() {
        MunitionTypes kind = MunitionTypes.byId(this.plan.munition());
        return this.link == null && this.chosenRamps().isEmpty() && Stores.of(kind) != null ? kind : null;
    }

    private static BlockPos[] aimsOut(MunitionTypes kind) {
        return inventoryAims.computeIfAbsent(kind, k -> new BlockPos[Stores.of(k).pylons()]);
    }

    private boolean aimsShown() {
        return this.inventoryJet() && this.inventoryCarrier() != null;
    }

    @Nullable
    private BlockPos aimOf(int pylon) {
        MunitionTypes carrier = this.aimsShown() ? this.inventoryCarrier() : null;
        if (carrier != null && pylon >= 0 && this.pylonKind(pylon) != null) {
            BlockPos[] aims = aimsOut(carrier);
            return pylon < aims.length ? aims[pylon] : null;
        } else {
            return null;
        }
    }

    private void setAim(int pylon, @Nullable BlockPos aim) {
        MunitionTypes carrier = this.inventoryCarrier();
        if (carrier != null && pylon >= 0 && pylon < aimsOut(carrier).length) {
            aimsOut(carrier)[pylon] = aim;
        }
    }

    private void pressAim(int pylon) {
        if (this.aimingPylon == pylon) {
            this.stopAiming();
        } else {
            if (this.aimingPylon < 0) {
                this.toolBeforeAim = this.tool;
            }

            this.aimingPylon = pylon;
            this.aimPlaced = false;
            this.tool = TabletScreen.Tool.TARGET;
            this.showInfo(Component.translatable("screen.irondrone.tablet.pylon.aim.pick", new Object[]{pylon + 1}));
        }
    }

    private void clearAim(int pylon) {
        this.setAim(pylon, null);
        if (this.aimingPylon == pylon) {
            this.stopAiming();
        } else {
            this.save();
        }
    }

    private void stopAiming() {
        if (this.aimingPylon >= 0) {
            this.aimingPylon = -1;
            this.aimPlaced = false;
            this.tool = this.toolBeforeAim;
            this.save();
        }
    }

    private List<Long> sentAims() {
        MunitionTypes carrier = this.aimsShown() ? this.inventoryCarrier() : null;
        if (carrier == null) {
            return List.of();
        } else {
            MunitionTypes[] on = pylonsOut(carrier);
            BlockPos[] aims = aimsOut(carrier);
            List<Long> out = new ArrayList<>();
            boolean any = false;

            for (MunitionTypes kind : Stores.of(carrier).kinds()) {
                for (int i = 0; i < on.length; i++) {
                    if (on[i] == kind) {
                        BlockPos a = i < aims.length ? aims[i] : null;
                        any |= a != null;
                        out.add(a == null ? Long.MIN_VALUE : a.asLong());
                    }
                }
            }

            return any ? out : List.of();
        }
    }

    private static List<Long> aimsOf(StrikePlan.Group g) {
        MunitionTypes carrier = MunitionTypes.byId(g.plan().munition());
        Stores.Spec spec = Stores.of(carrier);
        if (spec != null && carrier.jet() && g.ramps().isEmpty() && !g.pylons().isEmpty() && !g.aims().stream().allMatch(a -> a == Long.MIN_VALUE)) {
            List<Long> out = new ArrayList<>();

            for (MunitionTypes kind : spec.kinds()) {
                for (int i = 0; i < g.pylons().size(); i++) {
                    if (g.pylons().get(i) == kind.ordinal()) {
                        out.add(i < g.aims().size() ? g.aims().get(i) : Long.MIN_VALUE);
                    }
                }
            }

            return out;
        } else {
            return List.of();
        }
    }

    private static MunitionTypes[] pylonsOut(MunitionTypes kind) {
        return inventoryPylons.computeIfAbsent(kind, k -> {
            Stores.Spec spec = Stores.of(k);
            MunitionTypes[] on = new MunitionTypes[spec.pylons()];
            Arrays.fill(on, spec.kinds().get(0));
            return on;
        });
    }

    @Nullable
    private MunitionTypes pylonKind(int pylon) {
        Stores.Spec spec = this.carrySpec();
        if (spec != null && pylon >= 0 && pylon < spec.pylons()) {
            GuidedMunition paired = this.pairedMunition();
            if (paired instanceof Stores.Carrier) {
                List<GuidedMunition> on = Stores.hung(paired);
                return pylon < on.size() ? MunitionTypes.of(on.get(pylon)) : null;
            } else {
                MunitionTypes[] on = pylonsOut(this.inventoryCarrier());
                return pylon < on.length ? on[pylon] : null;
            }
        } else {
            return null;
        }
    }

    private void setPylon(int pylon, @Nullable MunitionTypes kind) {
        Stores.Spec spec = this.carrySpec();
        if (spec != null && pylon >= 0 && pylon < spec.pylons() && (kind == null || spec.fits(kind))) {
            GuidedMunition paired = this.pairedMunition();
            if (paired instanceof Stores.Carrier) {
                MunitionTypes was = this.pylonKind(pylon);
                if (was == kind) {
                    return;
                }

                boolean main = this.hand == InteractionHand.MAIN_HAND;
                if (was != null) {
                    PacketDistributor.sendToServer(
                        new SetCarryPayload(main, paired.getId(), was.ordinal(), Stores.count(paired, was) - 1), new CustomPacketPayload[0]
                    );
                }

                if (kind != null) {
                    PacketDistributor.sendToServer(
                        new SetCarryPayload(main, paired.getId(), kind.ordinal(), Stores.count(paired, kind) + 1), new CustomPacketPayload[0]
                    );
                }
            } else {
                pylonsOut(this.inventoryCarrier())[pylon] = kind;
                if (kind == null) {
                    this.setAim(pylon, null);
                }
            }
        }
    }

    private int pickedOf(MunitionTypes kind) {
        MunitionTypes carrier = this.inventoryCarrier();
        int n = 0;
        if (carrier != null) {
            for (MunitionTypes on : pylonsOut(carrier)) {
                n += on == kind ? 1 : 0;
            }
        }

        return n;
    }

    private List<Integer> inventoryLoad() {
        MunitionTypes carrier = this.inventoryCarrier();
        if (carrier == null) {
            return List.of();
        } else {
            List<Integer> out = new ArrayList<>();

            for (MunitionTypes kind : Stores.of(carrier).kinds()) {
                out.add(this.pickedOf(kind));
            }

            return out;
        }
    }

    private Component pylonSide(int pylon) {
        BlockPos aim = this.aimOf(pylon);
        if (aim != null) {
            return Component.translatable("screen.irondrone.tablet.pylon.aim.at", new Object[]{aim.getX(), aim.getZ()});
        } else {
            Stores.Spec spec = this.carrySpec();
            return spec != null && spec.pylons() == 2
                ? Component.translatable(pylon == 0 ? "screen.irondrone.tablet.pylon.right" : "screen.irondrone.tablet.pylon.left")
                : Component.translatable("screen.irondrone.tablet.pylon.number", new Object[]{pylon + 1});
        }
    }

    private boolean inventoryOrion() {
        return this.link == null && MunitionTypes.byId(this.plan.munition()) == MunitionTypes.ORION && this.chosenRamps().isEmpty();
    }

    private boolean inventoryJet() {
        return this.link == null && MunitionTypes.byId(this.plan.munition()).jet() && this.chosenRamps().isEmpty();
    }

    private static int jetAltitudeOf(double v) {
        return (int)Math.round(Mth.lerp(v, 250.0, 1000.0) / 10.0) * 10;
    }

    private static int jetSpeedOf(double v) {
        return (int)Math.round(Mth.lerp(v, 150.0, 280.0) / 10.0) * 10;
    }

    static List<Entity> emptyRails() {
        Minecraft mc = Minecraft.getInstance();
        List<Entity> out = new ArrayList<>();
        if (mc.level != null && mc.player != null) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof LaunchRail rail && rail.hasRoom()) {
                    out.add(e);
                }
            }

            out.sort(Comparator.comparingDouble(ex -> ex.distanceToSqr(mc.player)));
            return out;
        } else {
            return out;
        }
    }

    private MunitionTypes railType() {
        MunitionTypes picked = MunitionTypes.byId(this.plan.munition());
        if (LaunchRail.fitsRamp(picked)) {
            return picked;
        } else {
            return !this.creative() && this.available(MunitionTypes.GERAN2) <= 0 && this.available(MunitionTypes.GERAN4) != 0
                ? MunitionTypes.GERAN4
                : MunitionTypes.GERAN2;
        }
    }

    private Component loadWhat() {
        MunitionTypes type = this.railType();
        Component name = Component.translatable("screen.irondrone.tablet.short." + type.id);
        return !this.creative() && this.available(type) <= 0
            ? Component.translatable("gui.irondrone.map.ramp.load_none", new Object[]{name})
            : Component.translatable("gui.irondrone.map.ramp.load", new Object[]{name, this.creative() ? "∞" : Integer.toString(this.available(type))});
    }

    private void loadRails(List<Entity> rails) {
        if (rails.isEmpty()) {
            this.showToast(Component.translatable("screen.irondrone.tablet.ramps_empty_none"));
        } else {
            MunitionTypes type = this.railType();
            if (!this.creative() && this.available(type) == 0) {
                this.showToast(Component.translatable("message.irondrone.no_munition", new Object[]{type.item().getDescription()}));
            } else {
                List<Integer> ids = rails.stream().<Integer>map(Entity::getId).limit(32L).toList();
                PacketDistributor.sendToServer(new LoadRailsPayload(this.hand == InteractionHand.MAIN_HAND, ids, type.id), new CustomPacketPayload[0]);
            }
        }
    }

    private MunitionTypes sentType() {
        if (this.pairedMunition() != null) {
            return MunitionTypes.of(this.pairedMunition());
        } else {
            List<GuidedMunition> ramps = this.chosenRamps();
            return ramps.isEmpty() ? MunitionTypes.byId(this.plan.munition()) : MunitionTypes.of(ramps.get(0));
        }
    }

    private void launch() {
        if (this.plan.target().isEmpty()) {
            this.showToast(Component.translatable("screen.irondrone.tablet.no_target"));
            this.tool = TabletScreen.Tool.TARGET;
        } else {
            List<Integer> sites = chosenBallistic().stream().map(SitesPayload.Site::id).limit(16L).toList();
            if (sites.isEmpty() && !ballisticChosen.isEmpty() && MunitionTypes.byId(this.plan.munition()).group() != MunitionTypes.Group.BALLISTIC) {
                this.showToast(Component.translatable("screen.irondrone.tablet.ballistic_empty"));
                ballisticChosen.clear();
            } else if (!sites.isEmpty()) {
                PacketDistributor.sendToServer(
                    new BallisticOrderPayload(this.hand == InteractionHand.MAIN_HAND, sites, this.plan.target().get()), new CustomPacketPayload[0]
                );
                ballisticChosen.clear();
                this.save();
                this.minecraft.setScreen(null);
            } else if (this.launchCount() == 0) {
                this.showToast(
                    Component.translatable("message.irondrone.no_munition", new Object[]{MunitionTypes.byId(this.plan.munition()).item().getDescription()})
                );
            } else {
                Vec3 target = Vec3.atBottomCenterOf((Vec3i)this.plan.target().get());
                MunitionTypes sent = this.pairedMunition() != null ? MunitionTypes.of(this.pairedMunition()) : MunitionTypes.byId(this.plan.munition());
                boolean close = this.chosenRamps().isEmpty()
                    ? LaunchPayload.tooClose(sent, this.path().get(0), target, rangeFree)
                    : this.chosenRamps().stream().allMatch(m -> LaunchPayload.tooClose(MunitionTypes.of(m), m.position(), target, rangeFree));
                if (close) {
                    int least = this.chosenRamps().isEmpty()
                        ? LaunchPayload.minRange(sent, rangeFree)
                        : this.chosenRamps().stream().mapToInt(m -> LaunchPayload.minRange(MunitionTypes.of(m), rangeFree)).max().orElse(200);
                    this.showToast(Component.translatable("message.irondrone.too_close", new Object[]{least}));
                } else {
                    List<UUID> ramps = this.chosenRamps().stream().<UUID>map(Entity::getUUID).limit(32L).toList();
                    PacketDistributor.sendToServer(
                        new LaunchPayload(
                            this.hand == InteractionHand.MAIN_HAND,
                            this.plan,
                            ramps,
                            this.inventoryLoad(),
                            this.inventoryJet() ? inventoryJetSpeed : 0,
                            inventoryJetAltitude,
                            inventoryJetMission.ordinal(),
                            this.sentAims(),
                            rangeFree
                        ),
                        new CustomPacketPayload[0]
                    );
                    rampsChosen.clear();
                    this.save();
                    pop = TabletScreen.Page.AIR;
                    this.minecraft.setScreen(null);
                }
            }
        }
    }

    private void save() {
        this.stash();
        PacketDistributor.sendToServer(
            new SavePlanPayload(this.hand == InteractionHand.MAIN_HAND, this.plan, new StrikePlan(this.groups, this.active)), new CustomPacketPayload[0]
        );
    }

    private void stash() {
        MunitionTypes kind = MunitionTypes.byId(this.plan.munition());
        List<Integer> pylons = new ArrayList<>();
        if (Stores.of(kind) != null) {
            for (MunitionTypes on : pylonsOut(kind)) {
                pylons.add(on == null ? -1 : on.ordinal());
            }
        }

        List<Long> aims = new ArrayList<>();
        if (Stores.of(kind) != null) {
            for (BlockPos a : aimsOut(kind)) {
                aims.add(a == null ? Long.MIN_VALUE : a.asLong());
            }
        }

        List<UUID> ramps = rampsChosen.stream().limit(32L).toList();
        this.groups
            .set(this.active, new StrikePlan.Group(this.plan, ramps, pylons, inventoryJetSpeed, inventoryJetAltitude, inventoryJetMission.ordinal(), aims));

        for (int i = 0; i < this.groups.size() && !ramps.isEmpty(); i++) {
            StrikePlan.Group g = this.groups.get(i);
            if (i != this.active && g.ramps().stream().anyMatch(rampsChosen::contains)) {
                this.groups.set(i, g.withRamps(g.ramps().stream().filter(id -> !rampsChosen.contains(id)).toList()));
            }
        }
    }

    private void adopt(StrikePlan.Group g) {
        this.plan = g.plan();
        inventoryAims.clear();
        rampsChosen.clear();
        rampsChosen.addAll(g.ramps());
        JetAutopilot.Mission[] tasks = JetAutopilot.Mission.values();
        if (g.speed() > 0) {
            inventoryJetSpeed = Mth.clamp(g.speed(), 150, 280);
            inventoryJetMission = tasks[Mth.clamp(g.jetMission(), 0, tasks.length - 1)];
        }

        if (g.jetAltitude() > 0) {
            inventoryJetAltitude = Mth.clamp(g.jetAltitude(), 250, 1000);
        }

        MunitionTypes kind = MunitionTypes.byId(this.plan.munition());
        Stores.Spec spec = Stores.of(kind);
        if (spec != null && !g.pylons().isEmpty()) {
            MunitionTypes[] on = new MunitionTypes[spec.pylons()];

            for (int i = 0; i < on.length; i++) {
                int o = i < g.pylons().size() ? g.pylons().get(i) : -1;
                MunitionTypes hung = o >= 0 && o < MunitionTypes.values().length ? MunitionTypes.values()[o] : null;
                on[i] = hung != null && spec.fits(hung) ? hung : null;
            }

            inventoryPylons.put(kind, on);
        }

        this.aimingPylon = -1;
        this.aimPlaced = false;
        if (spec != null) {
            BlockPos[] own = new BlockPos[spec.pylons()];

            for (int i = 0; i < own.length && i < g.aims().size(); i++) {
                own[i] = g.aims().get(i) == Long.MIN_VALUE ? null : BlockPos.of(g.aims().get(i));
            }

            inventoryAims.put(kind, own);
        }
    }

    private void take(int index) {
        this.active = index;
        this.adopt(this.groups.get(this.active));
        this.undo.clear();
        this.redo.clear();
        this.routeAt = Util.getMillis();
        this.save();
    }

    private void select(int index) {
        if (index != this.active && index >= 0 && index < this.groups.size()) {
            this.stash();
            this.take(index);
        }
    }

    private void addGroup() {
        if (this.groups.size() >= 12) {
            this.showToast(Component.translatable("screen.irondrone.tablet.attack.full", new Object[]{12}));
        } else {
            this.stash();
            StrikePlan.Group from = this.groups.get(this.active);
            MissionPlan p = from.plan();
            this.groups
                .add(
                    new StrikePlan.Group(
                        new MissionPlan(p.munition(), p.launch(), List.of(), Optional.empty(), p.altitude(), MissionPlan.Salvo.SINGLE),
                        List.of(),
                        from.pylons(),
                        from.speed(),
                        from.jetAltitude(),
                        from.jetMission()
                    )
                );
            this.take(this.groups.size() - 1);
            this.tool = TabletScreen.Tool.TARGET;
        }
    }

    private void removeGroup(int index) {
        if (this.groups.size() >= 2 && index >= 0 && index < this.groups.size()) {
            this.stash();
            this.groups.remove(index);
            if (index == this.active) {
                this.take(Math.min(this.active, this.groups.size() - 1));
            } else {
                this.active = this.active - (index < this.active ? 1 : 0);
                this.save();
            }
        }
    }

    private Optional<Vec3> groupStart(StrikePlan.Group g) {
        for (GuidedMunition m : g.ramps().isEmpty() ? List.<GuidedMunition>of() : this.rampsNow) {
            if (g.ramps().contains(m.getUUID())) {
                return Optional.of(m.position());
            }
        }

        return g.plan().launch().map(Vec3::atBottomCenterOf);
    }

    private MunitionTypes groupKind(StrikePlan.Group g) {
        for (GuidedMunition m : g.ramps().isEmpty() ? List.<GuidedMunition>of() : this.rampsNow) {
            if (g.ramps().contains(m.getUUID())) {
                return MunitionTypes.of(m);
            }
        }

        return MunitionTypes.byId(g.plan().munition());
    }

    private int groupCount(StrikePlan.Group g, Map<MunitionTypes, Integer> stock, boolean take) {
        if (!g.ramps().isEmpty()) {
            int n = 0;

            for (GuidedMunition m : this.rampsNow) {
                n += g.ramps().contains(m.getUUID()) ? 1 : 0;
            }

            return n;
        } else if (this.creative()) {
            return g.plan().salvo().count();
        } else {
            MunitionTypes kind = MunitionTypes.byId(g.plan().munition());
            int left = stock.computeIfAbsent(kind, this::available);
            int n = Math.min(g.plan().salvo().count(), left);
            if (take) {
                stock.put(kind, left - n);
            }

            return n;
        }
    }

    private static List<Integer> loadOf(StrikePlan.Group g) {
        MunitionTypes carrier = MunitionTypes.byId(g.plan().munition());
        Stores.Spec spec = Stores.of(carrier);
        if (spec != null && g.ramps().isEmpty()) {
            List<Integer> out = new ArrayList<>();

            for (MunitionTypes kind : spec.kinds()) {
                int n = 0;
                if (g.pylons().isEmpty()) {
                    for (MunitionTypes on : pylonsOut(carrier)) {
                        n += on == kind ? 1 : 0;
                    }
                }

                for (int o : g.pylons()) {
                    n += o == kind.ordinal() ? 1 : 0;
                }

                out.add(n);
            }

            return out;
        } else {
            return List.of();
        }
    }

    private void launchAll() {
        this.stash();
        List<Integer> sites = this.plan.target().isEmpty() ? List.of() : chosenBallistic().stream().map(SitesPayload.Site::id).limit(16L).toList();
        List<MassLaunchPayload.Order> orders = new ArrayList<>();
        Map<MunitionTypes, Integer> stock = new EnumMap<>(MunitionTypes.class);

        for (int i = 0; i < this.groups.size(); i++) {
            StrikePlan.Group g = this.groups.get(i);
            if (!g.plan().target().isEmpty() && (this.groupCount(g, stock, true) != 0 || i != this.active || sites.isEmpty())) {
                boolean jet = MunitionTypes.byId(g.plan().munition()).jet() && g.ramps().isEmpty();
                orders.add(
                    new MassLaunchPayload.Order(
                        i + 1,
                        g.plan(),
                        g.ramps(),
                        loadOf(g),
                        jet ? (g.speed() > 0 ? g.speed() : inventoryJetSpeed) : 0,
                        g.jetAltitude() > 0 ? g.jetAltitude() : inventoryJetAltitude,
                        g.speed() > 0 ? g.jetMission() : inventoryJetMission.ordinal(),
                        aimsOf(g)
                    )
                );
            }
        }

        if (orders.isEmpty() && sites.isEmpty()) {
            this.showToast(Component.translatable("screen.irondrone.tablet.attack.none"));
            this.tool = TabletScreen.Tool.TARGET;
        } else {
            if (!orders.isEmpty()) {
                PacketDistributor.sendToServer(new MassLaunchPayload(this.hand == InteractionHand.MAIN_HAND, orders, rangeFree), new CustomPacketPayload[0]);
            }

            if (!sites.isEmpty()) {
                PacketDistributor.sendToServer(
                    new BallisticOrderPayload(this.hand == InteractionHand.MAIN_HAND, sites, this.plan.target().get()), new CustomPacketPayload[0]
                );
            }

            ballisticChosen.clear();
            rampsChosen.clear();

            for (int ix = 0; ix < this.groups.size(); ix++) {
                this.groups.set(ix, this.groups.get(ix).withRamps(List.of()));
            }

            this.save();
            pop = TabletScreen.Page.AIR;
            this.minecraft.setScreen(null);
        }
    }

    private List<TabletMapView.Ghost> ghosts() {
        if (this.link == null && this.groups.size() >= 2) {
            List<TabletMapView.Ghost> out = new ArrayList<>();

            for (int i = 0; i < this.groups.size(); i++) {
                if (i != this.active) {
                    StrikePlan.Group g = this.groups.get(i);
                    out.add(new TabletMapView.Ghost(i + 1, this.groupStart(g), g.plan().route(), g.plan().target()));
                }
            }

            return out;
        } else {
            return List.of();
        }
    }

    private int rampGroupOf(UUID id) {
        for (int i = 0; i < this.groups.size(); i++) {
            if (i != this.active && this.groups.get(i).ramps().contains(id)) {
                return i + 1;
            }
        }

        return 0;
    }

    public void onClose() {
        this.save();
        super.onClose();
    }

    public List<Vec3> path() {
        List<Vec3> pts = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        GuidedMunition paired = this.pairedMunition();
        Optional.ofNullable(paired)
            .map(m -> m.position())
            .or(() -> this.plan.launch().map(Vec3::atBottomCenterOf))
            .or(() -> Optional.ofNullable(mc.player).map(p -> p.position()))
            .ifPresent(pts::add);
        this.plan.route().forEach(p -> pts.add(Vec3.atBottomCenterOf(p)));
        this.plan.target().ifPresent(p -> pts.add(Vec3.atBottomCenterOf(p)));
        return pts;
    }

    private final class Flow {
        final GuiGraphics g;
        final float x;
        final float w;
        final float base;
        final TabletScreen.Page page;
        final long at;
        float y;
        float clipTop;
        float clipBottom;
        float end = Float.NaN;
        int rows;
        boolean posed;
        boolean scrolling;

        Flow(GuiGraphics g, float x, float y, float w, TabletScreen.Page page, long at, float base) {
            this.g = g;
            this.x = x;
            this.y = y;
            this.w = w;
            this.page = page;
            this.at = at;
            this.base = base;
        }

        float row(float tall) {
            this.finish();
            float t = TabletScreen.this.library.motion
                ? Anim.out(((float)(Util.getMillis() - this.at - 30L) - 22.0F * Math.min(this.rows, 14)) / 230.0F)
                : 1.0F;
            this.rows++;
            if (t < 1.0F) {
                this.g.flush();
                this.g.setColor(1.0F, 1.0F, 1.0F, this.base * t);
                this.g.pose().pushPose();
                this.g.pose().translate(0.0F, (1.0F - t) * 8.0F, 0.0F);
                this.posed = true;
            }

            float top = this.y;
            this.y += tall;
            return top;
        }

        void finish() {
            if (this.posed) {
                this.g.flush();
                this.g.pose().popPose();
                this.g.setColor(1.0F, 1.0F, 1.0F, this.base);
                this.posed = false;
            }
        }

        boolean seen(float top, float tall) {
            return !this.scrolling || top + tall > this.clipTop && top < this.clipBottom;
        }

        void divider() {
            float top = this.row(11.0F);
            TabletSkin.rule(this.g, this.x, top + 5.0F, this.x + this.w, -14803426);
        }

        void note(String s) {
            for (String part : TabletScreen.wrap(s, 7.8F, this.w)) {
                float top = this.row(11.0F);
                TabletSkin.label(this.g, part, this.x, top + 5.5F, 7.8F, -9671572, this.w);
            }
        }

        void scroll(float bottom) {
            this.finish();
            this.scrolling = true;
            this.clipTop = this.y;
            this.clipBottom = bottom;
            this.g.flush();
            this.g
                .enableScissor(
                    Math.round((this.x - 8.0F) * TabletScreen.this.k),
                    Math.round(this.clipTop * TabletScreen.this.k),
                    Math.round((this.x + this.w + 8.0F) * TabletScreen.this.k),
                    Math.round(this.clipBottom * TabletScreen.this.k)
                );
            TabletScreen.this.ui.clip(this.x - 8.0F, this.clipTop, this.w + 16.0F, this.clipBottom - this.clipTop);
            this.y = this.y - TabletScreen.this.scroll[this.page.ordinal()];
        }

        void endScroll() {
            this.finish();
            int i = this.page.ordinal();
            float over = Math.max(0.0F, this.y + TabletScreen.this.scroll[i] - this.clipBottom);
            TabletScreen.this.room[i] = over;
            TabletScreen.this.scroll[i] = Mth.clamp(TabletScreen.this.scroll[i], 0.0F, over);
            this.g.flush();
            this.g.disableScissor();
            TabletScreen.this.ui.unclip();
            if (over > 0.0F) {
                float span = this.clipBottom - this.clipTop;
                float th = Math.max(14.0F, span * span / (span + over));
                float ty = this.clipTop + (span - th) * TabletScreen.this.scroll[i] / over;
                TabletSkin.round(this.g, this.x + this.w + 5.0F, ty, 1.6F, th, 0.8F, -12829636);
            }

            this.end = this.y + TabletScreen.this.scroll[i];
            this.y = this.clipBottom;
            this.scrolling = false;
        }
    }

    private static enum Page {
        PLAN,
        MODELS,
        OPTIONS,
        ATTACK,
        RAMPS,
        POINT,
        SQUAD,
        POSTS,
        AIR,
        PLANS,
        LOG,
        LAYERS,
        PREFS,
        HELP;
    }

    private record Tab(@Nullable TabletScreen.Page page, String sym, String title, int badge, Runnable press) {
    }

    private static enum Tool {
        PAN,
        START,
        WAYPOINT,
        TARGET;
    }
}
