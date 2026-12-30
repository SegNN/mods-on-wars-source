package com.flpv.client.kpk;

import com.flpv.client.ui.UiFont;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

final class TabletText {
   static final int PAD = 2;
   private static final int MAX_ENTRIES = 600;
   private static final AtomicInteger IDS = new AtomicInteger();
   private static final Map<String, TabletText.Entry> CACHE = new LinkedHashMap<>(256, 0.75F, true);
   private static Font base;
   private static Font caseBase;
   private static int vectorGeneration = -1;
   private static final Map<Integer, FontMetrics> METRICS = new HashMap<>();
   private static final Map<Integer, FontMetrics> PLAYER_METRICS = new HashMap<>();
   private static final Map<Integer, FontMetrics> HEAD_METRICS = new HashMap<>();
   private static final Map<Integer, float[]> CAPS = new HashMap<>();
   private static final Map<Integer, Boolean> CLOSED = new HashMap<>();

   private TabletText() {
   }

   static TabletText.Entry get(String var0, int var1) {
      return get(var0, var1, true);
   }

   static TabletText.Entry get(String var0, int var1, boolean var2) {
      return get(var0, var1, var2, false);
   }

   static TabletText.Entry get(String var0, int var1, boolean var2, boolean var3) {
      var1 = Math.max(6, var1);
      checkVector();
      String var4 = (var3 ? "P" : "") + (UiFont.here() ? (UiFont.capsVector() ? "C" : "V") : "") + var1 + (var2 ? ":" : "~") + var0;
      TabletText.Entry var5 = CACHE.get(var4);
      if (var5 != null) {
         return var5;
      } else {
         var5 = rasterize(var0, var1, var2, var3);
         CACHE.put(var4, var5);
         if (CACHE.size() > 600) {
            Iterator var6 = CACHE.values().iterator();
            Minecraft.getInstance().getTextureManager().release(((TabletText.Entry)var6.next()).texture());
            var6.remove();
         }

         return var5;
      }
   }

   static int width(String var0, int var1) {
      return get(var0, var1).advance();
   }

   static int lineHeight(int var0) {
      return get("Ag", var0).lineHeight();
   }

   static void clear() {
      CACHE.values().forEach(var0 -> Minecraft.getInstance().getTextureManager().release(var0.texture()));
      CACHE.clear();
   }

   private static void checkVector() {
      if (vectorGeneration != UiFont.generation()) {
         vectorGeneration = UiFont.generation();
         clear();
         METRICS.clear();
         PLAYER_METRICS.clear();
         HEAD_METRICS.clear();
         CAPS.clear();
         CLOSED.clear();
      }
   }

   static boolean heading(String var0) {
      if (UiFont.capsVector()) {
         return false;
      } else {
         int var1 = 0;

         for (int var2 = 0; var2 < var0.length(); var2++) {
            char var3 = var0.charAt(var2);
            if (Character.isLowerCase(var3)) {
               return false;
            }

            if (Character.isUpperCase(var3)) {
               var1++;
            }
         }

         return var1 >= 2;
      }
   }

   private static Font sized(boolean var0, int var1, String var2) {
      return UiFont.here() && !var0 && heading(var2) ? font().deriveFont((float)var1) : sized(var0, var1);
   }

   private static Font sized(boolean var0, int var1) {
      return UiFont.here() ? UiFont.sized(var1) : font(var0).deriveFont((float)var1);
   }

   private static Font font(boolean var0) {
      if (!var0) {
         return font();
      } else if (caseBase != null) {
         return caseBase;
      } else {
         try {
            Font var2;
            try (InputStream var1 = Minecraft.getInstance().getResourceManager().open(new ResourceLocation("flpv", "font/frontpolecase.ttf"))) {
               var2 = caseBase = Font.createFont(0, var1);
            }

            return var2;
         } catch (Exception var6) {
            return caseBase = font();
         }
      }
   }

   private static Font font() {
      if (base != null) {
         return base;
      } else {
         try {
            Font var1;
            try (InputStream var0 = Minecraft.getInstance().getResourceManager().open(new ResourceLocation("kpk", "font/minecraft_ten_two.ttf"))) {
               var1 = base = Font.createFont(0, var0);
            }

            return var1;
         } catch (Exception var5) {
            throw new IllegalStateException("Cannot load the KPK pixel font", var5);
         }
      }
   }

   private static Object metricsHint(int var0, boolean var1) {
      if (UiFont.here()) {
         return RenderingHints.VALUE_FRACTIONALMETRICS_ON;
      } else {
         boolean var2 = CLOSED.computeIfAbsent(var1 ? -var0 : var0, var2x -> {
            Font var3 = font(var1).deriveFont((float)var0);

            for (String var7 : new String[]{"Н", "0", "А"}) {
               BufferedImage var8 = new BufferedImage(var0 * 2 + 4, var0 * 2 + 4, 2);
               Graphics2D var9 = var8.createGraphics();
               var9.setFont(var3);
               var9.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
               var9.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
               var9.setColor(Color.WHITE);
               var9.drawString(var7, 2, var0 + 2);
               var9.dispose();
               if (!open(var8)) {
                  return true;
               }
            }

            return false;
         });
         return var2 ? RenderingHints.VALUE_FRACTIONALMETRICS_ON : RenderingHints.VALUE_FRACTIONALMETRICS_OFF;
      }
   }

