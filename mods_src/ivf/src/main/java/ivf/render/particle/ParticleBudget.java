package ivf.render.particle;

import java.util.Arrays;
import java.util.Objects;

public final class ParticleBudget {
   private final int[] expires = new int[4096];
   private final int[] environmentExpires = new int[4096];
   private long tick = Long.MIN_VALUE;
   private int live;
   private int environmentLive;
   private int spent;
   private int environmentSpent;
   private ParticleBudget.Quality quality = ParticleBudget.Quality.ALL;

   public void begin(long now, ParticleBudget.Quality value) {
      Objects.requireNonNull(value);
      if (now == this.tick) {
         this.quality = value;
      } else {
         if (this.tick != Long.MIN_VALUE && now >= this.tick && now - this.tick < this.expires.length) {
            for (long step = this.tick + 1L; step <= now; step++) {
               int index = (int)(step & 4095L);
               this.live = this.live - this.expires[index];
               this.environmentLive = this.environmentLive - this.environmentExpires[index];
               this.expires[index] = this.environmentExpires[index] = 0;
            }
         } else {
            this.clear();
         }

         this.tick = now;
         this.quality = value;
         this.spent = this.environmentSpent = 0;
      }
   }

   public boolean inRange(double squaredDistance, boolean weapon) {
      if (Double.isFinite(squaredDistance) && !(squaredDistance < 0.0)) {
         int range = this.quality.range + (weapon ? 32 : 0);
         return squaredDistance <= range * range;
      } else {
         return false;
      }
   }

   public boolean inLandmarkRange(double squaredDistance) {
      if (Double.isFinite(squaredDistance) && !(squaredDistance < 0.0)) {
         int range = this.quality.landmarkRange;
         return squaredDistance <= (double)range * range;
      } else {
         return false;
      }
   }

   public boolean reserve(int lifetime, double squaredDistance, boolean weapon) {
      return this.reserve(lifetime, squaredDistance, weapon, false);
   }

   public boolean reserve(int lifetime, double squaredDistance, boolean weapon, boolean landmark) {
      if (this.tick == Long.MIN_VALUE) {
         throw new IllegalStateException("Begin particle budget before spawning");
      } else if (lifetime >= 1 && lifetime < 4096) {
         if ((landmark ? this.inLandmarkRange(squaredDistance) : this.inRange(squaredDistance, weapon))
            && this.spent < this.quality.perTick
            && this.live < this.quality.live) {
            if (weapon || this.environmentSpent < this.quality.perTick * 3 / 4 && this.environmentLive < this.quality.live * 4 / 5) {
               int index = (int)(this.tick + lifetime & 4095L);
               this.expires[index]++;
               this.live++;
               this.spent++;
               if (!weapon) {
                  this.environmentExpires[index]++;
                  this.environmentLive++;
                  this.environmentSpent++;
               }

               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         throw new IllegalArgumentException("Particle lifetime");
      }
   }

   public double density() {
      return this.quality.density;
   }

   public int live() {
      return this.live;
   }

   public double load() {
      return Math.min(1.0, Math.max((double)this.live / this.quality.live, (double)this.spent / this.quality.perTick));
   }

   public void clear() {
      Arrays.fill(this.expires, 0);
      Arrays.fill(this.environmentExpires, 0);
      this.tick = Long.MIN_VALUE;
      this.live = this.environmentLive = this.spent = this.environmentSpent = 0;
   }

   public static enum Quality {
      ALL(1.0, 512, 12000, 96, 2400),
      REDUCED(0.45, 160, 1800, 72, 1200),
      MINIMAL(0.12, 48, 400, 48, 480),
      PACK(1.0, 160, 3000, 96, 2400);

      public final double density;
      private final int perTick;
      private final int live;
      private final int range;
      private final int landmarkRange;

      private Quality(double density, int perTick, int live, int range, int landmarkRange) {
         this.density = density;
         this.perTick = perTick;
         this.live = live;
         this.range = range;
         this.landmarkRange = landmarkRange;
      }
   }
}
