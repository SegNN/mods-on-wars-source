package com.flpv.client.interaction;

import com.flpv.client.hud.BattleHud;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVUi;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.interaction.FLPVIncomingResponsePacket;
import com.flpv.util.FLPVUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class FLPVIncomingInteractionClient {
   private static int activeSenderEntityId = -1;
   private static String activeSenderName = "";
   private static int activeOfferType = 0;
   private static String activePromptText = "";
   private static long offerStartTime = 0L;
   private static final long OFFER_TIMEOUT_MS = 15000L;

   private FLPVIncomingInteractionClient() {
   }

   public static void setOffer(int var0, String var1, int var2, String var3) {
      if (var2 == 0) {
         if (var0 == activeSenderEntityId) {
            clearOffer();
         }
      } else {
         activeSenderEntityId = var0;
         activeSenderName = var1 != null ? var1 : "Игрок";
         activeOfferType = var2;
         activePromptText = var3 != null && !var3.isBlank() ? var3 : "Вам поступило предложение";
         offerStartTime = System.currentTimeMillis();
         Minecraft var4 = Minecraft.getInstance();
         if (var4.player != null) {
            var4.player.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_PLING.get(), 0.8F, 1.2F);
         }
      }
   }

   public static boolean hasActiveOffer() {
      if (activeSenderEntityId != -1 && activeOfferType != 0) {
         long var0 = System.currentTimeMillis() - offerStartTime;
         if (var0 > 15000L) {
            clearOffer();
            return false;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   public static void clearOffer() {
      activeSenderEntityId = -1;
      activeSenderName = "";
      activeOfferType = 0;
      activePromptText = "";
      offerStartTime = 0L;
   }

   public static void acceptCurrentOffer() {
      if (hasActiveOffer()) {
         int var0 = activeSenderEntityId;
         int var1 = activeOfferType;
         clearOffer();
         Minecraft var2 = Minecraft.getInstance();
         if (var2.options != null && var2.options.keyHotbarSlots != null) {
            for (KeyMapping var6 : var2.options.keyHotbarSlots) {
               while (var6.consumeClick()) {
               }
            }
         }

         FLPVNetwork.sendToServerSafe(new FLPVIncomingResponsePacket(var0, var1, true));
         if (var2.player != null) {
            var2.player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 0.7F, 1.4F);
            var2.player.displayClientMessage(Component.literal("§a[Взаимодействие] Вы приняли предложение."), true);
         }
      }
   }

   public static void declineCurrentOffer() {
      if (hasActiveOffer()) {
         int var0 = activeSenderEntityId;
         int var1 = activeOfferType;
         clearOffer();
         Minecraft var2 = Minecraft.getInstance();
         if (var2.options != null && var2.options.keyHotbarSlots != null) {
            for (KeyMapping var6 : var2.options.keyHotbarSlots) {
               while (var6.consumeClick()) {
               }
            }
         }

         FLPVNetwork.sendToServerSafe(new FLPVIncomingResponsePacket(var0, var1, false));
         if (var2.player != null) {
            var2.player.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 0.7F, 0.8F);
            var2.player.displayClientMessage(Component.literal("§c[Взаимодействие] Вы отклонили предложение."), true);
         }
      }
   }

   public static void renderHud(GuiGraphics var0, int var1, int var2, int var3) {
      if (hasActiveOffer()) {
         Minecraft var4 = Minecraft.getInstance();
         if (var4.player != null) {
            long var5 = System.currentTimeMillis() - offerStartTime;
            float var7 = 1.0F;
            if (var5 < 200L) {
               var7 = (float)var5 / 200.0F;
            } else if (var5 > 14600L) {
               var7 = (float)(15000L - var5) / 400.0F;
            }

            var7 = Math.max(0.0F, Math.min(1.0F, var7));
            FLPVFont var8 = FLPVFont.getNoAA(9.0F);
            FLPVFont var9 = FLPVFont.getNoAA(8.0F);
            int var10 = BattleHud.compassGuiY(var3);
            int var11 = var10 - 46;
            PoseStack var12 = var0.pose();
            var12.pushPose();
            float var13 = FLPVUtils.getGuiScaleCompensation();
            if (var13 != 1.0F) {
               float var14 = var1 / 2.0F;
               var12.translate(var14, var11, 0.0F);
               var12.scale(var13, var13, 1.0F);
               var12.translate(-var14, -var11, 0.0F);
            }

            float var31 = var8.getWidth(activePromptText);
            float var15 = (var1 - var31) / 2.0F;
            int var16 = (int)(255.0F * var7) << 24 | 16777215;
            var8.drawWithShadow(var12, activePromptText, var15, var11, var16);
            byte var17 = 54;
            byte var18 = 15;
            byte var19 = 12;
            int var20 = var17 * 2 + var19;
            int var21 = (var1 - var20) / 2;
            int var22 = var11 + 13;
            int var23 = (int)(221.0F * var7);
            int var24 = (int)(255.0F * var7);
            int var25 = var23 << 24 | 339478;
            int var26 = var24 << 24 | 2278750;
            var0.fill(var21, var22, var21 + var17, var22 + var18, var25);
            FLPVUi.outline(var0, var21, var22, var17, var18, var26);
            var9.drawCenteredInBoxWithShadow(var12, "§e[1] §aДА", var21, var22, var17, var18, (int)(255.0F * var7) << 24 | 16777215);
            int var27 = var21 + var17 + var19;
            int var28 = var23 << 24 | 3671301;
            int var29 = var24 << 24 | 15680580;
            var0.fill(var27, var22, var27 + var17, var22 + var18, var28);
            FLPVUi.outline(var0, var27, var22, var17, var18, var29);
            var9.drawCenteredInBoxWithShadow(var12, "§e[2] §cНЕТ", var27, var22, var17, var18, (int)(255.0F * var7) << 24 | 16777215);
            var12.popPose();
         }
      }
   }
}
