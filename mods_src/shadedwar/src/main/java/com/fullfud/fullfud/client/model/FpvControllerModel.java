package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.item.FpvControllerItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class FpvControllerModel extends GeoModel<FpvControllerItem> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/joystickfpv.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/item/joystick.png");
   private static final ResourceLocation ANIM = new ResourceLocation("fullfud", "animations/fpv.animation.json");

   public ResourceLocation getModelResource(FpvControllerItem object) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(FpvControllerItem object) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(FpvControllerItem animatable) {
      return ANIM;
   }
}
