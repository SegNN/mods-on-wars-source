package com.flpv.client.hud;

import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVKeyMappings;
import com.flpv.client.FLPVMainMenuScreen;
import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVUi;
import com.flpv.compat.voicechat.FLPVVoicechatPlugin;
import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVSquadMember;
import com.flpv.data.FLPVSquadSnapshot;
import com.flpv.data.MapMarker;
import com.flpv.data.MapMarkerType;
import com.flpv.face.HeartRace;
import com.flpv.util.FLPVUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.resource.GunDisplayInstance;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import ru.liko.tacz_mechanics.movement.PlayerState;
import ru.liko.tacz_mechanics.movement.client.MovementClientHandler;

public final class ModernHudRenderer {
   private static final int PANEL = -1274082037;
   private static final int PANEL_DARK = -771094265;
   private static final int BORDER = 1442840575;
   private static final int BORDER_DIM = 620756991;
   private static final int ORANGE = -2307672;
   private static final int ORANGE_SOFT = -1428371032;
   private static final int TEXT = -1;
   private static final int TEXT_MUTED = -1194277193;
   private static final int RED = -43702;
   private static final int STAMINA_FILL = -1647670;
   private static final ResourceLocation ICON_STAND = new ResourceLocation("flpv", "textures/gui/hud/chel_stoit.png");
   private static final ResourceLocation ICON_SIT = new ResourceLocation("flpv", "textures/gui/hud/chel_sidit.png");
   private static final ResourceLocation ICON_PRONE = new ResourceLocation("flpv", "textures/gui/hud/chel_legit.png");
   private static final ResourceLocation ICON_STAMINA = new ResourceLocation("flpv", "textures/gui/hud/stamina.png");
   private static final ResourceLocation ICON_BULLET = new ResourceLocation("flpv", "textures/gui/hud/pulya.png");
   private static final ResourceLocation ICON_COMMANDER = new ResourceLocation("flpv", "textures/gui/icons/ic15.png");
   private static final ResourceLocation ICON_RADIO = new ResourceLocation("flpv", "textures/gui/hud/microphone.png");
   private static final ResourceLocation BLOCK_FONT = new ResourceLocation("flpv", "minecraft_ten_two");
   private static final Style BLOCK_STYLE = Style.EMPTY.withFont(BLOCK_FONT);
   private static float staminaAlpha;
   private static float staminaFill = 1.0F;
   private static String lastStanceKey = "stand";
   private static float stancePulse;
   private static int lastAmmo = Integer.MIN_VALUE;
   private static float ammoPulse;
   private static String lastFireMode = "";
   private static float firePulse;
   private static String targetPlayerInfo = null;
   private static long targetPlayerInfoExpiry = 0L;
   private static String notice = null;
   private static long noticeExpiry = 0L;
   private static int noticeColor = 14696512;

   public static void setTargetPlayerInfo(String var0) {
      targetPlayerInfo = var0;
      targetPlayerInfoExpiry = System.currentTimeMillis() + 4500L;
   }

   public static void setNotice(String var0) {
      setNotice(var0, 14696512);
   }

   public static void setNotice(String var0, int var1) {
      notice = var0;
      noticeColor = var1 & 16777215;
      noticeExpiry = System.currentTimeMillis() + 2600L;
   }

   private ModernHudRenderer() {
   }

   private static Component blockText(String var0) {
      return Component.literal(var0).withStyle(BLOCK_STYLE);
   }

   private static int blockWidth(Font var0, String var1) {
      return var0.width(blockText(var1));
   }

   private static void drawBlockText(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5, boolean var6) {
      var0.drawString(var1, blockText(var2), var3, var4, var5, var6);
   }

