package com.flpv.client.ui;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

public final class MineText {
   private MineText() {
   }

   public static int cell(float var0, float var1) {
      return Math.max(1, Math.round(var0 * var1 / 10.0F));
   }

   public static float caps(float var0, float var1) {
      return 7.0F * cell(var0, var1) / var1;
   }

   public static float width(String var0, float var1, float var2) {
      if (var0 != null && !var0.isEmpty()) {
         int var3 = cell(var1, var2);
         return (FLPVFont.cells(var3).getWidth(var0) - var3) / var2;
      } else {
         return 0.0F;
      }
   }

   public static void draw(GuiGraphics var0, String var1, float var2, float var3, float var4, float var5, int var6, boolean var7) {
      if (var1 != null && !var1.isEmpty() && var6 >>> 24 >= 8) {
         int var8 = cell(var4, var5);
         FLPVFont var9 = FLPVFont.cells(var8);
         PoseStack var10 = var0.pose();
         var10.pushPose();

         try {
            Matrix4f var11 = var10.last().pose();
            float var12 = (float)Minecraft.getInstance().getWindow().getGuiScale();
            float var13 = (var11.m30() + var2 * var11.m00()) * var12;
            float var14 = (var11.m31() + var3 * var11.m11()) * var12 - var9.getTopBearing();
            float var15 = var11.m32();
            var11.identity().translate(0.0F, 0.0F, var15).scale(1.0F / var12, 1.0F / var12, 1.0F);
            if (var7) {
               var9.draw(var10, var1, var13 + var8, var14 + var8, var6 & 0xFF000000 | (var6 & 16579836) >> 2, true);
            }

            var9.draw(var10, var1, var13, var14, var6);
         } finally {
            var10.popPose();
         }
      }
   }

   public static String fit(String var0, float var1, float var2, float var3) {
      if (width(var0, var1, var2) <= var3) {
         return var0;
      } else {
         int var4 = var0.length();

         while (var4 > 1 && width(var0.substring(0, var4).stripTrailing() + "..", var1, var2) > var3) {
            var4--;
         }

         return var0.substring(0, var4).stripTrailing() + "..";
      }
   }
}
