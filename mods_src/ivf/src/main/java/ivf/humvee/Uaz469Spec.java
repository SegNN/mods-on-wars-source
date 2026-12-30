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

public final class Uaz469Spec {
   public static final double CURB_MASS = 1540.0;
   public static final double RADIUS = Uaz469Geometry.WHEELS.get(0).radius();
   public static final double WIDTH = Uaz469Geometry.WHEELS.get(0).width();
   public static final double WHEEL_MASS = 32.0;
   public static final double REAL_RADIUS = 0.375;
   public static final double HUB_X = Uaz469Geometry.WHEELS.get(0).hub().x();
   public static final double HUB_Y = Uaz469Geometry.WHEELS.get(0).hub().y();
   public static final double FRONT_Z = Uaz469Geometry.WHEELS.get(0).hub().z();
   public static final double REAR_Z = Uaz469Geometry.WHEELS.get(2).hub().z();
   public static final double WHEELBASE = FRONT_Z - REAR_Z;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(REAR_Z, WHEELBASE);
   public static final SteeringLock LOCK = SteeringLock.of("uaz469", 2.38, 6.5, false, WHEELBASE, 2.0 * HUB_X, WIDTH);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(HUB_X, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.4;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.5;
   public static final double REST_TRAVEL = -0.06;
   public static final double MIN_TRAVEL = -0.28;
   public static final double MAX_TRAVEL = 0.14;
   public static final double ROOT_GROUND = RADIUS - HUB_Y - -0.06;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 50000.0;
   public static final double REAR_SPRING = 48000.0;
   public static final double FRONT_ANTI_ROLL = 32000.0;
   public static final double REAR_ANTI_ROLL = 26000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 0.78;
   public static final double FRONT_AXLE_SHARE = 0.53;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.78 - ROOT_GROUND, REAR_Z + 0.53 * WHEELBASE);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 12.0;
   public static final double KNUCKLE_MASS = 12.0;
   public static final String MODEL = "ivf:objmodels/uaz469/uaz469.obj";
   public static final String WHEEL_MODEL = "ivf:objmodels/uaz469/uaz469_wheel.obj";
   public static final String TEXTURE = "ivf:textures/uaz469/uaz469_green.png";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 0.3, 1.5);
   public static final Vec3 ENGINE_HALF = new Vec3(0.32, 0.28, 0.42);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, 0.08, 0.75);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.2, 0.14, 0.42);
   public static final Vec3 FRONT_AXLE_CENTER = new Vec3(0.0, 0.0, FRONT_Z);
   public static final Vec3 FRONT_AXLE_HALF = new Vec3(0.55, 0.12, 0.14);
   public static final Vec3 REAR_AXLE_CENTER = new Vec3(0.0, 0.0, REAR_Z);
   public static final Vec3 REAR_AXLE_HALF = new Vec3(0.55, 0.12, 0.14);
   public static final Vec3 FUEL_CENTER = new Vec3(0.0, 0.02, -0.85);
   public static final Vec3 FUEL_HALF = new Vec3(0.38, 0.1, 0.4);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 0.45, 2.02);
   public static final Vec3 COOLING_HALF = new Vec3(0.4, 0.26, 0.05);
   public static final double DOOR_MASS = 22.0;
   public static final double DOOR_OPEN_DEGREES = 75.0;
   public static final double HOOD_MASS = 18.0;
   public static final double HOOD_OPEN_DEGREES = 65.0;
   public static final double REAR_DOOR_MASS = 28.0;
   public static final double REAR_DOOR_OPEN_DEGREES = 100.0;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", Uaz469Geometry.DOOR_LEFT_HINGE, Vec3.Y, Math.toRadians(-75.0), 22.0),
      new HumveeSpec.Panel("door_right", Uaz469Geometry.DOOR_RIGHT_HINGE, Vec3.Y, Math.toRadians(75.0), 22.0),
      new HumveeSpec.Panel("door_rear_left", Uaz469Geometry.DOOR_REAR_LEFT_HINGE, Vec3.Y, Math.toRadians(-75.0), 22.0),
      new HumveeSpec.Panel("door_rear_right", Uaz469Geometry.DOOR_REAR_RIGHT_HINGE, Vec3.Y, Math.toRadians(75.0), 22.0),
      new HumveeSpec.Panel("hood", Uaz469Geometry.HOOD_HINGE, Vec3.X, Math.toRadians(-65.0), 18.0),
      new HumveeSpec.Panel("tailgate", Uaz469Geometry.TAILGATE_HINGE, Vec3.Y, Math.toRadians(100.0), 28.0)
   );
   public static final List<VehicleSeat> SEAT_SPECS = seats();
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = Uaz469Geometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = Uaz469Geometry.STEERING_AXIS;
   public static final double STEERING_RIM_RADIUS = 0.271742543;
   private static final List<CubeVehicleBuilder.Cube> CUBES = MtsCar.cubes(Uaz469Geometry.solids());
   static final CubeVehicle VEHICLE = new MtsCar(
         "UAZ-469",
         "ivf:objmodels/uaz469/uaz469.obj",
         "ivf:textures/uaz469/uaz469_green.png",
         null,
         RADIUS,
         CUBES,
         SEAT_SPECS,
         PANELS,
         1540.0,
         TARGET_CG,
         ENGINE_CENTER,
         Uaz469Geometry.BODY_MIN,
         Uaz469Geometry.BODY_MAX,
         () -> VehicleProfile.UAZ469,
         () -> HumveeSteeringVisual.UAZ469,
         Uaz469Spec::build,
         new MtsCar.Skin(
            0.1, 5.0, 1.2, l -> l.y() > 1.056 && l.y() < 1.91104107 && (l.z() > 0.25 && l.z() < 0.65 || Math.abs(l.x()) > 0.78 && l.z() > -2.3 && l.z() < 0.6)
         )
      )
      .ownWheel("ivf:objmodels/uaz469/uaz469_wheel.obj")
      .seatDoors("door_left", "door_right", "door_rear_left", "door_rear_left", "door_rear_right");

   private static List<VehicleSeat> seats() {
      ArrayList<VehicleSeat> list = new ArrayList<>();

      for (int i = 0; i < Uaz469Geometry.SEATS.size(); i++) {
         list.add(VehicleSeat.sitting(Uaz469Geometry.SEATS.get(i).anchor(), Uaz469Geometry.SEAT_FACING[i]));
      }

      return List.copyOf(list);
   }

   private Uaz469Spec() {
   }

   private static String category(CubeVehicleBuilder.Cube c) {
      double y = c.center().y();
      double z = c.center().z();
      return y < 0.35 ? "frame" : (z > 0.77 ? "front" : (z > -1.16 ? "cabin" : "rear"));
   }

   private static WheeledVehicleDefinition build(String id) {
      List<RigidPart> machinery = List.of(
         box("engine", 170.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 90.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("front-axle", 60.0, FRONT_AXLE_CENTER, FRONT_AXLE_HALF),
         box("rear-axle", 55.0, REAR_AXLE_CENTER, REAR_AXLE_HALF),
         box("fuel-fluids", 55.0, FUEL_CENTER, FUEL_HALF),
         box("cooling-battery", 30.0, COOLING_CENTER, COOLING_HALF),
         box("ladder-frame", 380.0, new Vec3(0.0, -0.06, 0.05), new Vec3(0.45, 0.08, 1.9))
      );
      return MtsCar.build(
         id,
         CUBES,
         Uaz469Spec::category,
         Map.of("frame", 250.0, "front", 110.0, "cabin", 160.0, "rear", 110.0),
         machinery,
         PANELS,
         Uaz469Geometry.WHEELS,
         new MtsCar.Chassis(
            RADIUS,
            WIDTH,
            32.0,
            12.0,
            12.0,
            1540.0,
            TARGET_CG,
            0.53,
            -0.06,
            -0.28,
            0.14,
            50000.0,
            48000.0,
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
