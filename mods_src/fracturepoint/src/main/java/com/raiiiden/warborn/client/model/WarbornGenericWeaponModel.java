package com.raiiiden.warborn.client.model;

import com.raiiiden.warborn.common.item.WeaponItem;
import java.util.Objects;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import software.bernie.geckolib.model.GeoModel;

public class WarbornGenericWeaponModel extends GeoModel<WeaponItem> {
   public ResourceLocation getModelResource(WeaponItem item) {
      return new ResourceLocation("fracturepoint", "geo/item/weapon/" + this.getName(item) + ".geo.json");
   }

   public ResourceLocation getTextureResource(WeaponItem item) {
      return new ResourceLocation("fracturepoint", "textures/item/weapon/" + this.getName(item) + ".png");
   }

   public ResourceLocation getAnimationResource(WeaponItem item) {
      return null;
   }

   private String getName(WeaponItem item) {
      return Objects.requireNonNull(ForgeRegistries.ITEMS.getKey(item)).getPath();
   }
}
