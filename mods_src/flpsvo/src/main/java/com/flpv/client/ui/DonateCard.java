package com.flpv.client.ui;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

public final class DonateCard {
   private static final int GOLD = -15043;
   private static final int LIGHT = -5720;
   private static final int DEEP = -7710192;
   private static final int[] BUTTON = new int[]{-1464022, -15043, -5720, -7710192};
   private static final int[] COIN = new int[]{5, 9, 11, 13, 13, 15, 15, 15, 15, 15, 13, 13, 11, 9, 5};

   private DonateCard() {
   }

   public static void line(GuiGraphics var0, FormattedCharSequence var1, String var2, int var3, int var4, int var5, int var6, double var7) {
      long var9 = Util.getMillis();
      byte var11 = 12;
      int var12 = var5 - 8;
      int var13 = var12 + 2;

      for (int var14 = 0; var14 < var11; var14++) {
         float var15 = (float)var14 / (var11 - 1);
         var0.fill(
            -2 + var13 * var14 / var11, var3, -2 + var13 * (var14 + 1) / var11, var4, FLPVChatLayout.alpha(mix(-228967412, -232646904, var15), var7)
         );
      }

      float var25 = (float)(var9 % 4000L) / 1100.0F;
      int var26 = var4 - var3;
      int var16 = var2.startsWith(":top") ? 0 : (var2.startsWith(":head") ? 1 : (var2.startsWith(":body") ? 2 : (var2.startsWith(":foot") ? 3 : 4)));
      if (var25 < 1.3F) {
         for (int var17 = 0; var17 < var26; var17++) {
            int var18 = Math.round(var25 * (var13 + 70)) - 20 - Math.round((var16 * var26 + var17) * 0.7F);
            clip(var0, var18, var3 + var17, var18 + 16, var3 + var17 + 1, var12, FLPVChatLayout.alpha(-3124, 0.12 * var7));
            clip(var0, var18 + 5, var3 + var17, var18 + 11, var3 + var17 + 1, var12, FLPVChatLayout.alpha(-3124, 0.22 * var7));
         }
      }

      var0.fill(-2, var3, 0, var4, FLPVChatLayout.alpha(-15043, var7));
      var0.fill(var12 - 1, var3, var12, var4, FLPVChatLayout.alpha(-7710192, var7 * 0.8));
      if (var16 == 0) {
         var0.fill(0, var3, var12, var3 + 1, FLPVChatLayout.alpha(-15043, var7 * 0.75));
         int var27 = (int)(var9 / 14L % (var13 + 50)) - 40;

         for (byte var28 = 0; var28 < 24; var28 += 4) {
            clip(var0, var27 + var28, var3, var27 + var28 + 4, var3 + 1, var12, FLPVChatLayout.alpha(-1, var7 * (var28 + 4) / 24.0));
         }

         coin(var0, var12 - 21, var3 + 4, var9 / 1000.0 * 1.8, var7);

         for (int var29 = 0; var29 < 3; var29++) {
            double var19 = (var9 / 900.0 + var29 / 3.0) % 1.0;
            double var21 = Math.sin(var19 * Math.PI) * var7;
            int var23 = var12 - 25 + var29 * 11;
            int var24 = var3 + (var29 == 1 ? 21 : 5 + var29 * 4);
            if (!(var21 < 0.05)) {
               var0.fill(var23 - 1, var24, var23 + 2, var24 + 1, FLPVChatLayout.alpha(-5720, var21));
               var0.fill(var23, var24 - 1, var23 + 1, var24 + 2, FLPVChatLayout.alpha(-5720, var21));
            }
         }
      }

      if (var16 == 4) {
         var0.fill(0, var4 - 1, var12, var4, FLPVChatLayout.alpha(-15043, var7 * 0.75));
      }

      if (var16 == 3) {
         buttons(var0, var1, var3, var4 + 2, var9, var7, BUTTON);
      }
   }

