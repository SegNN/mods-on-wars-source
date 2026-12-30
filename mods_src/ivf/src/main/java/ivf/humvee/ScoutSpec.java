package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.AckermannSteering;
import ivf.physics.vehicle.Differential;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.List;
import java.util.Map;

public final class ScoutSpec {
   public static final double CURB_MASS = 1637.0;
   public static final double RADIUS = ScoutGeometry.WHEELS.get(0).radius();
   public static final double WIDTH = ScoutGeometry.WHEELS.get(0).width();
   public static final double WHEEL_MASS = 34.0;
   public static final double REAL_RADIUS = 0.365;
   public static final double HUB_X = ScoutGeometry.WHEELS.get(0).hub().x();
   public static final double HUB_Y = ScoutGeometry.WHEELS.get(0).hub().y();
   public static final double FRONT_Z = ScoutGeometry.WHEELS.get(0).hub().z();
   public static final double REAR_Z = ScoutGeometry.WHEELS.get(2).hub().z();
   public static final double WHEELBASE = FRONT_Z - REAR_Z;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(REAR_Z, WHEELBASE);
   public static final SteeringLock LOCK = SteeringLock.of("scout", 2.54, 5.6, true, WHEELBASE, 2.0 * HUB_X, WIDTH);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(HUB_X, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.3;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.8;
   public static final double REST_TRAVEL = -0.06;
   public static final double MIN_TRAVEL = -0.28;
   public static final double MAX_TRAVEL = 0.14;
   public static final double ROOT_GROUND = RADIUS - HUB_Y - -0.06;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 52000.0;
   public static final double REAR_SPRING = 50000.0;
   public static final double FRONT_ANTI_ROLL = 21000.0;
   public static final double REAR_ANTI_ROLL = 16000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 0.88;
   public static final double FRONT_AXLE_SHARE = 0.52;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.88 - ROOT_GROUND, REAR_Z + 0.52 * WHEELBASE);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 12.0;
   public static final double KNUCKLE_MASS = 12.0;
   public static final String MODEL = "ivf:objmodels/scout/scout.obj";
   public static final String WHEEL_MODEL = "ivf:objmodels/scout/scout_wheel.obj";
   public static final String TEXTURE = "ivf:textures/scout/scout_blue.png";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 0.3, 2.85);
   public static final Vec3 ENGINE_HALF = new Vec3(0.32, 0.28, 0.42);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, 0.1, 1.55);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.2, 0.14, 0.45);
   public static final Vec3 FRONT_AXLE_CENTER = new Vec3(0.0, 0.0, FRONT_Z);
   public static final Vec3 FRONT_AXLE_HALF = new Vec3(0.45, 0.12, 0.14);
   public static final Vec3 REAR_AXLE_CENTER = new Vec3(0.0, 0.0, REAR_Z);
   public static final Vec3 REAR_AXLE_HALF = new Vec3(0.45, 0.12, 0.14);
   public static final Vec3 FUEL_CENTER = new Vec3(0.0, 0.05, -0.85);
   public static final Vec3 FUEL_HALF = new Vec3(0.38, 0.1, 0.4);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 0.5, 3.35);
   public static final Vec3 COOLING_HALF = new Vec3(0.4, 0.26, 0.05);
   public static final double DOOR_MASS = 24.0;
   public static final double DOOR_OPEN_DEGREES = 75.0;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", ScoutGeometry.DOOR_LEFT_HINGE, Vec3.Y, Math.toRadians(-75.0), 24.0),
      new HumveeSpec.Panel("door_right", ScoutGeometry.DOOR_RIGHT_HINGE, Vec3.Y, Math.toRadians(75.0), 24.0)
   );
   public static final List<VehicleSeat> SEAT_SPECS = List.of(
      VehicleSeat.sitting(ScoutGeometry.SEATS.get(0).anchor(), Double.NaN), VehicleSeat.sitting(ScoutGeometry.SEATS.get(1).anchor(), Double.NaN)
   );
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = ScoutGeometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = ScoutGeometry.STEERING_AXIS;
   public static final double STEERING_RIM_RADIUS = 0.265751175;
   private static final List<CubeVehicleBuilder.Cube> CUBES = MtsCar.cubes(ScoutGeometry.solids());
   static final CubeVehicle VEHICLE = new MtsCar(
         "International Scout",
         "ivf:objmodels/scout/scout.obj",
         "ivf:textures/scout/scout_blue.png",
         null,
         RADIUS,
         CUBES,
         SEAT_SPECS,
         PANELS,
         1637.0,
         TARGET_CG,
         ENGINE_CENTER,
         ScoutGeometry.BODY_MIN,
         ScoutGeometry.BODY_MAX,
         () -> VehicleProfile.SCOUT,
         () -> HumveeSteeringVisual.SCOUT,
         ScoutSpec::build,
         new MtsCar.Skin(0.15, 6.0, 1.5, l -> l.y() > 0.953125 && (l.z() > 1.45 && l.z() < 1.95 || l.z() > 0.6 && l.z() < 0.85))
      )
      .ownWheel("ivf:objmodels/scout/scout_wheel.obj");

   private ScoutSpec() {
   }

   private static String category(CubeVehicleBuilder.Cube c) {
      double y = c.center().y();
      double z = c.center().z();
      return y < 0.15 ? "frame" : (z > 1.85 ? "front" : (z > 0.65 ? "cabin" : "rear"));
   }

   private static WheeledVehicleDefinition build(String id) {
      List<RigidPart> machinery = List.of(
         box("engine", 190.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 110.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("front-axle", 60.0, FRONT_AXLE_CENTER, FRONT_AXLE_HALF),
         box("rear-axle", 55.0, REAR_AXLE_CENTER, REAR_AXLE_HALF),
         box("fuel-fluids", 60.0, FUEL_CENTER, FUEL_HALF),
         box("cooling-battery", 35.0, COOLING_CENTER, COOLING_HALF)
      );
      return MtsCar.build(
         id,
         CUBES,
         ScoutSpec::category,
         Map.of("frame", 320.0, "front", 140.0, "cabin", 240.0, "rear", 210.0),
         machinery,
         PANELS,
         ScoutGeometry.WHEELS,
         new MtsCar.Chassis(
            RADIUS,
            WIDTH,
            34.0,
            12.0,
            12.0,
            1637.0,
            TARGET_CG,
            0.52,
            -0.06,
            -0.28,
            0.14,
            52000.0,
            50000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(100000.0, 900.0, 2000.0),
            0.0
         )
      );
   }

   private static RigidPart box(String id, double mass, Vec3 p, Vec3 half) {
      return CubeVehicleBuilder.box(id, mass, p, half);
   }
}
