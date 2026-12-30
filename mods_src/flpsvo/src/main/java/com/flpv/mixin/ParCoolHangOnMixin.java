package com.flpv.mixin;

import com.alrex.parcool.api.action.ContinuableAction;
import com.alrex.parcool.common.action.impl.HangOn;
import com.flpv.compat.parcool.FLPVClingBlacklist;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {HangOn.class},
   remap = false
)
public abstract class ParCoolHangOnMixin extends ContinuableAction {
   private ParCoolHangOnMixin() {
      super(null, null);
   }

   @Inject(
      method = {"canStart"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void flpv$noStartOnBlacklisted(CallbackInfoReturnable<Boolean> var1) {
      if (var1.getReturnValueZ()) {
         Player var2 = this.parkourability.player();
         if (FLPVClingBlacklist.isForbiddenCling(var2, var2.getLookAngle())) {
            FLPVClingBlacklist.tell(var2);
            var1.setReturnValue(false);
         }
      }
   }

   @Inject(
      method = {"canContinue"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void flpv$letGoOfBlacklisted(CallbackInfoReturnable<Boolean> var1) {
      if (var1.getReturnValueZ()) {
         HangOn var2 = (HangOn)(Object)this;
         Vec3 var3 = var2.getWallVec(1.0F);
         Player var4 = this.parkourability.player();
         if (var3 != null && FLPVClingBlacklist.isForbiddenCling(var4, var3)) {
            FLPVClingBlacklist.tell(var4);
            var1.setReturnValue(false);
         }
      }
   }
}
