package com.fullfud.fullfud.client.sound;

public final class FpvRotorAcoustics {
   public static final float[] BAND_RPM = new float[]{3500.0F, 6500.0F, 10000.0F, 14500.0F, 20000.0F};
   public static final float[] P1_SUN_BAND_RPM = new float[]{7000.0F, 12500.0F, 19000.0F, 27500.0F, 38000.0F};
   private static final float AIRFLOW_ONSET_MS = 15.0F;
   private static final float AIRFLOW_FULL_MS = 100.0F;
   private static final double REFERENCE_DISTANCE = 8.0;
   private static final double DISTANCE_EXPONENT = 0.85;
   private static final double LEVEL_EXPONENT = 1.3;
   private static final double AIR_ABSORPTION_DB_PER_BLOCK = 0.035;
   private static final float MIN_GAIN_HF = 0.2F;

   private FpvRotorAcoustics() {
   }

   public static float sourceLevel(float rpm) {
      return sourceLevel(rpm, 21000.0F);
   }

   public static float sourceLevel(float rpm, float maxRpm) {
      return !(rpm > 0.0F) ? 0.0F : (float)Math.pow(Math.min(1.0F, rpm / maxRpm), 1.3);
   }

   public static float airflowLevel(double airspeed) {
      double t = (airspeed - 15.0) / 85.0;
      return t <= 0.0 ? 0.0F : (float)Math.pow(Math.min(1.0, t), 1.6);
   }

   public static float airflowPitch(double airspeed) {
      return (float)Math.max(0.6, Math.min(1.5, 0.6 + 0.9 * airspeed / 100.0));
   }

   public static void bandMix(float heardRpm, float[] gains, float[] pitches) {
      bandMix(BAND_RPM, heardRpm, gains, pitches);
   }

   public static void bandMix(float[] bandRpm, float heardRpm, float[] gains, float[] pitches) {
      int last = bandRpm.length - 1;

      for (int i = 0; i <= last; i++) {
         gains[i] = 0.0F;
         pitches[i] = 1.0F;
      }

      if (heardRpm > 0.0F) {
         if (heardRpm <= bandRpm[0]) {
            float lowest = bandRpm[0] * 0.5F;
            gains[0] = Math.min(1.0F, heardRpm / lowest);
            pitches[0] = Math.max(0.5F, heardRpm / bandRpm[0]);
         } else if (heardRpm >= bandRpm[last]) {
            gains[last] = 1.0F;
            pitches[last] = Math.min(2.0F, heardRpm / bandRpm[last]);
         } else {
            int low = 0;

            while (heardRpm > bandRpm[low + 1]) {
               low++;
            }

            double t = Math.log(heardRpm / bandRpm[low]) / Math.log(bandRpm[low + 1] / bandRpm[low]);
            gains[low] = (float)Math.cos(t * Math.PI / 2.0);
            gains[low + 1] = (float)Math.sin(t * Math.PI / 2.0);
            pitches[low] = heardRpm / bandRpm[low];
            pitches[low + 1] = heardRpm / bandRpm[low + 1];
         }
      }
   }

   public static float distanceGain(double distance, double maxDistance) {
      return SoundPropagation.distanceGain(distance, 8.0, 0.85, maxDistance);
   }

   public static float airAbsorptionGainHF(double distance) {
      return SoundPropagation.airAbsorptionGainHF(distance, 0.035, 0.2F);
   }

   public static float dopplerFactor(double previousDelay, double delay) {
      return Math.max(0.7F, Math.min(1.4F, SoundPropagation.dopplerFactor(previousDelay, delay)));
   }
}
