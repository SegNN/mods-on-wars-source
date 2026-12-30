package ivf.forge.mixin;

import ivf.forge.aircraft.frame.MtsAircraftHits;
import java.util.List;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(
   targets = {"mcinterface1201.WrapperWorld"},
   remap = false
)
public abstract class MtsAircraftHitsMixin {
   @Shadow
   @Final
   protected Level world;

   @Inject(
      method = {"attackEntities"},
      at = {@At("RETURN")},
      cancellable = true,
      remap = false
   )
   private void ivf$airframes(@Coerce Object damage, @Coerce Object motion, boolean list, CallbackInfoReturnable<List<?>> result) {
      if (list) {
         result.setReturnValue(MtsAircraftHits.append(this.world, damage, motion, (List<?>)result.getReturnValue()));
      }
   }
}
