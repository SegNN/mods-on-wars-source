package com.flpv.inbound.client.sound;

import com.flpv.inbound.sound.Propagation;

public final class Loudness {
   public static final double ENGINE_LUFS = -19.0;
   public static final double CEILING_LUFS = -13.5;
   static final double MOTOR_LUFS = -13.5;
   static final double ROCKET_LAUNCH_LUFS = -15.5;
   static final double REF = 34.0 + 40.0 * Math.log10(200.0);
   static final double CEILING_LEVEL = REF + 11.0;
   static final double TOP = Math.pow(10.0, 0.275);

   private Loudness() {
   }

   static double fileGain(double var0) {
      return Math.pow(10.0, (-19.0 - var0) / 20.0);
   }

   static double gain(double var0, double var2) {
      return gain(var0, var2, -13.5);
   }

   static double gain(double var0, double var2, double var4) {
      if (!(var2 > 0.0)) {
         return 0.0;
      } else {
         double var6 = Math.pow(10.0, (var4 - -19.0) / 20.0);
         return Math.min(var6, Math.pow(10.0, (var0 - REF) / 40.0)) * Propagation.smoothstep(0.0, 6.0, var2);
      }
   }

   static float volume(double var0, double var2) {
      return (float)Math.min(1.0, var0 * fileGain(var2));
   }

   static float motor(double var0) {
      return volume(var0, -13.5);
   }
}
