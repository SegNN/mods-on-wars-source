package com.flpv.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.playercorpses.entity.CorpseEntity"},
   remap = false
)
public abstract class CorpseEntityMixin {
   @Inject(
      method = {"m_8119_", "tick"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void onCorpseTick(CallbackInfo var1) {
      ((Entity)(Object)this).discard();
      var1.cancel();
   }
}
