package com.irondrone.client;

import com.irondrone.IronDrone;
import com.irondrone.entity.ArmyTruckEntity;
import com.irondrone.entity.Markable;
import com.irondrone.entity.Marking;
import com.irondrone.entity.Markings;
import com.irondrone.entity.Su24mEntity;
import com.irondrone.item.MarkingKitItem;
import com.irondrone.network.MarkingsPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

public class MarkingScreen extends Screen {
    static final ResourceLocation FONT = IronDrone.id("markings");
    private static final ResourceLocation ICONS = IronDrone.id("textures/gui/marking_studio.png");
    private static final List<String> SYMBOLS = List.of(
        "down up left right undo redo check plus minus close help stamp text layers cube target spin focus grid frame sliders mirror copy trash expand auto mouse move none square circle triangle inverted diamond star shield flag download"
            .split(" ")
    );
    private static final String[] TABS = new String[]{
        "ABCDEFGHIJKLMNOPQRSTUVWXYZ",
        "БГДЖЗИЙЛПУФЦЧШЩЪЫЬЭЮЯ",
        "0123456789",
        "▲▼■●◆✚★⌃⌄→▬▮╱•‖︽⬢⬟◐◉⊕⊗▣✖≡⦀◢✦✳⌖⋈✠",
        Marking.PICTOGRAMS,
        Marking.EMBLEMS,
        Marking.FLAGS
    };
    private static final String[] GROUPS = new String[]{"latin", "cyrillic", "digits", "shapes", "pictures", "badges", "flags"};
    private static final int[] ORDER = new int[]{4, 3, 5, 6, 0, 1, 2};
    private static final int[] PAINT = new int[]{0, 1, 2, 4, 3, 7, 5, 6, 8, 9};
    private static final String[] FRAME_KEYS = new String[]{"none", "square", "circle", "triangle", "inverted", "diamond"};
    private static final String[] VIEWS = new String[]{"free", "left", "right", "front", "rear", "top"};
    private static final int CARD = 336;
    private static final int INNER = 292;
    private static final int PAD = 44;
    private static final int STEP = 69;
    private static final int GRID_H = 200;
    private static final int ROW = 60;
    private static final int PANEL = -15329770;
    private static final int BORDER = -13290187;
    private static final int DIM = -5921371;
    private static final float FIELD_SCALE = 1.8F;
    private final Map<Entity, MarkingSession> sessions = new LinkedHashMap<>();
    private final TabletControls controls = new TabletControls();
    private final int[] scroll = new int[TABS.length];
    private MarkingViewport camera = new MarkingViewport();
    private MarkingSession session;
    private MarkingScreen.Mode mode = MarkingScreen.Mode.SIGNS;
    private MarkingScreen.Popup popup = MarkingScreen.Popup.NONE;
    private MarkingScreen.Drag drag = MarkingScreen.Drag.NONE;
    private static int initialTab = 4;
    private int group = initialTab;
    private int vw;
    private int vh;
    private int panelX;
    private int panelY;
    private int panelH;
    private int gridY;
    private int listScroll;
    private int vehicleScroll;
    private float ui;
    private float smoothScroll;
    private float smoothList;
    private float resizeDistance;
    private float initialSize;
    private float resizeX;
    private float resizeY;
    private double pressX;
    private double pressY;
    private double lastX;
    private double lastY;
    private int dragButton;
    private boolean moved;
    private boolean twin;
    private boolean placing;
    private boolean adjusting;
    private boolean clean;
    private boolean photo;
    private boolean syncing;
    private boolean cancelled;
    private boolean sent;
    private boolean positiveTurn;
    private Marking tile;
    private EditBox field;
    private String message = "";
    private long noticeAt;
    private long transitionAt;
    private long popupAt;
    private long lastFrame;
    private List<Entity> neighbours = List.of();
    private int menuX;
    private int menuY;
    private int menuH;

    public MarkingScreen(Entity vehicle) {
        super(Component.translatable("screen.irondrone.markings.title"));
        this.session = new MarkingSession(vehicle);
        this.sessions.put(vehicle, this.session);
    }

    public static void showTab(int which) {
        initialTab = Math.floorMod(which, TABS.length);
    }

    private static String tr(String key, Object... args) {
        return Component.translatable("screen.irondrone.markings." + key, args).getString();
    }

    protected void init() {
        this.ui = Math.min(this.width / 1440.0F, this.height / 810.0F);
        this.vw = Math.round(this.width / this.ui);
        this.vh = Math.round(this.height / this.ui);
        this.panelX = this.vw - 44 - 336;
        this.field = new EditBox(this.font, 0, 0, 143, 10, Component.translatable("screen.irondrone.markings.text"));
        this.field.setBordered(false);
        this.field.setTextColor(-328966);
        this.field.setMaxLength(4);
        this.field.setFormatter((s, index) -> FormattedCharSequence.forward(s, Style.EMPTY.withFont(FONT)));
        this.field.setResponder(this::typed);
        this.addWidget(this.field);
        this.syncText();
        this.session.preview();
        this.transitionAt = Util.getMillis();
        this.layout();
    }

    private void layout() {
        this.panelH = switch (this.mode) {
            case SIGNS -> 550;
            case TEXT -> 540;
            case LAYERS -> 216 + Math.max(1, Math.min(6, this.session.signs.size())) * 60;
        };
        this.panelY = Math.round(this.vh * 0.53F - this.panelH * 0.5F);
        this.gridY = this.panelY + 128;
        this.field.visible = this.mode == MarkingScreen.Mode.TEXT && !this.clean && this.popup == MarkingScreen.Popup.NONE;
        this.field.active = this.field.visible;
        this.field.setPosition(Math.round((this.panelX + 34) / 1.8F), Math.round((this.gridY + 15) / 1.8F));
    }

    private void syncText() {
        String value = this.session.current().text();
        if (!value.equals(this.field.getValue())) {
            this.syncing = true;
            this.field.setValue(value);
            this.syncing = false;
        }
    }

    private void typed(String value) {
        if (!this.syncing) {
            String cleanText = Marking.clean(value);
            if (!this.session.current().text().equals(cleanText)) {
                this.session.edit(this.session.current().withText(cleanText), true);
            }

            this.syncText();
        }
    }

    private void blur() {
        this.setFocused(null);
        this.field.setFocused(false);
    }

    private void typeHere() {
        this.setFocused(this.field);
        this.field.setFocused(true);
        this.field.moveCursorToEnd(false);
        this.field.setHighlightPos(0);
    }

    private void notice(String s) {
        this.message = s;
        this.noticeAt = Util.getMillis();
    }

    private void popup(MarkingScreen.Popup next) {
        this.blur();
        this.popup = next;
        this.popupAt = Util.getMillis();
        if (next == MarkingScreen.Popup.VEHICLES) {
            this.neighbours = this.minecraft.level.getEntities(this.minecraft.player, this.minecraft.player.getBoundingBox().inflate(64.0), this::available);
            this.neighbours.sort(Comparator.comparingDouble(v -> v == this.session.vehicle ? -1.0 : v.distanceToSqr(this.minecraft.player)));
            this.vehicleScroll = 0;
        }

        this.layout();
    }

    private boolean available(Entity vehicle) {
        return !vehicle.isRemoved()
            && vehicle instanceof Markable m
            && m.takesMarkings()
            && this.minecraft.player != null
            && MarkingKitItem.inReach(this.minecraft.player, vehicle);
    }

    private void switchVehicle(Entity vehicle) {
        this.popup(MarkingScreen.Popup.NONE);
        if (this.available(vehicle) && vehicle != this.session.vehicle) {
            MarkingLayer.ghost(null, null);
            MarkingLayer.capture(null);
            this.session = this.sessions.computeIfAbsent(vehicle, MarkingSession::new);
            this.session.preview();
            this.camera = new MarkingViewport();
            this.stopPlacement();
            this.listScroll = 0;
            this.syncMode();
        }
    }

    private void stopPlacement() {
        this.placing = this.adjusting = false;
        MarkingLayer.ghost(null, null);
    }

    private void animate() {
        this.transitionAt = Util.getMillis();
        this.smoothScroll = this.scroll[this.group];
        this.smoothList = this.listScroll;
        this.layout();
    }

