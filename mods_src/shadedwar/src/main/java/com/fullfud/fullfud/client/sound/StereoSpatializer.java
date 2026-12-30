package com.fullfud.fullfud.client.sound;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.lwjgl.openal.AL10;

@OnlyIn(Dist.CLIENT)
public final class StereoSpatializer {
   private static final int AL_SOURCE_SPATIALIZE_SOFT = 4628;
   private static final String NAMESPACE = "fullfud";
   private static volatile Boolean supported;

   private StereoSpatializer() {
   }

   public static boolean wants(SoundInstance sound) {
      return sound != null && "fullfud".equals(sound.getLocation().getNamespace()) && !sound.isRelative() && sound.getAttenuation() != Attenuation.NONE;
   }

   public static void spatialize(int source) {
      if (source > 0) {
         try {
            Boolean has = supported;
            if (has == null) {
               has = AL10.alIsExtensionPresent("AL_SOFT_source_spatialize");
               supported = has;
            }

            if (has) {
               AL10.alSourcei(source, 4628, 1);
            }
         } catch (Throwable var2) {
         }
      }
   }
}
