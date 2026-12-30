package com.raiiiden.warborn.client.model;

import com.raiiiden.warborn.common.item.ArmorPlateItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.model.DefaultedItemGeoModel;

public class WarbornPlateModel extends DefaultedItemGeoModel<ArmorPlateItem> {
   public WarbornPlateModel() {
      super(new ResourceLocation("fracturepoint", "steel_plate_level_iii"));
   }

   public ResourceLocation getModelResource(ArmorPlateItem item) {
      ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
      return new ResourceLocation("fracturepoint", "geo/item/" + id.getPath() + ".geo.json");
   }

   public ResourceLocation getTextureResource(ArmorPlateItem item) {
      ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
      return new ResourceLocation("fracturepoint", "textures/item/" + id.getPath() + ".png");
   }

   public ResourceLocation getAnimationResource(ArmorPlateItem item) {
      ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
      return new ResourceLocation("fracturepoint", "animations/item/" + id.getPath() + ".animation.json");
   }
}
