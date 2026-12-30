package com.flpv.client;

import com.flpv.FLPVSoundEvents;
import com.flpv.client.hud.FLPVHudPrefs;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;

public final class FLPVConcussionFX {
   private static float strength;
   private static float shakeAmplitude;
   private static int totalTicks;
   private static int ticksLeft;
   private static float darkeningAlpha;
   private static final boolean NO_DARKENING = true;
   private static FLPVConcussionFX.RingSound ringSound;
   private static float blastShakeAmp;
   private static int blastShakeTicks;
   private static int maxBlastShakeTicks;

   private FLPVConcussionFX() {
   }

   public static String debugState() {
      return "ticks " + ticksLeft + " dark " + String.format(Locale.ROOT, "%.2f", darkeningAlpha) + " ring " + (ringSound != null);
   }

   public static void applyExplosionImpact(float var0) {
      if (!(var0 > 400.0F)) {
         float var1;
         float var2;
         float var3;
         int var4;
         if (var0 <= 20.0F) {
            var1 = 1.0F;
            var2 = 1.0F;
            var3 = 0.9F;
            var4 = 200;
         } else if (var0 <= 50.0F) {
            float var5 = (var0 - 20.0F) / 30.0F;
            var1 = Mth.lerp(var5, 0.85F, 0.6F);
            var2 = Mth.lerp(var5, 0.85F, 0.5F);
            var3 = Mth.lerp(var5, 0.75F, 0.35F);
            var4 = (int)Mth.lerp(var5, 180.0F, 120.0F);
         } else if (var0 <= 100.0F) {
            float var6 = (var0 - 50.0F) / 50.0F;
            var1 = Mth.lerp(var6, 0.55F, 0.25F);
            var2 = Mth.lerp(var6, 0.45F, 0.2F);
            var3 = Mth.lerp(var6, 0.35F, 0.1F);
            var4 = (int)Mth.lerp(var6, 120.0F, 60.0F);
         } else if (var0 <= 200.0F) {
            float var7 = (var0 - 100.0F) / 100.0F;
            var1 = Mth.lerp(var7, 0.25F, 0.08F);
            var2 = Mth.lerp(var7, 0.2F, 0.05F);
            var3 = Mth.lerp(var7, 0.1F, 0.0F);
            var4 = (int)Mth.lerp(var7, 60.0F, 25.0F);
         } else {
            float var8 = (var0 - 200.0F) / 200.0F;
            var1 = Mth.lerp(var8, 0.08F, 0.02F);
            var2 = Mth.lerp(var8, 0.05F, 0.01F);
            var3 = 0.0F;
            var4 = (int)Mth.lerp(var8, 25.0F, 10.0F);
         }

         if (var1 > strength) {
            strength = var1;
         }

         if (var2 > shakeAmplitude) {
            shakeAmplitude = var2;
         }

         if (var3 > darkeningAlpha) {
            darkeningAlpha = var3;
         }

         if (var4 > ticksLeft) {
            ticksLeft = var4;
            totalTicks = var4;
            if (var1 >= 0.2F) {
               int var9 = Math.min(200, var4);
               startRing(var1, var9);
            }

            ticksLeft = Math.min(ticksLeft, 200);
            totalTicks = Math.min(totalTicks, 200);
         }
      }
   }

   public static void apply(float var0) {
      float var1 = Mth.clamp(var0, 0.15F, 1.0F);
      if (var1 > strength) {
         strength = var1;
      }

      shakeAmplitude = Math.max(shakeAmplitude, var1);
      darkeningAlpha = Math.max(darkeningAlpha, var1 * 0.85F);
      int var2 = (int)(var1 * 200.0F);
      if (var2 > ticksLeft) {
         ticksLeft = var2;
         totalTicks = var2;
         int var3 = Math.min(200, var2);
         startRing(var1, var3);
      }
   }

   public static void triggerBlastShake(float var0) {
      if (!(var0 > 350.0F)) {
         float var1 = (float)Math.max(0.0, 1.0 - var0 / 350.0F);
         float var2 = (float)Math.pow(var1, 1.25) * 1.0F;
         int var3 = (int)(18.0F + var1 * 14.0F);
         if (var2 > blastShakeAmp || blastShakeTicks <= 3) {
            blastShakeAmp = var2;
            blastShakeTicks = var3;
            maxBlastShakeTicks = var3;
         }
      }
   }

