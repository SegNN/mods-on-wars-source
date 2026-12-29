package com.irondrone.client;


import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import com.irondrone.IronDrone;
import com.irondrone.entity.GuidedMunition;
import com.irondrone.entity.Mq9Entity;
import com.irondrone.entity.MunitionTypes;
import com.irondrone.entity.OrionEntity;
import com.irondrone.mission.ClientTracks;
import com.irondrone.network.CarryReleasePayload;
import com.irondrone.network.TrackPayload;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer.FogMode;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

public final class OrionCameraView {
    private static final float[] ZOOM = new float[]{70.0F, 40.0F, 22.0F, 12.0F, 6.0F, 3.0F};
    private static final int TEXT = -252250378;
    private static final int FRAME = -923339018;
    private static final int TAPE = -755566858;
    private static final int TARGET = -1;
    private static final int EDGE = -1946157056;
    private static final double RANGE = 1500.0;
    private static int zoom;
    private static boolean entered;
    private static float seenAzimuth;
    private static float seenPitch;
    private static int seenZoom;
    private static Vec3 aim = Vec3.ZERO;
    private static float yaw;
    private static float pitch;
    private static float lastPlayerYaw;
    @Nullable
    private static OrionEntity watched;
    private static int watchedId = -1;
    private static int pending = -1;
    private static int pendingTicks;
    @Nullable
    private static Vec3 askedFrom;
    private static float chaseYaw;
    private static float chasePitch = 15.0F;
    private static float chaseDistance = 18.0F;

    private OrionCameraView() {
    }

    public static void request(int drone) {
        pending = drone;
        pendingTicks = 600;
        LocalPlayer player = Minecraft.getInstance().player;
        askedFrom = player != null ? player.position() : null;
    }

