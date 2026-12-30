package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.item.FpvConfiguratorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class FpvConfiguratorModel extends GeoModel<FpvConfiguratorItem> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/monitorshahed.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/item/monitor.png");
   private static final ResourceLocation ANIMATION = new ResourceLocation("fullfud", "animations/fpv.animation.json");

   public ResourceLocation getModelResource(FpvConfiguratorItem object) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(FpvConfiguratorItem object) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(FpvConfiguratorItem animatable) {
      return ANIMATION;
   }
}
