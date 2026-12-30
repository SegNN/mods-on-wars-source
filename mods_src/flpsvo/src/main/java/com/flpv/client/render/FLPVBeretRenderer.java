package com.flpv.client.render;

import com.flpv.item.FLPVBeretItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class FLPVBeretRenderer extends GeoArmorRenderer<FLPVBeretItem> {
   public FLPVBeretRenderer() {
      super(new FLPVBeretRenderer.Model());
   }

   private static final class Model extends GeoModel<FLPVBeretItem> {
      public ResourceLocation getModelResource(FLPVBeretItem var1) {
         return new ResourceLocation("flpv", "geo/item/armor/beret.geo.json");
      }

      public ResourceLocation getTextureResource(FLPVBeretItem var1) {
         return new ResourceLocation("flpv", "textures/item/armor/" + var1.colour() + ".png");
      }

      public ResourceLocation getAnimationResource(FLPVBeretItem var1) {
         return new ResourceLocation("flpv", "animations/item/armor/beret.animation.json");
      }
   }
}
