package com.flpv.client;

import com.flpv.client.ui.FLPVButton;
import com.flpv.client.ui.FLPVUi;
import com.flpv.data.FLPVTeam;
import com.flpv.network.FLPVMatchSummaryPacket;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class FLPVMatchEndScreen extends Screen {
   private static final int OVERLAY = -368375288;
   private FLPVButton exitButton;

   public FLPVMatchEndScreen() {
      super(Component.literal("FrontPole Match Summary"));
   }

   private double getScaleFactor() {
      if (this.minecraft == null) {
         return 1.0;
      } else {
         double var1 = this.minecraft.getWindow().getGuiScale();
         if (var1 <= 0.0) {
            return 1.0;
         } else {
            double var3 = this.minecraft.getWindow().getGuiScaledHeight() / 540.0;
            double var5 = var3 * var1;
            double var7 = Math.max(1.0, (double)Math.round(var5));
            double var9 = var7 / var1;
            if (var1 > 4.0) {
               var9 *= 4.0 / var1;
            }

            return var9;
         }
      }
   }

   protected void init() {
      double var1 = this.getScaleFactor();
      this.width = (int)(this.minecraft.getWindow().getGuiScaledWidth() / var1);
      this.height = (int)(this.minecraft.getWindow().getGuiScaledHeight() / var1);
      short var3 = 200;
      this.exitButton = new FLPVButton(this.font, "ВЫХОД В ЛОББИ", (this.width - var3) / 2, this.height - 40, var3, 24, this::disconnect);
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      double var5 = this.getScaleFactor();
      int var7 = (int)(var2 / var5);
      int var8 = (int)(var3 / var5);
      var1.pose().pushPose();
      float var9 = var1.pose().last().pose().m30();
      float var10 = var1.pose().last().pose().m31();
      float var11 = var1.pose().last().pose().m32();
      var1.pose().translate(-var9, -var10, -var11);
      var1.pose().scale((float)var5, (float)var5, 1.0F);
      int var12 = this.width / 2;
      int var13 = FLPVClientData.winnerTeamOrdinal();
      FLPVTeam var14 = FLPVClientData.localTeam();
      var1.fill(0, 0, this.width, this.height, -16777216);
      var1.fill(0, 0, this.width, 3, -2307672);
      var1.fill(0, this.height - 3, this.width, this.height, -13620702);
      var1.fill(10, 0, 11, this.height, 584894888);
      var1.fill(this.width - 11, 0, this.width - 10, this.height, 584894888);
      String var15;
      int var16;
      if (!var14.isPlayable()) {
         var15 = "МАТЧ ЗАВЕРШЕН";
         var16 = -2307672;
      } else if (var14.ordinal() == var13) {
         var15 = "ПОБЕДА";
         var16 = -11547814;
      } else {
         var15 = "ПОРАЖЕНИЕ";
         var16 = -2307672;
      }

      byte var17 = 18;
      float var18 = 2.6F;
      var1.pose().pushPose();
      var1.pose().translate(var12 - this.font.width(var15) * var18 / 2.0F, var17, 0.0F);
      var1.pose().scale(var18, var18, 1.0F);
      var1.drawString(this.font, var15, 1, 1, -1073741824, false);
      var1.drawString(this.font, var15, 0, 0, var16, false);
      var1.pose().popPose();
      int var19 = var17 + 36;
      String var20 = String.valueOf(FLPVClientData.redScore());
      String var21 = String.valueOf(FLPVClientData.blueScore());
      var1.fill(var12 - 150, var19 + 4, var12 - 24, var19 + 5, 1440532904);
      var1.fill(var12 + 24, var19 + 4, var12 + 150, var19 + 5, 1440532904);
      this.drawSwords(var1, var12 - 6, var19 - 2);
      String var22 = "КРАСНЫЕ " + var20;
      String var23 = "СИНИЕ " + var21;
      FLPVUi.text(var1, this.font, var22, var12 - 28 - this.font.width(var22), var19, -46518);
      FLPVUi.text(var1, this.font, var23, var12 + 28, var19, -11887361);
      List var24 = FLPVClientData.topPlayers();
      String var25 = this.minecraft.player != null ? this.minecraft.player.getGameProfile().getName() : "";
      byte var26 = 10;
      byte var27 = 22;
      short var28 = 180;
      int var29 = this.height - var26 - var27;
      int var30 = var12 - var28 / 2;
      int var31 = var29 - 14;
      short var32 = 180;
      byte var33 = 30;
      int var34 = var12 - var32 / 2;
      int var35 = var31 - var33 - 6;
      int var36 = var35 - 12;
      byte var37 = 26;
      int var38 = var19 + 20;
      short var39 = 190;
      int var40 = Math.max(150, var36 - var38 - 8);
      this.panel(var1, var37, var38, var39, var40);
      FLPVUi.centeredText(var1, this.font, "MVP", var37 + var39 / 2, var38 + 8, -14278);
      FLPVMatchSummaryPacket.PlayerSummary var41 = var24.isEmpty() ? null : (FLPVMatchSummaryPacket.PlayerSummary)var24.get(0);
      String var42 = var41 != null ? var41.name() : "—";
      int var43 = Math.max(40, Math.min(72, var40 - 125));
      int var44 = var37 + (var39 - var43) / 2;
      int var45 = var38 + 22;
      var1.fill(var44 - 3, var45 - 3, var44 + var43 + 3, var45 + var43 + 3, -16119801);
      FLPVUi.outline(var1, var44 - 3, var45 - 3, var43 + 6, var43 + 6, 1725745576);
      this.drawFace(var1, var42, var44, var45, var43);
      int var46 = var45 + var43 + 5;
      FLPVUi.centeredText(var1, this.font, var42, var37 + var39 / 2, var46, -1);
      var1.fill(var37 + 14, var46 + 12, var37 + var39 - 14, var46 + 13, 870107560);
      int var47 = var41 != null ? var41.kills() : 0;
      int var48 = var41 != null ? var41.deaths() : 0;
      double var49 = (double)var47 / Math.max(1, var48);
      int var51 = var46 + 16;
      this.statRow(var1, var37 + 14, var51, "УБИЙСТВА", String.valueOf(var47));
      this.statRow(var1, var37 + 14, var51 + 13, "СМЕРТИ", String.valueOf(var48));
      this.statRow(var1, var37 + 14, var51 + 26, "K/D RATIO", String.format(Locale.US, "%.2f", var49));
      int var52 = var37 + var39 + 18;
      int var53 = var38;
      int var54 = this.width - var52 - 26;
      this.panel(var1, var52, var38, var54, var40);
      var1.fill(var52 + 1, var38 + 1, var52 + var54 - 1, var38 + 18, -15527667);
      var1.fill(var52, var38 + 18, var52 + var54, var38 + 19, 1155320232);
      int var56 = var52 + 10;
      int var57 = var52 + 55;
      int var58 = var52 + (int)(var54 * 0.33);
      int var59 = var52 + (int)(var54 * 0.52);
      int var60 = var52 + (int)(var54 * 0.62);
      int var61 = var52 + (int)(var54 * 0.72);
      int var62 = var52 + (int)(var54 * 0.82);
      int var63 = var52 + (int)(var54 * 0.91);
      FLPVUi.text(var1, this.font, "МЕСТО", var56, var38 + 5, -5530231);
      FLPVUi.text(var1, this.font, "ИГРОК", var57, var38 + 5, -5530231);
      FLPVUi.text(var1, this.font, "ФРАКЦИЯ", var58, var38 + 5, -5530231);
      FLPVUi.text(var1, this.font, "УБ.", var59, var38 + 5, -5530231);
      FLPVUi.text(var1, this.font, "СМ.", var60, var38 + 5, -5530231);
      FLPVUi.text(var1, this.font, "K/D", var61, var38 + 5, -5530231);
      FLPVUi.text(var1, this.font, "ТЕХ", var62, var38 + 5, -5530231);
      FLPVUi.text(var1, this.font, "УРОН", var63, var38 + 5, -5530231);
      int var64 = Math.max(13, (var40 - 22) / 10);

      for (int var65 = 0; var65 < var24.size() && var65 < 10; var65++) {
         FLPVMatchSummaryPacket.PlayerSummary var66 = (FLPVMatchSummaryPacket.PlayerSummary)var24.get(var65);
         int var67 = var53 + 20 + var65 * var64;
         boolean var68 = var66.name().equalsIgnoreCase(var25);
         if (var68) {
            var1.fill(var52 + 1, var67 - 1, var52 + var54 - 1, var67 + var64 - 1, 584894888);
            FLPVUi.outline(var1, var52 + 1, var67 - 1, var54 - 2, var64, -1428371032);
         } else if (var65 % 2 == 1) {
            var1.fill(var52 + 1, var67 - 1, var52 + var54 - 1, var67 + var64 - 1, 167772159);
         }

         int var69 = var67 + (var64 - 8) / 2;
         int var70 = var65 == 0 ? -12214 : (var65 == 1 ? -3423822 : (var65 == 2 ? -13465651 : -7700626));
         if (var65 < 3) {
            this.drawCrown(var1, var56, var69 - 1, var70);
         }

         FLPVUi.text(var1, this.font, String.valueOf(var65 + 1), var56 + (var65 < 3 ? 12 : 0), var69, var70);
         int var71 = -7700626;
         String var72 = "НЕТ";
         if (var66.teamOrdinal() == FLPVTeam.RED.ordinal()) {
            var71 = -46518;
            var72 = "КРАСНЫЕ";
         } else if (var66.teamOrdinal() == FLPVTeam.BLUE.ordinal()) {
            var71 = -11887361;
            var72 = "СИНИЕ";
         }

         FLPVUi.text(var1, this.font, var66.name(), var57, var69, var71);
         FLPVUi.text(var1, this.font, var72, var58, var69, var71);
         FLPVUi.text(var1, this.font, String.valueOf(var66.kills()), var59, var69, -1);
         FLPVUi.text(var1, this.font, String.valueOf(var66.deaths()), var60, var69, -1);
         double var73 = (double)var66.kills() / Math.max(1, var66.deaths());
         FLPVUi.text(var1, this.font, String.format(Locale.US, "%.2f", var73), var61, var69, -4675444);
         FLPVUi.text(var1, this.font, String.valueOf(var66.vehicleKills()), var62, var69, -2307672);
         FLPVUi.text(var1, this.font, String.format(Locale.US, "%.0f", var66.damageDealt()), var63, var69, -6693479);
      }

      int var80 = 0;
      int var81 = 0;
      boolean var82 = var14.isPlayable() && var14.ordinal() == var13;

      for (FLPVMatchSummaryPacket.PlayerSummary var85 : (List<FLPVMatchSummaryPacket.PlayerSummary>)var24) {
         if (var85.name().equalsIgnoreCase(var25)) {
            var80 = var85.kills();
            var81 = var85.vehicleKills();
         }
      }

      boolean var84 = !var24.isEmpty() && ((FLPVMatchSummaryPacket.PlayerSummary)var24.get(0)).name().equalsIgnoreCase(var25);
      int var86 = var82 ? 30 : 15;
      int var87 = Math.min(60, Math.max(0, var86 + var80 * 3 + var81 * 5 + (var84 ? 5 : 0)));
      int var88 = (var82 ? 200 : 100) + var80 * 20 + var81 * 40 + (var84 ? 40 : 0);
      int var89 = Math.min(400, Math.max(0, var88));
      FLPVUi.centeredText(var1, this.font, "НАГРАДЫ", var12, var36, -5530231);
      byte var90 = 125;
      byte var74 = 10;
      int var75 = var90 * 2 + var74;
      int var76 = var12 - var75 / 2;
      this.rewardBox(var1, var76, var35, var90, var33, -10763718, "ОПЫТ", "+" + var87 + " XP");
      this.rewardBox(var1, var76 + var90 + var74, var35, var90, var33, -14278, "ВАЛЮТА", "+$" + var89);
      long var77 = Math.max(0L, (FLPVClientData.getTimerEndMillis() - System.currentTimeMillis()) / 1000L);
      String var79 = String.format("ДО АВТОМАТИЧЕСКОГО ПЕРЕЗАПУСКА: %02d:%02d", var77 / 60L, var77 % 60L);
      FLPVUi.centeredText(var1, this.font, var79, var12, var31, -4675444);
      if (this.exitButton == null) {
         this.exitButton = new FLPVButton(this.font, "ВЫХОД В ЛОББИ", var30, var29, var28, var27, this::disconnect);
      } else {
         this.exitButton.setBounds(var30, var29, var28, var27);
      }

      this.exitButton.render(var1, var7, var8);
      super.render(var1, var7, var8, var4);
      var1.pose().popPose();
   }

   private void panel(GuiGraphics var1, int var2, int var3, int var4, int var5) {
      var1.fill(var2, var3, var2 + var4, var3 + var5, -267778041);
      FLPVUi.outline(var1, var2, var3, var4, var5, -1998796376);
      FLPVUi.outline(var1, var2 + 1, var3 + 1, var4 - 2, var5 - 2, 584894888);
   }

   private void statRow(GuiGraphics var1, int var2, int var3, String var4, String var5) {
      FLPVUi.text(var1, this.font, var4, var2, var3, -4675444);
      FLPVUi.text(var1, this.font, var5, var2 + 160 - this.font.width(var5), var3, -1);
   }

   private void rewardBox(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, String var7, String var8) {
      var1.fill(var2, var3, var2 + var4, var3 + var5, -267778041);
      FLPVUi.outline(var1, var2, var3, var4, var5, 1725745576);
      var1.fill(var2, var3, var2 + 3, var3 + var5, var6);
      FLPVUi.text(var1, this.font, var7, var2 + 10, var3 + 5, -1);
      FLPVUi.text(var1, this.font, var8, var2 + 10, var3 + 16, var6);
   }

   private void drawSwords(GuiGraphics var1, int var2, int var3, int... var4) {
      int var5 = -2307672;

      for (int var6 = 0; var6 < 12; var6++) {
         var1.fill(var2 + var6, var3 + var6, var2 + var6 + 2, var3 + var6 + 2, var5);
         var1.fill(var2 + 12 - var6, var3 + var6, var2 + 14 - var6, var3 + var6 + 2, var5);
      }
   }

   private void drawCrown(GuiGraphics var1, int var2, int var3, int var4) {
      var1.fill(var2, var3 + 4, var2 + 9, var3 + 7, var4);
      var1.fill(var2, var3, var2 + 2, var3 + 5, var4);
      var1.fill(var2 + 4, var3, var2 + 6, var3 + 5, var4);
      var1.fill(var2 + 8, var3, var2 + 10, var3 + 5, var4);
   }

   private void drawFace(GuiGraphics var1, String var2, int var3, int var4, int var5) {
      ResourceLocation var6 = DefaultPlayerSkin.getDefaultSkin();
      if (this.minecraft != null && this.minecraft.getConnection() != null) {
         PlayerInfo var7 = this.minecraft.getConnection().getPlayerInfo(var2);
         if (var7 != null && var7.getSkinLocation() != null) {
            var6 = var7.getSkinLocation();
         }
      }

      var1.blit(var6, var3, var4, var5, var5, 8.0F, 8.0F, 8, 8, 64, 64);
      var1.blit(var6, var3, var4, var5, var5, 40.0F, 8.0F, 8, 8, 64, 64);
   }

   private void disconnect() {
      if (this.minecraft.level != null) {
         this.minecraft.level.disconnect();
      }

      boolean var1 = this.minecraft.isLocalServer();
      if (var1) {
         this.minecraft.clearLevel(new GenericDirtMessageScreen(Component.translatable("menu.savingLevel")));
      } else {
         this.minecraft.clearLevel();
      }

      this.minecraft.setScreen(new TitleScreen());
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      double var6 = this.getScaleFactor();
      double var8 = var1 / var6;
      double var10 = var3 / var6;
      return this.exitButton.mouseClicked(var8, var10, var5) ? true : super.mouseClicked(var8, var10, var5);
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      return var1 == 256 ? true : super.keyPressed(var1, var2, var3);
   }

   public boolean isPauseScreen() {
      return false;
   }
}
