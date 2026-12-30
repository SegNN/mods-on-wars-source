package com.flpv.inbound.client.fx;

import com.flpv.inbound.nuclear.model.FuelPool;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class FuelBurn {
   final int id;
   final FuelPool law;
   private final double[] outs;
   private List<BlockPos> cells = List.of();
   private long smothered;
   private Vec3 centre = Vec3.ZERO;

   FuelBurn(int var1, FuelPool var2, int var3, List<BlockPos> var4, long var5) {
      this.id = var1;
      this.law = var2;
      this.outs = new double[Math.max(1, var3)];

      for (int var7 = 0; var7 < this.outs.length; var7++) {
         this.outs[var7] = var2.cellSeconds(var7, this.outs.length);
      }

      this.update(var4, var5);
   }

   public static FuelBurn at(FuelPool var0, BlockPos var1) {
      return new FuelBurn(-1, var0, var0.cells(), List.of(var1), 0L);
   }

   void update(List<BlockPos> var1, long var2) {
      this.cells = List.copyOf(var1);
      this.smothered = var2;
      double var4 = 0.0;
      double var6 = 0.0;
      double var8 = 0.0;
      int var10 = 0;

      for (BlockPos var12 : this.live()) {
         var4 += var12.getX() + 0.5;
         var6 += var12.getY();
         var8 += var12.getZ() + 0.5;
         var10++;
      }

      if (var10 > 0) {
         this.centre = new Vec3(var4 / var10, var6 / var10, var8 / var10);
      }
   }

   List<BlockPos> live() {
      ArrayList var1 = new ArrayList(this.cells.size());

      for (int var2 = 0; var2 < this.cells.size(); var2++) {
         if ((this.smothered >>> var2 & 1L) == 0L) {
            var1.add(this.cells.get(var2));
         }
      }

      return var1;
   }

   public FuelPool law() {
      return this.law;
   }

   public Vec3 centre() {
      return this.centre;
   }

   public double share(double var1) {
      double var3 = this.law.share(var1);
      if (!(var3 <= 0.0) && this.smothered != 0L) {
         int var5 = 0;
         int var6 = 0;

         for (int var7 = 0; var7 < this.outs.length; var7++) {
            if (!(this.outs[var7] <= var1)) {
               var5++;
               if ((this.smothered >>> var7 & 1L) == 0L) {
                  var6++;
               }
            }
         }

         return var5 == 0 ? 0.0 : var3 * var6 / var5;
      } else {
         return var3;
      }
   }
}
