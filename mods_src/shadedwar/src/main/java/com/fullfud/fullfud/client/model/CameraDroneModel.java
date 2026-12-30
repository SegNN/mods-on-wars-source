package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.entity.CameraDroneEntity;
import com.fullfud.fullfud.common.entity.drone.DroneDamage;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class CameraDroneModel extends GeoModel<CameraDroneEntity> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/camera_drone.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/entity/camera_drone.png");
   private static final ResourceLocation ANIM = new ResourceLocation("fullfud", "animations/camera_drone.animation.json");
   private static final String[] PROPS = new String[]{"prop_fr", "prop_fl", "prop_br", "prop_bl"};
   private static final float[] PROP_DIRECTION = new float[]{1.0F, -1.0F, -1.0F, 1.0F};
   private static final String[] DAMAGE_PROPS = new String[]{"prop_fr", "prop_fl", "prop_bl", "prop_br"};

   public ResourceLocation getModelResource(CameraDroneEntity entity) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(CameraDroneEntity entity) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(CameraDroneEntity entity) {
      return ANIM;
   }

   public void setCustomAnimations(CameraDroneEntity drone, long instanceId, AnimationState<CameraDroneEntity> animationState) {
      float partialTick = animationState.getPartialTick();
      float angle = (float)Math.toRadians(drone.rotorAngle(partialTick));

      for (int i = 0; i < PROPS.length; i++) {
         CoreGeoBone prop = this.getAnimationProcessor().getBone(PROPS[i]);
         if (prop != null) {
            prop.setRotY(prop.getInitialSnapshot().getRotY() + angle * PROP_DIRECTION[i] + i * 0.7F);
         }
      }

      DroneDamage damage = drone.getDamage();

      for (int ix = 0; ix < DAMAGE_PROPS.length; ix++) {
         CoreGeoBone prop = this.getAnimationProcessor().getBone(DAMAGE_PROPS[ix]);
         if (prop != null) {
            prop.setHidden(damage.propGone(ix));
         }
      }

      float tilt = Mth.lerp(partialTick, drone.renderTiltO, drone.getGimbalTilt());
      float pan = Mth.lerp(partialTick, drone.renderPanO, drone.getGimbalPan());
      float bodyPitch = Mth.lerp(partialTick, drone.bodyPitchO, drone.getBodyPitch());
      float bodyRoll = Mth.lerp(partialTick, drone.bodyRollO, drone.getBodyRoll());
      CoreGeoBone yaw = this.getAnimationProcessor().getBone("gimbal_yaw");
      if (yaw != null) {
         yaw.setRotY((float)Math.toRadians(pan));
      }

      CoreGeoBone roll = this.getAnimationProcessor().getBone("gimbal_roll");
      if (roll != null) {
         roll.setRotZ((float)Math.toRadians(bodyRoll));
      }

      CoreGeoBone pitch = this.getAnimationProcessor().getBone("gimbal_pitch");
      if (pitch != null) {
         pitch.setRotX((float)Math.toRadians(tilt + bodyPitch));
      }
   }
}
