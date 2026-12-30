package com.flpv.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

public final class FLPVHitMarkerRenderer {
   private static final long DURATION_MS = 280L;
   private static long hitStartTime = 0L;
   private static int hitType = 0;
   private static float lastDamage = 0.0F;
   private static int lastBodyPart = 1;

   private FLPVHitMarkerRenderer() {
   }

   public static void onHitReceived(int var0, float var1, int var2) {
      hitStartTime = System.currentTimeMillis();
      hitType = var0;
      lastDamage = var1;
      lastBodyPart = var2;
      Minecraft var3 = Minecraft.getInstance();
      if (var3.player != null) {
         switch (var0) {
            case 1:
               var3.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_ATTACK_CRIT, 1.7F, 0.6F));
               break;
            case 2:
               var3.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ARMOR_EQUIP_GENERIC, 1.6F, 0.4F));
               break;
            case 3:
               var3.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_ATTACK_STRONG, 1.4F, 0.6F));
               break;
            default:
               var3.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ARROW_HIT_PLAYER, 1.3F, 0.35F));
         }
      }
   }

   public static void render(Minecraft var0, GuiGraphics var1, int var2, int var3, float var4) {
      if (hitStartTime > 0L) {
         long var5 = System.currentTimeMillis() - hitStartTime;
         if (var5 < 280L) {
            float var7 = (float)var5 / 280.0F;
            float var8 = 1.0F - (float)Math.pow(var7, 1.4);
            if (!(var8 <= 0.01F)) {
               int var9 = var2 / 2;
               int var10 = var3 / 2;
               short var11;
               short var12;
               short var13;
               switch (hitType) {
                  case 1:
                     var11 = 255;
                     var12 = 50;
                     var13 = 50;
                     break;
                  case 2:
                     var11 = 90;
                     var12 = 210;
                     var13 = 255;
                     break;
                  case 3:
                     var11 = 255;
                     var12 = 20;
                     var13 = 20;
                     break;
                  default:
                     var11 = 255;
                     var12 = 255;
                     var13 = 255;
               }

               int var14 = (int)(var8 * 240.0F);
               int var15 = var14 << 24 | var11 << 16 | var12 << 8 | var13;
               float var16 = 3.5F + var7 * 3.0F;
               float var17 = hitType == 3 ? 5.5F : 4.0F;
               PoseStack var18 = var1.pose();
               var18.pushPose();
               var18.translate(var9, var10, 0.0F);
               RenderSystem.enableBlend();
               RenderSystem.defaultBlendFunc();

               for (byte var19 = 45; var19 < 360; var19 += 90) {
                  var18.pushPose();
                  var18.mulPose(Axis.ZP.rotationDegrees(var19));
                  var1.fill(0, (int)var16, 1, (int)(var16 + var17), var15);
                  if (hitType == 3) {
                     var1.fill(0, (int)(var16 + var17 + 1.5F), 1, (int)(var16 + var17 + 3.5F), var15);
                  }

                  var18.popPose();
               }

               if (hitType == 1 && var7 < 0.5F) {
                  float var22 = (1.0F - var7 / 0.5F) * var8;
                  int var20 = (int)(var22 * 220.0F);
                  int var21 = var20 << 24 | var11 << 16 | var12 << 8 | var13;
                  var1.fill(0, 0, 1, 1, var21);
               }

               var18.popPose();
            }
         }
      }
   }
}
