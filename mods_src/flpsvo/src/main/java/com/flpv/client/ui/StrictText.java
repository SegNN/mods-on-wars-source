package com.flpv.client.ui;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

public final class StrictText {
   private StrictText() {
   }

   private static FLPVFont font(float var0, float var1) {
      return FLPVFont.getNoAA(Math.max(8, Math.round(var0 * var1)));
   }

   public static float width(String var0, float var1, float var2) {
      if (var0 != null && !var0.isEmpty()) {
         UiFont.enterCaps();

         float var3;
         try {
            var3 = font(var1, var2).getWidth(var0) / var2;
         } finally {
            UiFont.exitCaps();
         }

         return var3;
      } else {
         return 0.0F;
      }
   }

   public static void draw(GuiGraphics var0, String var1, float var2, float var3, float var4, float var5, int var6, boolean var7) {
      if (var1 != null && !var1.isEmpty() && var6 >>> 24 >= 8) {
         UiFont.enterCaps();
         PoseStack var8 = var0.pose();
         var8.pushPose();

         try {
            FLPVFont var9 = font(var4, var5);
            Matrix4f var10 = var8.last().pose();
            float var11 = (float)Minecraft.getInstance().getWindow().getGuiScale();
            float var12 = (var10.m30() + var2 * var10.m00()) * var11;
            float var13 = (var10.m31() + var3 * var10.m11()) * var11 - var9.getTopBearing();
            float var14 = var10.m32();
            var10.identity().translate(0.0F, 0.0F, var14).scale(1.0F / var11, 1.0F / var11, 1.0F);
            if (var7) {
               int var15 = Math.max(1, Math.round(var4 * var5 / 16.0F));
               var9.draw(var8, var1, var12 + var15, var13 + var15, Math.round((var6 >>> 24) * 0.7F) << 24, true);
            }

            var9.draw(var8, var1, var12, var13, var6);
         } finally {
            var8.popPose();
            UiFont.exitCaps();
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
