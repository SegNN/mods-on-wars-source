package com.fullfud.fullfud.client.sound;

import com.fullfud.fullfud.core.FullfudRegistries;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import com.fullfud.fullfud.mixin.client.SoundEngineAccessor;
import com.fullfud.fullfud.mixin.client.SoundManagerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.ChannelAccess.ChannelHandle;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.client.event.ViewportEvent.ComputeFov;

@OnlyIn(Dist.CLIENT)
public final class ConcussionEffect {
   private static final int RING_ATTACK_TICKS = 5;
   private static final float DEAF_HOLD = 0.3F;
   private static final float DEAF_END = 0.85F;
   private static final float MUFFLE_HOLD = 0.35F;
   private static final float MUFFLE_END = 0.95F;
   public static final float MIN_STRENGTH = 0.04F;
   private static boolean active;
   private static float strength;
   private static float side;
   private static int age;
   private static int duration;
   private static volatile float worldGain = 1.0F;
   private static float worldHF = 1.0F;
   private static ConcussionRingSoundInstance leftRing;
   private static ConcussionRingSoundInstance rightRing;

   private ConcussionEffect() {
   }

   public static void trigger(Minecraft minecraft, float newStrength, float newSide) {
      if (!(newStrength < 0.04F)) {
         if (!active || !(newStrength < currentStrength())) {
            strength = Mth.clamp(newStrength, 0.0F, 1.0F);
            side = Mth.clamp(newSide, -1.0F, 1.0F);
            age = 0;
            duration = durationTicks(strength);
            active = true;
            applyWorld(minecraft);
            startRings(minecraft);
         }
      }
   }

   public static void tick(Minecraft minecraft) {
      if (active) {
         if (++age >= duration) {
            reset();
         } else {
            applyWorld(minecraft);
         }
      }
   }

   public static void reset() {
      active = false;
      strength = 0.0F;
      age = 0;
      leftRing = null;
      rightRing = null;
      if (worldGain < 1.0F || worldHF < 1.0F) {
         applyWorldMix(Minecraft.getInstance(), 1.0F, 1.0F);
      }
   }

   public static boolean isActive() {
      return active;
   }

   public static float worldGain() {
      return worldGain;
   }

   public static float ringVolume(float ear) {
      if (!active) {
         return 0.0F;
      } else {
         float facing = ear * side >= 0.0F ? 1.0F : 0.35F + 0.65F * (1.0F - Math.abs(side));
         float loudness = 0.25F + 0.75F * strength;
         float base = ((Double)FullfudClientConfig.CLIENT.blastAudioRingingVolume.get()).floatValue() * loudness * ringEnvelope(age, duration);
         return Mth.clamp(base * facing, 0.0F, 1.0F);
      }
   }

   public static float ringPitch(float ear) {
      float t = duration <= 0 ? 1.0F : (float)age / duration;
      return (ear < 0.0F ? 1.0F : 1.0015F) * (1.0F - 0.03F * t);
   }

   public static void onCameraAngles(ComputeCameraAngles event) {
      if (active && cameraEnabled()) {
         double time = age + event.getPartialTick();
         float envelope = currentStrength();
         float kick = kickEnvelope(strength, time);
         event.setPitch(event.getPitch() - (4.0F + 6.0F * strength) * kick);
         event.setRoll(event.getRoll() - 5.0F * side * kick + (float)(2.2 * envelope * Math.sin(time * 0.11)));
         event.setYaw(event.getYaw() + (float)(0.9 * envelope * Math.sin(time * 0.067 + 1.3)));
      }
   }

   public static void onComputeFov(ComputeFov event) {
      if (active && cameraEnabled() && event.usedConfiguredFov()) {
         event.setFOV(event.getFOV() * (1.0 + 0.07 * kickEnvelope(strength, age + event.getPartialTick())));
      }
   }

   private static boolean cameraEnabled() {
      return (Boolean)FullfudClientConfig.CLIENT.blastStunCamera.get();
   }

   public static float kickEnvelope(float strength, double ticks) {
      return !(ticks >= 0.0) ? 0.0F : (float)(Mth.clamp(strength, 0.0F, 1.0F) * Math.exp(-ticks / 3.5));
   }

   public static int durationTicks(float strength) {
      return Math.round(40.0F + 220.0F * Mth.clamp(strength, 0.0F, 1.0F));
   }

   public static float ringEnvelope(int age, int duration) {
      if (duration > 0 && age < duration) {
         float attack = Math.min(1.0F, age / 5.0F);
         return attack * (float)Math.pow(1.0 - (double)age / duration, 1.3);
      } else {
         return 0.0F;
      }
   }

   public static float duckAmount(float strength, int age, int duration) {
      if (duration > 0 && age < duration) {
         float depth = 0.2F + 0.72F * Mth.clamp(strength, 0.0F, 1.0F);
         return depth * recovery(age, duration, 0.3F, 0.85F);
      } else {
         return 0.0F;
      }
   }

