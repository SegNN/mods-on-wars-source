package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.AckermannSteering;
import ivf.physics.vehicle.LedgeAssist;
import ivf.physics.vehicle.SteeringMount;
import ivf.physics.vehicle.TireSpec;
import ivf.physics.vehicle.WheelMount;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.ArrayList;
import java.util.List;

public final class PitBikeSpec {
   public static final double CURB_MASS = 75.0;
   public static final double RIDER_MASS = 75.0;
   public static final double RADIUS = PitBikeGeometry.WHEELS.get(0).radius();
   public static final double WIDTH = PitBikeGeometry.WHEELS.get(0).width();
   public static final double CONTACT_WIDTH = 0.03;
   public static final double CROWN = 0.01425;
   public static final double HUB_Y = PitBikeGeometry.WHEELS.get(0).hub().y();
   public static final double FRONT_Z = PitBikeGeometry.WHEELS.get(0).hub().z();
   public static final double REAR_Z = PitBikeGeometry.WHEELS.get(1).hub().z();
   public static final double WHEELBASE = FRONT_Z - REAR_Z;
   public static final AckermannSteering ACKERMANN = new AckermannSteering(REAR_Z, WHEELBASE);
   public static final double MAX_STEER = 0.6;
   public static final Vec3 STEERING_PIVOT = PitBikeGeometry.STEERING_PIVOT;
   public static final Vec3 STEERING_AXIS = PitBikeGeometry.STEERING_AXIS;
   public static final Vec3 SWINGARM_PIVOT = PitBikeGeometry.SWINGARM_PIVOT;
   public static final double RAKE = Math.atan2(-STEERING_AXIS.z(), STEERING_AXIS.y());
   public static final double SIZE = 1.4625;
   public static final double REST_TRAVEL = 0.0;
   public static final double MIN_TRAVEL = -0.131625;
   public static final double MAX_TRAVEL = 0.131625;
   public static final double ROOT_GROUND = RADIUS - HUB_Y - 0.0;
   public static final double DAMPING_RATIO = 0.6;
   public static final double FRONT_FREQUENCY = 2.0;
   public static final double REAR_FREQUENCY = 2.2;
   public static final double FRONT_WHEEL_MASS = 4.0;
   public static final double REAR_WHEEL_MASS = 6.0;
   public static final double CARRIAGE_MASS = 2.0;
   public static final double KNUCKLE_MASS = 1.0;
   public static final TireSpec TIRE = new TireSpec(1.6, 0.85, 20.0, 18.0, 0.018, 0.9, 0.01);
   public static final double GRIP = Math.sqrt(1.2800000000000002);
   public static final double LEDGE_GRADE = 0.8;
   public static final LedgeAssist.Spec LEDGE = new LedgeAssist.Spec(0.1, 1.4, 2.5, 0.8).asLeaning().asAgile();
   public static final Vec3 SEAT = new Vec3(0.0, PitBikeGeometry.SEAT_FRONT.y() + 0.025, -0.16);
   public static final Vec3 PASSENGER_SEAT = new Vec3(0.0, PitBikeGeometry.SEAT_REAR.y() + 0.025, -0.72);
   public static final Vec3 PASSENGER_PEG_LEFT = new Vec3(0.26, 0.61, -0.52);
   public static final Vec3 RIDER_CG = new Vec3(0.0, PitBikeGeometry.SEAT_FRONT.y() + 0.24, -0.07);
   public static final Vec3 ENGINE_CENTER = new Vec3(0.0, 0.585, 0.0);
   public static final Vec3 ENGINE_HALF = new Vec3(0.055, 0.065, 0.095).multiply(1.4625);
   public static final Vec3 GEARBOX_CENTER = new Vec3(0.0, 0.55575, -0.1755);
   public static final Vec3 GEARBOX_HALF = new Vec3(0.04, 0.035, 0.035).multiply(1.4625);
   public static final Vec3 FUEL_CENTER = PitBikeGeometry.TANK_CENTER;
   public static final Vec3 FUEL_HALF = new Vec3(0.035, 0.06, 0.05).multiply(1.4625);
   public static final Vec3 PLATE = PitBikeGeometry.PLATE;
   public static final Vec3 PLATE_NORMAL = PitBikeGeometry.PLATE_NORMAL;
   public static final Vec3 TAIL = PitBikeGeometry.TAIL;
   public static final Vec3 TAIL_NORMAL = PitBikeGeometry.TAIL_NORMAL;
   public static final Vec3 EXHAUST = PitBikeGeometry.EXHAUST;
   public static final Vec3 EXHAUST_NORMAL = PitBikeGeometry.EXHAUST_NORMAL;
   public static final Vec3 PEG_LEFT = PitBikeGeometry.PEG_LEFT;
   public static final Vec3 GRIP_LEFT = PitBikeGeometry.GRIP_LEFT;
   public static final String MODEL = "ivf:objmodels/pitbike/pitbike.obj";
   public static final String TEXTURE = "ivf:textures/pitbike/pitbike_green.png";
   public static final HumveeSpec.Panel STAND = new HumveeSpec.Panel("stand", PitBikeGeometry.STAND_PIVOT, PitBikeGeometry.STAND_AXIS, 1.75229733, 0.6);
   public static final List<HumveeSpec.Panel> PANELS = List.of(STAND);
   public static final List<VehicleSeat> SEAT_SPECS = List.of(
      new VehicleSeat(SEAT, false, Double.NaN, new Vec3(0.0, 0.15, 0.02), new Vec3(0.25, 0.35, 0.16)),
      new VehicleSeat(PASSENGER_SEAT, false, 0.0, new Vec3(0.0, 0.15, 0.0), new Vec3(0.25, 0.35, 0.16))
   );
   public static final HumveeSteeringVisual.Spec STEERING = new HumveeSteeringVisual.Spec(STEERING_PIVOT, STEERING_AXIS, WHEELBASE, 0.6, 0.1909859317102744);
   private static final double STRUCTURE_MASS = 34.0;
   static final CubeVehicle VEHICLE = new CubeVehicle() {
      @Override
      public String displayName() {
         return "Pit bike 125";
      }

      @Override
      public String model() {
         return "ivf:objmodels/pitbike/pitbike.obj";
      }

      @Override
      public String texture() {
         return "ivf:textures/pitbike/pitbike_green.png";
      }

      @Override
      public List<VehicleSeat> seatSpecs() {
         return PitBikeSpec.SEAT_SPECS;
      }

      @Override
      public List<HumveeSpec.Panel> panels() {
         return PitBikeSpec.PANELS;
      }

      @Override
      public List<Integer> boardingSeats(Vec3 local) {
         return List.of(0, 1);
      }

      @Override
      public double curbMass() {
         return 75.0;
      }

      @Override
      public Vec3 targetCg() {
         return PitBikeSpec.centreOfGravity();
      }

      @Override
      public VehicleProfile profile() {
         return VehicleProfile.PITBIKE;
      }

      @Override
      public Vec3 enginePoint() {
         return PitBikeSpec.ENGINE_CENTER;
      }

      @Override
      public Vec3 bodyMin() {
         return PitBikeGeometry.BODY_MIN;
      }

      @Override
      public Vec3 bodyMax() {
         return PitBikeGeometry.BODY_MAX;
      }

      @Override
      public WheeledVehicleDefinition definition(String id) {
         return PitBikeSpec.definition(id);
      }

      @Override
      public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
         return PitBikeSpec.standParts();
      }

