package com.flpv.client.gui.menu;

import com.flpv.client.ui.FLPVFont;
import com.flpv.server.FLPVKits;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class FLPVInspectScreen extends FLPVTitleBaseScreen {
   private final FLPVInventoryScreen.DisplayItem item;
   private float backHover = 0.0F;
   private float rotAngle = 0.0F;

   public FLPVInspectScreen(FLPVInventoryScreen.DisplayItem var1) {
      super(Component.literal("Inspect Item"), FLPVTopBar.NavTab.INVENTORY);
      this.item = var1;
   }

   @Override
   public void tick() {
      super.tick();
      this.rotAngle += 0.6F;
      if (this.rotAngle >= 360.0F) {
         this.rotAngle -= 360.0F;
      }
   }

   @Override
   protected void renderMenuContent(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6) {
      PoseStack var7 = var1.pose();
      FLPVFont var8 = FLPVFont.get(32.0F);
      FLPVFont var9 = FLPVFont.get(26.0F);
      FLPVFont var10 = FLPVFont.get(20.0F);
      FLPVFont var11 = FLPVFont.get(16.0F);
      FLPVFont var12 = FLPVFont.get(20.0F);
      var1.fillGradient(0, 98, var2, var3, -2012016371, -301989888);
      String var13 = this.item != null ? this.item.name : "Предмет";
      int var14 = FLPVMenusDesign.drawHeaderBar(var1, var8, "ОСМОТР ПРЕДМЕТА", var2);
      int var15 = var2 / 2;
      int var16 = (var3 + var14) / 2 - 40;
      short var17 = 560;
      short var18 = 460;
      int var19 = var15 - var17 / 2;
      int var20 = var16 - var18 / 2;
      var1.fill(var19, var20, var19 + var17, var20 + var18, -804582904);
      int var21 = this.item != null && this.item.quality != null ? this.item.quality.color : -9409946;
      FLPVMenusDesign.drawOutline(var1, var19, var20, var17, var18, 2, var21);
      ResourceLocation var22 = FLPVInventoryScreen.getItemTexture(this.item);
      if (var22 != null) {
         short var23 = 240;
         int var24 = var15 - var23 / 2;
         int var25 = var16 - var23 / 2 - 20;
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         var1.blit(var22, var24, var25, 0.0F, 0.0F, var23, var23, var23, var23);
         RenderSystem.disableBlend();
      } else if (this.item != null) {
         ItemStack var31 = FLPVKits.getKitItemStackForName(this.item.name);
         if (var31 != null && !var31.isEmpty()) {
            var7.pushPose();
            var7.translate(var15, var16 - 20, 150.0F);
            var7.mulPose(Axis.YP.rotationDegrees(this.rotAngle));
            var7.scale(160.0F, -160.0F, 160.0F);
            Minecraft.getInstance()
               .getItemRenderer()
               .renderStatic(var31, ItemDisplayContext.GUI, 15728880, OverlayTexture.NO_OVERLAY, var7, var1.bufferSource(), Minecraft.getInstance().level, 0);
            var1.bufferSource().endBatch();
            var7.popPose();
         }
      }

      int var32 = var20 + var18 - 120;
      var9.drawCentered(var7, var13, var15, var32, -1);
      String var33 = this.item != null && this.item.quality != null ? this.item.quality.label : "Базовое";
      var10.drawCentered(var7, var33.toUpperCase(Locale.ROOT), var15, var32 + var9.getLineHeight() + 6, var21);
      if (this.item != null && this.item.description != null && !this.item.description.isBlank()) {
         List<String> var34 = var11.wrap(this.item.description, var17 - 60);
         int var26 = var32 + var9.getLineHeight() + var10.getLineHeight() + 12;

         for (String var28 : var34) {
            var11.drawCentered(var7, var28, var15, var26, -7699842);
            var26 += var11.getLineHeight() + 4;
         }
      }

      short var35 = 240;
      byte var36 = 50;
      int var37 = var15 - var35 / 2;
      int var38 = var20 + var18 + 28;
      boolean var29 = var4 >= var37 && var4 <= var37 + var35 && var5 >= var38 && var5 <= var38 + var36;
      this.backHover = lerp(this.backHover, var29 ? 1.0F : 0.0F, 0.25F);
      int var30 = FLPVTopBar.interpolateColor(-15133167, -14080995, this.backHover);
      var1.fill(var37, var38, var37 + var35, var38 + var36, var30);
      FLPVMenusDesign.drawOutline(var1, var37, var38, var35, var36, 2, var29 ? -2307672 : -11319238);
      var12.drawCentered(var7, "НАЗАД", var15, var38 + (var36 - var12.getLineHeight()) / 2, -1);
   }

   @Override
   protected boolean onMenuMouseClicked(int var1, int var2, int var3) {
      if (var3 == 0) {
         int var4 = (int)(this.width / this.getScale());
         short var5 = 1080;
         short var6 = 158;
         int var7 = var4 / 2;
         int var8 = (var5 + var6) / 2 - 40;
         short var9 = 460;
         int var10 = var8 - var9 / 2;
         short var11 = 240;
         byte var12 = 50;
         int var13 = var7 - var11 / 2;
         int var14 = var10 + var9 + 28;
         if (var1 >= var13 && var1 <= var13 + var11 && var2 >= var14 && var2 <= var14 + var12) {
            Minecraft.getInstance().setScreen(new FLPVInventoryScreen());
            FLPVMenusDesign.playClickSound();
            return true;
         }
      }

      return false;
   }

   private static float lerp(float var0, float var1, float var2) {
      return var0 + (var1 - var0) * var2;
   }
}
