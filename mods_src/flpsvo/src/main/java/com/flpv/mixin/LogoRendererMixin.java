package com.flpv.mixin;

import com.flpv.client.ui.FLPVFont;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LogoRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LogoRenderer.class})
public class LogoRendererMixin {
   @Inject(
      method = {"renderLogo(Lnet/minecraft/client/gui/GuiGraphics;IFI)V"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void onRenderLogo(GuiGraphics var1, int var2, float var3, int var4, CallbackInfo var5) {
      var5.cancel();
      PoseStack var6 = var1.pose();
      var6.pushPose();
      int var7 = var2 / 2;
      FLPVFont var9 = FLPVFont.get(36.0F);
      FLPVFont var10 = FLPVFont.get(10.0F);
      int var11 = Math.max(0, Math.min(255, (int)(var3 * 255.0F)));
      int var12 = var11 << 24 | 16777215;
      int var13 = (int)(var11 * 0.6F) << 24 | 0;
      int var14 = var11 << 24 | 3055870;
      var9.drawCentered(var6, "FRONTPOLE", var7 + 2, var4 + 2, var13);
      var9.drawCentered(var6, "FRONTPOLE", var7, var4, var12);
      int var15 = var9.width("FRONTPOLE");
      int var16 = var4 + var9.getLineHeight() + 4;
      var1.fill(var7 - var15 / 2, var16, var7 + var15 / 2, var16 + 2, var14);
      var10.drawCentered(var6, "TACTICAL MILITARY RP", var7, var16 + 6, var14);
      var6.popPose();
   }
}
