package ivf.aircraft.f16;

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

public final class F16MassModel {
   public static final double PILOT = 95.0;
   private static final double S = 1.216931216931217;
   public static final List<F16Structure.Item> ITEMS = items();
   public static final double EMPTY_MASS = ITEMS.stream()
      .filter(i -> !i.id().equals("pilot") && !i.id().startsWith("pylon/"))
      .mapToDouble(F16Structure.Item::mass)
      .sum();
   public static final double PYLONS = ITEMS.stream().filter(i -> i.id().startsWith("pylon/")).mapToDouble(F16Structure.Item::mass).sum();
   public static final double GEAR_RESERVE = 385.0;

   private F16MassModel() {
   }

   public static double pylonMass(int station) {
      return switch (station) {
         case 1, 9 -> 40.8;
         case 2, 8 -> 81.8;
         default -> 100.0;
      };
   }

   private static F16Structure.Item item(String id, F16Part part, double kg, double x, double y, double z, double sx, double sy, double sz, String note) {
      return new F16Structure.Item(id, part, kg, new Vec3(x, y, z), new Vec3(sx, sy, sz), null, note);
   }

   private static List<F16Structure.Item> items() {
      ArrayList<F16Structure.Item> out = new ArrayList<>();

      for (F16Structure.Member m : F16Structure.MEMBERS) {
         out.addAll(m.items());
      }

      F16Part F = F16Part.FUSELAGE;
      F16Part T = F16Part.TAIL;
      double wetted = F16Geometry.DRAG_COMPONENTS.stream().filter(cx -> cx.part() == F).findFirst().orElseThrow().wettedArea() / 1.4809215867416927;
      double skin = wetted * 0.002 * F16Structure.AL2024.density();
      out.add(
         new F16Structure.Item(
            "fuselage/skin", F, skin, Vec3.ZERO, Vec3.ZERO, "*", "2024 skin, 2.0 mm mean over " + Math.round(wetted) + " m^2 (estimate of the gauge)"
         )
      );
      out.add(
         new F16Structure.Item(
            "fuselage/stringers-frames", F, 1.25 * skin, Vec3.ZERO, Vec3.ZERO, "*", "stringers, longerons and light frames, 1.25 times the skin (estimate)"
         )
      );
      out.add(
         item(
            "fuselage/wing-attach-frames",
            F,
            600.0,
            0.0,
            2.4,
            0.3,
            2.4,
            1.2,
            4.0,
            "machined aluminium bulkheads carrying the wing's spars, main gear and engine mounts, strengthened since Block 40 (estimate)"
         )
      );
      out.add(item("fuselage/forward-frames", F, 200.0, 0.0, 2.3, 5.5, 1.4, 1.2, 4.0, "cockpit, radar and nose-gear bulkheads, the intake's frames (estimate)"));

      for (F16Geometry.Strake strake : F16Geometry.STRAKES) {
         Vec3 c = strake.centroid();
         out.add(item("fuselage/" + strake.name(), F, 35.0, c.x(), c.y(), c.z(), 0.6, 0.15, 3.0, "strake (LEX) structure (estimate)"));
      }

      out.add(item("fuselage/intake-duct", F, 200.0, 0.0, 1.85, 2.6, 1.4, 1.0, 6.0, "intake lip and the S-duct to the engine face (estimate)"));
      out.add(item("fuselage/floors-bulkheads", F, 110.0, 0.0, 2.3, 4.0, 1.2, 1.0, 6.0, "floors, bulkheads, access panels (estimate)"));
      Vec3 canopy = F16Points.CANOPY_MIN.add(F16Points.CANOPY_MAX).multiply(0.5);
      out.add(item("fuselage/canopy", F, 110.0, canopy.x(), canopy.y(), canopy.z(), 1.2, 0.8, 3.0, "one-piece polycarbonate bubble and its frame (estimate)"));
      out.add(item("fuselage/paint", F, 40.0, 0.0, 2.4, 1.5, 2.0, 1.5, 14.0, "paint and sealant (estimate)"));
      Vec3 nozzle = F16Points.NOZZLE_EXIT;
      double length = 5.622222222222223;
      double front = nozzle.z() + length;
      double split = nozzle.z() + 0.4 * length;
      out.add(
         new F16Structure.Item(
            "engine/core",
            F,
            1335.0,
            new Vec3(0.0, nozzle.y(), (front + split) / 2.0),
            new Vec3(1.435978835978836, 1.435978835978836, front - split),
            null,
            "F110-GE-129 fan, core and turbines (3/4 of 1,780 kg, en.wikipedia)"
         )
      );
      out.add(
         new F16Structure.Item(
            "engine/afterburner",
            T,
            445.0,
            new Vec3(0.0, nozzle.y(), (split + nozzle.z()) / 2.0),
            new Vec3(1.3386243386243388, 1.3386243386243388, split - nozzle.z()),
            null,
            "afterburner duct and nozzle (1/4 of 1,780 kg, estimate)"
         )
      );
      out.add(
         item(
            "engine/installation",
            F,
            250.0,
            0.0,
            2.3,
            -1.0,
            1.2,
            1.2,
            3.0,
            "mounts, gearbox and accessory drive, firewalls, engine controls, nozzle actuation (Raymer, estimate)"
         )
      );
      out.add(item("jfs", F, 45.0, 0.0, 1.8, -1.4, 0.5, 0.5, 0.8, "jet fuel starter (estimate)"));
      out.add(item("fuel-system", F, 300.0, 0.0, 2.4, 2.5, 1.2, 1.0, 5.0, "integral tanks' sealing, the forward tanks' pumps and valves, lines (estimate)"));
      out.add(
         item(
            "flight-controls",
            F,
            200.0,
            0.0,
            2.4,
            7.0,
            1.0,
            0.8,
            3.0,
            "the quadruplex FLCS computers and sensors in the forward bays, stick and pedals, wiring (estimate)"
         )
      );
      out.add(item("hydraulics", F, 220.0, 0.0, 2.2, -1.5, 1.4, 0.8, 3.0, "two 3,000 psi systems (estimate)"));
      out.add(item("electrical", F, 300.0, 0.0, 2.4, 3.0, 1.0, 1.0, 4.0, "generator, batteries, wiring (estimate)"));
      out.add(item("avionics/radar", F, 200.0, 0.0, 2.4, 9.4, 0.8, 0.7, 1.2, "APG-68(V) radar in the nose: antenna, transmitter, processor (estimate)"));
      out.add(
         item(
            "avionics/forward-bay",
            F,
            250.0,
            0.0,
            2.3,
            7.8,
            0.9,
            0.6,
            1.4,
            "the equipment bay ahead of the cockpit, under the radar: mission, navigation and fire-control computers (estimate)"
         )
      );
      out.add(item("avionics/aft-bay", F, 200.0, 0.0, 2.9, 4.0, 1.0, 0.6, 2.0, "the bay behind the seat: radios, IFF, data link (estimate)"));
      out.add(item("avionics/ew", F, 80.0, 0.0, 2.6, 3.0, 0.8, 0.6, 1.5, "internal electronic warfare and the ALE-47's programmer (estimate)"));
      out.add(item("instruments-hud", F, 70.0, 0.0, 2.85, 7.2, 0.8, 0.4, 0.6, "cockpit instruments, HUD and displays (estimate)"));
      out.add(item("environmental", F, 200.0, 0.0, 3.0, 3.5, 0.8, 0.5, 2.0, "air conditioning pack behind the cockpit and oxygen (estimate)"));
      out.add(item("epu", F, 70.0, -0.6, 2.4, 1.0, 0.5, 0.4, 0.8, "emergency power unit with its hydrazine tank, right strake (estimate)"));
      out.add(item("furnishings", F, 40.0, 0.0, 2.6, 6.3, 0.8, 0.6, 1.0, "cockpit furnishings (estimate)"));
      out.add(item("trapped-fluids", F, 70.0, 0.0, 2.3, 0.0, 1.0, 0.5, 3.0, "oil and unusable fuel (estimate)"));
      Vec3 seat = F16Points.SEAT;
      Vec3 muzzle = F16Points.GUN_MUZZLE;
      out.add(item("seat-aces-ii", F, 67.5, seat.x(), seat.y() + 0.3, seat.z() - 0.1, 0.6, 1.2, 0.6, "ACES II with its CKU-5 catapult (ejectionsite.com)"));
      double gunLength = 2.226984126984127;
      out.add(item("gun-m61a1", F, 112.5, muzzle.x(), muzzle.y() - 0.08, muzzle.z() - gunLength / 2.0, 0.3, 0.3, gunLength, "M61A1, 112.5 kg (GD-OTS)"));
      out.add(
         item(
            "gun-drum-feed",
            F,
            181.195,
            0.0,
            2.6,
            3.0,
            0.9,
            0.9,
            1.2,
            "ammunition drum and linkless feed, empty: the system's 424 kg less gun and 511 rounds (Weapons File 8-1)"
         )
      );
      out.add(item("pilot", F, 95.0, seat.x(), seat.y() + 0.45, seat.z(), 0.5, 1.0, 0.4, "pilot with flight gear (estimate)"));

      for (F16Geometry.Pylon p : F16Geometry.PYLONS) {
         Vec3 c = p.centre();
         out.add(
            item("pylon/" + p.station(), p.part(), pylonMass(p.station()), c.x(), c.y(), c.z(), p.thickness(), p.height(), p.length(), "station " + p.station())
         );
      }

      double hookZ = -5.2;
      out.add(
         item(
            "tail/stabilator-actuators",
            T,
            60.0,
            0.0,
            2.4,
            F16Geometry.control("stab_left").pivot().z(),
            1.8,
            0.4,
            0.6,
            "the two stabilators' integrated servo actuators and spindles' fittings (estimate)"
         )
      );

      for (F16Geometry.Speedbrake b : F16Geometry.SPEEDBRAKES) {
         Vec3 h = b.hinge();
         out.add(
            item(
               "tail/" + b.name(),
               T,
               14.0,
               h.x(),
               h.y() + (b.upper() ? 0.08 : -0.08),
               h.z() - b.length() / 2.0,
               b.width(),
               0.1,
               b.length(),
               "petal and its actuator's share (estimate)"
            )
         );
      }

      out.add(item("tail/arresting-hook", T, 25.0, 0.0, 1.9, hookZ, 0.3, 0.3, 1.5, "arresting hook (estimate)"));

      for (F16Geometry.Surface v : F16Geometry.SURFACES) {
         if (v.name().startsWith("ventral")) {
            Vec3 c = v.rootLeading().add(v.tipTrailing()).multiply(0.5);
            out.add(item("tail/" + v.name(), T, 8.0, c.x(), c.y(), c.z(), 0.1, 0.6, 1.5, "ventral fin, composite (estimate)"));
         }
      }

      out.add(item("tail/heat-shields", T, 40.0, 0.0, 2.4, -4.6, 1.2, 1.2, 3.0, "engine bay heat shields round the afterburner (estimate)"));
      out.add(item("tail/fittings", T, 50.0, 0.0, 2.5, -3.4, 1.2, 0.5, 1.0, "fin and spindle fittings, engine aft mount (estimate)"));

      for (String st : new String[]{"stab_left", "stab_right"}) {
         F16Geometry.Control c = F16Geometry.control(st);
         Vec3 pv = c.pivot();
         out.add(
            item(
               st.replace('_', '-') + "/spindle", c.part(), 50.0, pv.x(), pv.y(), pv.z(), 0.6, 0.15, 0.3, "the spindle and its root fitting, steel (estimate)"
            )
         );
      }

      out.add(item("fin/root-fittings", F16Part.FIN, 40.0, 0.0, 3.9, -4.0, 0.2, 0.3, 2.5, "the fin's root fittings (estimate)"));
      out.add(item("fin/rudder-actuator", F16Part.FIN, 15.0, 0.0, 3.9, -5.0, 0.2, 0.3, 0.4, "rudder ISA (estimate)"));
      return List.copyOf(out);
   }

