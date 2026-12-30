package com.fullfud.fullfud.client.render;

import com.fullfud.fullfud.client.model.CameraDroneModel;
import com.fullfud.fullfud.common.entity.CameraDroneEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CameraDroneRenderer extends GeoEntityRenderer<CameraDroneEntity> {
   public static final float MODEL_SCALE = 1.0F;

   public CameraDroneRenderer(Context context) {
      super(context, new CameraDroneModel());
      this.withScale(1.0F);
      this.shadowRadius = 0.15F;
   }

   protected void applyRotations(CameraDroneEntity drone, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick) {
      super.applyRotations(drone, poseStack, ageInTicks, Mth.rotLerp(partialTick, drone.yRotO, drone.getYRot()), partialTick);
      poseStack.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, drone.bodyPitchO, drone.getBodyPitch())));
      poseStack.mulPose(Axis.ZP.rotationDegrees(-Mth.lerp(partialTick, drone.bodyRollO, drone.getBodyRoll())));
   }
}
