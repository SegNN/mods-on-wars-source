package com.flpv.client.hud;

import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVUi;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

public final class FLPVAreaHud {
   private static final String[] TITLES = new String[]{
      "ЗОНА БАЗЫ", "ЗОНА КПП", "НЕПРОХОДИМАЯ ЗОНА", "СДАЧА ЯЩИКОВ И ПОСТАВОК", "НЕЙТРАЛЬНАЯ ЗОНА", "ЗОНА ЗАВОДА"
   };
   private static final String[] TEAMS = new String[]{"РОССИЯ", "НАТО"};
   private static final int[] TEAM_COLORS = new int[]{-1096636, -13058568};
   private static final int PANEL = -435221237;
   private static final int LINE = -385875969;
   private static final int TEXT = -1;
   private static final int MUTED = -5596024;
   private static final int DANGER = -1096636;
   private static final int WARN = -680437;
   private static final long ENTER_MS = 3200L;
   private static final long WARN_STALE_MS = 3500L;
   private static int enterKind = -1;
   private static int enterTeam = -1;
   private static String enterLabel = "";
   private static String warnLabel = "";
   private static long enterAt;
   private static int warnKind = -1;
   private static int warnTeam = -1;
   private static int warnLeft;
   private static int warnTotal;
   private static long warnAt;

   private FLPVAreaHud() {
   }

   public static void accept(int var0, int var1, int var2, int var3, int var4) {
      accept(var0, var1, var2, var3, var4, "");
   }

   public static void accept(int var0, int var1, int var2, int var3, int var4, String var5) {
      long var6 = System.currentTimeMillis();
      String var8 = var5 == null ? "" : var5;
      switch (var0) {
         case 1:
            enterKind = var1;
            enterTeam = var2;
            enterLabel = var8;
            enterAt = var6;
            break;
         case 2:
            warnKind = var1;
            warnTeam = var2;
            warnLabel = var8;
            warnLeft = var3;
            warnTotal = Math.max(1, var4);
            warnAt = var6;
            break;
         default:
            warnKind = -1;
            warnAt = 0L;
            enterKind = -1;
      }
   }

   public static boolean warning() {
      return warnKind >= 0 && System.currentTimeMillis() - warnAt < 3500L;
   }

   public static void render(Minecraft var0, GuiGraphics var1, int var2, int var3) {
      long var4 = System.currentTimeMillis();
      if (warnKind >= 0 && var4 - warnAt < 3500L) {
         drawWarning(var1, var2, var3, var4);
      } else if (enterKind >= 0 && var4 - enterAt < 3200L) {
         drawEnter(var1, var2, var3, var4);
      }
   }

   private static String title(int var0) {
      return TITLES[Mth.clamp(var0, 0, TITLES.length - 1)];
   }

   private static void plate(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, float var6) {
      FLPVUi.drawRoundedRect(var0, var1, var2, var3, var4, withAlpha(-435221237, var6));
      var0.fill(var1 + 6, var2, var1 + var3 - 6, var2 + 1, withAlpha(-385875969, var6));
      FLPVUi.drawRoundedOutline(var0, var1, var2, var3, var4, withAlpha(var5, var6 * 0.55F));
      var0.fill(var1 + 1, var2 + 3, var1 + 4, var2 + var4 - 3, withAlpha(var5, var6));
   }

   private static void drawEnter(GuiGraphics var0, int var1, int var2, long var3) {
      float var5 = (float)(var3 - enterAt) / 1000.0F;
      float var6 = Math.min(1.0F, var5 / 0.35F);
      float var7 = Math.min(1.0F, (3.2F - var5) / 0.6F);
      float var8 = var6 * var7;
      if (!(var8 <= 0.02F)) {
         int var9 = Mth.clamp(enterTeam, -1, 1);
         int var10 = var9 < 0 ? -5596024 : TEAM_COLORS[var9];
         PoseStack var11 = var0.pose();
         FLPVFont var12 = FLPVFont.getNoAA(34.0F);
         FLPVFont var13 = FLPVFont.getNoAA(13.0F);
         float var14 = var2 * 0.3F - (1.0F - var6) * 8.0F;
         var12.drawCenteredWithShadow(var11, title(enterKind), var1 / 2.0F, var14, withAlpha(-1, var8));
         if (var9 >= 0) {
            var13.drawCenteredWithShadow(var11, TEAMS[var9], var1 / 2.0F, var14 + 40.0F, withAlpha(var10, var8));
         } else if (!enterLabel.isEmpty()) {
            var13.drawCenteredWithShadow(var11, enterLabel, var1 / 2.0F, var14 + 40.0F, withAlpha(-2831685, var8));
         } else if (enterKind == 4) {
            var13.drawCenteredWithShadow(var11, "БЕЗ УРОНА · БЕЗ PVP · БЕЗ ВЗРЫВОВ", var1 / 2.0F, var14 + 40.0F, withAlpha(-2831685, var8));
         }
      }
   }

   private static void drawWarning(GuiGraphics var0, int var1, int var2, long var3) {
      short var5 = 250;
      byte var6 = 84;
      int var7 = var1 / 2 - var5 / 2;
      int var8 = (int)(var2 * 0.24F);
      float var9 = warnLeft <= 10 ? 0.75F + 0.25F * Mth.sin((float)var3 / 130.0F) : 1.0F;
      PoseStack var10 = var0.pose();
      plate(var0, var7, var8, var5, var6, -1096636, var9);
      FLPVFont var11 = FLPVFont.getNoAA(11.0F);
      FLPVFont var12 = FLPVFont.getNoAA(7.5F);
      FLPVFont var13 = FLPVFont.getNoAA(20.0F);
      float var14 = var1 / 2.0F + 2.0F;
      var11.drawCenteredWithShadow(var10, "ВЕРНИТЕСЬ!", var14, var8 + 7, withAlpha(-1096636, var9));
      String var15 = title(warnKind) + (warnTeam >= 0 ? ": " + TEAMS[Mth.clamp(warnTeam, 0, 1)] : (!warnLabel.isEmpty() ? ": " + warnLabel : ""));
      var12.drawCenteredWithShadow(var10, var15, var14, var8 + 23, withAlpha(-5596024, 1.0F));
      var13.drawCenteredWithShadow(var10, warnLeft + " С", var14, var8 + 33, withAlpha(warnLeft <= 10 ? -1096636 : -1, var9));
      int var16 = var7 + 14;
      int var17 = var5 - 28;
      int var18 = var8 + 61;
      var0.fill(var16, var18, var16 + var17, var18 + 4, -14935788);
      int var19 = Math.round(var17 * Mth.clamp((float)warnLeft / warnTotal, 0.0F, 1.0F));
      var0.fill(var16, var18, var16 + var19, var18 + 4, withAlpha(warnLeft <= 10 ? -1096636 : -680437, var9));
      var12.drawCenteredWithShadow(var10, "ИНАЧЕ ВЫ БУДЕТЕ УНИЧТОЖЕНЫ", var14, var8 + 68, withAlpha(-5596024, 1.0F));
   }

   private static int withAlpha(int var0, float var1) {
      int var2 = Mth.clamp(Math.round((var0 >>> 24 & 0xFF) * var1), 0, 255);
      return var2 << 24 | var0 & 16777215;
   }

   public static void testShow(boolean var0, int var1, int var2, int var3, int var4) {
      if (var0) {
         accept(2, var1, var2, var3, var4);
      } else {
         accept(1, var1, var2, 0, 0);
      }
   }

   public static String describe() {
      return String.format(Locale.ROOT, "enter=%d warn=%d left=%d", enterKind, warnKind, warnLeft);
   }
}
