package com.fpsvo.client;

import com.fpsvo.SvoConfig;
import java.awt.Color;
import java.util.Arrays;

public final class WinterColors {
   private static final int SIZE = 1024;
   private static final long[] CACHE = new long[1024];
   private static volatile SvoConfig.Data cachedFor;

   private WinterColors() {
   }

   public static int grass(int var0) {
      SvoConfig.Data var1 = SvoConfig.C;
      return grade(var0, var1.grassOverlayRgb, 0);
   }

   public static int foliage(int var0) {
      SvoConfig.Data var1 = SvoConfig.C;
      return grade(var0, var1.foliageOverlayRgb, 1);
   }

   public static int water(int var0) {
      SvoConfig.Data var1 = SvoConfig.C;
      return var1.winter && !(var1.waterMix <= 0.0F) ? mix(var0, var1.waterRgb, var1.waterMix) : var0;
   }

   private static int grade(int var0, int var1, int var2) {
      SvoConfig.Data var3 = SvoConfig.C;
      float var4 = var3.winter ? var3.grassTint : 0.0F;
      if (var4 <= 0.0F) {
         return var0;
      } else {
         if (cachedFor != var3) {
            Arrays.fill(CACHE, -1L);
            cachedFor = var3;
         }

         int var5 = var0 & 16777215 | var2 << 24;
         int var6 = var5 * -1640531535 >>> 22 & 1023;
         long var7 = CACHE[var6];
         if ((int)(var7 >>> 32) == var5 && var7 != -1L) {
            return (int)var7;
         } else {
            int var9 = overlay(var0 >> 16 & 0xFF, var1 >> 16 & 0xFF);
            int var10 = overlay(var0 >> 8 & 0xFF, var1 >> 8 & 0xFF);
            int var11 = overlay(var0 & 0xFF, var1 & 0xFF);
            float[] var12 = Color.RGBtoHSB(var9, var10, var11, null);
            int var13 = Color.HSBtoRGB(var12[0], var12[1] * var3.colorSaturation, Math.min(1.0F, var12[2] * var3.colorDarkness)) & 16777215;
            int var14 = mix(var0, var13, var4);
            CACHE[var6] = (long)var5 << 32 | var14 & 4294967295L;
            return var14;
         }
      }
   }

   private static int overlay(int var0, int var1) {
      return var0 < 128 ? 2 * var0 * var1 / 255 : 255 - 2 * (255 - var0) * (255 - var1) / 255;
   }

   static int mix(int var0, int var1, float var2) {
      int var3 = (int)((var0 >> 16 & 0xFF) + ((var1 >> 16 & 0xFF) - (var0 >> 16 & 0xFF)) * var2);
      int var4 = (int)((var0 >> 8 & 0xFF) + ((var1 >> 8 & 0xFF) - (var0 >> 8 & 0xFF)) * var2);
      int var5 = (int)((var0 & 0xFF) + ((var1 & 0xFF) - (var0 & 0xFF)) * var2);
      return var3 << 16 | var4 << 8 | var5;
   }
}
