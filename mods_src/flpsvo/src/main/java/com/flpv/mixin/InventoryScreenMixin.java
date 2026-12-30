package com.flpv.mixin;

import com.flpv.client.view.DollOnFoot;
import java.util.ArrayList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({InventoryScreen.class})
public abstract class InventoryScreenMixin extends EffectRenderingInventoryScreen<InventoryMenu> {
   public InventoryScreenMixin(InventoryMenu var1, Inventory var2, Component var3) {
      super(var1, var2, var3);
   }

   @Inject(
      method = {"renderEntityInInventory", "m_280432_"},
      at = {@At("HEAD")},
      remap = false
   )
   private static void flpv$dollBegin(GuiGraphics var0, int var1, int var2, int var3, Quaternionf var4, Quaternionf var5, LivingEntity var6, CallbackInfo var7) {
      DollOnFoot.begin(var6);
   }

   @Inject(
      method = {"renderEntityInInventory", "m_280432_"},
      at = {@At("RETURN")},
      remap = false
   )
   private static void flpv$dollEnd(GuiGraphics var0, int var1, int var2, int var3, Quaternionf var4, Quaternionf var5, LivingEntity var6, CallbackInfo var7) {
      DollOnFoot.end();
   }

   @Inject(
      method = {"init", "m_7856_", "a"},
      at = {@At("TAIL")},
      remap = false
   )
   private void onInit(CallbackInfo var1) {
      for (GuiEventListener var3 : new ArrayList<>(this.children())) {
         if (var3 instanceof ImageButton || var3 instanceof RecipeBookComponent) {
            this.removeWidget(var3);
         }
      }

      this.leftPos = (this.width - this.imageWidth) / 2;
   }

   @Inject(
      method = {"renderBg", "m_7286_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void onRenderBg(GuiGraphics var1, float var2, int var3, int var4, CallbackInfo var5) {
      int var6 = this.leftPos;
      int var7 = this.topPos;
      int var8 = this.imageWidth;
      int var9 = this.imageHeight;
      var1.fillGradient(var6, var7, var6 + var8, var7 + var9, -871491804, -871887596);
      drawOutline(var1, var6, var7, var8, var9, 1429119230);

      for (Slot var11 : ((InventoryMenu)this.menu).slots) {
         if (var11.index < 0 || var11.index > 4) {
            int var12 = this.leftPos + var11.x - 1;
            int var13 = this.topPos + var11.y - 1;
            var1.fill(var12, var13, var12 + 18, var13 + 18, 1141444118);
            drawOutline(var1, var12, var13, 18, 18, 858693886);
         }
      }

      var1.pose().pushPose();
      var1.pose().translate(var6 + 120, var7 + 25, 0.0F);
      var1.pose().scale(2.0F, 2.0F, 1.0F);
      var1.drawString(this.font, "FP", 0, 0, 858693886, false);
      var1.pose().popPose();
      if (this.minecraft != null && this.minecraft.player != null) {
         int var14 = var6 + 51;
         int var15 = var7 + 75;
         InventoryScreen.renderEntityInInventoryFollowsMouse(var1, var14, var15, 30, (float)var14 - var3, (float)(var15 - 50) - var4, this.minecraft.player);
      }

      var5.cancel();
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
