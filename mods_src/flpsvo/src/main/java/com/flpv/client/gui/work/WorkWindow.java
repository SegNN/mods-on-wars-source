package com.flpv.client.gui.work;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.ui.UiFont;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;

public abstract class WorkWindow extends AppWindow {
   protected static final int P1 = -15001837;
   protected static final int P2 = -15462128;
   protected static final int CARD = -14475752;
   protected static final int CARD_HI = -13949666;
   protected static final int PICK = -13424358;
   protected static final int LINE = -12963544;
   protected static final int LINE_HI = -10793409;
   protected static final int TEXT = -923173;
   protected static final int TEXT2 = -5003631;
   protected static final int TEXT3 = -8161174;
   protected static final int GOLD = -998837;
   protected static final int OK = -7552913;
   protected static final int BAD = -2070182;
   protected static final int HEAD = -15791094;
   protected static final int TRACK = -13752545;
   protected static final int WHITE = -1;
   protected static final int MAIN = 0;
   protected static final int QUIET = 1;
   protected static final int DANGER = 2;
   protected static final int OFF = 3;
   protected static final float HEAD_H = 62.0F;
   protected static final float PAD = 22.0F;
   private final Runnable gone;
   private float shown;
   private boolean leaving;
   protected float x0;
   protected float y0;
   protected float x1;
   protected float y1;

   protected WorkWindow(Runnable var1) {
      super(var1);
      this.gone = var1;
      this.showAtOnce();
   }

   protected abstract float wantW();

   protected abstract float wantH();

   protected abstract String title();

   protected abstract String subtitle();

   protected int veil() {
      return -1039595770;
   }

   protected float top(float var1) {
      return (this.H - var1) / 2.0F;
   }

   protected abstract void body(float var1, float var2, float var3, float var4);

   protected void headRight(float var1, float var2) {
   }

   @Override
   protected void update(float var1) {
      this.shown = this.leaving ? this.shown - var1 / 0.12F : Math.min(1.0F, this.shown + var1 / 0.16F);
      if (this.leaving && this.shown <= 0.0F) {
         this.gone.run();
      }
   }

   @Override
   public boolean inTransition() {
      return this.leaving || super.inTransition();
   }

   @Override
   protected void closeApp() {
      this.leaving = true;
   }

   @Override
   public boolean handleBack() {
      if (!this.backInApp()) {
         this.leaving = true;
      }

      return true;
   }

