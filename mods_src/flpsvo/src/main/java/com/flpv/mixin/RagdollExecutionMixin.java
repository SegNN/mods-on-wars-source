package com.flpv.mixin;

import com.flpv.client.kpz.FLPVExecutionClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.raiiiden.ragdollified.client.ClientRagdoll"},
   remap = false
)
public class RagdollExecutionMixin {
   @Inject(
      method = {"<init>"},
      at = {@At("TAIL")},
      remap = false,
      require = 0
   )
   private void flpv$lastPose(CallbackInfo var1) {
      FLPVExecutionClient.corpse(this);
   }
}
