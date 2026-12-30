package ivf.forge.aircraft;

import ivf.aircraft.Su25Aircraft;
import ivf.aircraft.Su25Airframe;
import ivf.aircraft.Su25Controls;
import ivf.aircraft.Su25Points;
import ivf.aircraft.airframe.Su25Geometry;
import ivf.aircraft.airframe.Su25Part;
import ivf.aircraft.engine.R95Sh;
import ivf.aircraft.frame.ArcadeFlight;
import ivf.aircraft.frame.HandedBack;
import ivf.aircraft.fuel.Su25FuelSystem;
import ivf.aircraft.gear.LandingGear;
import ivf.aircraft.stores.BombFuze;
import ivf.aircraft.stores.GuidedBomb;
import ivf.aircraft.stores.GunAmmunition;
import ivf.aircraft.stores.Loadout;
import ivf.aircraft.stores.ReleasedStore;
import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreRack;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.stores.Su25Armament;
import ivf.aircraft.weapons.Blast;
import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.ForgeTerrainBridge;
import ivf.forge.aircraft.frame.AircraftEntity;
import ivf.forge.aircraft.frame.AircraftHitboxes;
import ivf.forge.aircraft.frame.AircraftNetwork;
import ivf.forge.aircraft.frame.Surface;
import ivf.forge.aircraft.preflight.Preflight;
import ivf.forge.aircraft.weapons.AircraftBlast;
import ivf.forge.aircraft.weapons.AircraftLock;
import ivf.forge.aircraft.weapons.WeaponFx;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleAudioNetwork;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponDamage;
import ivf.humvee.ParkedPoseGate;
import ivf.humvee.VehicleAcoustics;
import ivf.humvee.VehiclePoseBuffer;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.BlockColliderCache;
import ivf.physics.math.Quat;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldSnapshot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Su25Assembly implements VehicleWorld.Airborne {
   public static final double RUNAWAY_SPEED = 320.0;
   public static final double RUNAWAY_OMEGA = 250.0;
   public static final double RUNAWAY_TIP = 150.0;
   public static final double SEA_LEVEL = 63.0;
   public static final int DROPPED_LIFETIME = 1200;
   public static final double ENTITY_REACH = 15.0;
   static final Logger LOG = LoggerFactory.getLogger("ivf-su25");
   private final Su25Entity entity;
   private final VehicleWorld owner;
   private final Su25Aircraft aircraft;
   private final BodyHandle fuselage;
   private final boolean client;
   private final ForgeAssemblyBinding binding;
   private final List<BodyHandle> bodies;
   private final VehiclePoseBuffer timeline = new VehiclePoseBuffer();
   private final ParkedPoseGate publication = new ParkedPoseGate();
   private final List<Su25Assembly.Drop> dropped = new ArrayList<>();
   private int drops;
   private int impacts;
   private int duds;
   private int detonations;
   private final GunAmmunition gun;
   private volatile double groundY = Double.NaN;
   private final Su25GroundStrike groundStrike;
   private Map<String, BodyState> last = Map.of();
   private long step = -1L;
   private final Su25Sounds sounds;
   public static volatile Consumer<Su25Assembly> ASSIST;
   private HandedBack handedBack;
   private final VehicleWorld.Drivable drivable;

   public VehiclePoseBuffer timeline() {
      return this.owner.drawnTimeline(this.entity, this.timeline);
   }

   public Su25Assembly(Su25Entity entity, VehicleWorld owner) {
      this.entity = entity;
      this.owner = owner;
      PhysicsWorld world = owner.physics();
      this.client = entity.level().isClientSide;
      this.sounds = this.client ? null : new Su25Sounds(this, entity.getUUID());
      this.groundStrike = new Su25GroundStrike(entity);
      ivf.physics.math.Vec3 origin = new ivf.physics.math.Vec3(entity.getX(), entity.getY(), entity.getZ());
      if (!this.client) {
         this.groundY = this.surface(entity.getX(), entity.getZ());
      }

      double[] levels = entity.fuelLevels();
      Object tag = world.tagHooks(entity);

      try {
         this.aircraft = new Su25Aircraft(
            world,
            entity.physicsId(),
            origin,
            entity.initialRotation(),
            ivf.physics.math.Vec3.ZERO,
            ivf.physics.math.Vec3.ZERO,
            entity.loadout(),
            levels == null ? 1.0 : 0.0,
            63.0,
            this::ground
         );
      } finally {
         world.tagHooks(tag);
      }

      try {
         if (levels != null) {
            for (int i = 0; i < 4; i++) {
               this.aircraft.fuel().set(i, Math.max(0.0, Math.min(this.aircraft.fuel().capacity(i), levels[i])));
            }
         }

         this.bodies = this.aircraft.bodies();
         this.fuselage = this.aircraft.airframe().body(Su25Part.FUSELAGE);

         for (BodyHandle b : this.bodies) {
            world.limitRunaways(b, 320.0, 250.0, 150.0);
         }

         if (!this.client) {
            entity.restorePhysics(world, this.bodies, this.fuselage);
            entity.restoreStructure(this.aircraft.airframe().contacts());
            entity.damage().restore(this.aircraft);
            if (entity.controls().enginesOn()) {
               this.aircraft.airframe().startEngines(entity.savedSpool());
            }
         }

         this.binding = new ForgeAssemblyBinding(world, entity, this.fuselage, this.bodies);
         this.binding.entityReach(15.0);
         this.gun = new GunAmmunition(this.aircraft.airframe(), entity.physicsId() + "/", entity.savedGunRounds());
      } catch (Error | RuntimeException var12) {
         this.aircraft.close();
         throw var12;
      }

      if (this.client) {
         this.timeline.serverTimeline();
         this.binding.renderTimeline(this.timeline, owner::clientRenderTick);
      }

      if (!this.client) {
         entity.crew().restart();
      }

      this.drivable = new Su25Assembly.Flying();
      owner.attach(this);
   }

   public VehicleWorld owner() {
      return this.owner;
   }

   public Su25Aircraft aircraft() {
      return this.aircraft;
   }

   public LandingGear gear() {
      return this.aircraft.gear();
   }

   public GunAmmunition gun() {
      return this.gun;
   }

   public BodyHandle fuselage() {
      return this.fuselage;
   }

   public BodyState fuselagePose() {
      return this.owner.physics().state(this.fuselage);
   }

   public Su25Entity entity() {
      return this.entity;
   }

   @Override
   public List<BodyHandle> bodies() {
      return this.bodies;
   }

   @Override
   public List<List<BodyHandle>> flyingGroups() {
      Su25Airframe a = this.aircraft.airframe();
      boolean any = false;

      for (Su25Part part : Su25Part.values()) {
         any |= a.broken(part);
      }

      if (!any) {
         return List.of(this.bodies);
      } else {
         HashMap<BodyHandle, Su25Part> parts = new HashMap<>();

         for (Su25Part part : Su25Part.values()) {
            parts.put(a.body(part), part);
         }

         EnumMap<Su25Part, List<BodyHandle>> groups = new EnumMap<>(Su25Part.class);

         for (BodyHandle b : this.bodies) {
            Su25Part part = parts.getOrDefault(b, Su25Part.FUSELAGE);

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
   public void beforeStep() {
      if (!this.client) {
         this.aircraft.beforeStep(this.entity.controls());
         Su25Airframe a = this.aircraft.airframe();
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
            for (Su25Part part : Su25Part.values()) {
               flies &= !a.broken(part);
            }
         }

         if (this.handedBack
            .released(driven, flies && (this.handedBack.cares() || s.linearVelocity().length() > 12.0), s.rotation().rotate(ivf.physics.math.Vec3.Z))) {
            a.settle(6.0);
         }

         a.airless(this.handedBack.cares());
         if (this.handedBack.cares()) {
            double power = 0.0;

            for (int i = 0; i < 2; i++) {
               R95Sh engine = a.engine(i);
               if (engine.running()) {
                  power += 0.5 * Math.max(0.0, Math.min(1.0, (engine.spool() - 0.33) / 0.6699999999999999));
               }
            }

            this.handedBack
               .step(this.owner.physics().config().fixedStep(), this.owner.physics().frozen(this.fuselage), power, this.entity.controls().gearDown());
         }
      }
   }

   private double ground() {
      double g = this.groundY;
      return Double.isFinite(g) ? g : -9937.0;
   }

   private double surface(double x, double z) {
      Level level = this.entity.level();
      int bx = (int)Math.floor(x);
      int bz = (int)Math.floor(z);
      LevelChunk chunk = level.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
      return chunk == null ? Double.NaN : chunk.getHeight(Types.MOTION_BLOCKING, bx & 15, bz & 15) + 1;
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
      this.groundY = this.surface(root.position().x(), root.position().z());
      this.followDropped(world);
      this.entity.crew().afterTick(history, world);
      this.entity.wreck().checkStructure();
      if (!this.client) {
         this.groundStrike.tick(world, this.aircraft.airframe(), this.groundY);
         this.entity.breakup().tick(this, world, this.fuselage, this.groundY);
      }

      this.entity.warnings().tick();
      AircraftNetwork.scrapes(this.entity, this.aircraft.airframe().contacts());
      this.entity.positionPassengers();
      if (this.sounds != null && this.entity.level() instanceof ServerLevel level) {
         this.sounds.tick(level, root);
      }

      Su25Controls c = this.entity.controls();
      Su25Airframe a = this.aircraft.airframe();
      int surfaces = 0;

      for (Su25Geometry.Control k : Su25Geometry.CONTROLS) {
         surfaces = 31 * surfaces + (int)Math.round(Math.toDegrees(a.deflection(k.object())));
      }

      Su25Assembly.Telemetry telemetry = new Su25Assembly.Telemetry(
         this.entity.pilotId(),
         this.gear().phase().ordinal(),
         (int)Math.round(this.gear().progress() * 50.0),
         surfaces,
         (int)Math.round(Math.toDegrees(a.airbrakeAngle())),
         (int)Math.round(c.throttleLeft() * 50.0),
         c.enginesOn(),
         this.stations(),
         (int)Math.round(this.aircraft.fuel().total() / 2.0),
         this.dropped.size(),
         this.gun.rounds()
      );
      boolean parked = this.entity.pilotId() == null && !c.enginesOn() && this.dropped.isEmpty();
      if (this.publication.shouldSend(this.entity.level().getGameTime(), this.last, telemetry, parked)) {
         Su25Network.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> this.entity), this.packet(history));
      }
   }

   private List<Su25Network.Station> stations() {
      Loadout loadout = this.aircraft.rack().loadout();
      ArrayList<Su25Network.Station> out = new ArrayList<>(10);

      for (int i = 0; i < 10; i++) {
         out.add(Su25Network.Station.of(loadout.slot(i)));
      }

      return out;
   }

   public Su25Network.State packet(List<WorldSnapshot> history) {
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

      Su25Controls c = this.entity.controls();
      Su25Airframe a = this.aircraft.airframe();
      Su25FuelSystem fuel = this.aircraft.fuel();
      float[] surfaces = new float[7];

      for (int k = 0; k < surfaces.length; k++) {
         surfaces[k] = (float)Math.toDegrees(a.deflection("w" + (k + 1)));
      }

      float[] tanks = new float[4];

      for (int i = 0; i < tanks.length; i++) {
         tanks[i] = (float)fuel.level(i);
      }

      ArrayList<Su25Network.Dropped> falling = new ArrayList<>();
      PhysicsWorld world = this.owner.physics();
      ArrayList<Su25Assembly.Drop> flying = new ArrayList<>();

      for (Su25Assembly.Drop d : this.dropped) {
         if (!d.closed) {
            flying.add(d);
         }
      }

      for (int i = Math.max(0, flying.size() - 16); i < flying.size(); i++) {
         Su25Assembly.Drop dx = flying.get(i);
         BodyState s = world.state(dx.store.body());
         falling.add(new Su25Network.Dropped(dx.id, dx.store.type().id(), s.worldPoint(dx.origin), s.rotation()));
      }

      float n = this.client ? 1.0F : (float)Math.max(-20.0, Math.min(20.0, a.loadFactor()));
      return new Su25Network.State(
         this.entity.getId(),
         this.entity.getUUID(),
         frames,
         this.entity.pilotId(),
         this.gear().phase().ordinal(),
         (float)this.gear().progress(),
         surfaces,
         (float)Math.toDegrees(a.slatAngle()),
         (float)Math.toDegrees(a.airbrakeAngle()),
         (float)Math.toDegrees(a.stabilizerTrim()),
         (float)c.throttleLeft(),
         (float)a.engine(0).spool(),
         (float)a.engine(1).spool(),
         c.enginesOn(),
         n,
         (float)Math.min(999.0, Preflight.airspeed(this.entity, a.indicatedAirspeed())),
         (float)Math.max(-180.0, Math.min(180.0, Math.toDegrees(a.angleOfAttack()))),
         this.owner.clearAir(this.entity),
         tanks,
         this.stations(),
         falling,
         this.gun.rounds()
      );
   }

   public void receive(Su25Network.State state) {
      if (this.client && this.entity.getUUID().equals(state.uuid())) {
         if (state.poses().get(0).parts().size() != this.bodies.size()) {
            throw new IllegalArgumentException("Su-25 body inventory");
         } else {
            this.entity.receive(state);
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
                     ivf.physics.math.Vec3 center = p.position().add(p.rotation().rotate(world.definition(b).mass().center()));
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
               this.entity.droppedStores().accept(state.dropped(), this.step * world.config().fixedStep());
            }
         }
      }
   }

   private void replicateStores(Su25Network.State state) {
      StoreRack rack = this.aircraft.rack();
      Loadout loadout = rack.loadout();
      boolean pending = false;

      for (int i = 0; i < 10; i++) {
         Su25Network.Station want = state.stations().get(i);
         Loadout.Slot have = loadout.slot(i);
         boolean same = want.store().isEmpty() ? have.empty() : !have.empty() && have.type().id().equals(want.store()) && have.rounds() == want.rounds();
         if (!same) {
            if (!have.empty()) {
               rack.unload(i);
            }

            if (!want.store().isEmpty() && StoreCatalog.exists(want.store())) {
               rack.hang(i, new Loadout.Slot(StoreCatalog.byId(want.store()), want.rounds(), want.fuel()));
            }
         } else if (!have.empty() && have.type().kind() == StoreType.Kind.DROP_TANK && Math.abs(have.fuel() - want.fuel()) >= 2.0) {
            rack.dropTankFuel(i, want.fuel());
            pending = true;
         }
      }

      if (pending) {
         rack.syncMass();
      }

      Su25FuelSystem fuel = this.aircraft.fuel();

      for (int ix = 0; ix < 4; ix++) {
         double v = Math.min(fuel.capacity(ix), (double)state.fuel(ix));
         if (Math.abs(fuel.level(ix) - v) >= 2.0 || v == 0.0 && fuel.level(ix) > 0.0) {
            fuel.set(ix, v);
         }
      }

      int rounds = Math.max(0, Math.min(250, state.gunRounds()));
      if (rounds != this.gun.rounds() && (Math.abs(rounds - this.gun.rounds()) * 0.837 >= 5.0 || rounds == 0 || rounds == 250)) {
         this.gun.reload(rounds);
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
   public VehicleWorld.Drivable drivable() {
      return this.drivable;
   }

   public int releaseNext() {
      if (!this.client && !this.gear().weightOnWheels()) {
         Loadout loadout = this.aircraft.rack().loadout();

         for (int i = 0; i < 5; i++) {
            int j = 9 - i;
            boolean a = releasable(loadout.slot(i));
            boolean b = releasable(loadout.slot(j));
            if (a || b) {
               int n = 0;
               if (a && this.release(i, this.entity.weapons().fuze(), null)) {
                  n++;
               }

               if (b && this.release(j, this.entity.weapons().fuze(), null)) {
                  n++;
               }

               return n;
            }
         }

         return 0;
      } else {
         return 0;
      }
   }

   public boolean release(int station, BombFuze.Setting fuze, AircraftLock.Lock lock) {
      if (this.client || this.gear().weightOnWheels() || !releasable(this.aircraft.rack().loadout().slot(station))) {
         return false;
      } else if (Preflight.pinned(this.entity, station, true)) {
         return false;
      } else {
         StoreType type = this.aircraft.rack().loadout().slot(station).type();
         if (!this.drop(station, false)) {
            return false;
         } else {
            Su25Assembly.Drop d = this.dropped.get(this.dropped.size() - 1);
            d.blast = Su25Armament.blast(type);
            d.shooter = this.entity.getControllingPassenger();
            if (d.blast != null) {
               d.fuze = new BombFuze(fuze);
            }

            if (lock != null && Su25Armament.use(type) == Su25Armament.Use.GUIDED_BOMB) {
               d.guide = new GuidedBomb(d.store);
               d.lock = lock;
               this.steer(d);
            }

            return true;
         }
      }
   }

   public int jettisonAll() {
      if (!this.client && !this.gear().weightOnWheels()) {
         int n = 0;

         for (int i = 0; i < 10; i++) {
            if (!this.aircraft.rack().loadout().slot(i).empty() && !Preflight.pinned(this.entity, i, true) && this.drop(i, true)) {
               n++;
            }
         }

         return n;
      } else {
         return 0;
      }
   }

   public boolean jettison(int station) {
      return !this.client && !this.aircraft.rack().loadout().slot(station).empty() && this.drop(station, true);
   }

   private static boolean releasable(Loadout.Slot s) {
      return !s.empty() && s.type().dropsOnRelease() && (s.type().kind() != StoreType.Kind.BOMB || s.rounds() != 0);
   }

   private boolean drop(int station, boolean jettison) {
      Loadout.Slot slot = this.aircraft.rack().loadout().slot(station);
      ivf.physics.math.Vec3 origin = slot.type().center(slot.rounds(), slot.fuel()).multiply(-1.0);
      String id = this.entity.physicsId() + "/drop/" + ++this.drops;
      BodyState held = this.owner.physics().state(this.fuselage);
      BodyState shot = this.entity.weapons().aim();
      ReleasedStore store = jettison ? this.aircraft.rack().jettison(station, id) : this.aircraft.rack().release(station, id);
      if (store == null) {
         return false;
      } else {
         for (BodyHandle g : this.gear().bodies()) {
            this.owner.physics().excludeBodyContact(store.body(), g);
         }

         if (shot != held && this.owner.physics().frozen(this.fuselage)) {
            BodyState b = this.owner.physics().state(store.body());
            Quat turn = shot.rotation().multiply(held.rotation().conjugate());
            ivf.physics.math.Vec3 at = VehicleWorld.carried(held, shot, b.position());
            ivf.physics.math.Vec3 center = VehicleWorld.carried(held, shot, b.centerOfMass());
            ivf.physics.math.Vec3 push = b.linearVelocity().subtract(held.pointVelocity(b.centerOfMass()));
            this.owner
               .physics()
               .restoreLoosePose(
                  store.body(),
                  new BodyState(at, turn.multiply(b.rotation()), center, shot.pointVelocity(center).add(turn.rotate(push)), shot.angularVelocity(), true)
               );
         }

         Su25Assembly.Drop drop = new Su25Assembly.Drop(this.drops, store, origin, this.entity.level().getGameTime());
         drop.last = this.owner.physics().state(store.body()).position();
         this.dropped.add(drop);
         BodyState s = this.owner.physics().state(store.body());
         if (this.sounds != null && this.entity.level() instanceof ServerLevel level) {
            this.sounds.released(level, s.position());
         }

         LOG.info(
            "SU25 {} released {} from station {} at ({}, {}, {}) {} m/s",
            new Object[]{
               this.entity.physicsId(),
               store.type().id(),
               station + 1,
               Math.round(s.position().x()),
               Math.round(s.position().y()),
               Math.round(s.position().z()),
               Math.round(s.linearVelocity().length())
            }
         );
         return true;
      }
   }

   private void followDropped(PhysicsWorld world) {
      if (!this.dropped.isEmpty()) {
         long now = this.entity.level().getGameTime();
         ArrayList<Su25Assembly.Drop> bursts = new ArrayList<>();
         Iterator<Su25Assembly.Drop> it = this.dropped.iterator();

         while (it.hasNext()) {
            Su25Assembly.Drop d = it.next();
            if (d.closed) {
               d.fuze.fly(0.05);
               if (d.fuze.due()) {
                  it.remove();
                  bursts.add(d);
               } else if (now - d.born > 1200L) {
                  it.remove();
               }
            } else {
               BodyState s = world.state(d.store.body());
               ivf.physics.math.Vec3 p = s.position();
               ivf.physics.math.Vec3 v = s.linearVelocity();
               d.fuze.fly(0.05);
               if (d.guide != null) {
                  this.steer(d);
               }

               double ground = this.surface(p.x(), p.z());
               String end = null;
               ivf.physics.math.Vec3 hit = null;
               boolean groundHit = true;
               Su25Assembly.Contact contact = this.contact(d, d.last == null ? p : d.last, p.add(v.multiply(0.025)));
               if (contact != null) {
                  hit = contact.point();
                  groundHit = contact.ground();
                  end = contact.what();
               } else if (Double.isNaN(ground)) {
                  end = "left the loaded world";
               } else if (p.y() <= ground + d.store.type().diameter() / 2.0) {
                  double back = v.y() < -0.001 ? Math.max(0.0, (ground - p.y()) / -v.y()) : 0.0;
                  ivf.physics.math.Vec3 at = p.subtract(v.multiply(back));
                  hit = new ivf.physics.math.Vec3(at.x(), ground, at.z());
                  end = "the ground";
               } else if (d.speed > 15.0 && v.length() < 0.55 * d.speed) {
                  hit = p;
                  groundHit = false;
                  end = "something in its way";
               } else if (p.y() < this.entity.level().getMinBuildHeight()) {
                  end = "fell below the world";
               } else if (now - d.born > 1200L) {
                  end = "outlived its time";
               }

               d.last = p;
               d.speed = v.length();
               if (end == null) {
                  this.whistle(d, p, v, true);
               } else {
                  this.whistle(d, hit == null ? p : hit, ivf.physics.math.Vec3.ZERO, false);
                  if (hit == null) {
                     LOG.info("SU25 dropped {} #{} {}", new Object[]{d.store.type().id(), d.id, end});
                     d.close();
                     it.remove();
                  } else {
                     this.impacts++;
                     String how = String.format(
                        Locale.ROOT,
                        "hit %s at (%.0f, %.0f, %.0f), %.0f m/s, %.0f deg below the horizon",
                        end,
                        hit.x(),
                        hit.y(),
                        hit.z(),
                        v.length(),
                        Math.toDegrees(Math.atan2(-v.y(), Math.hypot(v.x(), v.z())))
                     );
                     d.close();
                     if (d.blast == null) {
                        LOG.info("SU25 dropped {} #{} {}", new Object[]{d.store.type().id(), d.id, how});
                        it.remove();
                     } else {
                        BombFuze.State state = d.fuze.impact();
                        if (state == BombFuze.State.DUD) {
                           this.duds++;
                           LOG.info(
                              "SU25 dropped {} #{} {}: a dud (its fuze not armed after {} s)",
                              new Object[]{d.store.type().id(), d.id, how, String.format(Locale.ROOT, "%.2f", d.fuze.age())}
                           );
                           it.remove();
                        } else {
                           d.impact = hit;
                           d.ground = groundHit;
                           d.depth = d.fuze.delay() > 0.0 && groundHit ? 1.5 : 0.0;
                           LOG.info(
                              "SU25 dropped {} #{} {}: fuze {}", new Object[]{d.store.type().id(), d.id, how, d.fuze.delay() > 0.0 ? "delayed" : "instant"}
                           );
                           if (d.fuze.due()) {
                              it.remove();
                              bursts.add(d);
                           }
                        }
                     }
                  }
               }
            }
         }

         for (Su25Assembly.Drop d : bursts) {
            this.burst(d);
         }
      }
   }

   private void burst(Su25Assembly.Drop d) {
      if (this.entity.level() instanceof ServerLevel level) {
         this.detonations++;
         AircraftBlast.Result var4 = AircraftBlast.detonate(
            level,
            this.entity,
            d.shooter,
            d.impact,
            d.blast,
            d.depth,
            d.ground,
            WeaponFx.of(d.store.type().id(), d.blast),
            WeaponDamage.explosion(level, this.entity, d.shooter, d.impact).named(d.store.type().name())
         );
         LOG.info(
            "SU25 dropped {} #{} burst at ({}, {}, {}){}: {} living hurt, {} vehicles, {} aircraft",
            new Object[]{
               d.store.type().id(),
               d.id,
               Math.round(d.impact.x()),
               Math.round(d.impact.y()),
               Math.round(d.impact.z()),
               d.depth > 0.0 ? " dug in" : "",
               var4.living(),
               var4.vehicles(),
               var4.aircraft()
            }
         );
      }
   }

   private void whistle(Su25Assembly.Drop d, ivf.physics.math.Vec3 p, ivf.physics.math.Vec3 v, boolean falling) {
      if (d.blast != null && this.entity.level() instanceof ServerLevel level) {
         if (falling) {
            if (v.length() < 25.0 || (level.getGameTime() + d.id) % 2L != 0L) {
               return;
            }

            d.whistling = true;
         } else if (!d.whistling) {
            return;
         }

         UUID id = this.entity.getUUID();
         UUID voice = new UUID(id.getMostSignificantBits() ^ 5743077L, id.getLeastSignificantBits() + d.id);
         VehicleAudioNetwork.emit(
            level,
            new VehicleAudioNetwork.Cue(
               level.dimension().location(),
               VehicleAcoustics.Kind.BOMB_WHISTLE,
               p,
               1.0F,
               level.random.nextLong(),
               voice,
               (float)Math.min(2000.0, v.length()),
               falling,
               null,
               -1L,
               falling ? v : ivf.physics.math.Vec3.ZERO
            )
         );
      }
   }

   private void steer(Su25Assembly.Drop d) {
      if (this.entity.level() instanceof ServerLevel level) {
         ivf.physics.math.Vec3 p = AircraftLock.position(level, d.lock);
         if (p == null) {
            d.guide.lose();
         } else {
            d.guide.target(p.x(), p.y(), p.z());
         }
      }
   }

   private Su25Assembly.Contact contact(Su25Assembly.Drop d, ivf.physics.math.Vec3 from, ivf.physics.math.Vec3 to) {
      Level level = this.entity.level();
      double length = to.subtract(from).length();
      if (length < 1.0E-6) {
         return null;
      } else {
         Vec3 a = new Vec3(from.x(), from.y(), from.z());
         Vec3 b = new Vec3(to.x(), to.y(), to.z());
         if (Surface.chunk(level, (int)Math.floor(to.x()), (int)Math.floor(to.z())) == null) {
            return null;
         } else {
            Su25Assembly.Contact best = null;
            double nearest = Double.MAX_VALUE;
            BlockGetter blocks = (BlockGetter)(level instanceof ServerLevel server ? new AircraftLock.Loaded(server) : level);
            BlockHitResult block = blocks.clip(new ClipContext(a, b, Block.COLLIDER, Fluid.ANY, (Entity)null));
            if (block.getType() != Type.MISS) {
               Vec3 p = block.getLocation();
               nearest = p.distanceTo(a);
               best = new Su25Assembly.Contact(new ivf.physics.math.Vec3(p.x, p.y, p.z), true, "a block");
            }

            AABB box = new AABB(a, b).inflate(d.store.type().diameter() / 2.0 + 0.2);

            for (Entity e : level.getEntities(
               this.entity,
               box,
               ex -> ex.isAlive()
                  && ex.getRootVehicle() != this.entity
                  && !(ex instanceof AircraftEntity)
                  && (ex instanceof HumveeEntity || ex instanceof Bmp2Entity || ex instanceof LivingEntity)
            )) {
               Optional<Vec3> clip = e.getBoundingBox().inflate(d.store.type().diameter() / 2.0).clip(a, b);
               if (!clip.isEmpty()) {
                  double t = clip.get().distanceTo(a);
                  if (t < nearest) {
                     nearest = t;
                     Vec3 p = clip.get();
                     boolean vehicle = e instanceof HumveeEntity || e instanceof Bmp2Entity;
                     best = new Su25Assembly.Contact(new ivf.physics.math.Vec3(p.x, p.y, p.z), vehicle, vehicle ? "a vehicle" : "a man");
                  }
               }
            }

            for (AircraftEntity air : level.getEntitiesOfClass(AircraftEntity.class, box.inflate(15.0), ex -> ex != this.entity && ex.isAlive())) {
               AircraftHitboxes.Hit hit = air.hitboxCast(from, to);
               if (hit != null) {
                  double t = hit.fraction() * length;
                  if (t < nearest) {
                     nearest = t;
                     best = new Su25Assembly.Contact(hit.point(), false, "an aircraft");
                  }
               }
            }

            return best;
         }
      }
   }

   public int impacts() {
      return this.impacts;
   }

   public int droppedCount() {
      int n = 0;

      for (Su25Assembly.Drop d : this.dropped) {
         if (!d.closed) {
            n++;
         }
      }

      return n;
   }

   public int duds() {
      return this.duds;
   }

   public int detonations() {
      return this.detonations;
   }

   public ivf.physics.math.Vec3 storeCentre(int station) {
      Loadout.Slot slot = this.aircraft.rack().loadout().slot(station);
      return slot.empty() ? null : this.aircraft.airframe().toWorld(slot.center(station));
   }

   public void launch(ivf.physics.math.Vec3 velocity) {
      if (this.client) {
         throw new IllegalStateException("Su-25 launch on a client");
      } else {
         PhysicsWorld world = this.owner.physics();

         for (BodyHandle b : this.bodies) {
            BodyState s = world.state(b);
            world.restoreLoosePose(b, new BodyState(s.position(), s.rotation(), s.centerOfMass(), velocity, ivf.physics.math.Vec3.ZERO, true));
         }

         this.aircraft.airframe().startEngines(0.8);
      }
   }

   public void launchLevel(ivf.physics.math.Vec3 velocity) {
      if (this.client) {
         throw new IllegalStateException("Su-25 launch on a client");
      } else {
         PhysicsWorld world = this.owner.physics();
         BodyState root = world.state(this.fuselage);
         Quat turn = Quat.axisAngle(ivf.physics.math.Vec3.Y, Math.atan2(velocity.x(), velocity.z())).multiply(root.rotation().conjugate());

         for (BodyHandle b : this.bodies) {
            BodyState s = world.state(b);
            world.restoreLoosePose(
               b,
               new BodyState(
                  root.position().add(turn.rotate(s.position().subtract(root.position()))),
                  turn.multiply(s.rotation()),
                  s.centerOfMass(),
                  velocity,
                  ivf.physics.math.Vec3.ZERO,
                  true
               )
            );
         }

         this.aircraft.airframe().startEngines(0.8);
         this.entity.openFuelCocks();
      }
   }

   public void launchAlong(ivf.physics.math.Vec3 velocity) {
      if (this.client) {
         throw new IllegalStateException("Su-25 launch on a client");
      } else {
         PhysicsWorld world = this.owner.physics();
         BodyState root = world.state(this.fuselage);
         double dive = Math.atan2(-velocity.y(), Math.hypot(velocity.x(), velocity.z()));
         Quat turn = Quat.axisAngle(ivf.physics.math.Vec3.Y, Math.atan2(velocity.x(), velocity.z()))
            .multiply(Quat.axisAngle(ivf.physics.math.Vec3.X, dive))
            .multiply(root.rotation().conjugate());

         for (BodyHandle b : this.bodies) {
            BodyState s = world.state(b);
            world.restoreLoosePose(
               b,
               new BodyState(
                  root.position().add(turn.rotate(s.position().subtract(root.position()))),
                  turn.multiply(s.rotation()),
                  s.centerOfMass(),
                  velocity,
                  ivf.physics.math.Vec3.ZERO,
                  true
               )
            );
         }

         this.aircraft.airframe().startEngines(0.8);
         this.entity.openFuelCocks();
      }
   }

   public void startEnginesForTest() {
      if (this.client) {
         throw new IllegalStateException("Su-25 engines on a client");
      } else {
         this.aircraft.airframe().startEngines(0.33);
      }
   }

   public ivf.physics.math.Vec3 stationPoint(int station) {
      return this.aircraft.airframe().toWorld(Su25Points.PYLONS.get(station));
   }

   @Override
   public void release(boolean faulted) {
      this.entity.rememberStructure(this.aircraft.airframe().contacts());
      if (!this.last.isEmpty()) {
         this.entity.remember(this.last, this.aircraft);
      }

      if (!faulted) {
         if (this.sounds != null && this.entity.level() instanceof ServerLevel level) {
            this.sounds.silence(level);
         }

         for (Su25Assembly.Drop d : this.dropped) {
            d.close();
         }

         this.dropped.clear();
         this.entity.gunRounds(this.gun.rounds());
         this.gun.close();
         this.aircraft.close();
      }
   }

   private record Contact(ivf.physics.math.Vec3 point, boolean ground, String what) {
   }

   private static final class Drop {
      final int id;
      final ReleasedStore store;
      final ivf.physics.math.Vec3 origin;
      final long born;
      BombFuze fuze = BombFuze.safe();
      Blast blast;
      LivingEntity shooter;
      GuidedBomb guide;
      AircraftLock.Lock lock;
      ivf.physics.math.Vec3 last;
      ivf.physics.math.Vec3 impact;
      double speed;
      double depth;
      boolean ground = true;
      boolean closed;
      boolean whistling;

      Drop(int id, ReleasedStore store, ivf.physics.math.Vec3 origin, long born) {
         this.id = id;
         this.store = store;
         this.origin = origin;
         this.born = born;
      }

      void close() {
         if (!this.closed) {
            this.closed = true;
            if (this.guide != null) {
               this.guide.close();
            }

            this.store.close();
         }
      }
   }

   private final class Flying implements VehicleWorld.Drivable {
      private final List<String> layout = Su25Assembly.this.bodies.stream().map(BodyHandle::id).toList();
      private final Map<BodyHandle, Boolean> clear = new HashMap<>();
      private int tornSent;

      @Override
      public Entity entity() {
         return Su25Assembly.this.entity;
      }

      @Override
      public List<BodyHandle> stepped() {
         return Su25Assembly.this.bodies;
      }

      @Override
      public List<BodyHandle> held() {
         return Su25Assembly.this.bodies;
      }

      @Override
      public BodyHandle root() {
         return Su25Assembly.this.fuselage;
      }

      @Override
      public List<String> layout() {
         return this.layout;
      }

      @Override
      public ForgeAssemblyBinding binding() {
         return Su25Assembly.this.binding;
      }

      @Override
      public boolean live() {
         return Su25Assembly.this.owner.attached(Su25Assembly.this);
      }

      @Override
      public boolean allowed() {
         if (!Su25Assembly.this.entity.displayMode() && !Su25Assembly.this.entity.wreckStage().destroyed() && Su25Assembly.this.entity.ejection() < 2) {
            Su25Airframe a = Su25Assembly.this.aircraft.airframe();

            for (Su25Part part : Su25Part.values()) {
               if (a.broken(part)) {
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
         return Su25Assembly.this.entity.getControllingPassenger() instanceof Player p ? p : null;
      }

      @Override
      public boolean ready() {
         return Su25Assembly.this.timeline.ready(Su25Assembly.this.bodies) && Su25Assembly.this.entity.shown() != null;
      }

      @Override
      public boolean canStart() {
         int g = Su25Assembly.this.entity.shown().gearPhase();
         return g == 0 || g == 2 && Su25Assembly.this.owner.physics().state(Su25Assembly.this.fuselage).linearVelocity().length() > 15.0;
      }

      @Override
      public boolean flies() {
         double g = Su25Assembly.this.groundY;
         return !Double.isFinite(g) || Su25Assembly.this.owner.physics().state(Su25Assembly.this.fuselage).position().y() - g > 6.0;
      }

      @Override
      public boolean layTerrain(ForgeTerrainBridge terrain) {
         ForgeTerrainBridge.AirTerrain air = terrain.airTerrain(Su25Assembly.this.bodies, 150.0);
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
               for (BodyHandle b : Su25Assembly.this.bodies) {
                  if (!Boolean.valueOf(air.clearAir()).equals(this.clear.put(b, air.clearAir()))) {
                     Su25Assembly.this.owner.physics().setClearAir(b, air.clearAir());
                  }
               }
            }

            return ready;
         }
      }

      @Override
      public Object input() {
         BodyState root = Su25Assembly.this.owner.physics().state(Su25Assembly.this.fuselage);
         Su25Assembly.this.groundY = Su25Assembly.this.surface(root.position().x(), root.position().z());
         return VehicleWorld.localInput(Su25Assembly.this.entity);
      }

      @Override
      public void step(Object input) {
         Su25Assembly.this.aircraft.beforeStep(input == null ? Su25Assembly.this.aircraft.airframe().controls() : (Su25Controls)input);
         Su25Assembly.this.aircraft.airframe().airless(false);
         Consumer<Su25Assembly> assist = Su25Assembly.ASSIST;
         if (assist != null) {
            assist.accept(Su25Assembly.this);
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
         Su25Airframe a = Su25Assembly.this.aircraft.airframe();

         for (Su25Part part : Su25Part.values()) {
            if (a.broken(part)) {
               torn |= 1 << part.ordinal();
            }
         }

         if (torn != this.tornSent) {
            Su25Assembly.LOG
               .info(
                  "SU25 {} prediction: this machine's airframe lost parts (mask {} after {})",
                  new Object[]{Su25Assembly.this.entity.getUUID(), torn, this.tornSent}
               );
            this.tornSent = torn;
         }

         VehicleNetwork.CHANNEL
            .sendToServer(new VehicleNetwork.AuxDrive(Su25Assembly.this.entity.getId(), Su25Assembly.this.entity.getUUID(), sequence, packet, torn));
      }

      @Override
      public void started() {
         Su25Network.State s = Su25Assembly.this.entity.shown();
         if (s != null && (s.gearPhase() == 0 || s.gearPhase() == 2)) {
            Su25Assembly.this.gear().locked(s.gearPhase() == 0);
         }

         if (s != null && s.enginesOn()) {
            Su25Airframe a = Su25Assembly.this.aircraft.airframe();
            a.engine(0).setRunning(s.spoolLeft());
            a.engine(1).setRunning(s.spoolRight());
         }
      }

      @Override
      public void reported(int torn) {
         Su25Airframe a = Su25Assembly.this.aircraft.airframe();

         for (Su25Part part : Su25Part.values()) {
            if ((torn >> part.ordinal() & 1) != 0 && !a.broken(part)) {
               Su25Assembly.LOG.info("SU25 {}: its pilot's machine reports {} torn off", Su25Assembly.this.entity.getUUID(), part);
               a.tearOff(part);
            }
         }
      }
   }

   private record Telemetry(
      UUID pilot,
      int phase,
      int progress,
      int surfaces,
      int airbrake,
      int throttle,
      boolean engines,
      List<Su25Network.Station> stations,
      int fuel,
      int dropped,
      int gun
   ) {
   }
}
