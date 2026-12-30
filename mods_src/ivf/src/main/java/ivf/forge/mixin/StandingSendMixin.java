package ivf.forge.mixin;

import ivf.forge.vehicle.StandingNetwork;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LocalPlayer.class})
public abstract class StandingSendMixin {
   @Inject(
      method = {"sendPosition"},
      at = {@At("HEAD")}
   )
   private void ivf$footing(CallbackInfo callback) {
      StandingNetwork.beforeMovement((LocalPlayer)(Object)this);
   }
}