    private void syncMode() {
        String text = this.session.current().text();
        this.mode = MarkingScreen.Mode.TEXT;
        if (text.length() == 1) {
            for (int i = 3; i < TABS.length; i++) {
                int index = TABS[i].indexOf(text.charAt(0));
                if (index >= 0) {
                    this.mode = MarkingScreen.Mode.SIGNS;
                    this.group = i;
                    int y = index / 4 * 69;
                    this.scroll[i] = Mth.clamp(this.scroll[i], y - 138, y);
                    break;
                }
            }
        }

        this.syncText();
        this.animate();
    }

    private void mode(MarkingScreen.Mode next) {
        this.adjusting = false;
        this.blur();
        if (next == MarkingScreen.Mode.LAYERS) {
            this.stopPlacement();
            this.listScroll = 0;
        } else if (next == MarkingScreen.Mode.TEXT && this.mode != MarkingScreen.Mode.TEXT) {
            String text = this.session.current().text();
            if (text.chars().anyMatch(c -> Marking.nameKey((char)c) != null || "▲▼■●◆✚★⌃⌄→▬▮╱•‖︽⬢⬟◐◉⊕⊗▣✖≡⦀◢✦✳⌖⋈✠".indexOf(c) >= 0)) {
                this.session.brush = this.session.current().withText("").withSize(9.0F);
                this.session.selected = -1;
            }
        } else if (next == MarkingScreen.Mode.SIGNS && this.mode == MarkingScreen.Mode.TEXT) {
            this.session.brush = this.session.current().withText(TABS[this.group].substring(0, 1));
            this.session.selected = -1;
        }

        this.mode = next;
        this.syncText();
        this.animate();
        if (this.mode == MarkingScreen.Mode.TEXT) {
            this.typeHere();
        }
    }

    private void select(int index) {
        this.stopPlacement();
        this.session.brush = this.session.current();
        this.session.selected = index;
        if (index >= 0) {
            this.syncMode();
        } else {
            this.syncText();
        }
    }

    private void step(int direction) {
        if (this.session.canStep(direction)) {
            this.stopPlacement();
            this.session.step(direction);
            this.syncMode();
        }
    }

    private void erase(int i) {
        this.session.erase(i);
        this.adjusting = false;
        this.listScroll = Math.min(this.listScroll, this.maxLayers());
        this.syncText();
        this.layout();
    }

    private void mirror() {
        Marking m = this.session.current();
        MarkingViewport.Target target = this.camera.target(this.session.selected);
        if (m.mirrored() && target != null && target.twin()) {
            m = m.twin().withMirrored(true);
        }

        this.session.edit(m.withMirrored(!m.mirrored()), true);
    }

    private boolean canAdd(Marking m) {
        if (this.session.signs.size() >= 16) {
            this.notice(tr("full"));
            return false;
        } else if (!m.visible()) {
            this.notice(tr("enter_text"));
            if (this.mode == MarkingScreen.Mode.TEXT) {
                this.typeHere();
            }

            return false;
        } else {
            return true;
        }
    }

    private void beginPlacement() {
        if (this.canAdd(this.session.current())) {
            this.camera.spinning = false;
            this.select(-1);
            this.placing = true;
        }
    }

    private static Marking at(Marking sign, ModelSurfaces.Hit hit) {
        Vector3f p = hit.restPixels();
        Vector3f n = hit.face().normal;
        return sign.at(p.x, p.y, p.z, n.x, n.y, n.z);
    }

    private void apply(Marking m, double x, double y) {
        if (this.canAdd(m)) {
            ModelSurfaces.Hit hit = this.camera.pick(x, y);
            if (hit == null) {
                this.notice(tr("place_here"));
            } else {
                this.session.append(at(m, hit));
                this.finishPlacement();
            }
        }
    }

    private void finishPlacement() {
        this.stopPlacement();
        this.session.commit();
        this.syncMode();
        this.spray();
    }

    private void auto(ModelSurfaces.Side... sides) {
        this.popup(MarkingScreen.Popup.NONE);
        ModelSurfaces s = MarkingLayer.capturedSurfaces();
        Marking source = this.session.current();
        if (s != null && this.canAdd(source)) {
            int before = this.session.signs.size();

            for (ModelSurfaces.Side side : sides) {
                if (this.session.signs.size() >= 16) {
                    break;
                }

                if (side != ModelSurfaces.Side.RIGHT || !source.mirrored()) {
                    ModelSurfaces.Spot spot = s.spot(side);
                    if (spot != null) {
                        Vector3f p = spot.middle();
                        Vector3f n = spot.normal();
                        this.session
                            .append(
                                source.at(p.x, p.y, p.z, n.x, n.y, n.z)
                                    .withSize(Math.min(source.size(), spot.size()))
                                    .withMirrored(side == ModelSurfaces.Side.LEFT && source.mirrored())
                            );
                    }
                }
            }

            if (this.session.signs.size() == before) {
                this.notice(tr("auto.none"));
            } else {
                this.finishPlacement();
                this.notice(tr("placed", this.session.signs.size() - before));
            }
        }
    }

    public void layOutAll() {
        this.auto(ModelSurfaces.Side.values());
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        float dt = Mth.clamp((float)(now - this.lastFrame) / 1000.0F, 0.0F, 0.1F);
        this.lastFrame = now;
        float k = 1.0F - (float)Math.exp(-dt * 23.0F);
        this.smoothScroll = this.smoothScroll + (this.scroll[this.group] - this.smoothScroll) * k;
        this.smoothList = this.smoothList + (this.listScroll - this.smoothList) * k;
        int mx = (int)(mouseX / this.ui);
        int my = (int)(mouseY / this.ui);
        TabletSkin.px = 1.0F / (this.ui * (float)this.minecraft.getWindow().getGuiScale());
        this.controls.begin(mx, my);
        this.layout();
        g.pose().pushPose();
        g.pose().scale(this.ui, this.ui, 1.0F);
        this.camera.render(g, this.session.vehicle, partialTick, this.vw, this.vh, this.panelX, this.clean, this.photo, this.session.signs);
        if (this.photo) {
            this.photo = false;
            g.flush();
            Screenshot.grab(
                this.minecraft.gameDirectory, this.minecraft.getMainRenderTarget(), msg -> this.minecraft.execute(() -> this.notice(msg.getString()))
            );
        } else {
            this.updateGhost(mx, my);
            if (!this.clean) {
                this.context(g);
                this.header(g);
                this.library(g, partialTick);
            }

            this.viewTools(g);
            if (!this.clean && this.popup != MarkingScreen.Popup.NONE) {
                this.menu(g);
            }

            if (!this.clean && this.drag == MarkingScreen.Drag.NONE && !this.controls.dragging()) {
                this.tooltip(g);
            }

            if (this.drag == MarkingScreen.Drag.TILE && this.moved && !this.inStage(mx, my)) {
                stencilIcon(g, this.tile.text().charAt(this.tile.text().length() - 1), mx, my, 34.0F, -788529153);
            }

            float age = (float)(now - this.noticeAt) / 1000.0F;
            if (!this.message.isEmpty() && age < 2.5F) {
                float t = Math.min(Anim.out(age / 0.22F), Anim.out((2.5F - age) / 0.25F));
                float w = Math.min(535.0F, TabletSkin.measure(this.message, 14.0F, true) + 48.0F);
                TabletSkin.round(g, (this.vw - w) / 2.0F, 27.0F - 16.0F * (1.0F - t), w, 44.0F, 22.0F, TabletSkin.alpha(-328966, t));
                TabletSkin.center(g, this.message, this.vw / 2.0F, 49.0F - 16.0F * (1.0F - t), 14.0F, TabletSkin.alpha(-16185079, t), w - 25.0F);
            }
        }

        g.pose().popPose();
    }

    private static void symbol(GuiGraphics g, String key, float cx, float cy, float size, int color) {
        int index = SYMBOLS.indexOf(key);
        if (index >= 0) {
            TabletSkin.quad(g, ICONS, cx - size / 2.0F, cy - size / 2.0F, size, size, index % 8 / 8.0F, index / 8 / 8.0F, 0.125F, 0.125F, color);
        }
    }

