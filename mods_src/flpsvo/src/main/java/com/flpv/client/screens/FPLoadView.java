package com.flpv.client.screens;

import java.util.ArrayList;
import java.util.List;

final class FPLoadView {
   static final int SAND = -2307672;
   static final int SAND_HI = -990520;
   static final int INK = -15068147;
   static final int TEXT = -2502722;
   static final int MUTED = -6056318;
   static final int DIM = -9542829;
   static final int STRIP = -871757560;
   static final int LINE = -12963544;
   static final int CELL = -13423838;
   static final int PANEL = -435287030;
   static final int NIGHT = 526350;
   static final float T_LOGO = 120.0F;
   static final float T_TITLE = 58.0F;
   static final float T_ROW = 39.0F;
   static final float T_VALUE = 29.0F;
   static final float T_SMALL = 20.0F;
   static final float[] MARKS = new float[]{0.05F, 0.3F, 0.53F, 0.76F};
   private final FPLoadPen p;
   private float k;
   private float dw;
   private float dh;
   private static final float PANEL_TOP = 300.0F;
   private static final float COLUMN = 336.0F;
   private String tipOf = "";
   private String tipA = "";
   private String tipB = "";
   private float tipRoom;
   private static final String[] LETTERS = new String[1280];

   FPLoadView(FPLoadPen var1) {
      this.p = var1;
   }

   static float unit(int var0, int var1) {
      return Math.max(0.2F, Math.min(var0 / 1920.0F, var1 / 1080.0F));
   }

   private float tipHigh() {
      return Math.max(96.0F, this.high(20.0F) + this.high(29.0F) + 48.0F);
   }

   private float stageHigh(FPLoadView.Model var1) {
      return var1.kind == FPLoadView.Kind.JOIN ? this.high(20.0F) + 26.0F : 0.0F;
   }

   private void size(int var1, int var2) {
      this.k = unit(var1, var2);
      this.dw = var1 / this.k;
      this.dh = var2 / this.k;
   }

   void place(FPLoadView.Model var1, int var2, int var3) {
      this.size(var2, var3);
      if (var1.kind == FPLoadView.Kind.LOST) {
         float var4 = 300.0F + this.panel(var1) + 24.0F;
         this.put(var1.first, 96.0F, var4, 72.0F);
         this.put(var1.second, var1.first.on ? var1.first.x1 + 20.0F : 96.0F, var4, 72.0F);
      } else {
         this.put(
            var1.first,
            96.0F,
            336.0F + this.high(58.0F) + 24.0F + this.high(29.0F) + 18.0F + this.high(20.0F) + (var1.more.isEmpty() ? 0.0F : 14.0F + this.high(20.0F)) + 34.0F,
            64.0F
         );
         this.put(var1.second, var1.first.x1 + 20.0F, var1.first.y0, 64.0F);
      }
   }

   private void put(FPLoadView.Button var1, float var2, float var3, float var4) {
      var1.x0 = var2;
      var1.y0 = var3;
      var1.x1 = var2 + Math.max(240.0F, this.width(var1.label, 29.0F) + 64.0F);
      var1.y1 = var3 + var4;
   }

   FPLoadView.Button at(FPLoadView.Model var1, int var2, int var3, double var4, double var6) {
      this.size(var2, var3);
      float var8 = (float)var4 / this.k;
      float var9 = (float)var6 / this.k;
      return var1.first.over(var8, var9) ? var1.first : (var1.second.over(var8, var9) ? var1.second : null);
   }

   void paint(FPLoadView.Model var1, int var2, int var3, float var4) {
      this.place(var1, var2, var3);
      this.p.begin(null, 0, 1);
      this.side(0.0F, 0.0F, this.dw * 0.24F, this.dh, -871888882, -2146957298);
      this.side(this.dw * 0.24F, 0.0F, this.dw * 0.34F, this.dh, -2146957298, 1040713742);
      this.side(this.dw * 0.34F, 0.0F, this.dw * 0.43F, this.dh, 1040713742, 302516238);
      this.side(this.dw * 0.43F, 0.0F, this.dw * 0.52F, this.dh, 302516238, 526350);
      this.fall(this.dw * 0.6F, 0.0F, this.dw, 170.0F, 1879574542, 526350);
      this.p.end();
      this.logo(var1);
      this.who(var1);
      this.column(var1);
      this.strip(var1, var4 / this.k);
   }

