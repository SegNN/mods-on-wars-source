package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.entity.FpvDroneEntity;
import com.fullfud.fullfud.common.entity.drone.DroneDamage;
import com.fullfud.fullfud.common.entity.drone.RotorSpool;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class FpvDroneModel extends GeoModel<FpvDroneEntity> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/fpv_drone.geo.json");
   private static final ResourceLocation STRIKE_MODEL = new ResourceLocation("fullfud", "geo/fpv_drone_strike.geo.json");
   private static final ResourceLocation RPG26_MODEL = new ResourceLocation("fullfud", "geo/fpv_drone_rpg26.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/entity/fpv_drone.png");
   private static final ResourceLocation RPG26_TEXTURE = new ResourceLocation("fullfud", "textures/entity/fpv_drone_rpg26.png");
   private static final ResourceLocation ANIM = new ResourceLocation("fullfud", "animations/fpv.animation.json");
   private static final String[] ROTOR_BONES = new String[]{"screw", "screw2", "screw3", "screw4"};
   private static final String[] DAMAGE_BONES = new String[]{"screw", "screw2", "screw4", "screw3"};

   public ResourceLocation getModelResource(FpvDroneEntity entity) {
      return entity.carriesLauncher() ? RPG26_MODEL : (entity.carriesWarhead() ? STRIKE_MODEL : MODEL);
   }

   public ResourceLocation getTextureResource(FpvDroneEntity entity) {
      return entity.carriesLauncher() ? RPG26_TEXTURE : TEXTURE;
   }

   public ResourceLocation getAnimationResource(FpvDroneEntity entity) {
      return ANIM;
   }

   public void setCustomAnimations(FpvDroneEntity animatable, long instanceId, AnimationState<FpvDroneEntity> animationState) {
      CoreGeoBone body = this.getAnimationProcessor().getBone("Body");
      if (body != null) {
         body.setRotX(0.0F);
         body.setRotZ(0.0F);
      }

      CoreGeoBone pack = this.getAnimationProcessor().getBone("battery");
      if (pack != null) {
         pack.setHidden(!animatable.hasBattery());
      }

      CoreGeoBone launcher = this.getAnimationProcessor().getBone("launcher");
      if (launcher != null) {
         launcher.setHidden(!animatable.isRpgLoaded());
      }

      DroneDamage damage = animatable.getDamage();

      for (int i = 0; i < DAMAGE_BONES.length; i++) {
         CoreGeoBone prop = this.getAnimationProcessor().getBone(DAMAGE_BONES[i]);
         if (prop != null) {
            prop.setHidden(damage.propGone(i));
         }
      }

      RotorSpool rotors = animatable.getRotorSpool();

      for (int ix = 0; ix < ROTOR_BONES.length; ix++) {
         CoreGeoBone rotor = this.getAnimationProcessor().getBone(ROTOR_BONES[ix]);
         if (rotor != null) {
            rotor.setRotY((float)Math.toRadians(rotors.angle(ix, animationState.getPartialTick())));
         }
      }
   }
}
