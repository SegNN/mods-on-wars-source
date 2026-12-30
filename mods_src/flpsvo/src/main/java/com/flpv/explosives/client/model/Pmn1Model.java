package com.flpv.explosives.client.model;

import com.flpv.explosives.entity.Pmn1Entity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class Pmn1Model extends GeoModel<Pmn1Entity> {
   public ResourceLocation getModelResource(Pmn1Entity var1) {
      return new ResourceLocation("explosives", "geo/pmn-2.geo.json");
   }

   public ResourceLocation getTextureResource(Pmn1Entity var1) {
      return new ResourceLocation("explosives", "textures/pmn-2.png");
   }

   public ResourceLocation getAnimationResource(Pmn1Entity var1) {
      return new ResourceLocation("explosives", "animations/grenade.animation.json");
   }
}
