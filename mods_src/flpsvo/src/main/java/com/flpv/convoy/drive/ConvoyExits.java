package com.flpv.convoy.drive;

import com.flpv.convoy.bot.ConvoyBotEntity;
import com.flpv.convoy.bot.ConvoyLineOfFire;
import com.flpv.ivf.IvfFleet;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

final class ConvoyExits {
   static final double MIN_APART = 1.5;
   static final double EXIT_CLEARANCE = 2.5;
   private static final double LAST_RESORT_CLEARANCE = 1.2;

   private ConvoyExits() {
   }

   static void place(ServerLevel var0, Entity var1, ConvoyBotEntity var2, List<double[]> var3) {
      double[] var4 = hull(var1);
      double var5 = var4[0] * 0.5;
      double var7 = var4[2] * 0.5;
      int var9 = Math.max(0, var2.seatIndex());
      boolean var10 = var9 % 2 == 0;
      int var11 = var9 / 2;
      float var12 = IvfFleet.headingYawFast(var1);
      double var13 = Math.toRadians(Float.isNaN(var12) ? var1.getYRot() : var12);
      double var15 = Math.cos(var13);
      double var17 = Math.sin(var13);
      double var19 = -Math.sin(var13);
      double var21 = Math.cos(var13);
      double var23 = var1.getX();
      double var25 = var1.getZ();
      double var27 = var1.getY();
      double var29 = Math.max(-var7 + 0.6, Math.min(var7 - 0.6, var7 * 0.3 - var11 * 1.7));
      double var31 = (var10 ? 1.0 : -1.0) * (var5 + 2.5);
      ArrayList<double[]> var33 = new ArrayList<>();
      var33.add(new double[]{var23 + var15 * var31 + var19 * var29, var25 + var17 * var31 + var21 * var29});
      var33.add(new double[]{var23 + var15 * var31 + var19 * (var29 + 1.7), var25 + var17 * var31 + var21 * (var29 + 1.7)});
      var33.add(new double[]{var23 + var15 * var31 + var19 * (var29 - 1.7), var25 + var17 * var31 + var21 * (var29 - 1.7)});
      double var34 = Math.max(var5, var7);
      double var36 = Math.toRadians(var9 * 67.5 + (var10 ? 90.0 : -90.0));

      for (int var38 = 0; var38 < 4; var38++) {
         double var39 = var34 + 2.5 + var38 * 0.85;

         for (int var41 = 0; var41 < 12; var41++) {
            double var42 = var13 + var36 + var41 * (Math.PI / 6);
            var33.add(new double[]{var23 + Math.cos(var42) * var39, var25 + Math.sin(var42) * var39});
         }
      }

      double[] var49 = (double[])var33.get(0);

      for (int var50 = 1; var50 <= 6; var50++) {
         for (int var40 = -var50; var40 <= var50; var40++) {
            for (int var53 = -var50; var53 <= var50; var53++) {
               if (Math.max(Math.abs(var40), Math.abs(var53)) == var50) {
                  var33.add(new double[]{var49[0] + var40 * 1.0, var49[1] + var53 * 1.0});
               }
            }
         }
      }

      List var51 = ConvoyLineOfFire.hullsNear(var0, new AABB(var23 - 30.0, var27 - 8.0, var25 - 30.0, var23 + 30.0, var27 + 10.0, var25 + 30.0));

      for (double var43 : new double[]{2.45, 1.2}) {
         for (double[] var46 : var33) {
            if (apart(var3, var46[0], var46[1]) && !(ConvoyLineOfFire.clearance(var51, var46[0], var27, var46[1]) < var43)) {
               double var47 = floor(var0, var2, var46[0], var46[1], var27);
               if (!Double.isNaN(var47)) {
                  put(var2, var46[0], var47, var46[1], var13);
                  var3.add(new double[]{var46[0], var46[1]});
                  return;
               }
            }
         }
      }

      var3.add(new double[]{var2.getX(), var2.getZ()});
   }

   private static void put(ConvoyBotEntity var0, double var1, double var3, double var5, double var7) {
      var0.getNavigation().stop();
      var0.setDeltaMovement(0.0, 0.0, 0.0);
      var0.moveTo(var1, var3, var5, (float)Math.toDegrees(var7), 0.0F);
      var0.setYHeadRot(var0.getYRot());
   }

   private static boolean apart(List<double[]> var0, double var1, double var3) {
      for (double[] var6 : var0) {
         double var7 = var6[0] - var1;
         double var9 = var6[1] - var3;
         if (var7 * var7 + var9 * var9 < 2.25) {
            return false;
         }
      }

      return true;
   }

   private static double floor(ServerLevel var0, ConvoyBotEntity var1, double var2, double var4, double var6) {
      if (var0.getChunkSource().getChunkNow((int)Math.floor(var2) >> 4, (int)Math.floor(var4) >> 4) == null) {
         return Double.NaN;
      } else {
         int var8 = (int)Math.floor(var2);
         int var9 = (int)Math.floor(var4);
         int var10 = (int)Math.floor(var6) + 2;
         int var11 = (int)Math.floor(var6) - 4;

         for (int var12 = var10; var12 >= var11; var12--) {
            BlockPos var13 = new BlockPos(var8, var12 - 1, var9);
            if (!var0.getBlockState(var13).getCollisionShape(var0, var13).isEmpty()) {
               double var14 = var13.getY() + var0.getBlockState(var13).getCollisionShape(var0, var13).max(Axis.Y);
               AABB var16 = var1.getType().getDimensions().makeBoundingBox(var2, var14, var4);
               if (var0.noCollision(var1, var16)) {
                  return var14;
               }

               return Double.NaN;
            }
         }

         return Double.NaN;
      }
   }

   private static double[] hull(Entity var0) {
      String var1 = IvfFleet.modelId(var0);
      return var1 != null && !var1.isEmpty() ? IvfFleet.size(var1) : new double[]{3.0, 3.0, 6.0};
   }
}
