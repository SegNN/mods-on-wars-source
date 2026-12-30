package com.flpv.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

public final class FLPVStunDraw {
   private FLPVStunDraw() {
   }

   public static void render(GuiGraphics var0, float var1, float var2) {
      int var3 = var0.guiWidth();
      int var4 = var0.guiHeight();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      if (var1 > 0.01F) {
         var0.fill(0, 0, var3, var4, (int)(Mth.clamp(var1, 0.0F, 1.0F) * 255.0F) << 24 | 7368816);
      }

      if (var2 > 0.01F) {
         int var5 = (int)(Mth.clamp(var2, 0.0F, 1.0F) * 255.0F) << 24;
         int var6 = Math.max(8, (int)(Math.min(var3, var4) * 0.4F));
         var0.fillGradient(0, 0, var3, var6, var5, 0);
         var0.fillGradient(0, var4 - var6, var3, var4, 0, var5);
         var0.pose().pushPose();
         var0.pose().translate(0.0F, var4, 0.0F);
         var0.pose().mulPose(Axis.ZP.rotationDegrees(-90.0F));
         var0.fillGradient(0, 0, var4, var6, var5, 0);
         var0.pose().popPose();
         var0.pose().pushPose();
         var0.pose().translate(var3, 0.0F, 0.0F);
         var0.pose().mulPose(Axis.ZP.rotationDegrees(90.0F));
         var0.fillGradient(0, 0, var4, var6, var5, 0);
         var0.pose().popPose();
      }

      var0.flush();
   }
}
