package ivf.aircraft.f16;

import ivf.aircraft.airframe.Material;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class F16Structure {
   public static final double SCALE = 1.216931216931217;
   public static final double DESIGN_MASS = 12020.0;
   public static final double LIMIT_LOAD_FACTOR = 9.0;
   public static final double SAFETY = 1.5;
   public static final double G = 9.80665;
   public static final double DIVE_SPEED = 411.5552;
   public static final double STAB_LIMIT_CL = 0.2;
   public static final double FIN_LIMIT_CL = 0.15;
   public static final double DAMPING_RATIO = 0.03;
   public static final double WING_MOMENT_SHARE = 0.6;
   public static final double[] TAIL_MODES = new double[]{12.0, 10.0, 22.0};
   public static final double MAX_HZ = 30.0;
   private static final int STATIONS = 24;
   public static final Material AL2024 = new Material("2024-T3", 2780.0, 7.31E10, 2.8E10, 4.83E8);
   public static final Material AL7075 = new Material("7075-T6", 2810.0, 7.17E10, 2.69E10, 5.72E8);
   public static final Material GRAPHITE_EPOXY = new Material("graphite-epoxy", 1600.0, 5.4E10, 2.1E10, 6.0E8);
   private static final double MIN_GAUGE = 0.0012;
   private static final double TAIL_GAUGE = 0.0025;
   private static final double BOX_FACTOR = 1.5;
   private static final double WING_LEADING = 6.0;
   private static final double LEF = 14.0;
   private static final double FLAPERON = 20.0;
   private static final double TAIL_EDGES = 12.0;
   private static final double RUDDER = 14.0;
   public static final double WING_ACTUATORS = 40.0;
   public static final List<F16Structure.Member> MEMBERS = members();

   private F16Structure() {
   }

   private static F16Geometry.Surface surface(F16Part part) {
      return F16Geometry.SURFACES.stream().filter(s -> s.part() == part).findFirst().orElseThrow();
   }

   private static Vec3 lerp(Vec3 a, Vec3 b, double t) {
      return a.add(b.subtract(a).multiply(t));
   }

   private static double bendingFrequency(double[] y, double[] stiffness, double[] mass) {
      int n = y.length;
      double[] shear = new double[n];
      double[] moment = new double[n];
      double[] slope = new double[n];
      double[] w = new double[n];

      for (int i = n - 2; i >= 0; i--) {
         double dy = y[i + 1] - y[i];
         shear[i] = shear[i + 1] + (mass[i] + mass[i + 1]) / 2.0 * 9.80665 * dy;
      }

      for (int i = n - 2; i >= 0; i--) {
         double dy = y[i + 1] - y[i];
         moment[i] = moment[i + 1] + (shear[i] + shear[i + 1]) / 2.0 * dy;
      }

      for (int i = 1; i < n; i++) {
         double dy = y[i] - y[i - 1];
         slope[i] = slope[i - 1] + (moment[i - 1] / stiffness[i - 1] + moment[i] / stiffness[i]) / 2.0 * dy;
         w[i] = w[i - 1] + (slope[i - 1] + slope[i]) / 2.0 * dy;
      }

      double a = 0.0;
      double b = 0.0;

      for (int i = 1; i < n; i++) {
         double dy = y[i] - y[i - 1];
         double m = (mass[i] + mass[i - 1]) / 2.0;
         double ww = (w[i] + w[i - 1]) / 2.0;
         a += m * ww * dy;
         b += m * ww * ww * dy;
      }

      return Math.sqrt(9.80665 * a / b) / (Math.PI * 2);
   }

   private static double torsionFrequency(double[] y, double[] gj, double[] polar) {
      int n = y.length;
      double[] torque = new double[n];
      double[] phi = new double[n];

      for (int i = n - 2; i >= 0; i--) {
         torque[i] = torque[i + 1] + (polar[i] + polar[i + 1]) / 2.0 * (y[i + 1] - y[i]);
      }

      for (int i = 1; i < n; i++) {
         phi[i] = phi[i - 1] + (torque[i - 1] / gj[i - 1] + torque[i] / gj[i]) / 2.0 * (y[i] - y[i - 1]);
      }

      double a = 0.0;
      double b = 0.0;

      for (int i = 1; i < n; i++) {
         double dy = y[i] - y[i - 1];
         double j = (polar[i] + polar[i - 1]) / 2.0;
         double p = (phi[i] + phi[i - 1]) / 2.0;
         a += j * p * dy;
         b += j * p * p * dy;
      }

      return Math.sqrt(a / b) / (Math.PI * 2);
   }

   private static F16Structure.Member lifting(F16Part part) {
      F16Geometry.Surface s = surface(part);
      boolean wing = part == F16Part.WING_LEFT || part == F16Part.WING_RIGHT;
      boolean finMember = part == F16Part.FIN;
      String side = finMember ? "fin" : part.name().toLowerCase().replace('_', '-');
      double front = wing ? 0.22 : 0.15;
      double rear = wing ? 0.72 : 0.65;
      Material skin = wing ? AL7075 : GRAPHITE_EPOXY;
      Material web = AL2024;
      Vec3 rl = s.rootLeading().multiply(0.8217391304347825);
      Vec3 rt = s.rootTrailing().multiply(0.8217391304347825);
      Vec3 tl = s.tipLeading().multiply(0.8217391304347825);
      Vec3 tt = s.tipTrailing().multiply(0.8217391304347825);
      double rootStation = finMember ? rl.y() : Math.abs(rl.x());
      double tipStation = finMember ? tl.y() : Math.abs(tl.x());
      double length = finMember ? tipStation - rootStation : Math.hypot(tl.x() - rl.x(), tl.y() - rl.y());
      double rootChord = rl.z() - rt.z();
      double tipChord = tl.z() - tt.z();
      double area = (rootChord + tipChord) / 2.0 * length;
      double total;
      double semi;
      double offset;
      if (wing) {
         total = 795662.5477499999;
         semi = tipStation;
         offset = rootStation;
      } else {
         double q = 103743.83062131202;
         total = 1.5 * q * area * (finMember ? 0.15 : 0.2);
         semi = length;
         offset = 0.0;
      }

      double l0 = 4.0 * total / (Math.PI * semi);
      F16Structure.Beam beam = new F16Structure.Beam();
      double[] chord = new double[25];
      double[] cover = new double[25];
      double[] boxMass = new double[25];

      for (int i = 0; i <= 24; i++) {
         double eta = i / 24.0;
         double y = eta * length;
         double c = rootChord + (tipChord - rootChord) * eta;
         double tc = Math.max(0.035, Math.min(0.06, (s.rootThickness() + (s.tipThickness() - s.rootThickness()) * eta) / 1.216931216931217 / c));
         double b = (rear - front) * c;
         double h = 0.85 * tc * c;
         double from = offset + y;
         double m = 0.0;
         double v = 0.0;
         int k = 200;

         for (int j = 0; j < k; j++) {
            double e0 = from + (semi - from) * j / k;
            double e1 = from + (semi - from) * (j + 1) / k;
            double em = (e0 + e1) / 2.0;
            double load = l0 * Math.sqrt(Math.max(0.0, 1.0 - em / semi * (em / semi))) * (e1 - e0);
            m += load * (em - from);
            v += load;
         }

         double gauge = wing ? 0.0012 : 0.0025;
         double stress = wing ? 3.8E8 : 0.6 * skin.strength();
         double t = Math.max(gauge, m / (stress * b * h));
         double tw = Math.max(0.0012, v / (4.6E8 * h));
         double e = skin.young();
         double gm = skin.shear();
         beam.y[i] = y;
         chord[i] = c;
         cover[i] = t;
         beam.ei[i] = e * b * t * h * h / 2.0;
         beam.eiPlane[i] = e * (t * b * b * b / 6.0 + h * tw * b * b / 2.0);
         beam.gj[i] = 4.0 * b * b * h * h * gm / (2.0 * b / t + 2.0 * h / tw);
         boxMass[i] = (skin.density() * 2.0 * b * t + web.density() * 2.0 * h * tw) * 1.5;
         double secondary = wing ? (6.0 * front + 14.0 * front) * c : 12.0 * c;
         beam.mass[i] = boxMass[i] + secondary;
      }

      ArrayList<F16Structure.Item> items = new ArrayList<>();

      for (F16Geometry.Control ctl : F16Geometry.CONTROLS) {
         if (ctl.part() == part && (ctl.kind() == F16Geometry.Kind.FLAPERON || ctl.kind() == F16Geometry.Kind.RUDDER)) {
            double from = ctl.spanFrom() / 1.216931216931217 - rootStation;
            double to = ctl.spanTo() / 1.216931216931217 - rootStation;
            double ctlChord = ctl.kind() == F16Geometry.Kind.FLAPERON
               ? (ctl.hingeRoot().z() - s.rootTrailing().z()) / 1.216931216931217
               : (ctl.hingeRoot().z() - s.rootTrailing().z() + ctl.hingeTip().z() - s.tipTrailing().z()) / 2.0 / 1.216931216931217;
            double density = ctl.kind() == F16Geometry.Kind.FLAPERON ? 20.0 : 14.0;
            double kg = ctl.kind() == F16Geometry.Kind.RUDDER ? density * 1.08 : density * Math.abs(ctlChord) * (to - from);
            if (ctl.kind() == F16Geometry.Kind.RUDDER) {
               ctlChord = 1.08 / (to - from);
            }

            for (int i = 0; i <= 24; i++) {
               if (beam.y[i] >= from && beam.y[i] <= to) {
                  beam.mass[i] = beam.mass[i] + density * Math.abs(ctlChord);
               }
            }

            Vec3 centre = Vec3.ZERO;
            double volume = 0.0;

            for (F16Geometry.Solid solid : F16Geometry.SOLIDS) {
               if (solid.object().equals(ctl.object())) {
                  double v = solid.shape().volume();
                  centre = centre.add(solid.shape().center().multiply(v));
                  volume += v;
               }
            }

            centre = centre.multiply(1.0 / volume);
            String prefix = ctl.kind() == F16Geometry.Kind.FLAPERON ? ctl.object().replace('_', '-') + "/" : "rudder/";
            items.add(
               new F16Structure.Item(
                  ctl.object(),
                  part,
                  kg,
                  centre,
                  new Vec3(0.3, 0.1, 0.3),
                  prefix,
                  ctl.kind() + ": " + density + " kg/m^2 x " + String.format(Locale.ROOT, "%.2f", Math.abs(ctlChord) * (to - from)) + " m^2"
               )
            );
         }
      }

      double structural = 0.0;

      for (int ix = 0; ix < 24; ix++) {
         double eta = (ix + 0.5) / 24.0;
         double dy = beam.y[ix + 1] - beam.y[ix];
         double box = (boxMass[ix] + boxMass[ix + 1]) / 2.0 * dy;
         Vec3 le = lerp(s.rootLeading(), s.tipLeading(), eta);
         Vec3 te = lerp(s.rootTrailing(), s.tipTrailing(), eta);
         double cModel = le.z() - te.z();
         double hModel = 0.034 * cModel;
         double segment = dy * 1.216931216931217;
         Vec3 sz = finMember ? new Vec3(hModel, segment, (rear - front) * cModel) : new Vec3(segment, hModel, (rear - front) * cModel);
         String target = wing ? side + "/" : (finMember ? "fin/" : side + "/");
         items.add(new F16Structure.Item(side + "/box/" + ix, part, box, lerp(le, te, (front + rear) / 2.0), sz, target, "box"));
         double c = (chord[ix] + chord[ix + 1]) / 2.0;
         if (wing) {
            items.add(
               new F16Structure.Item(side + "/leading/" + ix, part, 20.0 * front * c * dy, lerp(le, te, front / 2.0), sz, target, "leading edge and LEF")
            );
            structural += box + 20.0 * front * c * dy;
         } else {
            items.add(new F16Structure.Item(side + "/edges/" + ix, part, 12.0 * c * dy, lerp(le, te, 0.5), sz, target, "leading and trailing edges"));
            structural += box + 12.0 * c * dy;
         }
      }

      if (wing) {
         F16Geometry.Control flaperon = F16Geometry.CONTROLS
            .stream()
            .filter(cx -> cx.part() == part && cx.kind() == F16Geometry.Kind.FLAPERON)
            .findFirst()
            .orElseThrow();
         items.add(
            new F16Structure.Item(
               side + "/actuators",
               part,
               40.0,
               flaperon.pivot().add(new Vec3(0.0, 0.0, 0.4)),
               new Vec3(1.0, 0.1, 0.3),
               null,
               "flaperon ISA, LEF rotary drive and torque tubes (estimate)"
            )
         );
         int at = 12;
         beam.mass[at] = beam.mass[at] + 40.0 / (length / 24.0);
      }

      for (int ixx = 0; ixx <= 24; ixx++) {
         beam.polar[ixx] = beam.mass[ixx] * Math.pow(0.28 * chord[ixx], 2.0);
      }

      double bending = bendingFrequency(beam.y, beam.ei, beam.mass);
      double inPlane = bendingFrequency(beam.y, beam.eiPlane, beam.mass);
      double torsion = torsionFrequency(beam.y, beam.gj, beam.polar);
      Vec3 ra = lerp(s.rootLeading(), s.rootTrailing(), (front + rear) / 2.0);
      Vec3 ta = lerp(s.tipLeading(), s.tipTrailing(), (front + rear) / 2.0);
      Vec3 axisX = ta.subtract(ra).normalized();
      Vec3 up = finMember ? Vec3.X : Vec3.Y;
      Vec3 chordLine = s.rootLeading().subtract(s.rootTrailing()).normalized();
      Vec3 axisY = chordLine.cross(axisX).normalized();
      if (axisY.dot(up) < 0.0) {
         axisY = axisY.multiply(-1.0);
      }

      double modelLimit;
      double modelInPlane;
      if (wing) {
         double total0 = 530441.6984999999;
         double semiModel = Math.abs(s.tipLeading().x());
         double root = Math.abs(s.rootLeading().x());
         double lm = 4.0 * total0 / (Math.PI * semiModel);
         double m = 0.0;
         int k = 400;

         for (int j = 0; j < k; j++) {
            double e0 = root + (semiModel - root) * j / k;
            double e1 = root + (semiModel - root) * (j + 1) / k;
            double em = (e0 + e1) / 2.0;
            m += lm * Math.sqrt(1.0 - em / semiModel * (em / semiModel)) * (e1 - e0) * (em - root);
         }

         modelLimit = 0.6 * m;
         modelInPlane = 0.25 * modelLimit;
      } else {
         double q = 103743.83062131202;
         double lengthModel = length * 1.216931216931217;
         double areaModel = area * 1.216931216931217 * 1.216931216931217;
         double lim = q * areaModel * (finMember ? 0.15 : 0.2);
         modelLimit = lim * 4.0 * lengthModel / (Math.PI * 3);
         modelInPlane = 0.5 * modelLimit;
      }

      double controls = items.stream().filter(ixx -> !ixx.id().contains("/")).mapToDouble(F16Structure.Item::mass).sum();
      double cap = wing ? 30.0 : Double.POSITIVE_INFINITY;
      return new F16Structure.Member(
         part,
         Math.min(cap, bending),
         Math.min(cap, inPlane),
         Math.min(cap, torsion),
         beam.ei[0],
         beam.gj[0],
         cover[0],
         structural + controls,
         modelLimit,
         modelInPlane,
         ra,
         axisX,
         axisY,
         List.copyOf(items)
      );
   }

   private static F16Structure.Member tailCone(F16Structure.Member stabLeft, F16Structure.Member stabRight, F16Structure.Member finMember) {
      double cut = -2.9;
      double end = -6.2;
      double[] zs = new double[]{cut, -4.5, end};
      double[] halfWidth = new double[]{0.8, 0.7, 0.55};
      double[] halfHeight = new double[]{0.95, 0.75, 0.62};
      double[] centreY = new double[]{2.2, 2.45, 2.43};
      F16Structure.Beam beam = new F16Structure.Beam();
      double length = (cut - end) / 1.216931216931217;
      double q = 103743.83062131202;
      F16Geometry.Surface stab = surface(F16Part.STAB_LEFT);
      F16Geometry.Surface fin = surface(F16Part.FIN);
      double stabArea = (stab.rootLeading().z() - stab.rootTrailing().z() + (stab.tipLeading().z() - stab.tipTrailing().z()))
         / 2.0
         * (stab.tipLeading().x() - stab.rootLeading().x())
         / 1.4809215867416927;
      double finArea = (fin.rootLeading().z() - fin.rootTrailing().z() + (fin.tipLeading().z() - fin.tipTrailing().z()))
         / 2.0
         * (fin.tipLeading().y() - fin.rootLeading().y())
         / 1.4809215867416927;
      double stabUlt = 1.5 * q * stabArea * 0.2 * 2.0;
      double finUlt = 1.5 * q * finArea * 0.15;
      double stabZ = F16Geometry.control("stab_left").pivot().z() / 1.216931216931217;
      double finZ = lerp(fin.rootLeading(), fin.rootTrailing(), 0.4).z() / 1.216931216931217;
      double[] shell = new double[25];

      for (int i = 0; i <= 24; i++) {
         double y = length * i / 24.0;
         double zModel = cut - y * 1.216931216931217;
         double a = interp(zs, halfWidth, zModel) / 1.216931216931217;
         double b = interp(zs, halfHeight, zModel) / 1.216931216931217;
         double zReal = zModel / 1.216931216931217;
         double vertical = Math.max(0.0, zReal - stabZ) * stabUlt;
         double lateral = Math.max(0.0, zReal - finZ) * finUlt;
         double iv = Math.PI * b * b * (b + 3.0 * a) / 4.0;
         double il = Math.PI * a * a * (a + 3.0 * b) / 4.0;
         double t = Math.max(0.003, Math.max(vertical * b / (3.8E8 * iv), lateral * a / (3.8E8 * il)));
         double perimeter = Math.PI * (3.0 * (a + b) - Math.sqrt((3.0 * a + b) * (a + 3.0 * b)));
         double e = AL2024.young();
         double gm = AL2024.shear();
         beam.y[i] = y;
         beam.ei[i] = e * iv * t;
         beam.eiPlane[i] = e * il * t;
         beam.gj[i] = 4.0 * Math.pow(Math.PI * a * b, 2.0) * gm * t / perimeter;
         shell[i] = AL2024.density() * perimeter * t * 2.0;
         beam.mass[i] = shell[i];
         beam.polar[i] = shell[i] * (a * a + b * b) / 2.0;
      }

      int stabStation = (int)Math.round((cut / 1.216931216931217 - stabZ) / length * 24.0);
      int finStation = (int)Math.round((cut / 1.216931216931217 - finZ) / length * 24.0);
      beam.mass[Math.max(0, Math.min(24, stabStation))] += (stabLeft.structuralMass() + stabRight.structuralMass()) / (length / 24.0);
      beam.mass[Math.max(0, Math.min(24, finStation))] += finMember.structuralMass() / (length / 24.0);
      beam.polar[Math.max(0, Math.min(24, stabStation))] += (stabLeft.structuralMass() + stabRight.structuralMass())
         * Math.pow(1.1504347826086956, 2.0)
         / (length / 24.0);
      double bending = Math.min(TAIL_MODES[0], bendingFrequency(beam.y, beam.ei, beam.mass));
      double lateral = Math.min(TAIL_MODES[1], bendingFrequency(beam.y, beam.eiPlane, beam.mass));
      double torsion = Math.min(TAIL_MODES[2], torsionFrequency(beam.y, beam.gj, beam.polar));
      double structural = 0.0;

      for (int i = 0; i < 24; i++) {
         structural += (shell[i] + shell[i + 1]) / 2.0 * (beam.y[i + 1] - beam.y[i]);
      }

      ArrayList<F16Structure.Item> items = new ArrayList<>();
      items.add(
         new F16Structure.Item(
            "tail/shell", F16Part.TAIL, structural, new Vec3(0.0, 2.4, -4.5), Vec3.ZERO, "*", "2024-T3 skin, frames and stringers of the aft fuselage"
         )
      );
      Vec3 anchor = new Vec3(0.0, interp(zs, centreY, cut), cut);
      double modelLimit = stabUlt / 1.5 * 1.216931216931217 * 1.216931216931217 * (cut - stabZ * 1.216931216931217);
      double modelLateral = finUlt / 1.5 * 1.216931216931217 * 1.216931216931217 * (cut - finZ * 1.216931216931217);
      return new F16Structure.Member(
         F16Part.TAIL,
         bending,
         lateral,
         torsion,
         beam.ei[0],
         beam.gj[0],
         0.0,
         structural,
         modelLimit,
         modelLateral,
         anchor,
         new Vec3(0.0, 0.0, -1.0),
         Vec3.Y,
         List.copyOf(items)
      );
   }

   private static double interp(double[] zs, double[] values, double z) {
      if (z >= zs[0]) {
         return values[0];
      } else {
         for (int i = 0; i + 1 < zs.length; i++) {
            if (z <= zs[i] && z >= zs[i + 1]) {
               return values[i] + (values[i + 1] - values[i]) * (zs[i] - z) / (zs[i] - zs[i + 1]);
            }
         }

         return values[values.length - 1];
      }
   }

   private static List<F16Structure.Member> members() {
      F16Structure.Member wl = lifting(F16Part.WING_LEFT);
      F16Structure.Member wr = lifting(F16Part.WING_RIGHT);
      F16Structure.Member sl = lifting(F16Part.STAB_LEFT);
      F16Structure.Member sr = lifting(F16Part.STAB_RIGHT);
      F16Structure.Member f = lifting(F16Part.FIN);
      return List.of(tailCone(sl, sr, f), wl, wr, sl, sr, f);
   }

   public static F16Structure.Member member(F16Part part) {
      return MEMBERS.stream().filter(m -> m.part() == part).findFirst().orElseThrow();
   }

   public static F16Part partAt(double x, double y, double z) {
      double ax = Math.abs(x);
      if (ax >= 1.0 && y >= 1.6 && y <= 3.0 && z >= -2.6 && z <= 3.4) {
         return x > 0.0 ? F16Part.WING_LEFT : F16Part.WING_RIGHT;
      } else if (z <= -3.2 && ax >= 1.25 && y >= 1.8 && y <= 2.8) {
         return x > 0.0 ? F16Part.STAB_LEFT : F16Part.STAB_RIGHT;
      } else if (ax <= 0.2 && y >= 3.7 && z <= -2.3) {
         return F16Part.FIN;
      } else {
         return z < -2.9 ? F16Part.TAIL : F16Part.FUSELAGE;
      }
   }

   private static final class Beam {
      final double[] y = new double[25];
      final double[] ei = new double[25];
      final double[] eiPlane = new double[25];
      final double[] gj = new double[25];
      final double[] mass = new double[25];
      final double[] polar = new double[25];
   }

   public record Item(String id, F16Part part, double mass, Vec3 center, Vec3 size, String target, String note) {
   }

   public record Member(
      F16Part part,
      double bendingHz,
      double inPlaneHz,
      double torsionHz,
      double rootBendingStiffness,
      double rootTorsionStiffness,
      double rootCover,
      double structuralMass,
      double limitMoment,
      double limitInPlaneMoment,
      Vec3 anchor,
      Vec3 axisX,
      Vec3 axisY,
      List<F16Structure.Item> items
   ) {
   }
}
