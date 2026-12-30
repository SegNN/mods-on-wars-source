package com.flpv.client.gui.menu;

import com.flpv.client.render.FLPVPlainModels;
import com.flpv.client.ui.FLPVFont;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.joml.Quaternionf;

public final class FLPVMenusDesign {
   public static final int COLOR_ORANGE_ACCENT = -2307672;
   public static final int COLOR_ORANGE_HOVER = -1386052;
   public static final int COLOR_ORANGE_BRIGHT = -2307672;
   public static final int COLOR_TOPBAR_BG = -16777216;
   public static final int COLOR_TOPBAR_LINE = -2307672;
   public static final int COLOR_PANEL_BG = -301332217;
   public static final int COLOR_CARD_BG = -16251131;
   public static final int COLOR_CARD_BORDER = -13620959;
   public static final int COLOR_CARD_HOVER = -1;
   public static final int COLOR_BTN_DARK = -15001837;
   public static final int COLOR_BTN_DARK_HOV = -14607081;
   public static final int COLOR_BTN_ORANGE = -2307672;
   public static final int COLOR_BTN_ORANGE_HOV = -2307672;
   public static final int COLOR_TEXT_WHITE = -1;
   public static final int COLOR_TEXT_MUTED = -7699842;
   public static final int COLOR_TEXT_DIM = -12042702;
   public static final int COLOR_COIN_YELLOW = -10496;
   public static final int COLOR_RARITY_GRAY = -9409946;
   public static final int COLOR_RARITY_GREEN = -11751600;
   public static final int COLOR_RARITY_PURPLE = -5552196;
   public static final int COLOR_RARITY_GOLD = -10496;
   public static final ResourceLocation TEX_BACKGROUND = new ResourceLocation("flpv", "textures/gui/menu/fon.png");
   public static final ResourceLocation TEX_FON_12 = new ResourceLocation("flpv", "textures/gui/menu/fon_12.png");
   public static final ResourceLocation TEX_PEOPLE = new ResourceLocation("flpv", "textures/gui/menu/people.png");
   public static final ResourceLocation TEX_COIN = new ResourceLocation("flpv", "textures/gui/menu/moneta.png");
   public static final ResourceLocation TEX_EXIT = new ResourceLocation("flpv", "textures/gui/menu/exit.png");
   public static final ResourceLocation TEX_SETTINGS = new ResourceLocation("flpv", "textures/gui/menu/settings.png");
   public static final ResourceLocation TEX_MAP_CARD1 = new ResourceLocation("flpv", "textures/gui/menu/map_card1.png");
   public static final ResourceLocation TEX_TEXRABOT = new ResourceLocation("flpv", "textures/gui/menu/texrabot.png");
   public static final ResourceLocation TEX_BUTTON_BG = new ResourceLocation("flpv", "textures/gui/menu/button_bg.png");
   public static final ResourceLocation TEX_LOC_BG_3 = new ResourceLocation("flpv", "textures/gui/menu/loc_bg_3.png");
   public static final ResourceLocation TEX_CASE_1 = new ResourceLocation("flpv", "textures/gui/cases/case_1.png");
   public static final ResourceLocation TEX_CASE_2 = new ResourceLocation("flpv", "textures/gui/cases/case_2.png");
   public static final ResourceLocation TEX_CASE_3 = new ResourceLocation("flpv", "textures/gui/cases/case_3.png");
   public static final ResourceLocation TEX_CASE_4 = new ResourceLocation("flpv", "textures/gui/cases/case_4.png");
   public static final ResourceLocation TEX_CASE_5 = new ResourceLocation("flpv", "textures/gui/cases/case_5.png");
   public static final ResourceLocation TEX_CASE_KNIFE = TEX_CASE_3;
   public static final ResourceLocation TEX_CASE_TECH = TEX_CASE_2;
   public static final ResourceLocation TEX_CASE_ATTACHMENT = TEX_CASE_1;
   public static final ResourceLocation TEX_CASE_SECONDARY = TEX_CASE_4;
   public static final ResourceLocation TEX_CASE_RED = TEX_CASE_5;
   public static final ResourceLocation TEX_VOLUME = new ResourceLocation("flpv", "textures/gui/menu/volume.png");
   public static PlayerModel<?> playerModelCache;
   public static boolean muteNextClickSound = false;

