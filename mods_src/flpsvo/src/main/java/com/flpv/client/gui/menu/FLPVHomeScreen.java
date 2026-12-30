package com.flpv.client.gui.menu;

import com.flpv.client.ui.FLPVFont;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.ModListScreen;

public final class FLPVHomeScreen extends Screen {
   private static final ResourceLocation BACKGROUND = new ResourceLocation("flpv", "textures/gui/menu_fon.png");
   private static final int BG_W = 2560;
   private static final int BG_H = 1361;
   private static final int ORANGE = -2307672;
   private static final int ORANGE_HOT = -2307672;
   private static final int BTN_W = 250;
   private static final int BTN_H = 30;
   private static final int GAP = 9;
   private long openedAt;

   public FLPVHomeScreen() {
      super(Component.literal("FRONTPOLE"));
   }

   protected void init() {
      this.openedAt = System.currentTimeMillis();
      Minecraft var1 = this.minecraft;
      int var2 = (this.width - 250) / 2;
      int var3 = this.buttonsTop();
      this.addRenderableWidget(new FLPVHomeScreen.Plate(var2, var3, 250, "ЗАЙТИ НА СЕРВЕР", true, () -> var1.setScreen(new JoinMultiplayerScreen(this))));
      var3 += 39;
      this.addRenderableWidget(new FLPVHomeScreen.Plate(var2, var3, 250, "ОДИНОЧНАЯ ИГРА", false, () -> var1.setScreen(new SelectWorldScreen(this))));
      var3 += 39;
      this.addRenderableWidget(new FLPVHomeScreen.Plate(var2, var3, 250, "МОДЫ", false, () -> var1.setScreen(new ModListScreen(this))));
      var3 += 39;
      byte var4 = 120;
      this.addRenderableWidget(new FLPVHomeScreen.Plate(var2, var3, var4, "НАСТРОЙКИ", false, () -> var1.setScreen(new OptionsScreen(this, var1.options))));
      this.addRenderableWidget(new FLPVHomeScreen.Plate(var2 + var4 + 9, var3, var4, "ВЫХОД", false, var1::stop));
   }

   private int buttonsTop() {
      return Math.min(this.height - 156 - 24, this.height / 2 + 18);
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      float var5 = Math.min(1.0F, (float)(System.currentTimeMillis() - this.openedAt) / 700.0F);
      this.drawBackground(var1);
      var1.fillGradient(0, 0, this.width, this.height, 805306368, -1728053248);
      var1.fill(0, 0, this.width, 2, -2307672);
      this.drawLogo(var1, var5);
      super.render(var1, var2, var3, var4);
      FLPVFont var6 = FLPVFont.getNoAA(10.0F);
      var6.draw(var1.pose(), "Minecraft 1.20.1  ·  FLPV r20261228", 8.0F, this.height - 14, -1325400065);
   }

   private void drawBackground(GuiGraphics var1) {
      float var2 = Math.max(this.width / 2560.0F, this.height / 1361.0F);
      int var3 = Math.min(2560, Math.round(this.width / var2));
      int var4 = Math.min(1361, Math.round(this.height / var2));
      float var5 = (2560 - var3) / 2.0F;
      float var6 = (1361 - var4) / 2.0F;
      var1.blit(BACKGROUND, 0, 0, this.width, this.height, var5, var6, var3, var4, 2560, 1361);
   }

   private void drawLogo(GuiGraphics var1, float var2) {
      int var3 = this.width / 2;
      int var4 = Math.round(255.0F * var2) << 24;
      int var5 = var4 | 14469544;
      float var6 = Math.max(34.0F, Math.min(76.0F, this.height / 8.0F));
      FLPVFont var7 = FLPVFont.get(var6);
      FLPVFont var8 = FLPVFont.get(Math.max(15.0F, var6 * 0.36F));
      float var9 = Math.max(14.0F, this.buttonsTop() - var6 * 2.2F - 34.0F);
      var7.drawCenteredWithShadow(var1.pose(), "FRONTPOLE", var3, var9, var5);
      float var10 = var9 + var6 * 1.25F + 12.0F;
      int var11 = Math.max(60, var7.width("FRONTPOLE") / 2);
      var1.fill(var3 - var11, (int)var10, var3 + var11, (int)var10 + 2, var5);
      String var12 = "БЕСПЛАТКА";
      float var13 = Math.max(6.0F, var8.width("П") * 0.55F);
      float var14 = 0.0F;

      for (int var15 = 0; var15 < var12.length(); var15++) {
         var14 += var8.width(String.valueOf(var12.charAt(var15))) + var13;
      }

      var14 -= var13;
      float var20 = var3 - var14 / 2.0F;
      float var16 = var10 + 14.0F;

      for (int var17 = 0; var17 < var12.length(); var17++) {
         String var18 = String.valueOf(var12.charAt(var17));
         var8.drawWithShadow(var1.pose(), var18, var20, var16, var5);
         var20 += var8.width(var18) + var13;
      }
   }

   private static final class Plate extends AbstractButton {
      private final boolean main;
      private final Runnable action;

      Plate(int var1, int var2, int var3, String var4, boolean var5, Runnable var6) {
         super(var1, var2, var3, 30, Component.literal(var4));
         this.main = var5;
         this.action = var6;
      }

      public void onPress() {
         this.action.run();
      }

      protected void renderWidget(GuiGraphics var1, int var2, int var3, float var4) {
         int var5 = this.getX();
         int var6 = this.getY();
         int var7 = this.width;
         int var8 = this.height;
         boolean var9 = this.isHoveredOrFocused();
         int var10 = this.main ? (var9 ? -2307672 : -2307672) : (var9 ? -265476320 : -301134839);
         var1.fill(var5 + 2, var6 + 3, var5 + var7 + 2, var6 + var8 + 3, 1711276032);
         var1.fill(var5, var6, var5 + var7, var6 + var8, var10);
         int var11 = this.main ? -792624 : (var9 ? -2307672 : -10728396);
         var1.fill(var5, var6, var5 + var7, var6 + 1, var11);
         var1.fill(var5, var6 + var8 - 1, var5 + var7, var6 + var8, var11);
         var1.fill(var5, var6, var5 + 1, var6 + var8, var11);
         var1.fill(var5 + var7 - 1, var6, var5 + var7, var6 + var8, var11);
         if (!this.main) {
            var1.fill(var5 + 1, var6 + 1, var5 + 5, var6 + var8 - 1, var9 ? -2307672 : -2307672);
         }

         FLPVFont var12 = FLPVFont.get(15.0F);
         int var13 = this.main ? -15527667 : (var9 ? -1 : -989476);
         var12.drawCenteredInBox(var1.pose(), this.getMessage().getString(), var5, var6, var7, var8, var13);
      }

      protected void updateWidgetNarration(NarrationElementOutput var1) {
         this.defaultButtonNarrationText(var1);
      }
   }
}
