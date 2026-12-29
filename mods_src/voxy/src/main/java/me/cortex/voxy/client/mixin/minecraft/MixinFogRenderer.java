package me.cortex.voxy.client.mixin.minecraft;

import com.mojang.blaze3d.systems.RenderSystem;
import me.cortex.voxy.client.config.VoxyConfig;
import me.cortex.voxy.client.core.IGetVoxyRenderSystem;
import me.cortex.voxy.client.core.VoxyRenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.world.level.material.FogType;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.FogRenderer.FogMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {FogRenderer.class},
   remap = true
)
public class MixinFogRenderer {
   @Inject(
      method = {"setupFog(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/FogRenderer$FogMode;FZF)V"},
      at = {@At("TAIL")},
      cancellable = true
   )
   private static void voxy$overrideFog(Camera camera, FogMode fogMode, float viewDistance, boolean thickFog, float tickDelta, CallbackInfo ci) {
      VoxyRenderSystem vrs = IGetVoxyRenderSystem.getNullable();
      if (vrs != null) {
         if (!(RenderSystem.getShaderFogEnd() < 10.0F)) {
            if (camera.getFluidInCamera() != FogType.NONE) {
               if (!VoxyConfig.CONFIG.renderVanillaFog) {
                  RenderSystem.setShaderFogStart(1.0E9F);
                  RenderSystem.setShaderFogEnd(1.0E9F);
               }
            } else {
               RenderSystem.setShaderFogStart(1.0E9F);
               RenderSystem.setShaderFogEnd(1.0E9F);
            }
         }
      }
   }
}
