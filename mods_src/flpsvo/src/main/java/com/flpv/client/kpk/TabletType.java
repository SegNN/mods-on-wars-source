package com.flpv.client.kpk;

import com.flpv.client.ui.UiFont;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

final class TabletType {
   static final int BOLD = 0;
   static final int PLAIN = 1;
   static final int PIXEL = 2;
   private static final int PAD = 2;
   private static final int SIGN_CELL = 32;
   private static final FontRenderContext SMOOTH = new FontRenderContext(null, true, true);
   private static Font plain;
   private static Font ten;
   private static BufferedImage signs;
   private final TabletType.Sheet sheet;
   private final Map<String, TabletType.Ink> inks = new HashMap<>();
   private int side;
   private int x;
   private int y;
   private int row;
   private boolean full;

   TabletType(TabletType.Sheet var1) {
      this.sheet = var1;
   }

   void clear(int var1) {
      this.side = var1;
      this.inks.clear();
      this.x = this.y = this.row = 0;
      this.full = false;
      this.sheet.size(this.side);
   }

   int side() {
      return this.side;
   }

   boolean full() {
      return this.full;
   }

   private static Font ten() {
      if (ten != null) {
         return ten;
      } else {
         try {
            Font var1;
            try (InputStream var0 = TabletType.class.getResourceAsStream("/assets/kpk/font/minecraft_ten_two.ttf")) {
               var1 = ten = Font.createFont(0, var0);
            }

            return var1;
         } catch (Exception var5) {
            return ten = new Font("Dialog", 1, 1);
         }
      }
   }

   private static boolean strict(int var0) {
      return var0 != 2 && UiFont.vector();
   }

   private static Font font(int var0, float var1) {
      if (!strict(var0)) {
         return ten().deriveFont(var0 == 2 ? var1 : var1 * 1.059F);
      } else if (var0 == 0) {
         return UiFont.base().deriveFont(var1);
      } else {
         if (plain == null) {
            plain = new Font("Bahnschrift", 0, 1);
         }

         return plain.deriveFont(var1);
      }
   }

   static float cap(int var0, float var1) {
      return var1 * (var0 == 2 ? 0.7F : 0.7412F);
   }

   static float size(float var0) {
      return Math.max(7.0F, Math.round(var0 * 2.0F) / 2.0F);
   }

   static float pixelSize(float var0) {
      return 10.0F * Math.max(1, Math.round(var0 / 10.0F));
   }

   static String clean(String var0, int var1) {
      if (var0 != null && !var0.isEmpty()) {
         Font var2 = font(var1, 12.0F);
         StringBuilder var3 = null;

         for (int var4 = 0; var4 < var0.length(); var4++) {
            char var5 = var0.charAt(var4);
            boolean var6 = var5 >= ' ' && !Character.isSurrogate(var5) && var2.canDisplay(var5);
            if (var6) {
               if (var3 != null) {
                  var3.append(var5);
               }
            } else {
               if (var3 == null) {
                  var3 = new StringBuilder(var0.length()).append(var0, 0, var4);
               }

               char var7 = UiFont.instead(var5);
               if (var5 < ' ') {
                  var3.append(' ');
               } else if (var7 != 0 && var2.canDisplay(var7)) {
                  var3.append(var7);
               }
            }
         }

         return (var3 == null ? var0 : var3.toString()).strip();
      } else {
         return "";
      }
   }

   static float width(String var0, int var1, float var2) {
      return var0.isEmpty() ? 0.0F : (float)font(var1, var2).createGlyphVector(SMOOTH, var0).getLogicalBounds().getWidth();
   }

   static String fit(String var0, int var1, float var2, float var3) {
      if (!var0.isEmpty() && !(width(var0, var1, var2) <= var3)) {
         int var4 = 0;
         int var5 = var0.length();

         while (var4 < var5) {
            int var6 = (var4 + var5 + 1) / 2;
            if (width(var0.substring(0, var6).stripTrailing() + "…", var1, var2) <= var3) {
               var4 = var6;
            } else {
               var5 = var6 - 1;
            }
         }

         return var4 == 0 ? "" : var0.substring(0, var4).stripTrailing() + "…";
      } else {
         return var0;
      }
   }

   TabletType.Ink ink(String var1, int var2, float var3) {
      if (var1.isEmpty()) {
         return null;
      } else {
         String var4 = var2 + ":" + var3 + ":" + var1;
         TabletType.Ink var5 = this.inks.get(var4);
         if (var5 != null) {
            return var5;
         } else {
            GlyphVector var6 = font(var2, var3).createGlyphVector(SMOOTH, var1);
            Rectangle var7 = var6.getPixelBounds(SMOOTH, 0.0F, 0.0F);
            int var8 = var7.width + 4;
            int var9 = var7.height + 4;
            if (var7.width > 0 && var7.height > 0 && this.room(var8, var9)) {
               BufferedImage var10 = new BufferedImage(var8, var9, 2);
               Graphics2D var11 = var10.createGraphics();
               boolean var12 = var2 == 2 && var3 % 10.0F == 0.0F;
               var11.setRenderingHint(
                  RenderingHints.KEY_TEXT_ANTIALIASING, var12 ? RenderingHints.VALUE_TEXT_ANTIALIAS_OFF : RenderingHints.VALUE_TEXT_ANTIALIAS_ON
               );
               var11.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
               var11.setColor(Color.WHITE);
               var11.drawGlyphVector(var6, 2 - var7.x, 2 - var7.y);
               var11.dispose();
               var5 = this.place(var10.getRGB(0, 0, var8, var9, null, 0, var8), var8, var9, (float)var6.getLogicalBounds().getWidth(), var7.x - 2, var7.y - 2);
               this.inks.put(var4, var5);
               return var5;
            } else {
               return null;
            }
         }
      }
   }

