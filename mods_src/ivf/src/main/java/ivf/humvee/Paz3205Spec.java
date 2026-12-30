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

public final class Paz3205Spec {
   public static final double SCALE = 1.2;
   public static final double CURB_MASS = 4830.0;
   public static final double RADIUS = Paz3205Geometry.WHEELS.get(0).radius();
   public static final double WIDTH = Paz3205Geometry.WHEELS.get(0).width();
   public static final double WHEEL_MASS = 100.0;
   public static final double REAL_RADIUS = 0.475;
   public static final double HUB_X = Paz3205Geometry.WHEELS.get(0).hub().x();
   public static final double HUB_Y = Paz3205Geometry.WHEELS.get(0).hub().y();
   public static final double FRONT_Z = Paz3205Geometry.WHEELS.get(0).hub().z();
   public static final double REAR_Z = Paz3205Geometry.WHEELS.get(2).hub().z();
   public static final double WHEELBASE = FRONT_Z - REAR_Z;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(REAR_Z, WHEELBASE);
   public static final SteeringLock LOCK = SteeringLock.of("paz3205", 3.6, 8.5, false, WHEELBASE, 2.0 * HUB_X, WIDTH);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(HUB_X, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.6;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 4.5;
   public static final double REST_TRAVEL = -0.072;
   public static final double MIN_TRAVEL = -0.288;
   public static final double MAX_TRAVEL = 0.144;
   public static final double ROOT_GROUND = RADIUS - HUB_Y - -0.072;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 105000.0;
   public static final double REAR_SPRING = 155000.0;
   public static final double FRONT_ANTI_ROLL = 80000.0;
   public static final double REAR_ANTI_ROLL = 70000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 1.26;
   public static final double FRONT_AXLE_SHARE = 0.4;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 1.26 - ROOT_GROUND, REAR_Z + 0.4 * WHEELBASE);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 25.0;
   public static final double KNUCKLE_MASS = 25.0;
   public static final String MODEL = "ivf:objmodels/paz3205/paz3205.obj";
   public static final String WHEEL_MODEL = "ivf:objmodels/paz3205/paz3205_wheel.obj";
   public static final String TEXTURE = "ivf:textures/paz3205/paz3205_gray.png";
   public static final Vec3 ENGINE_CENTER = scaled(0.0, 0.55, 2.3);
   public static final Vec3 ENGINE_HALF = scaled(0.4, 0.32, 0.5);
   public static final Vec3 TRANSMISSION_CENTER = scaled(0.0, 0.1, 1.3);
   public static final Vec3 TRANSMISSION_HALF = scaled(0.2, 0.15, 0.4);
   public static final Vec3 FRONT_AXLE_CENTER = new Vec3(0.0, 0.0, FRONT_Z);
   public static final Vec3 FRONT_AXLE_HALF = scaled(0.85, 0.12, 0.15);
   public static final Vec3 REAR_AXLE_CENTER = new Vec3(0.0, 0.0, REAR_Z);
   public static final Vec3 REAR_AXLE_HALF = scaled(0.75, 0.15, 0.18);
   public static final Vec3 FUEL_CENTER = scaled(0.0, 0.05, -0.5);
   public static final Vec3 FUEL_HALF = scaled(0.4, 0.15, 0.35);
   public static final Vec3 COOLING_CENTER = scaled(0.0, 0.6, 2.85);
   public static final Vec3 COOLING_HALF = scaled(0.5, 0.3, 0.06);
   public static final double DOOR_MASS = 30.0;
   public static final double DOOR_OPEN_DEGREES = 75.0;
   public static final double LEAF_MASS = 25.0;
   public static final double LEAF_OPEN_DEGREES = 90.0;
   public static final double REAR_DOOR_MASS = 45.0;
   public static final double REAR_DOOR_OPEN_DEGREES = 85.0;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", Paz3205Geometry.DOOR_LEFT_HINGE, Vec3.Y, Math.toRadians(-75.0), 30.0),
      new HumveeSpec.Panel("door_right", Paz3205Geometry.DOOR_RIGHT_HINGE, Vec3.Y, Math.toRadians(90.0), 25.0),
      new HumveeSpec.Panel("door_right_b", Paz3205Geometry.DOOR_RIGHT_B_HINGE, Vec3.Y, Math.toRadians(-90.0), 25.0),
      new HumveeSpec.Panel("door_rear_right", Paz3205Geometry.DOOR_REAR_RIGHT_HINGE, Vec3.Y, Math.toRadians(85.0), 45.0)
   );
   public static final List<VehicleSeat> SEAT_SPECS = seats();
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = Paz3205Geometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = Paz3205Geometry.STEERING_AXIS;
   public static final double STEERING_RIM_RADIUS = 0.36982422;
   private static final List<CubeVehicleBuilder.Cube> CUBES = MtsCar.cubes(Paz3205Geometry.solids());
   static final CubeVehicle VEHICLE = new MtsCar(
         "PAZ-3205",
         "ivf:objmodels/paz3205/paz3205.obj",
         "ivf:textures/paz3205/paz3205_gray.png",
         null,
         RADIUS,
         CUBES,
         SEAT_SPECS,
         PANELS,
         4830.0,
         TARGET_CG,
         ENGINE_CENTER,
         Paz3205Geometry.BODY_MIN,
         Paz3205Geometry.BODY_MAX,
         () -> VehicleProfile.PAZ3205,
         () -> HumveeSteeringVisual.PAZ3205,
         Paz3205Spec::build,
         new MtsCar.Skin(0.3, 5.0, 1.0, l -> l.y() > 1.5 && l.y() < 2.69412113 && l.z() > -4.38 && l.z() < 3.54)
      )
      .ownWheel("ivf:objmodels/paz3205/paz3205_wheel.obj")
      .seatDoors(seatDoors())
      .aisleSeats();

   private static List<VehicleSeat> seats() {
      ArrayList<VehicleSeat> list = new ArrayList<>();

      for (int i = 0; i < Paz3205Geometry.SEATS.size(); i++) {
         list.add(VehicleSeat.sittingAtBackrest(Paz3205Geometry.SEATS.get(i).anchor(), Paz3205Geometry.SEAT_FACING[i]));
      }

      return List.copyOf(list);
   }

   private static String[] seatDoors() {
      String[] doors = new String[Paz3205Geometry.SEATS.size()];

      for (int i = 0; i < doors.length; i++) {
         doors[i] = i == 0 ? "door_left" : (Paz3205Geometry.SEATS.get(i).anchor().z() > -1.2 ? "door_right_b" : "door_rear_right");
      }

      return doors;
   }

   private Paz3205Spec() {
   }

   private static Vec3 scaled(double x, double y, double z) {
      return new Vec3(x * 1.2, y * 1.2, z * 1.2);
   }

   private static String category(CubeVehicleBuilder.Cube c) {
      double y = c.center().y();
      double z = c.center().z();
      return y < 0.3 ? "frame" : (z > 2.4 ? "front" : (z > -2.4 ? "cabin" : "rear"));
   }

   private static WheeledVehicleDefinition build(String id) {
      List<RigidPart> machinery = List.of(
         box("engine", 270.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 120.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("front-axle", 200.0, FRONT_AXLE_CENTER, FRONT_AXLE_HALF),
         box("rear-axle", 380.0, REAR_AXLE_CENTER, REAR_AXLE_HALF),
         box("fuel-fluids", 120.0, FUEL_CENTER, FUEL_HALF),
         box("cooling-battery", 70.0, COOLING_CENTER, COOLING_HALF)
      );
      return MtsCar.build(
         id,
         CUBES,
         Paz3205Spec::category,
         Map.of("frame", 1300.0, "front", 300.0, "cabin", 1000.0, "rear", 380.0),
         machinery,
         PANELS,
         Paz3205Geometry.WHEELS,
         new MtsCar.Chassis(
            RADIUS,
            WIDTH,
            100.0,
            25.0,
            25.0,
            4830.0,
            TARGET_CG,
            0.4,
            -0.072,
            -0.288,
            0.144,
            105000.0,
            155000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(180000.0, 1400.0, 2500.0),
            6.0
         )
      );
   }

   private static RigidPart box(String id, double mass, Vec3 p, Vec3 half) {
      return CubeVehicleBuilder.box(id, mass, p, half);
   }
}
