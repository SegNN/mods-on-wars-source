package com.flpv.client.hud;

import com.flpv.client.BandageReviveClient;
import com.flpv.client.FLPVClientData;
import com.flpv.client.kpz.CuffDownedClient;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.explosives.client.MinePlantClient;
import com.flpv.item.MedicalItem;
import com.flpv.util.FLPVUtils;
import com.mojang.blaze3d.platform.Window;
import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class FLPVReviveHudRenderer {
   public static final double ALLY_RANGE = 120.0;
   private static final int ROWS = 5;
   private static float animReviveProgress = 0.0F;
   private static float rate;
   private static float rateFrom;
   private static long rateSince;

   private FLPVReviveHudRenderer() {
   }

   public static void render(Minecraft var0, GuiGraphics var1, int var2, int var3, float var4) {
      if (var0.player != null && var0.level != null && !var0.options.hideGui) {
         boolean var5 = ClientDownedState.localDownedEntityId() >= 0;
         float var6 = ClientDownedState.reviveProgress();
         if (Math.abs(var6 - animReviveProgress) > 0.001F) {
            animReviveProgress = animReviveProgress + (var6 - animReviveProgress) * 0.25F;
         } else {
            animReviveProgress = var6;
         }

         boolean var7 = var6 > 0.001F || animReviveProgress > 0.01F;
         int var8 = !var7 && !var5 && var0.screen == null ? BandageReviveClient.target() : -1;
         if (var8 < 0
            && !var7
            && !var5
            && var0.screen == null
            && var0.crosshairPickEntity != null
            && ClientDownedState.isDowned(var0.crosshairPickEntity.getId())
            && var0.player.distanceToSqr(var0.crosshairPickEntity) <= 16.0) {
            var8 = var0.crosshairPickEntity.getId();
         }

         if (CuffDownedClient.busy()) {
            var8 = -1;
            var7 = false;
         }

         if (var7 || var5 || var8 >= 0) {
            Window var9 = var0.getWindow();
            float var10 = Math.max(2.0F, (float)Math.round(var9.getHeight() / 440.0F));
            int var11 = Math.max(1, Math.round(var9.getWidth() / var10));
            int var12 = Math.max(1, Math.round(var9.getHeight() / var10));
            FLPVPixelCanvas var13 = FLPVPixelCanvas.anchored(var1, 0, 0, var11, var12, var10);
            var13.begin();

            try {
               if (var8 >= 0) {
                  drawLiftHint(var13, var0, var11, var12, var8);
               }

               if (var7 && var5) {
                  drawReviveBar(var13, var11, var12, animReviveProgress);
               }

               if (var5) {
                  drawAllies(var13, var0, var12);
               }
            } finally {
               var13.end();
            }

            if (var7 && !var5) {
               liftStrip(var1, var0, animReviveProgress);
            }
         }
      }
   }

   private static void liftStrip(GuiGraphics var0, Minecraft var1, float var2) {
      int var3 = ClientDownedState.reviveEntityId();
      String var4 = var3 >= 0 && var1.level.getEntity(var3) instanceof Player var5 ? var5.getGameProfile().getName() : "бойца";
      ItemStack var8 = var1.player.getMainHandItem();
      float var9 = !FLPVUtils.isBandage(var8) ? 10.0F : (MedicalItem.isKit(var8) ? 3.3F : 5.0F);
      float var7 = Math.max(0.0F, Math.min(1.0F, var2));
      MinePlantClient.strip(var0, "Поднимаете " + var4, var7, (1.0F - var7) * var9, 1.0F);
   }

   private static void drawLiftHint(FLPVPixelCanvas var0, Minecraft var1, int var2, int var3, int var4) {
      if (var1.level.getEntity(var4) instanceof Player var5) {
         boolean var25 = var4 == BandageReviveClient.target();
         boolean var7 = BandageReviveClient.bandageInHand();
         boolean var8 = BandageReviveClient.mayLift(var4);
         boolean var9 = FLPVClientData.relationOf(var5) == 1;
         String var10 = var5.getGameProfile().getName().toUpperCase(Locale.ROOT);
         boolean var12 = FLPVKpzClient.isCuffed(var5.getUUID());
         boolean var13 = !var12 && CuffDownedClient.cuffsInHand();
         String var11 = (var9 ? "СВОЙ" : "ВРАГ") + (var12 ? " В НАРУЧНИКАХ" : " РАНЕН");
         String var14 = !var25
            ? "ПОДОЙДИТЕ БЛИЖЕ"
            : (
               var13
                  ? "НАДЕТЬ НАРУЧНИКИ · 2,5 СЕК"
                  : (
                     !var8
                        ? "НУЖЕН БИНТ ИЛИ АПТЕЧКА"
                        : (var7 ? (MedicalItem.isKit(var1.player.getMainHandItem()) ? "ПОДНЯТЬ · 3,3 СЕК" : "ПОДНЯТЬ · 5 СЕК") : "ПОДНЯТЬ · 10 СЕК")
                  )
            );
         boolean var15 = var25 && (var8 || var13);
         int var16 = var15 ? -11870106 : -2307672;
         float var17 = var15 ? BodyCardHud.key(var0, 0.0F, 0.0F, "ПКМ", var14, 0, false) : var0.textWidth(var14, 5.0F);
         float var18 = var17 + 7.0F + BodyCardHud.key(var0, 0.0F, 0.0F, "SHIFT+ПКМ", "ТАЩИТЬ", 0, false);
         float var19 = var0.textWidth(var11, 4.4F) + 5.0F + var0.textWidth(var10, 6.0F);
         float var20 = 34.0F + Math.max(var18, var19) + 7.0F;
         float var21 = 32.0F;
         float var22 = Math.round((var2 - var20) / 2.0F);
         float var23 = var3 / 2.0F + 22.0F;
         BodyCardHud.frame(var0, var22, var23, var20, var21, BodyCardHud.ICON_LIFT, var16, 1.0F);
         float var24 = var22 + 24.0F + 9.0F;
         var0.text(var11, var24, var23 + 5.0F, 9.0F, 4.4F, var9 ? -11870106 : -37024);
         var0.text(var10, var24 + var0.textWidth(var11, 4.4F) + 5.0F, var23 + 4.0F, 10.0F, 6.0F, -3094857);
         if (var15) {
            BodyCardHud.key(var0, var24, var23 + 17.0F, "ПКМ", var14, var16, true);
         } else {
            var0.text(var14, var24, var23 + 17.0F, 10.0F, 5.0F, -2307672);
         }

         BodyCardHud.key(var0, var24 + var17 + 7.0F, var23 + 17.0F, "SHIFT+ПКМ", "ТАЩИТЬ", -2307672, true);
      }
   }

   private static float secondsLeft(float var0) {
      long var1 = System.currentTimeMillis();
      if (rateSince != 0L && !(var0 < rateFrom) && !(var0 <= 0.001F)) {
         if (var1 - rateSince > 400L && var0 > rateFrom) {
            rate = (var0 - rateFrom) * 1000.0F / (float)(var1 - rateSince);
         }
      } else {
         rateFrom = var0;
         rateSince = var1;
         rate = 0.0F;
      }

      return rate <= 0.0F ? -1.0F : (1.0F - var0) / rate;
   }

   private static void drawReviveBar(FLPVPixelCanvas var0, int var1, int var2, float var3) {
      float var4 = 210.0F;
      float var5 = 52.0F;
      float var6 = Math.round((var1 - var4) / 2.0F);
      float var7 = var2 / 2.0F + 22.0F;
      BodyCardHud.frame(var0, var6, var7, var4, var5, BodyCardHud.ICON_LIFT, -11870106, 0.0F);
      float var8 = var6 + 24.0F + 9.0F;
      float var9 = Math.max(0.0F, Math.min(1.0F, var3));
      var0.text("ВАС ПОДНИМАЮТ", var8, var7 + 5.0F, 8.0F, 4.4F, -11870106);
      var0.text("НЕ ДВИГАЙТЕСЬ", var8, var7 + 13.0F, 12.0F, 6.8F, -3094857);
      BodyCardHud.pulse(var0, var6 + var4 - 84.0F, var7 + 6.0F, 44.0F, 18.0F, -11870106, 0.7 + var9 * 0.9);
      float var10 = secondsLeft(ClientDownedState.reviveProgress());
      var0.text(
         var10 < 0.0F ? "..." : String.format(Locale.ROOT, "%.1f", Math.min(99.0F, var10)).replace('.', ','),
         var6 + var4 - 40.0F,
         var7 + 5.0F,
         34.0F,
         12.0F,
         FLPVPixelCanvas.Align.RIGHT,
         7.6F,
         -3094857
      );
      var0.text("СЕК", var6 + var4 - 40.0F, var7 + 17.0F, 34.0F, 8.0F, FLPVPixelCanvas.Align.RIGHT, 4.4F, -7634833);
      float var11 = var6 + 5.0F;
      float var12 = var7 + 32.0F;
      float var13 = var4 - 10.0F;
      float var14 = 8.0F;
      FLPVMilUi.plate(var0, var11, var12, var13, var14, 1, FLPVMilUi.TONE_TRACK);
      byte var15 = 28;
      int var16 = (int)(var9 * var15);
      float var17 = (var13 - 3.0F) / var15;

      for (int var18 = 0; var18 <= var16 && var18 < var15; var18++) {
         float var19 = var18 < var16 ? 1.0F : 0.35F + 0.35F * (float)Math.sin(System.currentTimeMillis() % 500L / 500.0 * Math.PI * 2.0);
         var0.rect(
            var11 + 2.0F + var18 * var17,
            var12 + 2.0F,
            var17 - 1.0F,
            var14 - 4.0F,
            FLPVPixelCanvas.withAlpha(FLPVPixelCanvas.mix(-11870106, -2307672, (1.0F - (float)var18 / var15) * 0.6F), var19)
         );
      }

      var0.text("ПОМОЩЬ РЯДОМ, ДЕРЖИТЕСЬ", var6 + 6.0F, var7 + 41.0F, var4 - 60.0F, 8.0F, FLPVPixelCanvas.Align.LEFT, 4.4F, -7634833);
      var0.text(Math.min(100, Math.round(var9 * 100.0F)) + "%", var6 + var4 - 46.0F, var7 + 41.0F, 40.0F, 8.0F, FLPVPixelCanvas.Align.RIGHT, 4.8F, -11870106);
   }

   private static void drawAllies(FLPVPixelCanvas var0, Minecraft var1, int var2) {
      LocalPlayer var3 = var1.player;
      if (var3 != null && var1.level != null) {
         ArrayList var4 = new ArrayList();

         for (Player var6 : var1.level.players()) {
            if (var6 != var3 && var6.isAlive() && !var6.isSpectator() && FLPVClientData.relationOf(var6) == 1 && !ClientDownedState.isDowned(var6.getId())) {
               double var7 = var3.distanceTo(var6);
               if (var7 <= 120.0) {
                  var4.add(new FLPVReviveHudRenderer.Ally(var6, var7));
               }
            }
         }

         var4.sort(Comparator.comparingDouble(FLPVReviveHudRenderer.Ally::distance));
         int var19 = Math.max(1, Math.min(5, var4.size()));
         float var20 = 150.0F;
         float var21 = 15.0F;
         float var8 = 26.0F + var19 * var21 + 4.0F;
         float var9 = 8.0F;
         float var10 = var2 / 2.0F - var8 / 2.0F;
         FLPVMilUi.plate(var0, var9, var10, var20, var8, 2, FLPVMilUi.TONE_PANEL);
         var0.rect(var9 + 3.0F, var10 + 3.0F, 2.0F, var8 - 6.0F, -2307672);
         var0.text("БЛИЖАЙШИЕ СОЮЗНИКИ", var9 + 9.0F, var10 + 4.0F, var20 - 14.0F, 9.0F, FLPVPixelCanvas.Align.LEFT, 5.6F, -3094857);
         var0.text(
            var4.isEmpty() ? "ПОДАЙТЕ ГОЛОС ИЛИ ЖДИТЕ" : "КТО МОЖЕТ ПОДНЯТЬ",
            var9 + 9.0F,
            var10 + 13.0F,
            var20 - 14.0F,
            7.0F,
            FLPVPixelCanvas.Align.LEFT,
            4.0F,
            -7634833
         );
         var0.hLine(var9 + 8.0F, var10 + 22.0F, var20 - 14.0F, -14146272);
         float var11 = var10 + 25.0F;
         if (var4.isEmpty()) {
            var0.text("Рядом никого (до 120 м)", var9 + 9.0F, var11, var20 - 14.0F, var21, FLPVPixelCanvas.Align.LEFT, 4.8F, -37024);
         } else {
            int var12 = ClientDownedState.reviveProgress() > 0.0F ? nearestId(var4) : -1;

            for (int var13 = 0; var13 < var19; var13++) {
               FLPVReviveHudRenderer.Ally var14 = (FLPVReviveHudRenderer.Ally)var4.get(var13);
               int var15 = (int)Math.round(var14.distance());
               int var16 = var15 <= 15 ? -11870106 : (var15 <= 40 ? -998837 : -28416);
               boolean var17 = var14.player().getId() == var12 && var15 <= 6;
               FLPVMilUi.plate(var0, var9 + 6.0F, var11, var20 - 12.0F, var21 - 2.0F, 1, var17 ? FLPVMilUi.toneOf(-11870106) : FLPVMilUi.TONE_TRACK);
               arrow(var0, var9 + 10.0F, var11 + 2.5F, var3, var14.player(), var16);
               String var18 = var14.player().getGameProfile().getName();
               var0.text(var18, var9 + 21.0F, var11, var20 - 70.0F, var21 - 2.0F, FLPVPixelCanvas.Align.LEFT, 5.0F, -3094857);
               var0.text(
                  var17 ? "ПОДНИМАЕТ" : var15 + " М", var9 + var20 - 56.0F, var11, 46.0F, var21 - 2.0F, FLPVPixelCanvas.Align.RIGHT, 5.0F, var17 ? -1 : var16
               );
               var11 += var21;
            }
         }
      }
   }

   private static int nearestId(List<FLPVReviveHudRenderer.Ally> var0) {
      return var0.isEmpty() ? -1 : ((FLPVReviveHudRenderer.Ally)var0.get(0)).player().getId();
   }

   private static void arrow(FLPVPixelCanvas var0, float var1, float var2, LocalPlayer var3, Player var4, int var5) {
      double var6 = var4.getX() - var3.getX();
      double var8 = var4.getZ() - var3.getZ();
      double var10 = Math.toDegrees(Math.atan2(-var6, var8));
      float var12 = Minecraft.getInstance().gameRenderer.getMainCamera().getYRot();
      double var13 = Math.toRadians(((var10 - var12) % 360.0 + 540.0) % 360.0 - 180.0);
      float var15 = var1 + 4.0F;
      float var16 = var2 + 4.0F;
      float var17 = (float)Math.sin(var13);
      float var18 = (float)(-Math.cos(var13));

      for (int var19 = -3; var19 <= 3; var19++) {
         var0.rect(var15 + var17 * var19 - 0.6F, var16 + var18 * var19 - 0.6F, 1.3F, 1.3F, var5);
      }

      float var22 = -var18;
      float var20 = var17;

      for (int var21 = 1; var21 <= 2; var21++) {
         var0.rect(var15 + var17 * (3 - var21) + var22 * var21 - 0.6F, var16 + var18 * (3 - var21) + var20 * var21 - 0.6F, 1.3F, 1.3F, var5);
         var0.rect(var15 + var17 * (3 - var21) - var22 * var21 - 0.6F, var16 + var18 * (3 - var21) - var20 * var21 - 0.6F, 1.3F, 1.3F, var5);
      }
   }

   private record Ally(Player player, double distance) {
   }
}
