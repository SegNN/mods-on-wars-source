package com.flpv.inbound.client.nuclear;

final class FrontMeeting {
   static final double AHEAD = 64.0;
   static final double JUMP = 64.0;
   static final int AGAIN = 1;
   static final int HEARD = 2;
   static final int HIT = 4;
   private boolean heard;
   private boolean hit;
   private double last = Double.NEGATIVE_INFINITY;
   private double lastAt = Double.NaN;
   private double lastBody = Double.NaN;

   int tick(double var1, double var3, double var5, boolean var7) {
      double var8 = Double.isInfinite(this.last) ? 0.0 : var1 - this.last;
      double var10 = !Double.isNaN(var5) && (var7 || Math.abs(var3 - var5) <= var8) ? var5 : var3;
      byte var12 = 0;
      if (this.heard && var1 < var10 - 64.0) {
         this.heard = false;
         var12 |= 1;
      }

      if (!this.heard && var1 >= var10) {
         this.heard = true;
         if (this.passed(var10, this.lastAt)) {
            var12 |= 2;
         }
      }

      if (!this.hit && var5 <= var1 && this.passed(var5, this.lastBody)) {
         this.hit = true;
         var12 |= 4;
      }

      this.last = var1;
      this.lastAt = var10;
      this.lastBody = var5;
      return var12;
   }

   private boolean passed(double var1, double var3) {
      return this.last < var1 || this.last < var3 && Math.abs(var1 - var3) <= 64.0;
   }

   boolean heard() {
      return this.heard;
   }
}
