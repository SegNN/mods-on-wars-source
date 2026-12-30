package ivf.aircraft.helictl;

import java.util.Arrays;

public record HelicopterControls(
   float collective,
   float cyclicPitch,
   float cyclicRoll,
   float pedals,
   float trimPitch,
   float trimRoll,
   float trimPedals,
   float[] levers,
   int engines,
   int aids,
   boolean rotorBrake,
   boolean trimRelease
) {
   public static final int MAX_ENGINES = 4;

   public HelicopterControls(
      float collective,
      float cyclicPitch,
      float cyclicRoll,
      float pedals,
      float trimPitch,
      float trimRoll,
      float trimPedals,
      float[] levers,
      int engines,
      int aids,
      boolean rotorBrake,
      boolean trimRelease
   ) {
      levers = (float[])levers.clone();
      if (levers.length >= 1 && levers.length <= 4) {
         for (float v : new float[]{collective, cyclicPitch, cyclicRoll, pedals, trimPitch, trimRoll, trimPedals}) {
            if (!Float.isFinite(v)) {
               throw new IllegalArgumentException("Helicopter controls");
            }
         }

         for (float vx : levers) {
            if (!Float.isFinite(vx)) {
               throw new IllegalArgumentException("Helicopter controls");
            }
         }

         if (engines >>> levers.length == 0 && aids >>> 4 == 0) {
            this.collective = collective;
            this.cyclicPitch = cyclicPitch;
            this.cyclicRoll = cyclicRoll;
            this.pedals = pedals;
            this.trimPitch = trimPitch;
            this.trimRoll = trimRoll;
            this.trimPedals = trimPedals;
            this.levers = levers;
            this.engines = engines;
            this.aids = aids;
            this.rotorBrake = rotorBrake;
            this.trimRelease = trimRelease;
         } else {
            throw new IllegalArgumentException("Helicopter switches");
         }
      } else {
         throw new IllegalArgumentException("Helicopter engines");
      }
   }

   public static HelicopterControls parked(int engineCount) {
      return new HelicopterControls(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, new float[Math.max(1, Math.min(4, engineCount))], 0, 1, false, false);
   }

   public HelicopterControls clamped() {
      float[] l = (float[])this.levers.clone();

      for (int i = 0; i < l.length; i++) {
         l[i] = unit(l[i]);
      }

      return new HelicopterControls(
         unit(this.collective),
         signed(this.cyclicPitch),
         signed(this.cyclicRoll),
         signed(this.pedals),
         signed(this.trimPitch),
         signed(this.trimRoll),
         signed(this.trimPedals),
         l,
         this.engines,
         this.aids,
         this.rotorBrake,
         this.trimRelease
      );
   }

   public int engineCount() {
      return this.levers.length;
   }

   public float lever(int engine) {
      return this.levers[engine];
   }

   public boolean engineOn(int engine) {
      return (this.engines >> engine & 1) != 0;
   }

   public boolean aid(int bit) {
      return (this.aids & bit) != 0;
   }

   public float[] levers() {
      return (float[])this.levers.clone();
   }

   @Override
   public boolean equals(Object o) {
      return o instanceof HelicopterControls c
         && c.collective == this.collective
         && c.cyclicPitch == this.cyclicPitch
         && c.cyclicRoll == this.cyclicRoll
         && c.pedals == this.pedals
         && c.trimPitch == this.trimPitch
         && c.trimRoll == this.trimRoll
         && c.trimPedals == this.trimPedals
         && Arrays.equals(c.levers, this.levers)
         && c.engines == this.engines
         && c.aids == this.aids
         && c.rotorBrake == this.rotorBrake
         && c.trimRelease == this.trimRelease;
   }

   @Override
   public int hashCode() {
      return Arrays.hashCode(new float[]{this.collective, this.cyclicPitch, this.cyclicRoll, this.pedals, this.trimPitch, this.trimRoll, this.trimPedals}) * 31
         + Arrays.hashCode(this.levers)
         + this.engines * 7
         + this.aids * 13
         + (this.rotorBrake ? 1 : 0)
         + (this.trimRelease ? 2 : 0);
   }

   static float unit(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   static float signed(float v) {
      return Math.max(-1.0F, Math.min(1.0F, v));
   }
}
