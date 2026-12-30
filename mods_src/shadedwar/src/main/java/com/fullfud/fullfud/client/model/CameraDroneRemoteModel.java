package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.client.CameraRemoteSticks;
import com.fullfud.fullfud.common.item.CameraDroneControllerItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;

public class CameraDroneRemoteModel extends GeoModel<CameraDroneControllerItem> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/camera_drone_remote.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/item/camera_drone_remote.png");
   private static final ResourceLocation ANIM = new ResourceLocation("fullfud", "animations/camera_drone.animation.json");
   private static final float STICK_TRAVEL = (float)Math.toRadians(30.0);

   public ResourceLocation getModelResource(CameraDroneControllerItem item) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(CameraDroneControllerItem item) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(CameraDroneControllerItem item) {
      return ANIM;
   }

   public void setCustomAnimations(CameraDroneControllerItem item, long instanceId, AnimationState<CameraDroneControllerItem> animationState) {
      float[] sticks = CameraRemoteSticks.current();
      this.lean("stick_l", sticks[0], sticks[1]);
      this.lean("stick_r", sticks[2], sticks[3]);
   }

   private void lean(String name, float right, float up) {
      CoreGeoBone stick = this.getAnimationProcessor().getBone(name);
      if (stick != null) {
         stick.setRotX(up * STICK_TRAVEL);
         stick.setRotY(right * STICK_TRAVEL);
      }
   }
}
