package ivf.aircraft.damage;

import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

public final class Breakup {
   public static final double PUSH = 11.0;
   public static final double RISE = 5.5;
   public static final double REBOUND = 2.5;
   public static final double IMPULSE = 700.0;
   public static final double EMPTY_IMPULSE = 300.0;
   public static final double FULL_FUEL = 1500.0;
   public static final double HALF = 4.5;
   public static final double KEEP_HEAVY = 0.42;
   public static final double KEEP_LIGHT = 0.6;
   public static final double LIGHT = 0.02;
   public static final double FAN = Math.toRadians(10.0);
   public static final double FAN_MOST = Math.toRadians(25.0);
   public static final double PLOUGH = 0.07142857142857142;

   private Breakup() {
   }

   public static double impulse(double fuel) {
      return 300.0 + 400.0 * Math.max(0.0, Math.min(1.0, fuel / 1500.0));
   }

   public static List<Breakup.Motion> scatter(
      Vec3 velocity, Vec3 omega, Vec3 center, Vec3 burst, double impulse, List<Breakup.Piece> pieces, boolean ground, RandomGenerator random
   ) {
      int n = pieces.size();
      Vec3[] push = new Vec3[n];
      double mass = 0.0;
      Vec3 mean = Vec3.ZERO;

      for (int i = 0; i < n; i++) {
         Breakup.Piece p = pieces.get(i);
         Vec3 away = p.center().subtract(burst);
         double r = away.length();
         Vec3 side = new Vec3(random.nextGaussian(), 0.4 * random.nextGaussian(), random.nextGaussian());
         Vec3 out = (r > 0.3 ? away.multiply(1.0 / r) : Vec3.ZERO).add(side.multiply(r > 0.3 ? 0.25 : 0.6));
         double l = out.length();
         out = l < 1.0E-6 ? Vec3.Z : out.multiply(1.0 / l);
         double dv = Math.min(11.0, impulse * p.area() / p.mass() / (1.0 + r * r / 20.25));
         push[i] = out.multiply(dv);
         mass += p.mass();
         mean = mean.add(push[i].multiply(p.mass()));
      }

      if (mass > 0.0) {
         mean = mean.multiply(1.0 / mass);
      }

      double along = Math.hypot(velocity.x(), velocity.z());
      Vec3 way = along > 0.5 ? new Vec3(velocity.x() / along, 0.0, velocity.z() / along) : Vec3.ZERO;
      Vec3 right = new Vec3(-way.z(), 0.0, way.x());
      double[] fan = new double[n];
      double turned = 0.0;

      for (int i = 0; i < n; i++) {
         fan[i] = Math.max(-FAN_MOST, Math.min(FAN_MOST, random.nextGaussian() * FAN));
         turned += fan[i] * pieces.get(i).mass();
      }

      ArrayList<Breakup.Motion> out = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         Breakup.Piece p = pieces.get(i);
         Vec3 own = velocity.add(omega.cross(p.center().subtract(center)));
         Vec3 dv = push[i].subtract(mean);
         double light = p.lightness();
         if (ground) {
            double keep = (0.42 + 0.18 * light) * (0.85 + 0.3 * random.nextDouble());
            double fallen = Math.max(0.0, -own.y());
            double up = own.y() > 0.0 ? own.y() : Math.min(2.5, 0.15 * fallen * (0.5 + light));
            double aside = Math.tan(Math.max(-FAN_MOST, Math.min(FAN_MOST, fan[i] - turned / mass))) * along * keep;
            own = new Vec3(own.x() * keep, up, own.z() * keep).add(right.multiply(aside));
            if (dv.y() < 0.0) {
               dv = new Vec3(dv.x(), -0.4 * dv.y(), dv.z());
            }
         }

         if (dv.y() > 5.5) {
            dv = new Vec3(dv.x(), 5.5, dv.z());
         }

         Vec3 v = own.add(dv);
         double tumble = Math.min(7.0, (0.25 + 0.75 * light) * (0.35 * dv.length() + (ground ? 0.12 * along : 0.0)));
         Vec3 spin = omega.multiply(ground ? 0.5 : 1.0)
            .add(new Vec3(random.nextGaussian(), 0.5 * random.nextGaussian(), random.nextGaussian()).multiply(0.6 * tumble));
         if (ground && along > 3.0) {
            spin = spin.add(Vec3.Y.cross(way).multiply(0.4 * tumble));
         }

         double w = spin.length();
         if (w > 9.0) {
            spin = spin.multiply(9.0 / w);
         }

         out.add(new Breakup.Motion(v, spin));
      }

      return out;
   }

   public static double ploughed(double v, double dt) {
      return v / (1.0 + 0.07142857142857142 * v * dt);
   }

   public record Motion(Vec3 velocity, Vec3 spin) {
   }

   public record Piece(double mass, double area, Vec3 center) {
      public Piece(double mass, double area, Vec3 center) {
         if (mass > 0.0 && area >= 0.0 && center != null) {
            this.mass = mass;
            this.area = area;
            this.center = center;
         } else {
            throw new IllegalArgumentException("Piece");
         }
      }

      double lightness() {
         return Math.min(1.0, this.area / this.mass / 0.02);
      }
   }
}
