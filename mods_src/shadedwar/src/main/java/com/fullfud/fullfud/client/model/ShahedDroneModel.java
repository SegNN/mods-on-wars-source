package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.entity.ShahedDroneEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class ShahedDroneModel extends GeoModel<ShahedDroneEntity> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/shahed_136.geo.json");
   private static final ResourceLocation MODEL_ON_LAUNCHER = new ResourceLocation("fullfud", "geo/shahed_136onlauncher.geo.json");
   private static final ResourceLocation TEXTURE_WHITE = new ResourceLocation("fullfud", "textures/entity/shahed_136.png");
   private static final ResourceLocation ANIMATION = new ResourceLocation("fullfud", "animations/shahed_136.animation.json");

   public ResourceLocation getModelResource(ShahedDroneEntity animatable) {
      return animatable.isOnLauncher() ? MODEL_ON_LAUNCHER : MODEL;
   }

   public ResourceLocation getTextureResource(ShahedDroneEntity animatable) {
      return TEXTURE_WHITE;
   }

   public ResourceLocation getAnimationResource(ShahedDroneEntity animatable) {
      return ANIMATION;
   }

   public void setCustomAnimations(ShahedDroneEntity animatable, long instanceId, AnimationState<ShahedDroneEntity> animationState) {
      super.setCustomAnimations(animatable, instanceId, animationState);
      CoreGeoBone root = this.getAnimationProcessor().getBone("group");
      if (root == null) {
         root = this.getAnimationProcessor().getBone("bone");
      }

      if (root != null) {
         CoreGeoBone prop = this.getAnimationProcessor().getBone("group3");
         if (animatable.isOnLauncher()) {
            root.updateRotation(root.getInitialSnapshot().getRotX(), root.getInitialSnapshot().getRotY(), root.getInitialSnapshot().getRotZ());
            if (prop != null) {
               prop.setRotZ(0.0F);
            }
         } else {
            float partialTick = animationState.getPartialTick();
            float basePitchRad = (float)Math.toRadians(animatable.getVisualPitch(partialTick));
            root.setRotX(-basePitchRad);
            root.setRotZ(0.0F);
            CoreGeoBone physicalLeftWing = this.getAnimationProcessor().getBone("wing_right");
            if (physicalLeftWing != null) {
               physicalLeftWing.setHidden(animatable.isLeftWingBroken());
            }

            CoreGeoBone physicalRightWing = this.getAnimationProcessor().getBone("wing_left");
            if (physicalRightWing != null) {
               physicalRightWing.setHidden(animatable.isRightWingBroken());
            }

            if (prop != null) {
               float rotSpeed = !(animatable.getThrust() > 0.05F) && !(animatable.getDeltaMovement().lengthSqr() > 0.001) ? 30.0F : 65.0F;
               float angle = (animatable.tickCount + partialTick) * rotSpeed;
               prop.setRotZ((float)Math.toRadians(-angle));
            }
         }
      }
   }
}
