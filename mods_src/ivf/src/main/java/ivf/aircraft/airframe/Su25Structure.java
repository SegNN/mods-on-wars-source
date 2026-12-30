package ivf.aircraft.airframe;

import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Su25Structure {
   public static final double SCALE = 1.27;
   public static final double DESIGN_MASS = 14600.0;
   public static final double LIMIT_LOAD_FACTOR = 6.5;
   public static final double SAFETY = 1.5;
   public static final double G = 9.80665;
   public static final double DIVE_SPEED = 291.6666666666667;
   public static final double STAB_LIMIT_CL = 0.35;
   public static final double FIN_LIMIT_CL = 0.3;
   public static final double DAMPING_RATIO = 0.03;
   private static final int STATIONS = 24;
   private static final double MIN_GAUGE = 0.001;
   private static final double TAIL_GAUGE = 0.0015;
   private static final double BOX_FACTOR = 1.4;
   private static final double WING_LEADING = 7.0;
   private static final double WING_TRAILING = 4.0;
   private static final double FLAP = 25.0;
   private static final double AILERON = 15.0;
   private static final double TAIL_EDGES = 8.0;
   private static final double TAIL_CONTROL = 15.0;
   public static final double POD = 35.0;
   public static final double WING_CONTROLS = 45.0;
   public static final List<Su25Structure.Member> MEMBERS = members();

   private Su25Structure() {
   }

   private static Su25Geometry.Surface surface(Su25Part part) {
      return Su25Geometry.SURFACES.stream().filter(s -> s.part() == part).findFirst().orElseThrow();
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

   private static Su25Structure.Member lifting(Su25Part part) {
      Su25Geometry.Surface s = surface(part);
      boolean wing = part == Su25Part.WING_LEFT || part == Su25Part.WING_RIGHT;
      boolean finMember = part == Su25Part.FIN;
      String side = part == Su25Part.FIN ? "fin" : part.name().toLowerCase().replace('_', '-');
      double front = wing ? 0.15 : 0.12;
      double rear = wing ? 0.68 : 0.62;
      Vec3 rl = s.rootLeading().multiply(0.7874015748031495);
      Vec3 rt = s.rootTrailing().multiply(0.7874015748031495);
      Vec3 tl = s.tipLeading().multiply(0.7874015748031495);
      Vec3 tt = s.tipTrailing().multiply(0.7874015748031495);
      double rootStation = finMember ? rl.y() : Math.abs(rl.x());
      double tipStation = finMember ? tl.y() : Math.abs(tl.x());
      double length = tipStation - rootStation;
      double rootChord = rl.z() - rt.z();
      double tipChord = tl.z() - tt.z();
      double area = (rootChord + tipChord) / 2.0 * length;
      double total;
      double semi;
      double offset;
      if (wing) {
         total = 697988.31375;
         semi = tipStation;
         offset = rootStation;
      } else {
         double q = 52105.03472222223;
         total = 1.5 * q * area * (finMember ? 0.3 : 0.35);
         semi = length;
         offset = 0.0;
      }

      double l0 = 4.0 * total / (Math.PI * semi);
      Su25Structure.Beam beam = new Su25Structure.Beam();
      beam.length = length;
      double[] chord = new double[25];
      double[] cover = new double[25];
      double[] web = new double[25];
      double[] boxMass = new double[25];
      double rootMoment = 0.0;

      for (int i = 0; i <= 24; i++) {
         double eta = i / 24.0;
         double y = eta * length;
         double c = rootChord + (tipChord - rootChord) * eta;
         double tc = Math.max(0.06, Math.min(0.12, (s.rootThickness() + (s.tipThickness() - s.rootThickness()) * eta) / 1.27 / c));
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

         if (i == 0) {
            ;
         }

         double gauge = wing ? 0.001 : 0.0015;
         double t = Math.max(gauge, m / (3.8E8 * b * h));
         double tw = Math.max(0.001, v / (4.6E8 * h));
         double e = Material.D16T.young();
         double gm = Material.D16T.shear();
         beam.y[i] = y;
         chord[i] = c;
         cover[i] = t;
         web[i] = tw;
         beam.ei[i] = e * b * t * h * h / 2.0;
         beam.eiPlane[i] = e * (t * b * b * b / 6.0 + h * tw * b * b / 2.0);
         beam.gj[i] = 4.0 * b * b * h * h * gm / (2.0 * b / t + 2.0 * h / tw);
         double rho = (Material.D16T.density() + Material.V95T1.density()) / 2.0;
         boxMass[i] = rho * (2.0 * b * t + 2.0 * h * tw) * 1.4;
         double secondary = wing ? 11.0 * c : 8.0 * c;
         beam.mass[i] = boxMass[i] + secondary;
      }

      ArrayList<Su25Structure.Item> items = new ArrayList<>();

      for (Su25Geometry.Control ctl : Su25Geometry.CONTROLS) {
         if (ctl.part() == part) {
            double from = ctl.spanFrom() / 1.27 - rootStation;
            double to = ctl.spanTo() / 1.27 - rootStation;
            double ctlChord = (ctl.hingeZ() - ctl.trailingZ()) / 1.27;

            double density = switch (ctl.kind()) {
               case FLAP -> 25.0;
               case AILERON -> 15.0;
               default -> 15.0;
            };
            double kg = density * ctlChord * (to - from);

            for (int i = 0; i <= 24; i++) {
               if (beam.y[i] >= from && beam.y[i] <= to) {
                  beam.mass[i] = beam.mass[i] + density * ctlChord;
               }
            }

            Vec3 centre = Vec3.ZERO;
            double volume = 0.0;

            for (Su25Geometry.Solid solid : Su25Geometry.SOLIDS) {
               if (solid.object().equals(ctl.object())) {
                  double v = solid.shape().volume();
                  centre = centre.add(solid.shape().center().multiply(v));
                  volume += v;
               }
            }

            centre = centre.multiply(1.0 / volume);
            items.add(
               new Su25Structure.Item(
                  ctl.object(),
                  part,
                  kg,
                  centre,
                  new Vec3(0.3, 0.1, 0.3),
                  ctl.object() + "/",
                  ctl.kind() + ": " + density + " kg/m^2 x " + String.format(Locale.ROOT, "%.2f", ctlChord * (to - from)) + " m^2"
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
         double hModel = 0.0765 * cModel;
         double segment = dy * 1.27;
         Vec3 sz = finMember ? new Vec3(hModel, segment, (rear - front) * cModel) : new Vec3(segment, hModel, (rear - front) * cModel);
         items.add(new Su25Structure.Item(side + "/box/" + ix, part, box, lerp(le, te, (front + rear) / 2.0), sz, null, "box"));
         double c = (chord[ix] + chord[ix + 1]) / 2.0;
         if (wing) {
            items.add(new Su25Structure.Item(side + "/leading/" + ix, part, 7.0 * c * dy, lerp(le, te, 0.07), sz, null, "leading edge and slats"));
            items.add(new Su25Structure.Item(side + "/trailing/" + ix, part, 4.0 * c * dy, lerp(le, te, 0.75), sz, null, "fixed trailing edge"));
            structural += box + 11.0 * c * dy;
         } else {
            items.add(new Su25Structure.Item(side + "/edges/" + ix, part, 8.0 * c * dy, lerp(le, te, 0.5), sz, side + "/", "leading and trailing edges"));
            structural += box + 8.0 * c * dy;
         }
      }

      if (wing) {
         String pod = (part == Su25Part.WING_LEFT ? "wing-left" : "wing-right") + "/pod/";
         Vec3 podCentre = Vec3.ZERO;
         double v = 0.0;

         for (Su25Geometry.Solid solidx : Su25Geometry.SOLIDS) {
            if (solidx.id().startsWith(pod)) {
               podCentre = podCentre.add(solidx.shape().center().multiply(solidx.shape().volume()));
               v += solidx.shape().volume();
            }
         }

         podCentre = podCentre.multiply(1.0 / v);
         items.add(new Su25Structure.Item(side + "/pod", part, 35.0, podCentre, new Vec3(0.5, 0.3, 2.0), pod, "wingtip pod with split airbrakes"));
         beam.mass[24] = beam.mass[24] + 35.0 / (length / 24.0);
         Su25Geometry.Control aileron = Su25Geometry.CONTROLS
            .stream()
            .filter(c -> c.part() == part && c.kind() == Su25Geometry.Kind.AILERON)
            .findFirst()
            .orElseThrow();
         double x = Math.copySign(aileron.spanFrom(), s.rootLeading().x());
         items.add(
            new Su25Structure.Item(
               side + "/controls",
               part,
               45.0,
               new Vec3(x, 1.5, aileron.hingeZ() + 0.3),
               new Vec3(1.0, 0.2, 0.4),
               null,
               "aileron booster, flap drive share, control runs"
            )
         );
         int at = (int)Math.round((aileron.spanFrom() / 1.27 - rootStation) / length * 24.0);
         beam.mass[Math.min(24, at)] += 45.0 / (length / 24.0);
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
         double total0 = 465325.5425;
         double semiModel = s.tipLeading().x() * Math.signum(s.tipLeading().x());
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

         modelLimit = m;
         modelInPlane = 0.25 * m;
      } else {
         double q = 52105.03472222223;
         double lengthModel = length * 1.27;
         double areaModel = area * 1.27 * 1.27;
         double lim = q * areaModel * (finMember ? 0.3 : 0.35);
         modelLimit = lim * 4.0 * lengthModel / (Math.PI * 3);
         modelInPlane = 0.5 * modelLimit;
      }

      return new Su25Structure.Member(
         part,
         bending,
         inPlane,
         torsion,
         beam.ei[0],
         beam.gj[0],
         cover[0],
         structural + items.stream().filter(ixx -> ixx.id().matches("w[0-9]")).mapToDouble(Su25Structure.Item::mass).sum(),
         modelLimit,
         modelInPlane,
         ra,
         axisX,
         axisY,
         List.copyOf(items)
      );
   }

   private static Su25Structure.Member tailCone(Su25Structure.Member stabLeft, Su25Structure.Member stabRight, Su25Structure.Member finMember) {
      double cut = -4.9;
      double end = -9.6;
      double[] zs = new double[]{cut, -8.5, end};
      double[] halfWidth = new double[]{0.5, 0.3175, 0.3175};
      double[] halfHeight = new double[]{0.845, 0.336, 0.218};
      double[] centreY = new double[]{1.505, 1.852, 2.05};
      Su25Structure.Beam beam = new Su25Structure.Beam();
      double length = (cut - end) / 1.27;
      beam.length = length;
      double q = 52105.03472222223;
      Vec3 stabLoad = Vec3.ZERO;
      Su25Geometry.Surface stab = surface(Su25Part.STAB_LEFT);
      Su25Geometry.Surface fin = surface(Su25Part.FIN);
      double stabArea = (stab.rootLeading().z() - stab.rootTrailing().z() + (stab.tipLeading().z() - stab.tipTrailing().z()))
         / 2.0
         * (stab.tipLeading().x() - stab.rootLeading().x())
         / 1.6129;
      double finArea = (fin.rootLeading().z() - fin.rootTrailing().z() + (fin.tipLeading().z() - fin.tipTrailing().z()))
         / 2.0
         * (fin.tipLeading().y() - fin.rootLeading().y())
         / 1.6129;
      double stabUlt = 1.5 * q * stabArea * 0.35 * 2.0;
      double finUlt = 1.5 * q * finArea * 0.3;
      double stabZ = lerp(stab.rootLeading(), stab.rootTrailing(), 0.4).z() / 1.27;
      double finZ = lerp(fin.rootLeading(), fin.rootTrailing(), 0.4).z() / 1.27 - 0.5;
      double[] shell = new double[25];
      double rootMoment = 0.0;

      for (int i = 0; i <= 24; i++) {
         double y = length * i / 24.0;
         double zModel = cut - y * 1.27;
         double a = interp(zs, halfWidth, zModel) / 1.27;
         double b = interp(zs, halfHeight, zModel) / 1.27;
         double zReal = zModel / 1.27;
         double vertical = Math.max(0.0, zReal - stabZ) * stabUlt;
         double lateral = Math.max(0.0, zReal - finZ) * finUlt;
         if (i == 0) {
            ;
         }

         double iv = Math.PI * b * b * (b + 3.0 * a) / 4.0;
         double il = Math.PI * a * a * (a + 3.0 * b) / 4.0;
         double t = Math.max(0.002, Math.max(vertical * b / (3.8E8 * iv), lateral * a / (3.8E8 * il)));
         double perimeter = Math.PI * (3.0 * (a + b) - Math.sqrt((3.0 * a + b) * (a + 3.0 * b)));
         double e = Material.D16T.young();
         double gm = Material.D16T.shear();
         beam.y[i] = y;
         beam.ei[i] = e * iv * t;
         beam.eiPlane[i] = e * il * t;
         beam.gj[i] = 4.0 * Math.pow(Math.PI * a * b, 2.0) * gm * t / perimeter;
         shell[i] = Material.D16T.density() * perimeter * t * 1.6;
         beam.mass[i] = shell[i];
         beam.polar[i] = shell[i] * (a * a + b * b) / 2.0;
      }

      double carried = stabLeft.structuralMass() + stabRight.structuralMass() + finMember.structuralMass();
      int stabStation = (int)Math.round((cut / 1.27 - stabZ) / length * 24.0);
      int finStation = (int)Math.round((cut / 1.27 - finZ) / length * 24.0);
      beam.mass[Math.min(24, stabStation)] += (stabLeft.structuralMass() + stabRight.structuralMass()) / (length / 24.0);
      beam.mass[Math.min(24, finStation)] += finMember.structuralMass() / (length / 24.0);
      beam.polar[Math.min(24, stabStation)] += (stabLeft.structuralMass() + stabRight.structuralMass()) * Math.pow(0.9448818897637795, 2.0) / (length / 24.0);
      double bending = bendingFrequency(beam.y, beam.ei, beam.mass);
      double lateral = bendingFrequency(beam.y, beam.eiPlane, beam.mass);
      double torsion = torsionFrequency(beam.y, beam.gj, beam.polar);
      double structural = 0.0;
      ArrayList<Su25Structure.Item> items = new ArrayList<>();

      for (int i = 0; i < 24; i++) {
         structural += (shell[i] + shell[i + 1]) / 2.0 * (beam.y[i + 1] - beam.y[i]);
      }

      items.add(new Su25Structure.Item("tail/shell", Su25Part.TAIL, structural, new Vec3(0.0, 1.8, -7.0), Vec3.ZERO, "*", "Д16Т skin, frames and stringers"));
      Vec3 anchor = new Vec3(0.0, interp(zs, centreY, cut), cut);
      double modelLimit = stabUlt / 1.5 * 1.27 * 1.27 * (cut - stabZ * 1.27);
      double modelLateral = finUlt / 1.5 * 1.27 * 1.27 * (cut - finZ * 1.27);
      return new Su25Structure.Member(
         Su25Part.TAIL,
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

   private static List<Su25Structure.Member> members() {
      Su25Structure.Member wl = lifting(Su25Part.WING_LEFT);
      Su25Structure.Member wr = lifting(Su25Part.WING_RIGHT);
      Su25Structure.Member sl = lifting(Su25Part.STAB_LEFT);
      Su25Structure.Member sr = lifting(Su25Part.STAB_RIGHT);
      Su25Structure.Member f = lifting(Su25Part.FIN);
      return List.of(tailCone(sl, sr, f), wl, wr, sl, sr, f);
   }

   public static Su25Structure.Member member(Su25Part part) {
      return MEMBERS.stream().filter(m -> m.part() == part).findFirst().orElseThrow();
   }

   private static final class Beam {
      final double[] y = new double[25];
      final double[] ei = new double[25];
      final double[] eiPlane = new double[25];
      final double[] gj = new double[25];
      final double[] mass = new double[25];
      final double[] polar = new double[25];
      double length;
   }

   public record Item(String id, Su25Part part, double mass, Vec3 center, Vec3 size, String target, String note) {
   }

   public record Member(
      Su25Part part,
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
      List<Su25Structure.Item> items
   ) {
   }
}
