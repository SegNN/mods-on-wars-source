package ivf.humvee;

import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.AttachedBlend;
import ivf.physics.world.WorldSnapshot;
import ivf.render.scene.RenderAssembly;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collection;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;

public final class VehiclePoseBuffer {
   private final Deque<WorldSnapshot> frames = new ArrayDeque<>();
   private Set<BodyHandle> handles = Set.of();
   private double offset;
   public static final double MAX_AHEAD = 0.25;
   public static final double BASE_DELAY = 0.05;
   public static final double MAX_DELAY = 0.3;
   public static final double RIDER_GUESS = 1.0;
   private double guess = 0.25;
   private double minimumDelay = 0.05;
   private double delay = 0.05;
   private double targetDelay = 0.05;
   private double windowMin = Double.POSITIVE_INFINITY;
   private double windowStart = Double.NaN;
   private double lastTick = Double.NaN;
   private boolean serverClock;
   private double lead;
   private static final double MAX_LEAD = 0.06;
   private static final double LEAD_BASE = 0.024;
   private static final double CORRECTION_SECONDS = 0.12;
   private static final double CORRECTION_LIMIT = 0.06;
   private static final double STALL_LIMIT = 1.5;
   private static final double STALL_GUESS = 0.04;
   private double correctionX;
   private double correctionZ;
   private double correctionClock = Double.NaN;
   private final ArrayDeque<double[]> arrivals = new ArrayDeque<>();
   private double drift;
   private double envelope = Double.NaN;
   private double envelopeAt = Double.NaN;
   private static final double CLOCK_WINDOW = 1.5;
   private static final double LATENESS_WINDOW = 10.0;
   private static final double LATENESS_QUANTILE = 0.97;
   private static final double RESERVE_MARGIN = 0.012;
   private static final double MAX_NUDGE = 0.04;
   private static final double NUDGE_SECONDS = 1.2;
   private static final double RATE_SECONDS = 0.25;
   private static final double SNAP = 0.5;
   private static final double WARM_UP = 2.0;
   private static final double WARM_UP_RESERVE = 0.07;
   private double arrivalTick = Double.NaN;
   private double playTick = Double.NaN;
   private double playTime;
   private double playRate = 1.0;
   private boolean local;
   private WorldSnapshot aheadOf;
   private WorldSnapshot ahead;
   private String guessRoot;
   private Set<String> looseParts = Set.of();
   private AttachedBlend blend;
   private RenderAssembly.Frame sampled;
   private double sampledTick = Double.NaN;
   private String sampledRoot;

   public void guess(double seconds) {
      if (seconds >= 0.25 && seconds <= 1.0) {
         if (seconds != this.guess) {
            this.guess = seconds;
            this.aheadOf = null;
            this.ahead = null;
         }
      } else {
         throw new IllegalArgumentException("Pose guess");
      }
   }

   public void riderTimeline() {
      this.serverTimeline();
   }

   public void serverTimeline() {
      this.minimumDelay(0.065);
      this.serverClock = true;
   }

   public void localTimeline() {
      this.local = true;
      this.serverClock = false;
   }

   public void lead(double seconds) {
      if (seconds >= 0.0 && seconds <= 0.06) {
         if (seconds != this.lead) {
            this.lead = seconds;
            this.aheadOf = null;
            this.ahead = null;
         }
      } else {
         throw new IllegalArgumentException("Pose lead");
      }
   }

   public double lead() {
      return this.lead;
   }

   public void minimumDelay(double seconds) {
      if (Double.isFinite(seconds) && !(seconds < 0.05) && !(seconds > 0.3)) {
         this.minimumDelay = seconds;
         this.targetDelay = Math.max(this.targetDelay, seconds);
         if (Double.isNaN(this.lastTick)) {
            this.delay = Math.max(this.delay, seconds);
         }
      } else {
         throw new IllegalArgumentException("Interpolation delay");
      }
   }

