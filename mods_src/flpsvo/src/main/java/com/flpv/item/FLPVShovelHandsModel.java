package com.flpv.item;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public final class FLPVShovelHandsModel extends GeoModel<FLPVShovelItem> {
   public ResourceLocation getModelResource(FLPVShovelItem var1) {
      LocalPlayer var2 = Minecraft.getInstance().player;
      String var3 = var2 == null ? "default" : var2.getModelName();
      return new ResourceLocation("flpv", "slim".equals(var3) ? "geo/shovel_hands_slim.geo.json" : "geo/shovel_hands.geo.json");
   }

   public ResourceLocation getTextureResource(FLPVShovelItem var1) {
      LocalPlayer var2 = Minecraft.getInstance().player;
      return var2 != null ? var2.getSkinTextureLocation() : DefaultPlayerSkin.getDefaultSkin();
   }

   public ResourceLocation getAnimationResource(FLPVShovelItem var1) {
      return null;
   }
}
