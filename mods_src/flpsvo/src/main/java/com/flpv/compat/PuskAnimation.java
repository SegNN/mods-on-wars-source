package com.flpv.compat;

/** A fixed Minecraft animation shared by distant pictures and loaded entities. */
final class PuskAnimation {
   final int ticks;
   private final double span;
   private final double fade;
   private double lift;
   private double liftRate;

   PuskAnimation(double span, double speed, double height) {
      this.ticks = Math.max(1, (int)Math.ceil(span / speed));
      this.span = span;
      this.fade = Math.min(span, Math.max(600.0, height * 10.0));
   }

   double remaining(int tick) {
      return span * Math.max(0, ticks - tick) / ticks;
   }

   boolean cruising(int tick) {
      return remaining(tick) > fade + 250.0;
   }

   // Ease out of level flight. The last frames have an almost constant pitch.
   double height(int tick, double initial, double extra) {
      double wanted = Math.min(0.28, Math.max(0.0, (extra - lift) * 0.06));
      liftRate += Math.max(-0.012, Math.min(0.012, wanted - liftRate));
      lift += liftRate;
      double t = Math.max(0.0, 1.0 - remaining(tick) / fade);
      return (initial + lift) * (1.0 - t * t * t * (2.0 - t));
   }
}
