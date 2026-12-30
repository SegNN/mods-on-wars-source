package com.flpv.economy;

public final class FLPVShiftMotion {
   public static final float TAU = (float) (Math.PI * 2);

   private FLPVShiftMotion() {
   }

   public static final class Budget {
      private float tokens;
      private float pending;

      public void restart() {
         this.tokens = 0.0F;
         this.pending = 0.0F;
      }

      public void tick(float var1, float var2, float var3) {
         float var4 = Math.max(1.0F, var2);
         this.tokens = Math.min(Math.max(0.0F, var3) / var4, this.tokens + var1 / var4);
      }

      public float spend(float var1, float var2) {
         float var3 = this.pending + Math.max(0.0F, var1);
         float var4 = Math.min(var3, this.tokens);
         this.pending = Math.min(Math.max(0.0F, var2), var3 - var4);
         this.tokens -= var4;
         return var4;
      }

      public float tokens() {
         return this.tokens;
      }
   }

   public static final class Orbit {
      private static final float MAX_STEP = 1.5F;
      private static final float RESTART = 1.2F;
      private boolean has;
      private float last;
      private float acc;
      private float peak;
      private float total;

      public void lose() {
         this.has = false;
      }

      public void reset() {
         this.has = false;
         this.acc = 0.0F;
         this.peak = 0.0F;
         this.total = 0.0F;
      }

      public float total() {
         return this.total;
      }

      public float turns() {
         return this.total / (float) (Math.PI * 2);
      }

      public float feed(float var1, float var2, float var3, float var4, float var5, float var6) {
         float var7 = var3 - var1;
         float var8 = var4 - var2;
         float var9 = (float)Math.sqrt(var7 * var7 + var8 * var8);
         if (!(var9 < var5) && !(var9 > var6)) {
            float var10 = (float)Math.atan2(var8, var7);
            if (!this.has) {
               this.has = true;
               this.last = var10;
               return 0.0F;
            } else {
               float var11 = var10 - this.last;
               if (var11 > Math.PI) {
                  var11 -= (float) (Math.PI * 2);
               } else if (var11 < -Math.PI) {
                  var11 += (float) (Math.PI * 2);
               }

               this.last = var10;
               if (Math.abs(var11) > 1.5F) {
                  return 0.0F;
               } else {
                  this.acc += var11;
                  float var12 = 0.0F;
                  if (this.peak == 0.0F) {
                     this.peak = this.acc;
                     var12 = Math.abs(this.acc);
                  } else if (this.acc > 0.0F == this.peak > 0.0F && Math.abs(this.acc) > Math.abs(this.peak)) {
                     var12 = Math.abs(this.acc) - Math.abs(this.peak);
                     this.peak = this.acc;
                  } else {
                     float var13 = this.peak > 0.0F ? this.peak - this.acc : this.acc - this.peak;
                     if (var13 > 1.2F) {
                        this.acc = 0.0F;
                        this.peak = 0.0F;
                     }
                  }

                  this.total += var12;
                  return var12;
               }
            }
         } else {
            this.has = false;
            return 0.0F;
         }
      }
   }

   public static final class Strokes {
      private boolean has;
      private float lo;
      private float hi;
      private float far;
      private float prev;
      private int dir;
      private int count;

      public int count() {
         return this.count;
      }

      public void reset() {
         this.has = false;
         this.dir = 0;
         this.count = 0;
         this.prev = 0.0F;
      }

      public void lose() {
         this.has = false;
         this.dir = 0;
      }

      public float feed(float var1, float var2) {
         float var3 = Math.max(1.0F, var2);
         if (!this.has) {
            this.has = true;
            this.lo = var1;
            this.hi = var1;
            this.far = var1;
            this.dir = 0;
            return 0.0F;
         } else {
            float var4;
            if (this.dir == 0) {
               this.lo = Math.min(this.lo, var1);
               this.hi = Math.max(this.hi, var1);
               if (this.hi - this.lo >= var3) {
                  this.dir = var1 - this.lo >= this.hi - var1 ? 1 : -1;
                  this.far = var1;
                  this.count++;
                  var4 = 0.0F;
               } else {
                  var4 = (this.hi - this.lo) / var3;
               }
            } else {
               if ((var1 - this.far) * this.dir > 0.0F) {
                  this.far = var1;
               }

               float var5 = (this.far - var1) * this.dir;
               if (var5 >= var3) {
                  this.dir = -this.dir;
                  this.far = var1;
                  this.count++;
                  var4 = 0.0F;
               } else {
                  var4 = Math.max(0.0F, var5) / var3;
               }
            }

            float var7 = this.count + Math.min(1.0F, var4);
            float var6 = Math.max(0.0F, var7 - this.prev);
            if (var7 > this.prev) {
               this.prev = var7;
            }

            return var6;
         }
      }
   }
}
