package com.flpv.mixin.inbound.client;

import com.flpv.client.OpZoom;
import com.flpv.inbound.client.aim.Designator;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({MouseHandler.class})
public abstract class MouseHandlerMixin {
   @Shadow(
      aliases = {"f_91516_"},
      remap = false
   )
   private double accumulatedDX;
   @Shadow(
      aliases = {"f_91517_"},
      remap = false
   )
   private double accumulatedDY;

   @Inject(
      method = {"turnPlayer", "m_91523_"},
      at = {@At("HEAD")},
      remap = false,
      require = 0
   )
   private void inbound$scale(CallbackInfo var1) {
      double var2 = Designator.turnScale() * OpZoom.turnScale();
      if (var2 != 1.0) {
         this.accumulatedDX *= var2;
         this.accumulatedDY *= var2;
      }
   }
}
