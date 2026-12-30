package com.flpv.medical;

import com.flpv.client.gui.reforger.ReforgerInventoryScreen;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;

public final class FLPVMedicalDebuffs {
   private FLPVMedicalDebuffs() {
   }

   public static float getLegMovementMultiplier(Player var0) {
      if (var0 != null && !var0.isCreative() && !var0.isSpectator()) {
         ReforgerInventoryScreen.PartHealthInfo var1 = ReforgerInventoryScreen.getPartHealthInfo(var0, ReforgerInventoryScreen.BodyPartTarget.RIGHT_LEG);
         ReforgerInventoryScreen.PartHealthInfo var2 = ReforgerInventoryScreen.getPartHealthInfo(var0, ReforgerInventoryScreen.BodyPartTarget.LEFT_LEG);
         ReforgerInventoryScreen.PartHealthInfo var3 = ReforgerInventoryScreen.getPartHealthInfo(var0, ReforgerInventoryScreen.BodyPartTarget.RIGHT_FOOT);
         ReforgerInventoryScreen.PartHealthInfo var4 = ReforgerInventoryScreen.getPartHealthInfo(var0, ReforgerInventoryScreen.BodyPartTarget.LEFT_FOOT);
         float var5 = (var1.maxHealth - var1.currentHealth) / var1.maxHealth;
         float var6 = (var2.maxHealth - var2.currentHealth) / var2.maxHealth;
         float var7 = (var3.maxHealth - var3.currentHealth) / var3.maxHealth;
         float var8 = (var4.maxHealth - var4.currentHealth) / var4.maxHealth;
         float var9 = var5 * 0.4F + var6 * 0.4F + var7 * 0.1F + var8 * 0.1F;
         return var9 <= 0.05F ? 1.0F : Math.max(0.84F, 1.0F - var9 * 0.16F);
      } else {
         return 1.0F;
      }
   }

   public static double getStaminaDrainMultiplier(Player var0) {
      if (var0 != null && !var0.isCreative() && !var0.isSpectator()) {
         ReforgerInventoryScreen.PartHealthInfo var1 = ReforgerInventoryScreen.getPartHealthInfo(var0, ReforgerInventoryScreen.BodyPartTarget.BODY);
         if (!var1.isDamaged && !var1.isHealing) {
            return 1.0;
         } else {
            float var2 = (var1.maxHealth - var1.currentHealth) / var1.maxHealth;
            return var2 <= 0.05F ? 1.0 : 1.0 + var2 * 0.25;
         }
      } else {
         return 1.0;
      }
   }

   public static boolean isBodyDamaged(Player var0) {
      if (var0 == null) {
         return false;
      } else {
         ReforgerInventoryScreen.PartHealthInfo var1 = ReforgerInventoryScreen.getPartHealthInfo(var0, ReforgerInventoryScreen.BodyPartTarget.BODY);
         return var1.isDamaged && var1.maxHealth - var1.currentHealth > 0.5F;
      }
   }

   public static void applyCameraDebuffs(ComputeCameraAngles var0, Player var1) {
      if (var1 != null && !var1.isCreative() && !var1.isSpectator()) {
         long var2 = System.currentTimeMillis();
         ReforgerInventoryScreen.PartHealthInfo var4 = ReforgerInventoryScreen.getPartHealthInfo(var1, ReforgerInventoryScreen.BodyPartTarget.HEAD);
         if (var4.isDamaged || var4.isHealing) {
            float var5 = (var4.maxHealth - var4.currentHealth) / var4.maxHealth;
            if (var5 > 0.05F) {
               float var6 = (float)Math.sin(var2 * 0.0018) * 0.24F * var5;
               var0.setRoll(var0.getRoll() + var6);
            }
         }

         ReforgerInventoryScreen.PartHealthInfo var13 = ReforgerInventoryScreen.getPartHealthInfo(var1, ReforgerInventoryScreen.BodyPartTarget.RIGHT_ARM);
         ReforgerInventoryScreen.PartHealthInfo var14 = ReforgerInventoryScreen.getPartHealthInfo(var1, ReforgerInventoryScreen.BodyPartTarget.LEFT_ARM);
         float var7 = (var13.maxHealth - var13.currentHealth) / var13.maxHealth;
         float var8 = (var14.maxHealth - var14.currentHealth) / var14.maxHealth;
         float var9 = var7 * 0.55F + var8 * 0.45F;
         if (var9 > 0.05F) {
            float var10 = var1.isCrouching() ? 0.45F : 1.0F;
            float var11 = (float)Math.sin(var2 * 0.0032) * 0.14F * var9 * var10;
            float var12 = (float)Math.cos(var2 * 0.0041) * 0.1F * var9 * var10;
            var0.setYaw(var0.getYaw() + var11);
            var0.setPitch(var0.getPitch() + var12);
         }
      }
   }

   public static void renderHeadInjuryVignette(GuiGraphics var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && !var1.player.isCreative() && !var1.player.isSpectator()) {
         if (var1.screen == null || !var1.screen.isPauseScreen()) {
            ReforgerInventoryScreen.PartHealthInfo var2 = ReforgerInventoryScreen.getPartHealthInfo(var1.player, ReforgerInventoryScreen.BodyPartTarget.HEAD);
            if (var2.isDamaged) {
               float var3 = var2.currentHealth / var2.maxHealth;
               if (!(var3 >= 0.45F)) {
                  float var4 = (0.45F - var3) / 0.45F;
                  long var5 = System.currentTimeMillis();
                  float var7 = 0.6F + 0.4F * (float)Math.sin((float)(var5 % 2000L) / 2000.0F * Math.PI * 2.0);
                  float var8 = Math.min(0.12F, var4 * 0.12F * var7);
                  if (!(var8 <= 0.01F)) {
                     int var9 = var1.getWindow().getGuiScaledWidth();
                     int var10 = var1.getWindow().getGuiScaledHeight();
                     int var11 = (int)(var8 * 255.0F) << 24 | 3802373;
                     RenderSystem.enableBlend();
                     RenderSystem.defaultBlendFunc();
                     var0.fill(0, 0, var9, var10, var11);
                  }
               }
            }
         }
      }
   }
}
