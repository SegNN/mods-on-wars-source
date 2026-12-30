package com.fullfud.fullfud.mixin.client;

import com.fullfud.fullfud.client.FpvThermalVision;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntityRenderer.class})
public abstract class LivingEntityRendererThermalMixin {
   @ModifyVariable(
      method = {"render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private int fullfud$thermalLight(int packedLight) {
      return FpvThermalVision.isActive() ? 15728880 : packedLight;
   }

   @Inject(
      method = {"getOverlayCoords"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void fullfud$thermalWhite(LivingEntity entity, float whiteOverlayProgress, CallbackInfoReturnable<Integer> cir) {
      if (FpvThermalVision.isActive()) {
         cir.setReturnValue(OverlayTexture.pack(OverlayTexture.u(1.0F), OverlayTexture.v(false)));
      }
   }
}
