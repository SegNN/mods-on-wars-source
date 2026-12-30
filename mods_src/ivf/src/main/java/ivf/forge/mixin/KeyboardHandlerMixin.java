package ivf.forge.mixin;

import ivf.forge.aircraft.ah1z.client.Ah1zTssClient;
import ivf.forge.aircraft.frame.client.CockpitKeyGuard;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({KeyboardHandler.class})
public abstract class KeyboardHandlerMixin {
   @Inject(
      method = {"keyPress"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void ivf$cockpitKeys(long window, int key, int scanCode, int action, int modifiers, CallbackInfo ci) {
      if (Ah1zTssClient.takeKey(key, scanCode, action)) {
         ci.cancel();
      } else {
         if (CockpitKeyGuard.swallowsKey(key, scanCode, action)) {
            ci.cancel();
         }
      }
   }
}
