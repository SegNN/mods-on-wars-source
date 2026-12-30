package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.entity.ShahedLauncherEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class ShahedLauncherModel extends GeoModel<ShahedLauncherEntity> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/launcher.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/entity/shahed_launcher.png");
   private static final ResourceLocation ANIMATION = new ResourceLocation("fullfud", "animations/shahed_136.animation.json");

   public ResourceLocation getModelResource(ShahedLauncherEntity animatable) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(ShahedLauncherEntity animatable) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(ShahedLauncherEntity animatable) {
      return ANIMATION;
   }
}
