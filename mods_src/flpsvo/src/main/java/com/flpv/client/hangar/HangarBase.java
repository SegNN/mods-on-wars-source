package com.flpv.client.hangar;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.kpk.AppWindow;
import com.flpv.client.ui.UiFont;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

abstract class HangarBase extends AppWindow {
   static final int GLASS = -351203571;
   static final int HEAD = -267580663;
   static final int DEEP = -15790837;
   static final int LINE = -12963544;
   static final int LINE_LOW = -13884131;
   static final int LINE_HI = -10859203;
   static final int TEXT = -923173;
   static final int TEXT2 = -4674666;
   static final int TEXT3 = -7832211;
   static final int GOLD = -998837;
   static final int OK = -7552913;
   static final int BAD = -2070182;
   static final int BLUE = -8408872;
   static final int PICK = -13818596;
   static final int CELL = -15330801;
   static final int WELL = -15593459;
   static final int WHITE = -1;
   static final float TOP_H = 64.0F;
   static final float LEFT_W = 340.0F;
   static final float CARD_W = 372.0F;
   static final float EDGE = 28.0F;
   static final float FOOT_H = 66.0F;
   static final float LOW = 30.0F;
   static final int T_PAINT = 0;
   static final int T_SIGNS = 1;
   static final int T_BRUSH = 2;
   static final int T_KITS = 3;
   static final int T_CAGES = 4;
   static final int T_CABIN = 5;
   static final String[] T_NAMES = new String[]{"Окраска", "Наклейки", "Кисть", "Обвесы", "Сетки и решётки", "Салон"};
   static final int MAIN = 0;
   static final int QUIET = 1;
   static final int DANGER = 2;
   static final int OFF = 3;
   private final List<float[]> solid = new ArrayList<>();
   private float come;
   private float turn = 1.0F;
   private float cardShown;
   private float cardWant;
   private String toastWas = "";
   private float toastIn;
   private HangarBase.Dialog dialog;

   HangarBase() {
      super(() -> {});
      this.showAtOnce();
   }

   @Override
   protected float designHeight() {
      return Math.max(560.0F, Math.min(900.0F, Minecraft.getInstance().getWindow().getHeight() / 0.68F)) - 70.0F;
   }

   protected abstract void page();

   protected String toast() {
      return FLPVHangarClient.lastResult();
   }

   protected boolean toastOk() {
      return FLPVHangarClient.lastResultOk();
   }

   @Override
   protected void update(float var1) {
      this.come = Math.min(1.0F, this.come + var1 / 0.22F);
      this.turn = Math.min(1.0F, this.turn + var1 / 0.18F);
   }

   protected void newPage() {
      this.turn = 0.0F;
   }

   static float smooth(float var0) {
      float var1 = Math.max(0.0F, Math.min(1.0F, var0));
      return var1 * var1 * (3.0F - 2.0F * var1);
   }

   protected float coming() {
      return smooth(this.come);
   }

   protected float turning() {
      return smooth(this.turn);
   }

