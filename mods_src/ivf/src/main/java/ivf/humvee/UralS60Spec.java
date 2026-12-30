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

public final class UralS60Spec {
   public static final Vec3 BED_SLOT = new Vec3(0.0, 0.84893, -2.31941);
   public static final Vec3 RING_IN_BED = new Vec3(0.0, 0.34051, -0.50655);
   public static final Vec3 WEAPON_MOUNT = BED_SLOT.add(RING_IN_BED);
   public static final double GUN_MASS = 2450.0;
   public static final Vec3 GUN_CENTER = WEAPON_MOUNT.add(new Vec3(0.0, 0.55, 0.05));
   public static final Vec3 GUN_HALF = new Vec3(0.95, 0.55, 1.2);
   private static final Vec3 QUARTER = new Vec3(GUN_HALF.x() / 2.0, GUN_HALF.y(), GUN_HALF.z() / 2.0);
   public static final double CURB_MASS = 10500.0;
   public static final Vec3 TARGET_CG = Ural4320Spec.TARGET_CG.multiply(8050.0).add(GUN_CENTER.multiply(2450.0)).multiply(9.523809523809524E-5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = TARGET_CG.y() + 0.617245;
   public static final double FRONT_AXLE_SHARE = (TARGET_CG.z() - -2.261455) / 5.321975;
   public static final double BED_FLOOR = 1.19375;
   public static final double BED_FRONT_Z = 0.1875;
   public static final double FRONT_SPRING = 180000.0;
   public static final double REAR_SPRING = 195000.0;
   public static final Vec3 GUNNER_ON_GUN = new Vec3(-0.63313, 0.30338, -1.09911);
   private static final List<VehicleSeat> SEAT_LIST = List.of(
      VehicleSeat.sitting(new Vec3(0.58971, 1.45906, 1.37538), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.65825, 1.41906, 1.37538), Double.NaN),
      VehicleSeat.sitting(new Vec3(-0.03302, 1.41906, 1.37538), Double.NaN),
      VehicleSeat.sitting(WEAPON_MOUNT.add(GUNNER_ON_GUN), Double.NaN)
   );
   public static final int CAB_SEAT_COUNT = 3;
   public static final int GUNNER_SEAT = 3;
   public static final List<VehicleSeat> SEAT_SPECS = SEAT_LIST;
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final List<HumveeSpec.Panel> PANELS = List.of(Ural4320Spec.PANELS.get(0), Ural4320Spec.PANELS.get(1));
   public static final Vec3 STEERING_PIVOT = QmpUralS60Geometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = QmpUralS60Geometry.STEERING_AXIS;
   public static final HumveeSteeringVisual.Spec STEERING = new HumveeSteeringVisual.Spec(
      STEERING_PIVOT, STEERING_AXIS, 5.321975, Ural4320Spec.MAX_CENTER_STEERING, 3.5
   );
   static final double SHIELD_MM = 15.0;
   private static WheeledVehicleDefinition template;
   public static final CubeVehicle VEHICLE = new UralS60Spec.Vehicle();

   private UralS60Spec() {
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
      List<RigidPart> machinery = List.of(
         QmpVehicleBuilder.box("engine", 750.0, Ural4320Spec.ENGINE_CENTER, Ural4320Spec.ENGINE_HALF),
         QmpVehicleBuilder.box("transmission", 280.0, Ural4320Spec.TRANSMISSION_CENTER, Ural4320Spec.TRANSMISSION_HALF),
         QmpVehicleBuilder.box("transfer-case", 160.0, Ural4320Spec.TRANSFER_CENTER, Ural4320Spec.TRANSFER_HALF),
         QmpVehicleBuilder.box("fuel-fluids", 360.0, Ural4320Spec.FUEL_CENTER, Ural4320Spec.FUEL_HALF),
         QmpVehicleBuilder.box("cooling-battery", 120.0, Ural4320Spec.COOLING_CENTER, Ural4320Spec.COOLING_HALF),
         QmpVehicleBuilder.box("turret-ring", 612.5, GUN_CENTER.add(new Vec3(GUN_HALF.x() / 2.0, 0.0, GUN_HALF.z() / 2.0)), QUARTER),
         QmpVehicleBuilder.box("turret-ring-2", 612.5, GUN_CENTER.add(new Vec3(-GUN_HALF.x() / 2.0, 0.0, GUN_HALF.z() / 2.0)), QUARTER),
         QmpVehicleBuilder.box("turret-ring-3", 612.5, GUN_CENTER.add(new Vec3(GUN_HALF.x() / 2.0, 0.0, -GUN_HALF.z() / 2.0)), QUARTER),
         QmpVehicleBuilder.box("turret-ring-4", 612.5, GUN_CENTER.add(new Vec3(-GUN_HALF.x() / 2.0, 0.0, -GUN_HALF.z() / 2.0)), QUARTER)
      );
      ArrayList<QmpVehicleBuilder.WheelSite> sites = new ArrayList<>();
      double[] axles = new double[]{3.06052, -1.38581, -3.1371};

      for (int axle = 0; axle < 3; axle++) {
         for (int x : new int[]{1, -1}) {
            sites.add(new QmpVehicleBuilder.WheelSite(Ural4320Spec.wheelId(axle, x), new Vec3(x * 1.23338, 0.13588, axles[axle])));
         }
      }

      return QmpVehicleBuilder.build(
         "builtin/ural4320_s60-template",
         new QmpVehicleBuilder.Layout(
            UralS60Spec.Solids.ALL,
            UralS60Spec::category,
            Map.of("chassis", 2000.0, "roof", 60.0, "front", 400.0, "cabin", 600.0, "bed", 1100.0, "interior", 100.0),
            machinery,
            PANELS,
            sites,
            0.703125,
            0.471802,
            200.0,
            40.0,
            40.0,
            10500.0,
            TARGET_CG,
            FRONT_AXLE_SHARE,
            -0.05,
            -0.3,
            0.15,
            180000.0,
            195000.0,
            0.85,
            Ural4320Spec.ACKERMANN,
            Ural4320Spec.MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(300000.0, 2500.0, 8000.0),
            TireSpec.truck()
         )
      );
   }

