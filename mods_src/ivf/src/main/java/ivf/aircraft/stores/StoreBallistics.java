package ivf.aircraft.stores;

import ivf.aircraft.weapons.Rocket;
import ivf.aircraft.weapons.Terrain;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;

public final class StoreBallistics {
   public static final double STEP = 0.008333333333333333;
   public static final double GRAVITY = 9.80665;

   private StoreBallistics() {
   }

   public static StoreBallistics.Fall fall(
      StoreType type, double mass, Vec3 position, Vec3 velocity, StoreAerodynamics.Air air, Terrain ground, double maxTime, double sample
   ) {
      double k = 0.5 * type.freeDragCoefficient() * type.frontalArea() / mass;
      double x = position.x();
      double y = position.y();
      double z = position.z();
      double vx = velocity.x();
      double vy = velocity.y();
      double vz = velocity.z();
      double t = 0.0;
      double nextSample = 0.0;

      ArrayList<Vec3> path;
      for (path = new ArrayList<>(); t < maxTime; t += 0.008333333333333333) {
         if (t >= nextSample) {
            path.add(new Vec3(x, y, z));
            nextSample += sample;
         }

         double speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
         double c = k * air.density(y) * speed;
         double hx = vx - 0.004166666666666667 * c * vx;
         double hy = vy - 0.004166666666666667 * (c * vy + 9.80665);
         double hz = vz - 0.004166666666666667 * c * vz;
         double hs = Math.sqrt(hx * hx + hy * hy + hz * hz);
         double hc = k * air.density(y + 0.004166666666666667 * vy) * hs;
         double nx = x + 0.008333333333333333 * hx;
         double ny = y + 0.008333333333333333 * hy;
         double nz = z + 0.008333333333333333 * hz;
         vx -= 0.008333333333333333 * hc * hx;
         vy -= 0.008333333333333333 * (hc * hy + 9.80665);
         vz -= 0.008333333333333333 * hc * hz;
         double g = ground.height(nx, nz);
         if (Double.isNaN(g)) {
            return new StoreBallistics.Fall(null, t, new Vec3(vx, vy, vz), path);
         }

         if (ny <= g) {
            double g0 = ground.height(x, z);
            if (Double.isNaN(g0)) {
               g0 = g;
            }

            double above = y - g0;
            double below = g - ny;
            double f = Math.max(0.0, Math.min(1.0, above / Math.max(1.0E-9, above + below)));
            Vec3 hit = new Vec3(x + (nx - x) * f, g, z + (nz - z) * f);
            path.add(hit);
            return new StoreBallistics.Fall(hit, t + 0.008333333333333333 * f, new Vec3(vx, vy, vz), path);
         }

         x = nx;
         y = ny;
         z = nz;
      }

      return new StoreBallistics.Fall(null, t, new Vec3(vx, vy, vz), path);
   }

   public static Rocket spec(StoreType type, double arming, double turnRate) {
      return new Rocket(0.0, 0.0, 0.0, 0.6125 * type.freeDragCoefficient() * type.frontalArea() / type.roundMass(), turnRate, 60.0, 0.0, arming, 0.0);
   }

   public static Vec3 round(Vec3 muzzle, Vec3 velocity, double time) {
      double tick = 0.05;
      int ticks = (int)Math.floor(time / tick);
      double rest = time - ticks * tick;
      double drop = 9.80665 * tick * tick * ticks * (ticks + 1) / 2.0 + 9.80665 * tick * (ticks + 1) * rest;
      return muzzle.add(velocity.multiply(time)).add(new Vec3(0.0, -drop, 0.0));
   }

   public static Vec3 roundImpact(Vec3 muzzle, Vec3 velocity, Terrain ground, double maxTime, double step) {
      double before = 0.0;

      for (double t = step; t <= maxTime + 1.0E-9; t += step) {
         Vec3 p = round(muzzle, velocity, t);
         double g = ground.height(p.x(), p.z());
         if (Double.isNaN(g)) {
            return null;
         }

         if (p.y() <= g) {
            double lo = before;
            double hi = t;

            for (int i = 0; i < 24; i++) {
               double mid = 0.5 * (lo + hi);
               Vec3 q = round(muzzle, velocity, mid);
               double h = ground.height(q.x(), q.z());
               if (!Double.isNaN(h) && q.y() <= h) {
                  hi = mid;
               } else {
                  lo = mid;
               }
            }

            return round(muzzle, velocity, hi);
         }

         before = t;
      }

      return null;
   }

   public record Fall(Vec3 impact, double time, Vec3 velocity, List<Vec3> path) {
      public boolean lands() {
         return this.impact != null;
      }
   }
}
