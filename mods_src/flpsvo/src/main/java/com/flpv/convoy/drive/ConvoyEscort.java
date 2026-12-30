package com.flpv.convoy.drive;

final class ConvoyEscort {
   static final double LAT_ACCEL = 6.0;
   static final double MIN_SPEED = 5.0;
   static final double WEAVE_RATE = 0.21;
   ConvoyEscort.Mode mode = ConvoyEscort.Mode.NONE;
   long seenAt;
   long jinkAt;
   long modeAt;
   long cooldownUntil;
   long avoidUntil;
   long reloadSince;
   double phi;
   double radius = 40.0;
   double speedK = 1.0;
   double weaveAmp;
   double weavePhase;
   double ex;
   double ez;
   boolean haveEnemy;
   boolean pending;
   double tx;
   double tz;
   double s = Double.NaN;
   double blockDist = 1.0E9;
   boolean groundBad;
   double stillT;
   double anchorX = Double.NaN;
   double anchorZ;
   final LongitudinalControl lon = new LongitudinalControl();
   final PurePursuit.SteerFilter filter = new PurePursuit.SteerFilter();
   private long rng;

   ConvoyEscort(long var1) {
      this.rng = var1 * -7046029254386353131L + 2685821657736338717L;
      if (this.rng == 0L) {
         this.rng = 88172645463325252L;
      }
   }

   double rnd() {
      this.rng = this.rng ^ this.rng << 13;
      this.rng = this.rng ^ this.rng >>> 7;
      this.rng = this.rng ^ this.rng << 17;
      return (this.rng >>> 11 & 9007199254740991L) / 9.007199E15F;
   }

   private double enemySide(double var1, double var3, double var5) {
      if (!this.haveEnemy) {
         return 1.0;
      } else {
         double var7 = Math.cos(var5) * (this.ez - var3) - Math.sin(var5) * (this.ex - var1);
         return var7 >= 0.0 ? 1.0 : -1.0;
      }
   }

   void reroll(long var1, int var3, int var4, int var5, double var6, double var8, double var10) {
      this.radius = var4 + this.rnd() * Math.max(0, var5 - var4);
      double var12 = this.enemySide(var6, var8, var10);
      double var14 = this.rnd() < 0.7 ? (this.rnd() * 2.0 - 1.0) * 0.6 : (this.rnd() < 0.5 ? 1.0 : -1.0) * (0.9 + 1.0 * this.rnd());
      this.phi = var10 + var12 * ((Math.PI / 2) - var14);
      this.speedK = 0.8 + 0.4 * this.rnd();
      this.weaveAmp = 4.0 + 6.0 * this.rnd();
      this.weavePhase = this.rnd() * 2.0 * Math.PI;
      this.jinkAt = var1 + Math.max(10L, (long)(var3 * (0.5 + this.rnd())));
   }

   void begin(ConvoyEscort.Mode var1, long var2) {
      this.mode = var1;
      this.modeAt = var2;
      this.stillT = 0.0;
      this.anchorX = Double.NaN;
      this.pending = false;
      this.avoidUntil = 0L;
   }

   void aimCombat(long var1, double var3, double var5, double var7, double var9, double var11, int var13, int var14, int var15) {
      if (var1 >= this.jinkAt) {
         this.reroll(var1, var13, var14, var15, var7, var9, var11);
      }

      this.tx = var7 + Math.cos(this.phi) * this.radius;
      this.tz = var9 + Math.sin(this.phi) * this.radius;
      this.weave(var1, var3, var5);
   }

   void aimRetreat(long var1, double var3, double var5, double var7, double var9, double var11, double var13, double var15, double var17, int var19) {
      if (var1 >= this.jinkAt) {
         this.phi = (this.rnd() * 2.0 - 1.0) * 0.12;
         this.weaveAmp = 4.0 + 6.0 * this.rnd();
         this.weavePhase = this.rnd() * 2.0 * Math.PI;
         this.speedK = 0.8 + 0.4 * this.rnd();
         this.jinkAt = var1 + Math.max(10L, (long)(var19 * (0.5 + this.rnd())));
      }

      double var20 = this.enemySide(var7, var9, var15);
      double var22 = Math.cos(var15);
      double var24 = Math.sin(var15);
      double var26 = -var24 * var20;
      double var28 = var22 * var20;
      double var30 = -(0.25 + this.phi) * var17;
      double var32 = -0.1 * var17;
      this.tx = var11 + var22 * var30 + var26 * var32;
      this.tz = var13 + var24 * var30 + var28 * var32;
      this.weave(var1, var3, var5);
   }

   private void weave(long var1, double var3, double var5) {
      double var7 = this.tx - var3;
      double var9 = this.tz - var5;
      double var11 = Math.hypot(var7, var9);
      if (!(var11 < 1.0)) {
         double var13 = this.weaveAmp * Math.sin((var1 - this.modeAt) * 0.21 + this.weavePhase) * Math.min(1.0, var11 / 20.0);
         this.tx += -var9 / var11 * var13;
         this.tz += var7 / var11 * var13;
      }
   }

   static double turnSpeed(double var0) {
      return Math.max(4.5, Math.sqrt(6.0 / Math.max(var0, 0.005)));
   }

   static enum Mode {
      NONE,
      COMBAT,
      RETREAT,
      RETURN;
   }
}