   public static int solidCount() {
      return UralS60Spec.Solids.ALL.size();
   }

   static boolean onGun(Vec3 local) {
      Vec3 d = local.subtract(GUN_CENTER);
      return Math.abs(d.x()) <= GUN_HALF.x() + 0.25 && Math.abs(d.y()) <= GUN_HALF.y() + 0.5 && Math.abs(d.z()) <= GUN_HALF.z() + 0.05;
   }

   private static final class Solids {
      static final List<QmpSolids.Solid> ALL = QmpUralS60Geometry.solids();
   }

   private static final class Vehicle implements CubeVehicle {
      private final Vec3 min;
      private final Vec3 max;

      Vehicle() {
         double[] lo = new double[]{1.0E9, 1.0E9, 1.0E9};
         double[] hi = new double[]{-1.0E9, -1.0E9, -1.0E9};

         for (QmpSolids.Solid s : UralS60Spec.Solids.ALL) {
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
         return "Ural-4320 · S-60";
      }

      @Override
      public String model() {
         return "ivf:objmodels/ural4320_s60/ural4320_s60.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/ural4320/ural4320_green.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return UralS60Spec.SEAT_SPECS;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return UralS60Spec.PANELS;
      }

      @Override
      public double curbMass() {
         return 10500.0;
      }

      @Override
      public Vec3 targetCg() {
         return UralS60Spec.TARGET_CG;
      }

      @Override
      public VehicleProfile profile() {
         return VehicleProfile.URAL4320_S60;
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
         WheeledVehicleDefinition base = UralS60Spec.template();
         return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return QmpVehicleBuilder.panelParts(UralS60Spec.Solids.ALL, panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return QmpVehicleBuilder.hullShapes(UralS60Spec.Solids.ALL, UralS60Spec.PANELS);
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
         return !(local.z() > 0.2875) && !(local.y() < 0.7437500000000001) ? List.of(3) : List.of();
      }

      @Override
      public int dismountSide(int seat) {
         return seat == 0 ? 1 : -1;
      }

      @Override
      public double dismountZ(int seat) {
         int i = Math.max(0, Math.min(UralS60Spec.SEATS.size() - 1, seat));
         return UralS60Spec.SEATS.get(i).z() - (i < 3 ? 0.15 : 0.0);
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return UralS60Spec.STEERING;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         if (panel) {
            return 1.5;
         } else if (UralS60Spec.onGun(local)) {
            return 15.0;
         } else if (local.y() < 0.85) {
            return 7.0;
         } else {
            return local.z() < 0.2875 ? 3.0 : 1.5;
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
         return UralS60Spec.Solids.ALL.size();
      }

      @Override
      public String wheelModel() {
         return "ivf:objmodels/ural4320/ural4320_wheel.obj";
      }

      @Override
      public String steeringMesh() {
         return "rul";
      }

      @Override
      public String weapon() {
         return "s60";
      }

      @Override
      public Vec3 weaponMount() {
         return UralS60Spec.WEAPON_MOUNT;
      }

      @Override
      public int gunnerSeat() {
         return 3;
      }

      @Override
      public String weaponModel() {
         return "s60_turr";
      }

      @Override
      public boolean weaponPitched(String mesh) {
         return mesh.equals("guns60") || mesh.equals("gunturrs60");
      }

      @Override
      public boolean seatOnGun(int seat) {
         return seat == 3;
      }
   }
}
