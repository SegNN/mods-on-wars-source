package ivf.aircraft.mi8;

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

public final class Mi8MassModel {
   public static final double EMPTY = 7055.0;
   public static final double MAX_GROSS = 13000.0;
   public static final double CREWMAN = 100.0;
   public static final List<Mi8MassModel.Item> ITEMS = items();

   private Mi8MassModel() {
   }

   private static Mi8MassModel.Item item(String id, Mi8Part part, double kg, Vec3 c, double sx, double sy, double sz, String note) {
      return new Mi8MassModel.Item(id, part, kg, c, new Vec3(sx, sy, sz), false, note);
   }

   private static Mi8MassModel.Item spread(String id, Mi8Part part, double kg, String note) {
      return new Mi8MassModel.Item(id, part, kg, Vec3.ZERO, Vec3.ZERO, true, note);
   }

   private static List<Mi8MassModel.Item> items() {
      ArrayList<Mi8MassModel.Item> out = new ArrayList<>();
      Mi8Part F = Mi8Part.FUSELAGE;
      Mi8Part B = Mi8Part.TAIL_BOOM;
      Vec3 hub = Mi8Points.ROTOR_HUB;
      Vec3 tail = Mi8Points.TAIL_ROTOR_HUB;
      out.add(
         item("rotor/blades", F, 700.0, hub, 1.4, 0.3, 1.4, "five all-metal blades, about 140 kg each (drawn on the hub: their inertia is the flight model's)")
      );
      out.add(
         item("rotor/hub", F, 590.0, hub.add(new Vec3(0.0, -0.25, 0.0)), 1.2, 0.7, 1.2, "articulated hub with its dampers, swashplate, pitch links (estimate)")
      );
      out.add(item("transmission", F, 745.0, Mi8Points.GEARBOX, 1.2, 1.0, 1.6, "VR-14 main gearbox with the mast and the fan drive"));

      for (int side = 0; side < 2; side++) {
         Vec3 e = side == 0 ? Mi8Points.ENGINE_LEFT : Mi8Points.ENGINE_RIGHT;
         String n = side == 0 ? "left" : "right";
         out.add(item("engine-" + n, F, 295.0, e, 0.7, 0.7, 2.0, "TV3-117VM, 295 kg dry (Klimov)"));
         out.add(
            item(
               "engine-installation-" + n,
               F,
               90.0,
               e.add(new Vec3(0.0, 0.0, 0.8)),
               0.7,
               0.7,
               1.2,
               "mounts, dust protection device (PZU), exhaust duct, cowlings (estimate)"
            )
         );
      }

      out.add(item("apu", F, 70.0, new Vec3(0.0, 3.95, -2.4), 0.6, 0.5, 1.0, "AI-9V auxiliary power unit with its ducts"));
      out.add(item("fan", F, 60.0, new Vec3(0.0, 4.3, -2.0), 0.9, 0.9, 0.5, "the oil coolers' fan behind the gearbox (estimate)"));
      out.add(spread("gear_nose", Mi8Part.GEAR_NOSE, 75.0, "nose leg with its oleo and twin 595x185 wheels (estimate)"));

      for (Mi8Part leg : List.of(Mi8Part.GEAR_LEFT, Mi8Part.GEAR_RIGHT)) {
         out.add(spread(leg.key().substring(1), leg, 175.0, "main leg: oleo, V-struts, 865x280 wheel with its brake (estimate)"));
      }

      out.add(item("cockpit", F, 260.0, new Vec3(0.0, 1.9, 3.9), 2.2, 1.0, 1.6, "pilots' seats, instrument panels, flight controls (estimate)"));
      out.add(item("avionics", F, 380.0, new Vec3(0.0, 1.6, 2.6), 1.6, 1.0, 1.2, "radios, navigation, autopilot, radar altimeter (estimate)"));
      out.add(item("armour", F, 120.0, new Vec3(0.0, 1.9, 3.5), 2.0, 1.0, 0.6, "the AMT's cockpit armour plates (estimate)"));
      out.add(
         item("fuel-system", F, 220.0, new Vec3(0.0, 1.6, -0.6), 3.6, 1.0, 3.0, "the service tank and both external tanks' shells, lines and pumps (estimate)")
      );
      out.add(item("systems", F, 700.0, new Vec3(0.0, 2.6, 0.0), 2.4, 1.6, 6.0, "hydraulics, electrical, heating, fire protection, controls' rods (estimate)"));
      out.add(
         item("cabin", F, 330.0, new Vec3(0.0, 1.15, -1.5), 2.6, 0.4, 6.0, "cabin floor, troop seats, the sliding door and the clamshell doors (estimate)")
      );
      out.add(item("tail-rotor", B, 110.0, tail, 0.4, 1.6, 1.6, "three-blade tail rotor and hub (estimate)"));
      out.add(item("tail-gearboxes", B, 170.0, new Vec3(0.2, 4.3, -16.3), 0.5, 0.8, 1.0, "intermediate and tail gearboxes (estimate)"));
      out.add(item("tail-drive", B, 80.0, new Vec3(0.0, 3.3, -11.0), 0.2, 0.3, 9.0, "tail drive shaft and its supports (estimate)"));
      out.add(item("stabilizer", B, 45.0, new Vec3(0.0, 2.8, -13.8), 4.4, 0.1, 1.2, "controllable stabiliser (estimate)"));
      out.add(spread("tail-boom", B, 250.0, "tail boom and tail pylon structure (estimate)"));
      out.add(item("nose/structure", F, 300.0, new Vec3(0.0, 1.9, 4.0), 2.6, 1.8, 2.6, "cockpit and nose structure (estimate)"));
      double known = out.stream().mapToDouble(Mi8MassModel.Item::mass).sum();
      out.add(spread("fuselage/structure", F, 7055.0 - known, "skin, frames, floors, beams: the rest of the empty mass"));
      return List.copyOf(out);
   }

