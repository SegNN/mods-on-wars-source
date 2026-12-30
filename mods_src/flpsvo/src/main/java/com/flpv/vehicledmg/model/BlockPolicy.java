package com.flpv.vehicledmg.model;

public final class BlockPolicy {
   private BlockPolicy() {
   }

   public static boolean stripBlocks(VehicleDamageConfig.Blocks var0, boolean var1, boolean var2, boolean var3) {
      boolean var4 = var0 != null && var0.vehicleBlastsBreakBlocks;
      if (!var1) {
         return var3 ? !var4 : false;
      } else {
         return !var4 || !var2;
      }
   }

   public static boolean wreckBlastBreaksBlocks(VehicleDamageConfig.Blocks var0, ExplosionSpec var1) {
      return var0 != null && var0.vehicleBlastsBreakBlocks && var1 != null && var1.breakBlocks;
   }
}
