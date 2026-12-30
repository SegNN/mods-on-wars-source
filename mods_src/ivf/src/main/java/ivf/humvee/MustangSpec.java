package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.AckermannSteering;
import ivf.physics.vehicle.Differential;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.List;
import java.util.Map;

public final class MustangSpec {
   public static final double CURB_MASS = 2020.0;
   public static final double RADIUS = MustangGeometry.WHEELS.get(0).radius();
   public static final double WIDTH = MustangGeometry.WHEELS.get(0).width();
   public static final double WHEEL_MASS = 32.0;
   public static final double REAL_RADIUS = 0.3345;
   public static final double HUB_X = MustangGeometry.WHEELS.get(0).hub().x();
   public static final double HUB_Y = MustangGeometry.WHEELS.get(0).hub().y();
   public static final double FRONT_Z = MustangGeometry.WHEELS.get(0).hub().z();
   public static final double REAR_Z = MustangGeometry.WHEELS.get(2).hub().z();
   public static final double WHEELBASE = FRONT_Z - REAR_Z;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(REAR_Z, WHEELBASE);
   public static final SteeringLock LOCK = SteeringLock.of("fordmustang69", 2.743, 5.8, true, WHEELBASE, 2.0 * HUB_X, WIDTH);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(HUB_X, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.2;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.5;
   public static final double REST_TRAVEL = -0.06;
   public static final double MIN_TRAVEL = -0.25;
   public static final double MAX_TRAVEL = 0.12;
   public static final double ROOT_GROUND = RADIUS - HUB_Y - -0.06;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 70000.0;
   public static final double REAR_SPRING = 55000.0;
   public static final double FRONT_ANTI_ROLL = 28000.0;
   public static final double REAR_ANTI_ROLL = 18000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 0.7;
   public static final double FRONT_AXLE_SHARE = 0.56;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.7 - ROOT_GROUND, REAR_Z + 0.56 * WHEELBASE);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 12.0;
   public static final double KNUCKLE_MASS = 12.0;
   public static final String MODEL = "ivf:objmodels/fordmustang69/fordmustang69.obj";
   public static final String WHEEL_MODEL = "ivf:objmodels/fordmustang69/fordmustang69_wheel.obj";
   public static final String TEXTURE = "ivf:textures/fordmustang69/fordmustang69_red.png";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 0.45, 3.5);
   public static final Vec3 ENGINE_HALF = new Vec3(0.38, 0.3, 0.5);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, 0.05, 2.35);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.2, 0.15, 0.45);
   public static final Vec3 FRONT_AXLE_CENTER = new Vec3(0.0, 0.0, FRONT_Z);
   public static final Vec3 FRONT_AXLE_HALF = new Vec3(0.45, 0.12, 0.15);
   public static final Vec3 REAR_AXLE_CENTER = new Vec3(0.0, 0.0, REAR_Z);
   public static final Vec3 REAR_AXLE_HALF = new Vec3(0.5, 0.12, 0.2);
   public static final Vec3 FUEL_CENTER = new Vec3(0.0, 0.12, -0.85);
   public static final Vec3 FUEL_HALF = new Vec3(0.4, 0.1, 0.45);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 0.55, 4.3);
   public static final Vec3 COOLING_HALF = new Vec3(0.45, 0.22, 0.05);
   public static final double DOOR_MASS = 30.0;
   public static final double DOOR_OPEN_DEGREES = 75.0;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", MustangGeometry.DOOR_LEFT_HINGE, Vec3.Y, Math.toRadians(-75.0), 30.0),
      new HumveeSpec.Panel("door_right", MustangGeometry.DOOR_RIGHT_HINGE, Vec3.Y, Math.toRadians(75.0), 30.0)
   );
   public static final List<VehicleSeat> SEAT_SPECS = MustangGeometry.SEATS
      .stream()
      .map(s -> new VehicleSeat(s.anchor(), false, Double.NaN, new Vec3(0.0, 0.25, 0.0), new Vec3(0.28, 0.55, 0.5)))
      .toList();
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = MustangGeometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = MustangGeometry.STEERING_AXIS;
   public static final double STEERING_RIM_RADIUS = 0.336024346;
   private static final List<CubeVehicleBuilder.Cube> CUBES = MtsCar.cubes(MustangGeometry.solids());
   static final CubeVehicle VEHICLE = new MtsCar(
         "Ford Mustang 1969",
         "ivf:objmodels/fordmustang69/fordmustang69.obj",
         "ivf:textures/fordmustang69/fordmustang69_red.png",
         null,
         RADIUS,
         CUBES,
         SEAT_SPECS,
         PANELS,
         2020.0,
         TARGET_CG,
         ENGINE_CENTER,
         MustangGeometry.BODY_MIN,
         MustangGeometry.BODY_MAX,
         () -> VehicleProfile.MUSTANG69,
         () -> HumveeSteeringVisual.MUSTANG69,
         MustangSpec::build,
         new MtsCar.Skin(0.1, 5.0, 1.2, l -> l.y() > 0.872956 && l.y() < 1.5625 && l.z() > -1.0 && l.z() < 2.4)
      )
      .ownWheel("ivf:objmodels/fordmustang69/fordmustang69_wheel.obj");

   private MustangSpec() {
   }

   private static String category(CubeVehicleBuilder.Cube c) {
      double y = c.center().y();
      double z = c.center().z();
      return y < 0.1 ? "frame" : (z > 2.45 ? "front" : (z > 0.9 ? "cabin" : "rear"));
   }

   private static WheeledVehicleDefinition build(String id) {
      List<RigidPart> machinery = List.of(
         box("engine", 280.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 75.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("front-axle", 55.0, FRONT_AXLE_CENTER, FRONT_AXLE_HALF),
         box("rear-axle", 95.0, REAR_AXLE_CENTER, REAR_AXLE_HALF),
         box("fuel-fluids", 70.0, FUEL_CENTER, FUEL_HALF),
         box("cooling-battery", 45.0, COOLING_CENTER, COOLING_HALF)
      );
      return MtsCar.build(
         id,
         CUBES,
         MustangSpec::category,
         Map.of("frame", 380.0, "front", 220.0, "cabin", 340.0, "rear", 224.0),
         machinery,
         PANELS,
         MustangGeometry.WHEELS,
         new MtsCar.Chassis(
            RADIUS,
            WIDTH,
            32.0,
            12.0,
            12.0,
            2020.0,
            TARGET_CG,
            0.56,
            -0.06,
            -0.25,
            0.12,
            70000.0,
            55000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(110000.0, 1000.0, 2200.0),
            9.5
         )
      );
   }

   private static RigidPart box(String id, double mass, Vec3 p, Vec3 half) {
      return CubeVehicleBuilder.box(id, mass, p, half);
   }
}
