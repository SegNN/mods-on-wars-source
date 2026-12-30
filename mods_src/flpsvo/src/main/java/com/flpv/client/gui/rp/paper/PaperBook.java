package com.flpv.client.gui.rp.paper;

import com.flpv.client.ui.FLPVPixelCanvas;
import com.fpsvo.client.intro.IntroUi;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

public abstract class PaperBook extends PaperScreen {
   protected static final float BX = 80.0F;
   protected static final float BY = 31.0F;
   protected static final float BW = 480.0F;
   protected static final float BH = 300.0F;
   protected static final float SPINE = 320.0F;
   protected static final float PY = 36.0F;
   protected static final float PH = 290.0F;
   protected static final float LX = 86.0F;
   protected static final float RX = 320.0F;
   protected static final float PW = 234.0F;
   protected static final float L0 = 102.0F;
   protected static final float L1 = 302.0F;
   protected static final float R0 = 338.0F;
   protected static final float R1 = 538.0F;
   private static final long OPEN = 620L;
   private static final long TURN = 460L;
   protected int spread;
   private int from;
   private long turned;
   private boolean leaving;
   protected long shown;

   protected PaperBook(String var1) {
      super(var1);
   }

   protected abstract void page(FLPVPixelCanvas var1, int var2, boolean var3);

   protected abstract PaperBook.Mark[] marks();

   protected abstract boolean marked(PaperBook.Mark var1);

   protected abstract int coverColor();

   protected abstract void cover(FLPVPixelCanvas var1);

   protected boolean sameLeft(int var1, int var2) {
      return false;
   }

   @Override
   protected long openMs() {
      return 620L;
   }

   @Override
   protected long closeMs() {
      return 380L;
   }

   @Override
   protected boolean still() {
      return System.currentTimeMillis() - this.turned >= 460L;
   }

   @Override
   protected void init() {
      super.init();
      if (this.shown == 0L) {
         this.shown = this.opened + 620L - 180L;
      }
   }

   protected float in(int var1) {
      return this.leaving ? 1.0F : PaperUi.part(this.shown, var1 * 45L, 240L);
   }

   protected float in(int var1, long var2) {
      return this.leaving ? 1.0F : PaperUi.part(this.shown, var1 * 45L, var2);
   }

   protected void go(int var1) {
      if (var1 != this.spread && this.still() && this.closing == 0L) {
         this.from = this.spread;
         this.spread = var1;
         if (this.opened != 0L) {
            this.turned = System.currentTimeMillis();
            this.shown = this.turned + 460L - 160L;
            PaperUi.page();
         }
      }
   }

   @Override
   protected boolean inside(float var1, float var2) {
      return var1 >= 80.0F && var1 < 584.0F && var2 >= 31.0F && var2 < 331.0F;
   }

   private void half(FLPVPixelCanvas var1, int var2, boolean var3) {
      float var4 = var3 ? 86.0F : 320.0F;
      PaperUi.sheet(var1, var4, 36.0F, 234.0F, 290.0F, var3 ? 1 : -1);
      this.leaving = var2 != this.spread || var3 && this.sameLeft(this.from, this.spread) && this.turned != 0L;
      this.page(var1, var2, var3);
      this.leaving = false;
   }

   private void board(FLPVPixelCanvas var1, boolean var2) {
      PaperUi.box(var1, var2 ? 80.0F : 315.0F, 31.0F, 245.0F, 300.0F, 4.0F, 0, 0, this.coverColor());
   }

   private void leaf(FLPVPixelCanvas var1, int var2, boolean var3, float var4) {
      PaperUi.push(var1, 320.0F, 181.0F, Math.max(0.004F, Mth.cos(var4 * (float) (Math.PI / 180.0))), 1.0F, 0.0F);
      this.half(var1, var2, var3);
      var1.rect(var3 ? 86.0F : 320.0F, 36.0F, 234.0F, 290.0F, PaperUi.a(1708554, 0.34F * Mth.sin(var4 * (float) (Math.PI / 180.0))));
      PaperUi.pop(var1);
   }

