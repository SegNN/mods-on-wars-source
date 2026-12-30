package com.fullfud.fullfud.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public class BfGlyphFont {
   public static final int GLYPH_WIDTH = 12;
   public static final int GLYPH_HEIGHT = 18;
   private static final int GLYPH_COUNT = 256;
   private static final int GLYPH_PIXEL_COUNT = 216;
   private static final int MCM_CHAR_FIELD_BYTES = 64;
   private static final int MCM_PIXELS_PER_BYTE = 4;
   private static final ResourceLocation[] DEFAULT_FONT_RESOURCES = new ResourceLocation[]{
      new ResourceLocation("fullfud", "osd/default.mcm"), new ResourceLocation("fullfud", "osd/betaflight.mcm")
   };
   private final ResourceLocation[] fontResources;
   private final int[][] glyphs = new int[256][216];
   private boolean loaded;
   private boolean failed;

   public BfGlyphFont() {
      this(DEFAULT_FONT_RESOURCES);
   }

   public BfGlyphFont(ResourceLocation... fontResources) {
      if (fontResources != null && fontResources.length != 0) {
         this.fontResources = Arrays.copyOf(fontResources, fontResources.length);
      } else {
         this.fontResources = DEFAULT_FONT_RESOURCES;
      }
   }

   public void ensureLoaded() {
      if (!this.loaded && !this.failed) {
         for (ResourceLocation resource : this.fontResources) {
            try {
               try (
                  InputStream stream = Minecraft.getInstance().getResourceManager().open(resource);
                  BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
               ) {
                  List<String> lines = reader.lines().collect(Collectors.toList());
                  this.parseMcm(lines);
                  this.loaded = true;
               }

               return;
            } catch (Exception var13) {
            }
         }

         this.failed = true;
      }
   }

   public boolean isLoaded() {
      return this.loaded;
   }

   public void drawCode(GuiGraphics guiGraphics, int code, int x, int y, int foregroundColor, int backgroundColor) {
      if (this.loaded) {
         this.drawGlyph(guiGraphics, code & 0xFF, x, y, foregroundColor, backgroundColor);
      }
   }

   public void drawCodeScaled(GuiGraphics guiGraphics, int code, int x, int y, float scale, int foregroundColor, int backgroundColor) {
      if (this.loaded) {
         if (Float.isFinite(scale) && !(scale <= 0.0F)) {
            if (Math.abs(scale - 1.0F) < 1.0E-4F) {
               this.drawGlyph(guiGraphics, code & 0xFF, x, y, foregroundColor, backgroundColor);
            } else {
               this.drawGlyphScaled(guiGraphics, code & 0xFF, x, y, scale, foregroundColor, backgroundColor);
            }
         }
      }
   }

   public boolean hasVisiblePixels(int code) {
      if (!this.loaded) {
         return false;
      } else {
         int[] glyph = this.glyphs[code & 0xFF];

         for (int value : glyph) {
            if (value == 2) {
               return true;
            }
         }

         return false;
      }
   }

   private void drawGlyph(GuiGraphics guiGraphics, int glyphIndex, int x, int y, int foregroundColor, int backgroundColor) {
      int[] glyph = this.glyphs[glyphIndex];

      for (int py = 0; py < 18; py++) {
         int rowStart = py * 12;
         int px = 0;

         while (px < 12) {
            int value = glyph[rowStart + px];
            if (value != 2 && value != 0) {
               px++;
            } else {
               int runStart = px++;

               while (px < 12 && glyph[rowStart + px] == value) {
                  px++;
               }

               guiGraphics.fill(x + runStart, y + py, x + px, y + py + 1, value == 2 ? foregroundColor : backgroundColor);
            }
         }
      }
   }

   private void drawGlyphScaled(GuiGraphics guiGraphics, int glyphIndex, int x, int y, float scale, int foregroundColor, int backgroundColor) {
      int[] glyph = this.glyphs[glyphIndex];

      for (int py = 0; py < 18; py++) {
         int y0 = y + Math.round(py * scale);
         int y1 = y + Math.round((py + 1) * scale);
         if (y1 <= y0) {
            y1 = y0 + 1;
         }

         int rowStart = py * 12;
         int px = 0;

         while (px < 12) {
            int value = glyph[rowStart + px];
            if (value != 2 && value != 0) {
               px++;
            } else {
               int runStart = px++;

               while (px < 12 && glyph[rowStart + px] == value) {
                  px++;
               }

               int x0 = x + Math.round(runStart * scale);
               int x1 = x + Math.round(px * scale);
               if (x1 <= x0) {
                  x1 = x0 + 1;
               }

               guiGraphics.fill(x0, y0, x1, y1, value == 2 ? foregroundColor : backgroundColor);
            }
         }
      }
   }

   private void parseMcm(List<String> lines) throws IOException {
      if (!lines.isEmpty() && lines.get(0).trim().equals("MAX7456")) {
         int glyphIndex = 0;
         int[] tempPixels = new int[256];
         int tempIndex = 0;

         for (int i = 1; i < lines.size() && glyphIndex < 256; i++) {
            String line = lines.get(i).trim();
            if (!line.isEmpty()) {
               if (line.length() != 8) {
                  throw new IOException("Invalid MCM line length at line " + (i + 1));
               }

               int byteValue = Integer.parseInt(line, 2);

               for (int pair = 0; pair < 4; pair++) {
                  int shift = 6 - pair * 2;
                  tempPixels[tempIndex++] = byteValue >> shift & 3;
               }

               if (tempIndex == tempPixels.length) {
                  System.arraycopy(tempPixels, 0, this.glyphs[glyphIndex], 0, 216);
                  glyphIndex++;
                  tempIndex = 0;
               }
            }
         }

         for (int ix = glyphIndex; ix < 256; ix++) {
            Arrays.fill(this.glyphs[ix], 1);
         }
      } else {
         throw new IOException("Invalid MCM header");
      }
   }
}