   public void root(String rootId, Set<String> loose) {
      if (!Objects.equals(rootId, this.guessRoot) || !this.looseParts.equals(loose)) {
         this.guessRoot = rootId;
         this.looseParts = Set.copyOf(loose);
         this.aheadOf = null;
         this.ahead = null;
      }
   }

   public void accept(WorldSnapshot frame, Set<BodyHandle> bodies, long clientTick) {
      this.accept(List.of(frame), bodies, clientTick);
   }

   public void accept(List<WorldSnapshot> packet, Set<BodyHandle> bodies, long clientTick) {
      this.accept(packet, bodies, (double)clientTick);
   }

   public void accept(List<WorldSnapshot> packet, Set<BodyHandle> bodies, double clientClock) {
      long clientTick = (long)Math.floor(clientClock);
      if (!packet.isEmpty() && packet.size() <= 7) {
         WorldSnapshot last = packet.get(packet.size() - 1);
         WorldSnapshot prior = null;

         for (WorldSnapshot frame : packet) {
            new RenderAssembly.Frame(frame, bodies);
            if (prior != null) {
               prior.validateTopology(frame);
               if (frame.step() <= prior.step() || frame.time() <= prior.time()) {
                  throw new IllegalArgumentException("Pose packet order");
               }
            }

            prior = frame;
         }

         boolean reset = !this.frames.isEmpty() && (!this.frames.peekLast().worldId().equals(last.worldId()) || !this.handles.equals(bodies));
         if (reset || this.frames.isEmpty() || last.step() >= this.frames.peekLast().step()) {
            if (!reset && !this.frames.isEmpty()) {
               try {
                  this.frames.peekLast().validateTopology(last);
               } catch (IllegalArgumentException var17) {
                  reset = true;
               }

               if (!reset && last.step() == this.frames.peekLast().step()) {
                  try {
                     this.frames.peekLast().validateInterval(last);
                  } catch (IllegalArgumentException var16) {
                     reset = true;
                  }
               }
            }

            if (reset || this.frames.isEmpty() || last.step() != this.frames.peekLast().step()) {
               if (reset) {
                  this.frames.clear();
                  this.blend = null;
                  this.aheadOf = this.ahead = null;
                  this.correctionClock = Double.NaN;
                  this.delay = this.targetDelay = this.minimumDelay;
                  this.windowMin = Double.POSITIVE_INFINITY;
                  this.windowStart = this.lastTick = this.arrivalTick = this.playTick = Double.NaN;
                  this.playRate = 1.0;
                  this.arrivals.clear();
                  this.drift = 0.0;
                  this.envelope = this.envelopeAt = Double.NaN;
               }

               WorldSnapshot shownBefore = null;
               double arrivalTime = Double.NaN;
               boolean guessed = false;
               if (this.serverClock && !reset && !this.frames.isEmpty() && !Double.isNaN(this.envelope)) {
                  arrivalTime = this.serverTime(clientClock);
                  shownBefore = this.snapshotAt(arrivalTime);
                  guessed = arrivalTime > this.frames.peekLast().time() + 0.04;
               }

               if (this.serverClock) {
                  this.measure(last.time(), clientClock * 0.05);
               }

               if (this.frames.isEmpty()) {
                  this.offset = last.time() - clientTick * 0.05;
               } else if (this.serverClock) {
                  double elapsed = Double.isNaN(this.arrivalTick) ? 0.0 : Math.max(0.0, (clientTick - this.arrivalTick) * 0.05);
                  this.offset = Math.max(last.time() - clientTick * 0.05, this.offset - 0.5 * elapsed);
               }

               this.arrivalTick = clientTick;

               for (WorldSnapshot frame : packet) {
                  if (this.frames.isEmpty() || frame.step() > this.frames.peekLast().step()) {
                     this.frames.addLast(frame);
                  }
               }

               this.handles = Set.copyOf(bodies);
               this.sampled = null;

               while (this.frames.size() > 73 || this.frames.size() > 2 && last.time() - this.frames.peekFirst().time() > 0.6000001) {
                  this.frames.removeFirst();
               }

               if (shownBefore != null) {
                  this.learn(shownBefore, this.snapshotAt(arrivalTime), clientClock, guessed);
               }
            }
         }
      } else {
         throw new IllegalArgumentException("Pose packet budget");
      }
   }

