package com.flpv.mixin;

import com.flpv.client.gui.FLPVVehicleResupplyScreen;
import com.flpv.client.gui.reforger.ReforgerInventoryScreen;
import com.flpv.client.hud.ModernHudRenderer;
import com.flpv.compat.FLPVTaczHud;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.gui.overlay.GunHudOverlay;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.client.resource.index.ClientGunIndex;
import com.tacz.guns.config.client.RenderConfig;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GunHudOverlay.class})
public abstract class TacZGunHudMixin {
   @Shadow(
      remap = false
   )
   private static int cacheMaxAmmoCount;
   @Shadow(
      remap = false
   )
   private static int cacheInventoryAmmoCount;

   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void flpv$customGunHud(ForgeGui var1, GuiGraphics var2, float var3, int var4, int var5, CallbackInfo var6) {
      Minecraft var7 = Minecraft.getInstance();
      if (var7.screen instanceof ReforgerInventoryScreen || var7.screen instanceof FLPVVehicleResupplyScreen || var7.screen != null) {
         var6.cancel();
      } else if ((Boolean)RenderConfig.GUN_HUD_ENABLE.get()) {
         LocalPlayer var8 = var7.player;
         if (var8 != null) {
            ItemStack var9 = var8.getMainHandItem();
            if (var9.getItem() instanceof IGun var10) {
               ResourceLocation var20 = var10.getGunId(var9);
               GunData var12 = TimelessAPI.getClientGunIndex(var20).<GunData>map(ClientGunIndex::getGunData).orElse(null);
               GunDisplayInstance var13 = (GunDisplayInstance)TimelessAPI.getGunDisplay(var9).orElse(null);
               if (var12 != null && var13 != null) {
                  boolean var14 = var10.useInventoryAmmo(var9);
                  FLPVTaczHud.countAmmo(var8, var9, var12, var10, var14);
                  boolean var15 = var10.hasBulletInBarrel(var9) && var12.getBolt() != Bolt.OPEN_BOLT;
                  int var16 = (var14 ? cacheInventoryAmmoCount : var10.getCurrentAmmoCount(var9)) + (var15 ? 1 : 0);
                  int var17 = cacheMaxAmmoCount;
                  int var18 = cacheInventoryAmmoCount;
                  int var19 = var17 > 0 ? var18 / var17 : var18;
                  var6.cancel();
                  ModernHudRenderer.renderWeaponHud(
                     var7, var2, var4, var5, var9, var13, var16, var17, var18, var19, ModernHudRenderer.resolveFireMode(var9), var3
                  );
               }
            }
         }
      }
   }

   private void flpv$drawHud(Minecraft var1, GuiGraphics var2, int var3, int var4, ItemStack var5, GunDisplayInstance var6, int var7, int var8, int var9) {
      Font var10 = var1.font;
      PoseStack var11 = var2.pose();
      ResourceLocation var12 = var6.getHUDTexture();
      float var13 = 0.56F;
      int var14 = var3 - 18;
      int var15 = var4 - 16;
      var11.pushPose();
      var11.translate(var14, var15, 0.0F);
      var11.scale(var13, var13, 1.0F);
      var11.translate(-var14, -var15, 0.0F);
      int var16 = var7 < var8 * 0.25 && var7 < 10 ? -43691 : -1;
      String var17 = String.format("%03d", Math.min(var7, 999));
      String var18 = String.format("%03d", Math.min(var9, 999));
      byte var19 = 8;
      byte var20 = 15;
      byte var21 = 3;
      float var22 = 2.2F;
      int var23 = (int)(var10.width(var17) * var22);
      int var24 = var10.width(var18);
      int var25 = var14 - var24 - 4;
      int var26 = var25 - var23;
      int var27 = var15 - var20 - 6 - (int)(9.0F * var22);
      var11.pushPose();
      var11.translate(var26, var27, 0.0F);
      var11.scale(var22, var22, 1.0F);
      var2.drawString(var10, var17, 0, 0, var16, false);
      var11.popPose();
      var2.drawString(var10, var18, var25 + 2, var27 + 2, -5592406, false);
      int var28 = var26 - 12;
      var2.fill(var28, var27, var28 + 2, var15, -1);
      int var29 = var15 - var20;
      int var30 = var28 + 5;
      int var31 = Math.max(0, (var14 - var30) / (var19 + var21));
      int var32 = Math.max(0, Math.min(Math.min(var9, var31), 8));
      int var33 = var32 * (var19 + var21);
      int var34 = var14 - var33;
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();

      for (int var35 = 0; var35 < var32; var35++) {
         this.flpv$drawMag(var2, var34 + var35 * (var19 + var21), var29, var19, var20);
      }

      RenderSystem.setShader(GameRenderer::getPositionTexShader);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.enableBlend();
      float var42 = 2.0F;
      byte var36 = 39;
      byte var37 = 13;
      int var38 = (int)(var36 * var42);
      int var39 = var28 - 10 - var38;
      int var40 = var27 + 6;
      var11.pushPose();
      var11.translate(var39, var40, 0.0F);
      var11.scale(var42, var42, 1.0F);
      var2.blit(var12, 0, 0, 0.0F, 0.0F, var36, var37, var36, var37);
      var11.popPose();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      String var41 = var5.getHoverName().getString();
      var2.drawString(var10, var41, var39, var40 - 12, -1, false);
      var11.popPose();
   }

   private void flpv$drawMag(GuiGraphics var1, int var2, int var3, int var4, int var5) {
      byte var6 = -1;
      var1.fill(var2 + 1, var3, var2 + var4 - 1, var3 + 2, var6);

      for (int var7 = 2; var7 < var5; var7++) {
         double var8 = (double)(var7 - 2) / (var5 - 2);
         int var10 = (int)Math.round(Math.sin(var8 * Math.PI * 0.5) * 3.0);
         var1.fill(var2 + 1 + var10, var3 + var7, var2 + var4 - 1 + var10, var3 + var7 + 1, var6);
      }
   }
}
