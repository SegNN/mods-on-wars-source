package ivf.forge;

import ivf.forge.vehicle.VehicleNetwork;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.BodySpatialIndex;
import ivf.physics.bridge.CharacterMover;
import ivf.physics.bridge.CollisionBox;
import ivf.physics.bridge.PhysicsTickClock;
import ivf.physics.bridge.SurfaceAttachment;
import ivf.physics.math.Vec3;
import ivf.physics.world.ForceGenerator;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.ShapeCastHit;
import ivf.physics.world.WorldSnapshot;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.level.LevelEvent.Unload;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ForgeCollisionScene implements AutoCloseable {
   private static final Map<Level, ForgeCollisionScene> SCENES = Collections.synchronizedMap(new IdentityHashMap<>());
   private final Level level;
   private final PhysicsWorld world;
   private final CharacterMover mover;
   private final Map<Entity, ForgeCollisionScene.Standing> standing = new WeakHashMap<>();
   private final Map<Entity, List<BodyHandle>> assemblies = new WeakHashMap<>();
   private final Map<Entity, ForgeAssemblyBinding> bindings = new WeakHashMap<>();
   private List<BodyHandle> targets;
   private int[] pushGroups = new int[0];
   private int pushGroupCount;
   private final BodySpatialIndex spatial = new BodySpatialIndex();
   private PhysicsTickClock.Frame frame;
   private boolean carrying;
   private boolean resolving;
   private boolean closed;
   private Collection<BodyHandle> carryBodies = List.of();
   private final Map<Entity, ForgeCollisionScene.PushBudget> pushBudgets = new WeakHashMap<>();
   private final ForceGenerator standingWeight = this::standingWeight;
   private boolean indexDirty = true;
   private boolean targetsChanged = true;
   private BodyState[] indexStates = new BodyState[0];
   private double[] indexRadii = new double[0];
   private static final boolean STAND = !"false".equals(System.getProperty("ivf.standSkip"));
   private final Map<BodyHandle, CollisionBox> indexBoxes = new LinkedHashMap<>();
   static final double LEAN_INTENT = 0.05;
   static final int LEAN_INTERVAL = 2;
   private long leanTick = -4611686018427387904L;
   private int leanVehicle = -1;
   public static volatile int leanedVehicle = -1;
   public static volatile long leanedSince;
   public static volatile long leanedLast;
   public static final double POSE_TOLERANCE = 0.12;
   static final double STANDING_SLACK = 0.05;
   private static final Logger LOG = LoggerFactory.getLogger(ForgeCollisionScene.class);

   private ForgeCollisionScene(Level level, PhysicsWorld world, Collection<BodyHandle> targets) {
      this.level = level;
      this.world = world;
      this.mover = new CharacterMover(world);
      this.setTargets(targets);
      this.frame = new PhysicsTickClock.Frame(world.snapshot(), world.snapshot());
      if (!level.isClientSide) {
         world.addGenerator(this.standingWeight);
      }
   }

   public static ForgeCollisionScene register(Level level, PhysicsWorld world, Collection<BodyHandle> targets) {
      synchronized (SCENES) {
         if (SCENES.containsKey(level)) {
            throw new IllegalStateException("IVF level already has a collision scene");
         } else {
            ForgeCollisionScene scene = new ForgeCollisionScene(level, world, targets);
            SCENES.put(level, scene);
            return scene;
         }
      }
   }

   public void setTargets(Collection<BodyHandle> bodies) {
      List<BodyHandle> copy = List.copyOf(bodies);

      for (BodyHandle body : copy) {
         if (!this.world.definition(body).dynamic()) {
            throw new IllegalArgumentException("Character target must belong to a dynamic vehicle");
         }
      }

      this.targets = copy;
      this.targetsChanged = true;
      this.indexBoxes.clear();
      this.indexStates = new BodyState[0];
      this.rebuildPushGroups();
      this.rebuildIndex();
   }

   private void rebuildPushGroups() {
      HashMap<BodyHandle, Entity> owners = new HashMap<>();
      this.assemblies.forEach((entity, bodies) -> bodies.forEach(body -> owners.put(body, entity)));
      IdentityHashMap<Entity, Integer> groups = new IdentityHashMap<>();
      this.pushGroups = new int[this.targets.size()];
      this.pushGroupCount = 0;

      for (int i = 0; i < this.targets.size(); i++) {
         Entity owner = owners.get(this.targets.get(i));
         if (owner == null) {
            this.pushGroups[i] = this.pushGroupCount++;
         } else {
            Integer group = groups.get(owner);
            if (group == null) {
               group = this.pushGroupCount++;
               groups.put(owner, group);
            }

            this.pushGroups[i] = group;
         }
      }
   }

   private void rebuildIndex() {
      this.indexDirty = true;
   }

   private BodySpatialIndex index() {
      if (!this.indexDirty) {
         return this.spatial;
      } else {
         this.indexDirty = false;
         boolean moved = this.targetsChanged || this.indexBoxes.size() != this.targets.size();
         if (this.indexStates.length != this.targets.size()) {
            this.indexStates = new BodyState[this.targets.size()];
            this.indexRadii = new double[this.targets.size()];
         }

         for (int i = 0; i < this.indexStates.length; i++) {
            BodyHandle body = this.targets.get(i);
            BodyState state = this.world.state(body);
            double radius = this.world.radiusBound(body);
            if (!STAND || state != this.indexStates[i] || radius != this.indexRadii[i]) {
               this.indexStates[i] = state;
               this.indexRadii[i] = radius;
               CollisionBox box = CollisionBox.centered(state.centerOfMass(), new Vec3(radius, radius, radius));
               if (!moved && !box.equals(this.indexBoxes.get(body))) {
                  moved = true;
               }

               this.indexBoxes.put(body, box);
            }
         }

         if (moved) {
            if (this.indexBoxes.size() != this.targets.size()) {
               HashSet<BodyHandle> keep = new HashSet<>(this.targets);
               this.indexBoxes.keySet().retainAll(keep);
            }

            this.spatial.rebuild(this.indexBoxes);
            this.targetsChanged = false;
         }

         return this.spatial;
      }
   }

   public void bind(ForgeAssemblyBinding binding) {
      if (!this.closed && binding.entity().level() == this.level) {
         List<BodyHandle> bodies = binding.bodies();

         for (BodyHandle body : bodies) {
            this.world.definition(body);

            for (Entry<Entity, List<BodyHandle>> owner : this.assemblies.entrySet()) {
               if (owner.getKey() != binding.entity() && owner.getValue().contains(body)) {
                  throw new IllegalArgumentException("Physical body already bound to another entity");
               }
            }
         }

         LinkedHashSet<BodyHandle> combined = new LinkedHashSet<>(this.targets);
         combined.addAll(bodies);
         this.setTargets(combined);
         this.assemblies.put(binding.entity(), bodies);
         this.bindings.put(binding.entity(), binding);
         this.rebuildPushGroups();
      } else {
         throw new IllegalArgumentException("Assembly level/lifecycle mismatch");
      }
   }

   public void unbind(ForgeAssemblyBinding binding) {
      List<BodyHandle> removed = this.assemblies.remove(binding.entity());
      this.bindings.remove(binding.entity(), binding);
      if (removed != null) {
         this.setTargets(this.targets.stream().filter(b -> !removed.contains(b)).toList());
      }
   }

   public void publish(PhysicsTickClock.Frame tickFrame) {
      if (this.closed) {
         throw new IllegalArgumentException("Scene frame must match current native poses (the scene is closed)");
      } else {
         WorldSnapshot current = this.world.snapshot();
         if (tickFrame.current() != current && !tickFrame.current().equals(current)) {
            throw new IllegalArgumentException("Scene frame must match current native poses: " + mismatch(tickFrame.current(), current));
         } else {
            this.frame = tickFrame;
            this.rebuildIndex();
            this.pushMovingSurfaces();
         }
      }
   }

   private static String mismatch(WorldSnapshot published, WorldSnapshot current) {
      if (!published.worldId().equals(current.worldId())) {
         return "another world";
      } else if (published.topologyRevision() != current.topologyRevision()) {
         return "the topology changed after the step ("
            + published.topologyRevision()
            + " -> "
            + current.topologyRevision()
            + ": a body was welded, separated, added or removed)";
      } else if (published.step() == current.step() && published.time() == current.time()) {
         for (Entry<String, BodyState> entry : published.bodies().entrySet()) {
            BodyState other = current.bodies().get(entry.getKey());
            if (other == null) {
               return entry.getKey() + " is gone from the native world";
            }

            if (!entry.getValue().equals(other)) {
               BodyState a = entry.getValue();
               return entry.getKey()
                  + ": published position "
                  + a.position()
                  + " / native "
                  + other.position()
                  + ", published speed "
                  + a.linearVelocity().length()
                  + " / native "
                  + other.linearVelocity().length()
                  + ", active "
                  + a.active()
                  + "/"
                  + other.active();
            }
         }

         for (String key : current.bodies().keySet()) {
            if (!published.bodies().containsKey(key)) {
               return key + " appeared in the native world";
            }
         }

         return "bodies equal, the snapshots differ otherwise";
      } else {
         return "the world stepped again (" + published.step() + " -> " + current.step() + ")";
      }
   }

   public PhysicsTickClock.Frame frame() {
      return this.frame;
   }

   public static Vec3 drawnFeet(Entity entity, double partial) {
      ForgeCollisionScene scene = scene(entity);
      if (scene != null && scene.level.isClientSide && entity.onGround()) {
         ForgeCollisionScene.Standing support = scene.standing.get(entity);
         if (support != null && support.frameStep() == scene.frame.current().step()) {
            BodyHandle body = support.attachment().body();
            String id = body.id();
            Entity owner = scene.ownerOf(body);
            ForgeAssemblyBinding binding = owner == null ? null : scene.bindings.get(owner);
            BodyState a = scene.frame.previous().bodies().get(id);
            BodyState b = scene.frame.current().bodies().get(id);
            if (binding != null && a != null && b != null) {
               BodyState drawn = binding.rendered(partial).bodies().get(id);
               if (drawn == null) {
                  return null;
               } else {
                  Vec3 before = a.rotation().conjugate().rotate(new Vec3(entity.xo, entity.yo, entity.zo).subtract(a.position()));
                  Vec3 now = b.rotation().conjugate().rotate(ForgeGeometry.physics(entity.position()).subtract(b.position()));
                  return now.subtract(before).length() > 1.0 ? null : drawn.worldPoint(before.add(now.subtract(before).multiply(partial)));
               }
            } else {
               return null;
            }
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private Entity ownerOf(BodyHandle body) {
      for (Entry<Entity, List<BodyHandle>> entry : this.assemblies.entrySet()) {
         if (entry.getValue().contains(body)) {
            return entry.getKey();
         }
      }

      return null;
   }

   private BodyState root(Entity vehicle) {
      ForgeAssemblyBinding binding = this.bindings.get(vehicle);
      return binding == null ? null : this.world.state(binding.root());
   }

   private ForgeCollisionScene.Footing footing(Entity entity, ForgeCollisionScene.Standing support) {
      Entity vehicle = this.ownerOf(support.attachment().body());
      if (vehicle == null) {
         return null;
      } else {
         BodyState hull = this.root(vehicle);
         return hull == null
            ? null
            : new ForgeCollisionScene.Footing(vehicle, hull.rotation().conjugate().rotate(ForgeGeometry.physics(entity.position()).subtract(hull.position())));
      }
   }

   public static ForgeCollisionScene.Footing footing(Entity entity) {
      ForgeCollisionScene scene = scene(entity);
      if (scene != null && entity.onGround()) {
         ForgeCollisionScene.Standing support = scene.standing.get(entity);
         return support == null ? null : scene.footing(entity, support);
      } else {
         return null;
      }
   }

   public static net.minecraft.world.phys.Vec3 onVehicle(Entity entity, Entity vehicle, Vec3 local) {
      ForgeCollisionScene scene = scene(entity);
      if (scene != null && vehicle != null) {
         BodyState hull = scene.root(vehicle);
         return hull == null ? null : ForgeGeometry.minecraft(hull.worldPoint(local));
      } else {
         return null;
      }
   }

   public void standingOnMoving(BiConsumer<Entity, ForgeCollisionScene.Footing> each) {
      for (Entry<Entity, ForgeCollisionScene.Standing> entry : this.standing.entrySet()) {
         Entity entity = entry.getKey();
         if (!entity.isRemoved() && entity.onGround() && this.targets.contains(entry.getValue().attachment().body())) {
            BodyState state = this.world.state(entry.getValue().attachment().body());
            if (state.active()) {
               ForgeCollisionScene.Footing footing = this.footing(entity, entry.getValue());
               if (footing != null) {
                  each.accept(entity, footing);
               }
            }
         }
      }
   }

   public static BodyState drawnHull(Entity vehicle, double partial) {
      ForgeCollisionScene scene = SCENES.get(vehicle.level());
      if (scene != null && scene.world.isOwnerThread()) {
         ForgeAssemblyBinding binding = scene.bindings.get(vehicle);
         return binding == null ? null : binding.rendered(partial).bodies().get(binding.root().id());
      } else {
         return null;
      }
   }

   private Collection<BodyHandle> assemblyOf(BodyHandle body) {
      for (List<BodyHandle> bodies : this.assemblies.values()) {
         if (bodies.contains(body)) {
            return bodies;
         }
      }

      return List.of(body);
   }

   public static String describe(Entity entity) {
      ForgeCollisionScene raw = SCENES.get(entity.level());
      return raw == null
         ? "no scene"
         : "owner thread "
            + raw.world.isOwnerThread()
            + ", scene for entity "
            + (scene(entity) != null)
            + ", standing "
            + raw.standing.keySet().size()
            + ", targets "
            + raw.targets.size()
            + ", near "
            + raw.index().query(ForgeGeometry.physics(entity.getBoundingBox()).expanded(0.5)).size();
   }

   public static SurfaceAttachment standingOn(Entity entity) {
      ForgeCollisionScene scene = scene(entity);
      if (scene == null) {
         return null;
      } else {
         ForgeCollisionScene.Standing support = scene.standing.get(entity);
         return support == null ? null : support.attachment();
      }
   }

   private static ForgeCollisionScene scene(Entity entity) {
      if (entity instanceof LivingEntity && !entity.noPhysics && !entity.isSpectator() && !entity.isPassenger()) {
         ForgeCollisionScene scene = SCENES.get(entity.level());
         return scene != null && scene.world.isOwnerThread() && !scene.assemblies.containsKey(entity) ? scene : null;
      } else {
         return null;
      }
   }

   public static net.minecraft.world.phys.Vec3 clip(Entity entity, net.minecraft.world.phys.Vec3 vanillaMovement) {
      ForgeCollisionScene scene = scene(entity);
      if (scene != null && !scene.resolving) {
         CollisionBox sweptBox = ForgeGeometry.physics(entity.getBoundingBox());
         List<BodyHandle> nearby = scene.index()
            .query(sweptBox.union(sweptBox.moved(ForgeGeometry.physics(vanillaMovement))).expanded(entity.getStepHeight() + 0.82));
         if (nearby.isEmpty()) {
            return vanillaMovement;
         } else {
            List<BodyHandle> selected = scene.carrying ? nearby.stream().filter(b -> !scene.carryBodies.contains(b)).toList() : nearby;
            if (selected.isEmpty()) {
               return vanillaMovement;
            } else {
               CharacterMover.Movement movement = scene.mover
                  .move(
                     ForgeGeometry.physics(entity.getBoundingBox()),
                     ForgeGeometry.physics(vanillaMovement),
                     selected,
                     scene.carrying ? 0.0 : entity.getStepHeight(),
                     entity.onGround(),
                     (box, delta) -> ForgeGeometry.physics(
                        Entity.collideBoundingBox(
                           entity,
                           ForgeGeometry.minecraft(delta),
                           ForgeGeometry.minecraft(box),
                           entity.level(),
                           entity.level().getEntityCollisions(entity, ForgeGeometry.minecraft(box.union(box.moved(delta))).inflate(0.001))
                        )
                     )
                  );
               if (!scene.carrying) {
                  scene.react(entity, ForgeGeometry.physics(vanillaMovement).multiply(20.0), movement.contacts());
                  scene.lean(entity, ForgeGeometry.physics(vanillaMovement), movement.contacts());
               }

               return ForgeGeometry.minecraft(movement.displacement());
            }
         }
      } else {
         return vanillaMovement;
      }
   }

   private void lean(Entity entity, Vec3 wanted, List<ShapeCastHit> contacts) {
      if (this.level.isClientSide && !contacts.isEmpty() && entity instanceof Player && entity.isControlledByLocalInstance() && entity.onGround() && !entity.isShiftKeyDown()) {
         double length = Math.hypot(wanted.x(), wanted.z());
         if (!(length < 0.05)) {
            ForgeCollisionScene.Standing support = this.standing.get(entity);

            for (ShapeCastHit hit : contacts) {
               double h = Math.hypot(hit.normal().x(), hit.normal().z());
               if (!(Math.abs(hit.normal().y()) >= 0.707) && !(h < 0.5)) {
                  double nx = hit.normal().x() / h;
                  double nz = hit.normal().z() / h;
                  if (!(-(wanted.x() * nx + wanted.z() * nz) / length < 0.5)) {
                     Entity owner = this.ownerOf(hit.body());
                     if (owner != null && (support == null || !this.assemblyOf(support.attachment().body()).contains(hit.body()))) {
                        long tick = this.level.getGameTime();
                        if (owner.getId() == this.leanVehicle && tick - this.leanTick < 2L && tick >= this.leanTick) {
                           return;
                        } else {
                           this.leanVehicle = owner.getId();
                           this.leanTick = tick;
                           VehicleNetwork.CHANNEL.sendToServer(new VehicleNetwork.Lean(owner.getId(), (float)(-nx), (float)(-nz)));
                           leaned(owner.getId(), tick);
                           return;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void leaned(int vehicle, long tick) {
      if (vehicle != leanedVehicle || tick - leanedLast > 8L || tick < leanedLast) {
         leanedSince = tick;
      }

      leanedVehicle = vehicle;
      leanedLast = tick;
   }

   public static boolean touching(Entity entity, Entity vehicle, double margin) {
      return touching(entity.level(), entity.getBoundingBox().inflate(margin, 0.0, margin), vehicle);
   }

   public static boolean touching(Level level, AABB place, Entity vehicle) {
      ForgeCollisionScene scene = SCENES.get(level);
      if (scene != null && scene.world.isOwnerThread()) {
         List<BodyHandle> own = scene.assemblies.get(vehicle);
         if (own == null) {
            return false;
         } else {
            CollisionBox box = ForgeGeometry.physics(place);
            List<BodyHandle> selected = null;

            for (BodyHandle body : scene.index().query(box)) {
               if (own.contains(body)) {
                  if (selected == null) {
                     selected = new ArrayList<>();
                  }

                  selected.add(body);
               }
            }

            if (selected == null) {
               return false;
            } else {
               for (ShapeCastHit h : scene.world.castBox(box.center(), box.halfExtents(), Vec3.ZERO, selected)) {
                  if (h.penetrationDepth() > 1.0E-5) {
                     return true;
                  }
               }

               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static boolean hasCollision(CollisionGetter query, Entity entity, AABB bounds) {
      return hasCollision(query, entity, bounds, null);
   }

   public static boolean hasCollision(CollisionGetter query, Entity entity, AABB bounds, Predicate<Entity> passable) {
      if (query instanceof Level level
         && (entity == null || !entity.noPhysics && !entity.isSpectator() && !entity.isPassenger())
         && !(bounds.minX >= bounds.maxX)
         && !(bounds.minY >= bounds.maxY)
         && !(bounds.minZ >= bounds.maxZ)) {
         ForgeCollisionScene scene = SCENES.get(level);
         if (scene != null && scene.world.isOwnerThread()) {
            CollisionBox box = ForgeGeometry.physics(bounds);
            List<BodyHandle> own = scene.assemblies.getOrDefault(entity, List.of());
            List<BodyHandle> nearby = scene.index().query(box.expanded(0.002));
            List<BodyHandle> selected = own.isEmpty() ? nearby : nearby.stream().filter(b -> !own.contains(b)).toList();
            if (passable != null && !selected.isEmpty()) {
               selected = selected.stream().filter(b -> {
                  Entity owner = scene.ownerOf(b);
                  return owner == null || !passable.test(owner);
               }).toList();
            }

            if (selected.isEmpty()) {
               return false;
            } else {
               List<ShapeCastHit> hits = scene.world.castBox(box.center(), box.halfExtents(), Vec3.ZERO, selected);
               boolean player = entity instanceof Player;
               boolean blocked = false;

               for (ShapeCastHit h : hits) {
                  if (!(h.penetrationDepth() <= 1.0E-5) && (!player || !(Math.abs(h.normal().y()) < 0.7) || !(h.penetrationDepth() <= 0.12))) {
                     blocked = true;
                     if (entity != null && Boolean.getBoolean("ivf.poseDebug")) {
                        LOG.info(
                           "pose clearance: {} blocked by {} / {} depth {} normal {} box {}",
                           new Object[]{entity.getName().getString(), h.body().id(), h.elementId(), h.penetrationDepth(), h.normal(), bounds}
                        );
                     }
                  }
               }

               return blocked;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void beforeMove(Entity entity, net.minecraft.world.phys.Vec3 wanted) {
      ForgeCollisionScene scene = scene(entity);
      if (scene != null && !scene.carrying && !scene.resolving) {
         ForgeCollisionScene.Standing support = scene.standing.get(entity);
         if (support != null) {
            if (!scene.targets.contains(support.attachment().body())) {
               scene.standing.remove(entity);
            } else {
               boolean client = !scene.level.isClientSide && entity instanceof Player;
               if (!(wanted.y > 0.0) && (entity.onGround() || client)) {
                  long step = scene.frame.current().step();
                  if (support.frameStep() != step) {
                     if (support.frameStep() != scene.frame.previous().step()) {
                        scene.standing.remove(entity);
                     } else {
                        BodyState a = scene.frame.previous().bodies().get(support.attachment().body().id());
                        BodyState b = scene.frame.current().bodies().get(support.attachment().body().id());
                        if (a != null && b != null) {
                           Vec3 feet = ForgeGeometry.physics(entity.getBoundingBox()).feet();
                           if (feet.subtract(a.worldPoint(support.attachment().localFeet())).length() > 0.1) {
                              scene.standing.remove(entity);
                           } else {
                              Vec3 carry = support.attachment().displacement(a, b);
                              scene.standing.put(entity, new ForgeCollisionScene.Standing(support.attachment(), step));
                              scene.carrying = true;
                              scene.carryBodies = scene.assemblyOf(support.attachment().body());

                              try {
                                 entity.move(MoverType.SELF, ForgeGeometry.minecraft(carry));
                              } finally {
                                 scene.carrying = false;
                                 scene.carryBodies = List.of();
                              }

                              entity.setOnGround(true);
                           }
                        } else {
                           scene.standing.remove(entity);
                        }
                     }
                  }
               } else {
                  scene.release(entity, support);
               }
            }
         }
      }
   }

   public static void afterMove(Entity entity) {
      ForgeCollisionScene scene = scene(entity);
      if (scene != null && !scene.carrying && !scene.resolving) {
         CollisionBox box = ForgeGeometry.physics(entity.getBoundingBox());
         List<BodyHandle> near = scene.index().query(box.expanded(0.01));
         Optional<ShapeCastHit> contact = near.isEmpty() ? Optional.empty() : scene.mover.support(box, near);
         if (contact.isEmpty()) {
            ForgeCollisionScene.Standing previous = scene.standing.get(entity);
            if (previous != null) {
               BodyHandle body = previous.attachment().body();
               if (scene.targets.contains(body) && entity.getDeltaMovement().y <= 0.0) {
                  BodyState pose = scene.world.state(body);
                  if (box.feet().subtract(pose.worldPoint(previous.attachment().localFeet())).length() < 0.05) {
                     scene.standing
                        .put(
                           entity,
                           new ForgeCollisionScene.Standing(
                              new SurfaceAttachment(
                                 body, previous.attachment().elementId(), pose.rotation().conjugate().rotate(box.feet().subtract(pose.position()))
                              ),
                              scene.frame.current().step()
                           )
                        );
                     return;
                  }
               }

               scene.release(entity, previous);
            }
         } else {
            ShapeCastHit hit = contact.get();
            SurfaceAttachment attachment = SurfaceAttachment.at(hit, box.feet(), scene.world.state(hit.body()));
            ForgeCollisionScene.Standing previous = scene.standing.put(entity, new ForgeCollisionScene.Standing(attachment, scene.frame.current().step()));
            if (previous == null) {
               Vec3 platform = attachment.releaseVelocity(scene.world.state(hit.body())).multiply(0.05);
               net.minecraft.world.phys.Vec3 own = entity.getDeltaMovement();
               entity.setDeltaMovement(own.x - platform.x(), own.y, own.z - platform.z());
            }

            if (!scene.level.isClientSide
               && (
                  previous == null
                     || !previous.attachment().body().equals(hit.body())
                     || previous.attachment().localFeet().subtract(attachment.localFeet()).length() > 0.04
               )) {
               scene.world.activate(List.of(hit.body()));
            }
         }
      }
   }

   private static double mass(Entity entity) {
      return entity instanceof Player ? 80.0 : Math.max(16.0, Math.min(400.0, 80.0 * Math.pow(entity.getBbWidth() / 0.6, 2.0)));
   }

   private void react(Entity entity, Vec3 velocity, List<ShapeCastHit> contacts) {
      if (!this.level.isClientSide && !this.resolving && !contacts.isEmpty()) {
         long tick = this.frame.current().step();
         double kilograms = mass(entity);
         ForgeCollisionScene.PushBudget budget = this.pushBudgets.get(entity);
         double remaining = budget != null && budget.tick() == tick
            ? budget.remaining()
            : kilograms * Math.max(1.0, this.world.config().gravity().length()) * 1.1 * 0.05;
         HashSet<BodyHandle> used = new HashSet<>();

         for (ShapeCastHit hit : contacts) {
            if (!(remaining < 1.0E-6) && !(Math.abs(hit.normal().y()) >= 0.707) && used.add(hit.body())) {
               Vec3 normal = new Vec3(hit.normal().x(), 0.0, hit.normal().z()).normalized();
               double approach = -velocity.subtract(this.world.state(hit.body()).pointVelocity(hit.point())).dot(normal);
               double inverse = this.world.inverseEffectiveMass(hit.body(), hit.point(), normal);
               if (!(approach <= 0.0) && inverse != 0.0) {
                  double impulse = Math.min(remaining, approach / (1.0 / kilograms + inverse));
                  this.world.addImpulse(hit.body(), normal.multiply(-impulse), hit.point());
                  remaining -= impulse;
               }
            }
         }

         this.pushBudgets.put(entity, new ForgeCollisionScene.PushBudget(tick, remaining));
      }
   }

   private void standingWeight(PhysicsWorld w) {
      for (Entry<Entity, ForgeCollisionScene.Standing> entry : this.standing.entrySet()) {
         Entity entity = entry.getKey();
         SurfaceAttachment support = entry.getValue().attachment();
         if (!entity.isRemoved() && !entity.isPassenger() && entity.onGround() && this.targets.contains(support.body()) && !w.sleeping(support.body())) {
            w.addForceAtPoint(support.body(), w.config().gravity().multiply(mass(entity)), w.state(support.body()).worldPoint(support.localFeet()));
         }
      }
   }

   private void pushMovingSurfaces() {
      LinkedHashSet<LivingEntity> nearby = new LinkedHashSet<>();
      if (this.level.isClientSide) {
         for (Player player : this.level.players()) {
            if (player.isControlledByLocalInstance() && scene(player) == this) {
               nearby.add(player);
            }
         }
      } else {
         this.collectMovingSurfaceCandidates(nearby);
      }

      for (LivingEntity entity : nearby) {
         if (scene(entity) == this && (!this.level.isClientSide || entity.isControlledByLocalInstance())) {
            beforeMove(entity, new net.minecraft.world.phys.Vec3(0.0, -0.08, 0.0));
            CollisionBox box = ForgeGeometry.physics(entity.getBoundingBox());
            List<BodyHandle> selected = this.index().query(box.expanded(0.01));
            if (!selected.isEmpty()) {
               CharacterMover.Movement movement = this.mover
                  .move(
                     box,
                     Vec3.ZERO,
                     selected,
                     0.0,
                     entity.onGround(),
                     (b, d) -> ForgeGeometry.physics(
                        Entity.collideBoundingBox(
                           entity,
                           ForgeGeometry.minecraft(d),
                           ForgeGeometry.minecraft(b),
                           this.level,
                           this.level.getEntityCollisions(entity, ForgeGeometry.minecraft(b.union(b.moved(d))))
                        )
                     )
                  );
               this.react(entity, ForgeGeometry.physics(entity.getDeltaMovement()).multiply(20.0), movement.contacts());
               if (movement.displacement().lengthSquared() > 1.0E-10) {
                  this.resolving = true;
                  boolean ground = entity.onGround();
                  Vec3 push = movement.displacement();

                  try {
                     entity.move(MoverType.SELF, ForgeGeometry.minecraft(push));
                  } finally {
                     this.resolving = false;
                  }

                  entity.setOnGround(ground || push.y() > 1.0E-9 && push.y() >= Math.hypot(push.x(), push.z()));
                  entity.hasImpulse = true;
               }

               afterMove(entity);
            }
         }
      }
   }

   private void collectMovingSurfaceCandidates(Set<LivingEntity> nearby) {
      AABB[] bounds = new AABB[this.targets.size()];
      AABB[] unions = new AABB[this.pushGroupCount];

      for (int i = 0; i < this.targets.size(); i++) {
         BodyHandle body = this.targets.get(i);
         BodyState state = this.world.state(body);
         if (state.active()) {
            double radius = this.world.radiusBound(body) + 0.8;
            Vec3 p = state.centerOfMass();
            AABB box = new AABB(p.x() - radius, p.y() - radius, p.z() - radius, p.x() + radius, p.y() + radius, p.z() + radius);
            bounds[i] = box;
            int group = this.pushGroups[i];
            unions[group] = unions[group] == null ? box : unions[group].minmax(box);
         }
      }

      ArrayList<List<LivingEntity>> candidates = new ArrayList<>(this.pushGroupCount);

      for (AABB box : unions) {
         boolean compact = box != null && box.maxX - box.minX <= 64.0 && box.maxY - box.minY <= 64.0 && box.maxZ - box.minZ <= 64.0;
         candidates.add(compact ? this.level.getEntitiesOfClass(LivingEntity.class, box, entityx -> scene(entityx) == this) : null);
      }

      for (int ix = 0; ix < bounds.length; ix++) {
         AABB box = bounds[ix];
         if (box != null) {
            List<LivingEntity> selected = candidates.get(this.pushGroups[ix]);
            if (selected == null) {
               selected = this.level.getEntitiesOfClass(LivingEntity.class, box, entityx -> scene(entityx) == this);
            }

            for (LivingEntity entity : selected) {
               if (box.intersects(entity.getBoundingBox())) {
                  nearby.add(entity);
               }
            }
         }
      }
   }

   private void release(Entity entity, ForgeCollisionScene.Standing support) {
      this.standing.remove(entity);
      if (this.targets.contains(support.attachment().body())) {
         Vec3 velocity = support.attachment().releaseVelocity(this.world.state(support.attachment().body())).multiply(0.05);
         entity.setDeltaMovement(entity.getDeltaMovement().add(ForgeGeometry.minecraft(velocity)));
         if (!this.level.isClientSide) {
            this.world.activate(List.of(support.attachment().body()));
         }
      }
   }

   public static void levelUnloaded(Unload event) {
      ForgeCollisionScene scene = SCENES.get(event.getLevel());
      if (scene != null) {
         scene.close();
      }
   }

   @Override
   public void close() {
      if (!this.closed) {
         SCENES.remove(this.level, this);
         this.standing.clear();
         this.assemblies.clear();
         this.bindings.clear();
         this.pushBudgets.clear();
         this.closed = true;
         if (!this.level.isClientSide && !this.world.faulted()) {
            this.world.removeGenerator(this.standingWeight);
         }
      }
   }

   public record Footing(Entity vehicle, Vec3 local) {
   }

   private record PushBudget(long tick, double remaining) {
   }

   private record Standing(SurfaceAttachment attachment, long frameStep) {
   }
}