   protected void alpha(float var1) {
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, Math.max(0.0F, Math.min(1.0F, var1)));
   }

   @Override
   protected final void draw() {
      UiFont.enterCaps();
      this.solid.clear();

      try {
         this.baseLayer();
         this.alpha(this.coming());
         this.page();
         this.alpha(1.0F);
         this.drawToast();
         this.drawDialog();
      } finally {
         UiFont.exitCaps();
      }
   }

   protected void solid(float var1, float var2, float var3, float var4) {
      this.solid.add(new float[]{var1, var2, var3, var4});
   }

   boolean onUi(double var1, double var3) {
      if (this.dialog != null) {
         return true;
      } else {
         Window var5 = Minecraft.getInstance().getWindow();
         float var6 = (float)(var1 / Math.max(1, var5.getGuiScaledWidth())) * this.W;
         float var7 = (float)(var3 / Math.max(1, var5.getGuiScaledHeight())) * this.H;

         for (float[] var9 : this.solid) {
            if (var6 >= var9[0] && var6 < var9[2] && var7 >= var9[1] && var7 < var9[3]) {
               return true;
            }
         }

         return false;
      }
   }

   protected float[] design(double var1, double var3) {
      Window var5 = Minecraft.getInstance().getWindow();
      return new float[]{(float)(var1 / Math.max(1, var5.getGuiScaledWidth())) * this.W, (float)(var3 / Math.max(1, var5.getGuiScaledHeight())) * this.H};
   }

   protected void topBar(String var1, String var2, String[] var3, int var4, IntConsumer var5, String var6, Runnable var7, long var8, int var10) {
      float var11 = (this.coming() - 1.0F) * 64.0F;
      float var12 = 32.0F + var11;
      this.fill(0.0F, var11, this.W, 64.0F + var11, -267580663);
      this.fill(0.0F, 63.0F + var11, this.W, 64.0F + var11, -12963544);
      this.solid(0.0F, 0.0F, this.W, 64.0F);
      float var13 = 28.0F;
      if (var1 != null) {
         boolean var14 = this.click(var13 - 8.0F, var11 + 8.0F, var13 + this.tw(var1, 25.0F) + 8.0F, 64.0F + var11 - 8.0F, click(var7));
         this.textMid(var1, var13, var12, 25.0F, mix(-7832211, -923173, this.ease(71001, var14)), 0);
         var13 += this.tw(var1, 25.0F) + 12.0F;
         this.textMid("›", var13, var12, 22.0F, -7832211, 0);
         var13 += this.tw("›", 22.0F) + 12.0F;
      }

      String var36 = this.fit(var2, 25.0F, var1 == null ? 460.0F : 250.0F);
      this.textMid(var36, var13, var12, 25.0F, -923173, 0);
      var13 += this.tw(var36, 25.0F) + 34.0F;
      float var15 = this.W - 28.0F;
      float var16 = Math.max(30.0F, this.tw("Esc", 15.0F) + 18.0F);
      float var17 = var16 + 8.0F + this.tw(var6, 18.0F);
      boolean var18 = this.click(var15 - var17 - 8.0F, var11 + 8.0F, var15 + 8.0F, 64.0F + var11 - 8.0F, click(var7));
      this.mark("esc", var15 - var17 - 8.0F, var11 + 8.0F, var15 + 8.0F, 64.0F + var11 - 8.0F);
      this.key("Esc", var15 - var17, var12);
      this.textMid(var6, var15, var12, 18.0F, mix(-4674666, -923173, this.ease(71002, var18)), 2);
      var15 -= var17 + 26.0F;
      String var19 = "$ " + num(var8);
      String var20 = "трофеев " + num(var10);
      float var21 = 0.0F;

      for (String var25 : var3) {
         var21 += this.tw(var25, 18.0F) + 44.0F;
      }

      float var38 = this.tw(var19, 18.0F);
      float var39 = this.tw(var20, 18.0F) + 24.0F;
      boolean var40 = var10 >= 0 && var13 + var21 < var15 - var38 - var39 - 10.0F;
      if (var40) {
         this.textMid(var20, var15, var12, 18.0F, -2307672, 2);
         var15 -= var39;
      }

      if (var8 >= 0L) {
         this.textMid(var19, var15, var12, 18.0F, -998837, 2);
         var15 -= var38 + 14.0F;
      }

      float var41 = var15 - var13;
      float var26 = 44.0F;
      float var27 = 18.0F;

      while (var3.length > 0 && var21 > var41 && var27 > 13.0F) {
         if (var26 > 18.0F) {
            var26 -= 4.0F;
         } else {
            var27--;
         }

         var21 = 0.0F;

         for (String var31 : var3) {
            var21 += this.tw(var31, var27) + var26;
         }
      }

      float var42 = 0.0F;
      float var43 = 0.0F;

      for (int var44 = 0; var44 < var3.length; var44++) {
         float var46 = this.tw(var3[var44], var27) + var26;
         int var32 = var44;
         boolean var33 = this.click(var13, var11, var13 + var46, 64.0F + var11, () -> {
            FLPVMenusDesign.playClickSound();
            if (var32 != var4) {
               var5.accept(var32);
            }
         });
         this.mark("tab:" + var44, var13, var11, var13 + var46, 64.0F + var11);
         this.textMid(var3[var44], var13 + var46 / 2.0F, var12, var27, var44 == var4 ? -923173 : mix(-4674666, -923173, this.ease(71010 + var44, var33)), 1);
         if (var44 == var4) {
            var42 = var13;
            var43 = var13 + var46;
         }

         var13 += var46;
      }

      if (var43 > var42) {
         float var45 = this.ease(71020, var42, 16.0F);
         float var47 = this.ease(71021, var43, 16.0F);
         this.fill(var45, 61.0F + var11, var47, 64.0F + var11, -2307672);
      }
   }

   private static Runnable click(Runnable var0) {
      return () -> {
         FLPVMenusDesign.playClickSound();
         var0.run();
      };
   }

   protected float key(String var1, float var2, float var3) {
      float var4 = Math.max(30.0F, this.tw(var1, 15.0F) + 18.0F);
      this.fill(var2, var3 - 13.5F, var2 + var4, var3 + 13.5F, -15988216);
      this.outline(var2, var3 - 13.5F, var2 + var4, var3 + 13.5F, 1.0F, -10859203);
      this.fill(var2 + 1.0F, var3 + 11.5F, var2 + var4 - 1.0F, var3 + 13.5F, -14015717);
      this.textMid(var1, var2 + var4 / 2.0F, var3 - 0.5F, 15.0F, -923173, 1);
      return var4;
   }

   protected void hints(float var1, float var2, String... var3) {
      float var4 = 0.0F;
      int var5 = 0;

      for (byte var6 = 0; var6 + 1 < var3.length; var6 += 2) {
         float var7 = Math.max(30.0F, this.tw(var3[var6], 15.0F) + 18.0F) + 8.0F + this.tw(var3[var6 + 1], 15.0F) + (var6 > 0 ? 22 : 0);
         if (var1 + var4 + var7 + 32.0F > var2) {
            break;
         }

         var4 += var7;
         var5 = var6 + 2;
      }

      if (var5 != 0) {
         float var10 = this.H - 30.0F - 45.0F;
         float var11 = this.H - 30.0F - 22.5F;
         this.fill(var1, var10, var1 + var4 + 32.0F, this.H - 30.0F, -1039332599);
         float var8 = var1 + 16.0F;

         for (byte var9 = 0; var9 < var5; var9 += 2) {
            var8 += this.key(var3[var9], var8, var11) + 8.0F;
            this.textMid(var3[var9 + 1], var8, var11, 15.0F, -1910586, 0);
            var8 += this.tw(var3[var9 + 1], 15.0F) + 22.0F;
         }
      }
   }

   protected float column(float var1) {
      float var2 = (this.coming() - 1.0F) * var1;
      this.fill(var2, 64.0F, var1 + var2, this.H, -351203571);
      this.fill(var1 + var2 - 1.0F, 64.0F, var1 + var2, this.H, -12963544);
      this.solid(0.0F, 64.0F, var1, this.H);
      return var2;
   }

   protected void choice(String var1, String[] var2, int var3, float var4, float var5, float var6, float var7, IntConsumer var8) {
      float var9 = (var6 - var4) / var2.length;
      this.fill(var4, var5, var6, var7, -15593459);
      float var10 = this.ease(var1.hashCode() * 31 + 7, var4 + var3 * var9 + 2.0F, 18.0F);
      this.fill(var10 - 2.0F, var5, var10 - 2.0F + var9, var7, -2307672);

      for (int var11 = 0; var11 < var2.length; var11++) {
         int var12 = var11;
         float var13 = var4 + var11 * var9;
         boolean var14 = this.click(var13, var5, var13 + var9, var7, () -> {
            FLPVMenusDesign.playClickSound();
            if (var12 != var3) {
               var8.accept(var12);
            }
         });
         this.mark(var1 + ":" + var11, var13, var5, var13 + var9, var7);
         float var15 = Math.max(0.0F, 1.0F - Math.abs(var10 - 2.0F - var13) / var9);
         this.textMid(
            this.fit(var2[var11], 17.0F, var9 - 10.0F),
            var13 + var9 / 2.0F,
            (var5 + var7) / 2.0F,
            17.0F,
            mix(mix(-4674666, -923173, this.ease(var1.hashCode() * 31 + 20 + var11, var14)), -15068147, var15),
            1
         );
      }

      this.outline(var4, var5, var6, var7, 1.0F, -10859203);
   }

   protected void filter(String var1, String[] var2, int var3, float var4, float var5, float var6, float var7, IntConsumer var8) {
      this.fill(var4, var7 - 1.0F, var6, var7, -12963544);
      float var9 = (var6 - var4) / Math.max(1, var2.length);

      for (int var10 = 0; var10 < var2.length; var10++) {
         int var11 = var10;
         float var12 = var4 + var10 * var9;
         boolean var13 = this.click(var12, var5, var12 + var9, var7, () -> {
            FLPVMenusDesign.playClickSound();
            if (var11 != var3) {
               var8.accept(var11);
            }
         });
         this.mark(var1 + ":" + var10, var12, var5, var12 + var9, var7);
         this.textMid(
            this.fit(var2[var10], 16.0F, var9 - 8.0F),
            var12 + var9 / 2.0F,
            (var5 + var7) / 2.0F,
            16.0F,
            var10 == var3 ? -923173 : mix(-7832211, -923173, this.ease(var1.hashCode() * 31 + 40 + var10, var13)),
            1
         );
      }

      float var14 = this.ease(var1.hashCode() * 31 + 8, var4 + var3 * var9 + 2.0F, 18.0F) - 2.0F;
      this.fill(var14, var7 - 3.0F, var14 + var9, var7, -2307672);
   }

   protected float scrollIn(HangarBase.Scroll var1, float var2, float var3, float var4, float var5, float var6) {
      float var7 = Math.max(0.0F, var6 - (var5 - var3));
      var1.to = Math.max(0.0F, Math.min(var7, var1.to));
      var1.at = var1.at + (var1.to - var1.at) * (1.0F - (float)Math.exp(-this.dt * 16.0F));
      if (Math.abs(var1.to - var1.at) < 0.3F) {
         var1.at = var1.to;
      }

      var1.at = Math.max(0.0F, Math.min(var7, var1.at));
      this.wheel(var2, var3, var4, var5, var2x -> var1.to = Math.max(0.0F, Math.min(var7, var1.to - var2x * 88)));
      if (var7 > 0.0F) {
         float var8 = Math.max(28.0F, (var5 - var3) * (var5 - var3) / var6);
         float var9 = var3 + (var5 - var3 - var8) * var1.at / var7;
         this.fill(var4 - 5.0F, var9, var4 - 1.0F, var9 + var8, -10859203);
      }

      this.clip(var2, var3, var4, var5);
      return var1.at;
   }

   protected float cardBegin() {
      float var1 = this.W - 28.0F - 372.0F + (1.0F - this.coming()) * 400.0F;
      this.cardShown = this.cardShown <= 0.0F ? this.cardWant : this.cardShown + (this.cardWant - this.cardShown) * (1.0F - (float)Math.exp(-this.dt * 18.0F));
      if (Math.abs(this.cardWant - this.cardShown) < 0.6F) {
         this.cardShown = this.cardWant;
      }

      float var2 = 96.0F + this.cardShown;
      this.fill(var1, 96.0F, var1 + 372.0F, var2, -351203571);
      this.outline(var1, 96.0F, var1 + 372.0F, var2, 1.0F, -12963544);
      this.solid(this.W - 28.0F - 372.0F, 96.0F, this.W - 28.0F, var2);
      this.clip(var1, 96.0F, var1 + 372.0F, var2);
      return var1;
   }

   protected float cardBottom() {
      return 96.0F + this.cardShown;
   }

   protected void cardEnd(float var1) {
      this.unclip();
      this.cardWant = var1 - 96.0F;
   }

   protected float cardName(String var1, float var2, String var3, float var4, float var5) {
      float var6 = this.fitSize(var1, var2, var2 * 0.68F, 324.0F);
      this.textMid(this.fit(var1, var6, 324.0F), var4 + 24.0F, var5 + var2 * 0.6F, var6, -923173, 0);
      var5 += var2 * 1.15F;
      return var3 != null && !var3.isEmpty() ? this.words(var3, var4 + 24.0F, var5 + 4.0F, 16.0F, 324.0F, 20.0F, 2, -4674666) + 12.0F : var5 + 8.0F;
   }

   protected float row(String var1, String var2, int var3, float var4, float var5) {
      float var6 = var4 + 24.0F;
      float var7 = var4 + 372.0F - 24.0F;
      float var8 = this.tw(var1, 18.0F);
      this.textMid(var1, var6, var5 + 18.0F, 18.0F, -4674666, 0);
      float var9 = this.fitSize(var2, 18.0F, 14.0F, var7 - var6 - var8 - 16.0F);
      this.textMid(this.fit(var2, var9, var7 - var6 - var8 - 16.0F), var7, var5 + 18.0F, var9, var3, 2);
      this.fill(var6, var5 + 35.0F, var7, var5 + 36.0F, -13884131);
      return var5 + 36.0F;
   }

   protected float small(String var1, String var2, int var3, float var4, float var5) {
      float var6 = var4 + 24.0F;
      float var7 = var4 + 372.0F - 24.0F;
      float var8 = this.tw(var1, 15.0F);
      this.textMid(var1, var6, var5 + 10.0F, 15.0F, -4674666, 0);
      this.textMid(this.fit(var2, 15.0F, var7 - var6 - var8 - 16.0F), var7, var5 + 10.0F, 15.0F, var3, 2);
      return var5 + 24.0F;
   }

   protected float words(String var1, float var2, float var3, float var4, float var5, float var6, int var7, int var8) {
      int var9 = 0;

      for (String var11 : this.wrap(var1, var4, var5)) {
         if (var9++ >= var7) {
            break;
         }

         this.textMid(var11, var2, var3 + var6 / 2.0F, var4, var8, 0);
         var3 += var6;
      }

      return var3;
   }

   protected float fitSize(String var1, float var2, float var3, float var4) {
      float var5 = this.tw(var1, var2);
      return !(var5 <= var4) && !(var5 <= 0.0F) ? Math.max(var3, (float)Math.floor(var2 * var4 / var5 * 2.0F) / 2.0F) : var2;
   }

   protected boolean btn(String var1, float var2, float var3, float var4, float var5, int var6, float var7, String var8, Runnable var9) {
      this.mark(var8, var2, var3, var4, var5);
      float var10 = this.fitSize(var1, var7, var7 * 0.62F, var4 - var2 - 18.0F);
      String var11 = this.fit(var1, var10, var4 - var2 - 14.0F);
      if (var6 == 3) {
         this.fill(var2, var3, var4, var5, -434300651);
         this.outline(var2, var3, var4, var5, 1.0F, -12963544);
         this.textMid(var11, (var2 + var4) / 2.0F, (var3 + var5) / 2.0F, var10, -7832211, 1);
         return false;
      } else {
         boolean var12 = this.click(var2, var3, var4, var5, click(var9));
         boolean var13 = this.isPressed(var2, var3, var4, var5);
         float var14 = this.ease(var8.hashCode() * 31 + 3, var12);
         float var15 = var13 ? 1.0F : 0.0F;
         if (var6 == 0) {
            this.fill(var2, var3, var4, var5, var13 ? -4217476 : mix(-2307672, -990520, var14));
            this.textMid(var11, (var2 + var4) / 2.0F, (var3 + var5) / 2.0F + var15, var10, -15068147, 1);
         } else {
            boolean var16 = var6 == 2;
            this.fill(var2, var3, var4, var5, mix(-435089651, var16 ? -12968166 : -13686752, var14));
            this.outline(var2, var3, var4, var5, 1.0F, mix(var16 ? -9553873 : -10859203, var16 ? -2070182 : -4217476, var14));
            this.textMid(var11, (var2 + var4) / 2.0F, (var3 + var5) / 2.0F + var15, var10, mix(var16 ? -2070182 : -923173, -1, var14 * 0.7F), 1);
         }

         return var12;
      }
   }

   protected void foot(String var1, float var2, int var3, Runnable var4, String var5, int var6, Runnable var7) {
      float var8 = (1.0F - this.coming()) * 96.0F;
      float var9 = this.H - 30.0F - 66.0F + var8;
      float var10 = this.H - 30.0F + var8;
      float var11 = this.W - 28.0F;
      this.solid(var11 - 240.0F, this.H - 30.0F - 66.0F, var11, this.H - 30.0F);
      this.btn(var5, var11 - 240.0F, var9, var11, var10, var6, 26.0F, "main", var7);
      if (var1 != null) {
         float var12 = var11 - 254.0F - var2;
         this.solid(var12, this.H - 30.0F - 66.0F, var11 - 240.0F, this.H - 30.0F);
         this.btn(var1, var12, var9, var12 + var2, var10, var3, 18.0F, "quiet", var4);
      }
   }

   protected boolean chip(String var1, float var2, float var3, float var4, float var5, boolean var6, int var7, String var8, Runnable var9) {
      this.mark(var8, var2, var3, var4, var5);
      boolean var10 = this.click(var2, var3, var4, var5, click(var9));
      float var11 = this.ease(var8.hashCode() * 31 + 5, var10);
      this.fill(var2, var3, var4, var5, var6 ? -13818596 : mix(-15593459, -14410217, var11));
      this.outline(var2, var3, var4, var5, var6 ? 2.0F : 1.0F, var6 ? -2307672 : mix(-10859203, -4217476, var11));
      if (!var1.isEmpty()) {
         float var12 = this.fitSize(var1, 17.0F, 12.0F, var4 - var2 - 10.0F);
         this.textMid(
            this.fit(var1, var12, var4 - var2 - 8.0F), (var2 + var4) / 2.0F, (var3 + var5) / 2.0F, var12, var6 ? -923173 : mix(var7, -1, var11 * 0.5F), 1
         );
      }

      return var10;
   }

   protected float slider(String var1, String var2, String var3, double var4, float var6, float var7, float var8, DoubleConsumer var9) {
      this.textMid(var2, var6, var8 + 8.0F, 15.0F, -4674666, 0);
      this.textMid(var3, var7, var8 + 8.0F, 15.0F, -923173, 2);
      float var10 = var8 + 26.0F;
      float var11 = (float)Math.max(0.0, Math.min(1.0, var4));
      Runnable var12 = () -> var9.accept(Math.max(0.0F, Math.min(1.0F, (this.mx - var6) / (var7 - var6))));
      boolean var13 = this.click(var6 - 8.0F, var10 - 9.0F, var7 + 8.0F, var10 + 15.0F, var12);
      boolean var14 = this.isPressed(var6 - 8.0F, var10 - 9.0F, var7 + 8.0F, var10 + 15.0F);
      this.mark(var1, var6, var10, var7, var10 + 6.0F);
      if (var14) {
         var12.run();
      }

      this.fill(var6, var10, var7, var10 + 6.0F, -15988216);
      this.outline(var6, var10, var7, var10 + 6.0F, 1.0F, -10859203);
      this.fill(var6, var10, var6 + (var7 - var6) * var11, var10 + 6.0F, -2307672);
      float var15 = var6 + (var7 - var6) * var11;
      float var16 = this.ease(var1.hashCode() * 31 + 9, var13 || var14);
      this.fill(var15 - 6.0F, var10 - 7.0F, var15 + 6.0F, var10 + 13.0F, mix(-923173, -1, var16));
      this.outline(var15 - 6.0F, var10 - 7.0F, var15 + 6.0F, var10 + 13.0F, 1.0F, var14 ? -2307672 : -15988216);
      return var8 + 48.0F;
   }

   protected float tick(String var1, String var2, boolean var3, float var4, float var5, float var6, Runnable var7) {
      boolean var8 = this.click(var4, var6, var5, var6 + 28.0F, click(var7));
      this.mark(var1, var4, var6, var4 + 24.0F, var6 + 28.0F);
      float var9 = this.ease(var1.hashCode() * 31 + 11, var8);
      float var10 = var6 + 14.0F;
      if (var3) {
         this.fill(var4, var10 - 11.0F, var4 + 22.0F, var10 + 11.0F, -2307672);
      }

      this.outline(var4, var10 - 11.0F, var4 + 22.0F, var10 + 11.0F, 2.0F, var3 ? -2307672 : mix(-10859203, -4217476, var9));
      if (var3) {
         this.line(var4 + 5.0F, var10, var4 + 9.5F, var10 + 5.0F, 2.6F, -15068147);
         this.line(var4 + 9.5F, var10 + 5.0F, var4 + 17.0F, var10 - 5.5F, 2.6F, -15068147);
      }

      float var11 = this.fitSize(var2, 17.0F, 13.0F, var5 - var4 - 36.0F);
      this.textMid(this.fit(var2, var11, var5 - var4 - 34.0F), var4 + 34.0F, var10, var11, mix(-923173, -1, var9), 0);
      return var6 + 38.0F;
   }

   protected void paint(int var1, float var2, float var3, float var4, float var5, boolean var6, String var7, Runnable var8) {
      boolean var9 = this.click(var2, var3, var4, var5, click(var8));
      this.mark(var7, var2, var3, var4, var5);
      if (var6) {
         this.outline(var2 - 4.0F, var3 - 4.0F, var4 + 4.0F, var5 + 4.0F, 2.0F, -2307672);
      } else if (var9) {
         this.outline(var2 - 3.0F, var3 - 3.0F, var4 + 3.0F, var5 + 3.0F, 1.0F, -4674666);
      }

      this.fill(var2, var3, var4, var5, 0xFF000000 | var1);
      this.outline(var2, var3, var4, var5, 1.0F, -1728053248);
   }

   protected void picture(ResourceLocation var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      float var8 = Math.min(var4 - var2, (var5 - var3) * var6);
      float var9 = var8 / var6;
      float var10 = (var2 + var4) / 2.0F;
      float var11 = (var3 + var5) / 2.0F;
      this.texSmooth(var1, var10 - var8 / 2.0F, var11 - var9 / 2.0F, var10 + var8 / 2.0F, var11 + var9 / 2.0F, var7);
   }

   private void drawToast() {
      String var1 = this.toast();
      if (!var1.isEmpty() && !var1.equals(this.toastWas)) {
         this.toastIn = 0.0F;
      }

      if (!var1.isEmpty()) {
         this.toastWas = var1;
      }

      this.toastIn = var1.isEmpty() ? Math.max(0.0F, this.toastIn - this.dt / 0.25F) : Math.min(1.0F, this.toastIn + this.dt / 0.18F);
      if (!(this.toastIn <= 0.0F) && !this.toastWas.isEmpty()) {
         float var2 = smooth(this.toastIn);
         float var3 = Math.min(this.W - 80.0F, Math.max(380.0F, this.W - 340.0F - 372.0F - 28.0F - 90.0F));
         float var4 = (340.0F + this.W - 372.0F - 28.0F) / 2.0F;
         List var5 = this.wrap(this.toastWas, 18.0F, var3 - 48.0F);
         int var6 = Math.min(3, var5.size());
         float var7 = 0.0F;

         for (int var8 = 0; var8 < var6; var8++) {
            var7 = Math.max(var7, this.tw((String)var5.get(var8), 18.0F));
         }

         var7 += 48.0F;
         float var13 = Math.max(20.0F, Math.min(this.W - 20.0F - var7, var4 - var7 / 2.0F));
         float var9 = 86.0F - (1.0F - var2) * 16.0F;
         float var10 = var9 + 18.0F + var6 * 24;
         this.alpha(var2);
         this.fill(var13, var9, var13 + var7, var10, -233565936);
         this.outline(var13, var9, var13 + var7, var10, 1.0F, -10859203);
         this.fill(var13, var9, var13 + 4.0F, var10, this.toastOk() ? -7552913 : -2070182);

         for (int var11 = 0; var11 < var6; var11++) {
            this.textMid((String)var5.get(var11), var13 + 26.0F, var9 + 21.0F + var11 * 24, 18.0F, -923173, 0);
         }

         this.alpha(1.0F);
      }
   }

   protected void ask(String var1, String var2, String var3, Runnable var4, String var5, Runnable var6) {
      this.dialog = new HangarBase.Dialog(var1, var2, var3, var4, var5, var6);
      this.setModal(true);
   }

   boolean asking() {
      return this.dialog != null;
   }

   void askOver() {
      this.dialog = null;
      this.setModal(false);
   }

   private void drawDialog() {
      HangarBase.Dialog var1 = this.dialog;
      float var2 = this.ease(71030, var1 != null);
      if (var1 != null) {
         this.popupLayer();
         this.alpha(Math.max(0.05F, var2));
         this.fill(0.0F, 0.0F, this.W, this.H, -1509489147);
         this.absorb(0.0F, 0.0F, this.W, this.H, this::askOver);
         List var3 = this.wrap(var1.text(), 17.0F, 432.0F);
         float var4 = 70 + var3.size() * 24 + 22 + 50 + 24;
         float var5 = this.W / 2.0F - 240.0F;
         float var6 = this.W / 2.0F + 240.0F;
         float var7 = this.H / 2.0F - var4 / 2.0F + (1.0F - var2) * 14.0F;
         float var8 = var7 + 24.0F;
         this.absorb(var5, var7, var6, var7 + var4, null);
         this.fill(var5, var7, var6, var7 + var4, -15001837);
         this.outline(var5, var7, var6, var7 + var4, 1.0F, -10859203);
         this.textMid(var1.title(), var5 + 24.0F, var8 + 14.0F, 23.0F, -923173, 0);
         var8 += 46.0F;

         for (String var10 : (List<String>)var3) {
            this.textMid(var10, var5 + 24.0F, var8 + 12.0F, 17.0F, -4674666, 0);
            var8 += 24.0F;
         }

         var8 += 22.0F;
         this.btn(var1.no(), var5 + 24.0F, var8, var5 + 230.0F, var8 + 50.0F, 1, 18.0F, "ask:no", () -> {
            this.askOver();
            var1.onNo().run();
         });
         this.btn(var1.yes(), var5 + 250.0F, var8, var6 - 24.0F, var8 + 50.0F, 0, 18.0F, "ask:yes", () -> {
            this.askOver();
            var1.onYes().run();
         });
         this.alpha(1.0F);
         this.baseLayer();
      }
   }

   static String num(long var0) {
      return String.format(Locale.ROOT, "%,d", var0).replace(',', ' ');
   }

   static String clock(long var0) {
      long var2 = Math.max(0L, var0 / 1000L);
      return String.format(Locale.ROOT, "%d:%02d", var2 / 60L, var2 % 60L);
   }

   static String[] name(String var0) {
      String var1 = var0 == null ? "" : var0.trim();
      int var2 = var1.lastIndexOf(" (");
      return var2 > 0 && var1.endsWith(")") && var1.substring(var2 + 2, var1.length() - 1).chars().allMatch(Character::isDigit)
         ? new String[]{var1.substring(0, var2), var1.substring(var2 + 2, var1.length() - 1)}
         : new String[]{var1, ""};
   }

   private record Dialog(String title, String text, String yes, Runnable onYes, String no, Runnable onNo) {
   }

   static final class Scroll {
      float to;
      float at;

      void show(float var1, float var2, float var3) {
         if (var1 < this.to) {
            this.to = var1;
         }

         if (var2 > this.to + var3) {
            this.to = var2 - var3;
         }
      }
   }
}
