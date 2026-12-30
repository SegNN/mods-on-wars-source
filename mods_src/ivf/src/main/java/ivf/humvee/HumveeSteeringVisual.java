package ivf.humvee;

import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.WorldSnapshot;
import ivf.render.scene.RenderAssembly;
import java.util.List;
import java.util.Objects;

public final class HumveeSteeringVisual {
   public static final Vec3 PIVOT = new Vec3(0.865835, 1.52207125, 0.755483).multiply(1.0);
   public static final Vec3 AXIS = new Vec3(0.0, 0.186624, -0.3957).normalized();
   public static final double MAX_ANGLE = Math.PI * 5.0 / 2.0;
   public static final double RATIO = (Math.PI * 5.0 / 2.0) / HumveeSpec.MAX_CENTER_STEERING;
   public static final HumveeSteeringVisual.Spec HUMVEE = new HumveeSteeringVisual.Spec(PIVOT, AXIS, 3.89168, HumveeSpec.MAX_CENTER_STEERING, 2.5);
   public static final HumveeSteeringVisual.Spec M939 = new HumveeSteeringVisual.Spec(
      M939Spec.STEERING_PIVOT, M939Spec.STEERING_AXIS, M939Spec.WHEELBASE, M939Spec.MAX_CENTER_STEERING, 3.5
   );
   public static final HumveeSteeringVisual.Spec TOYOTA = new HumveeSteeringVisual.Spec(
      ToyotaSpec.STEERING_PIVOT, ToyotaSpec.STEERING_AXIS, 3.8812499999999996, ToyotaSpec.MAX_CENTER_STEERING, 3.0
   );
   public static final HumveeSteeringVisual.Spec SCOUT = new HumveeSteeringVisual.Spec(
      ScoutSpec.STEERING_PIVOT, ScoutSpec.STEERING_AXIS, ScoutSpec.WHEELBASE, ScoutSpec.MAX_CENTER_STEERING, 3.8
   );
   public static final HumveeSteeringVisual.Spec MERC230 = new HumveeSteeringVisual.Spec(
      Merc230Spec.STEERING_PIVOT, Merc230Spec.STEERING_AXIS, Merc230Spec.WHEELBASE, Merc230Spec.MAX_CENTER_STEERING, 3.5
   );
   public static final HumveeSteeringVisual.Spec MUSTANG69 = new HumveeSteeringVisual.Spec(
      MustangSpec.STEERING_PIVOT, MustangSpec.STEERING_AXIS, MustangSpec.WHEELBASE, MustangSpec.MAX_CENTER_STEERING, 3.5
   );
   public static final HumveeSteeringVisual.Spec UAZ469 = new HumveeSteeringVisual.Spec(
      Uaz469Spec.STEERING_PIVOT, Uaz469Spec.STEERING_AXIS, Uaz469Spec.WHEELBASE, Uaz469Spec.MAX_CENTER_STEERING, 3.5
   );
   public static final HumveeSteeringVisual.Spec UAZ452 = new HumveeSteeringVisual.Spec(
      Uaz452Spec.STEERING_PIVOT, Uaz452Spec.STEERING_AXIS, Uaz452Spec.WHEELBASE, Uaz452Spec.MAX_CENTER_STEERING, 3.8
   );
   public static final HumveeSteeringVisual.Spec VAZ2107 = new HumveeSteeringVisual.Spec(
      Vaz2107Spec.STEERING_PIVOT, Vaz2107Spec.STEERING_AXIS, Vaz2107Spec.WHEELBASE, Vaz2107Spec.MAX_CENTER_STEERING, 3.6
   );
   public static final HumveeSteeringVisual.Spec PAZ3205 = new HumveeSteeringVisual.Spec(
      Paz3205Spec.STEERING_PIVOT, Paz3205Spec.STEERING_AXIS, Paz3205Spec.WHEELBASE, Paz3205Spec.MAX_CENTER_STEERING, 4.5
   );
   public static final HumveeSteeringVisual.Spec GAZELLE = new HumveeSteeringVisual.Spec(
      GazelleSpec.STEERING_PIVOT, GazelleSpec.STEERING_AXIS, GazelleSpec.WHEELBASE, GazelleSpec.MAX_CENTER_STEERING, 3.5
   );
   public static final HumveeSteeringVisual.Spec LANDCRUISER = new HumveeSteeringVisual.Spec(
      LandCruiserSpec.STEERING_PIVOT, LandCruiserSpec.STEERING_AXIS, LandCruiserSpec.WHEELBASE, LandCruiserSpec.MAX_CENTER_STEERING, 3.6
   );
   public static final HumveeSteeringVisual.Spec SUBURBAN = new HumveeSteeringVisual.Spec(
      SuburbanSpec.STEERING_PIVOT, SuburbanSpec.STEERING_AXIS, SuburbanSpec.WHEELBASE, SuburbanSpec.MAX_CENTER_STEERING, 3.3
   );
   public static final HumveeSteeringVisual.Spec QUAD = new HumveeSteeringVisual.Spec(
      QuadSpec.STEERING_PIVOT, QuadSpec.STEERING_AXIS, QuadSpec.WHEELBASE, QuadSpec.MAX_CENTER_STEERING, 0.25
   );

