package com.flpv.client.hud;

import com.flpv.client.ui.FLPVPixelCanvas;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.util.Mth;

public final class NewbieGuide {
   private static final int GOLD = -998837;
   private static final int PALE = -5712;
   private static final int BACK = -233434872;
   private static final int DONE = -7356566;
   private static final int DIM = -6647940;
   private static String shown = "";
   private static long since;
   private static float pointX;
   private static float pointY;
   private static final String[] ARROW = new String[]{
      "#", "##", "#.#", "#..#", "#...#", "#....#", "#.....#", "#...####", "#.#..#", "##.#..#", "#..#..#", "....##"
   };

   private NewbieGuide() {
   }

   public static float draw(
      FLPVPixelCanvas var0,
      float var1,
      float var2,
      float var3,
      boolean var4,
      String var5,
      String var6,
      List<String> var7,
      List<Boolean> var8,
      int var9,
      float[] var10,
      NewbieGuide.Mouse var11
   ) {
      long var12 = Util.getMillis();
      String var14 = var5 + var9;
      if (!var14.equals(shown)) {
         shown = var14;
         since = var12;
      }

      float var15 = (float)(var12 - since) / 1000.0F;
      float var16 = ease(var15 / 0.35F);
      float var17 = var0.alpha;
      List var18 = wrap(var0, var6, var3 - 27.0F, 4.7F);
      int var19 = var3 > 120.0F ? var7.size() : 2;
      int var20 = (var7.size() + var19 - 1) / var19;
      float var21 = 24.0F + var18.size() * 6.6F + var20 * 7.8F + 3.0F;
      float var22 = var4 ? var2 - var21 : var2;
      if (var10 != null) {
         spot(var0, var10, var15, var12);
      }

      var0.alpha = var17 * var16;
      float var23 = var1 - (1.0F - var16) * 12.0F;
      var0.rect(var23 + 1.0F, var22 + 1.5F, var3, var21, 1610612736);
      var0.rect(var23, var22, var3, var21, -233434872);
      var0.outlineThin(var23, var22, var3, var21, -1712274869);
      var0.rect(var23, var22, 1.6F, var21, -998837);
      var0.text("ОБУЧЕНИЕ", var23 + 6.0F, var22 + 2.5F, 6.0F, 3.6F, -998837);
      var0.text(var9 + 1 + " ИЗ " + var7.size(), var23 + 9.0F + var0.textWidth("ОБУЧЕНИЕ", 3.6F), var22 + 2.5F, 6.0F, 3.6F, -6647940);
      var0.text(fit(var0, var5, var3 - 27.0F, 5.8F), var23 + 6.0F, var22 + 9.0F, 8.0F, 5.8F, -1);

      for (int var24 = 0; var24 < var18.size(); var24++) {
         var0.text((String)var18.get(var24), var23 + 6.0F, var22 + 18.5F + var24 * 6.6F, 6.6F, 4.7F, -2503244);
      }

      mouse(var0, var23 + var3 - 15.5F, var22 + 9.5F, var11, var12);
      float var31 = var22 + 21.5F + var18.size() * 6.6F;
      float var25 = (var3 - 10.0F) / var19;

      for (int var26 = 0; var26 < var7.size(); var26++) {
         float var27 = var23 + 6.0F + var26 % var19 * var25;
         float var28 = var31 + var26 / var19 * 7.8F;
         boolean var29 = (Boolean)var8.get(var26);
         boolean var30 = !var29 && var26 == var9;
         var0.outlineThin(var27, var28 + 1.0F, 4.5F, 4.5F, var29 ? -7356566 : (var30 ? -998837 : -10858174));
         if (var29) {
            var0.line(var27 + 0.9F, var28 + 3.3F, var27 + 2.0F, var28 + 4.5F, 0.8F, -7356566);
            var0.line(var27 + 2.0F, var28 + 4.5F, var27 + 4.4F, var28 + 1.2F, 0.8F, -7356566);
         } else if (var30) {
            var0.rect(var27 + 1.3F, var28 + 2.3F, 1.9F, 1.9F, FLPVPixelCanvas.withAlpha(-998837, 0.4F + 0.6F * FLPVRecruitPathHud.pulse()));
         }

         var0.text(
            fit(var0, (String)var7.get(var26), var25 - 7.5F, 3.9F), var27 + 6.5F, var28 + 0.4F, 6.0F, 3.9F, var29 ? -7356566 : (var30 ? -5712 : -6647940)
         );
      }

      var0.alpha = var17;
      if (var10 != null) {
         pointer(var0, var23, var22, var3, var21, var10, var15, var12);
      }

      return var21;
   }

