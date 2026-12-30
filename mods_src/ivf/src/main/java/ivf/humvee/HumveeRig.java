package ivf.humvee;

import ivf.humvee.bike.BikeDynamics;
import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.body.RigidPart;
import ivf.physics.bridge.CollisionBox;
import ivf.physics.constraint.HingeDefinition;
import ivf.physics.force.HingeServo;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.force.RecoilImpulse;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeProjection;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.vehicle.SettleWatch;
import ivf.physics.vehicle.WaterDrag;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

public final class HumveeRig implements AutoCloseable {
   private final PhysicsWorld world;
   private RecoilImpulse recoil;
   private final WheeledVehicle car;
   private final List<HumveeRig.Door> doors = new ArrayList<>();
   private final HumveePowertrain engine;
   private final VehicleProfile profile;
   private final Map<String, Boolean> opened = new HashMap<>();
   private final Set<String> latched = new HashSet<>();
   private final Set<String> catching = new HashSet<>();
   private final Set<String> closing = new HashSet<>();
   private final List<String> slams = new ArrayList<>();
   private final Map<String, Double> held = new HashMap<>();
   private final Set<String> seated = new HashSet<>();
   private final Set<String> knocked = new HashSet<>();
   private final Map<String, Double> lastAngle = new HashMap<>();
   private List<BodyHandle> allBodies;
   private final HumveeRig.PanelsMode panelsMode;
   private final HumveeVariant variant;
   private boolean assemblyReady;
   private HumveeRig.Input input = HumveeRig.Input.parked();
   private boolean released = true;
   private double steeringTarget;
   private HumveePowertrain.Output output = new HumveePowertrain.Output(0.0, 0.0, 1, false);
   private boolean closed;
   private boolean roofLoadBudget;
   private double restingSeconds;
   private boolean fastSuspension;
   private double slowSuspensionSeconds;
   private boolean runningGearFailed;
   private final Set<String> detachedPanels = new HashSet<>();
   private final Map<HumveeDamage.Part, BodyHandle> detachedWeapons = new EnumMap<>(HumveeDamage.Part.class);
   private boolean engineFailed;
   private boolean gearboxFailed;
   private double enginePower = 1.0;
   private final VehicleWater water;
   private final EngineWater engineWater;
   private boolean waterAuthority = true;
   private boolean lockReported;
   private double waterMass = -1.0;
   private int flatTyres;
   private static final HingeServoSettings PANEL_SERVO = new HingeServoSettings(4000.0, 250.0, 300.0);
   static final double DETENT = 0.1;
   static final double STRIKER = 0.03;
   private static final double REST = 0.3;
   private boolean climbWanted = HumveeSpec.LEDGE_ASSIST_ENABLED;
   private boolean climbGentle;
   private boolean climbGentleApplied;
   private boolean climbDrowned;
   static final double CLIMB_DROWNED = 0.5;
   static final double CLIMB_DRY = 0.4;
   public static final double PUSH_SPEED = 1.5;
   public static final double PUSH_ROLLING = 0.015;
   private double pushX;
   private double pushZ;
   private double pushPx;
   private double pushPy;
   private double pushPz;
   private int pushSteps;
   public static final double ENGINE_OFF_HOLD_SPEED = 1.5;
   private boolean[] occupied;
   private BikeDynamics bike;
   private VehicleRighting righting;
   private RiderCrashWatch crashWatch;
   private ImpactWatch impactWatch;
   private double wadeFront;
   private double wadeRear;
   private double wadeMax;
   private double waterWidth = Double.NaN;
   private boolean flooded;
   private static final int BIKE_SLOW_SLICES = 2;
   private static final int BIKE_FAST_SLICES = 4;
   private static final double BIKE_FAST_SPEED = 0.5;
   private int bikeSlices;
   private SettleWatch settled;
   private List<BodyHandle> panelBodies;
   private static final boolean REST_SKIP = !"false".equals(System.getProperty("ivf.restSkip"));
   private static final int REST_STEPS = 240;
   private int restSteps;
   private int restSkipped;
   private HumveeRig.Input restInput;
   private static final boolean POSED_SKIP = !"false".equals(System.getProperty("ivf.posedSkip"));
   private int posedSteps = 5;
   private int covered = 1;
   private double posedShaft;
   private double posedSpeed;
   private static final boolean IDLE_STEPS = !"false".equals(System.getProperty("ivf.idleSteps"));
   private static final long AWAKE = Long.MIN_VALUE;
   private long idleSince = Long.MIN_VALUE;
   static boolean REST_LEAN = !"false".equals(System.getProperty("ivf.restLean"));
   private long leanSince = Long.MIN_VALUE;
   private static final double STABILITY_DEAD_ZONE = Math.toRadians(5.0);
   private static final double STABILITY_GAIN = 5.0;
   private static final double STABILITY_DAMPING = 2.5;
   private static final double STABILITY_MIN_SPEED = 8.0;
   private static final double STABILITY_INPUT = 0.15;
   static final double QUAD_ROLL_DEAD = Math.toRadians(4.0);
   static final double QUAD_ROLL_FREQUENCY = 6.0;
   static double QUAD_ROLL_MOMENT = 0.6;
   private double quadRollInertia = Double.NaN;
   private double quadRollLimit;
   static final double ROLL_DEAD = Math.toRadians(16.0);
   static final double ROLL_FREQUENCY = 5.0;
   static double ROLL_MOMENT = 0.7;
   private double rollInertia = Double.NaN;
   private double rollLimit;

   public double enginePower() {
      return this.enginePower;
   }

   public VehicleWater water() {
      return this.water;
   }

   public EngineWater engineWater() {
      return this.engineWater;
   }

   public void water(WaterField field) {
      this.water.field(field);
   }

   public void waterAuthority(boolean own) {
      this.waterAuthority = own;
      this.water.authority(own);
   }

   public boolean takeEngineLock() {
      if (this.engineWater.locked() && !this.lockReported) {
         this.lockReported = true;
         return true;
      } else {
         return false;
      }
   }

   public void clearEngineWater() {
      this.engineWater.clear();
      this.lockReported = false;
   }

   public boolean detached(String panel) {
      return this.detachedPanels.contains(panel);
   }

   public BodyHandle detachedWeapon(HumveeDamage.Part part) {
      return this.detachedWeapons.get(part);
   }

   public List<BodyHandle> debrisBodies() {
      ArrayList<BodyHandle> bodies = new ArrayList<>(this.detachedWeapons.values());

      for (WheeledVehicle.Wheel wheel : this.car.wheels()) {
         if (!this.car.attached(wheel)) {
            bodies.add(wheel.body());
         }
      }

      for (HumveeRig.Door door : this.doors) {
         if (this.detached(door.spec().mesh())) {
            bodies.add(door.body());
         }
      }

      return List.copyOf(bodies);
   }

