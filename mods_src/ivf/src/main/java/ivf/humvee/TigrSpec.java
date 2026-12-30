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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class TigrSpec {
   public static final double CURB_MASS = 5400.0;
   public static final double WHEEL_SCALE = 0.9;
   public static final double RADIUS = 0.6328125;
   public static final double WIDTH = 0.4246218;
   public static final double WHEEL_MASS = 110.0;
   public static final double HUB_X = 1.09948;
   public static final double HUB_Y = 0.6479;
   public static final double FRONT_Z = 2.06346;
   public static final double REAR_Z = -2.01666;
   public static final double WHEELBASE = 4.08012;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(-2.01666, 4.08012);
   public static final SteeringLock LOCK = SteeringLock.of("tigr", 3.3, 7.6, true, 4.08012, 2.19896, 0.4246218);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(1.09948, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.3;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.0;
   public static final double REST_TRAVEL = -0.05;
   public static final double MIN_TRAVEL = -0.28;
   public static final double MAX_TRAVEL = 0.14;
   public static final double ROOT_GROUND = 0.03491249999999997;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 100000.0;
   public static final double REAR_SPRING = 95000.0;
   public static final double FRONT_ANTI_ROLL = 45000.0;
   public static final double REAR_ANTI_ROLL = 38000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 1.15;
   public static final double FRONT_AXLE_SHARE = 0.5;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 1.1150875, 0.023400000000000087);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 25.0;
   public static final double KNUCKLE_MASS = 25.0;
   public static final String WHEEL_MODEL = "ivf:objmodels/tigr/gaz_tiger_wheel.obj";
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 1.12, 2.38);
   public static final Vec3 ENGINE_HALF = new Vec3(0.42, 0.38, 0.62);
   public static final Vec3 TRANSMISSION_CENTER = new Vec3(0.0, 1.0, 1.28);
   public static final Vec3 TRANSMISSION_HALF = new Vec3(0.2, 0.18, 0.45);
   public static final Vec3 TRANSFER_CENTER = new Vec3(0.0, 0.88, 0.35);
   public static final Vec3 TRANSFER_HALF = new Vec3(0.22, 0.14, 0.28);
   public static final Vec3 FUEL_CENTER = new Vec3(0.55, 0.88, -1.9);
   public static final Vec3 FUEL_HALF = new Vec3(0.32, 0.14, 0.55);
   public static final Vec3 COOLING_CENTER = new Vec3(0.0, 1.2, 3.0);
   public static final Vec3 COOLING_HALF = new Vec3(0.5, 0.3, 0.08);
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("hatch1", new Vec3(1.3131, 1.37431, 1.05622), Vec3.Y, Math.toRadians(-94.0), 75.0),
      new HumveeSpec.Panel("hatch2", new Vec3(-1.3131, 1.37431, 1.05622), Vec3.Y, Math.toRadians(94.0), 75.0),
      new HumveeSpec.Panel("hatch3", new Vec3(-0.99815, 1.7678, -2.93726), Vec3.Y, Math.toRadians(94.0), 55.0),
      new HumveeSpec.Panel("hatch4", new Vec3(0.99815, 1.7678, -2.93726), Vec3.Y, Math.toRadians(-94.0), 55.0),
      new HumveeSpec.Panel("wheel_hatch", new Vec3(-1.37216, 1.7678, -2.99868), Vec3.Y, Math.toRadians(94.0), 45.0),
      new HumveeSpec.Panel("luk_gun", new Vec3(0.02312, 2.50373, -1.37277), Vec3.X, Math.toRadians(-94.0), 25.0)
   );
   public static final List<VehicleSeat> SEAT_SPECS = List.of(
      VehicleSeat.sitting(new Vec3(0.70216, 1.45488, 0.16907), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.6923, 1.37624, 0.16907), Double.NaN),
      VehicleSeat.sitting(new Vec3(0.775, 1.45094, -0.70856), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.69513, 1.45094, -0.70856), Double.NaN),
      VehicleSeat.bench(new Vec3(-0.56, 1.45094, -1.512), VehicleSeat.facingAcross(-0.56), 0.56),
      VehicleSeat.bench(new Vec3(-0.56, 1.45094, -2.075), VehicleSeat.facingAcross(-0.56), 0.56),
      VehicleSeat.bench(new Vec3(-0.56, 1.45094, -2.56), VehicleSeat.facingAcross(-0.56), 0.56),
      VehicleSeat.bench(new Vec3(0.56, 1.45094, -2.075), VehicleSeat.facingAcross(0.56), 0.56),
      VehicleSeat.bench(new Vec3(0.56, 1.45094, -1.512), VehicleSeat.facingAcross(0.56), 0.56)
   );
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final Vec3 STEERING_PIVOT = new Vec3(0.67875, 1.80471, 0.73841);
   public static final Vec3 STEERING_AXIS = new Vec3(0.0, Math.sqrt(0.5), -Math.sqrt(0.5));
   public static final HumveeSteeringVisual.Spec STEERING = new HumveeSteeringVisual.Spec(STEERING_PIVOT, STEERING_AXIS, 4.08012, MAX_CENTER_STEERING, 3.0);
   public static final LedgeAssist.Spec LEDGE = LedgeAssist.Spec.truck();
   private static final double ARMOR_BODY_MM = 9.0;
   private static final double ARMOR_PANEL_MM = 9.0;
   private static final double ARMOR_LOWER_MM = 8.0;
   private static final double GLASS_MM = 90.0;
   public static final Vec3 WEAPON_MOUNT = new Vec3(0.0, 2.7158, 0.2978);
   public static final int GUNNER_SEAT = 1;
   private static final Map<TigrSpec.Model, WheeledVehicleDefinition> TEMPLATES = new EnumMap<>(TigrSpec.Model.class);

   private TigrSpec() {
   }

   private static String category(QmpSolids.Solid s) {
      if (!s.mesh().equals("body")) {
         return "interior";
      } else {
         Vec3 c = s.shape().center();
         return c.y() < 1.0 ? "chassis" : (c.y() > 2.2 ? "roof" : (c.z() > 1.5 ? "front" : (c.z() < -1.5 ? "rear" : "cabin")));
      }
   }

   private static synchronized WheeledVehicleDefinition template(TigrSpec.Model model) {
      return TEMPLATES.computeIfAbsent(model, TigrSpec::build);
   }

   private static WheeledVehicleDefinition build(TigrSpec.Model model) {
      List<RigidPart> machinery = List.of(
         QmpVehicleBuilder.box("engine", 340.0, ENGINE_CENTER, ENGINE_HALF),
         QmpVehicleBuilder.box("transmission", 130.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         QmpVehicleBuilder.box("transfer-case", 95.0, TRANSFER_CENTER, TRANSFER_HALF),
         QmpVehicleBuilder.box("fuel-fluids", 110.0, FUEL_CENTER, FUEL_HALF),
         QmpVehicleBuilder.box("cooling-battery", 85.0, COOLING_CENTER, COOLING_HALF)
      );
      ArrayList<QmpVehicleBuilder.WheelSite> sites = new ArrayList<>();

      for (int axle = 0; axle < 2; axle++) {
         for (int x : new int[]{1, -1}) {
            sites.add(new QmpVehicleBuilder.WheelSite(wheelId(axle, x), new Vec3(x * 1.09948, 0.6479, axle == 0 ? 2.06346 : -2.01666)));
         }
      }

      return QmpVehicleBuilder.build(
         "builtin/" + model.id + "-template",
         new QmpVehicleBuilder.Layout(
            model.solids(),
            TigrSpec::category,
            Map.of("chassis", 1250.0, "roof", 180.0, "front", 480.0, "rear", 700.0, "cabin", 1200.0, "interior", 160.0),
            machinery,
            PANELS,
            sites,
            0.6328125,
            0.4246218,
            110.0,
            25.0,
            25.0,
            5400.0,
            TARGET_CG,
            0.5,
            -0.05,
            -0.28,
            0.14,
            100000.0,
            95000.0,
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

   public static WheeledVehicleDefinition definition(TigrSpec.Model model, String id) {
      WheeledVehicleDefinition base = template(model);
      return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
   }

   public static CubeVehicle vehicle(TigrSpec.Model model) {
      return new TigrSpec.Vehicle(model);
   }

   public static enum Model {
      M("gaz_tiger_m", "GAZ Tigr-M Arbalet-DM", "ivf:objmodels/tigr/gaz_tiger.obj"),
      M1("gaz_tiger_m1", "GAZ Tigr-M", "ivf:objmodels/tigr/gaz_tiger.obj");

      public final String id;
      public final String displayName;
      public final String model;

      private Model(String id, String displayName, String model) {
         this.id = id;
         this.displayName = displayName;
         this.model = model;
      }

      List<QmpSolids.Solid> solids() {
         return this == M ? TigrSpec.Solids.M : TigrSpec.Solids.M1;
      }
   }

   private static final class Solids {
      static final List<QmpSolids.Solid> M = QmpTigrMGeometry.solids();
      static final List<QmpSolids.Solid> M1 = QmpTigrM1Geometry.solids();
   }

   private static final class Vehicle implements CubeVehicle {
      private final TigrSpec.Model model;
      private final Vec3 min;
      private final Vec3 max;
      private static final Vec3 DRIVER_EYE_SHIFT = new Vec3(0.0, -0.02, 0.1);

      Vehicle(TigrSpec.Model model) {
         this.model = model;
         double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
         double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

         for (QmpSolids.Solid s : model.solids()) {
            if (s.mesh().equals("body")) {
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
         return this.model.displayName;
      }

      @Override
      public String model() {
         return this.model.model;
      }

      @Override
      public String texture() {
         return "ivf:textures/tigr/tigr_green.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return TigrSpec.SEAT_SPECS;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return TigrSpec.PANELS;
      }

      @Override
      public double curbMass() {
         return 5400.0;
      }

      @Override
      public Vec3 targetCg() {
         return TigrSpec.TARGET_CG;
      }

      @Override
      public VehicleProfile profile() {
         return VehicleProfile.TIGR;
      }

      @Override
      public Vec3 enginePoint() {
         return TigrSpec.ENGINE_CENTER;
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
         return TigrSpec.definition(this.model, id);
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return QmpVehicleBuilder.panelParts(this.model.solids(), panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return QmpVehicleBuilder.hullShapes(this.model.solids(), TigrSpec.PANELS);
      }

      @Override
      public double seatHalfWidth() {
         return 0.22;
      }

      @Override
      public String seatPanel(int seat) {
         if (seat < 4) {
            return TigrSpec.SEATS.get(seat).x() > 0.0 ? "hatch1" : "hatch2";
         } else {
            return TigrSpec.SEATS.get(seat).x() > 0.0 ? "hatch4" : "hatch3";
         }
      }

      @Override
      public int dismountSide(int seat) {
         return TigrSpec.SEATS.get(Math.max(0, Math.min(TigrSpec.SEATS.size() - 1, seat))).x() > 0.0 ? 1 : -1;
      }

      @Override
      public double dismountZ(int seat) {
         int i = Math.max(0, Math.min(TigrSpec.SEATS.size() - 1, seat));
         return i < 4 ? TigrSpec.SEATS.get(i).z() + 0.3 : TigrSpec.SEATS.get(i).z();
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return TigrSpec.STEERING;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         return panel ? 9.0 : (local.y() < 0.9 ? 8.0 : 9.0);
      }

      @Override
      public double glassMm() {
         return 90.0;
      }

      @Override
      public double hullScale() {
         return 0.9;
      }

      @Override
      public boolean glass(Vec3 local) {
         boolean side = Math.abs(local.x()) > 1.15 && local.y() > 1.75 && local.y() < 2.45 && local.z() > -2.4 && local.z() < 1.3;
         boolean windscreen = local.z() > 0.85 && local.z() < 1.5 && local.y() > 1.8 && local.y() < 2.5 && Math.abs(local.x()) < 1.2;
         return side || windscreen;
      }

      @Override
      public Vec3 eyeShift(int seat) {
         return seat == 0 ? DRIVER_EYE_SHIFT : Vec3.ZERO;
      }

      @Override
      public int solidCount() {
         return this.model.solids().size();
      }

      @Override
      public String wheelModel() {
         return "ivf:objmodels/tigr/gaz_tiger_wheel.obj";
      }

      @Override
      public String steeringMesh() {
         return "rul";
      }

      @Override
      public String weapon() {
         return this.model == TigrSpec.Model.M ? "kord" : "none";
      }

      @Override
      public Vec3 weaponMount() {
         return TigrSpec.WEAPON_MOUNT;
      }

      @Override
      public int gunnerSeat() {
         return this.model == TigrSpec.Model.M ? 1 : -1;
      }

      @Override
      public boolean seatedGunner() {
         return this.model == TigrSpec.Model.M;
      }

      @Override
      public int innerSeat() {
         return -1;
      }

      @Override
      public String weaponModel() {
         return this.model == TigrSpec.Model.M ? "arbalet_dm" : null;
      }

      @Override
      public boolean weaponPitched(String mesh) {
         return mesh.equals("kord");
      }

      @Override
      public String weaponTexture(HumveeLivery livery) {
         return "ivf:textures/tigr/arbalet_" + switch (livery) {
            case GREEN_2 -> "graygreen";
            case CAMO -> "tricolor";
            case SAND -> "desert";
            case SAND_CAMO -> "sandgreen";
            case DIGITAL -> "digital";
            case SNOW -> "snow";
            default -> "green";
         } + ".png";
      }
   }
}
