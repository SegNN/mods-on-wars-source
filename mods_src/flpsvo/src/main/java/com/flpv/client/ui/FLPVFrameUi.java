package com.flpv.client.ui;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;

public final class FLPVFrameUi {
   public static final int BORDER = -998837;
   public static final int NEUTRAL_FRAME = -7832211;
   public static final int FILL = -14475237;
   public static final int KEY_FILL = -14475495;
   public static final int TEXT = -1579815;
   public static final int WHITE = -1;
   public static final int DIVIDER = -12502753;
   public static final int GREEN = -11805571;
   public static final int SHADOW = -16777216;
   private static final Map<Integer, FLPVFrameUi.Mask> MASKS = new HashMap<>();

   private FLPVFrameUi() {
   }

   private static FLPVFrameUi.Mask mask(int var0) {
      return MASKS.computeIfAbsent(var0, FLPVFrameUi.Mask::new);
   }

   private static int mulAlpha(int var0, float var1) {
      int var2 = Math.max(0, Math.min(255, Math.round((var0 >>> 24 & 0xFF) * var1)));
      return var2 << 24 | var0 & 16777215;
   }

   public static void roundRect(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      if (var3 > 0 && var4 > 0 && (var6 >>> 24 & 0xFF) != 0) {
         var5 = Math.max(0, Math.min(var5, Math.min(var3, var4) / 2));
         if (var5 == 0) {
            var0.fill(var1, var2, var1 + var3, var2 + var4, var6);
         } else {
            if (var4 - 2 * var5 > 0) {
               var0.fill(var1, var2 + var5, var1 + var3, var2 + var4 - var5, var6);
            }

            FLPVFrameUi.Mask var7 = mask(var5);

            for (int var8 = 0; var8 < var5; var8++) {
               int var9 = var7.first[var8];
               float[] var10 = var7.part[var8];
               int var11 = var2 + var8;
               int var12 = var2 + var4 - 1 - var8;
               if (var3 - 2 * var9 > 0) {
                  var0.fill(var1 + var9, var11, var1 + var3 - var9, var11 + 1, var6);
                  if (var12 != var11) {
                     var0.fill(var1 + var9, var12, var1 + var3 - var9, var12 + 1, var6);
                  }
               }

               for (int var13 = 0; var13 < var10.length; var13++) {
                  if (!(var10[var13] < 0.03F)) {
                     int var14 = mulAlpha(var6, var10[var13]);
                     var0.fill(var1 + var13, var11, var1 + var13 + 1, var11 + 1, var14);
                     var0.fill(var1 + var3 - 1 - var13, var11, var1 + var3 - var13, var11 + 1, var14);
                     if (var12 != var11) {
                        var0.fill(var1 + var13, var12, var1 + var13 + 1, var12 + 1, var14);
                        var0.fill(var1 + var3 - 1 - var13, var12, var1 + var3 - var13, var12 + 1, var14);
                     }
                  }
               }
            }
         }
      }
   }

   public static void frame(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8, float var9, boolean var10) {
      if (!(var9 <= 0.01F)) {
         if (var10) {
            int var11 = Math.max(2, var6 + 1);
            roundRect(var0, var1 - 1, var2 + var11 - 1, var3 + 2, var4 + 2, var5 + 1, mulAlpha(-16777216, 0.16F * var9));
            roundRect(var0, var1, var2 + var11, var3, var4, var5, mulAlpha(-16777216, 0.3F * var9));
         }

         roundRect(var0, var1, var2, var3, var4, var5, mulAlpha(var7, var9));
         roundRect(var0, var1 + var6, var2 + var6, var3 - 2 * var6, var4 - 2 * var6, Math.max(0, var5 - var6), mulAlpha(var8, var9));
      }
   }

   private static int px(FLPVPixelCanvas var0, float var1) {
      return var0.originX + Math.round(var1 * var0.k);
   }

   private static int py(FLPVPixelCanvas var0, float var1) {
      return var0.originY + Math.round(var1 * var0.k);
   }

   public static void raise(FLPVPixelCanvas var0) {
      var0.pose().translate(0.0F, 0.0F, 300.0F);
   }

