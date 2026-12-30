package ivf.forge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.client.DriverPoseClient;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ModelPart.class},
   priority = 1
)
public abstract class DriverPartMixin {
   @Inject(
      method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void ivfBentLimb(PoseStack pose, VertexConsumer out, int light, int overlay, float r, float g, float b, float a, CallbackInfo ci) {
      if (DriverPoseClient.renderPart((ModelPart)(Object)this, pose, out, light, overlay, r, g, b, a)) {
         ci.cancel();
      }
   }
}
