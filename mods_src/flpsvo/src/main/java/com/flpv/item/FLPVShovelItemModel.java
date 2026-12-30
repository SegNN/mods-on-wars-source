package com.flpv.item;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class FLPVShovelItemModel extends GeoModel<FLPVShovelItem> {
   public ResourceLocation getModelResource(FLPVShovelItem var1) {
      return new ResourceLocation("flpv", "geo/shovel.geo.json");
   }

   public ResourceLocation getTextureResource(FLPVShovelItem var1) {
      return new ResourceLocation("flpv", "textures/item/shovel.png");
   }

   public ResourceLocation getAnimationResource(FLPVShovelItem var1) {
      return null;
   }
}
