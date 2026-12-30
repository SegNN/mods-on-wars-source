package com.flpv.inbound.nuclear.world;

final class SettleWindow {
   private int target = 8;

   int limit(long var1, int var3) {
      long var4 = Math.max(1048576L, var3 * 256L * 4L * 2L);
      int var6 = (int)Math.min(2048L, Math.max(0L, var1) / var4);
      this.target = Math.min(this.target, Math.max(1, var6));
      return Math.min(this.target, var6);
   }

   void adapt(double var1, double var3, boolean var5, boolean var6) {
      double var7 = 50.0 - var3;
      if (!var6 || var1 > var7 + 5.0 || !var5) {
         this.target = Math.max(1, this.target - Math.max(1, this.target / 4));
      } else if (var1 < var7 - 5.0) {
         this.target = Math.min(2048, this.target + Math.max(1, this.target / 4));
      }
   }
}
