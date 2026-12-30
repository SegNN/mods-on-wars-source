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
import java.util.Set;
import java.util.stream.IntStream;

public final class Btr80Spec {
   public static final double CURB_MASS = 13600.0;
   public static final double RADIUS = 0.703125;
   public static final double WIDTH = 0.471802;
   public static final double WHEEL_MASS = 160.0;
   public static final double REAL_RADIUS = 0.545;
   public static final double HUB_X = 1.53125;
   public static final double HUB_Y = -0.93947;
   public static final double[] AXLE_Z = new double[]{1.37532, -0.49968, -2.4528, -4.3278};
   public static final double EFFECTIVE_REAR_Z = (AXLE_Z[2] + AXLE_Z[3]) / 2.0;
   public static final double REAR_HALF_SPAN = (AXLE_Z[2] - AXLE_Z[3]) / 2.0;
   public static final double WHEELBASE = AXLE_Z[0] - EFFECTIVE_REAR_Z;
   public static final double STEERED_SPAN = AXLE_Z[0] - AXLE_Z[1];
   public static final AckermannSteering ACKERMANN = new AckermannSteering(EFFECTIVE_REAR_Z, WHEELBASE, REAR_HALF_SPAN, STEERED_SPAN);
   public static final SteeringLock LOCK = SteeringLock.of("btr80", 3.67, 12.9, false, WHEELBASE, 3.0625, 0.471802);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(1.53125, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.8;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.5;
   public static final double REST_TRAVEL = -0.05;
   public static final double MIN_TRAVEL = -0.3;
   public static final double MAX_TRAVEL = 0.15;
   public static final double ROOT_GROUND = 1.692595;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 100000.0;
   public static final double REAR_SPRING = 95000.0;
   public static final double ANTI_ROLL = 50000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 1.45;
   public static final double FRONT_AXLE_SHARE = 0.25;
   public static final Vec3 TARGET_CG = new Vec3(0.0, -0.24259500000000012, (AXLE_Z[0] + AXLE_Z[1] + AXLE_Z[2] + AXLE_Z[3]) / 4.0);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 50.0;
   public static final double KNUCKLE_MASS = 50.0;
   public static final String WHEEL_MODEL = "ivf:objmodels/btr80/btr80_wheel.obj";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, -0.1, -4.6);
   public static final Vec3 ENGINE_HALF = new Vec3(0.55, 0.4, 0.6);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, -0.55, -3.5);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.3, 0.25, 0.35);
   public static final Vec3 TRANSFER_CENTER = new Vec3(0.0, -0.75, -1.5);
   public static final Vec3 TRANSFER_HALF = new Vec3(0.25, 0.15, 0.3);
   public static final Vec3 FUEL_CENTER = new Vec3(0.0, -0.55, -2.75);
   public static final Vec3 FUEL_HALF = new Vec3(0.9, 0.15, 0.3);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 0.3, -5.5);
   public static final Vec3 COOLING_HALF = new Vec3(0.7, 0.25, 0.12);
   public static final Vec3 WEAPON_MOUNT = new Vec3(0.0, 0.7, 0.0);
   public static final Vec3 WEAPON_MOUNT_A = new Vec3(0.0, 0.56, 0.0);
   public static final Vec3 TURRET_CENTER = new Vec3(0.0, 1.05, 0.0);
   public static final Vec3 TURRET_HALF = new Vec3(0.62, 0.26, 0.62);
   public static final double TURRET_MASS = 700.0;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("hatch1", new Vec3(0.43959, 0.70489, 0.99701), new Vec3(-1.0, 0.0, 0.0), Math.toRadians(94.0), 30.0),
      new HumveeSpec.Panel("hatch2", new Vec3(-0.5054, 0.70482, 1.53271), Vec3.X, Math.toRadians(89.0), 30.0),
      new HumveeSpec.Panel("hatch4", new Vec3(0.43959, 0.63026, -2.09921), Vec3.Z, Math.toRadians(91.0), 30.0),
      new HumveeSpec.Panel("hatch3", new Vec3(-0.5054, 0.63026, -2.09921), new Vec3(0.0, 0.0, -1.0), Math.toRadians(95.0), 30.0),
      new HumveeSpec.Panel("door_left", new Vec3(1.42533, 0.16335, -1.0324), new Vec3(0.6371, -0.7707, 0.0).normalized(), Math.toRadians(97.3), 30.0),
      new HumveeSpec.Panel("door_right", new Vec3(-1.5084, 0.16335, -1.0324), new Vec3(0.6371, 0.7707, 0.0).normalized(), Math.toRadians(97.3), 30.0),
      new HumveeSpec.Panel("bagaz", new Vec3(1.08641, -0.84634, -1.47908), new Vec3(0.0, 0.0, -1.0), Math.toRadians(89.0), 45.0),
      new HumveeSpec.Panel("bagaz_2", new Vec3(-1.15902, -0.84634, -1.47908), Vec3.Z, Math.toRadians(82.0), 45.0)
   );
   public static final int GUNNER_SEAT = 2;
   public static final int FIRST_BENCH_SEAT = 4;
   public static final int BENCH_PLACES = 3;
   public static final double LEFT_BENCH_X = 0.13833;
   public static final double RIGHT_BENCH_X = -0.18745;
   public static final double BENCH_FRONT_Z = -0.88;
   public static final double BENCH_PITCH = 0.6;
   public static final double SEAT_Y = -0.48879;
   public static final List<VehicleSeat> SEAT_SPECS = seats(new Vec3(0.2195, -0.15247, -0.47595));
   public static final List<VehicleSeat> SEAT_SPECS_A = seats(new Vec3(0.19433, WEAPON_MOUNT_A.y() - 0.66166, -0.30916));
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 DRIVER_EYE_SHIFT = new Vec3(0.0, 0.03, 0.1);
   public static final Vec3 STEERING_PIVOT = QmpBtr80Geometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = QmpBtr80Geometry.STEERING_AXIS;
   public static final HumveeSteeringVisual.Spec STEERING = new HumveeSteeringVisual.Spec(STEERING_PIVOT, STEERING_AXIS, WHEELBASE, MAX_CENTER_STEERING, 3.5);
   public static final LedgeAssist.Spec LEDGE = new LedgeAssist.Spec(0.3515625, 1.1, 2.5);
   static final double FRONT_MM = 15.0;
   static final double SIDE_MM = 15.0;
   static final double DOOR_MM = 9.0;
   static final double ROOF_MM = 7.0;
   static final double REAR_MM = 7.0;
   static final double FLOOR_MM = 7.0;
   static final double ADD_ON_MM = 6.0;
   private static WheeledVehicleDefinition template;
   public static final CubeVehicle VEHICLE = new Btr80Spec.Vehicle(
      "BTR-80UP", "kpvt", "btr80_turret", Set.of("gunbtr80", "turrbtr80"), SEAT_SPECS, 0.0, WEAPON_MOUNT
   );
   public static final CubeVehicle BTR80A = new Btr80Spec.Vehicle(
      "BTR-80A", "2a72", "btr80a_turret", Set.of("btr80gun", "btr80turr"), SEAT_SPECS_A, 6.0, WEAPON_MOUNT_A
   );

   private static List<VehicleSeat> seats(Vec3 gunner) {
      ArrayList<VehicleSeat> list = new ArrayList<>(
         List.of(
            VehicleSeat.sitting(new Vec3(0.4569, -0.48879, 1.38744), Double.NaN),
            VehicleSeat.sitting(new Vec3(-0.53131, -0.48879, 1.38744), Double.NaN),
            VehicleSeat.sitting(gunner, Double.NaN),
            VehicleSeat.sitting(new Vec3(-0.89124, -0.48879, 0.74941), 0.0)
         )
      );

      for (double x : new double[]{0.13833, -0.18745}) {
         for (int i = 0; i < 3; i++) {
            list.add(VehicleSeat.bench(new Vec3(x, -0.48879, -0.88 - 0.6 * (i + 0.5)), -VehicleSeat.facingAcross(x), 0.6));
         }
      }

      return List.copyOf(list);
   }

   private Btr80Spec() {
   }

   private static String category(QmpSolids.Solid s) {
      if (!s.mesh().equals("body")) {
         return "interior";
      } else {
         Vec3 c = s.shape().center();
         return c.y() < -0.45 ? "chassis" : (c.y() > 0.6 ? "roof" : (c.z() > 1.9 ? "front" : (c.z() < -3.6 ? "rear" : "cabin")));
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
         QmpVehicleBuilder.box("engine", 950.0, ENGINE_CENTER, ENGINE_HALF),
         QmpVehicleBuilder.box("transmission", 350.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         QmpVehicleBuilder.box("transfer-case", 200.0, TRANSFER_CENTER, TRANSFER_HALF),
         QmpVehicleBuilder.box("fuel-fluids", 300.0, FUEL_CENTER, FUEL_HALF),
         QmpVehicleBuilder.box("cooling-battery", 200.0, COOLING_CENTER, COOLING_HALF),
         QmpVehicleBuilder.box("turret-ring", 700.0, TURRET_CENTER, TURRET_HALF)
      );
      ArrayList<QmpVehicleBuilder.WheelSite> sites = new ArrayList<>();

      for (int axle = 0; axle < 4; axle++) {
         for (int x : new int[]{1, -1}) {
            sites.add(new QmpVehicleBuilder.WheelSite(wheelId(axle, x), new Vec3(x * 1.53125, -0.93947, AXLE_Z[axle])));
         }
      }

      return QmpVehicleBuilder.build(
         "builtin/btr80up-template",
         new QmpVehicleBuilder.Layout(
            Btr80Spec.Solids.ALL,
            Btr80Spec::category,
            Map.of("chassis", 2200.0, "roof", 1000.0, "front", 1200.0, "rear", 1800.0, "cabin", 2800.0, "interior", 220.0),
            machinery,
            PANELS,
            sites,
            0.703125,
            0.471802,
            160.0,
            50.0,
            50.0,
            13600.0,
            TARGET_CG,
            0.25,
            -0.05,
            -0.3,
            0.15,
            100000.0,
            95000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(450000.0, 3500.0, 12000.0),
            TireSpec.truck(),
            2
         )
      );
   }

   public static String wheelId(int axle, int side) {
      return (side > 0 ? "left" : "right") + switch (axle) {
         case 0 -> "-front";
         case 1 -> "-mid";
         case 2 -> "-mid2";
         default -> "-rear";
      };
   }

   public static int solidCount() {
      return Btr80Spec.Solids.ALL.size();
   }

   private static final class Solids {
      static final List<QmpSolids.Solid> ALL = QmpBtr80Geometry.solids();
   }

   private static final class Vehicle implements CubeVehicle {
      private final Vec3 min;
      private final Vec3 max;
      private final String name;
      private final String weapon;
      private final String weaponModel;
      private final Set<String> pitched;
      private final List<VehicleSeat> seats;
      private final double lessMm;
      private final Vec3 mount;

      Vehicle(String name, String weapon, String weaponModel, Set<String> pitched, List<VehicleSeat> seats, double lessMm, Vec3 mount) {
         this.name = name;
         this.weapon = weapon;
         this.weaponModel = weaponModel;
         this.pitched = pitched;
         this.seats = seats;
         this.lessMm = lessMm;
         this.mount = mount;
         double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
         double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

         for (QmpSolids.Solid s : Btr80Spec.Solids.ALL) {
            if (s.mesh().equals("body") && s.shape().volume() > 1.0E-4) {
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
         this.max = new Vec3(hi[0], Math.min(hi[1], Btr80Spec.TURRET_CENTER.y() + Btr80Spec.TURRET_HALF.y() + 0.05), hi[2]);
      }

      @Override
      public String displayName() {
         return this.name;
      }

      @Override
      public String model() {
         return "ivf:objmodels/btr80/btr80.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/btr80/btr80_green.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return this.seats;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return Btr80Spec.PANELS;
      }

      @Override
      public double curbMass() {
         return 13600.0;
      }

      @Override
      public Vec3 targetCg() {
         return Btr80Spec.TARGET_CG;
      }

      @Override
      public VehicleProfile profile() {
         return VehicleProfile.BTR80UP;
      }

      @Override
      public Vec3 enginePoint() {
         return Btr80Spec.ENGINE_CENTER;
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
         WheeledVehicleDefinition base = Btr80Spec.template();
         return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return QmpVehicleBuilder.panelParts(Btr80Spec.Solids.ALL, panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return QmpVehicleBuilder.hullShapes(Btr80Spec.Solids.ALL, Btr80Spec.PANELS);
      }

      @Override
      public double seatHalfWidth() {
         return 0.22;
      }

      @Override
      public String seatPanel(int seat) {
         if (seat == 0) {
            return "hatch1";
         } else if (seat == 1) {
            return "hatch2";
         } else if (seat == 2) {
            return null;
         } else {
            return Btr80Spec.SEATS.get(Math.max(0, Math.min(Btr80Spec.SEATS.size() - 1, seat))).x() > 0.0 ? "door_left" : "door_right";
         }
      }

      @Override
      public List<Integer> boardingSeats(Vec3 local) {
         if (local.y() > 0.75 && Math.abs(local.x()) < 0.95 && Math.abs(local.z()) < 0.95) {
            return List.of(2);
         } else {
            return local.y() > -0.75 ? IntStream.range(0, Btr80Spec.SEATS.size()).filter(i -> i != 2).boxed().toList() : List.of();
         }
      }

      @Override
      public int dismountSide(int seat) {
         return Btr80Spec.SEATS.get(Math.max(0, Math.min(Btr80Spec.SEATS.size() - 1, seat))).x() > 0.0 ? 1 : -1;
      }

      @Override
      public double dismountZ(int seat) {
         int i = Math.max(0, Math.min(Btr80Spec.SEATS.size() - 1, seat));
         return i < 4 && i != 3 ? Btr80Spec.SEATS.get(i).z() : -1.47;
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return Btr80Spec.STEERING;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         if (panel) {
            return local.y() > 0.55 ? 7.0 : 9.0;
         } else if (local.y() < -0.95) {
            return 7.0;
         } else if (local.y() > 0.6) {
            return 7.0;
         } else if (local.z() > 1.9) {
            return 15.0 - this.lessMm;
         } else if (local.z() < -5.4) {
            return 7.0;
         } else {
            return Math.abs(local.x()) > 1.1 ? 15.0 - this.lessMm : 9.0;
         }
      }

      @Override
      public boolean glass(Vec3 local) {
         double x = Math.abs(local.x());
         return x > 0.06 && x < 0.8 && local.y() > 0.1 && local.y() < 0.6 && local.z() > 1.8 && local.z() < 2.52;
      }

      @Override
      public double glassMm() {
         return 140.0;
      }

      @Override
      public double hullScale() {
         return 0.7;
      }

      @Override
      public int solidCount() {
         return Btr80Spec.Solids.ALL.size();
      }

      @Override
      public String wheelModel() {
         return "ivf:objmodels/btr80/btr80_wheel.obj";
      }

      @Override
      public String steeringMesh() {
         return "rul";
      }

      @Override
      public String weapon() {
         return this.weapon;
      }

      @Override
      public Vec3 weaponMount() {
         return this.mount;
      }

      @Override
      public int gunnerSeat() {
         return 2;
      }

      @Override
      public String weaponModel() {
         return this.weaponModel;
      }

      @Override
      public boolean weaponPitched(String mesh) {
         return this.pitched.contains(mesh);
      }

      @Override
      public boolean enclosedSeat(int seat) {
         return true;
      }

      @Override
      public Vec3 eyeShift(int seat) {
         return seat == 0 ? Btr80Spec.DRIVER_EYE_SHIFT : Vec3.ZERO;
      }
   }
}
