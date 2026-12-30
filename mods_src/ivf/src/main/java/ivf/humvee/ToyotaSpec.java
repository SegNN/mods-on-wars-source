package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.AckermannSteering;
import ivf.physics.vehicle.Differential;
import ivf.physics.vehicle.TireSpec;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

public final class ToyotaSpec {
   public static final double CURB_MASS = 2100.0;
   public static final double RADIUS = 0.5;
   public static final double WIDTH = 0.3125;
   public static final double WHEEL_MASS = 45.0;
   public static final double HUB_X = 0.96875;
   public static final double HUB_Y = 0.5;
   public static final double FRONT_Z = 2.33125;
   public static final double REAR_Z = -1.55;
   public static final double WHEELBASE = 3.8812499999999996;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(-1.55, 3.8812499999999996);
   public static final SteeringLock LOCK = SteeringLock.of("toyota", 3.085, 5.9, true, 3.8812499999999996, 1.9375, 0.3125);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(0.96875, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.2;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.0;
   public static final double REST_TRAVEL = -0.06;
   public static final double MIN_TRAVEL = -0.3;
   public static final double MAX_TRAVEL = 0.12;
   public static final double ROOT_GROUND = 0.06;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 70000.0;
   public static final double REAR_SPRING = 60000.0;
   public static final double FRONT_ANTI_ROLL = 28000.0;
   public static final double REAR_ANTI_ROLL = 20000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 0.95;
   public static final double FRONT_AXLE_SHARE = 0.54;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.8899999999999999, 0.5458749999999999);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 15.0;
   public static final double KNUCKLE_MASS = 15.0;
   public static final String MODEL = "ivf:objmodels/toyota/toyota.obj";
   public static final String TEXTURE = "ivf:textures/toyota/toyota_green.png";
   public static final String WHEEL_MODEL = "ivf:objmodels/toyota/toyota_wheel.obj";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 1.05, 2.35);
   public static final Vec3 ENGINE_HALF = new Vec3(0.36, 0.3, 0.42);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, 0.96, 1.2);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.15, 0.13, 0.38);
   public static final Vec3 TRANSFER_CENTER = new Vec3(0.0, 0.77, 0.45);
   public static final Vec3 TRANSFER_HALF = new Vec3(0.2, 0.08, 0.25);
   public static final Vec3 FUEL_CENTER = new Vec3(0.0, 0.77, -1.5);
   public static final Vec3 FUEL_HALF = new Vec3(0.35, 0.08, 0.5);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 1.05, 2.78);
   public static final Vec3 COOLING_HALF = new Vec3(0.4, 0.28, 0.04);
   public static final double DOOR_MASS = 28.0;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", ToyotaGeometry.DOOR_LEFT_HINGE, Vec3.Y, Math.toRadians(-94.0), 28.0),
      new HumveeSpec.Panel("door_right", ToyotaGeometry.DOOR_RIGHT_HINGE, Vec3.Y, Math.toRadians(94.0), 28.0)
   );
   private static final double BED_FRONT_Z = -0.15;
   public static final int CAB_SEAT_COUNT = 2;
   public static final double BED_FLOOR = 0.864;
   public static final List<VehicleSeat> SEAT_SPECS = List.of(
      VehicleSeat.sitting(new Vec3(0.45, 1.12, 0.4), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.45, 1.12, 0.4), Double.NaN),
      VehicleSeat.standing(new Vec3(0.32, 0.864, -1.55), 0.0, 0.64),
      VehicleSeat.standing(new Vec3(-0.32, 0.864, -1.55), 0.0, 0.64),
      VehicleSeat.standing(new Vec3(0.32, 0.864, -2.2), 0.0, 0.64),
      VehicleSeat.standing(new Vec3(-0.32, 0.864, -2.2), 0.0, 0.64)
   );
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = ToyotaGeometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = ToyotaGeometry.STEERING_AXIS;
   static final CubeVehicle VEHICLE = new CubeVehicle() {
      @Override
      public String displayName() {
         return "Toyota pickup";
      }

      @Override
      public String model() {
         return "ivf:objmodels/toyota/toyota.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/toyota/toyota_green.png";
      }

      @Override
      public String wheelModel() {
         return "ivf:objmodels/toyota/toyota_wheel.obj";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return ToyotaSpec.SEAT_SPECS;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return ToyotaSpec.PANELS;
      }

      @Override
      public double curbMass() {
         return 2100.0;
      }

      @Override
      public Vec3 targetCg() {
         return ToyotaSpec.TARGET_CG;
      }

      @Override
      public VehicleProfile profile() {
         return VehicleProfile.TOYOTA;
      }

      @Override
      public Vec3 enginePoint() {
         return ToyotaSpec.ENGINE_CENTER;
      }

      @Override
      public Vec3 bodyMin() {
         return ToyotaGeometry.BODY_MIN;
      }

      @Override
      public Vec3 bodyMax() {
         return ToyotaGeometry.BODY_MAX;
      }

      @Override
      public WheeledVehicleDefinition definition(String id) {
         return ToyotaSpec.definition(id);
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return ToyotaSpec.panelParts(panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return ToyotaSpec.hullShapes();
      }

      @Override
      public double seatHalfWidth() {
         return 0.22;
      }

      @Override
      public String seatPanel(int seat) {
         return seat >= 2 ? null : (seat == 0 ? "door_left" : "door_right");
      }

      @Override
      public boolean weaponsAllowed(int seat) {
         return seat >= 2;
      }

      @Override
      public List<Integer> boardingSeats(Vec3 local) {
         return local.z() > -0.15 ? List.of() : IntStream.range(2, ToyotaSpec.SEATS.size()).boxed().toList();
      }

      @Override
      public int dismountSide(int seat) {
         return seat == 0 ? 1 : (seat <= 1 ? -1 : (ToyotaSpec.SEATS.get(seat).x() > 0.0 ? 1 : -1));
      }

      @Override
      public double dismountZ(int seat) {
         return ToyotaSpec.SEATS.get(Math.max(0, Math.min(ToyotaSpec.SEATS.size() - 1, seat))).z() - 0.15;
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return HumveeSteeringVisual.TOYOTA;
      }

      @Override
      public double[] cargoBed() {
         return new double[]{0.864, -1.2, -2.6, 0.62};
      }

      @Override
      public boolean cargoBlocksSeat(int seat) {
         return seat >= 2;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         return local.y() < 0.9 ? 5.0 : 1.5;
      }

      @Override
      public double hullScale() {
         return 1.5;
      }

      @Override
      public boolean glass(Vec3 local) {
         return local.y() > 1.5 && local.y() < 2.2 && local.z() > -0.1 && local.z() < 1.7;
      }

      @Override
      public int solidCount() {
         return ToyotaSpec.solidCount();
      }
   };

   private ToyotaSpec() {
   }

   public static WheeledVehicleDefinition definition(String id) {
      WheeledVehicleDefinition base = ToyotaSpec.Template.BASE;
      return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
   }

   public static List<ShapeChild> hullShapes() {
      return CubeVehicleBuilder.hullShapes(ToyotaSpec.Geometry.CUBES);
   }

   public static List<RigidPart> panelParts(HumveeSpec.Panel panel) {
      return CubeVehicleBuilder.panelParts(ToyotaSpec.Geometry.CUBES, panel);
   }

   public static HumveeSpec.Panel panel(String mesh) {
      return PANELS.stream().filter(p -> p.mesh().equals(mesh)).findFirst().orElseThrow();
   }

   public static int solidCount() {
      return ToyotaSpec.Geometry.CUBES.size();
   }

   private static String category(CubeVehicleBuilder.Cube c) {
      double y = c.center().y();
      double z = c.center().z();
      return y < 0.9 ? "frame" : (z > 1.78 ? "front" : (z > -0.15 ? "cabin" : "bed"));
   }

   private static WheeledVehicleDefinition build(String id) {
      List<RigidPart> machinery = List.of(
         box("engine", 230.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 90.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("transfer-case", 60.0, TRANSFER_CENTER, TRANSFER_HALF),
         box("fuel-fluids", 70.0, FUEL_CENTER, FUEL_HALF),
         box("cooling-battery", 30.0, COOLING_CENTER, COOLING_HALF)
      );
      ArrayList<CubeVehicleBuilder.WheelSite> sites = new ArrayList<>();

      for (ToyotaGeometry.Wheel w : ToyotaGeometry.WHEELS) {
         sites.add(new CubeVehicleBuilder.WheelSite(w.id(), w.hub()));
      }

      return CubeVehicleBuilder.build(
         id,
         new CubeVehicleBuilder.Layout(
            ToyotaSpec.Geometry.CUBES,
            ToyotaSpec::category,
            Map.of("frame", 520.0, "front", 260.0, "cabin", 330.0, "bed", 470.0),
            machinery,
            PANELS,
            sites,
            0.5,
            0.3125,
            45.0,
            15.0,
            15.0,
            2100.0,
            TARGET_CG,
            0.54,
            -0.06,
            -0.3,
            0.12,
            70000.0,
            60000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(120000.0, 1000.0, 2200.0),
            TireSpec.truck()
         )
      );
   }

   private static RigidPart box(String id, double mass, Vec3 p, Vec3 half) {
      return CubeVehicleBuilder.box(id, mass, p, half);
   }

   private static final class Geometry {
      static final List<CubeVehicleBuilder.Cube> CUBES = ToyotaGeometry.solids()
         .stream()
         .map(c -> new CubeVehicleBuilder.Cube(c.mesh(), c.id(), c.center(), c.half(), c.rotation()))
         .toList();
   }

   private static final class Template {
      static final WheeledVehicleDefinition BASE = ToyotaSpec.build("builtin/toyota-template");
   }
}