    private static void sheet(GuiGraphics g, float x, float y, float w, float h, float r) {
        TabletSkin.shadow(g, x, y, w, h, r, 0.8F);
        TabletSkin.card(g, x, y, w, h, r, -15329770, -13290187);
    }

    private void tool(GuiGraphics g, float x, float y, float side, String sym, String tip, boolean on, Runnable fn) {
        float a = x - side / 2.0F;
        float b = y - side / 2.0F;
        boolean over = this.controls.hit(a, b, side, side, tip, fn);
        float lit = Anim.toward("sign.tool." + sym + Math.round(x) + "." + Math.round(y), over && fn != null ? 1.0F : 0.0F, 20.0F);
        TabletSkin.round(g, a, b, side, side, side * 0.3F, on ? -328966 : TabletSkin.alpha(-13224394, lit));
        symbol(g, sym, x, y, side * 0.51F * this.controls.bounce(a, b, side, side), fn == null ? -9671572 : (on ? -16185079 : -2171170));
    }

    private void button(GuiGraphics g, float x, float y, float w, String key, String title, boolean white, Runnable fn) {
        boolean over = this.controls.hit(x, y, w, 44.0F, "", fn);
        int ink = white ? -16185079 : -328966;
        float iw = key.isEmpty() ? 0.0F : 27.0F;
        float tw = Math.min(w - iw - 18.0F, TabletSkin.measure(title, 14.0F, true));
        TabletSkin.round(g, x, y, w, 44.0F, w < 145.0F ? 22.0F : 13.0F, white ? (over ? -2171170 : -328966) : (over ? -13290187 : -14474461));
        if (iw > 0.0F) {
            symbol(g, key, x + (w - tw - iw) / 2.0F + 10.0F, y + 22.0F, 19.0F * this.controls.bounce(x, y, w, 44.0F), ink);
        }

        TabletSkin.center(g, title, x + (w + iw) / 2.0F, y + 22.0F, 14.0F, ink, tw);
    }

    private String kind() {
        Entity e = this.session.vehicle;
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
        return tr(
            e instanceof Su24mEntity
                ? "aircraft"
                : (!id.equals("tigr") && !id.equals("hmmwv") ? (e instanceof ArmyTruckEntity ? "truck" : "vehicle") : "armored")
        );
    }

    private void header(GuiGraphics g) {
        TabletSkin.slanted(g, "IRON DRONE", 44.0F, 48.0F, 21.0F, -328966);
        float cy = this.vh * 0.14F + 28.0F;
        String name = this.session.vehicle.getDisplayName().getString();
        float w = Math.min(this.vw * 0.4F, TabletSkin.measure(name, 45.0F, true));
        this.controls.shield(44.0F, cy - 27.0F, w + 53.0F, 55.0F);
        boolean hover = this.controls.hit(44.0F, cy - 27.0F, w + 53.0F, 55.0F, tr("choose_vehicle"), () -> this.popup(MarkingScreen.Popup.VEHICLES));
        TabletSkin.strong(g, name, 44.0F, cy, 45.0F, -328966, w);
        TabletSkin.card(g, 44.0F + w + 17.0F, cy - 15.0F, 30.0F, 30.0F, 15.0F, hover ? -14474461 : -15527149, -12171706);
        symbol(g, "down", 44.0F + w + 32.0F, cy, 16.0F, -2171170);
        String kind = this.kind();
        float x = 44.0F + TabletSkin.measure(kind, 14.0F, false);
        TabletSkin.label(g, kind, 44.0F, cy + 46.0F, 14.0F, -5921371, 235.0F);
        TabletSkin.disc(g, x + 13.0F, cy + 46.0F, 1.7F, -5921371);
        int count = this.session.signs.size();
        String caption = tr(count == 1 ? "one" : (count >= 2 && count <= 4 ? "few" : "many"), count);
        boolean over = this.controls.hit(x + 20.0F, cy + 32.0F, 116.0F, 28.0F, tr("layers"), () -> this.mode(MarkingScreen.Mode.LAYERS));
        TabletSkin.label(g, caption, x + 26.0F, cy + 46.0F, 14.0F, over ? -328966 : -5921371, 106.0F);
        x = this.vw - 44;
        this.controls.shield(x - 290.0F, 24.0F, 290.0F, 50.0F);
        this.tool(g, x - 268.0F, 48.0F, 40.0F, "undo", tr("undo"), false, this.session.canStep(-1) ? () -> this.step(-1) : null);
        this.tool(g, x - 223.0F, 48.0F, 40.0F, "redo", tr("redo"), false, this.session.canStep(1) ? () -> this.step(1) : null);
        TabletSkin.line(g, x - 189.0F, 38.0F, x - 189.0F, 58.0F, 1.0F, -13290187);
        this.tool(g, x - 155.0F, 48.0F, 40.0F, "help", tr("help"), false, () -> this.popup(MarkingScreen.Popup.HELP));
        this.button(g, x - 116.0F, 26.0F, 116.0F, "check", tr("done"), true, () -> this.popup(MarkingScreen.Popup.DONE));
        if (this.placing) {
            float cx = this.vw / 2.0F;
            this.controls.shield(cx - 163.0F, 25.0F, 326.0F, 46.0F);
            sheet(g, cx - 163.0F, 25.0F, 326.0F, 46.0F, 23.0F);
            symbol(g, "target", cx - 135.0F, 48.0F, 19.0F, -328966);
            TabletSkin.label(g, tr("place_here"), cx - 113.0F, 48.0F, 14.0F, -328966, 157.0F);
            this.controls.hit(cx + 53.0F, 25.0F, 110.0F, 46.0F, "", this::stopPlacement);
            TabletSkin.right(g, tr("cancel") + "  Esc", cx + 144.0F, 48.0F, 13.0F, -5526613, 92.0F);
        }
    }

    private void viewTools(GuiGraphics g) {
        int x = 44;
        int y = this.vh - 80;
        if (!this.clean) {
            this.controls.shield(x, y, 432.0F, 44.0F);
            sheet(g, x, y, 192.0F, 44.0F, 14.0F);
            this.controls.hit(x, y, 192.0F, 44.0F, "", () -> this.popup(MarkingScreen.Popup.VIEWS));
            symbol(g, "cube", x + 24, y + 22, 20.0F, -2171170);
            TabletSkin.label(g, tr("view." + VIEWS[this.camera.view]), x + 44, y + 22, 14.0F, -2171170, 109.0F);
            symbol(g, "up", x + 170, y + 22, 15.0F, -2171170);
            x += 202;
            sheet(g, x, y, 126.0F, 44.0F, 14.0F);
            this.tool(g, x + 19, y + 22, 33.0F, "minus", tr("further"), false, () -> this.camera.zoom(-1.0));
            this.controls.hit(x + 37, y, 52.0F, 44.0F, tr("reset"), () -> this.camera.view(0));
            TabletSkin.center(g, Math.round(this.camera.zoomTo * 100.0F) + "%", x + 63, y + 22, 13.0F, -2171170, 50.0F);
            this.tool(g, x + 107, y + 22, 33.0F, "plus", tr("closer"), false, () -> this.camera.zoom(1.0));
            x += 136;
            sheet(g, x, y, 44.0F, 44.0F, 14.0F);
            this.tool(g, x + 22, y + 22, 43.0F, "spin", tr(this.camera.spinning ? "pause" : "spin"), this.camera.spinning, () -> {
                this.camera.spinning = !this.camera.spinning;
                this.camera.view = 0;
            });
            x += 54;
            int end = this.vw - 44;
            symbol(g, "mouse", end - 239, y + 22, 17.0F, -5921371);
            TabletSkin.label(g, tr("rotate"), end - 223, y + 22, 13.0F, -5921371, 59.0F);
            symbol(g, "move", end - 139, y + 22, 17.0F, -5921371);
            TabletSkin.label(g, tr("move"), end - 123, y + 22, 13.0F, -5921371, 125.0F);
        }

        this.controls.shield(x, y, 44.0F, 44.0F);
        sheet(g, x, y, 44.0F, 44.0F, 14.0F);
        this.tool(g, x + 22, y + 22, 42.0F, "focus", tr("hide"), false, this::toggleClean);
    }

