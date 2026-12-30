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

public final class VartaSpec {
   public static final double BASE_MASS = 17500.0;
   public static final double RADIUS = 0.703125;
   public static final double WIDTH = 0.471802;
   public static final double WHEEL_MASS = 260.0;
   public static final double HUB_X = 1.19631;
   public static final double HUB_Y = -0.07938;
   public static final double FRONT_Z = 2.47515;
   public static final double REAR_Z = -1.9644;
   public static final double WHEELBASE = 4.4395500000000006;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(-1.9644, 4.4395500000000006);
   public static final SteeringLock LOCK = SteeringLock.of("varta", 4.0, 10.0, true, 4.4395500000000006, 2.39262, 0.471802);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(1.19631, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.7;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.5;
   public static final double REST_TRAVEL = -0.05;
   public static final double MIN_TRAVEL = -0.3;
   public static final double MAX_TRAVEL = 0.15;
   public static final double ROOT_GROUND = 0.832505;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 306600.0;
   public static final double REAR_SPRING = 282000.0;
   public static final double FRONT_ANTI_ROLL = 135000.0;
   public static final double REAR_ANTI_ROLL = 116500.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 1.45;
   public static final double FRONT_AXLE_SHARE = 0.5;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.6174949999999999, 0.25537500000000035);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 50.0;
   public static final double KNUCKLE_MASS = 50.0;
   public static final String WHEEL_MODEL = "ivf:objmodels/varta/varta_wheel.obj";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 1.1, 2.9);
   public static final Vec3 ENGINE_HALF = new Vec3(0.55, 0.45, 0.7);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, 0.75, 1.7);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.28, 0.25, 0.5);
   public static final Vec3 TRANSFER_CENTER = new Vec3(0.0, 0.45, 0.5);
   public static final Vec3 TRANSFER_HALF = new Vec3(0.3, 0.2, 0.35);
   public static final Vec3 FUEL_CENTER = new Vec3(0.85, 0.7, -1.6);
   public static final Vec3 FUEL_HALF = new Vec3(0.35, 0.25, 0.6);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 1.2, 3.75);
   public static final Vec3 COOLING_HALF = new Vec3(0.7, 0.4, 0.1);
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("hatch1", new Vec3(1.24527, 1.34904, 1.72333), new Vec3(0.0, -1.0, 0.0), Math.toRadians(94.0), 120.0),
      new HumveeSpec.Panel("hatch2", new Vec3(-1.22956, 1.34904, 1.72333), Vec3.Y, Math.toRadians(94.0), 120.0),
      new HumveeSpec.Panel("hatch3", new Vec3(-1.22956, 1.34904, 0.52865), Vec3.Y, Math.toRadians(94.0), 120.0),
      new HumveeSpec.Panel("hatch4", new Vec3(1.24527, 1.34904, 0.52865), new Vec3(0.0, -1.0, 0.0), Math.toRadians(94.0), 120.0),
      new HumveeSpec.Panel("luk_gun", new Vec3(0.00667, 2.48956, -0.46362), Vec3.X, Math.toRadians(-94.0), 30.0)
   );
   public static final int GUNNER_SEAT = 10;
   public static final double BENCH_X = 0.83917;
   public static final double SEAT_Y = 1.09367;
   public static final double BENCH_PITCH = 0.78;
   public static final double[] BENCH_Z = new double[]{-0.82152, -1.60116, -2.39886};
   public static final List<VehicleSeat> SEAT_SPECS = seats();
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 WEAPON_MOUNT = new Vec3(0.0, 2.42681, 0.0);
   public static final Vec3 STEERING_PIVOT = QmpVartaGeometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = QmpVartaGeometry.STEERING_AXIS;
   public static final HumveeSteeringVisual.Spec STEERING = new HumveeSteeringVisual.Spec(
      STEERING_PIVOT, STEERING_AXIS, 4.4395500000000006, MAX_CENTER_STEERING, 3.5
   );
   public static final LedgeAssist.Spec LEDGE = new LedgeAssist.Spec(0.3515625, 1.1, 2.5);
   static final double ARMOR_BODY_MM = 11.0;
   static final double ARMOR_PANEL_MM = 11.0;
   static final double ARMOR_FLOOR_MM = 20.0;
   private static final Map<Double, WheeledVehicleDefinition> TEMPLATES = new HashMap<>();
   public static final Vec3 DRIVER_EYE_SHIFT = new Vec3(0.0, -0.05, 0.0);

   private static List<VehicleSeat> seats() {
      ArrayList<VehicleSeat> list = new ArrayList<>(
         List.of(
            VehicleSeat.sitting(new Vec3(0.78235, 1.19367, 0.96647), Double.NaN),
            VehicleSeat.sitting(new Vec3(-0.78235, 1.09367, 0.96647), Double.NaN),
            VehicleSeat.sitting(new Vec3(0.78235, 1.09367, 0.35186), 180.0),
            VehicleSeat.sitting(new Vec3(-0.78235, 1.09367, 0.35186), 180.0)
         )
      );

      for (double x : new double[]{0.83917, -0.83917}) {
         for (double z : BENCH_Z) {
            list.add(VehicleSeat.bench(new Vec3(x, 1.09367, z), VehicleSeat.facingAcross(x), 0.78));
         }
      }

      list.add(VehicleSeat.standing(new Vec3(-0.02755, 1.47938, -0.01869), Double.NaN, 0.56));
      return List.copyOf(list);
   }

   private VartaSpec() {
   }

   private static String category(QmpSolids.Solid s) {
      if (!s.mesh().equals("body")) {
         return "interior";
      } else {
         Vec3 c = s.shape().center();
         return c.y() < 0.5 ? "chassis" : (c.y() > 2.3 ? "roof" : (c.z() > 2.0 ? "front" : (c.z() < -2.9 ? "rear" : "cabin")));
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
         QmpVehicleBuilder.box("fuel-fluids", 500.0, FUEL_CENTER, FUEL_HALF),
         QmpVehicleBuilder.box("cooling-battery", 220.0, COOLING_CENTER, COOLING_HALF)
      );
      ArrayList<QmpVehicleBuilder.WheelSite> sites = new ArrayList<>();

      for (int axle = 0; axle < 2; axle++) {
         for (int x : new int[]{1, -1}) {
            sites.add(new QmpVehicleBuilder.WheelSite(wheelId(axle, x), new Vec3(x * 1.19631, -0.07938, axle == 0 ? 2.47515 : -1.9644)));
         }
      }

      return QmpVehicleBuilder.build(
         "builtin/varta-" + (int)curbMass + "-template",
         new QmpVehicleBuilder.Layout(
            VartaSpec.Solids.ALL,
            VartaSpec::category,
            Map.of("chassis", 3600.0, "roof", 800.0, "front", 1100.0, "rear", 1300.0, "cabin", 3500.0, "interior", 180.0),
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
      return VartaSpec.Solids.ALL.size();
   }

   public static CubeVehicle vehicle(String displayName, String weapon, double equipmentMass) {
      return new VartaSpec.Vehicle(displayName, weapon, equipmentMass);
   }

   private static final class Solids {
      static final List<QmpSolids.Solid> ALL = QmpVartaGeometry.solids();
   }

   private static final class Vehicle implements CubeVehicle {
      private final String name;
      private final String weapon;
      private final double curbMass;
      private final Vec3 cg;
      private final Vec3 min;
      private final Vec3 max;

      Vehicle(String name, String weapon, double equipmentMass) {
         this.name = name;
         this.weapon = weapon;
         this.curbMass = 17500.0 + equipmentMass;
         this.cg = VartaSpec.TARGET_CG.multiply(17500.0).add(VartaSpec.WEAPON_MOUNT.multiply(equipmentMass)).multiply(1.0 / this.curbMass);
         double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
         double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

         for (QmpSolids.Solid s : VartaSpec.Solids.ALL) {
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
         this.max = new Vec3(hi[0], Math.min(hi[1], 2.65), hi[2]);
      }

      @Override
      public String displayName() {
         return this.name;
      }

      @Override
      public String model() {
         return "ivf:objmodels/varta/varta.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/varta/varta_green.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return VartaSpec.SEAT_SPECS;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return VartaSpec.PANELS;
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
         return VehicleProfile.VARTA;
      }

      @Override
      public Vec3 enginePoint() {
         return VartaSpec.ENGINE_CENTER;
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
         WheeledVehicleDefinition base = VartaSpec.template(this.curbMass, this.cg);
         return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return QmpVehicleBuilder.panelParts(VartaSpec.Solids.ALL, panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return QmpVehicleBuilder.hullShapes(VartaSpec.Solids.ALL, VartaSpec.PANELS);
      }

      @Override
      public double seatHalfWidth() {
         return 0.22;
      }

      @Override
      public List<Integer> boardingSeats(Vec3 local) {
         return local.y() > 2.2 && Math.abs(local.x()) < 1.0 && local.z() > -1.0 && local.z() < 0.9 ? List.of(10) : List.of();
      }

      @Override
      public String seatPanel(int seat) {
         if (seat == 10) {
            return null;
         } else {
            boolean left = VartaSpec.SEATS.get(Math.max(0, Math.min(VartaSpec.SEATS.size() - 1, seat))).x() > 0.0;
            return seat < 2 ? (left ? "hatch1" : "hatch2") : (left ? "hatch4" : "hatch3");
         }
      }

      @Override
      public int dismountSide(int seat) {
         return VartaSpec.SEATS.get(Math.max(0, Math.min(VartaSpec.SEATS.size() - 1, seat))).x() > 0.0 ? 1 : -1;
      }

      @Override
      public double dismountZ(int seat) {
         int i = Math.max(0, Math.min(VartaSpec.SEATS.size() - 1, seat));
         return i < 2 ? VartaSpec.SEATS.get(i).z() + 0.3 : (i == 10 ? VartaSpec.SEATS.get(i).z() : 0.0);
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return VartaSpec.STEERING;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         return panel ? 11.0 : (local.y() < 0.5 ? 20.0 : 11.0);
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
         boolean side = Math.abs(local.x()) > 1.1 && local.y() > 1.55 && local.y() < 2.1 && local.z() > -0.46 && local.z() < 1.72;
         boolean windscreen = local.z() > 1.35 && local.z() < 2.4 && local.y() > 1.64 && local.y() < 2.5 && Math.abs(local.x()) < 1.3;
         return side || windscreen;
      }

      @Override
      public Vec3 eyeShift(int seat) {
         return seat == 0 ? VartaSpec.DRIVER_EYE_SHIFT : Vec3.ZERO;
      }

      @Override
      public int solidCount() {
         return VartaSpec.Solids.ALL.size();
      }

      @Override
      public String wheelModel() {
         return "ivf:objmodels/varta/varta_wheel.obj";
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
         return VartaSpec.WEAPON_MOUNT;
      }

      @Override
      public int gunnerSeat() {
         return this.weapon.equals("none") ? -1 : 10;
      }

      @Override
      public int innerSeat() {
         return 10;
      }

      @Override
      public String weaponModel() {
         return this.weapon.equals("none") ? null : "varta_" + this.weapon;
      }

      @Override
      public boolean weaponPitched(String mesh) {
         return !mesh.equals("karusel");
      }
   }
}
