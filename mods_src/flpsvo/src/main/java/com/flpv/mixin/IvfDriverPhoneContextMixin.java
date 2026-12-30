package com.flpv.mixin;

import com.flpv.client.c4.FLPVPhoneClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"ivf.forge.client.DriverPoseClient$Context"},
   remap = false
)
public abstract class IvfDriverPhoneContextMixin {
   @Shadow
   @Final
   AbstractClientPlayer player;
   @Shadow
   boolean animatedHands;

   @Inject(
      method = {"<init>(Lnet/minecraft/client/player/AbstractClientPlayer;FLcom/mojang/blaze3d/vertex/PoseStack;)V"},
      at = {@At("RETURN")},
      require = 0
   )
   private void flpv$phoneHands(AbstractClientPlayer var1, float var2, PoseStack var3, CallbackInfo var4) {
      try {
         if (this.animatedHands && FLPVPhoneClient.holdsPhone(this.player)) {
            this.animatedHands = false;
         }
      } catch (Throwable var6) {
      }
   }
}
