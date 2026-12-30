package com.flpv.client.ui;

import com.flpv.FLPVSoundEvents;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public final class UiSounds {
   private static UiSounds.Ambient ambient;
   private static int holders;
   private static long ticked;

   private UiSounds() {
   }

   public static void hover() {
      play((SoundEvent)FLPVSoundEvents.UI_HOVER.get(), 1.0F, 0.55F);
   }

   public static void click() {
      play((SoundEvent)FLPVSoundEvents.UI_CLICK.get(), 1.0F, 0.8F);
   }

   public static void confirm() {
      play((SoundEvent)FLPVSoundEvents.UI_CONFIRM.get(), 1.0F, 0.8F);
   }

   public static void step() {
      play((SoundEvent)FLPVSoundEvents.UI_STEP.get(), 1.0F, 0.7F);
   }

   public static void notch(float var0) {
      long var1 = Util.getMillis();
      if (var1 - ticked >= 70L) {
         ticked = var1;
         play((SoundEvent)FLPVSoundEvents.UI_HOVER.get(), 0.9F + 0.25F * var0, 0.16F);
      }
   }

   private static void play(SoundEvent var0, float var1, float var2) {
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(var0, var1, var2));
   }

   public static void holdAmbient() {
      holders++;
      Minecraft var0 = Minecraft.getInstance();
      if (ambient == null || ambient.isStopped() || !var0.getSoundManager().isActive(ambient)) {
         ambient = new UiSounds.Ambient();
         var0.getSoundManager().play(ambient);
      }
   }

   public static void releaseAmbient() {
      holders = Math.max(0, holders - 1);
   }

   private static final class Ambient extends AbstractTickableSoundInstance {
      private float level;

      Ambient() {
         super((SoundEvent)FLPVSoundEvents.UI_AMBIENT.get(), SoundSource.MASTER, SoundInstance.createUnseededRandom());
         this.looping = true;
         this.delay = 0;
         this.relative = true;
         this.attenuation = Attenuation.NONE;
         this.volume = 0.001F;
      }

      public void tick() {
         this.level = this.level + (UiSounds.holders > 0 ? 0.03F : -0.04F);
         if (this.level <= 0.0F && UiSounds.holders == 0) {
            this.stop();
         } else {
            this.level = Math.min(1.0F, Math.max(0.0F, this.level));
            this.volume = Math.max(0.001F, this.level * 0.45F);
         }
      }
   }
}
