package com.raiiiden.warborn.client.model;

import com.raiiiden.warborn.common.item.WBArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedItemGeoModel;

public class WarbornGenericArmorModel extends DefaultedItemGeoModel<WBArmorItem> {
   public WarbornGenericArmorModel(WBArmorItem item) {
      super(new ResourceLocation("fracturepoint", "armor/" + (item != null ? item.getArmorType() : "default")));
   }

   public ResourceLocation getTextureResource(WBArmorItem item) {
      return new ResourceLocation("fracturepoint", "textures/item/armor/" + (item != null ? item.getArmorType() : "default") + ".png");
   }
}
