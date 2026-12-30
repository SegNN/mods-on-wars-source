package com.flpv.client.render;

import com.flpv.entity.FLPVCrateEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class FLPVCrateModel extends GeoModel<FLPVCrateEntity> {
   private static final ResourceLocation[] GEO = new ResourceLocation[]{
      new ResourceLocation("flpv", "geo/crate_1.geo.json"),
      new ResourceLocation("flpv", "geo/crate_2.geo.json"),
      new ResourceLocation("flpv", "geo/crate_3.geo.json")
   };
   private static final ResourceLocation[] TEX = new ResourceLocation[]{
      new ResourceLocation("flpv", "textures/entity/crate_1.png"),
      new ResourceLocation("flpv", "textures/entity/crate_2.png"),
      new ResourceLocation("flpv", "textures/entity/crate_3.png")
   };

   public ResourceLocation getModelResource(FLPVCrateEntity var1) {
      return GEO[var1.getTier() - 1];
   }

   public ResourceLocation getTextureResource(FLPVCrateEntity var1) {
      return TEX[var1.getTier() - 1];
   }

   public ResourceLocation getAnimationResource(FLPVCrateEntity var1) {
      return null;
   }
}
