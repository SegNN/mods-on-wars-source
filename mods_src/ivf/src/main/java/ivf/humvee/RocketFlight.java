package ivf.humvee;

public final class RocketFlight {
   public final double launchSpeed;
   public final double thrustPerTick;
   public final double drag;
   public final int boostTicks;
   public final double minElevation;
   public final double maxElevation;
   private final double[] rings;
   private final double[] reach;
   private final double[] reachElevation;
   public static final int LIFETIME_TICKS = 700;
   private static final double GRAVITY_PER_TICK = 0.49050000000000005;
   public static final double TOS_SPREAD_DEGREES = 0.75;
   public static final RocketFlight GRAD = new RocketFlight(50.0, 5.9, 24, 6.6E-4, 0.0, 55.0, 1.0, 2.4, 5.0);
   public static final RocketFlight TOS = new RocketFlight(45.0, 2.8, 30, 3.0E-4, -5.0, 45.0, 1.0);
   private final ThreadLocal<double[]> scratch = ThreadLocal.withInitial(() -> new double[2]);

   private RocketFlight(double launchSpeed, double thrustPerTick, int boostTicks, double drag, double minElevation, double maxElevation, double... rings) {
      this.launchSpeed = launchSpeed;
      this.thrustPerTick = thrustPerTick;
      this.boostTicks = boostTicks;
      this.drag = drag;
      this.minElevation = minElevation;
      this.maxElevation = maxElevation;
      this.rings = rings;
      this.reach = new double[rings.length];
      this.reachElevation = new double[rings.length];

      for (int i = 0; i < rings.length; i++) {
         for (double e = Math.max(0.0, minElevation); e <= maxElevation + 1.0E-9; e += 0.5) {
            double r = this.range(e, i);
            if (r > this.reach[i]) {
               this.reach[i] = r;
               this.reachElevation[i] = e;
            }
         }
      }
   }

   public static RocketFlight of(HumveeWeaponSystem.Weapon weapon) {
      return RocketTruck.of(weapon) != null ? GRAD : (weapon == HumveeWeaponSystem.Weapon.TOS ? TOS : null);
   }

   public int rings() {
      return this.rings.length;
   }

   public double maxRange() {
      return this.reach[0];
   }

   public double maxRangeElevation() {
      return this.reachElevation[0];
   }

   public void step(int age, double[] v, int ring) {
      this.step(age, v, ring, 1.0);
   }

   public void step(int age, double[] v, int ring, double push) {
      double speed = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
      if (!(speed > 1.0E-6)) {
         v[1] -= 0.49050000000000005;
      } else {
         double pushed = speed + (age <= this.boostTicks ? this.thrustPerTick * push : 0.0);
         double scale = pushed / speed * Math.max(0.0, 1.0 - this.drag * this.rings[ring] * pushed / 20.0);
         v[0] *= scale;
         v[1] = v[1] * scale - 0.49050000000000005;
         v[2] *= scale;
      }
   }

   private double scale(int age, double speed, int ring) {
      double pushed = speed + (age <= this.boostTicks ? this.thrustPerTick : 0.0);
      return speed > 1.0E-6 ? pushed / speed * Math.max(0.0, 1.0 - this.drag * this.rings[ring] * pushed / 20.0) : 0.0;
   }

   public double[] state(double elevationDegrees, int ring, int ticks) {
      double e = Math.toRadians(elevationDegrees);
      double vx = Math.cos(e) * this.launchSpeed;
      double vy = Math.sin(e) * this.launchSpeed;
      double x = 0.0;
      double h = 0.0;

      for (int age = 1; age <= ticks; age++) {
         double k = this.scale(age, Math.sqrt(vx * vx + vy * vy), ring);
         vx *= k;
         vy = vy * k - 0.49050000000000005;
         x += vx / 20.0;
         h += vy / 20.0;
      }

      return new double[]{x, h, vx, vy};
   }

   private void heightAt(double elevationDegrees, int ring, double distance, double floor, double[] out) {
      double e = Math.toRadians(elevationDegrees);
      double vx = Math.cos(e) * this.launchSpeed;
      double vy = Math.sin(e) * this.launchSpeed;
      double x = 0.0;
      double h = 0.0;

      for (int age = 1; age <= 700; age++) {
         double k = this.scale(age, Math.sqrt(vx * vx + vy * vy), ring);
         vx *= k;
         vy = vy * k - 0.49050000000000005;
         double nx = x + vx / 20.0;
         double nh = h + vy / 20.0;
         if (nx >= distance) {
            double f = (distance - x) / Math.max(1.0E-9, nx - x);
            out[0] = h + (nh - h) * f;
            out[1] = (age - 1 + f) / 20.0;
            return;
         }

         if (nh < floor && vy < 0.0) {
            break;
         }

         x = nx;
         h = nh;
      }

      out[0] = out[1] = Double.NaN;
   }

   public double range(double elevationDegrees, int ring) {
      double e = Math.toRadians(elevationDegrees);
      double vx = Math.cos(e) * this.launchSpeed;
      double vy = Math.sin(e) * this.launchSpeed;
      double x = 0.0;
      double h = 0.0;

      for (int age = 1; age <= 700; age++) {
         double k = this.scale(age, Math.sqrt(vx * vx + vy * vy), ring);
         vx *= k;
         vy = vy * k - 0.49050000000000005;
         double nx = x + vx / 20.0;
         double nh = h + vy / 20.0;
         if (nh < 0.0) {
            return x + (nx - x) * (h / Math.max(1.0E-9, h - nh));
         }

         x = nx;
         h = nh;
      }

      return x;
   }

   public double range(double elevationDegrees) {
      return this.range(elevationDegrees, 0);
   }

   public RocketFlight.Solution solve(double distance, double height, double least, RocketFlight.Solution out) {
      least = Math.max(this.minElevation, Math.min(this.maxElevation, least));
      out.ring = 0;
      out.time = 0.0;
      out.close = false;
      out.reachable = false;
      out.elevation = least;
      if (distance > 1.0 && Double.isFinite(height)) {
         double[] at = this.scratch.get();
         double floor = Math.min(height, 0.0) - 200.0;
         int ring = 0;

         while (ring < this.rings.length) {
            double lo = least;
            double hi = Math.max(least, this.reachElevation[ring]);
            this.heightAt(hi, ring, distance, floor, at);
            if (!Double.isNaN(at[0]) && !(at[0] < height)) {
               double time = at[1];
               this.heightAt(least, ring, distance, floor, at);
               if (!Double.isNaN(at[0]) && at[0] >= height) {
                  out.time = at[1];
                  out.ring = ring++;
                  continue;
               }

               for (int i = 0; i < 30 && hi - lo > 0.001; i++) {
                  double mid = (lo + hi) / 2.0;
                  this.heightAt(mid, ring, distance, floor, at);
                  if (!Double.isNaN(at[0]) && !(at[0] < height)) {
                     hi = mid;
                     time = at[1];
                  } else {
                     lo = mid;
                  }
               }

               out.elevation = hi;
               out.time = time;
               out.ring = ring;
               out.reachable = true;
               return out;
            }

            if (ring == 0) {
               out.elevation = hi;
               out.time = Double.isNaN(at[1]) ? 0.0 : at[1];
               return out;
            }
            break;
         }

         out.elevation = least;
         out.close = true;
         return out;
      } else {
         out.close = true;
         return out;
      }
   }

   public static final class Solution {
      public double elevation;
      public double time;
      public int ring;
      public boolean reachable;
      public boolean close;
   }
}
