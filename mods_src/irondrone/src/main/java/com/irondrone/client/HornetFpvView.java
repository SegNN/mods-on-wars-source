package com.irondrone.client;


import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.LancetEntity;
import com.irondrone.entity.P1SunEntity;
import com.irondrone.entity.PilotedMunition;
import com.irondrone.mission.ClientTracks;
import com.irondrone.network.HornetControlPayload;
import com.irondrone.network.TrackPayload;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class HornetFpvView {
    private static final float FOV = 90.0F;
    private static final float LANCET_FOV = 55.0F;
    private static final float NOSE_FOV = 70.0F;
    private static final int WHITE = -252250378;
    private static final int OTHER = -587794698;
    private static final int LOCK = -1;
    private static final double TAG_RANGE = 400.0;
    private static final int TAGS_MOST = 8;
    private static int entered = -1;
    private static boolean detonate;
    private static int picked = -1;
    private static int lockRequest = -2;

    private HornetFpvView() {
    }

    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.isSpectator() && mc.getCameraEntity() instanceof GuidedMunition m && m.pilotable();
    }

    private static float fov() {
        Entity e = Minecraft.getInstance().getCameraEntity();
        return e instanceof LancetEntity ? 55.0F : (e instanceof PilotedMunition ? 90.0F : 70.0F);
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CROSSHAIR, IronDrone.id("hornet_fpv"), HornetFpvView::render));
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov event) -> {
            if (active()) {
                event.setFOV(fov());
            }
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles event) -> {
            if (active() && Minecraft.getInstance().getCameraEntity() instanceof GuidedMunition hornet) {
                event.setRoll(hornet.getRoll((float)event.getPartialTick()));
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre event) -> {
            if (active() && event.getName().getNamespace().equals("minecraft") && !event.getName().equals(VanillaGuiLayers.CHAT)) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered event) -> {
            if (active() && Minecraft.getInstance().getCameraEntity() instanceof GuidedMunition hornet) {
                event.setCanceled(true);
                event.setSwingHand(false);
                if (event.isAttack()) {
                    detonate = true;
                } else if (event.isUseItem()) {
                    if (hornet.lockedId() >= 0) {
                        lockRequest = -1;
                        beep(0.7F);
                    } else if (picked >= 0) {
                        lockRequest = picked;
                        beep(1.8F);
                    }
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (active() && mc.getCameraEntity() instanceof GuidedMunition hornet) {
            int var3 = FarDrones.serverId(hornet);
            if (entered != var3) {
                entered = var3;
                mc.player.setYRot(hornet.getYRot());
                mc.player.setXRot(hornet instanceof P1SunEntity && hornet.getXRot() < -45.0F ? -15.0F : hornet.getXRot());
            }

            if (!mc.options.getCameraType().isFirstPerson()) {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }

            mc.player.moveTo(hornet.getX(), hornet.getY(), hornet.getZ());
            PacketDistributor.sendToServer(
                new HornetControlPayload(var3, mc.player.getYRot(), mc.player.getXRot(), detonate, lockRequest), new CustomPacketPayload[0]
            );
            detonate = false;
            lockRequest = -2;
        } else {
            entered = -1;
            detonate = false;
            picked = -1;
            lockRequest = -2;
        }
    }

    private static void beep(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BIT, pitch));
    }

    @Nullable
    private static Entity locked(Minecraft mc, GuidedMunition hornet) {
        int id = hornet.lockedId();
        Entity e = id >= 0 ? mc.level.getEntity(id) : null;
        return hornet instanceof PilotedMunition seeker && seeker.locks(e) ? e : null;
    }

    private static List<Entity> inView(
        PilotedMunition seeker,
        Minecraft mc,
        Camera camera,
        float pt,
        float cx,
        float cy,
        double focal,
        float roll,
        int most,
        @Nullable Entity locked,
        List<float[]> at
    ) {
        Vec3 eye = camera.getPosition();
        List<Entity> seen = new ArrayList<>();

        for (Entity e : mc.level.entitiesForRendering()) {
            if (e != mc.player && seeker.locks(e) && e.position().distanceTo(eye) < 400.0) {
                seen.add(e);
            }
        }

        seen.sort(Comparator.comparingDouble(ex -> ex.position().distanceToSqr(eye)));
        List<Entity> shown = new ArrayList<>();

        for (Entity ex : seen) {
            if (shown.size() < most || ex == locked) {
                float[] p = project(camera, ex.getPosition(pt).add(0.0, ex.getBbHeight() / 2.0F, 0.0).subtract(eye), cx, cy, focal, roll);
                if (p != null && p[0] > 0.0F && p[0] < cx * 2.0F && p[1] > 0.0F && p[1] < cy * 2.0F) {
                    at.add(p);
                    shown.add(ex);
                }
            }
        }

        return shown;
    }

    private static void keys(GuiGraphics g, Minecraft mc, Font font, boolean seeks, boolean locked, float cx, int y) {
        SeatKeys.line(g, font, SeatKeys.fold(keyRows(mc, seeks, locked)), cx, y, 0.5F);
    }

    private static List<SeatKeys.Row> keyRows(Minecraft mc, boolean seeks, boolean locked) {
        List<SeatKeys.Row> rows = new ArrayList<>();
        if (!locked) {
            rows.add(
                new SeatKeys.Row(Component.translatable("hud.irondrone.keys.mouse_key").getString(), Component.translatable("hud.irondrone.keys.fpv_steer"))
            );
        }

        if (seeks) {
            rows.add(SeatKeys.row(mc.options.keyUse, Component.translatable(locked ? "hud.irondrone.keys.fpv_unlock" : "hud.irondrone.keys.fpv_lock")));
        }

        rows.add(SeatKeys.row(mc.options.keyAttack, Component.translatable("hud.irondrone.keys.fpv_detonate")));
        rows.add(SeatKeys.row(ThermalSight.KEY, Component.translatable("hud.irondrone.keys.thermal")));
        rows.add(SeatKeys.row(mc.options.keyShift, Component.translatable("hud.irondrone.keys.exit")));
        return rows;
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (active() && !mc.options.hideGui && mc.getCameraEntity() instanceof GuidedMunition drone) {
            float var37 = delta.getGameTimeDeltaPartialTick(true);
            Font font = mc.font;
            int w = g.guiWidth();
            int h = g.guiHeight();
            float cx = w / 2.0F;
            float cy = h / 2.0F;
            float roll = drone.getRoll(var37);
            JamNoise.draw(g, font, drone.linkJam());
            double focal = h / 2.0 / Math.tan(Math.toRadians(fov() / 2.0F));
            Camera camera = mc.gameRenderer.getMainCamera();
            Vec3 eye = camera.getPosition();
            float bw = Math.round(h * 0.155F);
            float bh = Math.round(h * 0.11F);
            boolean seeks = drone instanceof PilotedMunition;
            boolean band = !seeks;
            Entity locked = seeks ? locked(mc, drone) : null;
            List<float[]> at = new ArrayList<>();
            List<Entity> shown = drone instanceof PilotedMunition seeker ? inView(seeker, mc, camera, var37, cx, cy, focal, roll, 8, locked, at) : List.of();
            int pick = locked != null ? shown.indexOf(locked) : inBrackets(at, cx, cy, bw, bh);
            picked = locked == null && pick >= 0 ? shown.get(pick).getId() : -1;
            float[] sent = !(drone instanceof LancetEntity) && seeks ? null : sentTo(mc, drone, camera, cx, cy, focal, roll);
            float[] asked = seeks
                ? null
                : project(camera, Vec3.directionFromRotation(Mth.clamp(mc.player.getXRot(), -70.0F, 80.0F), mc.player.getYRot()), cx, cy, focal, roll);
            float s = GuiGeometry.begin(g);
            VertexConsumer vc = GuiGeometry.buffer(g);
            Matrix4f m = g.pose().last().pose();
            float x0 = Math.round(cx) + 0.5F;
            float y0 = Math.round(cy) + 0.5F;
            float arm = Math.round(bw * 0.24F);

            for (int pass = 0; pass < 2; pass++) {
                boolean edge = pass == 0;

                for (int sx = -1; sx <= 1 && seeks; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        float x = x0 + sx * bw;
                        float y = y0 + sy * bh;
                        GuiGeometry.stroke(vc, m, s, edge, x, y, x - sx * arm, y, 0.7F, -252250378);
                        GuiGeometry.stroke(vc, m, s, edge, x, y, x, y - sy * arm, 0.7F, -252250378);
                    }
                }

                if (asked != null) {
                    float x = Math.round(Mth.clamp(asked[0], 8.0F, w - 8)) + 0.5F;
                    float y = Math.round(Mth.clamp(asked[1], 8.0F, h - 8)) + 0.5F;
                    float r = band ? 3.0F : 4.0F;
                    GuiGeometry.stroke(vc, m, s, edge, x - r, y, x, y - r, -252250378);
                    GuiGeometry.stroke(vc, m, s, edge, x, y - r, x + r, y, -252250378);
                    GuiGeometry.stroke(vc, m, s, edge, x + r, y, x, y + r, -252250378);
                    GuiGeometry.stroke(vc, m, s, edge, x, y + r, x - r, y, -252250378);
                }

                if (!band) {
                    GuiGeometry.stroke(vc, m, s, edge, x0 - 4.0F, y0, x0 + 4.0F, y0, -252250378);
                    GuiGeometry.stroke(vc, m, s, edge, x0, y0 - 4.0F, x0, y0 + 4.0F, -252250378);
                }

                for (int i = 0; i < shown.size(); i++) {
                    float x = Math.round(at.get(i)[0]) + 0.5F;
                    float y = Math.round(at.get(i)[1]) + 0.5F;
                    if (i == pick) {
                        int c = locked != null ? -1 : -252250378;
                        GuiGeometry.stroke(vc, m, s, edge, x - 9.0F, y - 9.0F, x + 9.0F, y - 9.0F, 0.6F, c);
                        GuiGeometry.stroke(vc, m, s, edge, x + 9.0F, y - 9.0F, x + 9.0F, y + 9.0F, 0.6F, c);
                        GuiGeometry.stroke(vc, m, s, edge, x + 9.0F, y + 9.0F, x - 9.0F, y + 9.0F, 0.6F, c);
                        GuiGeometry.stroke(vc, m, s, edge, x - 9.0F, y + 9.0F, x - 9.0F, y - 9.0F, 0.6F, c);
                    } else {
                        GuiGeometry.triangle(vc, m, s, edge, x, y - 9.0F, x + 4.0F, y - 15.0F, x - 4.0F, y - 15.0F, -587794698);
                    }
                }

                if (sent != null && (!band || !(sent[1] > h - 46 - 8))) {
                    float x = sent[0];
                    float y = sent[1];
                    GuiGeometry.stroke(vc, m, s, edge, x, y - 6.0F, x - 6.0F, y + 5.0F, -252250378);
                    GuiGeometry.stroke(vc, m, s, edge, x - 6.0F, y + 5.0F, x + 6.0F, y + 5.0F, -252250378);
                    GuiGeometry.stroke(vc, m, s, edge, x + 6.0F, y + 5.0F, x, y - 6.0F, -252250378);
                }
            }

            GuiGeometry.end(g);
            if (band) {
                CornerSight.pixels(g, -4342339, w / 2, h / 2, 1, 1);
            }

            for (int ix = 0; ix < shown.size(); ix++) {
                float x = Math.round(at.get(ix)[0]) + 0.5F;
                int y = Math.round(at.get(ix)[1]);
                double range = shown.get(ix).position().distanceTo(eye);
                if (ix == pick) {
                    MinimalSight.roll(g, font, range, "M", x, y + 12, locked != null ? -1 : -252250378, 0.5F, 1);
                } else {
                    MinimalSight.roll(g, font, range, "M", x, y - 23, -587794698, 0.5F, 1);
                }
            }

            double frags = drone instanceof P1SunEntity p1 ? p1.frags() : 0.0;

            for (int ixx = 0; ixx < shown.size(); ixx++) {
                int x = Math.round(at.get(ixx)[0]) + 12;
                int y = Math.round(at.get(ixx)[1]) - 9;
                if (frags > 0.0 && shown.get(ixx).position().distanceTo(eye) <= frags) {
                    Picto.draw(g, Picto.BURST, x, y, -1);
                    Picto.key(g, font, mc.options.keyAttack, x + 1, y + 13, Ui.alpha(-1, Anim.pulse(1.2F, 0.55F)));
                } else if (locked != null && ixx == pick) {
                    Picto.draw(g, Picto.LOCK, x, y, -1);
                }
            }

            if (band) {
                DroneBand.draw(g, mc, font, drone, camera, var37, SeatKeys.fold(keyRows(mc, seeks, false)));
            } else {
                int ground = drone.level().getHeight(Types.MOTION_BLOCKING, drone.getBlockX(), drone.getBlockZ());
                double kmh = drone.getDeltaMovement().length() * 20.0 * 3.6;
                MinimalSight.stat(g, font, "ALT", Math.max(0.0, drone.getY() - ground), "M", cx - 9.0F, h - 23, 1.0F, 1.0F, 1);
                MinimalSight.stat(g, font, "SPD", kmh, "KM/H", cx + 9.0F, h - 23, 0.0F, 1.0F, 1);
                keys(g, mc, font, seeks, locked != null, cx, h - 12);
            }
        }
    }

    private static int inBrackets(List<float[]> at, float cx, float cy, float bw, float bh) {
        int best = -1;
        double d0 = Double.MAX_VALUE;

        for (int i = 0; i < at.size(); i++) {
            float dx = at.get(i)[0] - cx;
            float dy = at.get(i)[1] - cy;
            double d = dx * dx + dy * dy;
            if (Math.abs(dx) <= bw && Math.abs(dy) <= bh && d < d0) {
                d0 = d;
                best = i;
            }
        }

        return best;
    }

    @Nullable
    private static float[] sentTo(Minecraft mc, GuidedMunition drone, Camera camera, float cx, float cy, double focal, float roll) {
        for (TrackPayload.Track t : ClientTracks.tracks()) {
            if (t.id() == FarDrones.serverId(drone)) {
                int ground = mc.level.getHeight(Types.MOTION_BLOCKING, Mth.floor(t.targetX()), Mth.floor(t.targetZ()));
                float[] p = project(camera, new Vec3(t.targetX(), ground, t.targetZ()).subtract(camera.getPosition()), cx, cy, focal, roll);
                return p != null && p[0] > 0.0F && p[0] < cx * 2.0F && p[1] > 0.0F && p[1] < cy * 2.0F ? p : null;
            }
        }

        return null;
    }

    private static float[] project(Camera camera, Vec3 relative, float cx, float cy, double focal, float roll) {
        Vec3 local = relative.yRot(camera.getYRot() * (float) (Math.PI / 180.0)).xRot(camera.getXRot() * (float) (Math.PI / 180.0));
        if (local.z < 0.05) {
            return null;
        } else {
            double dx = -local.x / local.z * focal;
            double dy = -local.y / local.z * focal;
            double a = Math.toRadians(-roll);
            double cos = Math.cos(a);
            double sin = Math.sin(a);
            return new float[]{(float)(cx + dx * cos - dy * sin), (float)(cy + dx * sin + dy * cos)};
        }
    }
}
