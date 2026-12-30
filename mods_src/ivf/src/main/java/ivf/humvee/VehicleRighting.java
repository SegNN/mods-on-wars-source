package ivf.humvee;

import ivf.physics.body.BodyDefinition;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.mass.MassProperties;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class VehicleRighting implements AutoCloseable {
   public static final double SECONDS = 10.0;
   public static final double BIKE_SECONDS = 3.0;
   private static volatile double carSeconds = 10.0;
   private static volatile double bikeSeconds = 3.0;
   public static final double OVERTURNED_UP = 0.5;
   private static final double MOVING_SPEED = 0.6;
   private static final double MOVING_OMEGA = 0.6;
   private static final double RETREAT_SECONDS = 4.0;
   private static final double LIFT_UP = 0.8;
   private static final double LIFT_DOWN = 1.2;
   private static final double LIFT_LAG = 0.01;
   private static final double LIFT_ARRIVE = 0.004;
   private static final double CLEARANCE = 0.02;
   private static final double PROBE_UP = 1.0;
   private static final double PROBE_DOWN = 4.0;
   private static final double AHEAD = 0.015;
   private static final int PLAN_EVERY = 12;
   private static final int BLOCK_STEPS = 120;
   private static final int WATCHDOG_STEPS = 180;
   private static final int RIM_POINTS = 16;
   private static final int FIBONACCI = 160;
   private static final int KEEP_ALL = 64;
   private static final int LOWEST = 200;
   private static final Vec3 DOWN = new Vec3(0.0, -1.0, 0.0);
   private final PhysicsWorld world;
   private final HumveeRig rig;
   private VehicleRighting.Phase phase = VehicleRighting.Phase.IDLE;
   private VehicleRighting.Outcome outcome = VehicleRighting.Outcome.NONE;
   private VehicleRighting.Outcome pending = VehicleRighting.Outcome.NONE;
   private boolean closed;
   private boolean started;
   private double u;
   private double goal;
   private double lift;
   private double need;
   private double req0;
   private boolean clear = true;
   private int blockedSteps;
   private long stepCount;
   private long planned;
   private long lastTarget;
   private List<BodyHandle> all = List.of();
   private boolean[] member = new boolean[0];
   private Vec3[] position0 = new Vec3[0];
   private Vec3[] centre0 = new Vec3[0];
   private Quat[] rotation0 = new Quat[0];
   private Vec3 c0 = Vec3.ZERO;
   private Quat deltaGoal = Quat.IDENTITY;
   private Vec3[] points = new Vec3[0];
   private boolean[] silhouette = new boolean[0];
   private boolean[] ignore = new boolean[0];
   private double[] heights = new double[0];
   private double[] sorted = new double[0];
   private PhysicsWorld.GroundProbe probe;
   private Vec3 lastInside;
   private Vec3 peakOrigin;
   private double peakGround;
   private int hitCount;
   private int missCount;
   private final StringBuilder trail = new StringBuilder();
   public static final double BIKE_OVERTURNED_UP = Math.cos(Math.toRadians(50.0));

   public static double seconds(HumveeVariant variant) {
      return variant.light() ? bikeSeconds : carSeconds;
   }

   public static void configure(double car, double bike) {
      if (Double.isFinite(car) && car > 0.0) {
         carSeconds = car;
      }

      if (Double.isFinite(bike) && bike > 0.0) {
         bikeSeconds = bike;
      }
   }

   private void note(String what) {
      if (this.trail.length() > 600) {
         this.trail.delete(0, this.trail.length() - 400);
      }

      this.trail.append(" [").append(this.stepCount).append(' ').append(what).append(']');
   }

   VehicleRighting(PhysicsWorld world, HumveeRig rig) {
      this.world = world;
      this.rig = rig;
   }

   public static boolean overturned(Quat chassisRotation) {
      return chassisRotation.rotate(Vec3.Y).y() < 0.5;
   }

   public static boolean overturned(HumveeVariant variant, Quat chassisRotation) {
      return chassisRotation.rotate(Vec3.Y).y() < (variant.bike() ? BIKE_OVERTURNED_UP : 0.5);
   }

   private static double ease(double x) {
      return x * x * (3.0 - 2.0 * x);
   }

   private int planEvery() {
      return Math.max(3, (int)Math.round(12.0 * seconds(this.rig.variant()) / 10.0));
   }

   public String describe() {
      int ignored = 0;

      for (boolean b : this.ignore) {
         if (b) {
            ignored++;
         }
      }

      return "phase="
         + this.phase
         + " started="
         + this.started
         + " u="
         + String.format("%.4f", this.u)
         + " goal="
         + String.format("%.4f", this.goal)
         + " lift="
         + String.format("%.3f", this.lift)
         + " need="
         + String.format("%.3f", this.need)
         + " clear="
         + this.clear
         + " blockedSteps="
         + this.blockedSteps
         + " pending="
         + this.pending
         + " points="
         + this.points.length
         + " ignored="
         + ignored
         + " bodies="
         + this.members().size()
         + "/"
         + this.all.size()
         + " trail:"
         + this.trail;
   }

   public VehicleRighting.Phase phase() {
      return this.phase;
   }

   public boolean active() {
      return this.phase != VehicleRighting.Phase.IDLE;
   }

   public double progress() {
      return this.u;
   }

   public boolean stalled() {
      return this.blockedSteps > 0;
   }

   public boolean blocked() {
      return this.pending == VehicleRighting.Outcome.BLOCKED;
   }

   public VehicleRighting.Outcome takeOutcome() {
      VehicleRighting.Outcome o = this.outcome;
      this.outcome = VehicleRighting.Outcome.NONE;
      return o;
   }

   public VehicleRighting.Refusal refusal() {
      if (this.closed) {
         return VehicleRighting.Refusal.GONE;
      } else if (this.phase != VehicleRighting.Phase.IDLE) {
         return null;
      } else if (this.rig.anyOccupied()) {
         return VehicleRighting.Refusal.OCCUPIED;
      } else {
         BodyHandle chassis = this.rig.car().chassis();
         if (this.world.frozen(chassis)) {
            return VehicleRighting.Refusal.HELD;
         } else {
            BodyState s = this.world.state(chassis);
            if (!(s.linearVelocity().length() > 0.6) && !(s.angularVelocity().length() > 0.6)) {
               return overturned(this.rig.variant(), s.rotation()) || this.rig.bike() != null && this.rig.bike().fallen()
                  ? null
                  : VehicleRighting.Refusal.UPRIGHT;
            } else {
               return VehicleRighting.Refusal.MOVING;
            }
         }
      }
   }

   public VehicleRighting.Refusal begin() {
      VehicleRighting.Refusal refusal = this.refusal();
      if (refusal != null) {
         return refusal;
      } else {
         if (this.phase == VehicleRighting.Phase.IDLE) {
            this.u = 0.0;
            this.goal = 0.0;
            this.lift = 0.0;
            this.need = 0.0;
            this.blockedSteps = 0;
            this.pending = VehicleRighting.Outcome.NONE;
            this.outcome = VehicleRighting.Outcome.NONE;
            this.started = false;
            this.stepCount = 0L;
            this.planned = -12L;
         }

         if (this.pending == VehicleRighting.Outcome.BLOCKED) {
            return null;
         } else {
            this.phase = VehicleRighting.Phase.RIGHTING;
            this.lastTarget = this.stepCount;
            this.note("begin");
            return null;
         }
      }
   }

   public void target(double value) {
      if (this.phase != VehicleRighting.Phase.IDLE && this.pending != VehicleRighting.Outcome.BLOCKED && value >= 0.0) {
         this.goal = Math.min(1.0, value);
         this.lastTarget = this.stepCount;
         if (this.phase == VehicleRighting.Phase.RETREATING && this.goal > this.u) {
            this.phase = VehicleRighting.Phase.RIGHTING;
         }
      }
   }

   public void cancel() {
      if (this.phase != VehicleRighting.Phase.IDLE) {
         this.note("cancel u=" + String.format("%.3f", this.u));
         this.goal = 0.0;
         this.phase = VehicleRighting.Phase.RETREATING;
         if (!this.started) {
            this.finish(VehicleRighting.Outcome.RETREATED);
         }
      }
   }

   void beforeStep() {
      if (!this.closed && this.phase != VehicleRighting.Phase.IDLE) {
         if (!this.started && !this.capture()) {
            this.finish(VehicleRighting.Outcome.BLOCKED);
         } else {
            this.stepCount++;
            if (this.phase == VehicleRighting.Phase.RIGHTING && (this.stepCount - this.lastTarget > 180L || this.rig.anyOccupied())) {
               this.goal = 0.0;
               this.phase = VehicleRighting.Phase.RETREATING;
               this.note(this.rig.anyOccupied() ? "occupied" : "watchdog");
            }

            if (!this.world.frozen(this.rig.car().chassis())) {
               this.world.freeze(this.members());
               this.note("refrozen");
            }

            for (int k = 0; k < this.member.length; k++) {
               if (this.member[k] && this.world.welded(this.all.get(k))) {
                  this.member[k] = false;
               }
            }

            if (this.stepCount - this.planned >= this.planEvery()) {
               this.planned = this.stepCount;
               this.plan();
            }

            double dt = this.world.config().fixedStep();
            this.lift = this.lift + Math.max(-1.2 * dt, Math.min(0.8 * dt, this.need - this.lift));
            double next = this.u;
            if (this.goal > this.u) {
               if (this.clear && this.lift >= this.need - 0.01) {
                  double limit = this.lift >= this.need - 0.004 ? 1.0 : 0.999999;
                  next = Math.min(Math.min(this.goal, limit), this.u + 1.25 * dt / seconds(this.rig.variant()));
                  this.blockedSteps = 0;
               } else if (++this.blockedSteps >= 120) {
                  this.pending = VehicleRighting.Outcome.BLOCKED;
                  this.goal = 0.0;
                  this.phase = VehicleRighting.Phase.RETREATING;
                  this.note(
                     "blocked clear="
                        + this.clear
                        + " lift="
                        + String.format("%.3f", this.lift)
                        + " need="
                        + String.format("%.3f", this.need)
                        + " peak ground "
                        + String.format("%.2f", this.peakGround)
                        + (
                           this.peakOrigin == null
                              ? ""
                              : " at " + String.format("%.2f %.2f %.2f", this.peakOrigin.x(), this.peakOrigin.y(), this.peakOrigin.z())
                        )
                        + " hits "
                        + this.hitCount
                        + " misses "
                        + this.missCount
                        + " req0 "
                        + String.format("%.3f", this.req0)
                        + (
                           this.lastInside == null
                              ? ""
                              : " inside at "
                                 + String.format("%.2f %.2f %.2f", this.lastInside.x(), this.lastInside.y(), this.lastInside.z())
                                 + " c0 "
                                 + String.format("%.2f %.2f %.2f", this.c0.x(), this.c0.y(), this.c0.z())
                        )
                  );
               }
            } else if (this.goal < this.u) {
               next = Math.max(this.goal, this.u - dt / 4.0);
            }

            this.u = next;
            if (this.u >= 1.0 && this.goal >= 1.0) {
               this.finish(VehicleRighting.Outcome.DONE);
            } else if (this.phase == VehicleRighting.Phase.RETREATING && this.u <= 0.0 && this.goal <= 0.0) {
               this.finish(this.pending != VehicleRighting.Outcome.NONE ? this.pending : VehicleRighting.Outcome.RETREATED);
            } else {
               this.apply(Quat.IDENTITY.slerp(this.deltaGoal, ease(this.u)), this.lift);
            }
         }
      }
   }

   private List<BodyHandle> members() {
      ArrayList<BodyHandle> result = new ArrayList<>(this.all.size());

      for (int k = 0; k < this.all.size(); k++) {
         if (this.member[k]) {
            result.add(this.all.get(k));
         }
      }

      return result;
   }

   private boolean capture() {
      Set<BodyHandle> debris = Set.copyOf(this.rig.debrisBodies());
      ArrayList<BodyHandle> list = new ArrayList<>();

      for (BodyHandle h : this.rig.physicalBodies()) {
         if (!debris.contains(h)) {
            list.add(h);
         }
      }

      if (!list.contains(this.rig.car().chassis())) {
         return false;
      } else {
         this.all = List.copyOf(list);
         int n = this.all.size();
         this.member = new boolean[n];
         Arrays.fill(this.member, true);
         this.position0 = new Vec3[n];
         this.rotation0 = new Quat[n];
         this.centre0 = new Vec3[n];
         double total = 0.0;
         double cx = 0.0;
         double cy = 0.0;
         double cz = 0.0;

         for (int i = 0; i < n; i++) {
            BodyHandle hx = this.all.get(i);
            BodyState s = this.world.state(hx);
            this.position0[i] = s.position();
            this.rotation0[i] = s.rotation();
            this.centre0[i] = this.world.definition(hx).mass().center();
            MassProperties mass = this.world.aggregateMass(hx);
            Vec3 com = s.worldPoint(mass.center());
            total += mass.mass();
            cx += mass.mass() * com.x();
            cy += mass.mass() * com.y();
            cz += mass.mass() * com.z();
         }

         this.c0 = new Vec3(cx / total, cy / total, cz / total);
         Quat root = this.world.state(this.rig.car().chassis()).rotation();
         this.deltaGoal = uprightGoal(root).multiply(root.conjugate());
         this.buildPoints(debris);
         this.probe = this.world.groundProbe();
         this.ignore = new boolean[this.points.length];

         for (int i = 0; i < this.points.length; i++) {
            this.ignore[i] = this.probe
               .insideTerrain(new Vec3(this.c0.x() + this.points[i].x(), this.c0.y() + this.points[i].y() + 1.0, this.c0.z() + this.points[i].z()));
         }

         this.lift = 0.0;
         this.need = 0.0;
         this.clear = true;
         this.blockedSteps = 0;
         VehicleRighting.Plan start = this.evaluate(0.0);
         this.req0 = Double.isInfinite(start.required()) ? 0.0 : start.required();
         this.note(
            "capture req0="
               + String.format("%.3f", this.req0)
               + " hits "
               + this.hitCount
               + " misses "
               + this.missCount
               + " c0y "
               + String.format("%.2f", this.c0.y())
         );
         this.world.freeze(this.members());
         this.started = true;
         return true;
      }
   }

   static Quat uprightGoal(Quat r0) {
      Vec3 forward = r0.rotate(Vec3.Z);
      Vec3 up = r0.rotate(Vec3.Y);
      Vec3 heading = new Vec3(forward.x(), 0.0, forward.z());
      if (heading.length() < 0.5) {
         Vec3 roof = new Vec3(up.x(), 0.0, up.z());
         heading = forward.y() < 0.0 ? roof : roof.multiply(-1.0);
         if (heading.length() < 1.0E-6) {
            heading = Vec3.Z;
         }
      }

      return Quat.axisAngle(Vec3.Y, Math.atan2(heading.x(), heading.z()));
   }

   private VehicleRighting.Plan evaluate(double at) {
      Quat d = Quat.IDENTITY.slerp(this.deltaGoal, ease(Math.max(0.0, Math.min(1.0, at))));
      Vec3 row = d.conjugate().rotate(Vec3.Y);
      int n = this.points.length;
      if (this.heights.length != n) {
         this.heights = new double[n];
         this.sorted = new double[n];
      }

      for (int i = 0; i < n; i++) {
         this.heights[i] = row.dot(this.points[i]);
      }

      double threshold = Double.POSITIVE_INFINITY;
      if (n > 200) {
         System.arraycopy(this.heights, 0, this.sorted, 0, n);
         Arrays.sort(this.sorted);
         threshold = this.sorted[199];
      }

      double required = Double.NEGATIVE_INFINITY;
      boolean ok = true;
      this.hitCount = this.missCount = 0;

      for (int i = 0; i < n; i++) {
         if (!this.ignore[i] && (this.silhouette[i] || !(this.heights[i] > threshold))) {
            Vec3 off = d.rotate(this.points[i]);
            Vec3 origin = new Vec3(this.c0.x() + off.x(), this.c0.y() + this.lift + off.y() + 1.0, this.c0.z() + off.z());
            if (this.probe.insideTerrain(origin)) {
               if (ok) {
                  this.lastInside = origin;
               }

               ok = false;
            } else {
               PhysicsWorld.GroundHit hit = this.probe.castTerrain(origin, DOWN, 5.0);
               if (hit == null) {
                  this.missCount++;
               } else {
                  this.hitCount++;
                  double lifted = hit.point().y() - off.y() - this.c0.y();
                  if (lifted > required) {
                     required = lifted;
                     this.peakOrigin = origin;
                     this.peakGround = hit.point().y();
                  }
               }
            }
         }
      }

      return new VehicleRighting.Plan(ok, required);
   }

   private void plan() {
      List<BodyHandle> debris = this.rig.debrisBodies();
      if (!debris.isEmpty()) {
         ArrayList<BodyHandle> loose = new ArrayList<>();

         for (int k = 0; k < this.member.length; k++) {
            if (this.member[k] && debris.contains(this.all.get(k))) {
               this.member[k] = false;
               loose.add(this.all.get(k));
            }
         }

         if (!loose.isEmpty()) {
            this.world.thaw(loose);
         }
      }

      double other = this.goal > this.u ? Math.min(1.0, this.u + 0.015) : (this.goal < this.u ? Math.max(0.0, this.u - 0.015) : this.u);
      VehicleRighting.Plan now = this.evaluate(this.u);
      VehicleRighting.Plan then = other == this.u ? now : this.evaluate(other);
      this.clear = now.clear() && then.clear();
      double required = Math.max(now.required(), then.required());
      this.need = Double.isInfinite(required) ? this.lift : required - this.req0 + 0.02 * ease(Math.max(this.u, other));
   }

   private void apply(Quat d, double raise) {
      try (PhysicsWorld.TopologyBatch batch = this.world.batchTopology()) {
         for (int k = 0; k < this.all.size(); k++) {
            if (this.member[k]) {
               Vec3 off = d.rotate(this.position0[k].subtract(this.c0));
               Vec3 p = new Vec3(this.c0.x() + off.x(), this.c0.y() + raise + off.y(), this.c0.z() + off.z());
               Quat q = d.multiply(this.rotation0[k]);
               this.world.restoreLoosePose(this.all.get(k), new BodyState(p, q, p.add(q.rotate(this.centre0[k])), Vec3.ZERO, Vec3.ZERO, true));
            }
         }
      }
   }

   private void finish(VehicleRighting.Outcome result) {
      this.note("finish " + result + " u=" + String.format("%.3f", this.u));
      if (this.started) {
         this.world.thaw(this.members());
         this.apply(result == VehicleRighting.Outcome.DONE ? this.deltaGoal : Quat.IDENTITY, result == VehicleRighting.Outcome.DONE ? this.lift : 0.0);
      }

      if (this.probe != null) {
         this.probe.close();
         this.probe = null;
      }

      this.phase = VehicleRighting.Phase.IDLE;
      this.started = false;
      this.outcome = result;
      this.pending = VehicleRighting.Outcome.NONE;
      this.goal = this.u = result == VehicleRighting.Outcome.DONE ? 1.0 : 0.0;
   }

   private void buildPoints(Set<BodyHandle> debris) {
      HashMap<List<Long>, Integer> index = new HashMap<>();
      ArrayList<Vec3> list = new ArrayList<>();
      ArrayList<Boolean> flags = new ArrayList<>();
      List<Vec3> directions = directions();

      for (BodyHandle body : this.rig.bodies()) {
         if (!debris.contains(body)) {
            BodyDefinition def = this.world.definition(body);
            BodyState s = this.world.state(body);
            ArrayList<Vec3> candidates = new ArrayList<>();

            for (ShapeChild child : def.shapes()) {
               ArrayList<Vec3> local = new ArrayList<>();
               corners(child.shape(), local);

               for (Vec3 point : local) {
                  candidates.add(s.worldPoint(child.position().add(child.rotation().rotate(point))));
               }
            }

            List<Vec3> extreme = (List<Vec3>)(candidates.size() <= 64 ? candidates : extremes(candidates, directions));
            HashSet<Vec3> marked = new HashSet<>(extreme);

            for (Vec3 point : candidates) {
               Vec3 rel = point.subtract(this.c0);
               List<Long> key = List.of(Math.round(rel.x() / 0.01), Math.round(rel.y() / 0.01), Math.round(rel.z() / 0.01));
               Integer at = index.get(key);
               if (at == null) {
                  index.put(key, list.size());
                  list.add(rel);
                  flags.add(marked.contains(point));
               } else if (marked.contains(point)) {
                  flags.set(at, true);
               }
            }
         }
      }

      this.points = list.toArray(new Vec3[0]);
      this.silhouette = new boolean[this.points.length];

      for (int i = 0; i < this.points.length; i++) {
         this.silhouette[i] = flags.get(i);
      }
   }

   private static List<Vec3> extremes(List<Vec3> points, List<Vec3> directions) {
      LinkedHashSet<Integer> chosen = new LinkedHashSet<>();

      for (Vec3 d : directions) {
         int best = 0;
         double score = Double.NEGATIVE_INFINITY;

         for (int i = 0; i < points.size(); i++) {
            double v = points.get(i).dot(d);
            if (v > score) {
               score = v;
               best = i;
            }
         }

         chosen.add(best);
      }

      ArrayList<Vec3> result = new ArrayList<>();

      for (int ix : chosen) {
         result.add(points.get(ix));
      }

      return result;
   }

   private static List<Vec3> directions() {
      ArrayList<Vec3> result = new ArrayList<>();

      for (int x = -1; x <= 1; x++) {
         for (int y = -1; y <= 1; y++) {
            for (int z = -1; z <= 1; z++) {
               if (x != 0 || y != 0 || z != 0) {
                  result.add(new Vec3(x, y, z).normalized());
               }
            }
         }
      }

      double golden = Math.PI * (3.0 - Math.sqrt(5.0));

      for (int k = 0; k < 160; k++) {
         double y = 1.0 - 2.0 * (k + 0.5) / 160.0;
         double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
         double a = k * golden;
         result.add(new Vec3(r * Math.cos(a), y, r * Math.sin(a)));
      }

      return result;
   }

   private static void corners(ShapeSpec shape, List<Vec3> out) {
      if (shape instanceof ShapeSpec.Box b) {
         Vec3 h = b.halfExtents();

         for (int i = 0; i < 8; i++) {
            out.add(new Vec3((i & 1) == 0 ? -h.x() : h.x(), (i & 2) == 0 ? -h.y() : h.y(), (i & 4) == 0 ? -h.z() : h.z()));
         }
      } else if (shape instanceof ShapeSpec.Cylinder c) {
         for (int k = 0; k < 16; k++) {
            double a = (Math.PI * 2) * k / 16.0;

            for (int side = -1; side <= 1; side += 2) {
               out.add(new Vec3(c.radius() * Math.cos(a), side * c.halfHeight(), c.radius() * Math.sin(a)));
            }
         }
      } else if (shape instanceof ShapeSpec.Sphere s) {
         double r = s.radius();
         out.addAll(
            List.of(new Vec3(r, 0.0, 0.0), new Vec3(-r, 0.0, 0.0), new Vec3(0.0, r, 0.0), new Vec3(0.0, -r, 0.0), new Vec3(0.0, 0.0, r), new Vec3(0.0, 0.0, -r))
         );
      } else if (shape instanceof ConvexPolyhedron p) {
         out.addAll(p.vertices());
      }
   }

   @Override
   public void close() {
      this.closed = true;
      this.phase = VehicleRighting.Phase.IDLE;
      this.started = false;
      if (this.probe != null) {
         try {
            this.probe.close();
         } catch (RuntimeException var2) {
         }

         this.probe = null;
      }
   }

   public static enum Outcome {
      NONE,
      DONE,
      RETREATED,
      BLOCKED;
   }

   public static enum Phase {
      IDLE,
      RIGHTING,
      RETREATING;
   }

   private record Plan(boolean clear, double required) {
   }

   public static enum Refusal {
      OCCUPIED,
      UPRIGHT,
      MOVING,
      HELD,
      GONE;
   }
}
