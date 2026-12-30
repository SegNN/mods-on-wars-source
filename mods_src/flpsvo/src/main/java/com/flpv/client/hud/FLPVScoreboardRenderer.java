package com.flpv.client.hud;

import com.flpv.client.FLPVClientData;
import com.flpv.client.exam.ExamHud;
import com.flpv.client.kpk.MinimapHud;
import com.flpv.client.kpk.app.PassApp;
import com.flpv.client.org.OrgTags;
import com.flpv.client.pvd.PvdPlacing;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVUi;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.server.FLPVLevels;
import com.flpv.util.FLPVUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class FLPVScoreboardRenderer {
   private static final ZoneId MSK_ZONE = ZoneId.of("Europe/Moscow");
   private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
   private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   private static final float LEAST = 0.6F;
   private static float shownXp = -1.0F;
   private static long shownAt;

   private FLPVScoreboardRenderer() {
   }

   public static boolean isVisible() {
      return FLPVHudPrefs.scoreboard();
   }

   public static void setVisible(boolean var0) {
      FLPVHudPrefs.setScoreboard(var0);
   }

   public static void show(boolean var0) {
      setVisible(var0);
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null) {
         var1.player.displayClientMessage(Component.literal("§7[Скорборд] Отображение скорборда: " + (var0 ? "§aВКЛЮЧЕНО" : "§cВЫКЛЮЧЕНО")), false);
      }
   }

   public static void toggleVisibility() {
      show(!isVisible());
   }

   private static float hudScale(Minecraft var0) {
      return (var0.getWindow().getGuiScale() >= 4.0 ? 0.7692308F : 1.0F) * FLPVUtils.getGuiScaleCompensation();
   }

   private static int boxHeight(Minecraft var0) {
      FLPVRanks.Subdivision var1 = FLPVClientData.getPlayerUnit(var0.player.getUUID());
      boolean var2 = var1 != null && var1 != FLPVRanks.Subdivision.NONE;
      return 107 + (var2 ? 14 : 0) + 14 + levelBlock();
   }

   private static float floor(Minecraft var0) {
      return var0.getWindow().getHeight() - (float)var0.getWindow().getGuiScale() * (10.0F + 44.0F * hudScale(var0) + 4.0F + ModernHudRenderer.squadPanel(var0));
   }

   private static int boxWidth(Minecraft var0) {
      return var0.getWindow().getGuiScaledWidth() < 520 ? 126 : 136;
   }

   private static float share(Minecraft var0) {
      float var1 = hudScale(var0) * (float)var0.getWindow().getGuiScale();
      float var2 = isVisible() && var0.player != null ? boxHeight(var0) : 0.0F;
      return Math.max(0.6F, Math.min(1.0F, (floor(var0) - MinimapHud.under()) / ((boxWidth(var0) + var2) * var1)));
   }

   public static float mapWidth(Minecraft var0) {
      return boxWidth(var0) * hudScale(var0) * (float)var0.getWindow().getGuiScale() * share(var0);
   }

   private static int levelBlock() {
      return PassApp.shortKnown && PassApp.shortOpen ? 35 : 0;
   }

   private static void drawLevel(PoseStack var0, GuiGraphics var1, FLPVFont var2, FLPVFont var3, int var4, int var5, int var6) {
      long var7 = PassApp.shortXp;
      long var9 = System.currentTimeMillis();
      int var11 = PassApp.shortPer;
      int var12 = PassApp.shortLevels;
      if (shownXp < 0.0F || Math.abs((float)var7 - shownXp) > var11 * 3.0F) {
         shownXp = (float)var7;
      }

      shownXp = shownXp + ((float)var7 - shownXp) * (1.0F - (float)Math.exp((float)(-Math.min(200L, var9 - shownAt)) / 350.0F));
      shownAt = var9;
      int var13 = (int)Math.min((long)var12, (long)(shownXp / var11));
      boolean var14 = var13 >= var12;
      float var15 = var14 ? 1.0F : (shownXp - (float)var13 * var11) / var11;
      long var16 = var9 - PassApp.gainedAt;
      float var18 = var16 < 4000L ? 1.0F - (float)var16 / 4000.0F : 0.0F;
      var1.fillGradient(var4, var5, var4 + 18, var5 + 18, -1517381, -4019066);
      var1.fill(var4, var5 + 17, var4 + 18, var5 + 18, -8557488);
      String var19 = String.valueOf(var13);
      var2.drawCentered(var0, var19, var4 + 9, var2.getYForBox(var5, 18.0F), -15068147);
      int var20 = var4 + 23;
      var3.draw(var0, "Уровень", var20, var5, -1055018);
      String var21 = var18 > 0.0F ? "+" + PassApp.shortGained + " XP" : (var14 ? "МАКС." : (int)(shownXp % var11) + "/" + var11);
      var3.draw(var0, var21, var6 - var3.getWidth(var21), var5, var18 > 0.0F ? -998837 : -5596024);
      var1.fill(var20, var5 + 12, var6, var5 + 16, -1440079076);
      int var22 = Math.round((var6 - var20) * Math.max(0.0F, Math.min(1.0F, var15)));
      var1.fillGradient(var20, var5 + 12, var20 + var22, var5 + 16, var18 > 0.0F ? -3896 : -1517381, -4217476);
      int var23 = PassApp.tasksDone;
      int var24 = PassApp.tasksAll;
      var3.draw(var0, "Задания дня: ", var4, var5 + 22, -5596024);
      var3.draw(var0, var23 + "/" + var24, var4 + var3.getWidth("Задания дня: "), var5 + 22, var23 >= var24 && var24 > 0 ? -11744401 : -998837);
   }

   public static void render(Minecraft var0, GuiGraphics var1, int var2, int var3, float var4) {
      if (isVisible() && var0.player != null && !ExamHud.onTheRight() && !PvdPlacing.active()) {
         if (!var0.options.hideGui) {
            FLPVFont var5 = FLPVFont.getNoAA(8.5F);
            FLPVFont var6 = FLPVFont.getNoAA(7.5F);
            Font var7 = var0.font;
            FLPVTeam var8 = FLPVClientData.localTeam();
            String var9;
            int var10;
            if (var8 == FLPVTeam.RED) {
               var9 = "РФ";
               var10 = -1096636;
            } else if (var8 == FLPVTeam.BLUE) {
               var9 = "НАТО";
               var10 = -13058568;
            } else {
               String var11 = var8.isPlayable() ? var8.label().toUpperCase() : "";
               if (var11.contains("РОССИ")
                  || var11.equals("РФ")
                  || var11.contains("ИГИЛ")
                  || var11.contains("ИСЛАМ")
                  || var11.contains("РАДИКАЛ")
                  || var11.contains("ИРАК")) {
                  var9 = "РФ";
                  var10 = -1096636;
               } else if (!var11.contains("НАТО") && !var11.contains("США") && !var11.contains("COAL") && !var11.contains("АМЕРИК") && !var11.contains("BLUE")) {
                  var9 = var8.isPlayable() ? var8.label() : "НЕТ";
                  var10 = -5596024;
               } else {
                  var9 = "НАТО";
                  var10 = -13058568;
               }
            }

            int var53 = FLPVLevels.getRankIndex(FLPVClientData.clientRankXp);
            String var12 = FLPVLevels.getRankNameForIndex(var53);
            if (OrgTags.isPmc(var0.player.getUUID())) {
               var12 = "НЕТ (ЧВК)";
            }

            int var13 = FLPVClientData.dollars;
            int var14 = FLPVClientData.clientKills;
            int var15 = FLPVClientData.clientDeaths;
            double var16 = var15 > 0 ? (double)var14 / var15 : var14;
            String var18 = String.format(Locale.US, "%.2f (%d/%d)", var16, var14, var15);
            ZonedDateTime var19 = ZonedDateTime.now(MSK_ZONE);
            String var20 = var19.format(TIME_FMT) + " МСК / " + var19.format(DATE_FMT);
            String var21 = "скрыть скорборд /hidesc";
            float var22 = (float)var0.getWindow().getGuiScale();
            float var23 = MinimapHud.bottom(var0);
            float var24 = floor(var0);
            float var25 = hudScale(var0);
            var25 *= Math.max(0.6F, Math.min(1.0F, (var24 - var23) / (boxHeight(var0) * var25 * var22)));
            if (var23 > 0.0F) {
               var25 = Math.min(var25, hudScale(var0) * share(var0));
            }

            int var26 = boxWidth(var0);
            byte var27 = 8;
            byte var28 = 7;
            byte var29 = 11;
            FLPVRanks.Subdivision var30 = FLPVClientData.getPlayerUnit(var0.player.getUUID());
            boolean var31 = var30 != null && var30 != FLPVRanks.Subdivision.NONE;
            boolean var32 = var31 && FLPVClientData.isUnitCommander(var0.player.getUUID());
            int var33 = 23 + var29 + var29 + 3 + var29 + var29 + 3 + var29 + 4 + 10 + 9 + (var31 ? var29 + 3 : 0) + levelBlock();
            int var34 = var33 + var28 * 2;
            int var35 = var25 == 1.0F ? Math.max(0, var2 - var26) : Math.max(0, Math.round(var2 / var25 - var26));
            int var36 = Math.max(6, Math.round((var3 / var25 - var34) / 2.0F - 10.0F));
            var36 = Math.max((int)Math.ceil(var23 / var22 / var25), Math.min(var36, (int)Math.floor(var24 / var22 / var25) - var34));
            PoseStack var37 = var1.pose();
            var37.pushPose();
            if (var25 != 1.0F) {
               var37.scale(var25, var25, 1.0F);
            }

            short var38 = 136;
            int var39 = var38 << 24 | 1117964;
            var1.fill(var35, var36, var35 + var26, var36 + var34, var39);
            int var40 = var36 + var28;
            String var41 = "FP-FREE";
            int var42 = (int)Math.ceil(var5.getWidth(var41)) + 16;
            byte var43 = 15;
            int var44 = var35 + (var26 - var42) / 2;
            var1.fill(var44, var40, var44 + var42, var40 + var43, 872415231);
            FLPVUi.drawRoundedOutline(var1, var44, var40, var42, var43, 1728053247);
            float var45 = var5.getYForBox(var40, var43);
            var5.drawCentered(var37, var41, var44 + var42 / 2.0F, var45, -1);
            var40 += var43 + 3;
            String var46 = "── ▾ ──";
            var6.drawCentered(var37, var46, var35 + var26 / 2.0F, var40, 2007669896);
            var40 += 7;
            OrgTags.Tag var47 = OrgTags.ownPmc();
            if (var47 != null) {
               String var48 = var47.name().toUpperCase(Locale.ROOT);
               float var49 = var26 - var27 * 2 - var6.getWidth("Фракция: ");

               while (var48.length() > 1 && var6.getWidth(var48) > var49) {
                  var48 = var48.substring(0, var48.length() - 1);
               }

               var9 = var48;
               var10 = -861814;
            }

            if (levelBlock() > 0) {
               drawLevel(var37, var1, var5, var6, var35 + var27, var40 + 1, var35 + var26 - var27);
               var40 += levelBlock();
            }

            var6.draw(var37, "Фракция: ", var35 + var27, var40, -5596024);
            var6.draw(var37, var9, var35 + var27 + var6.getWidth("Фракция: "), var40, var10);
            var40 += var29;
            var6.draw(var37, "Звание: ", var35 + var27, var40, -5596024);
            if (var6.getWidth("Звание: ") + var6.getWidth(var12) > var26 - var27 * 2) {
               var12 = var12.replace("Младший", "Мл.").replace("Старший", "Ст.");
            }

            var6.draw(var37, var12, var35 + var27 + var6.getWidth("Звание: "), var40, -1);
            var40 += var29 + 3;
            if (var31) {
               var6.draw(var37, "Подразделение: ", var35 + var27, var40, -5596024);
               var6.draw(var37, var30.getTag() + (var32 ? " (Кмд.)" : ""), var35 + var27 + var6.getWidth("Подразделение: "), var40, var32 ? -278748 : -1);
               var40 += var29 + 3;
            }

            var6.draw(var37, "Баланс: ", var35 + var27, var40, -5596024);
            var6.draw(var37, var13 + "$", var35 + var27 + var6.getWidth("Баланс: "), var40, -14498466);
            var40 += var29;
            var6.draw(var37, "K/D: ", var35 + var27, var40, -5596024);
            var6.draw(var37, var18, var35 + var27 + var6.getWidth("K/D: "), var40, -13058568);
            var40 += var29 + 3;
            var6.draw(var37, "Вопросы: ", var35 + var27, var40, -5596024);
            var6.draw(var37, "Y › Обращение", var35 + var27 + var6.getWidth("Вопросы: "), var40, -278748);
            var40 += var29 + 4;
            var37.pushPose();
            float var64 = 0.7F;
            String var65 = "* " + var20;
            float var50 = var35 + (var26 - var7.width(var65) * var64) / 2.0F;
            var37.translate(var50, var40, 0.0F);
            var37.scale(var64, var64, 1.0F);
            var1.drawString(var7, var65, 0, 0, -5924732, false);
            var37.popPose();
            var40 += 9;
            var37.pushPose();
            float var51 = 0.65F;
            float var52 = var35 + (var26 - var7.width(var21) * var51) / 2.0F;
            var37.translate(var52, var40, 0.0F);
            var37.scale(var51, var51, 1.0F);
            var1.drawString(var7, var21, 0, 0, -8095382, false);
            var37.popPose();
            var37.popPose();
         }
      }
   }
}
