package com.flpv.mixin;

import com.flpv.kit.client.BentDraw;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"ivf.forge.client.DriverPoseClient"},
   remap = false
)
public abstract class IvfBentLimbMixin {
   @Inject(
      method = {"bent"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private static void flpv$bent(
      PoseStack var0,
      VertexConsumer var1,
      List<?> var2,
      @Coerce Object var3,
      double var4,
      double var6,
      double var8,
      double var10,
      int var12,
      int var13,
      float var14,
      float var15,
      float var16,
      float var17,
      CallbackInfo var18
   ) {
      if (BentDraw.draw(var0, var1, var2, var3, var4, var6, var8, var10, var12, var13, var14, var15, var16, var17)) {
         var18.cancel();
      }
   }
}
