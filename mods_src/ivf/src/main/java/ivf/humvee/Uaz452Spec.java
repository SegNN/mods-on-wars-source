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

public final class Uaz452Spec {
   public static final double CURB_MASS = 1675.0;
   public static final double RADIUS = Uaz452Geometry.WHEELS.get(0).radius();
   public static final double WIDTH = Uaz452Geometry.WHEELS.get(0).width();
   public static final double WHEEL_MASS = 34.0;
   public static final double REAL_RADIUS = 0.375;
   public static final double HUB_X = Uaz452Geometry.WHEELS.get(0).hub().x();
   public static final double HUB_Y = Uaz452Geometry.WHEELS.get(0).hub().y();
   public static final double FRONT_Z = Uaz452Geometry.WHEELS.get(0).hub().z();
   public static final double REAR_Z = Uaz452Geometry.WHEELS.get(2).hub().z();
   public static final double WHEELBASE = FRONT_Z - REAR_Z;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(REAR_Z, WHEELBASE);
   public static final SteeringLock LOCK = SteeringLock.of("uaz452", 2.3, 6.25, false, WHEELBASE, 2.0 * HUB_X, WIDTH);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(HUB_X, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.5;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.8;
   public static final double REST_TRAVEL = -0.06;
   public static final double MIN_TRAVEL = -0.28;
   public static final double MAX_TRAVEL = 0.14;
   public static final double ROOT_GROUND = RADIUS - HUB_Y - -0.06;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 52000.0;
   public static final double REAR_SPRING = 54000.0;
   public static final double FRONT_ANTI_ROLL = 22000.0;
   public static final double REAR_ANTI_ROLL = 18000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 0.95;
   public static final double FRONT_AXLE_SHARE = 0.55;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.95 - ROOT_GROUND, REAR_Z + 0.55 * WHEELBASE);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 12.0;
   public static final double KNUCKLE_MASS = 12.0;
   public static final String MODEL = "ivf:objmodels/uaz452/uaz452.obj";
   public static final String WHEEL_MODEL = "ivf:objmodels/uaz452/uaz452_wheel.obj";
   public static final String TEXTURE = "ivf:textures/uaz452/uaz452_green.png";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 0.62, 1.45);
   public static final Vec3 ENGINE_HALF = new Vec3(0.28, 0.2, 0.45);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, 0.3, 0.7);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.2, 0.14, 0.42);
   public static final Vec3 FRONT_AXLE_CENTER = new Vec3(0.0, 0.0, FRONT_Z);
   public static final Vec3 FRONT_AXLE_HALF = new Vec3(0.55, 0.12, 0.14);
   public static final Vec3 REAR_AXLE_CENTER = new Vec3(0.0, 0.0, REAR_Z);
   public static final Vec3 REAR_AXLE_HALF = new Vec3(0.55, 0.12, 0.14);
   public static final Vec3 FUEL_CENTER = new Vec3(0.0, 0.0, -0.4);
   public static final Vec3 FUEL_HALF = new Vec3(0.38, 0.1, 0.5);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 0.55, 2.4);
   public static final Vec3 COOLING_HALF = new Vec3(0.4, 0.28, 0.05);
   public static final double DOOR_MASS = 24.0;
   public static final double DOOR_OPEN_DEGREES = 75.0;
   public static final double REAR_DOOR_MASS = 26.0;
   public static final double REAR_DOOR_OPEN_DEGREES = 100.0;
   public static final double COVER_MASS = 14.0;
   public static final double COVER_OPEN_DEGREES = 70.0;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", Uaz452Geometry.DOOR_LEFT_HINGE, Vec3.Y, Math.toRadians(-75.0), 24.0),
      new HumveeSpec.Panel("door_right", Uaz452Geometry.DOOR_RIGHT_HINGE, Vec3.Y, Math.toRadians(75.0), 24.0),
      new HumveeSpec.Panel("door_rear_left", Uaz452Geometry.DOOR_REAR_LEFT_HINGE, Vec3.Y, Math.toRadians(-100.0), 26.0),
      new HumveeSpec.Panel("door_rear_right", Uaz452Geometry.DOOR_REAR_RIGHT_HINGE, Vec3.Y, Math.toRadians(100.0), 26.0),
      new HumveeSpec.Panel("hood", Uaz452Geometry.HOOD_HINGE, Vec3.X, Math.toRadians(70.0), 14.0)
   );
   public static final List<VehicleSeat> SEAT_SPECS = seats();
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = Uaz452Geometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = Uaz452Geometry.STEERING_AXIS;
   public static final double STEERING_RIM_RADIUS = 0.282595848;
   private static final List<CubeVehicleBuilder.Cube> CUBES = MtsCar.cubes(Uaz452Geometry.solids());
   static final CubeVehicle VEHICLE = new MtsCar(
         "UAZ-452 Bukhanka",
         "ivf:objmodels/uaz452/uaz452.obj",
         "ivf:textures/uaz452/uaz452_green.png",
         null,
         RADIUS,
         CUBES,
         SEAT_SPECS,
         PANELS,
         1675.0,
         TARGET_CG,
         ENGINE_CENTER,
         Uaz452Geometry.BODY_MIN,
         Uaz452Geometry.BODY_MAX,
         () -> VehicleProfile.UAZ452,
         () -> HumveeSteeringVisual.UAZ452,
         Uaz452Spec::build,
         new MtsCar.Skin(
            0.1,
            5.0,
            1.2,
            l -> l.z() > 1.9
               ? l.y() > 1.15 && l.y() < 1.74
               : l.y() > 1.27 && l.y() < 1.59 && (Math.abs(l.x()) > 0.98 && l.z() > -2.02 && l.z() < 1.68 || l.z() < -2.44 && Math.abs(l.x()) < 0.66)
         )
      )
      .ownWheel("ivf:objmodels/uaz452/uaz452_wheel.obj")
      .seatDoors("door_left", "door_right", "door_rear_left", "door_rear_right", "door_rear_left", "door_rear_right")
      .cargoBed(0.25, -0.3, -2.5, 0.35);

   private static List<VehicleSeat> seats() {
      ArrayList<VehicleSeat> list = new ArrayList<>();

      for (int i = 0; i < Uaz452Geometry.SEATS.size(); i++) {
         list.add(VehicleSeat.sitting(Uaz452Geometry.SEATS.get(i).anchor(), Uaz452Geometry.SEAT_FACING[i]));
      }

      return List.copyOf(list);
   }

   private Uaz452Spec() {
   }

   private static String category(CubeVehicleBuilder.Cube c) {
      double y = c.center().y();
      double z = c.center().z();
      return y < 0.1 ? "frame" : (z > 1.75 ? "front" : (z > -0.6 ? "cabin" : "rear"));
   }

   private static WheeledVehicleDefinition build(String id) {
      List<RigidPart> machinery = List.of(
         box("engine", 170.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 80.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("front-axle", 60.0, FRONT_AXLE_CENTER, FRONT_AXLE_HALF),
         box("rear-axle", 60.0, REAR_AXLE_CENTER, REAR_AXLE_HALF),
         box("fuel-fluids", 60.0, FUEL_CENTER, FUEL_HALF),
         box("cooling-battery", 30.0, COOLING_CENTER, COOLING_HALF)
      );
      return MtsCar.build(
         id,
         CUBES,
         Uaz452Spec::category,
         Map.of("frame", 520.0, "front", 40.0, "cabin", 210.0, "rear", 150.0),
         machinery,
         PANELS,
         Uaz452Geometry.WHEELS,
         new MtsCar.Chassis(
            RADIUS,
            WIDTH,
            34.0,
            12.0,
            12.0,
            1675.0,
            TARGET_CG,
            0.55,
            -0.06,
            -0.28,
            0.14,
            52000.0,
            54000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(90000.0, 900.0, 1800.0),
            0.0
         )
      );
   }

   private static RigidPart box(String id, double mass, Vec3 p, Vec3 half) {
      return CubeVehicleBuilder.box(id, mass, p, half);
   }
}
