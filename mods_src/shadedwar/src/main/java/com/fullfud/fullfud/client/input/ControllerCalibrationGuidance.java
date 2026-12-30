package com.fullfud.fullfud.client.input;

public final class ControllerCalibrationGuidance {
   private static final float FULL_TRAVEL = 1.2F;
   private long returnedSince;
   private boolean returning;

   public void resetReturn() {
      this.returning = false;
   }

   public boolean returned(float[] axes, float[] baseline, int axis, long now) {
      if (axis >= 0
         && axis < axes.length
         && axis < baseline.length
         && Float.isFinite(axes[axis])
         && Float.isFinite(baseline[axis])
         && !(Math.abs(axes[axis] - baseline[axis]) > 0.15F)) {
         if (!this.returning) {
            this.returning = true;
            this.returnedSince = now;
         }

         return now - this.returnedSince >= 200000000L;
      } else {
         this.resetReturn();
         return false;
      }
   }

   public static float rangeProgress(ControllerCalibration calibration, int logicalAxis) {
      int physical = calibration.getAxisMapping(logicalAxis);
      if (physical >= 0 && physical < calibration.getSamplingAxisCount()) {
         float travel = calibration.getSampleMax(physical) - calibration.getSampleMin(physical);
         return Float.isFinite(travel) ? Math.max(0.0F, Math.min(1.0F, travel / 1.2F)) : 0.0F;
      } else {
         return 0.0F;
      }
   }

   public static boolean rangesReady(ControllerCalibration calibration) {
      if (!calibration.isSampling()) {
         return false;
      } else {
         for (int axis = 0; axis < 4; axis++) {
            int physical = calibration.getAxisMapping(axis);
            if (physical < 0 || rangeProgress(calibration, axis) < 1.0F) {
               return false;
            }

            for (int previous = 0; previous < axis; previous++) {
               if (physical == calibration.getAxisMapping(previous)) {
                  return false;
               }
            }
         }

         return true;
      }
   }
}