   private static void spot(FLPVPixelCanvas var0, float[] var1, float var2, long var3) {
      float var5 = 0.55F * Mth.clamp(var2 / 0.25F, 0.0F, 1.0F) * Mth.clamp((2.6F - var2) / 0.9F, 0.0F, 1.0F);
      if (var5 > 0.01F) {
         float var6 = -var0.originX / var0.k;
         float var7 = -var0.originY / var0.k;
         float var8 = var6 + var0.fbW / var0.k;
         float var9 = var7 + var0.fbH / var0.k;
         float var10 = 2.5F;
         int var11 = FLPVPixelCanvas.withAlpha(-16777216, var5);
         var0.rect(var6, var7, var8 - var6, var1[1] - var10 - var7, var11);
         var0.rect(var6, var1[1] + var1[3] + var10, var8 - var6, var9 - var1[1] - var1[3] - var10, var11);
         var0.rect(var6, var1[1] - var10, var1[0] - var10 - var6, var1[3] + 2.0F * var10, var11);
         var0.rect(var1[0] + var1[2] + var10, var1[1] - var10, var8 - var1[0] - var1[2] - var10, var1[3] + 2.0F * var10, var11);
      }

      float var18 = FLPVRecruitPathHud.pulse();
      float var19 = 2.0F + 1.4F * var18;
      float var20 = Math.min(6.0F, Math.min(var1[2], var1[3]) * 0.45F);
      float var21 = var1[0] - var19;
      float var22 = var1[1] - var19;
      float var23 = var1[0] + var1[2] + var19;
      float var12 = var1[1] + var1[3] + var19;

      for (int var13 = 0; var13 < 4; var13++) {
         float var14 = var13 % 2 == 0 ? var21 : var23;
         float var15 = var13 < 2 ? var22 : var12;
         float var16 = var13 % 2 == 0 ? 0.0F : -var20;
         float var17 = var13 < 2 ? 0.0F : -var20;
         var0.rect(var14 + var16, var15 - (var13 < 2 ? 0.0F : 0.9F), var20, 0.9F, -998837);
         var0.rect(var14 - (var13 % 2 == 0 ? 0.0F : 0.9F), var15 + var17, 0.9F, var20, -998837);
      }
   }

   private static void pointer(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, float[] var5, float var6, long var7) {
      float var9 = var5[0] + var5[2] * 0.62F;
      float var10 = var5[1] + var5[3] * 0.62F;
      float var11 = Mth.clamp(var9, var1 + 4.0F, var1 + var3 - 4.0F);
      float var12 = Mth.clamp(var10, var2, var2 + var4);
      if (var9 > var1 + var3) {
         var11 = var1 + var3;
      }

      if (var9 < var1) {
         var11 = var1;
      }

      float var13 = var9 - var11;
      float var14 = var10 - var12;
      float var15 = (float)Math.sqrt(var13 * var13 + var14 * var14);
      if (var15 > 14.0F) {
         int var16 = (int)(var15 / 7.0F);
         float var17 = (float)(var7 % 700L) / 700.0F;

         for (int var18 = 0; var18 < var16; var18++) {
            float var19 = (var18 + var17) / var16;
            if (!(var19 * var15 > var15 - 7.0F)) {
               float var20 = (float)Math.sin(var19 * Math.PI) * Math.min(10.0F, var15 * 0.12F);
               float var21 = var11 + var13 * var19 - var14 / var15 * var20;
               float var22 = var12 + var14 * var19 + var13 / var15 * var20;
               float var23 = 1.3F + 0.5F * var19;
               var0.rect(
                  var21 - var23 / 2.0F,
                  var22 - var23 / 2.0F,
                  var23,
                  var23,
                  FLPVPixelCanvas.withAlpha(-998837, (0.25F + 0.75F * var19) * Mth.clamp((var6 - 0.25F) / 0.3F, 0.0F, 1.0F))
               );
            }
         }
      }

      float var24 = ease((var6 - 0.2F) / 0.5F);
      if (var6 < 0.2F && pointX == 0.0F && pointY == 0.0F) {
         pointX = var1 + var3;
         pointY = var2;
      }

      float var25 = Mth.lerp(var24, pointX, var9);
      float var26 = Mth.lerp(var24, pointY, var10);
      if (var24 >= 1.0F) {
         pointX = var9;
         pointY = var10;
      }

      float var27 = (float)(var7 % 1300L) / 1300.0F;
      float var28 = var27 < 0.18F ? var27 / 0.18F : (var27 < 0.36F ? 1.0F - (var27 - 0.18F) / 0.18F : 0.0F);
      if (var24 >= 1.0F && var27 > 0.16F && var27 < 0.7F) {
         float var29 = 1.5F + (var27 - 0.16F) * 14.0F;
         ring(var0, var25, var26, var29, FLPVPixelCanvas.withAlpha(-5712, 1.0F - (var27 - 0.16F) / 0.54F));
      }

      arrow(var0, var25, var26, 1.0F - 0.16F * var28);
   }

