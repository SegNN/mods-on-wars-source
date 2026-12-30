package com.flpv.economy;

import java.util.Random;

public final class FLPVRepairPuzzle {
   public static final int PALETTE = 6;
   public static final int MIN_WIRES = 4;
   public static final int MAX_WIRES = 6;
   public static final int MAX_ERRORS = 3;
   public static final int MAX_ATTEMPTS = 8;

   private FLPVRepairPuzzle() {
   }

   public static int wiresFor(int var0) {
      if (var0 >= 5) {
         return 6;
      } else {
         return var0 >= 3 ? 5 : 4;
      }
   }

   private static long mix(long var0, int var2) {
      long var3 = var0 + -7046029254386353131L * (var2 + 1L);
      var3 = (var3 ^ var3 >>> 30) * -4658895280553007687L;
      var3 = (var3 ^ var3 >>> 27) * -7723592293110705685L;
      return var3 ^ var3 >>> 31;
   }

   public static FLPVRepairPuzzle.Layout generate(long var0, int var2, int var3) {
      int var4 = Math.max(4, Math.min(6, var3));
      Random var5 = new Random(mix(var0, var2));
      int[] var6 = new int[6];
      int var7 = 0;

      while (var7 < 6) {
         var6[var7] = var7++;
      }

      shuffle(var6, var5);
      int[] var12 = new int[var4];
      System.arraycopy(var6, 0, var12, 0, var4);
      int[] var8 = (int[])var12.clone();

      for (int var9 = 0; var9 < 64; var9++) {
         shuffle(var8, var5);
         int var10 = 0;

         for (int var11 = 0; var11 < var4; var11++) {
            if (var8[var11] == var12[var11]) {
               var10++;
            }
         }

         if (var10 <= 1) {
            break;
         }
      }

      int[] var13 = new int[var4];

      for (int var14 = 0; var14 < var4; var14++) {
         for (int var15 = 0; var15 < var4; var15++) {
            if (var8[var15] == var12[var14]) {
               var13[var14] = var15;
               break;
            }
         }
      }

      return new FLPVRepairPuzzle.Layout(var4, var12, var8, var13);
   }

   private static void shuffle(int[] var0, Random var1) {
      for (int var2 = var0.length - 1; var2 > 0; var2--) {
         int var3 = var1.nextInt(var2 + 1);
         int var4 = var0[var2];
         var0[var2] = var0[var3];
         var0[var3] = var4;
      }
   }

   public static boolean verify(long var0, int var2, int var3, int[] var4) {
      if (var4 != null && var2 >= 0 && var2 < 8) {
         FLPVRepairPuzzle.Layout var5 = generate(var0, var2, var3);
         if (var4.length != var5.wires()) {
            return false;
         } else {
            boolean[] var6 = new boolean[var5.wires()];

            for (int var7 = 0; var7 < var4.length; var7++) {
               int var8 = var4[var7];
               if (var8 < 0 || var8 >= var5.wires() || var6[var8]) {
                  return false;
               }

               var6[var8] = true;
               if (var5.target()[var7] != var8) {
                  return false;
               }
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public static long minSolveMs(int var0) {
      return 250L * var0;
   }

   public record Layout(int wires, int[] leftColor, int[] rightColor, int[] target) {
   }
}
