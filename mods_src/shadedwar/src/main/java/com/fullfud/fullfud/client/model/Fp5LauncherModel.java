package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.entity.Fp5LauncherEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class Fp5LauncherModel extends GeoModel<Fp5LauncherEntity> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/launcherfp5.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/entity/launcherfp5.png");
   private static final ResourceLocation ANIMATION = new ResourceLocation("fullfud", "animations/shahed_136.animation.json");

   public ResourceLocation getModelResource(Fp5LauncherEntity animatable) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(Fp5LauncherEntity animatable) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(Fp5LauncherEntity animatable) {
      return ANIMATION;
   }
}
