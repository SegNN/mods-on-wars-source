package com.flpv.client.ui;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

public final class PassCard {
   private static final int ICE = -6303510;
   private static final int PALE = -1771777;
   private static final int DEEP = -13871506;
   private static final int[] BUTTON = new int[]{-3295602, -1320004, -3108, -8492470};
   private static final int[] SHIELD = new int[]{9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 9, 8, 8, 7, 6, 5, 4, 3, 2, 1};
   private static final int[] DIGITS = new int[]{31599, 11415, 29671, 29647, 23497, 31183, 31215, 29266, 31727, 31695};
   private static final int FLAKES = 18;
   private static final int ROWS = 6;

   private PassCard() {
   }

   public static void line(GuiGraphics var0, FormattedCharSequence var1, String var2, int var3, int var4, int var5, double var6) {
      long var8 = Util.getMillis();
      byte var10 = 12;
      int var11 = var5 - 8;
      int var12 = var11 + 2;
      int var13 = var4 - var3;
      int var14 = var2.startsWith(":top")
         ? 0
         : (var2.startsWith(":head") ? 1 : (var2.startsWith(":body") ? 2 : (var2.startsWith(":bar") ? 3 : (var2.startsWith(":foot") ? 4 : 5))));

      for (int var15 = 0; var15 < var10; var15++) {
         var0.fill(
            -2 + var12 * var15 / var10,
            var3,
            -2 + var12 * (var15 + 1) / var10,
            var4,
            FLPVChatLayout.alpha(DonateCard.mix(-232570025, -234089444, (float)var15 / (var10 - 1)), var6)
         );
      }

      snow(var0, var14, var13, var3, var11, var8, var6);
      var0.fill(-2, var3, 0, var4, FLPVChatLayout.alpha(-6303510, var6));
      var0.fill(var11 - 1, var3, var11, var4, FLPVChatLayout.alpha(-13871506, var6 * 0.8));
      if (var14 == 5) {
         var0.fill(0, var4 - 1, var11, var4, FLPVChatLayout.alpha(-6303510, var6 * 0.6));
      }

      if (var14 == 4) {
         DonateCard.buttons(var0, var1, var3, var4 + 2, var8, var6, BUTTON);
      }

      if (var14 == 3) {
         bar(var0, 5, var3 + 2, var11 - 31, var3 + var13 - 3, number(var2, 2), var8, var6);
      }

      if (var14 == 0) {
         var0.fill(0, var3, var11, var3 + 1, FLPVChatLayout.alpha(-6303510, var6 * 0.6));
         int var17 = (int)(var8 / 16L % (var12 + 60)) - 40;

         for (byte var16 = 0; var16 < 24; var16 += 4) {
            DonateCard.clip(var0, var17 + var16, var3, var17 + var16 + 4, var3 + 1, var11, FLPVChatLayout.alpha(-1, var6 * (var16 + 4) / 24.0));
         }

         badge(var0, var11 - 16, var3 + 5, number(var2, 1), var8, var6);
      }
   }

   private static int number(String var0, int var1) {
      int var2 = 0;

      for (int var3 = 0; var3 <= var1; var3++) {
         var2 = var0.indexOf(58, var2) + 1;
         if (var2 == 0) {
            return 0;
         }
      }

      int var4 = 0;

      while (var2 < var0.length() && var0.charAt(var2) >= '0' && var0.charAt(var2) <= '9' && var4 < 10000) {
         var4 = var4 * 10 + var0.charAt(var2++) - 48;
      }

      return var4;
   }

   private static void snow(GuiGraphics var0, int var1, int var2, int var3, int var4, long var5, double var7) {
      for (int var9 = 0; var9 < 18; var9++) {
         double var10 = (var5 * (0.005 + var9 % 5 * 0.0014) + var9 * 23.0) % (6 * var2);
         int var12 = (int)var10 - var1 * var2;
         if (var12 >= 0 && var12 < var2) {
            int var13 = Math.floorMod(var9 * 47 + (int)Math.round(3.0 * Math.sin(var5 / 900.0 + var9 * 1.7)), Math.max(1, var4 - 4)) + 1;
            boolean var14 = var9 % 4 == 0;
            var0.fill(var13, var3 + var12, var13 + 1, var3 + var12 + 1, FLPVChatLayout.alpha(-1, var7 * (var14 ? 0.75 : 0.4)));
            if (var14) {
               int var15 = FLPVChatLayout.alpha(-1, var7 * 0.3);
               var0.fill(var13 - 1, var3 + var12, var13, var3 + var12 + 1, var15);
               var0.fill(var13 + 1, var3 + var12, var13 + 2, var3 + var12 + 1, var15);
               if (var12 > 0) {
                  var0.fill(var13, var3 + var12 - 1, var13 + 1, var3 + var12, var15);
               }

               if (var12 < var2 - 1) {
                  var0.fill(var13, var3 + var12 + 1, var13 + 1, var3 + var12 + 2, var15);
               }
            }
         }
      }
   }

