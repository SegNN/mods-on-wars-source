package com.flpv.explosives.client.model;

import com.flpv.explosives.entity.Tm62MEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class Tm62MModel extends GeoModel<Tm62MEntity> {
   public ResourceLocation getModelResource(Tm62MEntity var1) {
      return new ResourceLocation("explosives", "geo/tm-62m.geo.json");
   }

   public ResourceLocation getTextureResource(Tm62MEntity var1) {
      return new ResourceLocation("explosives", "textures/tm-62m.png");
   }

   public ResourceLocation getAnimationResource(Tm62MEntity var1) {
      return new ResourceLocation("explosives", "animations/grenade.animation.json");
   }
}
