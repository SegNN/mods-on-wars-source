package ivf.forge.aircraft.ah1z;

import ivf.aircraft.ah1z.Ah1zAirframe;
import ivf.aircraft.ah1z.Ah1zDefinition;
import ivf.aircraft.ah1z.Ah1zDamageModel;
import ivf.aircraft.ah1z.Ah1zDrive;
import ivf.aircraft.ah1z.Ah1zFlight;
import ivf.aircraft.ah1z.Ah1zGeometry;
import ivf.aircraft.ah1z.Ah1zHelmetSight;
import ivf.aircraft.ah1z.Ah1zLoadout;
import ivf.aircraft.ah1z.Ah1zPart;
import ivf.aircraft.ah1z.Ah1zPoints;
import ivf.aircraft.ah1z.Ah1zStores;
import ivf.aircraft.heli.HelicopterFlightModel;
import ivf.aircraft.helictl.HelicopterControlState;
import ivf.aircraft.helictl.HelicopterControls;
import ivf.aircraft.helictl.HelicopterInstruments;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Ah1zAssembly implements VehicleWorld.Airborne {
   public static final double RUNAWAY_SPEED = 200.0;
   public static final double RUNAWAY_OMEGA = 20.0;
   public static final double RUNAWAY_TIP = 120.0;
   public static final double ENTITY_REACH = 15.0;
   public static final double SLEW_AZIMUTH = 90.0;
   public static final double SLEW_ELEVATION = 60.0;
   static final Logger LOG = LoggerFactory.getLogger("ivf-ah1z");
   private final Ah1zEntity entity;
   private final VehicleWorld owner;
   private final Ah1zAirframe airframe;
   private final BodyHandle fuselage;
   private final boolean client;
   private final ForgeAssemblyBinding binding;
   private final List<BodyHandle> bodies;
   private final VehiclePoseBuffer timeline = new VehiclePoseBuffer();
   private final ParkedPoseGate publication = new ParkedPoseGate();
   private Map<String, BodyState> last = Map.of();
   private long step = -1L;
   private final Ah1zSounds sounds;
   private double azimuth;
   private double elevation;
   private final boolean[] aboard = new boolean[2];
   private Ah1zFlight model;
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
   private final RotorStrike mainStrike = new RotorStrike(0.9, Ah1zGeometry.ROTOR_RADIUS);
   private final RotorStrike tailStrike = new RotorStrike(0.30, Ah1zGeometry.TAIL_ROTOR_RADIUS);
   private final RotorBreak rotorBreak = new RotorBreak(4, Ah1zDrive.ROTOR_RPM, Ah1zDrive.TAIL_RATIO, 1);
   private double turning;
   private final VehicleWorld.Drivable drivable;
   private HelicopterControlState ownControls;
   private HelicopterInstruments ownInstruments;
   private long ownSequence;

   public Ah1zAssembly(Ah1zEntity entity, VehicleWorld owner) {
      this.entity = entity;
      this.owner = owner;
      PhysicsWorld world = owner.physics();
      this.client = entity.level().isClientSide;
      this.sounds = this.client ? null : new Ah1zSounds(this, entity.getUUID());
      Vec3 origin = new Vec3(entity.getX(), entity.getY(), entity.getZ());
      this.model = this.client ? null : new Ah1zFlight(true);
      Object tag = world.tagHooks(entity);

      try {
         this.airframe = new Ah1zAirframe(world, entity.physicsId(), origin, entity.initialRotation(), Vec3.ZERO, Vec3.ZERO);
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
         this.airframe.ammunition(entity.weapons().gunRounds());

         for (int i = 0; i < Ah1zLoadout.STATIONS; i++) {
            Loadout.Slot s = entity.loadout().slot(i);
            if (!s.empty()) {
               this.airframe.store(i, s, entity.loadout());
            }
         }

         for (BodyHandle b : this.bodies) {
            world.limitRunaways(b, 200.0, 20.0, 120.0);
         }

         if (!this.client) {
            entity.restorePhysics(world, this.bodies, this.fuselage);
            this.model.restore(entity.drive());
            Ah1zFlight.restoreControls(HelicopterControlServer.state(entity), entity.drive());
            this.groundY = this.surface(origin.add(entity.initialRotation().rotate(Ah1zPoints.ROTOR_HUB)));
            this.airframe.flight(this::flight);
         }

         this.binding = new ForgeAssemblyBinding(world, entity, this.fuselage, this.bodies);
         this.binding.entityReach(15.0);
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

      this.drivable = new Ah1zAssembly.Flying();
      owner.attach(this);
   }

   private void flight(Ah1zAirframe airframe, PhysicsWorld world, double dt) {
      HelicopterControlState c = this.controls;
      if (c != null && this.model != null) {
         airframe.motion(Ah1zPart.FUSELAGE, this.motion, 0);
         boolean boom = !airframe.broken(Ah1zPart.TAIL_BOOM);
         this.model.slice(dt, this.motion, 0, c, boom && airframe.tailRotorIntact());
         if (airframe.rotorIntact() && !this.entity.wrecked()) {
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
                  airframe.body(Ah1zPart.TAIL_BOOM),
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

      for (Ah1zPart p : Ah1zPart.values()) {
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

         for (Ah1zPart px : Ah1zPart.values()) {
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

      if (this.airframe.broken(Ah1zPart.TAIL_BOOM)) {
         for (String n : Ah1zFlight.TAIL_SURFACES) {
            fm.loseSurface(n);
         }
      }

      if (this.airframe.broken(Ah1zPart.WING_LEFT)) {
         fm.loseSurface("wing left");
      }

      if (this.airframe.broken(Ah1zPart.WING_RIGHT)) {
         fm.loseSurface("wing right");
      }

      double held = this.drive().held();
      if (Double.compare(held, this.heldRotor) != 0) {
         this.heldRotor = held;
         fm.holdRotorSpeed(held);
      }

      this.model.prepare(x / m, y / m, z / m, this.groundY, this.onGround, Math.max(0.0, this.airframe.fuel() - this.unburnt));
   }

   public Ah1zFlight flightModel() {
      return this.model;
   }

   boolean onSkids() {
      return this.onGround;
   }

   private double surface(Vec3 p) {
      return Surface.top(this.entity.level(), p.x(), p.z());
   }

   public VehicleWorld owner() {
      return this.owner;
   }

   public Ah1zAirframe airframe() {
      return this.airframe;
   }

   public Ah1zDrive drive() {
      return this.entity.drive();
   }

   public BodyHandle fuselage() {
      return this.fuselage;
   }

   public VehiclePoseBuffer timeline() {
      return this.owner.drawnTimeline(this.entity, this.timeline);
   }

   public Ah1zEntity entity() {
      return this.entity;
   }

   @Override
   public List<BodyHandle> bodies() {
      return this.bodies;
   }

   @Override
   public List<List<BodyHandle>> flyingGroups() {
      boolean any = false;

      for (Ah1zPart p : Ah1zPart.values()) {
         any |= this.airframe.broken(p);
      }

      if (!any) {
         return List.of(this.bodies);
      } else {
         ArrayList<BodyHandle> main = new ArrayList<>();
         ArrayList<List<BodyHandle>> out = new ArrayList<>();
         out.add(main);
         EnumMap<Ah1zPart, List<BodyHandle>> pieces = new EnumMap<>(Ah1zPart.class);

         for (Ah1zPart p : Ah1zPart.values()) {
            Ah1zPart piece = this.airframe.pieceOf(p);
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

   public double turretAzimuth() {
      return this.azimuth;
   }

   public double turretElevation() {
      return this.elevation;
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
      this.entity.weapons().tick();
      this.aim(root);
      this.entity.warnings().tick();
      this.entity.positionPassengers();
      if (this.sounds != null && this.entity.level() instanceof ServerLevel level) {
         this.sounds.tick(level, root);
      }

      if (this.airframe.integrity(Ah1zPart.FUSELAGE).failed()) {
         this.entity.structureFailed();
      }

      if (!this.client) {
         this.breakTick(world, root);
      }

      AircraftNetwork.scrapes(this.entity, this.airframe.contacts());
      Ah1zDrive d = this.drive();
      Ah1zAssembly.Telemetry telemetry = new Ah1zAssembly.Telemetry(
         this.crew(),
         (int)Math.round(d.rotorRpm()),
         d.phase(0).ordinal() | d.phase(1).ordinal() << 2,
         (int)Math.round(this.azimuth),
         (int)Math.round(this.elevation),
         this.stations(),
         this.broken()
      );
      boolean parked = this.entity.getPassengers().isEmpty() && !d.anyRunning() && d.rotor() < 0.02;
      if (this.publication.shouldSend(this.entity.level().getGameTime(), this.last, telemetry, parked)) {
         Ah1zNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> this.entity), this.packet(history));
      }
   }

   private void checkRotors(PhysicsWorld world, BodyState root) {
      Ah1zDrive d = this.drive();
      ServerLevel level = (ServerLevel)this.entity.level();
      this.rotorBreak.tick(level);
      double speed = Math.max(this.turning, d.rotor());
      if (speed < 0.01 || this.entity.wrecked() || !this.airframe.rotorIntact()) {
         this.mainStrike.reset();
         this.tailStrike.reset();
         return;
      }

      boolean main = this.mainStrike.main(this.entity, root, Ah1zGeometry.ROTOR_HUB,
         5.143 - Ah1zGeometry.ROTOR_HUB.y(), -d.flapLongitudinal(), d.flapLateral(),
         0.0);
      BodyHandle boom = this.airframe.body(Ah1zPart.TAIL_BOOM);
      boolean tail = this.airframe.tailRotorIntact() && this.tailStrike.tail(this.entity, world.state(boom),
         Ah1zGeometry.TAIL_ROTOR_HUB, Ah1zGeometry.TAIL_ROTOR_PLANE_X);
      if (!main && !tail) return;
      if (main) this.rotorBreak.strike(level, this.entity, this.mainStrike.point(), speed, false);
      if (tail) this.rotorBreak.strike(level, this.entity, this.tailStrike.point(), speed, true);

      Ah1zDamage damage = this.entity.damage();
      if (tail) {
         damage.model().set(Ah1zDamageModel.System.TAIL_ROTOR, Ah1zDamageModel.System.TAIL_ROTOR.reserve);
         this.entity.breakup().shed(world, List.of(new AircraftBreakup.Loose(Su25Debris.Kind.AH1Z_TAIL_ROTOR, boom, 1, 1, null)));
      }
      if (main) {
         damage.model().set(Ah1zDamageModel.System.ROTOR, Ah1zDamageModel.System.ROTOR.reserve);
         d.rotor(0);
         this.turning = speed;
      }
      damage.apply();
      LOG.info("Ah1z {} rotor strike: main={}, tail={}", this.entity.physicsId(), main, tail);
   }

   private void breakTick(PhysicsWorld world, BodyState root) {
      double surface = Surface.top(this.entity.level(), root.centerOfMass().x(), root.centerOfMass().z());
      if (this.strike == null) {
         ArrayList<AircraftGroundStrike.Part> parts = new ArrayList<>();

         for (Ah1zPart part : Ah1zPart.values()) {
            parts.add(
               new AircraftGroundStrike.Part(
                  part.key().substring(1),
                  this.airframe.body(part),
                  () -> this.airframe.broken(part),
                  part == Ah1zPart.FUSELAGE ? null : () -> this.entity.damage().tear(part),
                  part != Ah1zPart.SKID_LEFT && part != Ah1zPart.SKID_RIGHT && part != Ah1zPart.TAIL_SKID ? 1.0 : 1.35
               )
            );
         }

         this.strike = new AircraftGroundStrike(this.entity, AircraftGroundStrike.HELICOPTER, parts, why -> this.entity.wreck().destroy(why, true));
      }

      this.checkRotors(world, root);
      this.strike.tick(world, surface, this.entity.wreckStage().destroyed() && this.entity.wreckStage() != Su25Wreck.Stage.BURNING);
      boolean intact = this.airframe.rotorIntact() && !this.entity.wrecked();
      if (!intact && (this.turning > 0.25 || (this.turning >= 0.01 && this.entity.damage().failed(Ah1zDamageModel.System.ROTOR)))) {
         ArrayList<AircraftBreakup.Loose> loose = new ArrayList<>();
         if (this.mainStrike.point() != null) {
            this.rotorBreak.fragments(loose, this.mainStrike, root, this.fuselage, Su25Debris.Kind.AH1Z_BLADE,
               6.45, this.turning, this.entity.level().random);
         } else {
            this.rotorBreak.breakAtHub((ServerLevel)this.entity.level(), this.entity, root.worldPoint(Ah1zGeometry.ROTOR_HUB), this.turning);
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
         Su25Debris.Kind.AH1Z_BLADE,
         this.fuselage,
         Ah1zGeometry.ROTOR_HUB,
         3,
         4,
         6.4,
         3.0 + 11.0 * Math.min(1.0, turn),
         1,
         0.8,
         this.entity.level().random
      );
   }

   double turning() {
      return this.turning;
   }

   private void tickFlight(BodyState root) {
      HelicopterFlightModel fm = this.model.model();
      Ah1zDrive d = this.drive();
      this.model.publish(d);
      if (!this.airframe.rotorIntact() || this.entity.wrecked()) {
         d.rotor(0.0);
      }

      this.groundY = this.surface(root.worldPoint(Ah1zPoints.ROTOR_HUB));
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
            root.worldPoint(Ah1zPoints.ROTOR_HUB),
            this.model.discNormal(),
            Ah1zFlight.DATA.rotor().radius(),
            thrust,
            fm.density(),
            root.linearVelocity()
         );
      }
   }

   public HelicopterInstruments instruments(double dt) {
      HelicopterControlState c = this.controls != null ? this.controls : HelicopterControlServer.state(this.entity);
      return this.model.instruments(dt, c, this.airframe.fuel(), 1250.0, Ah1zDefinition.INSTANCE.limits().radarMax());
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
         throw new IllegalStateException("AH-1Z launch on a client");
      } else {
         PhysicsWorld world = this.owner.physics();

         for (BodyHandle b : this.bodies) {
            BodyState s = world.state(b);
            world.restoreLoosePose(b, new BodyState(s.position(), s.rotation(), s.centerOfMass(), velocity, Vec3.ZERO, true));
         }

         this.startEnginesForTest();
         this.beforeStep();
         world.readMotion(this.fuselage, this.motion, 0);
         this.model.settle(this.motion, 0, this.controls, 1.0);
      }
   }

   public void startEnginesForTest() {
      if (this.client) {
         throw new IllegalStateException("AH-1Z engines on a client");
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

   private void aim(BodyState root) {
      double wantAzimuth = 0.0;
      double wantElevation = 0.0;
      LivingEntity man = this.entity.crewMember(1);
      if (man == null) {
         man = this.entity.crewMember(0);
      }

      if (man != null && !this.entity.crewUnconscious(man) && !this.entity.wrecked()) {
         double[] look = this.entity.weapons().sensorActive()
            ? this.entity.weapons().turretLook()
            : Ah1zHelmetSight.turretLook(root.rotation(), man.getYRot(), man.getXRot());
         wantAzimuth = look[0];
         wantElevation = look[1];
         wantAzimuth = Math.max(-110.0, Math.min(110.0, wantAzimuth));
         wantElevation = Math.max(-50.0, Math.min(20.9, wantElevation));
      }

      this.azimuth = slew(this.azimuth, wantAzimuth, 4.5);
      this.elevation = slew(this.elevation, wantElevation, 3.0);
   }

   private static double slew(double from, double to, double step) {
      return from + Math.max(-step, Math.min(step, to - from));
   }

   private List<Optional<UUID>> crew() {
      ArrayList<Optional<UUID>> out = new ArrayList<>();

      for (int i = 0; i < 2; i++) {
         LivingEntity m = this.entity.crewMember(i);
         out.add(Optional.ofNullable(m == null ? null : m.getUUID()));
      }

      return out;
   }

   private List<Su25Network.Station> stations() {
      ArrayList<Su25Network.Station> out = new ArrayList<>();

      for (int i = 0; i < Ah1zLoadout.STATIONS; i++) {
         out.add(Su25Network.Station.of(this.entity.loadout().slot(i)));
      }

      return out;
   }

   private int broken() {
      int m = 0;

      for (Ah1zPart p : Ah1zPart.values()) {
         if (this.airframe.broken(p)) {
            m |= 1 << p.ordinal();
         }
      }

      return m;
   }

   public Ah1zNetwork.State packet(List<WorldSnapshot> history) {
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

      Ah1zDrive d = this.drive();
      return new Ah1zNetwork.State(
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
         (float)this.azimuth,
         (float)this.elevation,
         (float)this.airframe.fuel(),
         this.stations(),
         this.broken()
      );
   }

   public void receive(Ah1zNetwork.State state) {
      if (this.client && this.entity.getUUID().equals(state.uuid())) {
         if (state.poses().get(0).parts().size() != this.bodies.size()) {
            throw new IllegalArgumentException("AH-1Z body inventory");
         } else {
            this.entity.receive(state);
            this.azimuth = state.turretAzimuth();
            this.elevation = state.turretElevation();
            Object tag = this.owner.physics().tagHooks(this.entity);

            try {
               this.replicateStores(state);
            } finally {
               this.owner.physics().tagHooks(tag);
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

   private void replicateStores(Ah1zNetwork.State state) {
      Ah1zLoadout loadout = this.entity.loadout();

      for (int i = 0; i < Ah1zLoadout.STATIONS; i++) {
         Su25Network.Station want = state.stations().get(i);
         Loadout.Slot have = loadout.slot(i);
         boolean same = want.store().isEmpty() ? have.empty() : !have.empty() && have.type().id().equals(want.store()) && have.rounds() == want.rounds();
         if (!same) {
            StoreType type = Ah1zStores.byId(want.store());
            Loadout.Slot slot = !want.store().isEmpty() && type != null
               ? new Loadout.Slot(type, Math.min(type.rounds(), want.rounds()), 0.0)
               : Loadout.Slot.EMPTY;
            loadout.set(i, slot);
            this.airframe.store(i, slot, loadout);
         }
      }
   }

   void storeChanged(int station) {
      this.airframe.store(station, this.entity.loadout().slot(station), this.entity.loadout());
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

   @Override
   public void release(boolean faulted) {
      this.entity.weapons().stop();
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
      private final List<String> layout = Ah1zAssembly.this.bodies.stream().map(BodyHandle::id).toList();
      private final Map<BodyHandle, Boolean> clear = new HashMap<>();

      @Override
      public Entity entity() {
         return Ah1zAssembly.this.entity;
      }

      @Override
      public List<BodyHandle> stepped() {
         return Ah1zAssembly.this.bodies;
      }

      @Override
      public List<BodyHandle> held() {
         return Ah1zAssembly.this.bodies;
      }

      @Override
      public BodyHandle root() {
         return Ah1zAssembly.this.fuselage;
      }

      @Override
      public List<String> layout() {
         return this.layout;
      }

      @Override
      public ForgeAssemblyBinding binding() {
         return Ah1zAssembly.this.binding;
      }

      @Override
      public boolean live() {
         return Ah1zAssembly.this.owner.attached(Ah1zAssembly.this);
      }

      @Override
      public boolean allowed() {
         if (!Ah1zAssembly.this.entity.wrecked() && Ah1zAssembly.this.airframe.rotorIntact()) {
            for (Ah1zPart p : Ah1zPart.values()) {
               if (Ah1zAssembly.this.airframe.broken(p)) {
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
         return Helicopters.pilot(Ah1zAssembly.this.entity) instanceof Player p ? p : null;
      }

      @Override
      public boolean ready() {
         return Ah1zAssembly.this.timeline.ready(Ah1zAssembly.this.bodies) && Ah1zAssembly.this.entity.shown() != null;
      }

      @Override
      public boolean canStart() {
         return VehicleWorld.localInput(Ah1zAssembly.this.entity) != null && Ah1zAssembly.this.entity.standsOnWheels();
      }

      @Override
      public boolean layTerrain(ForgeTerrainBridge terrain) {
         ForgeTerrainBridge.AirTerrain air = terrain.airTerrain(Ah1zAssembly.this.bodies, 150.0);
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
               for (BodyHandle b : Ah1zAssembly.this.bodies) {
                  if (!Boolean.valueOf(air.clearAir()).equals(this.clear.put(b, air.clearAir()))) {
                     Ah1zAssembly.this.owner.physics().setClearAir(b, air.clearAir());
                  }
               }
            }

            return ready;
         }
      }

      @Override
      public Object input() {
         BodyState root = Ah1zAssembly.this.owner.physics().state(Ah1zAssembly.this.fuselage);
         Ah1zAssembly.this.groundY = Ah1zAssembly.this.surface(root.worldPoint(Ah1zPoints.ROTOR_HUB));
         Ah1zAssembly.this.onGround = Ah1zAssembly.this.entity.standsOnWheels();
         return VehicleWorld.localInput(Ah1zAssembly.this.entity);
      }

      @Override
      public void step(Object input) {
         HelicopterControlState c = Ah1zAssembly.this.ownControls;
         if (c != null && Ah1zAssembly.this.model != null) {
            if (input == null) {
               c.assistedHandsOff();
            } else {
               c.accept(++Ah1zAssembly.this.ownSequence, (HelicopterControls)input);
            }

            Ah1zAssembly.this.controls = c;
            Ah1zAssembly.this.prepare();
         }
      }

      @Override
      public void afterSteps() {
         if (Ah1zAssembly.this.model != null) {
            Ah1zAssembly.this.model.publish(Ah1zAssembly.this.entity.drive());
            if (!Ah1zAssembly.this.airframe.rotorIntact()) {
               Ah1zAssembly.this.entity.drive().rotor(0.0);
            }

            Ah1zAssembly.this.unburnt = Ah1zAssembly.this.unburnt + Ah1zAssembly.this.model.takeBurnt();
            if (Ah1zAssembly.this.unburnt >= 1.0 || Ah1zAssembly.this.unburnt > 0.0 && Ah1zAssembly.this.airframe.fuel() - Ah1zAssembly.this.unburnt <= 0.0) {
               double left = Math.max(0.0, Ah1zAssembly.this.airframe.fuel() - Ah1zAssembly.this.unburnt);
               if (Ah1zAssembly.this.airframe.fuel() > 0.0) {
                  Ah1zAssembly.this.airframe.fuel(left);
               }

               Ah1zAssembly.this.unburnt = 0.0;
            }

            Ah1zAssembly.this.ownInstruments = Ah1zAssembly.this.model
               .instruments(0.05, Ah1zAssembly.this.ownControls, Ah1zAssembly.this.airframe.fuel(), 1250.0, Ah1zDefinition.INSTANCE.limits().radarMax());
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
            .sendToServer(new VehicleNetwork.AuxDrive(Ah1zAssembly.this.entity.getId(), Ah1zAssembly.this.entity.getUUID(), sequence, packet, 0));
      }

      @Override
      public void started() {
         Ah1zNetwork.State shown = Ah1zAssembly.this.entity.shown();
         if (shown != null) {
            Ah1zDrive restored = new Ah1zDrive();
            Ah1zDrive.Phase[] phases = Ah1zDrive.Phase.values();

            for (int i = 0; i < 2; i++) {
               restored.engine(i, phases[Math.max(0, Math.min(phases.length - 1, shown.engines()[i]))], shown.gas()[i]);
            }

            restored.rotor(shown.rotorRpm() / Ah1zDrive.ROTOR_RPM);
            Ah1zAssembly.this.model = new Ah1zFlight(true);
            Ah1zAssembly.this.model.restore(restored);
            Ah1zAssembly.this.ownControls = new HelicopterControlState(
               Helicopters.engineCount(Ah1zAssembly.this.entity), Helicopters.spec(Ah1zAssembly.this.entity).afcs()
            );
            if (VehicleWorld.localInput(Ah1zAssembly.this.entity) instanceof HelicopterControls given) {
               Ah1zAssembly.this.ownControls.set(given);
            }

            Ah1zAssembly.this.controls = Ah1zAssembly.this.ownControls;
            Ah1zAssembly.this.ownSequence = 0L;
            Ah1zAssembly.this.heldRotor = Double.NaN;
            Ah1zAssembly.this.inertiaMass = -1.0;
            Ah1zAssembly.this.inertiaBroken = -1;
            Ah1zAssembly.this.unburnt = 0.0;
            Ah1zAssembly.this.airframe.fuel(shown.fuel());
            Ah1zAssembly.this.airframe.flight(Ah1zAssembly.this::flight);
            BodyState root = Ah1zAssembly.this.owner.physics().state(Ah1zAssembly.this.fuselage);
            Ah1zAssembly.this.groundY = Ah1zAssembly.this.surface(root.worldPoint(Ah1zPoints.ROTOR_HUB));
            Ah1zAssembly.this.onGround = Ah1zAssembly.this.entity.standsOnWheels();
            Ah1zAssembly.this.prepare();
            Ah1zAssembly.this.owner.physics().readMotion(Ah1zAssembly.this.fuselage, Ah1zAssembly.this.motion, 0);
            Ah1zAssembly.this.model.settle(Ah1zAssembly.this.motion, 0, Ah1zAssembly.this.controls, 1.0);
         }
      }

      @Override
      public void stopped() {
         Ah1zAssembly.this.airframe.flight(null);
         Ah1zAssembly.this.model = null;
         Ah1zAssembly.this.controls = null;
         Ah1zAssembly.this.ownControls = null;
         Ah1zAssembly.this.ownInstruments = null;
      }
   }

   private record Telemetry(List<Optional<UUID>> crew, int rotor, int engines, int azimuth, int elevation, List<Su25Network.Station> stations, int broken) {
   }
}
