package dev.fieldlens;

import dev.fieldlens.mixin.SignalButtonAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class CameraSignal {
    private static final ResourceLocation STATIC = new ResourceLocation("fieldlens", "textures/gui/signal_noise.png");
    private static final ResourceLocation FONT = new ResourceLocation("fieldlens", "recorder");
    public static final Component DISCONNECTED = text("CAM DISCONNECTED");
    public static final Component RECONNECT = text("CAM RECONNECT");
    private static final Component CONNECTED = text("CAM CONNECTED");
    private static final Component CONNECTING = text("CAM RECONNECTING");
    public static final SignalSequence SEQUENCE = new SignalSequence();
    private static Object requestedPlayer;
    private static boolean requestWasDead;

    private CameraSignal() {
    }

    private static Component text(String value) {
        return Component.literal(value).withStyle(s -> s.withFont(FONT));
    }

    public static boolean available() {
        return FieldLens.config.enabled && FieldLens.profile() == CameraProfile.FIELDTAPE && FieldLens.settings().signalScreen;
    }

    public static void arm(Screen screen) {
        requestedPlayer = null;
        SEQUENCE.lost(Minecraft.getInstance().getConnection(), System.nanoTime());
    }

    public static void requestRespawn() {
        if (available()) {
            Minecraft mc = Minecraft.getInstance();
            long now = System.nanoTime();
            if (SEQUENCE.phase() == SignalSequence.Phase.IDLE && mc.player != null) {
                SEQUENCE.lost(mc.getConnection(), now);
            }

            if (SEQUENCE.request(mc.getConnection(), now)) {
                requestedPlayer = mc.player;
                requestWasDead = mc.player != null && mc.player.isDeadOrDying();
            }
        }
    }

    public static void reconnect(Button original) {
        if (original.active && SEQUENCE.request(Minecraft.getInstance().getConnection(), System.nanoTime())) {
            requestedPlayer = Minecraft.getInstance().player;
            requestWasDead = requestedPlayer != null && Minecraft.getInstance().player.isDeadOrDying();
            ((SignalButtonAccessor)original).bodycam$press().onPress(original);
        }
    }

    public static void observe() {
        Minecraft mc = Minecraft.getInstance();
        boolean world = mc.level != null && mc.player != null;
        boolean alive = world && (!mc.player.isDeadOrDying() || mc.player.isSpectator());
        boolean acknowledged = SEQUENCE.phase() != SignalSequence.Phase.RECONNECTING
            || requestedPlayer == null
            || mc.player != requestedPlayer
            || requestWasDead && alive;
        SEQUENCE.observe(mc.getConnection(), available(), world, alive, world && mc.screen == null && acknowledged, System.nanoTime());
        if (SEQUENCE.phase() == SignalSequence.Phase.IDLE) {
            requestedPlayer = null;
        }
    }

    public static void drawReconnect(GuiGraphics g) {
        observe();
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null) {
            boolean waiting = SEQUENCE.phase() == SignalSequence.Phase.RECONNECTING;
            if (waiting || SEQUENCE.phase() == SignalSequence.Phase.CONNECTED) {
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 500.0F);

                try {
                    if (!waiting) {
                        long elapsed = SEQUENCE.connectedElapsed(System.nanoTime());
                        double seconds = elapsed * 1.0E-9;
                        double opacity = 1.0 - smooth((seconds - 0.28) / 0.27);
                        background(g, elapsed, false, opacity);
                        line(
                            g,
                            CONNECTED,
                            g.guiWidth() / 2,
                            g.guiHeight() / 2 - Math.round(4.5F * scale(g, CONNECTED)),
                            scale(g, CONNECTED),
                            opacity,
                            elapsed + 180000000L
                        );
                        return;
                    }

                    long elapsed = SEQUENCE.elapsed(System.nanoTime());
                    background(g, elapsed, false, 1.0);
                    line(g, CONNECTING, g.guiWidth() / 2, g.guiHeight() / 2 - Math.round(4.5F * scale(g, CONNECTING)), scale(g, CONNECTING), 0.94, elapsed);
                } finally {
                    g.pose().popPose();
                }
            }
        }
    }

    public static float scale(GuiGraphics g, Component label) {
        int width = Math.max(Minecraft.getInstance().font.width(DISCONNECTED), Minecraft.getInstance().font.width(label));
        return Math.max(0.2F, Math.min(g.guiHeight() / 180.0F, (g.guiWidth() - 24.0F) / Math.max(1, width)));
    }

    public static void status(GuiGraphics g, int y, long elapsed) {
        Component label = SEQUENCE.phase() == SignalSequence.Phase.RECONNECTING ? CONNECTING : DISCONNECTED;
        line(g, label, g.guiWidth() / 2, y, scale(g, label), 0.94, elapsed);
    }

    public static void line(GuiGraphics g, Component label, int center, int y, float scale, double opacity, long elapsed) {
        if (!(opacity < 0.02)) {
            int frame = (int)(elapsed / 66666667L);
            int seed = noise(frame * 97 + 11);
            double strength = PresentationFeatures.signalGlitch();
            boolean tear = strength > 0.0 && elapsed > 0L && (elapsed < 260000000L || frame % 43 == 0);
            int bands = tear ? 5 : 1;
            int height = Math.max(1, Math.round(9.0F * scale));

            for (int band = 0; band < bands; band++) {
                int offset = tear ? Math.round(((seed >>> band * 5 & 7) - 3) * (float)strength * scale) : 0;
                if (tear) {
                    g.enableScissor(0, y + height * band / bands, g.guiWidth(), y + height * (band + 1) / bands);
                }

                g.pose().pushPose();
                g.pose().translate(center + offset, y, 0.0F);
                g.pose().scale(scale, scale, 1.0F);
                int color = label != DISCONNECTED && label != RECONNECT ? -986381 : -1759192;
                g.drawString(Minecraft.getInstance().font, label, -Minecraft.getInstance().font.width(label) / 2, 0, alpha(color, opacity), false);
                g.pose().popPose();
                if (tear) {
                    g.disableScissor();
                }
            }
        }
    }

    public static void background(GuiGraphics g, long elapsed, boolean prelude, double amount) {
        int w = g.guiWidth();
        int h = g.guiHeight();
        g.fill(0, 0, w, h, alpha(-16579579, amount));
        double strength = PresentationFeatures.signalGlitch();
        if (!(strength <= 0.0) && !(amount < 0.02)) {
            int frame = (int)(elapsed / 66666667L);
            int tile = noise(frame) & 3;
            int columns = 96;
            int split = Math.floorMod(noise(frame / 3 + 37), Math.max(1, h));
            double columnGain = (prelude ? 0.82 : 0.34) * Math.min(1.0, strength) * amount;

            for (int i = 0; i < columns; i++) {
                int value = noise(i * 53 + frame / 3 * 19);
                int shade = value >>> 24 & 0xFF;
                int color = alpha(0xFF000000 | shade << 16 | shade << 8 | shade, columnGain);
                int x = i * w / columns;
                int next = (i + 1) * w / columns;
                g.fill(x, 0, next, split, color);
                int shift = (value >>> 12 & 7) - 3;
                int lower = Math.floorMod(x + shift * Math.max(1, w / 480), w);
                g.fill(lower, split, Math.min(w, lower + next - x), h, color);
            }

            double gain = Math.min(1.0, strength) * (prelude ? 0.9 : 0.52) * amount;
            SignalGui.noise(g, STATIC, w, h, tile, gain);
            int count = prelude ? 14 : 5;

            for (int i = 0; i < count; i++) {
                int seed = noise(frame * 131 + i * 47);
                int y = Math.floorMod(seed, Math.max(1, h));
                int x = Math.floorMod(seed >>> 8, Math.max(1, w));
                int length = Math.max(3, w / 16 + Math.floorMod(seed >>> 16, Math.max(1, w / 3)));
                int height = Math.max(1, h / (prelude ? 110 : 240));
                int a = (int)((prelude ? 38 : 15) * Math.min(2.0, strength) * amount);
                g.fill(x, y, Math.min(w, x + length), Math.min(h, y + height), a << 24 | 12896717);
            }

            int band = Math.max(4, h / 18);
            int roll = (int)(elapsed / 7000000L % (h + band)) - band;
            if (roll < h) {
                g.fill(0, Math.max(0, roll), w, Math.min(h, roll + band), alpha(838860800, amount));
            }

            int center = h / 2;
            g.fill(0, Math.max(0, center - h / 18), w, Math.min(h, center + h / 18), alpha(-905969664, amount));
            if (prelude && frame % 3 == 0) {
                int y = Math.floorMod(noise(frame + 71), Math.max(1, h));
                g.fill(0, y, w, Math.min(h, y + Math.max(1, h / 120)), alpha(1707790547, amount * Math.min(1.0, strength)));
            }
        }
    }

    private static double smooth(double t) {
        t = Compat.clamp(t, 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    private static int alpha(int color, double amount) {
        return (int)((color >>> 24) * Compat.clamp(amount, 0.0, 1.0)) << 24 | color & 16777215;
    }

    private static int noise(int x) {
        x = (x ^ x >>> 16) * 2146121005;
        x = (x ^ x >>> 15) * -2073254261;
        return x ^ x >>> 16;
    }
}
