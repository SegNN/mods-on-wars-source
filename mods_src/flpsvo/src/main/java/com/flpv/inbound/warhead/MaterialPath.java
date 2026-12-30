package com.flpv.inbound.warhead;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class MaterialPath {
   private MaterialPath() {
   }

   public static double inside(VoxelShape var0, BlockPos var1, Vec3 var2, Vec3 var3, double var4) {
      if (var0.isEmpty()) {
         return 0.0;
      } else {
         double var6 = 0.0;

         for (AABB var9 : var0.toAabbs()) {
            AABB var10 = var9.move(var1);
            double var11 = 0.0;
            double var13 = var4;
            double[] var15 = new double[]{var2.x, var2.y, var2.z};
            double[] var16 = new double[]{var3.x, var3.y, var3.z};
            double[] var17 = new double[]{var10.minX, var10.minY, var10.minZ};
            double[] var18 = new double[]{var10.maxX, var10.maxY, var10.maxZ};

            for (int var19 = 0; var19 < 3 && var11 < var13; var19++) {
               if (Math.abs(var16[var19]) < 1.0E-12) {
                  if (var15[var19] < var17[var19] || var15[var19] > var18[var19]) {
                     var13 = var11;
                  }
               } else {
                  double var20 = (var17[var19] - var15[var19]) / var16[var19];
                  double var22 = (var18[var19] - var15[var19]) / var16[var19];
                  var11 = Math.max(var11, Math.min(var20, var22));
                  var13 = Math.min(var13, Math.max(var20, var22));
               }
            }

            if (var13 > var11) {
               var6 += var13 - var11;
            }
         }

         return Math.min(var4, var6);
      }
   }
}