    public static void serverWatch(int drone) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null && mc.player.isSpectator()) {
            Entity e = mc.level.getEntity(drone);
            if (e != mc.getCameraEntity() && e instanceof GuidedMunition) {
                IronDrone.LOGGER
                    .info(
                        "Orion camera: on drone {} by the server's word (was on {})",
                        drone,
                        mc.getCameraEntity() == mc.player ? "the player" : mc.getCameraEntity()
                    );
                mc.setCameraEntity(e);
                pending = -1;
            }
        }
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.CROSSHAIR, IronDrone.id("orion_camera"), OrionCameraView::render));
        NeoForge.EVENT_BUS.addListener(OrionCameraView::angles);
        NeoForge.EVENT_BUS
            .addListener(
                (EntityJoinLevelEvent event) -> {
                    Minecraft mc = Minecraft.getInstance();
                    Entity camera = mc.getCameraEntity();
                    if (event.getLevel().isClientSide()
                        && event.getEntity() instanceof GuidedMunition drone
                        && mc.player != null
                        && mc.player.isSpectator()
                        && camera != null
                        && camera != mc.player
                        && camera != drone
                        && camera.getId() == drone.getId()) {
                        mc.setCameraEntity(drone);
                        pending = -1;
                    }
                }
            );
        NeoForge.EVENT_BUS.addListener((ViewportEvent.RenderFog event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (active() && mc.level != null && event.getMode() == FogMode.FOG_TERRAIN && event.getType() == FogType.NONE) {
                Vec3 at = event.getCamera().getPosition();
                int x = Mth.floor(at.x);
                int z = Mth.floor(at.z);
                double up = mc.level.hasChunk(x >> 4, z >> 4) ? at.y - mc.level.getHeight(Types.MOTION_BLOCKING, x, z) : 150.0;
                if (!(up <= 0.0)) {
                    float far = (float)Math.hypot(event.getFarPlaneDistance(), up);
                    event.setFogShape(FogShape.SPHERE);
                    event.setNearPlaneDistance(Math.max(event.getNearPlaneDistance(), ((float)up + far) / 2.0F));
                    event.setFarPlaneDistance(far);
                    event.setCanceled(true);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeFov event) -> {
            if (active() && !chasing()) {
                event.setFOV(ZOOM[zoom]);
            }
        });
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent event) -> {
            if (active() && Minecraft.getInstance().screen == null) {
                if (chasing()) {
                    chaseDistance = Mth.clamp(chaseDistance + (event.getScrollDeltaY() > 0.0 ? -2 : 2), 8.0F, 48.0F);
                } else {
                    zoom = Mth.clamp(zoom + (event.getScrollDeltaY() > 0.0 ? 1 : -1), 0, ZOOM.length - 1);
                }

                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((CalculateDetachedCameraDistanceEvent event) -> {
            if (active() && chasing()) {
                event.setDistance(chaseDistance);
            }
        });
        NeoForge.EVENT_BUS
            .addListener(
                (InputEvent.InteractionKeyMappingTriggered event) -> {
                    if (active()) {
                        event.setCanceled(true);
                        event.setSwingHand(false);
                        if (Minecraft.getInstance().getCameraEntity() instanceof OrionEntity orion) {
                            if (event.isAttack() && orion.carried() != null && !chasing()) {
                                PacketDistributor.sendToServer(
                                    new CarryReleasePayload(FarDrones.serverId(orion), aim.x, aim.y, aim.z, OrionStrikeScreen.altitude()),
                                    new CustomPacketPayload[0]
                                );
                            } else if (event.isUseItem() && Minecraft.getInstance().screen == null) {
                                OrionStrikeScreen.open(orion);
                            }
                        }
                    }
                }
            );
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre event) -> {
            if (active() && event.getName().getNamespace().equals("minecraft") && !event.getName().equals(VanillaGuiLayers.CHAT)) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS
            .addListener(
                (ClientTickEvent.Post event) -> {
                    if (!active()) {
                        watched = null;
                    }

                    Minecraft mc = Minecraft.getInstance();
                    if (active() && mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
                        mc.options.setCameraType(CameraType.FIRST_PERSON);
                    }

                    OrionEntity.chased = active() && chasing() ? mc.getCameraEntity().getId() : -1;
                    if (active()) {
                        Entity camera = mc.getCameraEntity();
                        mc.player.moveTo(camera.getX(), camera.getY(), camera.getZ());
                    }

                    if (pending >= 0 && pendingTicks % 20 == 0 && mc.level != null && mc.player != null) {
                        Entity e = mc.level.getEntity(pending);
                        IronDrone.LOGGER
                            .info(
                                "Orion camera (client): waiting, {} ticks left: drone {}, spectator {}, camera {}, moved {}, {} chunks here, player's chunk {}",
                                new Object[]{
                                    pendingTicks,
                                    e == null ? "not here" : Math.round(e.distanceTo(mc.player)) + " blocks off",
                                    mc.player.isSpectator(),
                                    mc.getCameraEntity() == mc.player ? "player" : mc.getCameraEntity().getType().toShortString(),
                                    askedFrom == null ? "?" : Math.round(mc.player.position().distanceTo(askedFrom)),
                                    mc.level.getChunkSource().getLoadedChunksCount(),
                                    mc.level.getChunkSource().hasChunk(mc.player.getBlockX() >> 4, mc.player.getBlockZ() >> 4) ? "here" : "missing"
                                }
                            );
                    }

                    if (pending >= 0) {
                        if (active() || mc.level == null || mc.player == null || --pendingTicks <= 0) {
                            told(mc);
                            pending = -1;
                        } else if (mc.player.isSpectator()
                            && mc.getCameraEntity() == mc.player
                            && mc.level.getEntity(pending) instanceof GuidedMunition drone
                            && (drone.distanceTo(mc.player) < 100.0F || askedFrom != null && mc.player.position().distanceToSqr(askedFrom) > 256.0)) {
                            mc.setCameraEntity(drone);
                        }
                    }
                }
            );
    }

    private static void told(Minecraft mc) {
        if (active()) {
            IronDrone.LOGGER.info("Orion camera: on drone {} after {} ticks", pending, 600 - pendingTicks);
        } else if (mc.level != null && mc.player != null) {
            Entity e = mc.level.getEntity(pending);
            IronDrone.LOGGER
                .info(
                    "Orion camera: gave up on drone {}: {}, spectator {}, camera {}, moved {} blocks, {} chunks here",
                    new Object[]{
                        pending,
                        e == null ? "never came" : e.getType().toShortString() + " " + Math.round(e.distanceTo(mc.player)) + " blocks off",
                        mc.player.isSpectator(),
                        mc.getCameraEntity() == mc.player ? "player" : mc.getCameraEntity(),
                        askedFrom == null ? "?" : Math.round(mc.player.position().distanceTo(askedFrom)),
                        mc.level.getChunkSource().getLoadedChunksCount()
                    }
                );
        }
    }

    static Vec3 aim() {
        return aim;
    }

    public static boolean throughLens() {
        return active() && !chasing();
    }

    static boolean chasing() {
        return !Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.isSpectator() && mc.getCameraEntity() instanceof OrionEntity;
    }

    private static void begin(OrionEntity orion, LocalPlayer player) {
        watched = orion;
        zoom = 0;
        chaseYaw = 0.0F;
        TrackPayload.Track track = track(orion);
        Level level = orion.level();
        int ground = level.hasChunk(orion.getBlockX() >> 4, orion.getBlockZ() >> 4)
            ? level.getHeight(Types.MOTION_BLOCKING, orion.getBlockX(), orion.getBlockZ())
            : (int)orion.getY() - 120;
        double up = Math.max(20.0, orion.getY() - ground);
        Vec3 target = track != null ? target(orion, track) : null;
        if (target != null && Math.hypot(target.x - orion.getX(), target.z - orion.getZ()) < up * 2.5) {
            aim = target;
        } else {
            Vec3 ahead = orion.forward().multiply(1.0, 0.0, 1.0).normalize().scale(up);
            aim = new Vec3(orion.getX() + ahead.x, ground, orion.getZ() + ahead.z);
        }

        lastPlayerYaw = player.getYRot();
        player.setXRot(0.0F);
    }

    private static void angles(ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (active()) {
            OrionEntity orion = (OrionEntity)mc.getCameraEntity();
            LocalPlayer player = mc.player;
            int id = FarDrones.serverId(orion);
            if (watched != orion) {
                if (watched != null && id == watchedId) {
                    watched = orion;
                } else {
                    begin(orion, player);
                }
            }

            watchedId = id;
            if (chasing()) {
                chaseYaw = Mth.wrapDegrees(chaseYaw + Mth.wrapDegrees(player.getYRot() - lastPlayerYaw));
                chasePitch = Mth.clamp(chasePitch + player.getXRot(), -20.0F, 75.0F);
                lastPlayerYaw = player.getYRot();
                player.setXRot(0.0F);
                OrionEntity.chaseYaw = chaseYaw;
                OrionEntity.chasePitch = chasePitch;
                event.setRoll(0.0F);
            } else {
                Vec3 from = event.getCamera().getPosition();
                Vec3 to = aim.subtract(from);
                yaw = (float)(Mth.atan2(-to.x, to.z) * 180.0F / (float)Math.PI);
                pitch = (float)(-Mth.atan2(to.y, Math.hypot(to.x, to.z)) * 180.0F / (float)Math.PI);
                float k = ZOOM[zoom] / ZOOM[0];
                float turnYaw = Mth.wrapDegrees(player.getYRot() - lastPlayerYaw) * k;
                float turnPitch = player.getXRot() * k;
                lastPlayerYaw = player.getYRot();
                player.setXRot(0.0F);
                if (turnYaw != 0.0F || turnPitch != 0.0F) {
                    yaw += turnYaw;
                    pitch = Mth.clamp(pitch + turnPitch, 0.0F, 90.0F);
                    Vec3 dir = Vec3.directionFromRotation(pitch, yaw);
                    BlockHitResult hit = mc.level.clip(new ClipContext(from, from.add(dir.scale(1500.0)), Block.OUTLINE, Fluid.ANY, CollisionContext.empty()));
                    aim = hit.getType() == Type.MISS ? from.add(dir.scale(to.length())) : hit.getLocation();
                }

                event.setYaw(yaw);
                event.setPitch(pitch);
                event.setRoll(0.0F);
            }
        }
    }

    @Nullable
    private static TrackPayload.Track track(OrionEntity orion) {
        int id = FarDrones.serverId(orion);

        for (TrackPayload.Track t : ClientTracks.tracks()) {
            if (t.id() == id) {
                return t;
            }
        }

        return null;
    }

    private static Vec3 target(OrionEntity orion, TrackPayload.Track track) {
        Level level = orion.level();
        int x = Mth.floor(track.targetX());
        int z = Mth.floor(track.targetZ());
        double y = level.hasChunk(x >> 4, z >> 4) ? level.getHeight(Types.MOTION_BLOCKING, x, z) : orion.getY() - 45.0;
        return new Vec3(track.targetX(), y, track.targetZ());
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (active() && !mc.options.hideGui) {
            OrionEntity orion = (OrionEntity)mc.getCameraEntity();
            Font font = mc.font;
            JamNoise.draw(g, font, orion.linkJam());
            Camera camera = mc.gameRenderer.getMainCamera();
            int w = g.guiWidth();
            int h = g.guiHeight();
            int cx = w / 2;
            int cy = h / 2;
            boolean chase = chasing();
            float azimuth = Mth.positiveModulo(yaw + 180.0F, 360.0F);
            TrackPayload.Track track = track(orion);
            int[] target = track != null && !chase ? project(camera, g, target(orion, track).subtract(camera.getPosition())) : null;
            int tapeY = h - 34;
            int zoomX = w - 16;
            int zoomY = cy + 50 - zoom * 100 / (ZOOM.length - 1);
            if (!entered) {
                Anim.mark("orion.enter");
            }

            entered = true;
            if (Math.abs(Mth.wrapDegrees(azimuth - seenAzimuth)) > 0.05F || Math.abs(pitch - seenPitch) > 0.05F || Anim.since("orion.enter") < 0.1F) {
                Anim.mark("orion.aim");
            }

            if (zoom != seenZoom || Anim.since("orion.enter") < 0.1F) {
                Anim.mark("orion.zoom");
            }

            seenAzimuth = azimuth;
            seenPitch = pitch;
            seenZoom = zoom;
            float aimA = Anim.shown("orion.aim", 2.5F, 0.9F, 0.15F);
            float zoomA = Anim.shown("orion.zoom", 2.2F, 0.9F, 0.15F);
            if (!chase) {
                float s = GuiGeometry.begin(g);
                VertexConsumer vc = GuiGeometry.buffer(g);
                Matrix4f m = g.pose().last().pose();

                for (int pass = 0; pass < 2; pass++) {
                    lines(vc, m, s, pass == 0, w, h, azimuth, tapeY, zoomX, zoomY, target, aimA, zoomA);
                }

                GuiGeometry.end(g);
            }

            Level level = orion.level();
            int ground = level.getHeight(Types.MOTION_BLOCKING, orion.getBlockX(), orion.getBlockZ());
            Vec3 v = orion.getDeltaMovement();
            double kmh = Math.hypot(v.x, v.z) * 20.0 * 3.6;
            double course = Mth.positiveModulo(orion.getYRot() + 180.0, 360.0);
            MinimalSight.small(
                g,
                font,
                Component.literal((orion instanceof Mq9Entity ? "MQ-9" : "ORION") + "  " + (ThermalSight.on() ? "IR" : "EO")),
                10.0F,
                10.0F,
                -252250378,
                1.0F
            );
            MinimalSight.stat(g, font, "ALT", Math.max(0.0, orion.getY() - ground), "M", 10.0F, 20.0F, 0.0F, 1.0F, 1);
            MinimalSight.stat(g, font, "SPD", kmh, "KM/H", 10.0F, 29.0F, 0.0F, 1.0F, 1);
            MinimalSight.stat(g, font, "HDG", course, null, 10.0F, 38.0F, 0.0F, 1.0F, 3);
            if (!chase) {
                MinimalSight.stat(g, font, pitch > 0.5F ? "EL -" : "EL", Math.max(0.0F, pitch), null, w - 10, 10.0F, 1.0F, aimA, 1);
                MinimalSight.stat(g, font, "AZ", azimuth, null, w - 10, 19.0F, 1.0F, aimA, 3);
                if (zoomA > 0.04F) {
                    MinimalSight.roll(g, font, ZOOM[0] / ZOOM[zoom], "X", zoomX - 7, zoomY - 3, Ui.alpha(-1, zoomA), 1.0F, 1);
                }

                if (aimA > 0.04F) {
                    for (int d = (int)Math.ceil((azimuth - 40.0F) / 10.0F) * 10; d <= azimuth + 40.0F; d += 10) {
                        float x = cx + (d - azimuth) * 2.0F;
                        if (Math.abs(x - cx) > 10.0F) {
                            String deg = String.format(Locale.ROOT, "%03d", Math.floorMod(d, 360));
                            MinimalSight.small(g, font, Component.literal(deg), x - font.width(deg) * 0.375F, tapeY + 6, Ui.alpha(-6381922, aimA), aimA);
                        }
                    }

                    MinimalSight.roll(g, font, azimuth, null, cx, tapeY - 13, Ui.alpha(-1, aimA), 0.5F, 3);
                }

                if (target != null) {
                    MinimalSight.small(g, font, Component.literal("TGT"), target[0] + 9, target[1] - 2, -1, 1.0F);
                }

                Vec3 from = camera.getPosition();
                Vec3 dir = Vec3.directionFromRotation(pitch, yaw);
                BlockHitResult hit = level.clip(new ClipContext(from, from.add(dir.scale(1500.0)), Block.OUTLINE, Fluid.ANY, CollisionContext.empty()));
                if (hit.getType() == Type.MISS) {
                    MinimalSight.small(g, font, Component.literal("RNG ---"), 10.0F, h - 26, -6381922, 1.0F);
                } else {
                    MinimalSight.stat(g, font, "RNG", hit.getLocation().distanceTo(from), "M", 10.0F, h - 27, 0.0F, 1.0F, 1);
                    MinimalSight.small(
                        g, font, Component.literal("X " + hit.getBlockPos().getX() + "  Z " + hit.getBlockPos().getZ()), 10.0F, h - 18, -6381922, 1.0F
                    );
                }
            }

            GuidedMunition carried = orion.carried();
            if (carried != null) {
                String store = MunitionTypes.of(carried).id.toUpperCase(Locale.ROOT).replace('_', ' ') + " X" + orion.carriedCount();
                MinimalSight.small(g, font, Component.literal(store), w - 10 - font.width(store) * 0.75F, h - 27, -252250378, 1.0F);
            }

            List<SeatKeys.Row> rows = new ArrayList<>();
            if (chase) {
                rows.add(new SeatKeys.Row(key("mouse_key").getString(), key("orbit")));
                rows.add(new SeatKeys.Row(key("wheel_key").getString(), key("distance")));
                rows.add(SeatKeys.row(mc.options.keyUse, key(carried != null ? "strike_map" : "course_map")));
                rows.add(SeatKeys.row(mc.options.keyTogglePerspective, key("camera")));
            } else {
                if (carried != null) {
                    rows.add(SeatKeys.row(mc.options.keyAttack, key("drop")));
                }

                rows.add(SeatKeys.row(mc.options.keyUse, key(carried != null ? "strike_map" : "course_map")));
                rows.add(new SeatKeys.Row(key("wheel_key").getString(), key("zoom")));
                rows.add(SeatKeys.row(ThermalSight.KEY, key("thermal")));
                rows.add(SeatKeys.row(mc.options.keyTogglePerspective, key("chase")));
            }

            rows.add(SeatKeys.row(mc.options.keyShift, key("exit")));
            rows = SeatKeys.fold(rows);
            int half = (rows.size() + 1) / 2;
            SeatKeys.line(g, font, rows.subList(0, half), w - 10, h - 17, 1.0F);
            SeatKeys.line(g, font, rows.subList(half, rows.size()), w - 10, h - 10, 1.0F);
        } else {
            entered = false;
        }
    }

    private static void lines(
        VertexConsumer vc,
        Matrix4f m,
        float s,
        boolean edge,
        int w,
        int h,
        float azimuth,
        int tapeY,
        int zoomX,
        int zoomY,
        @Nullable int[] target,
        float aimA,
        float zoomA
    ) {
        float x = w / 2 + 0.5F;
        float y = h / 2 + 0.5F;
        GuiGeometry.stroke(vc, m, s, edge, x - 40.0F, y, x - 8.0F, y, -252250378);
        GuiGeometry.stroke(vc, m, s, edge, x + 8.0F, y, x + 40.0F, y, -252250378);
        GuiGeometry.stroke(vc, m, s, edge, x, y - 30.0F, x, y - 8.0F, -252250378);
        GuiGeometry.stroke(vc, m, s, edge, x, y + 8.0F, x, y + 30.0F, -252250378);

        for (int k = 14; k <= 26; k += 6) {
            GuiGeometry.stroke(vc, m, s, edge, x - 2.0F, y + k, x + 2.0F, y + k, -252250378);
        }

        GuiGeometry.disc(vc, m, x * s, y * s, (edge ? 1.0F : 0.55F) * s, edge ? -1946157056 : -252250378, edge ? -1946157056 : -252250378);
        float bw = w * 5 / 16.0F;
        float bh = h * 7 / 20.0F;

        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                float px = x + sx * bw;
                float py = y + sy * bh;
                GuiGeometry.stroke(vc, m, s, edge, px, py, px - sx * 10, py, -923339018);
                GuiGeometry.stroke(vc, m, s, edge, px, py, px, py - sy * 10, -923339018);
            }
        }

        if (zoomA > 0.04F && (!edge || zoomA > 0.95F)) {
            int frame = faded(-923339018, zoomA);
            int text = faded(-252250378, zoomA);
            float zx = zoomX + 0.5F;
            GuiGeometry.stroke(vc, m, s, edge, zx, y - 50.0F, zx, y + 50.0F, frame);

            for (int i = 0; i < ZOOM.length; i++) {
                float ty = y + 50.0F - i * 100.0F / (ZOOM.length - 1);
                GuiGeometry.stroke(vc, m, s, edge, zx - 3.0F, ty, zx, ty, frame);
            }

            GuiGeometry.triangle(vc, m, s, edge, zx - 1.0F, zoomY + 0.5F, zx - 5.0F, zoomY - 2.0F, zx - 5.0F, zoomY + 3.0F, text);
        }

        if (aimA > 0.04F && (!edge || aimA > 0.95F)) {
            int frame = faded(-923339018, aimA);
            int text = faded(-252250378, aimA);
            float ty = tapeY + 0.5F;
            GuiGeometry.stroke(vc, m, s, edge, x - 80.0F, ty, x + 80.0F, ty, frame);

            for (int d = (int)Math.ceil((azimuth - 40.0F) / 5.0F) * 5; d <= azimuth + 40.0F; d += 5) {
                float tx = x + (d - azimuth) * 2.0F;
                GuiGeometry.stroke(vc, m, s, edge, tx, ty, tx, ty + (Math.floorMod(d, 10) == 0 ? 4 : 2), frame);
            }

            GuiGeometry.triangle(vc, m, s, edge, x, ty - 1.0F, x - 3.0F, ty - 5.0F, x + 3.0F, ty - 5.0F, text);
        }

        if (target != null) {
            float tx = target[0] + 0.5F;
            float tgy = target[1] + 0.5F;
            GuiGeometry.stroke(vc, m, s, edge, tx - 6.0F, tgy - 6.0F, tx + 6.0F, tgy - 6.0F, -1);
            GuiGeometry.stroke(vc, m, s, edge, tx + 6.0F, tgy - 6.0F, tx + 6.0F, tgy + 6.0F, -1);
            GuiGeometry.stroke(vc, m, s, edge, tx + 6.0F, tgy + 6.0F, tx - 6.0F, tgy + 6.0F, -1);
            GuiGeometry.stroke(vc, m, s, edge, tx - 6.0F, tgy + 6.0F, tx - 6.0F, tgy - 6.0F, -1);
        }
    }

    private static int faded(int colour, float a) {
        return GuiGeometry.rgb(colour, Math.round((colour >>> 24) * a));
    }

    private static Component key(String name) {
        return Component.translatable("hud.irondrone.keys." + name);
    }

    @Nullable
    private static int[] project(Camera camera, GuiGraphics g, Vec3 relative) {
        Vec3 local = relative.yRot(camera.getYRot() * (float) (Math.PI / 180.0)).xRot(camera.getXRot() * (float) (Math.PI / 180.0));
        if (local.z < 0.05) {
            return null;
        } else {
            double focal = g.guiHeight() / 2.0 / Math.tan(Math.toRadians(ZOOM[zoom]) / 2.0);
            return new int[]{(int)Math.round(g.guiWidth() / 2.0 - local.x / local.z * focal), (int)Math.round(g.guiHeight() / 2.0 - local.y / local.z * focal)};
        }
    }
}
