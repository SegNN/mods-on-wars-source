package ivf.aircraft.f16;

import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class F16Aerodynamics {
   public static final int BODIES = F16Part.values().length;
   public static final double SCALE = 1.216931216931217;
   public static final double REAL_WING_AREA = 27.87;
   public static final double REAL_STAB_AREA = 5.92;
   public static final double TAIL_DYNAMIC_PRESSURE = 0.8;
   public static final double FIN_END_PLATE = 1.3;
   public static final double REAL_MAC = 3.45;
   public static final double REAL_SPAN = 9.144;
   public static final double BODY_AREA_FACTOR = 0.6752551984877126;
   private static final int WING_STRIPS = 10;
   private static final int CENTRE_STRIPS = 2;
   private static final int STAB_STRIPS = 5;
   private static final int FIN_STRIPS = 6;
   private static final int VENTRAL_STRIPS = 2;
   private static final double CORE = 0.1;
   private static final double WAKE = 2000.0;
   private static final double BUILD_UP_CHORDS = 2.0;
   public static final int WING = 0;
   public static final int STAB = 1;
   public static final int FIN = 2;
   public static final int VENTRAL = 3;
   public final F16Section wing = new F16Section(
      5.7805304826052195,
      Math.toRadians(-1.3),
      -0.035,
      2.0,
      0.9,
      Math.toRadians(9.0),
      Math.toRadians(42.0),
      Math.toRadians(6.0),
      1.3,
      0.42,
      0.3,
      Math.toRadians(12.0),
      Math.toRadians(4.0)
   );
   public final F16Section stab = new F16Section(
      5.969026041820607, 0.0, 0.0, 2.3, 0.9, Math.toRadians(10.0), Math.toRadians(55.0), Math.toRadians(8.0), 1.2, 0.4, 0.0, 1.0, 1.0
   );
   public final F16Section fin = new F16Section(
      5.969026041820607, 0.0, 0.0, 1.8, 0.9, Math.toRadians(10.0), Math.toRadians(28.0), Math.toRadians(4.0), 1.2, 0.4, 0.0, 1.0, 1.0
   );
   public static final double LEX_KP = 0.6;
   public static final double LEX_KV = Math.PI;
   public static final double LEX_BURST = Math.toRadians(40.0);
   public final List<F16Aerodynamics.Strip> strips;
   private final int n;
   private final F16Section[] section;
   private final int[] body;
   private final int[] control;
   private final int[] kind;
   private final int[] lefControl;
   private final double[] px;
   private final double[] py;
   private final double[] pz;
   private final double[] sx;
   private final double[] sy;
   private final double[] sz;
   private final double[] nx;
   private final double[] ny;
   private final double[] nz;
   private final double[] cx;
   private final double[] cy;
   private final double[] cz;
   private final double[] chord;
   private final double[] width;
   private final double[] incidence;
   private final double[] thickness;
   private final double[] cosSweep;
   private final double[] controlChord;
   private final double[] tau;
   private final double[] flapMoment;
   private final double[] profile;
   private final double[] areaFactor;
   private final boolean[] wingRow;
   private final double[] influence;
   private final double[] precondition;
   private final double[] gamma;
   private final double[] lagged;
   private final double[] target;
   private final double[] induced;
   private final double[] residual;
   public final double[] alpha;
   public final double[] lift;
   public final double[] localDynamicPressure;
   private final int[] wingColumns;
   private final double tailLag;
   private final F16Geometry.Body[] bodyData = new F16Geometry.Body[BODIES];
   public final double munkVolume;
   private final double[] strakeArea;
   private final double[] strakeX;
   private final double[] strakeY;
   private final double[] strakeZ;
   private final double[] brakeX;
   private final double[] brakeY;
   private final double[] brakeZ;
   private final double[] brakeArea;
   private final boolean[] brakeUpper;
   public final F16Aerodynamics.Drag parasite;
   public final double referenceArea;
   public final double span;
   public final double meanChord;
   public final double modelWingArea;
   public final double wingAreaFactor;
   public final double stabAreaFactor;
   public final double macLeadingZ;
   public final double[] velocityX = new double[BODIES];
   public final double[] velocityY = new double[BODIES];
   public final double[] velocityZ = new double[BODIES];
   public final double[] omegaX = new double[BODIES];
   public final double[] omegaY = new double[BODIES];
   public final double[] omegaZ = new double[BODIES];
   public final double[] comX = new double[BODIES];
   public final double[] comY = new double[BODIES];
   public final double[] comZ = new double[BODIES];
   public final double[] deflection = new double[F16Geometry.CONTROLS.size()];
   public double speedbrake;
   public double density = 1.225;
   public double speedOfSound = 340.294;
   public double kinematicViscosity = 1.46E-5;
   public double groundHeight = Double.POSITIVE_INFINITY;
   public double pressure = 101325.0;
   public double intakeFlow;
   public final double[] forceX = new double[BODIES];
   public final double[] forceY = new double[BODIES];
   public final double[] forceZ = new double[BODIES];
   public final double[] torqueX = new double[BODIES];
   public final double[] torqueY = new double[BODIES];
   public final double[] torqueZ = new double[BODIES];
   private final F16Section.Result result = new F16Section.Result();
   public static final double Q_WING = 1.0;
   public static final double Q_TAIL = 1.04;
   public double profileWing;
   public double profileTail;
   public double profileFin;

   public F16Aerodynamics() {
      ArrayList<F16Aerodynamics.Strip> list = new ArrayList<>();
      F16Geometry.Surface wl = F16Geometry.surface("wing-left");
      F16Geometry.Surface wr = F16Geometry.surface("wing-right");
      bridge(list, F16Part.FUSELAGE, wr, wl, 2);
      panel(list, wl, 0, 10);
      panel(list, wr, 0, 10);
      panel(list, F16Geometry.surface("stab-left"), 1, 5);
      panel(list, F16Geometry.surface("stab-right"), 1, 5);
      panel(list, F16Geometry.surface("fin"), 2, 6);
      panel(list, F16Geometry.surface("ventral-left"), 3, 2);
      panel(list, F16Geometry.surface("ventral-right"), 3, 2);
      this.strips = List.copyOf(list);
      this.n = this.strips.size();
      this.body = new int[this.n];
      this.control = new int[this.n];
      this.kind = new int[this.n];
      this.lefControl = new int[this.n];
      this.section = new F16Section[this.n];
      this.px = new double[this.n];
      this.py = new double[this.n];
      this.pz = new double[this.n];
      this.sx = new double[this.n];
      this.sy = new double[this.n];
      this.sz = new double[this.n];
      this.nx = new double[this.n];
      this.ny = new double[this.n];
      this.nz = new double[this.n];
      this.cx = new double[this.n];
      this.cy = new double[this.n];
      this.cz = new double[this.n];
      this.chord = new double[this.n];
      this.width = new double[this.n];
      this.incidence = new double[this.n];
      this.thickness = new double[this.n];
      this.cosSweep = new double[this.n];
      this.controlChord = new double[this.n];
      this.tau = new double[this.n];
      this.flapMoment = new double[this.n];
      this.profile = new double[this.n];
      this.areaFactor = new double[this.n];
      this.wingRow = new boolean[this.n];
      double semi = Math.abs(wl.tipLeading().x());
      double slope = -0.83913;
      double rootLe = wl.rootLeading().z() - slope * Math.abs(wl.rootLeading().x());
      double rootChord = rootLe - wl.rootTrailing().z();
      double tipChord = wl.tipLeading().z() - wl.tipTrailing().z();
      this.span = 2.0 * semi;
      this.modelWingArea = (rootChord + tipChord) * semi;
      this.referenceArea = 27.87;
      this.wingAreaFactor = 27.87 / this.modelWingArea;
      double lambda = tipChord / rootChord;
      this.meanChord = 0.6666666666666666 * rootChord * (1.0 + lambda + lambda * lambda) / (1.0 + lambda);
      double yMac = semi / 3.0 * (1.0 + 2.0 * lambda) / (1.0 + lambda);
      this.macLeadingZ = rootLe + slope * yMac;
      F16Geometry.Surface sl = F16Geometry.surface("stab-left");
      double stabModel = 2.0
         * (sl.rootLeading().z() - sl.rootTrailing().z() + (sl.tipLeading().z() - sl.tipTrailing().z()))
         / 2.0
         * Math.hypot(sl.tipLeading().x() - sl.rootLeading().x(), sl.tipLeading().y() - sl.rootLeading().y());
      this.stabAreaFactor = 5.92 / stabModel;
      int wings = 0;

      for (int i = 0; i < this.n; i++) {
         F16Aerodynamics.Strip s = this.strips.get(i);
         Vec3 m = s.middle();
         this.body[i] = s.part().ordinal();
         this.kind[i] = s.kind();
         this.px[i] = m.x();
         this.py[i] = m.y();
         this.pz[i] = m.z();
         this.sx[i] = s.span().x();
         this.sy[i] = s.span().y();
         this.sz[i] = s.span().z();
         this.nx[i] = s.normal().x();
         this.ny[i] = s.normal().y();
         this.nz[i] = s.normal().z();
         this.cx[i] = s.chordAxis().x();
         this.cy[i] = s.chordAxis().y();
         this.cz[i] = s.chordAxis().z();
         this.chord[i] = s.chord();
         this.width[i] = s.width();
         this.incidence[i] = s.incidence();
         this.thickness[i] = s.thickness();
         this.cosSweep[i] = s.cosSweep();
         this.control[i] = s.control();
         this.controlChord[i] = s.controlChord();
         this.lefControl[i] = s.lef();
         boolean flap = s.control() >= 0 && F16Geometry.CONTROLS.get(s.control()).kind() != F16Geometry.Kind.STABILATOR;
         this.tau[i] = flap ? F16Section.flapEffectiveness(s.controlChord()) : 0.0;
         this.flapMoment[i] = flap ? F16Section.flapMoment(s.controlChord()) : 0.0;
         this.wingRow[i] = s.kind() == 0;
         if (this.wingRow[i]) {
            wings++;
         }

         this.section[i] = s.kind() == 0 ? this.wing : (s.kind() == 1 ? this.stab : this.fin);
         this.areaFactor[i] = s.kind() == 0
            ? this.wingAreaFactor
            : (s.kind() == 1 ? this.stabAreaFactor * 0.8 : (s.kind() == 2 ? 0.8778317580340265 : 0.6752551984877126));
      }

      this.wingColumns = new int[wings];
      int i = 0;

      for (int k = 0; i < this.n; i++) {
         if (this.wingRow[i]) {
            this.wingColumns[k++] = i;
         }
      }

      this.influence = new double[this.n * this.n];

      for (int ix = 0; ix < this.n; ix++) {
         Vec3 p = this.strips.get(ix).middle();
         Vec3 normal = this.strips.get(ix).normal();

         for (int j = 0; j < this.n; j++) {
            F16Aerodynamics.Strip s = this.strips.get(j);
            double core = 0.1 * s.chord();
            Vec3 farA = s.a().add(new Vec3(0.0, 0.0, -2000.0));
            Vec3 farB = s.b().add(new Vec3(0.0, 0.0, -2000.0));
            Vec3 v = segment(p, farA, s.a(), core).add(segment(p, s.a(), s.b(), core)).add(segment(p, s.b(), farB, core));
            this.influence[ix * this.n + j] = v.dot(normal);
         }
      }

      double[] kx = new double[this.n * this.n];

      for (int ix = 0; ix < this.n; ix++) {
         for (int j = 0; j < this.n; j++) {
            kx[ix * this.n + j] = (ix == j ? 1 : 0) - 0.5 * this.chord[ix] * this.section[ix].liftSlope * this.influence[ix * this.n + j];
         }
      }

      this.precondition = invert(kx, this.n);
      this.gamma = new double[this.n];
      this.lagged = new double[this.n];
      this.target = new double[this.n];
      this.induced = new double[this.n];
      this.residual = new double[this.n];
      this.alpha = new double[this.n];
      this.lift = new double[this.n];
      this.localDynamicPressure = new double[this.n];
      double wingQuarter = this.macLeadingZ - 0.25 * this.meanChord;
      double tailQuarter = sl.rootLeading().z() - 0.25 * (sl.rootLeading().z() - sl.rootTrailing().z());
      this.tailLag = (wingQuarter - tailQuarter) / 1.216931216931217;

      for (F16Geometry.Body b : F16Geometry.BODIES) {
         this.bodyData[b.part().ordinal()] = b;
      }

      double ahead = 0.0;

      for (F16Geometry.Solid solid : F16Geometry.SOLIDS) {
         if (solid.part() == F16Part.FUSELAGE && solid.shape().center().z() > wl.rootLeading().z()) {
            ahead += solid.shape().volume();
         }
      }

      double hulls = 0.0;

      for (F16Geometry.Solid solidx : F16Geometry.SOLIDS) {
         if (solidx.part() == F16Part.FUSELAGE) {
            hulls += solidx.shape().volume();
         }
      }

      this.munkVolume = this.bodyData[F16Part.FUSELAGE.ordinal()].volume() * ahead / hulls;
      int ns = F16Geometry.STRAKES.size();
      this.strakeArea = new double[ns];
      this.strakeX = new double[ns];
      this.strakeY = new double[ns];
      this.strakeZ = new double[ns];

      for (int ix = 0; ix < ns; ix++) {
         F16Geometry.Strake st = F16Geometry.STRAKES.get(ix);
         this.strakeArea[ix] = st.area() * 0.6752551984877126;
         this.strakeX[ix] = st.centroid().x();
         this.strakeY[ix] = st.centroid().y();
         this.strakeZ[ix] = st.centroid().z();
      }

      int nb = F16Geometry.SPEEDBRAKES.size();
      this.brakeX = new double[nb];
      this.brakeY = new double[nb];
      this.brakeZ = new double[nb];
      this.brakeArea = new double[nb];
      this.brakeUpper = new boolean[nb];

      for (int ix = 0; ix < nb; ix++) {
         F16Geometry.Speedbrake b = F16Geometry.SPEEDBRAKES.get(ix);
         this.brakeX[ix] = b.hinge().x();
         this.brakeY[ix] = b.hinge().y();
         this.brakeZ[ix] = b.hinge().z() - b.length() / 2.0;
         this.brakeArea[ix] = b.length() * b.width() * 0.6752551984877126;
         this.brakeUpper[ix] = b.upper();
      }

      double sum = 0.0;
      double tc = 0.0;
      double cos = 0.0;

      for (int ix = 0; ix < this.n; ix++) {
         if (this.kind[ix] == 0 && this.body[ix] != F16Part.FUSELAGE.ordinal()) {
            double s = this.chord[ix] * this.width[ix];
            sum += s;
            tc += this.thickness[ix] * s;
            cos += this.cosSweep[ix] * s;
         }
      }

      tc /= sum;
      cos /= sum;
      this.parasite = new F16Aerodynamics.Drag(0.87 / cos - tc / (cos * cos) - 0.1077);
   }

   private static Vec3 lerp(Vec3 a, Vec3 b, double t) {
      return a.add(b.subtract(a).multiply(t));
   }

   private static void panel(List<F16Aerodynamics.Strip> out, F16Geometry.Surface s, int kind, int count) {
      Vec3 up = kind != 2 && kind != 3 ? Vec3.Y : Vec3.X;

      for (int i = 0; i < count; i++) {
         double e0 = Math.sin((Math.PI / 2) * i / count);
         double e1 = Math.sin((Math.PI / 2) * (i + 1) / count);
         double em = (e0 + e1) / 2.0;
         Vec3 le0 = lerp(s.rootLeading(), s.tipLeading(), e0);
         Vec3 te0 = lerp(s.rootTrailing(), s.tipTrailing(), e0);
         Vec3 le1 = lerp(s.rootLeading(), s.tipLeading(), e1);
         Vec3 te1 = lerp(s.rootTrailing(), s.tipTrailing(), e1);
         Vec3 lem = lerp(s.rootLeading(), s.tipLeading(), em);
         Vec3 tem = lerp(s.rootTrailing(), s.tipTrailing(), em);
         double thick = s.rootThickness() + (s.tipThickness() - s.rootThickness()) * em;
         out.add(strip(s.part(), kind, lerp(le0, te0, 0.25), lerp(le1, te1, 0.25), lem, tem, up, thick));
      }
   }

   private static void bridge(List<F16Aerodynamics.Strip> out, F16Part part, F16Geometry.Surface right, F16Geometry.Surface left, int count) {
      Vec3 qr = lerp(right.rootLeading(), right.rootTrailing(), 0.25);
      Vec3 ql = lerp(left.rootLeading(), left.rootTrailing(), 0.25);

      for (int i = 0; i < count; i++) {
         double t0 = (double)i / count;
         double t1 = (i + 1.0) / count;
         double tm = (t0 + t1) / 2.0;
         Vec3 le = lerp(right.rootLeading(), left.rootLeading(), tm);
         Vec3 te = lerp(right.rootTrailing(), left.rootTrailing(), tm);
         out.add(strip(part, 0, lerp(qr, ql, t0), lerp(qr, ql, t1), le, te, Vec3.Y, (right.rootThickness() + left.rootThickness()) / 2.0));
      }
   }

   private static F16Aerodynamics.Strip strip(F16Part part, int kind, Vec3 q0, Vec3 q1, Vec3 le, Vec3 te, Vec3 up, double thick) {
      Vec3 spanAxis = q1.subtract(q0).normalized();
      Vec3 normal = Vec3.Z.cross(spanAxis);
      if (normal.length() < 1.0E-9) {
         normal = up;
      }

      normal = normal.normalized();
      if (normal.dot(up) < 0.0) {
         normal = normal.multiply(-1.0);
      }

      Vec3 chordAxis = spanAxis.cross(normal);
      if (chordAxis.z() < 0.0) {
         chordAxis = chordAxis.multiply(-1.0);
      }

      chordAxis = chordAxis.normalized();
      Vec3 bound = normal.cross(new Vec3(0.0, 0.0, -1.0));
      Vec3 a = q0;
      Vec3 b = q1;
      if (q1.subtract(q0).dot(bound) < 0.0) {
         a = q1;
         b = q0;
      }

      Vec3 chordVector = le.subtract(te);
      double c = chordVector.dot(chordAxis);
      double inc = Math.atan2(chordVector.dot(normal), c);
      double streamChord = le.z() - te.z();
      Vec3 mid = le.add(te).multiply(0.5);
      double station = kind == 2 ? mid.y() : Math.abs(mid.x());
      int control = -1;
      int lef = -1;
      double controlChord = 0.0;
      List<F16Geometry.Control> controls = F16Geometry.CONTROLS;

      for (int k = 0; k < controls.size(); k++) {
         F16Geometry.Control ctl = controls.get(k);
         if (ctl.part() == part && !(station < ctl.spanFrom()) && !(station > ctl.spanTo())) {
            switch (ctl.kind()) {
               case LEF:
                  lef = k;
                  break;
               case STABILATOR:
                  control = k;
                  controlChord = 1.0;
                  break;
               case FLAPERON:
                  control = k;
                  controlChord = Math.max(0.1, Math.min(0.6, (ctl.hingeRoot().z() - te.z()) / streamChord));
                  break;
               case RUDDER:
                  control = k;
                  controlChord = 0.35;
            }
         }
      }

      double cosSweep = Math.sqrt(Math.max(0.0, 1.0 - spanAxis.z() * spanAxis.z()));
      double tc = Math.max(0.03, Math.min(0.1, thick / streamChord));
      return new F16Aerodynamics.Strip(
         part, kind, a, b, spanAxis, normal, chordAxis, c, b.subtract(a).length(), inc, tc, cosSweep, control, controlChord, lef, station
      );
   }

   private static Vec3 segment(Vec3 p, Vec3 a, Vec3 b, double core) {
      Vec3 r1 = p.subtract(a);
      Vec3 r2 = p.subtract(b);
      Vec3 r0 = b.subtract(a);
      Vec3 cross = r1.cross(r2);
      double l1 = r1.length();
      double l2 = r2.length();
      if (!(l1 < 1.0E-9) && !(l2 < 1.0E-9)) {
         double denominator = cross.dot(cross) + core * core * r0.dot(r0);
         if (denominator < 1.0E-18) {
            return Vec3.ZERO;
         } else {
            double k = r0.dot(r1.multiply(1.0 / l1).subtract(r2.multiply(1.0 / l2))) / ((Math.PI * 4) * denominator);
            return cross.multiply(k);
         }
      } else {
         return Vec3.ZERO;
      }
   }

   private static double[] invert(double[] m, int n) {
      double[] a = (double[])m.clone();
      double[] inv = new double[n * n];

      for (int i = 0; i < n; i++) {
         inv[i * n + i] = 1.0;
      }

      for (int c = 0; c < n; c++) {
         int pivot = c;

         for (int r = c + 1; r < n; r++) {
            if (Math.abs(a[r * n + c]) > Math.abs(a[pivot * n + c])) {
               pivot = r;
            }
         }

         if (Math.abs(a[pivot * n + c]) < 1.0E-12) {
            throw new IllegalStateException("Singular lifting-line system");
         }

         if (pivot != c) {
            for (int k = 0; k < n; k++) {
               double t = a[c * n + k];
               a[c * n + k] = a[pivot * n + k];
               a[pivot * n + k] = t;
               t = inv[c * n + k];
               inv[c * n + k] = inv[pivot * n + k];
               inv[pivot * n + k] = t;
            }
         }

         double d = 1.0 / a[c * n + c];

         for (int k = 0; k < n; k++) {
            a[c * n + k] = a[c * n + k] * d;
            inv[c * n + k] = inv[c * n + k] * d;
         }

         for (int rx = 0; rx < n; rx++) {
            if (rx != c) {
               double f = a[rx * n + c];
               if (f != 0.0) {
                  for (int k = 0; k < n; k++) {
                     a[rx * n + k] = a[rx * n + k] - f * a[c * n + k];
                     inv[rx * n + k] = inv[rx * n + k] - f * inv[c * n + k];
                  }
               }
            }
         }
      }

      return inv;
   }

   public int stripCount() {
      return this.n;
   }

   public double areaFactor(int strip) {
      return this.areaFactor[strip];
   }

   public double circulation(int strip) {
      return this.gamma[strip];
   }

   public void resetWake() {
      Arrays.fill(this.gamma, 0.0);
      Arrays.fill(this.lagged, 0.0);
   }

   public void updateFriction(double speed) {
      double v = Math.max(speed, 5.0);
      double mach = Math.max(0.2, v / this.speedOfSound);
      double compressibility = Math.pow(1.0 + 0.144 * mach * mach, 0.65);
      this.profileWing = this.profileTail = this.profileFin = 0.0;

      for (int i = 0; i < this.n; i++) {
         double re = v * this.chord[i] / 1.216931216931217 / this.kinematicViscosity;
         double cf = 0.455 / Math.pow(Math.log10(Math.max(100000.0, re)), 2.58) / compressibility;
         double t = this.thickness[i];
         double ff = (1.0 + 1.4999999999999998 * t + 100.0 * t * t * t * t) * 1.34 * Math.pow(Math.min(mach, 0.9), 0.18) * Math.pow(this.cosSweep[i], 0.28);
         double q = this.kind[i] == 0 ? 1.0 : 1.04;
         double plain = 2.0 * cf * ff * q;
         this.profile[i] = plain * 1.1;
         double dq = plain * this.chord[i] * this.width[i] * this.areaFactor[i];
         if (this.kind[i] == 0) {
            this.profileWing += dq;
         } else if (this.kind[i] == 1) {
            this.profileTail += dq;
         } else {
            this.profileFin += dq;
         }
      }

      this.parasite.update(speed, speed / this.speedOfSound, this.kinematicViscosity, this.density, this.pressure, this.intakeFlow);
      this.parasite.leakage = this.parasite.leakage + 0.1 * (this.profileWing + this.profileTail + this.profileFin);
   }

   public void slice(double dt) {
      for (int b = 0; b < BODIES; b++) {
         this.forceX[b] = this.forceY[b] = this.forceZ[b] = this.torqueX[b] = this.torqueY[b] = this.torqueZ[b] = 0.0;
      }

      double rho = this.density;
      double h16 = 16.0 * this.groundHeight / this.span;
      double ground = Double.isInfinite(this.groundHeight) ? 1.0 : Math.max(0.05, h16 * h16 / (1.0 + h16 * h16));

      for (int i = 0; i < this.n; i++) {
         double w = 0.0;
         int row = i * this.n;
         if (!this.wingRow[i]) {
            for (int j = 0; j < this.n; j++) {
               w += this.influence[row + j] * (this.wingRow[j] ? this.lagged[j] : this.gamma[j]);
            }
         } else {
            for (int j = 0; j < this.n; j++) {
               w += this.influence[row + j] * this.gamma[j];
            }

            w *= ground;
         }

         this.induced[i] = w;
      }

      double speedSum = 0.0;
      double chordSum = 0.0;
      List<F16Geometry.Control> controls = F16Geometry.CONTROLS;

      for (int i = 0; i < this.n; i++) {
         int b = this.body[i];
         double rx = this.px[i] - this.comX[b];
         double ry = this.py[i] - this.comY[b];
         double rz = this.pz[i] - this.comZ[b];
         double wx = this.omegaX[b];
         double wy = this.omegaY[b];
         double wz = this.omegaZ[b];
         double vx = this.velocityX[b] + wy * rz - wz * ry;
         double vy = this.velocityY[b] + wz * rx - wx * rz;
         double vz = this.velocityZ[b] + wx * ry - wy * rx;
         double ac = -(vx * this.cx[i] + vy * this.cy[i] + vz * this.cz[i]);
         double an0 = -(vx * this.nx[i] + vy * this.ny[i] + vz * this.nz[i]);
         double an = an0 + this.induced[i];
         double q2 = ac * ac + an * an;
         double speed = Math.sqrt(q2);
         speedSum += Math.sqrt(vx * vx + vy * vy + vz * vz) * this.chord[i];
         chordSum += this.chord[i] * this.chord[i];
         if (speed < 0.5) {
            this.target[i] = 0.0;
            this.alpha[i] = 0.0;
            this.lift[i] = 0.0;
            this.localDynamicPressure[i] = 0.0;
         } else {
            double flow = Math.atan2(an, -ac);
            double flowGeo = Math.atan2(an0, -ac);
            double a = flow + this.incidence[i];
            double ag = flowGeo + this.incidence[i];
            double shift = 0.0;
            double cm = 0.0;
            double extra = 0.0;
            double lef = 0.0;
            int k = this.control[i];
            if (k >= 0) {
               double delta = this.deflection[k];
               F16Geometry.Kind kd = controls.get(k).kind();
               if (kd == F16Geometry.Kind.STABILATOR) {
                  a += delta;
                  ag += delta;
               } else {
                  double deg = Math.toDegrees(Math.abs(delta));
                  double eta = kd == F16Geometry.Kind.RUDDER
                     ? 1.0 - 0.25 * Math.max(0.0, deg - 15.0) / 15.0
                     : (deg <= 12.0 ? 1.0 : Math.max(0.4, 1.0 - 0.5 * (deg - 12.0) / 18.0));
                  shift = -this.tau[i] * eta * delta;
                  cm = this.flapMoment[i] * eta * delta;
                  extra = 1.7 * Math.pow(this.controlChord[i], 1.38) * Math.sin(delta) * Math.sin(delta);
               }
            }

            if (this.lefControl[i] >= 0) {
               lef = this.deflection[this.lefControl[i]];
               extra += 0.002 * Math.abs(Math.sin(lef));
            }

            double mach = speed / this.speedOfSound;
            this.section[i].evaluate(a, ag, shift, cm, lef, mach, this.profile[i], extra, this.result);
            this.alpha[i] = a;
            this.lift[i] = this.result.cl;
            double q = 0.5 * rho * q2;
            this.localDynamicPressure[i] = q;
            this.target[i] = 0.5 * speed * this.chord[i] * this.result.cl;
            double qs = q * this.chord[i] * this.width[i] * this.areaFactor[i];
            double invSpeed = 1.0 / speed;
            double dc = ac * invSpeed;
            double dn = an * invSpeed;
            double ln = -dc;
            double fc = qs * (this.result.cl * dn + this.result.cd * dc);
            double fn = qs * (this.result.cl * ln + this.result.cd * dn);
            double fx = fc * this.cx[i] + fn * this.nx[i];
            double fy = fc * this.cy[i] + fn * this.ny[i];
            double fz = fc * this.cz[i] + fn * this.nz[i];
            double m = qs * this.chord[i] * this.result.cm;
            double mx = this.cy[i] * this.nz[i] - this.cz[i] * this.ny[i];
            double my = this.cz[i] * this.nx[i] - this.cx[i] * this.nz[i];
            double mz = this.cx[i] * this.ny[i] - this.cy[i] * this.nx[i];
            this.forceX[b] = this.forceX[b] + fx;
            this.forceY[b] = this.forceY[b] + fy;
            this.forceZ[b] = this.forceZ[b] + fz;
            this.torqueX[b] = this.torqueX[b] + (ry * fz - rz * fy + m * mx);
            this.torqueY[b] = this.torqueY[b] + (rz * fx - rx * fz + m * my);
            this.torqueZ[b] = this.torqueZ[b] + (rx * fy - ry * fx + m * mz);
         }
      }

      double travel = chordSum > 0.0 ? speedSum / Math.sqrt(chordSum * this.n) : 0.0;
      double meanChordLength = Math.sqrt(chordSum / this.n) / 1.216931216931217;
      double rate = Math.min(1.0, dt * travel / (2.0 * meanChordLength));

      for (int ix = 0; ix < this.n; ix++) {
         this.residual[ix] = this.target[ix] - this.gamma[ix];
      }

      for (int ix = 0; ix < this.n; ix++) {
         double s = 0.0;
         int row = ix * this.n;

         for (int j = 0; j < this.n; j++) {
            s += this.precondition[row + j] * this.residual[j];
         }

         this.gamma[ix] = this.gamma[ix] + rate * s;
      }

      double lagRate = Math.min(1.0, dt * travel / Math.max(1.0, this.tailLag));

      for (int kx = 0; kx < this.wingColumns.length; kx++) {
         int j = this.wingColumns[kx];
         this.lagged[j] = this.lagged[j] + (this.gamma[j] - this.lagged[j]) * lagRate;
      }

      this.strakes(rho);
      this.bodies(rho);
   }

   private void strakes(double rho) {
      int b = F16Part.FUSELAGE.ordinal();

      for (int i = 0; i < this.strakeArea.length; i++) {
         double rx = this.strakeX[i] - this.comX[b];
         double ry = this.strakeY[i] - this.comY[b];
         double rz = this.strakeZ[i] - this.comZ[b];
         double vx = this.velocityX[b] + this.omegaY[b] * rz - this.omegaZ[b] * ry;
         double vy = this.velocityY[b] + this.omegaZ[b] * rx - this.omegaX[b] * rz;
         double vz = this.velocityZ[b] + this.omegaX[b] * ry - this.omegaY[b] * rx;
         double v2 = vx * vx + vy * vy + vz * vz;
         if (!(v2 < 0.25)) {
            double v = Math.sqrt(v2);
            double a = Math.atan2(-vy, vz);
            double sa = Math.sin(a);
            double ca = Math.cos(a);
            double burst = Math.abs(a) > Math.PI / 2 ? 0.0 : 1.0 / (1.0 + Math.exp((Math.abs(a) - LEX_BURST) / Math.toRadians(4.0)));
            double mach = v / this.speedOfSound;
            double compress = mach < 1.0 ? 1.0 / Math.sqrt(1.0 - Math.min(mach * mach, 0.75)) : 1.0;
            double cn = burst * (0.6 * compress * sa * ca + Math.PI * sa * Math.abs(sa) * Math.abs(ca));
            double fy = 0.5 * rho * v2 * this.strakeArea[i] * cn;
            this.add(b, 0.0, fy, 0.0, rx, ry, rz);
         }
      }
   }

   private void bodies(double rho) {
      for (F16Geometry.Body d : this.bodyData) {
         if (d != null) {
            int b = d.part().ordinal();
            double vx = this.velocityX[b];
            double vy = this.velocityY[b];
            double vz = this.velocityZ[b];
            double v2 = vx * vx + vy * vy + vz * vz;
            double v = Math.sqrt(v2);
            if (!(v < 0.5)) {
               double wx = this.omegaX[b];
               double wy = this.omegaY[b];
               double wz = this.omegaZ[b];
               double pxr = d.planX() - this.comX[b];
               double pyr = d.centroid().y() - this.comY[b];
               double pzr = d.planZ() - this.comZ[b];
               double uy = vy + wz * pxr - wx * pzr;
               double ux1 = vx + wy * pzr - wz * pyr;
               double sxr = d.centroid().x() - this.comX[b];
               double syr = d.sideY() - this.comY[b];
               double szr = d.sideZ() - this.comZ[b];
               double ux = vx + wy * szr - wz * syr;
               double uy2 = vy + wz * sxr - wx * szr;
               double crossPlan = Math.hypot(ux1, uy);
               double crossSide = Math.hypot(ux, uy2);
               double k = 0.5 * rho * 0.65 * 1.2;
               double plan = d.planArea() - (d.part() == F16Part.FUSELAGE ? 2.0 * F16Geometry.STRAKES.get(0).area() : 0.0);
               this.add(b, 0.0, -k * plan * 0.6752551984877126 * uy * crossPlan, 0.0, pxr, pyr, pzr);
               this.add(b, -k * d.sideArea() * 0.6752551984877126 * ux * crossSide, 0.0, 0.0, sxr, syr, szr);
               if (d.part() == F16Part.FUSELAGE) {
                  double kv = -0.9 * rho * this.munkVolume * 0.6752551984877126 * vz;
                  this.torqueX[b] = this.torqueX[b] + kv * -vy;
                  this.torqueY[b] = this.torqueY[b] + kv * vx;
               }
            }
         }
      }

      F16Aerodynamics.Drag p = this.parasite;

      for (int e = 0; e < p.count; e++) {
         double area = p.area[e];
         if (area != 0.0) {
            int b = p.body[e];
            double rx = p.x[e] - this.comX[b];
            double ry = p.y[e] - this.comY[b];
            double rz = p.z[e] - this.comZ[b];
            double vx = this.velocityX[b] + this.omegaY[b] * rz - this.omegaZ[b] * ry;
            double vy = this.velocityY[b] + this.omegaZ[b] * rx - this.omegaX[b] * rz;
            double vz = this.velocityZ[b] + this.omegaX[b] * ry - this.omegaY[b] * rx;
            double v = Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (!(v < 0.5)) {
               double drag = 0.5 * rho * v * area;
               this.add(b, -drag * vx, -drag * vy, -drag * vz, rx, ry, rz);
            }
         }
      }

      if (this.speedbrake > 1.0E-4) {
         for (int i = 0; i < this.brakeArea.length; i++) {
            int b = F16Part.TAIL.ordinal();
            double rx = this.brakeX[i] - this.comX[b];
            double ry = this.brakeY[i] + (this.brakeUpper[i] ? 1 : -1) * 0.5 * Math.sin(this.speedbrake) * 0.5 - this.comY[b];
            double rz = this.brakeZ[i] - this.comZ[b];
            double vx = this.velocityX[b] + this.omegaY[b] * rz - this.omegaZ[b] * ry;
            double vy = this.velocityY[b] + this.omegaZ[b] * rx - this.omegaX[b] * rz;
            double vz = this.velocityZ[b] + this.omegaX[b] * ry - this.omegaY[b] * rx;
            double v = Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (!(v < 0.5)) {
               double s = Math.sin(this.speedbrake);
               double drag = 0.5 * rho * v * this.brakeArea[i] * 1.2 * s * s;
               this.add(b, -drag * vx, -drag * vy, -drag * vz, rx, ry, rz);
            }
         }
      }
   }

   private void add(int b, double fx, double fy, double fz, double rx, double ry, double rz) {
      this.forceX[b] = this.forceX[b] + fx;
      this.forceY[b] = this.forceY[b] + fy;
      this.forceZ[b] = this.forceZ[b] + fz;
      this.torqueX[b] = this.torqueX[b] + (ry * fz - rz * fy);
      this.torqueY[b] = this.torqueY[b] + (rz * fx - rx * fz);
      this.torqueZ[b] = this.torqueZ[b] + (rx * fy - ry * fx);
   }

   public double speedbrakeArea() {
      double s = 0.0;

      for (double a : this.brakeArea) {
         s += a;
      }

      return s;
   }

   public static final class Drag {
      public static final double LEAKAGE = 0.1;
      public static final double SPILL_K = 0.55;
      public static final double E_WD = 0.55;
      public static final double LEADING_EDGE_SWEEP = 40.0;
      private static final double S = 1.216931216931217;
      private static final double AREA = 0.6752551984877126;
      final int count;
      final int[] body;
      final double[] x;
      final double[] y;
      final double[] z;
      final double[] area;
      private final int components;
      private final int pylons;
      private final int intake;
      private final int wave;
      private final double[] wetted;
      private final double[] base;
      private final double[] length;
      private final double[] fineness;
      private final double[] pylonLength;
      private final double[] pylonHeight;
      private final double[] pylonThickness;
      private final double waveArea;
      private final double criticalMach;
      private final double intakeFace;
      public double fuselage;
      public double bases;
      public double pylonDrag;
      public double leakage;
      public double spillage;
      public double waveDrag;

      Drag(double criticalMach) {
         this.criticalMach = criticalMach;
         List<F16Geometry.DragComponent> list = F16Geometry.DRAG_COMPONENTS;
         this.components = list.size();
         this.pylons = F16Geometry.PYLONS.size();
         this.intake = this.components + this.pylons;
         this.wave = this.intake + 1;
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

         for (int k = 0; k < this.components; k++) {
            F16Geometry.DragComponent c = list.get(k);
            this.body[k] = c.part().ordinal();
            this.x[k] = c.centroid().x();
            this.y[k] = c.centroid().y();
            this.z[k] = c.centroid().z();
            this.wetted[k] = c.wettedArea() * 0.6752551984877126;
            this.base[k] = c.baseArea() * 0.6752551984877126;
            this.length[k] = c.length() / 1.216931216931217;
            this.fineness[k] = c.length() / Math.sqrt(4.0 * c.maxSection() / Math.PI);
         }

         this.pylonLength = new double[this.pylons];
         this.pylonHeight = new double[this.pylons];
         this.pylonThickness = new double[this.pylons];

         for (int k = 0; k < this.pylons; k++) {
            F16Geometry.Pylon p = F16Geometry.PYLONS.get(k);
            int e = this.components + k;
            this.body[e] = p.part().ordinal();
            this.x[e] = p.centre().x();
            this.y[e] = p.centre().y();
            this.z[e] = p.centre().z();
            this.pylonLength[k] = p.length() / 1.216931216931217;
            this.pylonHeight[k] = p.height() / 1.216931216931217;
            this.pylonThickness[k] = p.thickness() / 1.216931216931217;
         }

         this.body[this.intake] = F16Part.FUSELAGE.ordinal();
         this.x[this.intake] = F16Points.INTAKE.x();
         this.y[this.intake] = F16Points.INTAKE.y();
         this.z[this.intake] = F16Points.INTAKE.z();
         this.intakeFace = 0.6405470812854442;
         double section = 4.104471198487713;
         double total = 14.364756;
         this.waveArea = 7.775441817634738 * Math.pow(section / total, 2.0);
         F16Geometry.Body front = F16Geometry.BODIES.get(0);
         this.body[this.wave] = F16Part.FUSELAGE.ordinal();
         this.x[this.wave] = front.centroid().x();
         this.y[this.wave] = front.centroid().y();
         this.z[this.wave] = front.centroid().z();
      }

      static double skinFriction(double reynolds, double mach) {
         return 0.455 / Math.pow(Math.log10(Math.max(100000.0, reynolds)), 2.58) / Math.pow(1.0 + 0.144 * mach * mach, 0.65);
      }

      void update(double speed, double mach, double nu, double rho, double pressure, double flow) {
         double v = Math.max(speed, 5.0);
         double m = Math.max(0.05, mach);
         this.fuselage = this.bases = this.pylonDrag = 0.0;
         double baseCoefficient = m < 1.0 ? 0.139 + 0.419 * (m - 0.161) * (m - 0.161) : Math.max(0.139 + 0.294942899 / (m * m), 0.25 / (m * m));

         for (int k = 0; k < this.components; k++) {
            double f = this.fineness[k];
            double ff = 1.0 + 60.0 / (f * f * f) + f / 400.0;
            double friction = skinFriction(v * this.length[k] / nu, m) * ff * this.wetted[k];
            double b = baseCoefficient * this.base[k];
            this.fuselage += friction;
            this.bases += b;
            this.area[k] = (friction + b) * 1.1;
         }

         for (int k = 0; k < this.pylons; k++) {
            double l = this.pylonLength[k];
            double h = this.pylonHeight[k];
            double t = this.pylonThickness[k];
            double tc = t / l;
            double strut = 2.0 * skinFriction(v * l / nu, m) * (1.0 + 2.0 * tc + 60.0 * tc * tc * tc * tc) * l * h;
            double junction = Math.max(0.0, t * t * (0.75 * tc - 3.0E-4 / (tc * tc)));
            this.pylonDrag += strut + junction;
            this.area[this.components + k] = (strut + junction) * 1.1;
         }

         this.leakage = 0.1 * (this.fuselage + this.bases + this.pylonDrag);
         double qd = 0.5 * rho * v * v;
         this.area[this.intake] = m < 1.0 ? 0.55 * additiveDrag(flow, this.intakeFace, v, m, rho, pressure) / qd : 0.0;
         this.spillage = this.area[this.intake];
         double rise = m <= this.criticalMach ? 0.0 : Math.min(1.0, (m - this.criticalMach) / (1.05 - this.criticalMach));
         double supersonic = m <= 1.2 ? 1.0 : 1.0 - 0.386 * Math.pow(m - 1.2, 0.57) * (1.0 - Math.PI * Math.pow(40.0, 0.77) / 100.0);
         this.area[this.wave] = this.waveArea * rise * rise * rise * rise * supersonic;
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

   public record Strip(
      F16Part part,
      int kind,
      Vec3 a,
      Vec3 b,
      Vec3 span,
      Vec3 normal,
      Vec3 chordAxis,
      double chord,
      double width,
      double incidence,
      double thickness,
      double cosSweep,
      int control,
      double controlChord,
      int lef,
      double spanStation
   ) {
      public Vec3 middle() {
         return this.a.add(this.b).multiply(0.5);
      }

      public double area() {
         return this.chord * this.width;
      }
   }
}
