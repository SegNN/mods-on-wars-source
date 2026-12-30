package ivf.forge.mixin;

import ivf.forge.aircraft.ah1z.client.Ah1zClient;
import ivf.forge.aircraft.ah1z.client.Ah1zTssClient;
import ivf.forge.aircraft.client.Su25Client;
import ivf.forge.aircraft.f16.client.F16Client;
import ivf.forge.aircraft.helictl.client.HelicopterClient;
import ivf.forge.aircraft.mi8.client.Mi8Client;
import ivf.forge.client.HumveeClient;
import ivf.forge.client.WeaponAimClient;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({Entity.class})
public abstract class GunnerAimMixin {
   @Inject(
      method = {"turn"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void ivf$su25Stick(double yaw, double pitch, CallbackInfo ci) {
      if (Ah1zTssClient.mouseTurn((Entity)(Object)this, yaw, pitch)) {
         ci.cancel();
      } else if (Su25Client.mouseTurn((Entity)(Object)this, yaw, pitch)) {
         ci.cancel();
      } else if (F16Client.mouseTurn((Entity)(Object)this, yaw, pitch)) {
         ci.cancel();
      } else if (HelicopterClient.mouseTurn((Entity)(Object)this, yaw, pitch)) {
         ci.cancel();
      } else if (!Mi8Client.mouseTurn((Entity)(Object)this, yaw, pitch)) {
         Ah1zClient.mouseTurn((Entity)(Object)this, yaw, pitch);
      }
   }

   @Inject(
      method = {"turn"},
      at = {@At("HEAD")}
   )
   private void ivf$continuousYaw(double yaw, double pitch, CallbackInfo ci) {
      WeaponAimClient.mouseTurn((Entity)(Object)this, yaw);
      HumveeClient.Events.bikeMouseTurn((Entity)(Object)this, yaw, pitch);
   }

   @Inject(
      method = {"turn"},
      at = {@At("TAIL")}
   )
   private void ivf$boundedAim(double yaw, double pitch, CallbackInfo ci) {
      WeaponAimClient.constrain((Entity)(Object)this);
      HumveeClient.Events.constrainBikeLook((Entity)(Object)this);
   }
}
