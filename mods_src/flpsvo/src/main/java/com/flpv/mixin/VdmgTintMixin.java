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

   @Shadow @Final private java.util.List<Double[]> treadPoints;
   @org.spongepowered.asm.mixin.Unique private ru.front.field.client.TrackPath field$profile;
   @org.spongepowered.asm.mixin.Unique private java.util.List<Double[]> field$points;

   @Inject(method="doTreadRendering",at=@At("HEAD"),require=0)
   private void field$support(minecrafttransportsimulator.entities.instances.PartGroundDevice tread,float partial,CallbackInfo ci){
      if(field$profile==null)field$profile=new ru.front.field.client.TrackPath();
      field$points=field$profile.path(treadPoints,tread,partial);
   }

   @org.spongepowered.asm.mixin.injection.Redirect(method="doTreadRendering",
      at=@At(value="FIELD",target="Lminecrafttransportsimulator/rendering/RenderableModelObject;treadPoints:Ljava/util/List;"),require=0)
   private java.util.List<Double[]> field$deformed(RenderableModelObject instance){
      return field$points!=null?field$points:treadPoints;
   }

   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      require = 0
   )
   private void flpv$vdmgTint(AEntityD_Definable<?> var1, TransformationMatrix var2, boolean var3, float var4, CallbackInfo var5) {
      VehicleDamageClient.applyTint(this.renderable, var1);
   }
}
