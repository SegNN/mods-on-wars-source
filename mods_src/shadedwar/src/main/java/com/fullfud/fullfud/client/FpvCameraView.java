package com.fullfud.fullfud.client;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import java.lang.reflect.Method;
import java.util.Objects;
import java.util.UUID;
import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
final class FpvCameraView {
   private static Method cameraSetPositionMethodCache;
   static float lastResolvedCameraYaw = 0.0F;
   private static final float CAMERA_ROTATION_SMOOTH_ALPHA = 0.42F;
   private static final double CAMERA_POSITION_SMOOTH_ALPHA = 0.48;
   private static final float CAMERA_ROTATION_SNAP_DOT = 0.15F;
   private static final double CAMERA_POSITION_SNAP_DISTANCE_SQR = 4.0;
   private static final float CAMERA_YAW_SINGULARITY_PITCH_DEG = 89.0F;
   private static final double CAMERA_YAW_SINGULARITY_HORIZ_EPS = 0.001;
   private static final Quaternionf smoothedCameraQuaternion = new Quaternionf();
   private static final Quaternionf targetCameraQuaternion = new Quaternionf();
   private static final Quaternionf cameraAnglesQuaternionScratch = new Quaternionf();
   private static final Quaternionf zeroRollQuaternionScratch = new Quaternionf();
   private static final Vector3f cameraForwardScratch = new Vector3f();
   private static final Vector3f cameraUpScratch = new Vector3f();
   private static final Vector3f zeroRollUpScratch = new Vector3f();
   private static final Vector3f rollCrossScratch = new Vector3f();
   private static UUID smoothedCameraDroneId;
   private static boolean smoothedCameraInitialized;
   private static double smoothedCameraX;
   private static double smoothedCameraY;
   private static double smoothedCameraZ;

   private FpvCameraView() {
   }

   static void invalidateSmoothedCameraState() {
      smoothedCameraInitialized = false;
      smoothedCameraDroneId = null;
      smoothedCameraX = 0.0;
      smoothedCameraY = 0.0;
      smoothedCameraZ = 0.0;
      smoothedCameraQuaternion.identity();
      targetCameraQuaternion.identity();
   }

   static void updateSmoothedCameraState(FpvDroneEntity drone, float partialTick) {
      if (drone == null) {
         invalidateSmoothedCameraState();
      } else {
         float clampedPartial = Mth.clamp(partialTick, 0.0F, 1.0F);
         targetCameraQuaternion.set(drone.getCameraQuaternion(clampedPartial));
         if (Float.isFinite(targetCameraQuaternion.x)
            && Float.isFinite(targetCameraQuaternion.y)
            && Float.isFinite(targetCameraQuaternion.z)
            && Float.isFinite(targetCameraQuaternion.w)) {
            targetCameraQuaternion.normalize();
            Vec3 targetPosition = drone.getCameraMountPosition(clampedPartial);
            UUID droneId = drone.getUUID();
            boolean localPilot = FpvClientHandler.isDroneControlledByLocalPlayer(Minecraft.getInstance(), drone);
            if (!localPilot && smoothedCameraInitialized && Objects.equals(smoothedCameraDroneId, droneId)) {
               float dot = smoothedCameraQuaternion.x * targetCameraQuaternion.x
                  + smoothedCameraQuaternion.y * targetCameraQuaternion.y
                  + smoothedCameraQuaternion.z * targetCameraQuaternion.z
                  + smoothedCameraQuaternion.w * targetCameraQuaternion.w;
               float alpha = 1.0F;
               if (dot < 0.0F) {
                  targetCameraQuaternion.mul(-1.0F);
                  dot = -dot;
               }

               if (Float.isFinite(dot) && !(dot < 0.15F)) {
                  alpha = 0.42F;
                  smoothedCameraQuaternion.slerp(targetCameraQuaternion, alpha);
                  smoothedCameraQuaternion.normalize();
               } else {
                  smoothedCameraQuaternion.set(targetCameraQuaternion);
               }

               double dx = targetPosition.x - smoothedCameraX;
               double dy = targetPosition.y - smoothedCameraY;
               double dz = targetPosition.z - smoothedCameraZ;
               double distSq = dx * dx + dy * dy + dz * dz;
               if (Double.isFinite(distSq) && !(distSq > 4.0)) {
                  smoothedCameraX = Mth.lerp(0.48, smoothedCameraX, targetPosition.x);
                  smoothedCameraY = Mth.lerp(0.48, smoothedCameraY, targetPosition.y);
                  smoothedCameraZ = Mth.lerp(0.48, smoothedCameraZ, targetPosition.z);
               } else {
                  smoothedCameraX = targetPosition.x;
                  smoothedCameraY = targetPosition.y;
                  smoothedCameraZ = targetPosition.z;
               }
            } else {
               smoothedCameraQuaternion.set(targetCameraQuaternion);
               smoothedCameraDroneId = droneId;
               smoothedCameraInitialized = true;
               smoothedCameraX = targetPosition.x;
               smoothedCameraY = targetPosition.y;
               smoothedCameraZ = targetPosition.z;
            }
         }
      }
   }

