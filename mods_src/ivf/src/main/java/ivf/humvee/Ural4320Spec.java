package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.AckermannSteering;
import ivf.physics.vehicle.Differential;
import ivf.physics.vehicle.LedgeAssist;
import ivf.physics.vehicle.TireSpec;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

public final class Ural4320Spec {
   public static final double CURB_MASS = 8050.0;
   public static final double RADIUS = 0.703125;
   public static final double WIDTH = 0.471802;
   public static final double WHEEL_MASS = 200.0;
   public static final double REAL_RADIUS = 0.57;
   public static final double HUB_X = 1.23338;
   public static final double HUB_Y = 0.13588;
   public static final double FRONT_Z = 3.06052;
   public static final double MID_Z = -1.38581;
   public static final double REAR_Z = -3.1371;
   public static final double EFFECTIVE_REAR_Z = -2.261455;
   public static final double REAR_HALF_SPAN = 0.8756450000000001;
   public static final double WHEELBASE = 5.321975;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(-2.261455, 5.321975, 0.8756450000000001);
   public static final SteeringLock LOCK = SteeringLock.of("ural4320", 4.225, 11.25, false, 5.321975, 2.46676, 0.471802);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(1.23338, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.6;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.5;
   public static final double REST_TRAVEL = -0.05;
   public static final double MIN_TRAVEL = -0.3;
   public static final double MAX_TRAVEL = 0.15;
   public static final double ROOT_GROUND = 0.617245;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 180000.0;
   public static final double REAR_SPRING = 150000.0;
   public static final double FRONT_ANTI_ROLL = 90000.0;
   public static final double MID_ANTI_ROLL = 40000.0;
   public static final double REAR_ANTI_ROLL = 40000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 1.45;
   public static final double FRONT_AXLE_SHARE = 0.52;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.8327549999999999, 0.5059719999999999);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 40.0;
   public static final double KNUCKLE_MASS = 40.0;
   public static final String WHEEL_MODEL = "ivf:objmodels/ural4320/ural4320_wheel.obj";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 1.25, 3.4);
   public static final Vec3 ENGINE_HALF = new Vec3(0.5, 0.4, 0.6);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, 1.0, 2.2);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.3, 0.25, 0.4);
   public static final Vec3 TRANSFER_CENTER = new Vec3(0.0, 0.45, -0.3);
   public static final Vec3 TRANSFER_HALF = new Vec3(0.3, 0.2, 0.3);
   public static final Vec3 FUEL_CENTER = new Vec3(0.95, 0.65, 0.3);
   public static final Vec3 FUEL_HALF = new Vec3(0.28, 0.28, 0.6);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 1.35, 4.15);
   public static final Vec3 COOLING_HALF = new Vec3(0.6, 0.4, 0.1);
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", new Vec3(1.2625, 1.432755, 2.2125), new Vec3(0.0, -1.0, 0.0), Math.toRadians(88.0), 40.0),
      new HumveeSpec.Panel("door_right", new Vec3(-1.2625, 1.432755, 2.2125), Vec3.Y, Math.toRadians(88.0), 40.0),
      new HumveeSpec.Panel("bagaz_2", new Vec3(-0.02458, 1.19156, -4.81244), Vec3.X, Math.toRadians(-124.0), 60.0)
   );
   public static final double BED_FLOOR = 1.19312;
   public static final double BENCH_TOP = 1.69312;
   public static final double BENCH_X = 1.15625;
   public static final double BENCH_FRONT_Z = 0.12479;
   public static final double BENCH_REAR_Z = -4.75021;
   static final double HIP_ABOVE_BENCH = 0.125;
   public static final int BENCH_PLACES = 9;
   public static final int STANDING_PLACES = 9;
   public static final double BENCH_PITCH = 0.5416666666666666;
   private static final List<VehicleSeat> CAB_SEATS = List.of(
      VehicleSeat.sitting(new Vec3(0.58971, 1.45906, 1.37538), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.65825, 1.41906, 1.37538), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.03302, 1.41906, 1.37538), Double.NaN)
   );
   public static final int CAB_SEAT_COUNT = 3;
   public static final int FIRST_STANDING_SEAT = 21;
   public static final List<VehicleSeat> SEAT_SPECS = seats();
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = QmpUral4320Geometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = QmpUral4320Geometry.STEERING_AXIS;
   public static final HumveeSteeringVisual.Spec STEERING = new HumveeSteeringVisual.Spec(STEERING_PIVOT, STEERING_AXIS, 5.321975, MAX_CENTER_STEERING, 3.5);
   public static final LedgeAssist.Spec LEDGE = new LedgeAssist.Spec(0.3515625, 1.1, 2.5);
   static final double SHEET_MM = 1.5;
   static final double BODY_MM = 3.0;
   static final double FRAME_MM = 7.0;
   private static WheeledVehicleDefinition template;
   public static final CubeVehicle VEHICLE = new Ural4320Spec.Vehicle();

   private static List<VehicleSeat> seats() {
      ArrayList<VehicleSeat> list = new ArrayList<>(CAB_SEATS);

      for (int side : new int[]{1, -1}) {
         for (int i = 0; i < 9; i++) {
            list.add(
               VehicleSeat.bench(
                  new Vec3(side * 1.15625, 1.81812, 0.12479 - 0.5416666666666666 * (i + 0.5)), VehicleSeat.facingAcross(side * 1.15625), 0.5416666666666666
               )
            );
         }
      }

      for (int i = 0; i < 9; i++) {
         list.add(VehicleSeat.standing(new Vec3(0.0, 1.19312, 0.12479 - 0.5416666666666666 * (i + 0.5)), 0.0, 0.5416666666666666));
      }

      return List.copyOf(list);
   }

   private Ural4320Spec() {
   }

   private static String category(QmpSolids.Solid s) {
      if (s.mesh().equals("kuzov")) {
         return "bed";
      } else if (!s.mesh().equals("body")) {
         return "interior";
      } else {
         Vec3 c = s.shape().center();
         return c.y() < 0.85 ? "chassis" : (c.y() > 2.5 ? "roof" : (c.z() > 2.3 ? "front" : "cabin"));
      }
   }

   private static synchronized WheeledVehicleDefinition template() {
      if (template == null) {
         template = build();
      }

      return template;
   }

   private static WheeledVehicleDefinition build() {
      List<RigidPart> machinery = List.of(
         QmpVehicleBuilder.box("engine", 750.0, ENGINE_CENTER, ENGINE_HALF),
         QmpVehicleBuilder.box("transmission", 280.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         QmpVehicleBuilder.box("transfer-case", 160.0, TRANSFER_CENTER, TRANSFER_HALF),
         QmpVehicleBuilder.box("fuel-fluids", 360.0, FUEL_CENTER, FUEL_HALF),
         QmpVehicleBuilder.box("cooling-battery", 120.0, COOLING_CENTER, COOLING_HALF)
      );
      ArrayList<QmpVehicleBuilder.WheelSite> sites = new ArrayList<>();
      double[] axles = new double[]{3.06052, -1.38581, -3.1371};

      for (int axle = 0; axle < 3; axle++) {
         for (int x : new int[]{1, -1}) {
            sites.add(new QmpVehicleBuilder.WheelSite(wheelId(axle, x), new Vec3(x * 1.23338, 0.13588, axles[axle])));
         }
      }

      return QmpVehicleBuilder.build(
         "builtin/ural4320-template",
         new QmpVehicleBuilder.Layout(
            Ural4320Spec.Solids.ALL,
            Ural4320Spec::category,
            Map.of("chassis", 2000.0, "roof", 60.0, "front", 400.0, "cabin", 600.0, "bed", 1300.0, "interior", 100.0),
            machinery,
            PANELS,
            sites,
            0.703125,
            0.471802,
            200.0,
            40.0,
            40.0,
            8050.0,
            TARGET_CG,
            0.52,
            -0.05,
            -0.3,
            0.15,
            180000.0,
            150000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(300000.0, 2500.0, 8000.0),
            TireSpec.truck()
         )
      );
   }

   public static String wheelId(int axle, int side) {
      return (side > 0 ? "left" : "right") + (axle == 0 ? "-front" : (axle == 1 ? "-mid" : "-rear"));
   }

   public static int solidCount() {
      return Ural4320Spec.Solids.ALL.size();
   }

   private static final class Solids {
      static final List<QmpSolids.Solid> ALL = QmpUral4320Geometry.solids();
   }

   private static final class Vehicle implements CubeVehicle {
      private final Vec3 min;
      private final Vec3 max;

      Vehicle() {
         double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
         double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

         for (QmpSolids.Solid s : Ural4320Spec.Solids.ALL) {
            if (s.shape().volume() > 1.0E-4 && (s.mesh().equals("body") || s.mesh().equals("kuzov"))) {
               for (Vec3 v : s.shape().vertices()) {
                  lo[0] = Math.min(lo[0], v.x());
                  lo[1] = Math.min(lo[1], v.y());
                  lo[2] = Math.min(lo[2], v.z());
                  hi[0] = Math.max(hi[0], v.x());
                  hi[1] = Math.max(hi[1], v.y());
                  hi[2] = Math.max(hi[2], v.z());
               }
            }
         }

         this.min = new Vec3(lo[0], lo[1], lo[2]);
         this.max = new Vec3(hi[0], hi[1], hi[2]);
      }

      @Override
      public String displayName() {
         return "Ural-4320";
      }

      @Override
      public String model() {
         return "ivf:objmodels/ural4320/ural4320.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/ural4320/ural4320_green.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return Ural4320Spec.SEAT_SPECS;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return Ural4320Spec.PANELS;
      }

      @Override
      public double curbMass() {
         return 8050.0;
      }

      @Override
      public Vec3 targetCg() {
         return Ural4320Spec.TARGET_CG;
      }

      @Override
      public VehicleProfile profile() {
         return VehicleProfile.URAL4320;
      }

      @Override
      public Vec3 enginePoint() {
         return Ural4320Spec.ENGINE_CENTER;
      }

      @Override
      public Vec3 bodyMin() {
         return this.min;
      }

      @Override
      public Vec3 bodyMax() {
         return this.max;
      }

      @Override
      public WheeledVehicleDefinition definition(String id) {
         WheeledVehicleDefinition base = Ural4320Spec.template();
         return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return QmpVehicleBuilder.panelParts(Ural4320Spec.Solids.ALL, panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return QmpVehicleBuilder.hullShapes(Ural4320Spec.Solids.ALL, Ural4320Spec.PANELS);
      }

      @Override
      public double seatHalfWidth() {
         return 0.22;
      }

      @Override
      public String seatPanel(int seat) {
         return seat == 0 ? "door_left" : (seat < 3 ? "door_right" : null);
      }

      @Override
      public List<Integer> boardingSeats(Vec3 local) {
         return local.z() > 0.42479 ? List.of() : IntStream.range(3, Ural4320Spec.SEATS.size()).boxed().toList();
      }

      @Override
      public boolean weaponsAllowed(int seat) {
         return seat >= 3;
      }

      @Override
      public int dismountSide(int seat) {
         return seat == 0 ? 1 : (seat < 3 ? -1 : (Ural4320Spec.SEATS.get(Math.min(seat, Ural4320Spec.SEATS.size() - 1)).x() >= 0.0 ? 1 : -1));
      }

      @Override
      public double dismountZ(int seat) {
         int i = Math.max(0, Math.min(Ural4320Spec.SEATS.size() - 1, seat));
         return Ural4320Spec.SEATS.get(i).z() - (i < 3 ? 0.15 : 0.0);
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return Ural4320Spec.STEERING;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         if (panel) {
            return 1.5;
         } else if (local.y() < 0.85) {
            return 7.0;
         } else {
            return local.z() < 0.22479 ? 3.0 : 1.5;
         }
      }

      @Override
      public boolean glass(Vec3 local) {
         if (!(local.y() < 2.02) && !(local.y() > 2.56)) {
            double x = Math.abs(local.x());
            double z = local.z();
            return z > 2.1 && z < 2.65 && x < 1.2 || x > 1.12 && x < 1.3 && z > 1.3 && z < 2.2 || z > 0.94 && z < 1.08 && x < 0.62;
         } else {
            return false;
         }
      }

      @Override
      public double hullScale() {
         return 1.0;
      }

      @Override
      public int solidCount() {
         return Ural4320Spec.Solids.ALL.size();
      }

      @Override
      public String wheelModel() {
         return "ivf:objmodels/ural4320/ural4320_wheel.obj";
      }

      @Override
      public String steeringMesh() {
         return "rul";
      }

      @Override
      public double[] cargoBed() {
         return new double[]{1.19312, 0.12479, -4.75021, 0.62};
      }

      @Override
      public boolean cargoBlocksSeat(int seat) {
         return seat >= 21;
      }
   }
}
