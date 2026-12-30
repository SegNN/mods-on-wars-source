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

public final class GazelleSpec {
   public static final double SCALE = 1.2;
   public static final double CURB_MASS = 2400.0;
   public static final double RADIUS = GazelleGeometry.WHEELS.get(0).radius();
   public static final double WIDTH = GazelleGeometry.WHEELS.get(0).width();
   public static final double WHEEL_MASS = 28.0;
   public static final double REAL_RADIUS = 0.335;
   public static final double HUB_X = GazelleGeometry.WHEELS.get(0).hub().x();
   public static final double HUB_Y = GazelleGeometry.WHEELS.get(0).hub().y();
   public static final double FRONT_Z = GazelleGeometry.WHEELS.get(0).hub().z();
   public static final double REAR_Z = GazelleGeometry.WHEELS.get(2).hub().z();
   public static final double WHEELBASE = FRONT_Z - REAR_Z;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(REAR_Z, WHEELBASE);
   public static final SteeringLock LOCK = SteeringLock.of("gazelle", 2.9, 5.5, false, WHEELBASE, 2.0 * HUB_X, WIDTH);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(HUB_X, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.3;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.5;
   public static final double REST_TRAVEL = -0.072;
   public static final double MIN_TRAVEL = -0.288;
   public static final double MAX_TRAVEL = 0.144;
   public static final double ROOT_GROUND = RADIUS - HUB_Y - -0.072;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 67000.0;
   public static final double REAR_SPRING = 70000.0;
   public static final double FRONT_ANTI_ROLL = 24000.0;
   public static final double REAR_ANTI_ROLL = 16000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 0.96;
   public static final double FRONT_AXLE_SHARE = 0.52;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.96 - ROOT_GROUND, REAR_Z + 0.52 * WHEELBASE);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 12.0;
   public static final double KNUCKLE_MASS = 12.0;
   public static final String MODEL = "ivf:objmodels/gazelle/gazelle.obj";
   public static final String WHEEL_MODEL = "ivf:objmodels/gazelle/gazelle_wheel.obj";
   public static final String TEXTURE = "ivf:textures/gazelle/gazelle_orange.png";
   public static final Vec3 ENGINE_CENTER = scaled(0.0, 0.35, 1.85);
   public static final Vec3 ENGINE_HALF = scaled(0.3, 0.25, 0.4);
   public static final Vec3 TRANSMISSION_CENTER = scaled(0.0, 0.1, 0.9);
   public static final Vec3 TRANSMISSION_HALF = scaled(0.18, 0.13, 0.35);
   public static final Vec3 FRONT_AXLE_CENTER = new Vec3(0.0, 0.0, FRONT_Z);
   public static final Vec3 FRONT_AXLE_HALF = scaled(0.6, 0.1, 0.12);
   public static final Vec3 REAR_AXLE_CENTER = new Vec3(0.0, 0.0, REAR_Z);
   public static final Vec3 REAR_AXLE_HALF = scaled(0.6, 0.12, 0.14);
   public static final Vec3 FUEL_CENTER = scaled(0.0, -0.02, -0.6);
   public static final Vec3 FUEL_HALF = scaled(0.38, 0.12, 0.3);
   public static final Vec3 COOLING_CENTER = scaled(0.0, 0.45, 2.3);
   public static final Vec3 COOLING_HALF = scaled(0.35, 0.22, 0.05);
   public static final double DOOR_MASS = 22.0;
   public static final double DOOR_OPEN_DEGREES = 70.0;
   public static final double SIDE_DOOR_MASS = 30.0;
   public static final double SIDE_DOOR_OPEN_DEGREES = 80.0;
   public static final double REAR_DOOR_MASS = 22.0;
   public static final double REAR_DOOR_OPEN_DEGREES = 100.0;
   public static final double HOOD_MASS = 12.0;
   public static final double HOOD_OPEN_DEGREES = 60.0;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", GazelleGeometry.DOOR_LEFT_HINGE, Vec3.Y, Math.toRadians(-70.0), 22.0),
      new HumveeSpec.Panel("door_right", GazelleGeometry.DOOR_RIGHT_HINGE, Vec3.Y, Math.toRadians(70.0), 22.0),
      new HumveeSpec.Panel("door_side", GazelleGeometry.DOOR_SIDE_HINGE, Vec3.Y, Math.toRadians(80.0), 30.0),
      new HumveeSpec.Panel("door_rear_left", GazelleGeometry.DOOR_REAR_LEFT_HINGE, Vec3.Y, Math.toRadians(-100.0), 22.0),
      new HumveeSpec.Panel("door_rear_right", GazelleGeometry.DOOR_REAR_RIGHT_HINGE, Vec3.Y, Math.toRadians(100.0), 22.0),
      new HumveeSpec.Panel("hood", GazelleGeometry.HOOD_HINGE, Vec3.X, Math.toRadians(-60.0), 12.0)
   );
   public static final List<VehicleSeat> SEAT_SPECS = seats();
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = GazelleGeometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = GazelleGeometry.STEERING_AXIS;
   public static final double STEERING_RIM_RADIUS = 0.216558737;
   private static final List<CubeVehicleBuilder.Cube> CUBES = MtsCar.cubes(GazelleGeometry.solids());
   static final CubeVehicle VEHICLE = new MtsCar(
         "GAZelle",
         "ivf:objmodels/gazelle/gazelle.obj",
         "ivf:textures/gazelle/gazelle_orange.png",
         null,
         RADIUS,
         CUBES,
         SEAT_SPECS,
         PANELS,
         2400.0,
         TARGET_CG,
         ENGINE_CENTER,
         GazelleGeometry.BODY_MIN,
         GazelleGeometry.BODY_MAX,
         () -> VehicleProfile.GAZELLE,
         () -> HumveeSteeringVisual.GAZELLE,
         GazelleSpec::build,
         new MtsCar.Skin(0.12, 4.0, 1.0, l -> l.y() > 1.26 && l.y() < 2.1056369399999997 && l.z() > -3.42 && l.z() < 2.4)
      )
      .ownWheel("ivf:objmodels/gazelle/gazelle_wheel.obj")
      .seatDoors(seatDoors())
      .aisleSeats();

   private static List<VehicleSeat> seats() {
      ArrayList<VehicleSeat> list = new ArrayList<>();

      for (int i = 0; i < GazelleGeometry.SEATS.size(); i++) {
         list.add(VehicleSeat.sittingAtBackrest(GazelleGeometry.SEATS.get(i).anchor(), GazelleGeometry.SEAT_FACING[i]));
      }

      return List.copyOf(list);
   }

   private static String[] seatDoors() {
      String[] doors = new String[GazelleGeometry.SEATS.size()];

      for (int i = 0; i < doors.length; i++) {
         doors[i] = i == 0 ? "door_left" : (i < 3 ? "door_right" : "door_side");
      }

      return doors;
   }

   private GazelleSpec() {
   }

   private static Vec3 scaled(double x, double y, double z) {
      return new Vec3(x * 1.2, y * 1.2, z * 1.2);
   }

   private static String category(CubeVehicleBuilder.Cube c) {
      double y = c.center().y();
      double z = c.center().z();
      return y < 0.12 ? "frame" : (z > 1.92 ? "front" : (z > -1.2 ? "cabin" : "rear"));
   }

   private static WheeledVehicleDefinition build(String id) {
      List<RigidPart> machinery = List.of(
         box("engine", 190.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 60.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("front-axle", 70.0, FRONT_AXLE_CENTER, FRONT_AXLE_HALF),
         box("rear-axle", 110.0, REAR_AXLE_CENTER, REAR_AXLE_HALF),
         box("fuel-fluids", 60.0, FUEL_CENTER, FUEL_HALF),
         box("cooling-battery", 30.0, COOLING_CENTER, COOLING_HALF)
      );
      return MtsCar.build(
         id,
         CUBES,
         GazelleSpec::category,
         Map.of("frame", 600.0, "front", 150.0, "cabin", 500.0, "rear", 340.0),
         machinery,
         PANELS,
         GazelleGeometry.WHEELS,
         new MtsCar.Chassis(
            RADIUS,
            WIDTH,
            28.0,
            12.0,
            12.0,
            2400.0,
            TARGET_CG,
            0.52,
            -0.072,
            -0.288,
            0.144,
            67000.0,
            70000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(100000.0, 900.0, 2000.0),
            5.0
         )
      );
   }

   private static RigidPart box(String id, double mass, Vec3 p, Vec3 half) {
      return CubeVehicleBuilder.box(id, mass, p, half);
   }
}
