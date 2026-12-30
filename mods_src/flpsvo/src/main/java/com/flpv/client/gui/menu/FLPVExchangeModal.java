package com.flpv.client.gui.menu;

import com.flpv.client.FLPVClientData;
import com.flpv.client.ui.FLPVFont;
import com.flpv.network.ConvertCoinsC2SPacket;
import com.flpv.network.FLPVNetwork;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class FLPVExchangeModal {
   public static boolean isOpen = false;
   public static int exchangeAmount = 100;
   private static float exConvertBtnHover = 0.0F;
   private static float closeBtnHover = 0.0F;

   public static void open() {
      isOpen = true;
      int var0 = Math.max(1, FLPVClientData.coins);
      if (exchangeAmount > var0) {
         exchangeAmount = var0;
      } else if (exchangeAmount < 1) {
         exchangeAmount = 100;
      }
   }

   public static void close() {
      isOpen = false;
   }

   private static String formatMoney(int var0) {
      return String.format(Locale.US, "%,d", var0).replace(',', ' ');
   }

   private static float lerp(float var0, float var1, float var2) {
      return var0 + (var1 - var0) * var2;
   }

   public static void render(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      if (isOpen) {
         PoseStack var5 = var0.pose();
         Minecraft var6 = Minecraft.getInstance();
         var0.fill(0, 0, var1, var2, -872415232);
         FLPVFont var7 = FLPVFont.get(24.0F);
         FLPVFont var8 = FLPVFont.get(17.0F);
         FLPVFont var9 = FLPVFont.get(22.0F);
         FLPVFont var10 = FLPVFont.get(24.0F);
         FLPVFont var11 = FLPVFont.get(20.0F);
         FLPVFont var12 = FLPVFont.get(15.0F);
         short var13 = 760;
         short var14 = 430;
         int var15 = var1 / 2 - var13 / 2;
         int var16 = var2 / 2 - var14 / 2;
         var0.fill(var15, var16, var15 + var13, var16 + var14, -16251131);
         var0.fillGradient(var15 + 2, var16 + 2, var15 + var13 - 2, var16 + var14 - 2, -15527667, -16251131);
         FLPVMenusDesign.drawOutline(var0, var15, var16, var13, var14, 2, -10496);
         int var17 = var16 + 28;
         var7.drawCentered(var5, "ОБМЕН ВАЛЮТЫ (ЗОЛОТО ➔ ДОЛЛАРЫ $)", var1 / 2.0F, var17, -10496);
         var0.fill(var15 + 50, var17 + var7.getLineHeight() + 10, var15 + var13 - 50, var17 + var7.getLineHeight() + 12, -10496);
         int var18 = var17 + var7.getLineHeight() + 26;
         String var19 = "КУРС: 1 ЗОЛОТАЯ МОНЕТА = 15$ (5 РУБЛЕЙ)";
         var8.draw(var5, var19, var15 + 40, var18, -1919147);
         int var20 = FLPVClientData.coins;
         boolean var21 = var20 >= exchangeAmount || var6.getConnection() == null;
         String var22 = "ВАШ БАЛАНС: " + var20 + " МОНЕТ";
         int var23 = var21 ? -1 : -1096636;
         int var24 = var8.width(var22);
         var8.draw(var5, var22, var15 + var13 - var24 - 40, var18, var23);
         if (exchangeAmount < 1) {
            exchangeAmount = 1;
         }

         int var25 = var18 + var8.getLineHeight() + 32;
         byte var26 = 6;
         byte var27 = 58;
         byte var28 = 40;
         short var29 = 160;
         int var30 = var15 + 40;
         renderMiniBtn(var0, var5, var12, "-100", var30, var25, var27, var28, var3, var4);
         int var31 = var30 + var27 + var26;
         renderMiniBtn(var0, var5, var12, "-10", var31, var25, var27, var28, var3, var4);
         var31 += var27 + var26;
         renderMiniBtn(var0, var5, var12, "-1", var31, var25, var27, var28, var3, var4);
         var31 += var27 + var26;
         var0.fill(var31, var25, var31 + var29, var25 + var28, -15264752);
         FLPVMenusDesign.drawOutline(var0, var31, var25, var29, var28, 1, -10496);
         String var32 = exchangeAmount + " ⛁";
         var9.drawCentered(var5, var32, var31 + var29 / 2.0F, var25 + (var28 - var9.getLineHeight()) / 2, -10496);
         var31 += var29 + var26;
         renderMiniBtn(var0, var5, var12, "+1", var31, var25, var27, var28, var3, var4);
         var31 += var27 + var26;
         renderMiniBtn(var0, var5, var12, "+10", var31, var25, var27, var28, var3, var4);
         var31 += var27 + var26;
         renderMiniBtn(var0, var5, var12, "+100", var31, var25, var27, var28, var3, var4);
         var31 += var27 + var26;
         renderMiniBtn(var0, var5, var12, "МАКС", var31, var25, var27 + 8, var28, var3, var4);
         int var33 = var25 + var28 + 24;
         byte var34 = 68;
         int var35 = var13 - 80;
         int var36 = var15 + 40;
         var0.fill(var36, var33, var36 + var35, var33 + var34, -300871924);
         FLPVMenusDesign.drawOutline(var0, var36, var33, var35, var34, 1, -13620959);
         long var37 = exchangeAmount * 15L;
         int var39 = exchangeAmount * 5;
         String var40 = "ОТДАЕТЕ: " + exchangeAmount + " МОНЕТ (" + var39 + " ₽)";
         short var41 = -10496;
         String var42 = "ПОЛУЧИТЕ: +" + formatMoney((int)var37) + "$";
         int var43 = var33 + (var34 - var10.getLineHeight()) / 2;
         var10.draw(var5, var40, var36 + 24, var43, var41);
         int var44 = var10.width(var42);
         var10.draw(var5, var42, var36 + var35 - var44 - 24, var43, -14498466);
         short var45 = 310;
         byte var46 = 52;
         byte var47 = 40;
         int var48 = var15 + (var13 - (var45 * 2 + var47)) / 2;
         int var49 = var16 + var14 - var46 - 30;
         int var51 = var48 + var45 + var47;
         boolean var52 = var3 >= var48 && var3 <= var48 + var45 && var4 >= var49 && var4 <= var49 + var46;
         boolean var53 = var3 >= var51 && var3 <= var51 + var45 && var4 >= var49 && var4 <= var49 + var46;
         exConvertBtnHover = lerp(exConvertBtnHover, var52 ? 1.0F : 0.0F, 0.25F);
         closeBtnHover = lerp(closeBtnHover, var53 ? 1.0F : 0.0F, 0.25F);
         int var54 = var21 ? FLPVTopBar.interpolateColor(-13883873, -10597326, exConvertBtnHover) : -14020592;
         int var55 = var21 ? (var52 ? -8090 : -10496) : -1096636;
         var0.fill(var48, var49, var48 + var45, var49 + var46, var54);
         FLPVMenusDesign.drawOutline(var0, var48, var49, var45, var46, 2, var55);
         String var56 = var21 ? "ОБМЕНЯТЬ" : "НЕ ХВАТАЕТ МОНЕТ";
         var11.drawCentered(var5, var56, var48 + var45 / 2.0F, var49 + (var46 - var11.getLineHeight()) / 2, var21 ? -1 : -1096636);
         int var57 = FLPVTopBar.interpolateColor(-15133167, -14080995, closeBtnHover);
         var0.fill(var51, var49, var51 + var45, var49 + var46, var57);
         FLPVMenusDesign.drawOutline(var0, var51, var49, var45, var46, 2, -10529981);
         var11.drawCentered(var5, "ЗАКРЫТЬ", var51 + var45 / 2.0F, var49 + (var46 - var11.getLineHeight()) / 2, -1);
      }
   }

   private static void renderMiniBtn(GuiGraphics var0, PoseStack var1, FLPVFont var2, String var3, int var4, int var5, int var6, int var7, int var8, int var9) {
      boolean var10 = var8 >= var4 && var8 <= var4 + var6 && var9 >= var5 && var9 <= var5 + var7;
      int var11 = var10 ? -13423324 : -15001837;
      var0.fill(var4, var5, var4 + var6, var5 + var7, var11);
      FLPVMenusDesign.drawOutline(var0, var4, var5, var6, var7, 1, var10 ? -10496 : -12042702);
      var2.drawCentered(var1, var3, var4 + var6 / 2.0F, var5 + (var7 - var2.getLineHeight()) / 2, var10 ? -1 : -2963528);
   }

   public static boolean mouseClicked(int var0, int var1, int var2) {
      if (!isOpen) {
         return false;
      } else if (var2 != 0) {
         return true;
      } else {
         Minecraft var3 = Minecraft.getInstance();
         int var4 = var3.getWindow().getGuiScaledWidth();
         if (var3.screen instanceof FLPVTitleBaseScreen var5) {
            var4 = (int)(var5.width / var5.getScale());
         } else if (var3.screen != null && var3.screen.height > 0) {
            float var28 = var3.screen.height / 1080.0F;
            var4 = (int)(var3.screen.width / var28);
         }

         short var27 = 1080;
         short var29 = 760;
         short var7 = 430;
         int var8 = var4 / 2 - var29 / 2;
         int var9 = var27 / 2 - var7 / 2;
         if (var0 >= var8 && var0 <= var8 + var29 && var1 >= var9 && var1 <= var9 + var7) {
            int var10 = var9 + 28;
            int var11 = var10 + FLPVFont.get(24.0F).getLineHeight() + 26;
            int var12 = var11 + FLPVFont.get(17.0F).getLineHeight() + 32;
            byte var13 = 6;
            byte var14 = 58;
            byte var15 = 40;
            short var16 = 160;
            int var17 = var8 + 40;
            if (var0 >= var17 && var0 <= var17 + var14 && var1 >= var12 && var1 <= var12 + var15) {
               exchangeAmount = Math.max(1, exchangeAmount - 100);
               FLPVMenusDesign.playClickSound();
               return true;
            } else {
               int var18 = var17 + var14 + var13;
               if (var0 >= var18 && var0 <= var18 + var14 && var1 >= var12 && var1 <= var12 + var15) {
                  exchangeAmount = Math.max(1, exchangeAmount - 10);
                  FLPVMenusDesign.playClickSound();
                  return true;
               } else {
                  var18 += var14 + var13;
                  if (var0 >= var18 && var0 <= var18 + var14 && var1 >= var12 && var1 <= var12 + var15) {
                     exchangeAmount = Math.max(1, exchangeAmount - 1);
                     FLPVMenusDesign.playClickSound();
                     return true;
                  } else {
                     var18 += var14 + var13 + var16 + var13;
                     if (var0 >= var18 && var0 <= var18 + var14 && var1 >= var12 && var1 <= var12 + var15) {
                        exchangeAmount++;
                        FLPVMenusDesign.playClickSound();
                        return true;
                     } else {
                        var18 += var14 + var13;
                        if (var0 >= var18 && var0 <= var18 + var14 && var1 >= var12 && var1 <= var12 + var15) {
                           exchangeAmount += 10;
                           FLPVMenusDesign.playClickSound();
                           return true;
                        } else {
                           var18 += var14 + var13;
                           if (var0 >= var18 && var0 <= var18 + var14 && var1 >= var12 && var1 <= var12 + var15) {
                              exchangeAmount += 100;
                              FLPVMenusDesign.playClickSound();
                              return true;
                           } else {
                              var18 += var14 + var13;
                              if (var0 >= var18 && var0 <= var18 + var14 + 8 && var1 >= var12 && var1 <= var12 + var15) {
                                 exchangeAmount = Math.max(1, FLPVClientData.coins);
                                 FLPVMenusDesign.playClickSound();
                                 return true;
                              } else {
                                 short var19 = 310;
                                 byte var20 = 52;
                                 byte var21 = 40;
                                 int var22 = var8 + (var29 - (var19 * 2 + var21)) / 2;
                                 int var23 = var9 + var7 - var20 - 30;
                                 int var25 = var22 + var19 + var21;
                                 if (var0 >= var22 && var0 <= var22 + var19 && var1 >= var23 && var1 <= var23 + var20) {
                                    int var26 = FLPVClientData.coins;
                                    if (var3.getConnection() == null) {
                                       FLPVShopScreen.showPurchaseToast = true;
                                       FLPVShopScreen.isToastError = true;
                                       FLPVShopScreen.toastTitle = "ТРЕБУЕТСЯ ПОДКЛЮЧЕНИЕ";
                                       FLPVShopScreen.toastSub = "Для совершения операций необходимо зайти на сервер";
                                       FLPVShopScreen.toastStartTime = System.currentTimeMillis();
                                    } else if (var26 < exchangeAmount) {
                                       FLPVShopScreen.showPurchaseToast = true;
                                       FLPVShopScreen.isToastError = true;
                                       FLPVShopScreen.toastTitle = "НЕДОСТАТОЧНО МОНЕТ";
                                       FLPVShopScreen.toastSub = "Требуется: " + exchangeAmount + " монет (У вас: " + var26 + ")";
                                       FLPVShopScreen.toastStartTime = System.currentTimeMillis();
                                    } else {
                                       FLPVNetwork.sendToServerSafe(new ConvertCoinsC2SPacket(exchangeAmount));
                                       FLPVShopScreen.showPurchaseToast = true;
                                       FLPVShopScreen.isToastError = false;
                                       FLPVShopScreen.toastTitle = "ОБМЕН УСПЕШЕН!";
                                       FLPVShopScreen.toastSub = "Получено: +" + formatMoney(exchangeAmount * 15) + "$";
                                       FLPVShopScreen.toastStartTime = System.currentTimeMillis();
                                    }

                                    close();
                                    FLPVMenusDesign.playClickSound();
                                    return true;
                                 } else if (var0 >= var25 && var0 <= var25 + var19 && var1 >= var23 && var1 <= var23 + var20) {
                                    close();
                                    FLPVMenusDesign.playClickSound();
                                    return true;
                                 } else {
                                    return true;
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         } else {
            close();
            FLPVMenusDesign.playClickSound();
            return true;
         }
      }
   }
}
