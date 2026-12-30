package com.flpv.explosives.client.model;

import com.flpv.explosives.entity.GrenadeEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class GrenadeModel extends GeoModel<GrenadeEntity> {
   public ResourceLocation getModelResource(GrenadeEntity var1) {
      String var2 = var1.getItem().getDescriptionId().replace("item.explosives.", "").replace("_", "-");
      return new ResourceLocation("explosives", "geo/" + var2 + ".geo.json");
   }

   public ResourceLocation getTextureResource(GrenadeEntity var1) {
      String var2 = var1.getItem().getDescriptionId().replace("item.explosives.", "").replace("_", "-");
      return new ResourceLocation("explosives", "textures/" + var2 + ".png");
   }

   public ResourceLocation getAnimationResource(GrenadeEntity var1) {
      return new ResourceLocation("explosives", "animations/grenade.animation.json");
   }
}
