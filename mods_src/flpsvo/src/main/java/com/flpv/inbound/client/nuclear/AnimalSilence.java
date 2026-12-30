package com.flpv.inbound.client.nuclear;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.sound.PlaySoundEvent;

public final class AnimalSilence {
   static final double FULL = 4800.0;
   static final double BACK = 9600.0;
   private static final RandomSource RANDOM = RandomSource.create();

   private AnimalSilence() {
   }

   public static void onPlay(PlaySoundEvent var0) {
      SoundInstance var1 = var0.getSound();
      if (var1 != null && (var1.getSource() == SoundSource.NEUTRAL || var1.getSource() == SoundSource.AMBIENT)) {
         String var2 = var1.getLocation().getPath();
         if (var2.startsWith("entity.") && var2.endsWith(".ambient")) {
            double var3 = silence(var1.getX(), var1.getZ());
            if (var3 >= 1.0 || var3 > 0.0 && RANDOM.nextDouble() < var3) {
               var0.setSound((SoundInstance)null);
            }
         }
      }
   }

   static double silence(double var0, double var2) {
      double var4 = 0.0;

      for (ClientNuclear.Active var7 : ClientNuclear.detonations()) {
         Vec3 var8 = var7.d.burst();
         double var9 = var7.d.radiusMax();
         if (!((var0 - var8.x) * (var0 - var8.x) + (var2 - var8.z) * (var2 - var8.z) > var9 * var9)) {
            var4 = Math.max(var4, share(var7.ticks(0.0F)));
         }
      }

      return var4;
   }

   static double share(double var0) {
      if (!(var0 < 0.0) && !(var0 > 9600.0)) {
         return var0 < 4800.0 ? 1.0 : 1.0 - (var0 - 4800.0) / 4800.0;
      } else {
         return 0.0;
      }
   }
}