   public void applyDamage(HumveeDamage damage, HumveeWeaponSystem.Snapshot weapon) {
      this.leanSince = Long.MIN_VALUE;
      this.idleSince = Long.MIN_VALUE;
      this.engineFailed = damage.broken(HumveeDamage.Part.ENGINE);
      this.gearboxFailed = damage.broken(HumveeDamage.Part.TRANSMISSION);
      this.enginePower = ModuleRules.enginePower(damage.integrity(HumveeDamage.Part.ENGINE), this.engineFailed);
      if (this.engineFailed) {
         this.engine.stop();
      }

      int flat = 0;
      this.runningGearFailed = false;

      for (WheeledVehicle.Wheel wheel : this.car.wheels()) {
         HumveeDamage.Part part = HumveeDamage.Part.named(wheel.definition().id());
         if (part != null) {
            if ((damage.puncturedMask() & part.bit()) != 0) {
               this.car.punctureWheel(wheel);
            }

            if (damage.broken(part)) {
               this.runningGearFailed = true;
               this.car.detachWheel(wheel);
            } else if ((damage.puncturedMask() & part.bit()) != 0) {
               flat++;
            }
         }
      }

      this.flatTyres = flat;

      for (HumveeRig.Door door : this.doors) {
         HumveeDamage.Part part = HumveeDamage.Part.named(door.spec().mesh());
         if (part != null && damage.broken(part) && this.detachedPanels.add(door.spec().mesh())) {
            if (this.world.welded(door.body())) {
               this.world.separateHinge(door.hinge().id());
            }

            this.world.removeJoint(door.hinge().id());
            this.latched.remove(door.spec().mesh());
            this.catching.remove(door.spec().mesh());
            this.closing.remove(door.spec().mesh());
            this.world.releaseAssemblyMember(door.body());
         }
      }

      if (this.variant.armed()) {
         for (HumveeDamage.Part part : List.of(HumveeDamage.Part.GUN, HumveeDamage.Part.TURRET)) {
            if (damage.broken(part) && !this.detachedWeapons.containsKey(part)) {
               BodyState root = this.world.state(this.car.chassis());
               HumveeWeaponSystem system = HumveeWeaponSystem.forVariant(this.variant);
               HumveeWeaponSystem.Spec gun = system.spec(system.installed());
               Quat yaw = Quat.axisAngle(Vec3.Y, Math.toRadians(weapon.yaw()));
               Quat local = part == HumveeDamage.Part.GUN ? HumveeWeaponSystem.aimRotation(weapon.yaw(), weapon.elevation()) : yaw;
               Vec3 offset = part == HumveeDamage.Part.GUN
                  ? this.variant.weaponMount().add(yaw.rotate(gun.pivot())).subtract(local.rotate(gun.pivot()))
                  : this.variant.weaponMount();
               double kilograms = detachedWeaponMass(part);
               List<RigidPart> pieces = detachedWeaponPieces(this.variant, part);
               Vec3 origin = root.worldPoint(offset);
               Quat orientation = root.rotation().multiply(local);
               MassProperties mass = MassProperties.from(pieces.stream().map(RigidPart::material).toList());
               Vec3 velocity = root.pointVelocity(origin.add(orientation.rotate(mass.center())));
               BodyHandle body = this.world
                  .addBody(
                     BodyDefinition.assembled(
                        this.car.chassis().id() + "/detached/" + part.id, pieces, origin, orientation, velocity, root.angularVelocity(), 0.65, 0.02
                     )
                  );
               this.world.removeBallastMass(this.car.chassis(), kilograms);
               this.detachedWeapons.put(part, body);
               ArrayList<BodyHandle> members = new ArrayList<>(this.allBodies);
               members.add(body);
               this.allBodies = List.copyOf(members);
               this.car.ignoreForGroundProbe(this.allBodies);
            }
         }
      }
   }

   public static double detachedWeaponMass(HumveeDamage.Part part) {
      return part == HumveeDamage.Part.GUN ? 40.0 : 60.0;
   }

   public static List<RigidPart> detachedWeaponPieces(HumveeVariant variant, HumveeDamage.Part part) {
      List<ShapeChild> shapes = HumveeArmamentGeometry.group(variant, part).shapes();
      double kilograms = detachedWeaponMass(part);
      return shapes.stream().map(s -> new RigidPart(s.elementId(), s.shape(), kilograms / shapes.size(), s.position(), s.rotation())).toList();
   }

   public HumveeRig(PhysicsWorld world, String id, Vec3 origin, Quat rotation) {
      this(world, id, origin, rotation, HumveeRig.InternalContacts.DISABLED);
   }

   public HumveeRig(PhysicsWorld world, String id, Vec3 origin, Quat rotation, HumveeRig.InternalContacts contacts) {
      this(
         world, id, origin, rotation, contacts, contacts == HumveeRig.InternalContacts.DISABLED ? HumveeRig.PanelsMode.FUSED : HumveeRig.PanelsMode.ARTICULATED
      );
   }

   public HumveeRig(PhysicsWorld world, String id, Vec3 origin, Quat rotation, HumveeRig.InternalContacts contacts, HumveeRig.PanelsMode panelsMode) {
      this(world, id, origin, rotation, contacts, panelsMode, HumveeVariant.M1167);
   }

