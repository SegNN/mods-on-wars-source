package ivf.forge;

import ivf.humvee.TimelineSeam;
import ivf.humvee.VehiclePoseBuffer;
import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.bridge.BodyBoundsCache;
import ivf.physics.bridge.CollisionBox;
import ivf.physics.bridge.PhysicsTickClock;
import ivf.physics.math.Quat;
import ivf.physics.world.AttachedBlend;
import ivf.physics.world.ChassisPresentation;
import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldSnapshot;
import ivf.render.scene.RenderAssembly;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.DoubleSupplier;
import java.util.stream.Collectors;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ForgeAssemblyBinding {
   private CollisionBox previousBounds;
   private final PhysicsWorld world;
   private final Entity entity;
   private final BodyHandle root;
   private final Map<BodyHandle, BodyDefinition> definitions = new LinkedHashMap<>();
   private final Map<BodyHandle, BodyBoundsCache> boundCaches = new LinkedHashMap<>();
   private final List<BodyHandle> handles;
   private final Set<BodyHandle> liveBodies;
   private final List<String> bodyIds;
   private PhysicsTickClock.Frame frame;
   private AttachedBlend blend;
   private final ChassisPresentation presentation = new ChassisPresentation();
   private double renderedPartial = Double.NaN;
   private double renderedClock = Double.NaN;
   private WorldSnapshot rendered;
   private RenderAssembly.Frame renderFrame;
   private VehiclePoseBuffer timeline;
   private DoubleSupplier clientTick;
   private double renderAlpha;
   public static final double OWN_LEAD = Double.parseDouble(System.getProperty("ivf.ownLead", "0.02"));
   private static final boolean CORRECTING = !"false".equals(System.getProperty("ivf.poseCorrection"));
   private VehiclePoseBuffer predicted;
   private double entityReach = Double.POSITIVE_INFINITY;
   private Set<BodyHandle> looseBodies = Set.of();
   private Set<String> looseIds = Set.of();
   private Set<String> presentationSupports = Set.of();
   private boolean building;
   private PhysicsTickClock.Frame whole;
   private static final boolean STAND = !"false".equals(System.getProperty("ivf.standSkip"));
   private BodyState[] stood;
   private BodyDefinition[] stoodAs;
   private int stoodCalls;
   private double placedX;
   private double placedY;
   private double placedZ;
   private float placedYaw;
   private float placedPitch;
   private AABB placedBox;
   private long revision;
   private VehiclePoseBuffer shownFrom;
   private BodyState shownRoot;
   private long shownAt;
   private double shownTick;
   private TimelineSeam seam;

   public void dampedMotion(boolean enabled) {
      this.presentation.dampedMotion(enabled);
   }

   private boolean drivenHere() {
      return this.entity.level().isClientSide && this.entity.getControllingPassenger() instanceof Player p && p.isLocalPlayer();
   }

   private boolean riddenHere() {
      if (!this.entity.level().isClientSide) {
         return false;
      } else {
         for (Entity p : this.entity.getPassengers()) {
            if (p instanceof Player player && player.isLocalPlayer()) {
               return true;
            }
         }

         return false;
      }
   }

   public void renderTimeline(VehiclePoseBuffer timeline, DoubleSupplier clientTick) {
      this.timeline = Objects.requireNonNull(timeline);
      this.clientTick = Objects.requireNonNull(clientTick);
      this.invalidateRendering();
      timeline.root(this.root.id(), this.looseIds);
   }

   public void predictedTimeline(VehiclePoseBuffer frames) {
      if (frames != null && this.clientTick == null) {
         throw new IllegalStateException("Predicted frames need the render clock");
      } else {
         if (this.predicted != frames) {
            this.predicted = frames;
            this.blend = null;
            this.invalidateRendering();
         }
      }
   }

   public void invalidateRendering() {
      this.renderedPartial = Double.NaN;
      this.rendered = null;
      this.renderFrame = null;
   }

   public void entityReach(double metres) {
      if (!(metres > 0.0)) {
         throw new IllegalArgumentException("Entity reach");
      } else {
         this.entityReach = metres;
         this.stood = null;
      }
   }

   public void presentationSupports(Collection<BodyHandle> bodies) {
      if (!bodies.contains(this.root) && this.liveBodies.containsAll(bodies)) {
         this.presentationSupports = bodies.stream().map(BodyHandle::id).collect(Collectors.toUnmodifiableSet());
         this.renderedPartial = Double.NaN;
         this.rendered = null;
         this.renderFrame = null;
      } else {
         throw new IllegalArgumentException("Presentation support handles");
      }
   }

   public void looseBodies(Collection<BodyHandle> bodies) {
      if (this.looseBodies.size() != bodies.size() || !this.looseBodies.containsAll(bodies)) {
         this.looseBodies = Set.copyOf(bodies);
         this.looseIds = this.looseBodies.stream().map(BodyHandle::id).collect(Collectors.toUnmodifiableSet());
         this.renderedPartial = Double.NaN;
         this.rendered = null;
         this.renderFrame = null;
         if (this.timeline != null) {
            this.timeline.root(this.root.id(), this.looseIds);
         }
      }
   }

   public ForgeAssemblyBinding(PhysicsWorld world, Entity entity, BodyHandle root, Collection<BodyHandle> assembly) {
      this.world = Objects.requireNonNull(world);
      this.entity = Objects.requireNonNull(entity);
      this.root = Objects.requireNonNull(root);
      if (entity.canBeCollidedWith()) {
         throw new IllegalArgumentException("Vehicle entity must use IVF detailed collisions, not vanilla solid AABB");
      } else {
         for (BodyHandle handle : assembly) {
            BodyDefinition definition = world.definition(handle);
            if (!definition.dynamic()) {
               throw new IllegalArgumentException("Vehicle assembly includes static terrain");
            }

            if (this.definitions.put(handle, definition) != null) {
               throw new IllegalArgumentException("Repeated assembly body");
            }

            this.boundCaches.put(handle, new BodyBoundsCache());
         }

         if (!this.definitions.containsKey(root)) {
            throw new IllegalArgumentException("Assembly root missing");
         } else {
            this.handles = List.copyOf(this.definitions.keySet());
            this.liveBodies = Set.copyOf(this.handles);
            this.bodyIds = this.handles.stream().map(BodyHandle::id).toList();
            entity.setNoGravity(true);
            this.building = true;

            try {
               this.synchronize(new PhysicsTickClock.Frame(world.snapshot(), world.snapshot()));
            } finally {
               this.building = false;
            }
         }
      }
   }

   public static boolean inWorld(Entity entity) {
      return entity.level().isClientSide || entity.level().getEntity(entity.getId()) == entity;
   }

   private boolean outOfWorld(Vec3 to) {
      return this.building && !inWorld(this.entity) && !SectionPos.of(to).equals(SectionPos.of(this.entity.position()));
   }

   public List<BodyHandle> bodies() {
      return this.handles;
   }

   public Entity entity() {
      return this.entity;
   }

   public BodyHandle root() {
      return this.root;
   }

   public void synchronize(PhysicsTickClock.Frame tickFrame) {
      if (!tickFrame.current().equals(this.world.snapshot())) {
         throw new IllegalArgumentException("Entity frame does not match native physics");
      } else if (!this.stands(tickFrame)) {
         CollisionBox bounds = null;
         CollisionBox own = null;
         BodyState previousPose = tickFrame.previous().bodies().get(this.root.id());
         BodyState pose = tickFrame.current().bodies().get(this.root.id());
         if (pose == null) {
            throw new IllegalArgumentException("Missing assembly pose");
         } else {
            for (Entry<BodyHandle, BodyDefinition> part : this.definitions.entrySet()) {
               BodyDefinition definition = this.world.definition(part.getKey());
               BodyState bodyPose = tickFrame.current().bodies().get(part.getKey().id());
               if (bodyPose == null) {
                  throw new IllegalArgumentException("Missing assembly pose");
               }

               CollisionBox box = this.boundCaches.get(part.getKey()).get(definition, bodyPose);
               bounds = bounds == null ? box : bounds.union(box);
               boolean near = part.getKey().equals(this.root)
                  || box.minimum().add(box.maximum()).multiply(0.5).subtract(pose.position()).length() <= this.entityReach;
               if (near) {
                  own = own == null ? box : own.union(box);
               }
            }

            if (previousPose != null) {
               this.entity.xOld = previousPose.position().x();
               this.entity.yOld = previousPose.position().y();
               this.entity.zOld = previousPose.position().z();
               ivf.physics.math.Vec3 previousForward = previousPose.rotation().rotate(ivf.physics.math.Vec3.Z);
               this.entity.yRotO = (float)Math.toDegrees(Math.atan2(-previousForward.x(), previousForward.z()));
               this.entity.xRotO = (float)Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, -previousForward.y()))));
            }

            ivf.physics.math.Vec3 forward = pose.rotation().rotate(ivf.physics.math.Vec3.Z);
            Vec3 place = ForgeGeometry.minecraft(pose.position());
            if (this.outOfWorld(place)) {
               this.stood = null;
            } else {
               this.entity.setPos(place);
            }

            this.entity.setYRot((float)Math.toDegrees(Math.atan2(-forward.x(), forward.z())));
            this.entity.setXRot((float)Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, -forward.y())))));
            AABB box = ForgeGeometry.minecraft(Objects.requireNonNull(own));
            this.entity.setBoundingBox(this.entity instanceof ForgeAssemblyBinding.PickTarget target ? target.ivfPickBox(box, pose) : box);
            if (this.entity instanceof ForgeAssemblyBinding.CullingTarget targetx) {
               CollisionBox swept = this.previousBounds == null ? bounds : this.previousBounds.union(bounds);
               targetx.ivfCullingBox(ForgeGeometry.minecraft(swept).inflate(1.0, 2.0, 1.0));
            }

            this.previousBounds = bounds;
            this.whole = tickFrame;
            this.frame = null;
            if (!STAND || this.entity.level().isClientSide) {
               this.frame();
            }

            this.renderedPartial = Double.NaN;
            this.rendered = null;
            this.renderFrame = null;
            this.blend = null;
            this.placedX = this.entity.getX();
            this.placedY = this.entity.getY();
            this.placedZ = this.entity.getZ();
            this.placedYaw = this.entity.getYRot();
            this.placedPitch = this.entity.getXRot();
            this.placedBox = this.entity.getBoundingBox();
         }
      }
   }

   private PhysicsTickClock.Frame frame() {
      if (this.frame == null) {
         this.frame = new PhysicsTickClock.Frame(this.whole.previous().select(this.bodyIds), this.whole.current().select(this.bodyIds));
      }

      return this.frame;
   }

   private boolean stands(PhysicsTickClock.Frame tickFrame) {
      if (STAND && !this.entity.level().isClientSide) {
         Map<String, BodyState> before = tickFrame.previous().bodies();
         Map<String, BodyState> now = tickFrame.current().bodies();
         int n = this.handles.size();
         boolean same = true;
         boolean rested = true;
         if (this.stood == null) {
            this.stood = new BodyState[n];
            this.stoodAs = new BodyDefinition[n];
         }

         for (int i = 0; i < n; i++) {
            String id = this.bodyIds.get(i);
            BodyState state = now.get(id);
            BodyDefinition shape = this.world.definition(this.handles.get(i));
            if (state == null || state != this.stood[i] || shape != this.stoodAs[i]) {
               same = false;
               this.stood[i] = state;
               this.stoodAs[i] = shape;
            } else if (rested && before.get(id) != state) {
               rested = false;
            }
         }

         if (!same) {
            this.revision++;
            this.stoodCalls = 0;
            return false;
         } else if (!rested) {
            this.stoodCalls = 0;
            return false;
         } else {
            return ++this.stoodCalls > 1
               && this.entity.getX() == this.placedX
               && this.entity.getY() == this.placedY
               && this.entity.getZ() == this.placedZ
               && this.entity.xOld == this.placedX
               && this.entity.yOld == this.placedY
               && this.entity.zOld == this.placedZ
               && this.entity.getYRot() == this.placedYaw
               && this.entity.getXRot() == this.placedPitch
               && this.entity.yRotO == this.placedYaw
               && this.entity.xRotO == this.placedPitch
               && this.entity.getBoundingBox() == this.placedBox;
         }
      } else {
         return false;
      }
   }

   public long revision() {
      return this.revision;
   }

   public WorldSnapshot rendered(double partialTick) {
      if (Double.isFinite(partialTick) && !(partialTick < 0.0) && !(partialTick > 1.0)) {
         double clock = this.clientTick == null ? 0.0 : this.clientTick.getAsDouble();
         if (this.rendered != null && partialTick == this.renderedPartial && clock == this.renderedClock) {
            return this.rendered;
         } else {
            this.renderAlpha = partialTick;
            VehiclePoseBuffer source = this.predicted != null && this.predicted.ready(this.handles) ? this.predicted : this.timeline;
            if (source != null && source.ready(this.handles)) {
               if (source == this.timeline) {
                  this.timeline.lead(this.drivenHere() ? OWN_LEAD : 0.0);
                  this.timeline.guess(this.riddenHere() ? 1.0 : 0.25);
               }

               source.root(this.root.id(), this.looseIds);
               if (this.timeline != null && this.timeline != source) {
                  this.timeline.root(this.root.id(), this.looseIds);
               }

               VehiclePoseBuffer.Interval interval = source.interval(clock + partialTick);
               this.renderAlpha = interval.alpha();
               if (this.blend == null || this.blend.previous() != interval.previous() || this.blend.next() != interval.current()) {
                  this.blend = new AttachedBlend(interval.previous(), interval.current(), this.root.id());
               }
            } else if (this.blend == null) {
               this.blend = new AttachedBlend(this.frame().previous(), this.frame().current(), this.root.id());
            }

            BodyState hull = this.blend.rootState(this.renderAlpha);
            ChassisPresentation.Pose shown = this.presentation
               .presentRoot(
                  hull,
                  this.blend.stepAt(this.renderAlpha),
                  this.renderAlpha,
                  System.nanoTime(),
                  this.blend.rootVerticalSpeed(hull),
                  this.blend.rootAngularSpeed()
               );
            ivf.physics.math.Vec3 shift = source != null && CORRECTING ? source.correction(clock + partialTick) : null;
            ivf.physics.math.Vec3 origin = shift == null ? shown.origin() : shown.origin().add(shift);
            Quat rotation = shown.rotation();
            long at = System.nanoTime();
            double shownAge = (clock + partialTick - this.shownTick) * 0.05;
            boolean fresh = this.shownRoot != null && at - this.shownAt < 250000000L;
            if (source != this.shownFrom) {
               if (this.shownFrom != null && source != null && fresh) {
                  this.seam = TimelineSeam.between(this.shownRoot, shownAge, origin, rotation, at);
               }

               this.shownFrom = source;
            } else if (this.seam != null && fresh && !this.seam.over(at) && this.seam.leaps(this.shownRoot, shownAge, origin, at)) {
               this.seam = TimelineSeam.between(this.shownRoot, shownAge, origin, rotation, at);
            }

            if (this.seam != null) {
               if (this.seam.over(at)) {
                  this.seam = null;
               } else {
                  origin = this.seam.origin(origin, at);
                  rotation = this.seam.rotation(rotation, at);
               }
            }

            this.rendered = this.blend.present(this.renderAlpha, hull, origin, rotation, this.presentationSupports);
            this.renderedPartial = partialTick;
            this.renderedClock = clock;
            this.shownRoot = this.rendered.bodies().get(this.root.id());
            this.shownAt = at;
            this.shownTick = clock + partialTick;
            if (!this.looseBodies.isEmpty()) {
               LinkedHashMap<String, BodyState> poses = new LinkedHashMap<>(this.rendered.bodies());

               for (BodyHandle body : this.looseBodies) {
                  BodyState a = this.blend.previous().bodies().get(body.id());
                  BodyState b = this.blend.next().bodies().get(body.id());
                  if (b != null) {
                     if (a == null) {
                        poses.put(body.id(), b);
                     } else {
                        poses.put(body.id(), this.blend.independentState(body.id(), this.renderAlpha));
                     }
                  }
               }

               this.rendered = new WorldSnapshot(this.rendered.worldId(), this.rendered.topologyRevision(), this.rendered.step(), this.rendered.time(), poses);
            }

            return this.rendered;
         }
      } else {
         throw new IllegalArgumentException("Partial tick");
      }
   }

   public RenderAssembly.Frame renderFrame(double partialTick) {
      WorldSnapshot snapshot = this.rendered(partialTick);
      if (this.renderFrame == null || this.renderFrame.snapshot() != snapshot) {
         this.renderFrame = new RenderAssembly.Frame(snapshot, this.liveBodies);
      }

      return this.renderFrame;
   }

   public double presentationSupportError(double partialTick) {
      WorldSnapshot actual = this.rendered(partialTick);
      BodyState hull = this.blend.rootState(this.renderAlpha);
      BodyState shown = actual.bodies().get(this.root.id());
      WorldSnapshot mounted = this.blend.present(this.renderAlpha, hull, shown.position(), shown.rotation());
      double maximum = 0.0;

      for (String id : this.presentationSupports) {
         if (!this.looseBodies.stream().anyMatch(h -> h.id().equals(id))) {
            maximum = Math.max(maximum, actual.bodies().get(id).position().subtract(mounted.bodies().get(id).position()).length());
         }
      }

      return maximum;
   }

   public long presentationSourceStepSpan(double partialTick) {
      this.rendered(partialTick);
      return this.blend.next().step() - this.blend.previous().step();
   }

   public double presentationSourceDisplacement(double partialTick) {
      this.rendered(partialTick);
      double maximum = 0.0;

      for (String id : this.bodyIds) {
         BodyState a = this.blend.previous().bodies().get(id);
         BodyState b = this.blend.next().bodies().get(id);
         maximum = Math.max(maximum, a.position().subtract(b.position()).length());

         for (ivf.physics.math.Vec3 point : List.of(ivf.physics.math.Vec3.X, ivf.physics.math.Vec3.Y, ivf.physics.math.Vec3.Z)) {
            maximum = Math.max(maximum, a.worldPoint(point).subtract(b.worldPoint(point)).length());
         }
      }

      return maximum;
   }

   public ForgeAssemblyBinding.PresentationError presentationRootError(double partialTick) {
      WorldSnapshot actual = this.rendered(partialTick);
      BodyState hull = this.blend.rootState(this.renderAlpha);
      BodyState shown = actual.bodies().get(this.root.id());
      Quat a = hull.rotation();
      Quat b = shown.rotation();
      double dot = Math.abs(a.x() * b.x() + a.y() * b.y() + a.z() * b.z() + a.w() * b.w());
      return new ForgeAssemblyBinding.PresentationError(shown.position().subtract(hull.position()).length(), 2.0 * Math.acos(Math.min(1.0, dot)));
   }

   public interface CullingTarget {
      void ivfCullingBox(AABB var1);
   }

   public interface PickTarget {
      AABB ivfPickBox(AABB var1, BodyState var2);
   }

   public record PresentationError(double originMeters, double angleRadians) {
   }
}