   private static boolean open(BufferedImage var0) {
      int var1 = 0;

      for (int var2 = 0; var2 < var0.getHeight(); var2++) {
         int var3 = -1;
         int var4 = -1;

         for (int var5 = 0; var5 < var0.getWidth(); var5++) {
            if (var0.getRGB(var5, var2) >>> 24 >= 150) {
               if (var3 < 0) {
                  var3 = var5;
               }

               var4 = var5;
            }
         }

         for (int var6 = var3 + 1; var3 >= 0 && var6 < var4; var6++) {
            if (var0.getRGB(var6, var2) >>> 24 <= 110) {
               var1++;
               break;
            }
         }
      }

      return var1 >= 2;
   }

   private static int face(int var0) {
      return UiFont.here() ? -var0 : var0;
   }

   static float[] cap(int var0) {
      var0 = Math.max(6, var0);
      float[] var1 = CAPS.get(face(var0));
      if (var1 != null) {
         return var1;
      } else {
         checkVector();
         Font var2 = sized(false, var0);
         FontRenderContext var3 = new FontRenderContext(null, false, false);
         Rectangle2D var4 = var2.createGlyphVector(var3, "Н").getVisualBounds();
         BufferedImage var5 = new BufferedImage(1, 1, 2);
         Graphics2D var6 = var5.createGraphics();
         var6.setFont(var2);
         var6.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
         int var7 = var6.getFontMetrics().getAscent();
         var6.dispose();
         var1 = new float[]{var7 + (float)var4.getY(), Math.max(1.0F, (float)var4.getHeight())};
         CAPS.put(face(var0), var1);
         return var1;
      }
   }

   static int measure(String var0, int var1) {
      return measure(var0, var1, false);
   }

   static int measure(String var0, int var1, boolean var2) {
      if (var0.isEmpty()) {
         return 0;
      } else {
         var1 = Math.max(6, var1);
         checkVector();
         if (!var2 || UiFont.here()) {
            var0 = UiFont.signs(var0);
         }

         boolean var3 = !var2 && UiFont.here() && heading(var0);
         Map var4 = var3 ? HEAD_METRICS : (var2 ? PLAYER_METRICS : METRICS);
         FontMetrics var5 = (FontMetrics)var4.get(face(var1));
         if (var5 == null) {
            BufferedImage var6 = new BufferedImage(1, 1, 2);
            Graphics2D var7 = var6.createGraphics();
            var7.setFont(var3 ? sized(false, var1, var0) : sized(var2, var1));
            var7.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, metricsHint(var1, var2));
            var5 = var7.getFontMetrics();
            var7.dispose();
            var4.put(face(var1), var5);
         }

         return var5.stringWidth(var0);
      }
   }

   private static TabletText.Entry rasterize(String var0, int var1, boolean var2, boolean var3) {
      if (!var3 || UiFont.here()) {
         var0 = UiFont.signs(var0);
      }

      Font var4 = sized(var3, var1, var0);
      BufferedImage var5 = new BufferedImage(1, 1, 2);
      Graphics2D var6 = var5.createGraphics();
      var6.setFont(var4);
      var6.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, metricsHint(var1, var3));
      FontMetrics var7 = var6.getFontMetrics();
      int var8 = Math.max(1, var7.stringWidth(var0));
      int var9 = var7.getAscent();
      int var10 = var7.getHeight();
      var6.dispose();
      if (!var3 && UiFont.here() && heading(var0)) {
         float[] var11 = cap(var1);
         Rectangle2D var12 = var4.createGlyphVector(new FontRenderContext(null, false, false), "Н").getVisualBounds();
         var9 = Math.round(var11[0] + var11[1] / 2.0F + (float)var12.getHeight() / 2.0F);
         var10 = Math.max(var10, lineHeight(var1));
      }

      int var20 = 2 + (UiFont.here() ? (int)Math.ceil(var1 * 0.3) : 0);
      int var21 = var8 + 4 + 1;
      int var13 = var10 + 2 + var20 + 1;
      BufferedImage var14 = new BufferedImage(var21, var13, 2);
      Graphics2D var15 = var14.createGraphics();
      var15.setFont(var4);
      var15.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      var15.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, metricsHint(var1, var3));
      if (var2) {
         var15.setColor(new Color(0, 0, 0, 205));
         var15.drawString(var0, 3, var20 + 1 + var9);
      }

      var15.setColor(Color.WHITE);
      var15.drawString(var0, 2, var20 + var9);
      var15.dispose();
      NativeImage var16 = new NativeImage(var21, var13, false);

      for (int var17 = 0; var17 < var13; var17++) {
         for (int var18 = 0; var18 < var21; var18++) {
            int var19 = var14.getRGB(var18, var17);
            var16.setPixelRGBA(var18, var17, var19 & -16711936 | var19 >>> 16 & 0xFF | (var19 & 0xFF) << 16);
         }
      }

      DynamicTexture var22 = new DynamicTexture(var16);
      var22.setFilter(true, false);
      ResourceLocation var23 = new ResourceLocation("kpk", "map_text/" + IDS.incrementAndGet());
      Minecraft.getInstance().getTextureManager().register(var23, var22);
      var22.setPixels(null);
      return new TabletText.Entry(var23, var21, var13, var8, var9, var10, var20);
   }

   record Entry(ResourceLocation texture, int width, int height, int advance, int ascent, int lineHeight, int top) {
   }
}