   public HumveeRig(
      PhysicsWorld world, String id, Vec3 origin, Quat rotation, HumveeRig.InternalContacts contacts, HumveeRig.PanelsMode panelsMode, HumveeVariant variant
   ) {
      this.world = world;
      this.panelsMode = Objects.requireNonNull(panelsMode);
      this.variant = Objects.requireNonNull(variant);
      this.profile = variant.profile();
      this.engine = new HumveePowertrain(this.profile.powertrain());
      this.water = new VehicleWater(variant);
      this.engineWater = new EngineWater(EngineWater.displacement(this.profile.powertrain()));
      this.occupied = new boolean[variant.seats().size()];
      if (panelsMode == HumveeRig.PanelsMode.FUSED && contacts != HumveeRig.InternalContacts.DISABLED) {
         throw new IllegalArgumentException("Fused fixtures require assembly contact filtering");
      } else if (world.backendOptions().compactSuspension() && contacts != HumveeRig.InternalContacts.DISABLED) {
         throw new IllegalArgumentException("Compact suspension requires complete assembly filtering");
      } else {
         try (PhysicsWorld.TopologyBatch batch = world.batchTopology()) {
            this.car = WheeledVehicle.spawn(world, HumveeSpec.definition(id, variant), origin, rotation, Vec3.ZERO, Vec3.ZERO, true);

            try {
               this.recoil = new RecoilImpulse(world);

               for (HumveeSpec.Panel panel : variant.panels()) {
                  BodyHandle body = world.addBody(
                     BodyDefinition.assembled(
                        id + "/panel/" + panel.mesh(),
                        HumveeSpec.panelParts(panel, variant),
                        origin.add(rotation.rotate(panel.pivot())),
                        rotation,
                        Vec3.ZERO,
                        Vec3.ZERO,
                        0.55,
                        0.01
                     )
                  );
                  HingeDefinition hinge = new HingeDefinition(
                     id + "/hinge/" + panel.mesh(),
                     this.car.chassis(),
                     body,
                     panel.pivot(),
                     Vec3.ZERO,
                     panel.axis(),
                     panel.axis(),
                     Math.min(0.0, panel.angle()),
                     Math.max(0.0, panel.angle()),
                     2.0
                  );
                  world.addHinge(hinge);
                  HumveeRig.Door door = new HumveeRig.Door(panel, body, hinge);
                  this.doors.add(door);
                  this.setDoor(panel.mesh(), false);
                  if (variant.bike() && panel.mesh().equals("stand")) {
                     world.exemptFromGhost(body, true);
                  }
               }

               ArrayList<BodyHandle> members = new ArrayList<>(this.car.bodies());
               this.doors.forEach(d -> members.add(d.body()));
               this.allBodies = List.copyOf(members);
               this.car.ignoreForGroundProbe(this.allBodies);
               this.profile.configureDriveline(this.car);
               if (HumveeSpec.LEDGE_ASSIST_ENABLED) {
                  this.car.enableLedgeAssist(this.profile.ledge(), this.allBodies);
               }

               if (Objects.requireNonNull(contacts) == HumveeRig.InternalContacts.DISABLED) {
                  world.excludeInternalContacts(this.bodies());
               } else {
                  this.configureMountedContacts();
               }

               if (world.backendOptions().compactSuspension()) {
                  this.car.compactSuspension();
               }

               this.assemblyReady = true;
               this.latched.clear();

               for (HumveeRig.Door door : this.doors) {
                  this.latchIfClosed(door);
               }

               if (panelsMode == HumveeRig.PanelsMode.FUSED) {
                  world.coalesceRigidCuboids(this.car.chassis());
               }
            } catch (Error | RuntimeException var16) {
               this.close();
               throw var16;
            }
         }

         if (variant.bike()) {
            try {
               this.bike = new BikeDynamics(world, this.car, this.engine, this.profile);
               this.bikeSlices(2);
            } catch (Error | RuntimeException var15) {
               this.close();
               throw var15;
            }
         } else {
            for (WheeledVehicle.Wheel wheel : this.car.wheels()) {
               world.setAxialSweep(wheel.body());
            }

            this.crashWatch = new RiderCrashWatch(world, this.car.chassis(), variant, d -> this.car.obstacleAhead(d, 0.8));
            this.impactWatch = new ImpactWatch(world.config().fixedStep(), variant.bodyMin(), variant.bodyMax(), d -> {
               BodyState s = world.state(this.car.chassis());
               return ShapeProjection.range(world.definition(this.car.chassis()), s, d).maximum() - d.dot(s.position());
            });
         }
      }
   }

   private void configureMountedContacts() {
      BodyDefinition chassis = this.world.definition(this.car.chassis());

      for (WheeledVehicle.Wheel wheel : this.car.wheels()) {
         Vec3 hub = wheel.definition().hub();

         for (ShapeChild leaf : chassis.shapes()) {
            CollisionBox box = bounds(leaf, Vec3.ZERO);
            boolean bearing = leaf.elementId().startsWith("chassis/body/")
               && box.maximum().y() < 0.9670235151515151
               && touches(box, CollisionBox.centered(hub, new Vec3(0.17692575, 0.52734375, 0.52734375)));
            if (bearing) {
               this.world.excludeContact(this.car.chassis(), leaf.elementId(), wheel.body(), "tire");
            }
         }

         if (wheel.steering() != null) {
            for (BodyHandle mount : List.of(wheel.steering().carriage(), wheel.steering().knuckle())) {
               this.world.excludeBodyContact(this.car.chassis(), mount);
               this.world.excludeBodyContact(mount, wheel.body());
            }

            this.world.excludeBodyContact(wheel.steering().carriage(), wheel.steering().knuckle());
         }
      }

      for (HumveeRig.Door door : this.doors) {
         for (ShapeChild a : chassis.shapes()) {
            for (ShapeChild b : this.world.definition(door.body()).shapes()) {
               if (touches(bounds(a, Vec3.ZERO), bounds(b, door.spec().pivot()))) {
                  this.world.excludeContact(this.car.chassis(), a.elementId(), door.body(), b.elementId());
               }
            }
         }
      }

      for (int i = 0; i < this.doors.size(); i++) {
         for (int j = i + 1; j < this.doors.size(); j++) {
            HumveeRig.Door a = this.doors.get(i);
            HumveeRig.Door bx = this.doors.get(j);

            for (ShapeChild sa : this.world.definition(a.body()).shapes()) {
               for (ShapeChild sb : this.world.definition(bx.body()).shapes()) {
                  if (touches(bounds(sa, a.spec().pivot()), bounds(sb, bx.spec().pivot()))) {
                     this.world.excludeContact(a.body(), sa.elementId(), bx.body(), sb.elementId());
                  }
               }
            }
         }
      }
   }

   private static CollisionBox bounds(ShapeChild leaf, Vec3 origin) {
      BodyDefinition d = new BodyDefinition("leaf", List.of(leaf), null, origin, Quat.IDENTITY, Vec3.ZERO, Vec3.ZERO, 0.0, 0.0);
      return CollisionBox.of(d, new BodyState(origin, Quat.IDENTITY, origin, Vec3.ZERO, Vec3.ZERO, false));
   }

   private static boolean touches(CollisionBox a, CollisionBox b) {
      double margin = 0.002;
      return a.minimum().x() < b.maximum().x() + margin
         && b.minimum().x() < a.maximum().x() + margin
         && a.minimum().y() < b.maximum().y() + margin
         && b.minimum().y() < a.maximum().y() + margin
         && a.minimum().z() < b.maximum().z() + margin
         && b.minimum().z() < a.maximum().z() + margin;
   }

   public WheeledVehicle car() {
      return this.car;
   }

   public HumveeVariant variant() {
      return this.variant;
   }

   public VehicleProfile profile() {
      return this.profile;
   }

   public List<HumveeRig.Door> doors() {
      return List.copyOf(this.doors);
   }

   public void setClimbAssist(boolean enabled) {
      this.climbWanted = enabled;
      this.applyClimb();
   }

   public boolean climbAssist() {
      return this.climbWanted;
   }

   public void setClimbMode(boolean arcade) {
      this.climbWanted = HumveeSpec.LEDGE_ASSIST_ENABLED;
      this.climbGentle = !arcade && !this.variant.bike();
      this.applyClimb();
   }

   public boolean climbGentle() {
      return this.climbGentle;
   }

   private void applyClimb() {
      boolean on = this.climbWanted && !this.climbDrowned;
      if (on != this.car.ledgeAssistEnabled() || on && this.climbGentleApplied != this.climbGentle) {
         this.climbGentleApplied = this.climbGentle;
         this.car.enableLedgeAssist(on ? (this.climbGentle ? this.profile.ledge().asGentle() : this.profile.ledge()) : null, this.bodies());
      }
   }

