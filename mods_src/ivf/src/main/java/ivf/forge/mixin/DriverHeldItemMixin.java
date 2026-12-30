package ivf.forge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.client.DriverPoseClient;
import ivf.forge.client.launcher.LauncherPoseClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ItemInHandLayer.class})
public abstract class DriverHeldItemMixin {
   @Inject(
      method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void ivfWheelHands(
      PoseStack pose, MultiBufferSource out, int light, LivingEntity person, float a, float b, float c, float d, float e, float f, CallbackInfo ci
   ) {
      if (DriverPoseClient.seatedHands() || DriverPoseClient.firstBody() || LauncherPoseClient.held(pose, out, light, person)) {
         ci.cancel();
      }
   }
}
