package ivf.forge.mixin;

import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.client.AircraftPicking;
import ivf.forge.client.VehiclePicking;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import java.util.function.Predicate;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({GameRenderer.class})
public abstract class VehiclePickingMixin {
   @ModifyArg(
      method = {"pick"},
      index = 4,
      require = 0,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"
      )
   )
   private Predicate<Entity> ivfSkipTrackingEnvelopes(Predicate<Entity> predicate) {
      return e -> !(e instanceof HumveeEntity) && !(e instanceof Bmp2Entity) && !(e instanceof AircraftEntity) && predicate.test(e);
   }

   @Inject(
      method = {"pick"},
      at = {@At("RETURN")}
   )
   private void ivfPickParts(float partial, CallbackInfo callback) {
      VehiclePicking.pick(partial);
      AircraftPicking.pick(partial);
   }
}
