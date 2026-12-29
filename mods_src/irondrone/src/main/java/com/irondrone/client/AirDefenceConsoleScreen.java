package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import com.irondrone.client.map.MapIcons;
import com.irondrone.client.map.MapTileCache;
import com.irondrone.client.map.TabletMapView;
import com.irondrone.entity.AirDefence;
import com.irondrone.entity.Artillery;
import com.irondrone.entity.CommandPostEntity;
import com.irondrone.entity.DroneOperatorEntity;
import com.irondrone.entity.FireRules;
import com.irondrone.entity.Jamming;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.RadarTruckEntity;
import com.irondrone.entity.SirenEntity;
import com.irondrone.entity.Strela10Entity;
import com.irondrone.network.AirDefenceReportPayload;
import com.irondrone.network.AirPicturePayload;
import com.irondrone.network.BatteryOrderPayload;
import com.irondrone.network.CommandPostPayload;
import com.irondrone.network.JetsPayload;
import com.irondrone.network.PostCoursePayload;
import com.irondrone.network.PostJetPayload;
import com.irondrone.registry.ModEntities;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

public class AirDefenceConsoleScreen extends Screen {
    private static final String T = "screen.irondrone.console.";
    private static final String K = "screen.irondrone.kp.";
    private static final double MIN_SCALE = 0.01;
    private static final double MAX_SCALE = 8.0;
    private static final double MAX_UI_SCALE = 2.0;
    private static final double HOME_SPAN = 72.0;
    private static final double HOME_REACH = 160.0;
    private static final int MIN_W = 760;
    private static final int MIN_H = 420;
    private static final int HEAD = 52;
    private static final int PICK = 14;
    private static final float EDGE_X = 17.0F;
    private static final float RIM = 5.0F;
    private static final float TOP = 55.0F;
    private static final float PAD = 13.0F;
    private static final float BAR = 36.0F;
    private static final float FOOT = 34.0F;
    private static final int SHEET = -301397751;
    private static final int LINE = -13882324;
    private static final int ACCENT = -15066598;
    private static final int MID = -2368549;
    private static final int MOVE = 0;
    private static final int EAST = 1;
    private static final int SOUTH = 2;
    private static final int BOTH = 3;
    private static final byte[] TABLE_VEHICLES = new byte[]{0, 1, 2, 3};
    private static final Strela10Entity.Mode[] MODES = new Strela10Entity.Mode[]{Strela10Entity.Mode.OFF, Strela10Entity.Mode.HOSTILE, Strela10Entity.Mode.ALL};
    private static final String[] VOICE_KEYS = new String[]{"en", "ru"};
    private static final SirenEntity.Alert[] SOUNDED = new SirenEntity.Alert[]{
        SirenEntity.Alert.YELLOW,
        SirenEntity.Alert.RED_MISSILE,
        SirenEntity.Alert.RED_BALLISTIC,
        SirenEntity.Alert.ARTILLERY,
        SirenEntity.Alert.NUCLEAR,
        SirenEntity.Alert.RADIATION,
        SirenEntity.Alert.CHEMICAL,
        SirenEntity.Alert.STREET_FIGHTS,
        SirenEntity.Alert.CLEAR
    };
    private static final int NO_STORE = Integer.MIN_VALUE;
    private static final int NO_BATTERY = Integer.MIN_VALUE;
    private static final Map<Integer, BlockPos> BATTERY_TARGET = new HashMap<>();
    private static final Map<Integer, Integer> BATTERY_SALVO = new HashMap<>();
    private static final Map<Integer, Integer> BATTERY_AREA = new HashMap<>();
    private static final Map<Integer, Boolean> BATTERY_ZONE = new HashMap<>();
    private static final Map<Integer, ConsoleLog.Entry> LOG_SEEN = new HashMap<>();
    private static ConsoleWindows windows;
    private static boolean seated;
    private static boolean preview;
    private final CommandPostEntity post;
    private final boolean remote;
    @Nullable
    private final Screen back;
    private int keepTicks;
    private final TabletControls ui = new TabletControls();
    private float k = 1.0F;
    private int w;
    private int h;
    private int mouseX;
    private int mouseY;
    private final List<float[]> chrome = new ArrayList<>();
    private boolean mapHover;
    private double camX;
    private double camZ;
    private float zoom = -1.0F;
    private boolean pressed;
    private boolean dragged;
    private boolean boxTool;
    private boolean boxPressed;
    private boolean boxing;
    private int panButton = -1;
    private double pressX;
    private double pressY;
    private double boxX0;
    private double boxY0;
    private double boxX1;
    private double boxY1;
    private double clickX;
    private double clickY;
    private final Set<Integer> group = new HashSet<>();
    private final Set<Integer> groupJets = new HashSet<>();
    private double orderX;
    private double orderZ;
    private long orderAt = -1L;
    private boolean orderFire;
    private int unitId = -1;
    private int blipId = -1;
    private int radarId = -1;
    private int jammerId = -1;
    private int storeKey = Integer.MIN_VALUE;
    private int batteryKey = Integer.MIN_VALUE;
    private boolean aiming;
    private boolean plotting;
    private boolean detail;
    private final List<double[]> plotted = new ArrayList<>();
    private int heightAsked = -1;
    private int heightFor = -1;
    private int forcedTip = -1;
    private long heightAt;
    private boolean reachHeld;
    private double reachValue;
    private long reachAt;
    @Nullable
    private ConsoleWindows.Win held;
    private int holdHow;
    private float heldX;
    private float heldY;
    private float heldW;
    private float heldH;
    @Nullable
    private ConsoleWindows.Win lastBar;
    private long lastBarAt;
    private String toast = "";
    private long toastAt;

    public AirDefenceConsoleScreen(CommandPostEntity post) {
        this(post, null, false);
    }

    public AirDefenceConsoleScreen(CommandPostEntity post, Screen back) {
        this(post, back, true);
    }

    private AirDefenceConsoleScreen(CommandPostEntity post, @Nullable Screen back, boolean remote) {
        super(Component.translatable("screen.irondrone.console.title"));
        this.post = post;
        this.back = back;
        this.remote = remote;
    }

