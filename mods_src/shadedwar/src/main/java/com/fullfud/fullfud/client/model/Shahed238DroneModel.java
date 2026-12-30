package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.entity.Shahed238DroneEntity;
import com.fullfud.fullfud.common.entity.ShahedColor;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class Shahed238DroneModel extends GeoModel<Shahed238DroneEntity> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/shahed_238.geo.json");
   private static final ResourceLocation MODEL_ON_LAUNCHER = new ResourceLocation("fullfud", "geo/shahed_238onlauncher.geo.json");
   private static final ResourceLocation TEXTURE_WHITE = new ResourceLocation("fullfud", "textures/entity/shahed_238_white.png");
   private static final ResourceLocation TEXTURE_BLACK = new ResourceLocation("fullfud", "textures/entity/shahed_238_black.png");
   private static final ResourceLocation ANIMATION = new ResourceLocation("fullfud", "animations/shahed_136.animation.json");

   public ResourceLocation getModelResource(Shahed238DroneEntity animatable) {
      return animatable.isOnLauncher() ? MODEL_ON_LAUNCHER : MODEL;
   }

   public ResourceLocation getTextureResource(Shahed238DroneEntity animatable) {
      return animatable.getColor() == ShahedColor.BLACK ? TEXTURE_BLACK : TEXTURE_WHITE;
   }

   public ResourceLocation getAnimationResource(Shahed238DroneEntity animatable) {
      return ANIMATION;
   }

   public void setCustomAnimations(Shahed238DroneEntity animatable, long instanceId, AnimationState<Shahed238DroneEntity> animationState) {
      super.setCustomAnimations(animatable, instanceId, animationState);
      CoreGeoBone root = this.getAnimationProcessor().getBone("group");
      if (root == null) {
         root = this.getAnimationProcessor().getBone("bone");
      }

      if (root != null) {
         if (animatable.isOnLauncher()) {
            root.updateRotation(root.getInitialSnapshot().getRotX(), root.getInitialSnapshot().getRotY(), root.getInitialSnapshot().getRotZ());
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
         }
      }
   }
}