   private void logo(FPLoadView.Model var1) {
      int var2 = Math.max(1, Math.round(12.0F * this.k));
      float var3 = 96.0F * this.k;
      float var4 = 127.0F * this.k;
      this.p.text(var1.logo, var3, var4 + Math.max(1, Math.round(3.0F * this.k)), var2, -1946157056, false);
      this.p.text(var1.logo, var3, var4, var2, -990520, false);
      float var5 = 98.0F;
      float var6 = 4.0F * this.cell(29.0F) / this.k;

      for (int var7 = 0; var7 < var1.under.length(); var7++) {
         String var8 = letter(var1.under.charAt(var7));
         this.text(var8, var5, 229.0F, 29.0F, 200.0F, -2307672, true);
         var5 += this.width(var8, 29.0F) + var6 + this.cell(29.0F) / this.k;
      }
   }

   private void who(FPLoadView.Model var1) {
      float var2 = this.dw - 64.0F;
      if (!var1.name.isEmpty()) {
         this.text(var1.name, var2 - this.width(var1.name, 29.0F), 52.0F, 29.0F, 900.0F, -990520, true);
      }

      if (!var1.who.isEmpty()) {
         this.text(var1.who, var2 - this.width(var1.who, 20.0F), 52.0F + this.high(29.0F) + 13.0F, 20.0F, 900.0F, -3556186, true);
      }
   }

   private void column(FPLoadView.Model var1) {
      float var2 = 96.0F - 26.0F * (1.0F - var1.in);
      if (!(var1.in < 0.04F)) {
         if (var1.kind == FPLoadView.Kind.LOST) {
            this.lost(var1, var2);
         } else {
            float var3 = 336.0F;
            if (var1.percent >= 0) {
               String var4 = Integer.toString(var1.percent);
               this.text(var4, var2, var3, 120.0F, 800.0F, fade(-990520, var1.in), true);
               this.text(
                  "%", var2 + this.width(var4, 120.0F) + 18.0F, var3 + this.high(120.0F) - this.high(58.0F), 58.0F, 200.0F, fade(-2307672, var1.in), true
               );
               var3 += this.high(120.0F) + 30.0F;
               this.text(var1.title, var2, var3, 29.0F, 800.0F, fade(-2307672, var1.in), true);
               var3 += this.high(29.0F) + 18.0F;
            } else {
               this.text(var1.title, var2, var3, 58.0F, 860.0F, fade(-990520, var1.in), true);
               var3 += this.high(58.0F) + 24.0F;
               if (!var1.line.isEmpty()) {
                  this.text(var1.line, var2, var3, 29.0F, 860.0F, fade(-2307672, var1.in), true);
                  var3 += this.high(29.0F) + 18.0F;
               }
            }

            if (!var1.detail.isEmpty()) {
               this.text(var1.detail, var2, var3, 20.0F, 860.0F, fade(-2502722, var1.in), true);
            }

            if (!var1.more.isEmpty()) {
               this.text(var1.more, var2, var3 + this.high(20.0F) + 14.0F, 20.0F, 860.0F, fade(-6056318, var1.in), true);
            }

            this.button(var1.first, var1.in);
            this.button(var1.second, var1.in);
         }
      }
   }

   private float panelWide() {
      return Math.min(980.0F, this.dw - 192.0F);
   }

   private static boolean tight(int var0) {
      return var0 > 5;
   }

   private float row(boolean var1) {
      return var1 ? this.high(20.0F) + 13.0F : this.high(29.0F) + 17.0F;
   }

   private float panel(FPLoadView.Model var1) {
      return 34.0F + this.high(58.0F) + 30.0F + var1.reason.length * this.row(tight(var1.reason.length)) + 16.0F;
   }

   void reason(FPLoadView.Model var1, List<String> var2, int var3, int var4) {
      this.size(var3, var4);
      List<String> var5 = this.rows(var2, 29.0F);
      if (tight(var5.size())) {
         var5 = this.rows(var2, 20.0F);
         int var6 = Math.max(6, (int)((this.dh - this.tipHigh() - 20.0F - 72.0F - 24.0F - 300.0F - 34.0F - this.high(58.0F) - 30.0F - 16.0F) / this.row(true)));
         if (var5.size() > var6) {
            var5 = new ArrayList<>(var5.subList(0, var6));
            var5.set(var6 - 1, var5.get(var6 - 1) + " ..");
         }
      }

      var1.reason = var5.toArray(new String[0]);
   }

