package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.CannonAirDefence;
import com.irondrone.entity.GroundVehicle;
import com.irondrone.entity.GunnerMissiles;
import com.irondrone.entity.TechnicalEntity;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

final class SeatKeys {
    public static final KeyMapping LEAD = new KeyMapping("key.irondrone.lead", Type.KEYSYM, 66, "key.categories.irondrone");
    public static final KeyMapping HINTS = new KeyMapping("key.irondrone.hints", Type.KEYSYM, 74, "key.categories.irondrone");
    private static final long FRESH = 8000L;
    private static long lastDrawn;
    private static long openUntil;
    private static boolean pinned;
    private static final int BOX = 13;
    private static final int GAP = 5;
    private static final int PITCH = 17;
    private static int right;
    private static int top;
    private static final int LINE_GAP = 5;
    private static final int LINE_APART = 13;
    private static final int LINE_PITCH = 12;
    private static final int LINE_OVER = 6;

    private SeatKeys() {
    }

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.SELECTED_ITEM_NAME, IronDrone.id("seat_keys"), SeatKeys::render));
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.register(LEAD);
            event.register(HINTS);
            event.register(JetClient.CHAFF);
            event.register(JetClient.WEAPON);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> bot());
    }

    private static boolean atGun(Minecraft mc) {
        return mc.player != null && mc.player.getVehicle() instanceof CannonAirDefence gun && gun.operator() == mc.player;
    }

    private static void bot() {
        Minecraft mc = Minecraft.getInstance();
        long now = Util.getMillis();
        if (mc.screen != null && now - lastDrawn < 1000L) {
            lastDrawn = now;
        }

        while (HINTS.consumeClick()) {
            if (mc.screen == null && now - lastDrawn < 1000L) {
                pinned = !pinned && now >= openUntil;
                openUntil = 0L;
            }
        }

        while (LEAD.consumeClick()) {
            if (atGun(mc) && mc.screen == null) {
                LeadMark.shown = !LeadMark.shown;
                Notices.show(Component.translatable(LeadMark.shown ? "message.irondrone.lead.on" : "message.irondrone.lead.off"));
            }
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null
            && !mc.options.hideGui
            && mc.screen == null
            && !OrionCameraView.active()
            && mc.player.getVehicle() instanceof GroundVehicle vehicle
            && !vehicle.isWreck()) {
            List<SeatKeys.Row> rows = new ArrayList<>();
            rows.add(row(Boarding.KEY, tr("menu")));
            rows.add(row(mc.options.keyShift, tr("exit")));
            if (ThermalSight.atSight()) {
                rows.add(row(ThermalSight.KEY, tr("thermal")));
            }

            if (vehicle instanceof GunnerMissiles && atGun(mc)) {
                rows.add(row(mc.options.keyAttack, tr("guns")));
                rows.add(row(mc.options.keyUse, tr("missile")));
            }

            if (vehicle instanceof TechnicalEntity && atGun(mc)) {
                rows.add(row(mc.options.keyUse, tr("m2_sight")));
            }

            if (atGun(mc)) {
                rows.add(row(LEAD, tr(LeadMark.shown ? "lead_hide" : "lead_show")));
            }

            rows = fold(rows);
            Font font = mc.font;
            if (SightPlate.up()) {
                top = over(g, rows);
            } else {
                int w = g.guiWidth();
                int h = g.guiHeight();
                int right = w - 6;
                int bottom = h - 6;
                boolean driving = DriverView.steering() != null;
                if (driving) {
                    right = DriverPanel.right(g);
                    bottom = DriverPanel.top(g) - 3;
                }

                int x = right - columnWidth(rows);
                if (!driving && x < w / 2 + 91 + 4) {
                    bottom = h - 50;
                }

                int sight = CornerSight.blockTop();
                if (!driving && sight >= 0) {
                    bottom = Math.min(bottom, sight - 4);
                }

                SeatKeys.right = right;
                top = columnAsIs(g, font, rows, right, bottom);
            }
        }
    }

    static int right() {
        return right;
    }

    static int top() {
        return top;
    }

    static SeatKeys.Row row(KeyMapping key, Component action) {
        return new SeatKeys.Row(label(key), action);
    }

    static int column(GuiGraphics g, Font font, List<SeatKeys.Row> rows, int right, int bottom) {
        return columnAsIs(g, font, fold(rows), right, bottom);
    }

    static List<SeatKeys.Row> fold(List<SeatKeys.Row> rows) {
        long now = Util.getMillis();
        if (now - lastDrawn > 1000L) {
            openUntil = now + 8000L;
        }

        lastDrawn = now;
        if (!pinned && now >= openUntil) {
            return List.of(row(HINTS, tr("hints_show")));
        } else {
            List<SeatKeys.Row> all = new ArrayList<>(rows);
            all.add(row(HINTS, tr("hints_hide")));
            return all;
        }
    }

    static boolean unfolded() {
        lastDrawn = Util.getMillis();
        openUntil = 0L;
        return pinned;
    }

    private static float[] spans(List<SeatKeys.Row> rows, float d) {
        float keys = 13.0F * d;
        float words = 0.0F;

        for (SeatKeys.Row r : rows) {
            keys = Math.max(keys, TabletSkin.measure(r.key(), 13.0F, true) + 6.0F * d);
            words = Math.max(words, TabletSkin.measure(r.action().getString(), 13.0F, false));
        }

        return new float[]{keys, words};
    }

    static int columnWidth(List<SeatKeys.Row> rows) {
        Window window = Minecraft.getInstance().getWindow();
        float u = RadialMenu.scale(window);
        float keep = TabletSkin.px;
        int keepDots = TabletSkin.dots;
        TabletSkin.px = 1.0F / u;
        TabletSkin.dots = RadialMenu.dots(window);
        float d = TabletSkin.dots / u;
        float[] s = spans(rows, d);
        TabletSkin.px = keep;
        TabletSkin.dots = keepDots;
        return Mth.ceil((s[0] + 5.0F * d + s[1] + d) * u / (float)window.getGuiScale());
    }

    static int columnAsIs(GuiGraphics g, Font font, List<SeatKeys.Row> rows, int right, int bottom) {
        Window window = Minecraft.getInstance().getWindow();
        float gui = (float)window.getGuiScale();
        float u = RadialMenu.scale(window);
        float keep = TabletSkin.px;
        int keepDots = TabletSkin.dots;
        TabletSkin.px = 1.0F / u;
        TabletSkin.dots = RadialMenu.dots(window);
        float d = TabletSkin.dots / u;
        float tall = 13.0F * d;
        float[] s = spans(rows, d);
        float x0 = Math.round(right * gui - (s[0] + 5.0F * d + s[1] + d) * u) / u;
        float top = Math.round(bottom * gui) / u - d - tall - (rows.size() - 1) * 17 * d;
        float y = top;
        int ink = -328966;
        int shade = -939524096;
        g.pose().pushPose();
        g.pose().scale(u / gui, u / gui, 1.0F);

        for (SeatKeys.Row r : rows) {
            float box = Math.max(tall, TabletSkin.measure(r.key(), 13.0F, true) + 6.0F * d);
            float x = x0 + s[0] - box;
            float cy = y + tall / 2.0F;
            float tx = x0 + s[0] + 5.0F * d;
            RadialMenu.frame(g, x + d, y + d, box, tall, 3.0F * d, d, shade);
            TabletSkin.round(g, x + d / 2.0F, y + d / 2.0F, box - d, tall - d, 2.5F * d, 1493172224);
            RadialMenu.frame(g, x, y, box, tall, 3.0F * d, d, ink);
            TabletSkin.center(g, r.key(), x + box / 2.0F + d / 2.0F, cy, 13.0F, ink, box);
            String words = r.action().getString();
            TabletSkin.text(g, words, tx + d, cy + d, 13.0F, shade, 0.0F, 900.0F, false);
            TabletSkin.text(g, words, tx, cy, 13.0F, ink, 0.0F, 900.0F, false);
            y += 17.0F * d;
        }

        g.pose().popPose();
        TabletSkin.px = keep;
        TabletSkin.dots = keepDots;
        return (int)Math.floor(top * u / gui);
    }

    private static int over(GuiGraphics g, List<SeatKeys.Row> rows) {
        return over(g, rows, null, 1.0F, 0.0F);
    }

    static int over(GuiGraphics g, List<SeatKeys.Row> rows, int[] inks, float alpha, float lift) {
        Window window = Minecraft.getInstance().getWindow();
        float gui = (float)window.getGuiScale();
        float keep = TabletSkin.px;
        int n = RadialMenu.dots(window);
        int keepDots = TabletSkin.dots;
        TabletSkin.px = 1.0F / n;
        TabletSkin.dots = n;
        float room = (float)window.getWidth() / n - 16.0F;
        float used = 0.0F;
        List<List<SeatKeys.Row>> lines = new ArrayList<>();

        for (SeatKeys.Row r : rows) {
            float wide = span(r);
            if (!lines.isEmpty() && !(used + 13.0F + wide > room)) {
                used += 13.0F + wide;
            } else {
                lines.add(new ArrayList<>());
                used = wide;
            }

            lines.get(lines.size() - 1).add(r);
        }

        int top = SightPlate.topReal() - (14 + (lines.size() - 1) * 12) * n;
        g.pose().pushPose();
        g.pose().scale(n / gui, n / gui, 1.0F);
        float cy = (float)top / n + 3.5F - lift;
        int at = 0;

        for (List<SeatKeys.Row> line : lines) {
            float wide = -13.0F;

            for (SeatKeys.Row r : line) {
                wide += 13.0F + span(r);
            }

            float x = (float)Math.round((window.getWidth() - wide * n) / 2.0F) / n;

            for (SeatKeys.Row r : line) {
                x = word(g, r.key(), x, cy, TabletSkin.alpha(-328966, alpha), true, alpha) + 5.0F;
                x = word(g, r.action().getString(), x, cy, TabletSkin.alpha(inks == null ? -5526613 : inks[at], alpha), false, alpha) + 13.0F;
                at++;
            }

            cy += 12.0F;
        }

        g.pose().popPose();
        TabletSkin.px = keep;
        TabletSkin.dots = keepDots;
        SightPlate.claim(top);
        return Mth.floor(top / gui);
    }

    private static float span(SeatKeys.Row r) {
        return TabletSkin.measure(r.key(), 13.0F, true) + 5.0F + TabletSkin.measure(r.action().getString(), 13.0F, false);
    }

    private static float word(GuiGraphics g, String s, float x, float cy, int ink, boolean bold, float alpha) {
        TabletSkin.text(g, s, x + 1.0F, cy + 1.0F, 13.0F, TabletSkin.alpha(-939524096, alpha), 0.0F, 900.0F, bold);
        TabletSkin.text(g, s, x, cy, 13.0F, ink, 0.0F, 900.0F, bold);
        return x + TabletSkin.measure(s, 13.0F, bold);
    }

    private static String label(KeyMapping key) {
        String name = key.getKey().getName();
        if (name.endsWith(".shift")) {
            return "Shift";
        } else if (name.endsWith(".control")) {
            return "Ctrl";
        } else {
            return name.endsWith(".alt") ? "Alt" : Boarding.keyName(key).getString();
        }
    }

    private static Component tr(String key) {
        return Component.translatable("hud.irondrone.keys." + key);
    }

    static void line(GuiGraphics g, Font font, List<SeatKeys.Row> rows, float x, int y, float anchor) {
        if (!rows.isEmpty()) {
            MutableComponent line = Component.empty();

            for (int i = 0; i < rows.size(); i++) {
                if (i > 0) {
                    line.append(Component.literal("  В·  ").withStyle(st -> st.withColor(6710886)));
                }

                line.append(Component.literal(rows.get(i).key() + " ").withStyle(st -> st.withColor(16777215)));
                line.append(rows.get(i).action().copy().withStyle(st -> st.withColor(10395294)));
            }

            MinimalSight.small(g, font, line, x - font.width(line) * 0.75F * anchor, y, -1, 1.0F);
        }
    }

    static float lineWidth(Font font, List<SeatKeys.Row> rows) {
        StringBuilder b = new StringBuilder();

        for (int i = 0; i < rows.size(); i++) {
            b.append(i > 0 ? "  В·  " : "").append(rows.get(i).key()).append(' ').append(rows.get(i).action().getString());
        }

        return font.width(b.toString()) * 0.75F;
    }

    record Row(String key, Component action) {
    }
}
