package com.flpv.mixin;

import mcinterface1201.BuilderEntityRenderForwarder;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {BuilderEntityRenderForwarder.class},
   remap = false
)
public abstract class IvForwarderTickMixin {
   @Shadow
   protected Player playerFollowing;

   @Inject(
      method = {"baseTick", "m_6075_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$seldom(CallbackInfo var1) {
      BuilderEntityRenderForwarder var2 = (BuilderEntityRenderForwarder)(Object)this;
      Player var3 = this.playerFollowing;
      if (var3 != null && var2.tickCount % 20 != 0 && !var2.level().isClientSide && var2.playersRequestingData.isEmpty()) {
         if (var3.isAlive() && var3.level() == var2.level() && var3.distanceToSqr(var2) < 144.0) {
            var1.cancel();
         }
      }
   }
}