   private List<String> rows(List<String> var1, float var2) {
      ArrayList var3 = new ArrayList();
      float var4 = this.panelWide() - 68.0F;

      for (String var6 : var1) {
         String var7 = var6.strip();
         boolean var8 = false;

         for (int var9 = 0; var9 < var7.length() && !var8; var9++) {
            var8 = Character.isLetterOrDigit(var7.charAt(var9));
         }

         if (var8) {
            while (!var7.isEmpty()) {
               int var10 = this.split(var7, var4, var2);
               var3.add(var7.substring(0, var10));
               var7 = var7.substring(var10).strip();
            }
         } else if (!var3.isEmpty() && !((String)var3.get(var3.size() - 1)).isEmpty()) {
            var3.add("");
         }
      }

      while (!var3.isEmpty() && ((String)var3.get(var3.size() - 1)).isEmpty()) {
         var3.remove(var3.size() - 1);
      }

      return var3;
   }

   private void lost(FPLoadView.Model var1, float var2) {
      float var3 = this.panelWide();
      float var4 = 300.0F;
      float var5 = var4 + 34.0F;
      boolean var6 = tight(var1.reason.length);
      float var7 = this.panel(var1);
      this.p.begin(null, 0, 1);
      this.box(var2, var4, var2 + var3, var4 + var7, fade(-12963544, var1.in));
      this.inner(var2, var4, var2 + var3, var4 + var7, fade(-15856630, var1.in));
      this.box(var2, var4, var2 + 3.0F, var4 + var7, fade(-2307672, var1.in));
      this.p.end();
      this.text(var1.title, var2 + 34.0F, var5, 58.0F, var3 - 68.0F, fade(-990520, var1.in), true);
      var5 += this.high(58.0F) + 30.0F;

      for (String var11 : var1.reason) {
         this.text(var11, var2 + 34.0F, var5, var6 ? 20.0F : 29.0F, var3 - 60.0F, fade(-2502722, var1.in), true);
         var5 += this.row(var6);
      }

      this.button(var1.first, var1.in);
      this.button(var1.second, var1.in);
   }

   private void button(FPLoadView.Button var1, float var2) {
      if (var1.on) {
         this.p.begin(null, 0, 1);
         if (var1.main) {
            this.box(var1.x0, var1.y0, var1.x1, var1.y1, fade(-990520, var2));
            this.inner(var1.x0, var1.y0, var1.x1, var1.y1, fade(mix(-2307672, -990520, var1.hover), var2));
         } else {
            this.box(var1.x0, var1.y0, var1.x1, var1.y1, fade(mix(-10858946, -2307672, var1.hover), var2));
            this.inner(var1.x0, var1.y0, var1.x1, var1.y1, fade(mix(-15462130, -14541803, var1.hover), var2));
         }

         this.p.end();
         this.text(
            var1.label,
            var1.x0 + 26.0F + 5.0F * var1.hover,
            var1.y0 + (var1.y1 - var1.y0 - this.high(29.0F)) / 2.0F,
            29.0F,
            var1.x1 - var1.x0 - 40.0F,
            fade(var1.main ? -15068147 : mix(-2502722, -1, var1.hover), var2),
            !var1.main
         );
      }
   }

