package ivf.forge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.client.Bmp2Client;
import ivf.forge.client.DriverPoseClient;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin({LivingEntityRenderer.class})
public abstract class DriverBodyYawMixin {
   @Shadow
   protected abstract void setupRotations(LivingEntity var1, PoseStack var2, float var3, float var4, float var5);

   @Redirect(
      method = {"render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;setupRotations(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V"
      )
   )
   private void ivfSeatYaw(LivingEntityRenderer<?, ?> renderer, LivingEntity person, PoseStack pose, float age, float yaw, float partial) {
      this.setupRotations(person, pose, age, Bmp2Client.bodyYaw(person, DriverPoseClient.bodyYaw(person, yaw)), partial);
   }

   @Redirect(
      method = {"render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V"
      )
   )
   private <T extends Entity> void ivfSeatHead(EntityModel<T> model, T person, float swing, float amount, float age, float yaw, float pitch) {
      model.setupAnim(
         person, swing, amount, age, person instanceof LivingEntity living ? Bmp2Client.headYaw(living, DriverPoseClient.headYaw(living, yaw)) : yaw, pitch
      );
   }
}
