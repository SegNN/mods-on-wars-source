package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.model.ShahedLauncherModel;
import com.fullfud.fullfud.common.entity.ShahedLauncherEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class ShahedLauncherRenderer extends GeoEntityRenderer<ShahedLauncherEntity> {
   public ShahedLauncherRenderer(Context context) {
      super(context, new ShahedLauncherModel());
      this.shadowRadius = 0.0F;
   }

   public void render(ShahedLauncherEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
      poseStack.scale(1.25F, 1.25F, 1.25F);
      super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      poseStack.popPose();
   }
}
