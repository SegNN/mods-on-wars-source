package com.fullfud.fullfud.client;

public final class FpvVideoClock {
   private long lastNanos;
   private boolean initialized;
   private double seconds;

   public float advance(long nowNanos, boolean paused, double configuredScale) {
      if (this.initialized && !paused) {
         double elapsed = Math.max(0.0, (nowNanos - this.lastNanos) * 1.0E-9);
         double speed = Double.isFinite(configuredScale) ? Math.max(0.0, Math.min(1.0, configuredScale)) / 0.02 : 1.0;
         this.seconds += elapsed * speed;
      }

      this.lastNanos = nowNanos;
      this.initialized = true;
      return (float)this.seconds;
   }

   public void reset() {
      this.lastNanos = 0L;
      this.initialized = false;
      this.seconds = 0.0;
   }
}
