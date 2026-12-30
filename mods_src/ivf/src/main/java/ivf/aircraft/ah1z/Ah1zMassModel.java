package ivf.aircraft.ah1z;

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

public final class Ah1zMassModel {
   public static final double EMPTY = 5580.0;
   public static final double MAX_GROSS = 8390.0;
   public static final double CREWMAN = 100.0;
   public static final double ROUND = 0.285;
   public static final int ROUNDS = 750;
   public static final Vec3 MAGAZINE = new Vec3(0.0, 1.25, 2.6);
   public static final Vec3 MAGAZINE_SIZE = new Vec3(0.9, 0.6, 1.2);
   public static final List<Ah1zMassModel.Item> ITEMS = items();

   private Ah1zMassModel() {
   }

   private static Ah1zMassModel.Item item(String id, Ah1zPart part, double kg, Vec3 c, double sx, double sy, double sz, String note) {
      return new Ah1zMassModel.Item(id, part, kg, c, new Vec3(sx, sy, sz), false, note);
   }

   private static Ah1zMassModel.Item spread(String id, Ah1zPart part, double kg, String note) {
      return new Ah1zMassModel.Item(id, part, kg, Vec3.ZERO, Vec3.ZERO, true, note);
   }

   private static List<Ah1zMassModel.Item> items() {
      ArrayList<Ah1zMassModel.Item> out = new ArrayList<>();
      Ah1zPart F = Ah1zPart.FUSELAGE;
      Ah1zPart B = Ah1zPart.TAIL_BOOM;
      Vec3 hub = Ah1zPoints.ROTOR_HUB;
      Vec3 tail = Ah1zPoints.TAIL_ROTOR_HUB;
      out.add(
         item(
            "rotor/blades",
            F,
            300.0,
            hub,
            1.2,
            0.3,
            1.2,
            "four composite blades, about 75 kg each (estimate; drawn on the hub: their inertia is the flight model's)"
         )
      );
      out.add(item("rotor/hub", F, 250.0, hub.add(new Vec3(0.0, -0.2, 0.0)), 0.8, 0.6, 0.8, "bearingless hub, swashplate, pitch links (estimate)"));
      out.add(item("transmission", F, 500.0, new Vec3(0.0, 3.45, -0.45), 1.0, 0.9, 1.4, "main and combining gearboxes, mast (estimate)"));

      for (int side = 0; side < 2; side++) {
         Vec3 e = side == 0 ? Ah1zPoints.ENGINE_LEFT : Ah1zPoints.ENGINE_RIGHT;
         String n = side == 0 ? "left" : "right";
         out.add(item("engine-" + n, F, 208.0, e, 0.6, 0.6, 1.6, "T700-GE-401C, 458 lb dry (GE)"));
         out.add(
            item(
               "engine-installation-" + n,
               F,
               60.0,
               e.add(new Vec3(0.0, 0.0, -1.2)),
               0.6,
               0.6,
               1.4,
               "mounts, inlet particle separator, exhaust suppressor (estimate)"
            )
         );
      }

      for (Ah1zPart skid : List.of(Ah1zPart.SKID_LEFT, Ah1zPart.SKID_RIGHT)) {
         out.add(spread(skid.key().substring(1), skid, 60.0, "skid gear: a tube and two cross tubes' halves (estimate)"));
      }

      out.add(
         item(
            "turret",
            F,
            156.0,
            Ah1zPoints.TURRET,
            0.6,
            0.5,
            1.0,
            "A/A49E-7 turret with the M197, 66 kg the gun (General Dynamics), 90 kg the drive and feed (estimate)"
         )
      );
      out.add(item("tss", F, 105.0, new Vec3(0.0, 1.9, 5.55), 0.6, 0.6, 0.7, "Target Sight System turret in the nose (estimate)"));
      out.add(item("avionics", F, 300.0, new Vec3(0.0, 1.8, 0.2), 1.0, 0.8, 1.6, "mission computers, radios, EW (estimate)"));
      out.add(item("seats", F, 90.0, new Vec3(0.0, 2.25, 2.95), 0.6, 0.6, 1.8, "two crashworthy armoured seats, 45 kg each (estimate)"));
      out.add(item("armour", F, 150.0, new Vec3(0.0, 1.95, 3.0), 1.1, 0.8, 2.6, "cockpit armour panels (estimate)"));
      out.add(item("canopy", F, 80.0, new Vec3(0.0, 3.0, 3.0), 1.0, 0.8, 3.4, "canopy frames and glazing (estimate)"));
      out.add(item("fuel-system", F, 120.0, new Vec3(0.0, 1.35, -0.2), 1.1, 0.8, 2.4, "crashworthy self-sealing cells and lines (estimate)"));
      out.add(
         item("systems", F, 430.0, new Vec3(0.0, 1.9, 0.8), 1.0, 1.0, 4.0, "hydraulics, electrical, flight controls, environmental, furnishings (estimate)")
      );
      out.add(item("tail-rotor", B, 55.0, tail, 0.4, 1.0, 1.0, "four-blade tail rotor and hub (estimate)"));
      out.add(item("tail-gearboxes", B, 70.0, new Vec3(0.0, 3.6, -11.6), 0.4, 0.6, 0.8, "intermediate (42 deg) and tail (90 deg) gearboxes (estimate)"));
      out.add(item("tail-drive", B, 45.0, new Vec3(0.0, 2.35, -7.0), 0.2, 0.2, 7.0, "tail drive shaft and hangers (estimate)"));
      out.add(item("fin", B, 45.0, new Vec3(0.0, 3.0, -11.0), 0.15, 1.6, 1.6, "vertical fin (estimate)"));
      out.add(item("stabilizer", B, 35.0, new Vec3(0.0, 2.0, -10.0), 3.8, 0.1, 1.0, "horizontal stabiliser (estimate)"));
      out.add(spread("tail-boom", B, 212.0, "boom structure (estimate)"));
      out.add(spread("tail-skid", Ah1zPart.TAIL_SKID, 8.0, "tail skid: a sprung steel tube under the ventral fin (estimate)"));

      for (Ah1zPart w : List.of(Ah1zPart.WING_LEFT, Ah1zPart.WING_RIGHT)) {
         double s = w == Ah1zPart.WING_LEFT ? 1.0 : -1.0;
         out.add(spread(w.key().substring(1) + "/structure", w, 75.0, "stub wing structure (estimate)"));
         out.add(
            item(
               w.key().substring(1) + "/pylons",
               w,
               40.0,
               new Vec3(s * 2.3, 1.75, 0.15),
               1.0,
               0.3,
               0.8,
               "two NATO pylons with ejector racks, 15 kg each, and the wingtip rail's fitting (estimate)"
            )
         );
      }

      double known = out.stream().mapToDouble(Ah1zMassModel.Item::mass).sum();
      out.add(spread("fuselage/structure", F, 5580.0 - known, "skin, frames, floors, beams: the rest of Bell's empty mass"));
      return List.copyOf(out);
   }

