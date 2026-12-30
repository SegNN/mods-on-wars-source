package com.flpv.client.gui.menu;

import com.flpv.client.ui.FLPVFont;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class FLPVLoadingScreenRenderer {
   public static boolean renderCustomScreen(Screen var0, GuiGraphics var1, int var2, int var3, float var4) {
      if (var0 instanceof ConnectScreen) {
         renderConnecting(var0, var1, var2, var3);
         return true;
      } else if (var0 instanceof ReceivingLevelScreen || var0 instanceof LevelLoadingScreen) {
         renderReceivingLevel(var0, var1, var2, var3);
         return true;
      } else if (var0 instanceof DisconnectedScreen var5) {
         renderDisconnected(var5, var1, var2, var3);
         return true;
      } else {
         return false;
      }
   }

   public static boolean handleMouseClick(Screen var0, double var1, double var3, int var5) {
      if (var5 != 0) {
         return false;
      } else {
         if (var0 instanceof DisconnectedScreen) {
            int var6 = var0.width;
            int var7 = var0.height;
            short var8 = 160;
            byte var9 = 36;
            int var10 = var6 / 2 - var8 / 2;
            int var11 = var7 / 2 + 50;
            if (var1 >= var10 && var1 <= var10 + var8 && var3 >= var11 && var3 <= var11 + var9) {
               Minecraft.getInstance().setScreen(new TitleScreen());
               return true;
            }
         } else if (var0 instanceof ConnectScreen) {
            int var12 = var0.width;
            int var13 = var0.height;
            short var14 = 140;
            byte var15 = 34;
            int var16 = var12 / 2 - var14 / 2;
            int var17 = var13 / 2 + 56;
            if (var1 >= var16 && var1 <= var16 + var14 && var3 >= var17 && var3 <= var17 + var15) {
               Minecraft.getInstance().setScreen(new TitleScreen());
               return true;
            }
         }

         return false;
      }
   }

   private static void drawBackgroundGrid(GuiGraphics var0, int var1, int var2) {
      var0.fill(0, 0, var1, var2, -16251131);
      var0.fillGradient(0, 0, var1, var2, -300740339, -301661181);
      byte var3 = 36;

      for (byte var4 = 0; var4 < var1; var4 += var3) {
         var0.fill(var4, 0, var4 + 1, var2, 251658239);
      }

      for (byte var5 = 0; var5 < var2; var5 += var3) {
         var0.fill(0, var5, var1, var5 + 1, 251658239);
      }

      var0.fill(0, 0, var1, 2, -2307672);
      var0.fill(0, var2 - 2, var1, var2, -2307672);
   }

   private static void drawSpinner(GuiGraphics var0, float var1, float var2, float var3, float var4) {
      byte var5 = 12;

      for (int var6 = 0; var6 < var5; var6++) {
         float var7 = var4 + (float)(var6 * ((Math.PI * 2) / var5));
         float var8 = (float)var6 / var5;
         if (var8 < 0.2F) {
            var8 = 0.2F;
         }

         float var9 = var1 + Mth.cos(var7) * var3;
         float var10 = var2 + Mth.sin(var7) * var3;
         int var11 = (int)(var8 * 255.0F) << 24 | 14469544;
         var0.fill((int)(var9 - 1.5F), (int)(var10 - 1.5F), (int)(var9 + 1.5F), (int)(var10 + 1.5F), var11);
      }
   }

   private static void renderConnecting(Screen var0, GuiGraphics var1, int var2, int var3) {
      int var4 = var0.width;
      int var5 = var0.height;
      PoseStack var6 = var1.pose();
      drawBackgroundGrid(var1, var4, var5);
      FLPVFont var7 = FLPVFont.get(26.0F);
      FLPVFont var8 = FLPVFont.get(16.0F);
      FLPVFont var9 = FLPVFont.get(18.0F);
      var7.drawCentered(var6, "FRONTPOLE", var4 / 2.0F, var5 / 2.0F - 70.0F, -2307672);
      var8.drawCentered(var6, "ПОДКЛЮЧЕНИЕ К СЕРВЕРУ...", var4 / 2.0F, var5 / 2.0F - 36.0F, -1);
      float var10 = (float)(System.currentTimeMillis() % 1400L) / 1400.0F;
      float var11 = (float)(var10 * Math.PI * 2.0);
      drawSpinner(var1, var4 / 2.0F, var5 / 2.0F + 10.0F, 14.0F, var11);
      short var12 = 140;
      byte var13 = 34;
      int var14 = var4 / 2 - var12 / 2;
      int var15 = var5 / 2 + 56;
      boolean var16 = var2 >= var14 && var2 <= var14 + var12 && var3 >= var15 && var3 <= var15 + var13;
      int var17 = var16 ? -2307672 : -2307672;
      var1.fill(var14, var15, var14 + var12, var15 + var13, var17);
      FLPVMenusDesign.drawOutline(var1, var14, var15, var12, var13, 2, var16 ? -1 : -990520);
      var9.drawCentered(var6, "ОТМЕНА", var14 + var12 / 2.0F, var15 + (var13 - var9.getLineHeight()) / 2.0F, -1);
   }

   private static void renderReceivingLevel(Screen var0, GuiGraphics var1, int var2, int var3) {
      int var4 = var0.width;
      int var5 = var0.height;
      PoseStack var6 = var1.pose();
      drawBackgroundGrid(var1, var4, var5);
      FLPVFont var7 = FLPVFont.get(26.0F);
      FLPVFont var8 = FLPVFont.get(16.0F);
      var7.drawCentered(var6, "FRONTPOLE", var4 / 2.0F, var5 / 2.0F - 60.0F, -2307672);
      var8.drawCentered(var6, "ЗАГРУЗКА МИРА И РЕСУРСОВ...", var4 / 2.0F, var5 / 2.0F - 26.0F, -1);
      float var9 = (float)(System.currentTimeMillis() % 1400L) / 1400.0F;
      float var10 = (float)(var9 * Math.PI * 2.0);
      drawSpinner(var1, var4 / 2.0F, var5 / 2.0F + 16.0F, 14.0F, var10);
   }

   private static void renderDisconnected(DisconnectedScreen var0, GuiGraphics var1, int var2, int var3) {
      int var4 = var0.width;
      int var5 = var0.height;
      PoseStack var6 = var1.pose();
      drawBackgroundGrid(var1, var4, var5);
      FLPVFont var7 = FLPVFont.get(24.0F);
      FLPVFont var8 = FLPVFont.get(16.0F);
      FLPVFont var9 = FLPVFont.get(18.0F);
      var7.drawCentered(var6, "ОШИБКА ПОДКЛЮЧЕНИЯ", var4 / 2.0F, var5 / 2.0F - 60.0F, -1096636);
      Component var10 = null;

      try {
         for (Field var14 : DisconnectedScreen.class.getDeclaredFields()) {
            if (Component.class.isAssignableFrom(var14.getType())) {
               var14.setAccessible(true);
               Component var15 = (Component)var14.get(var0);
               if (var15 != null && !var15.getString().isEmpty() && !var15.equals(var0.getTitle())) {
                  var10 = var15;
                  break;
               }
            }
         }
      } catch (Throwable var18) {
      }

      String var19 = var10 != null ? var10.getString() : "СОЕДИНЕНИЕ С СЕРВЕРОМ РАЗОРВАНО";
      if (var19.startsWith("§") && var19.length() > 2) {
         var19 = var19.substring(2);
      }

      if (var19.length() > 65) {
         int var20 = var19.lastIndexOf(32, 65);
         if (var20 == -1) {
            var20 = 65;
         }

         String var22 = var19.substring(0, var20).trim();
         String var24 = var19.substring(var20).trim();
         if (var24.length() > 65) {
            var24 = var24.substring(0, 62) + "...";
         }

         var8.drawCentered(var6, var22, var4 / 2.0F, var5 / 2.0F - 24.0F, -1779255);
         var8.drawCentered(var6, var24, var4 / 2.0F, var5 / 2.0F - 6.0F, -5596024);
      } else {
         var8.drawCentered(var6, var19, var4 / 2.0F, var5 / 2.0F - 16.0F, -1779255);
      }

      short var21 = 160;
      byte var23 = 36;
      int var25 = var4 / 2 - var21 / 2;
      int var26 = var5 / 2 + 50;
      boolean var16 = var2 >= var25 && var2 <= var25 + var21 && var3 >= var26 && var3 <= var26 + var23;
      int var17 = var16 ? -2307672 : -2307672;
      var1.fill(var25, var26, var25 + var21, var26 + var23, var17);
      FLPVMenusDesign.drawOutline(var1, var25, var26, var21, var23, 2, var16 ? -1 : -990520);
      var9.drawCentered(var6, "В ГЛАВНОЕ МЕНЮ", var25 + var21 / 2.0F, var26 + (var23 - var9.getLineHeight()) / 2.0F, -1);
   }
}
