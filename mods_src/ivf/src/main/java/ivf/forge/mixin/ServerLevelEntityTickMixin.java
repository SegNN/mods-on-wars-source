package ivf.forge.mixin;

import ivf.forge.vehicle.ServerLoad;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ServerLevel.class})
public abstract class ServerLevelEntityTickMixin {
   @Inject(
      method = {"tickNonPassenger"},
      at = {@At("HEAD")}
   )
   private void ivf$entityBegin(Entity entity, CallbackInfo ci) {
      ServerLoad.entityBegin();
   }

   @Inject(
      method = {"tickNonPassenger"},
      at = {@At("RETURN")}
   )
   private void ivf$entityEnd(Entity entity, CallbackInfo ci) {
      ServerLoad.entityEnd(entity);
   }
}
