package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.common.entity.Geran5Entity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.GeoModel;

public class Fp5FlamingoModel extends GeoModel<Fp5FlamingoEntity> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/fp5flamingo.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/entity/fp5flamingo.png");
   private static final ResourceLocation ANIMATION = new ResourceLocation("fullfud", "animations/fp5flamingo.animation.json");
   private static final ResourceLocation GERAN_MODEL = new ResourceLocation("fullfud", "geo/geran5.geo.json");
   private static final ResourceLocation GERAN_TEXTURE = new ResourceLocation("fullfud", "textures/entity/geran5.png");
   private static final ResourceLocation GERAN_ANIMATION = new ResourceLocation("fullfud", "animations/geran5.animation.json");
   private static final ResourceLocation[] GERAN_DAMAGED_MODELS = new ResourceLocation[4];
   private static final ResourceLocation[] GERAN_DAMAGED_TEXTURES = new ResourceLocation[4];

   public ResourceLocation getModelResource(Fp5FlamingoEntity animatable) {
      if (!(animatable instanceof Geran5Entity)) {
         return MODEL;
      } else {
         int variant = Mth.clamp(animatable.getDamageVariant(), 0, 4);
         return variant == 0 ? GERAN_MODEL : GERAN_DAMAGED_MODELS[variant - 1];
      }
   }

   public ResourceLocation getTextureResource(Fp5FlamingoEntity animatable) {
      if (!(animatable instanceof Geran5Entity)) {
         return TEXTURE;
      } else {
         int variant = Mth.clamp(animatable.getDamageVariant(), 0, 4);
         return variant == 0 ? GERAN_TEXTURE : GERAN_DAMAGED_TEXTURES[variant - 1];
      }
   }

   public ResourceLocation getAnimationResource(Fp5FlamingoEntity animatable) {
      return animatable instanceof Geran5Entity ? GERAN_ANIMATION : ANIMATION;
   }

   static {
      for (int i = 0; i < 4; i++) {
         GERAN_DAMAGED_MODELS[i] = new ResourceLocation("fullfud", "geo/geran5-" + (i + 1) + ".geo.json");
         GERAN_DAMAGED_TEXTURES[i] = new ResourceLocation("fullfud", "textures/entity/geran5-" + (i + 1) + ".png");
      }
   }
}
