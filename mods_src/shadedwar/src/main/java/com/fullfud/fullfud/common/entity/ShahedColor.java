package com.fullfud.fullfud.common.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public enum ShahedColor {
   WHITE(0, "white", new ResourceLocation("fullfud", "textures/entity/shahed_136.png")),
   BLACK(1, "black", new ResourceLocation("fullfud", "textures/entity/shahed_238_black.png"));

   private final int id;
   private final String translationKey;
   private final ResourceLocation texture;

   private ShahedColor(int id, String translationKey, ResourceLocation texture) {
      this.id = id;
      this.translationKey = translationKey;
      this.texture = texture;
   }

   public int getId() {
      return this.id;
   }

   public ResourceLocation getTexture() {
      return this.texture;
   }

   public Component getDisplayName() {
      return Component.translatable("color.fullfud.shahed." + this.translationKey);
   }

   public ShahedColor next() {
      ShahedColor[] values = values();
      return values[(this.ordinal() + 1) % values.length];
   }

   public static ShahedColor byId(int id) {
      for (ShahedColor color : values()) {
         if (color.id == id) {
            return color;
         }
      }

      return WHITE;
   }
}
