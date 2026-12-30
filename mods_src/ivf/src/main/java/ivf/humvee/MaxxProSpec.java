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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

public final class MaxxProSpec {
   public static final double BASE_MASS = 17168.0;
   public static final double WHEEL_SCALE = 1.0;
   public static final double RADIUS = 0.703125;
   public static final double WIDTH = 0.471802;
   public static final double WHEEL_MASS = 260.0;
   public static final double HUB_X = 1.19631;
   public static final double HUB_Y = 0.31579;
   public static final double FRONT_Z = 2.74816;
   public static final double REAR_Z = -1.60241;
   public static final double WHEELBASE = 4.350569999999999;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(-1.60241, 4.350569999999999);
   public static final SteeringLock LOCK = SteeringLock.of("maxxpro", 3.89, 9.5, true, 4.350569999999999, 2.39262, 0.471802);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(1.19631, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.7;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.5;
   public static final double REST_TRAVEL = -0.05;
   public static final double MIN_TRAVEL = -0.3;
   public static final double MAX_TRAVEL = 0.15;
   public static final double ROOT_GROUND = 0.437335;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 306600.0;
   public static final double REAR_SPRING = 282000.0;
   public static final double FRONT_ANTI_ROLL = 135000.0;
   public static final double REAR_ANTI_ROLL = 116500.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 1.45;
   public static final double FRONT_AXLE_SHARE = 0.5;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 1.012665, 0.5728749999999998);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 50.0;
   public static final double KNUCKLE_MASS = 50.0;
   public static final String WHEEL_MODEL = "ivf:objmodels/maxxpro/maxxpro_wheel.obj";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 1.5, 3.0);
   public static final Vec3 ENGINE_HALF = new Vec3(0.55, 0.5, 0.78);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, 1.25, 1.7);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.28, 0.25, 0.55);
   public static final Vec3 TRANSFER_CENTER = new Vec3(0.0, 0.95, 0.6);
   public static final Vec3 TRANSFER_HALF = new Vec3(0.3, 0.2, 0.35);
   public static final Vec3 FUEL_CENTER = new Vec3(0.85, 0.9, -0.9);
   public static final Vec3 FUEL_HALF = new Vec3(0.4, 0.25, 0.9);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 1.6, 4.0);
   public static final Vec3 COOLING_HALF = new Vec3(0.7, 0.45, 0.1);
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("hatch1", new Vec3(1.08816, 1.81516, 1.78406), Vec3.Y, Math.toRadians(-94.0), 140.0),
      new HumveeSpec.Panel("hatch2", new Vec3(-1.22643, 1.65212, 1.78783), Vec3.Y, Math.toRadians(94.0), 140.0),
      new HumveeSpec.Panel("bagaz_2", new Vec3(-0.05663, 1.14031, -2.58779), Vec3.X, Math.toRadians(-140.0), 35.0)
   );
   public static final List<VehicleSeat> SEAT_SPECS = List.of(
      VehicleSeat.sitting(new Vec3(0.60289, 1.68633, 0.93322), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.60289, 1.58633, 0.93322), Double.NaN),
      VehicleSeat.bench(new Vec3(0.7783, 1.65916, -0.74383), VehicleSeat.facingAcross(0.7783), 0.87),
      VehicleSeat.bench(new Vec3(0.7783, 1.65916, -1.62002), VehicleSeat.facingAcross(0.7783), 0.87),
      VehicleSeat.bench(new Vec3(-0.7783, 1.65916, -0.74383), VehicleSeat.facingAcross(-0.7783), 0.87),
      VehicleSeat.bench(new Vec3(-0.7783, 1.65916, -1.62002), VehicleSeat.facingAcross(-0.7783), 0.87),
      VehicleSeat.standing(new Vec3(-0.01597, 2.21586, -0.09762), Double.NaN, 0.56)
   );
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final int GUNNER_SEAT = 6;
   public static final Vec3 WEAPON_MOUNT = new Vec3(0.0, 3.19653, 0.0);
   public static final Vec3 STEERING_PIVOT = QmpMaxxProGeometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = QmpMaxxProGeometry.STEERING_AXIS;
   public static final HumveeSteeringVisual.Spec STEERING = new HumveeSteeringVisual.Spec(
      STEERING_PIVOT, STEERING_AXIS, 4.350569999999999, MAX_CENTER_STEERING, 3.5
   );
   public static final LedgeAssist.Spec LEDGE = new LedgeAssist.Spec(0.3515625, 1.1, 2.5);
   private static final double ARMOR_BODY_MM = 14.0;
   private static final double ARMOR_PANEL_MM = 14.0;
   private static final double ARMOR_FLOOR_MM = 20.0;
   private static final Map<Double, WheeledVehicleDefinition> TEMPLATES = new HashMap<>();
   public static final Vec3 DRIVER_EYE_SHIFT = new Vec3(0.0, -0.04, 0.0);

   private MaxxProSpec() {
   }

   private static String category(QmpSolids.Solid s) {
      if (!s.mesh().equals("body")) {
         return "interior";
      } else {
         Vec3 c = s.shape().center();
         return c.y() < 1.1 ? "chassis" : (c.y() > 2.8 ? "roof" : (c.z() > 2.0 ? "front" : (c.z() < -1.4 ? "rear" : "cabin")));
      }
   }

   private static synchronized WheeledVehicleDefinition template(double curbMass, Vec3 targetCg) {
      return TEMPLATES.computeIfAbsent(curbMass, m -> build(curbMass, targetCg));
   }

   private static WheeledVehicleDefinition build(double curbMass, Vec3 targetCg) {
      List<RigidPart> machinery = List.of(
         QmpVehicleBuilder.box("engine", 800.0, ENGINE_CENTER, ENGINE_HALF),
         QmpVehicleBuilder.box("transmission", 330.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         QmpVehicleBuilder.box("transfer-case", 220.0, TRANSFER_CENTER, TRANSFER_HALF),
         QmpVehicleBuilder.box("fuel-fluids", 520.0, FUEL_CENTER, FUEL_HALF),
         QmpVehicleBuilder.box("cooling-battery", 220.0, COOLING_CENTER, COOLING_HALF)
      );
      ArrayList<QmpVehicleBuilder.WheelSite> sites = new ArrayList<>();

      for (int axle = 0; axle < 2; axle++) {
         for (int x : new int[]{1, -1}) {
            sites.add(new QmpVehicleBuilder.WheelSite(wheelId(axle, x), new Vec3(x * 1.19631, 0.31579, axle == 0 ? 2.74816 : -1.60241)));
         }
      }

      return QmpVehicleBuilder.build(
         "builtin/maxxpro-" + (int)curbMass + "-template",
         new QmpVehicleBuilder.Layout(
            MaxxProSpec.Solids.ALL,
            MaxxProSpec::category,
            Map.of("chassis", 3500.0, "roof", 750.0, "front", 1050.0, "rear", 1350.0, "cabin", 3400.0, "interior", 180.0),
            machinery,
            PANELS,
            sites,
            0.703125,
            0.471802,
            260.0,
            50.0,
            50.0,
            curbMass,
            targetCg,
            0.5,
            -0.05,
            -0.3,
            0.15,
            306600.0,
            282000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(450000.0, 3500.0, 14700.0),
            TireSpec.truck()
         )
      );
   }

   public static String wheelId(int axle, int side) {
      return (side > 0 ? "left" : "right") + (axle == 0 ? "-front" : "-rear");
   }

   public static int solidCount() {
      return MaxxProSpec.Solids.ALL.size();
   }

   public static CubeVehicle vehicle(String displayName, String weapon, double equipmentMass) {
      return new MaxxProSpec.Vehicle(displayName, weapon, equipmentMass);
   }

   private static final class Solids {
      static final List<QmpSolids.Solid> ALL = QmpMaxxProGeometry.solids();
   }

   private static final class Vehicle implements CubeVehicle {
      private final String name;
      private final String weapon;
      private final double curbMass;
      private final Vec3 cg;
      private final Vec3 min;
      private final Vec3 max;
      private static final double REAR_WALL_Z = -2.5;

      Vehicle(String name, String weapon, double equipmentMass) {
         this.name = name;
         this.weapon = weapon;
         this.curbMass = 17168.0 + equipmentMass;
         this.cg = MaxxProSpec.TARGET_CG.multiply(17168.0).add(MaxxProSpec.WEAPON_MOUNT.multiply(equipmentMass)).multiply(1.0 / this.curbMass);
         double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
         double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

         for (QmpSolids.Solid s : MaxxProSpec.Solids.ALL) {
            if (s.mesh().equals("body") && s.shape().volume() > 0.001) {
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
         this.max = new Vec3(hi[0], Math.min(hi[1], 3.3), hi[2]);
      }

      @Override
      public String displayName() {
         return this.name;
      }

      @Override
      public String model() {
         return "ivf:objmodels/maxxpro/maxxpro.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/maxxpro/maxxpro_green.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return MaxxProSpec.SEAT_SPECS;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return MaxxProSpec.PANELS;
      }

      @Override
      public double curbMass() {
         return this.curbMass;
      }

      @Override
      public Vec3 targetCg() {
         return this.cg;
      }

      @Override
      public VehicleProfile profile() {
         return VehicleProfile.MAXXPRO;
      }

      @Override
      public Vec3 enginePoint() {
         return MaxxProSpec.ENGINE_CENTER;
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
         WheeledVehicleDefinition base = MaxxProSpec.template(this.curbMass, this.cg);
         return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return QmpVehicleBuilder.panelParts(MaxxProSpec.Solids.ALL, panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return QmpVehicleBuilder.hullShapes(MaxxProSpec.Solids.ALL, MaxxProSpec.PANELS);
      }

      @Override
      public double seatHalfWidth() {
         return 0.22;
      }

      @Override
      public List<Integer> boardingSeats(Vec3 local) {
         if (local.y() > 2.7 && Math.abs(local.x()) < 1.1 && local.z() > -1.0 && local.z() < 1.0) {
            return List.of(6);
         } else {
            return local.z() < -2.5 && local.x() > -0.75 && local.x() < 0.65 && local.y() > 1.0 && local.y() < 3.0
               ? IntStream.range(2, 6).boxed().toList()
               : List.of();
         }
      }

      @Override
      public String seatPanel(int seat) {
         if (seat == 6) {
            return null;
         } else {
            return seat < 2 ? (MaxxProSpec.SEATS.get(seat).x() > 0.0 ? "hatch1" : "hatch2") : "bagaz_2";
         }
      }

      @Override
      public int dismountSide(int seat) {
         return MaxxProSpec.SEATS.get(Math.max(0, Math.min(MaxxProSpec.SEATS.size() - 1, seat))).x() > 0.0 ? 1 : -1;
      }

      @Override
      public double dismountZ(int seat) {
         int i = Math.max(0, Math.min(MaxxProSpec.SEATS.size() - 1, seat));
         return i >= 2 && i != 6 ? MaxxProSpec.SEATS.get(i).z() : MaxxProSpec.SEATS.get(i).z() + 0.3;
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return MaxxProSpec.STEERING;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         return panel ? 14.0 : (local.y() < 0.8 ? 20.0 : 14.0);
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
      public boolean glass(Vec3 local) {
         boolean side = Math.abs(local.x()) > 1.2 && local.y() > 1.9 && local.y() < 2.6 && local.z() > -2.4 && local.z() < 1.8;
         boolean windscreen = local.z() > 1.6 && local.z() < 2.2 && local.y() > 2.0 && local.y() < 2.7 && Math.abs(local.x()) < 1.2;
         return side || windscreen;
      }

      @Override
      public Vec3 eyeShift(int seat) {
         return seat == 0 ? MaxxProSpec.DRIVER_EYE_SHIFT : Vec3.ZERO;
      }

      @Override
      public int solidCount() {
         return MaxxProSpec.Solids.ALL.size();
      }

      @Override
      public String wheelModel() {
         return "ivf:objmodels/maxxpro/maxxpro_wheel.obj";
      }

      @Override
      public double wheelScale() {
         return 1.0;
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
         return MaxxProSpec.WEAPON_MOUNT;
      }

      @Override
      public int gunnerSeat() {
         return this.weapon.equals("none") ? -1 : 6;
      }

      @Override
      public int innerSeat() {
         return 6;
      }
   }
}
