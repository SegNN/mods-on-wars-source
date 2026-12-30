package com.flpv.explosives.client.model;

import com.flpv.explosives.item.GrenadeItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedItemGeoModel;

public class GrenadeItemModel extends DefaultedItemGeoModel<GrenadeItem> {
   public GrenadeItemModel() {
      super(new ResourceLocation("explosives", "rgo"));
   }

   private static String normalized(String var0) {
      return var0.replace("item.explosives.", "").replace("_", "-");
   }

   public ResourceLocation getModelResource(GrenadeItem var1) {
      String var2 = normalized(var1.getDescriptionId());
      return new ResourceLocation("explosives", "geo/" + var2 + ".geo.json");
   }

   public ResourceLocation getTextureResource(GrenadeItem var1) {
      String var2 = normalized(var1.getDescriptionId());
      return new ResourceLocation("explosives", "textures/" + var2 + ".png");
   }

   public ResourceLocation getAnimationResource(GrenadeItem var1) {
      return new ResourceLocation("explosives", "animations/grenade.animation.json");
   }
}