   private WorldSnapshot snapshotAt(double time) {
      VehiclePoseBuffer.Interval interval = this.at(time);
      return interval.previous() != interval.current() && interval.alpha() != 0.0
         ? interval.previous().interpolate(interval.current(), interval.alpha())
         : interval.previous();
   }

   private void learn(WorldSnapshot before, WorldSnapshot after, double clientClock, boolean stalled) {
      double carriedX = 0.0;
      double carriedZ = 0.0;
      if (!Double.isNaN(this.correctionClock)) {
         double w = Math.exp(-Math.max(0.0, clientClock - this.correctionClock) * 0.05 / 0.12);
         carriedX = this.correctionX * w;
         carriedZ = this.correctionZ * w;
      }

      double x = 0.0;
      double z = 0.0;
      int n = 0;

      for (Entry<String, BodyState> entry : before.bodies().entrySet()) {
         BodyState now = after.bodies().get(entry.getKey());
         if (now != null) {
            x += entry.getValue().position().x() - now.position().x();
            z += entry.getValue().position().z() - now.position().z();
            n++;
         }
      }

      if (n == 0) {
         this.correctionClock = Double.NaN;
      } else {
         x /= n;
         z /= n;
         if (!(Math.hypot(x, z) > (stalled ? 1.5 : 0.06)) && !(Math.hypot(x + carriedX, z + carriedZ) > 1.5)) {
            x += carriedX;
            z += carriedZ;
            this.correctionX = x;
            this.correctionZ = z;
            this.correctionClock = clientClock;
         } else {
            this.correctionClock = Double.NaN;
         }
      }
   }

   public Vec3 correction(double clientClock) {
      if (Double.isNaN(this.correctionClock)) {
         return null;
      } else {
         double w = Math.exp(-Math.max(0.0, clientClock - this.correctionClock) * 0.05 / 0.12);
         if (w < 0.01) {
            this.correctionClock = Double.NaN;
            return null;
         } else {
            return new Vec3(this.correctionX * w, 0.0, this.correctionZ * w);
         }
      }
   }

   public boolean ready() {
      return !this.frames.isEmpty();
   }

   public double newestTime() {
      return this.frames.isEmpty() ? Double.NaN : this.frames.peekLast().time();
   }

   public void clear() {
      this.correctionClock = Double.NaN;
      this.frames.clear();
      this.handles = Set.of();
      this.blend = null;
      this.sampled = null;
      this.sampledTick = Double.NaN;
      this.sampledRoot = null;
      this.aheadOf = this.ahead = null;
      this.delay = this.targetDelay = this.minimumDelay;
      this.windowMin = Double.POSITIVE_INFINITY;
      this.windowStart = this.lastTick = this.arrivalTick = this.playTick = Double.NaN;
      this.playRate = 1.0;
      this.arrivals.clear();
      this.drift = 0.0;
      this.envelope = this.envelopeAt = Double.NaN;
   }

