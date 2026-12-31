package com.flpv.compat;

public final class PuskCheck {
   public static void verify() {
      int count = 0;
      for (FLPVDronePusk.Kind model : FLPVDronePusk.Kind.values()) {
         double worst = 0, steepest = 0;
         for (int blocks : new int[]{400, 700, 3500}) {
            for (double rise : new double[]{0, 7, model.altitude}) {
               for (boolean obstacle : new boolean[]{true, false}) {
                  PuskAnimation anim = new PuskAnimation(blocks, model.speed, rise);
                  double y = rise, previous = 0, extra = 0;
                  for (int i = 1; i <= anim.ticks; i++) {
                     if (obstacle && anim.cruising(i) && i >= 30 && i < 80) extra += 0.25;
                     double next = anim.height(i, rise, extra);
                     double step = anim.remaining(i-1) - anim.remaining(i);
                     double pitch = Math.toDegrees(Math.atan2(y - next, step));
                     double delta = Math.abs(pitch - previous);
                     if (!(step > 0) || !Double.isFinite(next) || (!obstacle && next > y + 1e-8)
                         || (i == anim.ticks && (next != 0 || anim.remaining(i) != 0)))
                        throw new AssertionError(model + " frame " + i);
                     if (blocks == 3500) {
                        worst = Math.max(worst, delta);
                        steepest = Math.max(steepest, Math.abs(pitch));
                        if (delta > 0.4 || Math.abs(pitch) > 15 || Math.hypot(step, next-y) > model.speed * 1.04)
                           throw new AssertionError(model + " pitch step " + delta + " at " + i);
                     }
                     y = next;
                     previous = pitch;
                  }
                  count++;
               }
            }
         }
         System.out.printf(java.util.Locale.ROOT, "%s /pusk peak %.2f deg, change %.3f deg/tick%n", model.id, steepest, worst);
      }
      System.out.println("PUSK CHECK OK " + count);
   }
}
