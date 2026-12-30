package com.flpv.client.gui.rp.paper;

import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.UiFont;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public abstract class PaperScreen extends Screen {
   private final List<PaperScreen.Zone> zones = new ArrayList<>();
   private List<PaperScreen.Zone> pressed = List.of();
   private Runnable after;
   protected long opened;
   protected long closing;
   protected float mx;
   protected float my;
   private String tip;

   protected PaperScreen(String var1) {
      super(Component.literal(var1));
   }

   protected abstract long openMs();

   protected long closeMs() {
      return 280L;
   }

   protected abstract void paint(FLPVPixelCanvas var1, float var2);

   protected void gone() {
      super.onClose();
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void init() {
      super.init();
      if (this.opened == 0L) {
         this.opened = System.currentTimeMillis();
         PaperUi.sound(SoundEvents.BOOK_PAGE_TURN, 0.75F, 0.8F);
      }
   }

   public void close() {
      this.close(null);
   }

   protected void close(Runnable var1) {
      if (this.closing == 0L) {
         this.closing = System.currentTimeMillis();
         this.after = var1;
         PaperUi.sound(SoundEvents.BOOK_PUT, 1.0F, 0.6F);
      }
   }

   protected boolean settled() {
      return this.closing == 0L && System.currentTimeMillis() - this.opened >= this.openMs();
   }

   protected boolean zone(float var1, float var2, float var3, float var4, Runnable var5) {
      this.zones.add(new PaperScreen.Zone(var1, var2, var3, var4, var5));
      return this.over(var1, var2, var3, var4);
   }

   protected boolean over(float var1, float var2, float var3, float var4) {
      return this.mx >= var1 && this.mx < var1 + var3 && this.my >= var2 && this.my < var2 + var4;
   }

   protected void tip(String var1) {
      this.tip = var1;
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      long var5 = System.currentTimeMillis();
      float var7 = PaperUi.part(this.opened, 0L, this.openMs());
      float var8 = PaperUi.part(this.opened, 0L, 180L);
      if (this.closing != 0L) {
         float var9 = PaperUi.part(this.closing, 0L, this.closeMs());
         if (var9 >= 1.0F) {
            if (this.after != null) {
               this.after.run();
            } else {
               this.gone();
            }

            return;
         }

         var7 = Math.min(var7, 1.0F - var9);
         if (this.after == null) {
            var8 = Math.min(var8, 1.0F - var9);
         }
      }

      FLPVPixelCanvas var19 = PaperUi.canvas(var1);
      boolean var10 = this.settled() && this.still();
      this.mx = var10 ? (float)var19.toDesignX(var2) : -9999.0F;
      this.my = var10 ? (float)var19.toDesignY(var3) : -9999.0F;
      this.zones.clear();
      this.tip = null;
      UiFont.enterCaps();

      try {
         var19.begin();
         var19.alpha = 1.0F;
         var1.fill(0, 0, var19.fbW, var19.fbH, PaperUi.a(723207, 0.72F * var8));
         this.paint(var19, var7);
         if (this.tip != null) {
            var1.pose().pushPose();
            var1.pose().translate(0.0F, 0.0F, 300.0F);
            List<String> var11 = PaperUi.wrap(var19, this.tip, 6.4F, 190.0F, 4);
            float var12 = 0.0F;

            for (String var14 : var11) {
               var12 = Math.max(var12, var19.textWidth(var14, 6.4F));
            }

            float var20 = Math.min(this.mx + 8.0F, 640.0F - var12 - 12.0F);
            float var21 = Math.min(this.my + 6.0F, (float)(360 - var11.size() * 9 - 8));
            PaperUi.box(var19, var20, var21, var12 + 10.0F, var11.size() * 9 + 6, 2.0F, PaperUi.thin(var19), -10858944, -200143092);

            for (int var15 = 0; var15 < var11.size(); var15++) {
               var19.text((String)var11.get(var15), var20 + 5.0F, var21 + 3.0F + var15 * 9, 9.0F, 6.4F, -923173);
            }

            var1.pose().popPose();
         }

         var19.end();
      } finally {
         UiFont.exitCaps();
      }

      this.pressed = new ArrayList<>(this.zones);
      this.over(var1, var2, var3);
   }

   protected void over(GuiGraphics var1, int var2, int var3) {
   }

   protected boolean still() {
      return true;
   }

   protected abstract boolean inside(float var1, float var2);

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (this.settled() && this.still()) {
         FLPVPixelCanvas var6 = PaperUi.canvas(null);
         float var7 = (float)var6.toDesignX(var1);
         float var8 = (float)var6.toDesignY(var3);
         this.unfocus();

         for (PaperScreen.Zone var10 : this.pressed) {
            if (!(var7 < var10.x) && !(var7 >= var10.x + var10.w) && !(var8 < var10.y) && !(var8 >= var10.y + var10.h)) {
               var10.run.run();
               return true;
            }
         }

         if (!this.inside(var7, var8)) {
            this.close();
         }

         return true;
      } else {
         return true;
      }
   }

   protected void unfocus() {
   }

   public void pressForTests(float var1, float var2) {
      FLPVPixelCanvas var3 = PaperUi.canvas(null);
      double var4 = Minecraft.getInstance().getWindow().getGuiScale();
      this.mouseClicked((var3.originX + var1 * var3.k) / var4, (var3.originY + var2 * var3.k) / var4, 0);
   }

   private record Zone(float x, float y, float w, float h, Runnable run) {
   }
}
