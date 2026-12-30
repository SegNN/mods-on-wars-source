package com.flpv.client.gui;

import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

public class FLPVChangeTeamScreen extends Screen {
   private static volatile int[] counts = new int[]{0, 0, 0, 0};
   private static volatile boolean blueClosed;
   private static volatile boolean redClosed;
   private static volatile boolean known;
   private final String target;
   private final boolean blue;
   private final int reward;
   private final String rankBefore;
   private final String rankAfter;
   private static final int DW = 280;
   private static final int DH = 150;
   private static final float BTN_W = 110.0F;
   private static final float BTN_H = 18.0F;
   private static final float BTN_Y = 124.0F;
   private long openedAt;

   private FLPVChangeTeamScreen(String var1, boolean var2, int var3, String var4, String var5) {
      super(Component.literal("Смена стороны"));
      this.target = var1;
      this.blue = var2;
      this.reward = var3;
      this.rankBefore = var4;
      this.rankAfter = var5;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         int var2 = var1.readVarInt();
         int var3 = var1.readVarInt();
         boolean var4 = var1.readBoolean();
         int var5 = var1.readVarInt();
         int var6 = var1.readVarInt();
         boolean var7 = var1.readBoolean();
         counts = new int[]{var2, var3, var5, var6};
         blueClosed = var4;
         redClosed = var7;
         known = true;
      } else if (var0 == 2) {
         String var8 = var1.readUtf(40);
         boolean var9 = var1.readBoolean();
         int var10 = var1.readVarInt();
         String var11 = var1.readUtf(40);
         String var12 = var1.readUtf(40);
         Minecraft.getInstance().setScreen(new FLPVChangeTeamScreen(var8, var9, var10, var11, var12));
      }
   }

   public static void ask() {
      AppsClient.send("side", 1);
   }

   public static boolean known() {
      return known;
   }

   public static int[] of(boolean var0) {
      int[] var1 = counts;
      return var0 ? new int[]{var1[0], var1[1]} : new int[]{var1[2], var1[3]};
   }

   public static boolean closed(boolean var0) {
      return var0 ? blueClosed : redClosed;
   }

   protected void init() {
      this.openedAt = System.currentTimeMillis();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private List<String> wrap(FLPVPixelCanvas var1, String var2, float var3, float var4) {
      ArrayList var5 = new ArrayList();
      StringBuilder var6 = new StringBuilder();

      for (String var10 : var2.split(" ")) {
         String var11 = var6.length() == 0 ? var10 : var6 + " " + var10;
         if (var1.textWidth(var11, var3) > var4 && var6.length() > 0) {
            var5.add(var6.toString());
            var6 = new StringBuilder(var10);
         } else {
            var6 = new StringBuilder(var11);
         }
      }

      if (var6.length() > 0) {
         var5.add(var6.toString());
      }

      return var5;
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      float var5 = Math.min(1.0F, (float)(System.currentTimeMillis() - this.openedAt) / 160.0F);
      var1.fill(0, 0, this.width, this.height, Math.round(160.0F * var5) << 24 | 657415);
      FLPVPixelCanvas var6 = FLPVPixelCanvas.ofHalf(var1, 280, 150, 0.58, 0.5);
      var6.alpha = var5;
      var6.begin();

      try {
         int var7 = this.blue ? -12674049 : -1687492;
         FLPVMilUi.plate(var6, 0.0F, 0.0F, 280.0F, 150.0F, 3, FLPVMilUi.TONE_PANEL);
         var6.rect(6.0F, 6.0F, 3.0F, 18.0F, var7);
         var6.text("СМЕНА СТОРОНЫ", 14.0F, 6.0F, 11.0F, 7.0F, -3094857);
         var6.text("ПЕРЕХОД В «" + this.target.toUpperCase(Locale.ROOT) + "»", 14.0F, 16.0F, 8.0F, 4.6F, var7);
         var6.hLine(6.0F, 29.0F, 268.0F, -14146272);
         String[][] var8 = new String[][]{
            {"Если вы смените сторону, сменить её обратно будет нельзя.", "-37024"},
            {
                  this.reward > 0
                     ? "Вы получите " + this.reward + " $ за добровольный переход в другую фракцию."
                     : "Новобранцу награда за переход не положена (она — со звания «Рядовой»).",
                  (this.reward > 0 ? -8529089 : -7634833) + ""
            },
            {
                  this.rankBefore.equals(this.rankAfter)
                     ? "Звание не меняется: " + this.rankBefore + "."
                     : "Звание будет повышено на 1: " + this.rankBefore + " → " + this.rankAfter + ".",
                  "-2307672"
            },
            {"Подразделение, отряд и должности снимаются, вы появитесь на базе новой стороны.", "-7634833"}
         };
         float var9 = 35.0F;

         for (String[] var13 : var8) {
            for (String var15 : this.wrap(var6, var13[0], 5.0F, 252.0F)) {
               var6.text(var15, 14.0F, var9, 252.0F, 9.0F, FLPVPixelCanvas.Align.LEFT, 5.0F, Integer.parseInt(var13[1]));
               var9 += 9.0F;
            }

            var9 += 2.0F;
         }

         this.button(var6, var2, var3, 14.0F, "ПЕРЕЙТИ", var7);
         this.button(var6, var2, var3, 156.0F, "ОТМЕНА", -11976653);
      } finally {
         var6.end();
      }
   }

   private void button(FLPVPixelCanvas var1, int var2, int var3, float var4, String var5, int var6) {
      boolean var7 = var1.hit(var2, var3, var4, 124.0F, 110.0F, 18.0F);
      FLPVMilUi.plate(var1, var4, 124.0F, 110.0F, 18.0F, 2, var7 ? FLPVMilUi.toneOf(FLPVPixelCanvas.mix(var6, -1, 0.15F)) : FLPVMilUi.toneOf(var6));
      var1.text(var5, var4, 124.0F, 110.0F, 18.0F, FLPVPixelCanvas.Align.CENTER, 5.6F, -1);
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 != 0) {
         return super.mouseClicked(var1, var3, var5);
      } else {
         FLPVPixelCanvas var6 = FLPVPixelCanvas.forInputHalf(280, 150, 0.58, 0.5);
         if (var6.hit(var1, var3, 14.0F, 124.0F, 110.0F, 18.0F)) {
            FLPVMenusDesign.playClickSound();
            AppsClient.send("side", 2);
            this.onClose();
            return true;
         } else if (var6.hit(var1, var3, 156.0F, 124.0F, 110.0F, 18.0F)) {
            this.onClose();
            return true;
         } else {
            return true;
         }
      }
   }
}
