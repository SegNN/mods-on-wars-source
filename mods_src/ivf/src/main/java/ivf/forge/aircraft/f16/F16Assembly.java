package ivf.forge.aircraft.f16;

import ivf.aircraft.f16.F110;
import ivf.aircraft.f16.F16Aircraft;
import ivf.aircraft.f16.F16Airframe;
import ivf.aircraft.f16.F16Controls;
import ivf.aircraft.f16.F16Loadout;
import ivf.aircraft.f16.F16Part;
import ivf.aircraft.f16.F16StoreRack;
import ivf.aircraft.f16.F16Stores;
import ivf.aircraft.frame.ArcadeFlight;
import ivf.aircraft.frame.HandedBack;
import ivf.aircraft.gear.LandingGear;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.StoreType;
import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.ForgeTerrainBridge;
import ivf.forge.aircraft.Su25Network;
import ivf.forge.aircraft.Su25Wreck;
import ivf.forge.aircraft.frame.AircraftGroundStrike;
import ivf.forge.aircraft.frame.AircraftNetwork;
import ivf.forge.aircraft.frame.Surface;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.ParkedPoseGate;
import ivf.humvee.VehiclePoseBuffer;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.BlockColliderCache;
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
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class F16Assembly implements VehicleWorld.Airborne {
   public static final double RUNAWAY_SPEED = 320.0;
   public static final double RUNAWAY_OMEGA = 250.0;
   public static final double RUNAWAY_TIP = 150.0;
   public static final double SEA_LEVEL = 63.0;
   public static final double ENTITY_REACH = 14.0;
   static final Logger LOG = LoggerFactory.getLogger("ivf-f16");
   private final F16Entity entity;
   private final VehicleWorld owner;
   private final F16Aircraft aircraft;
   private final BodyHandle fuselage;
   private final boolean client;
   private final ForgeAssemblyBinding binding;
   private final List<BodyHandle> bodies;
   private final VehiclePoseBuffer timeline = new VehiclePoseBuffer();
   private final ParkedPoseGate publication = new ParkedPoseGate();
   private Map<String, BodyState> last = Map.of();
   private long step = -1L;
   private final F16Sounds sounds;
   private final VehicleWorld.Drivable drivable;
   private HandedBack handedBack;
   private volatile double groundY = Double.NaN;
   private AircraftGroundStrike strike;
   public static volatile Consumer<F16Assembly> ASSIST;

   public F16Assembly(F16Entity entity, VehicleWorld owner) {
      this.entity = entity;
      this.owner = owner;
      PhysicsWorld world = owner.physics();
      this.client = entity.level().isClientSide;
      this.sounds = this.client ? null : new F16Sounds(this, entity.getUUID());
      Vec3 origin = new Vec3(entity.getX(), entity.getY(), entity.getZ());
      Object tag = world.tagHooks(entity);
      if (!this.client) {
         this.groundY = this.surface(entity.getX(), entity.getZ());
      }

      try {
         this.aircraft = new F16Aircraft(
            world, entity.physicsId(), origin, entity.initialRotation(), Vec3.ZERO, Vec3.ZERO, entity.fuel(), entity.loadout(), 63.0, this::ground
         );
      } finally {
         world.tagHooks(tag);
      }

      try {
         this.bodies = this.aircraft.bodies();
         this.fuselage = this.aircraft.body(F16Part.FUSELAGE);

         for (BodyHandle b : this.bodies) {
            world.limitRunaways(b, 320.0, 250.0, 150.0);
         }

         if (!this.client) {
            entity.restorePhysics(world, this.bodies, this.fuselage);
            entity.restoreStructure(this.aircraft.airframe().contacts());
            entity.damage().restore(this.aircraft);
            this.aircraft.setGunRounds(entity.savedGunRounds());
            if (entity.controls().engineOn()) {
               this.aircraft.airframe().startEngine(power(entity.savedRpm()));
            }
         }

         this.binding = new ForgeAssemblyBinding(world, entity, this.fuselage, this.bodies);
         this.binding.entityReach(14.0);
      } catch (Error | RuntimeException var11) {
         this.aircraft.close();
         throw var11;
      }

      if (this.client) {
         this.timeline.serverTimeline();
         this.binding.renderTimeline(this.timeline, owner::clientRenderTick);
      }

      if (!this.client) {
         entity.crew().restart();
      }

      this.drivable = new F16Assembly.Flying();
      owner.attach(this);
   }

   public VehicleWorld owner() {
      return this.owner;
   }

   public F16Aircraft aircraft() {
      return this.aircraft;
   }

   public LandingGear gear() {
      return this.aircraft.gear();
   }

   public BodyHandle fuselage() {
      return this.fuselage;
   }

   public BodyState fuselagePose() {
      return this.owner.physics().state(this.fuselage);
   }

   public VehiclePoseBuffer timeline() {
      return this.owner.drawnTimeline(this.entity, this.timeline);
   }

   public F16Entity entity() {
      return this.entity;
   }

   @Override
   public List<BodyHandle> bodies() {
      return this.bodies;
   }

   @Override
   public List<List<BodyHandle>> flyingGroups() {
      F16Airframe a = this.aircraft.airframe();
      boolean any = false;

      for (F16Part part : F16Part.values()) {
         any |= a.broken(part);
      }

      if (!any) {
         return List.of(this.bodies);
      } else {
         HashMap<BodyHandle, F16Part> parts = new HashMap<>();

         for (F16Part part : F16Part.values()) {
            parts.put(a.body(part), part);
         }

         EnumMap<F16Part, List<BodyHandle>> groups = new EnumMap<>(F16Part.class);

         for (BodyHandle b : this.bodies) {
            F16Part part = parts.getOrDefault(b, F16Part.FUSELAGE);

            while (part.carrier() != null && !a.broken(part)) {
               part = part.carrier();
            }

            groups.computeIfAbsent(part, k -> new ArrayList<>()).add(b);
         }

         return List.copyOf(groups.values());
      }
   }

   @Override
   public ForgeAssemblyBinding binding() {
      return this.binding;
   }

   @Override
   public VehicleWorld.Drivable drivable() {
      return this.drivable;
   }

   @Override
   public void beforeStep() {
      if (!this.client) {
         this.aircraft.beforeStep(this.entity.controls());
         F16Airframe a = this.aircraft.airframe();
         boolean driven = this.owner.clientDriven(this.entity);
         if (this.handedBack == null) {
            if (!driven) {
               return;
            }

            this.handedBack = new HandedBack(new ArcadeFlight(this.aircraft));
         }

         BodyState s = this.owner.physics().state(this.fuselage);
         boolean flies = !driven
            && this.entity.getControllingPassenger() instanceof Player
            && !this.entity.wreckStage().destroyed()
            && this.entity.ejection() < 2
            && !this.gear().weightOnWheels();
         if (flies) {
            for (F16Part part : F16Part.values()) {
               flies &= !a.broken(part);
            }
         }

         if (this.handedBack.released(driven, flies && (this.handedBack.cares() || s.linearVelocity().length() > 12.0), s.rotation().rotate(Vec3.Z))) {
            a.settle(6.0);
         }

         a.airless(this.handedBack.cares());
         if (this.handedBack.cares()) {
            F110 engine = a.engine();
            double power = engine.running() ? 0.8 * engine.power() + 0.2 * engine.afterburner() : 0.0;
            this.handedBack
               .step(this.owner.physics().config().fixedStep(), this.owner.physics().frozen(this.fuselage), power, this.entity.controls().gearDown());
         }
      }
   }

   static double power(double spool) {
      return Math.max(0.0, Math.min(1.0, (spool - 0.68) / 0.31999999999999995));
   }

   private double ground() {
      double g = this.groundY;
      return Double.isFinite(g) ? g : -9937.0;
   }

   private double surface(double x, double z) {
      return Surface.top(this.entity.level(), x, z);
   }

   private AircraftGroundStrike groundStrike() {
      F16Airframe a = this.aircraft.airframe();
      ArrayList<AircraftGroundStrike.Part> parts = new ArrayList<>();

      for (F16Part part : F16Part.values()) {
         parts.add(
            new AircraftGroundStrike.Part(
               part.key().substring(1),
               a.body(part),
               () -> a.broken(part),
               part == F16Part.FUSELAGE ? null : () -> this.entity.damage().groundStrike(part),
               part == F16Part.TAIL ? 1.2 : 1.0
            )
         );
      }

      return new AircraftGroundStrike(this.entity, AircraftGroundStrike.PLANE, parts, why -> this.entity.wreck().destroy(why, true));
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
         this.groundY = this.surface(root.position().x(), root.position().z());
      }

      this.entity.crew().afterTick(history, world);
      if (!this.client) {
         this.entity.wreck().checkStructure();
         if (this.strike == null) {
            this.strike = this.groundStrike();
         }

         this.strike
            .tick(
               world,
               this.groundY,
               this.entity.wreckStage() == Su25Wreck.Stage.BLAZING
                  || this.entity.wreckStage() == Su25Wreck.Stage.SMOULDERING
                  || this.entity.wreckStage() == Su25Wreck.Stage.COLD
            );
         this.entity.breakup().tick(this, world, this.fuselage, this.groundY);
      }

      this.entity.warnings().tick();
      AircraftNetwork.scrapes(this.entity, this.aircraft.airframe().contacts());
      this.entity.positionPassengers();
      if (this.sounds != null && this.entity.level() instanceof ServerLevel level) {
         this.sounds.tick(level, root);
      }

      F16Controls c = this.entity.controls();
      F16Airframe a = this.aircraft.airframe();
      int surfaces = 0;

      for (String k : F16Network.SURFACES) {
         surfaces = 31 * surfaces + (int)Math.round(Math.toDegrees(a.deflection(k)));
      }

      F16Assembly.Telemetry telemetry = new F16Assembly.Telemetry(
         this.entity.pilotId(),
         this.gear().phase().ordinal(),
         (int)Math.round(this.gear().progress() * 50.0),
         surfaces,
         (int)Math.round(Math.toDegrees(a.speedbrakeAngle())),
         (int)Math.round(c.throttle() * 50.0),
         (int)Math.round(a.engine().afterburner() * 20.0),
         c.engineOn(),
         this.entity.ejection(),
         this.stations().hashCode()
      );
      boolean parked = this.entity.pilotId() == null && !c.engineOn() && a.engine().spool() < 0.01;
      if (this.publication.shouldSend(this.entity.level().getGameTime(), this.last, telemetry, parked)) {
         F16Network.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> this.entity), this.packet(history));
      }
   }

   public F16Network.State packet(List<WorldSnapshot> history) {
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

      F16Controls c = this.entity.controls();
      F16Airframe a = this.aircraft.airframe();
      float[] surfaces = new float[F16Network.SURFACES.size()];

      for (int k = 0; k < surfaces.length; k++) {
         surfaces[k] = (float)Math.toDegrees(a.deflection(F16Network.SURFACES.get(k)));
      }

      float n = this.client ? 1.0F : (float)Math.max(-20.0, Math.min(20.0, a.loadFactor()));
      return new F16Network.State(
         this.entity.getId(),
         this.entity.getUUID(),
         frames,
         this.entity.pilotId(),
         this.gear().phase().ordinal(),
         (float)this.gear().progress(),
         surfaces,
         (float)Math.toDegrees(a.lefAngle()),
         (float)Math.toDegrees(a.speedbrakeAngle()),
         (float)c.throttle(),
         (float)c.afterburner(),
         (float)a.engine().spool(),
         (float)a.engine().afterburner(),
         c.engineOn(),
         n,
         (float)Math.min(999.0, Preflight.airspeed(this.entity, a.indicatedAirspeed())),
         (float)Math.max(-180.0, Math.min(180.0, Math.toDegrees(a.angleOfAttack()))),
         (float)Math.min(9.0, a.mach()),
         (float)this.entity.fuel(),
         (float)c.wheelBrakes(),
         c.nwsEngaged(),
         this.owner.clearAir(this.entity),
         this.stations()
      );
   }

   private List<Su25Network.Station> stations() {
      F16Loadout l = this.aircraft.loadout();
      ArrayList<Su25Network.Station> out = new ArrayList<>(9);

      for (int i = 0; i < 9; i++) {
         out.add(Su25Network.Station.of(l.slot(i)));
      }

      return out;
   }

   private void follow(List<Su25Network.Station> stations) {
      F16StoreRack rack = this.aircraft.rack();

      for (int i = 0; i < stations.size(); i++) {
         Su25Network.Station want = stations.get(i);
         StoreType type = F16Stores.byId(want.store());
         Loadout.Slot slot = Loadout.Slot.EMPTY;
         if (type != null && F16Loadout.accepts(i, type)) {
            slot = new Loadout.Slot(type, Math.min(type.rounds(), want.rounds()), Math.min(Loadout.Slot.full(type).fuel(), (double)want.fuel()));
         }

         Loadout.Slot have = rack.loadout().slot(i);
         if (have.empty() || slot.empty() || have.type() != slot.type() || have.rounds() != slot.rounds() || !(Math.abs(have.fuel() - slot.fuel()) < 20.0)) {
            rack.replace(i, slot);
         }
      }
   }

   public void receive(F16Network.State state) {
      if (this.client && this.entity.getUUID().equals(state.uuid())) {
         if (state.poses().get(0).parts().size() != this.bodies.size()) {
            throw new IllegalArgumentException("F-16 body inventory");
         } else {
            this.entity.receive(state);
            this.follow(state.stations());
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

   @Override
   public void release(boolean faulted) {
      if (!this.last.isEmpty()) {
         this.entity.remember(this.last, this.aircraft);
      }

      if (!faulted) {
         if (this.sounds != null && this.entity.level() instanceof ServerLevel level) {
            this.sounds.silence(level);
         }

         this.aircraft.close();
      }
   }

   private final class Flying implements VehicleWorld.Drivable {
      private final List<String> layout = F16Assembly.this.bodies.stream().map(BodyHandle::id).toList();
      private final Map<BodyHandle, Boolean> clear = new HashMap<>();
      private int tornSent;

      @Override
      public Entity entity() {
         return F16Assembly.this.entity;
      }

      @Override
      public List<BodyHandle> stepped() {
         return F16Assembly.this.bodies;
      }

      @Override
      public List<BodyHandle> held() {
         return F16Assembly.this.bodies;
      }

      @Override
      public BodyHandle root() {
         return F16Assembly.this.fuselage;
      }

      @Override
      public List<String> layout() {
         return this.layout;
      }

      @Override
      public ForgeAssemblyBinding binding() {
         return F16Assembly.this.binding;
      }

      @Override
      public boolean live() {
         return F16Assembly.this.owner.attached(F16Assembly.this);
      }

      @Override
      public boolean allowed() {
         if (!F16Assembly.this.entity.wreckStage().destroyed() && F16Assembly.this.entity.ejection() < 2) {
            F16Airframe a = F16Assembly.this.aircraft.airframe();

            for (F16Part part : F16Part.values()) {
               if (a.broken(part)) {
                  return false;
               }
            }

            return (F16Assembly.this.entity.damageFlags() & 2080768) == 0;
         } else {
            return false;
         }
      }

      @Override
      public Player driver() {
         return F16Assembly.this.entity.getControllingPassenger() instanceof Player p ? p : null;
      }

      @Override
      public boolean ready() {
         return F16Assembly.this.timeline.ready(F16Assembly.this.bodies) && F16Assembly.this.entity.shown() != null;
      }

      @Override
      public boolean canStart() {
         int g = F16Assembly.this.entity.shown().gearPhase();
         return g == 0 || g == 2 && F16Assembly.this.owner.physics().state(F16Assembly.this.fuselage).linearVelocity().length() > 15.0;
      }

      @Override
      public boolean flies() {
         double g = F16Assembly.this.groundY;
         return !Double.isFinite(g) || F16Assembly.this.owner.physics().state(F16Assembly.this.fuselage).position().y() - g > 6.0;
      }

      @Override
      public boolean layTerrain(ForgeTerrainBridge terrain) {
         ForgeTerrainBridge.AirTerrain air = terrain.airTerrain(F16Assembly.this.bodies, 150.0);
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
               for (BodyHandle b : F16Assembly.this.bodies) {
                  if (!Boolean.valueOf(air.clearAir()).equals(this.clear.put(b, air.clearAir()))) {
                     F16Assembly.this.owner.physics().setClearAir(b, air.clearAir());
                  }
               }
            }

            return ready;
         }
      }

      @Override
      public Object input() {
         return VehicleWorld.localInput(F16Assembly.this.entity);
      }

      @Override
      public void step(Object input) {
         F16Assembly.this.aircraft.beforeStep(input == null ? F16Assembly.this.aircraft.controls() : (F16Controls)input);
         F16Assembly.this.aircraft.airframe().airless(false);
         Consumer<F16Assembly> assist = F16Assembly.ASSIST;
         if (assist != null) {
            assist.accept(F16Assembly.this);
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

         int torn = 0;
         F16Airframe a = F16Assembly.this.aircraft.airframe();

         for (F16Part part : F16Part.values()) {
            if (a.broken(part)) {
               torn |= 1 << part.ordinal();
            }
         }

         if (torn != this.tornSent) {
            F16Assembly.LOG
               .info(
                  "F16 {} prediction: this machine's airframe lost parts (mask {} after {})",
                  new Object[]{F16Assembly.this.entity.getUUID(), torn, this.tornSent}
               );
            this.tornSent = torn;
         }

         VehicleNetwork.CHANNEL
            .sendToServer(new VehicleNetwork.AuxDrive(F16Assembly.this.entity.getId(), F16Assembly.this.entity.getUUID(), sequence, packet, torn));
      }

      @Override
      public void started() {
         F16Network.State s = F16Assembly.this.entity.shown();
         if (s != null && (s.gearPhase() == 0 || s.gearPhase() == 2)) {
            F16Assembly.this.gear().locked(s.gearPhase() == 0);
         }

         if (s != null && s.engineOn()) {
            F16Assembly.this.aircraft.airframe().startEngine(F16Assembly.power(s.rpm()));
         }
      }

      @Override
      public void reported(int torn) {
         F16Airframe a = F16Assembly.this.aircraft.airframe();

         for (F16Part part : F16Part.values()) {
            if ((torn >> part.ordinal() & 1) != 0 && !a.broken(part)) {
               F16Assembly.LOG.info("F16 {}: its pilot's machine reports {} torn off", F16Assembly.this.entity.getUUID(), part);
               a.tearOff(part);
            }
         }
      }
   }

   private record Telemetry(
      UUID pilot, int phase, int progress, int surfaces, int speedbrake, int throttle, int afterburner, boolean engine, int ejection, int stores
   ) {
   }
}
