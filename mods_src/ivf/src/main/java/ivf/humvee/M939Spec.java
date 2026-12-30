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
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

public final class M939Spec {
   private static final double S = 1.26909846;
   public static final double CURB_MASS = 9500.0;
   public static final double RADIUS = M939Geometry.WHEELS.get(0).radius();
   public static final double WIDTH = M939Geometry.WHEELS.get(0).width();
   public static final double WHEEL_MASS = 160.0;
   public static final double HUB_X = M939Geometry.WHEELS.get(0).hub().x();
   public static final double HUB_Y = M939Geometry.WHEELS.get(0).hub().y();
   public static final double FRONT_Z = M939Geometry.WHEELS.get(0).hub().z();
   public static final double MID_Z = M939Geometry.WHEELS.get(2).hub().z();
   public static final double REAR_Z = M939Geometry.WHEELS.get(4).hub().z();
   public static final double EFFECTIVE_REAR_Z = (MID_Z + REAR_Z) / 2.0;
   public static final double REAR_HALF_SPAN = (MID_Z - REAR_Z) / 2.0;
   public static final double WHEELBASE = FRONT_Z - EFFECTIVE_REAR_Z;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(EFFECTIVE_REAR_Z, WHEELBASE, REAR_HALF_SPAN);
   public static final SteeringLock LOCK = SteeringLock.of("m939", 4.55, 12.4, true, WHEELBASE, 2.0 * HUB_X, WIDTH);
   public static final double MAX_KNUCKLE_ANGLE = LOCK.innerKnuckle();
   public static final double MAX_CENTER_STEERING = Math.nextDown(ACKERMANN.maximumCenterAngle(HUB_X, MAX_KNUCKLE_ANGLE));
   public static final double STEERING_SECONDS_TO_LOCK = 1.6;
   public static final double STEERING_WHEEL_LOCK_TO_LOCK_TURNS = 3.5;
   public static final double REST_TRAVEL = -0.0507639384;
   public static final double MIN_TRAVEL = -0.30458363039999997;
   public static final double MAX_TRAVEL = 0.15229181519999999;
   public static final double ROOT_GROUND = RADIUS - HUB_Y - -0.0507639384;
   public static final double SUSPENSION_DAMPING_RATIO = 0.85;
   public static final double FAST_SUSPENSION_DAMPING_RATIO = 0.55;
   public static final double FRONT_SPRING = 200000.0;
   public static final double REAR_SPRING = 150000.0;
   public static final double FRONT_ANTI_ROLL = 100000.0;
   public static final double MID_ANTI_ROLL = 40000.0;
   public static final double REAR_ANTI_ROLL = 40000.0;
   public static final Differential DIFFERENTIAL = new Differential(2.5);
   public static final double CENTER_OF_GRAVITY_HEIGHT = 1.4975361827999998;
   public static final double FRONT_AXLE_SHARE = 0.48;
   public static final Vec3 TARGET_CG = new Vec3(0.0, 1.4975361827999998 - ROOT_GROUND, EFFECTIVE_REAR_Z + 0.48 * WHEELBASE);
   public static final double OCCUPANT_MASS = 80.0;
   public static final double CARRIAGE_MASS = 40.0;
   public static final double KNUCKLE_MASS = 40.0;
   public static final String MODEL = "ivf:objmodels/m939/m939.obj";
   public static final String TEXTURE = "ivf:textures/m939/m939.png";
   public static final LedgeAssist.Spec LEDGE = new LedgeAssist.Spec(0.5 * RADIUS, 1.1, 2.5);
   public static final Vec3 ENGINE_CENTER = M939Geometry.model(0.0, 1.35, 2.35);
   public static final Vec3 ENGINE_HALF = M939Geometry.model(0.42, 0.36, 0.62);
   public static final Vec3 TRANSMISSION_CENTER = M939Geometry.model(0.0, 1.17, 1.3);
   public static final Vec3 TRANSMISSION_HALF = M939Geometry.model(0.26, 0.22, 0.42);
   public static final Vec3 TRANSFER_CENTER = M939Geometry.model(0.0, 0.95, 0.45);
   public static final Vec3 TRANSFER_HALF = M939Geometry.model(0.25, 0.18, 0.3);
   public static final Vec3 FUEL_CENTER = M939Geometry.model(0.81, 0.84, 0.19);
   public static final Vec3 FUEL_HALF = M939Geometry.model(0.3, 0.2, 0.42);
   public static final Vec3 COOLING_CENTER = M939Geometry.model(0.0, 1.4, 3.02);
   public static final Vec3 COOLING_HALF = M939Geometry.model(0.48, 0.3, 0.09);
   public static final List<HumveeSpec.Panel> PANELS = List.of(
      new HumveeSpec.Panel("door_left", M939Geometry.model(0.875, 1.75, 1.6875), Vec3.Y, Math.toRadians(-94.0), 55.0),
      new HumveeSpec.Panel("door_right", M939Geometry.model(-0.875, 1.75, 1.6875), Vec3.Y, Math.toRadians(94.0), 55.0)
   );
   private static final double CAB_SEAT_Y = 1.52;
   public static final Vec3 CAB_EYE_SHIFT = new Vec3(0.0, 0.1, 0.18);
   private static final List<VehicleSeat> CAB_SEATS = List.of(
      VehicleSeat.sitting(M939Geometry.model(0.5, 1.52, 1.22), Double.NaN),
      VehicleSeat.sitting(M939Geometry.model(-0.5, 1.52, 1.22), Double.NaN),
      VehicleSeat.sitting(M939Geometry.model(0.0, 1.52, 1.22), Double.NaN)
   );
   public static final double BENCH_PITCH = 0.5;
   public static final double HIP_ABOVE_BENCH = 0.125;
   public static final double BED_FLOOR = M939Geometry.model(0.0, 1.4375, 0.0).y();
   public static final double STANDING_PITCH = 0.65;
   public static final double STANDING_FIRST_Z = -0.6;
   public static final int STANDING_PLACES = 6;
   private static final List<VehicleSeat> BENCH_SEATS = benchSeats();
   public static final int BENCH_PLACES = BENCH_SEATS.size() / 2;
   public static final List<VehicleSeat> SEAT_SPECS = concat(concat(CAB_SEATS, BENCH_SEATS), standingSeats());
   public static final List<Vec3> SEATS = SEAT_SPECS.stream().map(VehicleSeat::anchor).toList();
   public static final int CAB_SEAT_COUNT = CAB_SEATS.size();
   public static final int FIRST_STANDING_SEAT = CAB_SEAT_COUNT + BENCH_SEATS.size();
   public static final Vec3 STEERING_PIVOT = M939Geometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = M939Geometry.STEERING_AXIS;
   private static final double BED_FRONT_Z = 0.507639384;
   static final CubeVehicle VEHICLE = new CubeVehicle() {
      @Override
      public String displayName() {
         return "M939 5-ton 6x6";
      }

      @Override
      public String model() {
         return "ivf:objmodels/m939/m939.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/m939/m939.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return M939Spec.SEAT_SPECS;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return M939Spec.PANELS;
      }

      @Override
      public double curbMass() {
         return 9500.0;
      }

      @Override
      public Vec3 targetCg() {
         return M939Spec.TARGET_CG;
      }

      @Override
      public VehicleProfile profile() {
         return VehicleProfile.M939;
      }

      @Override
      public Vec3 enginePoint() {
         return M939Spec.ENGINE_CENTER;
      }

      @Override
      public Vec3 bodyMin() {
         return M939Geometry.BODY_MIN;
      }

      @Override
      public Vec3 bodyMax() {
         return M939Geometry.BODY_MAX;
      }

      @Override
      public WheeledVehicleDefinition definition(String id) {
         return M939Spec.definition(id);
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return M939Spec.panelParts(panel);
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return M939Spec.hullShapes();
      }

      @Override
      public double[] cargoBed() {
         return new double[]{M939Spec.BED_FLOOR, -0.27499999999999997, -4.175, 0.62};
      }

      @Override
      public boolean cargoBlocksSeat(int seat) {
         return seat >= M939Spec.FIRST_STANDING_SEAT;
      }

      @Override
      public double seatHalfWidth() {
         return 0.22;
      }

      @Override
      public String seatPanel(int seat) {
         return seat >= M939Spec.CAB_SEAT_COUNT ? null : (seat == 0 ? "door_left" : "door_right");
      }

      @Override
      public boolean weaponsAllowed(int seat) {
         return seat >= M939Spec.CAB_SEAT_COUNT;
      }

      @Override
      public int dismountSide(int seat) {
         return seat == 0 ? 1 : (seat < M939Spec.CAB_SEAT_COUNT ? -1 : (M939Spec.SEATS.get(seat).x() > 0.0 ? 1 : -1));
      }

      @Override
      public double dismountZ(int seat) {
         int i = Math.max(0, Math.min(M939Spec.SEATS.size() - 1, seat));
         return M939Spec.SEATS.get(i).z() - (i < M939Spec.CAB_SEAT_COUNT ? 0.15 : 0.0);
      }

      @Override
      public List<Integer> boardingSeats(Vec3 local) {
         return local.z() > 0.507639384 ? List.of() : IntStream.range(M939Spec.CAB_SEAT_COUNT, M939Spec.SEATS.size()).boxed().toList();
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return HumveeSteeringVisual.M939;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         return panel ? 2.0 : (local.y() < 1.7767378439999997 ? 8.0 : 2.0);
      }

      @Override
      public boolean glass(Vec3 local) {
         return local.y() > 2.4747419969999997 && local.y() < 3.17274615 && local.z() > 1.0787336909999998 && local.z() < 2.347832151;
      }

      @Override
      public int solidCount() {
         return M939Spec.solidCount();
      }
   };

