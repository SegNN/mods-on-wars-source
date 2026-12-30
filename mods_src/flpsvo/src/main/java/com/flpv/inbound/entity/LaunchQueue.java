package com.flpv.inbound.entity;

public final class LaunchQueue {
   static final int SETTLE_TICKS = 20;
   private long[] slotFreeAt = new long[0];
   private long lastStart = -4611686018427387904L;

   public int[] reserve(LauncherRack var1, long var2, long var4, int var6, int var7) {
      if (this.slotFreeAt.length != var1.slots()) {
         this.slotFreeAt = new long[var1.slots()];
      }

      int var8 = 0;

      for (int var9 = 1; var9 < this.slotFreeAt.length; var9++) {
         if (this.slotFreeAt[var9] < this.slotFreeAt[var8]) {
            var8 = var9;
         }
      }

      long var11 = Math.max(var2 + var6, Math.max(this.slotFreeAt[var8], var4));
      var11 = Math.max(var11, this.lastStart + var1.spacing());
      this.lastStart = var11;
      this.slotFreeAt[var8] = var11 + var7;
      return new int[]{var8, (int)(var11 - var2)};
   }

   public boolean silent(long var1) {
      return var1 >= this.lastStart + 20L;
   }
}