   public List<BodyHandle> bodies() {
      if (this.allBodies != null) {
         return this.allBodies;
      } else {
         ArrayList<BodyHandle> r = new ArrayList<>(this.car.bodies());
         this.doors.forEach(d -> r.add(d.body()));
         return List.copyOf(r);
      }
   }

   public List<BodyHandle> physicalBodies() {
      return this.bodies().stream().filter(h -> !this.world.welded(h)).toList();
   }

   public HumveePowertrain engine() {
      return this.engine;
   }

   public HumveePowertrain.Output output() {
      return this.output;
   }

   public void input(HumveeRig.Input value) {
      this.input = Objects.requireNonNull(value);
      this.released = false;
   }

   public HumveeRig.Input input() {
      return this.input;
   }

   public void push(double forceX, double forceZ, double x, double y, double z, int steps) {
      if (Double.isFinite(forceX + forceZ + x + y + z) && steps > 0 && this.released) {
         this.pushX = forceX;
         this.pushZ = forceZ;
         this.pushPx = x;
         this.pushPy = y;
         this.pushPz = z;
         this.pushSteps = steps;
         if (this.bike != null) {
            this.bike.walk(steps);
         }
      }
   }

   public boolean pushed() {
      return this.pushSteps > 0 && this.released;
   }

   private void applyPush() {
      if (this.pushSteps > 0) {
         this.pushSteps--;
         if (this.released && !this.world.frozen(this.car.chassis())) {
            BodyState hull = this.world.state(this.car.chassis());
            double fx = this.pushX;
            double fz = this.pushZ;
            Vec3 at;
            if (this.bike != null) {
               Vec3 f = hull.rotation().rotate(Vec3.Z);
               double fh = Math.hypot(f.x(), f.z());
               if (fh < 0.3) {
                  return;
               }

               double along = (fx * f.x() + fz * f.z()) / fh;
               fx = along * f.x() / fh;
               fz = along * f.z() / fh;
               at = hull.centerOfMass();
            } else {
               at = new Vec3(this.pushPx, this.pushPy, this.pushPz);
            }

            double force = Math.hypot(fx, fz);
            if (!(force < 1.0E-6)) {
               Vec3 v = hull.linearVelocity();
               double fade = Math.max(0.0, Math.min(1.0, (1.5 - (v.x() * fx + v.z() * fz) / force) / 0.5));
               if (fade > 0.0) {
                  this.world.addForceAtPoint(this.car.chassis(), new Vec3(fx * fade, 0.0, fz * fade), at);
               }
            }
         } else {
            this.pushSteps = 0;
         }
      }
   }

   public void releaseDriver() {
      this.input = HumveeRig.Input.parked();
      this.released = true;
      this.car.drive(0.0);
      if (this.bike != null) {
         this.bike.release();
      } else {
         this.applyBrakes();
      }
   }

   private void applyBrakes() {
      if (this.pushed()) {
         this.car.brakeByLoad(0.015 * this.variant.curbMass() * 9.80665 * this.profile.wheelRadius() / this.profile.wheelCount(), 0.0);
      } else {
         this.car
            .brakeByLoad(
               this.profile.fixedBrake() + (!this.input.parking() && !this.engineOffHold() ? 0.0 : this.profile.parkingBrake()),
               this.input.brake() * this.profile.pedalBrake()
            );
      }
   }

   public boolean engineOffHold() {
      return !this.engine.running() && Math.abs(this.speed()) < 1.5;
   }

   public boolean open(String mesh) {
      return this.opened.getOrDefault(mesh, false);
   }

   public void setDoor(String mesh, boolean open) {
      if (!this.detached(mesh) && (this.righting == null || !this.righting.active())) {
         this.leanSince = Long.MIN_VALUE;
         this.idleSince = Long.MIN_VALUE;
         HumveeRig.Door door = this.doors.stream().filter(d -> d.spec().mesh().equals(mesh)).findFirst().orElseThrow();
         if (this.world.welded(door.body())) {
            if (!open) {
               this.opened.put(mesh, false);
               return;
            }

            this.world.separateHinge(door.hinge().id());
         }

         if (open) {
            this.world.setHingeLimits(door.hinge().id(), door.hinge().minAngle(), door.hinge().maxAngle());
            this.latched.remove(mesh);
            this.catching.remove(mesh);
            this.closing.remove(mesh);
         } else if (this.opened.getOrDefault(mesh, false) && !mesh.equals("stand")) {
            this.closing.add(mesh);
         }

         if (open) {
            this.held.put(mesh, door.spec().angle());
         } else {
            this.held.remove(mesh);
         }

         this.seated.remove(mesh);
         this.knocked.remove(mesh);
         this.lastAngle.remove(mesh);
         this.world.setHingeServo(new HingeServo(door.hinge(), PANEL_SERVO, open ? door.spec().angle() : 0.0));
         this.opened.put(mesh, open);
         if (!open) {
            this.latchIfClosed(door);
         }
      }
   }

   public void holdDoor(String mesh, double angle) {
      if (!Double.isFinite(angle)) {
         throw new IllegalArgumentException("Door angle");
      } else if (Math.abs(angle) < 0.03) {
         this.setDoor(mesh, false);
      } else {
         this.setDoor(mesh, true);
         if (this.open(mesh)) {
            HumveeRig.Door door = this.doors.stream().filter(d -> d.spec().mesh().equals(mesh)).findFirst().orElseThrow();
            this.hold(door, angle);
         }
      }
   }

   public Map<String, Double> doorHolds() {
      TreeMap<String, Double> out = new TreeMap<>();

      for (HumveeRig.Door door : this.doors) {
         Double hold = this.held.get(door.spec().mesh());
         if (hold != null && this.open(door.spec().mesh()) && !this.detached(door.spec().mesh()) && Math.abs(hold - door.spec().angle()) > 0.001) {
            out.put(door.spec().mesh(), hold);
         }
      }

      return out;
   }

   private void hold(HumveeRig.Door door, double angle) {
      HingeDefinition hinge = door.hinge();
      double hold = Math.max(hinge.minAngle(), Math.min(hinge.maxAngle(), angle));
      this.held.put(door.spec().mesh(), hold);
      this.world.setHingeServo(new HingeServo(hinge, PANEL_SERVO, hold));
   }

