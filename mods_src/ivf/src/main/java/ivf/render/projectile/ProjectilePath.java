package ivf.render.projectile;

import ivf.physics.math.Vec3;
import java.util.List;
import java.util.Objects;

public record ProjectilePath(List<ProjectilePath.Node> nodes, boolean alive) {
   public ProjectilePath(List<ProjectilePath.Node> nodes, boolean alive) {
      nodes = List.copyOf(nodes);
      if (!nodes.isEmpty() && nodes.size() <= 72 && nodes.get(0).time() == 0.0) {
         for (int i = 1; i < nodes.size(); i++) {
            if (nodes.get(i).time() <= nodes.get(i - 1).time() || nodes.get(i).point().subtract(nodes.get(i - 1).point()).length() > 500.0) {
               throw new IllegalArgumentException("Projectile path order/range");
            }
         }

         if (alive && nodes.get(nodes.size() - 1).time() != 1.0) {
            throw new IllegalArgumentException("Incomplete live path");
         } else {
            this.nodes = nodes;
            this.alive = alive;
         }
      } else {
         throw new IllegalArgumentException("Projectile path");
      }
   }

   public ProjectilePath.Pose sample(double time) {
      double t = Math.max(0.0, Math.min(1.0, time));
      ProjectilePath.Node last = this.nodes.get(this.nodes.size() - 1);

      for (int i = 1; i < this.nodes.size(); i++) {
         ProjectilePath.Node a = this.nodes.get(i - 1);
         ProjectilePath.Node b = this.nodes.get(i);
         if (t < b.time()) {
            return new ProjectilePath.Pose(a.point().lerp(b.point(), (t - a.time()) / (b.time() - a.time())), direction(a), true);
         }
      }

      return new ProjectilePath.Pose(last.point(), direction(last), this.alive || time <= last.time());
   }

   private static Vec3 direction(ProjectilePath.Node node) {
      return node.velocity().lengthSquared() > 1.0E-12 ? node.velocity().normalized() : Vec3.Z;
   }

   public record Node(double time, Vec3 point, Vec3 velocity) {
      public Node(double time, Vec3 point, Vec3 velocity) {
         Objects.requireNonNull(point);
         Objects.requireNonNull(velocity);
         if (Double.isFinite(time) && !(time < 0.0) && !(time > 1.0) && !(velocity.length() > 10000.0)) {
            this.time = time;
            this.point = point;
            this.velocity = velocity;
         } else {
            throw new IllegalArgumentException("Projectile node");
         }
      }
   }

   public record Pose(Vec3 point, Vec3 direction, boolean visible) {
   }
}