   private void measure(double serverTime, double clientSeconds) {
      this.arrivals.addLast(new double[]{clientSeconds, serverTime - clientSeconds});

      while (clientSeconds - ((double[])this.arrivals.peekFirst())[0] > 10.0) {
         this.arrivals.removeFirst();
      }

      double span = clientSeconds - this.arrivals.peekFirst()[0];
      this.drift = 0.0;
      if (span > 0.75 && this.arrivals.size() > 8) {
         double n = 0.0;
         double st = 0.0;
         double so = 0.0;
         double stt = 0.0;
         double sto = 0.0;

         for (double[] a : this.arrivals) {
            double t = a[0] - clientSeconds;
            n++;
            st += t;
            so += a[1];
            stt += t * t;
            sto += t * a[1];
         }

         double d = n * stt - st * st;
         if (d > 1.0E-12) {
            this.drift = Math.max(-0.6, Math.min(0.25, (n * sto - st * so) / d));
         }
      }

      this.envelope = Double.NEGATIVE_INFINITY;

      for (double[] a : this.arrivals) {
         if (clientSeconds - a[0] <= 1.5) {
            this.envelope = Math.max(this.envelope, a[1] + this.drift * (clientSeconds - a[0]));
         }
      }

      this.envelopeAt = clientSeconds;
      double[] late = new double[this.arrivals.size()];
      int i = 0;

      for (double[] ax : this.arrivals) {
         late[i++] = Math.max(0.0, this.envelope - this.drift * (clientSeconds - ax[0]) - ax[1]);
      }

      Arrays.sort(late);
      double reserve = late[Math.min(late.length - 1, (int)Math.floor(late.length * 0.97))];
      if (span < 2.0) {
         reserve = Math.max(reserve, 0.07 * (1.0 - span / 2.0));
      }

      this.delay = this.targetDelay = Math.max(this.minimumDelay, Math.min(0.3, 0.05 + reserve + 0.012));
   }

   public double delay() {
      return this.delay;
   }

   public boolean ready(Collection<BodyHandle> bodies) {
      return this.ready() && this.handles.size() == bodies.size() && this.handles.containsAll(bodies);
   }

   private AttachedBlend blend(WorldSnapshot a, WorldSnapshot b, String rootId) {
      if (this.blend == null || this.blend.previous() != a || this.blend.next() != b || !this.blend.rootId().equals(rootId)) {
         this.blend = new AttachedBlend(a, b, rootId);
      }

      return this.blend;
   }

   public RenderAssembly.Frame sample(double clientTick) {
      return this.sample(clientTick, null);
   }

   public RenderAssembly.Frame sample(double clientTick, String rootId) {
      if (!this.ready()) {
         throw new IllegalStateException("No network physics poses");
      } else if (this.sampled != null && this.sampledTick == clientTick && Objects.equals(this.sampledRoot, rootId)) {
         return this.sampled;
      } else {
         this.sampled = this.sampleUncached(clientTick, rootId);
         this.sampledTick = clientTick;
         this.sampledRoot = rootId;
         return this.sampled;
      }
   }

   private RenderAssembly.Frame sampleUncached(double clientTick, String rootId) {
      VehiclePoseBuffer.Interval interval = this.interval(clientTick);
      WorldSnapshot a = interval.previous();
      WorldSnapshot b = interval.current();
      double alpha = interval.alpha();
      return new RenderAssembly.Frame(
         a == b ? a : (rootId == null ? a.interpolate(b, alpha) : this.blend(a, b, rootId).at(alpha, this.looseParts)), this.handles
      );
   }

   private void adapt(double clientTick) {
      if (Double.isNaN(this.lastTick) || !(clientTick <= this.lastTick)) {
         if (!Double.isNaN(this.lastTick)) {
            double ticks = clientTick - this.lastTick;
            if (ticks > 6.0) {
               this.windowMin = Double.POSITIVE_INFINITY;
               this.windowStart = Double.NaN;
            } else if (ticks > 0.0) {
               double seconds = ticks * 0.05;
               this.delay = this.delay + Math.max(-0.015 * seconds, Math.min(0.1 * seconds, this.targetDelay - this.delay));
            }
         }

         this.lastTick = clientTick;
         if (!this.frames.isEmpty()) {
            double lead = this.frames.peekLast().time() - (clientTick * 0.05 + this.offset - this.delay);
            if (Double.isNaN(this.windowStart)) {
               this.windowStart = clientTick;
            }

            this.windowMin = Math.min(this.windowMin, lead);
            if (clientTick - this.windowStart >= 40.0) {
               if (this.windowMin < 0.02) {
                  this.targetDelay = Math.min(0.3, this.targetDelay + 0.04);
               } else if (this.windowMin > 0.08) {
                  this.targetDelay = Math.max(this.minimumDelay, this.targetDelay - 0.03);
               }

               this.windowMin = Double.POSITIVE_INFINITY;
               this.windowStart = clientTick;
            }
         }
      }
   }