   private void holdOpen(HumveeRig.Door door) {
      String mesh = door.spec().mesh();
      if (!mesh.equals("stand") && !this.detached(mesh) && !this.world.welded(door.body())) {
         Double hold = this.held.get(mesh);
         if (hold != null) {
            double angle = this.world.hingeAngle(door.hinge().id());
            Double previous = this.lastAngle.put(mesh, angle);
            double rate = previous == null ? 0.0 : (angle - previous) / (this.world.config().fixedStep() * this.covered);
            double off = angle - hold;
            if (!this.seated.contains(mesh)) {
               if (Math.abs(off) < 0.1 && Math.abs(rate) < 0.3 && previous != null) {
                  this.seated.add(mesh);
               }
            } else if (Math.abs(angle) < 0.03) {
               this.setDoor(mesh, false);
            } else {
               if (Math.abs(off) > 0.1) {
                  this.knocked.add(mesh);
                  this.hold(door, angle - Math.copySign(0.1, off));
               } else if (this.knocked.contains(mesh) && (Math.abs(rate) < 0.3 || rate * off <= 0.0)) {
                  this.knocked.remove(mesh);
                  this.hold(door, angle);
               }
            }
         }
      }
   }

   private void latchIfClosed(HumveeRig.Door door) {
      String mesh = door.spec().mesh();
      if (!this.detached(mesh)) {
         if (!this.latched.contains(mesh)) {
            double angle = Math.abs(this.world.hingeAngle(door.hinge().id()));
            if (!(angle > 0.02)) {
               BodyState chassis = this.world.state(this.car.chassis());
               BodyState panel = this.world.state(door.body());
               double spin = panel.angularVelocity().subtract(chassis.angularVelocity()).dot(chassis.rotation().rotate(door.spec().axis()));
               if (!(Math.abs(spin) > 0.15)) {
                  if (angle > 0.005) {
                     if (this.catching.add(mesh)) {
                        this.world.setHingeLimits(door.hinge().id(), 0.0, 0.0);
                     }
                  } else {
                     if (this.assemblyReady && this.panelsMode == HumveeRig.PanelsMode.FUSED) {
                        this.world.weldHinge(door.hinge().id());
                     } else {
                        this.world.setHingeLimits(door.hinge().id(), 0.0, 0.0);
                     }

                     this.catching.remove(mesh);
                     this.latched.add(mesh);
                     if (this.closing.remove(mesh)) {
                        this.slams.add(mesh);
                     }
                  }
               }
            }
         }
      }
   }

   public List<String> takeSlams() {
      if (this.slams.isEmpty()) {
         return List.of();
      } else {
         List<String> out = List.copyOf(this.slams);
         this.slams.clear();
         return out;
      }
   }

   public void setOccupied(boolean[] seats) {
      if (seats.length != this.variant.seats().size()) {
         throw new IllegalArgumentException("Seat count");
      } else {
         this.occupied = (boolean[])seats.clone();
      }
   }

   public int seatCount() {
      return this.occupied.length;
   }

   public BikeDynamics bike() {
      return this.bike;
   }

   public boolean anyOccupied() {
      for (boolean seat : this.occupied) {
         if (seat) {
            return true;
         }
      }

      return false;
   }

   public RiderCrash takeRiderCrash() {
      return this.crashWatch == null ? null : this.crashWatch.take();
   }

   public ImpactWatch.Impact takeImpact() {
      return this.impactWatch == null ? null : this.impactWatch.take();
   }

   public VehicleRighting righting() {
      if (this.righting == null) {
         this.righting = new VehicleRighting(this.world, this);
      }

      return this.righting;
   }

   public boolean overturned() {
      return VehicleRighting.overturned(this.variant, this.world.state(this.car.chassis()).rotation());
   }

   public double speed() {
      BodyState s = this.world.state(this.car.chassis());
      return s.linearVelocity().dot(s.rotation().rotate(Vec3.Z));
   }

   public void setWade(double front, double rear, double max) {
      if (!Double.isFinite(front + rear + max)) {
         throw new IllegalArgumentException("Wade");
      } else {
         this.wadeFront = Math.max(0.0, front);
         this.wadeRear = Math.max(0.0, rear);
         this.wadeMax = Math.max(0.0, max);
      }
   }

   public double wade() {
      return this.wadeMax;
   }

   public boolean flooded() {
      return this.flooded;
   }

   private WaterDrag.Kind waterKind() {
      if (this.variant.bike()) {
         return WaterDrag.Kind.BIKE;
      } else {
         return this.variant != HumveeVariant.BRDM2 && this.variant != HumveeVariant.BTR80UP && this.variant != HumveeVariant.BTR80A
            ? WaterDrag.Kind.WHEELED
            : WaterDrag.Kind.AMPHIBIOUS;
      }
   }

   private double waterWidth() {
      if (Double.isNaN(this.waterWidth)) {
         double x = 0.0;

         for (WheeledVehicle.Wheel wheel : this.car.wheels()) {
            x = Math.max(x, Math.abs(wheel.definition().hub().x()));
         }

         this.waterWidth = 2.0 * x + this.profile.wheelWidth();
      }

      return this.waterWidth;
   }

   private void applyWater() {
      WaterDrag.Kind kind = this.waterKind();
      double radius = this.profile.wheelRadius();
      double stall = WaterDrag.stallDepth(kind, radius);
      this.flooded = false;
      if (!(this.wadeMax <= 0.0)) {
         BodyState v = this.world.state(this.car.chassis());
         Vec3 velocity = v.linearVelocity();
         double speed = Math.hypot(velocity.x(), velocity.z());
         if (!(speed < 0.02)) {
            double ahead = velocity.dot(v.rotation().rotate(Vec3.Z)) >= 0.0 ? this.wadeFront : this.wadeRear;
            double depth = 0.7 * ahead + 0.3 * this.wadeMax;
            double mass = this.variant.curbMass();
            double dt = this.world.config().fixedStep();
            double force = WaterDrag.limit(WaterDrag.force(kind, this.waterWidth(), depth, speed, mass, radius), mass, speed, dt);
            if (force > 0.0) {
               this.world.addForce(this.car.chassis(), new Vec3(-velocity.x() / speed * force, 0.0, -velocity.z() / speed * force));
            }
         }
      }
   }

   private void bikeSlices(int slices) {
      if (slices != this.bikeSlices) {
         this.bikeSlices = slices;

         for (BodyHandle body : this.bodies()) {
            if (!this.world.welded(body)) {
               this.world.setSliceCap(body, this.world.config().fixedStep() / slices * 1.0001);
            }
         }
      }
   }

   private void settle() {
      boolean parked = (this.input.parking() || this.engineOffHold() || this.variant == HumveeVariant.BM21 || this.variant == HumveeVariant.HIMARS)
         && this.input.throttle() == 0.0
         && !this.pushed()
         && (this.righting == null || !this.righting.active())
         && (this.bike == null || !this.occupied[0] && this.bike.idle())
         && this.water.submerged() <= 0.0;
      if (this.settled == null) {
         this.settled = this.variant.bike() ? new SettleWatch(0.15, Math.toRadians(8.0)) : new SettleWatch();
      }

      if (this.settled.due(this.world, this.car.chassis(), parked && !this.variant.bike() ? this.panelBodies() : List.of(), parked)) {
         List<BodyHandle> debris = this.debrisBodies();
         this.world.sleep(this.bodies().stream().filter(b -> !debris.contains(b)).toList());
      }
   }

