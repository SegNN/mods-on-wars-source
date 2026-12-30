package ivf.forge.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import ivf.forge.client.IrisCompat;
import net.minecraft.client.Camera;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({LevelRenderer.class})
public abstract class CloudsBeforeParticlesMixin {
   @Shadow
   @Final
   private Minecraft minecraft;
   @Shadow
   private PostChain transparencyChain;
   @Unique
   private boolean ivf$cloudsDrawn;
   @Unique
   private boolean ivf$drawingEarly;
   private static final String PARTICLES = "Lnet/minecraft/client/particle/ParticleEngine;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V";

   @Shadow
   public abstract void renderClouds(PoseStack var1, Matrix4f var2, float var3, double var4, double var6, double var8);

   @Inject(
      method = {"renderLevel"},
      at = {@At("HEAD")}
   )
   private void ivf$newFrame(
      PoseStack pose,
      float partial,
      long nanos,
      boolean outline,
      Camera camera,
      GameRenderer renderer,
      LightTexture light,
      Matrix4f projection,
      CallbackInfo ci
   ) {
      this.ivf$cloudsDrawn = false;
   }

   @Inject(
      method = {"renderLevel"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/particle/ParticleEngine;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V",
         remap = false
      )}
   )
   private void ivf$cloudsFirst(
      PoseStack pose,
      float partial,
      long nanos,
      boolean outline,
      Camera camera,
      GameRenderer renderer,
      LightTexture light,
      Matrix4f projection,
      CallbackInfo ci
   ) {
      if (this.transparencyChain == null && this.minecraft.options.getCloudsType() != CloudStatus.OFF && !IrisCompat.shaderPackInUse()) {
         Vec3 at = camera.getPosition();
         RenderSystem.setShader(GameRenderer::getPositionTexColorNormalShader);
         this.ivf$drawingEarly = true;

         try {
            this.renderClouds(pose, projection, partial, at.x, at.y, at.z);
         } finally {
            this.ivf$drawingEarly = false;
         }

         this.ivf$cloudsDrawn = true;
      }
   }

   @Inject(
      method = {"renderClouds"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void ivf$onceAFrame(PoseStack pose, Matrix4f projection, float partial, double x, double y, double z, CallbackInfo ci) {
      if (!this.ivf$drawingEarly && this.ivf$cloudsDrawn) {
         this.ivf$cloudsDrawn = false;
         ci.cancel();
      }
   }
}
