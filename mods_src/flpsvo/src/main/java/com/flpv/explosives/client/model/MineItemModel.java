package com.flpv.explosives.client.model;

import com.flpv.explosives.item.BaseMineItem;
import com.flpv.explosives.item.LepestokItem;
import com.flpv.explosives.item.Pmn1Item;
import com.flpv.explosives.item.Tm62MItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MineItemModel extends GeoModel<BaseMineItem> {
   public ResourceLocation getModelResource(BaseMineItem var1) {
      return new ResourceLocation("explosives", "geo/" + getResourceName(var1) + ".geo.json");
   }

   public ResourceLocation getTextureResource(BaseMineItem var1) {
      return new ResourceLocation("explosives", "textures/" + getResourceName(var1) + ".png");
   }

   public ResourceLocation getAnimationResource(BaseMineItem var1) {
      return new ResourceLocation("explosives", "animations/grenade.animation.json");
   }

   private static String getResourceName(BaseMineItem var0) {
      if (var0 instanceof Tm62MItem) {
         return "tm-62m";
      } else if (var0 instanceof Pmn1Item) {
         return "pmn-2";
      } else {
         return var0 instanceof LepestokItem ? "lepestok" : "tm-62m";
      }
   }
}
