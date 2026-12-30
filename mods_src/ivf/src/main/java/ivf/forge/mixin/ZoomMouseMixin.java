package ivf.forge.mixin;

import ivf.forge.client.VehicleZoom;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({Entity.class})
public abstract class ZoomMouseMixin {
   @ModifyVariable(
      method = {"turn"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 0
   )
   private double ivf$zoomYaw(double yaw) {
      return this.ivf$local() ? yaw * VehicleZoom.mouseScale() : yaw;
   }

   @ModifyVariable(
      method = {"turn"},
      at = @At("HEAD"),
      argsOnly = true,
      ordinal = 1
   )
   private double ivf$zoomPitch(double pitch) {
      return this.ivf$local() ? pitch * VehicleZoom.mouseScale() : pitch;
   }

   private boolean ivf$local() {
      return (Object)this instanceof LocalPlayer;
   }
}
