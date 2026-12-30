package com.flpv.client.ui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;

public final class FLPVCanvasInput {
   private static final int DEFAULT_BG = -15987959;
   private static final int DEFAULT_BORDER = -13620959;
   public int bg = -15987959;
   public int border = -13620959;
   private static final int TEXT = -856342;
   private static final int PLACEHOLDER = -12042702;
   private final int maxLen;
   private final boolean multiline;
   private String text = "";
   private int cursor = 0;
   public boolean focused = false;
   public boolean digitsOnly = false;
   private int firstRow = 0;
   private float lx;
   private float ly;
   private float lw;
   private float lh;
   private float lSize = 4.8F;
   private float lPad = 4.0F;
   public float inset = 0.0F;
   public boolean playerFont = false;
   private FLPVPixelCanvas lc;
   private List<int[]> rows = new ArrayList<>();
   private String cacheText = null;
   private float cacheW = -1.0F;
   private float cacheSize = -1.0F;
   private float cacheK = -1.0F;
   private boolean cacheFont;

   public FLPVCanvasInput(int var1, boolean var2) {
      this.maxLen = var1;
      this.multiline = var2;
   }

   public String getText() {
      return this.text;
   }

   public void setText(String var1) {
      this.text = var1 == null ? "" : var1;
      if (this.text.length() > this.maxLen) {
         this.text = this.text.substring(0, this.maxLen);
      }

      this.cursor = this.text.length();
      this.firstRow = 0;
   }

   public boolean isEmpty() {
      return this.text.isEmpty();
   }

   public int length() {
      return this.text.length();
   }

   public static float lineHeight(float var0) {
      return var0 * 1.9F;
   }

   public void draw(FLPVPixelCanvas var1, float var2, float var3, float var4, float var5, String var6, int var7, float var8) {
      this.lc = var1;
      this.lx = var2;
      this.ly = var3;
      this.lw = var4;
      this.lh = var5;
      this.lSize = var8;
      var1.bevelRect(var2, var3, var4, var5, this.focused ? var7 : this.border);
      var1.bevelRect(var2 + 1.0F, var3 + 1.0F, var4 - 2.0F, var5 - 2.0F, this.bg);
      boolean var9 = this.focused && System.currentTimeMillis() / 500L % 2L == 0L;
      boolean var10 = var1.playerFont;
      var1.playerFont = this.playerFont;

      try {
         if (this.multiline) {
            this.drawMulti(var1, var2, var3, var4, var5, var6, var8, var9);
         } else {
            this.drawSingle(var1, var2, var3, var4, var5, var6, var8, var9);
         }
      } finally {
         var1.playerFont = var10;
      }
   }

   private void drawSingle(FLPVPixelCanvas var1, float var2, float var3, float var4, float var5, String var6, float var7, boolean var8) {
      float var9 = var4 - this.lPad * 2.0F - this.inset;
      float var10 = var2 + this.lPad + this.inset;
      if (this.text.isEmpty()) {
         var1.text(var6, var10 + (this.focused ? 1.5F : 0.0F), var3, var5, var7, -12042702);
         if (var8) {
            var1.rect(var10, var3 + 2.5F, 0.8F, var5 - 5.0F, -856342);
         }
      } else {
         int var11 = this.singleViewStart(var1, var9, var7);
         int var12 = this.text.length();

         while (var12 > var11 + 1 && var1.textWidth(this.text.substring(var11, var12), var7) > var9) {
            var12--;
         }

         var1.text(this.text.substring(var11, var12), var10, var3, var5, var7, -856342);
         if (var8 && this.cursor >= var11 && this.cursor <= var12) {
            float var13 = var10 + var1.textWidth(this.text.substring(var11, this.cursor), var7);
            var1.rect(var13, var3 + 2.5F, 0.8F, var5 - 5.0F, -856342);
         }
      }
   }

   private int singleViewStart(FLPVPixelCanvas var1, float var2, float var3) {
      int var4 = 0;

      while (var4 < this.cursor && var1.textWidth(this.text.substring(var4, this.cursor), var3) > var2 - 1.5F) {
         var4++;
      }

      return var4;
   }

   private void relayout(FLPVPixelCanvas var1, float var2, float var3) {
      if (!this.text.equals(this.cacheText) || var2 != this.cacheW || var3 != this.cacheSize || var1.k != this.cacheK || this.cacheFont != var1.playerFont) {
         this.cacheFont = var1.playerFont;
         this.cacheText = this.text;
         this.cacheW = var2;
         this.cacheSize = var3;
         this.cacheK = var1.k;
         this.rows = new ArrayList<>();
         FLPVFont var4 = var1.font(var3);
         int var5 = this.text.length();
         int var6 = 0;

         while (true) {
            int var7 = this.text.indexOf(10, var6);
            int var8 = var7 < 0 ? var5 : var7;
            if (var6 >= var8) {
               this.rows.add(new int[]{var6, var6});
            } else {
               int var9 = var6;

               while (var9 < var8) {
                  float var10 = 0.0F;
                  int var11 = var9;

                  int var12;
                  for (var12 = -1; var11 < var8; var11++) {
                     float var13 = var4.getWidth(String.valueOf(this.text.charAt(var11))) / var1.k;
                     if (var10 + var13 > var2 && var11 > var9) {
                        break;
                     }

                     var10 += var13;
                     if (this.text.charAt(var11) == ' ') {
                        var12 = var11;
                     }
                  }

                  if (var11 < var8 && var12 > var9) {
                     var11 = var12 + 1;
                  }

                  this.rows.add(new int[]{var9, var11});
                  var9 = var11;
               }
            }

            if (var7 < 0) {
               if (this.rows.isEmpty()) {
                  this.rows.add(new int[]{0, 0});
               }

               return;
            }

            var6 = var7 + 1;
         }
      }
   }

