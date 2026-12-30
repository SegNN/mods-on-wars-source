package com.fullfud.fullfud.common.entity;

import com.fullfud.fullfud.core.RebJamming;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class FpvDroneSignal {
   private static final int MAX_OCCLUSION_STEPS = 256;

   private FpvDroneSignal() {
   }

   static void calculateSignal(FpvDroneEntity drone, ServerPlayer controller) {
      Vec3 start = drone.session != null ? drone.session.origin().add(0.0, controller.getEyeHeight(), 0.0) : controller.getEyePosition();
      Vec3 end = drone.position().add(0.0, 0.25, 0.0);
      long calcStart = System.nanoTime();
      double dist = Math.sqrt(drone.position().distanceToSqr(start));
      float currentSignal = 1.0F;
      double rangeScale = FpvDroneEntity.sanitizeScale(drone.getSignalRangeScale());
      double penetrationScale = FpvDroneEntity.sanitizeScale(drone.getSignalPenetrationScale());
      double maxRange = 600.0 * rangeScale;
      double fadeStart = 500.0 * rangeScale;
      if (dist > maxRange) {
         currentSignal = 0.0F;
      } else if (dist > fadeStart) {
         currentSignal = 0.5F * (1.0F - (float)((dist - fadeStart) / (maxRange - fadeStart)));
      } else {
         currentSignal = 1.0F - (float)dist / (float)fadeStart * 0.5F;
      }

      if (currentSignal > 0.0F) {
         double occlusion = getOcclusionRatio(drone, start, end);
         if (occlusion > 0.0) {
            double penalty = occlusion / Math.max(0.1, penetrationScale);
            double clamped = Mth.clamp(penalty, 0.0, 1.0);
            currentSignal *= 1.0F - (float)clamped;
         }
      }

      if (currentSignal > 0.0F) {
         double linkPower = 1.0 * rangeScale * rangeScale;
         currentSignal *= 1.0F - RebJamming.severityAt(drone.level(), end, dist, linkPower);
      }

      drone.lastSignalCalcNanos = System.nanoTime() - calcStart;
      drone.lastSignalDistance = dist;
      drone.lastSignalQuality = Math.max(0.0F, currentSignal);
      drone.getEntityData().set(FpvDroneEntity.DATA_SIGNAL_QUALITY, drone.lastSignalQuality);
   }

   private static double getOcclusionRatio(FpvDroneEntity drone, Vec3 start, Vec3 end) {
      Vec3 vector = end.subtract(start);
      double length = vector.length();
      if (length <= 1.0E-6) {
         return 0.0;
      } else {
         Vec3 dir = vector.normalize();
         double stepSize = 2.0;
         if (length > 1200.0) {
            stepSize = 4.0;
         } else if (length > 600.0) {
            stepSize = 3.0;
         }

         int steps = Math.max(1, Math.min(256, (int)(length / stepSize)));
         drone.lastSignalSteps = steps;
         drone.lastSignalLoadedSteps = 0;
         drone.lastSignalSolidSteps = 0;
         int solidCount = 0;
         MutableBlockPos mPos = new MutableBlockPos();
         double sx = dir.x * stepSize;
         double sy = dir.y * stepSize;
         double sz = dir.z * stepSize;

         for (int i = 0; i < steps; i++) {
            mPos.set(start.x + sx * i, start.y + sy * i, start.z + sz * i);
            if (drone.level().hasChunkAt(mPos)) {
               drone.lastSignalLoadedSteps++;
               if (drone.level().getBlockState(mPos).canOcclude()) {
                  solidCount++;
               }
            }
         }

         drone.lastSignalSolidSteps = solidCount;
         drone.lastSignalOcclusion = (double)solidCount / steps;
         return drone.lastSignalOcclusion;
      }
   }
}
