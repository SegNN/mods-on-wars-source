package ivf.forge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.vehicle.HumveeEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({LivingEntityRenderer.class})
public abstract class GunnerPoseMixin {
   @Redirect(
      method = {"render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/Entity;shouldRiderSit()Z",
         remap = false
      )
   )
   private boolean ivfStandingGunner(Entity vehicle, LivingEntity passenger, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
      return !(vehicle instanceof HumveeEntity humvee && humvee.isGunner(passenger) && !humvee.variant().seatedGunner()) && vehicle.shouldRiderSit();
   }
}