   @Override
   protected final void draw() {
      UiFont.enterCaps();
      float var1 = Math.max(0.0F, Math.min(1.0F, this.shown));
      float var2 = var1 * var1 * (3.0F - 2.0F * var1);

      try {
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var2);
         this.baseLayer();
         this.fill(0.0F, 0.0F, this.W, this.H, this.veil());
         float var3 = Math.min(this.W - 40.0F, this.wantW());
         float var4 = Math.min(this.H - 36.0F, this.wantH());
         float var5 = (1.0F - var2) * 14.0F;
         this.x0 = (this.W - var3) / 2.0F;
         this.y0 = this.top(var4) + var5;
         this.x1 = this.x0 + var3;
         this.y1 = this.y0 + var4;

         for (int var6 = 1; var6 <= 5; var6++) {
            this.fill(this.x0 - var6 * 3, this.y0 - var6 * 2, this.x1 + var6 * 3, this.y1 + var6 * 4, 369098752);
         }

         this.gradient(this.x0, this.y0, this.x1, this.y1, -15001837, -15001837, -15462128, -15462128);
         this.fill(this.x0, this.y0, this.x1, this.y0 + 62.0F, -15791094);
         this.fill(this.x0, this.y0 + 62.0F - 1.0F, this.x1, this.y0 + 62.0F, -12963544);
         this.outline(this.x0, this.y0, this.x1, this.y1, 1.0F, -12963544);
         float var11 = this.y0 + 31.0F - 1.0F;
         this.textMid(this.title(), this.x0 + 22.0F, var11, 25.0F, -923173, 0);
         float var7 = this.x0 + 22.0F + this.tw(this.title(), 25.0F) + 18.0F;
         this.cross(this.x1 - 22.0F - 8.0F, var11);
         this.headRight(this.x1 - 22.0F - 46.0F, var11);
         this.textMid(this.fit(this.subtitle(), 15.0F, Math.max(40.0F, this.x1 - 330.0F - var7)), var7, var11 + 1.0F, 15.0F, -5003631, 0);
         this.body(this.x0 + 22.0F, this.y0 + 62.0F, this.x1 - 22.0F, this.y1);
      } finally {
         UiFont.exitCaps();
      }
   }

   private void cross(float var1, float var2) {
      boolean var3 = this.click(var1 - 18.0F, var2 - 18.0F, var1 + 18.0F, var2 + 18.0F, this::closeApp);
      float var4 = this.ease(918273, var3);
      float var5 = 7.0F;
      int var6 = mix(-5003631, -1, var4);
      if (var4 > 0.02F) {
         this.fill(var1 - 16.0F, var2 - 16.0F, var1 + 16.0F, var2 + 16.0F, Math.round(34.0F * var4) << 24 | 16777215);
      }

      this.line(var1 - var5, var2 - var5, var1 + var5, var2 + var5, 2.0F, var6);
      this.line(var1 - var5, var2 + var5, var1 + var5, var2 - var5, 2.0F, var6);
      this.mark("close", var1 - 18.0F, var2 - 18.0F, var1 + 18.0F, var2 + 18.0F);
   }

   protected void card(float var1, float var2, float var3, float var4, boolean var5, float var6) {
      this.fill(var1, var2, var3, var4, var5 ? -13424358 : mix(-14475752, -13949666, var6));
      this.outline(var1, var2, var3, var4, var5 ? 2.0F : 1.0F, var5 ? -998837 : mix(-12963544, -10793409, var6));
   }

   protected void rule(float var1, float var2, float var3) {
      this.fill(var1, var2, var3, var2 + 1.0F, -12963544);
   }

   protected void bar(float var1, float var2, float var3, float var4, float var5, int var6) {
      this.fill(var1, var2, var3, var2 + var4, -13752545);
      float var7 = Math.max(0.0F, Math.min(1.0F, var5));
      if (var7 > 0.0F) {
         this.fill(var1, var2, var1 + Math.max(2.0F, (var3 - var1) * var7), var2 + var4, var6);
      }
   }

   protected boolean btn(String var1, float var2, float var3, float var4, float var5, int var6, float var7, String var8, Runnable var9) {
      if (var8 != null) {
         this.mark(var8, var2, var3, var4, var5);
      }

      if (var6 == 3) {
         this.fill(var2, var3, var4, var5, -14870251);
         this.outline(var2, var3, var4, var5, 1.0F, -12963544);
         this.textMid(this.fit(var1, var7, var4 - var2 - 14.0F), (var2 + var4) / 2.0F, (var3 + var5) / 2.0F, var7, -8161174, 1);
         return false;
      } else {
         boolean var10 = this.click(var2, var3, var4, var5, () -> {
            FLPVMenusDesign.playClickSound();
            var9.run();
         });
         boolean var11 = this.isPressed(var2, var3, var4, var5);
         float var12 = this.ease((var1.hashCode() * 31 + Math.round(var2 - this.x0)) * 31 + Math.round(var3 - this.y0), var10);
         float var13 = var11 ? 1.0F : 0.0F;
         if (var6 == 0) {
            this.fill(var2, var3, var4, var5, var11 ? -4217476 : mix(-2307672, -990520, var12));
            this.textMid(this.fit(var1, var7, var4 - var2 - 14.0F), (var2 + var4) / 2.0F, (var3 + var5) / 2.0F + var13, var7, -15068147, 1);
         } else {
            int var14 = var6 == 2 ? -2070182 : -5003631;
            this.fill(var2, var3, var4, var5, mix(-14870251, var6 == 2 ? -12968166 : -13686752, var12));
            this.outline(var2, var3, var4, var5, 1.5F, mix(var6 == 2 ? -9553873 : -12963544, var6 == 2 ? -2070182 : -4217476, var12));
            this.textMid(this.fit(var1, var7, var4 - var2 - 14.0F), (var2 + var4) / 2.0F, (var3 + var5) / 2.0F + var13, var7, mix(var14, -1, var12 * 0.8F), 1);
         }

         return var10;
      }
   }

   protected void number(int var1, float var2, float var3, float var4, int var5) {
      this.circle(var2, var3, var4, var5);
      this.textMid(String.valueOf(var1), var2, var3, var4 * 1.15F, -15068147, 1);
   }

   protected float words(String var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8) {
      int var9 = 0;

      for (String var11 : this.wrap(var1, var4, var5)) {
         if (var9++ >= var7) {
            break;
         }

         this.text(var11, var2, var3, var4, var8, 0);
         var3 += var6;
      }

      return var3;
   }

   protected void picture(ResourceLocation var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      float var8 = Math.min(var4 - var2, (var5 - var3) * var6);
      float var9 = var8 / var6;
      float var10 = (var2 + var4) / 2.0F;
      float var11 = (var3 + var5) / 2.0F;
      this.texSmooth(var1, var10 - var8 / 2.0F, var11 - var9 / 2.0F, var10 + var8 / 2.0F, var11 + var9 / 2.0F, var7);
   }

   protected static String num(long var0) {
      return String.format(Locale.ROOT, "%,d", var0).replace(',', ' ');
   }

   protected static String calm(String var0) {
      if (var0 != null && !var0.isEmpty() && var0.equals(var0.toUpperCase(Locale.ROOT))) {
         StringBuilder var1 = new StringBuilder();

         for (String var5 : var0.split(" ")) {
            boolean var6 = var5.chars().anyMatch(Character::isDigit) || var5.equals("УАЗ") || var5.equals("ВАЗ") || var5.equals("ЧВК") || var5.equals("ПВД");
            String var7 = var6 ? var5 : var5.toLowerCase(Locale.ROOT);
            if (var1.length() == 0 && !var6 && !var7.isEmpty()) {
               var7 = var7.substring(0, 1).toUpperCase(Locale.ROOT) + var7.substring(1);
            }

            if (var1.length() > 0) {
               var1.append(' ');
            }

            var1.append(var7);
         }

         return var1.toString();
      } else {
         return var0 == null ? "" : var0;
      }
   }
}
