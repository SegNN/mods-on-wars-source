package com.flpv.client.render;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class BuildStructureModel extends GeoModel<BuildStructureAnimatable> {
   public ResourceLocation getModelResource(BuildStructureAnimatable var1) {
      return new ResourceLocation("flpv", var1.geoPath());
   }

   public ResourceLocation getTextureResource(BuildStructureAnimatable var1) {
      return new ResourceLocation("flpv", var1.texturePath());
   }

   public ResourceLocation getAnimationResource(BuildStructureAnimatable var1) {
      return null;
   }
}
