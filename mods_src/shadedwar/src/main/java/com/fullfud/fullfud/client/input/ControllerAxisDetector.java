package com.fullfud.fullfud.client.input;

import java.util.function.IntPredicate;

public final class ControllerAxisDetector {
   private float[] baseline = new float[0];
   private int candidate = -1;
   private boolean positive;
   private long since;

   public void reset(float[] axes) {
      this.baseline = (float[])axes.clone();
      this.candidate = -1;
   }

   public int update(float[] axes, long now) {
      return this.update(axes, now, axis -> false);
   }

   public int update(float[] axes, long now, IntPredicate ignored) {
      int best = -1;
      float strongest = 0.0F;
      float runnerUp = 0.0F;
      float delta = 0.0F;

      for (int i = 0; i < Math.min(axes.length, this.baseline.length); i++) {
         if (Float.isFinite(axes[i]) && Float.isFinite(this.baseline[i]) && !ignored.test(i)) {
            float movement = axes[i] - this.baseline[i];
            float magnitude = Math.abs(movement);
            if (magnitude > strongest) {
               runnerUp = strongest;
               strongest = magnitude;
               best = i;
               delta = movement;
            } else {
               runnerUp = Math.max(runnerUp, magnitude);
            }
         }
      }

      if (!(strongest < 0.3F) && !(runnerUp > strongest * 0.6F)) {
         boolean direction = delta > 0.0F;
         if (this.candidate == best && this.positive == direction) {
            return now - this.since >= 120000000L ? this.candidate : -1;
         } else {
            this.candidate = best;
            this.positive = direction;
            this.since = now;
            return -1;
         }
      } else {
         this.candidate = -1;
         return -1;
      }
   }
}
