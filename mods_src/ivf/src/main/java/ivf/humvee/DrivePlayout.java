package ivf.humvee;

import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.Map.Entry;

public final class DrivePlayout {
   public static final double TICK = 0.05;
   public static final double MIN_LEAD = 1.5;
   public static final double MAX_LEAD = 6.0;
   public static final double START_LEAD = 2.0;
   public static final double DROP_LEAD = 40.0;
   public static final double CATCH = 0.08;
   public static final double MAX_RATE_CHANGE = 0.2;
   public static final double MAX_SPEEDUP = 0.6;
   public static final double MAX_FEED = 4.0;
   public static final double FEED_SMOOTH = 0.03;
   public static final double FEED_SLACK = 0.05;
   public static final double FULL_HAND = 5.0;
   public static final double FULL_SLEW = 0.12;
   private double feed = 1.0;
   private long fed = Long.MIN_VALUE;
   private int feeds;
   public static final double RATE_SLEW = 0.03;
   public static final double SMOOTH = 0.15;
   public static final int COAST = 10;
   static final int WINDOW = 100;
   public static final double EASE = 0.8;
   private final TreeMap<Long, Map<String, BodyState>> frames = new TreeMap<>();
   private final String root;
   private double playhead = Double.NaN;
   private double smoothed = Double.NaN;
   private double lead = 2.0;
   private double windowLowest = Double.POSITIVE_INFINITY;
   private double rate = 1.0;
   private int windowTicks;
   private int growWait;
   private long newest = Long.MIN_VALUE;
   private Vec3 offsetMove = Vec3.ZERO;
   private Quat offsetTurn = Quat.IDENTITY;
   private BodyState shownHull;

   public DrivePlayout(String root) {
      this.root = root;
   }

   public boolean offer(long sequence, Map<String, BodyState> pose) {
      if (!pose.containsKey(this.root)) {
         return false;
      } else {
         if (!Double.isNaN(this.playhead)) {
            Long base = this.frames.floorKey((long)Math.floor(this.playhead));
            if (base != null && sequence <= base) {
               return false;
            }
         }

         this.frames.put(sequence, Map.copyOf(pose));
         this.newest = Math.max(this.newest, sequence);
         return true;
      }
   }

   public double lead() {
      return this.lead;
   }

   public double playhead() {
      return this.playhead;
   }

   public long newest() {
      return this.newest;
   }

   public BodyState newestPose(String id) {
      Entry<Long, Map<String, BodyState>> last = this.frames.lastEntry();
      return last == null ? null : last.getValue().get(id);
   }

   public boolean advance() {
      if (this.frames.isEmpty()) {
         return false;
      } else {
         if (this.fed != Long.MIN_VALUE) {
            this.feed = this.feed + (Math.min(8.0, (double)(this.newest - this.fed)) - this.feed) * Math.max(0.03, 1.0 / (++this.feeds + 8));
         }

         this.fed = this.newest;
         if (Double.isNaN(this.playhead)) {
            this.playhead = Math.max((double)this.frames.firstKey().longValue(), this.newest - this.lead);
            this.smoothed = this.newest - this.playhead;
            this.shownHull = this.raw(this.playhead + this.rate, List.of(this.root)).get(this.root);
            return true;
         } else {
            double inHand = this.newest - this.playhead;
            if (inHand > 40.0) {
               this.playhead = this.newest - this.lead;
               this.smoothed = this.lead;
               this.rate = 1.0;
               this.offsetMove = Vec3.ZERO;
               this.offsetTurn = Quat.IDENTITY;
               this.prune();
               this.shownHull = this.raw(this.playhead + this.rate, List.of(this.root)).get(this.root);
               return true;
            } else {
               this.smoothed = this.smoothed + (inHand - this.smoothed) * 0.15;
               this.windowLowest = Math.min(this.windowLowest, inHand);
               if (this.growWait > 0) {
                  this.growWait--;
               }

               if (inHand < 0.0 && this.lead < 6.0 && this.growWait == 0) {
                  this.lead = Math.min(6.0, this.lead + 0.5);
                  this.growWait = 10;
                  this.windowLowest = Double.POSITIVE_INFINITY;
                  this.windowTicks = 0;
               } else if (++this.windowTicks >= 100) {
                  if (this.windowLowest > 1.0) {
                     this.lead = Math.max(1.5, this.lead - 0.25);
                  }

                  this.windowLowest = Double.POSITIVE_INFINITY;
                  this.windowTicks = 0;
               }

               double pace = Math.max(1.0, Math.min(4.0, this.feed) - 0.05);
               double want = inHand < 0.0 ? pace * 0.8 : pace + Math.max(-0.2, Math.min(0.6, (this.smoothed - this.lead) * 0.08));
               this.rate = this.rate + Math.max(-0.03, Math.min(this.smoothed - this.lead > 5.0 ? 0.12 : 0.03, want - this.rate));
               this.playhead = this.playhead + this.rate;
               this.offsetMove = this.offsetMove.multiply(0.8);
               this.offsetTurn = Quat.IDENTITY.slerp(this.offsetTurn, 0.8);
               if (this.offsetMove.length() < 1.0E-4 && Math.abs(this.offsetTurn.w()) > 0.999999999999) {
                  this.offsetMove = Vec3.ZERO;
                  this.offsetTurn = Quat.IDENTITY;
               }

               BodyState again = this.raw(this.playhead, List.of(this.root)).get(this.root);
               if (this.shownHull != null && again != null) {
                  this.offsetMove = this.offsetMove.add(this.shownHull.centerOfMass().subtract(again.centerOfMass()));
                  this.offsetTurn = this.offsetTurn.multiply(this.shownHull.rotation().multiply(again.rotation().conjugate()));
               }

               this.prune();
               this.shownHull = this.raw(this.playhead + this.rate, List.of(this.root)).get(this.root);
               return true;
            }
         }
      }
   }