   private int rowOfCursor() {
      for (int var1 = 0; var1 < this.rows.size(); var1++) {
         int[] var2 = this.rows.get(var1);
         boolean var3 = var1 == this.rows.size() - 1;
         if (this.cursor >= var2[0]
            && (this.cursor < var2[1] || var3 || this.cursor == var2[1] && this.text.length() > this.cursor && this.text.charAt(this.cursor) == '\n')) {
            return var1;
         }
      }

      return this.rows.size() - 1;
   }

   private void drawMulti(FLPVPixelCanvas var1, float var2, float var3, float var4, float var5, String var6, float var7, boolean var8) {
      float var9 = this.lPad;
      float var10 = lineHeight(var7);
      float var11 = var4 - var9 * 2.0F;
      this.relayout(var1, var11, var7);
      int var12 = Math.max(1, (int)((var5 - var9 * 2.0F + 0.01F) / var10));
      int var13 = this.rowOfCursor();
      if (var13 < this.firstRow) {
         this.firstRow = var13;
      }

      if (var13 >= this.firstRow + var12) {
         this.firstRow = var13 - var12 + 1;
      }

      this.firstRow = Math.max(0, Math.min(this.firstRow, Math.max(0, this.rows.size() - var12)));
      if (this.text.isEmpty()) {
         var1.text(var6, var2 + var9, var3 + var9, var10, var7, -12042702);
         if (var8) {
            var1.rect(var2 + var9, var3 + var9 + 1.2F, 0.8F, var10 - 2.4F, -856342);
         }
      } else {
         for (int var14 = this.firstRow; var14 < Math.min(this.rows.size(), this.firstRow + var12); var14++) {
            int[] var15 = this.rows.get(var14);
            String var16 = this.text.substring(var15[0], var15[1]);
            if (var16.endsWith("\n")) {
               var16 = var16.substring(0, var16.length() - 1);
            }

            float var17 = var3 + var9 + (var14 - this.firstRow) * var10;
            var1.text(var16, var2 + var9, var17, var10, var7, -856342);
            if (var8 && var14 == var13) {
               int var18 = Math.max(var15[0], Math.min(this.cursor, var15[1]));
               float var19 = var2 + var9 + var1.textWidth(this.text.substring(var15[0], var18), var7);
               var1.rect(var19, var17 + 1.2F, 0.8F, var10 - 2.4F, -856342);
            }
         }

         if (this.rows.size() > var12) {
            float var20 = Math.max(6.0F, (var5 - 4.0F) * var12 / this.rows.size());
            float var21 = var3 + 2.0F + (var5 - 4.0F - var20) * ((float)this.firstRow / Math.max(1, this.rows.size() - var12));
            var1.rect(var2 + var4 - 3.0F, var21, 1.0F, var20, this.border);
         }
      }
   }

   public boolean mouseClicked(FLPVPixelCanvas var1, double var2, double var4) {
      boolean var6 = var1.hit(var2, var4, this.lx, this.ly, this.lw, this.lh);
      this.focused = var6;
      if (!var6) {
         return false;
      } else {
         boolean var7 = var1.playerFont;
         var1.playerFont = this.playerFont;

         try {
            this.placeCursor(var1, var2, var4);
         } finally {
            var1.playerFont = var7;
         }

         return true;
      }
   }

   private void placeCursor(FLPVPixelCanvas var1, double var2, double var4) {
      double var6 = var1.toDesignX(var2) - this.lx - this.lPad - this.inset;
      double var8 = var1.toDesignY(var4) - this.ly - this.lPad;
      if (this.multiline) {
         if (this.rows.isEmpty()) {
            this.cursor = this.text.length();
            return;
         }

         float var10 = lineHeight(this.lSize);
         int var11 = Math.max(0, Math.min(this.rows.size() - 1, this.firstRow + (int)Math.floor(var8 / var10)));
         int[] var12 = this.rows.get(var11);
         this.cursor = this.indexAt(var1, var12[0], var12[1], var6);
      } else {
         int var13 = this.singleViewStart(var1, this.lw - this.lPad * 2.0F - this.inset, this.lSize);
         this.cursor = this.indexAt(var1, var13, this.text.length(), var6);
      }
   }

