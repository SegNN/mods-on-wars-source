package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.AckermannSteering;
import ivf.physics.vehicle.Differential;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.List;
import java.util.Map;

public final class Merc230Spec {
   public static final double CURB_MASS = 1637.0;
   public static final double RADIUS = Merc230Geometry.WHEELS.get(0).radius();
   public static final double WIDTH = Merc230Geometry.WHEELS.get(0).width();
   public static final double WHEEL_MASS = 28.0;
   public static final double REAL_RADIUS = 0.3067;
   public static final double HUB_X = Merc230Geometry.WHEELS.get(0).hub().x();
   public static final double HUB_Y = Merc230Geometry.WHEELS.get(0).hub().y();
   public static final double FRONT_Z = Merc230Geometry.WHEELS.get(0).hub().z();
   public static final double REAR_Z = Merc230Geometry.WHEELS.get(2).hub().z();
   public static final double WHEELBASE = FRONT_Z - REAR_Z;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(REAR_Z, WHEELBASE);
   public static final SteeringLock LOCK = SteeringLock.of("merc230", 2.795, 5.7, true, WHEELBASE, 2.0 * HUB_X, WIDTH);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(HUB_X, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.2;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.5;
   public static final double REST_TRAVEL = -0.06;
   public static final double MIN_TRAVEL = -0.26;
   public static final double MAX_TRAVEL = 0.13;
   public static final double ROOT_GROUND = RADIUS - HUB_Y - -0.06;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 48000.0;
   public static final double REAR_SPRING = 43000.0;
   public static final double FRONT_ANTI_ROLL = 19000.0;
   public static final double REAR_ANTI_ROLL = 14000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 0.63;
   public static final double FRONT_AXLE_SHARE = 0.53;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.63 - ROOT_GROUND, REAR_Z + 0.53 * WHEELBASE);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 10.0;
   public static final double KNUCKLE_MASS = 10.0;
   public static final String MODEL = "ivf:objmodels/merc230/merc230.obj";
   public static final String WHEEL_MODEL = "ivf:objmodels/merc230/merc230_wheel.obj";
   public static final String TEXTURE = "ivf:textures/merc230/merc230_blue.png";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 0.12, 3.4);
   public static final Vec3 ENGINE_HALF = new Vec3(0.3, 0.25, 0.5);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, -0.02, 2.3);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.2, 0.15, 0.4);
   public static final Vec3 FRONT_AXLE_CENTER = new Vec3(0.0, -0.05, FRONT_Z);
   public static final Vec3 FRONT_AXLE_HALF = new Vec3(0.4, 0.12, 0.15);
   public static final Vec3 REAR_AXLE_CENTER = new Vec3(0.0, -0.05, REAR_Z);
   public static final Vec3 REAR_AXLE_HALF = new Vec3(0.4, 0.12, 0.2);
   public static final Vec3 FUEL_CENTER = new Vec3(0.0, 0.08, -0.75);
   public static final Vec3 FUEL_HALF = new Vec3(0.38, 0.1, 0.4);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 0.35, 4.0);
   public static final Vec3 COOLING_HALF = new Vec3(0.4, 0.2, 0.05);
   public static final double DOOR_MASS = 24.0;
   public static final double DOOR_OPEN_DEGREES = 75.0;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", Merc230Geometry.DOOR_LEFT_HINGE, Vec3.Y, Math.toRadians(-75.0), 24.0),
      new HumveeSpec.Panel("door_right", Merc230Geometry.DOOR_RIGHT_HINGE, Vec3.Y, Math.toRadians(75.0), 24.0)
   );
   public static final double SEAT_DROP = 0.25;
   public static final double EYE_LIFT = 0.1;
   public static final List<VehicleSeat> SEAT_SPECS = Merc230Geometry.SEATS
      .stream()
      .map(s -> VehicleSeat.sitting(s.anchor().add(new Vec3(0.0, -0.25, 0.0)), Double.NaN))
      .toList();
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = Merc230Geometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = Merc230Geometry.STEERING_AXIS;
   public static final double STEERING_RIM_RADIUS = 0.31251665;
   private static final List<CubeVehicleBuilder.Cube> CUBES = MtsCar.cubes(Merc230Geometry.solids());
   static final CubeVehicle VEHICLE = new MtsCar(
         "Mercedes-Benz 230",
         "ivf:objmodels/merc230/merc230.obj",
         "ivf:textures/merc230/merc230_blue.png",
         null,
         RADIUS,
         CUBES,
         SEAT_SPECS,
         PANELS,
         1637.0,
         TARGET_CG,
         ENGINE_CENTER,
         Merc230Geometry.BODY_MIN,
         Merc230Geometry.BODY_MAX,
         () -> VehicleProfile.MERC230,
         () -> HumveeSteeringVisual.MERC230,
         Merc230Spec::build,
         new MtsCar.Skin(0.05, 5.0, 1.2, l -> l.y() > 0.6875 && l.y() < 1.25 && l.z() > -0.47 && l.z() < 2.66)
      )
      .eyeShift(new Vec3(0.0, 0.1, 0.0))
      .ownWheel("ivf:objmodels/merc230/merc230_wheel.obj");

   private Merc230Spec() {
   }

   private static String category(CubeVehicleBuilder.Cube c) {
      double y = c.center().y();
      double z = c.center().z();
      return y < 0.05 ? "frame" : (z > 2.7 ? "front" : (z > -0.45 ? "cabin" : "rear"));
   }

   private static WheeledVehicleDefinition build(String id) {
      List<RigidPart> machinery = List.of(
         box("engine", 150.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 70.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("front-axle", 60.0, FRONT_AXLE_CENTER, FRONT_AXLE_HALF),
         box("rear-axle", 80.0, REAR_AXLE_CENTER, REAR_AXLE_HALF),
         box("fuel-fluids", 50.0, FUEL_CENTER, FUEL_HALF),
         box("cooling-battery", 35.0, COOLING_CENTER, COOLING_HALF)
      );
      return MtsCar.build(
         id,
         CUBES,
         Merc230Spec::category,
         Map.of("frame", 300.0, "front", 160.0, "cabin", 330.0, "rear", 200.0),
         machinery,
         PANELS,
         Merc230Geometry.WHEELS,
         new MtsCar.Chassis(
            RADIUS,
            WIDTH,
            28.0,
            10.0,
            10.0,
            1637.0,
            TARGET_CG,
            0.53,
            -0.06,
            -0.26,
            0.13,
            48000.0,
            43000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(90000.0, 900.0, 1800.0),
            9.5
         )
      );
   }

   private static RigidPart box(String id, double mass, Vec3 p, Vec3 half) {
      return CubeVehicleBuilder.box(id, mass, p, half);
   }
}
