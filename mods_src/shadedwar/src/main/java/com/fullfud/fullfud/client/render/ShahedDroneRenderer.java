package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.model.ShahedDroneModel;
import com.fullfud.fullfud.client.vfx.VfxRenderPipeline;
import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ShahedDroneRenderer extends GeoEntityRenderer<ShahedDroneEntity> {
   public ShahedDroneRenderer(Context context) {
      super(context, new ShahedDroneModel());
      this.shadowRadius = 0.0F;
   }

   public void render(ShahedDroneEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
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

   public void renderRecursively(
      PoseStack poseStack,
      ShahedDroneEntity entity,
      GeoBone bone,
      RenderType renderType,
      MultiBufferSource bufferSource,
      VertexConsumer buffer,
      boolean isReRender,
      float partialTick,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha
   ) {
      if (!entity.isOnLauncher() && "group3".equals(bone.getName())) {
         float blur = Mth.clamp((entity.getThrust() - 0.08F) / 0.42F, 0.0F, 1.0F);
         if (blur <= 0.0F) {
            super.renderRecursively(
               poseStack, entity, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha
            );
         } else {
            RenderType blurType = RenderType.entityTranslucent(((net.minecraft.client.renderer.entity.EntityRenderer<ShahedDroneEntity>)this).getTextureLocation(entity));
            VertexConsumer blurBuffer = bufferSource.getBuffer(blurType);
            float originalRotation = bone.getRotZ();

            try {
               super.renderRecursively(
                  poseStack,
                  entity,
                  bone,
                  blurType,
                  bufferSource,
                  blurBuffer,
                  isReRender,
                  partialTick,
                  packedLight,
                  packedOverlay,
                  red,
                  green,
                  blue,
                  alpha * (1.0F - 0.72F * blur)
               );

               for (int sample = 0; sample < 6; sample++) {
                  bone.setRotZ(originalRotation + (float)Math.toRadians(15.0 + sample * 30.0));
                  super.renderRecursively(
                     poseStack,
                     entity,
                     bone,
                     blurType,
                     bufferSource,
                     blurBuffer,
                     isReRender,
                     partialTick,
                     packedLight,
                     packedOverlay,
                     red,
                     green,
                     blue,
                     alpha * blur * 0.105F
                  );
               }
            } finally {
               bone.setRotZ(originalRotation);
            }
         }
      } else {
         super.renderRecursively(
            poseStack, entity, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha
         );
      }
   }

   public boolean shouldRender(ShahedDroneEntity entity, Frustum frustum, double x, double y, double z) {
      if (super.shouldRender(entity, frustum, x, y, z)) {
         return true;
      } else {
         double distSq = entity.distanceToSqr(x, y, z);
         double max = Math.max(1.0, (double)((Integer)FullfudClientConfig.CLIENT.shahedRenderDistanceCap.get()).intValue());
         return distSq <= max * max && frustum.isVisible(entity.getBoundingBoxForCulling().inflate(8.0));
      }
   }
}
