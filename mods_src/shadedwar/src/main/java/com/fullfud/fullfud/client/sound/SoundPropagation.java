package com.fullfud.fullfud.client.sound;

public final class SoundPropagation {
   public static final double SPEED_OF_SOUND_BLOCKS_PER_TICK = 17.15;

   private SoundPropagation() {
   }

   public static double travelDelayTicks(SoundPropagation.EmissionHistory history, double lx, double ly, double lz) {
      if (history.size() == 0) {
         return 0.0;
      } else {
         double[] sample = new double[3 + history.channels()];
         double delay = 0.0;

         for (int i = 0; i < 6; i++) {
            history.sample(delay, sample);
            double dx = sample[0] - lx;
            double dy = sample[1] - ly;
            double dz = sample[2] - lz;
            double next = Math.min(history.maxDelay(), Math.sqrt(dx * dx + dy * dy + dz * dz) / 17.15);
            if (Math.abs(next - delay) < 1.0E-4) {
               return next;
            }

            delay = next;
         }

         return delay;
      }
   }

   public static float dopplerFactor(double previousDelay, double delay) {
      double factor = 1.0 - (delay - previousDelay);
      return !Double.isFinite(factor) ? 1.0F : (float)Math.max(0.5, Math.min(2.0, factor));
   }

   public static float distanceGain(double distance, double reference, double exponent, double maxDistance) {
      if (!Double.isFinite(distance)) {
         return 0.0F;
      } else {
         double gain = distance <= reference ? 1.0 : Math.pow(reference / distance, exponent);
         if (maxDistance > 0.0) {
            if (distance >= maxDistance) {
               return 0.0F;
            }

            double fadeStart = maxDistance * 0.8;
            if (distance > fadeStart) {
               gain *= (maxDistance - distance) / (maxDistance - fadeStart);
            }
         }

         return (float)gain;
      }
   }

   public static float airAbsorptionGainHF(double distance, double dbPerBlock, float floor) {
      return !(distance > 0.0) ? 1.0F : (float)Math.max((double)floor, Math.pow(10.0, -dbPerBlock * distance / 20.0));
   }

   public static final class EmissionHistory {
      private final double[] x;
      private final double[] y;
      private final double[] z;
      private final float[][] values;
      private int head = -1;
      private int size;

      public EmissionHistory(int capacity, int channels) {
         this.x = new double[capacity];
         this.y = new double[capacity];
         this.z = new double[capacity];
         this.values = new float[channels][capacity];
      }

      public void push(double px, double py, double pz, float... state) {
         this.head = (this.head + 1) % this.x.length;
         this.x[this.head] = px;
         this.y[this.head] = py;
         this.z[this.head] = pz;

         for (int c = 0; c < this.values.length; c++) {
            this.values[c][this.head] = c < state.length ? state[c] : 0.0F;
         }

         this.size = Math.min(this.size + 1, this.x.length);
      }

      public int size() {
         return this.size;
      }

      public int channels() {
         return this.values.length;
      }

      public double maxDelay() {
         return Math.max(0, this.size - 1);
      }

      public void sample(double ticksAgo, double[] out) {
         double age = Math.max(0.0, Math.min(this.maxDelay(), ticksAgo));
         int older = (int)Math.floor(age);
         double t = age - older;
         int a = this.index(older);
         int b = this.index(Math.min(this.size - 1, older + 1));
         out[0] = this.x[a] + (this.x[b] - this.x[a]) * t;
         out[1] = this.y[a] + (this.y[b] - this.y[a]) * t;
         out[2] = this.z[a] + (this.z[b] - this.z[a]) * t;

         for (int c = 0; c < this.values.length && 3 + c < out.length; c++) {
            out[3 + c] = this.values[c][a] + (this.values[c][b] - this.values[c][a]) * t;
         }
      }

      private int index(int ticksAgo) {
         return Math.floorMod(this.head - ticksAgo, this.x.length);
      }
   }
}