    private void toggleClean() {
        this.stopPlacement();
        this.blur();
        this.clean = !this.clean;
        this.popup(MarkingScreen.Popup.NONE);
    }

    private void tooltip(GuiGraphics g) {
        if (!this.controls.hint.isEmpty()) {
            float w = Math.min(460.0F, TabletSkin.measure(this.controls.hint, 13.0F, false) + 24.0F);
            float x = Mth.clamp(this.controls.mx - w / 2.0F, 8.0F, this.vw - w - 8.0F);
            float y = this.controls.my < 52 ? this.controls.my + 23 : this.controls.my - 46;
            sheet(g, x, y, w, 31.0F, 10.0F);
            TabletSkin.label(g, this.controls.hint, x + 12.0F, y + 15.5F, 13.0F, -328966, w - 24.0F);
        }
    }

    private void library(GuiGraphics g, float partialTick) {
        int x = this.panelX + 22;
        int y = this.panelY + 22;
        this.controls.shield(this.panelX, this.panelY, 336.0F, this.panelH);
        sheet(g, this.panelX, this.panelY, 336.0F, this.panelH, 26.0F);
        TabletSkin.card(g, x, y, 292.0F, 49.0F, 16.0F, -15724528, -14145496);
        float tx = Anim.toward("markings.tabX", this.mode == MarkingScreen.Mode.SIGNS ? 5.0F : (this.mode == MarkingScreen.Mode.TEXT ? 112.0F : 219.0F), 23.0F);
        float tw = Anim.toward("markings.tabW", this.mode == MarkingScreen.Mode.LAYERS ? 68.0F : 104.0F, 23.0F);
        TabletSkin.round(g, x + tx, y + 5, tw, 39.0F, 12.0F, -13290187);

        for (MarkingScreen.Mode option : MarkingScreen.Mode.values()) {
            int left = x + 5 + option.ordinal() * 107;
            int w = option == MarkingScreen.Mode.LAYERS ? 68 : 104;

            String title = switch (option) {
                case SIGNS -> tr("signs");
                case TEXT -> tr("letters");
                case LAYERS -> Integer.toString(this.session.signs.size());
            };
            String sym = option == MarkingScreen.Mode.SIGNS ? "stamp" : (option == MarkingScreen.Mode.TEXT ? "text" : "layers");
            boolean over = this.controls.hit(left, y + 5, w, 39.0F, option == MarkingScreen.Mode.LAYERS ? tr("layers") : "", () -> this.mode(option));
            int ink = !over && this.mode != option ? -5921371 : -328966;
            float len = Math.min((float)(w - 30), TabletSkin.measure(title, 14.0F, true));
            symbol(g, sym, left + (w - len) / 2.0F - 4.0F, y + 24, 17.0F * this.controls.bounce(left, y + 5, w, 39.0F), ink);
            TabletSkin.center(g, title, left + (w + 24) / 2.0F, y + 24, 14.0F, ink, len);
        }

        if (this.mode == MarkingScreen.Mode.LAYERS) {
            this.layers(g, x);
        } else {
            Marking m = this.session.current();
            if (this.mode == MarkingScreen.Mode.SIGNS) {
                this.stencils(g, x, m);
            } else {
                TabletSkin.strong(g, tr("text"), x, this.gridY - 28, 17.0F, -328966, 210.0F);
                TabletSkin.right(g, m.text().length() + " / 4", x + 292, this.gridY - 28, 13.0F, -5921371, 60.0F);
                TabletSkin.card(g, x, this.gridY, 292.0F, 46.0F, 12.0F, -15987700, this.field.isFocused() ? -328966 : -13290187);
                this.controls.hit(x, this.gridY, 292.0F, 46.0F, "", this::typeHere);
                if (m.text().isEmpty() && !this.field.isFocused()) {
                    TabletSkin.label(g, tr("placeholder"), x + 13, this.gridY + 23, 15.0F, -5921371, 248.0F);
                }

                if (this.field.visible) {
                    g.pose().pushPose();
                    g.pose().scale(1.8F, 1.8F, 1.0F);
                    this.field.render(g, (int)(this.controls.mx / 1.8F), (int)(this.controls.my / 1.8F), partialTick);
                    g.pose().popPose();
                }

                TabletSkin.round(g, x, this.gridY + 60, 292.0F, 94.0F, 14.0F, paper(m));
                this.picture(g, m, x + 146.0F, this.gridY + 107, 258.0F, 72.0F);
                TabletSkin.label(g, tr("input_hint"), x, this.gridY + 177, 13.0F, -5921371, 292.0F);
            }

            int bottom = this.panelY + this.panelH;
            TabletSkin.rule(g, x, bottom - 203, x + 292, -13290187);
            TabletSkin.strong(g, tr("paint"), x, bottom - 174, 14.0F, -328966, 160.0F);
            boolean over = this.controls.hit(x + 292 - 98, bottom - 190, 98.0F, 32.0F, "", () -> this.popup(MarkingScreen.Popup.FRAME));
            symbol(g, m.frame() == 0 ? "frame" : FRAME_KEYS[m.frame()], x + 292 - 83, bottom - 174, 17.0F, -2171170);
            TabletSkin.center(g, tr("frame"), x + 292 - 44, bottom - 174, 13.0F, over ? -328966 : -5526613, 51.0F);
            symbol(g, "down", x + 292 - 8, bottom - 174, 15.0F, -2171170);

            for (int i = 0; i < PAINT.length; i++) {
                int index = PAINT[i];
                int color = Marking.COLORS[index];
                float cx = x + 12 + i * 268.0F / 9.0F;
                float cy = bottom - 132;
                boolean hover = this.controls.hit(cx - 14.0F, cy - 14.0F, 28.0F, 28.0F, tr("colour." + index), () -> {
                    this.session.edit(this.session.current().withColor(color), true);
                    if (m.frame() == 0 && m.text().chars().anyMatch(c -> Marking.COLOURED.indexOf(c) >= 0)) {
                        this.notice(tr("color_hint"));
                    }
                });
                float lit = Anim.toward("markings.color" + i, m.color() == color ? 1.0F : (hover ? 0.42F : 0.0F), 22.0F);
                TabletSkin.ring(g, cx, cy, 15.0F, 1.5F, TabletSkin.alpha(-328966, lit));
                TabletSkin.disc(g, cx, cy, 12.0F, -11184811);
                TabletSkin.disc(g, cx, cy, 11.3F, 0xFF000000 | color);
            }

            int cy = bottom - 93;
            this.controls.hit(x, cy - 16, 292.0F, 32.0F, "", this::mirror);
            symbol(g, "mirror", x + 9, cy, 17.0F, -2171170);
            TabletSkin.label(g, tr("both"), x + 27, cy, 14.0F, -2171170, 217.0F);
            float t = Anim.toward("markings.both", m.mirrored() ? 1.0F : 0.0F, 22.0F);
            TabletSkin.round(g, x + 292 - 36, cy - 10.5F, 36.0F, 21.0F, 11.0F, Anim.mix(-12434878, -328966, t));
            TabletSkin.disc(g, x + 292 - 25.5F + t * 15.0F, cy, 7.5F, Anim.mix(-2171170, -15329770, t));
            this.button(
                g,
                x,
                bottom - 66,
                239.0F,
                this.placing ? "close" : "plus",
                tr(this.placing ? "cancel" : (this.session.selected < 0 ? "apply" : "add")),
                true,
                this.placing ? this::stopPlacement : this::beginPlacement
            );
            TabletSkin.card(g, x + 292 - 45, bottom - 66, 45.0F, 44.0F, 13.0F, -15329770, -12500671);
            this.tool(g, x + 292 - 22.5F, bottom - 44, 42.0F, "auto", tr("sec.auto"), false, () -> this.popup(MarkingScreen.Popup.AUTO));
        }
    }

    private void clip(GuiGraphics g, int x, int y, int w, int h) {
        this.controls.clip(x, y, w, h);
        g.flush();
        g.enableScissor(Math.round(x * this.ui), Math.round(y * this.ui), Math.round((x + w) * this.ui), Math.round((y + h) * this.ui));
    }

