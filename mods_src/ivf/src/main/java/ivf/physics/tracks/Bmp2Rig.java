package ivf.physics.tracks;

import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.body.RigidPart;
import ivf.physics.constraint.HingeDefinition;
import ivf.physics.constraint.SliderDefinition;
import ivf.physics.constraint.SuspensionDefinition;
import ivf.physics.force.HingeServo;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.force.RecoilImpulse;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.LedgeAssist;
import ivf.physics.vehicle.SettleWatch;
import ivf.physics.vehicle.WaterDrag;
import ivf.physics.world.ForceGenerator;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldSnapshot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public final class Bmp2Rig implements AutoCloseable, ForceGenerator {
   private final Bmp2Rig.ChainTuning tuning;
   private final TrackedSpec spec;
   private final TrackedSpec.Gear gear;
   private final TrackedSpec.Drive drive;
   private final double massScale;
   private final double wheelScale;
   private final double yawScale;
   private final List<Bmp2Rig.Hatch> hatches = new ArrayList<>();
   private final double[] hatchTargets;
   private final boolean lightweight;
   private final PhysicsWorld world;
   private final List<BodyHandle> bodies;
   private final List<String> joints = new ArrayList<>();
   private final List<Bmp2Rig.Roller> rollers = new ArrayList<>();
   private final List<Bmp2Rig.Shoe> shoes = new ArrayList<>();
   private final List<ForceGenerator> springs;
   private final BodyHandle hull;
   private final BodyHandle turret;
   private final BodyHandle gun;
   private final BodyHandle barrel;
   private final HingeDefinition yawJoint;
   private final HingeDefinition pitchJoint;
   private final String id;
   private final PhysicsWorld.SliceHook coupling = this::couple;
   private final PhysicsWorld.SliceHook metering = this::meter;
   private final PhysicsWorld.StepHook engagement = this::engage;
   private final boolean[] held;
   private final RecoilImpulse recoil;
   private final PhysicsWorld.GroundProbe ground;
   private ru.front.field.TrackSurface surface;
   public void bindGround(ru.front.field.TrackSurface surface){
      this.surface=surface;
      if(this.tread!=null)this.tread.bindGround(surface);
   }
   private double throttle;
   private double steer;
   private double brake;
   private final double[] lastDriveBrake = new double[]{Double.NaN, Double.NaN};
   private boolean parking = true;
   private boolean running;
   private double yaw;
   private double pitch;
   private int damageMask;
   private final double[] driveRates;
   private static final double CLIMB_HEIGHT = 1.45;
   private static final double CLIMB_GRADE = 1.0;
   private LedgeAssist ledges;
   private final Bmp2Belt belt;
   private final QmpTread tread;
   private double speedLimit = Double.POSITIVE_INFINITY;
   private boolean wheelsLocked;
   private double roadBrake = 40.0;
   private final double[] lastRoadBrakes = new double[]{Double.NaN, Double.NaN};
   private final SettleWatch settled = new SettleWatch();
   private List<BodyHandle> panels;
   static final double BRAKE_STEER_GAIN = 4.0;
   static final double BRAKE_STEER_SPEED = 1.5;
   static final double STEER_YAW_GAIN = 400000.0;
   static final double STEER_TORQUE_LIMIT = 20000.0;
   private double drivePower;
   private double driveWork;
   static final double DRIVE_YAW_GAIN = 9000.0;
   static final double DRIVE_SPEED_GAIN = 1560.0;
   static final double DRIVE_DIFFERENTIAL_LIMIT = 4300.0;
   static final double DRIVE_ASSIST_GAIN = 3000000.0;
   static final double DRIVE_ASSIST_LIMIT = 200000.0;
   static final double DRIVE_ASSIST_INTEGRAL = 1.0E7;
   private double assistIntegral;
   static final double DEAD_TRACK_PULL = 0.35;
   static final double OVERSPEED = 1.3;
   private double wade;
   private final TrackedWater swim;

   public void setClimbAssist(boolean enabled) {
      if (enabled && this.ledges == null) {
         List<LedgeAssist.Support> supports = this.rollers
            .stream()
            .filter(r -> this.gear.road(r.index()))
            .map(
               r -> new LedgeAssist.Support(
                  r.body(), r.anchor(), this.lightweight ? this.spec.contactRadius(r.index()) : r.radius()+2*this.gear.shoeHalfThickness(), 2.0 * this.gear.shoeHalfWidth(), null
               )
            )
            .toList();
         this.ledges = LedgeAssist.tracked(this.world, this.hull, supports, this.bodies, new LedgeAssist.Spec(0.22, 1.45, 2.0, 1.0));
      } else if (!enabled && this.ledges != null) {
         this.ledges.close();
         this.ledges = null;
      }
   }

   public String climbDebug() {
      return this.ledges == null ? "disabled" : this.ledges.debug();
   }

   public boolean climbing() {
      return this.ledges != null && this.ledges.active();
   }

   public Optional<LedgeAssist.Lookahead> ledgeLookahead() {
      return this.ledges == null ? Optional.empty() : this.ledges.lookahead();
   }

   public Bmp2Belt belt() {
      if (this.belt == null) {
         throw new IllegalStateException("The chain has no visual belt");
      } else {
         return this.belt;
      }
   }

   public QmpTread tread() {
      if (this.tread == null) {
         throw new IllegalStateException("The chain has no drawn tread");
      } else {
         return this.tread;
      }
   }

   public void speedLimit(double metersPerSecond) {
      if (!(metersPerSecond > 0.0)) {
         throw new IllegalArgumentException("Speed limit");
      } else {
         this.speedLimit = metersPerSecond;
      }
   }

   public double speedLimit() {
      return this.speedLimit;
   }

   public void damageMask(int value) {
      if ((value & -32) != 0) {
         throw new IllegalArgumentException("Tracked damage mask");
      } else {
         if ((value & 16) != 0 && (this.damageMask & 16) == 0) {
            this.world.disableHingeServo(this.yawJoint.id());
            this.world.setHingeBrake(this.yawJoint.id(), this.spec.turret().yawServo()[2]);
         }

         if ((value & 16) == 0 && (this.damageMask & 16) != 0) {
            this.world.setHingeBrake(this.yawJoint.id(), 0.0);
         }

         if ((value & 8) != 0 && (this.damageMask & 8) == 0) {
            this.world.disableHingeServo(this.pitchJoint.id());
         }

         this.damageMask = value;
      }
   }

   public TrackedSpec spec() {
      return this.spec;
   }

   private Bmp2Rig(
      PhysicsWorld world,
      String id,
      TrackedSpec spec,
      Vec3 origin,
      Quat rotation,
      Vec3 velocity,
      Vec3 omega,
      List<BodyHandle> created,
      List<ForceGenerator> generators,
      List<PhysicsWorld.SliceHook> hooks,
      boolean lightweight,
      Bmp2Rig.ChainTuning tuning
   ) {
      this.swim = new TrackedWater(spec);
      this.tuning = tuning;
      this.lightweight = lightweight;
      this.world = world;
      this.id = id;
      this.spec = spec;
      this.gear = spec.gear();
      this.drive = spec.drive();
      this.bodies = created;
      this.springs = generators;
      if (!lightweight && !this.gear.chain()) {
         throw new IllegalArgumentException("No physical chain for " + spec);
      } else {
         TrackedSpec reference = TrackedSpec.BMP2;
         this.massScale = spec.mass() / 14300.0;
         this.wheelScale = this.massScale * reference.gear().roadWheels() / this.gear.roadWheels() * spec.contactRadius(0) / reference.contactRadius(0);
         this.yawScale = this.massScale * yawArm(spec) / yawArm(reference);
         this.hatchTargets = new double[spec.hatches().size()];
         this.held = new boolean[2 * spec.loop().links().size()];
         this.driveRates = new double[2 * this.gear.wheels()];
         this.belt = lightweight && spec.belt() ? new Bmp2Belt(id) : null;
         this.tread = lightweight ? new QmpTread(id, this.gear.tread()) : null;
         TrackedSpec.Turret t = spec.turret();
         this.hull = this.add(id + "/hull", this.fixedParts("hull", this.hullMass()), origin, rotation, velocity, omega, 0.65);
         this.turret = this.add(
            id + "/turret", this.fixedParts("turret", t.turretMass()), origin.add(rotation.rotate(t.ring())), rotation, velocity, omega, 0.6
         );
         Vec3 gunOrigin = origin.add(rotation.rotate(t.ring().add(t.pivot())));
         this.gun = this.add(
            id + "/gun", spec.parts("gun", t.cradleMesh(), t.cradleMass(), t.pivot().multiply(-1.0)), gunOrigin, rotation, velocity, omega, 0.6
         );
         this.barrel = this.add(
            id + "/barrel", spec.parts("gun", t.barrelMesh(), t.barrelMass(), t.pivot().multiply(-1.0)), gunOrigin, rotation, velocity, omega, 0.6
         );
         String recoilSlide = id + "/recoil-slide";
         world.addSlider(new SliderDefinition(recoilSlide, this.gun, this.barrel, Vec3.ZERO, Vec3.ZERO, Vec3.Z, Vec3.Z, -t.recoilTravel(), 0.002));
         this.joints.add(recoilSlide);
         double barrelScale = t.barrelMass() / 40.0;
         world.setSuspensionSpring(recoilSlide, 0.0, 600000.0 * barrelScale, 6000.0 * barrelScale);
         this.recoil = new RecoilImpulse(world);
         hooks.add(this.recoil);
         this.yawJoint = new HingeDefinition(id + "/yaw", this.hull, this.turret, t.ring(), Vec3.ZERO, Vec3.Y, Vec3.Y, -Math.PI, Math.PI, 0.0);
         this.hinge(this.yawJoint);
         this.pitchJoint = new HingeDefinition(
            id + "/pitch", this.turret, this.gun, t.pivot(), Vec3.ZERO, Vec3.X, Vec3.X, Math.toRadians(-t.elevation()), Math.toRadians(-t.depression()), 0.0
         );
         this.hinge(this.pitchJoint);
         world.excludeBodyContact(this.hull, this.turret);
         world.excludeBodyContact(this.hull, this.gun);
         world.excludeBodyContact(this.turret, this.gun);
         world.excludeBodyContact(this.barrel, this.hull);
         world.excludeBodyContact(this.barrel, this.turret);
         world.excludeBodyContact(this.barrel, this.gun);
         this.aim(0.0, 0.0);
         TrackLoop.Layout layout = spec.loop();
         int sprocket = this.gear.sprocket();
         int idler = this.gear.idler();
         double bendSum = 0.0;

         for (int i = 0; i < layout.links().size(); i++) {
            Vec3 f = layout.links().get(i).rotation().conjugate().multiply(layout.links().get((i + 1) % layout.links().size()).rotation()).rotate(Vec3.Z);
            bendSum += Math.atan2(-f.y(), f.z());
         }

         for (int side = 0; side < 2; side++) {
            double sign = side == 0 ? 1.0 : -1.0;
            double x = sign * this.gear.rollerX();

            for (int index = 0; index < layout.rollers().size(); index++) {
               TrackLoop.Roller roller = layout.rollers().get(index);
               Vec3 anchor = roller.center().add(Vec3.X.multiply(x));
               if (!lightweight && index == idler) {
                  anchor = anchor.add(Vec3.Z.multiply(-tuning.idlerPreload()));
               }

               double width = lightweight ? 2.0 * this.gear.shoeHalfWidth() : (index == sprocket ? 0.31 : 0.182);
               double radius = lightweight ? spec.contactRadius(index) : roller.radius();
               Quat axleRotation = Quat.axisAngle(Vec3.Z, Math.PI / 2);
               Vec3 contactOffset = lightweight ? new Vec3(sign * (this.gear.trackX() - this.gear.rollerX()), 0.0, 0.0) : Vec3.ZERO;
               List<RigidPart> parts = index == sprocket && !lightweight
                  ? List.of(
                     new RigidPart("hub", new ShapeSpec.Cylinder(0.23, 0.09, 0.008), 50.0, Vec3.ZERO, axleRotation),
                     new RigidPart("inner-disc", new ShapeSpec.Cylinder(radius, 0.012, 0.006), 25.0, new Vec3(-0.075, 0.0, 0.0), axleRotation),
                     new RigidPart("outer-disc", new ShapeSpec.Cylinder(radius, 0.012, 0.006), 25.0, new Vec3(0.075, 0.0, 0.0), axleRotation)
                  )
                  : List.of(new RigidPart("roller", new ShapeSpec.Cylinder(radius, width * 0.5, 0.008), spec.rollerMass(index), contactOffset, axleRotation));
               BodyHandle body = this.add(
                  id + "/roller/" + side + "/" + index, parts, origin.add(rotation.rotate(anchor)), rotation, velocity, omega, lightweight ? 0.8 : 0.15
               );
               String joint = body.id() + "/axle";
               if (this.gear.road(index)) {
                  world.addSuspension(new SuspensionDefinition(joint, this.hull, body, anchor, Vec3.ZERO, -this.gear.travel(), this.gear.travel()));
                  this.joints.add(joint);
                  world.setSuspensionSpring(joint, spec.springRest(index), this.gear.springRate(), spec.damping(index));
                  world.setSuspensionBrake(joint, 40.0 * this.wheelScale);
               } else {
                  this.hinge(
                     new HingeDefinition(
                        joint, this.hull, body, anchor, Vec3.ZERO, Vec3.X, Vec3.X, -Math.PI, Math.PI, index == sprocket ? 0.0 : (index == idler ? 3.0 : 2.0)
                     )
                  );
               }

               world.excludeBodyContact(this.hull, body);
               if (lightweight) {
                  // The reduced suspension has independent axles and no cyclic link constraints.
                  world.setJointIterations(joint, 14, 6);
               } else {
                  world.setJointIterations(joint, tuning.velocityIterations(), tuning.positionIterations());
               }

               if (lightweight) {
                  world.setAngularAdvanceLimit(body, this.gear.road(index) ? 1.5 : 2.5);
                  world.setAxialSweep(body);
               }

               this.rollers.add(new Bmp2Rig.Roller(side, index, body, anchor, roller.radius(), joint));
            }

            if (!lightweight) {
               ArrayList<BodyHandle> chain = new ArrayList<>();

               for (int index = 0; index < layout.links().size(); index++) {
                  TrackLoop.Link link = layout.links().get(index);
                  Vec3 local = link.center().add(Vec3.X.multiply(sign * this.gear.trackX()));
                  double centerShift = sign * (this.gear.rollerX() - this.gear.trackX());
                  List<RigidPart> partsx = List.of(
                     new RigidPart(
                        "pad",
                        new ShapeSpec.Box(new Vec3(this.gear.shoeHalfWidth(), this.gear.shoeHalfThickness(), this.gear.pitch() * 0.48)),
                        this.gear.linkMass() - 1.0,
                        Vec3.ZERO,
                        Quat.IDENTITY
                     ),
                     new RigidPart(
                        "guide-inner", new ShapeSpec.Box(new Vec3(0.009, 0.042, 0.03)), 0.5, new Vec3(centerShift - 0.108, -0.057, 0.0), Quat.IDENTITY
                     ),
                     new RigidPart(
                        "guide-outer", new ShapeSpec.Box(new Vec3(0.009, 0.042, 0.03)), 0.5, new Vec3(centerShift + 0.108, -0.057, 0.0), Quat.IDENTITY
                     )
                  );
                  BodyHandle bodyx = this.add(
                     id + "/link/" + side + "/" + index, partsx, origin.add(rotation.rotate(local)), rotation.multiply(link.rotation()), velocity, omega, 0.55
                  );
                  world.excludeBodyContact(this.hull, bodyx);
                  world.setSurfaceSweepLimit(bodyx, tuning.linkSweep());
                  chain.add(bodyx);
                  this.shoes.add(new Bmp2Rig.Shoe(side, index, bodyx));
               }

               for (int index = 0; index < chain.size(); index++) {
                  BodyHandle a = chain.get(index);
                  BodyHandle b = chain.get((index + 1) % chain.size());
                  String jointx = a.id() + "/pin";
                  Vec3 relative = layout.links()
                     .get(index)
                     .rotation()
                     .conjugate()
                     .multiply(layout.links().get((index + 1) % chain.size()).rotation())
                     .rotate(Vec3.Z);
                  double initialBend = Math.atan2(-relative.y(), relative.z());
                  double rev = tuning.reverseBend();
                  double minimum = (bendSum > 0.0 ? -rev : -1.7) - initialBend;
                  double maximum = (bendSum > 0.0 ? 1.7 : rev) - initialBend;
                  this.hinge(
                     new HingeDefinition(
                        jointx,
                        a,
                        b,
                        Vec3.Z.multiply(this.gear.pitch() * 0.5),
                        Vec3.Z.multiply(-this.gear.pitch() * 0.5),
                        Vec3.X,
                        Vec3.X,
                        minimum,
                        maximum,
                        0.4
                     )
                  );
                  world.setJointIterations(jointx, tuning.velocityIterations(), tuning.positionIterations());
                  world.excludeBodyContact(a, b);
               }
            }
         }

         if (lightweight) {
            for (int i = 0; i < this.rollers.size(); i++) {
               for (int j = i + 1; j < this.rollers.size(); j++) {
                  if (this.rollers.get(i).side == this.rollers.get(j).side) {
                     world.excludeBodyContact(this.rollers.get(i).body, this.rollers.get(j).body);
                  }
               }
            }
         }

         Arrays.fill(this.hatchTargets, Double.NaN);

         for (int i = 0; i < spec.hatches().size(); i++) {
            Bmp2Crew.Hatch hatch = spec.hatches().get(i);
            String group = hatch.turret() ? "turret" : "hull";
            double mass = hatch.turret() ? t.turretMass() : this.hullMass();
            List<RigidPart> partsx = spec.parts(group, mass, hatch.pivot().multiply(-1.0))
               .stream()
               .filter(p -> p.id().startsWith(group + "/" + hatch.mesh() + "/"))
               .toList();
            Vec3 at = (hatch.turret() ? t.ring() : Vec3.ZERO).add(hatch.pivot());
            BodyHandle bodyx = this.add(id + "/hatch/" + i, partsx, origin.add(rotation.rotate(at)), rotation, velocity, omega, hatch.turret() ? 0.6 : 0.65);
            HingeDefinition hinge = new HingeDefinition(
               bodyx.id() + "/hinge",
               hatch.turret() ? this.turret : this.hull,
               bodyx,
               hatch.pivot(),
               Vec3.ZERO,
               hatch.axis(),
               hatch.axis(),
               -0.005,
               hatch.angle() + 0.005,
               1.0
            );
            this.hinge(hinge);
            world.setHingeLimits(hinge.id(), 0.0, 0.0);
            world.setAngularAdvanceLimit(bodyx, 0.4);
            this.hatches.add(new Bmp2Rig.Hatch(i, hatch, bodyx, hinge));
         }

         for (Bmp2Rig.Hatch hatch : this.hatches) {
            for (BodyHandle bodyx : this.bodies) {
               if (!bodyx.equals(hatch.body())) {
                  world.excludeBodyContact(hatch.body(), bodyx);
               }
            }
         }

         this.ground = world.groundProbe();
         world.addGenerator(this);
         this.springs.add(this);
         if (!Boolean.getBoolean("ivf.trackSparseContacts")) {
            world.optimizeAssemblyContacts(this.bodies);
         }

         if (!lightweight) {
            world.addSliceHook(this.coupling);
            hooks.add(this.coupling);
         }

         world.addSliceHook(this.metering);
         hooks.add(this.metering);
         world.addStepHook(this.engagement);
      }
   }

   private static double yawArm(TrackedSpec spec) {
      List<TrackLoop.Roller> rollers = spec.gear().rollers().subList(0, spec.gear().roadWheels());
      double mean = rollers.stream().mapToDouble(r -> r.center().z()).average().orElse(0.0);
      double spread = rollers.stream().mapToDouble(r -> Math.pow(r.center().z() - mean, 2.0)).average().orElse(0.0);
      return spread + Math.pow(spec.gear().trackX(), 2.0);
   }

   private double hullMass() {
      return this.spec.mass()
         - this.spec.runningMass()
         - this.spec.turretAssemblyMass()
         + (this.lightweight ? 2 * this.spec.loop().links().size() * this.gear.linkMass() : 0.0);
   }

   public boolean lightweight() {
      return this.lightweight;
   }

   public static int bodyCount(boolean lightweight) {
      return bodyCount(TrackedSpec.BMP2, lightweight);
   }

   public static int bodyCount(TrackedSpec spec, boolean lightweight) {
      return 4 + 2 * spec.gear().wheels() + spec.hatches().size() + (lightweight ? 0 : 2 * spec.loop().links().size());
   }

   private List<RigidPart> fixedParts(String group, double mass) {
      return this.spec.parts(group, mass, Vec3.ZERO).stream().filter(p -> !this.spec.panel(group, p.id())).toList();
   }

   public List<Bmp2Rig.Hatch> hatches() {
      return List.copyOf(this.hatches);
   }

   public void hatches(Bmp2Crew crew) {
      for (Bmp2Rig.Hatch hatch : this.hatches) {
         double target = crew.lid(hatch.index(), 1.0) * hatch.spec().angle();
         HingeDefinition joint = hatch.hinge();
         if (this.world.welded(hatch.body())) {
            if (target == 0.0) {
               continue;
            }

            this.world.separateHinge(joint.id());
            this.hatchTargets[hatch.index()] = Double.NaN;
         }

         if (target != this.hatchTargets[hatch.index()]) {
            this.world.setHingeLimits(joint.id(), target == 0.0 ? 0.0 : joint.minAngle(), target == 0.0 ? 0.0 : joint.maxAngle());
            this.world.setHingeServo(new HingeServo(joint, new HingeServoSettings(18000.0, 1800.0, 5000.0), target));
            this.hatchTargets[hatch.index()] = target;
         }

         if (target == 0.0
            && Math.abs(this.world.hingeAngle(joint.id())) < 0.002
            && this.world.state(hatch.body()).angularVelocity().subtract(this.world.state(joint.bodyA()).angularVelocity()).length() < 0.05
            && !Boolean.getBoolean("ivf.trackSparseContacts")) {
            this.world.weldHinge(joint.id());
         }
      }
   }

   public static Bmp2Rig spawn(PhysicsWorld world, String id, Vec3 origin, Quat rotation, Vec3 velocity, Vec3 omega) {
      return spawnMode(world, id, TrackedSpec.BMP2, origin, rotation, velocity, omega, false, Bmp2Rig.ChainTuning.REFERENCE);
   }

   public static Bmp2Rig spawnChain(PhysicsWorld world, String id, Vec3 origin, Quat rotation, Vec3 velocity, Vec3 omega) {
      return spawnMode(world, id, TrackedSpec.BMP2, origin, rotation, velocity, omega, false, Bmp2Rig.ChainTuning.TAUT);
   }

   public static Bmp2Rig spawnChain(PhysicsWorld world, String id, Vec3 origin, Quat rotation, Vec3 velocity, Vec3 omega, Bmp2Rig.ChainTuning tuning) {
      return spawnMode(world, id, TrackedSpec.BMP2, origin, rotation, velocity, omega, false, tuning);
   }

   public static Bmp2Rig spawnChain(PhysicsWorld world, String id, TrackedSpec spec, Vec3 origin, Quat rotation, Vec3 velocity, Vec3 omega) {
      return spawnMode(world, id, spec, origin, rotation, velocity, omega, false, Bmp2Rig.ChainTuning.TAUT);
   }

   public static Bmp2Rig spawnGameplay(PhysicsWorld world, String id, Vec3 origin, Quat rotation, Vec3 velocity, Vec3 omega) {
      return spawnMode(world, id, TrackedSpec.BMP2, origin, rotation, velocity, omega, true, Bmp2Rig.ChainTuning.REFERENCE);
   }

   public static Bmp2Rig spawnGameplay(PhysicsWorld world, String id, TrackedSpec spec, Vec3 origin, Quat rotation, Vec3 velocity, Vec3 omega) {
      return spawnMode(world, id, spec, origin, rotation, velocity, omega, true, Bmp2Rig.ChainTuning.REFERENCE);
   }

   private static Bmp2Rig spawnMode(
      PhysicsWorld world, String id, TrackedSpec spec, Vec3 origin, Quat rotation, Vec3 velocity, Vec3 omega, boolean lightweight, Bmp2Rig.ChainTuning tuning
   ) {
      if (id != null && !id.isBlank()) {
         ArrayList<BodyHandle> created = new ArrayList<>();
         ArrayList<ForceGenerator> generators = new ArrayList<>();
         ArrayList<PhysicsWorld.SliceHook> hooks = new ArrayList<>();

         Bmp2Rig failure;
         try (PhysicsWorld.TopologyBatch batch = world.batchTopology()) {
            try {
               failure = new Bmp2Rig(world, id, spec, origin, rotation, velocity, omega, created, generators, hooks, lightweight, tuning);
            } catch (Error | RuntimeException var17) {
               for (PhysicsWorld.SliceHook hook : hooks) {
                  world.removeSliceHook(hook);
               }

               for (ForceGenerator gen : generators) {
                  world.removeGenerator(gen);
               }

               for (int i = created.size() - 1; i >= 0; i--) {
                  world.removeBody(created.get(i));
               }

               throw var17;
            }
         }

         return failure;
      } else {
         throw new IllegalArgumentException("Tracked vehicle ID");
      }
   }

   private BodyHandle add(String name, List<RigidPart> parts, Vec3 origin, Quat rotation, Vec3 velocity, Vec3 omega, double friction) {
      BodyDefinition d = BodyDefinition.assembled(name, parts, origin, rotation, velocity, omega, friction, 0.02);
      BodyHandle b = this.world.addBody(d);
      this.bodies.add(b);
      return b;
   }

   private void hinge(HingeDefinition d) {
      this.world.addHinge(d);
      this.joints.add(d.id());
   }

   public BodyHandle hull() {
      return this.hull;
   }

   public BodyHandle turret() {
      return this.turret;
   }

   public BodyHandle gun() {
      return this.gun;
   }

   public BodyHandle barrel() {
      return this.barrel;
   }

   public void recoil(Vec3 point, Vec3 direction) {
      this.recoil(point, direction, this.spec.turret().recoilImpulse());
   }

   public void recoil(Vec3 point, Vec3 direction, double impulse) {
      this.world.activate(this.bodies);
      this.recoil.fire(this.barrel, point, direction, impulse, this.spec.turret().recoilTime());
   }

   public List<BodyHandle> bodies() {
      return List.copyOf(this.bodies);
   }

   public List<Bmp2Rig.Roller> rollers() {
      return List.copyOf(this.rollers);
   }

   public List<Bmp2Rig.Shoe> shoes() {
      return List.copyOf(this.shoes);
   }

   private void lockWheels(boolean locked) {
      if (locked != this.wheelsLocked) {
         this.wheelsLocked = locked;

         for (Bmp2Rig.Roller r : this.rollers) {
            if (r.index != this.gear.sprocket()) {
               this.world.setBodyFriction(r.body, locked ? 0.8 : (this.lightweight ? 0.8 : 0.15));
               double torque = locked
                  ? 6000.0 * this.wheelScale
                  : (this.gear.road(r.index) ? 40.0 * this.wheelScale : (r.index == this.gear.idler() ? 3.0 : 2.0));
               if (this.gear.road(r.index)) {
                  this.world.setSuspensionBrake(r.joint, torque);
               } else {
                  this.world.setHingeBrake(r.joint, torque);
               }
            }
         }

         Arrays.fill(this.lastRoadBrakes, Double.NaN);
      }
   }

   private void settle(boolean parked) {
      if (this.panels == null) {
         ArrayList<BodyHandle> all = new ArrayList<>(List.of(this.turret, this.gun));

         for (Bmp2Rig.Hatch hatch : this.hatches) {
            all.add(hatch.body());
         }

         this.panels = List.copyOf(all);
      }

      if (this.settled.due(this.world, this.hull, this.panels, parked && this.swim.submerged() <= 0.0)) {
         this.world.sleep(this.bodies);
      }
   }

   public void controls(double throttle, double steer, double brake, boolean parking, boolean running) {
      for (double v : new double[]{throttle, steer, brake}) {
         if (!Double.isFinite(v)) {
            throw new IllegalArgumentException("Tracked controls");
         }
      }

      this.settle(parking && Math.abs(throttle) < 0.01 && Math.abs(steer) < 0.01);
      if (running && (Math.abs(throttle) > 0.01 || Math.abs(steer) > 0.01) && (Math.abs(this.throttle) < 0.01 && Math.abs(this.steer) < 0.01 || !this.running)) {
         this.world.activate(this.bodies);
      }

      this.throttle = Math.max(-1.0, Math.min(1.0, throttle));
      this.steer = Math.max(-1.0, Math.min(1.0, steer));
      this.brake = Math.max(0.0, Math.min(1.0, brake));
      this.parking = parking;
      this.running = running;
      if (!parking) {
         this.lockWheels(false);
      }

      this.roadBrake = ((parking ? 1.0 : this.brake) * 3500.0 + 40.0) * this.wheelScale;
      this.brakes();
   }

   private boolean brakeSteering() {
      return (this.parking || this.brake > 0.05)
         && this.running
         && this.steer != 0.0
         && !this.wheelsLocked
         && (this.damageMask & 7) == 0
         && Math.abs(this.speed()) >= 1.5;
   }

   private double brakeSteer() {
      if (!this.brakeSteering()) {
         return 0.0;
      } else {
         BodyState root = this.world.state(this.hull);
         double speed = this.speed();
         double travel = Bmp2Drive.travel(speed, this.throttle);
         double yaw = root.angularVelocity().dot(root.rotation().rotate(Vec3.Y));
         double target = this.yawTarget(speed);
         return Math.rint(50.0 * Math.max(-1.0, Math.min(1.0, 4.0 * (target - yaw) * travel))) / 50.0;
      }
   }

   private void brakes() {
      double split = this.brakeSteer();
      double left = 1.0 - Math.max(0.0, -split);
      double right = 1.0 - Math.max(0.0, split);
      double idle = 40.0 * this.wheelScale;
      // Braking through the sprocket alone can leave a low-friction chain coasting.
      if (!this.wheelsLocked) {
         for (int side = 0; side < 2; side++) {
            double torque = idle + (this.roadBrake - idle) * (side == 0 ? left : right) * (this.lightweight ? 1.0 : .72);
            if (torque != this.lastRoadBrakes[side]) {
               for (Bmp2Rig.Roller r : this.rollers) {
                  if (r.side == side && this.gear.road(r.index)) {
                     this.world.setSuspensionBrake(r.joint, torque);
                  }
               }

               this.lastRoadBrakes[side] = torque;
            }
         }
      }

      for (Bmp2Rig.Roller rx : this.rollers) {
         if (rx.index == this.gear.sprocket()) {
            boolean pivotInside = !this.lightweight
               && Math.abs(this.throttle) < 0.05
               && Math.abs(this.steer) > 0.01
               && rx.side == (this.steer > 0.0 ? 1 : 0)
               && split == 0.0;
            double torque = (this.parking ? 18000.0 : this.brake * 14000.0) * this.massScale * (rx.side == 0 ? left : right);
            if (pivotInside) {
               torque = 18000.0 * this.massScale;
            }

            if (torque != this.lastDriveBrake[rx.side]) {
               this.world.setHingeBrake(rx.joint, torque);
               this.lastDriveBrake[rx.side] = torque;
            }
         }
      }
   }

   public void aim(double yaw, double elevation) {
      if (Double.isFinite(yaw) && Double.isFinite(elevation)) {
         TrackedSpec.Turret t = this.spec.turret();
         this.yaw = Math.max(-Math.PI, Math.min(Math.PI, yaw));
         this.pitch = Math.max(Math.toRadians(-t.elevation()), Math.min(Math.toRadians(-t.depression()), -elevation));
         if ((this.damageMask & 16) == 0) {
            this.world.setHingeServo(new HingeServo(this.yawJoint, new HingeServoSettings(t.yawServo()[0], t.yawServo()[1], t.yawServo()[2]), this.yaw));
         }

         if ((this.damageMask & 8) == 0) {
            this.world
               .setHingeServo(new HingeServo(this.pitchJoint, new HingeServoSettings(t.pitchServo()[0], t.pitchServo()[1], t.pitchServo()[2]), this.pitch));
         }
      } else {
         throw new IllegalArgumentException("Turret aim");
      }
   }

   public double speed() {
      BodyState state = this.world.state(this.hull);
      return state.linearVelocity().dot(state.rotation().rotate(Vec3.Z));
   }


   private WorldSnapshot fitFrame;
   private ru.front.field.TreadFit[] fit;
   /** Local mesh offset only. Collision, damage, joints and packets still use the real shoe. */
   public QmpTread.Pose padOffset(WorldSnapshot frame,Shoe pad){
      int count=this.shoes.size()/2;
      if(fit==null)fit=new ru.front.field.TreadFit[]{new ru.front.field.TreadFit(count),new ru.front.field.TreadFit(count)};
      if(fitFrame!=frame){
         var root=frame.bodies().get(hull.id());
         boolean upright=surface!=null&&root!=null&&root.rotation().rotate(Vec3.Y).y()>.54;
         for(int side=0;side<2;side++){
            var row=fit[side];
            row.begin();
            if(upright)for(int j=0;j<count;j++){
               var shoe=this.shoes.get(side*count+j);
               var link=frame.bodies().get(shoe.body.id());
               if(link==null)continue;
               row.contact(j,surface,link.position(),link.rotation(),gear.shoeHalfWidth(),gear.shoeHalfThickness(),gear.pitch()*.48,1);
            }
            row.solve(gear.pitch(),1);
         }
         fitFrame=frame;
      }
      var delta=fit[pad.side].offset(pad.index);
      if(delta.position().y()==0)return delta;
      var rot=frame.bodies().get(pad.body.id()).rotation();
      return new QmpTread.Pose(rot.conjugate().rotate(delta.position()),delta.rotation());
   }

   public double pinError() {
      if (this.lightweight) {
         return 0.0;
      } else {
         double max = 0.0;
         int count = this.spec.loop().links().size();

         for (int side = 0; side < 2; side++) {
            for (int i = 0; i < count; i++) {
               BodyState a = this.world.state(this.shoes.get(side * count + i).body);
               BodyState b = this.world.state(this.shoes.get(side * count + (i + 1) % count).body);
               max = Math.max(
                  max, a.worldPoint(Vec3.Z.multiply(this.gear.pitch() * 0.5)).subtract(b.worldPoint(Vec3.Z.multiply(-this.gear.pitch() * 0.5))).length()
               );
            }
         }

         return max;
      }
   }

   private boolean endWheel(int index) {
      return index == this.gear.rearEnd() || index == this.gear.frontEnd();
   }

   public boolean retainsEndWheels() {
      if (this.lightweight) {
         return this.retainsVisualEndWheels();
      } else {
         int count = this.spec.loop().links().size();
         Quat inverse = this.world.state(this.hull).rotation().conjugate();

         for (Bmp2Rig.Roller wheel : this.rollers) {
            if (this.endWheel(wheel.index)) {
               Vec3 center = this.world.state(wheel.body).position();
               double turn = 0.0;

               for (int i = 0; i < count; i++) {
                  Vec3 a = inverse.rotate(this.world.state(this.shoes.get(wheel.side * count + i).body).position().subtract(center));
                  Vec3 b = inverse.rotate(this.world.state(this.shoes.get(wheel.side * count + (i + 1) % count).body).position().subtract(center));
                  turn += Math.atan2(a.y() * b.z() - a.z() * b.y(), a.y() * b.y() + a.z() * b.z());
               }

               if (Math.abs(turn) < Math.PI) {
                  return false;
               }
            }
         }

         return true;
      }
   }

   private boolean retainsVisualEndWheels() {
      WorldSnapshot frame = this.world.snapshot();
      BodyState root = frame.bodies().get(this.hull.id());
      Quat inverse = root.rotation().conjugate();
      int count = this.belt != null ? this.spec.loop().links().size() : this.tread.links();

      for (Bmp2Rig.Roller wheel : this.rollers) {
         if (this.endWheel(wheel.index)) {
            Vec3 center = inverse.rotate(frame.bodies().get(wheel.body.id()).position().subtract(root.position()));
            double turn = 0.0;

            for (int i = 0; i < count; i++) {
               Vec3 a = this.pad(frame, wheel.side, i).subtract(center);
               Vec3 b = this.pad(frame, wheel.side, (i + 1) % count).subtract(center);
               turn += Math.atan2(a.y() * b.z() - a.z() * b.y(), a.y() * b.y() + a.z() * b.z());
            }

            if (Math.abs(turn) < Math.PI) {
               return false;
            }
         }
      }

      return true;
   }

   private Vec3 pad(WorldSnapshot frame, int side, int index) {
      return this.belt != null ? Bmp2TrackVisual.sample(this, frame, side, index).position() : this.tread.pose(frame, side, index).position();
   }

   private void meter(PhysicsWorld w, double dt) {
      this.driveWork = this.driveWork + this.drivePower * dt;
   }

   public double takeDriveWork() {
      double work = this.driveWork;
      this.driveWork = 0.0;
      return work;
   }

   @Override
   public void apply(PhysicsWorld w) {
      this.drivePower = 0.0;
      if (this.lightweight && !this.parking && !w.sleeping(this.hull) && !w.frozen(this.hull)) {
         this.spinAuxiliary(w);
      }

      if (this.running && (this.damageMask & 4) == 0) {
         if (!this.parking && !(this.brake >= 0.95)) {
            if (this.lightweight) {
               this.driveWheels(w);
            } else {
               BodyState root = w.state(this.hull);
               Vec3 axis = root.rotation().rotate(Vec3.X);
               boolean turning = Math.abs(this.throttle) > 0.05 && Math.abs(this.steer) > 0.01;
               double differential = 0.0;
               double yawRate = root.angularVelocity().dot(root.rotation().rotate(Vec3.Y));
               double travel = Bmp2Drive.travel(this.speed(), this.throttle);
               double yawTarget = this.aidTarget(this.speed());
               double assist = this.steeringAssist(root, yawTarget);
               if (turning) {
                  double speed = root.linearVelocity().dot(root.rotation().rotate(Vec3.Z));
                  double yaw = root.angularVelocity().dot(root.rotation().rotate(Vec3.Y));
                  double limit = this.drive.yawLimit(speed, true);
                  differential = Math.max(-20000.0, Math.min(20000.0, 400000.0 * (yaw + travel * this.steer * limit)));
               }

               double[] torques = new double[2];
               double[] rates = new double[2];
               double positivePower = 0.0;

               for (Bmp2Rig.Roller sprocket : this.rollers) {
                  if (sprocket.index == this.gear.sprocket()) {
                     boolean pivot = Math.abs(this.throttle) < 0.05 && Math.abs(this.steer) > 0.01;
                     BodyState state = w.state(sprocket.body);
                     double command = turning
                        ? this.throttle
                        : (
                           pivot
                              ? (
                                 sprocket.side == (this.steer > 0.0 ? 0 : 1)
                                    ? Math.abs(this.steer) * 2.0 * this.gear.rollerX() * this.drive.pivotRate() / this.drive.forward()
                                    : 0.0
                              )
                              : this.throttle
                        );
                     double omega = state.angularVelocity().subtract(root.angularVelocity()).dot(axis);
                     if ((this.damageMask & (4 | (sprocket.side == 0 ? 1 : 2))) == 0 && Math.abs(command) > 0.01) {
                        double target = command * (command > 0.0 ? Math.min(this.drive.forward(), this.speedLimit) : this.drive.reverse()) / sprocket.radius;
                        double common = (target - omega) * (pivot ? 8000 : 1100);
                        double cap = pivot ? 26000.0 : Math.max(0.0, 26000.0 - Math.abs(differential));
                        common = Math.max(-cap, Math.min(cap, common));
                        double torque = common + (sprocket.side == 0 ? differential : -differential);
                        torques[sprocket.side] = torque;
                        rates[sprocket.side] = omega;
                        positivePower += Math.max(0.0, torque * omega);
                     }
                  }
               }

               double scale = Bmp2Drive.powerScale(positivePower, this.drive.power() - Math.max(0.0, assist * yawRate));

               for (Bmp2Rig.Roller sprocketx : this.rollers) {
                  if (sprocketx.index == this.gear.sprocket()) {
                     double torque = torques[sprocketx.side] * (torques[sprocketx.side] * rates[sprocketx.side] > 0.0 ? scale : 1.0);
                     w.addTorque(sprocketx.body, axis.multiply(torque));
                     w.addTorque(this.hull, axis.multiply(-torque));
                     this.drivePower = this.drivePower + Math.max(0.0, torque * rates[sprocketx.side]);
                  }
               }

               if (assist != 0.0) {
                  w.addTorque(this.hull, root.rotation().rotate(Vec3.Y).multiply(assist));
                  this.drivePower = this.drivePower + Math.max(0.0, assist * yawRate);
               }
            }
         } else {
            if (this.brakeSteering()) {
               BodyState rootx = w.state(this.hull);
               double assistx = this.steeringAssist(rootx, this.yawTarget(this.speed()));
               if (assistx != 0.0) {
                  w.addTorque(this.hull, rootx.rotation().rotate(Vec3.Y).multiply(assistx));
               }
            }
         }
      }
   }

   private void spinAuxiliary(PhysicsWorld w) {
      BodyState root = w.state(this.hull);
      Vec3 axis = root.rotation().rotate(Vec3.X);
      int travelWheel = this.gear.tread().travelWheel();

      for (int side = 0; side < 2; side++) {
         Bmp2Rig.Roller road = this.rollers.get(side * this.gear.wheels() + travelWheel);
         double belt = w.state(road.body).angularVelocity().subtract(root.angularVelocity()).dot(axis) * this.spec.contactRadius(road.index);

         for (Bmp2Rig.Roller wheel : this.rollers) {
            if (wheel.side == side && !this.gear.road(wheel.index)) {
               double speed = w.state(wheel.body).angularVelocity().subtract(root.angularVelocity()).dot(axis);
               double torque = Math.max(-300.0, Math.min(300.0, (belt / wheel.radius - speed) * 50.0));
               w.addTorque(wheel.body, axis.multiply(torque));
               w.addTorque(this.hull, axis.multiply(-torque));
            }
         }
      }
   }

   private double yawTarget(double speed) {
      return -Bmp2Drive.travel(speed, this.throttle) * this.steer * this.drive.yawLimit(speed, Math.abs(this.throttle) > 0.05);
   }

   private boolean assisting() {
      return this.aided() && (!this.parking && !(this.brake >= 0.95) || this.brakeSteering());
   }

   private int deadSide() {
      int t = this.damageMask & 3;
      return t == 1 ? 0 : (t == 2 ? 1 : -1);
   }

   private boolean aided() {
      if (this.running && (this.damageMask & 4) == 0) {
         int t = this.damageMask & 3;
         return t == 0 ? this.steer != 0.0 : t != 3 && Math.abs(this.throttle) > 0.05;
      } else {
         return false;
      }
   }

   double aidTarget(double speed) {
      double lever = this.yawTarget(speed);
      int dead = this.deadSide();
      if (dead < 0) {
         return lever;
      } else {
         double pull = 0.35 * Bmp2Drive.travel(speed, this.throttle) * (dead == 0 ? 1 : -1) * this.drive.yawLimit(speed, true);
         return lever * pull > 0.0 && Math.abs(lever) > Math.abs(pull) ? lever : pull;
      }
   }

   private void driveWheels(PhysicsWorld w) {
      BodyState root = w.state(this.hull);
      Vec3 axis = root.rotation().rotate(Vec3.X);
      double speed = this.speed();
      double yaw = root.angularVelocity().dot(root.rotation().rotate(Vec3.Y));
      boolean driving = Math.abs(this.throttle) > 0.05;
      int wheels = this.gear.wheels();
      double limit = this.drive.yawLimit(speed, driving);
      double direction = Bmp2Drive.travel(speed, this.throttle);
      double differentialLimit = 4300.0 * this.wheelScale;
      double differential = this.steer == 0.0
         ? 0.0
         : Math.max(-differentialLimit, Math.min(differentialLimit, 9000.0 * this.wheelScale * (yaw + direction * this.steer * limit)));
      double forward = this.drive.target(this.throttle, this.steer, Math.min(this.speedLimit, this.swim.speedLimit()), this.gear.rollerX());
      double mean = 0.0;
      int count = 0;

      for (Bmp2Rig.Roller wheel : this.rollers) {
         if (this.gear.road(wheel.index)
            && (this.damageMask & (wheel.side == 0 ? 1 : 2)) == 0
            && (this.ledges == null || this.ledges.driveBoost(wheel.side * this.gear.roadWheels() + wheel.index) > 0.0)) {
            double rate = w.state(wheel.body).angularVelocity().subtract(root.angularVelocity()).dot(axis);
            this.driveRates[wheel.side * wheels + wheel.index] = rate;
            mean += rate * this.spec.contactRadius(wheel.index);
            count++;
         }
      }

      if (count != 0) {
         mean /= count;
         double torqueLimit = this.drive.launchForce() * this.spec.contactRadius(0) / (2 * this.gear.roadWheels());
         differential = Math.max(-torqueLimit, Math.min(torqueLimit, differential));
         double common = Math.max(
            -torqueLimit + Math.abs(differential), Math.min(torqueLimit - Math.abs(differential), (forward - mean) * 1560.0 * this.wheelScale)
         );
         double assist = this.steeringAssist(root, this.aidTarget(speed));
         double positivePower = 0.0;

         for (Bmp2Rig.Roller wheelx : this.rollers) {
            if (this.gear.road(wheelx.index)
               && (this.damageMask & (wheelx.side == 0 ? 1 : 2)) == 0
               && (this.ledges == null || this.ledges.driveBoost(wheelx.side * this.gear.roadWheels() + wheelx.index) > 0.0)) {
               double torque = common + (wheelx.side == 0 ? differential : -differential);
               double rate = this.driveRates[wheelx.side * wheels + wheelx.index];
               positivePower += Math.max(0.0, torque * rate);
            }
         }

         double scale = Bmp2Drive.powerScale(positivePower, this.drive.power() - Math.max(0.0, assist * yaw));

         for (Bmp2Rig.Roller wheelxx : this.rollers) {
            if (this.gear.road(wheelxx.index)
               && (this.damageMask & (wheelxx.side == 0 ? 1 : 2)) == 0
               && (this.ledges == null || this.ledges.driveBoost(wheelxx.side * this.gear.roadWheels() + wheelxx.index) > 0.0)) {
               double torque = common + (wheelxx.side == 0 ? differential : -differential);
               double rate = this.driveRates[wheelxx.side * wheels + wheelxx.index];
               if (torque * rate > 0.0) {
                  torque = Math.abs(rate) * this.spec.contactRadius(wheelxx.index) > 1.3 * this.drive.forward() ? 0.0 : torque * scale;
               }

               w.addTorque(wheelxx.body, axis.multiply(torque));
               w.addTorque(this.hull, axis.multiply(-torque));
               this.drivePower = this.drivePower + Math.max(0.0, torque * this.driveRates[wheelxx.side * wheels + wheelxx.index]);
            }
         }

         if (assist != 0.0) {
            w.addTorque(this.hull, root.rotation().rotate(Vec3.Y).multiply(assist));
            this.drivePower = this.drivePower + Math.max(0.0, assist * yaw);
         }
      }
   }

   private double steeringAssist(BodyState root, double target) {
      if (this.aided() && this.grounded()) {
         double yawRate = root.angularVelocity().dot(root.rotation().rotate(Vec3.Y));
         double limit = 200000.0 * this.yawScale;
         double torque = Math.max(-limit, Math.min(limit, 3000000.0 * this.yawScale * (target - yawRate) + this.assistIntegral));
         return torque * Bmp2Drive.powerScale(Math.max(0.0, torque * yawRate), this.drive.power());
      } else {
         return 0.0;
      }
   }

   private boolean grounded() {
      Vec3 down = this.world.state(this.hull).rotation().rotate(Vec3.Y).multiply(-1.0);
      int last = this.gear.roadWheels() - 1;

      for (int side = 0; side < 2; side++) {
         boolean hit = false;

         for (int i : new int[]{Math.min(2, last), 0, last}) {
            Bmp2Rig.Roller wheel = this.rollers.get(side * this.gear.wheels() + i);
            Vec3 p = this.world.state(wheel.body).position();
            PhysicsWorld.GroundHit contact = this.ground.cast(p, down, this.spec.contactRadius(i) + 0.06, this.bodies);
            if (contact != null && contact.normal().dot(down) < -0.5) {
               hit = true;
               break;
            }
         }

         if (!hit) {
            return false;
         }
      }

      return true;
   }

   /** Narrow pads can cross the top of a thin terrain tile and get trapped below the nearest
    * pair of rollers. Resolve the incoming normal speed on each lower pad before the
    * joint solver advances. Never move a body by teleporting it or touch tangential motion. */
   private void supportPad(PhysicsWorld w,Bmp2Rig.Shoe shoe,BodyState s,double dt){
      if(surface==null||s.rotation().rotate(Vec3.Y).y()>-.30)return;
      Vec3 p=s.position();
      double half=this.gear.shoeHalfWidth()*.94, reach=this.gear.pitch()*.48;
      Vec3 cross=s.rotation().rotate(Vec3.X);
      Vec3 along=s.rotation().rotate(Vec3.Z);
      var vel=s.linearVelocity();
      // One substep of prediction catches a leading link on a sharp edge.
      double top=surface.support(p.x()+vel.x()*dt*.6,p.y(),p.z()+vel.z()*dt*.6,
          cross.x()*half,cross.y()*half,cross.z()*half,along.x()*reach,along.y()*reach,along.z()*reach,1.02,.16);
      if(!Double.isFinite(top))return;
      // On level ground leave a small contact skin to the actual friction solver.
      // Lifting every shoe above the road loses both traction and braking.
      double clearance=p.y()-top-this.gear.shoeHalfThickness()+(this.climbing()?-.032:.004);
      double vy=vel.y();
      if(clearance>.012+Math.max(0,-vy*dt)||clearance< -1.08)return;
      double target=clearance>0?-clearance/dt:Math.min(6.6,-clearance*.61/dt);
      double dv=Math.max(0,Math.min(9,target-vy));
      if(dv>.01)w.impulseInSlice(shoe.body(),Vec3.Y.multiply(this.gear.linkMass()*dv),s.centerOfMass());
   }

   private void supportRoller(PhysicsWorld w,Bmp2Rig.Roller r,Vec3 axis,double dt){
      BodyState state=w.state(r.body);
      Vec3 centre=state.position();
      double radius=r.radius+2*this.gear.shoeHalfThickness()+(this.climbing()?.039:-.009);
      Vec3 along=new Vec3(-axis.z(),0,axis.x());
      double gap=Double.POSITIVE_INFINITY;
      if(surface==null)return;
      // Test both shoulders of the road wheel at the lip of an offset slab.
      var velocity=state.linearVelocity();
      double look=dt*.6+(this.climbing()?.017:0);
      double x=centre.x()+velocity.x()*look,z=centre.z()+velocity.z()*look;
      for(int i=-2;i<=2;i++){
         double span=i*.36*radius;
         double px=x+along.x()*span,pz=z+along.z()*span;
         double top=surface.height(px,pz,centre.y()+.03,centre.y()-radius-.12);
         if(i%2==0){
            double width=.083;
            top=Math.max(top,surface.height(px+axis.x()*width,pz+axis.z()*width,centre.y()+.03,centre.y()-radius-.12)-axis.y()*width);
            top=Math.max(top,surface.height(px-axis.x()*width,pz-axis.z()*width,centre.y()+.03,centre.y()-radius-.12)+axis.y()*width);
         }
         if(!Double.isFinite(top))continue;
         double distance=centre.y()-top;
         if(distance<-.03)continue;
         gap=Math.min(gap,distance-Math.sqrt(radius*radius-span*span));
      }
      // Sweep the approach of the first road wheel up to the idler. A block edge
      // between the end wheel and this roller presses on the inclined span first.
      if(this.climbing()&&(r.index==0||r.index==this.gear.roadWheels()-1)){
         double direction=r.index==0?1:-1;
         double approach=velocity.dot(along)*direction;
         if(approach>.20){
            double lip=Double.POSITIVE_INFINITY;
            for(int j=1;j<=17;j++){
               double run=j*.12;
               double px=x+direction*along.x()*run,pz=z+direction*along.z()*run;
               double top=surface.height(px,pz,centre.y()+1.035,centre.y()-radius+.055);
               if(!Double.isFinite(top))continue;
               // Ramp the reaction over the available belt span, rising faster as we approach the lip.
               double ramp=Math.max(0,run-.3)*.614;
               lip=Math.min(lip,centre.y()-top-radius+ramp);
            }
            gap=Math.min(gap,lip);
            if(lip<.04){
               // Transfer only the unsatisfied normal reaction through the suspension.
               // There is no horizontal or vertical velocity override at the step.
               BodyState body=w.state(hull);
               double rate=body.pointVelocity(centre).y();
               double want=Math.min(3.02,Math.max(0,approach*.63-lip*5.7));
               double dv=Math.min(22*dt,(want-rate)*.42);
               if(dv>0){
                  double inverse=w.inverseEffectiveMass(hull,centre,Vec3.Y);
                  if(inverse>1e-8)w.impulseInSlice(hull,Vec3.Y.multiply(dv/inverse),centre);
               }
            }
         }
      }
      double normal=state.linearVelocity().y();
      if(gap>.01+Math.max(0,-normal*dt))return;
      double target=gap>0?-gap/dt:Math.min(2.85,-gap*.38/dt);
      double dv=Math.max(0,Math.min(8,target-normal));
      if(dv>.01)w.impulseInSlice(r.body,Vec3.Y.multiply(this.spec.rollerMass(r.index)*dv),state.centerOfMass());
   }

   private void couple(PhysicsWorld w, double dt) {
      if (!w.sleeping(this.hull) && !w.frozen(this.hull)) {
         Vec3 axis = w.state(this.hull).rotation().rotate(Vec3.X);

         if(w.state(this.hull).rotation().rotate(Vec3.Y).y()>.5){
            for(Bmp2Rig.Roller r:this.rollers)if(this.gear.road(r.index))this.supportRoller(w,r,axis,dt);
         }
         for (Bmp2Rig.Roller sprocket : this.rollers) {
            if (sprocket.index == this.gear.sprocket()) {
               BodyState state = w.state(sprocket.body);

               for (Bmp2Rig.Shoe shoe : this.shoes) {
                  if (shoe.side == sprocket.side) {
                     BodyState s = w.state(shoe.body);
                     this.supportPad(w,shoe,s,dt);
                     Vec3 delta = s.position().subtract(state.position());
                     double axial = delta.dot(axis);
                     Vec3 radial = delta.subtract(axis.multiply(axial));
                     double distance = radial.length();
                     if (!(distance < sprocket.radius + 0.015) && !(distance > sprocket.radius + 0.12)) {
                        Vec3 tangent = axis.cross(radial).normalized();
                        Vec3 point = s.position();
                        double slip = s.pointVelocity(point).subtract(w.state(sprocket.body).pointVelocity(point)).dot(tangent);
                        double inverse = w.inverseEffectiveMass(shoe.body, point, tangent) + w.inverseEffectiveMass(sprocket.body, point, tangent);
                        if (!(inverse <= 0.0)) {
                           double impulse = Math.max(-18000.0 * dt, Math.min(18000.0 * dt, -0.95 * slip / inverse));
                           Vec3 push = tangent.multiply(impulse);
                           w.impulseInSlice(shoe.body, push, point);
                           w.impulseInSlice(sprocket.body, push.multiply(-1.0), point);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public int engagedPins() {
      int n = 0;

      for (boolean h : this.held) {
         if (h) {
            n++;
         }
      }

      return n;
   }

   private String toothId(int side, int index) {
      return this.id + "/tooth/" + side + "/" + index;
   }

   public TrackedWater water() {
      return this.swim;
   }

   private Vec3 centre() {
      BodyState root = this.world.state(this.hull);
      Vec3 sum = Vec3.ZERO;
      double mass = 0.0;

      for (BodyHandle b : this.bodies) {
         double m = this.world.definition(b).mass().mass();
         mass += m;
         sum = sum.add(this.world.state(b).centerOfMass().multiply(m));
      }

      return root.rotation().conjugate().rotate(sum.multiply(1.0 / mass).subtract(root.position()));
   }

   private double paddling() {
      if (this.running && (this.damageMask & 4) == 0 && !this.parking && !(this.brake >= 0.95)) {
         int off = Integer.bitCount(this.damageMask & 3);
         return this.spec.family().equals("bmd4") ? this.throttle : this.throttle * (1.0 - 0.5 * off);
      } else {
         return 0.0;
      }
   }

   public void setWade(double depth) {
      if (!Double.isFinite(depth)) {
         throw new IllegalArgumentException("Wade");
      } else {
         this.wade = Math.max(0.0, depth);
      }
   }

   public double wade() {
      return this.wade;
   }

   private void water(PhysicsWorld w) {
      if (this.swim.field() == null) {
         if (!(this.wade <= 0.0)) {
            BodyState s = w.state(this.hull);
            Vec3 v = s.linearVelocity();
            double speed = Math.hypot(v.x(), v.z());
            if (!(speed < 0.02)) {
               WaterDrag.Kind kind = this.spec.amphibious() ? WaterDrag.Kind.AMPHIBIOUS : WaterDrag.Kind.TRACKED;
               double width = 2.0 * (this.gear.trackX() + this.gear.shoeHalfWidth());
               double mass = this.spec.mass();
               double dt = w.config().fixedStep();
               double force = WaterDrag.limit(WaterDrag.force(kind, width, this.wade, speed, mass, this.gear.rollers().get(0).radius()), mass, speed, dt);
               if (force > 0.0) {
                  w.addForce(this.hull, new Vec3(-v.x() / speed * force, 0.0, -v.z() / speed * force));
               }
            }
         }
      } else {
         this.swim.step(w, this.hull, w.config().fixedStep(), this.paddling(), this.running && (this.damageMask & 4) == 0 ? this.steer : 0.0, this::centre);
      }
   }

   private void engage(PhysicsWorld w) {
      this.water(w);
      if (this.ledges != null) {
         this.ledges.afloat(this.swim.floats());
      }

      if (this.ledges != null) {
         this.ledges
            .update(
               this.running && (this.damageMask & 7) == 0 ? this.throttle : 0.0,
               Math.atan(-this.steer * this.drive.yawLimit(this.speed(), true) * 6.0 / Math.max(0.5, Math.abs(this.speed()))),
               this.parking || this.brake > 0.05
            );
      }

      if (this.parking && Math.abs(this.speed()) < 1.5) {
         this.lockWheels(true);
      }

      this.brakes();
      if (this.assisting() && !w.sleeping(this.hull) && !w.frozen(this.hull) && this.grounded()) {
         BodyState root = w.state(this.hull);
         double lag = this.aidTarget(this.speed()) - root.angularVelocity().dot(root.rotation().rotate(Vec3.Y));
         double limit = 200000.0 * this.yawScale;
         this.assistIntegral = Math.max(-limit, Math.min(limit, this.assistIntegral + 1.0E7 * this.yawScale * lag * w.config().fixedStep()));
      } else {
         this.assistIntegral = 0.0;
      }

      if (!this.lightweight && !w.sleeping(this.hull) && !w.frozen(this.hull)) {
         int count = this.spec.loop().links().size();
         Vec3 axis = w.state(this.hull).rotation().rotate(Vec3.X);

         for (Bmp2Rig.Roller sprocket : this.rollers) {
            if (sprocket.index == this.gear.sprocket()) {
               Vec3 center = w.state(sprocket.body).position();
               int base = sprocket.side * count;
               double rim = Math.hypot(sprocket.radius + this.gear.padding(), this.gear.pitch() * 0.5);
               Vec3[] pins = new Vec3[count];
               boolean[] near = new boolean[count];

               for (int k = 0; k < count; k++) {
                  Vec3 pin = w.state(this.shoes.get(base + k).body).worldPoint(Vec3.Z.multiply(this.gear.pitch() * 0.5));
                  pins[k] = pin;
                  Vec3 delta = pin.subtract(center);
                  Vec3 radial = delta.subtract(axis.multiply(delta.dot(axis)));
                  near[k] = radial.length() <= rim + (this.held[base + k] ? 0.03 : 0.012);
               }

               boolean[] want = new boolean[count];
               boolean engaged = false;

               for (int k = 0; k < count; k++) {
                  engaged |= this.held[base + k];
               }

               boolean pivotInside = Math.abs(this.throttle) < 0.05 && Math.abs(this.steer) > 0.01 && sprocket.side == (this.steer > 0.0 ? 1 : 0);
               boolean grip = (this.parking || this.brake >= 0.5 || pivotInside)
                  && (engaged || Math.abs(w.state(sprocket.body).angularVelocity().subtract(w.state(this.hull).angularVelocity()).dot(axis)) < 2.0);
               if (grip) {
                  for (int start = 0; start < count; start++) {
                     if (near[start] && !near[(start + count - 1) % count]) {
                        int end = start;

                        while (end - start < count - 1 && near[(end + 1) % count]) {
                           end++;
                        }

                        for (int k = start + 1; k < end; k++) {
                           want[k % count] = true;
                        }
                     }
                  }
               }

               for (int k = 0; k < count; k++) {
                  if (want[k] && !this.held[base + k]) {
                     w.addPointJoint(this.toothId(sprocket.side, k), sprocket.body, this.shoes.get(base + k).body, pins[k]);
                     this.held[base + k] = true;
                  } else if (!want[k] && this.held[base + k]) {
                     w.removeJoint(this.toothId(sprocket.side, k));
                     this.held[base + k] = false;
                  }
               }
            }
         }
      }
   }

   @Override
   public void close() {
      if (this.ledges != null) {
         this.ledges.close();
      }

      this.ground.close();
      this.recoil.close();
      this.world.removeSliceHook(this.coupling);
      this.world.removeSliceHook(this.metering);
      this.world.removeStepHook(this.engagement);

      for (int i = 0; i < this.held.length; i++) {
         if (this.held[i]) {
            this.world.removeJoint(this.toothId(i / (this.held.length / 2), i % (this.held.length / 2)));
            this.held[i] = false;
         }
      }

      for (ForceGenerator s : this.springs) {
         this.world.removeGenerator(s);
      }

      for (int ix = this.joints.size() - 1; ix >= 0; ix--) {
         this.world.removeJoint(this.joints.get(ix));
      }

      for (int ix = this.bodies.size() - 1; ix >= 0; ix--) {
         this.world.removeBody(this.bodies.get(ix));
      }
   }

   public record ChainTuning(double idlerPreload, double reverseBend, double linkSweep, int velocityIterations, int positionIterations) {
      public static final Bmp2Rig.ChainTuning REFERENCE = new Bmp2Rig.ChainTuning(0.0, 0.12, 0.025, 48, 20);
      public static final Bmp2Rig.ChainTuning TAUT = new Bmp2Rig.ChainTuning(0.014, 0.285, 0.031, 36, 16);
   }

   public record Hatch(int index, Bmp2Crew.Hatch spec, BodyHandle body, HingeDefinition hinge) {
   }

   public record Roller(int side, int index, BodyHandle body, Vec3 anchor, double radius, String joint) {
   }

   public record Shoe(int side, int index, BodyHandle body) {
   }
}