   static void buttons(GuiGraphics var0, FormattedCharSequence var1, int var2, int var3, long var4, double var6, int[] var8) {
      Font var9 = Minecraft.getInstance().font;
      float[] var10 = new float[]{0.0F, -1.0F};
      boolean[] var11 = new boolean[]{true};
      float var12 = 0.5F + 0.5F * Mth.sin((float)var4 / 260.0F);
      var1.accept((var10x, var11x, var12x) -> {
         boolean var13 = var11[0] && var12x == 32 && var11x.isEmpty();
         var11[0] = false;
         if (var13) {
            return true;
         } else {
            String var14 = var11x.getInsertion();
            boolean var15 = var14 != null && var14.endsWith(":btn");
            if (var15 && var10[1] < 0.0F) {
               var10[1] = var10[0];
            }

            if (!var15 && var10[1] >= 0.0F) {
               button(var0, var10[1], var10[0], var2, var3, var12, var6, var8);
               var10[1] = -1.0F;
            }

            var10[0] += var9.getSplitter().stringWidth(FormattedCharSequence.codepoint(var12x, var11x));
            return true;
         }
      });
      if (var10[1] >= 0.0F) {
         button(var0, var10[1], var10[0], var2, var3, var12, var6, var8);
      }
   }

   private static void button(GuiGraphics var0, float var1, float var2, int var3, int var4, float var5, double var6, int[] var8) {
      int var9 = Mth.floor(var1) - 2;
      int var10 = Mth.ceil(var2) + 1;
      var0.fill(var9 - 1, var3, var10 + 1, var4, FLPVChatLayout.alpha(var8[2], var6 * (0.15 + 0.35 * var5)));
      var0.fill(var9, var3, var10, var4, FLPVChatLayout.alpha(mix(var8[0], var8[1], var5), var6));
      var0.fill(var9, var3, var10, var3 + 1, FLPVChatLayout.alpha(var8[2], var6));
      var0.fill(var9, var4 - 1, var10, var4, FLPVChatLayout.alpha(var8[3], var6));
   }

   private static void coin(GuiGraphics var0, int var1, int var2, double var3, double var5) {
      double var7 = Math.cos(var3);
      double var9 = Math.max(0.14, Math.abs(var7));
      int var11 = COIN.length;

      for (int var12 = 0; var12 < var11; var12++) {
         int var13 = Math.max(2, (int)Math.round(COIN[var12] * var9));
         int var14 = var1 + (var11 - var13) / 2;
         int var15 = var14 + var13;
         var0.fill(var14, var2 + var12, var15, var2 + var12 + 1, FLPVChatLayout.alpha(var12 != 0 && var12 != var11 - 1 ? -3569124 : -7710192, var5));
         if (var12 > 0 && var12 < var11 - 1 && var13 > 3) {
            var0.fill(
               var14 + 1, var2 + var12, var15 - 1, var2 + var12 + 1, FLPVChatLayout.alpha(var12 == 1 ? -5720 : (var7 > 0.0 ? -15043 : -1464022), var5)
            );
         }

         if (var12 > 2 && var12 < 8 && var13 > 6) {
            var0.fill(var14 + 2, var2 + var12, var14 + 3, var2 + var12 + 1, FLPVChatLayout.alpha(-2344, var5));
         }
      }

      if (var9 > 0.8) {
         int var16 = FLPVChatLayout.alpha(-7710192, var5);
         int var17 = var1 + 4;
         int var18 = var1 + 8;
         int var19 = var2 + 5;
         var0.fill(var17, var19, var17 + 1, var19 + 5, var16);
         var0.fill(var17 + 1, var19, var17 + 3, var19 + 1, var16);
         var0.fill(var17 + 1, var19 + 2, var17 + 2, var19 + 3, var16);
         var0.fill(var18, var19, var18 + 1, var19 + 5, var16);
         var0.fill(var18 + 1, var19, var18 + 3, var19 + 1, var16);
         var0.fill(var18 + 2, var19 + 1, var18 + 3, var19 + 2, var16);
         var0.fill(var18 + 1, var19 + 2, var18 + 3, var19 + 3, var16);
      }
   }

   static void clip(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      var1 = Math.max(-2, var1);
      var3 = Math.min(var5, var3);
      if (var3 > var1) {
         var0.fill(var1, var2, var3, var4, var6);
      }
   }

   static int mix(int var0, int var1, float var2) {
      int var3 = 0;

      for (byte var4 = 0; var4 < 32; var4 += 8) {
         var3 |= Math.round(Mth.lerp(var2, var0 >>> var4 & 0xFF, var1 >>> var4 & 0xFF)) << var4;
      }

      return var3;
   }
}
