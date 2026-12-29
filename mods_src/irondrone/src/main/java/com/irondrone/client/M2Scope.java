package com.irondrone.client;


import net.neoforged.neoforge.client.event.CalculatePlayerTurnEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.CannonAirDefence;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.TechnicalEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

public final class M2Scope {
    private static final float WAY_IN = 0.6F;
    private static final float DOLLY_END = 0.55F;
    private static final float CLOSED = 0.62F;
    private static final float LOW = 3.0F;
    private static final float HIGH = 6.0F;
    private static final float GLIDE_ZOOM = 1.3F;
    private static final double SIGHT_UP = 0.29882812F;
    private static final double EYECUP_BACK = 0.1742578125;
    private static final double LENS_AHEAD = 0.409140625;
    private static final double OTHERS_RANGE = 900.0;
    private static boolean want;
    private static boolean useHeld;
    private static boolean high;
    private static float ads;
    private static float zoom = 1.0F;
    private static double fov = -1.0;
    private static float kickPitch;
    private static float kickYaw;
    private static float lastRecoil;
    private static long lastNanos;
    private static long shotAt;
    private static final Random RANDOM = new Random();

    private M2Scope() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CROSSHAIR, IronDrone.id("m2_scope"), M2Scope::render));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered event) -> {
            if (seat() != null && event.isUseItem()) {
                event.setCanceled(true);
                event.setSwingHand(false);
            }
        });
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent event) -> {
            if (seat() != null && ads >= 1.0F && event.getScrollDeltaY() != 0.0) {
                high = event.getScrollDeltaY() > 0.0;
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles event) -> {
            step();
            if (ads >= 0.62F) {
                event.setPitch(event.getPitch() - kickPitch);
                event.setYaw(event.getYaw() + kickYaw);
            }
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov event) -> {
            if (seat() != null && ads > 0.0F) {
                fov = event.getFOV() / zoom;
                event.setFOV(fov);
            } else {
                fov = -1.0;
            }
        });
        NeoForge.EVENT_BUS.addListener((CalculatePlayerTurnEvent event) -> event.setMouseSensitivity(sensitivity(event.getMouseSensitivity())));
    }

    public static double sensitivity(double s) {
        if (seat() != null && !(zoom <= 1.01F)) {
            double f = (s * 0.6 + 0.2) / Math.cbrt(zoom);
            return (f - 0.2) / 0.6;
        } else {
            return s;
        }
    }

    @Nullable
    static TechnicalEntity seat() {
        Minecraft mc = Minecraft.getInstance();
        return GepardSight.seat() instanceof TechnicalEntity t && mc.options.getCameraType().isFirstPerson() ? t : null;
    }

    static float ads() {
        return seat() == null ? 0.0F : ads;
    }

    static boolean thermal() {
        return seat() != null && ads >= 0.55F;
    }

    static double fov() {
        return seat() != null ? fov : -1.0;
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        TechnicalEntity t = seat();
        if (t == null) {
            want = false;
            useHeld = false;
            ads = 0.0F;
            zoom = 1.0F;
            kickYaw = 0.0F;
            kickPitch = 0.0F;
        } else {
            boolean use = mc.screen == null && mc.options.keyUse.isDown();
            if (use && !useHeld) {
                want = !want;
            }

            useHeld = use;
            if (t.recoil > lastRecoil + 0.01F && ads >= 0.62F) {
                kickPitch = kickPitch + (0.18F + RANDOM.nextFloat() * 0.06F);
                kickYaw = kickYaw + (RANDOM.nextFloat() - 0.5F) * 0.12F;
                shotAt = Util.getMillis();
            }

            lastRecoil = t.recoil;
        }
    }

    private static void step() {
        long now = Util.getNanos();
        float dt = lastNanos == 0L ? 0.0F : Math.min(0.1F, (float)(now - lastNanos) / 1.0E9F);
        lastNanos = now;
        if (seat() == null) {
            ads = 0.0F;
            zoom = 1.0F;
        } else {
            boolean was = thermal();
            ads = Mth.clamp(ads + (want ? 1 : -1) * dt / 0.6F, 0.0F, 1.0F);
            if (ads <= 0.0F) {
                high = false;
            }

            float into = ads < 0.62F ? 1.0F + 0.29999995F * ease(Math.min(1.0F, ads / 0.55F)) : Mth.lerp(ease((ads - 0.62F) / 0.38F), 1.3F, 3.0F);
            float aim = ads >= 1.0F ? (high ? 6.0F : 3.0F) : into;
            zoom = zoom + (aim - zoom) * (ads >= 1.0F ? 1.0F - (float)Math.exp(-dt * 16.0F) : 1.0F);
            float fade = (float)Math.exp(-dt * 12.0F);
            kickPitch *= fade;
            kickYaw *= fade;
            if (was != thermal()) {
                ThermalSight.sync();
            }
        }
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    public static Vec3 eye(Vec3 placed, float pt) {
        TechnicalEntity t = seat();
        if (t != null && !(ads <= 0.0F)) {
            Vec3 dir = t.gunDirection();
            Vec3 up = Vec3.directionFromRotation(-t.gunPitch() - 90.0F, t.bearing());
            Vec3 trunnion = t.trunnion().subtract(t.position()).add(t.getPosition(pt));
            if (ads >= 0.58500004F) {
                return trunnion.add(up.scale(0.29882812F)).add(dir.scale(0.409140625));
            } else {
                Vec3 cup = trunnion.add(up.scale(0.29882812F)).subtract(dir.scale(0.1742578125));
                return placed.lerp(cup, ease(ads / 0.55F));
            }
        } else {
            return placed;
        }
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        TechnicalEntity t = seat();
        if (t != null && !mc.options.hideGui && !(ads < 0.47000003F)) {
            int w = g.guiWidth();
            int h = g.guiHeight();
            int cx = w / 2;
            int cy = h / 2;
            int ww = Math.min(w - 160, Math.round((h - 56) * 1.5F)) / 2 * 2;
            int wh = Math.min(h - 56, Math.round(ww / 1.5F)) / 2 * 2;
            int x0 = cx - ww / 2;
            int x1 = cx + ww / 2;
            int y0 = cy - wh / 2;
            int y1 = cy + wh / 2;
            double diag = Math.hypot(w, h) / 2.0 + 2.0;
            double small = h * 0.09;
            double open = Math.hypot(ww, wh) / 2.0 + 2.0;
            boolean opening = ads >= 0.62F;
            float shut = ease((ads - 0.47000003F) / 0.14999999F);
            float widen = ease((ads - 0.62F) / 0.38F);
            double r = opening ? Mth.lerp(widen, small, open) : Mth.lerp(shut, diag, small);
            long since = Util.getMillis() - shotAt;

            for (int y = 0; y < h; y++) {
                double dy = y + 0.5 - cy;
                int a = 0;
                int b = -1;
                if (Math.abs(dy) < r) {
                    int half = (int)Math.floor(Math.sqrt(r * r - dy * dy));
                    a = cx - half;
                    b = cx + half;
                    if (opening) {
                        if (y >= y0 && y < y1) {
                            a = Math.max(a, x0);
                            b = Math.min(b, x1 - 1);
                        } else {
                            b = a - 1;
                        }
                    }
                }

                if (b < a) {
                    g.fill(0, y, w, y + 1, -16777216);
                } else {
                    g.fill(0, y, a, y + 1, -16777216);
                    g.fill(b + 1, y, w, y + 1, -16777216);
                    if (opening && widen < 1.0F) {
                        g.fill(a, y, b + 1, y + 1, Ui.alpha(16777215, (1.0F - widen) * 0.85F));
                    }

                    if (opening && since < 60L && y >= y1 - 14 && y < y1) {
                        g.fill(a, y, b + 1, y + 1, Ui.alpha(16777215, 0.02F * (y - (y1 - 14))));
                    }
                }
            }

            if (!(ads < 1.0F)) {
                for (int k = 0; k < 3; k++) {
                    int c = 6 - k * 2;
                    g.fill(x0, y0 + k * 2, x0 + c, y0 + k * 2 + 2, -16777216);
                    g.fill(x1 - c, y0 + k * 2, x1, y0 + k * 2 + 2, -16777216);
                    g.fill(x0, y1 - k * 2 - 2, x0 + c, y1 - k * 2, -16777216);
                    g.fill(x1 - c, y1 - k * 2 - 2, x1, y1 - k * 2, -16777216);
                }

                Font font = mc.font;
                float pt = delta.getGameTimeDeltaPartialTick(true);
                Camera camera = mc.gameRenderer.getMainCamera();
                double ppd = h / 2.0 / Math.tan(Math.toRadians(fov > 0.0 ? fov : 70.0) / 2.0) * Math.PI / 180.0;
                double bearing = MinimalSight.bearing(camera.getYRot());
                double elevation = -camera.getXRot();
                scales(g, font, bearing, elevation, ppd, x0, x1, y0, y1, cx, cy);
                reticle(g, cx, cy, x0, x1, y1);
                Entity target = target(mc, t, camera, pt, x0, x1, y0, y1);
                Vec3 laid = FireControlSight.laid(t, camera);
                double range = -1.0;
                if (target != null) {
                    Vec3 at = target.getPosition(pt).add(0.0, target.getBbHeight() / 2.0F, 0.0);
                    int[] p = StrelaSight.project(camera, g, at.subtract(camera.getPosition()));
                    if (p != null) {
                        int half = Math.max(
                            5,
                            (int)Math.round(
                                    Math.max(target.getBbWidth(), target.getBbHeight()) / at.distanceTo(camera.getPosition()) * 180.0 / Math.PI * ppd / 2.0
                                )
                                + 3
                        );
                        CornerSight.corners(g, p[0], p[1], Math.min(half, 30), 3, -1);
                    }

                    LeadMark.ring(g, camera, target, pt, t.trunnion(), GepardSight.roundSpeed(t), laid, 900.0, true);
                    range = at.distanceTo(t.trunnion());
                }

                int[] pip = StrelaSight.project(camera, g, laid);
                if (pip != null && (Math.abs(pip[0] - cx) > 2 || Math.abs(pip[1] - cy) > 2)) {
                    CornerSight.pixels(
                        g, -4342339, pip[0] - 1, pip[1] - 1, 3, 1, pip[0] - 1, pip[1] + 1, 3, 1, pip[0] - 1, pip[1], 1, 1, pip[0] + 1, pip[1], 1, 1
                    );
                }

                int lx = 14;
                int rx = w - 14;
                CornerSight.inverted(g, font, Component.literal("Г—" + (high ? 6 : 3)), lx, y0 + 2);
                CornerSight.text(g, font, Component.translatable("hud.irondrone.m2.ir"), lx, y0 + 16, -6381922, 0.0F);
                CornerSight.text(g, font, Component.translatable("hud.irondrone.m2.white"), lx, y0 + 27, -1, 0.0F);
                CornerSight.text(g, font, Component.translatable("hud.irondrone.sight.range"), rx, y0 + 2, -6381922, 1.0F);
                CornerSight.text(
                    g,
                    font,
                    Component.literal(range >= 0.0 ? Integer.toString((int)Math.round(range)) : "---").withStyle(ChatFormatting.BOLD),
                    rx,
                    y0 + 13,
                    -1,
                    1.0F
                );
                Vec3 aim = t.gunDirection();
                CornerSight.angles(
                    g, font, MinimalSight.bearing(t.bearing()), Math.toDegrees(Math.asin(Mth.clamp(aim.y / Math.max(1.0E-6, aim.length()), -1.0, 1.0)))
                );
                CornerSight.ammo(g, font, t);
            }
        }
    }

    private static void scales(GuiGraphics g, Font font, double bearing, double elevation, double ppd, int x0, int x1, int y0, int y1, int cx, int cy) {
        int step = high ? 1 : 2;
        double span = (x1 - x0) / 2.0 / ppd + step;

        for (int d = (int)Math.ceil((bearing - span) / step) * step; d <= bearing + span; d += step) {
            int x = (int)Math.round(cx + Mth.wrapDegrees(d - bearing) * ppd);
            if (x >= x0 + 10 && x <= x1 - 10) {
                boolean big = Math.floorMod(d, 10) == 0;
                g.fill(x, y0 + 2, x + 1, y0 + 2 + (big ? 5 : 2), Ui.alpha(16777215, big ? 0.9F : 0.5F));
                if (big && Math.abs(x - cx) > 14) {
                    CornerSight.text(
                        g, font, Component.literal(String.format(Locale.ROOT, "%03d", Math.floorMod(d, 360))), x, y0 + 8, Ui.alpha(16777215, 0.75F), 0.5F
                    );
                }
            }
        }

        span = (y1 - y0) / 2.0 / ppd + step;

        for (int dx = (int)Math.ceil((elevation - span) / step) * step; dx <= elevation + span; dx += step) {
            int y = (int)Math.round(cy - (dx - elevation) * ppd);
            if (y >= y0 + 10 && y <= y1 - 10) {
                boolean big = Math.floorMod(dx, 10) == 0;
                g.fill(x0 + 2, y, x0 + 2 + (big ? 5 : 2), y + 1, Ui.alpha(16777215, big ? 0.9F : 0.5F));
                if (big && Math.abs(y - cy) > 8) {
                    CornerSight.text(g, font, Component.literal(Integer.toString(dx)), x0 + 11, y - 4, Ui.alpha(16777215, 0.75F), 0.0F);
                }
            }
        }

        g.fill(cx, y0 + 1, cx + 1, y0 + 10, -1);
        g.fill(x0 + 1, cy, x0 + 10, cy + 1, -1);
    }

    private static void reticle(GuiGraphics g, int cx, int cy, int x0, int x1, int y1) {
        int post = 26;
        int gap = 5;
        CornerSight.pixels(
            g, -1, x0 + 14, cy - 1, cx - post - x0 - 14, 2, cx + post + 1, cy - 1, x1 - 14 - cx - post, 2, cx - 1, cy + post + 1, 2, y1 - 14 - cy - post
        );
        CornerSight.pixels(g, Ui.alpha(16777215, 0.9F), cx - post, cy, post - gap, 1, cx + gap + 1, cy, post - gap, 1, cx, cy + gap + 1, 1, post - gap);

        for (int k = 8; k < post; k += 8) {
            CornerSight.pixels(g, Ui.alpha(16777215, 0.8F), cx - k, cy - 2, 1, 2, cx + k, cy - 2, 1, 2, cx + 2, cy + k, 2, 1);
        }

        CornerSight.pixels(
            g,
            -1,
            cx,
            cy,
            1,
            1,
            cx - 1,
            cy + 1,
            1,
            1,
            cx + 1,
            cy + 1,
            1,
            1,
            cx - 2,
            cy + 2,
            1,
            1,
            cx + 2,
            cy + 2,
            1,
            1,
            cx - 3,
            cy + 3,
            1,
            1,
            cx + 3,
            cy + 3,
            1,
            1
        );
    }

    @Nullable
    private static Entity target(Minecraft mc, CannonAirDefence gun, Camera camera, float pt, int x0, int x1, int y0, int y1) {
        GuidedMunition own = gun.currentTarget();
        if (own != null) {
            return own;
        } else {
            List<GuidedMunition> all = new ArrayList<>(FarDrones.drones());

            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof GuidedMunition m) {
                    all.add(m);
                }
            }

            Entity best = null;
            double bestD = Double.MAX_VALUE;
            Vec3 eye = camera.getPosition();
            int cx = (x0 + x1) / 2;
            int cy = (y0 + y1) / 2;

            for (GuidedMunition m : all) {
                if (m.isFlying() && m.getState() != GuidedMunition.State.FALLING) {
                    Vec3 to = m.getPosition(pt).subtract(eye);
                    if (!(to.length() > 1800.0)) {
                        int[] p = projectIn(camera, to, x0, x1, y0, y1);
                        if (p != null) {
                            double d = Math.hypot(p[0] - cx, p[1] - cy);
                            if (d < bestD) {
                                bestD = d;
                                best = m;
                            }
                        }
                    }
                }
            }

            return best;
        }
    }

    @Nullable
    private static int[] projectIn(Camera camera, Vec3 relative, int x0, int x1, int y0, int y1) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 local = relative.yRot(camera.getYRot() * (float) (Math.PI / 180.0)).xRot(camera.getXRot() * (float) (Math.PI / 180.0));
        if (local.z < 0.05) {
            return null;
        } else {
            int h = mc.getWindow().getGuiScaledHeight();
            int w = mc.getWindow().getGuiScaledWidth();
            double focal = h / 2.0 / Math.tan(Math.toRadians(fov > 0.0 ? fov : ((Integer)mc.options.fov().get()).intValue()) / 2.0);
            int x = (int)Math.round(w / 2.0 - local.x / local.z * focal);
            int y = (int)Math.round(h / 2.0 - local.y / local.z * focal);
            return x > x0 && x < x1 && y > y0 && y < y1 ? new int[]{x, y} : null;
        }
    }
}