   private void strip(FPLoadView.Model var1, float var2) {
      float var3 = this.tipHigh();
      float var4 = this.dh - var3 - this.stageHigh(var1);
      float var5 = Math.max(0.0F, Math.min(this.dw, var2));
      this.p.begin(null, 0, 1);
      this.box(0.0F, var4, this.dw, this.dh + 1.0F, -871757560);
      this.box(0.0F, var4, this.dw, var4 + 1.0F, -12963544);
      if (var1.kind != FPLoadView.Kind.LOST) {
         this.box(0.0F, var4 - 1.0F, var5, var4 + 2.0F, -2307672);
         if (var2 > 0.0F && var2 < this.dw) {
            this.box(var5 - 3.0F, var4 - 7.0F, var5, var4 + 8.0F, -990520);
         }
      }

      this.p.end();
      if (var1.kind == FPLoadView.Kind.JOIN) {
         for (int var6 = 0; var6 < var1.stages.length && var6 < MARKS.length; var6++) {
            float var7 = var6 == 0 ? 96.0F : MARKS[var6] * this.dw;
            boolean var8 = var6 < var1.stage;
            boolean var9 = var6 == var1.stage;
            this.p.begin(null, 0, 1);
            this.box(var7, var4 - 5.0F, var7 + 11.0F, var4 + 6.0F, !var8 && !var9 ? -10858946 : -990520);
            this.inner(var7, var4 - 5.0F, var7 + 11.0F, var4 + 6.0F, var8 ? -2307672 : -15462130);
            this.p.end();
            this.text(var1.stages[var6], var7, var4 + 18.0F, 20.0F, this.dw * 0.22F, var9 ? -990520 : (var8 ? -4217476 : -9542829), true);
         }

         var4 += this.stageHigh(var1);
      }

      float var16 = var4 + (var3 - this.high(20.0F) - 14.0F - this.high(29.0F)) / 2.0F;
      float var17 = var16 + this.high(20.0F) + 14.0F;
      float var18 = this.dw - 40.0F;
      if (!var1.build.isEmpty()) {
         float var21 = Math.max(this.width("СБОРКА", 20.0F), this.width(var1.build, 20.0F));
         var18 -= var21;
         this.text("СБОРКА", var18, var16, 20.0F, 400.0F, -9542829, true);
         this.text(var1.build, var18, var17 + (this.high(29.0F) - this.high(20.0F)) / 2.0F, 20.0F, 400.0F, -7701143, true);
         var18 -= 34.0F;
      }

      if (!var1.day.isEmpty() && this.dw > 1500.0F) {
         float var22 = Math.max(this.width("ДЕНЬ ВАЙПА", 20.0F), this.width(var1.day, 29.0F));
         this.p.begin(null, 0, 1);
         this.box(var18, this.dh - var3 + 1.0F, var18 + 1.0F, this.dh, -13423838);
         this.p.end();
         var18 -= 34.0F + var22;
         this.text("ДЕНЬ ВАЙПА", var18, var16, 20.0F, 400.0F, -6056318, true);
         this.text(var1.day, var18, var17, 29.0F, 400.0F, -990520, true);
         var18 -= 34.0F;
      }

      this.p.begin(null, 0, 1);
      this.box(var18, this.dh - var3 + 1.0F, var18 + 1.0F, this.dh, -13423838);
      this.p.end();
      float var23 = var18 - 30.0F - 96.0F;
      if (!var1.tip.isEmpty() && !(var23 < 200.0F)) {
         int var10 = fade(-990520, var1.tipIn);
         if (this.width(var1.tip, 29.0F) <= var23) {
            this.text("СОВЕТ", 96.0F, var16, 20.0F, 300.0F, -6056318, true);
            this.text(var1.tip, 96.0F, var17, 29.0F, var23, var10, true);
         } else {
            if (!this.tipOf.equals(var1.tip) || this.tipRoom != var23) {
               this.tipOf = var1.tip;
               this.tipRoom = var23;
               int var11 = this.split(var1.tip, var23, 20.0F);
               this.tipA = var1.tip.substring(0, var11);
               this.tipB = var1.tip.substring(var11).strip();
            }

            float var24 = 10.0F;
            float var12 = this.tipB.isEmpty() ? 1.0F : 2.0F;
            float var13 = var12 * this.high(20.0F) + (var12 - 1.0F) * var24;
            boolean var14 = var13 + this.high(20.0F) + var24 <= var3 - 14.0F;
            if (var14) {
               var13 += this.high(20.0F) + var24;
            }

            float var15 = var4 + (var3 - var13) / 2.0F;
            if (var14) {
               this.text("СОВЕТ", 96.0F, var15, 20.0F, 300.0F, -6056318, true);
               var15 += this.high(20.0F) + var24;
            }

            this.text(this.tipA, 96.0F, var15, 20.0F, var23, var10, true);
            if (!this.tipB.isEmpty()) {
               this.text(this.tipB, 96.0F, var15 + this.high(20.0F) + var24, 20.0F, var23, var10, true);
            }
         }
      }
   }

   private int split(String var1, float var2, float var3) {
      if (this.width(var1, var3) <= var2) {
         return var1.length();
      } else {
         int var4 = 0;

         for (int var5 = var1.indexOf(32); var5 > 0 && !(this.width(var1.substring(0, var5), var3) > var2); var5 = var1.indexOf(32, var5 + 1)) {
            var4 = var5;
         }

         if (var4 > 0) {
            return var4;
         } else {
            int var6 = var1.length();

            while (var6 > 1 && this.width(var1.substring(0, var6), var3) > var2) {
               var6--;
            }

            return var6;
         }
      }
   }

