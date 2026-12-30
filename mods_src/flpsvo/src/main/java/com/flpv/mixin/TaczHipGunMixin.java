package com.flpv.mixin;

import com.flpv.client.gunpose.GunLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.tacz.guns.client.renderer.other.HumanoidOffhandRender"},
   remap = false
)
public abstract class TaczHipGunMixin {
   @Inject(
      method = {"renderGun"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$onBody(LivingEntity var0, PoseStack var1, MultiBufferSource var2, int var3, CallbackInfo var4) {
      if (var0 instanceof AbstractClientPlayer && GunLayer.on()) {
         var4.cancel();
      } else {
         var1.pushPose();
         if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(var0) instanceof LivingEntityRenderer var5 && var5.getModel() instanceof HumanoidModel var6) {
            var6.body.translateAndRotate(var1);
         }
      }
   }

   @Inject(
      method = {"renderGun"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private static void flpv$offBody(LivingEntity var0, PoseStack var1, MultiBufferSource var2, int var3, CallbackInfo var4) {
      var1.popPose();
   }
}