   private static List<VehicleSeat> benchSeats() {
      ArrayList<M939Geometry.Bench> benches = new ArrayList<>(M939Geometry.BENCHES);
      benches.sort(Comparator.comparingDouble(b -> -b.center().x()));
      ArrayList<VehicleSeat> seats = new ArrayList<>();

      for (M939Geometry.Bench bench : benches) {
         double length = 2.0 * bench.half().z();
         int count = (int)Math.floor(length / 0.5 + 1.0E-9);
         double pitch = length / count;

         for (int i = 0; i < count; i++) {
            double z = bench.center().z() + bench.half().z() - pitch * (i + 0.5);
            seats.add(
               VehicleSeat.bench(
                  new Vec3(bench.center().x(), bench.center().y() + bench.half().y() + 0.125, z), VehicleSeat.facingAcross(bench.center().x()), pitch
               )
            );
         }
      }

      return List.copyOf(seats);
   }

   private static List<VehicleSeat> standingSeats() {
      ArrayList<VehicleSeat> seats = new ArrayList<>();

      for (int i = 0; i < 6; i++) {
         seats.add(VehicleSeat.standing(new Vec3(0.0, BED_FLOOR, -0.6 - i * 0.65), 0.0, 0.65));
      }

      return List.copyOf(seats);
   }