   private static void bar(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, long var6, double var8) {
      if (var3 - var1 >= 12) {
         var0.fill(var1 - 1, var2 - 1, var3 + 1, var4 + 1, FLPVChatLayout.alpha(-13871506, var8));
         var0.fill(var1, var2, var3, var4, FLPVChatLayout.alpha(-16117480, var8));
         int var10 = var1 + Math.round((var3 - var1) * Mth.clamp(var5, 0, 100) / 100.0F);
         if (var5 > 0) {
            var10 = Math.max(var10, var1 + 1);
         }

         for (int var11 = 0; var11 < 8; var11++) {
            int var12 = var1 + (var10 - var1) * var11 / 8;
            int var13 = var1 + (var10 - var1) * (var11 + 1) / 8;
            if (var13 > var12) {
               var0.fill(var12, var2, var13, var4, FLPVChatLayout.alpha(DonateCard.mix(-11561027, -1771777, var11 / 7.0F), var8));
            }
         }

         int var14 = var1 + (int)(var6 / 12L % (var3 - var1 + 60)) - 12;
         DonateCard.clip(var0, Math.max(var1, var14), var2, var14 + 8, var4, var10, FLPVChatLayout.alpha(-1, var8 * 0.45));

         for (int var15 = 1; var15 < 10; var15++) {
            int var16 = var1 + (var3 - var1) * var15 / 10;
            var0.fill(var16, var2, var16 + 1, var4, FLPVChatLayout.alpha(-16117480, var8 * 0.55));
         }
      }
   }

   private static void badge(GuiGraphics var0, int var1, int var2, int var3, long var4, double var6) {
      int var8 = SHIELD.length;

      for (int var9 = 0; var9 < var8; var9++) {
         int var10 = SHIELD[var9];
         var0.fill(var1 - var10, var2 + var9, var1 + var10, var2 + var9 + 1, FLPVChatLayout.alpha(var9 == 0 ? -1771777 : -6303510, var6));
         if (var9 > 0 && var10 > 1) {
            var0.fill(
               var1 - var10 + 1,
               var2 + var9,
               var1 + var10 - 1,
               var2 + var9 + 1,
               FLPVChatLayout.alpha(DonateCard.mix(-12882292, -15457746, (float)var9 / var8), var6)
            );
         }
      }

      int var15 = (int)(var4 % 3600L / 22L) - 30;

      for (int var16 = 1; var16 < var8; var16++) {
         int var11 = SHIELD[var16] - 1;
         int var12 = Math.max(var1 - var11, var1 - 9 + var15 - var16 / 2);
         int var13 = Math.min(var1 + var11, var1 - 5 + var15 - var16 / 2);
         if (var13 > var12) {
            var0.fill(var12, var2 + var16, var13, var2 + var16 + 1, FLPVChatLayout.alpha(-1, var6 * 0.28));
         }
      }

      String var17 = Integer.toString(Mth.clamp(var3, 0, 99));
      int var18 = var1 - (var17.length() * 8 - 2) / 2;
      int var19 = FLPVChatLayout.alpha(-1, var6);
      int var20 = FLPVChatLayout.alpha(-16117480, var6 * 0.8);

      for (int var14 = 0; var14 < var17.length(); var14++) {
         digit(var0, var17.charAt(var14) - '0', var18 + var14 * 8 + 1, var2 + 5, var20);
         digit(var0, var17.charAt(var14) - '0', var18 + var14 * 8, var2 + 4, var19);
      }

      for (int var21 = 0; var21 < 4; var21++) {
         var0.fill(var1 - 4 + var21, var2 + 16 + var21, var1 - 3 + var21, var2 + 18 + var21, FLPVChatLayout.alpha(-2307672, var6));
         var0.fill(var1 + 3 - var21, var2 + 16 + var21, var1 + 4 - var21, var2 + 18 + var21, FLPVChatLayout.alpha(-2307672, var6));
      }
   }

   private static void digit(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      for (int var5 = 0; var5 < 5; var5++) {
         for (int var6 = 0; var6 < 3; var6++) {
            if ((DIGITS[var1] >> (4 - var5) * 3 + 2 - var6 & 1) != 0) {
               var0.fill(var2 + var6 * 2, var3 + var5 * 2, var2 + var6 * 2 + 2, var3 + var5 * 2 + 2, var4);
            }
         }
      }
   }
}