   public double rate() {
      return this.rate;
   }

   public Map<String, BodyState> target(Collection<String> bodies) {
      return !this.frames.isEmpty() && !Double.isNaN(this.playhead)
         ? this.pose(bodies, this.playhead + this.rate, this.offsetMove.multiply(0.8), Quat.IDENTITY.slerp(this.offsetTurn, 0.8))
         : Map.of();
   }

   public Map<String, BodyState> held(Collection<String> bodies) {
      Map<String, BodyState> start = this.pose(bodies, 0.0);
      Map<String, BodyState> end = this.target(bodies);
      if (!start.isEmpty() && !end.isEmpty()) {
         HashMap<String, BodyState> held = new HashMap<>();

         for (Entry<String, BodyState> item : start.entrySet()) {
            BodyState s = item.getValue();
            BodyState e = end.get(item.getKey());
            if (e == null) {
               held.put(item.getKey(), s);
            } else {
               Vec3 velocity = e.centerOfMass().subtract(s.centerOfMass()).multiply(20.0);
               held.put(
                  item.getKey(),
                  new BodyState(
                     s.position(),
                     s.rotation(),
                     s.centerOfMass(),
                     velocity,
                     turn(e.rotation().multiply(s.rotation().conjugate()), s.angularVelocity().multiply(this.rate * 0.05)).multiply(20.0),
                     s.active()
                  )
               );
            }
         }

         return held;
      } else {
         return start;
      }
   }

   static Vec3 turn(Quat q, Vec3 expected) {
      double sign = q.w() < 0.0 ? -1.0 : 1.0;
      double length = Math.sqrt(q.x() * q.x() + q.y() * q.y() + q.z() * q.z());
      if (length < 1.0E-12) {
         double e = expected.length();
         double whole = (Math.PI * 2) * Math.round(e / (Math.PI * 2));
         return whole == 0.0 ? Vec3.ZERO : expected.multiply(whole / e);
      } else {
         double angle = 2.0 * Math.atan2(length, Math.abs(q.w()));
         Vec3 axis = new Vec3(q.x(), q.y(), q.z()).multiply(sign / length);
         return axis.multiply(angle + (Math.PI * 2) * Math.round((expected.dot(axis) - angle) / (Math.PI * 2)));
      }
   }

   public Map<String, BodyState> pose(Collection<String> bodies, double ahead) {
      return !this.frames.isEmpty() && !Double.isNaN(this.playhead) ? this.pose(bodies, this.playhead + ahead, this.offsetMove, this.offsetTurn) : Map.of();
   }

   private Map<String, BodyState> pose(Collection<String> bodies, double at, Vec3 move, Quat turn) {
      ArrayList<String> wanted = new ArrayList<>(bodies);
      if (!wanted.contains(this.root)) {
         wanted.add(this.root);
      }

      Map<String, BodyState> raw = this.raw(at, wanted);
      BodyState hull = raw.get(this.root);
      if (hull == null) {
         return Map.of();
      } else if (move.length() < 1.0E-9 && Math.abs(turn.w()) > 0.999999999999) {
         if (!bodies.contains(this.root)) {
            raw.remove(this.root);
         }

         return raw;
      } else {
         Vec3 pivot = hull.centerOfMass();
         Vec3 moved = pivot.add(move);
         HashMap<String, BodyState> corrected = new HashMap<>();

         for (String id : bodies) {
            BodyState s = raw.get(id);
            if (s != null) {
               Quat rotation = turn.multiply(s.rotation());
               Vec3 center = moved.add(turn.rotate(s.centerOfMass().subtract(pivot)));
               Vec3 localCenter = s.rotation().conjugate().rotate(s.centerOfMass().subtract(s.position()));
               corrected.put(
                  id,
                  new BodyState(
                     center.subtract(rotation.rotate(localCenter)),
                     rotation,
                     center,
                     turn.rotate(s.linearVelocity()),
                     turn.rotate(s.angularVelocity()),
                     s.active()
                  )
               );
            }
         }

         return corrected;
      }
   }