   private static List<VehicleSeat> concat(List<VehicleSeat> a, List<VehicleSeat> b) {
      ArrayList<VehicleSeat> all = new ArrayList<>(a);
      all.addAll(b);
      return List.copyOf(all);
   }

   private M939Spec() {
   }

   public static HumveeSpec.Panel panel(String mesh) {
      return PANELS.stream().filter(p -> p.mesh().equals(mesh)).findFirst().orElseThrow();
   }

   public static WheeledVehicleDefinition definition(String id) {
      WheeledVehicleDefinition base = M939Spec.Template.BASE;
      return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
   }

   public static List<RigidPart> panelParts(HumveeSpec.Panel panel) {
      return CubeVehicleBuilder.panelParts(M939Spec.Geometry.CUBES, panel);
   }

   public static List<ShapeChild> hullShapes() {
      return CubeVehicleBuilder.hullShapes(M939Spec.Geometry.CUBES);
   }

   public static int solidCount() {
      return M939Spec.Geometry.CUBES.size();
   }

   private static String category(CubeVehicleBuilder.Cube c) {
      if (c.id().startsWith("group5")) {
         return "axles";
      } else {
         double y = c.center().y();
         double z = c.center().z();
         return y < 1.7450103824999998 ? "frame" : (z > 2.30024095875 ? "front" : (z > 1.1104611524999999 ? "cabin" : "bed"));
      }
   }

   private static WheeledVehicleDefinition build(String id) {
      List<RigidPart> machinery = List.of(
         box("engine", 700.0, ENGINE_CENTER, ENGINE_HALF),
         box("transmission", 280.0, TRANSMISSION_CENTER, TRANSMISSION_HALF),
         box("transfer-case", 180.0, TRANSFER_CENTER, TRANSFER_HALF),
         box("fuel-fluids", 230.0, FUEL_CENTER, FUEL_HALF),
         box("cooling-battery", 150.0, COOLING_CENTER, COOLING_HALF)
      );
      ArrayList<CubeVehicleBuilder.WheelSite> sites = new ArrayList<>();

      for (int axle = 0; axle < 3; axle++) {
         for (int x : new int[]{1, -1}) {
            sites.add(new CubeVehicleBuilder.WheelSite(wheelId(axle, x), new Vec3(x * HUB_X, HUB_Y, axleZ(axle))));
         }
      }

      return CubeVehicleBuilder.build(
         id,
         new CubeVehicleBuilder.Layout(
            M939Spec.Geometry.CUBES,
            M939Spec::category,
            Map.of("frame", 1500.0, "axles", 1550.0, "front", 600.0, "cabin", 900.0, "bed", 1700.0),
            machinery,
            PANELS,
            sites,
            RADIUS,
            WIDTH,
            160.0,
            40.0,
            40.0,
            9500.0,
            TARGET_CG,
            0.48,
            -0.0507639384,
            -0.30458363039999997,
            0.15229181519999999,
            200000.0,
            150000.0,
            0.85,
            ACKERMANN,
            MAX_KNUCKLE_ANGLE,
            new HingeServoSettings(400000.0, 3000.0, 5000.0),
            TireSpec.truck()
         )
      );
   }

   public static double axleZ(int axle) {
      return axle == 0 ? FRONT_Z : (axle == 1 ? MID_Z : REAR_Z);
   }

   public static String wheelId(int axle, int side) {
      return (side > 0 ? "left" : "right") + (axle == 0 ? "-front" : (axle == 1 ? "-mid" : "-rear"));
   }

   private static RigidPart box(String id, double mass, Vec3 p, Vec3 half) {
      return CubeVehicleBuilder.box(id, mass, p, half);
   }

   private static final class Geometry {
      static final List<CubeVehicleBuilder.Cube> CUBES = M939Geometry.solids()
         .stream()
         .map(c -> new CubeVehicleBuilder.Cube(c.mesh(), c.id(), c.center(), c.half(), c.rotation()))
         .toList();
   }

   private static final class Template {
      static final WheeledVehicleDefinition BASE = M939Spec.build("builtin/m939-template");
   }
}