   private static String letter(char var0) {
      if (var0 >= LETTERS.length) {
         return String.valueOf(var0);
      } else {
         String var1 = LETTERS[var0];
         return var1 != null ? var1 : (LETTERS[var0] = String.valueOf(var0));
      }
   }

   int cell(float var1) {
      return Math.max(this.k >= 0.42F ? 2 : 1, Math.round(var1 * this.k / 10.0F));
   }

   float high(float var1) {
      return 7.0F * this.cell(var1) / this.k;
   }

   float width(String var1, float var2) {
      return this.p.width(var1, this.cell(var2)) / this.k;
   }

   private void text(String var1, float var2, float var3, float var4, float var5, int var6, boolean var7) {
      if (var6 >>> 24 >= 26 && var1 != null && !var1.isEmpty()) {
         int var8 = this.cell(var4);
         if (this.p.width(var1, var8) > var5 * this.k) {
            int var9 = var1.length();

            while (var9 > 1 && this.p.width(var1.substring(0, var9).stripTrailing() + "..", var8) > var5 * this.k) {
               var9--;
            }

            var1 = var1.substring(0, var9).stripTrailing() + "..";
         }

         this.p.text(var1, var2 * this.k, var3 * this.k, var8, var6, var7);
      }
   }

   private void box(float var1, float var2, float var3, float var4, int var5) {
      if (var5 >>> 24 != 0) {
         int var6 = Math.round(var1 * this.k);
         int var7 = Math.round(var2 * this.k);
         this.flat(var6, var7, Math.max(var6 + 1, Math.round(var3 * this.k)), Math.max(var7 + 1, Math.round(var4 * this.k)), var5, var5, var5, var5);
      }
   }

   private void inner(float var1, float var2, float var3, float var4, int var5) {
      this.flat(
         Math.round(var1 * this.k) + 1, Math.round(var2 * this.k) + 1, Math.round(var3 * this.k) - 1, Math.round(var4 * this.k) - 1, var5, var5, var5, var5
      );
   }

   private void side(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.flat(var1 * this.k, var2 * this.k, var3 * this.k, var4 * this.k, var5, var6, var6, var5);
   }

   private void fall(float var1, float var2, float var3, float var4, int var5, int var6) {
      this.flat(var1 * this.k, var2 * this.k, var3 * this.k, var4 * this.k, var6, var5, var6, var6);
   }

   private void flat(float var1, float var2, float var3, float var4, int var5, int var6, int var7, int var8) {
      if (var3 > var1 && var4 > var2) {
         this.p.quad(var1, var2, var3, var4, 0.0F, 0.0F, 0.0F, 0.0F, var5, var6, var7, var8);
      }
   }

   static int fade(int var0, float var1) {
      return Math.round((var0 >>> 24) * Math.max(0.0F, Math.min(1.0F, var1))) << 24 | var0 & 16777215;
   }

   static int mix(int var0, int var1, float var2) {
      int var3 = 0;

      for (byte var4 = 0; var4 < 32; var4 += 8) {
         int var5 = var0 >>> var4 & 0xFF;
         int var6 = var1 >>> var4 & 0xFF;
         var3 |= Math.round(var5 + (var6 - var5) * Math.max(0.0F, Math.min(1.0F, var2))) << var4;
      }

      return var3;
   }

   static final class Button {
      String label = "";
      boolean main;
      boolean on;
      float x0;
      float y0;
      float x1;
      float y1;
      float hover;

      boolean over(float var1, float var2) {
         return this.on && var1 >= this.x0 && var1 < this.x1 && var2 >= this.y0 && var2 < this.y1;
      }
   }

   static enum Kind {
      START,
      JOIN,
      NOTE,
      LOST;
   }

   static final class Model {
      FPLoadView.Kind kind = FPLoadView.Kind.START;
      String logo = "FRONTPOLE";
      String under = "ЗИМНИЙ РУБЕЖ";
      int percent = -1;
      String title = "";
      String line = "";
      String detail = "";
      String more = "";
      int stage = -1;
      String[] stages = new String[0];
      String name = "";
      String who = "";
      String day = "";
      String build = "";
      String tip = "";
      float tipIn = 1.0F;
      float in = 1.0F;
      String[] reason = new String[0];
      final FPLoadView.Button first = new FPLoadView.Button();
      final FPLoadView.Button second = new FPLoadView.Button();
   }
}