   public static void renderCompass(Minecraft var0, GuiGraphics var1, int var2) {
      LocalPlayer var3 = var0.player;
      if (var3 != null) {
         int var4 = BattleHud.width() / 2;
         int var5 = var4 - 99;
         int var6 = var5 + 198;
         int var7 = var6 - var5;
         int var8 = BattleHud.compassY(var2);
         float var10 = normalizeAngle(var3.getYRot());
         BattleHud.push(var1);
         var1.fill(var5 + 1, var8 + 1, var6 + 1, var8 + 2, 1073741824);
         var1.fill(var5, var8, var6, var8 + 1, -2130706433);
         float var11 = var7 / 120.0F;
         int var12 = (int)Math.floor(var10 - 62.0F);
         int var13 = (int)Math.ceil(var10 + 62.0F);

         for (int var14 = var12; var14 <= var13; var14++) {
            int var15 = normalizeAngleInt(var14);
            if (var15 % 5 == 0) {
               float var16 = wrapDegrees(var14 - var10);
               int var17 = Math.round(var4 + var16 * var11);
               if (var17 >= var5 && var17 <= var6) {
                  if (var15 % 45 == 0) {
                     var1.fill(var17 + 1, var8 - 3, var17 + 2, var8 + 1, -1879048192);
                     var1.fill(var17, var8 - 4, var17 + 1, var8 + 1, -1);
                     if (Math.abs(var17 - var4) >= 26) {
                        String var18 = compassLabel(var15);
                        BattleHud.small(var1, var18, var17 - (BattleHud.smallWidth(var18) - 1) / 2.0F, var8 + 5, -1, true);
                     }
                  } else if (var15 % 15 == 0) {
                     var1.fill(var17 + 1, var8 - 2, var17 + 2, var8 + 1, 2013265920);
                     var1.fill(var17, var8 - 3, var17 + 1, var8 + 1, -520093697);
                     if (Math.abs(var17 - var4) >= 26) {
                        String var27 = String.valueOf((var15 + 180) % 360);
                        BattleHud.small(var1, var27, var17 - (BattleHud.smallWidth(var27) - 1) / 2.0F, var8 + 5, -1194277193, true);
                     }
                  } else {
                     var1.fill(var17 + 1, var8 - 1, var17 + 2, var8 + 1, 1610612736);
                     var1.fill(var17, var8 - 2, var17 + 1, var8 + 1, -1593835521);
                  }
               }
            }
         }

         renderCaptureMarkers(var0, var1, var4, var8, var5, var6, var10, var11);
         renderPingMarkers(var0, var1, var4, var8 - 8, var5, var6, var10, var11);
         renderTacticalCompassMarkers(var0, var1, var4, var8, var5, var6, var10, var11);
         var1.fill(var4 + 1, var8 - 4, var4 + 2, var8 + 3, -1879048192);
         var1.fill(var4, var8 - 5, var4 + 1, var8 + 2, -2307672);
         int var24 = Math.round(var10 + 180.0F) % 360;
         BattleHud.centered(var1, compassLabel(Math.round(var10 / 45.0F) * 45) + " " + var24, var4 + 0.5F, var8 + 4, -1, true);
         long var25 = System.currentTimeMillis();
         FLPVPlayerCardHud.renderLine(var1, var4, var8 - 31);
         if (notice != null && var25 < noticeExpiry) {
            long var26 = noticeExpiry - var25;
            float var19 = var26 < 400L ? (float)var26 / 400.0F : 1.0F;
            var19 = Math.max(0.0F, Math.min(1.0F, var19));
            int var20 = BattleHud.width(notice) + 18;
            byte var21 = 14;
            int var22 = var4 - var20 / 2;
            int var23 = var8 - 54;
            var1.fill(var22, var23, var22 + var20, var23 + var21, (int)(230.0F * var19) << 24 | 1706506);
            FLPVMenusDesign.drawOutline(var1, var22, var23, var20, var21, 1, (int)(255.0F * var19) << 24 | noticeColor);
            if (var19 > 0.04F) {
               BattleHud.centered(var1, notice, var4, var23 + 3.5F, (int)(255.0F * var19) << 24 | 16765136, false);
            }
         }

         BattleHud.pop(var1);
      }
   }

   public static void renderStamina(Minecraft var0, GuiGraphics var1, double var2, boolean var4, int var5) {
      if (var0.player != null && !(var2 < 0.0)) {
         float var6 = !var4 && !(var2 < 79.9) ? 0.0F : 1.0F;
         staminaAlpha = smooth(staminaAlpha, var6, var6 > staminaAlpha ? 0.22F : 0.12F);
         if (!(staminaAlpha < 0.025F)) {
            float var7 = (float)Math.max(0.0, Math.min(1.0, var2 / 80.0));
            staminaFill = smooth(staminaFill, var7, 0.18F);
            byte var8 = 120;
            BattleHud.push(var1);
            int var9 = (BattleHud.width() - var8) / 2;
            int var10 = BattleHud.compassY(var5) - 22;
            drawStaminaBolt(var1, var9 - 7, var10 - 1, staminaAlpha);
            byte var14 = 2;
            var1.fill(var9, var10, var9 + var8, var10 + var14, withAlpha(1713248789, staminaAlpha));
            boolean var15 = HeartRace.on(var0.player);
            if (var15) {
               var1.fill(var9 + (int)Math.round(var8 / 3.0), var10, var9 + var8, var10 + var14, withAlpha(-1938941420, staminaAlpha));
            }

            int var16 = Math.round(var8 * staminaFill);
            if (var16 > 0) {
               int var17 = var7 < (var15 ? 0.12F : 0.25F) ? -43702 : -1647670;
               var1.fill(var9, var10, var9 + var16, var10 + var14, withAlpha(var17, staminaAlpha));
            }

            BattleHud.pop(var1);
         }
      }
   }

