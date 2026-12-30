package com.flpv.client.hud;

import com.flpv.client.ui.FLPVFrameUi;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.mojang.blaze3d.platform.Window;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class BodyCardHud {
   static final String[] ICON_PACK = new String[]{
      "...#####...",
      "..##...##..",
      ".#########.",
      "###########",
      "##.......##",
      "###########",
      "##.#####.##",
      "##.#...#.##",
      "##.#####.##",
      "##.......##",
      ".#########."
   };
   static final String[] ICON_LIFT = new String[]{
      "....###....", "....###....", "....###....", "###########", "###########", "###########", "....###....", "....###....", "....###...."
   };
   static final float H = 32.0F;
   static final float TILE = 24.0F;
   static final float KEY_H = 10.0F;

   private BodyCardHud() {
   }

   static float scale(Minecraft var0) {
      return Math.max(2.0F, (float)Math.round(var0.getWindow().getHeight() / 440.0F));
   }

   static void frame(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, String[] var5, int var6, float var7) {
      FLPVMilUi.plate(var0, var1, var2, var3, var4, 2, FLPVMilUi.TONE_PANEL);
      float var8 = 0.75F + 0.25F * (float)Math.sin(System.currentTimeMillis() % 1600L / 1600.0 * Math.PI * 2.0);
      FLPVMilUi.plate(var0, var1 + 4.0F, var2 + 4.0F, 24.0F, 24.0F, 1, FLPVMilUi.TONE_TRACK);
      var0.rect(var1 + 4.0F, var2 + 4.0F + 24.0F - 1.0F, 24.0F, 1.0F, var6);
      FLPVMilUi.icon(
         var0,
         var5,
         var1 + 4.0F + (24.0F - FLPVMilUi.iconW(var5)) / 2.0F,
         var2 + 4.0F + (24.0F - FLPVMilUi.iconH(var5)) / 2.0F,
         FLPVPixelCanvas.mix(-7634833, var6, var8)
      );
      if (var7 > 0.0F) {
         var0.rect(var1 + 2.0F, var2 + var4 - 1.0F, (var3 - 4.0F) * Math.min(1.0F, var7), 1.0F, var6);
      }
   }

   static float key(FLPVPixelCanvas var0, float var1, float var2, String var3, String var4, int var5, boolean var6) {
      float var7 = 4.6F;
      float var8 = var0.textWidth(var3, var7) + 6.0F;
      if (var6) {
         var8 = FLPVMilUi.keyCap(var0, var1, var2, 10.0F, var3, var7, var5);
         var0.text(var4, var1 + var8 + 3.0F, var2, 10.0F, 5.0F, -3094857);
      }

      return var8 + 3.0F + var0.textWidth(var4, 5.0F);
   }

   public static void loot(GuiGraphics var0, Minecraft var1, int var2, int var3, float var4, String var5) {
      Window var6 = var1.getWindow();
      double var7 = var6.getGuiScale();
      float var9 = scale(var1);
      FLPVPixelCanvas var10 = FLPVPixelCanvas.anchored(var0, 0, 0, 1, 1, var9);
      String var11 = var5 != null && !var5.isBlank() ? var5.toUpperCase(Locale.ROOT) : "УБИТЫЙ";
      float var12 = key(var10, 0.0F, 0.0F, "H", "ОБЛУТАТЬ", 0, false) + 7.0F + key(var10, 0.0F, 0.0F, "SHIFT+ПКМ", "ТАЩИТЬ", 0, false);
      float var13 = var10.textWidth("ТЕЛО", 4.4F) + 5.0F + var10.textWidth(var11, 6.0F);
      int var14 = Math.round(34.0F + Math.max(var12, var13) + 7.0F);
      int var15 = Math.round(32.0F);
      int var16 = (int)Math.round(var2 * var7 - var14 * var9 / 2.0);
      int var17 = (int)Math.round(var3 * var7 - var15 * var9 - 10.0F * var9 + (1.0F - var4) * 5.0F * var9);
      var16 = Math.max(4, Math.min(var6.getWidth() - Math.round(var14 * var9) - 4, var16));
      var17 = Math.max(4, Math.min(var6.getHeight() - Math.round(var15 * var9) - 4, var17));
      FLPVPixelCanvas var18 = FLPVPixelCanvas.anchored(var0, var16, var17, var14, var15, var9);
      var18.alpha = var4;
      var18.begin();
      FLPVFrameUi.raise(var18);

      try {
         frame(var18, 0.0F, 0.0F, var14, var15, ICON_PACK, -2307672, var4);
         float var19 = 33.0F;
         var18.text("ТЕЛО", var19, 5.0F, 9.0F, 4.4F, -7634833);
         var18.text(var11, var19 + var18.textWidth("ТЕЛО", 4.4F) + 5.0F, 4.0F, 10.0F, 6.0F, -3094857);
         float var20 = var19 + key(var18, var19, 17.0F, "H", "ОБЛУТАТЬ", -2307672, true) + 7.0F;
         key(var18, var20, 17.0F, "SHIFT+ПКМ", "ТАЩИТЬ", -2307672, true);
      } finally {
         var18.end();
      }
   }

   static void pulse(FLPVPixelCanvas var0, float var1, float var2, float var3, float var4, int var5, double var6) {
      int var8 = (int)(var3 / 2.0F);
      byte var9 = 26;
      double var10 = System.currentTimeMillis() % 100000L / 1000.0 * var6 * var9;
      float var12 = var2 + var4 * 0.6F;
      float var13 = var12;

      for (int var14 = 0; var14 < var8; var14++) {
         int var15 = (int)Math.floorMod((long)Math.floor(var14 + var10), (long)var9);

         float var16 = switch (var15) {
            case 6 -> 0.12F;
            default -> 0.0F;
            case 9 -> -0.18F;
            case 10 -> 0.55F;
            case 11 -> -0.35F;
            case 15 -> 0.2F;
            case 16 -> 0.16F;
         };
         float var17 = var12 - var16 * var4;
         float var18 = Math.min(var17, var13);
         float var19 = Math.max(var17, var13);
         var0.rect(var1 + var14 * 2.0F, var18, 2.0F, var19 - var18 + 1.0F, FLPVPixelCanvas.withAlpha(var5, 0.25F + 0.75F * var14 / var8));
         var13 = var17;
      }
   }
}
