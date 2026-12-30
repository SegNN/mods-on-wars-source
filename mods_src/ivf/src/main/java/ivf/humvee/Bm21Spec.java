package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.TireSpec;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class Bm21Spec {
   public static final double RADIUS = 0.78125;
   public static final double WIDTH = 0.525;
   public static final double WHEEL_MASS = 220.0;
   public static final double REAL_RADIUS = 0.6;
   public static final double CURB_MASS = 13400.0;
   public static final SteeringLock LOCK = SteeringLock.of("bm21", 4.225, 11.25, false, 5.321975, 2.46676, 0.525);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(Ural4320Spec.ACKERMANN.maximumCenterAngle(1.23338, MAX_KNUCKLE_ANGLE));
   public static final double ROOT_GROUND = 0.69537;
   public static final double FRONT_SPRING = 180000.0;
   public static final double REAR_SPRING = 235000.0;
   public static final Vec3 WEAPON_MOUNT = new Vec3(0.0, 1.19338, -2.0625);
   public static final double PACKAGE_MASS = 4900.0;
   public static final Vec3 PACKAGE_CENTER = new Vec3(0.0, 2.0, -2.43);
   public static final Vec3 PACKAGE_HALF = new Vec3(1.03, 0.8, 1.33);
   private static final Vec3 QUARTER = new Vec3(PACKAGE_HALF.x() / 2.0, PACKAGE_HALF.y(), PACKAGE_HALF.z() / 2.0);
   public static final Vec3 TARGET_CG = new Vec3(0.0, 0.65463, 0.5059719999999999)
      .multiply(8500.0)
      .add(new Vec3(0.0, 2.0, -2.05).multiply(4900.0))
      .multiply(7.462686567164179E-5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = TARGET_CG.y() + 0.69537;
   public static final double FRONT_AXLE_SHARE = (TARGET_CG.z() - -2.261455) / 5.321975;
   public static final double DECK = 1.13;
   public static final double DECK_FRONT_Z = 0.25;
   private static final List<VehicleSeat> SEAT_LIST = List.of(
      VehicleSeat.sitting(new Vec3(0.58971, 1.45906, 1.37538), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.65825, 1.41906, 1.37538), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.03302, 1.41906, 1.37538), Double.NaN)
   );
   public static final int GUNNER_SEAT = 1;
   public static final List<VehicleSeat> SEAT_SPECS = SEAT_LIST;
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final List<HumveeSpec.Panel> PANELS = List.of(Ural4320Spec.PANELS.get(0), Ural4320Spec.PANELS.get(1));
   public static final HumveeSteeringVisual.Spec STEERING = new HumveeSteeringVisual.Spec(
      Bm21Geometry.STEERING_PIVOT, Bm21Geometry.STEERING_AXIS, 5.321975, MAX_CENTER_STEERING, 3.5
   );
   private static WheeledVehicleDefinition template;
   public static final CubeVehicle VEHICLE = new Bm21Spec.Vehicle();

   private Bm21Spec() {
   }

   private static String category(QmpSolids.Solid s) {
      if (s.mesh().equals("kuzov2")) {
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
      ArrayList<RigidPart> machinery = new ArrayList<>(
         List.of(
            QmpVehicleBuilder.box("engine", 700.0, Ural4320Spec.ENGINE_CENTER, Ural4320Spec.ENGINE_HALF),
            QmpVehicleBuilder.box("transmission", 280.0, Ural4320Spec.TRANSMISSION_CENTER, Ural4320Spec.TRANSMISSION_HALF),
            QmpVehicleBuilder.box("transfer-case", 160.0, Ural4320Spec.TRANSFER_CENTER, Ural4320Spec.TRANSFER_HALF),
            QmpVehicleBuilder.box("fuel-fluids", 320.0, Ural4320Spec.FUEL_CENTER, Ural4320Spec.FUEL_HALF),
            QmpVehicleBuilder.box("cooling-battery", 120.0, Ural4320Spec.COOLING_CENTER, Ural4320Spec.COOLING_HALF)
         )
      );
      int n = 0;

      for (int x : new int[]{1, -1}) {
         for (int z : new int[]{1, -1}) {
            machinery.add(
               QmpVehicleBuilder.box(
                  n++ == 0 ? "turret-ring" : "turret-ring-" + n,
                  1225.0,
                  PACKAGE_CENTER.add(new Vec3(x * PACKAGE_HALF.x() / 2.0, 0.0, z * PACKAGE_HALF.z() / 2.0)),
                  QUARTER
               )
            );
         }
      }

      ArrayList<QmpVehicleBuilder.WheelSite> sites = new ArrayList<>();
      double[] axles = new double[]{3.06052, -1.38581, -3.1371};

      for (int axle = 0; axle < 3; axle++) {
         for (int x : new int[]{1, -1}) {
            sites.add(new QmpVehicleBuilder.WheelSite(Ural4320Spec.wheelId(axle, x), new Vec3(x * 1.23338, 0.13588, axles[axle])));
         }
      }

      return QmpVehicleBuilder.build(
         "builtin/bm21-template",
         new QmpVehicleBuilder.Layout(
            Bm21Spec.Solids.ALL,
            Bm21Spec::category,
            Map.of("chassis", 2300.0, "roof", 70.0, "front", 420.0, "cabin", 620.0, "bed", 1300.0, "interior", 100.0),
            machinery,
            PANELS,
            sites,
            0.78125,
            0.525,
            220.0,
            40.0,
            40.0,
            13400.0,
            TARGET_CG,
            FRONT_AXLE_SHARE,
            -0.05,
            -0.3,
            0.15,
            180000.0,
            235000.0,
            0.85,
            Ural4320Spec.ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(300000.0, 2500.0, 8000.0),
            TireSpec.truck()
         )
      );
   }

   public static int solidCount() {
      return Bm21Spec.Solids.ALL.size();
   }

   static boolean onPackage(Vec3 local) {
      Vec3 d = local.subtract(PACKAGE_CENTER);
      return Math.abs(d.x()) <= PACKAGE_HALF.x() + 0.1 && Math.abs(d.y()) <= PACKAGE_HALF.y() + 0.1 && Math.abs(d.z()) <= PACKAGE_HALF.z() + 0.1;
   }

   private static final class Solids {
      static final List<QmpSolids.Solid> ALL = Bm21Geometry.solids();
   }

   private static final class Vehicle implements CubeVehicle {
      private final Vec3 min;
      private final Vec3 max;

      Vehicle() {
         double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
         double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

         for (QmpSolids.Solid s : Bm21Spec.Solids.ALL) {
            if (s.shape().volume() > 1.0E-4 && (s.mesh().equals("body") || s.mesh().equals("kuzov2"))) {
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
         return "BM-21 Grad";
      }

      @Override
      public String model() {
         return "ivf:objmodels/bm21/bm21.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/bm21/bm21_green.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return Bm21Spec.SEAT_SPECS;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return Bm21Spec.PANELS;
      }

      @Override
      public double curbMass() {
         return 13400.0;
      }

      @Override
      public Vec3 targetCg() {
         return Bm21Spec.TARGET_CG;
      }

      @Override
      public VehicleProfile profile() {
         return VehicleProfile.BM21;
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
         WheeledVehicleDefinition base = Bm21Spec.template();
         return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return QmpVehicleBuilder.panelParts(Bm21Spec.Solids.ALL, panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return QmpVehicleBuilder.hullShapes(Bm21Spec.Solids.ALL, Bm21Spec.PANELS);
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
         return !(local.z() > 0.25) && !(local.y() < 0.6799999999999999) ? List.of(1) : List.of();
      }

      @Override
      public int dismountSide(int seat) {
         return seat == 0 ? 1 : -1;
      }

      @Override
      public double dismountZ(int seat) {
         return Bm21Spec.SEATS.get(Math.max(0, Math.min(Bm21Spec.SEATS.size() - 1, seat))).z() - 0.15;
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return Bm21Spec.STEERING;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         if (panel) {
            return 1.5;
         } else if (Bm21Spec.onPackage(local)) {
            return 3.0;
         } else if (local.y() < 0.85) {
            return 7.0;
         } else {
            return local.z() < 0.25 ? 3.0 : 1.5;
         }
      }

      @Override
      public boolean glass(Vec3 local) {
         return Ural4320Spec.VEHICLE.glass(local);
      }

      @Override
      public double hullScale() {
         return 1.0;
      }

      @Override
      public int solidCount() {
         return Bm21Spec.Solids.ALL.size();
      }

      @Override
      public String wheelModel() {
         return "ivf:objmodels/bm21/bm21_wheel.obj";
      }

      @Override
      public String steeringMesh() {
         return "rul";
      }

      @Override
      public String weapon() {
         return "grad";
      }

      @Override
      public Vec3 weaponMount() {
         return Bm21Spec.WEAPON_MOUNT;
      }

      @Override
      public int gunnerSeat() {
         return 1;
      }

      @Override
      public boolean seatedGunner() {
         return true;
      }

      @Override
      public String weaponModel() {
         return "bm21_grad";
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
