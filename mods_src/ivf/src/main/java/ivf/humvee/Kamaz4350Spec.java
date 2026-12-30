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

public final class Kamaz4350Spec {
   public static final double CURB_MASS = 7800.0;
   public static final double RADIUS = 0.75;
   public static final double WIDTH = 0.5;
   public static final double WHEEL_MASS = 200.0;
   public static final double REAL_RADIUS = 0.59;
   public static final double HUB_X = 1.28125;
   public static final double HUB_Y = 0.15;
   public static final double FRONT_Z = 2.625;
   public static final double REAR_Z = -2.625;
   public static final double WHEELBASE = 5.25;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(-2.625, 5.25);
   public static final SteeringLock LOCK = SteeringLock.of("kamaz4350", 4.18, 10.3, false, 5.25, 2.5625, 0.5);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(1.28125, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.6;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.5;
   public static final double REST_TRAVEL = -0.05;
   public static final double MIN_TRAVEL = -0.3;
   public static final double MAX_TRAVEL = 0.15;
   public static final double ROOT_GROUND = 0.65;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 190000.0;
   public static final double REAR_SPRING = 260000.0;
   public static final double FRONT_ANTI_ROLL = 90000.0;
   public static final double REAR_ANTI_ROLL = 80000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 1.45;
   public static final double FRONT_AXLE_SHARE = 0.56;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.7999999999999999, 0.3150000000000004);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 40.0;
   public static final double KNUCKLE_MASS = 40.0;
   public static final String WHEEL_MODEL = "ivf:objmodels/kamaz4350/kamaz4350_wheel.obj";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 0.74, 3.1);
   public static final Vec3 ENGINE_HALF = new Vec3(0.41, 0.29, 0.62);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, 0.7, 1.97);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.28, 0.24, 0.48);
   public static final Vec3 TRANSFER_CENTER = new Vec3(0.0, 0.44, 0.22);
   public static final Vec3 TRANSFER_HALF = new Vec3(0.34, 0.25, 0.34);
   public static final Vec3 FUEL_CENTER = new Vec3(1.0875, 0.575, -0.22);
   public static final Vec3 FUEL_HALF = new Vec3(0.42, 0.38, 0.77);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 1.0, 3.9);
   public static final Vec3 COOLING_HALF = new Vec3(0.6, 0.3, 0.08);
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", new Vec3(1.53125, 1.975, 3.875), new Vec3(0.0, -1.0, 0.0), Math.toRadians(94.0), 40.0),
      new HumveeSpec.Panel("door_right", new Vec3(-1.53125, 1.975, 3.875), Vec3.Y, Math.toRadians(94.0), 40.0),
      new HumveeSpec.Panel("bagaz_2", new Vec3(0.0, 1.125, -5.6125), Vec3.X, Math.toRadians(-124.0), 60.0)
   );
   public static final double BED_FLOOR = 1.125;
   public static final double BED_FRONT_Z = 0.5;
   public static final double BED_REAR_Z = -5.5;
   public static final double BENCH_TOP = 1.625;
   public static final double BENCH_X = 1.23125;
   public static final double BENCH_FRONT_Z = 0.34;
   public static final double BENCH_REAR_Z = -5.35;
   static final double HIP_ABOVE_BENCH = 0.125;
   public static final int BENCH_PLACES = 10;
   public static final int STANDING_PLACES = 9;
   public static final double BENCH_PITCH = 0.569;
   public static final double STANDING_PITCH = 0.6666666666666666;
   private static final List<VehicleSeat> CAB_SEATS = List.of(
      VehicleSeat.sitting(new Vec3(0.90625, 1.71, 2.62), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.90625, 1.71, 2.62), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.075, 1.71, 2.415), Double.NaN)
   );
   public static final int CAB_SEAT_COUNT = 3;
   public static final int FIRST_STANDING_SEAT = 23;
   public static final List<VehicleSeat> SEAT_SPECS = seats();
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = KamazGeometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = KamazGeometry.STEERING_AXIS;
   public static final HumveeSteeringVisual.Spec STEERING = new HumveeSteeringVisual.Spec(STEERING_PIVOT, STEERING_AXIS, 5.25, MAX_CENTER_STEERING, 3.5);
   public static final LedgeAssist.Spec LEDGE = new LedgeAssist.Spec(0.375, 1.1, 2.5);
   static final double SHEET_MM = 1.5;
   static final double BODY_MM = 3.0;
   static final double FRAME_MM = 7.0;
   private static WheeledVehicleDefinition template;
   public static final Vec3 DRIVER_EYE_SHIFT = new Vec3(0.0, 0.04, 0.05);
   public static final CubeVehicle VEHICLE = new Kamaz4350Spec.Vehicle();

   private static List<VehicleSeat> seats() {
      ArrayList<VehicleSeat> list = new ArrayList<>(CAB_SEATS);

      for (int side : new int[]{1, -1}) {
         for (int i = 0; i < 10; i++) {
            list.add(VehicleSeat.bench(new Vec3(side * 1.23125, 1.75, 0.34 - 0.569 * (i + 0.5)), VehicleSeat.facingAcross(side * 1.23125), 0.569));
         }
      }

      for (int i = 0; i < 9; i++) {
         list.add(VehicleSeat.standing(new Vec3(0.0, 1.125, 0.5 - 0.6666666666666666 * (i + 0.5)), 0.0, 0.6666666666666666));
      }

      return List.copyOf(list);
   }

   private Kamaz4350Spec() {
   }

   private static String category(QmpSolids.Solid s) {
      if (s.mesh().equals("kuzov")) {
         return "bed";
      } else if (!s.mesh().equals("body")) {
         return "interior";
      } else {
         Vec3 c = s.shape().center();
         return c.y() < 0.85 ? "chassis" : (c.y() > 2.9 ? "roof" : (c.z() > 3.6 ? "front" : "cabin"));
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
         QmpVehicleBuilder.box("engine", 850.0, ENGINE_CENTER, ENGINE_HALF),
         QmpVehicleBuilder.box("transmission", 320.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         QmpVehicleBuilder.box("transfer-case", 180.0, TRANSFER_CENTER, TRANSFER_HALF),
         QmpVehicleBuilder.box("fuel-fluids", 300.0, FUEL_CENTER, FUEL_HALF),
         QmpVehicleBuilder.box("cooling-battery", 120.0, COOLING_CENTER, COOLING_HALF)
      );
      ArrayList<QmpVehicleBuilder.WheelSite> sites = new ArrayList<>();

      for (int axle = 0; axle < 2; axle++) {
         for (int x : new int[]{1, -1}) {
            sites.add(new QmpVehicleBuilder.WheelSite(wheelId(axle, x), new Vec3(x * 1.28125, 0.15, axle == 0 ? 2.625 : -2.625)));
         }
      }

      return QmpVehicleBuilder.build(
         "builtin/kamaz4350-template",
         new QmpVehicleBuilder.Layout(
            Kamaz4350Spec.Solids.ALL,
            Kamaz4350Spec::category,
            Map.of("chassis", 2100.0, "roof", 80.0, "front", 300.0, "cabin", 700.0, "bed", 1300.0, "interior", 100.0),
            machinery,
            PANELS,
            sites,
            0.75,
            0.5,
            200.0,
            40.0,
            40.0,
            7800.0,
            TARGET_CG,
            0.56,
            -0.05,
            -0.3,
            0.15,
            190000.0,
            260000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(300000.0, 2500.0, 8000.0),
            TireSpec.truck()
         )
      );
   }

   public static String wheelId(int axle, int side) {
      return (side > 0 ? "left" : "right") + (axle == 0 ? "-front" : "-rear");
   }

   public static int solidCount() {
      return Kamaz4350Spec.Solids.ALL.size();
   }

   private static final class Solids {
      static final List<QmpSolids.Solid> ALL = KamazGeometry.solids();
   }

   private static final class Vehicle implements CubeVehicle {
      private final Vec3 min;
      private final Vec3 max;

      Vehicle() {
         double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
         double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

         for (QmpSolids.Solid s : Kamaz4350Spec.Solids.ALL) {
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
         return "KamAZ-4350";
      }

      @Override
      public String model() {
         return "ivf:objmodels/kamaz4350/kamaz4350.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/kamaz4350/kamaz4350_green.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return Kamaz4350Spec.SEAT_SPECS;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return Kamaz4350Spec.PANELS;
      }

      @Override
      public double curbMass() {
         return 7800.0;
      }

      @Override
      public Vec3 targetCg() {
         return Kamaz4350Spec.TARGET_CG;
      }

      @Override
      public VehicleProfile profile() {
         return VehicleProfile.KAMAZ4350;
      }

      @Override
      public Vec3 enginePoint() {
         return Kamaz4350Spec.ENGINE_CENTER;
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
         WheeledVehicleDefinition base = Kamaz4350Spec.template();
         return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return QmpVehicleBuilder.panelParts(Kamaz4350Spec.Solids.ALL, panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return QmpVehicleBuilder.hullShapes(Kamaz4350Spec.Solids.ALL, Kamaz4350Spec.PANELS);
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
         return local.z() > 0.8 ? List.of() : IntStream.range(3, Kamaz4350Spec.SEATS.size()).boxed().toList();
      }

      @Override
      public boolean weaponsAllowed(int seat) {
         return seat >= 3;
      }

      @Override
      public int dismountSide(int seat) {
         return seat == 0 ? 1 : (seat < 3 ? -1 : (Kamaz4350Spec.SEATS.get(Math.min(seat, Kamaz4350Spec.SEATS.size() - 1)).x() >= 0.0 ? 1 : -1));
      }

      @Override
      public double dismountZ(int seat) {
         int i = Math.max(0, Math.min(Kamaz4350Spec.SEATS.size() - 1, seat));
         return Kamaz4350Spec.SEATS.get(i).z() - (i < 3 ? 0.15 : 0.0);
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return Kamaz4350Spec.STEERING;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         if (panel) {
            return 1.5;
         } else if (local.y() < 0.85) {
            return 7.0;
         } else {
            return local.z() < 0.7 ? 3.0 : 1.5;
         }
      }

      @Override
      public boolean glass(Vec3 local) {
         boolean windscreen = local.z() > 3.76 && local.z() < 4.08 && local.y() > 2.19 && local.y() < 2.9 && Math.abs(local.x()) < 1.395;
         boolean side = Math.abs(local.x()) > 1.34
            && Math.abs(local.x()) < 1.56
            && local.y() > 2.18
            && local.y() < 2.83
            && local.z() > 2.74
            && local.z() < 3.82;
         boolean rear = local.z() > 1.64 && local.z() < 1.8 && local.y() > 2.28 && local.y() < 2.8 && Math.abs(local.x()) < 0.7;
         return windscreen || side || rear;
      }

      @Override
      public double hullScale() {
         return 1.0;
      }

      @Override
      public Vec3 eyeShift(int seat) {
         return seat == 0 ? Kamaz4350Spec.DRIVER_EYE_SHIFT : Vec3.ZERO;
      }

      @Override
      public int solidCount() {
         return Kamaz4350Spec.Solids.ALL.size();
      }

      @Override
      public String wheelModel() {
         return "ivf:objmodels/kamaz4350/kamaz4350_wheel.obj";
      }

      @Override
      public String steeringMesh() {
         return "rul";
      }

      @Override
      public double[] cargoBed() {
         return new double[]{1.125, 0.5, -5.5, 0.7};
      }

      @Override
      public boolean cargoBlocksSeat(int seat) {
         return seat >= 23;
      }
   }
}
