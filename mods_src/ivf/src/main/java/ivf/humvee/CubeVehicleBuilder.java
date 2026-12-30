package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Mat3;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.AckermannSteering;
import ivf.physics.vehicle.SteeringMount;
import ivf.physics.vehicle.TireSpec;
import ivf.physics.vehicle.WheelMount;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Function;

final class CubeVehicleBuilder {
   private CubeVehicleBuilder() {
   }

   static List<CubeVehicleBuilder.Cube> cubes(String mesh, List<CubeVehicleBuilder.Cube> all) {
      return all.stream().filter(c -> c.mesh().equals(mesh)).toList();
   }

   static List<RigidPart> panelParts(List<CubeVehicleBuilder.Cube> all, HumveeSpec.Panel panel) {
      List<CubeVehicleBuilder.Cube> source = cubes(panel.mesh(), all);
      double volume = source.stream().mapToDouble(CubeVehicleBuilder.Cube::volume).sum();
      if (!(volume > 0.0)) {
         throw new IllegalArgumentException("Missing source panel " + panel.mesh());
      } else {
         return source.stream()
            .map(c -> new RigidPart(c.id(), c.box(), panel.mass() * c.volume() / volume, c.center().subtract(panel.pivot()), c.rotation()))
            .toList();
      }
   }

   static List<ShapeChild> hullShapes(List<CubeVehicleBuilder.Cube> all) {
      return cubes("body", all).stream().map(CubeVehicleBuilder.Cube::child).toList();
   }

   static RigidPart box(String id, double mass, Vec3 p, Vec3 half) {
      return new RigidPart(id, new ShapeSpec.Box(half), mass, p, Quat.IDENTITY);
   }

   static WheeledVehicleDefinition build(String id, CubeVehicleBuilder.Layout l) {
      Map<String, List<CubeVehicleBuilder.Cube>> groups = new LinkedHashMap<>();

      for (CubeVehicleBuilder.Cube c : l.cubes()) {
         if (c.mesh().equals("body")) {
            groups.computeIfAbsent(l.category().apply(c), k -> new ArrayList<>()).add(c);
         }
      }

      LinkedHashMap<String, Double> masses = new LinkedHashMap<>(l.categoryMasses());
      ArrayList<CubeVehicleBuilder.WheelSite> sites = new ArrayList<>(l.wheels());
      sites.sort(Comparator.<CubeVehicleBuilder.WheelSite>comparingDouble(w -> -w.hub().z()).thenComparingDouble(w -> -w.hub().x()));
      TreeSet<Double> axleZ = new TreeSet<>(Comparator.reverseOrder());
      sites.forEach(w -> axleZ.add(w.hub().z()));
      ArrayList<Double> axles = new ArrayList<>(axleZ);
      ArrayList<RigidPart> all = new ArrayList<>(fixed(groups, masses, l.machinery()));

      for (HumveeSpec.Panel p : l.panels()) {
         for (RigidPart part : panelParts(l.cubes(), p)) {
            all.add(new RigidPart(part.id(), part.geometry(), part.mass(), part.position().add(p.pivot()), part.rotation()));
         }
      }

      for (int i = 0; i < sites.size(); i++) {
         Vec3 hub = sites.get(i).hub();
         all.add(
            new RigidPart(
               "wheel-" + i,
               new ShapeSpec.Cylinder(l.radius(), l.width() / 2.0),
               l.wheelMass(),
               new Vec3(hub.x(), hub.y() + l.restTravel(), hub.z()),
               Quat.IDENTITY
            )
         );
      }

      double steered = axles.get(0);

      for (CubeVehicleBuilder.WheelSite s : sites) {
         if (s.hub().z() == steered) {
            all.add(
               box(
                  "mechanism-" + s.id(),
                  l.carriageMass() + l.knuckleMass(),
                  new Vec3(s.hub().x(), s.hub().y() + l.restTravel(), s.hub().z()),
                  new Vec3(0.12, 0.1, 0.2)
               )
            );
         }
      }

      MassProperties total = MassProperties.from(all.stream().map(RigidPart::material).toList());
      Vec3 error = l.targetCg().multiply(l.curbMass()).subtract(total.center().multiply(total.mass()));
      calibrateCategories(groups, masses, new Vec3(l.curbMass() - total.mass(), error.y(), error.z()));
      double panelLateral = 0.0;

      for (HumveeSpec.Panel p : l.panels()) {
         for (RigidPart part : panelParts(l.cubes(), p)) {
            panelLateral += part.mass() * part.material().center().add(p.pivot()).x();
         }
      }

      List<RigidPart> fixed = centerLaterally(fixed(groups, masses, l.machinery()), panelLateral);
      ArrayList<WheelMount> wheels = new ArrayList<>();
      long steeredCount = sites.stream().filter(sx -> sx.hub().z() == steered).count();
      double unsprung = sites.size() * l.wheelMass() + steeredCount * (l.carriageMass() + l.knuckleMass());

      for (CubeVehicleBuilder.WheelSite site : sites) {
         int axle = axles.indexOf(site.hub().z());
         boolean front = axle == 0;
         double rate = front ? l.frontSpring() : l.rearSpring();
         double share = front ? l.frontShare() : (1.0 - l.frontShare()) / (axles.size() - 1);
         double sprungLoad = (l.curbMass() - unsprung) * 9.80665 * share / 2.0;
         double damping = 2.0 * l.dampingRatio() * Math.sqrt(rate * sprungLoad / 9.80665);
         SteeringMount steering = front
            ? new SteeringMount(mechanism("carriage", l.carriageMass()), mechanism("knuckle", l.knuckleMass()), l.maxKnuckle(), l.servo(), 8, 2, 12.0, 12.0)
            : null;
         WheelMount mount = new WheelMount(
            site.id(),
            site.hub(),
            l.radius(),
            l.width(),
            l.wheelMass(),
            l.minTravel(),
            l.maxTravel(),
            rate,
            damping,
            l.restTravel() - sprungLoad / rate,
            0.9,
            0.015,
            steering
         );
         wheels.add(mount.withTire(l.tire()));
      }

      return new WheeledVehicleDefinition(id, fixed, wheels, 0.55, 0.01, l.ackermann());
   }

