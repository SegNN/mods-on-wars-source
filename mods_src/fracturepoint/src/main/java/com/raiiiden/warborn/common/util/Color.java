package com.raiiiden.warborn.common.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;

public class Color {
   public static final Color DEFAULT = new Color(51, 51, 51);
   public static final Color STEEL = new Color(80, 80, 80);
   public static final Color CERAMIC = new Color(255, 255, 255);
   public static final Color SOFT_KEVLAR = new Color(212, 212, 212);
   public static final Color POLYETHYLENE = new Color(85, 170, 85);
   public static final Color COMPOSITE = new Color(255, 170, 0);
   public static final Color TIER_IIA = new Color(159, 197, 232);
   public static final Color TIER_II = new Color(111, 168, 220);
   public static final Color TIER_IIIA = new Color(61, 133, 198);
   public static final Color TIER_III = new Color(11, 83, 148);
   public static final Color TIER_IV = new Color(7, 55, 99);
   private final int r;
   private final int g;
   private final int b;
   private final int rgb;

   public Color(int r, int g, int b) {
      this.r = Mth.clamp(r, 0, 255);
      this.g = Mth.clamp(g, 0, 255);
      this.b = Mth.clamp(b, 0, 255);
      this.rgb = r << 16 | g << 8 | b;
   }

   public Color(int rgb) {
      this.rgb = rgb;
      this.r = rgb >> 16 & 0xFF;
      this.g = rgb >> 8 & 0xFF;
      this.b = rgb & 0xFF;
   }

   public static Color fromHex(String hex) {
      if (hex.startsWith("#")) {
         hex = hex.substring(1);
      }

      try {
         int rgb = Integer.parseInt(hex, 16);
         return new Color(rgb);
      } catch (NumberFormatException var2) {
         throw new IllegalArgumentException("Invalid hex color: " + hex, var2);
      }
   }

   public int getRed() {
      return this.r;
   }

   public int getGreen() {
      return this.g;
   }

   public int getBlue() {
      return this.b;
   }

   public int getRGB() {
      return this.rgb;
   }

   public int getARGB() {
      return 0xFF000000 | this.rgb;
   }

   public String toHexString() {
      return String.format("#%06X", this.rgb);
   }

   public Color lighter(float factor) {
      factor = Mth.clamp(factor, 0.0F, 1.0F);
      int newR = this.r + (int)((255 - this.r) * factor);
      int newG = this.g + (int)((255 - this.g) * factor);
      int newB = this.b + (int)((255 - this.b) * factor);
      return new Color(newR, newG, newB);
   }

   public Color darker(float factor) {
      factor = Mth.clamp(factor, 0.0F, 1.0F);
      int newR = (int)(this.r * (1.0F - factor));
      int newG = (int)(this.g * (1.0F - factor));
      int newB = (int)(this.b * (1.0F - factor));
      return new Color(newR, newG, newB);
   }

   public Color blend(Color other, float ratio) {
      ratio = Mth.clamp(ratio, 0.0F, 1.0F);
      int newR = (int)(this.r * (1.0F - ratio) + other.r * ratio);
      int newG = (int)(this.g * (1.0F - ratio) + other.g * ratio);
      int newB = (int)(this.b * (1.0F - ratio) + other.b * ratio);
      return new Color(newR, newG, newB);
   }

   public Component colorize(String text) {
      return Component.literal(text).withStyle(Style.EMPTY.withColor(this.getRGB()));
   }

   @Override
   public boolean equals(Object obj) {
      if (this == obj) {
         return true;
      } else if (obj != null && this.getClass() == obj.getClass()) {
         Color color = (Color)obj;
         return this.rgb == color.rgb;
      } else {
         return false;
      }
   }

   @Override
   public int hashCode() {
      return this.rgb;
   }

   @Override
   public String toString() {
      return String.format("Color[r=%d,g=%d,b=%d,hex=%s]", this.r, this.g, this.b, this.toHexString());
   }
}
