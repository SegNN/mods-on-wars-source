package com.irondrone.client.map;

import com.irondrone.client.Geom;
import com.irondrone.client.JamClient;
import com.irondrone.client.JetClient;
import com.irondrone.client.RadarClient;
import com.irondrone.client.Ui;
import com.irondrone.entity.AirDefence;
import com.irondrone.entity.DroneOperatorEntity;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.Jamming;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.RadarTruckEntity;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.item.MissionPlan;
import com.irondrone.mission.AirDefenceSites;
import com.irondrone.mission.ClientTracks;
import com.irondrone.network.BallisticOrderPayload;
import com.irondrone.network.JammersPayload;
import com.irondrone.network.RadarContactsPayload;
import com.irondrone.network.SitesPayload;
import com.irondrone.network.TrackPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class TabletMapView {
    private static final int RADAR_COVER = -1381654;
    private static final int JAM_COVER = -1;
    private static final int JAM_LINK = -1056964609;
    private static final float VEHICLE_NEAR = 32.0F;
    private static final float VEHICLE_FAR = 20.0F;
    private static final float RAMP = 20.0F;
    private static final float UNIT = 32.0F;
    private static final float DRONE = 28.0F;
    private static final float HOSTILE = 14.0F;
    private static final float PLAYER = 18.0F;
    private static final float LAUNCH = 24.0F;
    private static final float WAYPOINT = 18.0F;
    private static final float TARGET = 30.0F;
    private static final float HIT = 24.0F;
    private static final double MIN_SCALE = 0.01;
    private static final double MAX_SCALE = 8.0;
    private static final int GRID = 485947126;
    private static final int BG = -16777216;
    private static final int PILL = -671088640;
    private static final int PILL_TEXT = -592138;
    private static final int PICK_RADIUS = 7;
    private static double camX;
    private static double camZ;
    private static double scale = 1.0;
    private static boolean placed;
    private final Supplier<MissionPlan> plan;
    private final Consumer<MissionPlan> edit;
    private int x;
    private int y;
    private int w;
    private int h;
    private int viewX;
    private int viewY;
    private final List<int[]> covered = new ArrayList<>();
    private int pillBottom = Integer.MAX_VALUE;
    private float scissorScale = 1.0F;
    private TabletMapView.Tool tool = TabletMapView.Tool.TARGET;
    private Supplier<List<GuidedMunition>> ramps = List::of;
    private Set<UUID> rampsChosen = Set.of();
    private boolean pressed;
    private boolean dragged;
    private double pressX;
    private double pressY;
    private BlockPos flagPos;
    private long flagPlaced = -4611686018427387904L;
    private boolean flagSeen;
    private int mouseX;
    private int mouseY;
    private Consumer<BlockPos> tap;
    private TabletMapView.GridLabels gridLabels;
    private TabletMapView.Overlay overlay = (g, m) -> {};
    private boolean ownHidden;
    private Supplier<List<Entity>> emptyRails = List::of;
    private Consumer<Entity> loadRail = e -> {};
    private Supplier<Component> loadWhat = Component::empty;
    private BooleanSupplier marking = () -> false;
    private Supplier<Optional<Vec3>> start = Optional::empty;
    private Set<Integer> ballisticChosen = Set.of();
    private Supplier<List<TabletMapView.Ghost>> ghosts = List::of;
    private ToIntFunction<UUID> rampGroup = id -> 0;
    private static final int ROUTE = -1;
    private static final int ROUTE_SHADOW = -1342177280;
    private static final int GHOST = -1929971978;
    private static final int GHOST_SHADOW = 1879048192;
    private static final int DEPOT = -1447447;
    private static final int STALE_SIGHTING = 600;

    public static void forgetView() {
        placed = false;
    }

    public TabletMapView(Supplier<MissionPlan> plan, Consumer<MissionPlan> edit) {
        this.plan = plan;
        this.edit = edit;
        if (!placed) {
            this.centerOnPlayer();
            placed = true;
        }
    }

    public void setBounds(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        this.viewX = x + w / 2;
        this.viewY = y + h / 2;
        this.covered.clear();
    }

    public void setViewCenter(int vx, int vy) {
        this.viewX = vx;
        this.viewY = vy;
    }

    public void setScissorScale(float k) {
        this.scissorScale = k;
    }

    public void setPillBottom(int y) {
        this.pillBottom = y;
    }

    public void cover(int x0, int y0, int x1, int y1) {
        this.covered.add(new int[]{x0, y0, x1, y1});
    }

    public TabletMapView.Tool tool() {
        return this.tool;
    }

    public void setBare(Consumer<BlockPos> tap) {
        this.tap = tap;
    }

    public void setGridLabels(TabletMapView.GridLabels labels) {
        this.gridLabels = labels;
    }

    public double worldX(double mouseX) {
        return camX + (mouseX - this.viewX) / scale;
    }

    public double worldZ(double mouseY) {
        return camZ + (mouseY - this.viewY) / scale;
    }

    public boolean panning() {
        return this.pressed && this.dragged;
    }

    public void setOverlay(TabletMapView.Overlay overlay) {
        this.overlay = overlay;
    }

    private static <T> Iterable<T> when(boolean on, Iterable<T> items) {
        return (Iterable<T>)(on ? items : List.of());
    }

    public void hideOwn() {
        this.ownHidden = true;
    }

    private List<SitesPayload.Site> sites() {
        return this.ownHidden ? ClientTracks.sites().stream().filter(s -> !s.mine()).toList() : ClientTracks.sites();
    }

    public double screenX(double worldX) {
        return this.sx(worldX);
    }

    public double screenY(double worldZ) {
        return this.sy(worldZ);
    }

    public void setEmptyRails(Supplier<List<Entity>> rails, Consumer<Entity> load, Supplier<Component> what) {
        this.emptyRails = rails;
        this.loadRail = load;
        this.loadWhat = what;
    }

    public void setMarking(BooleanSupplier marking) {
        this.marking = marking;
    }

    public void setStart(Supplier<Optional<Vec3>> start) {
        this.start = start;
    }

    public void setRamps(Supplier<List<GuidedMunition>> ramps, Set<UUID> chosen) {
        this.ramps = ramps;
        this.rampsChosen = chosen;
    }

    public void setBallistic(Set<Integer> chosen) {
        this.ballisticChosen = chosen;
    }

    @Nullable
    private SitesPayload.Site ballisticAt(double mouseX, double mouseY) {
        if (!TabletMapView.Layer.SITES.shown()) {
            return null;
        } else {
            for (SitesPayload.Site s : this.sites()) {
                if (s.mine()
                    && BallisticOrderPayload.ballistic(s.kind())
                    && Math.abs(this.sx(s.x()) - mouseX) <= 15.0
                    && Math.abs(this.sy(s.z()) - mouseY) <= 15.0) {
                    return s;
                }
            }

            return null;
        }
    }

    public void setTool(TabletMapView.Tool tool) {
        this.tool = tool;
    }

    public void setGroups(Supplier<List<TabletMapView.Ghost>> ghosts, ToIntFunction<UUID> rampGroup) {
        this.ghosts = ghosts;
        this.rampGroup = rampGroup;
    }

    public static void setScale(double s) {
        scale = Mth.clamp(s, 0.01, 8.0);
    }

    public static double scale() {
        return scale;
    }

    public static double[] saveView() {
        return new double[]{camX, camZ, scale};
    }

    public static void restoreView(double[] view) {
        camX = view[0];
        camZ = view[1];
        scale = view[2];
    }

    public void centerOnPlayer() {
        Player p = Minecraft.getInstance().player;
        if (p != null) {
            camX = p.getX();
            camZ = p.getZ();
        }
    }

    public void centerOn(BlockPos pos) {
        camX = pos.getX() + 0.5;
        camZ = pos.getZ() + 0.5;
    }

    public void panToward(double worldX, double worldZ, double t) {
        camX = camX + (worldX - camX) * t;
        camZ = camZ + (worldZ - camZ) * t;
    }

    public void apply(BlockPos pos) {
        MissionPlan p = this.plan.get();

        this.edit.accept(switch (this.tool) {
            case LAUNCH -> p.withLaunch(Optional.of(pos));
            case WAYPOINT -> p.withWaypoint(pos);
            case TARGET -> p.withTarget(Optional.of(pos));
        });
    }

    private double sx(double worldX) {
        return this.viewX + (worldX - camX) * scale;
    }

    private double sy(double worldZ) {
        return this.viewY + (worldZ - camZ) * scale;
    }

    public BlockPos blockAt(double mouseX, double mouseY) {
        return BlockPos.containing(camX + (mouseX - this.viewX) / scale, 0.0, camZ + (mouseY - this.viewY) / scale);
    }

    public boolean isInside(double mouseX, double mouseY) {
        if (!(mouseX < this.x) && !(mouseX >= this.x + this.w) && !(mouseY < this.y) && !(mouseY >= this.y + this.h)) {
            for (int[] r : this.covered) {
                if (mouseX >= r[0] && mouseX < r[2] && mouseY >= r[1] && mouseY < r[3]) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        g.fill(this.x, this.y, this.x + this.w, this.y + this.h, -16777216);
        g.enableScissor(
            Math.round(this.x * this.scissorScale),
            Math.round(this.y * this.scissorScale),
            Math.round((this.x + this.w) * this.scissorScale),
            Math.round((this.y + this.h) * this.scissorScale)
        );
        MapDraw.clip(this.x, this.y, this.w, this.h);
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.drawUnexplored(g);
        this.drawTerrain(g);
        g.fill(this.x, this.y, this.x + this.w, this.y + this.h, 805306368);
        if (TabletMapView.Layer.GRID.shown()) {
            this.drawGrid(g, mc.font);
        }

        if (this.tap == null) {
            this.drawGhosts(g);
            this.drawPlan(g, mouseX, mouseY);
        }

        this.overlay.draw(g, this);
        this.drawEntities(g, mc, partialTick);
        this.drawVignette(g);
        if (this.tap == null) {
            this.drawInfoPill(g, mc, mouseX, mouseY);
        }

        g.disableScissor();
    }

    private void drawInfoPill(GuiGraphics g, Minecraft mc, int mouseX, int mouseY) {
        int[] options = new int[]{10, 25, 50, 100, 250, 500, 1000, 2500, 5000, 10000, 25000};
        int blocks = options[options.length - 1];

        for (int o : options) {
            if (o * scale >= 48.0) {
                blocks = o;
                break;
            }
        }

        int len = (int)(blocks * scale);
        String scaleText = Component.translatable("gui.irondrone.map.scale", new Object[]{blocks}).getString();
        String coords = "";
        if (this.isInside(mouseX, mouseY)) {
            BlockPos b = this.blockAt(mouseX, mouseY);
            coords = "X " + b.getX() + "  Z " + b.getZ();
        }

        int px = this.x + 6;
        int py = Math.min(this.y + this.h - 6, this.pillBottom) - 16;
        int pw = 22 + len + mc.font.width(scaleText) + 14 + (coords.isEmpty() ? 0 : mc.font.width(coords) + 12);
        Ui.box(g, px, py, px + pw, py + 16, -671088640, -13750738);
        float ax = px + 9;
        float ay = py + 8;
        Geom.quad(g, ax, ay - 6.0F, ax, ay + 3.0F, ax - 4.0F, ay + 5.0F, ax - 4.0F, ay + 5.0F, -1118482, -1118482, -1118482, -1118482);
        Geom.quad(g, ax, ay - 6.0F, ax + 4.0F, ay + 5.0F, ax + 4.0F, ay + 5.0F, ax, ay + 3.0F, -9013642, -9013642, -9013642, -9013642);
        int bx = px + 20;
        int by = py + 11;
        g.fill(bx, by, bx + len + 1, by + 1, -592138);
        g.fill(bx, by - 4, bx + 1, by, -592138);
        g.fill(bx + len, by - 4, bx + len + 1, by, -592138);
        g.fill(bx + len / 2, by - 2, bx + len / 2 + 1, by, -592138);
        g.drawString(mc.font, scaleText, bx + len + 6, py + 4, -592138, false);
        if (!coords.isEmpty()) {
            g.drawString(mc.font, coords, bx + len + mc.font.width(scaleText) + 18, py + 4, -1, false);
        }
    }

    private void drawUnexplored(GuiGraphics g) {
        int c = 285212671;

        for (int d = -this.h; d < this.w; d += 9) {
            Geom.line(g, this.x + d, this.y + this.h, this.x + d + this.h, this.y, 1.0F, c, c);
        }
    }

    private void drawTerrain(GuiGraphics g) {
        double minX = camX - (this.viewX - this.x) / scale;
        double maxX = camX + (this.x + this.w - this.viewX) / scale;
        double minZ = camZ - (this.viewY - this.y) / scale;
        double maxZ = camZ + (this.y + this.h - this.viewY) / scale;
        int r = 512;
        RenderSystem.enableBlend();

        for (int rx = Mth.floor(minX / r); rx <= Mth.floor(maxX / r); rx++) {
            for (int rz = Mth.floor(minZ / r); rz <= Mth.floor(maxZ / r); rz++) {
                ResourceLocation tex = MapTileCache.texture(rx, rz);
                if (tex != null) {
                    g.pose().pushPose();
                    g.pose().translate(this.sx((double)rx * r), this.sy((double)rz * r), 0.0);
                    g.pose().scale((float)scale, (float)scale, 1.0F);
                    g.blit(tex, 0, 0, 0.0F, 0.0F, r, r, r, r);
                    g.pose().popPose();
                }
            }
        }

        RenderSystem.disableBlend();
    }

    private void drawGrid(GuiGraphics g, Font font) {
        int step = 16;

        while (step * scale < 60.0 && step < 65536) {
            step *= 2;
        }

        double minX = camX - (this.viewX - this.x) / scale;
        double minZ = camZ - (this.viewY - this.y) / scale;
        g.pose().pushPose();

        for (double gx = Math.floor(minX / step) * step; this.sx(gx) < this.x + this.w; gx += step) {
            int px = (int)this.sx(gx);
            g.fill(px, this.y, px + 1, this.y + this.h, 485947126);
            this.label(g, font, Integer.toString((int)gx), px + 2, this.y + 3);
        }

        for (double gz = Math.floor(minZ / step) * step; this.sy(gz) < this.y + this.h; gz += step) {
            int py = (int)this.sy(gz);
            g.fill(this.x, py, this.x + this.w, py + 1, 485947126);
            this.label(g, font, Integer.toString((int)gz), this.x + 3, py + 2);
        }

        g.pose().popPose();
    }

    private void label(GuiGraphics g, Font font, String text, int lx, int ly) {
        float k = 0.75F;
        int tw = (int)Math.ceil(font.width(text) * k) + 3;

        for (int[] r : this.covered) {
            if (lx + tw > r[0] && lx < r[2] && ly + 8 > r[1] && ly < r[3]) {
                return;
            }
        }

        if (lx >= this.x && lx + tw <= this.x + this.w) {
            if (this.gridLabels != null) {
                this.gridLabels.draw(g, text, lx, ly);
            } else {
                g.fill(lx, ly, lx + tw, ly + 8, -1610612736);
                g.pose().pushPose();
                g.pose().translate(lx + 1.5F, ly + 1, 0.0F);
                g.pose().scale(k, k, 1.0F);
                g.drawString(font, text, 0, 0, -5329234, false);
                g.pose().popPose();
            }
        }
    }

    private void drawVignette(GuiGraphics g) {
        int e = 18;
        int dark = 1879048192;
        int clear = 0;
        g.fillGradient(this.x, this.y, this.x + this.w, this.y + e, dark, clear);
        g.fillGradient(this.x, this.y + this.h - e, this.x + this.w, this.y + this.h, clear, dark);
        Geom.quad(g, this.x, this.y, this.x + e, this.y, this.x + e, this.y + this.h, this.x, this.y + this.h, dark, clear, clear, dark);
        Geom.quad(
            g,
            this.x + this.w - e,
            this.y,
            this.x + this.w,
            this.y,
            this.x + this.w,
            this.y + this.h,
            this.x + this.w - e,
            this.y + this.h,
            clear,
            dark,
            dark,
            clear
        );
    }

    private void drawGhosts(GuiGraphics g) {
        List<TabletMapView.Ghost> all = this.ghosts.get();
        if (!all.isEmpty()) {
            Font font = Minecraft.getInstance().font;
            Player player = Minecraft.getInstance().player;

            for (TabletMapView.Ghost ghost : all) {
                Vec3 from = ghost.start().orElse(player == null ? Vec3.ZERO : player.position());
                List<int[]> pts = new ArrayList<>();
                pts.add(new int[]{(int)this.sx(from.x), (int)this.sy(from.z)});

                for (BlockPos wp : ghost.route()) {
                    pts.add(new int[]{(int)this.sx(wp.getX() + 0.5), (int)this.sy(wp.getZ() + 0.5)});
                }

                ghost.target().ifPresent(t -> pts.add(new int[]{(int)this.sx(t.getX() + 0.5), (int)this.sy(t.getZ() + 0.5)}));

                for (int i = 1; i < pts.size(); i++) {
                    int[] a = pts.get(i - 1);
                    int[] b = pts.get(i);
                    MapDraw.line(g, a[0], a[1], b[0], b[1], 2, 1879048192);
                    MapDraw.line(g, a[0], a[1], b[0], b[1], 1, -1929971978);
                    MapDraw.chevron(g, a[0], a[1], b[0], b[1], -1929971978);
                }

                if (ghost.start().isPresent()) {
                    MapIcons.draw(g, MapIcons.Icon.RING, pts.get(0)[0], pts.get(0)[1], 13.0F, 0.0F, MapIcons.alpha(-1842205, 0.85F));
                }

                for (int i = 0; i < ghost.route().size(); i++) {
                    int[] w = pts.get(i + 1);
                    g.fill(w[0] - 2, w[1] - 2, w[0] + 2, w[1] + 2, 1879048192);
                    g.fill(w[0] - 1, w[1] - 1, w[0] + 1, w[1] + 1, -1929971978);
                }

                int[] end = pts.get(pts.size() - 1);
                if (ghost.target().isPresent()) {
                    MapMarks.target(g, end[0], end[1], -2500135);
                }

                if (pts.size() > 1 || ghost.start().isPresent()) {
                    boolean flag = ghost.target().isPresent();
                    this.markTab(
                        g,
                        font,
                        end[0] + (flag ? 14 : 9),
                        end[1] + (flag ? -13 : 0),
                        11,
                        Component.literal(Integer.toString(ghost.number())),
                        ghost.target().isPresent() ? -1 : -1842205,
                        null
                    );
                }
            }
        }
    }

    private void drawPlan(GuiGraphics g, int mouseX, int mouseY) {
        MissionPlan p = this.plan.get();
        Font font = Minecraft.getInstance().font;
        Player player = Minecraft.getInstance().player;
        Vec3 launch = this.start.get().or(() -> p.launch().map(Vec3::atBottomCenterOf)).orElse(player == null ? Vec3.ZERO : player.position());
        List<int[]> pts = new ArrayList<>();
        pts.add(new int[]{(int)this.sx(launch.x), (int)this.sy(launch.z)});

        for (BlockPos wp : p.route()) {
            pts.add(new int[]{(int)this.sx(wp.getX() + 0.5), (int)this.sy(wp.getZ() + 0.5)});
        }

        p.target().ifPresent(tx -> pts.add(new int[]{(int)this.sx(tx.getX() + 0.5), (int)this.sy(tx.getZ() + 0.5)}));

        for (int pass = 0; pass < 2; pass++) {
            for (int i = 1; i < pts.size(); i++) {
                int[] a = pts.get(i - 1);
                int[] b = pts.get(i);
                if (pass == 0) {
                    MapDraw.line(g, a[0], a[1], b[0], b[1], 2, -1342177280);
                } else {
                    MapDraw.line(g, a[0], a[1], b[0], b[1], 1, -1);
                    MapDraw.chevron(g, a[0], a[1], b[0], b[1], -1);
                }
            }
        }

        if (p.launch().isPresent()) {
            int[] l = pts.get(0);
            MapMarks.launch(g, l[0], l[1]);
            this.markTab(g, font, l[0] + 7, l[1], 15, Component.translatable("gui.irondrone.map.marker.launch"), -1842205, null);
        }

        for (int ix = 0; ix < p.route().size(); ix++) {
            int[] w = pts.get(ix + 1);
            boolean hover = Math.abs(mouseX - w[0]) <= 8 && Math.abs(mouseY - w[1]) <= 8;
            if (hover) {
                MapIcons.draw(g, MapIcons.Icon.RING, w[0], w[1], 29.0F, 0.0F, MapIcons.alpha(-1, 0.9F));
            }

            MapMarks.waypoint(g, w[0], w[1], ix + 1, hover);
        }

        long now = System.currentTimeMillis();
        BlockPos placedAt = p.target().orElse(null);
        if (!Objects.equals(placedAt, this.flagPos)) {
            this.flagPlaced = this.flagSeen ? now : -4611686018427387904L;
            this.flagPos = placedAt;
        }

        this.flagSeen = true;
        if (p.target().isPresent()) {
            int[] t = pts.get(pts.size() - 1);
            long age = now - this.flagPlaced;
            if (age >= 240L) {
                float ping = (float)((age - 240L) % 1800L) / 1800.0F;
                MapIcons.draw(g, MapIcons.Icon.RING, t[0] + 0.5F, t[1] + 0.5F, 7.0F + 22.0F * ping, 0.0F, MapIcons.alpha(-1, 0.75F * (1.0F - ping)));
            }

            MapMarks.target(g, t[0], t[1], age);
            double length = 0.0;
            double[] at = new double[]{launch.x, launch.z};

            for (BlockPos wp : p.route()) {
                length += Math.hypot(wp.getX() + 0.5 - at[0], wp.getZ() + 0.5 - at[1]);
                at = new double[]{wp.getX() + 0.5, wp.getZ() + 0.5};
            }

            BlockPos tp = p.target().get();
            length += Math.hypot(tp.getX() + 0.5 - at[0], tp.getZ() + 0.5 - at[1]);
            this.markTab(
                g,
                font,
                t[0] + 14,
                t[1] + -13,
                13,
                Component.translatable("gui.irondrone.map.marker.target"),
                -1,
                Component.translatable("screen.irondrone.tablet.flight_dist", new Object[]{(int)Math.round(length)})
            );
        }
    }

    private void markTab(GuiGraphics g, Font font, int x0, int cy, int h, Component name, int color, @Nullable Component extra) {
        int w = font.width(name) + 14 + (extra == null ? 0 : font.width(extra) + 5);
        int y0 = cy - h / 2;

        for (int[] r : this.covered) {
            if (x0 + w > r[0] && x0 < r[2] && y0 + h > r[1] && y0 < r[3]) {
                return;
            }
        }

        Ui.rect(g, x0, y0, x0 + w, y0 + h, -671088640, 486539263);
        Ui.tagDot(g, x0 + 6, cy + 0.5F, Ui.tone(color));
        int ty = cy - 3;
        g.drawString(font, name, x0 + 11, ty, -1, false);
        if (extra != null) {
            g.drawString(font, extra, x0 + 11 + font.width(name) + 5, ty, -6381922, false);
        }
    }

    private void drawEntities(GuiGraphics g, Minecraft mc, float partialTick) {
        if (mc.level != null) {
            Font font = mc.font;
            long now = System.currentTimeMillis();

            for (ClientTracks.Hit hit : when(TabletMapView.Layer.HITS.shown(), ClientTracks.hits())) {
                MapMarks.hit(g, (int)Math.round(this.sx(hit.x())), (int)Math.round(this.sy(hit.z())), (float)(now - hit.time()) / 1000.0F);
            }

            this.drawSites(g, font);
            if (!this.ownHidden) {
                this.drawOwn(g, mc, font, partialTick);
            }

            Set<Integer> shown = new HashSet<>();

            for (TrackPayload.Track t : ClientTracks.tracks()) {
                shown.add(t.id());
            }

            if (TabletMapView.Layer.OTHERS.shown()) {
                this.drawOthers(g, mc, font, partialTick, shown, now);
            }

            Player p = mc.player;
            if (p != null && this.tap == null) {
                Vec3 pos = p.getPosition(partialTick);
                MapMarks.player(g, (int)Math.round(this.sx(pos.x)), (int)Math.round(this.sy(pos.z)), p.getViewYRot(partialTick), true, -1);
            }
        }
    }

    private void drawOwn(GuiGraphics g, Minecraft mc, Font font, float partialTick) {
        long now = System.currentTimeMillis();
        if (TabletMapView.Layer.SITES.shown()) {
            this.drawEmptyRails(g, font, partialTick);
            this.drawRamps(g, font, partialTick);
        }

        MapDraw.Zones cover = new MapDraw.Zones();

        for (RadarContactsPayload.Radar r : RadarClient.radars()) {
            float radius = (float)(r.range() * scale);
            if (r.up() && radius > 12.0F && TabletMapView.Layer.RADAR.shown()) {
                cover.add((float)this.sx(r.x()), (float)this.sy(r.z()), radius, -1381654);
            }
        }

        cover.draw(g);

        for (RadarContactsPayload.Radar rx : when(TabletMapView.Layer.SITES.shown(), RadarClient.radars())) {
            float rxx = (float)this.sx(rx.x());
            float rz = (float)this.sy(rx.z());
            int color = rx.up() ? -1381654 : -6645094;
            MapIcons.draw(g, MapIcons.radar(rx.type())[1], rxx, rz, vehicleSize(), rx.yaw() + 180.0F, MapIcons.alpha(color, rx.up() ? 0.9F : 0.5F));
            MapIcons.draw(g, MapIcons.radar(rx.type())[0], rxx, rz, vehicleSize(), rx.yaw() + 180.0F, -1);
            Component name = Component.translatable(RadarTruckEntity.nameKey(rx.type()));
            Component info = Component.translatable(rx.up() ? "screen.irondrone.console.radar.up" : "screen.irondrone.console.radar.folded");
            this.tag(g, font, Math.round(rxx + 16.0F), Math.round(rz) - 10, name, info, color);
        }

        this.drawJammers(g, font);
        if (TabletMapView.Layer.OWN.shown()) {
            JetClient.drawOnMap(
                g,
                partialTick,
                39.2F,
                (x, z) -> new float[]{(float)this.sx(x), (float)this.sy(z)},
                (at, half, namex, infox, colour) -> this.tag(g, font, Math.round(at[0] + half + 4.0F), Math.round(at[1]) - 10, namex, infox, colour)
            );
        }

        for (TrackPayload.Track t : when(TabletMapView.Layer.OWN.shown(), ClientTracks.tracks())) {
            if (t.state() != GuidedMunition.State.DETONATED.ordinal()) {
                Entity live = mc.level.getEntity(t.id());
                Vec3 pos = live != null ? live.getPosition(partialTick) : new Vec3(t.x(), t.y(), t.z());
                float yaw = live != null ? live.getViewYRot(partialTick) : t.yaw();
                float fx = (float)this.sx(pos.x);
                float fz = (float)this.sy(pos.z);
                int ex = (int)fx;
                int ez = (int)fz;
                MapDraw.dotted(g, ex, ez, (int)this.sx(t.targetX()), (int)this.sy(t.targetZ()), -2130706433);
                GuidedMunition.State state = GuidedMunition.State.values()[Mth.clamp(t.state(), 0, GuidedMunition.State.values().length - 1)];
                int color = stateColor(state);
                MapIcons.Icon icon = droneIcon(t.type());

                MapIcons.Icon glow = switch (icon) {
                    case BANDEROL -> MapIcons.Icon.BANDEROL_GLOW;
                    case STORM_SHADOW -> MapIcons.Icon.STORM_SHADOW_GLOW;
                    case TAURUS -> MapIcons.Icon.TAURUS_GLOW;
                    case NEPTUNE -> MapIcons.Icon.NEPTUNE_GLOW;
                    case KH101 -> MapIcons.Icon.KH101_GLOW;
                    case ATACMS -> MapIcons.Icon.ATACMS_GLOW;
                    case ISKANDER_MISSILE -> MapIcons.Icon.ISKANDER_MISSILE_GLOW;
                    case FP5 -> MapIcons.Icon.FP5_GLOW;
                    case GERAN4 -> MapIcons.Icon.GERAN4_GLOW;
                    case GERAN5 -> MapIcons.Icon.GERAN5_GLOW;
                    case FP1 -> MapIcons.Icon.FP1_GLOW;
                    case FP2 -> MapIcons.Icon.FP2_GLOW;
                    case HORNET -> MapIcons.Icon.HORNET_GLOW;
                    case P1_SUN -> MapIcons.Icon.P1_SUN_GLOW;
                    case YOLKA -> MapIcons.Icon.YOLKA_GLOW;
                    case LANCET -> MapIcons.Icon.LANCET_GLOW;
                    case ORION -> MapIcons.Icon.ORION_GLOW;
                    case MQ9 -> MapIcons.Icon.MQ9_GLOW;
                    default -> MapIcons.Icon.GERAN2_GLOW;
                };
                MapIcons.draw(g, glow, fx, fz, 28.0F, yaw + 180.0F, MapIcons.alpha(color, 0.85F));
                MapIcons.draw(g, icon, fx, fz, 28.0F, yaw + 180.0F, -1);
                if (state == GuidedMunition.State.DIVE && now / 250L % 2L == 0L) {
                    MapIcons.draw(g, MapIcons.Icon.DIVE, fx, fz, 36.0F, 0.0F, MapIcons.alpha(-1, 1.0F));
                }

                Component name = Component.translatable("screen.irondrone.tablet.short." + t.type());
                Component info = Component.translatable(
                    "gui.irondrone.map.track", new Object[]{(int)pos.y, Component.translatable("gui.irondrone.state." + state.name().toLowerCase(Locale.ROOT))}
                );
                this.tag(g, font, ex + 17, ez - 10, name, info, color);
            }
        }
    }

    private void drawJammers(GuiGraphics g, Font font) {
        List<JammersPayload.Site> jammers = JamClient.jammers();
        MapDraw.Zones drowned = new MapDraw.Zones();

        for (JammersPayload.Site j : jammers) {
            if (j.on()) {
                float jx = (float)this.sx(j.x());
                float jz = (float)this.sy(j.z());
                float gnss = (float)(j.gnss() * scale);
                if (gnss > 12.0F && TabletMapView.Layer.JAMMERS.shown()) {
                    drowned.add(jx, jz, gnss, -1);
                }

                int link = Math.round((float)(Jamming.lostRadius(j.link()) * scale));
                if (link > 6 && TabletMapView.Layer.JAMMERS.shown()) {
                    MapDraw.circle(g, Math.round(jx), Math.round(jz), link, -1056964609);
                }
            }
        }

        drowned.draw(g);

        for (JammersPayload.Site jxx : when(TabletMapView.Layer.SITES.shown(), jammers)) {
            float jxxx = (float)this.sx(jxx.x());
            float jzx = (float)this.sy(jxx.z());
            MapIcons.Icon[] icons = MapIcons.jammer(jxx.kind());
            MapIcons.Icon top = icons[0];
            MapIcons.Icon glow = icons[1];
            float size = vehicleSize() * MapIcons.jammerScale(jxx.kind());
            int color = jxx.on() ? -1 : -6645094;
            MapIcons.draw(g, glow, jxxx, jzx, size, jxx.yaw() + 180.0F, MapIcons.alpha(color, jxx.on() ? 0.9F : 0.5F));
            MapIcons.draw(g, top, jxxx, jzx, size, jxx.yaw() + 180.0F, -1);
            this.tag(
                g,
                font,
                Math.round(jxxx + size / 2.0F + 4.0F),
                Math.round(jzx) - 10,
                Component.translatable("entity.irondrone." + jxx.kind()),
                Component.translatable(jxx.on() ? "gui.irondrone.map.jammer.on" : "gui.irondrone.map.jammer.off"),
                color
            );
        }
    }

    private void drawOthers(GuiGraphics g, Minecraft mc, Font font, float partialTick, Set<Integer> shown, long now) {
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof GuidedMunition m && m.isFlying() && shown.add(m.getId())) {
                Vec3 pos = m.getPosition(partialTick);
                float hx = (float)this.sx(pos.x);
                float hz = (float)this.sy(pos.z);
                float ping = (float)(now % 1200L) / 1200.0F;
                MapIcons.draw(g, MapIcons.Icon.RING, hx, hz, 14.0F * (1.0F + 1.4F * ping), 0.0F, MapIcons.alpha(-1, 0.9F * (1.0F - ping)));
                MapIcons.draw(g, MapIcons.Icon.HOSTILE, hx, hz, 14.0F);
            }
        }

        for (RadarContactsPayload.Contact c : RadarClient.contacts()) {
            if (shown.add(c.id())) {
                float hx = (float)this.sx(c.x());
                float hz = (float)this.sy(c.z());
                float ping = (float)(now % 1200L) / 1200.0F;
                MapIcons.draw(g, MapIcons.Icon.RING, hx, hz, 14.0F * (1.0F + 1.4F * ping), 0.0F, MapIcons.alpha(-1, 0.9F * (1.0F - ping)));
                MapIcons.draw(g, MapIcons.Icon.HOSTILE, hx, hz, 14.0F);
                this.tag(
                    g,
                    font,
                    (int)hx + 12,
                    (int)hz - 10,
                    Component.translatable("screen.irondrone.tablet.short." + c.type()),
                    Component.translatable("gui.irondrone.map.radar_contact", new Object[]{(int)c.y()}),
                    -1
                );
            }
        }
    }

    private void drawSites(GuiGraphics g, Font font) {
        List<List<SitesPayload.Site>> groups = new ArrayList<>();

        for (SitesPayload.Site site : this.sites()) {
            int ex = (int)this.sx(site.x());
            int ez = (int)this.sy(site.z());
            List<SitesPayload.Site> into = null;

            for (List<SitesPayload.Site> group : groups) {
                SitesPayload.Site first = group.get(0);
                if (first.mine() == site.mine() && Math.abs(this.sx(first.x()) - ex) < 16.0 && Math.abs(this.sy(first.z()) - ez) < 12.0) {
                    into = group;
                    break;
                }
            }

            if (into == null) {
                groups.add(into = new ArrayList<>());
            }

            into.add(site);
        }

        MapDraw.Zones supplied = new MapDraw.Zones();
        MapDraw.Zones reached = new MapDraw.Zones();
        boolean every = Screen.hasAltDown();

        for (SitesPayload.Site site : this.sites()) {
            float radius = (float)(site.bearing() * scale);
            if (site.kind() == 11 && radius > 12.0F && TabletMapView.Layer.DEPOTS.shown()) {
                supplied.add((float)this.sx(site.x()), (float)this.sy(site.z()), radius, siteColor(site));
            }
        }

        supplied.draw(g);

        for (SitesPayload.Site sitex : this.sites()) {
            boolean pilot = sitex.kind() == 26;
            if (pilot || AirDefenceSites.shoots(sitex.kind())) {
                double reach = pilot ? (sitex.bearing() > 0.0F ? sitex.bearing() : 600.0) : AirDefence.engageRange(sitex.kind());
                float radius = (float)(reach * scale);
                if (every && radius > 4.0F) {
                    MapDraw.zone(g, (float)this.sx(sitex.x()), (float)this.sy(sitex.z()), radius, siteColor(sitex), reach);
                } else if (radius > 12.0F && TabletMapView.Layer.REACH.shown()) {
                    reached.add((float)this.sx(sitex.x()), (float)this.sy(sitex.z()), radius, siteColor(sitex));
                }
            }
        }

        reached.draw(g);
        List<int[]> tags = new ArrayList<>();

        for (List<SitesPayload.Site> groupx : when(TabletMapView.Layer.SITES.shown(), groups)) {
            SitesPayload.Site sitexx = groupx.get(0);
            int ex = (int)this.sx(sitexx.x());
            int ez = (int)this.sy(sitexx.z());
            int color = siteColor(sitexx);
            boolean gepard = AirDefence.gun(sitexx.kind());
            boolean post = sitexx.kind() == 10;
            boolean depot = sitexx.kind() == 11;
            boolean battery = AirDefenceSites.artillery(sitexx.kind());
            boolean pilot = sitexx.kind() == 26;
            float size = pilot ? vehicleSize() * 1.0F : vehicleSize();
            MapIcons.Icon[] top = pilot ? MapIcons.operator(sitexx.reserve()) : topIcon(sitexx.kind());
            if (sitexx.mine() && groupx.stream().anyMatch(s -> this.ballisticChosen.contains(s.id()))) {
                MapIcons.draw(g, MapIcons.Icon.RING, ex, ez, vehicleSize() + 10.0F, 0.0F, -1842205);
            }

            boolean idle = !sitexx.mine()
                ? sitexx.seen() > 600
                : (!depot && !battery ? sitexx.mode() == Strela10Entity.Mode.OFF.ordinal() && !sitexx.manned() : sitexx.ammo() <= 0);
            float turn = pilot && MapIcons.upright(sitexx.reserve()) ? 0.0F : sitexx.heading() + (depot ? -90 : 180);
            MapIcons.draw(g, top[1], ex, ez, size, turn, MapIcons.alpha(color, idle ? 0.5F : 0.9F));
            MapIcons.draw(g, top[0], ex, ez, size, turn, idle ? -4408132 : -1);
            if (groupx.size() > 1) {
                String n = Integer.toString(groupx.size());
                MapIcons.draw(g, MapIcons.Icon.WAYPOINT_PLATE, ex + 13, ez - 12, 15.0F);
                MapIcons.draw(g, MapIcons.Icon.WAYPOINT_RIM, ex + 13, ez - 12, 15.0F, 0.0F, color);
                g.drawString(font, n, ex + 13 - font.width(n) / 2 + (n.length() > 1 ? 0 : 1), ez - 15, -1, false);
            } else if (!sitexx.mine()) {
                if (Math.abs(this.mouseX - ex) <= 15 && Math.abs(this.mouseY - ez) <= 15) {
                    Component name = Component.translatable(
                        post
                            ? "gui.irondrone.map.site.post"
                            : (
                                depot
                                    ? "gui.irondrone.map.site.depot"
                                    : (
                                        battery
                                            ? artilleryName(sitexx.kind())
                                            : (pilot ? DroneOperatorEntity.unitKey(sitexx.reserve()) : AirDefence.nameKey(sitexx.kind()))
                                    )
                            )
                    );
                    Component info = sitexx.seen() < 60
                        ? Component.translatable("gui.irondrone.map.site.seen.now")
                        : Component.translatable("gui.irondrone.map.site.seen", new Object[]{sitexx.seen() / 60});
                    this.tag(g, font, ex + 21, ez - 10, name, info, color);
                }
            } else if (depot) {
                if (Math.abs(this.mouseX - ex) <= 15 && Math.abs(this.mouseY - ez) <= 15) {
                    this.tag(
                        g,
                        font,
                        ex + 21,
                        ez - 10,
                        Component.translatable("gui.irondrone.map.site.depot"),
                        Component.translatable("gui.irondrone.map.site.depot.info", new Object[]{sitexx.ammo(), Math.round(sitexx.bearing())}),
                        color
                    );
                }
            } else if (battery) {
                if (Math.abs(this.mouseX - ex) <= 15 && Math.abs(this.mouseY - ez) <= 15) {
                    float reach = (float)(sitexx.bearing() * scale);
                    if (reach > 12.0F) {
                        MapDraw.zone(g, ex, ez, reach, color, sitexx.bearing());
                    }

                    Component info = BallisticOrderPayload.ballistic(sitexx.kind())
                        ? Component.translatable(
                            this.ballisticChosen.contains(sitexx.id()) ? "gui.irondrone.map.ballistic.chosen" : "gui.irondrone.map.ballistic.pick",
                            new Object[]{sitexx.ammo()}
                        )
                        : Component.translatable(
                            "gui.irondrone.map.site.artillery.info",
                            new Object[]{
                                sitexx.ammo(),
                                Component.translatable(
                                    sitexx.mode() != 0 ? "gui.irondrone.map.site.artillery.ready" : "gui.irondrone.map.site.artillery.stowed"
                                )
                            }
                        );
                    this.tag(g, font, ex + 21, ez - 10, Component.translatable(artilleryName(sitexx.kind())), info, color);
                }
            } else if (pilot) {
                if (Math.abs(this.mouseX - ex) <= 15 && Math.abs(this.mouseY - ez) <= 15) {
                    this.tag(
                        g,
                        font,
                        ex + 21,
                        ez - 10,
                        Component.translatable(DroneOperatorEntity.unitKey(sitexx.reserve())),
                        operatorInfo(sitexx.reserve(), sitexx.mode(), sitexx.ammo() > 0),
                        color
                    );
                }
            } else {
                int max = AirDefence.maxAmmo(sitexx.kind());
                int pips = gepard ? 8 : max;
                int full = gepard ? (int)Math.ceil(8.0F * sitexx.ammo() / max) : sitexx.ammo();
                int pw = gepard ? 2 : 3;
                int width = pips * (pw + 1) - 1;
                int px0 = ex - width / 2;
                int py0 = ez + Math.round(vehicleSize() / 2.0F) + 1;
                g.fill(px0 - 2, py0 - 1, px0 + width + 2, py0 + 3, -536870912);

                for (int i = 0; i < pips; i++) {
                    int x0 = px0 + i * (pw + 1);
                    g.fill(x0, py0, x0 + pw, py0 + 2, i < full ? color : 1090519039);
                }

                boolean hover = Math.abs(this.mouseX - ex) <= 15 && Math.abs(this.mouseY - ez) <= 15;
                if (hover) {
                    Strela10Entity.Mode mode = Strela10Entity.Mode.values()[Mth.clamp(sitexx.mode(), 0, 2)];
                    Component control = sitexx.manned()
                        ? Component.translatable("gui.irondrone.map.site.manned")
                        : Component.translatable("gui.irondrone.map.site.mode." + mode.name().toLowerCase(Locale.ROOT));
                    Component name = Component.translatable(AirDefence.nameKey(sitexx.kind()));
                    Component info = Component.translatable("gui.irondrone.map.site.info", new Object[]{sitexx.ammo(), max, sitexx.reserve(), control});
                    int[] box = new int[]{ex + 21, ez - 10, ex + 27 + Math.max(font.width(name), font.width(info)), ez + 10};
                    if (hover || tags.stream().noneMatch(t -> box[0] < t[2] && t[0] < box[2] && box[1] < t[3] && t[1] < box[3])) {
                        tags.add(box);
                        this.tag(g, font, box[0], box[1], name, info, color);
                    }
                }
            }
        }
    }

    private static float vehicleSize() {
        float t = (float)Mth.clamp(Math.log(scale * 4.0) / Math.log(4.0), 0.0, 1.0);
        return Mth.lerp(t, 20.0F, 32.0F);
    }

    private static String artilleryName(byte kind) {
        return switch (kind) {
            case 12 -> "entity.irondrone.himars";
            case 13 -> "entity.irondrone.tornado";
            case 14 -> "entity.irondrone.akatsiya";
            default -> "entity.irondrone.m109";
            case 16 -> "entity.irondrone.pzh2000";
            case 19 -> "entity.irondrone.tos2";
            case 22 -> "entity.irondrone.himars_atacms";
            case 23 -> "entity.irondrone.iskander";
            case 25 -> "entity.irondrone.neptune";
        };
    }

    public static Component operatorInfo(int unit, int mode, boolean flying) {
        Strela10Entity.Mode m = Strela10Entity.Mode.values()[Mth.clamp(mode, 0, 2)];
        if (m == Strela10Entity.Mode.OFF) {
            return Component.translatable("gui.irondrone.map.site.operator.off");
        } else {
            String whose = (unit >= 2 ? "gui.irondrone.map.site.gunner." : "gui.irondrone.map.site.operator.") + m.name().toLowerCase(Locale.ROOT);
            String busy = unit == 0 ? "gui.irondrone.map.site.operator.flying" : "gui.irondrone.map.site.gunner.busy";
            return Component.translatable(
                "gui.irondrone.map.site.operator.info",
                new Object[]{Component.translatable(whose), Component.translatable(flying ? busy : "gui.irondrone.map.site.operator.waiting")}
            );
        }
    }

    public static MapIcons.Icon[] topIcon(byte kind) {
        return switch (kind) {
            case 1 -> new MapIcons.Icon[]{MapIcons.Icon.GEPARD_TOP, MapIcons.Icon.GEPARD_TOP_GLOW};
            case 2 -> new MapIcons.Icon[]{MapIcons.Icon.SKYNEX_TOP, MapIcons.Icon.SKYNEX_TOP_GLOW};
            case 3 -> new MapIcons.Icon[]{MapIcons.Icon.DERIVATSIYA_TOP, MapIcons.Icon.DERIVATSIYA_TOP_GLOW};
            case 4 -> new MapIcons.Icon[]{MapIcons.Icon.TOR_TOP, MapIcons.Icon.TOR_TOP_GLOW};
            case 5 -> new MapIcons.Icon[]{MapIcons.Icon.ROLAND_TOP, MapIcons.Icon.ROLAND_TOP_GLOW};
            case 6, 29 -> new MapIcons.Icon[]{MapIcons.Icon.PANTSIR_TOP, MapIcons.Icon.PANTSIR_TOP_GLOW};
            case 7 -> new MapIcons.Icon[]{MapIcons.Icon.SHILKA_TOP, MapIcons.Icon.SHILKA_TOP_GLOW};
            case 8 -> new MapIcons.Icon[]{MapIcons.Icon.TUNGUSKA_TOP, MapIcons.Icon.TUNGUSKA_TOP_GLOW};
            case 9 -> new MapIcons.Icon[]{MapIcons.Icon.AVENGER_TOP, MapIcons.Icon.AVENGER_TOP_GLOW};
            case 10 -> new MapIcons.Icon[]{MapIcons.Icon.KP_TOP, MapIcons.Icon.KP_TOP_GLOW};
            case 11 -> new MapIcons.Icon[]{MapIcons.Icon.CONTAINER_CAMO_TOP, MapIcons.Icon.CONTAINER_CAMO_TOP_GLOW};
            case 12, 22 -> new MapIcons.Icon[]{MapIcons.Icon.HIMARS_TOP, MapIcons.Icon.HIMARS_TOP_GLOW};
            case 13 -> new MapIcons.Icon[]{MapIcons.Icon.TORNADO_TOP, MapIcons.Icon.TORNADO_TOP_GLOW};
            case 14 -> new MapIcons.Icon[]{MapIcons.Icon.AKATSIYA_TOP, MapIcons.Icon.AKATSIYA_TOP_GLOW};
            case 15 -> new MapIcons.Icon[]{MapIcons.Icon.M109_TOP, MapIcons.Icon.M109_TOP_GLOW};
            case 16 -> new MapIcons.Icon[]{MapIcons.Icon.PZH2000_TOP, MapIcons.Icon.PZH2000_TOP_GLOW};
            case 17 -> new MapIcons.Icon[]{MapIcons.Icon.BUK_TOP, MapIcons.Icon.BUK_TOP_GLOW};
            case 18 -> new MapIcons.Icon[]{MapIcons.Icon.BUK_M3_TOP, MapIcons.Icon.BUK_M3_TOP_GLOW};
            case 19 -> new MapIcons.Icon[]{MapIcons.Icon.TOS2_TOP, MapIcons.Icon.TOS2_TOP_GLOW};
            case 20 -> new MapIcons.Icon[]{MapIcons.Icon.IRIS_T_TOP, MapIcons.Icon.IRIS_T_TOP_GLOW};
            case 21 -> new MapIcons.Icon[]{MapIcons.Icon.S300_TOP, MapIcons.Icon.S300_TOP_GLOW};
            case 23 -> new MapIcons.Icon[]{MapIcons.Icon.ISKANDER_TOP, MapIcons.Icon.ISKANDER_TOP_GLOW};
            case 24 -> new MapIcons.Icon[]{MapIcons.Icon.PATRIOT_TOP, MapIcons.Icon.PATRIOT_TOP_GLOW};
            case 25 -> new MapIcons.Icon[]{MapIcons.Icon.NEPTUNE_TOP, MapIcons.Icon.NEPTUNE_TOP_GLOW};
            case 26 -> new MapIcons.Icon[]{MapIcons.Icon.OPERATOR_TOP, MapIcons.Icon.OPERATOR_TOP_GLOW};
            default -> new MapIcons.Icon[]{MapIcons.Icon.STRELA10_TOP, MapIcons.Icon.STRELA10_TOP_GLOW};
            case 28 -> new MapIcons.Icon[]{MapIcons.Icon.OSA_TOP, MapIcons.Icon.OSA_TOP_GLOW};
        };
    }

    private static MapIcons.Icon droneIcon(String type) {
        return switch (type) {
            case "banderol" -> MapIcons.Icon.BANDEROL;
            case "storm_shadow" -> MapIcons.Icon.STORM_SHADOW;
            case "taurus" -> MapIcons.Icon.TAURUS;
            case "neptune" -> MapIcons.Icon.NEPTUNE;
            case "kh101" -> MapIcons.Icon.KH101;
            case "atacms" -> MapIcons.Icon.ATACMS;
            case "iskander" -> MapIcons.Icon.ISKANDER_MISSILE;
            case "fp5" -> MapIcons.Icon.FP5;
            case "geran4" -> MapIcons.Icon.GERAN4;
            case "geran5" -> MapIcons.Icon.GERAN5;
            case "fp1" -> MapIcons.Icon.FP1;
            case "fp2" -> MapIcons.Icon.FP2;
            case "hornet" -> MapIcons.Icon.HORNET;
            case "p1_sun" -> MapIcons.Icon.P1_SUN;
            case "yolka" -> MapIcons.Icon.YOLKA;
            case "lancet" -> MapIcons.Icon.LANCET;
            case "orion" -> MapIcons.Icon.ORION;
            case "mq9" -> MapIcons.Icon.MQ9;
            default -> MapIcons.Icon.GERAN2;
        };
    }

    private void drawRamps(GuiGraphics g, Font font, float partialTick) {
        for (GuidedMunition m : this.ramps.get()) {
            Vec3 pos = m.getPosition(partialTick);
            float fx = (float)this.sx(pos.x);
            float fz = (float)this.sy(pos.z);
            boolean on = this.rampsChosen.contains(m.getUUID());
            int other = on ? 0 : this.rampGroup.applyAsInt(m.getUUID());
            int color = on ? -1842205 : (other > 0 ? -592138 : -6645094);
            MapIcons.draw(g, MapIcons.Icon.WAYPOINT_PLATE, fx, fz, 20.0F);
            MapIcons.draw(g, MapIcons.Icon.WAYPOINT_RIM, fx, fz, 20.0F, 0.0F, color);
            String type = MunitionTypes.shown(m).id;
            MapIcons.draw(g, droneIcon(type), fx, fz, 16.0F, m.getYRot() + 180.0F, -1);
            if (!this.marking.getAsBoolean() && Math.abs(this.mouseX - fx) <= 10.0F && Math.abs(this.mouseY - fz) <= 10.0F) {
                this.tag(
                    g,
                    font,
                    (int)fx + 14,
                    (int)fz - 10,
                    Component.translatable("gui.irondrone.map.ramp", new Object[]{Component.translatable("screen.irondrone.tablet.short." + type)}),
                    other > 0
                        ? Component.translatable("gui.irondrone.map.ramp.group", new Object[]{other})
                        : Component.translatable(on ? "gui.irondrone.map.ramp.chosen" : "gui.irondrone.map.ramp.pick"),
                    color
                );
            }
        }
    }

    private void drawEmptyRails(GuiGraphics g, Font font, float partialTick) {
        for (Entity e : this.emptyRails.get()) {
            Vec3 pos = e.getPosition(partialTick);
            float fx = (float)this.sx(pos.x);
            float fz = (float)this.sy(pos.z);
            MapIcons.draw(g, MapIcons.Icon.WAYPOINT_PLATE, fx, fz, 20.0F);
            MapIcons.draw(g, MapIcons.Icon.WAYPOINT_RIM, fx, fz, 20.0F, 0.0F, -10461088);
            int cx = Math.round(fx);
            int cy = Math.round(fz);
            int arm = Math.max(2, Math.round(5.0F));
            g.fill(cx - arm, cy - 1, cx + arm + 1, cy + 1, -1842205);
            g.fill(cx - 1, cy - arm, cx + 1, cy + arm + 1, -1842205);
            if (!this.marking.getAsBoolean() && Math.abs(this.mouseX - fx) <= 10.0F && Math.abs(this.mouseY - fz) <= 10.0F) {
                Component name = Component.translatable("gui.irondrone.map.ramp.empty");
                this.tag(g, font, (int)fx + 14, (int)fz - 10, name, this.loadWhat.get(), -1842205);
            }
        }
    }

    @Nullable
    private Entity emptyRailAt(double mouseX, double mouseY) {
        if (!TabletMapView.Layer.SITES.shown()) {
            return null;
        } else {
            for (Entity e : this.emptyRails.get()) {
                if (Math.abs(this.sx(e.getX()) - mouseX) <= 10.0 && Math.abs(this.sy(e.getZ()) - mouseY) <= 10.0) {
                    return e;
                }
            }

            return null;
        }
    }

    @Nullable
    private GuidedMunition rampAt(double mouseX, double mouseY) {
        if (!TabletMapView.Layer.SITES.shown()) {
            return null;
        } else {
            for (GuidedMunition m : this.ramps.get()) {
                if (Math.abs(this.sx(m.getX()) - mouseX) <= 10.0 && Math.abs(this.sy(m.getZ()) - mouseY) <= 10.0) {
                    return m;
                }
            }

            return null;
        }
    }

    private static int siteColor(SitesPayload.Site site) {
        Strela10Entity.Mode mode = Strela10Entity.Mode.values()[Mth.clamp(site.mode(), 0, 2)];
        if (site.mine() && AirDefenceSites.artillery(site.kind())) {
            return site.mode() != 0 ? -592138 : -1842205;
        } else {
            return !site.mine()
                ? (site.seen() > 600 ? -5197648 : -1)
                : (site.kind() == 11 ? -1447447 : (site.manned() ? -592138 : (mode == Strela10Entity.Mode.OFF ? -6645094 : -1842205)));
        }
    }

    private static int stateColor(GuidedMunition.State state) {
        return switch (state) {
            case LAUNCH -> -4342339;
            case DIVE -> -1;
            case FALLING -> -6381922;
            case LOITER -> -4342339;
            default -> -1;
        };
    }

    private void tag(GuiGraphics g, Font font, int x, int y, Component name, Component info, int color) {
        int w = Math.max(font.width(name), font.width(info)) + 9;

        for (int[] r : this.covered) {
            if (x + w > r[0] && x < r[2] && y + 21 > r[1] && y < r[3]) {
                return;
            }
        }

        Ui.tag(g, font, x, y, w, name, info, Ui.tone(color));
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!this.isInside(mouseX, mouseY)) {
            return false;
        } else {
            if (button == 0) {
                this.pressed = true;
                this.dragged = false;
                this.pressX = mouseX;
                this.pressY = mouseY;
            } else if (button == 1) {
                this.removeNear(mouseX, mouseY);
            }

            return true;
        }
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (this.pressed && button == 0) {
            if (Math.abs(mouseX - this.pressX) + Math.abs(mouseY - this.pressY) > 3.0) {
                this.dragged = true;
            }

            camX = camX - dx / scale;
            camZ = camZ - dy / scale;
            return true;
        } else {
            return false;
        }
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.pressed && button == 0) {
            this.pressed = false;
            if (!this.dragged && this.isInside(mouseX, mouseY)) {
                if (this.tap != null && this.marking.getAsBoolean()) {
                    this.tap.accept(this.blockAt(mouseX, mouseY));
                    return true;
                }

                GuidedMunition ramp = this.rampAt(mouseX, mouseY);
                Entity empty = ramp == null ? this.emptyRailAt(mouseX, mouseY) : null;
                SitesPayload.Site launcher = ramp == null && empty == null ? this.ballisticAt(mouseX, mouseY) : null;
                if (launcher != null) {
                    if (!this.ballisticChosen.remove(launcher.id())) {
                        this.ballisticChosen.add(launcher.id());
                    }
                } else if (ramp != null) {
                    if (!this.rampsChosen.remove(ramp.getUUID())) {
                        this.rampsChosen.add(ramp.getUUID());
                    }
                } else if (empty != null) {
                    this.loadRail.accept(empty);
                } else if (this.tap != null) {
                    this.tap.accept(this.blockAt(mouseX, mouseY));
                } else {
                    this.apply(this.blockAt(mouseX, mouseY));
                }
            }

            return true;
        } else {
            return false;
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (this.isInside(mouseX, mouseY) && delta != 0.0) {
            double wx = camX + (mouseX - this.viewX) / scale;
            double wz = camZ + (mouseY - this.viewY) / scale;
            scale = Mth.clamp(scale * Math.pow(1.25, delta), 0.01, 8.0);
            camX = wx - (mouseX - this.viewX) / scale;
            camZ = wz - (mouseY - this.viewY) / scale;
            return true;
        } else {
            return false;
        }
    }

    private void removeNear(double mouseX, double mouseY) {
        MissionPlan p = this.plan.get();

        for (int i = p.route().size() - 1; i >= 0; i--) {
            BlockPos wp = p.route().get(i);
            if (this.near(wp, mouseX, mouseY)) {
                this.edit.accept(p.withoutWaypoint(i));
                return;
            }
        }

        if (!p.target().isPresent()
            || !this.near(p.target().get(), mouseX, mouseY)
                && !MapMarks.onTarget(mouseX, mouseY, (int)this.sx(p.target().get().getX() + 0.5), (int)this.sy(p.target().get().getZ() + 0.5))) {
            if (p.launch().isPresent() && this.near(p.launch().get(), mouseX, mouseY)) {
                this.edit.accept(p.withLaunch(Optional.empty()));
            }
        } else {
            this.edit.accept(p.withTarget(Optional.empty()));
        }
    }

    private boolean near(BlockPos pos, double mouseX, double mouseY) {
        return Math.abs(this.sx(pos.getX() + 0.5) - mouseX) <= 7.0 && Math.abs(this.sy(pos.getZ() + 0.5) - mouseY) <= 7.0;
    }

    public record Ghost(int number, Optional<Vec3> start, List<BlockPos> route, Optional<BlockPos> target) {
    }

    public interface GridLabels {
        void draw(GuiGraphics var1, String var2, int var3, int var4);
    }

    public static enum Layer {
        REACH,
        RADAR,
        JAMMERS,
        DEPOTS,
        SITES,
        OWN,
        OTHERS,
        HITS,
        GRID;

        private boolean shown = true;

        public boolean shown() {
            return this.shown;
        }

        public void toggle() {
            this.shown = !this.shown;
        }

        public String key() {
            return "screen.irondrone.tablet.layer." + this.name().toLowerCase(Locale.ROOT);
        }
    }

    public interface Overlay {
        void draw(GuiGraphics var1, TabletMapView var2);
    }

    public static enum Tool {
        LAUNCH,
        WAYPOINT,
        TARGET;
    }
}
