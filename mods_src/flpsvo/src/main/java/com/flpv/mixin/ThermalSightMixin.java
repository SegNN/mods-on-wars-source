package com.flpv.mixin;

import com.flpv.client.view.ThermalSight;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EntityRenderDispatcher.class})
public class ThermalSightMixin {
   @Inject(
      method = {"shouldRender", "m_114397_"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$thermalSight(Entity var1, Frustum var2, double var3, double var5, double var7, CallbackInfoReturnable<Boolean> var9) {
      if (var9.getReturnValueZ() && ThermalSight.hides(var1, var3, var5, var7)) {
         var9.setReturnValue(false);
      }
   }
}
