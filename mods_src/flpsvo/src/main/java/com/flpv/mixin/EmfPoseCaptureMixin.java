package com.flpv.mixin;

import com.flpv.compat.emf.EmfPoseCompat;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {PlayerModel.class},
   priority = 3500
)
public class EmfPoseCaptureMixin {
   @Inject(
      method = {"setupAnim", "m_6973_"},
      at = {@At("RETURN")},
      remap = false,
      require = 0
   )
   private void flpv$savePoses(LivingEntity var1, float var2, float var3, float var4, float var5, float var6, CallbackInfo var7) {
      if (var1 instanceof AbstractClientPlayer var8) {
         EmfPoseCompat.capture(var8, (PlayerModel<?>)(Object)this, var4);
      }
   }
}
