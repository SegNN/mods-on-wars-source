package ivf.physics.vehicle;

import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.body.RigidPart;
import ivf.physics.constraint.HingeDefinition;
import ivf.physics.constraint.SliderDefinition;
import ivf.physics.constraint.SuspensionDefinition;
import ivf.physics.force.AxialSpring;
import ivf.physics.force.HingeServo;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.ForceGenerator;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class WheeledVehicle implements AutoCloseable {
   private final PhysicsWorld world;
   private final BodyHandle chassis;
   private List<WheeledVehicle.Wheel> wheels;
   private final List<BodyHandle> ownedBodies;
   private final List<String> ownedJoints;
   private final long spawnStep;
   private final AckermannSteering steeringGeometry;
   private final List<WheeledVehicle.DriveMotor> drives = new ArrayList<>();
   private TireForces tires;
   private Differential[] axleDifferentials;
   private final int[][] axles;
   private final List<ForceGenerator> antiRollBars = new ArrayList<>();
   private final List<LooseWheelResistance> looseWheels = new ArrayList<>();
   private double requestedDrive;
   private LedgeAssist ledges;
   private final ForceGenerator forces = this::applyForces;
   private static final long NEVER = Long.MIN_VALUE;
   private long quietSince = Long.MIN_VALUE;
   private boolean driven;
   private static final double RESTING_DEADBAND = 5.0E-4;
   private static final double SLEEPING_DEADBAND = 0.02;
   private double awakeCommand = Double.NaN;
   private double brakeFixed = Double.NaN;
   private double brakePedal = Double.NaN;
   private final double[] wheelBrake;
   private final Map<String, WheeledVehicle.SteeringHold> steeringHolds = new HashMap<>();
   private boolean closed;
   private boolean compacted;
   private boolean restingPrecision;
   private double suspensionDampingScale = 1.0;
   public static final double FLAT_TYRE_DROP = 0.25;
   private final Map<String, Double> flatDrop = new HashMap<>();
   private int restingVelocityIterations;
   private int restingPositionIterations;
   private final Set<String> detached = new HashSet<>();
   private double[] driveShares;
   private static final double DEAD_ZONE = 0.0015;
   private double steerCommand;
   private boolean driverBraking;
   private double tractionLimit = 1.0;
   private double steeringLimit = Double.NaN;
   private boolean steeringSettled;

   private void applyForces(PhysicsWorld world) {
      if (this.driven) {
         for (WheeledVehicle.DriveMotor motor : this.drives) {
            motor.apply(world);
         }
      }

      if (!this.antiRollBars.isEmpty() && (this.quietSince == Long.MIN_VALUE || !world.allQuietSince((int)this.quietSince))) {
         int wakes = world.wakes();
         this.quietSince = !world.sleeping(this.chassis) && !this.held() ? Long.MIN_VALUE : wakes;

         for (ForceGenerator bar : this.antiRollBars) {
            bar.apply(world);
         }
      }
   }

   private boolean held() {
      if (!this.world.frozen(this.chassis)) {
         return false;
      } else {
         for (WheeledVehicle.Wheel wheel : this.wheels) {
            if (this.attached(wheel) && !this.world.frozen(wheel.body())) {
               return false;
            }
         }

         return true;
      }
   }

   private void drivesSet() {
      this.driven = false;

      for (WheeledVehicle.DriveMotor motor : this.drives) {
         this.driven = this.driven | (motor.enabled && motor.torque != 0.0);
      }
   }

   public void setSuspensionDampingScale(double scale) {
      this.requireOpen();
      if (Double.isFinite(scale) && !(scale <= 0.0) && !(scale > 2.0)) {
         if (scale != this.suspensionDampingScale) {
            for (WheeledVehicle.Wheel wheel : this.wheels) {
               if (this.attached(wheel)) {
                  WheelMount mount = wheel.definition();
                  this.world.setSuspensionSpring(this.suspensionJoint(wheel), this.restOffsetOf(wheel), mount.springRate(), mount.damping() * scale);
               }
            }

            this.suspensionDampingScale = scale;
            if (this.tires != null) {
               this.tires.dampingScale(scale);
            }
         }
      } else {
         throw new IllegalArgumentException("Damper scale");
      }
   }

   private String suspensionJoint(WheeledVehicle.Wheel wheel) {
      return wheel.steering() == null ? wheel.joint() : (this.compacted ? wheel.steering().kingpin().id() : wheel.body().id() + "/slide");
   }

   private double restOffsetOf(WheeledVehicle.Wheel wheel) {
      return wheel.definition().restOffset() + this.flatDrop.getOrDefault(wheel.definition().id(), 0.0);
   }

   public double flatDrop(WheeledVehicle.Wheel wheel) {
      this.requireOwn(wheel);
      return this.flatDrop.getOrDefault(wheel.definition().id(), 0.0);
   }

   public double suspensionDampingScale() {
      this.requireOpen();
      return this.suspensionDampingScale;
   }

   public void setRestingPrecision(boolean enabled) {
      this.setRestingPrecision(enabled, 96, 48);
   }

   public void setRestingPrecision(boolean enabled, int velocityIterations, int positionIterations) {
      this.requireOpen();
      if (velocityIterations >= 1 && positionIterations >= 1) {
         if (this.restingPrecision != enabled
            || enabled && (this.restingVelocityIterations != velocityIterations || this.restingPositionIterations != positionIterations)) {
            this.restingPrecision = enabled;
            this.restingVelocityIterations = velocityIterations;
            this.restingPositionIterations = positionIterations;

            for (WheeledVehicle.Wheel wheel : this.wheels) {
               if (this.attached(wheel)) {
                  SteeringMount steering = wheel.definition().steering();
                  int velocity = enabled ? velocityIterations : (steering == null ? 0 : steering.velocityIterations());
                  int position = enabled ? positionIterations : (steering == null ? 0 : steering.positionIterations());
                  this.world.setJointIterations(wheel.joint(), velocity, position);
                  if (wheel.steering() != null) {
                     this.world.setJointIterations(wheel.steering().kingpin().id(), velocity, position);
                     if (!this.compacted) {
                        this.world.setJointIterations(wheel.body().id() + "/slide", velocity, position);
                     }
                  }
               }
            }
         }
      } else {
         throw new IllegalArgumentException("Resting solver iterations");
      }
   }

   public boolean restingPrecision() {
      this.requireOpen();
      return this.restingPrecision;
   }

   public boolean attached(WheeledVehicle.Wheel wheel) {
      return !this.detached.contains(wheel.definition().id());
   }

   public void punctureWheel(WheeledVehicle.Wheel wheel) {
      this.requireOwn(wheel);
      if (this.tires != null) {
         this.tires.puncture(this.wheels.indexOf(wheel));
      }

      WheelMount mount = wheel.definition();
      if (this.attached(wheel) && !this.flatDrop.containsKey(mount.id())) {
         double drop = Math.max(0.0, Math.min(0.25 * mount.radius(), mount.maxTravel() - mount.restOffset()));
         this.flatDrop.put(mount.id(), drop);
         if (drop > 0.0) {
            this.world
               .setSuspensionSpring(this.suspensionJoint(wheel), this.restOffsetOf(wheel), mount.springRate(), mount.damping() * this.suspensionDampingScale);
            this.world.activate(List.of(this.chassis));
         }
      }
   }

   public void detachWheel(WheeledVehicle.Wheel wheel) {
      this.requireOwn(wheel);
      if (this.detached.add(wheel.definition().id())) {
         if (this.ledges != null) {
            this.ledges.close();
            this.ledges = null;
            // Obstacle assistance must never survive the loss of its controller.
            for (DriveMotor motor : this.drives) motor.boost = 1.0;
         }

         int index = this.wheels.indexOf(wheel);
         this.drives.get(index).torque = 0.0;
         this.drives.get(index).enabled = false;
         if (this.ownedJoints.remove(wheel.joint())) {
            this.world.removeJoint(wheel.joint());
         }

         String guide = wheel.body().id() + "/hub-guide";
         if (this.ownedJoints.remove(guide)) {
            this.world.removeJoint(guide);
         }

         this.world.removeGenerator(wheel.spring());
         if (this.tires != null) {
            this.tires.disable(index);
         }

         this.world.releaseAssemblyMember(wheel.body());
         BodyState pose = this.world.state(wheel.body());
         Vec3 outward = this.world.state(this.chassis).rotation().rotate(Vec3.X).multiply(Math.signum(wheel.definition().hub().x()));
         Vec3 extraction = outward.multiply(wheel.definition().width() + 0.05);
         this.world
            .restoreLoosePose(
               wheel.body(),
               new BodyState(
                  pose.position().add(extraction),
                  pose.rotation(),
                  pose.centerOfMass().add(extraction),
                  pose.linearVelocity().add(outward.multiply(0.25)),
                  pose.angularVelocity(),
                  true
               )
            );
         this.world.setAngularAdvanceLimit(wheel.body(), 2.0);
         this.looseWheels.add(new LooseWheelResistance(this.world, wheel.body(), wheel.definition().radius(), wheel.definition().width()));
      }
   }

   private WheeledVehicle(
      PhysicsWorld world, BodyHandle chassis, List<WheeledVehicle.Wheel> wheels, List<BodyHandle> bodies, List<String> joints, AckermannSteering geometry
   ) {
      this.world = world;
      this.chassis = chassis;
      this.wheels = List.copyOf(wheels);
      this.ownedBodies = List.copyOf(bodies);
      this.ownedJoints = new ArrayList<>(joints);
      this.steeringGeometry = geometry;
      this.wheelBrake = new double[this.wheels.size()];
      Arrays.fill(this.wheelBrake, Double.NaN);
      this.axles = groupAxles(this.wheels);
      this.spawnStep = world.stepIndex();

      for (WheeledVehicle.Wheel wheel : this.wheels) {
         WheeledVehicle.DriveMotor motor = new WheeledVehicle.DriveMotor(wheel.steering() == null ? chassis : wheel.steering().knuckle(), wheel.body());
         this.drives.add(motor);
      }

      world.addGenerator(this.forces);
      if (this.wheels.stream().anyMatch(w -> w.definition().tire() != null)) {
         this.tires = new TireForces(world, chassis, this.wheels, this.ownedBodies, this::brakeTorque);
      }
   }

   public void ignoreForGroundProbe(Collection<BodyHandle> more) {
      this.requireOpen();
      if (this.tires != null) {
         this.tires.ignore(more);
      }
   }

   public boolean hasTireModel() {
      this.requireOpen();
      return this.tires != null;
   }

   public double normalLoad(WheeledVehicle.Wheel wheel) {
      this.requireOwn(wheel);
      return TireForces.load(
         wheel,
         this.world.state(this.chassis),
         this.world.state(wheel.body()),
         this.world.definition(wheel.body()).mass().mass(),
         this.world.config().gravity().length(),
         this.suspensionDampingScale
      );
   }

   public static WheeledVehicle spawn(PhysicsWorld world, WheeledVehicleDefinition definition, Vec3 origin, Quat rotation, Vec3 velocity, Vec3 angularVelocity) {
      return spawn(world, definition, origin, rotation, velocity, angularVelocity, false);
   }

   public static WheeledVehicle spawn(
      PhysicsWorld world, WheeledVehicleDefinition definition, Vec3 origin, Quat rotation, Vec3 velocity, Vec3 angularVelocity, boolean alignSteeredHubs
   ) {
      BodyDefinition chassisDefinition = BodyDefinition.assembled(
         definition.id() + "/chassis", definition.fixedParts(), origin, rotation, velocity, angularVelocity, definition.friction(), definition.restitution()
      );
      ArrayList<String> ids = new ArrayList<>();
      ids.add(chassisDefinition.id());

      for (WheelMount wheel : definition.wheels()) {
         String id = definition.id() + "/wheel/" + wheel.id();
         ids.add(id);
         if (wheel.steering() != null) {
            ids.add(id + "/carriage");
            ids.add(id + "/knuckle");
         }
      }

      for (String id : ids) {
         if (world.containsBody(id)) {
            throw new IllegalArgumentException("Existing vehicle body: " + id);
         }
      }

      List<BodyHandle> bodies = new ArrayList<>();
      List<String> joints = new ArrayList<>();

      try {
         BodyHandle chassis = world.addBody(chassisDefinition);
         bodies.add(chassis);
         List<WheeledVehicle.Wheel> wheels = new ArrayList<>();
         Vec3 chassisCom = world.state(chassis).centerOfMass();
         Quat tireRotation = Quat.axisAngle(Vec3.Z, Math.PI / 2);

         for (WheelMount mount : definition.wheels()) {
            String idx = definition.id() + "/wheel/" + mount.id();
            String joint = idx + "/mount";
            double shoulder = mount.crownRadius() > 0.0 ? mount.crownRadius() : Math.min(0.025, Math.min(mount.radius(), mount.width() / 2.0) * 0.15);
            RigidPart part = new RigidPart("tire", new ShapeSpec.Cylinder(mount.radius(), mount.width() / 2.0, shoulder), mount.mass(), Vec3.ZERO, tireRotation);
            Vec3 hub = origin.add(rotation.rotate(mount.hub()));
            double bodyFriction = mount.tire() == null ? mount.friction() : mount.tire().bodyFriction();
            BodyHandle wheelx = world.addBody(
               movingPart(idx, List.of(part), hub, rotation, velocity, angularVelocity, chassisCom, bodyFriction, mount.restitution())
            );
            bodies.add(wheelx);
            BodyHandle springBody = wheelx;
            WheeledVehicle.SteeredAxle steered = null;
            if (mount.steering() == null) {
               world.addSuspension(new SuspensionDefinition(joint, chassis, wheelx, mount.hub(), Vec3.ZERO, mount.minTravel(), mount.maxTravel()));
               joints.add(joint);
            } else {
               SteeringMount steering = mount.steering();
               BodyHandle carriage = world.addBody(
                  movingPart(
                     idx + "/carriage",
                     steering.carriageParts(),
                     hub,
                     rotation,
                     velocity,
                     angularVelocity,
                     chassisCom,
                     definition.friction(),
                     definition.restitution()
                  )
               );
               bodies.add(carriage);
               BodyHandle knuckle = world.addBody(
                  movingPart(
                     idx + "/knuckle",
                     steering.knuckleParts(),
                     hub,
                     rotation,
                     velocity,
                     angularVelocity,
                     chassisCom,
                     definition.friction(),
                     definition.restitution()
                  )
               );
               bodies.add(knuckle);
               world.setContinuousCollision(carriage, false);
               world.setContinuousCollision(knuckle, false);
               String slide = idx + "/slide";
               String kingpinId = idx + "/kingpin";
               world.addSlider(new SliderDefinition(slide, chassis, carriage, mount.hub(), Vec3.ZERO, Vec3.Y, Vec3.Y, mount.minTravel(), mount.maxTravel()));
               joints.add(slide);
               HingeDefinition kingpin = new HingeDefinition(
                  kingpinId, carriage, knuckle, Vec3.ZERO, Vec3.ZERO, Vec3.Y, Vec3.Y, -steering.maximumAngle(), steering.maximumAngle(), 0.0
               );
               world.addHinge(kingpin);
               joints.add(kingpinId);
               world.addHinge(new HingeDefinition(joint, knuckle, wheelx, Vec3.ZERO, Vec3.ZERO, Vec3.X, Vec3.X, -Math.PI, Math.PI, 0.0));
               joints.add(joint);

               for (String constraint : List.of(slide, kingpinId, joint)) {
                  world.setJointIterations(constraint, steering.velocityIterations(), steering.positionIterations());
               }

               HingeServo servo = new HingeServo(kingpin, steering.servo(), 0.0);
               world.setHingeServo(servo);
               springBody = carriage;
               steered = new WheeledVehicle.SteeredAxle(carriage, knuckle, kingpin);
               if (alignSteeredHubs) {
                  String guide = idx + "/hub-guide";
                  world.addSuspensionGuide(new SuspensionDefinition(guide, chassis, wheelx, mount.hub(), Vec3.ZERO, mount.minTravel(), mount.maxTravel()));
                  joints.add(guide);
               }
            }

            AxialSpring spring = new AxialSpring(chassis, springBody, mount.hub(), Vec3.ZERO, Vec3.Y, mount.restOffset(), mount.springRate(), mount.damping());
            world.setSuspensionSpring(steered == null ? joint : idx + "/slide", mount.restOffset(), mount.springRate(), mount.damping());
            wheels.add(new WheeledVehicle.Wheel(mount, wheelx, joint, spring, steered));
         }

         return new WheeledVehicle(world, chassis, wheels, bodies, joints, definition.steering());
      } catch (Error | RuntimeException var37) {
         try {
            for (String joint : joints) {
               world.removeJoint(joint);
            }

            for (int i = bodies.size() - 1; i >= 0; i--) {
               world.removeBody(bodies.get(i));
            }
         } catch (RuntimeException var36) {
            var37.addSuppressed(var36);
         }

         throw var37;
      }
   }

   private static BodyDefinition movingPart(
      String id, List<RigidPart> parts, Vec3 position, Quat rotation, Vec3 velocity, Vec3 omega, Vec3 chassisCom, double friction, double restitution
   ) {
      BodyDefinition d = BodyDefinition.assembled(id, parts, position, rotation, Vec3.ZERO, omega, friction, restitution);
      Vec3 com = position.add(rotation.rotate(d.mass().center()));
      return new BodyDefinition(id, d.shapes(), d.mass(), position, rotation, velocity.add(omega.cross(com.subtract(chassisCom))), omega, friction, restitution);
   }

   public BodyHandle chassis() {
      this.requireOpen();
      return this.chassis;
   }

   public List<WheeledVehicle.Wheel> wheels() {
      this.requireOpen();
      return this.wheels;
   }

   public List<BodyHandle> bodies() {
      this.requireOpen();
      return this.ownedBodies;
   }

   public void compactSuspension() {
      this.requireOpen();
      if (this.world.stepIndex() != this.spawnStep) {
         throw new IllegalStateException("Choose suspension before first integration");
      } else if (this.compacted) {
         throw new IllegalStateException("Suspension already compacted");
      } else {
         ArrayList<WheeledVehicle.Wheel> converted = new ArrayList<>();

         for (WheeledVehicle.Wheel wheel : this.wheels) {
            WheeledVehicle.SteeredAxle axle = wheel.steering();
            if (axle == null) {
               converted.add(wheel);
            } else {
               String base = wheel.body().id();
               String slide = base + "/slide";
               String combined = base + "/suspension-steering";
               if (!this.ownedJoints.contains(slide)) {
                  throw new IllegalStateException("Suspension already compacted");
               }

               this.world.removeJoint(wheel.joint());
               this.ownedJoints.remove(wheel.joint());
               this.world.weldHinge(axle.kingpin().id());
               this.world.removeJoint(slide);
               this.ownedJoints.remove(slide);
               WheelMount mount = wheel.definition();
               SteeringMount steering = mount.steering();
               HingeDefinition kingpin = this.world
                  .addSteeredSuspension(
                     new SuspensionDefinition(combined, this.chassis, axle.carriage(), mount.hub(), Vec3.ZERO, mount.minTravel(), mount.maxTravel()),
                     steering.maximumAngle()
                  );
               this.ownedJoints.add(combined);
               this.world.setSuspensionSpring(combined, this.restOffsetOf(wheel), mount.springRate(), mount.damping() * this.suspensionDampingScale);
               this.world.setHingeServo(new HingeServo(kingpin, steering.servo(), 0.0));
               this.world.setJointIterations(combined, steering.velocityIterations(), steering.positionIterations());
               this.world
                  .addHinge(new HingeDefinition(wheel.joint(), axle.carriage(), wheel.body(), Vec3.ZERO, Vec3.ZERO, Vec3.X, Vec3.X, -Math.PI, Math.PI, 0.0));
               this.ownedJoints.add(wheel.joint());
               this.world.setJointIterations(wheel.joint(), steering.velocityIterations(), steering.positionIterations());
               converted.add(
                  new WheeledVehicle.Wheel(
                     mount, wheel.body(), wheel.joint(), wheel.spring(), new WheeledVehicle.SteeredAxle(axle.carriage(), axle.knuckle(), kingpin)
                  )
               );
            }
         }

         this.wheels = List.copyOf(converted);
         this.steeringLimit = Double.NaN;
         this.steeringHolds.clear();
         Arrays.fill(this.wheelBrake, Double.NaN);
         this.compacted = true;
      }
   }

   private static int[][] groupAxles(List<WheeledVehicle.Wheel> wheels) {
      ArrayList<Integer> order = new ArrayList<>();

      for (int i = 0; i < wheels.size(); i++) {
         order.add(i);
      }

      order.sort((x, y) -> Double.compare(wheels.get(y).definition().hub().z(), wheels.get(x).definition().hub().z()));
      ArrayList<int[]> result = new ArrayList<>();
      double last = Double.NaN;

      for (int i : order) {
         double z = wheels.get(i).definition().hub().z();
         if (result.isEmpty() || Math.abs(z - last) > 1.0E-6) {
            result.add(new int[]{-1, -1});
            last = z;
         }

         int[] axle = result.get(result.size() - 1);
         if (wheels.get(i).definition().hub().x() < 0.0) {
            axle[0] = i;
         } else {
            axle[1] = i;
         }
      }

      return result.toArray(new int[0][]);
   }

   public int axleCount() {
      return this.axles.length;
   }

   public void drive(double torquePerWheel) {
      this.requireOpen();
      if (!Double.isFinite(torquePerWheel)) {
         throw new IllegalArgumentException("Drive torque");
      } else {
         this.requestedDrive = torquePerWheel;
         this.share(torquePerWheel);
         this.drivesSet();
      }
   }

   private void share(double torquePerWheel) {
      if (this.axleDifferentials == null) {
         if (this.driveShares == null) {
            for (WheeledVehicle.DriveMotor motor : this.drives) {
               motor.torque = torquePerWheel;
            }
         } else {
            for (int axle = 0; axle < this.axles.length; axle++) {
               for (int i : this.axles[axle]) {
                  if (i >= 0) {
                     this.drives.get(i).torque = torquePerWheel * this.driveShares[axle];
                  }
               }
            }
         }
      } else {
         for (int axle = 0; axle < this.axles.length; axle++) {
            Differential differential = this.axleDifferentials[axle];
            int left = this.axles[axle][0];
            int right = this.axles[axle][1];
            double axleTorque = this.driveShares == null ? torquePerWheel : torquePerWheel * this.driveShares[axle];
            if (left >= 0 && right >= 0) {
               if (differential == null) {
                  this.drives.get(left).torque = axleTorque;
                  this.drives.get(right).torque = axleTorque;
               } else {
                  double[] split = differential.split(2.0 * axleTorque, this.grip(left), this.grip(right));
                  this.drives.get(left).torque = split[0];
                  this.drives.get(right).torque = split[1];
               }
            } else {
               for (int ix : this.axles[axle]) {
                  if (ix >= 0) {
                     this.drives.get(ix).torque = axleTorque;
                  }
               }
            }
         }
      }
   }

   public void setAxleDriveShares(double... shares) {
      this.requireOpen();
      if (shares.length != this.axles.length) {
         throw new IllegalArgumentException("One drive share per axle");
      } else {
         boolean all = true;

         for (double s : shares) {
            if (!(s >= 0.0) || !Double.isFinite(s)) {
               throw new IllegalArgumentException("Drive share");
            }

            all &= s == 1.0;
         }

         this.driveShares = all ? null : (double[])shares.clone();
         this.drive(this.requestedDrive);
      }
   }

   public void driveWheels(double... perWheel) {
      this.requireOpen();
      if (perWheel.length != this.drives.size()) {
         throw new IllegalArgumentException("One drive torque per wheel");
      } else {
         double sum = 0.0;

         for (double t : perWheel) {
            if (!Double.isFinite(t)) {
               throw new IllegalArgumentException("Drive torque");
            }

            sum += t;
         }

         this.requestedDrive = sum;

         for (int i = 0; i < perWheel.length; i++) {
            this.drives.get(i).torque = perWheel[i];
         }

         this.drivesSet();
      }
   }

   public void brakeWheel(WheeledVehicle.Wheel wheel, double torque) {
      this.requireOwn(wheel);
      if (Double.isFinite(torque) && !(torque < 0.0)) {
         this.setBrake(this.wheels.indexOf(wheel), torque);
      } else {
         throw new IllegalArgumentException("Brake torque");
      }
   }

   public void setAntiRollBars(double front, double rear) {
      double[] rates = new double[this.axles.length];

      for (int axle = 0; axle < rates.length; axle++) {
         rates[axle] = axle == 0 ? front : rear;
      }

      this.setAntiRollBarsPerAxle(rates);
   }

   public void setAntiRollBarsPerAxle(double[] rates) {
      this.requireOpen();
      if (rates.length != this.axles.length) {
         throw new IllegalArgumentException("One anti-roll rate per axle");
      } else {
         for (double rate : rates) {
            if (!(rate >= 0.0) || !Double.isFinite(rate)) {
               throw new IllegalArgumentException("Anti-roll rate");
            }
         }

         this.antiRollBars.clear();

         for (int axle = 0; axle < this.axles.length; axle++) {
            double ratex = rates[axle];
            if (ratex != 0.0) {
               int left = this.axles[axle][0];
               int right = this.axles[axle][1];
               if (left >= 0 && right >= 0) {
                  WheeledVehicle.AntiRollBar bar = new WheeledVehicle.AntiRollBar(this.chassis, this.wheels.get(left), this.wheels.get(right), ratex);
                  this.antiRollBars.add(bar);
               }
            }
         }

         this.quietSince = Long.MIN_VALUE;
      }
   }

   public void enableLedgeAssist(LedgeAssist.Spec spec, Collection<BodyHandle> owners) {
      this.requireOpen();
      if (this.ledges != null) {
         this.ledges.close();
         this.ledges = null;
      }

      if (spec != null && this.detached.isEmpty()) {
         this.ledges = new LedgeAssist(this.world, this.chassis, () -> this.wheels, owners, spec);
      }
   }

   public void afloat(double surface) {
      if (this.ledges != null) {
         this.ledges.afloat(surface);
      }
   }

   public void updateLedgeAssist() {
      this.updateLedgeAssist(Math.signum(this.requestedDrive));
   }

   public void restLedgeAssist() {
      if (this.ledges != null) {
         this.ledges.rest();
      }
   }

   public void updateLedgeAssist(double driveIntent) {
      this.requireOpen();
      if (!Double.isFinite(driveIntent) || Math.abs(driveIntent) > 1.0) {
         throw new IllegalArgumentException("Drive intent");
      } else if (this.ledges != null) {
         this.ledges.update(driveIntent, this.steerCommand, this.driverBraking);

         for (int i = 0; i < this.drives.size(); i++) {
            this.drives.get(i).boost = this.ledges.driveBoost(i);
         }
      }
   }

   public void setDriverBraking(boolean braking) {
      this.requireOpen();
      this.driverBraking = braking;
   }

   public Optional<LedgeAssist.Lookahead> ledgeLookahead() {
      this.requireOpen();
      return this.ledges == null ? Optional.empty() : this.ledges.lookahead();
   }

   public boolean ledgeClimbing() {
      this.requireOpen();
      return this.ledges != null && this.ledges.active();
   }

   public Vec3 wallRub() {
      this.requireOpen();
      return this.ledges == null ? null : this.ledges.wallRub();
   }

   public boolean ledgeAssistEnabled() {
      this.requireOpen();
      return this.ledges != null;
   }

   public boolean obstacleAhead(Vec3 direction, double reach) {
      this.requireOpen();
      return this.ledges == null || this.ledges.obstacleAhead(direction, reach);
   }

   public String ledgeDebug() {
      this.requireOpen();
      return this.ledges == null ? "no ledge assist" : this.ledges.debug();
   }

   public void setDifferentials(Differential front, Differential rear) {
      this.requireOpen();
      if (front == null && rear == null) {
         this.axleDifferentials = null;
      } else {
         this.axleDifferentials = new Differential[this.axles.length];

         for (int axle = 0; axle < this.axles.length; axle++) {
            this.axleDifferentials[axle] = axle == 0 ? front : rear;
         }
      }

      this.drive(this.requestedDrive);
   }

   public void setDifferentials(List<Differential> perAxle) {
      this.requireOpen();
      if (perAxle.size() != this.axles.length) {
         throw new IllegalArgumentException("One differential per axle");
      } else {
         this.axleDifferentials = perAxle.toArray(new Differential[0]);
         this.drive(this.requestedDrive);
      }
   }

   public void setTractionLimit(double fraction) {
      this.requireOpen();
      if (fraction > 0.0 && fraction <= 1.0) {
         this.tractionLimit = fraction;
         this.drive(this.requestedDrive);
      } else {
         throw new IllegalArgumentException("Traction limit");
      }
   }

   private double grip(int index) {
      return this.tractionLimit * this.peakGrip(index);
   }

   private double peakGrip(int index) {
      if (this.tires != null) {
         double g = this.tires.gripTorque(index);
         if (g >= 0.0) {
            return g;
         }
      }

      WheeledVehicle.Wheel wheel = this.wheels.get(index);
      WheelMount mount = wheel.definition();
      double load = TireForces.load(
         wheel,
         this.world.state(this.chassis),
         this.world.state(wheel.body()),
         this.world.definition(wheel.body()).mass().mass(),
         this.world.config().gravity().length(),
         this.suspensionDampingScale
      );
      return mount.friction() * load * mount.radius();
   }

   public void brake(double maximumTorquePerWheel) {
      this.requireOpen();
      if (Double.isFinite(maximumTorquePerWheel) && !(maximumTorquePerWheel < 0.0)) {
         for (int i = 0; i < this.wheels.size(); i++) {
            this.setBrake(i, maximumTorquePerWheel);
         }
      } else {
         throw new IllegalArgumentException("Brake torque");
      }
   }

   public void brakeByLoad(double fixedTorquePerWheel, double pedalTorque) {
      this.requireOpen();
      if (Double.isFinite(fixedTorquePerWheel) && !(fixedTorquePerWheel < 0.0) && Double.isFinite(pedalTorque) && !(pedalTorque < 0.0)) {
         if (!this.world.sleeping(this.chassis) || fixedTorquePerWheel != this.brakeFixed || pedalTorque != this.brakePedal) {
            this.brakeFixed = fixedTorquePerWheel;
            this.brakePedal = pedalTorque;
            if (pedalTorque == 0.0) {
               this.brake(fixedTorquePerWheel);
            } else {
               BodyState chassisState = this.world.state(this.chassis);
               double gravity = this.world.config().gravity().length();
               double total = 0.0;
               double[] load = new double[this.wheels.size()];

               for (int i = 0; i < this.wheels.size(); i++) {
                  WheeledVehicle.Wheel wheel = this.wheels.get(i);
                  load[i] = TireForces.load(
                     wheel,
                     chassisState,
                     this.world.state(wheel.body()),
                     this.world.definition(wheel.body()).mass().mass(),
                     gravity,
                     this.suspensionDampingScale
                  );
                  total += load[i];
               }

               for (int i = 0; i < this.wheels.size(); i++) {
                  this.setBrake(i, fixedTorquePerWheel + pedalTorque * (total > 0.0 ? load[i] / total : 1.0 / this.wheels.size()));
               }
            }
         }
      } else {
         throw new IllegalArgumentException("Brake torque");
      }
   }

   private void setBrake(int index, double torque) {
      if (!this.attached(this.wheels.get(index))) {
         this.wheelBrake[index] = 0.0;
      } else if (!(Math.abs(this.wheelBrake[index] - torque) < 1.0) || Double.isNaN(this.wheelBrake[index])) {
         WheeledVehicle.Wheel wheel = this.wheels.get(index);
         if (wheel.steering() == null) {
            this.world.setSuspensionBrake(wheel.joint(), torque);
         } else {
            this.world.setHingeBrake(wheel.joint(), torque);
         }

         this.wheelBrake[index] = torque;
      }
   }

   double brakeTorque(WheeledVehicle.Wheel wheel) {
      int index = this.wheels.indexOf(wheel);
      if (index < 0) {
         return 0.0;
      } else {
         return Double.isNaN(this.wheelBrake[index]) ? 0.0 : this.wheelBrake[index];
      }
   }

   public double maximumSteeringAngle() {
      this.requireOpen();
      if (Double.isNaN(this.steeringLimit)) {
         this.steeringLimit = this.steeringLimit();
      }

      return this.steeringLimit;
   }

   private double steeringLimit() {
      double limit = Math.PI / 2;
      if (this.steeringGeometry == null) {
         return 0.0;
      } else {
         for (WheeledVehicle.Wheel wheel : this.wheels) {
            if (wheel.steering() != null) {
               limit = Math.min(
                  limit,
                  this.steeringGeometry
                     .maximumCenterAngle(wheel.definition().hub().x(), wheel.definition().hub().z(), wheel.definition().steering().maximumAngle())
               );
            }
         }

         return Math.nextDown(limit);
      }
   }

   public void steer(double centerAngle) {
      this.requireOpen();
      if (Double.isFinite(centerAngle)) {
         this.steerCommand = centerAngle;
      }

      if (this.steeringGeometry != null && Double.isFinite(centerAngle) && !(Math.abs(centerAngle) > this.maximumSteeringAngle())) {
         boolean asleep = this.world.sleeping(this.chassis);
         if (!asleep) {
            this.awakeCommand = centerAngle;
         }

         double deadband = asleep && centerAngle == this.awakeCommand ? 0.02 : 5.0E-4;
         ArrayList<HingeServo> replacements = new ArrayList<>();
         boolean settled = true;

         for (WheeledVehicle.Wheel wheel : this.wheels) {
            if (wheel.steering() != null) {
               double angle = this.world.hingeAngle(wheel.steering().kingpin().id());
               double target = this.steeringGeometry.angle(centerAngle, wheel.definition().hub().x(), wheel.definition().hub().z());
               SteeringMount mount = wheel.definition().steering();
               double gain = this.compacted ? mount.compactHoldingGain() : mount.holdingGain();
               if (gain > 0.0) {
                  long step = this.world.stepIndex();
                  WheeledVehicle.SteeringHold hold = this.steeringHolds.get(wheel.body().id());
                  double bias = hold == null ? 0.0 : hold.bias();
                  if (hold == null || hold.step() != step) {
                     double error = target - angle;
                     if (!(Math.abs(error) < deadband) || !this.world.sleeping(wheel.steering().knuckle())) {
                        bias += gain * this.world.config().fixedStep() * error;
                        settled = false;
                     }
                  }

                  double limit = mount.servo().maximumTorque() / mount.servo().stiffness();
                  bias = Math.max(
                     Math.max(-limit, wheel.steering().kingpin().minAngle() - target),
                     Math.min(Math.min(limit, wheel.steering().kingpin().maxAngle() - target), bias)
                  );
                  this.steeringHolds.put(wheel.body().id(), new WheeledVehicle.SteeringHold(step, bias));
                  target += bias;
               }

               replacements.add(new HingeServo(wheel.steering().kingpin(), wheel.definition().steering().servo(), target));
            }
         }

         for (HingeServo servo : replacements) {
            this.world.setHingeServo(servo);
         }

         this.steeringSettled = settled;
      } else {
         throw new IllegalArgumentException("Steering command outside vehicle travel");
      }
   }

   public boolean steeringSettled() {
      return this.steeringSettled;
   }

   public double steeringAngle(WheeledVehicle.Wheel wheel) {
      this.requireOwn(wheel);
      return wheel.steering() == null ? 0.0 : this.world.hingeAngle(wheel.steering().kingpin().id());
   }

   public double travel(WheeledVehicle.Wheel wheel) {
      this.requireOwn(wheel);
      BodyState chassisState = this.world.state(this.chassis);
      Vec3 offset = this.world.state(wheel.body()).position().subtract(chassisState.worldPoint(wheel.definition().hub()));
      return offset.dot(chassisState.rotation().rotate(Vec3.Y));
   }

   private void requireOwn(WheeledVehicle.Wheel wheel) {
      this.requireOpen();
      if (!this.wheels.contains(wheel)) {
         throw new IllegalArgumentException("Foreign wheel mount");
      }
   }

   private void requireOpen() {
      if (this.closed) {
         throw new IllegalStateException("Closed vehicle");
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.drive(0.0);
         if (this.ledges != null) {
            this.ledges.close();
            this.ledges = null;
         }

         if (this.tires != null) {
            this.tires.close();
            this.tires = null;
         }

         for (LooseWheelResistance resistance : this.looseWheels) {
            resistance.close();
         }

         this.looseWheels.clear();
         this.world.removeGenerator(this.forces);
         this.antiRollBars.clear();
         this.drives.clear();

         for (WheeledVehicle.Wheel wheel : this.wheels) {
            this.world.removeGenerator(wheel.spring());
         }

         for (String joint : this.ownedJoints) {
            this.world.removeJoint(joint);
         }

         for (int i = this.ownedBodies.size() - 1; i >= 0; i--) {
            this.world.removeBody(this.ownedBodies.get(i));
         }

         this.closed = true;
      }
   }

   private final class AntiRollBar implements ForceGenerator {
      final BodyHandle chassis;
      final WheeledVehicle.Wheel left;
      final WheeledVehicle.Wheel right;
      final double rate;

      AntiRollBar(BodyHandle chassis, WheeledVehicle.Wheel left, WheeledVehicle.Wheel right, double rate) {
         this.chassis = chassis;
         this.left = left;
         this.right = right;
         this.rate = rate;
      }

      @Override
      public void apply(PhysicsWorld world) {
         if (WheeledVehicle.this.attached(this.left) && WheeledVehicle.this.attached(this.right) && !world.sleeping(this.chassis)) {
            BodyState hull = world.state(this.chassis);
            Vec3 up = hull.rotation().rotate(Vec3.Y);
            BodyState l = world.state(this.left.body());
            BodyState r = world.state(this.right.body());
            Vec3 hubLeft = hull.worldPoint(this.left.definition().hub());
            Vec3 hubRight = hull.worldPoint(this.right.definition().hub());
            double difference = l.position().subtract(hubLeft).dot(up) - r.position().subtract(hubRight).dot(up);
            double excess = Math.abs(difference) - 0.0015;
            if (!(excess <= 0.0)) {
               Vec3 force = up.multiply(this.rate * Math.copySign(excess, difference));
               world.addInnerForceAtPoint(this.left.body(), force.multiply(-1.0), l.position());
               world.addInnerForceAtPoint(this.right.body(), force, r.position());
               world.addInnerForceAtPoint(this.chassis, force, hubLeft);
               world.addInnerForceAtPoint(this.chassis, force.multiply(-1.0), hubRight);
            }
         }
      }
   }

   private static final class DriveMotor implements ForceGenerator {
      final BodyHandle reaction;
      final BodyHandle wheel;
      double torque;
      double boost = 1.0;
      boolean enabled = true;

      DriveMotor(BodyHandle reaction, BodyHandle wheel) {
         this.reaction = reaction;
         this.wheel = wheel;
      }

      @Override
      public void apply(PhysicsWorld world) {
         if (this.torque != 0.0 && this.enabled) {
            Vec3 moment = world.state(this.reaction).rotation().rotate(Vec3.X).multiply(this.torque * this.boost);
            world.addTorque(this.wheel, moment);
            world.addTorque(this.reaction, moment.multiply(-1.0));
         }
      }
   }

   public record SteeredAxle(BodyHandle carriage, BodyHandle knuckle, HingeDefinition kingpin) {
   }

   private record SteeringHold(long step, double bias) {
   }

   public record Wheel(WheelMount definition, BodyHandle body, String joint, AxialSpring spring, WheeledVehicle.SteeredAxle steering) {
      public Wheel(WheelMount definition, BodyHandle body, String joint, AxialSpring spring) {
         this(definition, body, joint, spring, null);
      }
   }
}
