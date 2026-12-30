package com.flpv.inbound.client.hud;

import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;

public final class HudDraw {
   public static final int HALO = -1342177280;
   private static final float DASH = 8.0F;
   private static final float GAP = 5.0F;

   private HudDraw() {
   }

   public static void line(GuiGraphics var0, float var1, float var2, float var3, float var4, int var5, int var6) {
      float var7 = var3 - var1;
      float var8 = var4 - var2;
      float var9 = (float)Math.sqrt(var7 * var7 + var8 * var8);
      if (!(var9 < 0.5F)) {
         var0.pose().pushPose();
         var0.pose().translate(var1, var2, 0.0F);
         var0.pose().mulPose(Axis.ZP.rotation((float)Math.atan2(var8, var7)));
         int var10 = var5 / 2;
         var0.fill(0, -var10, Math.round(var9), var5 - var10, var6);
         var0.pose().popPose();
      }
   }

   public static void haloLine(GuiGraphics var0, float var1, float var2, float var3, float var4, int var5, int var6) {
      line(var0, var1, var2, var3, var4, var5 + 2, -1342177280);
      line(var0, var1, var2, var3, var4, var5, var6);
   }

   public static void dashed(GuiGraphics var0, float var1, float var2, float var3, float var4, int var5, int var6) {
      float var7 = var3 - var1;
      float var8 = var4 - var2;
      float var9 = (float)Math.sqrt(var7 * var7 + var8 * var8);
      if (!(var9 < 0.5F)) {
         float var10 = Math.max(13.0F, var9 / 200.0F);
         float var11 = var7 / var9;
         float var12 = var8 / var9;

         for (int var13 = 0; var13 < 2; var13++) {
            for (float var14 = 0.0F; var14 < var9; var14 += var10) {
               float var15 = Math.min(var9, var14 + var10 * 8.0F / 13.0F);
               if (var13 == 0) {
                  line(var0, var1 + var11 * var14, var2 + var12 * var14, var1 + var11 * var15, var2 + var12 * var15, var5 + 2, -1342177280);
               } else {
                  line(var0, var1 + var11 * var14, var2 + var12 * var14, var1 + var11 * var15, var2 + var12 * var15, var5, var6);
               }
            }
         }
      }
   }

   public static void ring(GuiGraphics var0, float var1, float var2, float var3, int var4, int var5) {
      if (!(var3 < 1.0F)) {
         int var6 = (int)Math.max(24.0, Math.min(360.0, (Math.PI * 2) * var3 / 6.0));

         for (int var7 = 0; var7 < 2; var7++) {
            for (int var8 = 0; var8 < var6; var8++) {
               double var9 = (Math.PI * 2) * var8 / var6;
               double var11 = (Math.PI * 2) * (var8 + 1) / var6;
               float var13 = var1 + (float)(Math.cos(var9) * var3);
               float var14 = var2 + (float)(Math.sin(var9) * var3);
               float var15 = var1 + (float)(Math.cos(var11) * var3);
               float var16 = var2 + (float)(Math.sin(var11) * var3);
               if (var7 == 0) {
                  line(var0, var13, var14, var15, var16, var4 + 2, -1342177280);
               } else {
                  line(var0, var13, var14, var15, var16, var4, var5);
               }
            }
         }
      }
   }

   public static void disc(GuiGraphics var0, float var1, float var2, float var3, int var4) {
      int var5 = Math.max(Math.round(var2 - var3), 0);
      int var6 = Math.min(Math.round(var2 + var3), var0.guiHeight());

      for (int var7 = var5; var7 < var6; var7++) {
         float var8 = var7 + 0.5F - var2;
         float var9 = (float)Math.sqrt(Math.max(0.0F, var3 * var3 - var8 * var8));
         var0.fill(Math.round(var1 - var9), var7, Math.round(var1 + var9), var7 + 1, var4);
      }
   }

   public static void dotted(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      double var6 = var3 - var1;
      double var8 = var4 - var2;
      double var10 = Math.sqrt(var6 * var6 + var8 * var8);
      int var12 = (int)Math.min(400.0, var10 / 6.0);

      for (int var13 = 1; var13 < var12; var13++) {
         int var14 = var1 + (int)(var6 * var13 / var12);
         int var15 = var2 + (int)(var8 * var13 / var12);
         var0.fill(var14, var15, var14 + 1, var15 + 1, var5);
      }
   }

   public static void dottedCircle(GuiGraphics var0, double var1, double var3, double var5, int var7) {
      int var8 = (int)Math.max(24.0, Math.min(720.0, (Math.PI * 2) * var5 / 6.0));

      for (int var9 = 0; var9 < var8; var9++) {
         double var10 = (Math.PI * 2) * var9 / var8;
         int var12 = (int)Math.round(var1 + Math.cos(var10) * var5);
         int var13 = (int)Math.round(var3 + Math.sin(var10) * var5);
         var0.fill(var12, var13, var12 + 1, var13 + 1, var7);
      }
   }

   public static void box(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      var0.fill(var1 - var3, var2 - var3, var1 + var3 + 1, var2 - var3 + 1, var4);
      var0.fill(var1 - var3, var2 + var3, var1 + var3 + 1, var2 + var3 + 1, var4);
      var0.fill(var1 - var3, var2 - var3, var1 - var3 + 1, var2 + var3 + 1, var4);
      var0.fill(var1 + var3, var2 - var3, var1 + var3 + 1, var2 + var3 + 1, var4);
   }

   public static void heading(GuiGraphics var0, int var1, int var2, float var3, int var4) {
      var0.pose().pushPose();
      var0.pose().translate(var1, var2, 0.0F);
      var0.pose().mulPose(Axis.ZP.rotationDegrees(var3 + 180.0F));
      var0.fill(-2, -8, 2, 7, -1342177280);
      var0.fill(-7, -2, 7, 2, -1342177280);
      var0.fill(-4, 3, 4, 7, -1342177280);
      var0.fill(-1, -7, 1, 6, var4);
      var0.fill(-6, -1, 6, 1, var4);
      var0.fill(-3, 4, 3, 6, var4);
      var0.pose().popPose();
   }

   public static void corners(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      int var6 = Math.max(2, Math.min(var3 - var1, var4 - var2) / 4);
      var0.fill(var1, var2, var1 + var6, var2 + 1, var5);
      var0.fill(var1, var2, var1 + 1, var2 + var6, var5);
      var0.fill(var3 - var6, var2, var3, var2 + 1, var5);
      var0.fill(var3 - 1, var2, var3, var2 + var6, var5);
      var0.fill(var1, var4 - 1, var1 + var6, var4, var5);
      var0.fill(var1, var4 - var6, var1 + 1, var4, var5);
      var0.fill(var3 - var6, var4 - 1, var3, var4, var5);
      var0.fill(var3 - 1, var4 - var6, var3, var4, var5);
   }
}
