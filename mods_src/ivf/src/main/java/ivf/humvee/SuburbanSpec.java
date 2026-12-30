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

public final class SuburbanSpec {
   public static final double SCALE = 1.2;
   public static final double CURB_MASS = 2450.0;
   public static final double RADIUS = SuburbanGeometry.WHEELS.get(0).radius();
   public static final double WIDTH = SuburbanGeometry.WHEELS.get(0).width();
   public static final double WHEEL_MASS = 36.0;
   public static final double REAL_RADIUS = 0.378;
   public static final double HUB_X = SuburbanGeometry.WHEELS.get(0).hub().x();
   public static final double HUB_Y = SuburbanGeometry.WHEELS.get(0).hub().y();
   public static final double FRONT_Z = SuburbanGeometry.WHEELS.get(0).hub().z();
   public static final double REAR_Z = SuburbanGeometry.WHEELS.get(2).hub().z();
   public static final double WHEELBASE = FRONT_Z - REAR_Z;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(REAR_Z, WHEELBASE);
   public static final SteeringLock LOCK = SteeringLock.of("suburban", 3.3, 6.5, true, WHEELBASE, 2.0 * HUB_X, WIDTH);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(HUB_X, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.2;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.3;
   public static final double REST_TRAVEL = -0.084;
   public static final double MIN_TRAVEL = -0.3;
   public static final double MAX_TRAVEL = 0.18;
   public static final double ROOT_GROUND = RADIUS - HUB_Y - -0.084;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 72000.0;
   public static final double REAR_SPRING = 66000.0;
   public static final double FRONT_ANTI_ROLL = 26000.0;
   public static final double REAR_ANTI_ROLL = 16000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 0.9119999999999999;
   public static final double FRONT_AXLE_SHARE = 0.53;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.9119999999999999 - ROOT_GROUND, REAR_Z + 0.53 * WHEELBASE);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 14.0;
   public static final double KNUCKLE_MASS = 14.0;
   public static final String MODEL = "ivf:objmodels/suburban/suburban.obj";
   public static final String WHEEL_MODEL = "ivf:objmodels/suburban/suburban_wheel.obj";
   public static final String TEXTURE = "ivf:textures/suburban/suburban_black.png";
   public static final Vec3 ENGINE_CENTER = scaled(0.0, 0.3, 1.65);
   public static final Vec3 ENGINE_HALF = scaled(0.32, 0.25, 0.45);
   public static final Vec3 TRANSMISSION_CENTER = scaled(0.0, 0.05, 0.7);
   public static final Vec3 TRANSMISSION_HALF = scaled(0.2, 0.15, 0.45);
   public static final Vec3 FRONT_AXLE_CENTER = new Vec3(0.0, 0.0, FRONT_Z);
   public static final Vec3 FRONT_AXLE_HALF = scaled(0.6, 0.11, 0.13);
   public static final Vec3 REAR_AXLE_CENTER = new Vec3(0.0, 0.0, REAR_Z);
   public static final Vec3 REAR_AXLE_HALF = scaled(0.6, 0.12, 0.14);
   public static final Vec3 FUEL_CENTER = scaled(0.0, -0.03, -1.0);
   public static final Vec3 FUEL_HALF = scaled(0.45, 0.12, 0.4);
   public static final Vec3 COOLING_CENTER = scaled(0.0, 0.4, 2.35);
   public static final Vec3 COOLING_HALF = scaled(0.4, 0.25, 0.05);
   public static final double DOOR_MASS = 30.0;
   public static final double DOOR_OPEN_DEGREES = 70.0;
   public static final double HOOD_MASS = 22.0;
   public static final double HOOD_OPEN_DEGREES = 60.0;
   public static final double TAILGATE_MASS = 30.0;
   public static final double TAILGATE_OPEN_DEGREES = 90.0;
   public static final double LIFTGLASS_MASS = 15.0;
   public static final double LIFTGLASS_OPEN_DEGREES = 75.0;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", SuburbanGeometry.DOOR_LEFT_HINGE, Vec3.Y, Math.toRadians(-70.0), 30.0),
      new HumveeSpec.Panel("door_right", SuburbanGeometry.DOOR_RIGHT_HINGE, Vec3.Y, Math.toRadians(70.0), 30.0),
      new HumveeSpec.Panel("door_rear_left", SuburbanGeometry.DOOR_REAR_LEFT_HINGE, Vec3.Y, Math.toRadians(-70.0), 30.0),
      new HumveeSpec.Panel("door_rear_right", SuburbanGeometry.DOOR_REAR_RIGHT_HINGE, Vec3.Y, Math.toRadians(70.0), 30.0),
      new HumveeSpec.Panel("hood", SuburbanGeometry.HOOD_HINGE, Vec3.X, Math.toRadians(-60.0), 22.0),
      new HumveeSpec.Panel("tailgate", SuburbanGeometry.TAILGATE_HINGE, Vec3.X, Math.toRadians(-90.0), 30.0),
      new HumveeSpec.Panel("liftglass", SuburbanGeometry.LIFTGLASS_HINGE, Vec3.X, Math.toRadians(75.0), 15.0)
   );
   public static final List<VehicleSeat> SEAT_SPECS = seats();
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = SuburbanGeometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = SuburbanGeometry.STEERING_AXIS;
   public static final double STEERING_RIM_RADIUS = 0.276745493;
   public static final double EYE_LIFT = 0.1;
   private static final List<CubeVehicleBuilder.Cube> CUBES = MtsCar.cubes(SuburbanGeometry.solids());
   static final CubeVehicle VEHICLE = new MtsCar(
         "Chevrolet Suburban",
         "ivf:objmodels/suburban/suburban.obj",
         "ivf:textures/suburban/suburban_black.png",
         null,
         RADIUS,
         CUBES,
         SEAT_SPECS,
         PANELS,
         2450.0,
         TARGET_CG,
         ENGINE_CENTER,
         SuburbanGeometry.BODY_MIN,
         SuburbanGeometry.BODY_MAX,
         () -> VehicleProfile.SUBURBAN,
         () -> HumveeSteeringVisual.SUBURBAN,
         SuburbanSpec::build,
         new MtsCar.Skin(0.0, 4.0, 1.0, l -> l.y() > 1.008 && l.y() < 1.71715611 && l.z() > -3.54 && l.z() < 1.38)
      )
      .ownWheel("ivf:objmodels/suburban/suburban_wheel.obj")
      .seatDoors("door_left", "door_right", "door_rear_left", "door_rear_right", "door_rear_left", "door_rear_right", "door_rear_right")
      .eyeShift(new Vec3(0.0, 0.1, 0.0));

   private static List<VehicleSeat> seats() {
      ArrayList<VehicleSeat> list = new ArrayList<>();

      for (int i = 0; i < SuburbanGeometry.SEATS.size(); i++) {
         list.add(VehicleSeat.sittingAtBackrest(SuburbanGeometry.SEATS.get(i).anchor(), SuburbanGeometry.SEAT_FACING[i]));
      }

      return List.copyOf(list);
   }

   private SuburbanSpec() {
   }

   private static Vec3 scaled(double x, double y, double z) {
      return new Vec3(x * 1.2, y * 1.2, z * 1.2);
   }

   private static String category(CubeVehicleBuilder.Cube c) {
      double y = c.center().y();
      double z = c.center().z();
      return y < 0.06 ? "frame" : (z > 1.2 ? "front" : (z > -1.92 ? "cabin" : "rear"));
   }

   private static WheeledVehicleDefinition build(String id) {
      List<RigidPart> machinery = List.of(
         box("engine", 230.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 120.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("front-axle", 80.0, FRONT_AXLE_CENTER, FRONT_AXLE_HALF),
         box("rear-axle", 130.0, REAR_AXLE_CENTER, REAR_AXLE_HALF),
         box("fuel-fluids", 110.0, FUEL_CENTER, FUEL_HALF),
         box("cooling-battery", 40.0, COOLING_CENTER, COOLING_HALF)
      );
      return MtsCar.build(
         id,
         CUBES,
         SuburbanSpec::category,
         Map.of("frame", 560.0, "front", 130.0, "cabin", 420.0, "rear", 250.0),
         machinery,
         PANELS,
         SuburbanGeometry.WHEELS,
         new MtsCar.Chassis(
            RADIUS,
            WIDTH,
            36.0,
            14.0,
            14.0,
            2450.0,
            TARGET_CG,
            0.53,
            -0.084,
            -0.3,
            0.18,
            72000.0,
            66000.0,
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
