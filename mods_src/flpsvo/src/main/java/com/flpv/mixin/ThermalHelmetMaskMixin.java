package com.flpv.mixin;

import com.flpv.client.view.ThermalHelmet;
import com.tacz.guns.client.renderer.scope.ScopeThermalRenderer;
import com.tacz.guns.client.renderer.scope.ScopeThermalRenderer.ThermalBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {ScopeThermalRenderer.class},
   remap = false
)
public abstract class ThermalHelmetMaskMixin {
   @Shadow
   private static ShaderInstance shader;
   @Unique
   private static boolean flpv$forHelmet;

   @Inject(
      method = {"enabled"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$helmet(CallbackInfoReturnable<Boolean> var0) {
      flpv$forHelmet = !var0.getReturnValueZ() && shader != null && ThermalHelmet.wantsMask();
      if (flpv$forHelmet) {
         var0.setReturnValue(true);
      }
   }

   @Inject(
      method = {"wrap"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private static void flpv$near(MultiBufferSource var0, Entity var1, CallbackInfoReturnable<MultiBufferSource> var2) {
      if (var2.getReturnValue() instanceof ThermalBuffers var3 && flpv$forHelmet && ThermalHelmet.tooFar(var1)) {
         var2.setReturnValue(var3.source());
      }
   }
}