    public void onClose() {
        if (!this.remote) {
            super.onClose();
        } else {
            RemoteConsole.close(this.post.getId());
            this.minecraft.setScreen(this.back != null && RemoteConsole.laptopInHand(this.minecraft.player) ? this.back : null);
        }
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            CommandPostEntity post = player != null && player.getVehicle() instanceof CommandPostEntity p && p.atConsole(player) ? p : null;
            if (post != null && !seated && !(mc.screen instanceof AirDefenceConsoleScreen)) {
                mc.setScreen(new AirDefenceConsoleScreen(post));
            }

            seated = post != null;
        });
    }

    public static void preview(boolean on) {
        preview = on;
    }

    public void showEconomyTip(int i) {
        this.forcedTip = i;
    }

    public void pickRadar(int radar) {
        this.storeKey = Integer.MIN_VALUE;
        this.batteryKey = Integer.MIN_VALUE;
        this.radarId = radar;
        this.unitId = -1;
        this.blipId = -1;
    }

    public void showReport(boolean on) {
        this.show(wins().get("report"), on);
    }

    public void showDetail(boolean on) {
        this.setDetail(on);
        this.show(wins().get("rules"), on);
    }

    public void pickStore(int key) {
        this.storeKey = key;
        this.unitId = -1;
        this.blipId = -1;
        this.radarId = -1;
        this.jammerId = -1;
    }

    public void pick(int unit, int blip) {
        this.storeKey = Integer.MIN_VALUE;
        this.batteryKey = Integer.MIN_VALUE;
        this.unitId = unit;
        this.blipId = blip;
    }

    private static ConsoleWindows wins() {
        if (windows == null) {
            windows = new ConsoleWindows();
        }

        return windows;
    }

    protected void init() {
        double guiScale = this.minecraft.getWindow().getGuiScale();
        this.k = guiScale > 2.0 ? (float)(2.0 / guiScale) : 1.0F;
        this.k = Math.min(this.k, Math.min(this.width / 760.0F, this.height / 420.0F));
        this.w = Mth.ceil(this.width / this.k);
        this.h = Mth.ceil(this.height / this.k);
        wins();
    }

    private static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    private static String lower(Enum<?> e) {
        return e.name().toLowerCase(Locale.ROOT);
    }

    private void say(String text) {
        this.toast = text;
        this.toastAt = Util.getMillis();
    }

    private void send(byte action, int a, int b) {
        PacketDistributor.sendToServer(new CommandPostPayload(this.post.getId(), action, a, b), new CustomPacketPayload[0]);
    }

    @Nullable
    private AirPicturePayload picture() {
        return ClientAirPicture.of(this.post.getId());
    }

    private List<AirPicturePayload.Unit> units() {
        AirPicturePayload p = this.picture();
        return p == null ? List.of() : p.units();
    }

    private List<AirPicturePayload.Blip> blips() {
        AirPicturePayload p = this.picture();
        return p == null ? List.of() : p.blips();
    }

    @Nullable
    private AirPicturePayload.Depot store() {
        AirPicturePayload p = this.picture();
        return p != null && this.storeKey != Integer.MIN_VALUE ? p.depots().stream().filter(d -> d.key() == this.storeKey).findFirst().orElse(null) : null;
    }

    @Nullable
    private AirPicturePayload.Battery battery() {
        AirPicturePayload p = this.picture();
        return p != null && this.batteryKey != Integer.MIN_VALUE
            ? p.batteries().stream().filter(b -> b.key() == this.batteryKey).findFirst().orElse(null)
            : null;
    }

    @Nullable
    private AirPicturePayload.Radar radar() {
        AirPicturePayload p = this.picture();
        return p != null && this.radarId >= 0 ? p.radars().stream().filter(r -> r.id() == this.radarId).findFirst().orElse(null) : null;
    }

    @Nullable
    private AirPicturePayload.Jammer jammer() {
        AirPicturePayload p = this.picture();
        return p != null && this.jammerId >= 0 ? p.jammers().stream().filter(j -> j.id() == this.jammerId).findFirst().orElse(null) : null;
    }

    @Nullable
    private AirPicturePayload.Unit unit() {
        return this.units().stream().filter(u -> u.id() == this.unitId).findFirst().orElse(null);
    }

    @Nullable
    private AirPicturePayload.Blip blip(int id) {
        return id < 0 ? null : this.blips().stream().filter(b -> b.id() == id).findFirst().orElse(null);
    }

    private boolean allIn(Strela10Entity.Mode mode) {
        List<AirPicturePayload.Unit> units = this.units();
        return !units.isEmpty() && units.stream().allMatch(u -> u.mode() == mode.ordinal());
    }

    private static String kindName(AirPicturePayload.Unit u) {
        return tr(AirDefence.nameKey(u.kind()));
    }

    private int number(AirPicturePayload.Unit u) {
        return this.units().indexOf(u) + 1;
    }

    private String unitName(AirPicturePayload.Unit u) {
        return tr("screen.irondrone.console.unit.name", kindName(u), this.number(u));
    }

    private static String blipName(AirPicturePayload.Blip b) {
        return tr("screen.irondrone.tablet.short." + b.type());
    }

    private static String modeName(Strela10Entity.Mode mode) {
        return tr("screen.irondrone.console.mode." + lower(mode));
    }

    private static String[] modeNames() {
        String[] names = new String[MODES.length];

        for (int i = 0; i < MODES.length; i++) {
            names[i] = modeName(MODES[i]);
        }

        return names;
    }

    private static int modeIndex(int ordinal) {
        for (int i = 0; i < MODES.length; i++) {
            if (MODES[i].ordinal() == ordinal) {
                return i;
            }
        }

        return -1;
    }

    private static String status(AirPicturePayload.Unit u) {
        return tr(
            switch (u.status()) {
                case 1 -> "screen.irondrone.console.status.stowed";
                case 2 -> "screen.irondrone.console.status.wreck";
                default -> u.manned()
                    ? "screen.irondrone.console.status.manned"
                    : (u.mode() == Strela10Entity.Mode.OFF.ordinal() ? "screen.irondrone.console.status.off" : "screen.irondrone.console.status.ready");
            }
        );
    }

    private static boolean idle(AirPicturePayload.Unit u) {
        return u.status() != 0 || u.mode() == Strela10Entity.Mode.OFF.ordinal();
    }

    private static String batteryName(byte kind) {
        return tr(switch (kind) {
            case 12 -> "entity.irondrone.himars";
            case 13 -> "entity.irondrone.tornado";
            case 14 -> "entity.irondrone.akatsiya";
            default -> "entity.irondrone.m109";
            case 16 -> "entity.irondrone.pzh2000";
            case 19 -> "entity.irondrone.tos2";
            case 22 -> "entity.irondrone.himars_atacms";
            case 23 -> "entity.irondrone.iskander";
            case 25 -> "entity.irondrone.neptune";
        });
    }

    private int salvoMost() {
        AirPicturePayload.Battery b = this.battery();
        return b == null ? 1 : Math.max(1, Math.min(b.maxSalvo(), b.rounds()));
    }

    private int salvoShown() {
        int most = this.salvoMost();
        return Mth.clamp(BATTERY_SALVO.getOrDefault(this.batteryKey, most), 1, most);
    }

    private boolean zoneShown() {
        return BATTERY_ZONE.getOrDefault(this.batteryKey, false);
    }

    private int areaStep() {
        return Mth.clamp(BATTERY_AREA.getOrDefault(this.batteryKey, 3), 0, Artillery.AREAS.length - 1);
    }

    private int areaShown() {
        return this.zoneShown() ? Artillery.AREAS[this.areaStep()] : 0;
    }

    private double batteryRange(AirPicturePayload.Battery b) {
        BlockPos t = BATTERY_TARGET.get(b.key());
        return t == null ? -1.0 : Math.hypot(t.getX() + 0.5 - b.x(), t.getZ() + 0.5 - b.z());
    }

    private boolean batteryReady(AirPicturePayload.Battery b) {
        double far = this.batteryRange(b);
        return far >= b.minRange() && far <= b.maxRange() && b.rounds() > 0;
    }

    private void fireBattery() {
        AirPicturePayload.Battery b = this.battery();
        if (b != null && this.batteryReady(b)) {
            PacketDistributor.sendToServer(
                new BatteryOrderPayload(this.post.getId(), b.key(), Optional.of(BATTERY_TARGET.get(b.key())), this.salvoShown(), this.areaShown()),
                new CustomPacketPayload[0]
            );
        }
    }

    private static int reachOf(double v) {
        int steps = 158;
        return 32 + (int)Math.round(v * steps) * 16;
    }

    private static double sliderOf(int reach) {
        return (reach - 32) / 2528.0;
    }

    private int heightShown() {
        AirPicturePayload.Blip b = this.blip(this.blipId);
        if (this.heightFor == this.blipId && this.heightAsked >= 0 && System.currentTimeMillis() - this.heightAt < 3000L) {
            return this.heightAsked;
        } else {
            int high = b == null ? 50 : Math.round(b.altitude());
            return Mth.clamp(high, 50, 250);
        }
    }

    private void askHeight(int v) {
        this.heightAsked = Mth.clamp(v, 50, 250);
        this.heightFor = this.blipId;
        this.heightAt = System.currentTimeMillis();
        this.send((byte)12, this.blipId, this.heightAsked);
    }

    private int eta(AirPicturePayload.Blip b) {
        float[] v = ClientAirPicture.velocity(b);
        if (v != null && !b.own()) {
            float[] at = ClientAirPicture.position(b);
            double dx = this.post.getX() - at[0];
            double dz = this.post.getZ() - at[2];
            double d = Math.sqrt(dx * dx + dz * dz);
            double closing = (v[0] * dx + v[2] * dz) / Math.max(d, 0.001);
            return closing > 3.0 ? (int)Math.round(d / closing) : -1;
        } else {
            return -1;
        }
    }

    private static String clock(int seconds) {
        return seconds / 60 + ":" + String.format(Locale.ROOT, "%02d", seconds % 60);
    }

    public void tick() {
        LocalPlayer player = this.minecraft.player;
        if (this.remote) {
            if (!RemoteConsole.alive(this.post.getId()) || !RemoteConsole.laptopInHand(player)) {
                this.onClose();
                return;
            }

            if (++this.keepTicks % 20 == 0) {
                RemoteConsole.keep(this.post.getId());
            }
        } else if (!preview
            && (this.post.isRemoved() || this.post.isWreck() || player == null || player.getVehicle() != this.post || !this.post.atConsole(player))) {
            this.onClose();
            return;
        }

        if (this.picture() != null) {
            if (this.unit() == null) {
                this.unitId = -1;
            }

            if (this.blip(this.blipId) == null) {
                this.blipId = -1;
            }

            AirPicturePayload.Blip laying = this.blip(this.blipId);
            if (this.plotting && (laying == null || !laying.own() || laying.diving())) {
                this.plotting = false;
                this.plotted.clear();
            }

            if (this.radar() == null) {
                this.radarId = -1;
            }

            if (this.jammer() == null) {
                this.jammerId = -1;
            }

            if (this.store() == null) {
                this.storeKey = Integer.MIN_VALUE;
            }

            if (this.battery() == null) {
                this.batteryKey = Integer.MIN_VALUE;
                this.aiming = false;
            }
        }
    }

    public boolean mouseClicked(double realX, double realY, int button) {
        double x = realX / this.k;
        double y = realY / this.k;
        this.clickX = x;
        this.clickY = y;
        ConsoleWindows.Win over = wins().at(x, y);
        if (over != null && button == 0) {
            wins().front(over);
        }

        if (this.ui.click(x, y, button) || over != null) {
            return true;
        } else if (button == 0 && this.boxTool && !this.plotting && !this.aiming) {
            this.boxPressed = true;
            this.boxing = false;
            this.boxX0 = this.boxX1 = x;
            this.boxY0 = this.boxY1 = y;
            return true;
        } else if (button >= 0 && button <= 2) {
            this.pressed = true;
            this.dragged = false;
            this.pressX = x;
            this.pressY = y;
            this.panButton = button;
            return true;
        } else {
            return false;
        }
    }

    public boolean mouseDragged(double realX, double realY, int button, double realDx, double realDy) {
        double x = realX / this.k;
        double y = realY / this.k;
        if (this.held != null) {
            float dx = (float)(x - this.clickX);
            float dy = (float)(y - this.clickY);
            if (this.holdHow == 0) {
                this.held.x = this.heldX + dx;
                this.held.y = this.heldY + dy;
            } else {
                if (this.holdHow != 2) {
                    this.held.w = Mth.clamp(this.heldW + dx, this.held.minW, Math.max(this.held.minW, this.w - 5.0F - this.held.x));
                }

                if (this.holdHow != 1) {
                    this.held.h = Mth.clamp(this.heldH + dy, this.held.minH, Math.max(this.held.minH, this.h - 5.0F - this.held.y));
                }
            }

            return true;
        } else if (this.ui.dragged(x)) {
            return true;
        } else if (this.boxPressed && button == 0) {
            this.boxX1 = x;
            this.boxY1 = y;
            this.boxing = this.boxing | Math.abs(this.boxX1 - this.boxX0) + Math.abs(this.boxY1 - this.boxY0) > 4.0;
            return true;
        } else if (this.pressed && button == this.panButton) {
            if (Math.abs(x - this.pressX) + Math.abs(y - this.pressY) > 3.0) {
                this.dragged = true;
            }

            this.camX = this.camX - realDx / this.k / this.zoom;
            this.camZ = this.camZ - realDy / this.k / this.zoom;
            return true;
        } else {
            return false;
        }
    }

    public boolean mouseReleased(double realX, double realY, int button) {
        double x = realX / this.k;
        double y = realY / this.k;
        if (this.held != null) {
            this.held.x = this.held.ax;
            this.held.y = this.held.ay;
            this.held.w = this.held.aw;
            if (!Float.isNaN(this.held.h)) {
                this.held.h = this.held.ah;
            }

            this.held = null;
            wins().store();
            return true;
        } else if (this.ui.release()) {
            return true;
        } else if (this.boxPressed && button == 0) {
            this.boxPressed = false;
            if (this.boxing) {
                this.boxing = false;
                this.groupInBox();
            } else {
                this.pick(x, y, 0);
            }

            return true;
        } else if (this.pressed && button == this.panButton) {
            this.pressed = false;
            if (!this.dragged && button == 0) {
                this.pick(x, y, 0);
            } else if (!this.dragged && button == 1) {
                if (this.plotting || this.aiming || this.group.isEmpty() && this.groupJets.isEmpty()) {
                    this.pick(x, y, 1);
                } else {
                    this.orderGroup(x, y);
                }
            }

            return true;
        } else {
            return false;
        }
    }

    public boolean mouseScrolled(double realX, double realY, double scrollX, double scrollY) {
        double x = realX / this.k;
        double y = realY / this.k;
        ConsoleWindows.Win over = wins().at(x, y);
        if (over != null) {
            over.scroll = Mth.clamp(over.scroll - (float)scrollY * 22.0F, 0.0F, over.room);
            return true;
        } else if (scrollY != 0.0 && !(this.zoom <= 0.0F)) {
            double wx = this.camX + (x - this.viewX()) / this.zoom;
            double wz = this.camZ + (y - this.viewY()) / this.zoom;
            this.zoom = (float)Mth.clamp(this.zoom * Math.pow(1.25, scrollY), 0.01, 8.0);
            this.camX = wx - (x - this.viewX()) / this.zoom;
            this.camZ = wz - (y - this.viewY()) / this.zoom;
            return true;
        } else {
            return false;
        }
    }

    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 256) {
            if (this.plotting) {
                this.plotting = false;
                this.plotted.clear();
                return true;
            }

            if (this.aiming) {
                this.aiming = false;
                return true;
            }

            if (!this.group.isEmpty() || !this.groupJets.isEmpty()) {
                this.group.clear();
                this.groupJets.clear();
                return true;
            }
        }

        return super.keyPressed(key, scan, modifiers);
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void clearPick() {
        this.unitId = -1;
        this.blipId = -1;
        this.radarId = -1;
        this.jammerId = -1;
        this.storeKey = Integer.MIN_VALUE;
        this.batteryKey = Integer.MIN_VALUE;
    }

    private boolean at(float[] s, double x, double y, double reach) {
        return Mth.square(s[0] - x) + Mth.square(s[1] - y) < reach * reach;
    }

    private boolean pick(double mouseX, double mouseY, int button) {
        if (this.plotting) {
            return this.plot(mouseX, mouseY, button);
        } else if (this.aiming && this.batteryKey != Integer.MIN_VALUE) {
            if (button == 0) {
                BATTERY_TARGET.put(
                    this.batteryKey, BlockPos.containing(this.camX + (mouseX - this.viewX()) / this.zoom, 0.0, this.camZ + (mouseY - this.viewY()) / this.zoom)
                );
            }

            this.aiming = false;
            return true;
        } else {
            AirPicturePayload.Blip near = null;
            double best = 121.0;

            for (AirPicturePayload.Blip b : this.blips()) {
                float[] at = ClientAirPicture.position(b);
                float[] s = this.toMap(at[0], at[2]);
                double d = Mth.square(s[0] - mouseX) + Mth.square(s[1] - mouseY);
                if (d < best) {
                    best = d;
                    near = b;
                }
            }

            if (near != null) {
                if (button == 0 && near.own() && !near.diving()) {
                    this.group.clear();
                    this.groupJets.clear();
                    this.group.add(near.id());
                }

                int keep = this.unitId;
                this.clearPick();
                this.unitId = keep;
                this.blipId = near.id();
                if (button == 1) {
                    this.send((byte)6, this.unit() != null ? this.unitId : -1, near.id());
                }

                return true;
            } else {
                AirPicturePayload p = this.picture();
                if (p != null) {
                    for (AirPicturePayload.Jammer j : p.jammers()) {
                        if (this.at(this.toMap(j.x(), j.z()), mouseX, mouseY, 14.0)) {
                            this.clearPick();
                            this.jammerId = j.id();
                            return true;
                        }
                    }

                    for (AirPicturePayload.Radar r : p.radars()) {
                        if (this.at(this.toMap(r.x(), r.z()), mouseX, mouseY, 14.0)) {
                            this.clearPick();
                            this.radarId = r.id();
                            return true;
                        }
                    }

                    for (AirPicturePayload.Battery bt : p.batteries()) {
                        if (this.at(this.toMap(bt.x(), bt.z()), mouseX, mouseY, 14.0)) {
                            this.clearPick();
                            this.batteryKey = bt.key();
                            return true;
                        }
                    }

                    for (AirPicturePayload.Depot d : p.depots()) {
                        if (this.at(this.toMap(d.x(), d.z()), mouseX, mouseY, 14.0)) {
                            this.clearPick();
                            this.storeKey = d.key();
                            return true;
                        }
                    }
                }

                if (button == 0) {
                    for (JetsPayload.Jet jx : JetClient.mapJets()) {
                        if (jx.flying() && this.at(this.toMap(jx.x(), jx.z()), mouseX, mouseY, 14.0)) {
                            this.group.clear();
                            this.groupJets.clear();
                            this.groupJets.add(jx.id());
                            return true;
                        }
                    }
                }

                AirPicturePayload.Unit pick = null;
                best = 196.0;

                for (AirPicturePayload.Unit u : this.units()) {
                    float[] s = this.toMap(u.x(), u.z());
                    double dx = Mth.square(s[0] - mouseX) + Mth.square(s[1] - mouseY);
                    if (dx < best) {
                        best = dx;
                        pick = u;
                    }
                }

                if (pick != null) {
                    this.clearPick();
                    this.unitId = pick.id();
                } else if (button == 0) {
                    this.group.clear();
                    this.groupJets.clear();
                    this.clearPick();
                }

                return true;
            }
        }
    }

    private boolean plot(double mouseX, double mouseY, int button) {
        AirPicturePayload.Blip b = this.blip(this.blipId);
        double x = this.camX + (mouseX - this.viewX()) / this.zoom;
        double z = this.camZ + (mouseY - this.viewY()) / this.zoom;
        if (b == null) {
            this.plotting = false;
        } else if (button == 1) {
            if (this.plotted.isEmpty()) {
                this.plotting = false;
            } else {
                this.plotted.remove(this.plotted.size() - 1);
            }
        } else if (button == 0 && hasShiftDown()) {
            if (this.plotted.size() < 16) {
                this.plotted.add(new double[]{x, z});
            }
        } else if (button == 0) {
            List<BlockPos> route = this.plotted.stream().map(p -> BlockPos.containing(p[0], 0.0, p[1])).toList();
            PacketDistributor.sendToServer(new PostCoursePayload(this.post.getId(), b.id(), route, BlockPos.containing(x, 0.0, z)), new CustomPacketPayload[0]);
            ConsoleLog.course(this.post.getId(), b);
            this.plotting = false;
            this.plotted.clear();
        }

        return true;
    }

    private void groupInBox() {
        double x0 = Math.min(this.boxX0, this.boxX1);
        double x1 = Math.max(this.boxX0, this.boxX1);
        double y0 = Math.min(this.boxY0, this.boxY1);
        double y1 = Math.max(this.boxY0, this.boxY1);
        this.group.clear();
        this.groupJets.clear();

        for (AirPicturePayload.Blip b : this.blips()) {
            float[] at = ClientAirPicture.position(b);
            float[] s = this.toMap(at[0], at[2]);
            if (b.own() && !b.diving() && s[0] >= x0 && s[0] <= x1 && s[1] >= y0 && s[1] <= y1) {
                this.group.add(b.id());
            }
        }

        for (JetsPayload.Jet j : JetClient.mapJets()) {
            float[] s = this.toMap(j.x(), j.z());
            if (j.flying() && s[0] >= x0 && s[0] <= x1 && s[1] >= y0 && s[1] <= y1) {
                this.groupJets.add(j.id());
            }
        }
    }

    private void orderGroup(double mouseX, double mouseY) {
        double x = this.camX + (mouseX - this.viewX()) / this.zoom;
        double z = this.camZ + (mouseY - this.viewY()) / this.zoom;
        boolean fire = hasControlDown();
        BlockPos at = BlockPos.containing(x, 0.0, z);
        Set<Integer> flying = new HashSet<>();

        for (AirPicturePayload.Blip b : this.blips()) {
            if (this.group.contains(b.id()) && !b.diving()) {
                flying.add(b.id());
                PacketDistributor.sendToServer(new PostCoursePayload(this.post.getId(), b.id(), List.of(), at), new CustomPacketPayload[0]);
                ConsoleLog.course(this.post.getId(), b);
            }
        }

        this.group.retainAll(flying);
        Set<Integer> jets = new HashSet<>();

        for (JetsPayload.Jet j : JetClient.mapJets()) {
            if (this.groupJets.contains(j.id()) && j.flying()) {
                jets.add(j.id());
                PacketDistributor.sendToServer(new PostJetPayload(this.post.getId(), j.id(), at, fire), new CustomPacketPayload[0]);
            }
        }

        this.groupJets.retainAll(jets);
        this.orderX = x;
        this.orderZ = z;
        this.orderAt = System.currentTimeMillis();
        this.orderFire = fire;
    }

    private int grouped() {
        int n = 0;

        for (AirPicturePayload.Blip b : this.blips()) {
            if (this.group.contains(b.id())) {
                n++;
            }
        }

        for (JetsPayload.Jet j : JetClient.mapJets()) {
            if (this.groupJets.contains(j.id())) {
                n++;
            }
        }

        return n;
    }

    private void home() {
        this.camX = this.post.getX();
        this.camZ = this.post.getZ();
        double span = 72.0;

        for (AirPicturePayload.Unit u : this.units()) {
            double off = Math.max(Math.abs(u.x() - this.camX), Math.abs(u.z() - this.camZ));
            if (off < 160.0) {
                span = Math.max(span, off + 12.0);
            }
        }

        this.zoom = (float)Mth.clamp((Math.min(this.viewX(), (this.h - 52) / 2.0F) - 24.0F) / span, 0.01, 8.0);
    }

    private float viewX() {
        return (this.w - wins().panel.defW - 13.0F) / 2.0F;
    }

    private float viewY() {
        return 52.0F + (this.h - 52) / 2.0F;
    }

    private float[] toMap(double x, double z) {
        return new float[]{(float)(this.viewX() + (x - this.camX) * this.zoom), (float)(this.viewY() + (z - this.camZ) * this.zoom)};
    }

    private boolean off(float[] s) {
        return s[0] < -20.0F || s[0] > this.w + 20 || s[1] < -20.0F || s[1] > this.h + 20;
    }

    private static void fill(GuiGraphics g, float x0, float y0, float x1, float y1, int c) {
        Geom.quad(g, x0, y0, x0, y1, x1, y1, x1, y0, c, c, c, c);
    }

    private void arc(GuiGraphics g, float cx, float cy, float r, float dash, float gap, float width, int color) {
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

    private static void dashed(GuiGraphics g, float x0, float y0, float x1, float y1, float dash, float gap, float width, int color) {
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

    private void drawMap(GuiGraphics g, float partialTick) {
        fill(g, 0.0F, 0.0F, this.w, this.h, -16185079);
        g.flush();
        AirPicturePayload p = this.picture();
        this.mapHover = wins().at(this.mouseX, this.mouseY) == null && this.mouseY > 52;

        for (float[] c : this.chrome) {
            this.mapHover = this.mapHover & (!(this.mouseX >= c[0]) || !(this.mouseX < c[2]) || !(this.mouseY >= c[1]) || !(this.mouseY < c[3]));
        }

        this.drawGround(g);
        this.drawZones(g, p);
        this.drawMarks(g, p, partialTick);
        this.drawPlot(g);
        this.drawGroup(g);
        Geom.quad(g, 0.0F, 0.0F, 0.0F, this.h * 0.2F, this.w, this.h * 0.2F, this.w, 0.0F, -1157627904, 0, 0, -1157627904);
        Geom.quad(g, 0.0F, this.h * 0.78F, 0.0F, this.h, this.w, this.h, this.w, this.h * 0.78F, 0, -1610612736, -1610612736, 0);
    }

    private void drawGround(GuiGraphics g) {
        float z = this.zoom;
        double minX = this.camX - this.viewX() / z;
        double maxX = this.camX + (this.w - this.viewX()) / z;
        double minZ = this.camZ - this.viewY() / z;
        double maxZ = this.camZ + (this.h - this.viewY()) / z;
        int r = 512;
        RenderSystem.enableBlend();

        for (int rx = Mth.floor(minX / r); rx <= Mth.floor(maxX / r); rx++) {
            for (int rz = Mth.floor(minZ / r); rz <= Mth.floor(maxZ / r); rz++) {
                ResourceLocation tex = MapTileCache.texture(rx, rz);
                if (tex != null) {
                    float[] at = this.toMap((double)rx * r, (double)rz * r);
                    g.pose().pushPose();
                    g.pose().translate(at[0], at[1], 0.0F);
                    g.pose().scale(z, z, 1.0F);
                    g.blit(tex, 0, 0, 0.0F, 0.0F, r, r, r, r);
                    g.pose().popPose();
                }
            }
        }

        RenderSystem.disableBlend();
        fill(g, 0.0F, 0.0F, this.w, this.h, 738197504);
        int step = 16;

        while (step * z < 50.0F && step < 65536) {
            step *= 2;
        }

        float hair = Math.max(TabletSkin.px, 0.5F);

        for (double gx = Math.floor(minX / step) * step; gx <= maxX; gx += step) {
            float x = this.toMap(gx, 0.0)[0];
            fill(g, x, 0.0F, x + hair, this.h, 285212671);
        }

        for (double gz = Math.floor(minZ / step) * step; gz <= maxZ; gz += step) {
            float y = this.toMap(0.0, gz)[1];
            fill(g, 0.0F, y, this.w, y + hair, 285212671);
        }
    }

    private void drawZones(GuiGraphics g, @Nullable AirPicturePayload p) {
        if (p != null) {
            float z = this.zoom;

            for (AirPicturePayload.Radar r : p.radars()) {
                if (r.up()) {
                    float[] s = this.toMap(r.x(), r.z());
                    this.arc(g, s[0], s[1], r.range() * z, 1.0F, 0.0F, 0.8F, 956301311);
                }
            }

            for (AirPicturePayload.Jammer j : p.jammers()) {
                if (j.on()) {
                    float[] s = this.toMap(j.x(), j.z());
                    if (j.gnss() > 0.0F) {
                        this.arc(g, s[0], s[1], j.gnss() * z, 1.0F, 4.0F, 1.0F, 1728053247);
                    }

                    if (j.link() > 0.0F) {
                        this.arc(g, s[0], s[1], (float)Jamming.lostRadius(j.link()) * z, 1.0F, 4.0F, 1.0F, -1593835521);
                    }
                }
            }

            AirPicturePayload.Unit picked = this.unit();
            if (picked != null && picked.reach() > 0.0F) {
                float[] sx = this.toMap(picked.x(), picked.z());
                this.arc(g, sx[0], sx[1], picked.reach() * z, 3.2F, 3.9F, 0.9F, -1711276033);
                AirPicturePayload.Blip engaged = this.blip(picked.target());
                if (engaged != null && engaged.id() != picked.designated()) {
                    float[] at = ClientAirPicture.position(engaged);
                    float[] t = this.toMap(at[0], at[2]);
                    dashed(g, sx[0], sx[1], t[0], t[1], 1.0F, 3.5F, 1.0F, -1593835521);
                }
            }

            AirPicturePayload.Depot depot = this.store();
            if (depot != null) {
                float[] sx = this.toMap(depot.x(), depot.z());
                float reach = !this.reachHeld && Util.getMillis() - this.reachAt >= 1500L ? depot.range() : reachOf(this.reachValue);
                this.arc(g, sx[0], sx[1], reach * z, 3.2F, 3.9F, 0.9F, -1711276033);
            }

            AirPicturePayload.Battery bt = this.battery();
            if (bt != null) {
                float[] sx = this.toMap(bt.x(), bt.z());
                this.arc(g, sx[0], sx[1], bt.maxRange() * z, 3.2F, 3.9F, 0.9F, -1711276033);
                if (bt.minRange() > 0.0F) {
                    this.arc(g, sx[0], sx[1], bt.minRange() * z, 1.0F, 4.0F, 0.9F, 1895825407);
                }

                BlockPos t = BATTERY_TARGET.get(bt.key());
                if (t != null) {
                    float[] at = this.toMap(t.getX() + 0.5, t.getZ() + 0.5);
                    boolean good = this.batteryReady(bt) || bt.rounds() <= 0;
                    dashed(g, sx[0], sx[1], at[0], at[1], 2.0F, 3.2F, 0.8F, good ? -855638017 : 1895825407);
                    if (this.zoneShown()) {
                        this.arc(g, at[0], at[1], this.areaShown() * z, 2.0F, 2.6F, 0.9F, -855638017);
                    }

                    TabletSkin.disc(g, at[0], at[1], 8.0F, -804582645);
                    TabletSkin.icon(g, "cross", at[0], at[1], 12.0F, good ? -328966 : -5526613);
                }
            }

            if (hasAltDown()) {
                for (AirPicturePayload.Unit u : p.units()) {
                    if (u.reach() > 0.0F && u != picked) {
                        float[] sxx = this.toMap(u.x(), u.z());
                        this.arc(g, sxx[0], sxx[1], u.reach() * z, 3.2F, 3.9F, 0.8F, 1442840575);
                    }
                }

                for (AirPicturePayload.Operator o : p.operators()) {
                    float[] sxx = this.toMap(o.x(), o.z());
                    double far = o.reach() > 0.0F ? o.reach() : 600.0;
                    this.arc(g, sxx[0], sxx[1], (float)far * z, 3.2F, 3.9F, 0.8F, 1442840575);
                }
            }

            for (AirPicturePayload.Unit ux : p.units()) {
                AirPicturePayload.Blip ordered = this.blip(ux.designated());
                if (ordered != null) {
                    float[] sxx = this.toMap(ux.x(), ux.z());
                    float[] at = ClientAirPicture.position(ordered);
                    float[] t = this.toMap(at[0], at[2]);
                    dashed(g, sxx[0], sxx[1], t[0], t[1], 2.0F, 3.2F, 0.8F, -855638017);
                }
            }
        }
    }

    private boolean near(float cx, float cy, float r) {
        return this.mapHover && Mth.square(cx - this.mouseX) + Mth.square(cy - this.mouseY) < r * r;
    }

    private float vehicleSize() {
        return Mth.lerp((float)Mth.clamp(Math.log(this.zoom * 4.0F) / Math.log(4.0), 0.0, 1.0), 20.0F, 32.0F);
    }

    private float yawOf(int entityId) {
        Entity e = this.minecraft.level == null ? null : this.minecraft.level.getEntity(entityId);
        return e == null ? 180.0F : e.getYRot();
    }

    private void mark(GuiGraphics g, float[] s, MapIcons.Icon[] icons, float size, float turn, int glow, int tint, boolean picked) {
        if (picked || this.near(s[0], s[1], 14.0F)) {
            MapIcons.draw(g, MapIcons.Icon.RING, s[0], s[1], size + 10.0F, 0.0F, picked ? -328966 : -2130706433);
        }

        MapIcons.draw(g, icons[1], s[0], s[1], size, turn, glow);
        MapIcons.draw(g, icons[0], s[0], s[1], size, turn, tint);
    }

    private static float[] box(float[] s, float half) {
        return new float[]{s[0] - half, s[1] - half, s[0] + half, s[1] + half};
    }

    private static boolean free(List<float[]> taken, float[] b) {
        for (float[] t : taken) {
            if (b[0] < t[2] && t[0] < b[2] && b[1] < t[3] && t[1] < b[3]) {
                return false;
            }
        }

        return true;
    }

    private void call(GuiGraphics g, List<float[]> taken, float[] s, float half, String name, String info, boolean dim, boolean always, boolean inline) {
        float nw = TabletSkin.measure(name, inline ? 7.8F : 8.5F, true);
        float iw = TabletSkin.measure(info, 7.2F, false);
        float bw = (inline ? nw + 5.0F + iw : Math.max(nw, iw)) + 13.0F;
        float bh = inline ? 15.5F : 27.0F;
        float right = s[0] + half + 5.0F;
        float left = s[0] - half - 5.0F - bw;
        float y0 = s[1] - bh / 2.0F;
        float[] box = null;

        for (float dy : new float[]{0.0F, bh + 2.0F, -bh - 2.0F, 2.0F * bh + 4.0F, -2.0F * bh - 4.0F}) {
            for (float bx : new float[]{right, left}) {
                float[] t = new float[]{bx, y0 + dy, bx + bw, y0 + dy + bh};
                if (box == null && t[0] >= 2.0F && t[2] <= this.w - 2 && t[1] >= 52.0F && t[3] <= this.h - 2 && free(taken, t)) {
                    box = t;
                }
            }
        }

        if (box == null) {
            if (!always) {
                return;
            }

            box = new float[]{right, y0, right + bw, y0 + bh};
        }

        taken.add(box);
        float x = box[0];
        float y = box[1];
        if (y != y0) {
            float lx = x == right ? x - 2.5F : x + bw + 2.5F;
            TabletSkin.line(g, lx, Math.min(s[1], y + bh / 2.0F), lx, Math.max(s[1], y + bh / 2.0F), 0.8F, -1711276033);
        }

        TabletSkin.card(g, x, y, bw, bh, inline ? bh / 2.0F : 7.0F, -335017976, -13882324);
        if (inline) {
            TabletSkin.strong(g, name, x + 6.5F, y + bh / 2.0F - 0.3F, 7.8F, dim ? -2368549 : -328966, nw + 1.0F);
            TabletSkin.label(g, info, x + 6.5F + nw + 5.0F, y + bh / 2.0F - 0.2F, 7.2F, -2368549, iw + 1.0F);
        } else {
            TabletSkin.strong(g, name, x + 6.5F, y + 9.0F, 8.5F, dim ? -2368549 : -328966, nw + 1.0F);
            TabletSkin.label(g, info, x + 6.5F, y + 19.5F, 7.2F, -2368549, iw + 1.0F);
        }
    }

    private void drawMarks(GuiGraphics g, @Nullable AirPicturePayload p, float partialTick) {
        float[] c = this.toMap(this.post.getX(), this.post.getZ());
        float vs = this.vehicleSize();
        float under = c[1] + vs / 2.0F + 1.0F;
        EntityType<?> truck = this.post.getType();
        MapIcons.Icon[] top = truck == ModEntities.MAN_KP.get()
            ? new MapIcons.Icon[]{MapIcons.Icon.MAN_KP_TOP, MapIcons.Icon.MAN_KP_TOP_GLOW}
            : (
                truck == ModEntities.HEMTT_KP.get()
                    ? new MapIcons.Icon[]{MapIcons.Icon.HEMTT_KP_TOP, MapIcons.Icon.HEMTT_KP_TOP_GLOW}
                    : new MapIcons.Icon[]{MapIcons.Icon.KP_TOP, MapIcons.Icon.KP_TOP_GLOW}
            );
        MapIcons.draw(g, top[1], c[0], c[1], vs, this.post.getYRot() + 180.0F, TabletSkin.alpha(-328966, 0.9F));
        MapIcons.draw(g, top[0], c[0], c[1], vs, this.post.getYRot() + 180.0F, -328966);
        String kp = tr("screen.irondrone.console.post");
        float kw = TabletSkin.measure(kp, 7.8F, true) + 14.0F;
        TabletSkin.card(g, c[0] - kw / 2.0F, under, kw, 14.0F, 7.0F, -335017976, -13882324);
        TabletSkin.center(g, kp, c[0], under + 6.7F, 7.8F, -328966, kw);
        if (p != null) {
            List<float[]> taken = new ArrayList<>(this.chrome);
            taken.add(new float[]{c[0] - vs / 2.0F, c[1] - vs / 2.0F, c[0] + vs / 2.0F, under + 15.0F});

            for (ConsoleWindows.Win win : wins().stack) {
                if (win.open) {
                    taken.add(new float[]{win.ax, win.ay, win.ax + win.aw, win.ay + win.ah});
                }
            }

            List<Runnable> calls = new ArrayList<>();

            for (AirPicturePayload.Radar r : p.radars()) {
                float[] s = this.toMap(r.x(), r.z());
                if (!this.off(s)) {
                    boolean sel = r.id() == this.radarId;
                    this.mark(g, s, MapIcons.radar(r.type()), vs, this.yawOf(r.id()) + 180.0F, r.up() ? -420812054 : -2137088354, -328966, sel);
                    String name = tr(RadarTruckEntity.nameKey(r.type()));
                    String info = tr("screen.irondrone.console." + (r.up() ? "radar.up" : "radar.folded"));
                    taken.add(box(s, vs / 2.0F));
                    calls.add(() -> this.call(g, taken, s, vs / 2.0F, name, info, !r.up(), sel, false));
                }
            }

            for (AirPicturePayload.Jammer j : p.jammers()) {
                float[] s = this.toMap(j.x(), j.z());
                if (!this.off(s)) {
                    boolean sel = j.id() == this.jammerId;
                    float size = vs * MapIcons.jammerScale(j.kind());
                    this.mark(g, s, MapIcons.jammer(j.kind()), size, this.yawOf(j.id()) + 180.0F, j.on() ? -419430401 : -2137088354, -328966, sel);
                    String name = tr("entity.irondrone." + j.kind());
                    String info = tr(j.on() ? "gui.irondrone.map.jammer.on" : "gui.irondrone.map.jammer.off");
                    taken.add(box(s, size / 2.0F));
                    calls.add(() -> this.call(g, taken, s, size / 2.0F, name, info, !j.on(), sel, false));
                }
            }

            g.flush();
            JetClient.drawOnMap(g, partialTick, vs * 1.2F, (x, z) -> this.toMap(x, z), (atx, half, namex, infox, colour) -> {
                taken.add(box(atx, half));
                String n = namex.getString();
                String i = infox.getString();
                calls.add(() -> this.call(g, taken, atx, half, n, i, colour != -1, false, false));
            });

            for (AirPicturePayload.Battery bt : p.batteries()) {
                float[] s = this.toMap(bt.x(), bt.z());
                if (!this.off(s)) {
                    boolean sel = bt.key() == this.batteryKey;
                    boolean dim = bt.rounds() <= 0 || !bt.loaded();
                    this.mark(
                        g,
                        s,
                        TabletMapView.topIcon(bt.kind()),
                        vs,
                        bt.yaw() + 180.0F,
                        TabletSkin.alpha(bt.ready() ? -592138 : -4342339, dim ? 0.45F : 0.9F),
                        dim ? -4408132 : -328966,
                        sel
                    );
                    String name = batteryName(bt.kind());
                    String info = tr("screen.irondrone.console.tag.battery", bt.rounds());
                    taken.add(box(s, vs / 2.0F));
                    calls.add(() -> this.call(g, taken, s, vs / 2.0F, name, info, dim, sel, false));
                }
            }

            for (AirPicturePayload.Depot d : p.depots()) {
                float[] s = this.toMap(d.x(), d.z());
                if (!this.off(s)) {
                    boolean sel = d.key() == this.storeKey;
                    this.mark(
                        g, s, TabletMapView.topIcon((byte)11), vs, d.yaw() - 90.0F, TabletSkin.alpha(-1447447, d.crates() > 0 ? 0.9F : 0.45F), -328966, sel
                    );
                    String name = tr("screen.irondrone.console.card.store");
                    String info = tr("screen.irondrone.console.tag.store", d.crates());
                    taken.add(box(s, vs / 2.0F));
                    calls.add(() -> this.call(g, taken, s, vs / 2.0F, name, info, d.crates() <= 0, sel, false));
                }
            }

            for (AirPicturePayload.Operator o : p.operators()) {
                float[] s = this.toMap(o.x(), o.z());
                if (!this.off(s)) {
                    boolean dim = o.mode() == Strela10Entity.Mode.OFF.ordinal();
                    this.mark(
                        g,
                        s,
                        MapIcons.operator(o.unit()),
                        vs * 1.0F,
                        MapIcons.upright(o.unit()) ? 0.0F : o.yaw() + 180.0F,
                        dim ? 1939775134 : (o.flying() ? -421930535 : -419430401),
                        dim ? -4408132 : -328966,
                        false
                    );
                    String name = tr(DroneOperatorEntity.unitKey(o.unit()));
                    String info = TabletMapView.operatorInfo(o.unit(), o.mode(), o.flying()).getString();
                    taken.add(box(s, vs / 2.0F));
                    calls.add(() -> this.call(g, taken, s, vs / 2.0F, name, info, dim, false, false));
                }
            }

            List<AirPicturePayload.Unit> units = new ArrayList<>(p.units());
            units.sort(Comparator.comparingInt(u -> u.id() == this.unitId ? 1 : 0));

            for (AirPicturePayload.Unit u : units) {
                float[] s = this.toMap(u.x(), u.z());
                if (!this.off(s)) {
                    boolean sel = u.id() == this.unitId;
                    boolean dim = idle(u);
                    float size = sel ? vs * 1.15F : vs;
                    this.mark(
                        g,
                        s,
                        TabletMapView.topIcon(u.kind()),
                        size,
                        this.yawOf(u.id()) + 180.0F,
                        sel ? -419430401 : (dim ? -425812322 : -419430401),
                        -328966,
                        sel
                    );
                    String info = u.status() == 0 && !u.manned()
                        ? tr("screen.irondrone.console.tag.unit", u.ammo(), modeName(Strela10Entity.Mode.values()[Mth.clamp(u.mode(), 0, 2)]))
                        : status(u);
                    String name = this.unitName(u);
                    taken.add(box(s, size / 2.0F));
                    calls.add(() -> this.call(g, taken, s, size / 2.0F, name, info, dim, sel, false));
                }
            }

            for (AirPicturePayload.Blip b : p.blips()) {
                if (b.own() && b.course().length >= 2 && (!this.plotting || b.id() != this.blipId)) {
                    float[] at = ClientAirPicture.position(b);
                    float[] from = this.toMap(at[0], at[2]);
                    int color = b.id() == this.blipId ? -520093697 : 1442840575;

                    for (int i = 0; i + 1 < b.course().length; i += 2) {
                        float[] to = this.toMap(b.course()[i], b.course()[i + 1]);
                        dashed(g, from[0], from[1], to[0], to[1], 1.0F, 3.5F, 1.0F, color);
                        from = to;
                    }

                    if (b.id() == this.blipId) {
                        TabletSkin.disc(g, from[0], from[1], 7.5F, -804582645);
                        TabletSkin.icon(g, "end", from[0], from[1], 11.0F, -328966);
                    }
                }
            }

            long now = Util.getMillis();

            for (AirPicturePayload.Blip bx : p.blips()) {
                float[] at = ClientAirPicture.position(bx);
                float[] s = this.toMap(at[0], at[2]);
                if (!this.off(s)) {
                    boolean sel = bx.id() == this.blipId;
                    float[] v = ClientAirPicture.velocity(bx);
                    float ux;
                    float uy;
                    if (v != null && v[0] * v[0] + v[2] * v[2] > 0.25F) {
                        float len = Mth.sqrt(v[0] * v[0] + v[2] * v[2]);
                        ux = v[0] / len;
                        uy = v[2] / len;
                    } else {
                        float rad = bx.yaw() * (float) (Math.PI / 180.0);
                        ux = -Mth.sin(rad);
                        uy = Mth.cos(rad);
                    }

                    float lead = 17.0F + Math.min(12.0F, bx.speed() * 0.1F);
                    TabletSkin.line(g, s[0] + ux * 12.5F, s[1] + uy * 12.5F, s[0] + ux * lead, s[1] + uy * lead, 1.0F, -328966);

                    for (int i = 1; i <= 6; i++) {
                        TabletSkin.disc(g, s[0] - ux * (8.0F + i * 6.5F), s[1] - uy * (8.0F + i * 6.5F), 1.0F, TabletSkin.alpha(-328966, 0.75F - i * 0.11F));
                    }

                    if (!bx.own()) {
                        float ping = (float)(now % 1400L) / 1400.0F;
                        MapIcons.draw(g, MapIcons.Icon.RING, s[0], s[1], 16.0F * (1.0F + 1.2F * ping), 0.0F, TabletSkin.alpha(-328966, 0.7F * (1.0F - ping)));
                        if (ConsoleLog.blink(bx.id()) >= 0.0F && now / 250L % 2L == 0L) {
                            MapIcons.draw(g, MapIcons.Icon.GLOW, s[0], s[1], 44.0F, 0.0F, TabletSkin.alpha(-328966, 0.55F));
                            MapIcons.draw(g, MapIcons.Icon.RING, s[0], s[1], 34.0F, 0.0F, -328966);
                        }
                    }

                    MapIcons.Icon[] icons = MapIcons.flying(bx.type());
                    MapIcons.draw(g, icons[1], s[0], s[1], 22.0F, bx.yaw() + 180.0F, TabletSkin.alpha(bx.own() ? -4342339 : -328966, 0.85F));
                    MapIcons.draw(g, icons[0], s[0], s[1], 22.0F, bx.yaw() + 180.0F, -328966);
                    if (p.units().stream().anyMatch(uxx -> uxx.designated() == bx.id())) {
                        MapIcons.draw(g, MapIcons.Icon.RING, s[0], s[1], 28.0F, 0.0F, -2500135);
                    }

                    if (sel) {
                        MapIcons.draw(g, MapIcons.Icon.RING, s[0], s[1], 32.0F, 0.0F, -328966);
                    }

                    String name = blipName(bx);
                    String info = tr("screen.irondrone.console.tag.height", Math.round(at[1]));
                    taken.add(box(s, 11.0F));
                    calls.add(() -> this.call(g, taken, s, 11.0F, name, info, false, sel, true));
                }
            }

            calls.forEach(Runnable::run);
        }
    }

    private void drawPlot(GuiGraphics g) {
        AirPicturePayload.Blip b = this.plotting ? this.blip(this.blipId) : null;
        if (b != null) {
            float[] at = ClientAirPicture.position(b);
            float[] from = this.toMap(at[0], at[2]);

            for (double[] p : this.plotted) {
                float[] to = this.toMap(p[0], p[1]);
                dashed(g, from[0], from[1], to[0], to[1], 1.0F, 3.5F, 1.0F, -520093697);
                TabletSkin.ring(g, to[0], to[1], 4.5F, 1.0F, -328966);
                from = to;
            }

            if (this.mapHover) {
                dashed(g, from[0], from[1], this.mouseX, this.mouseY, 1.0F, 3.5F, 1.0F, -1862270977);
                if (hasShiftDown()) {
                    TabletSkin.ring(g, this.mouseX, this.mouseY, 4.5F, 1.0F, -1056964609);
                } else {
                    TabletSkin.disc(g, this.mouseX, this.mouseY, 7.5F, -804582645);
                    TabletSkin.icon(g, "end", this.mouseX, this.mouseY, 11.0F, -328966);
                }
            }
        }
    }

    private void drawGroup(GuiGraphics g) {
        for (AirPicturePayload.Blip b : this.blips()) {
            if (this.group.contains(b.id())) {
                float[] at = ClientAirPicture.position(b);
                float[] s = this.toMap(at[0], at[2]);
                TabletSkin.ring(g, s[0], s[1], 14.0F, 1.0F, -328966);
            }
        }

        for (JetsPayload.Jet j : JetClient.mapJets()) {
            if (this.groupJets.contains(j.id())) {
                float[] s = this.toMap(j.x(), j.z());
                TabletSkin.ring(g, s[0], s[1], 16.0F, 1.0F, -328966);
            }
        }

        if (this.boxing) {
            float x0 = (float)Math.min(this.boxX0, this.boxX1);
            float x1 = (float)Math.max(this.boxX0, this.boxX1);
            float y0 = (float)Math.min(this.boxY0, this.boxY1);
            float y1 = (float)Math.max(this.boxY0, this.boxY1);
            fill(g, x0, y0, x1, y1, 520093695);
            TabletSkin.line(g, x0, y0, x1, y0, 0.8F, -328966);
            TabletSkin.line(g, x0, y1, x1, y1, 0.8F, -328966);
            TabletSkin.line(g, x0, y0, x0, y1, 0.8F, -328966);
            TabletSkin.line(g, x1, y0, x1, y1, 0.8F, -328966);
        }

        long since = System.currentTimeMillis() - this.orderAt;
        if (this.orderAt >= 0L && since < 1500L) {
            float[] s = this.toMap(this.orderX, this.orderZ);
            float t = (float)since / 1500.0F;
            TabletSkin.ring(g, s[0], s[1], 4.0F + 14.0F * t, this.orderFire ? 2.0F : 1.2F, TabletSkin.alpha(-328966, 1.0F - t));
            TabletSkin.disc(g, s[0], s[1], 2.0F, -328966);
        }
    }

    private void pill(GuiGraphics g, float x, float y, float pw, float ph) {
        float r = Math.min(pw, ph) / 2.0F;
        TabletSkin.shadow(g, x, y, pw, ph, r, 0.7F);
        TabletSkin.card(g, x, y, pw, ph, r, -200471283, -14013910);
        this.ui.hit(x, y, pw, ph, "", null);
        this.chrome.add(new float[]{x, y, x + pw, y + ph});
    }

    private int scaleBlocks() {
        int[] options = new int[]{10, 25, 50, 100, 250, 500, 1000, 2500, 5000, 10000, 25000};

        for (int o : options) {
            if (o * this.zoom >= 40.0F) {
                return o;
            }
        }

        return options[options.length - 1];
    }

    private void zoomBy(double factor) {
        this.zoom = (float)Mth.clamp(this.zoom * factor, 0.01, 8.0);
    }

    private void drawChrome(GuiGraphics g) {
        this.chrome.clear();
        AirPicturePayload p = this.picture();
        List<String[]> parts = new ArrayList<>();
        String hot = null;
        if (p == null) {
            parts.add(new String[]{"radar", tr("screen.irondrone.kp.no_link"), ""});
        } else {
            long foes = p.blips().stream().filter(b -> !b.own()).count();
            hot = tr("screen.irondrone.kp.st.air", p.blips().size(), foes);
            parts.add(new String[]{"radar", tr("screen.irondrone.kp.st.radar"), Long.toString(p.radars().stream().filter(AirPicturePayload.Radar::up).count())});
            parts.add(new String[]{"tower", tr("screen.irondrone.kp.st.jam"), Long.toString(p.jammers().stream().filter(AirPicturePayload.Jammer::on).count())});
            int soonest = p.blips().stream().mapToInt(this::eta).filter(t -> t >= 0).min().orElse(-1);
            parts.add(new String[]{"clock", tr("screen.irondrone.kp.st.eta"), soonest < 0 ? "вЂ”" : clock(soonest)});
            SirenEntity.Alert alert = this.post.alert();
            if (alert != SirenEntity.Alert.NONE && alert != SirenEntity.Alert.CLEAR) {
                parts.add(new String[]{"bell", "", tr("screen.irondrone.console.alert." + lower(alert))});
            }
        }

        float size = 8.5F;
        float ph = 26.0F;
        float x = 17.0F;
        float y = 62.0F;
        float hotW = hot == null ? 0.0F : 23.4F + TabletSkin.measure(hot, size, true) + 9.0F;
        float total = 3.0F + (hot == null ? 0.0F : hotW + 2.0F);
        float[] widths = new float[parts.size()];

        for (int i = 0; i < widths.length; i++) {
            String[] part = parts.get(i);
            widths[i] = 22.9F
                + TabletSkin.measure(part[1], size, false)
                + (!part[1].isEmpty() && !part[2].isEmpty() ? 3.5F : 0.0F)
                + TabletSkin.measure(part[2], size, true)
                + 8.0F;
            total += widths[i];
        }

        total += 2.0F;
        this.pill(g, x, y, total, ph);
        float tx = x + 3.0F;
        float cy = y + ph / 2.0F;
        if (hot != null) {
            TabletSkin.round(g, tx, y + 3.0F, hotW, ph - 6.0F, (ph - 6.0F) / 2.0F, -328966);
            TabletSkin.icon(g, "end", tx + 8.0F + 5.2F, cy, 10.4F, -16185079);
            TabletSkin.strong(g, hot, tx + 8.0F + 10.4F + 5.0F, cy - 0.3F, size, -16185079, hotW);
            tx += hotW + 2.0F;
        }

        for (int i = 0; i < widths.length; i++) {
            String[] part = parts.get(i);
            if (i > 0) {
                fill(g, tx, cy - 4.5F, tx + Math.max(TabletSkin.px, 0.5F), cy + 4.5F, -13421773);
            }

            TabletSkin.icon(g, part[0], tx + 8.0F + 5.2F, cy, 10.4F, -2368549);
            float lx = tx + 8.0F + 10.4F + 4.5F;
            float lw = TabletSkin.measure(part[1], size, false);
            TabletSkin.label(g, part[1], lx, cy - 0.3F, size, -2368549, lw + 1.0F);
            TabletSkin.strong(g, part[2], lx + lw + (part[1].isEmpty() ? 0.0F : 3.5F), cy - 0.3F, size, -328966, 200.0F);
            tx += widths[i];
        }

        float tw = 35.0F;
        float th = 164.0F;
        float ty = Mth.clamp(52.0F + (this.h - 52) * 0.36F - th / 2.0F, 98.0F, Math.max(98.0F, this.h - th - 46.0F));
        this.pill(g, 17.0F, ty, tw, th);
        float cx = 17.0F + tw / 2.0F;
        float by = ty + 17.5F;
        this.ui.small(g, cx, by, 27.0F, "pan", tr("screen.irondrone.kp.tool.pan"), !this.boxTool, () -> this.boxTool = false);
        this.ui.small(g, cx, by + 31.0F, 27.0F, "focus", tr("screen.irondrone.kp.tool.box"), this.boxTool, () -> this.boxTool = true);
        fill(g, cx - 9.0F, by + 49.0F, cx + 9.0F, by + 49.0F + Math.max(TabletSkin.px, 0.5F), -13421773);
        this.ui.small(g, cx, by + 67.0F, 27.0F, "pin", tr("screen.irondrone.console.center"), false, this::home);
        this.ui.small(g, cx, by + 98.0F, 27.0F, "plus", tr("screen.irondrone.kp.tool.in"), false, () -> this.zoomBy(1.5));
        this.ui.small(g, cx, by + 129.0F, 27.0F, "minus", tr("screen.irondrone.kp.tool.out"), false, () -> this.zoomBy(0.6666666666666666));
        int blocks = this.scaleBlocks();
        float len = blocks * this.zoom;
        float bx = 20.0F;
        float sy = this.h - 20;
        fill(g, bx, sy, bx + len, sy + 0.7F, -328966);
        fill(g, bx, sy - 4.0F, bx + 0.7F, sy, -328966);
        fill(g, bx + len - 0.7F, sy - 4.0F, bx + len, sy, -328966);
        String far = tr("gui.irondrone.map.scale", blocks);
        TabletSkin.strong(g, far, bx + len + 7.0F, sy - 2.5F, 7.8F, -328966, 90.0F);
        this.chrome.add(new float[]{bx - 4.0F, sy - 10.0F, bx + len + 12.0F + TabletSkin.measure(far, 7.8F, true), sy + 6.0F});
        int picked = this.grouped();
        String tip = this.plotting
            ? tr("screen.irondrone.console.course.plotting", this.plotted.size())
            : (
                this.aiming
                    ? tr("screen.irondrone.console.battery.aiming")
                    : (picked > 0 ? tr("screen.irondrone.console.group", picked) : (Util.getMillis() - this.toastAt < 2200L ? this.toast : ""))
            );
        if (!tip.isEmpty()) {
            float room = this.w - 154.0F;
            float tipW = Math.min(TabletSkin.measure(tip, 9.0F, false), room - 22.0F);
            float bw = tipW + 22.0F;
            float tipX = Mth.clamp(this.viewX() - bw / 2.0F, 77.0F, Math.max(77.0F, this.w - bw - 8.0F));
            float tipY = this.h - 17 - 24;
            TabletSkin.shadow(g, tipX, tipY, bw, 24.0F, 10.0F, 0.7F);
            TabletSkin.card(g, tipX, tipY, bw, 24.0F, 10.0F, -200471283, -14013910);
            TabletSkin.label(g, tip, tipX + 11.0F, tipY + 11.7F, 9.0F, -328966, tipW + 1.0F);
            this.chrome.add(new float[]{tipX, tipY, tipX + bw, tipY + 24.0F});
        }
    }

    private void roundButton(GuiGraphics g, float cx, float cy, String sym, String tip, Runnable fn) {
        TabletSkin.disc(g, cx, cy, 15.0F, -267711733);
        TabletSkin.ring(g, cx, cy, 14.4F, 0.7F, -13619152);
        this.ui.small(g, cx, cy, 27.0F, sym, tip, false, fn);
    }

    static void forget() {
        LOG_SEEN.clear();
        BATTERY_TARGET.clear();
        BATTERY_SALVO.clear();
        BATTERY_AREA.clear();
        BATTERY_ZONE.clear();
    }

    private int unread() {
        List<ConsoleLog.Entry> log = ConsoleLog.of(this.post.getId());
        ConsoleWindows.Win win = wins().get("log");
        if (log.isEmpty()) {
            return 0;
        } else if (win.open && !win.rolled) {
            LOG_SEEN.put(this.post.getId(), log.get(log.size() - 1));
            return 0;
        } else {
            ConsoleLog.Entry last = LOG_SEEN.get(this.post.getId());
            int seen = last == null ? -1 : log.indexOf(last);
            return log.size() - 1 - seen;
        }
    }

    private void drawHeader(GuiGraphics g) {
        float cy = 26.0F;
        float left = 12.0F;
        if (this.w >= 900) {
            TabletSkin.slanted(g, "IRON DRONE", 22.0F, cy - 0.5F, 13.0F, -328966);
            String kp = tr("screen.irondrone.console.post");
            float kx = 22.0F + TabletSkin.measure("IRON DRONE", 13.0F, true) + 12.0F;
            float kw = TabletSkin.measure(kp, 7.8F, true) + 14.0F;
            TabletSkin.card(g, kx, cy - 7.5F, kw, 15.0F, 7.5F, -335017976, -13882324);
            TabletSkin.center(g, kp, kx + kw / 2.0F, cy - 0.3F, 7.8F, -2368549, kw);
            left = kx + kw + 6.0F;
        }

        float fx = this.w - 30;
        this.roundButton(g, fx, cy, "close", tr("screen.irondrone.kp." + (this.remote ? "back" : "leave")), this::onClose);
        this.roundButton(g, fx - 36.0F, cy, "reset", tr("screen.irondrone.kp.layout"), () -> {
            wins().reset();
            this.say(tr("screen.irondrone.kp.layout.done"));
        });
        String clock = this.minecraft.level == null ? "" : TabletLog.time(this.minecraft.level.getDayTime());
        float clockW = TabletSkin.measure(clock, 9.4F, true);
        TabletSkin.text(g, clock, fx - 62.0F, cy - 0.3F, 9.4F, -328966, 1.0F, 80.0F, true);
        float rightEdge = fx - 62.0F - clockW - 10.0F;
        ConsoleWindows wins = wins();
        List<AirDefenceConsoleScreen.Tab> tabs = List.of(
            new AirDefenceConsoleScreen.Tab(null, "map", tr("screen.irondrone.tablet.ui.nav.map"), 0),
            new AirDefenceConsoleScreen.Tab(wins.get("rules"), "shield", tr("screen.irondrone.kp.nav.rules"), 0),
            new AirDefenceConsoleScreen.Tab(wins.get("alerts"), "bell", tr("screen.irondrone.console.alerts"), 0),
            new AirDefenceConsoleScreen.Tab(wins.get("report"), "chart", tr("screen.irondrone.console.report.open"), 0),
            new AirDefenceConsoleScreen.Tab(wins.get("log"), "log", tr("screen.irondrone.kp.log"), this.unread())
        );
        float size = 9.2F;
        float pad = 12.0F;
        float total = 0.0F;
        float[] widths = new float[tabs.size()];

        for (int pass = 0; pass < 2; pass++) {
            total = 0.0F;

            for (int i = 0; i < widths.length; i++) {
                AirDefenceConsoleScreen.Tab t = tabs.get(i);
                widths[i] = pad * 2.0F
                    + size * 1.3F
                    + 5.0F
                    + TabletSkin.measure(t.title, size, true)
                    + (t.badge > 0 ? TabletSkin.measure(Integer.toString(t.badge), size * 0.8F, true) + 12.0F : 0.0F);
                total += widths[i];
            }

            float fit = (rightEdge - left - 16.0F) / total;
            if (pass != 0 || !(fit < 1.0F)) {
                break;
            }

            fit = Math.max(0.74F, fit);
            size *= fit;
            pad *= fit;
        }

        float x0 = Mth.clamp((this.w - total) / 2.0F, left + 8.0F, Math.max(left + 8.0F, rightEdge - 8.0F - total));
        TabletSkin.shadow(g, x0 - 3.0F, cy - 17.0F, total + 6.0F, 34.0F, 17.0F, 0.7F);
        TabletSkin.card(g, x0 - 3.0F, cy - 17.0F, total + 6.0F, 34.0F, 17.0F, -200471283, -14013910);
        this.ui.hit(x0 - 3.0F, cy - 17.0F, total + 6.0F, 34.0F, "", null);
        float tx = x0;

        for (int i = 0; i < widths.length; i++) {
            AirDefenceConsoleScreen.Tab t = tabs.get(i);
            boolean on = t.win == null ? !wins.anySheet() : t.win.open;
            boolean hover = this.ui.hit(tx, cy - 14.0F, widths[i], 28.0F, "", () -> this.press(t.win));
            float lit = Anim.toward("kp.navh" + i, hover && !on ? 1.0F : 0.0F, 16.0F);
            float sel = Anim.toward("kp.nav" + i, on ? 1.0F : 0.0F, 18.0F);
            if (lit > 0.01F) {
                TabletSkin.round(g, tx, cy - 14.0F, widths[i], 28.0F, 14.0F, TabletSkin.alpha(-14737633, lit));
            }

            if (sel > 0.01F) {
                TabletSkin.round(g, tx, cy - 14.0F, widths[i], 28.0F, 14.0F, TabletSkin.alpha(-328966, sel));
            }

            int ink = Anim.mix(hover ? -328966 : -3487030, -16185079, sel);
            TabletSkin.icon(g, t.sym, tx + pad + size * 0.65F, cy, size * 1.3F * this.ui.bounce(tx, cy - 14.0F, widths[i], 28.0F), ink);
            float lx = tx + pad + size * 1.3F + 5.0F;
            float tw = TabletSkin.measure(t.title, size, true);
            TabletSkin.strong(g, t.title, lx, cy - 0.3F, size, ink, tw + 1.0F);
            if (t.badge > 0) {
                String n = Integer.toString(t.badge);
                float bw = TabletSkin.measure(n, size * 0.8F, true) + 8.0F;
                TabletSkin.round(g, lx + tw + 4.0F, cy - 6.0F, bw, 12.0F, 6.0F, Anim.mix(-13750738, -2302756, sel));
                TabletSkin.center(g, n, lx + tw + 4.0F + bw / 2.0F, cy - 0.2F, size * 0.8F, Anim.mix(-2368549, -16185079, sel), bw);
            }

            tx += widths[i];
        }
    }

    private void press(@Nullable ConsoleWindows.Win win) {
        if (win != null) {
            this.show(win, !win.open);
        } else {
            for (ConsoleWindows.Win sheet : wins().stack) {
                if (sheet != wins().panel) {
                    sheet.open = false;
                }
            }

            wins().store();
        }
    }

    private void show(ConsoleWindows.Win win, boolean on) {
        if (win.open != on) {
            win.open = on;
            if (on) {
                if (Float.isNaN(win.x)) {
                    int n = 0;

                    for (ConsoleWindows.Win other : wins().stack) {
                        if (other != win && other != wins().panel && other.open) {
                            n++;
                        }
                    }

                    float wide = Float.isNaN(win.w) ? win.defW : win.w;
                    win.x = this.viewX() - wide / 2.0F + n * 22;
                    win.y = 98 + n * 22;
                }

                win.scroll = 0.0F;
                win.content = -1.0F;
                wins().front(win);
            }

            wins().store();
        }
    }

    private void shut(ConsoleWindows.Win win) {
        this.show(win, false);
    }

    private void roll(ConsoleWindows.Win win) {
        win.rolled = !win.rolled;
        wins().store();
    }

    private void setDetail(boolean on) {
        this.detail = on;
        ConsoleWindows.Win rules = wins().get("rules");
        rules.scroll = 0.0F;
        rules.content = -1.0F;
        if (on && (Float.isNaN(rules.w) ? rules.defW : rules.w) < 480.0F) {
            rules.w = 480.0F;
        }
    }

    private void grab(ConsoleWindows.Win win, int how) {
        wins().front(win);
        long now = Util.getMillis();
        if (how == 0) {
            if (win == this.lastBar && now - this.lastBarAt < 350L) {
                this.lastBar = null;
                this.roll(win);
                return;
            }

            this.lastBar = win;
            this.lastBarAt = now;
        }

        win.x = win.ax;
        win.y = win.ay;
        win.w = win.aw;
        if (how == 2 || how == 3) {
            win.h = win.ah;
        }

        this.held = win;
        this.holdHow = how;
        this.heldX = win.ax;
        this.heldY = win.ay;
        this.heldW = win.aw;
        this.heldH = win.ah;
    }

    private String titleOf(ConsoleWindows.Win win) {
        String var2 = win.key;

        return switch (var2) {
            case "rules" -> tr("screen.irondrone.kp." + (this.detail ? "detail.title" : "rules.title"));
            case "alerts" -> tr("screen.irondrone.console.alerts");
            case "report" -> tr("screen.irondrone.kp.report.title");
            case "log" -> tr("screen.irondrone.kp.log");
            default -> tr("screen.irondrone.kp.panel");
        };
    }

    private void rows(ConsoleWindows.Win win, AirDefenceConsoleScreen.Body b) {
        String var3 = win.key;
        switch (var3) {
            case "rules":
                this.rulesRows(b);
                break;
            case "alerts":
                this.alertRows(b);
                break;
            case "report":
                this.reportRows(b);
                break;
            case "log":
                this.logRows(b);
                break;
            default:
                this.panelRows(b);
        }
    }

    private void measureRows(GuiGraphics g, ConsoleWindows.Win win) {
        g.flush();
        g.enableScissor(0, 0, 0, 0);
        this.ui.clip(0.0F, 0.0F, 0.0F, 0.0F);
        AirDefenceConsoleScreen.Body b = new AirDefenceConsoleScreen.Body(g, 0.0F, 0.0F, win.aw - 26.0F);
        this.rows(win, b);
        g.flush();
        g.disableScissor();
        this.ui.unclip();
        win.content = b.y;
    }

    private void place(GuiGraphics g, ConsoleWindows.Win win) {
        boolean panel = win == wins().panel;
        float maxW = this.w - 10.0F;
        float maxH = this.h - 55.0F - 5.0F;
        win.aw = Mth.clamp(Float.isNaN(win.w) ? win.defW : win.w, Math.min(win.minW, maxW), maxW);
        if (!win.rolled && win.content < 0.0F) {
            this.measureRows(g, win);
        }

        float tall = win.rolled
            ? 36.0F
            : (
                !Float.isNaN(win.h)
                    ? Mth.clamp(win.h, Math.min(win.minH, maxH), maxH)
                    : (panel ? Math.min(maxH, (float)(this.h - 52 - 27)) : Math.min(maxH, 36.0F + win.content + 13.0F))
            );
        float x = Float.isNaN(win.x) ? (panel ? this.w - 13 - win.aw : this.viewX() - win.aw / 2.0F) : win.x;
        float y = Float.isNaN(win.y) ? (panel ? 62.0F : 98.0F) : win.y;
        win.ax = Mth.clamp(x, 5.0F, Math.max(5.0F, this.w - win.aw - 5.0F));
        win.ay = Mth.clamp(y, 55.0F, Math.max(55.0F, this.h - tall - 5.0F));
        win.ah = Math.min(tall, this.h - win.ay - 5.0F);
    }

    private void drawWindow(GuiGraphics g, ConsoleWindows.Win win, boolean covered) {
        this.place(g, win);
        boolean panel = win == wins().panel;
        float x = win.ax;
        float y = win.ay;
        float ww = win.aw;
        float hh = win.ah;
        int mx = this.ui.mx;
        int my = this.ui.my;
        if (covered) {
            this.ui.mx = this.ui.my = -100000;
        }

        TabletSkin.shadow(g, x, y, ww, hh, 15.0F, 0.9F);
        TabletSkin.card(g, x, y, ww, hh, Math.min(panel ? 15.5F : 13.5F, hh / 2.0F), -301397751, -13882324);
        this.ui.shield(x, y, ww, hh);
        this.ui.grip(x, y, ww, 36.0F, () -> this.grab(win, 0));
        float cy = y + 18.0F + 1.0F;
        float edge = x + ww - 13.0F + 4.0F;
        if (!panel) {
            this.ui.small(g, edge - 9.75F, cy, 19.5F, "close", tr("screen.irondrone.kp.close"), false, () -> this.shut(win));
            edge -= 21.0F;
        }

        this.ui
            .small(
                g,
                edge - 9.75F,
                cy,
                19.5F,
                win.rolled ? "down" : "up",
                tr("screen.irondrone.kp." + (win.rolled ? "unroll" : "roll")),
                false,
                () -> this.roll(win)
            );
        edge -= 24.0F;
        String title = this.titleOf(win);
        float size = panel ? 13.0F : 11.7F;
        float tw = Math.min(TabletSkin.measure(title, size, true), edge - x - 13.0F);
        TabletSkin.strong(g, title, x + 13.0F, cy - 0.3F, size, -328966, edge - x - 13.0F);
        if (panel) {
            List<AirPicturePayload.Unit> units = this.units();
            long busy = units.stream().filter(u -> !idle(u)).count();
            String ready = tr("screen.irondrone.kp.ready", busy, units.size());
            float rw = TabletSkin.measure(ready, 8.4F, false);
            if (x + 13.0F + tw + 18.0F + rw < edge) {
                TabletSkin.right(g, ready, edge, cy - 0.2F, 8.4F, -2368549, rw + 2.0F);
                TabletSkin.disc(g, edge - rw - 8.0F, cy, 4.4F, 872415231);
                TabletSkin.disc(g, edge - rw - 8.0F, cy, 2.2F, -328966);
            }
        }

        if (!win.rolled) {
            AirPicturePayload.Blip target = panel ? this.blip(this.blipId) : null;
            boolean foot = target != null && !target.own();
            float top = y + 36.0F;
            float bottom = y + hh - 13.0F - (foot ? 42.0F : 0.0F);
            if (bottom > top + 4.0F) {
                this.scrolled(g, win, x + 13.0F, top, ww - 26.0F, bottom);
            }

            if (foot) {
                AirPicturePayload.Unit to = this.unit();
                this.ui
                    .button(
                        g,
                        x + 13.0F,
                        y + hh - 13.0F - 34.0F,
                        ww - 26.0F,
                        34.0F,
                        "end",
                        to != null ? tr("screen.irondrone.console.designate", this.number(to)) : tr("screen.irondrone.console.designate.nearest"),
                        true,
                        to != null && to.status() == 2 ? null : () -> this.send((byte)6, this.unit() != null ? this.unitId : -1, this.blipId)
                    );
            }

            this.ui.grip(x + ww - 4.0F, y + 18.0F, 7.0F, hh - 36.0F, () -> this.grab(win, 1));
            this.ui.grip(x + 18.0F, y + hh - 4.0F, ww - 36.0F, 7.0F, () -> this.grab(win, 2));
            boolean corner = this.ui.grip(x + ww - 15.0F, y + hh - 15.0F, 18.0F, 18.0F, () -> this.grab(win, 3));
            int c = !corner && (this.held != win || this.holdHow != 3) ? 1728053247 : -328966;
            TabletSkin.line(g, x + ww - 5.5F, y + hh - 11.5F, x + ww - 5.5F, y + hh - 5.5F, 1.0F, c);
            TabletSkin.line(g, x + ww - 11.5F, y + hh - 5.5F, x + ww - 5.5F, y + hh - 5.5F, 1.0F, c);
        }

        this.ui.mx = mx;
        this.ui.my = my;
    }

    private void scrolled(GuiGraphics g, ConsoleWindows.Win win, float x, float top, float wide, float bottom) {
        g.flush();
        g.enableScissor(Math.round((x - 7.0F) * this.k), Math.round(top * this.k), Math.round((x + wide + 7.0F) * this.k), Math.round(bottom * this.k));
        this.ui.clip(x - 7.0F, top, wide + 14.0F, bottom - top);
        AirDefenceConsoleScreen.Body b = new AirDefenceConsoleScreen.Body(g, x, top - win.scroll, wide);
        this.rows(win, b);
        g.flush();
        g.disableScissor();
        this.ui.unclip();
        win.content = b.y + win.scroll - top;
        win.room = Math.max(0.0F, win.content - (bottom - top));
        win.scroll = Mth.clamp(win.scroll, 0.0F, win.room);
        if (win.room > 0.5F) {
            float span = bottom - top;
            float th = Math.max(14.0F, span * span / (span + win.room));
            float ty = top + (span - th) * win.scroll / win.room;
            TabletSkin.round(g, x + wide + 6.5F, ty, 1.6F, th, 0.8F, -12829636);
        }
    }

    private static List<String> wrap(String s, float size, float width) {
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

    private void ghost(GuiGraphics g, float x, float y, float bw, float bh, String sym, String title, boolean on, @Nullable Runnable fn) {
        boolean hover = this.ui.hit(x, y, bw, bh, "", fn) && fn != null;
        float lit = Anim.toward("kp.g" + title, hover ? 1.0F : 0.0F, 16.0F);
        TabletSkin.round(g, x, y, bw, bh, 7.0F, on ? (fn == null ? -7697782 : -328966) : Anim.mix(-15066598, -14013910, lit));
        int ink = on ? -16185079 : (fn == null ? -11184811 : Anim.mix(-2368549, -328966, lit));
        float size = 9.2F;
        float iw = sym.isEmpty() ? 0.0F : size + 6.0F;
        float tw = Math.min(bw - iw - 10.0F, TabletSkin.measure(title, size, on));
        if (iw > 0.0F) {
            TabletSkin.icon(g, sym, x + (bw - tw - iw) / 2.0F + size / 2.0F, y + bh / 2.0F, (size + 2.5F) * this.ui.bounce(x, y, bw, bh), ink);
        }

        TabletSkin.text(g, title, x + (bw + iw) / 2.0F, y + bh / 2.0F - 0.3F, size, ink, 0.5F, tw + 1.0F, on);
    }

    private String economyLine(FireRules.Economy e) {
        return e == FireRules.Economy.OFF
            ? tr("screen.irondrone.console.economy.tip.off.what") + "."
            : tr("screen.irondrone.console.economy.tip.reach", Math.round(e.gunReach * 100.0), Math.round(e.missileReach * 100.0))
                + (e.oneEach ? ". " + tr("screen.irondrone.console.economy.tip.one") : "")
                + ".";
    }

    private static String economyTip(FireRules.Economy e) {
        String key = "screen.irondrone.console.economy.tip.";
        if (e == FireRules.Economy.OFF) {
            return tr(key + "off") + "\n" + tr(key + "off.what");
        } else {
            int burst = 20;
            int pause = 12;
            String s = tr(key + "saving", Math.round(e.saving(burst, pause) * 100.0))
                + "\n"
                + tr(key + "reach", Math.round(e.gunReach * 100.0), Math.round(e.missileReach * 100.0))
                + "\n"
                + tr(key + "bursts", Math.round((1.0 - e.burstShare()) * 100.0), String.format(Locale.ROOT, "%.1f", e.pauseFactor()))
                + "\n"
                + tr(key + "single", String.format(Locale.ROOT, "%.1f", e.shotFactor()));
            return e.oneEach ? s + "\n" + tr(key + "one") : s;
        }
    }

    private void panelRows(AirDefenceConsoleScreen.Body b) {
        String[] modes = modeNames();
        int same = -1;

        for (int i = 0; i < MODES.length; i++) {
            if (this.allIn(MODES[i])) {
                same = i;
            }
        }

        b.caption("bot", tr("screen.irondrone.kp.all"));
        b.choice("all", modes, same, null, true, ix -> {
            this.send((byte)5, -1, MODES[ix].ordinal());
            this.say(tr("screen.irondrone.kp.all.set", modes[ix]));
        });
        b.y += 9.0F;
        b.flag("link", tr("screen.irondrone.kp.auto"), "kp.auto", this.post.autoAssign(), () -> this.send((byte)8, this.post.autoAssign() ? 0 : 1, 0));
        b.y += 9.0F;
        FireRules.Economy[] levels = FireRules.Economy.values();
        FireRules.Economy now = this.post.rules().economy();
        String[] names = new String[levels.length];
        String[] tips = new String[levels.length];

        for (int ix = 0; ix < levels.length; ix++) {
            names[ix] = tr("screen.irondrone.console.economy." + lower(levels[ix]));
            tips[ix] = economyTip(levels[ix]);
        }

        b.caption("ammo", tr("screen.irondrone.console.economy"));
        b.choice(
            "eco",
            names,
            now.ordinal(),
            tips,
            true,
            ix -> PacketDistributor.sendToServer(
                CommandPostPayload.rules(this.post.getId(), this.post.rules().withEconomy(levels[ix])), new CustomPacketPayload[0]
            )
        );
        b.y += 6.0F;
        b.note(this.economyLine(this.forcedTip >= 0 && this.forcedTip < levels.length ? levels[this.forcedTip] : now));
        b.y += 8.0F;
        b.sep();
        b.y += 10.0F;
        this.cardRows(b);
    }

    private void cardRows(AirDefenceConsoleScreen.Body b) {
        AirPicturePayload.Blip blip = this.blip(this.blipId);
        AirPicturePayload.Depot depot = this.store();
        AirPicturePayload.Battery bt = this.battery();
        AirPicturePayload.Radar radar = this.radar();
        AirPicturePayload.Jammer jam = this.jammer();
        AirPicturePayload.Unit u = this.unit();
        if (blip != null) {
            this.targetCard(b, blip);
        } else if (depot != null) {
            this.storeCard(b, depot);
        } else if (bt != null) {
            this.batteryCard(b, bt);
        } else if (radar != null) {
            b.head(tr("screen.irondrone.console.card.radar"), tr("screen.irondrone.console." + (radar.up() ? "radar.up" : "radar.folded")), false);
            b.y += 7.0F;
            b.name(tr(RadarTruckEntity.nameKey(radar.type())));
            b.y += 7.0F;
            b.tiles(new String[]{tr("screen.irondrone.console.row.reach"), tr("gui.irondrone.map.scale", Math.round(radar.range())), ""});
            b.y += 8.0F;
            b.one(
                radar.up() ? "stow" : "alt",
                tr("screen.irondrone.console." + (radar.up() ? "stow" : "deploy")),
                false,
                () -> this.send((byte)10, radar.id(), radar.up() ? 0 : 1)
            );
        } else if (jam != null) {
            b.head(tr("screen.irondrone.console.card.jammer"), tr(jam.on() ? "gui.irondrone.map.jammer.on" : "gui.irondrone.map.jammer.off"), false);
            b.y += 7.0F;
            b.name(tr("entity.irondrone." + jam.kind()));
            b.y += 7.0F;
            b.tiles(
                new String[]{
                    tr("screen.irondrone.console.row.jam_link"),
                    jam.link() > 0.0F ? tr("gui.irondrone.map.scale", Math.round(Jamming.lostRadius(jam.link()))) : "вЂ”"
                },
                new String[]{tr("screen.irondrone.console.row.jam_gnss"), jam.gnss() > 0.0F ? tr("gui.irondrone.map.scale", Math.round(jam.gnss())) : "вЂ”"}
            );
            b.y += 8.0F;
            b.one(
                jam.on() ? "off" : "tower",
                tr("screen.irondrone.console." + (jam.on() ? "jammer.off" : "jammer.on")),
                false,
                () -> this.send((byte)10, jam.id(), jam.on() ? 0 : 1)
            );
        } else if (u != null) {
            this.unitCard(b, u);
        } else {
            float cy = b.y + 34.0F;
            TabletSkin.disc(b.g, b.x + b.wide / 2.0F, cy, 19.0F, -15066598);
            TabletSkin.icon(b.g, "end", b.x + b.wide / 2.0F, cy, 17.0F, -2368549);
            b.y = cy + 28.0F;

            for (String part : wrap(tr("screen.irondrone.console.hint"), 9.2F, Math.min(b.wide, 130.0F))) {
                TabletSkin.text(b.g, part, b.x + b.wide / 2.0F, b.y + 5.5F, 9.2F, -5526613, 0.5F, b.wide, false);
                b.y += 12.5F;
            }
        }
    }

    private void targetCard(AirDefenceConsoleScreen.Body b, AirPicturePayload.Blip blip) {
        float[] at = ClientAirPicture.position(blip);
        double dx = at[0] - this.post.getX();
        double dz = at[2] - this.post.getZ();
        int azimuth = Math.floorMod(Math.round((float)Math.toDegrees(Math.atan2(dx, -dz))), 360);
        int eta = this.eta(blip);
        b.head(tr("screen.irondrone.console.card.target"), tr("screen.irondrone.console." + (blip.own() ? "own" : "foreign")), !blip.own());
        b.y += 7.0F;
        b.name(blipName(blip));
        b.y += 7.0F;
        b.tiles(
            new String[]{tr("screen.irondrone.console.row.height"), tr("gui.irondrone.map.scale", Math.round(at[1]))},
            new String[]{tr("screen.irondrone.console.row.speed"), tr("screen.irondrone.console.speed", Math.round(blip.speed() * 3.6F))},
            new String[]{
                tr("screen.irondrone.console.row.range"),
                tr("screen.irondrone.console.range_bearing", Math.round(Math.sqrt(dx * dx + dz * dz)), String.format(Locale.ROOT, "%03d", azimuth))
            },
            new String[]{tr("screen.irondrone.console.row.eta"), eta < 0 ? "вЂ”" : clock(eta)}
        );
        b.y += 8.0F;
        if (blip.own()) {
            b.note(
                tr("screen.irondrone.console." + (blip.diving() ? "course.diving" : (this.plotting ? "course.plotting" : "course.hint")), this.plotted.size())
            );
            b.y += 8.0F;
            b.one("waypoint", tr("screen.irondrone.console.course"), this.plotting, blip.diving() ? null : () -> {
                this.plotting = !this.plotting;
                this.plotted.clear();
            });
            b.y += 8.0F;
            int high = this.heightShown();
            b.step(
                tr("screen.irondrone.console.course.altitude"),
                tr("gui.irondrone.map.scale", high),
                blip.diving() ? null : () -> this.askHeight(high - 5),
                blip.diving() ? null : () -> this.askHeight(high + 5)
            );
        } else {
            List<String> on = new ArrayList<>();

            for (AirPicturePayload.Unit u : this.units()) {
                if (u.designated() == blip.id()) {
                    on.add(this.unitName(u));
                }
            }

            b.note(on.isEmpty() ? tr("screen.irondrone.kp.unassigned") : tr("screen.irondrone.kp.assigned", String.join(", ", on)));
        }
    }

    private void unitCard(AirDefenceConsoleScreen.Body b, AirPicturePayload.Unit u) {
        boolean live = u.status() != 2;
        b.head(tr("screen.irondrone.console.card.unit", this.number(u)), status(u), false);
        b.y += 7.0F;
        b.name(this.unitName(u));
        b.y += 7.0F;
        AirPicturePayload.Blip ordered = this.blip(u.designated());
        AirPicturePayload.Blip engaged = this.blip(u.target());
        b.tiles(
            new String[]{tr("screen.irondrone.console.row.ammo"), u.ammo() + " / " + u.maxAmmo()},
            new String[]{
                tr("screen.irondrone.console.row.reserve"), u.reserve() > 0 ? Integer.toString(u.reserve()) : tr("screen.irondrone.console.reserve.empty")
            },
            new String[]{
                tr("screen.irondrone.console.row.task"),
                ordered != null ? tr("screen.irondrone.console.task.ordered", blipName(ordered)) : (engaged != null ? blipName(engaged) : "вЂ”"),
                ""
            }
        );
        b.y += 9.0F;
        b.caption("bot", tr("screen.irondrone.kp.mode"));
        b.choice("umode", modeNames(), modeIndex(u.mode()), null, live, i -> this.send((byte)4, this.unitId, MODES[i].ordinal()));
        b.y += 8.0F;
        Runnable cancel = live && u.designated() >= 0 ? () -> this.send((byte)6, this.unitId, -1) : null;
        boolean stowed = u.status() == 1;
        if (live && (stowed || u.kind() == 2)) {
            b.two(
                stowed ? "alt" : "stow",
                tr("screen.irondrone.console." + (stowed ? "deploy" : "stow")),
                () -> this.send((byte)10, u.id(), stowed ? 1 : 0),
                "",
                tr("screen.irondrone.console.unit.cancel"),
                cancel
            );
        } else {
            b.one("", tr("screen.irondrone.console.unit.cancel"), false, cancel);
        }
    }

    private void storeCard(AirDefenceConsoleScreen.Body b, AirPicturePayload.Depot depot) {
        GuiGraphics g = b.g;
        b.head(tr("screen.irondrone.console.card.store"), tr("screen.irondrone.console.tag.store", depot.crates()), false);
        b.y += 7.0F;
        b.name(tr("screen.irondrone.console.store"));
        b.y += 9.0F;
        boolean own = this.reachHeld || Util.getMillis() - this.reachAt < 1500L;
        double at = own ? this.reachValue : sliderOf(depot.range());
        TabletSkin.icon(g, "ammo", b.x + 6.0F, b.y + 6.0F, 11.7F, -2368549);
        TabletSkin.label(g, tr("screen.irondrone.console.store.reach"), b.x + 16.0F, b.y + 5.7F, 9.2F, -2368549, b.wide - 70.0F);
        TabletSkin.text(
            g, tr("gui.irondrone.map.scale", own ? reachOf(this.reachValue) : depot.range()), b.x + b.wide, b.y + 5.7F, 9.2F, -328966, 1.0F, 60.0F, true
        );
        b.y += 20.0F;
        this.ui.slider(g, b.x + 5.0F, b.y + 3.0F, b.wide - 10.0F, at, v -> {
            this.reachHeld = true;
            this.reachValue = v;
        }, () -> {
            this.reachHeld = false;
            this.reachAt = Util.getMillis();
            this.send((byte)11, this.storeKey, reachOf(this.reachValue));
        });
        b.y += 15.0F;
        b.note(tr("screen.irondrone.kp.store.tip"));
    }

    private void batteryCard(AirDefenceConsoleScreen.Body b, AirPicturePayload.Battery bt) {
        b.head(
            tr("screen.irondrone.console.card.battery"),
            tr("screen.irondrone.console." + (!bt.loaded() ? "battery.far" : (bt.ready() ? "battery.ready" : "battery.stowed"))),
            false
        );
        b.y += 7.0F;
        b.name(batteryName(bt.kind()));
        b.y += 7.0F;
        BlockPos t = BATTERY_TARGET.get(bt.key());
        double far = this.batteryRange(bt);
        boolean reach = far >= bt.minRange() && far <= bt.maxRange();
        b.tiles(
            new String[]{tr("screen.irondrone.console.row.rounds"), bt.rounds() + " / " + bt.capacity()},
            new String[]{tr("screen.irondrone.console.row.fires"), Math.round(bt.minRange()) + "вЂ“" + Math.round(bt.maxRange())},
            new String[]{
                tr("screen.irondrone.console.row.aim"), t == null ? tr("screen.irondrone.console.battery.no_target") : "X " + t.getX() + "  Z " + t.getZ()
            },
            new String[]{
                tr("screen.irondrone.console.row.distance"),
                t == null ? "вЂ”" : tr(reach ? "gui.irondrone.map.scale" : "screen.irondrone.console.battery.out_of_reach", Math.round(far))
            }
        );
        b.y += 8.0F;
        b.one("cross", tr("screen.irondrone.console.battery.aim"), this.aiming, () -> this.aiming = !this.aiming);
        b.y += 8.0F;
        int salvo = this.salvoShown();
        int most = this.salvoMost();
        b.step(
            tr("screen.irondrone.console.battery.salvo"),
            Integer.toString(salvo),
            salvo > 1 ? () -> BATTERY_SALVO.put(this.batteryKey, salvo - 1) : null,
            salvo < most ? () -> BATTERY_SALVO.put(this.batteryKey, salvo + 1) : null
        );
        b.y += 7.0F;
        b.choice(
            "bmode",
            new String[]{tr("screen.irondrone.fire_panel.mode.ranging"), tr("screen.irondrone.fire_panel.mode.zone")},
            this.zoneShown() ? 1 : 0,
            null,
            true,
            i -> BATTERY_ZONE.put(this.batteryKey, i == 1)
        );
        b.y += 7.0F;
        if (this.zoneShown()) {
            int step = this.areaStep();
            b.step(
                tr("screen.irondrone.console.battery.area"),
                FirePanelScreen.areaName(step).getString(),
                step > 0 ? () -> BATTERY_AREA.put(this.batteryKey, step - 1) : null,
                step < Artillery.AREAS.length - 1 ? () -> BATTERY_AREA.put(this.batteryKey, step + 1) : null
            );
        } else {
            b.note(tr("screen.irondrone.fire_panel.ranging_hint", 40));
        }

        b.y += 7.0F;
        float half = (b.wide - 5.0F) / 2.0F;
        this.ui
            .button(b.g, b.x, b.y, half, 26.0F, "launch", tr("screen.irondrone.console.battery.fire"), true, this.batteryReady(bt) ? this::fireBattery : null);
        this.ghost(
            b.g,
            b.x + half + 5.0F,
            b.y,
            half,
            26.0F,
            "",
            tr("screen.irondrone.console.battery.stand_down"),
            false,
            () -> PacketDistributor.sendToServer(
                new BatteryOrderPayload(this.post.getId(), this.batteryKey, Optional.empty(), 0, 0), new CustomPacketPayload[0]
            )
        );
        b.y += 34.0F;
        b.note(tr("screen.irondrone.console." + (this.aiming ? "battery.aiming" : "battery.hint")));
    }

    private static String ruleRow(byte vehicle) {
        return vehicle == 0 ? "screen.irondrone.console.rules.missiles" : AirDefence.nameKey(vehicle);
    }

    private static boolean never(byte vehicle, FireRules.Category kind) {
        for (byte k : FireRules.KINDS) {
            if (AirDefence.rulesRow(k) == vehicle) {
                for (MunitionTypes t : kind.types) {
                    if (FireRules.possible(k, t)) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    private void cell(GuiGraphics g, float cx, float cy, float r, boolean on, Object key, String tip, Runnable fn) {
        boolean hover = this.ui.hit(cx - r - 1.0F, cy - r - 1.0F, 2.0F * r + 2.0F, 2.0F * r + 2.0F, tip, fn);
        float t = Anim.toward(key, on ? 1.0F : 0.0F, 20.0F);
        TabletSkin.ring(g, cx, cy, r - 0.5F, 1.0F, hover ? -328966 : 1308622847);
        if (t > 0.01F) {
            TabletSkin.disc(g, cx, cy, r * (0.6F + 0.4F * t), TabletSkin.alpha(-328966, t));
            TabletSkin.icon(g, "check", cx, cy, r * 1.1F, TabletSkin.alpha(-16053493, t));
        }
    }

    private void sendRules(FireRules rules) {
        PacketDistributor.sendToServer(CommandPostPayload.rules(this.post.getId(), rules), new CustomPacketPayload[0]);
    }

    private void sweepRules(int row, int col) {
        FireRules.Category[] kinds = FireRules.Category.values();
        FireRules rules = this.post.rules();
        boolean all = true;

        for (int r = 0; r < TABLE_VEHICLES.length; r++) {
            for (int c = 0; c < kinds.length; c++) {
                if ((row < 0 || r == row) && (col < 0 || c == col) && !never(TABLE_VEHICLES[r], kinds[c])) {
                    all &= rules.engages(TABLE_VEHICLES[r], kinds[c]);
                }
            }
        }

        for (int r = 0; r < TABLE_VEHICLES.length; r++) {
            for (int cx = 0; cx < kinds.length; cx++) {
                if ((row < 0 || r == row)
                    && (col < 0 || cx == col)
                    && !never(TABLE_VEHICLES[r], kinds[cx])
                    && rules.engages(TABLE_VEHICLES[r], kinds[cx]) == all) {
                    rules = rules.toggled(TABLE_VEHICLES[r], kinds[cx]);
                }
            }
        }

        this.sendRules(rules);
    }

    private void rulesRows(AirDefenceConsoleScreen.Body b) {
        if (this.detail) {
            this.detailRows(b);
        } else {
            GuiGraphics g = b.g;
            b.note(tr("screen.irondrone.kp.rules.tip"));
            b.y += 8.0F;
            FireRules.Category[] kinds = FireRules.Category.values();
            FireRules rules = this.post.rules();
            float nameW = 0.0F;

            for (byte vehicle : TABLE_VEHICLES) {
                nameW = Math.max(nameW, TabletSkin.measure(tr(ruleRow(vehicle)), 9.4F, true));
            }

            nameW = Math.min(nameW + 16.0F, b.wide * 0.4F);
            float cw = (b.wide - nameW) / kinds.length;

            for (int c = 0; c < kinds.length; c++) {
                int col = c;
                float cx = b.x + nameW + c * cw;
                boolean hover = this.ui.hit(cx + 1.0F, b.y, cw - 2.0F, 19.5F, "", () -> this.sweepRules(-1, col));
                if (hover) {
                    TabletSkin.round(g, cx + 1.0F, b.y, cw - 2.0F, 19.5F, 6.0F, -15066598);
                }

                TabletSkin.text(
                    g,
                    tr("screen.irondrone.console.category_short." + lower(kinds[c])),
                    cx + cw / 2.0F,
                    b.y + 9.5F,
                    7.8F,
                    hover ? -328966 : -5526613,
                    0.5F,
                    cw - 3.0F,
                    false
                );
            }

            b.y += 22.5F;

            for (int r = 0; r < TABLE_VEHICLES.length; r++) {
                int row = r;
                byte vehicle = TABLE_VEHICLES[r];
                String name = tr(ruleRow(vehicle));
                if (this.ui.hit(b.x, b.y, nameW - 3.0F, 27.0F, "", () -> this.sweepRules(row, -1))) {
                    TabletSkin.round(g, b.x, b.y, nameW - 3.0F, 27.0F, 7.0F, -15066598);
                }

                TabletSkin.strong(g, name, b.x + 6.5F, b.y + 13.2F, 9.4F, -328966, nameW - 12.0F);

                for (int c = 0; c < kinds.length; c++) {
                    FireRules.Category kind = kinds[c];
                    float cx = b.x + nameW + c * cw + cw / 2.0F;
                    float cy = b.y + 13.5F;
                    if (never(vehicle, kind)) {
                        TabletSkin.line(g, cx - 4.0F, cy, cx + 4.0F, cy, 1.2F, -9671572);
                    } else {
                        boolean on = rules.engages(vehicle, kind);
                        this.cell(
                            g,
                            cx,
                            cy,
                            11.0F,
                            on,
                            new AirDefenceConsoleScreen.RuleCell(r, c, false),
                            tr("screen.irondrone.console." + (on ? "cell.on" : "cell.off"), name, tr("screen.irondrone.console.category." + lower(kind))),
                            () -> this.sendRules(this.post.rules().toggled(vehicle, kind))
                        );
                    }
                }

                b.y += 30.0F;
            }

            b.y += 5.0F;
            b.one("tune", tr("screen.irondrone.console.detail.open"), false, () -> this.setDetail(true));
        }
    }

    private void sendRow(int row, int mask) {
        PacketDistributor.sendToServer(new CommandPostPayload(this.post.getId(), (byte)13, row, mask), new CustomPacketPayload[0]);
    }

    private void detailRows(AirDefenceConsoleScreen.Body b) {
        GuiGraphics g = b.g;
        b.note(tr("screen.irondrone.kp.detail.tip"));
        b.y += 8.0F;
        FireRules rules = this.post.rules();
        byte[] kinds = FireRules.KINDS;
        List<MunitionTypes> types = MunitionTypes.ALL;
        float nameW = 0.0F;

        for (byte kind : kinds) {
            nameW = Math.max(nameW, TabletSkin.measure(tr(AirDefence.nameKey(kind)), 8.4F, true));
        }

        nameW += 22.0F;
        float countW = 26.0F;
        float cell = Mth.clamp((b.wide - nameW - countW) / types.size(), 9.0F, 18.0F);
        float x0 = b.x + nameW;
        float tall = Math.max(cell, 14.0F);
        int every = 0;

        for (MunitionTypes t : types) {
            every |= 1 << t.ordinal();
        }

        int whole = every;
        int c = 0;

        while (c < types.size()) {
            MunitionTypes.Group group = types.get(c).group();
            int end = c;

            while (end < types.size() && types.get(end).group() == group) {
                end++;
            }

            float gx0 = x0 + c * cell + 1.0F;
            float gx1 = x0 + end * cell - 1.0F;
            TabletSkin.label(g, tr("screen.irondrone.tablet.group." + group.id), gx0, b.y + 4.0F, 6.4F, -9671572, gx1 - gx0);
            fill(g, gx0, b.y + 9.5F, gx1, b.y + 9.5F + Math.max(TabletSkin.px, 0.5F), -13421773);
            c = end;
        }

        b.y += 13.0F;
        g.flush();

        for (int cx = 0; cx < types.size(); cx++) {
            MunitionTypes type = types.get(cx);
            float cxx = x0 + cx * cell;
            int bit = 1 << type.ordinal();
            if (this.ui.hit(cxx, b.y, cell, 18.0F, tr("screen.irondrone.tablet.short." + type.id), () -> {
                FireRules now = this.post.rules();
                boolean all = true;

                for (int rxx = 0; rxx < kinds.length; rxx++) {
                    all &= (FireRules.possibleMask(rxx) & bit) == 0 || (now.rowMask(rxx) & bit) != 0;
                }

                for (int rx = 0; rx < kinds.length; rx++) {
                    if ((FireRules.possibleMask(rx) & bit) != 0) {
                        this.sendRow(rx, all ? now.rowMask(rx) & ~bit : now.rowMask(rx) | bit);
                    }
                }
            })) {
                TabletSkin.round(g, cxx, b.y, cell, 18.0F, 4.0F, -15066598);
                g.flush();
            }

            float s = Math.min(1.0F, (cell - 1.0F) / 16.0F);
            g.pose().pushPose();
            g.pose().translate(cxx + (cell - 16.0F * s) / 2.0F, b.y + 9.0F - 8.0F * s, 0.0F);
            g.pose().scale(s, s, 1.0F);
            g.renderItem(MunitionPicker.icon(type), 0, 0);
            g.pose().popPose();
        }

        b.y += 21.0F;

        for (int r = 0; r < kinds.length; r++) {
            int row = r;
            float cy = b.y + tall / 2.0F;
            boolean own = rules.ownRow(r);
            String name = tr(AirDefence.nameKey(kinds[r]));
            if (r > 0 && AirDefence.gun(kinds[r]) != AirDefence.gun(kinds[r - 1])) {
                fill(g, b.x, b.y - 0.5F, x0 + types.size() * cell + countW, b.y - 0.5F + Math.max(TabletSkin.px, 0.5F), -13421773);
            }

            if (this.ui.hit(b.x, b.y, nameW - 15.0F, tall, "", () -> {
                int can = whole & FireRules.possibleMask(row);
                this.sendRow(row, this.post.rules().rowMask(row) == can ? 0 : can);
            })) {
                TabletSkin.round(g, b.x, b.y + 0.5F, nameW - 15.0F, tall - 1.0F, 4.0F, -15066598);
            }

            TabletSkin.text(g, name, b.x + 4.0F, cy - 0.3F, 8.4F, own ? -328966 : -5526613, 0.0F, nameW - 22.0F, own);
            if (own) {
                this.ui.small(g, x0 - 8.0F, cy, 12.0F, "reset", tr("screen.irondrone.kp.detail.same"), false, () -> this.sendRow(row, -1));
            }

            int mask = rules.rowMask(r);
            int ticked = 0;

            for (int cx = 0; cx < types.size(); cx++) {
                MunitionTypes type = types.get(cx);
                float cxx = x0 + cx * cell + cell / 2.0F;
                String pair = "detail." + (FireRules.possible(kinds[r], type) ? ((mask >> type.ordinal() & 1) != 0 ? "on" : "off") : "never");
                String tip = tr("screen.irondrone.console." + pair, name, tr("screen.irondrone.tablet.short." + type.id));
                if (!FireRules.possible(kinds[r], type)) {
                    this.ui.hit(cxx - cell / 2.0F, b.y, cell, tall, tip, null);
                    TabletSkin.line(g, cxx - cell * 0.16F, cy, cxx + cell * 0.16F, cy, 1.0F, 1358954495);
                } else {
                    boolean on = (mask >> type.ordinal() & 1) != 0;
                    int bit = 1 << type.ordinal();
                    boolean hover = this.ui.hit(cxx - cell / 2.0F, b.y, cell, tall, tip, () -> this.sendRow(row, this.post.rules().rowMask(row) ^ bit));
                    if (hover) {
                        TabletSkin.ring(g, cxx, cy, Math.min(cell, tall) * 0.4F, 0.8F, 1946157055);
                    }

                    float t = Anim.toward(new AirDefenceConsoleScreen.RuleCell(r, cx, true), on ? 1.0F : 0.0F, 20.0F);
                    if (t > 0.01F) {
                        TabletSkin.disc(g, cxx, cy, cell * 0.22F * (0.5F + 0.5F * t), TabletSkin.alpha(own ? -328966 : -7039852, t));
                    }

                    if (t < 0.99F) {
                        TabletSkin.ring(g, cxx, cy, cell * 0.19F, 0.75F, TabletSkin.alpha(hover ? -328966 : 1627389951, 1.0F - t));
                    }

                    ticked += on ? 1 : 0;
                }
            }

            TabletSkin.text(g, ticked + "/" + types.size(), x0 + types.size() * cell + countW, cy - 0.2F, 6.8F, -9671572, 1.0F, countW, false);
            b.y += tall;
        }

        b.y += 9.0F;
        b.one("left", tr("screen.irondrone.kp.detail.back"), false, () -> this.setDetail(false));
    }

    private void alertRows(AirDefenceConsoleScreen.Body b) {
        GuiGraphics g = b.g;
        boolean auto = this.post.autoAlerts();
        b.choice(
            "amode",
            new String[]{tr("screen.irondrone.console.alerts.manual"), tr("screen.irondrone.console.alerts.auto")},
            auto ? 1 : 0,
            null,
            true,
            i -> this.send((byte)14, i, 0)
        );
        b.y += 6.0F;
        b.note(tr("screen.irondrone.kp." + (auto ? "alerts.tip.auto" : "alerts.tip.manual")));
        b.y += 8.0F;
        float half = (b.wide - 5.0F) / 2.0F;

        for (int i = 0; i < SOUNDED.length; i++) {
            SirenEntity.Alert a = SOUNDED[i];
            boolean last = i == SOUNDED.length - 1;
            boolean whole = last && i % 2 == 0;
            this.ghost(
                g,
                b.x + (whole ? 0.0F : i % 2 * (half + 5.0F)),
                b.y,
                whole ? b.wide : half,
                27.0F,
                a == SirenEntity.Alert.CLEAR ? "off" : "",
                tr("screen.irondrone.console.alert." + lower(a)),
                !auto && this.post.alert() == a,
                auto ? null : () -> this.send((byte)15, a.ordinal(), 0)
            );
            if (i % 2 == 1 || last) {
                b.y += 27 + (last ? 0 : 5);
            }
        }

        b.y += 9.0F;
        b.sep();
        b.y += 9.0F;
        b.caption("bell", tr("screen.irondrone.kp.voice"));
        int[] order = new int[]{1, 0};
        b.choice(
            "voice",
            new String[]{tr("screen.irondrone.console.voice." + VOICE_KEYS[order[0]]), tr("screen.irondrone.console.voice." + VOICE_KEYS[order[1]])},
            this.post.voice() == order[0] ? 0 : 1,
            null,
            true,
            ix -> this.send((byte)16, order[ix], 0)
        );
        b.y += 10.0F;
        b.flag(
            "drone",
            tr("screen.irondrone.console.alerts.own"),
            "kp.own",
            this.post.ownAlerts(),
            auto ? () -> this.send((byte)17, this.post.ownAlerts() ? 0 : 1, 0) : null
        );
    }

    private void reportRows(AirDefenceConsoleScreen.Body b) {
        GuiGraphics g = b.g;
        AirDefenceReportPayload r = AirDefenceReportPayload.latest();
        if (r != null && r.post() == this.post.getId()) {
            FireRules.Category[] kinds = FireRules.Category.values();
            int[] today = new int[kinds.length];
            int day = 0;
            int before = 0;
            int all = 0;
            int most = 1;

            for (MunitionTypes type : MunitionTypes.ALL) {
                int i = type.ordinal();
                int t = i < r.today().size() ? r.today().get(i) : 0;
                today[FireRules.Category.of(type).ordinal()] += t;
                day += t;
                before += i < r.before().size() ? r.before().get(i) : 0;
                all += i < r.total().size() ? r.total().get(i) : 0;
            }

            for (int n : today) {
                most = Math.max(most, n);
            }

            long time = this.minecraft.level == null ? 0L : this.minecraft.level.getDayTime();
            String now = String.format(Locale.ROOT, "%02d:%02d", (time / 1000L + 6L) % 24L, time % 1000L * 60L / 1000L);
            String big = Integer.toString(day);
            float bw = TabletSkin.measure(big, 34.0F, true);
            TabletSkin.strong(g, big, b.x, b.y + 19.0F, 34.0F, -328966, bw + 2.0F);
            TabletSkin.strong(g, tr("screen.irondrone.kp.report.today"), b.x + bw + 10.0F, b.y + 12.5F, 9.8F, -328966, b.wide - bw - 10.0F);
            TabletSkin.label(
                g, tr("screen.irondrone.console.report.period", r.day() + 1L, now), b.x + bw + 10.0F, b.y + 25.0F, 8.2F, -5526613, b.wide - bw - 10.0F
            );
            b.y += 46.0F;
            float nameW = 0.0F;

            for (FireRules.Category kind : kinds) {
                nameW = Math.max(nameW, TabletSkin.measure(tr("screen.irondrone.console.category_short." + lower(kind)), 9.2F, false));
            }

            nameW += 9.0F;

            for (int i = 0; i < kinds.length; i++) {
                float cy = b.y + 6.5F;
                float bx = b.x + nameW;
                float bar = b.wide - nameW - 24.0F;
                TabletSkin.label(g, tr("screen.irondrone.console.category_short." + lower(kinds[i])), b.x, cy - 0.3F, 9.2F, -2368549, nameW);
                TabletSkin.round(g, bx, cy - 2.0F, bar, 4.0F, 2.0F, -14277082);
                if (today[i] > 0) {
                    TabletSkin.round(g, bx, cy - 2.0F, Math.max(4.0F, bar * today[i] / most), 4.0F, 2.0F, -328966);
                }

                TabletSkin.text(g, Integer.toString(today[i]), b.x + b.wide, cy - 0.3F, 9.2F, -328966, 1.0F, 22.0F, true);
                b.y += 19.5F;
            }

            b.y += 2.0F;
            b.tiles(
                new String[]{tr("screen.irondrone.console.report.before_label"), Integer.toString(before)},
                new String[]{tr("screen.irondrone.console.report.total_label"), Integer.toString(all)}
            );
        } else {
            b.note(tr("screen.irondrone.console.report.none"));
        }
    }

    private void logRows(AirDefenceConsoleScreen.Body b) {
        GuiGraphics g = b.g;
        List<ConsoleLog.Entry> log = ConsoleLog.of(this.post.getId());
        if (log.isEmpty()) {
            b.note(tr("screen.irondrone.kp.log.empty"));
        } else {
            for (int i = log.size() - 1; i >= 0; i--) {
                ConsoleLog.Entry e = log.get(i);
                List<String> parts = wrap(e.text().getString(), 9.0F, b.wide - 72.0F);
                float tall = Math.max(22.0F, parts.size() * 11.5F + 10.5F);
                if (this.ui.over(b.x - 3.0F, b.y, b.wide + 6.0F, tall)) {
                    TabletSkin.round(g, b.x - 3.0F, b.y, b.wide + 6.0F, tall, 7.0F, -15066598);
                }

                TabletSkin.label(g, e.time(), b.x + 2.0F, b.y + 10.7F, 7.4F, -5526613, 44.0F);
                TabletSkin.icon(g, e.icon(), b.x + 55.0F, b.y + 11.0F, 11.0F, -2368549);

                for (int n = 0; n < parts.size(); n++) {
                    TabletSkin.label(g, parts.get(n), b.x + 66.0F, b.y + 10.7F + n * 11.5F, 9.0F, e.color(), b.wide - 68.0F);
                }

                b.y += tall + 1.5F;
            }
        }
    }

    private void drawHint(GuiGraphics g) {
        String s = this.ui.hint;
        if (!s.isEmpty() && !this.ui.dragging() && this.held == null) {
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
        if (this.zoom <= 0.0F) {
            this.home();
        }

        TabletSkin.px = 1.0F / (this.k * (float)this.minecraft.getWindow().getGuiScale());
        this.ui.motion = true;
        this.ui.begin(this.mouseX, this.mouseY);
        g.pose().pushPose();
        g.pose().scale(this.k, this.k, 1.0F);
        this.drawMap(g, partialTick);
        g.flush();
        g.pose().translate(0.0F, 0.0F, 300.0F);
        this.drawChrome(g);
        this.drawHeader(g);
        List<ConsoleWindows.Win> order = List.copyOf(wins().stack);

        for (int i = 0; i < order.size(); i++) {
            ConsoleWindows.Win win = order.get(i);
            if (win.open) {
                boolean covered = false;

                for (int j = i + 1; j < order.size(); j++) {
                    covered |= order.get(j).has(this.mouseX, this.mouseY);
                }

                g.flush();
                g.pose().translate(0.0F, 0.0F, 200.0F);
                this.drawWindow(g, win, covered);
            }
        }

        g.flush();
        g.pose().translate(0.0F, 0.0F, 200.0F);
        this.drawHint(g);
        g.flush();
        g.pose().popPose();
    }

    private final class Body {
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

        void caption(String sym, String s) {
            TabletSkin.icon(this.g, sym, this.x + 6.0F, this.y + 6.0F, 11.7F, -2368549);
            TabletSkin.label(this.g, s, this.x + 16.0F, this.y + 5.7F, 9.2F, -2368549, this.wide - 16.0F);
            this.y += 18.0F;
        }

        void choice(String key, String[] names, int on, @Nullable String[] tips, boolean live, IntConsumer pick) {
            float tall = 26.0F;
            float each = (this.wide - 4.0F) / names.length;
            TabletSkin.round(this.g, this.x, this.y, this.wide, tall, 13.0F, -15066598);

            for (int i = 0; i < names.length; i++) {
                int n = i;
                float bx = this.x + 2.0F + i * each;
                boolean hover = AirDefenceConsoleScreen.this.ui
                        .hit(bx, this.y + 2.0F, each, tall - 4.0F, tips == null ? "" : tips[i], live ? () -> pick.accept(n) : null)
                    && live;
                float t = Anim.toward("kp.sw." + key + i, i == on ? 1.0F : 0.0F, 18.0F);
                if (t > 0.01F) {
                    TabletSkin.round(this.g, bx, this.y + 2.0F, each, tall - 4.0F, (tall - 4.0F) / 2.0F, TabletSkin.alpha(live ? -328966 : -7697782, t));
                }

                TabletSkin.text(
                    this.g,
                    names[i],
                    bx + each / 2.0F,
                    this.y + tall / 2.0F - 0.3F,
                    9.2F,
                    Anim.mix(!live ? -9671572 : (hover ? -328966 : -2368549), -16185079, t),
                    0.5F,
                    each - 6.0F,
                    t > 0.5F
                );
            }

            this.y += tall;
        }

        void flag(String sym, String s, String key, boolean on, @Nullable Runnable fn) {
            TabletSkin.icon(this.g, sym, this.x + 6.0F, this.y + 7.0F, 11.7F, fn == null ? -9671572 : -2368549);
            TabletSkin.label(this.g, s, this.x + 16.0F, this.y + 6.7F, 9.2F, fn == null ? -9671572 : -2368549, this.wide - 48.0F);
            AirDefenceConsoleScreen.this.ui.toggle(this.g, this.x + this.wide, this.y + 7.0F, key, on, fn);
            this.y += 14.0F;
        }

        void note(String s) {
            for (String part : AirDefenceConsoleScreen.wrap(s, 8.2F, this.wide)) {
                TabletSkin.label(this.g, part, this.x, this.y + 5.5F, 8.2F, -5526613, this.wide + 2.0F);
                this.y += 11.5F;
            }
        }

        void sep() {
            TabletSkin.rule(this.g, this.x, this.y, this.x + this.wide, -14013910);
            this.y++;
        }

        void head(String kind, String tag, boolean hot) {
            float tw = TabletSkin.measure(tag, 7.8F, true) + 13.0F;
            TabletSkin.spaced(this.g, kind.toUpperCase(Locale.ROOT), this.x, this.y + 7.0F, 7.8F, -5526613, 0.9F, true);
            TabletSkin.round(this.g, this.x + this.wide - tw, this.y, tw, 14.0F, 7.0F, hot ? -328966 : -14408668);
            TabletSkin.center(this.g, tag, this.x + this.wide - tw / 2.0F, this.y + 6.7F, 7.8F, hot ? -16185079 : -2368549, tw);
            this.y += 14.0F;
        }

        void name(String s) {
            TabletSkin.strong(this.g, s, this.x, this.y + 8.0F, 13.0F, -328966, this.wide);
            this.y += 16.0F;
        }

        void tiles(String[]... cells) {
            float gap = 5.0F;
            float tw = (this.wide - gap) / 2.0F;
            float th = 33.0F;
            int col = 0;

            for (String[] c : cells) {
                boolean whole = c.length > 2;
                if (whole && col == 1) {
                    col = 0;
                    this.y += th + gap;
                }

                float tx = this.x + col * (tw + gap);
                float cw = whole ? this.wide : tw;
                TabletSkin.round(this.g, tx, this.y, cw, th, 7.0F, -15461356);
                TabletSkin.label(this.g, c[0], tx + 8.0F, this.y + 10.5F, 7.8F, -5526613, cw - 14.0F);
                TabletSkin.strong(this.g, c[1], tx + 8.0F, this.y + 22.5F, 9.8F, -328966, cw - 14.0F);
                if (!whole && col != 1) {
                    col = 1;
                } else {
                    col = 0;
                    this.y += th + gap;
                }
            }

            if (col == 1) {
                this.y += th + gap;
            }

            this.y -= gap;
        }

        void step(String s, String value, @Nullable Runnable minus, @Nullable Runnable plus) {
            TabletSkin.label(this.g, s, this.x, this.y + 9.7F, 9.2F, -2368549, this.wide - 74.0F);
            AirDefenceConsoleScreen.this.ui.step(this.g, this.x, this.y + 10.0F, this.wide, value, minus, plus);
            this.y += 20.0F;
        }

        void one(String sym, String title, boolean on, @Nullable Runnable fn) {
            AirDefenceConsoleScreen.this.ghost(this.g, this.x, this.y, this.wide, 26.0F, sym, title, on, fn);
            this.y += 26.0F;
        }

        void two(String symA, String titleA, @Nullable Runnable a, String symB, String titleB, @Nullable Runnable b) {
            float half = (this.wide - 5.0F) / 2.0F;
            AirDefenceConsoleScreen.this.ghost(this.g, this.x, this.y, half, 26.0F, symA, titleA, false, a);
            AirDefenceConsoleScreen.this.ghost(this.g, this.x + half + 5.0F, this.y, half, 26.0F, symB, titleB, false, b);
            this.y += 26.0F;
        }
    }

    private record RuleCell(int row, int col, boolean each) {
    }

    private record Tab(@Nullable ConsoleWindows.Win win, String sym, String title, int badge) {
    }
}
