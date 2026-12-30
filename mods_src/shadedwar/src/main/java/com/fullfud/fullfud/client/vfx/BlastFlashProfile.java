package com.fullfud.fullfud.client.vfx;

public record BlastFlashProfile(float chargeKg) {
   public BlastFlashProfile(float chargeKg) {
      chargeKg = Float.isFinite(chargeKg) ? Math.max(1.0F, Math.min(1000.0F, chargeKg)) : 1.0F;
      this.chargeKg = chargeKg;
   }

   private float sizeLog() {
      return (float)Math.log10(this.chargeKg);
   }

   public float whiteHoldSeconds() {
      return 0.025F + 0.01F * this.sizeLog();
   }

   public float durationSeconds() {
      return 0.45F + 0.2F * this.sizeLog();
   }

   public float nearDistance() {
      return 14.0F * (float)Math.cbrt(this.chargeKg / 5.0F);
   }

   public float farDistance() {
      return Math.min(256.0F, 60.0F * (float)Math.cbrt(this.chargeKg / 5.0F));
   }

   public float sourceVisibilityDistance() {
      return Math.min(4096.0F, 768.0F * (float)Math.cbrt(this.chargeKg / 5.0F));
   }

   public float sourceRadius(float seconds) {
      float scale = (float)Math.cbrt(this.chargeKg / 5.0F);
      return (2.0F + 2.5F * smooth(0.0F, 0.16F, seconds)) * scale;
   }

   public float sourceGlow(float seconds) {
      return 1.21F * this.lightEnvelope(seconds);
   }

   public float sourceGlareRadius(float seconds) {
      return this.sourceRadius(seconds) * 1.78F;
   }

   public float viewWeight(double distance, double facing) {
      if (Double.isFinite(distance) && Double.isFinite(facing) && !(distance < 0.0)) {
         float range = 1.0F - smooth(this.nearDistance(), this.farDistance(), (float)distance);
         float look = 0.12F + 0.88F * smooth(-0.15F, 0.8F, (float)facing);
         float close = 1.0F - smooth(1.0F, this.nearDistance(), (float)distance);
         return range * (look + (1.0F - look) * close);
      } else {
         return 0.0F;
      }
   }

   public float veilAlpha(float seconds) {
      if (!this.alive(seconds)) {
         return 0.0F;
      } else {
         float tail = Math.max(0.0F, seconds - this.whiteHoldSeconds());
         float recovery = 0.07F + 0.02F * this.sizeLog();
         return 0.62F
            * (float)Math.exp(-tail / recovery)
            * (1.0F - smooth(Math.min(0.65F, this.durationSeconds() * 0.6F), Math.min(1.35F, this.durationSeconds()), seconds));
      }
   }

   public float lightEnvelope(float seconds) {
      if (!this.alive(seconds)) {
         return 0.0F;
      } else {
         float tail = Math.max(0.0F, seconds - this.whiteHoldSeconds());
         return (float)Math.exp(-tail / (0.045F + 0.018F * this.sizeLog())) * (1.0F - smooth(this.durationSeconds() * 0.6F, this.durationSeconds(), seconds));
      }
   }

   public float green(float seconds) {
      return 0.98F - 0.56F * smooth(this.whiteHoldSeconds(), 0.21F, seconds);
   }

   public float blue(float seconds) {
      return 0.92F - 0.82F * smooth(this.whiteHoldSeconds(), 0.16F, seconds);
   }

   private boolean alive(float seconds) {
      return Float.isFinite(seconds) && seconds >= 0.0F && seconds < this.durationSeconds();
   }

   private static float smooth(float from, float to, float value) {
      float t = Math.max(0.0F, Math.min(1.0F, (value - from) / Math.max(0.001F, to - from)));
      return t * t * (3.0F - 2.0F * t);
   }

   public static final class Exposure {
      private float peak;

      public float observe(float visibleWeight) {
         if (Float.isFinite(visibleWeight)) {
            this.peak = Math.max(this.peak, Math.max(0.0F, Math.min(1.0F, visibleWeight)));
         }

         return this.peak;
      }
   }
}
