package ivf.physics.tracks;

import ivf.physics.body.RigidPart;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

public final class Bmp2Spec {
   public static final double MASS = 14300.0;
   public static final double PITCH = 0.175;
   public static final double TRACK_X = 1.69459;
   public static final double ROLLER_X = 1.63295;
   public static final double LINK_MASS = 7.108235294117647;
   public static final double TRACK_PADDING = 0.038;
   public static final double SHOE_HALF_WIDTH = 0.176343;
   public static final double SHOE_HALF_THICKNESS = 0.033;
   public static final double SPRING_RATE = 130000.0;
   public static final double IDLER_PRELOAD = 0.0;
   public static final double REVERSE_BEND = 0.12;
   public static final double LINK_SWEEP = 0.025;
   public static final double ANGULAR_ADVANCE = 0.4;
   public static final double RECOIL_IMPULSE = 450.0;
   public static final Vec3 TURRET = new Vec3(0.0, 2.21388, -0.09165);
   public static final Vec3 GUN_PIVOT = new Vec3(-0.02606, 0.35147, 0.92878);
   public static final double DEPRESSION = -5.0;
   public static final double ELEVATION = 74.0;
   public static final double TRAVERSE_RATE = 35.0;
   public static final double ELEVATION_RATE = 6.0;
   public static final List<Vec3> SEATS = List.of(
      new Vec3(0.90525, 1.31604, 2.45836),
      new Vec3(-0.65748, 1.5418, -0.30133),
      new Vec3(0.65231, 1.5418, -0.30133),
      new Vec3(0.90525, 1.31604, 1.60828),
      new Vec3(0.41296, 1.14035, -1.60204),
      new Vec3(-0.41296, 1.14035, -1.60204),
      new Vec3(0.41296, 1.14035, -2.46727),
      new Vec3(-0.41296, 1.14035, -2.46727),
      new Vec3(0.41296, 1.14035, -2.02704),
      new Vec3(-0.41296, 1.14035, -2.02704)
   );
   private static final List<TrackLoop.Roller> ROLLERS = List.of(
      roller(0.62565, 2.67884, 0.3785),
      roller(0.62565, 1.86156, 0.3785),
      roller(0.62565, 1.05073, 0.3785),
      roller(0.62565, 0.24464, 0.3785),
      roller(0.62565, -0.67842, 0.3785),
      roller(0.62565, -1.56767, 0.3785),
      roller(1.12766, -2.39868, 0.374),
      roller(1.43938, -1.27386, 0.159),
      roller(1.43938, 0.66997, 0.159),
      roller(1.43938, 2.22798, 0.159),
      roller(1.23383, 3.63253, 0.3435)
   );
   private static final TrackLoop.Layout LOOP = TrackLoop.assemble(ROLLERS, 6, 0.175, 0.038, 0.18, 85);
   private static final List<QmpBmp2Geometry.Solid> SOLIDS = QmpBmp2Geometry.solids();
   private static final List<Vec3> VISUAL_WHEELS = List.of(
      new Vec3(1.60477, 0.63383, 2.67947),
      new Vec3(1.60477, 0.63383, 1.86697),
      new Vec3(1.60477, 0.63383, 1.05447),
      new Vec3(1.60477, 0.63383, 0.24197),
      new Vec3(1.60477, 0.63383, -0.66428),
      new Vec3(1.60477, 0.63383, -1.56428),
      new Vec3(1.60556, 1.14343, -2.40008),
      new Vec3(1.61563, 1.44477, -1.26972),
      new Vec3(1.61563, 1.44477, 0.66778),
      new Vec3(1.61563, 1.44477, 2.23028),
      new Vec3(1.61244, 1.23227, 3.63653)
   );

   public static double contactRadius(int wheel) {
      return QmpTread.RADIUS[wheel] + 0.078125;
   }

   public static List<QmpBmp2Geometry.Solid> solids() {
      return SOLIDS;
   }

   public static List<TrackLoop.Roller> rollers() {
      return ROLLERS;
   }

   public static TrackLoop.Layout loop() {
      return LOOP;
   }

   public static double rollerMass(int index) {
      return index < 6 ? 60.0 : (index == 6 ? 125.0 : (index == 10 ? 100.0 : 12.0));
   }

   public static double runningMass() {
      return 2.0 * (LOOP.links().size() * 7.108235294117647 + IntStream.range(0, 11).mapToDouble(Bmp2Spec::rollerMass).sum());
   }

   public static double springRest(int index) {
      ArrayList<RigidPart> sprung = new ArrayList<>(parts("hull", 14300.0 - runningMass() - 1020.0, Vec3.ZERO));
      sprung.addAll(parts("turret", 900.0, TURRET));
      sprung.addAll(parts("gun", 120.0, TURRET));
      double mass = sprung.stream().mapToDouble(RigidPart::mass).sum();
      double moment = MassProperties.from(sprung.stream().map(RigidPart::material).toList()).center().z() * mass;

      for (int i = 6; i < 11; i++) {
         mass += 2.0 * rollerMass(i);
         moment += 2.0 * rollerMass(i) * LOOP.rollers().get(i).center().z();
      }

      double mean = ROLLERS.subList(0, 6).stream().mapToDouble(r -> r.center().z()).average().orElseThrow();
      double spread = ROLLERS.subList(0, 6).stream().mapToDouble(r -> Math.pow(r.center().z() - mean, 2.0)).sum();
      double load = mass * 9.80665 / 12.0 + 9.80665 * (moment - mass * mean) * (ROLLERS.get(index).center().z() - mean) / (2.0 * spread);
      return -load / 130000.0;
   }

   public static double damping(int index) {
      return index != 0 && index != 1 && index != 5 ? 1000.0 : 18000.0;
   }

   public static List<RigidPart> parts(String group, double mass, Vec3 offset) {
      return parts(group, null, mass, offset);
   }

   public static List<RigidPart> parts(String group, String mesh, double mass, Vec3 offset) {
      List<QmpBmp2Geometry.Solid> solids = SOLIDS.stream().filter(s -> s.group().equals(group) && (mesh == null || s.mesh().equals(mesh))).toList();
      double volume = solids.stream().mapToDouble(s -> s.shape().volume()).sum();
      double remaining = group.equals("hull") ? mass - 700.0 : mass;
      ArrayList<RigidPart> result = new ArrayList<>(
         solids.stream().map(s -> new RigidPart(s.id(), s.shape(), remaining * s.shape().volume() / volume, offset, Quat.IDENTITY)).toList()
      );
      if (group.equals("hull")) {
         result.add(new RigidPart("hull/engine-core", new ShapeSpec.Box(new Vec3(0.5, 0.38, 0.56)), 700.0, new Vec3(-0.27963, 1.33862, 2.88356), Quat.IDENTITY));
      }

      return List.copyOf(result);
   }

   public static Vec3 visualWheel(int index, int side) {
      Vec3 v = VISUAL_WHEELS.get(index);
      return side == 0 ? v : new Vec3(-v.x(), v.y(), v.z());
   }

   private static TrackLoop.Roller roller(double y, double z, double r) {
      return new TrackLoop.Roller(new Vec3(0.0, y, z), r);
   }

   private Bmp2Spec() {
   }
}