   private static void ring(FLPVPixelCanvas var0, float var1, float var2, float var3, int var4) {
      for (int var5 = 0; var5 < 16; var5++) {
         double var6 = var5 * Math.PI / 8.0;
         double var8 = var6 + (Math.PI / 8);
         var0.line(
            var1 + var3 * (float)Math.cos(var6),
            var2 + var3 * (float)Math.sin(var6),
            var1 + var3 * (float)Math.cos(var8),
            var2 + var3 * (float)Math.sin(var8),
            0.6F,
            var4
         );
      }
   }

   private static void arrow(FLPVPixelCanvas var0, float var1, float var2, float var3) {
      float var4 = 0.95F * var3;

      for (int var5 = 0; var5 < ARROW.length; var5++) {
         for (int var6 = 0; var6 < ARROW[var5].length(); var6++) {
            char var7 = ARROW[var5].charAt(var6);
            boolean var8 = var7 == '.' && ARROW[var5].indexOf(35) < var6 && ARROW[var5].lastIndexOf(35) > var6;
            if (var7 == '#' || var8) {
               var0.rect(var1 + var6 * var4, var2 + var5 * var4, var4 + 0.05F, var4 + 0.05F, var7 == '#' ? -15068666 : -3120);
            }
         }
      }
   }

   private static void mouse(FLPVPixelCanvas var0, float var1, float var2, NewbieGuide.Mouse var3, long var4) {
      float var6 = (float)(var4 % 1300L) / 1300.0F;
      float var7 = 0.0F;
      boolean var8 = var6 < 0.36F;
      if (var3 == NewbieGuide.Mouse.DRAG) {
         var7 = 1.4F * (float)Math.sin(var4 / 380.0);
         var8 = true;
      }

      float var9 = 9.0F;
      float var10 = 13.0F;
      var1 += var7;
      var0.rect(var1 + 1.0F, var2, var9 - 2.0F, var10, -14015466);
      var0.rect(var1, var2 + 1.0F, var9, var10 - 2.0F, -14015466);
      var0.rect(var1 + 0.6F, var2 + 1.0F, var9 / 2.0F - 0.9F, 5.0F, var8 ? -998837 : -10858956);
      var0.rect(var1 + var9 / 2.0F + 0.3F, var2 + 1.0F, var9 / 2.0F - 0.9F, 5.0F, -10858956);
      var0.rect(var1 + 0.6F, var2 + 6.6F, var9 - 1.2F, var10 - 7.6F, -12240090);
      var0.rect(var1 + var9 / 2.0F - 0.6F, var2 + 1.6F, 1.2F, 3.0F, -2503244);
      if (var3 == NewbieGuide.Mouse.DRAG) {
         for (int var11 = 0; var11 < 3; var11++) {
            var0.rect(var1 - 4.0F + var11, var2 + var10 / 2.0F - 0.5F - var11, 1.0F, 1.0F + 2 * var11, -998837);
            var0.rect(var1 + var9 + 3.0F - var11, var2 + var10 / 2.0F - 0.5F - var11, 1.0F, 1.0F + 2 * var11, -998837);
         }
      }
   }

   private static List<String> wrap(FLPVPixelCanvas var0, String var1, float var2, float var3) {
      ArrayList var4 = new ArrayList();
      StringBuilder var5 = new StringBuilder();

      for (String var9 : var1.split(" ")) {
         if (var5.length() > 0 && var0.textWidth(var5 + " " + var9, var3) > var2) {
            var4.add(var5.toString());
            var5.setLength(0);
         }

         if (var5.length() > 0) {
            var5.append(' ');
         }

         var5.append(var9);
      }

      if (var5.length() > 0) {
         var4.add(var5.toString());
      }

      return var4;
   }

   private static String fit(FLPVPixelCanvas var0, String var1, float var2, float var3) {
      if (var0.textWidth(var1, var3) <= var2) {
         return var1;
      } else {
         while (var1.length() > 1 && var0.textWidth(var1 + "…", var3) > var2) {
            var1 = var1.substring(0, var1.length() - 1);
         }

         return var1 + "…";
      }
   }

   private static float ease(float var0) {
      var0 = Mth.clamp(var0, 0.0F, 1.0F);
      return 1.0F - (1.0F - var0) * (1.0F - var0) * (1.0F - var0);
   }

   public static enum Mouse {
      CLICK,
      DRAG;
   }
}