   TabletType.Ink sign(int var1, float var2) {
      String var3 = "#" + var1 + ":" + var2;
      TabletType.Ink var4 = this.inks.get(var3);
      if (var4 != null) {
         return var4;
      } else {
         BufferedImage var5 = signs();
         if (var5 == null) {
            return null;
         } else {
            int var6 = var1 % 8 * 32;
            int var7 = var1 / 8 * 32;
            int var8 = 0;
            int var9 = 0;
            if (var7 + 32 > var5.getHeight()) {
               return null;
            } else {
               for (int var10 = 0; var10 < 32; var10++) {
                  for (int var11 = 0; var11 < 32; var11++) {
                     if (var5.getRGB(var6 + var11, var7 + var10) >>> 24 >= 128) {
                        var8 = Math.max(var8, var11 + 1);
                        var9 = Math.max(var9, var10 + 1);
                     }
                  }
               }

               if (var8 == 0) {
                  return null;
               } else {
                  float var27 = var2 / Math.max(var8, var9);
                  float var28 = Math.max(1, Math.round(var27));
                  if (Math.abs(var28 / var27 - 1.0F) <= 0.16F) {
                     var27 = var28;
                  }

                  int var12 = (int)Math.ceil(var8 * var27) + 2;
                  int var13 = (int)Math.ceil(var9 * var27) + 2;
                  if (!this.room(var12, var13)) {
                     return null;
                  } else {
                     int[] var14 = new int[var12 * var13];

                     for (int var15 = 0; var15 < var13; var15++) {
                        for (int var16 = 0; var16 < var12; var16++) {
                           float var17 = 0.0F;
                           float var18 = (var16 - 1) / var27;
                           float var19 = var16 / var27;
                           float var20 = (var15 - 1) / var27;
                           float var21 = var15 / var27;

                           for (int var22 = Math.max(0, (int)var20); var22 < Math.min((float)var9, var21); var22++) {
                              for (int var23 = Math.max(0, (int)var18); var23 < Math.min((float)var8, var19); var23++) {
                                 if (var5.getRGB(var6 + var23, var7 + var22) >>> 24 >= 128) {
                                    float var24 = Math.min(var19, (float)(var23 + 1)) - Math.max(var18, (float)var23);
                                    float var25 = Math.min(var21, (float)(var22 + 1)) - Math.max(var20, (float)var22);
                                    if (var24 > 0.0F && var25 > 0.0F) {
                                       var17 += var24 * var25;
                                    }
                                 }
                              }
                           }

                           var14[var15 * var12 + var16] = Math.min(255, Math.round(255.0F * var17 * var27 * var27)) << 24 | 16777215;
                        }
                     }

                     var4 = this.place(var14, var12, var13, var12, 0, 0);
                     this.inks.put(var3, var4);
                     return var4;
                  }
               }
            }
         }
      }
   }

   private static BufferedImage signs() {
      if (signs != null) {
         return signs;
      } else {
         try {
            BufferedImage var1;
            try (InputStream var0 = TabletType.class.getResourceAsStream("/assets/kpk/textures/menu/home_icons.png")) {
               var1 = signs = ImageIO.read(var0);
            }

            return var1;
         } catch (Exception var5) {
            return null;
         }
      }
   }

   private boolean room(int var1, int var2) {
      if (this.x + var1 > this.side) {
         this.x = 0;
         this.y = this.y + this.row;
         this.row = 0;
      }

      if (var1 <= this.side && this.y + var2 <= this.side) {
         return true;
      } else {
         this.full = true;
         return false;
      }
   }

   private TabletType.Ink place(int[] var1, int var2, int var3, float var4, int var5, int var6) {
      TabletType.Ink var7 = new TabletType.Ink(this.x, this.y, var2, var3, var4, var5, var6);

      for (int var8 = 0; var8 < var1.length; var8++) {
         var1[var8] = var1[var8] & 0xFF000000 | 16777215;
      }

      this.sheet.put(this.x, this.y, var2, var3, var1);
      this.x += var2;
      this.row = Math.max(this.row, var3);
      return var7;
   }

   record Ink(int x, int y, int w, int h, float advance, int left, int top) {
   }

   interface Sheet {
      void size(int var1);

      void put(int var1, int var2, int var3, int var4, int[] var5);
   }
}
