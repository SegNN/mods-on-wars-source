package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.entity.RebEmitterEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class RebEmitterModel extends GeoModel<RebEmitterEntity> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/reb_emitter.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/entity/reb_emitter.png");
   private static final ResourceLocation ANIMATION = new ResourceLocation("fullfud", "animations/reb.animation.json");

   public ResourceLocation getModelResource(RebEmitterEntity animatable) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(RebEmitterEntity animatable) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(RebEmitterEntity animatable) {
      return ANIMATION;
   }
}
