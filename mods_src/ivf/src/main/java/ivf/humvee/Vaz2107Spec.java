package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.AckermannSteering;
import ivf.physics.vehicle.Differential;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Vaz2107Spec {
   public static final double SCALE = 1.2;
   public static final double CURB_MASS = 1030.0;
   public static final double RADIUS = Vaz2107Geometry.WHEELS.get(0).radius();
   public static final double WIDTH = Vaz2107Geometry.WHEELS.get(0).width();
   public static final double WHEEL_MASS = 24.0;
   public static final double REAL_RADIUS = 0.287;
   public static final double HUB_X = Vaz2107Geometry.WHEELS.get(0).hub().x();
   public static final double HUB_Y = Vaz2107Geometry.WHEELS.get(0).hub().y();
   public static final double FRONT_Z = Vaz2107Geometry.WHEELS.get(0).hub().z();
   public static final double REAR_Z = Vaz2107Geometry.WHEELS.get(2).hub().z();
   public static final double WHEELBASE = FRONT_Z - REAR_Z;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(REAR_Z, WHEELBASE);
   public static final SteeringLock LOCK = SteeringLock.of("vaz2107", 2.424, 5.6, false, WHEELBASE, 2.0 * HUB_X, WIDTH);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(HUB_X, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.2;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.6;
   public static final double REST_TRAVEL = -0.06;
   public static final double MIN_TRAVEL = -0.264;
   public static final double MAX_TRAVEL = 0.144;
   public static final double ROOT_GROUND = RADIUS - HUB_Y - -0.06;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 36000.0;
   public static final double REAR_SPRING = 33000.0;
   public static final double FRONT_ANTI_ROLL = 14000.0;
   public static final double REAR_ANTI_ROLL = 9500.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 0.624;
   public static final double FRONT_AXLE_SHARE = 0.52;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.624 - ROOT_GROUND, REAR_Z + 0.52 * WHEELBASE);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 9.0;
   public static final double KNUCKLE_MASS = 9.0;
   public static final String MODEL = "ivf:objmodels/vaz2107/vaz2107.obj";
   public static final String WHEEL_MODEL = "ivf:objmodels/vaz2107/vaz2107_wheel.obj";
   public static final String TEXTURE = "ivf:textures/vaz2107/vaz2107_gray.png";
   public static final Vec3 ENGINE_CENTER = scaled(0.0, 0.28, 1.52);
   public static final Vec3 ENGINE_HALF = scaled(0.3, 0.22, 0.4);
   public static final Vec3 TRANSMISSION_CENTER = scaled(0.0, 0.05, 0.6);
   public static final Vec3 TRANSMISSION_HALF = scaled(0.18, 0.13, 0.42);
   public static final Vec3 FRONT_AXLE_CENTER = new Vec3(0.0, 0.0, FRONT_Z);
   public static final Vec3 FRONT_AXLE_HALF = scaled(0.45, 0.1, 0.12);
   public static final Vec3 REAR_AXLE_CENTER = new Vec3(0.0, 0.0, REAR_Z);
   public static final Vec3 REAR_AXLE_HALF = scaled(0.45, 0.1, 0.12);
   public static final Vec3 FUEL_CENTER = scaled(0.0, 0.0, -1.45);
   public static final Vec3 FUEL_HALF = scaled(0.4, 0.1, 0.3);
   public static final Vec3 COOLING_CENTER = scaled(0.0, 0.35, 2.0);
   public static final Vec3 COOLING_HALF = scaled(0.35, 0.2, 0.05);
   public static final double DOOR_MASS = 20.0;
   public static final double DOOR_OPEN_DEGREES = 70.0;
   public static final double HOOD_MASS = 16.0;
   public static final double HOOD_OPEN_DEGREES = 60.0;
   public static final double TRUNK_MASS = 12.0;
   public static final double TRUNK_OPEN_DEGREES = 70.0;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", Vaz2107Geometry.DOOR_LEFT_HINGE, Vec3.Y, Math.toRadians(-70.0), 20.0),
      new HumveeSpec.Panel("door_right", Vaz2107Geometry.DOOR_RIGHT_HINGE, Vec3.Y, Math.toRadians(70.0), 20.0),
      new HumveeSpec.Panel("door_rear_left", Vaz2107Geometry.DOOR_REAR_LEFT_HINGE, Vec3.Y, Math.toRadians(-70.0), 20.0),
      new HumveeSpec.Panel("door_rear_right", Vaz2107Geometry.DOOR_REAR_RIGHT_HINGE, Vec3.Y, Math.toRadians(70.0), 20.0),
      new HumveeSpec.Panel("hood", Vaz2107Geometry.HOOD_HINGE, Vec3.X, Math.toRadians(-60.0), 16.0),
      new HumveeSpec.Panel("trunk", Vaz2107Geometry.TRUNK_HINGE, Vec3.X, Math.toRadians(70.0), 12.0)
   );
   public static final List<VehicleSeat> SEAT_SPECS = seats();
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = Vaz2107Geometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = Vaz2107Geometry.STEERING_AXIS;
   public static final double STEERING_RIM_RADIUS = 0.24139174;
   public static final double EYE_LIFT = 0.08;
   private static final List<CubeVehicleBuilder.Cube> CUBES = MtsCar.cubes(Vaz2107Geometry.solids());
   static final CubeVehicle VEHICLE = new MtsCar(
         "VAZ-2107",
         "ivf:objmodels/vaz2107/vaz2107.obj",
         "ivf:textures/vaz2107/vaz2107_gray.png",
         null,
         RADIUS,
         CUBES,
         SEAT_SPECS,
         PANELS,
         1030.0,
         TARGET_CG,
         ENGINE_CENTER,
         Vaz2107Geometry.BODY_MIN,
         Vaz2107Geometry.BODY_MAX,
         () -> VehicleProfile.VAZ2107,
         () -> HumveeSteeringVisual.VAZ2107,
         Vaz2107Spec::build,
         new MtsCar.Skin(0.0, 4.0, 1.0, l -> l.y() > 0.744 && l.y() < 1.416156 && l.z() > -1.32 && l.z() < 1.14)
      )
      .ownWheel("ivf:objmodels/vaz2107/vaz2107_wheel.obj")
      .seatDoors("door_left", "door_right", "door_rear_left", "door_rear_right")
      .eyeShift(new Vec3(0.0, 0.08, 0.0));

   private static List<VehicleSeat> seats() {
      ArrayList<VehicleSeat> list = new ArrayList<>();

      for (int i = 0; i < Vaz2107Geometry.SEATS.size(); i++) {
         list.add(VehicleSeat.sitting(Vaz2107Geometry.SEATS.get(i).anchor(), Vaz2107Geometry.SEAT_FACING[i]));
      }

      return List.copyOf(list);
   }

   private Vaz2107Spec() {
   }

   private static Vec3 scaled(double x, double y, double z) {
      return new Vec3(x * 1.2, y * 1.2, z * 1.2);
   }

   private static String category(CubeVehicleBuilder.Cube c) {
      double y = c.center().y();
      double z = c.center().z();
      return y < -0.024 ? "frame" : (z > 1.104 ? "front" : (z > -1.62 ? "cabin" : "rear"));
   }

   private static WheeledVehicleDefinition build(String id) {
      List<RigidPart> machinery = List.of(
         box("engine", 120.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 55.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("front-axle", 40.0, FRONT_AXLE_CENTER, FRONT_AXLE_HALF),
         box("rear-axle", 45.0, REAR_AXLE_CENTER, REAR_AXLE_HALF),
         box("fuel-fluids", 40.0, FUEL_CENTER, FUEL_HALF),
         box("cooling-battery", 25.0, COOLING_CENTER, COOLING_HALF)
      );
      return MtsCar.build(
         id,
         CUBES,
         Vaz2107Spec::category,
         Map.of("frame", 190.0, "front", 110.0, "cabin", 190.0, "rear", 110.0),
         machinery,
         PANELS,
         Vaz2107Geometry.WHEELS,
         new MtsCar.Chassis(
            RADIUS,
            WIDTH,
            24.0,
            9.0,
            9.0,
            1030.0,
            TARGET_CG,
            0.52,
            -0.06,
            -0.264,
            0.144,
            36000.0,
            33000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(80000.0, 800.0, 1600.0),
            6.0
         )
      );
   }

   private static RigidPart box(String id, double mass, Vec3 p, Vec3 half) {
      return CubeVehicleBuilder.box(id, mass, p, half);
   }
}
