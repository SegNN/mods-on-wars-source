package com.flpv.client.ui;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public final class FLPVStampRenderer {
   private FLPVStampRenderer() {
   }

   public static void draw(
      FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7, String var8, String var9, String var10
   ) {
      if (!(var6 <= 0.01F)) {
         PoseStack var11 = var0.pose();
         float var12 = var0.originX + var1 * var0.k;
         float var13 = var0.originY + var2 * var0.k;
         var11.pushPose();
         var11.translate(var12, var13, 0.0F);
         var11.mulPose(Axis.ZP.rotationDegrees(var4));
         var11.scale(var5, var5, 1.0F);
         var11.translate(-var12, -var13, 0.0F);
         int var14 = FLPVPixelCanvas.withAlpha(0xFF000000 | var7, var6);
         int var15 = FLPVPixelCanvas.withAlpha(0xFF000000 | var7, var6 * 0.8F);
         var0.ring(var1, var2, var3 - 1.7F, var3, var14);
         var0.ring(var1, var2, var3 - 4.4F, var3 - 3.6F, var15);
         float var17 = var3 * 1.5F;
         smoothText(var0, var11, var8, var1, var2 - var3 * 0.56F, var3 * 0.3F, var14);
         var0.rect(var1 - var17 / 2.0F, var2 - var3 * 0.33F, var17, Math.max(0.5F, var3 * 0.045F), var15);
         float var18 = fitSize(var0, var9, var3 * 0.3F, var3 * 0.04F, var3 - 4.9F);
         smoothText(var0, var11, var9, var1, var2 - var3 * 0.04F, var18 < 0.0F ? var3 * 0.3F : var18, var14);
         var0.rect(var1 - var17 / 2.0F, var2 + var3 * 0.22F, var17, Math.max(0.5F, var3 * 0.045F), var15);
         float var19 = var3 * 0.46F;
         float var20 = var3 - 5.0F;
         float var21 = var3 * 0.24F;
         String var22 = var10 == null ? "" : var10;
         float var23 = fitSize(var0, var22, var21, var19, var20);
         if (var23 < 0.0F) {
            String var24 = var22.replaceAll("^(\\d{2}\\.\\d{2}\\.)\\d{2}(\\d{2})$", "$1$2");
            if (!var24.equals(var22)) {
               var22 = var24;
               var23 = fitSize(var0, var24, var21, var19, var20);
            }
         }

         if (var23 < 0.0F) {
            var23 = minSize(var0);
         }

         smoothText(var0, var11, var22, var1, var2 + var19, var23, var14);
         var11.popPose();
      }
   }

   private static float minSize(FLPVPixelCanvas var0) {
      return 6.0F / var0.k;
   }

   private static boolean fits(FLPVPixelCanvas var0, String var1, float var2, float var3, float var4) {
      FLPVFont var5 = FLPVFont.get(Math.max(6, Math.round(var2 * var0.k)));
      float var6 = var5.getWidth(var1) / var0.k / 2.0F;
      float var7 = Math.abs(var3) + var2 * 0.38F;
      return var7 >= var4 ? false : var6 <= (float)Math.sqrt(var4 * var4 - var7 * var7);
   }

   private static float fitSize(FLPVPixelCanvas var0, String var1, float var2, float var3, float var4) {
      if (var1 != null && !var1.isEmpty()) {
         float var5 = minSize(var0);

         for (float var6 = var2; var6 >= var5 - 0.001F; var6 -= 0.25F / var0.k) {
            if (fits(var0, var1, var6, var3, var4)) {
               return var6;
            }
         }

         return fits(var0, var1, var5, var3, var4) ? var5 : -1.0F;
      } else {
         return var2;
      }
   }

   private static void smoothText(FLPVPixelCanvas var0, PoseStack var1, String var2, float var3, float var4, float var5, int var6) {
      if (var2 != null && !var2.isEmpty()) {
         FLPVFont var7 = FLPVFont.get(Math.max(6, Math.round(var5 * var0.k)));
         float var8 = var7.getWidth(var2);
         float var9 = var0.originX + var3 * var0.k - var8 / 2.0F;
         float var10 = var5 * var0.k * 1.4F;
         float var11 = var7.getYForBox(var0.originY + var4 * var0.k - var10 / 2.0F, var10);
         var7.draw(var1, var2, var9, var11, var6);
      }
   }
}
