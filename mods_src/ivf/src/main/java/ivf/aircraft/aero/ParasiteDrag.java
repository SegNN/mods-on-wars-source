package ivf.aircraft.aero;

import ivf.aircraft.airframe.Su25Geometry;
import ivf.aircraft.airframe.Su25Part;
import ivf.physics.math.Vec3;
import java.util.List;

public final class ParasiteDrag {
   public static final double LEAKAGE = 0.15;
   public static final double Q_NACELLE = 1.5;
   public static final double Q_FUSELAGE = 1.0;
   public static final double SPILL_K = 0.55;
   public static final double E_WD = 2.0;
   private static final double S = 1.27;
   private static final double AREA = 0.62000124000248;
   final int count;
   final int[] body;
   final double[] x;
   final double[] y;
   final double[] z;
   final double[] area;
   private final int components;
   private final int pylons;
   private final int intakeLeft;
   private final int wave;
   private final double[] wetted;
   private final double[] base;
   private final double[] length;
   private final double[] fineness;
   private final double[] q;
   private final boolean[] nacelle;
   private final double[] pylonLength;
   private final double[] pylonHeight;
   private final double[] pylonThickness;
   private final double waveArea;
   private final double criticalMach;
   private final double intakeFaceLeft;
   private final double intakeFaceRight;
   public double fuselage;
   public double nacelles;
   public double bases;
   public double pylonDrag;
   public double leakage;
   public double spillage;
   public double waveDrag;

   ParasiteDrag(double criticalMach) {
      this.criticalMach = criticalMach;
      List<Su25Geometry.DragComponent> list = Su25Geometry.DRAG_COMPONENTS;
      this.components = list.size();
      this.pylons = Su25Geometry.PYLONS.size();
      this.intakeLeft = this.components + this.pylons;
      this.wave = this.intakeLeft + 2;
      this.count = this.wave + 1;
      this.body = new int[this.count];
      this.x = new double[this.count];
      this.y = new double[this.count];
      this.z = new double[this.count];
      this.area = new double[this.count];
      this.wetted = new double[this.components];
      this.base = new double[this.components];
      this.length = new double[this.components];
      this.fineness = new double[this.components];
      this.q = new double[this.components];
      this.nacelle = new boolean[this.components];

      for (int k = 0; k < this.components; k++) {
         Su25Geometry.DragComponent c = list.get(k);
         this.body[k] = c.part().ordinal();
         this.x[k] = c.centroid().x();
         this.y[k] = c.centroid().y();
         this.z[k] = c.centroid().z();
         this.wetted[k] = c.wettedArea() * 0.62000124000248;
         this.base[k] = c.baseArea() * 0.62000124000248;
         this.length[k] = c.length() / 1.27;
         this.fineness[k] = c.length() / Math.sqrt(4.0 * c.maxSection() / Math.PI);
         this.nacelle[k] = c.kind() == Su25Geometry.ComponentKind.NACELLE;
         this.q[k] = this.nacelle[k] ? 1.5 : 1.0;
      }

      this.pylonLength = new double[this.pylons];
      this.pylonHeight = new double[this.pylons];
      this.pylonThickness = new double[this.pylons];

      for (int k = 0; k < this.pylons; k++) {
         Su25Geometry.Pylon p = Su25Geometry.PYLONS.get(k);
         int e = this.components + k;
         this.body[e] = p.part().ordinal();
         this.x[e] = p.centre().x();
         this.y[e] = p.centre().y();
         this.z[e] = p.centre().z();
         this.pylonLength[k] = p.length() / 1.27;
         this.pylonHeight[k] = p.height() / 1.27;
         this.pylonThickness[k] = p.thickness() / 1.27;
      }

      for (int side = 0; side < 2; side++) {
         Vec3 intake = side == 0 ? Su25Geometry.ENGINE_LEFT.intake() : Su25Geometry.ENGINE_RIGHT.intake();
         int e = this.intakeLeft + side;
         this.body[e] = Su25Part.FUSELAGE.ordinal();
         this.x[e] = intake.x();
         this.y[e] = intake.y();
         this.z[e] = intake.z();
      }

      this.intakeFaceLeft = 0.3079236158472317;
      this.intakeFaceRight = 0.3079236158472317;
      Su25Geometry.Body front = null;
      Su25Geometry.Body tail = null;

      for (Su25Geometry.Body b : Su25Geometry.BODIES) {
         if (b.part() == Su25Part.FUSELAGE) {
            front = b;
         } else if (b.part() == Su25Part.TAIL) {
            tail = b;
         }
      }

      double total = (front.front() - tail.back()) / 1.27;
      double section = front.maxSection() * 0.62000124000248;
      this.waveArea = (Math.PI * 9) * Math.pow(section / total, 2.0);
      this.body[this.wave] = Su25Part.FUSELAGE.ordinal();
      this.x[this.wave] = front.centroid().x();
      this.y[this.wave] = front.centroid().y();
      this.z[this.wave] = front.centroid().z();
   }

