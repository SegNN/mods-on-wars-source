package com.flpv.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({CreativeModeInventoryScreen.class})
public abstract class CreativeInventoryScreenMixin extends EffectRenderingInventoryScreen<AbstractContainerMenu> {
   public CreativeInventoryScreenMixin(AbstractContainerMenu var1, Inventory var2, Component var3) {
      super(var1, var2, var3);
   }

   @Redirect(
      method = {"m_7286_", "renderBg", "m_280560_", "renderTabButton"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;m_280218_(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"
      ),
      remap = false,
      require = 0
   )
   private void flpv$redirectCreativeBg(GuiGraphics var1, ResourceLocation var2, int var3, int var4, int var5, int var6, int var7, int var8) {
      if (var7 < 180) {
         if (var2.getPath().contains("creative_inventory")) {
            var1.fillGradient(var3, var4, var3 + var7, var4 + var8, -804382940, -804712938);
            drawOutline(var1, var3, var4, var7, var8, 1714331902);
         } else {
            var1.blit(var2, var3, var4, var5, var6, var7, var8);
         }
      } else {
         var1.fillGradient(var3, var4, var3 + var7, var4 + var8, -871491804, -871887596);
         drawOutline(var1, var3, var4, var7, var8, 1429119230);

         for (Slot var10 : this.menu.slots) {
            int var11 = this.leftPos + var10.x - 1;
            int var12 = this.topPos + var10.y - 1;
            var1.fill(var11, var12, var11 + 18, var12 + 18, 1141444118);
            drawOutline(var1, var11, var12, 18, 18, 858693886);
         }
      }
   }

   private static void drawOutline(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var1 + var3, var2 + 1, var5);
      var0.fill(var1, var2 + var4 - 1, var1 + var3, var2 + var4, var5);
      var0.fill(var1, var2 + 1, var1 + 1, var2 + var4 - 1, var5);
      var0.fill(var1 + var3 - 1, var2 + 1, var1 + var3, var2 + var4 - 1, var5);
   }
}
