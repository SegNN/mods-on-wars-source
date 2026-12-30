package com.flpv.mixin;

import com.flpv.client.FLPVPlayerFont;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({EditBox.class})
public abstract class EditBoxChatFontMixin {
   @Redirect(
      method = {"renderWidget", "m_87963_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I"
      ),
      remap = false,
      require = 0
   )
   private int flpv$chatString(GuiGraphics var1, Font var2, String var3, int var4, int var5, int var6) {
      var6 = this.flpv$cursorColor(var3, var6);
      return FLPVPlayerFont.isChatInput(this)
         ? var1.drawString(var2, FLPVPlayerFont.player(var3), var4, var5, var6)
         : var1.drawString(var2, var3, var4, var5, var6);
   }

   @Redirect(
      method = {"renderWidget", "m_87963_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;m_280488_(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I"
      ),
      remap = false,
      require = 0
   )
   private int flpv$chatStringSrg(GuiGraphics var1, Font var2, String var3, int var4, int var5, int var6) {
      var6 = this.flpv$cursorColor(var3, var6);
      return FLPVPlayerFont.isChatInput(this)
         ? var1.drawString(var2, FLPVPlayerFont.player(var3), var4, var5, var6)
         : var1.drawString(var2, var3, var4, var5, var6);
   }

   @Unique
   private int flpv$cursorColor(String var1, int var2) {
      return "_".equals(var1) && var2 != -8355712 && FLPVPlayerFont.isChatInput(this) ? -2307672 : var2;
   }

   @Redirect(
      method = {"renderWidget", "m_87963_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;fill(Lnet/minecraft/client/renderer/RenderType;IIIII)V"
      ),
      remap = false,
      require = 0
   )
   private void flpv$cursorBar(GuiGraphics var1, RenderType var2, int var3, int var4, int var5, int var6, int var7) {
      var1.fill(var2, var3, var4, var5, var6, var7 == -3092272 && FLPVPlayerFont.isChatInput(this) ? -2307672 : var7);
   }

   @Redirect(
      method = {"renderWidget", "m_87963_"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;m_285944_(Lnet/minecraft/client/renderer/RenderType;IIIII)V"
      ),
      remap = false,
      require = 0
   )
   private void flpv$cursorBarSrg(GuiGraphics var1, RenderType var2, int var3, int var4, int var5, int var6, int var7) {
      var1.fill(var2, var3, var4, var5, var6, var7 == -3092272 && FLPVPlayerFont.isChatInput(this) ? -2307672 : var7);
   }
}
