package ivf.forge.mixin;

import ivf.forge.vehicle.HumveeEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({Entity.class})
public abstract class StandingRiderMixin {
   @Inject(
      method = {"isPassenger()Z"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void ivf$standingIsNotRiding(CallbackInfoReturnable<Boolean> result) {
      if (HumveeEntity.renderingStanding == (Object)this) {
         result.setReturnValue(false);
      }
   }
}
