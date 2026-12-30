package ivf.physics.world;

import ivf.physics.backend.JoltRuntime;
import ivf.physics.backend.NativeBodyReads;
import ivf.physics.backend.NativeDiagnostics;
import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.constraint.CompliantJointDefinition;
import ivf.physics.constraint.HingeDefinition;
import ivf.physics.constraint.SliderDefinition;
import ivf.physics.constraint.SuspensionDefinition;
import ivf.physics.force.HingeServo;
import ivf.physics.force.HingeServoSettings;
import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.CuboidCoalescer;
import ivf.physics.geometry.RotationalSweepBound;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeProjection;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.mass.MassElement;
import ivf.physics.math.Mat3;
import ivf.shaded.stephengold.joltjni.AaBox;
import ivf.shaded.stephengold.joltjni.AllHitCastShapeCollector;
import ivf.shaded.stephengold.joltjni.Body;
import ivf.shaded.stephengold.joltjni.BodyCreationSettings;
import ivf.shaded.stephengold.joltjni.BodyInterface;
import ivf.shaded.stephengold.joltjni.BoxShape;
import ivf.shaded.stephengold.joltjni.BroadPhaseLayerFilter;
import ivf.shaded.stephengold.joltjni.BroadPhaseLayerInterfaceTable;
import ivf.shaded.stephengold.joltjni.ClosestHitCastRayCollector;
import ivf.shaded.stephengold.joltjni.CollideShapeResult;
import ivf.shaded.stephengold.joltjni.CollisionGroup;
import ivf.shaded.stephengold.joltjni.ConstraintSettingsRef;
import ivf.shaded.stephengold.joltjni.ContactManifold;
import ivf.shaded.stephengold.joltjni.ConvexHullShapeSettings;
import ivf.shaded.stephengold.joltjni.CustomBodyActivationListener;
import ivf.shaded.stephengold.joltjni.CustomContactListener;
import ivf.shaded.stephengold.joltjni.CylinderShape;
import ivf.shaded.stephengold.joltjni.DecoratedShape;
import ivf.shaded.stephengold.joltjni.DistanceConstraintSettings;
import ivf.shaded.stephengold.joltjni.GroupFilterTable;
import ivf.shaded.stephengold.joltjni.GroupFilterTableRef;
import ivf.shaded.stephengold.joltjni.HingeConstraint;
import ivf.shaded.stephengold.joltjni.HingeConstraintSettings;
import ivf.shaded.stephengold.joltjni.IgnoreMultipleBodiesFilter;
import ivf.shaded.stephengold.joltjni.JobSystem;
import ivf.shaded.stephengold.joltjni.JobSystemSingleThreaded;
import ivf.shaded.stephengold.joltjni.JobSystemThreadPool;
import ivf.shaded.stephengold.joltjni.MassProperties;
import ivf.shaded.stephengold.joltjni.Mat44;
import ivf.shaded.stephengold.joltjni.MotionProperties;
import ivf.shaded.stephengold.joltjni.MotorSettings;
import ivf.shaded.stephengold.joltjni.ObjectLayerFilter;
import ivf.shaded.stephengold.joltjni.ObjectLayerPairFilterTable;
import ivf.shaded.stephengold.joltjni.ObjectVsBroadPhaseLayerFilterTable;
import ivf.shaded.stephengold.joltjni.OffsetCenterOfMassShape;
import ivf.shaded.stephengold.joltjni.PhysicsSettings;
import ivf.shaded.stephengold.joltjni.PhysicsSystem;
import ivf.shaded.stephengold.joltjni.PointConstraintSettings;
import ivf.shaded.stephengold.joltjni.Quat;
import ivf.shaded.stephengold.joltjni.RMat44;
import ivf.shaded.stephengold.joltjni.RRayCast;
import ivf.shaded.stephengold.joltjni.RShapeCast;
import ivf.shaded.stephengold.joltjni.RVec3;
import ivf.shaded.stephengold.joltjni.RayCastResult;
import ivf.shaded.stephengold.joltjni.RayCastSettings;
import ivf.shaded.stephengold.joltjni.Shape;
import ivf.shaded.stephengold.joltjni.ShapeCastResult;
import ivf.shaded.stephengold.joltjni.ShapeCastSettings;
import ivf.shaded.stephengold.joltjni.ShapeFilter;
import ivf.shaded.stephengold.joltjni.ShapeRefC;
import ivf.shaded.stephengold.joltjni.ShapeResult;
import ivf.shaded.stephengold.joltjni.SixDofConstraint;
import ivf.shaded.stephengold.joltjni.SixDofConstraintSettings;
import ivf.shaded.stephengold.joltjni.SliderConstraint;
import ivf.shaded.stephengold.joltjni.SliderConstraintSettings;
import ivf.shaded.stephengold.joltjni.SpecifiedBroadPhaseLayerFilter;
import ivf.shaded.stephengold.joltjni.SpecifiedObjectLayerFilter;
import ivf.shaded.stephengold.joltjni.SphereShape;
import ivf.shaded.stephengold.joltjni.SpringSettings;
import ivf.shaded.stephengold.joltjni.StaticCompoundShapeSettings;
import ivf.shaded.stephengold.joltjni.TempAllocator;
import ivf.shaded.stephengold.joltjni.TempAllocatorImplWithMallocFallback;
import ivf.shaded.stephengold.joltjni.TempAllocatorMalloc;
import ivf.shaded.stephengold.joltjni.TransformedShape;
import ivf.shaded.stephengold.joltjni.TwoBodyConstraint;
import ivf.shaded.stephengold.joltjni.Vec3;
import ivf.shaded.stephengold.joltjni.enumerate.EActivation;
import ivf.shaded.stephengold.joltjni.enumerate.EAxis;
import ivf.shaded.stephengold.joltjni.enumerate.EBackFaceMode;
import ivf.shaded.stephengold.joltjni.enumerate.EBodyType;
import ivf.shaded.stephengold.joltjni.enumerate.EConstraintSpace;
import ivf.shaded.stephengold.joltjni.enumerate.EMotionQuality;
import ivf.shaded.stephengold.joltjni.enumerate.EMotionType;
import ivf.shaded.stephengold.joltjni.enumerate.EMotorState;
import ivf.shaded.stephengold.joltjni.enumerate.EOverrideMassProperties;
import ivf.shaded.stephengold.joltjni.enumerate.ESpringMode;
import ivf.shaded.stephengold.joltjni.enumerate.ValidateResult;
import ivf.shaded.stephengold.joltjni.readonly.ConstShape;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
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
import java.util.Optional;
import java.util.RandomAccess;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.IntConsumer;

public final class PhysicsWorld implements AutoCloseable {
   private static final int MOVING = 0;
   private static final int STATIC = 1;
   private static final double MAX_SPEED = 1000.0;
   private static final double MAX_OMEGA = 1000.0;
   private static final float LINEAR_CAST_FRACTION = 0.75F;
   private static final float LINEAR_CAST_PENETRATION_FRACTION = 0.25F;
   private static final int PROXIMITY_LEAVES = 16;
   private static final double PROXIMITY_GAP = 0.05;
   private static final double PROXIMITY_STEP_TRAVEL = 0.03;
   private static final boolean PROXIMITY_DISCRETE = Boolean.parseBoolean(System.getProperty("ivf.proximityDiscrete", "true"));
   private static final double GHOST_WALL_AXIS_Y = Double.parseDouble(System.getProperty("ivf.ghostWallAxisY", ".87"));
   private static final double GHOST_FLOOR_DEPTH = 0.06;
   private static final double GHOST_HEADROOM = 0.05;
   private static final double BAND_WALL_TOLERANCE = 0.02;
   private static final double SERVO_WAKE_RADIANS = 0.001;
   private final UUID worldId = UUID.randomUUID();
   private final Thread owner = Thread.currentThread();
   private final WorldConfig config;
   private final BackendOptions backendOptions;
   private final PhysicsSystem system;
   private final BodyInterface bodies;
   private final JobSystem jobs;
   private final JobSystem inline;
   public static final int PARALLEL_BODIES = Integer.getInteger("ivf.physicsParallelBodies", 19);
   private int parallelBodies = PARALLEL_BODIES;
   private long inlineUpdates;
   private long parallelUpdates;
   public static final int MAXIMUM_BODIES = 16384;
   private final int workerThreads;
   private final GroupFilterTableRef assemblyFilter;
   private final Map<Integer, GroupFilterTableRef> selectiveAssemblyFilters = new HashMap<>();
   private int nextAssemblyGroup;
   private int topologyBatchDepth;
   private boolean topologyDirty;
   private int aggregateDeferralDepth;
   private final Map<PhysicsWorld.Entry, BodyState> deferredAggregates = new LinkedHashMap<>();
   private final TempAllocator allocator;
   private final ObjectLayerPairFilterTable pairs;
   private final BroadPhaseLayerInterfaceTable layers;
   private final ObjectVsBroadPhaseLayerFilterTable broadFilter;
   private final CustomContactListener listener;
   private final CustomBodyActivationListener activations;
   private final Map<String, PhysicsWorld.Entry> entries = new LinkedHashMap<>();
   private final List<PhysicsWorld.Entry> movingBodies = new ArrayList<>();
   private final PhysicsWorld.Entry[] nativeEntries = new PhysicsWorld.Entry[16384];
   private static final int BODY_INDEX = 8388607;
   private final Map<String, PhysicsWorld.Joint> joints = new LinkedHashMap<>();
   private final Set<String> rotationLockingJoints = new HashSet<>();
   private final Map<String, PhysicsWorld.Servo> hingeServos = new LinkedHashMap<>();
   private ArrayList<PhysicsWorld.Servo> liveServos;
   private final Set<String> revalidateServoTravel = new HashSet<>();
   private final Map<String, Double> servoAwakeTarget = new HashMap<>();
   private final Map<String, HingeDefinition> hingeDefinitions = new LinkedHashMap<>();
   private Map<BodyHandle, List<HingeDefinition>> hingesByBody;
   private Map<BodyHandle, List<BodyHandle>> lockedWith;
   private List<PhysicsWorld.Entry> staticEntries;
   private final Map<Long, ArrayList<PhysicsWorld.Entry>> groundColumns = new HashMap<>();
   private double groundReach;
   private static final double COLUMN = 8.0;
   private static final boolean GROUND_COLUMNS = !"false".equals(System.getProperty("ivf.groundColumns"));
   private final ArrayList<PhysicsWorld.Entry> nearGround = new ArrayList<>();
   private static final Comparator<PhysicsWorld.Entry> BY_BIRTH = Comparator.comparingLong(e -> e.handle.generation());
   private final Set<String> steeredSuspensions = new HashSet<>();
   private final Quat steeringRotation = new Quat();
   private final Map<String, PhysicsWorld.WeldedHinge> weldedHinges = new LinkedHashMap<>();
   private final Set<String> ghostExempt = ConcurrentHashMap.newKeySet();
   private final List<ForceGenerator> generators = new ArrayList<>();
   private final List<PhysicsWorld.SliceHook> sliceHooks = new ArrayList<>();
   private final Map<Object, Object> hookOwners = new IdentityHashMap<>();
   private Object hookTag;
   private Object isolatedTag;
   private final List<PhysicsWorld.Load> loads = new ArrayList<>();
   private final Map<String, ContactEvent> contacts = new LinkedHashMap<>();
   private final ConcurrentLinkedQueue<PhysicsWorld.RawContact> rawContacts = new ConcurrentLinkedQueue<>();
   private boolean contactsResolved = true;
   private volatile boolean contactDiagnostics = true;
   private volatile Set<Integer> contactCaptureBodies = Set.of();
   private volatile PhysicsWorld.CallbackState callbackState = new PhysicsWorld.CallbackState(Set.of(), Set.of(), Set.of());
   private boolean exclusionsChanged = true;
   private final Set<PhysicsWorld.Exclusion> exclusions = new HashSet<>();
   private final Set<PhysicsWorld.BodyExclusion> bodyExclusions = new HashSet<>();
   private final Set<PhysicsWorld.BodyExclusion> elementExclusionPairs = new HashSet<>();
   private final List<PhysicsWorld.Entry> privateEntries = new ArrayList<>();
   private final List<PhysicsWorld.Entry> peerEntries = new ArrayList<>();
   private long step;
   private long generation;
   private long topologyRevision;
   private long stateRevision;
   private boolean stepping;
   private boolean closed;
   private boolean failed;
   private boolean closing;
   private boolean deferSnapshots;
   private int lastMicrosteps;
   private double runawaySpeed;
   private double runawayOmega;
   private double runawayTip;
   private final List<PhysicsWorld.Runaway> runaways = new ArrayList<>();
   private long governed;
   private int diagSteps;
   private int diagMicrosteps;
   private int diagSolves;
   private String diagBody;
   private double diagSpeed;
   private double diagOmega;
   private static final int RUNAWAY_EVENTS = 8;
   private boolean stepProfiling;
   private StepProfile lastStepProfile;
   private WorldSnapshot previous;
   private WorldSnapshot current;
   private static final boolean PARALLEL_HELD = Boolean.getBoolean("ivf.parallelHeld");
   private static final boolean BOUND_HANDLES = !"false".equals(System.getProperty("ivf.boundHandles"));
   private final ArrayList<PhysicsWorld.Entry> live = new ArrayList<>();
   private volatile boolean woke;
   private volatile boolean liveStale = true;
   private volatile int stirs;
   private static final boolean KEPT_LIVE = !"false".equals(System.getProperty("ivf.keptLive"));
   private volatile int wakes;
   private static final boolean REST_STAMPS = !"false".equals(System.getProperty("ivf.restStamps"));
   private long[] batchBodies = new long[64];
   private PhysicsWorld.Entry[] batchEntries = new PhysicsWorld.Entry[64];
   private double[] batchStates = new double[832];
   private final List<PhysicsWorld.StepHook> stepHooks = new ArrayList<>();
   private static final double ROLLING_SLIP = 1.5;
   private static final boolean LOCAL_STATES = !"false".equals(System.getProperty("ivf.localStates"));
   private final Map<String, CompliantJointDefinition> compliantJoints = new HashMap<>();
   private final Quat compliantRotation = new Quat();
   private static final EAxis[] COMPLIANT_AXES = new EAxis[]{EAxis.RotationX, EAxis.RotationY, EAxis.RotationZ};
   private static final double COMPLIANT_THETA = 0.5;
   private final List<PhysicsWorld.CompliantSpring> compliantSprings = new ArrayList<>();
   private final PhysicsWorld.SliceHook compliantHook = (world, dt) -> {
      for (int i = 0; i < this.compliantSprings.size(); i++) {
         PhysicsWorld.CompliantSpring spring = this.compliantSprings.get(i);
         PhysicsWorld.Joint joint = this.joints.get(spring.id);
         if (joint != null && joint.constraint() == spring.constraint) {
            spring.retune(dt);
         }
      }
   };
   private final List<PhysicsWorld.Entry> ghosts = new ArrayList<>();
   private static final double[] NO_BOXES = new double[0];
   private final ArrayList<PhysicsWorld.Entry> proximity = new ArrayList<>();
   private final OrientedBox boxA = new OrientedBox();
   private final OrientedBox boxB = new OrientedBox();
   private static final Comparator<PhysicsWorld.Entry> BY_LEFT_EDGE = Comparator.comparingDouble(e -> e.gateKey);
   private final List<PhysicsWorld.HeldImpulse> heldImpulses = new ArrayList<>();
   private static final int HELD_IMPULSES = 64;
   private final Map<String, MassElement> extraMassBases = new HashMap<>();
   private final Map<String, Double> extraMasses = new HashMap<>();
   private final Map<BodyHandle, PhysicsWorld.Carried> carried = new HashMap<>();
   private final RVec3 sliceCenter = new RVec3();
   public static final int MOTION_DOUBLES = 16;
   private static final boolean SHARED_CAPTURE = !"false".equals(System.getProperty("ivf.sharedCapture"));
   private BodyHandle[] captureHandles = new BodyHandle[0];
   private PhysicsWorld.PoseSet captureEntries;
   private long captureTopology = -1L;
   private long movingRevision;
   private boolean captureMoving;
   private WorldSnapshot.Places capturePlaces;
   private static final boolean LAYERED_SNAPSHOTS = !"false".equals(System.getProperty("ivf.layeredSnapshots"));
   private WorldSnapshot.Places movingPlaces;
   private PhysicsWorld.PoseSet movingPoses;
   private WorldSnapshot.Ground groundLayer;
   private String[] groundIds = new String[256];
   private BodyState[] groundStates = new BodyState[256];
   private PhysicsWorld.Entry[] groundEntries = new PhysicsWorld.Entry[256];
   private int groundCount;

   public PhysicsWorld.TopologyBatch batchTopology() {
      this.edit();
      return new PhysicsWorld.TopologyBatch(++this.topologyBatchDepth);
   }

   public PhysicsWorld.AggregateDeferral deferAggregates() {
      this.edit();
      this.aggregateDeferralDepth++;
      return new PhysicsWorld.AggregateDeferral();
   }

   public boolean containsBody(String id) {
      this.check();
      return this.entries.containsKey(id);
   }

   public double radiusBound(BodyHandle handle) {
      PhysicsWorld.Entry e = this.entry(handle);
      return e.radius + (e.definition.dynamic() ? e.aggregate.mass().center().subtract(e.definition.mass().center()).length() : 0.0);
   }

   private PhysicsWorld.Entry nativeEntry(int id) {
      int i = id & 8388607;
      PhysicsWorld.Entry e = i < 16384 ? this.nativeEntries[i] : null;
      return e != null && e.nativeId == id ? e : null;
   }

   private void nativeEntry(PhysicsWorld.Entry e, boolean in) {
      this.nativeEntries[e.nativeId & 8388607] = in ? e : null;
   }

   private static long column(double x, double z) {
      return column((long)Math.floor(x / 8.0), (long)Math.floor(z / 8.0));
   }

   private static long column(long x, long z) {
      return x << 32 ^ z & 4294967295L;
   }

   private void ground(PhysicsWorld.Entry e, boolean in) {
      if (!e.definition.dynamic()) {
         ivf.physics.math.Vec3 p = e.staticState.position();
         long key = column(p.x(), p.z());
         if (in) {
            this.groundReach = Math.max(this.groundReach, e.radius);
            this.groundColumns.computeIfAbsent(key, k -> new ArrayList<>()).add(e);
         } else {
            ArrayList<PhysicsWorld.Entry> list = this.groundColumns.get(key);
            if (list != null && list.remove(e) && list.isEmpty()) {
               this.groundColumns.remove(key);
            }
         }
      }
   }

   private List<PhysicsWorld.Entry> statics(double minX, double maxX, double minY, double maxY, double minZ, double maxZ, boolean ordered) {
      double r = this.groundReach;
      long x0 = (long)Math.floor((minX - r) / 8.0);
      long x1 = (long)Math.floor((maxX + r) / 8.0);
      long z0 = (long)Math.floor((minZ - r) / 8.0);
      long z1 = (long)Math.floor((maxZ + r) / 8.0);
      if (GROUND_COLUMNS && maxX >= minX && maxZ >= minZ && x1 - x0 <= 40L && z1 - z0 <= 40L) {
         ArrayList<PhysicsWorld.Entry> near = this.nearGround;
         near.clear();

         for (long x = x0; x <= x1; x++) {
            for (long z = z0; z <= z1; z++) {
               ArrayList<PhysicsWorld.Entry> list = this.groundColumns.get(column(x, z));
               if (list != null) {
                  int i = 0;

                  for (int n = list.size(); i < n; i++) {
                     PhysicsWorld.Entry e = list.get(i);
                     ivf.physics.math.Vec3 c = e.staticState.position();
                     if (c.y() + e.radius >= minY
                        && c.y() - e.radius <= maxY
                        && c.x() + e.radius >= minX
                        && c.x() - e.radius <= maxX
                        && c.z() + e.radius >= minZ
                        && c.z() - e.radius <= maxZ) {
                        near.add(e);
                     }
                  }
               }
            }
         }

         if (ordered) {
            near.sort(BY_BIRTH);
         }

         return near;
      } else {
         return this.statics();
      }
   }

   public PhysicsWorld() {
      this(WorldConfig.defaults(), 0);
   }

   public PhysicsWorld(WorldConfig config) {
      this(config, 0);
   }

   public PhysicsWorld(WorldConfig config, int workers) {
      this(config, workers, BackendOptions.defaults());
   }

   public PhysicsWorld(WorldConfig config, int workers, BackendOptions options) {
      this.config = Objects.requireNonNull(config);
      this.backendOptions = Objects.requireNonNull(options);
      if (workers >= 0 && workers <= 32) {
         this.workerThreads = workers;
         JoltRuntime.initialize();
         this.pairs = new ObjectLayerPairFilterTable(2);
         this.pairs.enableCollision(0, 0);
         this.pairs.enableCollision(0, 1);
         this.layers = new BroadPhaseLayerInterfaceTable(2, 2);
         this.layers.mapObjectToBroadPhaseLayer(0, 0);
         this.layers.mapObjectToBroadPhaseLayer(1, 1);
         this.broadFilter = new ObjectVsBroadPhaseLayerFilterTable(this.layers, 2, this.pairs, 2);
         this.jobs = (JobSystem)(workers == 0 ? new JobSystemSingleThreaded(2048) : new JobSystemThreadPool(2048, 8, workers));
         this.inline = (JobSystem)(workers == 0 ? this.jobs : new JobSystemSingleThreaded(2048));
         this.assemblyFilter = new GroupFilterTable(1).toRef();
         this.allocator = (TempAllocator)(options.temporaryBufferBytes() == 0
            ? new TempAllocatorMalloc()
            : new TempAllocatorImplWithMallocFallback(options.temporaryBufferBytes()));
         this.system = new PhysicsSystem();
         this.system.init(16384, 0, 65536, 32768, this.layers, this.broadFilter, this.pairs);
         this.bodies = this.system.getBodyInterface();
         this.system.setGravity(f(config.gravity().x()), f(config.gravity().y()), f(config.gravity().z()));

         try (PhysicsSettings settings = new PhysicsSettings()) {
            settings.setAllowSleeping(config.sleeping());
            settings.setNumVelocitySteps(config.velocityIterations());
            settings.setNumPositionSteps(config.positionIterations());
            settings.setPenetrationSlop(1.0E-4F);
            settings.setMaxPenetrationDistance(0.001F);
            settings.setSpeculativeContactDistance(0.001F);
            settings.setMinVelocityForRestitution(0.5F);
            settings.setLinearCastThreshold(0.75F);
            settings.setLinearCastMaxPenetration(0.25F);
            settings.setBodyPairCacheMaxDeltaPositionSq(options.cacheFlatContacts() ? 1.0E-8F : 1.0E-12F);
            settings.setBodyPairCacheCosMaxDeltaRotationDiv2(1.0F);
            settings.setUseBodyPairContactCache(options.cacheFlatContacts());
            settings.setContactPointPreserveLambdaMaxDistSq(f(config.contactMatchDistance() * config.contactMatchDistance()));
            this.system.setPhysicsSettings(settings);
         }

         this.listener = new CustomContactListener() {
            @Override
            public int onContactValidate(long a, long b, double x, double y, double z, long result) {
               Body ba = new Body(a);
               Body bb = new Body(b);
               PhysicsWorld.CallbackState callbacks = PhysicsWorld.this.callbackState;
               PhysicsWorld.Entry ea = PhysicsWorld.this.nativeEntry(ba.getId());
               PhysicsWorld.Entry eb = PhysicsWorld.this.nativeEntry(bb.getId());
               if ((ea.privateAccess == null || ea.privateAccess.admits(eb)) && (eb.privateAccess == null || eb.privateAccess.admits(ea))) {
                  PhysicsWorld.BodyExclusion pair = new PhysicsWorld.BodyExclusion(ea.handle.id(), eb.handle.id());
                  if (callbacks.bodies().contains(pair)) {
                     return ValidateResult.RejectAllContactsForThisBodyPair.ordinal();
                  } else {
                     int peerA = PhysicsWorld.peerKey(ea);
                     int peerB = PhysicsWorld.peerKey(eb);
                     if (peerA != 0 && peerB != 0 && peerA != peerB) {
                        return ValidateResult.RejectAllContactsForThisBodyPair.ordinal();
                     } else {
                        PhysicsWorld.GhostRegion[] regions = ea.ghost != null ? ea.ghost : eb.ghost;
                        boolean aFloor = !Double.isNaN(ea.ghostFloor);
                        boolean bFloor = !Double.isNaN(eb.ghostFloor);
                        if (regions != null || aFloor || bFloor) {
                           boolean aGhost = ea.ghost != null || aFloor;
                           PhysicsWorld.Entry other = aGhost ? eb : ea;
                           if (!other.definition.dynamic() && other.privateAccess == null) {
                              CollideShapeResult hit = new CollideShapeResult(result);
                              Vec3 axis = hit.getPenetrationAxis();
                              double length = Math.sqrt(axis.getX() * axis.getX() + axis.getY() * axis.getY() + axis.getZ() * axis.getZ());
                              Vec3 point = aGhost ? hit.getContactPointOn2() : hit.getContactPointOn1();
                              boolean pushesDown = length > 0.0 && (aGhost ? axis.getY() : -axis.getY()) / length > 0.5;
                              if (regions != null) {
                                 for (PhysicsWorld.GhostRegion region : regions) {
                                    if (region.holds(x + point.getX(), y + point.getY(), z + point.getZ())
                                       && (
                                          !region.floors()
                                             || pushesDown
                                             || length > 0.0 && Math.abs(axis.getY()) / length < PhysicsWorld.GHOST_WALL_AXIS_Y
                                             || hit.getPenetrationDepth() > 0.06
                                       )) {
                                       return ValidateResult.RejectContact.ordinal();
                                    }
                                 }
                              }

                              double floor = aGhost ? ea.ghostFloor : eb.ghostFloor;
                              double floorLow = aGhost ? ea.ghostFloorLow : eb.ghostFloorLow;
                              if (!Double.isNaN(floor)) {
                                 if (!PhysicsWorld.this.ghostExempt.isEmpty()
                                    && PhysicsWorld.this.ghostExempt
                                       .contains(PhysicsWorld.ownedLeaf(aGhost ? ea : eb, aGhost ? hit.getSubShapeId1() : hit.getSubShapeId2()).body().id())) {
                                    return ValidateResult.AcceptContact.ordinal();
                                 }

                                 double wy = y + point.getY();
                                 if (wy >= floorLow && wy < floor || pushesDown && wy < floor) {
                                    double[] walls = aGhost ? ea.bandWalls : eb.bandWalls;
                                    if (!pushesDown && walls != null && PhysicsWorld.inBandWall(walls, x + point.getX(), z + point.getZ())) {
                                       return ValidateResult.AcceptContact.ordinal();
                                    }

                                    return ValidateResult.RejectContact.ordinal();
                                 }
                              }

                              return ValidateResult.AcceptContact.ordinal();
                           }
                        }

                        if (!callbacks.leafPairs().contains(pair)) {
                           return ValidateResult.AcceptAllContactsForThisBodyPair.ordinal();
                        } else {
                           CollideShapeResult collision = new CollideShapeResult(result);
                           String ca = PhysicsWorld.element(ea, collision.getSubShapeId1());
                           String cb = PhysicsWorld.element(eb, collision.getSubShapeId2());
                           boolean excluded = callbacks.leaves().contains(new PhysicsWorld.Exclusion(ea.handle.id(), ca, eb.handle.id(), cb));
                           return (excluded ? ValidateResult.RejectContact : ValidateResult.AcceptContact).ordinal();
                        }
                     }
                  }
               } else {
                  return ValidateResult.RejectAllContactsForThisBodyPair.ordinal();
               }
            }

            @Override
            public void onContactAdded(long a, long b, long manifold, long settings) {
               PhysicsWorld.this.captureContact(a, b, manifold);
            }

            @Override
            public void onContactPersisted(long a, long b, long manifold, long settings) {
               PhysicsWorld.this.captureContact(a, b, manifold);
            }
         };
         this.system.setContactListener(this.listener);
         this.activations = new CustomBodyActivationListener() {
            @Override
            public void onBodyActivated(int id, long userData) {
               PhysicsWorld.Entry e = PhysicsWorld.this.nativeEntry(id);
               if (e != null) {
                  e.asleep = false;
                  e.sleepCaptured = false;
                  PhysicsWorld.this.woke = true;
                  PhysicsWorld.this.wakes++;
                  PhysicsWorld.this.stirs++;
               }
            }

            @Override
            public void onBodyDeactivated(int id, long userData) {
               PhysicsWorld.Entry e = PhysicsWorld.this.nativeEntry(id);
               if (e != null) {
                  e.asleep = true;
                  PhysicsWorld.this.stir(e);
               }
            }
         };
         this.system.setBodyActivationListener(this.activations);
         this.current = new WorldSnapshot(this.worldId, 0L, 0L, 0.0, Map.of());
         this.previous = this.current;
      } else {
         throw new IllegalArgumentException("Physics worker count must be 0..32");
      }
   }

