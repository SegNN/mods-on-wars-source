package ivf.forge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.client.AircraftHitboxRenderer;
import ivf.forge.client.VehicleHitboxes;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityRenderDispatcher.class})
public abstract class VehicleHitboxMixin {
   @Inject(
      method = {"renderHitbox"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void ivfRenderClickRegions(PoseStack stack, VertexConsumer vertices, Entity entity, float partial, CallbackInfo callback) {
      if (entity instanceof HumveeEntity vehicle) {
         VehicleHitboxes.draw(stack, vertices, vehicle, partial);
         callback.cancel();
      } else if (entity instanceof Bmp2Entity vehicle) {
         VehicleHitboxes.draw(stack, vertices, vehicle, partial);
         callback.cancel();
      } else if (entity instanceof AircraftEntity aircraft) {
         AircraftHitboxRenderer.draw(stack, vertices, aircraft, partial);
         callback.cancel();
      }
   }
}