   public static void frame(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8, boolean var9) {
      int var10 = px(var0, var1);
      int var11 = py(var0, var2);
      int var12 = px(var0, var1 + var3) - var10;
      int var13 = py(var0, var2 + var4) - var11;
      int var14 = Math.max(1, Math.round(var6 * var0.k));
      frame(var0.graphics(), var10, var11, var12, var13, Math.max(2, Math.round(var5 * var0.k)), var14, var7, var8, var0.alpha, var9);
   }

   public static void fill(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, float var5, int var6) {
      int var7 = px(var0, var1);
      int var8 = py(var0, var2);
      roundRect(
         var0.graphics(),
         var7,
         var8,
         px(var0, var1 + var3) - var7,
         py(var0, var2 + var4) - var8,
         Math.max(1, Math.round(var5 * var0.k)),
         mulAlpha(var6, var0.alpha)
      );
   }

   public static void shadowText(FLPVPixelCanvas var0, String var1, float var2, float var3, float var4, float var5, int var6) {
      if (var1 != null && !var1.isEmpty()) {
         float var7 = 0.55F;
         var0.text(var1, var2 + var7, var3 + var7, var4, var5, -654311424);
         var0.text(var1, var2, var3, var4, var5, var6);
      }
   }

   public static void shadowText(
      FLPVPixelCanvas var0, String var1, float var2, float var3, float var4, float var5, FLPVPixelCanvas.Align var6, float var7, int var8
   ) {
      if (var1 != null && !var1.isEmpty()) {
         float var9 = 0.55F;
         var0.text(var1, var2 + var9, var3 + var9, var4, var5, var6, var7, -654311424);
         var0.text(var1, var2, var3, var4, var5, var6, var7, var8);
      }
   }

   public static float keyBadge(FLPVPixelCanvas var0, float var1, float var2, float var3, String var4, float var5) {
      return keyBadge(var0, var1, var2, var3, var4, var5, -998837);
   }

   public static float keyBadge(FLPVPixelCanvas var0, float var1, float var2, float var3, String var4, float var5, int var6) {
      float var7 = var0.textWidth(var4, var5);
      float var8 = var7 + 6.0F;
      float var9 = Math.min(2.2F, var3 / 3.0F);
      fill(var0, var1, var2, var8, var3, var9, var6);
      fill(var0, var1 + 0.45F, var2 + 0.45F, var8 - 0.9F, var3 - 0.9F, Math.max(0.6F, var9 - 0.45F), -14475495);
      var0.text(var4, var1, var2, var8, var3, FLPVPixelCanvas.Align.CENTER, var5, var6);
      return var8;
   }

   public static void exclamation(FLPVPixelCanvas var0, float var1, float var2, float var3, int var4) {
      var0.rect(var1 - var3, var2, 2.0F * var3, 6.0F * var3, var4);
      var0.rect(var1 - var3, var2 + 7.5F * var3, 2.0F * var3, 2.0F * var3, var4);
   }

   private static final class Mask {
      final int r;
      final int[] first;
      final float[][] part;

      Mask(int var1) {
         this.r = var1;
         this.first = new int[var1];
         this.part = new float[var1][];

         for (int var2 = 0; var2 < var1; var2++) {
            float[] var3 = new float[var1];
            int var4 = var1;

            for (int var5 = 0; var5 < var1; var5++) {
               int var6 = 0;

               for (int var7 = 0; var7 < 5; var7++) {
                  for (int var8 = 0; var8 < 5; var8++) {
                     double var9 = var5 + (var8 + 0.5) / 5.0;
                     double var11 = var2 + (var7 + 0.5) / 5.0;
                     double var13 = var1 - var9;
                     double var15 = var1 - var11;
                     if (var13 * var13 + var15 * var15 <= (double)var1 * var1) {
                        var6++;
                     }
                  }
               }

               var3[var5] = var6 / 25.0F;
            }

            for (int var17 = 0; var17 < var1; var17++) {
               if (var3[var17] >= 0.999F) {
                  var4 = var17;
                  break;
               }
            }

            this.first[var2] = var4;
            float[] var18 = new float[var4];
            System.arraycopy(var3, 0, var18, 0, var4);
            this.part[var2] = var18;
         }
      }
   }
}
