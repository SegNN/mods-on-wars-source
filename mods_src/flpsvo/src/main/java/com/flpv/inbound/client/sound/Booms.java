package com.flpv.inbound.client.sound;

import com.flpv.inbound.client.flight.FlightTrack;
import com.flpv.inbound.nuclear.model.BlastModel;
import com.flpv.inbound.registry.ModSounds;
import com.flpv.inbound.sound.Noise;
import com.flpv.inbound.sound.Propagation;
import com.flpv.inbound.sound.SonicBoom;
import com.flpv.inbound.strike.Hearing;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;

final class Booms {
   static final double CRACK = 0.004;
   static final double BOOM = 0.032;
   static final double FULL_PA = 1000.0 * BlastModel.kpa(1.0);

   private Booms() {
   }

   static void reached(FlightTrack var0, double var1, Vec3 var3, Propagation.Weather var4) {
      Booms.Crack var5 = crack(var0, var1, var3, var4);
      if (var5 != null && !(var5.volume < 0.005F)) {
         ClientSounds.atEar((SoundEvent)(var5.longWave ? ModSounds.SONIC_BOOM : ModSounds.SONIC_CRACK).get(), var5.at, var5.volume, var5.pitch);
      }
   }

   static Booms.Crack crack(FlightTrack var0, double var1, Vec3 var3, Propagation.Weather var4) {
      if (!(var1 < var0.start() + 2.0) && !(var1 > var0.lastTick()) && var0.covers(var1)) {
         Noise.Body var5 = var0.weapon == null ? InterceptorSound.BODY : EngineSound.noise(var0).body();
         Vec3 var6 = var0.velocity(var1);
         double var7 = var6.length() / 17.15;
         if (var5 != null && !(var7 <= 1.0)) {
            double[] var9 = new double[3];
            var0.at(var1, var9);
            Vec3 var10 = new Vec3(var9[0], var9[1], var9[2]);
            Vec3 var11 = var3.subtract(var10);
            double var12 = var11.length();
            double var14 = var12 < 1.0E-6 ? 1.0 : var11.dot(var6) / (var12 * var6.length());
            SonicBoom.Wave var16 = SonicBoom.at(var7, var12 * Math.sqrt(Math.max(0.0, 1.0 - var14 * var14)), var5);
            Outdoor.Path var17 = new Outdoor.Path(var12, 0.0, Hearing.height(var10, var3), 1.7, 1.0, 1.0, var4.shadow(), var4.rain(), var4.thunder());
            boolean var18 = var16.seconds() >= Math.sqrt(1.28E-4);
            float var19 = (float)Math.max(0.5, Math.min(2.0, (var18 ? 0.032 : 0.004) / var16.seconds()));
            return new Booms.Crack(var10, var16, Outdoor.pressureVolume(var16.pressure(), FULL_PA, var17), var18, var19);
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   record Crack(Vec3 at, SonicBoom.Wave wave, float volume, boolean longWave, float pitch) {
   }
}