   public static double emptyMass() {
      return ITEMS.stream().mapToDouble(Ah1zMassModel.Item::mass).sum();
   }

   public static Map<Ah1zPart, Ah1zMassModel.BodyParts> bodies() {
      EnumMap<Ah1zPart, List<Ah1zGeometry.Solid>> solids = new EnumMap<>(Ah1zPart.class);

      for (Ah1zGeometry.Solid s : Ah1zGeometry.SOLIDS) {
         solids.computeIfAbsent(s.part(), k -> new ArrayList<>()).add(s);
      }

      LinkedHashMap<String, double[]> accumulators = new LinkedHashMap<>();

      for (Ah1zGeometry.Solid s : Ah1zGeometry.SOLIDS) {
         accumulators.put(s.id(), new double[13]);
      }

      for (Ah1zMassModel.Item item : ITEMS) {
         List<Ah1zGeometry.Solid> group = solids.get(item.part());
         if (item.spread()) {
            double total = 0.0;

            for (Ah1zGeometry.Solid s : group) {
               total += s.shape().volume();
            }

            for (Ah1zGeometry.Solid s : group) {
               addSolid(accumulators.get(s.id()), item.mass() * s.shape().volume() / total, s);
            }
         } else {
            Ah1zGeometry.Solid best = null;
            double distance = Double.POSITIVE_INFINITY;

            for (Ah1zGeometry.Solid s : group) {
               double d = s.shape().center().subtract(item.center()).length();
               if (d < distance) {
                  distance = d;
                  best = s;
               }
            }

            addBox(accumulators.get(best.id()), item.mass(), item.center(), item.size());
         }
      }

      EnumMap<Ah1zPart, Ah1zMassModel.BodyParts> out = new EnumMap<>(Ah1zPart.class);

      for (Ah1zPart part : Ah1zPart.values()) {
         ArrayList<ShapeChild> shapes = new ArrayList<>();
         ArrayList<MassElement> elements = new ArrayList<>();

         for (Ah1zGeometry.Solid sx : solids.get(part)) {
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

         out.put(part, new Ah1zMassModel.BodyParts(List.copyOf(shapes), MassProperties.from(elements)));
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

   private static void addSolid(double[] a, double m, Ah1zGeometry.Solid s) {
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

   public record Item(String id, Ah1zPart part, double mass, Vec3 center, Vec3 size, boolean spread, String note) {
   }
}
