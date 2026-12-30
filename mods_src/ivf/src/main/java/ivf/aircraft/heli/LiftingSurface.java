package ivf.aircraft.heli;

import ivf.physics.math.Vec3;
import java.util.Objects;

public record LiftingSurface(
   String name,
   Vec3 point,
   Vec3 normal,
   Vec3 chord,
   double area,
   double aspectRatio,
   double liftSlope,
   double incidence,
   double clMax,
   double cd0,
   double oswald
) {
   public LiftingSurface(
      String name,
      Vec3 point,
      Vec3 normal,
      Vec3 chord,
      double area,
      double aspectRatio,
      double liftSlope,
      double incidence,
      double clMax,
      double cd0,
      double oswald
   ) {
      Objects.requireNonNull(point);
      Objects.requireNonNull(normal);
      Objects.requireNonNull(chord);
      if (!(Math.abs(normal.length() - 1.0) > 1.0E-6) && !(Math.abs(chord.length() - 1.0) > 1.0E-6) && !(Math.abs(normal.dot(chord)) > 1.0E-6)) {
         this.name = name;
         this.point = point;
         this.normal = normal;
         this.chord = chord;
         this.area = area;
         this.aspectRatio = aspectRatio;
         this.liftSlope = liftSlope;
         this.incidence = incidence;
         this.clMax = clMax;
         this.cd0 = cd0;
         this.oswald = oswald;
      } else {
         throw new IllegalArgumentException(name + ": axes");
      }
   }

   public LiftingSurface shifted(Vec3 offset) {
      return new LiftingSurface(
         this.name,
         this.point.add(offset),
         this.normal,
         this.chord,
         this.area,
         this.aspectRatio,
         this.liftSlope,
         this.incidence,
         this.clMax,
         this.cd0,
         this.oswald
      );
   }

   public double lift(double alpha) {
      double a = Airfoil.wrap(alpha);
      double k = 1.0;
      if (a > Math.PI / 2) {
         a -= Math.PI;
         k = 0.7;
      } else if (a < -Math.PI / 2) {
         a += Math.PI;
         k = 0.7;
      }

      double stall = this.clMax / this.liftSlope;
      double abs = Math.abs(a);
      if (abs <= stall) {
         return k * this.liftSlope * a;
      } else {
         double s = Math.min(1.0, (abs - stall) / 0.07);
         double t = Airfoil.smooth((abs - stall) / 0.5);
         return k * Math.copySign(this.clMax * (1.0 - s / 3.0) * (1.0 - t) + Math.sin(2.0 * abs) * t, a);
      }
   }

   public double drag(double alpha, double cl) {
      double a = Airfoil.wrap(alpha);
      if (a > Math.PI / 2) {
         a -= Math.PI;
      } else if (a < -Math.PI / 2) {
         a += Math.PI;
      }

      double stall = this.clMax / this.liftSlope;
      double abs = Math.abs(a);
      double cd = this.cd0 + cl * cl / (Math.PI * this.aspectRatio * this.oswald);
      if (abs > stall) {
         double s = Math.sin(stall);
         double sa = Math.sin(abs);
         cd += 1.2 * (sa * sa - s * s);
      }

      return cd;
   }
}
