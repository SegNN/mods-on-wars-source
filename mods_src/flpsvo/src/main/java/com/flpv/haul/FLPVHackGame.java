package com.flpv.haul;

public final class FLPVHackGame {
   public static final int MIN_PRESS_GAP_MS = 120;
   public static final int MAX_PRESSES = 64;
   public static final int GRACE_MS = 450;
   public static final int HACK_BEGIN = 0;
   public static final int HACK_PRESS = 1;
   public static final int HACK_CANCEL = 2;
   public static final int HACK_PLAY = 0;
   public static final int HACK_WON = 1;
   public static final int HACK_LOST = 2;
   public static final int HACK_VOID = 3;

   private FLPVHackGame() {
   }

   private static long mix(long var0, int var2) {
      long var3 = var0 + -7046029254386353131L * (var2 + 1L);
      var3 = (var3 ^ var3 >>> 30) * -4658895280553007687L;
      var3 = (var3 ^ var3 >>> 27) * -7723592293110705685L;
      return var3 ^ var3 >>> 31;
   }

   private static float angleFrom(long var0) {
      return (float)((var0 >>> 11) % 36000L) / 100.0F;
   }

   private static float norm(float var0) {
      float var1 = var0 % 360.0F;
      return var1 < 0.0F ? var1 + 360.0F : var1;
   }

   public static float zoneCenter(long var0, int var2) {
      return angleFrom(mix(var0, var2 + 1));
   }

   public static float zoneWidth(FLPVHackGame.Params var0, int var1) {
      return Math.max(var0.minWidthDeg(), var0.startWidthDeg() - var0.shrinkDeg() * var1);
   }

   public static float startAngle(long var0, int var2) {
      long var3 = mix(var0, 1000 + var2);
      float var5 = (float)((var3 >>> 11) % 14001L) / 100.0F - 70.0F;
      return norm(zoneCenter(var0, var2) + 180.0F + var5);
   }

   public static int direction(long var0, int var2) {
      return (mix(var0, 2000 + var2) & 1L) == 0L ? 1 : -1;
   }

   public static float speed(FLPVHackGame.Params var0, int var1) {
      return var0.speedDegPerSec() * (1.0F + var0.speedGrowth() * var1);
   }

   public static float needleAngle(long var0, FLPVHackGame.Params var2, int var3, double var4, double var6) {
      return needleAngle(var2, var3, startAngle(var0, var3), direction(var0, var3), var4, var6);
   }

   public static float needleAngle(FLPVHackGame.Params var0, int var1, float var2, int var3, double var4, double var6) {
      double var8 = Math.max(0.0, var6 - var4 - 450.0) / 1000.0;
      return norm((float)(var2 + var3 * speed(var0, var1) * var8));
   }

   public static boolean inZone(FLPVHackGame.Params var0, int var1, float var2, float var3, int var4, double var5, double var7) {
      return angleDistance(needleAngle(var0, var1, var3, var4, var5, var7), var2) <= zoneWidth(var0, var1) / 2.0F;
   }

   public static float angleDistance(float var0, float var1) {
      float var2 = Math.abs(var0 - var1) % 360.0F;
      return var2 > 180.0F ? 360.0F - var2 : var2;
   }

   public static boolean inZone(long var0, FLPVHackGame.Params var2, int var3, double var4, double var6) {
      return inZone(var2, var3, zoneCenter(var0, var3), startAngle(var0, var3), direction(var0, var3), var4, var6);
   }

   public static double nextCenterTime(long var0, FLPVHackGame.Params var2, int var3, double var4, double var6) {
      double var8 = speed(var2, var3) / 1000.0;
      double var10 = direction(var0, var3);
      double var12 = var10 * (zoneCenter(var0, var3) - startAngle(var0, var3)) % 360.0;
      if (var12 < 0.0) {
         var12 += 360.0;
      }

      double var14 = var4 + 450.0 + var12 / var8;
      double var16 = 360.0 / var8;

      while (var14 < var6) {
         var14 += var16;
      }

      return var14;
   }

   public static FLPVHackGame.Result simulate(long var0, FLPVHackGame.Params var2, int[] var3) {
      if (var3 != null && var3.length <= 64) {
         int var4 = 0;
         int var5 = var2.lives();
         int var6 = 0;
         int var7 = 0;
         double var8 = 0.0;
         long var10 = -4611686018427387904L;
         boolean var12 = false;
         boolean var13 = false;

         for (int var17 : var3) {
            if (var12 || var13 || var17 < 0 || var17 - var10 < 120L) {
               return new FLPVHackGame.Result(var12, var13, var6, var7, false);
            }

            var10 = var17;
            if (inZone(var0, var2, var4, var8, var17)) {
               var6++;
               var4++;
               var8 = var17;
               if (var4 >= var2.rounds()) {
                  var12 = true;
               }
            } else {
               var7++;
               if (--var5 <= 0) {
                  var13 = true;
               }
            }
         }

         return new FLPVHackGame.Result(var12, var13, var6, var7, true);
      } else {
         return new FLPVHackGame.Result(false, false, 0, 0, false);
      }
   }

   public record Params(int rounds, int lives, float speedDegPerSec, float startWidthDeg, float shrinkDeg, float minWidthDeg, float speedGrowth) {
   }

   public record Result(boolean won, boolean lost, int hits, int misses, boolean valid) {
   }
}
