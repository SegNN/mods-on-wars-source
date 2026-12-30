package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.item.FpvGogglesItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class FpvGogglesModel extends GeoModel<FpvGogglesItem> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/fpv_goggles.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/models/armor/fpv_goggles.png");
   private static final ResourceLocation ANIM = new ResourceLocation("fullfud", "animations/fpv_goggles.animation.json");

   public ResourceLocation getModelResource(FpvGogglesItem animatable) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(FpvGogglesItem animatable) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(FpvGogglesItem animatable) {
      return ANIM;
   }
}
