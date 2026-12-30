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
import java.util.List;
import java.util.Map;

public final class SprutbSpec {
   public static final double CURB_MASS = 6500.0;
   public static final double RADIUS = 0.557;
   public static final double WIDTH = 0.35;
   public static final double CASTOR_RADIUS = 0.37;
   public static final double CASTOR_WIDTH = 0.23;
   public static final double WHEEL_MASS = 120.0;
   public static final double HUB_X = 1.2075;
   public static final double HUB_Y = -0.04;
   public static final double REAR_Z = 0.724;
   public static final Vec3 CASTOR_HUB = new Vec3(0.06, -0.23, 3.76);
   public static final double WHEELBASE = CASTOR_HUB.z() - 0.724;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(0.724, WHEELBASE);
   public static final SteeringLock LOCK = SteeringLock.of("sprutb", 3.0, 6.0, false, WHEELBASE, 0.2, 0.23);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(CASTOR_HUB.x(), MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.6;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.0;
   public static final double REST_TRAVEL = -0.03;
   public static final double MIN_TRAVEL = -0.12;
   public static final double MAX_TRAVEL = 0.08;
   public static final double ROOT_GROUND = 0.6270000000000001;
   public static final double SUSPENSION_DAMPING_RATIO = 0.9;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.6;
   public static final double FRONT_SPRING = 250000.0;
   public static final double REAR_SPRING = 400000.0;
   public static final double REAR_ANTI_ROLL = 60000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 1.2;
   public static final double FRONT_AXLE_SHARE = 0.2;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.5729999999999998, 0.724 + 0.2 * WHEELBASE);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 25.0;
   public static final double KNUCKLE_MASS = 25.0;
   public static final Vec3 WEAPON_MOUNT = new Vec3(-0.09733, 0.31001, 0.30161);
   public static final double GUN_MASS = 2000.0;
   public static final Vec3 GUN_CENTER = WEAPON_MOUNT.add(new Vec3(0.44, 0.7, 0.6));
   public static final Vec3 GUN_HALF = new Vec3(0.35, 0.3, 1.2);
   private static final Vec3 QUARTER = new Vec3(GUN_HALF.x() / 2.0, GUN_HALF.y(), GUN_HALF.z() / 2.0);
   public static final Vec3 ENGINE_CENTER = new Vec3(-0.711, 0.71455, 1.46841);
   public static final Vec3 ENGINE_HALF = new Vec3(0.3, 0.25, 0.3);
   public static final Vec3 FUEL_CENTER = new Vec3(0.7, 0.6, 1.4);
   public static final Vec3 FUEL_HALF = new Vec3(0.2, 0.15, 0.25);
   public static final int DRIVER_SEAT = 0;
   public static final int GUNNER_SEAT = 1;
   public static final Vec3 GUNNER_ON_GUN = new Vec3(0.78503, -0.18119, -1.97035);
   public static final List<VehicleSeat> SEAT_SPECS = List.of(
      VehicleSeat.sitting(new Vec3(0.63179, 0.5783, 0.98919), Double.NaN), VehicleSeat.sitting(WEAPON_MOUNT.add(GUNNER_ON_GUN), Double.NaN)
   );
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final List<HumveeSpec.Panel> PANELS = List.of();
   public static final Vec3 STEERING_PIVOT = QmpSprutbGeometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = QmpSprutbGeometry.STEERING_AXIS;
   public static final HumveeSteeringVisual.Spec STEERING = new HumveeSteeringVisual.Spec(STEERING_PIVOT, STEERING_AXIS, WHEELBASE, MAX_CENTER_STEERING, 3.0);
   public static final LedgeAssist.Spec LEDGE = new LedgeAssist.Spec(0.185, 1.1, 2.5);
   static final double SHIELD_MM = 10.0;
   static final double CARRIAGE_MM = 12.0;
   public static final String WHEEL_MODEL = "ivf:objmodels/sprutb/sprutb_wheel.obj";
   private static WheeledVehicleDefinition template;
   public static final CubeVehicle VEHICLE = new SprutbSpec.Vehicle();

   private SprutbSpec() {
   }

   private static String category(QmpSolids.Solid s) {
      String var1 = s.mesh();

      return switch (var1) {
         case "zalupa1", "zalupa2" -> "trails";
         case "base2" -> "upper";
         case "base", "herna", "zalupa", "1488" -> "carriage";
         default -> "interior";
      };
   }

   private static synchronized WheeledVehicleDefinition template() {
      if (template == null) {
         template = build();
      }

      return template;
   }

