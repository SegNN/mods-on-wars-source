package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.AckermannSteering;
import ivf.physics.vehicle.LedgeAssist;
import ivf.physics.vehicle.TireSpec;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class HimarsSpec {
   public static final double RADIUS = 0.7375;
   public static final double WIDTH = 0.49375;
   public static final double WHEEL_MASS = 220.0;
   public static final double REAL_RADIUS = 0.59;
   public static final double CURB_MASS = 15950.0;
   public static final double REST_TRAVEL = -0.05;
   public static final double MIN_TRAVEL = -0.3;
   public static final double MAX_TRAVEL = 0.15;
   public static final double HUB_X = 1.275;
   public static final double HUB_Y = 0.22026;
   public static final double ROOT_GROUND = 0.5672400000000001;
   public static final double FRONT_Z = 2.65;
   public static final double MID_Z = -1.6;
   public static final double REAR_Z = -3.35;
   public static final double EFFECTIVE_REAR_Z = -2.475;
   public static final double REAR_HALF_SPAN = 0.875;
   public static final double WHEELBASE = 5.125;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(-2.475, 5.125, 0.875);
   public static final SteeringLock LOCK = SteeringLock.of("himars", 4.1, 8.9, false, 5.125, 2.55, 0.49375);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(1.275, MAX_KNUCKLE_ANGLE));
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 260000.0;
   public static final double REAR_SPRING = 255000.0;
   public static final double FRONT_ANTI_ROLL = 140000.0;
   public static final double REAR_ANTI_ROLL = 60000.0;
   public static final LedgeAssist.Spec LEDGE = new LedgeAssist.Spec(0.36875, 1.1, 2.5);
   public static final Vec3 WEAPON_MOUNT = new Vec3(0.0, 1.15776, -2.375);
   public static final Vec3 LIFT_PIVOT = new Vec3(0.0, 0.575, -1.5);
   public static final double LAUNCHER_MASS = 5900.0;
   public static final Vec3 LAUNCHER_CENTER = new Vec3(0.0, 2.0, -1.75);
   public static final Vec3 LAUNCHER_HALF = new Vec3(1.15, 0.62, 2.35);
   private static final Vec3 QUARTER = new Vec3(LAUNCHER_HALF.x() / 2.0, LAUNCHER_HALF.y(), LAUNCHER_HALF.z() / 2.0);
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.78276, 0.39).multiply(10050.0).add(LAUNCHER_CENTER.multiply(5900.0)).multiply(6.269592476489028E-5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = TARGET_CG.y() + 0.5672400000000001;
   public static final double FRONT_AXLE_SHARE = (TARGET_CG.z() - -2.475) / 5.125;
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 0.75, 2.95);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 0.68, 3.88);
   public static final double DECK = 1.1;
   public static final double DECK_FRONT_Z = 2.05;
   public static final List<VehicleSeat> SEAT_SPECS = List.of(
      VehicleSeat.sitting(new Vec3(0.65, 1.789, 2.85), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.65, 1.789, 2.85), Double.NaN),
      VehicleSeat.sitting(new Vec3(0.0, 1.789, 2.85), Double.NaN)
   );
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final int COMMANDER_SEAT = 1;
   public static final int OPERATOR_SEAT = 2;
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", new Vec3(1.3375, 1.995255, 3.85), new Vec3(0.0, -1.0, 0.0), Math.toRadians(88.0), 110.0),
      new HumveeSpec.Panel("door_right", new Vec3(-1.3375, 1.995255, 3.85), Vec3.Y, Math.toRadians(88.0), 110.0)
   );
   public static final HumveeSteeringVisual.Spec STEERING = new HumveeSteeringVisual.Spec(
      HimarsGeometry.STEERING_PIVOT, HimarsGeometry.STEERING_AXIS, 5.125, MAX_CENTER_STEERING, 3.5
   );
   static final double CAB_MM = 9.0;
   static final double DOOR_MM = 9.0;
   static final double SHEET_MM = 3.0;
   static final double FRAME_MM = 7.0;
   static final double GLASS_MM = 60.0;
   private static WheeledVehicleDefinition template;
   public static final CubeVehicle VEHICLE = new HimarsSpec.Vehicle();

   private HimarsSpec() {
   }

   private static String category(QmpSolids.Solid s) {
      if (!s.mesh().equals("body") && !s.mesh().equals("hatch1")) {
         return "interior";
      } else {
         Vec3 c = s.shape().center();
         return c.y() >= 0.85 ? (c.z() > 1.9 ? "cabin" : "deck") : (c.z() > 3.9 ? "front" : (c.z() > 0.3 ? "chassis" : "rear"));
      }
   }

   private static synchronized WheeledVehicleDefinition template() {
      if (template == null) {
         template = build();
      }

      return template;
   }

   private static WheeledVehicleDefinition build() {
      ArrayList<RigidPart> machinery = new ArrayList<>(
         List.of(
            QmpVehicleBuilder.box("engine", 780.0, ENGINE_CENTER, new Vec3(0.42, 0.38, 0.6)),
            QmpVehicleBuilder.box("transmission", 350.0, new Vec3(0.0, 0.5, 1.4), new Vec3(0.3, 0.25, 0.45)),
            QmpVehicleBuilder.box("fuel-fluids", 180.0, new Vec3(-1.1, 0.51, 1.14), new Vec3(0.28, 0.28, 0.5)),
            QmpVehicleBuilder.box("cooling-battery", 200.0, new Vec3(1.08, 0.51, 0.99), new Vec3(0.28, 0.25, 0.45))
         )
      );
      int n = 0;

      for (int x : new int[]{1, -1}) {
         for (int z : new int[]{1, -1}) {
            machinery.add(
               QmpVehicleBuilder.box(
                  n++ == 0 ? "turret-ring" : "turret-ring-" + n,
                  1475.0,
                  LAUNCHER_CENTER.add(new Vec3(x * LAUNCHER_HALF.x() / 2.0, 0.0, z * LAUNCHER_HALF.z() / 2.0)),
                  QUARTER
               )
            );
         }
      }

      ArrayList<QmpVehicleBuilder.WheelSite> sites = new ArrayList<>();
      double[] axles = new double[]{2.65, -1.6, -3.35};

      for (int axle = 0; axle < 3; axle++) {
         for (int x : new int[]{1, -1}) {
            sites.add(new QmpVehicleBuilder.WheelSite(Ural4320Spec.wheelId(axle, x), new Vec3(x * 1.275, 0.22026, axles[axle])));
         }
      }

      return QmpVehicleBuilder.build(
         "builtin/himars-template",
         new QmpVehicleBuilder.Layout(
            HimarsSpec.Solids.ALL,
            HimarsSpec::category,
            Map.of("chassis", 1300.0, "rear", 2400.0, "front", 400.0, "cabin", 1700.0, "deck", 880.0, "interior", 160.0),
            machinery,
            PANELS,
            sites,
            0.7375,
            0.49375,
            220.0,
            40.0,
            40.0,
            15950.0,
            TARGET_CG,
            FRONT_AXLE_SHARE,
            -0.05,
            -0.3,
            0.15,
            260000.0,
            255000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(300000.0, 2500.0, 8000.0),
            TireSpec.truck()
         )
      );
   }

   public static int solidCount() {
      return HimarsSpec.Solids.ALL.size();
   }

   static boolean onLauncher(Vec3 local) {
      Vec3 d = local.subtract(LAUNCHER_CENTER);
      return Math.abs(d.x()) <= LAUNCHER_HALF.x() + 0.1 && Math.abs(d.y()) <= LAUNCHER_HALF.y() + 0.1 && Math.abs(d.z()) <= LAUNCHER_HALF.z() + 0.1;
   }

   private static final class Solids {
      static final List<QmpSolids.Solid> ALL = HimarsGeometry.solids();
   }

   private static final class Vehicle implements CubeVehicle {
      private final Vec3 min;
      private final Vec3 max;

      Vehicle() {
         double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
         double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

         for (QmpSolids.Solid s : HimarsSpec.Solids.ALL) {
            if (s.shape().volume() > 1.0E-4 && s.mesh().equals("body")) {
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
         return "M142 HIMARS";
      }

      @Override
      public String model() {
         return "ivf:objmodels/himars/himars.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/himars/himars_green.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return HimarsSpec.SEAT_SPECS;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return HimarsSpec.PANELS;
      }

      @Override
      public double curbMass() {
         return 15950.0;
      }

      @Override
      public Vec3 targetCg() {
         return HimarsSpec.TARGET_CG;
      }

      @Override
      public VehicleProfile profile() {
         return VehicleProfile.HIMARS;
      }

      @Override
      public Vec3 enginePoint() {
         return HimarsSpec.ENGINE_CENTER;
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
         WheeledVehicleDefinition base = HimarsSpec.template();
         return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return QmpVehicleBuilder.panelParts(HimarsSpec.Solids.ALL, panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return QmpVehicleBuilder.hullShapes(HimarsSpec.Solids.ALL, HimarsSpec.PANELS);
      }

      @Override
      public double seatHalfWidth() {
         return 0.22;
      }

      @Override
      public String seatPanel(int seat) {
         return seat == 0 ? "door_left" : "door_right";
      }

      @Override
      public List<Integer> boardingSeats(Vec3 local) {
         return !(local.z() > 2.05) && !(local.y() < 0.6500000000000001) ? List.of(2) : List.of();
      }

      @Override
      public int dismountSide(int seat) {
         return seat == 0 ? 1 : -1;
      }

      @Override
      public double dismountZ(int seat) {
         return HimarsSpec.SEATS.get(Math.max(0, Math.min(HimarsSpec.SEATS.size() - 1, seat))).z() - 0.15;
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return HimarsSpec.STEERING;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         if (panel) {
            return 9.0;
         } else if (HimarsSpec.onLauncher(local)) {
            return 3.0;
         } else if (local.y() < 0.85) {
            return 7.0;
         } else {
            return local.z() < 2.05 ? 3.0 : 9.0;
         }
      }

      @Override
      public boolean glass(Vec3 local) {
         double x = Math.abs(local.x());
         double y = local.y();
         double z = local.z();
         return y > 2.41 && y < 2.84 && (z > 3.62 && z < 4.0 && x > 0.17 && x < 0.93 || x > 1.08 && x < 1.36 && z > 3.19 && z < 3.67);
      }

      @Override
      public double glassMm() {
         return 60.0;
      }

      @Override
      public double hullScale() {
         return 0.9;
      }

      @Override
      public int solidCount() {
         return HimarsSpec.Solids.ALL.size();
      }

      @Override
      public String wheelModel() {
         return "ivf:objmodels/himars/himars_wheel.obj";
      }

      @Override
      public String steeringMesh() {
         return "rul";
      }

      @Override
      public String weapon() {
         return "turntable";
      }

      @Override
      public Vec3 weaponMount() {
         return HimarsSpec.WEAPON_MOUNT;
      }

      @Override
      public int gunnerSeat() {
         return 1;
      }

      @Override
      public int secondGunnerSeat() {
         return 2;
      }

      @Override
      public boolean seatedGunner() {
         return true;
      }

      @Override
      public String weaponModel() {
         return "himars_m269";
      }

      @Override
      public int innerSeat() {
         return -1;
      }

      @Override
      public boolean weaponPitched(String mesh) {
         return !mesh.equals("turret");
      }
   }
}
