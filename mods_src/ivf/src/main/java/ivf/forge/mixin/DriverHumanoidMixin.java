package ivf.forge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.client.DriverPoseClient;
import ivf.forge.client.HandGestures;
import ivf.forge.client.launcher.LauncherPoseClient;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({HumanoidModel.class})
public abstract class DriverHumanoidMixin {
   @Inject(
      method = {"translateToHand(Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V"},
      at = {@At("HEAD")}
   )
   private void ivfPassengerItem(HumanoidArm arm, PoseStack pose, CallbackInfo ci) {
      DriverPoseClient.heldItemOffset(pose);
   }

   @Inject(
      method = {"setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"},
      at = {@At("TAIL")}
   )
   private void ivfDriverPose(LivingEntity person, float a, float b, float c, float d, float e, CallbackInfo ci) {
      DriverPoseClient.pose((HumanoidModel<?>)(Object)this, person);
      LauncherPoseClient.bind((HumanoidModel<?>)(Object)this, person);
      HandGestures.animate((HumanoidModel<?>)(Object)this, person);
   }

   @Inject(
      method = {"copyPropertiesTo(Lnet/minecraft/client/model/HumanoidModel;)V"},
      at = {@At("TAIL")}
   )
   private void ivfDriverArmor(HumanoidModel<?> target, CallbackInfo ci) {
      DriverPoseClient.copied(target);
      LauncherPoseClient.copied(target);
   }
}