   @Override
   protected void paint(FLPVPixelCanvas var1, float var2) {
      float var3 = PaperUi.smooth(var2);
      float var4 = var3 * 180.0F;
      var1.alpha = Mth.clamp(var2 * 6.0F, 0.0F, 1.0F);
      PaperUi.shift(var1, -120.0F * (1.0F - var3), 14.0F * (1.0F - PaperUi.ease(var2 * 2.0F)));
      PaperUi.shadow(var1, var3 < 0.5F ? 320.0F : 80.0F, 31.0F, var3 < 0.5F ? 240.0F : 480.0F, 300.0F, 4.0F, 1.0F);
      float var5 = PaperUi.back(PaperUi.part(this.opened, 420L, 320L)) * PaperUi.smooth(Mth.clamp((var2 - 0.6F) / 0.4F, 0.0F, 1.0F));
      PaperBook.Mark[] var6 = this.marks();

      for (int var7 = 0; var7 < var6.length && var2 > 0.5F; var7++) {
         PaperBook.Mark var8 = var6[var7];
         float var9 = 58 + var7 * 66;
         float var10 = 18.0F;
         boolean var11 = this.marked(var8);
         boolean var12 = this.zone(554.0F, var9, var10 + 6.0F, 62.0F, var11 ? () -> {} : var8.run()) && !var11;
         float var13 = 538.0F + 16.0F * var5 + (var11 ? 3 : 0) + 3.0F * IntroUi.hover(this.getClass().getName() + var7, var12);
         PaperUi.box(var1, var13 - 12.0F, var9, var10 + 12.0F, 62.0F, 3.0F, 0, 0, var11 ? var8.color() : IntroUi.mix(var8.color(), -15068662, 0.3F));
         PaperUi.push(var1, var13 + var10 / 2.0F + 1.5F, var9 + 31.0F, 1.0F, 1.0F, 90.0F);
         var1.text(
            var8.text(),
            var13 + var10 / 2.0F + 1.5F - 31.0F,
            var9 + 31.0F - 9.0F,
            62.0F,
            18.0F,
            FLPVPixelCanvas.Align.CENTER,
            PaperUi.fit(var1, var8.text(), 7.6F, 54.0F),
            var11 ? -2330 : -2042948
         );
         PaperUi.pop(var1);
      }

      this.board(var1, false);

      for (int var14 = 3; var14 >= 1; var14--) {
         var1.rect(320.0F, 36.0F + var14 * 0.7F, 234.0F + var14 * 0.8F, 290.0F, IntroUi.mix(-1844798, -9741762, var14 * 0.14F));
      }

      long var15 = System.currentTimeMillis() - this.turned;
      float var16 = PaperUi.smooth(Mth.clamp((float)var15 / 460.0F, 0.0F, 1.0F)) * 180.0F;
      boolean var17 = var15 < 460L && this.closing == 0L;
      boolean var18 = this.spread > this.from;
      boolean var19 = var17 && this.sameLeft(this.from, this.spread);
      this.half(var1, var17 && !var18 ? this.from : this.spread, false);
      if (var4 < 90.0F) {
         PaperUi.push(var1, 320.0F, 181.0F, Math.max(0.004F, Mth.cos(var4 * (float) (Math.PI / 180.0))), 1.0F, 0.0F);
         PaperUi.box(var1, 318.0F, 31.0F, 242.0F, 300.0F, 4.0F, 0, 0, this.coverColor());
         PaperUi.quad(var1, 320.0F, 33.0F, 14.0F, 296.0F, PaperUi.a(0, 0.35F), PaperUi.a(0, 0.0F), PaperUi.a(0, 0.0F), PaperUi.a(0, 0.35F));
         this.cover(var1);
         var1.rect(320.0F, 31.0F, 240.0F, 300.0F, PaperUi.a(0, 0.3F * Mth.sin(var4 * (float) (Math.PI / 180.0))));
         PaperUi.pop(var1);
      } else {
         PaperUi.push(var1, 320.0F, 181.0F, Math.max(0.004F, -Mth.cos(var4 * (float) (Math.PI / 180.0))), 1.0F, 0.0F);
         this.board(var1, true);

         for (int var20 = 3; var20 >= 1; var20--) {
            var1.rect(86.0F - var20 * 0.8F, 36.0F + var20 * 0.7F, 234.0F + var20 * 0.8F, 290.0F, IntroUi.mix(-1844798, -9741762, var20 * 0.14F));
         }

         this.half(var1, var17 && var18 && !var19 ? this.from : this.spread, true);
         if (var4 < 180.0F) {
            var1.rect(86.0F, 36.0F, 234.0F, 290.0F, PaperUi.a(1708554, 0.34F * Mth.sin(var4 * (float) (Math.PI / 180.0))));
         }

         PaperUi.pop(var1);
      }

      if (var17) {
         if (var18) {
            if (var16 < 90.0F) {
               this.leaf(var1, this.from, false, var16);
            } else if (!var19) {
               this.leaf(var1, this.spread, true, 180.0F - var16);
            } else {
               this.blank(var1, true, 180.0F - var16);
            }
         } else if (var16 >= 90.0F) {
            this.leaf(var1, this.spread, false, 180.0F - var16);
         } else if (!var19) {
            this.leaf(var1, this.from, true, var16);
         } else {
            this.blank(var1, true, var16);
         }
      }

      PaperUi.pop(var1);
      var1.alpha = var2;
      PaperUi.hint(var1, 320.0F, 339.0F, "Esc", "закрыть");
      var1.alpha = 1.0F;
   }

