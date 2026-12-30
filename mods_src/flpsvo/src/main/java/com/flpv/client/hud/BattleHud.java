package com.flpv.client.hud;

import com.flpv.client.ui.FLPVUi;
import com.flpv.client.ui.MineText;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

public final class BattleHud {
   public static final int EDGE = 8;
   public static final int PLATE_W = 122;
   public static final int PLATE_H = 34;
   public static final int SLOT = 22;
   public static final int SLOTS_W = 198;
   public static final int LIFT = 28;
   public static final int WHITE = -1;
   public static final int DIM = -3094857;
   public static final int SAND = -2307672;
   public static final int RED = -46532;
   public static final int PANEL = -1274082037;
   public static final int BORDER = 620756991;
   public static final int TOP_LINE = -385875969;
   public static final int TRACK = 956301311;
   public static final int SIDE_RED = -1947074;
   public static final int SIDE_BLUE = -11233568;
   public static final float BIG = 10.0F;
   public static final float SMALL = 7.0F;

   private BattleHud() {
   }

   public static int unit() {
      Window var0 = Minecraft.getInstance().getWindow();
      int var1 = Math.min(Math.round(var0.getHeight() / 360.0F), var0.getWidth() / 470);
      int var2 = Math.round(var0.getHeight() / 540.0F);
      return Math.max(1, Math.min(Math.max((int)var0.getGuiScale(), var2), Math.max(2, var1)));
   }

   public static int width() {
      return Minecraft.getInstance().getWindow().getWidth() / unit();
   }

   public static int height() {
      return Minecraft.getInstance().getWindow().getHeight() / unit();
   }

   public static float toGui() {
      return (float)(unit() / Minecraft.getInstance().getWindow().getGuiScale());
   }

   public static void push(GuiGraphics var0) {
      float var1 = toGui();
      var0.pose().pushPose();
      var0.pose().scale(var1, var1, 1.0F);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
   }

   public static void pop(GuiGraphics var0) {
      var0.pose().popPose();
   }

   public static int compassY(int var0) {
      return height() - 8 - 12 - var0;
   }

   public static int compassGuiY(int var0) {
      return Math.max(8, Math.round(compassY(var0) * toGui()));
   }

   public static void plate(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      FLPVUi.drawRoundedRect(var0, var1, var2, var3, var4, -1274082037);
      FLPVUi.drawRoundedOutline(var0, var1, var2, var3, var4, var6);
      var0.fill(var1 + 6, var2, var1 + var3 - 6, var2 + 1, var5);
   }

   public static void plate(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6, float var7) {
      FLPVUi.drawRoundedRect(var0, var1, var2, var3, var4, fade(-1274082037, var7));
      FLPVUi.drawRoundedOutline(var0, var1, var2, var3, var4, var6);
      var0.fill(var1 + 6, var2, var1 + var3 - 6, var2 + 1, var5);
   }

   public static void plate(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      plate(var0, var1, var2, var3, var4, -385875969, 620756991);
   }

   public static float smallDrop() {
      return MineText.caps(10.0F, unit()) - MineText.caps(7.0F, unit());
   }

   public static int width(String var0) {
      return Math.round(MineText.width(var0, 10.0F, unit()));
   }

   public static int smallWidth(String var0) {
      return Math.round(MineText.width(var0, 7.0F, unit()));
   }

   public static void text(GuiGraphics var0, String var1, float var2, float var3, int var4, boolean var5) {
      MineText.draw(var0, var1, var2, var3, 10.0F, unit(), var4, var5 || light(var4));
   }

   public static void centered(GuiGraphics var0, String var1, float var2, float var3, int var4, boolean var5) {
      text(var0, var1, var2 - MineText.width(var1, 10.0F, unit()) / 2.0F, var3, var4, var5);
   }

   public static void small(GuiGraphics var0, String var1, float var2, float var3, int var4, boolean var5) {
      MineText.draw(var0, var1, var2, var3, 7.0F, unit(), var4, var5 || light(var4));
   }

   private static boolean light(int var0) {
      return (var0 >> 16 & 0xFF) + (var0 >> 8 & 0xFF) + (var0 & 0xFF) > 180;
   }

   public static String fit(String var0, int var1) {
      return MineText.fit(var0, 10.0F, unit(), var1);
   }

   public static String sentence(String var0) {
      if (var0 != null && var0.length() >= 2 && var0.equals(var0.toUpperCase(Locale.ROOT))) {
         return var0.charAt(0) + var0.substring(1).toLowerCase(Locale.ROOT);
      } else {
         return var0 == null ? "" : var0;
      }
   }

   public static int fade(int var0, float var1) {
      return var0 & 16777215 | Math.round((var0 >>> 24) * Math.max(0.0F, Math.min(1.0F, var1))) << 24;
   }

   public static void slots(Minecraft var0, GuiGraphics var1, float var2) {
      if (var0.player != null && !(var2 <= 0.0F)) {
         float var3 = 1.0F - (float)Math.pow(1.0 - var2, 5.0);
         push(var1);

         try {
            int var4 = (width() - 198) / 2;
            int var5 = height() - 8 - 22 + (int)((1.0F - var3) * 40.0F);
            int var6 = var0.player.getInventory().selected;
            RenderSystem.disableDepthTest();
            var1.fill(var4, var5, var4 + 198, var5 + 22, fade(-1274082037, var2));

            for (int var7 = 1; var7 < 9; var7++) {
               var1.fill(var4 + var7 * 22, var5 + 2, var4 + var7 * 22 + 1, var5 + 22 - 2, fade(486539263, var2));
            }

            int var13 = var4 + var6 * 22;
            var1.fill(var13, var5, var13 + 22, var5 + 22, fade(587202559, var2));
            FLPVUi.outline(var1, var13, var5, 22, 22, fade(-1, var2));
            RenderSystem.enableDepthTest();

            for (int var8 = 0; var8 < 9; var8++) {
               ItemStack var9 = var0.player.getInventory().getItem(var8);
               if (!var9.isEmpty()) {
                  RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var2);
                  var1.renderItem(var9, var4 + var8 * 22 + 3, var5 + 3);
                  var1.renderItemDecorations(var0.font, var9, var4 + var8 * 22 + 3, var5 + 3, "");
                  RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
               }
            }

            RenderSystem.disableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();

            for (int var14 = 0; var14 < 9; var14++) {
               small(var1, String.valueOf(var14 + 1), var4 + var14 * 22 + 3, var5 + 3, fade(var14 == var6 ? -1 : -1194277193, var2), true);
               int var15 = var0.player.getInventory().getItem(var14).getCount();
               if (var15 > 1) {
                  small(var1, String.valueOf(var15), var4 + var14 * 22 + 20 - smallWidth(String.valueOf(var15)), var5 + 14, fade(-1, var2), true);
               }
            }

            RenderSystem.enableDepthTest();
         } finally {
            pop(var1);
         }
      }
   }
}