    private void unclip(GuiGraphics g) {
        this.controls.unclip();
        g.flush();
        g.disableScissor();
    }

    private static void scrollbar(GuiGraphics g, int x, int y, int height, float current, int max) {
        if (max != 0) {
            float thumb = (float)height * height / (height + max);
            TabletSkin.round(g, x, y, 3.0F, height, 2.0F, -14540254);
            TabletSkin.round(g, x, y + (height - thumb) * Mth.clamp(current / max, 0.0F, 1.0F), 3.0F, thumb, 2.0F, -9671572);
        }
    }

    private int maxScroll() {
        return Math.max(0, (TABS[this.group].length() + 3) / 4 - 3) * 69;
    }

    private void stencils(GuiGraphics g, int x, Marking m) {
        String name = tr("tab." + GROUPS[this.group]);
        String list = TABS[this.group];
        boolean hover = this.controls.hit(x, this.gridY - 49, 292.0F, 40.0F, "", () -> this.popup(MarkingScreen.Popup.GROUPS));
        TabletSkin.strong(g, name, x, this.gridY - 28, 17.0F, hover ? -328966 : -2171170, 227.0F);
        symbol(g, "down", x + Math.min(227.0F, TabletSkin.measure(name, 17.0F, true)) + 17.0F, this.gridY - 28, 17.0F, -2171170);
        TabletSkin.right(g, Integer.toString(list.length()), x + 292, this.gridY - 28, 13.0F, -5921371, 41.0F);
        float elapsed = (float)(Util.getMillis() - this.transitionAt) / 1000.0F;
        this.clip(g, x - 1, this.gridY, 293, 200);

        for (int i = 0; i < list.length(); i++) {
            int left = x + i % 4 * 72;
            float top = this.gridY + i / 4 * 69 - this.smoothScroll;
            if (!(top + 62.0F < this.gridY) && !(top >= this.gridY + 200)) {
                char c = list.charAt(i);
                boolean on = m.text().indexOf(c) >= 0;
                boolean colored = Marking.COLOURED.indexOf(c) >= 0;
                String key = Marking.nameKey(c);
                String tip = (key == null ? "" : Component.translatable(key).getString() + "  ·  ") + tr("shift");
                boolean over = this.controls.hit(left, top, 65.0F, 62.0F, tip, () -> this.startTile(c));
                float lit = Anim.toward("markings.glyph" + i, over ? 1.0F : 0.0F, 20.0F);
                float show = Anim.out((elapsed - i % 12 * 0.012F) / 0.25F);
                float shift = (1.0F - show) * 7.0F - lit;
                int fill = on ? (colored ? -13290187 : -328966) : Anim.mix(-14671840, -13421773, lit);
                TabletSkin.card(
                    g,
                    left,
                    top + shift,
                    65.0F,
                    62.0F,
                    14.0F,
                    TabletSkin.alpha(fill, show),
                    TabletSkin.alpha(on ? -328966 : Anim.mix(-14079703, -9671572, lit), show)
                );
                if (on && colored) {
                    TabletSkin.round(g, left + 2, top + shift + 2.0F, 61.0F, 58.0F, 12.0F, TabletSkin.alpha(fill, show));
                }

                stencilIcon(
                    g,
                    c,
                    left + 32.5F,
                    top + shift + 31.0F,
                    36.0F * (1.0F + lit * 0.09F) * this.controls.bounce(left, top, 65.0F, 62.0F),
                    TabletSkin.alpha(on && !colored ? -16185079 : -328966, show)
                );
            }
        }

        this.unclip(g);
        scrollbar(g, x + 292 - 3, this.gridY, 200, this.smoothScroll, this.maxScroll());
    }

    private int maxLayers() {
        return Math.max(0, this.session.signs.size() - 6) * 60;
    }

    private void layers(GuiGraphics g, int x) {
        int count = this.session.signs.size();
        int rows = Math.max(1, Math.min(6, count));
        TabletSkin.strong(g, tr("layers") + "  ·  " + count + " / 16", x, this.gridY - 27, 17.0F, -328966, 230.0F);
        this.tool(g, x + 292 - 16, this.gridY - 27, 32.0F, "trash", tr("clear"), false, count > 0 ? () -> this.popup(MarkingScreen.Popup.CLEAR) : null);
        if (count == 0) {
            TabletSkin.center(g, tr("empty_title"), x + 146.0F, this.gridY + 28, 15.0F, -5526613, 292.0F);
        }

        this.clip(g, x, this.gridY, 292, rows * 60);

        for (int i = count - 1; i >= 0; i--) {
            int index = i;
            int y = this.gridY + (count - 1 - i) * 60 - Math.round(this.smoothList);
            if (y + 60 > this.gridY && y < this.gridY + rows * 60) {
                Marking m = this.session.signs.get(index);
                Runnable focus = () -> {
                    this.select(index);
                    this.camera.focus(m);
                };
                boolean over = this.controls.hit(x, y, 285.0F, 55.0F, "", focus);
                TabletSkin.card(g, x, y, 285.0F, 55.0F, 13.0F, over ? -13290187 : -14474461, i == this.session.selected ? -9671572 : -14474461);
                TabletSkin.round(g, x + 8, y + 8, 39.0F, 39.0F, 7.0F, paper(m));
                this.picture(g, m, x + 27, y + 27, 33.0F, 33.0F);
                TabletSkin.strong(g, signName(m), x + 56, y + 18, 13.5F, -328966, 154.0F);
                TabletSkin.label(g, tr("place." + place(m)) + " · " + metres(m), x + 56, y + 36, 12.0F, -5921371, 155.0F);
                this.tool(g, x + 232, y + 27, 30.0F, "focus", tr("locate"), false, focus);
                this.tool(g, x + 265, y + 27, 30.0F, "close", tr("remove"), false, () -> this.erase(index));
            }
        }

        this.unclip(g);
        scrollbar(g, x + 292 - 3, this.gridY, rows * 60, this.smoothList, this.maxLayers());
        this.button(g, x, this.panelY + this.panelH - 66, 292.0F, "plus", tr("brush"), true, () -> {
            this.select(-1);
            this.syncMode();
        });
    }

    private static String metres(Marking sign) {
        return tr("metres", String.format(Locale.ROOT, "%.2f", sign.size() / 16.0F));
    }

    private static String signName(Marking sign) {
        if (sign.text().isEmpty()) {
            return tr("shape." + FRAME_KEYS[sign.frame()]);
        } else {
            String name = Marking.nameKey(sign.text().charAt(0));
            if (name != null && sign.text().length() == 1) {
                return Component.translatable(name).getString();
            } else {
                for (int i = 0; i < sign.text().length(); i++) {
                    char c = sign.text().charAt(i);
                    if (Marking.nameKey(c) != null || "▲▼■●◆✚★⌃⌄→▬▮╱•‖︽⬢⬟◐◉⊕⊗▣✖≡⦀◢✦✳⌖⋈✠".indexOf(c) >= 0) {
                        return tr(sign.text().length() == 1 ? "symbol" : "combination");
                    }
                }

                return sign.text();
            }
        }
    }

    private static int paper(Marking sign) {
        return sign.color() == Marking.COLORS[1] ? -6645094 : -14277082;
    }

    private void picture(GuiGraphics g, Marking sign, float cx, float cy, float w, float h) {
        if (sign.visible()) {
            MarkingTextures.Picture p = MarkingTextures.picture(sign.text(), sign.frame(), sign.color());
            float a = sign.rot() * (float) (Math.PI / 180.0);
            float cos = Math.abs(Mth.cos(a));
            float sin = Math.abs(Mth.sin(a));
            float scale = Math.min(w / (cos * p.width() + sin * p.height()), h / (sin * p.width() + cos * p.height()));
            g.flush();
            g.pose().pushPose();
            g.pose().translate(cx, cy, 0.0F);
            g.pose().mulPose(Axis.ZP.rotationDegrees(sign.rot()));
            g.pose().scale(scale, scale, 1.0F);
            g.pose().translate(-p.width() / 2.0F, -p.height() / 2.0F, 0.0F);
            RenderSystem.enableBlend();
            g.blit(p.texture(), 0, 0, 0.0F, 0.0F, p.width(), p.height(), p.width(), p.height());
            g.pose().popPose();
        }
    }

