package ivf.physics.world;

import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.LinkedHashMap;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;

public final class AttachedBlend {
   private final WorldSnapshot previous;
   private final WorldSnapshot next;
   private final String rootId;
   private final int count;
   private final int root;
   private final String[] ids;
   private final BodyState[] from;
   private final BodyState[] to;
   private final boolean[] unchanged;
   private final double[] offsetFrom;
   private final double[] offsetTo;
   private final Quat[] rotationFrom;
   private final Quat[] rotationTo;
   private final Vec3[] localCenter;
   private final Vec3[] localCenterTo;
   private final boolean[] layoutChanged;
   private final Vec3 rootVelocity;
   private final Vec3 rootOmega;
   private final double rootAngularSpeed;

   public AttachedBlend(WorldSnapshot previous, WorldSnapshot next, String rootId) {
      this.previous = Objects.requireNonNull(previous);
      this.next = Objects.requireNonNull(next);
      this.rootId = rootId;
      if (rootId != null && previous.bodies().containsKey(rootId) && next.bodies().containsKey(rootId)) {
         previous.validateTopology(next);
         this.count = previous.bodies().size();
         this.ids = new String[this.count];
         this.from = new BodyState[this.count];
         this.to = new BodyState[this.count];
         this.unchanged = new boolean[this.count];
         this.offsetFrom = new double[3 * this.count];
         this.offsetTo = new double[3 * this.count];
         this.rotationFrom = new Quat[this.count];
         this.rotationTo = new Quat[this.count];
         this.localCenter = new Vec3[this.count];
         this.localCenterTo = new Vec3[this.count];
         this.layoutChanged = new boolean[this.count];
         int index = 0;
         int rootIndex = -1;

         for (Entry<String, BodyState> entry : previous.bodies().entrySet()) {
            this.ids[index] = entry.getKey();
            this.from[index] = entry.getValue();
            this.to[index] = next.bodies().get(entry.getKey());
            if (entry.getKey().equals(rootId)) {
               rootIndex = index;
            }

            index++;
         }

         this.root = rootIndex;
         BodyState rootFrom = this.from[this.root];
         BodyState rootTo = this.to[this.root];
         Quat inverseFrom = rootFrom.rotation().conjugate();
         Quat inverseTo = rootTo.rotation().conjugate();

         for (int i = 0; i < this.count; i++) {
            BodyState a = this.from[i];
            BodyState b = this.to[i];
            this.unchanged[i] = a == b || a.equals(b);
            this.localCenter[i] = WorldSnapshot.localCenter(a);
            this.localCenterTo[i] = WorldSnapshot.localCenter(b);
            this.layoutChanged[i] = this.localCenter[i].subtract(this.localCenterTo[i]).lengthSquared() > 1.0E-20;
            if (i != this.root) {
               Vec3 start = inverseFrom.rotate(a.position().subtract(rootFrom.position()));
               Vec3 end = inverseTo.rotate(b.position().subtract(rootTo.position()));
               this.offsetFrom[3 * i] = start.x();
               this.offsetFrom[3 * i + 1] = start.y();
               this.offsetFrom[3 * i + 2] = start.z();
               this.offsetTo[3 * i] = end.x();
               this.offsetTo[3 * i + 1] = end.y();
               this.offsetTo[3 * i + 2] = end.z();
               this.rotationFrom[i] = inverseFrom.multiply(a.rotation());
               this.rotationTo[i] = inverseTo.multiply(b.rotation());
            }
         }

         double seconds = next.time() - previous.time();
         if (seconds > 0.0) {
            this.rootVelocity = rootTo.centerOfMass().subtract(rootFrom.centerOfMass()).multiply(1.0 / seconds);
            Quat delta = rootTo.rotation().multiply(rootFrom.rotation().conjugate());
            double length = Math.sqrt(delta.x() * delta.x() + delta.y() * delta.y() + delta.z() * delta.z());
            this.rootAngularSpeed = 2.0 * Math.atan2(length, Math.abs(delta.w())) / seconds;
            this.rootOmega = length < 1.0E-12
               ? Vec3.ZERO
               : new Vec3(delta.x(), delta.y(), delta.z()).multiply((delta.w() < 0.0 ? -1 : 1) * this.rootAngularSpeed / length);
         } else {
            this.rootVelocity = Vec3.ZERO;
            this.rootOmega = Vec3.ZERO;
            this.rootAngularSpeed = 0.0;
         }
      } else {
         throw new IllegalArgumentException("Missing assembly root");
      }
   }

   public WorldSnapshot previous() {
      return this.previous;
   }

   public WorldSnapshot next() {
      return this.next;
   }

   public String rootId() {
      return this.rootId;
   }

   private Vec3 center(int i, double alpha) {
      return this.layoutChanged[i] ? this.localCenter[i].lerp(this.localCenterTo[i], alpha) : this.localCenter[i];
   }

   private static void alpha(double alpha) {
      if (!Double.isFinite(alpha) || alpha < 0.0 || alpha > 1.0) {
         throw new IllegalArgumentException("Interpolation alpha");
      }
   }

   public long stepAt(double alpha) {
      return alpha == 1.0 ? this.next.step() : this.previous.step();
   }

   private double timeAt(double alpha) {
      return alpha == 0.0 ? this.previous.time() : (alpha == 1.0 ? this.next.time() : this.previous.time() + (this.next.time() - this.previous.time()) * alpha);
   }

   public BodyState rootState(double alpha) {
      alpha(alpha);
      return this.blended(this.root, alpha);
   }