   public static int recommendedWorkers() {
      return Math.max(0, Math.min(4, Runtime.getRuntime().availableProcessors() - 2));
   }

   public int workerThreads() {
      this.check();
      return this.workerThreads;
   }

   private JobSystem updateJobs() {
      if (this.inline == this.jobs) {
         return this.jobs;
      } else if ((PARALLEL_HELD ? this.system.getNumActiveBodies(EBodyType.RigidBody) : this.freeBodies()) >= this.parallelBodies) {
         this.parallelUpdates++;
         return this.jobs;
      } else {
         this.inlineUpdates++;
         return this.inline;
      }
   }

   private int freeBodies() {
      int n = 0;
      int i = 0;

      for (int m = this.live.size(); i < m; i++) {
         PhysicsWorld.Entry e = this.live.get(i);
         if (!e.frozen && !e.asleep) {
            n++;
         }
      }

      return n;
   }

   public void setParallelBodies(int awake) {
      this.check();
      if (awake < 0) {
         throw new IllegalArgumentException("Parallel body threshold");
      } else {
         this.parallelBodies = awake;
      }
   }

   public long inlineUpdates() {
      return this.inlineUpdates;
   }

   public long parallelUpdates() {
      return this.parallelUpdates;
   }

   public int activeBodyCount() {
      this.check();
      return this.system.getNumActiveBodies(EBodyType.RigidBody);
   }

   public boolean isOwnerThread() {
      return Thread.currentThread() == this.owner && !this.closed;
   }

   public boolean faulted() {
      return this.failed;
   }

   public void limitRunaways(double speed, double omega, double tipSpeed) {
      this.check();
      if (speed == 0.0 && omega == 0.0 && tipSpeed == 0.0) {
         this.runawaySpeed = this.runawayOmega = this.runawayTip = 0.0;
      } else if (speed > 0.0 && speed < 1000.0 && omega > 0.0 && omega < 1000.0 && tipSpeed > 0.0 && tipSpeed < 1000.0) {
         this.runawaySpeed = speed;
         this.runawayOmega = omega;
         this.runawayTip = tipSpeed;
      } else {
         throw new IllegalArgumentException("Runaway limits must be inside the prototype speed range");
      }
   }

   public PhysicsWorld.Diagnostics takeDiagnostics() {
      PhysicsWorld.Diagnostics result = new PhysicsWorld.Diagnostics(
         this.diagSteps, this.diagMicrosteps, this.diagBody, this.diagSpeed, this.diagOmega, List.copyOf(this.runaways), this.governed, this.diagSolves
      );
      this.diagSteps = 0;
      this.diagMicrosteps = 0;
      this.diagSolves = 0;
      this.diagBody = null;
      this.diagSpeed = 0.0;
      this.diagOmega = 0.0;
      this.runaways.clear();
      return result;
   }

   public void setContactDiagnostics(boolean enabled) {
      this.edit();
      this.contactDiagnostics = enabled;
      this.contacts.clear();
      this.rawContacts.clear();
      this.contactsResolved = true;
      this.refreshContactListener();
   }

   public void captureContacts(Collection<BodyHandle> handles, boolean enabled) {
      this.edit();
      HashSet<Integer> next = new HashSet<>(this.contactCaptureBodies);

      for (BodyHandle h : handles) {
         PhysicsWorld.Entry e = this.entry(h);
         int id = (e.parent == null ? e : e.parent).body.getId();
         if (enabled) {
            next.add(id);
         } else {
            next.remove(id);
         }
      }

      this.contactCaptureBodies = Set.copyOf(next);
      this.refreshContactListener();
   }

   private void refreshContactListener() {
      this.system
         .setContactListener(
            !this.contactDiagnostics
                  && this.contactCaptureBodies.isEmpty()
                  && this.exclusions.isEmpty()
                  && this.bodyExclusions.isEmpty()
                  && this.privateEntries.isEmpty()
                  && this.ghosts.isEmpty()
                  && this.peerEntries.isEmpty()
               ? null
               : this.listener
         );
   }

   private static int peerKey(PhysicsWorld.Entry e) {
      return (e.parent == null ? e : e.parent).peerKey;
   }

   public void setContactPeer(Collection<BodyHandle> handles, int key) {
      this.edit();
      boolean changed = false;

      for (BodyHandle handle : handles) {
         PhysicsWorld.Entry e = this.known(handle);
         if (e != null && e.peerKey != key) {
            if (e.peerKey == 0) {
               this.peerEntries.add(e);
            } else if (key == 0) {
               this.peerEntries.remove(e);
            }

            e.peerKey = key;
            changed = true;
         }
      }

      if (changed) {
         this.refreshContactListener();
      }
   }

   public int contactPeer(BodyHandle handle) {
      return this.entry(handle).peerKey;
   }

   private static float f(double v) {
      if (Double.isFinite(v) && !(Math.abs(v) > Float.MAX_VALUE)) {
         return (float)v;
      } else {
         throw new IllegalArgumentException("Value outside backend range");
      }
   }

   private void check() {
      if (this.closed) {
         throw new IllegalStateException("Closed world");
      } else if (Thread.currentThread() != this.owner) {
         throw new IllegalStateException("World accessed from a non-owner thread");
      } else if (this.failed && !this.closing) {
         throw new IllegalStateException("World faulted during integration; create a new world");
      }
   }

   private void edit() {
      this.check();
      if (this.stepping) {
         throw new IllegalStateException("Structural change during integration");
      }
   }

   private PhysicsWorld.Entry entry(BodyHandle handle) {
      this.check();
      PhysicsWorld.Entry e = this.known(handle);
      if (e == null) {
         throw new IllegalArgumentException("Foreign/stale body handle");
      } else {
         return e;
      }
   }

   private PhysicsWorld.Entry known(BodyHandle handle) {
      if (BOUND_HANDLES && handle instanceof PhysicsWorld.Bound bound) {
         PhysicsWorld.Entry e = bound.body;
         return e != null && e.world == this ? e : null;
      } else {
         PhysicsWorld.Entry e = this.entries.get(handle.id());
         return e != null && this.worldId.equals(handle.worldId()) && e.handle.equals(handle) ? e : null;
      }
   }

   public BodyHandle addBody(BodyDefinition definition) {
      return this.addBody(definition, null);
   }

   public BodyHandle addPrivateBody(BodyDefinition definition, Collection<BodyHandle> owners) {
      this.edit();
      Objects.requireNonNull(definition);
      Objects.requireNonNull(owners);
      if (definition.dynamic()) {
         throw new IllegalArgumentException("A private body is static");
      } else if (owners.isEmpty()) {
         throw new IllegalArgumentException("A private body needs an owner");
      } else {
         Set<Integer> ids = new HashSet<>();
         int group = 0;
         boolean mixed = false;

         for (BodyHandle handle : owners) {
            PhysicsWorld.Entry owner = this.entry(handle);
            PhysicsWorld.Entry root = owner.parent == null ? owner : owner.parent;
            if (!root.definition.dynamic()) {
               throw new IllegalArgumentException("A private body is owned by moving bodies");
            }

            ids.add(root.nativeId);
            if (root.assemblyGroup == 0) {
               mixed = true;
            } else if (group == 0) {
               group = root.assemblyGroup;
            } else if (group != root.assemblyGroup) {
               mixed = true;
            }
         }

         return this.addBody(definition, new PhysicsWorld.PrivateAccess(mixed ? 0 : group, Set.copyOf(ids)));
      }
   }

   private BodyHandle addBody(BodyDefinition definition, PhysicsWorld.PrivateAccess access) {
      this.edit();
      Objects.requireNonNull(definition);
      requireSpeed(definition.linearVelocity().length(), definition.angularVelocity().length());
      if (this.entries.containsKey(definition.id())) {
         throw new IllegalArgumentException("Duplicate body: " + definition.id());
      } else {
         PhysicsWorld.Bound var44;
         try (StaticCompoundShapeSettings compound = new StaticCompoundShapeSettings()) {
            Map<Long, String> elements = new HashMap<>();

            for (ShapeChild child : definition.shapes()) {
               PhysicsWorld.EquivalentBox box = equivalentBox(child.shape());
               ivf.physics.math.Vec3 localPosition = box == null ? child.position() : child.position().add(child.rotation().rotate(box.center()));
               Vec3 position = new Vec3(f(localPosition.x()), f(localPosition.y()), f(localPosition.z()));
               Quat rotation = nativeQuat(child.rotation());

               try (Shape shape = shape((ShapeSpec)(box == null ? child.shape() : box.shape()))) {
                  elements.put(shape.targetVa(), child.elementId());
                  compound.addShape(position, rotation, shape);
               }
            }

            try (
               ShapeResult result = compound.create();
               ShapeRefC reference = result.get();
            ) {
               ConstShape base = reference.getPtr();
               ivf.physics.math.Vec3 com = definition.dynamic() ? definition.mass().center() : ivf.physics.math.Vec3.ZERO;
               Vec3 baseCom = base.getCenterOfMass();

               try (
                  OffsetCenterOfMassShape shape = new OffsetCenterOfMassShape(
                     base, f(com.x() - baseCom.getX()), f(com.y() - baseCom.getY()), f(com.z() - baseCom.getZ())
                  );
                  BodyCreationSettings settings = new BodyCreationSettings();
               ) {
                  settings.setShape(shape);
                  settings.setPosition(definition.position().x(), definition.position().y(), definition.position().z());
                  settings.setRotation(f(definition.rotation().x()), f(definition.rotation().y()), f(definition.rotation().z()), f(definition.rotation().w()));
                  settings.setMotionType(definition.dynamic() ? EMotionType.Dynamic : EMotionType.Static);
                  settings.setObjectLayer(definition.dynamic() ? 0 : 1);
                  settings.setLinearDamping(0.0F);
                  settings.setAngularDamping(0.0F);
                  settings.setApplyGyroscopicForce(true);
                  settings.setAllowSleeping(this.config.sleeping());
                  settings.setEnhancedInternalEdgeRemoval(true);
                  settings.setFriction(f(definition.friction()));
                  settings.setRestitution(f(definition.restitution()));
                  settings.setMotionQuality(definition.dynamic() ? EMotionQuality.LinearCast : EMotionQuality.Discrete);
                  settings.setAllowDynamicOrKinematic(definition.dynamic());
                  settings.setMaxLinearVelocity(1000000.0F);
                  settings.setMaxAngularVelocity(1000000.0F);
                  settings.setLinearVelocity(f(definition.linearVelocity().x()), f(definition.linearVelocity().y()), f(definition.linearVelocity().z()));
                  settings.setAngularVelocity(f(definition.angularVelocity().x()), f(definition.angularVelocity().y()), f(definition.angularVelocity().z()));
                  if (definition.dynamic()) {
                     settings.setOverrideMassProperties(EOverrideMassProperties.MassAndInertiaProvided);

                     try (
                        MassProperties nativeMass = new MassProperties();
                        Mat44 inertia = Mat44.sIdentity();
                     ) {
                        Mat3 i = definition.mass().inertia();
                        double[][] values = new double[][]{{i.xx(), i.xy(), i.xz()}, {i.yx(), i.yy(), i.yz()}, {i.zx(), i.zy(), i.zz()}};

                        for (int r = 0; r < 3; r++) {
                           for (int c = 0; c < 3; c++) {
                              inertia.setElement(r, c, f(values[r][c]));
                           }
                        }

                        nativeMass.setMass(f(definition.mass().mass()));
                        nativeMass.setInertia(inertia);
                        settings.setMassPropertiesOverride(nativeMass);
                     }
                  }

                  Body body = this.bodies.createBody(settings);
                  PhysicsWorld.Bound handle = new PhysicsWorld.Bound(this.worldId, definition.id(), ++this.generation);
                  PhysicsWorld.Entry e = new PhysicsWorld.Entry(this, handle, definition, body, elements, this.config.contactMatchDistance());
                  handle.body = e;
                  e.birthStep = this.step;
                  e.asleep = !definition.dynamic();
                  this.entries.put(definition.id(), e);
                  this.staticEntries = null;
                  this.ground(e, true);
                  this.nativeEntry(e, true);
                  if (definition.dynamic()) {
                     this.movingBodies.add(e);
                     this.movingChanged();
                  }

                  if (access != null) {
                     e.privateAccess = access;
                     this.privateEntries.add(e);
                  } else if (!definition.dynamic()) {
                     this.groundPlace(e, true);
                  }

                  this.bodies.addBody(e.nativeId, definition.dynamic() ? EActivation.Activate : EActivation.DontActivate);
                  if (access != null) {
                     this.refreshContactListener();
                  } else {
                     this.publishTopology();
                  }

                  var44 = handle;
               }
            }
         }

         return var44;
      }
   }

   private static PhysicsWorld.EquivalentBox equivalentBox(ShapeSpec shape) {
      if (shape instanceof ConvexPolyhedron poly && poly.vertices().size() == 8) {
         double minX = Double.POSITIVE_INFINITY;
         double minY = minX;
         double minZ = minX;
         double maxX = Double.NEGATIVE_INFINITY;
         double maxY = maxX;
         double maxZ = maxX;

         for (ivf.physics.math.Vec3 v : poly.vertices()) {
            minX = Math.min(minX, v.x());
            minY = Math.min(minY, v.y());
            minZ = Math.min(minZ, v.z());
            maxX = Math.max(maxX, v.x());
            maxY = Math.max(maxY, v.y());
            maxZ = Math.max(maxZ, v.z());
         }

         int corners = 0;

         for (ivf.physics.math.Vec3 v : poly.vertices()) {
            if (v.x() != minX && v.x() != maxX || v.y() != minY && v.y() != maxY || v.z() != minZ && v.z() != maxZ) {
               return null;
            }

            int bit = (v.x() == maxX ? 1 : 0) + (v.y() == maxY ? 2 : 0) + (v.z() == maxZ ? 4 : 0);
            if ((corners & 1 << bit) != 0) {
               return null;
            }

            corners |= 1 << bit;
         }

         return corners != 255
            ? null
            : new PhysicsWorld.EquivalentBox(
               new ivf.physics.math.Vec3((minX + maxX) / 2.0, (minY + maxY) / 2.0, (minZ + maxZ) / 2.0),
               new ShapeSpec.Box(new ivf.physics.math.Vec3((maxX - minX) / 2.0, (maxY - minY) / 2.0, (maxZ - minZ) / 2.0))
            );
      } else {
         return null;
      }
   }

   private static Shape shape(ShapeSpec spec) {
      if (spec instanceof ShapeSpec.Box b) {
         return new BoxShape(f(b.halfExtents().x()), f(b.halfExtents().y()), f(b.halfExtents().z()), 0.0F);
      } else if (spec instanceof ShapeSpec.Sphere s) {
         return new SphereShape(f(s.radius()));
      } else if (spec instanceof ShapeSpec.Cylinder c) {
         return new CylinderShape(f(c.halfHeight()), f(c.radius()), f(c.contactRadius()));
      } else if (spec instanceof ConvexPolyhedron p) {
         List<Vec3> points = p.vertices().stream().map(v -> new Vec3(f(v.x()), f(v.y()), f(v.z()))).toList();

         Shape var6;
         try (ConvexHullShapeSettings settings = new ConvexHullShapeSettings(points, 0.0F)) {
            settings.setHullTolerance(f(Math.min(1.0E-5, p.smallestFeature() * 1.0E-4)));

            try (ShapeResult result = settings.create()) {
               if (result.hasError()) {
                  throw new IllegalArgumentException("Convex collision: " + result.getError());
               }

               try (ShapeRefC reference = result.get()) {
                  var6 = (Shape)reference.getPtr();
               }
            }
         }

         return var6;
      } else {
         throw new IllegalArgumentException("Unsupported shape");
      }
   }

   private static Quat nativeQuat(ivf.physics.math.Quat q) {
      return new Quat(f(q.x()), f(q.y()), f(q.z()), f(q.w()));
   }

   public BodyState state(BodyHandle handle) {
      return this.state(this.entry(handle));
   }

   private static boolean still(PhysicsWorld.Entry e) {
      return e.sleepCaptured && (e.asleep || e.frozen) && e.capturedState != null;
   }

   private void regather() {
      this.liveStale = true;
      this.stirs++;
   }

   private void stir(PhysicsWorld.Entry e) {
      if (e.sleepCaptured) {
         e.sleepCaptured = false;
         this.regather();
      }
   }

   public int wakes() {
      return this.wakes;
   }

   public boolean allQuietSince(int stamp) {
      return REST_STAMPS && stamp == this.wakes;
   }

   private void gatherLive() {
      if (KEPT_LIVE && !this.woke && !this.liveStale) {
         int kept = 0;
         int i = 0;

         for (int n = this.live.size(); i < n; i++) {
            PhysicsWorld.Entry e = this.live.get(i);
            if (e.parent == null && !still(e)) {
               if (kept < i) {
                  this.live.set(kept, e);
               }

               kept++;
            }
         }

         if (kept < this.live.size()) {
            this.live.subList(kept, this.live.size()).clear();
         }
      } else {
         this.woke = false;
         this.liveStale = false;
         this.live.clear();
         this.liveServos = null;

         for (PhysicsWorld.Entry e : this.movingBodies) {
            if (e.parent == null && !still(e)) {
               this.live.add(e);
            }
         }
      }
   }

   private BodyState state(PhysicsWorld.Entry e) {
      if (e.staticState != null) {
         return e.staticState;
      } else if (e.capturedRevision == this.stateRevision) {
         return e.capturedState;
      } else if (e.parent != null) {
         BodyState parent = this.state(e.parent);
         if (parent == e.capturedParent && e.capturedState != null) {
            e.capturedRevision = this.stateRevision;
            return e.capturedState;
         } else {
            e.capturedParent = parent;
            ivf.physics.math.Vec3 p = parent.worldPoint(e.attachmentPosition);
            ivf.physics.math.Quat q = parent.rotation().multiply(e.attachmentRotation);
            ivf.physics.math.Vec3 com = p.add(q.rotate(e.definition.mass().center()));
            e.capturedState = new BodyState(p, q, com, parent.pointVelocity(com), parent.angularVelocity(), parent.active());
            e.capturedRevision = this.stateRevision;
            return e.capturedState;
         }
      } else if (still(e)) {
         e.capturedRevision = this.stateRevision;
         return e.capturedState;
      } else {
         e.body.getPositionAndRotation(e.position, e.rotation);
         e.body.getLinearVelocity(e.velocity);
         e.body.getAngularVelocity(e.omega);
         return this.capture(
            e,
            new ivf.physics.math.Vec3(e.position.xx(), e.position.yy(), e.position.zz()),
            new ivf.physics.math.Quat(e.rotation.getX(), e.rotation.getY(), e.rotation.getZ(), e.rotation.getW()),
            new ivf.physics.math.Vec3(e.velocity.getX(), e.velocity.getY(), e.velocity.getZ()),
            new ivf.physics.math.Vec3(e.omega.getX(), e.omega.getY(), e.omega.getZ())
         );
      }
   }

   private BodyState capture(
      PhysicsWorld.Entry e, ivf.physics.math.Vec3 p, ivf.physics.math.Quat q, ivf.physics.math.Vec3 nativeVelocity, ivf.physics.math.Vec3 omega
   ) {
      boolean active = !e.asleep;
      ivf.physics.math.Vec3 com = p.add(q.rotate(e.definition.dynamic() ? e.definition.mass().center() : ivf.physics.math.Vec3.ZERO));
      e.nativeCenterVelocity = nativeVelocity;
      ivf.physics.math.Vec3 velocity = nativeVelocity;
      if (!e.definition.dynamic() || !e.aggregate.dynamic() || !e.aggregate.mass().center().equals(e.definition.mass().center())) {
         ivf.physics.math.Vec3 nativeCom = p.add(q.rotate(e.aggregate.dynamic() ? e.aggregate.mass().center() : ivf.physics.math.Vec3.ZERO));
         velocity = nativeVelocity.add(omega.cross(com.subtract(nativeCom)));
      }

      e.capturedState = new BodyState(p, q, com, velocity, omega, active);
      e.capturedRevision = this.stateRevision;
      e.sleepCaptured = e.frozen ? e.heldStill : !active;
      return e.capturedState;
   }

   Body nativeBody(BodyHandle handle) {
      this.check();
      PhysicsWorld.Entry e = this.entry(handle);
      return (e.parent == null ? e : e.parent).body;
   }

   private void prefetchStates() {
      if (NativeBodyReads.available()) {
         int n = 0;

         for (PhysicsWorld.Entry e : this.live) {
            if (e.capturedRevision != this.stateRevision && !still(e)) {
               if (n == this.batchBodies.length) {
                  this.batchBodies = Arrays.copyOf(this.batchBodies, 2 * n);
                  this.batchEntries = Arrays.copyOf(this.batchEntries, 2 * n);
                  this.batchStates = Arrays.copyOf(this.batchStates, 2 * n * 13);
               }

               this.batchEntries[n] = e;
               this.batchBodies[n] = e.body.va();
               n++;
            }
         }

         if (n >= 2) {
            NativeBodyReads.read(this.batchBodies, n, this.batchStates);

            for (int i = 0; i < n; i++) {
               double[] s = this.batchStates;
               int o = i * 13;
               this.capture(
                  this.batchEntries[i],
                  new ivf.physics.math.Vec3(s[o], s[o + 1], s[o + 2]),
                  new ivf.physics.math.Quat(s[o + 3], s[o + 4], s[o + 5], s[o + 6]),
                  new ivf.physics.math.Vec3(s[o + 7], s[o + 8], s[o + 9]),
                  new ivf.physics.math.Vec3(s[o + 10], s[o + 11], s[o + 12])
               );
               this.batchEntries[i] = null;
            }
         }
      }
   }

   public BodyDefinition definition(BodyHandle handle) {
      return this.entry(handle).definition;
   }

   public boolean welded(BodyHandle handle) {
      return this.entry(handle).parent != null;
   }

   public int simulatedBodyCount() {
      this.check();
      return (int)this.entries.values().stream().filter(e -> e.definition.dynamic() && e.parent == null).count();
   }

   public int simulatedJointCount() {
      this.check();
      return this.joints.size();
   }

   public ivf.physics.mass.MassProperties aggregateMass(BodyHandle handle) {
      PhysicsWorld.Entry e = this.entry(handle);
      return (e.parent == null ? e : e.parent).aggregate.mass();
   }

   public double inverseEffectiveMass(BodyHandle handle, ivf.physics.math.Vec3 point, ivf.physics.math.Vec3 direction) {
      this.check();
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent != null) {
         e = e.parent;
      }

