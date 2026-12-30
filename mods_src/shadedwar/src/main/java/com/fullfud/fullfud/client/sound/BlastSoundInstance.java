package com.fullfud.fullfud.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.lwjgl.openal.AL10;

@OnlyIn(Dist.CLIENT)
public final class BlastSoundInstance extends AbstractSoundInstance {
   private static final int AL_SOURCE_SPATIALIZE_SOFT = 4628;
   private static volatile Boolean spatializeSupported;
   public static final float LOUD_CEILING = 3.0F;
   private final float gainHF;
   private final boolean concussive;

   public BlastSoundInstance(SoundEvent sound, float volume, float pitch, double x, double y, double z, float gainHF) {
      this(sound, volume, pitch, x, y, z, gainHF, false);
   }

   public BlastSoundInstance(SoundEvent sound, float volume, float pitch, double x, double y, double z, float gainHF, boolean concussive) {
      super(sound, SoundSource.NEUTRAL, RandomSource.create());
      this.concussive = concussive;
      this.volume = volume;
      this.pitch = pitch;
      this.x = x;
      this.y = y;
      this.z = z;
      this.gainHF = gainHF;
      this.relative = false;
      this.looping = false;
      this.delay = 0;
      this.attenuation = Attenuation.NONE;
   }

   public boolean concussive() {
      return this.concussive;
   }

   public float loudVolume() {
      float category = Minecraft.getInstance().options.getSoundSourceVolume(this.getSource());
      return Math.max(0.0F, Math.min(3.0F, this.volume * category));
   }

   public void configureSource(int source) {
      if (source > 0) {
         try {
            if (this.volume > 1.0F) {
               AL10.alSourcef(source, 4110, 3.0F);
            }

            Boolean supported = spatializeSupported;
            if (supported == null) {
               supported = AL10.alIsExtensionPresent("AL_SOFT_source_spatialize");
               spatializeSupported = supported;
            }

            if (supported) {
               AL10.alSourcei(source, 4628, 1);
            }

            if (this.gainHF < 0.99F) {
               OpenALFilters.ensureInitialized();
               OpenALFilters.applyToSource(source, 1.0F, this.gainHF);
            }
         } catch (Throwable var3) {
         }
      }
   }
}
