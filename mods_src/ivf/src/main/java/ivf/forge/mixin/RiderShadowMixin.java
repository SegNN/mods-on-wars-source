package ivf.forge.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.client.RiderSeats;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({EntityRenderDispatcher.class})
public abstract class RiderShadowMixin {
   @Inject(
      method = {"renderShadow"},
      require = 0,
      at = {@At("HEAD")},
      cancellable = true
   )
   private static void ivf$riderShadow(
      PoseStack stack, MultiBufferSource buffers, Entity entity, float strength, float partial, LevelReader level, float radius, CallbackInfo callback
   ) {
      if (RiderSeats.hideShadow(entity)) {
         callback.cancel();
      }
   }
}
