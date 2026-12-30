package ivf.forge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.client.DriverPoseClient;
import ivf.forge.client.launcher.LauncherPoseClient;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({PlayerRenderer.class})
public abstract class DriverPlayerRenderMixin {
   @Inject(
      method = {"render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = {@At("HEAD")}
   )
   private void ivfDriverBegin(AbstractClientPlayer p, float yaw, float partial, PoseStack pose, MultiBufferSource out, int light, CallbackInfo ci) {
      DriverPoseClient.begin(p, partial, pose);
      LauncherPoseClient.begin(p, partial);
      DriverPoseClient.swapModel((PlayerRenderer)(Object)this, p);
   }

   @Inject(
      method = {"render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"},
      at = {@At("RETURN")}
   )
   private void ivfDriverEnd(AbstractClientPlayer p, float yaw, float partial, PoseStack pose, MultiBufferSource out, int light, CallbackInfo ci) {
      LauncherPoseClient.end();
      DriverPoseClient.restoreModel((PlayerRenderer)(Object)this);
      DriverPoseClient.end();
   }
}