   private int indexAt(FLPVPixelCanvas var1, int var2, int var3, double var4) {
      FLPVFont var6 = var1.font(this.lSize);
      float var7 = 0.0F;
      int var8 = var3;
      if (var3 > var2 && var3 <= this.text.length() && var3 > 0 && this.text.charAt(var3 - 1) == '\n') {
         var8 = var3 - 1;
      }

      for (int var9 = var2; var9 < var8; var9++) {
         float var10 = var6.getWidth(String.valueOf(this.text.charAt(var9))) / var1.k;
         if (var4 < var7 + var10 / 2.0F) {
            return var9;
         }

         var7 += var10;
      }

      return var8;
   }

   public void mouseScrolled(double var1) {
      if (this.multiline) {
         this.firstRow = Math.max(0, this.firstRow - (int)Math.signum(var1));
      }
   }

   public boolean charTyped(char var1) {
      if (this.focused && var1 >= ' ' && var1 != 127 && !Character.isISOControl(var1)) {
         if (!this.digitsOnly || var1 >= '0' && var1 <= '9') {
            this.insert(String.valueOf(var1));
            return true;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   private void insert(String var1) {
      if (!var1.isEmpty()) {
         int var2 = this.maxLen - this.text.length();
         if (var2 > 0) {
            if (var1.length() > var2) {
               var1 = var1.substring(0, var2);
            }

            this.text = this.text.substring(0, this.cursor) + var1 + this.text.substring(this.cursor);
            this.cursor = this.cursor + var1.length();
         }
      }
   }

   public boolean keyPressed(int var1, int var2) {
      if (!this.focused) {
         return false;
      } else {
         boolean var3 = (var2 & 2) != 0;
         switch (var1) {
            case 86:
               if (!var3) {
                  return false;
               } else {
                  String var13 = Minecraft.getInstance().keyboardHandler.getClipboard();
                  if (var13 == null) {
                     return true;
                  }

                  StringBuilder var15 = new StringBuilder();
                  int var16 = 0;

                  for (; var16 < var13.length(); var16++) {
                     char var17 = var13.charAt(var16);
                     if (this.digitsOnly) {
                        if (var17 >= '0' && var17 <= '9') {
                           var15.append(var17);
                        }
                     } else if (var17 != '\n' && var17 != '\r') {
                        if (var17 >= ' ' && var17 != 127) {
                           var15.append(var17);
                        }
                     } else if (this.multiline && var17 == '\n') {
                        var15.append('\n');
                     } else if (!this.multiline) {
                        var15.append(' ');
                     }
                  }

                  this.insert(var15.toString());
                  return true;
               }
            case 257:
            case 335:
               if (!this.multiline) {
                  return false;
               }

               this.insert("\n");
               return true;
            case 259:
               if (this.cursor > 0) {
                  this.text = this.text.substring(0, this.cursor - 1) + this.text.substring(this.cursor);
                  this.cursor--;
               }

               return true;
            case 261:
               if (this.cursor < this.text.length()) {
                  this.text = this.text.substring(0, this.cursor) + this.text.substring(this.cursor + 1);
               }

               return true;
            case 262:
               this.cursor = Math.min(this.text.length(), this.cursor + 1);
               return true;
            case 263:
               this.cursor = Math.max(0, this.cursor - 1);
               return true;
            case 264:
            case 265:
               if (this.multiline && !this.rows.isEmpty() && this.lc != null) {
                  int var12 = this.rowOfCursor();
                  int var14 = var1 == 265 ? var12 - 1 : var12 + 1;
                  if (var14 >= 0 && var14 < this.rows.size()) {
                     boolean var6 = this.lc.playerFont;
                     this.lc.playerFont = this.playerFont;

                     try {
                        float var7 = this.lc
                           .textWidth(
                              this.text.substring(this.rows.get(var12)[0], Math.max(this.rows.get(var12)[0], Math.min(this.cursor, this.rows.get(var12)[1]))),
                              this.lSize
                           );
                        int[] var8 = this.rows.get(var14);
                        this.cursor = this.indexAt(this.lc, var8[0], var8[1], var7);
                     } finally {
                        this.lc.playerFont = var6;
                     }

                     return true;
                  }

                  return true;
               }

               return false;
            case 268:
               this.cursor = this.multiline && !this.rows.isEmpty() ? this.rows.get(this.rowOfCursor())[0] : 0;
               return true;
            case 269:
               if (this.multiline && !this.rows.isEmpty()) {
                  int[] var4 = this.rows.get(this.rowOfCursor());
                  int var5 = var4[1];
                  if (var5 > var4[0] && var5 <= this.text.length() && this.text.charAt(var5 - 1) == '\n') {
                     var5--;
                  }

                  this.cursor = var5;
               } else {
                  this.cursor = this.text.length();
               }

               return true;
            default:
               return false;
         }
      }
   }

   public static void label(FLPVPixelCanvas var0, String var1, float var2, float var3, float var4, float var5, FLPVPixelCanvas.Align var6, float var7, int var8) {
      var0.text(var1, var2, var3, var4, var5, var6, var7, var8);
   }
}
