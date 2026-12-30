package com.flpv.mixin;

import com.flpv.client.FLPVBuildMode;
import com.flpv.client.FLPVVehicleSpawnMode;
import com.flpv.client.couple.CarryClient;
import com.flpv.client.face.MedClient;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Camera.class})
public abstract class FLPVBuildCameraMixin {
   @Shadow(
      remap = false,
      aliases = {"m_90584_"}
   )
   protected abstract void setPosition(double var1, double var3, double var5);

   @Shadow(
      remap = false,
      aliases = {"m_90572_"}
   )
   protected abstract void setRotation(float var1, float var2);

   @Inject(
      method = {"setup", "m_90575_"},
      at = {@At("TAIL")},
      remap = false
   )
   private void flpv$buildCam(BlockGetter var1, Entity var2, boolean var3, boolean var4, float var5, CallbackInfo var6) {
      if (FLPVBuildMode.active) {
         this.setRotation(var2.getViewYRot(var5), var2.getViewXRot(var5));
         this.setPosition(FLPVBuildMode.lerpCamX(var5), FLPVBuildMode.lerpCamY(var5), FLPVBuildMode.lerpCamZ(var5));
      } else if (FLPVVehicleSpawnMode.active) {
         this.setRotation(var2.getViewYRot(var5), var2.getViewXRot(var5));
         this.setPosition(FLPVVehicleSpawnMode.lerpCamX(var5), FLPVVehicleSpawnMode.lerpCamY(var5), FLPVVehicleSpawnMode.lerpCamZ(var5));
      } else if (!var3) {
         Vec3 var7 = CarryClient.eye(var2, var5);
         if (var7 == null) {
            var7 = MedClient.eye(var2, var5);
         }

         if (var7 != null) {
            this.setPosition(var7.x, var7.y, var7.z);
         }
      }
   }
}
