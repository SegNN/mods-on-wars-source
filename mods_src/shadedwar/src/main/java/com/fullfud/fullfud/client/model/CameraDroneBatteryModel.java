package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.item.CameraDroneBatteryItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CameraDroneBatteryModel extends GeoModel<CameraDroneBatteryItem> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/camera_drone_battery.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/item/camera_drone_battery_model.png");
   private static final ResourceLocation ANIM = new ResourceLocation("fullfud", "animations/camera_drone.animation.json");

   public ResourceLocation getModelResource(CameraDroneBatteryItem item) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(CameraDroneBatteryItem item) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(CameraDroneBatteryItem item) {
      return ANIM;
   }
}