   private List<BodyHandle> panelBodies() {
      if (this.panelBodies == null || this.panelBodies.size() != this.doors.size()) {
         this.panelBodies = this.doors.stream().map(HumveeRig.Door::body).toList();
      }

      return this.panelBodies;
   }

   private boolean atRest() {
      return REST_SKIP
         && this.bike == null
         && !this.engine.running()
         && this.output.rpm() == 0.0
         && this.world.sleeping(this.car.chassis())
         && !this.world.frozen(this.car.chassis())
         && !this.pushed()
         && (this.righting == null || !this.righting.active())
         && this.wadeMax <= 0.0
         && this.water.submerged() <= 0.0
         && this.water.flooded() <= 0.0
         && this.engineWater.box() <= 0.0
         && this.engineWater.cylinder() <= 0.0
         && this.car.steeringSettled()
         && !this.car.ledgeClimbing();
   }

   private boolean posedStep() {
      if (POSED_SKIP && this.bike == null && this.world.frozen(this.car.chassis()) && (this.righting == null || !this.righting.active())) {
         if (++this.posedSteps >= 6) {
            this.posedSteps = 0;
            this.covered = 6;
            return false;
         } else {
            this.output = this.engine.step(this.world.config().fixedStep(), this.input.throttle(), this.posedShaft, this.posedSpeed, this.input.parking());
            if (this.engineFailed) {
               this.engine.stop();
            }

            return true;
         }
      } else {
         this.posedSteps = 5;
         this.covered = 1;
         return false;
      }
   }

   public boolean idleStep() {
      if (!IDLE_STEPS) {
         return false;
      } else if (this.posedSteps < 5 && this.covered == 6) {
         return this.posedStep();
      } else if (this.idleSince != Long.MIN_VALUE
         && this.restSkipped < 5
         && this.world.allQuietSince((int)this.idleSince)
         && (this.input == this.restInput || this.input.equals(this.restInput))
         && !this.engine.running()
         && this.pushSteps <= 0) {
         this.restSkipped++;
         this.car.restLedgeAssist();
         return true;
      } else {
         return false;
      }
   }

   public void beforeStep() {
      int wakes = this.world.wakes();
      this.idleSince = Long.MIN_VALUE;
      if (!this.posedStep()) {
         if (this.atRest() && (this.input == this.restInput || this.input.equals(this.restInput))) {
            if (this.restSteps >= 240) {
               if (++this.restSkipped < 6) {
                  this.car.restLedgeAssist();
                  this.idleSince = wakes;
                  return;
               }

               this.restSkipped = 0;
               if (this.leanSince != Long.MIN_VALUE && this.world.allQuietSince((int)this.leanSince)) {
                  this.stepWater();
                  this.car.updateLedgeAssist(0.0);
                  this.idleSince = wakes;
                  return;
               }

               this.leanSince = REST_LEAN ? wakes : Long.MIN_VALUE;
               this.fullPass();
               return;
            }

            this.restSteps++;
         } else {
            this.restSteps = 0;
            this.restSkipped = 0;
            this.restInput = this.input;
         }

         this.leanSince = Long.MIN_VALUE;
         this.fullPass();
      }
   }

