package ivf.aircraft.airframe;

import ivf.aircraft.Su25Points;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.mass.MassElement;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Mat3;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Su25MassModel {
   public static final double PILOT = 95.0;
   private static final double S = 1.27;
   public static final List<Su25Structure.Item> ITEMS = items();
   public static final double EMPTY_MASS = ITEMS.stream().filter(i -> !i.id().equals("pilot")).mapToDouble(Su25Structure.Item::mass).sum();
   public static final double GEAR_RESERVE = 450.0;
   public static final double PYLON_RESERVE = 0.0;
   public static final double PYLON_MASS = 40.0;
   public static final double TIP_PYLON_MASS = 15.0;

   private Su25MassModel() {
   }

   private static Su25Structure.Item item(String id, Su25Part part, double kg, double x, double y, double z, double sx, double sy, double sz, String note) {
      return new Su25Structure.Item(id, part, kg, new Vec3(x, y, z), new Vec3(sx, sy, sz), null, note);
   }

   private static List<Su25Structure.Item> items() {
      ArrayList<Su25Structure.Item> out = new ArrayList<>();

      for (Su25Structure.Member m : Su25Structure.MEMBERS) {
         out.addAll(m.items());
      }

      Su25Part F = Su25Part.FUSELAGE;
      Su25Part T = Su25Part.TAIL;
      double wetted = Su25Geometry.BODIES.stream().filter(b -> b.part() == F).findFirst().orElseThrow().wettedArea() / 1.6129;
      double skin = wetted * 0.0016 * Material.D16T.density();
      out.add(
         new Su25Structure.Item(
            "fuselage/skin", F, skin, Vec3.ZERO, Vec3.ZERO, "*", "Д16Т skin, 1.6 mm mean over " + Math.round(wetted) + " m^2 (estimate of the gauge)"
         )
      );
      out.add(
         new Su25Structure.Item(
            "fuselage/stringers-frames", F, skin, Vec3.ZERO, Vec3.ZERO, "*", "Д16Т/В95 stringers and light frames, as much as the skin (estimate)"
         )
      );
      out.add(
         item(
            "fuselage/main-frames-fittings",
            F,
            350.0,
            0.0,
            1.0,
            -1.0,
            2.5,
            1.5,
            4.0,
            "main frames, wing, engine and gear attachment fittings: 30ХГСА and В95 forgings (estimate)"
         )
      );
      out.add(
         item(
            "fuselage/centre-section",
            F,
            centreSection(),
            0.0,
            1.7,
            -1.09,
            3.16,
            0.27,
            2.02,
            "wing carry-through box, sized like the panels at the centreline moment"
         )
      );
      out.add(item("fuselage/nacelle-left", F, 90.0, 1.0, 1.1, 0.0, 0.9, 1.6, 4.5, "intake duct and nacelle structure (estimate)"));
      out.add(item("fuselage/nacelle-right", F, 90.0, -1.0, 1.1, 0.0, 0.9, 1.6, 4.5, "intake duct and nacelle structure (estimate)"));
      out.add(item("fuselage/floors-bulkheads", F, 120.0, 0.0, 0.8, 2.0, 1.2, 1.5, 8.0, "floors, bulkheads, access panels (estimate)"));
      out.add(item("fuselage/canopy", F, 60.0, 0.0, 2.0, 3.8, 1.1, 0.6, 1.7, "canopy frame and plain glazing (estimate)"));
      out.add(item("fuselage/paint", F, 50.0, 0.0, 1.1, 0.0, 2.0, 1.5, 12.0, "paint and sealant (estimate)"));
      double nozzleZ = Su25Geometry.ENGINE_LEFT.nozzle().z();
      double engineLength = 4.191;
      double engineZ = nozzleZ + 0.25 + engineLength / 2.0;

      for (int side = 0; side < 2; side++) {
         Vec3 nozzle = side == 0 ? Su25Geometry.ENGINE_LEFT.nozzle() : Su25Geometry.ENGINE_RIGHT.nozzle();
         String name = side == 0 ? "left" : "right";
         out.add(
            new Su25Structure.Item(
               "engine-" + name,
               F,
               990.0,
               new Vec3(nozzle.x(), nozzle.y(), engineZ),
               new Vec3(1.1607800000000001, 1.1607800000000001, engineLength),
               null,
               "R-95Sh dry, 990 kg, 0.914 x 3.3 m (ru.wikipedia)"
            )
         );
         out.add(
            item(
               "engine-installation-" + name,
               F,
               140.0,
               nozzle.x(),
               1.0,
               -2.0,
               0.9,
               0.9,
               3.0,
               "mounts, accessories, starter, controls, cooling, tail pipe (Raymer 15.3, estimate)"
            )
         );
      }

      out.add(item("armour/cockpit", F, 424.9, 0.0, 1.15, 3.85, 1.0, 1.1, 1.9, "welded АБВТ-20 tub 10-24 mm (ru.wikipedia)"));
      out.add(item("armour/windshield", F, 48.5, 0.0, 2.0, 4.65, 0.8, 0.5, 0.15, "laminated armour glass 55 mm (ru.wikipedia)"));
      out.add(item("armour/fuel-oil", F, 121.6, 0.0, 1.0, 0.0, 1.2, 1.2, 2.5, "armour of fuel and oil systems (ru.wikipedia)"));
      out.add(item("survivability/protectors", F, 160.0, 0.0, 1.2, 0.8, 1.2, 1.4, 3.5, "tank protectors (ru.wikipedia)"));
      out.add(
         item(
            "survivability/other",
            F,
            295.0,
            0.0,
            1.0,
            0.5,
            2.5,
            1.5,
            6.0,
            "rest of the 1050 kg of survivability measures: fire suppression, duplicated titanium control rods (ru.wikipedia total)"
         )
      );
      out.add(item("fuel-system", F, 154.0, 0.0, 1.2, 1.0, 1.2, 1.4, 3.5, "tanks, pumps, lines (Raymer, estimate)"));
      out.add(item("flight-controls", F, 185.0, 0.0, 1.0, 0.0, 1.0, 1.0, 8.0, "stick, pedals, rods, fuselage share (Raymer, estimate)"));
      out.add(item("hydraulics", F, 102.0, 0.0, 0.9, -1.5, 1.5, 1.0, 3.0, "two systems, 210 kgf/cm^2 (Raymer, estimate)"));
      out.add(item("electrical", F, 221.0, 0.0, 1.0, 1.0, 1.2, 1.2, 4.0, "generators, batteries, wiring (Raymer, estimate)"));
      out.add(item("avionics/nose", F, 180.0, 0.0, 0.7, 7.3, 0.6, 0.6, 1.8, "Klen-PS laser rangefinder, nose bay (estimate)"));
      out.add(item("avionics/aft", F, 170.0, 0.0, 1.4, 2.2, 1.0, 0.8, 1.2, "radio, navigation, IFF, SPO-15 (estimate)"));
      out.add(item("instruments", F, 60.0, 0.0, 1.6, 4.3, 0.8, 0.4, 0.3, "cockpit instruments and ASP-17 sight (estimate)"));
      out.add(item("environmental", F, 93.0, 0.0, 1.5, 2.0, 0.8, 0.6, 1.0, "air conditioning and oxygen (Raymer, estimate)"));
      out.add(item("furnishings", F, 50.0, 0.0, 1.3, 3.8, 0.8, 0.6, 1.0, "cockpit furnishings (estimate)"));
      out.add(item("trapped-fluids", F, 50.0, 0.0, 0.9, 0.0, 1.0, 0.5, 2.0, "oil and unusable fuel (estimate)"));
      Vec3 seat = Su25Points.SEAT;
      Vec3 cannon = Su25Points.CANNON;
      out.add(item("seat-k36l", F, 100.0, seat.x(), seat.y() + 0.3, seat.z() - 0.1, 0.6, 1.2, 0.6, "K-36L (K-36D 103 kg, estimate)"));
      out.add(
         item("gun-gsh30-2", F, 105.0, cannon.x(), cannon.y() + 0.03, cannon.z() - 1.3, 0.25, 0.25, 2.6, "GSh-30-2 without ammunition, 105 kg (ru.wikipedia)")
      );
      out.add(item("gun-installation", F, 60.0, cannon.x() - 0.08, 0.3, 4.5, 0.5, 0.4, 1.5, "mount, feed, empty box (estimate)"));
      out.add(item("pilot", F, 95.0, seat.x(), seat.y() + 0.45, seat.z(), 0.5, 1.0, 0.4, "pilot with flight gear (estimate)"));

      for (int k = 0; k < Su25Geometry.PYLONS.size(); k++) {
         Su25Geometry.Pylon p = Su25Geometry.PYLONS.get(k);
         boolean tip = Math.abs(p.centre().x()) > 6.0;
         out.add(
            item(
               "pylon/" + (k + 1),
               p.part(),
               tip ? 15.0 : 40.0,
               p.centre().x(),
               p.centre().y(),
               p.centre().z(),
               p.thickness(),
               p.height(),
               p.length(),
               tip ? "wingtip pylon (estimate)" : "pylon with the BDZ-25 beam holder (estimate)"
            )
         );
      }

      out.add(item("tail/fittings", T, 40.0, 0.0, 2.1, -7.5, 0.5, 0.4, 1.2, "fin and tailplane fittings, 30ХГСА (estimate)"));
      out.add(item("tail/brake-chute", T, 40.0, 0.0, 2.2, -9.6, 0.4, 0.4, 0.6, "brake parachutes and container (estimate)"));
      out.add(item("tail/controls", T, 25.0, 0.0, 2.0, -8.0, 0.5, 0.3, 0.6, "elevator boosters and rods (estimate)"));
      return List.copyOf(out);
   }

   private static double centreSection() {
      Su25Geometry.Surface s = Su25Geometry.SURFACES.stream().filter(x -> x.part() == Su25Part.WING_LEFT).findFirst().orElseThrow();
      double semi = s.tipLeading().x() / 1.27;
      double c = (s.rootLeading().z() - s.rootTrailing().z()) / 1.27;
      double width = 2.0 * s.rootLeading().x() / 1.27;
      double total = 697988.31375;
      double moment = total * 4.0 * semi / (Math.PI * 3);
      double b = 0.53 * c;
      double h = 0.85 * Math.max(0.06, s.rootThickness() / 1.27 / c) * c;
      double t = moment / (3.8E8 * b * h);
      return (Material.D16T.density() + Material.V95T1.density()) / 2.0 * (2.0 * b * t + 2.0 * h * 0.004) * 1.4 * width;
   }

   public static Map<Su25Part, Su25MassModel.BodyParts> bodies(boolean pilot) {
      EnumMap<Su25Part, List<Su25Geometry.Solid>> solids = new EnumMap<>(Su25Part.class);

      for (Su25Geometry.Solid s : Su25Geometry.SOLIDS) {
         solids.computeIfAbsent(s.part(), k -> new ArrayList<>()).add(s);
      }

      LinkedHashMap<String, double[]> accumulators = new LinkedHashMap<>();

      for (Su25Geometry.Solid s : Su25Geometry.SOLIDS) {
         accumulators.put(s.id(), new double[13]);
      }

      for (Su25Structure.Item item : ITEMS) {
         if (pilot || !item.id().equals("pilot")) {
            List<Su25Geometry.Solid> group = solids.get(item.part());
            if ("*".equals(item.target())) {
               double total = 0.0;

               for (Su25Geometry.Solid s : group) {
                  total += area(s);
               }

               for (Su25Geometry.Solid s : group) {
                  addSolid(accumulators.get(s.id()), item.mass() * area(s) / total, s);
               }
            } else if (item.target() != null) {
               double total = 0.0;

               for (Su25Geometry.Solid s : group) {
                  if (s.id().startsWith(item.target())) {
                     total += s.shape().volume();
                  }
               }

               if (total == 0.0) {
                  throw new IllegalStateException("No solid for " + item.id() + " -> " + item.target());
               }

               for (Su25Geometry.Solid sx : group) {
                  if (sx.id().startsWith(item.target())) {
                     addSolid(accumulators.get(sx.id()), item.mass() * sx.shape().volume() / total, sx);
                  }
               }
            } else {
               Su25Geometry.Solid best = null;
               double distance = Double.POSITIVE_INFINITY;

               for (Su25Geometry.Solid sxx : group) {
                  double d = sxx.shape().center().subtract(item.center()).length();
                  if (d < distance) {
                     distance = d;
                     best = sxx;
                  }
               }

               addBox(accumulators.get(best.id()), item.mass(), item.center(), item.size());
            }
         }
      }

      EnumMap<Su25Part, Su25MassModel.BodyParts> out = new EnumMap<>(Su25Part.class);

      for (Su25Part part : Su25Part.values()) {
         ArrayList<ShapeChild> shapes = new ArrayList<>();
         ArrayList<MassElement> elements = new ArrayList<>();

         for (Su25Geometry.Solid sxxx : solids.get(part)) {
            double[] a = accumulators.get(sxxx.id());
            if (a[0] <= 0.0) {
               addSolid(a, 1.0, sxxx);
            }

            double m = a[0];
            Vec3 c = new Vec3(a[1] / m, a[2] / m, a[3] / m);
            Mat3 own = new Mat3(a[4], a[5], a[6], a[7], a[8], a[9], a[10], a[11], a[12]);
            Mat3 shift = Mat3.diagonal(c.dot(c), c.dot(c), c.dot(c)).add(Mat3.outer(c, c).multiply(-1.0)).multiply(m);
            Mat3 inertia = own.add(shift.multiply(-1.0));
            shapes.add(new ShapeChild(sxxx.id(), Vec3.ZERO, Quat.IDENTITY, sxxx.shape()));
            elements.add(new MassElement(sxxx.id(), m, c, Quat.IDENTITY, symmetric(inertia)));
         }

         out.put(part, new Su25MassModel.BodyParts(List.copyOf(shapes), MassProperties.from(elements)));
      }

      return out;
   }

   private static Mat3 symmetric(Mat3 m) {
      double xy = (m.xy() + m.yx()) / 2.0;
      double xz = (m.xz() + m.zx()) / 2.0;
      double yz = (m.yz() + m.zy()) / 2.0;
      return new Mat3(m.xx(), xy, xz, xy, m.yy(), yz, xz, yz, m.zz());
   }

   private static double area(Su25Geometry.Solid s) {
      double total = 0.0;
      List<Vec3> v = s.shape().vertices();

      for (List<Integer> f : s.shape().faces()) {
         for (int i = 1; i + 1 < f.size(); i++) {
            total += v.get(f.get(i)).subtract(v.get(f.get(0))).cross(v.get(f.get(i + 1)).subtract(v.get(f.get(0)))).length() / 2.0;
         }
      }

      return total;
   }

   private static void add(double[] a, double m, Vec3 c, Mat3 own) {
      a[0] += m;
      a[1] += m * c.x();
      a[2] += m * c.y();
      a[3] += m * c.z();
      Mat3 parallel = Mat3.diagonal(c.dot(c), c.dot(c), c.dot(c)).add(Mat3.outer(c, c).multiply(-1.0)).multiply(m);
      Mat3 total = own.add(parallel);
      a[4] += total.xx();
      a[5] += total.xy();
      a[6] += total.xz();
      a[7] += total.yx();
      a[8] += total.yy();
      a[9] += total.yz();
      a[10] += total.zx();
      a[11] += total.zy();
      a[12] += total.zz();
   }

   private static void addSolid(double[] a, double m, Su25Geometry.Solid s) {
      add(a, m, s.shape().center(), s.shape().densityOneInertia().multiply(m / s.shape().volume()));
   }

   private static void addBox(double[] a, double m, Vec3 c, Vec3 size) {
      double x = Math.max(size.x(), 0.05);
      double y = Math.max(size.y(), 0.05);
      double z = Math.max(size.z(), 0.05);
      add(a, m, c, Mat3.diagonal(m * (y * y + z * z) / 12.0, m * (x * x + z * z) / 12.0, m * (x * x + y * y) / 12.0));
   }

   public record BodyParts(List<ShapeChild> shapes, MassProperties mass) {
   }
}
