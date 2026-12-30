package ivf.forge.vehicle;

import ivf.forge.ForgeAssemblyBinding;
import ivf.forge.ForgeCollisionScene;
import ivf.forge.ForgeGeometry;
import ivf.forge.ForgeTerrainBridge;
import ivf.forge.ForgeVanillaClearance;
import ivf.humvee.DrivePlayout;
import ivf.humvee.GlassWindows;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeSnapshotLayout;
import ivf.humvee.ParkedPoseGate;
import ivf.humvee.VehiclePoseBuffer;
import ivf.humvee.VehiclePoseHistory;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.BlockColliderCache;
import ivf.physics.bridge.CollisionBox;
import ivf.physics.bridge.PhysicsTickClock;
import ivf.physics.bridge.TerrainShare;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldConfig;
import ivf.physics.world.WorldSnapshot;
import ivf.render.scene.RenderAssembly;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf"
)
public final class VehicleWorld implements AutoCloseable {
   private final Map<BodyHandle, Boolean> airborneClear = new HashMap<>();
   private final Set<BodyHandle> heldAirborne = new HashSet<>();
   private final Map<Entity, VehicleWorld.Auxiliary> auxiliaries = new LinkedHashMap<>();
   private final Set<VehicleWorld.Auxiliary> heldAuxiliaries = Collections.newSetFromMap(new IdentityHashMap<>());
   private boolean publishing;
   private final Set<HumveeEntity> leavingEntries = new LinkedHashSet<>();
   private final Set<Entity> leavingAuxiliaries = new LinkedHashSet<>();
   private static final Map<Level, VehicleWorld> WORLDS = Collections.synchronizedMap(new IdentityHashMap<>());
   private static final Set<Level> UNLOADED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
   private static final Logger LOG = LoggerFactory.getLogger(VehicleWorld.class);
   public static final double TERRAIN_ACCELERATION = 150.0;
   private static final double RUNAWAY_SPEED = 150.0;
   private static final double RUNAWAY_OMEGA = 200.0;
   private static final double RUNAWAY_TIP = 120.0;
   private static final boolean RUNAWAY_GOVERNOR = !"false".equals(System.getProperty("ivf.runawayGovernor"));
   private static final double SLOW_TICK_MS = 20.0;
   private static final int SLOW_STREAK = 5;
   private static final long SLOW_REPORT_MS = 60000L;
   private static final long RUNAWAY_REPORT_MS = 30000L;
   private static final boolean LEGACY_POSE_BENCHMARK = Boolean.getBoolean("ivf.legacyPoseBenchmark");
   private boolean closed;
   private final Level level;
   private final PhysicsWorld world;
   private final PhysicsTickClock clock;
   private final ForgeTerrainBridge terrain;
   private final ForgeCollisionScene scene;
   private long clientPoseTick;
   private final Map<HumveeEntity, VehicleWorld.Entry> entries = new LinkedHashMap<>();
   private List<WorldSnapshot> tickPoses = List.of();
   private final Map<HumveeEntity, ParkedPoseGate> publication = new IdentityHashMap<>();
   private final Map<HumveeEntity, String> held = new IdentityHashMap<>();
   private static final String DISPLAY = "hangar display";
   private static final String DORMANT = "no player near";
   static final double DORMANT_FREEZE = 72.0;
   static final double DORMANT_THAW = 64.0;
   private final Set<Entity> dormant = Collections.newSetFromMap(new WeakHashMap<>());
   public static Boolean DORMANCY_FOR_TESTS;
   private static final String OVER_BUDGET = "over the terrain budget";
   private int overBudget;
   private long overBudgetReported;
   private static final boolean REST_HOLD = !"false".equals(System.getProperty("ivf.restHold"));
   static final double REST_FREEZE = 13.0;
   static final double REST_THAW = 10.0;
   static final double MOVER_FREEZE = 48.0;
   static final double MOVER_THAW = 40.0;
   private static final int REST_TICKS = 60;
   private static final int REST_PUSHES = 64;
   private final Map<Entity, VehicleWorld.Rest> rests = new WeakHashMap<>();
   private final List<double[]> movers = new ArrayList<>();
   private final Set<BodyHandle> heldDebris = new HashSet<>();
   private final Map<HumveeEntity, Quat> lastRotation = new IdentityHashMap<>();
   private long faultTick = Long.MIN_VALUE;
   private int consecutiveFaults;
   private int slowStreak;
   private long slowReportedAt;
   private final Map<String, Long> runawayReported = new HashMap<>();
   private final Map<VehicleWorld.Auxiliary, long[]> holdsReported = new IdentityHashMap<>();
   private IvfSettings settings;
   private VehicleMode appliedMode;
   private double physicsAverage;
   private int physicsFilled;
   private int floorTicks;
   private long guardIgnoreUntil;
   private long governorNotice;
   private double chainLimit = Double.POSITIVE_INFINITY;
   private static final Map<Level, Long> LAST_STEPS = Collections.synchronizedMap(new WeakHashMap<>());
   public static volatile DoubleSupplier framePartial = () -> Double.NaN;
   public static volatile LongSupplier frameNanos = System::nanoTime;
   private long tickNanos = System.nanoTime();
   private double renderOffset;
   private double smoothTick = Double.NaN;
   private long smoothNanos;
   private static final double SMOOTH_GAIN = 0.1;
   private static final double SMOOTH_SNAP = 0.5;
   static final boolean CLIENT_DRIVE = !"false".equals(System.getProperty("ivf.clientDrive"));
   public static final boolean CLIENT_PREDICTION = !"false".equals(System.getProperty("ivf.clientPrediction"));
   static final int DRIVE_TIMEOUT = 20;
   static final double DRIVE_REACH = 200.0;
   static final double DRIVE_MARGIN = 10.0;
   static final double DRIVE_SPEED_FACTOR = 2.5;
   static final int AUTHORITY_REMINDER = 100;
   static final int REFUSED_TICKS = 40;
   private final Map<Entity, VehicleWorld.ClientDrive> clientDriven = new IdentityHashMap<>();
   private final Map<Entity, VehicleWorld.TakenBack> takenBack = new WeakHashMap<>();
   static final int LATE_POSES = 30;
   private long untrackedReported = -4611686018427387904L;
   private static final double CARRY_JUMP = 1.0;
   private VehicleWorld.Prediction prediction;
   private static final Map<Entity, Long> refusedUntil = Collections.synchronizedMap(new WeakHashMap<>());
   private static Boolean serverClimbAssist;
   private static long driveSequence;
   public static volatile Function<HumveeEntity, HumveeRig.Input> localDriverInput = e -> null;
   private static final Map<Class<?>, Function<Entity, Object>> LOCAL_INPUT = new ConcurrentHashMap<>();
   public static final double NEAR_RANGE = 48.0;
   public static final double FAR_RANGE = 112.0;
   private final ArrayList<ServerPlayer> remoteViewers = new ArrayList<>();
   private final ArrayList<ServerPlayer> recipients = new ArrayList<>();
   public static boolean MEASURE;
   public static boolean HOLD_SHORT_OF_UNTICKED = true;
   private static final double REPLICA_SPEED_LIMIT = 1000.0;
   private boolean replicaSpeedReported;
   private static final String ENTITIES_UNTRACKED = "its chunks ahead do not track entities";
   private final Map<HumveeEntity, Integer> embeddedTicks = new HashMap<>();
   static final int UNSTICK_TICKS = 4;
   private final Map<HumveeEntity, VehicleWorld.PutOut> putOut = new HashMap<>();
   static final int UNSTICK_TRIES = 3;
   private static final double UNSTICK_PLACE = 1.0;
   private static final double SHARE_MOVING = 0.5;
   private static final double AIR_PAIR_MARGIN = 2.0;
   private static final Phase PHYSICS_PHASE = "end".equals(System.getProperty("ivf.physicsPhase")) ? Phase.END : Phase.START;

   public boolean clearAir(Entity entity) {
      VehicleWorld.Auxiliary entry = this.auxiliaries.get(entity);
      return entry != null && Boolean.TRUE.equals(this.airborneClear.get(entry.binding().root()));
   }

   public int terrainBodyCount() {
      return this.terrain.terrainBodyCount();
   }

   public boolean hasAuxiliary(Entity entity) {
      return this.auxiliaries.containsKey(entity);
   }

   public Map<String, BodyState> posesToSave(Entity entity, Collection<BodyHandle> bodies) {
      if (!this.closed && !this.world.faulted() && this.auxiliaries.containsKey(entity) && WORLDS.get(this.level) == this) {
         try {
            LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>();

            for (BodyHandle b : bodies) {
               poses.put(b.id(), this.world.state(b));
            }

            return poses;
         } catch (RuntimeException var6) {
            LOG.warn("IVF vehicle {}: its poses cannot be read for the save, the last known ones are written", entity.getUUID(), var6);
            return null;
         }
      } else {
         return null;
      }
   }

   public void attach(VehicleWorld.Auxiliary entry) {
      if (this.auxiliaries.putIfAbsent(entry.entity(), entry) != null) {
         throw new IllegalArgumentException("Repeated auxiliary vehicle");
      } else {
         this.scene.bind(entry.binding());
      }
   }

   public void detachAuxiliary(Entity entity) {
      this.detachAuxiliary(entity, true);
   }

   public void detachAuxiliary(Entity entity, boolean closeWhenEmpty) {
      if (this.publishing && closeWhenEmpty) {
         if (this.auxiliaries.containsKey(entity) && this.leavingAuxiliaries.add(entity)) {
            reportLeaving(entity);
         }
      } else {
         VehicleWorld.Auxiliary entry = this.auxiliaries.remove(entity);
         if (entry != null) {
            this.clientDriven.remove(entity);
            if (this.prediction != null && this.prediction.vehicle.entity() == entity) {
               this.prediction = null;
            }

            this.heldAuxiliaries.remove(entry);
            this.heldAirborne.removeAll(entry.bodies());
            entry.bodies().forEach(this.airborneClear::remove);
            this.holdsReported.remove(entry);
            this.scene.unbind(entry.binding());
            entry.release(this.world.faulted());
         }

         if (entry != null && closeWhenEmpty && this.entries.isEmpty() && this.auxiliaries.isEmpty()) {
            WORLDS.remove(this.level, this);
            this.close();
         }
      }
   }

   private static void reportLeaving(Entity e) {
      LOG.info(
         "IVF vehicle {} left the world while its tick was published (at {} {} {}): its bodies go after the publication",
         new Object[]{e.getUUID(), number(e.getX()), number(e.getY()), number(e.getZ())}
      );
   }

   private void detachLeaving() {
      for (HumveeEntity e : List.copyOf(this.leavingEntries)) {
         this.detachEntry(e);
      }

      for (Entity e : List.copyOf(this.leavingAuxiliaries)) {
         this.detachAuxiliary(e);
      }

      this.leavingEntries.clear();
      this.leavingAuxiliaries.clear();
   }

   private void beforeAllSteps() {
      for (Map.Entry<HumveeEntity, VehicleWorld.Entry> item : this.entries.entrySet()) {
         HumveeEntity e = item.getKey();
         if (!"no player near".equals(this.held.get(e))) {
            e.beforePhysicsStep(item.getValue().rig());
         }
      }

      for (VehicleWorld.Auxiliary a : this.auxiliaries.values()) {
         if (!this.asleep(a)) {
            a.beforeStep();
         }
      }
   }

   private boolean dormancy() {
      return DORMANCY_FOR_TESTS != null ? DORMANCY_FOR_TESTS : !(this.level.getServer() instanceof GameTestServer);
   }

   private void reportOverBudget(boolean[] served) {
      long wall = System.currentTimeMillis();
      if (this.overBudget != 0 && wall - this.overBudgetReported >= 30000L) {
         int have = 0;

         for (boolean one : served) {
            if (one) {
               have++;
            }
         }

         LOG.warn(
            "IVF terrain falls short: {} of {} vehicles and parts have it now, {} holds since the last report",
            new Object[]{have, served.length, this.overBudget}
         );
         this.overBudget = 0;
         this.overBudgetReported = wall;
      }
   }

   private void findMovers() {
      this.movers.clear();
      if (REST_HOLD) {
         for (Player player : this.level.players()) {
            if (player.isPassenger()) {
               this.movers.add(new double[]{player.getX(), player.getY(), player.getZ()});
            }
         }

         for (Map.Entry<HumveeEntity, VehicleWorld.Entry> item : this.entries.entrySet()) {
            if (!this.held.containsKey(item.getKey()) && this.moves(item.getKey(), item.getValue().rig().car().chassis())) {
               this.mover(item.getKey());
            }
         }

         for (VehicleWorld.Auxiliary a : this.auxiliaries.values()) {
            if (!this.heldAuxiliaries.contains(a) && this.moves(a.entity(), a.binding().root())) {
               this.mover(a.entity());
            }
         }
      }
   }

   private void mover(Entity e) {
      this.movers.add(new double[]{e.getX(), e.getY(), e.getZ()});
   }

   private boolean moves(Entity e, BodyHandle root) {
      return this.clientDriven.containsKey(e) || !this.world.sleeping(root) && this.world.state(root).linearVelocity().lengthSquared() > 1.0;
   }

   private boolean moverWithin(Entity e, double range) {
      for (double[] m : this.movers) {
         double x = m[0] - e.getX();
         double y = m[1] - e.getY();
         double z = m[2] - e.getZ();
         if (x * x + y * y + z * z < range * range) {
            return true;
         }
      }

      return false;
   }

   private BodyHandle rootOf(Entity e) {
      VehicleWorld.Entry entry = this.entries.get(e);
      if (entry != null) {
         return entry.rig().car().chassis();
      } else {
         VehicleWorld.Auxiliary a = this.auxiliaries.get(e);
         return a == null ? null : a.binding().root();
      }
   }

   private boolean running(Entity e) {
      VehicleWorld.Entry entry = this.entries.get(e);
      return entry != null ? entry.rig().engine().running() : !(e instanceof Bmp2Entity tracked && !tracked.running());
   }

   private long look(Entity e) {
      VehicleWorld.Entry entry = this.entries.get(e);
      if (entry == null) {
         return e instanceof Bmp2Entity tracked ? tracked.damageMask() * 31L + (tracked.running() ? 7 : 0) + tracked.crew().mask() * 8191L : 0L;
      } else {
         HumveeRig rig = entry.rig();
         HumveeDamage damage = ((HumveeEntity)e).damageState();
         return ((damage.brokenMask() * 31L + damage.puncturedMask()) * 8191L + openPanels(rig)) * 4L
            + (rig.engine().running() ? 2 : 0)
            + (rig.input().parking() ? 1 : 0);
      }
   }

   private int ground(Entity e, int before) {
      AABB box = e.getBoundingBox();
      int x0 = Mth.floor(box.minX - 0.5);
      int x1 = Mth.floor(box.maxX + 0.5);
      int z0 = Mth.floor(box.minZ - 0.5);
      int z1 = Mth.floor(box.maxZ + 0.5);
      int y0 = Mth.floor(box.minY) - 1;
      int hash = 1;
      MutableBlockPos at = new MutableBlockPos();

      for (int x = x0; x <= x1; x++) {
         for (int z = z0; z <= z1; z++) {
            LevelChunk chunk = this.level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk == null) {
               return before;
            }

            for (int y = y0; y <= y0 + 2; y++) {
               hash = hash * 31 + Block.getId(chunk.getBlockState(at.set(x, y, z)));
            }
         }
      }

