package com.flpv.client.hud;

import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVUi;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public final class FLPVHandsHud {
   public static final int MAIN_HAND = 0;
   public static final int OFF_HAND = 1;
   public static final int CRATE = 2;
   public static final int USING = 3;
   private static final int PANEL = -435221237;
   private static final int LINE = -385875969;
   private static final int TEXT = -1;
   private static final int MUTED = -5596024;
   private static final int DANGER = -1096636;
   private static final int WARN = -680437;
   private static final int SLOT = -14936045;
   private static final long SHOW_MS = 2800L;
   private static final long IN_MS = 240L;
   private static final long OUT_MS = 380L;
   private static final long SHAKE_MS = 460L;
   private static final int W = 236;
   private static final int H = 62;
   private static int kind = -1;
   private static ItemStack stack = ItemStack.EMPTY;
   private static long shownAt;
   private static long shakeAt;

   private FLPVHandsHud() {
   }

   public static boolean checkAndShow(Minecraft var0) {
      if (var0.player == null) {
         return false;
      } else {
         if (FLPVNpcPlateHud.carriedCrate(var0) != null) {
            show(2, ItemStack.EMPTY);
         } else if (!var0.player.getMainHandItem().isEmpty()) {
            show(0, var0.player.getMainHandItem());
         } else if (!var0.player.getOffhandItem().isEmpty()) {
            show(1, var0.player.getOffhandItem());
         } else {
            if (!var0.player.isUsingItem()) {
               return false;
            }

            show(3, var0.player.getUseItem());
         }

         return true;
      }
   }

   public static void show(int var0, ItemStack var1) {
      long var2 = System.currentTimeMillis();
      boolean var4 = active(var2);
      kind = Mth.clamp(var0, 0, 3);
      stack = var1 == null ? ItemStack.EMPTY : var1.copy();
      shownAt = var4 ? var2 - 240L : var2;
      shakeAt = var2;
   }

   public static boolean active() {
      return active(System.currentTimeMillis());
   }

   private static boolean active(long var0) {
      return kind >= 0 && shownAt > 0L && var0 - shownAt < 2800L;
   }

   private static String headline() {
      return "РУКИ ЗАНЯТЫ";
   }

   private static String what() {
      return switch (kind) {
         case 2 -> "Ящик с грузом";
         case 3 -> stack.isEmpty() ? "Предмет в использовании" : stack.getHoverName().getString();
         default -> stack.isEmpty() ? "Предмет в руке" : stack.getHoverName().getString();
      };
   }

   private static String how() {
      return switch (kind) {
         case 1 -> "Убери предмет из второй руки";
         case 2 -> "Поставь ящик: Shift + ПКМ";
         case 3 -> "Закончи использование предмета";
         default -> "Убери предмет из руки";
      };
   }

   public static void render(Minecraft var0, GuiGraphics var1, int var2, int var3) {
      long var4 = System.currentTimeMillis();
      if (active(var4)) {
         long var6 = var4 - shownAt;
         float var8 = easeOutCubic(Math.min(1.0F, (float)var6 / 240.0F));
         float var9 = Math.min(1.0F, (float)(2800L - var6) / 380.0F);
         float var10 = Math.min(var8, Math.max(0.0F, var9));
         if (!(var10 <= 0.01F)) {
            long var11 = var4 - shakeAt;
            float var13 = var11 < 460L ? 1.0F - (float)var11 / 460.0F : 0.0F;
            int var14 = Math.round(Mth.sin((float)var11 / 20.0F * 3.1F) * 5.0F * var13 * var13);
            int var15 = var2 / 2 - 118 + var14;
            int var16 = (int)(var3 * 0.31F) - Math.round((1.0F - var8) * 10.0F);
            if (FLPVAreaHud.warning()) {
               var16 = (int)(var3 * 0.24F) + 90;
            }

            float var17 = 0.7F + 0.3F * Mth.sin((float)var4 / 150.0F);
            PoseStack var18 = var1.pose();
            var18.pushPose();
            var18.translate(var15 + 118.0F, var16 + 31.0F, 0.0F);
            var18.scale(0.68F, 0.68F, 1.0F);
            var18.translate(-(var15 + 118.0F), -(var16 + 31.0F), 0.0F);
            FLPVUi.drawRoundedRect(var1, var15, var16, 236, 62, withAlpha(-435221237, var10));
            var1.fill(var15 + 6, var16, var15 + 236 - 6, var16 + 1, withAlpha(-385875969, var10));
            FLPVUi.drawRoundedOutline(var1, var15, var16, 236, 62, withAlpha(-1096636, var10 * (0.45F + 0.25F * var17)));
            var1.fill(var15 + 1, var16 + 3, var15 + 4, var16 + 62 - 7, withAlpha(-1096636, var10));
            int var19 = var15 + 12;
            int var20 = var16 + 9;
            byte var21 = 40;
            FLPVUi.drawRoundedRect(var1, var19, var20, var21, var21, withAlpha(-14936045, var10));
            FLPVUi.drawRoundedOutline(var1, var19, var20, var21, var21, withAlpha(-680437, var10 * 0.6F));
            if (kind == 2) {
               drawCrate(var1, var19 + var21 / 2, var20 + var21 / 2, var10);
            } else if (!stack.isEmpty()) {
               var18.pushPose();
               var18.translate(var19 + 4, var20 + 4, 0.0F);
               var18.scale(2.0F, 2.0F, 1.0F);
               var1.renderItem(stack, 0, 0);
               var18.popPose();
            } else {
               drawHand(var1, var19 + var21 / 2, var20 + var21 / 2, var10);
            }

            int var22 = var19 + var21 - 7;
            int var23 = var20 + var21 - 7;
            FLPVUi.drawRoundedRect(var1, var22 - 8, var23 - 8, 16, 16, withAlpha(-15790837, var10));
            FLPVUi.drawRoundedRect(var1, var22 - 7, var23 - 7, 14, 14, withAlpha(-1096636, var10 * (0.8F + 0.2F * var17)));
            drawCross(var1, var22, var23, 3, withAlpha(-1, var10));
            float var24 = var19 + var21 + 14;
            FLPVFont var25 = FLPVFont.getNoAA(11.0F);
            FLPVFont var26 = FLPVFont.getNoAA(8.5F);
            FLPVFont var27 = FLPVFont.getNoAA(7.5F);
            var25.drawWithShadow(var18, headline(), var24, var16 + 9, withAlpha(-680437, var10));
            float var28 = var15 + 236 - 10 - var24;
            var26.drawWithShadow(var18, fit(var26, what(), var28), var24, var16 + 24, withAlpha(-1, var10));
            var27.drawWithShadow(var18, fit(var27, how(), var28), var24, var16 + 38, withAlpha(-5596024, var10));
            int var29 = var15 + 12;
            short var30 = 212;
            int var31 = var16 + 62 - 9;
            var1.fill(var29, var31, var29 + var30, var31 + 3, withAlpha(-14935788, var10));
            int var32 = Math.round(var30 * Mth.clamp(1.0F - (float)var6 / 2800.0F, 0.0F, 1.0F));
            var1.fill(var29, var31, var29 + var32, var31 + 3, withAlpha(-1096636, var10));
            var18.popPose();
         }
      }
   }

   private static String fit(FLPVFont var0, String var1, float var2) {
      if (var0.getWidth(var1) <= var2) {
         return var1;
      } else {
         String var3 = var1;

         while (var3.length() > 1 && var0.getWidth(var3 + "…") > var2) {
            var3 = var3.substring(0, var3.length() - 1);
         }

         return var3 + "…";
      }
   }

   private static void drawCrate(GuiGraphics var0, int var1, int var2, float var3) {
      byte var4 = 28;
      byte var5 = 22;
      int var6 = var1 - var4 / 2;
      int var7 = var2 - var5 / 2 + 1;
      var0.fill(var6, var7, var6 + var4, var7 + var5, withAlpha(-7644629, var3));
      var0.fill(var6, var7, var6 + var4, var7 + 4, withAlpha(-5211585, var3));
      var0.fill(var6, var7 + 4, var6 + var4, var7 + 5, withAlpha(-11915500, var3));
      var0.fill(var6 + 5, var7, var6 + 8, var7 + var5, withAlpha(-11915500, var3));
      var0.fill(var6 + var4 - 8, var7, var6 + var4 - 5, var7 + var5, withAlpha(-11915500, var3));
      var0.fill(var6, var7 + var5 - 1, var6 + var4, var7 + var5, withAlpha(-13755124, var3));
      FLPVUi.drawRoundedOutline(var0, var6, var7, var4, var5, withAlpha(-13755124, var3));
   }

   private static void drawHand(GuiGraphics var0, int var1, int var2, float var3) {
      String[] var4 = new String[]{
         "..#.#.#....", "..#.#.#.#..", ".##.#.#.##.", ".##.#.#.##.", ".#########.", ".#########.", ".#########.", "..#######..", "...#####...", "...#####..."
      };
      byte var5 = 2;
      int var6 = var1 - 11 * var5 / 2;
      int var7 = var2 - var4.length * var5 / 2;

      for (int var8 = 0; var8 < var4.length; var8++) {
         for (int var9 = 0; var9 < var4[var8].length(); var9++) {
            if (var4[var8].charAt(var9) == '#') {
               var0.fill(var6 + var9 * var5, var7 + var8 * var5, var6 + var9 * var5 + var5, var7 + var8 * var5 + var5, withAlpha(-1717848, var3));
            }
         }
      }
   }

   private static void drawCross(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      for (int var5 = -var3; var5 <= var3; var5++) {
         var0.fill(var1 + var5, var2 + var5, var1 + var5 + 1, var2 + var5 + 1, var4);
         var0.fill(var1 + var5, var2 - var5, var1 + var5 + 1, var2 - var5 + 1, var4);
         var0.fill(var1 + var5 + 1, var2 + var5, var1 + var5 + 2, var2 + var5 + 1, var4);
         var0.fill(var1 + var5 + 1, var2 - var5, var1 + var5 + 2, var2 - var5 + 1, var4);
      }
   }

   private static float easeOutCubic(float var0) {
      float var1 = 1.0F - var0;
      return 1.0F - var1 * var1 * var1;
   }

   private static int withAlpha(int var0, float var1) {
      int var2 = Mth.clamp(Math.round((var0 >>> 24 & 0xFF) * var1), 0, 255);
      return var2 << 24 | var0 & 16777215;
   }
}