   public static float muffleHF(float strength, int age, int duration) {
      if (duration > 0 && age < duration) {
         float depth = 0.15F + 0.82F * Mth.clamp(strength, 0.0F, 1.0F);
         return 1.0F - depth * recovery(age, duration, 0.35F, 0.95F);
      } else {
         return 1.0F;
      }
   }

   private static float recovery(int age, int duration, float hold, float end) {
      float t = (float)age / duration;
      if (t <= hold) {
         return 1.0F;
      } else {
         float back = Mth.clamp((t - hold) / (end - hold), 0.0F, 1.0F);
         return (float)Math.pow(1.0 - back, 1.2);
      }
   }

   public static float blurAmount(float partialTick) {
      return !active ? 0.0F : blur(strength, age + partialTick, duration);
   }

   public static float blur(float strength, double ticks, int duration) {
      if (duration > 0 && !(ticks >= duration)) {
         float felt = Mth.clamp((strength - 0.25F) / 0.75F, 0.0F, 1.0F);
         return felt * fade((float)(ticks / duration), 0.15F, 0.6F);
      } else {
         return 0.0F;
      }
   }

   public static float doubleVision(float partialTick) {
      if (!active) {
         return 0.0F;
      } else {
         double time = age + partialTick;
         return (float)(6.0 * blurAmount(partialTick) * Math.sin(time * 0.21));
      }
   }

   public static float tunnelAmount(float partialTick) {
      if (!active) {
         return 0.0F;
      } else {
         double ticks = age + partialTick;
         float base = tunnel(strength, ticks, duration);
         double beat = ticks % 22.0 / 22.0;
         float pulse = (float)(Math.exp(-Math.pow((beat - 0.08) / 0.04, 2.0)) + 0.6 * Math.exp(-Math.pow((beat - 0.26) / 0.04, 2.0)));
         return Mth.clamp(base * (1.0F + 0.18F * pulse * strength), 0.0F, 1.0F);
      }
   }

   public static float tunnel(float strength, double ticks, int duration) {
      if (duration > 0 && !(ticks >= duration)) {
         float attack = (float)Math.min(1.0, ticks / 3.0);
         return 0.85F * Mth.clamp(strength, 0.0F, 1.0F) * attack * fade((float)(ticks / duration), 0.25F, 0.75F);
      } else {
         return 0.0F;
      }
   }

   public static float whiteoutAmount(float partialTick) {
      return !active ? 0.0F : whiteout(strength, age + partialTick);
   }

   public static float whiteout(float strength, double ticks) {
      if (!(ticks >= 0.0)) {
         return 0.0F;
      } else {
         float s = Mth.clamp(strength, 0.0F, 1.0F);
         return (float)(0.6 * s * s * Math.exp(-ticks / 3.0));
      }
   }

   private static float fade(float t, float hold, float end) {
      if (t <= hold) {
         return 1.0F;
      } else {
         float x = Mth.clamp((t - hold) / (end - hold), 0.0F, 1.0F);
         return 1.0F - x * x * (3.0F - 2.0F * x);
      }
   }

   private static float currentStrength() {
      return active ? strength * (float)Math.pow(1.0 - (double)age / Math.max(1, duration), 1.3) : 0.0F;
   }

   private static void applyWorld(Minecraft minecraft) {
      float hf = FullfudClientConfig.CLIENT.blastStunMuffle.get() ? muffleHF(strength, age, duration) : 1.0F;
      applyWorldMix(minecraft, 1.0F - duckAmount(strength, age, duration), hf);
   }

   private static void applyWorldMix(Minecraft minecraft, float gain, float hf) {
      float newGain = Mth.clamp(gain, 0.0F, 1.0F);
      float newHF = Mth.clamp(hf, 0.0F, 1.0F);
      if (!(Math.abs(newGain - worldGain) < 0.002F) || !(Math.abs(newHF - worldHF) < 0.004F) || !(newGain < 1.0F) && !(newHF < 1.0F)) {
         worldGain = newGain;
         worldHF = newHF;
         OpenALFilters.setWorldHF(newHF);
         if (minecraft != null
            && minecraft.getSoundManager() instanceof SoundManagerAccessor manager
            && manager.fullfud$getSoundEngine() instanceof SoundEngineAccessor engine) {
            for (ChannelHandle handle : engine.fullfud$getInstanceToChannel().values()) {
               handle.execute(channel -> ((DuckableChannel)channel).fullfud$reapplyVolume());
            }
         }
      }
   }

   private static void startRings(Minecraft minecraft) {
      SoundEvent ring = (SoundEvent)FullfudRegistries.CONCUSSION_RING.get();
      if (ring != null) {
         if (leftRing == null || leftRing.isStopped()) {
            leftRing = new ConcussionRingSoundInstance(ring, -1.0F);
            minecraft.getSoundManager().play(leftRing);
         }

         if (rightRing == null || rightRing.isStopped()) {
            rightRing = new ConcussionRingSoundInstance(ring, 1.0F);
            minecraft.getSoundManager().play(rightRing);
         }
      }
   }
}
