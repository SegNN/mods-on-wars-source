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

public final class Brdm2Spec {
   public static final double CURB_MASS = 7000.0;
   public static final double SHIFT_X = 0.077385;
   public static final double RADIUS = 0.664;
   public static final double WIDTH = 0.468;
   public static final double WHEEL_MASS = 120.0;
   public static final double REAL_RADIUS = 0.51;
   public static final double HUB_X = 1.113275;
   public static final double HUB_Y = -0.14425;
   public static final double FRONT_Z = 1.72443;
   public static final double REAR_Z = -2.02041;
   public static final double WHEELBASE = 3.74484;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(-2.02041, 3.74484);
   public static final SteeringLock LOCK = SteeringLock.of("brdm2", 3.1, 9.0, false, 3.74484, 2.22655, 0.468);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(1.113275, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.4;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.5;
   public static final double REST_TRAVEL = -0.05;
   public static final double MIN_TRAVEL = -0.28;
   public static final double MAX_TRAVEL = 0.14;
   public static final double ROOT_GROUND = 0.8582500000000001;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 105000.0;
   public static final double REAR_SPRING = 120000.0;
   public static final double FRONT_ANTI_ROLL = 40000.0;
   public static final double REAR_ANTI_ROLL = 35000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 1.35;
   public static final double FRONT_AXLE_SHARE = 0.45;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.49175, -0.335232);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 25.0;
   public static final double KNUCKLE_MASS = 25.0;
   public static final String WHEEL_MODEL = "ivf:objmodels/brdm2/brdm2_wheel.obj";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.077385, 0.65, -2.45);
   public static final Vec3 ENGINE_HALF = new Vec3(0.42, 0.35, 0.55);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.077385, 0.5, -1.6);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.25, 0.2, 0.32);
   public static final Vec3 TRANSFER_CENTER = new Vec3(0.077385, 0.3, -0.4);
   public static final Vec3 TRANSFER_HALF = new Vec3(0.2, 0.12, 0.25);
   public static final Vec3 FUEL_CENTER = new Vec3(0.077385, 0.4, -1.55);
   public static final Vec3 FUEL_HALF = new Vec3(0.8, 0.14, 0.22);
   public static final Vec3 COOLING_CENTER = new Vec3(0.077385, 0.95, -3.1);
   public static final Vec3 COOLING_HALF = new Vec3(0.55, 0.3, 0.1);
   public static final Vec3 WEAPON_MOUNT = new Vec3(0.077385, 1.6, 0.0);
   public static final Vec3 TURRET_CENTER = new Vec3(0.077385, 1.94, 0.0);
   public static final Vec3 TURRET_HALF = new Vec3(0.62, 0.27, 0.62);
   public static final double TURRET_MASS = 650.0;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("hatch1", new Vec3(0.05393, 1.65509, 1.49341), Vec3.Z, Math.toRadians(70.0), 25.0),
      new HumveeSpec.Panel("hatch2", new Vec3(-0.04759, 1.65509, 1.49341), new Vec3(0.0, 0.0, -1.0), Math.toRadians(74.0), 25.0)
   );
   public static final List<VehicleSeat> SEAT_SPECS = List.of(
      VehicleSeat.sitting(new Vec3(0.400775, 0.45574, 1.61109), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.349885, 0.45574, 1.61109), Double.NaN),
      VehicleSeat.sitting(new Vec3(0.296885, 0.7475300000000001, -0.1), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.380155, 0.45574, -1.01069), Double.NaN)
   );
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final int GUNNER_SEAT = 2;
   public static final Vec3 STEERING_PIVOT = QmpBrdm2Geometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = QmpBrdm2Geometry.STEERING_AXIS;
   public static final HumveeSteeringVisual.Spec STEERING = new HumveeSteeringVisual.Spec(STEERING_PIVOT, STEERING_AXIS, 3.74484, MAX_CENTER_STEERING, 3.5);
   public static final LedgeAssist.Spec LEDGE = new LedgeAssist.Spec(0.332, 1.1, 2.5);
   static final double NOSE_MM = 14.0;
   static final double UPPER_FRONT_MM = 5.0;
   static final double SIDE_MM = 7.0;
   static final double FLOOR_MM = 3.0;
   private static WheeledVehicleDefinition template;
   public static final Vec3 DRIVER_EYE_SHIFT = new Vec3(0.0, 0.05, 0.06);
   public static final CubeVehicle VEHICLE = new Brdm2Spec.Vehicle();

   private Brdm2Spec() {
   }

   private static String category(QmpSolids.Solid s) {
      if (!s.mesh().equals("body")) {
         return "interior";
      } else {
         Vec3 c = s.shape().center();
         return c.y() < 0.25 ? "chassis" : (c.y() > 1.55 ? "roof" : (c.z() > 2.0 ? "front" : (c.z() < -1.9 ? "rear" : "cabin")));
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
         QmpVehicleBuilder.box("engine", 380.0, ENGINE_CENTER, ENGINE_HALF),
         QmpVehicleBuilder.box("transmission", 120.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         QmpVehicleBuilder.box("transfer-case", 90.0, TRANSFER_CENTER, TRANSFER_HALF),
         QmpVehicleBuilder.box("fuel-fluids", 230.0, FUEL_CENTER, FUEL_HALF),
         QmpVehicleBuilder.box("cooling-battery", 70.0, COOLING_CENTER, COOLING_HALF),
         QmpVehicleBuilder.box("turret-ring", 650.0, TURRET_CENTER, TURRET_HALF)
      );
      ArrayList<QmpVehicleBuilder.WheelSite> sites = new ArrayList<>();

      for (int axle = 0; axle < 2; axle++) {
         for (int x : new int[]{1, -1}) {
            sites.add(new QmpVehicleBuilder.WheelSite(wheelId(axle, x), new Vec3(x * 1.113275, -0.14425, axle == 0 ? 1.72443 : -2.02041)));
         }
      }

      return QmpVehicleBuilder.build(
         "builtin/brdm2-template",
         new QmpVehicleBuilder.Layout(
            Brdm2Spec.Solids.ALL,
            Brdm2Spec::category,
            Map.of("chassis", 1100.0, "roof", 650.0, "front", 900.0, "rear", 1200.0, "cabin", 1300.0, "interior", 120.0),
            machinery,
            PANELS,
            sites,
            0.664,
            0.468,
            120.0,
            25.0,
            25.0,
            7000.0,
            TARGET_CG,
            0.45,
            -0.05,
            -0.28,
            0.14,
            105000.0,
            120000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(220000.0, 1800.0, 4000.0),
            TireSpec.truck()
         )
      );
   }

   public static String wheelId(int axle, int side) {
      return (side > 0 ? "left" : "right") + (axle == 0 ? "-front" : "-rear");
   }

   public static int solidCount() {
      return Brdm2Spec.Solids.ALL.size();
   }

   private static final class Solids {
      static final List<QmpSolids.Solid> ALL = QmpBrdm2Geometry.solids();
   }

   private static final class Vehicle implements CubeVehicle {
      private final Vec3 min;
      private final Vec3 max;

      Vehicle() {
         double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
         double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

         for (QmpSolids.Solid s : Brdm2Spec.Solids.ALL) {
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
         this.max = new Vec3(hi[0], Math.max(hi[1], Brdm2Spec.TURRET_CENTER.y() + Brdm2Spec.TURRET_HALF.y()), hi[2]);
      }

      @Override
      public String displayName() {
         return "BRDM-2";
      }

      @Override
      public String model() {
         return "ivf:objmodels/brdm2/brdm2.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/brdm2/brdm2_green.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return Brdm2Spec.SEAT_SPECS;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return Brdm2Spec.PANELS;
      }

      @Override
      public double curbMass() {
         return 7000.0;
      }

      @Override
      public Vec3 targetCg() {
         return Brdm2Spec.TARGET_CG;
      }

      @Override
      public VehicleProfile profile() {
         return VehicleProfile.BRDM2;
      }

      @Override
      public Vec3 enginePoint() {
         return Brdm2Spec.ENGINE_CENTER;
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
         WheeledVehicleDefinition base = Brdm2Spec.template();
         return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return QmpVehicleBuilder.panelParts(Brdm2Spec.Solids.ALL, panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return QmpVehicleBuilder.hullShapes(Brdm2Spec.Solids.ALL, Brdm2Spec.PANELS);
      }

      @Override
      public double seatHalfWidth() {
         return 0.22;
      }

      @Override
      public String seatPanel(int seat) {
         return seat == 0 ? "hatch1" : (seat == 2 ? null : "hatch2");
      }

      @Override
      public List<Integer> boardingSeats(Vec3 local) {
         if (local.y() > 1.62 && Math.abs(local.x() - Brdm2Spec.WEAPON_MOUNT.x()) < 0.95 && Math.abs(local.z()) < 0.95) {
            return List.of(2);
         } else {
            return local.y() > 0.35 ? List.of(0, 1, 3) : List.of();
         }
      }

      @Override
      public int dismountSide(int seat) {
         return Brdm2Spec.SEATS.get(Math.max(0, Math.min(Brdm2Spec.SEATS.size() - 1, seat))).x() > 0.0 ? 1 : -1;
      }

      @Override
      public double dismountZ(int seat) {
         int i = Math.max(0, Math.min(Brdm2Spec.SEATS.size() - 1, seat));
         return Brdm2Spec.SEATS.get(i).z();
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return Brdm2Spec.STEERING;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         if (panel) {
            return 7.0;
         } else if (local.y() < 0.22) {
            return 3.0;
         } else if (local.z() > 2.0) {
            return local.y() < 1.0 ? 14.0 : 5.0;
         } else {
            return 7.0;
         }
      }

      @Override
      public boolean glass(Vec3 local) {
         double x = Math.abs(local.x() - 0.009);
         return x > 0.05 && x < 0.69 && local.y() > 1.0 && local.y() < 1.53 && local.z() > 1.93 && local.z() < 2.62;
      }

      @Override
      public double glassMm() {
         return 140.0;
      }

      @Override
      public double hullScale() {
         return 0.85;
      }

      @Override
      public Vec3 eyeShift(int seat) {
         return seat == 0 ? Brdm2Spec.DRIVER_EYE_SHIFT : Vec3.ZERO;
      }

      @Override
      public int solidCount() {
         return Brdm2Spec.Solids.ALL.size();
      }

      @Override
      public String wheelModel() {
         return "ivf:objmodels/brdm2/brdm2_wheel.obj";
      }

      @Override
      public String steeringMesh() {
         return "rul";
      }

      @Override
      public String weapon() {
         return "kpvt";
      }

      @Override
      public Vec3 weaponMount() {
         return Brdm2Spec.WEAPON_MOUNT;
      }

      @Override
      public int gunnerSeat() {
         return 2;
      }

      @Override
      public String weaponModel() {
         return "brdm_turret";
      }

      @Override
      public boolean weaponPitched(String mesh) {
         return mesh.equals("hueta") || mesh.equals("gun1");
      }

      @Override
      public boolean enclosedSeat(int seat) {
         return true;
      }
   }
}
