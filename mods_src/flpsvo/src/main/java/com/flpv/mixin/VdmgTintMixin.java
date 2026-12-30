package com.flpv.mixin;

import com.flpv.client.vehicledmg.VehicleDamageClient;
import minecrafttransportsimulator.baseclasses.TransformationMatrix;
import minecrafttransportsimulator.entities.components.AEntityD_Definable;
import minecrafttransportsimulator.rendering.RenderableData;
import minecrafttransportsimulator.rendering.RenderableModelObject;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {RenderableModelObject.class},
   remap = false
)
public abstract class VdmgTintMixin {
   @Shadow
   @Final
   public RenderableData renderable;

   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      require = 0
   )
   private void flpv$vdmgTint(AEntityD_Definable<?> var1, TransformationMatrix var2, boolean var3, float var4, CallbackInfo var5) {
      VehicleDamageClient.applyTint(this.renderable, var1);
   }
}
