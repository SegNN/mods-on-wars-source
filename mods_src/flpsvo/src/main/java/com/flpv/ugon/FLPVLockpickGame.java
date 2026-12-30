package com.flpv.ugon;

public final class FLPVLockpickGame {
   public static final int MIN_PRESS_GAP_MS = 120;
   public static final int MAX_PRESSES = 64;
   public static final int TURN_SLACK_MS = 60;

   private FLPVLockpickGame() {
   }

   public static FLPVLockpickGame.Params defaults() {
      return new FLPVLockpickGame.Params(7, 3, 2000, 0.1F, 0.18F, 0.012F, 0.12F, 350, 1800);
   }

   private static long mix(long var0, int var2) {
      long var3 = var0 + -7046029254386353131L * (var2 + 1L);
      var3 = (var3 ^ var3 >>> 30) * -4658895280553007687L;
      var3 = (var3 ^ var3 >>> 27) * -7723592293110705685L;
      return var3 ^ var3 >>> 31;
   }

   private static double unit(long var0) {
      return (var0 >>> 11) % 1000000L / 1000000.0;
   }

   public static float sweetCenter(long var0, int var2) {
      return (float)(0.18 + 0.64 * unit(mix(var0, var2 + 1)));
   }

   public static float sweetWidth(FLPVLockpickGame.Params var0, int var1) {
      return Math.max(var0.minWidth(), var0.width() - var0.shrink() * var1);
   }

   public static double period(FLPVLockpickGame.Params var0, int var1) {
      return Math.max(200.0, var0.periodMs() / (1.0 + var0.periodGrowth() * var1));
   }

   public static double startPhase(long var0, int var2) {
      double var3 = 0.07 * unit(mix(var0, 500 + var2));
      return sweetCenter(var0, var2) < 0.5F ? 0.5 + var3 : var3;
   }

   static double tri(double var0) {
      double var2 = var0 - Math.floor(var0);
      return var2 < 0.5 ? var2 * 2.0 : 2.0 - var2 * 2.0;
   }

   public static float marker(long var0, FLPVLockpickGame.Params var2, int var3, double var4, double var6) {
      return marker(var2, var3, startPhase(var0, var3), var4, var6);
   }

   public static float marker(FLPVLockpickGame.Params var0, int var1, double var2, double var4, double var6) {
      double var8 = Math.max(0.0, var6 - var4 - var0.graceMs());
      return (float)tri(var2 + var8 / period(var0, var1));
   }

   public static boolean inSweet(long var0, FLPVLockpickGame.Params var2, int var3, double var4, double var6) {
      return inSweet(var2, var3, sweetCenter(var0, var3), startPhase(var0, var3), var4, var6);
   }

   public static boolean inSweet(FLPVLockpickGame.Params var0, int var1, float var2, double var3, double var5, double var7) {
      return Math.abs(marker(var0, var1, var3, var5, var7) - var2) <= sweetWidth(var0, var1) / 2.0F;
   }

   public static int nextSweetTime(long var0, FLPVLockpickGame.Params var2, int var3, double var4, double var6) {
      double var8 = sweetCenter(var0, var3);
      double var10 = Double.MAX_VALUE;
      int var12 = -1;
      int var13 = (int)Math.ceil(Math.max(var6, var4 + var2.graceMs()));
      int var14 = var13 + (int)Math.ceil(period(var2, var3)) + 2;

      for (int var15 = var13; var15 <= var14; var15++) {
         double var16 = Math.abs(marker(var0, var2, var3, var4, var15) - var8);
         if (var16 < var10 - 1.0E-9) {
            var10 = var16;
            var12 = var15;
         }

         if (var10 < 0.004 && var16 > var10 + 0.02) {
            break;
         }
      }

      return var12;
   }

   public static FLPVLockpickGame.Result simulate(long var0, FLPVLockpickGame.Params var2, int[] var3) {
      if (var3 != null && var3.length <= 64) {
         int var4 = 0;
         int var5 = 0;
         int var6 = -1;
         double var7 = 0.0;
         long var9 = -4611686018427387904L;
         boolean var11 = false;
         boolean var12 = false;

         for (int var16 : var3) {
            if (var11 || var12 || var16 < 0 || var16 - var9 < 120L) {
               return new FLPVLockpickGame.Result(var11, var12, var4, var5, var6, false);
            }

            var9 = var16;
            if (inSweet(var0, var2, var4, var7, var16)) {
               var4++;
               var7 = var16;
               if (var4 >= var2.pins()) {
                  var11 = true;
                  var6 = var16;
               }
            } else {
               var5++;
               var7 = var16;
               if (var5 >= var2.slips()) {
                  var12 = true;
               }
            }
         }

         return new FLPVLockpickGame.Result(var11, var12, var4, var5, var6, true);
      } else {
         return new FLPVLockpickGame.Result(false, false, 0, 0, -1, false);
      }
   }

   public static boolean turnValid(FLPVLockpickGame.Params var0, FLPVLockpickGame.Result var1, int var2, int var3) {
      return var1 != null && var1.won() && var1.valid() ? var2 >= var1.doneAtMs() && var3 - var2 >= var0.turnMs() - 60 && var3 - var2 <= 600000 : false;
   }

   public record Params(int pins, int slips, int periodMs, float periodGrowth, float width, float shrink, float minWidth, int graceMs, int turnMs) {
   }

   public record Result(boolean won, boolean lost, int set, int slips, int doneAtMs, boolean valid) {
   }
}
