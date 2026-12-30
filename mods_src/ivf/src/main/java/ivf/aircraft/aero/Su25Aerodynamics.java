package ivf.aircraft.aero;

import ivf.aircraft.airframe.Su25Geometry;
import ivf.aircraft.airframe.Su25Part;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Su25Aerodynamics {
   public static final int BODIES = Su25Part.values().length;
   private static final int WING_STRIPS = 10;
   private static final int STAB_STRIPS = 4;
   private static final int FIN_STRIPS = 5;
   private static final int CENTRE_STRIPS = 2;
   private static final double CORE = 0.1;
   private static final double WAKE = 2000.0;
   private static final double SLAT_FROM = 2.3;
   private static final double SLAT_TO = 8.4;
   private static final double BUILD_UP_CHORDS = 2.0;
   public static final double SCALE = 1.27;
   public static final double REAL_WING_AREA = 33.7;
   public final double wingAreaFactor;
   public static final double TAIL_AREA_FACTOR = 0.62000124000248;
   public static final double FIN_AREA_FACTOR = 0.62000124000248;
   public static final double BODY_AREA_FACTOR = 0.62000124000248;
   private static final double HINGE_ALPHA = -0.25;
   private static final double HINGE_DELTA_PLAIN = -0.55;
   private static final double HINGE_DELTA_RUDDER = -0.35;
   public final List<Strip> strips;
   private final int n;
   private final Section wing;
   private final Section stab;
   private final Section fin;
   private final Section[] section;
   private final int[] body;
   private final int[] control;
   private final int[] surfaceKind;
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
   private final boolean[] slatted;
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
   private final Su25Geometry.Body[] bodyData = new Su25Geometry.Body[BODIES];
   public final ParasiteDrag parasite;
   private final double[] brakeX;
   private final double[] brakeY;
   private final double[] brakeZ;
   private final int[] brakeBody;
   private final double brakePanelArea;
   public final double referenceArea;
   public final double span;
   public final double meanChord;
   public final double modelWingArea;
   private final double[] areaFactor;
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
   public final double[] deflection = new double[Su25Geometry.CONTROLS.size()];
   public double slat;
   public double airbrake;
   public double stabilizerTrim;
   public double density = 1.225;
   public double speedOfSound = 340.294;
   public double kinematicViscosity = 1.46E-5;
   public double groundHeight = Double.POSITIVE_INFINITY;
   public double pressure = 101325.0;
   public final double[] intakeFlow = new double[2];
   public final double[] forceX = new double[BODIES];
   public final double[] forceY = new double[BODIES];
   public final double[] forceZ = new double[BODIES];
   public final double[] torqueX = new double[BODIES];
   public final double[] torqueY = new double[BODIES];
   public final double[] torqueZ = new double[BODIES];
   public final double[] hingeMoment = new double[Su25Geometry.CONTROLS.size()];
   private final Section.Result result = new Section.Result();
   public static final double Q_WING = 1.0;
   public static final double Q_TAIL = 1.04;
   public double profileWing;
   public double profileTail;
   public double profileFin;

   public Su25Aerodynamics() {
      List<Su25Geometry.Surface> surfaces = Su25Geometry.SURFACES;
      this.wing = new Section(5.969026041820607, Math.toRadians(-1.5), -0.03, Math.toRadians(16.0), Math.toRadians(2.5), Math.toRadians(2.5), 1.218, 0.09, 0.87);
      this.stab = new Section(5.969026041820607, 0.0, 0.0, Math.toRadians(14.0), Math.toRadians(2.5), Math.toRadians(2.5), 1.1676000000000002, 0.08, 0.87);
      this.fin = new Section(5.969026041820607, 0.0, 0.0, Math.toRadians(14.0), Math.toRadians(2.5), Math.toRadians(2.5), 1.1352, 0.07, 0.87);
      ArrayList<Strip> list = new ArrayList<>();
      Su25Geometry.Surface wl = surface(Su25Part.WING_LEFT);
      Su25Geometry.Surface wr = surface(Su25Part.WING_RIGHT);
      Su25Geometry.Surface sl = surface(Su25Part.STAB_LEFT);
      Su25Geometry.Surface sr = surface(Su25Part.STAB_RIGHT);
      bridge(list, Su25Part.FUSELAGE, wr, wl, 2);
      panel(list, wl, 10);
      panel(list, wr, 10);
      bridge(list, Su25Part.TAIL, sr, sl, 1);
      panel(list, sl, 4);
      panel(list, sr, 4);
      panel(list, surface(Su25Part.FIN), 5);
      this.strips = List.copyOf(list);
      this.n = this.strips.size();
      this.body = new int[this.n];
      this.control = new int[this.n];
      this.surfaceKind = new int[this.n];
      this.section = new Section[this.n];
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
      this.slatted = new boolean[this.n];
      this.wingRow = new boolean[this.n];
      int wings = 0;

      for (int i = 0; i < this.n; i++) {
         Strip s = this.strips.get(i);
         Vec3 m = s.middle();
         this.body[i] = s.part().ordinal();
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
         this.slatted[i] = s.slat();
         this.tau[i] = s.control() < 0 ? 0.0 : Section.flapEffectiveness(s.controlChord());
         this.flapMoment[i] = s.control() < 0 ? 0.0 : Section.flapMoment(s.controlChord());
         boolean isWing = s.part() == Su25Part.WING_LEFT || s.part() == Su25Part.WING_RIGHT || s.part() == Su25Part.FUSELAGE;
         this.wingRow[i] = isWing;
         if (isWing) {
            wings++;
         }

         this.surfaceKind[i] = isWing ? 0 : (s.part() == Su25Part.FIN ? 2 : 1);
         this.section[i] = isWing ? this.wing : (s.part() == Su25Part.FIN ? this.fin : this.stab);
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
            Strip s = this.strips.get(j);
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
      double rootChord = wl.rootLeading().z() - wl.rootTrailing().z();
      double tipChord = wl.tipLeading().z() - wl.tipTrailing().z();
      double semi = wl.tipLeading().x();
      this.span = 2.0 * semi;
      double exposed = (rootChord + tipChord) / 2.0 * (semi - wl.rootLeading().x());
      this.modelWingArea = 2.0 * exposed + 2.0 * wl.rootLeading().x() * rootChord;
      this.referenceArea = 33.7;
      this.wingAreaFactor = 33.7 / this.modelWingArea;
      this.areaFactor = new double[this.n];

      for (int ix = 0; ix < this.n; ix++) {
         this.areaFactor[ix] = this.surfaceKind[ix] == 0 ? this.wingAreaFactor : (this.surfaceKind[ix] == 1 ? 0.62000124000248 : 0.62000124000248);
      }

      double lambda = tipChord / rootChord;
      this.meanChord = 0.6666666666666666 * rootChord * (1.0 + lambda + lambda * lambda) / (1.0 + lambda);
      double exposedSpan = semi - wl.rootLeading().x();
      double yMac = exposedSpan / 6.0 * (1.0 + 2.0 * lambda) / (1.0 + lambda);
      this.macLeadingZ = wl.rootLeading().z() + (wl.tipLeading().z() - wl.rootLeading().z()) * yMac / exposedSpan;
      double wingQuarter = wl.rootLeading().z() - 0.25 * rootChord;
      double tailQuarter = sl.rootLeading().z() - 0.25 * (sl.rootLeading().z() - sl.rootTrailing().z());
      this.tailLag = (wingQuarter - tailQuarter) / 1.27;

      for (Su25Geometry.Body b : Su25Geometry.BODIES) {
         this.bodyData[b.part().ordinal()] = b;
      }

      this.brakeX = new double[2];
      this.brakeY = new double[2];
      this.brakeZ = new double[2];
      this.brakeBody = new int[2];
      double area = 0.0;

      for (int side = 0; side < 2; side++) {
         Su25Part part = side == 0 ? Su25Part.WING_LEFT : Su25Part.WING_RIGHT;
         double lo = Double.POSITIVE_INFINITY;
         double hi = Double.NEGATIVE_INFINITY;
         double longest = 0.0;
         double podWidth = 0.0;
         double podX = 0.0;
         double podY = 0.0;

         for (Su25Geometry.Solid solid : Su25Geometry.SOLIDS) {
            if (solid.part() == part && solid.id().contains("/pod/")) {
               double front = Double.NEGATIVE_INFINITY;
               double rear = Double.POSITIVE_INFINITY;
               double minX = Double.POSITIVE_INFINITY;
               double maxX = Double.NEGATIVE_INFINITY;
               double y = 0.0;

               for (Vec3 v : solid.shape().vertices()) {
                  rear = Math.min(rear, v.z());
                  front = Math.max(front, v.z());
                  minX = Math.min(minX, Math.abs(v.x()));
                  maxX = Math.max(maxX, Math.abs(v.x()));
                  y += v.y();
               }

               lo = Math.min(lo, rear);
               hi = Math.max(hi, front);
               if (front - rear > longest) {
                  longest = front - rear;
                  podWidth = maxX - minX;
                  podX = (minX + maxX) / 2.0;
                  podY = y / solid.shape().vertices().size();
               }
            }
         }

         double length = (hi - lo) / 2.0;
         area = length * podWidth;
         this.brakeX[side] = (side == 0 ? 1 : -1) * podX;
         this.brakeY[side] = podY;
         this.brakeZ[side] = lo + length / 2.0;
         this.brakeBody[side] = part.ordinal();
      }

      this.brakePanelArea = area * 0.62000124000248;
      double sum = 0.0;
      double tc = 0.0;
      double cos = 0.0;

      for (int ix = 0; ix < this.n; ix++) {
         if (this.surfaceKind[ix] == 0 && this.body[ix] != Su25Part.FUSELAGE.ordinal()) {
            double s = this.chord[ix] * this.width[ix];
            sum += s;
            tc += this.thickness[ix] * s;
            cos += this.cosSweep[ix] * s;
         }
      }

      tc /= sum;
      cos /= sum;
      this.parasite = new ParasiteDrag(0.87 / cos - tc / (cos * cos) - 0.1077);
   }

   private static Su25Geometry.Surface surface(Su25Part part) {
      return Su25Geometry.SURFACES.stream().filter(s -> s.part() == part).findFirst().orElseThrow();
   }

   private static Vec3 lerp(Vec3 a, Vec3 b, double t) {
      return a.add(b.subtract(a).multiply(t));
   }

   private static void panel(List<Strip> out, Su25Geometry.Surface s, int count) {
      boolean finSurface = s.part() == Su25Part.FIN;
      Vec3 up = finSurface ? Vec3.X : Vec3.Y;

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
         out.add(strip(s.part(), lerp(le0, te0, 0.25), lerp(le1, te1, 0.25), lem, tem, up, thick));
      }
   }

   private static void bridge(List<Strip> out, Su25Part part, Su25Geometry.Surface right, Su25Geometry.Surface left, int count) {
      Vec3 qr = lerp(right.rootLeading(), right.rootTrailing(), 0.25);
      Vec3 ql = lerp(left.rootLeading(), left.rootTrailing(), 0.25);

      for (int i = 0; i < count; i++) {
         double t0 = (double)i / count;
         double t1 = (i + 1.0) / count;
         double tm = (t0 + t1) / 2.0;
         Vec3 le = lerp(right.rootLeading(), left.rootLeading(), tm);
         Vec3 te = lerp(right.rootTrailing(), left.rootTrailing(), tm);
         out.add(strip(part, lerp(qr, ql, t0), lerp(qr, ql, t1), le, te, Vec3.Y, (right.rootThickness() + left.rootThickness()) / 2.0));
      }
   }

   private static Strip strip(Su25Part part, Vec3 q0, Vec3 q1, Vec3 le, Vec3 te, Vec3 up, double thick) {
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
      double station = part == Su25Part.FIN ? le.add(te).multiply(0.5).y() : Math.abs(le.add(te).multiply(0.5).x());
      int control = -1;
      double controlChord = 0.0;
      List<Su25Geometry.Control> controls = Su25Geometry.CONTROLS;

      for (int k = 0; k < controls.size(); k++) {
         Su25Geometry.Control ctl = controls.get(k);
         if (ctl.part() == part && station >= ctl.spanFrom() && station <= ctl.spanTo()) {
            control = k;
            controlChord = Math.max(0.1, Math.min(0.45, (ctl.hingeZ() - te.z()) / streamChord));
         }
      }

      boolean slat = (part == Su25Part.WING_LEFT || part == Su25Part.WING_RIGHT) && station >= 2.3 && station <= 8.4;
      double cosSweep = Math.sqrt(Math.max(0.0, 1.0 - spanAxis.z() * spanAxis.z()));
      double tc = Math.max(0.05, Math.min(0.12, thick / streamChord));
      return new Strip(part, a, b, spanAxis, normal, chordAxis, c, b.subtract(a).length(), inc, tc, cosSweep, control, controlChord, slat, station);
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
         double re = v * this.chord[i] / 1.27 / this.kinematicViscosity;
         double cf = 0.455 / Math.pow(Math.log10(re), 2.58) / compressibility;
         double t = this.thickness[i];
         double ff = (1.0 + 2.0 * t + 100.0 * t * t * t * t) * 1.34 * Math.pow(mach, 0.18) * Math.pow(this.cosSweep[i], 0.28);
         double q = this.surfaceKind[i] == 0 ? 1.0 : 1.04;
         double plain = 2.0 * cf * ff * q;
         this.profile[i] = plain * 1.15;
         double dq = plain * this.chord[i] * this.width[i] * this.areaFactor[i];
         if (this.surfaceKind[i] == 0) {
            this.profileWing += dq;
         } else if (this.surfaceKind[i] == 1) {
            this.profileTail += dq;
         } else {
            this.profileFin += dq;
         }
      }

      this.parasite.update(speed, speed / this.speedOfSound, this.kinematicViscosity, this.density, this.pressure, this.intakeFlow[0], this.intakeFlow[1]);
      this.parasite.leakage = this.parasite.leakage + 0.15 * (this.profileWing + this.profileTail + this.profileFin);
   }

   public void slice(double dt) {
      for (int b = 0; b < BODIES; b++) {
         this.forceX[b] = this.forceY[b] = this.forceZ[b] = this.torqueX[b] = this.torqueY[b] = this.torqueZ[b] = 0.0;
      }

      Arrays.fill(this.hingeMoment, 0.0);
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
         double an = -(vx * this.nx[i] + vy * this.ny[i] + vz * this.nz[i]) + this.induced[i];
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
            double a = flow + this.incidence[i];
            double shift = 0.0;
            double cm = 0.0;
            double brkUp = 0.0;
            double brkDown = 0.0;
            double extra = 0.0;
            double delta = 0.0;
            int k = this.control[i];
            if (k >= 0) {
               delta = this.deflection[k];
               Su25Geometry.Kind kind = Su25Geometry.CONTROLS.get(k).kind();
               boolean slotted = kind == Su25Geometry.Kind.FLAP;
               double ad = Math.abs(delta);
               double deg = Math.toDegrees(ad);
               double eta = slotted
                  ? (deg <= 10.0 ? 1.0 : Math.max(0.62, 1.0 - 0.35 * (deg - 10.0) / 30.0))
                  : (deg <= 12.0 ? 1.0 : Math.max(0.4, 1.0 - 0.5 * (deg - 12.0) / 18.0));
               double extension = slotted ? 1.0 + 0.12 * Math.min(1.0, deg / 40.0) : 1.0;
               shift = -this.tau[i] * eta * delta * extension;
               cm = this.flapMoment[i] * eta * delta * extension;
               double k2 = slotted ? 0.8 : 0.5;
               brkUp = -k2 * shift;
               brkDown = k2 * shift;
               double e = this.controlChord[i];
               extra = 1.7 * Math.pow(e, 1.38) * Math.sin(delta) * Math.sin(delta);
            }

            if (this.surfaceKind[i] == 1) {
               a += this.stabilizerTrim;
            }

            if (this.slatted[i] && this.slat > 0.0) {
               brkUp += 0.45 * this.slat;
               extra += 0.0025;
            }

            double mach = speed / this.speedOfSound;
            this.section[i].evaluate(a, shift, cm, brkUp, brkDown, mach, this.cosSweep[i], this.profile[i], extra, this.result);
            this.alpha[i] = a;
            this.lift[i] = this.result.cl;
            double q = 0.5 * rho * q2;
            this.localDynamicPressure[i] = q;
            this.target[i] = 0.5 * speed * this.chord[i] * this.result.cl;
            double area = this.chord[i] * this.width[i] * this.areaFactor[i];
            double qs = q * area;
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
            if (k >= 0) {
               double e = this.controlChord[i];
               double flapChord = e * this.chord[i];
               double hinge = q
                  * flapChord
                  * flapChord
                  * this.width[i]
                  * this.areaFactor[i]
                  * (-0.25 * Math.sin(flow + this.incidence[i]) + (Su25Geometry.CONTROLS.get(k).kind() == Su25Geometry.Kind.RUDDER ? -0.35 : -0.55) * delta);
               this.hingeMoment[k] = this.hingeMoment[k] + hinge;
            }
         }
      }

      double travel = chordSum > 0.0 ? speedSum / Math.sqrt(chordSum * this.n) : 0.0;
      double meanChordLength = Math.sqrt(chordSum / this.n) / 1.27;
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

      this.bodies(rho);
   }

   private void bodies(double rho) {
      for (Su25Geometry.Body d : this.bodyData) {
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
               this.add(b, 0.0, -k * d.planArea() * 0.62000124000248 * uy * crossPlan, 0.0, pxr, pyr, pzr);
               this.add(b, -k * d.sideArea() * 0.62000124000248 * ux * crossSide, 0.0, 0.0, sxr, syr, szr);
               if (d.part() == Su25Part.FUSELAGE) {
                  double kv = -0.9 * rho * d.volume() * 0.62000124000248 * vz;
                  this.torqueX[b] = this.torqueX[b] + kv * -vy;
                  this.torqueY[b] = this.torqueY[b] + kv * vx;
               }
            }
         }
      }

      ParasiteDrag p = this.parasite;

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

      if (this.airbrake > 1.0E-4) {
         for (int side = 0; side < 2; side++) {
            int b = this.brakeBody[side];
            double rx = this.brakeX[side] - this.comX[b];
            double ry = this.brakeY[side] - this.comY[b];
            double rz = this.brakeZ[side] - this.comZ[b];
            double vx = this.velocityX[b] + this.omegaY[b] * rz - this.omegaZ[b] * ry;
            double vy = this.velocityY[b] + this.omegaZ[b] * rx - this.omegaX[b] * rz;
            double vz = this.velocityZ[b] + this.omegaX[b] * ry - this.omegaY[b] * rx;
            double v = Math.sqrt(vx * vx + vy * vy + vz * vz);
            if (!(v < 0.5)) {
               double s = Math.sin(this.airbrake);
               double drag = 0.5 * rho * v * 2.0 * this.brakePanelArea * 1.2 * s * s;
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

   public double airbrakePanelArea() {
      return this.brakePanelArea;
   }
}