      if (e.definition.dynamic() && !e.frozen) {
         BodyState pose = this.state(e.handle);
         ivf.physics.mass.MassProperties mass = e.aggregate.mass();
         ivf.physics.math.Vec3 arm = point.subtract(pose.worldPoint(mass.center()));
         ivf.physics.math.Vec3 torque = arm.cross(direction);
         return 1.0 / mass.mass() + torque.dot(mass.inertia().rotated(pose.rotation()).inverse().multiply(torque));
      } else {
         return 0.0;
      }
   }

   public int nativeLeafCount(BodyHandle handle) {
      PhysicsWorld.Entry e = this.entry(handle);
      return (e.parent == null ? e : e.parent).nativeLeafCount;
   }

   public void coalesceRigidCuboids(BodyHandle handle) {
      this.edit();
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent == null && e.assemblyGroup != 0 && e.definition.dynamic()) {
         if (this.exclusions.stream().anyMatch(x -> x.a().equals(handle.id()) || x.b().equals(handle.id()))) {
            throw new IllegalArgumentException("Cuboid union cannot change sparse contact-filter membership");
         } else if (!e.mergeCuboids) {
            BodyState before = this.state(handle);
            e.mergeCuboids = true;
            this.rebuildAggregate(e);
            this.setNativeVelocity(e, before.pointVelocity(before.worldPoint(e.aggregate.mass().center())), before.angularVelocity());
            this.stateRevision++;
            this.publishRigidChange();
         }
      } else {
         throw new IllegalArgumentException("Cuboid union requires a filtered rigid assembly");
      }
   }

   public List<String> sourceElements(BodyHandle handle, String elementId) {
      PhysicsWorld.Entry logical = this.entry(handle);
      PhysicsWorld.Entry root = logical.parent == null ? logical : logical.parent;

      for (List<ShapeChild> sources : root.mergedSources.values()) {
         List<PhysicsWorld.OwnedLeaf> owned = sources.stream()
            .map(s -> root.ownedLeaves.getOrDefault(s.elementId(), new PhysicsWorld.OwnedLeaf(root.handle, s.elementId())))
            .toList();
         if (owned.stream().anyMatch(s -> s.body().equals(handle) && s.element().equals(elementId))) {
            return owned.stream().map(PhysicsWorld.OwnedLeaf::element).toList();
         }
      }

      return List.of(elementId);
   }

   public void weldHinge(String id) {
      this.edit();
      HingeDefinition d = this.hingeDefinitions.get(id);
      if (d == null) {
         throw new IllegalArgumentException("Unknown hinge: " + id);
      } else if (this.steeredSuspensions.contains(id)) {
         throw new IllegalArgumentException("A suspension/steering joint cannot be welded as a panel hinge");
      } else {
         PhysicsWorld.Entry parent = this.entry(d.bodyA());
         PhysicsWorld.Entry child = this.entry(d.bodyB());
         if (parent.parent != null
            || child.parent != null
            || !child.attachments.isEmpty()
            || !parent.definition.dynamic()
            || !child.definition.dynamic()
            || parent.assemblyGroup == 0
            || parent.assemblyGroup != child.assemblyGroup
            || parent.definition.friction() != child.definition.friction()
            || parent.definition.restitution() != child.definition.restitution()) {
            throw new IllegalArgumentException("Rigid aggregation requires compatible members of one assembly");
         } else if (!this.exclusions
               .stream()
               .anyMatch(
                  x -> x.a().equals(child.handle.id())
                     || x.b().equals(child.handle.id())
                     || x.a().equals(parent.handle.id())
                     || x.b().equals(parent.handle.id())
               )
            && !this.bodyExclusions
               .stream()
               .anyMatch(
                  x -> x.a().equals(child.handle.id())
                     || x.b().equals(child.handle.id())
                     || x.a().equals(parent.handle.id())
                     || x.b().equals(parent.handle.id())
               )) {
            for (Map.Entry<String, PhysicsWorld.Joint> joint : this.joints.entrySet()) {
               if (!joint.getKey().equals(id) && (joint.getValue().a().equals(child.handle) || joint.getValue().b().equals(child.handle))) {
                  throw new IllegalArgumentException("Attached child has another joint");
               }
            }

            BodyState a = this.state(parent.handle);
            BodyState b = this.state(child.handle);
            double angle = this.hingeAngle(id);
            ivf.physics.mass.MassProperties ma = parent.aggregate.mass();
            ivf.physics.mass.MassProperties mb = child.definition.mass();
            ivf.physics.math.Vec3 ca = a.worldPoint(ma.center());
            ivf.physics.math.Vec3 cb = b.centerOfMass();
            ivf.physics.math.Vec3 va = a.pointVelocity(ca);
            ivf.physics.math.Vec3 vb = b.linearVelocity();
            ivf.physics.math.Vec3 center = ca.multiply(ma.mass()).add(cb.multiply(mb.mass())).multiply(1.0 / (ma.mass() + mb.mass()));
            ivf.physics.math.Vec3 momentum = va.multiply(ma.mass()).add(vb.multiply(mb.mass()));
            ivf.physics.math.Vec3 angular = ma.inertia()
               .rotated(a.rotation())
               .multiply(a.angularVelocity())
               .add(mb.inertia().rotated(b.rotation()).multiply(b.angularVelocity()))
               .add(ca.subtract(center).cross(va.multiply(ma.mass())))
               .add(cb.subtract(center).cross(vb.multiply(mb.mass())));

            HingeConstraintSettings saved;
            try (
               ConstraintSettingsRef reference = this.hinge(id).getConstraintSettings();
               HingeConstraintSettings original = (HingeConstraintSettings)reference.getPtr();
            ) {
               if (original.getSpace() != EConstraintSpace.LocalToBodyCom) {
                  throw new IllegalStateException("Hinge reconstruction requires local frames");
               }

               saved = new HingeConstraintSettings(original);
            }

            this.removeJoint(id);
            this.weldedHinges.put(id, new PhysicsWorld.WeldedHinge(d, angle, saved, parent.aggregate.mass().center()));
            child.attachmentPosition = a.rotation().conjugate().rotate(b.position().subtract(a.position()));
            child.attachmentRotation = a.rotation().conjugate().multiply(b.rotation());
            child.parent = parent;
            parent.attachments.put(child.handle.id(), child);
            this.bodies.removeBody(child.nativeId);
            this.nativeEntry(child, false);
            this.regather();
            this.rebuildAggregate(parent);
            ivf.physics.math.Vec3 omega = parent.aggregate.mass().inertia().rotated(a.rotation()).inverse().multiply(angular);
            this.setNativeVelocity(parent, momentum.multiply(1.0 / parent.aggregate.mass().mass()), omega);
            this.stateRevision++;
            this.publishRigidChange();
         } else {
            throw new IllegalArgumentException("Cannot aggregate bodies with sparse external contact exclusions");
         }
      }
   }

   public void separateHinge(String id) {
      this.edit();
      PhysicsWorld.WeldedHinge weld = this.weldedHinges.get(id);
      if (weld == null) {
         throw new IllegalArgumentException("Unknown welded hinge: " + id);
      } else {
         PhysicsWorld.Entry child = this.entry(weld.definition().bodyB());
         PhysicsWorld.Entry parent = child.parent;
         BodyState a = this.state(parent.handle);
         BodyState b = this.state(child.handle);
         ivf.physics.mass.MassProperties whole = parent.aggregate.mass();
         ivf.physics.mass.MassProperties part = child.definition.mass();
         ivf.physics.math.Vec3 partCenter = child.attachmentPosition.add(child.attachmentRotation.rotate(part.center()));
         ivf.physics.math.Vec3 remainingCenter = whole.center()
            .multiply(whole.mass())
            .subtract(partCenter.multiply(part.mass()))
            .multiply(1.0 / (whole.mass() - part.mass()));
         ivf.physics.math.Vec3 velocity = a.pointVelocity(a.worldPoint(remainingCenter));
         requireSpeed(velocity.length(), a.angularVelocity().length());
         requireSpeed(b.linearVelocity().length(), b.angularVelocity().length());

         try (HingeConstraintSettings settings = new HingeConstraintSettings(weld.settings())) {
            RVec3 point = settings.getPoint1();
            ivf.physics.math.Vec3 shift = remainingCenter.subtract(weld.parentCenter());
            settings.setPoint1(point.xx() - shift.x(), point.yy() - shift.y(), point.zz() - shift.z());
            TwoBodyConstraint restored = this.bodies.createConstraint(settings, parent.nativeId, child.nativeId);
            boolean registered = false;

            try {
               child.parent = null;
               parent.attachments.remove(child.handle.id());
               this.rebuildAggregate(parent);
               this.setNativeVelocity(parent, velocity, a.angularVelocity());
               ivf.physics.math.Quat q = b.rotation();
               this.bodies
                  .setPositionAndRotation(
                     child.nativeId, b.position().x(), b.position().y(), b.position().z(), f(q.x()), f(q.y()), f(q.z()), f(q.w()), EActivation.DontActivate
                  );
               this.setNativeVelocity(child, b.linearVelocity(), b.angularVelocity());
               this.nativeEntry(child, true);
               child.asleep = false;
               child.sleepCaptured = false;
               this.regather();
               this.wakes++;
               this.bodies.addBody(child.nativeId, EActivation.Activate);
               this.registerJoint(id, parent, child, restored);
               registered = true;
               this.hingeDefinitions.put(id, weld.definition());
               this.hingesByBody = null;
               this.weldedHinges.remove(id);
               weld.settings().close();
               this.stateRevision++;
               this.publishRigidChange();
            } finally {
               if (!registered) {
                  restored.close();
               }
            }
         }
      }
   }

   private void setNativeVelocity(PhysicsWorld.Entry e, ivf.physics.math.Vec3 velocity, ivf.physics.math.Vec3 omega) {
      requireSpeed(velocity.length(), omega.length());
      this.stir(e);
      if (e.frozen) {
         e.heldStill = velocity.lengthSquared() == 0.0 && omega.lengthSquared() == 0.0;
      }

      this.bodies.setLinearAndAngularVelocity(e.nativeId, f(velocity.x()), f(velocity.y()), f(velocity.z()), f(omega.x()), f(omega.y()), f(omega.z()));
   }

   private void rebuildAggregate(PhysicsWorld.Entry e) {
      ArrayList<ShapeChild> shapes = new ArrayList<>(e.definition.shapes());
      ArrayList<MassElement> material = new ArrayList<>(e.definition.mass().elements());
      LinkedHashMap<String, PhysicsWorld.OwnedLeaf> owners = new LinkedHashMap<>();

      for (PhysicsWorld.Entry child : e.attachments.values()) {
         ivf.physics.math.Vec3 p = child.attachmentPosition;
         ivf.physics.math.Quat q = child.attachmentRotation;

         for (ShapeChild s : child.definition.shapes()) {
            String name = "attached/" + child.handle.id() + "/" + s.elementId();
            shapes.add(new ShapeChild(name, p.add(q.rotate(s.position())), q.multiply(s.rotation()), s.shape()));
            owners.put(name, new PhysicsWorld.OwnedLeaf(child.handle, s.elementId()));
         }

         for (MassElement m : child.definition.mass().elements()) {
            material.add(
               new MassElement("attached/" + child.handle.id() + "/" + m.id(), m.mass(), p.add(q.rotate(m.center())), q.multiply(m.orientation()), m.inertia())
            );
         }
      }

      BodyDefinition aggregate = new BodyDefinition(
         e.handle.id(),
         shapes,
         ivf.physics.mass.MassProperties.from(material),
         e.definition.position(),
         e.definition.rotation(),
         e.definition.linearVelocity(),
         e.definition.angularVelocity(),
         e.definition.friction(),
         e.definition.restitution()
      );
      ArrayList<CuboidCoalescer.Leaf> nativeLeaves = new ArrayList<>();
      if (e.mergeCuboids) {
         LinkedHashMap<BodyHandle, List<ShapeChild>> groups = new LinkedHashMap<>();

         for (ShapeChild shape : shapes) {
            groups.computeIfAbsent(
                  owners.getOrDefault(shape.elementId(), new PhysicsWorld.OwnedLeaf(e.handle, shape.elementId())).body(), k -> new ArrayList<>()
               )
               .add(shape);
         }

         for (List<ShapeChild> group : groups.values()) {
            nativeLeaves.addAll(CuboidCoalescer.compile(group, this.backendOptions.removeCoveredCuboids()));
         }
      } else {
         for (ShapeChild shape : shapes) {
            nativeLeaves.add(new CuboidCoalescer.Leaf(shape, List.of(shape)));
         }
      }

      LinkedHashMap<String, List<ShapeChild>> mergedSources = new LinkedHashMap<>();
      ivf.physics.math.Vec3 delta = aggregate.mass().center().subtract(e.aggregate.mass().center());

      try (StaticCompoundShapeSettings compound = new StaticCompoundShapeSettings()) {
         HashMap<Long, String> elements = new HashMap<>();

         for (CuboidCoalescer.Leaf leaf : nativeLeaves) {
            ShapeChild child = leaf.shape();
            if (leaf.sources().size() > 1) {
               mergedSources.put(child.elementId(), leaf.sources());
            }

            PhysicsWorld.EquivalentBox box = equivalentBox(child.shape());
            ivf.physics.math.Vec3 p = box == null ? child.position() : child.position().add(child.rotation().rotate(box.center()));

            try (Shape shape = shape((ShapeSpec)(box == null ? child.shape() : box.shape()))) {
               compound.addShape(new Vec3(f(p.x()), f(p.y()), f(p.z())), nativeQuat(child.rotation()), shape);
               elements.put(shape.targetVa(), child.elementId());
            }
         }

         try (
            ShapeResult result = compound.create();
            ShapeRefC reference = result.get();
         ) {
            if (result.hasError()) {
               throw new IllegalArgumentException(result.getError());
            }

            ConstShape base = reference.getPtr();
            Vec3 baseCom = base.getCenterOfMass();
            ivf.physics.math.Vec3 center = aggregate.mass().center();

            try (
               OffsetCenterOfMassShape shape = new OffsetCenterOfMassShape(
                  base, f(center.x() - baseCom.getX()), f(center.y() - baseCom.getY()), f(center.z() - baseCom.getZ())
               );
               MassProperties mass = new MassProperties();
               Mat44 tensor = Mat44.sIdentity();
            ) {
               Mat3 i = aggregate.mass().inertia();
               double[][] values = new double[][]{{i.xx(), i.xy(), i.xz()}, {i.yx(), i.yy(), i.yz()}, {i.zx(), i.zy(), i.zz()}};

               for (int r = 0; r < 3; r++) {
                  for (int c = 0; c < 3; c++) {
                     tensor.setElement(r, c, f(values[r][c]));
                  }
               }

               mass.setMass(f(aggregate.mass().mass()));
               mass.setInertia(tensor);
               this.bodies.setShape(e.nativeId, shape, false, EActivation.Activate);
               MotionProperties motion = e.body.getMotionProperties();
               motion.setMassProperties(motion.getAllowedDofs(), mass);
               Vec3 shift = new Vec3(f(delta.x()), f(delta.y()), f(delta.z()));

               for (PhysicsWorld.Joint joint : this.joints.values()) {
                  if (joint.a().equals(e.handle) || joint.b().equals(e.handle)) {
                     joint.constraint().notifyShapeChanged(e.nativeId, shift);
                  }
               }
            }
         }

         e.elements = Map.copyOf(elements);
         e.ownedLeaves = Map.copyOf(owners);
         e.mergedSources = Map.copyOf(mergedSources);
         e.nativeLeafCount = nativeLeaves.size();
         e.subshapeElements.clear();
         e.aggregate = aggregate;
         e.refreshMassData();
      }
   }

   public List<ShapeCastHit> castBox(
      ivf.physics.math.Vec3 center, ivf.physics.math.Vec3 halfExtents, ivf.physics.math.Vec3 displacement, Collection<BodyHandle> targets
   ) {
      this.check();
      if (this.stepping) {
         throw new IllegalStateException("Query during a physics step");
      } else {
         new ShapeSpec.Box(halfExtents);
         Set<Integer> selected = new HashSet<>();
         Set<BodyHandle> selectedLeaves = new HashSet<>();
         boolean movingOnly = true;

         for (BodyHandle handle : targets) {
            PhysicsWorld.Entry e = this.entry(handle);
            selected.add((e.parent == null ? e : e.parent).nativeId);
            selectedLeaves.add(handle);
            movingOnly &= e.definition.dynamic();
         }

         if (selected.isEmpty()) {
            return List.of();
         } else {
            Collection<PhysicsWorld.Entry> candidates = (Collection<PhysicsWorld.Entry>)(movingOnly ? this.movingBodies : this.entries.values());
            List<ShapeCastHit> hits = new ArrayList<>();

            try (
               BoxShape box = new BoxShape(f(halfExtents.x()), f(halfExtents.y()), f(halfExtents.z()), 0.0F);
               RMat44 transform = RMat44.sTranslation(new RVec3(center.x(), center.y(), center.z()));
               RShapeCast cast = new RShapeCast(
                  box, new Vec3(1.0F, 1.0F, 1.0F), transform, new Vec3(f(displacement.x()), f(displacement.y()), f(displacement.z()))
               );
               ShapeCastSettings settings = new ShapeCastSettings();
               AllHitCastShapeCollector collector = new AllHitCastShapeCollector();
               BroadPhaseLayerFilter broad = (BroadPhaseLayerFilter)(movingOnly ? new SpecifiedBroadPhaseLayerFilter(0) : new BroadPhaseLayerFilter());
               ObjectLayerFilter layer = new ObjectLayerFilter();
               IgnoreMultipleBodiesFilter filter = new IgnoreMultipleBodiesFilter();
               ShapeFilter leaves = new ShapeFilter();
            ) {
               settings.setReturnDeepestPoint(true);
               settings.setCollisionTolerance(1.0E-6F);
               settings.setPenetrationTolerance(1.0E-6F);
               settings.setBackFaceModeConvex(EBackFaceMode.CollideWithBackFaces);
               if (selected.size() <= 32) {
                  for (int id : selected) {
                     try (TransformedShape transformed = this.bodies.getTransformedShape(id)) {
                        transformed.castShape(cast, settings, new RVec3(center.x(), center.y(), center.z()), collector, leaves);
                     }
                  }
               } else {
                  int ignored = 0;

                  for (PhysicsWorld.Entry e : candidates) {
                     if (e.parent == null && !selected.contains(e.nativeId)) {
                        ignored++;
                     }
                  }

                  filter.reserve(ignored);

                  for (PhysicsWorld.Entry ex : candidates) {
                     if (ex.parent == null && !selected.contains(ex.nativeId)) {
                        filter.ignoreBody(ex.nativeId);
                     }
                  }

                  this.system
                     .getNarrowPhaseQuery()
                     .castShape(cast, settings, new RVec3(center.x(), center.y(), center.z()), collector, broad, layer, filter, leaves);
               }

               for (ShapeCastResult hit : collector.getHits()) {
                  if (selected.contains(hit.getBodyId2())) {
                     PhysicsWorld.Entry exx = this.nativeEntry(hit.getBodyId2());
                     Vec3 point = hit.getContactPointOn2();
                     ivf.physics.math.Vec3 surfacePoint = center.add(new ivf.physics.math.Vec3(point.getX(), point.getY(), point.getZ()));
                     PhysicsWorld.OwnedLeaf leaf = this.ownedLeaf(exx, hit.getSubShapeId2(), surfacePoint);
                     if (selectedLeaves.contains(leaf.body())) {
                        Vec3 axis = hit.getPenetrationAxis();
                        Vec3 surfaceNormal = exx.body
                           .getWorldSpaceSurfaceNormal(hit.getSubShapeId2(), new RVec3(surfacePoint.x(), surfacePoint.y(), surfacePoint.z()));
                        ivf.physics.math.Vec3 normal = hit.getPenetrationDepth() > 1.0E-5
                           ? new ivf.physics.math.Vec3(-axis.getX(), -axis.getY(), -axis.getZ())
                           : new ivf.physics.math.Vec3(surfaceNormal.getX(), surfaceNormal.getY(), surfaceNormal.getZ());
                        if (!(normal.length() < 1.0E-12)) {
                           hits.add(
                              new ShapeCastHit(
                                 leaf.body(), leaf.element(), hit.getFraction(), normal.normalized(), surfacePoint, Math.max(0.0F, hit.getPenetrationDepth())
                              )
                           );
                        }
                     }
                  }
               }
            }

            hits.sort(
               Comparator.comparingDouble(ShapeCastHit::fraction)
                  .thenComparing(Comparator.comparingDouble(ShapeCastHit::penetrationDepth).reversed())
                  .thenComparing(h -> h.body().id())
                  .thenComparing(ShapeCastHit::elementId)
            );
            return List.copyOf(hits);
         }
      }
   }

   public void addSliceHook(PhysicsWorld.SliceHook hook) {
      this.edit();
      this.sliceHooks.add(Objects.requireNonNull(hook));
      this.own(hook);
   }

   public void removeSliceHook(PhysicsWorld.SliceHook hook) {
      this.edit();
      this.sliceHooks.remove(hook);
      this.hookOwners.remove(hook);
   }

   public void addStepHook(PhysicsWorld.StepHook hook) {
      this.edit();
      this.stepHooks.add(Objects.requireNonNull(hook));
      this.own(hook);
   }

   public void removeStepHook(PhysicsWorld.StepHook hook) {
      this.edit();
      this.stepHooks.remove(hook);
      this.hookOwners.remove(hook);
   }

   private void own(Object hook) {
      if (this.hookTag != null) {
         this.hookOwners.put(hook, this.hookTag);
      }
   }

   public Object tagHooks(Object tag) {
      Object before = this.hookTag;
      this.hookTag = tag;
      return before;
   }

   public void isolateHooks(Object tag) {
      this.edit();
      this.isolatedTag = tag;
   }

   private boolean muted(Object hook) {
      return this.isolatedTag != null && hook != this.compliantHook && this.hookOwners.get(hook) != this.isolatedTag;
   }

   public void setSurfaceSweepLimit(BodyHandle handle, double distance) {
      this.edit();
      if (Double.isFinite(distance) && !(distance <= 0.0)) {
         PhysicsWorld.Entry e = this.entry(handle);
         if (e.definition.dynamic() && e.parent == null) {
            e.surfaceSweepLimit = distance;
         } else {
            throw new IllegalArgumentException("Independent dynamic body required");
         }
      } else {
         throw new IllegalArgumentException("Surface sweep limit");
      }
   }

   public void setAxialSweep(BodyHandle handle) {
      this.edit();
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.definition.dynamic() && e.parent == null) {
         e.axialSweep = true;
      } else {
         throw new IllegalArgumentException("Independent dynamic body required");
      }
   }

   public void setAngularAdvanceLimit(BodyHandle handle, double radians) {
      this.edit();
      if (Double.isFinite(radians) && !(radians <= 0.0)) {
         PhysicsWorld.Entry e = this.entry(handle);
         if (e.definition.dynamic() && e.parent == null) {
            e.angularAdvanceOverride = radians;
         } else {
            throw new IllegalArgumentException("Independent dynamic body required");
         }
      } else {
         throw new IllegalArgumentException("Angular advance limit");
      }
   }

   public void impulseInSlice(BodyHandle handle, ivf.physics.math.Vec3 impulse, ivf.physics.math.Vec3 worldPoint) {
      if (!this.stepping) {
         throw new IllegalStateException("Slice impulses are valid only inside a physics step");
      } else {
         PhysicsWorld.Entry logical = this.entry(handle);
         PhysicsWorld.Entry e = logical.parent == null ? logical : logical.parent;
         if (e.definition.dynamic() && !e.frozen) {
            this.bodies.addImpulse(e.nativeId, f(impulse.x()), f(impulse.y()), f(impulse.z()), worldPoint.x(), worldPoint.y(), worldPoint.z());
            this.stale(e);
         }
      }
   }

   private void stale(PhysicsWorld.Entry e) {
      if (!LOCAL_STATES) {
         this.stateRevision++;
      } else {
         e.capturedRevision = -1L;

         for (PhysicsWorld.Entry part : e.attachments.values()) {
            part.capturedRevision = -1L;
         }
      }
   }

   public void readStates() {
      this.check();
      if (!this.stepping && LOCAL_STATES) {
         this.gatherLive();
         this.prefetchStates();
      }
   }

   public void setBodyFriction(BodyHandle handle, double friction) {
      this.check();
      if (Double.isFinite(friction) && !(friction < 0.0)) {
         PhysicsWorld.Entry logical = this.entry(handle);
         PhysicsWorld.Entry e = logical.parent == null ? logical : logical.parent;
         if (!e.definition.dynamic()) {
            throw new IllegalArgumentException("Static friction is fixed by its definition");
         } else {
            this.bodies.setFriction(e.nativeId, f(friction));
         }
      } else {
         throw new IllegalArgumentException("Friction");
      }
   }

   public ivf.physics.math.Vec3 appliedTorque(BodyHandle handle) {
      PhysicsWorld.Entry logical = this.entry(handle);
      PhysicsWorld.Entry e = logical.parent == null ? logical : logical.parent;
      return new ivf.physics.math.Vec3(e.tx, e.ty, e.tz);
   }

   public void addGenerator(ForceGenerator generator) {
      this.edit();
      this.generators.add(Objects.requireNonNull(generator));
      this.own(generator);
   }

   public void removeGenerator(ForceGenerator generator) {
      this.edit();
      this.generators.remove(generator);
      this.hookOwners.remove(generator);
   }

   public void addForce(BodyHandle handle, ivf.physics.math.Vec3 force) {
      this.load(new PhysicsWorld.Load(handle, force, null, false));
   }

   public void addForceAtPoint(BodyHandle handle, ivf.physics.math.Vec3 force, ivf.physics.math.Vec3 worldPoint) {
      this.load(new PhysicsWorld.Load(handle, force, Objects.requireNonNull(worldPoint), false));
   }

   public void addTorque(BodyHandle handle, ivf.physics.math.Vec3 torque) {
      this.load(new PhysicsWorld.Load(handle, torque, null, true));
   }

   public void addInnerForceAtPoint(BodyHandle handle, ivf.physics.math.Vec3 force, ivf.physics.math.Vec3 worldPoint) {
      if (!this.stepping) {
         throw new IllegalStateException("Inner forces are valid only inside a physics step");
      } else {
         PhysicsWorld.Entry logical = this.entry(handle);
         PhysicsWorld.Entry e = logical.parent == null ? logical : logical.parent;
         if (e.definition.dynamic() && !e.frozen && !e.asleep) {
            e.body.addForce(f(force.x()), f(force.y()), f(force.z()), worldPoint.x(), worldPoint.y(), worldPoint.z());
            ivf.physics.math.Vec3 arm = worldPoint.subtract(this.state(e.handle).worldPoint(e.aggregate.mass().center()));
            e.fx = e.fx + force.x();
            e.fy = e.fy + force.y();
            e.fz = e.fz + force.z();
            e.tx = e.tx + (arm.y() * force.z() - arm.z() * force.y());
            e.ty = e.ty + (arm.z() * force.x() - arm.x() * force.z());
            e.tz = e.tz + (arm.x() * force.y() - arm.y() * force.x());
         }
      }
   }

   private void load(PhysicsWorld.Load load) {
      this.entry(load.body());
      Objects.requireNonNull(load.value());
      if (this.stepping) {
         this.apply(load);
      } else {
         this.loads.add(load);
      }
   }

   private void apply(PhysicsWorld.Load load) {
      PhysicsWorld.Entry logical = this.entry(load.body());
      if (logical.definition.dynamic()) {
         PhysicsWorld.Entry e = logical.parent == null ? logical : logical.parent;
         if (!e.frozen) {
            ivf.physics.math.Vec3 v = load.value();
            if (load.torque()) {
               this.bodies.addTorque(e.nativeId, f(v.x()), f(v.y()), f(v.z()));
               e.tx = e.tx + v.x();
               e.ty = e.ty + v.y();
               e.tz = e.tz + v.z();
            } else {
               ivf.physics.math.Vec3 point = load.point();
               if (point == null && e.attachments.isEmpty() && logical.parent == null) {
                  this.bodies.addForce(e.nativeId, f(v.x()), f(v.y()), f(v.z()));
                  e.fx = e.fx + v.x();
                  e.fy = e.fy + v.y();
                  e.fz = e.fz + v.z();
               } else {
                  if (point == null) {
                     point = this.state(logical.handle).centerOfMass();
                  }

                  this.bodies.addForce(e.nativeId, f(v.x()), f(v.y()), f(v.z()), point.x(), point.y(), point.z());
                  BodyState root = this.state(e.handle);
                  ivf.physics.math.Vec3 arm = point.subtract(root.worldPoint(e.aggregate.mass().center()));
                  e.fx = e.fx + v.x();
                  e.fy = e.fy + v.y();
                  e.fz = e.fz + v.z();
                  e.tx = e.tx + (arm.y() * v.z() - arm.z() * v.y());
                  e.ty = e.ty + (arm.z() * v.x() - arm.x() * v.z());
                  e.tz = e.tz + (arm.x() * v.y() - arm.y() * v.x());
               }
            }
         }
      }
   }

   public void addImpulse(BodyHandle handle, ivf.physics.math.Vec3 impulse, ivf.physics.math.Vec3 worldPoint) {
      this.edit();
      PhysicsWorld.Entry e = this.entry(handle);
      if (!e.definition.dynamic()) {
         throw new IllegalArgumentException("Static impulse target");
      } else {
         if (e.parent != null) {
            e = e.parent;
         }

         if (e.frozen) {
            this.holdImpulse(handle, impulse, Objects.requireNonNull(worldPoint));
         } else {
            this.bodies.addImpulse(e.nativeId, f(impulse.x()), f(impulse.y()), f(impulse.z()), worldPoint.x(), worldPoint.y(), worldPoint.z());
            this.stale(e);
         }
      }
   }

   public void addAngularImpulse(BodyHandle handle, ivf.physics.math.Vec3 impulse) {
      this.edit();
      PhysicsWorld.Entry e = this.entry(handle);
      if (!e.definition.dynamic()) {
         throw new IllegalArgumentException("Static impulse target");
      } else {
         if (e.parent != null) {
            e = e.parent;
         }

         if (e.frozen) {
            this.holdImpulse(handle, impulse, null);
         } else {
            this.bodies.addAngularImpulse(e.nativeId, f(impulse.x()), f(impulse.y()), f(impulse.z()));
            this.stale(e);
         }
      }
   }

   public void addHinge(HingeDefinition d) {
      this.addHinge(d, 0.0);
   }

   private void addHinge(HingeDefinition d, double initialAngle) {
      this.edit();
      PhysicsWorld.Entry a = this.entry(d.bodyA());
      PhysicsWorld.Entry b = this.entry(d.bodyB());
      BodyState sa = this.state(d.bodyA());
      BodyState sb = this.state(d.bodyB());
      ivf.physics.math.Vec3 pa = sa.worldPoint(d.anchorA());
      ivf.physics.math.Vec3 pb = sb.worldPoint(d.anchorB());
      ivf.physics.math.Vec3 axis = sa.rotation().rotate(d.axisA()).normalized();
      if (!(pa.subtract(pb).length() > 0.001) && !(axis.dot(sb.rotation().rotate(d.axisB())) < 0.9999)) {
         ivf.physics.math.Vec3 normal = axis.cross(Math.abs(axis.dot(ivf.physics.math.Vec3.Y)) < 0.9 ? ivf.physics.math.Vec3.Y : ivf.physics.math.Vec3.X)
            .normalized();

         try (HingeConstraintSettings settings = new HingeConstraintSettings()) {
            settings.setSpace(EConstraintSpace.WorldSpace);
            settings.setPoint1(pa.x(), pa.y(), pa.z());
            settings.setPoint2(pb.x(), pb.y(), pb.z());
            settings.setHingeAxis1(f(axis.x()), f(axis.y()), f(axis.z()));
            settings.setHingeAxis2(f(axis.x()), f(axis.y()), f(axis.z()));
            ivf.physics.math.Vec3 normal2 = ivf.physics.math.Quat.axisAngle(axis, initialAngle).rotate(normal);
            settings.setNormalAxis1(f(normal.x()), f(normal.y()), f(normal.z()));
            settings.setNormalAxis2(f(normal2.x()), f(normal2.y()), f(normal2.z()));
            settings.setLimitsMin(f(d.minAngle()));
            settings.setLimitsMax(f(d.maxAngle()));
            settings.setMaxFrictionTorque(f(d.frictionTorque()));
            this.registerJoint(d.id(), a, b, this.bodies.createConstraint(settings, a.nativeId, b.nativeId));
            this.hingeDefinitions.put(d.id(), d);
            this.hingesByBody = null;
         }
      } else {
         throw new IllegalArgumentException("Misaligned hinge: " + d.id());
      }
   }

   public void addSuspension(SuspensionDefinition d) {
      this.addSuspension(d, false);
   }

   public HingeDefinition addSteeredSuspension(SuspensionDefinition d, double maximumAngle) {
      this.edit();
      if (Double.isFinite(maximumAngle) && !(maximumAngle <= 0.0) && !(maximumAngle >= Math.PI / 2)) {
         PhysicsWorld.Entry a = this.entry(d.chassis());
         PhysicsWorld.Entry b = this.entry(d.wheel());
         BodyState sa = this.state(d.chassis());
         BodyState sb = this.state(d.wheel());
         ivf.physics.math.Vec3 pa = sa.worldPoint(d.chassisAnchor());
         ivf.physics.math.Vec3 pb = sb.worldPoint(d.wheelAnchor());
         if (pa.subtract(pb).length() > 0.001) {
            throw new IllegalArgumentException("Suspension anchors must initially coincide");
         } else {
            ivf.physics.math.Vec3 x = sa.rotation().rotate(ivf.physics.math.Vec3.X);
            ivf.physics.math.Vec3 y = sa.rotation().rotate(ivf.physics.math.Vec3.Y);

            try (SixDofConstraintSettings settings = new SixDofConstraintSettings()) {
               settings.setSpace(EConstraintSpace.WorldSpace);
               settings.setPosition1(pa.x(), pa.y(), pa.z());
               settings.setPosition2(pb.x(), pb.y(), pb.z());
               settings.setAxisX1(f(x.x()), f(x.y()), f(x.z()));
               settings.setAxisX2(f(x.x()), f(x.y()), f(x.z()));
               settings.setAxisY1(f(y.x()), f(y.y()), f(y.z()));
               settings.setAxisY2(f(y.x()), f(y.y()), f(y.z()));

               for (EAxis axis : List.of(EAxis.TranslationX, EAxis.TranslationY, EAxis.TranslationZ, EAxis.RotationX, EAxis.RotationY, EAxis.RotationZ)) {
                  settings.makeFixedAxis(axis);
               }

               settings.setLimitedAxis(EAxis.TranslationY, f(d.minTravel()), f(d.maxTravel()));
               settings.setLimitedAxis(EAxis.RotationY, f(-maximumAngle), f(maximumAngle));
               this.registerJoint(d.id(), a, b, this.bodies.createConstraint(settings, a.nativeId, b.nativeId));
            }

            HingeDefinition var17 = new HingeDefinition(
               d.id(),
               d.chassis(),
               d.wheel(),
               d.chassisAnchor(),
               d.wheelAnchor(),
               ivf.physics.math.Vec3.Y,
               ivf.physics.math.Vec3.Y,
               -maximumAngle,
               maximumAngle,
               0.0
            );
            this.hingeDefinitions.put(d.id(), var17);
            this.hingesByBody = null;
            this.steeredSuspensions.add(d.id());
            return var17;
         }
      } else {
         throw new IllegalArgumentException("Steered suspension angle");
      }
   }

   public void addSuspensionGuide(SuspensionDefinition d) {
      this.addSuspension(d, true);
   }

   private void addSuspension(SuspensionDefinition d, boolean guide) {
      this.edit();
      PhysicsWorld.Entry a = this.entry(d.chassis());
      PhysicsWorld.Entry b = this.entry(d.wheel());
      BodyState sa = this.state(d.chassis());
      BodyState sb = this.state(d.wheel());
      ivf.physics.math.Vec3 pa = sa.worldPoint(d.chassisAnchor());
      ivf.physics.math.Vec3 pb = sb.worldPoint(d.wheelAnchor());
      if (pa.subtract(pb).length() > 0.001) {
         throw new IllegalArgumentException("Suspension anchors must initially coincide");
      } else {
         ivf.physics.math.Vec3 x = sa.rotation().rotate(ivf.physics.math.Vec3.X);
         ivf.physics.math.Vec3 y = sa.rotation().rotate(ivf.physics.math.Vec3.Y);

         try (SixDofConstraintSettings settings = new SixDofConstraintSettings()) {
            settings.setSpace(EConstraintSpace.WorldSpace);
            settings.setPosition1(pa.x(), pa.y(), pa.z());
            settings.setPosition2(pb.x(), pb.y(), pb.z());
            settings.setAxisX1(f(x.x()), f(x.y()), f(x.z()));
            settings.setAxisX2(f(x.x()), f(x.y()), f(x.z()));
            settings.setAxisY1(f(y.x()), f(y.y()), f(y.z()));
            settings.setAxisY2(f(y.x()), f(y.y()), f(y.z()));

            for (EAxis axis : List.of(EAxis.TranslationX, EAxis.TranslationY, EAxis.TranslationZ, EAxis.RotationX, EAxis.RotationY, EAxis.RotationZ)) {
               settings.makeFixedAxis(axis);
            }

            settings.setLimitedAxis(EAxis.TranslationY, f(d.minTravel()), f(d.maxTravel()));
            settings.makeFreeAxis(EAxis.RotationX);
            if (guide) {
               settings.makeFreeAxis(EAxis.RotationY);
               settings.makeFreeAxis(EAxis.RotationZ);
            }

            this.registerJoint(d.id(), a, b, this.bodies.createConstraint(settings, a.nativeId, b.nativeId));
         }
      }
   }

   public void addPointJoint(String id, BodyHandle bodyA, BodyHandle bodyB, ivf.physics.math.Vec3 worldPoint) {
      this.edit();
      PhysicsWorld.Entry a = this.entry(bodyA);
      PhysicsWorld.Entry b = this.entry(bodyB);

      try (PointConstraintSettings settings = new PointConstraintSettings()) {
         settings.setSpace(EConstraintSpace.WorldSpace);
         settings.setPoint1(worldPoint.x(), worldPoint.y(), worldPoint.z());
         settings.setPoint2(worldPoint.x(), worldPoint.y(), worldPoint.z());
         this.registerJoint(id, a, b, this.bodies.createConstraint(settings, a.nativeId, b.nativeId));
      }
   }

   public void addRope(
      String id,
      BodyHandle bodyA,
      ivf.physics.math.Vec3 localA,
      BodyHandle bodyB,
      ivf.physics.math.Vec3 localB,
      double length,
      double frequency,
      double damping
   ) {
      this.edit();
      PhysicsWorld.Entry a = this.entry(bodyA);
      PhysicsWorld.Entry b = this.entry(bodyB);
      if (a.parent == null && b.parent == null && length > 0.0 && frequency >= 0.0 && damping >= 0.0) {
         ivf.physics.math.Vec3 pa = this.state(bodyA).worldPoint(localA);
         ivf.physics.math.Vec3 pb = this.state(bodyB).worldPoint(localB);

         try (DistanceConstraintSettings settings = new DistanceConstraintSettings()) {
            settings.setSpace(EConstraintSpace.WorldSpace);
            settings.setPoint1(pa.x(), pa.y(), pa.z());
            settings.setPoint2(pb.x(), pb.y(), pb.z());
            settings.setMinDistance(0.0F);
            settings.setMaxDistance(f(length));

            try (SpringSettings spring = settings.getLimitsSpringSettings()) {
               spring.setFrequency(f(frequency));
               spring.setDamping(f(damping));
            }

            this.registerJoint(id, a, b, this.bodies.createConstraint(settings, a.nativeId, b.nativeId));
         }

         this.wake(a);
         this.wake(b);
      } else {
         throw new IllegalArgumentException("Rope " + id);
      }
   }

   public boolean hasJoint(String id) {
      this.check();
      return this.joints.containsKey(id) || this.weldedHinges.containsKey(id);
   }

   public void addSlider(SliderDefinition d) {
      this.edit();
      PhysicsWorld.Entry a = this.entry(d.bodyA());
      PhysicsWorld.Entry b = this.entry(d.bodyB());
      BodyState sa = this.state(d.bodyA());
      BodyState sb = this.state(d.bodyB());
      ivf.physics.math.Vec3 pa = sa.worldPoint(d.anchorA());
      ivf.physics.math.Vec3 pb = sb.worldPoint(d.anchorB());
      ivf.physics.math.Vec3 axis = sa.rotation().rotate(d.axisA());
      if (!(pa.subtract(pb).length() > 0.001) && !(axis.dot(sb.rotation().rotate(d.axisB())) < 0.9999)) {
         ivf.physics.math.Vec3 normal = axis.cross(Math.abs(axis.dot(ivf.physics.math.Vec3.Y)) < 0.9 ? ivf.physics.math.Vec3.Y : ivf.physics.math.Vec3.X)
            .normalized();

         try (SliderConstraintSettings settings = new SliderConstraintSettings()) {
            settings.setSpace(EConstraintSpace.WorldSpace);
            settings.setAutoDetectPoint(false);
            settings.setPoint1(pa.x(), pa.y(), pa.z());
            settings.setPoint2(pb.x(), pb.y(), pb.z());
            settings.setSliderAxis1(f(axis.x()), f(axis.y()), f(axis.z()));
            settings.setSliderAxis2(f(axis.x()), f(axis.y()), f(axis.z()));
            settings.setNormalAxis1(f(normal.x()), f(normal.y()), f(normal.z()));
            settings.setNormalAxis2(f(normal.x()), f(normal.y()), f(normal.z()));
            settings.setLimitsMin(f(d.minTravel()));
            settings.setLimitsMax(f(d.maxTravel()));
            this.registerJoint(d.id(), a, b, this.bodies.createConstraint(settings, a.nativeId, b.nativeId));
            this.rotationLockingJoints.add(d.id());
            this.lockedWith = null;
         }
      } else {
         throw new IllegalArgumentException("Misaligned slider: " + d.id());
      }
   }

   private void registerJoint(String id, PhysicsWorld.Entry a, PhysicsWorld.Entry b, TwoBodyConstraint constraint) {
      if (this.joints.containsKey(id)) {
         constraint.close();
         throw new IllegalArgumentException("Duplicate joint: " + id);
      } else {
         this.system.addConstraint(constraint);
         this.joints.put(id, new PhysicsWorld.Joint(constraint, a, b));
         this.lockedWith = null;
         a.joints++;
         b.joints++;
      }
   }

   public void addCompliantJoint(CompliantJointDefinition d) {
      this.edit();
      PhysicsWorld.Entry a = this.entry(d.bodyA());
      PhysicsWorld.Entry b = this.entry(d.bodyB());
      if (a.parent == null && b.parent == null && b.definition.dynamic()) {
         ivf.physics.math.Vec3 p = d.worldAnchor();
         ivf.physics.math.Vec3 x = d.axisX();
         ivf.physics.math.Vec3 y = d.axisY();

         try (SixDofConstraintSettings settings = new SixDofConstraintSettings()) {
            settings.setSpace(EConstraintSpace.WorldSpace);
            settings.setPosition1(p.x(), p.y(), p.z());
            settings.setPosition2(p.x(), p.y(), p.z());
            settings.setAxisX1(f(x.x()), f(x.y()), f(x.z()));
            settings.setAxisX2(f(x.x()), f(x.y()), f(x.z()));
            settings.setAxisY1(f(y.x()), f(y.y()), f(y.z()));
            settings.setAxisY2(f(y.x()), f(y.y()), f(y.z()));

            for (EAxis axis : List.of(EAxis.TranslationX, EAxis.TranslationY, EAxis.TranslationZ)) {
               settings.makeFixedAxis(axis);
            }

            for (EAxis axis : COMPLIANT_AXES) {
               settings.makeFreeAxis(axis);
            }

            this.registerJoint(d.id(), a, b, this.bodies.createConstraint(settings, a.nativeId, b.nativeId));
         }

         SixDofConstraint var15 = (SixDofConstraint)this.joints.get(d.id()).constraint();
         PhysicsWorld.CompliantSpring var17 = new PhysicsWorld.CompliantSpring(
            d.id(),
            var15,
            new double[]{d.stiffness().x(), d.stiffness().y(), d.stiffness().z()},
            new double[]{d.damping().x(), d.damping().y(), d.damping().z()}
         );

         for (int var19 = 0; var19 < 3; var19++) {
            MotorSettings motor = var15.getMotorSettings(COMPLIANT_AXES[var19]);
            var17.springs[var19] = motor.getSpringSettings();
            var17.springs[var19].setMode(ESpringMode.StiffnessAndDamping);
            var17.springs[var19].setStiffness(f(var17.k[var19]));
            motor.setTorqueLimit(1.0E12F);
         }

         var17.retune(this.config.fixedStep());
         var15.setTargetOrientationCs(0.0F, 0.0F, 0.0F, 1.0F);

         for (EAxis axis : COMPLIANT_AXES) {
            var15.setMotorState(axis, EMotorState.Position);
         }

         this.compliantJoints.put(d.id(), d);
         this.compliantSprings.add(var17);
         if (!this.sliceHooks.contains(this.compliantHook)) {
            this.addSliceHook(this.compliantHook);
         }
      } else {
         throw new IllegalArgumentException("Compliant joint needs independent bodies: " + d.id());
      }
   }

   public void compliantRotation(String id, double[] out) {
      this.check();
      PhysicsWorld.Joint joint = this.joints.get(id);
      if (joint != null && this.compliantJoints.containsKey(id)) {
         ((SixDofConstraint)joint.constraint()).getRotationInConstraintSpace(this.compliantRotation);
         Quat q = this.compliantRotation;
         double w = q.getW();
         double s = w < 0.0 ? -1.0 : 1.0;
         double sin = Math.sqrt(q.getX() * q.getX() + q.getY() * q.getY() + q.getZ() * q.getZ());
         double scale = sin < 1.0E-12 ? 2.0 * s : 2.0 * Math.atan2(sin, Math.abs(w)) / sin * s;
         out[0] = q.getX() * scale;
         out[1] = q.getY() * scale;
         out[2] = q.getZ() * scale;
      } else {
         throw new IllegalArgumentException("Unknown compliant joint: " + id);
      }
   }

   public boolean hasCompliantJoint(String id) {
      this.check();
      return this.compliantJoints.containsKey(id) && this.joints.containsKey(id);
   }

   public void breakCompliantJoint(String id) {
      this.breakCompliantJoint(id, true);
   }

   public void breakCompliantJoint(String id, boolean release) {
      this.edit();
      CompliantJointDefinition d = this.compliantJoints.remove(id);
      if (d == null) {
         throw new IllegalArgumentException("Unknown compliant joint: " + id);
      } else {
         this.compliantSprings.removeIf(s -> s.id.equals(id));
         this.removeJoint(id);
         PhysicsWorld.Entry b = this.entry(d.bodyB());
         if (release && b.assemblyGroup != 0) {
            this.releaseAssemblyMember(d.bodyB());
         }
      }
   }

   public void forceAndTorqueInSlice(BodyHandle handle, double fx, double fy, double fz, double tx, double ty, double tz) {
      if (!this.stepping) {
         throw new IllegalStateException("Slice forces are valid only inside a physics step");
      } else {
         PhysicsWorld.Entry logical = this.entry(handle);
         PhysicsWorld.Entry e = logical.parent == null ? logical : logical.parent;
         if (e.definition.dynamic() && !e.frozen) {
            this.bodies.addForce(e.nativeId, f(fx), f(fy), f(fz));
            this.bodies.addTorque(e.nativeId, f(tx), f(ty), f(tz));
            e.fx += fx;
            e.fy += fy;
            e.fz += fz;
            e.tx += tx;
            e.ty += ty;
            e.tz += tz;
         }
      }
   }

   public void setSuspensionBrake(String id, double maximumTorque) {
      this.edit();
      if (Double.isFinite(maximumTorque) && !(maximumTorque < 0.0)) {
         PhysicsWorld.Joint joint = this.joints.get(id);
         if (joint != null && joint.constraint() instanceof SixDofConstraint suspension) {
            suspension.setMaxFriction(EAxis.RotationX, f(maximumTorque));
            this.wake(this.entries.get(joint.a().id()));
            this.wake(this.entries.get(joint.b().id()));
         } else {
            throw new IllegalArgumentException("Unknown suspension: " + id);
         }
      } else {
         throw new IllegalArgumentException("Brake torque");
      }
   }

   public void setSuspensionSpring(String id, double restOffset, double stiffness, double damping) {
      this.edit();
      if (Double.isFinite(restOffset) && Double.isFinite(stiffness) && !(stiffness <= 0.0) && Double.isFinite(damping) && !(damping < 0.0)) {
         PhysicsWorld.Joint joint = this.joints.get(id);
         if (joint == null) {
            throw new IllegalArgumentException("Unknown suspension: " + id);
         } else {
            float target = f(restOffset);
            float k = f(stiffness);
            float c = f(damping);
            if (joint.constraint() instanceof SixDofConstraint suspension) {
               if (target < suspension.getLimitsMin(EAxis.TranslationY) || target > suspension.getLimitsMax(EAxis.TranslationY)) {
                  throw new IllegalArgumentException("Suspension spring outside travel");
               }

               try (
                  MotorSettings motor = suspension.getMotorSettings(EAxis.TranslationY);
                  SpringSettings spring = motor.getSpringSettings();
               ) {
                  spring.setMode(ESpringMode.StiffnessAndDamping);
                  spring.setStiffness(k);
                  spring.setDamping(c);
                  motor.setForceLimit(1.0E8F);
               }

               suspension.setTargetPositionCs(0.0F, target, 0.0F);
               suspension.setMotorState(EAxis.TranslationY, EMotorState.Position);
            } else {
               if (!(joint.constraint() instanceof SliderConstraint slider)) {
                  throw new IllegalArgumentException("Unknown suspension: " + id);
               }

               if (target < slider.getLimitsMin() || target > slider.getLimitsMax()) {
                  throw new IllegalArgumentException("Suspension spring outside travel");
               }

               try (
                  MotorSettings motor = slider.getMotorSettings();
                  SpringSettings spring = motor.getSpringSettings();
               ) {
                  spring.setMode(ESpringMode.StiffnessAndDamping);
                  spring.setStiffness(k);
                  spring.setDamping(c);
                  motor.setForceLimit(1.0E8F);
               }

               slider.setTargetPosition(target);
               slider.setMotorState(EMotorState.Position);
            }
         }
      } else {
         throw new IllegalArgumentException("Suspension spring");
      }
   }

   public double hingeAngle(String id) {
      this.check();
      PhysicsWorld.WeldedHinge welded = this.weldedHinges.get(id);
      if (welded != null) {
         return welded.angle();
      } else {
         PhysicsWorld.Joint joint = this.joints.get(id);
         if (LOCAL_STATES && joint != null && joint.bodyA.parent == null && joint.bodyB.parent == null && still(joint.bodyA) && still(joint.bodyB)) {
            BodyState a = joint.bodyA.capturedState;
            BodyState b = joint.bodyB.capturedState;
            if (joint.readA != a || joint.readB != b) {
               joint.angle = this.readHingeAngle(id);
               joint.readA = a;
               joint.readB = b;
            }

            return joint.angle;
         } else {
            return this.readHingeAngle(id);
         }
      }
   }

   private double readHingeAngle(String id) {
      if (this.steeredSuspensions.contains(id)) {
         Quat q = this.steeringRotation;
         ((SixDofConstraint)this.joints.get(id).constraint()).getRotationInConstraintSpace(q);
         return Math.IEEEremainder(2.0 * Math.atan2(q.getY(), q.getW()), Math.PI * 2);
      } else {
         return this.hinge(id).getCurrentAngle();
      }
   }

   public void setHingeLimits(String id, double minimum, double maximum) {
      this.edit();
      if (Double.isFinite(minimum) && Double.isFinite(maximum) && !(minimum < -Math.PI) && !(maximum > Math.PI) && !(minimum > maximum)) {
         this.hinge(id).setLimits(f(minimum), f(maximum));
         if (this.hingeServos.containsKey(id)) {
            this.revalidateServoTravel.add(id);
         }

         this.wakeJoint(id);
      } else {
         throw new IllegalArgumentException("Hinge limits");
      }
   }

   public void setHingeBrake(String id, double maximumTorque) {
      this.edit();
      if (Double.isFinite(maximumTorque) && !(maximumTorque < 0.0)) {
         this.hinge(id).setMaxFrictionTorque(f(maximumTorque));
         this.wakeJoint(id);
      } else {
         throw new IllegalArgumentException("Brake torque");
      }
   }

   private HingeConstraint hinge(String id) {
      PhysicsWorld.Joint joint = this.joints.get(id);
      if (joint != null && joint.constraint() instanceof HingeConstraint hinge) {
         return hinge;
      } else {
         throw new IllegalArgumentException("Unknown hinge: " + id);
      }
   }

   public void setHingeServo(HingeServo servo) {
      this.edit();
      Objects.requireNonNull(servo);
      PhysicsWorld.Servo installed = this.hingeServos.get(servo.hinge().id());
      if (installed != null && servo.equals(installed.command) && !this.revalidateServoTravel.contains(servo.hinge().id())) {
         HingeDefinition d = servo.hinge();
         if (!restingBody(installed.a) || !restingBody(installed.b) || !this.servoAwakeTarget.containsKey(d.id())) {
            this.servoAwakeTarget.put(d.id(), servo.targetAngle());
         }
      } else {
         HingeDefinition d = servo.hinge();
         PhysicsWorld.Joint joint = this.joints.get(d.id());
         boolean combined = this.steeredSuspensions.contains(d.id());
         if (!combined) {
            this.hinge(d.id());
         }

         this.entry(d.bodyA());
         this.entry(d.bodyB());
         if (joint.a().equals(d.bodyA()) && joint.b().equals(d.bodyB()) && d.equals(this.hingeDefinitions.get(d.id()))) {
            HingeServoSettings s = servo.settings();
            float stiffness = f(s.stiffness());
            float damping = f(s.damping());
            float limit = f(s.maximumTorque());
            float target = f(servo.targetAngle());
            float minimum = combined ? f(d.minAngle()) : this.hinge(d.id()).getLimitsMin();
            float maximum = combined ? f(d.maxAngle()) : this.hinge(d.id()).getLimitsMax();
            if (!(target < minimum) && !(target > maximum)) {
               this.revalidateServoTravel.remove(d.id());
               HingeServo previousServo = installed == null ? null : installed.command;
               if (previousServo == null || !previousServo.settings().equals(s)) {
                  try (
                     MotorSettings settings = combined
                        ? ((SixDofConstraint)joint.constraint()).getMotorSettings(EAxis.RotationY)
                        : this.hinge(d.id()).getMotorSettings();
                     SpringSettings spring = settings.getSpringSettings();
                  ) {
                     spring.setMode(ESpringMode.StiffnessAndDamping);
                     spring.setStiffness(stiffness);
                     spring.setDamping(damping);
                     settings.setTorqueLimit(limit);
                  }

                  if (combined) {
                     ((SixDofConstraint)joint.constraint()).setMotorState(EAxis.RotationY, EMotorState.Position);
                  } else {
                     this.hinge(d.id()).setMotorState(EMotorState.Position);
                  }
               }

               if (previousServo == null || previousServo.targetAngle() != servo.targetAngle()) {
                  if (combined) {
                     ((SixDofConstraint)joint.constraint()).setTargetOrientationCs(0.0F, f(Math.sin(target / 2.0F)), 0.0F, f(Math.cos(target / 2.0F)));
                  } else {
                     this.hinge(d.id()).setTargetAngle(target);
                  }
               }

               PhysicsWorld.Entry servoA = this.entry(d.bodyA());
               PhysicsWorld.Entry servoB = this.entry(d.bodyB());
               Double awakeTarget = this.servoAwakeTarget.get(d.id());
               boolean islandAsleep = restingBody(servoA) && restingBody(servoB);
               if (previousServo != null
                  && previousServo.settings().equals(s)
                  && (!islandAsleep || awakeTarget == null || !(Math.abs(servo.targetAngle() - awakeTarget) > 0.001))) {
                  if (!islandAsleep || awakeTarget == null) {
                     this.servoAwakeTarget.put(d.id(), servo.targetAngle());
                  }
               } else {
                  this.wake(servoA);
                  this.wake(servoB);
                  this.servoAwakeTarget.put(d.id(), servo.targetAngle());
               }

               if (installed == null) {
                  this.hingeServos.put(d.id(), new PhysicsWorld.Servo(servo, servoA, servoB));
                  this.liveServos = null;
               } else {
                  installed.command = servo;
               }

               if (previousServo == null || previousServo.settings().maximumTorque() != s.maximumTorque()) {
                  if (previousServo != null) {
                     this.servoBudget(previousServo, -1);
                  }

                  this.servoBudget(servo, 1);
               }
            } else {
               throw new IllegalArgumentException("Servo outside native hinge travel");
            }
         } else {
            throw new IllegalArgumentException("Servo does not match hinge: " + d.id());
         }
      }
   }

   public void disableHingeServo(String id) {
      this.edit();
      if (this.steeredSuspensions.contains(id)) {
         ((SixDofConstraint)this.joints.get(id).constraint()).setMotorState(EAxis.RotationY, EMotorState.Off);
      } else {
         this.hinge(id).setMotorState(EMotorState.Off);
      }

      PhysicsWorld.Servo old = this.hingeServos.remove(id);
      if (old != null) {
         this.liveServos = null;
         this.servoBudget(old.command, -1);
      }

      this.revalidateServoTravel.remove(id);
      this.servoAwakeTarget.remove(id);
   }

   private void wakeJoint(String id) {
      PhysicsWorld.Joint joint = this.joints.get(id);
      if (joint != null) {
         this.wake(this.entries.get(joint.a().id()));
         this.wake(this.entries.get(joint.b().id()));
      }
   }

   private static boolean restingBody(PhysicsWorld.Entry logical) {
      PhysicsWorld.Entry e = logical.parent == null ? logical : logical.parent;
      return !e.definition.dynamic() || e.asleep;
   }

   private void wake(PhysicsWorld.Entry logical) {
      if (logical != null) {
         PhysicsWorld.Entry e = logical.parent == null ? logical : logical.parent;
         if (e.definition.dynamic() && !e.frozen && e.asleep) {
            this.bodies.activateBody(e.nativeId);
         }
      }
   }

   public boolean sleeping(BodyHandle handle) {
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent != null) {
         e = e.parent;
      }

      return e.definition.dynamic() && e.asleep;
   }

   public void sleep(Collection<BodyHandle> handles) {
      this.edit();

      for (BodyHandle handle : handles) {
         PhysicsWorld.Entry e = this.entry(handle);
         if (e.parent == null && e.definition.dynamic() && !e.frozen && !e.asleep) {
            this.bodies.deactivateBody(e.nativeId);
            e.clearAccumulated();
         }
      }

      this.stateRevision++;
   }

   public void activate(Collection<BodyHandle> handles) {
      this.check();

      for (BodyHandle handle : handles) {
         this.wake(this.entry(handle));
      }
   }

   public void wakeRegion(ivf.physics.math.Vec3 minimum, ivf.physics.math.Vec3 maximum) {
      this.check();
      if (this.stepping) {
         throw new IllegalStateException("Wake during a physics step");
      } else {
         double margin = 0.05
            + 4.0F
               * Math.max(
                  Math.max(Math.ulp((float)Math.abs(minimum.x())), Math.ulp((float)Math.abs(maximum.x()))),
                  Math.max(
                     Math.max(Math.ulp((float)Math.abs(minimum.y())), Math.ulp((float)Math.abs(maximum.y()))),
                     Math.max(Math.ulp((float)Math.abs(minimum.z())), Math.ulp((float)Math.abs(maximum.z())))
                  )
               );

         try (
            AaBox box = new AaBox(
               new Vec3(f(minimum.x() - margin), f(minimum.y() - margin), f(minimum.z() - margin)),
               new Vec3(f(maximum.x() + margin), f(maximum.y() + margin), f(maximum.z() + margin))
            );
            SpecifiedBroadPhaseLayerFilter broad = new SpecifiedBroadPhaseLayerFilter(0);
            SpecifiedObjectLayerFilter layer = new SpecifiedObjectLayerFilter(0);
         ) {
            this.bodies.activateBodiesInAaBox(box, broad, layer);
         }
      }
   }

   public PhysicsWorld.GroundProbe groundProbe() {
      this.edit();
      return new PhysicsWorld.GroundProbe();
   }

   public void setContinuousCollision(BodyHandle handle, boolean enabled) {
      this.edit();
      PhysicsWorld.Entry e = this.entry(handle);
      if (!e.definition.dynamic()) {
         throw new IllegalArgumentException("Static bodies have no motion quality");
      } else if (e.continuous != enabled) {
         e.continuous = enabled;
         this.setCasting(e, enabled && !e.nearPeer && e.ghost == null);
      }
   }

   public void ghostWalls(Collection<BodyHandle> handles, PhysicsWorld.GhostRegion region) {
      this.ghostWallRegions(handles, region == null ? List.of() : List.of(region));
   }

   public void ghostWallRegions(Collection<BodyHandle> handles, List<PhysicsWorld.GhostRegion> regions) {
      this.edit();
      Objects.requireNonNull(handles);
      Objects.requireNonNull(regions);
      PhysicsWorld.GhostRegion[] array = regions.isEmpty() ? null : regions.toArray(new PhysicsWorld.GhostRegion[0]);

      for (BodyHandle handle : handles) {
         PhysicsWorld.Entry e = this.entry(handle);
         if (e.parent != null) {
            e = e.parent;
         }

         if (!e.definition.dynamic()) {
            throw new IllegalArgumentException("Only moving bodies pass through walls");
         }

         if (array == null) {
            if (Double.isNaN(e.ghostFloor)) {
               this.ghosts.remove(e);
            }
         } else if (!this.ghosts.contains(e)) {
            this.ghosts.add(e);
         }

         e.ghost = array;
         this.setCasting(e, e.continuous && !e.nearPeer && array == null && Double.isNaN(e.ghostFloor));
      }

      this.refreshContactListener();
   }

   public void exemptFromGhost(BodyHandle handle, boolean exempt) {
      Objects.requireNonNull(handle);
      this.entry(handle);
      if (exempt) {
         this.ghostExempt.add(handle.id());
      } else {
         this.ghostExempt.remove(handle.id());
      }
   }

   public void ghostBand(Collection<BodyHandle> handles, double low, double high) {
      this.edit();
      boolean changed = false;

      for (BodyHandle handle : handles) {
         PhysicsWorld.Entry e = this.entry(handle);
         if (e.parent != null) {
            e = e.parent;
         }

         if (!e.definition.dynamic()) {
            throw new IllegalArgumentException("Only moving bodies pass through terrain");
         }

         boolean had = !Double.isNaN(e.ghostFloor);
         e.ghostFloorLow = low;
         e.ghostFloor = high;
         boolean has = !Double.isNaN(high);
         if (has && !this.ghosts.contains(e)) {
            this.ghosts.add(e);
            changed = true;
         }

         if (!has && e.ghost == null && this.ghosts.remove(e)) {
            changed = true;
         }

         if (had != has) {
            this.setCasting(e, e.continuous && !e.nearPeer && e.ghost == null && !has);
         }
      }

      if (changed) {
         this.refreshContactListener();
      }
   }

   public void ghostBandWalls(Collection<BodyHandle> handles, double wallFrom, double margin) {
      this.edit();
      Objects.requireNonNull(handles);
      if (margin >= 0.0 && !Double.isInfinite(margin)) {
         ArrayList<PhysicsWorld.Entry> roots = new ArrayList<>();

         for (BodyHandle handle : handles) {
            PhysicsWorld.Entry e = this.entry(handle);
            if (e.parent != null) {
               e = e.parent;
            }

            if (!roots.contains(e)) {
               roots.add(e);
            }
         }

         if (Double.isNaN(wallFrom)) {
            for (PhysicsWorld.Entry ex : roots) {
               ex.bandWalls = null;
            }
         } else if (!roots.isEmpty()) {
            double minX = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY;
            double minZ = Double.POSITIVE_INFINITY;
            double maxZ = Double.NEGATIVE_INFINITY;

            for (PhysicsWorld.Entry ex : roots) {
               if (!ex.definition.dynamic()) {
                  throw new IllegalArgumentException("Only moving bodies pass through terrain");
               }

               BodyState s = this.state(ex.handle);
               ivf.physics.math.Quat q = s.rotation();
               ivf.physics.math.Vec3 centre = s.centerOfMass().add(q.rotate(new ivf.physics.math.Vec3(ex.boundsX, ex.boundsY, ex.boundsZ)));
               ivf.physics.math.Vec3 ax = q.rotate(ivf.physics.math.Vec3.X);
               ivf.physics.math.Vec3 ay = q.rotate(ivf.physics.math.Vec3.Y);
               ivf.physics.math.Vec3 az = q.rotate(ivf.physics.math.Vec3.Z);
               double hx = Math.abs(ax.x()) * ex.halfX + Math.abs(ay.x()) * ex.halfY + Math.abs(az.x()) * ex.halfZ;
               double hz = Math.abs(ax.z()) * ex.halfX + Math.abs(ay.z()) * ex.halfY + Math.abs(az.z()) * ex.halfZ;
               minX = Math.min(minX, centre.x() - hx);
               maxX = Math.max(maxX, centre.x() + hx);
               minZ = Math.min(minZ, centre.z() - hz);
               maxZ = Math.max(maxZ, centre.z() + hz);
            }

            minX -= margin;
            maxX += margin;
            minZ -= margin;
            maxZ += margin;
            double[] found = new double[16];
            int n = 0;

            for (PhysicsWorld.Entry ex : this.statics(minX, maxX, wallFrom, wallFrom, minZ, maxZ, false)) {
               if (ex.privateAccess == null && ex.parent == null) {
                  ivf.physics.math.Vec3 c = ex.staticState.position();
                  double r = ex.radius;
                  if (!(c.x() + r < minX)
                     && !(c.x() - r > maxX)
                     && !(c.z() + r < minZ)
                     && !(c.z() - r > maxZ)
                     && !(c.y() - r > wallFrom)
                     && !(c.y() + r < wallFrom)) {
                     if (ex.shapeBounds == null) {
                        ex.shapeBounds = shapeBounds(ex);
                     }

                     double[] b = ex.shapeBounds;

                     for (int k = 0; k < b.length; k += 6) {
                        if (!(b[k + 1] > wallFrom)
                           && !(b[k + 4] <= wallFrom)
                           && !(b[k + 3] < minX)
                           && !(b[k] > maxX)
                           && !(b[k + 5] < minZ)
                           && !(b[k + 2] > maxZ)) {
                           if (n + 4 > found.length) {
                              found = Arrays.copyOf(found, found.length * 2);
                           }

                           found[n++] = b[k];
                           found[n++] = b[k + 3];
                           found[n++] = b[k + 2];
                           found[n++] = b[k + 5];
                        }
                     }
                  }
               }
            }

            double[] walls = n == 0 ? null : Arrays.copyOf(found, n);

            for (PhysicsWorld.Entry exx : roots) {
               exx.bandWalls = walls;
            }
         }
      } else {
         throw new IllegalArgumentException("Band wall margin");
      }
   }

   public double[] staticBoxes(double minX, double maxX, double minY, double maxY, double minZ, double maxZ) {
      this.edit();
      double[] found = NO_BOXES;
      int n = 0;

      for (PhysicsWorld.Entry e : this.statics(minX, maxX, minY, maxY, minZ, maxZ, true)) {
         if (e.privateAccess == null && e.parent == null) {
            ivf.physics.math.Vec3 c = e.staticState.position();
            double r = e.radius;
            if (!(c.x() + r < minX) && !(c.x() - r > maxX) && !(c.z() + r < minZ) && !(c.z() - r > maxZ) && !(c.y() + r < minY) && !(c.y() - r > maxY)) {
               if (e.shapeBounds == null) {
                  e.shapeBounds = shapeBounds(e);
               }

               double[] b = e.shapeBounds;

               for (int k = 0; k < b.length; k += 6) {
                  if (!(b[k + 3] < minX) && !(b[k] > maxX) && !(b[k + 4] < minY) && !(b[k + 1] > maxY) && !(b[k + 5] < minZ) && !(b[k + 2] > maxZ)) {
                     if (n + 6 > found.length) {
                        found = Arrays.copyOf(found, Math.max(48, found.length * 2));
                     }

                     found[n++] = b[k];
                     found[n++] = b[k + 3];
                     found[n++] = b[k + 1];
                     found[n++] = b[k + 4];
                     found[n++] = b[k + 2];
                     found[n++] = b[k + 5];
                  }
               }
            }
         }
      }

      return n == found.length ? found : Arrays.copyOf(found, n);
   }

   public double[][] outline(BodyHandle handle, double low, double step, int slices) {
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent != null) {
         e = e.parent;
      }

      BodyState still = new BodyState(
         ivf.physics.math.Vec3.ZERO, ivf.physics.math.Quat.IDENTITY, ivf.physics.math.Vec3.ZERO, ivf.physics.math.Vec3.ZERO, ivf.physics.math.Vec3.ZERO, false
      );
      double[][] b = new double[slices][];

      for (int i = 0; i < slices; i++) {
         b[i] = new double[]{Double.MAX_VALUE, -Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE};
      }

      for (ShapeChild child : e.aggregate.shapes()) {
         ShapeProjection.Range y = ShapeProjection.range(child, still, ivf.physics.math.Vec3.Y);
         int from = Math.max(0, (int)Math.floor((y.minimum() - low) / step));
         int to = Math.min(slices - 1, (int)Math.floor((y.maximum() - low) / step));
         if (from <= to) {
            ShapeProjection.Range x = ShapeProjection.range(child, still, ivf.physics.math.Vec3.X);
            ShapeProjection.Range z = ShapeProjection.range(child, still, ivf.physics.math.Vec3.Z);

            for (int i = from; i <= to; i++) {
               b[i][0] = Math.min(b[i][0], x.minimum());
               b[i][1] = Math.max(b[i][1], x.maximum());
               b[i][2] = Math.min(b[i][2], z.minimum());
               b[i][3] = Math.max(b[i][3], z.maximum());
            }
         }
      }

      return b;
   }

   private List<PhysicsWorld.Entry> statics() {
      if (this.staticEntries == null) {
         ArrayList<PhysicsWorld.Entry> list = new ArrayList<>();

         for (PhysicsWorld.Entry e : this.entries.values()) {
            if (!e.definition.dynamic()) {
               list.add(e);
            }
         }

         this.staticEntries = list;
      }

      return this.staticEntries;
   }

   public int ghostBandWallCount(BodyHandle handle) {
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent != null) {
         e = e.parent;
      }

      double[] w = e.bandWalls;
      return w == null ? 0 : w.length / 4;
   }

   private static double[] shapeBounds(PhysicsWorld.Entry e) {
      List<ShapeChild> shapes = e.definition.shapes();
      double[] b = new double[shapes.size() * 6];
      int k = 0;

      for (ShapeChild child : shapes) {
         ShapeProjection.Range x = ShapeProjection.range(child, e.staticState, ivf.physics.math.Vec3.X);
         ShapeProjection.Range y = ShapeProjection.range(child, e.staticState, ivf.physics.math.Vec3.Y);
         ShapeProjection.Range z = ShapeProjection.range(child, e.staticState, ivf.physics.math.Vec3.Z);
         b[k++] = x.minimum();
         b[k++] = y.minimum();
         b[k++] = z.minimum();
         b[k++] = x.maximum();
         b[k++] = y.maximum();
         b[k++] = z.maximum();
      }

      return b;
   }

   private static boolean inBandWall(double[] walls, double px, double pz) {
      for (int k = 0; k < walls.length; k += 4) {
         if (px >= walls[k] - 0.02 && px <= walls[k + 1] + 0.02 && pz >= walls[k + 2] - 0.02 && pz <= walls[k + 3] + 0.02) {
            return true;
         }
      }

      return false;
   }

   public boolean ghostingWalls(BodyHandle handle) {
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent != null) {
         e = e.parent;
      }

      return e.ghost != null;
   }

   private void setCasting(PhysicsWorld.Entry e, boolean casting) {
      if (e.casting != casting) {
         e.casting = casting;
         this.bodies.setMotionQuality(e.nativeId, casting ? EMotionQuality.LinearCast : EMotionQuality.Discrete);
      }
   }

   public boolean continuousCollisionArmed(BodyHandle handle) {
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent != null) {
         e = e.parent;
      }

      return e.casting;
   }

   private void armContinuousCollision() {
      boolean moving = false;

      for (PhysicsWorld.Entry e : this.live) {
         if (!e.frozen && e.assemblyGroup != 0 && e.nativeLeafCount >= 16) {
            moving = true;
            break;
         }
      }

      if (moving) {
         this.proximity.clear();

         for (PhysicsWorld.Entry ex : this.movingBodies) {
            if (ex.parent == null && ex.assemblyGroup != 0 && ex.nativeLeafCount >= 16 && !ex.frozen) {
               this.proximity.add(ex);
            }
         }

         int count = this.proximity.size();
         double step = this.config.fixedStep();

         for (PhysicsWorld.Entry exx : this.proximity) {
            BodyState state = this.state(exx);
            ivf.physics.math.Vec3 com = state.centerOfMass();
            exx.gateX = com.x();
            exx.gateY = com.y();
            exx.gateZ = com.z();
            exx.nearPeer = false;
            exx.gateRadius = Math.sqrt(exx.boundsX * exx.boundsX + exx.boundsY * exx.boundsY + exx.boundsZ * exx.boundsZ)
               + Math.sqrt(exx.halfX * exx.halfX + exx.halfY * exx.halfY + exx.halfZ * exx.halfZ);
            exx.gateKey = exx.gateX - exx.gateRadius;
         }

         if (count > 1) {
            this.proximity.sort(BY_LEFT_EDGE);

            for (int i = 0; i < count; i++) {
               PhysicsWorld.Entry a = this.proximity.get(i);
               double right = a.gateX + a.gateRadius + 0.05;

               for (int j = i + 1; j < count; j++) {
                  PhysicsWorld.Entry b = this.proximity.get(j);
                  if (b.gateKey > right) {
                     break;
                  }

                  if (a.assemblyGroup != b.assemblyGroup && (!a.nearPeer || !b.nearPeer)) {
                     double dx = a.gateX - b.gateX;
                     double dy = a.gateY - b.gateY;
                     double dz = a.gateZ - b.gateZ;
                     double reach = a.gateRadius + b.gateRadius + 0.1;
                     if (!(dx * dx + dy * dy + dz * dz > reach * reach)) {
                        ivf.physics.math.Vec3 va = a.nativeCenterVelocity;
                        ivf.physics.math.Vec3 vb = b.nativeCenterVelocity;
                        double rx = va.x() - vb.x();
                        double ry = va.y() - vb.y();
                        double rz = va.z() - vb.z();
                        if (!(Math.sqrt(rx * rx + ry * ry + rz * rz) * step > 0.03)) {
                           this.place(this.boxA, a);
                           this.place(this.boxB, b);
                           if (this.boxA.near(this.boxB, 0.05)) {
                              a.nearPeer = b.nearPeer = true;
                           }
                        }
                     }
                  }
               }
            }
         }

         for (PhysicsWorld.Entry exx : this.proximity) {
            this.setCasting(exx, exx.continuous && !exx.nearPeer && exx.ghost == null);
         }
      }
   }

   private void place(OrientedBox box, PhysicsWorld.Entry e) {
      ivf.physics.math.Quat rotation = this.state(e.handle).rotation();
      ivf.physics.math.Vec3 offset = rotation.rotate(new ivf.physics.math.Vec3(e.boundsX, e.boundsY, e.boundsZ));
      box.set(e.gateX + offset.x(), e.gateY + offset.y(), e.gateZ + offset.z(), rotation, e.halfX, e.halfY, e.halfZ);
   }

   public void freeze(Collection<BodyHandle> handles) {
      this.edit();
      boolean any = false;

      for (BodyHandle handle : handles) {
         PhysicsWorld.Entry e = this.entry(handle);
         if (e.parent == null && e.definition.dynamic() && !e.frozen) {
            BodyState before = this.state(handle);
            e.frozenVelocity = e.nativeCenterVelocity;
            e.frozenOmega = before.angularVelocity();
            this.bodies.setMotionType(e.nativeId, EMotionType.Kinematic, EActivation.DontActivate);
            this.bodies.setLinearAndAngularVelocity(e.nativeId, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
            e.frozen = true;
            e.heldStill = true;
            this.stir(e);
            e.clearAccumulated();
            any = true;
         }
      }

      if (any || !LOCAL_STATES) {
         this.stateRevision++;
      }
   }

   public void thaw(Collection<BodyHandle> handles) {
      this.edit();

      for (BodyHandle handle : handles) {
         PhysicsWorld.Entry e = this.entry(handle);
         if (e.frozen) {
            this.bodies.setMotionType(e.nativeId, EMotionType.Dynamic, EActivation.Activate);
            e.frozen = false;
            this.wakes++;
            this.regather();
            this.setNativeVelocity(e, e.frozenVelocity, e.frozenOmega);
         }
      }

      this.stateRevision++;
   }

   public void thawAsleep(Collection<BodyHandle> handles) {
      this.edit();

      for (BodyHandle handle : handles) {
         PhysicsWorld.Entry e = this.entry(handle);
         if (e.frozen) {
            boolean rest = e.asleep && e.frozenVelocity.lengthSquared() == 0.0 && e.frozenOmega.lengthSquared() == 0.0;
            this.bodies.setMotionType(e.nativeId, EMotionType.Dynamic, rest ? EActivation.DontActivate : EActivation.Activate);
            e.frozen = false;
            this.wakes++;
            this.regather();
            if (rest) {
               this.stir(e);
            } else {
               this.setNativeVelocity(e, e.frozenVelocity, e.frozenOmega);
            }
         }
      }

      this.stateRevision++;
   }

   private void holdImpulse(BodyHandle body, ivf.physics.math.Vec3 impulse, ivf.physics.math.Vec3 point) {
      if (this.heldImpulses.size() < 64) {
         this.heldImpulses.add(new PhysicsWorld.HeldImpulse(body, impulse, point));
      }
   }

   public List<PhysicsWorld.HeldImpulse> takeHeldImpulses() {
      if (this.heldImpulses.isEmpty()) {
         return List.of();
      } else {
         List<PhysicsWorld.HeldImpulse> taken = List.copyOf(this.heldImpulses);
         this.heldImpulses.clear();
         return taken;
      }
   }

   public int poseHeld(Map<BodyHandle, BodyState> states) {
      this.edit();
      int set = 0;

      for (Map.Entry<BodyHandle, BodyState> value : states.entrySet()) {
         PhysicsWorld.Entry e = this.known(value.getKey());
         if (e != null && e.parent == null && e.frozen) {
            BodyState state = value.getValue();
            ivf.physics.math.Vec3 p = state.position();
            ivf.physics.math.Quat q = state.rotation();
            requireSpeed(state.linearVelocity().length(), state.angularVelocity().length());
            ivf.physics.math.Vec3 velocity = state.pointVelocity(state.worldPoint(e.aggregate.mass().center()));
            ivf.physics.math.Vec3 omega = state.angularVelocity();
            this.bodies.setPositionAndRotation(e.nativeId, p.x(), p.y(), p.z(), f(q.x()), f(q.y()), f(q.z()), f(q.w()), EActivation.Activate);
            this.bodies.setLinearAndAngularVelocity(e.nativeId, f(velocity.x()), f(velocity.y()), f(velocity.z()), f(omega.x()), f(omega.y()), f(omega.z()));
            e.frozenVelocity = velocity;
            e.frozenOmega = omega;
            e.heldStill = velocity.lengthSquared() == 0.0 && omega.lengthSquared() == 0.0;
            this.stir(e);
            set++;
            this.stale(e);
         }
      }

      return set;
   }

   public boolean frozen(BodyHandle handle) {
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent != null) {
         e = e.parent;
      }

      return e.frozen;
   }

   public ivf.physics.math.Vec3 heldVelocity(BodyHandle handle) {
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent != null) {
         e = e.parent;
      }

      return e.frozen ? e.frozenVelocity : this.state(handle).linearVelocity();
   }

   public void setJointIterations(String id, int velocityIterations, int positionIterations) {
      this.edit();
      PhysicsWorld.Joint joint = this.joints.get(id);
      if (joint != null && velocityIterations >= 0 && velocityIterations <= 255 && positionIterations >= 0 && positionIterations <= 255) {
         joint.constraint().setNumVelocityStepsOverride(velocityIterations);
         joint.constraint().setNumPositionStepsOverride(positionIterations);
      } else {
         throw new IllegalArgumentException("Joint solver iterations");
      }
   }

   private void servoBudget(HingeServo servo, int sign) {
      for (BodyHandle handle : List.of(servo.hinge().bodyA(), servo.hinge().bodyB())) {
         PhysicsWorld.Entry e = this.entry(handle);
         if (e.definition.dynamic()) {
            e.motorTorqueLimit = Math.max(0.0, e.motorTorqueLimit + sign * servo.settings().maximumTorque());
         }
      }
   }

   public void removeJoint(String id) {
      this.edit();
      PhysicsWorld.WeldedHinge weld = this.weldedHinges.remove(id);
      if (weld != null) {
         weld.settings().close();
      } else {
         PhysicsWorld.Joint joint = this.joints.remove(id);
         this.rotationLockingJoints.remove(id);
         this.lockedWith = null;
         if (joint == null) {
            throw new IllegalArgumentException("Unknown joint: " + id);
         } else {
            for (BodyHandle end : List.of(joint.a(), joint.b())) {
               PhysicsWorld.Entry e = this.entries.get(end.id());
               if (e != null && e.handle.equals(end)) {
                  e.joints--;
               }
            }

            PhysicsWorld.Servo servo = this.hingeServos.remove(id);
            if (servo != null) {
               this.liveServos = null;
               this.servoBudget(servo.command, -1);
            }

            this.revalidateServoTravel.remove(id);
            this.servoAwakeTarget.remove(id);
            this.hingeDefinitions.remove(id);
            this.hingesByBody = null;
            this.steeredSuspensions.remove(id);
            this.system.removeConstraint(joint.constraint());
            joint.constraint().close();
         }
      }
   }

   public void excludeContact(BodyHandle a, String elementA, BodyHandle b, String elementB) {
      this.edit();
      PhysicsWorld.Entry ea = this.entry(a);
      PhysicsWorld.Entry eb = this.entry(b);
      if (ea.parent != null || eb.parent != null || ea.mergeCuboids || eb.mergeCuboids) {
         throw new IllegalArgumentException("Sparse exclusions require independently represented leaves");
      } else if (this.step != ea.birthStep && this.step != eb.birthStep) {
         throw new IllegalStateException("Configure contact filters before stepping the pair");
      } else if (!ea.definition.shapes().stream().noneMatch(s -> s.elementId().equals(elementA))
         && !eb.definition.shapes().stream().noneMatch(s -> s.elementId().equals(elementB))) {
         this.exclusions.add(new PhysicsWorld.Exclusion(a.id(), elementA, b.id(), elementB));
         this.exclusions.add(new PhysicsWorld.Exclusion(b.id(), elementB, a.id(), elementA));
         this.elementExclusionPairs.add(new PhysicsWorld.BodyExclusion(a.id(), b.id()));
         this.elementExclusionPairs.add(new PhysicsWorld.BodyExclusion(b.id(), a.id()));
         ea.excluded = eb.excluded = true;
         this.exclusionsChanged = true;
         this.refreshContactListener();
      } else {
         throw new IllegalArgumentException("Unknown element filter");
      }
   }

   public void excludeBodyContact(BodyHandle a, BodyHandle b) {
      this.edit();
      PhysicsWorld.Entry ea = this.entry(a);
      PhysicsWorld.Entry eb = this.entry(b);
      if (ea.parent == null && eb.parent == null) {
         if (!a.equals(b) && (this.step == ea.birthStep || this.step == eb.birthStep)) {
            this.bodyExclusions.add(new PhysicsWorld.BodyExclusion(a.id(), b.id()));
            this.bodyExclusions.add(new PhysicsWorld.BodyExclusion(b.id(), a.id()));
            ea.excluded = eb.excluded = true;
            this.exclusionsChanged = true;
            this.refreshContactListener();
         } else {
            throw new IllegalStateException("Configure mounted pair before integration");
         }
      } else {
         throw new IllegalArgumentException("Body exclusions require independent native bodies");
      }
   }

   public void excludeInternalContacts(Collection<BodyHandle> handles) {
      this.edit();
      Objects.requireNonNull(handles);
      LinkedHashSet<BodyHandle> unique = new LinkedHashSet<>(handles);
      if (unique.size() >= 2 && unique.size() == handles.size()) {
         List<PhysicsWorld.Entry> members = unique.stream().map(this::entry).toList();
         if (members.stream().anyMatch(e -> !e.definition.dynamic() || e.birthStep != this.step || e.assemblyGroup != 0)) {
            throw new IllegalStateException("Configure a new dynamic assembly before integration");
         } else if (this.nextAssemblyGroup == Integer.MAX_VALUE) {
            throw new IllegalStateException("Assembly group IDs exhausted");
         } else {
            int group = ++this.nextAssemblyGroup;

            try (CollisionGroup nativeGroup = new CollisionGroup(this.assemblyFilter, group, 0)) {
               for (PhysicsWorld.Entry member : members) {
                  member.body.setCollisionGroup(nativeGroup);
                  member.assemblyGroup = group;
               }
            }
         }
      } else {
         throw new IllegalArgumentException("Assembly needs distinct bodies");
      }
   }

   public void optimizeAssemblyContacts(Collection<BodyHandle> handles) {
      this.edit();
      List<PhysicsWorld.Entry> members = handles.stream().map(this::entry).toList();
      if (members.size() >= 2
         && members.size() <= 512
         && new HashSet<>(handles).size() == members.size()
         && !members.stream().anyMatch(ex -> !ex.definition.dynamic() || ex.birthStep != this.step || ex.assemblyGroup != 0)) {
         HashMap<String, Integer> indices = new HashMap<>();

         for (int i = 0; i < members.size(); i++) {
            indices.put(members.get(i).handle.id(), i);
         }

         GroupFilterTable table = new GroupFilterTable(members.size());

         for (int a = 0; a < members.size(); a++) {
            for (int b = a + 1; b < members.size(); b++) {
               table.enableCollision(a, b);
            }
         }

         for (PhysicsWorld.BodyExclusion pair : this.bodyExclusions) {
            Integer a = indices.get(pair.a());
            Integer b = indices.get(pair.b());
            if (a != null && b != null) {
               table.disableCollision(a, b);
            }
         }

         if (this.nextAssemblyGroup == Integer.MAX_VALUE) {
            throw new IllegalStateException("Assembly group IDs exhausted");
         } else {
            int group = ++this.nextAssemblyGroup;
            GroupFilterTableRef filter = table.toRef();
            this.selectiveAssemblyFilters.put(group, filter);

            for (int i = 0; i < members.size(); i++) {
               try (CollisionGroup nativeGroup = new CollisionGroup(filter, group, i)) {
                  PhysicsWorld.Entry e = members.get(i);
                  e.body.setCollisionGroup(nativeGroup);
                  e.assemblyGroup = group;
               }
            }

            this.bodyExclusions.removeIf(pairx -> indices.containsKey(pairx.a()) && indices.containsKey(pairx.b()));
            this.exclusionsChanged = true;
            this.refreshContactListener();
         }
      } else {
         throw new IllegalArgumentException("New independent assembly required");
      }
   }

   public void releaseAssemblyMember(BodyHandle handle) {
      this.edit();
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent != null) {
         throw new IllegalArgumentException("Separate a welded member first");
      } else if (this.nextAssemblyGroup == Integer.MAX_VALUE) {
         throw new IllegalStateException("Assembly group IDs exhausted");
      } else {
         int previousGroup = e.assemblyGroup;
         int group = ++this.nextAssemblyGroup;

         try (CollisionGroup nativeGroup = new CollisionGroup(this.assemblyFilter, group, 0)) {
            e.body.setCollisionGroup(nativeGroup);
            e.assemblyGroup = group;
         }

         this.bodyExclusions.removeIf(x -> x.a().equals(handle.id()) || x.b().equals(handle.id()));
         this.exclusionsChanged = true;
         this.refreshContactListener();
         this.wake(e);
         this.releaseSelectiveFilter(previousGroup);
      }
   }

   public void releaseAssemblyMembers(Collection<BodyHandle> handles) {
      this.edit();
      List<PhysicsWorld.Entry> members = new LinkedHashSet<>(handles).stream().map(this::entry).toList();
      if (!members.isEmpty()) {
         if (members.stream().anyMatch(ex -> ex.parent != null)) {
            throw new IllegalArgumentException("Separate a welded member first");
         } else if (this.nextAssemblyGroup == Integer.MAX_VALUE) {
            throw new IllegalStateException("Assembly group IDs exhausted");
         } else {
            int group = ++this.nextAssemblyGroup;
            HashSet<Integer> previous = new HashSet<>();
            HashSet<String> ids = new HashSet<>();

            try (CollisionGroup nativeGroup = new CollisionGroup(this.assemblyFilter, group, 0)) {
               for (PhysicsWorld.Entry e : members) {
                  previous.add(e.assemblyGroup);
                  e.body.setCollisionGroup(nativeGroup);
                  e.assemblyGroup = group;
                  ids.add(e.handle.id());
               }
            }

            this.bodyExclusions.removeIf(x -> ids.contains(x.a()) != ids.contains(x.b()));
            this.exclusionsChanged = true;
            this.refreshContactListener();
            members.forEach(this::wake);
            previous.forEach(this::releaseSelectiveFilter);
         }
      }
   }

   private void releaseSelectiveFilter(int group) {
      if (!this.closing && this.selectiveAssemblyFilters.containsKey(group) && this.movingBodies.stream().noneMatch(e -> e.assemblyGroup == group)) {
         this.selectiveAssemblyFilters.remove(group).close();
      }
   }

   public void removeBallastMass(BodyHandle handle, double kilograms) {
      this.edit();
      PhysicsWorld.Entry e = this.entry(handle);
      BodyDefinition d = e.definition;
      if (d.dynamic() && e.parent == null && Double.isFinite(kilograms) && !(kilograms <= 0.0) && !(kilograms >= d.mass().mass())) {
         double factor = (d.mass().mass() - kilograms) / d.mass().mass();
         List<MassElement> material = d.mass()
            .elements()
            .stream()
            .map(m -> new MassElement(m.id(), m.mass() * factor, m.center(), m.orientation(), m.inertia().multiply(factor)))
            .toList();
         e.definition = new BodyDefinition(
            d.id(),
            d.shapes(),
            ivf.physics.mass.MassProperties.from(material),
            d.position(),
            d.rotation(),
            d.linearVelocity(),
            d.angularVelocity(),
            d.friction(),
            d.restitution()
         );
         this.rebuildAggregate(e);
         this.stateRevision++;
         this.publishRigidChange();
      } else {
         throw new IllegalArgumentException("Ballast transfer");
      }
   }

   public boolean setExtraMass(BodyHandle handle, double kilograms, ivf.physics.math.Vec3 center, ivf.physics.math.Vec3 size) {
      this.edit();
      PhysicsWorld.Entry e = this.entry(handle);
      BodyDefinition d = e.definition;
      if (d.dynamic() && e.parent == null && Double.isFinite(kilograms) && !(kilograms < 0.0)) {
         MassElement base = this.extraMassBases.get(handle.id());
         if (base == null) {
            if (kilograms == 0.0) {
               return true;
            }

            base = d.mass().elements().stream().max(Comparator.comparingDouble(MassElement::mass)).orElseThrow();
         }

         MassElement original = base;
         ArrayList<MassElement> material = new ArrayList<>();

         for (MassElement m : d.mass().elements()) {
            if (!m.id().equals(original.id())) {
               material.add(m);
            }
         }

         if (kilograms > 0.0) {
            ivf.physics.math.Vec3 full = new ivf.physics.math.Vec3(
               Math.max(0.05, Math.abs(size.x())), Math.max(0.05, Math.abs(size.y())), Math.max(0.05, Math.abs(size.z()))
            );
            ivf.physics.mass.MassProperties both = ivf.physics.mass.MassProperties.from(
               List.of(original, MassElement.box(original.id() + "+extra", kilograms, center, ivf.physics.math.Quat.IDENTITY, full))
            );
            material.add(new MassElement(original.id(), both.mass(), both.center(), ivf.physics.math.Quat.IDENTITY, both.inertia()));
            this.extraMassBases.put(handle.id(), original);
            this.extraMasses.put(handle.id(), kilograms);
         } else {
            material.add(original);
            this.extraMassBases.remove(handle.id());
            this.extraMasses.remove(handle.id());
         }

         e.definition = new BodyDefinition(
            d.id(),
            d.shapes(),
            ivf.physics.mass.MassProperties.from(material),
            d.position(),
            d.rotation(),
            d.linearVelocity(),
            d.angularVelocity(),
            d.friction(),
            d.restitution()
         );
         this.rebuildAggregate(e);
         this.stateRevision++;
         this.publishRigidChange();
         this.wake(e);
         return true;
      } else {
         return false;
      }
   }

   public double extraMass(BodyHandle handle) {
      return this.extraMasses.getOrDefault(handle.id(), 0.0);
   }

   public void restoreLoosePose(BodyHandle handle, BodyState pose) {
      this.edit();
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent == null && e.definition.dynamic()) {
         requireSpeed(pose.linearVelocity().length(), pose.angularVelocity().length());
         ivf.physics.math.Vec3 p = pose.position();
         ivf.physics.math.Quat q = pose.rotation();
         this.bodies.setPositionAndRotation(e.nativeId, p.x(), p.y(), p.z(), f(q.x()), f(q.y()), f(q.z()), f(q.w()), EActivation.Activate);
         this.setNativeVelocity(e, pose.linearVelocity(), pose.angularVelocity());
         if (!pose.active()) {
            this.bodies.deactivateBody(e.nativeId);
         }

         this.stateRevision++;
         this.publishRigidChange();
      } else {
         throw new IllegalArgumentException("Loose body pose");
      }
   }

   public void putCarriedMass(BodyHandle handle, MassElement element) {
      this.updateCarriedMass(handle, List.of(element), List.of());
   }

   public MassElement removeCarriedMass(BodyHandle handle, String id) {
      PhysicsWorld.Carried c = this.carried.get(handle);
      MassElement element = c == null ? null : c.items.get(id);
      if (element == null) {
         throw new IllegalArgumentException("Not carried: " + id);
      } else {
         this.updateCarriedMass(handle, List.of(), List.of(id));
         return element;
      }
   }

   public Map<String, MassElement> carriedMass(BodyHandle handle) {
      this.entry(handle);
      PhysicsWorld.Carried c = this.carried.get(handle);
      return c == null ? Map.of() : Map.copyOf(c.items);
   }

   public void updateCarriedMass(BodyHandle handle, Collection<MassElement> put, Collection<String> remove) {
      this.edit();
      PhysicsWorld.Entry e = this.entry(handle);
      BodyDefinition d = e.definition;
      if (!d.dynamic()) {
         throw new IllegalArgumentException("Static bodies carry nothing");
      } else {
         this.carried.keySet().removeIf(h -> !this.entries.containsKey(h.id()) || this.entries.get(h.id()).handle.generation() != h.generation());
         PhysicsWorld.Carried c = this.carried.get(handle);
         if (c == null) {
            c = new PhysicsWorld.Carried(d.mass().elements().get(0));
         }

         int index = -1;
         List<MassElement> elements = d.mass().elements();

         for (int i = 0; i < elements.size(); i++) {
            if (elements.get(i).id().equals(c.host)) {
               index = i;
               break;
            }
         }

         if (index >= 0 && elements.get(index) == c.composed) {
            for (String id : remove) {
               if (c.items.remove(id) == null) {
                  throw new IllegalArgumentException("Not carried: " + id);
               }
            }

            for (MassElement element : put) {
               c.items.put(element.id(), Objects.requireNonNull(element));
            }

            PhysicsWorld.Entry root = e.parent == null ? e : e.parent;
            BodyState before = this.state(root.handle);
            ivf.physics.math.Vec3 oldCenter = root.aggregate.mass().center();
            c.composed = c.items.isEmpty() ? c.base : composeCarried(c.host, c.base, c.items.values());
            ArrayList<MassElement> material = new ArrayList<>(elements);
            material.set(index, c.composed);
            e.definition = new BodyDefinition(
               d.id(),
               d.shapes(),
               ivf.physics.mass.MassProperties.from(material),
               d.position(),
               d.rotation(),
               d.linearVelocity(),
               d.angularVelocity(),
               d.friction(),
               d.restitution()
            );
            if (c.items.isEmpty()) {
               this.carried.remove(handle);
            } else {
               this.carried.put(handle, c);
            }

            this.refreshCarriedAggregate(root);
            ivf.physics.math.Vec3 newCenter = root.aggregate.mass().center();
            ivf.physics.math.Vec3 nativeCenter = before.worldPoint(newCenter);
            if (root.frozen) {
               ivf.physics.math.Vec3 shift = before.rotation().rotate(newCenter.subtract(oldCenter));
               root.frozenVelocity = root.frozenVelocity.add(root.frozenOmega.cross(shift));
            } else {
               this.setNativeVelocity(root, before.pointVelocity(nativeCenter), before.angularVelocity());
            }

            this.stateRevision++;
         } else {
            throw new IllegalStateException("Material of " + handle.id() + " was replaced outside the carried-mass API");
         }
      }
   }

   private static MassElement composeCarried(String id, MassElement base, Collection<MassElement> items) {
      double mass = base.mass();
      double cx = base.center().x() * base.mass();
      double cy = base.center().y() * base.mass();
      double cz = base.center().z() * base.mass();

      for (MassElement m : items) {
         mass += m.mass();
         cx += m.center().x() * m.mass();
         cy += m.center().y() * m.mass();
         cz += m.center().z() * m.mass();
      }

      ivf.physics.math.Vec3 center = new ivf.physics.math.Vec3(cx / mass, cy / mass, cz / mass);
      Mat3 inertia = transferred(base, center);

      for (MassElement m : items) {
         inertia = inertia.add(transferred(m, center));
      }

      return new MassElement(id, mass, center, ivf.physics.math.Quat.IDENTITY, inertia);
   }

   private static Mat3 transferred(MassElement m, ivf.physics.math.Vec3 center) {
      ivf.physics.math.Vec3 r = m.center().subtract(center);
      double r2 = r.dot(r);
      return m.inertia().rotated(m.orientation()).add(Mat3.diagonal(r2, r2, r2).add(Mat3.outer(r, r).multiply(-1.0)).multiply(m.mass()));
   }

   private void refreshCarriedAggregate(PhysicsWorld.Entry e) {
      ArrayList<MassElement> material = new ArrayList<>(e.definition.mass().elements());

      for (PhysicsWorld.Entry child : e.attachments.values()) {
         ivf.physics.math.Vec3 p = child.attachmentPosition;
         ivf.physics.math.Quat q = child.attachmentRotation;

         for (MassElement m : child.definition.mass().elements()) {
            material.add(
               new MassElement("attached/" + child.handle.id() + "/" + m.id(), m.mass(), p.add(q.rotate(m.center())), q.multiply(m.orientation()), m.inertia())
            );
         }
      }

      BodyDefinition old = e.aggregate;
      BodyDefinition aggregate = new BodyDefinition(
         e.handle.id(),
         old.shapes(),
         ivf.physics.mass.MassProperties.from(material),
         e.definition.position(),
         e.definition.rotation(),
         e.definition.linearVelocity(),
         e.definition.angularVelocity(),
         e.definition.friction(),
         e.definition.restitution()
      );
      ivf.physics.math.Vec3 delta = aggregate.mass().center().subtract(old.mass().center());
      if (e.body.getShape() instanceof DecoratedShape decorated) {
         ConstShape inner = decorated.getInnerShape();
         Vec3 var31 = inner.getCenterOfMass();
         ivf.physics.math.Vec3 center = aggregate.mass().center();

         try (
            OffsetCenterOfMassShape shape = new OffsetCenterOfMassShape(
               inner, f(center.x() - var31.getX()), f(center.y() - var31.getY()), f(center.z() - var31.getZ())
            );
            MassProperties mass = new MassProperties();
            Mat44 tensor = Mat44.sIdentity();
         ) {
            Mat3 i = aggregate.mass().inertia();
            double[][] values = new double[][]{{i.xx(), i.xy(), i.xz()}, {i.yx(), i.yy(), i.yz()}, {i.zx(), i.zy(), i.zz()}};

            for (int r = 0; r < 3; r++) {
               for (int c = 0; c < 3; c++) {
                  tensor.setElement(r, c, f(values[r][c]));
               }
            }

            mass.setMass(f(aggregate.mass().mass()));
            mass.setInertia(tensor);
            this.bodies.setShape(e.nativeId, shape, false, e.frozen ? EActivation.DontActivate : EActivation.Activate);
            MotionProperties motion = e.body.getMotionProperties();
            motion.setMassProperties(motion.getAllowedDofs(), mass);
            Vec3 shift = new Vec3(f(delta.x()), f(delta.y()), f(delta.z()));

            for (PhysicsWorld.Joint joint : this.joints.values()) {
               if (joint.a().equals(e.handle) || joint.b().equals(e.handle)) {
                  joint.constraint().notifyShapeChanged(e.nativeId, shift);
               }
            }
         }

         e.aggregate = aggregate;
         this.stir(e);
         e.refreshMassData();
      } else {
         throw new IllegalStateException("Body shape without a centre-of-mass offset");
      }
   }

   public void readMotion(BodyHandle handle, double[] out) {
      this.readMotion(handle, out, 0);
   }

   public void readMotion(BodyHandle handle, double[] out, int o) {
      PhysicsWorld.Entry logical = this.entry(handle);
      PhysicsWorld.Entry root = logical.parent == null ? logical : logical.parent;
      if (root.staticState == null) {
         root.body.getPositionAndRotation(root.position, root.rotation);
         root.body.getLinearVelocity(root.velocity);
         root.body.getAngularVelocity(root.omega);
         double px = root.position.xx();
         double py = root.position.yy();
         double pz = root.position.zz();
         double qx = root.rotation.getX();
         double qy = root.rotation.getY();
         double qz = root.rotation.getZ();
         double qw = root.rotation.getW();
         ivf.physics.math.Vec3 c = root.aggregate.mass().center();
         double tx = (qy * c.z() - qz * c.y()) * 2.0;
         double ty = (qz * c.x() - qx * c.z()) * 2.0;
         double tz = (qx * c.y() - qy * c.x()) * 2.0;
         out[o + 7] = px + c.x() + tx * qw + (qy * tz - qz * ty);
         out[o + 8] = py + c.y() + ty * qw + (qz * tx - qx * tz);
         out[o + 9] = pz + c.z() + tz * qw + (qx * ty - qy * tx);
         out[o + 10] = root.velocity.getX();
         out[o + 11] = root.velocity.getY();
         out[o + 12] = root.velocity.getZ();
         out[o + 13] = root.omega.getX();
         out[o + 14] = root.omega.getY();
         out[o + 15] = root.omega.getZ();
         if (logical == root) {
            out[o] = px;
            out[o + 1] = py;
            out[o + 2] = pz;
            out[o + 3] = qx;
            out[o + 4] = qy;
            out[o + 5] = qz;
            out[o + 6] = qw;
         } else {
            ivf.physics.math.Vec3 a = logical.attachmentPosition;
            ivf.physics.math.Quat b = logical.attachmentRotation;
            tx = (qy * a.z() - qz * a.y()) * 2.0;
            ty = (qz * a.x() - qx * a.z()) * 2.0;
            tz = (qx * a.y() - qy * a.x()) * 2.0;
            out[o] = px + a.x() + tx * qw + (qy * tz - qz * ty);
            out[o + 1] = py + a.y() + ty * qw + (qz * tx - qx * tz);
            out[o + 2] = pz + a.z() + tz * qw + (qx * ty - qy * tx);
            out[o + 3] = qw * b.x() + qx * b.w() + qy * b.z() - qz * b.y();
            out[o + 4] = qw * b.y() - qx * b.z() + qy * b.w() + qz * b.x();
            out[o + 5] = qw * b.z() + qx * b.y() - qy * b.x() + qz * b.w();
            out[o + 6] = qw * b.w() - qx * b.x() - qy * b.y() - qz * b.z();
         }
      } else {
         BodyState s = root.staticState;
         ivf.physics.math.Vec3 p = s.position();
         ivf.physics.math.Quat q = s.rotation();
         out[o] = p.x();
         out[o + 1] = p.y();
         out[o + 2] = p.z();
         out[o + 3] = q.x();
         out[o + 4] = q.y();
         out[o + 5] = q.z();
         out[o + 6] = q.w();
         out[o + 7] = p.x();
         out[o + 8] = p.y();
         out[o + 9] = p.z();

         for (int i = 10; i < 16; i++) {
            out[o + i] = 0.0;
         }
      }
   }

   public void forceInSlice(BodyHandle handle, double fx, double fy, double fz, double px, double py, double pz) {
      if (!this.stepping) {
         throw new IllegalStateException("Slice forces are valid only inside a physics step");
      } else {
         PhysicsWorld.Entry logical = this.entry(handle);
         PhysicsWorld.Entry e = logical.parent == null ? logical : logical.parent;
         if (e.definition.dynamic() && !e.frozen) {
            this.bodies.addForce(e.nativeId, f(fx), f(fy), f(fz), px, py, pz);
            e.body.getCenterOfMassPosition(this.sliceCenter);
            double ax = px - this.sliceCenter.xx();
            double ay = py - this.sliceCenter.yy();
            double az = pz - this.sliceCenter.zz();
            e.fx += fx;
            e.fy += fy;
            e.fz += fz;
            e.tx += ay * fz - az * fy;
            e.ty += az * fx - ax * fz;
            e.tz += ax * fy - ay * fx;
         }
      }
   }

   private static String element(PhysicsWorld.Entry e, int subShapeId) {
      return e.subshapeElements.computeIfAbsent(subShapeId, key -> {
         String id = e.elements.get(e.body.getShape().getLeafShape(key, new int[1]).targetVa());
         if (id == null) {
            throw new IllegalStateException("Lost material identity");
         } else {
            return id;
         }
      });
   }

   private static PhysicsWorld.OwnedLeaf ownedLeaf(PhysicsWorld.Entry e, int subShapeId) {
      String id = element(e, subShapeId);
      return e.ownedLeaves.getOrDefault(id, new PhysicsWorld.OwnedLeaf(e.handle, id));
   }

   private void captureContact(long a, long b, long manifoldVa) {
      if (this.contactDiagnostics || !this.contactCaptureBodies.isEmpty()) {
         Body ba = new Body(a);
         Body bb = new Body(b);
         ContactManifold m = new ContactManifold(manifoldVa);
         if (this.contactDiagnostics || this.contactCaptureBodies.contains(ba.getId()) || this.contactCaptureBodies.contains(bb.getId())) {
            Vec3 normal = m.getWorldSpaceNormal();
            Vec3 va = ba.getLinearVelocity();
            Vec3 vb = bb.getLinearVelocity();
            this.rawContacts
               .add(
                  new PhysicsWorld.RawContact(
                     ba.getId(),
                     bb.getId(),
                     m.getSubShapeId1(),
                     m.getSubShapeId2(),
                     normal.getX(),
                     normal.getY(),
                     normal.getZ(),
                     m.getPenetrationDepth(),
                     va.getX() - vb.getX(),
                     va.getY() - vb.getY(),
                     va.getZ() - vb.getZ()
                  )
               );
         }
      }
   }

   private void resolveContacts() {
      if (!this.contactsResolved) {
         this.contactsResolved = true;

         for (PhysicsWorld.RawContact raw : this.rawContacts) {
            PhysicsWorld.Entry ea = this.nativeEntry(raw.a());
            PhysicsWorld.Entry eb = this.nativeEntry(raw.b());
            if (ea != null && eb != null) {
               PhysicsWorld.OwnedLeaf leafA = ownedLeaf(ea, raw.subA());
               PhysicsWorld.OwnedLeaf leafB = ownedLeaf(eb, raw.subB());
               String ca = leafA.element();
               String cb = leafB.element();
               String key = leafA.body().id() + "/" + ca + "|" + leafB.body().id() + "/" + cb;
               ContactEvent old = this.contacts.get(key);
               double closing = Math.max(0.0F, raw.vx() * raw.x() + raw.vy() * raw.y() + raw.vz() * raw.z());
               if (old == null || !(old.closingSpeed() > closing)) {
                  double ia = ea.definition.dynamic() ? 1.0 / ea.aggregate.mass().mass() : 0.0;
                  double ib = eb.definition.dynamic() ? 1.0 / eb.aggregate.mass().mass() : 0.0;
                  this.contacts
                     .put(
                        key,
                        new ContactEvent(
                           leafA.body().id(),
                           ca,
                           leafB.body().id(),
                           cb,
                           new ivf.physics.math.Vec3(raw.x(), raw.y(), raw.z()),
                           raw.depth(),
                           new ivf.physics.math.Vec3(raw.vx(), raw.vy(), raw.vz()),
                           ia + ib > 0.0 ? 1.0 / (ia + ib) : 0.0
                        )
                     );
               }
            }
         }
      }
   }

   private static boolean servoEstimateLive(PhysicsWorld.Entry e) {
      return e != null && e.definition.dynamic() && e.parent == null && !e.frozen && (!e.asleep || !e.sleepCaptured);
   }

   private List<HingeDefinition> hingesOf(BodyHandle handle) {
      Map<BodyHandle, List<HingeDefinition>> index = this.hingesByBody;
      if (index == null) {
         index = new HashMap<>();

         for (HingeDefinition d : this.hingeDefinitions.values()) {
            index.computeIfAbsent(d.bodyA(), k -> new ArrayList<>(2)).add(d);
            if (!d.bodyB().equals(d.bodyA())) {
               index.computeIfAbsent(d.bodyB(), k -> new ArrayList<>(2)).add(d);
            }
         }

         this.hingesByBody = index;
      }

      List<HingeDefinition> list = index.get(handle);
      return list == null ? List.of() : list;
   }

   private List<BodyHandle> lockedWith(BodyHandle handle) {
      Map<BodyHandle, List<BodyHandle>> index = this.lockedWith;
      if (index == null) {
         index = new HashMap<>();

         for (String id : this.rotationLockingJoints) {
            PhysicsWorld.Joint joint = this.joints.get(id);
            if (joint != null) {
               index.computeIfAbsent(joint.a(), k -> new ArrayList<>(2)).add(joint.b());
               if (!joint.b().equals(joint.a())) {
                  index.computeIfAbsent(joint.b(), k -> new ArrayList<>(2)).add(joint.a());
               }
            }
         }

         this.lockedWith = index;
      }

      List<BodyHandle> list = index.get(handle);
      return list == null ? List.of() : list;
   }

   private void refreshServoEstimates() {
      for (PhysicsWorld.Entry e : this.live) {
         e.servoAngular = 0.0;
      }

      if (!this.hingeServos.isEmpty() && !this.live.isEmpty()) {
         if (this.liveServos == null || !KEPT_LIVE) {
            this.liveServos = new ArrayList<>();

            for (PhysicsWorld.Servo link : this.hingeServos.values()) {
               if (servoEstimateLive(link.a) || servoEstimateLive(link.b)) {
                  this.liveServos.add(link);
               }
            }
         }

         for (PhysicsWorld.Servo linkx : this.liveServos) {
            if (servoEstimateLive(linkx.a) || servoEstimateLive(linkx.b)) {
               HingeServo servo = linkx.command;
               double torque = Math.min(servo.settings().maximumTorque(), Math.abs(servo.requestedTorque(this)));
               if (torque != 0.0) {
                  HingeDefinition hinge = servo.hinge();
                  BodyState a = this.state(linkx.a);
                  ivf.physics.math.Vec3 axis = a.rotation().rotate(hinge.axisA());
                  ivf.physics.math.Vec3 pivot = a.worldPoint(hinge.anchorA());

                  for (int end = 0; end < 2; end++) {
                     BodyHandle handle = end == 0 ? hinge.bodyA() : hinge.bodyB();
                     boolean first = end == 0 || handle.equals(hinge.bodyA());
                     PhysicsWorld.Entry e = first ? linkx.a : linkx.b;
                     if (e.definition.dynamic() && e.parent == null) {
                        BodyHandle other = first ? hinge.bodyB() : hinge.bodyA();
                        double inertia = this.axisInertia(e, axis, pivot);

                        for (HingeDefinition carried : this.hingesOf(handle)) {
                           if (!carried.id().equals(hinge.id())) {
                              BodyHandle child = carried.bodyA().equals(handle) ? carried.bodyB() : (carried.bodyB().equals(handle) ? carried.bodyA() : null);
                              if (child != null && !child.equals(other)) {
                                 PhysicsWorld.Entry c = this.known(child);
                                 if (c != null && c.definition.dynamic() && c.parent == null) {
                                    boolean spinsFree = Math.abs(this.state(carried.bodyA()).rotation().rotate(carried.axisA()).dot(axis)) > 0.999;
                                    inertia += spinsFree ? this.axisInertia(c, axis, pivot) - this.ownAxisInertia(c, axis) : this.axisInertia(c, axis, pivot);
                                 }
                              }
                           }
                        }

                        for (BodyHandle partner : this.lockedWith(handle)) {
                           if (!partner.equals(other)) {
                              PhysicsWorld.Entry c = this.known(partner);
                              if (c != null && c.definition.dynamic() && c.parent == null) {
                                 inertia += this.axisInertia(c, axis, pivot);
                              }
                           }
                        }

                        e.servoAngular = e.servoAngular + (inertia > 1.0E-12 ? torque / inertia : torque * e.inverseInertiaNorm);
                     }
                  }
               }
            }
         }
      }
   }

   public void setSliceCap(BodyHandle handle, double seconds) {
      this.edit();
      if (Double.isFinite(seconds) && !(seconds < 0.0)) {
         this.entry(handle).sliceCap = seconds;
      } else {
         throw new IllegalArgumentException("Slice cap");
      }
   }

   private double axisInertia(PhysicsWorld.Entry e, ivf.physics.math.Vec3 axis, ivf.physics.math.Vec3 pivot) {
      BodyState state = this.state(e);
      ivf.physics.mass.MassProperties mass = e.aggregate.mass();
      ivf.physics.math.Vec3 r = state.worldPoint(mass.center()).subtract(pivot);
      ivf.physics.math.Vec3 off = r.subtract(axis.multiply(r.dot(axis)));
      return this.ownAxisInertia(e, axis) + mass.mass() * off.dot(off);
   }

   private double ownAxisInertia(PhysicsWorld.Entry e, ivf.physics.math.Vec3 axis) {
      Mat3 i = e.aggregate.mass().inertia();
      ivf.physics.math.Vec3 n = this.state(e).rotation().conjugate().rotate(axis);
      return n.x() * (i.xx() * n.x() + i.xy() * n.y() + i.xz() * n.z())
         + n.y() * (i.yx() * n.x() + i.yy() * n.y() + i.yz() * n.z())
         + n.z() * (i.zx() * n.x() + i.zy() * n.y() + i.zz() * n.z());
   }

   public void step() {
      if (this.topologyBatchDepth != 0) {
         throw new IllegalStateException("Finish topology construction before stepping");
      } else if (this.aggregateDeferralDepth != 0) {
         throw new IllegalStateException("Close the aggregate deferral before stepping");
      } else {
         if (!this.stepHooks.isEmpty()) {
            for (PhysicsWorld.StepHook hook : List.copyOf(this.stepHooks)) {
               if (!this.muted(hook)) {
                  hook.beforeStep(this);
               }
            }
         }

         this.edit();
         this.contacts.clear();
         this.rawContacts.clear();
         this.contactsResolved = false;
         this.previous = this.current;
         this.stepping = true;
         if (this.contactDiagnostics
            || !this.contactCaptureBodies.isEmpty()
            || !this.exclusions.isEmpty()
            || !this.bodyExclusions.isEmpty()
            || !this.privateEntries.isEmpty()
            || !this.ghosts.isEmpty()
            || !this.peerEntries.isEmpty()) {
            PhysicsWorld.CallbackState next = this.callbackState;
            if (this.exclusionsChanged) {
               next = new PhysicsWorld.CallbackState(Set.copyOf(this.exclusions), Set.copyOf(this.bodyExclusions), Set.copyOf(this.elementExclusionPairs));
               this.exclusionsChanged = false;
            }

            this.callbackState = next;
         }

         boolean profile = this.stepProfiling;
         this.lastStepProfile = null;
         long started = profile ? System.nanoTime() : 0L;
         long stage = started;
         long forceCost = 0L;
         long refinementCost = 0L;
         long solverCost = 0L;
         long guardCost = 0L;
         long snapshotCost = 0L;
         long cacheCost = 0L;
         long hookCost = 0L;
         MotionLimit limit = profile ? MotionLimit.fixed(this.config.fixedStep()) : null;
         NativeStepCounters nativeCounters = null;

         try {
            double remaining = this.config.fixedStep();
            this.lastMicrosteps = 0;
            this.gatherLive();
            this.refreshServoEstimates();
            if (PROXIMITY_DISCRETE) {
               this.armContinuousCollision();
            }

            double allowed = this.config.maxSweptDistance() * 0.999;
            if (profile) {
               refinementCost += System.nanoTime() - stage;
            }

            PhysicsWorld.Entry limiter = null;
            double limiterDt = Double.POSITIVE_INFINITY;
            double limiterSpeed = 0.0;
            double limiterOmega = 0.0;

            while (true) {
               if (!(remaining > 0.0)) {
                  this.diagSteps++;
                  this.diagSolves = this.diagSolves + this.lastMicrosteps;
                  if (this.lastMicrosteps > this.diagMicrosteps) {
                     this.diagMicrosteps = this.lastMicrosteps;
                     this.diagBody = limiter == null ? null : limiter.handle.id();
                     this.diagSpeed = limiterSpeed;
                     this.diagOmega = limiterOmega;
                  }
                  break;
               }

               if (++this.lastMicrosteps > this.config.maxMicrosteps()) {
                  throw new IllegalStateException("Motion refinement budget exhausted; time was not skipped");
               }

               if (profile) {
                  stage = System.nanoTime();
               }

               for (PhysicsWorld.Load load : this.loads) {
                  this.apply(load);
               }

               for (ForceGenerator generator : this.generators) {
                  if (!this.muted(generator)) {
                     generator.apply(this);
                  }
               }

               if (profile) {
                  long now = System.nanoTime();
                  forceCost += now - stage;
                  stage = now;
               }

               double dt = remaining;
               double gx = this.config.gravity().x();
               double gy = this.config.gravity().y();
               double gz = this.config.gravity().z();
               if (this.woke) {
                  this.gatherLive();
               }

               for (PhysicsWorld.Entry e : this.live) {
                  if (!e.frozen) {
                     BodyState state = this.state(e);
                     if (!e.asleep || !e.sleepCaptured || e.fx != 0.0 || e.fy != 0.0 || e.fz != 0.0 || e.tx != 0.0 || e.ty != 0.0 || e.tz != 0.0) {
                        if (this.runawaySpeed > 0.0 || e.ownRunawaySpeed > 0.0) {
                           state = this.slowRunaway(e, state);
                        }

                        ivf.physics.math.Vec3 v = e.nativeCenterVelocity;
                        ivf.physics.math.Vec3 w = state.angularVelocity();
                        double speed = Math.sqrt(v.x() * v.x() + v.y() * v.y() + v.z() * v.z());
                        double omega = Math.sqrt(w.x() * w.x() + w.y() * w.y() + w.z() * w.z());
                        requireSpeed(e, speed, omega);
                        ivf.physics.mass.MassProperties mass = e.aggregate.mass();
                        double inverseMass = 1.0 / mass.mass();
                        double ax = e.fx * inverseMass + gx;
                        double ay = e.fy * inverseMass + gy;
                        double az = e.fz * inverseMass + gz;
                        double acceleration = Math.sqrt(ax * ax + ay * ay + az * az);
                        ivf.physics.math.Quat q = state.rotation();
                        double qx = q.x();
                        double qy = q.y();
                        double qz = q.z();
                        double qw = q.w();
                        double r00 = 1.0 - 2.0 * (qy * qy + qz * qz);
                        double r01 = 2.0 * (qx * qy - qz * qw);
                        double r02 = 2.0 * (qx * qz + qy * qw);
                        double r10 = 2.0 * (qx * qy + qz * qw);
                        double r11 = 1.0 - 2.0 * (qx * qx + qz * qz);
                        double r12 = 2.0 * (qy * qz - qx * qw);
                        double r20 = 2.0 * (qx * qz - qy * qw);
                        double r21 = 2.0 * (qy * qz + qx * qw);
                        double r22 = 1.0 - 2.0 * (qx * qx + qy * qy);
                        double lwx = r00 * w.x() + r10 * w.y() + r20 * w.z();
                        double lwy = r01 * w.x() + r11 * w.y() + r21 * w.z();
                        double lwz = r02 * w.x() + r12 * w.y() + r22 * w.z();
                        double ltx = r00 * e.tx + r10 * e.ty + r20 * e.tz;
                        double lty = r01 * e.tx + r11 * e.ty + r21 * e.tz;
                        double ltz = r02 * e.tx + r12 * e.ty + r22 * e.tz;
                        Mat3 inertia = mass.inertia();
                        double iwx = inertia.xx() * lwx + inertia.xy() * lwy + inertia.xz() * lwz;
                        double iwy = inertia.yx() * lwx + inertia.yy() * lwy + inertia.yz() * lwz;
                        double iwz = inertia.zx() * lwx + inertia.zy() * lwy + inertia.zz() * lwz;
                        double bx = ltx - (lwy * iwz - lwz * iwy);
                        double by = lty - (lwz * iwx - lwx * iwz);
                        double bz = ltz - (lwx * iwy - lwy * iwx);
                        Mat3 inverse = e.inverseInertia;
                        double aax = inverse.xx() * bx + inverse.xy() * by + inverse.xz() * bz;
                        double aay = inverse.yx() * bx + inverse.yy() * by + inverse.yz() * bz;
                        double aaz = inverse.zx() * bx + inverse.zy() * by + inverse.zz() * bz;
                        double angularAcceleration = Math.sqrt(aax * aax + aay * aay + aaz * aaz);
                        double servoAngular = e.servoAngular;
                        boolean axial = e.axialSweep || this.backendOptions.axialSweep();
                        double rotationalSpeed = axial ? e.rotationalSweep.speed(new ivf.physics.math.Vec3(lwx, lwy, lwz)) : omega * e.radius;
                        double sweptSpeed = speed + rotationalSpeed;
                        double sweepRadius = axial ? e.rotationalSweep.radius() : e.radius;
                        double sweptAcceleration = acceleration + angularAcceleration * sweepRadius;
                        double bodyAllowed = Math.min(allowed, e.surfaceSweepLimit * 0.999);
                        double safeDt = e.clearAir
                           ? Double.POSITIVE_INFINITY
                           : (
                              sweptAcceleration > 1.0E-12
                                 ? 2.0 * bodyAllowed / (sweptSpeed + Math.sqrt(sweptSpeed * sweptSpeed + 4.0 * sweptAcceleration * bodyAllowed))
                                 : bodyAllowed / Math.max(1.0E-9, sweptSpeed)
                           );
                        dt = Math.min(dt, safeDt);
                        if (profile && safeDt < limit.requestedSeconds()) {
                           limit = new MotionLimit(e.handle.id(), MotionLimit.Cause.SURFACE_SWEEP, safeDt, speed, omega);
                        }

                        double angle = (
                              e.angularAdvanceOverride > 0.0
                                 ? e.angularAdvanceOverride
                                 : Math.min(this.config.maxAngularAdvance(), e.clearAir ? Double.POSITIVE_INFINITY : e.contactAngularAdvance)
                           )
                           * 0.999;
                        double turned = omega;
                        if (axial && e.treadRadius > 0.0 && e.angularAdvanceOverride == 0.0) {
                           turned = Math.min(omega, angle / this.config.fixedStep() + 1.5 * speed / e.treadRadius);
                        }

                        double rotationAcceleration = angularAcceleration + servoAngular;
                        double rotationDt = rotationAcceleration > 1.0E-12
                           ? 2.0 * angle / (turned + Math.sqrt(turned * turned + 4.0 * rotationAcceleration * angle))
                           : angle / Math.max(1.0E-9, turned);
                        dt = Math.min(dt, rotationDt);
                        if (profile && rotationDt < limit.requestedSeconds()) {
                           limit = new MotionLimit(e.handle.id(), MotionLimit.Cause.ANGULAR_ADVANCE, rotationDt, speed, omega);
                        }

                        double speedDt = (1000.0 - speed) / Math.max(1.0E-9, acceleration);
                        double omegaDt = (1000.0 - omega) / Math.max(1.0E-9, rotationAcceleration);
                        dt = Math.min(dt, speedDt);
                        dt = Math.min(dt, omegaDt);
                        double bodyDt = Math.min(Math.min(safeDt, rotationDt), Math.min(speedDt, omegaDt));
                        if (e.sliceCap > 0.0) {
                           dt = Math.min(dt, e.sliceCap);
                           bodyDt = Math.min(bodyDt, e.sliceCap);
                        }

                        if (bodyDt < limiterDt) {
                           limiterDt = bodyDt;
                           limiter = e;
                           limiterSpeed = speed;
                           limiterOmega = omega;
                        }

                        if (profile && speedDt < limit.requestedSeconds()) {
                           limit = new MotionLimit(e.handle.id(), MotionLimit.Cause.LINEAR_SPEED_GUARD, speedDt, speed, omega);
                        }

                        if (profile && omegaDt < limit.requestedSeconds()) {
                           limit = new MotionLimit(e.handle.id(), MotionLimit.Cause.ANGULAR_SPEED_GUARD, omegaDt, speed, omega);
                        }
                     }
                  }
               }

               if (remaining <= dt * 1.000001) {
                  dt = remaining;
               } else {
                  dt = remaining / Math.ceil(remaining / dt);
               }

               if (!(dt >= 1.0E-8)) {
                  throw new IllegalStateException("Required motion slice is too small");
               }

               if (profile) {
                  long now = System.nanoTime();
                  refinementCost += now - stage;
                  stage = now;
               }

               if (this.backendOptions.cacheFlatContacts()) {
                  for (PhysicsWorld.Entry ex : this.movingBodies) {
                     if (ex.parent == null && ex.freshContactGeometry) {
                        this.bodies.notifyShapeChanged(ex.nativeId, ex.shapeCenter, false, EActivation.DontActivate);
                     }
                  }
               }

               if (profile) {
                  long now = System.nanoTime();
                  cacheCost += now - stage;
                  stage = now;
               }

               for (PhysicsWorld.SliceHook hookx : this.sliceHooks) {
                  if (!this.muted(hookx)) {
                     hookx.beforeUpdate(this, dt);
                  }
               }

               if (profile) {
                  hookCost += System.nanoTime() - stage;
               }

               int error = this.system.update(f(dt), 1, this.allocator, this.updateJobs());
               this.stateRevision++;
               if (profile) {
                  long now = System.nanoTime();
                  solverCost += now - stage;
                  stage = now;
               }

               if (error != 0) {
                  throw new IllegalStateException("Backend update error bits: " + error);
               }

               if (profile && NativeDiagnostics.enabled()) {
                  NativeStepCounters counters = NativeStepCounters.from(NativeDiagnostics.read(this.system.targetVa()));
                  nativeCounters = nativeCounters == null ? counters : nativeCounters.peak(counters);
               }

               if (this.woke) {
                  this.gatherLive();
               }

               this.prefetchStates();

               for (PhysicsWorld.Entry exx : this.live) {
                  exx.clearAccumulated();
                  BodyState state = this.state(exx);
                  if ((this.runawaySpeed > 0.0 || exx.ownRunawaySpeed > 0.0) && !exx.frozen) {
                     state = this.slowRunaway(exx, state);
                  }

                  requireSpeed(exx, exx.nativeCenterVelocity.length(), state.angularVelocity().length());
               }

               if (profile) {
                  guardCost += System.nanoTime() - stage;
               }

               remaining -= dt;
            }

            if (profile) {
               stage = System.nanoTime();
            }

            this.step++;
            if (!this.deferSnapshots) {
               this.current = this.captureSnapshot();
            }

            if (profile) {
               long ended = System.nanoTime();
               snapshotCost = ended - stage;
               this.lastStepProfile = new StepProfile(
                  this.step,
                  this.lastMicrosteps,
                  ended - started,
                  forceCost,
                  refinementCost,
                  solverCost,
                  guardCost,
                  snapshotCost,
                  limit,
                  cacheCost,
                  nativeCounters,
                  hookCost
               );
            }
         } catch (Error | RuntimeException var154) {
            this.failed = true;
            throw var154;
         } finally {
            this.stepping = false;
            this.loads.clear();
         }
      }
   }

   private static void requireSpeed(double speed, double omega) {
      if (!(speed < 1000.0) || !(omega < 1000.0)) {
         throw new IllegalStateException("Outside prototype speed range: " + speed + " m/s, " + omega + " rad/s");
      }
   }

   private static void requireSpeed(PhysicsWorld.Entry e, double speed, double omega) {
      if (!(speed < 1000.0) || !(omega < 1000.0)) {
         throw new IllegalStateException(
            "Outside prototype speed range: "
               + speed
               + " m/s, "
               + omega
               + " rad/s (body "
               + e.handle.id()
               + String.format(Locale.ROOT, " at %.1f %.1f %.1f", e.position.xx(), e.position.yy(), e.position.zz())
               + ")"
         );
      }
   }

   private BodyState slowRunaway(PhysicsWorld.Entry e, BodyState state) {
      ivf.physics.math.Vec3 v = e.nativeCenterVelocity;
      ivf.physics.math.Vec3 w = state.angularVelocity();
      double speed = v.length();
      double omega = w.length();
      boolean own = e.ownRunawaySpeed > 0.0;
      double speedLimit = own ? e.ownRunawaySpeed : this.runawaySpeed;
      double omegaLimit = own
         ? Math.min(e.ownRunawayOmega, e.ownRunawayTip / Math.max(e.radius, 0.05))
         : Math.min(this.runawayOmega, this.runawayTip / Math.max(e.radius, 0.05));
      boolean fast = speed > speedLimit * 1.001;
      boolean spin = omega > omegaLimit * 1.001;
      if ((fast || spin) && Double.isFinite(speed) && Double.isFinite(omega)) {
         ivf.physics.math.Vec3 slowedV = fast ? v.multiply(speedLimit / speed) : v;
         ivf.physics.math.Vec3 slowedW = spin ? w.multiply(omegaLimit / omega) : w;
         this.setNativeVelocity(e, slowedV, slowedW);
         this.stateRevision++;
         this.governed++;
         if (this.runaways.size() < 8) {
            this.runaways.add(new PhysicsWorld.Runaway(e.handle.id(), speed, omega, slowedV.length(), slowedW.length()));
         }

         return this.state(e);
      } else {
         return state;
      }
   }

   public void step(int count) {
      if (count < 0) {
         throw new IllegalArgumentException("Negative step count");
      } else {
         for (int i = 0; i < count; i++) {
            this.step();
         }
      }
   }

   public void stepBatch(int count, IntConsumer beforeStep, IntConsumer afterStep) {
      this.edit();
      if (count >= 1 && !this.deferSnapshots) {
         this.deferSnapshots = true;

         try {
            for (int i = 0; i < count; i++) {
               beforeStep.accept(i);
               this.step();
               afterStep.accept(i);
            }
         } finally {
            this.deferSnapshots = false;
            if (!this.failed) {
               this.previous = this.current;
               this.current = this.captureSnapshot();
            }
         }
      } else {
         throw new IllegalArgumentException("Step publication batch");
      }
   }

   private PhysicsWorld.OwnedLeaf ownedLeaf(PhysicsWorld.Entry e, int subShapeId, ivf.physics.math.Vec3 worldPoint) {
      String id = element(e, subShapeId);
      List<ShapeChild> sources = e.mergedSources.get(id);
      if (sources != null) {
         BodyState pose = this.state(e.handle);
         ivf.physics.math.Vec3 point = pose.rotation().conjugate().rotate(worldPoint.subtract(pose.position()));
         double best = Double.POSITIVE_INFINITY;

         for (ShapeChild source : sources) {
            ShapeChild box = CuboidCoalescer.box(source);
            ShapeSpec.Box shape = (ShapeSpec.Box)box.shape();
            ivf.physics.math.Vec3 v = point.subtract(box.position());
            ivf.physics.math.Vec3 h = shape.halfExtents();
            double distance = Math.max(0.0, Math.abs(v.x()) - h.x()) + Math.max(0.0, Math.abs(v.y()) - h.y()) + Math.max(0.0, Math.abs(v.z()) - h.z());
            if (distance < best) {
               best = distance;
               id = source.elementId();
            }
         }
      }

      return e.ownedLeaves.getOrDefault(id, new PhysicsWorld.OwnedLeaf(e.handle, id));
   }

   public long stepIndex() {
      this.check();
      return this.step;
   }

   public long lastStep() {
      return this.step;
   }

   public void continueFrom(long lastStep) {
      this.edit();
      if (lastStep >= 0L && this.step == 0L && this.entries.isEmpty()) {
         this.step = lastStep;
         this.current = this.captureSnapshot();
         this.previous = this.current;
      } else {
         throw new IllegalStateException("Only a fresh world goes on from another");
      }
   }

   public WorldSnapshot capturePoses(Collection<BodyHandle> handles) {
      this.check();
      if (SHARED_CAPTURE && handles instanceof List<BodyHandle> list && handles instanceof RandomAccess) {
         return this.capture(list);
      } else {
         LinkedHashMap<String, BodyState> states = new LinkedHashMap<>(handles.size() * 4 / 3 + 1);

         for (BodyHandle handle : handles) {
            if (states.put(handle.id(), this.state(handle)) != null) {
               throw new IllegalArgumentException("Repeated capture handle");
            }
         }

         return WorldSnapshot.trusted(this.worldId, this.topologyRevision, this.step, this.step * this.config.fixedStep(), states);
      }
   }

   private WorldSnapshot capture(List<BodyHandle> handles) {
      int n = handles.size();
      boolean same = this.capturePlaces != null && this.captureHandles.length == n;

      for (int i = 0; same && i < n; i++) {
         same = handles.get(i) == this.captureHandles[i];
      }

      if (!same || this.captureTopology != (this.captureMoving ? this.movingRevision : this.topologyRevision)) {
         PhysicsWorld.Entry[] found = new PhysicsWorld.Entry[n];
         this.captureMoving = true;

         for (int i = 0; i < n; i++) {
            found[i] = this.entry(handles.get(i));
            this.captureMoving = this.captureMoving & found[i].definition.dynamic();
         }

         if (!same) {
            String[] ids = new String[n];

            for (int i = 0; i < n; i++) {
               ids[i] = handles.get(i).id();
            }

            this.capturePlaces = null;
            WorldSnapshot.Places places = new WorldSnapshot.Places(ids);
            this.captureHandles = handles.toArray(new BodyHandle[0]);
            this.capturePlaces = places;
         }

         this.captureEntries = new PhysicsWorld.PoseSet(found);
         this.captureTopology = this.captureMoving ? this.movingRevision : this.topologyRevision;
      }

      BodyState[] states = this.captureEntries.read();
      return WorldSnapshot.trusted(this.worldId, this.topologyRevision, this.step, this.step * this.config.fixedStep(), this.capturePlaces, states);
   }

   private void movingChanged() {
      this.movingRevision++;
      this.movingPlaces = null;
      this.regather();
   }

   private void groundPlace(PhysicsWorld.Entry e, boolean in) {
      if (in) {
         if (this.groundCount == this.groundIds.length) {
            int n = 2 * this.groundCount;
            this.groundIds = Arrays.copyOf(this.groundIds, n);
            this.groundStates = Arrays.copyOf(this.groundStates, n);
            this.groundEntries = Arrays.copyOf(this.groundEntries, n);
         }

         int i = this.groundCount++;
         this.groundIds[i] = e.handle.id();
         this.groundStates[i] = e.staticState;
         this.groundEntries[i] = e;
         e.groundPlace = i;
      } else {
         int i = e.groundPlace;
         int last = --this.groundCount;
         e.groundPlace = -1;
         if (i != last) {
            this.groundIds[i] = this.groundIds[last];
            this.groundStates[i] = this.groundStates[last];
            this.groundEntries[i] = this.groundEntries[last];
            this.groundEntries[i].groundPlace = i;
         }

         this.groundIds[last] = null;
         this.groundStates[last] = null;
         this.groundEntries[last] = null;
      }

      this.groundLayer = null;
   }

   private WorldSnapshot captureSnapshot() {
      if (!LAYERED_SNAPSHOTS) {
         LinkedHashMap<String, BodyState> states = new LinkedHashMap<>(this.entries.size() * 4 / 3 + 1);
         this.entries.forEach((id, e) -> {
            if (e.privateAccess == null) {
               states.put(id, this.state(e));
            }
         });
         return WorldSnapshot.trusted(this.worldId, this.topologyRevision, this.step, this.step * this.config.fixedStep(), states);
      } else {
         if (this.movingPlaces == null) {
            int n = this.movingBodies.size();
            String[] ids = new String[n];

            for (int i = 0; i < n; i++) {
               ids[i] = this.movingBodies.get(i).handle.id();
            }

            this.movingPoses = new PhysicsWorld.PoseSet(this.movingBodies.toArray(new PhysicsWorld.Entry[0]));
            this.movingPlaces = new WorldSnapshot.Places(ids);
         }

         if (this.groundLayer == null) {
            this.groundLayer = new WorldSnapshot.Ground(Arrays.copyOf(this.groundIds, this.groundCount), Arrays.copyOf(this.groundStates, this.groundCount));
         }

         return WorldSnapshot.trusted(
            this.worldId, this.topologyRevision, this.step, this.step * this.config.fixedStep(), this.movingPlaces, this.movingPoses.read(), this.groundLayer
         );
      }
   }

   private void publishTopology() {
      this.topologyRevision++;
      if (!this.deferSnapshots) {
         if (this.topologyBatchDepth > 0) {
            this.topologyDirty = true;
         } else {
            this.current = this.captureSnapshot();
            this.previous = this.current;
         }
      }
   }

   private void publishRigidChange() {
      if (!this.deferSnapshots) {
         if (this.topologyBatchDepth > 0) {
            this.topologyDirty = true;
         } else {
            this.current = this.captureSnapshot();
            this.previous = this.current;
         }
      }
   }

   public WorldSnapshot snapshot() {
      this.check();
      return this.current;
   }

   private static boolean rigidWith(BodyState root, BodyState state, PhysicsWorld.Entry child) {
      ivf.physics.math.Quat expectedRotation = root.rotation().multiply(child.attachmentRotation);
      ivf.physics.math.Quat rotation = state.rotation();
      double dot = expectedRotation.x() * rotation.x()
         + expectedRotation.y() * rotation.y()
         + expectedRotation.z() * rotation.z()
         + expectedRotation.w() * rotation.w();
      return root.worldPoint(child.attachmentPosition).subtract(state.position()).length() <= 1.0E-4 && Math.abs(dot) >= 0.999999;
   }

   public void seatAttached(Map<BodyHandle, BodyState> poses) {
      this.check();

      for (Map.Entry<BodyHandle, BodyState> pose : poses.entrySet()) {
         PhysicsWorld.Entry e = this.entry(pose.getKey());
         BodyState root = e.parent == null ? null : poses.get(e.parent.handle);
         if (root != null) {
            ivf.physics.math.Vec3 position = root.worldPoint(e.attachmentPosition);
            ivf.physics.math.Quat rotation = root.rotation().multiply(e.attachmentRotation);
            ivf.physics.math.Vec3 centre = position.add(rotation.rotate(e.definition.mass().center()));
            pose.setValue(new BodyState(position, rotation, centre, root.pointVelocity(centre), root.angularVelocity(), pose.getValue().active()));
         }
      }
   }

   public void synchronizeReplica(Map<BodyHandle, BodyState> states, long simulationStep) {
      this.edit();
      if (simulationStep < this.step) {
         throw new IllegalArgumentException("Replica time moved backwards");
      } else {
         long count = this.entries.values().stream().filter(ex -> ex.definition.dynamic()).count();
         if (states.size() != count) {
            throw new IllegalArgumentException("Incomplete replica assembly");
         } else {
            if (!this.weldedHinges.isEmpty()) {
               for (Map.Entry<String, PhysicsWorld.WeldedHinge> weld : List.copyOf(this.weldedHinges.entrySet())) {
                  PhysicsWorld.Entry child = this.entry(weld.getValue().definition().bodyB());
                  if (child.parent != null) {
                     BodyState state = states.get(child.handle);
                     BodyState root = states.get(child.parent.handle);
                     if (state == null || root == null || !rigidWith(root, state, child)) {
                        this.separateHinge(weld.getKey());
                     }
                  }
               }
            }

            for (Map.Entry<BodyHandle, BodyState> value : states.entrySet()) {
               PhysicsWorld.Entry e = this.entry(value.getKey());
               BodyState state = value.getValue();
               if (!e.definition.dynamic()) {
                  throw new IllegalArgumentException("Static replica pose");
               }

               requireSpeed(state.linearVelocity().length(), state.angularVelocity().length());
               ivf.physics.math.Vec3 expected = state.position().add(state.rotation().rotate(e.definition.mass().center()));
               if (expected.subtract(state.centerOfMass()).length() > 1.0E-4) {
                  throw new IllegalArgumentException("Replica COM mismatch");
               }

               if (e.parent != null) {
                  BodyState root = states.get(e.parent.handle);
                  if (root == null || !rigidWith(root, state, e)) {
                     throw new IllegalArgumentException("Replica rigid attachment mismatch");
                  }
               }
            }

            this.previous = this.current;

            for (Map.Entry<BodyHandle, BodyState> value : states.entrySet()) {
               PhysicsWorld.Entry ex = this.entry(value.getKey());
               BodyState statex = value.getValue();
               if (ex.parent == null && !statex.equals(this.state(ex.handle))) {
                  ivf.physics.math.Quat q = statex.rotation();
                  this.bodies
                     .setPositionAndRotation(
                        ex.nativeId,
                        statex.position().x(),
                        statex.position().y(),
                        statex.position().z(),
                        f(q.x()),
                        f(q.y()),
                        f(q.z()),
                        f(q.w()),
                        EActivation.Activate
                     );
                  this.setNativeVelocity(ex, statex.pointVelocity(statex.worldPoint(ex.aggregate.mass().center())), statex.angularVelocity());
               }
            }

            this.stateRevision++;
            this.step = simulationStep;
            this.contacts.clear();
            this.rawContacts.clear();
            this.contactsResolved = true;
            this.current = this.captureSnapshot();
         }
      }
   }

   public WorldSnapshot interpolated(double alpha) {
      this.check();
      return this.previous.interpolate(this.current, alpha);
   }

   public List<ContactEvent> contacts() {
      this.check();
      this.resolveContacts();
      return List.copyOf(this.contacts.values());
   }

   public int lastMicrosteps() {
      this.check();
      return this.lastMicrosteps;
   }

   public void setStepProfiling(boolean enabled) {
      this.edit();
      this.stepProfiling = enabled;
      this.lastStepProfile = null;
   }

   public Optional<StepProfile> lastStepProfile() {
      this.check();
      return Optional.ofNullable(this.lastStepProfile);
   }

   public WorldConfig config() {
      return this.config;
   }

   public BackendOptions backendOptions() {
      return this.backendOptions;
   }

   public double mechanicalEnergy() {
      this.check();
      double total = 0.0;

      for (PhysicsWorld.Entry e : this.entries.values()) {
         if (e.definition.dynamic()) {
            BodyState s = this.state(e.handle);
            ivf.physics.mass.MassProperties mass = e.definition.mass();
            ivf.physics.math.Vec3 localOmega = s.rotation().conjugate().rotate(s.angularVelocity());
            total += 0.5 * mass.mass() * s.linearVelocity().lengthSquared()
               + 0.5 * localOmega.dot(mass.inertia().multiply(localOmega))
               - mass.mass() * this.config.gravity().dot(s.centerOfMass());
         }
      }

      return total;
   }

   public void removeBody(BodyHandle handle) {
      this.extraMassBases.remove(handle.id());
      this.extraMasses.remove(handle.id());
      this.edit();
      PhysicsWorld.Entry e = this.entry(handle);
      this.ghostExempt.remove(handle.id());
      if (this.contactCaptureBodies.contains(e.body.getId())) {
         HashSet<Integer> next = new HashSet<>(this.contactCaptureBodies);
         next.remove(e.body.getId());
         this.contactCaptureBodies = Set.copyOf(next);
      }

      for (PhysicsWorld.Entry child : List.copyOf(e.attachments.values())) {
         this.removeBody(child.handle);
      }

      if (e.definition.dynamic()) {
         for (String id : List.copyOf(this.weldedHinges.keySet())) {
            HingeDefinition d = this.weldedHinges.get(id).definition();
            if (d.bodyA().equals(handle) || d.bodyB().equals(handle)) {
               this.removeJoint(id);
            }
         }
      }

      if (e.parent != null) {
         PhysicsWorld.Entry parent = e.parent;
         BodyState before = this.state(parent.handle);
         parent.attachments.remove(handle.id());
         e.parent = null;
         if (!this.closing && this.aggregateDeferralDepth > 0) {
            this.deferredAggregates.putIfAbsent(parent, before);
         } else if (!this.closing) {
            this.rebuildAggregate(parent);
            this.setNativeVelocity(parent, before.pointVelocity(before.worldPoint(parent.aggregate.mass().center())), before.angularVelocity());
         }

         this.loads.removeIf(load -> load.body().equals(handle));
         this.bodies.destroyBody(e.nativeId);
         this.entries.remove(handle.id());
         this.staticEntries = null;
         this.movingBodies.remove(e);
         this.movingChanged();
         e.close();
         this.stateRevision++;
         if (!this.closing) {
            this.publishTopology();
         }
      } else {
         if (e.joints > 0) {
            for (String idx : List.copyOf(this.joints.keySet())) {
               PhysicsWorld.Joint j = this.joints.get(idx);
               if (j.a().equals(handle) || j.b().equals(handle)) {
                  this.removeJoint(idx);
               }
            }
         }

         this.loads.removeIf(load -> load.body().equals(handle));
         if (!this.closing && !e.definition.dynamic() && e.privateAccess == null) {
            ivf.physics.math.Vec3 c = e.staticState.position();
            double r = e.radius;
            this.wakeRegion(c.subtract(new ivf.physics.math.Vec3(r, r, r)), c.add(new ivf.physics.math.Vec3(r, r, r)));
         }

         this.deferredAggregates.remove(e);
         this.bodies.removeBody(e.nativeId);
         this.bodies.destroyBody(e.nativeId);
         this.entries.remove(handle.id());
         this.staticEntries = null;
         if (e.definition.dynamic()) {
            this.movingBodies.remove(e);
            this.movingChanged();
         } else {
            this.ground(e, false);
         }

         this.nativeEntry(e, false);
         e.close();
         this.releaseSelectiveFilter(e.assemblyGroup);
         boolean wasPrivate = e.privateAccess != null;
         if (wasPrivate) {
            this.privateEntries.remove(e);
         } else if (e.groundPlace >= 0) {
            this.groundPlace(e, false);
         }

         if (e.peerKey != 0) {
            this.peerEntries.remove(e);
         }

         this.ghosts.remove(e);
         if (e.excluded) {
            this.exclusions.removeIf(x -> x.a().equals(handle.id()) || x.b().equals(handle.id()));
            this.bodyExclusions.removeIf(x -> x.a().equals(handle.id()) || x.b().equals(handle.id()));
            this.elementExclusionPairs.removeIf(x -> x.a().equals(handle.id()) || x.b().equals(handle.id()));
            this.exclusionsChanged = true;
         }

         if (!this.closing && (e.excluded || wasPrivate || e.definition.dynamic())) {
            this.refreshContactListener();
         }

         if (!this.closing && !wasPrivate) {
            this.publishTopology();
         }
      }
   }

   public void setClearAir(BodyHandle handle, boolean clear) {
      this.check();
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent != null) {
         e = e.parent;
      }

      if (!e.definition.dynamic()) {
         throw new IllegalArgumentException("Only moving bodies fly");
      } else {
         e.clearAir = clear;
      }
   }

   public boolean clearAir(BodyHandle handle) {
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent != null) {
         e = e.parent;
      }

      return e.clearAir;
   }

   public void limitRunaways(BodyHandle handle, double speed, double omega, double tipSpeed) {
      this.check();
      PhysicsWorld.Entry e = this.entry(handle);
      if (e.parent != null) {
         e = e.parent;
      }

      if (speed == 0.0 && omega == 0.0 && tipSpeed == 0.0) {
         e.ownRunawaySpeed = e.ownRunawayOmega = e.ownRunawayTip = 0.0;
      } else if (speed > 0.0 && speed < 1000.0 && omega > 0.0 && omega < 1000.0 && tipSpeed > 0.0 && tipSpeed < 1000.0) {
         e.ownRunawaySpeed = speed;
         e.ownRunawayOmega = omega;
         e.ownRunawayTip = tipSpeed;
      } else {
         throw new IllegalArgumentException("Runaway limits must be inside the prototype speed range");
      }
   }

   public void impulseInSlice(BodyHandle handle, double ix, double iy, double iz, double px, double py, double pz) {
      if (!this.stepping) {
         throw new IllegalStateException("Slice impulses are valid only inside a physics step");
      } else {
         PhysicsWorld.Entry logical = this.entry(handle);
         PhysicsWorld.Entry e = logical.parent == null ? logical : logical.parent;
         if (e.definition.dynamic() && !e.frozen) {
            this.bodies.addImpulse(e.nativeId, f(ix), f(iy), f(iz), px, py, pz);
            this.stateRevision++;
         }
      }
   }

   public PhysicsWorld.HingeSpring hingeSpring(String hingeId) {
      this.edit();
      PhysicsWorld.Joint joint = this.joints.get(hingeId);
      HingeDefinition d = this.hingeDefinitions.get(hingeId);
      if (!(joint != null && d != null && !this.steeredSuspensions.contains(hingeId) && joint.constraint() instanceof HingeConstraint hinge)) {
         throw new IllegalArgumentException("Unknown hinge: " + hingeId);
      } else if (this.hingeServos.containsKey(hingeId)) {
         throw new IllegalArgumentException("Hinge already has a servo: " + hingeId);
      } else {
         return new PhysicsWorld.HingeSpring(hingeId, joint, hinge, d);
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         if (Thread.currentThread() == this.owner && !this.stepping && this.topologyBatchDepth == 0) {
            this.closing = true;

            for (String id : List.copyOf(this.joints.keySet())) {
               this.removeJoint(id);
            }

            for (PhysicsWorld.Entry e : List.copyOf(this.entries.values())) {
               if (this.entries.containsKey(e.handle.id())) {
                  this.removeBody(e.handle);
               }
            }

            this.system.setContactListener(null);
            this.listener.close();
            this.system.setBodyActivationListener(null);
            this.activations.close();
            this.system.forgetMe();
            this.system.close();
            this.assemblyFilter.close();

            for (GroupFilterTableRef filter : this.selectiveAssemblyFilters.values()) {
               filter.close();
            }

            this.selectiveAssemblyFilters.clear();
            this.allocator.close();
            this.jobs.close();
            if (this.inline != this.jobs) {
               this.inline.close();
            }

            this.broadFilter.close();
            this.layers.close();
            this.pairs.close();
            this.generators.clear();
            this.contacts.clear();
            this.rawContacts.clear();
            this.exclusions.clear();
            this.bodyExclusions.clear();
            this.elementExclusionPairs.clear();
            this.peerEntries.clear();
            this.closed = true;
         } else {
            throw new IllegalStateException("Cannot close world here");
         }
      }
   }

   public final class AggregateDeferral implements AutoCloseable {
      private boolean done;

      @Override
      public void close() {
         PhysicsWorld.this.edit();
         if (!this.done) {
            this.done = true;
            if (--PhysicsWorld.this.aggregateDeferralDepth <= 0) {
               ArrayList<Map.Entry<PhysicsWorld.Entry, BodyState>> pending = new ArrayList<>(PhysicsWorld.this.deferredAggregates.entrySet());
               PhysicsWorld.this.deferredAggregates.clear();

               for (Map.Entry<PhysicsWorld.Entry, BodyState> entry : pending) {
                  PhysicsWorld.Entry parent = entry.getKey();
                  BodyState before = entry.getValue();
                  if (PhysicsWorld.this.entries.get(parent.handle.id()) == parent) {
                     PhysicsWorld.this.rebuildAggregate(parent);
                     PhysicsWorld.this.setNativeVelocity(
                        parent, before.pointVelocity(before.worldPoint(parent.aggregate.mass().center())), before.angularVelocity()
                     );
                  }
               }
            }
         }
      }
   }

   private record BodyExclusion(String a, String b) {
   }

   private static final class Bound extends BodyHandle {
      PhysicsWorld.Entry body;

      Bound(UUID worldId, String id, long generation) {
         super(worldId, id, generation);
      }
   }

   private record CallbackState(Set<PhysicsWorld.Exclusion> leaves, Set<PhysicsWorld.BodyExclusion> bodies, Set<PhysicsWorld.BodyExclusion> leafPairs) {
   }

   private static final class Carried {
      final String host;
      final MassElement base;
      final LinkedHashMap<String, MassElement> items = new LinkedHashMap<>();
      MassElement composed;

      Carried(MassElement base) {
         this.host = base.id();
         this.base = base;
         this.composed = base;
      }
   }

   private final class CompliantSpring {
      final String id;
      final SixDofConstraint constraint;
      final double[] k;
      final double[] c;
      final SpringSettings[] springs = new SpringSettings[3];
      double slice = -1.0;

      CompliantSpring(String id, SixDofConstraint constraint, double[] k, double[] c) {
         this.id = id;
         this.constraint = constraint;
         this.k = k;
         this.c = c;
      }

      void retune(double dt) {
         if (dt != this.slice) {
            this.slice = dt;

            for (int i = 0; i < 3; i++) {
               this.springs[i].setDamping(PhysicsWorld.f(this.c[i] - 0.5 * dt * this.k[i]));
            }
         }
      }
   }

   public record Diagnostics(
      int steps,
      int worstMicrosteps,
      String limitedBy,
      double limitedSpeed,
      double limitedOmega,
      List<PhysicsWorld.Runaway> runaways,
      long runawaysTotal,
      int solves
   ) {
   }

   private static final class Entry implements AutoCloseable {
      final PhysicsWorld world;
      final PhysicsWorld.Bound handle;
      BodyDefinition definition;
      final int nativeId;
      final Body body;
      long birthStep;
      final BodyState staticState;
      double radius;
      RotationalSweepBound rotationalSweep;
      double contactAngularAdvance;
      double angularAdvanceOverride;
      Mat3 inverseInertia;
      double inverseInertiaNorm;
      final double contactMatchDistance;
      BodyDefinition aggregate;
      PhysicsWorld.Entry parent;
      ivf.physics.math.Vec3 attachmentPosition;
      ivf.physics.math.Quat attachmentRotation;
      final Map<String, PhysicsWorld.Entry> attachments = new LinkedHashMap<>();
      Map<String, PhysicsWorld.OwnedLeaf> ownedLeaves = Map.of();
      Map<String, List<ShapeChild>> mergedSources = Map.of();
      boolean mergeCuboids;
      int nativeLeafCount;
      double motorTorqueLimit;
      double servoAngular;
      double sliceCap;
      long capturedRevision = -1L;
      BodyState capturedState;
      BodyState capturedParent;
      ivf.physics.math.Vec3 nativeCenterVelocity = ivf.physics.math.Vec3.ZERO;
      int assemblyGroup;
      PhysicsWorld.PrivateAccess privateAccess;
      volatile int peerKey;
      Map<Long, String> elements;
      final Map<Integer, String> subshapeElements = new ConcurrentHashMap<>();
      final RVec3 position = new RVec3();
      final Quat rotation = new Quat();
      final Vec3 velocity = new Vec3();
      final Vec3 omega = new Vec3();
      final Vec3 force = new Vec3();
      final Vec3 torque = new Vec3();
      final Vec3 shapeCenter = new Vec3();
      boolean freshContactGeometry;
      volatile boolean asleep;
      volatile boolean sleepCaptured;
      boolean frozen;
      boolean continuous = true;
      boolean heldStill;
      boolean excluded;
      int groundPlace = -1;
      int joints;
      double surfaceSweepLimit = Double.POSITIVE_INFINITY;
      boolean axialSweep;
      double treadRadius;
      boolean casting = true;
      volatile PhysicsWorld.GhostRegion[] ghost;
      volatile double ghostFloor = Double.NaN;
      volatile double ghostFloorLow = Double.NaN;
      volatile double[] bandWalls;
      double[] shapeBounds;
      double boundsX;
      double boundsY;
      double boundsZ;
      double halfX;
      double halfY;
      double halfZ;
      double gateX;
      double gateY;
      double gateZ;
      double gateRadius;
      double gateKey;
      boolean nearPeer;
      ivf.physics.math.Vec3 frozenVelocity = ivf.physics.math.Vec3.ZERO;
      ivf.physics.math.Vec3 frozenOmega = ivf.physics.math.Vec3.ZERO;
      boolean clearAir;
      double ownRunawaySpeed;
      double ownRunawayOmega;
      double ownRunawayTip;
      double fx;
      double fy;
      double fz;
      double tx;
      double ty;
      double tz;

      void clearAccumulated() {
         this.fx = this.fy = this.fz = this.tx = this.ty = this.tz = 0.0;
      }

      Entry(PhysicsWorld world, PhysicsWorld.Bound handle, BodyDefinition definition, Body body, Map<Long, String> elements, double contactMatchDistance) {
         this.world = world;
         this.handle = handle;
         this.definition = definition;
         this.body = body;
         this.nativeId = body.getId();
         this.contactMatchDistance = contactMatchDistance;
         this.aggregate = definition;
         this.staticState = definition.dynamic()
            ? null
            : new BodyState(
               definition.position(), definition.rotation(), definition.position(), definition.linearVelocity(), definition.angularVelocity(), false
            );
         this.refreshMassData();
         this.elements = Map.copyOf(elements);
         this.nativeLeafCount = definition.shapes().size();
      }

      void refreshMassData() {
         this.radius = this.aggregate.radiusBound();
         this.rotationalSweep = this.aggregate.dynamic() ? RotationalSweepBound.of(this.aggregate) : null;
         boolean rolling = this.aggregate.shapes().stream().anyMatch(s -> s.shape() instanceof ShapeSpec.Cylinder c && c.contactRadius() > 0.0);
         this.treadRadius = 0.0;
         if (rolling) {
            for (ShapeChild s : this.aggregate.shapes()) {
               if (s.shape() instanceof ShapeSpec.Cylinder c && c.contactRadius() > 0.0) {
                  this.treadRadius = Math.max(this.treadRadius, c.radius());
               }
            }
         }

         this.freshContactGeometry = this.aggregate
            .shapes()
            .stream()
            .anyMatch(sx -> sx.shape() instanceof ShapeSpec.Cylinder || sx.shape() instanceof ShapeSpec.Sphere);
         Vec3 center = this.body.getShape().getCenterOfMass();
         this.shapeCenter.set(center.getX(), center.getY(), center.getZ());
         if (this.aggregate.dynamic()) {
            try (AaBox local = this.body.getShape().getLocalBounds()) {
               Vec3 middle = local.getCenter();
               Vec3 extent = local.getExtent();
               ivf.physics.math.Vec3 shift = this.aggregate.mass().center().subtract(this.definition.mass().center());
               this.boundsX = middle.getX() + shift.x();
               this.boundsY = middle.getY() + shift.y();
               this.boundsZ = middle.getZ() + shift.z();
               this.halfX = extent.getX();
               this.halfY = extent.getY();
               this.halfZ = extent.getZ();
            }
         }

         this.contactAngularAdvance = rolling ? this.contactMatchDistance * 0.8 / this.radius : Double.POSITIVE_INFINITY;
         this.inverseInertia = this.aggregate.dynamic() ? this.aggregate.mass().inertia().inverse() : null;
         Mat3 i = this.inverseInertia;
         this.inverseInertiaNorm = i == null
            ? 0.0
            : Math.sqrt(
               i.xx() * i.xx()
                  + i.xy() * i.xy()
                  + i.xz() * i.xz()
                  + i.yx() * i.yx()
                  + i.yy() * i.yy()
                  + i.yz() * i.yz()
                  + i.zx() * i.zx()
                  + i.zy() * i.zy()
                  + i.zz() * i.zz()
            );
      }

      @Override
      public void close() {
         this.handle.body = null;
         this.body.close();
      }
   }

   private record EquivalentBox(ivf.physics.math.Vec3 center, ShapeSpec.Box shape) {
   }

   private record Exclusion(String a, String elementA, String b, String elementB) {
   }

   public record GhostRegion(double x, double z, double nx, double nz, double behind, double front, double uLow, double uHigh, double top, boolean floors) {
      public GhostRegion(double x, double z, double nx, double nz, double behind, double front, double uLow, double uHigh, double top, boolean floors) {
         for (double v : new double[]{x, z, nx, nz, behind, front, uLow, uHigh, top}) {
            if (!Double.isFinite(v)) {
               throw new IllegalArgumentException("Ghost region");
            }
         }

         if (!(behind < 0.0) && !(front < 0.0) && !(uHigh < uLow) && !(Math.abs(Math.hypot(nx, nz) - 1.0) > 1.0E-6)) {
            this.x = x;
            this.z = z;
            this.nx = nx;
            this.nz = nz;
            this.behind = behind;
            this.front = front;
            this.uLow = uLow;
            this.uHigh = uHigh;
            this.top = top;
            this.floors = floors;
         } else {
            throw new IllegalArgumentException("Ghost region");
         }
      }

      boolean holds(double px, double py, double pz) {
         if (py >= this.top + 0.05) {
            return false;
         } else {
            double s = (px - this.x) * this.nx + (pz - this.z) * this.nz;
            if (!(s < -this.behind) && !(s > this.front)) {
               double u = (px - this.x) * this.nz - (pz - this.z) * this.nx;
               return u >= this.uLow && u <= this.uHigh;
            } else {
               return false;
            }
         }
      }
   }

   public record GroundHit(BodyHandle body, ivf.physics.math.Vec3 point, ivf.physics.math.Vec3 normal, double distance, double friction, boolean dynamic) {
   }

   public final class GroundProbe implements AutoCloseable {
      private final ClosestHitCastRayCollector collector = new ClosestHitCastRayCollector();
      private final RayCastSettings settings = new RayCastSettings();
      private final RayCastSettings solidSettings = new RayCastSettings();
      private final IgnoreMultipleBodiesFilter ignore = new IgnoreMultipleBodiesFilter();
      private final BroadPhaseLayerFilter broad = new BroadPhaseLayerFilter();
      private final ObjectLayerFilter layer = new ObjectLayerFilter();
      private final SpecifiedBroadPhaseLayerFilter terrainBroad = new SpecifiedBroadPhaseLayerFilter(1);
      private final SpecifiedObjectLayerFilter terrainLayer = new SpecifiedObjectLayerFilter(1);
      private final IgnoreMultipleBodiesFilter ignorePrivate = new IgnoreMultipleBodiesFilter();
      private boolean closed;

      private GroundProbe() {
         this.settings.setTreatConvexAsSolid(false);
         this.solidSettings.setTreatConvexAsSolid(true);
      }

      public boolean insideTerrain(ivf.physics.math.Vec3 point) {
         PhysicsWorld.this.check();
         if (this.closed) {
            throw new IllegalStateException("Closed probe");
         } else {
            this.ignorePrivate.clear();
            if (!PhysicsWorld.this.privateEntries.isEmpty()) {
               this.ignorePrivate.reserve(PhysicsWorld.this.privateEntries.size());

               for (PhysicsWorld.Entry p : PhysicsWorld.this.privateEntries) {
                  this.ignorePrivate.ignoreBody(p.nativeId);
               }
            }

            this.collector.reset();

            boolean var8;
            try (RRayCast ray = new RRayCast(point.x(), point.y(), point.z(), 0.0F, -0.02F, 0.0F)) {
               PhysicsWorld.this.system
                  .getNarrowPhaseQuery()
                  .castRay(ray, this.solidSettings, this.collector, this.terrainBroad, this.terrainLayer, this.ignorePrivate);
               var8 = this.collector.hadHit();
            }

            return var8;
         }
      }

      public PhysicsWorld.GroundHit castTerrain(ivf.physics.math.Vec3 origin, ivf.physics.math.Vec3 direction, double length) {
         PhysicsWorld.this.check();
         if (this.closed) {
            throw new IllegalStateException("Closed probe");
         } else if (length > 0.0 && Double.isFinite(length)) {
            this.ignorePrivate.clear();
            if (!PhysicsWorld.this.privateEntries.isEmpty()) {
               this.ignorePrivate.reserve(PhysicsWorld.this.privateEntries.size());

               for (PhysicsWorld.Entry p : PhysicsWorld.this.privateEntries) {
                  this.ignorePrivate.ignoreBody(p.nativeId);
               }
            }

            this.collector.reset();

            PhysicsWorld.GroundHit var11;
            try (RRayCast ray = new RRayCast(
                  origin.x(),
                  origin.y(),
                  origin.z(),
                  PhysicsWorld.f(direction.x() * length),
                  PhysicsWorld.f(direction.y() * length),
                  PhysicsWorld.f(direction.z() * length)
               )) {
               PhysicsWorld.this.system
                  .getNarrowPhaseQuery()
                  .castRay(ray, this.settings, this.collector, this.terrainBroad, this.terrainLayer, this.ignorePrivate);
               var11 = this.result(origin, direction, length);
            }

            return var11;
         } else {
            throw new IllegalArgumentException("Probe length");
         }
      }

      private PhysicsWorld.GroundHit result(ivf.physics.math.Vec3 origin, ivf.physics.math.Vec3 direction, double length) {
         if (!this.collector.hadHit()) {
            return null;
         } else {
            RayCastResult hit = this.collector.getHit();
            double fraction = hit.getFraction();
            PhysicsWorld.Entry found = PhysicsWorld.this.nativeEntry(hit.getBodyId());
            if (found == null) {
               return null;
            } else {
               ivf.physics.math.Vec3 point = origin.add(direction.multiply(length * fraction));
               Vec3 n = found.body.getWorldSpaceSurfaceNormal(hit.getSubShapeId2(), new RVec3(point.x(), point.y(), point.z()));
               ivf.physics.math.Vec3 normal = new ivf.physics.math.Vec3(n.getX(), n.getY(), n.getZ());
               return normal.length() < 1.0E-9
                  ? null
                  : new PhysicsWorld.GroundHit(
                     found.handle, point, normal.normalized(), length * fraction, found.definition.friction(), found.definition.dynamic()
                  );
            }
         }
      }

      public PhysicsWorld.GroundHit cast(ivf.physics.math.Vec3 origin, ivf.physics.math.Vec3 direction, double length, Collection<BodyHandle> ignored) {
         PhysicsWorld.this.check();
         if (this.closed) {
            throw new IllegalStateException("Closed probe");
         } else if (length > 0.0 && Double.isFinite(length)) {
            this.ignore.clear();
            this.ignore.reserve(ignored.size() + PhysicsWorld.this.privateEntries.size() + PhysicsWorld.this.peerEntries.size());
            PhysicsWorld.Entry caller = null;

            for (BodyHandle h : ignored) {
               PhysicsWorld.Entry e = PhysicsWorld.this.entries.get(h.id());
               if (e != null) {
                  PhysicsWorld.Entry root = e.parent == null ? e : e.parent;
                  this.ignore.ignoreBody(root.nativeId);
                  if (caller == null) {
                     caller = root;
                  }
               }
            }

            for (PhysicsWorld.Entry p : PhysicsWorld.this.privateEntries) {
               if (caller == null || !p.privateAccess.admits(caller)) {
                  this.ignore.ignoreBody(p.nativeId);
               }
            }

            if (caller != null && caller.peerKey != 0) {
               for (PhysicsWorld.Entry px : PhysicsWorld.this.peerEntries) {
                  if (px.parent == null && px.peerKey != caller.peerKey) {
                     this.ignore.ignoreBody(px.nativeId);
                  }
               }
            }

            this.collector.reset();

            PhysicsWorld.GroundHit var18;
            try (RRayCast ray = new RRayCast(
                  origin.x(),
                  origin.y(),
                  origin.z(),
                  PhysicsWorld.f(direction.x() * length),
                  PhysicsWorld.f(direction.y() * length),
                  PhysicsWorld.f(direction.z() * length)
               )) {
               PhysicsWorld.this.system.getNarrowPhaseQuery().castRay(ray, this.settings, this.collector, this.broad, this.layer, this.ignore);
               var18 = this.result(origin, direction, length);
            }

            return var18;
         } else {
            throw new IllegalArgumentException("Probe length");
         }
      }

      @Override
      public void close() {
         if (!this.closed) {
            this.closed = true;
            this.collector.close();
            this.settings.close();
            this.solidSettings.close();
            this.ignore.close();
            this.broad.close();
            this.layer.close();
            this.terrainBroad.close();
            this.terrainLayer.close();
            this.ignorePrivate.close();
         }
      }
   }

   public record HeldImpulse(BodyHandle body, ivf.physics.math.Vec3 impulse, ivf.physics.math.Vec3 point) {
   }

   public final class HingeSpring {
      private final String id;
      private final PhysicsWorld.Joint joint;
      private final HingeConstraint hinge;
      private final MotorSettings motor;
      private final SpringSettings spring;
      private final PhysicsWorld.Entry a;
      private final PhysicsWorld.Entry b;
      private final double axisX;
      private final double axisY;
      private final double axisZ;
      private double wx;
      private double wy;
      private double wz;

      private HingeSpring(String id, PhysicsWorld.Joint joint, HingeConstraint hinge, HingeDefinition definition) {
         this.id = id;
         this.joint = joint;
         this.hinge = hinge;
         this.motor = hinge.getMotorSettings();
         this.spring = this.motor.getSpringSettings();
         this.a = PhysicsWorld.this.entry(definition.bodyA());
         this.b = PhysicsWorld.this.entry(definition.bodyB());
         ivf.physics.math.Vec3 axis = definition.axisA();
         this.axisX = axis.x();
         this.axisY = axis.y();
         this.axisZ = axis.z();
         this.spring.setMode(ESpringMode.StiffnessAndDamping);
         this.motor.setTorqueLimit(1.0E9F);
      }

      private void live() {
         PhysicsWorld.this.check();
         if (PhysicsWorld.this.joints.get(this.id) != this.joint) {
            throw new IllegalStateException("Removed hinge: " + this.id);
         }
      }

      public String id() {
         return this.id;
      }

      public double angle() {
         this.live();
         return this.hinge.getCurrentAngle();
      }

      public double rate() {
         this.live();
         BodyState sa = PhysicsWorld.this.state(this.a.handle);
         BodyState sb = PhysicsWorld.this.state(this.b.handle);
         this.worldAxis(sa.rotation());
         ivf.physics.math.Vec3 oa = sa.angularVelocity();
         ivf.physics.math.Vec3 ob = sb.angularVelocity();
         return (ob.x() - oa.x()) * this.wx + (ob.y() - oa.y()) * this.wy + (ob.z() - oa.z()) * this.wz;
      }

      private void worldAxis(ivf.physics.math.Quat q) {
         double qx = q.x();
         double qy = q.y();
         double qz = q.z();
         double qw = q.w();
         double tx = 2.0 * (qy * this.axisZ - qz * this.axisY);
         double ty = 2.0 * (qz * this.axisX - qx * this.axisZ);
         double tz = 2.0 * (qx * this.axisY - qy * this.axisX);
         this.wx = this.axisX + qw * tx + (qy * tz - qz * ty);
         this.wy = this.axisY + qw * ty + (qz * tx - qx * tz);
         this.wz = this.axisZ + qw * tz + (qx * ty - qy * tx);
      }

      public void torqueInSlice(double torque, double dt) {
         this.live();
         if (!PhysicsWorld.this.stepping) {
            throw new IllegalStateException("Slice torques are valid only inside a physics step");
         } else if (Double.isFinite(torque) && dt >= 0.0) {
            this.worldAxis(PhysicsWorld.this.state(this.a.handle).rotation());
            double j = torque * dt;
            PhysicsWorld.Entry eb = this.b.parent == null ? this.b : this.b.parent;
            PhysicsWorld.Entry ea = this.a.parent == null ? this.a : this.a.parent;
            if (eb.definition.dynamic() && !eb.frozen) {
               PhysicsWorld.this.bodies.addAngularImpulse(eb.nativeId, PhysicsWorld.f(j * this.wx), PhysicsWorld.f(j * this.wy), PhysicsWorld.f(j * this.wz));
            }

            if (ea.definition.dynamic() && !ea.frozen) {
               PhysicsWorld.this.bodies
                  .addAngularImpulse(ea.nativeId, PhysicsWorld.f(-j * this.wx), PhysicsWorld.f(-j * this.wy), PhysicsWorld.f(-j * this.wz));
            }

            PhysicsWorld.this.stateRevision++;
         } else {
            throw new IllegalArgumentException("Hinge torque");
         }
      }

      public void set(double rest, double stiffness, double damping) {
         this.live();
         if (stiffness > 0.0 && damping >= 0.0 && Double.isFinite(rest) && Double.isFinite(stiffness) && Double.isFinite(damping)) {
            this.spring.setStiffness(PhysicsWorld.f(stiffness));
            this.spring.setDamping(PhysicsWorld.f(damping));
            this.hinge.setTargetAngle(PhysicsWorld.f(rest));
            if (this.hinge.getMotorState() != EMotorState.Position) {
               this.hinge.setMotorState(EMotorState.Position);
            }
         } else {
            throw new IllegalArgumentException("Hinge spring");
         }
      }

      public void release() {
         this.live();
         this.hinge.setMotorState(EMotorState.Off);
      }

      public void limitTorque(double maximum) {
         this.live();
         if (maximum > 0.0 && Double.isFinite(maximum)) {
            this.motor.setTorqueLimit(PhysicsWorld.f(maximum));
         } else {
            throw new IllegalArgumentException("Hinge spring torque");
         }
      }
   }

   private static final class Joint {
      private final TwoBodyConstraint constraint;
      private final BodyHandle a;
      private final BodyHandle b;
      final PhysicsWorld.Entry bodyA;
      final PhysicsWorld.Entry bodyB;
      BodyState readA;
      BodyState readB;
      double angle;

      Joint(TwoBodyConstraint constraint, PhysicsWorld.Entry a, PhysicsWorld.Entry b) {
         this.constraint = constraint;
         this.bodyA = a;
         this.bodyB = b;
         this.a = a.handle;
         this.b = b.handle;
      }

      TwoBodyConstraint constraint() {
         return this.constraint;
      }

      BodyHandle a() {
         return this.a;
      }

      BodyHandle b() {
         return this.b;
      }
   }

   private record Load(BodyHandle body, ivf.physics.math.Vec3 value, ivf.physics.math.Vec3 point, boolean torque) {
   }

   private record OwnedLeaf(BodyHandle body, String element) {
   }

   private final class PoseSet {
      private final PhysicsWorld.Entry[] entries;
      private BodyState[] last;
      private int stamp;
      private final int[] restless;
      private int count;

      PoseSet(PhysicsWorld.Entry[] entries) {
         this.entries = entries;
         this.restless = new int[entries.length];
      }

      BodyState[] read() {
         int now = PhysicsWorld.this.stirs;
         BodyState[] states;
         if (PhysicsWorld.KEPT_LIVE && this.last != null && this.stamp == now) {
            states = (BodyState[])this.last.clone();
            int kept = 0;

            for (int k = 0; k < this.count; k++) {
               int i = this.restless[k];
               states[i] = PhysicsWorld.this.state(this.entries[i]);
               if (!settled(this.entries[i])) {
                  this.restless[kept++] = i;
               }
            }

            this.count = kept;
         } else {
            states = new BodyState[this.entries.length];
            this.count = 0;

            for (int i = 0; i < states.length; i++) {
               states[i] = PhysicsWorld.this.state(this.entries[i]);
               if (!settled(this.entries[i])) {
                  this.restless[this.count++] = i;
               }
            }
         }

         this.stamp = now;
         return this.last = states;
      }

      private static boolean settled(PhysicsWorld.Entry e) {
         return e.staticState != null || PhysicsWorld.still(e.parent == null ? e : e.parent);
      }
   }

   private record PrivateAccess(int group, Set<Integer> nativeIds) {
      boolean admits(PhysicsWorld.Entry other) {
         PhysicsWorld.Entry root = other.parent == null ? other : other.parent;
         return this.group != 0 && root.assemblyGroup == this.group || this.nativeIds.contains(root.nativeId);
      }
   }

   private record RawContact(int a, int b, int subA, int subB, float x, float y, float z, float depth, float vx, float vy, float vz) {
   }

   public record Runaway(String body, double speed, double omega, double slowedSpeed, double slowedOmega) {
   }

   private static final class Servo {
      HingeServo command;
      final PhysicsWorld.Entry a;
      final PhysicsWorld.Entry b;

      Servo(HingeServo command, PhysicsWorld.Entry a, PhysicsWorld.Entry b) {
         this.command = command;
         this.a = a;
         this.b = b;
      }
   }

   @FunctionalInterface
   public interface SliceHook {
      void beforeUpdate(PhysicsWorld var1, double var2);
   }

   @FunctionalInterface
   public interface StepHook {
      void beforeStep(PhysicsWorld var1);
   }

   public final class TopologyBatch implements AutoCloseable {
      private final int depth;
      private boolean done;

      private TopologyBatch(int depth) {
         this.depth = depth;
      }

      @Override
      public void close() {
         PhysicsWorld.this.edit();
         if (!this.done) {
            if (PhysicsWorld.this.topologyBatchDepth != this.depth) {
               throw new IllegalStateException("Close topology batches inside-out");
            } else {
               this.done = true;
               if (--PhysicsWorld.this.topologyBatchDepth == 0 && PhysicsWorld.this.topologyDirty) {
                  PhysicsWorld.this.current = PhysicsWorld.this.captureSnapshot();
                  PhysicsWorld.this.previous = PhysicsWorld.this.current;
                  PhysicsWorld.this.topologyDirty = false;
               }
            }
         }
      }
   }

   private record WeldedHinge(HingeDefinition definition, double angle, HingeConstraintSettings settings, ivf.physics.math.Vec3 parentCenter) {
   }
}