   public double rootVerticalSpeed(BodyState hull) {
      return Math.abs(
         this.rootVelocity.y()
            + this.rootOmega.z() * (hull.position().x() - hull.centerOfMass().x())
            - this.rootOmega.x() * (hull.position().z() - hull.centerOfMass().z())
      );
   }

   public double rootAngularSpeed() {
      return this.rootAngularSpeed;
   }

   public BodyState independentState(String id, double alpha) {
      alpha(alpha);

      for (int i = 0; i < this.count; i++) {
         if (this.ids[i].equals(id)) {
            return this.blended(i, alpha);
         }
      }

      throw new IllegalArgumentException("Missing body: " + id);
   }

   private BodyState blended(int i, double alpha) {
      BodyState a = this.from[i];
      BodyState b = this.to[i];
      if (alpha == 0.0 || this.unchanged[i]) {
         return a;
      } else if (alpha == 1.0) {
         return b;
      } else {
         Vec3 localCom = this.center(i, alpha);
         Quat rotation = a.rotation().slerp(b.rotation(), alpha);
         Vec3 center = a.centerOfMass().lerp(b.centerOfMass(), alpha);
         Vec3 position = center.subtract(rotation.rotate(localCom));
         return new BodyState(
            position, rotation, center, a.linearVelocity().lerp(b.linearVelocity(), alpha), a.angularVelocity().lerp(b.angularVelocity(), alpha), a.active()
         );
      }
   }

   public WorldSnapshot at(double alpha) {
      return this.at(alpha, Set.of());
   }

   public WorldSnapshot at(double alpha, Set<String> independent) {
      alpha(alpha);
      Objects.requireNonNull(independent);
      if (alpha == 0.0) {
         return this.previous;
      } else if (alpha == 1.0) {
         return this.next;
      } else {
         BodyState hull = this.blended(this.root, alpha);
         return this.build(alpha, hull, hull.position(), hull.rotation(), true, Set.of(), independent);
      }
   }

   public WorldSnapshot present(double alpha, BodyState hull, Vec3 origin, Quat rotation) {
      alpha(alpha);
      return this.build(alpha, hull, origin, rotation, false, Set.of(), Set.of());
   }

   public WorldSnapshot present(double alpha, BodyState hull, Vec3 origin, Quat rotation, Set<String> supports) {
      alpha(alpha);
      Objects.requireNonNull(supports);
      if (!supports.contains(this.rootId) && this.next.bodies().keySet().containsAll(supports)) {
         return this.build(alpha, hull, origin, rotation, false, supports, Set.of());
      } else {
         throw new IllegalArgumentException("Presentation support bodies");
      }
   }

   private WorldSnapshot build(double alpha, BodyState hull, Vec3 origin, Quat rotation, boolean exactRoot, Set<String> supports, Set<String> independent) {
      LinkedHashMap<String, BodyState> result = new LinkedHashMap<>(this.count * 2);
      double beta = 1.0 - alpha;

      for (int i = 0; i < this.count; i++) {
         if (!independent.isEmpty() && i != this.root && independent.contains(this.ids[i])) {
            result.put(this.ids[i], this.blended(i, alpha));
         } else if (i == this.root) {
            BodyState state = exactRoot
               ? hull
               : new BodyState(
                  origin, rotation, origin.add(rotation.rotate(this.center(i, alpha))), hull.linearVelocity(), hull.angularVelocity(), hull.active()
               );
            result.put(this.ids[i], state);
         } else {
            BodyState a = this.from[i];
            BodyState b = this.to[i];
            Vec3 local = new Vec3(
               this.offsetFrom[3 * i] * beta + this.offsetTo[3 * i] * alpha,
               this.offsetFrom[3 * i + 1] * beta + this.offsetTo[3 * i + 1] * alpha,
               this.offsetFrom[3 * i + 2] * beta + this.offsetTo[3 * i + 2] * alpha
            );
            Quat relative = this.rotationFrom[i].slerp(this.rotationTo[i], alpha);
            Quat world = rotation.multiply(relative);
            Vec3 position = origin.add(rotation.rotate(local));
            if (supports.contains(this.ids[i])) {
               Vec3 contact = hull.position().add(hull.rotation().rotate(local));
               double distance = contact.subtract(position).length();
               if (distance < 0.03) {
                  double t = Math.max(0.0, (distance - 0.01) / 0.02);
                  double weight = 1.0 - t * t * (3.0 - 2.0 * t);
                  position = weight == 1.0 ? contact : position.lerp(contact, weight);
                  Quat contactRotation = hull.rotation().multiply(relative);
                  world = weight == 1.0 ? contactRotation : world.slerp(contactRotation, weight);
               }
            }

            boolean still = this.unchanged[i];
            result.put(
               this.ids[i],
               new BodyState(
                  position,
                  world,
                  position.add(world.rotate(this.center(i, alpha))),
                  still || alpha == 0.0 ? a.linearVelocity() : (alpha == 1.0 ? b.linearVelocity() : a.linearVelocity().lerp(b.linearVelocity(), alpha)),
                  still || alpha == 0.0 ? a.angularVelocity() : (alpha == 1.0 ? b.angularVelocity() : a.angularVelocity().lerp(b.angularVelocity(), alpha)),
                  !still && alpha != 0.0 ? (alpha == 1.0 ? b.active() : a.active()) : a.active()
               )
            );
         }
      }

      return WorldSnapshot.trusted(this.previous.worldId(), this.previous.topologyRevision(), this.stepAt(alpha), this.timeAt(alpha), result);
   }
}
