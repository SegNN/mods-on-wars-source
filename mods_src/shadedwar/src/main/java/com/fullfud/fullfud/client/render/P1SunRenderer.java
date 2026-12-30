package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.FpvDroneHover;
import com.fullfud.fullfud.client.model.P1SunModel;
import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class P1SunRenderer extends GeoEntityRenderer<FpvDroneEntity> {
   private static final float MODEL_SCALE = 0.55F;
   private static final float PIVOT_PX = 7.0F;

   public P1SunRenderer(Context context) {
      super(context, new P1SunModel());
      this.shadowRadius = 0.0F;
   }

   public void render(FpvDroneEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      poseStack.pushPose();
      float pivot = 0.24062501F;
      poseStack.translate(0.0F, 0.24062501F, 0.0F);
      poseStack.mulPose(entity.getBodyQuaternion(partialTick));
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
      poseStack.scale(0.55F, 0.55F, 0.55F);
      poseStack.translate(0.0F, -0.4375F, 0.0F);
      int skyLight = Math.max(LightTexture.sky(packedLight), 11);
      int blockLight = Math.max(LightTexture.block(packedLight), 4);
      super.render(entity, entityYaw, partialTick, poseStack, bufferSource, LightTexture.pack(blockLight, skyLight));
      poseStack.popPose();
   }

   public void renderRecursively(
      PoseStack poseStack,
      FpvDroneEntity animatable,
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
      int overlay = FpvDroneHover.action(animatable).highlightsPack() ? FpvDroneHover.highlightOverlay(partialTick) : packedOverlay;
      super.renderRecursively(
         poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, overlay, red, green, blue, alpha
      );
   }
}
