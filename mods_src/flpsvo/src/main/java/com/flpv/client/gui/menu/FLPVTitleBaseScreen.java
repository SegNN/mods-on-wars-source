package com.flpv.client.gui.menu;

import com.flpv.FLPVSoundEvents;
import com.flpv.client.FLPVMainMenuScreen;
import com.flpv.client.FLPVTitleScreen;
import com.flpv.client.ui.FLPVFont;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public abstract class FLPVTitleBaseScreen extends Screen {
   public static final int CANVAS_W = 1920;
   public static final int CANVAS_H = 1080;
   protected final FLPVTopBar topBar;
   protected boolean showExitModal = false;
   private static FLPVTitleBaseScreen.FLPVMenuMusicSound musicInstance = null;
   private static long nextMusicTry;
   private static long musicSince;

   protected void init() {
      super.init();
      Minecraft var1 = Minecraft.getInstance();
      if (musicInstance != null && !var1.getSoundManager().isActive(musicInstance)) {
         musicInstance = null;
      }

      if (musicInstance == null && var1.level == null) {
         musicInstance = new FLPVTitleBaseScreen.FLPVMenuMusicSound();
         var1.getSoundManager().play(musicInstance);
         musicSince = Util.getMillis() + 60L;
      }
   }

   public void removed() {
      super.removed();
      Minecraft var1 = Minecraft.getInstance();
      if (var1.screen == null || !(var1.screen instanceof FLPVTitleBaseScreen) && !var1.screen.getClass().getName().contains("FLPVAuthScreen")) {
         stopMenuMusic();
      }
   }

   public void tick() {
      super.tick();
      Minecraft var1 = Minecraft.getInstance();
      if (var1.level != null) {
         stopMenuMusic();
      } else {
         keepMenuMusic();
      }
   }

   public static void keepMenuMusic() {
      Minecraft var0 = Minecraft.getInstance();
      var0.getMusicManager().stopPlaying();
      if (musicInstance != null && !var0.getSoundManager().isActive(musicInstance)) {
         musicInstance = null;
      }

      long var1 = Util.getMillis();
      if (musicInstance == null && var1 >= nextMusicTry) {
         nextMusicTry = var1 + 2000L;
         musicInstance = new FLPVTitleBaseScreen.FLPVMenuMusicSound();
         var0.getSoundManager().play(musicInstance);
         musicSince = Util.getMillis() + 60L;
      }
   }

   public static double menuMusicSeconds() {
      return musicInstance != null && Minecraft.getInstance().getSoundManager().isActive(musicInstance) ? (Util.getMillis() - musicSince) / 1000.0 : -1.0;
   }

   public static SoundInstance menuMusic() {
      return musicInstance;
   }

   public static void stopMenuMusic() {
      if (musicInstance != null) {
         Minecraft.getInstance().getSoundManager().stop(musicInstance);
         musicInstance = null;
      }
   }

   public FLPVTitleBaseScreen(Component var1, FLPVTopBar.NavTab var2) {
      super(var1);
      this.topBar = new FLPVTopBar(this, var2);
   }

   public float getScale() {
      return this.height <= 0 ? 1.0F : this.height / 1080.0F;
   }

   public float getOffsetX() {
      return 0.0F;
   }

   public float getOffsetY() {
      return 0.0F;
   }

   protected boolean shouldRenderSunRays() {
      return false;
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      float var5 = this.getScale();
      int var6 = (int)(var2 / var5);
      int var7 = (int)(var3 / var5);
      int var8 = (int)(this.width / var5);
      short var9 = 1080;
      RenderSystem.enableBlend();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      short var10 = 1920;
      short var11 = 1080;
      float var12 = (float)this.width / var10;
      float var13 = (float)this.height / var11;
      float var14 = Math.max(var12, var13);
      int var15 = Math.round(var10 * var14);
      int var16 = Math.round(var11 * var14);
      int var17 = (this.width - var15) / 2;
      int var18 = (this.height - var16) / 2;
      var1.blit(FLPVMenusDesign.TEX_FON_12, var17, var18, var15, var16, 0.0F, 0.0F, var10, var11, var10, var11);
      if (this.shouldRenderSunRays()) {
         MenuSunRaysRenderer.render(var1, this.width, this.height, var4);
      }

      var1.fill(0, 0, this.width, this.height, 1140850688);
      RenderSystem.disableBlend();
      var1.pose().pushPose();
      float var19 = var1.pose().last().pose().m30();
      float var20 = var1.pose().last().pose().m31();
      float var21 = var1.pose().last().pose().m32();
      var1.pose().translate(-var19, -var20, -var21);
      var1.pose().scale(var5, var5, 1.0F);
      this.renderMenuContent(var1, var8, var9, var6, var7, var4);
      boolean var22 = this.isModalActive() || this.showExitModal || FLPVExchangeModal.isOpen;
      int var23 = var22 ? -9999 : var6;
      int var24 = var22 ? -9999 : var7;
      this.topBar.render(var1, var8, var9, var23, var24, var4);
      if (this.showExitModal) {
         this.renderExitConfirmation(var1, var8, var9, var6, var7);
      }

      if (FLPVExchangeModal.isOpen) {
         FLPVExchangeModal.render(var1, var8, var9, var6, var7);
      }

      var1.pose().popPose();
   }

   public boolean isModalActive() {
      return false;
   }

   protected abstract void renderMenuContent(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6);

   public boolean mouseClicked(double var1, double var3, int var5) {
      float var6 = this.getScale();
      int var7 = (int)(var1 / var6);
      int var8 = (int)(var3 / var6);
      if (FLPVExchangeModal.isOpen && FLPVExchangeModal.mouseClicked(var7, var8, var5)) {
         return true;
      } else if (this.showExitModal) {
         FLPVMenusDesign.playClickSound();
         this.handleExitModalClick(var7, var8, var5);
         return true;
      } else {
         boolean var9 = this.onMenuMouseClicked(var7, var8, var5);
         if (!var9) {
            if (var8 <= 98 && this.topBar.mouseClicked(var7, var8, var5)) {
               FLPVMenusDesign.playClickSound();
               return true;
            } else {
               return false;
            }
         } else {
            if (!this.getClass().getSimpleName().equals("FLPVMainMenuScreen") && !FLPVMenusDesign.muteNextClickSound) {
               FLPVMenusDesign.playClickSound();
            } else {
               FLPVMenusDesign.muteNextClickSound = false;
            }

            return true;
         }
      }
   }

   protected boolean onMenuMouseClicked(int var1, int var2, int var3) {
      return super.mouseClicked(var1, var2, var3);
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      float var6 = this.getScale();
      int var7 = (int)(var1 / var6);
      int var8 = (int)(var3 / var6);
      return this.onMenuMouseReleased(var7, var8, var5);
   }

   protected boolean onMenuMouseReleased(int var1, int var2, int var3) {
      return super.mouseReleased(var1, var2, var3);
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      float var10 = this.getScale();
      int var11 = (int)(var1 / var10);
      int var12 = (int)(var3 / var10);
      double var13 = var6 / var10;
      double var15 = var8 / var10;
      return this.onMenuMouseDragged(var11, var12, var5, var13, var15);
   }

   protected boolean onMenuMouseDragged(int var1, int var2, int var3, double var4, double var6) {
      return super.mouseDragged(var1, var2, var3, var4, var6);
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      float var7 = this.getScale();
      int var8 = (int)(var1 / var7);
      int var9 = (int)(var3 / var7);
      return this.onMenuMouseScrolled(var8, var9, var5);
   }

   protected boolean onMenuMouseScrolled(int var1, int var2, double var3) {
      return super.mouseScrolled(var1, var2, var3);
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256) {
         if (FLPVExchangeModal.isOpen) {
            FLPVExchangeModal.close();
            FLPVMenusDesign.playClickSound();
            return true;
         } else if (this.showExitModal) {
            this.showExitModal = false;
            return true;
         } else {
            Minecraft var4 = Minecraft.getInstance();
            if (var4.level != null) {
               if (this.getClass().getSimpleName().equals("FLPVMainMenuScreen")) {
                  var4.setScreen(null);
               } else {
                  var4.setScreen(new FLPVMainMenuScreen());
               }

               return true;
            } else if (!(this instanceof FLPVTitleScreen)) {
               var4.setScreen(new FLPVTitleScreen());
               return true;
            } else {
               this.showExitModal = true;
               return true;
            }
         }
      } else {
         return super.keyPressed(var1, var2, var3);
      }
   }

   public void showExitModal() {
      this.showExitModal = true;
   }

   private void renderExitConfirmation(GuiGraphics var1, int var2, int var3, int var4, int var5) {
      PoseStack var6 = var1.pose();
      var6.pushPose();
      var6.translate(0.0F, 0.0F, 300.0F);
      var1.fill(0, 0, var2, var3, -587202560);
      short var7 = 540;
      short var8 = 220;
      int var9 = var2 / 2 - var7 / 2;
      int var10 = var3 / 2 - var8 / 2;
      FLPVMenusDesign.drawTextureCover(this, var1, FLPVMenusDesign.TEX_LOC_BG_3, var9, var10, var7, var8, 451, 885);
      FLPVMenusDesign.drawOutline(var1, var9, var10, var7, var8, 2, -2307672);
      var1.fill(var9 + 2, var10 + 2, var9 + var7 - 2, var10 + 5, -2307672);
      FLPVFont var11 = FLPVFont.get(22.0F);
      FLPVFont var12 = FLPVFont.get(16.0F);
      FLPVFont var13 = FLPVFont.get(18.0F);
      Minecraft var14 = Minecraft.getInstance();
      boolean var15 = var14.level != null;
      String var16 = var15 ? "ВЫХОД В ГЛАВНОЕ МЕНЮ" : "ВЫХОД ИЗ ИГРЫ";
      String var17 = var15 ? "ВЫ ТОЧНО ХОТИТЕ ВЫЙТИ В ГЛАВНОЕ МЕНЮ?" : "ВЫ ДЕЙСТВИТЕЛЬНО ХОТИТЕ ВЫЙТИ ИЗ ИГРЫ?";
      var11.drawCentered(var6, var16, var2 / 2.0F, var10 + 28, -1);
      var12.drawCentered(var6, var17, var2 / 2.0F, var10 + 70, -7699842);
      short var18 = 180;
      byte var19 = 44;
      int var20 = var10 + var8 - var19 - 26;
      int var21 = var9 + 50;
      boolean var22 = var4 >= var21 && var4 <= var21 + var18 && var5 >= var20 && var5 <= var20 + var19;
      var1.fill(var21, var20, var21 + var18, var20 + var19, var22 ? -2307672 : -2307672);
      FLPVMenusDesign.drawOutline(var1, var21, var20, var18, var19, 2, -990520);
      var13.drawCentered(var6, "ВЫЙТИ", var21 + var18 / 2.0F, var20 + (var19 - var13.getLineHeight()) / 2.0F, -1);
      int var23 = var9 + var7 - var18 - 50;
      boolean var24 = var4 >= var23 && var4 <= var23 + var18 && var5 >= var20 && var5 <= var20 + var19;
      var1.fill(var23, var20, var23 + var18, var20 + var19, var24 ? -14607081 : -15001837);
      FLPVMenusDesign.drawOutline(var1, var23, var20, var18, var19, 2, -13620959);
      var13.drawCentered(var6, "ОТМЕНА", var23 + var18 / 2.0F, var20 + (var19 - var13.getLineHeight()) / 2.0F, -1);
      var6.popPose();
   }

   private void handleExitModalClick(int var1, int var2, int var3) {
      if (var3 == 0) {
         Minecraft var4 = Minecraft.getInstance();
         float var5 = this.getScale();
         int var6 = (int)(this.width / var5);
         short var7 = 1080;
         short var8 = 540;
         short var9 = 220;
         int var10 = var6 / 2 - var8 / 2;
         int var11 = var7 / 2 - var9 / 2;
         short var12 = 180;
         byte var13 = 44;
         int var14 = var11 + var9 - var13 - 26;
         int var15 = var10 + 50;
         if (var1 >= var15 && var1 <= var15 + var12 && var2 >= var14 && var2 <= var14 + var13) {
            if (var4.level != null) {
               var4.level.disconnect();
               var4.clearLevel();
               var4.setScreen(new FLPVTitleScreen());
            } else {
               var4.stop();
            }
         } else {
            int var16 = var10 + var8 - var12 - 50;
            if (var1 >= var16 && var1 <= var16 + var12 && var2 >= var14 && var2 <= var14 + var13) {
               this.showExitModal = false;
            }
         }
      }
   }

   public static class FLPVMenuMusicSound extends AbstractSoundInstance {
      public FLPVMenuMusicSound() {
         super(((SoundEvent)FLPVSoundEvents.MENU_MUSIC.get()).getLocation(), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
         this.looping = true;
         this.delay = 0;
         this.volume = 1.5F;
         this.pitch = 1.0F;
         this.relative = true;
      }

      public boolean isLooping() {
         return true;
      }
   }
}
