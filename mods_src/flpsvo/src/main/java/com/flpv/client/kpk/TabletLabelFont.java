package com.flpv.client.kpk;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;

public final class TabletLabelFont {
   private final Font font;

   public TabletLabelFont(InputStream var1) throws Exception {
      this.font = Font.createFont(0, var1);

      for (MenuSection var5 : MenuSection.values()) {
         if (this.font.canDisplayUpTo(var5.caption()) != -1) {
            throw new IllegalArgumentException("Supplied font cannot display " + var5.caption());
         }
      }
   }

   public TabletLabelFont.Raster rasterize(int var1) {
      Font var2 = this.font.deriveFont((float)var1);
      FontRenderContext var3 = new FontRenderContext(null, true, false);
      EnumMap var4 = new EnumMap<>(MenuSection.class);
      EnumMap var5 = new EnumMap<>(MenuSection.class);
      int var6 = 0;
      int var7 = 1;

      for (MenuSection var11 : MenuSection.values()) {
         GlyphVector var12 = var2.createGlyphVector(var3, var11.caption());
         Rectangle var13 = var12.getPixelBounds(var3, 0.0F, 0.0F);
         var4.put(var11, var13);
         var5.put(var11, var12);
         var6 += var13.width + 4;
         var7 = Math.max(var7, var13.height + 2);
      }

      BufferedImage var17 = new BufferedImage(var6, var7, 2);
      Graphics2D var18 = var17.createGraphics();
      var18.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      var18.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
      var18.setColor(Color.WHITE);
      EnumMap var19 = new EnumMap<>(MenuSection.class);
      int var20 = 0;

      for (MenuSection var15 : MenuSection.values()) {
         Rectangle var16 = (Rectangle)var4.get(var15);
         var18.drawGlyphVector((GlyphVector)var5.get(var15), var20 + 1 - var16.x, 1 - var16.y);
         var19.put(var15, new TabletLabelFont.Glyph(var20, var16.width + 2, var16.height + 2));
         var20 += var16.width + 4;
      }

      var18.dispose();
      return new TabletLabelFont.Raster(var17, Map.copyOf(var19));
   }

   public record Glyph(int x, int width, int height) {
   }

   public record Raster(BufferedImage image, Map<MenuSection, TabletLabelFont.Glyph> glyphs) {
   }
}
