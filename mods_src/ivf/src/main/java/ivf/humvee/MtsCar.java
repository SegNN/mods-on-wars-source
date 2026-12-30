package ivf.humvee;

import ivf.physics.body.RigidPart;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.AckermannSteering;
import ivf.physics.vehicle.TireSpec;
import ivf.physics.vehicle.WheelMount;
import ivf.physics.vehicle.WheeledVehicleDefinition;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

final class MtsCar implements CubeVehicle {
   static final String WHEEL_MODEL = "ivf:objmodels/mts/wheellarge.obj";
   static final double WHEEL_MODEL_RADIUS = 0.48685;
   static final String SEATS_TEXTURE = "ivf:textures/mts/carseat_black.png";
   private final String name;
   private final String model;
   private final String texture;
   private final String seatsModel;
   private double wheelScale;
   private String wheelModel = "ivf:objmodels/mts/wheellarge.obj";
   private String[] seatDoors;
   private final double curbMass;
   private final List<CubeVehicleBuilder.Cube> cubes;
   private final List<VehicleSeat> seats;
   private final List<HumveeSpec.Panel> panels;
   private final Vec3 targetCg;
   private final Vec3 enginePoint;
   private final Vec3 bodyMin;
   private final Vec3 bodyMax;
   private final Supplier<VehicleProfile> profile;
   private final Supplier<HumveeSteeringVisual.Spec> steering;
   private final Function<String, WheeledVehicleDefinition> factory;
   private final MtsCar.Skin skin;
   private final double seatHalfWidth;
   private WheeledVehicleDefinition template;
   private Vec3 eyeShift = Vec3.ZERO;
   private double[] cargo;
   private boolean aisle;

   static List<CubeVehicleBuilder.Cube> cubes(List<MtsGeometry.Solid> solids) {
      return solids.stream().map(MtsGeometry.Solid::cube).toList();
   }

   static WheeledVehicleDefinition build(
      String id,
      List<CubeVehicleBuilder.Cube> cubes,
      Function<CubeVehicleBuilder.Cube, String> category,
      Map<String, Double> categoryMasses,
      List<RigidPart> machinery,
      List<HumveeSpec.Panel> panels,
      List<MtsGeometry.Wheel> wheels,
      MtsCar.Chassis c
   ) {
      ArrayList<CubeVehicleBuilder.WheelSite> sites = new ArrayList<>();

      for (MtsGeometry.Wheel w : wheels) {
         sites.add(new CubeVehicleBuilder.WheelSite(w.id(), w.hub()));
      }

      WheeledVehicleDefinition built = CubeVehicleBuilder.build(
         id,
         new CubeVehicleBuilder.Layout(
            cubes,
            category,
            categoryMasses,
            machinery,
            panels,
            sites,
            c.radius(),
            c.width(),
            c.wheelMass(),
            c.carriageMass(),
            c.knuckleMass(),
            c.curbMass(),
            c.targetCg(),
            c.frontShare(),
            c.restTravel(),
            c.minTravel(),
            c.maxTravel(),
            c.frontSpring(),
            c.rearSpring(),
            c.dampingRatio(),
            c.ackermann(),
            c.maxKnuckle(),
            c.servo(),
            TireSpec.truck()
         )
      );
      if (c.frontCorneringStiffness() <= 0.0) {
         return built;
      } else {
         TireSpec base = TireSpec.truck();
         TireSpec front = new TireSpec(
            base.peakFriction(),
            base.slideRatio(),
            c.frontCorneringStiffness(),
            base.longitudinalStiffness(),
            base.rollingResistance(),
            base.bodyFriction(),
            base.speedFriction()
         );
         List<WheelMount> tuned = built.wheels().stream().map(w -> w.steering() != null ? w.withTire(front) : w).toList();
         return new WheeledVehicleDefinition(id, built.fixedParts(), tuned, built.friction(), built.restitution(), built.steering());
      }
   }

   MtsCar(
      String name,
      String model,
      String texture,
      String seatsModel,
      double wheelRadius,
      List<CubeVehicleBuilder.Cube> cubes,
      List<VehicleSeat> seats,
      List<HumveeSpec.Panel> panels,
      double curbMass,
      Vec3 targetCg,
      Vec3 enginePoint,
      Vec3 bodyMin,
      Vec3 bodyMax,
      Supplier<VehicleProfile> profile,
      Supplier<HumveeSteeringVisual.Spec> steering,
      Function<String, WheeledVehicleDefinition> factory,
      MtsCar.Skin skin
   ) {
      this.name = name;
      this.model = model;
      this.texture = texture;
      this.seatsModel = seatsModel;
      this.wheelScale = wheelRadius / 0.48685;
      this.cubes = cubes;
      this.seats = seats;
      this.panels = panels;
      this.curbMass = curbMass;
      this.targetCg = targetCg;
      this.enginePoint = enginePoint;
      this.bodyMin = bodyMin;
      this.bodyMax = bodyMax;
      this.profile = profile;
      this.steering = steering;
      this.factory = factory;
      this.skin = skin;
      this.seatHalfWidth = 0.22;
   }

