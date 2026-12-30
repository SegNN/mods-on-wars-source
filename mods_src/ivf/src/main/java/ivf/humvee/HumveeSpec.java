package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Mat3;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.AckermannSteering;
import ivf.physics.vehicle.Differential;
import ivf.physics.vehicle.LedgeAssist;
import ivf.physics.vehicle.SteeringMount;
import ivf.physics.vehicle.TireSpec;
import ivf.physics.vehicle.WheelMount;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import ivf.render.model.ObjModel;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public final class HumveeSpec {
   public static final double CURB_MASS = 5103.0;
   public static final double SCALE = 1.0;
   public static final double M1114_CURB_MASS = 4445.0;
   public static final double REAL_TYRE_RADIUS = 0.4699;
   public static final double WHEEL_SCALE = 0.75;
   public static final double RADIUS = 0.52734375;
   public static final double WIDTH = 0.3538515;
   public static final double WHEELBASE = 3.89168;
   public static final double FRONT_Z = 2.15941;
   public static final double REAR_Z = -1.73227;
   public static final double HUB_X = 1.15197;
   public static final double HUB_Y = 0.55106;
   public static final SteeringLock LOCK = SteeringLock.of("humvee", 3.3, 7.62, true, 3.89168, 2.30394, 0.3538515);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(new AckermannSteering(-1.73227, 3.89168).maximumCenterAngle(1.15197, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 2.5;
   public static final double STEERING_SECONDS_TO_LOCK = 1.25;
   public static final double REST_TRAVEL = -0.06;
   public static final double ROOT_GROUND = 0.036283750000000003;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.90601625, 0.42940999999999985);
   public static final String MODEL = "ivf:objmodels/humvee/humvee.obj";
   public static final String TEXTURE = "ivf:textures/humvee/humvee_green.png";
   public static final String WHEEL_MODEL = "ivf:objmodels/humvee/humvee_wheel.obj";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 0.97, 1.82);
   public static final Vec3 ENGINE_HALF = new Vec3(0.56, 0.42, 0.64);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, 0.756, 0.73);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.24, 0.21, 0.46);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 0.96, 2.63);
   public static final Differential FRONT_DIFFERENTIAL = new Differential(2.5);
   public static final Differential REAR_DIFFERENTIAL = new Differential(2.5);
   public static final double FRONT_ANTI_ROLL = 70000.0;
   public static final double REAR_ANTI_ROLL = 50000.0;
   public static final double OCCUPANT_MASS = 80.0;
   public static final LedgeAssist.Spec LEDGE_ASSIST = LedgeAssist.Spec.truck();
   public static final boolean LEDGE_ASSIST_ENABLED = Boolean.parseBoolean(System.getProperty("ivf.ledgeAssist", "true"));
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      panel("hatch1", 1.28312, 1.27436, 1.15273, Vec3.Y, -94.0, 70.0),
      panel("hatch2", -1.2909, 1.27436, 1.15273, Vec3.Y, 94.0, 70.0),
      panel("hatch3", -1.2909, 1.27436, 0.01617, Vec3.Y, 94.0, 70.0),
      panel("hatch4", 1.28312, 1.27436, 0.01617, Vec3.Y, -94.0, 70.0),
      panel("bagaz", -0.12934, 2.1257, -0.95524, Vec3.X, 50.0, 50.0),
      panel("bagaz_2", -0.0064, 0.99862, -2.60301, Vec3.X, -80.0, 28.0),
      panel("luk_gun", 0.01955, 2.2402, -0.32367, Vec3.X, 94.0, 20.0)
   );
   public static final List<Vec3> SEATS = List.of(
      new Vec3(0.88543, 1.0, 0.29104).multiply(1.0),
      new Vec3(-0.83925, 0.92165, 0.29104).multiply(1.0),
      new Vec3(-0.83925, 0.92165, -0.78232).multiply(1.0),
      new Vec3(0.83925, 0.92165, -0.78232).multiply(1.0)
   );
   private static final List<QmpHumveeGeometry.Solid> SOLIDS = QmpHumveeGeometry.solids();
   public static final double FLEET_PITCH_X = 3.3;
   public static final double FLEET_PITCH_Z = ObjModel.boundsOf(SOLIDS.stream().flatMap(s -> s.shape().vertices().stream()).toList()).size().z() + 0.6;

   private HumveeSpec() {
   }

   private static HumveeSpec.Panel panel(String n, double x, double y, double z, Vec3 axis, double degrees, double mass) {
      return new HumveeSpec.Panel(n, new Vec3(x, y, z).multiply(1.0), axis, Math.toRadians(degrees), mass);
   }

   public static HumveeSpec.Panel panel(String mesh) {
      return PANELS.stream().filter(p -> p.mesh().equals(mesh)).findFirst().orElseThrow();
   }

   public static List<RigidPart> panelParts(HumveeSpec.Panel panel) {
      return panelParts(panel, HumveeVariant.M1167);
   }

   public static List<RigidPart> panelParts(HumveeSpec.Panel panel, HumveeVariant variant) {
      CubeVehicle cube = variant.cube();
      if (cube != null) {
         return cube.panelParts(panel);
      } else {
         List<QmpHumveeGeometry.Solid> source = solids(variant).stream().filter(s -> s.mesh().equals(panel.mesh())).toList();
         double volume = source.stream().mapToDouble(s -> s.shape().volume()).sum();
         if (!(volume > 0.0)) {
            throw new IllegalArgumentException("Missing source panel " + variant.id() + "/" + panel.mesh());
         } else {
            return source.stream()
               .map(s -> new RigidPart(s.id(), s.shape(), panel.mass() * s.shape().volume() / volume, panel.pivot().multiply(-1.0), Quat.IDENTITY))
               .toList();
         }
      }
   }

   static List<QmpHumveeGeometry.Solid> solids(HumveeVariant variant) {
      if (variant.custom()) {
         throw new IllegalArgumentException(variant.id() + " has its own geometry");
      } else {
         String var1 = variant.modelName();

         return switch (var1) {
            case "humvee_4" -> HumveeSpec.Geometry.CROWS;
            case "humvee4" -> HumveeSpec.Geometry.ARMORED;
            case "humvee4_4" -> HumveeSpec.Geometry.ARMORED_CROWS;
            default -> SOLIDS;
         };
      }
   }

   public static WheeledVehicleDefinition definition(String id) {
      return definition(id, HumveeVariant.M1167);
   }

   public static WheeledVehicleDefinition definition(String id, HumveeVariant variant) {
      CubeVehicle cube = variant.cube();
      if (cube != null) {
         return cube.definition(id);
      } else {
         WheeledVehicleDefinition base = HumveeSpec.Template.base(variant);
         return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
      }
   }

   private static WheeledVehicleDefinition buildDefinition(String id, HumveeVariant variant) {
      List<QmpHumveeGeometry.Solid> solids = solids(variant);
      List<HumveeSpec.Panel> panels = variant.panels();
      double curbMass = variant.curbMass();
      Vec3 targetCg = variant.targetCg();
      Map<String, List<QmpHumveeGeometry.Solid>> groups = new LinkedHashMap<>();

      for (QmpHumveeGeometry.Solid s : solids) {
         if (panels.stream().noneMatch(p -> p.mesh().equals(s.mesh()))) {
            Vec3 c = s.shape().center().multiply(0.8479628335320478);
            String category = !s.mesh().equals("body")
               ? "interior"
               : (c.y() < 0.6 ? "chassis" : (c.y() > 1.5 ? "roof" : (c.z() > 1.1 ? "front" : (c.z() < -0.9 ? "rear" : "cabin"))));
            groups.computeIfAbsent(category, k -> new ArrayList<>()).add(s);
         }
      }

      LinkedHashMap<String, Double> masses = new LinkedHashMap<>(
         Map.of("chassis", 1350.0, "roof", 200.0, "front", 400.0, "rear", 400.0, "cabin", 1050.0, "interior", 297.0)
      );
      List<RigidPart> machinery = List.of(
         box("engine", 360.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 140.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("fuel-fluids", 100.0, new Vec3(0.0, 0.52, -0.9), new Vec3(0.3, 0.13, 0.33)),
         box("cooling-battery", 80.0, COOLING_CENTER, new Vec3(0.39, 0.17, 0.09))
      );
      List<RigidPart> preliminary = fixed(groups, masses, machinery);
      ArrayList<RigidPart> all = new ArrayList<>(preliminary);

      for (HumveeSpec.Panel p : panels) {
         for (RigidPart part : panelParts(p, variant)) {
            all.add(new RigidPart(part.id(), part.geometry(), part.mass(), Vec3.ZERO, Quat.IDENTITY));
         }
      }

      for (int x : new int[]{-1, 1}) {
         for (int z : new int[]{-1, 1}) {
            all.add(
               new RigidPart(
                  "wheel-" + x + z,
                  new ShapeSpec.Cylinder(0.52734375, 0.17692575),
                  62.0,
                  new Vec3(x * 1.15197, 0.49106, z > 0 ? 2.15941 : -1.73227),
                  Quat.IDENTITY
               )
            );
         }
      }

      for (int x : new int[]{-1, 1}) {
         all.add(box("mechanism-" + x, 50.0, new Vec3(x * 1.15197, 0.49106, 2.15941), new Vec3(0.12, 0.08, 0.2)));
      }

      MassProperties total = MassProperties.from(all.stream().map(RigidPart::material).toList());
      Vec3 error = targetCg.multiply(curbMass).subtract(total.center().multiply(total.mass()));
      calibrateCategories(groups, masses, new Vec3(curbMass - total.mass(), error.y(), error.z()));
      List<RigidPart> fixed = centerLaterally(fixed(groups, masses, machinery));
      ArrayList<WheelMount> wheels = new ArrayList<>();

      for (int x : new int[]{-1, 1}) {
         for (int z : new int[]{-1, 1}) {
            boolean front = z > 0;
            double rate = (front ? 140000 : 150000) * curbMass / 5103.0;
            double sprungLoad = (curbMass - 248.0 - 100.0) * 9.80665 * (front ? (targetCg.z() - -1.73227) / 3.89168 : (2.15941 - targetCg.z()) / 3.89168) / 2.0;
            double damping = 1.7 * Math.sqrt(rate * sprungLoad / 9.80665);
            double steeringTorque = 2500.0 * curbMass / 5103.0;
            SteeringMount steering = front
               ? new SteeringMount(
                  mechanism("carriage"), mechanism("knuckle"), MAX_KNUCKLE_ANGLE, new HingeServoSettings(200000.0, 1500.0, steeringTorque), 8, 2, 12.0, 12.0
               )
               : null;
            WheelMount mount = new WheelMount(
               (x > 0 ? "right" : "left") + (front ? "-front" : "-rear"),
               new Vec3(x * 1.15197, 0.55106, front ? 2.15941 : -1.73227),
               0.52734375,
               0.3538515,
               62.0,
               -0.18,
               0.06,
               rate,
               damping,
               -0.06 - sprungLoad / rate,
               0.9,
               0.015,
               steering
            );
            wheels.add(mount.withTire(TireSpec.truck()));
         }
      }

      return new WheeledVehicleDefinition(id, fixed, wheels, 0.55, 0.01, new AckermannSteering(-1.73227, 3.89168));
   }

   private static List<RigidPart> centerLaterally(List<RigidPart> parts) {
      double[][] g = new double[4][4];
      double lateral = 0.0;

      for (RigidPart part : parts) {
         Vec3 c = part.material().center();
         double[] a = new double[]{1.0, c.x(), c.y(), c.z()};

         for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
               g[i][j] = g[i][j] + part.mass() * a[i] * a[j];
            }
         }

         lateral += part.mass() * c.x();
      }

      double[] lambda = solve(g, new double[]{0.0, -lateral, 0.0, 0.0});
      ArrayList<RigidPart> result = new ArrayList<>(parts.size());

      for (RigidPart part : parts) {
         Vec3 c = part.material().center();
         double mass = part.mass() * (1.0 + lambda[0] + lambda[1] * c.x() + lambda[2] * c.y() + lambda[3] * c.z());
         if (!(mass > 0.5 * part.mass())) {
            throw new IllegalStateException("Lateral balancing would change a part by more than half: " + part.id());
         }

         result.add(new RigidPart(part.id(), part.geometry(), mass, part.position(), part.rotation()));
      }

      return List.copyOf(result);
   }

   private static double[] solve(double[][] matrix, double[] rhs) {
      int n = rhs.length;
      double[][] m = new double[n][n + 1];

      for (int i = 0; i < n; i++) {
         System.arraycopy(matrix[i], 0, m[i], 0, n);
         m[i][n] = rhs[i];
      }

      for (int col = 0; col < n; col++) {
         int pivot = col;

         for (int r = col + 1; r < n; r++) {
            if (Math.abs(m[r][col]) > Math.abs(m[pivot][col])) {
               pivot = r;
            }
         }

         double[] swap = m[col];
         m[col] = m[pivot];
         m[pivot] = swap;
         if (Math.abs(m[col][col]) < 1.0E-12) {
            throw new IllegalStateException("Singular lateral balance");
         }

         for (int rx = col + 1; rx < n; rx++) {
            double f = m[rx][col] / m[col][col];

            for (int c = col; c <= n; c++) {
               m[rx][c] = m[rx][c] - f * m[col][c];
            }
         }
      }

      double[] x = new double[n];

      for (int i = n - 1; i >= 0; i--) {
         double sum = m[i][n];

         for (int j = i + 1; j < n; j++) {
            sum -= m[i][j] * x[j];
         }

         x[i] = sum / m[i][i];
      }

      return x;
   }

   private static List<RigidPart> mechanism(String id) {
      ArrayList<RigidPart> parts = new ArrayList<>();

      for (int x : new int[]{-1, 1}) {
         for (int z : new int[]{-1, 1}) {
            parts.add(box(id + x + z, 6.25, new Vec3(x * 0.09, 0.0, z * 0.16), new Vec3(0.035, 0.065, 0.065)));
         }
      }

      return parts;
   }

   private static void calibrateCategories(Map<String, List<QmpHumveeGeometry.Solid>> groups, Map<String, Double> masses, Vec3 remaining) {
      LinkedHashMap<String, Double> original = new LinkedHashMap<>(masses);
      LinkedHashSet<String> free = new LinkedHashSet<>(groups.keySet());
      LinkedHashMap<String, Vec3> moments = new LinkedHashMap<>();
      groups.forEach((namex, ss) -> {
         Vec3 c = center((List<QmpHumveeGeometry.Solid>)ss);
         moments.put(namex, new Vec3(1.0, c.y(), c.z()));
      });

      while (free.size() >= 3) {
         Mat3 normal = Mat3.ZERO;

         for (String name : free) {
            normal = normal.add(Mat3.outer(moments.get(name), moments.get(name)).multiply(original.get(name)));
         }

         Vec3 multiplier = normal.inverse().multiply(remaining);
         String clamp = null;
         double worst = 0.0;
         LinkedHashMap<String, Double> solved = new LinkedHashMap<>();

         for (String name : free) {
            double nominal = original.get(name);
            double kg = nominal + nominal * moments.get(name).dot(multiplier);
            solved.put(name, kg);
            double violation = 0.1 - kg / nominal;
            if (violation > worst) {
               worst = violation;
               clamp = name;
            }
         }

         if (clamp == null) {
            masses.putAll(solved);
            return;
         }

         double delta = -0.9 * original.get(clamp);
         masses.put(clamp, 0.1 * original.get(clamp));
         free.remove(clamp);
         remaining = remaining.subtract(moments.get(clamp).multiply(delta));
      }

      throw new IllegalStateException("Impossible positive category CG calibration");
   }

   private static List<RigidPart> fixed(Map<String, List<QmpHumveeGeometry.Solid>> groups, Map<String, Double> masses, List<RigidPart> machinery) {
      ArrayList<RigidPart> result = new ArrayList<>();
      groups.forEach((category, ss) -> {
         double volume = ss.stream().mapToDouble(sx -> sx.shape().volume()).sum();

         for (QmpHumveeGeometry.Solid s : ss) {
            result.add(new RigidPart(category + "/" + s.id(), s.shape(), masses.get(category) * s.shape().volume() / volume, Vec3.ZERO, Quat.IDENTITY));
         }
      });
      result.addAll(machinery);
      return List.copyOf(result);
   }

   private static Vec3 center(List<QmpHumveeGeometry.Solid> ss) {
      double volume = ss.stream().mapToDouble(sx -> sx.shape().volume()).sum();
      Vec3 result = Vec3.ZERO;

      for (QmpHumveeGeometry.Solid s : ss) {
         result = result.add(s.shape().center().multiply(s.shape().volume() / volume));
      }

      return result;
   }

   private static RigidPart box(String id, double mass, Vec3 p, Vec3 half) {
      return new RigidPart(id, new ShapeSpec.Box(half), mass, p, Quat.IDENTITY);
   }

   private static final class Geometry {
      private static final List<QmpHumveeGeometry.Solid> CROWS = QmpHumveeCrowsGeometry.solids();
      private static final List<QmpHumveeGeometry.Solid> ARMORED = QmpHumveeArmoredGeometry.solids();
      private static final List<QmpHumveeGeometry.Solid> ARMORED_CROWS = QmpHumveeArmoredCrowsGeometry.solids();
   }

   public record Panel(String mesh, Vec3 pivot, Vec3 axis, double angle, double mass) {
   }

   private static final class Template {
      private static final Map<HumveeVariant, WheeledVehicleDefinition> BASE = new EnumMap<>(HumveeVariant.class);

      private static synchronized WheeledVehicleDefinition base(HumveeVariant variant) {
         return BASE.computeIfAbsent(variant, v -> HumveeSpec.buildDefinition("builtin/" + v.id() + "-template", v));
      }
   }
}