    private static void stencilIcon(GuiGraphics g, char c, float cx, float cy, float size, int argb) {
        int index = Marking.COLOURED.indexOf(c);
        boolean coloured = index >= 0;
        if (!coloured) {
            index = Marking.GLYPHS.indexOf(c);
        }

        if (index >= 0) {
            int cell = coloured ? 48 : 32;
            int[] sizes = MarkingTextures.sheetSizes();
            float w = sizes[coloured ? 2 : 0];
            float h = sizes[coloured ? 3 : 1];
            int pad = coloured ? 0 : 2;
            float u = index % 16 * cell + pad;
            float v = index / 16 * cell + pad;
            TabletSkin.quad(
                g,
                coloured ? MarkingTextures.EMBLEMS : MarkingTextures.GLYPHS,
                cx - size / 2.0F,
                cy - size / 2.0F,
                size,
                size,
                u / w,
                v / h,
                (cell - 2 * pad) / w,
                (cell - 2 * pad) / h,
                argb
            );
        }
    }

    private static String place(Marking sign) {
        if (sign.ny() > 0.7F) {
            return "top";
        } else if (sign.ny() < -0.7F) {
            return "bottom";
        } else if (Math.abs(sign.nx()) >= Math.abs(sign.nz())) {
            return sign.mirrored() ? "sides" : (sign.nx() < 0.0F ? "left" : "right");
        } else {
            return sign.nz() < 0.0F ? "front" : "rear";
        }
    }

    private void context(GuiGraphics g) {
        MarkingViewport.Target t = this.camera.target(this.session.selected);
        if (t != null && !this.placing && !this.camera.spinning && this.drag != MarkingScreen.Drag.VIEW && this.drag != MarkingScreen.Drag.TILE) {
            float x = t.x() - t.rx();
            float y = t.y() - t.ry();
            float x1 = t.x() + t.rx();
            float y1 = t.y() + t.ry();
            int edge = -1761607681;
            TabletSkin.line(g, x, y, x1, y, 1.0F, edge);
            TabletSkin.line(g, x1, y, x1, y1, 1.0F, edge);
            TabletSkin.line(g, x1, y1, x, y1, 1.0F, edge);
            TabletSkin.line(g, x, y1, x, y, 1.0F, edge);
            TabletSkin.round(g, x - 3.5F, y - 3.5F, 7.0F, 7.0F, 2.0F, -328966);
            TabletSkin.round(g, x1 - 3.5F, y - 3.5F, 7.0F, 7.0F, 2.0F, -328966);
            TabletSkin.round(g, x - 3.5F, y1 - 3.5F, 7.0F, 7.0F, 2.0F, -328966);
            this.tool(g, x1, y1, 25.0F, "expand", tr("stretch"), true, () -> {
                this.drag = MarkingScreen.Drag.RESIZE;
                this.resizeX = t.x();
                this.resizeY = t.y();
                this.resizeDistance = Math.max(1.0F, (float)Math.hypot(this.pressX - this.resizeX, this.pressY - this.resizeY));
                this.initialSize = this.session.current().size();
            });
            int cx = Mth.clamp(Math.round(t.x()), 110, this.panelX - 108);
            int top = Mth.clamp(Math.round(y1 + 24.0F < this.vh - 74 ? y1 + 24.0F : y - 69.0F), 82, this.vh - 90);
            this.controls.shield(cx - 88, top, 176.0F, 49.0F);
            sheet(g, cx - 88, top, 176.0F, 49.0F, 17.0F);
            this.tool(g, cx - 64, top + 24, 37.0F, "sliders", tr("adjust"), this.adjusting, () -> {
                this.adjusting = !this.adjusting;
                this.popupAt = Util.getMillis();
            });
            this.tool(
                g,
                cx - 25,
                top + 24,
                37.0F,
                "mirror",
                tr(this.session.current().mirrored() ? "single" : "both"),
                this.session.current().mirrored(),
                this::mirror
            );
            this.tool(g, cx + 14, top + 24, 37.0F, "copy", tr("copy"), false, this::beginPlacement);
            TabletSkin.line(g, cx + 39, top + 14, cx + 39, top + 34, 1.0F, -13290187);
            this.tool(g, cx + 64, top + 24, 37.0F, "trash", tr("remove"), false, () -> this.erase(this.session.selected));
            if (this.adjusting) {
                int ax = Mth.clamp(cx + (cx > this.panelX / 2 ? -406 : 144), 15, this.panelX - 277);
                int ay = Mth.clamp(Math.round(t.y() - 108.0F), 84, this.vh - 229);
                this.adjustments(g, ax, ay);
            }
        }
    }

    private void adjustments(GuiGraphics g, int x, int y) {
        Marking m = this.session.current();
        y += Math.round(7.0F * (1.0F - Anim.out((float)(Util.getMillis() - this.popupAt) / 200.0F)));
        this.controls.shield(x, y, 262.0F, 211.0F);
        sheet(g, x, y, 262.0F, 211.0F, 22.0F);
        TabletSkin.strong(g, tr("size"), x + 18, y + 27, 14.0F, -328966, 126.0F);
        TabletSkin.right(g, metres(m), x + 244, y + 27, 13.0F, -2171170, 94.0F);
        this.controls
            .slider(
                g, x + 22, y + 53, 218.0F, sizeTo01(m.size()), v -> this.session.edit(this.session.current().withSize(sizeOf(v)), false), this.session::commit
            );
        float degrees = this.positiveTurn && m.rot() == -180.0F ? 180.0F : m.rot();
        TabletSkin.strong(g, tr("turn"), x + 18, y + 86, 14.0F, -328966, 130.0F);
        TabletSkin.right(g, Math.round(degrees) + "°", x + 244, y + 86, 13.0F, -2171170, 92.0F);
        this.controls.slider(g, x + 22, y + 112, 218.0F, rotTo01(degrees), v -> {
            float rot = rotOf(v);
            this.positiveTurn = rot == 180.0F;
            this.session.edit(this.session.current().withRot(rot), false);
        }, this.session::commit);
        TabletSkin.strong(g, tr("frame"), x + 18, y + 139, 14.0F, -328966, 218.0F);
        this.frames(g, x + 18, y + 173, 226);
    }

    private void frames(GuiGraphics g, int x, int y, int w) {
        float step = w / 6.0F;

        for (int i = 0; i < 6; i++) {
            int f = i;
            float cx = x + step * (i + 0.5F);
            TabletSkin.round(g, cx - 17.0F, y - 17, 34.0F, 34.0F, 9.0F, -14474461);
            this.tool(g, cx, y, 34.0F, FRAME_KEYS[i], tr("shape." + FRAME_KEYS[i]), this.session.current().frame() == i, () -> {
                this.session.edit(this.session.current().withFrame(f), true);
                this.popup(MarkingScreen.Popup.NONE);
            });
        }
    }

    private static float sizeOf(double v) {
        return (float)Math.round(Mth.lerp(v, 3.0, 64.0) * 2.0) / 2.0F;
    }

    private static double sizeTo01(float size) {
        return (size - 3.0F) / 61.0F;
    }

    private static float rotOf(double v) {
        return (float)Math.round((v * 360.0 - 180.0) / 5.0) * 5.0F;
    }

    private static double rotTo01(float rot) {
        return (rot + 180.0F) / 360.0;
    }

    private void option(GuiGraphics g, int x, int y, int w, String sym, String title, boolean on, Runnable fn) {
        boolean over = this.controls.hit(x, y, w, 40.0F, "", fn);
        if (over || on) {
            TabletSkin.round(g, x, y, w, 40.0F, 12.0F, over ? -13290187 : -14474461);
        }

        symbol(g, sym, x + 22, y + 20, 19.0F, -2171170);
        TabletSkin.label(g, title, x + 45, y + 20, 14.0F, -328966, w - 80);
        if (on) {
            symbol(g, "check", x + w - 23, y + 20, 18.0F, -328966);
        }
    }