   @Override
   public String displayName() {
      return this.name;
   }

   @Override
   public String model() {
      return this.model;
   }

   @Override
   public String texture() {
      return this.texture;
   }

   @Override
   public List<VehicleSeat> seatSpecs() {
      return this.seats;
   }

   @Override
   public List<HumveeSpec.Panel> panels() {
      return this.panels;
   }

   @Override
   public double curbMass() {
      return this.curbMass;
   }

   @Override
   public Vec3 targetCg() {
      return this.targetCg;
   }

   @Override
   public VehicleProfile profile() {
      return this.profile.get();
   }

   @Override
   public Vec3 enginePoint() {
      return this.enginePoint;
   }

   @Override
   public Vec3 bodyMin() {
      return this.bodyMin;
   }

   @Override
   public Vec3 bodyMax() {
      return this.bodyMax;
   }

   @Override
   public synchronized WheeledVehicleDefinition definition(String id) {
      if (this.template == null) {
         this.template = this.factory.apply("builtin/" + this.name.toLowerCase(Locale.ROOT).replace(' ', '-') + "-template");
      }

      return new WheeledVehicleDefinition(
         id, this.template.fixedParts(), this.template.wheels(), this.template.friction(), this.template.restitution(), this.template.steering()
      );
   }

   @Override
   public List<RigidPart> panelParts(HumveeSpec.Panel panel) {
      return CubeVehicleBuilder.panelParts(this.cubes, panel);
   }

   @Override
   public List<ShapeChild> hullShapes() {
      return CubeVehicleBuilder.hullShapes(this.cubes);
   }

   @Override
   public double seatHalfWidth() {
      return this.seatHalfWidth;
   }

   @Override
   public String seatPanel(int seat) {
      if (this.seatDoors != null) {
         return this.seatDoors[seat];
      } else {
         return this.panels.isEmpty() ? null : (this.seats.get(seat).anchor().x() > 0.0 ? "door_left" : "door_right");
      }
   }

   @Override
   public int dismountSide(int seat) {
      return this.seats.get(seat).anchor().x() >= 0.0 ? 1 : -1;
   }

   @Override
   public double dismountZ(int seat) {
      String door = this.seatPanel(seat);
      return door == null
         ? this.seats.get(seat).anchor().z()
         : CubeVehicleBuilder.cubes(door, this.cubes).stream().mapToDouble(c -> c.center().z()).average().orElse(this.seats.get(seat).anchor().z());
   }

   @Override
   public HumveeSteeringVisual.Spec steering() {
      return this.steering.get();
   }

   @Override
   public double thickness(boolean panel, Vec3 local) {
      return local.y() < this.skin.frameTop() ? this.skin.frameMm() : this.skin.bodyMm();
   }

   @Override
   public boolean glass(Vec3 local) {
      return this.skin.glass().test(local);
   }

   @Override
   public int solidCount() {
      return this.cubes.size();
   }

   @Override
   public String wheelModel() {
      return this.wheelModel;
   }

   @Override
   public double wheelScale() {
      return this.wheelScale;
   }

   @Override
   public String extraModel() {
      return this.seatsModel;
   }

   @Override
   public String extraTexture() {
      return this.seatsModel == null ? null : "ivf:textures/mts/carseat_black.png";
   }

   MtsCar eyeShift(Vec3 shift) {
      this.eyeShift = shift;
      return this;
   }

   MtsCar ownWheel(String model) {
      this.wheelModel = model;
      this.wheelScale = 1.0;
      return this;
   }

   MtsCar cargoBed(double floorY, double frontZ, double rearZ, double halfWidth) {
      this.cargo = new double[]{floorY, frontZ, rearZ, halfWidth};
      return this;
   }

   @Override
   public double[] cargoBed() {
      return this.cargo == null ? null : (double[])this.cargo.clone();
   }

   MtsCar seatDoors(String... byIndex) {
      if (byIndex.length != this.seats.size()) {
         throw new IllegalArgumentException("Seat doors");
      } else {
         this.seatDoors = (String[])byIndex.clone();
         return this;
      }
   }

   @Override
   public Vec3 eyeShift(int seat) {
      return this.eyeShift;
   }

   MtsCar aisleSeats() {
      this.aisle = true;
      return this;
   }

   @Override
   public boolean aisle() {
      return this.aisle;
   }

   record Chassis(
      double radius,
      double width,
      double wheelMass,
      double carriageMass,
      double knuckleMass,
      double curbMass,
      Vec3 targetCg,
      double frontShare,
      double restTravel,
      double minTravel,
      double maxTravel,
      double frontSpring,
      double rearSpring,
      double dampingRatio,
      AckermannSteering ackermann,
      double maxKnuckle,
      HingeServoSettings servo,
      double frontCorneringStiffness
   ) {
   }

   record Skin(double frameTop, double frameMm, double bodyMm, Predicate<Vec3> glass) {
   }
}