   public static void clientTick() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player != null && var0.player.isAlive() && var0.level != null) {
         if (blastShakeTicks > 0) {
            blastShakeTicks--;
            if (blastShakeTicks <= 0) {
               blastShakeAmp = 0.0F;
            }
         }

         if (ticksLeft > 0) {
            ticksLeft--;
            float var1 = totalTicks > 0 ? (float)ticksLeft / totalTicks : 0.0F;
            darkeningAlpha = Math.max(0.0F, darkeningAlpha - 0.95F / Math.max(1, totalTicks));
            strength *= var1;
            shakeAmplitude *= 0.94F + var1 * 0.05F;
            if (ticksLeft <= 0) {
               strength = 0.0F;
               shakeAmplitude = 0.0F;
               darkeningAlpha = 0.0F;
               fadeOutRing();
            }
         }
      } else {
         if (ticksLeft > 0) {
            ticksLeft = 0;
            strength = 0.0F;
            shakeAmplitude = 0.0F;
            darkeningAlpha = 0.0F;
            fadeOutRing();
         }

         blastShakeTicks = 0;
         blastShakeAmp = 0.0F;
      }
   }

   private static void startRing(float var0, int var1) {
      stopRing();
      if (FLPVHudPrefs.stunRing()) {
         ringSound = new FLPVConcussionFX.RingSound(var0, var1);
         Minecraft.getInstance().getSoundManager().play(ringSound);
      }
   }

   private static void stopRing() {
      if (ringSound != null) {
         Minecraft.getInstance().getSoundManager().stop(ringSound);
         ringSound = null;
      }
   }

   private static void fadeOutRing() {
      if (ringSound != null) {
         ringSound.startFade();
         ringSound = null;
      }
   }

   public static void applyCameraAngles(ComputeCameraAngles var0) {
      float var1 = 0.0F;
      float var2 = 0.0F;
      float var3 = 0.0F;
      if (blastShakeTicks > 0 && blastShakeAmp > 0.001F) {
         float var4 = maxBlastShakeTicks > 0 ? (float)blastShakeTicks / maxBlastShakeTicks : 0.0F;
         float var5 = (float)Math.pow(var4, 1.5);
         float var6 = blastShakeAmp * var5;
         long var7 = System.currentTimeMillis();
         double var9 = var7 * 0.025;
         var2 += (float)(Math.sin(var9 * 1.7) * 2.8 * var6);
         var1 += (float)(Math.cos(var9 * 2.1) * 2.2 * var6);
         var3 += (float)(Math.sin(var9 * 1.3) * 1.4 * var6);
      }

      if (ticksLeft > 0 && shakeAmplitude > 0.001F) {
         float var11 = totalTicks > 0 ? (float)ticksLeft / totalTicks : 0.0F;
         float var12 = shakeAmplitude * (var11 * 0.7F + 0.3F);
         RandomSource var13 = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.random : RandomSource.create();
         var2 += (var13.nextFloat() - 0.5F) * 0.75F * var12;
         var3 += (var13.nextFloat() - 0.5F) * 0.55F * var12;
         var1 += (var13.nextFloat() - 0.5F) * 0.65F * var12;
      }

      if (var2 != 0.0F || var1 != 0.0F || var3 != 0.0F) {
         var0.setRoll(var0.getRoll() + var2);
         var0.setYaw(var0.getYaw() + var3);
         var0.setPitch(var0.getPitch() + var1);
      }
   }

   public static void renderVignette(GuiGraphics var0) {
      if (!(darkeningAlpha <= 0.005F)) {
      }
   }

   private static final class RingSound extends AbstractTickableSoundInstance {
      private boolean fading;
      private int ringTicksLeft;
      private final int ringTotal;
      private final float base;

      private RingSound(float var1, int var2) {
         super((SoundEvent)FLPVSoundEvents.AIRSTRIKE_RING.get(), SoundSource.MASTER, RandomSource.create());
         this.looping = true;
         this.attenuation = Attenuation.NONE;
         this.relative = true;
         this.base = 0.3F + var1 * 0.6F;
         this.volume = this.base;
         this.ringTicksLeft = Math.min(180, var2);
         this.ringTotal = Math.max(1, this.ringTicksLeft);
      }

      void startFade() {
         this.fading = true;
      }

      public void tick() {
         if (this.fading) {
            this.volume -= 0.05F;
            if (this.volume <= 0.02F) {
               this.stop();
            }
         } else {
            if (this.ringTicksLeft > 0) {
               this.ringTicksLeft--;
               float var1 = (float)this.ringTicksLeft / this.ringTotal;
               this.volume = this.base * var1 * (0.4F + 0.6F * var1);
            }

            if (this.ringTicksLeft <= 0 || FLPVConcussionFX.ticksLeft <= 0) {
               this.startFade();
            }
         }
      }
   }
}
