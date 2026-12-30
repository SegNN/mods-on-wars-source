package com.flpv.client.gui.menu;

import com.flpv.client.FLPVClientData;
import com.flpv.client.ui.FLPVFont;
import com.flpv.network.ConvertCoinsC2SPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.PurchaseCasePacket;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class FLPVShopScreen extends FLPVTitleBaseScreen {
   private final FLPVShopScreen.ShopCase[] shopCases = new FLPVShopScreen.ShopCase[]{
      new FLPVShopScreen.ShopCase(2, "КЕЙС НОЖЕВОЙ", 175, new ResourceLocation("flpv", "textures/gui/cases/case_3.png")),
      new FLPVShopScreen.ShopCase(0, "КЕЙС ОБВЕСЫ", 80, new ResourceLocation("flpv", "textures/gui/cases/case_2.png")),
      new FLPVShopScreen.ShopCase(1, "КЕЙС ТЕХ.ОБВЕСЫ", 80, new ResourceLocation("flpv", "textures/gui/cases/case_1.png")),
      new FLPVShopScreen.ShopCase(3, "КЕЙС ДОП.ОРУЖИЕ", 80, new ResourceLocation("flpv", "textures/gui/cases/case_4.png"))
   };
   private static final ResourceLocation TEX_OFFER_SSO = new ResourceLocation("flpv", "textures/gui/shop/offer_sso.png");
   private static final ResourceLocation TEX_OFFER_PATCH = new ResourceLocation("flpv", "textures/gui/shop/offer_custom_patch.png");
   private float ssoBtnHover = 0.0F;
   private float patchBtnHover = 0.0F;
   public static final int RATE_COIN_TO_DOLLARS = 15;
   private int exchangeAmount = 100;
   private float exConvertBtnHover = 0.0F;
   private double scrollY = 0.0;
   private double targetScrollY = 0.0;
   private boolean confirmDialogOpen = false;
   private int pendingItemType = -1;
   private String pendingItemName = "";
   private int pendingItemPrice = 0;
   private int pendingExchangeDollars = 0;
   private float yesBtnHover = 0.0F;
   private float noBtnHover = 0.0F;
   public static boolean showPurchaseToast = false;
   public static boolean isToastError = false;
   public static String toastTitle = "";
   public static String toastSub = "";
   public static long toastStartTime = 0L;
   private final FLPVShopScreen.StarParticle[] stars = new FLPVShopScreen.StarParticle[28];

   private void resetStar(FLPVShopScreen.StarParticle var1, boolean var2) {
      var1.x = (float)(Math.random() * 1920.0);
      var1.y = var2 ? (float)(Math.random() * 1080.0) : -15.0F;
      var1.speed = 0.4F + (float)(Math.random() * 0.6F);
      var1.size = 2.5F + (float)(Math.random() * 3.5);
      var1.phase = (float)(Math.random() * Math.PI * 2.0);
      var1.lifeSpeed = 0.02F + (float)(Math.random() * 0.025F);
   }

   private void renderBackgroundStars(GuiGraphics var1, int var2, int var3) {
      for (FLPVShopScreen.StarParticle var7 : this.stars) {
         var7.y = var7.y + var7.speed;
         var7.x = var7.x + (float)Math.sin(var7.phase) * 0.25F;
         var7.phase = var7.phase + var7.lifeSpeed;
         if (var7.y > var3 + 20.0F) {
            this.resetStar(var7, false);
         }

         float var8 = (float)Math.sin(var7.phase);
         if (!(var8 <= 0.0F)) {
            int var9 = (int)(Math.min(1.0F, var8) * 190.0F);
            if (var9 >= 5) {
               int var10 = var9 << 24 | 14469544;
               int var11 = var9 / 3 << 24 | 14469544;
               int var12 = (int)var7.x;
               int var13 = (int)var7.y;
               int var14 = Math.round(var7.size);
               var1.fill(var12 - var14, var13, var12 + var14 + 1, var13 + 1, var10);
               var1.fill(var12, var13 - var14, var12 + 1, var13 + var14 + 1, var10);
               var1.fill(var12 - 1, var13 - 1, var12 + 2, var13 + 2, -1);
               var1.fill(var12 - var14 - 1, var13 - 1, var12 + var14 + 2, var13 + 2, var11);
            }
         }
      }
   }

   public FLPVShopScreen() {
      super(Component.literal("FrontPole Shop"), FLPVTopBar.NavTab.SHOP);

      for (int var1 = 0; var1 < this.stars.length; var1++) {
         this.stars[var1] = new FLPVShopScreen.StarParticle();
         this.resetStar(this.stars[var1], true);
      }
   }

   public void onPurchaseResult(int var1, boolean var2) {
      if (var2) {
         triggerPurchaseToast(var1);
         FLPVMenusDesign.playClickSound();
      }
   }

   public static void triggerPurchaseToast(int var0) {
      showPurchaseToast = true;
      toastStartTime = System.currentTimeMillis();
      if (var0 == 99) {
         toastTitle = "ОБМЕН УСПЕШЕН!";
         toastSub = "БАЛАНС ДОЛЛАРОВ ПОПОЛНЕН";
      } else if (var0 == 10) {
         toastTitle = "ПОКУПКА УСПЕШНА!";
         toastSub = "ССО (СИЛЫ СПЕЦИАЛЬНЫХ ОПЕРАЦИЙ)";
      } else if (var0 == 11) {
         toastTitle = "ПОКУПКА УСПЕШНА!";
         toastSub = "КАСТОМНАЯ НАШИВКА ДОБАВЛЕНА";
      } else {
         String[] var1 = new String[]{"КЕЙС ОБВЕСЫ", "КЕЙС ТЕХ.ОБВЕСЫ", "КЕЙС НОЖЕВОЙ", "КЕЙС ДОП.ОРУЖИЕ", "КЕЙС ИМПУЛЬС"};
         String var2 = var0 >= 0 && var0 < var1.length ? var1[var0] : "КЕЙС";
         toastTitle = "ПОКУПКА УСПЕШНА!";
         toastSub = var2 + " ДОБАВЛЕН В ИНВЕНТАРЬ";
      }
   }

   private static String formatMoney(int var0) {
      return String.format(Locale.US, "%,d", var0).replace(',', ' ');
   }

   @Override
   protected void renderMenuContent(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6) {
      PoseStack var7 = var1.pose();
      Minecraft var8 = Minecraft.getInstance();
      int var9 = this.calculateMaxScroll();
      if (this.targetScrollY > var9) {
         this.targetScrollY = var9;
      }

      if (this.targetScrollY < 0.0) {
         this.targetScrollY = 0.0;
      }

      this.scrollY = this.scrollY + (this.targetScrollY - this.scrollY) * 0.35;
      FLPVFont var10 = FLPVFont.get(28.0F);
      FLPVFont var11 = FLPVFont.get(22.0F);
      FLPVFont var12 = FLPVFont.get(22.0F);
      FLPVFont var13 = FLPVFont.get(26.0F);
      FLPVFont var14 = FLPVFont.get(24.0F);
      FLPVFont var15 = FLPVFont.get(18.0F);
      FLPVFont var16 = FLPVFont.get(19.0F);
      FLPVFont var17 = FLPVFont.get(24.0F);
      FLPVFont var18 = FLPVFont.get(16.0F);
      FLPVFont var19 = FLPVFont.get(22.0F);
      FLPVFont var20 = FLPVFont.get(14.0F);
      this.renderBackgroundStars(var1, var2, var3);
      var1.fillGradient(0, 98, var2, var3, 1142692116, -587202560);
      byte var21 = 98;
      boolean var23 = !this.confirmDialogOpen && var4 >= 0 && var4 <= var2 && var5 >= var21 && var5 <= var3;
      FLPVMenusDesign.startScissor(this, 0, var21, var2, var3);
      var7.pushPose();
      var7.translate(0.0, -this.scrollY, 0.0);
      int var24 = (int)(var5 + this.scrollY);
      int var25 = FLPVMenusDesign.drawHeaderBar(var1, var10, "КЕЙСЫ", var2);
      int var26 = this.shopCases.length;
      short var27 = 350;
      short var28 = 430;
      byte var29 = 32;
      int var30 = var26 * var27 + (var26 - 1) * var29;
      int var31 = var2 / 2 - var30 / 2;
      int var32 = var25 + 30;

      for (int var33 = 0; var33 < this.shopCases.length; var33++) {
         FLPVShopScreen.ShopCase var34 = this.shopCases[var33];
         int var35 = var31 + var33 * (var27 + var29);
         boolean var37 = var23 && var4 >= var35 && var4 <= var35 + var27 && var24 >= var32 && var24 <= var32 + var28;
         var34.hoverAnim = lerp(var34.hoverAnim, var37 ? 1.0F : 0.0F, 0.25F);
         var1.fill(var35, var32, var35 + var27, var32 + var28, -16251131);
         int var38 = FLPVTopBar.interpolateColor(-13620959, -2307672, var34.hoverAnim);
         FLPVMenusDesign.drawOutline(var1, var35, var32, var27, var28, var37 ? 2 : 1, var38);
         int var39 = var27 - 36;
         byte var40 = 48;
         int var41 = var35 + 18;
         int var42 = var32 + var28 - var40 - 18;
         boolean var43 = var23 && var4 >= var41 && var4 <= var41 + var39 && var24 >= var42 && var24 <= var42 + var40;
         var34.btnHoverAnim = lerp(var34.btnHoverAnim, var43 ? 1.0F : 0.0F, 0.25F);
         int var44 = FLPVTopBar.interpolateColor(-2307672, -2307672, var34.btnHoverAnim);
         var1.fill(var41, var42, var41 + var39, var42 + var40, var44);
         FLPVMenusDesign.drawOutline(var1, var41, var42, var39, var40, 2, -990520);
         var19.drawCentered(var7, "КУПИТЬ", var41 + var39 / 2.0F, var42 + (var40 - var19.getLineHeight()) / 2, -1);
         int var45 = var42 - var32;
         short var46 = 175;
         int var47 = var11.getLineHeight();
         int var48 = var12.getLineHeight();
         int var49 = var34.caseType != 2 ? var20.getLineHeight() + 4 : 0;
         byte var50 = 6;
         byte var51 = 6;
         int var52 = var46 + var50 + var47 + var51 + var48 + var49;
         int var53 = var32 + (var45 - var52) / 2;
         int var54 = var35 + (var27 - var46) / 2;
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         var1.blit(var34.texture, var54, var53, 0.0F, 0.0F, var46, var46, var46, var46);
         RenderSystem.disableBlend();
         int var56 = var53 + var46 + var50;
         var11.drawCentered(var7, var34.caseName, var35 + var27 / 2.0F, var56, -1);
         String var57 = String.valueOf(var34.price);
         byte var58 = 22;
         byte var59 = 6;
         int var60 = var12.width(var57) + var59 + var58;
         int var61 = var35 + (var27 - var60) / 2;
         int var62 = var56 + var47 + var51;
         var12.draw(var7, var57, var61, var62, -1);
         int var63 = var61 + var12.width(var57) + var59;
         int var64 = var62 + (var12.getLineHeight() - var58) / 2;
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         var1.blit(FLPVMenusDesign.TEX_COIN, var63, var64, 0.0F, 0.0F, var58, var58, var58, var58);
         RenderSystem.disableBlend();
         if (var34.caseType != 2) {
            int var65 = var62 + var48 + 4;
            var20.drawCentered(var7, "ПРЕДМЕТЫ НА 30 ДНЕЙ", var35 + var27 / 2.0F, var65, -7371918);
         }
      }

      int var146 = var32 + var28 + 34;
      byte var147 = 46;
      var1.fill(0, var146, var2, var146 + 3, -2307672);
      var1.fill(0, var146 + 3, var2, var146 + var147 - 3, -586084596);
      var1.fill(0, var146 + var147 - 3, var2, var146 + var147, -2307672);
      int var148 = var146 + (var147 - var10.getLineHeight()) / 2;
      var10.drawCentered(var7, "СПЕЦИАЛЬНЫЕ ПРЕДЛОЖЕНИЯ", var2 / 2.0F, var148, -1);
      short var149 = 220;
      int var150 = var146 + var147 + 28;
      var1.fill(var31, var150, var31 + var30, var150 + var149, -16251131);
      FLPVMenusDesign.drawOutline(var1, var31, var150, var30, var149, 2, -13620959);
      int var151 = var149 - 32;
      int var152 = var31 + 24;
      int var153 = var150 + 16;
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      var1.blit(TEX_OFFER_SSO, var152, var153, 0.0F, 0.0F, var151, var151, var151, var151);
      RenderSystem.disableBlend();
      int var154 = var152 + var151 + 28;
      int var155 = var150 + 18;
      var17.draw(var7, "ССО (СИЛЫ СПЕЦИАЛЬНЫХ ОПЕРАЦИЙ)", var154, var155, -2307672);
      String[] var156 = new String[]{
         "• Спец. нашивка",
         "• Возможность создать ССО сквад (визуально отличается)",
         "• Кастомный командирский кит",
         "• Отображение на карте всех участников ССО",
         "• Иконка в табе как основателя ССО (кастомно рисуют под вас)"
      };
      int var157 = var155 + var17.getLineHeight() + 10;

      for (String var164 : var156) {
         var18.draw(var7, var164, var154, var157, -3885923);
         var157 += var18.getLineHeight() + 4;
      }

      short var159 = 220;
      byte var161 = 56;
      int var163 = var31 + var30 - var159 - 28;
      int var165 = var150 + (var149 - var161) / 2 + 16;
      String var166 = "3000";
      String var167 = " / МЕС.";
      int var168 = var12.width(var166) + 8 + 24 + 6 + var18.width(var167);
      int var169 = var163 + (var159 - var168) / 2;
      int var55 = var165 - var12.getLineHeight() - 14;
      var12.draw(var7, var166, var169, var55, -1);
      var1.blit(FLPVMenusDesign.TEX_COIN, var169 + var12.width(var166) + 8, var55 + (var12.getLineHeight() - 24) / 2, 0.0F, 0.0F, 24, 24, 24, 24);
      var18.draw(var7, var167, var169 + var12.width(var166) + 8 + 24 + 6, var55 + (var12.getLineHeight() - var18.getLineHeight()) / 2, -3885923);
      boolean var170 = var23 && var4 >= var163 && var4 <= var163 + var159 && var24 >= var165 && var24 <= var165 + var161;
      this.ssoBtnHover = lerp(this.ssoBtnHover, var170 ? 1.0F : 0.0F, 0.25F);
      int var171 = FLPVTopBar.interpolateColor(-2307672, -2307672, this.ssoBtnHover);
      var1.fill(var163, var165, var163 + var159, var165 + var161, var171);
      FLPVMenusDesign.drawOutline(var1, var163, var165, var159, var161, 2, -990520);
      var19.drawCentered(var7, "КУПИТЬ", var163 + var159 / 2.0F, var165 + (var161 - var19.getLineHeight()) / 2, -1);
      short var172 = 220;
      int var173 = var150 + var149 + 24;
      var1.fill(var31, var173, var31 + var30, var173 + var172, -16251131);
      FLPVMenusDesign.drawOutline(var1, var31, var173, var30, var172, 2, -13620959);
      int var174 = var172 - 32;
      int var175 = var31 + 24;
      int var176 = var173 + 16;
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      var1.blit(TEX_OFFER_PATCH, var175, var176, 0.0F, 0.0F, var174, var174, var174, var174);
      RenderSystem.disableBlend();
      int var177 = var175 + var174 + 28;
      int var178 = var173 + 18;
      var17.draw(var7, "КАСТОМНАЯ НАШИВКА", var177, var178, -2307672);
      int var66 = var178 + var17.getLineHeight() + 10;
      var18.draw(var7, "Выделитесь среди других! Создайте свою уникальную нашивку, которая будет с вами навсегда.", var177, var66, -3885923);
      int var67 = var163 - var177 - 24;
      byte var68 = 74;
      int var70 = var66 + var18.getLineHeight() + 16;
      var1.fill(var177, var70, var177 + var67, var70 + var68, 857479444);
      FLPVMenusDesign.drawOutline(var1, var177, var70, var67, var68, 1, -1998796376);
      byte var71 = 22;
      int var72 = var177 + 14;
      int var73 = var70 + 14;
      FLPVMenusDesign.drawOutline(var1, var72, var73, var71, var71, 1, -2307672);
      var20.drawCentered(var7, "i", var72 + var71 / 2.0F, var73 + (var71 - var20.getLineHeight()) / 2, -2307672);
      int var74 = var72 + var71 + 14;
      String var75 = "Её можно купить и отрисовать 1 раз. После она сохранится такой навсегда —";
      String var76 = "если захотите изменить, нужно будет купить новую и потом экипировать её.";
      var20.draw(var7, var75, var74, var70 + 14, -2307672);
      var20.draw(var7, var76, var74, var70 + 14 + var20.getLineHeight() + 4, -2307672);
      int var77 = var173 + (var172 - var161) / 2 + 16;
      String var78 = "200";
      int var79 = var163 + (var159 - (var12.width(var78) + 8 + 24)) / 2;
      int var80 = var77 - var12.getLineHeight() - 14;
      var12.draw(var7, var78, var79, var80, -1);
      var1.blit(FLPVMenusDesign.TEX_COIN, var79 + var12.width(var78) + 8, var80 + (var12.getLineHeight() - 24) / 2, 0.0F, 0.0F, 24, 24, 24, 24);
      boolean var81 = var23 && var4 >= var163 && var4 <= var163 + var159 && var24 >= var77 && var24 <= var77 + var161;
      this.patchBtnHover = lerp(this.patchBtnHover, var81 ? 1.0F : 0.0F, 0.25F);
      int var82 = FLPVTopBar.interpolateColor(-2307672, -2307672, this.patchBtnHover);
      var1.fill(var163, var77, var163 + var159, var77 + var161, var82);
      FLPVMenusDesign.drawOutline(var1, var163, var77, var159, var161, 2, -990520);
      var19.drawCentered(var7, "КУПИТЬ", var163 + var159 / 2.0F, var77 + (var161 - var19.getLineHeight()) / 2, -1);
      int var83 = var173 + var172 + 34;
      byte var84 = 46;
      var1.fill(0, var83, var2, var83 + 3, -10496);
      var1.fill(0, var83 + 3, var2, var83 + var84 - 3, -585558767);
      var1.fill(0, var83 + var84 - 3, var2, var83 + var84, -10496);
      int var85 = var83 + (var84 - var10.getLineHeight()) / 2;
      var10.drawCentered(var7, "ОБМЕН ВАЛЮТЫ (ЗОЛОТЫЕ МОНЕТЫ → ДОЛЛАРЫ $)", var2 / 2.0F, var85, -10496);
      short var87 = 210;
      int var89 = var83 + var84 + 24;
      var1.fill(var31, var89, var31 + var30, var89 + var87, -16119801);
      FLPVMenusDesign.drawOutline(var1, var31, var89, var30, var87, 2, -10496);
      int var90 = var89 + 18;
      String var91 = "КУРС: 1 ЗОЛОТАЯ МОНЕТА = 15$ (5 РУБЛЕЙ)";
      var17.draw(var7, var91, var31 + 28, var90, -10496);
      int var92 = FLPVClientData.coins;
      boolean var93 = var92 >= this.exchangeAmount || var8.getConnection() == null;
      String var94 = "ВАШ БАЛАНС: " + var92 + " МОНЕТ";
      int var95 = var93 ? -1 : -1096636;
      int var96 = var17.width(var94);
      var17.draw(var7, var94, var31 + var30 - var96 - 28, var90, var95);
      if (this.exchangeAmount < 1) {
         this.exchangeAmount = 1;
      }

      int var97 = var90 + var17.getLineHeight() + 20;
      byte var98 = 6;
      byte var99 = 60;
      byte var100 = 38;
      short var101 = 160;
      int var102 = var31 + 28;
      this.renderMiniBtn(var1, var7, var18, "-100", var102, var97, var99, var100, var23, var4, var24);
      int var103 = var102 + var99 + var98;
      this.renderMiniBtn(var1, var7, var18, "-10", var103, var97, var99, var100, var23, var4, var24);
      var103 += var99 + var98;
      this.renderMiniBtn(var1, var7, var18, "-1", var103, var97, var99, var100, var23, var4, var24);
      var103 += var99 + var98;
      var1.fill(var103, var97, var103 + var101, var97 + var100, -15264752);
      FLPVMenusDesign.drawOutline(var1, var103, var97, var101, var100, 1, -10496);
      String var104 = this.exchangeAmount + " ⛁";
      var11.drawCentered(var7, var104, var103 + var101 / 2.0F, var97 + (var100 - var11.getLineHeight()) / 2, -10496);
      var103 += var101 + var98;
      this.renderMiniBtn(var1, var7, var18, "+1", var103, var97, var99, var100, var23, var4, var24);
      var103 += var99 + var98;
      this.renderMiniBtn(var1, var7, var18, "+10", var103, var97, var99, var100, var23, var4, var24);
      var103 += var99 + var98;
      this.renderMiniBtn(var1, var7, var18, "+100", var103, var97, var99, var100, var23, var4, var24);
      var103 += var99 + var98;
      this.renderMiniBtn(var1, var7, var18, "МАКС", var103, var97, var99 + 10, var100, var23, var4, var24);
      var103 += var99 + 10 + var98;
      long var105 = this.exchangeAmount * 15L;
      int var107 = this.exchangeAmount * 5;
      String var108 = "➔  +" + formatMoney((int)var105) + "$ (" + var107 + " ₽)";
      int var109 = var103 + 16;
      var13.draw(var7, var108, var109, var97 + (var100 - var13.getLineHeight()) / 2, -14498466);
      int var110 = var30 - 56;
      byte var111 = 50;
      int var112 = var31 + 28;
      int var113 = var89 + var87 - var111 - 20;
      boolean var114 = var23 && var4 >= var112 && var4 <= var112 + var110 && var24 >= var113 && var24 <= var113 + var111;
      this.exConvertBtnHover = lerp(this.exConvertBtnHover, var114 ? 1.0F : 0.0F, 0.25F);
      int var115 = var93 ? FLPVTopBar.interpolateColor(-13883873, -10597326, this.exConvertBtnHover) : -14020592;
      int var116 = var93 ? (var114 ? -8090 : -10496) : -1096636;
      var1.fill(var112, var113, var112 + var110, var113 + var111, var115);
      FLPVMenusDesign.drawOutline(var1, var112, var113, var110, var111, 2, var116);
      String var117 = var93
         ? "ОБМЕНЯТЬ " + this.exchangeAmount + " МОНЕТ НА +" + formatMoney((int)var105) + "$"
         : "НЕ ХВАТАЕТ МОНЕТ (НУЖНО " + this.exchangeAmount + " ⛁)";
      int var118 = var93 ? -1 : -1096636;
      var19.drawCentered(var7, var117, var112 + var110 / 2.0F, var113 + (var111 - var19.getLineHeight()) / 2, var118);
      var7.popPose();
      FLPVMenusDesign.endScissor();
      if (this.confirmDialogOpen) {
         var1.fill(0, 0, var2, var3, -872415232);
         short var119 = 700;
         short var120 = 400;
         int var121 = var2 / 2 - var119 / 2;
         int var122 = var3 / 2 - var120 / 2 + 20;
         boolean var123 = this.pendingItemType == 99;
         var1.fill(var121, var122, var121 + var119, var122 + var120, -16251131);
         var1.fillGradient(var121 + 2, var122 + 2, var121 + var119 - 2, var122 + var120 - 2, -15527667, -16251131);
         int var124 = var123 ? -10496 : -2307672;
         FLPVMenusDesign.drawOutline(var1, var121, var122, var119, var120, 2, var124);
         int var125 = var122 + 36;
         String var126 = var123 ? "ПОДТВЕРЖДЕНИЕ ОБМЕНА ВАЛЮТЫ" : "ВЫ ТОЧНО ХОТИТЕ ПРИОБРЕСТИ?";
         var14.drawCentered(var7, var126, var2 / 2.0F, var125, -1);
         var1.fill(var121 + 60, var125 + var14.getLineHeight() + 10, var121 + var119 - 60, var125 + var14.getLineHeight() + 13, var124);
         int var127 = var125 + var14.getLineHeight() + 32;
         if (var123) {
            var15.drawCentered(var7, "ОТДАЕТЕ: " + this.pendingItemPrice + " ЗОЛОТЫХ МОНЕТ (" + this.pendingItemPrice * 5 + " ₽)", var2 / 2.0F, var127, -10496);
            var15.drawCentered(
               var7, "ПОЛУЧИТЕ: +" + formatMoney(this.pendingExchangeDollars) + "$", var2 / 2.0F, var127 + var15.getLineHeight() + 10, -14498466
            );
         } else {
            var15.drawCentered(var7, "ПРЕДМЕТ: " + this.pendingItemName, var2 / 2.0F, var127, -1);
            var15.drawCentered(var7, "СТОИМОСТЬ: " + this.pendingItemPrice + " МОНЕТ", var2 / 2.0F, var127 + var15.getLineHeight() + 10, -2307672);
         }

         int var128 = FLPVClientData.coins;
         boolean var129 = var128 >= this.pendingItemPrice || var8.getConnection() == null;
         int var130 = var129 ? -7699842 : -1096636;
         String var131 = "ВАШ БАЛАНС: " + var128 + " МОНЕТ" + (!var129 ? " (НЕ ХВАТАЕТ!)" : "");
         int var132 = var123 ? var127 + (var15.getLineHeight() + 10) * 2 : var127 + (var15.getLineHeight() + 10) * 2;
         var15.drawCentered(var7, var131, var2 / 2.0F, var132, var130);
         short var133 = 240;
         byte var134 = 56;
         byte var135 = 40;
         int var136 = var2 / 2 - (var133 * 2 + var135) / 2;
         int var137 = var122 + var120 - var134 - 32;
         int var139 = var136 + var133 + var135;
         boolean var140 = var4 >= var136 && var4 <= var136 + var133 && var5 >= var137 && var5 <= var137 + var134;
         boolean var141 = var4 >= var139 && var4 <= var139 + var133 && var5 >= var137 && var5 <= var137 + var134;
         this.yesBtnHover = lerp(this.yesBtnHover, var140 ? 1.0F : 0.0F, 0.25F);
         this.noBtnHover = lerp(this.noBtnHover, var141 ? 1.0F : 0.0F, 0.25F);
         int var142 = var129 ? FLPVTopBar.interpolateColor(-2307672, -2307672, this.yesBtnHover) : -14020592;
         int var143 = var129 ? (var123 ? -10496 : -990520) : -1096636;
         var1.fill(var136, var137, var136 + var133, var137 + var134, var142);
         FLPVMenusDesign.drawOutline(var1, var136, var137, var133, var134, 2, var143);
         String var144 = var129 ? (var123 ? "ОБМЕНЯТЬ" : "ДА") : "НЕ ХВАТАЕТ МОНЕТ";
         var14.drawCentered(var7, var144, var136 + var133 / 2.0F, var137 + (var134 - var14.getLineHeight()) / 2, var129 ? -1 : -1096636);
         int var145 = FLPVTopBar.interpolateColor(-15133167, -14080995, this.noBtnHover);
         var1.fill(var139, var137, var139 + var133, var137 + var134, var145);
         FLPVMenusDesign.drawOutline(var1, var139, var137, var133, var134, 2, -10529981);
         var14.drawCentered(var7, "ОТМЕНА", var139 + var133 / 2.0F, var137 + (var134 - var14.getLineHeight()) / 2, -1);
      }

      if (showPurchaseToast) {
         long var186 = System.currentTimeMillis() - toastStartTime;
         if (var186 > 4500L) {
            showPurchaseToast = false;
         } else {
            float var187 = 1.0F;
            if (var186 < 300L) {
               var187 = (float)var186 / 300.0F;
            } else if (var186 > 4000L) {
               var187 = 1.0F - (float)(var186 - 4000L) / 500.0F;
            }

            int var188 = Math.max(var16.width(toastTitle), var18.width(toastSub));
            int var189 = Math.max(460, var188 + 16 + 56 + 16 + 32);
            byte var190 = 90;
            int var191 = var2 - var189 - 32;
            int var192 = (int)(var2 - (var2 - var191) * var187);
            short var193 = 130;
            int var194 = isToastError ? -1096636 : -14498466;
            int var195 = isToastError ? 1156531268 : 1143129438;
            int var196 = isToastError ? -15070711 : -16377332;
            var1.fill(var192, var193, var192 + var189, var193 + var190, -16251131);
            var1.fillGradient(var192 + 2, var193 + 2, var192 + var189 - 2, var193 + var190 - 2, var195, var196);
            FLPVMenusDesign.drawOutline(var1, var192, var193, var189, var190, 2, var194);
            byte var197 = 56;
            int var198 = var192 + 16;
            int var199 = var193 + (var190 - var197) / 2;
            var1.fill(var198, var199, var198 + var197, var199 + var197, isToastError ? -14021108 : -15980267);
            FLPVMenusDesign.drawOutline(var1, var198, var199, var197, var197, 1, var194);
            var1.blit(FLPVMenusDesign.TEX_COIN, var198 + 10, var199 + 10, 0.0F, 0.0F, 36, 36, 36, 36);
            int var200 = var198 + var197 + 16;
            int var201 = var193 + 20;
            var16.draw(var7, toastTitle, var200, var201, var194);
            var18.draw(var7, toastSub, var200, var201 + var16.getLineHeight() + 6, -1);
         }
      }
   }

   private void renderMiniBtn(
      GuiGraphics var1, PoseStack var2, FLPVFont var3, String var4, int var5, int var6, int var7, int var8, boolean var9, int var10, int var11
   ) {
      boolean var12 = var9 && var10 >= var5 && var10 <= var5 + var7 && var11 >= var6 && var11 <= var6 + var8;
      int var13 = var12 ? -13423324 : -15001837;
      var1.fill(var5, var6, var5 + var7, var6 + var8, var13);
      FLPVMenusDesign.drawOutline(var1, var5, var6, var7, var8, 1, var12 ? -10496 : -12042702);
      var3.drawCentered(var2, var4, var5 + var7 / 2.0F, var6 + (var8 - var3.getLineHeight()) / 2, var12 ? -1 : -2963528);
   }

   private int calculateMaxScroll() {
      short var1 = 1380;
      short var2 = 982;
      return Math.max(0, var1 - var2 + 80);
   }

   @Override
   public boolean mouseScrolled(double var1, double var3, double var5) {
      if (this.confirmDialogOpen) {
         return true;
      } else {
         this.targetScrollY -= var5 * 60.0;
         int var7 = this.calculateMaxScroll();
         if (this.targetScrollY < 0.0) {
            this.targetScrollY = 0.0;
         }

         if (this.targetScrollY > var7) {
            this.targetScrollY = var7;
         }

         return true;
      }
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (!this.confirmDialogOpen || var1 != 256 && var1 != 257) {
         return super.keyPressed(var1, var2, var3);
      } else {
         this.confirmDialogOpen = false;
         FLPVMenusDesign.playClickSound();
         return true;
      }
   }

   @Override
   protected boolean onMenuMouseClicked(int var1, int var2, int var3) {
      int var4 = (int)(this.width / this.getScale());
      short var5 = 1080;
      if (this.confirmDialogOpen) {
         short var42 = 700;
         short var43 = 400;
         int var44 = var4 / 2 - var42 / 2;
         int var45 = var5 / 2 - var43 / 2 + 20;
         short var46 = 240;
         byte var47 = 56;
         byte var48 = 40;
         int var49 = var4 / 2 - (var46 * 2 + var48) / 2;
         int var50 = var45 + var43 - var47 - 32;
         int var52 = var49 + var46 + var48;
         if (var1 >= var49 && var1 <= var49 + var46 && var2 >= var50 && var2 <= var50 + var47) {
            Minecraft var54 = Minecraft.getInstance();
            int var55 = FLPVClientData.coins;
            if (var54.getConnection() == null) {
               showPurchaseToast = true;
               isToastError = true;
               toastTitle = "ТРЕБУЕТСЯ ПОДКЛЮЧЕНИЕ";
               toastSub = "Для совершения операций необходимо зайти на сервер";
               toastStartTime = System.currentTimeMillis();
            } else if (var55 < this.pendingItemPrice) {
               showPurchaseToast = true;
               isToastError = true;
               toastTitle = "НЕДОСТАТОЧНО МОНЕТ";
               toastSub = "Требуется: " + this.pendingItemPrice + " монет (У вас: " + var55 + ")";
               toastStartTime = System.currentTimeMillis();
            } else if (this.pendingItemType == 99) {
               FLPVNetwork.sendToServerSafe(new ConvertCoinsC2SPacket(this.pendingItemPrice));
               showPurchaseToast = true;
               isToastError = false;
               toastTitle = "ОБМЕН УСПЕШЕН!";
               toastSub = "Получено: +" + formatMoney(this.pendingExchangeDollars) + "$";
               toastStartTime = System.currentTimeMillis();
            } else {
               FLPVNetwork.sendToServerSafe(new PurchaseCasePacket(this.pendingItemType));
               showPurchaseToast = true;
               isToastError = false;
               toastTitle = "УСПЕШНАЯ ПОКУПКА";
               toastSub = "Предмет «" + this.pendingItemName + "» добавлен в ваш инвентарь!";
               toastStartTime = System.currentTimeMillis();
            }

            this.confirmDialogOpen = false;
            FLPVMenusDesign.playClickSound();
            return true;
         } else if ((var1 < var52 || var1 > var52 + var46 || var2 < var50 || var2 > var50 + var47)
            && var1 >= var44
            && var1 <= var44 + var42
            && var2 >= var45
            && var2 <= var45 + var43) {
            return true;
         } else {
            this.confirmDialogOpen = false;
            FLPVMenusDesign.playClickSound();
            return true;
         }
      } else {
         byte var6 = 98;
         if (var2 < var6) {
            return false;
         } else {
            int var7 = (int)(var2 + this.scrollY);
            short var8 = 158;
            int var9 = this.shopCases.length;
            short var10 = 350;
            short var11 = 430;
            byte var12 = 32;
            int var13 = var9 * var10 + (var9 - 1) * var12;
            int var14 = var4 / 2 - var13 / 2;
            int var15 = var8 + 30;

            for (int var16 = 0; var16 < this.shopCases.length; var16++) {
               FLPVShopScreen.ShopCase var17 = this.shopCases[var16];
               int var18 = var14 + var16 * (var10 + var12);
               if (var1 >= var18 && var1 <= var18 + var10 && var7 >= var15 && var7 <= var15 + var11) {
                  this.pendingItemType = var17.caseType;
                  this.pendingItemName = var17.caseName;
                  this.pendingItemPrice = var17.price;
                  this.pendingExchangeDollars = 0;
                  this.confirmDialogOpen = true;
                  FLPVMenusDesign.playClickSound();
                  return true;
               }
            }

            int var51 = var15 + var11 + 34;
            byte var53 = 46;
            short var19 = 220;
            int var21 = var51 + var53 + 28;
            if (var1 >= var14 && var1 <= var14 + var13 && var7 >= var21 && var7 <= var21 + var19) {
               showPurchaseToast = true;
               isToastError = true;
               toastTitle = "ССО (СИЛЫ СПЕЦИАЛЬНЫХ ОПЕРАЦИЙ)";
               toastSub = "НЕ ГОТОВО.";
               toastStartTime = System.currentTimeMillis();
               FLPVMenusDesign.playClickSound();
               return true;
            } else {
               short var23 = 220;
               int var24 = var21 + var19 + 24;
               if (var1 >= var14 && var1 <= var14 + var13 && var7 >= var24 && var7 <= var24 + var23) {
                  this.pendingItemType = 11;
                  this.pendingItemName = "КАСТОМНАЯ НАШИВКА";
                  this.pendingItemPrice = 200;
                  this.pendingExchangeDollars = 0;
                  this.confirmDialogOpen = true;
                  FLPVMenusDesign.playClickSound();
                  return true;
               } else {
                  int var25 = var24 + var23 + 34;
                  byte var26 = 46;
                  short var28 = 210;
                  int var30 = var25 + var26 + 24;
                  int var31 = var30 + 18;
                  int var32 = var31 + FLPVFont.get(24.0F).getLineHeight() + 20;
                  byte var33 = 6;
                  byte var34 = 60;
                  byte var35 = 38;
                  short var36 = 160;
                  int var37 = var14 + 28;
                  if (var1 >= var37 && var1 <= var37 + var34 && var7 >= var32 && var7 <= var32 + var35) {
                     this.exchangeAmount = Math.max(1, this.exchangeAmount - 100);
                     FLPVMenusDesign.playClickSound();
                     return true;
                  } else {
                     var37 += var34 + var33;
                     if (var1 >= var37 && var1 <= var37 + var34 && var7 >= var32 && var7 <= var32 + var35) {
                        this.exchangeAmount = Math.max(1, this.exchangeAmount - 10);
                        FLPVMenusDesign.playClickSound();
                        return true;
                     } else {
                        var37 += var34 + var33;
                        if (var1 >= var37 && var1 <= var37 + var34 && var7 >= var32 && var7 <= var32 + var35) {
                           this.exchangeAmount = Math.max(1, this.exchangeAmount - 1);
                           FLPVMenusDesign.playClickSound();
                           return true;
                        } else {
                           var37 += var34 + var33 + var36 + var33;
                           if (var1 >= var37 && var1 <= var37 + var34 && var7 >= var32 && var7 <= var32 + var35) {
                              this.exchangeAmount++;
                              FLPVMenusDesign.playClickSound();
                              return true;
                           } else {
                              var37 += var34 + var33;
                              if (var1 >= var37 && var1 <= var37 + var34 && var7 >= var32 && var7 <= var32 + var35) {
                                 this.exchangeAmount += 10;
                                 FLPVMenusDesign.playClickSound();
                                 return true;
                              } else {
                                 var37 += var34 + var33;
                                 if (var1 >= var37 && var1 <= var37 + var34 && var7 >= var32 && var7 <= var32 + var35) {
                                    this.exchangeAmount += 100;
                                    FLPVMenusDesign.playClickSound();
                                    return true;
                                 } else {
                                    var37 += var34 + var33;
                                    if (var1 >= var37 && var1 <= var37 + var34 + 10 && var7 >= var32 && var7 <= var32 + var35) {
                                       this.exchangeAmount = Math.max(1, FLPVClientData.coins);
                                       FLPVMenusDesign.playClickSound();
                                       return true;
                                    } else {
                                       int var38 = var13 - 56;
                                       byte var39 = 50;
                                       int var40 = var14 + 28;
                                       int var41 = var30 + var28 - var39 - 20;
                                       if (var1 >= var40 && var1 <= var40 + var38 && var7 >= var41 && var7 <= var41 + var39) {
                                          this.pendingItemType = 99;
                                          this.pendingItemName = this.exchangeAmount + " МОНЕТ";
                                          this.pendingItemPrice = this.exchangeAmount;
                                          this.pendingExchangeDollars = this.exchangeAmount * 15;
                                          this.confirmDialogOpen = true;
                                          FLPVMenusDesign.playClickSound();
                                          return true;
                                       } else {
                                          return false;
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static float lerp(float var0, float var1, float var2) {
      return var0 + (var1 - var0) * var2;
   }

   public static final class ShopCase {
      public final int caseType;
      public final String caseName;
      public final int price;
      public final ResourceLocation texture;
      public float hoverAnim = 0.0F;
      public float btnHoverAnim = 0.0F;

      public ShopCase(int var1, String var2, int var3, ResourceLocation var4) {
         this.caseType = var1;
         this.caseName = var2;
         this.price = var3;
         this.texture = var4;
      }
   }

   private static final class StarParticle {
      float x;
      float y;
      float speed;
      float size;
      float phase;
      float lifeSpeed;
   }
}
