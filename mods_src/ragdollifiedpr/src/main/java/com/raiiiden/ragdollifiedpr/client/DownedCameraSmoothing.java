package com.raiiiden.ragdollifiedpr.client;

import com.raiiiden.ragdollifiedpr.mixin.CameraPositionAccessor;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
    modid = "ragdollifiedpr",
    bus = Bus.FORGE,
    value = {Dist.CLIENT}
)
public final class DownedCameraSmoothing {
    private static final float POSITION_TAU = 0.09F;
    private static final float ROTATION_TAU = 0.07F;
    private static final float MAX_FRAME_SECONDS = 0.2F;
    private static final double SNAP_DISTANCE_SQR = 16.0;
    private static final float SNAP_DEGREES = 90.0F;
    private static final double MAX_TRAIL = 0.45;
    private static boolean active;
    private static long lastFrameNanos;
    private static double x;
    private static double y;
    private static double z;
    private static float yaw;
    private static float pitch;
    private static float roll;

    private DownedCameraSmoothing() {
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ComputeCameraAngles event) {
        if (ClientDownedState.localDownedEntityId() < 0) {
            active = false;
        } else {
            Camera camera = event.getCamera();
            Vec3 target = camera.getPosition();
            long now = System.nanoTime();
            if (active && !shouldSnap(target, event)) {
                float seconds = Math.min((float)(now - lastFrameNanos) / 1.0E9F, 0.2F);
                lastFrameNanos = now;
                if (seconds > 0.0F) {
                    advance(target, event, seconds);
                }

                ((CameraPositionAccessor)camera).ragdollifiedpr$setPosition(x, y, z);
                event.setYaw(yaw);
                event.setPitch(pitch);
                event.setRoll(roll);
            } else {
                adopt(target, event);
                active = true;
                lastFrameNanos = now;
            }
        }
    }

    private static void advance(Vec3 target, ComputeCameraAngles event, float seconds) {
        float positionAlpha = 1.0F - (float)Math.exp(-seconds / 0.09F);
        x = x + (target.x - x) * positionAlpha;
        y = y + (target.y - y) * positionAlpha;
        z = z + (target.z - z) * positionAlpha;
        clampTrail(target);
        float rotationAlpha = 1.0F - (float)Math.exp(-seconds / 0.07F);
        yaw = approachAngle(yaw, event.getYaw(), rotationAlpha);
        pitch = approachAngle(pitch, event.getPitch(), rotationAlpha);
        roll = approachAngle(roll, event.getRoll(), rotationAlpha);
    }

    private static void clampTrail(Vec3 target) {
        double dx = x - target.x;
        double dy = y - target.y;
        double dz = z - target.z;
        double distanceSqr = dx * dx + dy * dy + dz * dz;
        if (!(distanceSqr <= 0.2025)) {
            double scale = 0.45 / Math.sqrt(distanceSqr);
            x = target.x + dx * scale;
            y = target.y + dy * scale;
            z = target.z + dz * scale;
        }
    }

    private static boolean shouldSnap(Vec3 target, ComputeCameraAngles event) {
        return target.distanceToSqr(x, y, z) > 16.0
            || Math.abs(Mth.degreesDifference(yaw, event.getYaw())) > 90.0F
            || Math.abs(Mth.degreesDifference(pitch, event.getPitch())) > 90.0F
            || Math.abs(Mth.degreesDifference(roll, event.getRoll())) > 90.0F;
    }

    private static void adopt(Vec3 target, ComputeCameraAngles event) {
        x = target.x;
        y = target.y;
        z = target.z;
        yaw = event.getYaw();
        pitch = event.getPitch();
        roll = event.getRoll();
    }

    private static float approachAngle(float current, float target, float alpha) {
        return Mth.wrapDegrees(current + Mth.degreesDifference(current, target) * alpha);
    }

    public static void reset() {
        active = false;
    }
}
