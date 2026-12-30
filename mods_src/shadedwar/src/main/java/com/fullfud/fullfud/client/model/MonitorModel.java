package com.fullfud.fullfud.client.model;

import com.fullfud.fullfud.common.item.MonitorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MonitorModel extends GeoModel<MonitorItem> {
   private static final ResourceLocation MODEL = new ResourceLocation("fullfud", "geo/monitorshahed.geo.json");
   private static final ResourceLocation TEXTURE = new ResourceLocation("fullfud", "textures/item/monitor.png");
   private static final ResourceLocation ANIM = new ResourceLocation("fullfud", "animations/fpv.animation.json");

   public ResourceLocation getModelResource(MonitorItem object) {
      return MODEL;
   }

   public ResourceLocation getTextureResource(MonitorItem object) {
      return TEXTURE;
   }

   public ResourceLocation getAnimationResource(MonitorItem animatable) {
      return ANIM;
   }
}
