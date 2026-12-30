package com.flpv.mixin;

import com.flpv.client.screens.FPServersStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({AbstractButton.class})
public abstract class CreativeButtonMixin {
   @Inject(
      method = {"m_87963_", "renderWidget"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void flpv$themeCreativeButton(GuiGraphics var1, int var2, int var3, float var4, CallbackInfo var5) {
      Minecraft var6 = Minecraft.getInstance();
      boolean var7 = var6.screen != null && FPServersStyle.handles(var6.screen);
      if (var6.screen instanceof CreativeModeInventoryScreen || var7) {
         if (var7) {
            FPServersStyle.button(var1, (AbstractButton)(Object)this, var6.font);
            var5.cancel();
         } else {
            AbstractButton var8 = (AbstractButton)(Object)this;
            int var9 = var8.getX();
            int var10 = var8.getY();
            int var11 = var8.getWidth();
            int var12 = var8.getHeight();
            boolean var13 = var8.isHoveredOrFocused();
            var1.fill(var9, var10, var9 + var11, var10 + var12, var13 ? -535485900 : -804514786);
            int var14 = var13 ? -13721346 : -2010210050;
            var1.fill(var9, var10, var9 + var11, var10 + 1, var14);
            var1.fill(var9, var10 + var12 - 1, var9 + var11, var10 + var12, var14);
            var1.fill(var9, var10, var9 + 1, var10 + var12, var14);
            var1.fill(var9 + var11 - 1, var10, var9 + var11, var10 + var12, var14);
            Component var15 = var8.getMessage();
            int var16 = var6.font.width(var15);
            var1.drawString(var6.font, var15, var9 + (var11 - var16) / 2, var10 + (var12 - 8) / 2, var13 ? -1 : -1518136, false);
            var5.cancel();
         }
      }
   }
}
