package com.flpv.mixin;

import com.flpv.client.couple.CarryClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerRenderer.class})
public abstract class PlayerRendererLookScaleMixin {
   @Inject(
      method = {"scale(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;F)V", "m_7546_(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;F)V"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$lookScale(AbstractClientPlayer var1, PoseStack var2, float var3, CallbackInfo var4) {
      float var5 = CarryClient.tall(var1);
      if (var5 != 1.0F) {
         var2.scale(var5, var5, var5);
      }
   }
}