   private void fullPass() {
      this.settle();
      this.applyWater();
      if (this.righting != null && this.righting.active()) {
         this.righting.beforeStep();
      }

      if (this.crashWatch != null) {
         this.crashWatch.observe(this.righting != null && this.righting.active() || this.car.ledgeClimbing());
      }

      if (this.impactWatch != null) {
         BodyState hull = this.world.state(this.car.chassis());
         this.impactWatch.rub(this.car.wallRub());
         this.impactWatch
            .observe(
               hull.position(),
               hull.rotation(),
               hull.linearVelocity(),
               this.righting != null && this.righting.active() || this.car.ledgeClimbing(),
               this.world.frozen(this.car.chassis()),
               this.input.brake() > 0.1 || this.input.parking()
            );
      }

      this.stepWater();
      this.applyPush();
      if (this.bike != null) {
         this.output = this.bike
            .beforeStep(this.input, this.occupied[0], this.engineFailed || this.gearboxFailed || this.runningGearFailed, this.righting != null && this.righting.active());
         this.bikeSlices(this.bike.fallen() && !this.occupied[0] ? 1 : (Math.abs(this.speed()) > 0.5 ? 4 : 2));
         this.bikeStand();
      } else {
         boolean roofLoad = this.world.state(this.car.chassis()).rotation().rotate(Vec3.Y).y() < 0.0;
         if (roofLoad != this.roofLoadBudget) {
            for (HumveeRig.Door door : this.doors) {
               if (!this.detached(door.spec().mesh()) && !this.world.welded(door.body())) {
                  this.world.setJointIterations(door.hinge().id(), roofLoad ? 48 : 0, roofLoad ? 16 : 0);
               }
            }

            this.roofLoadBudget = roofLoad;
         }

         for (HumveeRig.Door doorx : this.doors) {
            if (!this.open(doorx.spec().mesh())) {
               this.latchIfClosed(doorx);
            } else {
               this.holdOpen(doorx);
            }
         }

         BodyState hull = this.world.state(this.car.chassis());
         double shaftSpeed = 0.0;
         Vec3 up = hull.rotation().rotate(Vec3.Y);

         for (WheeledVehicle.Wheel wheel : this.car.wheels()) {
            if (this.car.attached(wheel)) {
               BodyState w = this.world.state(wheel.body());
               Vec3 hub = hull.worldPoint(wheel.definition().hub());
               shaftSpeed = Math.max(shaftSpeed, Math.abs(w.linearVelocity().subtract(hull.pointVelocity(hub)).dot(up)));
            }
         }

         if (shaftSpeed > 0.35) {
            this.fastSuspension = true;
            this.slowSuspensionSeconds = 0.0;
         } else if (this.fastSuspension) {
            this.slowSuspensionSeconds = shaftSpeed < 0.08 ? this.slowSuspensionSeconds + this.world.config().fixedStep() : 0.0;
            if (this.slowSuspensionSeconds >= 0.12) {
               this.fastSuspension = false;
            }
         }

         this.car.setSuspensionDampingScale(this.fastSuspension ? this.profile.fastDampingRatio() / this.profile.dampingRatio() : 1.0);
         double restingLimit = this.car.restingPrecision() ? 0.25 : 0.1;
         boolean quiet = (this.input.parking() || this.engineOffHold())
            && this.input.throttle() == 0.0
            && !this.pushed()
            && hull.linearVelocity().lengthSquared() < restingLimit * restingLimit
            && hull.angularVelocity().lengthSquared() < restingLimit * restingLimit;
         if (quiet && !this.car.restingPrecision()) {
            for (WheeledVehicle.Wheel wheelx : this.car.wheels()) {
               if (this.car.attached(wheelx)) {
                  BodyState state = this.world.state(wheelx.body());
                  Vec3 hub = hull.worldPoint(wheelx.definition().hub());
                  if (state.linearVelocity().subtract(hull.pointVelocity(hub)).lengthSquared() > 0.0016) {
                     quiet = false;
                     break;
                  }
               }
            }
         }

         this.restingSeconds = quiet ? this.restingSeconds + this.world.config().fixedStep() : 0.0;
         boolean precision = quiet && (this.car.restingPrecision() || this.restingSeconds >= 0.25);
         int iterations = this.restingSeconds >= 0.9 ? 96 : (this.restingSeconds >= 0.5 ? 64 : 32);
         this.car.setRestingPrecision(precision, iterations, iterations / 2);
         boolean moving = hull.linearVelocity().lengthSquared() > 0.01 || hull.angularVelocity().lengthSquared() > 0.01;
         if (!this.world.sleeping(this.car.chassis()) && (moving || !this.world.config().sleeping())) {
            Vec3 weight = this.world.config().gravity().multiply(this.profile.occupantMass());

            for (int i = 0; i < this.occupied.length; i++) {
               if (this.occupied[i]) {
                  this.world.addForceAtPoint(this.car.chassis(), weight, hull.worldPoint(this.variant.seatWeightPoint(i)));
               }
            }
         }

         double speed = this.speed();
         double omega = 0.0;

         for (WheeledVehicle.Wheel wheelxx : this.car.wheels()) {
            if (this.car.attached(wheelxx) && (!this.profile.rearDrive() || wheelxx.steering() == null)) {
               BodyHandle axle = wheelxx.steering() == null ? this.car.chassis() : wheelxx.steering().knuckle();
               BodyState a = this.world.state(axle);
               omega += this.world.state(wheelxx.body()).angularVelocity().subtract(a.angularVelocity()).dot(a.rotation().rotate(Vec3.X))
                  / this.profile.drivenWheels();
            }
         }

         this.posedShaft = omega;
         this.posedSpeed = speed;
         this.output = this.engine.step(this.world.config().fixedStep(), this.input.throttle(), omega, speed, this.input.parking());
         if (this.engineFailed) {
            this.engine.stop();
         }

         double torque = !this.engineFailed && !this.gearboxFailed && !this.runningGearFailed ? this.output.torquePerWheel() * this.enginePower * this.engineWater.power() : 0.0;
         this.car.drive(torque);
         this.car.setDriverBraking(this.input.brake() > 0.05 || this.input.parking());
         this.car
            .updateLedgeAssist(
               this.engine.running() && !this.engineFailed && !this.gearboxFailed && !this.runningGearFailed ? this.input.throttle() * (this.engine.reverse() ? -1 : 1) : 0.0
            );
         this.applyBrakes();
         double authority = this.profile.steeringAuthority(speed, this.car.maximumSteeringAngle())
            * WaterDrag.steeringFactor(this.wadeMax, this.profile.wheelRadius());
         double advance = this.profile.maxCenterSteering() / this.profile.secondsToLock() * this.world.config().fixedStep() * this.covered;
         double delta = this.input.steering() * authority - this.steeringTarget;
         if (!this.engineOffHold() && !this.released) {
            this.steeringTarget = this.steeringTarget + Math.max(-advance, Math.min(advance, delta));
         }

         this.car.steer(this.steeringTarget);
         BodyState state = this.world.state(this.car.chassis());
         Vec3 v = state.linearVelocity();
         double speedNow = v.length();
         if (speedNow > 0.01) {
            this.world.addForce(this.car.chassis(), v.multiply(-this.profile.dragCoefficient() * speedNow));
         }

         if (this.profile.rearDrive()) {
            this.stabilityAid(state, this.input.steering());
         }

         if (this.variant == HumveeVariant.QUAD) {
            this.quadRollAid(state);
         } else if (this.bike == null && ROLL_MOMENT > 0.0) {
            this.rollAid(state);
         }

         if (this.flatTyres > 0 && speedNow > 0.05) {
            this.world
               .addForce(
                  this.car.chassis(),
                  v.multiply(
                     -BulletRules.flatDrag(this.variant.curbMass(), this.flatTyres, this.profile.wheelCount()) / speedNow * Math.min(1.0, speedNow / 0.5)
                  )
               );
         }
      }
   }

   private void stepWater() {
      double dt = this.world.config().fixedStep() * this.covered;
      if (this.waterMass < 0.0) {
         this.waterMass = 0.0;

         for (BodyHandle b : this.car.bodies()) {
            if (!this.world.welded(b)) {
               this.waterMass = this.waterMass + this.world.aggregateMass(b).mass();
            }
         }
      }

      boolean open = false;

      for (HumveeRig.Door d : this.doors) {
         String mesh = d.spec().mesh();
         if (!mesh.equals("stand") && (this.open(mesh) || this.detached(mesh))) {
            open = true;
            break;
         }
      }

      double throttle = this.input.throttle() * (this.engine.reverse() ? -0.6 : 1.0);
      boolean turning = this.engine.running() && !this.engineFailed && !this.engineWater.locked();
      this.water.step(this.world, this.car.chassis(), this.waterMass, dt, open, turning, throttle * this.engineWater.power(), this.input.steering());
      boolean drowned = this.climbDrowned ? this.water.submerged() > 0.4 : this.water.submerged() > 0.5;
      double floats = this.water.floats();
      if (!Double.isNaN(floats)) {
         drowned = false;
      }

      if (drowned != this.climbDrowned) {
         this.climbDrowned = drowned;
         this.applyClimb();
      }

      this.car.afloat(floats);
      if (this.waterAuthority) {
         double depth = this.water.field() == WaterField.NONE
            ? Double.NaN
            : this.water.depthAt(this.world.state(this.car.chassis()), EngineIntake.point(this.variant));
         this.engineWater.step(dt, EngineIntake.submerged(depth, this.speed()), this.output.rpm(), turning);
         if (this.engineWater.locked() && this.engine.running()) {
            this.engine.stop();
         }
      }
   }

   private void quadRollAid(BodyState state) {
      if (!this.released && (this.righting == null || !this.righting.active()) && !this.world.sleeping(this.car.chassis())) {
         Vec3 f = state.rotation().rotate(Vec3.Z);
         Vec3 up = state.rotation().rotate(Vec3.Y);
         double fh = Math.hypot(f.x(), f.z());
         if (!(fh < 0.3) && !(up.y() < 0.25)) {
            if (Double.isNaN(this.quadRollInertia)) {
               double mass = 0.0;

               for (BodyHandle body : this.physicalBodies()) {
                  mass += this.world.definition(body).mass().mass();
               }

               this.quadRollInertia = this.world.definition(this.car.chassis()).mass().inertia().zz() + mass * 0.58 * 0.58;
               this.quadRollLimit = QUAD_ROLL_MOMENT * mass * 9.80665 * Math.abs(QuadSpec.HUB_X);
            }

            Vec3 right = new Vec3(-f.z() / fh, 0.0, f.x() / fh);
            Vec3 upRef = Vec3.Y.subtract(f.multiply(f.y())).normalized();
            double roll = Math.atan2(up.dot(right), up.dot(upRef));
            double excess = Math.signum(roll) * Math.max(0.0, Math.abs(roll) - QUAD_ROLL_DEAD);
            if (excess != 0.0) {
               double rate = state.angularVelocity().dot(f);
               double k = 36.0;
               double c = 12.0;
               double moment = Math.max(-this.quadRollLimit, Math.min(this.quadRollLimit, -this.quadRollInertia * (k * excess + c * rate)));
               this.world.addTorque(this.car.chassis(), f.multiply(moment));
            }
         }
      }
   }

