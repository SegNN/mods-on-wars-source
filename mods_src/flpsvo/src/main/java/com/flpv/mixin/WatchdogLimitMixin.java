package com.flpv.mixin;

import com.flpv.FLPV;
import net.minecraft.server.dedicated.DedicatedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {DedicatedServer.class},
   priority = 500
)
public abstract class WatchdogLimitMixin {
   @Inject(
      method = {"getMaxTickLength", "m_139669_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$patience(CallbackInfoReturnable<Long> var1) {
      long var2 = (Long)var1.getReturnValue();
      long var4 = Integer.getInteger("flpv.watchdogSeconds", 180).intValue() * 1000L;
      if (var2 > 0L && var2 < var4) {
         FLPV.LOGGER.info("The watchdog waits {} s instead of {} s", var4 / 1000L, var2 / 1000L);
         var1.setReturnValue(var4);
      }
   }
}
