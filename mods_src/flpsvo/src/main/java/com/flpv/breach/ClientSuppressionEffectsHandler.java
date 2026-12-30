package com.flpv.breach;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class ClientSuppressionEffectsHandler {
   private static long limiterSecond = -1L;
   private static int effectsThisSecond;
   private static float blurIntensity;
   private static float stressIntensity;
   private static float directionX;
   private static float directionY;
   private static int ringingTicks;
   private static int ringingDuration;

   private ClientSuppressionEffectsHandler() {
   }

   public static void triggerExplosion(Vec3 var0) {
      Minecraft var1 = Minecraft.getInstance();
      LocalPlayer var2 = var1.player;
      ClientLevel var3 = var1.level;
      if (var2 != null && var3 != null && reserveEffect()) {
         double var4 = var2.getEyePosition().distanceTo(var0);
         double var6 = Math.max(6.0, (double)((Integer)BallisticBlockConfig.CAMERA_SHAKE_MAX_DISTANCE.get()).intValue());
         float var8 = (float)(1.0 - Mth.clamp(var4 / var6, 0.0, 1.0));
         if (!(var8 <= 0.02F)) {
            addVisualPressure(var2, var0, Mth.clamp(var8 * 1.35F, 0.0F, 1.0F));
            startRinging((int)(((Integer)BallisticBlockConfig.EAR_RINGING_DURATION_TICKS.get()).intValue() * (1.0F + var8)), 0.28F + var8 * 0.3F);
         }
      }
   }

   public static void triggerSustainedFire(Vec3 var0, boolean var1, boolean var2) {
      Minecraft var3 = Minecraft.getInstance();
      LocalPlayer var4 = var3.player;
      ClientLevel var5 = var3.level;
      if (var4 != null && var5 != null && !var2 && reserveEffect()) {
         double var6 = (Double)BallisticBlockConfig.SUPPRESSION_EFFECT_RADIUS.get() + 6.0;
         double var8 = var4.getEyePosition().distanceTo(var0);
         if (!(var8 > var6) && isIndoor(var5, var4)) {
            float var10 = (float)(1.0 - Mth.clamp(var8 / var6, 0.0, 1.0));
            addVisualPressure(var4, var0, var10 * (var1 ? 0.42F : 0.26F));
            if (var10 > 0.55F) {
               startRinging((Integer)BallisticBlockConfig.EAR_RINGING_DURATION_TICKS.get() / 2, 0.12F + var10 * 0.12F);
            }
         }
      }
   }

   public static void tick() {
      blurIntensity *= 0.84F;
      stressIntensity *= 0.88F;
      directionX *= 0.86F;
      directionY *= 0.86F;
      if (ringingTicks > 0) {
         ringingTicks--;
      }
   }

   public static void render(GuiGraphics var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (!var1.options.hideGui && var1.player != null) {
         int var2 = var0.guiWidth();
         int var3 = var0.guiHeight();
         if ((Boolean)BallisticBlockConfig.ENABLE_STRESS_EFFECTS.get() && stressIntensity > 0.01F) {
            int var4 = (int)(Mth.clamp(stressIntensity, 0.0F, 0.45F) * 32.0F);
            var0.fill(0, 0, var2, var3, argb(var4, 112, 118, 124));
         }

         if ((Boolean)BallisticBlockConfig.ENABLE_SUPPRESSION_BLUR.get() && blurIntensity > 0.01F) {
            float var11 = (float)(blurIntensity * (Double)BallisticBlockConfig.SUPPRESSION_BLUR_STRENGTH.get());
            int var5 = (int)(Mth.clamp(var11, 0.0F, 0.28F) * 255.0F);
            int var6 = (int)(var5 * 0.62F);
            int var7 = Math.max(12, Math.min(var2, var3) / 11);
            int var8 = Math.max(var7, Math.min(var2, var3) / 6);
            int var9 = argb(var5, 95, 103, 110);
            int var10 = argb(var6, 95, 103, 110);
            var0.fill(0, 0, var2, var7, var10);
            var0.fill(0, var3 - var7, var2, var3, var10);
            var0.fill(0, 0, var7, var3, var10);
            var0.fill(var2 - var7, 0, var2, var3, var10);
            if (directionX < -0.12F) {
               var0.fill(0, 0, var8, var3, var9);
            } else if (directionX > 0.12F) {
               var0.fill(var2 - var8, 0, var2, var3, var9);
            }

            if (directionY < -0.18F) {
               var0.fill(0, 0, var2, var8, var9);
            } else if (directionY > 0.18F) {
               var0.fill(0, var3 - var8, var2, var3, var9);
            }
         }
      }
   }

   public static void clear() {
      blurIntensity = 0.0F;
      stressIntensity = 0.0F;
      directionX = 0.0F;
      directionY = 0.0F;
      ringingTicks = 0;
      ringingDuration = 0;
      limiterSecond = -1L;
      effectsThisSecond = 0;
   }

   private static void addVisualPressure(Player var0, Vec3 var1, float var2) {
      if (!(var2 <= 0.0F)) {
         if ((Boolean)BallisticBlockConfig.ENABLE_SUPPRESSION_BLUR.get()) {
            blurIntensity = Math.max(blurIntensity, Math.min(1.0F, var2));
         }

         if ((Boolean)BallisticBlockConfig.ENABLE_STRESS_EFFECTS.get()) {
            stressIntensity = Math.max(stressIntensity, Math.min(0.55F, var2 * 0.55F));
         }

         Vec3 var3 = var1.subtract(var0.getEyePosition()).normalize();
         Vec3 var4 = var0.getLookAngle().normalize();
         Vec3 var5 = var4.cross(new Vec3(0.0, 1.0, 0.0));
         if (var5.lengthSqr() > 0.001) {
            var5 = var5.normalize();
            directionX = (float)Mth.clamp(var3.dot(var5), -1.0, 1.0);
            Vec3 var6 = var5.cross(var4).normalize();
            directionY = (float)Mth.clamp(var3.dot(var6), -1.0, 1.0);
         }
      }
   }

   private static void startRinging(int var0, float var1) {
      if ((Boolean)BallisticBlockConfig.ENABLE_SUPPRESSION_RINGING.get() && var0 > 0) {
         Minecraft var2 = Minecraft.getInstance();
         LocalPlayer var3 = var2.player;
         ClientLevel var4 = var2.level;
         if (var3 != null && var4 != null) {
            int var5 = Math.min(160, Math.max(var0, ringingTicks));
            if (var5 > ringingTicks || !(ringingTicks > ringingDuration * 0.5F)) {
               ringingTicks = var5;
               ringingDuration = var5;
            }
         }
      }
   }

   private static boolean reserveEffect() {
      int var0 = (Integer)BallisticBlockConfig.MAX_SUPPRESSION_EFFECTS_PER_SECOND.get();
      if (var0 <= 0) {
         return false;
      } else {
         long var1 = System.currentTimeMillis() / 1000L;
         if (var1 != limiterSecond) {
            limiterSecond = var1;
            effectsThisSecond = 0;
         }

         if (effectsThisSecond >= var0) {
            return false;
         } else {
            effectsThisSecond++;
            return true;
         }
      }
   }

   private static boolean isIndoor(ClientLevel var0, Player var1) {
      BlockPos var2 = var1.blockPosition();
      return !var0.canSeeSky(var2) && var0.getMaxLocalRawBrightness(var2) < 12;
   }

   private static int argb(int var0, int var1, int var2, int var3) {
      return Mth.clamp(var0, 0, 255) << 24 | var1 << 16 | var2 << 8 | var3;
   }
}