   private void blank(FLPVPixelCanvas var1, boolean var2, float var3) {
      float var4 = var1.alpha;
      var1.alpha = var4 * Mth.clamp(var3 / 40.0F, 0.0F, 1.0F);
      PaperUi.push(var1, 320.0F, 181.0F, Math.max(0.004F, Mth.cos(var3 * (float) (Math.PI / 180.0))), 1.0F, 0.0F);
      PaperUi.sheet(var1, var2 ? 86.0F : 320.0F, 36.0F, 234.0F, 290.0F, var2 ? 1 : -1);
      PaperUi.pop(var1);
      var1.alpha = var4;
   }

   protected void coverText(FLPVPixelCanvas var1, String[] var2, String var3, String var4, String var5) {
      int var6 = -2508937;
      PaperUi.box(var1, 334.0F, 45.0F, 212.0F, 272.0F, 3.0F, PaperUi.thin(var1), PaperUi.a(var6, 0.55F), 0);
      PaperUi.seal(var1, 440.0F, 135.0F, 36.0F, 0.0F, var6, var4, var5, 1.0F);

      for (int var7 = 0; var7 < var2.length; var7++) {
         var1.text(var2[var7], 320.0F, 195.0F + var7 * 20, 240.0F, 20.0F, FLPVPixelCanvas.Align.CENTER, 15.0F, var6);
      }

      var1.text(var3, 320.0F, 201.0F + var2.length * 20, 240.0F, 12.0F, FLPVPixelCanvas.Align.CENTER, 7.2F, PaperUi.a(var6, 0.8F));
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (this.closeKey(var1)) {
         this.close();
         return true;
      } else {
         return super.keyPressed(var1, var2, var3);
      }
   }

   protected boolean closeKey(int var1) {
      return var1 == 256 || var1 == 89 || var1 == 80;
   }

   protected static void click() {
      PaperUi.sound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.25F, 0.25F);
   }

   public record Mark(String text, int color, int spread, Runnable run) {
   }
}
