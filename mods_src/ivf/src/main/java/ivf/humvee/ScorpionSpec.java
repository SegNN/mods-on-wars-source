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

public final class ScorpionSpec {
   public static final double BASE_MASS = 6100.0;
   public static final double RADIUS = 0.625;
   public static final double WIDTH = 0.46875;
   public static final double WHEEL_MASS = 115.0;
   public static final double HUB_X = 1.184375;
   public static final double HUB_Y = 0.075;
   public static final double FRONT_Z = 2.0;
   public static final double REAR_Z = -2.0;
   public static final double WHEELBASE = 4.0;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(-2.0, 4.0);
   public static final SteeringLock LOCK = SteeringLock.of("scorpion", 3.05, 7.6, true, 4.0, 2.36875, 0.46875);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(1.184375, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.35;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.0;
   public static final double REST_TRAVEL = -0.05;
   public static final double MIN_TRAVEL = -0.28;
   public static final double MAX_TRAVEL = 0.14;
   public static final double ROOT_GROUND = 0.6000000000000001;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 115000.0;
   public static final double REAR_SPRING = 110000.0;
   public static final double FRONT_ANTI_ROLL = 52000.0;
   public static final double REAR_ANTI_ROLL = 44000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 1.15;
   public static final double FRONT_AXLE_SHARE = 0.5;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.5499999999999998, 0.0);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 28.0;
   public static final double KNUCKLE_MASS = 28.0;
   public static final String WHEEL_MODEL = "ivf:objmodels/scorpion/scorpion_wheel.obj";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 0.69, 2.0);
   public static final Vec3 ENGINE_HALF = new Vec3(0.34, 0.32, 0.5);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, 0.56, 1.0);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.2, 0.2, 0.42);
   public static final Vec3 TRANSFER_CENTER = new Vec3(0.0, 0.24, 0.1);
   public static final Vec3 TRANSFER_HALF = new Vec3(0.25, 0.13, 0.28);
   public static final Vec3 FUEL_CENTER = new Vec3(0.9375, 0.525, -0.4375);
   public static final Vec3 FUEL_HALF = new Vec3(0.26, 0.37, 0.31);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 0.72, 2.85);
   public static final Vec3 COOLING_HALF = new Vec3(0.6, 0.27, 0.07);
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", new Vec3(1.3625, 0.9, 1.175), new Vec3(0.0, -1.0, 0.0), Math.toRadians(94.0), 80.0),
      new HumveeSpec.Panel("door_right", new Vec3(-1.3625, 0.9, 1.175), Vec3.Y, Math.toRadians(94.0), 80.0),
      new HumveeSpec.Panel("door_back", new Vec3(0.6, 1.15, -2.85), Vec3.Y, Math.toRadians(-94.0), 90.0)
   );
   public static final int COMMANDER_SEAT = 1;
   public static final int GUNNER_SEAT = 8;
   public static final double BENCH_X = 0.5125;
   public static final double BENCH_Y = 0.975;
   public static final double BENCH_PITCH = 0.7;
   private static final double[] LEFT_Z = new double[]{-0.5375, -1.3, -2.0625};
   private static final double[] RIGHT_Z = new double[]{-0.3375, -1.0875, -1.8625};
   public static final List<VehicleSeat> CREW = crew();
   public static final VehicleSeat GUNNER = VehicleSeat.standing(new Vec3(0.0, 1.344, -0.625), Double.NaN, 0.56);
   public static final Vec3 WEAPON_MOUNT = new Vec3(0.0, 2.25, -0.28125);
   public static final Vec3 STEERING_PIVOT = ScorpionGeometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = ScorpionGeometry.STEERING_AXIS;
   public static final HumveeSteeringVisual.Spec STEERING = new HumveeSteeringVisual.Spec(STEERING_PIVOT, STEERING_AXIS, 4.0, MAX_CENTER_STEERING, 3.0);
   public static final LedgeAssist.Spec LEDGE = LedgeAssist.Spec.truck();
   static final double ARMOR_BODY_MM = 10.0;
   static final double ARMOR_PANEL_MM = 10.0;
   static final double ARMOR_FLOOR_MM = 12.0;
   static final double GLASS_MM = 90.0;
   private static final Map<Double, WheeledVehicleDefinition> TEMPLATES = new HashMap<>();

   private static List<VehicleSeat> crew() {
      ArrayList<VehicleSeat> list = new ArrayList<>(
         List.of(VehicleSeat.sitting(new Vec3(0.5875, 0.885, 0.42), Double.NaN), VehicleSeat.sitting(new Vec3(-0.5875, 0.885, 0.42), Double.NaN))
      );

      for (double z : LEFT_Z) {
         list.add(VehicleSeat.bench(new Vec3(0.5125, 0.975, z), VehicleSeat.facingAcross(0.5125), 0.7));
      }

      for (double z : RIGHT_Z) {
         list.add(VehicleSeat.bench(new Vec3(-0.5125, 0.975, z), VehicleSeat.facingAcross(-0.5125), 0.7));
      }

      return List.copyOf(list);
   }

   private ScorpionSpec() {
   }

   private static String category(QmpSolids.Solid s) {
      if (!s.mesh().equals("body")) {
         return "interior";
      } else {
         Vec3 c = s.shape().center();
         return c.y() < 0.45 ? "chassis" : (c.y() > 2.0 ? "roof" : (c.z() > 1.2 ? "front" : (c.z() < -1.6 ? "rear" : "cabin")));
      }
   }

   private static synchronized WheeledVehicleDefinition template(double curbMass, Vec3 targetCg) {
      return TEMPLATES.computeIfAbsent(curbMass, m -> build(curbMass, targetCg));
   }

   private static WheeledVehicleDefinition build(double curbMass, Vec3 targetCg) {
      List<RigidPart> machinery = List.of(
         QmpVehicleBuilder.box("engine", 370.0, ENGINE_CENTER, ENGINE_HALF),
         QmpVehicleBuilder.box("transmission", 140.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         QmpVehicleBuilder.box("transfer-case", 100.0, TRANSFER_CENTER, TRANSFER_HALF),
         QmpVehicleBuilder.box("fuel-fluids", 120.0, FUEL_CENTER, FUEL_HALF),
         QmpVehicleBuilder.box("cooling-battery", 90.0, COOLING_CENTER, COOLING_HALF)
      );
      ArrayList<QmpVehicleBuilder.WheelSite> sites = new ArrayList<>();

      for (int axle = 0; axle < 2; axle++) {
         for (int x : new int[]{1, -1}) {
            sites.add(new QmpVehicleBuilder.WheelSite(wheelId(axle, x), new Vec3(x * 1.184375, 0.075, axle == 0 ? 2.0 : -2.0)));
         }
      }

      return QmpVehicleBuilder.build(
         "builtin/scorpion-" + (int)curbMass + "-template",
         new QmpVehicleBuilder.Layout(
            ScorpionSpec.Solids.ALL,
            ScorpionSpec::category,
            Map.of("chassis", 1500.0, "roof", 320.0, "front", 560.0, "rear", 750.0, "cabin", 1350.0, "interior", 120.0),
            machinery,
            PANELS,
            sites,
            0.625,
            0.46875,
            115.0,
            28.0,
            28.0,
            curbMass,
            targetCg,
            0.5,
            -0.05,
            -0.28,
            0.14,
            115000.0,
            110000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(180000.0, 1400.0, 2500.0),
            TireSpec.truck()
         )
      );
   }

   public static String wheelId(int axle, int side) {
      return (side > 0 ? "left" : "right") + (axle == 0 ? "-front" : "-rear");
   }

   public static int solidCount() {
      return ScorpionSpec.Solids.ALL.size();
   }

   public static CubeVehicle vehicle(String displayName, String weapon, double equipmentMass) {
      return new ScorpionSpec.Vehicle(displayName, weapon, equipmentMass);
   }

   private static final class Solids {
      static final List<QmpSolids.Solid> ALL = ScorpionGeometry.solids();
   }

   private static final class Vehicle implements CubeVehicle {
      private final String name;
      private final String weapon;
      private final boolean open;
      private final double curbMass;
      private final Vec3 cg;
      private final Vec3 min;
      private final Vec3 max;
      private final List<VehicleSeat> seats;

      Vehicle(String name, String weapon, double equipmentMass) {
         this.name = name;
         this.weapon = weapon;
         this.open = weapon.equals("ags");
         this.curbMass = 6100.0 + equipmentMass;
         this.cg = ScorpionSpec.TARGET_CG.multiply(6100.0).add(ScorpionSpec.WEAPON_MOUNT.multiply(equipmentMass)).multiply(1.0 / this.curbMass);
         ArrayList<VehicleSeat> list = new ArrayList<>(ScorpionSpec.CREW);
         if (this.open) {
            list.add(ScorpionSpec.GUNNER);
         }

         this.seats = List.copyOf(list);
         double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
         double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

         for (QmpSolids.Solid s : ScorpionSpec.Solids.ALL) {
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
         this.max = new Vec3(hi[0], hi[1], hi[2]);
      }

      @Override
      public String displayName() {
         return this.name;
      }

      @Override
      public String model() {
         return this.open ? "ivf:objmodels/scorpion/scorpion.obj" : "ivf:objmodels/scorpion/scorpion_modul.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/scorpion/scorpion_green.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return this.seats;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return ScorpionSpec.PANELS;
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
         return VehicleProfile.SCORPION;
      }

      @Override
      public Vec3 enginePoint() {
         return ScorpionSpec.ENGINE_CENTER;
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
         WheeledVehicleDefinition base = ScorpionSpec.template(this.curbMass, this.cg);
         return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return QmpVehicleBuilder.panelParts(ScorpionSpec.Solids.ALL, panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return QmpVehicleBuilder.hullShapes(ScorpionSpec.Solids.ALL, ScorpionSpec.PANELS);
      }

      @Override
      public double seatHalfWidth() {
         return 0.22;
      }

      @Override
      public List<Integer> boardingSeats(Vec3 local) {
         return this.open && local.y() > 2.0 && Math.abs(local.x()) < 0.9 && local.z() > -1.2 && local.z() < 0.6 ? List.of(8) : List.of();
      }

      @Override
      public String seatPanel(int seat) {
         return seat == 0 ? "door_left" : (seat == 1 ? "door_right" : (seat < 8 ? "door_back" : null));
      }

      @Override
      public boolean aisle() {
         return true;
      }

      @Override
      public int dismountSide(int seat) {
         return this.seats.get(Math.max(0, Math.min(this.seats.size() - 1, seat))).anchor().x() >= 0.0 ? 1 : -1;
      }

      @Override
      public double dismountZ(int seat) {
         return seat < 2 ? 0.45 : -0.4;
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return ScorpionSpec.STEERING;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         return panel ? 10.0 : (local.y() < 0.45 ? 12.0 : 10.0);
      }

      @Override
      public double glassMm() {
         return 90.0;
      }

      @Override
      public double hullScale() {
         return 0.85;
      }

      @Override
      public boolean glass(Vec3 local) {
         double x = Math.abs(local.x());
         double y = local.y();
         double z = local.z();
         boolean windscreen = z > 0.72 && z < 1.2 && y > 1.47 && y < 2.03 && x < 1.18 - (y - 1.46) * 0.42;
         boolean door = x > 0.98 && y > 1.49 && y < 1.97 && z > 0.16 && z < 0.95 - (y - 1.49) * 0.6;
         boolean side = x > 0.98 && y > 1.67 && y < 1.94 && (z < -0.83 && z > -1.1 || z < -1.64 && z > -1.91);
         boolean stern = z < -2.5 && y > 1.56 && y < 1.85 && x < 0.25;
         return windscreen || door || side || stern;
      }

      @Override
      public int solidCount() {
         return ScorpionSpec.Solids.ALL.size();
      }

      @Override
      public String wheelModel() {
         return "ivf:objmodels/scorpion/scorpion_wheel.obj";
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
         return ScorpionSpec.WEAPON_MOUNT;
      }

      @Override
      public int gunnerSeat() {
         return this.open ? 8 : 1;
      }

      @Override
      public boolean seatedGunner() {
         return !this.open;
      }

      @Override
      public boolean seatOnGun(int seat) {
         return this.open && seat == 8;
      }

      @Override
      public int innerSeat() {
         return this.open ? 8 : -1;
      }

      @Override
      public String weaponModel() {
         return "scorpion_" + this.weapon;
      }

      @Override
      public boolean weaponPitched(String mesh) {
         return !mesh.equals("ring");
      }
   }
}
