package ivf.forge.mixin;

import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import ivf.forge.client.ParticleGpuMetrics;
import ivf.forge.client.particle.SourceParticleModelBatch;
import ivf.forge.client.particle.SourceParticleRenderTypes;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ParticleEngine.class})
public abstract class SourceParticleBatchMixin {
   @Shadow
   private Map<ParticleRenderType, Queue<Particle>> particles;
   private static final String RENDER = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V";

   @ModifyArg(
      method = {"<init>"},
      index = 0,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraftforge/client/ForgeHooksClient;makeParticleRenderTypeComparator(Ljava/util/List;)Ljava/util/Comparator;",
         remap = false
      )
   )
   private List<ParticleRenderType> ivfSurfaceOrder(List<ParticleRenderType> order) {
      return SourceParticleRenderTypes.ordered(order);
   }

   @Inject(
      method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V"},
      remap = false,
      at = {@At("HEAD")}
   )
   private void ivfBegin(CallbackInfo ci) {
      ParticleGpuMetrics.begin();
      SourceParticleModelBatch.beginParticles(this, this.particles);
   }

   @Redirect(
      method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V"},
      remap = false,
      at = @At(
         value = "INVOKE",
         remap = true,
         target = "Lnet/minecraft/client/particle/Particle;render(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/client/Camera;F)V"
      )
   )
   private void ivfParticle(Particle particle, VertexConsumer output, Camera camera, float partial) {
      SourceParticleModelBatch.render(particle, output, camera, partial);
   }

   @Redirect(
      method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V"},
      remap = false,
      at = @At(
         value = "INVOKE",
         remap = true,
         target = "Lnet/minecraft/client/particle/ParticleRenderType;end(Lcom/mojang/blaze3d/vertex/Tesselator;)V"
      )
   )
   private void ivfEndType(ParticleRenderType type, Tesselator tesselator) {
      int timer = ParticleGpuMetrics.enabled() && type.toString().startsWith("IVF_SOURCE_") ? ParticleGpuMetrics.beginSpriteDraw() : -1;
      SourceParticleModelBatch.flush();
      type.end(tesselator);
      ParticleGpuMetrics.endSpriteDraw(timer);
   }

   @Inject(
      method = {"render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V"},
      remap = false,
      at = {@At("RETURN")}
   )
   private void ivfEnd(CallbackInfo ci) {
      SourceParticleModelBatch.end();
      ParticleGpuMetrics.end();
   }
}
