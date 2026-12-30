package com.flpv.explosives.client.model;

import com.flpv.explosives.entity.LepestokEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class LepestokModel extends GeoModel<LepestokEntity> {
   public ResourceLocation getModelResource(LepestokEntity var1) {
      return new ResourceLocation("explosives", "geo/lepestok.geo.json");
   }

   public ResourceLocation getTextureResource(LepestokEntity var1) {
      return new ResourceLocation("explosives", "textures/lepestok.png");
   }

   public ResourceLocation getAnimationResource(LepestokEntity var1) {
      return new ResourceLocation("explosives", "animations/grenade.animation.json");
   }
}
