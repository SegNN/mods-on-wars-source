package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.drone.RotorSpool;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class P1SunModel extends GeoModel<FpvDroneEntity> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/p1_sun.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/entity/p1_sun.png");
   private static final ResourceLocation ANIM = new ResourceLocation("fullfud", "animations/fpv.animation.json");
   private static final String[] ROTOR_BONES = new String[]{"screw", "screw2", "screw3", "screw4"};

   public ResourceLocation getModelResource(FpvDroneEntity entity) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(FpvDroneEntity entity) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(FpvDroneEntity entity) {
      return ANIM;
   }

   public void setCustomAnimations(FpvDroneEntity animatable, long instanceId, AnimationState<FpvDroneEntity> animationState) {
      RotorSpool rotors = animatable.getRotorSpool();

      for (int i = 0; i < ROTOR_BONES.length; i++) {
         CoreGeoBone rotor = this.getAnimationProcessor().getBone(ROTOR_BONES[i]);
         if (rotor != null) {
            rotor.setRotY((float)Math.toRadians(rotors.angle(i, animationState.getPartialTick())));
         }
      }
   }
}
