package com.flpv.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.theillusivec4.curios.client.gui.CuriosScreenV2;

@Mixin(
   value = {CuriosScreenV2.class},
   remap = false
)
public abstract class CuriosScreenV2Mixin extends EffectRenderingInventoryScreen<AbstractContainerMenu> {
   public CuriosScreenV2Mixin(AbstractContainerMenu var1, Inventory var2, Component var3) {
      super(var1, var2, var3);
   }

   @Redirect(
      method = {"m_7286_", "lambda$renderBg$5"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/GuiGraphics;m_280218_(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"
      ),
      remap = false,
      require = 0
   )
   private void redirectBlit(GuiGraphics var1, ResourceLocation var2, int var3, int var4, int var5, int var6, int var7, int var8) {
      String var9 = var2.getNamespace();
      String var10 = var2.getPath();
      if (!var10.equals("textures/gui/container/inventory.png")) {
         if (var9.equals("curios") && var10.equals("textures/gui/inventory.png")) {
            if (var7 == 18 && var8 == 18) {
               var1.fill(var3, var4, var3 + 18, var4 + 18, 1141444118);
               drawOutline(var1, var3, var4, 18, 18, 858693886);
            } else if (var7 == 23 && var8 == 158) {
               var1.fill(var3, var4, var3 + var7, var4 + var8, 1141378324);
               drawOutline(var1, var3, var4, var7, var8, 858693886);
            } else {
               var1.fillGradient(var3, var4, var3 + var7, var4 + var8, -871491804, -871887596);
               drawOutline(var1, var3, var4, var7, var8, 1429119230);
            }
         } else if (var10.equals("textures/gui/container/creative_inventory/tabs.png")) {
            var1.fill(var3, var4, var3 + var7, var4 + var8, -1996488705);
         } else {
            var1.blit(var2, var3, var4, var5, var6, var7, var8);
         }
      } else {
         var1.fillGradient(var3, var4, var3 + var7, var4 + var8, -871491804, -871887596);
         drawOutline(var1, var3, var4, var7, var8, 1429119230);

         for (Slot var12 : this.menu.slots) {
            if (var12.index < 0 || var12.index > 4) {
               int var13 = this.leftPos + var12.x - 1;
               int var14 = this.topPos + var12.y - 1;
               var1.fill(var13, var14, var13 + 18, var14 + 18, 1141444118);
               drawOutline(var1, var13, var14, 18, 18, 858693886);
            }
         }

         var1.pose().pushPose();
         var1.pose().translate(var3 + 120, var4 + 25, 0.0F);
         var1.pose().scale(2.0F, 2.0F, 1.0F);
         var1.drawString(this.font, "FP", 0, 0, 858693886, false);
         var1.pose().popPose();
      }
   }

   private static void drawOutline(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var1 + var3, var2 + 1, var5);
      var0.fill(var1, var2 + var4 - 1, var1 + var3, var2 + var4, var5);
      var0.fill(var1, var2 + 1, var1 + 1, var2 + var4 - 1, var5);
      var0.fill(var1 + var3 - 1, var2 + 1, var1 + var3, var2 + var4 - 1, var5);
   }

   @Inject(
      method = {"renderLabels", "m_280003_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onRenderLabels(GuiGraphics var1, int var2, int var3, CallbackInfo var4) {
      var4.cancel();
   }
}