    private void menu(GuiGraphics g) {
        this.controls.shield(0.0F, 0.0F, this.vw, this.vh);
        this.controls.hit(0.0F, 0.0F, this.vw, this.vh, "", () -> this.popup(MarkingScreen.Popup.NONE));
        int lift = Math.round(8.0F * (1.0F - Anim.out((float)(Util.getMillis() - this.popupAt) / 210.0F)));
        int x = this.panelX + 12;
        int y = this.panelY + 126 + lift;
        int w = 312;
        switch (this.popup) {
            case VEHICLES:
                this.menuX = 44;
                this.menuY = Math.round(this.vh * 0.14F) + 106 + lift;
                this.menuH = Math.min(8, this.neighbours.size()) * 40;
                this.menuSheet(g, this.menuX, this.menuY, 326, this.menuH + 14);

                for (int i = 0; i < this.menuH / 40; i++) {
                    Entity e = this.neighbours.get(this.vehicleScroll + i);
                    String name = e.getDisplayName().getString() + "  ·  " + tr("metres", Math.round(e.distanceTo(this.minecraft.player)));
                    this.option(g, this.menuX + 7, this.menuY + 7 + i * 40, 306, "cube", name, e == this.session.vehicle, () -> this.switchVehicle(e));
                }

                scrollbar(g, this.menuX + 317, this.menuY + 7, this.menuH, this.vehicleScroll * 40, Math.max(0, this.neighbours.size() - 8) * 40);
                break;
            case VIEWS:
                int var14 = 44;
                y = this.vh - 345 + lift;
                int var18 = 232;
                this.menuSheet(g, var14, y, var18, VIEWS.length * 40 + 14);

                for (int i = 0; i < VIEWS.length; i++) {
                    int index = i;
                    this.option(g, var14 + 7, y + 7 + i * 40, var18 - 14, "cube", tr("view." + VIEWS[i]), this.camera.view == i, () -> {
                        this.camera.view(index);
                        this.popup(MarkingScreen.Popup.NONE);
                    });
                }
                break;
            case GROUPS:
                String[] icons = new String[]{"text", "text", "text", "star", "stamp", "shield", "flag"};
                this.menuSheet(g, x, y, w, 14 + ORDER.length * 40);

                for (int i = 0; i < ORDER.length; i++) {
                    int index = ORDER[i];
                    this.option(g, x + 7, y + 7 + 40 * i, w - 14, icons[index], tr("tab." + GROUPS[index]), index == this.group, () -> {
                        this.group = index;
                        this.popup(MarkingScreen.Popup.NONE);
                        this.animate();
                    });
                }
                break;
            case FRAME:
                y = this.panelY + this.panelH - 282 + lift;
                this.menuSheet(g, x, y, w, 86);
                TabletSkin.label(g, tr("shape." + FRAME_KEYS[this.session.current().frame()]), x + 20, y + 21, 13.0F, -5921371, w - 40);
                this.frames(g, x + 12, y + 55, w - 24);
                break;
            case AUTO:
                boolean both = this.session.current().mirrored();
                int h = (both ? 5 : 6) * 40 + 46;
                y = this.panelY + this.panelH - h - 77 + lift;
                this.menuSheet(g, x, y, w, h);
                TabletSkin.label(g, tr("sec.auto"), x + 20, y + 19, 13.0F, -5921371, w - 40);
                String[] names = new String[]{both ? "both" : "auto.left", "auto.right", "auto.front", "auto.rear", "auto.top"};
                int row = y + 39;

                for (ModelSurfaces.Side side : ModelSurfaces.Side.values()) {
                    if (!both || side != ModelSurfaces.Side.RIGHT) {
                        this.option(g, x + 7, row, w - 14, "cube", tr(names[side.ordinal()]), false, () -> this.auto(side));
                        row += 40;
                    }
                }

                this.option(g, x + 7, row, w - 14, "layers", tr("auto.all"), false, this::layOutAll);
                break;
            default:
                this.dialog(g, lift);
        }
    }

    private void menuSheet(GuiGraphics g, int x, int y, int w, int h) {
        this.controls.shield(x, y, w, h);
        sheet(g, x, y, w, h, 17.0F);
    }

    private void dialog(GuiGraphics g, int lift) {
        g.fill(0, 0, this.vw + 1, this.vh + 1, -1828716544);
        int h = this.popup == MarkingScreen.Popup.HELP ? 424 : (this.popup == MarkingScreen.Popup.DONE ? 226 : 152);
        int x = (this.vw - 444) / 2;
        int y = (this.vh - h) / 2 + lift;
        this.menuSheet(g, x, y, 444, h);
        TabletSkin.strong(
            g,
            tr(this.popup == MarkingScreen.Popup.HELP ? "help" : (this.popup == MarkingScreen.Popup.DONE ? "finish" : "clear_all")),
            x + 26,
            y + 40,
            23.0F,
            -328966,
            352.0F
        );
        this.tool(g, x + 407, y + 40, 34.0F, "close", tr("cancel"), false, () -> this.popup(MarkingScreen.Popup.NONE));
        if (this.popup == MarkingScreen.Popup.HELP) {
            String[] keys = new String[]{"rotate", "pan", "zoom", "drag_tile", "stretch", "append", "delete", "help.hide", "help.undo", "help.redo"};
            String[] shortcuts = new String[]{
                tr("lmb"), tr("rmb"), tr("wheel"), tr("drag"), tr("corner"), "Shift + " + tr("lmb"), "Del", "H", "Ctrl + Z", "Ctrl + Y"
            };

            for (int i = 0; i < keys.length; i++) {
                int cy = y + 84 + i * 28;
                TabletSkin.label(g, tr(keys[i]), x + 26, cy, 14.0F, -2171170, 237.0F);
                TabletSkin.right(g, shortcuts[i], x + 418, cy, 14.0F, -328966, 147.0F);
            }

            this.button(g, x + 26, y + h - 64, 392.0F, "check", tr("done"), true, () -> this.popup(MarkingScreen.Popup.NONE));
        } else if (this.popup == MarkingScreen.Popup.CLEAR) {
            this.button(g, x + 26, y + 82, 189.0F, "", tr("cancel"), false, () -> this.popup(MarkingScreen.Popup.NONE));
            this.button(g, x + 229, y + 82, 189.0F, "trash", tr("clear"), true, () -> {
                this.session.signs.clear();
                this.session.selected = -1;
                this.listScroll = 0;
                this.stopPlacement();
                this.session.commit();
                this.popup(MarkingScreen.Popup.NONE);
            });
        } else {
            TabletSkin.label(g, tr("finish_hint"), x + 26, y + 75, 14.0F, -5526613, 392.0F);
            this.button(g, x + 26, y + 100, 392.0F, "download", tr("export"), false, () -> {
                this.stopPlacement();
                this.photo = true;
                this.popup(MarkingScreen.Popup.NONE);
            });
            this.button(g, x + 26, y + 158, 189.0F, "", tr("discard"), false, () -> {
                this.cancelled = true;
                this.onClose();
            });
            this.button(g, x + 229, y + 158, 189.0F, "check", tr("save"), true, this::onClose);
        }
    }

    private boolean inStage(double mx, double my) {
        return mx >= 0.0 && mx < this.vw && my >= 0.0 && my < this.vh && this.popup == MarkingScreen.Popup.NONE && !this.controls.shielded(mx, my);
    }

    private void updateGhost(int mx, int my) {
        Marking stamp = this.drag == MarkingScreen.Drag.TILE && this.moved
            ? this.tile
            : (this.placing && this.drag == MarkingScreen.Drag.NONE ? this.session.current() : null);
        if (!this.clean && stamp != null && stamp.visible() && this.session.signs.size() < 16 && this.inStage(mx, my)) {
            ModelSurfaces.Hit hit = this.camera.pick(mx, my);
            if (hit != null) {
                MarkingLayer.ghost(this.session.vehicle, at(stamp, hit));
                return;
            }
        }

        MarkingLayer.ghost(null, null);
    }

