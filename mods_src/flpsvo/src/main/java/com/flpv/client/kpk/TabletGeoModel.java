package com.flpv.client.kpk;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class TabletGeoModel extends GeoModel<TabletAnimatable> {
   private static final ResourceLocation MODEL = new ResourceLocation("kpk", "geo/tablet.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("kpk", "textures/tablet.png");
   private static final ResourceLocation ANIMATION = new ResourceLocation("kpk", "animations/tablet.animation.json");

   public ResourceLocation getModelResource(TabletAnimatable var1) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(TabletAnimatable var1) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(TabletAnimatable var1) {
      return ANIMATION;
   }
}
