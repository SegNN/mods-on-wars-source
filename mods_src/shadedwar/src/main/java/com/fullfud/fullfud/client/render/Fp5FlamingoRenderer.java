package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.model.Fp5FlamingoModel;
import com.fullfud.fullfud.client.vfx.VfxRenderPipeline;
import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class Fp5FlamingoRenderer extends GeoEntityRenderer<Fp5FlamingoEntity> {
   public Fp5FlamingoRenderer(Context context) {
      super(context, new Fp5FlamingoModel());
      this.shadowRadius = 0.65F;
   }

   public void render(Fp5FlamingoEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      float yaw;
      float pitch;
      float roll;
      if (entity.isOnLauncher()) {
         yaw = entity.getYRot();
         pitch = entity.getXRot();
         roll = 0.0F;
      } else {
         yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
         pitch = Mth.rotLerp(partialTick, entity.xRotO, entity.getXRot());
         roll = entity.getVisualRoll(partialTick);
      }

      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
      poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
      poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
      float scale = entity.getModelScale();
      poseStack.scale(scale, scale, scale);
      boolean inFlight = (entity.isLaunched() || entity.isTestHover()) && !entity.isOnLauncher();
      super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      if (inFlight && !VfxRenderPipeline.isShaderShadowPass()) {
         DistantModelRendering.drawWithoutFog(this, entity, bufferSource, partialTick);
      }

      if (inFlight
         && !entity.isDamaged()
         && !VfxRenderPipeline.isShaderShadowPass()
         && !VfxRenderPipeline.isEmissiveFlareOwner()
         && VfxRenderPipeline.isEmissiveReady()
         && VfxRenderPipeline.claimFlame(entity.getUUID())) {
         if (bufferSource instanceof BufferSource flushable) {
            flushable.endBatch();
         }

         this.renderEngineFlame(entity, poseStack, bufferSource);
      }

      poseStack.popPose();
   }

   private void renderEngineFlame(Fp5FlamingoEntity entity, PoseStack poseStack, MultiBufferSource bufferSource) {
      boolean booster = entity.isBoosterActive();
      float bloom = FullfudClientConfig.CLIENT.vfxBloomEnabled.get() ? 1.0F : 0.35F;
      if (VfxRenderPipeline.isEmissiveReady()) {
         VfxRenderPipeline.renderNozzleFlareFallback(
            poseStack, entity.getNozzleModelPosition(booster), entity.position(), booster, bloom, entity.getExhaustScale(booster)
         );
      }
   }

   public boolean shouldRender(Fp5FlamingoEntity entity, Frustum frustum, double x, double y, double z) {
      double distSq = entity.distanceToSqr(x, y, z);
      double maxDist = 3000.0;
      return distSq <= 9000000.0;
   }
}