   public static Map<F16Part, F16MassModel.BodyParts> bodies(boolean pilot) {
      EnumMap<F16Part, List<F16Geometry.Solid>> solids = new EnumMap<>(F16Part.class);

      for (F16Geometry.Solid s : F16Geometry.SOLIDS) {
         solids.computeIfAbsent(s.part(), k -> new ArrayList<>()).add(s);
      }

      LinkedHashMap<String, double[]> accumulators = new LinkedHashMap<>();

      for (F16Geometry.Solid s : F16Geometry.SOLIDS) {
         accumulators.put(s.id(), new double[13]);
      }

      for (F16Structure.Item item : ITEMS) {
         if (pilot || !item.id().equals("pilot")) {
            List<F16Geometry.Solid> group = solids.get(item.part());
            if ("*".equals(item.target())) {
               double total = 0.0;

               for (F16Geometry.Solid s : group) {
                  total += area(s);
               }

               for (F16Geometry.Solid s : group) {
                  addSolid(accumulators.get(s.id()), item.mass() * area(s) / total, s);
               }
            } else if (item.target() != null) {
               double total = 0.0;

               for (F16Geometry.Solid s : group) {
                  if (s.id().startsWith(item.target())) {
                     total += s.shape().volume();
                  }
               }

               if (total == 0.0) {
                  throw new IllegalStateException("No solid for " + item.id() + " -> " + item.target());
               }

               for (F16Geometry.Solid sx : group) {
                  if (sx.id().startsWith(item.target())) {
                     addSolid(accumulators.get(sx.id()), item.mass() * sx.shape().volume() / total, sx);
                  }
               }
            } else {
               F16Geometry.Solid best = null;
               double distance = Double.POSITIVE_INFINITY;

               for (F16Geometry.Solid sxx : group) {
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

      EnumMap<F16Part, F16MassModel.BodyParts> out = new EnumMap<>(F16Part.class);

      for (F16Part part : F16Part.values()) {
         ArrayList<ShapeChild> shapes = new ArrayList<>();
         ArrayList<MassElement> elements = new ArrayList<>();

         for (F16Geometry.Solid sxxx : solids.get(part)) {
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

         out.put(part, new F16MassModel.BodyParts(List.copyOf(shapes), MassProperties.from(elements)));
      }

      return out;
   }

   private static Mat3 symmetric(Mat3 m) {
      double xy = (m.xy() + m.yx()) / 2.0;
      double xz = (m.xz() + m.zx()) / 2.0;
      double yz = (m.yz() + m.zy()) / 2.0;
      return new Mat3(m.xx(), xy, xz, xy, m.yy(), yz, xz, yz, m.zz());
   }

   private static double area(F16Geometry.Solid s) {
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

   private static void addSolid(double[] a, double m, F16Geometry.Solid s) {
      add(a, m, s.shape().center(), s.shape().densityOneInertia().multiply(m / s.shape().volume()));
   }

   private static void addBox(double[] a, double m, Vec3 c, Vec3 size) {
      double x = Math.max(size.x(), 0.05);
      double y = Math.max(size.y(), 0.05);
      double z = Math.max(size.z(), 0.05);
      add(a, m, c, Mat3.diagonal(m * (y * y + z * z) / 12.0, m * (x * x + z * z) / 12.0, m * (x * x + y * y) / 12.0));
   }

   public static Vec3 centre(boolean pilot) {
      Map<F16Part, F16MassModel.BodyParts> bodies = bodies(pilot);
      double mass = 0.0;
      Vec3 m = Vec3.ZERO;

      for (F16Part part : F16Part.values()) {
         MassProperties p = bodies.get(part).mass();
         mass += p.mass();
         m = m.add(p.center().multiply(p.mass()));
      }

      return m.multiply(1.0 / mass);
   }

   public record BodyParts(List<ShapeChild> shapes, MassProperties mass) {
   }
}
