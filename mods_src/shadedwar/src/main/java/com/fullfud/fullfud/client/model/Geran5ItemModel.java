package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.item.Geran5Item;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class Geran5ItemModel extends GeoModel<Geran5Item> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/geran5.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/entity/geran5.png");
   private static final ResourceLocation ANIMATION = new ResourceLocation("fullfud", "animations/geran5.animation.json");

   public ResourceLocation getModelResource(Geran5Item item) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(Geran5Item item) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(Geran5Item item) {
      return ANIMATION;
   }
}
