package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.model.Shahed238DroneModel;
import com.fullfud.fullfud.client.vfx.VfxRenderPipeline;
import com.fullfud.fullfud.common.entity.Shahed238DroneEntity;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class Shahed238DroneRenderer extends GeoEntityRenderer<Shahed238DroneEntity> {
   public Shahed238DroneRenderer(Context context) {
      super(context, new Shahed238DroneModel());
      this.shadowRadius = 0.0F;
   }

   public void render(Shahed238DroneEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      poseStack.pushPose();
      if (entity.isOnLauncher()) {
         poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
         poseStack.translate(0.0, -0.25, 0.0);
      } else {
         poseStack.mulPose(Axis.YP.rotationDegrees(-entityYaw));
         poseStack.translate(0.0, 0.06, 0.0);
      }

      poseStack.mulPose(Axis.ZP.rotationDegrees(entity.getVisualRoll(partialTick)));
      poseStack.scale(1.25F, 1.25F, 1.25F);
      int skyLight = Math.max(LightTexture.sky(packedLight), 11);
      int blockLight = Math.max(LightTexture.block(packedLight), 4);
      int effectiveLight = VfxRenderPipeline.isShaderPackActive() ? packedLight : LightTexture.pack(blockLight, skyLight);
      super.render(entity, entityYaw, partialTick, poseStack, bufferSource, effectiveLight);
      if (!entity.isOnLauncher() && !VfxRenderPipeline.isShaderShadowPass()) {
         DistantModelRendering.drawWithoutFog(this, entity, bufferSource, partialTick);
      }

      poseStack.popPose();
   }

   public boolean shouldRender(Shahed238DroneEntity entity, Frustum frustum, double x, double y, double z) {
      if (super.shouldRender(entity, frustum, x, y, z)) {
         return true;
      } else {
         double distSq = entity.distanceToSqr(x, y, z);
         double max = Math.max(1.0, (double)((Integer)FullfudClientConfig.CLIENT.shahedRenderDistanceCap.get()).intValue());
         return distSq <= max * max && frustum.isVisible(entity.getBoundingBoxForCulling().inflate(8.0));
      }
   }
}
