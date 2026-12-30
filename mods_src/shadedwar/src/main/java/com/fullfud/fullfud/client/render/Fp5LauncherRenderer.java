package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.model.Fp5LauncherModel;
import com.fullfud.fullfud.common.entity.Fp5LauncherEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class Fp5LauncherRenderer extends GeoEntityRenderer<Fp5LauncherEntity> {
   public Fp5LauncherRenderer(Context context) {
      super(context, new Fp5LauncherModel());
      this.shadowRadius = 0.0F;
   }

   public void render(Fp5LauncherEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
      poseStack.scale(2.25F, 2.25F, 2.25F);
      super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      poseStack.popPose();
   }
}