   public static HumveeSteeringVisual.Spec of(HumveeVariant variant) {
      CubeVehicle c = variant.cube();
      return c != null ? c.steering() : HUMVEE;
   }

   private HumveeSteeringVisual() {
   }

   public static RenderAssembly.Animation animation(HumveeRig rig) {
      String root = rig.car().chassis().id();
      HumveeSteeringVisual.Spec spec = of(rig.variant());
      List<HumveeSteeringVisual.Knuckle> knuckles = rig.car()
         .wheels()
         .stream()
         .filter(w -> w.steering() != null)
         .map(w -> new HumveeSteeringVisual.Knuckle(w.steering().knuckle().id(), w.definition().hub().x()))
         .toList();
      return frame -> pose(spec, frame.snapshot(), root, knuckles);
   }

   public static RenderAssembly.LocalPose pose(WorldSnapshot frame, String root, List<HumveeSteeringVisual.Knuckle> knuckles) {
      return pose(HUMVEE, frame, root, knuckles);
   }

   public static RenderAssembly.LocalPose pose(HumveeSteeringVisual.Spec spec, WorldSnapshot frame, String root, List<HumveeSteeringVisual.Knuckle> knuckles) {
      Quat rotation = Quat.axisAngle(spec.axis(), angle(spec, frame, root, knuckles));
      return new RenderAssembly.LocalPose(spec.pivot().subtract(rotation.rotate(spec.pivot())), rotation);
   }

   public static double angle(WorldSnapshot frame, String root, List<HumveeSteeringVisual.Knuckle> knuckles) {
      return angle(HUMVEE, frame, root, knuckles);
   }

   public static double angle(HumveeSteeringVisual.Spec spec, WorldSnapshot frame, String root, List<HumveeSteeringVisual.Knuckle> knuckles) {
      if (knuckles.size() != 1 && knuckles.size() != 2 && knuckles.size() != 4) {
         throw new IllegalArgumentException("Two front steering knuckles required");
      } else {
         BodyState hull = Objects.requireNonNull(frame.bodies().get(root), "Missing chassis pose");
         double sum = 0.0;
         int front = Math.min(2, knuckles.size());

         for (HumveeSteeringVisual.Knuckle k : knuckles.subList(0, front)) {
            BodyState knuckle = Objects.requireNonNull(frame.bodies().get(k.body()), "Missing steering pose");
            Vec3 forward = hull.rotation().conjugate().multiply(knuckle.rotation()).rotate(Vec3.Z);
            double tangent = Math.tan(Math.atan2(forward.x(), forward.z()));
            sum += Math.atan2(spec.wheelbase() * tangent, spec.wheelbase() + k.hubX() * tangent);
         }

         double center = Math.max(-spec.maxCenterSteering(), Math.min(spec.maxCenterSteering(), sum / front));
         return center * spec.ratio();
      }
   }

   public record Knuckle(String body, double hubX) {
      public Knuckle(String body, double hubX) {
         if (body != null && !body.isBlank() && Double.isFinite(hubX)) {
            this.body = body;
            this.hubX = hubX;
         } else {
            throw new IllegalArgumentException("Steering knuckle");
         }
      }
   }

   public record Spec(Vec3 pivot, Vec3 axis, double wheelbase, double maxCenterSteering, double lockToLockTurns) {
      public double maxAngle() {
         return Math.PI * this.lockToLockTurns;
      }

      public double ratio() {
         return this.maxAngle() / this.maxCenterSteering;
      }
   }
}