   private static WorldSnapshot extrapolate(WorldSnapshot a, WorldSnapshot b, double dt, String rootId, Set<String> loose) {
      double span = b.time() - a.time();
      if (span <= 1.0E-6) {
         return b;
      } else {
         LinkedHashMap<String, BodyState> result = new LinkedHashMap<>();
         BodyState rootA = rootId == null ? null : a.bodies().get(rootId);
         BodyState rootB = rootId == null ? null : b.bodies().get(rootId);
         BodyState rootAhead = rootA != null && rootB != null ? extrapolate(rootA, rootB, span, dt) : null;
         b.bodies().forEach((id, sb) -> {
            BodyState sa = a.bodies().get(id);
            if (rootAhead != null && !id.equals(rootId) && !loose.contains(id) && sa != null) {
               // A pin follows a curved route around the sprocket. Extrapolating each
               // pad along its last tangent for 250-1000 ms makes an intact belt fly apart
               // on packet starvation. Carry its last connected shape with the hull.
               BodyState relative=toRoot(sb,rootB);
               if (id.contains("/link/") || id.contains("/roller/"))
                  result.put(id,fromRoot(relative,rootAhead));
               else result.put(id,fromRoot(extrapolate(toRoot(sa, rootA),relative,span,dt),rootAhead));
            } else {
               result.put(id, sa == null ? sb : extrapolate(sa, sb, span, dt));
            }
         });
         return new WorldSnapshot(b.worldId(), b.topologyRevision(), b.step() + (long)Math.ceil(dt * 120.0), b.time() + dt, result);
      }
   }

   private static BodyState toRoot(BodyState s, BodyState root) {
      Quat inverse = root.rotation().conjugate();
      return new BodyState(
         inverse.rotate(s.position().subtract(root.position())),
         inverse.multiply(s.rotation()),
         inverse.rotate(s.centerOfMass().subtract(root.position())),
         inverse.rotate(s.linearVelocity().subtract(root.linearVelocity())),
         inverse.rotate(s.angularVelocity().subtract(root.angularVelocity())),
         s.active()
      );
   }

   private static BodyState fromRoot(BodyState s, BodyState root) {
      Quat r = root.rotation();
      return new BodyState(
         root.position().add(r.rotate(s.position())),
         r.multiply(s.rotation()),
         root.position().add(r.rotate(s.centerOfMass())),
         root.linearVelocity().add(r.rotate(s.linearVelocity())),
         root.angularVelocity().add(r.rotate(s.angularVelocity())),
         s.active()
      );
   }

   private static BodyState extrapolate(BodyState sa, BodyState sb, double span, double dt) {
      double k = dt / span;
      if (sa.equals(sb)) {
         return sb;
      } else {
         Vec3 localCom = sb.rotation().conjugate().rotate(sb.centerOfMass().subtract(sb.position()));
         Vec3 velocity = sb.centerOfMass().subtract(sa.position().add(sa.rotation().rotate(localCom))).multiply(1.0 / span);
         Vec3 center = sb.centerOfMass().add(velocity.multiply(dt));
         Quat delta = sb.rotation().multiply(sa.rotation().conjugate());
         double w = Math.max(-1.0, Math.min(1.0, delta.w()));
         double sign = w < 0.0 ? -1.0 : 1.0;
         double length = Math.sqrt(delta.x() * delta.x() + delta.y() * delta.y() + delta.z() * delta.z());
         Quat rotation = sb.rotation();
         Vec3 omega = sb.angularVelocity();
         if (length > 1.0E-9) {
            double angle = 2.0 * Math.atan2(length, Math.abs(w));
            Vec3 axis = new Vec3(delta.x(), delta.y(), delta.z()).multiply(sign / length);
            rotation = Quat.axisAngle(axis, angle * k).multiply(sb.rotation());
            omega = axis.multiply(angle / span);
         }

         Vec3 position = center.subtract(rotation.rotate(localCom));
         return new BodyState(position, rotation, center, velocity, omega, sb.active());
      }
   }

