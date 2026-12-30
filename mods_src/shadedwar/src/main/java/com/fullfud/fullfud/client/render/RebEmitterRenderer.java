package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.model.RebEmitterModel;
import com.fullfud.fullfud.common.entity.RebEmitterEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class RebEmitterRenderer extends GeoEntityRenderer<RebEmitterEntity> {
   public RebEmitterRenderer(Context context) {
      super(context, new RebEmitterModel());
      this.shadowRadius = 0.0F;
   }

   public void render(RebEmitterEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
      poseStack.translate(0.0, 0.0, 0.0);
      super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      poseStack.popPose();
   }
}
