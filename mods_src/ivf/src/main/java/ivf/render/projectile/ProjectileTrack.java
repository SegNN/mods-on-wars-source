package ivf.render.projectile;

import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;
import java.util.Map.Entry;

public final class ProjectileTrack {
   public static final double TICK = 0.05;
   public static final int HISTORY = 40;
   private static final ProjectileTrack.Sample BEFORE = new ProjectileTrack.Sample(ProjectileTrack.Phase.BEFORE, null);
   private final double launch;
   private final boolean smooth;
   private final TreeMap<Integer, ProjectilePath> frames = new TreeMap<>();
   private int terminal = -1;

   public ProjectileTrack(double launch, boolean smooth) {
      if (!Double.isFinite(launch)) {
         throw new IllegalArgumentException("Projectile launch");
      } else {
         this.launch = launch;
         this.smooth = smooth;
      }
   }

   public double launch() {
      return this.launch;
   }

   public boolean smooth() {
      return this.smooth;
   }

   public boolean terminated() {
      return this.terminal >= 0;
   }

   public ProjectilePath frame(int age) {
      return this.frames.get(age);
   }

   public double newest() {
      return this.frames.isEmpty() ? Double.NaN : this.launch + this.frames.lastKey().intValue() * 0.05;
   }

   public double at(int age, double time) {
      return this.launch + (age - 1 + time) * 0.05;
   }

   public boolean accept(int age, ProjectilePath path) {
      Objects.requireNonNull(path);
      if (age >= 1 && !this.frames.containsKey(age) && (this.terminal < 0 || age <= this.terminal)) {
         if (!this.frames.isEmpty() && age <= this.frames.lastKey() - 40) {
            return false;
         } else {
            this.frames.put(age, path);
            if (!path.alive()) {
               this.terminal = age;
               this.frames.tailMap(age, false).clear();
            }

            while (this.frames.size() > 1 && this.frames.firstKey() <= this.frames.lastKey() - 40) {
               this.frames.pollFirstEntry();
            }

            return true;
         }
      } else {
         return false;
      }
   }

   public ProjectileTrack.Sample sample(double time) {
      if (!this.frames.isEmpty() && Double.isFinite(time)) {
         double u = (time - this.launch) / 0.05;
         if (u < this.frames.firstKey() - 1) {
            return BEFORE;
         } else if (this.terminal >= 0 && u >= this.terminal - 1) {
            ProjectilePath path = this.frames.get(this.terminal);
            ProjectilePath.Node last = path.nodes().get(path.nodes().size() - 1);
            double local = u - (this.terminal - 1);
            return local > last.time()
               ? new ProjectileTrack.Sample(ProjectileTrack.Phase.ENDED, new ProjectilePath.Pose(last.point(), direction(last.velocity()), false))
               : new ProjectileTrack.Sample(ProjectileTrack.Phase.FLYING, this.within(this.terminal, path, local));
         } else {
            int age = (int)Math.floor(u) + 1;
            ProjectilePath frame = this.frames.get(age);
            if (frame != null) {
               return new ProjectileTrack.Sample(ProjectileTrack.Phase.FLYING, this.within(age, frame, u - (age - 1)));
            } else {
               Entry<Integer, ProjectilePath> later = this.frames.higherEntry(age);
               Entry<Integer, ProjectilePath> earlier = this.frames.lowerEntry(age);
               if (later == null) {
                  ProjectilePath path = this.frames.lastEntry().getValue();
                  ProjectilePath.Node last = path.nodes().get(path.nodes().size() - 1);
                  return new ProjectileTrack.Sample(ProjectileTrack.Phase.HOLDING, new ProjectilePath.Pose(last.point(), direction(last.velocity()), true));
               } else if (earlier == null) {
                  return BEFORE;
               } else {
                  ProjectilePath.Node a = last(earlier.getValue());
                  ProjectilePath.Node b = later.getValue().nodes().get(0);
                  double from = earlier.getKey().intValue();
                  double to = later.getKey() - 1;
                  return new ProjectileTrack.Sample(
                     ProjectileTrack.Phase.FLYING, this.segment(a.point(), a.velocity(), b.point(), b.velocity(), (u - from) / (to - from), (to - from) * 0.05)
                  );
               }
            }
         }
      } else {
         return BEFORE;
      }
   }

   public ProjectilePath.Pose terminalGlimpse() {
      if (this.terminal < 0) {
         return null;
      } else {
         ProjectilePath path = this.frames.get(this.terminal);
         return this.within(this.terminal, path, path.nodes().get(path.nodes().size() - 1).time() * 0.5);
      }
   }