   public static double emptyMass() {
      return ITEMS.stream().mapToDouble(Mi8MassModel.Item::mass).sum();
   }

   public static Map<Mi8Part, Mi8MassModel.BodyParts> bodies() {
      EnumMap<Mi8Part, List<Mi8Geometry.Solid>> solids = new EnumMap<>(Mi8Part.class);

      for (Mi8Geometry.Solid s : Mi8Geometry.SOLIDS) {
         solids.computeIfAbsent(s.part(), k -> new ArrayList<>()).add(s);
      }

      LinkedHashMap<String, double[]> accumulators = new LinkedHashMap<>();

      for (Mi8Geometry.Solid s : Mi8Geometry.SOLIDS) {
         accumulators.put(s.id(), new double[13]);
      }

      for (Mi8MassModel.Item item : ITEMS) {
         List<Mi8Geometry.Solid> group = solids.get(item.part());
         if (item.spread()) {
            double total = 0.0;

            for (Mi8Geometry.Solid s : group) {
               total += s.shape().volume();
            }

            for (Mi8Geometry.Solid s : group) {
               addSolid(accumulators.get(s.id()), item.mass() * s.shape().volume() / total, s);
            }
         } else {
            Mi8Geometry.Solid best = null;
            double distance = Double.POSITIVE_INFINITY;

            for (Mi8Geometry.Solid s : group) {
               double d = s.shape().center().subtract(item.center()).length();
               if (d < distance) {
                  distance = d;
                  best = s;
               }
            }

            addBox(accumulators.get(best.id()), item.mass(), item.center(), item.size());
         }
      }

      EnumMap<Mi8Part, Mi8MassModel.BodyParts> out = new EnumMap<>(Mi8Part.class);

      for (Mi8Part part : Mi8Part.values()) {
         ArrayList<ShapeChild> shapes = new ArrayList<>();
         ArrayList<MassElement> elements = new ArrayList<>();

         for (Mi8Geometry.Solid sx : solids.get(part)) {
            double[] a = accumulators.get(sx.id());
            if (a[0] <= 0.0) {
               addSolid(a, 1.0, sx);
            }

            double m = a[0];
            Vec3 c = new Vec3(a[1] / m, a[2] / m, a[3] / m);
            Mat3 own = new Mat3(a[4], a[5], a[6], a[7], a[8], a[9], a[10], a[11], a[12]);
            Mat3 shift = Mat3.diagonal(c.dot(c), c.dot(c), c.dot(c)).add(Mat3.outer(c, c).multiply(-1.0)).multiply(m);
            Mat3 inertia = own.add(shift.multiply(-1.0));
            shapes.add(new ShapeChild(sx.id(), Vec3.ZERO, Quat.IDENTITY, sx.shape()));
            elements.add(new MassElement(sx.id(), m, c, Quat.IDENTITY, symmetric(inertia)));
         }

         out.put(part, new Mi8MassModel.BodyParts(List.copyOf(shapes), MassProperties.from(elements)));
      }

      return out;
   }

   private static Mat3 symmetric(Mat3 m) {
      double xy = (m.xy() + m.yx()) / 2.0;
      double xz = (m.xz() + m.zx()) / 2.0;
      double yz = (m.yz() + m.zy()) / 2.0;
      return new Mat3(m.xx(), xy, xz, xy, m.yy(), yz, xz, yz, m.zz());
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

   private static void addSolid(double[] a, double m, Mi8Geometry.Solid s) {
      add(a, m, s.shape().center(), s.shape().densityOneInertia().multiply(m / s.shape().volume()));
   }

   static Mat3 boxInertia(double m, Vec3 size) {
      double x = Math.max(size.x(), 0.05);
      double y = Math.max(size.y(), 0.05);
      double z = Math.max(size.z(), 0.05);
      return Mat3.diagonal(m * (y * y + z * z) / 12.0, m * (x * x + z * z) / 12.0, m * (x * x + y * y) / 12.0);
   }

   private static void addBox(double[] a, double m, Vec3 c, Vec3 size) {
      add(a, m, c, boxInertia(m, size));
   }

   public record BodyParts(List<ShapeChild> shapes, MassProperties mass) {
   }

   public record Item(String id, Mi8Part part, double mass, Vec3 center, Vec3 size, boolean spread, String note) {
   }
}