   private static WheeledVehicleDefinition build() {
      List<RigidPart> machinery = List.of(
         QmpVehicleBuilder.box("engine", 250.0, ENGINE_CENTER, ENGINE_HALF),
         QmpVehicleBuilder.box("fuel-fluids", 60.0, FUEL_CENTER, FUEL_HALF),
         QmpVehicleBuilder.box("turret-ring", 500.0, GUN_CENTER.add(new Vec3(GUN_HALF.x() / 2.0, 0.0, GUN_HALF.z() / 2.0)), QUARTER),
         QmpVehicleBuilder.box("turret-ring-2", 500.0, GUN_CENTER.add(new Vec3(-GUN_HALF.x() / 2.0, 0.0, GUN_HALF.z() / 2.0)), QUARTER),
         QmpVehicleBuilder.box("turret-ring-3", 500.0, GUN_CENTER.add(new Vec3(GUN_HALF.x() / 2.0, 0.0, -GUN_HALF.z() / 2.0)), QUARTER),
         QmpVehicleBuilder.box("turret-ring-4", 500.0, GUN_CENTER.add(new Vec3(-GUN_HALF.x() / 2.0, 0.0, -GUN_HALF.z() / 2.0)), QUARTER)
      );
      List<QmpVehicleBuilder.WheelSite> sites = List.of(
         new QmpVehicleBuilder.WheelSite("castor", CASTOR_HUB, 0.37, 0.23),
         new QmpVehicleBuilder.WheelSite("left-rear", new Vec3(1.2075, -0.04, 0.724)),
         new QmpVehicleBuilder.WheelSite("right-rear", new Vec3(-1.2075, -0.04, 0.724))
      );
      return QmpVehicleBuilder.build(
         "builtin/sprutb-template",
         new QmpVehicleBuilder.Layout(
            SprutbSpec.Solids.ALL,
            SprutbSpec::category,
            Map.of("carriage", 1000.0, "trails", 1650.0, "upper", 1130.0, "interior", 20.0),
            machinery,
            PANELS,
            sites,
            0.557,
            0.35,
            120.0,
            25.0,
            25.0,
            6500.0,
            TARGET_CG,
            0.2,
            -0.03,
            -0.12,
            0.08,
            250000.0,
            400000.0,
            0.9,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(60000.0, 600.0, 2000.0),
            TireSpec.truck()
         )
      );
   }

   public static int solidCount() {
      return SprutbSpec.Solids.ALL.size();
   }

   private static final class Solids {
      static final List<QmpSolids.Solid> ALL = QmpSprutbGeometry.solids();
   }

   private static final class Vehicle implements CubeVehicle {
      private final Vec3 min;
      private final Vec3 max;

      Vehicle() {
         double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
         double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

         for (QmpSolids.Solid s : SprutbSpec.Solids.ALL) {
            if (s.shape().volume() > 1.0E-5) {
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
         return "2A45M Sprut-B";
      }

      @Override
      public String model() {
         return "ivf:objmodels/sprutb/sprutb_base.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/sprutb/sprutb_green.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return SprutbSpec.SEAT_SPECS;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return SprutbSpec.PANELS;
      }

      @Override
      public double curbMass() {
         return 6500.0;
      }

      @Override
      public Vec3 targetCg() {
         return SprutbSpec.TARGET_CG;
      }

      @Override
      public VehicleProfile profile() {
         return VehicleProfile.SPRUTB;
      }

      @Override
      public Vec3 enginePoint() {
         return SprutbSpec.ENGINE_CENTER;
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
         WheeledVehicleDefinition base = SprutbSpec.template();
         return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return QmpVehicleBuilder.panelParts(SprutbSpec.Solids.ALL, panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return QmpVehicleBuilder.hullShapes(SprutbSpec.Solids.ALL, SprutbSpec.PANELS);
      }

      @Override
      public double seatHalfWidth() {
         return 0.22;
      }

      @Override
      public String seatPanel(int seat) {
         return null;
      }

      @Override
      public List<Integer> boardingSeats(Vec3 local) {
         return List.of(0, 1);
      }

      @Override
      public int dismountSide(int seat) {
         return 1;
      }

      @Override
      public double dismountZ(int seat) {
         return SprutbSpec.SEATS.get(Math.max(0, Math.min(SprutbSpec.SEATS.size() - 1, seat))).z();
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return SprutbSpec.STEERING;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         return local.y() > 0.45 && local.z() < 0.1 ? 10.0 : 12.0;
      }

      @Override
      public boolean glass(Vec3 local) {
         return false;
      }

      @Override
      public double hullScale() {
         return 1.0;
      }

      @Override
      public int solidCount() {
         return SprutbSpec.Solids.ALL.size();
      }

      @Override
      public String wheelModel() {
         return "ivf:objmodels/sprutb/sprutb_wheel.obj";
      }

      @Override
      public String wheelMesh(String wheelId) {
         return wheelId.equals("castor") ? "tire_small" : "tire";
      }

      @Override
      public String steeringMesh() {
         return "rul";
      }

      @Override
      public String weapon() {
         return "2a45m";
      }

      @Override
      public Vec3 weaponMount() {
         return SprutbSpec.WEAPON_MOUNT;
      }

      @Override
      public int gunnerSeat() {
         return 1;
      }

      @Override
      public String weaponModel() {
         return "sprutb_hotwiz";
      }

      @Override
      public boolean weaponPitched(String mesh) {
         return mesh.equals("gun") || mesh.equals("hatchgun") || mesh.equals("dldev") || mesh.equals("vint2");
      }

      @Override
      public boolean seatOnGun(int seat) {
         return true;
      }
   }
}