   private void rollAid(BodyState state) {
      if (!this.released && this.engine.running() && (this.righting == null || !this.righting.active()) && !this.world.sleeping(this.car.chassis())) {
         Vec3 f = state.rotation().rotate(Vec3.Z);
         Vec3 up = state.rotation().rotate(Vec3.Y);
         double fh = Math.hypot(f.x(), f.z());
         if (!(fh < 0.3) && !(up.y() < 0.25) && !(up.y() > 0.965)) {
            if (Double.isNaN(this.rollInertia)) {
               double mass = 0.0;
               double track = 0.0;

               for (BodyHandle body : this.physicalBodies()) {
                  mass += this.world.definition(body).mass().mass();
               }

               for (WheeledVehicle.Wheel wheel : this.car.wheels()) {
                  track = Math.max(
                     track, Math.abs(state.rotation().conjugate().rotate(this.world.state(wheel.body()).position().subtract(state.position())).x())
                  );
               }

               this.rollInertia = this.world.definition(this.car.chassis()).mass().inertia().zz() + mass * track * track * 0.5;
               this.rollLimit = ROLL_MOMENT * mass * 9.80665 * track;
            }

            Vec3 right = new Vec3(-f.z() / fh, 0.0, f.x() / fh);
            Vec3 upRef = Vec3.Y.subtract(f.multiply(f.y())).normalized();
            double roll = Math.atan2(up.dot(right), up.dot(upRef));
            double excess = Math.signum(roll) * Math.max(0.0, Math.abs(roll) - ROLL_DEAD);
            if (excess != 0.0) {
               double rate = state.angularVelocity().dot(f);
               double k = 25.0;
               double c = 10.0;
               double moment = Math.max(-this.rollLimit, Math.min(this.rollLimit, -this.rollInertia * (k * excess + c * rate)));
               this.world.addTorque(this.car.chassis(), f.multiply(moment));
            }
         }
      }
   }

   private void stabilityAid(BodyState state, double steeringInput) {
      double steerShare = 1.0 - Math.abs(steeringInput) / 0.15;
      if (!(steerShare <= 0.0) && !this.released && this.engine.running()) {
         Vec3 local = state.rotation().conjugate().rotate(state.linearVelocity());
         if (!(local.z() < 8.0)) {
            double beta = Math.atan2(local.x(), local.z());
            double excess = Math.max(0.0, Math.min(0.6, Math.abs(beta) - STABILITY_DEAD_ZONE));
            Vec3 up = state.rotation().rotate(Vec3.Y);
            double yawRate = state.angularVelocity().dot(up);
            double inertia = this.world.definition(this.car.chassis()).mass().inertia().yy();
            this.world.addTorque(this.car.chassis(), up.multiply(steerShare * inertia * (5.0 * excess * Math.signum(beta) - 2.5 * yawRate)));
         }
      }
   }

   private void bikeStand() {
      for (HumveeRig.Door door : this.doors) {
         if (door.spec().mesh().equals("stand") && !this.detached("stand")) {
            boolean down = this.bike.standWanted();
            if (down != this.open("stand")) {
               if (!down && this.world.welded(door.body())) {
                  this.world.separateHinge(door.hinge().id());
               }

               this.setDoor("stand", down);
            }

            if (!this.open("stand")) {
               this.latchIfClosed(door);
            } else if (!this.world.welded(door.body()) && this.panelsMode == HumveeRig.PanelsMode.FUSED && this.assemblyReady) {
               BodyState chassis = this.world.state(this.car.chassis());
               BodyState panel = this.world.state(door.body());
               double spin = panel.angularVelocity().subtract(chassis.angularVelocity()).dot(chassis.rotation().rotate(door.spec().axis()));
               if (Math.abs(this.world.hingeAngle(door.hinge().id()) - door.spec().angle()) < 0.01 && Math.abs(spin) < 0.2) {
                  this.world.weldHinge(door.hinge().id());
               }
            }
         }
      }
   }

   public void recoil(HumveeWeaponSystem.Weapon weapon, Vec3 point, Vec3 direction) {
      HumveePhysicalRecoil.Profile profile = HumveePhysicalRecoil.profile(this.variant, weapon);
      if (profile.impulse() != 0.0) {
         this.recoil.fire(this.car.chassis(), point, direction, profile.impulse(), profile.duration());
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         if (this.recoil != null) {
            this.recoil.close();
         }

         if (this.righting != null) {
            this.righting.close();
         }

         if (this.bike != null) {
            this.bike.close();
         }

         try (PhysicsWorld.AggregateDeferral teardown = this.world.deferAggregates()) {
            for (BodyHandle body : this.detachedWeapons.values()) {
               this.world.removeBody(body);
            }

            this.detachedWeapons.clear();

            for (int i = this.doors.size() - 1; i >= 0; i--) {
               HumveeRig.Door d = this.doors.get(i);
               if (!this.detached(d.spec().mesh())) {
                  this.world.removeJoint(d.hinge().id());
               }

               this.world.removeBody(d.body());
            }

            this.doors.clear();
            this.car.close();
         }
      }
   }

   public record Door(HumveeSpec.Panel spec, BodyHandle body, HingeDefinition hinge) {
   }

   public record Input(double throttle, double brake, double steering, boolean parking, boolean stunt) {
      public Input(double throttle, double brake, double steering, boolean parking) {
         this(throttle, brake, steering, parking, false);
      }

      public Input(double throttle, double brake, double steering, boolean parking, boolean stunt) {
         if (Double.isFinite(throttle)
            && Double.isFinite(brake)
            && Double.isFinite(steering)
            && !(throttle < 0.0)
            && !(throttle > 1.0)
            && !(brake < 0.0)
            && !(brake > 1.0)
            && !(Math.abs(steering) > 1.0)) {
            this.throttle = throttle;
            this.brake = brake;
            this.steering = steering;
            this.parking = parking;
            this.stunt = stunt;
         } else {
            throw new IllegalArgumentException("Vehicle input");
         }
      }

      public static HumveeRig.Input parked() {
         return new HumveeRig.Input(0.0, 0.0, 0.0, true);
      }
   }

   public static enum InternalContacts {
      ENABLED,
      DISABLED;
   }

   public static enum PanelsMode {
      ARTICULATED,
      FUSED;
   }
}
