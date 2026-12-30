package com.flpv.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Entity.class})
public abstract class ShadedWarOperatorAnchorMixin {
   @Inject(
      method = {"m_19890_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void flpv$keepDroneOperatorInPlace(double var1, double var3, double var5, float var7, float var8, CallbackInfo var9) {
      if ((Object)this instanceof ServerPlayer var10) {
         Entity var11 = var10.getCamera();
         if (var11 != null && var11 != var10 && var11.getClass().getName().startsWith("com.fullfud.fullfud.")) {
            if (var1 == var11.getX() && var3 == var11.getY() && var5 == var11.getZ()) {
               var9.cancel();
            }
         }
      }
   }
}