   private Map<String, BodyState> raw(double p, Collection<String> bodies) {
      Long before = this.frames.floorKey((long)Math.floor(p));
      if (before == null) {
         return this.carry(this.frames.firstEntry().getValue(), bodies, 0.0, true);
      } else {
         Long after = this.frames.higherKey(before);
         if (after == null) {
            double over = p - before.longValue();
            return over >= 10.0 ? this.carry(this.frames.get(before), bodies, 0.5, false) : this.carry(this.frames.get(before), bodies, over * 0.05, true);
         } else {
            double weight = (p - before.longValue()) / (after - before);
            if (weight <= 0.0) {
               return this.carry(this.frames.get(before), bodies, 0.0, true);
            } else {
               Map<String, BodyState> from = this.carry(this.frames.get(before), bodies, (p - before.longValue()) * 0.05, true);
               Map<String, BodyState> to = this.carry(this.frames.get(after), bodies, -(after.longValue() - p) * 0.05, true);
               HashMap<String, BodyState> blended = new HashMap<>();

               for (Entry<String, BodyState> item : from.entrySet()) {
                  BodyState b = to.get(item.getKey());
                  blended.put(item.getKey(), b == null ? item.getValue() : blend(item.getValue(), b, weight));
               }

               return blended;
            }
         }
      }
   }

   private void prune() {
      Long keep = this.frames.floorKey((long)Math.floor(this.playhead));
      if (keep != null) {
         this.frames.headMap(keep, false).clear();
      }
   }

   private static BodyState blend(BodyState a, BodyState b, double t) {
      return new BodyState(
         lerp(a.position(), b.position(), t),
         a.rotation().slerp(b.rotation(), t),
         lerp(a.centerOfMass(), b.centerOfMass(), t),
         lerp(a.linearVelocity(), b.linearVelocity(), t),
         lerp(a.angularVelocity(), b.angularVelocity(), t),
         a.active() || b.active()
      );
   }

   private static Vec3 lerp(Vec3 a, Vec3 b, double t) {
      return a.add(b.subtract(a).multiply(t));
   }

   public Map<String, BodyState> carry(Map<String, BodyState> pose, Collection<String> bodies, double seconds, boolean moving) {
      BodyState hull = pose.get(this.root);
      if (hull == null) {
         return Map.of();
      } else {
         Vec3 omega = hull.angularVelocity();
         Vec3 hullCenter = hull.centerOfMass();
         double rate = omega.length();
         Quat turn = Math.abs(rate * seconds) < 1.0E-12 ? Quat.IDENTITY : Quat.axisAngle(omega.multiply(1.0 / rate), rate * seconds);
         Vec3 center = hullCenter.add(hull.linearVelocity().multiply(seconds));
         HashMap<String, BodyState> poses = new HashMap<>();

         for (String id : bodies) {
            BodyState s = pose.get(id);
            if (s != null) {
               Vec3 relative = s.angularVelocity().subtract(omega);
               double spin = relative.length();
               Quat own = Math.abs(spin * seconds) < 1.0E-12 ? Quat.IDENTITY : Quat.axisAngle(relative.multiply(1.0 / spin), spin * seconds);
               Quat rotation = turn.multiply(own).multiply(s.rotation());
               Vec3 bodyCenter = center.add(turn.rotate(s.centerOfMass().subtract(hullCenter)));
               Vec3 localCenter = s.rotation().conjugate().rotate(s.centerOfMass().subtract(s.position()));
               Vec3 position = bodyCenter.subtract(rotation.rotate(localCenter));
               Vec3 velocity = Vec3.ZERO;
               Vec3 angular = Vec3.ZERO;
               if (moving) {
                  Vec3 own0 = s.linearVelocity().subtract(hull.linearVelocity().add(omega.cross(s.centerOfMass().subtract(hullCenter))));
                  velocity = hull.linearVelocity().add(omega.cross(bodyCenter.subtract(center))).add(turn.rotate(own0));
                  angular = omega.add(turn.rotate(relative));
               }

               poses.put(id, new BodyState(position, rotation, bodyCenter, velocity, angular, s.active()));
            }
         }

         return poses;
      }
   }
}