   public static void renderStance(Minecraft var0, GuiGraphics var1, int var2, int var3, float var4) {
      LocalPlayer var5 = var0.player;
      if (var5 != null) {
         ModernHudRenderer.StanceVisual var6 = resolveStance(var5);
         if (!var6.key.equals(lastStanceKey)) {
            lastStanceKey = var6.key;
            stancePulse = 1.0F;
         }

         stancePulse = smooth(stancePulse, 0.0F, 0.18F);
         byte var7 = 62;
         int var8 = Math.max(10, var3 - 42);
         byte var9 = 92;
         byte var10 = 30;
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         FLPVUi.drawRoundedRect(var1, var7, var8, var9, var10, -1274082037);
         FLPVUi.drawRoundedOutline(var1, var7, var8, var9, var10, stancePulse > 0.05F ? -1428371032 : 620756991);
         var1.fill(var7 + 1, var8 + var10 - 2, var7 + 1 + Math.round((var9 - 2) * (0.35F + stancePulse * 0.65F)), var8 + var10 - 1, -2307672);
         byte var11 = 20;
         byte var12 = 9;
         int var13 = var12 * 2 + 1;
         int var14 = Math.max(var11, var13);
         int var15 = var8 + (var10 - var14) / 2;
         int var16 = FLPVUi.centerInRow(var15, var14, var11);
         int var17 = var15 + (var14 - var13) / 2;
         drawIcon(var1, var6.icon, var7 + 6, var16, var11, 1.0F);
         drawBlockText(var1, var0.font, var6.label, var7 + 31, var17, -1, true);
         drawBlockText(var1, var0.font, "STANCE", var7 + 31, var17 + var12 + 1, -1194277193, false);
      }
   }