      return hash;
   }

   private boolean resting(Entity e, double best, boolean was) {
      VehicleWorld.Rest rest = this.rests.computeIfAbsent(e, k -> new VehicleWorld.Rest());
      if (was) {
         if (!rest.held) {
            return false;
         } else {
            if (!rest.woken) {
               long now = this.level.getGameTime() + e.getId();
               if ((now & 3L) == 0L && this.look(e) != rest.look || (now & 31L) == 0L && this.ground(e, rest.ground) != rest.ground || TowRopes.roped(e)) {
                  rest.woken = true;
               }
            }

            return !rest.woken && best > 100.0 && !this.moverWithin(e, 40.0);
         }
      } else {
         rest.held = rest.woken = false;
         BodyHandle root = this.rootOf(e);
         if (root != null && this.world.sleeping(root) && !this.running(e) && !TowRopes.roped(e)) {
            if (++rest.still >= 60 && !(best <= 169.0) && !this.moverWithin(e, 48.0)) {
               rest.held = true;
               rest.look = this.look(e);
               rest.ground = this.ground(e, 0);
               rest.pushes.clear();
               return true;
            } else {
               return false;
            }
         } else {
            rest.still = 0;
            return false;
         }
      }
   }

   private void wakeRested(List<PhysicsWorld.HeldImpulse> impulses) {
      for (Entity e : List.copyOf(this.dormant)) {
         VehicleWorld.Rest rest = this.rests.get(e);
         if (rest != null && rest.held) {
            VehicleWorld.Entry entry = this.entries.get(e);
            VehicleWorld.Auxiliary a = entry == null ? this.auxiliaries.get(e) : null;
            if (entry != null || a != null) {
               List<BodyHandle> bodies = entry != null ? entry.rig().physicalBodies() : a.bodies();

               for (PhysicsWorld.HeldImpulse impulse : impulses) {
                  if (rest.pushes.size() < 64 && bodies.contains(impulse.body())) {
                     rest.pushes.add(impulse);
                     rest.woken = true;
                  }
               }
            }
         }
      }
   }

   private void release(Entity e, List<BodyHandle> bodies) {
      VehicleWorld.Rest rest = this.rests.get(e);
      if (rest != null && rest.held) {
         if (rest.woken) {
            this.world.thaw(bodies);
            rest.still = 0;
         } else {
            this.world.thawAsleep(bodies);
         }

         rest.held = rest.woken = false;

         for (PhysicsWorld.HeldImpulse p : rest.pushes) {
            try {
               if (p.point() == null) {
                  this.world.addAngularImpulse(p.body(), p.impulse());
               } else {
                  this.world.addImpulse(p.body(), p.impulse(), p.point());
               }
            } catch (IllegalArgumentException var7) {
            }
         }

         rest.pushes.clear();
      } else {
         this.world.thaw(bodies);
      }
   }

   private boolean asleep(VehicleWorld.Auxiliary a) {
      return this.dormant.contains(a.entity()) && this.heldAuxiliaries.contains(a);
   }

   private boolean dormant(Entity e) {
      if (this.dormancy() && e.getPassengers().isEmpty()) {
         double best = Double.MAX_VALUE;

         for (Player player : this.level.players()) {
            if (!player.isSpectator()) {
               best = Math.min(best, viewerDistanceSqr(player, e));
            }
         }

         boolean was = this.dormant.contains(e);
         boolean now = REST_HOLD && this.resting(e, best, was);
         VehicleWorld.Rest rest = this.rests.get(e);
         if (!now && (!was || rest == null || !rest.woken)) {
            now = was && (rest == null || !rest.held) ? best > 4096.0 : best > 5184.0;
         }

         if (now) {
            this.dormant.add(e);
         } else {
            this.dormant.remove(e);
         }

         return now;
      } else {
         this.dormant.remove(e);
         return false;
      }
   }

   public boolean dormantForTests(HumveeEntity e) {
      return "no player near".equals(this.held.get(e));
   }

   private List<BodyHandle> attachedBodies(HumveeRig rig) {
      if (rig.debrisBodies().isEmpty()) {
         return rig.physicalBodies();
      } else {
         Set<BodyHandle> debris = Set.copyOf(rig.debrisBodies());
         return rig.physicalBodies().stream().filter(h -> !debris.contains(h)).toList();
      }
   }

   private void reportHold(VehicleWorld.Auxiliary entry) {
      long wall = System.currentTimeMillis();
      long[] seen = this.holdsReported.computeIfAbsent(entry, k -> new long[]{-4611686018427387904L, 0L});
      seen[1]++;
      if (wall - seen[0] >= 30000L) {
         LOG.warn(
            "IVF aircraft {} held in the air: the chunks under its path are not loaded yet or over the terrain budget ({} holds since the last report)",
            entry.entity().getUUID(),
            seen[1]
         );
         seen[0] = wall;
         seen[1] = 0L;
      }
   }

   private void rememberStep() {
      if (!this.level.isClientSide) {
         LAST_STEPS.put(this.level, this.world.lastStep());
      }
   }

   private VehicleWorld(Level level) {
      int tileHeight = Integer.getInteger("ivf.terrainTileHeight", 1);
      if (tileHeight != 1 && tileHeight != 2 && tileHeight != 4 && tileHeight != 8) {
         throw new IllegalArgumentException("Terrain tile height must be 1, 2, 4 or 8");
      } else {
         this.level = level;
         this.world = new PhysicsWorld(WorldConfig.vehicle(), level.isClientSide ? 0 : PhysicsWorld.recommendedWorkers());
         Long before = level.isClientSide ? null : LAST_STEPS.get(level);
         if (before != null) {
            this.world.continueFrom(before);
         }

         this.world.setContactDiagnostics(false);
         if (RUNAWAY_GOVERNOR) {
            this.world.limitRunaways(150.0, 200.0, 120.0);
         }

         this.clock = new PhysicsTickClock(this.world);
         this.terrain = new ForgeTerrainBridge(level, this.world, CollisionContext.empty(), 7000, true, tileHeight);
         this.scene = ForgeCollisionScene.register(level, this.world, List.of());
      }
   }

   public static VehicleWorld get(Level level) {
      synchronized (WORLDS) {
         VehicleWorld existing = WORLDS.get(level);
         if (existing != null) {
            return existing;
         } else if (UNLOADED.contains(level)) {
            throw new IllegalStateException("IVF world requested for an unloaded level");
         } else {
            VehicleWorld created = new VehicleWorld(level);
            WORLDS.put(level, created);
            return created;
         }
      }
   }

   public static VehicleWorld find(Level level) {
      return WORLDS.get(level);
   }

   public static void tickIfPresent(Level level) {
      VehicleWorld manager = WORLDS.get(level);
      if (manager != null) {
         manager.tick();
      }
   }

   public static void beginClientTickIfPresent(Level level) {
      VehicleWorld manager = WORLDS.get(level);
      if (manager != null && level.isClientSide) {
         manager.clientPoseTick++;
         manager.tickNanos = frameNanos.getAsLong();
      }
   }

   public double arrivalClock() {
      double wall = this.clientPoseTick + Math.max(0.0, (frameNanos.getAsLong() - this.tickNanos) / 5.0E7);
      double partial = framePartial.getAsDouble();
      return partial >= 0.0 && partial < 1.0 ? this.clientPoseTick + Math.max(0L, Math.round(wall - this.clientPoseTick - partial)) + partial : wall;
   }

   public long clientPresentationTick() {
      return this.clientPoseTick;
   }

   public static void beginClientFrameIfPresent(Level level, double partial) {
      VehicleWorld manager = level == null ? null : WORLDS.get(level);
      if (manager != null && level.isClientSide && partial >= 0.0 && partial <= 1.0) {
         manager.beginFrame(manager.clientPoseTick + partial, frameNanos.getAsLong());
      }
   }

   private void beginFrame(double game, long nanos) {
      double ahead = this.smoothTick + (nanos - this.smoothNanos) / 5.0E7;
      double gap = game - ahead;
      this.smoothTick = !Double.isNaN(this.smoothTick) && !(Math.abs(gap) > 0.5) ? Math.max(this.smoothTick, ahead + gap * 0.1) : game;
      this.smoothNanos = nanos;
      this.renderOffset = this.smoothTick - game;
   }

   public double clientRenderTick() {
      return this.clientPoseTick + this.renderOffset;
   }

   public static double renderSeconds(Level level, double partial) {
      VehicleWorld manager = level == null ? null : WORLDS.get(level);
      return manager == null ? Double.NaN : (manager.clientRenderTick() + partial) * 0.05;
   }

   public boolean contains(HumveeEntity e) {
      return this.entries.containsKey(e);
   }

   public static List<Entity> vehicles(Level level) {
      VehicleWorld manager = WORLDS.get(level);
      if (manager == null) {
         return List.of();
      } else {
         ArrayList<Entity> all = new ArrayList<>(manager.entries.size() + manager.auxiliaries.size());
         all.addAll(manager.entries.keySet());
         all.addAll(manager.auxiliaries.keySet());
         return all;
      }
   }

   public boolean held(HumveeEntity e) {
      return this.held.containsKey(e);
   }

   public BodyState rootIfPresent(HumveeEntity e) {
      VehicleWorld.Entry entry = this.entries.get(e);
      return entry == null ? null : this.world.state(entry.rig().car().chassis());
   }

   public PhysicsWorld physics() {
      return this.world;
   }

   public boolean clientDriven(Entity e) {
      return this.clientDriven.containsKey(e);
   }

   public BodyState driverPose(Entity e, Entity shooter) {
      VehicleWorld.ClientDrive drive = this.clientDriven.get(e);
      return drive != null && shooter != null && drive.driver.equals(shooter.getUUID()) && this.level.getGameTime() - drive.lastTick <= 10L
         ? drive.playout.newestPose(drive.vehicle.root().id())
         : null;
   }

   public static Vec3 carried(BodyState held, BodyState driver, Vec3 point) {
      return driver.worldPoint(held.rotation().conjugate().rotate(point.subtract(held.position())));
   }

   boolean acceptDrive(HumveeEntity e, Player player, VehicleNetwork.Drive drive) {
      VehicleWorld.Entry entry = this.entries.get(e);
      return entry != null && !this.level.isClientSide && !this.closed
         ? this.accept(new VehicleWorld.Wheeled(e, entry), player, drive.bodies(), drive.sequence())
         : false;
   }

   public boolean acceptDrive(Player player, VehicleNetwork.AuxDrive drive) {
      if (!this.level.isClientSide && !this.closed) {
         Entity entity = this.level.getEntity(drive.entity());
         VehicleWorld.Auxiliary entry = entity == null ? null : this.auxiliaries.get(entity);
         VehicleWorld.Drivable vehicle = entry == null ? null : entry.drivable();
         if (vehicle != null && entity.getUUID().equals(drive.uuid()) && vehicle.driver() == player) {
            List<String> layout = vehicle.layout();
            HashMap<String, BodyState> poses = new HashMap<>();

            for (Map.Entry<Integer, BodyState> item : drive.bodies().entrySet()) {
               if (item.getKey() >= layout.size()) {
                  return false;
               }

               poses.put(layout.get(item.getKey()), item.getValue());
            }

            boolean taken = this.accept(vehicle, player, poses, drive.sequence());
            if (taken && drive.flags() != 0) {
               vehicle.reported(drive.flags());
            }

            return taken;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private boolean accept(VehicleWorld.Drivable vehicle, Player player, Map<String, BodyState> poses, long sequence) {
      Entity e = vehicle.entity();
      VehicleWorld.ClientDrive existing = this.clientDriven.get(e);
      if (existing != null && existing.driver.equals(player.getUUID()) && sequence <= existing.sequence) {
         return false;
      } else {
         if (existing == null) {
            VehicleWorld.TakenBack told = this.takenBack.get(e);
            if (told != null) {
               if (told.driver.equals(player.getUUID()) && this.level.getGameTime() < told.until) {
                  return false;
               }

               this.takenBack.remove(e);
            }
         }

         BodyState root = poses.get(vehicle.root().id());
         boolean allowed = CLIENT_DRIVE && vehicle.allowed() && root != null && !TowRopes.roped(e);
         if (allowed && HOLD_SHORT_OF_UNTICKED && !this.terrain.entitiesTracked(root.position(), root.linearVelocity())) {
            allowed = false;
            if (this.level.getGameTime() - this.untrackedReported > 200L) {
               this.untrackedReported = this.level.getGameTime();
               LOG.info(
                  "IVF vehicle {}: its driver's pose at {} {} {} (velocity {} m/s) is short of the chunks that track entities; the server holds it",
                  new Object[]{
                     e.getUUID(),
                     number(root.position().x()),
                     number(root.position().y()),
                     number(root.position().z()),
                     number(root.linearVelocity().length())
                  }
               );
            }
         }

         Vec3 from = existing != null && existing.driver.equals(player.getUUID()) && existing.lastRoot != null
            ? existing.lastRoot
            : this.world.state(vehicle.root()).position();
         double gap = allowed ? root.position().subtract(from).length() : 0.0;
         if (allowed && gap > 0.0) {
            double since = existing != null && existing.driver.equals(player.getUUID()) && existing.lastNano != 0L
               ? Math.min(4.0, (System.nanoTime() - existing.lastNano) / 1.0E9)
               : 1.0;
            double speed = Math.max(root.linearVelocity().length(), this.world.state(vehicle.root()).linearVelocity().length());
            double reach = Math.min(200.0, 10.0 + 2.5 * speed * Math.max(since, 0.1));
            if (gap > reach) {
               LOG.warn(
                  "IVF vehicle {}: its driver's pose is {} m from the server's (allowed {} m at {} m/s after {} s); the server's is kept",
                  new Object[]{e.getUUID(), number(gap), number(reach), number(speed), number(since)}
               );
               allowed = false;
            }
         }

         if (!allowed) {
            this.endClientDrive(e, true);
            this.sendAuthority(player, e, false);
            return false;
         } else {
            VehicleWorld.ClientDrive drive0 = existing;
            if (existing == null || !existing.driver.equals(player.getUUID()) || !existing.vehicle.equals(vehicle)) {
               this.endClientDrive(e, false);
               drive0 = new VehicleWorld.ClientDrive(player.getUUID(), vehicle);
               this.clientDriven.put(e, drive0);
               VehicleWorld.Auxiliary aux = this.auxiliaries.get(e);
               if (aux != null) {
                  ArrayList<BodyHandle> stood = new ArrayList<>();
                  if (this.heldAuxiliaries.remove(aux)) {
                     stood.addAll(aux.bodies());
                  }

                  for (BodyHandle b : aux.bodies()) {
                     if (this.heldAirborne.remove(b)) {
                        stood.add(b);
                     }
                  }

                  if (!stood.isEmpty()) {
                     stood.removeAll(Set.copyOf(vehicle.held()));
                     this.thawExisting(stood);
                  }
               }

               BodyState serverRoot = this.world.state(vehicle.root());
               LOG.info(
                  "IVF vehicle {} is driven by {}'s machine (its pose is {} m from the server's, its velocity {} m/s apart)",
                  new Object[]{
                     e.getUUID(),
                     player.getName().getString(),
                     number(root.position().subtract(serverRoot.position()).length()),
                     number(root.linearVelocity().subtract(serverRoot.linearVelocity()).length())
                  }
               );
            }

            drive0.sequence = sequence;
            drive0.playout.offer(sequence, poses);
            drive0.lastTick = this.level.getGameTime();
            drive0.lastNano = System.nanoTime();
            drive0.lastRoot = root.position();
            if (this.level.getGameTime() - drive0.grantedTick >= 100L) {
               drive0.grantedTick = this.level.getGameTime();
               this.sendAuthority(player, e, true);
            }

            return true;
         }
      }
   }

   private void sendAuthority(Player player, Entity e, boolean granted) {
      if (player instanceof ServerPlayer server) {
         VehicleNetwork.CHANNEL
            .send(PacketDistributor.PLAYER.with(() -> server), new VehicleNetwork.Authority(e.getId(), granted, this.vehicleMode().climbAssist()));
      }
   }

   private void endClientDrive(Entity e, boolean tell) {
      VehicleWorld.ClientDrive drive = this.clientDriven.remove(e);
      if (drive != null) {
         LOG.info("IVF vehicle {} is the server's again", e.getUUID());
         if (!this.held.containsKey(e)) {
            Map<BodyHandle, BodyState> poses = this.played(drive, drive.playout.target(drive.heldIds));
            BodyState hull = poses.get(drive.vehicle.root());
            BodyState last = drive.playout.newestPose(drive.vehicle.root().id());
            if (hull != null && last != null && hull.linearVelocity().length() < 0.5 * last.linearVelocity().length() && drive.vehicle.flies()) {
               poses.replaceAll(
                  (h, s) -> {
                     BodyState v = drive.playout.newestPose(h.id());
                     return (BodyState)(v == null
                        ? s
                        : new BodyState(s.position(), s.rotation(), s.centerOfMass(), v.linearVelocity(), v.angularVelocity(), s.active()));
                  }
               );
            }

            try {
               if (!poses.isEmpty()) {
                  this.world.poseHeld(poses);
               }
            } catch (IllegalArgumentException var8) {
            }

            this.thawExisting(drive.heldBodies);
         }

         Player player = tell ? this.level.getPlayerByUUID(drive.driver) : null;
         if (player != null && player.getVehicle() == e) {
            this.sendAuthority(player, e, false);
            this.takenBack.put(e, new VehicleWorld.TakenBack(drive.driver, this.level.getGameTime() + 30L));
         }
      }
   }

   private void thawExisting(Collection<BodyHandle> bodies) {
      for (BodyHandle h : bodies) {
         try {
            this.world.thaw(List.of(h));
         } catch (IllegalArgumentException var5) {
         }
      }
   }

   private void followDrivers() {
      List<PhysicsWorld.HeldImpulse> impulses = this.world.takeHeldImpulses();
      if (!impulses.isEmpty() && !this.dormant.isEmpty()) {
         this.wakeRested(impulses);
      }

      if (!this.clientDriven.isEmpty()) {
         long now = this.level.getGameTime();

         for (Entity e : List.copyOf(this.clientDriven.keySet())) {
            VehicleWorld.ClientDrive drive = this.clientDriven.get(e);
            Player driver = drive.vehicle.driver();
            boolean quiet = now - drive.lastTick > 20L;
            boolean roped = TowRopes.roped(e);
            if (e.isRemoved()
               || !drive.vehicle.live()
               || !drive.vehicle.allowed()
               || driver == null
               || !driver.getUUID().equals(drive.driver)
               || quiet
               || roped) {
               this.endClientDrive(e, quiet || roped);
            }
         }

         if (!impulses.isEmpty()) {
            IdentityHashMap<Entity, List<VehicleNetwork.Push>> kicks = new IdentityHashMap<>();

            for (PhysicsWorld.HeldImpulse impulse : impulses) {
               for (Map.Entry<Entity, VehicleWorld.ClientDrive> item : this.clientDriven.entrySet()) {
                  Entity ex = item.getKey();
                  VehicleWorld.Drivable vehicle = item.getValue().vehicle;
                  if (vehicle.held().contains(impulse.body())) {
                     int index = vehicle.layout().indexOf(impulse.body().id());
                     if (index >= 0) {
                        BodyState pose = this.world.state(impulse.body());
                        Vec3 local = impulse.point() == null ? null : pose.rotation().conjugate().rotate(impulse.point().subtract(pose.position()));
                        List<VehicleNetwork.Push> pushes = kicks.computeIfAbsent(ex, k -> new ArrayList<>());
                        if (pushes.size() < 64) {
                           pushes.add(new VehicleNetwork.Push(index, impulse.impulse(), local));
                        }
                     }
                     break;
                  }
               }
            }

            kicks.forEach((ex, pushesx) -> {
               if (this.level.getPlayerByUUID(this.clientDriven.get(ex).driver) instanceof ServerPlayer player) {
                  VehicleNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new VehicleNetwork.Kick(ex.getId(), pushesx));
               }
            });
         }
      }
   }

   private void holdClientDriven() {
      for (Map.Entry<Entity, VehicleWorld.ClientDrive> item : this.clientDriven.entrySet()) {
         VehicleWorld.ClientDrive drive = item.getValue();
         List<BodyHandle> bodies = drive.vehicle.held();
         Set<BodyHandle> current = bodies.equals(drive.heldList) ? drive.heldBodies : Set.copyOf(bodies);
         if (current != drive.heldBodies) {
            drive.heldList = List.copyOf(bodies);
            HashMap<String, BodyHandle> byId = new HashMap<>();

            for (BodyHandle h : bodies) {
               byId.put(h.id(), h);
            }

            drive.heldById = byId;
         }

         if (!current.equals(drive.heldBodies)) {
            ArrayList<BodyHandle> released = new ArrayList<>(drive.heldBodies);
            released.removeAll(current);
            this.thawExisting(released);
            drive.heldBodies = current;
            drive.heldIds = current.stream().map(BodyHandle::id).toList();
         }

         this.world.freeze(bodies);
         if (drive.playout.advance()) {
            Map<BodyHandle, BodyState> poses = this.played(drive, drive.playout.held(drive.heldIds));
            if (!poses.isEmpty()) {
               this.carryApart(drive, poses);
               this.world.poseHeld(poses);
            }
         }
      }
   }

   private void carryApart(VehicleWorld.ClientDrive drive, Map<BodyHandle, BodyState> poses) {
      BodyState to = poses.get(drive.vehicle.root());
      if (to != null) {
         BodyState from = this.world.state(drive.vehicle.root());
         if (!(to.position().subtract(from.position()).length() < 1.0)) {
            Quat turn = to.rotation().multiply(from.rotation().conjugate());

            for (BodyHandle b : drive.vehicle.stepped()) {
               if (!drive.heldBodies.contains(b)) {
                  try {
                     BodyState s = this.world.state(b);
                     Vec3 arm = turn.rotate(s.centerOfMass().subtract(from.position()));
                     if (!(arm.length() > 12.0)) {
                        Vec3 center = to.position().add(arm);
                        Quat q = turn.multiply(s.rotation());
                        Vec3 local = s.rotation().conjugate().rotate(s.centerOfMass().subtract(s.position()));
                        this.world
                           .restoreLoosePose(
                              b, new BodyState(center.subtract(q.rotate(local)), q, center, to.pointVelocity(center), to.angularVelocity(), true)
                           );
                     }
                  } catch (IllegalStateException | IllegalArgumentException var13) {
                  }
               }
            }
         }
      }
   }

   private Map<BodyHandle, BodyState> played(VehicleWorld.ClientDrive drive, Map<String, BodyState> states) {
      Map<String, BodyHandle> handles = drive.heldById;
      HashMap<BodyHandle, BodyState> poses = new HashMap<>();
      states.forEach((id, state) -> {
         BodyHandle h = handles.get(id);
         if (h != null) {
            poses.put(h, state);
         }
      });
      return poses;
   }

   public static void localInput(Class<?> type, Function<Entity, Object> source) {
      LOCAL_INPUT.put(type, source);
   }

   public static Object localInput(Entity e) {
      for (Class<?> c = e.getClass(); c != null; c = c.getSuperclass()) {
         Function<Entity, Object> source = LOCAL_INPUT.get(c);
         if (source != null) {
            return source.apply(e);
         }
      }

      return null;
   }

   public boolean attached(VehicleWorld.Auxiliary entry) {
      return this.auxiliaries.get(entry.entity()) == entry;
   }

   public boolean predicting(Entity e) {
      return this.prediction != null && this.prediction.vehicle.entity() == e;
   }

   public VehiclePoseBuffer drawnTimeline(HumveeEntity e) {
      return this.drawnTimeline(e, e.poseBuffer);
   }

   public VehiclePoseBuffer drawnTimeline(Entity e, VehiclePoseBuffer server) {
      if (!this.predicting(e)) {
         return server;
      } else {
         this.prediction.server = server;
         return this.prediction.frames.ready() ? this.prediction.frames : server;
      }
   }

   public VehicleWorld.PredictedSource predictedSource(UUID id) {
      return this.prediction != null
            && this.prediction.server != null
            && this.prediction.server.ready()
            && this.prediction.frames.ready()
            && this.prediction.vehicle.entity().getUUID().equals(id)
         ? new VehicleWorld.PredictedSource(this.prediction.server, this.prediction.frames, this.prediction.vehicle.root().id())
         : null;
   }

   public void kick(Entity e, VehicleNetwork.Kick kick) {
      if (this.predicting(e)) {
         this.prediction.kicks.addAll(kick.pushes());
      }
   }

   public void authority(Entity e, VehicleNetwork.Authority authority) {
      serverClimbAssist = authority.climbAssist();
      if (this.predicting(e)) {
         this.climbAssist(this.prediction.vehicle, authority.climbAssist());
      }

      if (!authority.granted()) {
         refusedUntil.put(e, this.level.getGameTime() + 40L);
         if (this.predicting(e)) {
            this.stopPrediction();
         }
      }
   }

   private void climbAssist(VehicleWorld.Drivable vehicle, boolean enabled) {
      Object tag = this.world.tagHooks(vehicle.entity());

      try {
         vehicle.climbAssist(enabled);
      } finally {
         this.world.tagHooks(tag);
      }
   }

   private VehicleWorld.Drivable predictionCandidate() {
      if (!CLIENT_PREDICTION) {
         return null;
      } else {
         for (Map.Entry<HumveeEntity, VehicleWorld.Entry> item : this.entries.entrySet()) {
            HumveeEntity e = item.getKey();
            if (!e.isRemoved() && !e.displayFrozen() && e.getControllingPassenger() instanceof Player p && p.isLocalPlayer() && e.poseBuffer.ready(item.getValue().rig().bodies())) {
               Long until = refusedUntil.get(e);
               if ((until == null || this.level.getGameTime() >= until) && !TowRopes.roped(e)) {
                  return new VehicleWorld.Wheeled(e, item.getValue());
               }
            }
         }

         for (VehicleWorld.Auxiliary entry : this.auxiliaries.values()) {
            Entity e = entry.entity();
            VehicleWorld.Drivable vehicle = entry.drivable();
            if (!e.isRemoved() && vehicle != null && vehicle.driver() != null && vehicle.driver().isLocalPlayer()) {
               boolean going = this.prediction != null && this.prediction.vehicle.entity() == e;
               if (vehicle.ready() && vehicle.allowed() && (going || vehicle.canStart())) {
                  Long until = refusedUntil.get(e);
                  if ((until == null || this.level.getGameTime() >= until) && !TowRopes.roped(e)) {
                     return vehicle;
                  }
               }
            }
         }

         return null;
      }
   }

   private void startPrediction(VehicleWorld.Drivable vehicle) {
      this.prediction = new VehicleWorld.Prediction(vehicle);
      LOG.info("IVF client prediction: this machine steps vehicle {}", vehicle.entity().getUUID());
      this.climbAssist(vehicle, serverClimbAssist != null ? serverClimbAssist : this.vehicleMode().climbAssist());
      vehicle.binding().predictedTimeline(this.prediction.frames);
      vehicle.started();
   }

   private void stopPrediction() {
      VehicleWorld.Prediction p = this.prediction;
      this.prediction = null;
      if (p.vehicle.live()) {
         p.vehicle.binding().predictedTimeline(null);
         p.vehicle.stopped();
      }

      ArrayList<BodyHandle> all = new ArrayList<>();

      for (VehicleWorld.Entry entry : this.entries.values()) {
         all.addAll(entry.rig().bodies());
      }

      for (VehicleWorld.Auxiliary entry : this.auxiliaries.values()) {
         all.addAll(entry.bodies());
      }

      this.world.thaw(all);
   }

   private static WorldSnapshot localPose(WorldSnapshot captured) {
      return new WorldSnapshot(captured.worldId(), 0L, captured.step(), captured.time(), captured.bodies());
   }

   private WorldSnapshot predict(Map<BodyHandle, BodyState> replicas) {
      VehicleWorld.Prediction p = this.prediction;
      VehicleWorld.Drivable vehicle = p.vehicle;
      List<BodyHandle> own = vehicle.stepped();
      Entity entity = vehicle.entity();

      try {
         this.world.freeze(replicas.keySet());
         this.world.poseHeld(replicas);
         if (p.ice == null) {
            p.ice = WinterGround.footprint(entity);
         }

         WinterGround.ahead(entity, p.ice, this.world.state(vehicle.root()));
         boolean ready = vehicle.layTerrain(this.terrain);
         if (!ready && !p.held) {
            this.world.freeze(own);
            p.held = true;
            LOG.info("IVF client prediction: the terrain around vehicle {} is not there yet, it is held", vehicle.entity().getUUID());
         } else if (ready && p.held) {
            this.world.thaw(own);
            p.held = false;
            LOG.info("IVF client prediction: the terrain around vehicle {} is there, it goes on", vehicle.entity().getUUID());
         }

         if (!p.kicks.isEmpty()) {
            List<String> ids = vehicle.layout();

            for (VehicleNetwork.Push push : p.kicks) {
               if (push.index() >= 0 && push.index() < ids.size()) {
                  String id = ids.get(push.index());

                  for (BodyHandle h : own) {
                     if (h.id().equals(id)) {
                        if (push.localPoint() == null) {
                           this.world.addAngularImpulse(h, push.impulse());
                        } else {
                           this.world.addImpulse(h, push.impulse(), this.world.state(h).worldPoint(push.localPoint()));
                        }
                        break;
                     }
                  }
               }
            }

            p.kicks.clear();
         }

         Object input = vehicle.input();
         WorldSnapshot previous = this.world.snapshot();
         List<BodyHandle> bodies = vehicle.framed();
         ArrayList<WorldSnapshot> frames = new ArrayList<>(this.clock.stepsPerTick() + 1);
         frames.add(localPose(this.world.capturePoses(bodies)));
         Object tag = this.world.tagHooks(entity);
         this.world.isolateHooks(entity);

         try {
            this.clock.tick(i -> vehicle.step(input), i -> frames.add(localPose(this.world.capturePoses(bodies))));
         } finally {
            this.world.isolateHooks(null);
            this.world.tagHooks(tag);
         }

         vehicle.afterSteps();
         p.frames.accept(frames, Set.copyOf(bodies), (double)this.clientPoseTick);
         WorldSnapshot var26 = this.world.snapshot();
         Set layout = Set.copyOf(vehicle.layout());
         LinkedHashMap pose = new LinkedHashMap();

         for (BodyHandle hx : vehicle.held()) {
            if (layout.contains(hx.id())) {
               pose.put(hx.id(), var26.bodies().get(hx.id()));
            }
         }

         if (!p.held && pose.containsKey(vehicle.root().id())) {
            vehicle.send(pose, driveSequence++);
         }

         return previous;
      } catch (RuntimeException var20) {
         LOG.error("IVF client prediction of vehicle {} faulted; the server's poses are drawn again", entity.getUUID(), var20);
         refusedUntil.put(entity, this.level.getGameTime() + 200L);
         WORLDS.remove(this.level, this);
         this.closeFaulted();
         return null;
      }
   }

   public VehicleWorld.Entry ensure(HumveeEntity entity) {
      if (entity.isRemoved()) {
         throw new IllegalStateException("Removed vehicle");
      } else {
         VehicleWorld.Entry existing = this.entries.get(entity);
         if (existing != null) {
            return existing;
         } else {
            Object tag = this.world.tagHooks(entity);

            HumveeRig rig;
            try {
               rig = new HumveeRig(
                  this.world,
                  entity.physicsId(),
                  new Vec3(entity.getX(), entity.getY(), entity.getZ()),
                  entity.initialRotation(),
                  HumveeRig.InternalContacts.DISABLED,
                  this.level.isClientSide ? HumveeRig.PanelsMode.ARTICULATED : HumveeRig.PanelsMode.FUSED,
                  entity.variant()
               );
            } finally {
               this.world.tagHooks(tag);
            }

            try {
               Map<String, Double> holds = entity.initialDoorHolds();

               for (String panel : entity.initialDoors()) {
                  if (entity.variant().panels().stream().anyMatch(p -> p.mesh().equals(panel))) {
                     if (holds.containsKey(panel)) {
                        rig.holdDoor(panel, holds.get(panel));
                     } else {
                        rig.setDoor(panel, true);
                     }
                  }
               }

               rig.setClimbMode(this.vehicleMode().climbAssist());
               rig.water(new WaterColumns(this.level));
               if (this.level.isClientSide) {
                  rig.waterAuthority(false);
               }

               rig.applyDamage(entity.damageState(), entity.weaponSnapshot());
               DamagePersistence.restoreDebris(this.world, rig, entity.physicsId(), entity.savedDebris());
               ForgeAssemblyBinding binding = new ForgeAssemblyBinding(this.world, entity, rig.car().chassis(), rig.bodies());
               binding.presentationSupports(rig.car().wheels().stream().map(w -> w.body()).toList());
               binding.looseBodies(rig.debrisBodies());
               if (this.level.isClientSide) {
                  entity.poseBuffer.serverTimeline();
               }

               if (entity.variant().bike()) {
                  entity.poseBuffer.riderTimeline();
                  binding.dampedMotion(true);
               }

               if (this.level.isClientSide && !LEGACY_POSE_BENCHMARK) {
                  binding.renderTimeline(entity.poseBuffer, this::clientRenderTick);
               }

               if (!this.level.isClientSide && entity.exhibit()) {
                  this.world.setContactPeer(rig.bodies(), exhibitKey(entity));
               }

               this.scene.bind(binding);
               VehicleWorld.Entry entry = new VehicleWorld.Entry(rig, binding, new HumveePicker(rig));
               this.entries.put(entity, entry);
               return entry;
            } catch (Error | RuntimeException var10) {
               rig.close();
               throw var10;
            }
         }
      }
   }

   public BodyState root(HumveeEntity e) {
      return this.world.state(this.ensure(e).rig().car().chassis());
   }

   public RenderAssembly.Frame rendered(HumveeEntity e, double partial) {
      VehicleWorld.Entry entry = this.ensure(e);
      return entry.binding().renderFrame(partial);
   }

   public HumveePicker.Hit pick(HumveeEntity e, Vec3 start, Vec3 end, boolean seats) {
      HumveePicker picker = this.ensure(e).picker();
      picker.cargo(e.cargo() > 0);
      return picker.cast(this.world.snapshot().bodies(), start, end, seats);
   }

   public HumveePicker.SurfaceHit surface(HumveeEntity e, Vec3 start, Vec3 end) {
      return this.ensure(e).picker().surface(this.world.snapshot().bodies(), start, end);
   }

   public List<HumveePicker.BallisticHit> ballistic(HumveeEntity e, Vec3 start, Vec3 end) {
      VehicleWorld.Entry entry = this.ensure(e);
      entry.picker().kits(e.kitMask());
      VehicleCages.Layers cages = e.cages().layers(Vec3.ZERO);
      entry.picker().panels(cages, cages.boxes(), cages.protection());
      return entry.picker().ballistic(this.world.snapshot().bodies(), start, end, e.damageState(), e.weaponSnapshot());
   }

   Vec3 windowPoint(HumveeEntity e, GlassWindows.Window w, Vec3 local) {
      return this.ensure(e).picker().windowPoint(this.world.snapshot().bodies(), w, local);
   }

   double[] windowPlace(HumveeEntity e, GlassWindows.Window w, Vec3 point) {
      return this.ensure(e).picker().windowPlace(this.world.snapshot().bodies(), w, point);
   }

   public void syncDamage(HumveeEntity e) {
      VehicleWorld.Entry entry = this.ensure(e);
      entry.rig().applyDamage(e.damageState(), e.weaponSnapshot());
      if (!entry.binding().bodies().equals(entry.rig().bodies())) {
         this.scene.unbind(entry.binding());
         ForgeAssemblyBinding binding = new ForgeAssemblyBinding(this.world, e, entry.rig().car().chassis(), entry.rig().bodies());
         binding.presentationSupports(entry.rig().car().wheels().stream().map(w -> w.body()).toList());
         if (this.level.isClientSide) {
            e.poseBuffer.serverTimeline();
         }

         if (e.variant().bike()) {
            e.poseBuffer.riderTimeline();
            binding.dampedMotion(true);
         }

         if (this.level.isClientSide && !LEGACY_POSE_BENCHMARK) {
            binding.renderTimeline(e.poseBuffer, this::clientRenderTick);
         }

         this.scene.bind(binding);
         this.entries.put(e, new VehicleWorld.Entry(entry.rig(), binding, entry.picker()));
      }

      this.entries.get(e).binding().looseBodies(entry.rig().debrisBodies());
   }

   public HumveePicker.Hit pickRendered(HumveeEntity e, double partial, Vec3 start, Vec3 end, boolean seats) {
      VehicleWorld.Entry entry = this.ensure(e);
      entry.picker().cargo(e.cargo() > 0);
      return entry.picker().cast(entry.binding().renderFrame(partial).snapshot().bodies(), start, end, seats);
   }

   public void receive(HumveeEntity e, VehicleNetwork.State state) {
      if (this.level.isClientSide && e.getUUID().equals(state.uuid())) {
         if (state.variant() == e.variant() && state.livery() == e.livery()) {
            if (e.telemetry == null || state.step() >= e.telemetry.step()) {
               boolean repaired = (e.damageState().brokenMask() & ~state.broken()) != 0 || (e.damageState().puncturedMask() & ~state.punctured()) != 0;
               if (repaired) {
                  VehicleWorld.Entry old = this.entries.remove(e);
                  if (old != null) {
                     this.scene.unbind(old.binding());
                     old.rig().close();
                  }

                  BodyState root = state.bodies().get(e.physicsId() + "/chassis");
                  if (root == null) {
                     root = state.bodies().values().iterator().next();
                  }

                  e.rememberPhysics(root, Set.of(), new CompoundTag());
                  e.poseBuffer.clear();
               }

               e.receiveDamage(state.broken(), state.punctured());
               this.syncDamage(e);
               VehicleWorld.Entry entry = this.ensure(e);
               Set<BodyHandle> handles = Set.copyOf(entry.rig().bodies());
               if (state.bodies().keySet().equals(handles.stream().map(BodyHandle::id).collect(Collectors.toSet()))) {
                  if (e.telemetry == null || state.step() >= e.telemetry.step()) {
                     ArrayList<WorldSnapshot> frames = new ArrayList<>(state.poses().size() + 1);

                     for (VehicleNetwork.Pose pose : state.poses()) {
                        frames.add(this.replicaPose(pose.step(), pose.bodies(), handles));
                     }

                     frames.add(this.replicaPose(state.step(), state.bodies(), handles));
                     e.poseBuffer.accept(frames, handles, this.arrivalClock());
                     entry.binding().invalidateRendering();
                     e.telemetry = state;
                     e.engineHeard(state.running());
                     e.receiveSeats(state.seats());
                  }
               }
            }
         }
      }
   }

   private WorldSnapshot replicaPose(long step, Map<String, BodyState> poses, Set<BodyHandle> handles) {
      LinkedHashMap<String, BodyState> replica = new LinkedHashMap<>(poses);

      for (BodyHandle h : handles) {
         BodyState s = poses.get(h.id());
         Vec3 com = s.worldPoint(this.world.definition(h).mass().center());
         if (!Double.isFinite(com.x()) || !Double.isFinite(com.y()) || !Double.isFinite(com.z())) {
            throw new IllegalArgumentException("Network vehicle COM");
         }

         if (com.subtract(s.centerOfMass()).length() > 1.0E-4) {
            replica.put(h.id(), new BodyState(s.position(), s.rotation(), com, s.linearVelocity(), s.angularVelocity(), s.active()));
         }
      }

      return new WorldSnapshot(this.world.snapshot().worldId(), 0L, step, step * this.world.config().fixedStep(), replica);
   }

   private VehicleNetwork.State packet(HumveeEntity e, VehicleWorld.Entry entry) {
      LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>();
      WorldSnapshot snapshot = this.world.snapshot();

      for (BodyHandle h : entry.binding().bodies()) {
         poses.put(h.id(), snapshot.bodies().get(h.id()));
      }

      return this.state(e, entry, poses, snapshot.step());
   }

   public VehicleNetwork.State initialState(HumveeEntity e) {
      return this.packet(e, this.ensure(e));
   }

   public VehicleNetwork.State inspectionState(HumveeEntity e) {
      VehicleWorld.Entry entry = this.ensure(e);
      WorldSnapshot snapshot = this.world.snapshot();
      LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>();

      for (BodyHandle h : entry.binding().bodies()) {
         poses.put(h.id(), snapshot.bodies().get(h.id()));
      }

      return this.state(e, entry, poses, snapshot.step(), false);
   }

   public void repair(HumveeEntity entity, HumveeDamage.Part part) {
      if (this.level.isClientSide) {
         throw new IllegalStateException("Server service only");
      } else {
         VehicleWorld.Entry old = this.ensure(entity);
         BodyState root = this.world.state(old.rig().car().chassis());
         HumveeRig.Input input = old.rig().input();
         boolean running = old.rig().engine().running();
         boolean reverse = old.rig().engine().reverse();
         boolean lowRange = old.rig().engine().lowRange();
         HashMap<String, BodyState> poses = new HashMap<>();

         for (BodyHandle h : old.rig().physicalBodies()) {
            poses.put(h.id(), this.world.state(h));
         }

         CompoundTag debris = DamagePersistence.saveDebris(this.world, old.rig(), entity.physicsId());
         String repairedBody = part.wheel()
            ? old.rig().car().wheels().stream().filter(w -> w.definition().id().equals(part.id)).findFirst().orElseThrow().body().id()
            : (
               part.panel()
                  ? old.rig().doors().stream().filter(d -> d.spec().mesh().equals(part.id)).findFirst().orElseThrow().body().id()
                  : (old.rig().detachedWeapon(part) == null ? null : old.rig().detachedWeapon(part).id())
            );
         if (repairedBody != null) {
            debris.remove(repairedBody.substring(entity.physicsId().length()));
            poses.remove(repairedBody);
         }

         Set<String> open = old.rig().doors().stream().filter(d -> old.rig().open(d.spec().mesh())).map(d -> d.spec().mesh()).collect(Collectors.toSet());
         entity.damageState().repair(part);
         entity.rememberPhysics(root, open, old.rig().doorHolds(), debris);
         entity.setPos(root.position().x(), root.position().y(), root.position().z());
         this.entries.remove(entity);
         this.heldDebris.removeAll(old.rig().debrisBodies());
         this.scene.unbind(old.binding());
         old.rig().close();
         this.publication.remove(entity);
         this.tickPoses = List.of();
         VehicleWorld.Entry fresh = this.ensure(entity);
         fresh.rig().input(input);
         fresh.rig().engine().direction(reverse, 0.0);
         fresh.rig().engine().range(lowRange, 0.0);
         if (running && !entity.damageState().broken(HumveeDamage.Part.ENGINE)) {
            fresh.rig().engine().start();
         }

         for (BodyHandle body : fresh.rig().physicalBodies()) {
            BodyState pose = poses.get(body.id());
            if (pose != null) {
               Vec3 com = pose.worldPoint(this.world.definition(body).mass().center());
               this.world
                  .restoreLoosePose(body, new BodyState(pose.position(), pose.rotation(), com, pose.linearVelocity(), pose.angularVelocity(), pose.active()));
            }
         }
      }
   }

   private static int openPanels(HumveeRig rig) {
      int doors = 0;

      for (int i = 0; i < rig.variant().panels().size(); i++) {
         if (rig.open(rig.variant().panels().get(i).mesh())) {
            doors |= 1 << i;
         }
      }

      return doors;
   }

   private VehicleNetwork.State state(HumveeEntity e, VehicleWorld.Entry entry, Map<String, BodyState> poses, long step) {
      return this.state(e, entry, poses, step, true);
   }

   private VehicleNetwork.State state(HumveeEntity e, VehicleWorld.Entry entry, Map<String, BodyState> poses, long step, boolean includeHistory) {
      return this.state(e, entry, poses, step, includeHistory ? VehicleWorld.History.FULL : VehicleWorld.History.NONE);
   }

   private VehicleNetwork.State state(HumveeEntity e, VehicleWorld.Entry entry, Map<String, BodyState> poses, long step, VehicleWorld.History mode) {
      HumveeRig rig = entry.rig();
      boolean includeHistory = mode != VehicleWorld.History.NONE;
      ArrayList<VehicleNetwork.Pose> history = new ArrayList<>();
      if (includeHistory && this.tickPoses.size() == this.clock.stepsPerTick() && this.tickPoses.get(0).step() == step - this.clock.stepsPerTick()) {
         boolean compatible = true;

         for (WorldSnapshot frame : this.tickPoses) {
            if ((mode != VehicleWorld.History.SPARSE || (step - frame.step() & 1L) == 0L)
               && (mode != VehicleWorld.History.SPARSE || step - frame.step() < this.clock.stepsPerTick())) {
               LinkedHashMap<String, BodyState> selected = new LinkedHashMap<>();

               for (String id : poses.keySet()) {
                  BodyState pose = frame.bodies().get(id);
                  if (pose == null) {
                     compatible = false;
                     break;
                  }

                  Vec3 a = pose.rotation().conjugate().rotate(pose.centerOfMass().subtract(pose.position()));
                  BodyState end = poses.get(id);
                  Vec3 b = end.rotation().conjugate().rotate(end.centerOfMass().subtract(end.position()));
                  if (a.subtract(b).length() > 1.0E-5) {
                     compatible = false;
                     break;
                  }

                  selected.put(id, pose);
               }

               if (!compatible) {
                  break;
               }

               history.add(new VehicleNetwork.Pose(frame.step(), selected));
            }
         }

         if (!compatible) {
            history.clear();
         }
      }

      return new VehicleNetwork.State(
         e.getId(),
         e.getUUID(),
         step,
         poses,
         e.seatMap(),
         rig.engine().running(),
         (float)rig.output().rpm(),
         rig.engine().reverse() ? -1 : Math.max(1, rig.output().gear()),
         rig.engine().reverse(),
         rig.input().parking(),
         (float)rig.speed(),
         openPanels(rig),
         rig.engine().lowRange(),
         e.variant(),
         e.livery(),
         (float)rig.input().throttle(),
         (float)rig.input().brake(),
         e.damageState().brokenMask(),
         e.damageState().puncturedMask(),
         history
      );
   }

   private void publish(HumveeEntity e, VehicleWorld.Entry entry) {
      HumveeRig rig = entry.rig();
      Map<UUID, Integer> seats = e.seatMap();
      VehicleWorld.ParkedTelemetry telemetry = new VehicleWorld.ParkedTelemetry(
         seats,
         rig.engine().running(),
         rig.engine().reverse() ? -1 : Math.max(1, rig.output().gear()),
         rig.engine().reverse(),
         rig.input().parking(),
         openPanels(rig),
         rig.engine().lowRange(),
         e.damageState().brokenMask(),
         e.damageState().puncturedMask()
      );
      boolean parked = telemetry.parking() && telemetry.seats().isEmpty();
      ParkedPoseGate gate = this.publication.computeIfAbsent(e, k -> new ParkedPoseGate());
      long previous = gate.sentTick();
      long now = this.level.getGameTime();
      long revision = entry.binding().revision();
      if (revision <= 0L || !gate.quiet(now, revision, telemetry, parked)) {
         WorldSnapshot snapshot = this.world.snapshot();
         LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>();

         for (BodyHandle h : entry.binding().bodies()) {
            poses.put(h.id(), snapshot.bodies().get(h.id()));
         }

         boolean resume = previous == Long.MIN_VALUE || now - previous > 1L;
         if (gate.shouldSend(now, poses, telemetry, parked)) {
            gate.quiet(-1L);
            this.sendState(e, entry, poses, snapshot.step(), resume);
         } else {
            gate.quiet(revision);
         }
      }
   }

   private void sendState(HumveeEntity e, VehicleWorld.Entry entry, Map<String, BodyState> poses, long step, boolean resume) {
      if (this.level instanceof ServerLevel server) {
         boolean var29 = VehiclePoseHistory.detailed(this.tickPoses, poses, entry.rig().car().chassis().id());
         VehicleWorld.History history = !resume && !var29 ? VehicleWorld.History.SPARSE : VehicleWorld.History.FULL;
         List<ServerPlayer> players = server.getChunkSource().chunkMap.getPlayers(e.chunkPosition(), false);
         if (!this.remoteViewers.isEmpty()) {
            players = this.withRemoteViewers(players);
         }

         if (players.isEmpty()) {
            if (MEASURE) {
               NetStats.add(
                  "tier.full", wireBytes(VehicleNetwork.CHANNEL.toVanillaPacket(this.state(e, entry, poses, step, history), NetworkDirection.PLAY_TO_CLIENT))
               );
               NetStats.add(
                  "tier.pose", wireBytes(VehicleNetwork.CHANNEL.toVanillaPacket(this.state(e, entry, poses, step, false), NetworkDirection.PLAY_TO_CLIENT))
               );
            }
         } else {
            long tick = this.level.getGameTime();
            int range = e.getType().clientTrackingRange() * 16;

            for (Entity rider : e.getIndirectPassengers()) {
               range = Math.max(range, rider.getType().clientTrackingRange() * 16);
            }

            double tracked = server.getServer().getScaledTrackingDistance(range) + 16;
            Packet<?> full = null;
            Packet<?> sparse = null;
            Packet<?> pose = null;
            int fullBytes = -1;
            int sparseBytes = -1;
            int poseBytes = -1;

            for (ServerPlayer player : players) {
               boolean rider = player.getVehicle() == e;
               double d2 = viewerDistanceSqr(player, e);
               if ((rider || !(d2 > tracked * tracked)) && (rider || var29 || !(d2 > 12544.0) || (tick + e.getId() & 1L) == 0L)) {
                  Packet<?> packet;
                  if (!rider && !(d2 <= 2304.0)) {
                     if (var29 && d2 <= 12544.0) {
                        if (sparse == null) {
                           sparse = history == VehicleWorld.History.SPARSE && full != null
                              ? full
                              : VehicleNetwork.CHANNEL
                                 .toVanillaPacket(this.state(e, entry, poses, step, VehicleWorld.History.SPARSE), NetworkDirection.PLAY_TO_CLIENT);
                        }

                        packet = sparse;
                     } else {
                        if (pose == null) {
                           pose = VehicleNetwork.CHANNEL.toVanillaPacket(this.state(e, entry, poses, step, false), NetworkDirection.PLAY_TO_CLIENT);
                        }

                        packet = pose;
                     }
                  } else {
                     if (full == null) {
                        full = VehicleNetwork.CHANNEL.toVanillaPacket(this.state(e, entry, poses, step, history), NetworkDirection.PLAY_TO_CLIENT);
                     }

                     packet = full;
                  }

                  player.connection.send(packet);
                  int bytes;
                  if (packet == full) {
                     if (fullBytes < 0) {
                        fullBytes = wireBytes(full);
                     }

                     bytes = fullBytes;
                  } else if (packet == sparse) {
                     if (sparseBytes < 0) {
                        sparseBytes = wireBytes(sparse);
                     }

                     bytes = sparseBytes;
                  } else {
                     if (poseBytes < 0) {
                        poseBytes = wireBytes(packet);
                     }

                     bytes = poseBytes;
                  }

                  NetStats.add("wire.vehicle.state", bytes);
               }
            }
         }
      }
   }

   private void collectRemoteViewers() {
      this.remoteViewers.clear();
      if (this.level instanceof ServerLevel server) {
         for (ServerPlayer player : server.players()) {
            Entity camera = player.getCamera();
            if (camera != null && camera != player && !camera.isRemoved() && camera.level() == this.level) {
               this.remoteViewers.add(player);
            }
         }
      }
   }

   private List<ServerPlayer> withRemoteViewers(List<ServerPlayer> players) {
      this.recipients.clear();
      this.recipients.addAll(players);

      for (ServerPlayer viewer : this.remoteViewers) {
         if (!players.contains(viewer)) {
            this.recipients.add(viewer);
         }
      }

      return this.recipients;
   }

   private static int wireBytes(Packet<?> packet) {
      return packet instanceof ClientboundCustomPayloadPacket custom ? custom.getData().readableBytes() : 0;
   }

   public void tick() {
      if (!this.closed) {
         this.purgeRemoved();
         if (!this.entries.isEmpty() || !this.auxiliaries.isEmpty()) {
            if (this.level.isClientSide) {
               this.clientTick();
            } else {
               try {
                  long began = System.nanoTime();
                  this.applyMode();
                  this.applyTracks();
                  TowRopes.beforeSteps(this, this.level);
                  this.followDrivers();
                  this.holdUnsupported();
                  this.holdClientDriven();
                  this.unstickLight();
                  if (this.closed) {
                     return;
                  }

                  this.markExhibits();
                  long prepared = System.nanoTime();
                  long profiled = TickProfile.start();
                  long physicsStart = System.nanoTime();
                  PhysicsTickClock.Frame frame;
                  if (LEGACY_POSE_BENCHMARK) {
                     frame = this.clock.tick(i -> this.beforeAllSteps());
                     this.tickPoses = List.of();
                  } else {
                     ArrayList<BodyHandle> captureHandles = new ArrayList<>();

                     for (Map.Entry<HumveeEntity, VehicleWorld.Entry> item : this.entries.entrySet()) {
                        if (!"no player near".equals(this.held.get(item.getKey()))) {
                           captureHandles.addAll(item.getValue().rig().bodies());
                        }
                     }

                     for (VehicleWorld.Auxiliary entry : this.auxiliaries.values()) {
                        if (!this.asleep(entry)) {
                           captureHandles.addAll(entry.bodies());
                        }
                     }

                     this.world.readStates();
                     ArrayList<WorldSnapshot> history = new ArrayList<>(this.clock.stepsPerTick());
                     history.add(this.world.capturePoses(captureHandles));
                     frame = this.clock.tick(i -> this.beforeAllSteps(), i -> {
                        if (i < this.clock.stepsPerTick() - 1) {
                           history.add(this.world.capturePoses(captureHandles));
                        }
                     });
                     this.tickPoses = List.copyOf(history);
                  }

                  TickProfile.add(2, profiled);
                  profiled = TickProfile.start();
                  this.guardChain(System.nanoTime() - physicsStart);
                  long stepped = System.nanoTime();
                  if (this.closed) {
                     return;
                  }

                  this.publishing = true;

                  try {
                     for (VehicleWorld.Entry entryx : this.entries.values()) {
                        entryx.binding().synchronize(frame);
                     }

                     for (VehicleWorld.Auxiliary entryx : this.auxiliaries.values()) {
                        entryx.binding().synchronize(frame);
                     }

                     this.scene.publish(frame);
                     StandingNetwork.broadcast(this.scene);
                     TickProfile.add(3, profiled);
                     profiled = TickProfile.start();
                     this.collectRemoteViewers();

                     for (HumveeEntity e : this.entries.keySet()) {
                        if (!this.leavingEntries.contains(e)
                           && (!"no player near".equals(this.held.get(e)) || (this.level.getGameTime() + e.getId() & 3L) == 0L)) {
                           for (Entity p : e.getPassengers()) {
                              e.positionRider(p);
                           }

                           VehicleWorld.Entry entryx = this.entries.get(e);
                           this.lastRotation.put(e, frame.current().bodies().get(entryx.rig().car().chassis().id()).rotation());
                           this.publish(e, entryx);
                        }
                     }

                     if (!this.auxiliaries.isEmpty()) {
                        ArrayList<WorldSnapshot> history = new ArrayList<>(this.tickPoses);
                        history.add(frame.current());

                        for (VehicleWorld.Auxiliary entryx : this.auxiliaries.values()) {
                           if (!this.leavingAuxiliaries.contains(entryx.entity())) {
                              if (!this.asleep(entryx)) {
                                 this.publish(entryx, history);
                              } else if ((this.level.getGameTime() + entryx.entity().getId() & 3L) == 0L) {
                                 this.publish(entryx, List.of());
                              }
                           }
                        }
                     }
                  } finally {
                     this.publishing = false;
                  }

                  this.detachLeaving();
                  if (this.closed) {
                     return;
                  }

                  TickProfile.add(4, profiled);
                  TickProfile.tick();

                  try {
                     this.watch(began, prepared, stepped);
                  } catch (RuntimeException var20) {
                     LOG.debug("IVF tick report failed", var20);
                  }

                  if (this.consecutiveFaults > 0 && this.level.getGameTime() - this.faultTick > 200L) {
                     this.consecutiveFaults = 0;
                  }
               } catch (RuntimeException var22) {
                  this.recover(var22);
               }
            }
         }
      }
   }

   private void publish(VehicleWorld.Auxiliary entry, List<WorldSnapshot> history) {
      try {
         entry.afterTick(history);
      } catch (IllegalArgumentException var4) {
         if (this.world.faulted() || !entry.cameApart()) {
            throw var4;
         }

         LOG.error("IVF vehicle {} came apart ({}); it alone is built again round its hull", this.bodyLabel(entry.binding().root().id()), var4.getMessage());
         this.leavingAuxiliaries.add(entry.entity());
      }
   }

   private String bodyLabel(String body) {
      for (HumveeEntity vehicle : this.entries.keySet()) {
         String id = vehicle.getUUID().toString();
         if (body.contains(id)) {
            return vehicle.variant().id() + body.substring(body.indexOf(id) + id.length());
         }
      }

      for (Entity vehiclex : this.auxiliaries.keySet()) {
         String id = vehiclex.getUUID().toString();
         if (body.contains(id)) {
            return EntityType.getKey(vehiclex.getType()).getPath() + body.substring(body.indexOf(id) + id.length());
         }
      }

      return body;
   }

   private static String number(double value) {
      return String.format(Locale.ROOT, "%.0f", value);
   }

   private void watch(long began, long prepared, long stepped) {
      long ended = System.nanoTime();
      long wall = System.currentTimeMillis();
      PhysicsWorld.Diagnostics diagnostics = this.world.takeDiagnostics();

      for (PhysicsWorld.Runaway runaway : diagnostics.runaways()) {
         String vehicle = runaway.body();
         int cut = vehicle.indexOf(47);
         cut = cut < 0 ? -1 : vehicle.indexOf(47, cut + 1);
         if (cut > 0) {
            vehicle = vehicle.substring(0, cut);
         }

         Long before = this.runawayReported.get(vehicle);
         if (before == null || wall - before >= 30000L) {
            this.runawayReported.put(vehicle, wall);
            LOG.warn(
               "IVF body {} ran away ({} m/s, {} rad/s) and was slowed to {} m/s, {} rad/s",
               new Object[]{runaway.body(), number(runaway.speed()), number(runaway.omega()), number(runaway.slowedSpeed()), number(runaway.slowedOmega())}
            );
         }
      }

      if (this.runawayReported.size() > 64) {
         this.runawayReported.values().removeIf(at -> wall - at > 60000L);
      }

      double total = (ended - began) / 1000000.0;
      ServerLoad.world(
         prepared - began,
         stepped - prepared,
         ended - stepped,
         diagnostics.steps(),
         diagnostics.worstMicrosteps(),
         diagnostics.solves(),
         () -> diagnostics.limitedBy() == null
            ? null
            : this.bodyLabel(diagnostics.limitedBy()) + " " + number(diagnostics.limitedSpeed()) + " m/s " + number(diagnostics.limitedOmega()) + " rad/s"
      );
      if (total < 20.0) {
         this.slowStreak = 0;
      } else if (++this.slowStreak >= 5 && wall - this.slowReportedAt >= 60000L) {
         this.slowReportedAt = wall;
         LOG.warn(
            "IVF is slow: {} ms for this tick of {} vehicles, {} of them awake ({} terrain and holds, {} solver, {} the rest); the heaviest of {} steps needed {} microsteps, set by {} ({} m/s, {} rad/s); {} bodies were slowed as runaways so far",
            new Object[]{
               number(total),
               this.entries.size() + this.auxiliaries.size(),
               this.awake(),
               number((prepared - began) / 1000000.0),
               number((stepped - prepared) / 1000000.0),
               number((ended - stepped) / 1000000.0),
               diagnostics.steps(),
               diagnostics.worstMicrosteps(),
               Objects.toString(diagnostics.limitedBy(), "no body"),
               number(diagnostics.limitedSpeed()),
               number(diagnostics.limitedOmega()),
               diagnostics.runawaysTotal()
            }
         );
      }
   }

   private int awake() {
      int n = 0;

      for (VehicleWorld.Entry entry : this.entries.values()) {
         BodyHandle hull = entry.rig().car().chassis();
         if (!this.world.sleeping(hull) && !this.world.frozen(hull)) {
            n++;
         }
      }

      for (VehicleWorld.Auxiliary entryx : this.auxiliaries.values()) {
         BodyHandle hull = entryx.binding().root();
         if (!this.world.sleeping(hull) && !this.world.frozen(hull)) {
            n++;
         }
      }

      return n;
   }

   public int awakeForTests() {
      return this.awake();
   }

   public boolean heldForTests(Entity e) {
      if (e instanceof HumveeEntity w) {
         return this.held.containsKey(w);
      } else {
         VehicleWorld.Auxiliary entry = this.auxiliaries.get(e);
         return entry != null && (this.heldAuxiliaries.contains(entry) || this.heldAirborne.contains(entry.binding().root()));
      }
   }

   private String describeVehicles() {
      StringBuilder text = new StringBuilder();

      for (Map.Entry<HumveeEntity, VehicleWorld.Entry> item : this.entries.entrySet()) {
         HumveeEntity e = item.getKey();
         LivingEntity driver = e.getControllingPassenger();
         text.append("\n  ").append(e.getUUID()).append(String.format(Locale.ROOT, " at %.1f %.1f %.1f", e.getX(), e.getY(), e.getZ()));
         if (driver != null) {
            text.append(", driven by ").append(driver.getName().getString());
         }

         String reason = this.held.get(e);
         if (reason != null) {
            text.append(", held (").append(reason).append(')');
         }
      }

      return text.toString();
   }

   VehicleMode vehicleMode() {
      if (!this.level.isClientSide && this.level instanceof ServerLevel server) {
         if (this.settings == null) {
            this.settings = IvfSettings.get(server.getServer());
         }

         return this.settings.mode();
      } else {
         return VehicleMode.DEFAULT;
      }
   }

   private void applyMode() {
      VehicleMode mode = this.vehicleMode();
      if (mode != this.appliedMode) {
         this.appliedMode = mode;

         for (VehicleWorld.Entry entry : this.entries.values()) {
            entry.rig().setClimbMode(mode.climbAssist());
         }
      }
   }

   private void applyTracks() {
      if (!this.level.isClientSide && this.level instanceof ServerLevel server && !this.auxiliaries.isEmpty()) {
         if (this.settings == null) {
            this.settings = IvfSettings.get(server.getServer());
         }

         boolean wanted = this.settings.tracks().chain();
         List<TrackedAssembly> stale = null;

         for (VehicleWorld.Auxiliary entry : this.auxiliaries.values()) {
            if (entry instanceof TrackedAssembly tracked && tracked.chain() != wanted) {
               if (stale == null) {
                  stale = new ArrayList<>();
               }

               stale.add(tracked);
            }
         }

         if (stale != null) {
            for (TrackedAssembly tracked : stale) {
               tracked.entity().retrack(wanted);
            }

            this.physicsFilled = 0;
            this.guardIgnoreUntil = this.level.getGameTime() + 60L;
            this.chainLimit = Double.POSITIVE_INFINITY;
            this.floorTicks = 0;
         }
      }
   }

   private void guardChain(long nanos) {
      double ms = nanos / 1000000.0;
      this.physicsAverage = this.physicsFilled == 0 ? ms : this.physicsAverage + (ms - this.physicsAverage) * 0.25;
      if (this.physicsFilled < 10) {
         this.physicsFilled++;
      }

      if (this.level instanceof ServerLevel server && !this.auxiliaries.isEmpty()) {
         if (this.settings == null) {
            this.settings = IvfSettings.get(server.getServer());
         }

         List<TrackedAssembly> chains = null;

         for (VehicleWorld.Auxiliary entry : this.auxiliaries.values()) {
            if (entry instanceof TrackedAssembly tracked && tracked.chain()) {
               if (chains == null) {
                  chains = new ArrayList<>();
               }

               chains.add(tracked);
            }
         }

         if (chains != null && this.settings.guard()) {
            if (this.physicsFilled >= 10 && this.level.getGameTime() >= this.guardIgnoreUntil) {
               double fastest = 0.0;

               for (TrackedAssembly tracked : chains) {
                  fastest = Math.max(fastest, Math.abs(tracked.rig().speed()));
               }

               if (this.physicsAverage > 40.0) {
                  double lowered = Math.max(3.0, Math.min(this.chainLimit, fastest) - 0.25);
                  if (this.chainLimit == Double.POSITIVE_INFINITY && this.level.getGameTime() - this.governorNotice > 600L) {
                     this.governorNotice = this.level.getGameTime();
                     server.getServer()
                        .getPlayerList()
                        .broadcastSystemMessage(
                           Component.translatable(
                              "message.ivf.chain_governed",
                              new Object[]{
                                 String.format(Locale.ROOT, "%.0f", this.physicsAverage),
                                 String.format(Locale.ROOT, "%.0f", 40.0),
                                 String.format(Locale.ROOT, "%.0f", lowered * 3.6)
                              }
                           ),
                           false
                        );
                  }

                  this.chainLimit = lowered;
                  this.floorTicks = this.chainLimit <= 3.000000001 ? this.floorTicks + 1 : 0;
                  if (this.floorTicks >= 30) {
                     this.physicsFilled = 0;
                     this.floorTicks = 0;
                     this.chainLimit = Double.POSITIVE_INFINITY;

                     for (TrackedAssembly tracked : chains) {
                        tracked.rig().speedLimit(Double.POSITIVE_INFINITY);
                     }

                     LOG.warn(
                        "IVF chain tracks took {} ms of physics per tick even at {} m/s (limit {}); back to the simple tracks",
                        new Object[]{this.physicsAverage, 3.0, 40.0}
                     );
                     VehicleSettingsService.applyTracks(
                        server.getServer(),
                        TrackMode.SIMPLE,
                        String.format(Locale.ROOT, "auto, %.0f ms/tick even at low speed; /ivf tracks chain", this.physicsAverage)
                     );
                     return;
                  }
               } else if (this.physicsAverage < 36.0 && this.chainLimit < Double.POSITIVE_INFINITY) {
                  this.chainLimit += 0.1;
                  this.floorTicks = 0;
                  if (this.chainLimit > 20.0) {
                     this.chainLimit = Double.POSITIVE_INFINITY;
                  }
               }

               for (TrackedAssembly tracked : chains) {
                  tracked.rig().speedLimit(this.chainLimit);
               }
            }
         } else {
            if (this.chainLimit < Double.POSITIVE_INFINITY) {
               this.chainLimit = Double.POSITIVE_INFINITY;
               this.floorTicks = 0;

               for (VehicleWorld.Auxiliary entryx : this.auxiliaries.values()) {
                  if (entryx instanceof TrackedAssembly tracked) {
                     tracked.rig().speedLimit(Double.POSITIVE_INFINITY);
                  }
               }
            } else if (chains != null) {
               for (TrackedAssembly tracked : chains) {
                  tracked.rig().speedLimit(Double.POSITIVE_INFINITY);
               }
            }
         }
      }
   }

   private BodyState replicaCentre(BodyHandle body, BodyState state) {
      Vec3 centre = state.position().add(state.rotation().rotate(this.world.definition(body).mass().center()));
      return centre.subtract(state.centerOfMass()).lengthSquared() < 1.0E-14
         ? state
         : new BodyState(state.position(), state.rotation(), centre, state.linearVelocity(), state.angularVelocity(), state.active());
   }

   private BodyState replicaSpeed(BodyHandle body, BodyState state) {
      if (state.linearVelocity().length() < 1000.0 && state.angularVelocity().length() < 1000.0) {
         return state;
      } else {
         if (!this.replicaSpeedReported) {
            this.replicaSpeedReported = true;
            LOG.warn(
               "IVF drew {} at {} m/s, {} rad/s; its replica velocities are dropped",
               new Object[]{body.id(), number(state.linearVelocity().length()), number(state.angularVelocity().length())}
            );
         }

         return new BodyState(state.position(), state.rotation(), state.centerOfMass(), Vec3.ZERO, Vec3.ZERO, state.active());
      }
   }

   private void clientTick() {
      VehicleWorld.Drivable own = this.predictionCandidate();
      if (this.prediction != null && !this.prediction.vehicle.equals(own)) {
         this.stopPrediction();
      }

      if (own != null && this.prediction == null) {
         this.startPrediction(own);
      }

      Set<BodyHandle> predicted = this.prediction == null ? Set.of() : Set.copyOf(this.prediction.vehicle.stepped());
      this.world.takeHeldImpulses();
      LinkedHashMap<BodyHandle, BodyState> poses = new LinkedHashMap<>();
      this.entries
         .forEach(
            (e, entryx) -> {
               WorldSnapshot snapshot = e.poseBuffer.ready(entryx.rig().bodies())
                  ? e.poseBuffer.sample(this.clientPoseTick, entryx.rig().car().chassis().id()).snapshot()
                  : this.world.snapshot();

               for (BodyHandle h : entryx.rig().bodies()) {
                  if (!predicted.contains(h)) {
                     poses.put(h, snapshot.bodies().get(h.id()));
                  }
               }
            }
         );

      for (VehicleWorld.Auxiliary entry : this.auxiliaries.values()) {
         poses.putAll(entry.replicaPoses(this.clientPoseTick));
      }

      if (!predicted.isEmpty()) {
         poses.keySet().removeAll(predicted);
      }

      poses.replaceAll(this::replicaCentre);
      poses.replaceAll(this::replicaSpeed);
      WorldSnapshot previous;
      if (this.prediction == null) {
         previous = this.world.snapshot();
         this.world.seatAttached(poses);
         this.world.synchronizeReplica(poses, previous.step() + this.clock.stepsPerTick());
      } else if ((previous = this.predict(poses)) == null) {
         return;
      }

      PhysicsTickClock.Frame frame = new PhysicsTickClock.Frame(previous, this.world.snapshot());

      for (VehicleWorld.Entry entry : this.entries.values()) {
         entry.binding().synchronize(frame);
      }

      for (VehicleWorld.Auxiliary entry : this.auxiliaries.values()) {
         entry.binding().synchronize(frame);
      }

      this.scene.publish(frame);

      for (HumveeEntity e : this.entries.keySet()) {
         for (Entity p : e.getPassengers()) {
            e.positionRider(p);
         }
      }

      for (VehicleWorld.Auxiliary entry : this.auxiliaries.values()) {
         entry.afterClientTick();
      }
   }

   private void purgeRemoved() {
      for (Entity e : List.copyOf(this.auxiliaries.keySet())) {
         if (e.isRemoved()) {
            this.detachAuxiliary(e);
         }
      }

      if (!this.entries.isEmpty()) {
         List<HumveeEntity> gone = null;

         for (HumveeEntity ex : this.entries.keySet()) {
            if (ex.isRemoved()) {
               if (gone == null) {
                  gone = new ArrayList<>();
               }

               gone.add(ex);
            }
         }

         if (gone != null) {
            for (HumveeEntity exx : gone) {
               this.detachEntry(exx);
            }
         }
      }
   }

   private boolean entitiesTracked(Entity entity, BodyHandle root) {
      return !HOLD_SHORT_OF_UNTICKED
         ? true
         : this.terrain.entitiesTracked(new Vec3(entity.getX(), entity.getY(), entity.getZ()), this.world.heldVelocity(root));
   }

   private void unstickLight() {
      if (this.entries.isEmpty()) {
         this.embeddedTicks.clear();
         this.putOut.clear();
      } else {
         this.embeddedTicks.keySet().retainAll(this.entries.keySet());
         this.putOut.keySet().retainAll(this.entries.keySet());

         for (Map.Entry<HumveeEntity, VehicleWorld.Entry> en : this.entries.entrySet()) {
            HumveeEntity e = en.getKey();
            HumveeRig rig = en.getValue().rig();
            if (rig.variant().light() && !this.held.containsKey(e) && !this.clientDriven.containsKey(e)) {
               if (!this.solidAt(this.centre(rig.car().chassis()))) {
                  this.embeddedTicks.remove(e);
               } else if (this.embeddedTicks.merge(e, 1, Integer::sum) >= 4) {
                  this.embeddedTicks.remove(e);
                  Vec3 at = this.centre(rig.car().chassis());
                  VehicleWorld.PutOut before = this.putOut.get(e);
                  int times = before != null && before.place().subtract(at).length() < 1.0 ? before.times() : 0;
                  if (times < 3) {
                     Vec3 offset = this.freeOffset(rig, times);
                     if (offset != null) {
                        this.putOut.put(e, new VehicleWorld.PutOut(times == 0 ? at : before.place(), times + 1));

                        for (BodyHandle h : rig.physicalBodies()) {
                           BodyState st = this.world.state(h);
                           Vec3 com = st.worldPoint(this.world.definition(h).mass().center()).add(offset);

                           try {
                              this.world.restoreLoosePose(h, new BodyState(st.position().add(offset), st.rotation(), com, Vec3.ZERO, Vec3.ZERO, true));
                           } catch (IllegalArgumentException var14) {
                           }
                        }

                        LOG.info("IVF: {} was inside a block, moved out by {}", e.getStringUUID(), offset);
                     }
                  }
               }
            }
         }
      }
   }

   private Vec3 centre(BodyHandle h) {
      return this.world.state(h).worldPoint(this.world.definition(h).mass().center());
   }

   boolean solidAt(Vec3 p) {
      BlockPos pos = BlockPos.containing(p.x(), p.y(), p.z());
      LevelChunk chunk = this.level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
      if (chunk != null && !this.level.isOutsideBuildHeight(pos)) {
         VoxelShape shape = chunk.getBlockState(pos).getCollisionShape(this.level, pos);
         if (shape.isEmpty()) {
            return false;
         } else {
            for (AABB box : shape.toAabbs()) {
               if (box.move(pos).contains(p.x(), p.y(), p.z())) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private Vec3 freeOffset(HumveeRig rig, int times) {
      double[][] dirs = new double[][]{
         {1.0, 0.0}, {-1.0, 0.0}, {0.0, 1.0}, {0.0, -1.0}, {0.7071, 0.7071}, {0.7071, -0.7071}, {-0.7071, 0.7071}, {-0.7071, -0.7071}
      };
      List<BodyHandle> bodies = rig.physicalBodies();

      for (double up = times == 0 ? 0.0 : 0.25 + 0.25 * times; up <= 2.001; up += 0.25) {
         for (double r : new double[]{0.0, 0.5, 1.0, 1.5}) {
            for (int d = 0; d < (r == 0.0 ? 1 : dirs.length); d++) {
               Vec3 off = new Vec3(r == 0.0 ? 0.0 : dirs[d][0] * r, up, r == 0.0 ? 0.0 : dirs[d][1] * r);
               if (!(off.length() < 1.0E-9)) {
                  boolean free = true;

                  for (BodyHandle h : bodies) {
                     if (this.solidAt(this.centre(h).add(off))) {
                        free = false;
                        break;
                     }
                  }

                  if (free) {
                     return off;
                  }
               }
            }
         }
      }

      return null;
   }

   private void holdUnsupported() {
      ArrayList<HumveeEntity> supported = new ArrayList<>(this.entries.size());
      IdentityHashMap<HumveeEntity, String> reasons = new IdentityHashMap<>();
      long profiled = TickProfile.start();
      HashMap<Object, CollisionBox> envelopes = new HashMap<>();
      this.findMovers();

      for (Map.Entry<HumveeEntity, VehicleWorld.Entry> item : this.entries.entrySet()) {
         if (item.getKey().displayFrozen()) {
            reasons.put(item.getKey(), "hangar display");
         } else if (!this.clientDriven.containsKey(item.getKey())) {
            if (this.dormant(item.getKey())) {
               reasons.put(item.getKey(), "no player near");
            } else {
               List<BodyHandle> bodies = this.attachedBodies(item.getValue().rig());
               CollisionBox envelope = this.terrain.sweepEnvelope(bodies, 150.0);
               if (!this.terrain.available(envelope)) {
                  reasons.put(item.getKey(), "terrain chunks are not loaded");
               } else if (!this.entitiesTracked(item.getKey(), item.getValue().rig().car().chassis())) {
                  reasons.put(item.getKey(), "its chunks ahead do not track entities");
               } else {
                  supported.add(item.getKey());
                  envelopes.put(item.getKey(), envelope);
               }
            }
         }
      }

      if (!this.terrain.shares() && supported.size() > 1) {
         IdentityHashMap<HumveeEntity, Double> nearest = new IdentityHashMap<>(supported.size() * 2);

         for (HumveeEntity e : supported) {
            nearest.put(e, this.playerDistanceSquared(e));
         }

         supported.sort(Comparator.comparingDouble(nearest::get));
      }

      TickProfile.add(0, profiled);
      profiled = TickProfile.start();
      ArrayList<BodyHandle> loose = new ArrayList<>();
      ArrayList<Object> auxiliaryReady = new ArrayList<>();
      ArrayList<VehicleWorld.AirGroup> airGroups = new ArrayList<>();
      Set<VehicleWorld.AirGroup> airborneReady = Collections.newSetFromMap(new IdentityHashMap<>());
      IdentityHashMap<VehicleWorld.AirGroup, Boolean> airborneWish = new IdentityHashMap<>();
      IdentityHashMap<VehicleWorld.AirGroup, CollisionBox> airSwept = new IdentityHashMap<>();

      for (VehicleWorld.Auxiliary entry : this.auxiliaries.values()) {
         if (!(entry.entity() instanceof Bmp2Entity tracked) || !tracked.displayFrozen()) {
            if (this.clientDriven.containsKey(entry.entity())) {
               if (entry instanceof VehicleWorld.Airborne) {
                  this.terrain.loadAhead(this.world.state(entry.binding().root()).position(), this.world.heldVelocity(entry.binding().root()));
               }
            } else if (entry instanceof VehicleWorld.Airborne flying) {
               long phase = TickProfile.start();
               BodyState root = this.world.state(entry.binding().root());
               this.terrain.loadAhead(root.position(), this.world.heldVelocity(entry.binding().root()));
               TickProfile.add(5, phase);
               phase = TickProfile.start();
               boolean trackedx = this.entitiesTracked(entry.entity(), entry.binding().root());
               TickProfile.add(6, phase);
               List<List<BodyHandle>> groups = flying.flyingGroups();

               for (int g = 0; g < groups.size(); g++) {
                  VehicleWorld.AirGroup group = new VehicleWorld.AirGroup(entry, groups.get(g), g == 0);
                  airGroups.add(group);
                  if (trackedx) {
                     long airPhase = TickProfile.start();
                     ForgeTerrainBridge.AirTerrain air = this.terrain.airTerrain(group.bodies(), 150.0);
                     TickProfile.add(7, airPhase);
                     if (air.available()) {
                        airborneWish.put(group, air.clearAir());
                        if (air.swept() != null) {
                           airSwept.put(group, air.swept());
                        }

                        if (air.box() == null) {
                           airborneReady.add(group);
                        } else if (this.terrain.available(air.box())) {
                           auxiliaryReady.add(group);
                           envelopes.put(group, air.box());
                        }
                     }
                  }
               }
            } else if (!this.dormant(entry.entity())) {
               CollisionBox envelope = this.terrain.sweepEnvelope(entry.bodies(), 150.0);
               if (this.terrain.available(envelope) && this.entitiesTracked(entry.entity(), entry.binding().root())) {
                  auxiliaryReady.add(entry);
                  envelopes.put(entry, envelope);
               }
            }
         }
      }

      boolean[] served;
      try {
         ArrayList<CollisionBox> groups = new ArrayList<>(supported.size());
         ArrayList<CollisionBox> lookaheads = new ArrayList<>(supported.size());

         for (HumveeEntity e : supported) {
            HumveeRig rig = this.entries.get(e).rig();
            groups.add(envelopes.get(e));
            lookaheads.add(rig.car().ledgeLookahead().map(a -> new CollisionBox(a.minimum(), a.maximum())).orElse(null));
         }

         for (Object entryx : auxiliaryReady) {
            groups.add(envelopes.get(entryx));
            lookaheads.add(
               entryx instanceof TrackedAssembly t ? t.rig().ledgeLookahead().map(a -> new CollisionBox(a.minimum(), a.maximum())).orElse(null) : null
            );
         }

         for (VehicleWorld.Entry entryx : this.entries.values()) {
            for (BodyHandle body : entryx.rig().debrisBodies()) {
               List<BodyHandle> group = List.of(body);
               CollisionBox envelope = this.terrain.sweepEnvelope(group, 150.0);
               if (this.terrain.available(envelope)) {
                  loose.add(body);
                  groups.add(envelope);
                  lookaheads.add(null);
               } else if (this.heldDebris.add(body)) {
                  this.world.freeze(group);
               }
            }
         }

         long preparePhase = TickProfile.start();
         if (this.terrain.shares()) {
            served = this.terrain.prepareShared(this.terrainRequests(supported, auxiliaryReady, loose, groups, lookaheads));
         } else {
            served = new boolean[groups.size()];
            Arrays.fill(served, 0, this.terrain.prepareBounds(groups, lookaheads), true);
         }

         this.reportOverBudget(served);
         TickProfile.add(8, preparePhase);
      } catch (BlockColliderCache.UnavailableRegionException var26) {
         served = new boolean[supported.size() + auxiliaryReady.size() + loose.size()];
         LOG.warn("IVF terrain chunk unavailable during preparation: {}", var26.getMessage());
      }

      TickProfile.add(1, profiled);
      long clearPhase = TickProfile.start();
      this.markClearAir(airborneWish, airSwept, envelopes);
      TickProfile.add(9, clearPhase);

      for (VehicleWorld.Auxiliary entryx : this.auxiliaries.values()) {
         if (!(entryx instanceof VehicleWorld.Airborne) && !this.clientDriven.containsKey(entryx.entity())) {
            int index = auxiliaryReady.indexOf(entryx);
            boolean ready = index >= 0 && served[supported.size() + index];
            if (!ready) {
               if (this.heldAuxiliaries.add(entryx)) {
                  this.world.freeze(entryx.bodies());
               }
            } else if (this.heldAuxiliaries.remove(entryx)) {
               this.release(entryx.entity(), entryx.bodies());
            }
         }
      }

      for (VehicleWorld.AirGroup group : airGroups) {
         int index = auxiliaryReady.indexOf(group);
         boolean ready = airborneReady.contains(group) || index >= 0 && served[supported.size() + index];
         ArrayList<BodyHandle> changed = new ArrayList<>();

         for (BodyHandle bodyx : group.bodies()) {
            if (ready ? this.heldAirborne.remove(bodyx) : this.heldAirborne.add(bodyx)) {
               changed.add(bodyx);
            }
         }

         if (!changed.isEmpty()) {
            if (ready) {
               this.world.thaw(changed);
            } else {
               this.world.freeze(changed);
               if (group.main()) {
                  this.reportHold(group.entry());
               }
            }
         }
      }

      for (int i = 0; i < supported.size(); i++) {
         if (!served[i]) {
            reasons.putIfAbsent(supported.get(i), "over the terrain budget");
         }
      }

      for (Map.Entry<HumveeEntity, VehicleWorld.Entry> itemx : this.entries.entrySet()) {
         HumveeEntity e = itemx.getKey();
         String reason = reasons.get(e);
         if (this.clientDriven.containsKey(e)) {
            this.held.remove(e);
         } else if (reason != null) {
            if (this.held.put(e, reason) == null) {
               if (reason.equals("over the terrain budget")) {
                  this.overBudget++;
               } else if (!reason.equals("hangar display") && !reason.equals("no player near")) {
                  LOG.warn("IVF vehicle {} held in place: {}", e.getUUID(), reason);
               }

               this.world.freeze(this.attachedBodies(itemx.getValue().rig()));
            }
         } else {
            String was = this.held.remove(e);
            if (was != null) {
               if (!was.equals("no player near") && !was.equals("over the terrain budget")) {
                  LOG.info("IVF vehicle {} released", e.getUUID());
               }

               this.release(e, this.attachedBodies(itemx.getValue().rig()));
            }
         }
      }

      for (int ix = 0; ix < loose.size(); ix++) {
         BodyHandle bodyxx = loose.get(ix);
         List<BodyHandle> group = List.of(bodyxx);
         if (served[supported.size() + auxiliaryReady.size() + ix]) {
            if (this.heldDebris.remove(bodyxx)) {
               this.world.thaw(group);
            }
         } else if (this.heldDebris.add(bodyxx)) {
            this.world.freeze(group);
         }
      }
   }

   private List<TerrainShare.Request<Object>> terrainRequests(
      List<HumveeEntity> supported, List<Object> auxiliaryReady, List<BodyHandle> loose, List<CollisionBox> groups, List<CollisionBox> lookaheads
   ) {
      ArrayList<TerrainShare.Request<Object>> requests = new ArrayList<>(groups.size());
      int n = 0;

      for (HumveeEntity e : supported) {
         requests.add(
            new TerrainShare.Request<>(
               e.getUUID(),
               groups.get(n),
               lookaheads.get(n),
               this.terrainRank(e, this.entries.get(e).rig().car().chassis()),
               () -> this.playerDistanceSquared(e)
            )
         );
         n++;
      }

      for (Object item : auxiliaryReady) {
         VehicleWorld.AirGroup group = item instanceof VehicleWorld.AirGroup g ? g : null;
         VehicleWorld.Auxiliary entry = group != null ? group.entry() : (VehicleWorld.Auxiliary)item;
         Entity e = entry.entity();
         boolean part = group != null && !group.main();
         BodyHandle body = part ? group.bodies().get(0) : entry.binding().root();
         int rank = part ? (this.world.heldVelocity(body).length() > 0.5 ? 1 : 2) : this.terrainRank(e, body);
         if (group != null && group.main() && rank == 1) {
            rank = 0;
         }

         requests.add(new TerrainShare.Request<>(part ? body : e.getUUID(), groups.get(n), lookaheads.get(n), rank, () -> this.playerDistanceSquared(e)));
         n++;
      }

      for (BodyHandle body : loose) {
         requests.add(new TerrainShare.Request<>(body, groups.get(n), null, this.world.heldVelocity(body).length() > 0.5 ? 1 : 2, () -> Double.MAX_VALUE));
         n++;
      }

      return requests;
   }

   private int terrainRank(Entity e, BodyHandle root) {
      if (!e.getPassengers().isEmpty()) {
         return 0;
      } else {
         return this.world.heldVelocity(root).length() > 0.5 ? 1 : 2;
      }
   }

   private void markClearAir(Map<VehicleWorld.AirGroup, Boolean> wish, Map<VehicleWorld.AirGroup, CollisionBox> swept, Map<Object, CollisionBox> envelopes) {
      if (!wish.isEmpty() || !this.airborneClear.isEmpty()) {
         HashSet<BodyHandle> wished = new HashSet<>();

         for (Map.Entry<VehicleWorld.AirGroup, Boolean> item : wish.entrySet()) {
            VehicleWorld.AirGroup group = item.getKey();
            boolean clear = item.getValue();
            wished.addAll(group.bodies());
            if (clear) {
               CollisionBox mine = this.terrain.sweepEnvelope(group.bodies(), 150.0);
               CollisionBox mineSwept = swept.get(group);

               for (Map.Entry<Object, CollisionBox> other : envelopes.entrySet()) {
                  if (other.getKey() != group
                     && (mineSwept == null || !(other.getKey() instanceof VehicleWorld.AirGroup og && swept.get(og) != null))
                     && overlaps(mine, other.getValue())) {
                     clear = false;
                     break;
                  }
               }

               if (clear) {
                  for (VehicleWorld.AirGroup otherGroup : wish.keySet()) {
                     if (otherGroup.entry() != group.entry()) {
                        CollisionBox otherSwept = swept.get(otherGroup);
                        boolean near = mineSwept != null && otherSwept != null
                           ? overlaps(mineSwept.expanded(2.0), otherSwept)
                           : overlaps(mine, this.terrain.sweepEnvelope(otherGroup.bodies(), 150.0));
                        if (near) {
                           clear = false;
                           break;
                        }
                     }
                  }
               }
            }

            for (BodyHandle body : group.bodies()) {
               if (!Boolean.valueOf(clear).equals(this.airborneClear.put(body, clear))) {
                  this.world.setClearAir(body, clear);
               }
            }
         }

         for (Map.Entry<BodyHandle, Boolean> item : this.airborneClear.entrySet()) {
            if (!wished.contains(item.getKey()) && item.getValue()) {
               item.setValue(false);
               this.world.setClearAir(item.getKey(), false);
            }
         }
      }
   }

   private static boolean overlaps(CollisionBox a, CollisionBox b) {
      return a.minimum().x() <= b.maximum().x()
         && a.maximum().x() >= b.minimum().x()
         && a.minimum().y() <= b.maximum().y()
         && a.maximum().y() >= b.minimum().y()
         && a.minimum().z() <= b.maximum().z()
         && a.maximum().z() >= b.minimum().z();
   }

   private double playerDistanceSquared(Entity e) {
      double best = Double.MAX_VALUE;

      for (Player player : this.level.players()) {
         best = Math.min(best, viewerDistanceSqr(player, e));
      }

      return best;
   }

   static double viewerDistanceSqr(Player player, Entity e) {
      double d2 = player.distanceToSqr(e);
      if (player instanceof ServerPlayer server) {
         Entity camera = server.getCamera();
         if (camera != null && camera != player && camera.level() == player.level()) {
            d2 = Math.min(d2, camera.distanceToSqr(e));
         }
      }

      return d2;
   }

   private void recover(Throwable fault) {
      long now = this.level.getGameTime();
      if (now - this.faultTick > 200L) {
         this.consecutiveFaults = 0;
      }

      this.faultTick = now;
      PhysicsWorld.Diagnostics diagnostics = this.world.takeDiagnostics();
      String vehicles = this.describeVehicles();
      if (++this.consecutiveFaults > 5) {
         LOG.error("IVF physics faulted {} times in 10 s; removing the affected vehicles:{}", new Object[]{this.consecutiveFaults, vehicles, fault});
         WORLDS.remove(this.level, this);
         List<HumveeEntity> affected = List.copyOf(this.entries.keySet());
         List<Entity> otherAffected = List.copyOf(this.auxiliaries.keySet());
         this.closeFaulted();

         for (HumveeEntity e : affected) {
            e.discard();
         }

         for (Entity e : otherAffected) {
            e.discard();
         }
      } else {
         LOG.error(
            "IVF physics world faulted; vehicles are rebuilt at their last pose without velocity. In this world:{}\nThe heaviest recent step needed {} microsteps, set by {} ({} m/s, {} rad/s); {} bodies were slowed as runaways so far",
            new Object[]{
               vehicles,
               diagnostics.worstMicrosteps(),
               Objects.toString(diagnostics.limitedBy(), "no body"),
               number(diagnostics.limitedSpeed()),
               number(diagnostics.limitedOmega()),
               diagnostics.runawaysTotal(),
               fault
            }
         );
         ArrayList<Map.Entry<HumveeEntity, Quat>> rotations = new ArrayList<>();

         for (HumveeEntity e : this.entries.keySet()) {
            Quat q = this.lastRotation.get(e);
            if (q != null) {
               rotations.add(Map.entry(e, q));
            }
         }

         WORLDS.remove(this.level, this);
         this.closeFaulted();

         for (Map.Entry<HumveeEntity, Quat> item : rotations) {
            item.getKey().rememberRotation(item.getValue());
         }
      }
   }

   private void closeFaulted() {
      this.closed = true;
      this.rememberStep();

      try {
         this.scene.close();
      } catch (RuntimeException var4) {
      }

      for (VehicleWorld.Auxiliary entry : this.auxiliaries.values()) {
         entry.release(true);
      }

      this.auxiliaries.clear();
      this.heldAuxiliaries.clear();
      this.heldAirborne.clear();
      this.airborneClear.clear();
      this.holdsReported.clear();
      this.entries.clear();
      this.publication.clear();
      this.held.clear();
      this.lastRotation.clear();
      this.leavingEntries.clear();
      this.leavingAuxiliaries.clear();
      this.clientDriven.clear();
      this.prediction = null;

      try {
         this.world.close();
      } catch (RuntimeException var3) {
         LOG.error("IVF could not release a faulted physics world", var3);
      }
   }

   public static boolean exhibitClear(Level level, Entity entity, AABB bounds) {
      return ForgeVanillaClearance.test(level, entity, bounds) && !ForgeCollisionScene.hasCollision(level, entity, bounds, VehicleWorld::isExhibit);
   }

   public static boolean isExhibit(Entity e) {
      return e instanceof HumveeEntity h && h.exhibit() || e instanceof Bmp2Entity b && b.exhibit();
   }

   static int exhibitKey(Entity e) {
      return e.getId() != 0 ? e.getId() : Integer.MIN_VALUE;
   }

   private void markExhibits() {
      for (Map.Entry<HumveeEntity, VehicleWorld.Entry> item : this.entries.entrySet()) {
         if (item.getKey().exhibit()) {
            this.world.setContactPeer(item.getValue().rig().bodies(), exhibitKey(item.getKey()));
         }
      }

      for (VehicleWorld.Auxiliary entry : this.auxiliaries.values()) {
         if (entry.entity() instanceof Bmp2Entity b && b.exhibit()) {
            this.world.setContactPeer(entry.bodies(), exhibitKey(b));
         }
      }
   }

   public boolean clear(AABB bounds) {
      CollisionBox box = ForgeGeometry.physics(bounds);
      ArrayList<BodyHandle> targets = new ArrayList<>();
      this.entries.values().forEach(e -> targets.addAll(e.rig().bodies()));
      this.auxiliaries.values().forEach(e -> targets.addAll(e.bodies()));
      return this.world.castBox(box.center(), box.halfExtents(), Vec3.ZERO, targets).stream().noneMatch(h -> h.penetrationDepth() > 1.0E-5);
   }

   public static void detach(HumveeEntity entity) {
      VehicleWorld manager = WORLDS.get(entity.level());
      if (manager != null) {
         manager.detachEntry(entity);
      }
   }

   private void detachEntry(HumveeEntity entity) {
      if (this.publishing) {
         if (this.entries.containsKey(entity) && this.leavingEntries.add(entity)) {
            reportLeaving(entity);
         }
      } else {
         VehicleWorld.Entry entry = this.entries.get(entity);
         if (entry != null) {
            if (!this.world.faulted()) {
               Set<String> open = entry.rig().doors().stream().map(d -> d.spec().mesh()).filter(entry.rig()::open).collect(Collectors.toSet());
               entity.rememberPhysics(
                  this.world.state(entry.rig().car().chassis()),
                  open,
                  entry.rig().doorHolds(),
                  DamagePersistence.saveDebris(this.world, entry.rig(), entity.physicsId())
               );
            }

            this.entries.remove(entity);
            this.heldDebris.removeAll(entry.rig().debrisBodies());
            this.scene.unbind(entry.binding());

            try {
               entry.rig().close();
            } catch (RuntimeException var4) {
               LOG.warn("IVF vehicle {} could not be released cleanly", entity.getUUID(), var4);
            }
         }

         this.publication.remove(entity);
         this.held.remove(entity);
         this.lastRotation.remove(entity);
         this.clientDriven.remove(entity);
         if (this.prediction != null && this.prediction.vehicle.entity() == entity) {
            this.prediction = null;
         }

         if (entry != null && this.entries.isEmpty() && this.auxiliaries.isEmpty()) {
            WORLDS.remove(this.level, this);
            this.close();
         }
      }
   }

   @SubscribeEvent
   public static void levelTick(LevelTickEvent e) {
      if (e.phase == PHYSICS_PHASE && !e.level.isClientSide) {
         VehicleWorld manager = WORLDS.get(e.level);
         if (manager != null) {
            manager.tick();
         }
      }
   }

   public static ServerLoad.Fleet fleet() {
      List<VehicleWorld> worlds;
      synchronized (WORLDS) {
         worlds = new ArrayList<>(WORLDS.values());
      }

      TreeMap<String, Integer> kinds = new TreeMap<>();
      int vehicles = 0;
      int bodies = 0;

      for (VehicleWorld manager : worlds) {
         if (!manager.closed && !manager.level.isClientSide) {
            for (Map.Entry<HumveeEntity, VehicleWorld.Entry> item : manager.entries.entrySet()) {
               kinds.merge(item.getKey().variant().id(), 1, Integer::sum);
               vehicles++;
               bodies += item.getValue().rig().bodies().size();
            }

            for (Map.Entry<Entity, VehicleWorld.Auxiliary> item : manager.auxiliaries.entrySet()) {
               kinds.merge(EntityType.getKey(item.getKey().getType()).getPath(), 1, Integer::sum);
               vehicles++;
               bodies += item.getValue().bodies().size();
            }
         }
      }

      return new ServerLoad.Fleet(vehicles, bodies, kinds);
   }

   @SubscribeEvent
   public static void unloaded(Unload e) {
      if (e.getLevel() instanceof Level level) {
         UNLOADED.add(level);
      }

      VehicleWorld manager = WORLDS.remove(e.getLevel());
      if (manager != null) {
         manager.close();
      }
   }

   @SubscribeEvent
   public static void tracking(StartTracking e) {
      if (e.getEntity() instanceof ServerPlayer player) {
         HitMarks.track(player, e.getTarget());
         VehicleGlass.track(player, e.getTarget());
         VehicleMarkings.track(player, e.getTarget());
         VehicleCages.track(player, e.getTarget());
      }

      if (e.getTarget() instanceof HumveeEntity vehicle && !vehicle.isRemoved() && e.getEntity() instanceof ServerPlayer player) {
         VehicleWorld manager = get(vehicle.level());
         VehicleWorld.Entry entry = manager.ensure(vehicle);
         VehicleNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), manager.packet(vehicle, entry));
         if (vehicle.variant().armed() || vehicle.variant().armored()) {
            WeaponNetwork.publishTo(player, vehicle);
         }
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         this.closed = true;
         this.rememberStep();
         if (this.world.faulted()) {
            this.closeFaulted();
         } else {
            this.scene.close();

            for (VehicleWorld.Auxiliary e : this.auxiliaries.values()) {
               e.release(false);
            }

            this.auxiliaries.clear();
            this.heldAuxiliaries.clear();
            this.heldAirborne.clear();
            this.airborneClear.clear();
            this.holdsReported.clear();

            for (VehicleWorld.Entry e : this.entries.values()) {
               e.rig().close();
            }

            this.entries.clear();
            this.publication.clear();
            this.held.clear();
            this.lastRotation.clear();
            this.terrain.close();
            this.world.close();
         }
      }
   }

   private record AirGroup(VehicleWorld.Auxiliary entry, List<BodyHandle> bodies, boolean main) {
   }

   public interface Airborne extends VehicleWorld.Auxiliary {
      default List<List<BodyHandle>> flyingGroups() {
         return List.of(this.bodies());
      }
   }

   public interface Auxiliary {
      Entity entity();

      List<BodyHandle> bodies();

      ForgeAssemblyBinding binding();

      void beforeStep();

      void afterTick(List<WorldSnapshot> var1);

      Map<BodyHandle, BodyState> replicaPoses(long var1);

      void afterClientTick();

      void release(boolean var1);

      default boolean cameApart() {
         return false;
      }

      default VehicleWorld.Drivable drivable() {
         return null;
      }
   }

   private static final class ClientDrive {
      final UUID driver;
      final VehicleWorld.Drivable vehicle;
      long lastTick;
      long grantedTick = Long.MIN_VALUE;
      long sequence = -1L;
      long lastNano;
      Vec3 lastRoot;
      final DrivePlayout playout;
      Set<BodyHandle> heldBodies = Set.of();
      List<String> heldIds = List.of();
      List<BodyHandle> heldList = List.of();
      Map<String, BodyHandle> heldById = Map.of();

      ClientDrive(UUID driver, VehicleWorld.Drivable vehicle) {
         this.driver = driver;
         this.vehicle = vehicle;
         this.playout = new DrivePlayout(vehicle.root().id());
      }
   }

   public interface Drivable {
      Entity entity();

      List<BodyHandle> stepped();

      List<BodyHandle> held();

      default List<BodyHandle> framed() {
         return this.stepped();
      }

      BodyHandle root();

      List<String> layout();

      ForgeAssemblyBinding binding();

      boolean live();

      boolean allowed();

      Player driver();

      boolean ready();

      default boolean canStart() {
         return true;
      }

      boolean layTerrain(ForgeTerrainBridge var1);

      Object input();

      void step(Object var1);

      void send(Map<String, BodyState> var1, long var2);

      default void climbAssist(boolean enabled) {
      }

      default void started() {
      }

      default void afterSteps() {
      }

      default void stopped() {
      }

      default boolean flies() {
         return false;
      }

      default void reported(int flags) {
      }
   }

   public record Entry(HumveeRig rig, ForgeAssemblyBinding binding, HumveePicker picker) {
   }

   private static enum History {
      NONE,
      SPARSE,
      FULL;
   }

   private record ParkedTelemetry(
      Map<UUID, Integer> seats, boolean running, int gear, boolean reverse, boolean parking, int doors, boolean lowRange, int broken, int punctured
   ) {
   }

   public record PredictedSource(VehiclePoseBuffer server, VehiclePoseBuffer drawn, String root) {
   }

   private static final class Prediction {
      final VehicleWorld.Drivable vehicle;
      final VehiclePoseBuffer frames = new VehiclePoseBuffer();
      VehiclePoseBuffer server;
      final List<VehicleNetwork.Push> kicks = new ArrayList<>();
      boolean held;
      WinterGround.Footprint ice;

      Prediction(VehicleWorld.Drivable vehicle) {
         this.vehicle = vehicle;
         this.frames.localTimeline();
      }
   }

   private record PutOut(Vec3 place, int times) {
   }

   private static final class Rest {
      int still;
      boolean held;
      boolean woken;
      long look;
      int ground;
      final List<PhysicsWorld.HeldImpulse> pushes = new ArrayList<>();
   }

   private record TakenBack(UUID driver, long until) {
   }

   private final class Wheeled implements VehicleWorld.Drivable {
      final HumveeEntity e;
      final VehicleWorld.Entry entry;

      Wheeled(HumveeEntity e, VehicleWorld.Entry entry) {
         this.e = e;
         this.entry = entry;
      }

      @Override
      public Entity entity() {
         return this.e;
      }

      @Override
      public List<BodyHandle> stepped() {
         return VehicleWorld.this.attachedBodies(this.entry.rig());
      }

      @Override
      public List<BodyHandle> held() {
         return VehicleWorld.this.attachedBodies(this.entry.rig());
      }

      @Override
      public List<BodyHandle> framed() {
         return this.entry.rig().bodies();
      }

      @Override
      public BodyHandle root() {
         return this.entry.rig().car().chassis();
      }

      @Override
      public List<String> layout() {
         return HumveeSnapshotLayout.ids(this.e.getUUID(), this.e.variant());
      }

      @Override
      public ForgeAssemblyBinding binding() {
         return this.entry.binding();
      }

      @Override
      public boolean live() {
         return VehicleWorld.this.entries.get(this.e) == this.entry;
      }

      @Override
      public boolean allowed() {
         return !this.e.displayFrozen() && !this.e.exhibit();
      }

      @Override
      public Player driver() {
         return this.e.getControllingPassenger() instanceof Player p ? p : null;
      }

      @Override
      public boolean ready() {
         return this.e.poseBuffer.ready(this.entry.rig().bodies());
      }

      @Override
      public boolean layTerrain(ForgeTerrainBridge bridge) {
         try {
            CollisionBox envelope = bridge.sweepEnvelope(this.stepped(), 150.0);
            CollisionBox lookahead = this.entry.rig().car().ledgeLookahead().map(a -> new CollisionBox(a.minimum(), a.maximum())).orElse(null);
            return bridge.available(envelope) && bridge.prepareBounds(List.of(envelope), Collections.singletonList(lookahead)) > 0;
         } catch (BlockColliderCache.UnavailableRegionException var4) {
            return false;
         }
      }

      @Override
      public Object input() {
         return VehicleWorld.localDriverInput.apply(this.e);
      }

      @Override
      public void step(Object input) {
         this.e.predictStep((HumveeRig.Input)input);
      }

      @Override
      public void send(Map<String, BodyState> pose, long sequence) {
         VehicleNetwork.Drive crash = this.e.takePredictedCrash();
         VehicleNetwork.CHANNEL
            .sendToServer(
               new VehicleNetwork.Drive(
                  this.e.getId(),
                  this.e.getUUID(),
                  this.e.variant(),
                  sequence,
                  pose,
                  crash == null ? -1 : crash.crash(),
                  crash == null ? 0.0F : crash.crashSpeed(),
                  crash == null ? 0.0F : crash.crashDeltaV(),
                  crash == null ? Vec3.ZERO : crash.crashVelocity()
               )
            );
      }

      @Override
      public void climbAssist(boolean enabled) {
         this.entry.rig().setClimbMode(enabled);
      }

      @Override
      public void started() {
         this.e.startGearbox();
         if (this.entry.rig().bike() != null) {
            this.entry.rig().bike().boarded();
         }
      }

      @Override
      public boolean equals(Object other) {
         return other instanceof VehicleWorld.Wheeled w && w.e == this.e && w.entry == this.entry;
      }

      @Override
      public int hashCode() {
         return System.identityHashCode(this.e) * 31 + System.identityHashCode(this.entry);
      }
   }
}
