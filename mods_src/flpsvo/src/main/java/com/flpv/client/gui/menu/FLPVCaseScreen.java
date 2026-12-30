package com.flpv.client.gui.menu;

import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVTitleScreen;
import com.flpv.client.ui.FLPVFont;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.OpenCaseRequestPacket;
import com.flpv.server.FLPVKits;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class FLPVCaseScreen extends FLPVTitleBaseScreen {
   private final String caseName;
   private final ResourceLocation caseTexture;
   private FLPVCaseScreen.State currentState = FLPVCaseScreen.State.PREVIEW;
   private final List<FLPVCaseScreen.CaseDropItem> possibleDrops = new ArrayList<>();
   private final List<FLPVCaseScreen.RouletteCard> rouletteStrip = new ArrayList<>();
   private long openStartTime = 0L;
   private long spinStartTime = 0L;
   private static final long INTRO_DURATION_MS = 1800L;
   private static final long SPIN_DURATION_MS = 6000L;
   private double scrollX = 0.0;
   private double targetScrollX = 0.0;
   private int winningIndex = 35;
   private FLPVCaseScreen.RouletteCard wonReward = null;
   private int lastTickedSlot = -1;
   private float flashAlpha = 0.0F;
   private float openBtnHover = 0.0F;
   private float toItemBtnHover = 0.0F;
   private float openMoreBtnHover = 0.0F;
   private float wonAnim = 0.0F;
   private String feedbackMessage = "";
   private int feedbackTimer = 0;

   public FLPVCaseScreen(String var1) {
      super(Component.literal("Case: " + var1), FLPVTopBar.NavTab.INVENTORY);
      this.caseName = var1;
      this.caseTexture = getTextureForCase(var1);
      this.populateDropsForCase(var1);
   }

   public static ResourceLocation getTextureForCase(String var0) {
      if (var0 == null) {
         return FLPVMenusDesign.TEX_CASE_3;
      } else {
         String var1 = var0.toLowerCase(Locale.ROOT);
         if (var1.contains("нож") || var1.contains("коррекц")) {
            return FLPVMenusDesign.TEX_CASE_3;
         } else if (var1.contains("обвес") && !var1.contains("тех")) {
            return FLPVMenusDesign.TEX_CASE_1;
         } else if (var1.contains("тех") || var1.contains("перезагрузк")) {
            return FLPVMenusDesign.TEX_CASE_2;
         } else if (var1.contains("доп") || var1.contains("пустын")) {
            return FLPVMenusDesign.TEX_CASE_4;
         } else {
            return var1.contains("импульс") ? FLPVMenusDesign.TEX_CASE_5 : FLPVMenusDesign.TEX_CASE_3;
         }
      }
   }

   private void populateDropsForCase(String var1) {
      this.possibleDrops.clear();
      String var2 = var1.toLowerCase(Locale.ROOT);
      if (var2.contains("нож") || var2.contains("коррекц")) {
         this.addDrop("Керамбит | Волны", "COVERT", "Нож", -10496, 1157617408);
         this.addDrop("Штык-нож M9 | Градиент", "COVERT", "Нож", -10496, 1157617408);
         this.addDrop("Нож-бабочка | Кровавая паутина", "COVERT", "Нож", -10496, 1157617408);
         this.addDrop("Скелетный нож | Убийство", "COVERT", "Нож", -10496, 1157617408);
         this.addDrop("Нож выживания | Зуб тигра", "COVERT", "Нож", -10496, 1157617408);
         this.addDrop("Охотничий нож | Ночь", "COVERT", "Нож", -10496, 1157617408);
         this.addDrop("Стилет | Дамасская сталь", "COVERT", "Нож", -10496, 1157617408);
         this.addDrop("Кинжалы | Патина", "COVERT", "Нож", -10496, 1157617408);
      } else if (var2.contains("тех") || var2.contains("перезагрузк")) {
         this.addDrop("Броня БМД", "COVERT", "Тех. обвес", -1096636, 1156531268);
         this.addDrop("Кустарная защита БМД", "COVERT", "Тех. обвес", -1096636, 1156531268);
         this.addDrop("Мангал БМД", "CLASSIFIED", "Тех. обвес", -2537745, 1155090159);
         this.addDrop("Маскировочная сеть", "CLASSIFIED", "Тех. обвес", -2537745, 1155090159);
         this.addDrop("Бревно самовытаскивания", "RARE", "Тех. обвес", -12877066, 1144750838);
      } else if (!var2.contains("доп") && !var2.contains("пустын")) {
         this.addDrop("Увеличенный магазин 3", "COVERT", "Обвес", -1096636, 1156531268);
         this.addDrop("Прицел ELCAN 4x", "CLASSIFIED", "Обвес", -2537745, 1155090159);
         this.addDrop("Прицел Retro 2x", "CLASSIFIED", "Обвес", -2537745, 1155090159);
         this.addDrop("Глушитель Heknah", "CLASSIFIED", "Обвес", -2537745, 1155090159);
         this.addDrop("Снайперский увел. магазин 3", "CLASSIFIED", "Обвес", -2537745, 1155090159);
         this.addDrop("Дробовой увел. магазин 3", "CLASSIFIED", "Обвес", -2537745, 1155090159);
         this.addDrop("Коллиматор 552", "RARE", "Обвес", -12877066, 1144750838);
         this.addDrop("Коллиматор Coyote", "RARE", "Обвес", -12877066, 1144750838);
         this.addDrop("Глушитель Ursus", "RARE", "Обвес", -12877066, 1144750838);
         this.addDrop("Тактический приклад", "RARE", "Обвес", -12877066, 1144750838);
         this.addDrop("Рукоятка TD", "RARE", "Обвес", -12877066, 1144750838);
         this.addDrop("Рукоятка Осовец (Черная)", "RARE", "Обвес", -12877066, 1144750838);
         this.addDrop("Рукоятка SE-5", "RARE", "Обвес", -12877066, 1144750838);
         this.addDrop("Легкий приклад OEM", "UNCOMMON", "Обвес", -14498466, 1143129438);
         this.addDrop("Снайперский увел. магазин 2", "UNCOMMON", "Обвес", -14498466, 1143129438);
         this.addDrop("Глушитель Тень", "UNCOMMON", "Обвес", -14498466, 1143129438);
         this.addDrop("Пламегаситель Конус", "COMMON", "Обвес", -9409946, 1148217958);
         this.addDrop("Прицел ОП-4", "COMMON", "Обвес", -9409946, 1148217958);
      } else {
         this.addDrop("РПО-А Шмель", "COVERT", "Огнестрельное", -1096636, 1156531268);
         this.addDrop("РПГ-27 Таволга", "COVERT", "Огнестрельное", -1096636, 1156531268);
         this.addDrop("РПГ-26 Аглень", "CLASSIFIED", "Огнестрельное", -2537745, 1155090159);
         this.addDrop("РПГ-18 Муха", "RARE", "Огнестрельное", -12877066, 1144750838);
         this.addDrop("M72 LAW", "RARE", "Огнестрельное", -12877066, 1144750838);
      }
   }

   private void addDrop(String var1, String var2, String var3, int var4, int var5) {
      this.possibleDrops.add(new FLPVCaseScreen.CaseDropItem(var1, var2, var3, var4, var5));
   }

   private int getOwnedCaseCount() {
      int var1 = 0;
      String var2 = this.caseName.toLowerCase(Locale.ROOT);
      synchronized (FLPVClientData.cachedInventory) {
         for (FLPVTitleScreen.InventoryItem var5 : FLPVClientData.cachedInventory) {
            if (var5.name != null && var5.type != null && var5.type.equalsIgnoreCase("Контейнер")) {
               String var6 = var5.name.toLowerCase(Locale.ROOT);
               if (var6.contains(var2)
                  || var2.contains(var6)
                  || var2.contains("нож") && var6.contains("нож")
                  || var2.contains("обвес") && !var2.contains("тех") && var6.contains("обвес") && !var6.contains("тех")
                  || var2.contains("тех") && var6.contains("тех")
                  || var2.contains("доп") && var6.contains("доп")) {
                  var1 += var5.count;
               }
            }
         }

         return var1;
      }
   }

   public void onServerReward(String var1, String var2, String var3, String var4, String var5, int var6, String var7) {
      this.onServerRollResult(var1, var2, var3, var4, var5, var6);
   }

   public void onServerRollResult(String var1, String var2, String var3, String var4, String var5, int var6) {
      int var7 = getRarityColor(var2);
      int var8 = getRarityGradient(var2);
      this.wonReward = new FLPVCaseScreen.RouletteCard(var1, var2, var3, var7, var8);
      this.rouletteStrip.clear();
      this.winningIndex = 35;

      for (int var9 = 0; var9 < 50; var9++) {
         if (var9 == this.winningIndex) {
            this.rouletteStrip.add(this.wonReward);
         } else {
            FLPVCaseScreen.CaseDropItem var10 = this.possibleDrops.get((int)(Math.random() * this.possibleDrops.size()));
            this.rouletteStrip.add(new FLPVCaseScreen.RouletteCard(var10.name, var10.rarity, var10.type, var10.color, var10.bgGradient));
         }
      }

      short var14 = 200;
      byte var15 = 20;
      int var11 = var14 + var15;
      double var12 = (Math.random() - 0.5) * (var14 * 0.5);
      this.targetScrollX = this.winningIndex * var11 - (700.0 - var14 / 2.0) + var12;
      this.scrollX = 0.0;
      this.lastTickedSlot = -1;
      this.currentState = FLPVCaseScreen.State.OPENING_INTRO;
      this.openStartTime = System.currentTimeMillis();
      this.flashAlpha = 0.0F;
   }

   @Override
   public void tick() {
      super.tick();
      if (this.feedbackTimer > 0) {
         this.feedbackTimer--;
         if (this.feedbackTimer == 0) {
            this.feedbackMessage = "";
         }
      }
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256 && this.currentState == FLPVCaseScreen.State.WON) {
         FLPVMenusDesign.playClickSound();
         String var4 = this.wonReward != null ? this.wonReward.name : null;
         Minecraft.getInstance().setScreen(new FLPVInventoryScreen(var4));
         return true;
      } else {
         return super.keyPressed(var1, var2, var3);
      }
   }

   @Override
   protected void renderMenuContent(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6) {
      PoseStack var7 = var1.pose();
      FLPVFont var8 = FLPVFont.get(28.0F);
      var1.fillGradient(0, 98, var2, var3, 1142692116, -587202560);
      int var9 = FLPVMenusDesign.drawHeaderBar(var1, var8, this.caseName.toUpperCase(Locale.ROOT), var2);
      if (!this.feedbackMessage.isEmpty() && this.feedbackTimer > 0) {
         short var10 = 750;
         byte var11 = 40;
         int var12 = var2 / 2 - var10 / 2;
         int var13 = var9 + 12;
         var1.fill(var12, var13, var12 + var10, var13 + var11, -293659363);
         FLPVMenusDesign.drawOutline(var1, var12, var13, var10, var11, 1, -1096636);
         FLPVFont var14 = FLPVFont.get(17.0F);
         int var15 = var13 + (var11 - var14.getLineHeight()) / 2;
         var14.drawCentered(var7, this.feedbackMessage, var2 / 2.0F, var15, -1);
      }

      if (this.currentState == FLPVCaseScreen.State.OPENING_INTRO) {
         long var16 = System.currentTimeMillis() - this.openStartTime;
         float var20 = Math.min(1.0F, (float)var16 / 1800.0F);
         if (var20 >= 0.8F && var20 < 0.95F) {
            this.flashAlpha = Math.min(1.0F, (var20 - 0.8F) / 0.15F);
         } else if (var20 >= 0.95F) {
            this.flashAlpha = 1.0F;
         }

         if (var20 >= 1.0F) {
            this.currentState = FLPVCaseScreen.State.ROLLING;
            this.spinStartTime = System.currentTimeMillis();
         }

         this.renderOpeningIntroState(var1, var2, var3, var9 + 24);
      } else if (this.currentState == FLPVCaseScreen.State.ROLLING) {
         long var17 = System.currentTimeMillis() - this.spinStartTime;
         float var21 = Math.min(1.0F, (float)var17 / 6000.0F);
         if (this.flashAlpha > 0.0F) {
            this.flashAlpha = Math.max(0.0F, 1.0F - var21 * 4.0F);
         }

         float var22 = 1.0F - (float)Math.pow(1.0 - var21, 4.0);
         this.scrollX = this.targetScrollX * var22;
         short var23 = 220;
         int var24 = (int)((this.scrollX + 700.0) / var23);
         if (var24 != this.lastTickedSlot && var21 < 0.98F) {
            this.lastTickedSlot = var24;
            FLPVMenusDesign.playRouletteTickSound();
         }

         if (var21 >= 1.0F) {
            this.currentState = FLPVCaseScreen.State.WON;
            FLPVMenusDesign.playWinSound();
         }

         this.renderRollingState(var1, var2, var3, var9 + 24, var4, var5);
      } else if (this.currentState == FLPVCaseScreen.State.WON) {
         this.wonAnim = lerp(this.wonAnim, 1.0F, 0.15F);
         this.renderWonState(var1, var2, var3, var9 + 24, var4, var5);
      } else {
         this.renderPreviewState(var1, var2, var3, var9 + 24, var4, var5);
      }

      if (this.flashAlpha > 0.005F) {
         int var18 = (int)(this.flashAlpha * 255.0F);
         int var19 = var18 << 24 | 16777215;
         var1.fill(0, 0, var2, var3, var19);
      }
   }

   private void renderOpeningIntroState(GuiGraphics var1, int var2, int var3, int var4) {
      PoseStack var5 = var1.pose();
      long var6 = System.currentTimeMillis() - this.openStartTime;
      float var8 = Math.min(1.0F, (float)var6 / 1800.0F);
      FLPVFont var9 = FLPVFont.get(30.0F);
      var9.drawCentered(var5, "ОТКРЫТИЕ КЕЙСА...", var2 / 2.0F, var3 / 2 - 220, -1);
      float var10 = Math.min(1.0F, var8 / 0.45F);
      float var11 = (1.0F - (float)Math.sin(var10 * Math.PI / 2.0)) * -240.0F;
      float var12 = (float)Math.sin(var10 * Math.PI * 2.0) * (1.0F - var10) * 20.0F;
      if (var8 > 0.45F) {
         float var13 = (var8 - 0.45F) / 0.55F;
         int var14 = (int)(Math.min(1.0F, var13 * 2.0F) * 180.0F);
         int var15 = var14 << 24 | 14469544;
         byte var16 = 16;
         int var17 = var2 / 2;
         int var18 = var3 / 2 + 10;

         for (int var19 = 0; var19 < var16; var19++) {
            double var20 = (var19 * 360.0 / var16 + var6 * 0.1) * Math.PI / 180.0;
            int var22 = (int)(180.0 + Math.sin(var6 * 0.01 + var19) * 60.0);
            int var23 = (int)(var17 + Math.cos(var20) * var22);
            int var24 = (int)(var18 + Math.sin(var20) * var22);
            var1.fill(var17 - 4, var18 - 4, var23, var24, var15);
         }
      }

      short var25 = 340;
      int var26 = (int)(var25 * (0.85F + var10 * 0.15F));
      int var27 = var2 / 2 - var26 / 2;
      int var28 = (int)(var3 / 2 - var26 / 2 + var11 + var12);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      var1.blit(this.caseTexture, var27, var28, 0.0F, 0.0F, var26, var26, var26, var26);
      RenderSystem.disableBlend();
   }

   private void renderPreviewState(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6) {
      PoseStack var7 = var1.pose();
      FLPVFont var8 = FLPVFont.get(22.0F);
      FLPVFont var9 = FLPVFont.get(16.0F);
      FLPVFont var10 = FLPVFont.get(13.0F);
      FLPVFont var11 = FLPVFont.get(22.0F);
      FLPVFont var12 = FLPVFont.get(18.0F);
      short var13 = 460;
      int var14 = var3 - var4 - 40;
      byte var15 = 52;
      var1.fill(var15, var4, var15 + var13, var4 + var14, -16251131);
      FLPVMenusDesign.drawOutline(var1, var15, var4, var13, var14, 2, -13620959);
      byte var17 = 56;
      var1.fill(var15, var4, var15 + var13, var4 + var17, -15659252);
      FLPVMenusDesign.drawOutline(var1, var15, var4, var13, var17, 2, -13620959);
      int var18 = var4 + (var17 - var8.getLineHeight()) / 2;
      var8.drawCentered(var7, "КЕЙС", var15 + var13 / 2.0F, var18, -1);
      short var19 = 310;
      int var20 = var15 + (var13 - var19) / 2;
      int var21 = var4 + var17 + 30;
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      var1.blit(this.caseTexture, var20, var21, 0.0F, 0.0F, var19, var19, var19, var19);
      RenderSystem.disableBlend();
      int var22 = this.getOwnedCaseCount();
      int var23 = var21 + var19 + 20;
      String var24 = "В НАЛИЧИИ: " + var22 + " ШТ.";
      var12.drawCentered(var7, var24, var15 + var13 / 2.0F, var23, var22 > 0 ? -2307672 : -1096636);
      int var25 = var13 - 48;
      byte var26 = 60;
      int var27 = var15 + 24;
      int var28 = var4 + var14 - var26 - 30;
      boolean var29 = var22 > 0;
      boolean var30 = var29 && var5 >= var27 && var5 <= var27 + var25 && var6 >= var28 && var6 <= var28 + var26;
      this.openBtnHover = lerp(this.openBtnHover, var30 ? 1.0F : 0.0F, 0.25F);
      int var31 = var29 ? FLPVTopBar.interpolateColor(-2307672, -2307672, this.openBtnHover) : -14607081;
      int var32 = var29 ? -990520 : -12436946;
      var1.fill(var27, var28, var27 + var25, var28 + var26, var31);
      FLPVMenusDesign.drawOutline(var1, var27, var28, var25, var26, 2, var32);
      int var33 = var28 + (var26 - var11.getLineHeight()) / 2;
      var11.drawCentered(var7, "ОТКРЫТЬ КЕЙС", var27 + var25 / 2.0F, var33, var29 ? -1 : -7699842);
      int var34 = var15 + var13 + 36;
      int var35 = var2 - var34 - 52;
      var1.fill(var34, var4, var34 + var35, var4 + var14, -16251131);
      FLPVMenusDesign.drawOutline(var1, var34, var4, var35, var14, 2, -13620959);
      byte var38 = 56;
      var1.fill(var34, var4, var34 + var35, var4 + var38, -15659252);
      FLPVMenusDesign.drawOutline(var1, var34, var4, var35, var38, 2, -13620959);
      int var39 = var4 + (var38 - var8.getLineHeight()) / 2;
      var8.drawCentered(var7, "СОДЕРЖИМОЕ КЕЙСА", var34 + var35 / 2.0F, var39, -1);
      int var40 = var34 + 24;
      int var41 = var4 + var38 + 20;
      int var42 = var35 - 48;
      byte var43 = 4;
      byte var44 = 16;
      byte var45 = 16;
      int var46 = (var42 - (var43 - 1) * var44) / var43;
      byte var47 = 110;

      for (int var48 = 0; var48 < this.possibleDrops.size(); var48++) {
         FLPVCaseScreen.CaseDropItem var49 = this.possibleDrops.get(var48);
         int var50 = var48 / var43;
         int var51 = var48 % var43;
         int var52 = var40 + var51 * (var46 + var44);
         int var53 = var41 + var50 * (var47 + var45);
         int var54 = getRarityColor(var49.rarity);
         int var55 = getRarityGradient(var49.rarity);
         var1.fill(var52, var53, var52 + var46, var53 + var47, -15987959);
         var1.fillGradient(var52 + 2, var53 + 2, var52 + var46 - 2, var53 + var47 - 2, var55, -16251131);
         FLPVMenusDesign.drawOutline(var1, var52, var53, var46, var47, 1, var54);
         var1.fill(var52 + 2, var53 + var47 - 4, var52 + var46 - 2, var53 + var47, var54);
         int var56 = var53 + 14;
         String var57 = var49.name;
         int var58 = var46 - 54;
         if (var9.width(var57) > var58) {
            var57 = var9.wrap(var57, var58).get(0) + "...";
         }

         var9.draw(var7, var57, var52 + 12, var56, -1);
         int var59 = var56 + var9.getLineHeight() + 4;
         var10.draw(var7, getRarityRussianLabel(var49.rarity), var52 + 12, var59, var54);
         int var60 = var59 + var10.getLineHeight() + 3;
         var10.draw(var7, var49.type.toUpperCase(Locale.ROOT), var52 + 12, var60, -7699842);
         ResourceLocation var61 = FLPVInventoryScreen.getItemTextureForName(var49.name, var49.type);
         if (var61 != null) {
            byte var62 = 48;
            int var63 = var52 + var46 - var62 - 8;
            int var64 = var53 + (var47 - var62) / 2;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            var1.blit(var61, var63, var64, 0.0F, 0.0F, var62, var62, var62, var62);
            RenderSystem.disableBlend();
         } else {
            ItemStack var65 = FLPVKits.getKitItemStackForName(var49.name);
            if (var65 != null && !var65.isEmpty()) {
               var7.pushPose();
               var7.translate(var52 + var46 - 36, var53 + var47 / 2.0F - 16.0F, 100.0F);
               var7.scale(2.0F, 2.0F, 2.0F);
               var1.renderItem(var65, 0, 0);
               var7.popPose();
            }
         }
      }
   }

   private void renderRollingState(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6) {
      PoseStack var7 = var1.pose();
      FLPVFont var8 = FLPVFont.get(26.0F);
      FLPVFont var9 = FLPVFont.get(16.0F);
      FLPVFont var10 = FLPVFont.get(13.0F);
      short var11 = 1400;
      short var12 = 280;
      int var13 = var2 / 2 - var11 / 2;
      int var14 = var3 / 2 - var12 / 2 + 10;
      var8.drawCentered(var7, "ПРОКРУТКА ПРЕДМЕТОВ...", var2 / 2.0F, var14 - 60, -1);
      var1.fill(var13, var14, var13 + var11, var14 + var12, -16251131);
      FLPVMenusDesign.drawOutline(var1, var13, var14, var11, var12, 3, -2307672);
      FLPVMenusDesign.startScissor(this, var13 + 4, var14 + 4, var13 + var11 - 4, var14 + var12 - 4);
      short var15 = 200;
      short var16 = 230;
      byte var17 = 20;
      int var18 = var15 + var17;
      int var19 = var14 + 25;

      for (int var20 = 0; var20 < this.rouletteStrip.size(); var20++) {
         FLPVCaseScreen.RouletteCard var21 = this.rouletteStrip.get(var20);
         int var22 = (int)(var13 + var20 * var18 - this.scrollX);
         if (var22 + var15 >= var13 - 50 && var22 <= var13 + var11 + 50) {
            var1.fill(var22, var19, var22 + var15, var19 + var16, -15922167);
            var1.fillGradient(var22 + 2, var19 + 2, var22 + var15 - 2, var19 + var16 - 2, var21.bgGradient, -16251131);
            FLPVMenusDesign.drawOutline(var1, var22, var19, var15, var16, 2, var21.color);
            var1.fill(var22 + 2, var19 + var16 - 6, var22 + var15 - 2, var19 + var16, var21.color);
            int var23 = var19 + 16;

            for (String var26 : var9.wrap(var21.name, var15 - 20)) {
               var9.drawCentered(var7, var26, var22 + var15 / 2.0F, var23, -1);
               var23 += var9.getLineHeight() + 2;
            }

            ResourceLocation var33 = FLPVInventoryScreen.getItemTextureForName(var21.name, var21.type);
            if (var33 != null) {
               byte var34 = 80;
               int var27 = var22 + (var15 - var34) / 2;
               int var28 = var19 + 75;
               RenderSystem.enableBlend();
               RenderSystem.defaultBlendFunc();
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
               var1.blit(var33, var27, var28, 0.0F, 0.0F, var34, var34, var34, var34);
               RenderSystem.disableBlend();
            } else {
               ItemStack var35 = FLPVKits.getKitItemStackForName(var21.name);
               if (var35 != null && !var35.isEmpty()) {
                  var7.pushPose();
                  var7.translate(var22 + var15 / 2.0F - 28.0F, var19 + 95, 100.0F);
                  var7.scale(3.5F, 3.5F, 3.5F);
                  var1.renderItem(var35, 0, 0);
                  var7.popPose();
               }
            }

            int var36 = var19 + var16 - 44;
            var10.drawCentered(var7, getRarityRussianLabel(var21.rarity), var22 + var15 / 2.0F, var36, var21.color);
            var10.drawCentered(var7, var21.type.toUpperCase(Locale.ROOT), var22 + var15 / 2.0F, var36 + var10.getLineHeight() + 2, -7699842);
         }
      }

      FLPVMenusDesign.endScissor();
      int var29 = var13 + var11 / 2;
      byte var30 = 14;

      for (int var31 = 0; var31 < var30; var31++) {
         var1.fill(var29 - (var30 - var31), var14 + 4 + var31, var29 + (var30 - var31), var14 + 5 + var31, -2307672);
      }

      var1.fill(var29 - 1, var14 + 4, var29 + 1, var14 + var12 - 4, -1428371032);

      for (int var32 = 0; var32 < var30; var32++) {
         var1.fill(var29 - var32, var14 + var12 - 4 - (var30 - var32), var29 + var32, var14 + var12 - 3 - (var30 - var32), -2307672);
      }
   }

   private void renderWonState(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6) {
      PoseStack var7 = var1.pose();
      FLPVFont var8 = FLPVFont.get(34.0F);
      FLPVFont var9 = FLPVFont.get(22.0F);
      FLPVFont var10 = FLPVFont.get(22.0F);
      if (this.wonReward != null) {
         short var11 = 860;
         short var12 = 540;
         int var13 = var2 / 2 - var11 / 2;
         int var14 = var3 / 2 - var12 / 2 + 10;
         var1.fill(var13, var14, var13 + var11, var14 + var12, -16251131);
         var1.fillGradient(var13 + 2, var14 + 2, var13 + var11 - 2, var14 + var12 - 2, this.wonReward.bgGradient, -16251131);
         FLPVMenusDesign.drawOutline(var1, var13, var14, var11, var12, 3, this.wonReward.color);
         int var15 = var14 + 36;
         var8.drawCentered(var7, "ВЫ ВЫИГРАЛИ!", var2 / 2.0F, var15, -1);
         short var16 = 320;
         var1.fill(var2 / 2 - var16 / 2, var15 + var8.getLineHeight() + 8, var2 / 2 + var16 / 2, var15 + var8.getLineHeight() + 12, this.wonReward.color);
         int var17 = var15 + var8.getLineHeight() + 42;
         var8.drawCentered(var7, this.wonReward.name.toUpperCase(Locale.ROOT), var2 / 2.0F, var17, this.wonReward.color);
         int var18 = var17 + var8.getLineHeight() + 14;
         String var19 = "РЕДКОСТЬ: " + getRarityRussianLabel(this.wonReward.rarity) + "  |  ТИП: " + this.wonReward.type.toUpperCase(Locale.ROOT);
         var9.drawCentered(var7, var19, var2 / 2.0F, var18, -1);
         ResourceLocation var20 = FLPVInventoryScreen.getItemTextureForName(this.wonReward.name, this.wonReward.type);
         if (var20 != null) {
            short var21 = 160;
            int var22 = var2 / 2 - var21 / 2;
            int var23 = var18 + 40;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            var1.blit(var20, var22, var23, 0.0F, 0.0F, var21, var21, var21, var21);
            RenderSystem.disableBlend();
         } else {
            ItemStack var35 = FLPVKits.getKitItemStackForName(this.wonReward.name);
            if (var35 != null && !var35.isEmpty()) {
               var7.pushPose();
               var7.translate(var2 / 2.0F - 32.0F, var18 + 55, 100.0F);
               var7.scale(4.0F, 4.0F, 4.0F);
               var1.renderItem(var35, 0, 0);
               var7.popPose();
            }
         }

         short var36 = 320;
         byte var37 = 64;
         byte var38 = 40;
         int var24 = var14 + var12 - var37 - 44;
         int var25 = var2 / 2 - var36 - var38 / 2;
         int var26 = var2 / 2 + var38 / 2;
         boolean var27 = var5 >= var25 && var5 <= var25 + var36 && var6 >= var24 && var6 <= var24 + var37;
         boolean var28 = var5 >= var26 && var5 <= var26 + var36 && var6 >= var24 && var6 <= var24 + var37;
         this.toItemBtnHover = lerp(this.toItemBtnHover, var27 ? 1.0F : 0.0F, 0.25F);
         this.openMoreBtnHover = lerp(this.openMoreBtnHover, var28 ? 1.0F : 0.0F, 0.25F);
         int var29 = FLPVTopBar.interpolateColor(-2307672, -2307672, this.toItemBtnHover);
         var1.fill(var25, var24, var25 + var36, var24 + var37, var29);
         FLPVMenusDesign.drawOutline(var1, var25, var24, var36, var37, 2, -990520);
         int var30 = var24 + (var37 - var10.getLineHeight()) / 2;
         var10.drawCentered(var7, "ПЕРЕЙТИ К ПРЕДМЕТУ", var25 + var36 / 2.0F, var30, -1);
         int var31 = this.getOwnedCaseCount();
         String var32 = var31 > 0 ? "ОТКРЫТЬ ЕЩЕ (" + var31 + ")" : "В ИНВЕНТАРЬ";
         int var33 = FLPVTopBar.interpolateColor(-15001837, -14607081, this.openMoreBtnHover);
         var1.fill(var26, var24, var26 + var36, var24 + var37, var33);
         FLPVMenusDesign.drawOutline(var1, var26, var24, var36, var37, 2, -7699842);
         int var34 = var24 + (var37 - var10.getLineHeight()) / 2;
         var10.drawCentered(var7, var32, var26 + var36 / 2.0F, var34, -1);
      }
   }

   @Override
   protected boolean onMenuMouseClicked(int var1, int var2, int var3) {
      if (var3 != 0) {
         return false;
      } else {
         float var4 = this.getScale();
         int var5 = (int)(this.width / var4);
         int var6 = (int)(this.height / var4);
         byte var7 = 122;
         FLPVFont var8 = FLPVFont.get(28.0F);
         int var9 = var7 + var8.getLineHeight() + 8;
         int var10 = var9 + 24;
         if (this.currentState == FLPVCaseScreen.State.PREVIEW) {
            short var11 = 460;
            int var12 = var6 - var10 - 40;
            byte var13 = 52;
            int var15 = var11 - 48;
            byte var16 = 60;
            int var17 = var13 + 24;
            int var18 = var10 + var12 - var16 - 30;
            if (var1 >= var17 && var1 <= var17 + var15 && var2 >= var18 && var2 <= var18 + var16) {
               int var19 = this.getOwnedCaseCount();
               if (var19 > 0) {
                  FLPVMenusDesign.playClickSound();
                  if (!FLPVNetwork.sendToServerSafe(new OpenCaseRequestPacket(this.caseName))) {
                     this.feedbackMessage = "НЕТ ПОДКЛЮЧЕНИЯ К СЕРВЕРУ! ВОЙДИТЕ В ИГРУ ДЛЯ ОТКРЫТИЯ КЕЙСА.";
                     this.feedbackTimer = 100;
                  }
               } else {
                  this.feedbackMessage = "У ВАС НЕТ ЭТОГО КЕЙСА! ПРИОБРЕТИТЕ ЕГО В МАГАЗИНЕ.";
                  this.feedbackTimer = 100;
               }

               return true;
            }
         } else if (this.currentState == FLPVCaseScreen.State.WON) {
            short var21 = 860;
            short var22 = 540;
            int var23 = var6 / 2 - var22 / 2 + 10;
            short var14 = 320;
            byte var24 = 64;
            byte var25 = 40;
            int var26 = var23 + var22 - var24 - 44;
            int var27 = var5 / 2 - var14 - var25 / 2;
            int var28 = var5 / 2 + var25 / 2;
            if (var1 >= var27 && var1 <= var27 + var14 && var2 >= var26 && var2 <= var26 + var24) {
               FLPVMenusDesign.playClickSound();
               String var29 = this.wonReward != null ? this.wonReward.name : null;
               Minecraft.getInstance().setScreen(new FLPVInventoryScreen(var29));
               return true;
            }

            if (var1 >= var28 && var1 <= var28 + var14 && var2 >= var26 && var2 <= var26 + var24) {
               FLPVMenusDesign.playClickSound();
               int var20 = this.getOwnedCaseCount();
               if (var20 > 0) {
                  this.currentState = FLPVCaseScreen.State.PREVIEW;
               } else {
                  Minecraft.getInstance().setScreen(new FLPVInventoryScreen());
               }

               return true;
            }
         }

         return false;
      }
   }

   private static int getRarityColor(String var0) {
      if (var0 == null) {
         return -9409946;
      } else {
         String var1 = var0.toUpperCase(Locale.ROOT);

         return switch (var1) {
            case "COVERT" -> -1096636;
            case "CLASSIFIED" -> -2537745;
            case "RARE" -> -12877066;
            case "UNCOMMON" -> -14498466;
            default -> -9409946;
         };
      }
   }

   private static int getRarityGradient(String var0) {
      if (var0 == null) {
         return 577792614;
      } else {
         String var1 = var0.toUpperCase(Locale.ROOT);

         return switch (var1) {
            case "COVERT" -> 1156531268;
            case "CLASSIFIED" -> 1155090159;
            case "RARE" -> 1144750838;
            case "UNCOMMON" -> 1143129438;
            default -> 577792614;
         };
      }
   }

   private static String getRarityRussianLabel(String var0) {
      if (var0 == null) {
         return "ОБЫЧНОЕ";
      } else {
         String var1 = var0.toUpperCase(Locale.ROOT);

         return switch (var1) {
            case "COVERT" -> "ТАЙНОЕ";
            case "CLASSIFIED" -> "ЗАСЕКРЕЧЕННОЕ";
            case "RARE" -> "РЕДКОЕ";
            case "UNCOMMON" -> "АРМЕЙСКОЕ";
            default -> "БАЗОВОЕ";
         };
      }
   }

   private static float lerp(float var0, float var1, float var2) {
      return var0 + (var1 - var0) * var2;
   }

   public static final class CaseDropItem {
      public final String name;
      public final String rarity;
      public final String type;
      public final int color;
      public final int bgGradient;

      public CaseDropItem(String var1, String var2, String var3, int var4, int var5) {
         this.name = var1;
         this.rarity = var2;
         this.type = var3;
         this.color = var4;
         this.bgGradient = var5;
      }
   }

   public static final class RouletteCard {
      public final String name;
      public final String rarity;
      public final String type;
      public final int color;
      public final int bgGradient;

      public RouletteCard(String var1, String var2, String var3, int var4, int var5) {
         this.name = var1;
         this.rarity = var2;
         this.type = var3;
         this.color = var4;
         this.bgGradient = var5;
      }
   }

   public static enum State {
      PREVIEW,
      OPENING_INTRO,
      ROLLING,
      WON;
   }
}
