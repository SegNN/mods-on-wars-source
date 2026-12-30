package ivf.forge.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({GameRenderer.class})
public abstract class FarPlaneMixin {
   private static final float FAR_PLANE = 3200.0F;

   @Inject(
      method = {"getDepthFar"},
      at = {@At("RETURN")},
      cancellable = true
   )
   private void ivf$farPlane(CallbackInfoReturnable<Float> cir) {
      if (cir.getReturnValueF() < 3200.0F) {
         cir.setReturnValue(3200.0F);
      }
   }
}
