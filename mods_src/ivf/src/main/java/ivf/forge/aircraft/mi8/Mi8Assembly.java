package ivf.forge.aircraft.mi8;

import ivf.aircraft.heli.HelicopterFlightModel;
import ivf.aircraft.helictl.HelicopterArcadeFlight;
import ivf.aircraft.helictl.HelicopterControlState;
import ivf.aircraft.helictl.HelicopterControls;
import ivf.aircraft.helictl.HelicopterInstruments;
import ivf.aircraft.mi8.Mi8Airframe;
import ivf.aircraft.mi8.Mi8Definition;
import ivf.aircraft.mi8.Mi8DamageModel;
import ivf.aircraft.mi8.Mi8Drive;
import ivf.aircraft.mi8.Mi8Flight;
import ivf.aircraft.mi8.Mi8Geometry;
import ivf.aircraft.mi8.Mi8Loadout;
import ivf.aircraft.mi8.Mi8Part;
import ivf.aircraft.mi8.Mi8Points;
import ivf.aircraft.mi8.Mi8Spec;
import ivf.aircraft.mi8.Mi8Stores;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.ForgeTerrainBridge;
import ivf.forge.aircraft.Su25Debris;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.aircraft.frame.AircraftBreakup;
import ivf.forge.aircraft.frame.AircraftGroundStrike;
import ivf.forge.aircraft.frame.AircraftNetwork;
import ivf.forge.aircraft.frame.Surface;
import ivf.forge.aircraft.helictl.HelicopterControlServer;
import ivf.forge.aircraft.helictl.Helicopters;
import ivf.forge.aircraft.helictl.RotorBreak;
import ivf.forge.aircraft.helictl.RotorStrike;
import ivf.forge.aircraft.rotorwash.RotorWash;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.ParkedPoseGate;
import ivf.humvee.VehiclePoseBuffer;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.BlockColliderCache;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Mat3;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldSnapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Mi8Assembly implements VehicleWorld.Airborne {
   public static final double RUNAWAY_SPEED = 200.0;
   public static final double RUNAWAY_OMEGA = 20.0;
   public static final double RUNAWAY_TIP = 120.0;
   public static final double ENTITY_REACH = 18.0;
   static final Logger LOG = LoggerFactory.getLogger("ivf-mi8");
   private final Mi8Entity entity;
   private final VehicleWorld owner;
   private final Mi8Airframe airframe;
   private final BodyHandle fuselage;
   private final boolean client;
   private final ForgeAssemblyBinding binding;
   private final List<BodyHandle> bodies;
   private final VehiclePoseBuffer timeline = new VehiclePoseBuffer();
   private final ParkedPoseGate publication = new ParkedPoseGate();
   private Map<String, BodyState> last = Map.of();
   private long step = -1L;
   private final Mi8Sounds sounds;
   private final boolean[] aboard = new boolean[Mi8Network.CREW];
   private Mi8Flight model;
   private HelicopterControlState controls;
   private final double[] motion = new double[16];
   private double groundY = Double.NaN;
   private double heldRotor = Double.NaN;
   private double unburnt;
   private boolean onGround = true;
   private long instrumentsAt = Long.MIN_VALUE;
   private double inertiaMass = -1.0;
   private int inertiaBroken = -1;
   private AircraftGroundStrike strike;
   private final RotorStrike mainStrike = new RotorStrike(1.2, Mi8Geometry.ROTOR_RADIUS);
   private final RotorStrike tailStrike = new RotorStrike(0.30, Mi8Geometry.TAIL_ROTOR_RADIUS);
   private final RotorBreak rotorBreak = new RotorBreak(5, Mi8Drive.ROTOR_RPM, Mi8Drive.TAIL_RATIO, -1);
   private double turning;
   private final VehicleWorld.Drivable drivable;
   private HelicopterControlState ownControls;
   private HelicopterInstruments ownInstruments;
   private long ownSequence;
   public static volatile Function<Mi8Assembly, HelicopterArcadeFlight.Input> ARCADE;

   public Mi8Assembly(Mi8Entity entity, VehicleWorld owner) {
      this.entity = entity;
      this.owner = owner;
      PhysicsWorld world = owner.physics();
      this.client = entity.level().isClientSide;
      this.sounds = this.client ? null : new Mi8Sounds(this, entity.getUUID());
      Vec3 origin = new Vec3(entity.getX(), entity.getY(), entity.getZ());
      this.model = this.client ? null : new Mi8Flight(true);
      Object tag = world.tagHooks(entity);

      try {
         this.airframe = new Mi8Airframe(world, entity.physicsId(), origin, entity.initialRotation(), Vec3.ZERO, Vec3.ZERO);
      } finally {
         world.tagHooks(tag);
      }

      if (!this.client) {
         entity.restoreStructure(this.airframe.contacts());
      }

      try {
         this.bodies = this.airframe.bodies();
         this.fuselage = this.airframe.fuselage();
         this.airframe.fuel(entity.fuel());
         this.airframe.outriggers(entity.variant());

         for (int i = 0; i < entity.loadout().stations(); i++) {
            Loadout.Slot st = entity.loadout().slot(i);
            if (!st.empty()) {
               this.airframe.store(i, st, entity.loadout());
            }
         }

         for (BodyHandle b : this.bodies) {
            world.limitRunaways(b, 200.0, 20.0, 120.0);
         }

         if (!this.client) {
            entity.restorePhysics(world, this.bodies, this.fuselage);
            this.model.restore(entity.drive());
            Mi8Flight.restoreControls(HelicopterControlServer.state(entity), entity.drive());
            this.groundY = this.surface(origin.add(entity.initialRotation().rotate(Mi8Points.ROTOR_HUB)));
            this.airframe.flight(this::flight);
         }

         this.binding = new ForgeAssemblyBinding(world, entity, this.fuselage, this.bodies);
         this.binding.entityReach(18.0);
      } catch (Error | RuntimeException var11) {
         this.airframe.close();
         throw var11;
      }

      if (this.client) {
         this.timeline.serverTimeline();
         this.binding.renderTimeline(this.timeline, owner::clientRenderTick);
      }

      if (!this.client) {
         entity.crew().restart();
      }

      this.drivable = new Mi8Assembly.Flying();
      owner.attach(this);
   }

   private void flight(Mi8Airframe airframe, PhysicsWorld world, double dt) {
      HelicopterControlState c = this.controls;
      if (c != null && this.model != null) {
         airframe.motion(Mi8Part.FUSELAGE, this.motion, 0);
         airframe.brakes(Mi8Flight.wheelBrakes(c.commandPitch()));
         boolean boom = !airframe.broken(Mi8Part.TAIL_BOOM);
         this.model.slice(dt, this.motion, 0, c, boom && airframe.tailRotorIntact());
         if (airframe.rotorIntact() && !this.entity.wrecked()) {
            if (this.model.carries) {
               airframe.carry(world, this.model);
            } else {
               double f = Math.abs(this.model.fuselageFx) + Math.abs(this.model.fuselageFy) + Math.abs(this.model.fuselageFz);
               double t = Math.abs(this.model.fuselageTx) + Math.abs(this.model.fuselageTy) + Math.abs(this.model.fuselageTz);
               if (f > 1.0 || t > 1.0) {
                  world.forceAndTorqueInSlice(
                     this.fuselage,
                     this.model.fuselageFx,
                     this.model.fuselageFy,
                     this.model.fuselageFz,
                     this.model.fuselageTx,
                     this.model.fuselageTy,
                     this.model.fuselageTz
                  );
               }

               if (boom && Math.abs(this.model.tailFx) + Math.abs(this.model.tailFy) + Math.abs(this.model.tailFz) > 1.0) {
                  world.forceInSlice(
                     airframe.body(Mi8Part.TAIL_BOOM),
                     this.model.tailFx,
                     this.model.tailFy,
                     this.model.tailFz,
                     this.model.tailPx,
                     this.model.tailPy,
                     this.model.tailPz
                  );
               }
            }
         }
      }
   }

   @Override
   public void beforeStep() {
      if (!this.client && this.model != null) {
         this.entity.damage().apply();
         this.controls = HelicopterControlServer.state(this.entity);
         this.prepare();
      }
   }

   private void prepare() {
      PhysicsWorld world = this.owner.physics();
      double m = 0.0;
      double x = 0.0;
      double y = 0.0;
      double z = 0.0;

      for (Mi8Part p : Mi8Part.values()) {
         if (this.airframe.attached(p)) {
            MassProperties mass = world.aggregateMass(this.airframe.body(p));
            Vec3 c = mass.center();
            m += mass.mass();
            x += mass.mass() * c.x();
            y += mass.mass() * c.y();
            z += mass.mass() * c.z();
         }
      }

      int broken = this.broken();
      if (Math.abs(m - this.inertiaMass) > 0.5 || broken != this.inertiaBroken) {
         Vec3 c = new Vec3(x / m, y / m, z / m);
         Mat3 inertia = Mat3.ZERO;

         for (Mi8Part px : Mi8Part.values()) {
            if (this.airframe.attached(px)) {
               MassProperties mass = world.aggregateMass(this.airframe.body(px));
               Vec3 d = mass.center().subtract(c);
               inertia = inertia.add(mass.inertia())
                  .add(Mat3.diagonal(d.dot(d), d.dot(d), d.dot(d)).add(Mat3.outer(d, d).multiply(-1.0)).multiply(mass.mass()));
            }
         }

         this.model.setInertia(m, inertia);
         this.inertiaMass = m;
         this.inertiaBroken = broken;
      }

      if (world.sleeping(this.fuselage)
         && Math.abs(this.model.fuselageFx)
               + Math.abs(this.model.fuselageFy)
               + Math.abs(this.model.fuselageFz)
               + Math.abs(this.model.fuselageTx)
               + Math.abs(this.model.fuselageTy)
               + Math.abs(this.model.fuselageTz)
            > 2.0
         && this.airframe.rotorIntact()
         && !this.entity.wrecked()) {
         world.activate(this.bodies);
      }

      HelicopterFlightModel fm = this.model.model();
      if (!this.airframe.tailRotorIntact() && !fm.tailRotorLost()) {
         fm.loseTailRotor();
      }

      if (this.airframe.broken(Mi8Part.TAIL_BOOM)) {
         for (String n : Mi8Flight.TAIL_SURFACES) {
            fm.loseSurface(n);
         }
      }

      double held = this.drive().held();
      if (Double.compare(held, this.heldRotor) != 0) {
         this.heldRotor = held;
         fm.holdRotorSpeed(held);
      }

      this.model.prepare(x / m, y / m, z / m, this.groundY, this.onGround, Math.max(0.0, this.airframe.fuel() - this.unburnt));
   }

   public Mi8Flight flightModel() {
      return this.model;
   }

   boolean onWheels() {
      return this.onGround;
   }

   private double surface(Vec3 p) {
      return Surface.top(this.entity.level(), p.x(), p.z());
   }

   public VehicleWorld owner() {
      return this.owner;
   }

   public Mi8Airframe airframe() {
      return this.airframe;
   }

   public Mi8Drive drive() {
      return this.entity.drive();
   }

   public BodyHandle fuselage() {
      return this.fuselage;
   }

   public VehiclePoseBuffer timeline() {
      return this.owner.drawnTimeline(this.entity, this.timeline);
   }

   public Mi8Entity entity() {
      return this.entity;
   }

   @Override
   public List<BodyHandle> bodies() {
      return this.bodies;
   }

   @Override
   public List<List<BodyHandle>> flyingGroups() {
      boolean any = false;

      for (Mi8Part p : Mi8Part.values()) {
         any |= this.airframe.broken(p);
      }

      if (!any) {
         return List.of(this.bodies);
      } else {
         ArrayList<BodyHandle> main = new ArrayList<>();
         ArrayList<List<BodyHandle>> out = new ArrayList<>();
         out.add(main);
         EnumMap<Mi8Part, List<BodyHandle>> pieces = new EnumMap<>(Mi8Part.class);

         for (Mi8Part p : Mi8Part.values()) {
            Mi8Part piece = this.airframe.pieceOf(p);
            if (piece == null) {
               main.add(this.airframe.body(p));
            } else {
               pieces.computeIfAbsent(piece, k -> new ArrayList<>()).add(this.airframe.body(p));
            }
         }

         for (List<BodyHandle> group : pieces.values()) {
            out.add(List.copyOf(group));
         }

         return List.copyOf(out);
      }
   }

   @Override
   public ForgeAssemblyBinding binding() {
      return this.binding;
   }

   @Override
   public void afterTick(List<WorldSnapshot> history) {
      PhysicsWorld world = this.owner.physics();
      WorldSnapshot now = world.snapshot();
      LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>();

      for (BodyHandle b : this.bodies) {
         poses.put(b.id(), now.bodies().get(b.id()));
      }

      this.last = Map.copyOf(poses);
      this.step = now.step();
      BodyState root = now.bodies().get(this.fuselage.id());
      if (!this.client) {
         this.tickFlight(root);
      }

      for (int i = 0; i < this.aboard.length; i++) {
         boolean in = this.entity.crewMember(i) != null;
         if (in != this.aboard[i]) {
            this.airframe.crew(i, in);
            this.aboard[i] = in;
         }
      }

      this.entity.crew().afterTick(history, world);
      this.entity.damage().tick();
      this.entity.warnings().tick();
      this.entity.positionPassengers();
      if (this.sounds != null && this.entity.level() instanceof ServerLevel level) {
         this.sounds.tick(level, root);
      }

      if (this.airframe.integrity(Mi8Part.FUSELAGE).failed()) {
         this.entity.structureFailed();
      }

      if (!this.client) {
         this.breakTick(world, root);
      }

      AircraftNetwork.scrapes(this.entity, this.airframe.contacts());
      Mi8Drive d = this.drive();
      Mi8Assembly.Telemetry telemetry = new Mi8Assembly.Telemetry(
         this.crew(), (int)Math.round(d.rotorRpm()), d.phase(0).ordinal() | d.phase(1).ordinal() << 2, this.broken()
      );
      boolean parked = this.entity.getPassengers().isEmpty() && !d.anyRunning() && d.rotor() < 0.02;
      if (this.publication.shouldSend(this.entity.level().getGameTime(), this.last, telemetry, parked)) {
         Mi8Network.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> this.entity), this.packet(history));
      }
   }

   private void checkRotors(PhysicsWorld world, BodyState root) {
      Mi8Drive d = this.drive();
      ServerLevel level = (ServerLevel)this.entity.level();
      this.rotorBreak.tick(level);
      double speed = Math.max(this.turning, d.rotor());
      if (speed < 0.01 || this.entity.wrecked() || !this.airframe.rotorIntact()) {
         this.mainStrike.reset();
         this.tailStrike.reset();
         return;
      }

      boolean main = this.mainStrike.main(this.entity, root, Mi8Geometry.ROTOR_HUB,
         5.0655 - Mi8Geometry.ROTOR_HUB.y(), Mi8Flight.DATA.rotor().shaftTilt() - d.flapLongitudinal(), d.flapLateral(),
         this.mainStrike.mi8Cone(d.rotorRpm(), this.model.model().rotorThrust()));
      BodyHandle boom = this.airframe.body(Mi8Part.TAIL_BOOM);
      boolean tail = this.airframe.tailRotorIntact() && this.tailStrike.tail(this.entity, world.state(boom),
         Mi8Geometry.TAIL_ROTOR_HUB, Mi8Geometry.TAIL_ROTOR_PLANE_X);
      if (!main && !tail) return;
      if (main) this.rotorBreak.strike(level, this.entity, this.mainStrike.point(), speed, false);
      if (tail) this.rotorBreak.strike(level, this.entity, this.tailStrike.point(), speed, true);

      Mi8Damage damage = this.entity.damage();
      if (tail) {
         damage.model().set(Mi8DamageModel.System.TAIL_ROTOR, Mi8DamageModel.System.TAIL_ROTOR.reserve);
         this.entity.breakup().shed(world, List.of(new AircraftBreakup.Loose(Su25Debris.Kind.MI8_TAIL_ROTOR, boom, 1, 1, null)));
      }
      if (main) {
         damage.model().set(Mi8DamageModel.System.ROTOR, Mi8DamageModel.System.ROTOR.reserve);
         d.rotor(0);
         this.turning = speed;
      }
      damage.apply();
      LOG.info("Mi8 {} rotor strike: main={}, tail={}", this.entity.physicsId(), main, tail);
   }

   private void breakTick(PhysicsWorld world, BodyState root) {
      double surface = Surface.top(this.entity.level(), root.centerOfMass().x(), root.centerOfMass().z());
      if (this.strike == null) {
         ArrayList<AircraftGroundStrike.Part> parts = new ArrayList<>();

         for (Mi8Part part : Mi8Part.values()) {
            parts.add(
               new AircraftGroundStrike.Part(
                  part.key().substring(1),
                  this.airframe.body(part),
                  () -> this.airframe.broken(part),
                  part == Mi8Part.FUSELAGE ? null : () -> this.entity.damage().tear(part),
                  part.gear() ? 1.35 : 1.0
               )
            );
         }

         this.strike = new AircraftGroundStrike(this.entity, AircraftGroundStrike.HELICOPTER, parts, why -> this.entity.wreck().destroy(why, true));
      }

      this.checkRotors(world, root);
      this.strike.tick(world, surface, this.entity.wreckStage().destroyed() && this.entity.wreckStage() != Su25Wreck.Stage.BURNING);
      boolean intact = this.airframe.rotorIntact() && !this.entity.wrecked();
      if (!intact && (this.turning > 0.25 || (this.turning >= 0.01 && this.entity.damage().failed(Mi8DamageModel.System.ROTOR)))) {
         ArrayList<AircraftBreakup.Loose> loose = new ArrayList<>();
         if (this.mainStrike.point() != null) {
            this.rotorBreak.fragments(loose, this.mainStrike, root, this.fuselage, Su25Debris.Kind.MI8_BLADE,
               9.25, this.turning, this.entity.level().random);
         } else {
            this.rotorBreak.breakAtHub((ServerLevel)this.entity.level(), this.entity, root.worldPoint(Mi8Geometry.ROTOR_HUB), this.turning);
            this.blades(loose, this.turning);
         }
         this.entity.breakup().shed(world, loose);
      }

      this.turning = intact ? this.drive().rotor() : 0.0;
      this.entity.breakup().tick(this, world, this.fuselage, surface);
   }

   void blades(List<AircraftBreakup.Loose> out, double turn) {
      AircraftBreakup.blades(
         out,
         Su25Debris.Kind.MI8_BLADE,
         this.fuselage,
         Mi8Geometry.ROTOR_HUB,
         3,
         5,
         9.0,
         3.0 + 11.0 * Math.min(1.0, turn),
         Mi8Spec.ROTOR.clockwise() ? -1 : 1,
         0.8,
         this.entity.level().random
      );
   }

   double turning() {
      return this.turning;
   }

   private void tickFlight(BodyState root) {
      HelicopterFlightModel fm = this.model.model();
      Mi8Drive d = this.drive();
      this.model.publish(d);
      if (!this.airframe.rotorIntact() || this.entity.wrecked()) {
         d.rotor(0.0);
      }

      this.groundY = this.surface(root.worldPoint(Mi8Points.ROTOR_HUB));
      this.onGround = this.entity.standsOnWheels();
      this.unburnt = this.unburnt + this.model.takeBurnt();
      if (this.unburnt >= 1.0 || this.unburnt > 0.0 && this.airframe.fuel() - this.unburnt <= 0.0) {
         double left = Math.max(0.0, this.airframe.fuel() - this.unburnt);
         if (this.airframe.fuel() > 0.0) {
            this.airframe.fuel(left);
         }

         this.unburnt = 0.0;
      }

      if (this.controls != null && !this.entity.getPassengers().isEmpty()) {
         long now = this.entity.level().getGameTime();
         double dt = this.instrumentsAt == Long.MIN_VALUE ? 0.05 : Math.max(0.05, (now - this.instrumentsAt) * 0.05);
         this.instrumentsAt = now;
         HelicopterControlServer.publish(this.entity, this.instruments(dt));
      }

      double thrust = fm.rotorThrust();
      if (this.airframe.rotorIntact() && !this.entity.wrecked() && fm.rotorSpeed() > 0.02 && thrust > 0.0 && this.model.stepped()) {
         RotorWash.emit(
            this.entity.level(),
            root.worldPoint(Mi8Points.ROTOR_HUB),
            this.model.discNormal(),
            Mi8Flight.DATA.rotor().radius(),
            thrust,
            fm.density(),
            root.linearVelocity()
         );
      }
   }

   public HelicopterInstruments instruments(double dt) {
      HelicopterControlState c = this.controls != null ? this.controls : HelicopterControlServer.state(this.entity);
      return this.model.instruments(dt, c, this.airframe.fuel(), 2025.0, Mi8Definition.INSTANCE.limits().radarMax());
   }

   void wreck() {
      if (this.model != null) {
         this.model.model().failEngine(0);
         this.model.model().failEngine(1);
      }

      this.airframe.loseRotor();
   }

   public void launch(Vec3 velocity) {
      if (this.client) {
         throw new IllegalStateException("Mi-8 launch on a client");
      } else {
         PhysicsWorld world = this.owner.physics();

         for (BodyHandle b : this.bodies) {
            BodyState s = world.state(b);
            world.restoreLoosePose(b, new BodyState(s.position(), s.rotation(), s.centerOfMass(), velocity, Vec3.ZERO, true));
         }

         this.startEnginesForTest();
         this.onGround = false;
         Vec3 hub = world.state(this.fuselage).worldPoint(Mi8Points.ROTOR_HUB);
         this.groundY = this.surface(hub);
         this.beforeStep();
         world.readMotion(this.fuselage, this.motion, 0);
         this.model.settle(this.motion, 0, this.controls, 1.0);
      }
   }

   public void startEnginesForTest() {
      if (this.client) {
         throw new IllegalStateException("Mi-8 engines on a client");
      } else {
         this.model.model().startEngines();
         HelicopterControlState c = HelicopterControlServer.state(this.entity);
         HelicopterControls p = c.pilot();
         c.set(
            new HelicopterControls(
               p.collective(),
               p.trimPitch(),
               p.trimRoll(),
               p.trimPedals(),
               p.trimPitch(),
               p.trimRoll(),
               p.trimPedals(),
               new float[]{1.0F, 1.0F},
               3,
               p.aids(),
               false,
               false
            )
         );
         this.model.publish(this.drive());
      }
   }

   private List<Optional<UUID>> crew() {
      ArrayList<Optional<UUID>> out = new ArrayList<>();

      for (int i = 0; i < Mi8Network.CREW; i++) {
         LivingEntity m = this.entity.crewMember(i);
         out.add(Optional.ofNullable(m == null ? null : m.getUUID()));
      }

      return out;
   }

   private int broken() {
      int m = 0;

      for (Mi8Part p : Mi8Part.values()) {
         if (this.airframe.broken(p)) {
            m |= 1 << p.ordinal();
         }
      }

      return m;
   }

   public Mi8Network.State packet(List<WorldSnapshot> history) {
      ArrayList<Su25Network.Pose> frames = new ArrayList<>();

      for (WorldSnapshot shot : history.isEmpty() ? List.of(this.owner.physics().snapshot()) : history) {
         ArrayList<Su25Network.Part> parts = new ArrayList<>();

         for (BodyHandle b : this.bodies) {
            BodyState s = shot.bodies().get(b.id());
            parts.add(new Su25Network.Part(s.position(), s.rotation()));
         }

         BodyState root = shot.bodies().get(this.fuselage.id());
         frames.add(new Su25Network.Pose(shot.step(), root.linearVelocity(), root.angularVelocity(), parts));
      }

      Mi8Drive d = this.drive();
      return new Mi8Network.State(
         this.entity.getId(),
         this.entity.getUUID(),
         frames,
         this.crew(),
         (float)d.rotorRpm(),
         (float)d.tailRpm(),
         (float)d.flapLongitudinal(),
         (float)d.flapLateral(),
         new int[]{d.phase(0).ordinal(), d.phase(1).ordinal()},
         new float[]{(float)d.gas(0), (float)d.gas(1)},
         (float)this.airframe.fuel(),
         this.broken(),
         this.stations()
      );
   }

   private List<Su25Network.Station> stations() {
      ArrayList<Su25Network.Station> out = new ArrayList<>();

      for (int i = 0; i < Mi8Loadout.SLOTS; i++) {
         out.add(Su25Network.Station.of(this.entity.loadout().slot(i)));
      }

      return out;
   }

   private void replicateStores(Mi8Network.State state) {
      Mi8Loadout loadout = this.entity.loadout();

      for (int i = 0; i < loadout.stations(); i++) {
         Su25Network.Station want = state.stations().get(i);
         Loadout.Slot have = loadout.slot(i);
         boolean same = want.store().isEmpty() ? have.empty() : !have.empty() && have.type().id().equals(want.store()) && have.rounds() == want.rounds();
         if (!same) {
            StoreType type = Mi8Stores.byId(want.store());
            Loadout.Slot slot = !want.store().isEmpty() && type != null
               ? new Loadout.Slot(type, Math.min(type.rounds(), want.rounds()), 0.0)
               : Loadout.Slot.EMPTY;
            loadout.set(i, slot);
            this.airframe.store(i, slot, loadout);
         }
      }
   }

   void storeChanged(int station) {
      Object tag = this.owner.physics().tagHooks(this.entity);

      try {
         this.airframe.store(station, this.entity.loadout().slot(station), this.entity.loadout());
      } finally {
         this.owner.physics().tagHooks(tag);
      }
   }

   void variantChanged() {
      Object tag = this.owner.physics().tagHooks(this.entity);

      try {
         this.airframe.outriggers(this.entity.variant());

         for (int i = 0; i < Mi8Loadout.SLOTS; i++) {
            this.airframe.store(i, this.entity.loadout().slot(i), this.entity.loadout());
         }
      } finally {
         this.owner.physics().tagHooks(tag);
      }
   }

   public void receive(Mi8Network.State state) {
      if (this.client && this.entity.getUUID().equals(state.uuid())) {
         if (state.poses().get(0).parts().size() != this.bodies.size()) {
            throw new IllegalArgumentException("Mi-8 body inventory");
         } else {
            this.entity.receive(state);
            Object hooks = this.owner.physics().tagHooks(this.entity);

            try {
               this.replicateStores(state);
            } finally {
               this.owner.physics().tagHooks(hooks);
            }

            if (state.poses().get(state.poses().size() - 1).step() > this.step) {
               ArrayList<WorldSnapshot> frames = new ArrayList<>();
               PhysicsWorld world = this.owner.physics();

               for (Su25Network.Pose pose : state.poses()) {
                  LinkedHashMap<String, BodyState> map = new LinkedHashMap<>();

                  for (int i = 0; i < this.bodies.size(); i++) {
                     BodyHandle b = this.bodies.get(i);
                     Su25Network.Part p = pose.parts().get(i);
                     Vec3 center = p.position().add(p.rotation().rotate(world.definition(b).mass().center()));
                     map.put(b.id(), new BodyState(p.position(), p.rotation(), center, pose.velocity(), pose.omega(), true));
                  }

                  frames.add(new WorldSnapshot(world.snapshot().worldId(), 0L, pose.step(), pose.step() * world.config().fixedStep(), map));
               }

               Su25Network.Pose end = state.poses().get(state.poses().size() - 1);
               if (end.velocity().length() < 1.0E-4 && end.omega().length() < 1.0E-4 && frames.size() > 1) {
                  WorldSnapshot rest = frames.get(frames.size() - 1);
                  frames.remove(0);
                  frames.add(new WorldSnapshot(rest.worldId(), 0L, rest.step() + 1L, (rest.step() + 1L) * world.config().fixedStep(), rest.bodies()));
               }

               this.timeline.accept(frames, Set.copyOf(this.bodies), this.owner.arrivalClock());
               this.binding.invalidateRendering();
               this.last = frames.get(frames.size() - 1).bodies();
               this.step = frames.get(frames.size() - 1).step();
            }
         }
      }
   }

   @Override
   public Map<BodyHandle, BodyState> replicaPoses(long clientTick) {
      WorldSnapshot poses = this.timeline.ready(this.bodies)
         ? this.timeline.sample(clientTick, this.fuselage.id()).snapshot()
         : this.owner.physics().snapshot();
      LinkedHashMap<BodyHandle, BodyState> map = new LinkedHashMap<>();

      for (BodyHandle b : this.bodies) {
         map.put(b, poses.bodies().get(b.id()));
      }

      return map;
   }

   @Override
   public void afterClientTick() {
      this.entity.positionPassengers();
   }

   public Vec3 toWorld(Vec3 point) {
      return this.airframe.toWorld(point);
   }

   @Override
   public VehicleWorld.Drivable drivable() {
      return this.drivable;
   }

   public HelicopterInstruments predictedInstruments() {
      return this.ownInstruments;
   }

   public boolean arcadeFlies() {
      Mi8Flight m = this.model;
      return m != null && m.arcadeFlies();
   }

   @Override
   public void release(boolean faulted) {
      this.entity.rememberStructure(this.airframe.contacts());
      if (!this.last.isEmpty()) {
         this.entity.remember(this.last);
      }

      if (!faulted) {
         if (this.sounds != null && this.entity.level() instanceof ServerLevel level) {
            this.sounds.silence(level);
         }

         this.airframe.close();
      }
   }

   private final class Flying implements VehicleWorld.Drivable {
      private final List<String> layout = Mi8Assembly.this.bodies.stream().map(BodyHandle::id).toList();
      private final Map<BodyHandle, Boolean> clear = new HashMap<>();

      @Override
      public Entity entity() {
         return Mi8Assembly.this.entity;
      }

      @Override
      public List<BodyHandle> stepped() {
         return Mi8Assembly.this.bodies;
      }

      @Override
      public List<BodyHandle> held() {
         return Mi8Assembly.this.bodies;
      }

      @Override
      public BodyHandle root() {
         return Mi8Assembly.this.fuselage;
      }

      @Override
      public List<String> layout() {
         return this.layout;
      }

      @Override
      public ForgeAssemblyBinding binding() {
         return Mi8Assembly.this.binding;
      }

      @Override
      public boolean live() {
         return Mi8Assembly.this.owner.attached(Mi8Assembly.this);
      }

      @Override
      public boolean allowed() {
         if (!Mi8Assembly.this.entity.wrecked() && Mi8Assembly.this.airframe.rotorIntact()) {
            for (Mi8Part p : Mi8Part.values()) {
               if (Mi8Assembly.this.airframe.broken(p)) {
                  return false;
               }
            }

            return true;
         } else {
            return false;
         }
      }

      @Override
      public Player driver() {
         return Helicopters.pilot(Mi8Assembly.this.entity) instanceof Player p ? p : null;
      }

      @Override
      public boolean ready() {
         return Mi8Assembly.this.timeline.ready(Mi8Assembly.this.bodies) && Mi8Assembly.this.entity.shown() != null;
      }

      @Override
      public boolean canStart() {
         return VehicleWorld.localInput(Mi8Assembly.this.entity) != null
            && (Mi8Assembly.this.entity.standsOnWheels() || Mi8Assembly.this.entity.shown().rotorRpm() > 0.8 * Mi8Drive.ROTOR_RPM);
      }

      @Override
      public boolean flies() {
         double g = Mi8Assembly.this.groundY;
         return !Double.isFinite(g) || Mi8Assembly.this.owner.physics().state(Mi8Assembly.this.fuselage).position().y() - g > 6.0;
      }

      @Override
      public boolean layTerrain(ForgeTerrainBridge terrain) {
         ForgeTerrainBridge.AirTerrain air = terrain.airTerrain(Mi8Assembly.this.bodies, 150.0);
         if (!air.available()) {
            return false;
         } else {
            boolean ready = true;
            if (air.box() != null) {
               try {
                  ready = terrain.available(air.box()) && terrain.prepareBounds(List.of(air.box()), Collections.singletonList(null)) > 0;
               } catch (BlockColliderCache.UnavailableRegionException var6) {
                  ready = false;
               }
            }

            if (ready) {
               for (BodyHandle b : Mi8Assembly.this.bodies) {
                  if (!Boolean.valueOf(air.clearAir()).equals(this.clear.put(b, air.clearAir()))) {
                     Mi8Assembly.this.owner.physics().setClearAir(b, air.clearAir());
                  }
               }
            }

            return ready;
         }
      }

      @Override
      public Object input() {
         BodyState root = Mi8Assembly.this.owner.physics().state(Mi8Assembly.this.fuselage);
         Mi8Assembly.this.groundY = Mi8Assembly.this.surface(root.worldPoint(Mi8Points.ROTOR_HUB));
         Mi8Assembly.this.onGround = Mi8Assembly.this.entity.standsOnWheels();
         return VehicleWorld.localInput(Mi8Assembly.this.entity);
      }

      @Override
      public void step(Object input) {
         HelicopterControlState c = Mi8Assembly.this.ownControls;
         if (c != null && Mi8Assembly.this.model != null) {
            if (input == null) {
               c.assistedHandsOff();
            } else {
               c.accept(++Mi8Assembly.this.ownSequence, (HelicopterControls)input);
            }

            Mi8Assembly.this.controls = c;
            Mi8Assembly.this.prepare();
            Function<Mi8Assembly, HelicopterArcadeFlight.Input> arcade = Mi8Assembly.ARCADE;
            Mi8Assembly.this.model.arcade(arcade != null && input != null ? arcade.apply(Mi8Assembly.this) : null);
         }
      }

      @Override
      public void afterSteps() {
         if (Mi8Assembly.this.model != null) {
            Mi8Assembly.this.model.publish(Mi8Assembly.this.entity.drive());
            if (!Mi8Assembly.this.airframe.rotorIntact()) {
               Mi8Assembly.this.entity.drive().rotor(0.0);
            }

            Mi8Assembly.this.unburnt = Mi8Assembly.this.unburnt + Mi8Assembly.this.model.takeBurnt();
            if (Mi8Assembly.this.unburnt >= 1.0 || Mi8Assembly.this.unburnt > 0.0 && Mi8Assembly.this.airframe.fuel() - Mi8Assembly.this.unburnt <= 0.0) {
               double left = Math.max(0.0, Mi8Assembly.this.airframe.fuel() - Mi8Assembly.this.unburnt);
               if (Mi8Assembly.this.airframe.fuel() > 0.0) {
                  Mi8Assembly.this.airframe.fuel(left);
               }

               Mi8Assembly.this.unburnt = 0.0;
            }

            Mi8Assembly.this.ownInstruments = Mi8Assembly.this.model
               .instruments(0.05, Mi8Assembly.this.ownControls, Mi8Assembly.this.airframe.fuel(), 2025.0, Mi8Definition.INSTANCE.limits().radarMax());
         }
      }

      @Override
      public void send(Map<String, BodyState> pose, long sequence) {
         LinkedHashMap<Integer, BodyState> packet = new LinkedHashMap<>();

         for (int i = 0; i < this.layout.size(); i++) {
            BodyState s = pose.get(this.layout.get(i));
            if (s != null) {
               packet.put(i, s);
            }
         }

         VehicleNetwork.CHANNEL
            .sendToServer(new VehicleNetwork.AuxDrive(Mi8Assembly.this.entity.getId(), Mi8Assembly.this.entity.getUUID(), sequence, packet, 0));
      }

      @Override
      public void started() {
         Mi8Network.State shown = Mi8Assembly.this.entity.shown();
         if (shown != null) {
            Mi8Drive restored = new Mi8Drive();
            Mi8Drive.Phase[] phases = Mi8Drive.Phase.values();

            for (int i = 0; i < 2; i++) {
               restored.engine(i, phases[Math.max(0, Math.min(phases.length - 1, shown.engines()[i]))], shown.gas()[i]);
            }

            restored.rotor(shown.rotorRpm() / Mi8Drive.ROTOR_RPM);
            Mi8Assembly.this.model = new Mi8Flight(true);
            Mi8Assembly.this.model.restore(restored);
            Mi8Assembly.this.ownControls = new HelicopterControlState(
               Helicopters.engineCount(Mi8Assembly.this.entity), Helicopters.spec(Mi8Assembly.this.entity).afcs()
            );
            if (VehicleWorld.localInput(Mi8Assembly.this.entity) instanceof HelicopterControls given) {
               Mi8Assembly.this.ownControls.set(given);
            }

            Mi8Assembly.this.controls = Mi8Assembly.this.ownControls;
            Mi8Assembly.this.ownSequence = 0L;
            Mi8Assembly.this.heldRotor = Double.NaN;
            Mi8Assembly.this.inertiaMass = -1.0;
            Mi8Assembly.this.inertiaBroken = -1;
            Mi8Assembly.this.unburnt = 0.0;
            Mi8Assembly.this.airframe.fuel(shown.fuel());
            Mi8Assembly.this.airframe.flight(Mi8Assembly.this::flight);
            BodyState root = Mi8Assembly.this.owner.physics().state(Mi8Assembly.this.fuselage);
            Mi8Assembly.this.groundY = Mi8Assembly.this.surface(root.worldPoint(Mi8Points.ROTOR_HUB));
            Mi8Assembly.this.onGround = Mi8Assembly.this.entity.standsOnWheels();
            Mi8Assembly.this.prepare();
            Mi8Assembly.this.owner.physics().readMotion(Mi8Assembly.this.fuselage, Mi8Assembly.this.motion, 0);
            Mi8Assembly.this.model.settle(Mi8Assembly.this.motion, 0, Mi8Assembly.this.controls, 1.0);
         }
      }

      @Override
      public void stopped() {
         Mi8Assembly.this.airframe.flight(null);
         Mi8Assembly.this.model = null;
         Mi8Assembly.this.controls = null;
         Mi8Assembly.this.ownControls = null;
         Mi8Assembly.this.ownInstruments = null;
      }
   }

   private record Telemetry(List<Optional<UUID>> crew, int rotor, int engines, int broken) {
   }
}
