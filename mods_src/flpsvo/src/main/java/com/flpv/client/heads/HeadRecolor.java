package com.flpv.client.heads;

import com.flpv.client.FLPVSkinEyes;
import com.flpv.client.look.HairStore;
import com.flpv.client.look.LookRecolor;
import com.flpv.look.LookData;
import java.util.ArrayList;
import java.util.Comparator;

public final class HeadRecolor {
   private static final double SKIN_DIST = 30.0;
   private static final double HAIR_DIST = 34.0;
   private static final double HAIR_MIN_GAP = 18.0;
   static int lastHair = -1;

   private HeadRecolor() {
   }

   public static int[] apply(int[] var0, LookData var1) {
      return apply(var0, var1, 0);
   }

   static int[] apply(int[] var0, LookData var1, int var2) {
      lastHair = -1;
      if (var0 != null && var1 != null && var1.recolours() && var0.length >= 4096) {
         int[] var3 = new int[3];
         int var4 = 0;

         for (int var5 = 11; var5 <= 12; var5++) {
            int var6 = var0[768 + var5];
            if (var6 >>> 24 == 255) {
               var3[0] += var6 & 0xFF;
               var3[1] += var6 >> 8 & 0xFF;
               var3[2] += var6 >> 16 & 0xFF;
               var4++;
            }
         }

         if (var4 == 0) {
            return var0;
         } else {
            double[] var19 = new double[]{(double)var3[0] / var4, (double)var3[1] / var4, (double)var3[2] / var4};
            ArrayList var20 = new ArrayList();

            for (int var7 = 0; var7 < 8; var7++) {
               for (int var8 = 8; var8 < 16; var8++) {
                  int var9 = var0[var7 * 64 + var8];
                  if (var9 >>> 24 == 255) {
                     var20.add(new int[]{var9 & 0xFF, var9 >> 8 & 0xFF, var9 >> 16 & 0xFF});
                  }
               }
            }

            double[] var21 = null;
            if (!var20.isEmpty()) {
               ((java.util.List<int[]>)var20).sort(Comparator.comparingInt(var0x -> var0x[0] + var0x[1] + var0x[2]));
               int[] var22 = (int[])var20.get(var20.size() / 2);
               if (dist(var22[0], var22[1], var22[2], var19) > 18.0) {
                  var21 = new double[]{var22[0], var22[1], var22[2]};
               }
            }

            byte[] var23 = new byte[var0.length];

            for (int var24 = 0; var24 < 16; var24++) {
               for (int var10 = 0; var10 < 64; var10++) {
                  int var11 = var0[var24 * 64 + var10];
                  if (var11 >>> 24 != 0) {
                     int var12 = var11 & 0xFF;
                     int var13 = var11 >> 8 & 0xFF;
                     int var14 = var11 >> 16 & 0xFF;
                     double var15 = dist(var12, var13, var14, var19);
                     double var17 = var21 == null ? 1.0E9 : dist(var12, var13, var14, var21);
                     if (var15 < 30.0 && var15 <= var17) {
                        var23[var24 * 64 + var10] = 1;
                     } else if (var17 < 34.0) {
                        var23[var24 * 64 + var10] = 2;
                     }
                  }
               }
            }

            for (int var25 = 8; var25 < 16; var25++) {
               int var27 = var0[768 + var25];
               if (var27 >>> 24 == 255) {
                  int var29 = var27 & 0xFF;
                  int var30 = var27 >> 8 & 0xFF;
                  int var31 = var27 >> 16 & 0xFF;
                  if (dist(var29, var30, var31, var19) > 30.0 && 0.299 * var29 + 0.587 * var30 + 0.114 * var31 < 170.0) {
                     var23[768 + var25] = 3;
                  }
               }
            }

            Object[] var26 = HairStore.shave(var0, var23, var1);
            int[] var28 = LookRecolor.apply(var26 == null ? var0 : (int[])var26[0], var23, var1);
            if (var28 == null) {
               return var0;
            } else {
               if (var26 != null) {
                  HairStore.lay(var28, var1, lastHair = (Integer)var26[1], var2);
               }

               if (var1.bowed()) {
                  HairStore.bow(var28, var1, var21 == null ? 3875862 : (int)var21[0] << 16 | (int)var21[1] << 8 | (int)var21[2], var2);
               }

               FLPVSkinEyes.writeAtlas(var28);
               return var28;
            }
         }
      } else {
         return var0;
      }
   }

   private static double dist(int var0, int var1, int var2, double[] var3) {
      double var4 = var0 - var3[0];
      double var6 = var1 - var3[1];
      double var8 = var2 - var3[2];
      return Math.sqrt(2.0 * var4 * var4 + 4.0 * var6 * var6 + 3.0 * var8 * var8) / 3.0;
   }
}