      @Override
      public List<ShapeChild> hullShapes() {
         return PitBikeSpec.hullShapes();
      }

      @Override
      public double seatHalfWidth() {
         return 0.25;
      }

      @Override
      public String seatPanel(int seat) {
         return null;
      }

      @Override
      public int dismountSide(int seat) {
         return 1;
      }

      @Override
      public double dismountZ(int seat) {
         return seat == 1 ? PitBikeSpec.PASSENGER_SEAT.z() : PitBikeSpec.SEAT.z();
      }

      @Override
      public HumveeSteeringVisual.Spec steering() {
         return PitBikeSpec.STEERING;
      }

      @Override
      public double thickness(boolean panel, Vec3 local) {
         return local.y() < 0.55 && Math.abs(local.z()) < 0.2 ? 5.0 : 2.0;
      }

      @Override
      public boolean glass(Vec3 local) {
         return false;
      }

      @Override
      public double hullScale() {
         return 5.0;
      }

      @Override
      public int solidCount() {
         return PitBikeSpec.solidCount();
      }

      @Override
      public String steeringMesh() {
         return "fork";
      }
   };

   private PitBikeSpec() {
   }

   public static WheeledVehicleDefinition definition(String id) {
      WheeledVehicleDefinition base = PitBikeSpec.Template.BASE;
      return new WheeledVehicleDefinition(id, base.fixedParts(), base.wheels(), base.friction(), base.restitution(), base.steering());
   }

   public static List<ShapeChild> hullShapes() {
      return PitBikeGeometry.SOLIDS.stream().map(s -> new ShapeChild(s.id(), s.center(), s.rotation(), new ShapeSpec.Box(s.half()))).toList();
   }

   public static int solidCount() {
      return PitBikeGeometry.SOLIDS.size();
   }

   public static double totalMass() {
      return 150.0;
   }

   public static Vec3 centreOfGravity() {
      WheeledVehicleDefinition d = PitBikeSpec.Template.BASE;
      double m = 0.0;
      Vec3 moment = Vec3.ZERO;

      for (RigidPart p : d.fixedParts()) {
         m += p.mass();
         moment = moment.add(p.material().center().multiply(p.mass()));
      }

      for (WheelMount w : d.wheels()) {
         double wm = w.mass()
            + (
               w.steering() == null
                  ? 0.0
                  : w.steering().carriageParts().stream().mapToDouble(RigidPart::mass).sum()
                     + w.steering().knuckleParts().stream().mapToDouble(RigidPart::mass).sum()
            );
         m += wm;
         moment = moment.add(w.hub().multiply(wm));
      }

      return moment.multiply(1.0 / m);
   }

   private static WheeledVehicleDefinition build(String id) {
      ArrayList<RigidPart> parts = new ArrayList<>();
      double volume = PitBikeGeometry.SOLIDS.stream().mapToDouble(sx -> 8.0 * sx.half().x() * sx.half().y() * sx.half().z()).sum();
      double moment = 0.0;
      double second = 0.0;

      for (PitBikeGeometry.Solid s : PitBikeGeometry.SOLIDS) {
         double m = 8.0 * s.half().x() * s.half().y() * s.half().z() / volume;
         moment += m * s.center().x();
         second += m * s.center().x() * s.center().x();
      }

      double lambda = -moment / second;
      double share = 0.0;

      for (PitBikeGeometry.Solid s : PitBikeGeometry.SOLIDS) {
         share += 8.0 * s.half().x() * s.half().y() * s.half().z() / volume * (1.0 + lambda * s.center().x());
      }

      for (PitBikeGeometry.Solid s : PitBikeGeometry.SOLIDS) {
         parts.add(
            new RigidPart(
               s.id(),
               new ShapeSpec.Box(s.half()),
               272.0 * s.half().x() * s.half().y() * s.half().z() / volume * (1.0 + lambda * s.center().x()) / share,
               s.center(),
               s.rotation()
            )
         );
      }

      parts.add(new RigidPart("engine", new ShapeSpec.Box(ENGINE_HALF), 21.0, ENGINE_CENTER, Quat.IDENTITY));
      parts.add(new RigidPart("transmission", new ShapeSpec.Box(GEARBOX_HALF), 3.0, GEARBOX_CENTER, Quat.IDENTITY));
      parts.add(new RigidPart("fuel-fluids", new ShapeSpec.Box(FUEL_HALF), 4.0, FUEL_CENTER, Quat.IDENTITY));
      parts.add(new RigidPart("rider", new ShapeSpec.Sphere(0.03), 75.0, RIDER_CG, Quat.IDENTITY));
      double unsprungFront = 7.0;
      double unsprungRear = 6.0;
      double fixedMass = parts.stream().mapToDouble(RigidPart::mass).sum();
      Vec3 fixedCg = MassProperties.from(parts.stream().map(RigidPart::material).toList()).center();
      double total = fixedMass + unsprungFront + unsprungRear;
      double cgZ = (fixedCg.z() * fixedMass + FRONT_Z * unsprungFront + REAR_Z * unsprungRear) / total;
      double g = 9.80665;
      double frontShare = (cgZ - REAR_Z) / WHEELBASE;
      double sprungFront = total * frontShare - unsprungFront;
      double sprungRear = total * (1.0 - frontShare) - unsprungRear;
      ArrayList<WheelMount> wheels = new ArrayList<>();

      for (PitBikeGeometry.Wheel w : PitBikeGeometry.WHEELS) {
         boolean front = w.hub().z() > 0.0;
         double sprung = front ? sprungFront : sprungRear;
         double frequency = front ? 2.0 : 2.2;
         double rate = sprung * Math.pow((Math.PI * 2) * frequency, 2.0);
         double damping = 1.2 * Math.sqrt(rate * sprung);
         double rest = 0.0 - sprung * g / rate;
         SteeringMount steering = front
            ? new SteeringMount(
               mechanism("carriage", 2.0, 0.055), mechanism("knuckle", 1.0, 0.03), 0.6, new HingeServoSettings(6000.0, 120.0, 600.0), 8, 2, 12.0, 12.0
            )
            : null;
         WheelMount mount = new WheelMount(w.id(), w.hub(), w.radius(), 0.03, front ? 4.0 : 6.0, -0.131625, 0.131625, rate, damping, rest, 0.9, 0.015, steering);
         wheels.add(mount.withTire(TIRE).withCrown(0.01425));
      }

      return new WheeledVehicleDefinition(id, parts, wheels, 0.55, 0.01, ACKERMANN);
   }

   public static List<RigidPart> standParts() {
      double half = 0.276328758;
      double t = 0.0156;
      return List.of(new RigidPart("stand-rod", new ShapeSpec.Box(new Vec3(t, t, half)), STAND.mass(), new Vec3(0.0, 0.0, -half), Quat.IDENTITY));
   }

   private static List<RigidPart> mechanism(String id, double kilograms, double x) {
      return List.of(
         new RigidPart(id + "-left", new ShapeSpec.Box(new Vec3(0.012, 0.03, 0.03)), kilograms / 2.0, new Vec3(x, 0.0, 0.0), Quat.IDENTITY),
         new RigidPart(id + "-right", new ShapeSpec.Box(new Vec3(0.012, 0.03, 0.03)), kilograms / 2.0, new Vec3(-x, 0.0, 0.0), Quat.IDENTITY)
      );
   }

   private static final class Template {
      static final WheeledVehicleDefinition BASE = PitBikeSpec.build("builtin/pitbike-template");
   }
}
