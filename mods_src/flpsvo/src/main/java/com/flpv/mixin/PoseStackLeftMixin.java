package com.flpv.mixin;

import com.flpv.FLPV;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LevelRenderer.class})
public abstract class PoseStackLeftMixin {
   @Unique
   private static long flpv$told;

   @Inject(
      method = {"checkPoseStack", "m_109588_"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void flpv$takeOff(PoseStack var1, CallbackInfo var2) {
      int var3;
      for (var3 = 0; var3 < 256 && !var1.clear(); var3++) {
         var1.popPose();
      }

      long var4 = System.currentTimeMillis();
      if (var3 > 0 && var4 - flpv$told > 10000L) {
         flpv$told = var4;
         FLPV.LOGGER.warn("[FLPV] world picture: {} places were left on the pose stack, the game would have closed here", var3);
      }
   }
}