   private ProjectilePath.Pose within(int age, ProjectilePath path, double local) {
      List<ProjectilePath.Node> nodes = path.nodes();
      if (nodes.size() == 1) {
         ProjectilePath.Node n = nodes.get(0);
         return new ProjectilePath.Pose(n.point(), direction(n.velocity()), true);
      } else {
         double t = Math.max(0.0, Math.min(nodes.get(nodes.size() - 1).time(), local));

         for (int i = 1; i < nodes.size(); i++) {
            ProjectilePath.Node a = nodes.get(i - 1);
            ProjectilePath.Node b = nodes.get(i);
            if (t < b.time() || i == nodes.size() - 1) {
               return this.segment(
                  a.point(),
                  this.tangent(age, path, i - 1),
                  b.point(),
                  this.tangent(age, path, i),
                  (t - a.time()) / (b.time() - a.time()),
                  (b.time() - a.time()) * 0.05,
                  a.velocity()
               );
            }
         }

         throw new AssertionError();
      }
   }

   private Vec3 tangent(int age, ProjectilePath path, int index) {
      List<ProjectilePath.Node> nodes = path.nodes();
      ProjectilePath.Node node = nodes.get(index);
      Vec3 v = node.velocity();
      if (!this.smooth) {
         return v;
      } else {
         if (index == 0) {
            ProjectilePath previous = this.frames.get(age - 1);
            if (previous != null && previous.alive()) {
               ProjectilePath.Node p = last(previous);
               if (p.point().subtract(node.point()).lengthSquared() < 1.0E-10) {
                  return v.add(p.velocity()).multiply(0.5);
               }
            }
         } else if (index == nodes.size() - 1 && path.alive()) {
            ProjectilePath next = this.frames.get(age + 1);
            if (next != null) {
               ProjectilePath.Node n = next.nodes().get(0);
               if (n.point().subtract(node.point()).lengthSquared() < 1.0E-10) {
                  return v.add(n.velocity()).multiply(0.5);
               }
            }
         }

         return v;
      }
   }

   private ProjectilePath.Pose segment(Vec3 p0, Vec3 v0, Vec3 p1, Vec3 v1, double s, double seconds) {
      return this.segment(p0, v0, p1, v1, s, seconds, v0);
   }

   private ProjectilePath.Pose segment(Vec3 p0, Vec3 v0, Vec3 p1, Vec3 v1, double s, double seconds, Vec3 heading) {
      s = Math.max(0.0, Math.min(1.0, s));
      Vec3 chord = p1.subtract(p0);
      if (this.smooth && seconds > 0.0 && consistent(v0.multiply(seconds), chord) && consistent(v1.multiply(seconds), chord)) {
         Vec3 m0 = v0.multiply(seconds);
         Vec3 m1 = v1.multiply(seconds);
         double s2 = s * s;
         double s3 = s2 * s;
         Vec3 point = p0.multiply(2.0 * s3 - 3.0 * s2 + 1.0)
            .add(m0.multiply(s3 - 2.0 * s2 + s))
            .add(p1.multiply(-2.0 * s3 + 3.0 * s2))
            .add(m1.multiply(s3 - s2));
         Vec3 slope = p0.multiply(6.0 * s2 - 6.0 * s)
            .add(m0.multiply(3.0 * s2 - 4.0 * s + 1.0))
            .add(p1.multiply(-6.0 * s2 + 6.0 * s))
            .add(m1.multiply(3.0 * s2 - 2.0 * s));
         return new ProjectilePath.Pose(point, slope.lengthSquared() > 1.0E-12 ? slope.normalized() : direction(heading), true);
      } else {
         return new ProjectilePath.Pose(p0.lerp(p1, s), direction(heading), true);
      }
   }

   private static boolean consistent(Vec3 tangent, Vec3 chord) {
      return tangent.subtract(chord).length() <= 0.2 * chord.length() + 1.0E-4;
   }

   private static ProjectilePath.Node last(ProjectilePath path) {
      return path.nodes().get(path.nodes().size() - 1);
   }

   private static Vec3 direction(Vec3 velocity) {
      return velocity.lengthSquared() > 1.0E-12 ? velocity.normalized() : Vec3.Z;
   }

   public static enum Phase {
      BEFORE,
      FLYING,
      HOLDING,
      ENDED;
   }

   public record Sample(ProjectileTrack.Phase phase, ProjectilePath.Pose pose) {
      public boolean drawable() {
         return this.pose != null && (this.phase == ProjectileTrack.Phase.FLYING || this.phase == ProjectileTrack.Phase.HOLDING);
      }
   }
}