   static double skinFriction(double reynolds, double mach) {
      return 0.455 / Math.pow(Math.log10(Math.max(100000.0, reynolds)), 2.58) / Math.pow(1.0 + 0.144 * mach * mach, 0.65);
   }

   void update(double speed, double mach, double nu, double rho, double pressure, double flowLeft, double flowRight) {
      double v = Math.max(speed, 5.0);
      double m = Math.max(0.05, mach);
      this.fuselage = this.nacelles = this.bases = this.pylonDrag = 0.0;
      double baseCoefficient = 0.139 + 0.419 * (m - 0.161) * (m - 0.161);

      for (int k = 0; k < this.components; k++) {
         double f = this.fineness[k];
         double ff = this.nacelle[k] ? 1.0 + 0.35 / f : 1.0 + 60.0 / (f * f * f) + f / 400.0;
         double friction = skinFriction(v * this.length[k] / nu, m) * ff * this.q[k] * this.wetted[k];
         double b = baseCoefficient * this.base[k];
         if (this.nacelle[k]) {
            this.nacelles += friction;
         } else {
            this.fuselage += friction;
         }

         this.bases += b;
         this.area[k] = (friction + b) * 1.15;
      }

      for (int k = 0; k < this.pylons; k++) {
         double l = this.pylonLength[k];
         double h = this.pylonHeight[k];
         double t = this.pylonThickness[k];
         double tc = t / l;
         double strut = 2.0 * skinFriction(v * l / nu, m) * (1.0 + 2.0 * tc + 60.0 * tc * tc * tc * tc) * l * h;
         double junction = Math.max(0.0, t * t * (0.75 * tc - 3.0E-4 / (tc * tc)));
         this.pylonDrag += strut + junction;
         this.area[this.components + k] = (strut + junction) * 1.15;
      }

      this.leakage = 0.15 * (this.fuselage + this.nacelles + this.bases + this.pylonDrag);
      double qd = 0.5 * rho * v * v;
      this.area[this.intakeLeft] = 0.55 * additiveDrag(flowLeft, this.intakeFaceLeft, v, m, rho, pressure) / qd;
      this.area[this.intakeLeft + 1] = 0.55 * additiveDrag(flowRight, this.intakeFaceRight, v, m, rho, pressure) / qd;
      this.spillage = this.area[this.intakeLeft] + this.area[this.intakeLeft + 1];
      double rise = m <= this.criticalMach ? 0.0 : Math.min(1.0, (m - this.criticalMach) / (1.05 - this.criticalMach));
      this.area[this.wave] = this.waveArea * rise * rise * rise * rise;
      this.waveDrag = this.area[this.wave];
   }

   public double waveAreaAtSonic() {
      return this.waveArea;
   }

   public double criticalMach() {
      return this.criticalMach;
   }

   static double additiveDrag(double flow, double face, double v, double mach, double rho, double pressure) {
      if (face > 0.0 && !(v < 1.0)) {
         double a0 = flow / (rho * v);
         if (a0 >= face) {
            return 0.0;
         } else {
            double ratio = face / Math.max(1.0E-6, a0) * areaRatio(mach);
            double lo = 1.0E-4;
            double hi = 1.0;

            for (int i = 0; i < 50; i++) {
               double mid = 0.5 * (lo + hi);
               if (areaRatio(mid) > ratio) {
                  lo = mid;
               } else {
                  hi = mid;
               }
            }

            double m1 = 0.5 * (lo + hi);
            double t0 = 1.0 + 0.2 * mach * mach;
            double t1 = 1.0 + 0.2 * m1 * m1;
            double p1 = pressure * Math.pow(t0 / t1, 3.5);
            double v1 = m1 * (v / Math.max(1.0E-6, mach)) * Math.sqrt(t0 / t1);
            return flow * (v1 - v) + (p1 - pressure) * face;
         }
      } else {
         return 0.0;
      }
   }

   private static double areaRatio(double m) {
      return Math.pow((1.0 + 0.2 * m * m) / 1.2, 3.0) / m;
   }
}