   public static String resolveFireMode(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         CompoundTag var1 = var0.getTag();
         if (var1 != null && var1.contains("GunFireMode")) {
            String var2 = var1.getString("GunFireMode").toUpperCase(Locale.ROOT);
            if (var2.contains("AUTO")) {
               return "AUTO";
            } else {
               return var2.contains("BURST") ? "BURST" : "SEMI";
            }
         } else {
            return "SEMI";
         }
      } else {
         return "SEMI";
      }
   }

   public static void renderWeaponHud(
      Minecraft var0,
      GuiGraphics var1,
      int var2,
      int var3,
      ItemStack var4,
      GunDisplayInstance var5,
      int var6,
      int var7,
      int var8,
      int var9,
      String var10,
      float var11
   ) {
      Font var12 = var0.font;
      int var13 = var2 < 520 ? 126 : 136;
      byte var14 = 44;
      double var15 = var0.getWindow().getGuiScale();
      float var17 = var15 >= 4.0 ? 0.7692308F : 1.0F;
      float var18 = var17 * FLPVUtils.getGuiScaleCompensation();
      int var19 = var18 == 1.0F ? Math.max(6, var2 - var13 - 10) : Math.max(6, Math.round((var2 - 10) / var18 - var13));
      int var20 = var18 == 1.0F ? Math.max(6, var3 - var14 - 10) : Math.max(6, Math.round((var3 - 10) / var18 - var14));
      if (var6 != lastAmmo) {
         lastAmmo = var6;
         ammoPulse = 1.0F;
      }

      ammoPulse = smooth(ammoPulse, 0.0F, 0.2F);
      if (!var10.equals(lastFireMode)) {
         lastFireMode = var10;
         firePulse = 1.0F;
      }

      firePulse = smooth(firePulse, 0.0F, 0.18F);
      PoseStack var21 = var1.pose();
      if (var18 != 1.0F) {
         var21.pushPose();
         var21.scale(var18, var18, 1.0F);
      }

      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      FLPVUi.drawRoundedRect(var1, var19, var20, var13, var14, -1274082037);
      FLPVUi.drawRoundedOutline(var1, var19, var20, var13, var14, 620756991);
      var1.fill(var19 + 6, var20, var19 + var13 - 6, var20 + 1, -385875969);
      ModernHudRenderer.StanceVisual var22 = resolveStance(var0.player);
      if (!var22.key.equals(lastStanceKey)) {
         lastStanceKey = var22.key;
         stancePulse = 1.0F;
      }

      stancePulse = smooth(stancePulse, 0.0F, 0.18F);
      float var23 = 0.78F;
      String var24 = ellipsize(var12, var4.getHoverName().getString(), (int)((var13 - 62) / var23));
      drawScaled(var1, var12, var24, var19 + 7, var20 + 6, -1194277193, var23);
      drawGunSilhouette(var1, var5.getHUDTexture(), var19 + 49, var20 + 17, 34, 12);
      int var25 = var7 > 0 && var6 <= Math.max(3, var7 / 4) ? -43702 : -1;
      String var26 = String.format(Locale.US, "%02d", Math.max(0, Math.min(99, var6)));
      float var27 = 1.14F + ammoPulse * 0.04F;
      int var28 = var19 + var13 - 9;
      int var29 = var20 + 15;
      drawScaledRight(var1, var12, var26, var28, var29, var25, var27);
      drawIcon(var1, var22.icon, var19 + 8, var20 + 31, 9, 1.0F);
      drawBlockText(var1, var12, var22.label, var19 + 25, var20 + 32, stancePulse > 0.05F ? -2307672 : -1, true);
      float var30 = var7 > 0 ? Math.max(0.0F, Math.min(1.0F, (float)var6 / var7)) : 0.0F;
      drawMagazineRow(var1, var19 + var13 - 50, var20 + var14 - 13, var9, var30);
      renderFireModeChip(var1, var12, var19 + var13 - 43, var20 + 5, 36, 12, var10);
      if (var18 != 1.0F) {
         var21.popPose();
      }
   }

   private static void renderCaptureMarkers(Minecraft var0, GuiGraphics var1, int var2, int var3, int var4, int var5, float var6, float var7) {
      if (var0.player != null) {
         for (CapturePoint var9 : FLPVClientData.points()) {
            double var10 = var9.x() - var0.player.getX();
            double var12 = var9.z() - var0.player.getZ();
            double var14 = Math.atan2(-var10, var12);
            float var16 = normalizeAngle((float)Math.toDegrees(var14));
            float var17 = wrapDegrees(var16 - var6);
            if (!(var17 < -50.0F) && !(var17 > 50.0F)) {
               int var18 = Math.round(var2 + var17 * var7);
               if (var18 >= var4 && var18 <= var5) {
                  int var19 = var9.owner() == CapturePoint.Owner.NEUTRAL ? -251658241 : var9.owner().color() & 16777215 | -268435456;
                  if (var9.capturing() && var9.capturingTeam() != CapturePoint.Owner.NEUTRAL && System.currentTimeMillis() / 350L % 2L == 0L) {
                     var19 = var9.capturingTeam().color() & 16777215 | -268435456;
                  }

                  int var20 = var3 - 17;
                  FLPVUi.drawRoundedRect(var1, var18 - 4, var20, 9, 9, var19);
                  String var21 = String.valueOf(var9.letter()).toUpperCase(Locale.ROOT);
                  BattleHud.small(var1, var21, var18 + 0.5F - BattleHud.smallWidth(var21) / 2.0F, var20 + 1.8F, -16448508, false);
                  FLPVClientData.TargetOrder var22 = FLPVClientData.getEffectiveOrder();
                  if (Character.toUpperCase(var9.letter()) == Character.toUpperCase(var22.pointLetter()) && !var22.action().equalsIgnoreCase("none")) {
                     int var23 = var22.action().equalsIgnoreCase("attack") ? -58854 : -11887361;
                     long var24 = System.currentTimeMillis() % 1000L;
                     float var26 = 1.0F + 0.2F * (float)Math.sin(var24 * Math.PI / 500.0);
                     int var27 = Math.round(8.0F * var26);
                     var1.pose().pushPose();
                     var1.pose().translate(var18, var20 + 4, 0.0F);
                     var1.pose().scale(var26, var26, 1.0F);
                     FLPVMenusDesign.drawOutline(var1, -var27 / 2 - 2, -var27 / 2 - 2, var27 + 4, var27 + 4, 1, var23);
                     var1.pose().popPose();
                  }
               }
            }
         }
      }
   }

   private static void renderPingMarkers(Minecraft var0, GuiGraphics var1, int var2, int var3, int var4, int var5, float var6, float var7) {
      if (var0.player != null) {
         for (FLPVClientData.Ping var9 : FLPVClientData.getActivePings()) {
            double var10 = var9.x - var0.player.getX();
            double var12 = var9.z - var0.player.getZ();
            double var14 = Math.sqrt(var10 * var10 + var12 * var12);
            if (!(var14 > 150.0) || var9.map) {
               double var16 = Math.atan2(-var10, var12);
               float var18 = normalizeAngle((float)Math.toDegrees(var16));
               float var19 = wrapDegrees(var18 - var6);
               if (!(var19 < -50.0F) && !(var19 > 50.0F)) {
                  int var20 = Math.round(var2 + var19 * var7);
                  if (var20 >= var4 && var20 <= var5) {
                     int var21 = var3 + 2;
                     var1.fill(var20, var21 - 3, var20 + 1, var21 + 4, -43702);
                     var1.fill(var20 - 3, var21, var20 + 4, var21 + 1, -43702);
                     var1.fill(var20 - 1, var21 - 1, var20 + 2, var21 + 2, -1426122214);
                  }
               }
            }
         }
      }
   }

   private static void renderTacticalCompassMarkers(Minecraft var0, GuiGraphics var1, int var2, int var3, int var4, int var5, float var6, float var7) {
      if (var0.player != null) {
         long var8 = System.currentTimeMillis();
         FLPVSquadSnapshot var10 = FLPVClientData.squad();
         String var11 = var10 != null && var10.hasSquad() ? var10.leaderName() : "";
         boolean var12 = var10 != null && var10.hasSquad();
         int var13 = 1;
         if (var12 && var10.availableSquads() != null && var11 != null) {
            for (int var14 = 0; var14 < var10.availableSquads().size(); var14++) {
               if (var10.availableSquads().get(var14).leaderName().equalsIgnoreCase(var11)) {
                  var13 = var14 + 1;
                  break;
               }
            }
         }

         for (MapMarker var15 : FLPVClientData.markers()) {
            if (!var15.isExpired(var8)) {
               boolean var16 = var12 && !var11.isBlank() && var15.owner().equalsIgnoreCase(var11);
               boolean var17 = var15.squadId() > 0 && var15.squadId() == var13;
               boolean var18 = var15.type() == MapMarkerType.MOVE
                  || var15.type() == MapMarkerType.PING_EYE
                  || var15.type() == MapMarkerType.SQUAD_RHOMBUS
                  || var15.type() == MapMarkerType.OBJECTIVE_ATTACK
                  || var15.type() == MapMarkerType.OBJECTIVE_DEFEND;
               if (var18
                  && (
                     var15.type() != MapMarkerType.MOVE && var15.type() != MapMarkerType.PING_EYE && var15.type() != MapMarkerType.SQUAD_RHOMBUS
                        || var16
                        || var17
                        || var10 != null && var10.localLeader()
                  )) {
                  double var19 = var15.x() - var0.player.getX();
                  double var21 = var15.z() - var0.player.getZ();
                  double var23 = Math.sqrt(var19 * var19 + var21 * var21);
                  double var25 = Math.atan2(-var19, var21);
                  float var27 = normalizeAngle((float)Math.toDegrees(var25));
                  float var28 = wrapDegrees(var27 - var6);
                  if (!(var28 < -50.0F) && !(var28 > 50.0F)) {
                     int var29 = Math.round(var2 + var28 * var7);
                     if (var29 >= var4 && var29 <= var5) {
                        float var30 = var15.getAlpha(var8);
                        if (!(var30 < 0.05F)) {
                           byte var31 = 13;
                           int var32 = var3 - 18;
                           RenderSystem.enableBlend();
                           RenderSystem.defaultBlendFunc();
                           RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var30);
                           if (var15.type().icon() != null) {
                              RenderSystem.setShaderTexture(0, var15.type().icon());
                              RenderSystem.texParameter(3553, 10240, 9728);
                              RenderSystem.texParameter(3553, 10241, 9728);
                              var1.blit(var15.type().icon(), var29 - var31 / 2, var32 - var31 / 2, var31, var31, 0.0F, 0.0F, 1, 1, 1, 1);
                           } else {
                              int var33 = var15.type().color();
                              var1.fill(var29 - 3, var32 - 3, var29 + 3, var32 + 3, Math.round(var30 * 255.0F) << 24 | var33 & 16777215);
                           }

                           String var35 = (int)Math.round(var23) + " м";
                           BattleHud.small(
                              var1, var35, var29 - BattleHud.smallWidth(var35) / 2.0F, var32 - var31 / 2 - 7, Math.round(var30 * 220.0F) << 24 | 16777215, true
                           );
                           RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void renderFireModeChip(GuiGraphics var0, Font var1, int var2, int var3, int var4, int var5, String var6) {
      int var7 = firePulse > 0.05F ? -2307672 : 620756991;
      FLPVUi.drawRoundedRect(var0, var2, var3, var4, var5, -771094265);
      FLPVUi.drawRoundedOutline(var0, var2, var3, var4, var5, var7);
      int var8 = blockWidth(var1, var6);
      drawBlockText(var0, var1, var6, var2 + var4 / 2 - var8 / 2, var3 + 1, -1, true);
   }

   private static void drawMagazineRow(GuiGraphics var0, int var1, int var2, int var3, float var4) {
      int var5 = Math.max(0, Math.min(6, var3));

      for (int var6 = 0; var6 < 7; var6++) {
         int var7;
         if (var6 == 0) {
            var7 = var4 <= 0.25F ? -1754827 : (var4 <= 0.5F ? -1459895 : -385875969);
         } else if (var6 <= var5) {
            var7 = -536870913;
         } else {
            var7 = 956301311;
         }

         int var8 = var1 + var6 * 6;
         var0.fill(var8 + 1, var2 + 1, var8 + 4, var2 + 8, var7);
         var0.fill(var8 + 2, var2, var8 + 5, var2 + 2, var7);
         var0.fill(var8, var2 + 6, var8 + 3, var2 + 9, var7);
      }
   }

   private static void drawGunSilhouette(GuiGraphics var0, ResourceLocation var1, int var2, int var3, int var4, int var5) {
      RenderSystem.setShader(GameRenderer::getPositionTexShader);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 0.92F);
      RenderSystem.enableBlend();
      byte var6 = 39;
      byte var7 = 13;
      float var8 = Math.min((float)var4 / var6, (float)var5 / var7);
      var8 = Math.max(1.0F, var8);
      int var9 = Math.round(var6 * var8);
      int var10 = Math.round(var7 * var8);
      PoseStack var11 = var0.pose();
      var11.pushPose();
      var11.translate(var2 + (var4 - var9) / 2.0F, var3 + (var5 - var10) / 2.0F, 0.0F);
      var11.scale(var8, var8, 1.0F);
      var0.blit(var1, 0, 0, 0.0F, 0.0F, var6, var7, var6, var7);
      var11.popPose();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   private static ModernHudRenderer.StanceVisual resolveStance(LocalPlayer var0) {
      try {
         PlayerState var1 = MovementClientHandler.getClientState();
         if (var1 == null) {
            var1 = MovementClientHandler.getStateForPlayer(var0);
         }

         if (var1 != null) {
            if (var1.isCrawling()) {
               return new ModernHudRenderer.StanceVisual("prone", "ЛЕЖА", ICON_PRONE);
            }

            if (var1.isSitting()) {
               return new ModernHudRenderer.StanceVisual("sit", "СИДЯ", ICON_SIT);
            }
         }
      } catch (Throwable var2) {
      }

      if (var0.getBbHeight() < 0.9F) {
         return new ModernHudRenderer.StanceVisual("prone", "ЛЕЖА", ICON_PRONE);
      } else {
         return var0.isCrouching() ? new ModernHudRenderer.StanceVisual("sit", "СИДЯ", ICON_SIT) : new ModernHudRenderer.StanceVisual("stand", "СТОЯ", ICON_STAND);
      }
   }

   private static void drawIcon(GuiGraphics var0, ResourceLocation var1, int var2, int var3, int var4, float var5) {
      RenderSystem.setShader(GameRenderer::getPositionTexShader);
      RenderSystem.enableBlend();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, Math.max(0.0F, Math.min(1.0F, var5)));
      int var6 = var1 == ICON_BULLET ? 1254 : 800;
      var0.blit(var1, var2, var3, var4, var4, 0.0F, 0.0F, var6, var6, var6, var6);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
   }

   private static void drawStaminaBolt(GuiGraphics var0, int var1, int var2, float var3) {
      int var4 = withAlpha(-1, var3);
      var0.fill(var1 + 2, var2, var1 + 4, var2 + 1, var4);
      var0.fill(var1 + 1, var2 + 1, var1 + 3, var2 + 2, var4);
      var0.fill(var1, var2 + 2, var1 + 4, var2 + 3, var4);
      var0.fill(var1 + 1, var2 + 3, var1 + 3, var2 + 4, var4);
      var0.fill(var1 + 1, var2 + 4, var1 + 2, var2 + 5, var4);
   }

   private static void drawScaledRight(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5, float var6) {
      int var7 = Math.round(blockWidth(var1, var2) * var6);
      drawScaled(var0, var1, var2, var3 - var7, var4, var5, var6);
   }

   private static void drawScaled(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5, float var6) {
      PoseStack var7 = var0.pose();
      var7.pushPose();
      var7.translate(var3, var4, 0.0F);
      var7.scale(var6, var6, 1.0F);
      drawBlockText(var0, var1, var2, 0, 0, var5, true);
      var7.popPose();
   }

   private static String ellipsize(Font var0, String var1, int var2) {
      if (blockWidth(var0, var1) <= var2) {
         return var1;
      } else {
         String var3 = "...";
         int var4 = blockWidth(var0, var3);
         String var5 = var1;

         while (!var5.isEmpty() && blockWidth(var0, var5) + var4 > var2) {
            var5 = var5.substring(0, var5.length() - 1);
         }

         return var5 + var3;
      }
   }

   private static float smooth(float var0, float var1, float var2) {
      return var0 + (var1 - var0) * Math.max(0.0F, Math.min(1.0F, var2));
   }

   private static int withAlpha(int var0, float var1) {
      int var2 = Math.round((var0 >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, var1)));
      return var0 & 16777215 | var2 << 24;
   }

   private static int clamp(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private static float normalizeAngle(float var0) {
      return (var0 % 360.0F + 360.0F) % 360.0F;
   }

   private static int normalizeAngleInt(int var0) {
      return (var0 % 360 + 360) % 360;
   }

   private static float wrapDegrees(float var0) {
      return (var0 + 540.0F) % 360.0F - 180.0F;
   }

   private static String compassLabel(int var0) {
      int var1 = normalizeAngleInt(var0);

      return switch (var1) {
         case 0 -> "Ю";
         case 45 -> "ЮЗ";
         case 90 -> "З";
         case 135 -> "СЗ";
         case 180 -> "С";
         case 225 -> "СВ";
         case 270 -> "В";
         case 315 -> "ЮВ";
         default -> String.format(Locale.US, "%03d", var1);
      };
   }

   public static int squadPanel(Minecraft var0) {
      if (var0.player == null) {
         return 0;
      } else {
         FLPVRanks.Subdivision var1 = FLPVClientData.getPlayerUnit(var0.player.getUUID());
         FLPVSquadSnapshot var2 = FLPVClientData.squad();
         return (var1 == null || var1 == FLPVRanks.Subdivision.NONE) && var2 != null && var2.hasSquad() && !var2.members().isEmpty()
            ? Math.round((26 + var2.members().size() * 22 + 2) * 0.45F) + 8
            : 0;
      }
   }

   public static void renderSquadHud(Minecraft var0, GuiGraphics var1, int var2, int var3) {
      if (var0.player != null) {
         FLPVRanks.Subdivision var4 = FLPVClientData.getPlayerUnit(var0.player.getUUID());
         if (var4 != null && var4 != FLPVRanks.Subdivision.NONE) {
            return;
         }
      }

      FLPVSquadSnapshot var52 = FLPVClientData.squad();
      if (var52 != null && var52.hasSquad()) {
         List var5 = var52.members();
         if (!var5.isEmpty()) {
            int var6 = var2 < 520 ? 126 : 136;
            double var7 = var0.getWindow().getGuiScale();
            float var9 = var7 >= 4.0 ? 0.7692308F : 1.0F;
            float var10 = var9 * FLPVUtils.getGuiScaleCompensation();
            int var11 = (int)(var3 - 10 - 44.0F * var10);
            float var12 = 0.45F;
            int var13 = Math.round(var6 * var10 / var12);
            byte var14 = 26;
            byte var15 = 22;
            int var16 = var14 + var5.size() * var15 + 2;
            int var17 = Math.round((var2 - 10) / var12) - var13;
            int var18 = Math.round((var11 - 8) / var12) - var16;
            PoseStack var19 = var1.pose();
            var19.pushPose();
            var19.scale(var12, var12, 1.0F);
            FLPVUi.drawRoundedRect(var1, var17, var18, var13, var16, -1274082037);
            var1.fill(var17 + 6, var18, var17 + var13 - 6, var18 + 1, -385875969);
            var1.fill(var17 + 10, var18 + var14, var17 + var13 - 10, var18 + var14 + 1, 872415231);
            byte var20 = 18;
            int var21 = var17 + 8;
            int var22 = var18 + (var14 - var20) / 2;
            drawIcon(var1, ICON_COMMANDER, var21, var22, var20, 1.0F);
            int var23 = 1;
            String var24 = var52.leaderName();
            if (var52.availableSquads() != null && var24 != null) {
               for (int var25 = 0; var25 < var52.availableSquads().size(); var25++) {
                  if (var52.availableSquads().get(var25).leaderName().equals(var24)) {
                     var23 = var25 + 1;
                     break;
                  }
               }
            }

            String var53 = FLPVSquadSnapshot.formatSquadName(var23, var52.customName());
            String var26 = "[" + var5.size() + "/" + var52.maxMembers() + "]";
            FLPVFont var27 = FLPVFont.get(13.0F);
            int var28 = var21 + var20 + 8;
            var27.draw(var19, var53, var28, var18 + (var14 - var27.getLineHeight()) / 2.0F, -1);
            var27.drawRight(var19, var26, var17 + var13 - 8, var18 + (var14 - var27.getLineHeight()) / 2.0F, -7699842);
            FLPVFont var29 = FLPVFont.get(9.5F);
            int var30 = var18 + var14 + 2;

            for (int var31 = 0; var31 < var5.size(); var31++) {
               FLPVSquadMember var32 = (FLPVSquadMember)var5.get(var31);
               var1.fill(var17 + 2, var30, var17 + var13 - 2, var30 + var15, 301989887);
               if (var31 < var5.size() - 1) {
                  var1.fill(var17 + 10, var30 + var15, var17 + var13 - 10, var30 + var15 + 1, 301989887);
               }

               boolean var33 = var32.leader();
               String var34 = var32.name();
               String var35 = getMemberRoleLabel(var32);
               String var36 = var34.toUpperCase() + " [" + var35.toUpperCase() + "]";
               int var37 = var33 ? -14498466 : (FLPVClientData.isTeamLeaderByName(var34) ? -14498466 : -3094857);
               int var38 = var17 + 8;
               ResourceLocation var39 = FLPVMainMenuScreen.getRoleIcon(var35);
               int var40 = FLPVUi.centerInRow(var30, var15, var29.getLineHeight());
               if (var39 != null) {
                  byte var41 = 20;
                  int var42 = FLPVUi.centerInRow(var30, var15, var41);
                  drawIcon(var1, var39, var38, var42, var41, 1.0F);
                  var38 += var41 + 5;
               }

               var29.draw(var19, var36, var38, var40, var37);
               UUID var54 = getPlayerUuid(var0, var34);
               if (var54 == null && var0.player != null && var0.player.getGameProfile().getName().equalsIgnoreCase(var34)) {
                  var54 = var0.player.getUUID();
               }

               float var55 = FLPVVoicechatPlugin.getTalkingAlpha(var54);
               if (var32.local() && (FLPVKeyMappings.isSquadRadioPressed() || FLPVKeyMappings.isCommanderRadioPressed())) {
                  var55 = 1.0F;
               }

               if (var55 > 0.05F) {
                  byte var43 = 11;
                  float var44 = var29.getWidth(var36);
                  int var45 = var38 + (int)var44 + 5;
                  int var46 = var30 + (var15 - var43) / 2 + 1;
                  drawIcon(var1, ICON_RADIO, var45, var46, var43, var55);
               }

               int var56 = getPlayerHealth(var0, var34);
               boolean var57 = var56 <= 0;
               if (var0.level != null) {
                  for (Player var60 : var0.level.players()) {
                     if (var60.getGameProfile().getName().equalsIgnoreCase(var34)) {
                        if (!var60.isAlive() || var60.isDeadOrDying() || var54 != null && FLPVClientData.isKnocked(var54)) {
                           var57 = true;
                        }
                        break;
                     }
                  }
               }

               byte var59 = 38;
               byte var61 = 14;
               int var47 = var17 + var13 - var59 - 6;
               int var48 = var30 + (var15 - var61) / 2;
               if (var57) {
                  FLPVFont var49 = FLPVFont.get(11.0F);
                  var49.drawCentered(var19, "✕", var47 + var59 / 2.0F, var48 + (var61 - var49.getLineHeight()) / 2.0F + 0.5F, -1096636);
               } else {
                  String var62 = var56 + " HP";
                  int var50;
                  int var51;
                  if (var56 <= 6) {
                     var50 = 1442788147;
                     var51 = -43691;
                  } else if (var56 <= 14) {
                     var50 = 1442827315;
                     var51 = -13261;
                  } else {
                     var50 = 1429471027;
                     var51 = -11141291;
                  }

                  var1.fill(var47, var48, var47 + var59, var48 + var61, var50);
                  FLPVMenusDesign.drawOutline(var1, var47, var48, var59, var61, 1, var51 & 2013265919);
                  var29.drawCentered(var19, var62, var47 + var59 / 2.0F, var48 + (var61 - var29.getLineHeight()) / 2.0F, var51);
               }

               var30 += var15;
            }

            FLPVUi.drawRoundedOutline(var1, var17, var18, var13, var16, 620756991);
            var19.popPose();
         }
      }
   }

   private static String getMemberRoleLabel(FLPVSquadMember var0) {
      return var0.leader() ? "КОМАНДИР" : "БОЕЦ";
   }

   private static int getPlayerHealth(Minecraft var0, String var1) {
      if (var0.level != null) {
         for (Player var3 : var0.level.players()) {
            if (var3.getGameProfile().getName().equalsIgnoreCase(var1)) {
               return (int)Math.ceil(var3.getHealth());
            }
         }
      }

      return 20;
   }

   private static UUID getPlayerUuid(Minecraft var0, String var1) {
      if (var0.level != null) {
         for (Player var3 : var0.level.players()) {
            if (var3.getGameProfile().getName().equalsIgnoreCase(var1)) {
               return var3.getUUID();
            }
         }
      }

      if (var0.getConnection() != null) {
         PlayerInfo var4 = var0.getConnection().getPlayerInfo(var1);
         if (var4 != null) {
            return var4.getProfile().getId();
         }
      }

      return null;
   }

   private static final class StanceVisual {
      final String key;
      final String label;
      final ResourceLocation icon;

      StanceVisual(String var1, String var2, ResourceLocation var3) {
         this.key = var1;
         this.label = var2;
         this.icon = var3;
      }
   }
}
