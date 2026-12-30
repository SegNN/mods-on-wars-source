package com.flpv.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.FutureTask;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public final class FLPVFont {
   private static final float SCALE = 0.5F;
   private static final int CHARS_PER_PAGE = 256;
   private static final int PADDING = 4;
   private static final Map<Integer, FLPVFont> SIZED_TEN_FONTS = new ConcurrentHashMap<>();
   private static final Map<Integer, FLPVFont> SIZED_TEN_FONTS_NO_AA = new ConcurrentHashMap<>();
   private static final Map<Integer, FLPVFont> SIZED_PIXEL_FONTS = new ConcurrentHashMap<>();
   private static final Map<Integer, FLPVFont> SIZED_CASE_FONTS = new ConcurrentHashMap<>();
   private static volatile Font BASE_TEN_FONT;
   private static volatile Font BASE_PIXEL_FONT;
   private static volatile Font BASE_CASE_FONT;
   private static final Map<Integer, FLPVFont> SIZED_VECTOR_FONTS = new ConcurrentHashMap<>();
   private static volatile int vectorGeneration = -1;
   private final Font font;
   private final String fontId;
   private final FontRenderContext frc;
   private final List<FLPVFont.GlyphPage> pages = new ArrayList<>();
   private final FLPVFont.Glyph[][] glyphTable = new FLPVFont.Glyph[256][];
   private static FLPVFont.Glyph[] scratchGlyph = new FLPVFont.Glyph[128];
   private static float[] scratchVal = new float[512];
   private final Map<String, Float> widthCache = new ConcurrentHashMap<>();
   private final float sizePx;
   private final int lineHeight;
   private final float capHeight;
   private final float topBearing;
   private final boolean noAA;
   private final boolean smooth;
   private final float scale;
   private volatile FLPVFont tenTwin;
   private static final Map<Integer, FLPVFont> CELL_FONTS = new ConcurrentHashMap<>();
   final Map<Integer, FutureTask<FLPVFont.Art>> ahead = new ConcurrentHashMap<>();
   final Set<Integer> shownPages = ConcurrentHashMap.newKeySet();

   private static void loadBaseFonts() {
      try (InputStream var0 = FLPVFont.class.getResourceAsStream("/assets/flpv/font/minecraft_ten_two.ttf")) {
         if (var0 != null) {
            BASE_TEN_FONT = Font.createFont(0, var0);
         }
      } catch (Throwable var11) {
         BASE_TEN_FONT = null;
      }

      try (InputStream var12 = FLPVFont.class.getResourceAsStream("/assets/flpv/font/pikseli-prosto-regular.ttf")) {
         if (var12 != null) {
            BASE_PIXEL_FONT = Font.createFont(0, var12);
         }
      } catch (Throwable var9) {
         BASE_PIXEL_FONT = null;
      }

      try (InputStream var13 = FLPVFont.class.getResourceAsStream("/assets/flpv/font/frontpolecase.ttf")) {
         if (var13 != null) {
            BASE_CASE_FONT = Font.createFont(0, var13);
         }
      } catch (Throwable var7) {
         BASE_CASE_FONT = null;
      }

      if (BASE_TEN_FONT == null) {
         BASE_TEN_FONT = new Font("SansSerif", 0, 20);
      }

      if (BASE_CASE_FONT == null) {
         BASE_CASE_FONT = BASE_TEN_FONT;
      }

      if (BASE_PIXEL_FONT == null) {
         BASE_PIXEL_FONT = BASE_TEN_FONT;
      }
   }

   private static FLPVFont vector(float var0) {
      if (!UiFont.here()) {
         return null;
      } else {
         if (vectorGeneration != UiFont.generation()) {
            freshVectors();
         }

         return vector(Math.round(var0));
      }
   }

   private static FLPVFont vector(int var0) {
      return SIZED_VECTOR_FONTS.computeIfAbsent(var0, var0x -> new FLPVFont("vec" + var0x, UiFont.base(), var0x.intValue() * UiFont.factor(), false));
   }

   private static synchronized void freshVectors() {
      if (vectorGeneration != UiFont.generation()) {
         SIZED_VECTOR_FONTS.clear();
         vectorGeneration = UiFont.generation();
      }
   }

   private FLPVFont headingTwin(String var1) {
      if (this.smooth && !this.fontId.startsWith("vecten") && BASE_TEN_FONT != null && !UiFont.capsVector()) {
         int var2 = 0;

         for (int var3 = 0; var3 < var1.length(); var3++) {
            char var4 = var1.charAt(var3);
            if ((var4 == 167 || var4 == '&') && var3 + 1 < var1.length()) {
               var3++;
            } else {
               if (Character.isLowerCase(var4)) {
                  return null;
               }

               if (Character.isUpperCase(var4)) {
                  var2++;
               }
            }
         }

         if (var2 < 2) {
            return null;
         } else {
            FLPVFont var5 = this.tenTwin;
            return var5 == null ? this.twin() : var5;
         }
      } else {
         return null;
      }
   }

   private synchronized FLPVFont twin() {
      FLPVFont var1 = this.tenTwin;
      if (var1 == null) {
         int var2 = Math.max(1, Math.round(this.sizePx / UiFont.factor()));
         this.tenTwin = var1 = new FLPVFont("vecten" + var2, BASE_TEN_FONT, var2, false);
      }

      return var1;
   }

   public static FLPVFont get(float var0) {
      FLPVFont var1 = vector(var0);
      if (var1 != null) {
         return var1;
      } else {
         float var2 = Math.round(var0);
         int var3 = Math.round(var2 * 10.0F);
         return SIZED_TEN_FONTS.computeIfAbsent(var3, var1x -> new FLPVFont("ten", BASE_TEN_FONT, var2, false));
      }
   }

   public static FLPVFont getNoAA(float var0) {
      FLPVFont var1 = vector(var0);
      if (var1 != null) {
         return var1;
      } else {
         float var2 = Math.round(var0);
         int var3 = Math.round(var2 * 10.0F);
         return SIZED_TEN_FONTS_NO_AA.computeIfAbsent(var3, var1x -> new FLPVFont("ten_no_aa", BASE_TEN_FONT, var2, true));
      }
   }

   public static FLPVFont getPixel(float var0) {
      FLPVFont var1 = vector(var0);
      if (var1 != null) {
         return var1;
      } else {
         float var2 = Math.round(var0);
         int var3 = Math.round(var2 * 10.0F);
         return SIZED_PIXEL_FONTS.computeIfAbsent(var3, var1x -> new FLPVFont("pixel", BASE_PIXEL_FONT, var2, false));
      }
   }

   public static FLPVFont getCase(float var0) {
      FLPVFont var1 = vector(var0);
      if (var1 != null) {
         return var1;
      } else {
         float var2 = Math.round(var0);
         int var3 = Math.round(var2 * 10.0F);
         return SIZED_CASE_FONTS.computeIfAbsent(var3, var1x -> new FLPVFont("case", BASE_CASE_FONT, var2, true));
      }
   }

   static FLPVFont cells(int var0) {
      return CELL_FONTS.computeIfAbsent(var0, var0x -> new FLPVFont("cells" + var0x, BASE_CASE_FONT, 8.0F * var0x.intValue(), true));
   }

   public static FLPVFont block() {
      return get(16.0F);
   }

   public static FLPVFont title() {
      return get(20.0F);
   }

   private static boolean holesClosed(Font var0) {
      int var1 = Math.max(8, Math.round(var0.getSize2D()));

      for (String var5 : new String[]{"Н", "0", "А"}) {
         BufferedImage var6 = new BufferedImage(var1 * 2 + 4, var1 * 2 + 4, 2);
         Graphics2D var7 = var6.createGraphics();
         var7.setFont(var0);
         var7.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
         var7.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
         var7.setColor(Color.WHITE);
         var7.drawString(var5, 2, var1 + 2);
         var7.dispose();
         int var8 = 0;

         for (int var9 = 0; var9 < var6.getHeight(); var9++) {
            int var10 = -1;
            int var11 = -1;

            for (int var12 = 0; var12 < var6.getWidth(); var12++) {
               if (var6.getRGB(var12, var9) >>> 24 >= 128) {
                  if (var10 < 0) {
                     var10 = var12;
                  }

                  var11 = var12;
               }
            }

            for (int var13 = var10 + 1; var10 >= 0 && var13 < var11; var13++) {
               if (var6.getRGB(var13, var9) >>> 24 < 128) {
                  var8++;
                  break;
               }
            }
         }

         if (var8 < 2) {
            return true;
         }
      }

      return false;
   }

   public FLPVFont(String var1, Font var2, float var3, boolean var4) {
      this.fontId = var1;
      this.sizePx = var3;
      this.smooth = var1.startsWith("vec");
      this.scale = !this.smooth && !var1.startsWith("cells") ? 0.5F : 1.0F;
      this.font = (var2 != null ? var2 : new Font("SansSerif", 0, 20)).deriveFont(var3 / this.scale);
      boolean var5 = var4 && !holesClosed(this.font);
      this.noAA = var5;
      BufferedImage var6 = new BufferedImage(1, 1, 2);
      Graphics2D var7 = var6.createGraphics();
      if (var5) {
         var7.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
         var7.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
         var7.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
      } else {
         var7.setRenderingHint(
            RenderingHints.KEY_FRACTIONALMETRICS, this.smooth ? RenderingHints.VALUE_FRACTIONALMETRICS_OFF : RenderingHints.VALUE_FRACTIONALMETRICS_ON
         );
         var7.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         var7.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      }

      this.frc = var7.getFontRenderContext();
      FontMetrics var8 = var7.getFontMetrics(this.font);
      this.lineHeight = Math.max(1, Math.round(var8.getHeight() * this.scale));
      float var9 = this.lineHeight * 0.7F;
      float var10 = (this.lineHeight - var9) * 0.35F;

      try {
         Rectangle2D var11 = this.font.createGlyphVector(this.frc, "HEНT").getVisualBounds();
         if (var11.getHeight() > 0.0) {
            var9 = (float)(var11.getHeight() * this.scale);
            var10 = (float)((var8.getAscent() + var11.getY()) * this.scale);
         }
      } catch (Throwable var12) {
      }

      this.capHeight = var9;
      this.topBearing = var10;
      var7.dispose();
   }

   public int getLineHeight() {
      return this.lineHeight;
   }

   public float getCapHeight() {
      return this.capHeight;
   }

   public float getTopBearing() {
      return this.topBearing;
   }

   public float getYForBox(float var1, float var2) {
      return var1 + (var2 - this.capHeight) / 2.0F - this.topBearing;
   }

   public void drawCenteredInBox(PoseStack var1, String var2, float var3, float var4, float var5, float var6, int var7) {
      float var8 = this.getYForBox(var4, var6);
      this.drawCentered(var1, var2, var3 + var5 / 2.0F, var8, var7);
   }

   public void drawCenteredInBoxWithShadow(PoseStack var1, String var2, float var3, float var4, float var5, float var6, int var7) {
      float var8 = this.getYForBox(var4, var6);
      this.drawCenteredWithShadow(var1, var2, var3 + var5 / 2.0F, var8, var7);
   }

   public float getWidth(String var1) {
      if (var1 != null && !var1.isEmpty()) {
         FLPVFont var2 = this.headingTwin(var1);
         if (var2 != null) {
            return var2.getWidth(var1);
         } else {
            Float var3 = this.widthCache.get(var1);
            if (var3 != null) {
               return var3;
            } else {
               float var4 = 0.0F;

               for (int var5 = 0; var5 < var1.length(); var5++) {
                  char var6 = var1.charAt(var5);
                  if ((var6 == 167 || var6 == '&') && var5 + 1 < var1.length()) {
                     var5++;
                  } else {
                     FLPVFont.Glyph var7 = this.locate(var6);
                     if (var7 != null) {
                        var4 += var7.adv * this.scale;
                     }
                  }
               }

               if (this.widthCache.size() >= 4000) {
                  this.widthCache.clear();
               }

               this.widthCache.put(var1, var4);
               return var4;
            }
         }
      } else {
         return 0.0F;
      }
   }

   public int width(String var1) {
      return Math.round(this.getWidth(var1));
   }

   public List<String> wrap(String var1, float var2) {
      ArrayList var3 = new ArrayList();
      if (var1 != null && !var1.isEmpty()) {
         for (String var7 : var1.split("\n")) {
            if (this.getWidth(var7) <= var2) {
               var3.add(var7);
            } else {
               String[] var8 = var7.split(" ");
               StringBuilder var9 = new StringBuilder();

               for (String var13 : var8) {
                  String var14 = var9.isEmpty() ? var13 : var9 + " " + var13;
                  if (this.getWidth(var14) <= var2) {
                     var9 = new StringBuilder(var14);
                  } else {
                     if (!var9.isEmpty()) {
                        var3.add(var9.toString());
                     }

                     var9 = new StringBuilder(var13);
                  }
               }

               if (!var9.isEmpty()) {
                  var3.add(var9.toString());
               }
            }
         }

         return var3;
      } else {
         return var3;
      }
   }

   public void draw(PoseStack var1, String var2, float var3, float var4, int var5) {
      this.draw(var1, var2, var3, var4, var5, false);
   }

   public void draw(PoseStack var1, String var2, float var3, float var4, int var5, boolean var6) {
      if (var2 != null && !var2.isEmpty()) {
         FLPVFont var7 = this.headingTwin(var2);
         if (var7 != null) {
            var7.draw(var1, var2, var3, var4 + this.topBearing + this.capHeight / 2.0F - var7.topBearing - var7.capHeight / 2.0F, var5, var6);
         } else {
            float var8 = (var5 >>> 24 & 0xFF) / 255.0F;
            if (var8 <= 0.0F) {
               var8 = 1.0F;
            }

            float var9 = (var5 >>> 16 & 0xFF) / 255.0F;
            float var10 = (var5 >>> 8 & 0xFF) / 255.0F;
            float var11 = (var5 & 0xFF) / 255.0F;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            var1.pushPose();
            var1.translate(Math.round(var3), Math.round(var4), 0.0F);
            var1.scale(this.scale, this.scale, 1.0F);
            Matrix4f var12 = var1.last().pose();
            int var13 = 0;
            float var14 = 0.0F;
            float var15 = var9;
            float var16 = var10;
            float var17 = var11;

            for (int var18 = 0; var18 < var2.length(); var18++) {
               char var19 = var2.charAt(var18);
               if ((var19 == 167 || var19 == '&') && var18 + 1 < var2.length()) {
                  if (!var6) {
                     float[] var41 = colorCode(Character.toLowerCase(var2.charAt(++var18)));
                     if (var41 != null) {
                        var15 = var41[0];
                        var16 = var41[1];
                        var17 = var41[2];
                     }
                  } else {
                     var18++;
                  }
               } else {
                  FLPVFont.Glyph var20 = this.locate(var19);
                  if (var20 != null) {
                     if (var13 == scratchGlyph.length) {
                        scratchGlyph = Arrays.copyOf(scratchGlyph, var13 * 2);
                        scratchVal = Arrays.copyOf(scratchVal, var13 * 8);
                     }

                     scratchGlyph[var13] = var20;
                     int var21 = var13 * 4;
                     scratchVal[var21] = var14;
                     scratchVal[var21 + 1] = var15;
                     scratchVal[var21 + 2] = var16;
                     scratchVal[var21 + 3] = var17;
                     var13++;
                     var14 += var20.adv;
                  }
               }
            }

            Tesselator var39 = Tesselator.getInstance();

            for (int var40 = 0; var40 < var13; var40++) {
               FLPVFont.Glyph var42 = scratchGlyph[var40];
               if (var42 != null) {
                  FLPVFont.GlyphPage var43 = var42.page;
                  RenderSystem.setShaderTexture(0, var43.texture);
                  short var22 = 9728;
                  RenderSystem.texParameter(3553, 10241, var22);
                  RenderSystem.texParameter(3553, 10240, var22);
                  BufferBuilder var23 = var39.getBuilder();
                  var23.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

                  for (int var24 = var40; var24 < var13; var24++) {
                     FLPVFont.Glyph var25 = scratchGlyph[var24];
                     if (var25 != null && var25.page == var43) {
                        scratchGlyph[var24] = null;
                        int var26 = var24 * 4;
                        float var27 = scratchVal[var26] - var25.left;
                        float var28 = scratchVal[var26 + 1];
                        float var29 = scratchVal[var26 + 2];
                        float var30 = scratchVal[var26 + 3];
                        float var31 = var25.width;
                        float var32 = var25.height;
                        float var33 = var25.u * var43.invW;
                        float var34 = var25.v * var43.invH;
                        float var35 = (var25.u + var31) * var43.invW;
                        float var36 = (var25.v + var32) * var43.invH;
                        float var37 = -var25.top;
                        float var38 = var32 - var25.top;
                        var23.vertex(var12, var27, var38, 0.0F).uv(var33, var36).color(var28, var29, var30, var8).endVertex();
                        var23.vertex(var12, var27 + var31, var38, 0.0F).uv(var35, var36).color(var28, var29, var30, var8).endVertex();
                        var23.vertex(var12, var27 + var31, var37, 0.0F).uv(var35, var34).color(var28, var29, var30, var8).endVertex();
                        var23.vertex(var12, var27, var37, 0.0F).uv(var33, var34).color(var28, var29, var30, var8).endVertex();
                     }
                  }

                  var39.end();
               }
            }

            var1.popPose();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
         }
      }
   }

   public void drawCentered(PoseStack var1, String var2, float var3, float var4, int var5) {
      float var6 = this.getWidth(var2);
      this.draw(var1, var2, var3 - var6 / 2.0F, var4, var5);
   }

   public void drawRight(PoseStack var1, String var2, float var3, float var4, int var5) {
      float var6 = this.getWidth(var2);
      this.draw(var1, var2, var3 - var6, var4, var5);
   }

   public void drawWithShadow(PoseStack var1, String var2, float var3, float var4, int var5) {
      if (var2 != null && !var2.isEmpty()) {
         int var6 = var5 >>> 24 & 0xFF;
         if (var6 <= 0) {
            var6 = 255;
         }

         int var7 = Math.max(1, Math.round(var6 * 0.65F));
         int var8 = var7 << 24 | 0;
         this.draw(var1, var2, var3 + 1.0F, var4 + 1.0F, var8, true);
         this.draw(var1, var2, var3, var4, var5, false);
      }
   }

   public void drawCenteredWithShadow(PoseStack var1, String var2, float var3, float var4, int var5) {
      float var6 = this.getWidth(var2);
      this.drawWithShadow(var1, var2, var3 - var6 / 2.0F, var4, var5);
   }

   public void drawRightWithShadow(PoseStack var1, String var2, float var3, float var4, int var5) {
      float var6 = this.getWidth(var2);
      this.drawWithShadow(var1, var2, var3 - var6, var4, var5);
   }

   private FLPVFont.Glyph locate(char var1) {
      FLPVFont.Glyph[] var2 = this.glyphTable[var1 >> '\b'];
      if (var2 != null) {
         FLPVFont.Glyph var3 = var2[var1 & 255];
         if (var3 != null) {
            return var3;
         }
      }

      int var7 = 256 * (var1 / 256);
      FLPVFont.GlyphPage var4 = null;

      for (FLPVFont.GlyphPage var6 : this.pages) {
         if (var6.from == var7) {
            var4 = var6;
            break;
         }
      }

      if (var4 == null) {
         var4 = new FLPVFont.GlyphPage(var7, var7 + 256);
         this.pages.add(var4);
      }

      FLPVFont.Glyph var8 = var4.get(var1);
      if (var8 != null) {
         if (var2 == null) {
            this.glyphTable[var1 >> '\b'] = var2 = new FLPVFont.Glyph[256];
         }

         var2[var1 & 255] = var8;
      }

      return var8;
   }

   private static float[] colorCode(char var0) {
      switch (var0) {
         case '0':
            return new float[]{0.0F, 0.0F, 0.0F};
         case '1':
            return new float[]{0.0F, 0.0F, 0.667F};
         case '2':
            return new float[]{0.0F, 0.667F, 0.0F};
         case '3':
            return new float[]{0.0F, 0.667F, 0.667F};
         case '4':
            return new float[]{0.667F, 0.0F, 0.0F};
         case '5':
            return new float[]{0.667F, 0.0F, 0.667F};
         case '6':
            return new float[]{1.0F, 0.667F, 0.0F};
         case '7':
            return new float[]{0.667F, 0.667F, 0.667F};
         case '8':
            return new float[]{0.333F, 0.333F, 0.333F};
         case '9':
            return new float[]{0.333F, 0.333F, 1.0F};
         case ':':
         case ';':
         case '<':
         case '=':
         case '>':
         case '?':
         case '@':
         case 'A':
         case 'B':
         case 'C':
         case 'D':
         case 'E':
         case 'F':
         case 'G':
         case 'H':
         case 'I':
         case 'J':
         case 'K':
         case 'L':
         case 'M':
         case 'N':
         case 'O':
         case 'P':
         case 'Q':
         case 'R':
         case 'S':
         case 'T':
         case 'U':
         case 'V':
         case 'W':
         case 'X':
         case 'Y':
         case 'Z':
         case '[':
         case '\\':
         case ']':
         case '^':
         case '_':
         case '`':
         default:
            return null;
         case 'a':
            return new float[]{0.333F, 1.0F, 0.333F};
         case 'b':
            return new float[]{0.333F, 1.0F, 1.0F};
         case 'c':
            return new float[]{1.0F, 0.333F, 0.333F};
         case 'd':
            return new float[]{1.0F, 0.333F, 1.0F};
         case 'e':
            return new float[]{1.0F, 1.0F, 0.333F};
         case 'f':
            return new float[]{1.0F, 1.0F, 1.0F};
      }
   }

   private char shown(char var1) {
      char var2 = this.font.canDisplay(var1) ? 0 : UiFont.instead(var1);
      return var2 == 0 ? var1 : var2;
   }

   String listName() {
      if (!this.fontId.startsWith("vec") && !this.fontId.startsWith("cells")) {
         String var1 = this.fontId;

         return switch (var1) {
            case "ten", "ten_no_aa", "pixel", "case" -> this.fontId + ":" + Math.round(this.sizePx);
            default -> null;
         };
      } else {
         return this.fontId;
      }
   }

   static FLPVFont listed(String var0) {
      int var1 = var0.indexOf(58);
      if (var1 > 0) {
         int var2 = Integer.parseInt(var0.substring(var1 + 1));
         String var3 = var0.substring(0, var1);

         return switch (var3) {
            case "ten" -> (FLPVFont)SIZED_TEN_FONTS.computeIfAbsent(var2 * 10, var1x -> new FLPVFont("ten", BASE_TEN_FONT, var2, false));
            case "ten_no_aa" -> (FLPVFont)SIZED_TEN_FONTS_NO_AA.computeIfAbsent(var2 * 10, var1x -> new FLPVFont("ten_no_aa", BASE_TEN_FONT, var2, true));
            case "pixel" -> (FLPVFont)SIZED_PIXEL_FONTS.computeIfAbsent(var2 * 10, var1x -> new FLPVFont("pixel", BASE_PIXEL_FONT, var2, false));
            case "case" -> (FLPVFont)SIZED_CASE_FONTS.computeIfAbsent(var2 * 10, var1x -> new FLPVFont("case", BASE_CASE_FONT, var2, true));
            default -> null;
         };
      } else if (var0.startsWith("cells")) {
         return cells(Integer.parseInt(var0.substring(5)));
      } else if (!UiFont.vector()) {
         return null;
      } else {
         freshVectors();
         return var0.startsWith("vecten")
            ? vector(Integer.parseInt(var0.substring(6))).twin()
            : (var0.startsWith("vec") ? vector(Integer.parseInt(var0.substring(3))) : null);
      }
   }

   public static void warm() {
      FontPages.warm();
   }

   FLPVFont.Art paint(int var1) {
      FLPVFont.Art var2 = new FLPVFont.Art();
      short var3 = 256;
      int var4 = (int)Math.ceil(Math.sqrt(var3));
      int var5 = (int)Math.ceil((double)var3 / var4);
      int var6 = 1;
      int var7 = 1;
      float[] var8 = var2.adv;
      int[] var9 = var2.cw;
      int[] var10 = var2.ch;

      for (int var11 = 0; var11 < var3; var11++) {
         char var12 = this.shown((char)(var1 + var11));
         if (!this.font.canDisplay(var12)) {
            var9[var11] = 0;
            var10[var11] = 0;
         } else {
            Rectangle2D var13 = this.font.getStringBounds(String.valueOf(var12), this.frc);
            var8[var11] = (float)var13.getWidth();
            var9[var11] = Math.max(1, (int)Math.ceil(var13.getWidth()));
            var10[var11] = Math.max(1, (int)Math.ceil(var13.getHeight()));
            var6 = Math.max(var6, var9[var11]);
            var7 = Math.max(var7, var10[var11]);
         }
      }

      int var36 = this.smooth ? 3 : 0;
      int var37 = (int)Math.ceil(this.font.getSize2D() * 0.32F);
      var6 += var36 * 2;
      var7 += var37;
      int var38 = var2.width = Math.max(1, (var6 + 4) * var4 + 4);
      int var14 = var2.height = Math.max(1, (var7 + 4) * var5 + 4);
      var2.side = var36;
      var2.top = var37;
      int var15 = var6 + 8;
      int var16 = var7 + 8;
      BufferedImage var17 = new BufferedImage(var15, var16, 2);
      int[] var18 = ((DataBufferInt)var17.getRaster().getDataBuffer()).getData();
      byte[] var19 = var2.cover = new byte[var38 * var14];
      Graphics2D var20 = var17.createGraphics();
      var20.setColor(Color.WHITE);
      if (this.noAA) {
         var20.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
         var20.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
         var20.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
      } else {
         var20.setRenderingHint(
            RenderingHints.KEY_FRACTIONALMETRICS, this.smooth ? RenderingHints.VALUE_FRACTIONALMETRICS_OFF : RenderingHints.VALUE_FRACTIONALMETRICS_ON
         );
         var20.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         var20.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
      }

      var20.setFont(this.font);
      FontMetrics var21 = var20.getFontMetrics(this.font);
      int var22 = var21.getAscent();

      for (int var23 = 0; var23 < var3; var23++) {
         char var24 = (char)(var1 + var23);
         int var25 = var23 / var4;
         int var26 = var23 % var4;
         int var27 = var26 * (var6 + 4) + 4;
         int var28 = var25 * (var7 + 4) + 4 + var37 + var22;
         var2.gx[var23] = var27;
         var2.gy[var23] = var28 - var22 - var37;
         if (this.font.canDisplay(this.shown(var24))) {
            Arrays.fill(var18, 0);
            var20.drawString(String.valueOf(this.shown(var24)), 4 + var36, 4 + var37 + var22);

            for (int var29 = 0; var29 < var16; var29++) {
               int var30 = var29 * var15;
               int var31 = (var2.gy[var23] - 4 + var29) * var38 + var27 - 4;

               for (int var32 = 0; var32 < var15; var32++) {
                  int var33 = var18[var30 + var32] >>> 24;
                  if (var33 > (var19[var31 + var32] & 255)) {
                     var19[var31 + var32] = (byte)var33;
                  }
               }
            }
         }
      }

      var20.dispose();
      return var2;
   }

   static {
      loadBaseFonts();
   }

   static final class Art {
      int width;
      int height;
      int side;
      int top;
      final float[] adv = new float[256];
      final int[] cw = new int[256];
      final int[] ch = new int[256];
      final int[] gx = new int[256];
      final int[] gy = new int[256];
      byte[] cover;
   }

   private static final class DrawEntry {
      final float x;
      final float y = 0.0F;
      final float r;
      final float g;
      final float b;
      final FLPVFont.Glyph glyph;

      DrawEntry(float var1, float var2, float var3, float var4, FLPVFont.Glyph var5) {
         this.x = var1;
         this.r = var2;
         this.g = var3;
         this.b = var4;
         this.glyph = var5;
      }
   }

   private record Glyph(int u, int v, int width, int height, FLPVFont.GlyphPage page, int left, int top, float adv) {
   }

   private final class GlyphPage {
      final int from;
      final int to;
      ResourceLocation texture;
      int width;
      int height;
      float invW;
      float invH;
      boolean generated;
      final Map<Character, FLPVFont.Glyph> map = new HashMap<>();

      GlyphPage(int var2, int var3) {
         this.from = var2;
         this.to = var3;
      }

      FLPVFont.Glyph get(char var1) {
         if (!this.generated) {
            this.generate();
         }

         return this.map.get(var1);
      }

      private void generate() {
         if (!this.generated) {
            this.generated = true;
            FLPVFont.Art var1 = FontPages.take(FLPVFont.this, this.from);
            this.width = var1.width;
            this.height = var1.height;
            this.invW = 1.0F / this.width;
            this.invH = 1.0F / this.height;

            for (int var2 = 0; var2 < this.to - this.from; var2++) {
               int var3 = var1.cw[var2];
               int var4 = var1.ch[var2];
               float var5 = FLPVFont.this.smooth ? Math.round(var1.adv[var2]) : var3;
               this.map
                  .put(
                     (char)(this.from + var2),
                     new FLPVFont.Glyph(
                        var1.gx[var2], var1.gy[var2], var3 + var1.side * 2, var4 + var1.top, this, var1.side, var1.top, var3 == 0 && var4 == 0 ? 0.0F : var5
                     )
                  );
            }

            this.texture = new ResourceLocation("flpv", "font/" + FLPVFont.this.fontId + "_" + Math.round(FLPVFont.this.sizePx * 10.0F) + "_" + this.from);

            try {
               Minecraft.getInstance().getTextureManager().register(this.texture, FontPages.texture(var1));
            } catch (Throwable var6) {
            }
         }
      }
   }
}