   private static FpvCameraView.CameraAngles resolveCameraAnglesFromQuaternion(Quaternionf quaternion, float fallbackYaw) {
      if (!hasFiniteQuaternion(quaternion)) {
         return new FpvCameraView.CameraAngles(Mth.wrapDegrees(fallbackYaw), 0.0F, 0.0F);
      } else {
         cameraForwardScratch.set(0.0F, 0.0F, 1.0F);
         cameraUpScratch.set(0.0F, 1.0F, 0.0F);
         Quaternionf orientation = cameraAnglesQuaternionScratch.set(quaternion);
         orientation.transform(cameraForwardScratch);
         orientation.transform(cameraUpScratch);
         double horiz = Math.sqrt(cameraForwardScratch.x * cameraForwardScratch.x + cameraForwardScratch.z * cameraForwardScratch.z);
         float pitch = (float)Math.toDegrees(Math.atan2(-cameraForwardScratch.y, horiz));
         float yaw = fallbackYaw;
         if (horiz > 0.001 && Math.abs(pitch) < 89.0F) {
            yaw = Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-cameraForwardScratch.x, cameraForwardScratch.z)));
         }

         zeroRollQuaternionScratch.rotationYXZ((float)Math.toRadians(-yaw), (float)Math.toRadians(pitch), 0.0F);
         zeroRollUpScratch.set(0.0F, 1.0F, 0.0F);
         zeroRollQuaternionScratch.transform(zeroRollUpScratch);
         rollCrossScratch.set(zeroRollUpScratch).cross(cameraUpScratch);
         float roll = (float)Math.toDegrees(Math.atan2(rollCrossScratch.dot(cameraForwardScratch), zeroRollUpScratch.dot(cameraUpScratch)));
         if (!Float.isFinite(roll)) {
            roll = 0.0F;
         }

         return new FpvCameraView.CameraAngles(Mth.wrapDegrees(yaw), Mth.wrapDegrees(pitch), Mth.wrapDegrees(roll));
      }
   }

   private static FpvCameraView.CameraAngles resolveSmoothedCameraOrientation(float fallbackYaw) {
      return !smoothedCameraInitialized
         ? new FpvCameraView.CameraAngles(fallbackYaw, 0.0F, 0.0F)
         : resolveCameraAnglesFromQuaternion(smoothedCameraQuaternion, fallbackYaw);
   }

   static Quaternionf resolveRenderCameraQuaternion(FpvDroneEntity drone, float partialTick) {
      if (drone == null) {
         return new Quaternionf();
      } else {
         return smoothedCameraInitialized && Objects.equals(smoothedCameraDroneId, drone.getUUID()) && hasFiniteQuaternion(smoothedCameraQuaternion)
            ? new Quaternionf(smoothedCameraQuaternion)
            : drone.getCameraQuaternion(Mth.clamp(partialTick, 0.0F, 1.0F));
      }
   }

   static Vec3 resolveRenderCameraPosition(FpvDroneEntity drone, float partialTick) {
      if (drone == null) {
         return Vec3.ZERO;
      } else {
         return smoothedCameraInitialized
               && Objects.equals(smoothedCameraDroneId, drone.getUUID())
               && Double.isFinite(smoothedCameraX)
               && Double.isFinite(smoothedCameraY)
               && Double.isFinite(smoothedCameraZ)
            ? new Vec3(smoothedCameraX, smoothedCameraY, smoothedCameraZ)
            : drone.getCameraMountPosition(Mth.clamp(partialTick, 0.0F, 1.0F));
      }
   }

   static FpvCameraView.CameraAngles resolveRenderCameraAngles(FpvDroneEntity drone, float partialTick) {
      if (drone == null) {
         return new FpvCameraView.CameraAngles(0.0F, 0.0F, 0.0F);
      } else {
         float clampedPartial = Mth.clamp(partialTick, 0.0F, 1.0F);
         float fallbackYaw = drone.getVisualYaw(clampedPartial);
         if (!Float.isFinite(fallbackYaw)) {
            fallbackYaw = lastResolvedCameraYaw;
         }

         FpvCameraView.CameraAngles smoothedOrientation = resolveSmoothedCameraOrientation(fallbackYaw);
         if (smoothedCameraInitialized
            && Objects.equals(smoothedCameraDroneId, drone.getUUID())
            && Float.isFinite(smoothedOrientation.yaw())
            && Float.isFinite(smoothedOrientation.pitch())
            && Float.isFinite(smoothedOrientation.roll())) {
            return new FpvCameraView.CameraAngles(
               Mth.wrapDegrees(smoothedOrientation.yaw()), Mth.wrapDegrees(smoothedOrientation.pitch()), Mth.wrapDegrees(smoothedOrientation.roll())
            );
         } else {
            float yaw = fallbackYaw;
            float pitch = drone.getVisualPitch(clampedPartial);
            float roll = drone.getVisualRoll(clampedPartial);
            if (!Float.isFinite(fallbackYaw)) {
               yaw = drone.getYRot();
            }

            if (!Float.isFinite(pitch)) {
               pitch = drone.getXRot();
            }

            if (!Float.isFinite(roll)) {
               roll = drone.getCameraRoll(clampedPartial);
            }

            return new FpvCameraView.CameraAngles(Mth.wrapDegrees(yaw), Mth.wrapDegrees(pitch), Mth.wrapDegrees(roll));
         }
      }
   }

   private static boolean hasFiniteQuaternion(Quaternionf quaternion) {
      return quaternion != null && Float.isFinite(quaternion.x) && Float.isFinite(quaternion.y) && Float.isFinite(quaternion.z) && Float.isFinite(quaternion.w);
   }

   private static void trySetCameraPosition(Camera camera, Vec3 position) {
      if (camera != null && position != null) {
         if (Double.isFinite(position.x) && Double.isFinite(position.y) && Double.isFinite(position.z)) {
            try {
               if (cameraSetPositionMethodCache == null) {
                  cameraSetPositionMethodCache = Camera.class.getDeclaredMethod("setPosition", double.class, double.class, double.class);
                  cameraSetPositionMethodCache.setAccessible(true);
               }

               cameraSetPositionMethodCache.invoke(camera, position.x, position.y, position.z);
            } catch (Throwable var3) {
            }
         }
      }
   }

   static void onCameraAngles(ComputeCameraAngles event) {
      Minecraft minecraft = Minecraft.getInstance();
      FpvDroneEntity drone = FpvClientHandler.resolveFeedDrone(minecraft);
      if (!FpvClientHandler.isFeedActive(minecraft, drone)) {
         invalidateSmoothedCameraState();
      } else {
         FpvCameraView.CameraAngles orientation = resolveRenderCameraAngles(drone, (float)event.getPartialTick());
         float yaw = orientation.yaw();
         float pitch = orientation.pitch();
         float roll = orientation.roll();
         if (!Float.isFinite(yaw)) {
            yaw = lastResolvedCameraYaw;
         } else {
            lastResolvedCameraYaw = yaw;
         }

         trySetCameraPosition(event.getCamera(), resolveRenderCameraPosition(drone, (float)event.getPartialTick()));
         CameraType cameraType = minecraft != null && minecraft.options != null ? minecraft.options.getCameraType() : CameraType.FIRST_PERSON;
         if (cameraType == CameraType.THIRD_PERSON_FRONT) {
            event.setYaw(Mth.wrapDegrees(yaw + 180.0F));
            event.setPitch(-pitch);
            event.setRoll(-roll);
         } else {
            event.setYaw(yaw);
            event.setPitch(pitch);
            event.setRoll(roll);
         }
      }
   }

   record CameraAngles(float yaw, float pitch, float roll) {
   }
}
