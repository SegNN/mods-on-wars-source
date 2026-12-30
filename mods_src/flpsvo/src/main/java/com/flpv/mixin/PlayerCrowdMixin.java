package com.flpv.mixin;

import com.flpv.util.FLPVCrowd;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({LivingEntity.class})
public class PlayerCrowdMixin {
   @Inject(
      method = {"isPushable", "m_6094_"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false,
      require = 0
   )
   private void flpv$noPushAtRecruiter(CallbackInfoReturnable<Boolean> var1) {
      if (FLPVCrowd.noPush((LivingEntity)(Object)this)) {
         var1.setReturnValue(false);
      }
   }
}
