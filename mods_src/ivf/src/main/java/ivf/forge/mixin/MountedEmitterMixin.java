package ivf.forge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.client.RebMountClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityRenderDispatcher.class})
public abstract class MountedEmitterMixin {
   private static final String DRAW = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";

   @Inject(
      method = {"render"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"
      )}
   )
   private void ivf$emitterBefore(
      Entity entity, double x, double y, double z, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light, CallbackInfo callback
   ) {
      RebMountClient.before(entity, x, y, z, partial, stack);
   }

   @Inject(
      method = {"render"},
      require = 0,
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;render(Lnet/minecraft/world/entity/Entity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
         shift = Shift.AFTER
      )}
   )
   private void ivf$emitterAfter(
      Entity entity, double x, double y, double z, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light, CallbackInfo callback
   ) {
      RebMountClient.after(entity, stack);
   }
}
