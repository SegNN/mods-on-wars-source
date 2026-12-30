package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.AckermannSteering;
import ivf.physics.vehicle.Differential;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.List;
import java.util.Map;

public final class QuadSpec {
   public static final double CURB_MASS = 350.0;
   public static final double RADIUS = QuadGeometry.WHEELS.get(0).radius();
   public static final double WIDTH = QuadGeometry.WHEELS.get(0).width();
   public static final double WHEEL_MASS = 9.0;
   public static final double REAL_RADIUS = 0.32;
   public static final double HUB_X = QuadGeometry.WHEELS.get(0).hub().x();
   public static final double HUB_Y = QuadGeometry.WHEELS.get(0).hub().y();
   public static final double FRONT_Z = QuadGeometry.WHEELS.get(0).hub().z();
   public static final double REAR_Z = QuadGeometry.WHEELS.get(2).hub().z();
   public static final double WHEELBASE = FRONT_Z - REAR_Z;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(REAR_Z, WHEELBASE);
   public static final SteeringLock LOCK = SteeringLock.of("quad", 1.2, 3.0, false, WHEELBASE, 2.0 * HUB_X, WIDTH);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(HUB_X, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 0.8;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 0.25;
   public static final double REST_TRAVEL = -0.04;
   public static final double MIN_TRAVEL = -0.18;
   public static final double MAX_TRAVEL = 0.1;
   public static final double ROOT_GROUND = RADIUS - HUB_Y - -0.04;
   public static final double SUSPENSION_DAMPING_RATIO = 0.8;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.5;
   public static final double FRONT_SPRING = 11000.0;
   public static final double REAR_SPRING = 13500.0;
   public static final double FRONT_ANTI_ROLL = 4400.0;
   public static final double REAR_ANTI_ROLL = 4000.0;
   public static final Differential DIFFERENTIAL = new Differential(3.0);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 0.58;
   public static final double FRONT_AXLE_SHARE = 0.53;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.58 - ROOT_GROUND, REAR_Z + 0.53 * WHEELBASE);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 3.0;
   public static final double KNUCKLE_MASS = 3.0;
   public static final String MODEL = "ivf:objmodels/quad/quad.obj";
   public static final String WHEEL_MODEL = "ivf:objmodels/quad/quad_wheel.obj";
   public static final String TEXTURE = "ivf:textures/quad/quad_white.png";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 0.3, 0.6);
   public static final Vec3 ENGINE_HALF = new Vec3(0.2, 0.17, 0.25);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, 0.16, 0.8);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.15, 0.1, 0.3);
   public static final Vec3 FRONT_AXLE_CENTER = new Vec3(0.0, 0.12, FRONT_Z);
   public static final Vec3 FRONT_AXLE_HALF = new Vec3(0.3, 0.05, 0.1);
   public static final Vec3 REAR_AXLE_CENTER = new Vec3(0.0, 0.12, REAR_Z);
   public static final Vec3 REAR_AXLE_HALF = new Vec3(0.35, 0.06, 0.1);
   public static final Vec3 FUEL_CENTER = new Vec3(0.0, 0.5, 0.9);
   public static final Vec3 FUEL_HALF = new Vec3(0.2, 0.12, 0.2);
   public static final Vec3 BATTERY_CENTER = new Vec3(0.0, 0.42, -0.2);
   public static final Vec3 BATTERY_HALF = new Vec3(0.12, 0.08, 0.1);
   public static final List<VehicleSeat> SEAT_SPECS = List.of(VehicleSeat.saddle(QuadGeometry.SEATS.get(0).anchor(), Double.NaN));
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = QuadGeometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = QuadGeometry.STEERING_AXIS;
   public static final double STEERING_RIM_RADIUS = 0.40625;
   private static final List<CubeVehicleBuilder.Cube> CUBES = MtsCar.cubes(QuadGeometry.solids());
   static final CubeVehicle VEHICLE = new MtsCar(
         "Quad bike",
         "ivf:objmodels/quad/quad.obj",
         "ivf:textures/quad/quad_white.png",
         null,
         RADIUS,
         CUBES,
         SEAT_SPECS,
         List.of(),
         350.0,
         TARGET_CG,
         ENGINE_CENTER,
         QuadGeometry.BODY_MIN,
         QuadGeometry.BODY_MAX,
         () -> VehicleProfile.QUAD,
         () -> HumveeSteeringVisual.QUAD,
         QuadSpec::build,
         new MtsCar.Skin(0.45, 4.0, 2.0, l -> false)
      )
      .ownWheel("ivf:objmodels/quad/quad_wheel.obj");

   private QuadSpec() {
   }

   private static String category(CubeVehicleBuilder.Cube c) {
      double y = c.center().y();
      double z = c.center().z();
      return y < 0.45 ? "frame" : (z > 0.9 ? "front" : (z < 0.1 ? "rear" : "cabin"));
   }

   private static WheeledVehicleDefinition build(String id) {
      List<RigidPart> machinery = List.of(
         box("engine", 48.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 30.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("front-axle", 10.0, FRONT_AXLE_CENTER, FRONT_AXLE_HALF),
         box("rear-axle", 16.0, REAR_AXLE_CENTER, REAR_AXLE_HALF),
         box("fuel", 8.0, FUEL_CENTER, FUEL_HALF),
         box("battery", 6.0, BATTERY_CENTER, BATTERY_HALF)
      );
      return MtsCar.build(
         id,
         CUBES,
         QuadSpec::category,
         Map.of("frame", 110.0, "front", 35.0, "cabin", 30.0, "rear", 17.0),
         machinery,
         List.of(),
         QuadGeometry.WHEELS,
         new MtsCar.Chassis(
            RADIUS,
            WIDTH,
            9.0,
            3.0,
            3.0,
            350.0,
            TARGET_CG,
            0.53,
            -0.04,
            -0.18,
            0.1,
            11000.0,
            13500.0,
            0.8,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(20000.0, 300.0, 500.0),
            0.0
         )
      );
   }

   private static RigidPart box(String id, double mass, Vec3 p, Vec3 half) {
      return CubeVehicleBuilder.box(id, mass, p, half);
   }
}