   private static List<RigidPart> mechanism(String id, double kilograms) {
      ArrayList<RigidPart> parts = new ArrayList<>();

      for (int x : new int[]{-1, 1}) {
         for (int z : new int[]{-1, 1}) {
            parts.add(box(id + x + z, kilograms / 4.0, new Vec3(x * 0.09, 0.0, z * 0.16), new Vec3(0.035, 0.065, 0.065)));
         }
      }

      return parts;
   }

   private static List<RigidPart> fixed(Map<String, List<CubeVehicleBuilder.Cube>> groups, Map<String, Double> masses, List<RigidPart> machinery) {
      ArrayList<RigidPart> result = new ArrayList<>();
      groups.forEach((category, cs) -> {
         double volume = cs.stream().mapToDouble(CubeVehicleBuilder.Cube::volume).sum();

         for (CubeVehicleBuilder.Cube c : cs) {
            result.add(new RigidPart(category + "/" + c.id(), c.box(), masses.get(category) * c.volume() / volume, c.center(), c.rotation()));
         }
      });
      result.addAll(machinery);
      return List.copyOf(result);
   }

   private static Vec3 center(List<CubeVehicleBuilder.Cube> cs) {
      double volume = cs.stream().mapToDouble(CubeVehicleBuilder.Cube::volume).sum();
      Vec3 result = Vec3.ZERO;

      for (CubeVehicleBuilder.Cube c : cs) {
         result = result.add(c.center().multiply(c.volume() / volume));
      }

      return result;
   }

   private static void calibrateCategories(Map<String, List<CubeVehicleBuilder.Cube>> groups, Map<String, Double> masses, Vec3 remaining) {
      LinkedHashMap<String, Double> original = new LinkedHashMap<>(masses);
      LinkedHashSet<String> free = new LinkedHashSet<>(groups.keySet());
      LinkedHashMap<String, Vec3> moments = new LinkedHashMap<>();
      groups.forEach((namex, cs) -> {
         Vec3 c = center((List<CubeVehicleBuilder.Cube>)cs);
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

      masses.clear();
      masses.putAll(original);
      System.err.println("[ivf] category CG calibration impossible, nominal masses kept: " + original + " moments " + moments + " left " + remaining);
   }

   private static List<RigidPart> centerLaterally(List<RigidPart> parts, double otherLateral) {
      double[][] g = new double[4][4];
      double lateral = otherLateral;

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

   record Cube(String mesh, String id, Vec3 center, Vec3 half, Quat rotation) {
      double volume() {
         return 8.0 * this.half.x() * this.half.y() * this.half.z();
      }

      ShapeSpec.Box box() {
         return new ShapeSpec.Box(this.half);
      }

      ShapeChild child() {
         return new ShapeChild(this.id, this.center, this.rotation, this.box());
      }
   }

   record Layout(
      List<CubeVehicleBuilder.Cube> cubes,
      Function<CubeVehicleBuilder.Cube, String> category,
      Map<String, Double> categoryMasses,
      List<RigidPart> machinery,
      List<HumveeSpec.Panel> panels,
      List<CubeVehicleBuilder.WheelSite> wheels,
      double radius,
      double width,
      double wheelMass,
      double carriageMass,
      double knuckleMass,
      double curbMass,
      Vec3 targetCg,
      double frontShare,
      double restTravel,
      double minTravel,
      double maxTravel,
      double frontSpring,
      double rearSpring,
      double dampingRatio,
      AckermannSteering ackermann,
      double maxKnuckle,
      HingeServoSettings servo,
      TireSpec tire
   ) {
   }

   record WheelSite(String id, Vec3 hub) {
   }
}
