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

public final class LandCruiserSpec {
   public static final double SCALE = 1.2;
   public static final double CURB_MASS = 2260.0;
   public static final double RADIUS = LandCruiserGeometry.WHEELS.get(0).radius();
   public static final double WIDTH = LandCruiserGeometry.WHEELS.get(0).width();
   public static final double WHEEL_MASS = 36.0;
   public static final double REAL_RADIUS = 0.385;
   public static final double HUB_X = LandCruiserGeometry.WHEELS.get(0).hub().x();
   public static final double HUB_Y = LandCruiserGeometry.WHEELS.get(0).hub().y();
   public static final double FRONT_Z = LandCruiserGeometry.WHEELS.get(0).hub().z();
   public static final double REAR_Z = LandCruiserGeometry.WHEELS.get(2).hub().z();
   public static final double WHEELBASE = FRONT_Z - REAR_Z;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(REAR_Z, WHEELBASE);
   public static final SteeringLock LOCK = SteeringLock.of("landcruiser", 2.85, 6.0, false, WHEELBASE, 2.0 * HUB_X, WIDTH);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(HUB_X, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.2;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.6;
   public static final double REST_TRAVEL = -0.084;
   public static final double MIN_TRAVEL = -0.312;
   public static final double MAX_TRAVEL = 0.192;
   public static final double ROOT_GROUND = RADIUS - HUB_Y - -0.084;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 66000.0;
   public static final double REAR_SPRING = 60000.0;
   public static final double FRONT_ANTI_ROLL = 24000.0;
   public static final double REAR_ANTI_ROLL = 18000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 0.9359999999999999;
   public static final double FRONT_AXLE_SHARE = 0.53;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.9359999999999999 - ROOT_GROUND, REAR_Z + 0.53 * WHEELBASE);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 14.0;
   public static final double KNUCKLE_MASS = 14.0;
   public static final String MODEL = "ivf:objmodels/landcruiser/landcruiser.obj";
   public static final String WHEEL_MODEL = "ivf:objmodels/landcruiser/landcruiser_wheel.obj";
   public static final String TEXTURE = "ivf:textures/landcruiser/landcruiser_black.png";
   public static final Vec3 ENGINE_CENTER = scaled(0.0, 0.3, 1.4);
   public static final Vec3 ENGINE_HALF = scaled(0.3, 0.25, 0.45);
   public static final Vec3 TRANSMISSION_CENTER = scaled(0.0, 0.05, 0.45);
   public static final Vec3 TRANSMISSION_HALF = scaled(0.2, 0.15, 0.45);
   public static final Vec3 FRONT_AXLE_CENTER = new Vec3(0.0, 0.0, FRONT_Z);
   public static final Vec3 FRONT_AXLE_HALF = scaled(0.55, 0.11, 0.13);
   public static final Vec3 REAR_AXLE_CENTER = new Vec3(0.0, 0.0, REAR_Z);
   public static final Vec3 REAR_AXLE_HALF = scaled(0.55, 0.11, 0.13);
   public static final Vec3 FUEL_CENTER = scaled(0.0, -0.03, -1.85);
   public static final Vec3 FUEL_HALF = scaled(0.4, 0.12, 0.3);
   public static final Vec3 COOLING_CENTER = scaled(0.0, 0.35, 2.15);
   public static final Vec3 COOLING_HALF = scaled(0.35, 0.25, 0.05);
   public static final double DOOR_MASS = 28.0;
   public static final double DOOR_OPEN_DEGREES = 70.0;
   public static final double HOOD_MASS = 18.0;
   public static final double HOOD_OPEN_DEGREES = 60.0;
   public static final double TAILGATE_MASS = 30.0;
   public static final double TAILGATE_OPEN_DEGREES = 95.0;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", LandCruiserGeometry.DOOR_LEFT_HINGE, Vec3.Y, Math.toRadians(-70.0), 28.0),
      new HumveeSpec.Panel("door_right", LandCruiserGeometry.DOOR_RIGHT_HINGE, Vec3.Y, Math.toRadians(70.0), 28.0),
      new HumveeSpec.Panel("door_rear_left", LandCruiserGeometry.DOOR_REAR_LEFT_HINGE, Vec3.Y, Math.toRadians(-70.0), 28.0),
      new HumveeSpec.Panel("door_rear_right", LandCruiserGeometry.DOOR_REAR_RIGHT_HINGE, Vec3.Y, Math.toRadians(70.0), 28.0),
      new HumveeSpec.Panel("hood", LandCruiserGeometry.HOOD_HINGE, Vec3.X, Math.toRadians(-60.0), 18.0),
      new HumveeSpec.Panel("tailgate", LandCruiserGeometry.TAILGATE_HINGE, Vec3.Y, Math.toRadians(95.0), 30.0)
   );
   public static final List<VehicleSeat> SEAT_SPECS = seats();
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = LandCruiserGeometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = LandCruiserGeometry.STEERING_AXIS;
   public static final double STEERING_RIM_RADIUS = 0.269677681;
   public static final double EYE_LIFT = 0.06;
   private static final List<CubeVehicleBuilder.Cube> CUBES = MtsCar.cubes(LandCruiserGeometry.solids());
   static final CubeVehicle VEHICLE = new MtsCar(
         "Toyota Land Cruiser 80",
         "ivf:objmodels/landcruiser/landcruiser.obj",
         "ivf:textures/landcruiser/landcruiser_black.png",
         null,
         RADIUS,
         CUBES,
         SEAT_SPECS,
         PANELS,
         2260.0,
         TARGET_CG,
         ENGINE_CENTER,
         LandCruiserGeometry.BODY_MIN,
         LandCruiserGeometry.BODY_MAX,
         () -> VehicleProfile.LANDCRUISER,
         () -> HumveeSteeringVisual.LANDCRUISER,
         LandCruiserSpec::build,
         new MtsCar.Skin(0.0, 4.0, 1.0, l -> l.y() > 0.84 && l.y() < 1.68265263 && l.z() > -3.1799999999999997 && l.z() < 1.2)
      )
      .ownWheel("ivf:objmodels/landcruiser/landcruiser_wheel.obj")
      .seatDoors("door_left", "door_right", "door_rear_left", "door_rear_left", "door_rear_right")
      .eyeShift(new Vec3(0.0, 0.06, 0.0));

   private static List<VehicleSeat> seats() {
      ArrayList<VehicleSeat> list = new ArrayList<>();

      for (int i = 0; i < LandCruiserGeometry.SEATS.size(); i++) {
         list.add(VehicleSeat.sittingAtBackrest(LandCruiserGeometry.SEATS.get(i).anchor(), LandCruiserGeometry.SEAT_FACING[i]));
      }

      return List.copyOf(list);
   }

   private LandCruiserSpec() {
   }

   private static Vec3 scaled(double x, double y, double z) {
      return new Vec3(x * 1.2, y * 1.2, z * 1.2);
   }

   private static String category(CubeVehicleBuilder.Cube c) {
      double y = c.center().y();
      double z = c.center().z();
      return y < 0.06 ? "frame" : (z > 1.08 ? "front" : (z > -1.7999999999999998 ? "cabin" : "rear"));
   }

   private static WheeledVehicleDefinition build(String id) {
      List<RigidPart> machinery = List.of(
         box("engine", 280.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 130.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("front-axle", 110.0, FRONT_AXLE_CENTER, FRONT_AXLE_HALF),
         box("rear-axle", 120.0, REAR_AXLE_CENTER, REAR_AXLE_HALF),
         box("fuel-fluids", 90.0, FUEL_CENTER, FUEL_HALF),
         box("cooling-battery", 35.0, COOLING_CENTER, COOLING_HALF)
      );
      return MtsCar.build(
         id,
         CUBES,
         LandCruiserSpec::category,
         Map.of("frame", 520.0, "front", 120.0, "cabin", 330.0, "rear", 180.0),
         machinery,
         PANELS,
         LandCruiserGeometry.WHEELS,
         new MtsCar.Chassis(
            RADIUS,
            WIDTH,
            36.0,
            14.0,
            14.0,
            2260.0,
            TARGET_CG,
            0.53,
            -0.084,
            -0.312,
            0.192,
            66000.0,
            60000.0,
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
