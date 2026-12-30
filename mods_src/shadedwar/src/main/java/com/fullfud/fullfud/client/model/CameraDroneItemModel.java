package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.item.CameraDroneItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CameraDroneItemModel extends GeoModel<CameraDroneItem> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/camera_drone.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/entity/camera_drone.png");
   private static final ResourceLocation ANIM = new ResourceLocation("fullfud", "animations/camera_drone.animation.json");

   public ResourceLocation getModelResource(CameraDroneItem item) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(CameraDroneItem item) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(CameraDroneItem item) {
      return ANIM;
   }
}
