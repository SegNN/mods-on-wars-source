package ivf.forge.mixin;

import ivf.forge.vehicle.RebMount;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(
   targets = {"com.fullfud.fullfud.common.entity.RebEmitterEntity"},
   remap = false
)
public abstract class RebEmitterDamageMixin {
   @Inject(
      method = {"dropContents"},
      at = {@At("HEAD")},
      cancellable = true,
      remap = false
   )
   private void ivf$breakMountedEmitter(CallbackInfo callback) {
      if (RebMount.breakMounted((Entity)(Object)this)) {
         callback.cancel();
      }
   }
}
