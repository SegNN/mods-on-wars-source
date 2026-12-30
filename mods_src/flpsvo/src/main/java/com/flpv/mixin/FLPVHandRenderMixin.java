package com.flpv.mixin;

import com.flpv.client.FLPVBuildMode;
import com.flpv.client.FLPVVehicleSpawnMode;
import com.flpv.client.hangar.FLPVHangarClient;
import com.flpv.item.FLPVItems;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemInHandRenderer.class})
public abstract class FLPVHandRenderMixin {
   @Inject(
      method = {"renderPlayerArm", "m_109346_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void flpv$hideVanillaArmForShovel(PoseStack var1, MultiBufferSource var2, int var3, float var4, float var5, HumanoidArm var6, CallbackInfo var7) {
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.enableDepthTest();
      RenderSystem.depthFunc(515);
      RenderSystem.depthMask(true);
      RenderSystem.enableCull();
      LocalPlayer var8 = Minecraft.getInstance().player;
      if (var8 != null) {
         InteractionHand var9 = var6 == var8.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
         if (var8.getItemInHand(var9).is((Item)FLPVItems.SHOVEL.get())) {
            var7.cancel();
         }
      }
   }

   @Inject(
      method = {"renderHandsWithItems", "m_109314_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void flpv$hideInBuildMode(float var1, PoseStack var2, BufferSource var3, LocalPlayer var4, int var5, CallbackInfo var6) {
      if (!FLPVBuildMode.active && !FLPVVehicleSpawnMode.active && !FLPVHangarClient.active()) {
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.enableDepthTest();
         RenderSystem.depthFunc(515);
         RenderSystem.depthMask(true);
         RenderSystem.enableCull();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
      } else {
         var6.cancel();
      }
   }

   @Inject(
      method = {"renderHandsWithItems", "m_109314_"},
      at = {@At("TAIL")},
      remap = false
   )
   private void flpv$afterRenderHands(float var1, PoseStack var2, BufferSource var3, LocalPlayer var4, int var5, CallbackInfo var6) {
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.enableDepthTest();
      RenderSystem.depthFunc(515);
      RenderSystem.depthMask(true);
      RenderSystem.enableCull();
   }
}
