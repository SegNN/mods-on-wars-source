package com.flpv.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({RecipeBookComponent.class})
public class RecipeBookComponentMixin {
   @Inject(
      method = {"render", "m_88315_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onRender(GuiGraphics var1, int var2, int var3, float var4, CallbackInfo var5) {
      if (Minecraft.getInstance().screen instanceof InventoryScreen) {
         var5.cancel();
      }
   }

   @Inject(
      method = {"renderTooltip", "m_280545_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onRenderTooltip(GuiGraphics var1, int var2, int var3, int var4, int var5, CallbackInfo var6) {
      if (Minecraft.getInstance().screen instanceof InventoryScreen) {
         var6.cancel();
      }
   }

   @Inject(
      method = {"renderGhostRecipe", "m_280128_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onRenderGhostRecipe(GuiGraphics var1, int var2, int var3, boolean var4, float var5, CallbackInfo var6) {
      if (Minecraft.getInstance().screen instanceof InventoryScreen) {
         var6.cancel();
      }
   }

   @Inject(
      method = {"mouseClicked", "m_6375_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onMouseClicked(double var1, double var3, int var5, CallbackInfoReturnable<Boolean> var6) {
      if (Minecraft.getInstance().screen instanceof InventoryScreen) {
         var6.setReturnValue(false);
      }
   }
}
