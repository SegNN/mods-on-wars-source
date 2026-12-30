package com.flpv.mixin;

import com.flpv.client.kpz.FLPVExecutionClient;
import com.flpv.compat.emf.EmfPoseCompat;
import com.flpv.explosives.client.MinePlantClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemInHandLayer.class})
public class EmfHeldItemMixin {
   @Inject(
      method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", "m_6494_(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$noItemWhileHanging(
      PoseStack var1,
      MultiBufferSource var2,
      int var3,
      LivingEntity var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      CallbackInfo var11
   ) {
      if (var4 instanceof Player var12
         && (EmfPoseCompat.hidesHeldItems(var12) || FLPVExecutionClient.drawsKnife(var12.getId()) || MinePlantClient.posing(var12))) {
         var11.cancel();
      }
   }
}