   private FLPVMenusDesign() {
   }

   public static void playClickSound() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
   }

   public static void playEquipSound() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ARMOR_EQUIP_LEATHER, 1.0F));
   }

   public static void playCloth4Sound() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WOOL_BREAK, 1.0F));
   }

   public static void playRouletteTickSound() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), 1.6F));
   }

   public static void playWinSound() {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0F));
   }

   public static void startScissor(FLPVTitleBaseScreen var0, int var1, int var2, int var3, int var4) {
      Minecraft var5 = Minecraft.getInstance();
      double var6 = var5.getWindow().getGuiScale();
      float var8 = var0.getScale();
      float var9 = var0.getOffsetX();
      float var10 = var0.getOffsetY();
      double var11 = var9 * var6 + var1 * var8 * var6;
      double var13 = var10 * var6 + var2 * var8 * var6;
      double var15 = var9 * var6 + var3 * var8 * var6;
      double var17 = var10 * var6 + var4 * var8 * var6;
      int var19 = (int)Math.round(var11);
      int var20 = (int)Math.round(var5.getWindow().getHeight() - var17);
      int var21 = (int)Math.round(var15 - var11);
      int var22 = (int)Math.round(var17 - var13);
      RenderSystem.enableScissor(var19, var20, Math.max(0, var21), Math.max(0, var22));
   }

   public static void endScissor() {
      RenderSystem.disableScissor();
   }

   public static void drawTextureCover(
      FLPVTitleBaseScreen var0, GuiGraphics var1, ResourceLocation var2, int var3, int var4, int var5, int var6, int var7, int var8
   ) {
      float var9 = (float)var5 / var7;
      float var10 = (float)var6 / var8;
      float var11 = Math.max(var9, var10);
      int var12 = Math.round(var7 * var11);
      int var13 = Math.round(var8 * var11);
      int var14 = var3 + (var5 - var12) / 2;
      int var15 = var4 + (var6 - var13) / 2;
      startScissor(var0, var3, var4, var3 + var5, var4 + var6);
      var1.blit(var2, var14, var15, var12, var13, 0.0F, 0.0F, var7, var8, var7, var8);
      endScissor();
   }

   public static void drawFullscreenBackground(GuiGraphics var0, ResourceLocation var1, int var2, int var3) {
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      var0.blit(var1, 0, 0, 0.0F, 0.0F, var2, var3, var2, var3);
      RenderSystem.disableBlend();
   }

   public static void drawOutline(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      drawOutline(var0, var1, var2, var3, var4, 1, var5);
   }

   public static void drawOutline(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      var0.fill(var1, var2, var1 + var3, var2 + var5, var6);
      var0.fill(var1, var2 + var4 - var5, var1 + var3, var2 + var4, var6);
      var0.fill(var1, var2 + var5, var1 + var5, var2 + var4 - var5, var6);
      var0.fill(var1 + var3 - var5, var2 + var5, var1 + var3, var2 + var4 - var5, var6);
   }

   public static ResourceLocation getPlayerSkin() {
      Minecraft var0 = Minecraft.getInstance();
      ResourceLocation var1 = null;
      if (var0.player != null) {
         var1 = var0.player.getSkinTextureLocation();
      } else if (var0.getUser() != null) {
         try {
            var1 = var0.getSkinManager().getInsecureSkinLocation(var0.getUser().getGameProfile());
         } catch (Throwable var3) {
         }
      }

      if (var1 == null) {
         var1 = DefaultPlayerSkin.getDefaultSkin(var0.getUser() != null ? var0.getUser().getGameProfile().getId() : UUID.randomUUID());
      }

      return var1;
   }

   public static void drawPlayerAvatar(GuiGraphics var0, int var1, int var2, int var3) {
      ResourceLocation var4 = getPlayerSkin();
      if (var4 != null) {
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         PlayerFaceRenderer.draw(var0, var4, var1, var2, var3, true, false);
         RenderSystem.disableBlend();
      }
   }

   public static void renderPlayerModelInsideBounds(GuiGraphics var0, int var1, int var2, int var3, float var4, float var5) {
      Minecraft var6 = Minecraft.getInstance();
      ResourceLocation var7 = getPlayerSkin();
      if (playerModelCache == null) {
         playerModelCache = new PlayerModel(FLPVPlainModels.player(false), false);
      }

      playerModelCache.young = false;
      playerModelCache.crouching = false;
      int var8 = var3 - var2;
      if (var8 > 10) {
         float var9 = var8 / 2.05F / 1.2F;
         float var10 = 2.05F * var9;
         float var11 = var2 + 0.55F * var9 + (var8 - var10) * 0.5F;
         float var12 = (float)Math.atan((var4 - var1) / 140.0F);
         float var13 = (float)Math.atan((var5 - (var2 + 0.3F * var8)) / 140.0F);
         playerModelCache.head.yRot = var12 * 0.6F;
         playerModelCache.head.xRot = var13 * 0.4F;
         playerModelCache.hat.copyFrom(playerModelCache.head);
         playerModelCache.body.yRot = 0.0F;
         playerModelCache.body.xRot = 0.0F;
         playerModelCache.rightArm.xRot = 0.0F;
         playerModelCache.rightArm.yRot = 0.0F;
         playerModelCache.rightArm.zRot = 0.05F;
         playerModelCache.leftArm.xRot = 0.0F;
         playerModelCache.leftArm.yRot = 0.0F;
         playerModelCache.leftArm.zRot = -0.05F;
         playerModelCache.rightLeg.xRot = 0.0F;
         playerModelCache.rightLeg.yRot = 0.0F;
         playerModelCache.leftLeg.xRot = 0.0F;
         playerModelCache.leftLeg.yRot = 0.0F;
         PoseStack var14 = var0.pose();
         var14.pushPose();
         var14.translate(var1, var11, 150.0);
         var14.scale(var9, var9, var9);
         var14.mulPose(new Quaternionf().rotationY((float) Math.PI));
         var14.mulPose(new Quaternionf().rotationY((float)Math.toRadians(6.0)));
         Lighting.setupForEntityInInventory();
         BufferSource var15 = var6.renderBuffers().bufferSource();
         RenderType var16 = RenderType.entityTranslucent(var7);
         VertexConsumer var17 = var15.getBuffer(var16);
         playerModelCache.renderToBuffer(var14, var17, 15728880, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
         var15.endBatch();
         Lighting.setupFor3DItems();
         var14.popPose();
      }
   }

   public static void renderPlayerModel3D(GuiGraphics var0, int var1, int var2, float var3, float var4, float var5) {
      int var6 = (int)(var3 * 2.05F);
      renderPlayerModelInsideBounds(var0, var1, (int)(var2 - 1.5F * var3 - 0.55F * var3), var2, var4, var5);
   }

   public static void drawSearchIcon(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      int var5 = var3 / 3;
      drawOutline(var0, var1 - var5 - 1, var2 - var5 - 1, var5 * 2 + 1, var5 * 2 + 1, 2, var4);

      for (int var6 = 0; var6 < 6; var6++) {
         var0.fill(var1 + var5 + var6, var2 + var5 + var6, var1 + var5 + var6 + 2, var2 + var5 + var6 + 2, var4);
      }
   }

   public static void drawAnimatedChevron(GuiGraphics var0, int var1, int var2, float var3, int var4) {
      for (int var5 = 0; var5 < 8; var5++) {
         float var6 = (4 - var5) * (1.0F - 2.0F * var3);
         int var7 = (int)(var2 + var6);
         var0.fill(var1 - var5, var7, var1 - var5 + 2, var7 + 2, var4);
         var0.fill(var1 + var5, var7, var1 + var5 + 2, var7 + 2, var4);
      }
   }

   public static void drawChevron(GuiGraphics var0, int var1, int var2, boolean var3, int var4) {
      drawAnimatedChevron(var0, var1, var2, var3 ? 1.0F : 0.0F, var4);
   }

   public static int drawHeaderBar(GuiGraphics var0, FLPVFont var1, String var2, int var3) {
      PoseStack var4 = var0.pose();
      byte var5 = 112;
      byte var6 = 46;
      var0.fill(0, var5, var3, var5 + 3, -2307672);
      var0.fill(0, var5 + 3, var3, var5 + var6 - 3, -586084596);
      var0.fill(0, var5 + var6 - 3, var3, var5 + var6, -2307672);
      float var7 = var1.getYForBox(var5, var6);
      var1.drawCentered(var4, var2, var3 / 2.0F, var7, -1);
      return var5 + var6;
   }
}