    private void startTile(char c) {
        String text = hasShiftDown() ? this.session.current().text() + c : Character.toString(c);
        this.tile = this.session.current().withText(text);
        this.drag = MarkingScreen.Drag.TILE;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double mx = mouseX / this.ui;
        double my = mouseY / this.ui;
        if (this.drag == MarkingScreen.Drag.NONE && !this.controls.dragging()) {
            this.pressX = this.lastX = mx;
            this.pressY = this.lastY = my;
            this.dragButton = button;
            this.moved = false;
            if (this.field.visible && super.mouseClicked(mx / 1.8F, my / 1.8F, button)) {
                return true;
            } else {
                this.blur();
                if (button == 1 && this.popup != MarkingScreen.Popup.NONE) {
                    this.popup(MarkingScreen.Popup.NONE);
                    return true;
                } else if (this.controls.click(mx, my, button)) {
                    return true;
                } else if (!this.inStage(mx, my)) {
                    return true;
                } else {
                    this.camera.spinning = false;
                    if (button == 1) {
                        this.drag = MarkingScreen.Drag.PAN;
                    } else if (button == 0) {
                        MarkingViewport.Target t = this.camera.under(mx, my);
                        if (!this.clean && !this.placing && t != null) {
                            this.select(t.index());
                            this.twin = t.twin();
                            this.drag = MarkingScreen.Drag.SIGN;
                        } else {
                            this.drag = MarkingScreen.Drag.VIEW;
                        }
                    }

                    return true;
                }
            }
        } else {
            return true;
        }
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        double mx = mouseX / this.ui;
        double my = mouseY / this.ui;
        if (button != this.dragButton) {
            return false;
        } else if (this.controls.dragged(mx)) {
            return true;
        } else if (this.drag == MarkingScreen.Drag.NONE) {
            return super.mouseDragged(mx / 1.8F, my / 1.8F, button, dx / this.ui / 1.8F, dy / this.ui / 1.8F);
        } else {
            if (Math.hypot(mx - this.pressX, my - this.pressY) > 4.0) {
                this.moved = true;
            }

            if (!this.moved) {
                return true;
            } else {
                switch (this.drag) {
                    case VIEW:
                    case PAN:
                        this.camera.move((float)(mx - this.lastX), (float)(my - this.lastY), this.drag == MarkingScreen.Drag.PAN);
                        break;
                    case SIGN:
                        if (this.inStage(mx, my)) {
                            ModelSurfaces.Hit hit = this.camera.pick(mx, my);
                            if (hit != null) {
                                Marking sign = at(this.session.current(), hit);
                                if (this.twin) {
                                    sign = sign.twin().withRot(sign.rot()).withMirrored(true);
                                }

                                this.session.edit(sign, false);
                            }
                        }
                        break;
                    case RESIZE:
                        float value = this.initialSize * (float)Math.hypot(mx - this.resizeX, my - this.resizeY) / this.resizeDistance;
                        this.session.edit(this.session.current().withSize(Math.round(value * 2.0F) / 2.0F), false);
                }

                this.lastX = mx;
                this.lastY = my;
                return true;
            }
        }
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button != this.dragButton) {
            return false;
        } else if (this.controls.release()) {
            return true;
        } else {
            double mx = mouseX / this.ui;
            double my = mouseY / this.ui;
            MarkingScreen.Drag was = this.drag;
            this.drag = MarkingScreen.Drag.NONE;
            switch (was) {
                case NONE:
                    return super.mouseReleased(mx / 1.8F, my / 1.8F, button);
                case VIEW:
                    if (!this.moved && !this.clean && this.inStage(mx, my)) {
                        if (this.placing) {
                            this.apply(this.session.current(), mx, my);
                        } else {
                            this.select(-1);
                        }
                    }
                case PAN:
                default:
                    break;
                case SIGN:
                case RESIZE:
                    if (this.moved) {
                        this.session.commit();
                        this.spray();
                    }
                    break;
                case TILE:
                    MarkingLayer.ghost(null, null);
                    if (!this.moved) {
                        this.session.edit(this.tile, true);
                        this.syncText();
                    } else if (this.inStage(mx, my)) {
                        this.apply(this.tile, mx, my);
                    }

                    this.tile = null;
            }

            return true;
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int mx = (int)(mouseX / this.ui);
        int my = (int)(mouseY / this.ui);
        if (this.popup == MarkingScreen.Popup.VEHICLES && mx >= this.menuX && mx < this.menuX + 326 && my >= this.menuY && my < this.menuY + this.menuH + 14) {
            this.vehicleScroll = Mth.clamp(this.vehicleScroll - (int)Math.signum(scrollY), 0, Math.max(0, this.neighbours.size() - 8));
        } else if (this.popup == MarkingScreen.Popup.NONE
            && !this.clean
            && mx >= this.panelX
            && mx < this.panelX + 336
            && my >= this.panelY
            && my < this.panelY + this.panelH) {
            if (this.mode == MarkingScreen.Mode.SIGNS) {
                this.scroll[this.group] = Mth.clamp(this.scroll[this.group] - (int)Math.round(scrollY * 69.0), 0, this.maxScroll());
            }

            if (this.mode == MarkingScreen.Mode.LAYERS) {
                this.listScroll = Mth.clamp(this.listScroll - (int)Math.round(scrollY * 60.0), 0, this.maxLayers());
            }
        } else if (this.inStage(mx, my)) {
            this.camera.zoom(scrollY);
        }

        return true;
    }

    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == 256) {
            if (this.popup != MarkingScreen.Popup.NONE) {
                this.popup(MarkingScreen.Popup.NONE);
            } else if (this.clean) {
                this.toggleClean();
            } else if (this.placing || this.adjusting) {
                this.stopPlacement();
            } else if (this.field.isFocused()) {
                this.blur();
            } else {
                this.onClose();
            }

            return true;
        } else if (this.popup == MarkingScreen.Popup.NONE && this.drag == MarkingScreen.Drag.NONE && !this.controls.dragging()) {
            if (!hasControlDown() || key != 90 && key != 89) {
                if (this.field.isFocused()) {
                    if (key != 257 && key != 335) {
                        return super.keyPressed(key, scan, modifiers);
                    } else {
                        this.blur();
                        if (this.session.selected < 0 && !this.placing) {
                            this.beginPlacement();
                        }

                        return true;
                    }
                } else if (key == 72) {
                    this.toggleClean();
                    return true;
                } else if (this.clean || key != 261 && key != 259) {
                    return super.keyPressed(key, scan, modifiers);
                } else {
                    this.erase(this.session.selected);
                    return true;
                }
            } else {
                this.step(key == 90 && !hasShiftDown() ? -1 : 1);
                return true;
            }
        } else {
            return true;
        }
    }

    public void tick() {
        super.tick();
        if (!this.available(this.session.vehicle) || !MarkingKitItem.equipped(this.minecraft.player)) {
            this.cancelled = true;
            this.onClose();
        }
    }

    private void spray() {
        this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.DYE_USE, 1.1F, 0.6F));
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void onClose() {
        if (!this.cancelled && !this.sent) {
            for (MarkingSession edit : this.sessions.values()) {
                Markings now = new Markings(edit.signs);
                if (!now.equals(edit.original) && this.available(edit.vehicle)) {
                    PacketDistributor.sendToServer(new MarkingsPayload(edit.vehicle.getId(), now.save()), new CustomPacketPayload[0]);
                }
            }

            this.sent = true;
        }

        super.onClose();
    }

    public void removed() {
        for (MarkingSession edit : this.sessions.values()) {
            MarkingLayer.preview(edit.vehicle, this.sent && this.available(edit.vehicle) ? new Markings(edit.signs) : null);
            MarkingLayer.settle(edit.vehicle);
        }

        MarkingLayer.ghost(null, null);
        MarkingLayer.capture(null);
        super.removed();
    }

    private static enum Drag {
        NONE,
        VIEW,
        PAN,
        SIGN,
        RESIZE,
        TILE;
    }

    private static enum Mode {
        SIGNS,
        TEXT,
        LAYERS;
    }

    private static enum Popup {
        NONE,
        VEHICLES,
        VIEWS,
        GROUPS,
        FRAME,
        AUTO,
        HELP,
        CLEAR,
        DONE;
    }
}
