package com.flpv.client.guitar;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public record Tune(int[] at, byte[] pitch, byte[] force) {
   public static final int LOW = 40;
   public static final int HIGH = 88;
   static final int LONGEST = 300000;
   static final int STRINGS = 6;
   static final int QUARTER = 14;
   static final int MOST = 9000;

   public int size() {
      return this.at.length;
   }

   public int length() {
      return this.at.length == 0 ? 0 : this.at[this.at.length - 1] + 1500;
   }

   static Tune of(List<int[]> var0) {
      ArrayList<int[]> var1 = new ArrayList<>(var0.size());

      for (int[] var3 : var0) {
         var1.add(new int[]{var3[0], fold(var3[1]), Math.max(1, Math.min(127, var3[2]))});
      }

      var1.sort((var0x, var1x) -> var0x[0] != var1x[0] ? Integer.compare(var0x[0], var1x[0]) : Integer.compare(var0x[1], var1x[1]));
      ArrayList<int[]> var15 = new ArrayList<>();
      int var16 = var1.isEmpty() ? 0 : ((int[])var1.get(0))[0];
      int[] var4 = new int[128];
      Arrays.fill(var4, -1000);
      int var5 = 0;

      while (var5 < var1.size() && var15.size() < 9000) {
         int var6 = ((int[])var1.get(var5))[0];
         int var7 = var5;
         if (var6 - var16 > 300000) {
            break;
         }

         ArrayList<int[]> var8;
         for (var8 = new ArrayList<>(); var7 < var1.size() && ((int[])var1.get(var7))[0] - var6 <= 15; var7++) {
            int[] var9 = (int[])var1.get(var7);
            int[] var10 = null;

            for (int[] var12 : var8) {
               if (var12[1] == var9[1]) {
                  var10 = var12;
               }
            }

            if (var10 != null) {
               var10[2] = Math.max(var10[2], var9[2]);
            } else if (var6 - var4[var9[1]] >= 35) {
               var8.add(var9);
            }
         }

         var5 = var7;
         var8.sort((var0x, var1x) -> Integer.compare(var0x[1], var1x[1]));

         while (var8.size() > 6) {
            int var20 = 1;

            for (int var22 = 2; var22 < var8.size() - 1; var22++) {
               if (((int[])var8.get(var22))[2] < ((int[])var8.get(var20))[2]) {
                  var20 = var22;
               }
            }

            var8.remove(var20);
         }

         int var21 = 0;

         for (int var23 = var15.size() - 1; var23 >= 0 && var6 - var16 - ((int[])var15.get(var23))[0] < 250; var23--) {
            var21++;
         }

         int var24 = var8.size() >= 3 ? 10 : 0;
         int var25 = var6 - var16;
         boolean var26 = var8.stream().anyMatch(var1x -> var1x[0] - var6 > 3);

         for (int var13 = 0; var13 < var8.size(); var13++) {
            int[] var14 = (int[])var8.get(var13);
            if (var21++ >= 14) {
               break;
            }

            var4[var14[1]] = var6;
            var15.add(new int[]{var26 ? var14[0] - var16 : var25 + var13 * var24, var14[1], var14[2]});
         }
      }

      var15.sort((var0x, var1x) -> Integer.compare(var0x[0], var1x[0]));
      var5 = var15.size();
      Tune var18 = new Tune(new int[var5], new byte[var5], new byte[var5]);

      for (int var19 = 0; var19 < var5; var19++) {
         var18.at[var19] = ((int[])var15.get(var19))[0];
         var18.pitch[var19] = (byte)((int[])var15.get(var19))[1];
         var18.force[var19] = (byte)((int[])var15.get(var19))[2];
      }

      return var18;
   }

   static int fold(int var0) {
      while (var0 < 40) {
         var0 += 12;
      }

      while (var0 > 88) {
         var0 -= 12;
      }

      return var0;
   }
}