   public VehiclePoseBuffer.Interval interval(double clientTick) {
      return this.at(this.presentationTime(clientTick));
   }

   public double presentationTime(double clientTick) {
      if (!this.ready()) {
         throw new IllegalStateException("No network physics poses");
      } else if (!Double.isFinite(clientTick)) {
         throw new IllegalArgumentException("Pose clock");
      } else if (this.serverClock) {
         return this.serverTime(clientTick);
      } else if (this.local) {
         return clientTick * 0.05 + this.offset - 0.05;
      } else {
         this.adapt(clientTick);
         return clientTick * 0.05 + this.offset - this.delay;
      }
   }

   private double serverTime(double clientTick) {
      double seconds = clientTick * 0.05;
      double target = seconds + this.envelope + this.drift * (seconds - this.envelopeAt) - this.delay + this.lead;
      if (Double.isNaN(this.playTick) || Math.abs(target - (this.playTime + (clientTick - this.playTick) * 0.05 * (1.0 + this.drift))) > 0.5) {
         this.playTick = clientTick;
         this.playTime = target;
         this.playRate = 1.0 + this.drift;
         return target;
      } else if (clientTick <= this.playTick) {
         return this.playTime + (clientTick - this.playTick) * 0.05 * this.playRate;
      } else {
         double elapsed = (clientTick - this.playTick) * 0.05;
         double nudge = Math.max(-0.04, Math.min(0.04, (target - (this.playTime + elapsed * (1.0 + this.drift))) / 1.2));
         this.playRate = this.playRate + (1.0 + this.drift + nudge - this.playRate) * -Math.expm1(-elapsed / 0.25);
         this.playTime = this.playTime + elapsed * this.playRate;
         this.playTick = clientTick;
         return this.playTime;
      }
   }

   private VehiclePoseBuffer.Interval at(double time) {
      WorldSnapshot first = this.frames.peekFirst();
      if (time <= first.time()) {
         return new VehiclePoseBuffer.Interval(first, first, 0.0);
      } else {
         WorldSnapshot b = this.frames.peekLast();
         if (time >= b.time()) {
            if (this.frames.size() < 2) {
               return new VehiclePoseBuffer.Interval(b, b, 0.0);
            } else {
               if (this.aheadOf != b) {
                  Iterator<WorldSnapshot> it = this.frames.descendingIterator();
                  it.next();
                  WorldSnapshot a = it.next();
                  if (this.lead > 0.0) {
                     while (b.time() - a.time() < 0.024 && it.hasNext()) {
                        a = it.next();
                     }
                  }

                  this.ahead = extrapolate(a, b, this.guess, this.guessRoot, this.looseParts);
                  this.aheadOf = b;
               }

               return this.ahead == b
                  ? new VehiclePoseBuffer.Interval(b, b, 0.0)
                  : new VehiclePoseBuffer.Interval(b, this.ahead, Math.min(1.0, (time - b.time()) / this.guess));
            }
         } else {
            Iterator<WorldSnapshot> backwards = this.frames.descendingIterator();
            backwards.next();

            while (backwards.hasNext()) {
               WorldSnapshot a = backwards.next();
               if (a.time() <= time) {
                  double alpha = Math.max(0.0, Math.min(1.0, (time - a.time()) / (b.time() - a.time())));
                  return new VehiclePoseBuffer.Interval(a, b, alpha);
               }

               b = a;
            }

            return new VehiclePoseBuffer.Interval(first, first, 0.0);
         }
      }
   }

   public record Interval(WorldSnapshot previous, WorldSnapshot current, double alpha) {
   }
}
